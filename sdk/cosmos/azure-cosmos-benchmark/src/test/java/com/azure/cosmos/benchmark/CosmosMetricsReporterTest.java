// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.cosmos.benchmark;

import com.azure.cosmos.CosmosContainer;
import com.azure.cosmos.implementation.cpu.CpuMemoryReader;
import com.azure.cosmos.models.CosmosMetricName;
import com.azure.cosmos.models.PartitionKey;
import com.fasterxml.jackson.databind.node.ObjectNode;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.testng.annotations.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

public class CosmosMetricsReporterTest {

    @Test(groups = "unit")
    public void roundHandlesNonFiniteValuesWithoutThrowing() {
        assertThat(CosmosMetricsReporter.round(Double.NaN)).isEqualTo(0.0);
        assertThat(CosmosMetricsReporter.round(Double.POSITIVE_INFINITY)).isEqualTo(0.0);
        assertThat(CosmosMetricsReporter.round(Double.NEGATIVE_INFINITY)).isEqualTo(0.0);
        assertThat(CosmosMetricsReporter.round(12.345)).isEqualTo(12.35);
    }

    @Test(groups = "unit")
    public void reportHandlesNonFiniteCpuUsageAndUploadsMetric() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        Counter.builder("cosmos.client.op.calls").register(registry).increment();

        CosmosContainer resultsContainer = Mockito.mock(CosmosContainer.class);
        CpuMemoryReader cpuReader = Mockito.mock(CpuMemoryReader.class);
        Mockito.when(cpuReader.getSystemWideCpuUsage())
            .thenReturn(Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY);

        CosmosMetricsReporter reporter = new CosmosMetricsReporter(
            registry, null, resultsContainer, cpuReader,
            "ReadThroughput", "test-var", "branch", "commit", 16);
        try {
            reporter.report();
            reporter.report();
            reporter.report();

            ArgumentCaptor<ObjectNode> docCaptor = ArgumentCaptor.forClass(ObjectNode.class);
            Mockito.verify(resultsContainer, Mockito.times(3))
                .createItem(docCaptor.capture(), Mockito.any(PartitionKey.class), Mockito.isNull());
            for (ObjectNode uploaded : docCaptor.getAllValues()) {
                assertThat(uploaded.get("MetricName").asText()).isEqualTo("cosmos.client.op.calls");
                assertThat(uploaded.get("CpuPercent").asDouble()).isEqualTo(0.0);
            }
        } finally {
            reporter.stop();
            registry.close();
        }
    }

    @Test(groups = "unit")
    public void scheduledTickExceptionDoesNotStopSubsequentScheduledTicks() throws InterruptedException {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        Counter.builder("cosmos.client.op.calls").register(registry).increment();

        CosmosContainer resultsContainer = Mockito.mock(CosmosContainer.class);
        CpuMemoryReader cpuReader = Mockito.mock(CpuMemoryReader.class);
        AtomicInteger calls = new AtomicInteger();
        CountDownLatch subsequentUploads = new CountDownLatch(2);

        Mockito.when(cpuReader.getSystemWideCpuUsage()).thenAnswer(invocation -> {
            int attempt = calls.incrementAndGet();
            if (attempt == 1) {
                throw new RuntimeException("simulated transient failure on first tick");
            }
            return 0.25f;
        });
        Mockito.when(resultsContainer.createItem(
                Mockito.any(ObjectNode.class), Mockito.any(PartitionKey.class), Mockito.isNull()))
            .thenAnswer(invocation -> {
                subsequentUploads.countDown();
                return null;
            });

        CosmosMetricsReporter reporter = new CosmosMetricsReporter(
            registry, null, resultsContainer, cpuReader,
            "ReadThroughput", "test-var", "branch", "commit", 16);
        try {
            reporter.start(25, TimeUnit.MILLISECONDS);
            assertThat(subsequentUploads.await(5, TimeUnit.SECONDS))
                .as("Scheduled ticks must continue after an uncaught RuntimeException in an earlier tick")
                .isTrue();
            assertThat(calls.get()).isGreaterThanOrEqualTo(3);
            Mockito.verify(resultsContainer, Mockito.atLeast(2))
                .createItem(Mockito.any(ObjectNode.class), Mockito.any(PartitionKey.class), Mockito.isNull());
        } finally {
            reporter.stop();
            registry.close();
        }
    }

    @Test(groups = "unit")
    public void reportGaugeUploadsZeroAndNonZeroValuesAndSkipsNaN() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        Gauge.builder(CosmosMetricName.GATEWAY_V2_ENABLED.toString(), () -> 0.0)
            .tag("ClientCorrelationId", "gw-v1-client")
            .register(registry);
        Gauge.builder(CosmosMetricName.GATEWAY_V2_ENABLED.toString(), () -> 1.0)
            .tag("ClientCorrelationId", "gw-v2-client")
            .register(registry);
        Gauge.builder("cosmos.client.test.nan.gauge", () -> Double.NaN)
            .tag("ClientCorrelationId", "nan-client")
            .register(registry);

        CosmosContainer resultsContainer = Mockito.mock(CosmosContainer.class);
        CpuMemoryReader cpuReader = Mockito.mock(CpuMemoryReader.class);
        Mockito.when(cpuReader.getSystemWideCpuUsage()).thenReturn(0.10f);

        CosmosMetricsReporter reporter = new CosmosMetricsReporter(
            registry, null, resultsContainer, cpuReader,
            "ReadThroughput", "test-var", "branch", "commit", 16);
        try {
            reporter.report();

            ArgumentCaptor<ObjectNode> docCaptor = ArgumentCaptor.forClass(ObjectNode.class);
            Mockito.verify(resultsContainer, Mockito.times(2))
                .createItem(docCaptor.capture(), Mockito.any(PartitionKey.class), Mockito.isNull());

            assertThat(docCaptor.getAllValues())
                .hasSize(2)
                .allSatisfy(doc -> {
                    assertThat(doc.get("MetricName").asText())
                        .isEqualTo(CosmosMetricName.GATEWAY_V2_ENABLED.toString());
                    assertThat(doc.get("MetricType").asText()).isEqualTo("gauge");
                });
            assertThat(docCaptor.getAllValues())
                .anySatisfy(doc -> {
                    assertThat(doc.get("ClientCorrelationId").asText()).isEqualTo("gw-v1-client");
                    assertThat(doc.get("Value").asDouble()).isEqualTo(0.0);
                })
                .anySatisfy(doc -> {
                    assertThat(doc.get("ClientCorrelationId").asText()).isEqualTo("gw-v2-client");
                    assertThat(doc.get("Value").asDouble()).isEqualTo(1.0);
                })
                .noneSatisfy(doc ->
                    assertThat(doc.get("MetricName").asText()).isEqualTo("cosmos.client.test.nan.gauge"));
        } finally {
            reporter.stop();
            registry.close();
        }
    }
}
