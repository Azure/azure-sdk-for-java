# Azure Monitor health models data-plane client library for Java

The Azure Monitor health models data-plane client library lets Java applications query health model status,
inspect entity health and diagnoses, retrieve historical health data, and submit external health reports.

## Documentation

| Resource | Description |
| --- | --- |
| [Control-plane REST API][control_plane_rest_api] | Create and manage health models, entities, relationships, signal definitions, and discovery rules. |
| [Control-plane Java SDK](https://github.com/Azure/azure-sdk-for-java/tree/main/sdk/cloudhealth/azure-resourcemanager-cloudhealth) | Manage health model resources with the separate `azure-resourcemanager-cloudhealth` package. |
| [Data-plane REST API][data_plane_rest_api] | Query health data and submit health reports. |
| [Health models product documentation][product_documentation] | Learn about health models, concepts, and configuration. |
| [Java API reference][docs] | Explore the Azure SDK for Java API documentation. |

## Available functions

| Function | Description |
| --- | --- |
| [List data annotations](#list-data-annotations) | Retrieve annotations recorded for an entity. |
| [Get a diagnostic snapshot for an entity](#get-a-diagnostic-snapshot-for-an-entity) | Inspect an entity's health state, impact, and contributing inputs. |
| [Diagnose an entity and its dependencies](#diagnose-an-entity-and-its-dependencies) | Inspect the evidence explaining an entity's health. |
| [Analyze health over lookback windows](#analyze-health-over-lookback-windows) | Calculate health-state durations and evaluate health objectives. |
| [List health state periods](#list-health-state-periods) | Retrieve health-state periods active during a time window. |
| [List health state transitions](#list-health-state-transitions) | Retrieve recorded changes in an entity's health state. |
| [Submit a health report](#submit-a-health-report) | Submit a health observation for an existing entity's signal. |
| [Check health model status](#check-health-model-status) | Check whether a health model exists and retrieve its health state. |
| [List signal history](#list-signal-history) | Retrieve recorded signal values and health states. |

## Getting started

### Install the package

Add the client library for Java to your project with Maven:

[//]: # ({x-version-update-start;com.azure:azure-monitor-cloudhealth;current})
```xml
<dependency>
    <groupId>com.azure</groupId>
    <artifactId>azure-monitor-cloudhealth</artifactId>
    <version>1.0.0-beta.1</version>
</dependency>
```
[//]: # ({x-version-update-end})

### Prerequisites

- [Java Development Kit (JDK)][jdk] with version 8 or above.
- An [Azure subscription][azure_subscription] and an Azure Monitor health models resource provisioned in the Azure portal.
- A [TokenCredential](https://learn.microsoft.com/java/api/com.azure.core.credential.tokencredential) implementation,
  such as `DefaultAzureCredential` from the [Azure Identity][azure_identity] package.
- The data-plane URL for your health model and Microsoft Entra authorization to access its data plane.
  Retrieve the URL as described in [Get the data-plane endpoint](#get-the-data-plane-endpoint).

### Get the data-plane endpoint

Before using this SDK, call the Azure Monitor health models control-plane
[Health Models - Get](https://learn.microsoft.com/rest/api/health-models/health-models/get)
operation to retrieve your health model resource.

Use the data-plane URL returned in the health model response as the `endpoint` when constructing
`DataPlaneClientBuilder`. The `management.azure.com` control-plane URL is not the endpoint to pass to this SDK.

The SDK's `ModelClient.status()` and `ModelAsyncClient.status()` methods are data-plane status queries;
they do not discover the data-plane URL.

### Authenticate the client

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

Create a `DataPlaneClientBuilder` with the data-plane URL returned by the control-plane GET operation
and a `TokenCredential`. The following example uses `DefaultAzureCredential`:

The URL below is illustrative; replace it with the data-plane URL returned for your health model.

```java com.azure.monitor.cloudhealth.readme.createClientBuilder
DataPlaneClientBuilder builder = new DataPlaneClientBuilder()
    .endpoint("https://contoso-1f33ba.eastus.data.cloudhealth.azure.com")
    .credential(new DefaultAzureCredentialBuilder().build());
```

## Key concepts

The Azure Monitor health models data plane provides health-model status, entity health and diagnosis
queries, historical health data, and health-report ingestion. A health model and its entities are configured
through the control plane before they can be queried; submitting a health report does not create an entity.

## Examples

The examples below follow the operation-group and operation order in the [data-plane REST API reference][data_plane_rest_api].
They cover every data-plane operation with synchronous and asynchronous clients and reuse the `builder`
created in [Authenticate the client](#authenticate-the-client).
For imports and the complete snippet source, see [ReadmeSamples.java](https://github.com/Azure/azure-sdk-for-java/blob/main/sdk/monitor/azure-monitor-cloudhealth/src/samples/java/com/azure/monitor/cloudhealth/ReadmeSamples.java).

For entity and history queries, replace the entity name and signal name with values from your health model.
The synchronous history examples query the last 24 hours.

Collection queries return `PagedIterable<T>` or `PagedFlux<T>`. Iterating over `PagedIterable` or subscribing
to `PagedFlux` automatically retrieves subsequent pages.

The asynchronous clients return Reactor `Mono` or `PagedFlux` types. Their examples subscribe to start the
requests and handle errors. Keep your application running until the subscriptions complete.

### List data annotations

Return the data annotations recorded for an entity, newest first.
Use `DataAnnotationsClient.list()` for the
[Data Annotations - List](https://learn.microsoft.com/rest/api/health-models/data-plane/data-annotations/list)
operation to retrieve annotations such as deployment events that can help explain health changes.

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

### Get a diagnostic snapshot for an entity

Return the current diagnostic snapshot for an entity.
Use `EntityClient.get()` for the
[Entity - Get](https://learn.microsoft.com/rest/api/health-models/data-plane/entity/get) operation to
retrieve the entity's health state, impact, and contributing inputs. Omit `timestamp` for the latest
snapshot, or supply it to retrieve the entity at a point in time.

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

### Diagnose an entity and its dependencies

Return one bounded diagnosis for an entity, paged through `nextLink`.
Use `EntityClient.listDiagnosis()` for the
[Entity - List Diagnosis](https://learn.microsoft.com/rest/api/health-models/data-plane/entity/list-diagnosis)
operation to inspect the evidence explaining an entity's health. `maxDepth` bounds dependency traversal
across the entire diagnosis, not each page, and accepts values from 0 through 10.
This example requests the root entity and its immediate dependencies. Passing `null`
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

### Analyze health over lookback windows

Calculate health-state durations and evaluate the entity's configured Health Objective over one or more
lookback windows. Use `EntityHealthAnalysisClient.getHealthAnalysis()` for the
[Entity Health Analysis - Get Health Analysis](https://learn.microsoft.com/rest/api/health-models/data-plane/entity-health-analysis/get-health-analysis)
operation. Lookbacks must be unique, positive fixed ISO 8601 durations whose windows start within the last
30 days. These examples request 24-hour and 7-day windows. Omit the optional `endAt` and `timestamp`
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

`isMet()` is absent when the objective evaluation is not conclusive. Check `getEvaluationStatus()` rather
than treating an absent result as success or failure.

### List health state periods

Return the health-state periods active during the requested window for an entity.
Use `EntityHealthStateHistoryClient.list()` for the
[Entity Health State History - List](https://learn.microsoft.com/rest/api/health-models/data-plane/entity-health-state-history/list)
operation to query a time window.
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

### List health state transitions

Return the health-state transitions recorded for an entity, newest first.
Use `EntityTransitionHistoryClient.list()` for the
[Entity Transition History - List](https://learn.microsoft.com/rest/api/health-models/data-plane/entity-transition-history/list)
operation to retrieve changes in health state, including the transition time, previous state, new state,
and reason.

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

### Submit a health report

Durably accept a health report for asynchronous processing.
Use `HealthReportIngestionClient.ingestHealthReport()` for the
[Health Report Ingestion - Ingest Health Report](https://learn.microsoft.com/rest/api/health-models/data-plane/health-report-ingestion/ingest-health-report)
operation. This data-plane operation writes a health observation for an existing entity's signal.
An unknown signal name creates an external signal instance, not an entity.

Submit a signal's reported health state and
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

The submitted `HealthState` is authoritative; the service does not recalculate it from `Value`.
Acceptance means the report is durably queued for asynchronous processing, not that health evaluation
has finished. Query the signal history or entity snapshot later to observe the result.

### Check health model status

Return whether the health model exists and its current health state.
Use `ModelClient.status()` for the
[Model - Status](https://learn.microsoft.com/rest/api/health-models/data-plane/model/status)
operation to check status and identify the root entity.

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

### List signal history

Return the data points recorded for an entity's signal, newest first.
Use `SignalHistoryClient.list()` for the
[Signal History - List](https://learn.microsoft.com/rest/api/health-models/data-plane/signal-history/list)
operation to retrieve the recorded values and health states.
These examples query the `request-latency-p95` signal.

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
[product_documentation]: https://learn.microsoft.com/azure/azure-monitor/health-models/overview
[docs]: https://azure.github.io/azure-sdk-for-java/
[data_plane_rest_api]: https://learn.microsoft.com/rest/api/health-models/data-plane/operation-groups
[control_plane_rest_api]: https://learn.microsoft.com/rest/api/health-models/operation-groups
[jdk]: https://learn.microsoft.com/azure/developer/java/fundamentals/
[azure_subscription]: https://azure.microsoft.com/free/
[azure_identity]: https://github.com/Azure/azure-sdk-for-java/blob/main/sdk/identity/azure-identity
