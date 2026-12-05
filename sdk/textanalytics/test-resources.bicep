@description('The base resource name.')
param baseName string = resourceGroup().name

@description('The location of the resource. By default, this is the same as the resource group.')
param location string = resourceGroup().location

@description('The object ID of the test principal, which can be a user, service principal, or managed identity.')
param testApplicationOid string = deployer().objectId

@description('The object ID of the identity running the post-deployment provisioning script.')
param provisionerApplicationOid string = deployer().objectId

@description('The tenant ID to which the application and resources belong.')
param tenantId string = subscription().tenantId

@description('The application client ID used to run tests.')
param testApplicationId string = ''

@description('The application client secret used to run tests.')
@secure()
param testApplicationSecret string = ''

param cognitiveServicesEndpointSuffix string = '.cognitiveservices.azure.com'

var textAnalyticsBaseName = 'textanalytics${baseName}'
var cognitiveServiceUserRoleId = subscriptionResourceId('Microsoft.Authorization/roleDefinitions', 'a97b65f3-24c7-4388-baec-2e87135dc908')
var languageOwnerRoleId = subscriptionResourceId('Microsoft.Authorization/roleDefinitions', 'f07febfe-79bc-46b1-8b37-790e26e6e498')
var storageBlobDataContributorRoleId = subscriptionResourceId('Microsoft.Authorization/roleDefinitions', 'ba92f5b4-2d11-453d-a403-e96b0029c9fe')
var storagePrincipals = union([testApplicationOid], [provisionerApplicationOid])
// cspell:ignore stta
var storageAccountName = 'stta${uniqueString(resourceGroup().id)}'
var storageContainerName = 'textanalytics'

resource storageAccount 'Microsoft.Storage/storageAccounts@2025-08-01' = {
  name: storageAccountName
  location: location
  sku: {
    name: 'Standard_LRS'
  }
  kind: 'StorageV2'
  properties: {
    allowBlobPublicAccess: false
    allowSharedKeyAccess: false
    defaultToOAuthAuthentication: true
    minimumTlsVersion: 'TLS1_2'
    supportsHttpsTrafficOnly: true
  }
}

resource blobService 'Microsoft.Storage/storageAccounts/blobServices@2025-08-01' existing = {
  parent: storageAccount
  name: 'default'
}

resource storageContainer 'Microsoft.Storage/storageAccounts/blobServices/containers@2025-08-01' = {
  parent: blobService
  name: storageContainerName
  properties: {
    publicAccess: 'None'
  }
}

resource textAnalytics 'Microsoft.CognitiveServices/accounts@2025-09-01' = {
  name: textAnalyticsBaseName
  location: location
  identity: {
    type: 'SystemAssigned'
  }
  sku: {
    name: 'S'
  }
  kind: 'TextAnalytics'
  properties: {
    customSubDomainName: textAnalyticsBaseName
    userOwnedStorage: [
      {
        resourceId: storageAccount.id
      }
    ]
  }
}

resource cognitiveServiceUserRole 'Microsoft.Authorization/roleAssignments@2022-04-01' = {
  name: guid(textAnalytics.id, testApplicationOid, cognitiveServiceUserRoleId)
  scope: textAnalytics
  properties: {
    principalId: testApplicationOid
    roleDefinitionId: cognitiveServiceUserRoleId
  }
}

resource languageOwnerRole 'Microsoft.Authorization/roleAssignments@2022-04-01' = {
  name: guid(textAnalytics.id, provisionerApplicationOid, languageOwnerRoleId)
  scope: textAnalytics
  properties: {
    principalId: provisionerApplicationOid
    roleDefinitionId: languageOwnerRoleId
  }
}

resource storageContributorRoles 'Microsoft.Authorization/roleAssignments@2022-04-01' = [for principalId in storagePrincipals: {
  name: guid(storageAccount.id, principalId, storageBlobDataContributorRoleId)
  scope: storageAccount
  properties: {
    principalId: principalId
    roleDefinitionId: storageBlobDataContributorRoleId
  }
}]

resource storageIdentityRole 'Microsoft.Authorization/roleAssignments@2022-04-01' = {
  // The managed identity principal ID is unavailable when resource names are evaluated.
  name: guid(storageAccount.id, textAnalytics.id, storageBlobDataContributorRoleId)
  scope: storageAccount
  properties: {
    roleDefinitionId: storageBlobDataContributorRoleId
    principalId: textAnalytics.identity.principalId
    principalType: 'ServicePrincipal'
  }
}

output AZURE_TENANT_ID string = tenantId
output AZURE_CLIENT_ID string = testApplicationId
output AZURE_CLIENT_SECRET string = testApplicationSecret
// Only the tests that explicitly exercise API-key authentication consume this key.
output AZURE_TEXT_ANALYTICS_API_KEY string = textAnalytics.listKeys().key1
output AZURE_TEXT_ANALYTICS_ENDPOINT string = 'https://${textAnalyticsBaseName}${cognitiveServicesEndpointSuffix}'
output AZURE_TEXT_ANALYTICS_STORAGE_ACCOUNT_NAME string = storageAccountName
output AZURE_TEXT_ANALYTICS_STORAGE_CONTAINER_NAME string = storageContainerName
output AZURE_TEXT_ANALYTICS_CUSTOM_ENTITIES_PROJECT_NAME string = 'custom-entities'
output AZURE_TEXT_ANALYTICS_CUSTOM_ENTITIES_DEPLOYMENT_NAME string = 'custom-entities-deployment'
output AZURE_TEXT_ANALYTICS_CUSTOM_SINGLE_CLASSIFICATION_PROJECT_NAME string = 'custom-single-classification'
output AZURE_TEXT_ANALYTICS_CUSTOM_SINGLE_CLASSIFICATION_DEPLOYMENT_NAME string = 'custom-single-classification-deployment'
output AZURE_TEXT_ANALYTICS_CUSTOM_MULTI_CLASSIFICATION_PROJECT_NAME string = 'custom-multi-classification'
output AZURE_TEXT_ANALYTICS_CUSTOM_MULTI_CLASSIFICATION_DEPLOYMENT_NAME string = 'custom-multi-classification-deployment'
