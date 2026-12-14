// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.cosmos;

import com.azure.cosmos.implementation.Configs;
import com.azure.cosmos.implementation.ConnectionPolicy;
import com.azure.cosmos.implementation.Constants;
import com.azure.cosmos.implementation.GlobalEndpointManager;
import com.azure.cosmos.implementation.OperationType;
import com.azure.cosmos.implementation.Permission;
import com.azure.cosmos.implementation.ResourceType;
import com.azure.cosmos.implementation.RxDocumentClientImpl;
import com.azure.cosmos.implementation.RxDocumentServiceRequest;
import com.azure.cosmos.implementation.ThinClientConnectivityConfig;
import com.azure.cosmos.implementation.caches.RxCollectionCache;
import com.azure.cosmos.implementation.clienttelemetry.ClientTelemetryMetrics;
import com.azure.cosmos.implementation.clienttelemetry.GatewayVersionMetrics;
import com.azure.cosmos.implementation.clienttelemetry.MetricCategory;
import com.azure.cosmos.implementation.clienttelemetry.TagName;
import com.azure.cosmos.implementation.perPartitionCircuitBreaker.PerPartitionCircuitBreakerMetrics;
import com.azure.cosmos.models.CosmosClientTelemetryConfig;
import com.azure.cosmos.models.CosmosMetricCategory;
import com.azure.cosmos.models.CosmosMetricName;
import com.azure.cosmos.models.CosmosMicrometerMeterOptions;
import com.azure.cosmos.models.CosmosMicrometerMetricsOptions;
import io.micrometer.core.instrument.Clock;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tag;
import io.micrometer.core.instrument.simple.SimpleConfig;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.apache.commons.lang3.reflect.FieldUtils;
import org.mockito.Mockito;
import org.testng.annotations.Test;

import java.lang.ref.WeakReference;
import java.lang.reflect.Method;
import java.net.URI;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

public class GatewayVersionMetricsTest {
    private static final String METER_NAME = CosmosMetricName.GATEWAY_V2_ENABLED.toString();
    private static final String CORRELATION_TAG_KEY = TagName.ClientCorrelationId.toString();
    private static final URI TEST_ENDPOINT = URI.create("https://testaccount.documents.azure.com:443/");
    private static final String TEST_MASTER_KEY =
        "C2y6yDjf5/R+ob0N8A7Cgv30VRDJIWEHLM+4QDU5DE2nQ9nDuVTqobD4b8mGGyPMbIZnqyMsEcaGQy67XIw/Jw==";
    private static final String TEST_RESOURCE_TOKEN = "type=resource&ver=1&sig=testSignature";

    private static CosmosClientTelemetryConfig telemetryConfig(
        MeterRegistry registry,
        CosmosMicrometerMetricsOptions options) {

        return new CosmosClientTelemetryConfig()
            .metricsOptions(options.meterRegistry(registry).setEnabled(true));
    }

    private static ConnectionPolicy gatewayPolicy(boolean http2Enabled) {
        GatewayConnectionConfig config = new GatewayConnectionConfig();
        config.getHttp2ConnectionConfig().setEnabled(http2Enabled);
        return new ConnectionPolicy(config);
    }

    private static ConnectionPolicy directPolicy() {
        return new ConnectionPolicy(DirectConnectionConfig.getDefaultConfig());
    }

    private static RxDocumentClientImpl createRxClient(
        ConnectionPolicy connectionPolicy,
        String masterKeyOrResourceToken,
        List<Permission> permissionFeed,
        CosmosClientTelemetryConfig telemetryConfig,
        GlobalEndpointManager mockGem) throws Exception {

        RxDocumentClientImpl client = new RxDocumentClientImpl(
            TEST_ENDPOINT,
            masterKeyOrResourceToken,
            permissionFeed,
            connectionPolicy,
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

    private static boolean invokeUseThinClientStoreModel(
        RxDocumentClientImpl client,
        RxDocumentServiceRequest request) throws Exception {

        Method method = RxDocumentClientImpl.class.getDeclaredMethod(
            "useThinClientStoreModel", RxDocumentServiceRequest.class);
        method.setAccessible(true);
        return (Boolean) method.invoke(client, request);
    }

    private static RxDocumentServiceRequest mockEligibleDocumentReadRequest() {
        RxDocumentServiceRequest request = Mockito.mock(RxDocumentServiceRequest.class);
        Mockito.when(request.getResourceType()).thenReturn(ResourceType.Document);
        Mockito.when(request.getOperationType()).thenReturn(OperationType.Read);
        Mockito.when(request.isChangeFeedRequest()).thenReturn(false);
        Mockito.when(request.isAllVersionsAndDeletesChangeFeedMode()).thenReturn(false);
        return request;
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

    @Test(groups = "unit")
    public void metricNameFromStringIsCaseInsensitiveAndCategoryIsSystem() {
        assertThat(CosmosMetricName.GATEWAY_V2_ENABLED.toString()).isEqualTo("cosmos.client.gw.v2.enabled");
        assertThat(CosmosMetricName.GATEWAY_V2_ENABLED.getCategory()).isSameAs(CosmosMetricCategory.SYSTEM);

        assertThat(CosmosMetricName.fromString("cosmos.client.gw.v2.enabled"))
            .isSameAs(CosmosMetricName.GATEWAY_V2_ENABLED);
        assertThat(CosmosMetricName.fromString("COSMOS.CLIENT.GW.V2.ENABLED"))
            .isSameAs(CosmosMetricName.GATEWAY_V2_ENABLED);
        assertThat(CosmosMetricName.fromString("  Cosmos.Client.Gw.V2.Enabled  "))
            .isSameAs(CosmosMetricName.GATEWAY_V2_ENABLED);
        assertThat(CosmosMetricName.fromString(
            CosmosMetricName.GATEWAY_V2_ENABLED.toString().toUpperCase(Locale.ROOT)))
            .isSameAs(CosmosMetricName.GATEWAY_V2_ENABLED);
    }

    @Test(groups = "unit")
    public void thinClientActiveForClientTruthTableMatchesRoutingGate() {
        RxDocumentServiceRequest docRead = mockEligibleDocumentReadRequest();

        for (boolean canBeUsed : new boolean[] {false, true}) {
            for (boolean hasLocations : new boolean[] {false, true}) {
                for (Boolean enabled : new Boolean[] {null, Boolean.FALSE, Boolean.TRUE}) {
                    for (Boolean probe : new Boolean[] {null, Boolean.FALSE, Boolean.TRUE}) {
                        boolean clientActive = ThinClientConnectivityConfig.isThinClientActiveForClient(
                            canBeUsed, hasLocations, enabled, probe);
                        boolean requestRouted = ThinClientConnectivityConfig.shouldUseThinClientStoreModel(
                            canBeUsed, hasLocations, enabled, probe, docRead);
                        assertThat(clientActive)
                            .as("canBeUsed=%s, hasLocations=%s, enabled=%s, probe=%s",
                                canBeUsed, hasLocations, enabled, probe)
                            .isEqualTo(requestRouted);
                    }
                }
            }
        }
    }

    @Test(groups = "unit")
    public void gatewayHttp2ThinClientEnabledWithLocationsReportsOneWithZeroRequests() throws Exception {
        withThinClientEnabledProperty("true", () -> {
            SimpleMeterRegistry registry = new SimpleMeterRegistry();
            CosmosClientTelemetryConfig config = telemetryConfig(registry, new CosmosMicrometerMetricsOptions());
            GlobalEndpointManager gem = Mockito.mock(GlobalEndpointManager.class);
            Mockito.when(gem.hasThinClientReadLocations()).thenReturn(true);
            Mockito.when(gem.getProxyProbeDecision()).thenReturn(null);

            RxDocumentClientImpl rxClient = createRxClient(gatewayPolicy(true), TEST_MASTER_KEY, null, config, gem);
            Tag escapedTag = Tag.of(CORRELATION_TAG_KEY, ClientTelemetryMetrics.escape("client #1/prod"));
            try (GatewayVersionMetrics metrics = new GatewayVersionMetrics(
                registry, escapedTag, config, rxClient::isGatewayV2Active)) {

                Gauge gauge = registry.get(METER_NAME).tag(CORRELATION_TAG_KEY, escapedTag.getValue()).gauge();
                assertThat(gauge.getId().getTags()).containsExactly(escapedTag);
                assertThat(gauge.value()).isEqualTo(1.0d);
                assertThat(invokeUseThinClientStoreModel(rxClient, mockEligibleDocumentReadRequest())).isTrue();
            } finally {
                rxClient.close();
                registry.close();
            }
            assertThat(registry.find(METER_NAME).gauges()).isEmpty();
        });
    }

    @Test(groups = "unit")
    public void gatewayHttp2WithoutThinClientLocationsReportsZero() throws Exception {
        withThinClientEnabledProperty("true", () -> {
            SimpleMeterRegistry registry = new SimpleMeterRegistry();
            CosmosClientTelemetryConfig config = telemetryConfig(registry, new CosmosMicrometerMetricsOptions());
            GlobalEndpointManager gem = Mockito.mock(GlobalEndpointManager.class);
            Mockito.when(gem.hasThinClientReadLocations()).thenReturn(false);
            Mockito.when(gem.getProxyProbeDecision()).thenReturn(Boolean.TRUE);

            RxDocumentClientImpl rxClient = createRxClient(gatewayPolicy(true), TEST_MASTER_KEY, null, config, gem);
            try (GatewayVersionMetrics metrics = new GatewayVersionMetrics(
                registry, Tag.of(CORRELATION_TAG_KEY, "no-locations"), config, rxClient::isGatewayV2Active)) {

                Gauge gauge = registry.get(METER_NAME).tag(CORRELATION_TAG_KEY, "no-locations").gauge();
                assertThat(gauge.value()).isEqualTo(0.0d);
                assertThat(invokeUseThinClientStoreModel(rxClient, mockEligibleDocumentReadRequest())).isFalse();
            } finally {
                rxClient.close();
                registry.close();
            }
        });
    }

    @Test(groups = "unit")
    public void gatewayWithHttp2DisabledReportsZero() throws Exception {
        withThinClientEnabledProperty("true", () -> {
            SimpleMeterRegistry registry = new SimpleMeterRegistry();
            CosmosClientTelemetryConfig config = telemetryConfig(registry, new CosmosMicrometerMetricsOptions());
            GlobalEndpointManager gem = Mockito.mock(GlobalEndpointManager.class);
            Mockito.when(gem.hasThinClientReadLocations()).thenReturn(true);
            Mockito.when(gem.getProxyProbeDecision()).thenReturn(Boolean.TRUE);

            RxDocumentClientImpl rxClient = createRxClient(gatewayPolicy(false), TEST_MASTER_KEY, null, config, gem);
            try (GatewayVersionMetrics metrics = new GatewayVersionMetrics(
                registry, Tag.of(CORRELATION_TAG_KEY, "gw-v1"), config, rxClient::isGatewayV2Active)) {

                Gauge gauge = registry.get(METER_NAME).tag(CORRELATION_TAG_KEY, "gw-v1").gauge();
                assertThat(gauge.value()).isEqualTo(0.0d);
                assertThat(invokeUseThinClientStoreModel(rxClient, mockEligibleDocumentReadRequest())).isFalse();
            } finally {
                rxClient.close();
                registry.close();
            }
        });
    }

    @Test(groups = "unit")
    public void gatewayHttp2WithThinClientDisabledReportsZero() throws Exception {
        withThinClientEnabledProperty("false", () -> {
            SimpleMeterRegistry registry = new SimpleMeterRegistry();
            CosmosClientTelemetryConfig config = telemetryConfig(registry, new CosmosMicrometerMetricsOptions());
            GlobalEndpointManager gem = Mockito.mock(GlobalEndpointManager.class);
            Mockito.when(gem.hasThinClientReadLocations()).thenReturn(true);
            Mockito.when(gem.getProxyProbeDecision()).thenReturn(Boolean.TRUE);

            RxDocumentClientImpl rxClient = createRxClient(gatewayPolicy(true), TEST_MASTER_KEY, null, config, gem);
            try (GatewayVersionMetrics metrics = new GatewayVersionMetrics(
                registry, Tag.of(CORRELATION_TAG_KEY, "tc-disabled"), config, rxClient::isGatewayV2Active)) {

                Gauge gauge = registry.get(METER_NAME).tag(CORRELATION_TAG_KEY, "tc-disabled").gauge();
                assertThat(gauge.value()).isEqualTo(0.0d);
                assertThat(invokeUseThinClientStoreModel(rxClient, mockEligibleDocumentReadRequest())).isFalse();
            } finally {
                rxClient.close();
                registry.close();
            }
        });
    }

    @Test(groups = "unit")
    public void gatewayHttp2AutoModeReflectsDynamicProbeAndLocationTransitions() throws Exception {
        withThinClientEnabledProperty(null, () -> {
            SimpleMeterRegistry registry = new SimpleMeterRegistry();
            CosmosClientTelemetryConfig config = telemetryConfig(registry, new CosmosMicrometerMetricsOptions());
            AtomicBoolean hasLocations = new AtomicBoolean(true);
            AtomicReference<Boolean> probeDecision = new AtomicReference<>(null);

            if (Configs.isThinClientEnabled() == null) {
                GlobalEndpointManager gem = Mockito.mock(GlobalEndpointManager.class);
                Mockito.when(gem.hasThinClientReadLocations()).thenAnswer(ignored -> hasLocations.get());
                Mockito.when(gem.getProxyProbeDecision()).thenAnswer(ignored -> probeDecision.get());

                RxDocumentClientImpl rxClient = createRxClient(gatewayPolicy(true), TEST_MASTER_KEY, null, config, gem);
                try (GatewayVersionMetrics metrics = new GatewayVersionMetrics(
                    registry, Tag.of(CORRELATION_TAG_KEY, "auto-probe"), config, rxClient::isGatewayV2Active)) {

                    Gauge gauge = registry.get(METER_NAME).tag(CORRELATION_TAG_KEY, "auto-probe").gauge();
                    // null -> 0.0
                    assertThat(gauge.value()).isEqualTo(0.0d);
                    assertThat(invokeUseThinClientStoreModel(rxClient, mockEligibleDocumentReadRequest())).isFalse();

                    // FALSE -> 0.0
                    probeDecision.set(Boolean.FALSE);
                    assertThat(gauge.value()).isEqualTo(0.0d);
                    assertThat(invokeUseThinClientStoreModel(rxClient, mockEligibleDocumentReadRequest())).isFalse();

                    // TRUE -> 1.0
                    probeDecision.set(Boolean.TRUE);
                    assertThat(gauge.value()).isEqualTo(1.0d);
                    assertThat(invokeUseThinClientStoreModel(rxClient, mockEligibleDocumentReadRequest())).isTrue();

                    // Thin-client locations disappear dynamically -> 0.0
                    hasLocations.set(false);
                    assertThat(gauge.value()).isEqualTo(0.0d);
                    assertThat(invokeUseThinClientStoreModel(rxClient, mockEligibleDocumentReadRequest())).isFalse();

                    // Thin-client locations restored -> 1.0
                    hasLocations.set(true);
                    assertThat(gauge.value()).isEqualTo(1.0d);

                    // Probe turns unhealthy (FALSE) -> 0.0
                    probeDecision.set(Boolean.FALSE);
                    assertThat(gauge.value()).isEqualTo(0.0d);
                    assertThat(invokeUseThinClientStoreModel(rxClient, mockEligibleDocumentReadRequest())).isFalse();
                } finally {
                    rxClient.close();
                    registry.close();
                }
            } else {
                // Fallback when host env var COSMOS_THINCLIENT_ENABLED is externally set:
                // verify the pure auto-mode gate directly through GatewayVersionMetrics.
                try (GatewayVersionMetrics metrics = new GatewayVersionMetrics(
                    registry,
                    Tag.of(CORRELATION_TAG_KEY, "auto-probe"),
                    config,
                    () -> ThinClientConnectivityConfig.isThinClientActiveForClient(
                        true, hasLocations.get(), null, probeDecision.get()))) {

                    Gauge gauge = registry.get(METER_NAME).tag(CORRELATION_TAG_KEY, "auto-probe").gauge();
                    assertThat(gauge.value()).isEqualTo(0.0d);
                    probeDecision.set(Boolean.FALSE);
                    assertThat(gauge.value()).isEqualTo(0.0d);
                    probeDecision.set(Boolean.TRUE);
                    assertThat(gauge.value()).isEqualTo(1.0d);
                    probeDecision.set(Boolean.FALSE);
                    assertThat(gauge.value()).isEqualTo(0.0d);
                } finally {
                    registry.close();
                }
            }
        });
    }

    @Test(groups = "unit")
    public void resourceTokenAndPermissionFeedAuthReportZero() throws Exception {
        withThinClientEnabledProperty("true", () -> {
            SimpleMeterRegistry registry = new SimpleMeterRegistry();
            CosmosClientTelemetryConfig config = telemetryConfig(registry, new CosmosMicrometerMetricsOptions());
            GlobalEndpointManager gem = Mockito.mock(GlobalEndpointManager.class);
            Mockito.when(gem.hasThinClientReadLocations()).thenReturn(true);
            Mockito.when(gem.getProxyProbeDecision()).thenReturn(Boolean.TRUE);

            RxDocumentClientImpl resourceTokenClient = createRxClient(
                gatewayPolicy(true), TEST_RESOURCE_TOKEN, null, config, gem);

            Permission permission = new Permission();
            permission.setResourceLink("dbs/testDb/colls/testColl");
            permission.set(Constants.Properties.TOKEN, TEST_RESOURCE_TOKEN);
            RxDocumentClientImpl permissionFeedClient = createRxClient(
                gatewayPolicy(true), null, Collections.singletonList(permission), config, gem);

            try (GatewayVersionMetrics rtMetrics = new GatewayVersionMetrics(
                     registry, Tag.of(CORRELATION_TAG_KEY, "resource-token"), config, resourceTokenClient::isGatewayV2Active);
                 GatewayVersionMetrics permMetrics = new GatewayVersionMetrics(
                     registry, Tag.of(CORRELATION_TAG_KEY, "permission-feed"), config, permissionFeedClient::isGatewayV2Active)) {

                assertThat(registry.get(METER_NAME).tag(CORRELATION_TAG_KEY, "resource-token").gauge().value())
                    .isEqualTo(0.0d);
                assertThat(invokeUseThinClientStoreModel(resourceTokenClient, mockEligibleDocumentReadRequest()))
                    .isFalse();

                assertThat(registry.get(METER_NAME).tag(CORRELATION_TAG_KEY, "permission-feed").gauge().value())
                    .isEqualTo(0.0d);
                assertThat(invokeUseThinClientStoreModel(permissionFeedClient, mockEligibleDocumentReadRequest()))
                    .isFalse();
            } finally {
                resourceTokenClient.close();
                permissionFeedClient.close();
                registry.close();
            }
        });
    }

    @Test(groups = "unit")
    public void directModeReportsZero() throws Exception {
        withThinClientEnabledProperty("true", () -> {
            SimpleMeterRegistry registry = new SimpleMeterRegistry();
            CosmosClientTelemetryConfig config = telemetryConfig(registry, new CosmosMicrometerMetricsOptions());
            GlobalEndpointManager gem = Mockito.mock(GlobalEndpointManager.class);
            Mockito.when(gem.hasThinClientReadLocations()).thenReturn(true);
            Mockito.when(gem.getProxyProbeDecision()).thenReturn(Boolean.TRUE);

            RxDocumentClientImpl rxClient = createRxClient(directPolicy(), TEST_MASTER_KEY, null, config, gem);
            try (GatewayVersionMetrics metrics = new GatewayVersionMetrics(
                registry, Tag.of(CORRELATION_TAG_KEY, "direct-client"), config, rxClient::isGatewayV2Active)) {

                Gauge gauge = registry.get(METER_NAME).tag(CORRELATION_TAG_KEY, "direct-client").gauge();
                assertThat(gauge.value()).isEqualTo(0.0d);
                assertThat(invokeUseThinClientStoreModel(rxClient, mockEligibleDocumentReadRequest())).isFalse();
            } finally {
                rxClient.close();
                registry.close();
            }
        });
    }

    @Test(groups = "unit")
    public void optOutViaMeterOptionsAndViaExcludingSystemCategory() throws Exception {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        try {
            // 1. Per-meter opt-out before registration
            CosmosMicrometerMetricsOptions disabledMeterOptions = new CosmosMicrometerMetricsOptions()
                .configureMeter(
                    CosmosMetricName.GATEWAY_V2_ENABLED,
                    new CosmosMicrometerMeterOptions().setEnabled(false));
            CosmosClientTelemetryConfig disabledMeterConfig = telemetryConfig(registry, disabledMeterOptions);
            try (GatewayVersionMetrics metrics = new GatewayVersionMetrics(
                registry, Tag.of(CORRELATION_TAG_KEY, "meter-opt-out"), disabledMeterConfig, () -> true)) {

                assertThat(registry.find(METER_NAME).gauges()).isEmpty();
            }

            // 2. Category exclusion (MetricCategory.System absent)
            CosmosMicrometerMetricsOptions noSystemCategoryOptions = new CosmosMicrometerMetricsOptions();
            FieldUtils.writeField(
                noSystemCategoryOptions,
                "metricCategories",
                EnumSet.of(MetricCategory.OperationSummary),
                true);
            CosmosClientTelemetryConfig noSystemCategoryConfig = telemetryConfig(registry, noSystemCategoryOptions);
            try (GatewayVersionMetrics metrics = new GatewayVersionMetrics(
                registry, Tag.of(CORRELATION_TAG_KEY, "category-opt-out"), noSystemCategoryConfig, () -> true)) {

                assertThat(registry.find(METER_NAME).gauges()).isEmpty();
            }

            // 3. Whole-client metrics disabled
            CosmosClientTelemetryConfig allDisabledConfig = new CosmosClientTelemetryConfig()
                .metricsOptions(new CosmosMicrometerMetricsOptions().meterRegistry(registry).setEnabled(false));
            try (GatewayVersionMetrics metrics = new GatewayVersionMetrics(
                registry, Tag.of(CORRELATION_TAG_KEY, "all-disabled"), allDisabledConfig, () -> true)) {

                assertThat(registry.find(METER_NAME).gauges()).isEmpty();
            }

            // 4. Runtime opt-out after registration stops emitting 1.0/0.0 (returns NaN)
            CosmosMicrometerMetricsOptions runtimeOptions = new CosmosMicrometerMetricsOptions();
            CosmosClientTelemetryConfig runtimeConfig = telemetryConfig(registry, runtimeOptions);
            try (GatewayVersionMetrics metrics = new GatewayVersionMetrics(
                registry, Tag.of(CORRELATION_TAG_KEY, "runtime-opt-out"), runtimeConfig, () -> true)) {

                Gauge gauge = registry.get(METER_NAME).tag(CORRELATION_TAG_KEY, "runtime-opt-out").gauge();
                assertThat(gauge.value()).isEqualTo(1.0d);

                runtimeOptions.configureMeter(
                    CosmosMetricName.GATEWAY_V2_ENABLED,
                    new CosmosMicrometerMeterOptions().setEnabled(false));
                assertThat(gauge.value()).isNaN();
            }
        } finally {
            registry.close();
        }
    }

    @Test(groups = "unit")
    public void duplicateClientCorrelationIdOnSharedRegistryUsesSuffixAndIndependentClose() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        CosmosClientTelemetryConfig config = telemetryConfig(registry, new CosmosMicrometerMetricsOptions());
        Tag sharedTag = Tag.of(CORRELATION_TAG_KEY, "shared-client");

        try (PerPartitionCircuitBreakerMetrics ppcbMetrics = new PerPartitionCircuitBreakerMetrics(
            registry, sharedTag, "testaccount", Mockito.mock(RxCollectionCache.class), config)) {

            GatewayVersionMetrics client1 = new GatewayVersionMetrics(registry, sharedTag, config, () -> true);
            GatewayVersionMetrics client2 = new GatewayVersionMetrics(registry, sharedTag, config, () -> false);
            try {
                // Separate claim map from PerPartitionCircuitBreakerMetrics: Client 1 gets unsuffixed tag.
                Gauge gauge1 = registry.get(METER_NAME).tag(CORRELATION_TAG_KEY, "shared-client").gauge();
                Gauge gauge2 = registry.get(METER_NAME).tag(CORRELATION_TAG_KEY, "shared-client#2").gauge();
                assertThat(gauge1.value()).isEqualTo(1.0d);
                assertThat(gauge2.value()).isEqualTo(0.0d);
                assertThat(registry.find(METER_NAME).gauges()).hasSize(2);

                // Closing Client 1 removes only Client 1 and is idempotent.
                client1.close();
                client1.close();
                assertThat(registry.find(METER_NAME).tag(CORRELATION_TAG_KEY, "shared-client").gauges()).isEmpty();
                assertThat(registry.get(METER_NAME).tag(CORRELATION_TAG_KEY, "shared-client#2").gauge().value())
                    .isEqualTo(0.0d);

                // Released tag can be claimed cleanly by a subsequent client.
                try (GatewayVersionMetrics client3 = new GatewayVersionMetrics(registry, sharedTag, config, () -> true)) {
                    assertThat(registry.get(METER_NAME).tag(CORRELATION_TAG_KEY, "shared-client").gauge().value())
                        .isEqualTo(1.0d);
                    assertThat(registry.get(METER_NAME).tag(CORRELATION_TAG_KEY, "shared-client#2").gauge().value())
                        .isEqualTo(0.0d);
                }
            } finally {
                client1.close();
                client2.close();
            }
            assertThat(registry.find(METER_NAME).gauges()).isEmpty();
        } finally {
            registry.close();
        }
    }

    @Test(groups = "unit")
    public void separateRegistriesRemainIsolated() {
        SimpleMeterRegistry registry1 = new SimpleMeterRegistry();
        SimpleMeterRegistry registry2 = new SimpleMeterRegistry();
        CosmosClientTelemetryConfig config1 = telemetryConfig(registry1, new CosmosMicrometerMetricsOptions());
        CosmosClientTelemetryConfig config2 = telemetryConfig(registry2, new CosmosMicrometerMetricsOptions());
        Tag sameTag = Tag.of(CORRELATION_TAG_KEY, "same-id");

        GatewayVersionMetrics client1 = new GatewayVersionMetrics(registry1, sameTag, config1, () -> true);
        GatewayVersionMetrics client2 = new GatewayVersionMetrics(registry2, sameTag, config2, () -> false);
        try {
            assertThat(registry1.find(METER_NAME).gauges()).hasSize(1);
            assertThat(registry2.find(METER_NAME).gauges()).hasSize(1);
            assertThat(registry1.get(METER_NAME).tag(CORRELATION_TAG_KEY, "same-id").gauge().value()).isEqualTo(1.0d);
            assertThat(registry2.get(METER_NAME).tag(CORRELATION_TAG_KEY, "same-id").gauge().value()).isEqualTo(0.0d);

            client1.close();
            assertThat(registry1.find(METER_NAME).gauges()).isEmpty();
            assertThat(registry2.find(METER_NAME).gauges()).hasSize(1);
            assertThat(registry2.get(METER_NAME).tag(CORRELATION_TAG_KEY, "same-id").gauge().value()).isEqualTo(0.0d);
        } finally {
            client1.close();
            client2.close();
            registry1.close();
            registry2.close();
        }
    }

    @Test(groups = "unit")
    public void bestEffortFaultHandlingNeverThrowsOnRegisterScrapeOrClose() {
        // 1. Null arguments are safe no-ops
        assertThatCode(() -> {
            try (GatewayVersionMetrics ignored = new GatewayVersionMetrics(null, null, null, null)) {
                // no-op
            }
        }).doesNotThrowAnyException();

        // 2. Throwing registry during registration never throws and releases claimed tag
        AtomicBoolean failRegister = new AtomicBoolean(true);
        SimpleMeterRegistry flakyRegisterRegistry = new SimpleMeterRegistry(SimpleConfig.DEFAULT, Clock.SYSTEM) {
            @Override
            protected <T> Gauge newGauge(Meter.Id id, T obj, java.util.function.ToDoubleFunction<T> valueFunction) {
                if (failRegister.get()) {
                    throw new IllegalStateException("simulated register failure");
                }
                return super.newGauge(id, obj, valueFunction);
            }
        };
        CosmosClientTelemetryConfig flakyRegisterConfig = telemetryConfig(
            flakyRegisterRegistry, new CosmosMicrometerMetricsOptions());
        Tag tag = Tag.of(CORRELATION_TAG_KEY, "resilient-client");
        try {
            assertThatCode(() -> {
                try (GatewayVersionMetrics failed = new GatewayVersionMetrics(
                    flakyRegisterRegistry, tag, flakyRegisterConfig, () -> true)) {
                    assertThat(flakyRegisterRegistry.find(METER_NAME).gauges()).isEmpty();
                }
            }).doesNotThrowAnyException();

            // Tag claim was released after failed registration so a subsequent registration keeps unsuffixed tag.
            failRegister.set(false);
            try (GatewayVersionMetrics recovered = new GatewayVersionMetrics(
                flakyRegisterRegistry, tag, flakyRegisterConfig, () -> true)) {
                assertThat(flakyRegisterRegistry.get(METER_NAME).tag(CORRELATION_TAG_KEY, "resilient-client")
                    .gauge().value()).isEqualTo(1.0d);
            }
        } finally {
            flakyRegisterRegistry.close();
        }

        // 3. Throwing supplier during scrape never throws, returns NaN, and recovers when supplier succeeds
        SimpleMeterRegistry scrapeRegistry = new SimpleMeterRegistry();
        CosmosClientTelemetryConfig scrapeConfig = telemetryConfig(scrapeRegistry, new CosmosMicrometerMetricsOptions());
        AtomicInteger scrapeCalls = new AtomicInteger(0);
        try (GatewayVersionMetrics metrics = new GatewayVersionMetrics(
            scrapeRegistry,
            Tag.of(CORRELATION_TAG_KEY, "flaky-supplier"),
            scrapeConfig,
            () -> {
                int call = scrapeCalls.incrementAndGet();
                if (call <= 2) {
                    throw new RuntimeException("simulated scrape failure #" + call);
                }
                return true;
            })) {

            Gauge gauge = scrapeRegistry.get(METER_NAME).tag(CORRELATION_TAG_KEY, "flaky-supplier").gauge();
            assertThat(gauge.value()).isNaN();
            assertThat(gauge.value()).isNaN();
            assertThat(gauge.value()).isEqualTo(1.0d);
        } finally {
            scrapeRegistry.close();
        }

        // 4. Throwing registry during close/remove never throws and still releases claimed tag
        AtomicBoolean failRemove = new AtomicBoolean(true);
        SimpleMeterRegistry flakyRemoveRegistry = new SimpleMeterRegistry(SimpleConfig.DEFAULT, Clock.SYSTEM) {
            @Override
            public Meter remove(Meter.Id mappedId) {
                if (failRemove.get()) {
                    throw new RuntimeException("simulated remove failure");
                }
                return super.remove(mappedId);
            }
        };
        CosmosClientTelemetryConfig flakyRemoveConfig = telemetryConfig(
            flakyRemoveRegistry, new CosmosMicrometerMetricsOptions());
        try {
            GatewayVersionMetrics first = new GatewayVersionMetrics(
                flakyRemoveRegistry, tag, flakyRemoveConfig, () -> true);
            assertThatCode(first::close).doesNotThrowAnyException();

            // Even though remove() threw, claim was released so next registration gets unsuffixed tag.
            failRemove.set(false);
            try (GatewayVersionMetrics second = new GatewayVersionMetrics(
                flakyRemoveRegistry, tag, flakyRemoveConfig, () -> false)) {
                assertThat(flakyRemoveRegistry.find(METER_NAME).tag(CORRELATION_TAG_KEY, "resilient-client").gauges())
                    .isNotEmpty();
            }
        } finally {
            flakyRemoveRegistry.close();
        }
    }

    @Test(groups = "unit")
    public void droppedMetricsWithoutCloseIsGarbageCollectedAndAbandonedClaimIsReused() throws Exception {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        CosmosClientTelemetryConfig config = telemetryConfig(registry, new CosmosMicrometerMetricsOptions());
        Tag sharedTag = Tag.of(CORRELATION_TAG_KEY, "abandoned-gw-client");
        try {
            WeakReference<?>[] refs = registerAbandonedGatewayVersionMetrics(registry, sharedTag, config);
            assertGarbageCollected(refs[0], "GatewayVersionMetrics");
            assertGarbageCollected(refs[1], "captured client state");

            // Orphaned gauge reports NaN once target is GC'd.
            assertThat(registry.get(METER_NAME).tag(CORRELATION_TAG_KEY, "abandoned-gw-client").gauge().value())
                .isNaN();

            // A new client claiming the same correlation ID prunes the dead claim, removes the orphaned NaN gauge,
            // and reuses the unsuffixed tag with live updates.
            AtomicBoolean active = new AtomicBoolean(false);
            try (GatewayVersionMetrics replacement = new GatewayVersionMetrics(
                registry, sharedTag, config, active::get)) {

                assertThat(registry.find(METER_NAME).gauges()).hasSize(1);
                Gauge replacementGauge = registry.get(METER_NAME)
                    .tag(CORRELATION_TAG_KEY, "abandoned-gw-client")
                    .gauge();
                assertThat(replacementGauge.value()).isEqualTo(0.0d);
                active.set(true);
                assertThat(replacementGauge.value()).isEqualTo(1.0d);
            }
            assertThat(registry.find(METER_NAME).gauges()).isEmpty();
        } finally {
            registry.close();
        }
    }

    @Test(groups = "unit")
    public void discardedMeterRegistryWithoutCloseIsGarbageCollectedAndPruned() throws Exception {
        WeakReference<?>[] refs = registerGatewayVersionMetricsOnTemporaryRegistry();
        assertGarbageCollected(refs[0], "discarded MeterRegistry");
        assertGarbageCollected(refs[1], "GatewayVersionMetrics on discarded registry");

        // Trigger pruning via another registry's claim/release and verify cleared registry key is removed.
        SimpleMeterRegistry liveRegistry = new SimpleMeterRegistry();
        CosmosClientTelemetryConfig liveConfig = telemetryConfig(liveRegistry, new CosmosMicrometerMetricsOptions());
        try (GatewayVersionMetrics live = new GatewayVersionMetrics(
            liveRegistry, Tag.of(CORRELATION_TAG_KEY, "live-client"), liveConfig, () -> true)) {
            assertThat(liveRegistry.get(METER_NAME).tag(CORRELATION_TAG_KEY, "live-client").gauge().value())
                .isEqualTo(1.0d);
        } finally {
            liveRegistry.close();
        }

        Object claimRegistry = FieldUtils.readStaticField(GatewayVersionMetrics.class, "CLAIM_REGISTRY", true);
        @SuppressWarnings("unchecked")
        Map<WeakReference<?>, Map<String, ?>> claimsByRegistry =
            (Map<WeakReference<?>, Map<String, ?>>) FieldUtils.readField(claimRegistry, "claimsByRegistry", true);
        assertThat(claimsByRegistry.keySet()).noneMatch(key -> key.get() == null);
        assertThat(claimsByRegistry.values()).noneMatch(claims -> claims.containsKey("temp-reg-client"));
    }

    private static WeakReference<?>[] registerAbandonedGatewayVersionMetrics(
        MeterRegistry registry,
        Tag tag,
        CosmosClientTelemetryConfig config) {

        Object simulatedClientState = new Object();
        AtomicBoolean state = new AtomicBoolean(true);
        GatewayVersionMetrics abandoned = new GatewayVersionMetrics(
            registry,
            tag,
            config,
            () -> simulatedClientState.hashCode() != 0 && state.get());
        assertThat(registry.get(METER_NAME).tag(CORRELATION_TAG_KEY, tag.getValue()).gauge().value())
            .isEqualTo(1.0d);
        return new WeakReference<?>[] {
            new WeakReference<>(abandoned),
            new WeakReference<>(simulatedClientState)
        };
    }

    private static WeakReference<?>[] registerGatewayVersionMetricsOnTemporaryRegistry() {
        SimpleMeterRegistry temporaryRegistry = new SimpleMeterRegistry();
        CosmosClientTelemetryConfig config = telemetryConfig(temporaryRegistry, new CosmosMicrometerMetricsOptions());
        GatewayVersionMetrics metrics = new GatewayVersionMetrics(
            temporaryRegistry, Tag.of(CORRELATION_TAG_KEY, "temp-reg-client"), config, () -> true);
        assertThat(temporaryRegistry.get(METER_NAME).tag(CORRELATION_TAG_KEY, "temp-reg-client").gauge().value())
            .isEqualTo(1.0d);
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
}
