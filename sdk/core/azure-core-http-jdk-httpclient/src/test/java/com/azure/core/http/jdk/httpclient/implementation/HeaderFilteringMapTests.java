// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.core.http.jdk.httpclient.implementation;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests which restricted headers {@link HeaderFilteringMap} treats as applied by the client rather than dropped.
 */
public class HeaderFilteringMapTests {
    @ParameterizedTest
    @MethodSource("isAppliedByClientSupplier")
    public void isAppliedByClient(String headerName, String headerValue, long bodyLength, boolean expectContinue,
        boolean expected) {
        assertEquals(expected,
            HeaderFilteringMap.isAppliedByClient(headerName, headerValue, bodyLength, expectContinue));
    }

    private static Stream<Arguments> isAppliedByClientSupplier() {
        return Stream.of(
            // Content-Length is only honored when it matches the body that is sent.
            Arguments.of("content-length", "2", 2L, false, true), Arguments.of("content-length", "0", 0L, false, true),
            Arguments.of("content-length", "12", 0L, false, false),
            Arguments.of("content-length", "abc", 3L, false, false),

            // Expect is only honored when the request enables 100-continue handling.
            Arguments.of("expect", "100-continue", 2L, true, true),
            Arguments.of("expect", " 100-Continue , 100-continue", 2L, true, true),
            Arguments.of("expect", "100-continue", 0L, false, false),
            Arguments.of("expect", "100-continue, foo", 2L, true, false), Arguments.of("expect", null, 2L, true, false),

            Arguments.of("host", "example.org", 0L, false, false),
            Arguments.of("connection", "close", 0L, false, false), Arguments.of("upgrade", "h2c", 0L, false, false));
    }
}
