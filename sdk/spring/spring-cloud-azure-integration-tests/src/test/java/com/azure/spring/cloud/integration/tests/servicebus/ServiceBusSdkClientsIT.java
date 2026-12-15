// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.spring.cloud.integration.tests.servicebus;

import com.azure.messaging.servicebus.ServiceBusClientBuilder;
import com.azure.messaging.servicebus.ServiceBusMessage;
import com.azure.messaging.servicebus.ServiceBusProcessorClient;
import com.azure.messaging.servicebus.ServiceBusReceivedMessage;
import com.azure.messaging.servicebus.ServiceBusReceivedMessageContext;
import com.azure.messaging.servicebus.ServiceBusReceiverClient;
import com.azure.messaging.servicebus.ServiceBusSenderClient;
import com.azure.spring.cloud.service.servicebus.consumer.ServiceBusErrorHandler;
import com.azure.spring.cloud.service.servicebus.consumer.ServiceBusRecordMessageListener;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.ActiveProfiles;

import java.time.Duration;
import java.util.Iterator;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles("servicebus-sdk-clients")
public class ServiceBusSdkClientsIT {
    private static final Logger LOGGER = LoggerFactory.getLogger(ServiceBusSdkClientsIT.class);
    private static final Duration RECEIVE_TIMEOUT = Duration.ofSeconds(15);

    @Autowired
    private ServiceBusSenderClient senderClient;

    @Autowired
    private ServiceBusReceiverClient receiverClient;

    @Autowired
    private ServiceBusProcessorClient processorClient;

    @Autowired
    private ServiceBusClientBuilder serviceBusClientBuilder;

    @Autowired
    private ProcessorListener processorListener;

    @Value("${spring.cloud.azure.servicebus.processor.entity-name}")
    private String processorQueueName;

    @TestConfiguration
    static class TestConfig {
        @Bean
        ProcessorListener messageListener() {
            return new ProcessorListener();
        }

        @Bean
        ServiceBusErrorHandler errorHandler() {
            return errorContext -> LOGGER.warn("Service Bus processor reported an error.", errorContext.getException());
        }
    }

    @Test
    void testReceiverReceivesAndCompletesMessage() {
        String payload = UUID.randomUUID().toString();
        senderClient.sendMessage(new ServiceBusMessage(payload));

        Iterator<ServiceBusReceivedMessage> messages = receiverClient.receiveMessages(1, RECEIVE_TIMEOUT).iterator();
        Assertions.assertTrue(messages.hasNext(), "The Service Bus receiver did not receive a message before the timeout.");
        ServiceBusReceivedMessage message = messages.next();
        Assertions.assertEquals(payload, message.getBody().toString());
        receiverClient.complete(message);
    }

    @Test
    void testProcessorDeliversMessageToListener() throws InterruptedException {
        String payload = UUID.randomUUID().toString();
        CountDownLatch completed = processorListener.expect(payload);
        try (ServiceBusSenderClient processorSender = serviceBusClientBuilder.sender()
            .queueName(processorQueueName).buildClient()) {
            processorSender.sendMessage(new ServiceBusMessage(payload));
            processorClient.start();
            Assertions.assertTrue(processorClient.isRunning());
            Assertions.assertTrue(completed.await(RECEIVE_TIMEOUT.toSeconds(), TimeUnit.SECONDS),
                "The Service Bus processor did not receive and complete the test message before the timeout.");
        } finally {
            processorListener.clearExpectation();
            processorClient.stop();
        }
        Assertions.assertFalse(processorClient.isRunning());
    }

    static final class ProcessorListener implements ServiceBusRecordMessageListener {
        private volatile ExpectedMessage expected;

        CountDownLatch expect(String payload) {
            CountDownLatch completed = new CountDownLatch(1);
            expected = new ExpectedMessage(payload, completed);
            return completed;
        }

        void clearExpectation() {
            expected = null;
        }

        @Override
        public void onMessage(ServiceBusReceivedMessageContext context) {
            ExpectedMessage current = expected;
            String payload = context.getMessage().getBody().toString();
            // Wait for settlement before the test thread stops the processor.
            context.complete();
            if (current != null && current.payload().equals(payload)) {
                current.completed().countDown();
            }
        }

        private record ExpectedMessage(String payload, CountDownLatch completed) {
        }
    }
}
