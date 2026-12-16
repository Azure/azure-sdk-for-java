O# Copyright (c) Microsoft Corporation. All rights reserved.
# Licensed under the MIT License.
#Requires -Version 7.0

[CmdletBinding()]
param(
    [ValidateSet('Verify', 'Smoke', 'Compare', 'Profile', 'Report')]
    [string]$Mode = 'Compare',
    [ValidatePattern('^[0-9a-f]{40}$')]
    [string]$Baseline,
    [ValidatePattern('^[0-9a-f]{40}$')]
    [string]$Candidate,
    [string]$JdkHome = $env:JAVA_HOME,
    [ValidateSet(8, 17, 21, 25)]
    [int]$JdkVersion = 25,
    [ValidateRange(1, 16)]
    [int]$Workers = 1,
    [ValidateRange(1, 20)]
    [int]$Repetitions = 1,
    [ValidateSet('gc', 'jfr')]
    [string]$Profiler = 'gc',
    [Parameter(Mandatory)]
    [string]$OutputDirectory,
    [switch]$Preview
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
$PSNativeCommandUseErrorActionPreference = $false
$common = [IO.Path]::PathSeparator
$module = 'sdk\storage\azure-storage-blob'
$version = (Select-String -LiteralPath (Join-Path $PSScriptRoot '..\SKILL.md') `
    -Pattern '^\s+version: "([^"]+)"$').Matches[0].Groups[1].Value

function Invoke-Checked {
    param([string]$Program, [string[]]$Arguments, [string]$Log)
    if ($Log) {
        "COMMAND: $(@($Program) + $Arguments | ConvertTo-Json -Compress)" | Add-Content -LiteralPath $Log
        & $Program @Arguments 2>&1 | ForEach-Object { "$_" } | Add-Content -LiteralPath $Log
    } else {
        & $Program @Arguments
    }
    if ($LASTEXITCODE -ne 0) {
        throw "$Program exited $LASTEXITCODE. $Log"
    }
}

function Save-Manifest {
    $manifest | ConvertTo-Json -Depth 12 | Set-Content -LiteralPath (Join-Path $out 'manifest.json')
}

function Write-Report {
    param($Run)
    $text = @('# Blob Arrow listing', '', "Skill: $($Run.skillVersion) | Mode: $($Run.mode) | Status: $($Run.status)", '',
        'Decoder: time/page. Clients: time/complete listing. Lower time is better.', '',
        '| Repetition | Revision | Benchmark | Rows/page | Pages | Score | JMH error | Unit |',
        '| --- | --- | --- | --- | --- | --- | --- | --- |')
    $scores = @{}
    $deltas = @()
    foreach ($entry in $Run.runs) {
        if ($entry.status -ne 'complete' -or !$entry.file) {
            $text += "| $($entry.repetition) | $($entry.side) | $($entry.status) | – | – | – | – | – |"
            continue
        }
        $file = Join-Path $out $entry.file
        if (!(Test-Path -LiteralPath $file -PathType Leaf)) {
            $text += "| $($entry.repetition) | $($entry.side) | Missing results | – | – | – | – | – |"
            continue
        }
        foreach ($row in (Get-Content -LiteralPath $file -Raw | ConvertFrom-Json -AsHashtable)) {
            $metric = $row.primaryMetric
            $pages = if ($row.params.Contains('pages')) { $row.params.pages } else { '1' }
            $key = "$($entry.repetition)|$($row.benchmark)|$($row.params.rows)|$pages|$($metric.scoreUnit)"
            $text += "| $($entry.repetition) | $($entry.side) | $($row.benchmark) | $($row.params.rows) | $pages | $($metric.score) | $($metric.scoreError) | $($metric.scoreUnit) |"
            $scores["$($entry.side)|$key"] = $metric.score
        }
    }
    foreach ($key in ($scores.Keys | Where-Object { $_.StartsWith('baseline|') } | Sort-Object)) {
        $case = $key.Substring('baseline|'.Length)
        $candidateKey = "candidate|$case"
        if ($scores[$key] -gt 0 -and $scores.ContainsKey($candidateKey)) {
            $percent = [math]::Round(100 * ($scores[$candidateKey] / $scores[$key] - 1), 2)
            $deltas += "| $case | $percent% |"
        }
    }
    if ($deltas.Count -gt 0 -and $Run.mode -ne 'Smoke') {
        $text += @('', '### Matched changes in elapsed time (positive = slower)', '',
            '| Repetition | Benchmark | Rows/page | Pages | Unit | Change |',
            '| --- | --- | --- | --- | --- | --- |') + $deltas
    }
    if ($Run.error) { $text += @('', "Failure: $($Run.error)") }
    $text | Set-Content -LiteralPath (Join-Path $out 'summary.md')
}

$repo = (Invoke-Checked git @('-C', $PSScriptRoot, 'rev-parse', '--show-toplevel')).Trim()
$out = [IO.Path]::TrimEndingDirectorySeparator($ExecutionContext.SessionState.Path.GetUnresolvedProviderPathFromPSPath($OutputDirectory))
$repo = [IO.Path]::GetFullPath($repo)
$comparison = if ($IsWindows) { [StringComparison]::OrdinalIgnoreCase } else { [StringComparison]::Ordinal }
if ($out.Equals($repo, $comparison) -or $out.StartsWith($repo + [IO.Path]::DirectorySeparatorChar, $comparison)) {
    throw 'Output must be outside the repository.'
}
for ($ancestor = $out; $ancestor; $ancestor = [IO.Path]::GetDirectoryName($ancestor)) {
    if ((Test-Path -LiteralPath $ancestor) -and
        ((Get-Item -LiteralPath $ancestor -Force).Attributes -band [IO.FileAttributes]::ReparsePoint)) {
        throw "Output path contains a symlink or junction: $ancestor"
    }
}
if ($Mode -eq 'Report') {
    $saved = Get-Content -LiteralPath (Join-Path $out 'manifest.json') -Raw | ConvertFrom-Json -AsHashtable
    if ($Preview) { $saved | ConvertTo-Json -Depth 12; return }
    Write-Report $saved
    return
}
if (Test-Path -LiteralPath $out) { throw 'Use a new output directory for each run.' }
if (!$Baseline -or (!$Candidate -and $Mode -eq 'Compare')) {
    throw 'Specify full local commit SHAs: Baseline is required, and Compare also requires Candidate.'
}
foreach ($sha in @($Baseline, $Candidate) | Where-Object { $_ } | Select-Object -Unique) {
    $resolved = Invoke-Checked git @('-C', $repo, 'rev-parse', '--verify', "$sha^{commit}")
    if ($resolved -cne $sha) { throw "Expected an exact commit SHA: $sha" }
}
if ($Mode -eq 'Profile' -and $Profiler -eq 'jfr' -and $JdkVersion -eq 8) {
    throw 'JFR mode requires JDK 17 or newer in this runner.'
}
$sides = [ordered]@{ baseline = $Baseline }
if ($Candidate) { $sides.candidate = $Candidate }
$forks, $warmup, $iterations = switch ($Mode) {
    'Verify' { 0, 0, 0 }
    'Smoke' { 1, 1, 1 }
    default { 3, 5, 10 }
}
$timed = if ($Mode -eq 'Verify') { 0 } else { $sides.Count * $Repetitions * 10 * $forks * ($warmup + $iterations) }
$ready = $false
$versionLine = 'JDK not found'
if ($JdkHome) {
    $java = Join-Path $JdkHome $(if ($IsWindows) { 'bin\java.exe' } else { 'bin/java' })
    $javac = Join-Path $JdkHome $(if ($IsWindows) { 'bin\javac.exe' } else { 'bin/javac' })
    if ((Test-Path -LiteralPath $java -PathType Leaf) -and (Test-Path -LiteralPath $javac -PathType Leaf)) {
        $java = (Resolve-Path -LiteralPath $java).Path
        $javac = (Resolve-Path -LiteralPath $javac).Path
        $JdkHome = Split-Path (Split-Path $java)
        $versionLine = ((& $java -version 2>&1 | ForEach-Object { "$_" }) -join "`n").Trim()
        $ready = $LASTEXITCODE -eq 0 -and $versionLine -match ('(?m)version "(?:1\.)?' + $JdkVersion + '(?:[.\-+"])')
    }
}
$manifest = [ordered]@{
    skillVersion = $version; mode = $Mode; status = 'preview'; error = $null; revisions = $sides
    jdkHome = $JdkHome; jdkVersion = $JdkVersion; java = $versionLine; jdkReady = $ready
    platform = [Runtime.InteropServices.RuntimeInformation]::OSDescription
    cpu = $env:PROCESSOR_IDENTIFIER; logicalProcessors = [Environment]::ProcessorCount
    javaOptions = $env:JAVA_TOOL_OPTIONS; casesPerRevision = 10; rowsPerPage = @(5, 5000); clientPages = @(1, 2)
    workers = $Workers; forks = $forks; warmups = $warmup; iterations = $iterations
    secondsPerIteration = 1; repetitions = $Repetitions; timedSeconds = $timed
    profiler = if ($Mode -eq 'Profile') { $Profiler } else { 'off' }
    output = $out; remoteActions = 'None (Maven may download dependencies)'; runs = @()
}
if ($Preview) { $manifest | ConvertTo-Json -Depth 12; return }
if (!$ready) { throw "Select JDK $JdkVersion explicitly with -JdkHome. Detected: $versionLine" }

$mvn = (Get-Command mvn -CommandType Application).Source | Select-Object -First 1
$oldJavaHome = $env:JAVA_HOME
$build = Join-Path $out 'scratch'
New-Item -ItemType Directory -Path $out | Out-Null
New-Item -ItemType Directory -Path $build | Out-Null
$manifest.status = 'running'
$manifest.startedUtc = [DateTime]::UtcNow.ToString('o')
Save-Manifest
try {
    $env:JAVA_HOME = $JdkHome
    $assets = Join-Path $out 'inputs'
    Copy-Item -LiteralPath $PSScriptRoot -Destination $assets -Recurse
    $manifest.inputHashes = @(Get-ChildItem -LiteralPath $assets -Recurse -File | Sort-Object FullName |
        ForEach-Object { @{ file = [IO.Path]::GetRelativePath($assets, $_.FullName); sha256 = (Get-FileHash $_.FullName).Hash } })
    $tools = Join-Path $build 'tools.txt'
    Invoke-Checked $mvn @('-B', '-ntp', '-f', (Join-Path $assets 'jmh-tools.pom.xml'),
        'dependency:build-classpath', "-Dmdep.outputFile=$tools") (Join-Path $out 'tools.log')
    $toolCp = (Get-Content -LiteralPath $tools -Raw).Trim()
    $classpaths = @{}
    $runtimeHashes = @{}
    $fixtureProperty = "-Dbench.fixtures=$(Join-Path $assets 'fixtures')"

    foreach ($sha in $sides.Values | Select-Object -Unique) {
        $source = Join-Path $build $sha.Substring(0, 12)
        $archive = "$source.tar"
        $log = Join-Path $out "$sha-build.log"
        New-Item -ItemType Directory -Path $source | Out-Null
        # Archive only pinned files needed by the module and its Maven parents.
        Invoke-Checked git @('-C', $repo, 'archive', '--format=tar', "--output=$archive", $sha,
            'pom.xml', 'eng', 'sdk/parents', 'sdk/storage/azure-storage-blob', '.vscode') $log
        Invoke-Checked tar @('-xf', $archive, '-C', $source) $log
        $modulePath = Join-Path $source $module
        $runtime = Join-Path $source 'runtime.txt'
        Push-Location -LiteralPath $source
        try {
            Invoke-Checked $mvn @('-B', '-ntp', '-f', (Join-Path $modulePath 'pom.xml'), 'compile',
                'dependency:build-classpath', '-Dspotless.skip=true', '-DincludeScope=runtime',
                "-Dmdep.outputFile=$runtime") $log
        } finally { Pop-Location }
        $runtimeCp = (Get-Content -LiteralPath $runtime -Raw).Trim()
        $runtimeHashes[$sha] = @($runtimeCp.Split($common) | ForEach-Object {
            $hash = Get-FileHash -LiteralPath $_
            "$([IO.Path]::GetFileName($_)) $($hash.Hash)"
        })
        $sdkClasses = Join-Path $modulePath 'target\classes'
        $classes = Join-Path $source 'benchmark-classes'
        $cp = @($classes, $sdkClasses, $runtimeCp, $toolCp) -join $common
        $javaSources = (Get-ChildItem -LiteralPath $assets -Filter '*.java' -File).FullName
        Invoke-Checked $javac (@('-cp', $cp, '-processor', 'org.openjdk.jmh.generators.BenchmarkProcessor',
            '-d', $classes) + $javaSources) $log
        Invoke-Checked $java @($fixtureProperty, '-cp', $cp, 'bench.VerifyArrowBenchmark', $sdkClasses) $log
        $classpaths[$sha] = $cp
    }
    $manifest.runtimeHashes = $runtimeHashes
    if ($Candidate -and (Compare-Object $runtimeHashes[$Baseline] $runtimeHashes[$Candidate] -SyncWindow 0)) {
        throw 'Runtime dependencies or classpath order differ; comparison stopped.'
    }
    if ($Mode -ne 'Verify') {
        $selector = '^bench\.(ArrowDecode\.decode|ArrowClientListing\.list(Sync|Async))$'
        for ($round = 1; $round -le $Repetitions; $round++) {
            $order = @($sides.Keys)
            if ($round % 2 -eq 0) { [array]::Reverse($order) }
            foreach ($side in $order) {
                $label = "$round-$side"
                $caseDirectory = Join-Path $out $label
                $null = New-Item -ItemType Directory -Path $caseDirectory
                $entry = [ordered]@{ repetition = $round; side = $side; sha = $sides[$side]; status = 'running'; file = "$label\jmh.json" }
                $manifest.runs += $entry
                Save-Manifest
                Push-Location -LiteralPath $caseDirectory
                try {
                    $arguments = @($fixtureProperty, '-cp', $classpaths[$entry.sha], 'org.openjdk.jmh.Main',
                        $selector, '-foe', 'true', '-f', "$forks", '-wi', "$warmup", '-w', '1s', '-i', "$iterations",
                        '-r', '1s', '-t', "$Workers", '-rf', 'json', '-rff', 'jmh.json')
                    if ($Mode -eq 'Profile') { $arguments += @('-prof', $Profiler) }
                    Invoke-Checked $java $arguments (Join-Path $caseDirectory 'jmh.log')
                    $results = @(Get-Content -LiteralPath 'jmh.json' -Raw | ConvertFrom-Json -AsHashtable)
                    $keys = @($results | ForEach-Object { "$($_.benchmark)|$($_.params.rows)|$($_.params['pages'])" })
                    if ($results.Count -ne 10 -or @($keys | Select-Object -Unique).Count -ne 10) {
                        throw 'JMH did not return all 10 distinct cases.'
                    }
                    $entry.status = 'complete'
                } catch {
                    $entry.status = 'failed'
                    throw
                } finally { Pop-Location; Save-Manifest }
            }
        }
    }
    $manifest.status = 'complete'
} catch {
    $manifest.status = 'failed'
    $manifest.error = $_.Exception.Message
    throw
} finally {
    $env:JAVA_HOME = $oldJavaHome
    $manifest.completedUtc = [DateTime]::UtcNow.ToString('o')
    Save-Manifest
    Write-Report $manifest
    Remove-Item -LiteralPath $build -Recurse
}
