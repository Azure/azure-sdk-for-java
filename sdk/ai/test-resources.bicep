param name string
param location string
param sku string
param tagValues object
param virtualNetworkType string
param vnet object
param ipRules array
param privateEndpoints array
param privateDnsZone string
param resourceGroupName string
param resourceGroupId string
param uniqueId string = newGuid()

module deployVnet 'test-resources-modules/virtual-network.bicep' = if (!empty(vnet) && vnet.newOrExisting == 'new' && virtualNetworkType == 'External') {
  name: 'deployVnet'
  params: {
    location: location
    vnet: vnet
  }
}

resource account 'Microsoft.CognitiveServices/accounts@2022-03-01' = {
  name: name
  location: location
  kind: 'OpenAI'
  tags: (contains(tagValues, 'Microsoft.CognitiveServices/accounts')
    ? tagValues['Microsoft.CognitiveServices/accounts']
    : json('{}'))
  sku: {
    name: sku
  }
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
  name: 'deployPrivateEndpoint-${entry.privateEndpointConfiguration.privateEndpoint.name}'
  scope: resourceGroup(entry.privateEndpointConfiguration.subscription.subscriptionId, entry.privateEndpointConfiguration.resourceGroup.value.name)
  params: {
    endpoint: entry.privateEndpointConfiguration.privateEndpoint
    accountResourceId: '${resourceGroupId}/providers/Microsoft.CognitiveServices/accounts/${name}'
  }
  dependsOn: [
    account
  ]
}]

module privateendpointdnscopy 'test-resources-modules/private-dns.bicep' = [for (entry, i) in privateEndpoints: if (virtualNetworkType == 'Internal' && entry.privateDnsZoneConfiguration.integrateWithPrivateDnsZone) {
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

output AZURE_CLIENT_SECRET string = 'foo'
output MODEL_ENDPOINT string = 'https://java-glharper-aoai.openai.azure.com/openai/deployments/gpt-4o/'
