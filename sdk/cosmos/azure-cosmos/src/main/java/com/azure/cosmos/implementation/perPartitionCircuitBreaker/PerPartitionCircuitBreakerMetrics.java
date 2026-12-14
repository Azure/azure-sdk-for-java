// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.cosmos.implementation.perPartitionCircuitBreaker;

import com.azure.cosmos.implementation.DocumentCollection;
import com.azure.cosmos.implementation.ImplementationBridgeHelpers;
import com.azure.cosmos.implementation.PathsHelper;
import com.azure.cosmos.implementation.caches.RxCollectionCache;
import com.azure.cosmos.implementation.clienttelemetry.ClientCorrelationTagClaimRegistry;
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
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

/** Tracks PPCB failed-over partition counts per container as sparse Micrometer gauges. */
public final class PerPartitionCircuitBreakerMetrics implements AutoCloseable {
    private static final Logger LOGGER = LoggerFactory.getLogger(PerPartitionCircuitBreakerMetrics.class);
    private static final ClientCorrelationTagClaimRegistry CLAIM_REGISTRY = new ClientCorrelationTagClaimRegistry();

    private final MeterRegistry registry;
    private final ClientCorrelationTagClaimRegistry.Claim tagClaim;
    private final Tag clientTag;
    private final String escapedAccount;
    private final RxCollectionCache collectionCache;
    private final CosmosClientTelemetryConfig telemetryConfig;
    private final ConcurrentHashMap<String, ContainerGauge> gaugesByContainer = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, String> ridToContainer = new ConcurrentHashMap<>();
    private final AtomicReference<Map<String, AtomicLong>> failedOverCountByCollectionRid = new AtomicReference<>();
    private volatile boolean breakerEnabled = true;
    private volatile boolean closed;

    public PerPartitionCircuitBreakerMetrics(MeterRegistry registry, Tag clientTag, String account,
                                             RxCollectionCache collectionCache,
                                             CosmosClientTelemetryConfig telemetryConfig) {
        this.registry = registry;
        this.tagClaim = CLAIM_REGISTRY.claim(registry, clientTag, this);
        this.clientTag = this.tagClaim != null ? this.tagClaim.getTag() : clientTag;
        this.escapedAccount = account == null ? "NONE" : ClientTelemetryMetrics.escape(account);
        this.collectionCache = collectionCache;
        this.telemetryConfig = telemetryConfig;
    }

    void bindCounterSource(Map<String, AtomicLong> failedOverCountByCollectionRid) {
        this.failedOverCountByCollectionRid.set(failedOverCountByCollectionRid);
    }

    private static ImplementationBridgeHelpers.CosmosClientTelemetryConfigHelper.CosmosClientTelemetryConfigAccessor telemetryConfigAccessor() {
        return ImplementationBridgeHelpers.CosmosClientTelemetryConfigHelper.getCosmosClientTelemetryConfigAccessor();
    }

    void ensureGaugeRegistered(String collectionRid) {
        if (this.closed || !this.breakerEnabled || collectionRid == null
            || this.registry == null || this.clientTag == null) {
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
            this.bindGauge(container, collectionRid);
        } catch (Exception e) {
            LOGGER.warn("Could not update the PPCB failed-over partitions gauge", e);
        }
    }

    void refreshEnabledState() {
        if (this.closed || this.registry == null) {
            return;
        }
        try {
            this.isEnabled();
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

    private boolean hasTrackedCounter(String collectionRid) {
        Map<String, AtomicLong> counts = this.failedOverCountByCollectionRid.get();
        return counts != null && counts.containsKey(collectionRid);
    }

    private void bindGauge(String container, String collectionRid) {
        ContainerGauge existing = this.gaugesByContainer.get(container);
        if (existing != null) {
            if (!this.closed && this.breakerEnabled && this.hasTrackedCounter(collectionRid)) {
                existing.rid = collectionRid;
            }
            return;
        }
        ContainerGauge entry = this.gaugesByContainer.computeIfAbsent(container, key -> {
            if (this.closed || !this.breakerEnabled || !this.isMetricEnabled() || !this.hasTrackedCounter(collectionRid)) {
                return null;
            }
            ContainerGauge created = new ContainerGauge(this.failedOverCountByCollectionRid, collectionRid);
            created.gauge = Gauge.builder(
                    CosmosMetricName.PPCB_FAILED_OVER_PARTITIONS.toString(),
                    created,
                    ContainerGauge::readCount)
                .description("Number of partition ranges with at least one unavailable region in PPCB")
                .baseUnit("count")
                .tags(Tags.of(this.clientTag, Tag.of(TagName.Container.toString(), key)))
                .register(this.registry);
            if (this.tagClaim != null && created.gauge != null) {
                this.tagClaim.recordMeterId(created.gauge.getId());
            }
            return created;
        });
        if (entry != null && (this.closed || !this.breakerEnabled || !this.isMetricEnabled())) {
            if (this.gaugesByContainer.remove(container, entry)) {
                this.registry.remove(entry.gauge);
                if (this.tagClaim != null && entry.gauge != null) {
                    this.tagClaim.forgetMeterId(entry.gauge.getId());
                }
            }
            return;
        }
        if (entry != null && this.hasTrackedCounter(collectionRid)) {
            entry.rid = collectionRid;
        }
    }

    private void removeGauges() {
        try {
            for (String container : this.gaugesByContainer.keySet()) {
                this.gaugesByContainer.computeIfPresent(container, (key, entry) -> {
                    this.registry.remove(entry.gauge);
                    if (this.tagClaim != null && entry.gauge != null) {
                        this.tagClaim.forgetMeterId(entry.gauge.getId());
                    }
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
            if (this.tagClaim != null) {
                this.tagClaim.release();
            }
        }
    }

    private static final class ContainerGauge {
        private final AtomicReference<Map<String, AtomicLong>> counterSourceRef;
        private volatile String rid;
        private volatile Gauge gauge;

        private ContainerGauge(AtomicReference<Map<String, AtomicLong>> counterSourceRef, String rid) {
            this.counterSourceRef = counterSourceRef;
            this.rid = rid;
        }

        private double readCount() {
            Map<String, AtomicLong> counts = this.counterSourceRef.get();
            String currentRid = this.rid;
            if (counts == null || currentRid == null) {
                return 0.0d;
            }
            AtomicLong counter = counts.get(currentRid);
            return counter == null ? 0.0d : (double) Math.max(0L, counter.get());
        }
    }
}
