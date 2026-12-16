@description('The base resource name.')
param baseName string = resourceGroup().name
param configurationStores_azconfig_java_name string = 'azconfig-java'
param azConfigEndpointSuffix string = '.azconfig.io'

@description('The principal to assign the role to. This is application object id.')
param testApplicationOid string

@description('sku type defined here.')
param sku string = 'Standard'

var roleDefinitionId = '/subscriptions/${subscription().subscriptionId}/providers/Microsoft.Authorization/roleDefinitions/5ae67dd6-50cb-40e7-96ff-dc2bfa4b606b'
var uniqueAzConfigName = '${baseName}-${configurationStores_azconfig_java_name}'
var endpointValue = 'https://${baseName}-${configurationStores_azconfig_java_name}${azConfigEndpointSuffix}'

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

resource id 'Microsoft.Authorization/roleAssignments@2018-09-01-preview' = {
  name: guid(resourceGroup().id)
  properties: {
    roleDefinitionId: roleDefinitionId
    principalId: testApplicationOid
  }
}

output AZ_CONFIG_ENDPOINT string = endpointValue
output roleDefinitionId string = roleDefinitionId
