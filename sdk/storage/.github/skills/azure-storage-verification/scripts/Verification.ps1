#Requires -Version 7.4
# Copyright (c) Microsoft Corporation. All rights reserved.
# Licensed under the MIT License.

function Invoke-VerificationGit {
    param($Root, [string[]]$Arguments)
    $output = git --no-pager -C $Root @Arguments 2>&1
    if ($LASTEXITCODE -ne 0) { throw "Git failed: $($Arguments[0]): $output" }
    $output = $output | Where-Object { $_ -is [string] }
    $output
}

function Get-VerificationSnapshot {
    param($Root, $Base, $PlanPath)
    $head = Invoke-VerificationGit $Root @('rev-parse', 'HEAD')
    $mergeBase = Invoke-VerificationGit $Root @('merge-base', $Base, $head)
    $paths = @(
        Invoke-VerificationGit $Root @('diff', '--no-renames', '--name-only', $mergeBase, '--')
        Invoke-VerificationGit $Root @('ls-files', '--others', '--exclude-standard')
    ) | Sort-Object -Unique -CaseSensitive
    $entries = foreach ($path in $paths) {
        if ($path.StartsWith('"')) { throw "Unsupported quoted Git path: $path" }
        $file = Join-Path $Root $path
        $hash = if (Test-Path -LiteralPath $file -PathType Leaf) {
            (Get-FileHash -LiteralPath $file).Hash
        } else { 'deleted' }
        "$path=$hash"
    }
    $skills = Split-Path (Split-Path $PSScriptRoot)
    $rules = foreach ($file in Get-ChildItem -LiteralPath $skills -File -Recurse | Sort-Object FullName) {
        "$([IO.Path]::GetRelativePath($skills, $file.FullName))=$((Get-FileHash -LiteralPath $file.FullName).Hash)"
    }
    $text = @($head; $mergeBase; (Get-FileHash -LiteralPath $PlanPath).Hash; $entries; $rules) -join "`n"
    [pscustomobject]@{
        Id = [Convert]::ToHexString([Security.Cryptography.SHA256]::HashData([Text.Encoding]::UTF8.GetBytes($text)))
        Head = $head
        Paths = @($paths)
    }
}

function Invoke-VerificationMaven {
    param($Root, $Tests)
    $modules = ($Tests.module | Sort-Object -Unique) -join ','
    $selectors = ($Tests | ForEach-Object { "$($_.class)#$($_.method)" }) -join ','
    $previous = $env:AZURE_TEST_MODE
    Push-Location -LiteralPath $Root
    try {
        $env:AZURE_TEST_MODE = 'PLAYBACK'
        & mvn -B -ntp -f sdk\storage\pom.xml -pl $modules -am clean test "-Dtest=$selectors" `
            '-Dsurefire.failIfNoSpecifiedTests=false' | Out-Host
        return $LASTEXITCODE
    } finally {
        $env:AZURE_TEST_MODE = $previous
        Pop-Location
    }
}

function Test-VerificationReports {
    param($Root, $Tests, [datetime]$Started)
    foreach ($test in $Tests) {
        $selector = "$($test.class)#$($test.method)"
        $file = Join-Path $Root "sdk/storage/$($test.module)/target/surefire-reports/TEST-$($test.class).xml"
        if (!(Test-Path -LiteralPath $file -PathType Leaf)) { throw "Missing report: $selector" }
        if ((Get-Item -LiteralPath $file).LastWriteTimeUtc -lt $Started) { throw "Stale report: $selector" }
        $xml = [xml](Get-Content -Raw -LiteralPath $file)
        $suite = $xml.DocumentElement
        $cases = @($suite.SelectNodes('./testcase'))
        if ($suite.LocalName -cne 'testsuite' -or $suite.GetAttribute('name') -cne $test.class -or
            $suite.GetAttribute('tests') -ne "$($cases.Count)" -or
            $suite.GetAttribute('errors') -ne '0' -or $suite.GetAttribute('failures') -ne '0' -or
            $suite.GetAttribute('skipped') -ne '0' -or
            $suite.SelectSingleNode('.//failure|.//error|.//skipped|.//flakyFailure|.//flakyError')) {
            throw "Unsuccessful or inconsistent suite: $selector"
        }
        $pattern = '^' + [regex]::Escape($test.method) + '($|\(|\[)'
        $executed = @($cases | Where-Object {
            $_.GetAttribute('classname') -ceq $test.class -and $_.GetAttribute('name') -cmatch $pattern
        })
        if ($executed.Count -ne $test.cases) { throw "Expected $($test.cases) cases for $selector; found $($executed.Count)" }
        "$($test.module): $selector ($($executed.Count))"
    }
}

function Invoke-StorageVerification {
    param($Root, $SourceRoot, $PlanPath, $ReviewPath)
    $ErrorActionPreference = 'Stop'
    $result = [ordered]@{ Status = 'Blocked'; Ready = $false; Checks = [ordered]@{} }
    $check = 'Plan'
    try {
        $raw = Get-Content -LiteralPath $PlanPath -Raw
        if (!(Test-Json -Json $raw -SchemaFile (Join-Path $PSScriptRoot '..\schemas\plan.json'))) {
            throw 'Invalid plan'
        }
        $plan = $raw | ConvertFrom-Json
        $result.Mode = $plan.mode ?? 'Parity'
        $before = Get-VerificationSnapshot $Root $plan.javaBase $PlanPath
        $result.Candidate = $before.Id
        $result.Head = $before.Head
        if ($plan.javaHead -and $plan.javaHead -cne $before.Head) {
            $result.Status = 'Stale'
            throw 'Java HEAD does not match the pinned plan'
        }
        $result.Checks[$check] = 'Verified'
        $check = 'Source'
        if ($result.Mode -ceq 'JavaOnly') {
            if ($SourceRoot) { throw 'Omit -SourceRoot for JavaOnly plans' }
            $result.SourceFiles = @()
            $result.Checks[$check] = 'NotApplicable'
        } else {
            if ([string]::IsNullOrWhiteSpace($SourceRoot)) { throw 'Parity plans require -SourceRoot' }
            $range = "$($plan.sourceBase)...$($plan.sourceHead)"
            $result.SourceFiles = @(Invoke-VerificationGit $SourceRoot @('diff', '--name-status', $range, '--'))
            if (!$result.SourceFiles.Count) { throw 'Empty reference change' }
            $result.Checks[$check] = 'Verified'
        }
        $check = 'Scope'
        $result.ChangedFiles = $before.Paths
        if (!($before.Paths -cmatch '^sdk/storage/azure-storage-[^/]+/src/main/')) { throw 'Missing Storage implementation' }
        foreach ($module in $plan.changelogs) {
            $path = "sdk/storage/$module/CHANGELOG.md"
            if ($before.Paths -cnotcontains $path -or !(Test-Path -LiteralPath (Join-Path $Root $path) -PathType Leaf)) {
                throw "Missing changelog: $module"
            }
        }
        $result.Checks[$check] = 'Verified'
        $check = 'Execution'
        $started = [datetime]::UtcNow
        $code = Invoke-VerificationMaven $Root $plan.tests
        if ($code -ne 0) { throw "Maven exit $code" }
        $result.Executed = @(Test-VerificationReports $Root $plan.tests $started)
        $result.Checks[$check] = 'Verified'
        $check = 'Snapshot'
        if ((Get-VerificationSnapshot $Root $plan.javaBase $PlanPath).Id -cne $before.Id) {
            $result.Status = 'Stale'
            throw 'Inputs changed during verification'
        }
        $result.Checks[$check] = 'Verified'
        $check = 'IndependentReview'
        if (!$ReviewPath) {
            $result.Status = 'Pending'
            throw 'Independent review required'
        }
        $rawReview = Get-Content -LiteralPath $ReviewPath -Raw
        if (!(Test-Json -Json $rawReview -SchemaFile (Join-Path $PSScriptRoot '..\schemas\review.json'))) {
            throw 'Invalid review'
        }
        $review = $rawReview | ConvertFrom-Json
        if ($review.candidate -cne $before.Id) {
            $result.Status = 'Stale'
            throw 'Review does not match current inputs'
        }
        if ($review.verdict -cne 'Verified') {
            $result.Status = 'Failed'
            throw 'Incomplete or unsuccessful independent review'
        }
        $result.Reviewer = $review.reviewer
        $result.Checks[$check] = 'Verified'
        $result.Status = 'Verified'
        $result.Ready = $true
    } catch {
        if ($result.Status -eq 'Blocked' -and $check -in 'Execution','Scope') { $result.Status = 'Failed' }
        $result.Checks[$check] = $result.Status
        $result.Reason = $_.Exception.Message
    }
    [pscustomobject]$result
}
