param testApplicationId string
param tenantId string
param testApplicationOid string
param azConfigEndpointSuffix string = '.azconfig.io'
param baseName string = resourceGroup().name
#disable-next-line no-hardcoded-env-urls
param keyVaultDomainSuffix string = '.vault.azure.net'

var configStoreName = substring(toLower('appconfig-${uniqueString(resourceGroup().id)}'), 0, 22)
var keyVaultName = substring(toLower('appconfigKeyVault-${uniqueString(resourceGroup().id)}'), 0, 22)
var keyValueName = '~2Fapplication~2Fconfig.message'
var keyValueValue = 'Test'
var contentType = ''
var tags = ''
var keyValueSecretName = '~2Fapplication~2Fconfig.secret'
var secretName = 'TestSecret'
var secretValue = 'From Key Vault'
var keyVaultContentType = 'application/vnd.microsoft.appconfig.keyvaultref+json;charset=utf-8'
var keyVaultSku = 'standard'
var keyVaultSecretReference = '{"uri":"https://${keyVaultName}${keyVaultDomainSuffix}/secrets/${secretName}"}'
var featureFlagNamePrefix = '.appconfig.featureflag~2F'
var featureFlagName = '${featureFlagNamePrefix}Alpha'
var featureFlagContentType = 'application/vnd.microsoft.appconfig.ff+json;charset=utf-8'
// SelectionTestData reads the same fixtures to build the expected test results.
var selectionSettings = loadJsonContent('selection-settings.json')
// Kept verbatim from the original ARM template: this is a literal string, not an expression.
var azureAppConfigurationDataOwnerRoleId = '/subscriptions/[parameters(\'subscriptionId\')]/providers/Microsoft.Authorization/roleDefinitions/5ae67dd6-50cb-40e7-96ff-dc2bfa4b606b'

resource keyVault 'Microsoft.KeyVault/vaults@2021-11-01-preview' = {
  name: keyVaultName
  location: resourceGroup().location
  properties: {
    tenantId: tenantId
    accessPolicies: [
      {
        objectId: testApplicationOid
        tenantId: tenantId
        permissions: {
          secrets: [
            'Get'
          ]
        }
      }
    ]
    sku: {
      name: keyVaultSku
      family: 'A'
    }
  }
}

resource secret 'Microsoft.KeyVault/vaults/secrets@2021-11-01-preview' = {
  parent: keyVault
  name: secretName
  properties: {
    value: secretValue
  }
}

resource configStore 'Microsoft.AppConfiguration/configurationStores@2020-07-01-preview' = {
  name: configStoreName
  location: resourceGroup().location
  sku: {
    name: 'standard'
  }
}

resource keyValue 'Microsoft.AppConfiguration/configurationStores/keyValues@2020-07-01-preview' = {
  parent: configStore
  name: keyValueName
  properties: {
    value: keyValueValue
    contentType: contentType
    #disable-next-line BCP036
    tags: tags
  }
}

resource keyValueSecret 'Microsoft.AppConfiguration/configurationStores/keyValues@2020-07-01-preview' = {
  parent: configStore
  name: keyValueSecretName
  properties: {
    value: keyVaultSecretReference
    contentType: keyVaultContentType
    #disable-next-line BCP036
    tags: tags
  }
}

resource featureFlag 'Microsoft.AppConfiguration/configurationStores/keyValues@2020-07-01-preview' = {
  parent: configStore
  name: featureFlagName
  properties: {
    value: '{"id":"Alpha","description":"","enabled":true,"conditions":{"client_filters":[]}}'
    contentType: featureFlagContentType
    #disable-next-line BCP036
    tags: tags
  }
}

@batchSize(10)
resource paginationSettings 'Microsoft.AppConfiguration/configurationStores/keyValues@2020-07-01-preview' = [
  for i in range(0, 101): {
    parent: configStore
    name: format('~2Fapplication~2Fpagination.entries.key{0:D3}', i)
    properties: {
      value: format('value{0:D3}', i)
      contentType: 'text/plain'
    }
  }
]

@batchSize(10)
resource selectionKeyValues 'Microsoft.AppConfiguration/configurationStores/keyValues@2020-07-01-preview' = [
  for setting in selectionSettings: {
    parent: configStore
    name: '${replace(setting.key, '/', '~2F')}${empty(setting.label) ? '' : '$${setting.label}'}'
    properties: {
      value: setting.value
      contentType: 'text/plain'
    }
  }
]

resource appConfigurationDataOwnerRoleAssignment 'Microsoft.Authorization/roleAssignments@2020-10-01-preview' = {
  name: guid('${azureAppConfigurationDataOwnerRoleId}${baseName}')
  properties: {
    roleDefinitionId: azureAppConfigurationDataOwnerRoleId
    principalId: testApplicationOid
  }
}

output AZURE_TENANT_ID string = tenantId
output AZURE_CLIENT_ID string = testApplicationId
output STORE_NAME string = 'https://${configStoreName}${azConfigEndpointSuffix}'
