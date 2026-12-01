// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.blob.specialized;

import com.azure.core.http.HttpClient;
import com.azure.core.http.HttpHeaderName;
import com.azure.core.http.HttpHeaders;
import com.azure.core.http.HttpRequest;
import com.azure.core.test.http.MockHttpResponse;
import com.azure.core.util.Context;
import com.azure.core.util.DateTimeRfc1123;
import com.azure.storage.blob.BlobServiceVersion;
import com.azure.storage.blob.options.BlobUploadFromUrlOptions;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Put Blob From URL takes the destination blob's metadata in x-ms-meta-* headers, as Put Blob does; the metadata
 * named in {@link BlobUploadFromUrlOptions} is sent in them.
 */
public class BlockBlobUploadFromUrlMetadataTests {
    private static final String SOURCE_URL = "https://source.blob.core.windows.net/container/source?sig=signature";

    @Test
    public void uploadFromUrlSendsMetadata() {
        AtomicReference<HttpRequest> sent = new AtomicReference<>();
        BlobUploadFromUrlOptions options = new BlobUploadFromUrlOptions(SOURCE_URL).setMetadata(metadata());

        assertEquals(metadata(), options.getMetadata());
        blockBlobClient(sent).uploadFromUrlWithResponse(options, null, Context.NONE);

        assertMetadataSent(sent.get());
    }

    @Test
    public void uploadFromUrlSendsMetadataAsync() {
        AtomicReference<HttpRequest> sent = new AtomicReference<>();
        BlobUploadFromUrlOptions options = new BlobUploadFromUrlOptions(SOURCE_URL).setMetadata(metadata());

        StepVerifier.create(blockBlobAsyncClient(sent).uploadFromUrlWithResponse(options))
            .expectNextCount(1)
            .verifyComplete();

        assertMetadataSent(sent.get());
    }

    @Test
    public void uploadFromUrlWithoutMetadataSendsNone() {
        AtomicReference<HttpRequest> sent = new AtomicReference<>();
        BlobUploadFromUrlOptions options = new BlobUploadFromUrlOptions(SOURCE_URL);

        assertNull(options.getMetadata());
        blockBlobClient(sent).uploadFromUrlWithResponse(options, null, Context.NONE);

        sent.get()
            .getHeaders()
            .forEach(header -> assertFalse(header.getName().toLowerCase().startsWith("x-ms-meta-"), header.getName()));
    }

    private static Map<String, String> metadata() {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("color", "blue");
        metadata.put("size", "large");
        return metadata;
    }

    private static void assertMetadataSent(HttpRequest request) {
        assertEquals("PUT", request.getHttpMethod().toString());
        assertEquals(SOURCE_URL, request.getHeaders().getValue(HttpHeaderName.fromString("x-ms-copy-source")));
        assertEquals("blue", request.getHeaders().getValue(HttpHeaderName.fromString("x-ms-meta-color")));
        assertEquals("large", request.getHeaders().getValue(HttpHeaderName.fromString("x-ms-meta-size")));
    }

    /** Answers every request as Put Blob From URL does, keeping the request to be inspected. */
    private static HttpClient httpClient(AtomicReference<HttpRequest> sent) {
        return request -> {
            sent.set(request);
            HttpHeaders headers = new HttpHeaders().set(HttpHeaderName.ETAG, "\"0x8DABC\"")
                .set(HttpHeaderName.LAST_MODIFIED,
                    new DateTimeRfc1123(OffsetDateTime.of(2026, 1, 2, 3, 4, 5, 0, ZoneOffset.UTC)).toString())
                .set(HttpHeaderName.fromString("x-ms-request-server-encrypted"), "true")
                .set(HttpHeaderName.fromString("x-ms-version"), BlobServiceVersion.getLatest().getVersion())
                .set(HttpHeaderName.CONTENT_LENGTH, "0");
            return Mono.just(new MockHttpResponse(request, 201, headers));
        };
    }

    private static BlockBlobClient blockBlobClient(AtomicReference<HttpRequest> sent) {
        return new SpecializedBlobClientBuilder().endpoint("https://account.blob.core.windows.net/container/blob")
            .httpClient(httpClient(sent))
            .buildBlockBlobClient();
    }

    private static BlockBlobAsyncClient blockBlobAsyncClient(AtomicReference<HttpRequest> sent) {
        return new SpecializedBlobClientBuilder().endpoint("https://account.blob.core.windows.net/container/blob")
            .httpClient(httpClient(sent))
            .buildBlockBlobAsyncClient();
    }
}
