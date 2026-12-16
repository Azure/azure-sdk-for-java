// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.blob;

import com.azure.core.http.HttpHeaderName;
import com.azure.core.http.HttpHeaders;
import com.azure.core.http.HttpMethod;
import com.azure.core.http.HttpRequest;
import com.azure.core.http.HttpResponse;
import com.azure.core.test.http.MockHttpResponse;
import com.azure.storage.blob.models.AccessTier;
import com.azure.storage.blob.models.BlobDownloadContentResponse;
import com.azure.storage.blob.models.BlobDownloadHeaders;
import com.azure.storage.blob.models.BlobItem;
import com.azure.storage.blob.models.BlobProperties;
import com.azure.storage.blob.models.TierManagedBy;
import com.azure.storage.blob.models.TurboStatus;
import com.azure.storage.common.StorageSharedKeyCredential;
import com.azure.storage.common.test.shared.http.WireTapHttpClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Unit tests verifying that the Turbo access tier and its {@code x-ms-turbo-status} / {@code x-ms-tier-managed-by}
 * response values are wired through get properties, download, list blobs and set tier. These run against a mocked
 * service because no test account supports the Turbo tier yet.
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

    private static final String LIST_BLOBS_BODY = "<?xml version=\"1.0\" encoding=\"utf-8\"?>"
        + "<EnumerationResults ServiceEndpoint=\"" + ENDPOINT + "/\" ContainerName=\"" + CONTAINER + "\"><Blobs>"
        + "<Blob><Name>turbo</Name><Properties><BlobType>BlockBlob</BlobType><AccessTier>Turbo</AccessTier>"
        + "<TurboStatus>pending</TurboStatus><TierManagedBy>user</TierManagedBy></Properties></Blob>"
        + "<Blob><Name>hot</Name><Properties><BlobType>BlockBlob</BlobType><AccessTier>Hot</AccessTier>"
        + "</Properties></Blob></Blobs><NextMarker/></EnumerationResults>";

    private HttpHeaders blobHeaders;
    private WireTapHttpClient httpClient;

    @BeforeEach
    public void setup() {
        blobHeaders = new HttpHeaders().set(X_MS_ACCESS_TIER, "Turbo")
            .set(X_MS_TURBO_STATUS, "pending")
            .set(X_MS_TIER_MANAGED_BY, "system");
        httpClient = new WireTapHttpClient(request -> Mono.just(respond(request)));
    }

    @Test
    public void getPropertiesExposesTurboHeaders() {
        assertTurboProperties(blobClient().getProperties());
    }

    @Test
    public void getPropertiesAsyncExposesTurboHeaders() {
        StepVerifier.create(blobAsyncClient().getProperties())
            .assertNext(TurboAccessTierTests::assertTurboProperties)
            .verifyComplete();
    }

    @Test
    public void getPropertiesTurboHeadersAbsentAreNull() {
        blobHeaders = new HttpHeaders().set(X_MS_ACCESS_TIER, "Hot");

        BlobProperties properties = blobClient().getProperties();

        assertEquals(AccessTier.HOT, properties.getAccessTier());
        assertNull(properties.getTurboStatus());
        assertNull(properties.getTierManagedBy());
    }

    @Test
    public void getPropertiesPreservesUnknownTurboValues() {
        blobHeaders.set(X_MS_TURBO_STATUS, "migrating").set(X_MS_TIER_MANAGED_BY, "policy");

        BlobProperties properties = blobClient().getProperties();

        assertEquals(TurboStatus.fromString("migrating"), properties.getTurboStatus());
        assertEquals(TierManagedBy.fromString("policy"), properties.getTierManagedBy());
    }

    @Test
    public void downloadExposesTurboHeaders() {
        BlobDownloadContentResponse response = blobClient().downloadContentWithResponse(null, null, null, null);

        assertTurboDownloadHeaders(response.getDeserializedHeaders());
        assertEquals("hello", response.getValue().toString());
    }

    @Test
    public void downloadAsyncExposesTurboHeaders() {
        StepVerifier.create(blobAsyncClient().downloadContentWithResponse(null, null))
            .assertNext(response -> assertTurboDownloadHeaders(response.getDeserializedHeaders()))
            .verifyComplete();
    }

    @Test
    public void listBlobsExposesTurboProperties() {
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
        blobClient().setAccessTier(AccessTier.TURBO);

        HttpRequest request = httpClient.getLastRequest();
        assertEquals(HttpMethod.PUT, request.getHttpMethod());
        assertEquals("Turbo", request.getHeaders().getValue(X_MS_ACCESS_TIER));
    }

    private static void assertTurboProperties(BlobProperties properties) {
        assertEquals(AccessTier.TURBO, properties.getAccessTier());
        assertEquals(TurboStatus.PENDING, properties.getTurboStatus());
        assertEquals(TierManagedBy.SYSTEM, properties.getTierManagedBy());
    }

    private static void assertTurboDownloadHeaders(BlobDownloadHeaders headers) {
        assertEquals(AccessTier.TURBO, headers.getAccessTier());
        assertEquals(TurboStatus.PENDING, headers.getTurboStatus());
        assertEquals(TierManagedBy.SYSTEM, headers.getTierManagedBy());
    }

    /*
     * Minimal stand-in for the service: List Blobs returns LIST_BLOBS_BODY, Set Tier succeeds, and Get Properties and
     * Download return blobHeaders, with Download also returning CONTENT.
     */
    private HttpResponse respond(HttpRequest request) {
        String query = request.getUrl().getQuery();
        if (query != null && query.contains("comp=list")) {
            return new MockHttpResponse(request, 200,
                new HttpHeaders().set(HttpHeaderName.CONTENT_TYPE, "application/xml"),
                LIST_BLOBS_BODY.getBytes(StandardCharsets.UTF_8));
        }

        if (request.getHttpMethod() == HttpMethod.PUT) {
            return new MockHttpResponse(request, 200);
        }

        HttpHeaders headers = new HttpHeaders(blobHeaders);
        if (request.getHttpMethod() == HttpMethod.HEAD) {
            return new MockHttpResponse(request, 200, headers);
        }
        headers.set(HttpHeaderName.CONTENT_LENGTH, String.valueOf(CONTENT.length));
        return new MockHttpResponse(request, 200, headers, CONTENT);
    }

    private BlobClientBuilder blobClientBuilder() {
        return new BlobClientBuilder().endpoint(ENDPOINT)
            .containerName(CONTAINER)
            .blobName(BLOB)
            .credential(CREDENTIAL)
            .httpClient(httpClient);
    }

    private BlobClient blobClient() {
        return blobClientBuilder().buildClient();
    }

    private BlobAsyncClient blobAsyncClient() {
        return blobClientBuilder().buildAsyncClient();
    }
}
