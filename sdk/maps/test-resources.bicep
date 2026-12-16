@description('The base resource name.')
param baseName string = resourceGroup().name

@description('The client OID to grant access to test resources.')
param testApplicationOid string

var contributorRoleId = 'b24988ac-6180-42a0-ab88-20f7382dd24c'
var mapsContributorRoleId = 'dba33070-676a-4fb0-87fa-064dc56ff7fb'
var mapsDataContributorRoleId = '8f5e0ce6-4f7b-4dcf-bddf-e6f48634a204'
var mapsAccountName = guid(resourceGroup().id, deployment().name, baseName)

resource mapsAccount 'Microsoft.Maps/accounts@2021-12-01-preview' = {
  name: mapsAccountName
  location: 'eastus'
  sku: {
    name: 'G2'
    tier: 'Standard'
  }
  kind: 'Gen2'
  identity: {
    type: 'None'
  }
  properties: {
    disableLocalAuth: false
    cors: {
      corsRules: [
        {
          allowedOrigins: [
            '*'
          ]
        }
      ]
    }
  }
}

resource id_testApplicationOid_contributorRoleId 'Microsoft.Authorization/roleAssignments@2019-04-01-preview' = {
  name: guid(resourceGroup().id, testApplicationOid, contributorRoleId)
  properties: {
    roleDefinitionId: resourceId('Microsoft.Authorization/roleDefinitions', contributorRoleId)
    principalId: testApplicationOid
    scope: resourceGroup().id
  }
}

resource id_testApplicationOid_mapsContributorRoleId 'Microsoft.Authorization/roleAssignments@2019-04-01-preview' = {
  name: guid(resourceGroup().id, testApplicationOid, mapsContributorRoleId)
  properties: {
    roleDefinitionId: resourceId('Microsoft.Authorization/roleDefinitions', mapsContributorRoleId)
    principalId: testApplicationOid
    scope: resourceGroup().id
  }
}

resource id_testApplicationOid_mapsDataContributorRoleId 'Microsoft.Authorization/roleAssignments@2019-04-01-preview' = {
  name: guid(resourceGroup().id, testApplicationOid, mapsDataContributorRoleId)
  properties: {
    roleDefinitionId: resourceId('Microsoft.Authorization/roleDefinitions', mapsDataContributorRoleId)
    principalId: testApplicationOid
    scope: resourceGroup().id
  }
}

output MAPS_CLIENT_ID string = mapsAccount.properties.uniqueId
