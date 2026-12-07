// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.cosmos.implementation.perPartitionCircuitBreaker;

import com.azure.cosmos.implementation.DocumentCollection;
import com.azure.cosmos.implementation.caches.RxCollectionCache;
import com.azure.cosmos.models.CosmosClientTelemetryConfig;
import com.azure.cosmos.models.CosmosMetricName;
import com.azure.cosmos.models.CosmosMicrometerMeterOptions;
import com.azure.cosmos.models.CosmosMicrometerMetricsOptions;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.Tag;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.mockito.Mockito;
import org.testng.annotations.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

public class PerPartitionCircuitBreakerMetricsTest {
    private static final String NAME = CosmosMetricName.PPCB_FAILED_OVER_PARTITIONS.toString();

    private static DocumentCollection collection(String rid) {
        DocumentCollection collection = new DocumentCollection();
        collection.setResourceId(rid);
        collection.setAltLink("dbs/" + rid + "/colls/orders");
        return collection;
    }

    private static CosmosClientTelemetryConfig telemetryConfig(SimpleMeterRegistry registry, CosmosMicrometerMetricsOptions options) {
        return new CosmosClientTelemetryConfig().metricsOptions(options.meterRegistry(registry).setEnabled(true));
    }

    @Test(groups = "unit")
    public void runningCountsOwnSparseGaugesUntilClose() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        CosmosMicrometerMetricsOptions firstOptions = new CosmosMicrometerMetricsOptions();
        RxCollectionCache firstCache = Mockito.mock(RxCollectionCache.class);
        Mockito.when(firstCache.getCachedCollectionAtNameOfRid(Mockito.anyString())).thenAnswer(invocation -> {
            String rid = invocation.getArgument(0);
            return "unknown".equals(rid) ? null : collection(rid);
        });
        RxCollectionCache secondCache = Mockito.mock(RxCollectionCache.class);
        Mockito.when(secondCache.getCachedCollectionAtNameOfRid(Mockito.anyString()))
            .thenAnswer(invocation -> collection(invocation.getArgument(0)));

        try (PerPartitionCircuitBreakerMetrics first = new PerPartitionCircuitBreakerMetrics(registry, Tag.of("ClientCorrelationId", "a"), "account",
                 firstCache, telemetryConfig(registry, firstOptions));
             PerPartitionCircuitBreakerMetrics second = new PerPartitionCircuitBreakerMetrics(registry, Tag.of("ClientCorrelationId", "b"), "account",
                 secondCache, telemetryConfig(registry, new CosmosMicrometerMetricsOptions()))) {
            assertThat(registry.getMeters()).isEmpty();

            AtomicLong firstDb = new AtomicLong(2);
            AtomicLong firstDb2 = new AtomicLong(1);
            AtomicLong unknown = new AtomicLong(1);
            AtomicLong secondDb = new AtomicLong(1);
            first.ensureGaugeRegistered("db", firstDb);
            first.ensureGaugeRegistered("db2", firstDb2);
            first.ensureGaugeRegistered("unknown", unknown);
            second.ensureGaugeRegistered("db", secondDb);

            Gauge gauge = registry.get(NAME).tags("ClientCorrelationId", "a", "Container", "account/db/orders").gauge();
            assertThat(gauge.getId().getBaseUnit()).isEqualTo("count");
            assertThat(gauge.getId().getTags()).hasSize(2);
            assertThat(gauge.value()).isEqualTo(2);
            assertThat(registry.get(NAME).tag("Container", "account/db2/orders").gauge().value()).isEqualTo(1);
            assertThat(registry.getMeters()).hasSize(3);

            firstDb.decrementAndGet();
            assertThat(gauge.value()).isEqualTo(1);
            firstDb.decrementAndGet();
            assertThat(gauge.value()).isZero();
            firstDb.set(-1); // negative values are clamped on read
            assertThat(gauge.value()).isZero();
            firstDb.set(100_000);
            assertThat(gauge.value()).isEqualTo(100_000);
            assertThat(registry.getMeters()).hasSize(3);

            // Disabling dynamically removes only this client's gauges even on a recovery refresh.
            firstOptions.configureMeter(
                CosmosMetricName.PPCB_FAILED_OVER_PARTITIONS,
                new CosmosMicrometerMeterOptions().setEnabled(false));
            first.refreshEnabledState();
            assertThat(registry.getMeters()).hasSize(1);
            assertThat(registry.get(NAME).tag("ClientCorrelationId", "b").gauge().value()).isEqualTo(1);
        } finally {
            registry.close();
        }
    }

    @Test(groups = "unit")
    public void staleOrRecreatedContainerRidIsIgnored() {
        DocumentCollection old = collection("old");
        AtomicReference<DocumentCollection> binding = new AtomicReference<>(old);
        RxCollectionCache cache = Mockito.mock(RxCollectionCache.class);
        Mockito.when(cache.getCachedCollectionAtNameOfRid(Mockito.anyString())).thenAnswer(ignored -> binding.get());
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        try (PerPartitionCircuitBreakerMetrics metrics = new PerPartitionCircuitBreakerMetrics(registry, Tag.of("ClientCorrelationId", "a"), "account",
                 cache, telemetryConfig(registry, new CosmosMicrometerMetricsOptions()))) {
            AtomicLong oldCounter = new AtomicLong(1);
            metrics.ensureGaugeRegistered("old", oldCounter);
            Gauge gauge = registry.get(NAME).gauge();
            assertThat(gauge.value()).isEqualTo(1);

            DocumentCollection replacement = collection("new");
            replacement.setAltLink(old.getAltLink());
            binding.set(replacement);
            // Stale RID cannot rebind or overwrite once cache points to replacement.
            metrics.ensureGaugeRegistered("old", new AtomicLong(5));
            assertThat(gauge.value()).isEqualTo(1);

            // Replacement RID binds to its own fresh counter even if oldCounter never recovered;
            // late decrements on oldCounter do not affect the replacement's gauge.
            AtomicLong newCounter = new AtomicLong(1);
            metrics.ensureGaugeRegistered("new", newCounter);
            assertThat(gauge.value()).isEqualTo(1);
            oldCounter.decrementAndGet();
            assertThat(gauge.value()).isEqualTo(1);
            newCounter.decrementAndGet();
            assertThat(gauge.value()).isZero();
            assertThat(registry.getMeters()).hasSize(1);
        } finally {
            registry.close();
        }
    }

    @Test(groups = "unit")
    public void resetAndCloseUpdateOrRemoveMeters() {
        RxCollectionCache cache = Mockito.mock(RxCollectionCache.class);
        Mockito.when(cache.getCachedCollectionAtNameOfRid(Mockito.anyString()))
            .thenAnswer(invocation -> collection(invocation.getArgument(0)));
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        try (PerPartitionCircuitBreakerMetrics metrics = new PerPartitionCircuitBreakerMetrics(registry, Tag.of("ClientCorrelationId", "a"), "account",
                 cache, telemetryConfig(registry, new CosmosMicrometerMetricsOptions()))) {
            AtomicLong beforeReset = new AtomicLong(1);
            metrics.ensureGaugeRegistered("rid", beforeReset);
            Gauge gauge = registry.get(NAME).gauge();
            assertThat(gauge.value()).isEqualTo(1);

            metrics.reset(true);
            assertThat(gauge.value()).isZero();
            assertThat(registry.get(NAME).gauge()).isSameAs(gauge);
            // Mutating the old detached counter does not affect the reset gauge.
            beforeReset.incrementAndGet();
            assertThat(gauge.value()).isZero();

            AtomicLong afterReset = new AtomicLong(1);
            metrics.ensureGaugeRegistered("rid", afterReset);
            assertThat(gauge.value()).isEqualTo(1);
            metrics.reset(false);
            assertThat(registry.getMeters()).isEmpty();

            metrics.ensureGaugeRegistered("rid", new AtomicLong(1));
            assertThat(registry.getMeters()).isEmpty();

            metrics.reset(true);
            metrics.ensureGaugeRegistered("rid", new AtomicLong(1));
            assertThat(registry.get(NAME).gauge().value()).isEqualTo(1);
            metrics.close();
            assertThat(registry.getMeters()).isEmpty();
            metrics.ensureGaugeRegistered("rid", new AtomicLong(1));
            assertThat(registry.getMeters()).isEmpty();
        } finally {
            registry.close();
        }
    }

    @Test(groups = "unit")
    public void registrationPausedBeforeBindDoesNotLeakAfterDisableOrReset() throws Exception {
        for (int mode = 0; mode < 3; mode++) {
            CountDownLatch enteredCacheLookup = new CountDownLatch(1);
            CountDownLatch releaseCacheLookup = new CountDownLatch(1);
            RxCollectionCache cache = Mockito.mock(RxCollectionCache.class);
            Mockito.when(cache.getCachedCollectionAtNameOfRid("db")).thenAnswer(invocation -> {
                enteredCacheLookup.countDown();
                assertThat(releaseCacheLookup.await(5, TimeUnit.SECONDS)).isTrue();
                return collection("db");
            });

            SimpleMeterRegistry registry = new SimpleMeterRegistry();
            CosmosMicrometerMetricsOptions options = new CosmosMicrometerMetricsOptions();
            try (PerPartitionCircuitBreakerMetrics metrics = new PerPartitionCircuitBreakerMetrics(
                registry, Tag.of("ClientCorrelationId", "a"), "account", cache, telemetryConfig(registry, options))) {

                AtomicReference<Throwable> workerError = new AtomicReference<>();
                Thread worker = new Thread(() -> {
                    try {
                        metrics.ensureGaugeRegistered("db", new AtomicLong(1));
                    } catch (Throwable t) {
                        workerError.set(t);
                    }
                });
                worker.start();
                try {
                    assertThat(enteredCacheLookup.await(5, TimeUnit.SECONDS)).isTrue();
                    if (mode == 0) {
                        options.configureMeter(
                            CosmosMetricName.PPCB_FAILED_OVER_PARTITIONS,
                            new CosmosMicrometerMeterOptions().setEnabled(false));
                    } else if (mode == 1) {
                        metrics.reset(false);
                    } else {
                        metrics.reset(true);
                    }
                } finally {
                    releaseCacheLookup.countDown();
                }
                worker.join(5_000);
                assertThat(worker.isAlive()).isFalse();
                assertThat(workerError.get()).isNull();
                assertThat(registry.getMeters()).isEmpty();
            } finally {
                registry.close();
            }
        }
    }

    @Test(groups = "unit")
    public void duplicateClientCorrelationIdOnSharedRegistrySuffixesAndIsolatesLifecycle() {
        RxCollectionCache cache = Mockito.mock(RxCollectionCache.class);
        Mockito.when(cache.getCachedCollectionAtNameOfRid(Mockito.anyString()))
            .thenAnswer(invocation -> collection(invocation.getArgument(0)));
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        CosmosClientTelemetryConfig config = telemetryConfig(registry, new CosmosMicrometerMetricsOptions());
        Tag duplicateTag = Tag.of("ClientCorrelationId", "dup");

        PerPartitionCircuitBreakerMetrics first = new PerPartitionCircuitBreakerMetrics(
            registry, duplicateTag, "account", cache, config);
        PerPartitionCircuitBreakerMetrics second = new PerPartitionCircuitBreakerMetrics(
            registry, duplicateTag, "account", cache, config);
        PerPartitionCircuitBreakerMetrics secondLive = null;
        PerPartitionCircuitBreakerMetrics third = null;
        PerPartitionCircuitBreakerMetrics fourth = null;
        try {
            // First keeps "dup", second gets suffixed "dup_2"; both track independent counts.
            AtomicLong firstCounter = new AtomicLong(2);
            AtomicLong secondCounter = new AtomicLong(1);
            first.ensureGaugeRegistered("db", firstCounter);
            second.ensureGaugeRegistered("db", secondCounter);

            Gauge firstGauge = registry.get(NAME)
                .tags("ClientCorrelationId", "dup", "Container", "account/db/orders").gauge();
            Gauge secondGauge = registry.get(NAME)
                .tags("ClientCorrelationId", "dup_2", "Container", "account/db/orders").gauge();
            assertThat(firstGauge.value()).isEqualTo(2);
            assertThat(secondGauge.value()).isEqualTo(1);
            assertThat(registry.getMeters()).hasSize(2);

            // Closing second removes only its gauge and leaves first live and updating.
            second.close();
            assertThat(registry.find(NAME).tag("ClientCorrelationId", "dup_2").gauges()).isEmpty();
            assertThat(firstGauge.value()).isEqualTo(2);
            firstCounter.incrementAndGet();
            assertThat(firstGauge.value()).isEqualTo(3);

            // A new duplicate claims the freed suffix; closing first leaves it intact.
            secondLive = new PerPartitionCircuitBreakerMetrics(registry, duplicateTag, "account", cache, config);
            AtomicLong secondLiveCounter = new AtomicLong(1);
            secondLive.ensureGaugeRegistered("db", secondLiveCounter);
            Gauge secondLiveGauge = registry.get(NAME)
                .tags("ClientCorrelationId", "dup_2", "Container", "account/db/orders").gauge();
            assertThat(secondLiveGauge.value()).isEqualTo(1);

            first.close();
            assertThat(registry.find(NAME).tag("ClientCorrelationId", "dup").gauges()).isEmpty();
            assertThat(secondLiveGauge.value()).isEqualTo(1);
            secondLiveCounter.incrementAndGet();
            assertThat(secondLiveGauge.value()).isEqualTo(2);

            // Third reclaims "dup" cleanly without colliding with secondLive ("dup_2").
            third = new PerPartitionCircuitBreakerMetrics(registry, duplicateTag, "account", cache, config);
            third.ensureGaugeRegistered("db", new AtomicLong(1));
            Gauge thirdGauge = registry.get(NAME)
                .tags("ClientCorrelationId", "dup", "Container", "account/db/orders").gauge();
            assertThat(thirdGauge.value()).isEqualTo(1);
            assertThat(secondLiveGauge.value()).isEqualTo(2);

            // Double-closing first must not release third's reclaimed "dup" claim.
            first.close();
            assertThat(thirdGauge.value()).isEqualTo(1);
            fourth = new PerPartitionCircuitBreakerMetrics(registry, duplicateTag, "account", cache, config);
            fourth.ensureGaugeRegistered("db", new AtomicLong(1));
            Gauge fourthGauge = registry.get(NAME)
                .tags("ClientCorrelationId", "dup_3", "Container", "account/db/orders").gauge();
            assertThat(fourthGauge.value()).isEqualTo(1);
            assertThat(registry.getMeters()).hasSize(3);
        } finally {
            first.close();
            second.close();
            if (secondLive != null) {
                secondLive.close();
            }
            if (third != null) {
                third.close();
            }
            if (fourth != null) {
                fourth.close();
            }
            assertThat(registry.getMeters()).isEmpty();
            registry.close();
        }
    }

    @Test(groups = "unit")
    public void metricsFailuresAreBestEffortAndNeverThrow() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        RxCollectionCache failingCache = Mockito.mock(RxCollectionCache.class);
        Mockito.when(failingCache.getCachedCollectionAtNameOfRid(Mockito.anyString()))
            .thenThrow(new IllegalStateException("cache failure"));
        try (PerPartitionCircuitBreakerMetrics failingLookup = new PerPartitionCircuitBreakerMetrics(registry,
                 Tag.of("ClientCorrelationId", "a"), "account",
                 failingCache, telemetryConfig(registry, new CosmosMicrometerMetricsOptions()));
             PerPartitionCircuitBreakerMetrics nullDependencies = new PerPartitionCircuitBreakerMetrics(registry,
                 Tag.of("ClientCorrelationId", "b"), null, null, null)) {
            failingLookup.ensureGaugeRegistered("rid", new AtomicLong(1));
            failingLookup.refreshEnabledState();
            failingLookup.reset(true);
            failingLookup.reset(false);

            nullDependencies.ensureGaugeRegistered("rid", new AtomicLong(1));
            nullDependencies.refreshEnabledState();
            nullDependencies.reset(true);
            nullDependencies.reset(false);
            assertThat(registry.getMeters()).isEmpty();
        } finally {
            registry.close();
        }
    }
}
