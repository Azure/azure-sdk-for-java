param baseName string
param endpointSuffix string = 'core.windows.net'

@description('The tenant ID to which the application and resources belong.')
param tenantId string = '72f988bf-86f1-41af-91ab-2d7cd011db47'

@description('The principal to assign the role to. This is application object id.')
param testApplicationOid string

var storageApiVersion = '2026-09-01'
var blobDataContributorRoleId = '/subscriptions/${subscription().subscriptionId}/providers/Microsoft.Authorization/roleDefinitions/ba92f5b4-2d11-453d-a403-e96b0029c9fe'
var contributorRoleId = '/subscriptions/${subscription().subscriptionId}/providers/Microsoft.Authorization/roleDefinitions/b24988ac-6180-42a0-ab88-20f7382dd24c'
var blobDataOwnerRoleId = '/subscriptions/${subscription().subscriptionId}/providers/Microsoft.Authorization/roleDefinitions/b7e6dc6d-f1e8-4753-8033-0f276bb0955b'
var fileDataPrivilegedContributorRoleId = '/subscriptions/${subscription().subscriptionId}/providers/Microsoft.Authorization/roleDefinitions/69566ab7-960f-475b-8e7c-b3118f30c6bd'
var queueDataContributorRoleId = '/subscriptions/${subscription().subscriptionId}/providers/Microsoft.Authorization/roleDefinitions/974c5e8b-45b9-4653-ba55-5f855dd0fb88'
var primaryAccountName = 'prim${baseName}'
var secondaryAccountName = 'sec${baseName}'
var softDeleteAccountName = 'sftdl${baseName}'
var premiumAccountName = 'prem${baseName}'
var versionedAccountName = 'ver${baseName}'
var dataLakeAccountName = 'dtlk${baseName}'
var dataLakeSoftDeleteAccountName = 'dtlksd${baseName}'
var premiumFileAccountName = 'premf${baseName}'
var keyvaultName = '${baseName}kvlt'
var azureKeyVaultUrl = 'https://${keyvaultName}.vault.azure.net'
var location = resourceGroup().location
var resourceGroupName = resourceGroup().name
var subscriptionId = subscription().subscriptionId

resource dataContributorRoleId_primaryAccount 'Microsoft.Authorization/roleAssignments@2022-04-01' = {
  name: guid('dataContributorRoleId${primaryAccountName}')
  properties: {
    roleDefinitionId: blobDataContributorRoleId
    principalId: testApplicationOid
  }
  dependsOn: [
    primaryAccount
  ]
}

resource queueDataContributorRoleId_primaryAccount 'Microsoft.Authorization/roleAssignments@2022-04-01' = {
  name: guid('queueDataContributorRoleId${primaryAccountName}')
  properties: {
    roleDefinitionId: queueDataContributorRoleId
    principalId: testApplicationOid
  }
  dependsOn: [
    primaryAccount
  ]
}

resource contributorRoleId_primaryAccount 'Microsoft.Authorization/roleAssignments@2022-04-01' = {
  name: guid('contributorRoleId${primaryAccountName}')
  properties: {
    roleDefinitionId: contributorRoleId
    principalId: testApplicationOid
  }
  dependsOn: [
    primaryAccount
  ]
}

resource blobDataOwnerRoleId_primaryAccount 'Microsoft.Authorization/roleAssignments@2022-04-01' = {
  name: guid('blobDataOwnerRoleId${primaryAccountName}')
  properties: {
    roleDefinitionId: blobDataOwnerRoleId
    principalId: testApplicationOid
  }
  dependsOn: [
    primaryAccount
  ]
}

resource fileDataPrivilegedContributorRoleId_id 'Microsoft.Authorization/roleAssignments@2022-04-01' = {
  name: guid('fileDataPrivilegedContributorRoleId${resourceGroup().id}')
  properties: {
    roleDefinitionId: fileDataPrivilegedContributorRoleId
    principalId: testApplicationOid
  }
}

resource primaryAccount 'Microsoft.Storage/storageAccounts@2026-09-01' = {
  name: primaryAccountName
  location: location
  sku: {
    name: 'Standard_RAGRS'
    tier: 'Standard'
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
          enabled: true
        }
        blob: {
          enabled: true
        }
      }
      keySource: 'Microsoft.Storage'
    }
    accessTier: 'Hot'
    minimumTlsVersion: 'TLS1_2'
    allowBlobPublicAccess: false
  }
}

resource dataLakeAccountName_testscope1 'Microsoft.Storage/storageAccounts/encryptionScopes@2026-09-01' = {
  parent: dataLakeAccount
  name: 'testscope1'
  properties: {}
}

resource primaryAccountName_default 'Microsoft.Storage/storageAccounts/blobServices@2026-09-01' = {
  parent: primaryAccount
  name: 'default'
  properties: {
    containerDeleteRetentionPolicy: {
      enabled: true
      days: 1
    }
  }
}

resource Microsoft_Storage_storageAccounts_fileServices_primaryAccountName_default 'Microsoft.Storage/storageAccounts/fileServices@2026-09-01' = {
  parent: primaryAccount
  name: 'default'
  properties: {
    shareDeleteRetentionPolicy: {
      enabled: true
      days: 1
    }
  }
}

resource primaryAccountName_testscope1 'Microsoft.Storage/storageAccounts/encryptionScopes@2026-09-01' = {
  parent: primaryAccount
  name: 'testscope1'
  properties: {}
}

resource primaryAccountName_testscope2 'Microsoft.Storage/storageAccounts/encryptionScopes@2026-09-01' = {
  parent: primaryAccount
  name: 'testscope2'
  properties: {}
}

resource secondaryAccount 'Microsoft.Storage/storageAccounts@2026-09-01' = {
  name: secondaryAccountName
  location: location
  sku: {
    name: 'Standard_RAGRS'
    tier: 'Standard'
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
          enabled: true
        }
        blob: {
          enabled: true
        }
      }
      keySource: 'Microsoft.Storage'
    }
    accessTier: 'Hot'
    minimumTlsVersion: 'TLS1_2'
    allowBlobPublicAccess: false
  }
}

resource softDeleteAccount 'Microsoft.Storage/storageAccounts@2026-09-01' = {
  name: softDeleteAccountName
  location: location
  sku: {
    name: 'Standard_RAGRS'
    tier: 'Standard'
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
          enabled: true
        }
        blob: {
          enabled: true
        }
      }
      keySource: 'Microsoft.Storage'
    }
    accessTier: 'Hot'
    minimumTlsVersion: 'TLS1_2'
    allowBlobPublicAccess: false
  }
}

resource softDeleteAccountName_default 'Microsoft.Storage/storageAccounts/blobServices@2026-09-01' = {
  parent: softDeleteAccount
  name: 'default'
  properties: {
    deleteRetentionPolicy: {
      enabled: true
      days: 1
    }
    containerDeleteRetentionPolicy: {
      enabled: true
      days: 1
    }
  }
}

resource Microsoft_Storage_storageAccounts_fileServices_softDeleteAccountName_default 'Microsoft.Storage/storageAccounts/fileServices@2026-09-01' = {
  parent: softDeleteAccount
  name: 'default'
  properties: {
    shareDeleteRetentionPolicy: {
      enabled: true
      days: 1
    }
  }
}

resource premiumAccount 'Microsoft.Storage/storageAccounts@2026-09-01' = {
  name: premiumAccountName
  location: location
  sku: {
    name: 'Premium_LRS'
    tier: 'Premium'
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
          enabled: true
        }
        blob: {
          enabled: true
        }
      }
      keySource: 'Microsoft.Storage'
    }
    accessTier: 'Hot'
    minimumTlsVersion: 'TLS1_2'
    allowBlobPublicAccess: false
  }
}

resource versionedAccount 'Microsoft.Storage/storageAccounts@2026-09-01' = {
  name: versionedAccountName
  location: location
  sku: {
    name: 'Standard_RAGRS'
    tier: 'Standard'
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
          enabled: true
        }
        blob: {
          enabled: true
        }
      }
      keySource: 'Microsoft.Storage'
    }
    accessTier: 'Hot'
    minimumTlsVersion: 'TLS1_2'
    allowBlobPublicAccess: false
  }
}

resource versionedAccountName_default 'Microsoft.Storage/storageAccounts/blobServices@2026-09-01' = {
  parent: versionedAccount
  name: 'default'
  properties: {
    isVersioningEnabled: true
  }
}

resource dataLakeAccount 'Microsoft.Storage/storageAccounts@2026-09-01' = {
  name: dataLakeAccountName
  location: location
  sku: {
    name: 'Standard_RAGRS'
    tier: 'Standard'
  }
  kind: 'StorageV2'
  properties: {
    isHnsEnabled: true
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
          enabled: true
        }
        blob: {
          enabled: true
        }
      }
      keySource: 'Microsoft.Storage'
    }
    accessTier: 'Hot'
    minimumTlsVersion: 'TLS1_2'
    allowBlobPublicAccess: false
  }
}

resource dataLakeAccountName_default 'Microsoft.Storage/storageAccounts/blobServices@2026-09-01' = {
  parent: dataLakeAccount
  name: 'default'
  properties: {
    containerDeleteRetentionPolicy: {
      enabled: true
      days: 1
    }
  }
}

resource dataLakeSoftDeleteAccount 'Microsoft.Storage/storageAccounts@2026-09-01' = {
  name: dataLakeSoftDeleteAccountName
  location: location
  sku: {
    name: 'Standard_RAGRS'
    tier: 'Standard'
  }
  kind: 'StorageV2'
  properties: {
    isHnsEnabled: true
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
          enabled: true
        }
        blob: {
          enabled: true
        }
      }
      keySource: 'Microsoft.Storage'
    }
    accessTier: 'Hot'
    minimumTlsVersion: 'TLS1_2'
    allowBlobPublicAccess: false
  }
}

resource dataLakeSoftDeleteAccountName_default 'Microsoft.Storage/storageAccounts/blobServices@2026-09-01' = {
  parent: dataLakeSoftDeleteAccount
  name: 'default'
  properties: {
    containerDeleteRetentionPolicy: {
      enabled: true
      days: 1
    }
  }
}

resource premiumFileAccount 'Microsoft.Storage/storageAccounts@2026-09-01' = {
  name: premiumFileAccountName
  location: location
  sku: {
    name: 'Premium_LRS'
    tier: 'Premium'
  }
  kind: 'FileStorage'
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
          enabled: true
        }
      }
      keySource: 'Microsoft.Storage'
    }
    minimumTlsVersion: 'TLS1_2'
    allowBlobPublicAccess: false
  }
}

resource keyvault 'Microsoft.KeyVault/vaults@2026-05-15' = {
  name: keyvaultName
  location: location
  properties: {
    sku: {
      family: 'A'
      name: 'premium'
    }
    tenantId: tenantId
    // API 2026-02-01+ defaults new vaults to RBAC; keep the access-policy model the tests rely on.
    enableRbacAuthorization: false
    accessPolicies: [
      {
        tenantId: tenantId
        objectId: testApplicationOid
        permissions: {
          keys: [
            'get'
            'list'
            'update'
            'create'
            'import'
            'delete'
            'recover'
            'backup'
            'restore'
            'decrypt'
            'encrypt'
            'unwrapKey'
            'wrapKey'
            'verify'
            'sign'
            'purge'
          ]
          secrets: [
            'get'
            'list'
            'set'
            'delete'
            'recover'
            'backup'
            'restore'
            'purge'
          ]
          certificates: [
            'get'
            'list'
            'update'
            'create'
            'import'
            'delete'
            'recover'
            'backup'
            'restore'
            'managecontacts'
            'manageissuers'
            'getissuers'
            'listissuers'
            'setissuers'
            'deleteissuers'
            'purge'
          ]
        }
      }
    ]
    enabledForDeployment: false
    enabledForDiskEncryption: false
    enabledForTemplateDeployment: false
    enableSoftDelete: false
  }
}

output PRIMARY_STORAGE_ACCOUNT_NAME string = primaryAccountName
output PRIMARY_STORAGE_ACCOUNT_KEY string = listKeys(primaryAccount.id, storageApiVersion).keys[0].value
output PRIMARY_STORAGE_BLOB_ENDPOINT string = reference(primaryAccount.id, storageApiVersion).primaryEndpoints.blob
output PRIMARY_STORAGE_FILE_ENDPOINT string = reference(primaryAccount.id, storageApiVersion).primaryEndpoints.file
output PRIMARY_STORAGE_CONNECTION_STRING string = 'DefaultEndpointsProtocol=https;AccountName=${primaryAccountName};AccountKey=${listKeys(primaryAccount.id,storageApiVersion).keys[0].value};EndpointSuffix=${endpointSuffix}'
output SECONDARY_STORAGE_ACCOUNT_NAME string = secondaryAccountName
output SECONDARY_STORAGE_ACCOUNT_KEY string = listKeys(secondaryAccount.id, storageApiVersion).keys[0].value
output SOFT_DELETE_STORAGE_ACCOUNT_NAME string = softDeleteAccountName
output SOFT_DELETE_STORAGE_ACCOUNT_KEY string = listKeys(softDeleteAccount.id, storageApiVersion).keys[0].value
output BLOB_STORAGE_ACCOUNT_NAME string = secondaryAccountName
output BLOB_STORAGE_ACCOUNT_KEY string = listKeys(secondaryAccount.id, storageApiVersion).keys[0].value
output PREMIUM_STORAGE_ACCOUNT_NAME string = premiumAccountName
output PREMIUM_STORAGE_ACCOUNT_KEY string = listKeys(premiumAccount.id, storageApiVersion).keys[0].value
output VERSIONED_STORAGE_ACCOUNT_NAME string = versionedAccountName
output VERSIONED_STORAGE_ACCOUNT_KEY string = listKeys(versionedAccount.id, storageApiVersion).keys[0].value
output PREMIUM_STORAGE_FILE_ACCOUNT_NAME string = premiumFileAccountName
output PREMIUM_STORAGE_FILE_ACCOUNT_KEY string = listKeys(premiumFileAccount.id, storageApiVersion).keys[0].value
output STORAGE_DATA_LAKE_ACCOUNT_NAME string = dataLakeAccountName
output STORAGE_DATA_LAKE_ACCOUNT_KEY string = listKeys(dataLakeAccount.id, storageApiVersion).keys[0].value
output STORAGE_DATA_LAKE_CONNECTION_STRING string = 'DefaultEndpointsProtocol=https;AccountName=${dataLakeAccountName};AccountKey=${listKeys(dataLakeAccount.id,storageApiVersion).keys[0].value};EndpointSuffix=${endpointSuffix}'
output STORAGE_DATA_LAKE_SOFT_DELETE_ACCOUNT_NAME string = dataLakeSoftDeleteAccountName
output STORAGE_DATA_LAKE_SOFT_DELETE_ACCOUNT_KEY string = listKeys(dataLakeSoftDeleteAccount.id, storageApiVersion).keys[0].value
output KEYVAULT_URL string = azureKeyVaultUrl
output STORAGE_RESOURCE_GROUP_NAME string = resourceGroupName
output STORAGE_SUBSCRIPTION_ID string = subscriptionId
