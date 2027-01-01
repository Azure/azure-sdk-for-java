# Copyright (c) Microsoft Corporation. All rights reserved.
# Licensed under the MIT License.

. (Join-Path $PSScriptRoot '..' '..' '..' '..' '..' '..' 'eng' 'scripts' 'helpers' 'PR-Validation-Helpers.ps1')

function Get-StoragePrePushPlan {
    param([string]$RepositoryRoot, $Snapshot)

    $modules = @(
        foreach ($path in ($Snapshot.ChangedFiles + $Snapshot.DeletedFiles)) {
            if ($path -match '(^|/)\.github/skills/|^sdk/storage/tools/') {
                continue
            }
            if ($path -match '^sdk/storage/([^/]+)/') {
                $module = $Matches[1]
                if ($module -cnotmatch '^azure-storage-[a-z0-9-]+$' -or
                    -not (Test-Path -LiteralPath (Join-Path $RepositoryRoot "sdk/storage/$module/pom.xml"))) {
                    throw "Unsupported or removed Storage module for '$path'; use its appropriate CI validation."
                }
                $module
            }
            elseif ($path -in @('pom.xml', 'sdk/storage/pom.xml') -or
                $path -match '^sdk/parents/|^eng/lintingconfigs/|^sdk/(?!storage/)') {
                throw "Changes in '$path' exceed this Storage SDK gate; standard cross-SDK validation is required."
            }
        }
    )
    $modules = @($modules | Sort-Object -Unique)
    if ($modules.Count -eq 0) {
        return @{ Modules = @(); Commands = @() }
    }

    $common = @(
        '--batch-mode', '--no-transfer-progress',
        '-f', 'sdk/storage/pom.xml', '-pl', ($modules -join ','),
        '-Dspotless.skip=false', '-Dspotless.apply.skip=true', '-Dspotless.check.skip=false',
        '-DskipTests', '-Dgpg.skip=true', '-Djacoco.skip=true', '-Drevapi.skip=true'
    )
    return [ordered]@{
        Modules = @($modules)
        Commands = @(
            @{ Name = 'Formatting'; Arguments = $common + @('spotless:check') }
            @{
                Name = 'Lint'
                Arguments = $common + @(
                    '-T', '2', '-am', 'test-compile', 'spotbugs:check', 'checkstyle:check',
                    '-Dcheckstyle.skip=false', '-Dcheckstyle.failOnViolation=true',
                    '-Dcheckstyle.failsOnError=true', '-Dspotbugs.skip=false',
                    '-Dspotbugs.failOnError=true',
                    '-Dmaven.javadoc.skip=true', '-Dcodesnippet.skip=true'
                )
            }
            @{
                Name = 'Javadoc'
                Arguments = $common + @(
                    '-T', '2', '-am', 'test-compile', 'javadoc:jar',
                    '-Dmaven.javadoc.skip=false', '-Dcodesnippet.skip=true'
                )
            }
            @{
                Name = 'Snippets'
                Arguments = $common + @(
                    '-T', '2', 'codesnippet:verify-codesnippet', '-Dcodesnippet.skip=false',
                    '-Dmaven.javadoc.skip=true'
                )
            }
        )
    }
}

function Assert-StoragePrePushClean {
    param([string]$RepositoryRoot)

    foreach ($arguments in @(
        @('diff', '--name-only', 'HEAD', '--'),
        @('diff', '--cached', '--name-only', '--'),
        @('ls-files', '--others', '--exclude-standard')
    )) {
        $paths = Invoke-PRValidationGit $RepositoryRoot $arguments
        if (-not [string]::IsNullOrWhiteSpace($paths)) {
            throw 'Commit or otherwise resolve local changes before validating a push; do not discard unrelated work.'
        }
    }
}

function Invoke-StoragePrePushMaven {
    param([string]$Executable, [string[]]$MavenArguments, [string]$RepositoryRoot, [string]$LogPath)

    $PSNativeCommandUseErrorActionPreference = $false
    Push-Location -LiteralPath $RepositoryRoot
    try {
        & $Executable @MavenArguments *> $LogPath
        return $LASTEXITCODE
    }
    finally {
        Pop-Location
    }
}

function Invoke-StoragePrePushChecks {
    param(
        [string]$RepositoryRoot,
        [string]$BaseRef,
        [string]$OutputDirectory,
        [switch]$PlanOnly
    )

    $RepositoryRoot = (Resolve-Path -LiteralPath $RepositoryRoot).Path
    $head = (Invoke-PRValidationGit $RepositoryRoot @(
        'rev-parse', '--verify', '--end-of-options', 'HEAD^{commit}'
    )).Trim()
    $base = (Invoke-PRValidationGit $RepositoryRoot @(
        'rev-parse', '--verify', '--end-of-options', "$BaseRef^{commit}"
    )).Trim()
    $mergeBase = (Invoke-PRValidationGit $RepositoryRoot @('merge-base', $base, $head)).Trim()
    $snapshot = Get-PRValidationSnapshot -RepositoryRoot $RepositoryRoot `
        -SourceCommittish $head -TargetCommittish $mergeBase
    $plan = Get-StoragePrePushPlan $RepositoryRoot $snapshot
    $result = [ordered]@{
        Status = 'Planned'
        ReadyForPush = $false
        SourceCommit = $head
        BaseCommit = $base
        MergeBase = $mergeBase
        Modules = $plan.Modules
        Commands = $plan.Commands
        Stages = @()
        Messages = @()
    }
    if ($PlanOnly) {
        return $result
    }
    if ($plan.Modules.Count -eq 0) {
        $result.Status = 'NotApplicable'
        $result.Messages = @('No Storage SDK packages changed. This does not validate engineering scripts, Swagger, or other languages.')
        return $result
    }

    Assert-StoragePrePushClean $RepositoryRoot
    $maven = (Get-Command mvn -CommandType Application -ErrorAction Stop | Select-Object -First 1).Source
    foreach ($command in $plan.Commands) {
        $log = Join-Path $OutputDirectory "$($command.Name.ToLowerInvariant()).log"
        Write-Host "$($command.Name): mvn $($command.Arguments -join ' ')"
        $timer = [System.Diagnostics.Stopwatch]::StartNew()
        $code = Invoke-StoragePrePushMaven -Executable $maven -MavenArguments $command.Arguments `
            -RepositoryRoot $RepositoryRoot -LogPath $log
        $result.Stages += @{
            Name = $command.Name
            ExitCode = $code
            DurationSeconds = [math]::Round($timer.Elapsed.TotalSeconds, 3)
            LogPath = $log
        }
        if ($code -ne 0) {
            $result.Status = 'Failed'
            $result.Messages = @("$($command.Name) failed with exit $code. See '$log'. No push is authorized by this result.")
            return $result
        }
    }
    Assert-StoragePrePushClean $RepositoryRoot
    $currentHead = (Invoke-PRValidationGit $RepositoryRoot @(
        'rev-parse', '--verify', '--end-of-options', 'HEAD^{commit}'
    )).Trim()
    if ($currentHead -ne $head) {
        throw 'HEAD changed during validation. Run the gate again for the actual push candidate.'
    }
    $result.Status = 'Passed'
    $result.ReadyForPush = $true
    return $result
}
