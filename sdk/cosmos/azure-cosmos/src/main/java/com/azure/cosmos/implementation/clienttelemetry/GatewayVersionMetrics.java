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

    private final MeterRegistry registry;
    private final CosmosClientTelemetryConfig telemetryConfig;
    private final BooleanSupplier isGatewayV2ActiveSupplier;
    private final AtomicBoolean scrapeFailureLogged = new AtomicBoolean(false);
    private Gauge gauge;
    private volatile boolean closed;

    private GatewayVersionMetrics(
        MeterRegistry registry,
        CosmosClientTelemetryConfig telemetryConfig,
        BooleanSupplier isGatewayV2ActiveSupplier) {

        this.registry = registry;
        this.telemetryConfig = telemetryConfig;
        this.isGatewayV2ActiveSupplier = isGatewayV2ActiveSupplier;
    }

    /**
     * Best-effort creates and registers the {@code cosmos.client.gw.v2.enabled} gauge on {@code registry}
     * if {@link com.azure.cosmos.models.CosmosMetricCategory#SYSTEM} and
     * {@link CosmosMetricName#GATEWAY_V2_ENABLED} are enabled. The gauge belongs to this category
     * because it can be sampled without an operation or request.
     *
     * @param registry the client's Micrometer {@link MeterRegistry}.
     * @param clientTag the client's escaped {@code ClientCorrelationId} tag.
     * @param telemetryConfig the client's telemetry configuration.
     * @param isGatewayV2ActiveSupplier zero-I/O supplier reporting whether Gateway V2 is currently active.
     * @return a registered {@link GatewayVersionMetrics} instance, or {@code null} if disabled, skipped due to an
     *     existing active gauge with the same correlation ID, or if registration fails.
     */
    public static GatewayVersionMetrics create(
        MeterRegistry registry,
        Tag clientTag,
        CosmosClientTelemetryConfig telemetryConfig,
        BooleanSupplier isGatewayV2ActiveSupplier) {

        if (registry == null || clientTag == null || isGatewayV2ActiveSupplier == null) {
            return null;
        }

        try {
            if (!isMetricEnabled(telemetryConfig)) {
                return null;
            }

            String meterName = CosmosMetricName.GATEWAY_V2_ENABLED.toString();
            Gauge existing = registry.find(meterName)
                .tag(clientTag.getKey(), clientTag.getValue())
                .gauge();
            if (existing != null) {
                if (Double.isNaN(existing.value())) {
                    registry.remove(existing);
                } else {
                    LOGGER.warn(
                        "Gauge '{}' with {}='{}' is already registered by another active client; skipping duplicate registration",
                        meterName,
                        clientTag.getKey(),
                        clientTag.getValue());
                    return null;
                }
            }

            GatewayVersionMetrics instance = new GatewayVersionMetrics(
                registry, telemetryConfig, isGatewayV2ActiveSupplier);
            instance.gauge = Gauge.builder(
                    meterName,
                    instance,
                    GatewayVersionMetrics::sampleValue)
                .description("Indicates whether Gateway V2 (thin client) routing is currently active for the client (1.0 = active, 0.0 = inactive)")
                .tags(Tags.of(clientTag))
                .register(registry);
            return instance;
        } catch (Throwable t) {
            LOGGER.warn("Could not register '{}' gauge", CosmosMetricName.GATEWAY_V2_ENABLED, t);
            return null;
        }
    }

    private static ImplementationBridgeHelpers.CosmosClientTelemetryConfigHelper.CosmosClientTelemetryConfigAccessor telemetryConfigAccessor() {
        return ImplementationBridgeHelpers.CosmosClientTelemetryConfigHelper.getCosmosClientTelemetryConfigAccessor();
    }

    private static boolean isMetricEnabled(CosmosClientTelemetryConfig telemetryConfig) {
        if (telemetryConfig == null) {
            return false;
        }
        if (!telemetryConfigAccessor().isClientMetricsEnabled(telemetryConfig)) {
            return false;
        }
        EnumSet<MetricCategory> categories = telemetryConfigAccessor().getMetricCategories(telemetryConfig);
        if (categories == null || !categories.contains(MetricCategory.System)) {
            return false;
        }
        CosmosMeterOptions meterOptions = telemetryConfigAccessor().getMeterOptions(
            telemetryConfig,
            CosmosMetricName.GATEWAY_V2_ENABLED);
        return meterOptions != null && meterOptions.isEnabled();
    }

    private double sampleValue() {
        if (this.closed) {
            return Double.NaN;
        }
        try {
            if (!isMetricEnabled(this.telemetryConfig)) {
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
        }
    }
}
