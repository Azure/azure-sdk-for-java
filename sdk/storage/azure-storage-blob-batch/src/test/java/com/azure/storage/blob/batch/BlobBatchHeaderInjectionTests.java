// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.blob.batch;

import com.azure.core.http.HttpHeaderName;
import com.azure.core.http.HttpMethod;
import com.azure.core.http.HttpRequest;
import com.azure.core.test.annotation.DoNotRecord;
import com.azure.core.util.UrlBuilder;
import com.azure.storage.blob.BlobServiceClientBuilder;
import com.azure.storage.blob.batch.options.BlobBatchSetBlobAccessTierOptions;
import com.azure.storage.blob.models.AccessTier;
import com.azure.storage.blob.models.BlobRequestConditions;
import com.azure.storage.common.StorageSharedKeyCredential;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.net.MalformedURLException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collection;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Regression tests for Blob Batch inner-request CRLF injection.
 *
 * <p>Inner request header names and values are serialized into the multipart batch body. Carriage return / line feed
 * characters must be rejected on both the name and value so an attacker cannot terminate the intended header and inject
 * a second Azure Storage operation-control header (such as {@code x-ms-delete-snapshots}).</p>
 *
 * <p>The header-<em>value</em> boundary is reachable through the public
 * {@link BlobRequestConditions#setTagsConditions(String)} API. The header-<em>name</em> boundary is reachable by any
 * pipeline policy that calls {@code HttpRequest#setHeader} with an arbitrary name, so it is exercised directly against
 * the serializer.</p>
 *
 * <p>The inner request line ({@code METHOD path?query HTTP/1.1}) is written into the same multipart body, so
 * whitespace and control characters in the path or query supplied through the blob URL overloads must also be rejected,
 * both when the operation is added and when the batch body is serialized.</p>
 */
public class BlobBatchHeaderInjectionTests extends BlobBatchTestBase {

    private static final String BLOB_URL = "https://account.blob.core.windows.net/victim/target";

    private BlobBatchClient batchClient;

    @Override
    public void beforeTest() {
        super.beforeTest();
        if (testContextManager.doNotRecordTest()) {
            // Offline tests only build and validate batch bodies; any request that reaches the HTTP client fails.
            primaryBlobServiceAsyncClient
                = new BlobServiceClientBuilder().endpoint("https://account.blob.core.windows.net")
                    .credential(new StorageSharedKeyCredential("account",
                        Base64.getEncoder().encodeToString("key".getBytes(StandardCharsets.UTF_8))))
                    .httpClient(request -> Mono.error(new IllegalStateException("Unexpected network request")))
                    .buildAsyncClient();
        }
        batchClient = new BlobBatchClientBuilder(primaryBlobServiceAsyncClient).buildClient();
    }

    private static String serializeBody(BlobBatch batch) {
        // prepareBlobBatchSubmission builds the batch body without sending a network request, so this exercises the
        // serialization path (including inner-header validation) offline.
        return serializeBody(batch.prepareBlobBatchSubmission().block());
    }

    private static String serializeBody(BlobBatchOperationInfo info) {
        StringBuilder sb = new StringBuilder();
        Collection<ByteBuffer> body = info.getBody();
        for (ByteBuffer buffer : body) {
            byte[] bytes = new byte[buffer.remaining()];
            buffer.duplicate().get(bytes);
            sb.append(new String(bytes, StandardCharsets.UTF_8));
        }
        return sb.toString();
    }

    private static int countInjectedDeleteHeaders(String body) {
        int count = 0;
        for (String line : body.split("\r\n")) {
            if ("x-ms-delete-snapshots: include".equalsIgnoreCase(line)) {
                count++;
            }
        }
        return count;
    }

    // --- Header value boundary (reachable via the public setTagsConditions API) ---

    @ParameterizedTest
    @ValueSource(
        strings = {
            "\"owner\" = 'attacker'\r\nx-ms-delete-snapshots: include", // CRLF
            "\"owner\" = 'attacker'\rx-ms-delete-snapshots: include",   // lone CR
            "\"owner\" = 'attacker'\nx-ms-delete-snapshots: include"    // lone LF
        })
    public void lineBreakInTagsConditionIsRejected(String maliciousCondition) {
        BlobBatch batch = batchClient.getBlobBatch();
        // deleteOptions is intentionally null - the application did NOT authorize snapshot deletion.
        batch.deleteBlob("victim", "target", null, new BlobRequestConditions().setTagsConditions(maliciousCondition));

        // The line-break-bearing value must be rejected before it is serialized into the batch body.
        assertThrows(IllegalArgumentException.class, () -> batch.prepareBlobBatchSubmission().block());
    }

    @Test
    public void cleanTagsConditionIsPreserved() {
        BlobBatch batch = batchClient.getBlobBatch();
        batch.deleteBlob("victim", "target", null,
            new BlobRequestConditions().setTagsConditions("\"owner\" = 'owner'"));

        String body = serializeBody(batch);

        assertEquals(0, countInjectedDeleteHeaders(body));
        assertTrue(body.contains("x-ms-if-tags: \"owner\" = 'owner'"),
            "Clean tag condition header should be preserved intact");
    }

    // --- Header name boundary (reachable by any policy that sets an arbitrary header name) ---

    @ParameterizedTest
    @ValueSource(
        strings = {
            "x-ms-inject\r\nx-ms-delete-snapshots", // CRLF
            "x-ms-inject\rx-ms-delete-snapshots",   // lone CR
            "x-ms-inject\nx-ms-delete-snapshots"    // lone LF
        })
    public void lineBreakInHeaderNameIsRejected(String maliciousHeaderName) {
        HttpRequest request = new HttpRequest(HttpMethod.DELETE, BLOB_URL);
        request.setHeader(HttpHeaderName.fromString(maliciousHeaderName), "include");

        BlobBatchOperationInfo info = new BlobBatchOperationInfo();
        assertThrows(IllegalArgumentException.class,
            () -> info.addBatchOperation(new BlobBatchOperationResponse<Void>(202), request));
    }

    @Test
    public void cleanHeaderNameIsPreserved() {
        HttpRequest request = new HttpRequest(HttpMethod.DELETE, BLOB_URL);
        request.setHeader(HttpHeaderName.fromString("x-ms-clean-header"), "clean-value");

        BlobBatchOperationInfo info = new BlobBatchOperationInfo();
        info.addBatchOperation(new BlobBatchOperationResponse<Void>(202), request);

        String body = serializeBody(info);

        assertEquals(0, countInjectedDeleteHeaders(body));
        assertTrue(body.contains("x-ms-clean-header: clean-value"),
            "Clean header name and value should be preserved intact");
    }

    // --- Request line boundary (reachable via the public blob URL overloads) ---

    private static Stream<String> invalidBlobUrls() {
        return Stream.of(BLOB_URL + " HTTP/1.1\r\nx-ms-delete-snapshots: include\r\nx-pad:", // CRLF
            BLOB_URL + "\rx-ms-delete-snapshots: include", // lone CR
            BLOB_URL + "\nx-ms-delete-snapshots: include", // lone LF
            BLOB_URL + " suffix", // space
            BLOB_URL + "\tsuffix", // tab
            BLOB_URL + "\u0000suffix", // NUL
            BLOB_URL + "\u007fsuffix"); // DEL
    }

    @DoNotRecord
    @ParameterizedTest
    @MethodSource("invalidBlobUrls")
    public void invalidCharacterInDeleteBlobUrlIsRejected(String blobUrl) {
        BlobBatch batch = batchClient.getBlobBatch();

        assertThrows(IllegalArgumentException.class, () -> batch.deleteBlob(blobUrl));
        assertThrows(IllegalArgumentException.class, () -> batch.deleteBlob(blobUrl, null, null));
    }

    @DoNotRecord
    @ParameterizedTest
    @MethodSource("invalidBlobUrls")
    public void invalidCharacterInSetTierBlobUrlIsRejected(String blobUrl) {
        BlobBatch batch = batchClient.getBlobBatch();

        assertThrows(IllegalArgumentException.class, () -> batch.setBlobAccessTier(blobUrl, AccessTier.HOT));
        assertThrows(IllegalArgumentException.class,
            () -> batch.setBlobAccessTier(blobUrl, AccessTier.HOT, "lease-id"));
    }

    @DoNotRecord
    @ParameterizedTest
    @ValueSource(
        strings = {
            BLOB_URL + "?snapshot=2020-01-01T00:00:00.0000000Z\r\nx-ms-delete-snapshots: include",
            BLOB_URL + "?versionid=2020-01-01T00:00:00.0000000Z\nx-ms-delete-snapshots: include" })
    public void invalidCharacterInSetTierOptionsIsRejected(String blobUrl) {
        BlobBatch batch = batchClient.getBlobBatch();

        assertThrows(IllegalArgumentException.class,
            () -> batch.setBlobAccessTier(new BlobBatchSetBlobAccessTierOptions(blobUrl, AccessTier.HOT)));
    }

    @DoNotRecord
    @Test
    public void invalidCharacterInDeleteBlobsUrlIsRejected() {
        BlobBatchAsyncClient asyncClient = new BlobBatchClientBuilder(primaryBlobServiceAsyncClient).buildAsyncClient();
        List<String> blobUrls = Arrays.asList(BLOB_URL, BLOB_URL + " HTTP/1.1\r\nx-ms-delete-snapshots: include");

        StepVerifier.create(asyncClient.deleteBlobs(blobUrls, null)).verifyError(IllegalArgumentException.class);
    }

    @DoNotRecord
    @Test
    public void invalidCharacterInSetBlobsAccessTierUrlIsRejected() {
        BlobBatchAsyncClient asyncClient = new BlobBatchClientBuilder(primaryBlobServiceAsyncClient).buildAsyncClient();
        List<String> blobUrls = Arrays.asList(BLOB_URL, BLOB_URL + " HTTP/1.1\r\nx-ms-delete-snapshots: include");

        StepVerifier.create(asyncClient.setBlobsAccessTier(blobUrls, AccessTier.HOT))
            .verifyError(IllegalArgumentException.class);
    }

    @DoNotRecord
    @Test
    public void rejectedBlobUrlDoesNotLockBatchType() {
        BlobBatch batch = batchClient.getBlobBatch();

        assertThrows(IllegalArgumentException.class, () -> batch.deleteBlob(BLOB_URL + "\r\nx-pad: 1"));

        // The rejected delete must not have fixed the batch to the DELETE type.
        batch.setBlobAccessTier(BLOB_URL, AccessTier.HOT);
    }

    @DoNotRecord
    @Test
    public void encodedBlobUrlIsPreserved() {
        BlobBatch batch = batchClient.getBlobBatch();
        batch.deleteBlob("https://account.blob.core.windows.net/victim/my%20blob%0D%0A");

        String body = serializeBody(batch);

        assertEquals(0, countInjectedDeleteHeaders(body));
        assertTrue(body.contains("DELETE /victim/my%20blob%0D%0A HTTP/1.1\r\n"),
            "Percent-encoded request target should be preserved intact");
    }

    @DoNotRecord
    @Test
    public void encodedSetTierOptionsSnapshotIsPreserved() {
        BlobBatch batch = batchClient.getBlobBatch();
        batch.setBlobAccessTier(
            new BlobBatchSetBlobAccessTierOptions(BLOB_URL + "?snapshot=2020-01-01T00:00:00.0000000Z", AccessTier.HOT));

        String body = serializeBody(batch);

        String requestLine = Arrays.stream(body.split("\r\n"))
            .filter(line -> line.startsWith("PUT /victim/target?"))
            .findFirst()
            .orElseThrow(() -> new AssertionError("Missing set tier request line in batch body: " + body));

        assertTrue(requestLine.endsWith(" HTTP/1.1"), "Request line should end with the HTTP version");
        assertTrue(requestLine.contains("snapshot=2020-01-01T00"), "Snapshot query parameter should be preserved");
        assertTrue(requestLine.contains("comp=tier"), "Tier query parameter should be preserved");
    }

    @DoNotRecord
    @ParameterizedTest
    @ValueSource(strings = { "/victim/target HTTP/1.1\r\nx-ms-delete-snapshots: include", "/victim/tar\nget" })
    public void invalidCharacterInRequestTargetIsRejectedAtSerialization(String path) throws MalformedURLException {
        HttpRequest request = new HttpRequest(HttpMethod.DELETE, BLOB_URL);
        UrlBuilder url = UrlBuilder.parse(request.getUrl());
        url.setPath(path);
        request.setUrl(url.toUrl());

        BlobBatchOperationInfo info = new BlobBatchOperationInfo();
        assertThrows(IllegalArgumentException.class,
            () -> info.addBatchOperation(new BlobBatchOperationResponse<Void>(202), request));
    }

    @DoNotRecord
    @Test
    public void prohibitedCharacterInQueryIsRejected() {
        HttpRequest request = new HttpRequest(HttpMethod.DELETE, BLOB_URL + "?snapshot=a\r\nx-ms-inject: b");

        BlobBatchOperationInfo info = new BlobBatchOperationInfo();
        assertThrows(IllegalArgumentException.class,
            () -> info.addBatchOperation(new BlobBatchOperationResponse<Void>(202), request));
    }
}
