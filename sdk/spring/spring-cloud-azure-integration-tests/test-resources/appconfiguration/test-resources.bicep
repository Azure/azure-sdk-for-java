param tenantId string = subscription().tenantId
param testApplicationOid string
#disable-next-line no-unused-params
param subscriptionId string = subscription().subscriptionId
param baseName string = resourceGroup().name
param azConfigEndpointSuffix string = '.azconfig.io'

var configurationStoresName = '${baseName}-test-appconfiguration'
// Kept verbatim from the original ARM template: this is a literal string, not an expression.
var azureAppConfigurationDataOwnerRoleId = '/subscriptions/[parameters(\'subscriptionId\')]/providers/Microsoft.Authorization/roleDefinitions/5ae67dd6-50cb-40e7-96ff-dc2bfa4b606b'
var location = resourceGroup().location
var endpointValue = 'https://${configurationStoresName}${azConfigEndpointSuffix}'

resource configurationStore 'Microsoft.AppConfiguration/configurationStores@2022-05-01' = {
  name: configurationStoresName
  location: location
  sku: {
    name: 'standard'
  }
  properties: {
    encryption: {}
    disableLocalAuth: false
    enablePurgeProtection: false
  }
}

resource appConfigurationDataOwnerRoleAssignment 'Microsoft.Authorization/roleAssignments@2020-10-01-preview' = {
  name: guid('${azureAppConfigurationDataOwnerRoleId}${baseName}')
  properties: {
    roleDefinitionId: azureAppConfigurationDataOwnerRoleId
    principalId: testApplicationOid
  }
}

output AZURE_SPRING_TENANT_ID string = tenantId
output AZURE_APPCONFIGURATION_ENDPOINT string = endpointValue
