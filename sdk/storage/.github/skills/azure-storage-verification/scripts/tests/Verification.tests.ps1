# Copyright (c) Microsoft Corporation. All rights reserved.
# Licensed under the MIT License.

BeforeAll {
    . (Join-Path $PSScriptRoot '..\Verification.ps1')
    $repo = Join-Path $TestDrive 'fixture repo'
    $module = Join-Path $repo 'sdk\storage\azure-storage-blob'
    $code = Join-Path $module 'src\main\java\Example.java'
    $log = Join-Path $module 'CHANGELOG.md'
    $xml = Join-Path $module 'target\surefire-reports\TEST-example.Tests.xml'
    $plan = Join-Path $TestDrive 'plan.json'
    $review = Join-Path $TestDrive 'review.json'
    New-Item -Type Directory -Path (Split-Path $code), (Split-Path $xml) -Force | Out-Null
    git --no-pager init -q $repo
    Set-Content (Join-Path $repo '.gitignore') 'target/'
    Set-Content $code 'original'
    git --no-pager -C $repo add .
    git --no-pager -C $repo -c user.name=Fixture -c user.email=fixture@example.invalid -c commit.gpgsign=false commit -qm base
    $base = git --no-pager -C $repo rev-parse HEAD
    Set-Content $code 'reference'
    git --no-pager -C $repo -c user.name=Fixture -c user.email=fixture@example.invalid -c commit.gpgsign=false commit -qam reference
    $head = git --no-pager -C $repo rev-parse HEAD
    function Invoke-Fixture {
        param([string]$ReviewPath)
        Invoke-StorageVerification $repo $repo $plan $ReviewPath
    }
    function Write-Review {
        param($Verdict = 'Verified')
        $id = (Get-VerificationSnapshot $repo $base $plan).Id
        @{ candidate = $id; reviewer = 'fixture'; verdict = $Verdict; evidence = 'Example.java:1' } |
            ConvertTo-Json | Set-Content $review
    }
}

AfterAll {
    # Git objects are read-only on Windows; Pester removes the fixture directory.
    Get-ChildItem -LiteralPath (Join-Path $repo '.git') -Recurse -Force -File |
        ForEach-Object { $_.IsReadOnly = $false }
}

Describe 'Storage evidence gate' -Tag UnitTest {
    BeforeEach {
        $definition = @{
            sourceBase = $base; sourceHead = $head; javaBase = $base
            tests = @(@{ module = 'azure-storage-blob'; class = 'example.Tests'; method = 'check'; cases = 1 })
            changelogs = @('azure-storage-blob')
        }
        $definition | ConvertTo-Json -Depth 5 | Set-Content $plan
        Set-Content $log 'Unreleased change'
        Set-Content $code 'candidate'
        $script:report = '<testsuite name="example.Tests" tests="1" failures="0" errors="0" skipped="0"><testcase classname="example.Tests" name="check"/></testsuite>'
        Mock Invoke-VerificationMaven {
            Set-Content $xml $script:report
            return 0
        }
    }

    It 'requires an independent review even after a passing run' {
        $result = Invoke-Fixture
        $result.Status | Should -Be 'Pending' -Because $result.Reason
        $result.Ready | Should -BeFalse
    }
    It 'accepts fresh evidence with a matching review' {
        Write-Review
        $result = Invoke-Fixture $review
        $result.Status | Should -Be 'Verified' -Because "$($result.Reason)"
        $result.Ready | Should -BeTrue
        $result.Executed.Count | Should -Be 1
        $result.SourceFiles.Count | Should -Be 1
    }
    It 'rejects a self-reported pass in the input plan' {
        $definition.Ready = $true
        $definition | ConvertTo-Json -Depth 5 | Set-Content $plan
        (Invoke-Fixture).Status | Should -Be 'Blocked'
        Should -Invoke Invoke-VerificationMaven -Times 0 -Exactly
    }
    It 'rejects an unavailable source revision' {
        $definition.sourceHead = 'a' * 40
        $definition | ConvertTo-Json -Depth 5 | Set-Content $plan
        (Invoke-Fixture).Checks.Source | Should -Be 'Blocked'
    }
    It 'still requires a source checkout for a legacy parity plan' {
        $result = Invoke-StorageVerification -Root $repo -PlanPath $plan
        $result.Mode | Should -Be 'Parity'
        $result.Checks.Source | Should -Be 'Blocked'
        Should -Invoke Invoke-VerificationMaven -Times 0 -Exactly
    }
    Context 'Java-only changes' {
        BeforeEach {
            $definition.Remove('sourceBase')
            $definition.Remove('sourceHead')
            $definition.mode = 'JavaOnly'
            $definition.javaHead = $head
            $definition | ConvertTo-Json -Depth 5 | Set-Content $plan
        }
        It 'requires independent review before accepting Java evidence' {
            $first = Invoke-StorageVerification -Root $repo -PlanPath $plan
            $first.Status | Should -Be 'Pending' -Because $first.Reason
            $first.Checks.Source | Should -Be 'NotApplicable'
            Write-Review
            $result = Invoke-StorageVerification -Root $repo -PlanPath $plan -ReviewPath $review
            $result.Ready | Should -BeTrue -Because "$($result.Reason)"
            $result.Executed.Count | Should -Be 1
            $result.SourceFiles.Count | Should -Be 0
        }
        It 'blocks a mixed plan or an implicit opt-out of parity' {
            $definition.sourceHead = $head
            $definition | ConvertTo-Json -Depth 5 | Set-Content $plan
            (Invoke-StorageVerification -Root $repo -PlanPath $plan).Checks.Plan | Should -Be 'Blocked'
            $definition.Remove('sourceHead')
            $definition.Remove('mode')
            $definition | ConvertTo-Json -Depth 5 | Set-Content $plan
            (Invoke-StorageVerification -Root $repo -PlanPath $plan).Checks.Plan | Should -Be 'Blocked'
            Should -Invoke Invoke-VerificationMaven -Times 0 -Exactly
        }
        It 'rejects an unexpected source checkout' {
            (Invoke-Fixture).Checks.Source | Should -Be 'Blocked'
            Should -Invoke Invoke-VerificationMaven -Times 0 -Exactly
        }
        It 'requires a pinned Java head' {
            $definition.Remove('javaHead')
            $definition | ConvertTo-Json -Depth 5 | Set-Content $plan
            (Invoke-StorageVerification -Root $repo -PlanPath $plan).Checks.Plan | Should -Be 'Blocked'
        }
        It 'reports a stale Java head through the CLI without requesting SourceRoot' {
            $definition.javaHead = $base
            $definition | ConvertTo-Json -Depth 5 | Set-Content $plan
            $out = Join-Path $TestDrive 'java-only'
            $cli = Join-Path $PSScriptRoot '..\Invoke-StorageVerification.ps1'
            pwsh -NonInteractive -NoProfile -File $cli -RepositoryRoot $repo -PlanPath $plan -OutputDirectory $out | Out-Null
            $LASTEXITCODE | Should -Be 1
            $result = Get-Content -Raw (Join-Path $out 'verification.json') | ConvertFrom-Json
            $result.Status | Should -Be 'Stale'
            Get-Content -Raw (Join-Path $out 'report.md') | Should -Match 'Mode: JavaOnly'
        }
    }
    It 'requires the planned changelog' {
        Remove-Item -LiteralPath $log
        (Invoke-Fixture).Checks.Scope | Should -Be 'Failed'
    }
    It 'rejects a nonzero Maven exit even with XML present' {
        Mock Invoke-VerificationMaven { Set-Content $xml $script:report; return 1 }
        (Invoke-Fixture).Reason | Should -Be 'Maven exit 1'
    }
    It 'does not reuse an earlier report' {
        Set-Content $xml $script:report
        (Get-Item $xml).LastWriteTimeUtc = [datetime]::UtcNow.AddMinutes(-10)
        Mock Invoke-VerificationMaven { return 0 }
        (Invoke-Fixture).Reason | Should -BeLike 'Stale report:*'
    }
    It 'rejects <problem> in a nominally passing report' -ForEach @(
        @{ problem = 'skipped'; replacement = '><skipped/></testcase>' }
        @{ problem = 'error'; replacement = '><error/></testcase>' }
        @{ problem = 'failure'; replacement = '><failure/></testcase>' }
        @{ problem = 'malformed XML'; replacement = '>' }
    ) {
        $script:report = $script:report.Replace('/></testsuite>', "$replacement</testsuite>")
        (Invoke-Fixture).Checks.Execution | Should -Be 'Failed'
    }
    It 'does not count a method with a similar name' {
        $script:report = $script:report.Replace('check','checkOther')
        (Invoke-Fixture).Reason | Should -BeLike 'Expected 1 cases*found 0'
    }
    It 'requires all parameterized cases' {
        $definition.tests[0].cases = 2
        $definition | ConvertTo-Json -Depth 5 | Set-Content $plan
        $script:report = $script:report.Replace('check','check[1]')
        (Invoke-Fixture).Reason | Should -BeLike 'Expected 2 cases*found 1'
    }
    It 'invalidates a review when an untracked changelog changes' {
        Write-Review
        Add-Content $log 'second edit'
        (Invoke-Fixture $review).Status | Should -Be 'Stale'
    }
    It 'detects tracked edits during the run' {
        Mock Invoke-VerificationMaven { Set-Content $xml $script:report; Add-Content $code 'edit'; return 0 }
        (Invoke-Fixture).Checks.Snapshot | Should -Be 'Stale'
    }
    It 'honors a negative independent verdict' {
        Write-Review 'Gaps'
        (Invoke-Fixture $review).Checks.IndependentReview | Should -Be 'Failed'
    }
    It 'rejects missing reports even when Maven exits successfully' {
        Remove-Item -LiteralPath $xml -ErrorAction SilentlyContinue
        Mock Invoke-VerificationMaven { return 0 }
        (Invoke-Fixture).Reason | Should -BeLike 'Missing report:*'
    }
    It 'blocks a fabricated review with no evidence' {
        Set-Content $review '{"verdict":"Verified","Ready":true}'
        (Invoke-Fixture $review).Checks.IndependentReview | Should -Be 'Blocked'
    }
    It 'writes a failing CLI report and exits nonzero before invoking Maven' {
        $out = Join-Path $TestDrive 'cli-run'
        Remove-Item -LiteralPath $log
        $cli = Join-Path $PSScriptRoot '..\Invoke-StorageVerification.ps1'
        pwsh -NoProfile -File $cli -RepositoryRoot $repo -SourceRoot $repo -PlanPath $plan -OutputDirectory $out | Out-Null
        $LASTEXITCODE | Should -Be 1
        $result = Get-Content -Raw (Join-Path $out 'verification.json') | ConvertFrom-Json
        $result.Ready | Should -BeFalse
        $result.Checks.Scope | Should -Be 'Failed'
        Get-Content -Raw (Join-Path $out 'report.md') | Should -Match 'Missing changelog'
    }
}
