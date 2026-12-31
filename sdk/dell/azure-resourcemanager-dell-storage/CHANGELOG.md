# Release History

## 1.1.0-beta.1 (2026-12-15)

- Azure Resource Manager Dell Storage client library for Java. This package contains Microsoft Azure SDK for Dell Storage Management SDK. Dell Storage service. Package api-version 2026-03-01-preview. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Features Added

- Package API version: Dell.Storage to `2026-03-01-preview`.
* `models.LatestLinkedSaaSResponse` was added

#### `models.MarketplaceDetails` was modified

* `withSaasResourceId(java.lang.String)` was added
* `saasResourceId()` was added

#### `models.FileSystems` was modified

* `latestLinkedSaaS(java.lang.String,java.lang.String)` was added
* `latestLinkedSaaSWithResponse(java.lang.String,java.lang.String,com.azure.core.util.Context)` was added

#### `models.FileSystemResource` was modified

* `latestLinkedSaaS()` was added
* `latestLinkedSaaSWithResponse(com.azure.core.util.Context)` was added

## 1.0.0 (2025-12-29)

- Azure Resource Manager Dell Storage client library for Java. This package contains Microsoft Azure SDK for Dell Storage Management SDK. Dell Storage service. Package api-version 2025-03-21. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Breaking Changes

#### `models.UserDetails` was modified

* `validate()` was removed

#### `models.EncryptionIdentityUpdateProperties` was modified

* `validate()` was removed

#### `models.EncryptionIdentityProperties` was modified

* `validate()` was removed

#### `models.EncryptionProperties` was modified

* `validate()` was removed

#### `models.UserAssignedIdentity` was modified

* `validate()` was removed

#### `models.Capacity` was modified

* `validate()` was removed

#### `models.FileSystemResourceProperties` was modified

* `validate()` was removed

#### `models.MarketplaceDetails` was modified

* `validate()` was removed

#### `models.FileSystemResourceUpdateProperties` was modified

* `validate()` was removed

#### `models.ManagedServiceIdentityUpdate` was modified

* `validate()` was removed

#### `models.ManagedServiceIdentity` was modified

* `validate()` was removed

#### `models.OperationDisplay` was modified

* `validate()` was removed

#### `models.EncryptionUpdateProperties` was modified

* `validate()` was removed

#### `models.FileSystemResourceUpdate` was modified

* `validate()` was removed

## 1.0.0-beta.1 (2025-05-08)

- Azure Resource Manager Dell Storage client library for Java. This package contains Microsoft Azure SDK for Dell Storage Management SDK. Dell Storage service. Package api-version 2025-03-21-preview. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).
### Features Added

- Initial release for the azure-resourcemanager-dell-storage Java SDK.
