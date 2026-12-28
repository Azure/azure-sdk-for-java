// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.spring.cloud.integration.tests.eventhubs;

import com.azure.messaging.eventhubs.EventData;
import com.azure.messaging.eventhubs.EventHubConsumerClient;
import com.azure.messaging.eventhubs.EventHubProducerClient;
import com.azure.messaging.eventhubs.EventProcessorClient;
import com.azure.messaging.eventhubs.PartitionProperties;
import com.azure.messaging.eventhubs.checkpointstore.blob.BlobCheckpointStore;
import com.azure.messaging.eventhubs.models.EventContext;
import com.azure.messaging.eventhubs.models.EventPosition;
import com.azure.messaging.eventhubs.models.PartitionEvent;
import com.azure.messaging.eventhubs.models.SendOptions;
import com.azure.spring.cloud.service.eventhubs.consumer.EventHubsErrorHandler;
import com.azure.spring.cloud.service.eventhubs.consumer.EventHubsRecordMessageListener;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;

import java.time.Duration;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles("eventhubs-sdk-clients")
@Execution(ExecutionMode.SAME_THREAD)
public class EventHubsSdkClientsIT {
    private static final Logger LOGGER = LoggerFactory.getLogger(EventHubsSdkClientsIT.class);
    private static final String PARTITION_ID = "0";
    private static final Duration RECEIVE_TIMEOUT = Duration.ofSeconds(40);

    @Autowired
    private EventHubProducerClient producerClient;

    @Autowired
    private EventHubConsumerClient consumerClient;

    @Autowired
    private EventProcessorClient processorClient;

    @Autowired
    private ProcessorListener processorListener;

    @Autowired
    private BlobCheckpointStore checkpointStore;

    @TestConfiguration
    static class TestConfig {

        @Bean
        ProcessorListener messageListener() {
            return new ProcessorListener();
        }

        @Bean
        EventHubsErrorHandler errorHandler() {
            return errorContext -> LOGGER.warn("Event Hubs processor reported an error.", errorContext.getThrowable());
        }
    }

    @Test
    // Release the synchronous receive link before another test can start a processor in the same group.
    @DirtiesContext
    void testConsumerReceivesEvent() {
        String payload = UUID.randomUUID().toString();
        PartitionProperties partition = consumerClient.getPartitionProperties(PARTITION_ID);
        EventPosition startPosition = partition.isEmpty() ? EventPosition.earliest()
            : EventPosition.fromSequenceNumber(partition.getLastEnqueuedSequenceNumber(), false);
        sendEvent(payload);

        Iterator<PartitionEvent> events =
            consumerClient.receiveFromPartition(PARTITION_ID, 1, startPosition, RECEIVE_TIMEOUT).iterator();
        Assertions.assertTrue(events.hasNext(), "The partition receiver did not receive an event before the timeout.");
        Assertions.assertEquals(payload, events.next().getData().getBodyAsString());
    }

    @Test
    void testProcessorDeliversEventToListener() throws InterruptedException {
        String payload = UUID.randomUUID().toString();
        CountDownLatch received = processorListener.expect(payload);
        try {
            sendEvent(payload);
            processorClient.start();
            Assertions.assertTrue(processorClient.isRunning());
            Assertions.assertTrue(received.await(RECEIVE_TIMEOUT.toSeconds(), TimeUnit.SECONDS),
                "The Event Hubs processor did not receive the test event before the timeout.");
        } finally {
            processorListener.clearExpectation();
            processorClient.stop();
        }
    }

    private void sendEvent(String payload) {
        producerClient.send(List.of(new EventData(payload)), new SendOptions().setPartitionId(PARTITION_ID));
    }

    static final class ProcessorListener implements EventHubsRecordMessageListener {
        private volatile ExpectedEvent expected;

        CountDownLatch expect(String payload) {
            CountDownLatch received = new CountDownLatch(1);
            expected = new ExpectedEvent(payload, received);
            return received;
        }

        void clearExpectation() {
            expected = null;
        }

        @Override
        public void onMessage(EventContext message) {
            ExpectedEvent current = expected;
            if (current != null && current.payload().equals(message.getEventData().getBodyAsString())) {
                current.received().countDown();
            }
        }

        private record ExpectedEvent(String payload, CountDownLatch received) {
        }
    }
}
