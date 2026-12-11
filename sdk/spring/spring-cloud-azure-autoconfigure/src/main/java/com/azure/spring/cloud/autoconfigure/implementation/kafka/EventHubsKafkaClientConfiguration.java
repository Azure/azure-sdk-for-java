// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.spring.cloud.autoconfigure.implementation.kafka;

import com.azure.spring.cloud.core.properties.profile.AzureEnvironmentProperties;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.kafka.autoconfigure.DefaultKafkaConsumerFactoryCustomizer;
import org.springframework.boot.kafka.autoconfigure.DefaultKafkaProducerFactoryCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import static org.apache.kafka.clients.CommonClientConfigs.BOOTSTRAP_SERVERS_CONFIG;

/**
 * Provides Kafka client compatibility defaults for Azure Event Hubs.
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnClass({ DefaultKafkaConsumerFactoryCustomizer.class, DefaultKafkaProducerFactoryCustomizer.class })
public class EventHubsKafkaClientConfiguration {

    static final String METADATA_CLUSTER_CHECK = "metadata.cluster.check.enable";
    private static final Pattern NAMESPACE = Pattern.compile("[a-z0-9](?:[a-z0-9-]*[a-z0-9])?");
    private static final List<String> KAFKA_ENDPOINT_SUFFIXES = List.of(
        AzureEnvironmentProperties.AZURE, AzureEnvironmentProperties.AZURE_CHINA, AzureEnvironmentProperties.AZURE_US_GOVERNMENT)
        .stream().map(environment -> "." + environment.getServiceBusDomainName() + ":9093").toList();

    @Bean
    DefaultKafkaConsumerFactoryCustomizer eventHubsKafkaConsumerFactoryCustomizer() {
        return factory -> {
            if (needsClusterCheckDefault(factory.getConfigurationProperties(), ConsumerConfig.configNames())) {
                factory.updateConfigs(Map.of(METADATA_CLUSTER_CHECK, false));
            }
        };
    }

    @Bean
    DefaultKafkaProducerFactoryCustomizer eventHubsKafkaProducerFactoryCustomizer() {
        return factory -> {
            if (needsClusterCheckDefault(factory.getConfigurationProperties(), ProducerConfig.configNames())) {
                factory.updateConfigs(Map.of(METADATA_CLUSTER_CHECK, false));
            }
        };
    }

    static boolean needsClusterCheckDefault(Map<String, ?> properties, Set<String> supportedKeys) {
        if (!supportedKeys.contains(METADATA_CLUSTER_CHECK) || properties.containsKey(METADATA_CLUSTER_CHECK)) {
            return false;
        }

        Object bootstrapServers = properties.get(BOOTSTRAP_SERVERS_CONFIG);
        if (bootstrapServers instanceof String servers) {
            bootstrapServers = List.of(StringUtils.commaDelimitedListToStringArray(servers));
        }
        if (!(bootstrapServers instanceof Iterable<?> servers)) {
            return false;
        }

        boolean hasServer = false;
        for (Object server : servers) {
            if (!(server instanceof String endpoint) || !isEventHubsEndpoint(endpoint)) {
                return false;
            }
            hasServer = true;
        }
        return hasServer;
    }

    private static boolean isEventHubsEndpoint(String endpoint) {
        String normalized = endpoint.strip().toLowerCase(Locale.ROOT);
        return KAFKA_ENDPOINT_SUFFIXES.stream().anyMatch(suffix -> normalized.endsWith(suffix)
            && NAMESPACE.matcher(normalized.substring(0, normalized.length() - suffix.length())).matches());
    }
}
