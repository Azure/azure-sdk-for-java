@description('The base resource name.')
param baseName string = resourceGroup().name

@description('The tenant ID to which the application and resources belong.')
param tenantId string

@description('The application client ID used to run tests.')
param testApplicationId string

@description('The client OID to grant access to test resources.')
param testApplicationOid string

@description('The location of the resource. By default, this is the same as the resource group.')
param location string = resourceGroup().location

param endpointPrefix string = 'doctranslation'
param endpointSuffix string = '.cognitiveservices.azure.com'

var documentAccountName = '${baseName}-${endpointPrefix}'
var cognitiveServicesUserRoleId = '/subscriptions/${subscription().subscriptionId}/providers/Microsoft.Authorization/roleDefinitions/a97b65f3-24c7-4388-baec-2e87135dc908'
var blobDataContributorRoleId = '/subscriptions/${subscription().subscriptionId}/providers/Microsoft.Authorization/roleDefinitions/ba92f5b4-2d11-453d-a403-e96b0029c9fe'

resource documentAccount 'Microsoft.CognitiveServices/accounts@2017-04-18' = {
  name: documentAccountName
  location: location
  kind: 'TextTranslation'
  sku: {
    name: 'S1'
  }
  identity: {
    type: 'SystemAssigned'
  }
  properties: {
    customSubDomainName: documentAccountName
  }
}

resource cognitiveServicesUser 'Microsoft.Authorization/roleAssignments@2018-09-01-preview' = {
  name: guid(resourceGroup().id)
  properties: {
    roleDefinitionId: cognitiveServicesUserRoleId
    principalId: testApplicationOid
  }
}

resource storageAccount 'Microsoft.Storage/storageAccounts@2019-04-01' = {
  name: '${baseName}prim'
  location: location
  kind: 'StorageV2'
  sku: {
    name: 'Standard_RAGRS'
    tier: 'Standard'
  }
  properties: {
    networkAcls: {
      bypass: 'AzureServices'
      virtualNetworkRules: []
      ipRules: []
      defaultAction: 'Allow'
    }
    supportsHttpsTrafficOnly: true
    allowSharedKeyAccess: false
    encryption: {
      services: {
        blob: {
          enabled: true
        }
      }
      keySource: 'Microsoft.Storage'
    }
    accessTier: 'Hot'
  }
}

resource blobDataContributor 'Microsoft.Authorization/roleAssignments@2018-09-01-preview' = {
  scope: storageAccount
  name: guid('dataContributorRoleId${resourceGroup().id}')
  properties: {
    roleDefinitionId: blobDataContributorRoleId
    principalId: documentAccount.identity.principalId
    principalType: 'ServicePrincipal'
  }
}

resource textAccount 'Microsoft.CognitiveServices/accounts@2023-05-01' = {
  name: baseName
  location: location
  kind: 'AIServices'
  sku: {
    name: 'S0'
  }
  identity: {
    type: 'SystemAssigned'
  }
  properties: {
    customSubDomainName: baseName
    publicNetworkAccess: 'Enabled'
  }
}

resource model 'Microsoft.CognitiveServices/accounts/deployments@2023-05-01' = {
  parent: textAccount
  name: 'gpt-4o-mini'
  sku: {
    name: 'Standard'
    capacity: 10
  }
  properties: {
    model: {
      format: 'OpenAI'
      name: 'gpt-4o-mini'
      version: '2024-07-18'
    }
    versionUpgradeOption: 'OnceNewDefaultVersionAvailable'
  }
}

resource foundryUser 'Microsoft.Authorization/roleAssignments@2018-09-01-preview' = {
  name: guid('foundryUserRoleId${resourceGroup().id}')
  properties: {
    roleDefinitionId: cognitiveServicesUserRoleId
    principalId: textAccount.identity.principalId
    principalType: 'ServicePrincipal'
  }
}

output TEXT_TRANSLATION_ENDPOINT string = 'https://api.cognitive.microsofttranslator.com'
output TEXT_TRANSLATION_API_KEY string = textAccount.listKeys().key1
output TEXT_TRANSLATION_CUSTOM_ENDPOINT string = 'https://${baseName}.cognitiveservices.azure.com'
output TEXT_TRANSLATION_REGION string = location
output DOCUMENT_TRANSLATION_ENDPOINT string = 'https://${documentAccountName}${endpointSuffix}'
output DOCUMENT_TRANSLATION_API_KEY string = documentAccount.listKeys().key1
output DOCUMENT_TRANSLATION_STORAGE_NAME string = storageAccount.name
output TEXT_TRANSLATION_TOKEN_URL string = 'https://${location}.api.cognitive.microsoft.com'
output TEXT_TRANSLATION_AAD_REGION string = location
output TEXT_TRANSLATION_AAD_RESOURCE_ID string = textAccount.id
