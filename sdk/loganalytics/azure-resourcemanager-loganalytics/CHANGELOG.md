# Release History

## 2.4.0-beta.1 (Unreleased)

### Features Added

### Breaking Changes

### Bugs Fixed

### Other Changes

## 2.3.0 (2026-10-09)

- Azure Resource Manager LogAnalytics client library for Java. This package contains Microsoft Azure SDK for LogAnalytics Management SDK.  Package api-version 2026-03-01. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Features Added

* `models.SummaryLogsUserIdentityProperties` was added

* `models.SummaryLogsIdentityType` was added

* `models.WorkspacePurgeLakeDataTimeRange` was added

* `models.TableProtectionLevelEnum` was added

* `models.WorkspacePurgeLakeDataBody` was added

* `models.SummaryLogsIdentity` was added

#### `models.Table$Update` was modified

* `withProtectionLevel(models.TableProtectionLevelEnum)` was added

#### `models.SummaryLogs$Definition` was modified

* `withIdentity(models.SummaryLogsIdentity)` was added

#### `models.WorkspaceFeatures` was modified

* `withDataAuthorizationMode(java.lang.Boolean)` was added
* `dataAuthorizationMode()` was added

#### `models.WorkspacePurges` was modified

* `purgeLakeData(java.lang.String,java.lang.String,models.WorkspacePurgeLakeDataBody,com.azure.core.util.Context)` was added
* `purgeLakeData(java.lang.String,java.lang.String,models.WorkspacePurgeLakeDataBody)` was added

#### `models.ColumnDataTypeHintEnum` was modified

* `VECTOR16` was added

#### `models.SummaryLogs$Update` was modified

* `withIdentity(models.SummaryLogsIdentity)` was added

#### `models.Table` was modified

* `protectionLevel()` was added

#### `models.Table$Definition` was modified

* `withProtectionLevel(models.TableProtectionLevelEnum)` was added

#### `models.SummaryLogs` was modified

* `identity()` was added

## 2.2.0 (2026-05-09)

- Azure Resource Manager LogAnalytics client library for Java. This package contains Microsoft Azure SDK for LogAnalytics Management SDK. Provides NSP operations for working with Log Analytics. Package api-version 2025-07-01. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Breaking Changes

#### `models.WorkspaceListResult` was removed

#### `models.LinkedServiceListResult` was removed

#### `models.SummaryLogsListResult` was removed

#### `models.StorageInsightListResult` was removed

#### `models.ClusterListResult` was removed

#### `models.NetworkSecurityPerimeterConfigurationListResult` was removed

#### `models.WorkspaceListManagementGroupsResult` was removed

#### `models.DataExportListResult` was removed

#### `models.WorkspaceListUsagesResult` was removed

#### `models.TablesListResult` was removed

#### `models.LogAnalyticsQueryPackQueryListResult` was removed

#### `models.LogAnalyticsQueryPackListResult` was removed

#### `models.OperationListResult` was removed

#### `models.DataSourceListResult` was removed

#### `models.LinkedStorageAccountsListResult` was removed

#### `models.StorageInsight$Definition` was modified

* `withEtag(java.lang.String)` was removed

#### `models.StorageInsight` was modified

* `etag()` was removed

#### `models.WorkspaceReplicationProperties` was modified

* `validate()` was removed

#### `models.AccessRulePropertiesSubscriptionsItem` was modified

* `AccessRulePropertiesSubscriptionsItem()` was changed to private access
* `withId(java.lang.String)` was removed
* `validate()` was removed

#### `models.Tag` was modified

* `validate()` was removed

#### `models.WorkspaceFailoverProperties` was modified

* `validate()` was removed

#### `models.LogAnalyticsQueryPackQuerySearchPropertiesRelated` was modified

* `validate()` was removed

#### `models.ManagedServiceIdentity` was modified

* `java.util.UUID principalId()` -> `java.lang.String principalId()`
* `validate()` was removed
* `java.util.UUID tenantId()` -> `java.lang.String tenantId()`

#### `models.UserIdentityProperties` was modified

* `validate()` was removed

#### `models.ProvisioningIssue` was modified

* `ProvisioningIssue()` was changed to private access
* `validate()` was removed

#### `models.AzureEntityResource` was modified

* `validate()` was removed

#### `models.AccessRuleProperties` was modified

* `AccessRuleProperties()` was changed to private access
* `withFullyQualifiedDomainNames(java.util.List)` was removed
* `withAddressPrefixes(java.util.List)` was removed
* `withNetworkSecurityPerimeters(java.util.List)` was removed
* `withDirection(models.AccessRuleDirection)` was removed
* `withEmailAddresses(java.util.List)` was removed
* `withSubscriptions(java.util.List)` was removed
* `withPhoneNumbers(java.util.List)` was removed
* `validate()` was removed

#### `models.PrivateLinkScopedResource` was modified

* `PrivateLinkScopedResource()` was changed to private access
* `validate()` was removed
* `withScopeId(java.lang.String)` was removed
* `withResourceId(java.lang.String)` was removed

#### `models.ClusterReplicationProperties` was modified

* `validate()` was removed

#### `models.Column` was modified

* `validate()` was removed

#### `models.AccessRule` was modified

* `AccessRule()` was changed to private access
* `withProperties(models.AccessRuleProperties)` was removed
* `validate()` was removed
* `withName(java.lang.String)` was removed

#### `models.StorageInsight$Update` was modified

* `withEtag(java.lang.String)` was removed

#### `models.SearchResults` was modified

* `validate()` was removed

#### `models.RuleDefinition` was modified

* `validate()` was removed

#### `models.WorkspaceFeatures` was modified

* `validate()` was removed

#### `models.NetworkSecurityPerimeter` was modified

* `NetworkSecurityPerimeter()` was changed to private access
* `java.util.UUID perimeterGuid()` -> `java.lang.String perimeterGuid()`
* `withPerimeterGuid(java.util.UUID)` was removed
* `validate()` was removed
* `withId(java.lang.String)` was removed
* `withLocation(java.lang.String)` was removed

#### `models.CapacityReservationProperties` was modified

* `validate()` was removed

#### `models.Identity` was modified

* `validate()` was removed

#### `models.WorkspacePurgeBodyFilters` was modified

* `validate()` was removed

#### `models.ClusterPatch` was modified

* `validate()` was removed

#### `models.MetricName` was modified

* `MetricName()` was changed to private access
* `withLocalizedValue(java.lang.String)` was removed
* `withValue(java.lang.String)` was removed
* `validate()` was removed

#### `models.WorkspacePatch` was modified

* `validate()` was removed

#### `models.StorageAccount` was modified

* `validate()` was removed

#### `models.ResourceAssociation` was modified

* `ResourceAssociation()` was changed to private access
* `withName(java.lang.String)` was removed
* `validate()` was removed
* `withAccessMode(models.ResourceAssociationAccessMode)` was removed

#### `models.RestoredLogs` was modified

* `validate()` was removed

#### `models.LogAnalyticsQueryPackQueryPropertiesRelated` was modified

* `validate()` was removed

#### `models.ResultStatistics` was modified

* `ResultStatistics()` was changed to private access
* `validate()` was removed
* `java.lang.Float progress()` -> `java.lang.Double progress()`
* `java.lang.Float scannedGb()` -> `java.lang.Double scannedGb()`

#### `models.WorkspaceCapping` was modified

* `validate()` was removed

#### `models.CoreSummary` was modified

* `CoreSummary()` was changed to private access
* `validate()` was removed
* `withNumberOfDocuments(long)` was removed
* `withStatus(java.lang.String)` was removed

#### `models.LinkedServices` was modified

* `models.LinkedService deleteById(java.lang.String)` -> `void deleteById(java.lang.String)`
* `models.LinkedService deleteByIdWithResponse(java.lang.String,com.azure.core.util.Context)` -> `void deleteByIdWithResponse(java.lang.String,com.azure.core.util.Context)`
* `models.LinkedService delete(java.lang.String,java.lang.String,java.lang.String)` -> `void delete(java.lang.String,java.lang.String,java.lang.String)`
* `models.LinkedService delete(java.lang.String,java.lang.String,java.lang.String,com.azure.core.util.Context)` -> `void delete(java.lang.String,java.lang.String,java.lang.String,com.azure.core.util.Context)`

#### `models.NetworkSecurityProfile` was modified

* `NetworkSecurityProfile()` was changed to private access
* `withEnabledLogCategories(java.util.List)` was removed
* `withDiagnosticSettingsVersion(java.lang.Integer)` was removed
* `withAccessRulesVersion(java.lang.Integer)` was removed
* `withName(java.lang.String)` was removed
* `validate()` was removed
* `withAccessRules(java.util.List)` was removed

#### `models.NetworkSecurityPerimeterConfigurationProperties` was modified

* `NetworkSecurityPerimeterConfigurationProperties()` was changed to private access
* `withResourceAssociation(models.ResourceAssociation)` was removed
* `validate()` was removed
* `withNetworkSecurityPerimeter(models.NetworkSecurityPerimeter)` was removed
* `withProfile(models.NetworkSecurityProfile)` was removed

#### `models.SummaryLogsRetryBin` was modified

* `validate()` was removed

#### `models.SearchMetadataSchema` was modified

* `SearchMetadataSchema()` was changed to private access
* `withVersion(java.lang.Integer)` was removed
* `validate()` was removed
* `withName(java.lang.String)` was removed

#### `models.KeyVaultProperties` was modified

* `validate()` was removed

#### `models.UserAssignedIdentity` was modified

* `java.util.UUID principalId()` -> `java.lang.String principalId()`
* `java.util.UUID clientId()` -> `java.lang.String clientId()`
* `validate()` was removed

#### `models.WorkspaceSku` was modified

* `validate()` was removed

#### `models.LogAnalyticsQueryPackQuerySearchProperties` was modified

* `validate()` was removed

#### `models.OperationDisplay` was modified

* `OperationDisplay()` was changed to private access
* `withProvider(java.lang.String)` was removed
* `withDescription(java.lang.String)` was removed
* `validate()` was removed
* `withResource(java.lang.String)` was removed
* `withOperation(java.lang.String)` was removed

#### `models.ProvisioningIssueProperties` was modified

* `ProvisioningIssueProperties()` was changed to private access
* `validate()` was removed

#### `models.AssociatedWorkspace` was modified

* `validate()` was removed
* `java.util.UUID workspaceId()` -> `java.lang.String workspaceId()`

#### `models.TagsResource` was modified

* `validate()` was removed

#### `models.SearchSchemaValue` was modified

* `SearchSchemaValue()` was changed to private access
* `withName(java.lang.String)` was removed
* `withStored(boolean)` was removed
* `validate()` was removed
* `withIndexed(boolean)` was removed
* `withFacet(boolean)` was removed
* `withDisplayName(java.lang.String)` was removed
* `withOwnerType(java.util.List)` was removed
* `withType(java.lang.String)` was removed

#### `models.SearchMetadata` was modified

* `SearchMetadata()` was changed to private access
* `withResultType(java.lang.String)` was removed
* `withStartTime(java.time.OffsetDateTime)` was removed
* `withSearchId(java.lang.String)` was removed
* `withStatus(java.lang.String)` was removed
* `withTop(java.lang.Long)` was removed
* `withEtag(java.lang.String)` was removed
* `validate()` was removed
* `withSort(java.util.List)` was removed
* `withId(java.lang.String)` was removed
* `withAggregatedGroupingFields(java.lang.String)` was removed
* `withMax(java.lang.Long)` was removed
* `withSchema(models.SearchMetadataSchema)` was removed
* `withTotal(java.lang.Long)` was removed
* `withLastUpdated(java.time.OffsetDateTime)` was removed
* `withRequestTime(java.lang.Long)` was removed
* `withAggregatedValueField(java.lang.String)` was removed
* `withCoreSummaries(java.util.List)` was removed
* `withSum(java.lang.Long)` was removed

#### `models.SummaryLogsRetryBinProperties` was modified

* `validate()` was removed

#### `models.SummaryLogs` was modified

* `models.ProvisioningStateEnum provisioningState()` -> `models.SummaryLogsProvisioningState provisioningState()`

#### `models.WorkspacePurgesPurgeHeaders` was modified

* `validate()` was removed
* `withXMsStatusLocation(java.lang.String)` was removed

#### `models.StorageInsightStatus` was modified

* `StorageInsightStatus()` was changed to private access
* `validate()` was removed
* `withDescription(java.lang.String)` was removed
* `withState(models.StorageInsightState)` was removed

#### `models.WorkspacePurgeBody` was modified

* `validate()` was removed

#### `models.Schema` was modified

* `validate()` was removed

#### `models.SearchSort` was modified

* `SearchSort()` was changed to private access
* `validate()` was removed
* `withOrder(models.SearchSortEnum)` was removed
* `withName(java.lang.String)` was removed

#### `models.ClusterSku` was modified

* `validate()` was removed

### Features Added

* `models.SummaryLogsProvisioningState` was added

#### `models.StorageInsight$Definition` was modified

* `withETag(java.lang.String)` was added

#### `models.StorageInsight` was modified

* `systemData()` was added
* `eTag()` was added

#### `models.AzureEntityResource` was modified

* `systemData()` was added

#### `models.LinkedStorageAccountsResource` was modified

* `systemData()` was added

#### `models.DataSource` was modified

* `systemData()` was added

#### `models.DataExport` was modified

* `systemData()` was added

#### `models.StorageInsight$Update` was modified

* `withETag(java.lang.String)` was added

#### `models.WorkspacePatch` was modified

* `systemData()` was added

#### `models.SavedSearch` was modified

* `systemData()` was added

#### `models.LinkedService` was modified

* `systemData()` was added

#### `models.Workspace` was modified

* `failback()` was added
* `failback(com.azure.core.util.Context)` was added

#### `models.Cluster` was modified

* `systemData()` was added

## 2.1.0 (2026-01-05)

- Azure Resource Manager LogAnalytics client library for Java. This package contains Microsoft Azure SDK for LogAnalytics Management SDK. Operational Insights Client. Package tag package-2025-07-01. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Features Added

#### `models.RuleDefinition` was modified

* `withDestinationTable(java.lang.String)` was added

## 2.0.0 (2025-12-22)

- Azure Resource Manager LogAnalytics client library for Java. This package contains Microsoft Azure SDK for LogAnalytics Management SDK. Operational Insights Client. Package tag package-2025-07-01. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Breaking Changes

#### `models.AzureResourceProperties` was removed

#### `models.SystemDataAutoGenerated` was removed

#### `models.CreatedByType` was removed

#### `models.QueryPacksResource` was removed

#### `models.Capacity` was removed

#### `models.CapacityReservationLevel` was removed

#### `models.CapacityReservationProperties` was modified

* `java.lang.String lastSkuUpdate()` -> `java.time.OffsetDateTime lastSkuUpdate()`

#### `models.WorkspacePatch` was modified

* `java.lang.String createdDate()` -> `java.time.OffsetDateTime createdDate()`
* `java.lang.String modifiedDate()` -> `java.time.OffsetDateTime modifiedDate()`

#### `models.Workspace` was modified

* `java.lang.String modifiedDate()` -> `java.time.OffsetDateTime modifiedDate()`
* `models.SystemDataAutoGenerated systemData()` -> `com.azure.core.management.SystemData systemData()`
* `java.lang.String createdDate()` -> `java.time.OffsetDateTime createdDate()`

#### `models.WorkspaceSku` was modified

* `java.lang.String lastSkuUpdate()` -> `java.time.OffsetDateTime lastSkuUpdate()`
* `models.CapacityReservationLevel capacityReservationLevel()` -> `java.lang.Integer capacityReservationLevel()`
* `withCapacityReservationLevel(models.CapacityReservationLevel)` was removed

#### `models.AssociatedWorkspace` was modified

* `java.lang.String associateDate()` -> `java.time.OffsetDateTime associateDate()`
* `java.lang.String workspaceId()` -> `java.util.UUID workspaceId()`

#### `models.Table` was modified

* `models.SystemDataAutoGenerated systemData()` -> `com.azure.core.management.SystemData systemData()`

#### `models.Cluster` was modified

* `java.lang.String lastModifiedDate()` -> `java.time.OffsetDateTime lastModifiedDate()`
* `java.lang.String createdDate()` -> `java.time.OffsetDateTime createdDate()`

#### `models.IdentityType` was modified

* `IdentityType()` was removed
* `java.util.Collection values()` -> `models.IdentityType[] values()`

#### `models.ClusterSku` was modified

* `models.Capacity capacity()` -> `java.lang.Long capacity()`
* `withCapacity(models.Capacity)` was removed

### Features Added

* `models.SummaryLogs$DefinitionStages` was added

* `models.WorkspaceReplicationProperties` was added

* `models.AccessRulePropertiesSubscriptionsItem` was added

* `models.WorkspaceFailoverProperties` was added

* `models.SummaryLogs$Definition` was added

* `models.SummaryLogsListResult` was added

* `models.ProvisioningIssue` was added

* `models.AccessRuleProperties` was added

* `models.ClusterReplicationProperties` was added

* `models.ClusterReplicationState` was added

* `models.SummaryLogsOperations` was added

* `models.NetworkSecurityPerimeterConfigurationListResult` was added

* `models.AccessRule` was added

* `models.RuleDefinition` was added

* `models.NetworkSecurityPerimeter` was added

* `models.ResourceAssociation` was added

* `models.NetworkSecurityProfile` was added

* `models.NetworkSecurityPerimeterConfigurationProperties` was added

* `models.SummaryLogs$UpdateStages` was added

* `models.IssueType` was added

* `models.AccessRuleDirection` was added

* `models.SummaryLogsRetryBin` was added

* `models.ResourceAssociationAccessMode` was added

* `models.Severity` was added

* `models.StatusCodeEnum` was added

* `models.NetworkSecurityPerimeterConfigurationProvisioningState` was added

* `models.SummaryLogs$Update` was added

* `models.ProvisioningIssueProperties` was added

* `models.NetworkSecurityPerimeterConfiguration` was added

* `models.WorkspaceReplicationState` was added

* `models.RuleTypeEnum` was added

* `models.SummaryLogsRetryBinProperties` was added

* `models.SummaryLogs` was added

* `models.TimeSelectorEnum` was added

* `models.WorkspaceFailoverState` was added

#### `models.Cluster$Definition` was modified

* `withReplication(models.ClusterReplicationProperties)` was added

#### `LogAnalyticsManager` was modified

* `summaryLogsOperations()` was added

#### `models.WorkspaceFeatures` was modified

* `unifiedSentinelBillingOnly()` was added
* `associations()` was added

#### `models.Workspace$Update` was modified

* `withFailover(models.WorkspaceFailoverProperties)` was added
* `withReplication(models.WorkspaceReplicationProperties)` was added

#### `models.Workspace$Definition` was modified

* `withFailover(models.WorkspaceFailoverProperties)` was added
* `withReplication(models.WorkspaceReplicationProperties)` was added

#### `models.WorkspacePatch` was modified

* `failover()` was added
* `withReplication(models.WorkspaceReplicationProperties)` was added
* `replication()` was added
* `withFailover(models.WorkspaceFailoverProperties)` was added

#### `models.Workspace` was modified

* `replication()` was added
* `failover()` was added

#### `models.LogAnalyticsQueryPack` was modified

* `systemData()` was added

#### `models.WorkspaceSku` was modified

* `withCapacityReservationLevel(java.lang.Integer)` was added

#### `models.Workspaces` was modified

* `listNsp(java.lang.String,java.lang.String,com.azure.core.util.Context)` was added
* `getNsp(java.lang.String,java.lang.String,java.lang.String)` was added
* `failover(java.lang.String,java.lang.String,java.lang.String)` was added
* `failback(java.lang.String,java.lang.String,com.azure.core.util.Context)` was added
* `failover(java.lang.String,java.lang.String,java.lang.String,com.azure.core.util.Context)` was added
* `reconcileNsp(java.lang.String,java.lang.String,java.lang.String,com.azure.core.util.Context)` was added
* `failback(java.lang.String,java.lang.String)` was added
* `getNspWithResponse(java.lang.String,java.lang.String,java.lang.String,com.azure.core.util.Context)` was added
* `reconcileNsp(java.lang.String,java.lang.String,java.lang.String)` was added
* `listNsp(java.lang.String,java.lang.String)` was added

#### `models.Cluster` was modified

* `replication()` was added

#### `models.IdentityType` was modified

* `valueOf(java.lang.String)` was added
* `toString()` was added

#### `models.ClusterSku` was modified

* `withCapacity(java.lang.Long)` was added

## 1.1.0 (2024-12-13)

- Azure Resource Manager LogAnalytics client library for Java. This package contains Microsoft Azure SDK for LogAnalytics Management SDK. Operational Insights Client. Package tag package-2022-10. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Breaking Changes

#### Serialization/Deserialization change

- `Jackson` is removed from dependency and no longer supported.

##### Migration Guide

If you are using `Jackson`/`ObjectMapper` for manual serialization/deserialization, configure your `ObjectMapper` for backward compatibility:
```java
objectMapper.registerModule(com.azure.core.serializer.json.jackson.JacksonJsonProvider.getJsonSerializableDatabindModule());
```

#### `models.Cluster$Definition` was modified

* `withIdentity(models.Identity)` was removed

#### `models.Cluster$Update` was modified

* `withIdentity(models.Identity)` was removed

#### `models.ClusterPatch` was modified

* `models.Identity identity()` -> `models.ManagedServiceIdentity identity()`
* `withIdentity(models.Identity)` was removed

#### `models.Cluster` was modified

* `models.Identity identity()` -> `models.ManagedServiceIdentity identity()`

### Features Added

* `models.ManagedServiceIdentity` was added

* `models.ManagedServiceIdentityType` was added

* `models.UserAssignedIdentity` was added

#### `models.Cluster$Definition` was modified

* `withIdentity(models.ManagedServiceIdentity)` was added

#### `models.Cluster$Update` was modified

* `withIdentity(models.ManagedServiceIdentity)` was added

#### `models.AzureEntityResource` was modified

* `id()` was added
* `type()` was added
* `name()` was added

#### `models.QueryPacksResource` was modified

* `id()` was added
* `name()` was added
* `type()` was added

#### `models.ClusterPatch` was modified

* `withIdentity(models.ManagedServiceIdentity)` was added

#### `models.WorkspacePatch` was modified

* `id()` was added
* `type()` was added
* `name()` was added
* `etag()` was added

## 1.0.0 (2023-10-26)

- Azure Resource Manager LogAnalytics client library for Java. This package contains Microsoft Azure SDK for LogAnalytics Management SDK. Operational Insights Client. Package tag package-2022-10. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Breaking Changes

#### `models.Table$Update` was modified

* `withResultStatistics(models.ResultStatistics)` was removed

#### `models.QueryPacks` was modified

* `deleteWithResponse(java.lang.String,java.lang.String,com.azure.core.util.Context)` was removed

#### `models.Table$Definition` was modified

* `withResultStatistics(models.ResultStatistics)` was removed

#### `models.Workspaces` was modified

* `delete(java.lang.String,java.lang.String,java.lang.Boolean)` was removed

#### `models.Schema` was modified

* `searchResults()` was removed
* `restoredLogs()` was removed

### Features Added

#### `models.SearchResults` was modified

* `azureAsyncOperationId()` was added

#### `models.Workspace$Update` was modified

* `withIdentity(models.Identity)` was added

#### `models.Workspace$Definition` was modified

* `withIdentity(models.Identity)` was added

#### `models.WorkspacePatch` was modified

* `identity()` was added
* `withIdentity(models.Identity)` was added

#### `models.RestoredLogs` was modified

* `azureAsyncOperationId()` was added

#### `models.ResultStatistics` was modified

* `scannedGb()` was added

#### `models.Workspace` was modified

* `identity()` was added

#### `models.Table` was modified

* `totalRetentionInDaysAsDefault()` was added
* `retentionInDaysAsDefault()` was added
* `cancelSearch()` was added
* `cancelSearchWithResponse(com.azure.core.util.Context)` was added

#### `models.QueryPacks` was modified

* `createOrUpdateWithoutNameWithResponse(java.lang.String,fluent.models.LogAnalyticsQueryPackInner,com.azure.core.util.Context)` was added
* `deleteByResourceGroupWithResponse(java.lang.String,java.lang.String,com.azure.core.util.Context)` was added
* `createOrUpdateWithoutName(java.lang.String,fluent.models.LogAnalyticsQueryPackInner)` was added

#### `models.Tables` was modified

* `cancelSearch(java.lang.String,java.lang.String,java.lang.String)` was added
* `cancelSearchWithResponse(java.lang.String,java.lang.String,java.lang.String,com.azure.core.util.Context)` was added

## 1.0.0-beta.3 (2022-07-07)

- Azure Resource Manager LogAnalytics client library for Java. This package contains Microsoft Azure SDK for LogAnalytics Management SDK. Operational Insights Client. Package tag package-2022-02. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Breaking Changes

* `models.ErrorAdditionalInfo` was removed

#### `models.Cluster$Definition` was modified

* `withNextLink(java.lang.String)` was removed

#### `models.DataExport` was modified

* `typePropertiesDestinationType()` was removed

#### `models.Workspace$Update` was modified

* `withFeatures(java.util.Map)` was removed
* `withProvisioningState(models.WorkspaceEntityStatus)` was removed

#### `models.Workspace$Definition` was modified

* `withProvisioningState(models.WorkspaceEntityStatus)` was removed
* `withFeatures(java.util.Map)` was removed

#### `models.WorkspacePatch` was modified

* `withFeatures(java.util.Map)` was removed
* `withProvisioningState(models.WorkspaceEntityStatus)` was removed
* `java.util.Map features()` -> `models.WorkspaceFeatures features()`

#### `models.Workspace` was modified

* `java.util.Map features()` -> `models.WorkspaceFeatures features()`

#### `models.WorkspaceSku` was modified

* `maxCapacityReservationLevel()` was removed
* `withCapacityReservationLevel(java.lang.Integer)` was removed
* `java.lang.Integer capacityReservationLevel()` -> `models.CapacityReservationLevel capacityReservationLevel()`

#### `models.Tables` was modified

* `update(java.lang.String,java.lang.String,java.lang.String,fluent.models.TableInner)` was removed
* `updateWithResponse(java.lang.String,java.lang.String,java.lang.String,fluent.models.TableInner,com.azure.core.util.Context)` was removed

#### `models.Cluster` was modified

* `nextLink()` was removed

#### `models.IdentityType` was modified

* `models.IdentityType[] values()` -> `java.util.Collection values()`
* `toString()` was removed
* `valueOf(java.lang.String)` was removed

#### `models.ClusterSku` was modified

* `withCapacity(java.lang.Long)` was removed
* `java.lang.Long capacity()` -> `models.Capacity capacity()`

### Features Added

* `models.LogAnalyticsQueryPack$Update` was added

* `models.AzureResourceProperties` was added

* `models.BillingType` was added

* `models.SystemDataAutoGenerated` was added

* `models.SourceEnum` was added

* `models.Table$Update` was added

* `models.ColumnTypeEnum` was added

* `models.Table$UpdateStages` was added

* `models.LogAnalyticsQueryPackQuerySearchPropertiesRelated` was added

* `models.CreatedByType` was added

* `models.UserIdentityProperties` was added

* `models.LogAnalyticsQueryPack$Definition` was added

* `models.QueryPacksResource` was added

* `models.LogAnalyticsQueryPack$DefinitionStages` was added

* `models.Column` was added

* `models.Capacity` was added

* `models.SearchResults` was added

* `models.WorkspaceFeatures` was added

* `models.LogAnalyticsQueryPackQuery$DefinitionStages` was added

* `models.CapacityReservationProperties` was added

* `models.LogAnalyticsQueryPackQuery` was added

* `models.LogAnalyticsQueryPackQuery$UpdateStages` was added

* `models.RestoredLogs` was added

* `models.LogAnalyticsQueryPackQuery$Update` was added

* `models.LogAnalyticsQueryPackQueryPropertiesRelated` was added

* `models.Table$DefinitionStages` was added

* `models.ResultStatistics` was added

* `models.Queries` was added

* `models.LogAnalyticsQueryPackQueryListResult` was added

* `models.LogAnalyticsQueryPack` was added

* `models.ColumnDataTypeHintEnum` was added

* `models.LogAnalyticsQueryPackListResult` was added

* `models.CapacityReservationLevel` was added

* `models.LogAnalyticsQueryPackQuerySearchProperties` was added

* `models.TablePlanEnum` was added

* `models.AssociatedWorkspace` was added

* `models.QueryPacks` was added

* `models.TagsResource` was added

* `models.Table$Definition` was added

* `models.TableTypeEnum` was added

* `models.TableSubTypeEnum` was added

* `models.ProvisioningStateEnum` was added

* `models.LogAnalyticsQueryPackQuery$Definition` was added

* `models.Schema` was added

* `models.LogAnalyticsQueryPack$UpdateStages` was added

#### `models.StorageInsight` was modified

* `resourceGroupName()` was added

#### `models.Cluster$Definition` was modified

* `withAssociatedWorkspaces(java.util.List)` was added
* `withIsDoubleEncryptionEnabled(java.lang.Boolean)` was added
* `withCapacityReservationProperties(models.CapacityReservationProperties)` was added
* `withIsAvailabilityZonesEnabled(java.lang.Boolean)` was added
* `withBillingType(models.BillingType)` was added

#### `models.Cluster$Update` was modified

* `withIdentity(models.Identity)` was added
* `withBillingType(models.BillingType)` was added

#### `LogAnalyticsManager` was modified

* `authenticate(com.azure.core.http.HttpPipeline,com.azure.core.management.profile.AzureProfile)` was added
* `queryPacks()` was added
* `queries()` was added

#### `models.LinkedStorageAccountsResource` was modified

* `resourceGroupName()` was added

#### `models.DataSource` was modified

* `resourceGroupName()` was added

#### `models.DataExport` was modified

* `typePropertiesType()` was added
* `resourceGroupName()` was added

#### `models.Workspace$Update` was modified

* `withDefaultDataCollectionRuleResourceId(java.lang.String)` was added
* `withFeatures(models.WorkspaceFeatures)` was added

#### `models.Identity` was modified

* `userAssignedIdentities()` was added
* `withUserAssignedIdentities(java.util.Map)` was added

#### `models.ClusterPatch` was modified

* `identity()` was added
* `billingType()` was added
* `withBillingType(models.BillingType)` was added
* `withIdentity(models.Identity)` was added

#### `LogAnalyticsManager$Configurable` was modified

* `withScope(java.lang.String)` was added
* `withRetryOptions(com.azure.core.http.policy.RetryOptions)` was added

#### `models.Workspace$Definition` was modified

* `withFeatures(models.WorkspaceFeatures)` was added
* `withDefaultDataCollectionRuleResourceId(java.lang.String)` was added

#### `models.WorkspacePatch` was modified

* `defaultDataCollectionRuleResourceId()` was added
* `withDefaultDataCollectionRuleResourceId(java.lang.String)` was added
* `withFeatures(models.WorkspaceFeatures)` was added

#### `models.SavedSearch` was modified

* `resourceGroupName()` was added

#### `models.LinkedService` was modified

* `resourceGroupName()` was added

#### `models.Workspace` was modified

* `systemData()` was added
* `defaultDataCollectionRuleResourceId()` was added
* `resourceGroupName()` was added

#### `models.KeyVaultProperties` was modified

* `withKeyRsaSize(java.lang.Integer)` was added
* `keyRsaSize()` was added

#### `models.WorkspaceSku` was modified

* `withCapacityReservationLevel(models.CapacityReservationLevel)` was added

#### `models.Table` was modified

* `archiveRetentionInDays()` was added
* `plan()` was added
* `migrate()` was added
* `schema()` was added
* `migrateWithResponse(com.azure.core.util.Context)` was added
* `provisioningState()` was added
* `systemData()` was added
* `lastPlanModifiedDate()` was added
* `resourceGroupName()` was added
* `refresh()` was added
* `resultStatistics()` was added
* `refresh(com.azure.core.util.Context)` was added
* `totalRetentionInDays()` was added
* `restoredLogs()` was added
* `update()` was added
* `searchResults()` was added

#### `models.Tables` was modified

* `delete(java.lang.String,java.lang.String,java.lang.String,com.azure.core.util.Context)` was added
* `getById(java.lang.String)` was added
* `deleteById(java.lang.String)` was added
* `getByIdWithResponse(java.lang.String,com.azure.core.util.Context)` was added
* `migrateWithResponse(java.lang.String,java.lang.String,java.lang.String,com.azure.core.util.Context)` was added
* `deleteByIdWithResponse(java.lang.String,com.azure.core.util.Context)` was added
* `define(java.lang.String)` was added
* `migrate(java.lang.String,java.lang.String,java.lang.String)` was added
* `delete(java.lang.String,java.lang.String,java.lang.String)` was added

#### `models.Cluster` was modified

* `capacityReservationProperties()` was added
* `billingType()` was added
* `resourceGroupName()` was added
* `lastModifiedDate()` was added
* `isDoubleEncryptionEnabled()` was added
* `associatedWorkspaces()` was added
* `createdDate()` was added
* `isAvailabilityZonesEnabled()` was added

#### `models.ClusterSku` was modified

* `withCapacity(models.Capacity)` was added

## 1.0.0-beta.2 (2021-03-30)

- Azure Resource Manager LogAnalytics client library for Java. This package contains Microsoft Azure SDK for LogAnalytics Management SDK. Operational Insights Client. Package tag package-2020-08. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### New Feature

#### `models.Workspace$Update` was modified

* `withForceCmkForQuery(java.lang.Boolean)` was added
* `withFeatures(java.util.Map)` was added

#### `models.Workspace$Definition` was modified

* `withFeatures(java.util.Map)` was added
* `withForceCmkForQuery(java.lang.Boolean)` was added

#### `models.WorkspacePatch` was modified

* `withFeatures(java.util.Map)` was added
* `createdDate()` was added
* `withForceCmkForQuery(java.lang.Boolean)` was added
* `features()` was added
* `modifiedDate()` was added
* `forceCmkForQuery()` was added

#### `models.Workspace` was modified

* `createdDate()` was added
* `features()` was added
* `modifiedDate()` was added
* `forceCmkForQuery()` was added

## 1.0.0-beta.1 (2020-12-18)

- Azure Resource Manager LogAnalytics client library for Java. This package contains Microsoft Azure SDK for LogAnalytics Management SDK. Operational Insights Client. Package tag package-2020-08. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).
