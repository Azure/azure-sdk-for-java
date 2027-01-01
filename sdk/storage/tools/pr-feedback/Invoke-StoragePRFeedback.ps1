#Requires -Version 7.0
#Requires -PSEdition Core

# Copyright (c) Microsoft Corporation. All rights reserved.
# Licensed under the MIT License.

<#
.SYNOPSIS
Commits Storage PR feedback fixes, or publishes explicitly approved responses.
#>

[CmdletBinding(DefaultParameterSetName = 'Prepare')]
param(
    [Parameter(Mandatory = $true, ParameterSetName = 'Prepare')]
    [string]$PullRequestUrl,

    [Parameter(Mandatory = $true)]
    [string]$Repository,

    [Parameter(ParameterSetName = 'Prepare')]
    [Parameter(Mandatory = $true, ParameterSetName = 'Publish')]
    [string]$StateDirectory,

    [Parameter(ParameterSetName = 'Prepare')]
    [string]$Model,

    [Parameter(ParameterSetName = 'Prepare')]
    [switch]$SkipCopilotReview,

    [Parameter(Mandatory = $true, ParameterSetName = 'Publish')]
    [switch]$Publish,

    [Parameter(Mandatory = $true, ParameterSetName = 'Publish')]
    [string]$ApprovedHeadSha,

    [Parameter(ParameterSetName = 'Publish')]
    [switch]$Approve,

    [Parameter(ParameterSetName = 'Publish')]
    [string]$ResponsesFile
)

$ErrorActionPreference = 'Stop'
if ($PSCmdlet.ParameterSetName -eq 'Publish' -and (-not $Publish -or -not $Approve)) {
    throw 'Publishing responses requires both -Publish and -Approve after reviewing the branch head.'
}

$python = (Get-Command python -ErrorAction SilentlyContinue) ?? (Get-Command python3 -ErrorAction SilentlyContinue)
if (-not $python) {
    throw 'Python 3.10+ is required on PATH.'
}

if (-not $StateDirectory) {
    $StateDirectory = Join-Path ([IO.Path]::GetTempPath()) "storage-pr-feedback-$([guid]::NewGuid().ToString('N'))"
}
$StateDirectory = [IO.Path]::GetFullPath($StateDirectory, (Get-Location).Path)
$repoRoot = (Resolve-Path (Join-Path $PSScriptRoot '..\..\..\..')).Path
$comparison = if ($IsWindows) { [StringComparison]::OrdinalIgnoreCase } else { [StringComparison]::Ordinal }
if ($StateDirectory.Equals($repoRoot, $comparison) -or
    $StateDirectory.StartsWith($repoRoot + [IO.Path]::DirectorySeparatorChar, $comparison)) {
    throw 'Choose a state directory outside the repository checkout.'
}

$worker = Join-Path $PSScriptRoot 'pr_feedback.py'
$common = @('--repository', $Repository, '--state-dir', $StateDirectory)
Write-Host "State directory: $StateDirectory"

function Invoke-FeedbackWorker {
    param([string[]]$Arguments)

    & $python.Source $worker @Arguments
    if ($LASTEXITCODE -ne 0) {
        throw "Storage feedback stage '$($Arguments[0])' failed with exit code $LASTEXITCODE."
    }
}

if ($PSCmdlet.ParameterSetName -eq 'Publish') {
    $arguments = @('publish') + $common + @('--approved-head-sha', $ApprovedHeadSha, '--approve')
    if ($ResponsesFile) {
        $arguments += @('--responses-file', $ResponsesFile)
    }
    Invoke-FeedbackWorker -Arguments $arguments
} else {
    if (Test-Path -LiteralPath $StateDirectory) {
        throw 'Use a new state directory for a new feedback batch. Existing state was not modified.'
    }
    $collectArguments = @('collect') + $common +
        @('--pr-url', $PullRequestUrl, '--batch-id', "local-$([guid]::NewGuid().ToString('N'))")
    $commitArguments = @('commit') + $common
    if (-not $SkipCopilotReview) {
        $collectArguments += '--request-review'
        $commitArguments += '--request-review'
    }
    Invoke-FeedbackWorker -Arguments $collectArguments
    $prepareArguments = @('prepare', '--state-dir', $StateDirectory)
    if ($Model) {
        $prepareArguments += @('--model', $Model)
    }
    Invoke-FeedbackWorker -Arguments $prepareArguments
    Invoke-FeedbackWorker -Arguments $commitArguments
    Write-Host 'Review the commit and response plan, then use -Publish -Approve with this state and the reviewed head SHA.'
}
