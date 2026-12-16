param endpoint object
param accountResourceId string

resource privateEndpoint 'Microsoft.Network/privateEndpoints@2021-05-01' = {
  name: endpoint.name
  location: endpoint.location
  properties: {
    subnet: {
      id: endpoint.properties.subnet.id
    }
    privateLinkServiceConnections: [
      {
        name: endpoint.name
        properties: {
          privateLinkServiceId: accountResourceId
          groupIds: endpoint.properties.privateLinkServiceConnections[0].properties.groupIds
        }
      }
    ]
    customNetworkInterfaceName: '${endpoint.name}-nic'
  }
  tags: {}
}
