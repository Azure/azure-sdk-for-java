# Copyright (c) Microsoft Corporation. All rights reserved.
# Licensed under the MIT License.

BeforeAll {
    . (Join-Path $PSScriptRoot '..' 'Storage-PrePush-Helpers.ps1')

    function Invoke-FixturePrePush {
        param([switch]$PlanOnly)

        Invoke-StoragePrePushChecks -RepositoryRoot $TestDrive -BaseRef 'verified-pr-base' `
            -OutputDirectory $TestDrive -PlanOnly:$PlanOnly
    }
}

Describe 'Storage whole-PR pre-push quality gate' -Tag 'UnitTest' {
    BeforeEach {
        $script:Head = 'a' * 40
        $script:Base = 'b' * 40
        $script:MergeBase = 'c' * 40
        $script:Paths = @(
            'sdk/storage/azure-storage-blob/src/test/java/OlderCommitTests.java',
            'sdk/storage/azure-storage-file-share/src/main/java/NewTask.java'
        )
        foreach ($name in @('azure-storage-blob', 'azure-storage-file-share', 'azure-storage-file-datalake')) {
            $directory = Join-Path $TestDrive "sdk/storage/$name"
            New-Item -ItemType Directory -Path $directory -Force | Out-Null
            Set-Content -LiteralPath (Join-Path $directory 'pom.xml') -Value '<project/>'
        }
        Mock Invoke-PRValidationGit {
            param($RepositoryRoot, $Arguments)
            switch ($Arguments[0]) {
                'rev-parse' {
                    if ($Arguments[-1] -eq 'HEAD^{commit}') { return $script:Head }
                    return $script:Base
                }
                'merge-base' { return $script:MergeBase }
                'diff' { return '' }
                'ls-files' { return '' }
                default { throw "Unexpected Git command: $($Arguments -join ' ')" }
            }
        }
        Mock Get-PRValidationSnapshot {
            return @{
                ChangedFiles = $script:Paths
                DeletedFiles = @()
            }
        }
        Mock Get-Command {
            return [pscustomobject]@{ Source = 'mock-maven' }
        } -ParameterFilter { $Name -eq 'mvn' }
        Mock Invoke-StoragePrePushMaven { return 0 }
    }

    It 'checks packages from the whole PR, including an older commit' {
        $result = Invoke-FixturePrePush -PlanOnly
        $result.Modules | Should -Be @('azure-storage-blob', 'azure-storage-file-share')
        Should -Invoke Get-PRValidationSnapshot -Times 1 -ParameterFilter {
            $SourceCommittish -eq $script:Head -and $TargetCommittish -eq $script:MergeBase
        }
        $result.BaseCommit | Should -Be $script:Base
        $result.MergeBase | Should -Be $script:MergeBase
    }

    It 'includes renamed and deleted package inputs in scope' {
        Mock Get-PRValidationSnapshot {
            return @{
                ChangedFiles = $script:Paths
                DeletedFiles = @('sdk/storage/azure-storage-file-datalake/src/test/java/OldTests.java')
            }
        }
        (Invoke-FixturePrePush -PlanOnly).Modules |
            Should -Be @('azure-storage-blob', 'azure-storage-file-datalake', 'azure-storage-file-share')
    }

    It 'does not claim validation from a plan-only result' {
        $result = Invoke-FixturePrePush -PlanOnly
        $result.Status | Should -Be 'Planned'
        $result.ReadyForPush | Should -BeFalse
        Should -Invoke Invoke-StoragePrePushMaven -Times 0
    }

    It 'checks Spotless first without silently applying formatting' {
        $result = Invoke-FixturePrePush -PlanOnly
        $format = $result.Commands[0]
        $format.Name | Should -Be 'Formatting'
        $format.Arguments | Should -Contain 'spotless:check'
        $format.Arguments | Should -Contain '-Dspotless.skip=false'
        $format.Arguments | Should -Contain '-Dspotless.apply.skip=true'
        $format.Arguments | Should -Contain '-Dspotless.check.skip=false'
        $format.Arguments | Should -Not -Contain 'spotless:apply'
    }

    It 'compiles fresh bytecode and enables only the recurring lint checks' {
        $arguments = (Invoke-FixturePrePush -PlanOnly).Commands[1].Arguments
        foreach ($required in @(
            '-am', 'test-compile', 'spotbugs:check', 'checkstyle:check', '-DskipTests',
            '-Dspotbugs.skip=false', '-Dcheckstyle.skip=false', '-Drevapi.skip=true',
            '-Dspotbugs.failOnError=true', '-Dcheckstyle.failOnViolation=true',
            '-Dmaven.javadoc.skip=true', '-Dcodesnippet.skip=true', '-Djacoco.skip=true'
        )) {
            $arguments | Should -Contain $required
        }
        foreach ($excluded in @(
            'install', 'package', 'verify', 'test', 'revapi:check',
            'javadoc:jar', 'codesnippet:verify-codesnippet'
        )) {
            $arguments | Should -Not -Contain $excluded
        }
    }

    It 'stops after formatting fails rather than doing the expensive build' {
        Mock Invoke-StoragePrePushMaven { return 1 }
        $result = Invoke-FixturePrePush
        $result.Status | Should -Be 'Failed'
        $result.ReadyForPush | Should -BeFalse
        $result.Stages.Count | Should -Be 1
        Should -Invoke Invoke-StoragePrePushMaven -Times 1
    }

    It 'uses two reactor workers after formatting without competing builds in the same package' {
        $commands = (Invoke-FixturePrePush -PlanOnly).Commands
        $commands.Name | Should -Be @('Formatting', 'Lint', 'Javadoc', 'Snippets')
        $commands[0].Arguments | Should -Not -Contain '-T'
        foreach ($command in $commands[1..3]) {
            $index = [array]::IndexOf($command.Arguments, '-T')
            $index | Should -BeGreaterOrEqual 0
            $command.Arguments[$index + 1] | Should -Be '2'
        }
    }

    It 'checks Javadoc and snippets separately without rewriting snippets or running tests' {
        $commands = (Invoke-FixturePrePush -PlanOnly).Commands
        $commands[2].Arguments | Should -Contain 'javadoc:jar'
        $commands[2].Arguments | Should -Contain '-Dmaven.javadoc.skip=false'
        $commands[3].Arguments | Should -Contain 'codesnippet:verify-codesnippet'
        $commands[3].Arguments | Should -Contain '-Dcodesnippet.skip=false'
        foreach ($command in $commands) {
            $command.Arguments | Should -Contain '-DskipTests'
            $command.Arguments | Should -Contain '-Djacoco.skip=true'
            $command.Arguments | Should -Contain '-Drevapi.skip=true'
            foreach ($excluded in @('test', 'verify', 'install', 'package', 'codesnippet:update-codesnippet')) {
                $command.Arguments | Should -Not -Contain $excluded
            }
        }
    }

    It 'compiles Javadoc with reactor dependencies instead of cached SDK artifacts' {
        $arguments = (Invoke-FixturePrePush -PlanOnly).Commands[2].Arguments
        $arguments | Should -Contain '-am'
        $arguments | Should -Contain 'test-compile'
        $arguments | Should -Contain 'javadoc:jar'
        [array]::IndexOf($arguments, 'test-compile') |
            Should -BeLessThan ([array]::IndexOf($arguments, 'javadoc:jar'))
        foreach ($excluded in @('install', 'package', 'test')) {
            $arguments | Should -Not -Contain $excluded
        }
    }

    It 'stops at a documentation failure and never reports push readiness' -TestCases @(
        @{ Goal = 'javadoc:jar'; StageCount = 3 }
        @{ Goal = 'codesnippet:verify-codesnippet'; StageCount = 4 }
    ) {
        param($Goal, $StageCount)
        $script:FailedGoal = $Goal
        Mock Invoke-StoragePrePushMaven {
            param($MavenArguments)
            if ($MavenArguments -contains $script:FailedGoal) { return 1 }
            return 0
        }
        $result = Invoke-FixturePrePush
        $result.Status | Should -Be 'Failed'
        $result.ReadyForPush | Should -BeFalse
        $result.Stages.Count | Should -Be $StageCount
        Should -Invoke Invoke-StoragePrePushMaven -Times $StageCount
    }

    It 'does not allow a push after a later quality failure' {
        Mock Invoke-StoragePrePushMaven {
            param($MavenArguments)
            if ($MavenArguments -contains 'spotbugs:check') { return 2 }
            return 0
        }
        $result = Invoke-FixturePrePush
        $result.Status | Should -Be 'Failed'
        $result.ReadyForPush | Should -BeFalse
        $result.Stages.Count | Should -Be 2
    }

    It 'binds success to the actual HEAD and records each stage timing and log path' {
        $result = Invoke-FixturePrePush
        $result.Status | Should -Be 'Passed'
        $result.ReadyForPush | Should -BeTrue
        $result.SourceCommit | Should -Be $script:Head
        $result.Stages.Count | Should -Be 4
        foreach ($stage in $result.Stages) {
            $stage.ExitCode | Should -Be 0
            $stage.DurationSeconds | Should -BeGreaterOrEqual 0
            $stage.LogPath | Should -Be (Join-Path $TestDrive "$($stage.Name.ToLowerInvariant()).log")
        }
    }

    It 'rejects dirty source or staged changes before invoking Maven' {
        Mock Invoke-PRValidationGit { return 'changed.java' } -ParameterFilter { $Arguments[0] -eq 'diff' }
        { Invoke-FixturePrePush } | Should -Throw '*local changes*'
        Should -Invoke Invoke-StoragePrePushMaven -Times 0
    }

    It 'rejects untracked source before invoking Maven' {
        Mock Invoke-PRValidationGit { return 'new.java' } -ParameterFilter { $Arguments[0] -eq 'ls-files' }
        { Invoke-FixturePrePush } | Should -Throw '*local changes*'
        Should -Invoke Invoke-StoragePrePushMaven -Times 0
    }

    It 'rejects checks that modify the working tree' {
        Mock Invoke-StoragePrePushMaven {
            Mock Invoke-PRValidationGit { return 'modified.java' } -ParameterFilter { $Arguments[0] -eq 'diff' }
            return 0
        }
        { Invoke-FixturePrePush } | Should -Throw '*local changes*'
    }

    It 'rejects HEAD changing during validation' {
        Mock Invoke-StoragePrePushMaven {
            $script:Head = 'd' * 40
            return 0
        }
        { Invoke-FixturePrePush } | Should -Throw '*HEAD changed*'
    }

    It 'reports skills-only or tooling-only changes as not applicable, never as passed' -TestCases @(
        @{ Path = 'sdk/storage/.github/skills/example/SKILL.md' }
        @{ Path = 'sdk/storage/tools/pr-feedback/pr_feedback.py' }
    ) {
        param($Path)
        $script:Paths = @($Path)
        $result = Invoke-FixturePrePush
        $result.Status | Should -Be 'NotApplicable'
        $result.ReadyForPush | Should -BeFalse
        Should -Invoke Invoke-StoragePrePushMaven -Times 0
    }

    It 'rejects unsupported cross-SDK or global changes instead of silently narrowing scope' -TestCases @(
        @{ Path = 'sdk/parents/azure-client-sdk-parent/pom.xml' }
        @{ Path = 'sdk/search/azure-search-documents/src/main/java/Example.java' }
        @{ Path = 'pom.xml' }
        @{ Path = 'sdk/storage/pom.xml' }
    ) {
        param($Path)
        $script:Paths += $Path
        { Invoke-FixturePrePush -PlanOnly } | Should -Throw '*cross-SDK validation*'
    }

    It 'fails on a removed or unsupported package instead of reporting a false pass' {
        $script:Paths = @('sdk/storage/missing/src/main/java/Removed.java')
        { Invoke-FixturePrePush -PlanOnly } | Should -Throw '*appropriate CI validation*'
    }
}
