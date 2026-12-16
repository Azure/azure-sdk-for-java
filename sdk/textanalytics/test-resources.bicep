@description('The base resource name.')
param baseName string = resourceGroup().name

@metadata({
  metadata: {
    description: 'The location of the resource. By default, this is the same as the resource group.'
  }
})
param location string = resourceGroup().location

@description('The principal to assign the role to. This is application object id.')
param testApplicationOid string

@description('The tenant id to which the application and resources belong.')
param tenantId string

@description('The application client id used to run tests.')
param testApplicationId string

@description('The application client secret used to run tests.')
param testApplicationSecret string

param cognitiveServicesEndpointSuffix string = '.cognitiveservices.azure.com'

var accountName = 'textanalytics${baseName}'
var cognitiveServiceUserRoleId = '/subscriptions/${subscription().subscriptionId}/providers/Microsoft.Authorization/roleDefinitions/a97b65f3-24c7-4388-baec-2e87135dc908'

resource account 'Microsoft.CognitiveServices/accounts@2017-04-18' = {
  name: accountName
  kind: 'TextAnalytics'
  location: resourceGroup().location
  sku: {
    name: 'S'
  }
  properties: {
    customSubDomainName: accountName
  }
}

resource cognitiveServicesUser 'Microsoft.Authorization/roleAssignments@2018-09-01-preview' = {
  name: guid('${cognitiveServiceUserRoleId}${accountName}')
  properties: {
    principalId: testApplicationOid
    roleDefinitionId: cognitiveServiceUserRoleId
  }
  dependsOn: [
    account
  ]
}

output AZURE_TENANT_ID string = tenantId
output AZURE_CLIENT_ID string = testApplicationId
output AZURE_CLIENT_SECRET string = testApplicationSecret
output AZURE_TEXT_ANALYTICS_API_KEY string = account.listKeys().key1
output AZURE_TEXT_ANALYTICS_ENDPOINT string = 'https://${accountName}${cognitiveServicesEndpointSuffix}'
