param tenantId string = subscription().tenantId
param baseName string

@description('Flag to enable or disable multiple write locations on CosmosDB Account')
param enableMultipleWriteLocations bool = false

@description('Default Cosmosdb Account level consistency')
param defaultConsistencyLevel string = 'Session'

@description('Enable multiple regions, default value is false')
#disable-next-line no-unused-params
param enableMultipleRegions bool = false

@description('Enable partition merge, default value is false')
param enablePartitionMerge bool = false

var accountName = toLower(baseName)
var newAccountName = toLower('${baseName}2')
var location = resourceGroup().location
var accountProperties = {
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
  locations: [
    {
      locationName: location
      failoverPriority: 0
      isZoneRedundant: false
    }
  ]
  capabilities: []
  ipRules: []
}

resource account 'Microsoft.DocumentDB/databaseAccounts@2022-08-15' = {
  #disable-next-line BCP334
  name: accountName
  location: location
  kind: 'GlobalDocumentDB'
  properties: accountProperties
}

resource newAccount 'Microsoft.DocumentDB/databaseAccounts@2022-08-15' = {
  #disable-next-line BCP334
  name: newAccountName
  location: location
  kind: 'GlobalDocumentDB'
  properties: accountProperties
}

output AZURE_SPRING_TENANT_ID string = tenantId
output ACCOUNT_HOST string = account.properties.documentEndpoint
output ACCOUNT_KEY string = account.listKeys().primaryMasterKey
output SECONDARY_ACCOUNT_KEY string = account.listKeys().secondaryMasterKey
output NEW_ACCOUNT_HOST string = newAccount.properties.documentEndpoint
output NEW_ACCOUNT_KEY string = newAccount.listKeys().primaryMasterKey
output NEW_SECONDARY_ACCOUNT_KEY string = newAccount.listKeys().secondaryMasterKey
