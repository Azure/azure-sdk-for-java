@description('The base resource name for AI Services.')
param baseName string = resourceGroup().name

@description('The location of the resource. By default, this is the same as the resource group.')
param location string = resourceGroup().location

@description('The tenant ID to which the application and resources belong.')
param tenantId string = '72f988bf-86f1-41af-91ab-2d7cd011db47'

@description('The client OID to grant access to test resources.')
param testApplicationOid string = 'b3653439-8136-4cd5-aac3-2a9460871ca6'
param tagValues object = {}
param allowProjectManagement bool = true
param virtualNetworkType string = 'None'
param vnet object = {}
param ipRules array = []
param privateEndpoints array = []
param privateDnsZone string = 'privatelink.aiservices.azure.com'
param resourceGroupName string = resourceGroup().name
param resourceGroupId string = resourceGroup().id
param uniqueId string = newGuid()
param defaultProjectName string = '${toLower(baseName)}-ai-defaultproject'
param identity object = {
  type: 'SystemAssigned'
}
param userAssignedIdentityName string = ''
param userIdentityResourceGroupName string = ''
param identityType string = 'SystemAssigned'
param encryption_status string = ' '
param cmk_keyvault string = ''
param resource_cmk_uri string = ''
param userAssignedIdentityId string = ''
param keyVaultName string = ''
param keyVaultLocation string = ''
param keyVaultResourceGroupName string = ''
param keyVersion string = ''
param keyName string = ''
param hasRoleAssignment bool = false
param roleDefinitionId string = subscriptionResourceId(
  'Microsoft.Authorization/roleDefinitions',
  '53ca6127-db72-4b80-b1b0-d745d6d5456d'
)
param enableRbac bool = false
param cryptoUserRoleAssignmentName string = guid('${cmk_keyvault}KeyVaultCryptoUser')

var aiServicesName = '${baseName}-ai'

module deployVnet '../../../ai/test-resources-modules/virtual-network.bicep' = if (!empty(vnet) && vnet.newOrExisting == 'new' && virtualNetworkType == 'External') {
  name: 'deployVnet'
  params: {
    location: location
    vnet: vnet
  }
}

resource aiServices 'Microsoft.CognitiveServices/accounts@2025-04-01-preview' = {
  name: aiServicesName
  location: location
  kind: 'AIServices'
  sku: {
    name: 'S0'
  }
  identity: identity
  tags: (contains(tagValues, 'Microsoft.CognitiveServices/accounts')
    ? tagValues['Microsoft.CognitiveServices/accounts']
    : json('{}'))
  properties: {
    customSubDomainName: toLower(aiServicesName)
    defaultProjectName: toLower(aiServicesName)
    publicNetworkAccess: ((virtualNetworkType == 'Internal') ? 'Disabled' : 'Enabled')
    networkAcls: {
      defaultAction: ((virtualNetworkType == 'External') ? 'Deny' : 'Allow')
      virtualNetworkRules: ((virtualNetworkType == 'External')
        ? json('[{"id": "${subscription().id}/resourceGroups/${vnet.resourceGroup}/providers/Microsoft.Network/virtualNetworks/${vnet.name}/subnets/${vnet.subnets.subnet.name}"}]')
        : json('[]'))
      ipRules: ((empty(ipRules) || empty(ipRules[0].value)) ? json('[]') : ipRules)
    }
    identity: identity
    userAssignedIdentityName: ((identity.type == 'UserAssigned') ? userAssignedIdentityName : json('null'))
    userIdentityResourceGroupName: ((identity.type == 'UserAssigned') ? userIdentityResourceGroupName : json('null'))
    encryption_status: encryption_status
    keyVaultName: keyVaultName
    keyVaultLocation: keyVaultLocation
    keyVaultResourceGroupName: keyVaultResourceGroupName
    cmk_keyvault: cmk_keyvault
    resource_cmk_uri: resource_cmk_uri
    keyVersion: keyVersion
    allowProjectManagement: allowProjectManagement
  }
  dependsOn: [
    deployVnet
  ]
}

resource aiServicesName_defaultProject 'Microsoft.CognitiveServices/accounts/projects@2025-04-01-preview' = {
  parent: aiServices
  name: '${defaultProjectName}'
  location: location
  identity: {
    type: 'SystemAssigned'
  }
  sku: {
    name: 'S0'
  }
  properties: {
    displayName: defaultProjectName
    description: 'Default project created with the resource'
  }
}

var patchVaultAccessPolicy = !enableRbac && encryption_status == 'Enabled'
module patchAccessPolicy 'modules/vault-access-policy.bicep' = if (patchVaultAccessPolicy) {
  name: 'patchAccessPolicy-${keyVaultName}'
  scope: resourceGroup(keyVaultResourceGroupName)
  params: {
    keyVaultName: keyVaultName
    tenantId: subscription().tenantId
    principalId: patchVaultAccessPolicy ? aiServices.identity.principalId : ''
  }
}

var assignCryptoUser = hasRoleAssignment && enableRbac
var vaultIdParts = split(cmk_keyvault, '/')
var vaultSubscription = assignCryptoUser ? vaultIdParts[2] : subscription().subscriptionId
var vaultResourceGroup = assignCryptoUser ? vaultIdParts[4] : resourceGroup().name

module cryptoUser 'modules/vault-crypto-user.bicep' = if (assignCryptoUser) {
  name: 'assignCryptoUser-${uniqueString(cmk_keyvault, aiServicesName)}'
  scope: resourceGroup(vaultSubscription, vaultResourceGroup)
  params: {
    keyVaultName: assignCryptoUser ? vaultIdParts[8] : ''
    roleAssignmentName: guid('${cmk_keyvault}-${aiServicesName}KeyVaultCryptoUser')
    roleDefinitionId: subscriptionResourceId('Microsoft.Authorization/roleDefinitions', '14b46e9e-c2b7-41b4-b07b-48a6ebf60603')
    principalId: assignCryptoUser ? aiServices.identity.principalId : ''
  }
}

module patchCMKEncryption 'modules/account-encryption.bicep' = if (patchVaultAccessPolicy) {
  name: 'patchCMKEncryption'
  params: {
    accountName: aiServicesName
    location: location
    virtualNetworkType: virtualNetworkType
    encryptionStatus: encryption_status
    keyName: keyName
    keyVersion: keyVersion
    keyVaultId: cmk_keyvault
    enableRbac: false
  }
  dependsOn: [
    patchAccessPolicy
  ]
}

module patchCMKEncryptionWithRbac 'modules/account-encryption.bicep' = if (enableRbac && encryption_status == 'Enabled') {
  name: 'patchCMKEncryptionWithRbac'
  params: {
    accountName: aiServicesName
    location: location
    virtualNetworkType: virtualNetworkType
    encryptionStatus: encryption_status
    keyName: keyName
    keyVersion: keyVersion
    keyVaultId: cmk_keyvault
    enableRbac: true
  }
  dependsOn: [
    aiServices
    cryptoUser
  ]
}

module privateendpointscopy '../../../ai/test-resources-modules/private-endpoint.bicep' = [for entry in privateEndpoints: if (virtualNetworkType == 'Internal') {
  name: 'deployPrivateEndpoint-${entry.privateEndpointConfiguration.privateEndpoint.name}'
  scope: resourceGroup(entry.privateEndpointConfiguration.subscription.subscriptionId, entry.privateEndpointConfiguration.resourceGroup.value.name)
  params: {
    endpoint: entry.privateEndpointConfiguration.privateEndpoint
    accountResourceId: '${resourceGroupId}/providers/Microsoft.CognitiveServices/accounts/${aiServicesName}'
  }
  dependsOn: [
    aiServices
  ]
}]

module privateendpointdnscopy '../../../ai/test-resources-modules/private-dns.bicep' = [for (entry, i) in privateEndpoints: if (virtualNetworkType == 'Internal' && entry.privateDnsZoneConfiguration.integrateWithPrivateDnsZone) {
  name: 'deployDnsZoneGroup-${entry.privateEndpointConfiguration.privateEndpoint.name}'
  scope: resourceGroup(entry.privateEndpointConfiguration.subscription.subscriptionId, entry.privateEndpointConfiguration.resourceGroup.value.name)
  params: {
    location: location
    endpointName: entry.privateEndpointConfiguration.privateEndpoint.name
    subnetId: entry.privateEndpointConfiguration.privateEndpoint.properties.subnet.id
    privateDnsZone: privateDnsZone
    privateDnsZoneId: '${resourceGroupId}/providers/Microsoft.Network/privateDnsZones/${privateDnsZone}'
    uniqueId: uniqueId
  }
  dependsOn: [
    privateendpointscopy[i]
  ]
}]

output AI_SERVICES_NAME string = aiServicesName
output AI_SERVICES_ENDPOINT string = aiServices.properties.endpoints['AI Foundry API']
output AI_SERVICES_KEY string = listKeys(aiServices.id, '2025-04-01-preview').key1
