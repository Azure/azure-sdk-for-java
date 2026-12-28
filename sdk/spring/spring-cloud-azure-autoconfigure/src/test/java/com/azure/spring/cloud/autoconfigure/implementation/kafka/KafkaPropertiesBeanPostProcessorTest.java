// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.spring.cloud.autoconfigure.implementation.kafka;

import org.junit.jupiter.api.Test;
import org.springframework.boot.kafka.autoconfigure.KafkaProperties;
import org.springframework.util.ClassUtils;

import java.util.List;

import static org.apache.kafka.clients.CommonClientConfigs.BOOTSTRAP_SERVERS_CONFIG;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mockingDetails;
import static org.mockito.Mockito.spy;

class KafkaPropertiesBeanPostProcessorTest
    extends AbstractKafkaPropertiesBeanPostProcessorTest<KafkaPropertiesBeanPostProcessor, KafkaProperties> {

    KafkaPropertiesBeanPostProcessorTest() {
        super(new KafkaPropertiesBeanPostProcessor());
    }

    @Test
    void buildsAllClientPropertiesThroughTheAvailableBootApi() {
        KafkaProperties properties = spy(new KafkaProperties());
        properties.setBootstrapServers(List.of("boot.example.test:9092"));
        KafkaPropertiesBeanPostProcessor processor = new KafkaPropertiesBeanPostProcessor();
        assertThat(processor.getMergedAdminProperties(properties)).containsEntry(BOOTSTRAP_SERVERS_CONFIG,
            List.of("boot.example.test:9092"));
        assertThat(processor.getMergedConsumerProperties(properties)).containsEntry(BOOTSTRAP_SERVERS_CONFIG,
            List.of("boot.example.test:9092"));
        assertThat(processor.getMergedProducerProperties(properties)).containsEntry(BOOTSTRAP_SERVERS_CONFIG,
            List.of("boot.example.test:9092"));

        var legacyCalls = mockingDetails(properties).getInvocations().stream()
            .map(invocation -> invocation.getMethod().getName())
            .filter(name -> name.startsWith("build") && name.endsWith("Properties"))
            .toList();
        if (ClassUtils.isPresent(AbstractKafkaPropertiesBeanPostProcessor.KAFKA_CONFIG_BUILDER_CLASS_NAME,
            getClass().getClassLoader())) {
            assertThat(legacyCalls).isEmpty();
        } else {
            assertThat(legacyCalls).containsExactly("buildAdminProperties", "buildConsumerProperties", "buildProducerProperties");
        }
    }
}
