param location string
param endpointName string
param privateDnsZoneId string

resource zoneGroup 'Microsoft.Network/privateEndpoints/privateDnsZoneGroups@2026-05-01' = {
  name: '${endpointName}/default'
  location: location
  properties: {
    privateDnsZoneConfigs: [
      {
        name: 'privatelink-cognitiveservices'
        properties: {
          privateDnsZoneId: privateDnsZoneId
        }
      }
    ]
  }
}
