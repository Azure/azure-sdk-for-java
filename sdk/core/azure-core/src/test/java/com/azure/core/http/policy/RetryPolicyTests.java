// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.core.http.policy;

import com.azure.core.SyncAsyncExtension;
import com.azure.core.SyncAsyncTest;
import com.azure.core.http.HttpHeaderName;
import com.azure.core.http.HttpHeaders;
import com.azure.core.http.HttpMethod;
import com.azure.core.http.HttpPipeline;
import com.azure.core.http.HttpPipelineBuilder;
import com.azure.core.http.HttpRequest;
import com.azure.core.http.HttpResponse;
import com.azure.core.http.MockHttpResponse;
import com.azure.core.http.clients.NoOpHttpClient;
import com.azure.core.implementation.util.ClientCertificateBindingException;
import com.azure.core.util.BinaryData;
import com.azure.core.util.Context;
import com.azure.core.util.CoreUtils;
import com.azure.core.util.DateTimeRfc1123;
import com.azure.core.util.FluxUtil;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.MalformedURLException;
import java.net.SocketException;
import java.nio.ByteBuffer;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Tests {@link RetryPolicy}.
 */
public class RetryPolicyTests {
    private static final HttpHeaderName MAGIC_RETRY_HEADER = HttpHeaderName.fromString("x-ms-magic-retry-header");

    @ParameterizedTest
    @ValueSource(ints = { 408, 429, 500, 502, 503 })
    public void defaultRetryPolicyRetriesExpectedErrorCodes(int returnCode) {
        AtomicInteger attemptCount = new AtomicInteger();
        HttpPipeline pipeline = new HttpPipelineBuilder().policies(new RetryPolicy()).httpClient(request -> {
            int count = attemptCount.getAndIncrement();
            if (count == 0) {
                return Mono.just(new MockHttpResponse(request, returnCode));
            } else if (count == 1) {
                return Mono.just(new MockHttpResponse(request, 200));
            } else {
                // Too many requests have been made.
                return Mono.just(new MockHttpResponse(request, 400));
            }
        }).build();

        StepVerifier.create(pipeline.send(new HttpRequest(HttpMethod.GET, "http://localhost/")))
            .assertNext(response -> assertEquals(200, response.getStatusCode()))
            .verifyComplete();
    }

    @ParameterizedTest
    @ValueSource(ints = { 408, 429, 500, 502, 503 })
    public void defaultRetryPolicySyncRetriesExpectedErrorCodes(int returnCode) {
        AtomicInteger attemptCount = new AtomicInteger();
        HttpPipeline pipeline = new HttpPipelineBuilder().policies(new RetryPolicy()).httpClient(new NoOpHttpClient() {
            @Override
            public Mono<HttpResponse> send(HttpRequest request) {
                throw new IllegalStateException("Expected to call 'sendSync' API");
            }

            @Override
            public HttpResponse sendSync(HttpRequest request, Context context) {
                int count = attemptCount.getAndIncrement();
                if (count == 0) {
                    return new MockHttpResponse(request, returnCode);
                } else if (count == 1) {
                    return new MockHttpResponse(request, 200);
                } else {
                    // Too many requests have been made.
                    return new MockHttpResponse(request, 400);
                }
            }
        }).build();

        try (HttpResponse response = sendRequestSync(pipeline)) {
            assertEquals(200, response.getStatusCode());
        }
    }

    @ParameterizedTest
    @ValueSource(ints = { 400, 401, 402, 403, 404, 409, 412, 501, 505 })
    public void defaultRetryPolicyDoesntRetryOnErrorCodes(int returnCode) {
        AtomicInteger attemptCount = new AtomicInteger();
        HttpPipeline pipeline = new HttpPipelineBuilder().policies(new RetryPolicy()).httpClient(request -> {
            int count = attemptCount.getAndIncrement();
            if (count == 0) {
                return Mono.just(new MockHttpResponse(request, returnCode));
            } else {
                return Mono.just(new MockHttpResponse(request, 200));
            }
        }).build();

        StepVerifier.create(pipeline.send(new HttpRequest(HttpMethod.GET, "http://localhost/")))
            .assertNext(response -> assertEquals(returnCode, response.getStatusCode()))
            .verifyComplete();
    }

    @ParameterizedTest
    @ValueSource(ints = { 400, 401, 402, 403, 404, 409, 412, 501, 505 })
    public void defaultRetryPolicySyncDoesntRetryOnErrorCodes(int returnCode) {
        AtomicInteger attemptCount = new AtomicInteger();
        HttpPipeline pipeline = new HttpPipelineBuilder().policies(new RetryPolicy()).httpClient(new NoOpHttpClient() {

            @Override
            public Mono<HttpResponse> send(HttpRequest request) {
                throw new IllegalStateException("Expected to call 'sendSync' API");
            }

            @Override
            public HttpResponse sendSync(HttpRequest request, Context context) {
                int count = attemptCount.getAndIncrement();
                if (count == 0) {
                    return new MockHttpResponse(request, returnCode);
                } else {
                    return new MockHttpResponse(request, 200);
                }
            }
        }).build();

        try (HttpResponse response = sendRequestSync(pipeline)) {
            assertEquals(returnCode, response.getStatusCode());
        }
    }

    @ParameterizedTest
    @MethodSource("defaultRetryPolicyRetriesAllExceptionsSupplier")
    public void defaultRetryPolicyRetriesAllExceptions(Throwable throwable) {
        AtomicInteger attemptCount = new AtomicInteger();
        HttpPipeline pipeline = new HttpPipelineBuilder().policies(new RetryPolicy()).httpClient(request -> {
            int count = attemptCount.getAndIncrement();
            if (count == 0) {
                return Mono.error(throwable);
            } else {
                return Mono.just(new MockHttpResponse(request, 200));
            }
        }).build();

        StepVerifier.create(pipeline.send(new HttpRequest(HttpMethod.GET, "http://localhost/")))
            .assertNext(response -> assertEquals(200, response.getStatusCode()))
            .verifyComplete();
    }

    @Test
    public void defaultRetryPolicySyncRetriesIOException() {
        AtomicInteger attemptCount = new AtomicInteger();
        HttpPipeline pipeline = new HttpPipelineBuilder().policies(new RetryPolicy()).httpClient(new NoOpHttpClient() {

            @Override
            public Mono<HttpResponse> send(HttpRequest request) {
                throw new IllegalStateException("Expected to call 'sendSync' API");
            }

            @Override
            public HttpResponse sendSync(HttpRequest request, Context context) {
                int count = attemptCount.getAndIncrement();
                if (count == 0) {
                    try {
                        throw new IOException();
                    } catch (IOException e) {
                        throw new RuntimeException(e);
                    }
                } else {
                    return new MockHttpResponse(request, 200);
                }
            }
        }).build();

        try (HttpResponse response = sendRequestSync(pipeline)) {
            assertEquals(200, response.getStatusCode());
        }
    }

    @ParameterizedTest
    @MethodSource("defaultRetryPolicyDoesNotRetryErrorsSupplier")
    public void defaultRetryPolicyDoesNotRetryErrors(Throwable throwable) {
        AtomicInteger attemptCount = new AtomicInteger();
        HttpPipeline pipeline = new HttpPipelineBuilder().policies(new RetryPolicy()).httpClient(request -> {
            int count = attemptCount.getAndIncrement();
            if (count == 0) {
                return Mono.error(throwable);
            } else {
                return Mono.just(new MockHttpResponse(request, 200));
            }
        }).build();

        StepVerifier.create(pipeline.send(new HttpRequest(HttpMethod.GET, "http://localhost/")))
            .verifyError(throwable.getClass());
    }

    @ParameterizedTest
    @MethodSource("customRetryPolicyCanDetermineRetryStatusCodesSupplier")
    public void customRetryPolicyCanDetermineRetryStatusCodes(RetryStrategy retryStrategy, int[] statusCodes,
        int expectedStatusCode) {
        AtomicInteger attempt = new AtomicInteger();
        HttpPipeline pipeline = new HttpPipelineBuilder().policies(new RetryPolicy(retryStrategy))
            .httpClient(request -> Mono.just(new MockHttpResponse(request, statusCodes[attempt.getAndIncrement()])))
            .build();

        StepVerifier.create(pipeline.send(new HttpRequest(HttpMethod.GET, "http://localhost/")))
            .assertNext(response -> assertEquals(expectedStatusCode, response.getStatusCode()))
            .verifyComplete();
    }

    @ParameterizedTest
    @MethodSource("customRetryPolicyCanDetermineRetryStatusCodesSupplier")
    public void customRetryPolicySyncCanDetermineRetryStatusCodes(RetryStrategy retryStrategy, int[] statusCodes,
        int expectedStatusCode) {
        AtomicInteger attempt = new AtomicInteger();
        HttpPipeline pipeline
            = new HttpPipelineBuilder().policies(new RetryPolicy(retryStrategy)).httpClient(new NoOpHttpClient() {
                @Override
                public Mono<HttpResponse> send(HttpRequest request) {
                    throw new IllegalStateException("Expected to call 'sendSync' API");
                }

                @Override
                public HttpResponse sendSync(HttpRequest request, Context context) {
                    return new MockHttpResponse(request, statusCodes[attempt.getAndIncrement()]);
                }
            }).build();

        try (HttpResponse response = sendRequestSync(pipeline)) {
            assertEquals(expectedStatusCode, response.getStatusCode());
        }
    }

    @ParameterizedTest
    @MethodSource("customRetryPolicyCanDetermineRetryExceptionsSupplier")
    public void customRetryPolicyCanDetermineRetryExceptions(RetryStrategy retryStrategy, Throwable[] exceptions,
        Class<? extends Throwable> expectedException) {
        AtomicInteger attempt = new AtomicInteger();
        HttpPipeline pipeline = new HttpPipelineBuilder().policies(new RetryPolicy(retryStrategy))
            .httpClient(request -> Mono.error(exceptions[attempt.getAndIncrement()]))
            .build();

        StepVerifier.create(pipeline.send(new HttpRequest(HttpMethod.GET, "http://localhost/")))
            .verifyError(expectedException);
    }

    @SyncAsyncTest
    public void retryMax() throws Exception {
        final int maxRetries = 5;
        final HttpPipeline pipeline = new HttpPipelineBuilder().httpClient(new NoOpHttpClient() {
            int count = -1;

            @Override
            public HttpResponse sendSync(HttpRequest request, Context context) {
                Assertions.assertTrue(count++ < maxRetries);
                return new MockHttpResponse(request, 500);
            }

            @Override
            public Mono<HttpResponse> send(HttpRequest request) {
                Assertions.assertTrue(count++ < maxRetries);
                return Mono.just(new MockHttpResponse(request, 500));
            }
        }).policies(new RetryPolicy(new FixedDelay(maxRetries, Duration.ofMillis(1)))).build();

        try (HttpResponse response
            = SyncAsyncExtension.execute(() -> sendRequestSync(pipeline), () -> sendRequest(pipeline))) {
            assertEquals(500, response.getStatusCode());
        }
    }

    @SyncAsyncTest
    public void fixedDelayRetry() throws Exception {
        final int maxRetries = 5;
        final long delayMillis = 500;
        final HttpPipeline pipeline = new HttpPipelineBuilder().httpClient(new NoOpHttpClient() {
            int count = -1;
            long previousAttemptMadeAt = -1;

            private void beforeSendingRequest() {
                if (count > 0) {
                    Assertions.assertTrue(System.currentTimeMillis() >= previousAttemptMadeAt + delayMillis);
                }
                Assertions.assertTrue(count++ < maxRetries);
                previousAttemptMadeAt = System.currentTimeMillis();
            }

            @Override
            public HttpResponse sendSync(HttpRequest request, Context context) {
                beforeSendingRequest();
                return new MockHttpResponse(request, 500);
            }

            @Override
            public Mono<HttpResponse> send(HttpRequest request) {
                beforeSendingRequest();
                return Mono.just(new MockHttpResponse(request, 500));
            }
        }).policies(new RetryPolicy(new FixedDelay(maxRetries, Duration.ofMillis(delayMillis)))).build();

        try (HttpResponse response
            = SyncAsyncExtension.execute(() -> sendRequestSync(pipeline), () -> sendRequest(pipeline))) {
            assertEquals(500, response.getStatusCode());
        }
    }

    @SyncAsyncTest
    public void exponentialDelayRetry() throws Exception {
        final int maxRetries = 5;
        final long baseDelayMillis = 100;
        final long maxDelayMillis = 1000;
        ExponentialBackoff exponentialBackoff
            = new ExponentialBackoff(maxRetries, Duration.ofMillis(baseDelayMillis), Duration.ofMillis(maxDelayMillis));
        final HttpPipeline pipeline = new HttpPipelineBuilder().httpClient(new NoOpHttpClient() {
            int count = -1;
            long previousAttemptMadeAt = -1;

            private void beforeSendingRequest() {
                if (count > 0) {
                    long requestMadeAt = System.currentTimeMillis();
                    long expectedToBeMadeAt
                        = previousAttemptMadeAt + ((1L << (count - 1)) * (long) (baseDelayMillis * 0.95));
                    Assertions.assertTrue(requestMadeAt >= expectedToBeMadeAt);
                }
                Assertions.assertTrue(count++ < maxRetries);
                previousAttemptMadeAt = System.currentTimeMillis();
            }

            @Override
            public HttpResponse sendSync(HttpRequest request, Context context) {
                beforeSendingRequest();
                return new MockHttpResponse(request, 503);
            }

            @Override
            public Mono<HttpResponse> send(HttpRequest request) {
                beforeSendingRequest();
                return Mono.just(new MockHttpResponse(request, 503));
            }
        }).policies(new RetryPolicy(exponentialBackoff)).build();

        try (HttpResponse response
            = SyncAsyncExtension.execute(() -> sendRequestSync(pipeline), () -> sendRequest(pipeline))) {
            assertEquals(503, response.getStatusCode());
        }
    }

    @SyncAsyncTest
    public void retryConsumesBody() throws Exception {
        AtomicInteger closeCalls = new AtomicInteger();
        HttpResponse closeTrackingHttpResponse = new MockHttpResponse(null, 503, new HttpHeaders()) {
            @Override
            public void close() {
                closeCalls.incrementAndGet();
                super.close();
            }
        };

        final HttpPipeline pipeline
            = new HttpPipelineBuilder().policies(new RetryPolicy(new FixedDelay(2, Duration.ofMillis(1))))
                .httpClient(new NoOpHttpClient() {

                    @Override
                    public HttpResponse sendSync(HttpRequest request, Context context) {
                        return closeTrackingHttpResponse;
                    }

                    @Override
                    public Mono<HttpResponse> send(HttpRequest request) {
                        return Mono.just(closeTrackingHttpResponse);
                    }
                })
                .build();

        SyncAsyncExtension.execute(() -> sendRequestSync(pipeline), () -> sendRequest(pipeline));

        assertEquals(2, closeCalls.get());
    }

    @SyncAsyncTest
    public void propagatingExceptionHasOtherErrorsAsSuppressedExceptions() {
        AtomicInteger count = new AtomicInteger();
        final HttpPipeline pipeline
            = new HttpPipelineBuilder().policies(new RetryPolicy(new FixedDelay(2, Duration.ofMillis(1))))
                .httpClient(new NoOpHttpClient() {

                    @Override
                    public HttpResponse sendSync(HttpRequest request, Context context) {
                        throw new UncheckedIOException(new IOException("Attempt " + count.incrementAndGet()));
                    }

                    @Override
                    public Mono<HttpResponse> send(HttpRequest request) {
                        return Mono
                            .error(new UncheckedIOException(new IOException("Attempt " + count.incrementAndGet())));
                    }
                })
                .build();
        try {
            SyncAsyncExtension.execute(() -> sendRequestSync(pipeline), () -> sendRequest(pipeline));
            fail("Should throw");
        } catch (Exception e) {
            boolean hasAttempt1 = false;
            boolean hasAttempt2 = false;
            for (Throwable suppressed : e.getSuppressed()) {
                if (suppressed.getMessage().contains("Attempt 1")) {
                    hasAttempt1 = true;
                } else if (suppressed.getMessage().contains("Attempt 2")) {
                    hasAttempt2 = true;
                }
            }

            assertTrue(hasAttempt1, "Did not find suppressed with 'Attempt 1' in message.");
            assertTrue(hasAttempt2, "Did not find suppressed with 'Attempt 2' in message.");
        }
    }

    @SyncAsyncTest
    public void requestRefusedForItsCertificateBindingIsNotRetried() {
        AtomicInteger count = new AtomicInteger();
        // HTTP clients may wrap the refusal, so it's only the cause here.
        final HttpPipeline pipeline
            = new HttpPipelineBuilder().policies(new RetryPolicy(new FixedDelay(2, Duration.ofMillis(1))))
                .httpClient(new NoOpHttpClient() {
                    @Override
                    public HttpResponse sendSync(HttpRequest request, Context context) {
                        throw new UncheckedIOException(new IOException("Attempt " + count.incrementAndGet(),
                            new ClientCertificateBindingException("Refused")));
                    }

                    @Override
                    public Mono<HttpResponse> send(HttpRequest request) {
                        return Mono.error(new UncheckedIOException(new IOException("Attempt " + count.incrementAndGet(),
                            new ClientCertificateBindingException("Refused"))));
                    }
                })
                .build();

        Assertions.assertThrows(UncheckedIOException.class,
            () -> SyncAsyncExtension.execute(() -> sendRequestSync(pipeline), () -> sendRequest(pipeline)));
        assertEquals(1, count.get());
    }

    @ParameterizedTest
    @MethodSource("getWellKnownRetryDelaySupplier")
    public void getWellKnownRetryDelay(HttpHeaders responseHeaders, RetryStrategy retryStrategy, Duration expected) {
        HttpResponse response = new MockHttpResponse(null, 0, responseHeaders);
        assertEquals(expected, RetryPolicy.getWellKnownRetryDelay(response, 1, retryStrategy, OffsetDateTime::now));
    }

    @Test
    public void retryAfterDateTime() {
        OffsetDateTime now = OffsetDateTime.now().withNano(0);
        HttpHeaders headers
            = new HttpHeaders().set(HttpHeaderName.RETRY_AFTER, new DateTimeRfc1123(now.plusSeconds(30)).toString());
        HttpResponse response = new MockHttpResponse(null, 0, headers);
        Duration actual = RetryPolicy.getWellKnownRetryDelay(response, 1, null, () -> now);

        assertEquals(Duration.ofSeconds(30), actual);
    }

    static Stream<Arguments> customRetryPolicyCanDetermineRetryStatusCodesSupplier() {
        RetryStrategy onlyRetries429And503 = createStatusCodeRetryStrategy(429, 503);
        RetryStrategy onlyRetries409And412 = createStatusCodeRetryStrategy(409, 412);

        return Stream.of(Arguments.of(onlyRetries429And503, new int[] { 429, 503, 404 }, 404),
            Arguments.of(onlyRetries429And503, new int[] { 429, 404 }, 404),
            Arguments.of(onlyRetries429And503, new int[] { 503, 404 }, 404),
            Arguments.of(onlyRetries429And503, new int[] { 429, 503, 503 }, 503),
            Arguments.of(onlyRetries429And503, new int[] { 429, 503, 429 }, 429),

            Arguments.of(onlyRetries409And412, new int[] { 409, 412, 404 }, 404),
            Arguments.of(onlyRetries409And412, new int[] { 409, 404 }, 404),
            Arguments.of(onlyRetries409And412, new int[] { 412, 404 }, 404),
            Arguments.of(onlyRetries409And412, new int[] { 409, 412, 409 }, 409),
            Arguments.of(onlyRetries409And412, new int[] { 409, 412, 412 }, 412));
    }

    static RetryStrategy createExceptionRetryStrategy(List<Class<? extends Throwable>> retriableExceptions) {
        return new RetryStrategy() {
            @Override
            public int getMaxRetries() {
                return 2;
            }

            @Override
            public Duration calculateRetryDelay(int retryAttempts) {
                return Duration.ofMillis(1);
            }

            @Override
            public boolean shouldRetryException(Throwable throwable) {
                return retriableExceptions.stream()
                    .anyMatch(retriableException -> retriableException.isAssignableFrom(throwable.getClass()));
            }
        };
    }

    static Mono<HttpResponse> sendRequest(HttpPipeline pipeline) {
        return pipeline.send(new HttpRequest(HttpMethod.GET, "http://localhost/"));
    }

    static HttpResponse sendRequestSync(HttpPipeline pipeline) {
        return pipeline.sendSync(new HttpRequest(HttpMethod.GET, "http://localhost/"), Context.NONE);
    }

    static RetryStrategy createStatusCodeRetryStrategy(int... retriableErrorCodes) {
        return new RetryStrategy() {
            @Override
            public int getMaxRetries() {
                return 2;
            }

            @Override
            public Duration calculateRetryDelay(int retryAttempts) {
                return Duration.ofMillis(1);
            }

            @Override
            public boolean shouldRetry(HttpResponse httpResponse) {
                return Arrays.stream(retriableErrorCodes)
                    .anyMatch(retriableErrorCode -> httpResponse.getStatusCode() == retriableErrorCode);
            }
        };
    }

    private static final HttpHeaderName X_MS_RETRY_AFTER_MS = HttpHeaderName.fromString("x-ms-retry-after-ms");
    private static final HttpHeaderName RETRY_AFTER_MS = HttpHeaderName.fromString("retry-after-ms");

    static Stream<Arguments> getWellKnownRetryDelaySupplier() {
        RetryStrategy retryStrategy = new RetryStrategy() {
            @Override
            public int getMaxRetries() {
                return 0;
            }

            @Override
            public Duration calculateRetryDelay(int retryAttempts) {
                return Duration.ofSeconds(1);
            }
        };

        return Stream.of(
            // No well-known headers, fallback to the default.
            Arguments.of(new HttpHeaders(), retryStrategy, Duration.ofSeconds(1)),

            // x-ms-retry-after-ms should be respected as milliseconds.
            Arguments.of(new HttpHeaders().set(X_MS_RETRY_AFTER_MS, "10"), retryStrategy, Duration.ofMillis(10)),

            // x-ms-retry-after-ms wasn't a valid number, fallback to the default.
            Arguments.of(new HttpHeaders().set(X_MS_RETRY_AFTER_MS, "-10"), retryStrategy, Duration.ofSeconds(1)),
            Arguments.of(new HttpHeaders().set(X_MS_RETRY_AFTER_MS, "ten"), retryStrategy, Duration.ofSeconds(1)),

            // retry-after-ms should be respected as milliseconds.
            Arguments.of(new HttpHeaders().set(RETRY_AFTER_MS, "64"), retryStrategy, Duration.ofMillis(64)),

            // retry-after-ms wasn't a valid number, fallback to the default.
            Arguments.of(new HttpHeaders().set(RETRY_AFTER_MS, "-10"), retryStrategy, Duration.ofSeconds(1)),
            Arguments.of(new HttpHeaders().set(RETRY_AFTER_MS, "ten"), retryStrategy, Duration.ofSeconds(1)),

            // Retry-After should be respected as seconds.
            Arguments.of(new HttpHeaders().set(HttpHeaderName.RETRY_AFTER, "10"), retryStrategy,
                Duration.ofSeconds(10)),

            // Retry-After wasn't a valid number, fallback to the default.
            Arguments.of(new HttpHeaders().set(HttpHeaderName.RETRY_AFTER, "-10"), retryStrategy,
                Duration.ofSeconds(1)),
            Arguments.of(new HttpHeaders().set(HttpHeaderName.RETRY_AFTER, "ten"), retryStrategy,
                Duration.ofSeconds(1)),

            // Retry-After was before the current time, fallback to the default.
            Arguments.of(new HttpHeaders().set(HttpHeaderName.RETRY_AFTER,
                OffsetDateTime.now()
                    .minusMinutes(1)
                    .atZoneSameInstant(ZoneOffset.UTC)
                    .format(DateTimeFormatter.RFC_1123_DATE_TIME)),
                retryStrategy, Duration.ofSeconds(1)));
    }

    static Stream<Throwable> defaultRetryPolicyRetriesAllExceptionsSupplier() {
        return Stream.of(new MalformedURLException(), new RuntimeException(), new IllegalStateException(),
            new TimeoutException());
    }

    static Stream<Throwable> defaultRetryPolicyDoesNotRetryErrorsSupplier() {
        // Don't use specific types of Error as it leads to the JVM issues with JUnit, such as ThreadDeath killing the
        // JUnit test runner thread.
        return Stream.of(new Throwable(), new Error());
    }

    static Stream<Arguments> customRetryPolicyCanDetermineRetryExceptionsSupplier() {
        RetryStrategy onlyRetriesIOExceptions
            = createExceptionRetryStrategy(Collections.singletonList(IOException.class));
        RetryStrategy onlyRetriesTimeoutAndRuntimeExceptions
            = createExceptionRetryStrategy(Arrays.asList(TimeoutException.class, RuntimeException.class));

        return Stream.of(Arguments.of(onlyRetriesIOExceptions,
            new Throwable[] { new IOException(), new IOException(), new RuntimeException() }, RuntimeException.class),
            Arguments.of(onlyRetriesIOExceptions, new Throwable[] { new IOException(), new RuntimeException() },
                RuntimeException.class),
            Arguments.of(onlyRetriesIOExceptions, new Throwable[] { new IOException(), new TimeoutException() },
                TimeoutException.class),
            Arguments.of(onlyRetriesIOExceptions,
                new Throwable[] { new IOException(), new IOException(), new IOException() }, IOException.class),

            Arguments.of(onlyRetriesTimeoutAndRuntimeExceptions,
                new Throwable[] { new TimeoutException(), new RuntimeException(), new IOException() },
                IOException.class),
            Arguments.of(onlyRetriesTimeoutAndRuntimeExceptions,
                new Throwable[] { new TimeoutException(), new IOException() }, IOException.class),
            Arguments.of(onlyRetriesTimeoutAndRuntimeExceptions,
                new Throwable[] { new RuntimeException(), new IOException() }, IOException.class),
            Arguments.of(onlyRetriesTimeoutAndRuntimeExceptions,
                new Throwable[] { new TimeoutException(), new RuntimeException(), new TimeoutException() },
                TimeoutException.class),
            Arguments.of(onlyRetriesTimeoutAndRuntimeExceptions,
                new Throwable[] { new TimeoutException(), new RuntimeException(), new RuntimeException() },
                RuntimeException.class));
    }

    @Test
    public void nothingIsClonedIfThereIsNoRetryAsync() {
        BinaryData body = BinaryData.fromStream(new ByteArrayInputStream(new byte[4096]));
        HttpRequest request = new HttpRequest(HttpMethod.GET, "http://localhost/").setBody(body);

        HttpPipeline pipeline
            = new HttpPipelineBuilder().policies(new RetryPolicy(new FixedDelay(0, Duration.ofMillis(1))))
                .httpClient(r -> Mono.just(new MockHttpResponse(r, (r.getBodyAsBinaryData() != body) ? 400 : 200)))
                .build();

        StepVerifier.create(pipeline.send(request))
            .assertNext(response -> assertEquals(200, response.getStatusCode()))
            .verifyComplete();
    }

    @Test
    public void nothingIsClonedIfThereIsNoRetrySync() {
        BinaryData body = BinaryData.fromStream(new ByteArrayInputStream(new byte[4096]));
        HttpRequest request = new HttpRequest(HttpMethod.GET, "http://localhost/").setBody(body);

        HttpPipeline pipeline
            = new HttpPipelineBuilder().policies(new RetryPolicy(new FixedDelay(0, Duration.ofMillis(1))))
                .httpClient(r -> Mono.just(new MockHttpResponse(r, (r.getBodyAsBinaryData() != body) ? 400 : 200)))
                .build();

        try (HttpResponse response = pipeline.sendSync(request, Context.NONE)) {
            assertEquals(200, response.getStatusCode());
        }
    }

    @Test
    public void requestIsClonedIfThereIsRetryAsync() {
        BinaryData body = BinaryData.fromStream(new ByteArrayInputStream(new byte[4096]));
        HttpRequest request = new HttpRequest(HttpMethod.GET, "http://localhost/").setBody(body);

        HttpPipeline pipeline
            = new HttpPipelineBuilder().policies(new RetryPolicy(new FixedDelay(1, Duration.ofMillis(1))))
                .httpClient(r -> Mono.just(new MockHttpResponse(r, (r.getBodyAsBinaryData() != body) ? 200 : 400)))
                .build();

        StepVerifier.create(pipeline.send(request))
            .assertNext(response -> assertEquals(200, response.getStatusCode()))
            .verifyComplete();
    }

    @Test
    public void requestIsClonedIfThereIsRetrySync() {
        BinaryData body = BinaryData.fromStream(new ByteArrayInputStream(new byte[4096]));
        HttpRequest request = new HttpRequest(HttpMethod.GET, "http://localhost/").setBody(body);

        HttpPipeline pipeline
            = new HttpPipelineBuilder().policies(new RetryPolicy(new FixedDelay(1, Duration.ofMillis(1))))
                .httpClient(r -> Mono.just(new MockHttpResponse(r, (r.getBodyAsBinaryData() != body) ? 200 : 400)))
                .build();

        try (HttpResponse response = pipeline.sendSync(request, Context.NONE)) {
            assertEquals(200, response.getStatusCode());
        }
    }

    @Test
    public void requestBodyIsOnlyClonedOnceAsync() {
        BinaryData body = BinaryData.fromStream(new ByteArrayInputStream(new byte[4096]));
        HttpRequest request = new HttpRequest(HttpMethod.GET, "http://localhost/").setBody(body);
        Map<BinaryData, Boolean> set = new IdentityHashMap<>();

        HttpPipeline pipeline
            = new HttpPipelineBuilder().policies(new RetryPolicy(new FixedDelay(3, Duration.ofMillis(1))))
                .httpClient(r -> {
                    set.put(r.getBodyAsBinaryData(), true);
                    return Mono.just(new MockHttpResponse(r, 503));
                })
                .build();

        StepVerifier.create(pipeline.send(request)).assertNext(response -> {
            assertEquals(503, response.getStatusCode());
            // The request body should only be buffered once.
            assertEquals(1, set.size());
        }).verifyComplete();
    }

    @Test
    public void requestBodyIsOnlyClonedOnceSync() {
        BinaryData body = BinaryData.fromStream(new ByteArrayInputStream(new byte[4096]));
        HttpRequest request = new HttpRequest(HttpMethod.GET, "http://localhost/").setBody(body);
        Map<BinaryData, Boolean> set = new IdentityHashMap<>();

        HttpPipeline pipeline
            = new HttpPipelineBuilder().policies(new RetryPolicy(new FixedDelay(3, Duration.ofMillis(1))))
                .httpClient(r -> {
                    set.put(r.getBodyAsBinaryData(), true);
                    return Mono.just(new MockHttpResponse(r, 503));
                })
                .build();

        try (HttpResponse response = pipeline.sendSync(request, Context.NONE)) {
            assertEquals(503, response.getStatusCode());
            // The request body should only be buffered once.
            assertEquals(1, set.size());
        }
    }

    @Test
    public void requestIsDeeplyClonedForRetriesAsync() {
        byte[] data = new byte[8192];
        ThreadLocalRandom.current().nextBytes(data);
        Flux<ByteBuffer> onlyOnce = Flux.just(ByteBuffer.wrap(data)).publish().autoConnect();
        HttpRequest request = new HttpRequest(HttpMethod.GET, "http://localhost/").setBody(onlyOnce);

        HttpPipeline pipeline
            = new HttpPipelineBuilder().policies(new RetryPolicy(new FixedDelay(3, Duration.ofMillis(1))))
                .httpClient(r -> FluxUtil.collectBytesInByteBufferStream(r.getBody(), 8192).map(bytes -> {
                    Assertions.assertArrayEquals(data, bytes);
                    return new MockHttpResponse(r, 503);
                }))
                .build();

        StepVerifier.create(pipeline.send(request))
            .assertNext(response -> assertEquals(503, response.getStatusCode()))
            .verifyComplete();
    }

    @Test
    public void requestIsDeeplyClonedForRetriesSync() {
        byte[] data = new byte[8192];
        ThreadLocalRandom.current().nextBytes(data);
        Flux<ByteBuffer> onlyOnce = Flux.just(ByteBuffer.wrap(data)).publish().autoConnect();
        HttpRequest request = new HttpRequest(HttpMethod.GET, "http://localhost/").setBody(onlyOnce);

        HttpPipeline pipeline
            = new HttpPipelineBuilder().policies(new RetryPolicy(new FixedDelay(3, Duration.ofMillis(1))))
                .httpClient(r -> FluxUtil.collectBytesInByteBufferStream(r.getBody(), 8192).map(bytes -> {
                    Assertions.assertArrayEquals(data, bytes);
                    return new MockHttpResponse(r, 503);
                }))
                .build();

        try (HttpResponse response = pipeline.sendSync(request, Context.NONE)) {
            assertEquals(503, response.getStatusCode());
        }
    }

    @Test
    public void retryOptionsCanConfigureHttpResponseRetryLogic() {
        // Fixed delay retry options which only retries on 429 responses
        RetryOptions retryOptions
            = new RetryOptions(new FixedDelayOptions(1, Duration.ofMillis(1))).setShouldRetryCondition(
                retryInfo -> retryInfo.getResponse() != null && retryInfo.getResponse().getStatusCode() == 429);

        AtomicInteger attemptCount = new AtomicInteger();
        HttpPipeline pipeline
            = new HttpPipelineBuilder().policies(new RetryPolicy(retryOptions)).httpClient(request -> {
                int count = attemptCount.getAndIncrement();
                if (count == 0) {
                    return Mono.just(new MockHttpResponse(request, 503));
                } else {
                    return Mono.just(new MockHttpResponse(request, 200));
                }
            }).build();

        StepVerifier.create(pipeline.send(new HttpRequest(HttpMethod.GET, "http://localhost/")))
            .assertNext(response -> assertEquals(503, response.getStatusCode()))
            .verifyComplete();

        assertEquals(1, attemptCount.get());
    }

    @Test
    public void retryOptionsCanConfigureThrowableRetryLogic() {
        // Fixed delay retry options which only retries IOException-based exceptions.
        RetryOptions retryOptions = new RetryOptions(new FixedDelayOptions(1, Duration.ofMillis(1)))
            .setShouldRetryCondition(retryInfo -> retryInfo.getThrowable() instanceof IOException);

        AtomicInteger attemptCount = new AtomicInteger();
        HttpPipeline pipeline
            = new HttpPipelineBuilder().policies(new RetryPolicy(retryOptions)).httpClient(request -> {
                int count = attemptCount.getAndIncrement();
                if (count == 0) {
                    return Mono.error(new TimeoutException());
                } else {
                    return Mono.just(new MockHttpResponse(request, 200));
                }
            }).build();

        StepVerifier.create(pipeline.send(new HttpRequest(HttpMethod.GET, "http://localhost/")))
            .verifyError(TimeoutException.class);

        assertEquals(1, attemptCount.get());
    }

    @ParameterizedTest
    @MethodSource("retryStrategyGetsExpectedBackoffBasedOnRetryConditionSupplier")
    public void retryStrategyGetsExpectedBackoffBasedOnRetryCondition(RequestRetryCondition condition,
        RetryStrategy retryStrategy, Duration expectedBackoff) {
        assertEquals(expectedBackoff, retryStrategy.calculateRetryDelay(condition));
    }

    private static Stream<Arguments> retryStrategyGetsExpectedBackoffBasedOnRetryConditionSupplier() {
        RetryStrategy retryStrategy = new RetryStrategy() {
            @Override
            public int getMaxRetries() {
                return 0; //ignored
            }

            @Override
            public Duration calculateRetryDelay(int retryAttempts) {
                return Duration.ofSeconds(1); // fallback for complex scenarios
            }

            @Override
            public Duration calculateRetryDelay(RequestRetryCondition requestRetryCondition) {
                if (requestRetryCondition.getTryCount() > 5) {
                    // Server has been unhealthy for too long, retry much later.
                    return Duration.ofHours(1);
                }

                if (requestRetryCondition.getResponse().getStatusCode() == 418) {
                    // Teapots take a few minutes to boil.
                    return Duration.ofMinutes(6);
                }

                String magicValue = requestRetryCondition.getResponse().getHeaderValue(MAGIC_RETRY_HEADER);
                if (!CoreUtils.isNullOrEmpty(magicValue)) {
                    try {
                        int magicDelay = Integer.parseInt(magicValue);
                        if (magicDelay > 0) {
                            // Magic servers return a delay that needs magic handling.
                            return Duration.ofSeconds(magicDelay * 42L);
                        }
                    } catch (NumberFormatException e) {
                        // Ignore and fallback to default.
                    }
                }

                if (requestRetryCondition.getThrowable() instanceof SocketException) {
                    // Network issues, backoff exponentially.
                    return Duration.ofSeconds((long) Math.pow(2, requestRetryCondition.getTryCount()));
                }

                String contentLength
                    = requestRetryCondition.getResponse().getHeaderValue(HttpHeaderName.CONTENT_LENGTH);
                if (!CoreUtils.isNullOrEmpty(contentLength)) {
                    try {
                        long length = Long.parseLong(contentLength);
                        if (length > 1024 * 1024) {
                            // Large payloads, backoff linearly.
                            return Duration.ofSeconds(requestRetryCondition.getTryCount() * 3L);
                        }
                    } catch (NumberFormatException e) {
                        // Ignore and fallback to default.
                    }
                }

                // All unique scenarios exhausted, fallback to simple retry logic.
                return calculateRetryDelay(requestRetryCondition.getTryCount());
            }
        };

        return Stream.of(
            Arguments.of(new RequestRetryCondition(null, null, 6, null), retryStrategy, Duration.ofHours(1)),
            Arguments.of(new RequestRetryCondition(new MockHttpResponse(null, 418), null, 0, null), retryStrategy,
                Duration.ofMinutes(6)),
            Arguments.of(
                new RequestRetryCondition(
                    new MockHttpResponse(null, 503, new HttpHeaders().set(MAGIC_RETRY_HEADER, "10")), null, 0, null),
                retryStrategy, Duration.ofSeconds(420)),
            Arguments.of(
                new RequestRetryCondition(
                    new MockHttpResponse(null, 503, new HttpHeaders().set(MAGIC_RETRY_HEADER, "-10")), null, 0, null),
                retryStrategy, Duration.ofSeconds(1)),
            Arguments.of(new RequestRetryCondition(
                new MockHttpResponse(null, 503, new HttpHeaders().set(MAGIC_RETRY_HEADER, "notanumber")), null, 0,
                null), retryStrategy, Duration.ofSeconds(1)),
            Arguments.of(new RequestRetryCondition(new MockHttpResponse(null, 503), new SocketException(), 0, null),
                retryStrategy, Duration.ofSeconds(1)),
            Arguments.of(new RequestRetryCondition(new MockHttpResponse(null, 503), new SocketException(), 3, null),
                retryStrategy, Duration.ofSeconds(8)),
            Arguments.of(new RequestRetryCondition(
                new MockHttpResponse(null, 503, new HttpHeaders().set(HttpHeaderName.CONTENT_LENGTH, "2097152")), null,
                3, null), retryStrategy, Duration.ofSeconds(9)),
            Arguments.of(new RequestRetryCondition(
                new MockHttpResponse(null, 503, new HttpHeaders().set(HttpHeaderName.CONTENT_LENGTH, "notanumber")),
                null, 0, null), retryStrategy, Duration.ofSeconds(1)));
    }

    @Test
    public void syncRetryOnHttpResponseInterruptDuringBackoffRestoresInterruptFlag() throws Exception {
        CountDownLatch retryableResponseSent = new CountDownLatch(1);
        AtomicBoolean interruptFlagPreserved = new AtomicBoolean(false);
        AtomicReference<Throwable> caughtException = new AtomicReference<>();

        HttpPipeline pipeline
            = new HttpPipelineBuilder().policies(new RetryPolicy(new FixedDelay(1, Duration.ofSeconds(60))))
                .httpClient(new NoOpHttpClient() {
                    @Override
                    public Mono<HttpResponse> send(HttpRequest request) {
                        throw new IllegalStateException("Expected sync path");
                    }

                    @Override
                    public HttpResponse sendSync(HttpRequest request, Context context) {
                        retryableResponseSent.countDown();
                        return new MockHttpResponse(request, 503);
                    }
                })
                .build();

        Thread worker = new Thread(() -> {
            try {
                pipeline.sendSync(new HttpRequest(HttpMethod.GET, "http://localhost/"), Context.NONE);
            } catch (RuntimeException e) {
                caughtException.set(e);
                interruptFlagPreserved.set(Thread.currentThread().isInterrupted());
            }
        });
        worker.setDaemon(true);
        worker.start();

        try {
            assertTrue(retryableResponseSent.await(5, TimeUnit.SECONDS),
                "Timed out waiting for retryable 503 response");

            worker.interrupt();
            worker.join(5000);
            assertFalse(worker.isAlive(), "Worker thread should have terminated");

            assertNotNull(caughtException.get(), "Expected a RuntimeException wrapping InterruptedException");
            assertTrue(caughtException.get().getCause() instanceof InterruptedException,
                "Expected cause to be InterruptedException");

            assertTrue(interruptFlagPreserved.get(),
                "Thread interrupt flag should be preserved after InterruptedException during HTTP response retry backoff");
        } finally {
            if (worker.isAlive()) {
                worker.interrupt();
                worker.join(1000);
            }
        }
    }

    @Test
    public void syncRetryOnExceptionInterruptDuringBackoffRestoresInterruptFlag() throws Exception {
        CountDownLatch retryableExceptionThrown = new CountDownLatch(1);
        AtomicBoolean interruptFlagPreserved = new AtomicBoolean(false);
        AtomicReference<Throwable> caughtException = new AtomicReference<>();
        RuntimeException retryableError = new RuntimeException("transient failure");

        HttpPipeline pipeline
            = new HttpPipelineBuilder().policies(new RetryPolicy(new FixedDelay(1, Duration.ofSeconds(60))))
                .httpClient(new NoOpHttpClient() {
                    @Override
                    public Mono<HttpResponse> send(HttpRequest request) {
                        throw new IllegalStateException("Expected sync path");
                    }

                    @Override
                    public HttpResponse sendSync(HttpRequest request, Context context) {
                        retryableExceptionThrown.countDown();
                        throw retryableError;
                    }
                })
                .build();

        Thread worker = new Thread(() -> {
            try {
                pipeline.sendSync(new HttpRequest(HttpMethod.GET, "http://localhost/"), Context.NONE);
            } catch (RuntimeException e) {
                caughtException.set(e);
                interruptFlagPreserved.set(Thread.currentThread().isInterrupted());
            }
        });
        worker.setDaemon(true);
        worker.start();

        try {
            assertTrue(retryableExceptionThrown.await(5, TimeUnit.SECONDS),
                "Timed out waiting for retryable exception");

            worker.interrupt();
            worker.join(5000);
            assertFalse(worker.isAlive(), "Worker thread should have terminated");

            assertNotNull(caughtException.get(), "Expected the original RuntimeException");

            boolean hasInterruptedSuppressed = false;
            for (Throwable suppressed : caughtException.get().getSuppressed()) {
                if (suppressed instanceof InterruptedException) {
                    hasInterruptedSuppressed = true;
                    break;
                }
            }
            assertTrue(hasInterruptedSuppressed,
                "Expected InterruptedException as a suppressed exception on the original error");

            assertTrue(interruptFlagPreserved.get(),
                "Thread interrupt flag should be preserved after InterruptedException during exception retry backoff");
        } finally {
            if (worker.isAlive()) {
                worker.interrupt();
                worker.join(1000);
            }
        }
    }
}
