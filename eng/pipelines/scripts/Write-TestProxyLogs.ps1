<#
.SYNOPSIS
Writes the contents of any test-proxy log files to the console for easier debugging.
Optionally copies them to the troubleshooting artifact directory.

.PARAMETER LogFileDirectory
The directory where the log files are located.

.PARAMETER OutputDirectory
The directory where copies of the logs will be retained for artifact publishing.

.PARAMETER ArtifactVariable
The pipeline variable set to 'true' when logs are retained, which gates artifact publishing.
#>
param(
    [Parameter(Mandatory = $true)]
    [string]$LogFileDirectory,

    [string]$OutputDirectory,

    [string]$ArtifactVariable = 'HAS_TROUBLESHOOTING'
)

$ErrorActionPreference = 'Stop'

foreach ($name in @('test-proxy.log', 'test-proxy-error.log')) {
    $files = @(Get-ChildItem -LiteralPath $LogFileDirectory -Filter $name -File)
    Write-Host "###### Found $($files.Count) $name file(s) under '$LogFileDirectory'"
    foreach ($file in $files) {
        if ($OutputDirectory) {
            New-Item -ItemType Directory -Path $OutputDirectory -Force | Out-Null
            Copy-Item -LiteralPath $file.FullName -Destination $OutputDirectory -Force
            Write-Host "##vso[task.setvariable variable=$ArtifactVariable]true"
        }
        Write-Host "##[group]$file"
        Get-Content -LiteralPath $file.FullName
        Write-Host "##[endgroup]"
    }
}
