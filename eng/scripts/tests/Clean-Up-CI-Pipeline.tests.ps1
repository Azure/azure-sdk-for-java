# Copyright (c) Microsoft Corporation. All rights reserved.
# Licensed under the MIT License.

BeforeAll {
    Import-Module powershell-yaml -ErrorAction Stop
    $script:EngineeringRoot = Resolve-Path (Join-Path $PSScriptRoot '..' '..')
    $script:Cleanup = Join-Path $script:EngineeringRoot 'pipelines/scripts/Clean-Up-CI-Pipeline.ps1'
}

Describe 'CI pipeline cleanup' -Tag 'UnitTest' {
    BeforeEach {
        $testDirectory = Join-Path $TestDrive ([Guid]::NewGuid().ToString())
        $script:Repository = Join-Path $testDirectory 'repo'
        $script:Cache = Join-Path $testDirectory 'cache'
        $script:Artifact = Join-Path $script:Cache 'com/azure/azure-core'
        foreach ($directory in @(
            'sdk/service/module/src/main/java'
            'sdk/service/module/target/nested/target'
            'sdk/service/dependency/target'
            'target'
            '.assets/recordings'
            'troubleshooting'
        )) {
            New-Item -ItemType Directory -Path (Join-Path $script:Repository $directory) -Force | Out-Null
        }
        foreach ($version in @('1.0.0', '2.0.0-beta.1')) {
            New-Item -ItemType Directory -Path (Join-Path $script:Artifact $version) -Force | Out-Null
        }
        Set-Content -LiteralPath (Join-Path $script:Repository 'pom.xml') -Value '<project/>'
        Set-Content -LiteralPath (Join-Path $script:Repository 'sdk/service/module/src/main/java/Client.java') -Value 'source'
        Set-Content -LiteralPath (Join-Path $script:Repository 'troubleshooting/test-proxy.log') -Value 'diagnostics'
        Set-Content -LiteralPath (Join-Path $script:Artifact 'maven-metadata-central.xml') `
            -Value '<metadata><versioning><versions><version>1.0.0</version></versions></versioning></metadata>'
        Set-Content -LiteralPath (Join-Path $script:Artifact 'maven-metadata-local.xml') `
            -Value '<metadata><versioning><versions><version>2.0.0-beta.1</version></versions></versioning></metadata>'
    }

    It 'removes built cache entries, all generated targets, and assets while preserving source and diagnostics' {
        & $script:Cleanup -RepositoryRoot $script:Repository -MavenCacheFolder $script:Cache

        @(Get-ChildItem -LiteralPath $script:Repository -Directory -Filter target -Recurse).Count | Should -Be 0
        Test-Path -LiteralPath (Join-Path $script:Repository '.assets') | Should -BeFalse
        Get-Content -LiteralPath (Join-Path $script:Repository 'sdk/service/module/src/main/java/Client.java') |
            Should -Be 'source'
        Get-Content -LiteralPath (Join-Path $script:Repository 'troubleshooting/test-proxy.log') |
            Should -Be 'diagnostics'
        Test-Path -LiteralPath (Join-Path $script:Artifact '1.0.0') | Should -BeTrue
        Test-Path -LiteralPath (Join-Path $script:Artifact '2.0.0-beta.1') | Should -BeFalse
        Test-Path -LiteralPath (Join-Path $script:Artifact 'maven-metadata-local.xml') | Should -BeFalse

        # A second cleanup must also work when targets and assets are already absent.
        { & $script:Cleanup -RepositoryRoot $script:Repository -MavenCacheFolder $script:Cache } |
            Should -Not -Throw
    }

    It 'warns about cache failures but still cleans the repository' {
        Set-Content -LiteralPath (Join-Path $script:Artifact 'maven-metadata-central.xml') -Value '<invalid'

        $output = & $script:Cleanup -RepositoryRoot $script:Repository -MavenCacheFolder $script:Cache 6>&1

        ($output | Out-String) | Should -Match '##vso\[task\.logissue type=warning\]Maven cache cleanup failed:'
        ($output | Out-String) | Should -Match '##vso\[task\.complete result=SucceededWithIssues;\]'
        @(Get-ChildItem -LiteralPath $script:Repository -Directory -Filter target -Recurse).Count | Should -Be 0
        Test-Path -LiteralPath (Join-Path $script:Repository '.assets') | Should -BeFalse
    }

    It 'refuses to delete directories outside an SDK repository' {
        {
            & $script:Cleanup -RepositoryRoot $TestDrive -MavenCacheFolder $script:Cache
        } | Should -Throw '*Not an SDK repository root*'
        Test-Path -LiteralPath (Join-Path $script:Repository 'target') | Should -BeTrue
    }

    It 'surfaces repository deletion errors instead of claiming success' {
        Mock Remove-Item { throw 'target is locked' } -ParameterFilter { $LiteralPath -like '*target' }

        {
            & $script:Cleanup -RepositoryRoot $script:Repository -MavenCacheFolder $script:Cache
        } | Should -Throw '*target is locked*'
    }

    It 'uses a single cleanup task and keeps the default success-only condition' {
        $template = Get-Content (
            Join-Path $script:EngineeringRoot 'pipelines/templates/steps/post-job-cleanup.yml'
        ) -Raw | ConvertFrom-Yaml -Ordered
        $template.steps.Count | Should -Be 1
        $template.steps[0].inputs.filePath | Should -Be 'eng/pipelines/scripts/Clean-Up-CI-Pipeline.ps1'
        $template.steps[0].condition | Should -BeNullOrEmpty
    }
}
