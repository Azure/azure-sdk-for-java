// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.cosmos;

import com.azure.cosmos.implementation.clienttelemetry.TagName;
import com.azure.cosmos.implementation.clienttelemetry.ClientTelemetryMetrics;
import com.azure.cosmos.models.CosmosClientTelemetryConfig;
import com.azure.cosmos.models.CosmosMetricName;
import com.azure.cosmos.models.CosmosMetricTagName;
import com.azure.cosmos.models.CosmosMicrometerMetricsOptions;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.Tag;
import io.micrometer.core.instrument.Tags;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Flux;

import java.net.URI;
import java.time.Duration;
import java.util.Collection;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

final class FailoverMetricsTestHelper implements AutoCloseable {
    private static final Logger LOGGER = LoggerFactory.getLogger(FailoverMetricsTestHelper.class);
    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();

    CosmosClientTelemetryConfig createTelemetryConfig() {
        return new CosmosClientTelemetryConfig().metricsOptions(new CosmosMicrometerMetricsOptions()
            .meterRegistry(this.registry)
            .setEnabled(true)
            .configureDefaultTagNames(CosmosMetricTagName.DEFAULT, CosmosMetricTagName.PARTITION_KEY_RANGE_ID,
                CosmosMetricTagName.SERVICE_ENDPOINT)
            .enableHistogramsByDefault(false)
            .configureDefaultPercentiles()
            .applyDiagnosticThresholdsForTransportLevelMeters(false));
    }

    Map<Meter.Id, Double> snapshotRequestCounts() {
        return this.registry.getMeters().stream()
            .filter(meter -> meter instanceof Counter)
            .collect(Collectors.toMap(Meter::getId, meter -> ((Counter) meter).count()));
    }

    void awaitFailedOverPartitions(CosmosAsyncClient client, CosmosAsyncContainer container, long expected) {
        Tags tags = ppcbGaugeTags(client, container);
        String name = CosmosMetricName.PPCB_FAILED_OVER_PARTITIONS.toString();
        Gauge observed = Flux.interval(Duration.ZERO, Duration.ofMillis(200))
            .map(ignored -> registry.find(name).tags(tags).gauges())
            .flatMapIterable(gauges -> gauges)
            .filter(gauge -> gauge.value() == expected)
            .next()
            .block(Duration.ofSeconds(expected == 0 ? 135 : 90));
        assertThat(observed).as("PPCB gauge %s = %s", tags, expected).isNotNull();
        assertThat(observed.getId().getTags()).containsExactlyInAnyOrderElementsOf(tags);
    }

    void awaitAtLeastOneFailedOverPartition(CosmosAsyncClient client, CosmosAsyncContainer container) {
        Tags tags = ppcbGaugeTags(client, container);
        String name = CosmosMetricName.PPCB_FAILED_OVER_PARTITIONS.toString();
        Gauge observed = Flux.interval(Duration.ZERO, Duration.ofMillis(200))
            .map(ignored -> registry.find(name).tags(tags).gauges())
            .flatMapIterable(gauges -> gauges)
            .filter(gauge -> gauge.value() >= 1)
            .next()
            .block(Duration.ofSeconds(90));
        assertThat(observed).as("PPCB gauge %s >= 1", tags).isNotNull();
        assertThat(observed.getId().getTags()).containsExactlyInAnyOrderElementsOf(tags);
    }

    void assertFailedOverPartitionsZeroOrAbsent(CosmosAsyncClient client, CosmosAsyncContainer container) {
        Tags tags = ppcbGaugeTags(client, container);
        Collection<Gauge> gauges = registry.find(CosmosMetricName.PPCB_FAILED_OVER_PARTITIONS.toString()).tags(tags).gauges();
        assertThat(gauges).allSatisfy(gauge -> assertThat(gauge.value()).isZero());
    }

    private static Tags ppcbGaugeTags(CosmosAsyncClient client, CosmosAsyncContainer container) {
        String containerTag = ClientTelemetryMetrics.escape(client.getAccountTagValue())
            + "/" + ClientTelemetryMetrics.escape(container.getDatabase().getId())
            + "/" + ClientTelemetryMetrics.escape(container.getId());
        return Tags.of(client.getClientCorrelationTag(), Tag.of(TagName.Container.toString(), containerTag));
    }

    void assertNoFailedOverPartitionsGauge() {
        assertThat(registry.find(CosmosMetricName.PPCB_FAILED_OVER_PARTITIONS.toString()).gauges()).isEmpty();
    }

    void assertNoFailedOverPartitionsGauge(CosmosAsyncClient client, CosmosAsyncContainer container) {
        Tags tags = ppcbGaugeTags(client, container);
        assertThat(registry.find(CosmosMetricName.PPCB_FAILED_OVER_PARTITIONS.toString()).tags(tags).gauges()).isEmpty();
    }

    void assertFailedOverPartitionsGaugeCount(int expectedCount) {
        assertThat(registry.find(CosmosMetricName.PPCB_FAILED_OVER_PARTITIONS.toString()).gauges())
            .hasSize(expectedCount);
    }

    void assertRequestCountIncreased(ConnectionMode connectionMode, Tags tags, Map<Meter.Id, Double> baseline) {
        String metricName = (connectionMode == ConnectionMode.DIRECT
            ? CosmosMetricName.REQUEST_SUMMARY_DIRECT_REQUESTS
            : CosmosMetricName.REQUEST_SUMMARY_GATEWAY_REQUESTS).toString();
        Collection<Counter> counters = this.registry.find(metricName).tags(tags).counters();
        assertThat(counters).as("Request counters for %s with %s", metricName, tags).isNotEmpty();
        double delta = counters.stream()
            .mapToDouble(counter -> counter.count() - baseline.getOrDefault(counter.getId(), 0d))
            .sum();
        assertThat(delta).as("Request counter delta for %s with %s", metricName, tags).isGreaterThan(0);
        LOGGER.info("Failover request metric {} with {} increased by {}", metricName, tags, delta);
    }

    static Tag serviceEndpointTag(String endpoint) {
        URI uri = URI.create(endpoint);
        int port = uri.getPort() == -1 ? 443 : uri.getPort();
        return Tag.of(TagName.ServiceEndpoint.toString(), uri.getHost() + "_" + port);
    }

    @Override
    public void close() {
        this.registry.close();
    }
}
