@description('The base resource name.')
param baseName string = resourceGroup().name

@description('The location of the resource. By default, this is the same as the resource group.')
param location string = resourceGroup().location
param containerRegistryEndpointSuffix string = '.azurecr.io'

var endpointValue = 'https://${baseName}${containerRegistryEndpointSuffix}'
var anonRegistryName = '${baseName}anon'
var anonEndpointValue = 'https://${anonRegistryName}${containerRegistryEndpointSuffix}'

resource base 'Microsoft.ContainerRegistry/registries@2026-11-01' = {
  name: baseName
  location: location
  sku: {
    name: 'Basic'
  }
}

resource anonRegistry 'Microsoft.ContainerRegistry/registries@2026-11-01' = {
  name: anonRegistryName
  location: location
  properties: {
    anonymousPullEnabled: true
  }
  sku: {
    name: 'Standard'
  }
}

output CONTAINERREGISTRY_REGISTRY_NAME string = baseName
output CONTAINERREGISTRY_ENDPOINT string = endpointValue
output CONTAINERREGISTRY_ANONREGISTRY_NAME string = anonRegistryName
output CONTAINERREGISTRY_ANONREGISTRY_ENDPOINT string = anonEndpointValue
