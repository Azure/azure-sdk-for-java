# Copyright (c) Microsoft Corporation. All rights reserved.
# Licensed under the MIT License.

<#
.SYNOPSIS
Regenerates the ListBlobs Arrow test fixtures in src/test/resources/arrow.

.DESCRIPTION
Runs ArrowFixtureGenerator.java, which writes the fixtures with the official Apache Arrow Java writer. The Arrow
libraries are resolved from their published POMs into the local Maven repository, so no POM in this repository (and
no entry in eng/versioning/external_dependencies.txt) is involved. The generator is run as a single-file Java program,
which requires a Java 11+ JDK on PATH; it is never compiled by the regular build.

See src/test/resources/arrow/README.md.

.PARAMETER ArrowVersion
The Apache Arrow Java version to generate with.
#>
param(
    [string] $ArrowVersion = "19.0.0"
)

$ErrorActionPreference = "Stop"

java --version *> $null
if ($LASTEXITCODE -ne 0) {
    throw "ArrowFixtureGenerator requires a Java 11+ JDK on PATH."
}

$moduleRoot = Resolve-Path (Join-Path $PSScriptRoot "../../..")
$generator = Join-Path $PSScriptRoot "ArrowFixtureGenerator.java"
$outputDirectory = Join-Path $moduleRoot "src/test/resources/arrow"
$workDirectory = Join-Path ([IO.Path]::GetTempPath()) "arrow-fixture-generator"
New-Item -ItemType Directory -Force $workDirectory | Out-Null

$localRepository = mvn help:evaluate "-Dexpression=settings.localRepository" -q -DforceStdout
if ($LASTEXITCODE -ne 0) {
    throw "Unable to determine the local Maven repository."
}

$classpath = @()
foreach ($artifactId in "arrow-vector", "arrow-memory-unsafe") {
    mvn -q dependency:get "-Dartifact=org.apache.arrow:${artifactId}:$ArrowVersion"
    if ($LASTEXITCODE -ne 0) {
        throw "Unable to download org.apache.arrow:${artifactId}:$ArrowVersion."
    }

    # Resolve the artifact's runtime dependencies from its own published POM.
    $artifactDirectory = Join-Path $localRepository "org/apache/arrow/$artifactId/$ArrowVersion"
    $classpathFile = Join-Path $workDirectory "$artifactId.classpath"
    mvn -q -f (Join-Path $artifactDirectory "$artifactId-$ArrowVersion.pom") dependency:build-classpath `
        "-DincludeScope=runtime" "-Dmdep.outputFile=$classpathFile"
    if ($LASTEXITCODE -ne 0) {
        throw "Unable to resolve the dependencies of org.apache.arrow:${artifactId}:$ArrowVersion."
    }

    $classpath += Join-Path $artifactDirectory "$artifactId-$ArrowVersion.jar"
    $classpath += (Get-Content $classpathFile -Raw).Trim()
}

# Arrow's memory allocator needs reflective access to java.nio on Java 16+.
java --add-opens=java.base/java.nio=ALL-UNNAMED -cp ($classpath -join [IO.Path]::PathSeparator) $generator `
    $outputDirectory
if ($LASTEXITCODE -ne 0) {
    throw "ArrowFixtureGenerator failed."
}
