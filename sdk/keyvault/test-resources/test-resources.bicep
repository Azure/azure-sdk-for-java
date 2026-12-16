@description('The base resource name.')
param baseName string = resourceGroup().name

@description('The tenant ID to which the application and resources belong.')
param tenantId string = subscription().tenantId

@description('The client OID to grant access to test resources.')
param testApplicationOid string

@description('The provisioner OID to grant access to test resources.')
param provisionerApplicationOid string

@description('The location of the resource. By default, this is the same as the resource group.')
param location string = resourceGroup().location

@description('The location of the Managed HSM. By default, this is \'japaneast\'.')
@allowed([
  'australiacentral'
  'australiacentral2'
  'australiaeast'
  'brazilsouth'
  'brazilsoutheast'
  'canadacentral'
  'canadaeast'
  'centralindia'
  'centralus'
  'eastasia'
  'eastus'
  'eastus2'
  'eastus2euap'
  'francecentral'
  'germanywestcentral'
  'israelcentral'
  'italynorth'
  'japaneast'
  'japanwest'
  'koreacentral'
  'northcentralus'
  'northeurope'
  'norwayeast'
  'norwaywest'
  'polandcentral'
  'qatarcentral'
  'southafricanorth'
  'southcentralus'
  'southindia'
  'southeastasia'
  'swedencentral'
  'switzerlandnorth'
  'switzerlandwest'
  'uaenorth'
  'uksouth'
  'westcentralus'
  'westeurope'
  'westindia'
  'westus'
  'westus2'
  'westus3'
])
param hsmLocation string = 'japaneast'

@description('Whether to enable deployment of attestation resources. The default is true.')
param enableAttestation bool = true

@description('Whether to enable deployment of Managed HSM. The default is false.')
param enableHsm bool = false

@description('Key Vault SKU to deploy. The default is \'Premium\'')
@allowed([
  'standard'
  'premium'
])
param keyVaultSku string = 'premium'
param keyVaultEndpointSuffix string = '.vault.azure.net'
param testApplicationId string

@allowed([
  true
  false
])
param enabledForDeployment bool = false

@allowed([
  true
  false
])
param enabledForDiskEncryption bool = false

@allowed([
  true
  false
])
param enabledForTemplateDeployment bool = false
param identityName string = 'identityForKeyVault'
param certificateName string = 'myalias'
param subjectName string = 'CN=mydomain.com'
param utcValue string = utcNow()

@description('The URL of the mock attestation service script. The default is the latest version in azure-sdk-tools.')
param attestationSource string = 'https://raw.githubusercontent.com/Azure/azure-sdk-tools/main/tools/keyvault-mock-attestation/server.js'

@description('The url suffix to use when accessing the storage data plane.')
param storageEndpointSuffix string = 'core.windows.net'

var attestationFarmName = '${baseName}farm'
var attestationSiteName = '${baseName}site'
var kvName = baseName
var hsmName = '${baseName}hsm'
var mgmtApiVersion = '2019-04-01'
var blobContainerName = 'backup'
var primaryAccountName = '${baseName}prim'
var storageBlobDataContributorDefinitionId = 'ba92f5b4-2d11-453d-a403-e96b0029c9fe'
var storageBlobDataContributorTestAppAssignmentName = guid(
  resourceGroup().id,
  storageBlobDataContributorDefinitionId,
  testApplicationOid,
  'storage-testapp'
)
var encryption = {
  services: {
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
var bootstrapRoleAssignmentName = guid('${resourceGroup().id}contributor')
var contributorRoleDefinitionId = '/subscriptions/${subscription().subscriptionId}/providers/Microsoft.Authorization/roleDefinitions/b24988ac-6180-42a0-ab88-20f7382dd24c'

resource identity 'Microsoft.ManagedIdentity/userAssignedIdentities@2018-11-30' = {
  name: identityName
  location: location
}

resource bootstrapRoleAssignment 'Microsoft.Authorization/roleAssignments@2018-09-01-preview' = {
  name: bootstrapRoleAssignmentName
  properties: {
    roleDefinitionId: contributorRoleDefinitionId
    principalId: reference(identity.id, '2018-11-30').principalId
    scope: resourceGroup().id
    principalType: 'ServicePrincipal'
  }
}

resource kv 'Microsoft.KeyVault/vaults@2019-09-01' = {
  name: kvName
  location: location
  properties: {
    sku: {
      family: 'A'
      name: keyVaultSku
    }
    tenantId: tenantId
    accessPolicies: [
      {
        tenantId: tenantId
        objectId: testApplicationOid
        permissions: {
          keys: [
            'Get'
            'List'
            'Update'
            'Create'
            'Import'
            'Delete'
            'Recover'
            'Backup'
            'Restore'
            'Decrypt'
            'Encrypt'
            'UnwrapKey'
            'WrapKey'
            'Sign'
            'Purge'
            'Rotate'
            'Verify'
            'GetRotationPolicy'
            'SetRotationPolicy'
          ]
          secrets: [
            'Get'
            'List'
            'Set'
            'Delete'
            'Recover'
            'Backup'
            'Restore'
            'Purge'
          ]
          certificates: [
            'Get'
            'List'
            'Update'
            'Create'
            'Import'
            'Delete'
            'Recover'
            'Backup'
            'Restore'
            'ManageContacts'
            'ManageIssuers'
            'GetIssuers'
            'ListIssuers'
            'SetIssuers'
            'DeleteIssuers'
            'Purge'
          ]
        }
      }
      {
        tenantId: tenantId
        objectId: reference(resourceId('Microsoft.ManagedIdentity/userAssignedIdentities', identityName), '2018-11-30').principalId
        permissions: {
          keys: [
            'Get'
            'List'
            'Update'
            'Create'
            'Import'
            'Delete'
            'Recover'
            'Backup'
            'Restore'
            'Decrypt'
            'Encrypt'
            'UnwrapKey'
            'WrapKey'
            'Sign'
            'Purge'
            'Rotate'
            'Verify'
            'GetRotationPolicy'
            'SetRotationPolicy'
          ]
          secrets: [
            'Get'
            'List'
            'Set'
            'Delete'
            'Recover'
            'Backup'
            'Restore'
            'Purge'
          ]
          certificates: [
            'Get'
            'List'
            'Update'
            'Create'
            'Import'
            'Delete'
            'Recover'
            'Backup'
            'Restore'
            'ManageContacts'
            'ManageIssuers'
            'GetIssuers'
            'ListIssuers'
            'SetIssuers'
            'DeleteIssuers'
            'Purge'
          ]
        }
      }
    ]
    enabledForDeployment: enabledForDeployment
    enabledForDiskEncryption: enabledForDiskEncryption
    enabledForTemplateDeployment: enabledForTemplateDeployment
    enableSoftDelete: true
    softDeleteRetentionInDays: 7
    networkAcls: networkAcls
  }
}

resource hsm 'Microsoft.KeyVault/managedHSMs@2021-04-01-preview' = if (enableHsm) {
  name: hsmName
  location: hsmLocation
  sku: {
    family: 'B'
    name: 'Standard_B1'
  }
  properties: {
    tenantId: tenantId
    initialAdminObjectIds: union(array(testApplicationOid), array(provisionerApplicationOid))
    enablePurgeProtection: false
    enableSoftDelete: true
    softDeleteRetentionInDays: 7
    publicNetworkAccess: 'Enabled'
    networkAcls: networkAcls
  }
}

resource primaryAccount 'Microsoft.Storage/storageAccounts@2019-04-01' = {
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
    accessTier: 'Hot'
    minimumTlsVersion: 'TLS1_2'
    allowSharedKeyAccess: false
  }
}

resource storageBlobDataContributorTestAppAssignment 'Microsoft.Authorization/roleAssignments@2020-04-01-preview' = {
  scope: primaryAccount
  name: storageBlobDataContributorTestAppAssignmentName
  properties: {
    roleDefinitionId: resourceId('Microsoft.Authorization/roleDefinitions', storageBlobDataContributorDefinitionId)
    principalId: testApplicationOid
    scope: primaryAccount.id
  }
}

resource primaryAccountName_default 'Microsoft.Storage/storageAccounts/blobServices@2022-05-01' = {
  parent: primaryAccount
  name: 'default'
  sku: {
    name: 'Standard_RAGRS'
    tier: 'Standard'
  }
  properties: {
    cors: {
      corsRules: []
    }
    deleteRetentionPolicy: {
      enabled: false
    }
  }
}

resource primaryAccountName_default_blobContainer 'Microsoft.Storage/storageAccounts/blobServices/containers@2019-06-01' = {
  parent: primaryAccountName_default
  name: blobContainerName
  properties: {
    publicAccess: 'None'
  }
  dependsOn: [
    primaryAccount
  ]
}

resource attestationFarm 'Microsoft.Web/serverfarms@2020-12-01' = if (enableAttestation) {
  name: attestationFarmName
  location: location
  kind: 'linux'
  sku: {
    name: 'B1'
  }
  properties: {
    reserved: true
  }
}

resource attestationSite 'Microsoft.Web/sites@2020-12-01' = if (enableAttestation) {
  name: attestationSiteName
  location: location
  properties: {
    httpsOnly: true
    serverFarmId: attestationFarm.id
    siteConfig: {
      name: attestationSiteName
      alwaysOn: true
      linuxFxVersion: 'NODE|24-lts'
      appCommandLine: 'node -e "fetch(process.env.MOCK_ATTESTATION_SOURCE).then(r => r.text()).then(eval)"'
      appSettings: [
        {
          name: 'MOCK_ATTESTATION_SOURCE'
          value: attestationSource
        }
      ]
    }
  }
}

resource createAddCertificate 'Microsoft.Resources/deploymentScripts@2020-10-01' = {
  name: 'createAddCertificate'
  location: location
  identity: {
    type: 'UserAssigned'
    userAssignedIdentities: {
      '${resourceId('Microsoft.ManagedIdentity/userAssignedIdentities', identityName)}': {}
    }
  }
  kind: 'AzurePowerShell'
  properties: {
    forceUpdateTag: utcValue
    azPowerShellVersion: '5.0'
    timeout: 'PT30M'
    arguments: ' -vaultName ${kvName} -certificateName ${certificateName} -subjectName ${subjectName}'
    scriptContent: 'param([string] [Parameter(Mandatory=$true)] $vaultName, [string] [Parameter(Mandatory=$true)] $certificateName, [string] [Parameter(Mandatory=$true)] $subjectName)\n\n$ErrorActionPreference = \'Stop\'\n$DeploymentScriptOutputs = @{}\n$policy = New-AzKeyVaultCertificatePolicy -SubjectName $subjectName -IssuerName Self -ValidityInMonths 12 -Verbose\n\nAdd-AzKeyVaultCertificate -VaultName $vaultName -Name $certificateName -CertificatePolicy $policy -Verbose\n\n$newCert = Get-AzKeyVaultCertificate -VaultName $vaultName -Name $certificateName\n$tries = 0\n\ndo {\n    Write-Host \'Waiting for certificate creation completion...\'\n    Start-Sleep -Seconds 10\n    $operation = Get-AzKeyVaultCertificateOperation -VaultName $vaultName -Name $certificateName\n    $tries++\n\n    if ($operation.Status -eq \'failed\') {\n        throw \'Creating certificate $certificateName in vault $vaultName failed with error $($operation.ErrorMessage)\'\n    }\n\n    if ($tries -gt 120) {\n        throw \'Timed out waiting for creation of certificate $certificateName in vault $vaultName\'\n    }\n} while ($operation.Status -ne \'completed\')\n\n$DeploymentScriptOutputs[\'certThumbprint\'] = $newCert.Thumbprint\n$newCert | Out-String\n'
    cleanupPreference: 'OnSuccess'
    retentionInterval: 'P1D'
  }
  dependsOn: [
    kv
    bootstrapRoleAssignment
  ]
}

output AZURE_KEYVAULT_ENDPOINT string = kv.properties.vaultUri
output AZURE_MANAGEDHSM_ENDPOINT string = enableHsm ? hsm!.properties.hsmUri : ''
output AZURE_KEYVAULT_TENANT_ID string = tenantId
output AZURE_KEYVAULT_CLIENT_ID string = testApplicationId
output AZURE_KEYVAULT_CERTIFICATE_NAME string = certificateName
output AZURE_KEYVAULT_URI string = kv.properties.vaultUri
output KEYVAULT_SKU string = reference(baseName).sku.name
output CLIENT_OBJECTID string = testApplicationOid
output KEYVAULT_STORAGE_ENDPOINT_SUFFIX string = storageEndpointSuffix
output BLOB_STORAGE_ACCOUNT_NAME string = primaryAccountName
output BLOB_PRIMARY_STORAGE_ACCOUNT_KEY string = listKeys(primaryAccountName, mgmtApiVersion).keys[0].value
output BLOB_CONTAINER_NAME string = blobContainerName
output AZURE_KEYVAULT_ATTESTATION_URL string = enableAttestation
  ? 'https://${attestationSite!.properties.defaultHostName}/'
  : ''
output KEY_VAULT_ENDPOINT_SUFFIX string = keyVaultEndpointSuffix
