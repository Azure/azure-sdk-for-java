param tenantId string = subscription().tenantId
param testApplicationOid string
param baseName string = resourceGroup().name
#disable-next-line no-hardcoded-env-urls
param keyVaultEndpointSuffix string = '.vault.azure.net'

var azureKeyVaultName = baseName
var azureKeyVaultUri = 'https://${azureKeyVaultName}${keyVaultEndpointSuffix}/'
var location = resourceGroup().location
var azureKeyVaultSecretName = 'kv-test-key'
var azureKeyVaultSecretValue = 'kv-test-val'

resource keyVault 'Microsoft.KeyVault/vaults@2021-11-01-preview' = {
  name: azureKeyVaultName
  location: location
  properties: {
    sku: {
      family: 'A'
      name: 'standard'
    }
    tenantId: tenantId
    accessPolicies: [
      {
        tenantId: tenantId
        objectId: testApplicationOid
        permissions: {
          keys: []
          secrets: [
            'Get'
            'Set'
            'List'
          ]
          certificates: []
        }
      }
    ]
    enabledForDeployment: false
    enabledForDiskEncryption: false
    enabledForTemplateDeployment: false
    enableSoftDelete: true
    softDeleteRetentionInDays: 90
    enableRbacAuthorization: false
    publicNetworkAccess: 'Enabled'
  }
}

resource secret 'Microsoft.KeyVault/vaults/secrets@2022-07-01' = {
  parent: keyVault
  name: azureKeyVaultSecretName
  properties: {
    contentType: 'string'
    value: azureKeyVaultSecretValue
  }
}

output AZURE_SPRING_TENANT_ID string = tenantId
output AZURE_KEYVAULT_SECRET_ENDPOINT string = azureKeyVaultUri
output AZURE_KEYVAULT_SECRET_NAME string = azureKeyVaultSecretName
output AZURE_KEYVAULT_SECRET_VALUE string = azureKeyVaultSecretValue
