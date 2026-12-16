param baseName string

@description('The tenant id to which the application and resources belong.')
param tenantId string = '72f988bf-86f1-41af-91ab-2d7cd011db47'

@description('The client id of the service principal used to run tests.')
param testApplicationId string

@description('This is the object id of the service principal used to run tests.')
param testApplicationOid string

var namespaceName = '${baseName}-2'
var topicName = 'testtopic1'
var subscriptionName = 'testsubscription1'
var apiVersion = '2022-06-15'
var eventGridTopicName = '${baseName}topic'
var cloudeventTopicName = '${baseName}cloudevent-topic'
var cloudeventDomainName = '${baseName}cloudevent-domain'
var customeventTopicName = '${baseName}customevent-topic'
var partnerRegistrationName = '${baseName}partner-registration'
var partnerConfigurationName = 'default'
var partnerNamespaceName = '${baseName}partner-namespace'
var partnerChannelName = '${baseName}partner-channel'
var partnerTopicName = '${baseName}partner-topic'
var eventGridDataSenderRoleId = 'd5a91429-5739-47e2-a06b-3470a27159e7'
var eventGridDataContributorRoleId = '1d8c3fe3-8864-474b-8749-01e3783e8157'

resource namespace 'Microsoft.EventGrid/namespaces@2024-06-01-preview' = {
  name: namespaceName
  location: resourceGroup().location
  sku: {
    name: 'Standard'
    capacity: 1
  }
  properties: {
    isZoneRedundant: true
    publicNetworkAccess: 'Enabled'
  }
}

resource namespaceName_topic 'Microsoft.EventGrid/namespaces/topics@2024-06-01-preview' = {
  parent: namespace
  name: '${topicName}'
  properties: {
    publisherType: 'Custom'
    inputSchema: 'CloudEventSchemaV1_0'
    eventRetentionInDays: 1
  }
}

resource namespaceName_topicName_subscription 'Microsoft.EventGrid/namespaces/topics/eventSubscriptions@2024-06-01-preview' = {
  parent: namespaceName_topic
  name: subscriptionName
  properties: {
    deliveryConfiguration: {
      deliveryMode: 'Queue'
      queue: {
        receiveLockDurationInSeconds: 60
        maxDeliveryCount: 10
        eventTimeToLive: 'P1D'
      }
    }
    eventDeliverySchema: 'CloudEventSchemaV1_0'
    filtersConfiguration: {
      includedEventTypes: []
    }
  }
}

resource eventGridTopic 'Microsoft.EventGrid/topics@2022-06-15' = {
  name: eventGridTopicName
  location: resourceGroup().location
}

resource cloudeventTopic 'Microsoft.EventGrid/topics@2022-06-15' = {
  name: cloudeventTopicName
  location: resourceGroup().location
  properties: {
    inputSchema: 'CloudEventSchemaV1_0'
  }
}

resource cloudeventDomain 'Microsoft.EventGrid/domains@2022-06-15' = {
  name: cloudeventDomainName
  location: resourceGroup().location
  properties: {
    inputSchema: 'CloudEventSchemaV1_0'
  }
}

resource customeventTopic 'Microsoft.EventGrid/topics@2022-06-15' = {
  name: customeventTopicName
  location: resourceGroup().location
  properties: {
    inputSchema: 'CustomEventSchema'
    inputSchemaMapping: {
      inputSchemaMappingType: 'Json'
      properties: {
        dataVersion: {
          defaultValue: 'default'
          sourceField: 'dataVersion'
        }
        eventTime: {
          sourceField: 'time'
        }
        eventType: {
          defaultValue: 'default'
          sourceField: 'type'
        }
        id: {
          sourceField: 'id'
        }
        subject: {
          defaultValue: 'default'
          sourceField: 'subject'
        }
        topic: {
          sourceField: 'topic'
        }
      }
    }
  }
}

resource partnerRegistration 'Microsoft.EventGrid/partnerRegistrations@2022-06-15' = {
  name: partnerRegistrationName
  location: 'global'
}

resource partnerConfiguration 'Microsoft.EventGrid/partnerConfigurations@2022-06-15' = {
  name: partnerConfigurationName
  location: 'global'
  properties: {
    partnerAuthorization: {
      authorizedPartnersList: [
        {
          partnerRegistrationImmutableId: partnerRegistration.properties.partnerRegistrationImmutableId
        }
      ]
    }
  }
}

resource partnerNamespace 'Microsoft.EventGrid/partnerNamespaces@2022-06-15' = {
  name: partnerNamespaceName
  location: resourceGroup().location
  properties: {
    partnerRegistrationFullyQualifiedId: partnerRegistration.id
    partnerTopicRoutingMode: 'ChannelNameHeader'
  }
  dependsOn: [
    partnerConfiguration
  ]
}

resource partnerNamespaceName_partnerChannel 'Microsoft.EventGrid/partnerNamespaces/channels@2022-06-15' = {
  parent: partnerNamespace
  name: '${partnerChannelName}'
  properties: {
    channelType: 'PartnerTopic'
    partnerTopicInfo: {
      azureSubscriptionId: subscription().subscriptionId
      name: partnerTopicName
      resourceGroupName: resourceGroup().name
      source: 'customSource'
    }
  }
}

resource id_testApplicationOid_eventGridDataSenderRoleId 'Microsoft.Authorization/roleAssignments@2019-04-01-preview' = {
  name: guid(resourceGroup().id, testApplicationOid, eventGridDataSenderRoleId)
  properties: {
    roleDefinitionId: resourceId('Microsoft.Authorization/roleDefinitions', eventGridDataSenderRoleId)
    principalId: testApplicationOid
    scope: resourceGroup().id
  }
}

resource id_testApplicationOid_eventGridDataContributorRoleId 'Microsoft.Authorization/roleAssignments@2019-04-01-preview' = {
  name: guid(resourceGroup().id, testApplicationOid, eventGridDataContributorRoleId)
  properties: {
    roleDefinitionId: resourceId('Microsoft.Authorization/roleDefinitions', eventGridDataContributorRoleId)
    principalId: testApplicationOid
    scope: resourceGroup().id
  }
}

output AZURE_TENANT_ID string = tenantId
output AZURE_CLIENT_ID string = testApplicationId
output AZURE_EVENTGRID_EVENT_ENDPOINT string = eventGridTopic.properties.endpoint
output AZURE_EVENTGRID_EVENT_KEY string = listKeys(eventGridTopic.id, apiVersion).key1
output AZURE_EVENTGRID_CLOUDEVENT_ENDPOINT string = cloudeventTopic.properties.endpoint
output AZURE_EVENTGRID_CLOUDEVENT_KEY string = listKeys(cloudeventTopic.id, apiVersion).key1
output AZURE_EVENTGRID_CLOUDEVENT_DOMAIN_ENDPOINT string = cloudeventDomain.properties.endpoint
output AZURE_EVENTGRID_CLOUDEVENT_DOMAIN_KEY string = listKeys(cloudeventDomain.id, apiVersion).key1
output AZURE_EVENTGRID_CUSTOM_ENDPOINT string = customeventTopic.properties.endpoint
output AZURE_EVENTGRID_CUSTOM_KEY string = listKeys(customeventTopic.id, apiVersion).key1
output EVENTGRID_PARTNER_NAMESPACE_TOPIC_ENDPOINT string = partnerNamespace.properties.endpoint
output EVENTGRID_PARTNER_NAMESPACE_TOPIC_KEY string = listKeys(partnerNamespace.id, apiVersion).key1
output EVENTGRID_PARTNER_CHANNEL_NAME string = partnerChannelName
output EVENTGRID_KEY string = listKeys(namespace.id, '2024-06-01-preview').key1
output EVENTGRID_ENDPOINT string = 'https://${reference(namespace.id,'2024-06-01-preview').topicsConfiguration.hostname}'
output EVENTGRID_TOPIC_NAME string = topicName
output EVENTGRID_EVENT_SUBSCRIPTION_NAME string = subscriptionName
