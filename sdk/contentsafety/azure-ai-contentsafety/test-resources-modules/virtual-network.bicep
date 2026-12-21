param location string
param vnet object

resource virtualNetwork 'Microsoft.Network/virtualNetworks@2026-05-01' = {
  name: vnet.name
  location: location
  properties: {
    addressSpace: {
      addressPrefixes: vnet.addressPrefixes
    }
    subnets: [
      {
        name: vnet.subnets.subnet.name
        properties: {
          serviceEndpoints: [
            {
              service: 'Microsoft.CognitiveServices'
              locations: [location]
            }
          ]
          addressPrefix: vnet.subnets.subnet.addressPrefix
        }
      }
    ]
  }
}
