# Azure Monitor health models data-plane client library for Java

The Azure Monitor health models data-plane client library lets Java applications read health model data,
including entity health, diagnosis, and history, and submit health reports.

Use the control plane to create and manage health models, entities, relationships, and signal definitions.
For these control-plane operations, use the separate
[`azure-resourcemanager-cloudhealth`](https://github.com/Azure/azure-sdk-for-java/tree/main/sdk/cloudhealth/azure-resourcemanager-cloudhealth) package.

## Documentation

Various documentation is available to help you get started

- [API reference documentation][docs]
- [Product documentation][product_documentation]
- [Data-plane REST API reference (2026-10-01-preview)][data_plane_rest_api]
- [Control-plane REST API reference (2026-11-01, latest published documentation)][control_plane_rest_api]

The control-plane API version used in this README is `2026-12-01`. Public documentation for that version
is not yet available, so the control-plane REST API links point to the published `2026-11-01` reference.

## Getting started

### Prerequisites

- [Java Development Kit (JDK)][jdk] with version 8 or above
- [Azure Subscription][azure_subscription]
- A health model provisioned in Azure Monitor health models.
- Your health model's data-plane URL and Microsoft Entra authorization to access its data plane.
  Retrieve the URL as described in [Get the data-plane endpoint](#get-the-data-plane-endpoint).

### Adding the package to your product

[//]: # ({x-version-update-start;com.azure:azure-monitor-cloudhealth;current})
```xml
<dependency>
    <groupId>com.azure</groupId>
    <artifactId>azure-monitor-cloudhealth</artifactId>
    <version>1.0.0-beta.1</version>
</dependency>
```
[//]: # ({x-version-update-end})

### Get the data-plane endpoint

Before using this SDK, call the Azure Monitor health models control-plane
[Health Models - Get](https://learn.microsoft.com/rest/api/health-models/health-models/get?view=rest-health-models-2026-11-01)
operation with API version `2026-12-01` to retrieve your health model resource:

```http
GET https://management.azure.com/subscriptions/{subscriptionId}/resourceGroups/{resourceGroupName}/providers/Microsoft.CloudHealth/healthmodels/{healthModelName}?api-version=2026-12-01
```

Pass the data-plane URL returned in the health model response to `DataPlaneClientBuilder.endpoint(...)`.
The `management.azure.com` URL above is the control-plane URL, not the endpoint to pass to this SDK.

The SDK's `ModelClient.status()` and `ModelAsyncClient.status()` methods are data-plane status queries;
they do not discover the data-plane URL.

### Authentication

[Azure Identity][azure_identity] package provides the default implementation for authenticating the client.

To use `DefaultAzureCredential` in the example below, add the `azure-identity` package to your project:

[//]: # ({x-version-update-start;com.azure:azure-identity;dependency})
```xml
<dependency>
    <groupId>com.azure</groupId>
    <artifactId>azure-identity</artifactId>
    <version>1.19.0</version>
</dependency>
```
[//]: # ({x-version-update-end})

## Key concepts

The Azure Monitor health models data plane provides health-model status, entity health and diagnosis
queries, historical health data, and health-report ingestion. A health model and its entities are created
and configured through the Azure Monitor health models control plane before they can be queried with
this library.

## Examples

The following examples cover all nine data-plane service operations with synchronous and asynchronous clients.
The operation order and descriptions match the [data-plane REST API reference][data_plane_rest_api].
For imports and the complete snippet source, see [ReadmeSamples.java](https://github.com/Azure/azure-sdk-for-java/blob/main/sdk/monitor/azure-monitor-cloudhealth/src/samples/java/com/azure/monitor/cloudhealth/ReadmeSamples.java).

### Create a client builder

Create a `DataPlaneClientBuilder` with the URL obtained in
[Get the data-plane endpoint](#get-the-data-plane-endpoint) and an Azure credential.
The URL below is illustrative; replace it with the data-plane URL returned for your health model.
The remaining examples reuse this `builder`. Replace the entity name and signal name with values
from your health model.

```java com.azure.monitor.cloudhealth.readme.createClientBuilder
DataPlaneClientBuilder builder = new DataPlaneClientBuilder()
    .endpoint("https://contoso-1f33ba.eastus.data.cloudhealth.azure.com")
    .credential(new DefaultAzureCredentialBuilder().build());
```

The asynchronous clients return Reactor `Mono` or `PagedFlux` types. Their examples subscribe to start the
requests and handle errors. Keep your application running until the subscriptions complete.

### List entity data annotations

Return the data annotations recorded for an entity, newest first.
Use `DataAnnotationsClient.list()` to retrieve annotations such as deployment events that can help explain
health changes. These examples request the last 24 hours.

```java com.azure.monitor.cloudhealth.readme.listDataAnnotations
DataAnnotationsClient annotationsClient = builder.buildDataAnnotationsClient();
OffsetDateTime endAt = OffsetDateTime.now(ZoneOffset.UTC);
PagedIterable<DataAnnotation> annotations
    = annotationsClient.list("frontend-web-app", endAt.minusDays(1), endAt, null);
for (DataAnnotation annotation : annotations) {
    System.out.printf("At: %s, description: %s%n", annotation.getCreatedAt(), annotation.getDescription());
}
```

Asynchronously:

```java com.azure.monitor.cloudhealth.readme.listDataAnnotationsAsync
DataAnnotationsAsyncClient annotationsAsyncClient = builder.buildDataAnnotationsAsyncClient();
annotationsAsyncClient.list("frontend-web-app").subscribe(
    annotation -> System.out.printf("At: %s, description: %s%n",
        annotation.getCreatedAt(), annotation.getDescription()),
    error -> System.err.println("Failed to list data annotations: " + error.getMessage()));
```

### Get entity diagnostic snapshot

Return the current diagnostic snapshot for an entity.
Use `EntityClient.get()` to inspect its latest health state, contributing inputs, and diagnostic
configuration. Use the overload with an optional `timestamp` to retrieve a historical version.

```java com.azure.monitor.cloudhealth.readme.getEntity
EntityClient entityClient = builder.buildEntityClient();
EntityDiagnosticSnapshot snapshot = entityClient.get("frontend-web-app");
System.out.printf("Entity: %s, state: %s%n", snapshot.getEntityName(), snapshot.getHealthState());
```

Asynchronously:

```java com.azure.monitor.cloudhealth.readme.getEntityAsync
EntityAsyncClient entityAsyncClient = builder.buildEntityAsyncClient();
entityAsyncClient.get("frontend-web-app").subscribe(
    snapshot -> System.out.printf("Entity: %s, state: %s%n", snapshot.getEntityName(), snapshot.getHealthState()),
    error -> System.err.println("Failed to get entity snapshot: " + error.getMessage()));
```

### List entity diagnosis

Return one bounded diagnosis for an entity, paged through nextLink.
Use `EntityClient.listDiagnosis()` to inspect the entity and its dependency evidence. `maxDepth` can range
from 0 through 10; this example requests the root entity and its immediate dependencies. Passing `null`
for `nextMarker` starts at the first page, and omitting `timestamp` uses the latest entity version.
Iteration over `PagedIterable` and subscription to `PagedFlux` follow continuation links automatically.

```java com.azure.monitor.cloudhealth.readme.listDiagnosis
EntityClient entityClient = builder.buildEntityClient();
PagedIterable<EntityDiagnosisFragment> diagnosis
    = entityClient.listDiagnosis("frontend-web-app", 1, null, null);
for (EntityDiagnosisFragment fragment : diagnosis) {
    System.out.printf("Entity: %s, contributed state: %s%n",
        fragment.getEntityName(), fragment.getContributedHealthState());
}
```

Asynchronously:

```java com.azure.monitor.cloudhealth.readme.listDiagnosisAsync
EntityAsyncClient entityAsyncClient = builder.buildEntityAsyncClient();
entityAsyncClient.listDiagnosis("frontend-web-app", 1, null, null).subscribe(
    fragment -> System.out.printf("Entity: %s, contributed state: %s%n",
        fragment.getEntityName(), fragment.getContributedHealthState()),
    error -> System.err.println("Failed to list entity diagnosis: " + error.getMessage()));
```

### Get entity health analysis

Calculate health-state durations and evaluate the entity's configured Health Objective over one or more
lookback windows. Use `EntityHealthAnalysisClient.getHealthAnalysis()` for 24-hour and 7-day lookback windows.
Health analysis lookback windows must start within the last 30 days. Omit the optional `endAt` and `timestamp`
parameters to use the current time and the latest entity version rather than fixed historical timestamps.

```java com.azure.monitor.cloudhealth.readme.getHealthAnalysis
EntityHealthAnalysisClient analysisClient = builder.buildEntityHealthAnalysisClient();
EntityHealthAnalysisQueryResult analysis
    = analysisClient.getHealthAnalysis("frontend-web-app", Arrays.asList("PT24H", "P7D"));
for (EntityHealthAnalysisResult result : analysis.getValue()) {
    System.out.printf("Lookback: %s, healthy duration: %s, objective status: %s%n",
        result.getLookback(), result.getStateDurations().getHealthy(),
        result.getObjective().getEvaluationStatus());
}
```

Asynchronously:

```java com.azure.monitor.cloudhealth.readme.getHealthAnalysisAsync
EntityHealthAnalysisAsyncClient analysisAsyncClient = builder.buildEntityHealthAnalysisAsyncClient();
analysisAsyncClient.getHealthAnalysis("frontend-web-app", Arrays.asList("PT24H", "P7D")).subscribe(
    analysis -> {
        for (EntityHealthAnalysisResult result : analysis.getValue()) {
            System.out.printf("Lookback: %s, healthy duration: %s, objective status: %s%n",
                result.getLookback(), result.getStateDurations().getHealthy(),
                result.getObjective().getEvaluationStatus());
        }
    },
    error -> System.err.println("Failed to analyze entity health: " + error.getMessage()));
```

### List entity health state history

Return the health-state periods active during the requested window for an entity.
Use `EntityHealthStateHistoryClient.list()` to query a time window.
The synchronous example requests the last 24 hours explicitly. The asynchronous example omits `startAt`
and `endAt` to use the same default window. Both clients fetch additional pages as you consume the results.

```java com.azure.monitor.cloudhealth.readme.listHealthStateHistory
EntityHealthStateHistoryClient historyClient = builder.buildEntityHealthStateHistoryClient();
OffsetDateTime endAt = OffsetDateTime.now(ZoneOffset.UTC);
PagedIterable<EntityHealthStatePeriod> history
    = historyClient.list("frontend-web-app", endAt.minusDays(1), endAt, null);
for (EntityHealthStatePeriod period : history) {
    System.out.printf("State: %s, start: %s, end: %s%n",
        period.getHealthState(), period.getStartAt(), period.getEndAt());
}
```

Asynchronously:

```java com.azure.monitor.cloudhealth.readme.listHealthStateHistoryAsync
EntityHealthStateHistoryAsyncClient historyAsyncClient = builder.buildEntityHealthStateHistoryAsyncClient();
historyAsyncClient.list("frontend-web-app").subscribe(
    period -> System.out.printf("State: %s, start: %s, end: %s%n",
        period.getHealthState(), period.getStartAt(), period.getEndAt()),
    error -> System.err.println("Failed to list health-state history: " + error.getMessage()));
```

### List entity health state transition history

Return the health-state transitions recorded for an entity, newest first.
Use `EntityTransitionHistoryClient.list()` to retrieve changes in health state, including the
transition time, previous state, new state, and reason. These examples request the last 24 hours.

```java com.azure.monitor.cloudhealth.readme.listTransitionHistory
EntityTransitionHistoryClient transitionClient = builder.buildEntityTransitionHistoryClient();
OffsetDateTime endAt = OffsetDateTime.now(ZoneOffset.UTC);
PagedIterable<HealthStateTransition> transitions
    = transitionClient.list("frontend-web-app", endAt.minusDays(1), endAt, null);
for (HealthStateTransition transition : transitions) {
    System.out.printf("At: %s, previous state: %s, new state: %s, reason: %s%n",
        transition.getOccurredAt(), transition.getPreviousState(), transition.getNewState(),
        transition.getReason());
}
```

Asynchronously:

```java com.azure.monitor.cloudhealth.readme.listTransitionHistoryAsync
EntityTransitionHistoryAsyncClient transitionAsyncClient = builder.buildEntityTransitionHistoryAsyncClient();
transitionAsyncClient.list("frontend-web-app").subscribe(
    transition -> System.out.printf("At: %s, previous state: %s, new state: %s%n",
        transition.getOccurredAt(), transition.getPreviousState(), transition.getNewState()),
    error -> System.err.println("Failed to list health-state transitions: " + error.getMessage()));
```

### Ingest an entity health report

Durably accept a health report for asynchronous processing. A successful response confirms that the
report is safely queued, not that downstream health evaluation has completed.
Use `HealthReportIngestionClient.ingestHealthReport()` to submit a signal's reported health state and
optional value, evaluation-rule snapshot, expiration, and additional context. This example reports degraded
request latency and checks whether the service accepted the report. The evaluation rules document how the
submitter determined the reported state; they do not change the signal's configured rules.

```java com.azure.monitor.cloudhealth.readme.ingestHealthReport
HealthReportIngestionClient ingestionClient = builder.buildHealthReportIngestionClient();
HealthReportPayload report = new HealthReportPayload("request-latency-p95", HealthState.DEGRADED)
    .setDisplayName("Request latency (95th percentile)")
    .setValue(240.0D)
    .setEvaluationRules(new HealthReportEvaluationRule(
        new ThresholdRule(SignalOperator.GREATER_THAN_OR_EQUAL).setThreshold(500.0D))
            .setDegradedRule(new ThresholdRule(SignalOperator.GREATER_THAN).setThreshold(200.0D)))
    .setExpiresInMinutes(60)
    .setAdditionalContext("p95 latency exceeded the degraded threshold.");
IngestHealthReportResult result = ingestionClient.ingestHealthReport("frontend-web-app", report);
System.out.println("Accepted: " + result.isAccepted());
```

Use the same `report` with the asynchronous client:

```java com.azure.monitor.cloudhealth.readme.ingestHealthReportAsync
HealthReportIngestionAsyncClient ingestionAsyncClient = builder.buildHealthReportIngestionAsyncClient();
ingestionAsyncClient.ingestHealthReport("frontend-web-app", report).subscribe(
    result -> System.out.println("Accepted: " + result.isAccepted()),
    error -> System.err.println("Failed to ingest health report: " + error.getMessage()));
```

### Get health model status

Return whether the health model exists and its current health state.
Use `ModelClient.status()` to inspect the result, including the root entity.

```java com.azure.monitor.cloudhealth.readme
ModelClient modelClient = builder.buildModelClient();
QueryEchoResult response = modelClient.status();
System.out.printf("Model exists: %s, root entity: %s, state: %s%n",
    response.isHealthModelExists(), response.getRootEntityName(), response.getHealthModelState());
```

Asynchronously:

```java com.azure.monitor.cloudhealth.readme.statusAsync
ModelAsyncClient modelAsyncClient = builder.buildModelAsyncClient();
modelAsyncClient.status().subscribe(
    response -> System.out.printf("Model exists: %s, root entity: %s, state: %s%n",
        response.isHealthModelExists(), response.getRootEntityName(), response.getHealthModelState()),
    error -> System.err.println("Failed to get model status: " + error.getMessage()));
```

### List entity signal history

Return the data points recorded for an entity's signal, newest first.
Use `SignalHistoryClient.list()` to retrieve a signal's recorded values and health states.
These examples request the last 24 hours for the `request-latency-p95` signal.

```java com.azure.monitor.cloudhealth.readme.listSignalHistory
SignalHistoryClient signalClient = builder.buildSignalHistoryClient();
OffsetDateTime endAt = OffsetDateTime.now(ZoneOffset.UTC);
PagedIterable<SignalHistoryDataPoint> dataPoints
    = signalClient.list("frontend-web-app", "request-latency-p95", endAt.minusDays(1), endAt, null);
for (SignalHistoryDataPoint dataPoint : dataPoints) {
    System.out.printf("At: %s, value: %s, state: %s%n",
        dataPoint.getOccurredAt(), dataPoint.getValue(), dataPoint.getHealthState());
}
```

Asynchronously:

```java com.azure.monitor.cloudhealth.readme.listSignalHistoryAsync
SignalHistoryAsyncClient signalAsyncClient = builder.buildSignalHistoryAsyncClient();
signalAsyncClient.list("frontend-web-app", "request-latency-p95").subscribe(
    dataPoint -> System.out.printf("At: %s, value: %s, state: %s%n",
        dataPoint.getOccurredAt(), dataPoint.getValue(), dataPoint.getHealthState()),
    error -> System.err.println("Failed to list signal history: " + error.getMessage()));
```

### Service API versions

The client library targets data-plane API version `2026-10-01-preview` by default, independently of the
control-plane API version (`2026-12-01`). Use the service client builder to select a supported data-plane
API version.

#### Select a service API version

You have the flexibility to explicitly select a supported service API version when initializing a service client via the service client builder.
This ensures that the client can communicate with services using the specified API version.

```java com.azure.monitor.cloudhealth.readme.serviceVersion
ModelClient modelClient = new DataPlaneClientBuilder()
    .endpoint("https://contoso-1f33ba.eastus.data.cloudhealth.azure.com")
    .credential(new DefaultAzureCredentialBuilder().build())
    .serviceVersion(DataPlaneServiceVersion.V2026_10_01_PREVIEW)
    .buildModelClient();
```

When selecting an API version, it is important to verify that there are no breaking changes compared to the latest API version.
If there are significant differences, API calls may fail due to incompatibility.

Always ensure that the chosen API version is fully supported and operational for your specific use case and that it aligns with the service's versioning policy.

## Troubleshooting

## Next steps

## Contributing

For details on contributing to this repository, see the [contributing guide](https://github.com/Azure/azure-sdk-for-java/blob/main/CONTRIBUTING.md).

1. Fork it
1. Create your feature branch (`git checkout -b my-new-feature`)
1. Commit your changes (`git commit -am 'Add some feature'`)
1. Push to the branch (`git push origin my-new-feature`)
1. Create new Pull Request

<!-- LINKS -->
[product_documentation]: https://azure.microsoft.com/services/
[docs]: https://azure.github.io/azure-sdk-for-java/
[data_plane_rest_api]: https://learn.microsoft.com/rest/api/health-models/data-plane/operation-groups?view=rest-health-models-data-plane-2026-10-01-preview
[control_plane_rest_api]: https://learn.microsoft.com/rest/api/health-models/operation-groups?view=rest-health-models-2026-11-01
[jdk]: https://learn.microsoft.com/azure/developer/java/fundamentals/
[azure_subscription]: https://azure.microsoft.com/free/
[azure_identity]: https://github.com/Azure/azure-sdk-for-java/blob/main/sdk/identity/azure-identity
