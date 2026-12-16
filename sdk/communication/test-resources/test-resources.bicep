@description('The base resource name.')
param baseName string = resourceGroup().name
param endpointPrefix string = 'communication'
param communicationServicesEndpointSuffix string = '.communication.azure.com'

@description('The client OID to grant access to test resources.')
param testApplicationOid string

@description('The tenant id to which the application and resources belong.')
param tenantId string

@description('The application client id used to run tests.')
param testApplicationId string

var uniqueSubDomainName = '${baseName}-${endpointPrefix}'
var contributorRoleId = 'b24988ac-6180-42a0-ab88-20f7382dd24c'

resource uniqueSubDomain 'Microsoft.Communication/CommunicationServices@2023-03-31' = {
  name: uniqueSubDomainName
  location: 'global'
  properties: {
    dataLocation: 'UnitedStates'
  }
}

resource id_name_baseName_contributorRoleId 'Microsoft.Authorization/roleAssignments@2022-04-01' = {
  name: guid(resourceGroup().id, deployment().name, baseName, contributorRoleId)
  properties: {
    roleDefinitionId: resourceId('Microsoft.Authorization/roleDefinitions', contributorRoleId)
    principalId: testApplicationOid
    scope: resourceGroup().id
  }
}

output AZURE_TENANT_ID string = tenantId
output AZURE_CLIENT_ID string = testApplicationId
output COMMUNICATION_LIVETEST_DYNAMIC_CONNECTION_STRING string = listKeys(uniqueSubDomain.id, '2023-03-31').primaryConnectionString
output COMMUNICATION_SERVICE_ENDPOINT string = 'https://${baseName}-${endpointPrefix}${communicationServicesEndpointSuffix}'
output COMMUNICATION_SERVICE_ACCESS_KEY string = listKeys(uniqueSubDomain.id, '2023-03-31').primaryKey
output RESOURCE_GROUP_NAME string = resourceGroup().name
