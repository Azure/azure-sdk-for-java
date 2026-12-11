// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.cosmos.implementation.clienttelemetry;

import com.azure.cosmos.implementation.ImplementationBridgeHelpers;
import com.azure.cosmos.models.CosmosClientTelemetryConfig;
import com.azure.cosmos.models.CosmosMetricName;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tag;
import io.micrometer.core.instrument.Tags;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;

/**
 * Registers and manages the best-effort client-level {@code cosmos.client.gw.v2.enabled} Micrometer Gauge.
 *
 * <p>Every lifecycle touchpoint (registration, scrape evaluation, and close/cleanup) is strictly best-effort
 * so that metrics failures never affect client initialization, request execution, Micrometer scraping, or close.
 */
public final class GatewayVersionMetrics implements AutoCloseable {
    private static final Logger LOGGER = LoggerFactory.getLogger(GatewayVersionMetrics.class);
    private static final Object ACTIVE_CLAIMS_LOCK = new Object();
    private static final Map<MeterRegistry, Set<String>> ACTIVE_CLAIMS_BY_REGISTRY = new IdentityHashMap<>();

    private final MeterRegistry registry;
    private final CosmosClientTelemetryConfig telemetryConfig;
    private final BooleanSupplier isGatewayV2ActiveSupplier;
    private final AtomicBoolean scrapeFailureLogged = new AtomicBoolean(false);
    private Tag claimedClientTag;
    private Gauge gauge;
    private volatile boolean closed;

    /**
     * Creates and best-effort registers the {@code cosmos.client.gw.v2.enabled} gauge on {@code registry}
     * if {@link MetricCategory#System} and {@link CosmosMetricName#GATEWAY_V2_ENABLED} are enabled.
     *
     * @param registry the client's Micrometer {@link MeterRegistry}.
     * @param clientTag the client's escaped {@code ClientCorrelationId} tag.
     * @param telemetryConfig the client's telemetry configuration.
     * @param isGatewayV2ActiveSupplier zero-I/O supplier reporting whether Gateway V2 is currently active.
     */
    public GatewayVersionMetrics(
        MeterRegistry registry,
        Tag clientTag,
        CosmosClientTelemetryConfig telemetryConfig,
        BooleanSupplier isGatewayV2ActiveSupplier) {

        this.registry = registry;
        this.telemetryConfig = telemetryConfig;
        this.isGatewayV2ActiveSupplier = isGatewayV2ActiveSupplier;

        if (registry == null || clientTag == null || isGatewayV2ActiveSupplier == null) {
            return;
        }

        try {
            if (!this.isMetricEnabled()) {
                return;
            }

            Tag claimed = claimClientTag(registry, clientTag);
            this.claimedClientTag = claimed;
            this.gauge = Gauge.builder(
                    CosmosMetricName.GATEWAY_V2_ENABLED.toString(),
                    this,
                    GatewayVersionMetrics::sampleValue)
                .description("Indicates whether Gateway V2 (thin client) routing is currently active for the client (1.0 = active, 0.0 = inactive)")
                .tags(Tags.of(claimed))
                .register(registry);
        } catch (Throwable t) {
            LOGGER.warn("Could not register '{}' gauge", CosmosMetricName.GATEWAY_V2_ENABLED, t);
            try {
                releaseClientTag(this.registry, this.claimedClientTag);
            } catch (Throwable releaseError) {
                LOGGER.warn(
                    "Could not release '{}' gauge client correlation tag claim after registration failure",
                    CosmosMetricName.GATEWAY_V2_ENABLED,
                    releaseError);
            } finally {
                this.claimedClientTag = null;
                this.gauge = null;
            }
        }
    }

    private static ImplementationBridgeHelpers.CosmosClientTelemetryConfigHelper.CosmosClientTelemetryConfigAccessor telemetryConfigAccessor() {
        return ImplementationBridgeHelpers.CosmosClientTelemetryConfigHelper.getCosmosClientTelemetryConfigAccessor();
    }

    private static Tag claimClientTag(MeterRegistry registry, Tag clientTag) {
        if (registry == null || clientTag == null) {
            return clientTag;
        }
        String key = clientTag.getKey();
        String requestedValue = clientTag.getValue();
        synchronized (ACTIVE_CLAIMS_LOCK) {
            Set<String> claimed = ACTIVE_CLAIMS_BY_REGISTRY.computeIfAbsent(registry, ignored -> new HashSet<>());
            if (claimed.add(requestedValue)) {
                return clientTag;
            }
            // '#' is always percent-encoded by ClientTelemetryMetrics.escape(), so a suffixed value cannot match a real client ID.
            int suffix = 2;
            String candidate = requestedValue + "#" + suffix;
            while (!claimed.add(candidate)) {
                suffix++;
                candidate = requestedValue + "#" + suffix;
            }
            return Tag.of(key, candidate);
        }
    }

    private static void releaseClientTag(MeterRegistry registry, Tag clientTag) {
        if (registry == null || clientTag == null) {
            return;
        }
        synchronized (ACTIVE_CLAIMS_LOCK) {
            Set<String> claimed = ACTIVE_CLAIMS_BY_REGISTRY.get(registry);
            if (claimed != null) {
                claimed.remove(clientTag.getValue());
                if (claimed.isEmpty()) {
                    ACTIVE_CLAIMS_BY_REGISTRY.remove(registry);
                }
            }
        }
    }

    private boolean isMetricEnabled() {
        if (this.closed || this.telemetryConfig == null) {
            return false;
        }
        if (!telemetryConfigAccessor().isClientMetricsEnabled(this.telemetryConfig)) {
            return false;
        }
        EnumSet<MetricCategory> categories = telemetryConfigAccessor().getMetricCategories(this.telemetryConfig);
        if (categories == null || !categories.contains(MetricCategory.System)) {
            return false;
        }
        CosmosMeterOptions meterOptions = telemetryConfigAccessor().getMeterOptions(
            this.telemetryConfig,
            CosmosMetricName.GATEWAY_V2_ENABLED);
        return meterOptions != null && meterOptions.isEnabled();
    }

    private double sampleValue() {
        if (this.closed) {
            return Double.NaN;
        }
        try {
            if (!this.isMetricEnabled()) {
                return Double.NaN;
            }
            boolean active = this.isGatewayV2ActiveSupplier.getAsBoolean();
            this.scrapeFailureLogged.set(false);
            return active ? 1.0d : 0.0d;
        } catch (Throwable t) {
            if (this.scrapeFailureLogged.compareAndSet(false, true)) {
                LOGGER.warn(
                    "Could not evaluate '{}' gauge; suppressing repeated warnings until next successful scrape",
                    CosmosMetricName.GATEWAY_V2_ENABLED,
                    t);
            } else if (LOGGER.isDebugEnabled()) {
                LOGGER.debug("Could not evaluate '{}' gauge", CosmosMetricName.GATEWAY_V2_ENABLED, t);
            }
            return Double.NaN;
        }
    }

    @Override
    public synchronized void close() {
        if (this.closed) {
            return;
        }
        this.closed = true;
        try {
            if (this.registry != null && this.gauge != null) {
                this.registry.remove(this.gauge);
            }
        } catch (Throwable t) {
            LOGGER.warn("Could not remove '{}' gauge", CosmosMetricName.GATEWAY_V2_ENABLED, t);
        } finally {
            this.gauge = null;
            try {
                releaseClientTag(this.registry, this.claimedClientTag);
            } catch (Throwable t) {
                LOGGER.warn(
                    "Could not release '{}' gauge client correlation tag claim",
                    CosmosMetricName.GATEWAY_V2_ENABLED,
                    t);
            } finally {
                this.claimedClientTag = null;
            }
        }
    }
}
