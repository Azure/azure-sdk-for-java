// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.core.http.vertx;

import com.azure.core.http.HttpClient;
import com.azure.core.http.HttpMethod;
import com.azure.core.http.HttpRequest;
import com.azure.core.http.HttpResponse;
import com.azure.core.implementation.ReflectionUtils;
import com.azure.core.implementation.util.HttpUtils;
import com.azure.core.util.Configuration;
import com.azure.core.util.Context;
import io.vertx.core.Vertx;
import io.vertx.core.http.HttpClientOptions;
import io.vertx.core.http.HttpServer;
import io.vertx.core.http.HttpServerRequest;
import io.vertx.core.http.PoolOptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Scheduler;
import reactor.core.scheduler.Schedulers;
import reactor.test.StepVerifier;
import reactor.test.scheduler.VirtualTimeScheduler;

import java.nio.ByteBuffer;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class VertxHttpClientTimeoutTests {
    private static final Duration TEST_TIMEOUT = Duration.ofMinutes(1);
    private static final Duration SUCCESS_TIMEOUT = Duration.ofSeconds(30);
    private static final Duration WRITE_TIMEOUT = Duration.ofSeconds(2);
    private static final Duration SLOW_RESPONSE_DELAY = Duration.ofSeconds(3);
    private static final Duration UPLOAD_BUFFER_DELAY = Duration.ofMillis(500);
    private static final int UPLOAD_BUFFER_COUNT = 6;

    @ParameterizedTest
    @CsvSource({ "false, false", "false, true", "true, false", "true, true" })
    public void responseTimeoutReleasesConnection(boolean synchronous, boolean perCallTimeout) throws Exception {
        try (TimeoutTestServer server = new TimeoutTestServer()) {
            HttpClient client = server.client(perCallTimeout ? Duration.ZERO : Duration.ofSeconds(1));
            Context context
                = perCallTimeout ? new Context(HttpUtils.AZURE_RESPONSE_TIMEOUT, Duration.ofSeconds(1)) : Context.NONE;
            HttpRequest request = server.request("/hang");

            if (synchronous) {
                RuntimeException exception = assertThrows(RuntimeException.class, () -> {
                    try (HttpResponse response = client.sendSync(request, context)) {
                        assertEquals(200, response.getStatusCode());
                    }
                });
                assertInstanceOf(TimeoutException.class, exception.getCause());
            } else {
                StepVerifier.create(client.send(request, context))
                    .expectError(TimeoutException.class)
                    .verify(TEST_TIMEOUT);
            }

            assertNotNull(server.received.get(TEST_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS));
            assertFastRequestSucceeds(client, server);
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    public void cancelledRequestReleasesConnection(boolean bufferingResponse) throws Exception {
        try (TimeoutTestServer server = new TimeoutTestServer()) {
            HttpClient client = server.client(Duration.ZERO);
            Context context
                = bufferingResponse ? new Context(HttpUtils.AZURE_EAGERLY_READ_RESPONSE, true) : Context.NONE;
            CompletableFuture<HttpResponse> pending
                = client.send(server.request(bufferingResponse ? "/buffered" : "/hang"), context).toFuture();

            assertNotNull(server.received.get(TEST_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS));
            assertFalse(pending.isDone());
            assertTrue(pending.cancel(true));

            assertFastRequestSucceeds(client, server);
        }
    }

    @Test
    public void cancelledResponseBodyReleasesConnection() throws Exception {
        try (TimeoutTestServer server = new TimeoutTestServer()) {
            HttpClient client = server.client(Duration.ZERO);
            try (HttpResponse response = client.send(server.request("/buffered")).block(TEST_TIMEOUT)) {
                assertNotNull(response);
                StepVerifier.create(response.getBody().take(1))
                    .expectNextCount(1)
                    .expectComplete()
                    .verify(TEST_TIMEOUT);
                assertFastRequestSucceeds(client, server);
            }
        }
    }

    @Test
    public void closingUnconsumedResponseReleasesConnection() throws Exception {
        try (TimeoutTestServer server = new TimeoutTestServer()) {
            HttpClient client = server.client(Duration.ZERO);
            HttpResponse response = client.send(server.request("/buffered")).block(TEST_TIMEOUT);
            assertNotNull(response);
            response.close();
            assertFastRequestSucceeds(client, server);
        }
    }

    @Test
    public void cancelledUploadCancelsBodyAndReleasesConnection() throws Exception {
        try (TimeoutTestServer server = new TimeoutTestServer()) {
            CompletableFuture<Void> cancelled = new CompletableFuture<>();
            HttpRequest request = server.request("/hang")
                .setHttpMethod(HttpMethod.POST)
                .setBody(Flux.just(ByteBuffer.wrap(new byte[] { 1 }))
                    .concatWith(Flux.never())
                    .doOnCancel(() -> cancelled.complete(null)));
            HttpClient client = server.client(Duration.ZERO);
            CompletableFuture<HttpResponse> pending = client.send(request).toFuture();

            try {
                assertNotNull(server.received.get(TEST_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS));
                assertFalse(pending.isDone());
                assertTrue(pending.cancel(true));

                cancelled.get(TEST_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS);
                assertFastRequestSucceeds(client, server);
            } finally {
                pending.cancel(true);
            }
        }
    }

    @Test
    public void cancelledQueuedRequestDoesNotHoldConnection() throws Exception {
        try (TimeoutTestServer server = new TimeoutTestServer()) {
            HttpClient client = server.client(Duration.ZERO);
            CompletableFuture<HttpResponse> first = client.send(server.request("/hang")).toFuture();
            HttpServerRequest held = server.received.get(TEST_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS);

            // The first request owns the only connection, so this request is waiting for the pool.
            CompletableFuture<HttpResponse> queued = client.send(server.request("/hang")).toFuture();
            assertTrue(queued.cancel(true));

            held.response().end("ok");
            try (HttpResponse response = first.get(TEST_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS)) {
                assertEquals("ok", response.getBodyAsString().block(TEST_TIMEOUT));
            }

            // A cancelled request must not occupy the connection when acquisition eventually completes.
            assertFastRequestSucceeds(client, server);
        }
    }

    @Test
    public void successfulRequestsReuseConnection() throws Exception {
        try (TimeoutTestServer server = new TimeoutTestServer()) {
            HttpClient client = server.client(SUCCESS_TIMEOUT);
            StepVerifier
                .create(client.send(server.request("/fast"), new Context(HttpUtils.AZURE_EAGERLY_READ_RESPONSE, true))
                    .flatMap(
                        response -> Mono.using(() -> response, HttpResponse::getBodyAsString, HttpResponse::close)))
                .expectNext("ok")
                .expectComplete()
                .verify(TEST_TIMEOUT);

            assertFastRequestSucceeds(client, server);
            assertEquals(1, server.connections.get());
        }
    }

    @ParameterizedTest
    @CsvSource({ "false, false", "false, true", "true, false", "true, true" })
    public void completedWriteDoesNotTimeOutResponse(boolean synchronous, boolean slowBody) throws Exception {
        try (TimeoutTestServer server = new TimeoutTestServer()) {
            com.azure.core.util.HttpClientOptions options
                = new com.azure.core.util.HttpClientOptions().setWriteTimeout(WRITE_TIMEOUT)
                    .setResponseTimeout(SUCCESS_TIMEOUT)
                    .setReadTimeout(SUCCESS_TIMEOUT);
            HttpClient client = new VertxHttpClientProvider().createInstance(options);
            HttpRequest request = server.request(slowBody ? "/slow-body" : "/slow-headers");
            if (synchronous) {
                try (HttpResponse response = client.sendSync(request, Context.NONE)) {
                    assertEquals("ok", response.getBodyAsString().block(TEST_TIMEOUT));
                }
            } else {
                StepVerifier
                    .create(client.send(request)
                        .flatMap(
                            response -> Mono.using(() -> response, HttpResponse::getBodyAsString, HttpResponse::close)))
                    .expectNext("ok")
                    .expectComplete()
                    .verify(TEST_TIMEOUT);
            }
        }
    }

    @Test
    public void stalledUploadTimesOutAndCancelsBody() throws Exception {
        try (TimeoutTestServer server = new TimeoutTestServer()) {
            CompletableFuture<Void> cancelled = new CompletableFuture<>();
            HttpRequest request = server.request("/upload")
                .setHttpMethod(HttpMethod.POST)
                .setBody(Flux.just(ByteBuffer.wrap(new byte[] { 1 }))
                    .concatWith(Flux.never())
                    .doOnCancel(() -> cancelled.complete(null)));
            HttpClient client = server.writeTimeoutClient();

            StepVerifier.create(client.send(request))
                .expectErrorMatches(error -> error instanceof TimeoutException && error.getMessage().contains("write"))
                .verify(TEST_TIMEOUT);
            cancelled.get(TEST_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS);
            assertFastRequestSucceeds(client, server);
        }
    }

    @Test
    public void uploadProgressRestartsWriteTimeout() throws Exception {
        try (TimeoutTestServer server = new TimeoutTestServer()) {
            HttpRequest request = server.request("/upload")
                .setHttpMethod(HttpMethod.POST)
                .setBody(uploadBodyWithProgress(Schedulers.parallel()));
            StepVerifier.create(server.writeTimeoutClient()
                .send(request)
                .flatMap(response -> Mono.using(() -> response, HttpResponse::getBodyAsString, HttpResponse::close)))
                .expectNext("ok")
                .expectComplete()
                .verify(TEST_TIMEOUT);
        }
    }

    @Test
    public void uploadProgressBodyRespectsBackpressure() {
        // Keep virtual time local instead of replacing the schedulers used by concurrent HTTP tests.
        VirtualTimeScheduler scheduler = VirtualTimeScheduler.create();
        try {
            StepVerifier.create(uploadBodyWithProgress(scheduler), 1)
                .expectSubscription()
                .then(() -> scheduler.advanceTimeBy(UPLOAD_BUFFER_DELAY))
                .expectNextCount(1)
                // A delayed write can withhold demand for several ticks. The old interval source overflowed here.
                .then(() -> scheduler.advanceTimeBy(UPLOAD_BUFFER_DELAY.multipliedBy(10)))
                .thenRequest(UPLOAD_BUFFER_COUNT - 1L)
                .then(() -> scheduler.advanceTimeBy(UPLOAD_BUFFER_DELAY.multipliedBy(UPLOAD_BUFFER_COUNT - 1L)))
                .expectNextCount(UPLOAD_BUFFER_COUNT - 1L)
                .expectComplete()
                .verify(TEST_TIMEOUT);
        } finally {
            scheduler.dispose();
        }
    }

    private static Flux<ByteBuffer> uploadBodyWithProgress(Scheduler scheduler) {
        // The upload subscriber requests one buffer at a time after each asynchronous write or drain. Unlike
        // interval(), this source waits for demand instead of overflowing if a write takes longer than one tick.
        // Six delayed buffers keep the upload active for at least three seconds, exceeding the two-second write
        // timeout while leaving scheduling headroom between individual writes.
        return Flux.range(0, UPLOAD_BUFFER_COUNT)
            .delayElements(UPLOAD_BUFFER_DELAY, scheduler)
            .map(ignored -> ByteBuffer.wrap(new byte[] { 1 }));
    }

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    public void smallBufferUploadKeepsTimerQueueBounded(boolean completeUpload) throws Exception {
        ScheduledThreadPoolExecutor scheduler = new ScheduledThreadPoolExecutor(1);
        CompletableFuture<HttpResponse> pending = null;
        try (TimeoutTestServer server = new TimeoutTestServer()) {
            VertxHttpClient base = (VertxHttpClient) new VertxHttpClientBuilder().vertx(server.vertx)
                .configuration(Configuration.NONE)
                .readTimeout(Duration.ZERO)
                .writeTimeout(Duration.ZERO)
                .responseTimeout(Duration.ZERO)
                .build();
            HttpClient client = new VertxHttpClient(base.client, base.buildOptions, Duration.ZERO,
                TEST_TIMEOUT.multipliedBy(2), scheduler);
            CompletableFuture<Void> emitted = new CompletableFuture<>();
            Flux<ByteBuffer> body = Flux.range(0, 1024)
                .map(ignored -> ByteBuffer.wrap(new byte[] { 1 }))
                .doOnComplete(() -> emitted.complete(null));
            if (!completeUpload) {
                body = body.concatWith(Flux.never());
            }
            HttpRequest request = server.request("/upload").setHttpMethod(HttpMethod.POST).setBody(body);
            pending = client.send(request).toFuture();
            emitted.get(TEST_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS);

            // Deliberately retain canceled tasks, matching the default shared scheduler's policy.
            assertFalse(scheduler.getRemoveOnCancelPolicy());
            assertEquals(1, scheduler.getQueue().size(), "buffer progress must not enqueue another timeout task");
            if (completeUpload) {
                try (HttpResponse response = pending.get(TEST_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS)) {
                    assertEquals("ok", response.getBodyAsString().block(TEST_TIMEOUT));
                }
            } else {
                assertFalse(pending.isDone(), "the request should still be waiting for its final body chunk");
                assertTrue(pending.cancel(true));
            }
            assertEquals(1, scheduler.getQueue().size(), "finishing the upload must not leave per-buffer timers");
        } finally {
            if (pending != null) {
                pending.cancel(true);
            }
            scheduler.shutdownNow();
            assertTrue(scheduler.awaitTermination(TEST_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS));
        }
    }

    private static void assertFastRequestSucceeds(HttpClient client, TimeoutTestServer server) {
        StepVerifier
            .create(client.send(server.request("/fast"), new Context(HttpUtils.AZURE_RESPONSE_TIMEOUT, SUCCESS_TIMEOUT))
                .flatMap(response -> Mono.using(() -> response, HttpResponse::getBodyAsString, HttpResponse::close)))
            .expectNext("ok")
            .expectComplete()
            .verify(TEST_TIMEOUT);
    }

    private static final class TimeoutTestServer implements AutoCloseable {
        private final Vertx vertx = Vertx.vertx();
        private final CompletableFuture<HttpServerRequest> received = new CompletableFuture<>();
        private final AtomicInteger connections = new AtomicInteger();
        private final HttpServer server;

        private TimeoutTestServer() throws Exception {
            server = vertx.createHttpServer()
                .connectionHandler(ignored -> connections.incrementAndGet())
                .requestHandler(request -> {
                    if ("/hang".equals(request.path())) {
                        received.complete(request);
                    } else if ("/buffered".equals(request.path())) {
                        request.response()
                            .setChunked(true)
                            .write("partial")
                            .onSuccess(ignored -> received.complete(request));
                    } else if ("/slow-headers".equals(request.path())) {
                        vertx.setTimer(SLOW_RESPONSE_DELAY.toMillis(), ignored -> request.response().end("ok"));
                    } else if ("/slow-body".equals(request.path())) {
                        request.response().setChunked(true).write("o");
                        vertx.setTimer(SLOW_RESPONSE_DELAY.toMillis(), ignored -> request.response().end("k"));
                    } else if ("/upload".equals(request.path())) {
                        request.body().onSuccess(ignored -> request.response().end("ok"));
                    } else {
                        request.response().end("ok");
                    }
                })
                .listen(0, "localhost")
                .toCompletionStage()
                .toCompletableFuture()
                .get(TEST_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS);
        }

        private HttpClient client(Duration responseTimeout) {
            // No other timeout may release the connection and mask missing response-timeout/cancellation cleanup.
            HttpClientOptions options
                = new HttpClientOptions().setIdleTimeout(0).setReadIdleTimeout(0).setWriteIdleTimeout(0);
            PoolOptions poolOptions = new PoolOptions().setHttp1MaxSize(1);
            try {
                // PoolOptions is available in both runtimes; HttpClientOptions.setMaxPoolSize is removed in 5.
                // Resolve the factory because its return type also changes in Vert.x 5.
                io.vertx.core.http.HttpClient nativeClient = (io.vertx.core.http.HttpClient) ReflectionUtils
                    .getMethodInvoker(Vertx.class,
                        Vertx.class.getMethod("createHttpClient", HttpClientOptions.class, PoolOptions.class), true)
                    .invokeWithArguments(vertx, options, poolOptions);
                return new VertxHttpClient(nativeClient, options, responseTimeout);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }

        private HttpClient writeTimeoutClient() {
            return new VertxHttpClientBuilder().vertx(vertx)
                .configuration(Configuration.NONE)
                .writeTimeout(WRITE_TIMEOUT)
                .responseTimeout(SUCCESS_TIMEOUT)
                .readTimeout(SUCCESS_TIMEOUT)
                .build();
        }

        private HttpRequest request(String path) {
            return new HttpRequest(HttpMethod.GET, "http://localhost:" + server.actualPort() + path);
        }

        @Override
        public void close() {
            try {
                vertx.close()
                    .toCompletionStage()
                    .toCompletableFuture()
                    .get(TEST_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException(e);
            } catch (ExecutionException | TimeoutException e) {
                throw new RuntimeException(e);
            }
        }
    }
}
// DefaultDeny PR validation - do not merge
