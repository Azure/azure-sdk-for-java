param tenantId string = subscription().tenantId
param testApplicationId string
param baseName string = resourceGroup().name

@description('Subnets used by azure pipeline VMs. Required for SQL resource access.')
param azsdkPipelineSubnetList array = []

@description('Server Name for Azure database for MySQL')
param serverName string = '${baseName}-passwordless-mysql-singleserver-it'

@description('Database administrator login name')
@minLength(1)
param administratorLogin string = 'loginit'

@description('Database administrator password')
@minLength(8)
@secure()
#disable-next-line secure-parameter-default
param administratorLoginPassword string = '1MySqlTestpw&'

@description('Azure database for MySQL compute capacity in vCores (2,4,8,16,32)')
#disable-next-line no-unused-params
param skuCapacity int = 2

@description('MySQL version')
@allowed([
  '5.6'
  '5.7'
  '8.0'
])
#disable-next-line no-unused-params
param mysqlVersion string = '8.0'

@description('Location for all resources.')
#disable-next-line no-unused-params
param location string = resourceGroup().location

@description('MySQL Server backup retention days')
#disable-next-line no-unused-params
param backupRetentionDays int = 7

@description('Geo-Redundant Backup setting')
#disable-next-line no-unused-params
param geoRedundantBackup string = 'Disabled'

// 2024-04-20 17:01:38
param resourceStartTime int = 1713603698
param currentEpoch int = dateTimeToEpoch(utcNow())
param skipResourceRegion string = 'chinanorth3'

var resourceLocation = resourceGroup().location
var notSkipCondition = resourceGroup().location != skipResourceRegion || currentEpoch > resourceStartTime

resource server 'Microsoft.DBforMySQL/servers@2017-12-01' = if (notSkipCondition) {
  name: serverName
  location: resourceLocation
  sku: {
    name: 'GP_Gen5_4'
    tier: 'GeneralPurpose'
    family: 'Gen5'
    capacity: 4
  }
  properties: {
    createMode: 'Default'
    administratorLogin: administratorLogin
    administratorLoginPassword: administratorLoginPassword
    storageProfile: {
      storageMB: 102400
      backupRetentionDays: 7
      geoRedundantBackup: 'Disabled'
      storageAutogrow: 'Enabled'
    }
    version: '5.7'
    sslEnforcement: 'Enabled'
    minimalTlsVersion: 'TLSEnforcementDisabled'
    infrastructureEncryption: 'Disabled'
    publicNetworkAccess: 'Enabled'
  }
}

resource activeDirectoryAdministrator 'Microsoft.DBforMySQL/servers/administrators@2017-12-01' = if (notSkipCondition) {
  parent: server
  name: 'activeDirectory'
  properties: {
    administratorType: 'ActiveDirectory'
    login: 'passwordless-mysql-test-admin'
    sid: testApplicationId
    tenantId: tenantId
  }
}

resource auditLogEnabled 'Microsoft.DBforMySQL/servers/configurations@2017-12-01' = if (notSkipCondition) {
  parent: server
  name: 'audit_log_enabled'
  properties: {
    value: 'OFF'
    source: 'system-default'
  }
}

resource gtidMode 'Microsoft.DBforMySQL/servers/configurations@2017-12-01' = if (notSkipCondition) {
  parent: server
  name: 'gtid_mode'
  properties: {
    value: 'OFF'
    source: 'system-default'
  }
}

resource initConnect 'Microsoft.DBforMySQL/servers/configurations@2017-12-01' = if (notSkipCondition) {
  parent: server
  name: 'init_connect'
  properties: {
    source: 'system-default'
  }
}

resource database 'Microsoft.DBforMySQL/servers/databases@2017-12-01' = if (notSkipCondition) {
  parent: server
  name: 'db'
  properties: {
    charset: 'latin1'
    collation: 'latin1_swedish_ci'
  }
}

resource allowAllFirewallRule 'Microsoft.DBforMySQL/servers/firewallRules@2017-12-01' = if (notSkipCondition) {
  parent: server
  name: 'AllowAll_2022-9-14_18-12-24'
  properties: {
    startIpAddress: '0.0.0.0'
    endIpAddress: '255.255.255.255'
  }
}

resource virtualNetworkRules 'Microsoft.DBforMySQL/servers/virtualNetworkRules@2017-12-01' = [
  for (subnetId, i) in azsdkPipelineSubnetList: if (notSkipCondition) {
    parent: server
    name: 'vnetrule-${i}'
    properties: {
      virtualNetworkSubnetId: subnetId
    }
  }
]

resource securityAlertPolicy 'Microsoft.DBforMySQL/servers/securityAlertPolicies@2017-12-01' = if (notSkipCondition) {
  parent: server
  name: 'Default'
  properties: {
    state: 'Disabled'
    disabledAlerts: [
      ''
    ]
    emailAddresses: [
      ''
    ]
    emailAccountAdmins: false
    retentionDays: 0
  }
}

output AZURE_SPRING_TENANT_ID string = tenantId
output AZURE_MYSQL_ACCOUNT_NAME string = serverName
output AZURE_MYSQL_ACCOUNT_LOCATION string = resourceLocation
output AZURE_MYSQL_IT_SKIPRUNNING string = notSkipCondition ? 'notskip' : 'skipRunning'
output AZURE_MYSQL_ENDPOINT string = notSkipCondition ? server!.properties.fullyQualifiedDomainName : 'skipResource'
