# Copyright (c) Microsoft Corporation. All rights reserved.
# Licensed under the MIT License.

BeforeAll {
    $root = Join-Path $PSScriptRoot '..' '..' '..' '..' '..' '..' '..'
    $script:Checker = Join-Path $root 'sdk/storage/.github/skills/azure-storage-spec-readiness/scripts/Test-StorageHeaderReadiness.ps1'

    function Save-Specification {
        $script:Spec | ConvertTo-Json -Depth 15 | Set-Content -LiteralPath $script:SpecPath
    }

    function Invoke-Readiness {
        param([hashtable]$Overrides = @{})

        Save-Specification
        $parameters = @{
            SpecificationPath = $script:SpecPath
            OperationId = 'Share_GetProperties'
            Method = 'get'
            HeaderName = 'x-ms-feature-time'
            ExpectedWireType = 'string'
            ExpectedWireFormat = 'date-time-rfc1123'
            GeneratedHeadersPath = $script:HeadersPath
            GeneratedGetter = 'getFeatureTime'
            GeneratedType = 'OffsetDateTime'
        }
        foreach ($key in $Overrides.Keys) {
            $parameters[$key] = $Overrides[$key]
        }
        $json = & $script:Checker @parameters
        $code = $LASTEXITCODE
        return @{ Code = $code; Result = ($json | ConvertFrom-Json) }
    }
}

Describe 'Storage response-header specification gate' -Tag 'UnitTest' {
    BeforeEach {
        $script:SpecPath = Join-Path $TestDrive 'spec.json'
        $script:HeadersPath = Join-Path $TestDrive 'Headers.java'
        $script:Spec = @{
            swagger = '2.0'
            'x-ms-paths' = @{
                '/{shareName}?restype=share' = @{
                    get = @{
                        operationId = 'Share_GetProperties'
                        responses = @{
                            '200' = @{
                                headers = @{
                                    'x-ms-feature-time' = @{ type = 'string'; format = 'date-time-rfc1123' }
                                }
                            }
                        }
                    }
                }
            }
        }
        $script:Operation = $script:Spec['x-ms-paths']['/{shareName}?restype=share'].get
        $script:Generated = @'
public final class Headers {
    private static final HttpHeaderName FEATURE_TIME
        = HttpHeaderName.fromString("x-ms-feature-time");
    public OffsetDateTime getFeatureTime() { return null; }
}
'@
        Set-Content -LiteralPath $script:HeadersPath -Value $script:Generated
    }

    It 'allows implementation only when the operation contract and typed header exist' {
        $check = Invoke-Readiness
        $check.Code | Should -Be 0
        $check.Result.status | Should -Be 'ready'
        $check.Result.specificationReady | Should -BeTrue
        $check.Result.generatedHeaderReady | Should -BeTrue
        $check.Result.readyForImplementation | Should -BeTrue
        $check.Result.blockers.Count | Should -Be 0
        $check.Result.specificationSha256.Length | Should -Be 64
        $check.Result.generatedHeadersSha256.Length | Should -Be 64
    }

    It 'blocks a missing header even when generated code already mentions it' {
        $script:Operation.responses['200'].headers.Clear()
        $check = Invoke-Readiness
        $check.Code | Should -Be 2
        $check.Result.specificationReady | Should -BeFalse
        $check.Result.readyForImplementation | Should -BeFalse
        $check.Result.nextAction | Should -Be 'update-spec'
    }

    It 'blocks a missing specification file' {
        $check = Invoke-Readiness @{ SpecificationPath = (Join-Path $TestDrive 'missing.json') }
        $check.Code | Should -Be 2
        $check.Result.specificationReady | Should -BeFalse
        $check.Result.readyForImplementation | Should -BeFalse
    }

    It 'fails explicitly on malformed JSON instead of producing ready evidence' {
        $invalid = Join-Path $TestDrive 'invalid.json'
        Set-Content -LiteralPath $invalid -Value '{invalid'
        { Invoke-Readiness @{ SpecificationPath = $invalid } } | Should -Throw
    }

    It 'matches HTTP header names case-insensitively' {
        $check = Invoke-Readiness @{ HeaderName = 'X-MS-FEATURE-TIME' }
        $check.Code | Should -Be 0
        $check.Result.readyForImplementation | Should -BeTrue
    }

    It 'does not accept a header found only on a different operation' {
        $script:Spec.paths = @{
            '/other' = @{ get = @{ operationId = 'Other'; responses = $script:Operation.responses } }
        }
        $script:Operation.responses = @{ '200' = @{ headers = @{} } }
        (Invoke-Readiness).Result.specificationReady | Should -BeFalse
    }

    It 'requires the selected HTTP method and response status' -TestCases @(
        @{ Overrides = @{ Method = 'head' } }
        @{ Overrides = @{ StatusCode = '201' } }
    ) {
        param($Overrides)
        $check = Invoke-Readiness $Overrides
        $check.Code | Should -Be 2
        $check.Result.readyForImplementation | Should -BeFalse
    }

    It 'blocks an incorrect wire type or format' -TestCases @(
        @{ Overrides = @{ ExpectedWireType = 'integer' } }
        @{ Overrides = @{ ExpectedWireFormat = 'date-time' } }
    ) {
        param($Overrides)
        (Invoke-Readiness $Overrides).Result.specificationReady | Should -BeFalse
    }

    It 'requires generation when the typed header file is missing' {
        $check = Invoke-Readiness @{ GeneratedHeadersPath = (Join-Path $TestDrive 'missing.java') }
        $check.Code | Should -Be 2
        $check.Result.specificationReady | Should -BeTrue
        $check.Result.generatedHeaderReady | Should -BeFalse
        $check.Result.nextAction | Should -Be 'regenerate'
    }

    It 'requires both the wire declaration and correctly typed getter' -TestCases @(
        @{ Source = 'public class Headers { public OffsetDateTime getFeatureTime() { return null; } }' }
        @{ Source = 'private static final HttpHeaderName FEATURE_TIME = HttpHeaderName.fromString("x-ms-feature-time");' }
        @{ Source = "private static final HttpHeaderName FEATURE_TIME = HttpHeaderName.fromString(`"x-ms-feature-time`");`npublic String getFeatureTime() { return null; }" }
        @{ Source = "// x-ms-feature-time`npublic OffsetDateTime getFeatureTime() { return null; }" }
    ) {
        param($Source)
        Set-Content -LiteralPath $script:HeadersPath -Value $Source
        $check = Invoke-Readiness
        $check.Code | Should -Be 2
        $check.Result.generatedHeaderReady | Should -BeFalse
    }

    It 'blocks unresolved response or header references' -TestCases @(
        @{ ResponseReference = $true }
        @{ ResponseReference = $false }
    ) {
        param($ResponseReference)
        if ($ResponseReference) {
            $script:Operation.responses['200'] = @{ '$ref' = '#/responses/Properties' }
        }
        else {
            $script:Operation.responses['200'].headers['x-ms-feature-time'] = @{ '$ref' = '#/headers/Time' }
        }
        (Invoke-Readiness).Result.readyForImplementation | Should -BeFalse
    }

    It 'blocks duplicate matching operations rather than choosing one' {
        $script:Spec.paths = @{ '/duplicate' = @{ get = $script:Operation } }
        (Invoke-Readiness).Result.specificationReady | Should -BeFalse
    }

    It 'does not claim support for other specification formats' {
        $script:Spec.Remove('swagger')
        $script:Spec.openapi = '3.0.0'
        (Invoke-Readiness).Result.readyForImplementation | Should -BeFalse
    }

    It 'records current file hashes rather than reusing stale evidence' {
        $first = Invoke-Readiness
        $script:Operation.description = 'Updated contract documentation.'
        $second = Invoke-Readiness
        $first.Result.specificationSha256 | Should -Not -Be $second.Result.specificationSha256
        $second.Result.readyForImplementation | Should -BeTrue
    }
}
