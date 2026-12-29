// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.spring.cloud.stream.binder.servicebus.implementation;

import com.azure.messaging.servicebus.ServiceBusReceivedMessageContext;
import com.azure.messaging.servicebus.models.DeadLetterOptions;
import com.azure.spring.cloud.service.servicebus.properties.ServiceBusEntityType;
import com.azure.spring.cloud.stream.binder.servicebus.core.implementation.provisioning.ServiceBusChannelProvisioner;
import com.azure.spring.cloud.stream.binder.servicebus.core.properties.ServiceBusBindingProperties;
import com.azure.spring.cloud.stream.binder.servicebus.core.properties.ServiceBusConsumerProperties;
import com.azure.spring.cloud.stream.binder.servicebus.core.properties.ServiceBusExtendedBindingProperties;
import com.azure.spring.integration.core.handler.DefaultMessageHandler;
import com.azure.spring.messaging.AzureHeaders;
import com.azure.spring.messaging.servicebus.core.ServiceBusTemplate;
import com.azure.spring.messaging.servicebus.core.properties.ServiceBusContainerProperties;
import com.azure.spring.messaging.servicebus.support.ServiceBusMessageHeaders;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;
import org.springframework.cloud.stream.binder.BinderHeaders;
import org.springframework.cloud.stream.binder.ExtendedConsumerProperties;
import org.springframework.cloud.stream.binder.ExtendedProducerProperties;
import org.springframework.cloud.stream.binder.HeaderMode;
import org.springframework.cloud.stream.provisioning.ConsumerDestination;
import org.springframework.cloud.stream.provisioning.ProducerDestination;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.integration.context.IntegrationContextUtils;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageHandler;
import org.springframework.messaging.support.ErrorMessage;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.test.util.ReflectionTestUtils;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class ServiceBusMessageChannelBinderTest {

    @Mock
    private ConsumerDestination consumerDestination;
    @Captor
    private ArgumentCaptor<DeadLetterOptions> captor;

    private final ServiceBusExtendedBindingProperties extendedBindingProperties =
        new ServiceBusExtendedBindingProperties();

    private ExtendedConsumerProperties<ServiceBusConsumerProperties> consumerProperties;

    private final ServiceBusConsumerProperties serviceBusConsumerProperties = new ServiceBusConsumerProperties();

    private final ServiceBusMessageChannelTestBinder binder = new ServiceBusMessageChannelTestBinder(
        BinderHeaders.STANDARD_HEADERS, new ServiceBusChannelProvisioner());

    private static final String ENTITY_NAME = "test-entity";
    private static final String GROUP = "test";
    private static final String NAMESPACE_NAME = "test-namespace";
    private static final String CREATE_CONTAINER_PROPERTIES_METHOD_NAME = "createContainerProperties";
    private static final String GET_ERROR_MESSAGE_HANDLER_METHOD_NAME = "getErrorMessageHandler";

    @BeforeEach
    void init() {
        MockitoAnnotations.openMocks(this);
        GenericApplicationContext context = new GenericApplicationContext();
        context.registerBean(IntegrationContextUtils.INTEGRATION_EVALUATION_CONTEXT_BEAN_NAME,
            StandardEvaluationContext.class);
        context.refresh();
        binder.setApplicationContext(context);
    }

    @Test
    void testAbandonCalledForError() {
        prepareConsumerProperties();
        when(consumerDestination.getName()).thenReturn(ENTITY_NAME);
        binder.createConsumerEndpoint(consumerDestination, GROUP, consumerProperties);
        MessageHandler handler = ReflectionTestUtils.invokeMethod(
            binder,
            ServiceBusMessageChannelTestBinder.class,
            GET_ERROR_MESSAGE_HANDLER_METHOD_NAME,
            consumerDestination, GROUP, consumerProperties);
        ServiceBusReceivedMessageContext messageContext = mock(ServiceBusReceivedMessageContext.class);
        Message<String> originalMessage = MessageBuilder.withPayload("test")
            .setHeader(ServiceBusMessageHeaders.RECEIVED_MESSAGE_CONTEXT, messageContext).build();
        ErrorMessage msg = new ErrorMessage(new RuntimeException(), originalMessage);
        handler.handleMessage(msg);
        verify(messageContext).abandon();
    }

    @Test
    void testDeadLetterCalledForError() {
        prepareConsumerProperties();
        consumerProperties.getExtension().setRequeueRejected(true);
        when(consumerDestination.getName()).thenReturn(ENTITY_NAME);
        binder.createConsumerEndpoint(consumerDestination, GROUP, consumerProperties);
        MessageHandler handler = ReflectionTestUtils.invokeMethod(
            binder,
            ServiceBusMessageChannelTestBinder.class,
            GET_ERROR_MESSAGE_HANDLER_METHOD_NAME,
            consumerDestination, GROUP, consumerProperties);
        ServiceBusReceivedMessageContext messageContext = mock(ServiceBusReceivedMessageContext.class);

        Message<String> originalMessage = MessageBuilder.withPayload("test")
            .setHeader(ServiceBusMessageHeaders.RECEIVED_MESSAGE_CONTEXT, messageContext).build();
        String description = "testDescription";
        ErrorMessage msg = new ErrorMessage(new RuntimeException(description), originalMessage);
        handler.handleMessage(msg);
        verify(messageContext, never()).deadLetter();
        verify(messageContext).deadLetter(captor.capture());
        assertEquals("exception-message", captor.getValue().getDeadLetterReason());
        assertEquals(description, captor.getValue().getDeadLetterErrorDescription());
        verifyNoMoreInteractions(messageContext);
    }

    @Test
    void testCreateContainerProperties() {
        prepareConsumerProperties();
        when(consumerDestination.getName()).thenReturn(ENTITY_NAME);
        ServiceBusContainerProperties containerProperties = ReflectionTestUtils.invokeMethod(
            binder,
            ServiceBusMessageChannelTestBinder.class,
            CREATE_CONTAINER_PROPERTIES_METHOD_NAME,
            consumerDestination, GROUP, consumerProperties);

        assertThat(containerProperties.getEntityName()).isEqualTo(consumerDestination.getName());
        assertThat(containerProperties.getSubscriptionName()).isEqualTo(GROUP);
        assertThat(containerProperties.getNamespace()).isEqualTo(serviceBusConsumerProperties.getNamespace());
        assertThat(containerProperties.getEntityType()).isEqualTo(serviceBusConsumerProperties.getEntityType());
        assertThat(containerProperties.getAutoComplete()).isEqualTo(serviceBusConsumerProperties.getAutoComplete());
        assertThat(containerProperties.getRetry().getTryTimeout()).isEqualTo(serviceBusConsumerProperties.getRetry().getTryTimeout());

    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void producerUsesPerMessageDestinationOnlyWhenBindingOptsIn(boolean enabled) {
        String prefix = "spring.cloud.stream.servicebus";
        String producer = prefix + ".bindings.output.producer.";
        MapConfigurationPropertySource source = new MapConfigurationPropertySource(enabled
            ? Map.of(producer + "dynamic-destination-enabled", "true") : Map.of(producer + "sync", "false"));
        binder.setBindingProperties(new Binder(source).bind(prefix, ServiceBusExtendedBindingProperties.class).get());
        ServiceBusTemplate template = mock(ServiceBusTemplate.class);
        when(template.sendAsync(anyString(), ArgumentMatchers.<Message<String>>any())).thenReturn(Mono.empty());
        ReflectionTestUtils.setField(binder, "serviceBusTemplate", template);
        ProducerDestination producerDestination = mock(ProducerDestination.class);
        when(producerDestination.getName()).thenReturn(ENTITY_NAME);
        DefaultMessageHandler handler = (DefaultMessageHandler) binder.createProducerMessageHandler(producerDestination,
            new ExtendedProducerProperties<>(binder.getExtendedProducerProperties("output")), null);
        handler.afterPropertiesSet();

        handler.handleMessage(MessageBuilder.withPayload("test").setHeader(AzureHeaders.NAME, "application-destination").build());

        verify(template).sendAsync(eq(enabled ? "application-destination" : ENTITY_NAME),
            ArgumentMatchers.<Message<String>>any());
    }

    private void prepareConsumerProperties() {
        serviceBusConsumerProperties.setEntityName(ENTITY_NAME);
        serviceBusConsumerProperties.setSubscriptionName(GROUP);
        serviceBusConsumerProperties.setEntityType(ServiceBusEntityType.TOPIC);
        serviceBusConsumerProperties.setNamespace(NAMESPACE_NAME);
        serviceBusConsumerProperties.getRetry().setTryTimeout(Duration.ofMinutes(5));
        serviceBusConsumerProperties.setAutoComplete(false);
        ServiceBusBindingProperties bindingProperties = new ServiceBusBindingProperties();
        bindingProperties.setConsumer(serviceBusConsumerProperties);

        extendedBindingProperties.setBindings(new HashMap<String, ServiceBusBindingProperties>() {
            {
                put(ENTITY_NAME, bindingProperties);
            }
        });
        binder.setBindingProperties(extendedBindingProperties);

        consumerProperties = new ExtendedConsumerProperties<>(serviceBusConsumerProperties);
        consumerProperties.setHeaderMode(HeaderMode.embeddedHeaders);
    }
}
