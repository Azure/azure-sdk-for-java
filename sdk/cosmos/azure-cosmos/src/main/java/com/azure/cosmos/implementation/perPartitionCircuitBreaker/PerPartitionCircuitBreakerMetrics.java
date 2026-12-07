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
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/** Tracks PPCB failed-over partition counts per container as sparse Micrometer gauges. */
public final class PerPartitionCircuitBreakerMetrics implements AutoCloseable {
    private static final Logger LOGGER = LoggerFactory.getLogger(PerPartitionCircuitBreakerMetrics.class);
    private static final Object ACTIVE_CLAIMS_LOCK = new Object();
    private static final Map<MeterRegistry, Set<String>> ACTIVE_CLAIMS_BY_REGISTRY = new IdentityHashMap<>();

    private final MeterRegistry registry;
    private final Tag clientTag;
    private final String escapedAccount;
    private final RxCollectionCache collectionCache;
    private final CosmosClientTelemetryConfig telemetryConfig;
    private final ConcurrentHashMap<String, ContainerGauge> gaugesByContainer = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, String> ridToContainer = new ConcurrentHashMap<>();
    private volatile boolean breakerEnabled = true;
    private volatile boolean closed;

    public PerPartitionCircuitBreakerMetrics(MeterRegistry registry, Tag clientTag, String account,
                                             RxCollectionCache collectionCache,
                                             CosmosClientTelemetryConfig telemetryConfig) {
        this.registry = registry;
        this.clientTag = claimClientTag(registry, clientTag);
        this.escapedAccount = account == null ? "NONE" : ClientTelemetryMetrics.escape(account);
        this.collectionCache = collectionCache;
        this.telemetryConfig = telemetryConfig;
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
            int suffix = 2;
            String candidate = requestedValue + "_" + suffix;
            while (!claimed.add(candidate)) {
                suffix++;
                candidate = requestedValue + "_" + suffix;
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

    private static ImplementationBridgeHelpers.CosmosClientTelemetryConfigHelper.CosmosClientTelemetryConfigAccessor telemetryConfigAccessor() {
        return ImplementationBridgeHelpers.CosmosClientTelemetryConfigHelper.getCosmosClientTelemetryConfigAccessor();
    }

    void increment(String collectionRid) {
        if (this.closed || !this.breakerEnabled || collectionRid == null || this.registry == null || this.clientTag == null) {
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
            ContainerGauge entry = this.getOrRegisterGauge(container, collectionRid);
            if (entry != null && !this.closed && this.breakerEnabled) {
                entry.count.incrementAndGet();
            }
        } catch (Exception e) {
            LOGGER.warn("Could not update the PPCB failed-over partitions gauge", e);
        }
    }

    void decrement(String collectionRid) {
        if (this.closed || !this.breakerEnabled || collectionRid == null || this.registry == null || this.clientTag == null) {
            return;
        }
        try {
            if (!this.isEnabled()) {
                return;
            }
            String container = this.ridToContainer.get(collectionRid);
            boolean verifiedCurrentRid = false;
            if (container == null) {
                container = this.getCachedContainerTag(collectionRid);
                verifiedCurrentRid = container != null;
            }
            if (container == null) {
                return;
            }
            ContainerGauge entry = this.gaugesByContainer.get(container);
            if (entry == null && verifiedCurrentRid) {
                entry = this.getOrRegisterGauge(container, collectionRid);
            }
            if (entry != null && collectionRid.equals(entry.activeRid) && !this.closed && this.breakerEnabled) {
                entry.count.decrementAndGet();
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
            this.breakerEnabled = breakerEnabled;
            if (!breakerEnabled) {
                this.removeGauges();
            } else {
                this.gaugesByContainer.values().forEach(entry -> entry.count = new AtomicLong(0));
                this.ridToContainer.clear();
            }
        } catch (Exception e) {
            LOGGER.warn("Could not reset the PPCB failed-over partitions gauges", e);
        }
    }

    private boolean isMetricEnabled() {
        if (this.closed || !this.breakerEnabled || this.telemetryConfig == null) {
            return false;
        }
        EnumSet<MetricCategory> categories = telemetryConfigAccessor().getMetricCategories(this.telemetryConfig);
        return categories != null
            && categories.contains(MetricCategory.OperationSummary)
            && telemetryConfigAccessor().getMeterOptions(
                this.telemetryConfig,
                CosmosMetricName.PPCB_FAILED_OVER_PARTITIONS).isEnabled();
    }

    private boolean isEnabled() {
        boolean enabled = this.isMetricEnabled();
        if (!enabled && !this.gaugesByContainer.isEmpty()) {
            synchronized (this) {
                if (!this.closed && !this.isMetricEnabled()) {
                    this.removeGauges();
                }
            }
        }
        return enabled;
    }

    private String getCachedContainerTag(String collectionRid) {
        if (this.collectionCache == null) {
            return null;
        }
        DocumentCollection collection = this.collectionCache.getCachedCollectionAtNameOfRid(collectionRid);
        if (collection == null || !collectionRid.equals(collection.getResourceId())) {
            return null;
        }
        return this.ridToContainer.computeIfAbsent(collectionRid, ignored -> {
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
        });
    }

    private ContainerGauge getOrRegisterGauge(String container, String collectionRid) {
        ContainerGauge existing = this.gaugesByContainer.get(container);
        if (existing != null) {
            if (!collectionRid.equals(existing.activeRid)) {
                synchronized (existing) {
                    if (!collectionRid.equals(existing.activeRid)) {
                        existing.activeRid = collectionRid;
                        existing.count = new AtomicLong(0);
                    }
                }
            }
            return existing;
        }
        ContainerGauge entry = this.gaugesByContainer.computeIfAbsent(container, key -> {
            if (this.closed || !this.breakerEnabled || !this.isMetricEnabled()) {
                return null;
            }
            ContainerGauge created = new ContainerGauge(collectionRid);
            created.gauge = Gauge.builder(
                    CosmosMetricName.PPCB_FAILED_OVER_PARTITIONS.toString(),
                    created,
                    target -> Math.max(0L, target.count.get()))
                .description("Number of partition ranges with at least one unavailable region in PPCB")
                .baseUnit("count")
                .tags(Tags.of(this.clientTag, Tag.of(TagName.Container.toString(), key)))
                .register(this.registry);
            return created;
        });
        if (entry != null && (this.closed || !this.breakerEnabled || !this.isMetricEnabled())) {
            if (this.gaugesByContainer.remove(container, entry)) {
                this.registry.remove(entry.gauge);
            }
            return null;
        }
        return entry;
    }

    private void removeGauges() {
        try {
            for (String container : this.gaugesByContainer.keySet()) {
                this.gaugesByContainer.computeIfPresent(container, (key, entry) -> {
                    this.registry.remove(entry.gauge);
                    return null;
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
        if (this.closed) {
            return;
        }
        this.closed = true;
        try {
            this.removeGauges();
        } finally {
            releaseClientTag(this.registry, this.clientTag);
        }
    }

    private static final class ContainerGauge {
        private volatile String activeRid;
        private volatile AtomicLong count;
        private volatile Gauge gauge;

        private ContainerGauge(String activeRid) {
            this.activeRid = activeRid;
            this.count = new AtomicLong();
        }
    }
}
