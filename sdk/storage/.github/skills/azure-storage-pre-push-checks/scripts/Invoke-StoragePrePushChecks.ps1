#Requires -Version 7.0
# Copyright (c) Microsoft Corporation. All rights reserved.
# Licensed under the MIT License.

<#
.SYNOPSIS
Checks formatting, lint, Javadoc, and snippets on the complete Storage PR diff before pushing.
.PARAMETER BaseRef
The verified destination PR base revision. Scope is computed from its merge base with HEAD.
.PARAMETER OutputDirectory
Directory for command logs and the HEAD-bound result JSON; use a session or ignored directory.
.PARAMETER PlanOnly
Lists packages and commands without running checks. Never returns ReadyForPush=true.
#>
[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)][string]$BaseRef,
    [Parameter(Mandatory = $true)][string]$OutputDirectory,
    [string]$RepositoryRoot = (Join-Path $PSScriptRoot '..' '..' '..' '..' '..' '..'),
    [switch]$PlanOnly
)

$ErrorActionPreference = 'Stop'
$PSNativeCommandUseErrorActionPreference = $false
. (Join-Path $PSScriptRoot 'Storage-PrePush-Helpers.ps1')
New-Item -ItemType Directory -Path $OutputDirectory -Force | Out-Null
try {
    $result = Invoke-StoragePrePushChecks -RepositoryRoot $RepositoryRoot -BaseRef $BaseRef `
        -OutputDirectory $OutputDirectory -PlanOnly:$PlanOnly
}
catch {
    $result = @{
        Status = 'Failed'
        ReadyForPush = $false
        Messages = @($_.Exception.Message)
    }
}
$result | ConvertTo-Json -Depth 10 | Set-Content -LiteralPath (Join-Path $OutputDirectory 'pre-push.json')
Write-Host "Pre-push result: $($result.Status). Evidence: $(Join-Path $OutputDirectory 'pre-push.json')"
if ($result.Status -eq 'Failed') {
    $result.Messages | ForEach-Object { Write-Error $_ -ErrorAction Continue }
    exit 1
}
exit 0
