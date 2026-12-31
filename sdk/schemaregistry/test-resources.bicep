@description('The base resource name.')
param baseName string = resourceGroup().name
param eventHubName string = 'javaeventhub'

@description('The client OID to grant access to test resources.')
param testApplicationOid string

@description('The location of the resource. By default, this is the same as the resource group.')
param location string = resourceGroup().location

@description('Number of partitions in the event hub')
param partitionsCount int = 5

@description('Number of days a message will be retained for in the event hub')
param retentionTimeInDays int = 1

var apiVersion = '2026-01-01'
var avroNamespaceName = '${baseName}-avro'
var customNamespaceName = '${baseName}-custom'
var jsonNamespaceName = '${baseName}-json'
var schemaRegistryEndpointAvro = 'https://${avroNamespaceName}.servicebus.windows.net'
var schemaRegistryEndpointCustom = 'https://${customNamespaceName}.servicebus.windows.net'
var schemaRegistryEndpointJson = 'https://${jsonNamespaceName}.servicebus.windows.net'
var schemaRegistryGroup = 'azsdk_java_group'
var schemaRegistryContributorRoleId = subscriptionResourceId('Microsoft.Authorization/roleDefinitions', '5dffeca3-4936-4216-b2bc-10343a5abb25')

resource schemaRegistryContributor 'Microsoft.Authorization/roleAssignments@2022-04-01' = {
  name: guid(resourceGroup().id, testApplicationOid, schemaRegistryContributorRoleId)
  properties: {
    roleDefinitionId: schemaRegistryContributorRoleId
    principalId: testApplicationOid
  }
}

resource avroNamespace 'Microsoft.EventHub/namespaces@2026-01-01' = {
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

resource customNamespace 'Microsoft.EventHub/namespaces@2026-01-01' = {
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

resource jsonNamespace 'Microsoft.EventHub/namespaces@2026-01-01' = {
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

resource avroSchemaGroup 'Microsoft.EventHub/namespaces/schemagroups@2026-01-01' = {
  parent: avroNamespace
  name: schemaRegistryGroup
  properties: {
    schemaType: 'avro'
  }
}

resource customSchemaGroup 'Microsoft.EventHub/namespaces/schemagroups@2026-01-01' = {
  parent: customNamespace
  name: schemaRegistryGroup
  properties: {
    schemaType: 'custom'
  }
}

resource jsonSchemaGroup 'Microsoft.EventHub/namespaces/schemagroups@2026-01-01' = {
  parent: jsonNamespace
  name: schemaRegistryGroup
  properties: {
    schemaType: 'json'
  }
}

resource avroEventHub 'Microsoft.EventHub/namespaces/eventhubs@2026-01-01' = {
  parent: avroNamespace
  name: eventHubName
  properties: {
    messageRetentionInDays: 1
    partitionCount: 5
    status: 'Active'
  }
}

resource avroAuthorizationRule 'Microsoft.EventHub/namespaces/AuthorizationRules@2026-01-01' = {
  parent: avroNamespace
  name: 'RootManageSharedAccessKey'
  properties: {
    rights: [
      'Listen'
      'Manage'
      'Send'
    ]
  }
}

output SCHEMA_REGISTRY_AVRO_EVENT_HUB_NAME string = eventHubName
output SCHEMA_REGISTRY_AVRO_EVENT_HUB_CONNECTION_STRING string = listKeys(
  resourceId('Microsoft.EventHub/namespaces/authorizationRules', avroNamespaceName, 'RootManageSharedAccessKey'),
  apiVersion
).primaryConnectionString
output SCHEMA_REGISTRY_AVRO_FULLY_QUALIFIED_NAMESPACE string = schemaRegistryEndpointAvro
output SCHEMA_REGISTRY_JSON_FULLY_QUALIFIED_NAMESPACE string = schemaRegistryEndpointJson
output SCHEMA_REGISTRY_CUSTOM_FULLY_QUALIFIED_NAMESPACE string = schemaRegistryEndpointCustom
output SCHEMA_REGISTRY_GROUP string = schemaRegistryGroup
