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
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Function;

/** Publishes completed PPCB sweep counts as sparse per-container gauges. */
public final class PerPartitionCircuitBreakerMetrics implements AutoCloseable {
    private static final Logger LOGGER = LoggerFactory.getLogger(PerPartitionCircuitBreakerMetrics.class);
    private final MeterRegistry registry;
    private final Tag clientTag;
    private final String account;
    private final Function<String, DocumentCollection> currentCollection;
    private final BooleanSupplier meterEnabled;
    private final Map<String, Gauge> owned = new HashMap<>();
    private volatile Map<String, Reading> counts = Collections.emptyMap();
    private long generation;
    private boolean closed;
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

    static final class Sweep {
        private final long generation;
        private final Map<String, long[]> byRid = new HashMap<>();
        private boolean incomplete;

        private Sweep(long generation) {
            this.generation = generation;
        }

        void count(String rid) {
            byRid.computeIfAbsent(rid, ignored -> new long[1])[0]++;
        }

        void invalidate() {
            incomplete = true;
        }
    }

    synchronized Sweep beginSweep(boolean breakerEnabled) {
        if (closed) {
            return null;
        }
        boolean enabled;
        try {
            enabled = breakerEnabled && meterEnabled.getAsBoolean();
        } catch (RuntimeException e) {
            warn(e);
            return null;
        }
        if (!enabled) {
            if (!owned.isEmpty() || !counts.isEmpty()) {
                removeGauges();
            }
            return null;
        }
        return new Sweep(generation);
    }

    synchronized void complete(Sweep sweep) {
        if (closed || sweep.incomplete || generation != sweep.generation) {
            return;
        }
        try {
            publish(sweep);
        } catch (RuntimeException e) {
            warn(e);
        }
    }

    synchronized void reset(boolean breakerEnabled) {
        generation++;
        if (!breakerEnabled) {
            removeGauges();
        }
    }

    private void publish(Sweep sweep) {
        Map<String, Reading> next = new HashMap<>();
        Set<String> unresolved = new HashSet<>();
        for (Map.Entry<String, long[]> entry : sweep.byRid.entrySet()) {
            String rid = entry.getKey();
            DocumentCollection collection = currentCollection.apply(rid);
            if (collection != null && !rid.equals(collection.getResourceId())) {
                continue;
            }
            String path = collection == null ? null : PathsHelper.getCollectionPath(collection.getAltLink());
            if (path == null) {
                unresolved.add(rid);
                continue;
            }
            String[] parts = path.split("/");
            if (parts.length != 4 || !Paths.DATABASES_PATH_SEGMENT.equals(parts[0])
                || !Paths.COLLECTIONS_PATH_SEGMENT.equals(parts[2]) || parts[1].isEmpty() || parts[3].isEmpty()) {
                unresolved.add(rid);
                continue;
            }
            String container = ClientTelemetryMetrics.containerTagValue(account, parts[1], parts[3]);
            next.put(container, new Reading(rid, entry.getValue()[0]));
        }
        // A metadata refresh in flight is not a recovery. A newly resolved RID takes precedence at the same name.
        if (!unresolved.isEmpty()) {
            counts.forEach((container, reading) -> {
                if (unresolved.contains(reading.rid)) {
                    next.putIfAbsent(container, reading);
                }
            });
        }
        counts = next;
        for (String container : next.keySet()) {
            if (!owned.containsKey(container)) {
                String name = CosmosMetricName.PPCB_FAILED_OVER_PARTITIONS.toString();
                Tags tags = Tags.of(clientTag, Tag.of(TagName.Container.toString(), container));
                // Duplicate caller-supplied correlation IDs must not give two clients ownership of one gauge.
                synchronized (registry) {
                    if (registry.find(name).tags(tags).gauge() == null) {
                        Gauge gauge = Gauge.builder(name, this, metrics -> metrics.value(container))
                            .description("Partition ranges with at least one unavailable region in the last PPCB sweep")
                            .baseUnit("count").tags(tags).register(registry);
                        owned.put(container, gauge);
                    }
                }
            }
        }
    }

    private long value(String container) {
        Reading reading = counts.get(container);
        return reading == null ? 0 : reading.count;
    }

    private static final class Reading {
        private final String rid;
        private final long count;

        private Reading(String rid, long count) {
            this.rid = rid;
            this.count = count;
        }
    }

    private void warn(RuntimeException e) {
        long now = System.currentTimeMillis();
        if (now >= nextWarning) {
            nextWarning = now + Duration.ofMinutes(1).toMillis();
            LOGGER.warn("Could not publish the PPCB gauge snapshot", e);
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
            counts = Collections.emptyMap();
        }
    }

    @Override
    public synchronized void close() {
        closed = true;
        generation++;
        removeGauges();
    }
}
