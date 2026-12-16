// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.compute.batch.models;

import com.azure.core.http.HttpHeaderName;
import com.azure.core.http.HttpHeaders;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class BatchFilePropertiesTests {
    @ParameterizedTest
    @ValueSource(longs = { 0, 7, 1024, 2147483648L, Long.MAX_VALUE })
    public void contentLengthInBytesReadsHeader(long length) {
        HttpHeaders headers = new HttpHeaders().set(HttpHeaderName.CONTENT_LENGTH, Long.toString(length));

        assertEquals(length, BatchFileProperties.fromHeaders(headers).getContentLengthInBytes());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = { "invalid", "9223372036854775808" })
    public void contentLengthInBytesPreservesInvalidHeaderBehavior(String value) {
        HttpHeaders headers = new HttpHeaders();
        if (value != null) {
            headers.set(HttpHeaderName.CONTENT_LENGTH, value);
        }

        assertEquals(0, BatchFileProperties.fromHeaders(headers).getContentLengthInBytes());
    }
}
