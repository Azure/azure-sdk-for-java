// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.identity;

import com.azure.core.credential.AccessToken;
import com.azure.core.credential.TokenRequestContext;
import com.azure.core.exception.ClientAuthenticationException;
import com.azure.core.http.HttpClient;
import com.azure.core.http.HttpHeaderName;
import com.azure.core.http.HttpHeaders;
import com.azure.core.http.HttpMethod;
import com.azure.core.http.HttpRequest;
import com.azure.core.http.HttpResponse;
import com.azure.core.test.http.MockHttpResponse;
import com.azure.core.test.utils.TestConfigurationSource;
import com.azure.core.util.Context;
import com.azure.identity.util.TestUtils;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class AzurePipelinesCredentialOidcFailureTest {
    private static final String CLIENT_ID = "00000000-0000-0000-0000-000000000002";
    private static final String TENANT_ID = "contoso.onmicrosoft.com";
    private static final String SCOPE = "https://management.azure.com/.default";
    private static final String OIDC_HOST = "pipelines-oidc.test";
    private static final String SYSTEM_ACCESS_TOKEN = "system-access-token-sentinel";
    private static final String ASSERTION = "eyJhbGciOiJSUzI1NiJ9.eyJleHAiOjQxMDI0NDQ4MDB9.signature";
    private static final Duration TIMEOUT = Duration.ofSeconds(20);

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    public void retriesAsyncAuthenticationAfterOidcFailure(boolean caeEnabled) {
        FakeHttpClient http = new FakeHttpClient();
        http.oidcStatus = 401;
        AzurePipelinesCredential credential = createCredential(http);
        TokenRequestContext request = new TokenRequestContext().addScopes(SCOPE).setCaeEnabled(caeEnabled);
        Mono<AccessToken> token = credential.getToken(request);
        StepVerifier.create(token).expectError(ClientAuthenticationException.class).verify(TIMEOUT);
        int failedRequests = http.oidcRequests.get();
        assertTrue(failedRequests > 0);
        assertEquals(0, http.tokenRequests.get());

        http.oidcStatus = 200;
        StepVerifier.create(token)
            .assertNext(value -> assertEquals("access-token-1", value.getToken()))
            .expectComplete()
            .verify(TIMEOUT);
        int successfulRequests = http.oidcRequests.get();
        assertTrue(successfulRequests > failedRequests);
        assertEquals("access-token-1", credential.getToken(request).block(TIMEOUT).getToken());
        assertEquals(successfulRequests, http.oidcRequests.get());
        assertEquals(1, http.tokenRequests.get());
    }

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    public void retriesSyncAuthenticationAfterOidcFailure(boolean caeEnabled) {
        FakeHttpClient http = new FakeHttpClient();
        http.oidcStatus = 401;
        AzurePipelinesCredential credential = createCredential(http);
        TokenRequestContext request = new TokenRequestContext().addScopes(SCOPE).setCaeEnabled(caeEnabled);
        RuntimeException error = assertThrows(RuntimeException.class, () -> credential.getTokenSync(request));
        assertInstanceOf(ClientAuthenticationException.class, error.getCause());
        int failedRequests = http.oidcRequests.get();
        assertTrue(failedRequests > 0);
        assertEquals(0, http.tokenRequests.get());

        http.oidcStatus = 200;
        assertEquals("access-token-1", credential.getTokenSync(request).getToken());
        int successfulRequests = http.oidcRequests.get();
        assertTrue(successfulRequests > failedRequests);
        assertEquals("access-token-1", credential.getTokenSync(request).getToken());
        assertEquals(successfulRequests, http.oidcRequests.get());
        assertEquals(1, http.tokenRequests.get());
    }

    private static AzurePipelinesCredential createCredential(FakeHttpClient http) {
        return new AzurePipelinesCredentialBuilder().clientId(CLIENT_ID)
            .tenantId(TENANT_ID)
            .serviceConnectionId("service-connection-id")
            .systemAccessToken(SYSTEM_ACCESS_TOKEN)
            .configuration(TestUtils.createTestConfiguration(
                new TestConfigurationSource().put("SYSTEM_OIDCREQUESTURI", "https://" + OIDC_HOST + "/oidctoken")))
            .httpClient(http)
            .disableInstanceDiscovery()
            .build();
    }

    private static final class FakeHttpClient implements HttpClient {
        private final AtomicInteger oidcRequests = new AtomicInteger();
        private final AtomicInteger tokenRequests = new AtomicInteger();
        private volatile int oidcStatus = 200;

        @Override
        public Mono<HttpResponse> send(HttpRequest request) {
            return Mono.fromSupplier(() -> sendSync(request, Context.NONE));
        }

        @Override
        public HttpResponse sendSync(HttpRequest request, Context context) {
            if (OIDC_HOST.equals(request.getUrl().getHost())) {
                oidcRequests.incrementAndGet();
                assertEquals(HttpMethod.POST, request.getHttpMethod());
                assertEquals("Bearer " + SYSTEM_ACCESS_TOKEN,
                    request.getHeaders().getValue(HttpHeaderName.AUTHORIZATION));
                return oidcStatus == 200
                    ? response(request, 200, "{\"oidcToken\":\"" + ASSERTION + "\"}")
                    : response(request, oidcStatus, "{\"message\":\"oidc-failure\"}");
            }
            String authority = "https://" + request.getUrl().getAuthority();
            String tenant = request.getUrl().getPath().split("/")[1];
            if (request.getUrl().getPath().contains(".well-known/openid-configuration")) {
                String endpoint = authority + "/" + tenant + "/oauth2/v2.0/";
                return response(request, 200,
                    "{\"token_endpoint\":\"" + endpoint + "token\"," + "\"issuer\":\"" + authority + "/" + tenant
                        + "/v2.0\"," + "\"authorization_endpoint\":\"" + endpoint + "authorize\"}");
            }
            assertTrue(request.getUrl().getPath().endsWith("/token"), "Unexpected request: " + request.getUrl());
            assertEquals(HttpMethod.POST, request.getHttpMethod());
            return response(request, 200,
                "{\"token_type\":\"Bearer\",\"scope\":\"" + SCOPE
                    + "\",\"expires_in\":3600,\"ext_expires_in\":3600,\"access_token\":\"access-token-"
                    + tokenRequests.incrementAndGet() + "\"}");
        }

        private static HttpResponse response(HttpRequest request, int status, String body) {
            return new MockHttpResponse(request, status,
                new HttpHeaders().set(HttpHeaderName.CONTENT_TYPE, "application/json"),
                body.getBytes(StandardCharsets.UTF_8));
        }
    }
}
