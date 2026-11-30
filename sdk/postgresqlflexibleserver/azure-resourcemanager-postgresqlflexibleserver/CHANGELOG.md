# Release History

## 3.2.0 (2026-11-30)

- Azure Resource Manager PostgreSql client library for Java. This package contains Microsoft Azure SDK for PostgreSql Management SDK. The Azure Database for PostgreSQL management API provides create, read, update, and delete functionality for Azure PostgreSQL resources including servers, databases, firewall rules, network configuration, security alert policies, log files and configurations with new business model. Package api-version 2026-10-01. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

## 3.1.0 (2026-11-26)

- Azure Resource Manager PostgreSql client library for Java. This package contains Microsoft Azure SDK for PostgreSql Management SDK. The Azure Database for PostgreSQL management API provides create, read, update, and delete functionality for Azure PostgreSQL resources including servers, databases, firewall rules, network configuration, security alert policies, log files and configurations with new business model. Package api-version 2026-10-01. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Bugs Fixed

- Fixed bug https://github.com/Azure/azure-sdk-for-java/issues/51378

## 3.0.0 (2026-10-13)

- Azure Resource Manager PostgreSql client library for Java. This package contains Microsoft Azure SDK for PostgreSql Management SDK. The Azure Database for PostgreSQL management API provides create, read, update, and delete functionality for Azure PostgreSQL resources including servers, databases, firewall rules, network configuration, security alert policies, log files and configurations with new business model. Package api-version 2026-10-01. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Breaking Changes

#### `models.BackupAutomaticAndOnDemandList` was removed

#### `models.ServerList` was removed

#### `models.FirewallRuleList` was removed

#### `models.PrivateEndpointConnectionList` was removed

#### `models.DatabaseList` was removed

#### `models.TuningOptionsList` was removed

#### `models.ObjectRecommendationList` was removed

#### `models.AdvancedThreatProtectionSettingsList` was removed

#### `models.AdministratorMicrosoftEntraList` was removed

#### `models.ConfigurationList` was removed

#### `models.OperationList` was removed

#### `models.PrivateLinkResourceList` was removed

#### `models.MigrationList` was removed

#### `models.CapabilityList` was removed

#### `models.QuotaUsageList` was removed

#### `models.VirtualEndpointsList` was removed

#### `models.CapturedLogList` was removed

#### `models.LtrServerBackupOperationList` was removed

#### `models.PostgresMajorVersion` was removed

#### `models.Backup` was modified

* `validate()` was removed

#### `models.StorageTierCapability` was modified

* `StorageTierCapability()` was changed to private access
* `validate()` was removed

#### `models.HighAvailability` was modified

* `validate()` was removed

#### `models.VirtualNetworkSubnetUsageParameter` was modified

* `validate()` was removed

#### `models.ImpactRecord` was modified

* `ImpactRecord()` was changed to private access
* `withQueryId(java.lang.Long)` was removed
* `withDimensionName(java.lang.String)` was removed
* `withUnit(java.lang.String)` was removed
* `validate()` was removed
* `withAbsoluteValue(java.lang.Double)` was removed

#### `models.Replica` was modified

* `validate()` was removed

#### `models.ObjectRecommendationDetails` was modified

* `ObjectRecommendationDetails()` was changed to private access
* `validate()` was removed
* `withIndexColumns(java.util.List)` was removed
* `withIndexType(java.lang.String)` was removed
* `withTable(java.lang.String)` was removed
* `withSchema(java.lang.String)` was removed
* `withIncludedColumns(java.util.List)` was removed
* `withIndexName(java.lang.String)` was removed
* `withDatabaseName(java.lang.String)` was removed

#### `models.CheckNameAvailabilityResponse` was modified

* `models.CheckNameAvailabilityResponse withNameAvailable(java.lang.Boolean)` -> `models.CheckNameAvailabilityResponse withNameAvailable(java.lang.Boolean)`
* `models.CheckNameAvailabilityResponse withReason(models.CheckNameAvailabilityReason)` -> `models.CheckNameAvailabilityResponse withReason(models.CheckNameAvailabilityReason)`
* `models.CheckNameAvailabilityResponse withMessage(java.lang.String)` -> `models.CheckNameAvailabilityResponse withMessage(java.lang.String)`
* `validate()` was removed

#### `models.HighAvailabilityForPatch` was modified

* `validate()` was removed

#### `models.NameProperty` was modified

* `NameProperty()` was changed to private access
* `validate()` was removed
* `withLocalizedValue(java.lang.String)` was removed
* `withValue(java.lang.String)` was removed

#### `models.MigrationResourceForPatch` was modified

* `validate()` was removed

#### `models.FastProvisioningEditionCapability` was modified

* `FastProvisioningEditionCapability()` was changed to private access
* `validate()` was removed

#### `models.SkuForPatch` was modified

* `validate()` was removed

#### `models.Storage` was modified

* `validate()` was removed

#### `models.UserIdentity` was modified

* `validate()` was removed

#### `models.OperationDisplay` was modified

* `OperationDisplay()` was changed to private access
* `validate()` was removed

#### `models.MaintenanceWindowForPatch` was modified

* `validate()` was removed

#### `models.PrivateLinkServiceConnectionState` was modified

* `validate()` was removed

#### `models.AuthConfigForPatch` was modified

* `validate()` was removed

#### `models.UserAssignedIdentity` was modified

* `validate()` was removed

#### `models.ObjectRecommendationPropertiesImplementationDetails` was modified

* `ObjectRecommendationPropertiesImplementationDetails()` was changed to private access
* `validate()` was removed
* `withMethod(java.lang.String)` was removed
* `withScript(java.lang.String)` was removed

#### `models.DelegatedSubnetUsage` was modified

* `DelegatedSubnetUsage()` was changed to private access
* `validate()` was removed

#### `models.MigrationStatus` was modified

* `MigrationStatus()` was changed to private access
* `validate()` was removed

#### `models.StorageMbCapability` was modified

* `StorageMbCapability()` was changed to private access
* `validate()` was removed

#### `models.SupportedFeature` was modified

* `SupportedFeature()` was changed to private access
* `validate()` was removed

#### `models.ServerSku` was modified

* `ServerSku()` was changed to private access
* `withTier(models.SkuTier)` was removed
* `validate()` was removed
* `withName(java.lang.String)` was removed

#### `models.PrivateEndpoint` was modified

* `validate()` was removed

#### `models.BackupStoreDetails` was modified

* `validate()` was removed

#### `models.AdministratorMicrosoftEntraAdd` was modified

* `validate()` was removed

#### `models.DatabaseMigrationState` was modified

* `DatabaseMigrationState()` was changed to private access
* `withCdcInsertCounter(java.lang.Integer)` was removed
* `withEndedOn(java.time.OffsetDateTime)` was removed
* `withFullLoadLoadingTables(java.lang.Integer)` was removed
* `withMessage(java.lang.String)` was removed
* `withMigrationState(models.MigrationDatabaseState)` was removed
* `withDatabaseName(java.lang.String)` was removed
* `withLatency(java.lang.Integer)` was removed
* `validate()` was removed
* `withFullLoadErroredTables(java.lang.Integer)` was removed
* `withFullLoadQueuedTables(java.lang.Integer)` was removed
* `withCdcUpdateCounter(java.lang.Integer)` was removed
* `withMigrationOperation(java.lang.String)` was removed
* `withCdcDeleteCounter(java.lang.Integer)` was removed
* `withStartedOn(java.time.OffsetDateTime)` was removed
* `withFullLoadCompletedTables(java.lang.Integer)` was removed
* `withAppliedChanges(java.lang.Integer)` was removed
* `withIncomingChanges(java.lang.Integer)` was removed

#### `models.CapabilityBase` was modified

* `validate()` was removed

#### `models.DataEncryption` was modified

* `validate()` was removed
* `withPrimaryEncryptionKeyStatus(models.EncryptionKeyStatus)` was removed
* `withGeoBackupEncryptionKeyStatus(models.EncryptionKeyStatus)` was removed

#### `models.RestartParameter` was modified

* `validate()` was removed

#### `models.ServerVersionCapability` was modified

* `ServerVersionCapability()` was changed to private access
* `validate()` was removed

#### `models.BackupForPatch` was modified

* `withGeoRedundantBackup(models.GeographicallyRedundantBackup)` was removed
* `validate()` was removed

#### `models.ValidationDetails` was modified

* `ValidationDetails()` was changed to private access
* `withValidationEndTimeInUtc(java.time.OffsetDateTime)` was removed
* `withServerLevelValidationDetails(java.util.List)` was removed
* `withStatus(models.ValidationState)` was removed
* `validate()` was removed
* `withDbLevelValidationDetails(java.util.List)` was removed
* `withValidationStartTimeInUtc(java.time.OffsetDateTime)` was removed

#### `models.ServerForPatch` was modified

* `withAdministratorLogin(java.lang.String)` was removed
* `models.PostgresMajorVersion version()` -> `java.lang.String version()`
* `withVersion(models.PostgresMajorVersion)` was removed
* `validate()` was removed

#### `models.BackupsLongTermRetentionRequest` was modified

* `validate()` was removed

#### `models.Cluster` was modified

* `validate()` was removed

#### `models.VirtualEndpointResourceForPatch` was modified

* `validate()` was removed

#### `models.BackupRequestBase` was modified

* `validate()` was removed

#### `models.ServerSkuCapability` was modified

* `ServerSkuCapability()` was changed to private access
* `validate()` was removed

#### `models.ValidationMessage` was modified

* `ValidationMessage()` was changed to private access
* `withMessage(java.lang.String)` was removed
* `validate()` was removed
* `withState(models.ValidationState)` was removed

#### `models.BackupsLongTermRetentionsCheckPrerequisitesHeaders` was modified

* `validate()` was removed
* `withXMsRequestId(java.lang.String)` was removed

#### `models.ConfigurationForUpdate` was modified

* `validate()` was removed

#### `models.AdminCredentialsForPatch` was modified

* `validate()` was removed

#### `models.Operation` was modified

* `java.util.Map properties()` -> `models.OperationProperties properties()`

#### `models.MaintenanceWindow` was modified

* `validate()` was removed

#### `models.Network` was modified

* `validate()` was removed

#### `models.BackupSettings` was modified

* `validate()` was removed

#### `models.Sku` was modified

* `validate()` was removed

#### `models.MigrationSecretParametersForPatch` was modified

* `validate()` was removed

#### `models.ValidationSummaryItem` was modified

* `ValidationSummaryItem()` was changed to private access
* `withType(java.lang.String)` was removed
* `validate()` was removed
* `withState(models.ValidationState)` was removed
* `withMessages(java.util.List)` was removed

#### `models.LtrPreBackupRequest` was modified

* `validate()` was removed

#### `models.CheckNameAvailabilityRequest` was modified

* `validate()` was removed

#### `models.MigrationSecretParameters` was modified

* `validate()` was removed

#### `models.Server$Update` was modified

* `withVersion(models.PostgresMajorVersion)` was removed

#### `models.DbLevelValidationStatus` was modified

* `DbLevelValidationStatus()` was changed to private access
* `withDatabaseName(java.lang.String)` was removed
* `validate()` was removed
* `withSummary(java.util.List)` was removed
* `withEndedOn(java.time.OffsetDateTime)` was removed
* `withStartedOn(java.time.OffsetDateTime)` was removed

#### `models.Server` was modified

* `models.PostgresMajorVersion version()` -> `java.lang.String version()`

#### `models.StorageEditionCapability` was modified

* `StorageEditionCapability()` was changed to private access
* `validate()` was removed

#### `models.DbServerMetadata` was modified

* `DbServerMetadata()` was changed to private access
* `withVersion(java.lang.String)` was removed
* `withSku(models.ServerSku)` was removed
* `validate()` was removed
* `withStorageMb(java.lang.Integer)` was removed

#### `models.AdminCredentials` was modified

* `validate()` was removed

#### `models.ObjectRecommendationPropertiesAnalyzedWorkload` was modified

* `ObjectRecommendationPropertiesAnalyzedWorkload()` was changed to private access
* `validate()` was removed
* `withStartTime(java.time.OffsetDateTime)` was removed
* `withEndTime(java.time.OffsetDateTime)` was removed
* `withQueryCount(java.lang.Integer)` was removed

#### `models.Server$Definition` was modified

* `withVersion(models.PostgresMajorVersion)` was removed

#### `models.AuthConfig` was modified

* `validate()` was removed

#### `models.MigrationSubstateDetails` was modified

* `MigrationSubstateDetails()` was changed to private access
* `withDbDetails(java.util.Map)` was removed
* `validate()` was removed
* `withValidationDetails(models.ValidationDetails)` was removed

#### `models.ServerEditionCapability` was modified

* `ServerEditionCapability()` was changed to private access
* `validate()` was removed

### Features Added

* `models.StartMajorVersionUpgradePrecheckRequest` was added

* `models.MaintenanceEventResourceProperties` was added

* `models.FipsMode` was added

* `models.MaintenanceEventStatus` was added

* `models.MaintenanceEvents` was added

* `models.PrecheckErrorInfo` was added

* `models.MajorVersionUpgradePrecheckResource` was added

* `models.MigrateNetworkStatus` was added

* `models.MajorVersionUpgradePrecheckStatus` was added

* `models.LogSpecification` was added

* `models.StartMajorVersionUpgradePrecheckResponse` was added

* `models.MajorVersionUpgradePrecheckResourceProperties` was added

* `models.OperationProperties` was added

* `models.NetworkMigrationState` was added

* `models.MetricSpecification` was added

* `models.MaintenanceEventResource` was added

* `models.ImmutableBackup` was added

* `models.ServiceSpecification` was added

* `models.UpgradeSequence` was added

* `models.MaintenanceEventStatusFilter` was added

* `models.PolicyDetail` was added

* `models.MaintenanceEventActionResponse` was added

* `models.MaintenanceEventRescheduleRequest` was added

* `models.TuningOptionsProperties` was added

* `models.MaintenanceType` was added

* `models.PrecheckResult` was added

* `models.MajorVersionUpgradePrechecks` was added

#### `models.Backup` was modified

* `withImmutableBackup(models.ImmutableBackup)` was added
* `immutableBackup()` was added

#### `models.HighAvailabilityMode` was modified

* `DISABLED` was added

#### `models.Servers` was modified

* `migrateNetworkMode(java.lang.String,java.lang.String)` was added
* `migrateNetworkMode(java.lang.String,java.lang.String,com.azure.core.util.Context)` was added
* `startMajorVersionUpgradePrecheck(java.lang.String,java.lang.String,models.StartMajorVersionUpgradePrecheckRequest,com.azure.core.util.Context)` was added
* `startMajorVersionUpgradePrecheck(java.lang.String,java.lang.String,models.StartMajorVersionUpgradePrecheckRequest)` was added

#### `models.TuningOptions` was modified

* `properties()` was added

#### `models.Storage` was modified

* `autoGrowMaxThresholdMb()` was added
* `withAutoGrowMaxThresholdMb(java.lang.Integer)` was added
* `withAutoGrowIncrementPercent(java.lang.Integer)` was added
* `autoGrowIncrementPercent()` was added

#### `models.RecommendationTypeEnum` was modified

* `VACUUM_TABLE` was added

#### `models.HighAvailabilityState` was modified

* `COMPUTE_UPDATING_BY_FAILOVER` was added
* `RECREATING_STANDBY` was added

#### `models.DataEncryption` was modified

* `geoBackupFederatedIdentityClientId()` was added
* `primaryFederatedIdentityClientId()` was added
* `withGeoBackupFederatedIdentityClientId(java.lang.String)` was added
* `withPrimaryFederatedIdentityClientId(java.lang.String)` was added

#### `models.BackupForPatch` was modified

* `withImmutableBackup(models.ImmutableBackup)` was added
* `immutableBackup()` was added

#### `models.ServerForPatch` was modified

* `withVersion(java.lang.String)` was added
* `withFipsMode(models.FipsMode)` was added
* `withSourceServerResourceId(java.lang.String)` was added
* `sourceServerResourceId()` was added
* `fipsMode()` was added

#### `models.Server$Update` was modified

* `withFipsMode(models.FipsMode)` was added
* `withVersion(java.lang.String)` was added
* `withSourceServerResourceId(java.lang.String)` was added

#### `models.Server` was modified

* `startMajorVersionUpgradePrecheck(models.StartMajorVersionUpgradePrecheckRequest,com.azure.core.util.Context)` was added
* `migrateNetworkMode()` was added
* `startMajorVersionUpgradePrecheck(models.StartMajorVersionUpgradePrecheckRequest)` was added
* `fipsMode()` was added
* `migrateNetworkMode(com.azure.core.util.Context)` was added

#### `models.RecommendationTypeParameterEnum` was modified

* `VACUUM_TABLE` was added

#### `models.Server$Definition` was modified

* `withVersion(java.lang.String)` was added
* `withFipsMode(models.FipsMode)` was added

#### `PostgreSqlManager` was modified

* `majorVersionUpgradePrechecks()` was added
* `maintenanceEvents()` was added

## 2.1.0-beta.3 (2026-09-29)

- Azure Resource Manager PostgreSql client library for Java. This package contains Microsoft Azure SDK for PostgreSql Management SDK. The Azure Database for PostgreSQL management API provides create, read, update, and delete functionality for Azure PostgreSQL resources including servers, databases, firewall rules, network configuration, security alert policies, log files and configurations with new business model. Package api-version 2026-07-01-preview. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Features Added

* `models.FipsMode` was added

* `models.DbAgentForUpdateState` was added

* `models.DbAgentProperties` was added

* `models.DbAgentForUpdateProperties` was added

* `models.DbAgentState` was added

* `models.ImmutableBackup` was added

* `models.DbAgent` was added

* `models.DbAgents` was added

* `models.DbAgentProvisioningState` was added

* `models.DbAgentForUpdate` was added

#### `models.Backup` was modified

* `withImmutableBackup(models.ImmutableBackup)` was added
* `immutableBackup()` was added

#### `models.Storage` was modified

* `autoGrowIncrementPercent()` was added
* `autoGrowMaxThresholdMb()` was added
* `withAutoGrowMaxThresholdMb(java.lang.Integer)` was added
* `withAutoGrowIncrementPercent(java.lang.Integer)` was added

#### `models.BackupForPatch` was modified

* `immutableBackup()` was added
* `withImmutableBackup(models.ImmutableBackup)` was added

#### `models.ServerForPatch` was modified

* `sourceServerResourceId()` was added
* `fipsMode()` was added
* `withSourceServerResourceId(java.lang.String)` was added
* `withFipsMode(models.FipsMode)` was added

#### `models.PostgresMajorVersion` was modified

* `ONE_NINE` was added

#### `models.Server$Update` was modified

* `withFipsMode(models.FipsMode)` was added
* `withSourceServerResourceId(java.lang.String)` was added

#### `models.Server` was modified

* `fipsMode()` was added

#### `models.Server$Definition` was modified

* `withFipsMode(models.FipsMode)` was added

#### `PostgreSqlManager` was modified

* `dbAgents()` was added

## 2.1.0-beta.2 (2026-06-03)

- Azure Resource Manager PostgreSql client library for Java. This package contains Microsoft Azure SDK for PostgreSql Management SDK. The Azure Database for PostgreSQL management API provides create, read, update, and delete functionality for Azure PostgreSQL resources including servers, databases, firewall rules, network configuration, security alert policies, log files and configurations with new business model. Package api-version 2026-04-01-preview. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Features Added

* `models.StartMajorVersionUpgradePrecheckRequest` was added

* `models.MaintenanceEventResourceProperties` was added

* `models.MaintenanceEventStatus` was added

* `models.MaintenanceEvents` was added

* `models.PrecheckErrorInfo` was added

* `models.MajorVersionUpgradePrecheckResource` was added

* `models.MajorVersionUpgradePrecheckStatus` was added

* `models.StartMajorVersionUpgradePrecheckResponse` was added

* `models.MajorVersionUpgradePrecheckResourceProperties` was added

* `models.MaintenanceEventResource` was added

* `models.UpgradeSequence` was added

* `models.MaintenanceEventStatusFilter` was added

* `models.PolicyDetail` was added

* `models.MaintenanceEventActionResponse` was added

* `models.MaintenanceEventRescheduleRequest` was added

* `models.MaintenanceType` was added

* `models.PrecheckResult` was added

* `models.MajorVersionUpgradePrechecks` was added

#### `models.Servers` was modified

* `startMajorVersionUpgradePrecheck(java.lang.String,java.lang.String,models.StartMajorVersionUpgradePrecheckRequest,com.azure.core.util.Context)` was added
* `startMajorVersionUpgradePrecheck(java.lang.String,java.lang.String,models.StartMajorVersionUpgradePrecheckRequest)` was added

#### `models.HighAvailabilityState` was modified

* `COMPUTE_UPDATING_BY_FAILOVER` was added
* `RECREATING_STANDBY` was added

#### `models.DataEncryption` was modified

* `primaryFederatedIdentityClientId()` was added
* `withGeoBackupFederatedIdentityClientId(java.lang.String)` was added
* `withPrimaryFederatedIdentityClientId(java.lang.String)` was added
* `geoBackupFederatedIdentityClientId()` was added

#### `models.Server` was modified

* `startMajorVersionUpgradePrecheck(models.StartMajorVersionUpgradePrecheckRequest)` was added
* `startMajorVersionUpgradePrecheck(models.StartMajorVersionUpgradePrecheckRequest,com.azure.core.util.Context)` was added

#### `PostgreSqlManager` was modified

* `maintenanceEvents()` was added
* `majorVersionUpgradePrechecks()` was added

## 2.1.0-beta.1 (2026-02-13)

- Azure Resource Manager PostgreSql client library for Java. This package contains Microsoft Azure SDK for PostgreSql Management SDK. The Azure Database for PostgreSQL management API provides create, read, update, and delete functionality for Azure PostgreSQL resources including servers, databases, firewall rules, network configuration, security alert policies, log files and configurations with new business model. Package api-version 2026-01-01-preview. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Breaking Changes

#### `models.BackupAutomaticAndOnDemandList` was removed

#### `models.ServerList` was removed

#### `models.FirewallRuleList` was removed

#### `models.PrivateEndpointConnectionList` was removed

#### `models.DatabaseList` was removed

#### `models.TuningOptionsList` was removed

#### `models.ObjectRecommendationList` was removed

#### `models.AdvancedThreatProtectionSettingsList` was removed

#### `models.AdministratorMicrosoftEntraList` was removed

#### `models.ConfigurationList` was removed

#### `models.OperationList` was removed

#### `models.PrivateLinkResourceList` was removed

#### `models.MigrationList` was removed

#### `models.CapabilityList` was removed

#### `models.QuotaUsageList` was removed

#### `models.VirtualEndpointsList` was removed

#### `models.CapturedLogList` was removed

#### `models.LtrServerBackupOperationList` was removed

#### `models.Backup` was modified

* `validate()` was removed

#### `models.StorageTierCapability` was modified

* `StorageTierCapability()` was changed to private access
* `validate()` was removed

#### `models.HighAvailability` was modified

* `validate()` was removed

#### `models.VirtualNetworkSubnetUsageParameter` was modified

* `validate()` was removed

#### `models.ImpactRecord` was modified

* `ImpactRecord()` was changed to private access
* `withAbsoluteValue(java.lang.Double)` was removed
* `withDimensionName(java.lang.String)` was removed
* `withUnit(java.lang.String)` was removed
* `withQueryId(java.lang.Long)` was removed
* `validate()` was removed

#### `models.Replica` was modified

* `validate()` was removed

#### `models.ObjectRecommendationDetails` was modified

* `ObjectRecommendationDetails()` was changed to private access
* `withIndexName(java.lang.String)` was removed
* `withTable(java.lang.String)` was removed
* `withIndexColumns(java.util.List)` was removed
* `withIncludedColumns(java.util.List)` was removed
* `withSchema(java.lang.String)` was removed
* `withIndexType(java.lang.String)` was removed
* `withDatabaseName(java.lang.String)` was removed
* `validate()` was removed

#### `models.CheckNameAvailabilityResponse` was modified

* `models.CheckNameAvailabilityResponse withReason(models.CheckNameAvailabilityReason)` -> `models.CheckNameAvailabilityResponse withReason(models.CheckNameAvailabilityReason)`
* `validate()` was removed
* `models.CheckNameAvailabilityResponse withMessage(java.lang.String)` -> `models.CheckNameAvailabilityResponse withMessage(java.lang.String)`
* `models.CheckNameAvailabilityResponse withNameAvailable(java.lang.Boolean)` -> `models.CheckNameAvailabilityResponse withNameAvailable(java.lang.Boolean)`

#### `models.HighAvailabilityForPatch` was modified

* `validate()` was removed

#### `models.NameProperty` was modified

* `NameProperty()` was changed to private access
* `withLocalizedValue(java.lang.String)` was removed
* `withValue(java.lang.String)` was removed
* `validate()` was removed

#### `models.MigrationResourceForPatch` was modified

* `validate()` was removed

#### `models.FastProvisioningEditionCapability` was modified

* `FastProvisioningEditionCapability()` was changed to private access
* `validate()` was removed

#### `models.SkuForPatch` was modified

* `validate()` was removed

#### `models.Storage` was modified

* `validate()` was removed

#### `models.UserIdentity` was modified

* `validate()` was removed

#### `models.OperationDisplay` was modified

* `OperationDisplay()` was changed to private access
* `validate()` was removed

#### `models.MaintenanceWindowForPatch` was modified

* `validate()` was removed

#### `models.PrivateLinkServiceConnectionState` was modified

* `validate()` was removed

#### `models.AuthConfigForPatch` was modified

* `validate()` was removed

#### `models.UserAssignedIdentity` was modified

* `validate()` was removed

#### `models.ObjectRecommendationPropertiesImplementationDetails` was modified

* `ObjectRecommendationPropertiesImplementationDetails()` was changed to private access
* `withMethod(java.lang.String)` was removed
* `validate()` was removed
* `withScript(java.lang.String)` was removed

#### `models.DelegatedSubnetUsage` was modified

* `DelegatedSubnetUsage()` was changed to private access
* `validate()` was removed

#### `models.MigrationStatus` was modified

* `MigrationStatus()` was changed to private access
* `validate()` was removed

#### `models.StorageMbCapability` was modified

* `StorageMbCapability()` was changed to private access
* `validate()` was removed

#### `models.SupportedFeature` was modified

* `SupportedFeature()` was changed to private access
* `validate()` was removed

#### `models.ServerSku` was modified

* `ServerSku()` was changed to private access
* `validate()` was removed
* `withName(java.lang.String)` was removed
* `withTier(models.SkuTier)` was removed

#### `models.PrivateEndpoint` was modified

* `validate()` was removed

#### `models.BackupStoreDetails` was modified

* `validate()` was removed

#### `models.AdministratorMicrosoftEntraAdd` was modified

* `validate()` was removed

#### `models.DatabaseMigrationState` was modified

* `DatabaseMigrationState()` was changed to private access
* `withStartedOn(java.time.OffsetDateTime)` was removed
* `withEndedOn(java.time.OffsetDateTime)` was removed
* `withFullLoadErroredTables(java.lang.Integer)` was removed
* `withMigrationState(models.MigrationDatabaseState)` was removed
* `withDatabaseName(java.lang.String)` was removed
* `withFullLoadQueuedTables(java.lang.Integer)` was removed
* `withCdcInsertCounter(java.lang.Integer)` was removed
* `withCdcDeleteCounter(java.lang.Integer)` was removed
* `withMigrationOperation(java.lang.String)` was removed
* `withFullLoadLoadingTables(java.lang.Integer)` was removed
* `withCdcUpdateCounter(java.lang.Integer)` was removed
* `validate()` was removed
* `withAppliedChanges(java.lang.Integer)` was removed
* `withFullLoadCompletedTables(java.lang.Integer)` was removed
* `withMessage(java.lang.String)` was removed
* `withLatency(java.lang.Integer)` was removed
* `withIncomingChanges(java.lang.Integer)` was removed

#### `models.CapabilityBase` was modified

* `validate()` was removed

#### `models.DataEncryption` was modified

* `withGeoBackupEncryptionKeyStatus(models.EncryptionKeyStatus)` was removed
* `withPrimaryEncryptionKeyStatus(models.EncryptionKeyStatus)` was removed
* `validate()` was removed

#### `models.RestartParameter` was modified

* `validate()` was removed

#### `models.ServerVersionCapability` was modified

* `ServerVersionCapability()` was changed to private access
* `validate()` was removed

#### `models.BackupForPatch` was modified

* `validate()` was removed
* `withGeoRedundantBackup(models.GeographicallyRedundantBackup)` was removed

#### `models.ValidationDetails` was modified

* `ValidationDetails()` was changed to private access
* `validate()` was removed
* `withStatus(models.ValidationState)` was removed
* `withValidationStartTimeInUtc(java.time.OffsetDateTime)` was removed
* `withServerLevelValidationDetails(java.util.List)` was removed
* `withValidationEndTimeInUtc(java.time.OffsetDateTime)` was removed
* `withDbLevelValidationDetails(java.util.List)` was removed

#### `models.ServerForPatch` was modified

* `withAdministratorLogin(java.lang.String)` was removed
* `validate()` was removed

#### `models.BackupsLongTermRetentionRequest` was modified

* `validate()` was removed

#### `models.Cluster` was modified

* `validate()` was removed

#### `models.VirtualEndpointResourceForPatch` was modified

* `validate()` was removed

#### `models.BackupRequestBase` was modified

* `validate()` was removed

#### `models.ServerSkuCapability` was modified

* `ServerSkuCapability()` was changed to private access
* `validate()` was removed

#### `models.ValidationMessage` was modified

* `ValidationMessage()` was changed to private access
* `withState(models.ValidationState)` was removed
* `validate()` was removed
* `withMessage(java.lang.String)` was removed

#### `models.BackupsLongTermRetentionsCheckPrerequisitesHeaders` was modified

* `withXMsRequestId(java.lang.String)` was removed
* `validate()` was removed

#### `models.ConfigurationForUpdate` was modified

* `validate()` was removed

#### `models.AdminCredentialsForPatch` was modified

* `validate()` was removed

#### `models.Operation` was modified

* `java.util.Map properties()` -> `models.OperationProperties properties()`

#### `models.MaintenanceWindow` was modified

* `validate()` was removed

#### `models.Network` was modified

* `validate()` was removed

#### `models.BackupSettings` was modified

* `validate()` was removed

#### `models.Sku` was modified

* `validate()` was removed

#### `models.MigrationSecretParametersForPatch` was modified

* `validate()` was removed

#### `models.ValidationSummaryItem` was modified

* `ValidationSummaryItem()` was changed to private access
* `withType(java.lang.String)` was removed
* `withState(models.ValidationState)` was removed
* `withMessages(java.util.List)` was removed
* `validate()` was removed

#### `models.LtrPreBackupRequest` was modified

* `validate()` was removed

#### `models.CheckNameAvailabilityRequest` was modified

* `validate()` was removed

#### `models.MigrationSecretParameters` was modified

* `validate()` was removed

#### `models.DbLevelValidationStatus` was modified

* `DbLevelValidationStatus()` was changed to private access
* `withStartedOn(java.time.OffsetDateTime)` was removed
* `withSummary(java.util.List)` was removed
* `validate()` was removed
* `withDatabaseName(java.lang.String)` was removed
* `withEndedOn(java.time.OffsetDateTime)` was removed

#### `models.StorageEditionCapability` was modified

* `StorageEditionCapability()` was changed to private access
* `validate()` was removed

#### `models.DbServerMetadata` was modified

* `DbServerMetadata()` was changed to private access
* `withStorageMb(java.lang.Integer)` was removed
* `withSku(models.ServerSku)` was removed
* `validate()` was removed
* `withVersion(java.lang.String)` was removed

#### `models.AdminCredentials` was modified

* `validate()` was removed

#### `models.ObjectRecommendationPropertiesAnalyzedWorkload` was modified

* `ObjectRecommendationPropertiesAnalyzedWorkload()` was changed to private access
* `withStartTime(java.time.OffsetDateTime)` was removed
* `withEndTime(java.time.OffsetDateTime)` was removed
* `validate()` was removed
* `withQueryCount(java.lang.Integer)` was removed

#### `models.AuthConfig` was modified

* `validate()` was removed

#### `models.MigrationSubstateDetails` was modified

* `MigrationSubstateDetails()` was changed to private access
* `validate()` was removed
* `withValidationDetails(models.ValidationDetails)` was removed
* `withDbDetails(java.util.Map)` was removed

#### `models.ServerEditionCapability` was modified

* `ServerEditionCapability()` was changed to private access
* `validate()` was removed

### Features Added

* `models.MigrateNetworkStatus` was added

* `models.LogSpecification` was added

* `models.OperationProperties` was added

* `models.NetworkMigrationState` was added

* `models.MetricSpecification` was added

* `models.ServiceSpecification` was added

* `models.TuningOptionsProperties` was added

#### `models.Servers` was modified

* `migrateNetworkMode(java.lang.String,java.lang.String,com.azure.core.util.Context)` was added
* `migrateNetworkMode(java.lang.String,java.lang.String)` was added

#### `models.TuningOptions` was modified

* `properties()` was added

#### `models.Server` was modified

* `migrateNetworkMode(com.azure.core.util.Context)` was added
* `migrateNetworkMode()` was added

## 2.0.0 (2025-11-21)

- Azure Resource Manager PostgreSql client library for Java. This package contains Microsoft Azure SDK for PostgreSql Management SDK. The Azure Database for PostgreSQL management API provides create, read, update, and delete functionality for Azure PostgreSQL resources including servers, databases, firewall rules, network configuration, security alert policies, log files and configurations with new business model. Package tag package-flexibleserver-2025-08-01. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Breaking Changes

#### Renamed Models

* `models.ServerHAState` -> `models.HighAvailabilityState`
* `models.AzureManagedDiskPerformanceTiers` -> `models.AzureManagedDiskPerformanceTier`
* `models.ServerVersion` -> `models.PostgresMajorVersion`
* `models.GeoRedundantBackupEnum` -> `models.GeographicallyRedundantBackup`
* `models.ReplicationPromoteOption` -> `models.ReadReplicaPromoteOption`
* `models.KeyStatusEnum` -> `models.EncryptionKeyStatus`
* `models.ArmServerKeyType` -> `models.DataEncryptionType`
* `models.PasswordAuthEnum` -> `models.PasswordBasedAuth`
* `models.ActiveDirectoryAuthEnum` -> `models.MicrosoftEntraAuth`
* `models.CancelEnum` -> `models.Cancel`
* `models.LogicalReplicationOnSourceDbEnum` -> `models.LogicalReplicationOnSourceServer`
* `models.TriggerCutoverEnum` -> `models.TriggerCutover`
* `models.StartDataMigrationEnum` -> `models.StartDataMigration`
* `models.OverwriteDbsInTargetEnum` -> `models.OverwriteDatabasesOnTargetServer`
* `models.MigrateRolesEnum` -> `models.MigrateRolesAndPermissions`
* `models.MigrationSubStateDetails` -> `models.MigrationSubstateDetails`
* `models.MigrationResource` (and related Definition/Update stage types) -> `models.Migration`
* `models.VirtualEndpointResource` (and related Definition/Update stage types) -> `models.VirtualEndpoint`
* `models.ServerThreatProtectionSettingsModel` (and related Definition/Update stage types) -> `models.AdvancedThreatProtectionSettingsModel`
* `models.ActiveDirectoryAdministrator` (and related Add/Definition/Update stage types & list/plural forms) -> `models.AdministratorMicrosoftEntra`

#### `models.Backup` was modified

* `withGeoRedundantBackup(models.GeoRedundantBackupEnum)` was removed
* `models.GeoRedundantBackupEnum geoRedundantBackup()` -> `models.GeographicallyRedundantBackup geoRedundantBackup()`

#### `models.Operations` was modified

* `models.OperationListResult list()` -> `com.azure.core.http.rest.PagedIterable list()`
* `listWithResponse(com.azure.core.util.Context)` was removed

#### `models.Server$Update` was modified

* `withAdministratorLogin(java.lang.String)` was removed
* `withAuthConfig(models.AuthConfig)` was removed
* `withMaintenanceWindow(models.MaintenanceWindow)` was removed
* `withHighAvailability(models.HighAvailability)` was removed
* `withCreateMode(models.CreateModeForUpdate)` was removed
* `withVersion(models.ServerVersion)` was removed
* `withSku(models.Sku)` was removed
* `withBackup(models.Backup)` was removed

#### `models.Server$Definition` was modified

* `withVersion(models.ServerVersion)` was removed

#### `PostgreSqlManager` was modified

* `getPrivateDnsZoneSuffixes()` was removed
* `locationBasedCapabilities()` was removed
* `administrators()` was removed
* `ltrBackupOperations()` was removed
* `checkNameAvailabilities()` was removed
* `checkNameAvailabilityWithLocations()` was removed
* `serverCapabilities()` was removed
* `flexibleServers()` was removed
* `logFiles()` was removed
* `backups()` was removed
* `privateEndpointConnectionOperations()` was removed
* `resourceProviders()` was removed

#### `models.HighAvailability` was modified

* `models.ServerHAState state()` -> `models.HighAvailabilityState state()`

#### `models.Migrations` was modified

* `getWithResponse(java.lang.String,java.lang.String,java.lang.String,java.lang.String,com.azure.core.util.Context)` was removed
* `models.MigrationResource getById(java.lang.String)` -> `models.Migration getById(java.lang.String)`
* `delete(java.lang.String,java.lang.String,java.lang.String,java.lang.String)` was removed
* `listByTargetServer(java.lang.String,java.lang.String,java.lang.String)` was removed
* `models.MigrationResource$DefinitionStages$Blank define(java.lang.String)` -> `models.Migration$DefinitionStages$Blank define(java.lang.String)`
* `listByTargetServer(java.lang.String,java.lang.String,java.lang.String,models.MigrationListFilter,com.azure.core.util.Context)` was removed
* `deleteWithResponse(java.lang.String,java.lang.String,java.lang.String,java.lang.String,com.azure.core.util.Context)` was removed
* `deleteById(java.lang.String)` was removed
* `deleteByIdWithResponse(java.lang.String,com.azure.core.util.Context)` was removed
* `get(java.lang.String,java.lang.String,java.lang.String,java.lang.String)` was removed

#### `models.Replica` was modified

* `models.ReplicationPromoteOption promoteOption()` -> `models.ReadReplicaPromoteOption promoteOption()`
* `withPromoteOption(models.ReplicationPromoteOption)` was removed

#### `models.MigrationResourceForPatch` was modified

* `models.CancelEnum cancel()` -> `models.Cancel cancel()`
* `models.LogicalReplicationOnSourceDbEnum setupLogicalReplicationOnSourceDbIfNeeded()` -> `models.LogicalReplicationOnSourceServer setupLogicalReplicationOnSourceDbIfNeeded()`
* `withCancel(models.CancelEnum)` was removed
* `withSecretParameters(models.MigrationSecretParameters)` was removed
* `withTriggerCutover(models.TriggerCutoverEnum)` was removed
* `withMigrateRoles(models.MigrateRolesEnum)` was removed
* `models.TriggerCutoverEnum triggerCutover()` -> `models.TriggerCutover triggerCutover()`
* `models.MigrationSecretParameters secretParameters()` -> `models.MigrationSecretParametersForPatch secretParameters()`
* `withStartDataMigration(models.StartDataMigrationEnum)` was removed
* `models.StartDataMigrationEnum startDataMigration()` -> `models.StartDataMigration startDataMigration()`
* `models.OverwriteDbsInTargetEnum overwriteDbsInTarget()` -> `models.OverwriteDatabasesOnTargetServer overwriteDbsInTarget()`
* `withSetupLogicalReplicationOnSourceDbIfNeeded(models.LogicalReplicationOnSourceDbEnum)` was removed
* `withOverwriteDbsInTarget(models.OverwriteDbsInTargetEnum)` was removed
* `models.MigrateRolesEnum migrateRoles()` -> `models.MigrateRolesAndPermissions migrateRoles()`

#### `models.Storage` was modified

* `models.AzureManagedDiskPerformanceTiers tier()` -> `models.AzureManagedDiskPerformanceTier tier()`
* `withTier(models.AzureManagedDiskPerformanceTiers)` was removed

#### `models.VirtualEndpoints` was modified

* `models.VirtualEndpointResource getById(java.lang.String)` -> `models.VirtualEndpoint getById(java.lang.String)`
* `models.VirtualEndpointResource get(java.lang.String,java.lang.String,java.lang.String)` -> `models.VirtualEndpoint get(java.lang.String,java.lang.String,java.lang.String)`
* `models.VirtualEndpointResource$DefinitionStages$Blank define(java.lang.String)` -> `models.VirtualEndpoint$DefinitionStages$Blank define(java.lang.String)`

#### `models.MigrationStatus` was modified

* `models.MigrationSubStateDetails currentSubStateDetails()` -> `models.MigrationSubstateDetails currentSubStateDetails()`

#### `models.DataEncryption` was modified

* `withGeoBackupEncryptionKeyStatus(models.KeyStatusEnum)` was removed
* `models.KeyStatusEnum geoBackupEncryptionKeyStatus()` -> `models.EncryptionKeyStatus geoBackupEncryptionKeyStatus()`
* `models.KeyStatusEnum primaryEncryptionKeyStatus()` -> `models.EncryptionKeyStatus primaryEncryptionKeyStatus()`
* `withType(models.ArmServerKeyType)` was removed
* `withPrimaryEncryptionKeyStatus(models.KeyStatusEnum)` was removed
* `models.ArmServerKeyType type()` -> `models.DataEncryptionType type()`

#### `models.Operation` was modified

* `Operation()` was removed
* `java.lang.Boolean isDataAction()` -> `java.lang.Boolean isDataAction()`
* `withIsDataAction(java.lang.Boolean)` was removed
* `toJson(com.azure.json.JsonWriter)` was removed
* `java.lang.String name()` -> `java.lang.String name()`
* `models.OperationOrigin origin()` -> `models.OperationOrigin origin()`
* `fromJson(com.azure.json.JsonReader)` was removed
* `validate()` was removed
* `models.OperationDisplay display()` -> `models.OperationDisplay display()`
* `java.util.Map properties()` -> `java.util.Map properties()`

#### `models.VirtualNetworkSubnetUsages` was modified

* `execute(java.lang.String,models.VirtualNetworkSubnetUsageParameter)` was removed
* `executeWithResponse(java.lang.String,models.VirtualNetworkSubnetUsageParameter,com.azure.core.util.Context)` was removed

#### `models.Server` was modified

* `models.ServerVersion version()` -> `models.PostgresMajorVersion version()`

#### `models.ServerThreatProtectionSettings` was modified

* `models.ServerThreatProtectionSettingsModel$DefinitionStages$Blank define(models.ThreatProtectionName)` -> `models.AdvancedThreatProtectionSettingsModel$DefinitionStages$Blank define(models.ThreatProtectionName)`
* `getByIdWithResponse(java.lang.String,com.azure.core.util.Context)` was removed
* `getById(java.lang.String)` was removed
* `listByServer(java.lang.String,java.lang.String)` was removed
* `getWithResponse(java.lang.String,java.lang.String,models.ThreatProtectionName,com.azure.core.util.Context)` was removed
* `get(java.lang.String,java.lang.String,models.ThreatProtectionName)` was removed
* `listByServer(java.lang.String,java.lang.String,com.azure.core.util.Context)` was removed

#### `models.AuthConfig` was modified

* `withPasswordAuth(models.PasswordAuthEnum)` was removed
* `withActiveDirectoryAuth(models.ActiveDirectoryAuthEnum)` was removed
* `models.PasswordAuthEnum passwordAuth()` -> `models.PasswordBasedAuth passwordAuth()`
* `models.ActiveDirectoryAuthEnum activeDirectoryAuth()` -> `models.MicrosoftEntraAuth activeDirectoryAuth()`

### Features Added

<Removed additive entries that are part of the above rename consolidations to reduce redundancy. Non-rename additions remain documented elsewhere.>

#### `models.Backup` was modified

* `withGeoRedundantBackup(models.GeographicallyRedundantBackup)` was added

#### `models.ServerVersionCapability` was modified

* `supportedFeatures()` was added

#### `models.Operations` was modified

* `list(com.azure.core.util.Context)` was added

#### `models.Server$Update` was modified

* `withSku(models.SkuForPatch)` was added
* `withAuthConfig(models.AuthConfigForPatch)` was added
* `withCluster(models.Cluster)` was added
* `withAvailabilityZone(java.lang.String)` was added
* `withMaintenanceWindow(models.MaintenanceWindowForPatch)` was added
* `withHighAvailability(models.HighAvailabilityForPatch)` was added
* `withBackup(models.BackupForPatch)` was added
* `withCreateMode(models.CreateModeForPatch)` was added
* `withVersion(models.PostgresMajorVersion)` was added

#### `models.Server$Definition` was modified

* `withCluster(models.Cluster)` was added
* `withVersion(models.PostgresMajorVersion)` was added

#### `PostgreSqlManager` was modified

* `advancedThreatProtectionSettings()` was added
* `capabilitiesByServers()` was added
* `administratorsMicrosoftEntras()` was added
* `quotaUsages()` was added
* `capabilitiesByLocations()` was added
* `nameAvailabilities()` was added
* `backupsAutomaticAndOnDemands()` was added
* `backupsLongTermRetentions()` was added
* `capturedLogs()` was added
* `tuningOptionsOperations()` was added
* `privateDnsZoneSuffixes()` was added

#### `models.Migrations` was modified

* `checkNameAvailability(java.lang.String,java.lang.String,fluent.models.MigrationNameAvailabilityInner)` was added
* `listByTargetServer(java.lang.String,java.lang.String,models.MigrationListFilter,com.azure.core.util.Context)` was added
* `checkNameAvailabilityWithResponse(java.lang.String,java.lang.String,fluent.models.MigrationNameAvailabilityInner,com.azure.core.util.Context)` was added
* `getWithResponse(java.lang.String,java.lang.String,java.lang.String,com.azure.core.util.Context)` was added
* `cancelWithResponse(java.lang.String,java.lang.String,java.lang.String,com.azure.core.util.Context)` was added
* `listByTargetServer(java.lang.String,java.lang.String)` was added
* `get(java.lang.String,java.lang.String,java.lang.String)` was added
* `cancel(java.lang.String,java.lang.String,java.lang.String)` was added

#### `models.Replica` was modified

* `withPromoteOption(models.ReadReplicaPromoteOption)` was added

#### `models.MigrationResourceForPatch` was modified

* `withOverwriteDbsInTarget(models.OverwriteDatabasesOnTargetServer)` was added
* `withCancel(models.Cancel)` was added
* `withTriggerCutover(models.TriggerCutover)` was added
* `withStartDataMigration(models.StartDataMigration)` was added
* `withSecretParameters(models.MigrationSecretParametersForPatch)` was added
* `withSetupLogicalReplicationOnSourceDbIfNeeded(models.LogicalReplicationOnSourceServer)` was added
* `withMigrateRoles(models.MigrateRolesAndPermissions)` was added

#### `models.Storage` was modified

* `withTier(models.AzureManagedDiskPerformanceTier)` was added

#### `models.UserAssignedIdentity` was modified

* `principalId()` was added
* `withPrincipalId(java.lang.String)` was added

#### `models.PrivateEndpointConnections` was modified

* `delete(java.lang.String,java.lang.String,java.lang.String)` was added
* `delete(java.lang.String,java.lang.String,java.lang.String,com.azure.core.util.Context)` was added
* `update(java.lang.String,java.lang.String,java.lang.String,fluent.models.PrivateEndpointConnectionInner)` was added
* `update(java.lang.String,java.lang.String,java.lang.String,fluent.models.PrivateEndpointConnectionInner,com.azure.core.util.Context)` was added

#### `models.DataEncryption` was modified

* `withGeoBackupEncryptionKeyStatus(models.EncryptionKeyStatus)` was added
* `withPrimaryEncryptionKeyStatus(models.EncryptionKeyStatus)` was added
* `withType(models.DataEncryptionType)` was added

#### `models.ServerSkuCapability` was modified

* `supportedFeatures()` was added
* `securityProfile()` was added

#### `models.Operation` was modified

* `innerModel()` was added

#### `models.VirtualNetworkSubnetUsages` was modified

* `list(java.lang.String,models.VirtualNetworkSubnetUsageParameter)` was added
* `listWithResponse(java.lang.String,models.VirtualNetworkSubnetUsageParameter,com.azure.core.util.Context)` was added

#### `models.Server` was modified

* `cluster()` was added

#### `models.AuthConfig` was modified

* `withPasswordAuth(models.PasswordBasedAuth)` was added
* `withActiveDirectoryAuth(models.MicrosoftEntraAuth)` was added

## 1.2.0-beta.1 (2025-05-16)

- Azure Resource Manager PostgreSql client library for Java. This package contains Microsoft Azure SDK for PostgreSql Management SDK. The Microsoft Azure management API provides create, read, update, and delete functionality for Azure PostgreSQL resources including servers, databases, firewall rules, VNET rules, security alert policies, log files and configurations with new business model. Package tag package-flexibleserver-2025-01-01-preview. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Breaking Changes

#### `models.OperationListResult` was modified

* `innerModel()` was removed
* `java.lang.String nextLink()` -> `java.lang.String nextLink()`
* `java.util.List value()` -> `java.util.List value()`

#### `models.Operation` was modified

* `toJson(com.azure.json.JsonWriter)` was removed
* `withIsDataAction(java.lang.Boolean)` was removed
* `java.util.Map properties()` -> `java.util.Map properties()`
* `java.lang.Boolean isDataAction()` -> `java.lang.Boolean isDataAction()`
* `java.lang.String name()` -> `java.lang.String name()`
* `models.OperationDisplay display()` -> `models.OperationDisplay display()`
* `models.OperationOrigin origin()` -> `models.OperationOrigin origin()`
* `validate()` was removed
* `fromJson(com.azure.json.JsonReader)` was removed

#### `models.Operations` was modified

* `listWithResponse(com.azure.core.util.Context)` was removed
* `models.OperationListResult list()` -> `com.azure.core.http.rest.PagedIterable list()`

### Features Added

* `models.SupportedFeatureStatusEnum` was added

* `models.QuotaUsages` was added

* `models.ConfigTuningRequestParameter` was added

* `models.TuningOptionsListResult` was added

* `models.SessionResource` was added

* `models.QuotaUsage` was added

* `models.IndexRecommendationListResult` was added

* `models.ImpactRecord` was added

* `models.SessionDetailsListResult` was added

* `models.QuotaUsagesListResult` was added

* `models.NameProperty` was added

* `models.IndexRecommendationResourcePropertiesAnalyzedWorkload` was added

* `models.TuningOptions` was added

* `models.IndexRecommendationDetails` was added

* `models.IndexRecommendationResource` was added

* `models.RecommendationTypeEnum` was added

* `models.SupportedFeature` was added

* `models.IndexRecommendationResourcePropertiesImplementationDetails` was added

* `models.SessionsListResult` was added

* `models.RecommendationType` was added

* `models.TuningOptionEnum` was added

* `models.TuningConfigurations` was added

* `models.Cluster` was added

* `models.TuningIndexes` was added

* `models.TuningOptionsResource` was added

* `models.SessionDetailsResource` was added

#### `models.OperationListResult` was modified

* `validate()` was added
* `toJson(com.azure.json.JsonWriter)` was added
* `withValue(java.util.List)` was added
* `fromJson(com.azure.json.JsonReader)` was added
* `withNextLink(java.lang.String)` was added

#### `models.UserAssignedIdentity` was modified

* `withPrincipalId(java.lang.String)` was added
* `principalId()` was added

#### `models.ServerForUpdate` was modified

* `withCluster(models.Cluster)` was added
* `cluster()` was added

#### `models.FlexibleServerCapability` was modified

* `supportedFeatures()` was added

#### `models.ServerVersionCapability` was modified

* `supportedFeatures()` was added

#### `models.ServerSkuCapability` was modified

* `securityProfile()` was added
* `supportedFeatures()` was added

#### `models.Operation` was modified

* `innerModel()` was added

#### `models.Operations` was modified

* `list(com.azure.core.util.Context)` was added

#### `models.Server$Update` was modified

* `withCluster(models.Cluster)` was added

#### `models.Server` was modified

* `cluster()` was added

#### `models.Server$Definition` was modified

* `withCluster(models.Cluster)` was added

#### `PostgreSqlManager` was modified

* `tuningIndexes()` was added
* `quotaUsages()` was added
* `tuningOptions()` was added
* `tuningConfigurations()` was added

## 1.1.0 (2025-01-06)

- Azure Resource Manager PostgreSql client library for Java. This package contains Microsoft Azure SDK for PostgreSql Management SDK. The Microsoft Azure management API provides create, read, update, and delete functionality for Azure PostgreSQL resources including servers, databases, firewall rules, VNET rules, security alert policies, log files and configurations with new business model. Package tag package-flexibleserver-2024-08-01. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Breaking Changes

#### `models.NodeTypeCapability` was removed

#### `models.StorageMBCapability` was removed

#### `models.HyperscaleNodeEditionCapability` was removed

#### `models.CapabilityProperties` was removed

#### `models.VcoreCapability` was removed

#### `models.StorageTierCapability` was modified

* `tierName()` was removed
* `java.lang.Long iops()` -> `java.lang.Integer iops()`
* `isBaseline()` was removed
* `java.lang.String status()` -> `models.CapabilityStatus status()`

#### `models.FastProvisioningEditionCapability` was modified

* `java.lang.Long supportedStorageGb()` -> `java.lang.Integer supportedStorageGb()`

#### `models.ServerVersionCapability` was modified

* `supportedVcores()` was removed
* `java.lang.String status()` -> `models.CapabilityStatus status()`

#### `models.FlexibleServerEditionCapability` was modified

* `supportedServerVersions()` was removed
* `java.lang.String status()` -> `models.CapabilityStatus status()`

#### `models.StorageEditionCapability` was modified

* `supportedStorageMB()` was removed
* `java.lang.String status()` -> `models.CapabilityStatus status()`

### Features Added

* `models.ServerThreatProtectionSettingsModel$UpdateStages` was added

* `models.ExecutionStatus` was added

* `models.MigrationResource$Definition` was added

* `models.LogFiles` was added

* `models.ThreatProtectionState` was added

* `models.MigrationResourceListResult` was added

* `models.ServerThreatProtectionSettingsModel` was added

* `models.LtrBackupResponse` was added

* `models.MigrationOption` was added

* `models.PrivateLinkResource` was added

* `models.Migrations` was added

* `models.Replica` was added

* `models.ServerThreatProtectionSettingsModel$Update` was added

* `models.MigrationMode` was added

* `models.LtrBackupRequest` was added

* `models.FlexibleServersTriggerLtrPreBackupResponse` was added

* `models.ZoneRedundantHaSupportedEnum` was added

* `models.ValidationState` was added

* `models.ReadReplicaPromoteMode` was added

* `models.PrivateEndpointConnectionProvisioningState` was added

* `models.MigrationResourceForPatch` was added

* `models.ServerThreatProtectionListResult` was added

* `models.RestrictedEnum` was added

* `models.PrivateLinkResources` was added

* `models.VirtualEndpoints` was added

* `models.OverwriteDbsInTargetEnum` was added

* `models.VirtualEndpointResource$Definition` was added

* `models.MigrationState` was added

* `models.CapabilityStatus` was added

* `models.AzureManagedDiskPerformanceTiers` was added

* `models.StorageAutoGrowthSupportedEnum` was added

* `models.PrivateLinkServiceConnectionState` was added

* `models.MigrationResource$Update` was added

* `models.VirtualEndpointResource$Update` was added

* `models.ResourceProviders` was added

* `models.PrivateLinkResourceListResult` was added

* `models.MigrationStatus` was added

* `models.PrivateEndpointConnections` was added

* `models.StartDataMigrationEnum` was added

* `models.ZoneRedundantHaAndGeoBackupSupportedEnum` was added

* `models.StorageMbCapability` was added

* `models.OnlineResizeSupportedEnum` was added

* `models.MigrationNameAvailabilityResource` was added

* `models.ServerSku` was added

* `models.ThreatProtectionName` was added

* `models.PrivateEndpoint` was added

* `models.BackupStoreDetails` was added

* `models.ServerThreatProtectionSettingsModel$Definition` was added

* `models.MigrationResource$UpdateStages` was added

* `models.FlexibleServers` was added

* `models.LogicalReplicationOnSourceDbEnum` was added

* `models.MigrationDbState` was added

* `models.KeyStatusEnum` was added

* `models.CancelEnum` was added

* `models.MigrationListFilter` was added

* `models.FlexibleServerCapability` was added

* `models.ReplicationState` was added

* `models.PrivateEndpointServiceConnectionStatus` was added

* `models.CapabilityBase` was added

* `models.MigrationNameAvailabilityReason` was added

* `models.LtrBackupOperations` was added

* `models.LtrServerBackupOperation` was added

* `models.ServerCapabilities` was added

* `models.ValidationDetails` was added

* `models.ReplicationPromoteOption` was added

* `models.FastProvisioningSupportedEnum` was added

* `models.LogFile` was added

* `models.VirtualEndpointResourceForPatch` was added

* `models.BackupRequestBase` was added

* `models.ServerSkuCapability` was added

* `models.StorageType` was added

* `models.ValidationMessage` was added

* `models.VirtualEndpointResource` was added

* `models.SourceType` was added

* `models.LogFileListResult` was added

* `models.StorageAutoGrow` was added

* `models.PrivateEndpointConnectionOperations` was added

* `models.VirtualEndpointsListResult` was added

* `models.BackupSettings` was added

* `models.MigrationSubStateDetails` was added

* `models.LtrServerBackupOperationList` was added

* `models.PrivateEndpointConnectionListResult` was added

* `models.DbMigrationStatus` was added

* `models.MigrateRolesEnum` was added

* `models.ValidationSummaryItem` was added

* `models.LtrPreBackupRequest` was added

* `models.LtrPreBackupResponse` was added

* `models.ServerThreatProtectionSettingsModel$DefinitionStages` was added

* `models.MigrationResource` was added

* `models.HaMode` was added

* `models.GeoBackupSupportedEnum` was added

* `models.MigrationSecretParameters` was added

* `models.TriggerCutoverEnum` was added

* `models.VirtualEndpointType` was added

* `models.DbLevelValidationStatus` was added

* `models.ServerThreatProtectionSettings` was added

* `models.MigrationResource$DefinitionStages` was added

* `models.MigrationSubState` was added

* `models.PrivateEndpointConnection` was added

* `models.VirtualEndpointResource$DefinitionStages` was added

* `models.DbServerMetadata` was added

* `models.FlexibleServersTriggerLtrPreBackupHeaders` was added

* `models.AdminCredentials` was added

* `models.VirtualEndpointResource$UpdateStages` was added

* `models.SslMode` was added

#### `models.Backup` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.StorageTierCapability` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `reason()` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.HighAvailability` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.VirtualNetworkSubnetUsageParameter` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.Backups` was modified

* `delete(java.lang.String,java.lang.String,java.lang.String,com.azure.core.util.Context)` was added
* `create(java.lang.String,java.lang.String,java.lang.String,com.azure.core.util.Context)` was added
* `create(java.lang.String,java.lang.String,java.lang.String)` was added
* `delete(java.lang.String,java.lang.String,java.lang.String)` was added

#### `models.ActiveDirectoryAdministratorAdd` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.CheckNameAvailabilityResponse` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.FastProvisioningEditionCapability` was modified

* `toJson(com.azure.json.JsonWriter)` was added
* `supportedTier()` was added
* `status()` was added
* `reason()` was added
* `serverCount()` was added
* `fromJson(com.azure.json.JsonReader)` was added

#### `models.Storage` was modified

* `withThroughput(java.lang.Integer)` was added
* `withAutoGrow(models.StorageAutoGrow)` was added
* `toJson(com.azure.json.JsonWriter)` was added
* `withTier(models.AzureManagedDiskPerformanceTiers)` was added
* `iops()` was added
* `autoGrow()` was added
* `withType(models.StorageType)` was added
* `fromJson(com.azure.json.JsonReader)` was added
* `tier()` was added
* `withIops(java.lang.Integer)` was added
* `throughput()` was added
* `type()` was added

#### `models.UserIdentity` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.OperationDisplay` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.UserAssignedIdentity` was modified

* `toJson(com.azure.json.JsonWriter)` was added
* `fromJson(com.azure.json.JsonReader)` was added

#### `models.DelegatedSubnetUsage` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.ServerForUpdate` was modified

* `replica()` was added
* `withAdministratorLogin(java.lang.String)` was added
* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added
* `administratorLogin()` was added
* `withReplica(models.Replica)` was added

#### `models.DatabaseListResult` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.FirewallRuleListResult` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.DataEncryption` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `withPrimaryEncryptionKeyStatus(models.KeyStatusEnum)` was added
* `geoBackupEncryptionKeyStatus()` was added
* `geoBackupUserAssignedIdentityId()` was added
* `geoBackupKeyUri()` was added
* `toJson(com.azure.json.JsonWriter)` was added
* `withGeoBackupEncryptionKeyStatus(models.KeyStatusEnum)` was added
* `primaryEncryptionKeyStatus()` was added
* `withGeoBackupKeyUri(java.lang.String)` was added
* `withGeoBackupUserAssignedIdentityId(java.lang.String)` was added

#### `models.RestartParameter` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.ServerVersionCapability` was modified

* `toJson(com.azure.json.JsonWriter)` was added
* `reason()` was added
* `fromJson(com.azure.json.JsonReader)` was added

#### `models.AdministratorListResult` was modified

* `toJson(com.azure.json.JsonWriter)` was added
* `fromJson(com.azure.json.JsonReader)` was added

#### `models.FlexibleServerEditionCapability` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `reason()` was added
* `supportedServerSkus()` was added
* `toJson(com.azure.json.JsonWriter)` was added
* `defaultSkuName()` was added

#### `models.CapabilitiesListResult` was modified

* `toJson(com.azure.json.JsonWriter)` was added
* `fromJson(com.azure.json.JsonReader)` was added

#### `models.ConfigurationForUpdate` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.Operation` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.ServerBackupListResult` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.MaintenanceWindow` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.Network` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `withPublicNetworkAccess(models.ServerPublicNetworkAccessState)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.Sku` was modified

* `toJson(com.azure.json.JsonWriter)` was added
* `fromJson(com.azure.json.JsonReader)` was added

#### `models.ConfigurationListResult` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.CheckNameAvailabilityRequest` was modified

* `toJson(com.azure.json.JsonWriter)` was added
* `fromJson(com.azure.json.JsonReader)` was added

#### `models.Server$Update` was modified

* `withReplica(models.Replica)` was added
* `withAdministratorLogin(java.lang.String)` was added

#### `models.Server` was modified

* `replica()` was added
* `privateEndpointConnections()` was added

#### `models.ServerListResult` was modified

* `toJson(com.azure.json.JsonWriter)` was added
* `fromJson(com.azure.json.JsonReader)` was added

#### `models.StorageEditionCapability` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `reason()` was added
* `toJson(com.azure.json.JsonWriter)` was added
* `supportedStorageMb()` was added
* `defaultStorageSizeMb()` was added

#### `models.AuthConfig` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `PostgreSqlManager` was modified

* `serverThreatProtectionSettings()` was added
* `privateEndpointConnections()` was added
* `migrations()` was added
* `privateEndpointConnectionOperations()` was added
* `logFiles()` was added
* `virtualEndpoints()` was added
* `resourceProviders()` was added
* `flexibleServers()` was added
* `serverCapabilities()` was added
* `ltrBackupOperations()` was added
* `privateLinkResources()` was added

## 1.1.0-beta.4 (2024-12-06)

- Azure Resource Manager PostgreSql client library for Java. This package contains Microsoft Azure SDK for PostgreSql Management SDK. The Microsoft Azure management API provides create, read, update, and delete functionality for Azure PostgreSQL resources including servers, databases, firewall rules, VNET rules, security alert policies, log files and configurations with new business model. Package tag package-flexibleserver-2023-12-01-preview. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Breaking Changes

#### Serialization/Deserialization change

- `Jackson` is removed from dependency and no longer supported.

##### Migration Guide

If you are using `Jackson`/`ObjectMapper` for manual serialization/deserialization, configure your `ObjectMapper` for backward compatibility:
```java
objectMapper.registerModule(com.azure.core.serializer.json.jackson.JacksonJsonProvider.getJsonSerializableDatabindModule());
```

### Features Added

#### `models.StorageTierCapability` was modified

* `status()` was added
* `reason()` was added

#### `models.FastProvisioningEditionCapability` was modified

* `reason()` was added
* `status()` was added

#### `models.StorageMbCapability` was modified

* `status()` was added
* `reason()` was added

#### `models.ServerVersionCapability` was modified

* `reason()` was added
* `status()` was added

#### `models.FlexibleServerEditionCapability` was modified

* `status()` was added
* `reason()` was added

#### `models.ServerSkuCapability` was modified

* `status()` was added
* `reason()` was added

#### `models.StorageEditionCapability` was modified

* `status()` was added
* `reason()` was added

## 1.1.0-beta.3 (2024-04-18)

- Azure Resource Manager PostgreSql client library for Java. This package contains Microsoft Azure SDK for PostgreSql Management SDK. The Microsoft Azure management API provides create, read, update, and delete functionality for Azure PostgreSQL resources including servers, databases, firewall rules, VNET rules, security alert policies, log files and configurations with new business model. Package tag package-flexibleserver-2023-12-01-preview. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Features Added

* `models.MigrateRolesEnum` was added

#### `models.MigrationResource$Definition` was modified

* `withMigrateRoles(models.MigrateRolesEnum)` was added
* `withMigrationInstanceResourceId(java.lang.String)` was added

#### `models.MigrationResourceForPatch` was modified

* `migrateRoles()` was added
* `withMigrateRoles(models.MigrateRolesEnum)` was added

#### `models.MigrationResource$Update` was modified

* `withMigrateRoles(models.MigrateRolesEnum)` was added

#### `models.MigrationResource` was modified

* `migrateRoles()` was added
* `migrationInstanceResourceId()` was added

## 1.1.0-beta.2 (2024-01-22)

- Azure Resource Manager PostgreSql client library for Java. This package contains Microsoft Azure SDK for PostgreSql Management SDK. The Microsoft Azure management API provides create, read, update, and delete functionality for Azure PostgreSQL resources including servers, databases, firewall rules, VNET rules, security alert policies, log files and configurations with new business model. Package tag package-flexibleserver-2023-06-01-preview. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

## 1.1.0-beta.1 (2023-11-14)

- Azure Resource Manager PostgreSql client library for Java. This package contains Microsoft Azure SDK for PostgreSql Management SDK. The Microsoft Azure management API provides create, read, update, and delete functionality for Azure PostgreSQL resources including servers, databases, firewall rules, VNET rules, security alert policies, log files and configurations with new business model. Package tag package-flexibleserver-2023-06-01-preview. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Breaking Changes

* `models.NodeTypeCapability` was removed

* `models.StorageMBCapability` was removed

* `models.HyperscaleNodeEditionCapability` was removed

* `models.CapabilityProperties` was removed

* `models.VcoreCapability` was removed

#### `models.StorageTierCapability` was modified

* `status()` was removed
* `isBaseline()` was removed
* `tierName()` was removed
* `java.lang.Long iops()` -> `java.lang.Integer iops()`

#### `models.FastProvisioningEditionCapability` was modified

* `java.lang.Long supportedStorageGb()` -> `java.lang.Integer supportedStorageGb()`

#### `models.ServerVersionCapability` was modified

* `status()` was removed
* `supportedVcores()` was removed

#### `models.FlexibleServerEditionCapability` was modified

* `supportedServerVersions()` was removed
* `status()` was removed

#### `models.StorageEditionCapability` was modified

* `status()` was removed
* `supportedStorageMB()` was removed

### Features Added

* `models.QuotaUsages` was added

* `models.ServerThreatProtectionSettingsModel$UpdateStages` was added

* `models.ExecutionStatus` was added

* `models.MigrationResource$Definition` was added

* `models.LogFiles` was added

* `models.ThreatProtectionState` was added

* `models.QuotaUsage` was added

* `models.MigrationResourceListResult` was added

* `models.ServerThreatProtectionSettingsModel` was added

* `models.LtrBackupResponse` was added

* `models.MigrationOption` was added

* `models.PrivateLinkResource` was added

* `models.Migrations` was added

* `models.Replica` was added

* `models.ServerThreatProtectionSettingsModel$Update` was added

* `models.MigrationMode` was added

* `models.QuotaUsagesListResult` was added

* `models.LtrBackupRequest` was added

* `models.FlexibleServersTriggerLtrPreBackupResponse` was added

* `models.ZoneRedundantHaSupportedEnum` was added

* `models.NameProperty` was added

* `models.ValidationState` was added

* `models.ReadReplicaPromoteMode` was added

* `models.PrivateEndpointConnectionProvisioningState` was added

* `models.MigrationResourceForPatch` was added

* `models.ServerThreatProtectionListResult` was added

* `models.RestrictedEnum` was added

* `models.PrivateLinkResources` was added

* `models.VirtualEndpoints` was added

* `models.OverwriteDbsInTargetEnum` was added

* `models.VirtualEndpointResource$Definition` was added

* `models.MigrationState` was added

* `models.CapabilityStatus` was added

* `models.AzureManagedDiskPerformanceTiers` was added

* `models.StorageAutoGrowthSupportedEnum` was added

* `models.PrivateLinkServiceConnectionState` was added

* `models.MigrationResource$Update` was added

* `models.VirtualEndpointResource$Update` was added

* `models.ResourceProviders` was added

* `models.PrivateLinkResourceListResult` was added

* `models.MigrationStatus` was added

* `models.PrivateEndpointConnections` was added

* `models.StartDataMigrationEnum` was added

* `models.ZoneRedundantHaAndGeoBackupSupportedEnum` was added

* `models.StorageMbCapability` was added

* `models.OnlineResizeSupportedEnum` was added

* `models.MigrationNameAvailabilityResource` was added

* `models.ServerSku` was added

* `models.ThreatProtectionName` was added

* `models.PrivateEndpoint` was added

* `models.BackupStoreDetails` was added

* `models.ServerThreatProtectionSettingsModel$Definition` was added

* `models.MigrationResource$UpdateStages` was added

* `models.FlexibleServers` was added

* `models.LogicalReplicationOnSourceDbEnum` was added

* `models.MigrationDbState` was added

* `models.KeyStatusEnum` was added

* `models.CancelEnum` was added

* `models.MigrationListFilter` was added

* `models.FlexibleServerCapability` was added

* `models.ReplicationState` was added

* `models.PrivateEndpointServiceConnectionStatus` was added

* `models.CapabilityBase` was added

* `models.MigrationNameAvailabilityReason` was added

* `models.LtrBackupOperations` was added

* `models.LtrServerBackupOperation` was added

* `models.ServerCapabilities` was added

* `models.ValidationDetails` was added

* `models.ReplicationPromoteOption` was added

* `models.FastProvisioningSupportedEnum` was added

* `models.LogFile` was added

* `models.VirtualEndpointResourceForPatch` was added

* `models.BackupRequestBase` was added

* `models.ServerSkuCapability` was added

* `models.StorageType` was added

* `models.ValidationMessage` was added

* `models.VirtualEndpointResource` was added

* `models.SourceType` was added

* `models.LogFileListResult` was added

* `models.StorageAutoGrow` was added

* `models.PrivateEndpointConnectionOperations` was added

* `models.VirtualEndpointsListResult` was added

* `models.BackupSettings` was added

* `models.MigrationSubStateDetails` was added

* `models.LtrServerBackupOperationList` was added

* `models.PrivateEndpointConnectionListResult` was added

* `models.DbMigrationStatus` was added

* `models.ValidationSummaryItem` was added

* `models.LtrPreBackupRequest` was added

* `models.LtrPreBackupResponse` was added

* `models.ServerThreatProtectionSettingsModel$DefinitionStages` was added

* `models.MigrationResource` was added

* `models.HaMode` was added

* `models.GeoBackupSupportedEnum` was added

* `models.MigrationSecretParameters` was added

* `models.TriggerCutoverEnum` was added

* `models.VirtualEndpointType` was added

* `models.DbLevelValidationStatus` was added

* `models.ServerThreatProtectionSettings` was added

* `models.MigrationResource$DefinitionStages` was added

* `models.MigrationSubState` was added

* `models.PrivateEndpointConnection` was added

* `models.VirtualEndpointResource$DefinitionStages` was added

* `models.DbServerMetadata` was added

* `models.FlexibleServersTriggerLtrPreBackupHeaders` was added

* `models.AdminCredentials` was added

* `models.VirtualEndpointResource$UpdateStages` was added

* `models.SslMode` was added

#### `models.FastProvisioningEditionCapability` was modified

* `supportedTier()` was added
* `serverCount()` was added

#### `models.Storage` was modified

* `withAutoGrow(models.StorageAutoGrow)` was added
* `iops()` was added
* `tier()` was added
* `withType(models.StorageType)` was added
* `throughput()` was added
* `withThroughput(java.lang.Integer)` was added
* `withTier(models.AzureManagedDiskPerformanceTiers)` was added
* `type()` was added
* `withIops(java.lang.Integer)` was added
* `autoGrow()` was added

#### `models.ServerForUpdate` was modified

* `replica()` was added
* `withReplica(models.Replica)` was added

#### `models.DataEncryption` was modified

* `geoBackupKeyUri()` was added
* `primaryEncryptionKeyStatus()` was added
* `withGeoBackupEncryptionKeyStatus(models.KeyStatusEnum)` was added
* `withGeoBackupUserAssignedIdentityId(java.lang.String)` was added
* `geoBackupEncryptionKeyStatus()` was added
* `withGeoBackupKeyUri(java.lang.String)` was added
* `geoBackupUserAssignedIdentityId()` was added
* `withPrimaryEncryptionKeyStatus(models.KeyStatusEnum)` was added

#### `models.FlexibleServerEditionCapability` was modified

* `defaultSkuName()` was added
* `supportedServerSkus()` was added

#### `models.Network` was modified

* `withPublicNetworkAccess(models.ServerPublicNetworkAccessState)` was added

#### `models.Server$Update` was modified

* `withReplica(models.Replica)` was added

#### `models.Server` was modified

* `privateEndpointConnections()` was added
* `replica()` was added

#### `models.StorageEditionCapability` was modified

* `defaultStorageSizeMb()` was added
* `supportedStorageMb()` was added

#### `PostgreSqlManager` was modified

* `resourceProviders()` was added
* `flexibleServers()` was added
* `logFiles()` was added
* `privateEndpointConnectionOperations()` was added
* `migrations()` was added
* `serverThreatProtectionSettings()` was added
* `privateEndpointConnections()` was added
* `serverCapabilities()` was added
* `privateLinkResources()` was added
* `ltrBackupOperations()` was added
* `virtualEndpoints()` was added
* `quotaUsages()` was added

## 1.0.0 (2023-10-11)

- Azure Resource Manager PostgreSql client library for Java. This package contains Microsoft Azure SDK for PostgreSql Management SDK. The Microsoft Azure management API provides create, read, update, and delete functionality for Azure PostgreSQL resources including servers, databases, firewall rules, VNET rules, security alert policies, log files and configurations with new business model. Package tag package-flexibleserver-2022-12-01. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

## 1.0.0-beta.7 (2023-06-26)

- Azure Resource Manager PostgreSql client library for Java. This package contains Microsoft Azure SDK for PostgreSql Management SDK. The Microsoft Azure management API provides create, read, update, and delete functionality for Azure PostgreSQL resources including servers, databases, firewall rules, VNET rules, security alert policies, log files and configurations with new business model. Package tag package-flexibleserver-2023-03-01-preview. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Breaking Changes

* `models.NodeTypeCapability` was removed

* `models.StorageMBCapability` was removed

* `models.HyperscaleNodeEditionCapability` was removed

* `models.CapabilityProperties` was removed

* `models.VcoreCapability` was removed

#### `models.StorageTierCapability` was modified

* `isBaseline()` was removed
* `status()` was removed
* `java.lang.Long iops()` -> `java.lang.Integer iops()`
* `tierName()` was removed

#### `models.FastProvisioningEditionCapability` was modified

* `java.lang.Long supportedStorageGb()` -> `java.lang.Integer supportedStorageGb()`

#### `models.ServerVersionCapability` was modified

* `supportedVcores()` was removed
* `status()` was removed

#### `models.FlexibleServerEditionCapability` was modified

* `supportedServerVersions()` was removed
* `status()` was removed

#### `models.StorageEditionCapability` was modified

* `supportedStorageMB()` was removed
* `status()` was removed

#### `models.Server$Definition` was modified

* `withReplicaCapacity(java.lang.Integer)` was removed

### Features Added

* `models.ExecutionStatus` was added

* `models.MigrationResource$Definition` was added

* `models.LogFiles` was added

* `models.MigrationResourceListResult` was added

* `models.LtrBackupResponse` was added

* `models.Migrations` was added

* `models.MigrationMode` was added

* `models.LtrBackupRequest` was added

* `models.FlexibleServersTriggerLtrPreBackupResponse` was added

* `models.ZoneRedundantHaSupportedEnum` was added

* `models.MigrationResourceForPatch` was added

* `models.RestrictedEnum` was added

* `models.OverwriteDbsInTargetEnum` was added

* `models.MigrationState` was added

* `models.CapabilityStatus` was added

* `models.AzureManagedDiskPerformanceTiers` was added

* `models.StorageAutoGrowthSupportedEnum` was added

* `models.MigrationResource$Update` was added

* `models.ResourceProviders` was added

* `models.MigrationStatus` was added

* `models.StartDataMigrationEnum` was added

* `models.ZoneRedundantHaAndGeoBackupSupportedEnum` was added

* `models.StorageMbCapability` was added

* `models.OnlineResizeSupportedEnum` was added

* `models.MigrationNameAvailabilityResource` was added

* `models.ServerSku` was added

* `models.BackupStoreDetails` was added

* `models.MigrationResource$UpdateStages` was added

* `models.FlexibleServers` was added

* `models.LogicalReplicationOnSourceDbEnum` was added

* `models.KeyStatusEnum` was added

* `models.CancelEnum` was added

* `models.MigrationListFilter` was added

* `models.FlexibleServerCapability` was added

* `models.CapabilityBase` was added

* `models.MigrationNameAvailabilityReason` was added

* `models.LtrBackupOperations` was added

* `models.LtrServerBackupOperation` was added

* `models.ServerCapabilities` was added

* `models.FastProvisioningSupportedEnum` was added

* `models.LogFile` was added

* `models.BackupRequestBase` was added

* `models.ServerSkuCapability` was added

* `models.LogFileListResult` was added

* `models.StorageAutoGrow` was added

* `models.BackupSettings` was added

* `models.MigrationSubStateDetails` was added

* `models.LtrServerBackupOperationList` was added

* `models.LtrPreBackupRequest` was added

* `models.LtrPreBackupResponse` was added

* `models.MigrationResource` was added

* `models.HaMode` was added

* `models.GeoBackupSupportedEnum` was added

* `models.MigrationSecretParameters` was added

* `models.TriggerCutoverEnum` was added

* `models.MigrationResource$DefinitionStages` was added

* `models.MigrationSubState` was added

* `models.DbServerMetadata` was added

* `models.FlexibleServersTriggerLtrPreBackupHeaders` was added

* `models.AdminCredentials` was added

#### `models.FastProvisioningEditionCapability` was modified

* `serverCount()` was added
* `supportedTier()` was added

#### `models.Storage` was modified

* `withTier(models.AzureManagedDiskPerformanceTiers)` was added
* `autoGrow()` was added
* `iops()` was added
* `withAutoGrow(models.StorageAutoGrow)` was added
* `tier()` was added

#### `models.UserAssignedIdentity` was modified

* `tenantId()` was added

#### `models.ServerForUpdate` was modified

* `network()` was added
* `withNetwork(models.Network)` was added

#### `models.DataEncryption` was modified

* `withPrimaryEncryptionKeyStatus(models.KeyStatusEnum)` was added
* `withGeoBackupUserAssignedIdentityId(java.lang.String)` was added
* `withGeoBackupKeyUri(java.lang.String)` was added
* `geoBackupUserAssignedIdentityId()` was added
* `withGeoBackupEncryptionKeyStatus(models.KeyStatusEnum)` was added
* `geoBackupEncryptionKeyStatus()` was added
* `geoBackupKeyUri()` was added
* `primaryEncryptionKeyStatus()` was added

#### `models.FlexibleServerEditionCapability` was modified

* `defaultSkuName()` was added
* `supportedServerSkus()` was added

#### `models.Server$Update` was modified

* `withNetwork(models.Network)` was added

#### `models.StorageEditionCapability` was modified

* `defaultStorageSizeMb()` was added
* `supportedStorageMb()` was added

#### `PostgreSqlManager` was modified

* `serverCapabilities()` was added
* `flexibleServers()` was added
* `ltrBackupOperations()` was added
* `logFiles()` was added
* `migrations()` was added
* `resourceProviders()` was added

## 1.0.0-beta.6 (2023-05-19)

- Azure Resource Manager PostgreSql client library for Java. This package contains Microsoft Azure SDK for PostgreSql Management SDK. The Microsoft Azure management API provides create, read, update, and delete functionality for Azure PostgreSQL resources including servers, databases, firewall rules, VNET rules, security alert policies, log files and configurations with new business model. Package tag package-flexibleserver-2022-12-01. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

## 1.0.0-beta.5 (2023-01-11)

- Azure Resource Manager PostgreSql client library for Java. This package contains Microsoft Azure SDK for PostgreSql Management SDK. The Microsoft Azure management API provides create, read, update, and delete functionality for Azure PostgreSQL resources including servers, databases, firewall rules, VNET rules, security alert policies, log files and configurations with new business model. Package tag package-flexibleserver-2022-12-01. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Breaking Changes

* `models.NameAvailabilityRequest` was removed

#### `models.CheckNameAvailabilities` was modified

* `executeWithResponse(models.NameAvailabilityRequest,com.azure.core.util.Context)` was removed
* `execute(models.NameAvailabilityRequest)` was removed

#### `models.Servers` was modified

* `restart(java.lang.String,java.lang.String,models.RestartParameter)` was removed

#### `models.Server` was modified

* `tagsPropertiesTags()` was removed
* `restart(models.RestartParameter)` was removed

#### `models.ServerForUpdate` was modified

* `location()` was removed
* `withLocation(java.lang.String)` was removed

#### `models.Server$Definition` was modified

* `withTagsPropertiesTags(java.util.Map)` was removed

### Features Added

* `models.ReplicationRole` was added

* `models.StorageTierCapability` was added

* `models.ActiveDirectoryAdministrator$DefinitionStages` was added

* `models.DataEncryption` was added

* `models.ServerBackup` was added

* `models.AdministratorListResult` was added

* `models.CheckNameAvailabilityWithLocations` was added

* `models.Backups` was added

* `models.ActiveDirectoryAdministratorAdd` was added

* `models.CheckNameAvailabilityResponse` was added

* `models.Origin` was added

* `models.Administrators` was added

* `models.ConfigurationForUpdate` was added

* `models.ServerBackupListResult` was added

* `models.FastProvisioningEditionCapability` was added

* `models.PrincipalType` was added

* `models.UserIdentity` was added

* `models.ArmServerKeyType` was added

* `models.ActiveDirectoryAdministrator` was added

* `models.UserAssignedIdentity` was added

* `models.CheckNameAvailabilityRequest` was added

* `models.Replicas` was added

* `models.PasswordAuthEnum` was added

* `models.IdentityType` was added

* `models.CheckNameAvailabilityReason` was added

* `models.ActiveDirectoryAuthEnum` was added

* `models.ActiveDirectoryAdministrator$Definition` was added

* `models.AuthConfig` was added

#### `models.ServerVersionCapability` was modified

* `supportedVersionsToUpgrade()` was added

#### `models.CheckNameAvailabilities` was modified

* `execute(models.CheckNameAvailabilityRequest)` was added
* `executeWithResponse(models.CheckNameAvailabilityRequest,com.azure.core.util.Context)` was added

#### `models.StorageMBCapability` was modified

* `supportedUpgradableTierList()` was added

#### `models.FirewallRule` was modified

* `resourceGroupName()` was added

#### `models.CapabilityProperties` was modified

* `supportedHAMode()` was added
* `fastProvisioningSupported()` was added
* `supportedFastProvisioningEditions()` was added

#### `PostgreSqlManager$Configurable` was modified

* `withRetryOptions(com.azure.core.http.policy.RetryOptions)` was added

#### `models.Server$Update` was modified

* `withReplicationRole(models.ReplicationRole)` was added
* `withDataEncryption(models.DataEncryption)` was added
* `withIdentity(models.UserAssignedIdentity)` was added
* `withVersion(models.ServerVersion)` was added
* `withAuthConfig(models.AuthConfig)` was added

#### `models.NameAvailability` was modified

* `reason()` was added

#### `models.Configuration` was modified

* `documentationLink()` was added
* `isReadOnly()` was added
* `unit()` was added
* `isConfigPendingRestart()` was added
* `isDynamicConfig()` was added
* `resourceGroupName()` was added

#### `models.Server` was modified

* `authConfig()` was added
* `dataEncryption()` was added
* `resourceGroupName()` was added
* `replicationRole()` was added
* `replicaCapacity()` was added
* `identity()` was added

#### `models.ServerForUpdate` was modified

* `identity()` was added
* `withVersion(models.ServerVersion)` was added
* `authConfig()` was added
* `version()` was added
* `replicationRole()` was added
* `withReplicationRole(models.ReplicationRole)` was added
* `dataEncryption()` was added
* `withAuthConfig(models.AuthConfig)` was added
* `withIdentity(models.UserAssignedIdentity)` was added
* `withDataEncryption(models.DataEncryption)` was added

#### `models.VirtualNetworkSubnetUsageResult` was modified

* `subscriptionId()` was added
* `location()` was added

#### `models.Server$Definition` was modified

* `withIdentity(models.UserAssignedIdentity)` was added
* `withReplicaCapacity(java.lang.Integer)` was added
* `withAuthConfig(models.AuthConfig)` was added
* `withReplicationRole(models.ReplicationRole)` was added
* `withDataEncryption(models.DataEncryption)` was added

#### `PostgreSqlManager` was modified

* `administrators()` was added
* `checkNameAvailabilityWithLocations()` was added
* `replicas()` was added
* `backups()` was added
* `authenticate(com.azure.core.http.HttpPipeline,com.azure.core.management.profile.AzureProfile)` was added

## 1.0.0-beta.4 (2021-10-09)

- Azure Resource Manager PostgreSql client library for Java. This package contains Microsoft Azure SDK for PostgreSql Management SDK. The Microsoft Azure management API provides create, read, update, and delete functionality for Azure PostgreSQL resources including servers, databases, firewall rules, VNET rules, security alert policies, log files and configurations with new business model. Package tag package-flexibleserver-2021-06. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

## 1.0.0-beta.3 (2021-08-30)

- Azure Resource Manager PostgreSql client library for Java. This package contains Microsoft Azure SDK for PostgreSql Management SDK. The Microsoft Azure management API provides create, read, update, and delete functionality for Azure PostgreSQL resources including servers, databases, firewall rules, VNET rules, security alert policies, log files and configurations with new business model. Package tag package-flexibleserver-2021-06. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Breaking Changes

#### `models.RestartParameter` was modified

* `withFailoverMode(java.lang.String)` was removed
* `java.lang.String failoverMode()` -> `models.FailoverMode failoverMode()`

### Features Added

* `models.FailoverMode` was added

#### `models.RestartParameter` was modified

* `withFailoverMode(models.FailoverMode)` was added

## 1.0.0-beta.2 (2021-07-26)

- Azure Resource Manager PostgreSql client library for Java. This package contains Microsoft Azure SDK for PostgreSql Management SDK. The Microsoft Azure management API provides create, read, update, and delete functionality for Azure PostgreSQL resources including servers, databases, firewall rules, VNET rules, security alert policies, log files and configurations with new business model. Package tag package-flexibleserver-2021-06. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Breaking Changes

* `models.Identity` was removed

* `models.ResourceIdentityType` was removed

#### `models.Server` was modified

* `identity()` was removed

#### `models.Server$Definition` was modified

* `withIdentity(models.Identity)` was removed

## 1.0.0-beta.1 (2021-07-12)

- Azure Resource Manager PostgreSql client library for Java. This package contains Microsoft Azure SDK for PostgreSql Management SDK. The Microsoft Azure management API provides create, read, update, and delete functionality for Azure PostgreSQL resources including servers, databases, firewall rules, VNET rules, security alert policies, log files and configurations with new business model. Package tag package-flexibleserver-2021-06. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).
