param baseName string
param configurationStores_azconfig_java_name string = 'azconfig-java'
param endpointSuffix string = '.azconfig.io'

@description('The principal to assign the role to. This is application object id.')
param testApplicationOid string

@description('sku type defined here.')
param sku string = 'Standard'
param appinsights_java_name string = 'appinsights-java'

@description('Which Azure Region to deploy the resource to. This must be a valid Azure regionId.')
param regionId string = resourceGroup().location
param eventHubName string = 'javaeventhub'

@description('The url suffix to use when creating eventhubs connection strings.')
param serviceBusEndpointSuffix string = '.servicebus.windows.net'

@description('Specifies the location in which to create the Data Collection Endpoint.')
param location string = resourceGroup().location

var roleDefinitionId = '/subscriptions/${subscription().subscriptionId}/providers/Microsoft.Authorization/roleDefinitions/5ae67dd6-50cb-40e7-96ff-dc2bfa4b606b'
var uniqueAzConfigName = '${baseName}-${configurationStores_azconfig_java_name}'
var uniqueAppInsightsName = '${baseName}-${appinsights_java_name}'
var endpointValue = 'https://${baseName}-${configurationStores_azconfig_java_name}${endpointSuffix}'
var eventHubsApiVersion = '2017-04-01'
var eventHubsDataOwnerRoleId = '/subscriptions/${subscription().subscriptionId}/providers/Microsoft.Authorization/roleDefinitions/f526a384-b230-433a-b45c-95f59c4a2dec'
var eventHubsNamespaceKeyName = 'RootManageSharedAccessKey'
var eventHubsNamespaceName = 'eventhub${baseName}'
var dcrRoleId = '/subscriptions/${subscription().subscriptionId}/providers/Microsoft.Authorization/roleDefinitions/3913510d-42f4-4e42-8a64-420c390055eb'
var dcrRoleName = 'dcrrole${baseName}'
var dataCollectionRuleName = '${baseName}-azmonitordcr'
var dataCollectionEndpointName = '${baseName}-azmonitordce'
var workspaceName = '${baseName}-azmonitorlogsws'
var additionalWorkspaceName = '${baseName}-azmonitorlogsws2'

resource uniqueAzConfig 'Microsoft.AppConfiguration/configurationStores@2019-10-01' = {
  name: uniqueAzConfigName
  location: resourceGroup().location
  sku: {
    name: sku
  }
  properties: {
    endpoint: endpointValue
  }
}

resource appConfigDataOwnerAssignment 'Microsoft.Authorization/roleAssignments@2018-09-01-preview' = {
  name: guid(resourceGroup().id)
  properties: {
    roleDefinitionId: roleDefinitionId
    principalId: testApplicationOid
  }
}

resource uniqueAppInsights 'microsoft.insights/components@2020-02-02-preview' = {
  name: uniqueAppInsightsName
  location: regionId
  properties: {
    ApplicationId: 'testappinsights'
  }
}

resource eventHubsNamespace 'Microsoft.EventHub/namespaces@2017-04-01' = {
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
    kafkaEnabled: true
  }
}

resource eventHub 'Microsoft.EventHub/namespaces/eventhubs@2017-04-01' = {
  parent: eventHubsNamespace
  name: '${eventHubName}'
  location: location
  properties: {
    messageRetentionInDays: 1
    partitionCount: 5
    status: 'Active'
  }
}

resource eventHubsAuthorizationRule 'Microsoft.EventHub/namespaces/AuthorizationRules@2017-04-01' = {
  parent: eventHubsNamespace
  name: '${eventHubsNamespaceKeyName}'
  location: location
  properties: {
    rights: [
      'Send'
      'Listen'
      'Manage'
    ]
  }
}

resource eventHubsDataOwnerAssignment 'Microsoft.Authorization/roleAssignments@2018-09-01-preview' = {
  name: guid('eventHubsDataOwnerRoleId${eventHubsNamespaceName}')
  properties: {
    roleDefinitionId: eventHubsDataOwnerRoleId
    principalId: testApplicationOid
  }
  dependsOn: [
    eventHubsNamespace
  ]
}

resource dcrRoleAssignment 'Microsoft.Authorization/roleAssignments@2018-09-01-preview' = {
  name: guid('dcrRoleId${dcrRoleName}')
  properties: {
    roleDefinitionId: dcrRoleId
    principalId: testApplicationOid
  }
  dependsOn: [
    dataCollectionRule
  ]
}

resource dataCollectionEndpoint 'Microsoft.Insights/dataCollectionEndpoints@2021-04-01' = {
  name: dataCollectionEndpointName
  location: location
  properties: {
    networkAcls: {
      publicNetworkAccess: 'Enabled'
    }
  }
}

resource dataCollectionRule 'Microsoft.Insights/dataCollectionRules@2021-09-01-preview' = {
  name: dataCollectionRuleName
  location: location
  properties: {
    dataCollectionEndpointId: dataCollectionEndpoint.id
    streamDeclarations: {
      'Custom-MyTableRawData': {
        columns: [
          {
            name: 'Time'
            type: 'datetime'
          }
          {
            name: 'Computer'
            type: 'string'
          }
          {
            name: 'AdditionalContext'
            type: 'string'
          }
        ]
      }
    }
    destinations: {
      logAnalytics: [
        {
          workspaceResourceId: workspace.id
          name: 'clv2ws1'
        }
      ]
    }
    dataFlows: [
      {
        streams: [
          'Custom-MyTableRawData'
        ]
        destinations: [
          'clv2ws1'
        ]
        transformKql: 'source | extend jsonContext = parse_json(AdditionalContext) | project TimeGenerated = Time, Computer, AdditionalContext = jsonContext, ExtendedColumn=tostring(jsonContext.CounterName)'
        outputStream: 'Custom-MyTable_CL'
      }
    ]
  }
  dependsOn: [
    workspaceTable
  ]
}

resource workspace 'microsoft.operationalinsights/workspaces@2021-12-01-preview' = {
  name: workspaceName
  location: location
  properties: {
    sku: {
      name: 'pergb2018'
    }
    retentionInDays: 30
    features: {
      enableLogAccessUsingOnlyResourcePermissions: true
    }
    workspaceCapping: {
      dailyQuotaGb: -1
    }
    publicNetworkAccessForIngestion: 'Enabled'
    publicNetworkAccessForQuery: 'Enabled'
  }
}

resource additionalWorkspace 'microsoft.operationalinsights/workspaces@2021-12-01-preview' = {
  name: additionalWorkspaceName
  location: location
  properties: {
    sku: {
      name: 'pergb2018'
    }
    retentionInDays: 30
    features: {
      enableLogAccessUsingOnlyResourcePermissions: true
    }
    workspaceCapping: {
      dailyQuotaGb: -1
    }
    publicNetworkAccessForIngestion: 'Enabled'
    publicNetworkAccessForQuery: 'Enabled'
  }
}

resource workspaceTable 'Microsoft.OperationalInsights/workspaces/tables@2021-12-01-preview' = {
  parent: workspace
  name: 'MyTable_CL'
  properties: {
    totalRetentionInDays: 30
    plan: 'Analytics'
    schema: {
      name: 'MyTable_CL'
      columns: [
        {
          name: 'TimeGenerated'
          type: 'datetime'
          description: 'The time at which the data was generated'
        }
        {
          name: 'AdditionalContext'
          type: 'dynamic'
          description: 'Additional message properties'
        }
        {
          name: 'ExtendedColumn'
          type: 'string'
          description: 'An additional column extended at ingestion time'
        }
      ]
    }
    retentionInDays: 30
  }
}

output roleDefinitionId string = roleDefinitionId
output AZURE_APPCONFIG_ENDPOINT string = endpointValue
output APPLICATIONINSIGHTS_CONNECTION_STRING string = reference(uniqueAppInsights.id, '2020-02-02-preview').ConnectionString
output AZURE_EVENTHUBS_CONNECTION_STRING string = '${listKeys(eventHubsAuthorizationRule.id,eventHubsApiVersion).primaryConnectionString};EntityPath=${eventHubName}'
output AZURE_EVENTHUBS_EVENT_HUB_NAME string = eventHubName
output AZURE_EVENTHUBS_FULLY_QUALIFIED_DOMAIN_NAME string = concat(eventHubsNamespaceName, serviceBusEndpointSuffix)
output AZURE_MONITOR_DCE string = reference(dataCollectionEndpoint.id, '2021-04-01').logsIngestion.endpoint
output AZURE_MONITOR_DCR_ID string = reference(dataCollectionRule.id, '2021-04-01').immutableId
output AZURE_MONITOR_LOGS_WORKSPACE_ID string = workspace.properties.customerId
output AZURE_MONITOR_LOGS_ADDITIONAL_WORKSPACE_ID string = additionalWorkspace.properties.customerId
output AZURE_MONITOR_LOGS_RESOURCE_ID string = workspace.id
output AZURE_MONITOR_METRICS_RESOURCE_URI_1 string = eventHubsNamespace.id
output AZURE_MONITOR_METRICS_RESOURCE_URI_2 string = uniqueAzConfig.id
