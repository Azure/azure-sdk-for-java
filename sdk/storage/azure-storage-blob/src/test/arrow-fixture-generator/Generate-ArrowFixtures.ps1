# Copyright (c) Microsoft Corporation. All rights reserved.
# Licensed under the MIT License.

<#
.SYNOPSIS
Regenerates the full-schema and rejection fixtures using the official Apache Arrow Java writer.

.DESCRIPTION
Requires Java 11+ and Maven on PATH. The default writer version comes from the Blob POM's
shade-apache-arrow-format profile. Dependencies are resolved from published Arrow POMs and never added to the SDK.
See the Blob package's src/test/resources/arrow/README.md for the drift guards and update procedure.

.PARAMETER ArrowVersion
Overrides the writer version for explicit compatibility testing.
#>
[CmdletBinding()]
param(
    [string] $ArrowVersion
)

$ErrorActionPreference = "Stop"
$moduleRoot = (Resolve-Path (Join-Path $PSScriptRoot "..\..\..")).Path
$pomPath = Join-Path $moduleRoot "pom.xml"

$javaVersion = java -version 2>&1 | Out-String
$versionMatch = [regex]::Match($javaVersion, 'version "(\d+)')
if ($LASTEXITCODE -ne 0 -or -not $versionMatch.Success -or [int]$versionMatch.Groups[1].Value -lt 11) {
    throw "ArrowFixtureGenerator requires a Java 11+ JDK on PATH."
}

if (-not $ArrowVersion) {
    [xml] $pom = Get-Content -LiteralPath $pomPath -Raw
    $profile = $pom.project.profiles.profile | Where-Object { $_.id -eq "shade-apache-arrow-format" }
    $dependency = $profile.dependencies.dependency | Where-Object { $_.artifactId -eq "arrow-format" }
    $ArrowVersion = [string] $dependency.version
    if (-not $ArrowVersion) {
        throw "Cannot find arrow-format's version in the shade-apache-arrow-format profile."
    }
}

$workDirectory = Join-Path ([IO.Path]::GetTempPath()) ("azure-storage-arrow-fixtures-" + [guid]::NewGuid())
New-Item -ItemType Directory -Path $workDirectory | Out-Null
try {
    $localRepository = mvn -q -f $pomPath help:evaluate "-Dexpression=settings.localRepository" -DforceStdout
    if ($LASTEXITCODE -ne 0) {
        throw "Unable to determine the local Maven repository."
    }
    $localRepository = ($localRepository | Out-String).Trim()

    $classpath = @()
    foreach ($artifactId in "arrow-vector", "arrow-memory-unsafe") {
        mvn -q -f $pomPath dependency:get "-Dartifact=org.apache.arrow:${artifactId}:$ArrowVersion"
        if ($LASTEXITCODE -ne 0) {
            throw "Unable to download org.apache.arrow:${artifactId}:$ArrowVersion."
        }

        $artifactDirectory = Join-Path $localRepository "org\apache\arrow\$artifactId\$ArrowVersion"
        $classpathFile = Join-Path $workDirectory "$artifactId.classpath"
        mvn -q -f (Join-Path $artifactDirectory "$artifactId-$ArrowVersion.pom") dependency:build-classpath `
            "-DincludeScope=runtime" "-Dmdep.outputFile=$classpathFile"
        if ($LASTEXITCODE -ne 0) {
            throw "Unable to resolve the dependencies of org.apache.arrow:${artifactId}:$ArrowVersion."
        }
        $classpath += Join-Path $artifactDirectory "$artifactId-$ArrowVersion.jar"
        $classpath += (Get-Content -LiteralPath $classpathFile -Raw).Trim()
    }

    # Arrow's allocator needs access to java.nio on Java 16+.
    java --add-opens=java.base/java.nio=ALL-UNNAMED -cp ($classpath -join [IO.Path]::PathSeparator) `
        (Join-Path $PSScriptRoot "ArrowFixtureGenerator.java") (Join-Path $moduleRoot "src\test\resources\arrow")
    if ($LASTEXITCODE -ne 0) {
        throw "ArrowFixtureGenerator failed."
    }
}
finally {
    Remove-Item -LiteralPath $workDirectory -Recurse -Force
}
