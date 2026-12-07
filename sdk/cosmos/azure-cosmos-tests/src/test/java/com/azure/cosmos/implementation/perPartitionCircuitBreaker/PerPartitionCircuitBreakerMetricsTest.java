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

            first.increment("db");
            first.increment("db");
            first.increment("db2");
            first.increment("unknown");
            second.increment("db");

            Gauge gauge = registry.get(NAME).tags("ClientCorrelationId", "a", "Container", "account/db/orders").gauge();
            assertThat(gauge.getId().getBaseUnit()).isEqualTo("count");
            assertThat(gauge.getId().getTags()).hasSize(2);
            assertThat(gauge.value()).isEqualTo(2);
            assertThat(registry.get(NAME).tag("Container", "account/db2/orders").gauge().value()).isEqualTo(1);
            assertThat(registry.getMeters()).hasSize(3);

            first.decrement("db");
            assertThat(gauge.value()).isEqualTo(1);
            first.decrement("db");
            assertThat(gauge.value()).isZero();
            first.increment("db");
            assertThat(gauge.value()).isEqualTo(1);

            for (int i = 1; i < 100_000; i++) {
                first.increment("db");
            }
            assertThat(gauge.value()).isEqualTo(100_000);
            assertThat(registry.getMeters()).hasSize(3);

            // Disabling dynamically removes only this client's gauges even on a recovery decrement.
            firstOptions.configureMeter(
                CosmosMetricName.PPCB_FAILED_OVER_PARTITIONS,
                new CosmosMicrometerMeterOptions().setEnabled(false));
            first.decrement("db");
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
            metrics.increment("old");
            Gauge gauge = registry.get(NAME).gauge();
            assertThat(gauge.value()).isEqualTo(1);

            DocumentCollection replacement = collection("new");
            replacement.setAltLink(old.getAltLink());
            binding.set(replacement);
            metrics.increment("old");
            assertThat(gauge.value()).isEqualTo(1);

            metrics.decrement("old");
            assertThat(gauge.value()).isZero();
            metrics.increment("new");
            assertThat(gauge.value()).isEqualTo(1);
            assertThat(registry.getMeters()).hasSize(1);

            // Recreating again while "new" still has count 1 starts fresh at 0 -> 1, and late "new" decrements are ignored.
            DocumentCollection third = collection("third");
            third.setAltLink(old.getAltLink());
            binding.set(third);
            metrics.increment("third");
            assertThat(gauge.value()).isEqualTo(1);
            metrics.decrement("new");
            assertThat(gauge.value()).isEqualTo(1);
            metrics.decrement("third");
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
            metrics.increment("rid");
            Gauge gauge = registry.get(NAME).gauge();
            assertThat(gauge.value()).isEqualTo(1);

            metrics.reset(true);
            assertThat(gauge.value()).isZero();
            assertThat(registry.get(NAME).gauge()).isSameAs(gauge);

            metrics.increment("rid");
            assertThat(gauge.value()).isEqualTo(1);
            metrics.reset(false);
            assertThat(registry.getMeters()).isEmpty();

            metrics.increment("rid");
            assertThat(registry.getMeters()).isEmpty();

            metrics.reset(true);
            metrics.increment("rid");
            assertThat(registry.get(NAME).gauge().value()).isEqualTo(1);
            metrics.close();
            assertThat(registry.getMeters()).isEmpty();
            metrics.increment("rid");
            assertThat(registry.getMeters()).isEmpty();
        } finally {
            registry.close();
        }
    }

    @Test(groups = "unit")
    public void incrementPausedBeforeRegistrationDoesNotRegisterAfterDisableOrResetFalse() throws Exception {
        for (boolean disableViaReset : new boolean[] { false, true }) {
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
                        metrics.increment("db");
                    } catch (Throwable t) {
                        workerError.set(t);
                    }
                });
                worker.start();
                try {
                    assertThat(enteredCacheLookup.await(5, TimeUnit.SECONDS)).isTrue();
                    if (disableViaReset) {
                        metrics.reset(false);
                    } else {
                        options.configureMeter(
                            CosmosMetricName.PPCB_FAILED_OVER_PARTITIONS,
                            new CosmosMicrometerMeterOptions().setEnabled(false));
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
    public void outOfOrderDecrementBeforeIncrementClampsOnReadAndSelfCancels() {
        RxCollectionCache cache = Mockito.mock(RxCollectionCache.class);
        Mockito.when(cache.getCachedCollectionAtNameOfRid("db")).thenReturn(collection("db"));
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        try (PerPartitionCircuitBreakerMetrics metrics = new PerPartitionCircuitBreakerMetrics(
            registry, Tag.of("ClientCorrelationId", "a"), "account",
            cache, telemetryConfig(registry, new CosmosMicrometerMetricsOptions()))) {

            metrics.decrement("db");
            Gauge gauge = registry.get(NAME).tags("ClientCorrelationId", "a", "Container", "account/db/orders").gauge();
            assertThat(gauge.value()).isZero();

            metrics.increment("db");
            assertThat(gauge.value()).isZero();

            metrics.increment("db");
            assertThat(gauge.value()).isEqualTo(1);
        } finally {
            registry.close();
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
            first.increment("db");
            first.increment("db");
            second.increment("db");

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
            first.increment("db");
            assertThat(firstGauge.value()).isEqualTo(3);

            // A new duplicate claims the freed suffix; closing first leaves it intact.
            secondLive = new PerPartitionCircuitBreakerMetrics(registry, duplicateTag, "account", cache, config);
            secondLive.increment("db");
            Gauge secondLiveGauge = registry.get(NAME)
                .tags("ClientCorrelationId", "dup_2", "Container", "account/db/orders").gauge();
            assertThat(secondLiveGauge.value()).isEqualTo(1);

            first.close();
            assertThat(registry.find(NAME).tag("ClientCorrelationId", "dup").gauges()).isEmpty();
            assertThat(secondLiveGauge.value()).isEqualTo(1);
            secondLive.increment("db");
            assertThat(secondLiveGauge.value()).isEqualTo(2);

            // Third reclaims "dup" cleanly without colliding with secondLive ("dup_2").
            third = new PerPartitionCircuitBreakerMetrics(registry, duplicateTag, "account", cache, config);
            third.increment("db");
            Gauge thirdGauge = registry.get(NAME)
                .tags("ClientCorrelationId", "dup", "Container", "account/db/orders").gauge();
            assertThat(thirdGauge.value()).isEqualTo(1);
            assertThat(secondLiveGauge.value()).isEqualTo(2);

            // Double-closing first must not release third's reclaimed "dup" claim.
            first.close();
            assertThat(thirdGauge.value()).isEqualTo(1);
            fourth = new PerPartitionCircuitBreakerMetrics(registry, duplicateTag, "account", cache, config);
            fourth.increment("db");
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
            failingLookup.increment("rid");
            failingLookup.decrement("rid");
            failingLookup.reset(true);
            failingLookup.reset(false);

            nullDependencies.increment("rid");
            nullDependencies.decrement("rid");
            nullDependencies.reset(true);
            nullDependencies.reset(false);
            assertThat(registry.getMeters()).isEmpty();
        } finally {
            registry.close();
        }
    }
}
