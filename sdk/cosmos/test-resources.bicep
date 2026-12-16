param baseName string

@description('Flag to enable or disable multiple write locations on CosmosDB Account')
param enableMultipleWriteLocations bool

@description('Default Cosmosdb Account level consistency')
param defaultConsistencyLevel string

@description('Enable multiple regions, default value is false')
param enableMultipleRegions bool = false

@description('Enable partition merge, default value is false')
param enablePartitionMerge bool = false

var apiVersion = '2026-03-15'
var accountName = toLower(baseName)
var newAccountName = toLower('${baseName}2')
var resourceId = account.id
var newResourceId = newAccount.id
var singleRegionConfiguration = [
  {
    locationName: 'Central US'
    provisioningState: 'Succeeded'
    failoverPriority: 0
    isZoneRedundant: false
  }
]
var multiRegionConfiguration = [
  {
    locationName: 'Central US'
    provisioningState: 'Succeeded'
    failoverPriority: 0
    isZoneRedundant: false
  }
  {
    locationName: 'East US 2'
    provisioningState: 'Succeeded'
    failoverPriority: 1
    isZoneRedundant: false
  }
]
var locationsConfiguration = (enableMultipleRegions ? multiRegionConfiguration : singleRegionConfiguration)

resource account 'Microsoft.DocumentDB/databaseAccounts@2026-03-15' = {
  name: accountName
  location: resourceGroup().location
  kind: 'GlobalDocumentDB'
  properties: {
    publicNetworkAccess: 'Enabled'
    enableAutomaticFailover: false
    enableMultipleWriteLocations: enableMultipleWriteLocations
    enablePartitionMerge: enablePartitionMerge
    isVirtualNetworkFilterEnabled: false
    virtualNetworkRules: []
    disableKeyBasedMetadataWriteAccess: false
    enableFreeTier: false
    enableAnalyticalStorage: false
    databaseAccountOfferType: 'Standard'
    consistencyPolicy: {
      defaultConsistencyLevel: defaultConsistencyLevel
      maxIntervalInSeconds: 5
      maxStalenessPrefix: 100
    }
    locations: locationsConfiguration
    capabilities: [
      {
        name: 'EnableNoSQLVectorSearch'
      }
    ]
    ipRules: []
  }
}

resource newAccount 'Microsoft.DocumentDB/databaseAccounts@2026-03-15' = {
  name: newAccountName
  location: resourceGroup().location
  kind: 'GlobalDocumentDB'
  properties: {
    publicNetworkAccess: 'Enabled'
    enableAutomaticFailover: false
    enableMultipleWriteLocations: enableMultipleWriteLocations
    enablePartitionMerge: enablePartitionMerge
    isVirtualNetworkFilterEnabled: false
    virtualNetworkRules: []
    disableKeyBasedMetadataWriteAccess: false
    enableFreeTier: false
    enableAnalyticalStorage: false
    databaseAccountOfferType: 'Standard'
    consistencyPolicy: {
      defaultConsistencyLevel: defaultConsistencyLevel
      maxIntervalInSeconds: 5
      maxStalenessPrefix: 100
    }
    locations: locationsConfiguration
    capabilities: [
      {
        name: 'EnableNoSQLVectorSearch'
      }
    ]
    ipRules: []
  }
}

output ACCOUNT_HOST string = reference(resourceId, apiVersion).documentEndpoint
output ACCOUNT_KEY string = listKeys(resourceId, apiVersion).primaryMasterKey
output SECONDARY_ACCOUNT_KEY string = listKeys(resourceId, apiVersion).secondaryMasterKey
output NEW_ACCOUNT_HOST string = reference(newResourceId, apiVersion).documentEndpoint
output NEW_ACCOUNT_KEY string = listKeys(newResourceId, apiVersion).primaryMasterKey
output NEW_SECONDARY_ACCOUNT_KEY string = listKeys(newResourceId, apiVersion).secondaryMasterKey
