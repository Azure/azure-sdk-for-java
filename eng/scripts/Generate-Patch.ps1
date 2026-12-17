# Copyright (c) Microsoft Corporation. All rights reserved.
# Licensed under the MIT License.

# This script automates the patch release process for a given library.
# Note that this assumes that the only changes needed in the patch are upgrades to the dependencies.
# It makes all the necessary changes and pushes them in an upstream branch which can then be used to trigger the release
# Please follow the necessary steps for the release - validating all the changes, trigger the release pipeline, approve the release etc.
# It takes in the following arguments
# The script takes the following arguments
# 1. ArtifactName           - Name of the library that needs to be patched. This is a required parameter.
# 2. ServiceDirectoryName   - The directory name under 'sdk' folder where the source code of the library is present. This is a required parameter.
# 3. ReleaseVersion         - The latest release version of the library which is to be patched. This is a required parameter.
# 4. PatchVersion           - The version of the patch. This is not a required parameter.
#                             In case the argument in not provided the patch version is inferred from the release version by bumping the patch version in the release version as per semver guidance.
# 5. BranchName             - The name of the remote branch where the patch changes will be pushed. This is not a required parameter.
#                             In case the argument is not provided the branch name is release/{ArtifactName}_{ReleaseVersion}.
#                             The script pushes the branch to remote URL https://github.com/Azure/azure-sdk-for-java.git
# 6. PushToRemote           - Whether the commited changes should be pushed to the remote branch or not. This is not a required parameter. The default value is false.
#
# 7. CreateNewBranch        - Whether to create a new branch or use an existing branch. You would want to use an existing branch if you are using the same release tag for multiple libraries.
#
# 8. UseCurrentBranch       - When set, creates patch branches from the current branch instead of remote main.
#                             Useful for local testing and dry-runs without requiring changes to be merged first. This is not a required parameter.
#
# Example:  .\eng\scripts\Generate-Patch.ps1 -ArtifactName azure-mixedreality-remoterendering -ServiceDirectory remoterendering -ReleaseVersion 1.0.0 -PatchVersion 1.0.1
# This creates a remote branch "release/azure-mixedreality-remoterendering" with all the necessary changes.

param(
  [Parameter(Mandatory=$true)][string]$ArtifactName,
  [Parameter(Mandatory=$true)][string]$ServiceDirectoryName,
  [Parameter(Mandatory=$true)][string]$ReleaseVersion,
  [Parameter(Mandatory=$false)][string]$PatchVersion,
  [Parameter(Mandatory=$false)][string]$BranchName,
  [Parameter(Mandatory=$false)][boolean]$PushToRemote,
  [Parameter(Mandatory=$false)][boolean]$CreateNewBranch = $true,
  # When set, creates patch branches from the current branch instead of remote main.
  [Parameter(Mandatory=$false)][switch]$UseCurrentBranch
)

function TestPathThrow($Path, $PathName) {
  if(!(Test-Path $Path)) {
   LogError "$($PathName): $($Path) not found. Exiting ..."
   exit 1
  }
}

Write-Information "PS Script Root is: $PSScriptRoot"
Write-Information "ArtifactName is: $ArtifactName"
Write-Information "ReleaseVersion is: $ReleaseVersion"
Write-Information "ServiceDirectoryName is: $ServiceDirectoryName"

$MainRemoteHttpsUrl = 'https://github.com/Azure/azure-sdk-for-java.git'
$MainRemoteSshUrl = 'git@github.com:Azure/azure-sdk-for-java.git'
$RepoRoot = Resolve-Path "${PSScriptRoot}..\..\.."
$EngDir = Join-Path $RepoRoot "eng"
$EngCommonScriptsDir = Join-Path $EngDir "common" "scripts"
$SdkDirPath = Join-Path $RepoRoot "sdk"
$ServiceDirPath = Join-Path $SdkDirPath $ServiceDirectoryName
$ArtifactDirPath = Join-Path $ServiceDirPath $ArtifactName
$GroupId = "com.azure"


TestPathThrow -Path $RepoRoot -PathName 'RepoRoot'

. (Join-Path $EngCommonScriptsDir common.ps1)
. (Join-Path $PSScriptRoot bomhelpers.ps1)

function GetPatchVersion($ReleaseVersion) {
  $parsedSemver = [AzureEngSemanticVersion]::ParseVersionString($ReleaseVersion)

  if($parsedSemver) {
    $MajorVersion = $parsedSemver.Major
    $MinorVersion = $parsedSemver.Minor
    $PatchVersion = $parsedSemver.Patch + 1
    $PatchReleaseVersion = "$MajorVersion.$MinorVersion.$PatchVersion"
    return $PatchReleaseVersion
  }

  return $null
}

function GetRemoteName($MainRemoteHttpsUrl, $MainRemoteSshUrl) {
  foreach($Remote in git remote show) {
    $RemoteUrl = git remote get-url $Remote
    if(($RemoteUrl -eq $MainRemoteHttpsUrl) -or ($RemoteUrl -eq $MainRemoteSshUrl)) {
      return $Remote
    }
  }
  return $null
}

function RestoreServiceTestResources($RepoRoot, $ServiceDirectoryName, $ReleaseTag) {
  $serviceRoot = "sdk/$ServiceDirectoryName"
  $sharedResourcesPath = "$serviceRoot/test-resources/"
  $rootTemplatePaths = @(
    "$serviceRoot/test-resources.json"
    "$serviceRoot/test-resources.bicep"
  )
  $restorePathspecs = @($rootTemplatePaths) + $sharedResourcesPath
  $indexPaths = git -C $RepoRoot --literal-pathspecs ls-files -z --cached -- $restorePathspecs
  if ($LASTEXITCODE -ne 0) {
    throw "Could not list tracked test-resource templates for $ServiceDirectoryName."
  }
  $releasePaths = git -C $RepoRoot --literal-pathspecs ls-tree -rz --name-only $ReleaseTag -- $restorePathspecs
  if ($LASTEXITCODE -ne 0) {
    throw "Could not list test-resource templates at $ReleaseTag."
  }

  # Include index-only paths so restore removes templates that did not exist in the release.
  # The selected artifact directory was restored separately; only restore service-root and shared fixtures here.
  $sharedTemplatePattern = "^$([regex]::Escape($sharedResourcesPath))(?:.*/)?test-resources\.(json|bicep)\z"
  $restorePaths = (@($indexPaths) + @($releasePaths)) -split "`0" |
    Where-Object { $_ -and (($_ -in $rootTemplatePaths) -or ($_ -cmatch $sharedTemplatePattern)) } |
    Select-Object -Unique
  if ($restorePaths) {
    git -C $RepoRoot --literal-pathspecs restore --source $ReleaseTag -W -S -- $restorePaths
    if ($LASTEXITCODE -ne 0) {
      throw "Could not restore test-resource templates for $ServiceDirectoryName to $ReleaseTag."
    }
  }
}

function ResetSourcesToReleaseTag($ArtifactName, $ServiceDirectoryName, $ReleaseVersion, $RepoRoot, $RemoteName, $GroupId = "com.azure") {
  $ReleaseTag = "${GroupId}+${ArtifactName}_${ReleaseVersion}"
  Write-Information "Resetting the $ArtifactName sources to the release $ReleaseTag."

  $SdkDirPath = Join-Path $RepoRoot "sdk"
  $ServiceDirPath = Join-Path $SdkDirPath $ServiceDirectoryName

  $ArtifactDirPath = Join-Path $ServiceDirPath $ArtifactName
  TestPathThrow -Path $ArtifactDirPath -PathName 'ArtifactDirPath'

  $pkgProperties = Get-PkgProperties -PackageName $ArtifactName -ServiceDirectory $ServiceDirectoryName -GroupId $GroupId
  $currentPackageVersion = $pkgProperties.Version
  if($currentPackageVersion -eq $ReleaseVersion) {
     Write-Information "We do not have to reset the sources."
     return;
  }

  $LintingConfigs = Join-Path $RepoRoot "eng" "lintingconfigs"
  $CheckStyleSuppressionFilePath = Join-Path $LintingConfigs "checkstyle" "track2" "checkstyle-suppressions.xml"
  $CheckStyleFilePath = Join-Path $LintingConfigs "checkstyle" "track2" "checkstyle.xml"
  $SpotBugsFilePath = Join-Path $LintingConfigs "spotbugs" "track2" "spotbugs-exclude.xml"

  Write-Information "Fetching all the tags from $RemoteName"
  $CmdOutput = git fetch $RemoteName $ReleaseTag
  if($LASTEXITCODE -ne 0) {
    # Fall back to old tag format: <artifactName>_<version>
    $OldReleaseTag = "${ArtifactName}_${ReleaseVersion}"
    Write-Information "Failed to fetch new tag format. Trying old tag format: $OldReleaseTag"
    $CmdOutput = git fetch $RemoteName $OldReleaseTag
    
    if($LASTEXITCODE -ne 0) {
      LogError "Could not restore the tags for release tag $ReleaseTag or $OldReleaseTag"
      exit 1
    }
    
    $ReleaseTag = $OldReleaseTag
  }

  $cmdOutput = git restore --source $ReleaseTag -W -S -- $ArtifactDirPath
  if($LASTEXITCODE -ne 0) {
    LogError "Could not restore the changes for release tag $ReleaseTag"
    exit 1
  }

  RestoreServiceTestResources $RepoRoot $ServiceDirectoryName $ReleaseTag

<# // Disabling the resetting of the sources for the common files as this may accidently remove other things.
    We may need this in future when we do patch releases from a single pipeline.
  if(Test-Path $CheckStyleSuppressionFilePath) {
    $cmdOutput = git restore --source $ReleaseTag -W -S $CheckStyleSuppressionFilePath
  }

  if(Test-Path $CheckStyleFilePath) {
    $cmdOutput = git restore --source $ReleaseTag -W -S $CheckStyleFilePath
  }

  if(Test-Path $SpotBugsFilePath) {
    $cmdOutput = git restore --source $ReleaseTag -W -S $SpotBugsFilePath
  }
#>

   ## Commit these changes.
  $cmdOutput = git commit -a -m "Reset changes to the patch version."
  if($LASTEXITCODE -ne 0) {
    LogError "Could not commit the changes locally.Exiting..."
    exit 1
  }
}

function parsePomFileDependencies($PomFilePath, $DependencyToVersion) {
  $pomFileContent = New-Object System.Xml.XmlDocument
  $pomFileContent.PreserveWhitespace = $true
  $pomFileContent.Load($PomFilePath)
  foreach($dependency in $pomFileContent.project.dependencies.dependency) {
    $scope = $dependency.scope
    if($scope -ne 'test') {
      $DependencyToVersion.add($dependency.artifactId, $dependency.version)
    }
  }
}

function CreatePatchRelease($ArtifactName, $ServiceDirectoryName, $PatchVersion, $RepoRoot, $GroupId = "com.azure") {
  $EngDir = Join-Path $RepoRoot "eng"
  $EngVersioningDir = Join-Path $EngDir "versioning"
  $SetVersionFilePath = Join-Path $EngVersioningDir "set_versions.py"
  $UpdateVersionFilePath = Join-Path $EngVersioningDir "update_versions.py"
  $VersionClientPath = Join-Path $EngVersioningDir "version_client.txt"
  $pkgProperties = Get-PkgProperties -PackageName $ArtifactName -ServiceDirectory $ServiceDirectoryName -GroupId $GroupId
  $ChangelogPath = $pkgProperties.ChangeLogPath
  $PomFilePath = Join-Path $pkgProperties.DirectoryPath "pom.xml"

  TestPathThrow -Path $SetVersionFilePath -PathName 'SetVersionFilePath'
  TestPathThrow -Path $UpdateVersionFilePath -PathName 'UpdateVersionFilePath'
  TestPathThrow -Path $ChangelogPath -PathName 'ChangelogPath'
  TestPathThrow -Path $PomFilePath -PathName 'PomFilePath'

  $oldDependenciesToVersion = New-Object "System.Collections.Generic.Dictionary``2[System.String,System.String]"
  parsePomFileDependencies -PomFilePath $PomFilePath -DependencyToVersion $oldDependenciesToVersion

  ## Create the patch release
  $cmdOutput = python $SetVersionFilePath --new-version $PatchVersion --artifact-id $ArtifactName --group-id $GroupId
  if($LASTEXITCODE -ne 0) {
    LogError "Could not set the patch version."
    exit 1
  }

  $cmdOutput = python $UpdateVersionFilePath --skip-readme
    if($LASTEXITCODE -ne 0) {
    LogError "Could not update the versions in the pom files.. Exiting..."
    exit 1
  }

  # Resolve new dependency versions for the changelog.
  # Reuses GetResolvedDependencyVersions from bomhelpers.ps1 which substitutes
  # prerelease versions with version_client.txt column 2 (GA/released version)
  # to avoid showing beta versions in the changelog.
  $newDependenciesToVersion = GetResolvedDependencyVersions -PomFilePath $PomFilePath -VersionClientPath $VersionClientPath


  $releaseStatus = "$(Get-Date -Format $CHANGELOG_DATE_FORMAT)"
  $releaseStatus = "($releaseStatus)"
  $changeLogEntries = Get-ChangeLogEntries -ChangeLogLocation $ChangelogPath
  LogDebug "Adding new ChangeLog entry for Version [$Version]"
  $Content = @()
  $Content += ""
  $Content += "### Other Changes"
  $Content += ""
  $Content += "#### Dependency Updates"
  $Content += ""

  $hasUpgrades = $false
  foreach($key in $oldDependenciesToVersion.Keys) {
    $oldVersion = $($oldDependenciesToVersion[$key]).Trim()
    $newVersion = $($newDependenciesToVersion[$key]).Trim()
    if($oldVersion -ne $newVersion) {
      $Content += "- Upgraded ``$key`` from ``$oldVersion`` to version ``$newVersion``."
      $hasUpgrades = $true
    }
  }

  # If no specific dependency changes detected, add a generic message
  if (-not $hasUpgrades) {
    $Content += "- Upgraded core dependencies."
  }

  $Content += ""
  $newChangeLogEntry = New-ChangeLogEntry -Version $PatchVersion -Status $releaseStatus -Content $Content
  if ($newChangeLogEntry) {
    $changeLogEntries.Insert(0, $PatchVersion, $newChangeLogEntry)
  }
  else {
    LogError "Failed to create new changelog entry"
    exit 1
    }


  $cmdOutput = Set-ChangeLogContent -ChangeLogLocation $ChangelogPath -ChangeLogEntries $ChangeLogEntries
  if($LASTEXITCODE -ne 0) {
    LogError "Could not update the changelog.. Exiting..."
    exit 1
  }
}

if(!$PatchVersion) {
  $PatchVersion = GetPatchVersion -ReleaseVersion $ReleaseVersion
  if(!$PatchVersion) {
    LogError "Could not fetch the patch version. Exiting ..."
    exit 1
  }
}
Write-Information "PatchVersion is: $PatchVersion"

$RemoteName = GetRemoteName -MainRemoteHttpsUrl $MainRemoteHttpsUrl -MainRemoteSshUrl $MainRemoteSshUrl
if(!$RemoteName) {
    LogError "Could not fetch the remote name for the URL $MainRemoteHttpsUrl or $MainRemoteSshUrl. Exiting ..."
    exit 1
}
Write-Information "RemoteName is: $RemoteName"

if(!$BranchName) {
  $ArtifactNameToLower = $ArtifactName.ToLower()
  $BranchName = "release/$ArtifactNameToLower/$PatchVersion"
}

try {
  ## Creating a new branch
  if($CreateNewBranch) {
    $base = if ($UseCurrentBranch) { "HEAD" } else { "$RemoteName/main" }
    $cmdOutput = git checkout -b $BranchName $base
  }
  else {
    $cmdOutput = git checkout $BranchName
  }
  if($LASTEXITCODE -ne 0) {
    LogError "Could not checkout branch $BranchName, please check if it already exists and delete as necessary. Exiting..."
    exit 1
  }

  ## Hard resetting it to the contents of the release tag.
  ## Fetching all the tags from the remote branch
  ResetSourcesToReleaseTag -ArtifactName $ArtifactName -ServiceDirectoryName $ServiceDirectoryName -ReleaseVersion $ReleaseVersion -RepoRoot $RepoRoot -RemoteName $RemoteName -GroupId $GroupId
  CreatePatchRelease -ArtifactName $ArtifactName -ServiceDirectoryName $ServiceDirectoryName -PatchVersion $PatchVersion -RepoRoot $RepoRoot
  $cmdOutput = git add $RepoRoot
  if($LASTEXITCODE -ne 0) {
    LogError "Could not add the changes. Exiting..."
    exit 1
  }

  $cmdOutput = git commit -a -m "Updating the SDK dependencies for $ArtifactName"
  if($LASTEXITCODE -ne 0) {
    LogError "Could not commit changes to $BranchName locally. Exiting..."
    exit 1
  }

  if($PushToRemote) {
    $cmdOutput = git push $RemoteName $BranchName
    if($LASTEXITCODE -ne 0) {
      LogError "Could not push the changes to $RemoteName\$BranchName. Exiting..."
      exit 1
    }
  }
}
catch {
  # TODO: Add rollback in case of failure.
  LogError "Failed to generate release commit."
  exit 1
}
