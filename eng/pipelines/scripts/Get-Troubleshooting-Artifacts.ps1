# Copyright (c) Microsoft Corporation. All rights reserved.
# Licensed under the MIT License.

<#
.SYNOPSIS
Collects test logs, heap dumps, and failed test-proxy logs for pipeline troubleshooting.

.DESCRIPTION
Runs all collectors even if one fails, and fails the task after reporting any collection errors.
On failed jobs, prints test-proxy logs and copies them into troubleshooting for durable artifact publishing.
#>
param(
    [Parameter(Mandatory = $true)]
    [string]$StagingDirectory,

    [Parameter(Mandatory = $true)]
    [string]$TestLogsArtifactName,

    [Parameter(Mandatory = $true)]
    [string]$OomArtifactName,

    [string]$LogFileDirectory = (Get-Location).Path,

    [string]$TestProxyLogsDirectory = 'test-proxy',

    [bool]$CaptureTestProxyLogs = ($env:AGENT_JOBSTATUS -eq 'Failed'),

    # Set when the proxy is still running and its logs are collected by a later step.
    [switch]$SkipTestProxyLogs
)

$ErrorActionPreference = 'Stop'
$failures = @()

if ($CaptureTestProxyLogs -and -not $SkipTestProxyLogs) {
    try {
        & (Join-Path $PSScriptRoot 'Write-TestProxyLogs.ps1') `
            -LogFileDirectory $LogFileDirectory `
            -OutputDirectory (Join-Path $StagingDirectory 'troubleshooting' $TestProxyLogsDirectory)
    } catch {
        $failures += "Test-proxy log collection failed: $($_.Exception.Message)"
    }
}

try {
    & (Join-Path $PSScriptRoot 'Get-Test-Logs.ps1') `
        -StagingDirectory $StagingDirectory -TestLogsArtifactName $TestLogsArtifactName
} catch {
    $failures += "Test log collection failed: $($_.Exception.Message)"
}

$global:LASTEXITCODE = 0
try {
    & (Join-Path $PSScriptRoot 'Get-Heap-Dump-Hprofs.ps1') `
        -StagingDirectory $StagingDirectory -OomArtifactName $OomArtifactName
    if ($LASTEXITCODE -ne 0) {
        throw "tar failed with exit code $LASTEXITCODE."
    }
} catch {
    $failures += "Heap dump collection failed: $($_.Exception.Message)"
}

if ($failures.Count -gt 0) {
    throw ($failures -join [Environment]::NewLine)
}
