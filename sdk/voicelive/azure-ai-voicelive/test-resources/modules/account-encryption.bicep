param accountName string
param location string
param virtualNetworkType string
param encryptionStatus string
param keyName string
param keyVersion string
param keyVaultId string
param enableRbac bool

resource account 'Microsoft.CognitiveServices/accounts@2025-04-01-preview' = {
  name: accountName
  location: location
  kind: 'AIServices'
  sku: {
    name: 'S0'
  }
  properties: {
    customSubDomainName: toLower(accountName)
    publicNetworkAccess: virtualNetworkType == 'Internal' ? 'Disabled' : 'Enabled'
    networkAcls: {
      defaultAction: virtualNetworkType == 'External' ? 'Deny' : 'Allow'
      virtualNetworkRules: []
      ipRules: []
    }
    ...(enableRbac ? {
      identity: {
        type: 'SystemAssigned'
      }
    } : {})
    encryption: {
      status: encryptionStatus
      keySource: 'Microsoft.Keyvault'
      keyVaultProperties: {
        keyName: keyName
        keyVersion: keyVersion
        keyVaultUri: reference(keyVaultId, '2021-04-01-preview').vaultUri
        identityClientId: null
      }
    }
  }
}
