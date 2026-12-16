param location string
param endpoint object
param accountResourceId string

resource privateEndpoint 'Microsoft.Network/privateEndpoints@2020-03-01' = {
  name: endpoint.name
  location: location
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
  }
  tags: {}
}
