// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.compute.batch;

import com.azure.compute.batch.models.BatchErrorException;
import com.azure.compute.batch.models.BatchPool;
import com.azure.compute.batch.models.BatchPoolState;
import com.azure.core.http.HttpClient;
import com.azure.core.http.HttpHeaderName;
import com.azure.core.http.HttpHeaders;
import com.azure.core.http.HttpMethod;
import com.azure.core.http.HttpRequest;
import com.azure.core.http.HttpResponse;
import com.azure.core.http.policy.FixedDelayOptions;
import com.azure.core.http.policy.RetryOptions;
import com.azure.core.test.http.MockHttpResponse;
import com.azure.core.util.polling.LongRunningOperationStatus;
import com.azure.core.util.polling.PollResponse;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.fail;

public class PoolDeletePollerTests {
    @ParameterizedTest
    @ValueSource(booleans = { true, false })
    public void deletionWaitsUntilPoolDisappears(boolean sync) {
        AtomicInteger requests = new AtomicInteger();
        HttpClient httpClient = request -> Mono.fromSupplier(() -> {
            switch (requests.getAndIncrement()) {
                case 0:
                    assertEquals(HttpMethod.DELETE, request.getHttpMethod());
                    return response(request, 202, "");

                case 1:
                    assertEquals(HttpMethod.GET, request.getHttpMethod());
                    return response(request, 200, "{\"id\":\"pool\",\"state\":\"active\"}");

                case 2:
                    assertEquals(HttpMethod.GET, request.getHttpMethod());
                    return response(request, 200, "{\"id\":\"pool\",\"state\":\"deleting\"}");

                case 3:
                    assertEquals(HttpMethod.GET, request.getHttpMethod());
                    return errorResponse(request, 404, "PoolNotFound");

                default:
                    return fail("Unexpected request after pool deletion completed");
            }
        });

        PollResponse<BatchPool> result = deletePool(httpClient, sync);

        assertEquals(LongRunningOperationStatus.SUCCESSFULLY_COMPLETED, result.getStatus());
        assertEquals(BatchPoolState.DELETING, result.getValue().getState());
        assertEquals(4, requests.get());
    }

    @ParameterizedTest
    @ValueSource(booleans = { true, false })
    public void retriedDeletionContinuesPolling(boolean sync) {
        AtomicInteger requests = new AtomicInteger();
        HttpClient httpClient = request -> Mono.fromSupplier(() -> {
            switch (requests.getAndIncrement()) {
                case 0:
                    assertEquals(HttpMethod.DELETE, request.getHttpMethod());
                    return errorResponse(request, 500, "OperationTimedOut");

                case 1:
                    assertEquals(HttpMethod.DELETE, request.getHttpMethod());
                    return errorResponse(request, 409, "PoolBeingDeleted");

                case 2:
                    assertEquals(HttpMethod.GET, request.getHttpMethod());
                    return response(request, 200, "{\"id\":\"pool\",\"state\":\"deleting\"}");

                case 3:
                    assertEquals(HttpMethod.GET, request.getHttpMethod());
                    return errorResponse(request, 404, "PoolNotFound");

                default:
                    return fail("Unexpected request after pool deletion completed");
            }
        });

        PollResponse<BatchPool> result = deletePool(httpClient, sync);

        assertEquals(LongRunningOperationStatus.SUCCESSFULLY_COMPLETED, result.getStatus());
        assertEquals("pool", result.getValue().getId());
        assertEquals(4, requests.get());
    }

    @ParameterizedTest
    @ValueSource(booleans = { true, false })
    public void alreadyDeletingPoolIsPolled(boolean sync) {
        AtomicInteger requests = new AtomicInteger();
        HttpClient httpClient = request -> Mono.fromSupplier(() -> {
            if (requests.getAndIncrement() == 0) {
                assertEquals(HttpMethod.DELETE, request.getHttpMethod());
                return errorResponse(request, 409, "PoolBeingDeleted");
            }
            assertEquals(HttpMethod.GET, request.getHttpMethod());
            return errorResponse(request, 404, "PoolNotFound");
        });

        PollResponse<BatchPool> result = deletePool(httpClient, sync);

        assertEquals(LongRunningOperationStatus.SUCCESSFULLY_COMPLETED, result.getStatus());
        assertEquals(2, requests.get());
    }

    @ParameterizedTest
    @ValueSource(booleans = { true, false })
    public void missingPoolCompletesWithoutPolling(boolean sync) {
        AtomicInteger requests = new AtomicInteger();
        HttpClient httpClient = request -> Mono.fromSupplier(() -> {
            requests.incrementAndGet();
            assertEquals(HttpMethod.DELETE, request.getHttpMethod());
            return errorResponse(request, 404, "PoolNotFound");
        });

        PollResponse<BatchPool> result = deletePool(httpClient, sync);

        assertEquals(LongRunningOperationStatus.SUCCESSFULLY_COMPLETED, result.getStatus());
        assertNull(result.getValue());
        assertEquals(1, requests.get());
    }

    @ParameterizedTest
    @CsvSource({
        "true, 403, AuthorizationFailure",
        "false, 403, AuthorizationFailure",
        "true, 409, PoolVersionMismatch",
        "false, 409, PoolVersionMismatch",
        "true, 404, AccountNotFound",
        "false, 404, AccountNotFound",
        "true, 409, PoolNotFound",
        "false, 409, PoolNotFound",
        "true, 404, PoolBeingDeleted",
        "false, 404, PoolBeingDeleted" })
    public void unexpectedActivationErrorsArePropagated(boolean sync, int statusCode, String errorCode) {
        AtomicInteger requests = new AtomicInteger();
        HttpClient httpClient = request -> Mono.fromSupplier(() -> {
            requests.incrementAndGet();
            assertEquals(HttpMethod.DELETE, request.getHttpMethod());
            return errorResponse(request, statusCode, errorCode);
        });

        BatchErrorException error = assertThrows(BatchErrorException.class, () -> deletePool(httpClient, sync));

        assertEquals(statusCode, error.getResponse().getStatusCode());
        assertEquals(errorCode, error.getValue().getCode());
        assertEquals(1, requests.get());
    }

    @ParameterizedTest
    @CsvSource({
        "true, 403, AuthorizationFailure",
        "false, 403, AuthorizationFailure",
        "true, 404, AccountNotFound",
        "false, 404, AccountNotFound" })
    public void pollingErrorsArePropagated(boolean sync, int statusCode, String errorCode) {
        AtomicInteger requests = new AtomicInteger();
        HttpClient httpClient = request -> Mono.fromSupplier(() -> {
            if (requests.getAndIncrement() == 0) {
                return response(request, 202, "");
            }
            assertEquals(HttpMethod.GET, request.getHttpMethod());
            return errorResponse(request, statusCode, errorCode);
        });

        BatchErrorException error = assertThrows(BatchErrorException.class, () -> deletePool(httpClient, sync));

        assertEquals(statusCode, error.getResponse().getStatusCode());
        assertEquals(errorCode, error.getValue().getCode());
        assertEquals(2, requests.get());
    }

    private static PollResponse<BatchPool> deletePool(HttpClient httpClient, boolean sync) {
        BatchClientBuilder builder = new BatchClientBuilder().endpoint("https://example.batch.azure.com")
            .httpClient(httpClient)
            .retryOptions(new RetryOptions(new FixedDelayOptions(1, Duration.ofMillis(1))));
        if (sync) {
            return builder.buildClient()
                .beginDeletePool("pool")
                .setPollInterval(Duration.ofMillis(1))
                .waitForCompletion(Duration.ofSeconds(10));
        }
        return builder.buildAsyncClient()
            .beginDeletePool("pool")
            .setPollInterval(Duration.ofMillis(1))
            .last()
            .map(response -> new PollResponse<>(response.getStatus(), response.getValue()))
            .block(Duration.ofSeconds(10));
    }

    private static HttpResponse errorResponse(HttpRequest request, int statusCode, String errorCode) {
        return response(request, statusCode,
            "{\"code\":\"" + errorCode + "\",\"message\":{\"lang\":\"en-US\",\"value\":\"Test error\"}}");
    }

    private static HttpResponse response(HttpRequest request, int statusCode, String body) {
        return new MockHttpResponse(request, statusCode,
            new HttpHeaders().set(HttpHeaderName.CONTENT_TYPE, "application/json"),
            body.getBytes(StandardCharsets.UTF_8));
    }
}
