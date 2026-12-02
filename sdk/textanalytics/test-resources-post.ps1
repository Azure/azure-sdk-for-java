# Copyright (c) Microsoft Corporation. All rights reserved.
# Licensed under the MIT License.

param (
    [hashtable] $DeploymentOutputs,
    [string] $ResourceGroupName
)

$ErrorActionPreference = "Stop"

function Get-LanguageHeaders {
    if ($null -eq $script:LanguageAccessToken `
        -or $script:LanguageAccessToken.ExpiresOn -lt [DateTimeOffset]::UtcNow.AddMinutes(5)) {
        $script:LanguageAccessToken = Get-AzAccessToken -ResourceUrl "https://cognitiveservices.azure.com" -ErrorAction Stop
    }

    $token = $script:LanguageAccessToken.Token
    if ($token -is [System.Security.SecureString]) {
        $token = [System.Net.NetworkCredential]::new("", $token).Password
    }
    return @{
        Authorization = "Bearer $token"
        Accept = "application/json"
    }
}

function Invoke-WithRetry {
    param (
        [Parameter(Mandatory)] [scriptblock] $Action,
        [Parameter(Mandatory)] [string] $Description,
        [int] $TimeoutSeconds = 300,
        [int[]] $RetryStatusCodes = @(401, 403, 429, 500, 502, 503, 504)
    )

    $stopwatch = [System.Diagnostics.Stopwatch]::StartNew()
    $delaySeconds = 5
    while ($true) {
        try {
            return & $Action
        } catch {
            $statusCode = $_.Exception.Response.StatusCode
            if ($null -eq $statusCode) {
                $statusCode = $_.Exception.Status
            }
            if ($null -eq $statusCode) {
                $statusCode = $_.Exception.RequestInformation.HttpStatusCode
            }
            if ($null -eq $statusCode -or [int] $statusCode -notin $RetryStatusCodes) {
                throw
            }
            if ($stopwatch.Elapsed.TotalSeconds + $delaySeconds -ge $TimeoutSeconds) {
                throw "Timed out waiting to $Description. Last error: $($_.Exception.Message)"
            }

            Write-Host "Waiting to $Description (HTTP $([int] $statusCode)). Retrying in $delaySeconds seconds."
            Start-Sleep -Seconds $delaySeconds
            $delaySeconds = [Math]::Min($delaySeconds * 2, 30)
        }
    }
}

function Invoke-LanguageRequest {
    param (
        [Parameter(Mandatory)] [ValidateSet("POST", "PUT")] [string] $Method,
        [Parameter(Mandatory)] [string] $Uri,
        [Parameter(Mandatory)] [string] $Body,
        [Parameter(Mandatory)] [string] $Description
    )

    $response = Invoke-WithRetry -Description $Description -RetryStatusCodes @(401, 403, 429) -Action {
        Invoke-WebRequest -Method $Method -Uri $Uri -Headers (Get-LanguageHeaders) -ContentType "application/json" `
            -Body $Body -UseBasicParsing -ErrorAction Stop
    }
    $operationLocation = [string] ($response.Headers["Operation-Location"] | Select-Object -First 1)
    if ([string]::IsNullOrWhiteSpace($operationLocation)) {
        throw "The Language service did not return an Operation-Location header for $Description."
    }

    return [Uri]::new([Uri] $Uri, $operationLocation).AbsoluteUri
}

function Test-LanguageOperationCompleted {
    param (
        [Parameter(Mandatory)] [string] $OperationUri,
        [Parameter(Mandatory)] [string] $Description
    )

    $operation = Invoke-WithRetry -Description "poll $Description" -Action {
        Invoke-RestMethod -Method Get -Uri $OperationUri -Headers (Get-LanguageHeaders) -ErrorAction Stop
    }
    $status = [string] $operation.status
    if ([string]::IsNullOrWhiteSpace($status)) {
        $status = [string] $operation.jobStatus
    }

    if ($status -match "^(Succeeded|Completed)$") {
        Write-Host "$Description completed."
        return $true
    }

    if ($status -match "^(Failed|Canceled|Cancelled)$") {
        $operationDetails = $operation | ConvertTo-Json -Depth 20 -Compress
        throw "$Description failed: $operationDetails"
    }

    return $false
}

function Start-ProjectStage {
    param (
        [Parameter(Mandatory)] [hashtable] $State,
        [Parameter(Mandatory)] [ValidateSet("Import", "Train", "Deploy")] [string] $Stage
    )

    switch ($Stage) {
        "Import" {
            $description = "project import '$($State.ProjectName)'"
            $operationUri = Invoke-LanguageRequest -Method "POST" -Uri $State.ImportUri -Body $State.ImportBody `
                -Description $description
        }
        "Train" {
            $description = "model training for '$($State.ProjectName)'"
            $operationUri = Invoke-LanguageRequest -Method "POST" -Uri $State.TrainUri -Body $State.TrainBody `
                -Description $description
        }
        "Deploy" {
            $description = "deployment '$($State.DeploymentName)'"
            $operationUri = Invoke-LanguageRequest -Method "PUT" -Uri $State.DeploymentUri -Body $State.DeploymentBody `
                -Description $description
        }
    }

    Write-Host "Started $description."
    $State.Stage = $Stage
    $State.Description = $description
    $State.OperationUri = $operationUri
}

function Import-RequiredModule {
    param (
        [Parameter(Mandatory)] [string] $Name,
        [Parameter(Mandatory)] [version] $MinimumVersion
    )

    $loadedModule = Get-Module -Name $Name | Sort-Object Version -Descending | Select-Object -First 1
    if ($loadedModule -and $loadedModule.Version -ge $MinimumVersion) {
        return
    }

    $availableModule = Get-Module -Name $Name -ListAvailable |
        Where-Object { $_.Version -ge $MinimumVersion } |
        Sort-Object Version -Descending |
        Select-Object -First 1
    if (-not $availableModule) {
        Write-Host "Installing module '$Name' (minimum version $MinimumVersion)."
        Install-Module -Name $Name -MinimumVersion $MinimumVersion -Repository PSGallery -Scope CurrentUser `
            -Force -AllowClobber -ErrorAction Stop
    }

    Import-Module -Name $Name -MinimumVersion $MinimumVersion -ErrorAction Stop
}

function New-ProjectDocument {
    param (
        [Parameter(Mandatory)] [string] $ProjectName,
        [Parameter(Mandatory)] [int] $Index,
        [Parameter(Mandatory)] [string] $Text,
        [Parameter(Mandatory)] [string] $Dataset,
        [Parameter(Mandatory)] [string] $ContainerName,
        [Parameter(Mandatory)] $StorageContext
    )

    $fileName = "document-$Index.txt"
    $blobName = "$ProjectName-$fileName"
    $localPath = Join-Path (Join-Path $script:TemporaryDirectory $ProjectName) $fileName
    [System.IO.Directory]::CreateDirectory((Split-Path -Parent $localPath)) | Out-Null
    [System.IO.File]::WriteAllText($localPath, $Text, $script:Utf8NoBom)

    Invoke-WithRetry -Description "uploading '$blobName' to the training container" -Action {
        Set-AzStorageBlobContent -File $localPath -Container $ContainerName -Blob $blobName `
            -Context $StorageContext -Force -ErrorAction Stop | Out-Null
    }

    return @{
        location = $blobName
        language = "en"
        dataset = $Dataset
        text = $Text
    }
}

function New-ProjectAssets {
    param (
        [Parameter(Mandatory)] [object] $Project,
        [Parameter(Mandatory)] [string] $ProjectName,
        [Parameter(Mandatory)] [string] $ContainerName,
        [Parameter(Mandatory)] $StorageContext
    )

    $documents = @()
    $index = 0

    if ($Project.kind -eq "CustomEntityRecognition") {
        $documentGroups = @(
            @{ documents = @($Project.training); dataset = "Train" },
            @{ documents = @($Project.testDocuments); dataset = "Test" }
        )
        foreach ($group in $documentGroups) {
            foreach ($document in $group.documents) {
                $uploadedDocument = New-ProjectDocument -ProjectName $ProjectName -Index $index -Text $document.text `
                    -Dataset $group.dataset -ContainerName $ContainerName -StorageContext $StorageContext
                $index++

                $entityOffset = $document.text.IndexOf($document.entity, [System.StringComparison]::Ordinal)
                if ($entityOffset -lt 0) {
                    throw "Training entity '$($document.entity)' was not found in document '$($uploadedDocument.location)'."
                }

                $documents += @{
                    location = $uploadedDocument.location
                    language = $uploadedDocument.language
                    dataset = $group.dataset
                    entities = @(
                        @{
                            regionOffset = 0
                            regionLength = $document.text.Length
                            labels = @(
                                @{
                                    category = "Organization"
                                    offset = $entityOffset
                                    length = $document.entity.Length
                                }
                            )
                        }
                    )
                }
            }
        }

        return @{
            projectKind = $Project.kind
            entities = @(@{ category = "Organization" })
            documents = $documents
        }
    }

    $classes = @()
    foreach ($category in $Project.training.PSObject.Properties) {
        $classes += @{ category = $category.Name }
        foreach ($text in $category.Value) {
            $uploadedDocument = New-ProjectDocument -ProjectName $ProjectName -Index $index -Text $text `
                -Dataset "Train" -ContainerName $ContainerName -StorageContext $StorageContext
            $index++
            $documents += @{
                location = $uploadedDocument.location
                language = $uploadedDocument.language
                dataset = $uploadedDocument.dataset
                categories = @($category.Name)
            }
        }
    }

    foreach ($document in $Project.testDocuments) {
        $uploadedDocument = New-ProjectDocument -ProjectName $ProjectName -Index $index -Text $document.text `
            -Dataset "Test" -ContainerName $ContainerName -StorageContext $StorageContext
        $index++
        $documents += @{
            location = $uploadedDocument.location
            language = $uploadedDocument.language
            dataset = $uploadedDocument.dataset
            categories = @($document.categories)
        }
    }

    if ($Project.kind -eq "CustomSingleLabelClassification") {
        $documents = @($documents | ForEach-Object {
            @{
                location = $_.location
                language = $_.language
                dataset = $_.dataset
                class = @{ category = $_.categories[0] }
            }
        })
    } else {
        $documents = @($documents | ForEach-Object {
            $documentClasses = @($_.categories | ForEach-Object { @{ category = $_ } })
            @{
                location = $_.location
                language = $_.language
                dataset = $_.dataset
                classes = $documentClasses
            }
        })
    }

    return @{
        projectKind = $Project.kind
        classes = $classes
        documents = $documents
    }
}

$languageEndpoint = [string] $DeploymentOutputs["AZURE_TEXT_ANALYTICS_ENDPOINT"]
$storageAccountName = [string] $DeploymentOutputs["AZURE_TEXT_ANALYTICS_STORAGE_ACCOUNT_NAME"]
$containerName = [string] $DeploymentOutputs["AZURE_TEXT_ANALYTICS_STORAGE_CONTAINER_NAME"]
if ([string]::IsNullOrWhiteSpace($languageEndpoint) `
    -or [string]::IsNullOrWhiteSpace($storageAccountName) -or [string]::IsNullOrWhiteSpace($containerName)) {
    throw "The test resource deployment did not return all Text Analytics and storage outputs."
}

Import-RequiredModule -Name Az.Storage -MinimumVersion "7.0.0"
$storageContext = New-AzStorageContext -StorageAccountName $storageAccountName -UseConnectedAccount `
    -Endpoint (Get-AzContext).Environment.StorageEndpointSuffix
Invoke-WithRetry -Description "accessing the training container '$containerName'" -Action {
    Get-AzStorageContainer -Name $containerName -Context $storageContext -ErrorAction Stop | Out-Null
}

$script:Utf8NoBom = New-Object System.Text.UTF8Encoding($false)
$script:TemporaryDirectory = Join-Path ([System.IO.Path]::GetTempPath()) "textanalytics-training-$([Guid]::NewGuid())"
[System.IO.Directory]::CreateDirectory($script:TemporaryDirectory) | Out-Null

try {
    $trainingDataPath = Join-Path (Join-Path $PSScriptRoot "test-resources") "custom-text-training-data.json"
    $trainingData = Get-Content -Path $trainingDataPath -Raw -ErrorAction Stop | ConvertFrom-Json
    $apiVersion = "2023-04-01"
    $script:LanguageAccessToken = $null
    $languageEndpoint = $languageEndpoint.TrimEnd("/")

    $projects = @(
        @{
            data = $trainingData.customEntities
            projectOutput = "AZURE_TEXT_ANALYTICS_CUSTOM_ENTITIES_PROJECT_NAME"
            deploymentOutput = "AZURE_TEXT_ANALYTICS_CUSTOM_ENTITIES_DEPLOYMENT_NAME"
        },
        @{
            data = $trainingData.customSingleLabelClassification
            projectOutput = "AZURE_TEXT_ANALYTICS_CUSTOM_SINGLE_CLASSIFICATION_PROJECT_NAME"
            deploymentOutput = "AZURE_TEXT_ANALYTICS_CUSTOM_SINGLE_CLASSIFICATION_DEPLOYMENT_NAME"
        },
        @{
            data = $trainingData.customMultiLabelClassification
            projectOutput = "AZURE_TEXT_ANALYTICS_CUSTOM_MULTI_CLASSIFICATION_PROJECT_NAME"
            deploymentOutput = "AZURE_TEXT_ANALYTICS_CUSTOM_MULTI_CLASSIFICATION_DEPLOYMENT_NAME"
        }
    )

    $projectStates = @()
    foreach ($projectConfiguration in $projects) {
        $project = $projectConfiguration.data
        $projectName = [string] $DeploymentOutputs[$projectConfiguration.projectOutput]
        $deploymentName = [string] $DeploymentOutputs[$projectConfiguration.deploymentOutput]
        if ([string]::IsNullOrWhiteSpace($projectName) -or [string]::IsNullOrWhiteSpace($deploymentName)) {
            throw "The test resource deployment did not return the project and deployment names for $($project.kind)."
        }

        Write-Host "Preparing custom text project '$projectName'."
        $assets = New-ProjectAssets -Project $project -ProjectName $projectName -ContainerName $containerName `
            -StorageContext $storageContext
        $importBody = @{
            projectFileVersion = "2022-05-01"
            stringIndexType = "Utf16CodeUnit"
            metadata = @{
                projectName = $projectName
                projectKind = $project.kind
                description = "Azure SDK for Java live test project."
                language = "en"
                multilingual = $false
                storageInputContainerName = $containerName
                settings = @{}
            }
            assets = $assets
        } | ConvertTo-Json -Depth 30 -Compress

        $encodedProjectName = [Uri]::EscapeDataString($projectName)
        $encodedDeploymentName = [Uri]::EscapeDataString($deploymentName)
        $projectUri = "$languageEndpoint/language/authoring/analyze-text/projects/$encodedProjectName"
        $projectState = @{
            ProjectName = $projectName
            DeploymentName = $deploymentName
            ImportUri = "$projectUri/:import?api-version=$apiVersion"
            ImportBody = $importBody
            TrainUri = "$projectUri/:train?api-version=$apiVersion"
            TrainBody = @{
                modelLabel = "sdk-test-model"
                trainingConfigVersion = "latest"
                evaluationOptions = @{ kind = "manual" }
            } | ConvertTo-Json -Depth 10 -Compress
            DeploymentUri = "$projectUri/deployments/$encodedDeploymentName" + "?api-version=$apiVersion"
            DeploymentBody = @{ trainedModelLabel = "sdk-test-model" } | ConvertTo-Json -Compress
        }

        # Start each import as soon as its documents are uploaded so the projects progress concurrently.
        Start-ProjectStage -State $projectState -Stage "Import"
        $projectStates += $projectState
    }

    $pollIntervalSeconds = 5
    $timeoutSeconds = 3600
    $stopwatch = [System.Diagnostics.Stopwatch]::StartNew()
    while ($true) {
        $pendingStates = @($projectStates | Where-Object { $_.Stage -ne "Completed" })
        if ($pendingStates.Count -eq 0) {
            break
        }

        if ($stopwatch.Elapsed.TotalSeconds -ge $timeoutSeconds) {
            $pendingOperations = ($pendingStates | ForEach-Object { $_.Description }) -join ", "
            throw "Timed out after $timeoutSeconds seconds waiting for: $pendingOperations."
        }

        Start-Sleep -Seconds $pollIntervalSeconds
        foreach ($state in $pendingStates) {
            if (-not (Test-LanguageOperationCompleted -OperationUri $state.OperationUri -Description $state.Description)) {
                continue
            }

            switch ($state.Stage) {
                "Import" { Start-ProjectStage -State $state -Stage "Train" }
                "Train" { Start-ProjectStage -State $state -Stage "Deploy" }
                "Deploy" { $state.Stage = "Completed" }
            }
        }
    }

    Write-Host "All custom text projects were trained and deployed in $([int] $stopwatch.Elapsed.TotalSeconds) seconds."
} finally {
    if (Test-Path -LiteralPath $script:TemporaryDirectory) {
        Remove-Item -LiteralPath $script:TemporaryDirectory -Recurse -Force
    }
}
