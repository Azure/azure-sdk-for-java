// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.cosmos;

import com.azure.cosmos.implementation.ClientSideRequestStatistics;
import com.azure.cosmos.implementation.Configs;
import com.azure.cosmos.implementation.GlobalEndpointManager;
import com.azure.cosmos.implementation.ResourceType;
import com.azure.cosmos.implementation.clienttelemetry.TagName;
import com.azure.cosmos.models.CosmosClientTelemetryConfig;
import com.azure.cosmos.models.CosmosContainerProperties;
import com.azure.cosmos.models.CosmosItemResponse;
import com.azure.cosmos.models.CosmosMetricName;
import com.azure.cosmos.models.CosmosMicrometerMeterOptions;
import com.azure.cosmos.models.CosmosMicrometerMetricsOptions;
import com.azure.cosmos.models.PartitionKey;
import com.azure.cosmos.rx.TestSuiteBase;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.Tag;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

public class GatewayVersionMetricsE2ETest extends TestSuiteBase {
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final String METER_NAME = CosmosMetricName.GATEWAY_V2_ENABLED.toString();
    private static final String CORRELATION_TAG_KEY = TagName.ClientCorrelationId.toString();

    private CosmosAsyncClient resourceSetupClient;
    private CosmosAsyncDatabase database;
    private String containerId;
    private boolean createdOwnDatabase;

    public GatewayVersionMetricsE2ETest() {
        super(createGatewayRxDocumentClient());
    }

    @BeforeClass(groups = {"fast", "thinclient", "thinclientEndpointProbe"}, timeOut = SETUP_TIMEOUT)
    public void setUp() {
        resourceSetupClient = gatewayBuilder(false)
            .clientTelemetryConfig(new CosmosClientTelemetryConfig()
                .metricsOptions(new CosmosMicrometerMetricsOptions().setEnabled(false)))
            .buildAsyncClient();
        containerId = "gwVersionMetrics-" + UUID.randomUUID();
        if (SHARED_DATABASE != null) {
            database = resourceSetupClient.getDatabase(SHARED_DATABASE.getId());
            createdOwnDatabase = false;
        } else {
            database = createTestDatabase(resourceSetupClient, "gatewayVersionMetrics");
            createdOwnDatabase = true;
        }
        createCollection(resourceSetupClient, database.getId(), new CosmosContainerProperties(containerId, "/mypk"));
    }

    @AfterClass(groups = {"fast", "thinclient", "thinclientEndpointProbe"},
        timeOut = SHUTDOWN_TIMEOUT, alwaysRun = true)
    public void cleanUp() {
        try {
            if (database != null) {
                if (createdOwnDatabase) {
                    safeDeleteDatabase(database);
                } else if (containerId != null) {
                    safeDeleteCollection(database, containerId);
                }
            }
        } finally {
            if (resourceSetupClient != null) {
                resourceSetupClient.close();
            }
        }
    }

    @Test(groups = {"thinclient", "thinclientEndpointProbe"}, timeOut = SETUP_TIMEOUT,
        retryAnalyzer = FlakyTestRetryAnalyzer.class)
    public void gatewayV2MetricReportsOneBeforeAndAfterRequests() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        try {
            CosmosMicrometerMetricsOptions options = new CosmosMicrometerMetricsOptions()
                .meterRegistry(registry)
                .setEnabled(true);

            try (CosmosClient client = gatewayBuilder(true)
                .clientTelemetryConfig(new CosmosClientTelemetryConfig().metricsOptions(options))
                .buildClient()) {

                awaitGatewayV2Readiness(client);
                Tag correlationTag = client.asyncClient().getClientCorrelationTag();

                // Emitted immediately with zero data-plane requests made.
                Gauge gauge = registry.get(METER_NAME)
                    .tag(correlationTag.getKey(), correlationTag.getValue())
                    .gauge();
                assertThat(gauge.getId().getTags()).containsExactly(correlationTag);
                assertThat(gauge.value()).isEqualTo(1.0d);

                // Execute real document operations and confirm Gateway V2 routing matches the gauge.
                CosmosContainer container = client.getDatabase(database.getId()).getContainer(containerId);
                String id = UUID.randomUUID().toString();
                ObjectNode doc = OBJECT_MAPPER.createObjectNode().put("id", id).put("mypk", id);
                CosmosItemResponse<ObjectNode> created = container.createItem(doc);
                assertThat(created.getStatusCode()).isEqualTo(201);
                assertGatewayV2Diagnostics(created.getDiagnostics());

                CosmosItemResponse<ObjectNode> read = container.readItem(id, new PartitionKey(id), ObjectNode.class);
                assertThat(read.getStatusCode()).isEqualTo(200);
                assertGatewayV2Diagnostics(read.getDiagnostics());

                assertThat(gauge.value()).isEqualTo(1.0d);
            }

            assertThat(registry.find(METER_NAME).gauges()).isEmpty();
        } finally {
            registry.close();
        }
    }

    @Test(groups = {"fast", "thinclient", "thinclientEndpointProbe"}, timeOut = SETUP_TIMEOUT)
    public void gatewayV1MetricReportsZeroWithZeroRequests() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        try {
            CosmosMicrometerMetricsOptions options = new CosmosMicrometerMetricsOptions()
                .meterRegistry(registry)
                .setEnabled(true);

            try (CosmosClient client = gatewayBuilder(false)
                .clientTelemetryConfig(new CosmosClientTelemetryConfig().metricsOptions(options))
                .buildClient()) {

                Tag correlationTag = client.asyncClient().getClientCorrelationTag();
                Gauge gauge = registry.get(METER_NAME)
                    .tag(correlationTag.getKey(), correlationTag.getValue())
                    .gauge();
                assertThat(gauge.getId().getTags()).containsExactly(correlationTag);
                assertThat(gauge.value()).isEqualTo(0.0d);
            }

            assertThat(registry.find(METER_NAME).gauges()).isEmpty();
        } finally {
            registry.close();
        }
    }

    @Test(groups = {"fast", "thinclient", "thinclientEndpointProbe"}, timeOut = SETUP_TIMEOUT)
    public void directModeMetricReportsZeroWithZeroRequests() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        try {
            CosmosMicrometerMetricsOptions options = new CosmosMicrometerMetricsOptions()
                .meterRegistry(registry)
                .setEnabled(true);

            try (CosmosClient client = createGatewayRxDocumentClient()
                .directMode()
                .clientTelemetryConfig(new CosmosClientTelemetryConfig().metricsOptions(options))
                .buildClient()) {

                Tag correlationTag = client.asyncClient().getClientCorrelationTag();
                Gauge gauge = registry.get(METER_NAME)
                    .tag(correlationTag.getKey(), correlationTag.getValue())
                    .gauge();
                assertThat(gauge.getId().getTags()).containsExactly(correlationTag);
                assertThat(gauge.value()).isEqualTo(0.0d);
            }

            assertThat(registry.find(METER_NAME).gauges()).isEmpty();
        } finally {
            registry.close();
        }
    }

    @Test(groups = {"fast", "thinclient", "thinclientEndpointProbe"}, timeOut = SETUP_TIMEOUT)
    public void meterOptOutPreventsGaugeRegistration() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        try {
            CosmosMicrometerMetricsOptions options = new CosmosMicrometerMetricsOptions()
                .meterRegistry(registry)
                .setEnabled(true)
                .configureMeter(
                    CosmosMetricName.GATEWAY_V2_ENABLED,
                    new CosmosMicrometerMeterOptions().setEnabled(false));

            try (CosmosClient client = gatewayBuilder(false)
                .clientTelemetryConfig(new CosmosClientTelemetryConfig().metricsOptions(options))
                .buildClient()) {

                assertThat(client.asyncClient().getConnectionPolicy().getConnectionMode())
                    .isEqualTo(ConnectionMode.GATEWAY);
                assertThat(registry.find(METER_NAME).gauges()).isEmpty();
            }
        } finally {
            registry.close();
        }
    }

    @Test(groups = {"thinclient", "thinclientEndpointProbe"}, timeOut = SETUP_TIMEOUT)
    public void sharedRegistryMultipleClientsEmitIndependentGauges() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        String gwV2CorrelationId = "gw-v2-e2e-" + UUID.randomUUID();
        String directCorrelationId = "direct-e2e-" + UUID.randomUUID();
        try {
            CosmosMicrometerMetricsOptions options1 = new CosmosMicrometerMetricsOptions()
                .meterRegistry(registry)
                .setEnabled(true);
            CosmosMicrometerMetricsOptions options2 = new CosmosMicrometerMetricsOptions()
                .meterRegistry(registry)
                .setEnabled(true);

            CosmosClient gwV2Client = gatewayBuilder(true)
                .clientTelemetryConfig(new CosmosClientTelemetryConfig()
                    .clientCorrelationId(gwV2CorrelationId)
                    .metricsOptions(options1))
                .buildClient();
            CosmosClient directClient = createGatewayRxDocumentClient()
                .directMode()
                .clientTelemetryConfig(new CosmosClientTelemetryConfig()
                    .clientCorrelationId(directCorrelationId)
                    .metricsOptions(options2))
                .buildClient();
            try {
                awaitGatewayV2Readiness(gwV2Client);

                String gwV2TagValue = gwV2Client.asyncClient().getClientCorrelationTag().getValue();
                String directTagValue = directClient.asyncClient().getClientCorrelationTag().getValue();
                Gauge gwV2Gauge = registry.get(METER_NAME).tag(CORRELATION_TAG_KEY, gwV2TagValue).gauge();
                Gauge directGauge = registry.get(METER_NAME).tag(CORRELATION_TAG_KEY, directTagValue).gauge();
                assertThat(gwV2Gauge.value()).isEqualTo(1.0d);
                assertThat(directGauge.value()).isEqualTo(0.0d);

                gwV2Client.close();
                assertThat(registry.find(METER_NAME).tag(CORRELATION_TAG_KEY, gwV2TagValue).gauges()).isEmpty();
                assertThat(registry.get(METER_NAME).tag(CORRELATION_TAG_KEY, directTagValue).gauge().value())
                    .isEqualTo(0.0d);
            } finally {
                gwV2Client.close();
                directClient.close();
            }

            assertThat(registry.find(METER_NAME).gauges()).isEmpty();
        } finally {
            registry.close();
        }
    }

    private CosmosClientBuilder gatewayBuilder(boolean http2Enabled) {
        GatewayConnectionConfig connectionConfig = new GatewayConnectionConfig();
        connectionConfig.getHttp2ConnectionConfig().setEnabled(http2Enabled);
        return createGatewayRxDocumentClient().gatewayMode(connectionConfig);
    }

    private void awaitGatewayV2Readiness(CosmosClient client) {
        assertThat(Configs.isThinClientEnabled())
            .as("GatewayV2 must not be explicitly disabled by the test environment")
            .isNotEqualTo(Boolean.FALSE);
        if (Configs.isThinClientEnabled() == null) {
            GlobalEndpointManager endpointManager = BridgeInternal.getContextClient(client.asyncClient())
                .getGlobalEndpointManager();
            Mono.delay(Duration.ZERO)
                .repeatWhen(signals -> signals.delayElements(Duration.ofMillis(100)))
                .filter(ignored -> Boolean.TRUE.equals(endpointManager.getProxyProbeDecision()))
                .next()
                .block(Duration.ofSeconds(30));
        }
    }

    private static void assertGatewayV2Diagnostics(CosmosDiagnostics diagnostics) {
        assertThat(diagnostics).isNotNull();
        List<ClientSideRequestStatistics.GatewayStatistics> gatewayStatistics = diagnostics
            .getClientSideRequestStatistics().stream()
            .flatMap(statistics -> statistics.getGatewayStatisticsList().stream())
            .filter(statistics -> statistics.getResourceType() == ResourceType.Document)
            .collect(Collectors.toList());
        assertThat(gatewayStatistics).isNotEmpty();
        for (ClientSideRequestStatistics.GatewayStatistics statistics : gatewayStatistics) {
            URI endpoint = statistics.getRequestUri();
            assertThat(endpoint).isNotNull();
            assertThat(endpoint.getPort())
                .as("Document request must route through Gateway V2 port 10250, endpoint: %s", endpoint)
                .isEqualTo(10250);
            assertThat(statistics.isHttp2()).isTrue();
        }
    }
}
