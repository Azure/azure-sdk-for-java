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

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.fail;

public class NodeStartPollerTests {
    @ParameterizedTest
    @CsvSource({ "true, idle", "false, idle", "true, running", "false, running" })
    public void startWaitsForReadyNodeDespiteStaleStates(boolean sync, String finalState) {
        String[] states
            = { "deallocated", "starting", "deallocated", "unknown", "creating", "waitingforstarttask", finalState };
        AtomicInteger requests = new AtomicInteger();
        HttpClient httpClient = request -> Mono.fromSupplier(() -> {
            int index = requests.getAndIncrement();
            if (index == 0) {
                assertEquals(HttpMethod.POST, request.getHttpMethod());
                assertEquals("/pools/pool/nodes/node/start", request.getUrl().getPath());
                return response(request, 202, "");
            }
            assertEquals(HttpMethod.GET, request.getHttpMethod());
            assertEquals("/pools/pool/nodes/node", request.getUrl().getPath());
            if (index > states.length) {
                return fail("Polling continued after the node started");
            }
            return response(request, 200, "{\"id\":\"node\",\"state\":\"" + states[index - 1] + "\"}");
        });

        PollResponse<BatchNode> result = startNode(httpClient, sync);

        assertEquals(LongRunningOperationStatus.SUCCESSFULLY_COMPLETED, result.getStatus());
        assertEquals(BatchNodeState.fromString(finalState), result.getValue().getState());
        assertEquals(states.length + 1, requests.get());
    }

    @ParameterizedTest
    @CsvSource({ "true, unusable", "false, unusable", "true, starttaskfailed", "false, starttaskfailed" })
    public void failedNodeDoesNotReportSuccessfulStartup(boolean sync, String state) {
        AtomicInteger requests = new AtomicInteger();
        HttpClient httpClient = request -> Mono.fromSupplier(() -> {
            int index = requests.getAndIncrement();
            if (index == 0) {
                return response(request, 202, "");
            }
            if (index > 1) {
                return fail("Polling continued after the node failed to start");
            }
            return response(request, 200, "{\"id\":\"node\",\"state\":\"" + state + "\"}");
        });

        PollResponse<BatchNode> result = startNode(httpClient, sync);

        assertEquals(LongRunningOperationStatus.FAILED, result.getStatus());
        assertEquals(BatchNodeState.fromString(state), result.getValue().getState());
        assertEquals(2, requests.get());
    }

    @ParameterizedTest
    @CsvSource({ "true, 403", "false, 403", "true, 404", "false, 404" })
    public void pollingErrorsArePropagated(boolean sync, int statusCode) {
        AtomicInteger requests = new AtomicInteger();
        HttpClient httpClient = request -> Mono.fromSupplier(() -> {
            if (requests.getAndIncrement() == 0) {
                return response(request, 202, "");
            }
            return response(request, statusCode,
                "{\"code\":\"TestError\",\"message\":{\"lang\":\"en-US\",\"value\":\"Test error\"}}");
        });

        BatchErrorException error = assertThrows(BatchErrorException.class, () -> startNode(httpClient, sync));

        assertEquals(statusCode, error.getResponse().getStatusCode());
        assertEquals(2, requests.get());
    }

    private static PollResponse<BatchNode> startNode(HttpClient httpClient, boolean sync) {
        BatchClientBuilder builder
            = new BatchClientBuilder().endpoint("https://example.batch.azure.com").httpClient(httpClient);
        if (sync) {
            return builder.buildClient()
                .beginStartNode("pool", "node")
                .setPollInterval(Duration.ofMillis(1))
                .waitForCompletion(Duration.ofSeconds(10));
        }
        return builder.buildAsyncClient()
            .beginStartNode("pool", "node")
            .setPollInterval(Duration.ofMillis(1))
            .last()
            .map(response -> new PollResponse<>(response.getStatus(), response.getValue()))
            .block(Duration.ofSeconds(10));
    }

    private static HttpResponse response(HttpRequest request, int statusCode, String body) {
        return new MockHttpResponse(request, statusCode,
            new HttpHeaders().set(HttpHeaderName.CONTENT_TYPE, "application/json"),
            body.getBytes(StandardCharsets.UTF_8));
    }
}
