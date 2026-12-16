@description('The base resource name.')
param baseName string = resourceGroup().name

@description('The location of the resource. By default, this is the same as the resource group.')
param location string = resourceGroup().location
param isolatedSigningCertificate string = ''
param locationShortName string = ''

var isolatedTenantName = 'ja${baseName}iso'
var aadTenantName = 'ja${baseName}aad'
var isolatedUri = 'https://${isolatedTenantName}.${locationShortName}.attest.azure.net'
var aadUri = 'https://${aadTenantName}.${locationShortName}.attest.azure.net'
var PolicySigningCertificates = {
  PolicySigningCertificates: {
    keys: [
      {
        kty: 'RSA'
        use: 'sig'
        x5c: [
          isolatedSigningCertificate
        ]
      }
    ]
  }
}

resource aadTenant 'Microsoft.Attestation/attestationProviders@2020-10-01' = {
  name: aadTenantName
  location: location
}

resource isolatedTenant 'Microsoft.Attestation/attestationProviders@2020-10-01' = {
  name: isolatedTenantName
  location: location
  properties: PolicySigningCertificates
}

output ATTESTATION_ISOLATED_URL string = isolatedUri
output ATTESTATION_AAD_URL string = aadUri
