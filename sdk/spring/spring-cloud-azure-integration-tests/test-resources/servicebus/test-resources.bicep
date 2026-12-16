param tenantId string = subscription().tenantId
param testApplicationOid string
#disable-next-line no-unused-params
param subscriptionId string = subscription().subscriptionId
param baseName string = resourceGroup().name
param serviceBusEndpointSuffix string = '.servicebus.windows.net'

var azureServiceBusNamespaceName = '${baseName}-test-servicebus'
var sdkProcessorQueueName = 'sdk_processor_queue'
// Kept verbatim from the original ARM template: this is a literal string, not an expression.
var azureServiceBusDataOwnerRoleId = '/subscriptions/[parameters(\'subscriptionId\')]/providers/Microsoft.Authorization/roleDefinitions/090c5cfd-751d-490a-894a-3ce6f1109419'
var azureServiceBusNamespaceName_1 = '${baseName}-test-servicebus-1'
var azureServiceBusNamespaceName_2 = '${baseName}-test-servicebus-2'
var azureServiceBusNamespaceName_3 = '${baseName}-test-servicebus-3'
var location = resourceGroup().location

var queueNames = [
  'sdk_clients_queue'
  sdkProcessorQueueName
  'conn_string_pool_queue'
  'passwordless_pool_queue'
  'passwordless_caching_queue'
  'passwordless_default_queue'
  'errorHandler-in-0'
]
var binderNamespaceNames = [
  azureServiceBusNamespaceName_1
  azureServiceBusNamespaceName_2
  azureServiceBusNamespaceName_3
]
// namespaceIndex refers to binderNamespaceNames.
var binderQueues = [
  {
    namespaceIndex: 0
    name: 'single_binder_queue'
  }
  {
    namespaceIndex: 0
    name: 'single_binder_no_inherit_queue'
  }
  {
    namespaceIndex: 2
    name: 'single_multi_binder_queue'
  }
  {
    namespaceIndex: 2
    name: 'single_multi_binder_no_inherit_queue'
  }
]
var binderTopics = [
  {
    namespaceIndex: 0
    name: 'single_binder_topic'
  }
  {
    namespaceIndex: 0
    name: 'single_binder_no_inherit_topic'
  }
  {
    namespaceIndex: 1
    name: 'single_multi_binder_topic'
  }
  {
    namespaceIndex: 1
    name: 'single_multi_binder_no_inherit_topic'
  }
]
var queueProperties = {
  lockDuration: 'PT30S'
  maxSizeInMegabytes: 1024
  requiresDuplicateDetection: false
  requiresSession: false
  defaultMessageTimeToLive: 'P14D'
  deadLetteringOnMessageExpiration: false
  enableBatchedOperations: true
  duplicateDetectionHistoryTimeWindow: 'PT10M'
  maxDeliveryCount: 10
  status: 'Active'
  autoDeleteOnIdle: 'P10675199DT2H48M5.4775807S'
  enablePartitioning: false
  enableExpress: false
}
var sharedAccessKeyRights = [
  'Listen'
  'Manage'
  'Send'
]

resource serviceBusNamespace 'Microsoft.ServiceBus/namespaces@2022-01-01-preview' = {
  name: azureServiceBusNamespaceName
  location: location
  sku: {
    name: 'Standard'
    tier: 'Standard'
  }
  properties: {
    minimumTlsVersion: '1.2'
    publicNetworkAccess: 'Enabled'
    disableLocalAuth: false
    zoneRedundant: false
  }
}

resource rootManageSharedAccessKey 'Microsoft.ServiceBus/namespaces/authorizationRules@2022-01-01-preview' = {
  parent: serviceBusNamespace
  name: 'RootManageSharedAccessKey'
  properties: {
    rights: sharedAccessKeyRights
  }
}

resource queues 'Microsoft.ServiceBus/namespaces/queues@2022-01-01-preview' = [
  for name in queueNames: {
    parent: serviceBusNamespace
    name: name
    properties: union({ maxMessageSizeInKilobytes: 256 }, queueProperties)
  }
]

resource serviceBusDataOwnerRoleAssignment 'Microsoft.Authorization/roleAssignments@2020-10-01-preview' = {
  name: guid('${azureServiceBusDataOwnerRoleId}${baseName}')
  properties: {
    roleDefinitionId: azureServiceBusDataOwnerRoleId
    principalId: testApplicationOid
  }
}

resource binderNamespaces 'Microsoft.ServiceBus/namespaces@2018-01-01-preview' = [
  for name in binderNamespaceNames: {
    name: name
    location: location
    sku: {
      name: 'Standard'
      tier: 'Standard'
    }
    properties: {
      zoneRedundant: false
    }
  }
]

resource binderNamespaceRoleAssignments 'Microsoft.Authorization/roleAssignments@2020-10-01-preview' = [
  for (name, i) in binderNamespaceNames: {
    name: guid('${azureServiceBusDataOwnerRoleId}${name}')
    scope: binderNamespaces[i]
    properties: {
      roleDefinitionId: azureServiceBusDataOwnerRoleId
      principalId: testApplicationOid
    }
  }
]

resource binderNamespaceRootManageSharedAccessKeys 'Microsoft.ServiceBus/namespaces/authorizationRules@2017-04-01' = [
  for (name, i) in binderNamespaceNames: {
    parent: binderNamespaces[i]
    name: 'RootManageSharedAccessKey'
    properties: {
      rights: sharedAccessKeyRights
    }
  }
]

resource binderQueueResources 'Microsoft.ServiceBus/namespaces/queues@2017-04-01' = [
  for queue in binderQueues: {
    parent: binderNamespaces[queue.namespaceIndex]
    name: queue.name
    properties: queueProperties
  }
]

resource binderTopicResources 'Microsoft.ServiceBus/namespaces/topics@2017-04-01' = [
  for topic in binderTopics: {
    parent: binderNamespaces[topic.namespaceIndex]
    name: topic.name
    properties: {
      defaultMessageTimeToLive: 'P14D'
      maxSizeInMegabytes: 1024
      requiresDuplicateDetection: false
      duplicateDetectionHistoryTimeWindow: 'PT10M'
      enableBatchedOperations: true
      status: 'Active'
      supportOrdering: true
      autoDeleteOnIdle: 'P10675199DT2H48M5.4775807S'
      enablePartitioning: false
      enableExpress: false
    }
  }
]

resource binderTopicSubscriptions 'Microsoft.ServiceBus/namespaces/topics/subscriptions@2018-01-01-preview' = [
  for (topic, i) in binderTopics: {
    parent: binderTopicResources[i]
    name: 'topicSub'
    properties: {
      lockDuration: 'PT30S'
      requiresSession: false
      defaultMessageTimeToLive: 'P14D'
      deadLetteringOnMessageExpiration: false
      deadLetteringOnFilterEvaluationExceptions: false
      maxDeliveryCount: 1
      status: 'Active'
      enableBatchedOperations: true
      autoDeleteOnIdle: 'P14D'
    }
  }
]

output AZURE_SPRING_TENANT_ID string = tenantId
output AZURE_SERVICE_BUS_JMS_CONNECTION_STRING string = rootManageSharedAccessKey.listKeys().primaryConnectionString
output AZURE_SERVICE_BUS_NAMESPACE string = azureServiceBusNamespaceName
output AZURE_SERVICE_BUS_ENTITY_NAME string = 'sdk_clients_queue'
output AZURE_SERVICE_BUS_PROCESSOR_QUEUE_NAME string = sdkProcessorQueueName
output AZURE_SERVICE_BUS_ENTITY_TYPE string = 'queue'
output AZURE_SERVICE_BUS_NAMESPACE1 string = azureServiceBusNamespaceName_1
output AZURE_SERVICE_BUS_NAMESPACE2 string = azureServiceBusNamespaceName_2
output AZURE_SERVICE_BUS_NAMESPACE3 string = azureServiceBusNamespaceName_3
output AZURE_SERVICE_BUS_DOMAIN_NAME string = substring(serviceBusEndpointSuffix, 1)
