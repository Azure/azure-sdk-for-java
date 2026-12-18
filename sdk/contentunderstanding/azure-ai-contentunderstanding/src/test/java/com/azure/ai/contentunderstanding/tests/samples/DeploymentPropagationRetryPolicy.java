// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.ai.contentunderstanding.tests.samples;

import com.azure.core.http.HttpPipelineCallContext;
import com.azure.core.http.HttpPipelineNextPolicy;
import com.azure.core.http.HttpPipelineNextSyncPolicy;
import com.azure.core.http.HttpResponse;
import com.azure.core.http.policy.HttpPipelinePolicy;
import com.azure.core.util.logging.ClientLogger;
import reactor.core.publisher.Mono;

import java.time.Duration;

/**
 * Retries requests rejected because a newly configured model deployment hasn't propagated to every Content
 * Understanding backend yet. Used only by live tests that run immediately after test resources are provisioned.
 */
final class DeploymentPropagationRetryPolicy implements HttpPipelinePolicy {
    private static final ClientLogger LOGGER = new ClientLogger(DeploymentPropagationRetryPolicy.class);
    private static final String DEPLOYMENT_NOT_FOUND = "DeploymentIdNotFound";

    private final int maxRetries;
    private final Duration delay;

    DeploymentPropagationRetryPolicy() {
        this(10, Duration.ofSeconds(30));
    }

    DeploymentPropagationRetryPolicy(int maxRetries, Duration delay) {
        this.maxRetries = maxRetries;
        this.delay = delay;
    }

    @Override
    public Mono<HttpResponse> process(HttpPipelineCallContext context, HttpPipelineNextPolicy next) {
        return attempt(next, 0);
    }

    private Mono<HttpResponse> attempt(HttpPipelineNextPolicy next, int retry) {
        return next.clone().process().flatMap(response -> {
            if (response.getStatusCode() != 400 || retry >= maxRetries) {
                return Mono.just(response);
            }

            HttpResponse buffered = response.buffer();
            return buffered.getBodyAsString().defaultIfEmpty("").flatMap(body -> {
                if (!body.contains(DEPLOYMENT_NOT_FOUND)) {
                    return Mono.just(buffered);
                }

                logRetry(retry);
                buffered.close();
                return Mono.delay(delay).then(Mono.defer(() -> attempt(next, retry + 1)));
            });
        });
    }

    @Override
    public HttpResponse processSync(HttpPipelineCallContext context, HttpPipelineNextSyncPolicy next) {
        for (int retry = 0;; retry++) {
            HttpResponse response = next.clone().processSync();
            if (response.getStatusCode() != 400 || retry >= maxRetries) {
                return response;
            }

            HttpResponse buffered = response.buffer();
            if (!buffered.getBodyAsBinaryData().toString().contains(DEPLOYMENT_NOT_FOUND)) {
                return buffered;
            }

            logRetry(retry);
            buffered.close();
            try {
                Thread.sleep(delay.toMillis());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw LOGGER.logExceptionAsError(new IllegalStateException(e));
            }
        }
    }

    private void logRetry(int retry) {
        LOGGER.atInfo()
            .addKeyValue("retry", retry + 1)
            .addKeyValue("maxRetries", maxRetries)
            .log("Model deployment not visible to Content Understanding yet; retrying after propagation delay.");
    }
}
