# Copyright (c) Microsoft Corporation. All rights reserved.
# Licensed under the MIT License.

class MavenArtifactInfo {
  [String] $GroupId
  [String] $ArtifactId
  [String] $LatestGAOrPatchVersion
  [String] $LatestReleasedVersion

  MavenArtifactInfo($ArtifactId, $LatestGAOrPatchVersion, $LatestReleasedVersion, $GroupId = "com.azure") {
    $this.ArtifactId = $ArtifactId
    $this.LatestGAOrPatchVersion = $LatestGAOrPatchVersion
    $this.LatestReleasedVersion = $LatestReleasedVersion
    $this.GroupId = $GroupId
  }
}

$RepoRoot = Resolve-Path "${PSScriptRoot}../../.."
$CommonScriptFilePath = Join-Path $RepoRoot "eng" "common" "scripts" "common.ps1"
. $CommonScriptFilePath

# Set the dependency version of an artifact in the version_client.txt file.
function SetDependencyVersion($GroupId = "com.azure", $ArtifactId, $Version) {
  $repoRoot = Resolve-Path "${PSScriptRoot}../../.."
  $setVersionFilePath = Join-Path $repoRoot "eng" "versioning" "set_versions.py"
  $cmdOutput = python $setVersionFilePath --new-version $Version --artifact-id $ArtifactId --group-id $GroupId
  $cmdOutput = python $setVersionFilePath --artifact-id $ArtifactId --group-id $GroupId --increment-version
}

# Set the current version of an artifact in the version_client.txt file
function SetCurrentVersion($GroupId, $ArtifactId, $Version) {
  $repoRoot = Resolve-Path "${PSScriptRoot}../../.."
  $setVersionFilePath = Join-Path $repoRoot "eng" "versioning" "set_versions.py"
  $cmdOutput = python $setVersionFilePath --new-version $Version --artifact-id $ArtifactId --group-id $GroupId
}

# Normalize version_client.txt for patch releases.
# This handles the edge case where some libraries within the same release pipeline
# got partially released (i.e., only some libraries in a release group received a
# stable release) instead of all libraries releasing together. In such cases, the
# unreleased libraries have a beta current-version (col3) but a GA dependency-version
# (col2). During patch generation, we need {x-version-update;...;current} markers to
# resolve to GA versions for non-patched artifacts, so we normalize col3 = col2
# only for the specific dependencies referenced by the patched artifacts.
function NormalizeVersionFileForPatching([string[]]$PatchedArtifactNames, [string[]]$PatchedPomFilePaths) {
  # Step 1: Scan patched artifacts' pom.xml files for {;current} dependencies
  $depsToNormalize = @{}
  foreach ($pomPath in $PatchedPomFilePaths) {
    if (Test-Path $pomPath) {
      $pomContent = Get-Content $pomPath -Raw
      $regex = [regex]'\{x-version-update;([^;]+);current\}'
      foreach ($match in $regex.Matches($pomContent)) {
        $depName = $match.Groups[1].Value
        if ($PatchedArtifactNames -notcontains $depName) {
          $depsToNormalize[$depName] = $true
        }
      }
    }
  }

  if ($depsToNormalize.Count -eq 0) {
    return
  }

  Write-Host "Dependencies to check for normalization: $($depsToNormalize.Keys -join ', ')"

  # Step 2: Normalize only those entries in version_client.txt where col3 is prerelease and col2 is GA
  $repoRoot = Resolve-Path "${PSScriptRoot}../../.."
  $versionFilePath = Join-Path $repoRoot "eng" "versioning" "version_client.txt"
  $lines = Get-Content $versionFilePath
  $newLines = @()
  $normalizedCount = 0

  foreach ($line in $lines) {
    if ($line.StartsWith('#') -or [string]::IsNullOrWhiteSpace($line)) {
      $newLines += $line
      continue
    }

    $parts = $line.Split(';')
    if ($parts.Length -ne 3) {
      $newLines += $line
      continue
    }

    $artifactName = $parts[0].Trim()

    if (-not $depsToNormalize.ContainsKey($artifactName)) {
      $newLines += $line
      continue
    }

    $dependencyVersion = $parts[1].Trim()
    $currentVersion = $parts[2].Trim()

    $parsedCurrent = [AzureEngSemanticVersion]::ParseVersionString($currentVersion)
    $parsedDependency = [AzureEngSemanticVersion]::ParseVersionString($dependencyVersion)

    if ($null -ne $parsedCurrent -and $parsedCurrent.IsPrerelease -and
        $null -ne $parsedDependency -and -not $parsedDependency.IsPrerelease) {
      $newLines += "$artifactName;$dependencyVersion;$dependencyVersion"
      $normalizedCount++
    } else {
      $newLines += $line
    }
  }

  if ($normalizedCount -gt 0) {
    Set-Content -Path $versionFilePath -Value $newLines -Encoding UTF8
  }
  Write-Host "Normalized $normalizedCount entries in version_client.txt for patch release."
}

# Update dependencies of the artifact.
function UpdateDependencyOfClientSDK() {
  $repoRoot = Resolve-Path "${PSScriptRoot}../../.."
  $updateVersionFilePath = Join-Path $repoRoot "eng" "versioning" "update_versions.py"
  $cmdOutput = python $updateVersionFilePath --skip-readme
}

# Get all azure com client artifact IDs from version_client.txt.
function GetAllAzComClientArtifactIds($GroupId = "com.azure") {
  $repoRoot = Resolve-Path "${PSScriptRoot}../../.."
  $versionFilePath = Join-Path $repoRoot "eng" "versioning" "version_client.txt"
  $artifactIds = @()
  foreach ($line in Get-Content $versionFilePath) {
    if ($line -and !$line.StartsWith("#") -and $line.StartsWith("${GroupId}:")) {
      $artifactId = $line.Split(";")[0].Split(":")[1]
      if ($artifactId -like "azure-*" -and $artifactId -notlike "azure-spring*") {
        $artifactIds += $artifactId
      }
    }
  }
  return $artifactIds
}

# Get version info for an artifact.
function GetVersionInfoForAnArtifactId([String]$GroupId = "com.azure", [String]$ArtifactId) {
  $groupPath = $GroupId -replace '\.', '/'
  # Use the internal Azure Artifacts feed instead of repo1.maven.org because the public
  # Maven Central endpoint is blocked on the build agent network.
  $mavenMetadataUrl = "$PackageRepositoryUri/$groupPath/$($ArtifactId)/maven-metadata.xml"
  $headers = @{}
  if ($env:SYSTEM_ACCESSTOKEN -and $PackageRepositoryUri -match "pkgs.dev.azure.com") {
    $headers["Authorization"] = "Bearer $env:SYSTEM_ACCESSTOKEN"
  }
  $webResponseObj = Invoke-WebRequest -Uri $mavenMetadataUrl -UserAgent "azure-sdk-for-java" -Headers $headers
  $versions = ([xml]$webResponseObj.Content).metadata.versioning.versions.version
  $semVersions = $versions | ForEach-Object { [AzureEngSemanticVersion]::ParseVersionString($_) }
  $sortedVersions = [AzureEngSemanticVersion]::SortVersions($semVersions)
  $latestReleasedVersion = $sortedVersions[0].RawVersion
  $latestPatchOrGAVersion = $sortedVersions | Where-Object { !($_.IsPrerelease) } | ForEach-Object { $_.RawVersion } | Select-Object -First 1

  $mavenArtifactInfo = [MavenArtifactInfo]::new($ArtifactId, $latestPatchOrGAVersion, $latestReleasedVersion, $GroupId)

  return $mavenArtifactInfo
}

function Get-PublishedMavenPom([string]$GroupId, [string]$ArtifactId, [string]$Version) {
  $groupPath = $GroupId.Replace('.', '/')
  # The release pipeline also publishes to this feed, which the build agents can reach.
  $pomUri = "$PackageRepositoryUri/$groupPath/$ArtifactId/$Version/$ArtifactId-$Version.pom"
  $headers = @{}
  if ($env:SYSTEM_ACCESSTOKEN -and $PackageRepositoryUri -match "pkgs.dev.azure.com") {
    $headers["Authorization"] = "Bearer $env:SYSTEM_ACCESSTOKEN"
  }

  try {
    $response = Invoke-WebRequest -Uri $pomUri -UserAgent "azure-sdk-for-java" -Headers $headers -ErrorAction Stop
    $pom = [xml]$response.Content
  }
  catch {
    throw [System.InvalidOperationException]::new("Could not read the published POM for '${GroupId}:${ArtifactId}:${Version}' at '$pomUri'.", $_.Exception)
  }

  if ($pom.DocumentElement.LocalName -ne 'project') {
    throw "Invalid published POM for '${GroupId}:${ArtifactId}:${Version}' at '$pomUri': expected a Maven project."
  }

  return $pom
}

# Get the next dependency-update release version; patch is the default.
function GetPatchVersion([String]$ReleaseVersion, [switch]$IncrementMinorVersion) {
  $ParsedSemver = [AzureEngSemanticVersion]::new($ReleaseVersion)
  if (!$ParsedSemver) {
    LogError "Unexpected release version:$($ReleaseVersion).Exiting..."
    exit 1
  }

  if ($IncrementMinorVersion) {
    return "$($ParsedSemver.Major).$($ParsedSemver.Minor + 1).0"
  }

  return "$($ParsedSemver.Major).$($ParsedSemver.Minor).$($ParsedSemver.Patch + 1)"
}

# Get remote name
function GetRemoteName() {
  $mainRemoteHttpsUrl = "https://github.com/Azure/azure-sdk-for-java"
  $mainRemoteSshUrl = "git@github.com:Azure/azure-sdk-for-java"
  $remoteName = "origin"
  Write-Host "git remote show"
  $remoteNames = git remote show
  foreach ($rem in $remoteNames) {
    Write-Host "git remote get-url $rem"
    $remoteUrl = git remote get-url $rem
    $remoteString = [string]$remoteUrl
    if (($remoteString -Match $mainRemoteHttpsUrl) -or ($remoteString -Match $mainRemoteSshUrl)) {
      $remoteName = $rem
      break;
    }
  }
  return $remoteName
}

# Find the pipeline name for a given artifact by parsing the ci.yml file.
function GetPipelineName([string]$ArtifactId, [string]$ArtifactDirPath) {
  $ciYmlFilePath = Join-Path $ArtifactDirPath "ci.yml"
  if (Test-Path $ciYmlFilePath) {
    return  "java - " + $ArtifactId
  }
  else {
    $ciDirPath = Split-Path -Path $ArtifactDirPath -Parent
    $ciYmlFilePath = Join-Path $ciDirPath "ci.yml"
    if (Test-Path $ciYmlFilePath) {
      $serviceDirectoryName = [System.IO.Path]::GetFileName($ciDirPath)
      return  "java - " + $serviceDirectoryName
    }
  }
}

function TriggerPipeline($PatchInfos, $BranchName) {
  # $distinctPipelineNames = $PatchInfos | ForEach-Object { $_.PipelineName } | Get-Unique -AsString
  # $distinctPipelineNames | ForEach-Object {
  #   Write-Output "Triggering pipeline $_"
  #   $cmdOutput = az pipelines run -o json --name ""$_"" --organization "https://dev.azure.com/azure-sdk" --project "internal" --branch ""$BranchName""
  #   if($LASTEXITCODE) {
  #     LogError "Could not trigger the run for the pipeline $_"
  #     exit $LASTEXITCODE
  #   }
  # }
}

# Create a unique branch name.
function GetBranchName($ArtifactId) {
  $artifactNameToLower = $ArtifactId.ToLower()
  $guid = [guid]::NewGuid().Guid
  return "release/$($artifactNameToLower)_$guid"
}

class ArtifactPatchInfo {
  [string]$ArtifactId
  [string]$ServiceDirectoryName
  [string]$ArtifactDirPath
  [string]$LatestGAOrPatchVersion
  [string]$CurrentPomFileVersion
  [string]$FutureReleasePatchVersion
  [string]$ChangeLogPath
  [string]$ReadMePath
  [string]$PipelineName
}

function GetDependencyToVersion([xml]$Pom) {
  $dependencyNameToVersion = @{}
  foreach ($dependency in $Pom.project.dependencies.dependency) {
    $scope = $dependency.scope
    if ($scope -ne 'test') {
      $dependencyNameToVersion[$dependency.artifactId] = $dependency.version
    }
  }

  return $dependencyNameToVersion
}

# Resolve dependency versions for patch changelog generation.
# Parses version_client.txt following the same format as utils.load_version_map_from_file
# (eng/versioning/utils.py), extracting column 2 (CodeModule.dependency) per entry.
# Uses a layered resolution strategy:
#   1. PatchVersionOverrides (highest priority) — maps artifactId to the patch version
#      for sibling artifacts being patched in the same run.
#   2. version_client.txt column 2 — the released/GA version. Used as a fallback for
#      dependencies whose pom.xml version is a prerelease (beta/alpha), which happens
#      when update_versions.py writes column 3 for {x-version-update;...;current} markers.
#   3. pom.xml version (lowest priority) — used for external dependencies not in
#      version_client.txt and for GA versions that are already correct.
function GetResolvedDependencyVersions($PomFilePath, $VersionClientPath, $PatchVersionOverrides) {
  if (-not $VersionClientPath) {
    $repoRoot = Resolve-Path "${PSScriptRoot}../../.."
    $VersionClientPath = Join-Path $repoRoot "eng" "versioning" "version_client.txt"
  }
  if (-not $PatchVersionOverrides) {
    $PatchVersionOverrides = @{}
  }

  # Build lookup: groupId:artifactId → dependency version (column 2) from version_client.txt
  # Key must include groupId because the same artifactId can appear under different groups
  # (e.g., com.azure:azure-storage-blob vs com.azure.v2:azure-storage-blob).
  $versionClientLookup = @{}
  foreach ($line in Get-Content -Path $VersionClientPath) {
    $trimmed = $line.Trim()
    if ($trimmed.StartsWith('#') -or [string]::IsNullOrWhiteSpace($trimmed)) { continue }
    $parts = $trimmed.Split(';')
    if ($parts.Length -ge 2) {
      $key = $parts[0].Trim()
      $dependencyVersion = $parts[1].Trim()
      $versionClientLookup[$key] = $dependencyVersion
    }
  }

  # Read non-test dependencies from pom.xml, resolve each version using the layered strategy.
  $resolvedVersions = @{}
  $pomFileContent = [xml](Get-Content -Path $PomFilePath)
  foreach ($dependency in $pomFileContent.project.dependencies.dependency) {
    $scope = $dependency.scope
    if ($scope -ne 'test') {
      $artifactId = $dependency.artifactId
      $groupId = $dependency.groupId
      $pomVersion = $dependency.version
      $key = "${groupId}:${artifactId}"
      $patchOverrideKey = $key

      if ($PatchVersionOverrides.ContainsKey($patchOverrideKey)) {
        # Sibling artifact being patched in the same run — use its fully qualified
        # patch version override (groupId:artifactId) to avoid collisions.
        $resolvedVersions[$artifactId] = $PatchVersionOverrides[$patchOverrideKey]
      } elseif ($PatchVersionOverrides.ContainsKey($artifactId)) {
        # Backward compatibility: fall back to artifactId-only override if present.
        $resolvedVersions[$artifactId] = $PatchVersionOverrides[$artifactId]
      } elseif ($pomVersion -match '-beta\.|_beta\.|BETA|-alpha\.|_alpha\.|ALPHA|-preview\.|_preview\.|PREVIEW|-SNAPSHOT') {
        # Pom has a prerelease version (from {;current} marker) — fall back to
        # version_client.txt column 2 (GA/released version) to avoid showing
        # beta versions in the changelog.
        if ($versionClientLookup.ContainsKey($key)) {
          $resolvedVersions[$artifactId] = $versionClientLookup[$key]
        } else {
          $resolvedVersions[$artifactId] = $pomVersion
        }
      } else {
        # GA version from pom (e.g., {;dependency} marker or external dep) — use as-is.
        $resolvedVersions[$artifactId] = $pomVersion
      }
    }
  }

  return $resolvedVersions
}

# Create the changelog content from a message.
function GetChangeLogContentFromMessage($ContentMessage) {
  $content = @()
  $content += ""
  $content += "### Other Changes"
  $content += ""
  $content += "#### Dependency Updates"
  $content += ""

  $content += $ContentMessage
  $content += ""

  return $content
}

# Get change log entry for a patch.
function GetChangeLogEntryForPatch($NewDependencyNameToVersion, $OldDependencyNameToVersion) {
  $content = GetDependencyUpgradeChangeLogMessage -NewDependencyNameToVersion $NewDependencyNameToVersion -OldDependencyNameToVersion $OldDependencyNameToVersion

  # Check if there are any actual dependency upgrades (filter out empty strings)
  $actualUpgrades = $content | Where-Object { -not [string]::IsNullOrWhiteSpace($_) }
  if ($actualUpgrades.Count -eq 0) {
    # No specific dependency changes detected, add a generic message
    $content = @("- Upgraded core dependencies.", "")
  }

  $content = GetChangeLogContentFromMessage($content)
  return $content
}

# Get a dependency upgrade changelog message.
function GetDependencyUpgradeChangeLogMessage($NewDependencyNameToVersion, $OldDependencyNameToVersion) {
  $content = @()
  foreach ($key in $OldDependencyNameToVersion.Keys) {
    if (!$NewDependencyNameToVersion.ContainsKey($key)) {
      continue
    }

    $oldVersion = $($OldDependencyNameToVersion[$key]).Trim()
    $newVersion = $($NewDependencyNameToVersion[$key]).Trim()
    if ($oldVersion -ne $newVersion) {
      $content += "- Upgraded ``$key`` from ``$oldVersion`` to version ``$newVersion``."
    }
  }

  $content += ""
  return $content
}

# Update the change log entry for a given changelog.
function UpdateChangeLogEntry($ChangeLogPath, $PatchVersion, $ArtifactId, $Content) {
  $releaseStatus = "$(Get-Date -Format $CHANGELOG_DATE_FORMAT)"
  $releaseStatus = "($releaseStatus)"
  $changeLogEntries = Get-ChangeLogEntries -ChangeLogLocation $ChangeLogPath
  $newChangeLogEntry = New-ChangeLogEntry -Version $PatchVersion -Status $releaseStatus -Content $Content
  if ($newChangeLogEntry) {
    $changeLogEntries.Insert(0, $PatchVersion, $newChangeLogEntry)
  }
  else {
    LogError "Failed to create new changelog entry for $ArtifactId"
    exit 1
  }

  $cmdOutput = Set-ChangeLogContent -ChangeLogLocation $ChangeLogPath -ChangeLogEntries $changeLogEntries
  if ($LASTEXITCODE -ne 0) {
    LogError "Could not update the changelog at $ChangeLogPath). Exiting..."
    exit $LASTEXITCODE
  }
}

function GitCommit($Message) {
  Write-Host "git -c user.name=`"azure-sdk`" -c user.email=`"azuresdk@microsoft.com`" commit -am $Message"
  $cmdOutput = git -c user.name="azure-sdk" -c user.email="azuresdk@microsoft.com" commit -am $Message
  if ($LASTEXITCODE -ne 0) {
    LogError "Could not commit the changes locally.Exiting..."
    exit $LASTEXITCODE
  }
}

# Generate patches for given artifact patch infos.
function GeneratePatches($ArtifactPatchInfos, [string]$BranchName, [string]$RemoteName, [string]$GroupId = "com.azure", [bool]$UseCurrentBranch = $false, $PatchVersionOverrides = @{}, [switch]$IncrementMinorVersion) {
  foreach ($patchInfo in $ArtifactPatchInfos) {
    GeneratePatch -PatchInfo $patchInfo -BranchName $BranchName -RemoteName $RemoteName -GroupId $GroupId -UseCurrentBranch $UseCurrentBranch -PatchVersionOverrides $PatchVersionOverrides -IncrementMinorVersion:$IncrementMinorVersion
  }

  #TriggerPipeline  -PatchInfos $ArtifactPatchInfos -BranchName $BranchName
}


function GetCurrentBranchName() {
  Write-Host "git rev-parse --abbrev-ref HEAD"
  return git rev-parse --abbrev-ref HEAD
}

<# This method generates the patch for a given artifact by doing the following
   1. Reset the sources to the last release version for the given artifact.
   2. Updating the dependencies of the artifact to what they should be in the current set.
   3. Updating the changelog and readme's to update the dependency information.
   4. Committing these changes.
#>
function GeneratePatch($PatchInfo, [string]$BranchName, [string]$RemoteName, [string]$GroupId = "com.azure", [bool]$UseCurrentBranch = $false, $PatchVersionOverrides = @{}, [switch]$IncrementMinorVersion) {
  $artifactId = $PatchInfo.ArtifactId
  $releaseVersion = $PatchInfo.LatestGAOrPatchVersion
  $serviceDirectoryName = $PatchInfo.ServiceDirectoryName
  $currentPomFileVersion = $PatchInfo.CurrentPomFileVersion
  $artifactDirPath = $PatchInfo.ArtifactDirPath
  $changelogPath = $PatchInfo.ChangeLogPath
  $patchVersion = $PatchInfo.FutureReleasePatchVersion

  if (!$artifactId) {
    LogError "artifactId can't be null".
    exit 1
  }

  if (!$BranchName) {
    Write-Output "BranchName can't be null".
    exit 1
  }

  if (!$RemoteName) {
    Write-Output "RemoteName can't be null".
    exit 1
  }

  $currentBranchName = GetCurrentBranchName

  if ($currentBranchName -ne $BranchName) {
    $base = if ($UseCurrentBranch) { "HEAD" } else { "$RemoteName/main" }
    Write-Host "git checkout -b $BranchName $base"
    $cmdOutput = git checkout -b $BranchName $base
    if ($LASTEXITCODE -ne 0) {
      LogError "Could not checkout branch $BranchName, please check if it already exists and delete as necessary. Exiting..."
      exit $LASTEXITCODE
    }
  }

  if (!$releaseVersion) {
    Write-Output "Computing the latest release version for each of the relevant artifacts from Maven Central."
    $mavenArtifactInfo = [MavenArtifactInfo](GetVersionInfoForAnArtifactId -GroupId $GroupId -ArtifactId $artifactId)

    if ($null -eq $mavenArtifactInfo) {
      LogError "Could not find $artifactId on Maven Central."
      exit 1
    }

    $mavenLatestGAOrPatchVersion = $mavenArtifactInfo.LatestGAOrPatchVersion
    if ([String]::IsNullOrWhiteSpace($mavenLatestGAOrPatchVersion)) {
      LogError "Could not compute the latest GA\release version for $artifactId from Maven Central. Exiting."
      exit 1
    }

    $releaseVersion = $mavenArtifactInfo.LatestGAOrPatchVersion
    Write-Output "Found the latest stable version $releaseVersion. Using this to prepare the dependency-update release."
  }

  if (!$patchVersion) {
    $patchVersion = GetPatchVersion -ReleaseVersion $releaseVersion -IncrementMinorVersion:$IncrementMinorVersion
    Write-Output "Release version is: $patchVersion"
  }

  if (!$currentPomFileVersion -or !$artifactDirPath -or !$changelogPath) {
    $pkgProperties = [PackageProps](Get-PkgProperties -PackageName $artifactId -ServiceDirectory $serviceDirectoryName -GroupId $GroupId)
    # Only fill in fields that weren't supplied by the caller. In particular, do NOT overwrite
    # an explicitly-passed $currentPomFileVersion: when called from
    # Generate-Patches-For-Automatic-Releases.ps1, that value was captured from pom.xml BEFORE
    # any sibling iteration's UpdateDependencyOfClientSDK / update_versions.py rewrote this
    # package's pom on disk. Re-reading pom.xml here would clobber that with the (already
    # mutated) GA version and cause the source-reset gate below to be skipped.
    if (!$artifactDirPath) {
      $artifactDirPath = $pkgProperties.DirectoryPath
    }
    if (!$currentPomFileVersion) {
      $currentPomFileVersion = $pkgProperties.Version
    }
    if (!$changelogPath) {
      $changelogPath = $pkgProperties.ChangeLogPath
    }
  }

  if (!$artifactDirPath) {
    LogError "ArtifactDirPath could not be found. Exiting."
    exit 1
  }

  # Release builds can rewrite dependency versions after checkout, so the tag's source POM is not the baseline.
  $releasePom = Get-PublishedMavenPom -GroupId $GroupId -ArtifactId $artifactId -Version $releaseVersion
  $oldDependencyNameToVersion = GetDependencyToVersion -Pom $releasePom

  if ($currentPomFileVersion -ne $releaseVersion) {
    $releaseTag = "$($GroupId)+$($artifactId)_$($releaseVersion)"
    Write-Host "git fetch $RemoteName $releaseTag"
    $cmdOutput = git fetch $RemoteName $releaseTag

    if ($LASTEXITCODE -ne 0) {
      # Fall back to old tag format: <artifactId>_<version>
      $oldReleaseTag = "$($artifactId)_$($releaseVersion)"
      Write-Output "Failed to fetch new tag format. Trying old tag format: $oldReleaseTag"
      Write-Host "git fetch $RemoteName $oldReleaseTag"
      $cmdOutput = git fetch $RemoteName $oldReleaseTag

      if ($LASTEXITCODE -ne 0) {
        LogError "Could not fetch either release tag $releaseTag or $oldReleaseTag"
        exit $LASTEXITCODE
      }

      $releaseTag = $oldReleaseTag
    }

    Write-Output "Hard resetting the sources for $artifactId to version $releaseVersion using release tag: $releaseTag."
    Write-Host "git restore --source $releaseTag -W -S -- $artifactDirPath"
    $cmdOutput = git restore --source $releaseTag -W -S -- $artifactDirPath
    if ($LASTEXITCODE -ne 0) {
      LogError "Could not reset sources for $artifactId to the release version $releaseVersion"
      exit $LASTEXITCODE
    }

    ## Commit these changes.
    GitCommit -Message "Reset sources for $artifactId to the release version $releaseVersion."
  }

  $pomFilePath = Join-Path $artifactDirPath "pom.xml"
  $cmdOutput = SetCurrentVersion -GroupId $GroupId -ArtifactId $artifactId -Version $patchVersion
  if ($LASTEXITCODE -ne 0) {
    LogError "Could not set the dependencies for $artifactId"
    exit $LASTEXITCODE
  }

  $cmdOutput = UpdateDependencyOfClientSDK
  if ($LASTEXITCODE -ne 0) {
    LogError "Could not update all references for for $artifactId"
    exit $LASTEXITCODE
  }

  $newDependenciesToVersion = GetResolvedDependencyVersions -PomFilePath $pomFilePath -PatchVersionOverrides $PatchVersionOverrides
  $releaseStatus = "$(Get-Date -Format $CHANGELOG_DATE_FORMAT)"
  $releaseStatus = "($releaseStatus)"
  $changeLogEntries = Get-ChangeLogEntries -ChangeLogLocation $changelogPath

  $content = GetChangeLogEntryForPatch -NewDependencyNameToVersion $newDependenciesToVersion -OldDependencyNameToVersion $oldDependencyNameToVersion
  UpdateChangeLogEntry -ChangeLogPath $changelogPath -PatchVersion $patchVersion -ArtifactId $artifactId -Content $content
  GitCommit -Message "Prepare $artifactId for $patchVersion dependency-update release."
  Write-Output "Pushing changes to the upstream branch: $RemoteName/$BranchName"

  if (!$PatchInfo.PipelineName) {
    $PatchInfo.PipelineName = GetPipelineName -ArtifactId $artifactId -ArtifactDirPath $artifactDirPath
  }

  if (!$PatchInfo.PipelineName) {
    Write-Output "Could not calculate the pipeline name, will not trigger a run."
  }

  Write-Output "Sources prepared for the dependency-update release for $artifactId."
}
