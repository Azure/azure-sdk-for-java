// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.cosmos.implementation.perPartitionCircuitBreaker;

import com.azure.cosmos.implementation.DocumentCollection;
import com.azure.cosmos.implementation.MetadataDiagnosticsContext;
import com.azure.cosmos.implementation.caches.RxCollectionCache;
import com.azure.cosmos.models.CosmosClientTelemetryConfig;
import com.azure.cosmos.models.CosmosMetricName;
import com.azure.cosmos.models.CosmosMicrometerMeterOptions;
import com.azure.cosmos.models.CosmosMicrometerMetricsOptions;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tag;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.apache.commons.lang3.reflect.FieldUtils;
import org.mockito.Mockito;
import org.testng.annotations.Test;
import reactor.core.publisher.Mono;

import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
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

        Map<String, AtomicLong> firstCounts = new ConcurrentHashMap<>();
        Map<String, AtomicLong> secondCounts = new ConcurrentHashMap<>();
        try (PerPartitionCircuitBreakerMetrics first = new PerPartitionCircuitBreakerMetrics(registry, Tag.of("ClientCorrelationId", "a"), "account",
                 firstCache, telemetryConfig(registry, firstOptions));
             PerPartitionCircuitBreakerMetrics second = new PerPartitionCircuitBreakerMetrics(registry, Tag.of("ClientCorrelationId", "b"), "account",
                 secondCache, telemetryConfig(registry, new CosmosMicrometerMetricsOptions()))) {
            first.bindCounterSource(firstCounts);
            second.bindCounterSource(secondCounts);
            assertThat(registry.getMeters()).isEmpty();

            AtomicLong firstDb = new AtomicLong(2);
            firstCounts.put("db", firstDb);
            firstCounts.put("db2", new AtomicLong(1));
            firstCounts.put("unknown", new AtomicLong(1));
            secondCounts.put("db", new AtomicLong(1));
            first.ensureGaugeRegistered("db");
            first.ensureGaugeRegistered("db2");
            first.ensureGaugeRegistered("unknown");
            second.ensureGaugeRegistered("db");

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
        Map<String, AtomicLong> counts = new ConcurrentHashMap<>();
        try (PerPartitionCircuitBreakerMetrics metrics = new PerPartitionCircuitBreakerMetrics(registry, Tag.of("ClientCorrelationId", "a"), "account",
                 cache, telemetryConfig(registry, new CosmosMicrometerMetricsOptions()))) {
            metrics.bindCounterSource(counts);
            AtomicLong oldCounter = new AtomicLong(1);
            counts.put("old", oldCounter);
            metrics.ensureGaugeRegistered("old");
            Gauge gauge = registry.get(NAME).gauge();
            assertThat(gauge.value()).isEqualTo(1);

            DocumentCollection replacement = collection("new");
            replacement.setAltLink(old.getAltLink());
            binding.set(replacement);
            // Stale RID cannot rebind or overwrite once cache points to replacement.
            metrics.ensureGaugeRegistered("old");
            assertThat(gauge.value()).isEqualTo(1);

            // Replacement RID binds to its own fresh counter even if oldCounter never recovered;
            // late decrements on oldCounter do not affect the replacement's gauge.
            AtomicLong newCounter = new AtomicLong(1);
            counts.put("new", newCounter);
            metrics.ensureGaugeRegistered("new");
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
        Map<String, AtomicLong> counts = new ConcurrentHashMap<>();
        try (PerPartitionCircuitBreakerMetrics metrics = new PerPartitionCircuitBreakerMetrics(registry, Tag.of("ClientCorrelationId", "a"), "account",
                 cache, telemetryConfig(registry, new CosmosMicrometerMetricsOptions()))) {
            metrics.bindCounterSource(counts);
            AtomicLong beforeReset = new AtomicLong(1);
            counts.put("rid", beforeReset);
            metrics.ensureGaugeRegistered("rid");
            Gauge gauge = registry.get(NAME).gauge();
            assertThat(gauge.value()).isEqualTo(1);

            // Manager clear() removes pre-reset entries; gauge reads 0 and mutating old detached counter has no effect.
            counts.clear();
            metrics.reset(true);
            assertThat(gauge.value()).isZero();
            assertThat(registry.get(NAME).gauge()).isSameAs(gauge);
            beforeReset.incrementAndGet();
            assertThat(gauge.value()).isZero();

            // A post-clear failover arriving before metrics.reset(true) is preserved (not clobbered to 0).
            counts.put("rid", new AtomicLong(1));
            metrics.reset(true);
            assertThat(gauge.value()).isEqualTo(1);

            metrics.reset(false);
            assertThat(registry.getMeters()).isEmpty();

            metrics.ensureGaugeRegistered("rid");
            assertThat(registry.getMeters()).isEmpty();

            metrics.reset(true);
            metrics.ensureGaugeRegistered("rid");
            assertThat(registry.get(NAME).gauge().value()).isEqualTo(1);
            metrics.close();
            assertThat(registry.getMeters()).isEmpty();
            metrics.ensureGaugeRegistered("rid");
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
            Map<String, AtomicLong> counts = new ConcurrentHashMap<>();
            counts.put("db", new AtomicLong(1));
            try (PerPartitionCircuitBreakerMetrics metrics = new PerPartitionCircuitBreakerMetrics(
                registry, Tag.of("ClientCorrelationId", "a"), "account", cache, telemetryConfig(registry, options))) {
                metrics.bindCounterSource(counts);

                AtomicReference<Throwable> workerError = new AtomicReference<>();
                Thread worker = new Thread(() -> {
                    try {
                        metrics.ensureGaugeRegistered("db");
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
                        counts.clear();
                        metrics.reset(false);
                    } else {
                        counts.clear();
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

        Map<String, AtomicLong> firstCounts = new ConcurrentHashMap<>();
        Map<String, AtomicLong> secondCounts = new ConcurrentHashMap<>();
        Map<String, AtomicLong> secondLiveCounts = new ConcurrentHashMap<>();
        Map<String, AtomicLong> thirdCounts = new ConcurrentHashMap<>();
        Map<String, AtomicLong> fourthCounts = new ConcurrentHashMap<>();

        PerPartitionCircuitBreakerMetrics first = new PerPartitionCircuitBreakerMetrics(
            registry, duplicateTag, "account", cache, config);
        first.bindCounterSource(firstCounts);
        PerPartitionCircuitBreakerMetrics second = new PerPartitionCircuitBreakerMetrics(
            registry, duplicateTag, "account", cache, config);
        second.bindCounterSource(secondCounts);
        PerPartitionCircuitBreakerMetrics secondLive = null;
        PerPartitionCircuitBreakerMetrics third = null;
        PerPartitionCircuitBreakerMetrics fourth = null;
        try {
            // First keeps "dup", second gets suffixed "dup#2"; both track independent counts.
            AtomicLong firstCounter = new AtomicLong(2);
            firstCounts.put("db", firstCounter);
            secondCounts.put("db", new AtomicLong(1));
            first.ensureGaugeRegistered("db");
            second.ensureGaugeRegistered("db");

            Gauge firstGauge = registry.get(NAME)
                .tags("ClientCorrelationId", "dup", "Container", "account/db/orders").gauge();
            Gauge secondGauge = registry.get(NAME)
                .tags("ClientCorrelationId", "dup#2", "Container", "account/db/orders").gauge();
            assertThat(firstGauge.value()).isEqualTo(2);
            assertThat(secondGauge.value()).isEqualTo(1);
            assertThat(registry.getMeters()).hasSize(2);

            // Closing second removes only its gauge and leaves first live and updating.
            second.close();
            assertThat(registry.find(NAME).tag("ClientCorrelationId", "dup#2").gauges()).isEmpty();
            assertThat(firstGauge.value()).isEqualTo(2);
            firstCounter.incrementAndGet();
            assertThat(firstGauge.value()).isEqualTo(3);

            // A new duplicate claims the freed suffix; closing first leaves it intact.
            secondLive = new PerPartitionCircuitBreakerMetrics(registry, duplicateTag, "account", cache, config);
            secondLive.bindCounterSource(secondLiveCounts);
            AtomicLong secondLiveCounter = new AtomicLong(1);
            secondLiveCounts.put("db", secondLiveCounter);
            secondLive.ensureGaugeRegistered("db");
            Gauge secondLiveGauge = registry.get(NAME)
                .tags("ClientCorrelationId", "dup#2", "Container", "account/db/orders").gauge();
            assertThat(secondLiveGauge.value()).isEqualTo(1);

            first.close();
            assertThat(registry.find(NAME).tag("ClientCorrelationId", "dup").gauges()).isEmpty();
            assertThat(secondLiveGauge.value()).isEqualTo(1);
            secondLiveCounter.incrementAndGet();
            assertThat(secondLiveGauge.value()).isEqualTo(2);

            // Third reclaims "dup" cleanly without colliding with secondLive ("dup#2").
            third = new PerPartitionCircuitBreakerMetrics(registry, duplicateTag, "account", cache, config);
            third.bindCounterSource(thirdCounts);
            thirdCounts.put("db", new AtomicLong(1));
            third.ensureGaugeRegistered("db");
            Gauge thirdGauge = registry.get(NAME)
                .tags("ClientCorrelationId", "dup", "Container", "account/db/orders").gauge();
            assertThat(thirdGauge.value()).isEqualTo(1);
            assertThat(secondLiveGauge.value()).isEqualTo(2);

            // Double-closing first must not release third's reclaimed "dup" claim.
            first.close();
            assertThat(thirdGauge.value()).isEqualTo(1);
            fourth = new PerPartitionCircuitBreakerMetrics(registry, duplicateTag, "account", cache, config);
            fourth.bindCounterSource(fourthCounts);
            fourthCounts.put("db", new AtomicLong(1));
            fourth.ensureGaugeRegistered("db");
            Gauge fourthGauge = registry.get(NAME)
                .tags("ClientCorrelationId", "dup#3", "Container", "account/db/orders").gauge();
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
        Map<String, AtomicLong> counts = new ConcurrentHashMap<>();
        counts.put("rid", new AtomicLong(1));
        try (PerPartitionCircuitBreakerMetrics failingLookup = new PerPartitionCircuitBreakerMetrics(registry,
                 Tag.of("ClientCorrelationId", "a"), "account",
                 failingCache, telemetryConfig(registry, new CosmosMicrometerMetricsOptions()));
             PerPartitionCircuitBreakerMetrics nullDependencies = new PerPartitionCircuitBreakerMetrics(registry,
                 Tag.of("ClientCorrelationId", "b"), null, null, null)) {
            failingLookup.bindCounterSource(counts);
            failingLookup.ensureGaugeRegistered("rid");
            failingLookup.refreshEnabledState();
            failingLookup.reset(true);
            failingLookup.reset(false);

            nullDependencies.ensureGaugeRegistered("rid");
            nullDependencies.refreshEnabledState();
            nullDependencies.reset(true);
            nullDependencies.reset(false);
            assertThat(registry.getMeters()).isEmpty();
        } finally {
            registry.close();
        }
    }

    @Test(groups = "unit")
    public void droppedMetricsWithoutCloseIsGarbageCollectedAndPrunesAbandonedClaimAndGauges() throws Exception {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        CosmosClientTelemetryConfig config = telemetryConfig(registry, new CosmosMicrometerMetricsOptions());
        Tag sharedTag = Tag.of("ClientCorrelationId", "abandoned-ppcb");
        try {
            WeakReference<?>[] refs = registerAbandonedPpcbMetrics(registry, sharedTag, config);
            assertGarbageCollected(refs[0], "PerPartitionCircuitBreakerMetrics");
            assertGarbageCollected(refs[1], "RxCollectionCache held by PPCB metrics");

            // Orphaned gauge reports NaN once ContainerGauge is GC'd.
            assertThat(registry.get(NAME)
                .tags("ClientCorrelationId", "abandoned-ppcb", "Container", "account/db/orders")
                .gauge().value()).isNaN();

            // Claiming the same correlation ID prunes the dead owner, removes its orphaned gauges,
            // and allows the new instance to claim the unsuffixed tag and register live gauges.
            RxCollectionCache newCache = Mockito.mock(RxCollectionCache.class);
            Mockito.when(newCache.getCachedCollectionAtNameOfRid(Mockito.anyString()))
                .thenAnswer(invocation -> collection(invocation.getArgument(0)));
            Map<String, AtomicLong> newCounts = new ConcurrentHashMap<>();
            AtomicLong newCounter = new AtomicLong(5);
            newCounts.put("db", newCounter);

            try (PerPartitionCircuitBreakerMetrics replacement = new PerPartitionCircuitBreakerMetrics(
                registry, sharedTag, "account", newCache, config)) {

                // Orphaned gauge from GC'd owner was removed during claim pruning.
                assertThat(registry.getMeters()).isEmpty();

                replacement.bindCounterSource(newCounts);
                replacement.ensureGaugeRegistered("db");

                assertThat(registry.getMeters()).hasSize(1);
                Gauge replacementGauge = registry.get(NAME)
                    .tags("ClientCorrelationId", "abandoned-ppcb", "Container", "account/db/orders")
                    .gauge();
                assertThat(replacementGauge.value()).isEqualTo(5.0d);
                newCounter.incrementAndGet();
                assertThat(replacementGauge.value()).isEqualTo(6.0d);
            }
            assertThat(registry.getMeters()).isEmpty();
        } finally {
            registry.close();
        }
    }

    @Test(groups = "unit")
    public void discardedMeterRegistryWithoutCloseIsGarbageCollectedAndPruned() throws Exception {
        WeakReference<?>[] refs = registerPpcbMetricsOnTemporaryRegistry();
        assertGarbageCollected(refs[0], "discarded MeterRegistry");
        assertGarbageCollected(refs[1], "PerPartitionCircuitBreakerMetrics on discarded registry");
        assertGarbageCollected(refs[2], "RxCollectionCache on discarded registry");

        // Trigger pruning via another registry's claim/release and verify cleared registry key is removed.
        SimpleMeterRegistry liveRegistry = new SimpleMeterRegistry();
        CosmosClientTelemetryConfig liveConfig = telemetryConfig(liveRegistry, new CosmosMicrometerMetricsOptions());
        RxCollectionCache liveCache = Mockito.mock(RxCollectionCache.class);
        try (PerPartitionCircuitBreakerMetrics live = new PerPartitionCircuitBreakerMetrics(
            liveRegistry, Tag.of("ClientCorrelationId", "live-ppcb"), "account", liveCache, liveConfig)) {
            assertThat(liveRegistry.getMeters()).isEmpty();
        } finally {
            liveRegistry.close();
        }

        Object claimRegistry = FieldUtils.readStaticField(PerPartitionCircuitBreakerMetrics.class, "CLAIM_REGISTRY", true);
        @SuppressWarnings("unchecked")
        Map<WeakReference<?>, Map<String, ?>> claimsByRegistry =
            (Map<WeakReference<?>, Map<String, ?>>) FieldUtils.readField(claimRegistry, "claimsByRegistry", true);
        assertThat(claimsByRegistry.keySet()).noneMatch(key -> key.get() == null);
        assertThat(claimsByRegistry.values()).noneMatch(claims -> claims.containsKey("temp-ppcb"));
    }

    private static WeakReference<?>[] registerAbandonedPpcbMetrics(
        MeterRegistry registry,
        Tag tag,
        CosmosClientTelemetryConfig config) {

        RxCollectionCache cache = new StubCollectionCache();
        Map<String, AtomicLong> counts = new ConcurrentHashMap<>();
        counts.put("db", new AtomicLong(2));

        PerPartitionCircuitBreakerMetrics abandoned = new PerPartitionCircuitBreakerMetrics(
            registry, tag, "account", cache, config);
        abandoned.bindCounterSource(counts);
        abandoned.ensureGaugeRegistered("db");
        assertThat(registry.get(NAME)
            .tags("ClientCorrelationId", tag.getValue(), "Container", "account/db/orders")
            .gauge().value()).isEqualTo(2.0d);

        return new WeakReference<?>[] {
            new WeakReference<>(abandoned),
            new WeakReference<>(cache)
        };
    }

    private static WeakReference<?>[] registerPpcbMetricsOnTemporaryRegistry() {
        SimpleMeterRegistry temporaryRegistry = new SimpleMeterRegistry();
        CosmosClientTelemetryConfig config = telemetryConfig(temporaryRegistry, new CosmosMicrometerMetricsOptions());
        RxCollectionCache cache = new StubCollectionCache();
        Map<String, AtomicLong> counts = new ConcurrentHashMap<>();
        counts.put("db", new AtomicLong(1));

        PerPartitionCircuitBreakerMetrics metrics = new PerPartitionCircuitBreakerMetrics(
            temporaryRegistry, Tag.of("ClientCorrelationId", "temp-ppcb"), "account", cache, config);
        metrics.bindCounterSource(counts);
        metrics.ensureGaugeRegistered("db");
        assertThat(temporaryRegistry.get(NAME)
            .tags("ClientCorrelationId", "temp-ppcb", "Container", "account/db/orders")
            .gauge().value()).isEqualTo(1.0d);

        return new WeakReference<?>[] {
            new WeakReference<>(temporaryRegistry),
            new WeakReference<>(metrics),
            new WeakReference<>(cache)
        };
    }

    private static final class StubCollectionCache extends RxCollectionCache {
        @Override
        public DocumentCollection getCachedCollectionAtNameOfRid(String rid) {
            return collection(rid);
        }

        @Override
        protected Mono<DocumentCollection> getByRidAsync(
            MetadataDiagnosticsContext metaDataDiagnosticsContext,
            String collectionRid,
            Map<String, Object> properties) {
            return Mono.just(collection(collectionRid));
        }

        @Override
        protected Mono<DocumentCollection> getByNameAsync(
            MetadataDiagnosticsContext metaDataDiagnosticsContext,
            String resourceAddress,
            Map<String, Object> properties) {
            return Mono.empty();
        }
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
