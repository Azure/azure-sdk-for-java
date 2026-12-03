// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.cosmos.implementation.perPartitionCircuitBreaker;

import com.azure.cosmos.implementation.DocumentCollection;
import com.azure.cosmos.implementation.Paths;
import com.azure.cosmos.implementation.PathsHelper;
import com.azure.cosmos.implementation.clienttelemetry.ClientTelemetryMetrics;
import com.azure.cosmos.implementation.clienttelemetry.TagName;
import com.azure.cosmos.models.CosmosMetricName;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tag;
import io.micrometer.core.instrument.Tags;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.BooleanSupplier;
import java.util.function.Function;

/** Tracks PPCB failed-over partition counts per container as sparse Micrometer gauges. */
public final class PerPartitionCircuitBreakerMetrics implements AutoCloseable {
    private static final Logger LOGGER = LoggerFactory.getLogger(PerPartitionCircuitBreakerMetrics.class);
    private final MeterRegistry registry;
    private final Tag clientTag;
    private final String account;
    private final Function<String, DocumentCollection> currentCollection;
    private final BooleanSupplier meterEnabled;
    private final Map<String, Gauge> owned = new HashMap<>();
    private final ConcurrentHashMap<String, AtomicLong> countsByContainer = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, String> ridToContainer = new ConcurrentHashMap<>();
    private volatile boolean closed;
    private long nextWarning;

    public PerPartitionCircuitBreakerMetrics(MeterRegistry registry, Tag clientTag, String account,
                                             Function<String, DocumentCollection> currentCollection,
                                             BooleanSupplier meterEnabled) {
        this.registry = registry;
        this.clientTag = clientTag;
        this.account = account;
        this.currentCollection = currentCollection;
        this.meterEnabled = meterEnabled;
    }

    boolean increment(String collectionRid) {
        if (closed || collectionRid == null) {
            return false;
        }
        try {
            if (!isEnabled()) {
                return false;
            }
            String container = resolveContainerTag(collectionRid);
            if (container == null) {
                return false;
            }
            ridToContainer.put(collectionRid, container);
            AtomicLong counter = countsByContainer.computeIfAbsent(container, ignored -> new AtomicLong());
            ensureGaugeRegistered(container, counter);
            if (closed) {
                return false;
            }
            counter.incrementAndGet();
            return true;
        } catch (RuntimeException e) {
            warn(e);
            return false;
        }
    }

    void decrement(String collectionRid) {
        if (closed || collectionRid == null) {
            return;
        }
        try {
            String container = ridToContainer.get(collectionRid);
            if (container == null) {
                container = resolveContainerTag(collectionRid);
            }
            if (container != null) {
                AtomicLong counter = countsByContainer.get(container);
                if (counter != null) {
                    counter.updateAndGet(value -> value > 0 ? value - 1 : 0);
                }
            }
        } catch (RuntimeException e) {
            warn(e);
        }
    }

    synchronized void reset(boolean breakerEnabled) {
        if (closed) {
            return;
        }
        if (!breakerEnabled) {
            removeGauges();
        } else {
            countsByContainer.values().forEach(counter -> counter.set(0));
            ridToContainer.clear();
        }
    }

    private boolean isEnabled() {
        if (closed) {
            return false;
        }
        boolean enabled = meterEnabled.getAsBoolean();
        if (!enabled && (!owned.isEmpty() || !countsByContainer.isEmpty())) {
            synchronized (this) {
                removeGauges();
            }
        }
        return enabled;
    }

    private String resolveContainerTag(String collectionRid) {
        DocumentCollection collection = currentCollection.apply(collectionRid);
        if (collection == null || !collectionRid.equals(collection.getResourceId())) {
            return null;
        }
        String path = PathsHelper.getCollectionPath(collection.getAltLink());
        if (path == null) {
            return null;
        }
        String[] parts = path.split("/");
        if (parts.length != 4 || !Paths.DATABASES_PATH_SEGMENT.equals(parts[0])
            || !Paths.COLLECTIONS_PATH_SEGMENT.equals(parts[2]) || parts[1].isEmpty() || parts[3].isEmpty()) {
            return null;
        }
        return ClientTelemetryMetrics.escape(account)
            + "/" + ClientTelemetryMetrics.escape(parts[1])
            + "/" + ClientTelemetryMetrics.escape(parts[3]);
    }

    private void ensureGaugeRegistered(String container, AtomicLong counter) {
        if (owned.containsKey(container)) {
            return;
        }
        synchronized (this) {
            if (closed || owned.containsKey(container)) {
                return;
            }
            String name = CosmosMetricName.PPCB_FAILED_OVER_PARTITIONS.toString();
            Tags tags = Tags.of(clientTag, Tag.of(TagName.Container.toString(), container));
            // Duplicate caller-supplied correlation IDs must not give two clients ownership of one gauge.
            synchronized (registry) {
                if (registry.find(name).tags(tags).gauge() == null) {
                    Gauge gauge = Gauge.builder(name, counter, AtomicLong::get)
                        .description("Number of partition ranges with at least one unavailable region in PPCB")
                        .baseUnit("count").tags(tags).register(registry);
                    owned.put(container, gauge);
                }
            }
        }
    }

    private synchronized void warn(RuntimeException e) {
        long now = System.currentTimeMillis();
        if (now >= nextWarning) {
            nextWarning = now + Duration.ofMinutes(1).toMillis();
            LOGGER.warn("Could not update the PPCB failed-over partitions gauge", e);
        }
    }

    private void removeGauges() {
        try {
            synchronized (registry) {
                owned.values().forEach(registry::remove);
            }
        } catch (RuntimeException e) {
            warn(e);
        } finally {
            owned.clear();
            countsByContainer.clear();
            ridToContainer.clear();
        }
    }

    @Override
    public synchronized void close() {
        closed = true;
        removeGauges();
    }
}
