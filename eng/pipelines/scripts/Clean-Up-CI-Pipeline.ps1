# Copyright (c) Microsoft Corporation. All rights reserved.
# Licensed under the MIT License.

<#
.SYNOPSIS
Cleans locally built Maven cache entries, generated target directories, and recording assets after CI.

.DESCRIPTION
Removes target directories directly for both normal and From Source builds without requiring Maven or a JDK.
Preserves source files and staged troubleshooting artifacts. Cache cleanup errors are reported as warnings,
as with the previous continueOnError cache task; repository cleanup errors fail the task.
#>
param(
    [Parameter(Mandatory = $true)]
    [string]$RepositoryRoot,

    [Parameter(Mandatory = $true)]
    [string]$MavenCacheFolder
)

$ErrorActionPreference = 'Stop'
$RepositoryRoot = (Resolve-Path -LiteralPath $RepositoryRoot).Path
if (-not (Test-Path -LiteralPath (Join-Path $RepositoryRoot 'pom.xml') -PathType Leaf) -or
    -not (Test-Path -LiteralPath (Join-Path $RepositoryRoot 'sdk') -PathType Container)) {
    throw "Not an SDK repository root: '$RepositoryRoot'."
}

$cacheCleanupFailed = $false
try {
    & (Join-Path $PSScriptRoot '..' '..' 'scripts' 'Remove-Azure-Artifacts-From-Cache.ps1') `
        -MavenCacheFolder $MavenCacheFolder
} catch {
    $cacheCleanupFailed = $true
    Write-Host "##vso[task.logissue type=warning]Maven cache cleanup failed: $($_.Exception.Message)"
}

# Enumerate before removing so traversal never races with deletion of parent target directories.
$targets = @(Get-ChildItem -LiteralPath $RepositoryRoot -Directory -Filter target -Recurse |
    Sort-Object { $_.FullName.Length } -Descending)
foreach ($target in $targets) {
    Write-Host "Removing '$($target.FullName)'."
    Remove-Item -LiteralPath $target.FullName -Recurse -Force
}

$assets = Join-Path $RepositoryRoot '.assets'
if (Test-Path -LiteralPath $assets) {
    Write-Host "Removing '$assets'."
    Remove-Item -LiteralPath $assets -Recurse -Force
}

if ($cacheCleanupFailed) {
    Write-Host "##vso[task.complete result=SucceededWithIssues;]"
}
