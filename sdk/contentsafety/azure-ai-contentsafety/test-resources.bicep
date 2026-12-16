param name string
param location string
param resourceGroupName string
param resourceGroupId string
param sku string
param tagValues object
param virtualNetworkType string
param vnet object
param ipRules array
param identity object
param privateEndpoints array
param privateDnsZone string

module deployVnet '../../ai/test-resources-modules/virtual-network.bicep' = if (!empty(vnet) && vnet.newOrExisting == 'new' && virtualNetworkType == 'External') {
  name: 'deployVnet'
  params: {
    location: location
    vnet: vnet
  }
}

resource account 'Microsoft.CognitiveServices/accounts@2022-03-01' = {
  name: name
  location: location
  tags: (contains(tagValues, 'Microsoft.CognitiveServices/accounts')
    ? tagValues['Microsoft.CognitiveServices/accounts']
    : json('{}'))
  sku: {
    name: sku
  }
  kind: 'ContentSafety'
  identity: identity
  properties: {
    customSubDomainName: toLower(name)
    publicNetworkAccess: ((virtualNetworkType == 'Internal') ? 'Disabled' : 'Enabled')
    networkAcls: {
      defaultAction: ((virtualNetworkType == 'External') ? 'Deny' : 'Allow')
      virtualNetworkRules: ((virtualNetworkType == 'External')
        ? json('[{"id": "${subscription().id}/resourceGroups/${vnet.resourceGroup}/providers/Microsoft.Network/virtualNetworks/${vnet.name}/subnets/${vnet.subnets.subnet.name}"}]')
        : json('[]'))
      ipRules: ((empty(ipRules) || empty(ipRules[0].value)) ? json('[]') : ipRules)
    }
  }
  dependsOn: [
    deployVnet
  ]
}

module privateendpointscopy 'test-resources-modules/private-endpoint.bicep' = [for entry in privateEndpoints: if (virtualNetworkType == 'Internal') {
  name: 'deployPrivateEndpoint-${entry.privateEndpoint.name}'
  scope: resourceGroup(entry.subscription.subscriptionId, entry.resourceGroup.value.name)
  params: {
    location: location
    endpoint: entry.privateEndpoint
    accountResourceId: '${resourceGroupId}/providers/Microsoft.CognitiveServices/accounts/${name}'
  }
  dependsOn: [
    account
  ]
}]

module privateendpointdnscopy 'test-resources-modules/private-dns.bicep' = [for (entry, i) in privateEndpoints: if (virtualNetworkType == 'Internal') {
  name: 'deployDnsZoneGroup-${entry.privateEndpoint.name}'
  scope: resourceGroup(entry.subscription.subscriptionId, entry.resourceGroup.value.name)
  params: {
    location: location
    endpointName: entry.privateEndpoint.name
    privateDnsZoneId: '${resourceGroupId}/providers/Microsoft.Network/privateDnsZones/${privateDnsZone}'
  }
  dependsOn: [
    privateendpointscopy[i]
  ]
}]

output CONTENT_SAFETY_ENDPOINT string = account.properties.endpoint
output CONTENT_SAFETY_KEY string = listKeys(account.id, '2017-04-18').key1
