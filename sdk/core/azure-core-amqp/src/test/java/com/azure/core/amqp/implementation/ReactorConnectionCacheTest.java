// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.core.amqp.implementation;

import com.azure.core.amqp.AmqpRetryOptions;
import com.azure.core.amqp.AmqpRetryPolicy;
import com.azure.core.amqp.exception.AmqpException;
import com.azure.core.amqp.implementation.handler.ConnectionHandler;
import org.apache.qpid.proton.amqp.transport.ReceiverSettleMode;
import org.apache.qpid.proton.amqp.transport.SenderSettleMode;
import org.apache.qpid.proton.engine.Connection;
import org.apache.qpid.proton.engine.EndpointState;
import org.apache.qpid.proton.reactor.Reactor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.publisher.Sinks;
import reactor.test.StepVerifier;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Duration;
import java.util.Deque;
import java.util.HashMap;
import java.util.Objects;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class ReactorConnectionCacheTest {
    private static final String FQDN = "contoso-shopping.servicebus.windows.net";
    private static final String ENTITY_PATH = "orders";
    private static final Duration VERIFY_TIMEOUT = Duration.ofSeconds(30);
    @Mock
    private AmqpRetryPolicy retryPolicy;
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
    public void shouldGetConnection() {
        final ConnectionSupplier connectionSupplier = new ConnectionSupplier();
        final ReactorConnectionCache<ReactorConnection> connectionCache
            = new ReactorConnectionCache<>(connectionSupplier, FQDN, ENTITY_PATH, retryPolicy, new HashMap<>());
        try {
            final Mono<ReactorConnection> connectionMono = connectionCache.get();
            // The request (subscription) for connection should get a connection.
            StepVerifier.create(connectionMono, 0)
                .thenRequest(1)
                .then(() -> connectionSupplier.emitEndpointState(EndpointState.ACTIVE))
                .expectNextMatches(con -> {
                    connectionSupplier.assertConnection(con);
                    Assertions.assertFalse(con.isDisposed());
                    return true;
                })
                .expectComplete()
                .verify(VERIFY_TIMEOUT);
            // Assert that there was only one connection supplied.
            connectionSupplier.assertInvocationCount(1);
        } finally {
            connectionSupplier.dispose();
            connectionCache.dispose();
        }
    }

    @Test
    public void shouldCacheConnection() {
        final ConnectionSupplier connectionSupplier = new ConnectionSupplier();
        final ReactorConnectionCache<ReactorConnection> connectionCache
            = new ReactorConnectionCache<>(connectionSupplier, FQDN, ENTITY_PATH, retryPolicy, new HashMap<>());
        try {
            final ReactorConnection[] c = new ReactorConnection[1];
            final Mono<ReactorConnection> connectionMono = connectionCache.get();
            // The first request (subscription) for connection populates the cache.
            StepVerifier.create(connectionMono, 0)
                .thenRequest(1)
                .then(() -> connectionSupplier.emitEndpointState(EndpointState.ACTIVE))
                .expectNextMatches(con -> {
                    connectionSupplier.assertConnection(con);
                    Assertions.assertFalse(con.isDisposed());
                    // Store the connection to assert that the same is returned for later connection request.
                    c[0] = con;
                    return true;
                })
                .expectComplete()
                .verify(VERIFY_TIMEOUT);
            connectionSupplier.assertInvocationCount(1);

            // Later a second connection request (Subscription) must be served from the cache.
            StepVerifier.create(connectionMono, 0).thenRequest(1).expectNextMatches(con -> {
                // Assert the second subscription got the same connection (cached) as first subscription.
                Assertions.assertEquals(c[0], con);
                return true;
            }).expectComplete().verify(VERIFY_TIMEOUT);

            // Assert that there was only one connection supplied.
            connectionSupplier.assertInvocationCount(1);
        } finally {
            connectionSupplier.dispose();
            connectionCache.dispose();
        }
    }

    @Test
    public void shouldRefreshCacheOnCompletionOfCachedConnection() {
        final ConnectionSupplier connectionSupplier = new ConnectionSupplier();
        final ReactorConnectionCache<ReactorConnection> connectionCache
            = new ReactorConnectionCache<>(connectionSupplier, FQDN, ENTITY_PATH, retryPolicy, new HashMap<>());
        try {
            final ReactorConnection[] c = new ReactorConnection[1];
            final Mono<ReactorConnection> connectionMono = connectionCache.get();
            // The first request (subscription) for connection populates the cache.
            StepVerifier.create(connectionMono, 0)
                .thenRequest(1)
                .then(() -> connectionSupplier.emitEndpointState(EndpointState.ACTIVE))
                .expectNextMatches(con -> {
                    connectionSupplier.assertConnection(con);
                    Assertions.assertFalse(con.isDisposed());
                    // Store the connection to assert that once it's closed later connection request
                    // gets a (new) different connection.
                    c[0] = con;
                    return true;
                })
                .expectComplete()
                .verify(VERIFY_TIMEOUT);
            connectionSupplier.assertInvocationCount(1);

            // Close the cached connection by completing connection endpoint.
            connectionSupplier.completeEndpointState();

            // A new request (subscription) for connection should refresh cache.
            StepVerifier.create(connectionMono, 0)
                .thenRequest(1)
                .then(() -> connectionSupplier.emitEndpointState(EndpointState.ACTIVE))
                .expectNextMatches(con -> {
                    Assertions.assertFalse(con.isDisposed());
                    // Assert the second subscription got a new connection as a result of cache refresh.
                    Assertions.assertNotEquals(c[0], con);
                    return true;
                })
                .expectComplete()
                .verify(VERIFY_TIMEOUT);

            // Assert that total two connections were supplied.
            connectionSupplier.assertInvocationCount(2);
        } finally {
            connectionSupplier.dispose();
            connectionCache.dispose();
        }
    }

    @Test
    public void shouldRefreshCacheOnErrorInCachedConnection() {
        final ConnectionSupplier connectionSupplier = new ConnectionSupplier();
        final ReactorConnectionCache<ReactorConnection> connectionCache
            = new ReactorConnectionCache<>(connectionSupplier, FQDN, ENTITY_PATH, retryPolicy, new HashMap<>());
        try {
            final ReactorConnection[] c = new ReactorConnection[1];
            final Mono<ReactorConnection> connectionMono = connectionCache.get();
            // The first request (subscription) for connection populates the cache.
            StepVerifier.create(connectionMono, 0)
                .thenRequest(1)
                .then(() -> connectionSupplier.emitEndpointState(EndpointState.ACTIVE))
                .expectNextMatches(con -> {
                    connectionSupplier.assertConnection(con);
                    Assertions.assertFalse(con.isDisposed());
                    // Store the connection to assert that once it's closed, later connection request
                    // gets a (new) different connection.
                    c[0] = con;
                    return true;
                })
                .expectComplete()
                .verify(VERIFY_TIMEOUT);
            connectionSupplier.assertInvocationCount(1);

            // Close the cached connection by error-ing connection endpoint.
            connectionSupplier.errorEndpointState(new RuntimeException("connection dropped"));

            // A new request (subscription) for connection should refresh cache.
            StepVerifier.create(connectionMono, 0)
                .thenRequest(1)
                .then(() -> connectionSupplier.emitEndpointState(EndpointState.ACTIVE))
                .expectNextMatches(con -> {
                    connectionSupplier.assertConnection(con);
                    Assertions.assertFalse(con.isDisposed());
                    // Assert the second subscription got a new connection as a result of cache refresh.
                    Assertions.assertNotEquals(c[0], con);
                    return true;
                })
                .expectComplete()
                .verify(VERIFY_TIMEOUT);

            // Assert that total two connections were supplied.
            connectionSupplier.assertInvocationCount(2);
        } finally {
            connectionSupplier.dispose();
            connectionCache.dispose();
        }
    }

    @Test
    public void invalidateConnectionReplacesCachedConnectionOnNextGet() {
        final ConnectionSupplier connectionSupplier = new ConnectionSupplier();
        final ReactorConnectionCache<ReactorConnection> connectionCache
            = new ReactorConnectionCache<>(connectionSupplier, FQDN, ENTITY_PATH, retryPolicy, new HashMap<>());
        try {
            final ReactorConnection[] c = new ReactorConnection[1];
            final Mono<ReactorConnection> connectionMono = connectionCache.get();
            // Populate the cache with the first connection.
            StepVerifier.create(connectionMono, 0)
                .thenRequest(1)
                .then(() -> connectionSupplier.emitEndpointState(EndpointState.ACTIVE))
                .expectNextMatches(con -> {
                    Assertions.assertFalse(con.isDisposed());
                    c[0] = con;
                    return true;
                })
                .expectComplete()
                .verify(VERIFY_TIMEOUT);
            connectionSupplier.assertInvocationCount(1);

            // Mark the connection used by the failed operation.
            connectionCache.invalidateConnection(c[0].getId());

            // Next subscription must close the marked connection and serve a brand-new one.
            StepVerifier.create(connectionMono, 0)
                .thenRequest(1)
                .then(() -> connectionSupplier.emitEndpointState(EndpointState.ACTIVE))
                .expectNextMatches(con -> {
                    Assertions.assertFalse(con.isDisposed());
                    Assertions.assertNotEquals(c[0], con);
                    return true;
                })
                .expectComplete()
                .verify(VERIFY_TIMEOUT);

            // The previously cached connection should be closed by the cacheInvalidateIf branch.
            Assertions.assertTrue(c[0].isDisposed());
            // A second connection had to be supplied because the first was force-invalidated.
            connectionSupplier.assertInvocationCount(2);
        } finally {
            connectionSupplier.dispose();
            connectionCache.dispose();
        }
    }

    @Test
    public void invalidateConnectionDoesNotInvalidateNewlyCreatedConnection() {
        // Asserts the AB-A safety property: invalidate() targets a specific connection-id, so a
        // fresh connection created after the invalidation marker was consumed must NOT be evicted
        // by a stale marker.
        final ConnectionSupplier connectionSupplier = new ConnectionSupplier();
        final ReactorConnectionCache<ReactorConnection> connectionCache
            = new ReactorConnectionCache<>(connectionSupplier, FQDN, ENTITY_PATH, retryPolicy, new HashMap<>());
        try {
            final ReactorConnection[] c = new ReactorConnection[2];
            final Mono<ReactorConnection> connectionMono = connectionCache.get();
            StepVerifier.create(connectionMono, 0)
                .thenRequest(1)
                .then(() -> connectionSupplier.emitEndpointState(EndpointState.ACTIVE))
                .expectNextMatches(con -> {
                    c[0] = con;
                    return true;
                })
                .expectComplete()
                .verify(VERIFY_TIMEOUT);

            connectionCache.invalidateConnection();

            // Consume the invalidation marker and obtain the replacement connection.
            StepVerifier.create(connectionMono, 0)
                .thenRequest(1)
                .then(() -> connectionSupplier.emitEndpointState(EndpointState.ACTIVE))
                .expectNextMatches(con -> {
                    c[1] = con;
                    Assertions.assertNotEquals(c[0], c[1]);
                    return true;
                })
                .expectComplete()
                .verify(VERIFY_TIMEOUT);

            // A delayed error from the old connection must not evict its replacement.
            connectionCache.invalidateConnection(c[0].getId());

            // The marker has been consumed; another get() must serve the same (cached) replacement
            // connection without creating a third one.
            StepVerifier.create(connectionMono, 0).thenRequest(1).expectNextMatches(con -> {
                Assertions.assertEquals(c[1], con);
                Assertions.assertFalse(con.isDisposed());
                return true;
            }).expectComplete().verify(VERIFY_TIMEOUT);

            connectionSupplier.assertInvocationCount(2);
        } finally {
            connectionSupplier.dispose();
            connectionCache.dispose();
        }
    }

    @Test
    public void delayedUntargetedInvalidationPreservesReplacementRecovery() throws Exception {
        final ReactorConnection first = mock(ReactorConnection.class);
        final ReactorConnection second = mock(ReactorConnection.class);
        final ReactorConnection third = mock(ReactorConnection.class);
        final ReactorConnection[] connections = { first, second, third };
        for (int i = 0; i < connections.length; i++) {
            when(connections[i].getId()).thenReturn("connection-" + i);
            when(connections[i].connectAndAwaitToActive()).thenReturn(Mono.just(connections[i]));
            when(connections[i].closeAsync()).thenReturn(Mono.empty());
        }
        final AtomicInteger supplied = new AtomicInteger();
        final ReactorConnectionCache<ReactorConnection> cache = new ReactorConnectionCache<>(
            () -> connections[supplied.getAndIncrement()], FQDN, ENTITY_PATH, retryPolicy, new HashMap<>());
        final CountDownLatch captured = new CountDownLatch(1);
        final CountDownLatch resume = new CountDownLatch(1);
        final AtomicReference<Thread> invalidator = new AtomicReference<>();
        final ExecutorService executor = Executors.newSingleThreadExecutor();
        try {
            Assertions.assertSame(first, cache.get().block(VERIFY_TIMEOUT));
            when(first.getId()).thenAnswer(invocation -> {
                if (Thread.currentThread() == invalidator.get()) {
                    captured.countDown();
                    Assertions.assertTrue(resume.await(30, TimeUnit.SECONDS));
                }
                return "connection-0";
            });
            final Future<?> pending = executor.submit(() -> {
                invalidator.set(Thread.currentThread());
                cache.invalidateConnection();
            });
            Assertions.assertTrue(captured.await(30, TimeUnit.SECONDS));
            cache.invalidateConnection("connection-0");
            Assertions.assertSame(second, cache.get().block(VERIFY_TIMEOUT));
            cache.invalidateConnection("connection-1");
            resume.countDown();
            pending.get(30, TimeUnit.SECONDS);
            Assertions.assertSame(third, cache.get().block(VERIFY_TIMEOUT));
            Assertions.assertEquals(3, supplied.get());
        } finally {
            resume.countDown();
            executor.shutdownNow();
            cache.dispose();
        }
    }

    @Test
    public void invalidateConnectionWithoutCachedConnectionIsNoOp() {
        final ConnectionSupplier connectionSupplier = new ConnectionSupplier();
        final ReactorConnectionCache<ReactorConnection> connectionCache
            = new ReactorConnectionCache<>(connectionSupplier, FQDN, ENTITY_PATH, retryPolicy, new HashMap<>());
        try {
            // No connection has been supplied yet.
            connectionCache.invalidateConnection();
            connectionSupplier.assertInvocationCount(0);

            // First get() after the no-op invalidate() must still produce a connection normally.
            StepVerifier.create(connectionCache.get(), 0)
                .thenRequest(1)
                .then(() -> connectionSupplier.emitEndpointState(EndpointState.ACTIVE))
                .expectNextMatches(con -> {
                    Assertions.assertFalse(con.isDisposed());
                    return true;
                })
                .expectComplete()
                .verify(VERIFY_TIMEOUT);
            connectionSupplier.assertInvocationCount(1);
        } finally {
            connectionSupplier.dispose();
            connectionCache.dispose();
        }
    }

    @Test
    public void concurrentLookupsDoNotEmitConnectionWhileInvalidationClosesIt() throws Exception {
        final ReactorConnection first = mock(ReactorConnection.class);
        final ReactorConnection replacement = mock(ReactorConnection.class);
        when(first.getId()).thenReturn("failed-connection");
        when(replacement.getId()).thenReturn("replacement-connection");
        when(first.connectAndAwaitToActive()).thenReturn(Mono.just(first));
        when(replacement.connectAndAwaitToActive()).thenReturn(Mono.just(replacement));
        when(replacement.closeAsync()).thenReturn(Mono.empty());
        final AtomicBoolean disposed = new AtomicBoolean();
        when(first.isDisposed()).thenAnswer(invocation -> disposed.get());
        final CountDownLatch closing = new CountDownLatch(1);
        final CountDownLatch releaseClose = new CountDownLatch(1);
        final CountDownLatch secondLookupStarted = new CountDownLatch(1);
        when(first.closeAsync()).thenAnswer(invocation -> {
            closing.countDown();
            Assertions.assertTrue(releaseClose.await(5, TimeUnit.SECONDS));
            disposed.set(true);
            return Mono.empty();
        });
        final AtomicInteger supplied = new AtomicInteger();
        final ReactorConnectionCache<ReactorConnection> cache
            = new ReactorConnectionCache<>(() -> supplied.getAndIncrement() == 0 ? first : replacement, FQDN,
                ENTITY_PATH, retryPolicy, new HashMap<>());
        final ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Assertions.assertSame(first, cache.get().block(VERIFY_TIMEOUT));
            cache.invalidateConnection(first.getId());
            final Future<ReactorConnection> invalidatingLookup
                = executor.submit(() -> cache.get().block(VERIFY_TIMEOUT));
            Assertions.assertTrue(closing.await(5, TimeUnit.SECONDS));
            final Future<ReactorConnection> concurrentLookup = executor.submit(() -> {
                secondLookupStarted.countDown();
                return cache.get().block(VERIFY_TIMEOUT);
            });
            Assertions.assertTrue(secondLookupStarted.await(5, TimeUnit.SECONDS));
            Assertions.assertThrows(TimeoutException.class, () -> concurrentLookup.get(250, TimeUnit.MILLISECONDS));
            releaseClose.countDown();
            Assertions.assertSame(replacement, invalidatingLookup.get(5, TimeUnit.SECONDS));
            Assertions.assertSame(replacement, concurrentLookup.get(5, TimeUnit.SECONDS));
        } finally {
            releaseClose.countDown();
            executor.shutdownNow();
            cache.dispose();
        }
    }

    @Test
    public void shouldBubbleUpNonRetriableError() {
        final ConnectionSupplier connectionSupplier = new ConnectionSupplier();
        final ReactorConnectionCache<ReactorConnection> connectionCache
            = new ReactorConnectionCache<>(connectionSupplier, FQDN, ENTITY_PATH, retryPolicy, new HashMap<>());
        final Throwable nonRetriableError = new Throwable("non-retriable");
        try {
            final Mono<ReactorConnection> connectionMono = connectionCache.get();
            // The first request (subscription) fails with non-retriable error.
            StepVerifier.create(connectionMono, 0)
                .thenRequest(1)
                .then(() -> connectionSupplier.errorEndpointState(nonRetriableError))
                .expectErrorSatisfies(e -> {
                    Assertions.assertEquals(nonRetriableError, e);
                })
                .verify(VERIFY_TIMEOUT);
            connectionSupplier.assertInvocationCount(1);

            // A new request (subscription) for connection should obtain a connection refreshing cache.
            StepVerifier.create(connectionMono, 0)
                .thenRequest(1)
                .then(() -> connectionSupplier.emitEndpointState(EndpointState.ACTIVE))
                .expectNextMatches(con -> {
                    Assertions.assertFalse(con.isDisposed());
                    connectionSupplier.assertConnection(con);
                    return true;
                })
                .expectComplete()
                .verify(VERIFY_TIMEOUT);

            // Assert that total two connections were supplied.
            connectionSupplier.assertInvocationCount(2);
        } finally {
            connectionSupplier.dispose();
            connectionCache.dispose();
        }
    }

    @Test
    public void shouldDisposeConnectionUponTermination() {
        final ConnectionSupplier connectionSupplier = new ConnectionSupplier();
        final ReactorConnectionCache<ReactorConnection> connectionCache
            = new ReactorConnectionCache<>(connectionSupplier, FQDN, ENTITY_PATH, retryPolicy, new HashMap<>());
        final ReactorConnection[] c = new ReactorConnection[1];
        try {
            final Mono<ReactorConnection> connectionMono = connectionCache.get();
            StepVerifier.create(connectionMono, 0)
                .thenRequest(1)
                .then(() -> connectionSupplier.emitEndpointState(EndpointState.ACTIVE))
                .expectNextMatches(con -> {
                    connectionSupplier.assertConnection(con);
                    Assertions.assertFalse(con.isDisposed());
                    c[0] = con;
                    return true;
                })
                .expectComplete()
                .verify(VERIFY_TIMEOUT);
            connectionSupplier.assertInvocationCount(1);
            Assertions.assertFalse(c[0].isDisposed());
        } finally {
            // Connection support is terminated, and such a termination...
            connectionCache.dispose();
        }

        try {
            // ...should dispose current connection.
            Assertions.assertTrue(c[0].isDisposed());
        } finally {
            connectionSupplier.dispose();
        }
    }

    @Test
    public void shouldNotProvideConnectionAfterTermination() {
        final ConnectionSupplier connectionSupplier = new ConnectionSupplier();
        final ReactorConnectionCache<ReactorConnection> connectionCache
            = new ReactorConnectionCache<>(connectionSupplier, FQDN, ENTITY_PATH, retryPolicy, new HashMap<>());
        // Terminating the recovery support.
        connectionCache.dispose();
        try {
            final Mono<ReactorConnection> connectionMono = connectionCache.get();
            // Attempt to obtain a connection post the termination of recovery support will fail.
            StepVerifier.create(connectionMono, 0).thenRequest(1).expectErrorSatisfies(e -> {
                Assertions.assertTrue(e instanceof AmqpException);
                final AmqpException amqpException = (AmqpException) e;
                Assertions.assertFalse(amqpException.isTransient());
                Assertions.assertEquals("Connection recovery support is terminated.", amqpException.getMessage());
            }).verify(VERIFY_TIMEOUT);
            connectionSupplier.assertInvocationCount(0);
        } finally {
            connectionSupplier.dispose();
        }
    }

    static final class ConnectionSupplier implements Supplier<ReactorConnection> {
        private final AmqpRetryOptions retryOptions;
        // Describes the endpoint state (EndpointState.*, error, completion) of each connection that
        // the supplier returns upon invocation. Supplier invocation after emptying queue throws.
        // If the queue is null, then each invocation returns a new connection with no endpoint state set yet.
        private final Deque<ConnectionState> connectionsStateQueue;
        private int invocationCount;
        private Sinks.Many<EndpointState> currentConnectionStates;
        private ReactorConnection currentConnection;

        ConnectionSupplier() {
            // the queue is null, so each invocation of 'get' returns a new connection with no endpoint state set yet.
            // Depending on the use case being tested, the test case can set the state later by calling
            // 'emitEndpointState(EndpointState)', 'completeEndpointState()' or 'errorEndpointState(Throwable)'.
            this.connectionsStateQueue = null;
            this.retryOptions = new AmqpRetryOptions();
        }

        ConnectionSupplier(Deque<ConnectionState> connectionsStateQueue, AmqpRetryOptions retryOptions) {
            Objects.requireNonNull(connectionsStateQueue);
            // the queue is set, so each invocation of 'get' returns a new connection with the state dequeued from
            // the queue. Invoking 'get' for connection once the queue is empty will throw.
            this.connectionsStateQueue = connectionsStateQueue;
            this.retryOptions = retryOptions;
        }

        // implements Supplier<ReactorConnection>::get
        @Override
        public ReactorConnection get() {
            if (currentConnection != null && !currentConnection.isDisposed()) {
                throw new RuntimeException("Unexpected request for new connection when current one is not disposed.");
            }

            invocationCount++;
            currentConnectionStates = Sinks.many().replay().latestOrDefault(EndpointState.UNINITIALIZED);
            currentConnection = createMockConnection(String.valueOf(invocationCount),
                currentConnectionStates.asFlux().distinctUntilChanged());
            if (connectionsStateQueue != null) {
                final ConnectionState connectionState = connectionsStateQueue.remove();
                connectionState.apply(currentConnectionStates);
            }
            return currentConnection;
        }

        void assertConnection(ReactorConnection con) {
            Assertions.assertNotNull(currentConnection);
            Assertions.assertEquals(currentConnection, con);
        }

        void assertInvocationCount(int c) {
            Assertions.assertEquals(invocationCount, c);
        }

        void emitEndpointState(EndpointState state) {
            Objects.requireNonNull(currentConnectionStates);
            currentConnectionStates.emitNext(state, Sinks.EmitFailureHandler.FAIL_FAST);
        }

        void completeEndpointState() {
            Objects.requireNonNull(currentConnectionStates);
            currentConnectionStates.emitComplete(Sinks.EmitFailureHandler.FAIL_FAST);
        }

        void errorEndpointState(Throwable error) {
            Objects.requireNonNull(currentConnectionStates);
            currentConnectionStates.emitError(error, Sinks.EmitFailureHandler.FAIL_FAST);
        }

        void dispose() {
            if (currentConnection != null) {
                currentConnection.closeAsync().block();
            }
        }

        private ReactorConnection createMockConnection(String id, Flux<EndpointState> endpointStates) {
            final ConnectionOptions connectionOptions = mock(ConnectionOptions.class);
            when(connectionOptions.getRetry()).thenReturn(retryOptions);

            final Connection connectionInner = mock(Connection.class);
            doNothing().when(connectionInner).close();

            final Reactor reactor = mock(Reactor.class);
            when(reactor.connectionToHost(any(), anyInt(), any())).thenReturn(connectionInner);

            final ReactorDispatcher reactorDispatcher = mock(ReactorDispatcher.class);
            try {
                doAnswer(invocation -> {
                    final Runnable work = invocation.getArgument(0);
                    work.run();
                    return null;
                }).when(reactorDispatcher).invoke(any(Runnable.class));
            } catch (IOException ioe) {
                throw new UncheckedIOException(ioe);
            }
            when(reactorDispatcher.getShutdownSignal()).thenReturn(Mono.empty());

            final ReactorExecutor reactorExecutor = mock(ReactorExecutor.class);
            doNothing().when(reactorExecutor).start();
            when(reactorExecutor.closeAsync()).thenReturn(Mono.empty());

            final ReactorProvider reactorProvider = mock(ReactorProvider.class);
            try {
                when(reactorProvider.createReactor(anyString(), anyInt())).thenReturn(reactor);
            } catch (IOException ioe) {
                throw new UncheckedIOException(ioe);
            }
            when(reactorProvider.getReactorDispatcher()).thenReturn(reactorDispatcher);
            when(reactorProvider.createExecutor(any(), anyString(), any(), any(), any())).thenReturn(reactorExecutor);

            final ConnectionHandler connectionHandler = mock(ConnectionHandler.class);
            when(connectionHandler.getEndpointStates()).thenReturn(endpointStates);
            doNothing().when(connectionHandler).close();
            final ReactorHandlerProvider handlerProvider = mock(ReactorHandlerProvider.class);
            when(handlerProvider.createConnectionHandler(anyString(), any())).thenReturn(connectionHandler);

            final ReactorConnection connection = new ReactorConnection(id, connectionOptions, reactorProvider,
                handlerProvider, mock(AmqpLinkProvider.class), mock(TokenManagerProvider.class),
                mock(MessageSerializer.class), SenderSettleMode.SETTLED, ReceiverSettleMode.FIRST, true, false);
            return connection;
        }
    }

    // Describes the state of a connection that 'ConnectionSupplier' utility class provides.
    static final class ConnectionState {
        private final boolean never;
        private final boolean complete;
        private final Throwable error;
        private final EndpointState state;

        private ConnectionState(boolean never, boolean complete, Throwable error, EndpointState state) {
            this.never = never;
            this.complete = complete;
            this.error = error;
            this.state = state;
        }

        static ConnectionState never() {
            return new ConnectionState(true, false, null, null);
        }

        static ConnectionState complete() {
            return new ConnectionState(false, true, null, null);
        }

        static ConnectionState error(Throwable error) {
            Objects.requireNonNull(error);
            return new ConnectionState(false, false, error, null);
        }

        static ConnectionState as(EndpointState state) {
            Objects.requireNonNull(state);
            return new ConnectionState(false, false, null, state);
        }

        // Apply the state to the given sink.
        void apply(Sinks.Many<EndpointState> sink) {
            if (complete) {
                sink.emitComplete(Sinks.EmitFailureHandler.FAIL_FAST);
            } else if (error != null) {
                sink.emitError(error, Sinks.EmitFailureHandler.FAIL_FAST);
            } else if (state != null) {
                sink.emitNext(state, Sinks.EmitFailureHandler.FAIL_FAST);
            }
            // else if (never) {
            // NOP (the sink never emits).
            // }
        }
    }
}
