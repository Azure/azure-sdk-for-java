param(
  [Parameter(Mandatory=$true)][string]$ArtifactDirectory,
  [Parameter(Mandatory=$true)][string]$RepositoryUrl,
  [Parameter(Mandatory=$true)][string]$RepositoryUsername,
  [Parameter(Mandatory=$true)][string]$RepositoryPassword,
  [Parameter(Mandatory=$true)][string]$GPGExecutablePath,
  [Parameter(Mandatory=$false)][switch]$StageOnly,
  [Parameter(Mandatory=$false)][switch]$ShouldPublish,
  [Parameter(Mandatory=$false)][AllowEmptyString()][string]$GroupIDFilter,
  [Parameter(Mandatory=$false)][AllowEmptyString()][string]$ArtifactIDFilter,
  [Parameter(Mandatory=$false)][string]$ArtifactsJson = $env:MAVEN_PUBLISH_ARTIFACTS,
  [Parameter(Mandatory=$false)][ValidateRange(1, 16)][int]$ThrottleLimit = 1
)

$ErrorActionPreference = "Stop"

if ($ArtifactsJson) {
  if ($GroupIDFilter -or $ArtifactIDFilter) {
    throw "ArtifactsJson cannot be combined with GroupIDFilter or ArtifactIDFilter."
  }
  $artifacts = @($ArtifactsJson | ConvertFrom-Json -ErrorAction Stop)
  $eligibleArtifacts = @($artifacts | Where-Object { $_.skipPublishDevFeed -ne 'true' })
  if ($eligibleArtifacts.Count -eq 0) {
    Write-Host "No artifacts are eligible for dev feed publishing."
    return
  }
  foreach ($artifact in $eligibleArtifacts) {
    if (-not $artifact.groupId -or -not $artifact.name) {
      throw "Each artifact must specify groupId and name."
    }
  }
}

. "${PSScriptRoot}/../common/scripts/common.ps1"
. $PSScriptRoot\MavenPackaging.ps1

# The Resolve-Path will normalize the path separators and throw if they don't exist.
# This is necessary because, the yml passes in ${{parameters.BuildToolsPath}}/ which
# on Windows means <drive>:\<BuildToolsPath>/<whatever>/<else>. Maven doesn't always
# behave well with different separators in the path.
$ArtifactDirectory = Resolve-Path $ArtifactDirectory
$GPGExecutablePath = Resolve-Path $GPGExecutablePath

function Get-RandomRepositoryDirectory() {
  Write-Information "Getting random repository directory."
  $randomSubDirectoryName = [System.IO.Path]::GetRandomFileName()
  $randomRepositoryDirectory = New-Item -Type Directory -Path $env:TEMP -Name $randomSubDirectoryName
  Write-Information "Random repository directory is: $randomRepositoryDirectory"
  return $randomRepositoryDirectory
}

Write-Information "PS Script Root is: $PSScriptRoot"
Write-Information "ArtifactDirectory is: $ArtifactDirectory"
Write-Information "Repository URL is: $RepositoryUrl"
Write-Information "Repository Username is: $RepositoryUsername"
Write-Information "Repository Password is: [redacted]"
Write-Information "GPG Executable Path is: $GPGExecutablePath"
Write-Information "Group ID Filter is: $GroupIDFilter"
Write-Information "Artifact ID Filter is: $ArtifactIDFilter"
Write-Information "Stage Only is: $StageOnly"
Write-Information "Should Publish is: $ShouldPublish"

Write-Information "Getting filtered package details."
$packageDetails = Get-FilteredMavenPackageDetails -ArtifactDirectory $ArtifactDirectory -GroupIDFilter $GroupIDFilter -ArtifactIDFilter $ArtifactIDFilter

if ($ArtifactsJson) {
  $packageDetails = @(
    foreach ($artifact in $eligibleArtifacts) {
      $matchingPackages = @($packageDetails | Where-Object { $_.GroupID -eq $artifact.groupId -and $_.ArtifactID -eq $artifact.name })
      if ($matchingPackages.Count -eq 0) {
        throw "No packages found for $($artifact.groupId):$($artifact.name)."
      }
      $matchingPackages
    }
  ) | Sort-Object FullyQualifiedName -Unique
}
$packageDetails = @($packageDetails)

Write-Host "Found $($packageDetails.Length) packages to publish:"
$packageDetails | ForEach-Object { Write-Host $_.FullyQualifiedName }

if ($packageDetails.Length -eq 0) {
  throw "Aborting, no packages to publish."
}

if ($StageOnly)
{
  foreach ($packageDetail in $packageDetails) {
    if ($packageDetail.IsSnapshot) {
      throw "Package $($packageDetail.FullyQualifiedName) is a Snapshot and StageOnly is set to 'true'. Staging of snapshot packages is not supported."
    }
  }
}

Write-Host "Starting GPG signing and publishing"

$gpgPlugin = "org.apache.maven.plugins:maven-gpg-plugin:3.2.8"
$settingsOption = "--global-settings=$PSScriptRoot\..\maven.publish.settings.xml"
$publishRequests = @(foreach ($packageDetail in $packageDetails) {
  Write-Host "GPG signing and publishing package: $($packageDetail.FullyQualifiedName)"

  $pomAssociatedArtifact = $packageDetail.AssociatedArtifacts | Where-Object { ($_.Classifier -eq $null) -and ($_.Type -eq "pom") }
  $pomOption = "-DpomFile=$($pomAssociatedArtifact.File.FullName)"
  Write-Information "POM Option is: $pomOption"

  if ($packageDetail.AssociatedArtifacts.Length -ne 1) {
    $fileAssociatedArtifact = $packageDetail.AssociatedArtifacts | Where-Object { ($_.Classifier -eq $null) -and (($_.Type -eq "jar") -or ($_.Type -eq "aar")) }
    # If no JAR/AAR found, use POM as the main file artifact for POM-only packages
    if (-not $fileAssociatedArtifact) {
      $fileAssociatedArtifact = $packageDetail.AssociatedArtifacts | Where-Object { ($_.Classifier -eq $null) -and ($_.Type -eq "pom") }
    }
  } else {
    $fileAssociatedArtifact = $packageDetail.AssociatedArtifacts[0]
  }

  $fileOption = "-Dfile=$($fileAssociatedArtifact.File.FullName)"
  Write-Information "File Option is: $fileOption"

  $javadocOption = ""
  $javadocAssociatedArtifact = $packageDetail.AssociatedArtifacts | Where-Object { ($_.Classifier -eq "javadoc") -and ($_.Type -eq "jar")}
  if (-not $javadocAssociatedArtifact) {
    Write-Information "No JavaDoc artifact, omitting JavaDoc Option"
  } else {
    $javadocOption = "-Djavadoc=$($javadocAssociatedArtifact.File.FullName)"
    Write-Information "JavaDoc Option is: $javadocOption"
  }

  $sourcesOption = ""
  $sourcesAssociatedArtifact = $packageDetail.AssociatedArtifacts | Where-Object { ($_.Classifier -eq "sources") -and ($_.Type -eq "jar") }
  if (-not $sourcesAssociatedArtifact) {
    Write-Information "No Sources artifact, omitting Sources Option"
  } else {
    $sourcesOption = "-Dsources=$($sourcesAssociatedArtifact.File.FullName)"
    Write-Information "Sources Option is: $sourcesOption"
  }

  $filesOption = ""
  $classifiersOption = ""
  $typesOption = ""
  [AssociatedArtifact[]]$additionalAssociatedArtifacts = @()
  foreach ($additionalAssociatedArtifact in $packageDetail.AssociatedArtifacts) {
    if (($additionalAssociatedArtifact -ne $pomAssociatedArtifact) -and
        ($additionalAssociatedArtifact -ne $fileAssociatedArtifact) -and
        ($additionalAssociatedArtifact -ne $javadocAssociatedArtifact) -and
        ($additionalAssociatedArtifact -ne $sourcesAssociatedArtifact)) {

      Write-Information "Additional associated artifact is: $($additionalAssociatedArtifact.File.FullName)"
      $additionalAssociatedArtifacts += $additionalAssociatedArtifact
    }
  }

  if ($additionalAssociatedArtifacts.Count -gt 0) {
    $commaDelimitedFileNames = ""
    $additionalAssociatedArtifacts | ForEach-Object { $commaDelimitedFileNames += ",$($_.File.FullName)" }
    $filesOption = "-Dfiles=$($commaDelimitedFileNames.Substring(1))"

    $commaDelimitedClassifiers = ""
    $additionalAssociatedArtifacts | ForEach-Object { $commaDelimitedClassifiers += ",$($_.Classifier)" }
    $classifiersOption = "-Dclassifiers=$($commaDelimitedClassifiers.Substring(1))"

    $commaDelimitedTypes = ""
    $additionalAssociatedArtifacts | ForEach-Object { $commaDelimitedTypes += ",$($_.Type)" }
    $typesOption = "-Dtypes=$($commaDelimitedTypes.Substring(1))"
  }

  $shouldPublishPackage = $ShouldPublish
  $packageReposityUrl = $RepositoryUrl

  if ($packageReposityUrl -match "https://pkgs.dev.azure.com/azure-sdk/\b(internal|public)\b/*") {
    # Azure DevOps feeds don't support staging
    $shouldPublishPackage = $ShouldPublish -and !$StageOnly
  }
  else {
    throw "Repository URL must be an Azure Artifacts feed, anything else must be published through ESRP."
  }

  #Local GPG deployment is required when we're not going to publish a package, or when we're publishing to maven central
  $requiresLocalGpg = !$shouldPublishPackage -or ($releaseType -eq 'MavenCentralStaging') -or ($releaseType -eq 'MavenCentral')

  Write-Information "Release Type: $releaseType"
  Write-Information "Should Publish Package: $shouldPublishPackage"
  Write-Information "Requires local GPG deployment: $requiresLocalGpg"

  Write-Information "Files Option is: $filesOption"
  Write-Information "Classifiers Option is: $classifiersOption"
  Write-Information "Types Option is: $typesOption"

  $gpgexeOption = "-Dgpgexe=$GPGExecutablePath"
  Write-Information "GPG Executable Option is: $gpgexeOption"

  # Just hard code the maven-gpg-plugin version rather than the previous logic where it determined it based on values
  # in /eng/versions/external_dependencies.txt. This will prevent an issue with new scripts that remove unused
  # dependencies (which this usage wouldn't be considered one) and from an errant update to the version breaking this
  # release. Effectively, the usage is unique enough here to be handled separately from our normal dependency management.
  $gpgSignAndDeployWithVer = "${gpgPlugin}:sign-and-deploy-file"

  if ($requiresLocalGpg) {
    $localRepositoryDirectory = Get-RandomRepositoryDirectory
    $localRepositoryDirectoryUri = $([Uri]$localRepositoryDirectory.FullName).AbsoluteUri
    Write-Information "Local Repository Directory URI is: $localRepositoryDirectoryUri"

    $urlOption = "-Durl=$localRepositoryDirectoryUri"
    Write-Information "URL Option is: $urlOption"

    Write-Information "Signing and deploying package to $localRepositoryDirectoryUri"
  } else {
    $urlOption = "-Durl=$packageReposityUrl"
  }

  $mavenArguments = @(
    $gpgSignAndDeployWithVer, "--batch-mode", $pomOption, $fileOption,
    $javadocOption, $sourcesOption, $filesOption, $classifiersOption, $typesOption,
    $urlOption, $gpgexeOption, "-DrepositoryId=target-repo", $settingsOption
  ) | Where-Object { $_ -ne "" }
  if ($shouldPublishPackage) {
    $mavenArguments += "-Drepo.password=$RepositoryPassword"
  }

  [PSCustomObject]@{
    PackageDetail = $packageDetail
    Arguments = $mavenArguments
    ShouldPublish = $shouldPublishPackage
  }
})

# Resolve the plugin and its dependencies once before workers share the Maven local repository.
if ($publishRequests.Count -gt 1 -and $ThrottleLimit -gt 1) {
  mvn "${gpgPlugin}:help" "--batch-mode" $settingsOption
  if ($LASTEXITCODE) { throw "Maven GPG plugin initialization failed with exit code $LASTEXITCODE." }
}

$publishBatch = {
  $ErrorActionPreference = "Stop"
  foreach ($request in $_.Group) {
    $mavenArguments = $request.Arguments
    Write-Host "Signing and deploying $($request.PackageDetail.FullyQualifiedName)"
    mvn @mavenArguments 2>&1 | ForEach-Object { Write-Host "$_" }
    [PSCustomObject]@{
      PackageDetail = $request.PackageDetail
      ShouldPublish = $request.ShouldPublish
      ExitCode = $LASTEXITCODE
    }
  }
}

function Confirm-PublishedPackage($result) {
  $packageDetail = $result.PackageDetail
  if ($result.ExitCode -eq 0) {
    Write-Host "Package $($packageDetail.FullyQualifiedName) signed and deployed."
    return
  }
  if (-not $result.ShouldPublish) {
    throw "Local signing of $($packageDetail.FullyQualifiedName) failed with exit code $($result.ExitCode)."
  }

  Write-Information "Release of $($packageDetail.FullyQualifiedName) exited with code $($result.ExitCode)"
  Write-Information "Checking Azure DevOps to see if release was successful"
  if (Test-ReleasedPackage -RepositoryUrl $RepositoryUrl -PackageDetail $packageDetail -BearerToken $RepositoryPassword) {
    Write-Information "Package $($packageDetail.FullyQualifiedName) deployed despite non-zero exit code."
    return
  }

  throw "Publishing $($packageDetail.FullyQualifiedName) failed with exit code $($result.ExitCode)."
}

$completedCount = 0
if ($ThrottleLimit -eq 1) {
  foreach ($request in $publishRequests) {
    [PSCustomObject]@{ Group = @($request) } | ForEach-Object -Process $publishBatch | ForEach-Object {
      Confirm-PublishedPackage $_
      $completedCount++
    }
  }
} else {
  # Different versions of a coordinate share remote Maven metadata and must deploy serially.
  $publishResults = @(
    $publishRequests | Group-Object { "$($_.PackageDetail.GroupID):$($_.PackageDetail.ArtifactID)" } |
      ForEach-Object -Parallel $publishBatch -ThrottleLimit $ThrottleLimit
  )
  foreach ($result in $publishResults) {
    Confirm-PublishedPackage $result
    $completedCount++
  }
}
if ($completedCount -ne $publishRequests.Count) {
  throw "One or more Maven publishing workers failed to return a result."
}

exit 0
