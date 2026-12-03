// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.messaging.servicebus.implementation;

import com.azure.core.amqp.AmqpConnection;
import com.azure.core.amqp.AmqpEndpointState;
import com.azure.core.amqp.AmqpRetryOptions;
import com.azure.core.amqp.AmqpSession;
import com.azure.core.amqp.exception.AmqpErrorCondition;
import com.azure.core.amqp.exception.AmqpException;
import com.azure.core.amqp.implementation.ConnectionOptions;
import com.azure.core.amqp.implementation.MessageSerializer;
import com.azure.core.amqp.implementation.ProtonSessionWrapper;
import com.azure.core.amqp.implementation.ReactorDispatcher;
import com.azure.core.amqp.implementation.ReactorHandlerProvider;
import com.azure.core.amqp.implementation.ReactorProvider;
import com.azure.core.amqp.implementation.TokenManagerProvider;
import com.azure.core.amqp.implementation.TokenManager;
import com.azure.core.amqp.implementation.handler.ConnectionHandler;
import com.azure.core.amqp.implementation.handler.ReceiveLinkHandler;
import com.azure.core.amqp.implementation.handler.SessionHandler;
import com.azure.messaging.servicebus.models.ServiceBusReceiveMode;
import org.apache.qpid.proton.engine.EndpointState;
import org.apache.qpid.proton.engine.Receiver;
import org.apache.qpid.proton.engine.Record;
import org.apache.qpid.proton.engine.Session;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mockito;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.publisher.Sinks;
import reactor.test.StepVerifier;

import java.io.IOException;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.concurrent.atomic.AtomicReference;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ServiceBusReactorAmqpConnectionTest {
    @AfterEach
    void teardown() {
        Mockito.framework().clearInlineMock(this);
    }

    @ParameterizedTest
    @CsvSource({
        "false,false,LINK_DETACH_FORCED",
        "false,true,LINK_DETACH_FORCED",
        "true,false,LINK_DETACH_FORCED",
        "true,true,LINK_DETACH_FORCED",
        "false,false,CONNECTION_FORCED",
        "false,true,CONNECTION_FORCED",
        "true,false,CONNECTION_FORCED",
        "true,true,CONNECTION_FORCED",
        "false,false,RESOURCE_LIMIT_EXCEEDED",
        "false,true,RESOURCE_LIMIT_EXCEEDED",
        "true,false,RESOURCE_LIMIT_EXCEEDED",
        "true,true,RESOURCE_LIMIT_EXCEEDED",
        "false,false,NOT_ALLOWED",
        "false,true,NOT_ALLOWED",
        "true,false,NOT_ALLOWED",
        "true,true,NOT_ALLOWED" })
    void receiveLinkFailureRemovesOnlyItsSession(boolean sessionReceiver, boolean replaceBeforeFailure,
        AmqpErrorCondition condition) {
        final ServiceBusSession failed = mock(ServiceBusSession.class);
        final ServiceBusSession replacement = mock(ServiceBusSession.class);
        when(failed.getSessionName()).thenReturn("cached-session");
        final Sinks.One<ServiceBusReceiveLink> pending = Sinks.one();
        when(failed.createConsumer(anyString(), anyString(), any(), any(), any(), any(), anyString()))
            .thenReturn(pending.asMono());
        when(failed.createConsumer(anyString(), anyString(), any(), any(), any(), any(), anyString(), anyString()))
            .thenReturn(pending.asMono());
        final AtomicReference<AmqpSession> cached = new AtomicReference<>(failed);
        final ServiceBusReactorAmqpConnection connection = connectionWithSessionCache(cached);
        final AmqpException error = new AmqpException(true, condition, "receive failure", null);
        final Mono<ServiceBusReceiveLink> link = sessionReceiver
            ? connection.createReceiveLink("link", "entity", ServiceBusReceiveMode.PEEK_LOCK, null,
                MessagingEntityType.QUEUE, "client", "session-id")
            : connection.createReceiveLink("link", "entity", ServiceBusReceiveMode.PEEK_LOCK, null,
                MessagingEntityType.QUEUE, "client");
        StepVerifier.create(link).then(() -> {
            if (replaceBeforeFailure) {
                cached.set(replacement);
            }
            pending.emitError(error, Sinks.EmitFailureHandler.FAIL_FAST);
        }).expectErrorMatches(actual -> actual == error).verify(Duration.ofSeconds(5));
        if (replaceBeforeFailure) {
            Assertions.assertSame(replacement, cached.get());
        } else if (condition == AmqpErrorCondition.CONNECTION_FORCED) {
            Assertions.assertNull(cached.get());
        } else {
            Assertions.assertSame(failed, cached.get());
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    void closedSessionIsEvictedForLinkFailure(boolean sessionReceiver) {
        final ServiceBusSession failed = mock(ServiceBusSession.class);
        when(failed.getSessionName()).thenReturn("cached-session");
        when(failed.isDisposed()).thenReturn(true);
        final AmqpException error = new AmqpException(true, "closed session", null);
        when(failed.createConsumer(anyString(), anyString(), any(), any(), any(), any(), anyString()))
            .thenReturn(Mono.error(error));
        when(failed.createConsumer(anyString(), anyString(), any(), any(), any(), any(), anyString(), anyString()))
            .thenReturn(Mono.error(error));
        final AtomicReference<AmqpSession> cached = new AtomicReference<>(failed);
        final ServiceBusReactorAmqpConnection connection = connectionWithSessionCache(cached);
        final Mono<ServiceBusReceiveLink> link = sessionReceiver
            ? connection.createReceiveLink("link", "entity", ServiceBusReceiveMode.PEEK_LOCK, null,
                MessagingEntityType.QUEUE, "client", "session-id")
            : connection.createReceiveLink("link", "entity", ServiceBusReceiveMode.PEEK_LOCK, null,
                MessagingEntityType.QUEUE, "client");
        StepVerifier.create(link).expectErrorMatches(actual -> actual == error).verify(Duration.ofSeconds(5));
        Assertions.assertNull(cached.get());
    }

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    void authorizationLinkFailurePreservesActiveSiblingSession(boolean sessionReceiver) throws IOException {
        final AmqpRetryOptions retryOptions = new AmqpRetryOptions();
        final ReactorDispatcher dispatcher = mock(ReactorDispatcher.class);
        doAnswer(invocation -> {
            invocation.<Runnable>getArgument(0).run();
            return null;
        }).when(dispatcher).invoke(any(Runnable.class));
        final ReactorProvider provider = mock(ReactorProvider.class);
        when(provider.getReactorDispatcher()).thenReturn(dispatcher);
        final Session session = mock(Session.class);
        final SessionHandler sessionHandler = mock(SessionHandler.class);
        when(sessionHandler.getSessionName()).thenReturn("cached-session");
        when(sessionHandler.getId()).thenReturn("session-id");
        when(sessionHandler.getEndpointStates()).thenReturn(Flux.just(EndpointState.ACTIVE).concatWith(Flux.never()));
        final ProtonSessionWrapper proton = new ProtonSessionWrapper(session, sessionHandler, provider);
        final Receiver receiver = mock(Receiver.class);
        when(receiver.attachments()).thenReturn(mock(Record.class));
        when(session.receiver("sibling")).thenReturn(receiver);
        final AmqpConnection parent = mock(AmqpConnection.class);
        when(parent.getShutdownSignals()).thenReturn(Flux.never());
        final ReactorHandlerProvider handlers = mock(ReactorHandlerProvider.class);
        when(handlers.createReceiveLinkHandler(any(), any(), any(), any())).thenReturn(mock(ReceiveLinkHandler.class));
        final TokenManager authorized = mock(TokenManager.class);
        final TokenManager rejected = mock(TokenManager.class);
        when(authorized.authorize()).thenReturn(Mono.just(1L));
        final AmqpException failure
            = new AmqpException(false, AmqpErrorCondition.OPERATION_CANCELLED, "CBS link failed", null);
        when(rejected.authorize()).thenReturn(Mono.error(failure));
        final TokenManagerProvider tokens = mock(TokenManagerProvider.class);
        when(tokens.getTokenManager(any(), eq("entity"))).thenReturn(authorized, rejected);
        final ServiceBusReactorReceiver sibling = mock(ServiceBusReactorReceiver.class);
        when(sibling.getEndpointStates()).thenReturn(Flux.just(AmqpEndpointState.ACTIVE).concatWith(Flux.never()));
        final OffsetDateTime lockedUntil = OffsetDateTime.now().plusMinutes(1);
        when(sibling.getSessionLockedUntil()).thenReturn(Mono.just(lockedUntil));
        when(sibling.closeAsync(anyString(), isNull())).thenReturn(Mono.empty());
        final ServiceBusAmqpLinkProvider links = mock(ServiceBusAmqpLinkProvider.class);
        when(links.createReceiveLink(any(), anyString(), any(), any(ReceiveLinkHandler.class), any(), any(), any(),
            any())).thenReturn(sibling);
        final ServiceBusReactorSession shared
            = new ServiceBusReactorSession(parent, proton, handlers, links, Mono.never(), tokens,
                mock(MessageSerializer.class), retryOptions, new ServiceBusCreateSessionOptions(false), false);
        final AtomicReference<AmqpSession> cached = new AtomicReference<>(shared);
        final ServiceBusReactorAmqpConnection connection = connectionWithSessionCache(cached);
        try {
            StepVerifier.create(connection.createReceiveLink("sibling", "entity", ServiceBusReceiveMode.PEEK_LOCK, null,
                MessagingEntityType.QUEUE, "client", "locked-session")).expectNext(sibling).verifyComplete();
            final Mono<ServiceBusReceiveLink> failing = sessionReceiver
                ? connection.createReceiveLink("failing", "entity", ServiceBusReceiveMode.PEEK_LOCK, null,
                    MessagingEntityType.QUEUE, "client", "other-session")
                : connection.createReceiveLink("failing", "entity", ServiceBusReceiveMode.PEEK_LOCK, null,
                    MessagingEntityType.QUEUE, "client");
            StepVerifier.create(failing).expectErrorMatches(actual -> actual == failure).verify(Duration.ofSeconds(5));
            Assertions.assertSame(shared, cached.get());
            Assertions.assertFalse(shared.isDisposed());
            verify(sibling, never()).closeAsync(anyString(), any());
            StepVerifier.create(sibling.getSessionLockedUntil()).expectNext(lockedUntil).verifyComplete();
            StepVerifier.create(connection.createReceiveLink("sibling", "entity", ServiceBusReceiveMode.PEEK_LOCK, null,
                MessagingEntityType.QUEUE, "client", "locked-session")).expectNext(sibling).verifyComplete();
        } finally {
            shared.closeAsync().block(Duration.ofSeconds(5));
        }
    }

    private ServiceBusReactorAmqpConnection connectionWithSessionCache(AtomicReference<AmqpSession> cached) {
        final AmqpSession initial = cached.get();
        final ConnectionOptions options = mock(ConnectionOptions.class);
        when(options.getRetry()).thenReturn(new AmqpRetryOptions());
        final ReactorHandlerProvider handlers = mock(ReactorHandlerProvider.class);
        final ConnectionHandler handler = mock(ConnectionHandler.class);
        when(handlers.createConnectionHandler(anyString(), any())).thenReturn(handler);
        when(handler.getEndpointStates()).thenReturn(Flux.never());
        return new ServiceBusReactorAmqpConnection("connection", options, mock(ReactorProvider.class), handlers,
            mock(ServiceBusAmqpLinkProvider.class), mock(TokenManagerProvider.class), null, false, true, false) {
            @Override
            public Mono<AmqpSession> createSession(String name) {
                return Mono.just(cached.get());
            }

            @Override
            protected boolean removeSession(String name, AmqpSession expected) {
                Assertions.assertEquals("cached-session", name);
                Assertions.assertSame(initial, expected);
                if (cached.compareAndSet(expected, null)) {
                    expected.dispose();
                    return true;
                }
                return false;
            }
        };
    }
}
