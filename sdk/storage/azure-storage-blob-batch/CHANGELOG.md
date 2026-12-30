# Release History

## 12.34.0-beta.2 (Unreleased)

### Features Added

### Breaking Changes

### Bugs Fixed
- Batch sub-requests whose request path or query contains whitespace or control characters, including carriage
  return or line feed, are now rejected with an `IllegalArgumentException` when the operation is added to the batch
  and again when the batch is submitted.

### Other Changes

## 12.34.0-beta.1 (2026-11-05)

### Features Added
- Added support for service version 2027-03-07.

### Other Changes

#### Dependency Updates

- Upgraded `azure-storage-blob` from `12.37.2` to version `12.38.0-beta.1`.

## 12.33.3 (2026-12-11)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.61.0` to version `1.62.0`.
- Upgraded `azure-core-http-netty` from `1.17.0` to version `1.18.0`.
- Upgraded `azure-storage-blob` from `12.37.2` to version `12.37.3`.

## 12.33.2 (2026-11-03)

### Other Changes

#### Dependency Updates

- Upgraded `azure-storage-blob` from `12.37.1` to version `12.37.2`.

## 12.33.1 (2026-11-02)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.60.0` to version `1.61.0`.
- Upgraded `azure-storage-blob` from `12.36.0` to version `12.37.1`.
- Upgraded `azure-core-http-netty` from `1.16.8` to version `1.17.0`.

## 12.32.1 (2026-11-02)

### Other Changes

#### Dependency Updates
- Upgraded `azure-storage-blob` from `12.36.0` to version `12.36.1`.

## 12.32.0 (2026-10-07)

### Features Added
- Added support for service version 2026-10-06.

### Bugs Fixed
- Fixed a header-injection issue where carriage-return (`\r`) or line-feed (`\n`) characters in a batch operation's
  inner request header names or values (for example, a tag condition supplied via
  `BlobRequestConditions.setTagsConditions`) were serialized into the multipart batch body without validation. Such
  characters are now rejected with an `IllegalArgumentException` before serialization.

### Other Changes

#### Dependency Updates
- Upgraded `azure-core-http-netty` from `1.16.6` to version `1.16.8`.
- Upgraded `azure-core` from `1.59.0` to version `1.60.0`.
- Upgraded `azure-storage-blob` from `12.35.1` to version `12.36.0`.

## 12.31.3 (2026-10-06)

### Other Changes

#### Dependency Updates
- Upgraded `azure-storage-blob` from `12.35.1` to version `12.35.2`.
- Upgraded `azure-core-http-netty` from `1.16.6` to version `1.16.8`.
- Upgraded `azure-core` from `1.59.0` to version `1.60.0`.

## 12.31.2 (2026-09-15)

### Bugs Fixed
- Fixed a header-injection issue where carriage-return (`\r`) or line-feed (`\n`) characters in a batch operation's
  inner request header names or values (for example, a tag condition supplied via
  `BlobRequestConditions.setTagsConditions`) were serialized into the multipart batch body without validation. Such
  characters are now rejected with an `IllegalArgumentException` before serialization.

## 12.31.1 (2026-08-18)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core-http-netty` from `1.16.5` to version `1.16.6`.
- Upgraded `azure-core` from `1.58.1` to version `1.59.0`.
- Upgraded `azure-storage-blob` from `12.35.0` to version `12.35.1`.

## 12.32.0-beta.1 (2026-07-28)

### Features Added
- Added support for service version 2026-10-06.

## 12.31.0 (2026-06-11)

### Features Added
- Added support for service version 2026-06-06.

### Other Changes

#### Dependency Updates
- Upgraded `azure-storage-blob` from `12.34.0` to version `12.35.0`.
- Upgraded `azure-core` from `1.58.0` to version `1.58.1`.
- Upgraded `azure-core-http-netty` from `1.16.4` to version `1.16.5`.

## 12.30.0 (2026-05-14)

### Features Added
- Added support for service version 2026-04-06.

### Other Changes

#### Dependency Updates
- Upgraded `azure-storage-blob` from `12.33.4` to version `12.34.0`.

## 12.29.4 (2026-05-05)

### Other Changes

#### Dependency Updates
- Upgraded `azure-storage-blob` from `12.33.3` to version `12.33.4`.
- Upgraded `azure-core-http-netty` from `1.16.3` to version `1.16.4`.
- Upgraded `azure-core` from `1.57.1` to version `1.58.0`.

## 12.29.3 (2026-03-30)

### Other Changes

#### Dependency Updates

- Upgraded `azure-storage-blob` from `12.33.2` to version `12.33.3`.


## 12.31.0-beta.1 (2026-03-25)

### Features Added
- Added support for service version 2026-06-06.

## 12.29.2 (2026-03-02)

### Other Changes

#### Dependency Updates

- Upgraded `azure-storage-blob` from `12.33.1` to version `12.33.2`.

## 12.30.0-beta.1 (2026-02-19)

### Features Added
- Added support for service version 2026-04-06.

## 12.29.1 (2026-01-29)

### Other Changes

#### Dependency Updates

- Upgraded `azure-storage-blob` from `12.33.0` to version `12.33.1`.
- Upgraded `azure-core-http-netty` from `1.16.2` to version `1.16.3`.
- Upgraded `azure-core` from `1.57.0` to version `1.57.1`.

## 12.29.0 (2026-01-15)

### Features Added
- Added support for service version 2026-02-06.

### Bugs Fixed
- Fixed an issue where `BlobBatchSetBlobAccessTierOptions` would not properly handle blob names with special characters.

### Other Changes
- Added support for container names with special characters when using OneLake.

#### Dependency Updates
- Upgraded `azure-storage-blob` from `12.32.0` to version `12.33.0`.
- Upgraded `azure-storage-common` from `12.31.0` to version `12.32.0`.

## 12.29.0-beta.1 (2025-12-03)

### Features Added
- Added support for service version 2026-02-06.

### Bugs Fixed
- Fixed an issue where `BlobBatchSetBlobAccessTierOptions` would not properly handle blob names with special characters.

### Other Changes
- Added support for container names with special characters when using OneLake.

## 12.28.0 (2025-10-21)

### Features Added
- Added more useful error message when the SDK encounters an x-ms-version mismatch issue.
- Added support for service version 2025-11-05.

### Other Changes

#### Dependency Updates
- Upgraded `azure-storage-blob` from `12.31.0` to version `12.32.0`.
- Upgraded `azure-core` from `1.55.5` to version `1.57.0`.
- Upgraded `azure-core-http-netty` from `1.15.13` to version `1.16.2`.

## 12.27.3 (2025-09-25)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core-http-netty` from `1.16.0` to version `1.16.1`.
- Upgraded `azure-core` from `1.56.0` to version `1.56.1`.
- Upgraded `azure-storage-blob` from `12.31.2` to version `12.31.3`.

## 12.27.2 (2025-08-21)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.55.5` to version `1.56.0`.
- Upgraded `azure-core-http-netty` from `1.15.13` to version `1.16.0`.
- Upgraded `azure-storage-blob` from `12.31.1` to version `12.31.2`.

## 12.27.1 (2025-07-29)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.55.3` to version `1.55.5`.
- Upgraded `azure-storage-blob` from `12.31.0` to version `12.32.0-beta.2`.
- Upgraded `azure-core-http-netty` from `1.15.11` to version `1.15.13`.

## 12.27.0 (2025-07-16)

### Features Added
- Added support for service version 2025-07-05.

### Other Changes

#### Dependency Updates
- Upgraded `azure-storage-blob` from `12.30.0` to version `12.31.0`.
- Upgraded `azure-core` from `1.55.2` to version `1.55.3`.
- Upgraded `azure-core-http-netty` from `1.15.10` to version `1.15.11`.

## 12.28.0-beta.1 (2025-07-09)

### Features Added
- Added more useful error message when the SDK encounters an x-ms-version mismatch issue.
- Added support for service version 2025-11-05.

## 12.26.1 (2025-06-19)

### Other Changes

#### Dependency Updates

- Upgraded `azure-storage-blob` from `12.30.0` to version `12.30.1`.
- Upgraded `azure-core-http-netty` from `1.15.11` to version `1.15.12`.
- Upgraded `azure-core` from `1.55.3` to version `1.55.4`.

## 12.27.0-beta.1 (2025-05-06)

### Features Added
- Added support for service version 2025-07-05.

## 12.26.0 (2025-03-11)

### Features Added
- Added support for service version 2025-05-05.

### Other Changes

#### Dependency Updates
- Upgraded `azure-storage-blob` from `12.29.1` to version `12.30.0`.

## 12.25.1 (2025-03-03)

### Other Changes

#### Dependency Updates
- Upgraded `azure-xml` from `1.1.0` to version `1.2.0`.
- Upgraded `azure-storage-blob` from `12.29.0` to version `12.29.1`.
- Upgraded `azure-core` from `1.54.0` to version `1.55.2`.
- Upgraded `azure-core-http-netty` from `1.15.6` to version `1.15.10`.

## 12.26.0-beta.1 (2025-02-11)

### Features Added
- Added support for service version 2025-05-05.

## 12.25.0 (2024-11-13)

### Features Added
- Added support for service version 2025-01-05.

### Other Changes

#### Dependency Updates
- Upgraded `azure-core` from `1.52.0` to version `1.54.0`.
- Upgraded `azure-core-http-netty` from `1.15.4` to version `1.15.6`.
- Upgraded `azure-storage-blob` from `12.28.0` to version `12.29.0`.

## 12.25.0-beta.1 (2024-10-17)

### Features Added
- Added support for service version 2025-01-05.

## 12.24.0 (2024-09-17)

### Features Added
- Added support for service version 2024-11-04.

### Other Changes

#### Dependency Updates
- Upgraded `azure-core` from `1.50.0` to version `1.52.0`.
- Upgraded `azure-core-http-netty` from `1.15.2` to version `1.15.4`.
- Upgraded `azure-storage-blob` from `12.27.0` to version `12.28.0`.

## 12.24.0-beta.1 (2024-08-06)

### Features Added
- Added support for service version 2024-11-04.

## 12.23.0 (2024-07-18)

### Features Added
- Added support for service version 2024-08-04.

### Other Changes

#### Dependency Updates
- Upgraded `azure-core` from `1.49.1` to version `1.50.0`.
- Upgraded `azure-core-http-netty` from `1.15.1` to version `1.15.2`.
- Upgraded `azure-storage-blob` from `12.26.1` to version `12.27.0`.

## 12.23.0-beta.1 (2024-06-11)

### Features Added
- Added support for service version 2024-08-04.

## 12.22.1 (2024-06-06)

### Other Changes

#### Dependency Updates
- Upgraded `azure-core` from `1.49.0` to version `1.49.1`.
- Upgraded `azure-core-http-netty` from `1.15.0` to version `1.15.1`.
- Upgraded `azure-storage-blob` from `12.26.0` to version `12.26.1`.

## 12.22.0 (2024-05-15)

### Features Added
- Added support for service versions 2024-02-04 and 2024-05-04.

### Other Changes

#### Dependency Updates

- Upgraded `azure-storage-blob` from `12.25.4` to version `12.26.0`.
- Upgraded `azure-core` from `1.48.0` to version `1.49.0`.
- Upgraded `azure-core-http-netty` from `1.14.2` to version `1.15.0`.

## 12.21.4 (2024-04-23)

### Other Changes

#### Dependency Updates

- Upgraded `azure-storage-blob` from `12.25.3` to version `12.25.4`.
- Upgraded `azure-core` from `1.47.0` to version `1.48.0`.
- Upgraded `azure-core-http-netty` from `1.14.1` to version `1.14.2`.

## 12.22.0-beta.1 (2024-04-15)

### Features Added
- Added support for service versions 2024-02-04 and 2024-05-04.

## 12.21.3 (2024-03-20)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.46.0` to version `1.47.0`.
- Upgraded `azure-core-http-netty` from `1.14.0` to version `1.14.1`.
- Upgraded `azure-storage-blob` from `12.25.2` to version `12.25.3`.

## 12.21.2 (2024-02-22)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.45.1` to version `1.46.0`.
- Upgraded `azure-storage-blob` from `12.25.1` to version `12.25.2`.
- Upgraded `azure-core-http-netty` from `1.13.11` to version `1.14.0`.

## 12.21.1 (2023-12-04)

### Other Changes

#### Dependency Updates

- Upgraded `azure-storage-blob` from `12.25.0` to version `12.25.1`.
- Upgraded `azure-core-http-netty` from `1.13.10` to version `1.13.11`.
- Upgraded `azure-core` from `1.45.0` to version `1.45.1`.

## 12.21.0 (2023-11-08)

### Features Added
- Added support for service versions 2023-11-03.

## 12.20.1 (2023-10-24)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core-http-netty` from `1.13.7` to version `1.13.9`.
- Upgraded `azure-storage-blob` from `12.24.0` to version `12.24.1`.
- Upgraded `azure-core` from `1.43.0` to version `1.44.1`.

## 12.21.0-beta.1 (2023-10-19)

### Features Added
- Added support for service versions 2023-11-03.

## 12.20.0 (2023-09-12)

### Features Added
- Added support for service versions 2023-05-03 and 2023-08-03.

## 12.19.1 (2023-08-18)

### Other Changes

#### Dependency Updates

- Upgraded `azure-storage-blob` from `12.23.0` to version `12.23.1`.
- Upgraded `azure-core-http-netty` from `1.13.5` to version `1.13.6`.
- Upgraded `azure-core` from `1.41.0` to version `1.42.0`.

## 12.20.0-beta.1 (2023-08-08)

### Features Added
- Added support for service versions 2023-05-03 and 2023-08-03.

## 12.19.0 (2023-07-11)

### Features Added
- Added support for the `2023-01-03` service version.

### Other Changes
- Migrate test recordings to assets repo.

## 12.18.3 (2023-06-14)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.39.0` to version `1.40.0`.
- Upgraded `azure-core-http-netty` from `1.13.3` to version `1.13.4`.
- Upgraded `azure-storage-blob` from `12.22.1` to version `12.22.2`.

## 12.19.0-beta.1 (2023-05-30)

### Features Added
- Added support for 2023-01-03 service version.

## 12.18.2 (2023-05-23)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core-http-netty` from `1.13.2` to version `1.13.3`.
- Upgraded `azure-core` from `1.38.0` to version `1.39.0`.

## 12.18.1 (2023-05-16)

### Other Changes

#### Dependency Updates

- Upgraded `azure-storage-blob` from `12.22.0` to version `12.22.1`.

## 12.18.0 (2023-04-13)

### Features Added
- Added support for 2022-11-02 service version.

## 12.18.0-beta.1 (2023-03-28)

### Features Added
- Added support for 2022-11-02 service version.

## 12.17.1 (2023-03-16)

### Other Changes

#### Dependency Updates

- Upgraded `azure-storage-blob` from `12.21.0` to version `12.21.1`.
- Upgraded `azure-core-http-netty` from `1.13.0` to version `1.13.1`.
- Upgraded `azure-core` from `1.36.0` to version `1.37.0`.

## 12.17.0 (2023-02-21)

### Features Added
- Added support for 2021-12-02 service version.

## 12.17.0-beta.1 (2023-02-07)

### Features Added
- Added support for 2021-12-02 service version.

## 12.16.2 (2023-01-10)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.34.0` to version `1.35.0`.
- Upgraded `azure-core-http-netty` from `1.12.7` to version `1.12.8`.
- Upgraded `azure-storage-blob` from `12.20.1` to version `12.20.2`.

## 12.16.1 (2022-11-15)

### Other Changes

#### Dependency Updates
- Upgraded `azure-core` from `1.33.0` to version `1.34.0`.
- Upgraded `azure-core-http-netty` from `1.12.6` to version `1.12.7`.
- Upgraded `azure-storage-blob` from `12.20.0` to version `12.20.1`.

## 12.16.0 (2022-10-11)

### Features Added
- Added support for 2021-10-04 service version.

#### Dependency Updates
- Upgraded `azure-core` from `1.32.0` to version `1.33.0`.
- Upgraded `azure-core-http-netty` from `1.12.5` to version `1.12.6`.
- Upgraded `azure-storage-blob` from `12.19.1` to version `12.20.0`.

## 12.15.1 (2022-09-12)

### Other Changes

#### Dependency Updates
- Upgraded `azure-core` from `1.31.0` to version `1.32.0`.
- Upgraded `azure-core-http-netty` from `1.12.4` to version `1.12.5`.
- Upgraded `azure-storage-blob` from `12.19.0` to version `12.19.1`.

## 12.16.0-beta.1 (2022-09-06)

### Features Added
- Added support for 2021-10-04 service version.

## 12.15.0 (2022-08-12)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.30.0` to version `1.31.0`.
- Upgraded `azure-core-http-netty` from `1.12.3` to version `1.12.4`.
- Upgraded `azure-storage-blob` from `12.18.0` to version `12.19.0`.

## 12.14.0 (2022-07-07)

### Features Added
- 2021-08-06 service version.

## 12.14.0-beta.1 (2022-06-15)

### Features Added
- Added support for 2021-08-06 service version.

## 12.13.1 (2022-06-08)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.28.0` to version `1.29.1`.
- Upgraded `azure-core-http-netty` from `1.12.0` to version `1.12.2`.
- Upgraded `azure-storage-blob` from `12.17.0` to version `12.17.1`.

## 12.13.0 (2022-05-25)

### Other Changes
- GA release for STG 82

## 12.12.2 (2022-05-12)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.27.0` to version `1.28.0`.
- Upgraded `azure-core-http-netty` from `1.11.9` to version `1.12.0`.
- Upgraded `azure-storage-blob` from `12.16.0` to version `12.16.1`.

## 12.13.0-beta.1 (2022-05-06)

### Features Added
- Added support for 2021-06-08 service version.

## 12.12.1 (2022-04-07)

### Other Changes
#### Dependency Updates
- Upgraded `azure-core` from `1.26.0` to version `1.27.0`.
- Upgraded `azure-core-http-netty` from `1.11.8` to version `1.11.9`.
- Upgraded `azure-storage-blob` from `12.15.0` to version `12.16.0`.

## 12.12.0 (2022-03-09)

### Other Changes
- GA release for STG 79, 80, 81

## 12.11.4 (2022-02-11)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.24.1` to version `1.25.0`.
- Upgraded `azure-core-http-netty` from `1.11.6` to version `1.11.7`.
- Upgraded `azure-storage-blob` from `12.14.3` to version `12.14.4`.

## 12.12.0-beta.3 (2022-02-09)

### Features Added
- Added support for 2021-04-10 service version.

## 12.11.3 (2022-01-14)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.22.0` to version `1.24.1`.
- Upgraded `azure-core-http-netty` from `1.11.2` to version `1.11.6`.
- Upgraded `azure-storage-blob` from `12.14.2` to version `12.14.3`.

## 12.12.0-beta.2 (2021-12-07)

### Features Added
- Added support for 2021-02-12 service version.

## 12.11.2 (2021-11-10)

### Other Changes
#### Dependency Updates
- Updated to version `12.14.1` of `azure-storage-blob`
- Updated to version 1.22.0 of `azure-core`

## 12.12.0-beta.1 (2021-11-05)

### Features Added
- Added support for the 2020-12-06 service version.

## 12.11.1 (2021-10-12)

### Other Changes
#### Dependency Updates
- Updated to version `12.14.1` of `azure-storage-blob`
- Updated to version 1.21.0 of `azure-core`

## 12.11.0 (2021-09-15)
- GA release

## 12.11.0-beta.1 (2021-07-28)
- Added support for the 2020-10-02 service version.

## 12.10.0 (2021-06-09)
- GA release

## 12.10.0-beta.1 (2021-05-13)
- Added support for the 2020-08-04 service version.

## 12.9.1 (2021-05-13)
### Dependency Updates
- Updated `azure-storage-blob` to version `12.11.1`
- Updated `azure-core` to version `1.16.0`

## 12.9.0 (2021-04-29)
- GA release

## 12.9.0-beta.3 (2021-04-16)
- Update `azure-storage-blob` to version `12.11.0-beta.3`

## 12.9.0-beta.2 (2021-03-29)
- Update `azure-storage-blob` to version `12.11.0-beta.2`

## 12.9.0-beta.1 (2021-02-10)
- Added support for the 2020-06-12 service version. 
- Added support to create a BlobBatchClient from a BlobContainerClient to perform container level operations.

## 12.8.0 (2021-01-14)
- GA release

## 12.8.0-beta.1 (2020-12-07)
- Reuse the Http client configured in the provided HttpPipeline during BlobBatch construction.

## 12.7.0 (2020-11-11)
- GA release

## 12.7.0-beta.1 (2020-10-01)
- Added logging of batch operation exceptions when they are added into the aggregate batch response.
- Removed logging of batch operation exceptions when access operation that has failed.

## 12.6.0 (2020-08-13)
- Added support to set tier on a snapshot or version.
- Added support to specify tags conditions and rehydrate priority on batch set tier. 

## 12.6.0-beta.1 (2020-07-07)
- Updated azure-storage-common and azure-storage-blob dependencies to add support for the 2019-12-12 service version. 

## 12.5.2 (2020-06-12)
- Updated azure-storage-common and azure-core dependencies.

## 12.5.1 (2020-05-06)
- Updated `azure-core` version to `1.5.0` to pickup fixes for percent encoding `UTF-8` and invalid leading bytes in a body string.

## 12.5.0 (2020-04-06)
- Fixed a bug where the Date header wouldn't be updated with a new value on request retry.

## 12.4.0 (2020-03-11)
- Fixed bug where Blob Batch would fail when using AAD authorization.
- Updated `azure-storage-blob` to version 12.5.0

## 12.4.0-beta.1 (2020-02-12)
- Updated `azure-storage-blob` to version 12.4.0

## 12.3.1 (2020-02-10)
- Updated `azure-core-http-netty` to version 1.3.0
- Update `azure-storage-blob` to version 12.3.1

## 12.3.0 (2020-01-16)
This package's
[documentation](https://github.com/Azure/azure-sdk-for-java/blob/azure-storage-blob-batch_12.3.0/sdk/storage/azure-storage-blob-batch/README.md)
and
[samples](https://github.com/Azure/azure-sdk-for-java/blob/azure-storage-blob-batch_12.3.0/sdk/storage/azure-storage-blob-batch/src/samples/java/com/azure/storage/blob/batch)

- Upgraded to version 12.3.0 of Azure Storage Blob.

## 12.2.0 (2020-01-08)
This package's
[documentation](https://github.com/Azure/azure-sdk-for-java/blob/azure-storage-blob-batch_12.2.0/sdk/storage/azure-storage-blob-batch/README.md)
and
[samples](https://github.com/Azure/azure-sdk-for-java/blob/azure-storage-blob-batch_12.2.0/sdk/storage/azure-storage-blob-batch/src/samples/java/com/azure/storage/blob/batch)

- Upgraded to version 12.2.0 of Azure Storage Blob.
- Updated batch request creation to prevent race condition which could result in a dropped operation.

## 12.1.0 (2019-12-04)
This package's
[documentation](https://github.com/Azure/azure-sdk-for-java/blob/azure-storage-blob-batch_12.1.0/sdk/storage/azure-storage-blob-batch/README.md)
and
[samples](https://github.com/Azure/azure-sdk-for-java/blob/azure-storage-blob-batch_12.1.0/sdk/storage/azure-storage-blob-batch/src/samples/java/com/azure/storage/blob/batch)

- Upgraded to version 1.1.0 of Azure Core.
- Upgraded to version 12.1.0 of Azure Storage Blob.

## 12.0.0 (2019-10-31)

- Added BlobBatchStorageException
- Changed exception throwing to throw StorageBlobException on invalid request and BlobBatchStorageException when batch operations fail

## 12.0.0-preview.4 (2019-10-08)
For details on the Azure SDK for Java (October 2019 Preview) release, you can refer to the [release announcement](https://aka.ms/azure-sdk-preview4-java).

This package's
[documentation](https://github.com/Azure/azure-sdk-for-java/blob/azure-storage-blob_12.0.0-preview.4/sdk/storage/azure-storage-blob-batch/README.md)
and
[samples](https://github.com/Azure/azure-sdk-for-java/blob/azure-storage-blob_12.0.0-preview.4/sdk/storage/azure-storage-blob-batch/src/samples/java/com/azure/storage/blob/batch)

- Initial release of this module.
- Support for Azure Storage Blob batching operations (delete and set tier).
