# Copyright (c) Microsoft Corporation. All rights reserved.
# Licensed under the MIT License.

Describe 'Blob Arrow benchmark matrix' {
    BeforeAll {
        $runner = Join-Path $PSScriptRoot '..\assets\Invoke-BlobListingBenchmark.ps1'
        $sha = git -C $PSScriptRoot rev-parse HEAD
        $options = @{ Baseline = $sha; Candidate = $sha; Preview = $true
            OutputDirectory = Join-Path $TestDrive 'preview' }
    }

    It 'preserves the bundled cases and separate GC pass without creating output' {
        $plan = & $runner @options | ConvertFrom-Json
        $plan.casesPerRevision | Should -Be 10
        $plan.timedSeconds | Should -Be 1800
        $plan.requiresPyArrow | Should -BeFalse
        $options.OutputDirectory | Should -Not -Exist
    }

    It 'counts batches separately from pages without a cross product' {
        $plan = & $runner @options -DecoderLayouts '0,2500x2,0+5000' -ClientListings '5x1,5000x20' |
            ConvertFrom-Json
        $plan.casesPerRevision | Should -Be 7
        $plan.listingTotals[1] | Should -Be 100000
        $plan.expectedCases | Should -Contain 'bench.ArrowDecode.decode|0+5000'
        $plan.requiresPyArrow | Should -BeTrue
    }

    It 'supports focused runs' {
        (& $runner @options -SmallDecoder | ConvertFrom-Json).casesPerRevision | Should -Be 1
        (& $runner @options -DecoderLayouts '' | ConvertFrom-Json).casesPerRevision | Should -Be 8
        (& $runner @options -ClientListings '' | ConvertFrom-Json).casesPerRevision | Should -Be 2
    }

    It 'rejects invalid or duplicate selections' {
        foreach ($bad in '5001', '5000+1', '2501x2', '5,5', '1,,2', '-1') {
            { & $runner @options -DecoderLayouts $bad } | Should -Throw
        }
        foreach ($bad in '0x2', '5001x1', '1x0', '5x1,5x1', 'x2') {
            { & $runner @options -ClientListings $bad } | Should -Throw
        }
        { & $runner @options -ClientListings '' -DecoderLayouts '' } | Should -Throw
    }
}
