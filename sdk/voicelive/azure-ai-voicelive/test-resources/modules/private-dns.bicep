param location string
param endpointName string
param subnetId string
param privateDnsZone string
param privateDnsZoneId string
param uniqueId string

resource zone 'Microsoft.Network/privateDnsZones@2024-06-01' = {
  name: privateDnsZone
  location: 'global'
  tags: {}
  properties: {}
}

resource virtualNetworkLink 'Microsoft.Network/privateDnsZones/virtualNetworkLinks@2024-06-01' = {
  parent: zone
  name: replace(uniqueString(subnetId), '/subnets/default', '')
  location: 'global'
  properties: {
    virtualNetwork: {
      id: split(subnetId, '/subnets/')[0]
    }
    registrationEnabled: false
  }
}

// Keep the linked ARM template used to populate DNS records from the endpoint NIC.
resource endpointDnsRecords 'Microsoft.Resources/deployments@2026-06-01' = {
  name: 'EndpointDnsRecords-${endpointName}'
  properties: {
    mode: 'Incremental'
    templateLink: {
      uri: 'https://go.microsoft.com/fwlink/?linkid=2264916'
    }
    parameters: {
      privateDnsName: {
        value: privateDnsZone
      }
      privateEndpointNicResourceId: {
        value: resourceId('Microsoft.Network/networkInterfaces', '${endpointName}-nic')
      }
      nicRecordsTemplateUri: {
        value: 'https://go.microsoft.com/fwlink/?linkid=2264719'
      }
      ipConfigRecordsTemplateUri: {
        value: 'https://go.microsoft.com/fwlink/?linkid=2265018'
      }
      uniqueId: {
        value: uniqueId
      }
      existingRecords: {
        value: {}
      }
    }
  }
  dependsOn: [
    zone
  ]
}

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
  dependsOn: [
    zone
  ]
}
