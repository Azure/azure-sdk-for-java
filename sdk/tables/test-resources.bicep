param baseName string

@allowed([
  'storage'
  'cosmos'
])
param endpointType string = 'cosmos'

@description('The client OID to grant access to test resources.')
param testApplicationOid string

var storageMgmtApiVersion = '2026-09-01'
var blobDataContributorRoleId = '/subscriptions/${subscription().subscriptionId}/providers/Microsoft.Authorization/roleDefinitions/0a9a7e1f-b9d0-4cc4-a60d-0319b160aaa3'
var location = resourceGroup().location
var primaryAccountName = '${baseName}prim'
var encryption = {
  services: {
    file: {
      enabled: true
    }
    blob: {
      enabled: true
    }
  }
  keySource: 'Microsoft.Storage'
}
var networkAcls = {
  bypass: 'AzureServices'
  virtualNetworkRules: []
  ipRules: []
  defaultAction: 'Allow'
}
var customCosmosRoleName = 'Azure Cosmos DB SDK role for Table Data Plane'
var customCosmosRoleActions = [
  'Microsoft.DocumentDB/databaseAccounts/readMetadata'
  'Microsoft.DocumentDB/databaseAccounts/tables/*'
  'Microsoft.DocumentDB/databaseAccounts/tables/containers/*'
  'Microsoft.DocumentDB/databaseAccounts/tables/containers/entities/*'
  'Microsoft.DocumentDB/databaseAccounts/throughputSettings/read'
]

resource tableDataContributorRoleId_id 'Microsoft.Authorization/roleAssignments@2022-04-01' = if (endpointType == 'storage') {
  name: guid('tableDataContributorRoleId${resourceGroup().id}')
  properties: {
    roleDefinitionId: blobDataContributorRoleId
    principalId: testApplicationOid
  }
}

resource primaryAccount 'Microsoft.Storage/storageAccounts@2026-09-01' = if (endpointType == 'storage') {
  name: primaryAccountName
  location: location
  sku: {
    name: 'Standard_RAGRS'
    tier: 'Standard'
  }
  kind: 'StorageV2'
  properties: {
    networkAcls: networkAcls
    supportsHttpsTrafficOnly: true
    encryption: encryption
    accessTier: 'Cool'
    minimumTlsVersion: 'TLS1_2'
  }
}

// Existing provisioned-throughput Cosmos test accounts cannot be converted to serverless. For local resources, run
// Remove-TestResources.ps1 tables -Force, wait for the resource group deletion to complete, then run
// New-TestResources.ps1 tables before redeploying this template.
resource Microsoft_DocumentDB_databaseAccounts_primaryAccount 'Microsoft.DocumentDB/databaseAccounts@2026-07-15' = if (endpointType == 'cosmos') {
  name: primaryAccountName
  location: location
  tags: {
    defaultExperience: 'Azure Table'
    'hidden-cosmos-mmspecial': ''
    CosmosAccountType: 'Non-Production'
  }
  kind: 'GlobalDocumentDB'
  properties: {
    publicNetworkAccess: 'Enabled'
    enableAutomaticFailover: false
    enableMultipleWriteLocations: false
    isVirtualNetworkFilterEnabled: false
    virtualNetworkRules: []
    disableKeyBasedMetadataWriteAccess: false
    enableFreeTier: false
    enableAnalyticalStorage: false
    databaseAccountOfferType: 'Standard'
    consistencyPolicy: {
      defaultConsistencyLevel: 'BoundedStaleness'
      maxIntervalInSeconds: 86400
      maxStalenessPrefix: 1000000
    }
    locations: [
      {
        locationName: location
        provisioningState: 'Succeeded'
        failoverPriority: 0
        isZoneRedundant: false
      }
    ]
    capabilities: [
      {
        name: 'EnableTable'
      }
    ]
    capacityMode: 'Serverless'
    ipRules: []
  }
}

resource primaryAccountName_customCosmosRole 'Microsoft.DocumentDB/databaseAccounts/tableRoleDefinitions@2026-07-15' = if (endpointType == 'cosmos') {
  parent: Microsoft_DocumentDB_databaseAccounts_primaryAccount
  name: '${guid(customCosmosRoleName)}'
  properties: {
    roleName: customCosmosRoleName
    permissions: [
      {
        dataActions: customCosmosRoleActions
      }
    ]
    assignableScopes: [
      '/subscriptions/${subscription().subscriptionId}/resourceGroups/${resourceGroup().name}/providers/Microsoft.DocumentDB/databaseAccounts/${primaryAccountName}'
    ]
  }
}

resource Microsoft_DocumentDB_databaseAccounts_tableRoleAssignments_primaryAccountName_customCosmosRole 'Microsoft.DocumentDB/databaseAccounts/tableRoleAssignments@2026-07-15' = if (endpointType == 'cosmos') {
  parent: Microsoft_DocumentDB_databaseAccounts_primaryAccount
  name: '${guid(customCosmosRoleName)}'
  properties: {
    scope: '/subscriptions/${subscription().subscriptionId}/resourceGroups/${resourceGroup().name}/providers/Microsoft.DocumentDB/databaseAccounts/${primaryAccountName}'
    roleDefinitionId: primaryAccountName_customCosmosRole.id
    principalId: testApplicationOid
  }
}

output TABLES_CONNECTION_STRING string = ((endpointType == 'storage')
  ? 'DefaultEndpointsProtocol=https;AccountName=${primaryAccountName};AccountKey=${listKeys(primaryAccount.id,storageMgmtApiVersion).keys[0].value};EndpointSuffix=core.windows.net/;'
  : 'DefaultEndpointsProtocol=https;AccountName=${primaryAccountName};AccountKey=${listKeys(Microsoft_DocumentDB_databaseAccounts_primaryAccount.id,'2026-07-15').primaryMasterKey};EndpointSuffix=cosmos.azure.com:443/;')
output TABLES_ENDPOINT string = 'https://${primaryAccountName}.table.${((endpointType=='storage')?'core.windows.net':'cosmos.azure.com:443')}'
