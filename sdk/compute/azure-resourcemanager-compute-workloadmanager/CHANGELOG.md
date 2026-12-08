# Release History

## 1.0.0-beta.3 (Unreleased)

### Features Added

### Breaking Changes

### Bugs Fixed

### Other Changes

## 1.0.0-beta.2 (2026-12-03)

- Azure Resource Manager Compute Workload Manager client library for Java. This package contains Microsoft Azure SDK for Compute Workload Manager Management SDK.  Package api-version 2026-11-01-preview. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Breaking Changes

#### `models.RuntimeLink$DefinitionStages` was modified

* Required stage 2 was added
* `withRegion(com.azure.core.management.Region)` was removed in stage 1
* `withRegion(java.lang.String)` was removed in stage 1

#### `models.RuntimeBinding$DefinitionStages` was modified

* Required stage 2, 3 was added
* `withRegion(com.azure.core.management.Region)` was removed in stage 1
* `withRegion(java.lang.String)` was removed in stage 1

#### `models.Capability$DefinitionStages` was modified

* Required stage 2, 3 was added
* `withRegion(java.lang.String)` was removed in stage 1
* `withRegion(com.azure.core.management.Region)` was removed in stage 1

#### `models.RuntimeLink` was modified

* `location()` was removed
* `region()` was removed
* `regionName()` was removed
* `tags()` was removed

#### `models.Capability$Update` was modified

* `withTags(java.util.Map)` was removed

#### `models.RuntimeBinding$Update` was modified

* `withTags(java.util.Map)` was removed

#### `models.CapabilityProperties` was modified

* `effectiveVersion()` was removed

#### `models.CapabilityUpdate` was modified

* `tags()` was removed
* `withTags(java.util.Map)` was removed

#### `models.RuntimeLinkUpdate` was modified

* `tags()` was removed
* `withTags(java.util.Map)` was removed

#### `models.Capability$Definition` was modified

* `withRegion(java.lang.String)` was removed
* `withTags(java.util.Map)` was removed
* `withRegion(com.azure.core.management.Region)` was removed

#### `models.RuntimeBinding$Definition` was modified

* `withRegion(com.azure.core.management.Region)` was removed
* `withTags(java.util.Map)` was removed
* `withRegion(java.lang.String)` was removed

#### `models.Capability` was modified

* `location()` was removed
* `regionName()` was removed
* `region()` was removed
* `tags()` was removed

#### `models.RuntimeBinding` was modified

* `tags()` was removed
* `region()` was removed
* `location()` was removed
* `regionName()` was removed

#### `models.RuntimeBindingUpdate` was modified

* `tags()` was removed
* `withTags(java.util.Map)` was removed

#### `models.RuntimeLink$Definition` was modified

* `withTags(java.util.Map)` was removed
* `withRegion(com.azure.core.management.Region)` was removed
* `withRegion(java.lang.String)` was removed

#### `models.RuntimeLink$Update` was modified

* `withTags(java.util.Map)` was removed

### Features Added

- Package API version: Microsoft.Compute.WorkloadManager to `2026-11-01-preview`.
* `models.RuntimeOwnership` was added

* `models.DependencyStatus` was added

* `models.RuntimeState` was added

* `models.DependencyState` was added

* `models.WorkloadSpaceState` was added

* `models.CapabilityDependencyStatus` was added

* `models.SystemAssignedServiceIdentityType` was added

* `models.AggregateOperationStatus` was added

* `models.CapabilitySetting` was added

* `models.CapabilityState` was added

* `models.SystemAssignedServiceIdentity` was added

#### `models.WorkloadSpaceUpdate` was modified

* `identity()` was added
* `withIdentity(models.SystemAssignedServiceIdentity)` was added

#### `models.WorkloadSpace$Update` was modified

* `withIdentity(models.SystemAssignedServiceIdentity)` was added

#### `models.WorkloadSpace$Definition` was modified

* `withIdentity(models.SystemAssignedServiceIdentity)` was added

#### `models.EgressMode` was modified

* `SERVICE_MANAGED` was added

#### `models.CapabilityProperties` was modified

* `state()` was added
* `message()` was added
* `settings()` was added
* `withSettings(java.util.List)` was added

#### `models.RuntimeBindingProperties` was modified

* `message()` was added
* `ownership()` was added
* `state()` was added

#### `models.WorkloadSpace` was modified

* `identity()` was added

#### `models.RuntimeLinkProperties` was modified

* `withSubnetResourceId(java.lang.String)` was added
* `state()` was added
* `subnetResourceId()` was added
* `message()` was added

#### `models.WorkloadSpaceProperties` was modified

* `operationStatus()` was added
* `state()` was added

#### `models.CapabilityKind` was modified

* `POD_SNAPSHOT_RESTORE` was added

#### `models.CapabilityUpdateProperties` was modified

* `settings()` was added
* `withSettings(java.util.List)` was added

## 1.0.0-beta.1 (2026-09-23)

- Azure Resource Manager Compute Workload Manager client library for Java. This package contains Microsoft Azure SDK for Compute Workload Manager Management SDK.  Package api-version 2026-11-01-preview. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).
### Features Added

- Initial release for the azure-resourcemanager-compute-workloadmanager Java SDK.
