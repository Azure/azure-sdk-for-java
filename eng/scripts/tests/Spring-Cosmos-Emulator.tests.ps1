# Copyright (c) Microsoft Corporation. All rights reserved.
# Licensed under the MIT License.

BeforeAll {
    Import-Module powershell-yaml -ErrorAction Stop
    $script:RepoRoot = Resolve-Path (Join-Path $PSScriptRoot '..' '..' '..')
    $script:SpringPipeline = Get-Content (
        Join-Path $script:RepoRoot 'sdk/spring/tests.cosmos.yml'
    ) -Raw | ConvertFrom-Yaml -Ordered
    $script:Template = Get-Content (
        Join-Path $script:RepoRoot 'eng/pipelines/templates/stages/cosmos-sdk-client.yml'
    ) -Raw | ConvertFrom-Yaml -Ordered
    $script:EmulatorStage = $script:SpringPipeline.extends.parameters.stages[0]
    $script:Generator = $script:EmulatorStage.jobs[0].parameters
    $script:MatrixConfig = $script:Generator.MatrixConfigs[0]
    $script:CosmosGenerator = ($script:Template.extends.parameters.stages |
        Where-Object { $_.stage -eq 'TestEmulator' }).jobs[0].parameters
    $script:SetupTemplate = '/eng/pipelines/templates/steps/cosmos-emulator-setup.yml'
}

Describe 'Spring Cosmos emulator coverage' -Tag 'UnitTest' {
    It 'runs only classic Windows emulator tests without build, release, or VNext stages' {
        $script:SpringPipeline.extends.template |
            Should -BeExactly '/eng/pipelines/templates/stages/1es-redirect.yml'
        $script:SpringPipeline.extends.parameters.stages.Count | Should -Be 1
        $script:EmulatorStage.stage | Should -BeExactly 'TestEmulator'
        $script:EmulatorStage.jobs.Count | Should -Be 1
        $script:Generator.JobTemplatePath | Should -BeExactly '/eng/pipelines/templates/jobs/live.tests.yml'
        $script:Generator.Pools.Count | Should -Be 1
        $script:Generator.Pools[0].os | Should -BeExactly 'windows'
        $script:Generator.AdditionalParameters.ServiceDirectory | Should -BeExactly 'spring'
        $script:Generator.AdditionalParameters.DisableAzureResourceCreation | Should -BeTrue
        $script:Generator.AdditionalParameters.Contains('PostSteps') | Should -BeFalse
    }

    It 'reuses classic emulator startup and certificate trust in both callers' {
        $script:Generator.AdditionalParameters.PreSteps.Count | Should -Be 1
        $script:Generator.AdditionalParameters.PreSteps[0].template | Should -BeExactly $script:SetupTemplate
        $script:Generator.AdditionalParameters.PreSteps[0].parameters.PartitionCount | Should -Be 100
        $script:CosmosGenerator.AdditionalParameters.PreSteps[1].template | Should -BeExactly $script:SetupTemplate
        $script:CosmosGenerator.AdditionalParameters.PreSteps[1].Contains('parameters') | Should -BeFalse
        $setup = Get-Content (
            Join-Path $script:RepoRoot $script:SetupTemplate.TrimStart('/')
        ) -Raw | ConvertFrom-Yaml -Ordered
        $setup.steps.Count | Should -Be 3
        $setup.steps[0].template |
            Should -BeExactly '/eng/common/pipelines/templates/steps/cosmos-emulator.yml'
        ($setup.parameters | Where-Object { $_.name -eq 'PartitionCount' }).default | Should -Be 50
        $setup.steps[0].parameters.StartParameters | Should -Match (
            [regex]::Escape('/partitioncount=${{ parameters.PartitionCount }} /consistency=Strong')
        )
        $setup.steps[1].displayName | Should -BeExactly 'Export Cosmos DB Emulator Certificate'
        $setup.steps[2].displayName | Should -BeExactly 'Create Java TrustStore'
        $setup.steps[2].powershell | Should -Match '\$\(JavaTestVersion\)'
        $setup.steps[2].powershell | Should -Match 'keytool -keystore cacerts -importcert'
    }

    It 'preserves default Cosmos matrices and removes Spring-only extension parameters' {
        $script:Template.parameters.name | Should -Not -Contain 'LanguageFilter'
        $script:Template.parameters.name | Should -Not -Contain 'EmulatorMatrixPath'
        $config = $script:CosmosGenerator.MatrixConfigs[0]
        $config['${{ if eq(variables[''Build.Reason''], ''PullRequest'') }}'].Path |
            Should -BeExactly 'eng/pipelines/templates/stages/cosmos-emulator-matrix-pr.json'
        $config['${{ else }}'].Path |
            Should -BeExactly 'eng/pipelines/templates/stages/cosmos-emulator-matrix.json'
        $defaults = ($script:Template.parameters | Where-Object { $_.name -eq 'VnextEmulatorModes' }).default
        $defaults | Should -Contain 'Http'
        $defaults | Should -Contain 'Https'
        $script:CosmosGenerator.AdditionalParameters.PostSteps[0].displayName |
            Should -BeExactly 'Print ScalaTest report files'
    }

    It 'generates nonempty Spring jobs for <Reason>' -TestCases @(
        @{ Reason = 'IndividualCI' }
        @{ Reason = 'PullRequest' }
    ) {
        param($Reason)

        # Spring selects the same dedicated matrix for CI and PRs.
        $matrixPath = Join-Path $script:RepoRoot $script:MatrixConfig.Path
        $filters = @($script:Generator.MatrixFilters) +
            @('container=^$', 'SupportedClouds=^$|', "Pool=$($script:Generator.Pools[0].filter)")
        $json = & (Join-Path $script:RepoRoot 'eng/common/scripts/job-matrix/Create-JobMatrix.ps1') `
            -ConfigPath $matrixPath -Selection $script:MatrixConfig.Selection `
            -Filters ($filters | Where-Object { $_ }) -SkipEnvironmentVariables -CI:$false
        $matrix = ($json -join "`n") | ConvertFrom-Json -AsHashtable
        $matrix.Count | Should -Be 2
        @($matrix.Values.JavaTestVersion) | Should -Contain '1.17'
        @($matrix.Values.JavaTestVersion) | Should -Contain '1.25'
        foreach ($job in $matrix.Values) {
            $job.ProjectListOverride | Should -BeExactly 'com.azure:azure-spring-data-cosmos'
            $job.ProfileFlag | Should -BeExactly '-Pintegration-test-emulator'
            $job.TestGoals | Should -BeExactly 'clean verify'
            $job.TestFromSource | Should -BeFalse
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
        $emulatorFailsafe = $profile.build.plugins.plugin |
            Where-Object { $_.artifactId -eq 'maven-failsafe-plugin' }
        $emulatorFailsafe.configuration.systemPropertyVariables.'test.on.emulator' |
            Should -BeExactly '${test.on.emulator}'
        $failsafe.configuration.systemPropertyVariables.'test.on.emulator' | Should -BeNullOrEmpty
    }

    It 'retries failing emulator integration tests twice without enabling Azure or unit retries' {
        [xml]$pom = Get-Content (
            Join-Path $script:RepoRoot 'sdk/spring/azure-spring-data-cosmos/pom.xml'
        ) -Raw
        $profile = $pom.project.profiles.profile | Where-Object { $_.id -eq 'integration-test-emulator' }
        $failsafe = $profile.build.plugins.plugin |
            Where-Object { $_.artifactId -eq 'maven-failsafe-plugin' }
        $failsafe.configuration.rerunFailingTestsCount | Should -BeExactly '2'
        foreach ($plugin in $pom.project.build.plugins.plugin) {
            $plugin.configuration.rerunFailingTestsCount | Should -BeNullOrEmpty
        }
        foreach ($other in ($pom.project.profiles.profile |
            Where-Object { $_.id -ne 'integration-test-emulator' })) {
            foreach ($plugin in $other.build.plugins.plugin) {
                $plugin.configuration.rerunFailingTestsCount | Should -BeNullOrEmpty
            }
        }
    }

    It 'uses the Spring matrix override as the Maven project list' {
        $matrix = Get-Content (
            Join-Path $script:RepoRoot $script:MatrixConfig.Path
        ) -Raw | ConvertFrom-Json
        $configuration = $matrix.matrix.EmulatorConfig.'Spring Data Cosmos Integration'
        $previousOverride = $env:PROJECTLISTOVERRIDE
        $previousFromSource = $env:TESTFROMSOURCE
        try {
            $env:PROJECTLISTOVERRIDE = $configuration.ProjectListOverride
            $env:TESTFROMSOURCE = [string]$configuration.TestFromSource
            $output = & (Join-Path $script:RepoRoot 'eng/pipelines/scripts/generate-project-list.ps1') 6>&1
            ($output -join "`n") | Should -Match (
                [regex]::Escape('##vso[task.setvariable variable=ProjectList;]com.azure:azure-spring-data-cosmos')
            )
        } finally {
            $env:PROJECTLISTOVERRIDE = $previousOverride
            $env:TESTFROMSOURCE = $previousFromSource
        }
    }

    It 'builds Spring and reactor prerequisites before testing only the selected module' {
        $buildAndTest = Get-Content (
            Join-Path $script:RepoRoot 'eng/pipelines/templates/steps/build-and-test.yml'
        ) -Raw | ConvertFrom-Yaml -Ordered
        $build = $buildAndTest.steps[0]
        $build.condition | Should -Match 'ne\(variables\[''TestFromSource''\], ''true''\)'
        $build.inputs.mavenPomFile | Should -BeExactly 'pom.xml'
        $build.inputs.goals | Should -BeExactly 'install'
        $build.inputs.options | Should -Match '\-DskipTests'
        $build.inputs.options | Should -Match '\-pl \$\(ProjectList\) -am'
        $test = @($buildAndTest.steps |
            Where-Object { $_.Contains('${{ else }}') } |
            ForEach-Object { $_['${{ else }}'] } |
            Where-Object { $_.task -eq 'Maven@4' -and $_.inputs.mavenPomFile -eq 'pom.xml' })
        $test.Count | Should -Be 1
        $test.condition | Should -Match 'ne\(variables\[''TestFromSource''\], ''true''\)'
        $test.inputs.options | Should -Match '\$\{\{ parameters.TestOptions \}\}'
        $test.inputs.options | Should -Not -Match '\-am\b|\-DskipCompile|\-DskipTestCompile'
        $test.inputs.goals | Should -BeExactly '${{ parameters.TestGoals }}'
    }

    It 'forwards the ORDER BY compatibility flag to Failsafe without replacing module arguments' {
        $matrix = Get-Content (
            Join-Path $script:RepoRoot $script:MatrixConfig.Path
        ) -Raw | ConvertFrom-Json
        $arguments = $matrix.matrix.EmulatorConfig.'Spring Data Cosmos Integration'.AdditionalArgs
        $arguments | Should -Match (
            [regex]::Escape('-DadditionalSurefireArgLine=-DCOSMOS.AZURE_COSMOS_DISABLE_NON_STREAMING_ORDER_BY=true')
        )
        $arguments | Should -Not -Match '\-D(?:javaModulesSurefireArgLine|javaModulesFailsafeArgLine|argLine)='
        [xml]$parent = Get-Content (
            Join-Path $script:RepoRoot 'sdk/parents/azure-client-sdk-parent/pom.xml'
        ) -Raw
        $parent.project.properties.additionalFailsafeArgLine.Trim() |
            Should -BeExactly '${additionalSurefireArgLine}'
        $parent.project.properties.javaModulesFailsafeArgLine.Trim() |
            Should -BeExactly '${javaModulesSurefireArgLine}'
        $java9plus = $parent.project.profiles.profile | Where-Object { $_.id -eq 'java9plus' }
        $failsafe = $java9plus.build.plugins.plugin |
            Where-Object { $_.artifactId -eq 'maven-failsafe-plugin' }
        $failsafe.configuration.argLine.InnerText | Should -Match '\$\{additionalFailsafeArgLine\}'
        $failsafe.configuration.argLine.InnerText | Should -Match '\$\{javaModulesFailsafeArgLine\}'
    }

    It 'keeps script CI eng-scoped while Spring <Trigger> watches its matrix and shared setup' -TestCases @(
        @{ Trigger = 'trigger' }
        @{ Trigger = 'pr' }
    ) {
        param($Trigger)

        $scriptCi = Get-Content (
            Join-Path $script:RepoRoot 'eng/scripts/ci.yml'
        ) -Raw | ConvertFrom-Yaml -Ordered
        foreach ($path in $scriptCi[$Trigger].paths.include) {
            $path | Should -BeLike 'eng/*'
        }
        $script:SpringPipeline[$Trigger].paths.include | Should -Contain $script:MatrixConfig.Path
        $script:SpringPipeline[$Trigger].paths.include | Should -Contain $script:SetupTemplate.TrimStart('/')
    }
}
