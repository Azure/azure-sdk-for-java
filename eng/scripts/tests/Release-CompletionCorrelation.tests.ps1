# Copyright (c) Microsoft Corporation. All rights reserved.
# Licensed under the MIT License.
# Parsed YAML contracts for manual release IDs and the existing automatic SDK PR handoff.
# Requires Pester 5 and powershell-yaml. Run Invoke-Pester -Path this file.
# These are local contracts, not Azure Pipelines expansion or live publication validation.

BeforeAll {
    Set-StrictMode -Version 4
    $ErrorActionPreference = 'Stop'
    Import-Module powershell-yaml -ErrorAction Stop
    $root = Resolve-Path (Join-Path $PSScriptRoot '../../..')
    $paths = @(
        'sdk/template/ci.yml',
        'eng/pipelines/templates/stages/archetype-sdk-client.yml',
        'eng/pipelines/templates/stages/archetype-java-release-batch.yml',
        'eng/pipelines/templates/stages/archetype-java-auto-release-batch.yml'
    )
    $documents = @($paths | ForEach-Object {
        ConvertFrom-Yaml (Get-Content (Join-Path $root $_) -Raw)
    })
    $entry, $client, $manual, $auto = $documents
    $script:idExpression = '${{ parameters.ReleasePlanId }}'

    function Find-YamlMap {
        param([object]$Node, [string]$Key, [string]$Value)
        if ($Node -is [System.Collections.IDictionary]) {
            if ($Node.Contains($Key) -and $Node[$Key] -eq $Value) {
                Write-Output -NoEnumerate $Node
            }
            foreach ($child in $Node.Values) {
                Find-YamlMap -Node $child -Key $Key -Value $Value
            }
        } elseif ($Node -is [System.Collections.IList]) {
            foreach ($child in $Node) {
                Find-YamlMap -Node $child -Key $Key -Value $Value
            }
        }
    }

    $script:manualRelay = @(Find-YamlMap $client template 'archetype-java-release-batch.yml')[0]
    $script:autoRelay = @(Find-YamlMap $client template 'archetype-java-auto-release-batch.yml')[0]
    $script:manualCompletion = @(Find-YamlMap $manual template '/eng/common/pipelines/templates/steps/mark-release-completion.yml')[0]
    $autoStage = $auto.stages[0]
    $autoPublish = @(Find-YamlMap $autoStage job PublishDevFeedPackage)[0]
    $script:autoCompletion = @($autoPublish.steps | Where-Object { $_['displayName'] -eq 'Mark auto-release packages as released' })[0]
}

Describe 'Java manual release-plan ID forwarding' -Tag 'UnitTest' {
    It 'declares an optional raw string ID with zero default at all four boundaries' {
        foreach ($document in $documents) {
            $parameter = @($document.parameters | Where-Object { $_.name -eq 'ReleasePlanId' })
            $parameter.Count | Should -Be 1
            $parameter[0].type | Should -BeExactly 'string'
            $parameter[0].default | Should -BeOfType ([string])
            $parameter[0].default | Should -BeExactly '0'
        }
    }

    It 'relays the ID from the template entry through both client release paths' {
        $entry.extends.parameters.ServiceDirectory | Should -BeExactly 'template'
        $entry.extends.parameters.ReleasePlanId | Should -BeExactly $idExpression
        $manualRelay.parameters.ReleasePlanId | Should -BeExactly $idExpression
        $autoRelay.parameters.ReleasePlanId | Should -BeExactly $idExpression
    }

    It 'forwards the optional manual ID without changing common completion inputs' {
        $parameters = $manualCompletion.parameters
        $parameters.ReleasePlanId | Should -BeExactly $idExpression
        $parameters.Contains('SdkPullRequest') | Should -BeFalse
        @($parameters.Keys | Sort-Object) | Should -Be @('ConfigFileDir', 'PackageArtifactName', 'ReleasePlanId', 'SourceRootPath')
        $parameters.PackageArtifactName | Should -BeExactly '${{artifact.name}}'
        $parameters.ConfigFileDir | Should -BeExactly '$(Pipeline.Workspace)/packages-signed/PackageInfo'
        $parameters.SourceRootPath | Should -BeExactly '$(Pipeline.Workspace)/azure-sdk-for-java'
        $common = ConvertFrom-Yaml (Get-Content (Join-Path $root 'eng/common/pipelines/templates/steps/mark-release-completion.yml') -Raw)
        $common.parameters.Contains('ReleasePlanId') | Should -BeTrue
        $common.parameters.Contains('SdkPullRequest') | Should -BeTrue
    }

    It 'keeps auto expansion restricted to internal IndividualCI main and preserves the prepare dependency' {
        $guard = '${{ if and(eq(variables[''System.TeamProject''], ''internal''), eq(variables[''Build.Reason''], ''IndividualCI''), eq(variables[''Build.SourceBranch''], ''refs/heads/main''), not(contains(variables[''Build.DefinitionName''], ''tests-weekly''))) }}'
        $branch = @($client.extends.parameters.stages | Where-Object { $_.Contains($guard) })
        $branch.Count | Should -Be 1
        @($branch[0][$guard] | ForEach-Object { $_.template }) | Should -Be @(
            '/eng/common/pipelines/templates/stages/archetype-auto-release-prepare.yml',
            'archetype-java-auto-release-batch.yml'
        )
        $branch[0][$guard][0].parameters.DependsOn | Should -Be @('Signing')
        $autoRelay.parameters.DependsOn | Should -Be @('AutoReleasePrepare')
        $autoStage.dependsOn | Should -BeExactly '${{ parameters.DependsOn }}'
        @($auto.parameters | Where-Object { $_.name -eq 'DependsOn' })[0].default | Should -Be @('AutoReleasePrepare')
    }

    It 'preserves the existing automatic SDK PR binding for all services' {
        $binding = @($autoStage.variables | Where-Object { $_.Contains('name') -and $_.name -eq 'AutoReleaseSdkPullRequestUrl' })
        $binding.Count | Should -Be 1
        $binding[0].value | Should -BeExactly '$[ stageDependencies.AutoReleasePrepare.ResolveAutoReleasePackages.outputs[''resolve.AutoReleaseSdkPullRequestUrl''] ]'
        @(Find-YamlMap $autoStage.jobs name AutoReleaseSdkPullRequestUrl).Count | Should -Be 0
    }

    It 'adds the optional ID to the existing filtered automatic completion loop' {
        $inputs = $autoCompletion.inputs
        $inputs.scriptLocation | Should -BeExactly 'inlineScript'
        $inputs.inlineScript | Should -Match 'foreach \(\$artifact in \$artifacts\)'
        $inputs.inlineScript | Should -Match 'PackageInfo/\$\(\$artifact.name\).json'
        $inputs.inlineScript | Should -Match ([regex]::Escape('-ReleasePlanId "$env:AZSDK_RELEASE_PLAN_ID"'))
        $inputs.inlineScript | Should -Not -Match 'parameters\.ReleasePlanId'
        $autoCompletion.env.AZSDK_RELEASE_PLAN_ID | Should -BeExactly $idExpression
        $inputs.inlineScript | Should -Match ([regex]::Escape('-SdkPullRequest ''$(AutoReleaseSdkPullRequestUrl)'''))
        $inputs.Contains('arguments') | Should -BeFalse
        $filter = @(Find-YamlMap $autoStage displayName 'Filter signed packages for auto-release')[0]
        $filter.inputs.arguments | Should -Match '-TargetDirectory "\$\(Pipeline.Workspace\)/packages-signed-auto-release"'
        $filter.inputs.arguments | Should -Match '-ArtifactsJson ''\$\(AutoReleaseArtifactsJson\)'''
    }

    It 'does not add service-specific branches to automatic completion' {
        @($autoCompletion.inputs.Keys | Where-Object { $_ -like '${{*' }).Count | Should -Be 0
        $autoCompletion.inputs.inlineScript | Should -Match 'AutoReleaseArtifactsJson'
        $autoCompletion.inputs.Contains('scriptPath') | Should -BeFalse
    }

    It 'preserves completion publication gating, service connection and error policy' {
        $autoCompletion.condition | Should -BeExactly 'and(succeeded(), ne(variables[''Skip.MarkReleaseCompletion''], ''true''))'
        $autoCompletion.continueOnError | Should -BeTrue
        $autoCompletion.inputs.azureSubscription | Should -BeExactly 'opensource-api-connection'
        $autoCompletion.inputs.scriptType | Should -BeExactly 'pscore'
        $autoCompletion.inputs.workingDirectory | Should -BeExactly '$(Pipeline.Workspace)'
        $autoPublish.condition | Should -BeExactly 'and(succeeded(), ne(variables[''Skip.PublishPackage''], ''true''))'
        $autoStage.condition | Should -Match 'ResolveAutoReleasePackages.resolve.HasAutoReleaseArtifacts'
        $autoStage.condition | Should -Match "ne\(variables\['Skip.Release'\], 'true'\)"
    }

    It 'preserves manual approvals and automatic publication environment' {
        $manualDeployment = @(Find-YamlMap $manual deployment PublishESRPPackage)[0]
        $autoDeployment = @(Find-YamlMap $auto deployment PublishESRPPackage)[0]
        $manualDeployment.environment | Should -BeExactly '${{ parameters.PublicPublishEnvironment }}'
        $autoDeployment.environment | Should -BeExactly 'none'
        foreach ($deployment in @($manualDeployment, $autoDeployment)) {
            $deployment.dependsOn | Should -BeExactly 'TagRepository'
            $deployment.condition | Should -BeExactly 'and(succeeded(), ne(variables[''Skip.PublishPackage''], ''true''))'
        }
        @(Find-YamlMap $manual stage Signing)[0].dependsOn | Should -BeExactly '${{parameters.DependsOn}}'
    }

    It 'checks approval in Build after hashing artifacts and creating APIView revisions, not in Release' {
        $ci = ConvertFrom-Yaml (Get-Content (Join-Path $root 'eng/pipelines/templates/jobs/ci.yml') -Raw)
        $build = @(Find-YamlMap $ci job Build)[0]
        $approval = '/eng/common/pipelines/templates/steps/get-package-approval-status.yml'
        $wrapper = '/eng/pipelines/templates/steps/check-package-approval.yml'
        $order = @(
            foreach ($step in $build.steps) {
                foreach ($name in 'save-package-api-hash', 'create-apiview-revision', 'check-package-approval') {
                    if (@(Find-YamlMap $step template "/eng/common/pipelines/templates/steps/$name.yml").Count -gt 0 -or
                        @(Find-YamlMap $step template "/eng/pipelines/templates/steps/$name.yml").Count -gt 0) {
                        $name
                    }
                }
            }
        )
        $order | Should -Be @('save-package-api-hash', 'create-apiview-revision', 'check-package-approval')
        $gate = @(Find-YamlMap $build template $wrapper)
        $gate.Count | Should -Be 1
        $filter = $gate[0].parameters.PackageInfoFiles[0]['${{ each artifact in parameters.ReleaseArtifacts }}'][0]
        @($filter.Keys) | Should -Be @('${{ if not(or(contains(artifact.name, ''-spark''), contains(artifact.name, ''azure-cosmos-test''))) }}')
        @($filter.Values)[0][0] | Should -BeExactly '$(Build.ArtifactStagingDirectory)/PackageInfo/${{ artifact.name }}.json'
        @(Find-YamlMap $build template $approval).Count | Should -Be 0
        foreach ($document in @($manual, $auto)) {
            @(Find-YamlMap $document template $approval).Count | Should -Be 0
            @(Find-YamlMap $document template $wrapper).Count | Should -Be 0
            @(Find-YamlMap $document Operation CheckPackageApproval).Count | Should -Be 0
        }
    }

    It 'checks approval in patch Build after creating APIView revisions, with the same exemptions' {
        $patch = ConvertFrom-Yaml (Get-Content (Join-Path $root 'eng/pipelines/templates/stages/archetype-sdk-client-patch.yml') -Raw)
        $patchBuild = @(Find-YamlMap $patch job Build)[0]
        $wrapper = '/eng/pipelines/templates/steps/check-package-approval.yml'
        $guard = @($patchBuild.steps | Where-Object { $_ -is [System.Collections.IDictionary] -and $_.Contains('${{ if gt(length(parameters.Artifacts), 0) }}') })
        $guard.Count | Should -Be 1
        $guarded = @($guard[0]['${{ if gt(length(parameters.Artifacts), 0) }}'])
        @($guarded | ForEach-Object { $_.template }) | Should -Be @(
            '/eng/common/pipelines/templates/steps/create-apiview-revision.yml',
            $wrapper
        )
        @(Find-YamlMap $patch template '/eng/common/pipelines/templates/steps/get-package-approval-status.yml').Count | Should -Be 0
        $filter = $guarded[1].parameters.PackageInfoFiles[0]['${{ each artifact in parameters.Artifacts }}'][0]
        @($filter.Keys) | Should -Be @('${{ if not(or(contains(artifact.name, ''-spark''), contains(artifact.name, ''azure-cosmos-test''))) }}')
        @($filter.Values)[0][0] | Should -BeExactly '$(Build.ArtifactStagingDirectory)/PackageInfo/${{ artifact.name }}.json'
    }

    It 'skips CLI install and approval when every artifact is exempt' {
        $check = ConvertFrom-Yaml (Get-Content (Join-Path $root 'eng/pipelines/templates/steps/check-package-approval.yml') -Raw)
        $check.steps.Count | Should -Be 1
        $guarded = $check.steps[0]['${{ if gt(length(parameters.PackageInfoFiles), 0) }}']
        @($guarded | ForEach-Object { $_.template }) | Should -Be @(
            '/eng/common/pipelines/templates/steps/install-azsdk-cli.yml',
            '/eng/common/pipelines/templates/steps/get-package-approval-status.yml'
        )
        $guarded[1].parameters.PackageInfoFiles | Should -BeExactly '${{ parameters.PackageInfoFiles }}'
    }

    It 'records a successful publication even if the optional release-plan update warns' {
        $status = ConvertFrom-Yaml (Get-Content (Join-Path $root 'eng/pipelines/templates/jobs/java-release-package-status.yml') -Raw)
        $record = @(Find-YamlMap $status displayName 'Record published packages in API Review Hub')[0]
        $record.dependsOn | Should -BeExactly 'PublishDevFeedPackage'
        $record.condition | Should -BeExactly "and(succeeded(), in(dependencies.PublishDevFeedPackage.result, 'Succeeded', 'SucceededWithIssues'))"
    }

    It 'keeps the APIView shipped upload after publishing in all three release paths' {
        $patchRelease = ConvertFrom-Yaml (Get-Content (Join-Path $root 'eng/pipelines/templates/stages/archetype-java-release-patch.yml') -Raw)
        $publisher = '/eng/pipelines/templates/steps/java-dev-feed-publishing.yml'
        $recorder = '/eng/pipelines/templates/jobs/java-release-package-status.yml'
        $apiView = '/eng/common/pipelines/templates/steps/create-apireview.yml'
        foreach ($document in @($manual, $patchRelease)) {
            $job = @(Find-YamlMap $document job PublishDevFeedPackage)[0]
            $steps = @($job.steps | Where-Object { $_['template'] -in @($publisher, $apiView) })
            @($steps | ForEach-Object { $_['template'] }) | Should -Be @($publisher, $apiView)
            $steps[1].parameters.MarkPackageAsShipped | Should -BeTrue
        }

        $uploadName = 'Mark auto-release packages as shipped in APIView'
        $autoSteps = @($autoPublish.steps | Where-Object { $_['template'] -eq $publisher -or $_['displayName'] -eq $uploadName })
        $autoSteps.Count | Should -Be 2
        $autoSteps[0]['template'] | Should -BeExactly $publisher
        $autoSteps[1]['displayName'] | Should -BeExactly $uploadName
        $autoSteps[1].inputs.inlineScript | Should -Match '\$\(AutoReleaseArtifactsJson\)'
        $autoSteps[1].inputs.inlineScript | Should -Match '/packages-signed-auto-release/PackageInfo/'
        $autoSteps[1].inputs.inlineScript | Should -Match '-MarkPackageAsShipped \$true'

        foreach ($document in @($manual, $auto, $patchRelease)) {
            @(Find-YamlMap $document template $recorder).Count | Should -Be 1
        }
    }

    It 'keeps raw ID <Id> unchanged for downstream validation, including invalid numeric text' -TestCases @(
        @{ Id = '0' }, @{ Id = '2147483647' }, @{ Id = '2147483648' },
        @{ Id = '9007199254740993' }, @{ Id = '1.5' }, @{ Id = '-1' }, @{ Id = ' 42 ' },
        @{ Id = "0'; Write-Output 'probe'; #" }, @{ Id = '$(Write-Output probe)' }
    ) {
        param([string]$Id)
        $value = (ConvertFrom-Yaml (ConvertTo-Yaml @{ ReleasePlanId = $Id })).ReleasePlanId
        foreach ($relay in @($entry.extends, $manualRelay, $autoRelay)) {
            $relay.parameters.ReleasePlanId | Should -BeExactly $idExpression
            $value | Should -BeOfType ([string])
            $value | Should -BeExactly $Id
        }
        $manualCompletion.parameters.ReleasePlanId | Should -BeExactly $idExpression
        $argument = [regex]::Match($autoCompletion.inputs.inlineScript, '-ReleasePlanId\s+("[^"\r\n]*")').Value
        $argument | Should -BeExactly '-ReleasePlanId "$env:AZSDK_RELEASE_PLAN_ID"'
        $previousValue = $env:AZSDK_RELEASE_PLAN_ID
        try {
            $env:AZSDK_RELEASE_PLAN_ID = $value
            $capture = [scriptblock]::Create('& { param([string]$ReleasePlanId) $ReleasePlanId } ' + $argument)
            $actual = @(& $capture)
            $actual.Count | Should -Be 1
            $actual[0] | Should -BeExactly $Id
        }
        finally {
            $env:AZSDK_RELEASE_PLAN_ID = $previousValue
        }
    }
}
