param tenantId string = subscription().tenantId
param testApplicationOid string
param baseName string = resourceGroup().name

var azureDatabaseAccountsName = '${baseName}-cosmos-dummy'
var azureCosmosSpringDataDatabaseName = 'TestSpringDummyData'
var azureCosmosRoleId = resourceId(
  'Microsoft.DocumentDB/databaseAccounts/sqlRoleDefinitions',
  azureDatabaseAccountsName,
  '00000000-0000-0000-0000-000000000002'
)
var location = resourceGroup().location
var usersContainerResource = {
  id: 'Users'
  indexingPolicy: {
    indexingMode: 'consistent'
    automatic: true
    includedPaths: [
      {
        path: '/*'
      }
    ]
    excludedPaths: [
      {
        path: '/"_etag"/?'
      }
    ]
  }
  partitionKey: {
    paths: [
      '/id'
    ]
    kind: 'Hash'
  }
  uniqueKeyPolicy: {
    uniqueKeys: []
  }
  conflictResolutionPolicy: {
    mode: 'LastWriterWins'
    conflictResolutionPath: '/_ts'
  }
}

resource databaseAccount 'Microsoft.DocumentDB/databaseAccounts@2022-02-15-preview' = {
  name: azureDatabaseAccountsName
  location: location
  tags: {
    defaultExperience: 'Core (SQL)'
    'hidden-cosmos-mmspecial': ''
  }
  kind: 'GlobalDocumentDB'
  identity: {
    type: 'None'
  }
  properties: {
    publicNetworkAccess: 'Enabled'
    enableAutomaticFailover: false
    enableMultipleWriteLocations: false
    isVirtualNetworkFilterEnabled: false
    virtualNetworkRules: []
    disableKeyBasedMetadataWriteAccess: false
    enableFreeTier: false
    enableAnalyticalStorage: false
    analyticalStorageConfiguration: {
      schemaType: 'WellDefined'
    }
    databaseAccountOfferType: 'Standard'
    defaultIdentity: 'FirstPartyIdentity'
    networkAclBypass: 'None'
    disableLocalAuth: false
    consistencyPolicy: {
      defaultConsistencyLevel: 'Session'
      maxIntervalInSeconds: 5
      maxStalenessPrefix: 100
    }
    locations: [
      {
        locationName: location
        failoverPriority: 0
        isZoneRedundant: false
      }
    ]
    cors: []
    capabilities: []
    ipRules: []
    backupPolicy: {
      type: 'Periodic'
      periodicModeProperties: {
        backupIntervalInMinutes: 240
        backupRetentionIntervalInHours: 8
        backupStorageRedundancy: 'Geo'
      }
    }
    networkAclBypassResourceIds: []
    diagnosticLogSettings: {
      enableFullTextQuery: 'None'
    }
  }
}

resource testDatabase 'Microsoft.DocumentDB/databaseAccounts/sqlDatabases@2022-02-15-preview' = {
  parent: databaseAccount
  name: 'TestDB'
  properties: {
    resource: {
      id: 'TestDB'
    }
  }
}

resource springDataDatabase 'Microsoft.DocumentDB/databaseAccounts/sqlDatabases@2022-02-15-preview' = {
  parent: databaseAccount
  name: azureCosmosSpringDataDatabaseName
  properties: {
    resource: {
      id: 'TestSpringDummyData'
    }
  }
}

resource testDatabaseUsers 'Microsoft.DocumentDB/databaseAccounts/sqlDatabases/containers@2022-02-15-preview' = {
  parent: testDatabase
  name: 'Users'
  properties: {
    resource: usersContainerResource
  }
}

resource springDataDatabaseUsers 'Microsoft.DocumentDB/databaseAccounts/sqlDatabases/containers@2022-02-15-preview' = {
  parent: springDataDatabase
  name: 'Users'
  properties: {
    resource: usersContainerResource
  }
}

resource sqlRoleAssignment 'Microsoft.DocumentDB/databaseAccounts/sqlRoleAssignments@2021-05-15' = {
  parent: databaseAccount
  name: guid(baseName)
  properties: {
    principalId: testApplicationOid
    roleDefinitionId: azureCosmosRoleId
    scope: databaseAccount.id
  }
}

output AZURE_SPRING_TENANT_ID string = tenantId
output AZURE_COSMOS_DUMMY_ENDPOINT string = databaseAccount.properties.documentEndpoint
output AZURE_COSMOS_DUMMY_SPRING_DATA_DATABASE string = azureCosmosSpringDataDatabaseName
