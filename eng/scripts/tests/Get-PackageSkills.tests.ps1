# Copyright (c) Microsoft Corporation. All rights reserved.
# Licensed under the MIT License.

BeforeAll {
    $script:Discovery = Join-Path $PSScriptRoot '..' 'Get-PackageSkills.ps1'

    function Set-SkillFixture {
        param([string]$RelativePath, [string]$Content = '# Fixture skill')

        $file = Join-Path $script:Fixture $RelativePath
        New-Item -ItemType Directory -Path (Split-Path $file -Parent) -Force | Out-Null
        Set-Content -LiteralPath $file -Value $Content
    }

    function Invoke-SkillDiscovery {
        param([string]$Path = 'sdk/storage/azure-storage-blob')

        & $script:Discovery -Path $Path -RepositoryRoot $script:Fixture | ConvertFrom-Json
    }
}

Describe 'Scoped package skill discovery' -Tag 'UnitTest' {
    BeforeEach {
        $script:Fixture = Join-Path $TestDrive ([guid]::NewGuid().ToString('N'))
        foreach ($directory in @(
            'sdk/storage/azure-storage-blob',
            'sdk/storage/azure-storage-queue',
            'sdk/storage2/azure-storage-blob',
            'sdk/search/azure-search-documents'
        )) {
            New-Item -ItemType Directory -Path (Join-Path $script:Fixture $directory) -Force | Out-Null
        }
    }

    It 'returns empty arrays when optional skill directories are absent' {
        $result = Invoke-SkillDiscovery
        $result.serviceDirectory | Should -Be 'sdk/storage'
        $result.packageDirectory | Should -Be 'sdk/storage/azure-storage-blob'
        $result.serviceSkills.Count | Should -Be 0
        $result.packageSkills.Count | Should -Be 0
        $result.serviceSkills.GetType().IsArray | Should -BeTrue
        $result.packageSkills.GetType().IsArray | Should -BeTrue
    }

    It 'preserves package-only discovery when no service skills exist' {
        $path = 'sdk/search/azure-search-documents/.github/skills/search-guide/SKILL.md'
        Set-SkillFixture $path

        $result = Invoke-SkillDiscovery 'sdk/search/azure-search-documents'
        $result.serviceSkills.Count | Should -Be 0
        $result.packageSkills | Should -Be @($path)
        $result.packageSkills.GetType().IsArray | Should -BeTrue
    }

    It 'finds service skills when no package skills exist' {
        $path = 'sdk/storage/.github/skills/parity/SKILL.md'
        Set-SkillFixture $path

        $result = Invoke-SkillDiscovery 'sdk/storage/azure-storage-queue'
        $result.serviceSkills | Should -Be @($path)
        $result.serviceSkills.GetType().IsArray | Should -BeTrue
        $result.packageSkills.Count | Should -Be 0
    }

    It 'returns both scopes separately without hiding duplicate skill names' {
        $service = 'sdk/storage/.github/skills/guide/SKILL.md'
        $package = 'sdk/storage/azure-storage-blob/.github/skills/guide/SKILL.md'
        Set-SkillFixture $service
        Set-SkillFixture $package

        $result = Invoke-SkillDiscovery
        $result.serviceSkills | Should -Be @($service)
        $result.packageSkills | Should -Be @($package)
    }

    It 'supports service-wide tasks without scanning package skill directories' {
        $service = 'sdk/storage/.github/skills/changelog/SKILL.md'
        Set-SkillFixture $service
        Set-SkillFixture 'sdk/storage/azure-storage-blob/.github/skills/blob-guide/SKILL.md'

        $result = Invoke-SkillDiscovery 'sdk/storage'
        $result.packageDirectory | Should -BeNullOrEmpty
        $result.serviceSkills | Should -Be @($service)
        $result.packageSkills.Count | Should -Be 0
    }

    It 'does not discover sibling packages or similarly named services' {
        Set-SkillFixture 'sdk/storage/azure-storage-queue/.github/skills/queue-guide/SKILL.md'
        Set-SkillFixture 'sdk/storage2/.github/skills/other-storage/SKILL.md'
        Set-SkillFixture 'sdk/search/.github/skills/search-guide/SKILL.md'

        $result = Invoke-SkillDiscovery
        $result.serviceSkills.Count | Should -Be 0
        $result.packageSkills.Count | Should -Be 0
    }

    It 'does not recursively discover references or incomplete skill folders' {
        $path = 'sdk/storage/.github/skills/guide/SKILL.md'
        Set-SkillFixture $path
        Set-SkillFixture 'sdk/storage/.github/skills/SKILL.md'
        Set-SkillFixture 'sdk/storage/.github/skills/guide/references/nested/SKILL.md'
        Set-SkillFixture 'sdk/storage/.github/skills/incomplete/README.md'

        (Invoke-SkillDiscovery).serviceSkills | Should -Be @($path)
    }

    It 'returns a stable ordinal ordering in each scope' {
        foreach ($name in @('zeta', 'Alpha', 'beta')) {
            Set-SkillFixture "sdk/storage/.github/skills/$name/SKILL.md"
            Set-SkillFixture "sdk/storage/azure-storage-blob/.github/skills/$name/SKILL.md"
        }
        $result = Invoke-SkillDiscovery
        $result.serviceSkills | Should -Be @(
            'sdk/storage/.github/skills/Alpha/SKILL.md',
            'sdk/storage/.github/skills/beta/SKILL.md',
            'sdk/storage/.github/skills/zeta/SKILL.md'
        )
        $result.packageSkills | Should -Be @(
            'sdk/storage/azure-storage-blob/.github/skills/Alpha/SKILL.md',
            'sdk/storage/azure-storage-blob/.github/skills/beta/SKILL.md',
            'sdk/storage/azure-storage-blob/.github/skills/zeta/SKILL.md'
        )
        $first = & $script:Discovery -Path 'sdk/storage/azure-storage-blob' -RepositoryRoot $script:Fixture
        $second = & $script:Discovery -Path 'sdk/storage/azure-storage-blob' -RepositoryRoot $script:Fixture
        $first | Should -BeExactly $second
    }

    It 'accepts absolute directory paths and normalizes relative segments' {
        $path = 'sdk/storage/.github/skills/guide/SKILL.md'
        Set-SkillFixture $path
        $absolute = Join-Path $script:Fixture 'sdk/storage/azure-storage-blob'

        (Invoke-SkillDiscovery $absolute).serviceSkills | Should -Be @($path)
        (Invoke-SkillDiscovery 'sdk/storage/../storage/azure-storage-blob').serviceSkills |
            Should -Be @($path)
    }

    It 'resolves paths against RepositoryRoot rather than the working directory' {
        Set-SkillFixture 'sdk/storage/.github/skills/guide/SKILL.md'
        Push-Location $TestDrive
        try {
            (Invoke-SkillDiscovery).serviceSkills.Count | Should -Be 1
        }
        finally {
            Pop-Location
        }
    }

    It 'defaults to the repository containing the script' {
        $copy = Join-Path $script:Fixture 'eng/scripts/Get-PackageSkills.ps1'
        New-Item -ItemType Directory -Path (Split-Path $copy -Parent) -Force | Out-Null
        Copy-Item -LiteralPath $script:Discovery -Destination $copy
        Set-SkillFixture 'sdk/storage/.github/skills/guide/SKILL.md'

        $result = & $copy -Path 'sdk/storage' | ConvertFrom-Json
        $result.serviceDirectory | Should -Be 'sdk/storage'
        $result.serviceSkills.Count | Should -Be 1
    }

    It 'does not execute discovered skill content' {
        Set-SkillFixture 'sdk/storage/.github/skills/guide/SKILL.md' 'throw "Do not execute skills"'
        (Invoke-SkillDiscovery).serviceSkills.Count | Should -Be 1
    }

    It 'rejects invalid target <Path>' -TestCases @(
        @{ Path = '.' }
        @{ Path = 'sdk' }
        @{ Path = 'sdk/missing' }
        @{ Path = 'sdk/storage/missing' }
        @{ Path = 'sdk/storage/azure-storage-blob/src' }
        @{ Path = 'sdk/storage/.github' }
        @{ Path = '../outside' }
    ) {
        param($Path)
        { Invoke-SkillDiscovery $Path } | Should -Throw
    }

    It 'rejects an absolute target outside RepositoryRoot' {
        $outside = Join-Path $TestDrive 'outside/sdk/storage'
        New-Item -ItemType Directory -Path $outside -Force | Out-Null
        { Invoke-SkillDiscovery $outside } | Should -Throw '*inside RepositoryRoot*'
    }

    It 'rejects a file where a service directory is required' {
        Set-SkillFixture 'sdk/not-a-service'
        { Invoke-SkillDiscovery 'sdk/not-a-service' } | Should -Throw '*directory does not exist*'
    }
}
