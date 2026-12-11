# Copyright (c) Microsoft Corporation. All rights reserved.
# Licensed under the MIT License.

BeforeAll {
    $script:ScriptsDirectory = Split-Path $PSScriptRoot -Parent
    . (Join-Path $script:ScriptsDirectory 'patchhelpers.ps1')
    . (Join-Path $script:ScriptsDirectory '../common/scripts/Helpers/PSModule-Helpers.ps1')
    Import-Module powershell-yaml
}

Describe 'Prepare pipeline options' {
    It 'binds the boolean queue option <Name>=<Enabled> as a PowerShell switch' -TestCases @(
        @{ Name = 'IncrementMinorVersion'; Enabled = $false }
        @{ Name = 'IncrementMinorVersion'; Enabled = $true }
        @{ Name = 'IncludeAzureIdentity'; Enabled = $false }
        @{ Name = 'IncludeAzureIdentity'; Enabled = $true }
    ) {
        param($Name, $Enabled)

        $pipelinePath = Join-Path $script:ScriptsDirectory '../pipelines/patch-release-prepare.yml'
        $pipeline = Get-Content -LiteralPath $pipelinePath -Raw | ConvertFrom-Yaml
        $parameter = $pipeline.parameters | Where-Object name -EQ $Name
        $parameter.type | Should -Be 'boolean'
        $parameter.default | Should -BeOfType ([bool])
        $parameter.default | Should -BeFalse
        $step = $pipeline.extends.parameters.stages[0].jobs[0].steps |
            Where-Object { $_.inputs.filePath -eq 'eng/scripts/Generate-Patches-For-Automatic-Releases.ps1' }
        $expression = '${{ parameters.' + $Name + ' }}'
        $argumentTemplate = '-{0}:${1}' -f $Name, $expression
        $switchMatch = [regex]::Match($step.inputs.arguments, [regex]::Escape($argumentTemplate) + '(?=\s|$)')
        $switchMatch.Success | Should -BeTrue
        $argument = $switchMatch.Value.Replace($expression, $Enabled.ToString())
        $binding = [scriptblock]::Create("& { param([switch]`$$Name) `$$Name.IsPresent } $argument")

        & $binding | Should -Be $Enabled
    }
}

Describe 'Generate-Patches-For-Automatic-Releases version forwarding' {
    BeforeEach {
        $global:LASTEXITCODE = 0
        $script:FixtureRoot = Join-Path $TestDrive 'repo'
        $fixtureScripts = Join-Path $script:FixtureRoot 'eng/scripts'
        foreach ($directory in @(
            'eng/scripts',
            'eng/common/scripts/Helpers',
            'eng/pipelines',
            'sdk/example/azure-example-first',
            'sdk/example/azure-example-second'
        )) {
            New-Item -ItemType Directory -Path (Join-Path $script:FixtureRoot $directory) -Force | Out-Null
        }
        foreach ($name in @(
            'Generate-Patches-For-Automatic-Releases.ps1',
            'Update-Artifacts-List-For-Patch-Release.ps1',
            'generatepatch.ps1'
        )) {
            Copy-Item -LiteralPath (Join-Path $script:ScriptsDirectory $name) -Destination $fixtureScripts
        }
        # Load real helpers once above so entry-point imports do not replace the safety mocks.
        foreach ($path in @(
            'eng/common/scripts/common.ps1',
            'eng/common/scripts/Helpers/PSModule-Helpers.ps1',
            'eng/scripts/bomhelpers.ps1',
            'eng/scripts/patchhelpers.ps1'
        )) {
            Set-Content -LiteralPath (Join-Path $script:FixtureRoot $path) -Value ''
        }

        $script:PackagesPath = Join-Path $script:FixtureRoot 'eng/pipelines/patch-release.yml'
        @'
extends:
  parameters:
    artifacts: []
'@ | Set-Content -LiteralPath $script:PackagesPath
        @'
com.azure:azure-example-first
com.azure:azure-example-second
'@ | Set-Content -LiteralPath (Join-Path $script:FixtureRoot 'eng/pipelines/patch_release_client.txt')
        @'
extends:
  parameters:
    ServiceDirectory: example
    artifacts:
      - name: azure-example-first
        groupId: com.azure
      - name: azure-example-second
        groupId: com.azure
'@ | Set-Content -LiteralPath (Join-Path $script:FixtureRoot 'sdk/example/ci.yml')
        foreach ($name in @('azure-example-first', 'azure-example-second')) {
            '<project><version>9.0.0-beta.2</version></project>' |
                Set-Content -LiteralPath (Join-Path $script:FixtureRoot "sdk/example/$name/pom.xml")
        }
        $script:StableVersions = @{
            'azure-example-first' = '1.0.4'
            'azure-example-second' = '2.3.8'
        }
        $first = [ArtifactInfo]::new('azure-example-first', 'com.azure', '1.0.4')
        $first.Dependencies = @{ 'azure-core' = '1.0.0' }
        $second = [ArtifactInfo]::new('azure-example-second', 'com.azure', '2.3.8')
        $second.Dependencies = @{ 'azure-example-first' = '1.0.4' }
        $script:TestArtifactInfos = @{
            'azure-example-first' = $first
            'azure-example-second' = $second
            'azure-core' = [ArtifactInfo]::new('azure-core', 'com.azure', '2.0.0')
        }

        Mock git { $global:LASTEXITCODE = 0 }
        Mock python { $global:LASTEXITCODE = 0 }
        Mock Install-ModuleIfNotInstalled { Get-Module powershell-yaml }
        Mock GetRemoteName { 'origin' }
        Mock GetBranchName { 'release/patch/test' }
        Mock GetCurrentBranchName { 'release/patch/test' }
        Mock UpdateDependencies {}
        Mock NormalizeVersionFileForPatching {}
        Mock LogError { throw $Error[0] }
        $testArtifactInfos = $script:TestArtifactInfos
        $stableVersions = $script:StableVersions
        $fixtureRoot = $script:FixtureRoot
        Mock GetVersionInfoForMavenArtifact ({
            param($ArtifactId, $GroupId)
            $testArtifactInfos[$ArtifactId]
        }.GetNewClosure())
        Mock GetVersionInfoForAnArtifactId ({
            param($ArtifactId, $GroupId)
            [MavenArtifactInfo]::new($ArtifactId, $stableVersions[$ArtifactId], '9.0.0-beta.2', $GroupId)
        }.GetNewClosure())
        Mock GeneratePatch ({
            param($PatchInfo)
            if ($PatchInfo.ArtifactId -eq 'azure-example-first') {
                '<project><version>2.3.8</version></project>' |
                    Set-Content -LiteralPath (Join-Path $fixtureRoot 'sdk/example/azure-example-second/pom.xml')
            }
        }.GetNewClosure())
    }

    It 'uses consistent <Mode> targets in selection, sibling overrides, and preparation' -TestCases @(
        @{ Mode = 'omitted'; Minor = $false; First = '1.0.5'; Second = '2.3.9' }
        @{ Mode = 'explicit false'; Minor = $false; First = '1.0.5'; Second = '2.3.9' }
        @{ Mode = 'minor'; Minor = $true; First = '1.1.0'; Second = '2.4.0' }
    ) {
        param($Mode, $Minor, $First, $Second)

        $arguments = @{
            SourcesDirectory = $script:FixtureRoot
            PackagesYmlPath = $script:PackagesPath
            UseCurrentBranch = $true
        }
        if ($Mode -ne 'omitted') {
            $arguments.IncrementMinorVersion = $Minor
        }
        & (Join-Path $script:FixtureRoot 'eng/scripts/Generate-Patches-For-Automatic-Releases.ps1') @arguments

        $script:TestArtifactInfos['azure-example-first'].FutureReleasePatchVersion | Should -Be $First
        $script:TestArtifactInfos['azure-example-second'].FutureReleasePatchVersion | Should -Be $Second
        $packages = Get-Content -LiteralPath $script:PackagesPath -Raw | ConvertFrom-Yaml
        $packages.extends.parameters.artifacts.name | Should -Be @('azure-example-first', 'azure-example-second')
        Should -Invoke GeneratePatch -Times 2 -Exactly -ParameterFilter {
            $IncrementMinorVersion.IsPresent -eq $Minor -and $UseCurrentBranch -and
            $PatchVersionOverrides['com.azure:azure-example-first'] -eq $First -and
            $PatchVersionOverrides['com.azure:azure-example-second'] -eq $Second
        }
        Should -Invoke GeneratePatch -Times 1 -Exactly -ParameterFilter {
            $PatchInfo.ArtifactId -eq 'azure-example-second' -and
            $PatchInfo.CurrentPomFileVersion -eq '9.0.0-beta.2'
        }
        Should -Invoke python -Times 1 -Exactly
    }

    It 'selects azure-identity only when opted in and out of date (opt-in: <Include>, dependency: <CoreVersion>)' -TestCases @(
        @{ Include = $false; CoreVersion = '1.0.0'; Expected = $false }
        @{ Include = $true; CoreVersion = '1.0.0'; Expected = $true }
        @{ Include = $true; CoreVersion = '2.0.0'; Expected = $false }
    ) {
        param($Include, $CoreVersion, $Expected)

        $names = @('azure-identity-broker', 'azure-identity-extensions')
        $names | ForEach-Object { "com.azure:$_" } |
            Set-Content -LiteralPath (Join-Path $script:FixtureRoot 'eng/pipelines/patch_release_client.txt')
        $artifacts = foreach ($name in $names + 'azure-identity') {
            $info = [ArtifactInfo]::new($name, 'com.azure', '1.0.4')
            $info.Dependencies = @{ 'azure-core' = if ($name -eq 'azure-identity') { $CoreVersion } else { '1.0.0' } }
            $script:TestArtifactInfos[$name] = $info
            $script:StableVersions[$name] = $info.LatestGAOrPatchVersion
            [ordered]@{ name = $name; groupId = 'com.azure' }
        }
        @{ extends = @{ parameters = @{ ServiceDirectory = 'example'; artifacts = $artifacts } } } |
            ConvertTo-Yaml | Set-Content -LiteralPath (Join-Path $script:FixtureRoot 'sdk/example/ci.yml')

        & (Join-Path $script:FixtureRoot 'eng/scripts/Generate-Patches-For-Automatic-Releases.ps1') `
            -SourcesDirectory $script:FixtureRoot -PackagesYmlPath $script:PackagesPath -UseCurrentBranch -IncludeAzureIdentity:$Include

        $expectedNames = if ($Expected) { $names + 'azure-identity' } else { $names }
        $packages = Get-Content -LiteralPath $script:PackagesPath -Raw | ConvertFrom-Yaml
        $packages.extends.parameters.artifacts.name | Should -Be $expectedNames
        Should -Invoke GeneratePatch -Times ([int]$Expected) -Exactly -ParameterFilter {
            $PatchInfo.ArtifactId -eq 'azure-identity' -and $PatchVersionOverrides['com.azure:azure-identity'] -eq '1.0.5'
        }
    }
}
