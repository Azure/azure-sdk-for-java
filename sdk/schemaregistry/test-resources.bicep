@description('The base resource name.')
param baseName string = resourceGroup().name
param eventHubName string = 'javaeventhub'

@description('The tenant ID to which the application and resources belong.')
param tenantId string = '72f988bf-86f1-41af-91ab-2d7cd011db47'

@description('The application client ID used to run tests.')
param testApplicationId string

@description('The application client secret used to run tests.')
param testApplicationSecret string

@description('The client OID to grant access to test resources.')
param testApplicationOid string = 'b3653439-8136-4cd5-aac3-2a9460871ca6'

@description('The location of the resource. By default, this is the same as the resource group.')
param location string = resourceGroup().location

@description('Number of partitions in the event hub')
param partitionsCount int = 5

@description('Number of days a message will be retained for in the event hub')
param retentionTimeInDays int = 1

var apiVersion = '2022-10-01-preview'
var avroNamespaceName = '${baseName}-avro'
var customNamespaceName = '${baseName}-custom'
var jsonNamespaceName = '${baseName}-json'
var schemaRegistryEndpointAvro = 'https://${avroNamespaceName}.servicebus.windows.net'
var schemaRegistryEndpointCustom = 'https://${customNamespaceName}.servicebus.windows.net'
var schemaRegistryEndpointJson = 'https://${jsonNamespaceName}.servicebus.windows.net'
var schemaRegistryGroup = 'azsdk_java_group'

resource avroNamespace 'Microsoft.EventHub/namespaces@2022-10-01-preview' = {
  name: avroNamespaceName
  location: location
  sku: {
    name: 'Standard'
    tier: 'Standard'
    capacity: 1
  }
  properties: {
    zoneRedundant: false
    isAutoInflateEnabled: false
    maximumThroughputUnits: 0
    kafkaEnabled: true
  }
}

resource customNamespace 'Microsoft.EventHub/namespaces@2022-10-01-preview' = {
  name: customNamespaceName
  location: location
  sku: {
    name: 'Standard'
    tier: 'Standard'
    capacity: 1
  }
  properties: {
    zoneRedundant: false
    isAutoInflateEnabled: false
    maximumThroughputUnits: 0
    kafkaEnabled: true
  }
}

resource jsonNamespace 'Microsoft.EventHub/namespaces@2022-10-01-preview' = {
  name: jsonNamespaceName
  location: location
  sku: {
    name: 'Standard'
    tier: 'Standard'
    capacity: 1
  }
  properties: {
    zoneRedundant: false
    isAutoInflateEnabled: false
    maximumThroughputUnits: 0
    kafkaEnabled: true
  }
}

resource avroSchemaGroup 'Microsoft.EventHub/namespaces/schemagroups@2022-10-01-preview' = {
  parent: avroNamespace
  name: schemaRegistryGroup
  location: location
  properties: {
    schemaType: 'avro'
  }
}

resource customSchemaGroup 'Microsoft.EventHub/namespaces/schemagroups@2022-10-01-preview' = {
  parent: customNamespace
  name: schemaRegistryGroup
  location: location
  properties: {
    schemaType: 'custom'
  }
}

resource jsonSchemaGroup 'Microsoft.EventHub/namespaces/schemagroups@2022-10-01-preview' = {
  parent: jsonNamespace
  name: schemaRegistryGroup
  location: location
  properties: {
    schemaType: 'json'
  }
}

resource avroEventHub 'Microsoft.EventHub/namespaces/eventhubs@2022-10-01-preview' = {
  parent: avroNamespace
  name: eventHubName
  location: location
  properties: {
    messageRetentionInDays: 1
    partitionCount: 5
    status: 'Active'
  }
}

resource avroAuthorizationRule 'Microsoft.EventHub/namespaces/AuthorizationRules@2022-10-01-preview' = {
  parent: avroNamespace
  name: 'RootManageSharedAccessKey'
  location: location
  properties: {
    rights: [
      'Listen'
      'Manage'
      'Send'
    ]
  }
}

output AZURE_TENANT_ID string = tenantId
output AZURE_CLIENT_ID string = testApplicationId
output AZURE_CLIENT_SECRET string = testApplicationSecret
output SCHEMA_REGISTRY_AVRO_EVENT_HUB_NAME string = eventHubName
output SCHEMA_REGISTRY_AVRO_EVENT_HUB_CONNECTION_STRING string = listKeys(
  resourceId('Microsoft.EventHub/namespaces/authorizationRules', avroNamespaceName, 'RootManageSharedAccessKey'),
  apiVersion
).primaryConnectionString
output SCHEMA_REGISTRY_AVRO_FULLY_QUALIFIED_NAMESPACE string = schemaRegistryEndpointAvro
output SCHEMA_REGISTRY_JSON_FULLY_QUALIFIED_NAMESPACE string = schemaRegistryEndpointJson
output SCHEMA_REGISTRY_CUSTOM_FULLY_QUALIFIED_NAMESPACE string = schemaRegistryEndpointCustom
output SCHEMA_REGISTRY_GROUP string = schemaRegistryGroup
