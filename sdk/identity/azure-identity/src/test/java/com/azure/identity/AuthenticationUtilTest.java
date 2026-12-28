// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.identity;

import com.azure.core.credential.AccessToken;
import com.azure.core.credential.TokenCredential;
import com.azure.core.http.HttpClient;
import com.azure.core.http.HttpMethod;
import com.azure.core.http.HttpRequest;
import com.azure.core.http.HttpResponse;
import com.azure.core.test.http.MockHttpResponse;
import com.azure.core.test.utils.MockTokenCredential;
import com.azure.core.util.Context;

import reactor.core.publisher.Mono;

import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.time.OffsetDateTime;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import static com.azure.identity.AuthenticationUtil.getBearerTokenSupplier;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

public class AuthenticationUtilTest {

    @Test
    public void testGetBearerTokenSupplier() {
        HttpClient mockHttpClient = new HttpClient() {

            @Override
            public HttpResponse sendSync(HttpRequest httpRequest, Context context) {
                return new MockHttpResponse(httpRequest, 200);
            }

            @Override
            public Mono<HttpResponse> send(HttpRequest httpRequest) {
                return Mono.just(new MockHttpResponse(httpRequest, 200));
            }
        };

        MockTokenCredential credential = new MockTokenCredential();
        Supplier<String> supplier = getBearerTokenSupplier(credential, mockHttpClient, "scope");
        assertEquals("mockToken", supplier.get());
    }

    @Test
    public void noOpHttpClientReturnsResponseWithoutNetworkIo() {
        // Uses a host that can't be resolved, so the request fails if it's ever sent over the network.
        HttpRequest request = new HttpRequest(HttpMethod.GET, "https://unresolvable.invalid");

        try (HttpResponse response = AuthenticationUtil.NoOpHttpClient.INSTANCE.sendSync(request, Context.NONE)) {
            assertEquals(200, response.getStatusCode());
            assertSame(request, response.getRequest());
        }

        HttpResponse asyncResponse = AuthenticationUtil.NoOpHttpClient.INSTANCE.send(request).block();
        assertEquals(200, asyncResponse.getStatusCode());
        assertSame(request, asyncResponse.getRequest());
    }

    @Test
    public void publicGetBearerTokenSupplierReturnsCachedToken() {
        AtomicInteger tokenRequests = new AtomicInteger();
        TokenCredential credential = request -> {
            tokenRequests.incrementAndGet();
            return Mono.just(new AccessToken("token", OffsetDateTime.now().plusHours(1)));
        };

        Supplier<String> supplier;
        try (MockedStatic<HttpClient> httpClient = Mockito.mockStatic(HttpClient.class)) {
            supplier = AuthenticationUtil.getBearerTokenSupplier(credential, "scope");

            assertEquals("token", supplier.get());
            assertEquals("token", supplier.get());

            // The default HttpClient would send the placeholder request over the network.
            httpClient.verifyNoInteractions();
        }
        assertEquals(1, tokenRequests.get());
    }
}
