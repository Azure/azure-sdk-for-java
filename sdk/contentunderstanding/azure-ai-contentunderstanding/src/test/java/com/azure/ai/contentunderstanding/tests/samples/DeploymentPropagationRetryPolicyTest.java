// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.ai.contentunderstanding.tests.samples;

import com.azure.core.http.HttpClient;
import com.azure.core.http.HttpMethod;
import com.azure.core.http.HttpPipeline;
import com.azure.core.http.HttpPipelineBuilder;
import com.azure.core.http.HttpRequest;
import com.azure.core.http.HttpResponse;
import com.azure.core.test.http.MockHttpResponse;
import com.azure.core.util.Context;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DeploymentPropagationRetryPolicyTest {
    private static final String DEPLOYMENT_NOT_FOUND
        = "{\"error\":{\"code\":\"InvalidRequest\",\"innererror\":{\"code\":\"DeploymentIdNotFound\"}}}";
    private static final String OTHER_BAD_REQUEST
        = "{\"error\":{\"code\":\"InvalidRequest\",\"innererror\":{\"code\":\"InvalidJsonRequest\"}}}";

    @Test
    void retriesUntilDeploymentPropagates() {
        AtomicInteger calls = new AtomicInteger();
        HttpPipeline pipeline = pipeline(calls, 2, DEPLOYMENT_NOT_FOUND, 3);

        try (HttpResponse response = pipeline.sendSync(request(), Context.NONE)) {
            assertEquals(200, response.getStatusCode());
        }
        assertEquals(3, calls.get());

        calls.set(0);
        StepVerifier.create(pipeline.send(request()))
            .assertNext(response -> assertEquals(200, response.getStatusCode()))
            .verifyComplete();
        assertEquals(3, calls.get());
    }

    @Test
    void returnsLastResponseWhenRetriesAreExhausted() {
        AtomicInteger calls = new AtomicInteger();
        HttpPipeline pipeline = pipeline(calls, Integer.MAX_VALUE, DEPLOYMENT_NOT_FOUND, 2);

        try (HttpResponse response = pipeline.sendSync(request(), Context.NONE)) {
            assertEquals(400, response.getStatusCode());
            assertEquals(DEPLOYMENT_NOT_FOUND, response.getBodyAsBinaryData().toString());
        }
        assertEquals(3, calls.get());
    }

    @Test
    void doesNotRetryOtherBadRequests() {
        AtomicInteger calls = new AtomicInteger();
        HttpPipeline pipeline = pipeline(calls, Integer.MAX_VALUE, OTHER_BAD_REQUEST, 3);

        try (HttpResponse response = pipeline.sendSync(request(), Context.NONE)) {
            assertEquals(400, response.getStatusCode());
            assertEquals(OTHER_BAD_REQUEST, response.getBodyAsBinaryData().toString());
        }
        assertEquals(1, calls.get());

        calls.set(0);
        StepVerifier.create(pipeline.send(request()).flatMap(HttpResponse::getBodyAsString))
            .expectNext(OTHER_BAD_REQUEST)
            .verifyComplete();
        assertEquals(1, calls.get());
    }

    private static HttpPipeline pipeline(AtomicInteger calls, int failures, String failureBody, int maxRetries) {
        HttpClient httpClient = request -> calls.incrementAndGet() <= failures
            ? Mono.just(new MockHttpResponse(request, 400, failureBody.getBytes(StandardCharsets.UTF_8)))
            : Mono.just(new MockHttpResponse(request, 200));
        return new HttpPipelineBuilder().httpClient(httpClient)
            .policies(new DeploymentPropagationRetryPolicy(maxRetries, Duration.ZERO))
            .build();
    }

    private static HttpRequest request() {
        return new HttpRequest(HttpMethod.POST,
            "https://example.com/contentunderstanding/analyzers/prebuilt-invoice:analyze");
    }
}
