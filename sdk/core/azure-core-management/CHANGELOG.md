# Release History

## 1.21.0-beta.1 (Unreleased)

### Features Added

- Added `ExternalEvaluationPolicy` to support the Azure Policy external evaluation ("Invoke") flow. When every
  blocking policy violation requires a policy token, the policy acquires one through the client pipeline and retries
  the operation.

### Breaking Changes

### Bugs Fixed

### Other Changes

## 1.20.1 (2026-12-02)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.61.0` to `1.62.0`.

## 1.20.0 (2026-10-27)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.60.0` to `1.61.0`.

## 1.19.8 (2026-09-29)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.59.1` to `1.60.0`.

## 1.19.7 (2026-08-27)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.59.0` to `1.59.1`.

## 1.19.6 (2026-08-12)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.58.1` to `1.59.0`.
- Upgraded Reactor from `3.7.18` to `3.7.19`.

## 1.19.5 (2026-06-08)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.58.0` to `1.58.1`.
- Upgraded Reactor from `3.7.17` to `3.7.18`.

## 1.19.4 (2026-04-28)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.57.1` to `1.58.0`.
- Upgraded Reactor from `3.7.14` to `3.7.17`.

## 1.19.3 (2026-01-15)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.57.0` to `1.57.1`.
- Upgraded Reactor from `3.7.11` to `3.7.14`. ([#47611](https://github.com/Azure/azure-sdk-for-java/pull/47611))

## 1.19.2 (2025-10-06)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.56.1` to `1.57.0`.
- Upgraded Reactor from `3.7.9` to `3.7.11`. ([#46894](https://github.com/Azure/azure-sdk-for-java/pull/46894))

## 1.19.1 (2025-09-05)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.56.0` to `1.56.1`.

## 1.19.0 (2025-08-07)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.55.5` to `1.56.0`.
- Upgraded Reactor from `3.4.41` to `3.7.8`. ([#46207](https://github.com/Azure/azure-sdk-for-java/pull/46207))

## 1.18.1 (2025-06-26)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.55.4` to `1.55.5`.

## 1.18.0 (2025-06-05)

### Features Added

- Added new Azure regions:
  - `Region.MEXICO_CENTRAL`
  - `Region.SPAIN_CENTRAL`
  - `Region.POLAND_CENTRAL`
  - `Region.INDONESIA_CENTRAL`
  - `Region.NEW_ZEALAND_NORTH`

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.55.3` to `1.55.4`.

## 1.17.0 (2025-03-10)

### Features Added

- Added sync-stack support `SyncPollerFactory`, for Azure Resource Manager(ARM) long-running-operation(LRO).

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.55.2` to `1.55.3`.

## 1.16.2 (2025-02-20)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.55.1` to `1.55.2`.

## 1.16.1 (2025-02-12)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.55.0` to `1.55.1`.

## 1.16.0 (2025-02-06)

### Features Added

- Added `AzureProfile(AzureCloud azureCloud)` constructor overload.

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.54.1` to `1.55.0`.

## 1.15.6 (2024-11-14)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.54.0` to `1.54.1`.

## 1.15.5 (2024-11-01)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.53.0` to `1.54.0`.

## 1.15.4 (2024-10-01)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.52.0` to `1.53.0`.

## 1.15.3 (2024-09-12)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.51.0` to `1.52.0`.

## 1.15.2 (2024-07-31)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.50.0` to `1.51.0`.

## 1.15.1 (2024-07-12)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.49.1` to `1.50.0`.

## 1.15.0 (2024-06-06)

### Features Added

- Added new Azure region `Region.ISRAEL_CENTRAL`.
- `SubResource` now implements `JsonSerializable`.

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.49.0` to `1.49.1`.

## 1.14.0 (2024-05-01)

### Features Added

- Added `managedHsmDnsSuffix` getter and `storageEndpointSuffix` to `AzureEnvironment`. ([#39647](https://github.com/Azure/azure-sdk-for-java/pull/39647))

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.48.0` to `1.49.0`.

## 1.13.0 (2024-04-05)

### Features Added

- Added support for `azure-json` by having serializable models implement `JsonSerializable`.

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.47.0` to `1.48.0`.

## 1.12.0 (2024-03-01)

### Features Added

- Added new Azure region `Region.ITALY_NORTH`.

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.46.0` to `1.47.0`.

## 1.11.10 (2024-02-02)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.45.1` to `1.46.0`.

## 1.11.8 (2023-11-03)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.44.1` to `1.45.0`.

## 1.11.7 (2023-10-17)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.44.0` to `1.44.1`.

## 1.11.6 (2023-10-06)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.43.0` to `1.44.0`.

## 1.11.5 (2023-09-07)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.42.0` to `1.43.0`.

## 1.11.4 (2023-08-04)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.41.0` to `1.42.0`.

## 1.11.3 (2023-07-06)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.40.0` to `1.41.0`.

## 1.11.2 (2023-06-02)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.39.0` to `1.40.0`.

## 1.11.1 (2023-05-04)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.38.0` to `1.39.0`.

## 1.11.0 (2023-04-07)

### Features Added

- Added `MANAGED_HSM` to `AzureEnvironment`.

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.37.0` to `1.38.0`.

## 1.10.2 (2023-03-02)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.36.0` to `1.37.0`.

## 1.10.1 (2023-02-01)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.35.0` to `1.36.0`.

## 1.10.0 (2023-01-05)

### Breaking Changes

- Deprecated `AzureEnvironment.AZURE_GERMANY`. Removed it from response of `AzureEnvironment.knownEnvironments`.

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.34.0` to `1.35.0`.

## 1.9.0 (2022-11-04)

### Other Changes

- Deprecated empty argument constructor in `ExpandableStringEnum` subtypes.

#### Dependency Updates

- Upgraded `azure-core` from `1.33.0` to `1.34.0`.

## 1.8.1 (2022-10-07)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.32.0` to `1.33.0`.

## 1.8.0 (2022-09-01)

### Features Added

- Added new Azure region `Region.QATAR_CENTRAL`.

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.31.0` to `1.32.0`.

## 1.7.1 (2022-08-05)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.30.0` to `1.31.0`.

## 1.7.0 (2022-06-30)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.29.1` to `1.30.0`.

## 1.6.2 (2022-06-03)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.29.0` to `1.29.1`.

## 1.6.1 (2022-06-03)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.28.0` to `1.29.0`.

## 1.6.0 (2022-05-06)

### Features Added

- Added new Azure region `Region.CHINA_NORTH3` and `Region.CHINA_EAST3` for Azure China.

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.27.0` to `1.28.0`.

## 1.5.4 (2022-04-01)

### Bugs Fixed

- Corrected the Portal URL in `AzureEnvironment`.

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.26.0` to `1.27.0`.

## 1.5.3 (2022-03-04)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.25.0` to `1.26.0`.

## 1.5.2 (2022-02-04)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.24.1` to `1.25.0`.

## 1.5.1 (2022-01-11)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.24.0` to `1.24.1`.

## 1.5.0 (2022-01-06)

### Features Added

- Supported new Azure region `Region.SWEDEN_CENTRAL`.

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.23.1` to `1.24.0`.

## 1.4.4 (2021-12-07)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.22.0` to `1.23.1`.

## 1.4.3 (2021-11-05)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.21.0` to `1.22.0`.

## 1.4.2 (2021-10-01)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.20.0` to `1.21.0`.

## 1.4.1 (2021-09-07)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.19.0` to `1.20.0`.

## 1.4.0 (2021-08-06)

### Features Added

- Added new Azure region `Region.US_WEST3`.

## 1.3.1 (2021-07-01)

### Dependency Updates

- Upgraded `azure-core` from `1.17.0` to `1.18.0`.

## 1.3.0 (2021-06-07)

### Features Added

- Added Support for Challenge Based Authentication in `ArmChallengeAuthenticationPolicy`.
  
### Fixed

- Fixed bug in `ManagementErrorDeserializer`. ([#21615](https://github.com/Azure/azure-sdk-for-java/issues/21615))

### Dependency Updates

- Upgraded `azure-core` from `1.16.0` to `1.17.0`.

## 1.2.2 (2021-05-07)

### Dependency Updates

- Upgraded `azure-core` from `1.15.0` to `1.16.0`.

## 1.2.1 (2021-04-02)

### Dependency Updates

- Upgraded `azure-core` from `1.14.0` to `1.15.0`.

## 1.2.0 (2021-03-08)

### New Features

- Added `SystemData`.

### Dependency Updates

- Upgraded `azure-core` from `1.13.0` to `1.14.0`.

## 1.1.1 (2021-02-05)

- Fixed long-running operation, PUT method, response 200 and Azure-AsyncOperation.

## 1.1.0 (2021-01-11)

### New Features

- Added `MICROSOFT_GRAPH` to `AzureEnvironment`.

### Bug Fixes

- Fixed long-running operation, PUT method, response 201 and Location, succeeded without poll.

## 1.0.0 (2020-09-24)

- Updated class method names.
- Fixed long-running operation, PUT method, response 201 and Azure-AsyncOperation, succeeded without poll.
- Added `Region` class.

## 1.0.0-beta.3 (2020-08-07)

- Added optional `Context` parameter to methods in `PollerFactory` class, which will be shared for all polling requests.
- Added `getResponseHeaders()` method to `PollResult.Error` class.
- Added `AzureProfile` class.
- Added `IdentifierProvider` and `DelayProvider` interfaces.
- Fixed polling status HTTP status code check to include `202`.

## 1.0.0-beta.2 (2020-07-09)

- Added additional `ManagementError` constructors.
- Added additional `PollingState` checks.
- Fixed polling status HTTP status code check to include `204`.

## 1.0.0-beta.1 (2020-06-17)
- `PollerFactory` for polling of long-running operation.
- `ManagementException` and `ManagementError` for exception and error handling.

## 1.0.0-preview.4 (2019-09-09)

## Version 1.0.0-preview.3 (2019-08-05)

## Version 1.0.0-preview.1 (2019-06-28)
- Initial release. This package contains Microsoft Azure SDK for Template.
