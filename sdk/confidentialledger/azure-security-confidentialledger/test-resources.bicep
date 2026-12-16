@description('Name of the test ledger')
param baseName string

@description('Location of the test ledger')
param location string = 'eastus'

@description('Tenant ID for the test application')
param tenantId string

@description('Application client ID for the test application')
param testApplicationId string

@description('Application object ID for the test application')
param testApplicationOid string

@description('The certificate to configure as a certBasedSecurityPrincipal.')
param ConfidentialLedgerPrincipalPEM string

@description('The certificate to configure as a certBasedSecurityPrincipal.')
param ConfidentialLedgerPrincipalPEMPK string

resource base 'Microsoft.ConfidentialLedger/ledgers@2020-12-01-preview' = {
  name: baseName
  location: 'eastus'
  properties: {
    ledgerType: 'Public'
    aadBasedSecurityPrincipals: [
      {
        principalId: testApplicationOid
        ledgerRoleName: 'Administrator'
      }
    ]
    certBasedSecurityPrincipals: [
      {
        cert: ConfidentialLedgerPrincipalPEM
        ledgerRoleName: 'Administrator'
      }
    ]
  }
}

output AZURE_TENANT_ID string = tenantId
output AZURE_CLIENT_ID string = testApplicationId
output CONFIDENTIALLEDGER_NAME string = baseName
output CONFIDENTIALLEDGER_URL string = 'https://${baseName}.confidential-ledger.azure.com'
output CONFIDENTIALLEDGER_IDENTITY_URL string = 'https://identity.confidential-ledger.core.azure.com'
output CONFIDENTIALLEDGER_CLIENT_OBJECTID string = testApplicationOid
