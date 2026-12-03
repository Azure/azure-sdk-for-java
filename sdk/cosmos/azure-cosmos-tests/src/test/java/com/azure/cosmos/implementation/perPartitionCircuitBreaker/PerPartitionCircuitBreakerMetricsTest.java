// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.cosmos.implementation.perPartitionCircuitBreaker;

import com.azure.cosmos.implementation.DocumentCollection;
import com.azure.cosmos.models.CosmosMetricName;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.Tag;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.testng.annotations.Test;

import java.util.concurrent.atomic.AtomicBoolean;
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

    @Test(groups = "unit")
    public void runningCountsOwnSparseGaugesUntilClose() {
        AtomicBoolean enabled = new AtomicBoolean(true);
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        try (PerPartitionCircuitBreakerMetrics first = new PerPartitionCircuitBreakerMetrics(registry, Tag.of("ClientCorrelationId", "a"), "account",
                 rid -> "unknown".equals(rid) ? null : collection(rid), enabled::get);
             PerPartitionCircuitBreakerMetrics second = new PerPartitionCircuitBreakerMetrics(registry, Tag.of("ClientCorrelationId", "b"), "account",
                 PerPartitionCircuitBreakerMetricsTest::collection, () -> true)) {
            assertThat(registry.getMeters()).isEmpty();

            assertThat(first.increment("db")).isTrue();
            assertThat(first.increment("db")).isTrue();
            assertThat(first.increment("db2")).isTrue();
            assertThat(first.increment("unknown")).isFalse();
            assertThat(second.increment("db")).isTrue();

            Gauge gauge = registry.get(NAME).tags("ClientCorrelationId", "a", "Container", "account/db/orders").gauge();
            assertThat(gauge.getId().getBaseUnit()).isEqualTo("count");
            assertThat(gauge.getId().getTags()).hasSize(2);
            assertThat(gauge.value()).isEqualTo(2);
            assertThat(registry.get(NAME).tag("Container", "account/db2/orders").gauge().value()).isEqualTo(1);
            assertThat(registry.getMeters()).hasSize(3);

            first.decrement("db");
            assertThat(gauge.value()).isEqualTo(1);
            first.decrement("db");
            first.decrement("db"); // clamped at 0
            assertThat(gauge.value()).isZero();
            assertThat(first.increment("db")).isTrue();
            assertThat(gauge.value()).isEqualTo(1);

            for (int i = 1; i < 100_000; i++) {
                assertThat(first.increment("db")).isTrue();
            }
            assertThat(gauge.value()).isEqualTo(100_000);
            assertThat(registry.getMeters()).hasSize(3);

            enabled.set(false);
            assertThat(first.increment("db")).isFalse();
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
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        try (PerPartitionCircuitBreakerMetrics metrics = new PerPartitionCircuitBreakerMetrics(registry, Tag.of("ClientCorrelationId", "a"), "account",
                 rid -> binding.get(), () -> true)) {
            assertThat(metrics.increment("old")).isTrue();
            Gauge gauge = registry.get(NAME).gauge();
            assertThat(gauge.value()).isEqualTo(1);

            DocumentCollection replacement = collection("new");
            replacement.setAltLink(old.getAltLink());
            binding.set(replacement);
            assertThat(metrics.increment("old")).isFalse();
            assertThat(gauge.value()).isEqualTo(1);

            metrics.decrement("old");
            assertThat(gauge.value()).isZero();
            assertThat(metrics.increment("new")).isTrue();
            assertThat(gauge.value()).isEqualTo(1);
            assertThat(registry.getMeters()).hasSize(1);
        } finally {
            registry.close();
        }
    }

    @Test(groups = "unit")
    public void resetAndCloseUpdateOrRemoveMeters() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        try (PerPartitionCircuitBreakerMetrics metrics = new PerPartitionCircuitBreakerMetrics(registry, Tag.of("ClientCorrelationId", "a"), "account",
                 PerPartitionCircuitBreakerMetricsTest::collection, () -> true)) {
            assertThat(metrics.increment("rid")).isTrue();
            Gauge gauge = registry.get(NAME).gauge();
            assertThat(gauge.value()).isEqualTo(1);

            metrics.reset(true);
            assertThat(gauge.value()).isZero();
            assertThat(registry.get(NAME).gauge()).isSameAs(gauge);

            assertThat(metrics.increment("rid")).isTrue();
            assertThat(gauge.value()).isEqualTo(1);
            metrics.reset(false);
            assertThat(registry.getMeters()).isEmpty();

            assertThat(metrics.increment("rid")).isTrue();
            assertThat(registry.get(NAME).gauge().value()).isEqualTo(1);
            metrics.close();
            assertThat(registry.getMeters()).isEmpty();
            assertThat(metrics.increment("rid")).isFalse();
            assertThat(registry.getMeters()).isEmpty();
        } finally {
            registry.close();
        }
    }
}
