@description('Base name to append to Azure resources.')
param baseName string

@description('Whether this deployment supports the safe secret standard for local authentication.')
param supportsSafeSecretStandard bool = true

param eventHubName string = 'javaeventhub'

@description('The url suffix to use when creating eventhubs connection strings.')
param serviceBusEndpointSuffix string = '.servicebus.windows.net'

@description('The tenant id to which the application and resources belong.')
param tenantId string = '72f988bf-86f1-41af-91ab-2d7cd011db47'

var eventHubsNamespaceName = 'eventhub${baseName}'
var location = resourceGroup().location

resource eventHubsNamespace 'Microsoft.EventHub/namespaces@2026-01-01' = {
  name: eventHubsNamespaceName
  location: location
  sku: {
    name: 'Standard'
    tier: 'Standard'
    capacity: 5
  }
  properties: {
    zoneRedundant: false
    isAutoInflateEnabled: false
    maximumThroughputUnits: 0
    disableLocalAuth: supportsSafeSecretStandard
    kafkaEnabled: true
  }
}

resource eventHub 'Microsoft.EventHub/namespaces/eventhubs@2026-01-01' = {
  parent: eventHubsNamespace
  name: eventHubName
  properties: {
    messageRetentionInDays: 1
    partitionCount: 5
    status: 'Active'
  }
}

resource tracingBatchHub 'Microsoft.EventHub/namespaces/eventhubs@2026-01-01' = {
  parent: eventHubsNamespace
  name: 'tracing-batch'
  properties: {
    messageRetentionInDays: 1
    partitionCount: 1
    status: 'Active'
  }
}

output AZURE_EVENTHUBS_EVENT_HUB_NAME string = eventHubName
output AZURE_EVENTHUBS_FULLY_QUALIFIED_DOMAIN_NAME string = concat(eventHubsNamespaceName, serviceBusEndpointSuffix)
output AZURE_EVENTHUBS_ENDPOINT_SUFFIX string = serviceBusEndpointSuffix
