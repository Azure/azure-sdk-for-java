# Release History

## 1.1.0-beta.2 (2026-12-30)

- Azure Resource Manager Azure Enclave client library for Java. This package contains Microsoft Azure SDK for Azure Enclave Management SDK. Microsoft Mission Resource Provider management API. Package api-version 2026-11-01-preview. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Features Added

- Package API version: Microsoft.Mission to `2026-11-01-preview`.
* `models.ServiceCatalogs` was added

* `models.ServiceCatalogResource$Update` was added

* `models.ServiceCatalogPatchProperties` was added

* `models.CatalogServiceResource` was added

* `models.CatalogServices` was added

* `models.ServiceCatalogItem` was added

* `models.ServiceCatalogResource$Definition` was added

* `models.ServiceCatalogProperties` was added

* `models.ServiceCatalogResource` was added

* `models.ServiceCatalogPatchModel` was added

* `models.ServiceCatalogResource$UpdateStages` was added

* `models.ServiceCatalogResource$DefinitionStages` was added

* `models.CatalogServiceProperties` was added

#### `models.VirtualEnclavePatchProperties` was modified

* `withDnsServers(java.util.List)` was added
* `dnsServers()` was added

#### `AzureEnclaveManager` was modified

* `catalogServices()` was added
* `serviceCatalogs()` was added

#### `models.VirtualEnclaveProperties` was modified

* `withDnsServers(java.util.List)` was added
* `dnsServers()` was added

## 1.1.0-beta.1 (2026-12-04)

- Azure Resource Manager Azure Enclave client library for Java. This package contains Microsoft Azure SDK for Azure Enclave Management SDK. Microsoft Mission Resource Provider management API. Package api-version 2026-10-01-preview. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Breaking Changes

#### `models.EnclaveVirtualNetworkModel` was removed

#### `models.EnclaveAddressSpacesModel` was removed

#### `models.CheckAddressSpaceAvailabilityRequest` was modified

* `withEnclaveVirtualNetwork(models.EnclaveVirtualNetworkModel)` was removed
* `enclaveVirtualNetwork()` was removed

#### `models.VirtualEnclavePatchProperties` was modified

* `withEnclaveVirtualNetwork(models.EnclaveVirtualNetworkModel)` was removed
* `enclaveVirtualNetwork()` was removed

#### `models.VirtualEnclaveProperties` was modified

* `withEnclaveVirtualNetwork(models.EnclaveVirtualNetworkModel)` was removed
* `enclaveAddressSpaces()` was removed
* `enclaveVirtualNetwork()` was removed

### Features Added

* `models.SyncDestinationStatus` was added

* `models.SubnetPurpose` was added

* `models.AddressSpaceOwnership` was added

* `models.RuleDirection` was added

* `models.AddressSpaceEntry` was added

* `models.ComputedAddressSpaceEntry` was added

* `models.SyncStatus` was added

* `models.SubnetJoinPolicyMode` was added

* `models.SyncPerformedBy` was added

#### `models.CommunityProperties` was modified

* `subnetJoinPolicyMode()` was added
* `withSubnetJoinPolicyMode(models.SubnetJoinPolicyMode)` was added

#### `models.CheckAddressSpaceAvailabilityRequest` was modified

* `withPrefixLength(java.lang.Integer)` was added
* `prefixLength()` was added
* `withAddressSpace(java.lang.String)` was added
* `addressSpace()` was added

#### `models.SubnetConfiguration` was modified

* `subnetPurpose()` was added
* `withSubnetPurpose(models.SubnetPurpose)` was added

#### `models.CommunityEndpointPatchProperties` was modified

* `syncTo()` was added
* `withSyncTo(java.util.List)` was added

#### `models.CommunityEndpointResource` was modified

* `sync()` was added
* `sync(com.azure.core.util.Context)` was added

#### `models.DiagnosticDestination` was modified

* `UNSPECIFIED` was added

#### `models.CommunityPatchProperties` was modified

* `withSubnetJoinPolicyMode(models.SubnetJoinPolicyMode)` was added
* `subnetJoinPolicyMode()` was added

#### `models.VirtualEnclavePatchProperties` was modified

* `withSubnetConfigurations(java.util.List)` was added
* `addressSpaces()` was added
* `subnetConfigurations()` was added
* `withAddressSpaces(java.util.List)` was added

#### `models.ServiceIdentifier` was modified

* `AZURE_LOCAL` was added

#### `models.CommunityEndpoints` was modified

* `sync(java.lang.String,java.lang.String,java.lang.String,com.azure.core.util.Context)` was added
* `sync(java.lang.String,java.lang.String,java.lang.String)` was added

#### `models.EnclaveConnectionState` was modified

* `DEGRADED` was added
* `RECONCILING` was added

#### `models.VirtualEnclaveProperties` was modified

* `withSubnetConfigurations(java.util.List)` was added
* `subnetConfigurations()` was added
* `computedAddressSpaces()` was added
* `addressSpaces()` was added
* `withAllowSubnetCommunication(java.lang.Boolean)` was added
* `networkName()` was added
* `allowSubnetCommunication()` was added
* `withAddressSpaces(java.util.List)` was added

#### `models.CommunityEndpointDestinationRule` was modified

* `direction()` was added
* `withDirection(models.RuleDirection)` was added

#### `models.CommunityEndpointProperties` was modified

* `syncStatus()` was added
* `syncTo()` was added
* `syncDestinationStatuses()` was added
* `syncPerformedBy()` was added
* `syncFrom()` was added
* `withSyncTo(java.util.List)` was added

## 1.0.0 (2026-08-27)

- Azure Resource Manager Azure Enclave client library for Java. This package contains Microsoft Azure SDK for Azure Enclave Management SDK. Microsoft Mission Resource Provider management API. Package api-version 2026-04-01. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Other Changes

- First stable (GA) release of the `azure-resourcemanager-enclave` library, targeting API version `2026-04-01`. The API surface is unchanged from `1.0.0-beta.1`; this release promotes the library to a stable, generally available version.

## 1.0.0-beta.1 (2026-07-17)

- Azure Resource Manager Azure Enclave client library for Java. This package contains Microsoft Azure SDK for Azure Enclave Management SDK. Microsoft Mission Resource Provider management API. Package api-version 2026-03-01-preview. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).
### Features Added

- Initial release for the azure-resourcemanager-enclave Java SDK.
