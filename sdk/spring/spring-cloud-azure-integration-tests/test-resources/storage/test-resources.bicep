param tenantId string = subscription().tenantId
param testApplicationOid string
#disable-next-line no-unused-params
param subscriptionId string = subscription().subscriptionId
param baseName string = resourceGroup().name

var storageAccountsName = substring(uniqueString(baseName), 0, 11)
// Kept verbatim from the original ARM template: these are literal strings, not expressions.
var azureStorageBlobDataOwnerRoleId = '/subscriptions/[parameters(\'subscriptionId\')]/providers/Microsoft.Authorization/roleDefinitions/b7e6dc6d-f1e8-4753-8033-0f276bb0955b'
var azureStorageQueueDataContributorRoleId = '/subscriptions/[parameters(\'subscriptionId\')]/providers/Microsoft.Authorization/roleDefinitions/974c5e8b-45b9-4653-ba55-5f855dd0fb88'
var location = resourceGroup().location
var blobContainerNames = [
  'processorcontainer'
  'blobcontainer'
  'test-eventhub-message'
  'test-eventhub-batch'
  'test-eventhub-manual'
  'test-eventhub-record'
  'test-eventhub-sync'
  'test-eventhub-health'
]
var corsProperties = {
  cors: {
    corsRules: []
  }
}

resource storageAccount 'Microsoft.Storage/storageAccounts@2022-05-01' = {
  name: storageAccountsName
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

resource storageQueueDataContributorRoleAssignment 'Microsoft.Authorization/roleAssignments@2020-10-01-preview' = {
  name: guid('${azureStorageQueueDataContributorRoleId}${storageAccountsName}')
  scope: storageAccount
  properties: {
    roleDefinitionId: azureStorageQueueDataContributorRoleId
    principalId: testApplicationOid
  }
}

resource storageBlobDataOwnerRoleAssignment 'Microsoft.Authorization/roleAssignments@2020-10-01-preview' = {
  name: guid('${azureStorageBlobDataOwnerRoleId}${storageAccountsName}')
  scope: storageAccount
  properties: {
    roleDefinitionId: azureStorageBlobDataOwnerRoleId
    principalId: testApplicationOid
  }
}

resource blobServices 'Microsoft.Storage/storageAccounts/blobServices@2019-06-01' = {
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

resource fileServices 'Microsoft.Storage/storageAccounts/fileServices@2019-06-01' = {
  parent: storageAccount
  name: 'default'
  properties: corsProperties
}

resource queueServices 'Microsoft.Storage/storageAccounts/queueServices@2019-06-01' = {
  parent: storageAccount
  name: 'default'
  properties: corsProperties
}

resource tableServices 'Microsoft.Storage/storageAccounts/tableServices@2019-06-01' = {
  parent: storageAccount
  name: 'default'
  properties: corsProperties
}

resource blobContainers 'Microsoft.Storage/storageAccounts/blobServices/containers@2019-06-01' = [
  for name in blobContainerNames: {
    parent: blobServices
    name: name
    properties: {
      publicAccess: 'None'
    }
  }
]

resource fileShare 'Microsoft.Storage/storageAccounts/fileServices/shares@2021-09-01' = {
  parent: fileServices
  name: 'fileshare'
  properties: {
    accessTier: 'TransactionOptimized'
    shareQuota: 5120
    enabledProtocols: 'SMB'
  }
}

output AZURE_SPRING_TENANT_ID string = tenantId
output AZURE_STORAGE_ACCOUNT_NAME string = storageAccountsName
output AZURE_STORAGE_CONTAINER_NAME_FOR_EVENTHUB string = 'processorcontainer'
output AZURE_STORAGE_CONTAINER_NAME_FOR_BLOB string = 'blobcontainer'
output AZURE_STORAGE_CONTAINER_NAME_FOR_FILE string = 'fileshare'
output AZURE_STORAGE_ACCOUNT_KEY string = storageAccount.listKeys('2019-06-01').keys[0].value
output AZURE_STORAGE_BLOB_ENDPOINT string = reference(storageAccount.id, '2019-06-01').primaryEndpoints.blob
output AZURE_STORAGE_QUEUE_NAME string = 'test'
