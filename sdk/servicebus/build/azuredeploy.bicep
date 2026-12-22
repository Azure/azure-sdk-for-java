@description('Name of the Service Bus namespace')
param serviceBusNamespaceName string

var location = resourceGroup().location
var sbVersion = '2026-01-01'
var defaultSASKeyName = 'RootManageSharedAccessKey'
var authRuleResourceId = resourceId(
  'Microsoft.ServiceBus/namespaces/authorizationRules',
  serviceBusNamespaceName,
  defaultSASKeyName
)

resource serviceBusNamespace 'Microsoft.ServiceBus/Namespaces@2026-01-01' = {
  name: serviceBusNamespaceName
  location: location
  sku: {
    name: 'Standard'
    tier: 'Standard'
  }
}

output NamespaceConnectionString string = listkeys(authRuleResourceId, sbVersion).primaryConnectionString
