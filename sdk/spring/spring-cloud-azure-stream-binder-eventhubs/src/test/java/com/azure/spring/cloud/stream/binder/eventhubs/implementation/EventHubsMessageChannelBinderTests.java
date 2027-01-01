// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.spring.cloud.stream.binder.eventhubs.implementation;

import com.azure.spring.cloud.stream.binder.eventhubs.core.implementation.provisioning.EventHubsChannelProvisioner;
import com.azure.spring.cloud.stream.binder.eventhubs.core.properties.EventHubsExtendedBindingProperties;
import com.azure.spring.cloud.stream.binder.eventhubs.core.properties.EventHubsProducerProperties;
import com.azure.spring.integration.core.handler.DefaultMessageHandler;
import com.azure.spring.messaging.AzureHeaders;
import com.azure.spring.messaging.eventhubs.core.EventHubsTemplate;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;
import org.springframework.cloud.stream.binder.BinderHeaders;
import org.springframework.cloud.stream.binder.ExtendedProducerProperties;
import org.springframework.cloud.stream.provisioning.ProducerDestination;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.integration.context.IntegrationContextUtils;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageHandler;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.test.util.ReflectionTestUtils;
import reactor.core.publisher.Mono;

import java.util.Map;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EventHubsMessageChannelBinderTests {

    @Mock
    private ProducerDestination producerDestination;

    @Mock
    private MessageChannel errorChannel;

    private static final String PARTITION_ID_EXPRESSION = "partitionIdExpression";
    private static final String PARTITION_KEY_EXPRESSION = "partitionKeyExpression";
    private final EventHubsProducerProperties eventHubsProducerProperties = new EventHubsProducerProperties();
    private ExtendedProducerProperties<EventHubsProducerProperties> producerProperties =
        new ExtendedProducerProperties<>(eventHubsProducerProperties);
    private EventHubsMessageChannelTestBinder binder =
        new EventHubsMessageChannelTestBinder(BinderHeaders.STANDARD_HEADERS, new EventHubsChannelProvisioner(),
            null, null);

    @BeforeEach
    void init() {
        MockitoAnnotations.openMocks(this);
        when(producerDestination.getName()).thenReturn("producer-test");
        GenericApplicationContext context = new GenericApplicationContext();
        context.registerBean(IntegrationContextUtils.INTEGRATION_EVALUATION_CONTEXT_BEAN_NAME,
            StandardEvaluationContext.class);
        context.refresh();
        binder.setApplicationContext(context);
    }

    @Test
    void withoutPartitionConfig() {
        MessageHandler handler = binder.createProducerMessageHandler(producerDestination,
            producerProperties, errorChannel);

        Assertions.assertNull(ReflectionTestUtils.getField(handler, PARTITION_ID_EXPRESSION));
        Assertions.assertNull(ReflectionTestUtils.getField(handler, PARTITION_KEY_EXPRESSION));
    }

    @Test
    void withPartitionConfig() {
        producerProperties.setPartitionKeyExpression(new SpelExpressionParser().parseExpression("payload"));
        MessageHandler handler = binder.createProducerMessageHandler(producerDestination,
            producerProperties, errorChannel);

        Assertions.assertNotNull(ReflectionTestUtils.getField(handler, PARTITION_ID_EXPRESSION));
        Assertions.assertNull(ReflectionTestUtils.getField(handler, PARTITION_KEY_EXPRESSION));
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void producerUsesPerMessageDestinationOnlyWhenBindingOptsIn(boolean enabled) {
        String prefix = EventHubsExtendedBindingProperties.PREFIX;
        String producer = prefix + ".bindings.output.producer.";
        MapConfigurationPropertySource source = new MapConfigurationPropertySource(enabled
            ? Map.of(producer + "dynamic-destination-enabled", "true") : Map.of(producer + "sync", "false"));
        binder.setBindingProperties(new Binder(source).bind(prefix, EventHubsExtendedBindingProperties.class).get());
        EventHubsTemplate template = mock(EventHubsTemplate.class);
        when(template.sendAsync(anyString(), ArgumentMatchers.<Message<String>>any())).thenReturn(Mono.empty());
        ReflectionTestUtils.setField(binder, "eventHubsTemplate", template);
        DefaultMessageHandler handler = (DefaultMessageHandler) binder.createProducerMessageHandler(producerDestination,
            new ExtendedProducerProperties<>(binder.getExtendedProducerProperties("output")), errorChannel);
        handler.afterPropertiesSet();

        handler.handleMessage(MessageBuilder.withPayload("test").setHeader(AzureHeaders.NAME, "application-destination").build());

        verify(template).sendAsync(eq(enabled ? "application-destination" : "producer-test"),
            ArgumentMatchers.<Message<String>>any());
    }

}
