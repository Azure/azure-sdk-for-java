// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.security.keyvault.keys;

import com.azure.core.credential.AccessToken;
import com.azure.core.credential.TokenCredential;
import com.azure.core.credential.TokenRequestContext;
import com.azure.core.exception.ResourceModifiedException;
import com.azure.core.http.HttpClient;
import com.azure.core.http.HttpHeaderName;
import com.azure.core.http.HttpPipelineCallContext;
import com.azure.core.http.HttpPipelineNextPolicy;
import com.azure.core.http.HttpPipelinePosition;
import com.azure.core.http.HttpResponse;
import com.azure.core.http.policy.HttpPipelinePolicy;
import com.azure.core.test.TestMode;
import com.azure.core.test.http.AssertingHttpClientBuilder;
import com.azure.security.keyvault.keys.models.KeyVaultKey;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;
import reactor.util.retry.Retry;
import reactor.util.retry.RetryBackoffSpec;

import java.net.HttpURLConnection;
import java.time.Duration;
import java.time.OffsetDateTime;

/**
 * Common test utilities.
 */
public final class TestUtils {
    private static final HttpHeaderName CUSTOM_HEADER = HttpHeaderName.fromString("Custom-Header");

    /**
     * Private constructor so this class cannot be instantiated.
     */
    private TestUtils() {
    }

    static KeyVaultKey restoreAfterPurge(KeyClient client, byte[] backup, TestMode mode) {
        return Mono.fromCallable(() -> client.restoreKeyBackup(backup))
            .retryWhen(restoreAfterPurgeRetry(mode).scheduler(Schedulers.boundedElastic()))
            .block();
    }

    static Mono<KeyVaultKey> restoreAfterPurge(KeyAsyncClient client, byte[] backup, TestMode mode) {
        return Mono.defer(() -> client.restoreKeyBackup(backup)).retryWhen(restoreAfterPurgeRetry(mode));
    }

    private static RetryBackoffSpec restoreAfterPurgeRetry(TestMode mode) {
        // A purged key may stop appearing in deleted-key reads before restore can reuse its name.
        Duration delay = mode == TestMode.PLAYBACK ? Duration.ZERO : Duration.ofSeconds(20);
        return Retry.fixedDelay(6, delay).filter(error -> {
            if (!(error instanceof ResourceModifiedException)) {
                return false;
            }
            HttpResponse response = ((ResourceModifiedException) error).getResponse();
            return response != null
                && response.getStatusCode() == HttpURLConnection.HTTP_CONFLICT
                && error.getMessage() != null
                && error.getMessage().contains("name is already in use");
        }).onRetryExhaustedThrow((retry, signal) -> signal.failure());
    }

    public static class PerCallPolicy implements HttpPipelinePolicy {
        @Override
        public Mono<HttpResponse> process(HttpPipelineCallContext context, HttpPipelineNextPolicy next) {
            context.getHttpRequest().setHeader(CUSTOM_HEADER, "Some Value");

            return next.process();
        }

        @Override
        public HttpPipelinePosition getPipelinePosition() {
            return HttpPipelinePosition.PER_CALL;
        }
    }

    public static class PerRetryPolicy implements HttpPipelinePolicy {
        @Override
        public Mono<HttpResponse> process(HttpPipelineCallContext context, HttpPipelineNextPolicy next) {
            context.getHttpRequest().setHeader(CUSTOM_HEADER, "Some Value");

            return next.process();
        }
    }

    public static class TestCredential implements TokenCredential {
        @Override
        public Mono<AccessToken> getToken(TokenRequestContext request) {
            return Mono.just(new AccessToken("TestAccessToken", OffsetDateTime.now().plusHours(1)));
        }
    }

    public static HttpClient buildSyncAssertingClient(HttpClient httpClient) {
        return new AssertingHttpClientBuilder(httpClient).assertSync().build();
    }

    public static HttpClient buildAsyncAssertingClient(HttpClient httpClient) {
        return new AssertingHttpClientBuilder(httpClient).assertAsync().build();
    }
}
