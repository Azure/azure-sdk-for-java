# Copyright (c) Microsoft Corporation. All rights reserved.
# Licensed under the MIT License.

BeforeAll {
    # Load only the helper; running the entry point would start the patch workflow.
    $scriptPath = Join-Path $PSScriptRoot '../Generate-Patch.ps1'
    $ast = [System.Management.Automation.Language.Parser]::ParseFile($scriptPath, [ref]$null, [ref]$null)
    $helper = $ast.Find({
        param($node)
        $node -is [System.Management.Automation.Language.FunctionDefinitionAst] -and
            $node.Name -eq 'RestoreServiceTestResources'
    }, $false)
    . ([scriptblock]::Create($helper.Extent.Text))

    function Invoke-FixtureGit($Repository, $GitArguments) {
        git -C $Repository @GitArguments
        if ($LASTEXITCODE -ne 0) {
            throw "Fixture git $($GitArguments -join ' ') failed."
        }
    }
}

Describe 'RestoreServiceTestResources' {
    It 'restores the release templates for <Case>' -TestCases @(
        @{ Case = 'JSON to Bicep'; Release = @('bicep'); Current = @('json') }
        @{ Case = 'Bicep to JSON'; Release = @('json'); Current = @('bicep') }
        @{ Case = 'both at the tag'; Release = @('json', 'bicep'); Current = @('bicep') }
        @{ Case = 'neither in either tree'; Release = @(); Current = @() }
        @{ Case = 'only on the current branch'; Release = @(); Current = @('bicep') }
    ) {
        param($Case, $Release, $Current)

        $repository = (New-Item -ItemType Directory -Path (Join-Path $TestDrive $Case)).FullName
        $servicePath = (New-Item -ItemType Directory -Path (Join-Path $repository 'sdk/example') -Force).FullName
        $unrelated = Join-Path $servicePath 'sample.bicep'
        Invoke-FixtureGit $repository @('init', '-q')

        foreach ($extension in $Release) {
            Set-Content -LiteralPath (Join-Path $servicePath "test-resources.$extension") -Value 'release'
        }
        Set-Content -LiteralPath $unrelated -Value 'release'
        Invoke-FixtureGit $repository @('add', '-A')
        Invoke-FixtureGit $repository @('-c', 'user.name=Test', '-c', 'user.email=test@example.invalid',
            '-c', 'commit.gpgsign=false', 'commit', '-qm', 'release')
        Invoke-FixtureGit $repository @('tag', 'test-release')

        foreach ($extension in $Release) {
            Remove-Item -LiteralPath (Join-Path $servicePath "test-resources.$extension")
        }
        foreach ($extension in $Current) {
            Set-Content -LiteralPath (Join-Path $servicePath "test-resources.$extension") -Value 'current'
        }
        Set-Content -LiteralPath $unrelated -Value 'current'
        Invoke-FixtureGit $repository @('add', '-A')
        Invoke-FixtureGit $repository @('-c', 'user.name=Test', '-c', 'user.email=test@example.invalid',
            '-c', 'commit.gpgsign=false', 'commit', '-qm', 'current')

        RestoreServiceTestResources $repository example test-release

        $indexPaths = @(Invoke-FixtureGit $repository @('ls-files'))
        foreach ($extension in 'json', 'bicep') {
            $path = Join-Path $servicePath "test-resources.$extension"
            if ($extension -in $Release) {
                $indexPaths | Should -Contain "sdk/example/test-resources.$extension"
                Invoke-FixtureGit $repository @('show', ":sdk/example/test-resources.$extension") | Should -Be 'release'
                Get-Content -LiteralPath $path | Should -Be 'release'
            } else {
                $indexPaths | Should -Not -Contain "sdk/example/test-resources.$extension"
                $path | Should -Not -Exist
            }
        }
        Get-Content -LiteralPath $unrelated | Should -Be 'current'
    }

    It 'restores nested Key Vault templates and removes the newer format' {
        $repository = (New-Item -ItemType Directory -Path (Join-Path $TestDrive 'keyvault-repo')).FullName
        $nested = (New-Item -ItemType Directory -Path (Join-Path $repository 'sdk/keyvault/test-resources') -Force).FullName
        Invoke-FixtureGit $repository @('init', '-q')
        Set-Content -LiteralPath (Join-Path $nested 'test-resources.json') -Value 'release'
        Invoke-FixtureGit $repository @('add', '-A')
        Invoke-FixtureGit $repository @('-c', 'user.name=Test', '-c', 'user.email=test@example.invalid',
            '-c', 'commit.gpgsign=false', 'commit', '-qm', 'release')
        Invoke-FixtureGit $repository @('tag', 'test-release')

        Remove-Item -LiteralPath (Join-Path $nested 'test-resources.json')
        Set-Content -LiteralPath (Join-Path $nested 'test-resources.bicep') -Value 'current'
        Invoke-FixtureGit $repository @('add', '-A')
        Invoke-FixtureGit $repository @('-c', 'user.name=Test', '-c', 'user.email=test@example.invalid',
            '-c', 'commit.gpgsign=false', 'commit', '-qm', 'current')

        RestoreServiceTestResources $repository keyvault test-release

        Get-Content -LiteralPath (Join-Path $nested 'test-resources.json') | Should -Be 'release'
        Join-Path $nested 'test-resources.bicep' | Should -Not -Exist
        @(Invoke-FixtureGit $repository @('ls-files')) | Should -Not -Contain 'sdk/keyvault/test-resources/test-resources.bicep'
    }
}
