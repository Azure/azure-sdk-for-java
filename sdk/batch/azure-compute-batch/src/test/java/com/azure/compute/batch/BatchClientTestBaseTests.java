// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.compute.batch;

import com.azure.compute.batch.models.BatchPool;
import com.azure.compute.batch.models.BatchTask;
import com.azure.compute.batch.models.NetworkConfiguration;
import com.azure.core.http.HttpClient;
import com.azure.core.http.HttpHeaderName;
import com.azure.core.http.HttpHeaders;
import com.azure.core.http.HttpMethod;
import com.azure.core.http.HttpRequest;
import com.azure.core.http.HttpResponse;
import com.azure.core.test.TestMode;
import com.azure.core.test.annotation.SyncAsyncTest;
import com.azure.core.test.http.MockHttpResponse;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.fail;

public class BatchClientTestBaseTests {
    @Test
    public void readinessWaitsForIdleSchedulingEnabledNode() {
        AtomicInteger requests = new AtomicInteger();
        HttpClient httpClient = request -> Mono.fromSupplier(() -> {
            assertEquals(HttpMethod.GET, request.getHttpMethod());
            assertEquals("/pools/pool/nodes", request.getUrl().getPath());
            switch (requests.getAndIncrement()) {
                case 0:
                    return response(request, 200,
                        "{\"value\":[{\"id\":\"node\",\"state\":\"starting\",\"schedulingState\":\"enabled\"}]}");

                case 1:
                    return response(request, 200,
                        "{\"value\":[{\"id\":\"node\",\"state\":\"idle\",\"schedulingState\":\"disabled\"}]}");

                case 2:
                    return response(request, 200,
                        "{\"value\":[{\"id\":\"node\",\"state\":\"idle\",\"schedulingState\":\"enabled\"}]}");

                default:
                    return fail("Readiness polling continued after a node became available");
            }
        });
        TestClientBase testBase = new TestClientBase(httpClient);

        testBase.waitForPoolNodeReady("pool");

        assertEquals(3, requests.get());
        assertEquals(2, testBase.sleeps);
        assertEquals(10_000, testBase.lastSleep);
    }

    @Test
    public void deletingPoolIsRecreatedBeforeUse() {
        AtomicInteger requests = new AtomicInteger();
        HttpClient httpClient = request -> Mono.fromSupplier(() -> {
            switch (requests.getAndIncrement()) {
                case 0:
                    assertEquals(HttpMethod.HEAD, request.getHttpMethod());
                    return response(request, 200, "");

                case 1:
                    assertEquals(HttpMethod.GET, request.getHttpMethod());
                    return response(request, 200, "{\"id\":\"pool\",\"state\":\"deleting\"}");

                case 2:
                    assertEquals(HttpMethod.DELETE, request.getHttpMethod());
                    return response(request, 409,
                        "{\"code\":\"PoolBeingDeleted\",\"message\":{\"value\":\"Pool is being deleted\"}}");

                case 3:
                    assertEquals(HttpMethod.GET, request.getHttpMethod());
                    return response(request, 404,
                        "{\"code\":\"PoolNotFound\",\"message\":{\"value\":\"Pool does not exist\"}}");

                case 4:
                    assertEquals(HttpMethod.POST, request.getHttpMethod());
                    return response(request, 201, "");

                case 5:
                    assertEquals(HttpMethod.GET, request.getHttpMethod());
                    return response(request, 200,
                        "{\"id\":\"pool\",\"state\":\"active\",\"allocationState\":\"steady\"}");

                case 6:
                    assertEquals(HttpMethod.GET, request.getHttpMethod());
                    assertEquals("/pools/pool/nodes", request.getUrl().getPath());
                    return response(request, 200,
                        "{\"value\":[{\"id\":\"node\",\"state\":\"idle\",\"schedulingState\":\"enabled\"}]}");

                default:
                    return fail("Unexpected request after pool setup completed");
            }
        });
        TestClientBase testBase = new TestClientBase(httpClient);

        BatchPool pool = testBase.createIfNotExistIaaSPool("pool");

        assertEquals("pool", pool.getId());
        assertEquals(7, requests.get());
        assertEquals(0, testBase.sleeps);
    }

    @SyncAsyncTest
    public void taskRetryCountWaitsForUpdatedValue() {
        AtomicInteger requests = new AtomicInteger();
        HttpClient httpClient = request -> Mono.fromSupplier(() -> {
            assertEquals(HttpMethod.GET, request.getHttpMethod());
            assertEquals("/jobs/job/tasks/task", request.getUrl().getPath());
            switch (requests.getAndIncrement()) {
                case 0:
                    return response(request, 200, "{\"id\":\"task\",\"constraints\":{\"maxTaskRetryCount\":0}}");

                case 1:
                    return response(request, 200, "{\"id\":\"task\",\"constraints\":{\"maxTaskRetryCount\":5}}");

                default:
                    return fail("Polling continued after the task constraints were updated");
            }
        });
        TestClientBase testBase = new TestClientBase(httpClient);

        BatchTask task = testBase.waitForTaskRetryCount("job", "task", 5);

        assertEquals(5, task.getConstraints().getMaxTaskRetryCount());
        assertEquals(2, requests.get());
        assertEquals(1, testBase.sleeps);
        assertEquals(1_000, testBase.lastSleep);
    }

    @SyncAsyncTest
    public void updatedTaskRetryCountReturnsWithoutWaiting() {
        AtomicInteger requests = new AtomicInteger();
        HttpClient httpClient = request -> Mono.fromSupplier(() -> {
            requests.incrementAndGet();
            return response(request, 200, "{\"id\":\"task\",\"constraints\":{\"maxTaskRetryCount\":5}}");
        });
        TestClientBase testBase = new TestClientBase(httpClient);

        BatchTask task = testBase.waitForTaskRetryCount("job", "task", 5);

        assertEquals(5, task.getConstraints().getMaxTaskRetryCount());
        assertEquals(1, requests.get());
        assertEquals(0, testBase.sleeps);
    }

    private static HttpResponse response(HttpRequest request, int statusCode, String body) {
        return new MockHttpResponse(request, statusCode,
            new HttpHeaders().set(HttpHeaderName.CONTENT_TYPE, "application/json"),
            body.getBytes(StandardCharsets.UTF_8));
    }

    private static final class TestClientBase extends BatchClientTestBase {
        private int sleeps;
        private long lastSleep;

        private TestClientBase(HttpClient httpClient) {
            BatchClientBuilder builder
                = new BatchClientBuilder().endpoint("https://example.batch.azure.com").httpClient(httpClient);
            batchClient = builder.buildClient();
            batchAsyncClient = builder.buildAsyncClient();
        }

        @Override
        public TestMode getTestMode() {
            return TestMode.LIVE;
        }

        @Override
        protected void sleepIfRunningAgainstService(long millis) {
            lastSleep = millis;
            sleeps++;
        }

        @Override
        NetworkConfiguration createNetworkConfiguration() {
            return new NetworkConfiguration();
        }
    }
}
