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
    public void completedSweepsOwnSparseGaugesUntilClose() {
        AtomicBoolean enabled = new AtomicBoolean(true);
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        try (PerPartitionCircuitBreakerMetrics first = new PerPartitionCircuitBreakerMetrics(registry, Tag.of("ClientCorrelationId", "a"), "account",
                 rid -> "unknown".equals(rid) ? null : collection(rid), enabled::get);
             PerPartitionCircuitBreakerMetrics second = new PerPartitionCircuitBreakerMetrics(registry, Tag.of("ClientCorrelationId", "b"), "account",
                 PerPartitionCircuitBreakerMetricsTest::collection, () -> true)) {
            assertThat(first.beginSweep(false)).isNull();
            first.complete(first.beginSweep(true));
            assertThat(registry.getMeters()).isEmpty();
            PerPartitionCircuitBreakerMetrics.Sweep sweep = first.beginSweep(true);
            sweep.count("db");
            sweep.count("db");
            sweep.count("db2");
            sweep.count("unknown");
            first.complete(sweep);
            PerPartitionCircuitBreakerMetrics.Sweep otherSweep = second.beginSweep(true);
            otherSweep.count("db");
            second.complete(otherSweep);

            Gauge gauge = registry.get(NAME).tags("ClientCorrelationId", "a", "Container", "account/db/orders").gauge();
            assertThat(gauge.getId().getBaseUnit()).isEqualTo("count");
            assertThat(gauge.getId().getTags()).hasSize(2);
            assertThat(gauge.value()).isEqualTo(2);
            assertThat(registry.get(NAME).tag("Container", "account/db2/orders").gauge().value()).isEqualTo(1);
            assertThat(registry.getMeters()).hasSize(3);

            PerPartitionCircuitBreakerMetrics.Sweep partial = first.beginSweep(true);
            partial.invalidate();
            first.complete(partial);
            assertThat(gauge.value()).isEqualTo(2);
            first.complete(first.beginSweep(true));
            first.complete(first.beginSweep(true));
            assertThat(gauge.value()).isZero();
            PerPartitionCircuitBreakerMetrics.Sweep recurrence = first.beginSweep(true);
            recurrence.count("db");
            first.complete(recurrence);
            assertThat(gauge.value()).isEqualTo(1);
            enabled.set(false);
            assertThat(first.beginSweep(true)).isNull();
            assertThat(registry.getMeters()).hasSize(1);
            assertThat(registry.get(NAME).tag("ClientCorrelationId", "b").gauge().value()).isEqualTo(1);
        } finally {
            registry.close();
        }
    }

    @Test(groups = "unit")
    public void unresolvedOrRecreatedContainerCannotReportFalseRecoveryOrAnOldCount() {
        DocumentCollection old = collection("old");
        AtomicReference<DocumentCollection> binding = new AtomicReference<>(old);
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        try (PerPartitionCircuitBreakerMetrics metrics = new PerPartitionCircuitBreakerMetrics(registry, Tag.of("ClientCorrelationId", "a"), "account",
                 rid -> binding.get(), () -> true)) {
            PerPartitionCircuitBreakerMetrics.Sweep first = metrics.beginSweep(true);
            first.count("old");
            first.count("old");
            metrics.complete(first);
            Gauge gauge = registry.get(NAME).gauge();
            binding.set(null);
            PerPartitionCircuitBreakerMetrics.Sweep refreshing = metrics.beginSweep(true);
            refreshing.count("old");
            metrics.complete(refreshing);
            assertThat(gauge.value()).isEqualTo(2);
            DocumentCollection replacement = collection("new");
            replacement.setAltLink(old.getAltLink());
            binding.set(replacement);
            metrics.complete(refreshing);
            assertThat(gauge.value()).isZero();
            PerPartitionCircuitBreakerMetrics.Sweep recreated = metrics.beginSweep(true);
            recreated.count("old");
            recreated.count("new");
            metrics.complete(recreated);
            assertThat(gauge.value()).isEqualTo(1);
            assertThat(registry.getMeters()).hasSize(1);
        } finally {
            registry.close();
        }
    }

    @Test(groups = "unit")
    public void inFlightSweepsCannotRecreateRetiredMeters() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        try (PerPartitionCircuitBreakerMetrics metrics = new PerPartitionCircuitBreakerMetrics(registry, Tag.of("ClientCorrelationId", "a"), "account",
                 PerPartitionCircuitBreakerMetricsTest::collection, () -> true)) {
            PerPartitionCircuitBreakerMetrics.Sweep obsolete = metrics.beginSweep(true);
            obsolete.count("rid");
            metrics.reset(true);
            metrics.complete(obsolete);
            assertThat(registry.getMeters()).isEmpty();
            PerPartitionCircuitBreakerMetrics.Sweep current = metrics.beginSweep(true);
            current.count("rid");
            metrics.complete(current);
            assertThat(registry.get(NAME).gauge().value()).isEqualTo(1);
            metrics.reset(false);
            metrics.reset(false);
            assertThat(registry.getMeters()).isEmpty();
            PerPartitionCircuitBreakerMetrics.Sweep beforeClose = metrics.beginSweep(true);
            beforeClose.count("rid");
            metrics.close();
            metrics.complete(beforeClose);
            assertThat(registry.getMeters()).isEmpty();
        } finally {
            registry.close();
        }
    }
}
