// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.blob;

import com.azure.core.http.HttpClient;
import com.azure.core.http.HttpHeaderName;
import com.azure.core.http.HttpHeaders;
import com.azure.core.http.HttpMethod;
import com.azure.core.http.HttpRequest;
import com.azure.core.test.http.MockHttpResponse;
import com.azure.storage.blob.models.AccessTier;
import com.azure.storage.blob.models.BlobDownloadContentResponse;
import com.azure.storage.blob.models.BlobDownloadHeaders;
import com.azure.storage.blob.models.BlobItem;
import com.azure.storage.blob.models.BlobProperties;
import com.azure.storage.blob.models.TierManagedBy;
import com.azure.storage.blob.models.TurboStatus;
import com.azure.storage.common.StorageSharedKeyCredential;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Unit tests verifying that the Turbo access tier and its {@code x-ms-turbo-status} / {@code x-ms-tier-managed-by}
 * response values are wired through get properties, download, list blobs and set tier.
 */
public class TurboAccessTierTests {
    private static final String ENDPOINT = "https://account.blob.core.windows.net";
    private static final String CONTAINER = "container";
    private static final String BLOB = "blob";
    private static final byte[] CONTENT = "hello".getBytes(StandardCharsets.UTF_8);
    private static final StorageSharedKeyCredential CREDENTIAL = new StorageSharedKeyCredential("account",
        Base64.getEncoder().encodeToString("key".getBytes(StandardCharsets.UTF_8)));

    private static final HttpHeaderName X_MS_ACCESS_TIER = HttpHeaderName.fromString("x-ms-access-tier");
    private static final HttpHeaderName X_MS_TURBO_STATUS = HttpHeaderName.fromString("x-ms-turbo-status");
    private static final HttpHeaderName X_MS_TIER_MANAGED_BY = HttpHeaderName.fromString("x-ms-tier-managed-by");

    @Test
    public void getPropertiesExposesTurboHeaders() {
        BlobProperties properties = blobClient(request -> turboResponse(request, null)).getProperties();

        assertEquals(AccessTier.TURBO, properties.getAccessTier());
        assertEquals(TurboStatus.PENDING, properties.getTurboStatus());
        assertEquals(TierManagedBy.SYSTEM, properties.getTierManagedBy());
    }

    @Test
    public void getPropertiesAsyncExposesTurboHeaders() {
        StepVerifier.create(blobAsyncClient(request -> turboResponse(request, null)).getProperties())
            .assertNext(properties -> {
                assertEquals(AccessTier.TURBO, properties.getAccessTier());
                assertEquals(TurboStatus.PENDING, properties.getTurboStatus());
                assertEquals(TierManagedBy.SYSTEM, properties.getTierManagedBy());
            })
            .verifyComplete();
    }

    @Test
    public void getPropertiesTurboHeadersAbsentAreNull() {
        BlobProperties properties
            = blobClient(request -> new MockHttpResponse(request, 200, new HttpHeaders().set(X_MS_ACCESS_TIER, "Hot")))
                .getProperties();

        assertEquals(AccessTier.HOT, properties.getAccessTier());
        assertNull(properties.getTurboStatus());
        assertNull(properties.getTierManagedBy());
    }

    @Test
    public void getPropertiesPreservesUnknownTurboValues() {
        HttpHeaders headers = new HttpHeaders().set(X_MS_ACCESS_TIER, "Turbo")
            .set(X_MS_TURBO_STATUS, "migrating")
            .set(X_MS_TIER_MANAGED_BY, "policy");

        BlobProperties properties = blobClient(request -> new MockHttpResponse(request, 200, headers)).getProperties();

        assertEquals(TurboStatus.fromString("migrating"), properties.getTurboStatus());
        assertEquals(TierManagedBy.fromString("policy"), properties.getTierManagedBy());
    }

    @Test
    public void downloadExposesTurboHeaders() {
        BlobDownloadContentResponse response = blobClient(request -> turboResponse(request, CONTENT))
            .downloadContentWithResponse(null, null, null, null);

        assertTurboDownloadHeaders(response.getDeserializedHeaders());
        assertEquals("hello", response.getValue().toString());
    }

    @Test
    public void downloadAsyncExposesTurboHeaders() {
        StepVerifier
            .create(blobAsyncClient(request -> turboResponse(request, CONTENT)).downloadContentWithResponse(null, null))
            .assertNext(response -> assertTurboDownloadHeaders(response.getDeserializedHeaders()))
            .verifyComplete();
    }

    @Test
    public void listBlobsExposesTurboProperties() {
        String body = "<?xml version=\"1.0\" encoding=\"utf-8\"?>" + "<EnumerationResults ServiceEndpoint=\"" + ENDPOINT
            + "/\" ContainerName=\"" + CONTAINER + "\"><Blobs>"
            + "<Blob><Name>turbo</Name><Properties><BlobType>BlockBlob</BlobType><AccessTier>Turbo</AccessTier>"
            + "<TurboStatus>pending</TurboStatus><TierManagedBy>user</TierManagedBy></Properties></Blob>"
            + "<Blob><Name>hot</Name><Properties><BlobType>BlockBlob</BlobType><AccessTier>Hot</AccessTier>"
            + "</Properties></Blob></Blobs><NextMarker/></EnumerationResults>";
        HttpClient httpClient = request -> Mono.just(
            new MockHttpResponse(request, 200, new HttpHeaders().set(HttpHeaderName.CONTENT_TYPE, "application/xml"),
                body.getBytes(StandardCharsets.UTF_8)));

        List<BlobItem> items = new BlobContainerClientBuilder().endpoint(ENDPOINT + "/" + CONTAINER)
            .credential(CREDENTIAL)
            .httpClient(httpClient)
            .buildClient()
            .listBlobs()
            .stream()
            .collect(Collectors.toList());

        assertEquals(2, items.size());
        assertEquals(AccessTier.TURBO, items.get(0).getProperties().getAccessTier());
        assertEquals(TurboStatus.PENDING, items.get(0).getProperties().getTurboStatus());
        assertEquals(TierManagedBy.USER, items.get(0).getProperties().getTierManagedBy());
        assertEquals(AccessTier.HOT, items.get(1).getProperties().getAccessTier());
        assertNull(items.get(1).getProperties().getTurboStatus());
        assertNull(items.get(1).getProperties().getTierManagedBy());
    }

    @Test
    public void setAccessTierTurboSendsTurboHeader() {
        AtomicReference<HttpRequest> captured = new AtomicReference<>();

        blobClient(request -> {
            captured.set(request);
            return new MockHttpResponse(request, 200);
        }).setAccessTier(AccessTier.TURBO);

        assertEquals(HttpMethod.PUT, captured.get().getHttpMethod());
        assertEquals("Turbo", captured.get().getHeaders().getValue(X_MS_ACCESS_TIER));
    }

    private static void assertTurboDownloadHeaders(BlobDownloadHeaders headers) {
        assertEquals(AccessTier.TURBO, headers.getAccessTier());
        assertEquals(TurboStatus.PENDING, headers.getTurboStatus());
        assertEquals(TierManagedBy.SYSTEM, headers.getTierManagedBy());
    }

    private static MockHttpResponse turboResponse(HttpRequest request, byte[] body) {
        HttpHeaders headers = new HttpHeaders().set(X_MS_ACCESS_TIER, "Turbo")
            .set(X_MS_TURBO_STATUS, "pending")
            .set(X_MS_TIER_MANAGED_BY, "system");
        if (body == null) {
            return new MockHttpResponse(request, 200, headers);
        }
        headers.set(HttpHeaderName.CONTENT_LENGTH, String.valueOf(body.length));
        return new MockHttpResponse(request, 200, headers, body);
    }

    private static BlobClientBuilder builder(Function<HttpRequest, MockHttpResponse> responder) {
        return new BlobClientBuilder().endpoint(ENDPOINT)
            .containerName(CONTAINER)
            .blobName(BLOB)
            .credential(CREDENTIAL)
            .httpClient(request -> Mono.fromCallable(() -> responder.apply(request)));
    }

    private static BlobClient blobClient(Function<HttpRequest, MockHttpResponse> responder) {
        return builder(responder).buildClient();
    }

    private static BlobAsyncClient blobAsyncClient(Function<HttpRequest, MockHttpResponse> responder) {
        return builder(responder).buildAsyncClient();
    }
}
