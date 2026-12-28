// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.compute.batch;

import com.azure.compute.batch.models.BatchErrorException;
import com.azure.compute.batch.models.BatchNode;
import com.azure.compute.batch.models.BatchNodeState;
import com.azure.core.http.HttpClient;
import com.azure.core.http.HttpHeaderName;
import com.azure.core.http.HttpHeaders;
import com.azure.core.http.HttpMethod;
import com.azure.core.http.HttpRequest;
import com.azure.core.http.HttpResponse;
import com.azure.core.test.http.MockHttpResponse;
import com.azure.core.util.polling.LongRunningOperationStatus;
import com.azure.core.util.polling.PollResponse;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.fail;

public class NodeRebootPollerTests {
    @ParameterizedTest
    @CsvSource({ "true, idle", "false, idle", "true, running", "false, running" })
    public void rebootWaitsForReadyNode(boolean sync, String finalState) {
        assertRebootCompletesAfterStates(sync, "rebooting", "starting", finalState);
    }

    @ParameterizedTest
    @CsvSource({ "true, idle", "false, idle", "true, running", "false, running" })
    public void staleAndTransitionalStatesDoNotCompleteReboot(boolean sync, String finalState) {
        assertRebootCompletesAfterStates(sync, "rebooting", "starting", "rebooting", "deallocated", "offline",
            "unknown", "futurestate", null, "creating", "waitingforstarttask", finalState);
    }

    @ParameterizedTest
    @CsvSource({ "true, unusable", "false, unusable", "true, starttaskfailed", "false, starttaskfailed" })
    public void failedNodeStopsReboot(boolean sync, String state) {
        AtomicInteger requests = new AtomicInteger();
        HttpClient httpClient = request -> Mono.fromSupplier(() -> {
            int index = requests.getAndIncrement();
            if (index == 0) {
                assertRebootRequest(request);
                return response(request, 202, "");
            }
            assertNodeRequest(request);
            if (index == 1) {
                return nodeResponse(request, "rebooting");
            }
            if (index == 2) {
                return nodeResponse(request, state);
            }
            return fail("Polling continued after the node failed to reboot");
        });

        StepVerifier.create(rebootNode(httpClient, sync)).assertNext(result -> {
            assertEquals(LongRunningOperationStatus.FAILED, result.getStatus());
            assertEquals(BatchNodeState.fromString(state), result.getValue().getState());
        }).expectComplete().verify(Duration.ofSeconds(10));

        assertEquals(3, requests.get());
    }

    @ParameterizedTest
    @CsvSource({ "true, 403", "false, 403", "true, 404", "false, 404", "true, 409", "false, 409" })
    public void activationErrorsArePropagated(boolean sync, int statusCode) {
        AtomicInteger requests = new AtomicInteger();
        HttpClient httpClient = request -> Mono.fromSupplier(() -> {
            if (requests.getAndIncrement() > 0) {
                return fail("Unexpected request after reboot activation failed");
            }
            assertRebootRequest(request);
            return errorResponse(request, statusCode);
        });

        assertHttpError(rebootNode(httpClient, sync), statusCode);

        assertEquals(1, requests.get());
    }

    @ParameterizedTest
    @CsvSource({ "true, 403", "false, 403", "true, 404", "false, 404" })
    public void pollingErrorsArePropagated(boolean sync, int statusCode) {
        AtomicInteger requests = new AtomicInteger();
        HttpClient httpClient = request -> Mono.fromSupplier(() -> {
            int index = requests.getAndIncrement();
            if (index == 0) {
                assertRebootRequest(request);
                return response(request, 202, "");
            }
            assertNodeRequest(request);
            if (index == 1) {
                return nodeResponse(request, "rebooting");
            }
            if (index == 2) {
                return errorResponse(request, statusCode);
            }
            return fail("Polling continued after an HTTP error");
        });

        assertHttpError(rebootNode(httpClient, sync), statusCode);

        assertEquals(3, requests.get());
    }

    private static void assertRebootCompletesAfterStates(boolean sync, String... states) {
        AtomicInteger requests = new AtomicInteger();
        HttpClient httpClient = request -> Mono.fromSupplier(() -> {
            int index = requests.getAndIncrement();
            if (index == 0) {
                assertRebootRequest(request);
                return response(request, 202, "");
            }
            assertNodeRequest(request);
            if (index > states.length) {
                return fail("Polling continued after the node rebooted");
            }
            return nodeResponse(request, states[index - 1]);
        });

        StepVerifier.create(rebootNode(httpClient, sync)).assertNext(result -> {
            assertEquals(LongRunningOperationStatus.SUCCESSFULLY_COMPLETED, result.getStatus());
            assertEquals(BatchNodeState.fromString(states[states.length - 1]), result.getValue().getState());
        }).expectComplete().verify(Duration.ofSeconds(10));

        assertEquals(states.length + 1, requests.get());
    }

    private static Mono<PollResponse<BatchNode>> rebootNode(HttpClient httpClient, boolean sync) {
        BatchClientBuilder builder
            = new BatchClientBuilder().endpoint("https://example.batch.azure.com").httpClient(httpClient);
        if (sync) {
            return Mono.fromCallable(() -> builder.buildClient()
                .beginRebootNode("pool", "node")
                .setPollInterval(Duration.ofMillis(1))
                .waitForCompletion(Duration.ofSeconds(10)));
        }
        return builder.buildAsyncClient()
            .beginRebootNode("pool", "node")
            .setPollInterval(Duration.ofMillis(1))
            .last()
            .map(result -> new PollResponse<>(result.getStatus(), result.getValue()));
    }

    private static void assertHttpError(Mono<PollResponse<BatchNode>> operation, int statusCode) {
        StepVerifier.create(operation).expectErrorSatisfies(error -> {
            BatchErrorException batchError = assertInstanceOf(BatchErrorException.class, error);
            assertEquals(statusCode, batchError.getResponse().getStatusCode());
            assertEquals("TestError", batchError.getValue().getCode());
        }).verify(Duration.ofSeconds(10));
    }

    private static void assertRebootRequest(HttpRequest request) {
        assertEquals(HttpMethod.POST, request.getHttpMethod());
        assertEquals("/pools/pool/nodes/node/reboot", request.getUrl().getPath());
    }

    private static void assertNodeRequest(HttpRequest request) {
        assertEquals(HttpMethod.GET, request.getHttpMethod());
        assertEquals("/pools/pool/nodes/node", request.getUrl().getPath());
    }

    private static HttpResponse nodeResponse(HttpRequest request, String state) {
        String body = state == null ? "{\"id\":\"node\"}" : "{\"id\":\"node\",\"state\":\"" + state + "\"}";
        return response(request, 200, body);
    }

    private static HttpResponse errorResponse(HttpRequest request, int statusCode) {
        return response(request, statusCode,
            "{\"code\":\"TestError\",\"message\":{\"lang\":\"en-US\",\"value\":\"Test error\"}}");
    }

    private static HttpResponse response(HttpRequest request, int statusCode, String body) {
        return new MockHttpResponse(request, statusCode,
            new HttpHeaders().set(HttpHeaderName.CONTENT_TYPE, "application/json"),
            body.getBytes(StandardCharsets.UTF_8));
    }
}
