// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.security.keyvault.keys;

import com.azure.core.exception.HttpResponseException;
import com.azure.core.http.HttpHeaderName;
import com.azure.core.http.HttpHeaders;
import com.azure.core.http.HttpMethod;
import com.azure.core.test.TestMode;
import com.azure.core.test.http.MockHttpResponse;
import com.azure.security.keyvault.keys.models.KeyVaultKey;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RestoreAfterPurgeTest {
    private static final String VAULT = "https://example.vault.azure.net";
    private static final String NAME_IN_USE = "The key name is already in use.";

    @ParameterizedTest
    @ValueSource(booleans = { true, false })
    void retriesNameConflictUntilRestoreSucceeds(boolean async) {
        AtomicInteger attempts = new AtomicInteger();
        KeyClientBuilder builder = mockRestore(attempts, 2, 409, NAME_IN_USE);
        assertEquals("restored", restore(builder, async).getName());
        assertEquals(3, attempts.get());
    }

    @ParameterizedTest
    @CsvSource({
        "409, The key name is already in use., 7",
        "409, Unrelated conflict, 1",
        "403, The key name is already in use., 1",
        "400, Invalid backup, 1" })
    void propagatesRestoreErrors(int status, String message, int expectedAttempts) {
        for (boolean async : new boolean[] { true, false }) {
            AtomicInteger attempts = new AtomicInteger();
            KeyClientBuilder builder = mockRestore(attempts, Integer.MAX_VALUE, status, message);
            HttpResponseException error = assertThrows(HttpResponseException.class, () -> restore(builder, async));
            assertEquals(status, error.getResponse().getStatusCode());
            assertEquals(expectedAttempts, attempts.get());
        }
    }

    private static KeyVaultKey restore(KeyClientBuilder builder, boolean async) {
        byte[] backup = { 1 };
        return async
            ? TestUtils.restoreAfterPurge(builder.buildAsyncClient(), backup, TestMode.PLAYBACK).block()
            : TestUtils.restoreAfterPurge(builder.buildClient(), backup, TestMode.PLAYBACK);
    }

    private static KeyClientBuilder mockRestore(AtomicInteger attempts, int failures, int status, String message) {
        return new KeyClientBuilder().vaultUrl(VAULT).credential(new TestUtils.TestCredential()).httpClient(request -> {
            assertEquals(HttpMethod.POST, request.getHttpMethod());
            assertEquals("/keys/restore", request.getUrl().getPath());
            boolean fail = attempts.incrementAndGet() <= failures;
            String body = fail
                ? "{\"error\":{\"message\":\"" + message + "\"}}"
                : "{\"key\":{\"kid\":\"" + VAULT + "/keys/restored/v1\",\"kty\":\"RSA\"},\"attributes\":{}}";
            return Mono.just(new MockHttpResponse(request, fail ? status : 200,
                new HttpHeaders().set(HttpHeaderName.CONTENT_TYPE, "application/json"),
                body.getBytes(StandardCharsets.UTF_8)));
        });
    }
}
