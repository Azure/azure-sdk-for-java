// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.cosmos;

import com.azure.cosmos.implementation.ClientSideRequestStatistics;
import com.azure.cosmos.implementation.Configs;
import com.azure.cosmos.implementation.ConnectionPolicy;
import com.azure.cosmos.implementation.Constants;
import com.azure.cosmos.implementation.DiagnosticsClientContext;
import com.azure.cosmos.implementation.FeedResponseDiagnostics;
import com.azure.cosmos.implementation.HttpConstants;
import com.azure.cosmos.implementation.GlobalEndpointManager;
import com.azure.cosmos.implementation.ImplementationBridgeHelpers;
import com.azure.cosmos.implementation.OperationType;
import com.azure.cosmos.implementation.PartitionKeyRange;
import com.azure.cosmos.implementation.Permission;
import com.azure.cosmos.implementation.QueryCompatibilityMode;
import com.azure.cosmos.implementation.RequestTimeline;
import com.azure.cosmos.implementation.ResourceType;
import com.azure.cosmos.implementation.RxDocumentClientImpl;
import com.azure.cosmos.implementation.RxDocumentServiceRequest;
import com.azure.cosmos.implementation.RxGatewayStoreModel;
import com.azure.cosmos.implementation.ThinClientConnectivityConfig;
import com.azure.cosmos.implementation.ThinClientStoreModel;
import com.azure.cosmos.implementation.clienttelemetry.ClientTelemetryMetrics;
import com.azure.cosmos.implementation.clienttelemetry.GatewayVersionMetrics;
import com.azure.cosmos.implementation.clienttelemetry.MetricCategory;
import com.azure.cosmos.implementation.clienttelemetry.TagName;
import com.azure.cosmos.implementation.directconnectivity.StoreResponse;
import com.azure.cosmos.implementation.directconnectivity.StoreResponseDiagnostics;
import com.azure.cosmos.implementation.directconnectivity.StoreResultDiagnostics;
import com.azure.cosmos.implementation.directconnectivity.Uri;
import com.azure.cosmos.implementation.query.QueryInfo;
import com.azure.cosmos.models.CosmosClientTelemetryConfig;
import com.azure.cosmos.models.CosmosMetricName;
import com.azure.cosmos.models.CosmosMetricCategory;
import com.azure.cosmos.models.CosmosMetricTagName;
import com.azure.cosmos.models.CosmosMicrometerMeterOptions;
import com.azure.cosmos.models.CosmosMicrometerMetricsOptions;
import com.azure.cosmos.test.faultinjection.FaultInjectionServerErrorType;
import com.azure.cosmos.test.implementation.faultinjection.FaultInjectionServerErrorResultInternal;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.Clock;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tag;
import io.micrometer.core.instrument.config.MeterFilter;
import io.micrometer.core.instrument.simple.SimpleConfig;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.apache.commons.lang3.reflect.FieldUtils;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.lang.ref.WeakReference;
import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.HashMap;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class GatewayEndpointMetricsTest {
    private static final String SERVICE_ENDPOINT = TagName.ServiceEndpoint.toString();
    private static final RequestTimeline REQUEST_TIMELINE = RequestTimeline.of(
        new RequestTimeline.Event(RequestTimeline.EventName.REQUEST_SENT, Instant.EPOCH, Instant.EPOCH.plusMillis(1)));

    @DataProvider(name = "queryPlanTagConfigurations")
    public Object[][] queryPlanTagConfigurations() {
        return new Object[][] {
            {false, false, false}, {false, false, true},
            {true, false, false}, {true, false, true},
            {true, true, false}, {true, true, true}
        };
    }

    @Test(groups = {"unit"}, dataProvider = "queryPlanTagConfigurations")
    public void queryPlanMetricsPreserveLegacyRequestTags(
        boolean endpointEnabled, boolean suppressEndpoint, boolean queryPlanFirst) throws Exception {

        try (TestState state = new TestState(
            endpointEnabled ? CosmosMetricTagName.ALL : CosmosMetricTagName.DEFAULT)) {
            state.options.setMetricCategories(CosmosMetricCategory.ALL);
            if (suppressEndpoint) {
                for (CosmosMetricName name : new CosmosMetricName[] {
                    CosmosMetricName.REQUEST_SUMMARY_GATEWAY_REQUESTS,
                    CosmosMetricName.REQUEST_SUMMARY_GATEWAY_LATENCY,
                    CosmosMetricName.REQUEST_DETAILS_GATEWAY_TIMELINE}) {
                    state.options.configureMeter(name,
                        new CosmosMicrometerMeterOptions().suppressTagNames(CosmosMetricTagName.SERVICE_ENDPOINT));
                }
            }
            Map<String, Set<String>> tagKeysByName = new HashMap<>();
            state.registry.config().meterFilter(new MeterFilter() {
                @Override
                public Meter.Id map(Meter.Id id) {
                    Set<String> keys = id.getTags().stream().map(Tag::getKey).collect(Collectors.toSet());
                    Set<String> existingKeys = tagKeysByName.putIfAbsent(id.getName(), keys);
                    if (existingKeys != null) {
                        assertThat(keys).as("Consistent label keys for meter %s", id.getName())
                            .isEqualTo(existingKeys);
                    }
                    return id;
                }
            });
            if (queryPlanFirst) {
                state.recordQueryPlan();
            }
            state.recordGateway(URI.create("https://account.documents.azure.com:443/dbs/db/docs/id"), 200);
            if (!queryPlanFirst) {
                state.recordQueryPlan();
            }

            String expectedPartitionKeyRangeId = endpointEnabled ? "NONE" : null;
            String expectedEndpoint = endpointEnabled && !suppressEndpoint
                ? "account.documents.azure.com_443" : null;
            String expectedPlanContextEndpoint = endpointEnabled && !suppressEndpoint ? "NONE" : null;
            for (String name : new String[] {
                CosmosMetricName.REQUEST_SUMMARY_GATEWAY_REQUESTS.toString(),
                CosmosMetricName.REQUEST_SUMMARY_GATEWAY_LATENCY.toString(),
                CosmosMetricName.REQUEST_DETAILS_GATEWAY_TIMELINE + ".requestSent"}) {
                List<Meter> meters = state.registry.getMeters().stream()
                    .filter(meter -> name.equals(meter.getId().getName()))
                    .collect(Collectors.toList());
                assertThat(meters).as("Pre-existing request tags for %s", name)
                    .extracting(
                        meter -> meter.getId().getTag(TagName.RequestOperationType.toString()),
                        meter -> meter.getId().getTag(TagName.RequestStatusCode.toString()),
                        meter -> meter.getId().getTag(TagName.PartitionKeyRangeId.toString()),
                        meter -> meter.getId().getTag(SERVICE_ENDPOINT))
                    .containsExactlyInAnyOrder(
                        tuple("Document/Read", "200/0", expectedPartitionKeyRangeId, expectedEndpoint),
                        tuple("Document/QueryPlan", "200/0", expectedPartitionKeyRangeId, expectedEndpoint),
                        tuple("DocumentCollection/QueryPlan", "NONE",
                            expectedPartitionKeyRangeId, expectedPlanContextEndpoint));
            }
            assertThat(state.registry.get(CosmosMetricName.REQUEST_SUMMARY_GATEWAY_REQUESTS.toString())
                .tag(TagName.RequestOperationType.toString(), "DocumentCollection/QueryPlan")
                .counter().count()).isEqualTo(1);
            assertThat(state.registry.get(CosmosMetricName.REQUEST_SUMMARY_GATEWAY_LATENCY.toString())
                .tag(TagName.RequestOperationType.toString(), "DocumentCollection/QueryPlan")
                .timer().count()).isEqualTo(1);
            assertThat(state.registry.get(CosmosMetricName.REQUEST_SUMMARY_GATEWAY_LATENCY.toString())
                .tag(TagName.RequestOperationType.toString(), "DocumentCollection/QueryPlan")
                .timer().totalTime(TimeUnit.MILLISECONDS)).isEqualTo(10);
            assertThat(state.registry.get(CosmosMetricName.REQUEST_SUMMARY_GATEWAY_REQUESTS.toString())
                .tag(TagName.RequestOperationType.toString(), "Document/QueryPlan")
                .counter().count()).isEqualTo(1);
            assertThat(state.registry.get(CosmosMetricName.REQUEST_SUMMARY_GATEWAY_LATENCY.toString())
                .tag(TagName.RequestOperationType.toString(), "Document/QueryPlan")
                .timer().totalTime(TimeUnit.MILLISECONDS)).isEqualTo(37);
            assertThat(state.registry.find(CosmosMetricName.REQUEST_SUMMARY_GATEWAY_REQUEST_CHARGE.toString())
                .tag(TagName.RequestOperationType.toString(), "Document/QueryPlan")
                .summaries()).isEmpty();
            assertThat(state.registry.get(CosmosMetricName.REQUEST_SUMMARY_GATEWAY_REQUEST_CHARGE.toString())
                .tag(TagName.RequestOperationType.toString(), "Document/Read")
                .summary().totalAmount()).isEqualTo(2.5);
            assertThat(state.registry.get(CosmosMetricName.REQUEST_SUMMARY_GATEWAY_REQUEST_CHARGE.toString())
                .summaries()).hasSize(1);
            assertThat(state.registry.find(CosmosMetricName.REQUEST_SUMMARY_GATEWAY_REQUEST_CHARGE.toString())
                .tag(TagName.RequestOperationType.toString(), "DocumentCollection/QueryPlan").summaries()).isEmpty();
        }
    }

    @DataProvider(name = "gatewayEndpoints")
    public Object[][] gatewayEndpoints() {
        return new Object[][] {
            {URI.create("https://account-eastus.documents.azure.com/dbs/db/colls/c/docs/id"),
                "account-eastus.documents.azure.com_443"},
            {URI.create("https://account-eastus.documents.azure.com:443/"), "account-eastus.documents.azure.com_443"},
            {URI.create("https://account-eastus.documents.azure.com:10250/dbs/db/colls/c/docs/id"),
                "account-eastus.documents.azure.com_10250"},
            {URI.create("https://localhost:8081/dbs/db"), "localhost_8081"},
            {URI.create("http://localhost/dbs/db"), "NONE"},
            {URI.create("http://127.0.0.1:8080/dbs/db"), "NONE"},
            {URI.create("https://user:password@account.documents.azure.com/dbs/db?key=value#fragment"),
                "account.documents.azure.com_443"},
            {null, "NONE"},
            {URI.create(""), "NONE"},
            {URI.create("https:///dbs/db"), "NONE"},
            {URI.create("rntbd://replica.documents.azure.com:14050/"), "NONE"}
        };
    }

    @Test(groups = {"unit"})
    public void queryPlanRetryAttemptsUseTheirActualEndpointAndStatus() throws Exception {
        try (TestState state = new TestState(CosmosMetricTagName.SERVICE_ENDPOINT)) {
            state.options.setMetricCategories(CosmosMetricCategory.ALL);
            ClientSideRequestStatistics statistics = new ClientSideRequestStatistics(mock(DiagnosticsClientContext.class));
            for (int status : new int[] {429, 200}) {
                StoreResponseDiagnostics response = mock(StoreResponseDiagnostics.class);
                doReturn(status).when(response).getStatusCode();
                doReturn(2.5).when(response).getRequestCharge();
                doReturn("activity-id").when(response).getActivityId();
                doReturn(REQUEST_TIMELINE).when(response).getRequestTimeline();
                String host = status == 429 ? "account-eastus" : "account-westus";
                doReturn(state.storeModel.getServiceEndpointMetricTag(
                    URI.create("https://" + host + ".documents.azure.com:443/docs")))
                    .when(response).getServiceEndpointMetricTag();
                RxDocumentServiceRequest request = mock(RxDocumentServiceRequest.class);
                doReturn(OperationType.QueryPlan).when(request).getOperationType();
                doReturn(ResourceType.Document).when(request).getResourceType();
                statistics.recordGatewayResponse(request, response, null);
            }
            FieldUtils.writeField(statistics, "requestStartTimeUTC", Instant.EPOCH, true);
            FieldUtils.writeField(statistics, "requestEndTimeUTC", Instant.EPOCH.plusMillis(37), true);
            FeedResponseDiagnostics feed = new FeedResponseDiagnostics(
                Collections.emptyMap(), Collections.singletonList(statistics));
            feed.setDiagnosticsContext(new QueryInfo.QueryPlanDiagnosticsContext(
                Instant.EPOCH, Instant.EPOCH.plusMillis(10), REQUEST_TIMELINE));
            state.record(new CosmosDiagnostics(feed), 200);
            FeedResponseDiagnostics laterPage = new FeedResponseDiagnostics(Collections.emptyMap(), Collections.emptyList());
            laterPage.setDiagnosticsContext(feed.getQueryPlanDiagnosticsContext());
            state.record(new CosmosDiagnostics(laterPage), 200);
            assertThat(state.registry.find(CosmosMetricName.REQUEST_SUMMARY_GATEWAY_REQUESTS.toString())
                .tag(TagName.RequestOperationType.toString(), "Document/QueryPlan").counters())
                .hasSize(2).allSatisfy(counter -> assertThat(counter.count()).isEqualTo(1));
            assertThat(state.registry.get(CosmosMetricName.REQUEST_SUMMARY_GATEWAY_REQUESTS.toString())
                .tag(TagName.RequestOperationType.toString(), "DocumentCollection/QueryPlan")
                .tag(TagName.RequestStatusCode.toString(), "NONE")
                .tag(SERVICE_ENDPOINT, "NONE").counter().count()).isEqualTo(2);
            assertThat(state.registry.get(CosmosMetricName.REQUEST_SUMMARY_GATEWAY_LATENCY.toString())
                .tag(TagName.RequestOperationType.toString(), "DocumentCollection/QueryPlan")
                .timer().totalTime(TimeUnit.MILLISECONDS)).isEqualTo(20);
            assertThat(state.registry.find(CosmosMetricName.REQUEST_SUMMARY_GATEWAY_LATENCY.toString())
                .tag(TagName.RequestOperationType.toString(), "Document/QueryPlan").timers())
                .hasSize(2).allSatisfy(timer ->
                    assertThat(timer.totalTime(TimeUnit.MILLISECONDS)).isEqualTo(37));
            assertThat(state.registry.find(CosmosMetricName.REQUEST_SUMMARY_GATEWAY_REQUEST_CHARGE.toString())
                .summaries()).isEmpty();
            assertThat(state.registry.get(CosmosMetricName.REQUEST_SUMMARY_GATEWAY_REQUESTS.toString())
                .tag(SERVICE_ENDPOINT, "account-eastus.documents.azure.com_443")
                .tag(TagName.RequestStatusCode.toString(), "429/0").counter().count()).isEqualTo(1);
            assertThat(state.registry.get(CosmosMetricName.REQUEST_SUMMARY_GATEWAY_REQUESTS.toString())
                .tag(SERVICE_ENDPOINT, "account-westus.documents.azure.com_443")
                .tag(TagName.RequestStatusCode.toString(), "200/0").counter().count()).isEqualTo(1);
        }
    }

    @Test(groups = {"unit"})
    public void queryPlanRuExclusionDoesNotDependOnOperationTag() throws Exception {
        try (TestState state = new TestState(CosmosMetricTagName.DEFAULT)) {
            state.registry.config().meterFilter(MeterFilter.ignoreTags(TagName.RequestOperationType.toString()));
            state.recordGateway(URI.create("https://account.documents.azure.com/"), 200);
            state.recordQueryPlan();

            assertThat(state.registry.get(CosmosMetricName.REQUEST_SUMMARY_GATEWAY_REQUEST_CHARGE.toString())
                .summary().count()).isEqualTo(1);
            assertThat(state.registry.get(CosmosMetricName.REQUEST_SUMMARY_GATEWAY_REQUEST_CHARGE.toString())
                .summary().totalAmount()).isEqualTo(2.5);
            assertThat(state.registry.get(CosmosMetricName.REQUEST_SUMMARY_GATEWAY_REQUEST_CHARGE.toString())
                .summary().getId().getTag(TagName.RequestOperationType.toString())).isNull();
        }
    }

    @Test(groups = {"unit"})
    public void queryPlanWithoutNetworkStatisticsRetainsLegacyMetrics() throws Exception {
        for (CosmosMetricTagName tags : new CosmosMetricTagName[] {
            CosmosMetricTagName.DEFAULT, CosmosMetricTagName.SERVICE_ENDPOINT}) {
            try (TestState state = new TestState(tags)) {
                state.options.setMetricCategories(CosmosMetricCategory.ALL);
                FeedResponseDiagnostics feed = new FeedResponseDiagnostics(Collections.emptyMap(), Collections.emptyList());
                feed.setDiagnosticsContext(new QueryInfo.QueryPlanDiagnosticsContext(
                    Instant.EPOCH, Instant.EPOCH.plusMillis(10), REQUEST_TIMELINE));
                state.record(new CosmosDiagnostics(feed), 200);
                assertThat(state.registry.get(CosmosMetricName.REQUEST_SUMMARY_GATEWAY_REQUESTS.toString())
                    .tag(TagName.RequestOperationType.toString(), "DocumentCollection/QueryPlan")
                    .tag(TagName.RequestStatusCode.toString(), "NONE").counter().count()).isEqualTo(1);
                assertThat(state.registry.get(CosmosMetricName.REQUEST_SUMMARY_GATEWAY_LATENCY.toString())
                    .tag(TagName.RequestOperationType.toString(), "DocumentCollection/QueryPlan")
                    .timer().totalTime(TimeUnit.MILLISECONDS)).isEqualTo(10);
                assertThat(state.registry.get(CosmosMetricName.REQUEST_DETAILS_GATEWAY_TIMELINE + ".requestSent")
                    .tag(TagName.RequestOperationType.toString(), "DocumentCollection/QueryPlan")
                    .timer().totalTime(TimeUnit.MILLISECONDS)).isEqualTo(1);
                assertThat(state.registry.find(CosmosMetricName.REQUEST_SUMMARY_GATEWAY_REQUESTS.toString())
                    .tag(TagName.RequestOperationType.toString(), "Document/QueryPlan").counters()).isEmpty();
                assertThat(state.registry.find(CosmosMetricName.REQUEST_SUMMARY_GATEWAY_REQUEST_CHARGE.toString())
                    .summaries()).isEmpty();
                for (Meter meter : state.registry.getMeters()) {
                    if (meter.getId().getName().startsWith("cosmos.client.req.gw.")) {
                        assertThat(meter.getId().getTag(SERVICE_ENDPOINT))
                            .isEqualTo(tags == CosmosMetricTagName.DEFAULT ? null : "NONE");
                    }
                }
            }
        }
    }

    @Test(groups = {"unit"}, dataProvider = "gatewayEndpoints")
    public void gatewayMetersUseDestinationHostAndPort(URI endpoint, String expectedEndpoint) throws Exception {
        try (TestState state = new TestState(CosmosMetricTagName.ALL)) {
            Tag capturedTag = state.storeModel.getServiceEndpointMetricTag(endpoint);
            if ("NONE".equals(expectedEndpoint)) {
                assertThat(capturedTag).isNull();
                assertThat(FieldUtils.readField(state.storeModel, "serviceEndpointMetricTags", true))
                    .isEqualTo(Collections.emptyMap());
            } else {
                assertThat(capturedTag).isNotNull();
                assertThat(capturedTag.getValue()).isEqualTo(expectedEndpoint);
            }
            state.recordGateway(endpoint, 200);

            assertThat(state.registry.get(CosmosMetricName.REQUEST_SUMMARY_GATEWAY_REQUESTS.toString())
                .tag(SERVICE_ENDPOINT, expectedEndpoint).counter().count()).isEqualTo(1);
            assertThat(state.registry.get(CosmosMetricName.REQUEST_SUMMARY_GATEWAY_LATENCY.toString())
                .tag(SERVICE_ENDPOINT, expectedEndpoint).timer().count()).isEqualTo(1);
            assertThat(state.registry.get(CosmosMetricName.REQUEST_SUMMARY_GATEWAY_REQUEST_CHARGE.toString())
                .tag(SERVICE_ENDPOINT, expectedEndpoint).summary().totalAmount()).isEqualTo(2.5);

            for (Meter meter : state.registry.getMeters()) {
                if (meter.getId().getName().startsWith("cosmos.client.req.gw.")) {
                    assertThat(meter.getId().getTag(SERVICE_ENDPOINT)).isEqualTo(expectedEndpoint);
                    assertThat(meter.getId().getTag(TagName.ServiceAddress.toString())).isNull();
                    assertThat(meter.getId().getTag(TagName.PartitionId.toString())).isNull();
                    assertThat(meter.getId().getTag(TagName.ReplicaId.toString())).isNull();
                } else if (meter.getId().getName().startsWith("cosmos.client.op.")) {
                    assertThat(meter.getId().getTag(SERVICE_ENDPOINT)).isNull();
                }
            }
        }
    }

    @Test(groups = {"unit"})
    public void resourcePathsDoNotCreateSeparateEndpointSeries() throws Exception {
        try (TestState state = new TestState(CosmosMetricTagName.SERVICE_ENDPOINT)) {
            state.recordGateway(URI.create("https://account.documents.azure.com/dbs/db1?query=first"), 200);
            state.recordGateway(URI.create("https://account.documents.azure.com:443/dbs/db2?query=second"), 200);

            assertThat(state.registry.get(CosmosMetricName.REQUEST_SUMMARY_GATEWAY_REQUESTS.toString())
                .counters()).hasSize(1);
            assertThat(state.registry.get(CosmosMetricName.REQUEST_SUMMARY_GATEWAY_REQUESTS.toString())
                .tag(SERVICE_ENDPOINT, "account.documents.azure.com_443").counter().count()).isEqualTo(2);
        }
    }

    @Test(groups = {"unit"})
    public void requestsReuseTheCachedEndpointTag() throws Exception {
        URI firstUri = URI.create("https://account.documents.azure.com:10250/dbs/db/docs/first");
        URI secondUri = URI.create("https://account.documents.azure.com:10250/dbs/db/docs/second?query=value");
        try (TestState state = new TestState(CosmosMetricTagName.SERVICE_ENDPOINT)) {
            Tag endpointTag = state.storeModel.getServiceEndpointMetricTag(firstUri);
            state.recordGateway(firstUri, 200);
            state.recordGateway(secondUri, 200);

            assertThat(state.storeModel.getServiceEndpointMetricTag(secondUri)).isSameAs(endpointTag);
            Tag emittedTag = state.registry.get(CosmosMetricName.REQUEST_SUMMARY_GATEWAY_REQUESTS.toString())
                .counter().getId().getTags().stream()
                .filter(tag -> SERVICE_ENDPOINT.equals(tag.getKey()))
                .findFirst().orElseThrow(AssertionError::new);
            assertThat(emittedTag).isSameAs(endpointTag);
        }
    }

    @Test(groups = {"unit"})
    public void concurrentRequestsShareOneEndpointTag() throws Exception {
        try (TestState state = new TestState(CosmosMetricTagName.SERVICE_ENDPOINT)) {
            List<Tag> endpointTags = IntStream.range(0, 100).parallel()
                .mapToObj(i -> state.storeModel.getServiceEndpointMetricTag(
                    URI.create("https://account.documents.azure.com:10250/dbs/db/docs/" + i)))
                .collect(Collectors.toList());

            assertThat(endpointTags).hasSize(100);
            assertThat(endpointTags).allSatisfy(tag -> assertThat(tag).isSameAs(endpointTags.get(0)));
            assertThat(endpointTags.get(0).getValue()).isEqualTo("account.documents.azure.com_10250");
        }
    }

    @Test(groups = {"unit"})
    public void endpointTagsAreStoreModelScopedAndClearedOnClose() throws Exception {
        URI requestUri = URI.create("https://account.documents.azure.com:10250/dbs/db/docs/id");
        try (TestState first = new TestState(CosmosMetricTagName.SERVICE_ENDPOINT);
             TestState second = new TestState(CosmosMetricTagName.SERVICE_ENDPOINT)) {
            Tag firstTag = first.storeModel.getServiceEndpointMetricTag(requestUri);
            Tag secondTag = second.storeModel.getServiceEndpointMetricTag(requestUri);
            assertThat(firstTag).isEqualTo(secondTag).isNotSameAs(secondTag);

            first.storeModel.close();
            assertThat(FieldUtils.readField(first.storeModel, "serviceEndpointMetricTags", true))
                .isEqualTo(Collections.emptyMap());
            assertThat(second.storeModel.getServiceEndpointMetricTag(requestUri)).isSameAs(secondTag);
        }
    }

    @Test(groups = {"unit"})
    public void copiedStoreModelsReuseTheSameTags() throws Exception {
        URI requestUri = URI.create("https://account.documents.azure.com:10250/dbs/db/docs/id");
        try (TestState state = new TestState(CosmosMetricTagName.SERVICE_ENDPOINT);
             RxGatewayStoreModel copy = new RxGatewayStoreModel(state.storeModel)) {
            assertThat(copy.getServiceEndpointMetricTag(requestUri))
                .isSameAs(state.storeModel.getServiceEndpointMetricTag(requestUri));
        }
    }

    @Test(groups = {"unit"})
    public void thinClientUsesInheritedEndpointTagCache() throws Exception {
        URI requestUri = URI.create("https://account.documents.azure.com:10250/dbs/db/docs/id");
        try (TestState state = new TestState(CosmosMetricTagName.SERVICE_ENDPOINT);
             ThinClientStoreModel thinClient = new ThinClientStoreModel(
                 mock(DiagnosticsClientContext.class), null, ConsistencyLevel.SESSION, null, null, null, null,
                 state.telemetryConfig)) {
            Tag tag = thinClient.getServiceEndpointMetricTag(requestUri);
            assertThat(tag.getValue()).isEqualTo("account.documents.azure.com_10250");
            assertThat(thinClient.getServiceEndpointMetricTag(
                URI.create("https://account.documents.azure.com:10250/dbs/db/docs/other"))).isSameAs(tag);
        }
    }

    @Test(groups = {"unit"})
    public void failedRequestsRetainTheirDestination() throws Exception {
        try (TestState state = new TestState(CosmosMetricTagName.SERVICE_ENDPOINT)) {
            state.recordGateway(URI.create("https://account-eastus.documents.azure.com/dbs/db"), 503);
            state.recordGateway(URI.create("https://account-westus.documents.azure.com/dbs/db"), 200);

            assertThat(state.registry.get(CosmosMetricName.REQUEST_SUMMARY_GATEWAY_REQUESTS.toString())
                .tag(SERVICE_ENDPOINT, "account-eastus.documents.azure.com_443")
                .tag(TagName.RequestStatusCode.toString(), "503/0").counter().count()).isEqualTo(1);
            assertThat(state.registry.get(CosmosMetricName.REQUEST_SUMMARY_GATEWAY_REQUESTS.toString())
                .tag(SERVICE_ENDPOINT, "account-westus.documents.azure.com_443")
                .tag(TagName.RequestStatusCode.toString(), "200/0").counter().count()).isEqualTo(1);
        }
    }

    @DataProvider(name = "gatewayPartitionKeyRangeSources")
    public Object[][] gatewayPartitionKeyRangeSources() {
        return new Object[][] {
            {200, null, "2", "1", "0", "2"},
            {200, null, null, "1", "0", "1"},
            {200, null, null, null, "0", "0"},
            {200, null, null, null, null, "NONE"},
            {503, "3", "2", "1", "0", "3"},
            {503, null, "2", "1", "0", "2"},
            {503, null, null, "1", "0", "1"},
            {503, null, null, null, "0", "0"},
            {503, " ", " ", " ", "0", "0"},
            {503, null, null, null, null, "NONE"}
        };
    }

    @Test(groups = {"unit"}, dataProvider = "gatewayPartitionKeyRangeSources")
    public void gatewayMetricsUseBestAvailablePartitionKeyRange(
        int statusCode, String exceptionRangeId, String responseRangeId, String requestRangeId,
        String resolvedRangeId, String expectedRangeId) throws Exception {

        try (TestState state = new TestState(CosmosMetricTagName.PARTITION_KEY_RANGE_ID)) {
            RxDocumentServiceRequest request = RxDocumentServiceRequest.create(
                mock(DiagnosticsClientContext.class), OperationType.Read, ResourceType.Document);
            if (requestRangeId != null) {
                request.getHeaders().put(HttpConstants.HttpHeaders.PARTITION_KEY_RANGE_ID, requestRangeId);
            }
            if (resolvedRangeId != null) {
                request.requestContext.resolvedPartitionKeyRange = new PartitionKeyRange(resolvedRangeId, "", "FF");
            }
            Map<String, String> responseHeaders = new HashMap<>();
            if (responseRangeId != null) {
                responseHeaders.put(HttpConstants.HttpHeaders.PARTITION_KEY_RANGE_ID, responseRangeId);
            }

            StoreResponseDiagnostics diagnostics;
            if (statusCode >= 400) {
                CosmosException exception = new CosmosException(statusCode, "test failure", responseHeaders, null);
                BridgeInternal.setPartitionKeyRangeId(exception, exceptionRangeId);
                diagnostics = StoreResponseDiagnostics.createStoreResponseDiagnostics(exception, request);
            } else {
                StoreResponse response = new StoreResponse("https://account.documents.azure.com", statusCode,
                    responseHeaders, null, 0);
                diagnostics = StoreResponseDiagnostics.createStoreResponseDiagnostics(response, request);
            }

            state.recordGateway(diagnostics);

            assertThat(state.registry.get(CosmosMetricName.REQUEST_SUMMARY_GATEWAY_REQUESTS.toString())
                .tag(TagName.PartitionKeyRangeId.toString(), expectedRangeId)
                .counter().count()).isEqualTo(1);
            assertThat(request.getHeaders().get(HttpConstants.HttpHeaders.PARTITION_KEY_RANGE_ID))
                .isEqualTo(requestRangeId);
        }
    }

    @Test(groups = {"unit"})
    public void injectedGatewayFailuresSnapshotPartitionKeyRangeAcrossRetries() throws Exception {
        try (TestState state = new TestState(CosmosMetricTagName.PARTITION_KEY_RANGE_ID)) {
            RxDocumentServiceRequest request = RxDocumentServiceRequest.create(
                mock(DiagnosticsClientContext.class), OperationType.Read, ResourceType.Document);
            FaultInjectionServerErrorResultInternal result = new FaultInjectionServerErrorResultInternal(
                FaultInjectionServerErrorType.INTERNAL_SERVER_ERROR, null, null, true, 1.0);
            request.requestContext.resolvedPartitionKeyRange = new PartitionKeyRange("0", "", "FF");
            StoreResponseDiagnostics first = StoreResponseDiagnostics.createStoreResponseDiagnostics(
                result.getInjectedServerError(request), request);

            request.requestContext.resolvedPartitionKeyRange =
                new PartitionKeyRange("1", "", "FF", Collections.singletonList("0"));
            StoreResponseDiagnostics retried = StoreResponseDiagnostics.createStoreResponseDiagnostics(
                result.getInjectedServerError(request), request);

            request.requestContext.resolvedPartitionKeyRange = null;
            StoreResponseDiagnostics unresolved = StoreResponseDiagnostics.createStoreResponseDiagnostics(
                result.getInjectedServerError(request), request);

            state.recordGateway(first);
            state.recordGateway(retried);
            state.recordGateway(unresolved);

            assertThat(state.registry.get(CosmosMetricName.REQUEST_SUMMARY_GATEWAY_REQUESTS.toString())
                .counters()).hasSize(3);
            for (String rangeId : new String[] {"0", "1", "NONE"}) {
                assertThat(state.registry.get(CosmosMetricName.REQUEST_SUMMARY_GATEWAY_REQUESTS.toString())
                    .tag(TagName.PartitionKeyRangeId.toString(), rangeId).counter().count()).isEqualTo(1);
            }
        }
    }

    @Test(groups = {"unit"})
    public void endpointTagIsDisabledByDefault() throws Exception {
        try (TestState state = new TestState(CosmosMetricTagName.DEFAULT)) {
            state.recordGateway(URI.create("https://account.documents.azure.com/"), 200);

            assertThat(state.registry.get(CosmosMetricName.REQUEST_SUMMARY_GATEWAY_REQUESTS.toString())
                .counter().count()).isEqualTo(1);
            for (Meter meter : state.registry.getMeters()) {
                assertThat(meter.getId().getTag(SERVICE_ENDPOINT)).isNull();
            }
            assertThat(FieldUtils.readField(state.storeModel, "serviceEndpointMetricTags", true))
                .isEqualTo(Collections.emptyMap());
        }
    }

    @Test(groups = {"unit"})
    public void globallyDisabledMetricsDoNotPopulateTheStoreCache() throws Exception {
        try (TestState state = new TestState(CosmosMetricTagName.SERVICE_ENDPOINT)) {
            state.telemetryConfig.metricsOptions(
                new CosmosMicrometerMetricsOptions().configureDefaultTagNames(CosmosMetricTagName.SERVICE_ENDPOINT)
                    .setEnabled(false));
            assertThat(state.storeModel.getServiceEndpointMetricTag(
                URI.create("https://account.documents.azure.com:10250/dbs/db"))).isNull();
            assertThat(FieldUtils.readField(state.storeModel, "serviceEndpointMetricTags", true))
                .isEqualTo(Collections.emptyMap());
        }
    }

    @Test(groups = {"unit"})
    public void endpointTagCanBeSuppressedPerMeter() throws Exception {
        try (TestState state = new TestState(CosmosMetricTagName.SERVICE_ENDPOINT)) {
            state.options.configureMeter(CosmosMetricName.REQUEST_SUMMARY_GATEWAY_LATENCY,
                new CosmosMicrometerMeterOptions().suppressTagNames(CosmosMetricTagName.SERVICE_ENDPOINT));
            state.recordGateway(URI.create("https://account.documents.azure.com/"), 200);

            assertThat(state.registry.get(CosmosMetricName.REQUEST_SUMMARY_GATEWAY_LATENCY.toString())
                .timer().getId().getTag(SERVICE_ENDPOINT)).isNull();
            assertThat(state.registry.get(CosmosMetricName.REQUEST_SUMMARY_GATEWAY_REQUESTS.toString())
                .counter().getId().getTag(SERVICE_ENDPOINT)).isEqualTo("account.documents.azure.com_443");
        }
    }

    @Test(groups = {"unit"})
    public void directRequestEndpointFormatIsUnchanged() throws Exception {
        try (TestState state = new TestState(CosmosMetricTagName.SERVICE_ENDPOINT)) {
            CosmosDiagnostics diagnostics = new CosmosDiagnostics(mock(DiagnosticsClientContext.class));
            StoreResponseDiagnostics response = mock(StoreResponseDiagnostics.class);
            doReturn(200).when(response).getStatusCode();
            StoreResultDiagnostics result = mock(StoreResultDiagnostics.class);
            doReturn(response).when(result).getStoreResponseDiagnostics();
            doReturn("replica.documents.azure.com_14050").when(result).getStorePhysicalAddressEscapedAuthority();
            ClientSideRequestStatistics.StoreResponseStatistics statistics =
                mock(ClientSideRequestStatistics.StoreResponseStatistics.class);
            doReturn(result).when(statistics).getStoreResult();
            doReturn(ResourceType.Document).when(statistics).getRequestResourceType();
            doReturn(OperationType.Read).when(statistics).getRequestOperationType();
            diagnostics.clientSideRequestStatistics().getResponseStatisticsList().add(statistics);

            state.record(diagnostics, 200);

            assertThat(state.registry.get(CosmosMetricName.REQUEST_SUMMARY_DIRECT_REQUESTS.toString())
                .tag(SERVICE_ENDPOINT, "replica.documents.azure.com_14050").counter().count()).isEqualTo(1);
        }
    }

    @Test(groups = {"unit"})
    public void successfulResponseReusesCapturedUriWithoutParsingEndpointText() throws Exception {
        try (TestState state = new TestState(CosmosMetricTagName.SERVICE_ENDPOINT)) {
            URI requestUri = URI.create("https://account.documents.azure.com:10250/dbs/db/docs/id");
            Tag endpointTag = state.storeModel.getServiceEndpointMetricTag(requestUri);
            StoreResponse response = new StoreResponse("not a URI", 200,
                Collections.singletonMap(HttpConstants.HttpHeaders.REQUEST_CHARGE, "2.5"), null, 0);
            response.setRequestUri(requestUri);
            response.setServiceEndpointMetricTag(endpointTag);
            StoreResponse remappedResponse = response.withRemappedStatusCode(200, 0);
            assertThat(remappedResponse.getRequestUri()).isSameAs(requestUri);
            assertThat(remappedResponse.getServiceEndpointMetricTag()).isSameAs(endpointTag);

            RxDocumentServiceRequest request = RxDocumentServiceRequest.create(
                mock(DiagnosticsClientContext.class), OperationType.Read, ResourceType.Document);
            StoreResponseDiagnostics diagnostics = StoreResponseDiagnostics.createStoreResponseDiagnostics(
                remappedResponse, request);
            assertThat(diagnostics.getRequestUri()).isSameAs(requestUri);
            assertThat(diagnostics.getEndpoint()).isEqualTo("not a URI");
            assertThat(diagnostics.getServiceEndpointMetricTag()).isSameAs(endpointTag);
            assertThat(new ObjectMapper().valueToTree(diagnostics).has("requestUri")).isFalse();
            assertThat(new ObjectMapper().valueToTree(diagnostics).has("serviceEndpointMetricTag")).isFalse();

            state.storeModel.close();
            ClientSideRequestStatistics.GatewayStatistics statistics = state.recordGateway(diagnostics);
            assertThat(statistics.getRequestUri()).isSameAs(requestUri);
            assertThat(statistics.getServiceEndpointMetricTag()).isSameAs(endpointTag);
            assertThat(new ObjectMapper().valueToTree(statistics).has("requestUri")).isFalse();
            assertThat(new ObjectMapper().valueToTree(statistics).has("serviceEndpointMetricTag")).isFalse();
            assertThat(state.registry.get(CosmosMetricName.REQUEST_SUMMARY_GATEWAY_REQUESTS.toString())
                .tag(SERVICE_ENDPOINT, "account.documents.azure.com_10250").counter().count()).isEqualTo(1);
        }
    }

    @Test(groups = {"unit"})
    public void failedResponsesSnapshotTheExistingExceptionUri() throws Exception {
        try (TestState state = new TestState(CosmosMetricTagName.SERVICE_ENDPOINT)) {
            RxDocumentServiceRequest request = RxDocumentServiceRequest.create(
                mock(DiagnosticsClientContext.class), OperationType.Read, ResourceType.Document);
            CosmosException exception = new CosmosException(503, "test failure");
            Uri firstUri = new Uri("https://account-eastus.documents.azure.com:10250/dbs/db/docs/id");
            Tag firstTag = state.storeModel.getServiceEndpointMetricTag(firstUri.getURI());
            ImplementationBridgeHelpers.CosmosExceptionHelper.getCosmosExceptionAccessor()
                .setRequestUri(exception, firstUri);
            StoreResponseDiagnostics firstDiagnostics = StoreResponseDiagnostics.createStoreResponseDiagnostics(
                exception, request, firstTag);

            Uri secondUri = new Uri("https://account-westus.documents.azure.com/dbs/db/docs/id");
            Tag secondTag = state.storeModel.getServiceEndpointMetricTag(secondUri.getURI());
            ImplementationBridgeHelpers.CosmosExceptionHelper.getCosmosExceptionAccessor()
                .setRequestUri(exception, secondUri);
            StoreResponseDiagnostics secondDiagnostics = StoreResponseDiagnostics.createStoreResponseDiagnostics(
                exception, request, secondTag);

            ClientSideRequestStatistics.GatewayStatistics first = state.recordGateway(firstDiagnostics);
            ClientSideRequestStatistics.GatewayStatistics second = state.recordGateway(secondDiagnostics);
            assertThat(first.getRequestUri()).isSameAs(firstUri.getURI());
            assertThat(second.getRequestUri()).isSameAs(secondUri.getURI());
            assertThat(first.getServiceEndpointMetricTag()).isSameAs(firstTag);
            assertThat(second.getServiceEndpointMetricTag()).isSameAs(secondTag);
            assertThat(state.registry.get(CosmosMetricName.REQUEST_SUMMARY_GATEWAY_REQUESTS.toString())
                .tag(SERVICE_ENDPOINT, "account-eastus.documents.azure.com_10250").counter().count()).isEqualTo(1);
            assertThat(state.registry.get(CosmosMetricName.REQUEST_SUMMARY_GATEWAY_REQUESTS.toString())
                .tag(SERVICE_ENDPOINT, "account-westus.documents.azure.com_443").counter().count()).isEqualTo(1);
        }
    }

    @Test(groups = {"unit"})
    public void missingCapturedUriDoesNotTriggerEndpointTextParsing() throws Exception {
        StoreResponse response = new StoreResponse("https://account.documents.azure.com:443/dbs/db", 200,
            Collections.singletonMap(HttpConstants.HttpHeaders.REQUEST_CHARGE, "2.5"), null, 0);
        RxDocumentServiceRequest request = RxDocumentServiceRequest.create(
            mock(DiagnosticsClientContext.class), OperationType.Read, ResourceType.Document);
        StoreResponseDiagnostics diagnostics = StoreResponseDiagnostics.createStoreResponseDiagnostics(
            response, request);

        try (TestState state = new TestState(CosmosMetricTagName.SERVICE_ENDPOINT)) {
            assertThat(state.recordGateway(diagnostics).getRequestUri()).isNull();
            assertThat(state.registry.get(CosmosMetricName.REQUEST_SUMMARY_GATEWAY_REQUESTS.toString())
                .tag(SERVICE_ENDPOINT, "NONE").counter().count()).isEqualTo(1);
        }
    }

    @Test(groups = {"unit"})
    public void gatewayV2MetricNameFromStringIsCaseInsensitiveAndSystemCategory() {
        assertThat(CosmosMetricName.GATEWAY_V2_ENABLED.toString()).isEqualTo("cosmos.client.gw.v2.enabled");
        assertThat(CosmosMetricName.GATEWAY_V2_ENABLED.getCategory()).isSameAs(CosmosMetricCategory.SYSTEM);
        assertThat(CosmosMetricName.fromString("cosmos.client.gw.v2.enabled"))
            .isSameAs(CosmosMetricName.GATEWAY_V2_ENABLED);
        assertThat(CosmosMetricName.fromString(
            CosmosMetricName.GATEWAY_V2_ENABLED.toString().toUpperCase(Locale.ROOT)))
            .isSameAs(CosmosMetricName.GATEWAY_V2_ENABLED);
    }

    @DataProvider(name = "gatewayV2DecisionTable")
    public Object[][] gatewayV2DecisionTable() {
        return new Object[][] {
            // mode, http2, thinClientProp, hasLocations, probe, authMode, expectedGauge
            {ConnectionMode.GATEWAY, true, "true", true, null, "masterKey", 1.0d},
            {ConnectionMode.GATEWAY, true, "true", false, Boolean.TRUE, "masterKey", 0.0d},
            {ConnectionMode.GATEWAY, false, "true", true, Boolean.TRUE, "masterKey", 0.0d},
            {ConnectionMode.GATEWAY, true, "false", true, Boolean.TRUE, "masterKey", 0.0d},
            {ConnectionMode.GATEWAY, true, "true", true, Boolean.TRUE, "resourceToken", 0.0d},
            {ConnectionMode.GATEWAY, true, "true", true, Boolean.TRUE, "permissionFeed", 0.0d},
            {ConnectionMode.DIRECT, true, "true", true, Boolean.TRUE, "masterKey", 0.0d}
        };
    }

    @Test(groups = {"unit"}, dataProvider = "gatewayV2DecisionTable")
    public void gatewayV2GaugeReflectsClientDecisionTableWithZeroRequests(
        ConnectionMode mode,
        boolean http2Enabled,
        String thinClientProp,
        boolean hasLocations,
        Boolean probeDecision,
        String authMode,
        double expectedValue) throws Exception {

        String meterName = CosmosMetricName.GATEWAY_V2_ENABLED.toString();
        String corrKey = TagName.ClientCorrelationId.toString();
        withThinClientEnabledProperty(thinClientProp, () -> {
            SimpleMeterRegistry registry = new SimpleMeterRegistry();
            CosmosClientTelemetryConfig config = new CosmosClientTelemetryConfig()
                .metricsOptions(new CosmosMicrometerMetricsOptions().meterRegistry(registry).setEnabled(true));
            GlobalEndpointManager gem = mock(GlobalEndpointManager.class);
            when(gem.hasThinClientReadLocations()).thenReturn(hasLocations);
            when(gem.getProxyProbeDecision()).thenReturn(probeDecision);

            RxDocumentClientImpl rxClient = createUnitRxClient(mode, http2Enabled, authMode, config, gem);
            Tag tag = Tag.of(corrKey, ClientTelemetryMetrics.escape("client #1/" + authMode));
            try (GatewayVersionMetrics metrics = GatewayVersionMetrics.create(
                registry, tag, config, rxClient::isGatewayV2Active)) {

                assertThat(metrics).isNotNull();
                Gauge gauge = registry.get(meterName).tag(corrKey, tag.getValue()).gauge();
                assertThat(gauge.getId().getTags()).containsExactly(tag);
                assertThat(gauge.value()).isEqualTo(expectedValue);
            } finally {
                rxClient.close();
                registry.close();
            }
            assertThat(registry.find(meterName).gauges()).isEmpty();
        });
    }

    @Test(groups = {"unit"})
    public void closingClientRemovesOnlyItsGatewayV2GaugeFromSharedRegistry() throws Exception {
        String meterName = CosmosMetricName.GATEWAY_V2_ENABLED.toString();
        String corrKey = TagName.ClientCorrelationId.toString();
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        try {
            CosmosClientTelemetryConfig config = new CosmosClientTelemetryConfig()
                .metricsOptions(new CosmosMicrometerMetricsOptions().meterRegistry(registry).setEnabled(true));
            RxDocumentClientImpl remaining = createUnitRxClient(
                ConnectionMode.DIRECT, false, "masterKey", config, mock(GlobalEndpointManager.class));
            try {
                remaining.setGatewayVersionMetrics(GatewayVersionMetrics.create(
                    registry, Tag.of(corrKey, "remaining"), config, remaining::isGatewayV2Active));
                RxDocumentClientImpl first = createUnitRxClient(
                    ConnectionMode.GATEWAY, false, "masterKey", config, mock(GlobalEndpointManager.class));
                try {
                    first.setGatewayVersionMetrics(GatewayVersionMetrics.create(
                        registry, Tag.of(corrKey, "first"), config, first::isGatewayV2Active));
                    assertThat(registry.find(meterName).gauges()).hasSize(2);
                } finally {
                    first.close();
                }

                assertThat(registry.find(meterName).tag(corrKey, "first").gauge()).isNull();
                assertThat(registry.get(meterName).tag(corrKey, "remaining").gauge().value()).isEqualTo(0.0d);
            } finally {
                remaining.close();
            }
            assertThat(registry.find(meterName).gauges()).isEmpty();
        } finally {
            registry.close();
        }
    }

    @Test(groups = {"unit"})
    public void gatewayV2GaugeReflectsDynamicAutoProbeAndLocationTransitions() throws Exception {
        String meterName = CosmosMetricName.GATEWAY_V2_ENABLED.toString();
        String corrKey = TagName.ClientCorrelationId.toString();
        withThinClientEnabledProperty(null, () -> {
            SimpleMeterRegistry registry = new SimpleMeterRegistry();
            CosmosClientTelemetryConfig config = new CosmosClientTelemetryConfig()
                .metricsOptions(new CosmosMicrometerMetricsOptions().meterRegistry(registry).setEnabled(true));
            AtomicBoolean hasLocations = new AtomicBoolean(true);
            AtomicReference<Boolean> probeDecision = new AtomicReference<>(null);
            RxDocumentClientImpl rxClient = null;
            try {
                java.util.function.BooleanSupplier activeSupplier;
                if (Configs.isThinClientEnabled() == null) {
                    GlobalEndpointManager gem = mock(GlobalEndpointManager.class);
                    when(gem.hasThinClientReadLocations()).thenAnswer(ignored -> hasLocations.get());
                    when(gem.getProxyProbeDecision()).thenAnswer(ignored -> probeDecision.get());
                    rxClient = createUnitRxClient(ConnectionMode.GATEWAY, true, "masterKey", config, gem);
                    activeSupplier = rxClient::isGatewayV2Active;
                } else {
                    activeSupplier = () -> ThinClientConnectivityConfig.isThinClientActiveForClient(
                        true, hasLocations.get(), null, probeDecision.get());
                }

                try (GatewayVersionMetrics metrics = GatewayVersionMetrics.create(
                    registry, Tag.of(corrKey, "auto-probe"), config, activeSupplier)) {

                    assertThat(metrics).isNotNull();
                    Gauge gauge = registry.get(meterName).tag(corrKey, "auto-probe").gauge();
                    assertThat(gauge.value()).isEqualTo(0.0d); // probe = null
                    probeDecision.set(Boolean.FALSE);
                    assertThat(gauge.value()).isEqualTo(0.0d); // probe = FALSE
                    probeDecision.set(Boolean.TRUE);
                    assertThat(gauge.value()).isEqualTo(1.0d); // probe = TRUE
                    hasLocations.set(false);
                    assertThat(gauge.value()).isEqualTo(0.0d); // thin-client locations dropped
                    hasLocations.set(true);
                    assertThat(gauge.value()).isEqualTo(1.0d);
                    probeDecision.set(Boolean.FALSE);
                    assertThat(gauge.value()).isEqualTo(0.0d); // probe reverted to FALSE
                }
            } finally {
                if (rxClient != null) {
                    rxClient.close();
                }
                registry.close();
            }
        });
    }

    @Test(groups = {"unit"})
    public void gatewayV2GaugeSupportsOptOutDuplicateProtectionAndRegistryIsolation() throws Exception {
        String meterName = CosmosMetricName.GATEWAY_V2_ENABLED.toString();
        String corrKey = TagName.ClientCorrelationId.toString();
        SimpleMeterRegistry registry1 = new SimpleMeterRegistry();
        SimpleMeterRegistry registry2 = new SimpleMeterRegistry();
        try {
            // Per-meter opt-out
            CosmosClientTelemetryConfig disabledMeterConfig = new CosmosClientTelemetryConfig()
                .metricsOptions(new CosmosMicrometerMetricsOptions().meterRegistry(registry1).setEnabled(true)
                    .configureMeter(CosmosMetricName.GATEWAY_V2_ENABLED,
                        new CosmosMicrometerMeterOptions().setEnabled(false)));
            assertThat(GatewayVersionMetrics.create(
                registry1, Tag.of(corrKey, "opt-out"), disabledMeterConfig, () -> true)).isNull();
            assertThat(registry1.find(meterName).gauges()).isEmpty();

            // Excluding MetricCategory.System
            CosmosMicrometerMetricsOptions noSystemOptions = new CosmosMicrometerMetricsOptions()
                .meterRegistry(registry1).setEnabled(true);
            FieldUtils.writeField(noSystemOptions, "metricCategories",
                EnumSet.of(MetricCategory.OperationSummary), true);
            assertThat(GatewayVersionMetrics.create(
                registry1, Tag.of(corrKey, "no-system"),
                new CosmosClientTelemetryConfig().metricsOptions(noSystemOptions), () -> true)).isNull();
            assertThat(registry1.find(meterName).gauges()).isEmpty();

            // Whole-client metrics disabled
            CosmosClientTelemetryConfig allDisabledConfig = new CosmosClientTelemetryConfig()
                .metricsOptions(new CosmosMicrometerMetricsOptions().meterRegistry(registry1).setEnabled(false));
            assertThat(GatewayVersionMetrics.create(
                registry1, Tag.of(corrKey, "all-disabled"), allDisabledConfig, () -> true)).isNull();
            assertThat(registry1.find(meterName).gauges()).isEmpty();

            // Duplicate ClientCorrelationId on shared registry protects live owner + separate registries stay isolated
            CosmosMicrometerMetricsOptions liveOptions1 = new CosmosMicrometerMetricsOptions()
                .meterRegistry(registry1).setEnabled(true);
            CosmosClientTelemetryConfig config1 = new CosmosClientTelemetryConfig().metricsOptions(liveOptions1);
            CosmosClientTelemetryConfig config2 = new CosmosClientTelemetryConfig()
                .metricsOptions(new CosmosMicrometerMetricsOptions().meterRegistry(registry2).setEnabled(true));
            Tag sameTag = Tag.of(corrKey, "shared-id");

            GatewayVersionMetrics owner1 = GatewayVersionMetrics.create(registry1, sameTag, config1, () -> true);
            GatewayVersionMetrics duplicate = GatewayVersionMetrics.create(registry1, sameTag, config1, () -> false);
            GatewayVersionMetrics otherRegistryOwner = GatewayVersionMetrics.create(registry2, sameTag, config2, () -> false);
            try {
                assertThat(owner1).isNotNull();
                assertThat(duplicate).isNull();
                assertThat(otherRegistryOwner).isNotNull();
                assertThat(registry1.find(meterName).gauges()).hasSize(1);
                assertThat(registry1.get(meterName).tag(corrKey, "shared-id").gauge().value()).isEqualTo(1.0d);
                assertThat(registry2.get(meterName).tag(corrKey, "shared-id").gauge().value()).isEqualTo(0.0d);

                // Runtime opt-out stops emitting 1.0/0.0.
                liveOptions1.configureMeter(CosmosMetricName.GATEWAY_V2_ENABLED,
                    new CosmosMicrometerMeterOptions().setEnabled(false));
                assertThat(registry1.get(meterName).tag(corrKey, "shared-id").gauge().value()).isNaN();

                // Closing owner1 leaves registry2 completely unaffected.
                owner1.close();
                owner1.close();
                assertThat(registry1.find(meterName).gauges()).isEmpty();
                assertThat(registry2.get(meterName).tag(corrKey, "shared-id").gauge().value()).isEqualTo(0.0d);
            } finally {
                if (owner1 != null) {
                    owner1.close();
                }
                if (otherRegistryOwner != null) {
                    otherRegistryOwner.close();
                }
            }
            assertThat(registry2.find(meterName).gauges()).isEmpty();
        } finally {
            registry1.close();
            registry2.close();
        }
    }

    @Test(groups = {"unit"})
    public void gatewayV2GaugeIsBestEffortOnRegisterScrapeAndCloseFailures() {
        String meterName = CosmosMetricName.GATEWAY_V2_ENABLED.toString();
        String corrKey = TagName.ClientCorrelationId.toString();
        Tag tag = Tag.of(corrKey, "resilient-client");

        assertThat(GatewayVersionMetrics.create(null, null, null, null)).isNull();

        // Throwing registry on register and remove
        AtomicBoolean failRegister = new AtomicBoolean(true);
        AtomicBoolean failRemove = new AtomicBoolean(false);
        SimpleMeterRegistry flakyRegistry = new SimpleMeterRegistry(SimpleConfig.DEFAULT, Clock.SYSTEM) {
            @Override
            protected <T> Gauge newGauge(Meter.Id id, T obj, java.util.function.ToDoubleFunction<T> valueFunction) {
                if (failRegister.get()) {
                    throw new IllegalStateException("simulated register failure");
                }
                return super.newGauge(id, obj, valueFunction);
            }

            @Override
            public Meter remove(Meter.Id mappedId) {
                if (failRemove.get()) {
                    throw new RuntimeException("simulated remove failure");
                }
                return super.remove(mappedId);
            }
        };
        CosmosClientTelemetryConfig config = new CosmosClientTelemetryConfig()
            .metricsOptions(new CosmosMicrometerMetricsOptions().meterRegistry(flakyRegistry).setEnabled(true));
        try {
            assertThat(GatewayVersionMetrics.create(flakyRegistry, tag, config, () -> true)).isNull();
            assertThat(flakyRegistry.find(meterName).gauges()).isEmpty();

            // Throwing supplier during scrape returns NaN and recovers cleanly; throwing remove on close never throws.
            failRegister.set(false);
            AtomicInteger calls = new AtomicInteger(0);
            GatewayVersionMetrics first = GatewayVersionMetrics.create(flakyRegistry, tag, config, () -> {
                if (calls.incrementAndGet() <= 2) {
                    throw new RuntimeException("simulated scrape failure");
                }
                return true;
            });
            assertThat(first).isNotNull();
            Gauge gauge = flakyRegistry.get(meterName).tag(corrKey, "resilient-client").gauge();
            assertThat(gauge.value()).isNaN();
            assertThat(gauge.value()).isNaN();
            assertThat(gauge.value()).isEqualTo(1.0d);

            failRemove.set(true);
            assertThatCode(first::close).doesNotThrowAnyException();

            // Closed gauge evaluates to NaN, so subsequent registration replaces it once remove succeeds.
            failRemove.set(false);
            try (GatewayVersionMetrics second = GatewayVersionMetrics.create(flakyRegistry, tag, config, () -> false)) {
                assertThat(second).isNotNull();
                assertThat(flakyRegistry.get(meterName).tag(corrKey, "resilient-client").gauge().value())
                    .isEqualTo(0.0d);
            }
        } finally {
            flakyRegistry.close();
        }
    }

    @Test(groups = {"unit"})
    public void gatewayV2GaugeAllowsGcWithoutCloseAndReplacesOrphanedGauge() throws Exception {
        String meterName = CosmosMetricName.GATEWAY_V2_ENABLED.toString();
        String corrKey = TagName.ClientCorrelationId.toString();
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        CosmosClientTelemetryConfig config = new CosmosClientTelemetryConfig()
            .metricsOptions(new CosmosMicrometerMetricsOptions().meterRegistry(registry).setEnabled(true));
        Tag sharedTag = Tag.of(corrKey, "abandoned-gw-client");
        try {
            WeakReference<?>[] abandonedRefs = registerAbandonedGatewayVersionMetrics(registry, sharedTag, config);
            assertGarbageCollected(abandonedRefs[0], "GatewayVersionMetrics");
            assertGarbageCollected(abandonedRefs[1], "captured client state");
            assertThat(registry.get(meterName).tag(corrKey, "abandoned-gw-client").gauge().value()).isNaN();

            AtomicBoolean active = new AtomicBoolean(false);
            try (GatewayVersionMetrics replacement = GatewayVersionMetrics.create(
                registry, sharedTag, config, active::get)) {
                assertThat(replacement).isNotNull();
                assertThat(registry.find(meterName).gauges()).hasSize(1);
                Gauge replacementGauge = registry.get(meterName).tag(corrKey, "abandoned-gw-client").gauge();
                assertThat(replacementGauge.value()).isEqualTo(0.0d);
                active.set(true);
                assertThat(replacementGauge.value()).isEqualTo(1.0d);
            }
            assertThat(registry.find(meterName).gauges()).isEmpty();
        } finally {
            registry.close();
        }

        // Discarded MeterRegistry without close() is also GC-eligible (no static registry retention).
        WeakReference<?>[] tempRegistryRefs = registerGatewayVersionMetricsOnTemporaryRegistry();
        assertGarbageCollected(tempRegistryRefs[0], "discarded MeterRegistry");
        assertGarbageCollected(tempRegistryRefs[1], "GatewayVersionMetrics on discarded registry");
    }

    private static RxDocumentClientImpl createUnitRxClient(
        ConnectionMode mode,
        boolean http2Enabled,
        String authMode,
        CosmosClientTelemetryConfig telemetryConfig,
        GlobalEndpointManager mockGem) throws Exception {

        ConnectionPolicy policy;
        if (mode == ConnectionMode.DIRECT) {
            policy = new ConnectionPolicy(DirectConnectionConfig.getDefaultConfig());
        } else {
            GatewayConnectionConfig gwConfig = new GatewayConnectionConfig();
            gwConfig.getHttp2ConnectionConfig().setEnabled(http2Enabled);
            policy = new ConnectionPolicy(gwConfig);
        }

        String masterOrResourceToken = null;
        List<Permission> permissionFeed = null;
        if ("masterKey".equals(authMode)) {
            masterOrResourceToken =
                "C2y6yDjf5/R+ob0N8A7Cgv30VRDJIWEHLM+4QDU5DE2nQ9nDuVTqobD4b8mGGyPMbIZnqyMsEcaGQy67XIw/Jw==";
        } else if ("resourceToken".equals(authMode)) {
            masterOrResourceToken = "type=resource&ver=1&sig=testSignature";
        } else if ("permissionFeed".equals(authMode)) {
            Permission permission = new Permission();
            permission.setResourceLink("dbs/testDb/colls/testColl");
            permission.set(Constants.Properties.TOKEN, "type=resource&ver=1&sig=testSignature");
            permissionFeed = Collections.singletonList(permission);
        }

        RxDocumentClientImpl client = new RxDocumentClientImpl(
            URI.create("https://testaccount.documents.azure.com:443/"),
            masterOrResourceToken,
            permissionFeed,
            policy,
            ConsistencyLevel.SESSION,
            null,
            new Configs(),
            null,
            null,
            null,
            false,
            false,
            false,
            null,
            null,
            telemetryConfig,
            "test-client",
            null,
            null,
            null,
            CosmosItemSerializer.DEFAULT_SERIALIZER,
            false,
            null,
            false,
            null);
        FieldUtils.writeField(client, "globalEndpointManager", mockGem, true);
        return client;
    }

    private static void withThinClientEnabledProperty(String value, ThrowingRunnable action) throws Exception {
        String previous = System.getProperty("COSMOS.THINCLIENT_ENABLED");
        try {
            if (value == null) {
                System.clearProperty("COSMOS.THINCLIENT_ENABLED");
            } else {
                System.setProperty("COSMOS.THINCLIENT_ENABLED", value);
            }
            action.run();
        } finally {
            if (previous == null) {
                System.clearProperty("COSMOS.THINCLIENT_ENABLED");
            } else {
                System.setProperty("COSMOS.THINCLIENT_ENABLED", previous);
            }
        }
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Exception;
    }

    private static WeakReference<?>[] registerAbandonedGatewayVersionMetrics(
        MeterRegistry registry,
        Tag tag,
        CosmosClientTelemetryConfig config) {

        Object simulatedClientState = new Object();
        AtomicBoolean state = new AtomicBoolean(true);
        GatewayVersionMetrics abandoned = GatewayVersionMetrics.create(
            registry, tag, config, () -> simulatedClientState.hashCode() != 0 && state.get());
        assertThat(abandoned).isNotNull();
        assertThat(registry.get(CosmosMetricName.GATEWAY_V2_ENABLED.toString())
            .tag(tag.getKey(), tag.getValue()).gauge().value()).isEqualTo(1.0d);
        return new WeakReference<?>[] {
            new WeakReference<>(abandoned),
            new WeakReference<>(simulatedClientState)
        };
    }

    private static WeakReference<?>[] registerGatewayVersionMetricsOnTemporaryRegistry() {
        SimpleMeterRegistry temporaryRegistry = new SimpleMeterRegistry();
        CosmosClientTelemetryConfig config = new CosmosClientTelemetryConfig()
            .metricsOptions(new CosmosMicrometerMetricsOptions().meterRegistry(temporaryRegistry).setEnabled(true));
        GatewayVersionMetrics metrics = GatewayVersionMetrics.create(
            temporaryRegistry,
            Tag.of(TagName.ClientCorrelationId.toString(), "temp-reg-client"),
            config,
            () -> true);
        assertThat(metrics).isNotNull();
        assertThat(temporaryRegistry.get(CosmosMetricName.GATEWAY_V2_ENABLED.toString())
            .tag(TagName.ClientCorrelationId.toString(), "temp-reg-client").gauge().value()).isEqualTo(1.0d);
        return new WeakReference<?>[] {
            new WeakReference<>(temporaryRegistry),
            new WeakReference<>(metrics)
        };
    }

    private static void assertGarbageCollected(WeakReference<?> ref, String description) throws InterruptedException {
        for (int i = 0; i < 60 && ref.get() != null; i++) {
            System.gc();
            byte[] allocation = new byte[256 * 1024];
            if (allocation.length == 0) {
                throw new AssertionError("unreachable");
            }
            Thread.sleep(50);
        }
        assertThat(ref.get())
            .as("Expected %s to be eligible for GC without close()", description)
            .isNull();
    }

    private static final class TestState implements AutoCloseable {
        private final SimpleMeterRegistry registry = new SimpleMeterRegistry();
        private final CosmosMicrometerMetricsOptions options;
        private final CosmosAsyncClient client = mock(CosmosAsyncClient.class);
        private final RxGatewayStoreModel storeModel;
        private final CosmosClientTelemetryConfig telemetryConfig;

        private TestState(CosmosMetricTagName tags) throws IllegalAccessException {
            this.options = new CosmosMicrometerMetricsOptions()
                .meterRegistry(this.registry)
                .configureDefaultTagNames(tags)
                .enableHistogramsByDefault(false)
                .configureDefaultPercentiles()
                .applyDiagnosticThresholdsForTransportLevelMeters(false);
            this.options.setEnabled(true);
            this.telemetryConfig = new CosmosClientTelemetryConfig().metricsOptions(this.options);
            this.storeModel = new RxGatewayStoreModel(
                mock(DiagnosticsClientContext.class), null, ConsistencyLevel.SESSION, QueryCompatibilityMode.Default,
                null, mock(GlobalEndpointManager.class), null, null, null, this.telemetryConfig);
            FieldUtils.writeField(this.client, "clientTelemetryConfig",
                this.telemetryConfig, true);
            FieldUtils.writeField(this.client, "clientMetricRegistrySnapshot", this.registry, true);
            doReturn("account").when(this.client).getAccountTagValue();
            doReturn(Tag.of(TagName.ClientCorrelationId.toString(), "gateway-endpoint-metrics"))
                .when(this.client).getClientCorrelationTag();
            ClientTelemetryMetrics.add(this.registry, null, null);
        }

        private void recordGateway(URI requestUri, int statusCode) {
            StoreResponseDiagnostics response = mock(StoreResponseDiagnostics.class);
            doReturn(requestUri != null ? requestUri.toString() : null).when(response).getEndpoint();
            doReturn(requestUri).when(response).getRequestUri();
            doReturn(this.storeModel.getServiceEndpointMetricTag(requestUri)).when(response).getServiceEndpointMetricTag();
            doReturn(statusCode).when(response).getStatusCode();
            doReturn(2.5).when(response).getRequestCharge();
            doReturn("activity-id").when(response).getActivityId();
            doReturn(REQUEST_TIMELINE).when(response).getRequestTimeline();
            recordGateway(response);
        }

        private void recordQueryPlan() throws IllegalAccessException {
            ClientSideRequestStatistics statistics = new ClientSideRequestStatistics(mock(DiagnosticsClientContext.class));
            RxDocumentServiceRequest request = mock(RxDocumentServiceRequest.class);
            doReturn(OperationType.QueryPlan).when(request).getOperationType();
            doReturn(ResourceType.Document).when(request).getResourceType();
            StoreResponseDiagnostics response = mock(StoreResponseDiagnostics.class);
            doReturn(200).when(response).getStatusCode();
            doReturn(2.5).when(response).getRequestCharge();
            doReturn("activity-id").when(response).getActivityId();
            doReturn(REQUEST_TIMELINE).when(response).getRequestTimeline();
            doReturn(storeModel.getServiceEndpointMetricTag(
                URI.create("https://account.documents.azure.com:443/dbs/db/docs"))).when(response).getServiceEndpointMetricTag();
            statistics.recordGatewayResponse(request, response, null);
            FieldUtils.writeField(statistics, "requestStartTimeUTC", Instant.EPOCH, true);
            FieldUtils.writeField(statistics, "requestEndTimeUTC", Instant.EPOCH.plusMillis(37), true);
            FeedResponseDiagnostics feedDiagnostics = new FeedResponseDiagnostics(
                Collections.emptyMap(), Collections.singletonList(statistics));
            feedDiagnostics.setDiagnosticsContext(new QueryInfo.QueryPlanDiagnosticsContext(
                Instant.EPOCH, Instant.EPOCH.plusMillis(10), REQUEST_TIMELINE));
            record(new CosmosDiagnostics(feedDiagnostics), 200);
        }

        private ClientSideRequestStatistics.GatewayStatistics recordGateway(StoreResponseDiagnostics response) {
            CosmosDiagnostics diagnostics = new CosmosDiagnostics(mock(DiagnosticsClientContext.class));
            RxDocumentServiceRequest request = mock(RxDocumentServiceRequest.class);
            doReturn(OperationType.Read).when(request).getOperationType();
            doReturn(ResourceType.Document).when(request).getResourceType();
            doReturn(new UUID(0, 1)).when(request).getActivityId();
            diagnostics.clientSideRequestStatistics().recordGatewayResponse(request, response, null);
            record(diagnostics, response.getStatusCode());
            return diagnostics.clientSideRequestStatistics().getGatewayStatisticsList().get(0);
        }

        private void record(CosmosDiagnostics diagnostics, int statusCode) {
            CosmosDiagnosticsContext context = mock(CosmosDiagnosticsContext.class);
            doReturn(statusCode).when(context).getStatusCode();
            doReturn("Read").when(context).getOperationType();
            doReturn("Document").when(context).getResourceType();
            doReturn(ConsistencyLevel.SESSION).when(context).getEffectiveConsistencyLevel();
            doReturn(Duration.ofMillis(10)).when(context).getDuration();
            doReturn(Collections.singletonList(diagnostics)).when(context).getDiagnostics();
            doReturn(diagnostics.getContactedRegionNames()).when(context).getContactedRegionNames();
            ClientTelemetryMetrics.recordOperation(this.client, context);
        }

        @Override
        public void close() {
            ClientTelemetryMetrics.remove(this.registry);
            this.storeModel.close();
        }
    }
}
