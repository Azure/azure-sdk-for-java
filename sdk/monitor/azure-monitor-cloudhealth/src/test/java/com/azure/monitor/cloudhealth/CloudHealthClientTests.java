// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.monitor.cloudhealth;

import com.azure.core.exception.ClientAuthenticationException;
import com.azure.core.exception.HttpResponseException;
import com.azure.core.exception.ResourceModifiedException;
import com.azure.core.exception.ResourceNotFoundException;
import com.azure.core.http.HttpClient;
import com.azure.core.http.HttpHeaderName;
import com.azure.core.http.HttpHeaders;
import com.azure.core.http.HttpMethod;
import com.azure.core.http.HttpRequest;
import com.azure.core.http.HttpResponse;
import com.azure.core.http.policy.FixedDelayOptions;
import com.azure.core.http.policy.RetryOptions;
import com.azure.core.test.http.MockHttpResponse;
import com.azure.core.test.utils.MockTokenCredential;
import com.azure.core.util.BinaryData;
import com.azure.core.util.Configuration;
import com.azure.monitor.cloudhealth.models.DataAnnotation;
import com.azure.monitor.cloudhealth.models.EntityDiagnosisAggregationCalculation;
import com.azure.monitor.cloudhealth.models.EntityDiagnosisAggregationEvidence;
import com.azure.monitor.cloudhealth.models.EntityDiagnosisFragment;
import com.azure.monitor.cloudhealth.models.EntityDiagnosisSignalHistory;
import com.azure.monitor.cloudhealth.models.EntityDiagnosticSnapshot;
import com.azure.monitor.cloudhealth.models.EntityHealthAnalysisQueryResult;
import com.azure.monitor.cloudhealth.models.EntityHealthAnalysisResult;
import com.azure.monitor.cloudhealth.models.EntityHealthObjectiveAnalysis;
import com.azure.monitor.cloudhealth.models.EntityHealthStatePeriod;
import com.azure.monitor.cloudhealth.models.HealthReportEvaluationRule;
import com.azure.monitor.cloudhealth.models.HealthReportPayload;
import com.azure.monitor.cloudhealth.models.HealthState;
import com.azure.monitor.cloudhealth.models.HealthStateTransition;
import com.azure.monitor.cloudhealth.models.IngestHealthReportResult;
import com.azure.monitor.cloudhealth.models.QueryEchoResult;
import com.azure.monitor.cloudhealth.models.SignalHistoryDataPoint;
import com.azure.monitor.cloudhealth.models.SignalOperator;
import com.azure.monitor.cloudhealth.models.ThresholdRule;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import reactor.core.publisher.Mono;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class CloudHealthClientTests {
    private static final String ENDPOINT = "https://contoso-1f33ba.eastus.data.cloudhealth.azure.com";
    private static final String ENTITY_NAME = "frontend-web-app";
    private static final OffsetDateTime TIMESTAMP = OffsetDateTime.parse("2026-06-05T12:30:00Z");
    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    public void statusPreservesUnknownHealthStates(boolean async) {
        DataPlaneClientBuilder builder = builder(
            "{\"rootEntityName\":\"frontend-web-app\","
                + "\"healthModelExists\":true,\"healthModelState\":\"Recovering\",\"futureProperty\":{\"value\":[]}}",
            request -> {
                assertEquals(HttpMethod.GET, request.getHttpMethod());
                assertEquals("/api", request.getUrl().getPath());
                assertEquals("api-version=2026-10-01-preview", query(request));
                assertEquals("Bearer mockToken", request.getHeaders().getValue(HttpHeaderName.AUTHORIZATION));
            });

        QueryEchoResult result
            = async ? builder.buildModelAsyncClient().status().block(TIMEOUT) : builder.buildModelClient().status();
        result = BinaryData.fromObject(result).toObject(QueryEchoResult.class);

        assertEquals(ENTITY_NAME, result.getRootEntityName());
        assertTrue(result.isHealthModelExists());
        assertEquals("Recovering", result.getHealthModelState().toString());
    }

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    public void getEntityPreservesDiagnosticAggregation(boolean async) throws IOException {
        DataPlaneClientBuilder builder = builder(fixture("entity.json"), request -> {
            assertEquals("/api/entities/" + ENTITY_NAME, request.getUrl().getPath());
            assertTrue(query(request).contains("timestamp=" + TIMESTAMP));
        });

        EntityDiagnosticSnapshot result = async
            ? builder.buildEntityAsyncClient().get(ENTITY_NAME, TIMESTAMP).block(TIMEOUT)
            : builder.buildEntityClient().get(ENTITY_NAME, TIMESTAMP);
        assertEquals(ENTITY_NAME, result.getEntityName());
        result = BinaryData.fromObject(result).toObject(EntityDiagnosticSnapshot.class);

        assertEquals(HealthState.DEGRADED, result.getHealthState());
        assertEquals(OffsetDateTime.parse("2026-06-05T12:00:00Z"), result.getLastHealthTransitionAt());
        assertEquals("SignalTransition", result.getLastHealthTransitionReason().toString());
        assertEquals("Limited", result.getImpact().toString());
        assertEquals("request-latency-p95", result.getSignalInputs().get(0).getName());
        assertEquals(HealthState.HEALTHY, result.getDependencyInputs().get(0).getEffectiveHealthState());
        assertEquals("Configured", result.getEffectiveDependencyAggregation().getResolution().toString());
        assertEquals("MinHealthy",
            result.getSignalAggregationGroups()
                .get(0)
                .getEffectiveAggregation()
                .getConfiguration()
                .getAggregationType()
                .toString());
        assertEquals(80.0,
            result.getSignalAggregationGroups()
                .get(0)
                .getEffectiveAggregation()
                .getConfiguration()
                .getDegradedThreshold());
        assertTrue(result.getSignalAggregationGroups().get(0).getUnresolvedMembers().isEmpty());
        assertEquals("frontend", result.getTags().get("team"));
    }

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    public void diagnosisFollowsNextLinkAndPreservesEvidence(boolean async) throws IOException {
        String firstPage = fixture("diagnosis.json");
        String lastPage = fixture("diagnosis-next-page.json");
        AtomicInteger requests = new AtomicInteger();
        DataPlaneClientBuilder builder = builder(request -> {
            assertEquals("/api/entities/" + ENTITY_NAME + "/diagnosis", request.getUrl().getPath());
            if (requests.getAndIncrement() == 0) {
                assertTrue(query(request).contains("maxDepth=1"));
                assertTrue(query(request).contains("timestamp=" + TIMESTAMP));
                return Mono.just(response(request, 200, firstPage));
            }
            assertEquals(
                ENDPOINT + "/api/entities/frontend-web-app/diagnosis?api-version=2026-10-01-preview"
                    + "&maxDepth=1&timestamp=2026-06-05T12%3A30%3A00Z&nextMarker=eyJwYWdlIjoyfQ",
                request.getUrl().toString());
            return Mono.just(response(request, 200, lastPage));
        });

        List<EntityDiagnosisFragment> results = async
            ? builder.buildEntityAsyncClient()
                .listDiagnosis(ENTITY_NAME, 1, null, TIMESTAMP)
                .collectList()
                .block(TIMEOUT)
            : builder.buildEntityClient()
                .listDiagnosis(ENTITY_NAME, 1, null, TIMESTAMP)
                .stream()
                .collect(Collectors.toList());

        assertEquals(2, requests.get());
        assertEquals(2, results.size());
        EntityDiagnosisFragment root = BinaryData.fromObject(results.get(0)).toObject(EntityDiagnosisFragment.class);
        EntityDiagnosisFragment child = BinaryData.fromObject(results.get(1)).toObject(EntityDiagnosisFragment.class);
        assertEquals(Collections.singletonList("backend-api"), root.getNonContributingDependencyNames());
        assertEquals("frontend", root.getTags().get("team"));
        assertTrue(root.getAzureResourceId().endsWith("/sites/frontend-web-app"));
        assertEquals(HealthState.DEGRADED, root.getEvidence().getHealthState());
        assertEquals("ContributingInputsAndAggregation", root.getEvidence().getOutcome().toString());
        assertEquals("SignalGroup", root.getEvidence().getDeterminingInputCategories().get(0).toString());
        EntityDiagnosisSignalHistory history = root.getEvidence().getSignals().get(0).getHistory();
        assertEquals("Available", history.getStatus().toString());
        assertFalse(history.isTruncated());
        assertEquals(1450.5, history.getValue().get(0).getValue());
        EntityDiagnosisAggregationEvidence aggregation
            = root.getEvidence().getSignalGroupAggregations().get(0).getAggregation();
        assertEquals(2, aggregation.getInputCounts().getEvaluated());
        assertTrue(aggregation.getEffectiveAggregation().getConfiguration().isIgnoreUnknown());
        EntityDiagnosisAggregationCalculation calculation = aggregation.getCalculation();
        assertEquals("HealthyInputs", calculation.getMetric().toString());
        assertEquals(50.0, calculation.getValue());
        assertEquals(40.0, calculation.getClassificationBand().getLowerBound().getValue());
        assertFalse(calculation.getClassificationBand().getLowerBound().isInclusive());
        assertTrue(calculation.getClassificationBand().getUpperBound().isInclusive());
        assertEquals(ENTITY_NAME, child.getParentEntityName());
        assertEquals(HealthState.DEGRADED, child.getContributedHealthState());
        assertEquals("MaxDepth", child.getEvidence().getDependencies().get(0).getBoundary().toString());
    }

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    public void diagnosisPreservesUnavailableSignalHistory(boolean async) throws IOException {
        DataPlaneClientBuilder builder = builder(fixture("diagnosis-partial.json"),
            request -> assertEquals("api-version=2026-10-01-preview", query(request)));
        List<EntityDiagnosisFragment> results = async
            ? builder.buildEntityAsyncClient().listDiagnosis("backend-api").collectList().block(TIMEOUT)
            : builder.buildEntityClient().listDiagnosis("backend-api").stream().collect(Collectors.toList());
        EntityDiagnosisFragment result = BinaryData.fromObject(results.get(0)).toObject(EntityDiagnosisFragment.class);

        assertEquals(1, results.size());
        assertEquals(HealthState.UNKNOWN, result.getEvidence().getHealthState());
        assertEquals("Unavailable", result.getEvidence().getSignals().get(0).getHistory().getStatus().toString());
        assertTrue(result.getEvidence().getSignals().get(0).getHistory().getValue().isEmpty());
        assertNull(result.getEvidence().getDependencyAggregation());
        assertNull(result.getParentEntityName());
    }

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    public void healthAnalysisPreservesMultipleWindowsAndDurations(boolean async) throws IOException {
        OffsetDateTime endAt = OffsetDateTime.parse("2026-06-07T00:00:00Z");
        DataPlaneClientBuilder builder = builder(fixture("health-analysis.json"), request -> {
            assertEquals("/api/entities/" + ENTITY_NAME + "/healthAnalysis", request.getUrl().getPath());
            assertTrue(query(request).contains("lookbacks=PT24H,P7D"));
            assertTrue(query(request).contains("endAt=" + endAt));
            assertTrue(query(request).contains("timestamp=" + endAt));
        });
        List<String> lookbacks = Arrays.asList("PT24H", "P7D");
        EntityHealthAnalysisQueryResult result = async
            ? builder.buildEntityHealthAnalysisAsyncClient()
                .getHealthAnalysis(ENTITY_NAME, lookbacks, endAt, endAt)
                .block(TIMEOUT)
            : builder.buildEntityHealthAnalysisClient().getHealthAnalysis(ENTITY_NAME, lookbacks, endAt, endAt);
        result = BinaryData.fromObject(result).toObject(EntityHealthAnalysisQueryResult.class);

        assertEquals(2, result.getValue().size());
        EntityHealthAnalysisResult day = result.getValue().get(0);
        EntityHealthAnalysisResult week = result.getValue().get(1);
        assertEquals(Duration.ofDays(1), day.getLookback());
        assertEquals(Duration.ofDays(7), week.getLookback());
        assertEquals(Duration.ofMinutes(1350), day.getStateDurations().getHealthy());
        assertEquals(Duration.ZERO, day.getStateDurations().getUnknown());
        assertEquals(Duration.ofMinutes(90), day.getObjective().getActualNonHealthyDuration());
        assertEquals(25.0, day.getObjective().getExceededNonHealthyPercent());
        assertFalse(day.getObjective().isMet());
        assertTrue(week.getObjective().isMet());
    }

    @Test
    public void healthAnalysisPreservesAnUnconfiguredObjective() {
        String body = "{\"value\":[{\"lookback\":\"PT1H\",\"startAt\":\"2026-06-05T11:30:00Z\","
            + "\"endAt\":\"2026-06-05T12:30:00Z\",\"stateDurations\":{\"healthy\":\"PT50M\","
            + "\"degraded\":\"PT0S\",\"unhealthy\":\"PT0S\",\"unknown\":\"PT10M\"},"
            + "\"objective\":{\"timestamp\":\"2026-06-05T12:30:00Z\",\"evaluationStatus\":\"NotConfigured\","
            + "\"actualNonHealthyDuration\":\"PT10M\",\"actualNonHealthyPercent\":16.67}}]}";
        DataPlaneClientBuilder builder = builder(body, request -> {
            assertTrue(query(request).contains("lookbacks=PT1H"));
            assertFalse(query(request).contains("timestamp="));
            assertFalse(query(request).contains("endAt="));
        });
        EntityHealthAnalysisQueryResult result = builder.buildEntityHealthAnalysisClient()
            .getHealthAnalysis(ENTITY_NAME, Collections.singletonList("PT1H"));
        result = BinaryData.fromObject(result).toObject(EntityHealthAnalysisQueryResult.class);
        EntityHealthObjectiveAnalysis objective = result.getValue().get(0).getObjective();

        assertEquals("NotConfigured", objective.getEvaluationStatus().toString());
        assertEquals(Duration.ofMinutes(10), objective.getActualNonHealthyDuration());
        assertNull(objective.getHealthObjective());
        assertNull(objective.getAllowedNonHealthyDuration());
        assertNull(objective.isMet());
    }

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    public void healthHistoryPreservesOpenPeriodBoundaries(boolean async) {
        String body = "{\"value\":[{\"healthState\":\"Healthy\",\"startAt\":\"2026-06-05T12:30:00Z\"},"
            + "{\"healthState\":\"Degraded\",\"endAt\":\"2026-06-05T12:30:00Z\"}]}";
        DataPlaneClientBuilder builder = builder(body, request -> {
            assertEquals("/api/entities/" + ENTITY_NAME + "/healthStateHistory", request.getUrl().getPath());
            assertTrue(query(request).contains("startAt=" + TIMESTAMP.minusDays(1)));
            assertTrue(query(request).contains("endAt=" + TIMESTAMP));
            assertTrue(query(request).contains("nextMarker=marker"));
        });
        List<EntityHealthStatePeriod> results = async
            ? builder.buildEntityHealthStateHistoryAsyncClient()
                .list(ENTITY_NAME, TIMESTAMP.minusDays(1), TIMESTAMP, "marker")
                .collectList()
                .block(TIMEOUT)
            : builder.buildEntityHealthStateHistoryClient()
                .list(ENTITY_NAME, TIMESTAMP.minusDays(1), TIMESTAMP, "marker")
                .stream()
                .collect(Collectors.toList());
        EntityHealthStatePeriod current = BinaryData.fromObject(results.get(0)).toObject(EntityHealthStatePeriod.class);
        EntityHealthStatePeriod previous
            = BinaryData.fromObject(results.get(1)).toObject(EntityHealthStatePeriod.class);

        assertEquals(2, results.size());
        assertEquals(HealthState.HEALTHY, current.getHealthState());
        assertEquals(TIMESTAMP, current.getStartAt());
        assertNull(current.getEndAt());
        assertNull(previous.getStartAt());
        assertEquals(TIMESTAMP, previous.getEndAt());
    }

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    public void signalHistoryPreservesMissingNumericValues(boolean async) {
        String body = "{\"value\":[{\"occurredAt\":\"2026-06-05T12:30:00Z\",\"healthState\":\"Healthy\","
            + "\"value\":97.5,\"additionalContext\":\"Recovered\"},{\"occurredAt\":\"2026-06-05T12:00:00Z\","
            + "\"healthState\":\"Unknown\"}]}";
        DataPlaneClientBuilder builder = builder(body, request -> {
            assertEquals("/api/entities/" + ENTITY_NAME + "/signals/availability/history", request.getUrl().getPath());
            assertTrue(query(request).contains("startAt=" + TIMESTAMP.minusDays(1)));
            assertTrue(query(request).contains("endAt=" + TIMESTAMP));
        });
        List<SignalHistoryDataPoint> results = async
            ? builder.buildSignalHistoryAsyncClient()
                .list(ENTITY_NAME, "availability", TIMESTAMP.minusDays(1), TIMESTAMP, null)
                .collectList()
                .block(TIMEOUT)
            : builder.buildSignalHistoryClient()
                .list(ENTITY_NAME, "availability", TIMESTAMP.minusDays(1), TIMESTAMP, null)
                .stream()
                .collect(Collectors.toList());
        SignalHistoryDataPoint first = BinaryData.fromObject(results.get(0)).toObject(SignalHistoryDataPoint.class);
        SignalHistoryDataPoint second = BinaryData.fromObject(results.get(1)).toObject(SignalHistoryDataPoint.class);

        assertEquals(2, results.size());
        assertEquals(TIMESTAMP, first.getOccurredAt());
        assertEquals(97.5, first.getValue());
        assertEquals("Recovered", first.getAdditionalContext());
        assertEquals(HealthState.UNKNOWN, second.getHealthState());
        assertNull(second.getValue());
    }

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    public void annotationsPreserveAdditionalDetails(boolean async) {
        String body = "{\"value\":[{\"annotationId\":\"deployment\",\"createdAt\":\"2026-06-05T12:30:00Z\","
            + "\"description\":\"Deployment completed\",\"annotationDetails\":{\"version\":\"1.0\"}}]}";
        DataPlaneClientBuilder builder = builder(body,
            request -> assertEquals("/api/entities/" + ENTITY_NAME + "/dataAnnotations", request.getUrl().getPath()));
        List<DataAnnotation> results = async
            ? builder.buildDataAnnotationsAsyncClient().list(ENTITY_NAME).collectList().block(TIMEOUT)
            : builder.buildDataAnnotationsClient().list(ENTITY_NAME).stream().collect(Collectors.toList());
        DataAnnotation result = BinaryData.fromObject(results.get(0)).toObject(DataAnnotation.class);

        assertEquals(1, results.size());
        assertEquals("deployment", result.getAnnotationId());
        assertEquals(TIMESTAMP, result.getCreatedAt());
        assertEquals("Deployment completed", result.getDescription());
        assertEquals(Collections.singletonMap("version", "1.0"), result.getAnnotationDetails());
    }

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    public void transitionsPreservePreviousAndNewStates(boolean async) {
        String body = "{\"value\":[{\"previousState\":\"Degraded\",\"newState\":\"Healthy\","
            + "\"occurredAt\":\"2026-06-05T12:30:00Z\",\"reason\":\"Recovered\"}]}";
        DataPlaneClientBuilder builder = builder(body,
            request -> assertEquals("/api/entities/" + ENTITY_NAME + "/transitions", request.getUrl().getPath()));
        List<HealthStateTransition> results = async
            ? builder.buildEntityTransitionHistoryAsyncClient().list(ENTITY_NAME).collectList().block(TIMEOUT)
            : builder.buildEntityTransitionHistoryClient().list(ENTITY_NAME).stream().collect(Collectors.toList());
        HealthStateTransition result = BinaryData.fromObject(results.get(0)).toObject(HealthStateTransition.class);

        assertEquals(1, results.size());
        assertEquals(HealthState.DEGRADED, result.getPreviousState());
        assertEquals(HealthState.HEALTHY, result.getNewState());
        assertEquals(TIMESTAMP, result.getOccurredAt());
        assertEquals("Recovered", result.getReason());
    }

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    public void healthReportsSendStateAndEvaluationProvenance(boolean async) {
        HealthReportPayload payload
            = new HealthReportPayload("availability", HealthState.DEGRADED).setDisplayName("Availability")
                .setValue(97.5)
                .setExpiresInMinutes(15)
                .setAdditionalContext("External check")
                .setEvaluationRules(
                    new HealthReportEvaluationRule(new ThresholdRule(SignalOperator.LESS_THAN).setThreshold(95.0))
                        .setDegradedRule(new ThresholdRule(SignalOperator.LESS_THAN).setThreshold(99.0)));
        DataPlaneClientBuilder builder = builder(request -> {
            assertEquals(HttpMethod.POST, request.getHttpMethod());
            assertEquals("/api/entities/" + ENTITY_NAME + "/healthReports", request.getUrl().getPath());
            HealthReportPayload sent = request.getBodyAsBinaryData().toObject(HealthReportPayload.class);
            assertEquals("availability", sent.getSignalName());
            assertEquals(HealthState.DEGRADED, sent.getHealthState());
            assertEquals("Availability", sent.getDisplayName());
            assertEquals(97.5, sent.getValue());
            assertEquals(15, sent.getExpiresInMinutes());
            assertEquals("External check", sent.getAdditionalContext());
            assertEquals(SignalOperator.LESS_THAN, sent.getEvaluationRules().getUnhealthyRule().getOperator());
            assertEquals(95.0, sent.getEvaluationRules().getUnhealthyRule().getThreshold());
            assertEquals(99.0, sent.getEvaluationRules().getDegradedRule().getThreshold());
            return Mono.just(response(request, 200, "{\"accepted\":true}"));
        });
        IngestHealthReportResult result = async
            ? builder.buildHealthReportIngestionAsyncClient().ingestHealthReport(ENTITY_NAME, payload).block(TIMEOUT)
            : builder.buildHealthReportIngestionClient().ingestHealthReport(ENTITY_NAME, payload);

        assertTrue(BinaryData.fromObject(result).toObject(IngestHealthReportResult.class).isAccepted());
    }

    @ParameterizedTest
    @CsvSource({ "false,401", "true,401", "false,404", "true,404", "false,409", "true,409" })
    public void serviceErrorsRetainTheirStatusAndExceptionType(boolean async, int statusCode) {
        DataPlaneClientBuilder builder = builder(request -> Mono.just(response(request, statusCode,
            "{\"error\":{\"code\":\"RequestRejected\",\"message\":\"The request was rejected.\"}}")));
        HttpResponseException error = assertThrows(HttpResponseException.class, () -> {
            if (async) {
                builder.buildModelAsyncClient().status().block(TIMEOUT);
            } else {
                builder.buildModelClient().status();
            }
        });

        assertEquals(statusCode, error.getResponse().getStatusCode());
        assertEquals(
            statusCode == 401
                ? ClientAuthenticationException.class
                : statusCode == 404 ? ResourceNotFoundException.class : ResourceModifiedException.class,
            error.getClass());
    }

    private static DataPlaneClientBuilder builder(String body, Consumer<HttpRequest> assertion) {
        return builder(request -> {
            assertion.accept(request);
            return Mono.just(response(request, 200, body));
        });
    }

    private static DataPlaneClientBuilder builder(HttpClient httpClient) {
        return new DataPlaneClientBuilder().endpoint(ENDPOINT)
            .httpClient(httpClient)
            .credential(new MockTokenCredential())
            .configuration(Configuration.NONE)
            .retryOptions(new RetryOptions(new FixedDelayOptions(0, Duration.ofMillis(1))));
    }

    private static HttpResponse response(HttpRequest request, int statusCode, String body) {
        return new MockHttpResponse(request, statusCode,
            new HttpHeaders().set(HttpHeaderName.CONTENT_TYPE, "application/json"),
            body.getBytes(StandardCharsets.UTF_8));
    }

    private static String query(HttpRequest request) {
        return URI.create(request.getUrl().toString()).getQuery();
    }

    private static String fixture(String name) throws IOException {
        try (InputStream stream = CloudHealthClientTests.class.getResourceAsStream("/" + name)) {
            return BinaryData.fromStream(Objects.requireNonNull(stream)).toString();
        }
    }
}
