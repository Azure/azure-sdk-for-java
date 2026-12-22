# Release History

## 2.64.0-beta.1 (Unreleased)

### Features Added

### Breaking Changes

### Bugs Fixed

### Other Changes

## 2.63.3 (2026-12-11)

### Other Changes

#### Dependency Updates

- Upgraded `azure-resourcemanager-authorization` from `2.54.1` to version `2.54.2`.
- Upgraded `azure-resourcemanager-msi` from `2.55.1` to version `2.55.2`.
- Upgraded `azure-resourcemanager-resources` from `2.56.1` to version `2.56.2`.
- Upgraded `azure-resourcemanager-network` from `2.64.0` to version `2.64.1`.
- Upgraded `azure-resourcemanager-storage` from `2.60.1` to version `2.60.2`.

## 2.63.2 (2026-12-02)

### Features Added

- Package API versions: Compute to `2026-04-01`, ComputeDisk to `2026-03-02`, ComputeGallery to `2026-03-03`, and ComputeSku to `2021-07-01`.

## 2.63.1 (2026-11-02)

### Other Changes

#### Dependency Updates

- Upgraded `azure-resourcemanager-authorization` from `2.53.14` to version `2.54.1`.
- Upgraded `azure-resourcemanager-msi` from `2.54.3` to version `2.55.1`.
- Upgraded `azure-resourcemanager-resources` from `2.55.0` to version `2.56.1`.
- Upgraded `azure-resourcemanager-storage` from `2.58.2` to version `2.60.1`.
- Upgraded `azure-resourcemanager-network` from `2.62.0` to version `2.63.1`.

## 2.62.0 (2026-10-15)

- Package api-version Compute: 2026-04-01, ComputeDisk: 2026-03-02, ComputeGallery: 2026-03-03, ComputeSku: 2021-07-01.

### Features Added

* `models.FlexProfile` was added

#### `models.VirtualMachineScaleSetIpConfiguration` was modified

* `privateIPAddressPrefixLength()` was added
* `withPrivateIPAddressPrefixLength(java.lang.Integer)` was added

#### `models.VirtualMachineScaleSetUpdateIpConfiguration` was modified

* `privateIPAddressPrefixLength()` was added
* `withPrivateIPAddressPrefixLength(java.lang.Integer)` was added

#### `models.VirtualMachineNetworkInterfaceIpConfiguration` was modified

* `privateIPAddressPrefixLength()` was added
* `withPrivateIPAddressPrefixLength(java.lang.Integer)` was added

## 2.61.2 (2026-10-09)

### Other Changes

#### Dependency Updates

- Upgraded `azure-resourcemanager-resources` from `2.54.4` to version `2.55.0`.
- Upgraded `azure-resourcemanager-msi` from `2.54.2` to version `2.54.3`.
- Upgraded `azure-resourcemanager-storage` from `2.58.1` to version `2.58.2`.
- Upgraded `azure-resourcemanager-network` from `2.61.1` to version `2.61.2`.
- Upgraded `azure-resourcemanager-authorization` from `2.53.13` to version `2.53.14`.

## 2.61.1 (2026-10-06)

### Other Changes

#### Dependency Updates

- Upgraded `azure-resourcemanager-authorization` from `2.53.12` to version `2.53.13`.
- Upgraded `azure-resourcemanager-msi` from `2.54.1` to version `2.54.2`.
- Upgraded `azure-resourcemanager-resources` from `2.54.3` to version `2.54.4`.
- Upgraded `azure-resourcemanager-storage` from `2.57.2` to version `2.58.1`.
- Upgraded `azure-resourcemanager-network` from `2.60.1` to version `2.61.1`.

## 2.61.0 (2026-09-14)

### Features Added

* `models.ImageMetadataProfile` was added

* `models.SecretsProvisioningSettings` was added

* `models.MetadataKeyValue` was added

* `models.MetadataType` was added

* `models.GalleryImageVersionState` was added

* `models.SecretsProvisioningComponent` was added

* `models.DataDiskImageSecurityProfile` was added

* `models.SecretsProvisioningComponentName` was added

#### `models.ImageVersionSecurityProfile` was modified

* `withSecretsProvisioningSettings(models.SecretsProvisioningSettings)` was added
* `secretsProvisioningSettings()` was added

#### `models.ConfidentialVMEncryptionType` was modified

* `DATA_DISK_ENCRYPTED_WITH_CMK` was added

#### `models.SoftDeletePolicy` was modified

* `withGracePeriodInDays(java.lang.Integer)` was added
* `retentionPeriodInDays()` was added
* `withRetentionPeriodInDays(java.lang.Integer)` was added
* `gracePeriodInDays()` was added

#### `models.GalleryImageVersionUpdate` was modified

* `imageMetadataProfiles()` was added

#### `models.DataDiskImageEncryption` was modified

* `securityProfile()` was added
* `withSecurityProfile(models.DataDiskImageSecurityProfile)` was added

## 2.59.1 (2026-08-18)

### Other Changes

#### Dependency Updates

- Upgraded `azure-resourcemanager-msi` from `2.54.0` to version `2.54.1`.
- Upgraded `azure-resourcemanager-storage` from `2.57.1` to version `2.57.2`.
- Upgraded `azure-resourcemanager-authorization` from `2.53.10` to version `2.53.12`.
- Upgraded `azure-resourcemanager-network` from `2.59.1` to version `2.60.1`.
- Upgraded `azure-resourcemanager-resources` from `2.54.2` to version `2.54.3`.

## 2.60.0 (2026-08-12)

- Package api-version Compute: 2026-04-01, ComputeDisk: 2026-03-02, ComputeGallery: 2025-12-03, ComputeSku: 2021-07-01.

### Features Added

* `models.CapacityReservationType` was added

* `models.UrgencyLevel` was added

* `models.CapacityReservationStateInfo` was added

* `models.DiskAvailabilityPolicy` was added

* `models.ExtensionFeatureTag` was added

* `models.MigrateVMAvailabilityZoneInput` was added

* `models.ExtensionFeatureMetadata` was added

* `models.VirtualMachineDiskNetworkAccessPolicy` was added

* `models.ListVersionsExpandOptions` was added

* `models.VirtualMachineDiskProperties` was added

* `models.ReservationState` was added

* `models.ProcessorMode` was added

* `models.RunProfile` was added

* `models.VirtualMachineDiskDelayAction` was added

* `models.DiskApiVersion` was added

* `models.ReleaseCategory` was added

* `models.AdditionalDiskProperties` was added

#### `models.VirtualMachineScaleSetStorageProfile` was modified

* `diskApiVersion()` was added
* `withDiskApiVersion(models.DiskApiVersion)` was added

#### `models.ScheduleProfile` was modified

* `withMinimumCommitmentDays(java.lang.Integer)` was added
* `modifiableUntil()` was added
* `minimumCommitmentDays()` was added

#### `models.VirtualMachineScaleSetHardwareProfile` was modified

* `processorMode()` was added
* `withProcessorMode(models.ProcessorMode)` was added

#### `models.VirtualMachinePriorityTypes` was modified

* `SPOT_PLUS` was added

#### `models.StorageProfile` was modified

* `diskApiVersion()` was added
* `withDiskApiVersion(models.DiskApiVersion)` was added

#### `models.VirtualMachineScaleSetIpTag` was modified

* `withFirstPartyServiceTagId(java.lang.String)` was added
* `firstPartyServiceTagId()` was added

#### `models.VirtualMachineScaleSetUpdateStorageProfile` was modified

* `diskApiVersion()` was added
* `withDiskApiVersion(models.DiskApiVersion)` was added

#### `models.CapacityReservationInstanceViewWithName` was modified

* `reservationStateInfo()` was added

#### `models.HostEndpointSettings` was modified

* `withUseLocalFileRules(java.lang.Boolean)` was added
* `useLocalFileRules()` was added

#### `models.CapacityReservationProfile` was modified

* `disableCapacityReservationAssignment()` was added
* `withDisableCapacityReservationAssignment(java.lang.Boolean)` was added

#### `models.CapacityReservationInstanceView` was modified

* `reservationStateInfo()` was added

#### `models.VirtualMachineScaleSetManagedDiskParameters` was modified

* `additionalDiskProperties()` was added
* `withAdditionalDiskProperties(models.AdditionalDiskProperties)` was added

#### `models.ReservationType` was modified

* `OPEN` was added

#### `models.VirtualMachineIpTag` was modified

* `firstPartyServiceTagId()` was added
* `withFirstPartyServiceTagId(java.lang.String)` was added

#### `models.CapacityReservationUtilization` was modified

* `usedReservedCountBySubscription()` was added

#### `models.ManagedDiskParameters` was modified

* `additionalDiskProperties()` was added
* `withAdditionalDiskProperties(models.AdditionalDiskProperties)` was added

#### `models.HardwareProfile` was modified

* `withProcessorMode(models.ProcessorMode)` was added
* `processorMode()` was added

## 2.59.0 (2026-07-15)

### Features Added

* `models.ImmutabilityPolicyLockData` was added

* `models.ImmutabilityPolicyData` was added

* `models.ImmutabilityPolicyType` was added

* `models.ConfidentialVMVersion` was added

* `models.ImmutabilityPolicy` was added

#### `models.RollingUpgradeStatusCode` was modified

* `ROLLING_BACK` was added

#### `models.DiskSecurityProfile` was modified

* `confidentialVMVersion()` was added

#### `models.UpgradeState` was modified

* `ROLLING_BACK` was added

### Other Changes

- Updated `DiskRP api-version` to `2026-03-02`.

## 2.58.2 (2026-07-07)

### Other Changes

#### Dependency Updates

- Upgraded `azure-resourcemanager-network` from `2.58.3` to version `2.59.1`.

## 2.58.1 (2026-07-01)

### Other Changes

#### Dependency Updates

- Upgraded `azure-resourcemanager-storage` from `2.56.0` to version `2.56.1`.
- Upgraded `azure-resourcemanager-resources` from `2.54.1` to version `2.54.2`.
- Upgraded `azure-resourcemanager-authorization` from `2.53.9` to version `2.53.10`.
- Upgraded `azure-resourcemanager-network` from `2.58.2` to version `2.58.3`.
- Upgraded `azure-resourcemanager-msi` from `2.53.8` to version `2.53.9`.

* Deprecated unmanaged disk related methods on `VirtualMachine`, `VirtualMachineScaleSet` and `VirtualMachineScaleSetVM`, as unmanaged disks are being retired by Azure. Use managed disks instead.

## 2.58.0 (2026-06-17)

### Features Added

* `models.InterconnectBlockProperties` was added

* `models.InterconnectInstanceView` was added

* `models.AutomaticSkuMigrationPolicy` was added

* `models.InterconnectBlockProfile` was added

* `models.InterconnectBlockUpdate` was added

* `models.InterconnectBlockExpandTypes` was added

* `models.InterconnectGroupProfile` was added

* `models.InterconnectBlockInstanceView` was added

#### `models.VirtualMachineScaleSetVMProfile` was modified

* `interconnectBlockProfile()` was added
* `withInterconnectBlockProfile(models.InterconnectBlockProfile)` was added

#### `models.VirtualMachineScaleSetVMNetworkProfileConfiguration` was modified

* `interconnectGroupProfile()` was added
* `withInterconnectGroupProfile(models.InterconnectGroupProfile)` was added

#### `models.NetworkProfile` was modified

* `interconnectGroupProfile()` was added
* `withInterconnectGroupProfile(models.InterconnectGroupProfile)` was added

#### `models.VirtualMachineScaleSetNetworkProfile` was modified

* `interconnectGroupProfile()` was added
* `withInterconnectGroupProfile(models.InterconnectGroupProfile)` was added

#### `models.VirtualMachineScaleSetUpdateVMProfile` was modified

* `interconnectBlockProfile()` was added
* `withInterconnectBlockProfile(models.InterconnectBlockProfile)` was added

#### `models.VirtualMachineScaleSetUpdateNetworkProfile` was modified

* `withInterconnectGroupProfile(models.InterconnectGroupProfile)` was added
* `interconnectGroupProfile()` was added

#### `models.SkuProfile` was modified

* `automaticSkuMigrationPolicy()` was added
* `withAutomaticSkuMigrationPolicy(models.AutomaticSkuMigrationPolicy)` was added

### Other Changes

- Updated `ComputeRP api-version` to `2026-03-01`.

## 2.57.1 (2026-05-05)

### Other Changes

#### Dependency Updates

- Upgraded `azure-resourcemanager-network` from `2.58.1` to version `2.58.2`.
- Upgraded `azure-resourcemanager-storage` from `2.55.4` to version `2.55.5`.
- Upgraded `azure-resourcemanager-resources` from `2.54.0` to version `2.54.1`.
- Upgraded `azure-resourcemanager-msi` from `2.53.7` to version `2.53.8`.
- Upgraded `azure-resourcemanager-authorization` from `2.53.8` to version `2.53.9`.

## 2.57.0 (2026-04-21)

### Breaking Changes

#### Changes to `ComputeManagementClient` Class

- Moved `ComputeManager.serviceClient().getCloudServiceRoleInstances()` to `ComputeManager.cloudServiceClient().getCloudServiceRoleInstances()`.
- Moved `ComputeManager.serviceClient().getCloudServiceRoles()` to `ComputeManager.cloudServiceClient().getCloudServiceRoles()`.
- Moved `ComputeManager.serviceClient().getCloudServices()` to `ComputeManager.cloudServiceClient().getCloudServices()`.
- Moved `ComputeManager.serviceClient().getCloudServicesUpdateDomains()` to `ComputeManager.cloudServiceClient().getCloudServicesUpdateDomains()`.
- Moved `ComputeManager.serviceClient().getCloudServiceOperatingSystems()` to `ComputeManager.cloudServiceClient().getCloudServiceOperatingSystems()`.

### Other Changes

#### Dependency Updates

- Updated `ComputeRP api-version` to `2025-11-01`.

## 2.56.3 (2026-03-30)

### Other Changes

#### Dependency Updates

- Upgraded `azure-resourcemanager-authorization` from `2.53.7` to version `2.53.8`.
- Upgraded `azure-resourcemanager-storage` from `2.55.3` to version `2.55.4`.
- Upgraded `azure-resourcemanager-msi` from `2.53.6` to version `2.53.7`.
- Upgraded `azure-resourcemanager-network` from `2.58.0` to version `2.58.1`.
- Upgraded `azure-resourcemanager-resources` from `2.53.6` to version `2.54.0`.

## 2.56.2 (2026-02-26)

### Other Changes

#### Dependency Updates

- Upgraded core dependencies.

## 2.56.1 (2026-01-29)

### Other Changes

#### Dependency Updates

- Upgraded core dependencies.

## 2.56.0 (2026-01-12)

### Other Changes

#### Dependency Updates

- Updated `GalleryRP api-version` to `2025-03-03`.

## 2.55.1 (2025-11-24)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.55.0 (2025-11-17)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.54.1 (2025-10-27)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.54.0 (2025-09-30)

### Other Changes

- Deprecated `KnownWindowsVirtualMachineImage.WINDOWS_SERVER_2012_R2_DATACENTER`. 
  Refer [New options for Windows Server 2012/R2 end of support from Azure](https://www.microsoft.com/windows-server/blog/2023/07/18/new-options-for-windows-server-2012-r2-end-of-support-from-azure).

#### Dependency Updates

- Updated `api-version` to `2025-04-01`.

## 2.53.3 (2025-09-24)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.53.2 (2025-08-27)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.53.1 (2025-08-05)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.53.0 (2025-07-25)

### Breaking Changes

- `STANDARD_SSD_LRS` is now moved to `EdgeZoneStorageAccountType` from `StorageAccountType`.
- Changed `VirtualMachineScaleSetStorageProfile`'s `diskControllerType` property type from `String` to `DiskControllerTypes`.

### Other Changes

#### Dependency Updates

- Updated `api-version` of DiskRP to `2025-01-02`.

## 2.52.0 (2025-06-27)

### Features Added

- Supported `beginCreate(Context)` in `VirtualMachine`.
- Supported `beginDeleteByResourceGroup(Context)` and `beginDeleteById(Context)` in `VirtualMachines`.
- Supported `beginCreate` in `Snapshot`.
- Supported `beginDeleteByResourceGroup` and `beginDeleteById` in `Snapshots`.
- Supported `beginCreate(Context)` in `Disk`.
- Supported `beginDeleteByResourceGroup(Context)` and `beginDeleteById(Context)` in `Disks`.
- Supported `getPrimaryNetworkInterface(Context)` in `VirtualMachine`.

## 2.51.0 (2025-05-26)

### Features Added

- Supported setting disk IOPS and throughput for `Disk`.
- Supported setting maximum shares for `Disk`.

## 2.50.0 (2025-04-24)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.49.0 (2025-03-28)

### Other Changes

#### Dependency Updates

- Updated `api-version` of ComputeRP to `2024-11-01`.

## 2.48.0 (2025-02-28)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.47.0 (2025-01-24)

### Other Changes

#### Dependency Updates

- Updated `api-version` of CloudserviceRP to `2024-11-04`.

## 2.46.0 (2024-12-23)

### Other Changes

#### Dependency Updates

- Updated `api-version` of GalleryRP to `2024-03-03`.

## 2.45.0 (2024-11-28)

### Features Added

- Supported `capacityReservationGroupId` and `withCapacityReservationGroup` methods for `VirtualMachine`.
- Supported enabling write accelerator for OS disk and data disks in `VirtualMachine` class.

## 2.44.0 (2024-10-25)

### Features Added

- Supported creating `GalleryImageVersion` from source virtual machine by specifying `withSourceVirtualMachine`.

### Bugs Fixed

- Fixed a bug that VM state not refreshed after calling `VirtualMachine.deallocate`.

## 2.43.0 (2024-09-27)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.42.0 (2024-08-23)

### Features Added

- Supported enabling ultra SSD in `VirtualMachine` class.

### Bugs Fixed

- Fixed a bug that `ClassCastException` occurs for some Virtual Machines with extensions.

### Other Changes

- Replaced `Jackson` with `azure-json` for serialization/deserialization.

#### Dependency Updates

- Updated `api-version` of ComputeRP to `2024-07-01`.

## 2.41.0 (2024-07-25)

### Breaking Changes

- Changed type from `List<VirtualMachineExtensionInner>` to `List<String>` of `excludeExtensions` property in `SecurityPostureReference` class.

### Other Changes

#### Dependency Updates

- Updated `api-version` of DiskRP to `2024-03-02`.

## 2.40.0 (2024-06-24)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.39.0 (2024-05-24)

### Features Added

- Supported disabling public network access in `Disk` via `disablePublicNetworkAccess()`, for private link feature.
- Supported disabling public network access in `Snapshot` via `disablePublicNetworkAccess()`, for private link feature.

## 2.38.0 (2024-04-16)

### Other Changes

#### Dependency Updates

- Updated `api-version` of ComputeRP to `2024-03-01`.

## 2.37.0 (2024-03-22)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.36.0 (2024-02-29)

### Features Added

- Supported `withNetworkInterfacesDeleteOptions(DeleteOptions)` and `withDataDisksDeleteOptions(DeleteOptions)` for `VirtualMachine`.

### Other Changes

#### Dependency Updates

- Updated `api-version` of GalleryRP to `2023-07-03`.

## 2.35.0 (2024-01-26)

### Features Added

- Supported `WINDOWS_DESKTOP_10_PRO` in `KnownWindowsVirtualMachineImage`.
- Added `withEncryptionAtHost` in `VirtualMachine`.

### Other Changes

#### Dependency Updates

- Updated `api-version` to `2023-10-02`.

## 2.34.0 (2023-12-22)

### Features Added

- Supported `userData` for `VirtualMachine` in create and update.

### Other Changes

#### Dependency Updates

- Updated `api-version` to `2023-09-01`.

## 2.33.0 (2023-11-24)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.32.0 (2023-10-27)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.31.0 (2023-09-28)

### Features Added

- Supported `listByVirtualMachineScaleSet` for `VirtualMachines`.

### Bugs Fixed

- Fixed a bug that `VirtualMachineCustomImages.getById()` returns `HyperVGenerationTypes.V1` for all instances. ([#36619](https://github.com/Azure/azure-sdk-for-java/issues/36619))

## 2.30.0 (2023-08-25)

### Features Added

- Supported updating delete options for OS disk, data disks and network interfaces attached to `VirtualMachine`.

### Bugs Fixed

- Fixed bug that create proximity placement group with `VirtualMachineScaleSet` fails. ([#36417](https://github.com/Azure/azure-sdk-for-java/issues/36417))

### Other Changes

#### Dependency Updates

- Updated `api-version` to `2023-07-01`.

## 2.29.0 (2023-07-28)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.28.0 (2023-06-25)

### Features Added

- Supported `withLogicalSectorSizeInBytes` in `Disk`.
- Supported `PREMIUM_V2_LRS` in `DiskSkuTypes`.

## 2.27.0 (2023-05-25)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.26.0 (2023-04-21)

### Features Added

- Supported `timeCreated()` in `VirtualMachineScaleSetVM` and `VirtualMachine`.

### Breaking Changes

- Changed type from `ApiEntityReference` to `DiskRestorePointAttributes` of `diskRestorePoint` property in `RestorePointSourceVMDataDisk` and `RestorePointSourceVmosDisk` class.
- Removed some setters in `RestorePointSourceMetadata`, `RestorePointSourceVmosDisk`, `RestorePointSourceVmosDisk` class. It should not affect customer, as these properties are read-only.
- Removed `id` property from classes. It should not affect customer, as these properties does not exist in runtime.

### Other Changes

#### Dependency Updates

- Updated `api-version` to `2023-03-01`.

## 2.25.0 (2023-03-24)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources.

## 2.24.0 (2023-02-17)

### Bugs Fixed

- Fixed wrong javadocs of `withSsh()` in `VirtualMachine` and `VirtualMachineScaleSet`.
- Fixed a bug that scaling up scale sets results in outdated models for existing VMs.

## 2.23.0 (2023-01-27)

### Other Changes

#### Dependency Updates

- Updated `api-version` to `2022-11-01`.

## 2.22.0 (2022-12-23)

### Features Added

- Supported `withHibernationSupport` method in `Disk` to support hibernation for the OS on the disk.

## 2.21.0 (2022-11-24)

### Features Added

- Supported `withCopyStart` method in `Snapshot` for copying incremental snapshot from incremental snapshot.
- Supported `awaitCopyStartCompletion` and `awaitCopyStartCompletionAsync` method in `Snapshot`.
- Supported `copyCompletionPercent` and `copyCompletionError` method in `Snapshot` for retrieving `CopyStart` progress.
- Supported `withTrustedLaunch`, `withSecureBoot` and `withVTpm` methods in `VirtualMachine`.
- Supported `UBUNTU_SERVER_18_04_LTS_GEN2`, `UBUNTU_SERVER_20_04_LTS` and `UBUNTU_SERVER_20_04_LTS_GEN2` in `KnownLinuxVirtualMachineImage`.
- Supported `WINDOWS_SERVER_2019_DATACENTER_GEN2`, `WINDOWS_SERVER_2019_DATACENTER_WITH_CONTAINERS_GEN2`, 
  `WINDOWS_SERVER_2016_DATACENTER_GEN2` and `WINDOWS_DESKTOP_10_21H2_PRO_GEN2` in `KnownWindowsVirtualMachineImage`.
- Supported `withTrustedLaunch` and `withHyperVGeneration` methods in `GalleryImage`.

### Breaking Changes

- Property `uri` removed from class `GalleryArtifactVersionSource`. This property was non-functional.
- Type of property `GalleryImageVersionStorageProfile.source` changed to the class `GalleryArtifactVersionFullSource`, a subclass of `GalleryArtifactVersionSource`.
- Type of property `GalleryOSDiskImage.source` changed to the class `GalleryDiskImageSource`, a subclass of `GalleryArtifactVersionSource`.

### Other Changes

#### Dependency Updates

- Updated Gallery to `2022-03-03`.

## 2.20.0 (2022-10-26)

### Bugs Fixed

- Fixed bug where `getInstanceView()` in `VirtualMachineExtension` throws NPE if the VM is in deallocated state.

## 2.19.0 (2022-09-23)

### Breaking Changes

- Property `protectedSettingsFromKeyVault` in `VirtualMachineExtensionUpdate` changed from `Object` to `KeyVaultSecretReference`.

### Other Changes

#### Dependency Updates

- Updated `api-version` to `2022-08-01`.

## 2.18.0 (2022-08-26)

### Bugs Fixed

- Fixed bug where `withDataFromDisk(Disk managedDisk)` in `Snapshot` mistakenly used SKU from Disk. ([#29811](https://github.com/Azure/azure-sdk-for-java/issues/29811))

## 2.17.0 (2022-07-25)

### Breaking Changes

- Property `protectedSettings` in `CloudServiceExtensionProperties` changed from `String` to `Object`.
- Property `settings` in `CloudServiceExtensionProperties` changed from `String` to `Object`.
- Property `communityGalleryInfo` in `SharingProfile` changed from `Object` to `CommunityGalleryInfo`.

### Other Changes

#### Dependency Updates

- Updated `api-version` to `2022-04-04`.

## 2.16.0 (2022-06-24)

### Features Added

- Supported swapping OS disk in `VirtualMachine`.

### Breaking Changes

- Provisioning state in gallery changed to `GalleryProvisioningState`.
- User assigned identity in virtual machine scale set changed to `VirtualMachineIdentityUserAssignedIdentities`.

### Other Changes

#### Dependency Updates

- Updated `api-version` to `2022-03-02`.

## 2.15.0 (2022-05-25)

### Features Added

- Supported `DiskEncryptionSet` for disk encryption set.

### Other Changes

#### Dependency Updates

- Updated `api-version` to `2022-03-01`.

## 2.14.0 (2022-04-11)

### Features Added

- Supported `virtualMachineSizeType()` in `VirtualMachineSize` as a typed alias of `name`.
- Supported ephemeral OS disk in `VirtualMachineScaleSet`.

## 2.13.0 (2022-03-11)

### Features Added

- Supported disk encryption set in `Disk` and `VirtualMachine`.
- Changed to use PATCH for `GalleryImage` update.
- Supported ephemeral OS disk in `VirtualMachine`.
- Supported creating `VirtualMachine` with existing `VirtualMachineScaleSet`.

### Other Changes

#### Dependency Updates

- Updated `api-version` to `2021-12-01`.

## 2.12.0 (2022-02-14)

### Features Added

- Supported option of `filter` and `expand` for list instances of virtual machines by `VirtualMachineScaleSetVMs.list`.
- Changed to include the instance view of the virtual machine, when getting the virtual machine by `VirtualMachineScaleSetVMs.getInstance`.
- Supported batch deallocate, powerOff, start, restart, redeploy for `VirtualMachineScaleSetVMs`.
- Supported deep deletion on virtual machine via `withPrimaryNetworkInterfaceDeleteOptions`, `withOSDiskDeleteOptions`, `withDataDiskDefaultDeleteOptions` in `VirtualMachine` during create.

### Other Changes

#### Dependency Updates

- Updated `api-version` to `2021-11-01`.

## 2.11.0 (2022-01-17)

### Features Added

- Supported Flexible orchestration mode for `VirtualMachineScaleSet` during create.

### Other Changes

#### Dependency Updates

- Updated `api-version` to `2021-08-01`.

## 2.10.0 (2021-11-22)

### Features Added

- Supported hibernation for `VirtualMachine` (preview).
- Supported `withPlan()` for `VirtualMachineScaleSet` during create.
- Supported `getNetworkInterfaceByInstanceIdAsync()` in `VirtualMachineScaleSet`.
- Supported `getNetworkInterfaceAsync()` in `VirtualMachineScaleSetVM`.
- Supported `orchestrationMode()` in `VirtualMachineScaleSet`.

## 2.9.0 (2021-10-21)

### Other Changes

#### Dependency Updates

- Updated core dependency from resources

## 2.8.0 (2021-09-15)

### Dependency Updates

- Updated `api-version` to `2021-07-01`.

### Breaking Changes

- Removed unused class `ManagedArtifact`.

## 2.7.0 (2021-08-12)

### Dependency Updates

- Updated `api-version` to `2021-04-01`.

### Breaking Changes

- Property `publicIpAddressSkuName` in `PublicIpAddressSku` is renamed to `name`.
- Property `publicIpAddressSkuTier` in `PublicIpAddressSku` is renamed to `tier`.
- Enum `SecurityTypes` changed to subclass of `ExpandableStringEnum`.

## 2.6.0 (2021-06-18)

- Supported boot diagnostics with managed storage account.

## 2.5.0 (2021-05-28)
- Refreshed `api-version` `2021-03-01`

## 2.4.0 (2021-04-28)

- Updated core dependency from resources

## 2.3.0 (2021-03-30)

- Updated `api-version` to `2021-03-01`
- Corrected class type for `EncryptionImages`, `GalleryImageVersionStorageProfile`, `GalleryImageVersionUpdate`, `ImageDataDisk`, `ManagedDiskParameters`, `VirtualMachineScaleSetManagedDiskParameters`

## 2.2.0 (2021-02-24)

- Updated `api-version` to `2020-12-01`
- Supported force deletion on virtual machines and virtual machine scale sets
- Removed container service as it is deprecated in compute, please use `KubernetesCluster` from `azure-resourcemanager-containerservice`

## 2.1.0 (2020-11-24)

- Updated core dependency from resources

## 2.0.0 (2020-10-19)

- Updated core dependency from resources

## 2.0.0-beta.4 (2020-09-02)

- Supported beginCreate/beginDelete for VirtualMachine and Disk
- Updated `runPowerShellScript` parameters in VirtualMachine
