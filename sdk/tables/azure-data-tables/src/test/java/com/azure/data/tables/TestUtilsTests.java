// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.data.tables;

import com.azure.core.test.http.MockHttpResponse;
import com.azure.data.tables.models.TableServiceError;
import com.azure.data.tables.models.TableServiceException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import reactor.core.publisher.Mono;

import java.net.MalformedURLException;
import java.time.Duration;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TestUtilsTests {
    @ParameterizedTest
    @ValueSource(strings = { "ResourceNotFound", "EntityNotFound" })
    void waitForStorageTableEntityAccessRetriesAuthorizationMismatchUntilEntityIsNotFound(String errorCode)
        throws MalformedURLException {
        TableServiceException authorizationMismatch
            = createTableServiceException(403, "AuthorizationPermissionMismatch");
        TableServiceException entityNotFound = createTableServiceException(404, errorCode);
        AtomicInteger attempts = new AtomicInteger();

        TestUtils.waitForStorageTableEntityAccess(
            timeout -> attempts.getAndIncrement() < 2 ? Mono.error(authorizationMismatch) : Mono.error(entityNotFound),
            Duration.ofSeconds(1), Duration.ZERO);

        assertEquals(3, attempts.get());
    }

    @Test
    void waitForStorageTableEntityAccessDoesNotTreatMissingTableAsReady() throws MalformedURLException {
        TableServiceException tableNotFound = createTableServiceException(404, "TableNotFound");
        AtomicInteger attempts = new AtomicInteger();

        assertThrows(TableServiceException.class, () -> TestUtils.waitForStorageTableEntityAccess(timeout -> {
            attempts.incrementAndGet();
            return Mono.error(tableNotFound);
        }, Duration.ofSeconds(1), Duration.ZERO));

        assertEquals(1, attempts.get());
    }

    @Test
    void waitForStorageTableEntityAccessDoesNotRetryOtherErrors() throws MalformedURLException {
        TableServiceException forbidden = createTableServiceException(403, "Forbidden");
        AtomicInteger attempts = new AtomicInteger();

        assertThrows(TableServiceException.class, () -> TestUtils.waitForStorageTableEntityAccess(timeout -> {
            attempts.incrementAndGet();
            return Mono.error(forbidden);
        }, Duration.ofSeconds(1), Duration.ZERO));

        assertEquals(1, attempts.get());
    }

    @Test
    void waitForStorageTableEntityAccessPreservesLastAuthorizationErrorOnTimeout() throws MalformedURLException {
        TableServiceException authorizationMismatch
            = createTableServiceException(403, "AuthorizationPermissionMismatch");

        IllegalStateException exception = assertThrows(IllegalStateException.class,
            () -> TestUtils.waitForStorageTableEntityAccess(timeout -> Mono.error(authorizationMismatch),
                Duration.ofMillis(100), Duration.ofSeconds(1)));

        assertSame(authorizationMismatch, exception.getCause());
    }

    @Test
    void waitForStorageTableEntityAccessTreatsSubMillisecondRemainderAsExpired() {
        AtomicInteger attempts = new AtomicInteger();

        IllegalStateException exception
            = assertThrows(IllegalStateException.class, () -> TestUtils.waitForStorageTableEntityAccess(timeout -> {
                attempts.incrementAndGet();
                return Mono.empty();
            }, Duration.ofNanos(TimeUnit.MILLISECONDS.toNanos(1) - 1), Duration.ZERO));

        assertEquals(0, attempts.get());
        assertEquals("Timed out waiting for Storage Table entity access.", exception.getMessage());
    }

    private static TableServiceException createTableServiceException(int statusCode, String errorCode)
        throws MalformedURLException {
        return new TableServiceException(errorCode,
            new MockHttpResponse(TestUtils.request("https://example.com"), statusCode),
            new TableServiceError(errorCode, "Test service error."));
    }
}
