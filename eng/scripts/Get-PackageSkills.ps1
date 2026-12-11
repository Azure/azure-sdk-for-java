#Requires -Version 7.0
# Copyright (c) Microsoft Corporation. All rights reserved.
# Licensed under the MIT License.

<#
.SYNOPSIS
Lists service-level and package-level skill files without loading or executing them.
.PARAMETER Path
A service or package directory, absolute or relative to RepositoryRoot.
.PARAMETER RepositoryRoot
The SDK repository root. Defaults to the repository containing this script.
#>
[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)]
    [ValidateNotNullOrEmpty()]
    [string]$Path,

    [ValidateNotNullOrEmpty()]
    [string]$RepositoryRoot = (Join-Path $PSScriptRoot '..' '..')
)

$ErrorActionPreference = 'Stop'
$root = Get-Item -LiteralPath $RepositoryRoot
if (-not $root.PSIsContainer) {
    throw "RepositoryRoot must be a directory: '$RepositoryRoot'."
}

$target = [System.IO.Path]::GetFullPath($Path, $root.FullName)
$relative = [System.IO.Path]::GetRelativePath($root.FullName, $target).Replace('\', '/')
$components = $relative.Split('/')
if ($components.Count -notin @(2, 3) -or $components[0] -cne 'sdk' -or
    @($components | Where-Object { $_.StartsWith('.') }).Count -gt 0) {
    throw "Path must identify sdk/<service> or sdk/<service>/<package> inside RepositoryRoot: '$Path'."
}
if (-not (Test-Path -LiteralPath $target -PathType Container)) {
    throw "Service or package directory does not exist: '$Path'."
}

function Get-SkillPaths {
    param([string]$Directory)

    $skillsDirectory = Join-Path $Directory '.github' 'skills'
    if (-not (Test-Path -LiteralPath $skillsDirectory)) {
        return
    }

    $paths = [string[]]@(
        Get-ChildItem -LiteralPath $skillsDirectory -Directory -Force |
            ForEach-Object {
                $skill = Join-Path $_.FullName 'SKILL.md'
                if (Test-Path -LiteralPath $skill -PathType Leaf) {
                    [System.IO.Path]::GetRelativePath($root.FullName, $skill).Replace('\', '/')
                }
            }
    )
    [System.Array]::Sort($paths, [System.StringComparer]::Ordinal)
    return $paths
}

$serviceDirectory = "sdk/$($components[1])"
$packageDirectory = if ($components.Count -eq 3) { $relative } else { $null }
$result = [ordered]@{
    serviceDirectory = $serviceDirectory
    packageDirectory = $packageDirectory
    serviceSkills = @(Get-SkillPaths -Directory (Join-Path $root.FullName 'sdk' $components[1]))
    packageSkills = @()
}
if ($packageDirectory) {
    $result.packageSkills = @(Get-SkillPaths -Directory $target)
}
$result | ConvertTo-Json -Depth 3
