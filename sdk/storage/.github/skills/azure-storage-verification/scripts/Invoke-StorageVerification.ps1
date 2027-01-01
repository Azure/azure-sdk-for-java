#Requires -Version 7.4
# Copyright (c) Microsoft Corporation. All rights reserved.
# Licensed under the MIT License.

param(
    [Parameter(Mandatory)][string]$RepositoryRoot,
    [string]$SourceRoot,
    [Parameter(Mandatory)][string]$PlanPath,
    [Parameter(Mandatory)][string]$OutputDirectory,
    [string]$ReviewPath
)

$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot 'Verification.ps1')
$directory = New-Item -ItemType Directory -Path $OutputDirectory -ErrorAction Stop
$result = Invoke-StorageVerification $RepositoryRoot $SourceRoot $PlanPath $ReviewPath
$result | ConvertTo-Json -Depth 8 | Set-Content -LiteralPath (Join-Path $directory.FullName 'verification.json')
@(
    "# Storage verification: $($result.Status)"
    "Mode: $($result.Mode)"
    "Candidate: $($result.Candidate)"
    foreach ($item in $result.Checks.GetEnumerator()) { "- $($item.Key): $($item.Value)" }
    foreach ($execution in $result.Executed) { "- $execution" }
    $result.Reason
) | Set-Content -LiteralPath (Join-Path $directory.FullName 'report.md')
$result
if (!$result.Ready) { exit 1 }
