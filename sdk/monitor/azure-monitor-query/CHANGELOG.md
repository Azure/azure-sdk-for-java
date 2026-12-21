# Release History

## 1.6.0-beta.1 (Unreleased)

### Features Added

### Breaking Changes

### Bugs Fixed

- Fixed `MetricsClient` and `MetricsAsyncClient` batch queries failing for subscription-level resource IDs.
- Fixed logs query result conversion taking quadratic time in the number of rows, which made queries returning
  large result sets take minutes to complete.

### Other Changes

## 1.5.9 (2025-08-11)

### Other Changes

- This package is deprecated in favor of the new libraries [azure-monitor-query-metrics](https://central.sonatype.com/artifact/com.azure/azure-monitor-query-metrics)
  and [azure-monitor-query-logs](https://central.sonatype.com/artifact/com.azure/azure-monitor-query-logs), available as of August 2025. The metrics query operations of MetricsQueryClient and MetricsQueryAsyncClient are retained within the management library [azure-resourcemanager-monitor](https://central.sonatype.com/artifact/com.azure.resourcemanager/azure-resourcemanager-monitor).
  While this package will continue to receive critical bug fixes, we strongly encourage you to upgrade. For transition support, read the migration
  guides for [migrating to azure-monitor-query-logs](https://github.com/Azure/azure-sdk-for-java/blob/main/sdk/monitor/azure-monitor-query-logs/migration-guide.md)
  and [migrating to azure-monitor-query-metrics](https://github.com/Azure/azure-sdk-for-java/blob/main/sdk/monitor/azure-monitor-query-metrics/migration-guide.md).

## 1.5.8 (2025-07-29)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core-http-netty` from `1.15.11` to version `1.15.13`.
- Upgraded `azure-core` from `1.55.3` to version `1.55.5`.


## 1.5.7 (2025-03-24)

### Other Changes

#### Dependency Updates

- Upgraded `azure-json` from `1.4.0` to version `1.5.0`.
- Upgraded `azure-core` from `1.55.2` to version `1.55.3`.
- Upgraded `azure-core-http-netty` from `1.15.10` to version `1.15.11`.


## 1.5.6 (2025-02-25)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core-http-netty` from `1.15.9` to version `1.15.10`.
- Upgraded `azure-core` from `1.55.1` to version `1.55.2`.


## 1.5.5 (2025-02-18)

### Bugs Fixed

- [Fixed an issue](https://github.com/Azure/azure-sdk-for-java/issues/43841) where `MetricsClient` and `MetricsAsyncClient` would return a null `resourceId` when querying resources.

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.54.1` to version `1.55.1`.
- Upgraded `azure-core-http-netty` from `1.15.7` to version `1.15.9`.


## 1.5.4 (2024-12-04)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.53.0` to version `1.54.1`.
- Upgraded `azure-core-http-netty` from `1.15.5` to version `1.15.7`.

## 1.5.3 (2024-10-25)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.52.0` to version `1.53.0`.
- Upgraded `azure-core-http-netty` from `1.15.4` to version `1.15.5`.


## 1.5.2 (2024-09-27)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core-http-netty` from `1.15.3` to version `1.15.4`.
- Upgraded `azure-core` from `1.51.0` to version `1.52.0`.
- Upgraded `azure-json` from `1.2.0` to version `1.3.0`.


## 1.5.1 (2024-08-24)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.50.0` to version `1.51.0`.
- Upgraded `azure-core-http-netty` from `1.15.2` to version `1.15.3`.
- Upgraded `azure-json` from `1.1.0` to version `1.2.0`.


## 1.5.0 (2024-07-22)

### Features Added

- Added sovereign cloud support for `MetricsClient` and `MetricsAsyncClient`.

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.49.1` to version `1.50.0`.
- Upgraded `azure-core-http-netty` from `1.15.1` to version `1.15.2`.

## 1.4.0 (2024-06-10)

### Other Changes

- Migrating `azure-monitor-query` to stream-style serialization.

#### Dependency Updates

- Added `azure-json` dependency to support JSON serialization and deserialization.
- Upgraded `azure-core` from `1.49.0` to version `1.49.1`.
- Upgraded `azure-core-http-netty` from `1.15.0` to version `1.15.1`.

## 1.3.2 (2024-05-29)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.48.0` to version `1.49.0`.
- Upgraded `azure-core-http-netty` from `1.14.2` to version `1.15.0`.

## 1.3.1 (2024-04-23)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.47.0` to version `1.48.0`.
- Upgraded `azure-core-http-netty` from `1.14.1` to version `1.14.2`.


## 1.3.0 (2024-03-26)

### Features Added

- Added `MetricsClient` and `MetricsAsyncClient` to support querying metrics for multiple resources in a single request.

### Bugs Fixed

- Fixed the issue with `MetricsQueryClient` and `MetricsQueryAsyncClient` where the `listMetricDefinitions` method was returning 
`MetricsDefinition` objects with null values for `supportedAggregationTypes`.[(#36698)](https://github.com/Azure/azure-sdk-for-java/issues/36698)

## 1.2.10 (2024-03-20)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.46.0` to version `1.47.0`.
- Upgraded `azure-core-http-netty` from `1.14.0` to version `1.14.1`.

## 1.2.9 (2024-02-20)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core-http-netty` from `1.13.11` to version `1.14.0`.
- Upgraded `azure-core` from `1.45.1` to version `1.46.0`.


## 1.2.8 (2023-12-04)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core-http-netty` from `1.13.10` to version `1.13.11`.
- Upgraded `azure-core` from `1.45.0` to version `1.45.1`.

## 1.2.7 (2023-11-20)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.44.1` to version `1.45.0`.
- Upgraded `azure-core-http-netty` from `1.13.9` to version `1.13.10`.

## 1.2.6 (2023-10-20)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.43.0` to version `1.44.1`.
- Upgraded `azure-core-http-netty` from `1.13.7` to version `1.13.9`.

## 1.2.5 (2023-09-22)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.42.0` to version `1.43.0`.
- Upgraded `azure-core-http-netty` from `1.13.6` to version `1.13.7`.

## 1.3.0-beta.2 (2023-09-13)

### Features Added

- Added `MetricsQueryOptions` to `MetricsBatchQueryClient` and `MetricsBatchQueryAsyncClient` to support batch querying metrics with 
additional options.

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.42.0` to version `1.43.0`.
- Upgraded `azure-core-http-netty` from `1.13.6` to version `1.13.7`.

## 1.2.4 (2023-08-18)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.41.0` to version `1.42.0`.
- Upgraded `azure-core-http-netty` from `1.13.5` to version `1.13.6`.

## 1.3.0-beta.1 (2023-08-10)

### Features Added
- Added `MetricsBatchQueryClient` and `MetricsBatchQueryAsyncClient` to support batch querying metrics.

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.41.0` to version `1.42.0`.
- Upgraded `azure-core-http-netty` from `1.13.5` to version `1.13.6`.

## 1.2.3 (2023-07-28)

### Bugs Fixed

- Fixed bug that disabled sovereign cloud support.

## 1.2.2 (2023-07-25)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.40.0` to version `1.41.0`.
- Upgraded `azure-core-http-netty` from `1.13.4` to version `1.13.5`.

## 1.2.1 (2023-06-20)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.39.0` to version `1.40.0`.
- Upgraded `azure-core-http-netty` from `1.13.3` to version `1.13.4`.

## 1.2.0 (2023-05-09)

### Features Added

- Added `queryResource` methods to `LogsQueryClient` and `LogsQueryAsyncClient` to support querying logs using Azure resource ID.

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.38.0` to version `1.39.0`.
- Upgraded `azure-core-http-netty` from `1.13.2` to version `1.13.3`.

## 1.1.3 (2023-04-21)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core-http-netty` from `1.13.1` to version `1.13.2`.
- Upgraded `azure-core` from `1.37.0` to version `1.38.0`.

## 1.2.0-beta.1 (2023-04-12)

### Features Added

- Added `queryResource` methods to `LogsQueryClient` to support querying logs using Azure resource ID.

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.37.0` to version `1.38.0`.
- Upgraded `azure-core-http-netty` from `1.13.1` to version `1.13.2`.

## 1.1.2 (2023-03-16)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core-http-netty` from `1.13.0` to version `1.13.1`.
- Upgraded `azure-core` from `1.36.0` to version `1.37.0`.

## 1.1.1 (2023-02-13)

### Bugs Fixed
- Fixed the default scope in BearerAuthenticationPolicy (https://github.com/Azure/azure-sdk-for-java/issues/33062)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.35.0` to version `1.36.0`.
- Upgraded `azure-core-http-netty` from `1.12.8` to version `1.13.0`.

## 1.1.0 (2023-01-11)

### Features Added

- Implemented builder traits in `LogsQueryClientBuilder` and `MetricsQueryClientBuilder`

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.34.0` to version `1.35.0`.
- Upgraded `azure-core-http-netty` from `1.12.7` to version `1.12.8`.

## 1.0.12 (2022-11-14)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.33.0` to version `1.34.0`.
- Upgraded `azure-core-http-netty` from `1.12.6` to version `1.12.7`.

## 1.0.11 (2022-10-17)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.32.0` to version `1.33.0`.
- Upgraded `azure-core-http-netty` from `1.12.5` to version `1.12.6`.

## 1.0.10 (2022-09-20)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.31.0` to version `1.32.0`.
- Upgraded `azure-core-http-netty` from `1.12.4` to version `1.12.5`.

## 1.0.9 (2022-08-11)

### Other Changes

#### Dependency updates
- Upgraded `azure-core` to version `1.31.0`.
- Upgraded `azure-core-http-netty` to version `1.12.4`.

## 1.0.8 (2022-07-07)

### Other Changes

#### Dependency updates
- Upgraded `azure-core` to version `1.30.0`.
- Upgraded `azure-core-http-netty` to version `1.12.3`.

## 1.0.7 (2022-06-09)

### Bugs Fixed

- Fixed bug where partial queries fail when `LogsQueryOptions.setAllowPartialErrors(true)`.
- [Fixed bug that causes `NullPointerException` when batch queries have server timeout configured.](https://github.com/Azure/azure-sdk-for-java/issues/29339) 

### Other Changes

#### Dependency updates
- Upgraded `azure-core` to version `1.29.1`.
- Upgraded `azure-core-http-netty` to version `1.12.2`.

## 1.0.6 (2022-05-12)

### Other Changes

#### Dependency updates
- Upgraded `azure-core` to version `1.28.0`.
- Upgraded `azure-core-http-netty` to version `1.12.0`.

## 1.0.5 (2022-04-08)

### Other Changes

#### Dependency updates
- Upgraded `azure-core` to version `1.27.0`.
- Upgraded `azure-core-http-netty` to version `1.11.9`.

## 1.0.4 (2022-03-11)

### Bugs Fixed
- [Fixed metrics aggregation enum value](https://github.com/Azure/azure-sdk-for-java/issues/27454)

### Other Changes

#### Dependency updates 
- Upgraded `azure-core` to version `1.26.0`.
- Upgraded `azure-core-http-netty` to version `1.11.8`.

## 1.0.3 (2022-02-08)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.24.1` to version `1.25.0`.
- Upgraded `azure-core-http-netty` from `1.11.6` to version `1.11.7`.

## 1.0.2 (2022-01-14)

### Other Changes

#### Dependency Updates
- Upgraded `azure-core` to `1.24.1`
- Upgraded `azure-core-http-netty` to `1.11.6`

## 1.0.1 (2021-11-10)

### Other Changes

#### Dependency Updates
- Upgraded `azure-core` to `1.22.0`
- Upgraded `azure-core-http-netty` to `1.11.2`

## 1.0.0 (2021-10-07)

### Features Added
- Added `getMetricByName` API on `MetricsQueryResult` to get the metric result for a specific metric name.
- Added `LogsQueryStatus` enum to specify if the query was successful, partially successful or failed.

### Breaking Changes
- Changed `query` API name in `LogsQuery*Client` to `queryWorkspace`
- Changed `query` API name in `MetricsQuery*Client` to `queryResource`
- Changed `addQuery` API name in `LogsQueryBatch` to `addWorkspaceQuery`
- Removed `status` from `LogsBatchQueryResult`
- Throws exception if a logs query is partially successful with an option in `LogsQueryOptions` to disable this 
  behavior.

### Other Changes

#### Dependency Updates
- Upgraded `azure-core` to `1.21.0`.
- Upgraded `azure-core-http-netty` to `1.11.1`.

## 1.0.0-beta.4 (2021-09-10)

### Features Added
- Added an API in `MetricsQueryResult` to get metric result of a specific metric name when there are multiple metric 
  results in the response.

### Breaking changes
- `LogsBatchQueryResults` renamed to `LogsBatchQueryResultCollection`.
- Removed `LocalizableString` and flatten `getName().getValue()` call to `getName()`.

### Other Changes 

#### Dependency Updates
- Upgraded `azure-core` from `1.19.0` to `1.20.0`.
- Upgraded `azure-core-http-netty` from `1.10.2` to `1.11.0`.


## 1.0.0-beta.3 (2021-08-11)

### Breaking changes
- `queryLogs` APIs on `LogsQueryClient` and `LogsQueryAsyncClient` renamed to `query`.
- `queryLogsBatch` APIs on `LogsQueryClient` and `LogsQueryAsyncClient` renamed to `queryBatch`.
- `queryMetrics` APIs on `MetricQueryClient` and `MetricsQueryAsyncClient` renamed to `query`.
- `listMetricsNamespace` APIs on `MetricQueryClient` and `MetricsQueryAsyncClient` renamed to `listMetricNamespaces`.
- `listMetricsDefinition` APIs on `MetricQueryClient` and `MetricsQueryAsyncClient` renamed to `listMetricDefinitions`.

### Dependency Updates
- Upgraded `azure-core` from `1.18.0` to `1.19.0`.
- Upgraded `azure-core-http-netty` from `1.10.1` to `1.10.2`.

## 1.0.0-beta.2 (2021-07-08)

### Dependency Updates
- Upgraded `azure-core` from `1.17.0` to `1.18.0`.
- Upgraded `azure-core-http-netty` from `1.10.0` to `1.10.1`.

## 1.0.0-beta.1 (2021-06-09)
Version 1.0.0-beta.1 is a preview of our efforts in creating a client library for querying Azure Monitor logs and 
metrics that is developer-friendly, idiomatic to the Java ecosystem, and as consistent across different languages 
and platforms as possible. The principles that guide our efforts can be found in the
[Azure SDK Design Guidelines for Java](https://azure.github.io/azure-sdk/java_introduction.html).

### Features Added
- Initial release. Please see the README and wiki for information on using the new library.
