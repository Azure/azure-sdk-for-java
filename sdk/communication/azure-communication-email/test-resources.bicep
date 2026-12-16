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

@description('The application client secret used to run tests.')
param testApplicationSecret string

var uniqueSubDomainName = '${baseName}-${endpointPrefix}'
var emailServiceName = '${uniqueSubDomainName}-email-service'
var contributorRoleId = 'b24988ac-6180-42a0-ab88-20f7382dd24c'

resource uniqueSubDomain 'Microsoft.Communication/CommunicationServices@2021-10-01-preview' = {
  name: uniqueSubDomainName
  location: 'global'
  properties: {
    dataLocation: 'UnitedStates'
    linkedDomains: [
      emailServiceName_AzureManagedDomain.id
    ]
  }
}

resource id_name_baseName_contributorRoleId 'Microsoft.Authorization/roleAssignments@2019-04-01-preview' = {
  name: guid(resourceGroup().id, deployment().name, baseName, contributorRoleId)
  properties: {
    roleDefinitionId: resourceId('Microsoft.Authorization/roleDefinitions', contributorRoleId)
    principalId: testApplicationOid
    scope: resourceGroup().id
  }
}

resource emailService 'Microsoft.Communication/EmailServices@2021-10-01-preview' = {
  name: emailServiceName
  location: 'global'
  properties: {
    dataLocation: 'UnitedStates'
  }
}

resource emailServiceName_AzureManagedDomain 'Microsoft.Communication/EmailServices/Domains@2021-10-01-preview' = {
  parent: emailService
  name: 'AzureManagedDomain'
  location: 'global'
  properties: {
    domainManagement: 'AzureManaged'
  }
}

output AZURE_TENANT_ID string = tenantId
output AZURE_CLIENT_ID string = testApplicationId
output AZURE_CLIENT_SECRET string = testApplicationSecret
output COMMUNICATION_LIVETEST_DYNAMIC_CONNECTION_STRING string = listKeys(uniqueSubDomain.id, '2021-10-01-preview').primaryConnectionString
output COMMUNICATION_SERVICE_ENDPOINT string = 'https://${baseName}-${endpointPrefix}${communicationServicesEndpointSuffix}'
output COMMUNICATION_SERVICE_ACCESS_KEY string = listKeys(uniqueSubDomain.id, '2021-10-01-preview').primaryKey
output RESOURCE_GROUP_NAME string = resourceGroup().name
output COMMUNICATION_CONNECTION_STRING_EMAIL string = listKeys(uniqueSubDomain.id, '2021-10-01-preview').primaryConnectionString
output SENDER_ADDRESS string = 'DoNotReply@${emailServiceName_AzureManagedDomain.properties.mailFromSenderDomain}'
output RECIPIENT_ADDRESS string = 'acseaastesting@gmail.com'
output SECOND_RECIPIENT_ADDRESS string = 'acseaastesting@gmail.com'
