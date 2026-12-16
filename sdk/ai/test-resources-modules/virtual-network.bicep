param location string
param vnet object

resource virtualNetwork 'Microsoft.Network/virtualNetworks@2020-04-01' = {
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
