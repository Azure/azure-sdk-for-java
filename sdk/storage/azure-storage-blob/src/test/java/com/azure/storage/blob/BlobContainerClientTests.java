// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.blob;

import com.azure.core.http.HttpHeaderName;
import com.azure.core.http.HttpHeaders;
import com.azure.core.http.HttpPipeline;
import com.azure.core.http.HttpPipelineBuilder;
import com.azure.core.test.http.MockHttpResponse;
import com.azure.core.test.utils.MockTokenCredential;
import com.azure.core.http.rest.PagedResponse;
import com.azure.core.util.BinaryData;
import com.azure.storage.blob.implementation.models.BlobListArrowParseException;
import com.azure.storage.blob.models.BlobItem;
import com.azure.storage.blob.models.BlobStorageException;
import com.azure.storage.blob.models.ListBlobsOptions;
import com.azure.storage.blob.models.StorageResponseSerializationFormat;
import com.azure.storage.common.implementation.Constants;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class BlobContainerClientTests {
    private AtomicReference<String> acceptHeader;
    private BlobContainerClient client;

    @BeforeEach
    public void setup() {
        acceptHeader = new AtomicReference<>();
        HttpPipeline pipeline = new HttpPipelineBuilder().httpClient(request -> {
            acceptHeader.set(request.getHeaders().getValue(HttpHeaderName.ACCEPT));
            // Fail after capturing the request so the test doesn't need a format-specific response body.
            return Mono.just(new MockHttpResponse(request, 500));
        }).build();
        client = new BlobContainerClientBuilder().endpoint("https://account.blob.core.windows.net/container")
            .credential(new MockTokenCredential())
            .pipeline(pipeline)
            .buildClient();
    }

    @ParameterizedTest
    @MethodSource("serializationFormatSupplier")
    public void listBlobsUsesResolvedSerializationFormat(ListBlobsOptions options, String expectedAcceptHeader) {
        sendRequest(() -> client.listBlobs(options, null).iterableByPage(1).iterator().hasNext());
        assertEquals(expectedAcceptHeader, acceptHeader.get());
    }

    @ParameterizedTest
    @MethodSource("serializationFormatSupplier")
    public void listBlobsByHierarchyUsesResolvedSerializationFormat(ListBlobsOptions options,
        String expectedAcceptHeader) {
        sendRequest(() -> client.listBlobsByHierarchy("/", options, null).iterableByPage(1).iterator().hasNext());
        assertEquals(expectedAcceptHeader, acceptHeader.get());
    }

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    public void syncListingDecodesArrowAndClosesStream(boolean hierarchy) throws IOException {
        byte[] bytes = arrowFixture();
        AtomicBoolean closed = new AtomicBoolean();
        BlobContainerClient sync
            = responseClient(bytes, Constants.ContentTypeConstants.APPLICATION_VND_APACHE_ARROW_STREAM,
                String.valueOf(bytes.length), closed).buildClient();
        PagedResponse<BlobItem> page = hierarchy
            ? sync.listBlobsByHierarchy("/").iterableByPage().iterator().next()
            : sync.listBlobs().iterableByPage().iterator().next();
        assertListing(page, 2);
        assertTrue(closed.get());
    }

    @ParameterizedTest
    @MethodSource("asyncArrowContentLengthSupplier")
    public void asyncListingDecodesArrow(boolean hierarchy, String contentLength) throws IOException {
        byte[] bytes = arrowFixture();
        AtomicBoolean streamed = new AtomicBoolean();
        // Content-Length is only a buffer-size hint, so inaccurate or unusable values must not truncate the body.
        BlobContainerAsyncClient async
            = responseClient(bytes, Constants.ContentTypeConstants.APPLICATION_VND_APACHE_ARROW_STREAM,
                contentLength == null ? null : contentLength.replace("{length}", String.valueOf(bytes.length)),
                new AtomicBoolean(), streamed).buildAsyncClient();
        StepVerifier.create((hierarchy ? async.listBlobsByHierarchy("/") : async.listBlobs()).byPage().next())
            .assertNext(page -> assertListing(page, 2))
            .verifyComplete();
        assertTrue(streamed.get());
    }

    private static Stream<Arguments> asyncArrowContentLengthSupplier() {
        return Stream.of(false, true)
            .flatMap(hierarchy -> Stream.of("{length}", "1", "0", null, "not-a-number", "-1", "9999999999")
                .map(contentLength -> Arguments.of(hierarchy, contentLength)));
    }

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    public void syncListingPreservesXmlFallback(boolean hierarchy) {
        byte[] bytes = xmlFixture();
        AtomicBoolean closed = new AtomicBoolean();
        BlobContainerClient sync
            = responseClient(bytes, "application/xml", String.valueOf(bytes.length), closed).buildClient();
        PagedResponse<BlobItem> page = hierarchy
            ? sync.listBlobsByHierarchy("/").iterableByPage().iterator().next()
            : sync.listBlobs().iterableByPage().iterator().next();
        assertListing(page, hierarchy ? 2 : 1);
        assertTrue(closed.get());
    }

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    public void asyncListingPreservesXmlFallback(boolean hierarchy) {
        byte[] bytes = xmlFixture();
        BlobContainerAsyncClient async
            = responseClient(bytes, "application/xml", String.valueOf(bytes.length), new AtomicBoolean())
                .buildAsyncClient();
        StepVerifier.create((hierarchy ? async.listBlobsByHierarchy("/") : async.listBlobs()).byPage().next())
            .assertNext(page -> assertListing(page, hierarchy ? 2 : 1))
            .verifyComplete();
    }

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    public void syncListingClosesStreamOnArrowFailure(boolean hierarchy) {
        AtomicBoolean closed = new AtomicBoolean();
        BlobContainerClient sync = responseClient(new byte[0],
            Constants.ContentTypeConstants.APPLICATION_VND_APACHE_ARROW_STREAM, "0", closed).buildClient();
        BlobListArrowParseException error = assertThrows(BlobListArrowParseException.class,
            () -> (hierarchy ? sync.listBlobsByHierarchy("/") : sync.listBlobs()).iterableByPage().iterator().next());
        assertEquals("ListBlobs Arrow parse failure: stream contained no schema.", error.getMessage());
        assertTrue(closed.get());
    }

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    public void asyncListingRejectsEmptyArrowBody(boolean hierarchy) {
        BlobContainerAsyncClient async
            = responseClient(new byte[0], Constants.ContentTypeConstants.APPLICATION_VND_APACHE_ARROW_STREAM, "0",
                new AtomicBoolean()).buildAsyncClient();
        StepVerifier.create((hierarchy ? async.listBlobsByHierarchy("/") : async.listBlobs()).byPage().next())
            .verifyErrorSatisfies(error -> {
                assertTrue(error instanceof BlobListArrowParseException);
                assertEquals("ListBlobs Arrow parse failure: stream contained no schema.", error.getMessage());
            });
    }

    private static void assertListing(PagedResponse<BlobItem> page, int count) {
        assertEquals("nextPage", page.getContinuationToken());
        assertEquals(count, page.getValue().size());
        assertEquals("blob1", page.getValue().get(0).getName());
        assertEquals(7L, page.getValue().get(0).getProperties().getContentLength());
        if (count == 2) {
            assertEquals("dir/", page.getValue().get(1).getName());
            assertTrue(page.getValue().get(1).isPrefix());
        }
    }

    private static byte[] arrowFixture() throws IOException {
        try (InputStream resource
            = BlobContainerClientTests.class.getResourceAsStream("/arrow/representative.arrow.base64")) {
            assertNotNull(resource);
            return Base64.getDecoder().decode(BinaryData.fromStream(resource).toBytes());
        }
    }

    private static byte[] xmlFixture() {
        return ("<EnumerationResults><Blobs><Blob><Name>blob1</Name><Properties>"
            + "<Content-Length>7</Content-Length><BlobType>BlockBlob</BlobType></Properties></Blob>"
            + "<BlobPrefix><Name>dir/</Name></BlobPrefix></Blobs><NextMarker>nextPage</NextMarker></EnumerationResults>")
                .getBytes(StandardCharsets.UTF_8);
    }

    private static BlobContainerClientBuilder responseClient(byte[] bytes, String contentType, String contentLength,
        AtomicBoolean closed) {
        return responseClient(bytes, contentType, contentLength, closed, new AtomicBoolean());
    }

    private static BlobContainerClientBuilder responseClient(byte[] bytes, String contentType, String contentLength,
        AtomicBoolean closed, AtomicBoolean streamed) {
        HttpHeaders headers = new HttpHeaders().set(HttpHeaderName.CONTENT_TYPE, contentType);
        if (contentLength != null) {
            headers.set(HttpHeaderName.CONTENT_LENGTH, contentLength);
        }
        HttpPipeline pipeline = new HttpPipelineBuilder()
            .httpClient(request -> Mono.just(new MockHttpResponse(request, 200, headers, bytes) {
                @Override
                public InputStream getBodyAsInputStreamSync() {
                    return new ByteArrayInputStream(bytes) {
                        @Override
                        public void close() {
                            closed.set(true);
                        }
                    };
                }

                @Override
                public Mono<InputStream> getBodyAsInputStream() {
                    return Mono.just(getBodyAsInputStreamSync());
                }

                @Override
                public Flux<ByteBuffer> getBody() {
                    // Emit the body in several chunks so async listing must collect a multi-chunk stream.
                    int third = bytes.length / 3;
                    return Flux
                        .just(ByteBuffer.wrap(bytes, 0, third), ByteBuffer.wrap(bytes, third, third),
                            ByteBuffer.wrap(bytes, 2 * third, bytes.length - 2 * third))
                        .doOnComplete(() -> streamed.set(true));
                }
            }))
            .build();
        return new BlobContainerClientBuilder().endpoint("https://account.blob.core.windows.net/container")
            .pipeline(pipeline);
    }

    private static void sendRequest(Supplier<?> request) {
        try {
            request.get();
        } catch (BlobStorageException exception) {
            if (exception.getStatusCode() != 500) {
                throw exception;
            }
        }
    }

    private static Stream<Arguments> serializationFormatSupplier() {
        String arrowAcceptHeader
            = Constants.ContentTypeConstants.APPLICATION_VND_APACHE_ARROW_STREAM + ",application/xml";
        return Stream.of(Arguments.of(null, arrowAcceptHeader), Arguments.of(new ListBlobsOptions(), arrowAcceptHeader),
            Arguments.of(
                new ListBlobsOptions().setStorageResponseSerializationFormat(StorageResponseSerializationFormat.AUTO),
                arrowAcceptHeader),
            Arguments.of(
                new ListBlobsOptions().setStorageResponseSerializationFormat(StorageResponseSerializationFormat.ARROW),
                arrowAcceptHeader),
            Arguments.of(
                new ListBlobsOptions().setStorageResponseSerializationFormat(StorageResponseSerializationFormat.XML),
                "application/xml"));
    }
}
