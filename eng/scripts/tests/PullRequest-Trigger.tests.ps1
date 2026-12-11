# Copyright (c) Microsoft Corporation. All rights reserved.
# Licensed under the MIT License.

BeforeAll {
    $script:RepositoryRoot = Resolve-Path (Join-Path $PSScriptRoot '..' '..' '..')
    . (Join-Path $script:RepositoryRoot 'eng/common/scripts/Package-Properties.ps1')
    . (Join-Path $script:RepositoryRoot 'eng/scripts/Language-Settings.ps1')

    function Get-YamlSequence {
        param(
            [Parameter(Mandatory = $true)]
            [string]$Path,

            [Parameter(Mandatory = $true)]
            [string[]]$KeyPath
        )

        $lines = @(Get-Content -LiteralPath $Path)
        $blockStart = 0
        $blockEnd = $lines.Count
        $parentIndent = -1

        foreach ($key in $KeyPath) {
            $keyLine = $null
            for ($lineIndex = $blockStart; $lineIndex -lt $blockEnd; $lineIndex++) {
                if ($lines[$lineIndex] -match "^(\s*)$([regex]::Escape($key)):\s*(?:#.*)?$" -and
                    $Matches[1].Length -gt $parentIndent) {
                    $keyLine = $lineIndex
                    $parentIndent = $Matches[1].Length
                    break
                }
            }

            if ($null -eq $keyLine) {
                throw "Could not find YAML key path '$($KeyPath -join '.')' in '$Path'."
            }

            $blockStart = $keyLine + 1
            $blockEnd = $lines.Count
            for ($lineIndex = $blockStart; $lineIndex -lt $lines.Count; $lineIndex++) {
                if ($lines[$lineIndex] -match '^(\s*)\S') {
                    $indent = $Matches[1].Length
                    $isIndentlessSequenceItem = $indent -eq $parentIndent -and
                        $lines[$lineIndex] -match '^\s*-\s+'
                    if ($isIndentlessSequenceItem) {
                        continue
                    }
                    if ($indent -le $parentIndent) {
                        $blockEnd = $lineIndex
                        break
                    }
                }
            }

            if ($blockEnd -le $blockStart) {
                return @()
            }
        }

        return @(
            $lines[$blockStart..($blockEnd - 1)] |
                ForEach-Object {
                    if ($_ -match '^\s*-\s+([^#]+?)(?:\s+#.*)?$') {
                        $Matches[1].Trim().Trim("'`"")
                    }
                }
        )
    }

    $script:PullRequestPath = Join-Path $script:RepositoryRoot 'eng/pipelines/pullrequest.yml'
    $script:ExpectedBranches = @(
        'main',
        'feature/*',
        'hotfix/*',
        'release/*'
    )
    $script:RootDocuments = @(
        'AGENTS.md',
        'CODE_OF_CONDUCT.md',
        'CONTRIBUTING.md',
        'LICENSE.txt',
        'NOTICE.txt',
        'README.md',
        'SECURITY.md',
        'SUPPORT.md'
    )
    $script:ExpectedStaticTriggerExclusions = @(
        '.github/skills/**',
        '**/.github/skills/**',
        'docs/**'
    ) + $script:RootDocuments
    $script:ExpectedPackageExclusions = @('docs/') + $script:RootDocuments + @(
        'eng/versioning/external_dependencies.txt',
        'eng/versioning/version_client.txt',
        'eng/versioning/version_java_files.txt',
        'sdk/batch/microsoft-azure-batch/',
        'sdk/boms/',
        'sdk/cosmos/',
        'sdk/eventhubs/microsoft-azure-eventhubs/',
        'sdk/eventhubs/microsoft-azure-eventhubs-eph/',
        'sdk/servicebus/microsoft-azure-servicebus/',
        'sdk/spring/'
    )
    $script:TriggerExclusions = Get-YamlSequence -Path $script:PullRequestPath -KeyPath @('pr', 'paths', 'exclude')
    $script:PackageExclusions = Get-YamlSequence `
        -Path $script:PullRequestPath -KeyPath @('extends', 'parameters', 'ExcludePaths')
    $script:StorageSkillPaths = @(
        'sdk/storage/.github/skills/README.md',
        'sdk/storage/.github/skills/azure-storage-stg-parity/SKILL.md',
        'sdk/storage/.github/skills/example/references/details.md',
        'sdk/storage/.github/skills/example/scripts/check.ps1',
        'sdk/storage/azure-storage-blob/.github/skills/example/SKILL.md',
        'sdk/storage/azure-storage-queue/.github/skills/example/references/details.md'
    )
    $script:RootSkillPaths = @(
        '.github/skills/find-package-skill/SKILL.md',
        '.github/skills/example/references/details.md',
        '.github/skills/example/scripts/check.ps1'
    )
    $script:OtherSkillPaths = @(
        'sdk/search/.github/skills/example/SKILL.md',
        'sdk/search/azure-search-documents/.github/skills/example/SKILL.md',
        'samples/example/.github/skills/example/SKILL.md'
    )
}

Describe 'Pull request trigger contracts' -Tag 'UnitTest' {
    It 'keeps Check Spelling branches aligned with the Java PR pipeline' {
        $workflowBranches = Get-YamlSequence `
            -Path (Join-Path $script:RepositoryRoot '.github/workflows/check-spelling.yml') `
            -KeyPath @('on', 'pull_request', 'branches')
        $pullRequestBranches = Get-YamlSequence `
            -Path $script:PullRequestPath `
            -KeyPath @('pr', 'branches', 'include')

        Compare-Object `
            -ReferenceObject $script:ExpectedBranches `
            -DifferenceObject $workflowBranches |
                Should -BeNullOrEmpty
        Compare-Object `
            -ReferenceObject $script:ExpectedBranches `
            -DifferenceObject $pullRequestBranches |
                Should -BeNullOrEmpty
    }

    It 'limits static trigger exclusions to reviewed paths' {
        $actualExclusions = Get-YamlSequence `
            -Path $script:PullRequestPath `
            -KeyPath @('pr', 'paths', 'exclude')

        Compare-Object `
            -ReferenceObject $script:ExpectedStaticTriggerExclusions `
            -DifferenceObject $actualExclusions -CaseSensitive |
                Should -BeNullOrEmpty
        @($actualExclusions | Where-Object { $_ -in @('**/*.md', '**/*.txt') }) |
            Should -BeNullOrEmpty
        @($actualExclusions | Where-Object { $_ -like 'sdk/*' }) |
            Should -BeNullOrEmpty
    }

    It 'mirrors root documents and preserves existing package-selection exclusions' {
        Compare-Object `
            -ReferenceObject $script:ExpectedPackageExclusions `
            -DifferenceObject $script:PackageExclusions -CaseSensitive |
                Should -BeNullOrEmpty
    }

    It 'excludes each reviewed root document in both package-selection consumers' {
        foreach ($document in $script:RootDocuments) {
            @($script:TriggerExclusions | Where-Object { $document -clike $_ }) |
                Should -Be @($document)
            Update-TargetedFilesForExclude @($document) $script:PackageExclusions |
                Should -BeNullOrEmpty

            $diff = [pscustomobject]@{
                ChangedFiles = @($document)
                DeletedFiles = @()
                ExcludePaths = $script:PackageExclusions
            }
            $template = [pscustomobject]@{ Name = 'template'; ServiceDirectory = 'template' }
            Get-java-AdditionalValidationPackagesFromPackageSet `
                -LocatedPackages @() -diffObj $diff -AllPkgProps @($template) |
                    Should -BeNullOrEmpty
        }
    }

    It 'excludes skill-only changes at every level from the unified PR trigger' {
        foreach ($path in ($script:RootSkillPaths + $script:StorageSkillPaths + $script:OtherSkillPaths)) {
            @($script:TriggerExclusions | Where-Object { $path -clike $_ }) |
                Should -HaveCount 1
        }
    }

    It 'preserves existing package-selection behavior for skill paths' {
        $paths = $script:RootSkillPaths + $script:StorageSkillPaths + $script:OtherSkillPaths
        $selectedPaths = Update-TargetedFilesForExclude $paths $script:PackageExclusions
        $selectedPaths | Should -Be $paths
    }

    It 'excludes service and package skills from Storage PR and push triggers' {
        $storagePipeline = Join-Path $script:RepositoryRoot 'sdk/storage/ci.yml'
        foreach ($kind in @('pr', 'trigger')) {
            $includes = Get-YamlSequence -Path $storagePipeline -KeyPath @($kind, 'paths', 'include')
            $excludes = Get-YamlSequence -Path $storagePipeline -KeyPath @($kind, 'paths', 'exclude')
            $excludes | Should -Contain '**/.github/skills/**'
            foreach ($path in $script:StorageSkillPaths) {
                @($excludes | Where-Object { $path -clike $_ }) | Should -HaveCount 1
            }
            foreach ($path in @(
                'sdk/storage/ci.yml',
                'sdk/storage/azure-storage-blob/src/main/java/Example.java',
                'sdk/storage/azure-storage-blob/src/test/java/ExampleTests.java',
                'sdk/storage/azure-storage-blob/.github/workflows/check.yml',
                'sdk/storage/azure-storage-blob/.github/skills-extra/example/SKILL.md'
            )) {
                @($includes | Where-Object { $path.StartsWith($_, [StringComparison]::Ordinal) }) |
                    Should -HaveCount 1
                @($excludes | Where-Object { $path -clike $_ }) | Should -BeNullOrEmpty
            }
            @($includes | Where-Object { $_ -eq 'sdk/storage/azure-storage-blob/' }) |
                Should -Be @('sdk/storage/azure-storage-blob/')
        }
    }

    It 'preserves trigger and package selection for <Path>' -TestCases @(
        @{ Path = 'sdk/example/README.md' }
        @{ Path = 'sdk/example/example/README.md' }
        @{ Path = 'sdk/example/example/CHANGELOG.md' }
        @{ Path = 'sdk/example/example/LICENSE.txt' }
        @{ Path = 'sdk/example/example/swagger/README.md' }
        @{ Path = 'sdk/example/example/src/main/resources/NOTICE.txt' }
        @{ Path = 'sdk/example/example/src/test/resources/README.md' }
        @{ Path = 'sdk/example/example/src/test-shared/AGENTS.md' }
        @{ Path = 'sdk/example/example/src/main/java/Example.java' }
        @{ Path = 'sdk/example/example/tsp-location.yaml' }
        @{ Path = 'sdk/storage/ci.yml' }
        @{ Path = 'sdk/storage/AGENTS.md' }
        @{ Path = 'sdk/storage/README.md' }
        @{ Path = 'sdk/storage/azure-storage-blob/src/main/java/Example.java' }
        @{ Path = 'sdk/storage/azure-storage-blob/src/test/java/ExampleTests.java' }
        @{ Path = 'sdk/storage/.github/skills-extra/example/SKILL.md' }
        @{ Path = 'sdk/storage/.github/other.yml' }
        @{ Path = '.github/skills-extra/example/SKILL.md' }
        @{ Path = '.github/workflows/check.yml' }
        @{ Path = '.github/instructions/example.instructions.md' }
        @{ Path = 'eng/scripts/Get-PackageSkills.ps1' }
        @{ Path = 'eng/scripts/tests/Get-PackageSkills.tests.ps1' }
        @{ Path = 'eng/scripts/build.ps1' }
        @{ Path = 'pom.xml' }
        @{ Path = 'README.txt' }
        @{ Path = 'README.template.md' }
        @{ Path = 'NOTICE.md' }
        @{ Path = 'unknown.md' }
    ) {
        param($Path)

        @($script:TriggerExclusions | Where-Object { $Path -clike $_ }) | Should -BeNullOrEmpty
        Update-TargetedFilesForExclude @($Path) $script:PackageExclusions | Should -Be @($Path)
    }

    It 'keeps functional paths in mixed PRs after filtering root documents' {
        $functionalPaths = @('pom.xml', 'sdk/example/README.md', 'sdk/example/example/src/test/resources/NOTICE.txt')
        $diff = [pscustomobject]@{
            ChangedFiles = $script:RootDocuments + $functionalPaths
            DeletedFiles = @()
            ExcludePaths = $script:PackageExclusions
        }
        $selectedPaths = Update-TargetedFilesForExclude $diff.ChangedFiles $diff.ExcludePaths
        $selectedPaths | Should -Be $functionalPaths

        $packages = @(
            [pscustomobject]@{ Name = 'template'; ServiceDirectory = 'template'; IncludedForValidation = $false }
            [pscustomobject]@{ Name = 'example'; ServiceDirectory = 'example'; IncludedForValidation = $false }
        )
        $additional = @(Get-java-AdditionalValidationPackagesFromPackageSet `
            -LocatedPackages @() -diffObj $diff -AllPkgProps $packages)
        $additional.Name | Should -Be @('template', 'example')
    }

    It 'preserves deleted functional paths in mixed PRs' {
        $diff = [pscustomobject]@{
            ChangedFiles = @('README.md')
            DeletedFiles = @('NOTICE.txt', 'sdk/example/README.md')
            ExcludePaths = $script:PackageExclusions
        }
        $selectedPaths = Update-TargetedFilesForExclude `
            ($diff.ChangedFiles + $diff.DeletedFiles) $diff.ExcludePaths
        $selectedPaths | Should -Be @('sdk/example/README.md')

        $package = [pscustomobject]@{
            Name = 'example'
            ServiceDirectory = 'example'
            IncludedForValidation = $false
        }
        $additional = @(Get-java-AdditionalValidationPackagesFromPackageSet `
            -LocatedPackages @() -diffObj $diff -AllPkgProps @($package))
        $additional.Name | Should -Be @('example')
    }

    It 'preserves functional Storage paths alongside changed and deleted skill files' {
        $functionalPaths = @(
            'sdk/storage/ci.yml',
            'sdk/storage/azure-storage-blob/src/main/java/Example.java'
        )
        $diff = [pscustomobject]@{
            ChangedFiles = $script:StorageSkillPaths + $functionalPaths
            DeletedFiles = @('sdk/storage/.github/skills/removed/SKILL.md')
            ExcludePaths = $script:PackageExclusions
        }
        $selectedPaths = Update-TargetedFilesForExclude `
            ($diff.ChangedFiles + $diff.DeletedFiles) $diff.ExcludePaths
        $selectedPaths | Should -Be ($script:StorageSkillPaths + $functionalPaths + $diff.DeletedFiles)

        $packages = @(
            [pscustomobject]@{ Name = 'template'; ServiceDirectory = 'template'; IncludedForValidation = $false }
            [pscustomobject]@{ Name = 'azure-storage-blob'; ServiceDirectory = 'storage'; IncludedForValidation = $false }
        )
        $additional = @(Get-java-AdditionalValidationPackagesFromPackageSet `
            -LocatedPackages @() -diffObj $diff -AllPkgProps $packages)
        $additional.Name | Should -Be @('azure-storage-blob')
    }

    It 'keeps the required Check Spelling job unrestricted' {
        $workflow = Get-Content `
            -LiteralPath (Join-Path $script:RepositoryRoot '.github/workflows/check-spelling.yml') -Raw
        $jobs = [regex]::Match($workflow, '(?ms)^jobs:\r?\n(.*)').Groups[1].Value
        $steps = $workflow -split '(?m)^      - name: '
        $spellingSteps = @($steps | Where-Object { $_ -match '^Check spelling\r?\n' })

        @([regex]::Matches($jobs, '(?m)^  [\w-]+:')).Count | Should -Be 1
        $workflow | Should -Match '(?m)^  check-spelling:\s*\r?\n    name: Check Spelling\s*\r?\n    runs-on: ubuntu-slim'
        $workflow | Should -Not -Match '(?m)^\s+(paths|paths-ignore|continue-on-error|sparse-checkout):'
        $jobs | Should -Not -Match '(?m)^    if:'
        $spellingSteps.Count | Should -Be 1
        $spellingSteps[0] | Should -Match '(?m)^        shell: pwsh\s*$'
        $spellingSteps[0] | Should -Match ('(?s)run: >\s*\./eng/common/scripts/check-spelling-in-changed-files\.ps1\s*' +
            '-CspellConfigPath \.vscode/cspell\.json\s*-ExitWithError\s*-SourceCommittish HEAD\s*-TargetCommittish HEAD\^')
    }

    It 'tracks the reviewed top-level docs file types' {
        $docsExtensions = @(
            & git -C $script:RepositoryRoot ls-files -- docs |
                ForEach-Object { [System.IO.Path]::GetExtension($_).ToLowerInvariant() } |
                Sort-Object -Unique
        )
        $LASTEXITCODE | Should -Be 0

        $docsExtensions |
            Where-Object { $_ -notin @('.csv', '.json', '.md', '.png') } |
            Should -BeNullOrEmpty
    }
}
