// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.cosmos.implementation.perPartitionCircuitBreaker;

import com.azure.cosmos.implementation.DocumentCollection;
import com.azure.cosmos.implementation.ImplementationBridgeHelpers;
import com.azure.cosmos.implementation.PathsHelper;
import com.azure.cosmos.implementation.caches.RxCollectionCache;
import com.azure.cosmos.implementation.clienttelemetry.ClientTelemetryMetrics;
import com.azure.cosmos.implementation.clienttelemetry.MetricCategory;
import com.azure.cosmos.implementation.clienttelemetry.TagName;
import com.azure.cosmos.models.CosmosClientTelemetryConfig;
import com.azure.cosmos.models.CosmosMetricName;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tag;
import io.micrometer.core.instrument.Tags;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.EnumSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/** Tracks PPCB failed-over partition counts per container as sparse Micrometer gauges. */
public final class PerPartitionCircuitBreakerMetrics implements AutoCloseable {
    private static final Logger LOGGER = LoggerFactory.getLogger(PerPartitionCircuitBreakerMetrics.class);
    private static final Object REGISTRY_LOCK = new Object();

    private final MeterRegistry registry;
    private final Tag clientTag;
    private final String escapedAccount;
    private final RxCollectionCache collectionCache;
    private final CosmosClientTelemetryConfig telemetryConfig;
    private final ConcurrentHashMap<String, ContainerGauge> gaugesByContainer = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, String> ridToContainer = new ConcurrentHashMap<>();
    private volatile boolean closed;

    public PerPartitionCircuitBreakerMetrics(MeterRegistry registry, Tag clientTag, String account,
                                             RxCollectionCache collectionCache,
                                             CosmosClientTelemetryConfig telemetryConfig) {
        this.registry = registry;
        this.clientTag = clientTag;
        this.escapedAccount = account == null ? "NONE" : ClientTelemetryMetrics.escape(account);
        this.collectionCache = collectionCache;
        this.telemetryConfig = telemetryConfig;
    }

    private static ImplementationBridgeHelpers.CosmosClientTelemetryConfigHelper.CosmosClientTelemetryConfigAccessor telemetryConfigAccessor() {
        return ImplementationBridgeHelpers.CosmosClientTelemetryConfigHelper.getCosmosClientTelemetryConfigAccessor();
    }

    void increment(String collectionRid) {
        if (this.closed || collectionRid == null || this.registry == null || this.clientTag == null) {
            return;
        }
        try {
            if (!this.isEnabled()) {
                return;
            }
            String container = this.getCachedContainerTag(collectionRid);
            if (container == null) {
                return;
            }
            ContainerGauge entry = this.getOrRegisterGauge(container);
            if (entry != null && !this.closed) {
                entry.count.incrementAndGet();
            }
        } catch (Exception e) {
            LOGGER.warn("Could not update the PPCB failed-over partitions gauge", e);
        }
    }

    void decrement(String collectionRid) {
        if (this.closed || collectionRid == null || this.registry == null) {
            return;
        }
        try {
            if (!this.isEnabled()) {
                return;
            }
            String container = this.ridToContainer.get(collectionRid);
            if (container == null) {
                container = this.getCachedContainerTag(collectionRid);
            }
            if (container != null) {
                ContainerGauge entry = this.gaugesByContainer.get(container);
                if (entry != null) {
                    entry.count.updateAndGet(value -> value > 0 ? value - 1 : 0);
                }
            }
        } catch (Exception e) {
            LOGGER.warn("Could not update the PPCB failed-over partitions gauge", e);
        }
    }

    synchronized void reset(boolean breakerEnabled) {
        if (this.closed) {
            return;
        }
        try {
            if (!breakerEnabled) {
                this.removeGauges();
            } else {
                this.gaugesByContainer.values().forEach(entry -> entry.count.set(0));
                this.ridToContainer.clear();
            }
        } catch (Exception e) {
            LOGGER.warn("Could not reset the PPCB failed-over partitions gauges", e);
        }
    }

    private boolean isEnabled() {
        if (this.closed) {
            return false;
        }
        boolean enabled = this.isMeterEnabled();
        if (!enabled && !this.gaugesByContainer.isEmpty()) {
            synchronized (this) {
                if (!this.closed && !this.isMeterEnabled()) {
                    this.removeGauges();
                }
            }
        }
        return enabled;
    }

    private boolean isMeterEnabled() {
        if (this.telemetryConfig == null) {
            return false;
        }
        EnumSet<MetricCategory> categories = telemetryConfigAccessor().getMetricCategories(this.telemetryConfig);
        return categories != null
            && categories.contains(MetricCategory.OperationSummary)
            && telemetryConfigAccessor().getMeterOptions(
                this.telemetryConfig,
                CosmosMetricName.PPCB_FAILED_OVER_PARTITIONS).isEnabled();
    }

    private String getCachedContainerTag(String collectionRid) {
        if (this.collectionCache == null) {
            return null;
        }
        DocumentCollection collection = this.collectionCache.getCachedCollectionAtNameOfRid(collectionRid);
        if (collection == null || !collectionRid.equals(collection.getResourceId())) {
            return null;
        }
        return this.ridToContainer.computeIfAbsent(collectionRid, ignored -> this.formatContainerTag(collection));
    }

    private String formatContainerTag(DocumentCollection collection) {
        String path = PathsHelper.getCollectionPath(collection.getAltLink());
        if (path == null) {
            return null;
        }
        // Collection altLink format: dbs/<databaseId>/colls/<containerId>
        String[] segments = path.split("/");
        if (segments.length != 4 || segments[1].isEmpty() || segments[3].isEmpty()) {
            return null;
        }
        return this.escapedAccount
            + "/" + ClientTelemetryMetrics.escape(segments[1])
            + "/" + ClientTelemetryMetrics.escape(segments[3]);
    }

    private ContainerGauge getOrRegisterGauge(String container) {
        ContainerGauge existing = this.gaugesByContainer.get(container);
        if (existing != null) {
            return existing;
        }
        synchronized (this) {
            if (this.closed || !this.isMeterEnabled()) {
                return null;
            }
            existing = this.gaugesByContainer.get(container);
            if (existing != null) {
                return existing;
            }
            AtomicLong counter = new AtomicLong();
            Gauge gauge = null;
            String name = CosmosMetricName.PPCB_FAILED_OVER_PARTITIONS.toString();
            Tags tags = Tags.of(this.clientTag, Tag.of(TagName.Container.toString(), container));
            // Duplicate caller-supplied correlation IDs must not give two clients ownership of one gauge.
            synchronized (REGISTRY_LOCK) {
                if (this.registry.find(name).tags(tags).gauge() == null) {
                    gauge = Gauge.builder(name, counter, AtomicLong::get)
                        .description("Number of partition ranges with at least one unavailable region in PPCB")
                        .baseUnit("count").tags(tags).register(this.registry);
                }
            }
            ContainerGauge created = new ContainerGauge(counter, gauge);
            this.gaugesByContainer.put(container, created);
            return created;
        }
    }

    private void removeGauges() {
        try {
            synchronized (REGISTRY_LOCK) {
                this.gaugesByContainer.values().forEach(entry -> {
                    if (entry.gauge != null) {
                        this.registry.remove(entry.gauge);
                    }
                });
            }
        } catch (Exception e) {
            LOGGER.warn("Could not remove the PPCB failed-over partitions gauges", e);
        } finally {
            this.gaugesByContainer.clear();
            this.ridToContainer.clear();
        }
    }

    @Override
    public synchronized void close() {
        this.closed = true;
        this.removeGauges();
    }

    private static final class ContainerGauge {
        private final AtomicLong count;
        private final Gauge gauge;

        private ContainerGauge(AtomicLong count, Gauge gauge) {
            this.count = count;
            this.gauge = gauge;
        }
    }
}
