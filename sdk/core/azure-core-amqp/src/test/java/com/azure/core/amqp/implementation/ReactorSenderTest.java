// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.core.amqp.implementation;

import com.azure.core.amqp.AmqpConnection;
import com.azure.core.amqp.AmqpEndpointState;
import com.azure.core.amqp.AmqpRetryMode;
import com.azure.core.amqp.AmqpRetryOptions;
import com.azure.core.amqp.AmqpShutdownSignal;
import com.azure.core.amqp.exception.AmqpErrorCondition;
import com.azure.core.amqp.exception.AmqpErrorContext;
import com.azure.core.amqp.exception.AmqpException;
import com.azure.core.amqp.exception.AmqpResponseCode;
import com.azure.core.amqp.exception.OperationCancelledException;
import com.azure.core.amqp.implementation.handler.SendLinkHandler;
import com.azure.core.test.utils.metrics.TestHistogram;
import com.azure.core.test.utils.metrics.TestMeasurement;
import com.azure.core.test.utils.metrics.TestMeter;
import org.apache.qpid.proton.Proton;
import org.apache.qpid.proton.amqp.Symbol;
import org.apache.qpid.proton.amqp.UnsignedLong;
import org.apache.qpid.proton.amqp.messaging.Accepted;
import org.apache.qpid.proton.amqp.messaging.AmqpValue;
import org.apache.qpid.proton.amqp.transaction.TransactionalState;
import org.apache.qpid.proton.amqp.transport.DeliveryState;
import org.apache.qpid.proton.amqp.transport.ErrorCondition;
import org.apache.qpid.proton.codec.ReadableBuffer;
import org.apache.qpid.proton.engine.Delivery;
import org.apache.qpid.proton.engine.EndpointState;
import org.apache.qpid.proton.engine.Sender;
import org.apache.qpid.proton.engine.impl.DeliveryImpl;
import org.apache.qpid.proton.message.Message;
import org.apache.qpid.proton.reactor.Reactor;
import org.apache.qpid.proton.reactor.Selectable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;
import reactor.core.Disposable;
import reactor.core.Exceptions;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.publisher.Sinks;
import reactor.core.scheduler.Scheduler;
import reactor.core.scheduler.Schedulers;
import reactor.test.StepVerifier;
import reactor.test.publisher.TestPublisher;

import java.io.IOException;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link ReactorSender}.
 */
public class ReactorSenderTest {
    private static final Duration VERIFY_TIMEOUT = Duration.ofSeconds(10);
    private static final String HOSTNAME = "hostname";
    private static final String ENTITY_PATH = "entity-path";
    private final TestPublisher<AmqpShutdownSignal> shutdownSignals = TestPublisher.createCold();
    private final TestPublisher<EndpointState> endpointStatePublisher = TestPublisher.createCold();

    @Mock
    private AmqpConnection amqpConnection;
    @Mock
    private Sender sender;
    @Mock
    private SendLinkHandler handler;
    @Mock
    private ReactorProvider reactorProvider;
    @Mock
    private TokenManager tokenManager;
    @Mock
    private Reactor reactor;
    @Mock
    private Selectable selectable;
    @Mock
    private MessageSerializer messageSerializer;
    @Mock
    private TransactionalState transactionalState;
    @Mock
    private ReactorDispatcher reactorDispatcher;
    @Mock
    private Scheduler scheduler;

    @Captor
    private ArgumentCaptor<ReadableBuffer> messageBufferCaptor;

    @Captor
    private ArgumentCaptor<DeliveryState> deliveryStateArgumentCaptor;

    private final TestPublisher<AmqpResponseCode> authorizationResults = TestPublisher.createCold();
    private Message message;
    private AmqpRetryOptions options;
    private AutoCloseable mocksCloseable;
    private ReactorSender reactorSender;

    @BeforeEach
    public void setup() throws IOException {
        mocksCloseable = MockitoAnnotations.openMocks(this);

        doAnswer(invocation -> {
            final Runnable argument = invocation.getArgument(0);
            argument.run();
            return null;
        }).when(scheduler).schedule(any(Runnable.class));
        when(amqpConnection.getShutdownSignals()).thenReturn(shutdownSignals.flux());

        Delivery delivery = mock(Delivery.class);
        when(delivery.getRemoteState()).thenReturn(Accepted.getInstance());
        when(delivery.getTag()).thenReturn("tag".getBytes());
        when(handler.getDeliveredMessages()).thenReturn(Flux.just(delivery));
        when(reactor.selectable()).thenReturn(selectable);

        when(handler.getLinkCredits()).thenReturn(Flux.just(100));

        when(handler.getEndpointStates()).thenReturn(endpointStatePublisher.flux());
        when(handler.getConnectionId()).thenReturn("connectionId");
        endpointStatePublisher.next(EndpointState.ACTIVE);

        when(tokenManager.getAuthorizationResults()).thenReturn(authorizationResults.flux());
        authorizationResults.next(AmqpResponseCode.ACCEPTED);

        when(sender.getCredit()).thenReturn(100);
        when(sender.advance()).thenReturn(true);
        doNothing().when(selectable).setChannel(any());
        doNothing().when(selectable).onReadable(any());
        doNothing().when(selectable).onFree(any());
        doNothing().when(selectable).setReading(true);
        doNothing().when(reactor).update(selectable);

        when(reactorProvider.getReactorDispatcher()).thenReturn(reactorDispatcher);
        when(reactorProvider.getReactorClosed()).thenReturn(Mono.empty());
        when(sender.getRemoteMaxMessageSize()).thenReturn(UnsignedLong.valueOf(1000));

        options = new AmqpRetryOptions().setTryTimeout(Duration.ofSeconds(2)).setMode(AmqpRetryMode.EXPONENTIAL);

        message = Proton.message();
        message.setMessageId("my-message-id");
        message.setGroupId("my-group-id");
        message.setBody(new AmqpValue("hello"));
    }

    @AfterEach
    public void teardown() throws Exception {
        // Tear down any inline mocks to avoid memory leaks.
        // https://github.com/mockito/mockito/wiki/What's-new-in-Mockito-2#mockito-2250
        Mockito.framework().clearInlineMock(this);

        if (mocksCloseable != null) {
            mocksCloseable.close();
        }
    }

    @Test
    public void testLinkSize() {
        reactorSender = new ReactorSender(amqpConnection, ENTITY_PATH, sender, handler, reactorProvider, tokenManager,
            messageSerializer, options, scheduler, AmqpMetricsProvider.noop());

        StepVerifier.create(reactorSender.getLinkSize()).expectNext(1000).expectComplete().verify(VERIFY_TIMEOUT);
        StepVerifier.create(reactorSender.getLinkSize()).expectNext(1000).expectComplete().verify(VERIFY_TIMEOUT);

        verify(sender).getRemoteMaxMessageSize();
    }

    @Test
    public void linkSizeNegotiationPreservesDetachAsRetryExhaustionCause() {
        options.setMaxRetries(0);
        reactorSender = spy(new ReactorSender(amqpConnection, ENTITY_PATH, sender, handler, reactorProvider,
            tokenManager, messageSerializer, options, scheduler, AmqpMetricsProvider.noop()));
        final AmqpException detach
            = new AmqpException(true, AmqpErrorCondition.LINK_DETACH_FORCED, "detached during negotiation", null);
        doReturn(Flux.error(detach).cache(1)).when(reactorSender).getEndpointStates();

        StepVerifier.create(reactorSender.getLinkSize()).expectErrorSatisfies(error -> {
            assertTrue(Exceptions.isRetryExhausted(error));
            Assertions.assertSame(detach, error.getCause());
        }).verify(VERIFY_TIMEOUT);
    }

    /**
     * Verifies that getMaxBatchSize reads the vendor property com.microsoft:max-message-batch-size from the link's
     * remote properties and returns its value.
     */
    @Test
    public void testMaxBatchSizeReadsVendorProperty() {
        // Arrange — vendor property present with UnsignedLong value (typical AMQP encoding)
        final int expectedBatchSize = 1048576; // 1 MB
        final java.util.Map<Symbol, Object> remoteProperties = new java.util.HashMap<>();
        remoteProperties.put(AmqpConstants.MAX_MESSAGE_BATCH_SIZE, UnsignedLong.valueOf(expectedBatchSize));
        when(sender.getRemoteProperties()).thenReturn(remoteProperties);

        reactorSender = new ReactorSender(amqpConnection, ENTITY_PATH, sender, handler, reactorProvider, tokenManager,
            messageSerializer, options, scheduler, AmqpMetricsProvider.noop());

        // Act & Assert — vendor property value is used
        StepVerifier.create(reactorSender.getMaxBatchSize())
            .expectNext(expectedBatchSize)
            .expectComplete()
            .verify(VERIFY_TIMEOUT);

        // Second call returns cached value
        StepVerifier.create(reactorSender.getMaxBatchSize())
            .expectNext(expectedBatchSize)
            .expectComplete()
            .verify(VERIFY_TIMEOUT);

        // getRemoteProperties called only once (value was cached)
        verify(sender, times(1)).getRemoteProperties();
    }

    /**
     * Verifies that getMaxBatchSize falls back to max-message-size when the vendor property is absent.
     */
    @Test
    public void testMaxBatchSizeFallsBackToMaxMessageSize() {
        // Arrange — no vendor property, but max-message-size is available (set in @BeforeEach to 1000)
        when(sender.getRemoteProperties()).thenReturn(null);

        reactorSender = new ReactorSender(amqpConnection, ENTITY_PATH, sender, handler, reactorProvider, tokenManager,
            messageSerializer, options, scheduler, AmqpMetricsProvider.noop());

        // Act & Assert — falls back to getRemoteMaxMessageSize (1000, set in setup)
        StepVerifier.create(reactorSender.getMaxBatchSize()).expectNext(1000).expectComplete().verify(VERIFY_TIMEOUT);
    }

    /**
     * Verifies that getMaxBatchSize falls back to max-message-size when the vendor property contains a
     * non-numeric value.
     */
    @Test
    public void testMaxBatchSizeFallsBackWhenPropertyIsNotNumber() {
        // Arrange — vendor property present but with a String value
        final java.util.Map<Symbol, Object> remoteProperties = new java.util.HashMap<>();
        remoteProperties.put(AmqpConstants.MAX_MESSAGE_BATCH_SIZE, "not-a-number");
        when(sender.getRemoteProperties()).thenReturn(remoteProperties);

        reactorSender = new ReactorSender(amqpConnection, ENTITY_PATH, sender, handler, reactorProvider, tokenManager,
            messageSerializer, options, scheduler, AmqpMetricsProvider.noop());

        // Act & Assert — falls back to getRemoteMaxMessageSize (1000)
        StepVerifier.create(reactorSender.getMaxBatchSize()).expectNext(1000).expectComplete().verify(VERIFY_TIMEOUT);
    }

    /**
     * Verifies that getMaxBatchSize returns a different value from getLinkSize when the vendor property
     * differs from max-message-size (the Premium large-message scenario).
     */
    @Test
    public void testMaxBatchSizeDiffersFromLinkSize() {
        // Arrange — link max-message-size = 100 MB, vendor batch property = 1 MB
        final int maxMessageSize = 100 * 1024 * 1024; // 100 MB
        final int maxBatchSize = 1024 * 1024; // 1 MB
        when(sender.getRemoteMaxMessageSize()).thenReturn(UnsignedLong.valueOf(maxMessageSize));

        final java.util.Map<Symbol, Object> remoteProperties = new java.util.HashMap<>();
        remoteProperties.put(AmqpConstants.MAX_MESSAGE_BATCH_SIZE, UnsignedLong.valueOf(maxBatchSize));
        when(sender.getRemoteProperties()).thenReturn(remoteProperties);

        reactorSender = new ReactorSender(amqpConnection, ENTITY_PATH, sender, handler, reactorProvider, tokenManager,
            messageSerializer, options, scheduler, AmqpMetricsProvider.noop());

        // Act & Assert — getLinkSize returns 100 MB, getMaxBatchSize returns 1 MB
        StepVerifier.create(reactorSender.getLinkSize())
            .expectNext(maxMessageSize)
            .expectComplete()
            .verify(VERIFY_TIMEOUT);

        StepVerifier.create(reactorSender.getMaxBatchSize())
            .expectNext(maxBatchSize)
            .expectComplete()
            .verify(VERIFY_TIMEOUT);
    }

    /**
     * Verifies that getMaxBatchSize returns 0 when both the vendor property and max-message-size are absent.
     * The caller (ServiceBusSenderAsyncClient) handles this with DEFAULT_MAX_BATCH_SIZE_BYTES.
     */
    @Test
    public void testMaxBatchSizeReturnsZeroWhenBothAbsent() {
        // Arrange — no vendor property and no max-message-size
        when(sender.getRemoteProperties()).thenReturn(null);
        when(sender.getRemoteMaxMessageSize()).thenReturn(null);

        reactorSender = new ReactorSender(amqpConnection, ENTITY_PATH, sender, handler, reactorProvider, tokenManager,
            messageSerializer, options, scheduler, AmqpMetricsProvider.noop());

        // Act & Assert — returns 0, caller must handle
        StepVerifier.create(reactorSender.getMaxBatchSize()).expectNext(0).expectComplete().verify(VERIFY_TIMEOUT);
    }

    /**
     * Verifies that getMaxBatchSize falls back to max-message-size when the vendor property is present
     * but has value 0 (UnsignedLong.valueOf(0)).
     */
    @Test
    public void testMaxBatchSizeFallsBackWhenPropertyIsZero() {
        // Arrange — vendor property present but value is 0
        final java.util.Map<Symbol, Object> remoteProperties = new java.util.HashMap<>();
        remoteProperties.put(AmqpConstants.MAX_MESSAGE_BATCH_SIZE, UnsignedLong.valueOf(0));
        when(sender.getRemoteProperties()).thenReturn(remoteProperties);

        reactorSender = new ReactorSender(amqpConnection, ENTITY_PATH, sender, handler, reactorProvider, tokenManager,
            messageSerializer, options, scheduler, AmqpMetricsProvider.noop());

        // Act & Assert — falls back to getRemoteMaxMessageSize (1000, set in @BeforeEach)
        StepVerifier.create(reactorSender.getMaxBatchSize()).expectNext(1000).expectComplete().verify(VERIFY_TIMEOUT);
    }

    @Test
    public void testSendWithTransactionFailed() {
        // Arrange
        final String exceptionString = "fake exception";

        reactorSender = new ReactorSender(amqpConnection, ENTITY_PATH, sender, handler, reactorProvider, tokenManager,
            messageSerializer, options, scheduler, AmqpMetricsProvider.noop());
        final ReactorSender spyReactorSender = spy(reactorSender);

        final Throwable exception = new RuntimeException(exceptionString);
        doReturn(Mono.error(exception)).when(spyReactorSender)
            .send(any(byte[].class), anyInt(), anyInt(), eq(transactionalState));

        // Act
        StepVerifier.create(spyReactorSender.send(message, transactionalState))
            .expectErrorMessage(exceptionString)
            .verify(VERIFY_TIMEOUT);

        // Assert
        verify(sender, times(1)).getRemoteMaxMessageSize();
        verify(spyReactorSender).send(any(byte[].class), anyInt(), eq(DeliveryImpl.DEFAULT_MESSAGE_FORMAT),
            eq(transactionalState));
    }

    /**
     * Testing that we can send message with transaction.
     */
    @Test
    public void testSendWithTransaction() {
        // Arrange
        reactorSender = new ReactorSender(amqpConnection, ENTITY_PATH, sender, handler, reactorProvider, tokenManager,
            messageSerializer, options, scheduler, AmqpMetricsProvider.noop());
        final ReactorSender spyReactorSender = spy(reactorSender);

        doReturn(Mono.empty()).when(spyReactorSender)
            .send(any(byte[].class), anyInt(), anyInt(), eq(transactionalState));

        // Act
        StepVerifier.create(spyReactorSender.send(message, transactionalState)).expectComplete().verify(VERIFY_TIMEOUT);
        StepVerifier.create(spyReactorSender.send(message, transactionalState)).expectComplete().verify(VERIFY_TIMEOUT);

        // Assert
        verify(sender).getRemoteMaxMessageSize();
        verify(spyReactorSender, times(2)).send(any(byte[].class), anyInt(), eq(DeliveryImpl.DEFAULT_MESSAGE_FORMAT),
            eq(transactionalState));
    }

    /**
     * Testing that we can send message with transaction.
     */
    @Test
    public void testSendWithTransactionDeliverySet() throws IOException {
        // Arrange
        // This is specific to this message and needs to align with this message.
        when(sender.send(any(byte[].class), anyInt(), anyInt())).thenReturn(59);
        doAnswer(invocationOnMock -> {
            final Runnable argument = invocationOnMock.getArgument(0);
            argument.run();
            return null;
        }).when(scheduler).schedule(any(Runnable.class), anyLong(), any(TimeUnit.class));

        reactorSender = new ReactorSender(amqpConnection, ENTITY_PATH, sender, handler, reactorProvider, tokenManager,
            messageSerializer, options, scheduler, AmqpMetricsProvider.noop());

        // Creating delivery for sending.
        final Delivery deliveryToSend = mock(Delivery.class);
        doNothing().when(deliveryToSend).setMessageFormat(anyInt());
        doNothing().when(deliveryToSend).disposition(deliveryStateArgumentCaptor.capture());
        when(sender.delivery(any(byte[].class))).thenReturn(deliveryToSend);

        doAnswer(invocationOnMock -> {
            final Runnable work = invocationOnMock.getArgument(0);
            work.run();
            return null;
        }).when(reactorDispatcher).invoke(any(Runnable.class));

        // Act
        StepVerifier.create(reactorSender.send(message, transactionalState))
            .expectError(AmqpException.class) // Because
            // we did
            // not
            // process
            // a
            // "delivered
            // message",
            // it'll
            // timeout.
            .verify(VERIFY_TIMEOUT);

        // Assert
        DeliveryState deliveryState = deliveryStateArgumentCaptor.getValue();
        Assertions.assertSame(transactionalState, deliveryState);
        verify(sender).getRemoteMaxMessageSize();
        verify(sender).advance();
    }

    @Test
    public void testSend() {
        // Arrange
        reactorSender = new ReactorSender(amqpConnection, ENTITY_PATH, sender, handler, reactorProvider, tokenManager,
            messageSerializer, options, scheduler, AmqpMetricsProvider.noop());
        final ReactorSender spyReactorSender = spy(reactorSender);

        doReturn(Mono.empty()).when(spyReactorSender).send(any(byte[].class), anyInt(), anyInt(), isNull());

        // Act
        StepVerifier.create(spyReactorSender.send(message)).expectComplete().verify(VERIFY_TIMEOUT);
        StepVerifier.create(spyReactorSender.send(message)).expectComplete().verify(VERIFY_TIMEOUT);

        // Assert
        verify(sender).getRemoteMaxMessageSize();
        verify(spyReactorSender, times(2)).send(any(byte[].class), anyInt(), anyInt(), isNull());
    }

    @Test
    public void testSendBatch() {
        // Arrange
        final Message message2 = Proton.message();
        message2.setMessageId("id2");
        message2.setBody(new AmqpValue("world"));

        reactorSender = new ReactorSender(amqpConnection, ENTITY_PATH, sender, handler, reactorProvider, tokenManager,
            messageSerializer, options, scheduler, AmqpMetricsProvider.noop());
        final ReactorSender spyReactorSender = spy(reactorSender);

        doReturn(Mono.empty()).when(spyReactorSender).send(any(ReadableBuffer.class), anyInt(), isNull());

        // Act
        StepVerifier.create(spyReactorSender.send(Arrays.asList(message, message2)))
            .expectComplete()
            .verify(VERIFY_TIMEOUT);
        StepVerifier.create(spyReactorSender.send(Arrays.asList(message, message2)))
            .expectComplete()
            .verify(VERIFY_TIMEOUT);

        // Assert
        verify(sender, times(1)).getRemoteMaxMessageSize();
        verify(spyReactorSender, times(2)).send(messageBufferCaptor.capture(), anyInt(), isNull());

        assertFalse(messageBufferCaptor.getAllValues().isEmpty());

        messageBufferCaptor.getAllValues().forEach(delivery -> {
            final Message actual = Proton.message();
            actual.decode(delivery);

            final Object actualMessageId = actual.getMessageId();
            final String actualGroupId = actual.getGroupId();

            assertNotNull(actualMessageId);
            assertTrue(actualMessageId instanceof String);
            assertEquals(message.getMessageId(), actualMessageId);

            assertEquals(message.getGroupId(), actualGroupId);
        });
    }

    @Test
    public void testLinkSizeSmallerThanMessageSize() {
        // Arrange
        when(sender.getRemoteMaxMessageSize()).thenReturn(UnsignedLong.valueOf(10));

        reactorSender = new ReactorSender(amqpConnection, ENTITY_PATH, sender, handler, reactorProvider, tokenManager,
            messageSerializer, options, scheduler, AmqpMetricsProvider.noop());
        final ReactorSender spyReactorSender = spy(reactorSender);

        doReturn(Mono.empty()).when(spyReactorSender).send(any(byte[].class), anyInt(), anyInt(), isNull());

        // Act
        StepVerifier.create(spyReactorSender.send(message)).expectErrorSatisfies(throwable -> {
            Assertions.assertTrue(throwable instanceof AmqpException);
            Assertions.assertTrue(throwable.getMessage()
                .startsWith("Error sending. Size of the payload exceeded " + "maximum message size"));
        }).verify(VERIFY_TIMEOUT);

        // Assert
        verify(sender, times(1)).getRemoteMaxMessageSize();
        verify(spyReactorSender, times(0)).send(any(byte[].class), anyInt(), anyInt(), isNull());
    }

    /**
     * Verifies that when an exception occurs in the parent, the connection is also closed.
     */
    @Test
    void parentDisposesConnection() throws IOException {
        // Arrange
        reactorSender = new ReactorSender(amqpConnection, ENTITY_PATH, sender, handler, reactorProvider, tokenManager,
            messageSerializer, options, scheduler, AmqpMetricsProvider.noop());
        final AmqpShutdownSignal shutdownSignal = new AmqpShutdownSignal(false, false, "Test-shutdown-signal");

        doAnswer(invocationOnMock -> {
            endpointStatePublisher.complete();
            return null;
        }).when(sender).close();

        doAnswer(invocationOnMock -> {
            final Runnable work = invocationOnMock.getArgument(0);
            work.run();
            return null;
        }).when(reactorDispatcher).invoke(any(Runnable.class));

        // Act
        shutdownSignals.next(shutdownSignal);

        // Assert
        assertTrue(reactorSender.isDisposed());

        verify(sender).close();

        endpointStatePublisher.assertNoSubscribers();
        shutdownSignals.assertNoSubscribers();
    }

    /**
     * Verifies that when an exception occurs in the parent, the endpoints are also disposed.
     */
    @Test
    void parentClosesEndpoint() throws IOException {
        // Arrange
        reactorSender = new ReactorSender(amqpConnection, ENTITY_PATH, sender, handler, reactorProvider, tokenManager,
            messageSerializer, options, scheduler, AmqpMetricsProvider.noop());
        final AmqpShutdownSignal shutdownSignal = new AmqpShutdownSignal(false, false, "Test-shutdown-signal");

        doAnswer(invocationOnMock -> {
            endpointStatePublisher.complete();
            return null;
        }).when(sender).close();

        doAnswer(invocationOnMock -> {
            final Runnable work = invocationOnMock.getArgument(0);
            work.run();
            return null;
        }).when(reactorDispatcher).invoke(any(Runnable.class));

        // Act
        StepVerifier.create(reactorSender.getEndpointStates())
            .expectNext(AmqpEndpointState.ACTIVE)
            .then(() -> shutdownSignals.next(shutdownSignal))
            .expectComplete()
            .verify(VERIFY_TIMEOUT);

        // Assert
        assertTrue(reactorSender.isDisposed());

        verify(sender).close();

        endpointStatePublisher.assertNoSubscribers();
        shutdownSignals.assertNoSubscribers();
    }

    /**
     * An error in the handler will also close the sender.
     */
    @Test
    void disposesOnHandlerError() {
        // Arrange
        reactorSender = new ReactorSender(amqpConnection, ENTITY_PATH, sender, handler, reactorProvider, tokenManager,
            messageSerializer, options, scheduler, AmqpMetricsProvider.noop());
        final UnsupportedOperationException testException = new UnsupportedOperationException("test-exception");

        // Act and Assert
        StepVerifier.create(reactorSender.getEndpointStates())
            .expectNext(AmqpEndpointState.ACTIVE)
            .then(() -> endpointStatePublisher.error(testException))
            .expectError(UnsupportedOperationException.class)
            .verify(VERIFY_TIMEOUT);

        // Expect that this Mono has completed.
        StepVerifier.create(reactorSender.isClosed()).expectComplete().verify(VERIFY_TIMEOUT);

        assertTrue(reactorSender.isDisposed());

        endpointStatePublisher.assertNoSubscribers();
        shutdownSignals.assertNoSubscribers();
    }

    /**
     * A complete in the handler will also close the sender.
     */
    @Test
    void disposesOnHandlerComplete() throws IOException {
        // Arrange
        reactorSender = new ReactorSender(amqpConnection, ENTITY_PATH, sender, handler, reactorProvider, tokenManager,
            messageSerializer, options, scheduler, AmqpMetricsProvider.noop());

        doAnswer(invocationOnMock -> {
            final Runnable work = invocationOnMock.getArgument(0);
            work.run();
            return null;
        }).when(reactorDispatcher).invoke(any(Runnable.class));

        // Act and Assert
        StepVerifier.create(reactorSender.getEndpointStates())
            .expectNext(AmqpEndpointState.ACTIVE)
            .then(() -> endpointStatePublisher.complete())
            .expectComplete()
            .verify(VERIFY_TIMEOUT);

        // Expect that this Mono has completed.
        StepVerifier.create(reactorSender.isClosed()).expectComplete().verify(VERIFY_TIMEOUT);

        assertTrue(reactorSender.isDisposed());

        verify(tokenManager).close();

        endpointStatePublisher.assertNoSubscribers();
        shutdownSignals.assertNoSubscribers();
    }

    /**
     * An error in scheduling the close work will close the sender.
     */
    @Test
    void disposesOnErrorSchedulingCloseWork() throws IOException {
        // Arrange
        reactorSender = new ReactorSender(amqpConnection, ENTITY_PATH, sender, handler, reactorProvider, tokenManager,
            messageSerializer, options, scheduler, AmqpMetricsProvider.noop());
        final AtomicBoolean wasClosed = new AtomicBoolean();
        doAnswer(invocationOnMock -> {
            if (wasClosed.get()) {
                throw new RejectedExecutionException("Test-resource-exception");
            } else {
                final Runnable runnable = invocationOnMock.getArgument(0);
                runnable.run();
                return null;
            }
        }).when(reactorDispatcher).invoke(any(Runnable.class));

        // Act and Assert
        StepVerifier.create(reactorSender.closeAsync().doOnSubscribe(subscribed -> wasClosed.set(true)))
            .expectComplete()
            .verify(VERIFY_TIMEOUT);

        // Expect that this Mono has completed.
        StepVerifier.create(reactorSender.isClosed()).expectComplete().verify(VERIFY_TIMEOUT);
    }

    @Test
    void disposeCompletes() throws IOException {
        // Arrange
        reactorSender = new ReactorSender(amqpConnection, ENTITY_PATH, sender, handler, reactorProvider, tokenManager,
            messageSerializer, options, scheduler, AmqpMetricsProvider.noop());
        final String message = "some-message";
        final AmqpErrorCondition errorCondition = AmqpErrorCondition.UNAUTHORIZED_ACCESS;
        final ErrorCondition condition
            = new ErrorCondition(Symbol.getSymbol(errorCondition.getErrorCondition()), "Test-users");

        doAnswer(invocationOnMock -> {
            endpointStatePublisher.complete();
            return null;
        }).when(sender).close();

        doAnswer(invocationOnMock -> {
            final Runnable work = invocationOnMock.getArgument(0);
            work.run();
            return null;
        }).when(reactorDispatcher).invoke(any(Runnable.class));

        // Act
        StepVerifier.create(reactorSender.closeAsync(message, condition)).expectComplete().verify(VERIFY_TIMEOUT);

        // Expect the same outcome.
        StepVerifier.create(reactorSender.closeAsync("something", null)).expectComplete().verify(VERIFY_TIMEOUT);

        // Assert
        assertTrue(reactorSender.isDisposed());

        verify(sender).setCondition(condition);
        verify(sender).close();
        verify(tokenManager).close();

        endpointStatePublisher.assertNoSubscribers();
        shutdownSignals.assertNoSubscribers();
    }

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    void unacknowledgedCloseFinalizesOnDispatcher(boolean callerCancels) throws Exception {
        options.setTryTimeout(Duration.ofMillis(100));
        final ReactorProvider liveProvider = new ReactorProvider();
        final Reactor liveReactor = liveProvider.createReactor("close-test", 65536);
        final Scheduler eventLoop = Schedulers.newSingle("sender-close-test");
        final ReactorExecutor executor = new ReactorExecutor(liveReactor, eventLoop, "close-test",
            mock(AmqpExceptionHandler.class), Duration.ZERO, HOSTNAME);
        when(reactorProvider.getReactorClosed()).thenReturn(executor.isClosed());
        final CountDownLatch localCloseStarted = new CountDownLatch(1);
        final CountDownLatch releaseReactor = new CountDownLatch(1);
        final CountDownLatch forcedCloseObserved = new CountDownLatch(1);
        final CountDownLatch closeTerminated = new CountDownLatch(1);
        final Sinks.Empty<Void> callerCancellation = Sinks.empty();
        final AtomicBoolean firstWork = new AtomicBoolean(true);
        final AtomicReference<Thread> reactorThread = new AtomicReference<>();
        final AtomicReference<Thread> cleanupThread = new AtomicReference<>();
        final AtomicReference<Throwable> closeError = new AtomicReference<>();
        final TestPublisher<Delivery> deliveries = TestPublisher.create();
        final TestPublisher<Integer> credits = TestPublisher.create();
        when(handler.getDeliveredMessages()).thenReturn(deliveries.flux());
        when(handler.getLinkCredits()).thenReturn(credits.flux());

        final org.apache.qpid.proton.engine.Session protonSession = Proton.connection().session();
        final Sender localSender = protonSession.sender("unacknowledged");
        localSender.open();
        final Delivery lateDelivery = localSender.delivery(new byte[] { 1 });
        doAnswer(invocation -> {
            final Runnable work = invocation.getArgument(0);
            final boolean initialClose = firstWork.getAndSet(false);
            if (!initialClose) {
                assertTrue(localCloseStarted.await(VERIFY_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS));
            }
            liveProvider.getReactorDispatcher().invoke(() -> {
                work.run();
                if (initialClose) {
                    reactorThread.set(Thread.currentThread());
                    localCloseStarted.countDown();
                    try {
                        assertTrue(releaseReactor.await(VERIFY_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS));
                    } catch (InterruptedException error) {
                        Thread.currentThread().interrupt();
                        throw new AssertionError(error);
                    }
                    credits.next(1);
                    deliveries.next(lateDelivery);
                }
            });
            if (!initialClose) {
                forcedCloseObserved.countDown();
            }
            return null;
        }).when(reactorDispatcher).invoke(any(Runnable.class));
        doAnswer(invocation -> {
            cleanupThread.set(Thread.currentThread());
            forcedCloseObserved.countDown();
            return null;
        }).when(handler).close();
        reactorSender = new ReactorSender(amqpConnection, ENTITY_PATH, localSender, handler, reactorProvider,
            tokenManager, messageSerializer, options, scheduler, AmqpMetricsProvider.noop());
        Mono<Void> close = reactorSender.closeAsync();
        if (callerCancels) {
            close = close.takeUntilOther(callerCancellation.asMono());
        }

        Disposable closeSubscription = null;
        try {
            executor.start();
            closeSubscription = close.subscribe(ignored -> {
            }, error -> {
                closeError.set(error);
                closeTerminated.countDown();
            }, closeTerminated::countDown);
            assertTrue(localCloseStarted.await(VERIFY_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS));
            if (callerCancels) {
                callerCancellation.tryEmitEmpty();
            }
            assertTrue(forcedCloseObserved.await(VERIFY_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS));
            Assertions.assertNull(cleanupThread.get(), "Teardown must wait for the reactor dispatcher.");
            if (!callerCancels) {
                assertFalse(closeTerminated.await(100, TimeUnit.MILLISECONDS),
                    "Close must not complete before dispatched teardown.");
            }
            releaseReactor.countDown();

            StepVerifier.create(reactorSender.isClosed()).expectComplete().verify(VERIFY_TIMEOUT);
            assertTrue(closeTerminated.await(VERIFY_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS));
            Assertions.assertNull(closeError.get());
            Assertions.assertSame(reactorThread.get(), cleanupThread.get());
            StepVerifier.create(reactorSender.getEndpointStates())
                .expectNext(AmqpEndpointState.ACTIVE)
                .expectComplete()
                .verify(VERIFY_TIMEOUT);
            verify(tokenManager).close();
            verify(handler).close();
            endpointStatePublisher.assertNoSubscribers();
            shutdownSignals.assertNoSubscribers();
            authorizationResults.assertNoSubscribers();
            deliveries.assertNoSubscribers();
            credits.assertNoSubscribers();
            assertEquals(EndpointState.CLOSED, localSender.getLocalState());
            Assertions.assertNotSame(localSender, protonSession.sender("unacknowledged"));

            endpointStatePublisher.complete();
            StepVerifier.create(reactorSender.closeAsync()).expectComplete().verify(VERIFY_TIMEOUT);
            verify(tokenManager, times(1)).close();
        } finally {
            releaseReactor.countDown();
            if (closeSubscription != null) {
                closeSubscription.dispose();
            }
            try {
                executor.closeAsync().block(VERIFY_TIMEOUT);
            } finally {
                eventLoop.dispose();
            }
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    void queuedForcedCloseFinalizesAfterReactorShutdown(boolean callerCancels) throws Exception {
        options.setTryTimeout(Duration.ofMillis(100));
        final Sinks.Empty<Void> reactorClosed = Sinks.empty();
        final CountDownLatch forcedCloseQueued = new CountDownLatch(1);
        final CountDownLatch closeTerminated = new CountDownLatch(1);
        final AtomicBoolean firstWork = new AtomicBoolean(true);
        final AtomicReference<Throwable> closeError = new AtomicReference<>();
        when(reactorProvider.getReactorClosed()).thenReturn(reactorClosed.asMono());
        when(handler.getLinkCredits()).thenReturn(Flux.never());
        doAnswer(invocation -> {
            if (firstWork.getAndSet(false)) {
                ((Runnable) invocation.getArgument(0)).run();
            } else {
                forcedCloseQueued.countDown();
            }
            return null;
        }).when(reactorDispatcher).invoke(any(Runnable.class));
        reactorSender = new ReactorSender(amqpConnection, ENTITY_PATH, sender, handler, reactorProvider, tokenManager,
            messageSerializer, options, scheduler, AmqpMetricsProvider.noop());
        final Disposable closeSubscription = reactorSender.closeAsync().subscribe(ignored -> {
        }, error -> {
            closeError.set(error);
            closeTerminated.countDown();
        }, closeTerminated::countDown);
        try {
            if (callerCancels) {
                closeSubscription.dispose();
            }
            assertTrue(forcedCloseQueued.await(VERIFY_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS));
            verify(handler, Mockito.never()).close();
            verify(sender, Mockito.never()).free();

            reactorClosed.tryEmitEmpty();
            StepVerifier.create(reactorSender.isClosed()).expectComplete().verify(VERIFY_TIMEOUT);
            if (!callerCancels) {
                assertTrue(closeTerminated.await(VERIFY_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS));
            }
            Assertions.assertNull(closeError.get());
            verify(handler).close();
            verify(sender).free();
        } finally {
            reactorClosed.tryEmitEmpty();
            closeSubscription.dispose();
        }
    }

    @ParameterizedTest
    @CsvSource({ "false,false,false", "false,true,false", "true,false,false", "true,true,false", "false,true,true" })
    void dispatchFailureDefersCleanupUntilReactorShutdown(boolean failInitialClose, boolean ioFailure,
        boolean cancelClose) throws Exception {
        options.setTryTimeout(Duration.ofMillis(100));
        final Sinks.Empty<Void> reactorClosed = Sinks.empty();
        final CountDownLatch dispatchFailed = new CountDownLatch(1);
        final CountDownLatch closeTerminated = new CountDownLatch(1);
        final AtomicBoolean firstWork = new AtomicBoolean(true);
        final AtomicReference<Throwable> closeError = new AtomicReference<>();
        when(reactorProvider.getReactorClosed()).thenReturn(reactorClosed.asMono());
        when(handler.getLinkCredits()).thenReturn(Flux.never());
        doAnswer(invocation -> {
            if (!failInitialClose && firstWork.getAndSet(false)) {
                ((Runnable) invocation.getArgument(0)).run();
                return null;
            }
            dispatchFailed.countDown();
            if (ioFailure) {
                throw new IOException("Dispatcher signaling failed.");
            }
            throw new RejectedExecutionException("Dispatcher unavailable.");
        }).when(reactorDispatcher).invoke(any(Runnable.class));
        reactorSender = new ReactorSender(amqpConnection, ENTITY_PATH, sender, handler, reactorProvider, tokenManager,
            messageSerializer, options, scheduler, AmqpMetricsProvider.noop());
        final Disposable closeSubscription = reactorSender.closeAsync().subscribe(ignored -> {
        }, error -> {
            closeError.set(error);
            closeTerminated.countDown();
        }, closeTerminated::countDown);
        try {
            assertTrue(dispatchFailed.await(VERIFY_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS));
            if (cancelClose) {
                closeSubscription.dispose();
            }
            verify(handler, Mockito.never()).close();
            verify(sender, Mockito.never()).free();
            assertEquals(1, closeTerminated.getCount());

            reactorClosed.tryEmitEmpty();
            StepVerifier.create(reactorSender.isClosed()).expectComplete().verify(VERIFY_TIMEOUT);
            if (!cancelClose) {
                assertTrue(closeTerminated.await(VERIFY_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS));
            }
            Assertions.assertNull(closeError.get());
            verify(handler).close();
            verify(sender).free();
            verify(tokenManager).close();
        } finally {
            reactorClosed.tryEmitEmpty();
            closeSubscription.dispose();
        }
    }

    /**
     * When errors happen on the send link handler, any pending sends error out.
     */
    @Test
    void pendingMessagesError() throws IOException {
        // Arrange
        reactorSender = new ReactorSender(amqpConnection, ENTITY_PATH, sender, handler, reactorProvider, tokenManager,
            messageSerializer, options, scheduler, AmqpMetricsProvider.noop());
        final UnsupportedOperationException testException = new UnsupportedOperationException("test-exception");
        final Message message = Proton.message();
        final UnsignedLong size = new UnsignedLong(2048L);
        when(sender.getRemoteMaxMessageSize()).thenReturn(size);

        doAnswer(invocationOnMock -> {
            endpointStatePublisher.error(testException);
            return null;
        }).when(reactorDispatcher).invoke(any(Runnable.class));

        // Act and Assert
        StepVerifier.create(reactorSender.send(message)).then(() -> {
        }).expectError(UnsupportedOperationException.class).verify(VERIFY_TIMEOUT);

        // Expect that this Mono has completed.
        StepVerifier.create(reactorSender.isClosed()).expectComplete().verify(VERIFY_TIMEOUT);

        assertTrue(reactorSender.isDisposed());

        endpointStatePublisher.assertNoSubscribers();
        shutdownSignals.assertNoSubscribers();
    }

    /**
     * When errors happen on the send link handler, any pending sends error out.
     */
    @Test
    void pendingMessagesErrorWithShutdown() throws IOException {
        // Arrange
        reactorSender = new ReactorSender(amqpConnection, ENTITY_PATH, sender, handler, reactorProvider, tokenManager,
            messageSerializer, options, scheduler, AmqpMetricsProvider.noop());
        final Message message = Proton.message();
        final UnsignedLong size = new UnsignedLong(2048L);
        when(sender.getRemoteMaxMessageSize()).thenReturn(size);

        final AmqpShutdownSignal shutdownSignal = new AmqpShutdownSignal(false, false, "Test-shutdown-signal");

        final AtomicBoolean isEmitted = new AtomicBoolean();
        doAnswer(invocationOnMock -> {
            if (isEmitted.getAndSet(true)) {
                final Runnable runnable = invocationOnMock.getArgument(0);
                runnable.run();
            } else {
                shutdownSignals.next(shutdownSignal);
            }
            return null;
        }).when(reactorDispatcher).invoke(any(Runnable.class));

        doAnswer(invocationOnMock -> {
            endpointStatePublisher.complete();
            return null;
        }).when(sender).close();

        // Act and Assert
        StepVerifier.create(reactorSender.send(message)).expectErrorSatisfies(error -> {
            assertTrue(error instanceof AmqpException);

            final AmqpException amqpException = (AmqpException) error;
            assertTrue(amqpException.isTransient());
            assertTrue(amqpException.getMessage().contains("not complete sends"));
        }).verify(VERIFY_TIMEOUT);

        assertTrue(reactorSender.isDisposed());

        endpointStatePublisher.assertNoSubscribers();
        shutdownSignals.assertNoSubscribers();
    }

    @Test
    void closesWhenNoLongerAuthorized() throws IOException {
        // Arrange
        reactorSender = new ReactorSender(amqpConnection, ENTITY_PATH, sender, handler, reactorProvider, tokenManager,
            messageSerializer, options, scheduler, AmqpMetricsProvider.noop());
        final AmqpException error = new AmqpException(false, AmqpErrorCondition.ILLEGAL_STATE, "not-allowed",
            new AmqpErrorContext("foo-bar"));

        final Message message = mock(Message.class);

        doAnswer(invocationOnMock -> {
            final Runnable work = invocationOnMock.getArgument(0);
            work.run();
            return null;
        }).when(reactorDispatcher).invoke(any(Runnable.class));

        // Act

        // Assert and Act
        StepVerifier.create(reactorSender.send(message))
            .then(() -> authorizationResults.error(error))
            .expectError(OperationCancelledException.class)
            .verify(VERIFY_TIMEOUT);
    }

    @Test
    void closesWhenAuthorizationResultsComplete() throws IOException {
        // Arrange
        reactorSender = new ReactorSender(amqpConnection, ENTITY_PATH, sender, handler, reactorProvider, tokenManager,
            messageSerializer, options, scheduler, AmqpMetricsProvider.noop());

        doAnswer(invocationOnMock -> {
            final Runnable work = invocationOnMock.getArgument(0);
            work.run();
            return null;
        }).when(reactorDispatcher).invoke(any(Runnable.class));

        doAnswer(invocationOnMock -> {
            endpointStatePublisher.complete();
            return null;
        }).when(sender).close();

        // Assert and Act
        StepVerifier.create(reactorSender.send(message))
            .then(() -> authorizationResults.complete())
            .expectError(OperationCancelledException.class)
            .verify(VERIFY_TIMEOUT);
    }

    @Test
    public void sendWorkTimeout() throws IOException {
        // Arrange
        final AmqpRetryOptions noRetryOptions
            = new AmqpRetryOptions().setTryTimeout(Duration.ofSeconds(2)).setMaxRetries(0);
        final long milliseconds = noRetryOptions.getTryTimeout().toMillis();

        doAnswer(invocationOnMock -> {
            final Runnable runnable = invocationOnMock.getArgument(0);
            runnable.run();
            return null;
        }).when(reactorDispatcher).invoke(any(Runnable.class));

        doAnswer(invocation -> {
            final Runnable argument = invocation.getArgument(0);
            argument.run();
            return null;
        }).when(scheduler).schedule(any(Runnable.class), eq(milliseconds), eq(TimeUnit.MILLISECONDS));

        final Delivery delivery = mock(Delivery.class);
        when(sender.delivery(any())).thenReturn(delivery);
        when(sender.advance()).thenReturn(true);
        when(sender.send(any(), eq(0), anyInt())).thenAnswer(invocation -> invocation.getArgument(2));

        reactorSender = new ReactorSender(amqpConnection, ENTITY_PATH, sender, handler, reactorProvider, tokenManager,
            messageSerializer, noRetryOptions, scheduler, AmqpMetricsProvider.noop());

        // Act
        StepVerifier.create(reactorSender.send(message)).expectErrorSatisfies(error -> {
            assertTrue(error instanceof AmqpException);
            assertEquals(AmqpErrorCondition.TIMEOUT_ERROR, ((AmqpException) error).getErrorCondition());
        }).verify(VERIFY_TIMEOUT);

        // Assert
        verify(sender).getRemoteMaxMessageSize();
        verify(scheduler).schedule(any(Runnable.class), eq(milliseconds), eq(TimeUnit.MILLISECONDS));
    }

    @Test
    public void sendWorkMetrics() throws IOException {
        // Arrange
        final long milliseconds = options.getTryTimeout().toMillis();

        doAnswer(invocationOnMock -> {
            final Runnable runnable = invocationOnMock.getArgument(0);
            runnable.run();
            return null;
        }).when(reactorDispatcher).invoke(any(Runnable.class));

        doAnswer(invocation -> {
            final Runnable argument = invocation.getArgument(0);
            argument.run();
            return null;
        }).when(scheduler).schedule(any(Runnable.class), eq(milliseconds), eq(TimeUnit.MILLISECONDS));

        final Delivery delivery = mock(Delivery.class);
        when(sender.delivery(any())).thenReturn(delivery);
        when(sender.advance()).thenReturn(true);
        when(sender.send(any(), anyInt(), anyInt())).thenAnswer(invocation -> invocation.getArgument(2));

        TestMeter meter = new TestMeter();
        ReactorSender reactorSenderWithMetrics
            = new ReactorSender(amqpConnection, ENTITY_PATH, sender, handler, reactorProvider, tokenManager,
                messageSerializer, options, scheduler, new AmqpMetricsProvider(meter, HOSTNAME, ENTITY_PATH));

        // Act
        StepVerifier.create(reactorSenderWithMetrics.send(message))
            .expectError(AmqpException.class)
            .verify(VERIFY_TIMEOUT);

        // Assert
        TestHistogram sendDuration = meter.getHistograms().get("messaging.az.amqp.producer.send.duration");
        List<TestMeasurement<Double>> measurements = sendDuration.getMeasurements();
        assertEquals(1, measurements.size());
        assertEquals(HOSTNAME, measurements.get(0).getAttributes().get(ClientConstants.HOSTNAME_KEY));
        assertEquals(ENTITY_PATH, measurements.get(0).getAttributes().get(ClientConstants.ENTITY_NAME_KEY));

        // TODO: how to test retries?
    }
}
