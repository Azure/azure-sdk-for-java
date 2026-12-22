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

resource uniqueAzConfig 'Microsoft.AppConfiguration/configurationStores@2024-06-01' = {
  name: uniqueAzConfigName
  location: resourceGroup().location
  sku: {
    name: sku
  }
}

resource id 'Microsoft.Authorization/roleAssignments@2022-04-01' = {
  name: guid(resourceGroup().id)
  properties: {
    roleDefinitionId: roleDefinitionId
    principalId: testApplicationOid
  }
}

output AZ_CONFIG_ENDPOINT string = endpointValue
output roleDefinitionId string = roleDefinitionId
