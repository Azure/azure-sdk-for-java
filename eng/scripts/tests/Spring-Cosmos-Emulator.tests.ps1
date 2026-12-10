# Copyright (c) Microsoft Corporation. All rights reserved.
# Licensed under the MIT License.

BeforeAll {
    Import-Module powershell-yaml -ErrorAction Stop
    $script:RepoRoot = Resolve-Path (Join-Path $PSScriptRoot '..' '..' '..')
    $script:SpringPipeline = Get-Content (
        Join-Path $script:RepoRoot 'sdk/spring/tests.cosmos.yml'
    ) -Raw | ConvertFrom-Yaml -Ordered
    $script:SpringParameters = $script:SpringPipeline.extends.parameters
    $script:Template = Get-Content (
        Join-Path $script:RepoRoot 'eng/pipelines/templates/stages/cosmos-sdk-client.yml'
    ) -Raw | ConvertFrom-Yaml -Ordered
    $script:EmulatorStage = $script:Template.extends.parameters.stages |
        Where-Object { $_.stage -eq 'TestEmulator' }
    $script:Generator = $script:EmulatorStage.jobs[0].parameters
    $script:MatrixConfig = $script:Generator.MatrixConfigs[0]
    $script:OverrideCondition = '${{ if ne(parameters.EmulatorMatrixPath, '''') }}'
    $script:PrCondition = '${{ elseif eq(variables[''Build.Reason''], ''PullRequest'') }}'
}

Describe 'Spring Cosmos emulator coverage' -Tag 'UnitTest' {
    It 'selects the Spring override before either default Cosmos matrix' {
        $script:MatrixConfig[$script:OverrideCondition].Path |
            Should -BeExactly '${{ parameters.EmulatorMatrixPath }}'
        $keys = @($script:MatrixConfig.Keys)
        [array]::IndexOf($keys, $script:OverrideCondition) |
            Should -BeLessThan ([array]::IndexOf($keys, $script:PrCondition))
        $script:MatrixConfig[$script:PrCondition].Path |
            Should -BeExactly 'eng/pipelines/templates/stages/cosmos-emulator-matrix-pr.json'
        $script:MatrixConfig['${{ else }}'].Path |
            Should -BeExactly 'eng/pipelines/templates/stages/cosmos-emulator-matrix.json'
        ($script:Template.parameters | Where-Object { $_.name -eq 'EmulatorMatrixPath' }).default |
            Should -BeExactly ''
        $script:Generator.AdditionalParameters.ServiceDirectory |
            Should -BeExactly '${{ parameters.ServiceDirectory }}'
        $script:SpringParameters.ServiceDirectory | Should -BeExactly 'spring'
    }

    It 'generates nonempty Spring jobs for <Reason>' -TestCases @(
        @{ Reason = 'IndividualCI' }
        @{ Reason = 'PullRequest' }
    ) {
        param($Reason)

        # The override precedes the Build.Reason branch, so both reasons use this path.
        $matrixPath = Join-Path $script:RepoRoot $script:SpringParameters.EmulatorMatrixPath
        $filters = @($script:SpringParameters.LanguageFilter) +
            @($script:SpringParameters.MatrixFilters) +
            @('container=^$', 'SupportedClouds=^$|', 'Pool=.*Windows.*Pool$')
        $json = & (Join-Path $script:RepoRoot 'eng/common/scripts/job-matrix/Create-JobMatrix.ps1') `
            -ConfigPath $matrixPath -Selection $script:MatrixConfig.Selection `
            -Filters ($filters | Where-Object { $_ }) -SkipEnvironmentVariables -CI:$false
        $matrix = ($json -join "`n") | ConvertFrom-Json -AsHashtable
        $matrix.Count | Should -Be 2
        @($matrix.Values.JavaTestVersion) | Should -Contain '1.17'
        @($matrix.Values.JavaTestVersion) | Should -Contain '1.21'
        foreach ($job in $matrix.Values) {
            $job.ProjectListOverride | Should -BeExactly 'com.azure:azure-spring-data-cosmos'
            $job.ProfileFlag | Should -BeExactly '-Pintegration-test-emulator'
            $job.TestGoals | Should -BeExactly 'clean verify'
            $job.AdditionalArgs | Should -Match '\-DfailIfNoTests=true'
            $job.ACCOUNT_HOST | Should -BeExactly 'https://localhost:8081/'
            $job.NEW_ACCOUNT_HOST | Should -BeExactly $job.ACCOUNT_HOST
            $job.ACCOUNT_KEY | Should -Not -BeNullOrEmpty
            foreach ($key in @('SECONDARY_ACCOUNT_KEY', 'NEW_ACCOUNT_KEY', 'NEW_SECONDARY_ACCOUNT_KEY')) {
                $job[$key] | Should -BeExactly $job.ACCOUNT_KEY
            }
        }
        $script:Generator.AdditionalParameters.TestOptions |
            Should -BeExactly '$(ProfileFlag) $(AdditionalArgs)'
    }

    It 'enables Failsafe integration tests through verify while preserving emulator exclusions' {
        [xml]$pom = Get-Content (
            Join-Path $script:RepoRoot 'sdk/spring/azure-spring-data-cosmos/pom.xml'
        ) -Raw
        $profile = $pom.project.profiles.profile | Where-Object { $_.id -eq 'integration-test-emulator' }
        $profile.properties.'skip.integration.tests' | Should -BeExactly 'false'
        $profile.properties.'test.on.azure' | Should -BeExactly 'false'
        $profile.properties.'test.on.emulator' | Should -BeExactly 'true'
        $failsafe = $pom.project.build.plugins.plugin |
            Where-Object { $_.artifactId -eq 'maven-failsafe-plugin' }
        $failsafe.configuration.skipITs | Should -BeExactly '${skip.integration.tests}'
        @($failsafe.executions.execution.goals.goal) | Should -Contain 'integration-test'
        @($failsafe.executions.execution.goals.goal) | Should -Contain 'verify'
        $excludes = ($profile.build.plugins.plugin |
            Where-Object { $_.artifactId -eq 'maven-failsafe-plugin' }).configuration.excludes.exclude
        $excludes | Should -Contain '**/PageablePersonRepositoryIT.java'
        $excludes | Should -Contain '**/PersonCrossPartitionIT.java'
    }

    It 'uses the Spring matrix override as the Maven project list' {
        $matrix = Get-Content (
            Join-Path $script:RepoRoot $script:SpringParameters.EmulatorMatrixPath
        ) -Raw | ConvertFrom-Json
        $configuration = $matrix.matrix.EmulatorConfig.'Spring Data Cosmos Integration'
        $previousOverride = $env:PROJECTLISTOVERRIDE
        $previousFromSource = $env:TESTFROMSOURCE
        try {
            $env:PROJECTLISTOVERRIDE = $configuration.ProjectListOverride
            $env:TESTFROMSOURCE = 'false'
            $output = & (Join-Path $script:RepoRoot 'eng/pipelines/scripts/generate-project-list.ps1') 6>&1
            ($output -join "`n") | Should -Match (
                [regex]::Escape('##vso[task.setvariable variable=ProjectList;]com.azure:azure-spring-data-cosmos')
            )
        } finally {
            $env:PROJECTLISTOVERRIDE = $previousOverride
            $env:TESTFROMSOURCE = $previousFromSource
        }
    }

    It 'does not opt Spring into unsupported VNext modes or change other consumers defaults' {
        $script:SpringParameters.VnextEmulatorModes.Count | Should -Be 0
        $defaults = ($script:Template.parameters | Where-Object { $_.name -eq 'VnextEmulatorModes' }).default
        $defaults | Should -Contain 'Http'
        $defaults | Should -Contain 'Https'
    }

    It 'runs <Trigger> coverage checks when the Spring pipeline or matrix changes' -TestCases @(
        @{ Trigger = 'trigger' }
        @{ Trigger = 'pr' }
    ) {
        param($Trigger)

        $scriptCi = Get-Content (
            Join-Path $script:RepoRoot 'eng/scripts/ci.yml'
        ) -Raw | ConvertFrom-Yaml -Ordered
        foreach ($path in @('sdk/spring/tests.cosmos.yml', $script:SpringParameters.EmulatorMatrixPath)) {
            @($scriptCi[$Trigger].paths.include | Where-Object { $path -like $_ }).Count |
                Should -BeGreaterThan 0
        }
        $script:SpringPipeline[$Trigger].paths.include | Should -Contain $script:SpringParameters.EmulatorMatrixPath
    }
}
