# Copyright (c) Microsoft Corporation. All rights reserved.
# Licensed under the MIT License.

param(
  [Parameter(Mandatory)]
  [string] $Pool,
  [Parameter(Mandatory)]
  [string] $Image,
  [string] $ResolverOptions,
  [string] $ExtraArtifacts = 'none'
)

$ErrorActionPreference = 'Stop'
$PSNativeCommandUseErrorActionPreference = $false
$artifacts = @(
  'com.azure:azure-identity:1.19.0:pom'
  'com.azure:azure-identity:1.19.0:jar'
  'com.github.luben:zstd-jni:1.5.6-3:pom'
  'com.github.luben:zstd-jni:1.5.6-3:jar'
)
if ($ExtraArtifacts -and $ExtraArtifacts -ne 'none') {
  $extra = @($ExtraArtifacts.Split(',').Trim())
  if ($extra.Count -gt 12 -or @($extra -cnotmatch '^[A-Za-z0-9_][A-Za-z0-9_.-]*:[A-Za-z0-9_][A-Za-z0-9_.-]*:[A-Za-z0-9_][A-Za-z0-9_.+-]*:(pom|jar)$').Count) {
    throw 'Specify up to 12 extra artifacts as comma-separated group:artifact:version:pom or group:artifact:version:jar coordinates.'
  }
  $artifacts = @($artifacts + $extra | Select-Object -Unique)
}

$goal = 'org.apache.maven.plugins:maven-dependency-plugin:3.11.0'
$work = (New-Item -ItemType Directory -Path (Join-Path ([IO.Path]::GetTempPath()) "maven-feed-$([guid]::NewGuid())")).FullName

function Invoke-Probe($Phase, $Artifact, $Goal, [string[]] $Options) {
  $timer = [Diagnostics.Stopwatch]::StartNew()
  $output = (& mvn @Options $Goal 2>&1 | Out-String)
  $code = $LASTEXITCODE
  $status = if ($code -eq 0) { 'success' }
  elseif ($output -match 'Unexpected end of ZLIB input stream|Premature end of Content-Length') { 'truncated_response' }
  elseif ($output -match 'Connection reset') { 'connection_reset' }
  elseif ($output -match 'Read timed out') { 'read_timeout' }
  elseif ($output -match '(?i)status(?: code)?[: ]+(429|502|503|504)\b') { 'transient_http' }
  else { 'other' }
  [ordered]@{
    phase = $Phase
    artifact = $Artifact
    pool = $Pool
    image = $Image
    durationMs = $timer.ElapsedMilliseconds
    outcome = $status
    exitCode = $code
  } | ConvertTo-Json -Compress | Write-Host
  return ($code -eq 0)
}

try {
  & mvn --version
  if ($LASTEXITCODE -ne 0) { throw 'Could not determine Maven version.' }
  $pom = Join-Path $work 'pom.xml'
  @'
<project xmlns="http://maven.apache.org/POM/4.0.0">
  <modelVersion>4.0.0</modelVersion>
  <groupId>com.azure.tools</groupId>
  <artifactId>maven-feed-probe</artifactId>
  <version>1</version>
</project>
'@ | Set-Content -LiteralPath $pom

  $options = @('-B', '-ntp', '-f', $pom, "-Dmaven.repo.local=$(Join-Path $work 'repository')")
  $options += @(($ResolverOptions -split '\s+') | Where-Object { $_ })
  if (!(Invoke-Probe -Phase 'bootstrap' -Goal "${goal}:help" -Options $options)) {
    throw 'Maven dependency plugin bootstrap failed; target downloads were not attempted.'
  }

  $failed = $false
  foreach ($artifact in $artifacts) {
    $probeOptions = $options + @("-Dartifact=$artifact", '-Dtransitive=false')
    if (!(Invoke-Probe -Phase 'download' -Artifact $artifact -Goal "${goal}:get" -Options $probeOptions)) {
      $failed = $true
    }
  }
  if ($failed) { throw 'One or more Maven feed download probes failed.' }
} finally {
  Remove-Item -LiteralPath $work -Recurse -Force
}
