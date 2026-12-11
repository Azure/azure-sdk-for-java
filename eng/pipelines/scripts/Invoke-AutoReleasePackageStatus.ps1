# Copyright (c) Microsoft Corporation. All rights reserved.
# Licensed under the MIT License.
#Requires -Version 7.0

[CmdletBinding()]
param(
    [Parameter(Mandatory)][string] $PackageInfoDirectory,
    [Parameter(Mandatory)][string] $AzSdkExePath
)

Set-StrictMode -Version 4
$ErrorActionPreference = 'Stop'

$packageInfoFiles = @(Get-ChildItem -LiteralPath $PackageInfoDirectory -Filter '*.json' -File | Sort-Object Name |
    Select-Object -ExpandProperty FullName)
if ($packageInfoFiles.Count -eq 0) {
    throw "No auto-release package info files found in '$PackageInfoDirectory'."
}

$scriptPath = Join-Path $PSScriptRoot '..' '..' 'common' 'scripts' 'Mark-PackageReleased.ps1'
& $scriptPath -PackageInfoFiles $packageInfoFiles -AzSdkExePath $AzSdkExePath
