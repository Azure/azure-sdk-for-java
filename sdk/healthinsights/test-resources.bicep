@description('The base resource name.')
param baseName string = resourceGroup().name

@description('The location of the resource. By default, this is the same as the resource group.')
param location string = resourceGroup().location
param endpointPrefix string = 'healthinsights'
param cognitiveServicesEndpointSuffix string = '.cognitiveservices.azure.com'

@description('The principal to assign the role to. This is application object id.')
param testApplicationOid string

var roleDefinitionId = '/subscriptions/${subscription().subscriptionId}/providers/Microsoft.Authorization/roleDefinitions/a97b65f3-24c7-4388-baec-2e87135dc908'
var uniqueSubDomainName = '${baseName}-${endpointPrefix}'
var endpointValue = 'https://${baseName}-${endpointPrefix}${cognitiveServicesEndpointSuffix}'

resource uniqueSubDomain 'Microsoft.CognitiveServices/accounts@2022-12-01' = {
  name: uniqueSubDomainName
  location: location
  sku: {
    name: 'S0'
  }
  kind: 'HealthInsights'
  properties: {
    customSubDomainName: uniqueSubDomainName
  }
}

resource id 'Microsoft.Authorization/roleAssignments@2018-09-01-preview' = {
  name: guid(resourceGroup().id)
  properties: {
    roleDefinitionId: roleDefinitionId
    principalId: testApplicationOid
  }
}

output AZURE_HEALTHINSIGHTS_API_KEY string = listKeys(uniqueSubDomain.id, '2017-04-18').key1
output AZURE_HEALTHINSIGHTS_ENDPOINT string = endpointValue
