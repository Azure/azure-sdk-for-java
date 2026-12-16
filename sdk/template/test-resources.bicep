param baseName string
param configurationStores_azconfig_java_name string = 'azconfig-java'
param endpointSuffix string = '.azconfig.io'

@description('The principal to assign the role to. This is application object id.')
param testApplicationOid string

@description('sku type defined here.')
param sku string = 'Standard'

var roleDefinitionId = '/subscriptions/${subscription().subscriptionId}/providers/Microsoft.Authorization/roleDefinitions/5ae67dd6-50cb-40e7-96ff-dc2bfa4b606b'
var uniqueAzConfigName = '${baseName}-${configurationStores_azconfig_java_name}'
var endpointValue = 'https://${baseName}-${configurationStores_azconfig_java_name}${endpointSuffix}'

resource uniqueAzConfig 'Microsoft.AppConfiguration/configurationStores@2019-10-01' = {
  name: uniqueAzConfigName
  location: resourceGroup().location
  sku: {
    name: sku
  }
  properties: {
    endpoint: endpointValue
  }
}

resource testApplicationRole 'Microsoft.Authorization/roleAssignments@2018-09-01-preview' = {
  name: guid(resourceGroup().id)
  properties: {
    roleDefinitionId: roleDefinitionId
    principalId: testApplicationOid
  }
}

output AZURE_APPCONFIG_CONNECTION_STRING string = listKeys(uniqueAzConfig.id, '2019-02-01-preview').value[0].connectionString
output roleDefinitionId string = roleDefinitionId
