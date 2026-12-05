Describe 'Invoke-AutoReleasePackageStatus' -Tag 'UnitTest' {
    BeforeAll {
        $scriptPath = Join-Path $PSScriptRoot '..' '..' 'pipelines' 'scripts' 'Invoke-AutoReleasePackageStatus.ps1'
        $javaScripts = New-Item -ItemType Directory -Path (Join-Path $TestDrive 'pipelines' 'scripts') -Force
        $sharedScripts = New-Item -ItemType Directory -Path (Join-Path $TestDrive 'common' 'scripts') -Force
        Copy-Item -LiteralPath $scriptPath -Destination $javaScripts.FullName
        $script:adapter = Join-Path $javaScripts.FullName 'Invoke-AutoReleasePackageStatus.ps1'
        foreach ($name in 'Get-PackageApprovalStatus', 'Mark-PackageReleased') {
            @'
param($PackageInfoFiles, $AzSdkExePath)
[pscustomobject]@{
    Command = $MyInvocation.MyCommand.Name
    Paths = $PackageInfoFiles
    Cli = $AzSdkExePath
}
'@ | Set-Content -LiteralPath (Join-Path $sharedScripts.FullName "$name.ps1")
        }
    }

    It 'passes only the filtered PackageInfo files to <Command>' -TestCases @(
        @{ Operation = 'CheckPackageApproval'; Command = 'Get-PackageApprovalStatus.ps1' }
        @{ Operation = 'MarkPackagesReleased'; Command = 'Mark-PackageReleased.ps1' }
    ) {
        param($Operation, $Command)

        $packageInfo = New-Item -ItemType Directory -Path (Join-Path $TestDrive $Operation 'PackageInfo') -Force
        $selected = Join-Path $packageInfo.FullName 'azure-example.json'
        '{"Name":"azure-example","Version":"1.0.0"}' | Set-Content -LiteralPath $selected
        '{}' | Set-Content -LiteralPath (Join-Path $packageInfo.Parent.FullName 'not-selected.json')

        $result = & $script:adapter -Operation $Operation -PackageInfoDirectory $packageInfo.FullName -AzSdkExePath 'test-azsdk'

        $result.Command | Should -Be $Command
        $result.Paths.Count | Should -Be 1
        $result.Paths[0] | Should -Be $selected
        $result.Cli | Should -Be 'test-azsdk'
    }

    It 'fails when no release candidate metadata is available' {
        $packageInfo = New-Item -ItemType Directory -Path (Join-Path $TestDrive 'empty')

        { & $script:adapter -Operation CheckPackageApproval -PackageInfoDirectory $packageInfo.FullName -AzSdkExePath 'test-azsdk' } |
            Should -Throw '*No auto-release package info files found*'
    }
}
