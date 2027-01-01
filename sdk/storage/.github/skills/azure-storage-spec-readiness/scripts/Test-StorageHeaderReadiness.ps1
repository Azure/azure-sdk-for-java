#Requires -Version 7.0
# Copyright (c) Microsoft Corporation. All rights reserved.
# Licensed under the MIT License.

[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)]
    [string]$SpecificationPath,
    [Parameter(Mandatory = $true)]
    [string]$OperationId,
    [Parameter(Mandatory = $true)]
    [ValidateSet('get', 'head', 'put', 'post', 'patch', 'delete', 'options', 'trace')]
    [string]$Method,
    [string]$StatusCode = '200',
    [Parameter(Mandatory = $true)]
    [string]$HeaderName,
    [Parameter(Mandatory = $true)]
    [string]$ExpectedWireType,
    [string]$ExpectedWireFormat,
    [Parameter(Mandatory = $true)]
    [string]$GeneratedHeadersPath,
    [Parameter(Mandatory = $true)]
    [string]$GeneratedGetter,
    [Parameter(Mandatory = $true)]
    [string]$GeneratedType
)

$ErrorActionPreference = 'Stop'
$blockers = [System.Collections.Generic.List[string]]::new()
$specificationHash = $null
$generatedHash = $null
$operationPath = $null
$wireType = $null
$wireFormat = $null

if (Test-Path -LiteralPath $SpecificationPath -PathType Leaf) {
    $specificationHash = (Get-FileHash -LiteralPath $SpecificationPath -Algorithm SHA256).Hash
    $specification = Get-Content -LiteralPath $SpecificationPath -Raw | ConvertFrom-Json -AsHashtable
    $operations = @(
        foreach ($section in @('paths', 'x-ms-paths')) {
            if ($specification.ContainsKey($section)) {
                foreach ($path in $specification[$section].Keys) {
                    $operation = $specification[$section][$path][$Method.ToLowerInvariant()]
                    if ($operation -and $operation.operationId -ceq $OperationId) {
                        @{ Path = $path; Operation = $operation }
                    }
                }
            }
        }
    )
    if ($specification.swagger -ne '2.0') {
        $blockers.Add('This checker requires resolved Swagger 2 JSON.')
    }
    elseif ($operations.Count -ne 1) {
        $blockers.Add("Expected exactly one $Method operation '$OperationId'; found $($operations.Count).")
    }
    else {
        $operationPath = $operations[0].Path
        $response = $operations[0].Operation.responses[$StatusCode]
        if (-not $response -or $response.ContainsKey('$ref')) {
            $blockers.Add("Response '$StatusCode' is missing or unresolved.")
        }
        else {
            $headers = @(
                if ($response.headers) {
                    $response.headers.GetEnumerator() |
                        Where-Object { $_.Key.Equals($HeaderName, [StringComparison]::OrdinalIgnoreCase) }
                }
            )
            if ($headers.Count -ne 1) {
                $blockers.Add("Header '$HeaderName' is missing or ambiguous on the selected response.")
            }
            elseif ($headers[0].Value.ContainsKey('$ref')) {
                $blockers.Add("Header '$HeaderName' has an unresolved reference.")
            }
            else {
                $wireType = $headers[0].Value.type
                $wireFormat = $headers[0].Value.format
                if ($wireType -cne $ExpectedWireType) {
                    $blockers.Add("Expected wire type '$ExpectedWireType'; found '$wireType'.")
                }
                if ($ExpectedWireFormat -and $wireFormat -cne $ExpectedWireFormat) {
                    $blockers.Add("Expected wire format '$ExpectedWireFormat'; found '$wireFormat'.")
                }
            }
        }
    }
}
else {
    $blockers.Add("Specification file is missing: '$SpecificationPath'.")
}
$specificationReady = $blockers.Count -eq 0

$headerDeclared = $false
$getterDeclared = $false
if (Test-Path -LiteralPath $GeneratedHeadersPath -PathType Leaf) {
    $generatedHash = (Get-FileHash -LiteralPath $GeneratedHeadersPath -Algorithm SHA256).Hash
    $source = Get-Content -LiteralPath $GeneratedHeadersPath -Raw
    $headerPattern = '(?m)^\s*(?:private|public)\s+static\s+final\s+HttpHeaderName\s+\w+\s*=\s*' +
        'HttpHeaderName\.fromString\("' + [regex]::Escape($HeaderName) + '"\)'
    $getterPattern = '(?m)^\s*public\s+' + [regex]::Escape($GeneratedType) + '\s+' +
        [regex]::Escape($GeneratedGetter) + '\s*\(\s*\)'
    $headerDeclared = [regex]::IsMatch($source, $headerPattern, [Text.RegularExpressions.RegexOptions]::IgnoreCase)
    $getterDeclared = [regex]::IsMatch($source, $getterPattern)
}
$generatedHeaderReady = $headerDeclared -and $getterDeclared
if (-not $generatedHeaderReady) {
    $blockers.Add("Generated header declaration or typed getter '$GeneratedGetter' is missing.")
}

$ready = $specificationReady -and $generatedHeaderReady
[ordered]@{
    status = $(if ($ready) { 'ready' } else { 'blocked' })
    specificationReady = $specificationReady
    generatedHeaderReady = $generatedHeaderReady
    readyForImplementation = $ready
    nextAction = $(if (-not $specificationReady) { 'update-spec' } elseif (-not $generatedHeaderReady) {
        'regenerate'
    } else { 'implement' })
    specificationSha256 = $specificationHash
    generatedHeadersSha256 = $generatedHash
    operationId = $OperationId
    method = $Method.ToLowerInvariant()
    operationPath = $operationPath
    statusCode = $StatusCode
    headerName = $HeaderName
    wireType = $wireType
    wireFormat = $wireFormat
    generatedGetter = $GeneratedGetter
    generatedType = $GeneratedType
    blockers = @($blockers.ToArray())
} | ConvertTo-Json -Depth 3
if (-not $ready) {
    exit 2
}
exit 0
