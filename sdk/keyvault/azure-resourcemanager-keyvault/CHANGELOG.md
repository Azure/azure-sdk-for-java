# Release History

## 2.58.0-beta.2 (Unreleased)

### Features Added

### Breaking Changes

### Bugs Fixed

### Other Changes

## 2.58.0-beta.1 (2026-11-11)

- Package api-version 2026-10-01-preview.

### Features Added

* `models.NetworkSecurityPerimeter` was added

* `models.WrappingKeyConfiguration` was added

* `models.ProvisioningIssueProperties` was added

* `models.WrappingKeyValue` was added

* `models.NetworkSecurityPerimeterConfigurationProperties` was added

* `models.WrappingKeyAuthenticationData` was added

* `models.TokenBindingParameters` was added

* `models.IssueType` was added

* `models.AccessRule` was added

* `models.NetworkSecurityPerimeterConfigurationProvisioningState` was added

* `models.ResourceAssociation` was added

* `models.AccessRuleDirection` was added

* `models.AccessRulePropertiesSubscription` was added

* `models.Severity` was added

* `models.ProvisioningIssue` was added

* `models.AccessRuleProperties` was added

* `models.ResourceAssociationAccessMode` was added

* `models.TokenBindingMode` was added

* `models.TokenBindingStrength` was added

* `models.NetworkSecurityProfile` was added

#### `models.VaultPatchParameters` was modified

* `withIdentity(models.ManagedServiceIdentity)` was added
* `identity()` was added

#### `models.VaultProperties` was modified

* `enableCrossTenantAccessProtection()` was added
* `withTokenBindingParameters(models.TokenBindingParameters)` was added
* `withEnableCrossTenantAccessProtection(java.lang.Boolean)` was added
* `protectionKeysWrappingKey()` was added
* `tokenBindingParameters()` was added
* `withProtectionKeysWrappingKey(models.WrappingKeyConfiguration)` was added

#### `models.VaultPatchProperties` was modified

* `protectionKeysWrappingKey()` was added
* `withProtectionKeysWrappingKey(models.WrappingKeyConfiguration)` was added
* `withTokenBindingParameters(models.TokenBindingParameters)` was added
* `enableCrossTenantAccessProtection()` was added
* `tokenBindingParameters()` was added
* `withEnableCrossTenantAccessProtection(java.lang.Boolean)` was added

#### `models.VaultCreateOrUpdateParameters` was modified

* `withIdentity(models.ManagedServiceIdentity)` was added
* `identity()` was added

## 2.57.2 (2026-12-11)

### Other Changes

#### Dependency Updates

- Upgraded `azure-security-keyvault-secrets` from `4.12.0` to version `4.13.3`.
- Upgraded `azure-resourcemanager-resources` from `2.55.0` to version `2.56.2`.
- Upgraded `azure-resourcemanager-authorization` from `2.53.14` to version `2.54.2`.
- Upgraded `azure-security-keyvault-keys` from `4.11.3` to version `4.13.2`.

## 2.57.1 (2026-11-02)

### Other Changes

#### Dependency Updates

- Upgraded `azure-security-keyvault-secrets` from `4.11.3` to version `4.13.1`.
- Upgraded `azure-resourcemanager-resources` from `2.55.0` to version `2.56.1`.
- Upgraded `azure-security-keyvault-keys` from `4.11.3` to version `4.12.1`.
- Upgraded `azure-resourcemanager-authorization` from `2.53.14` to version `2.54.1`.

## 2.56.0 (2026-10-12)

- Package api-version 2026-05-15.

### Breaking Changes

#### `models.ManagedHsmSkuName` was modified

* `toString()` was removed
* `models.ManagedHsmSkuName[] values()` -> `java.util.Collection values()`
* `valueOf(java.lang.String)` was removed

### Features Added

#### `models.JsonWebKeyType` was modified

* `OCT_HSM` was added

#### `models.ManagedHsmSkuName` was modified

* `ManagedHsmSkuName()` was added
* `STANDARD_B5V2` was added
* `STANDARD_B10V2` was added
* `STANDARD_B20V2` was added
* `STANDARD_B1V2` was added
* `STANDARD_B15V2` was added

## 2.55.6 (2026-10-09)

### Other Changes

#### Dependency Updates

- Upgraded `azure-resourcemanager-resources` from `2.54.4` to version `2.55.0`.
- Upgraded `azure-resourcemanager-authorization` from `2.53.13` to version `2.53.14`.

## 2.55.5 (2026-10-06)

### Other Changes

#### Dependency Updates

- Upgraded `azure-security-keyvault-secrets` from `4.11.2` to version `4.11.3`.
- Upgraded `azure-security-keyvault-keys` from `4.11.2` to version `4.11.3`.
- Upgraded `azure-resourcemanager-resources` from `2.54.3` to version `2.54.4`.
- Upgraded `azure-resourcemanager-authorization` from `2.53.12` to version `2.53.13`.

## 2.55.4 (2026-08-18)

### Other Changes

#### Dependency Updates

- Upgraded `azure-security-keyvault-keys` from `4.11.0` to version `4.11.2`.
- Upgraded `azure-resourcemanager-authorization` from `2.53.9` to version `2.53.12`.
- Upgraded `azure-resourcemanager-resources` from `2.54.2` to version `2.54.3`.
- Upgraded `azure-security-keyvault-secrets` from `4.11.0` to version `4.11.2`.

## 2.55.3 (2026-07-01)

### Other Changes

#### Dependency Updates

- Upgraded `azure-resourcemanager-authorization` from `2.53.9` to version `2.53.10`.
- Upgraded `azure-resourcemanager-resources` from `2.54.1` to version `2.54.2`.
- Upgraded `azure-security-keyvault-secrets` from `4.10.7` to version `4.11.1`.
- Upgraded `azure-security-keyvault-keys` from `4.10.7` to version `4.11.1`.


## 2.55.2 (2026-05-05)

### Other Changes

#### Dependency Updates

- Upgraded `azure-security-keyvault-secrets` from `4.10.6` to version `4.10.7`.
- Upgraded `azure-security-keyvault-keys` from `4.10.6` to version `4.10.7`.
- Upgraded `azure-resourcemanager-resources` from `2.54.0` to version `2.54.1`.
- Upgraded `azure-resourcemanager-authorization` from `2.53.7` to version `2.53.9`.

## 2.55.1 (2026-03-30)

### Other Changes

#### Dependency Updates

- Upgraded `azure-resourcemanager-authorization` from `2.53.7` to version `2.53.8`.
- Upgraded `azure-security-keyvault-keys` from `4.10.5` to version `4.10.6`.
- Upgraded `azure-security-keyvault-secrets` from `4.10.5` to version `4.10.6`.


## 2.55.0 (2026-03-17)

### Breaking Changes

#### `models.ManagedHsmResource` was removed

### Other Changes

#### Dependency Updates

- Updated `api-version` to `2026-02-01`.

## 2.54.2 (2026-01-29)

### Other Changes

#### Dependency Updates

- Upgraded `azure-resourcemanager-authorization` from `2.53.5` to version `2.53.6`.

## 2.54.1 (2025-11-24)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.54.0 (2025-11-10)

### Other Changes

#### Dependency Updates

- Updated `api-version` to `2025-05-01`.

## 2.53.4 (2025-10-27)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.53.3 (2025-09-25)

### Other Changes

#### Dependency Updates

- Upgraded `azure-resourcemanager-resources` from `2.53.1` to version `2.53.3`.
- Upgraded `azure-security-keyvault-keys` from `4.10.2` to version `4.10.3`.
- Upgraded `azure-security-keyvault-secrets` from `4.10.2` to version `4.10.3`.
- Upgraded `azure-resourcemanager-authorization` from `2.53.1` to version `2.53.3`.

## 2.53.2 (2025-08-27)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.53.1 (2025-08-05)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.53.0 (2025-07-25)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.52.0 (2025-06-27)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.51.0 (2025-05-26)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.50.0 (2025-04-24)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.49.0 (2025-03-28)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.48.0 (2025-02-28)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.47.0 (2025-01-24)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.46.0 (2024-12-23)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.45.0 (2024-11-28)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.44.0 (2024-10-25)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.43.0 (2024-09-27)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.42.0 (2024-08-23)

### Other Changes

- Replaced `Jackson` with `azure-json` for serialization/deserialization.

## 2.41.0 (2024-07-25)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.40.0 (2024-06-24)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.39.0 (2024-05-24)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.38.0 (2024-04-16)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.37.0 (2024-03-22)

### Features Added

- Supported disabling public network access in `Vault` via `disablePublicNetworkAccess()`, for private link feature.

## 2.36.0 (2024-02-29)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.35.0 (2024-01-26)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.34.0 (2023-12-22)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.33.0 (2023-11-24)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.32.0 (2023-10-27)

### Other Changes

#### Dependency Updates

- Updated `api-version` to `2023-07-01`.
- 
## 2.31.0 (2023-09-28)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.30.0 (2023-08-25)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.29.0 (2023-07-28)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.28.0 (2023-06-25)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.27.0 (2023-05-25)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.26.0 (2023-04-21)

### Features Added

- Supported `ManagedHsm` for Azure Key Vault Managed HSM.

### Other Changes

#### Dependency Updates

- Updated `api-version` to `2023-02-01`.

## 2.25.0 (2023-03-24)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.24.0 (2023-02-17)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.23.0 (2023-01-27)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.22.0 (2022-12-23)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.21.0 (2022-11-24)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.20.0 (2022-10-26)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.19.0 (2022-09-23)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.18.0 (2022-08-26)

### Breaking Changes

- Removed class `PrivateEndpointConnectionsDeleteHeaders`.
- Removed class `PrivateEndpointConnectionsDeleteResponse`.
- Added parameter `HttpHeaders` to the constructor of class `PrivateEndpointConnectionsPutHeaders`.
- Changed return type of method `actionsRequired` in `PrivateLinkServiceConnectionState` from `String` to `ActionsRequired`.
- Changed parameter type of method `withActionsRequired` in `PrivateLinkServiceConnectionState` from `String` to `ActionsRequired`.

### Other Changes

#### Dependency Updates

- Updated `api-version` to `2021-10-01`.

## 2.17.0 (2022-07-25)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.16.0 (2022-06-24)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.15.0 (2022-05-25)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.14.0 (2022-04-11)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.13.0 (2022-03-11)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.12.0 (2022-02-14)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources

## 2.11.0 (2022-01-17)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources

## 2.10.0 (2021-11-22)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources

## 2.9.0 (2021-10-21)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources

## 2.8.0 (2021-09-15)

### Dependency Updates

- Updated core dependency from resources

## 2.7.0 (2021-08-12)

### Dependency Updates

- Updated core dependency from resources

## 2.6.0 (2021-06-18)

- Updated core dependency from resources

## 2.5.0 (2021-05-28)
- Updated `api-version` to `2019-09-01`
- Soft-delete protection in `Vault` is enabled by default. A soft-deleted `Vault` can be purged via `Vaults.purgeDeleted`.
- Supported `withRoleBasedAccessControl` for `Vault`

## 2.4.0 (2021-04-28)

- Supported Private Link in `Vault`

## 2.3.0 (2021-03-30)

- Updated core dependency from resources

## 2.2.0 (2021-02-24)

- Updated core dependency from resources

## 2.1.0 (2020-11-24)

- Updated core dependency from resources

## 2.0.0 (2020-10-19)

- Supported `enableByNameAndVersion` and `disableByNameAndVersion` method in `Secrets`.
- Added `enabled` method in `Secret`.
- Renamed `getAttributes`, `getTags`, `isManaged` method to `attributes`, `tags`, `managed` in `Key`.
- Updated `list` method in `Keys` and `Secrets`. It will no longer retrieve key and secret value. Key can be retrieved via `getJsonWebKey`. Secret value can be retrieved via `getValue`.

## 2.0.0-beta.4 (2020-09-02)

- Updated core dependency from resources
