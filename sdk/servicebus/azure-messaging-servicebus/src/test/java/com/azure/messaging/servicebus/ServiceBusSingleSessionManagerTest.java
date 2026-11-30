// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.messaging.servicebus;

import com.azure.core.amqp.AmqpEndpointState;
import com.azure.core.amqp.AmqpRetryOptions;
import com.azure.core.amqp.implementation.MessageSerializer;
import com.azure.core.util.BinaryData;
import com.azure.core.util.logging.ClientLogger;
import com.azure.messaging.servicebus.implementation.DispositionStatus;
import com.azure.messaging.servicebus.implementation.instrumentation.ReceiverKind;
import com.azure.messaging.servicebus.implementation.instrumentation.ServiceBusReceiverInstrumentation;
import org.apache.qpid.proton.message.Message;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

class ServiceBusSingleSessionManagerTest {
    private static final ClientLogger LOGGER = new ClientLogger(ServiceBusSingleSessionManagerTest.class);

    @Mock
    private ServiceBusSessionReactorReceiver sessionReceiver;
    @Mock
    private MessageSerializer serializer;
    @Mock
    private ServiceBusReceiverInstrumentation instrumentation;

    private AutoCloseable mocksCloseable;

    @BeforeEach
    void setup() {
        mocksCloseable = MockitoAnnotations.openMocks(this);
    }

    @AfterEach
    void teardown() throws Exception {
        Mockito.framework().clearInlineMock(this);
        if (mocksCloseable != null) {
            mocksCloseable.close();
        }
    }

    @Test
    void getLinkNameShouldMatchSessionIdCaseInsensitively() {
        final String acceptedSessionId = "Session-ABC";
        final String linkName = "link-1";

        when(sessionReceiver.getSessionId()).thenReturn(acceptedSessionId);
        when(sessionReceiver.getLinkName()).thenReturn(linkName);

        final ServiceBusSingleSessionManager manager = createManager();

        // Exact match
        assertEquals(linkName, manager.getLinkName("Session-ABC"));
        // All lowercase
        assertEquals(linkName, manager.getLinkName("session-abc"));
        // All uppercase
        assertEquals(linkName, manager.getLinkName("SESSION-ABC"));
        // Non-matching value
        assertNull(manager.getLinkName("other-session"));
    }

    @Test
    void updateDispositionShouldMatchSessionIdCaseInsensitively() {
        final String acceptedSessionId = "Session-ABC";
        final String lockToken = "lock-1";

        when(sessionReceiver.getSessionId()).thenReturn(acceptedSessionId);
        when(sessionReceiver.updateDisposition(any(), any())).thenReturn(Mono.empty());

        final ServiceBusSingleSessionManager manager = createManager();

        // Message carries a differently-cased session ID — disposition should still succeed.
        StepVerifier
            .create(manager.updateDisposition(lockToken, "session-abc", DispositionStatus.COMPLETED, null, null, null,
                null))
            .assertNext(result -> assertTrue(result))
            .verifyComplete();

        // Completely different session ID — disposition should error.
        StepVerifier
            .create(manager.updateDisposition(lockToken, "other-session", DispositionStatus.COMPLETED, null, null, null,
                null))
            .verifyError();
    }

    @Test
    void receiveUnwrapsSessionMessageAndPreservesReceiver() {
        final Message original = Message.Factory.create();
        final ServiceBusReceivedMessage received = new ServiceBusReceivedMessage(BinaryData.fromString("data"));
        when(sessionReceiver.getSessionId()).thenReturn("session");
        when(sessionReceiver.receive())
            .thenReturn(Flux.just(new ServiceBusSessionReactorReceiver.SessionMessage(original, sessionReceiver)));
        when(sessionReceiver.getEndpointStates()).thenReturn(Flux.just(AmqpEndpointState.ACTIVE).concatWith(Flux.never()));
        when(sessionReceiver.closeAsync()).thenReturn(Mono.empty());
        when(serializer.deserialize(original, ServiceBusReceivedMessage.class)).thenReturn(received);
        final ServiceBusSingleSessionManager manager = new ServiceBusSingleSessionManager(LOGGER, "test-identifier",
            sessionReceiver, 0, serializer, new AmqpRetryOptions(),
            new ServiceBusReceiverInstrumentation(null, null, "namespace.servicebus.windows.net", "queue", null,
                ReceiverKind.ASYNC_RECEIVER));

        try {
            StepVerifier.create(manager.receiveMessages())
                .assertNext(actual -> {
                    assertSame(received, actual);
                    assertSame(sessionReceiver, actual.getSessionLink());
                })
                .thenCancel()
                .verify();
        } finally {
            manager.close();
        }
    }

    private ServiceBusSingleSessionManager createManager() {
        return new ServiceBusSingleSessionManager(LOGGER, "test-identifier", sessionReceiver, 0, serializer,
            new AmqpRetryOptions(), instrumentation);
    }
}
