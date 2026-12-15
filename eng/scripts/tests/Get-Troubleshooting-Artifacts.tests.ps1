# Copyright (c) Microsoft Corporation. All rights reserved.
# Licensed under the MIT License.

BeforeAll {
    Import-Module powershell-yaml -ErrorAction Stop
    $script:EngineeringRoot = Resolve-Path (Join-Path $PSScriptRoot '..' '..')
    $script:Collector = Join-Path $script:EngineeringRoot 'pipelines/scripts/Get-Troubleshooting-Artifacts.ps1'
    $script:CombinedTemplate = (
        Get-Content (Join-Path $script:EngineeringRoot 'pipelines/templates/steps/retain-troubleshooting-artifacts.yml') -Raw |
            ConvertFrom-Yaml -Ordered
    )

    function Get-ShutdownTemplate {
        Get-Content (Join-Path $script:EngineeringRoot 'pipelines/templates/steps/shutdown-test-proxy.yml') -Raw |
            ConvertFrom-Yaml -Ordered
    }

    function Get-ShutdownScript([int] $TimeoutSeconds) {
        $script = (Get-ShutdownTemplate).steps[0].pwsh.Replace('${{ parameters.TimeoutSeconds }}', "$TimeoutSeconds")
        [scriptblock]::Create($script)
    }
}

Describe 'Troubleshooting artifact collection' -Tag 'UnitTest' {
    BeforeEach {
        $script:OriginalJobStatus = $env:AGENT_JOBSTATUS
        $env:AGENT_JOBSTATUS = 'Succeeded'
        $testDirectory = Join-Path $TestDrive ([Guid]::NewGuid().ToString())
        $script:WorkingDirectory = Join-Path $testDirectory 'work'
        $script:StagingDirectory = Join-Path $testDirectory 'staging'
        New-Item -ItemType Directory -Path $script:WorkingDirectory, $script:StagingDirectory -Force | Out-Null
        Push-Location $script:WorkingDirectory
    }

    AfterEach {
        Pop-Location
        $env:AGENT_JOBSTATUS = $script:OriginalJobStatus
    }

    It 'collects both types with their original artifact names' {
        Set-Content -LiteralPath (Join-Path $script:WorkingDirectory 'sample-test.log') -Value 'test output'
        Set-Content -LiteralPath (Join-Path $script:WorkingDirectory 'crash.hprof') -Value 'heap dump'

        $output = & $script:Collector -StagingDirectory $script:StagingDirectory `
            -TestLogsArtifactName 'test-logs' -OomArtifactName 'oom-hprofs' 6>&1

        Test-Path -LiteralPath (Join-Path $script:StagingDirectory 'troubleshooting/test-logs.zip') | Should -BeTrue
        Test-Path -LiteralPath (Join-Path $script:StagingDirectory 'troubleshooting/oom-hprofs.tar.gz') | Should -BeTrue
        ($output | Out-String) | Should -Match '##vso\[task\.setvariable variable=HAS_TROUBLESHOOTING\]true'
    }

    It 'honors version-override artifact names' {
        Set-Content -LiteralPath (Join-Path $script:WorkingDirectory 'sample-test.log') -Value 'test output'
        Set-Content -LiteralPath (Join-Path $script:WorkingDirectory 'crash.hprof') -Value 'heap dump'

        & $script:Collector -StagingDirectory $script:StagingDirectory `
            -TestLogsArtifactName 'test-logs-vo-sample' -OomArtifactName 'oom-vo-sample'

        Test-Path -LiteralPath (Join-Path $script:StagingDirectory 'troubleshooting/test-logs-vo-sample.zip') |
            Should -BeTrue
        Test-Path -LiteralPath (Join-Path $script:StagingDirectory 'troubleshooting/oom-vo-sample.tar.gz') |
            Should -BeTrue
    }

    It 'does not create artifacts or set the troubleshooting flag when nothing is found' {
        $output = & $script:Collector -StagingDirectory $script:StagingDirectory `
            -TestLogsArtifactName 'test-logs' -OomArtifactName 'oom-hprofs' 6>&1

        Test-Path -LiteralPath (Join-Path $script:StagingDirectory 'troubleshooting') | Should -BeFalse
        $output | Should -BeNullOrEmpty
    }

    It 'attempts heap dump collection after test log collection fails' {
        Set-Content -LiteralPath (Join-Path $script:WorkingDirectory 'crash.hprof') -Value 'heap dump'
        Mock Get-ChildItem { throw 'log scan failed' } -ParameterFilter { $Filter -eq '*test.log' }

        {
            & $script:Collector -StagingDirectory $script:StagingDirectory `
                -TestLogsArtifactName 'test-logs' -OomArtifactName 'oom-hprofs'
        } | Should -Throw -ExpectedMessage '*Test log collection failed: log scan failed*'

        Test-Path -LiteralPath (Join-Path $script:StagingDirectory 'troubleshooting/oom-hprofs.tar.gz') |
            Should -BeTrue
    }

    It 'keeps collected test logs when heap dump collection fails' {
        Set-Content -LiteralPath (Join-Path $script:WorkingDirectory 'sample-test.log') -Value 'test output'
        Mock Get-ChildItem { throw 'heap scan failed' } -ParameterFilter { $Filter -eq '*.hprof' }

        {
            & $script:Collector -StagingDirectory $script:StagingDirectory `
                -TestLogsArtifactName 'test-logs' -OomArtifactName 'oom-hprofs'
        } | Should -Throw -ExpectedMessage '*Heap dump collection failed: heap scan failed*'

        Test-Path -LiteralPath (Join-Path $script:StagingDirectory 'troubleshooting/test-logs.zip') | Should -BeTrue
    }

    It 'prints and durably captures both proxy logs only for failed jobs' -TestCases @(
        @{ Status = 'Failed'; Capture = $true }
        @{ Status = 'Succeeded'; Capture = $false }
        @{ Status = 'SucceededWithIssues'; Capture = $false }
        @{ Status = 'Canceled'; Capture = $false }
    ) {
        param($Status, $Capture)
        $env:AGENT_JOBSTATUS = $Status
        Set-Content -LiteralPath (Join-Path $script:WorkingDirectory 'test-proxy.log') -Value 'proxy stdout'
        Set-Content -LiteralPath (Join-Path $script:WorkingDirectory 'test-proxy-error.log') -Value 'proxy stderr'

        $output = & $script:Collector -StagingDirectory $script:StagingDirectory `
            -TestLogsArtifactName 'test-logs' -OomArtifactName 'oom-hprofs' `
            -LogFileDirectory $script:WorkingDirectory -TestProxyLogsDirectory 'test-proxy-vo-sample' 6>&1

        $proxyDirectory = Join-Path $script:StagingDirectory 'troubleshooting/test-proxy-vo-sample'
        Test-Path -LiteralPath $proxyDirectory | Should -Be $Capture
        if ($Capture) {
            Get-Content -LiteralPath (Join-Path $proxyDirectory 'test-proxy.log') | Should -Be 'proxy stdout'
            Get-Content -LiteralPath (Join-Path $proxyDirectory 'test-proxy-error.log') | Should -Be 'proxy stderr'
            ($output | Out-String) | Should -Match 'proxy stdout'
            ($output | Out-String) | Should -Match 'proxy stderr'
            ($output | Out-String) | Should -Match '##vso\[task\.setvariable variable=HAS_TROUBLESHOOTING\]true'
        } else {
            $output | Should -BeNullOrEmpty
        }
    }

    It 'flags a custom artifact variable for job-scoped proxy logs' {
        Set-Content -LiteralPath (Join-Path $script:WorkingDirectory 'test-proxy.log') -Value 'proxy stdout'
        $outputDirectory = Join-Path $script:StagingDirectory 'troubleshooting-test-proxy'

        $output = & (Join-Path $script:EngineeringRoot 'pipelines/scripts/Write-TestProxyLogs.ps1') `
            -LogFileDirectory $script:WorkingDirectory -OutputDirectory $outputDirectory `
            -ArtifactVariable 'HAS_TEST_PROXY_LOGS' 6>&1 | Out-String

        Get-Content -LiteralPath (Join-Path $outputDirectory 'test-proxy.log') | Should -Be 'proxy stdout'
        $output | Should -Match '##vso\[task\.setvariable variable=HAS_TEST_PROXY_LOGS\]true'
        $output | Should -Not -Match 'HAS_TROUBLESHOOTING'
    }

    It 'skips proxy logs on failure while the proxy is still running' {
        $env:AGENT_JOBSTATUS = 'Failed'
        Set-Content -LiteralPath (Join-Path $script:WorkingDirectory 'test-proxy.log') -Value 'proxy stdout'
        Set-Content -LiteralPath (Join-Path $script:WorkingDirectory 'sample-test.log') -Value 'test output'

        # Mirrors the template's expansion of -SkipTestProxyLogs:$True.
        & $script:Collector -StagingDirectory $script:StagingDirectory `
            -TestLogsArtifactName 'test-logs' -OomArtifactName 'oom-hprofs' `
            -LogFileDirectory $script:WorkingDirectory -SkipTestProxyLogs:$True

        Test-Path -LiteralPath (Join-Path $script:StagingDirectory 'troubleshooting/test-proxy') | Should -BeFalse
        Test-Path -LiteralPath (Join-Path $script:StagingDirectory 'troubleshooting/test-logs.zip') | Should -BeTrue
    }

    It 'does not stage empty proxy artifacts on failure when the proxy never started' {
        $env:AGENT_JOBSTATUS = 'Failed'

        & $script:Collector -StagingDirectory $script:StagingDirectory `
            -TestLogsArtifactName 'test-logs' -OomArtifactName 'oom-hprofs'

        Test-Path -LiteralPath (Join-Path $script:StagingDirectory 'troubleshooting') | Should -BeFalse
    }

    It 'still collects test logs and heap dumps when proxy log collection fails' {
        Set-Content -LiteralPath (Join-Path $script:WorkingDirectory 'sample-test.log') -Value 'test output'
        Set-Content -LiteralPath (Join-Path $script:WorkingDirectory 'crash.hprof') -Value 'heap dump'
        Mock Get-ChildItem { throw 'proxy scan failed' } -ParameterFilter { $Filter -eq 'test-proxy.log' }

        {
            & $script:Collector -StagingDirectory $script:StagingDirectory `
                -TestLogsArtifactName 'test-logs' -OomArtifactName 'oom-hprofs' -CaptureTestProxyLogs $true
        } | Should -Throw -ExpectedMessage '*Test-proxy log collection failed: proxy scan failed*'

        Test-Path -LiteralPath (Join-Path $script:StagingDirectory 'troubleshooting/test-logs.zip') | Should -BeTrue
        Test-Path -LiteralPath (Join-Path $script:StagingDirectory 'troubleshooting/oom-hprofs.tar.gz') | Should -BeTrue
    }
}

Describe 'Troubleshooting artifact pipeline template' -Tag 'UnitTest' {
    It 'collects both types in one task, even after earlier tasks fail' {
        $script:CombinedTemplate.steps.Count | Should -Be 1
        $task = $script:CombinedTemplate.steps[0]
        $task.task | Should -BeExactly 'PowerShell@2'
        $task.inputs.filePath | Should -BeExactly 'eng/pipelines/scripts/Get-Troubleshooting-Artifacts.ps1'
        $task.condition | Should -BeExactly 'always()'
        $task.inputs.arguments | Should -Match 'TestLogsArtifactName'
        $task.inputs.arguments | Should -Match 'OomArtifactName'
        $task.inputs.arguments | Should -Match ([regex]::Escape('-SkipTestProxyLogs:$${{ not(parameters.CaptureTestProxyLogs) }}'))
    }

    It 'preserves version-override names in the regular test template' {
        $buildAndTest = Get-Content (
            Join-Path $script:EngineeringRoot 'pipelines/templates/steps/build-and-test.yml'
        ) -Raw | ConvertFrom-Yaml -Ordered
        $key = '${{ if parameters.CollectTroubleshootingArtifacts }}'
        $versionKey = '${{ if eq(parameters.TestVersionSupport, ''true'') }}'
        $versioned = @(
            $buildAndTest.steps | Where-Object { $_.Contains($key) } |
                ForEach-Object {
                    $_[$key] | Where-Object { $_.Contains($versionKey) } |
                        ForEach-Object { $_[$versionKey] }
                }
        )
        $versioned.Count | Should -Be 1
        $versioned.parameters.TestLogsArtifactName | Should -BeExactly 'test-logs-vo-${{ parameters.VersionOverride }}'
        $versioned.parameters.OomArtifactName | Should -BeExactly 'oom-vo-${{ parameters.VersionOverride }}'
    }

    It 'uses one combined task for default and native tests' {
        foreach ($name in @('build-and-test.yml', 'build-and-test-native.yml')) {
            $content = Get-Content (
                Join-Path $script:EngineeringRoot "pipelines/templates/steps/$name"
            ) -Raw
            $content | Should -Not -Match 'retain-test-logs\.yml|retain-heap-dump-hprofs\.yml'
            if ($name -eq 'build-and-test.yml') {
                ([regex]::Matches($content, 'retain-troubleshooting-artifacts\.yml')).Count | Should -Be 2
            } else {
                ([regex]::Matches($content, 'retain-troubleshooting-artifacts\.yml')).Count | Should -Be 1
            }
        }

    }

    It 'collects diagnostics after proxy shutdown and before cleanup in CI tests' {
        $job = (Get-Content (
            Join-Path $script:EngineeringRoot 'pipelines/templates/jobs/ci.tests.yml'
        ) -Raw | ConvertFrom-Yaml -Ordered).jobs[0]
        $templates = @($job.steps | ForEach-Object { $_.template })
        $shutdown = [array]::IndexOf($templates, '/eng/pipelines/templates/steps/shutdown-test-proxy.yml')
        $collect = [array]::IndexOf($templates, '/eng/pipelines/templates/steps/retain-troubleshooting-artifacts.yml')
        $cleanup = [array]::IndexOf($templates, '/eng/pipelines/templates/steps/post-job-cleanup.yml')
        $shutdown | Should -BeGreaterThan -1
        $collect | Should -BeGreaterThan $shutdown
        $cleanup | Should -BeGreaterThan $collect
        ($job.steps | Where-Object { $_.template -like '*/build-and-test.yml' }).
            parameters.CollectTroubleshootingArtifacts | Should -BeFalse
    }

    It 'collects each version override before the next override can clean its logs and proxy logs once after shutdown' {
        $job = (Get-Content (
            Join-Path $script:EngineeringRoot 'pipelines/templates/jobs/ci.versions.tests.yml'
        ) -Raw | ConvertFrom-Yaml -Ordered).jobs[0]
        $key = '${{ each versionOverride in parameters.VersionOverrides }}'
        $loopIndex = [array]::IndexOf(@($job.steps | ForEach-Object { $_.Contains($key) }), $true)
        $steps = $job.steps[$loopIndex][$key]
        $guardKey = '${{ if gt(length(parameters.VersionOverrides), 0) }}'
        $guarded = @($job.steps | Where-Object { $_.Contains($guardKey) })
        $guarded.Count | Should -Be 2

        $start = $guarded[0][$guardKey]
        $start.Count | Should -Be 1
        $start[0].template | Should -Be '/eng/common/testproxy/test-proxy-tool.yml'
        $start[0].parameters.runProxy | Should -BeTrue

        # The shared install step can't reinstall into the same tool path, so the proxy runs once.
        ($steps | ForEach-Object { $_.template }) | Should -Not -Contain '/eng/common/testproxy/test-proxy-tool.yml'
        ($steps | ForEach-Object { $_.template }) | Should -Not -Contain '/eng/pipelines/templates/steps/shutdown-test-proxy.yml'
        $steps[0].parameters.CollectTroubleshootingArtifacts | Should -BeFalse
        $steps[1].template | Should -Be '/eng/pipelines/templates/steps/retain-troubleshooting-artifacts.yml'
        $steps[1].parameters.TestLogsArtifactName | Should -Be 'test-logs-vo-${{ versionOverride }}'
        $steps[1].parameters.OomArtifactName | Should -Be 'oom-vo-${{ versionOverride }}'
        $steps[1].parameters.CaptureTestProxyLogs | Should -BeFalse

        $afterLoop = $job.steps.IndexOf($guarded[1])
        $afterLoop | Should -BeGreaterThan $loopIndex
        $stop = $guarded[1][$guardKey]
        $stop[0].template | Should -Be '/eng/pipelines/templates/steps/shutdown-test-proxy.yml'
        $stop[1].inputs.filePath | Should -Be 'eng/pipelines/scripts/Write-TestProxyLogs.ps1'
        $stop[1].inputs.arguments | Should -Match 'troubleshooting-test-proxy'
        $stop[1].inputs.arguments | Should -Match '-ArtifactVariable HAS_TEST_PROXY_LOGS'
        $stop[1].condition | Should -Be 'failed()'
        $job.steps[$afterLoop + 1].template | Should -Be '/eng/pipelines/templates/steps/post-job-cleanup.yml'

        # Per-override artifacts publish all of troubleshooting/, so the shared proxy logs get one job-level artifact.
        $proxyArtifact = @($job.templateContext.outputs | Where-Object { $_.displayName -eq 'Capture test-proxy logs' })
        $proxyArtifact.Count | Should -Be 1
        $proxyArtifact[0].targetPath | Should -Be '$(System.DefaultWorkingDirectory)/troubleshooting-test-proxy'
        $proxyArtifact[0].condition | Should -Be 'and(failed(), eq(variables[''HAS_TEST_PROXY_LOGS''], ''true''))'
    }

    It 'shuts down an existing proxy even after failure or cancellation' {
        $shutdown = Get-ShutdownTemplate
        $shutdown.parameters[0].name | Should -Be 'TimeoutSeconds'
        $shutdown.steps[0].condition | Should -Be 'and(always(), ne(variables[''PROXY_PID''], ''''))'

        $originalProxyPid = $env:PROXY_PID
        $proxy = Start-Process -FilePath (Get-Process -Id $PID).Path `
            -ArgumentList '-NoLogo', '-NoProfile', '-NonInteractive', '-Command', 'Start-Sleep -Seconds 60' `
            -PassThru
        try {
            $proxy.HasExited | Should -BeFalse
            $env:PROXY_PID = "$($proxy.Id)"
            $stopProxy = Get-ShutdownScript -TimeoutSeconds 10

            $output = & $stopProxy 6>&1

            $proxy.WaitForExit(5000) | Should -BeTrue
            $output | Should -Not -Match 'did not exit'
            # An already-exited proxy should not turn a successful test job into a failure.
            { & $stopProxy } | Should -Not -Throw
        } finally {
            $env:PROXY_PID = $originalProxyPid
            if (-not $proxy.HasExited) {
                Stop-Process -Id $proxy.Id -Force
            }
            $proxy.Dispose()
        }
    }

    It 'stops a proxy started with nohup like the shared Linux/macOS template' -Skip:$IsWindows {
        $pidFile = Join-Path $TestDrive 'test-proxy.pid'
        bash -c "nohup sleep 60 1>/dev/null 2>/dev/null & echo `$! > '$pidFile'"
        $proxyPid = [int](Get-Content $pidFile)
        $originalProxyPid = $env:PROXY_PID
        try {
            Get-Process -Id $proxyPid | Should -Not -BeNullOrEmpty
            $env:PROXY_PID = "$proxyPid"

            $output = & (Get-ShutdownScript -TimeoutSeconds 10) 6>&1

            Get-Process -Id $proxyPid -ErrorAction SilentlyContinue | Should -BeNullOrEmpty
            $output | Should -Not -Match 'did not exit'
        } finally {
            $env:PROXY_PID = $originalProxyPid
            Stop-Process -Id $proxyPid -Force -ErrorAction SilentlyContinue
        }
    }

    It 'warns instead of hanging when a killed proxy is never reaped' -Skip:(-not $IsLinux) {
        $pidFile = Join-Path $TestDrive 'zombie.pid'
        # The exec'd parent never calls wait(), like a container without an init process.
        $startInfo = [System.Diagnostics.ProcessStartInfo]::new('bash')
        $startInfo.ArgumentList.Add('-c')
        $startInfo.ArgumentList.Add("sleep 60 & echo `$! > '$pidFile'; exec sleep 60")
        $parent = [System.Diagnostics.Process]::Start($startInfo)
        $originalProxyPid = $env:PROXY_PID
        try {
            $deadline = [DateTime]::UtcNow.AddSeconds(10)
            while (-not ((Test-Path $pidFile) -and (Get-Content $pidFile))) {
                [DateTime]::UtcNow | Should -BeLessThan $deadline
                Start-Sleep -Milliseconds 50
            }
            $proxyPid = [int](Get-Content $pidFile)
            $env:PROXY_PID = "$proxyPid"

            $elapsed = Measure-Command { $script:zombieOutput = & (Get-ShutdownScript -TimeoutSeconds 2) 6>&1 }

            $elapsed.TotalSeconds | Should -BeLessThan 15
            (Get-Content "/proc/$proxyPid/stat" -Raw).Split(' ')[2] | Should -Be 'Z'
            "$script:zombieOutput" | Should -Match "##vso\[task.logissue type=warning\]Test proxy process $proxyPid did not exit within 2 seconds"
        } finally {
            $env:PROXY_PID = $originalProxyPid
            Stop-Process -Id $parent.Id -Force -ErrorAction SilentlyContinue
            $parent.Dispose()
        }
    }
}
