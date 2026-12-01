// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.messaging.servicebus;

import com.azure.core.util.BinaryData;
import com.azure.core.util.logging.ClientLogger;
import com.azure.messaging.servicebus.models.ServiceBusReceiveMode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tests session-state routing to the active receiver that delivered the message.
 */
class SessionReceiversTrackerTest {
    private static final byte[] STATE = new byte[] { 5, 6, 7 };

    private static SessionsMessagePump.SessionReceiversTracker newTracker() {
        return new SessionsMessagePump.SessionReceiversTracker(new ClientLogger(SessionReceiversTrackerTest.class), 4,
            "fqdn.servicebus.windows.net", "entity", ServiceBusReceiveMode.PEEK_LOCK, null);
    }

    private static ServiceBusReceivedMessage messageForSession(String sessionId) {
        return messageForSession(sessionId, null);
    }

    private static ServiceBusReceivedMessage messageForSession(String sessionId,
        ServiceBusSessionReactorReceiver receiver) {
        final ServiceBusReceivedMessage message = new ServiceBusReceivedMessage(BinaryData.fromString("data"));
        if (sessionId != null) {
            message.setSessionId(sessionId);
        }
        message.setSessionLink(receiver);
        return message;
    }

    @Test
    void getSessionStateErrorsWhenMessageHasNoSession() {
        StepVerifier.create(newTracker().getSessionState(messageForSession(null)))
            .expectError(IllegalStateException.class)
            .verify();
    }

    @Test
    void getSessionStateErrorsWhenMessageHasEmptySession() {
        StepVerifier.create(newTracker().getSessionState(messageForSession("")))
            .expectErrorMatches(e -> e instanceof IllegalStateException
                && e.getMessage().contains("was not received from a session-enabled entity"))
            .verify();
    }

    @Test
    void setSessionStateErrorsWhenMessageHasEmptySession() {
        StepVerifier.create(newTracker().setSessionState(messageForSession(""), STATE))
            .expectErrorMatches(e -> e instanceof IllegalStateException
                && e.getMessage().contains("was not received from a session-enabled entity"))
            .verify();
    }

    @Test
    void getSessionStateErrorsWhenSessionNotTracked() {
        StepVerifier.create(newTracker().getSessionState(messageForSession("absent-session")))
            .expectError(IllegalStateException.class)
            .verify();
    }

    @Test
    void setSessionStateErrorsWhenSessionNotTracked() {
        StepVerifier.create(newTracker().setSessionState(messageForSession("absent-session"), STATE))
            .expectError(IllegalStateException.class)
            .verify();
    }

    @ParameterizedTest
    @ValueSource(booleans = { true, false })
    void sessionStateRejectsClosedReceiver(boolean read) {
        final SessionsMessagePump.SessionReceiversTracker tracker = newTracker();
        final ServiceBusSessionReactorReceiver receiver = mock(ServiceBusSessionReactorReceiver.class);
        when(receiver.getSessionId()).thenReturn("s1");
        when(receiver.isDisposed()).thenReturn(true);
        when(receiver.getSessionState()).thenReturn(Mono.just(STATE));
        when(receiver.setSessionState(STATE)).thenReturn(Mono.empty());
        tracker.track(receiver);

        final ServiceBusReceivedMessageContext context = new ServiceBusReceivedMessageContext(tracker,
            new ServiceBusMessageContext(messageForSession("s1", receiver)));
        assertThrows(IllegalStateException.class, () -> {
            if (read) {
                context.getSessionState();
            } else {
                context.setSessionState(STATE);
            }
        });
        verify(receiver, never()).getSessionState();
        verify(receiver, never()).setSessionState(STATE);
    }

    @ParameterizedTest
    @ValueSource(booleans = { true, false })
    void sessionStateRejectsReplacementReceiver(boolean read) {
        final SessionsMessagePump.SessionReceiversTracker tracker = newTracker();
        final ServiceBusSessionReactorReceiver original = mock(ServiceBusSessionReactorReceiver.class);
        final ServiceBusSessionReactorReceiver replacement = mock(ServiceBusSessionReactorReceiver.class);
        when(original.getSessionId()).thenReturn("s1");
        when(replacement.getSessionId()).thenReturn("s1");
        when(replacement.getSessionState()).thenReturn(Mono.just(STATE));
        when(replacement.setSessionState(STATE)).thenReturn(Mono.empty());
        tracker.track(original);
        final ServiceBusReceivedMessage message = messageForSession("s1", original);
        final Mono<?> operation = read ? tracker.getSessionState(message) : tracker.setSessionState(message, STATE);
        tracker.track(replacement);
        // The worker can create a context only after another roller has reacquired the same session.
        final ServiceBusReceivedMessageContext context
            = new ServiceBusReceivedMessageContext(tracker, new ServiceBusMessageContext(message));

        StepVerifier.create(operation).expectError(IllegalStateException.class).verify();
        assertThrows(IllegalStateException.class, () -> {
            if (read) {
                context.getSessionState();
            } else {
                context.setSessionState(STATE);
            }
        });
        verify(replacement, never()).getSessionState();
        verify(replacement, never()).setSessionState(STATE);
    }

    @Test
    void getSessionStateDelegatesToTrackedReceiver() {
        final SessionsMessagePump.SessionReceiversTracker tracker = newTracker();
        final ServiceBusSessionReactorReceiver receiver = mock(ServiceBusSessionReactorReceiver.class);
        when(receiver.getSessionId()).thenReturn("s1");
        when(receiver.getSessionState()).thenReturn(Mono.just(STATE));
        tracker.track(receiver);

        StepVerifier.create(tracker.getSessionState(messageForSession("s1", receiver)))
            .expectNextMatches(actual -> Arrays.equals(STATE, actual))
            .verifyComplete();
        verify(receiver).getSessionState();
    }

    @Test
    void setSessionStateDelegatesToTrackedReceiver() {
        final SessionsMessagePump.SessionReceiversTracker tracker = newTracker();
        final ServiceBusSessionReactorReceiver receiver = mock(ServiceBusSessionReactorReceiver.class);
        when(receiver.getSessionId()).thenReturn("s1");
        when(receiver.setSessionState(STATE)).thenReturn(Mono.empty());
        tracker.track(receiver);

        StepVerifier.create(tracker.setSessionState(messageForSession("s1", receiver), STATE)).verifyComplete();
        verify(receiver).setSessionState(STATE);
    }

    /**
     * Session-id lookup is case-insensitive: a receiver tracked under one casing is found by a message whose session
     * id differs only in case (mirrors how {@code track()} and the settlement path key the receivers map).
     */
    @Test
    void getSessionStateLookupIsCaseInsensitive() {
        final SessionsMessagePump.SessionReceiversTracker tracker = newTracker();
        final ServiceBusSessionReactorReceiver receiver = mock(ServiceBusSessionReactorReceiver.class);
        when(receiver.getSessionId()).thenReturn("Session-A");
        when(receiver.getSessionState()).thenReturn(Mono.just(STATE));
        tracker.track(receiver);

        StepVerifier.create(tracker.getSessionState(messageForSession("SESSION-A", receiver)))
            .expectNextMatches(actual -> Arrays.equals(STATE, actual))
            .verifyComplete();
    }
}
