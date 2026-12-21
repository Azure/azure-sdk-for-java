@description('Base name to append to Azure resources.')
param baseName string = resourceGroup().name

@description('The subscription id to which the application and resources belong.')
param subscriptionId string = subscription().subscriptionId

@description('The tenant id to which the application and resources belong.')
param tenantId string = subscription().tenantId

@description('The client object id to grant access to test resources.')
param testApplicationOid string

@description('The application client id used to run tests.')
param testApplicationId string

@description('The location of the resources. By default, this is the same as the resource group.')
param location string = resourceGroup().location

@description('Whether this deployment supports the safe secret standard for local authentication.')
param supportsSafeSecretStandard bool = true

param serviceBusEndpointSuffix string = '.servicebus.windows.net'

var authRuleResourceId = namespaceName_sharedAccessKey.id
var namespaceName = 'sb-java-${baseName}'
var queueName = 'queue'
var queueSessionName = 'queue-session'
var numberOfInstances = 35
var subscriptionName = 'subscription'
var subscriptionSessionName = 'subscription-session'
var serviceBusDataOwnerRoleId = '/subscriptions/${subscription().subscriptionId}/providers/Microsoft.Authorization/roleDefinitions/090c5cfd-751d-490a-894a-3ce6f1109419'
var sharedAccessKeyName = 'RootManageSharedAccessKey'
var topicName = 'topic'

resource namespace 'Microsoft.ServiceBus/namespaces@2026-01-01' = {
  name: namespaceName
  location: location
  sku: {
    name: 'Premium'
  }
  properties: {
    disableLocalAuth: supportsSafeSecretStandard
  }
}

resource namespaceName_sharedAccessKey 'Microsoft.ServiceBus/namespaces/AuthorizationRules@2026-01-01' = {
  parent: namespace
  name: sharedAccessKeyName
  properties: {
    rights: [
      'Send'
      'Listen'
      'Manage'
    ]
  }
}

resource dataOwnerRoleId_base 'Microsoft.Authorization/roleAssignments@2022-04-01' = {
  name: guid('dataOwnerRoleId${baseName}')
  properties: {
    roleDefinitionId: serviceBusDataOwnerRoleId
    principalId: testApplicationOid
  }
  dependsOn: [
    namespace
  ]
}

resource topics 'Microsoft.ServiceBus/namespaces/topics@2026-01-01' = [
  for i in range(0, numberOfInstances): {
    parent: namespace
    name: '${topicName}-${i}'
    properties: {
      maxSizeInMegabytes: 1024
      enablePartitioning: false
    }
  }
]

resource queues 'Microsoft.ServiceBus/namespaces/queues@2026-01-01' = [
  for i in range(0, numberOfInstances): {
    parent: namespace
    name: '${queueName}-${i}'
    properties: {
      maxDeliveryCount: 5
      requiresDuplicateDetection: false
      requiresSession: false
      lockDuration: 'PT15S'
    }
  }
]

// Only the async processor forwarding test uses this queue so it can assert that both messages were settled.
resource tracingForwardingQueue 'Microsoft.ServiceBus/namespaces/queues@2026-01-01' = {
  parent: namespace
  name: 'queue-tracing-forwarding'
  properties: {
    maxDeliveryCount: 5
    lockDuration: 'PT15S'
  }
}

resource parallelTracingQueue 'Microsoft.ServiceBus/namespaces/queues@2026-01-01' = {
  parent: namespace
  name: 'queue-tracing-parallel'
  properties: {
    maxDeliveryCount: 5
    lockDuration: 'PT15S'
  }
}

resource sessionQueues 'Microsoft.ServiceBus/namespaces/queues@2026-01-01' = [
  for i in range(0, numberOfInstances): {
    parent: namespace
    name: '${queueSessionName}-${i}'
    properties: {
      maxDeliveryCount: 5
      requiresSession: true
      lockDuration: 'PT15S'
    }
  }
]

resource subscriptions 'Microsoft.ServiceBus/namespaces/topics/subscriptions@2026-01-01' = [
  for i in range(0, numberOfInstances): {
    parent: topics[i]
    name: subscriptionName
    properties: {
      requiresSession: false
      maxDeliveryCount: 5
      lockDuration: 'PT15S'
    }
  }
]

resource sessionSubscriptions 'Microsoft.ServiceBus/namespaces/topics/subscriptions@2026-01-01' = [
  for i in range(0, numberOfInstances): {
    parent: topics[i]
    name: subscriptionSessionName
    properties: {
      requiresSession: true
      maxDeliveryCount: 5
      lockDuration: 'PT15S'
    }
  }
]

output AZURE_TENANT_ID string = tenantId
output AZURE_CLIENT_ID string = testApplicationId
output AZURE_SERVICEBUS_FULLY_QUALIFIED_DOMAIN_NAME string = concat(namespaceName, serviceBusEndpointSuffix)
output AZURE_SERVICEBUS_NAMESPACE_CONNECTION_STRING string = listkeys(authRuleResourceId, '2026-01-01').primaryConnectionString
output AZURE_SERVICEBUS_QUEUE_NAME string = queueName
output AZURE_SERVICEBUS_SESSION_QUEUE_NAME string = queueSessionName
output AZURE_SERVICEBUS_TOPIC_NAME string = topicName
output AZURE_SERVICEBUS_SUBSCRIPTION_NAME string = subscriptionName
output AZURE_SERVICEBUS_SESSION_SUBSCRIPTION_NAME string = subscriptionSessionName
output AZURE_SERVICEBUS_SAMPLE_QUEUE_NAME string = '${queueName}-0'
output AZURE_SERVICEBUS_SAMPLE_SESSION_QUEUE_NAME string = '${queueSessionName}-0'
output AZURE_SERVICEBUS_SAMPLE_TOPIC_NAME string = '${topicName}-0'
output AZURE_SERVICEBUS_SAMPLE_SUBSCRIPTION_NAME string = '${subscriptionName}-0'
output AZURE_SERVICEBUS_SAMPLE_SESSION_SUBSCRIPTION_NAME string = subscriptionSessionName
output AZURE_SERVICEBUS_ENDPOINT_SUFFIX string = serviceBusEndpointSuffix
