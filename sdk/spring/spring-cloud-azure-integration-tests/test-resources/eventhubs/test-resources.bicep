param baseName string = resourceGroup().name
param storageNamePrefix string = substring(uniqueString(baseName), 0, 11)
param tenantId string = subscription().tenantId
param testApplicationOid string
#disable-next-line no-unused-params
param subscriptionId string = subscription().subscriptionId

var eventHubsNamespaceName = '${baseName}-test-eventhubs'
var storageAccountName = substring(toLower('${storageNamePrefix}${uniqueString(resourceGroup().id)}'), 0, 24)
// Kept verbatim from the original ARM template: these are literal strings, not expressions.
var azureEventHubsDataOwnerRoleId = '/subscriptions/[parameters(\'subscriptionId\')]/providers/Microsoft.Authorization/roleDefinitions/f526a384-b230-433a-b45c-95f59c4a2dec'
var azureStorageBlobDataOwnerRoleId = '/subscriptions/[parameters(\'subscriptionId\')]/providers/Microsoft.Authorization/roleDefinitions/b7e6dc6d-f1e8-4753-8033-0f276bb0955b'
var location = resourceGroup().location
var eventHubProperties = {
  messageRetentionInDays: 1
  partitionCount: 1
  status: 'Active'
}
// Event hubs are split by the API version used in the original template.
var eventHubNames = [
  'processoreventhub'
  'connnection-string-auth'
  'errorhandler-in-0'
]
var binderEventHubNames = [
  'test-eventhub-message'
  'test-eventhub-batch'
  'test-eventhub-manual'
  'test-eventhub-record'
  'test-eventhub-sync'
  'test-eventhub-health'
]
var checkpointContainerNames = [
  'test-eventhub-batch'
  'test-eventhub-message'
  'test-eventhub-manual'
  'test-eventhub-record'
  'test-eventhub-sync'
]

resource eventHubsNamespace 'Microsoft.EventHub/namespaces@2026-01-01' = {
  name: eventHubsNamespaceName
  location: location
  sku: {
    name: 'Standard'
    tier: 'Standard'
    capacity: 12
  }
  properties: {
    zoneRedundant: false
    isAutoInflateEnabled: false
    maximumThroughputUnits: 0
    kafkaEnabled: true
  }
}

resource eventHubsDataOwnerRoleAssignment 'Microsoft.Authorization/roleAssignments@2022-04-01' = {
  name: guid('${azureEventHubsDataOwnerRoleId}${baseName}')
  properties: {
    roleDefinitionId: azureEventHubsDataOwnerRoleId
    principalId: testApplicationOid
  }
}

resource rootManageSharedAccessKey 'Microsoft.EventHub/namespaces/authorizationRules@2026-01-01' = {
  parent: eventHubsNamespace
  name: 'RootManageSharedAccessKey'
  properties: {
    rights: [
      'Listen'
      'Manage'
      'Send'
    ]
  }
}

resource eventHubs 'Microsoft.EventHub/namespaces/eventhubs@2026-01-01' = [
  for name in eventHubNames: {
    parent: eventHubsNamespace
    name: name
    properties: eventHubProperties
  }
]

resource eventHubConsumerGroups 'Microsoft.EventHub/namespaces/eventhubs/consumergroups@2026-01-01' = [
  for (name, i) in eventHubNames: {
    parent: eventHubs[i]
    name: '$Default'
    properties: {}
  }
]

resource binderEventHubs 'Microsoft.EventHub/namespaces/eventhubs@2026-01-01' = [
  for name in binderEventHubNames: {
    parent: eventHubsNamespace
    name: name
    properties: eventHubProperties
  }
]

resource binderEventHubConsumerGroups 'Microsoft.EventHub/namespaces/eventhubs/consumergroups@2026-01-01' = [
  for (name, i) in binderEventHubNames: {
    parent: binderEventHubs[i]
    name: '$Default'
    properties: {}
  }
]

resource networkRuleSet 'Microsoft.EventHub/namespaces/networkRuleSets@2026-01-01' = {
  parent: eventHubsNamespace
  name: 'default'
  properties: {
    // The original 2018-01-01-preview template used 'Deny' with no rules, which that API treated as allow-all.
    // Newer APIs reject that combination (InvalidNetworkRuleSetUpdate), so 'Allow' keeps the same public access.
    defaultAction: 'Allow'
    virtualNetworkRules: []
    ipRules: []
  }
}

resource storageAccount 'Microsoft.Storage/storageAccounts@2026-09-01' = {
  name: storageAccountName
  location: location
  sku: {
    name: 'Standard_RAGRS'
  }
  kind: 'StorageV2'
  properties: {
    networkAcls: {
      bypass: 'AzureServices'
      virtualNetworkRules: []
      ipRules: []
      defaultAction: 'Allow'
    }
    supportsHttpsTrafficOnly: true
    encryption: {
      services: {
        file: {
          keyType: 'Account'
          enabled: true
        }
        blob: {
          keyType: 'Account'
          enabled: true
        }
      }
      keySource: 'Microsoft.Storage'
    }
    accessTier: 'Hot'
    minimumTlsVersion: 'TLS1_2'
  }
}

resource blobServices 'Microsoft.Storage/storageAccounts/blobServices@2026-09-01' = {
  parent: storageAccount
  name: 'default'
  properties: {
    cors: {
      corsRules: []
    }
    deleteRetentionPolicy: {
      enabled: false
    }
  }
}

resource fileServices 'Microsoft.Storage/storageAccounts/fileServices@2026-09-01' = {
  parent: storageAccount
  name: 'default'
  properties: {
    cors: {
      corsRules: []
    }
  }
}

resource storageBlobDataOwnerRoleAssignment 'Microsoft.Authorization/roleAssignments@2022-04-01' = {
  name: guid('${azureStorageBlobDataOwnerRoleId}${storageAccountName}')
  scope: storageAccount
  properties: {
    roleDefinitionId: azureStorageBlobDataOwnerRoleId
    principalId: testApplicationOid
  }
}

resource checkpointContainers 'Microsoft.Storage/storageAccounts/blobServices/containers@2026-09-01' = [
  for name in checkpointContainerNames: {
    parent: blobServices
    name: name
    properties: {
      publicAccess: 'None'
    }
  }
]

output AZURE_SPRING_TENANT_ID string = tenantId
output AZURE_EVENTHUBS_NAMESPACE string = eventHubsNamespaceName
output AZURE_EVENT_HUB_NAME string = 'processoreventhub'
output AZURE_EVENTHUB_NAME_FOR_BINDER_BATCH string = 'test-eventhub-batch'
output AZURE_EVENTHUB_NAME_FOR_BINDER_MESSAGE string = 'test-eventhub-message'
output AZURE_EVENTHUB_NAME_FOR_BINDER_MANUAL string = 'test-eventhub-manual'
output AZURE_EVENTHUB_NAME_FOR_BINDER_RECORD string = 'test-eventhub-record'
output AZURE_EVENTHUB_NAME_FOR_BINDER_SYNC string = 'test-eventhub-sync'
output AZURE_EVENT_HUBS_CONNECTION_STRING string = rootManageSharedAccessKey.listKeys().primaryConnectionString
