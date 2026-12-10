// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.blob;

import com.azure.core.credential.AzureSasCredential;
import com.azure.core.http.HttpHeaderName;
import com.azure.core.http.HttpHeaders;
import com.azure.core.http.HttpMethod;
import com.azure.core.http.HttpPipeline;
import com.azure.core.http.HttpPipelineBuilder;
import com.azure.core.http.HttpRequest;
import com.azure.core.http.HttpResponse;
import com.azure.core.http.policy.AzureSasCredentialPolicy;
import com.azure.core.test.http.MockHttpResponse;
import com.azure.core.test.utils.MockTokenCredential;
import com.azure.storage.blob.models.BlobContainerItem;
import com.azure.storage.blob.models.BlobContainerItemProperties;
import com.azure.storage.blob.models.BlobContainerProperties;
import com.azure.storage.blob.models.BlobErrorCode;
import com.azure.storage.blob.models.BlobItem;
import com.azure.storage.blob.models.BlobProperties;
import com.azure.storage.blob.models.BlobRange;
import com.azure.storage.blob.models.BlobStorageException;
import com.azure.storage.blob.models.BlobType;
import com.azure.storage.blob.options.BlobContainerCreateOptions;
import com.azure.storage.blob.options.BlobDownloadContentOptions;
import com.azure.storage.common.test.shared.http.WireTapHttpClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Offline tests for Blob Access Point containers: configuration values sent on container creation, values read from
 * Get Container Properties, read operations against bound containers, and service errors for invalid bindings. These
 * run against a mocked service because a live Blob Access Point setup is costly to maintain.
 */
public class BlobAccessPointTests {
    private static final String ENDPOINT = "https://account.blob.core.windows.net";
    private static final String CONTAINER_NAME = "container";
    private static final String CONFIGURATION_NAME = "accessPointConfiguration";
    private static final String CONFIGURATION_UNIQUE_ID = "00000000-0000-0000-0000-000000000001";
    private static final String OTHER_CONFIGURATION_UNIQUE_ID = "00000000-0000-0000-0000-000000000002";
    private static final HttpHeaderName X_MS_RANGE = HttpHeaderName.fromString("x-ms-range");
    private static final HttpHeaderName CONFIGURATION_NAME_HEADER
        = HttpHeaderName.fromString("x-ms-blob-access-point-configuration-name");
    private static final HttpHeaderName CONFIGURATION_UNIQUE_ID_HEADER
        = HttpHeaderName.fromString("x-ms-blob-access-point-configuration-unique-id");
    private static final HttpHeaderName IS_ACCESS_POINT_CONTAINER_HEADER
        = HttpHeaderName.fromString("x-ms-is-blob-access-point-container");

    private static final String ESTABLISHED_CONTAINER_NAME = "establishedcontainer";
    private static final String NEW_CONTAINER_NAME = "newcontainer";
    private static final String ORDINARY_CONTAINER_NAME = "ordinarycontainer";
    private static final String BLOB_NAME = "blob";
    private static final String BLOB_CONTENT = "0123456789";

    private HttpHeaders getPropertiesResponseHeaders;
    private Set<String> createdContainers;
    private Map<String, HttpHeaders> accessPointContainers;
    private HttpResponseError createContainerError;
    private WireTapHttpClient httpClient;
    private HttpPipeline pipeline;

    @BeforeEach
    public void setup() {
        getPropertiesResponseHeaders = new HttpHeaders().set(HttpHeaderName.ETAG, "\"0x8D0000000000000\"")
            .set(HttpHeaderName.LAST_MODIFIED, "Fri, 04 Dec 2026 12:00:00 GMT");
        createdContainers = ConcurrentHashMap.newKeySet();
        accessPointContainers = new ConcurrentHashMap<>();
        createContainerError = null;
        httpClient = new WireTapHttpClient(request -> Mono.just(respond(request)));
        pipeline = new HttpPipelineBuilder().policies(new AzureSasCredentialPolicy(new AzureSasCredential("sig=fake")))
            .httpClient(httpClient)
            .build();
    }

    @Test
    public void containerCreateWithNameOnlyOmitsUniqueId() {
        containerClient().createWithResponse(
            new BlobContainerCreateOptions().setBlobAccessPointConfigurationName(CONFIGURATION_NAME), null, null);

        assertEquals(CONFIGURATION_NAME, httpClient.getLastRequest().getHeaders().getValue(CONFIGURATION_NAME_HEADER));
        assertNull(httpClient.getLastRequest().getHeaders().getValue(CONFIGURATION_UNIQUE_ID_HEADER));
    }

    @Test
    public void containerCreateWithNameOnlyOmitsUniqueIdAsync() {
        StepVerifier
            .create(containerAsyncClient().createWithResponse(
                new BlobContainerCreateOptions().setBlobAccessPointConfigurationName(CONFIGURATION_NAME)))
            .expectNextCount(1)
            .verifyComplete();

        assertEquals(CONFIGURATION_NAME, httpClient.getLastRequest().getHeaders().getValue(CONFIGURATION_NAME_HEADER));
        assertNull(httpClient.getLastRequest().getHeaders().getValue(CONFIGURATION_UNIQUE_ID_HEADER));
    }

    @Test
    public void containerCreateWithNullOptionsOmitsHeaders() {
        containerClient().createWithResponse((BlobContainerCreateOptions) null, null, null);

        assertConfigurationNotSent();
    }

    @Test
    public void containerCreateWithNullOptionsOmitsHeadersAsync() {
        StepVerifier.create(containerAsyncClient().createWithResponse((BlobContainerCreateOptions) null))
            .expectNextCount(1)
            .verifyComplete();

        assertConfigurationNotSent();
    }

    @Test
    public void containerCreateIfNotExistsSendsConfiguration() {
        assertTrue(containerClient().createIfNotExistsWithResponse(accessPointOptions(), null, null).getValue());

        assertConfigurationSent();
    }

    @Test
    public void containerCreateIfNotExistsSendsConfigurationAsync() {
        StepVerifier.create(containerAsyncClient().createIfNotExistsWithResponse(accessPointOptions()))
            .assertNext(response -> assertTrue(response.getValue()))
            .verifyComplete();

        assertConfigurationSent();
    }

    @Test
    public void serviceCreateBlobContainerIfNotExistsSendsConfigurationAsync() {
        StepVerifier
            .create(
                serviceAsyncClient().createBlobContainerIfNotExistsWithResponse(CONTAINER_NAME, accessPointOptions()))
            .expectNextCount(1)
            .verifyComplete();

        assertConfigurationSent();
    }

    @Test
    public void publicConstructorLeavesConfigurationNull() {
        assertOrdinaryContainerProperties(
            new BlobContainerProperties(null, null, null, null, null, null, null, false, false, null, null, null));
    }

    @Test
    public void createAccessPointAndOrdinaryContainersReturnDifferentProperties() {
        BlobServiceClient serviceClient = serviceClient();

        BlobContainerClient accessPointContainer
            = serviceClient.createBlobContainerWithResponse(NEW_CONTAINER_NAME, accessPointOptions(), null).getValue();
        assertConfigurationSent();
        BlobContainerClient ordinaryContainer = serviceClient.createBlobContainer(ORDINARY_CONTAINER_NAME);
        assertConfigurationNotSent();

        assertAccessPointProperties(accessPointContainer.getProperties());
        assertOrdinaryContainerProperties(ordinaryContainer.getProperties());

        Map<String, BlobContainerItemProperties> listedContainers = serviceClient.listBlobContainers()
            .stream()
            .collect(Collectors.toMap(BlobContainerItem::getName, BlobContainerItem::getProperties));
        assertAccessPointItemProperties(listedContainers.get(NEW_CONTAINER_NAME));
        assertOrdinaryItemProperties(listedContainers.get(ORDINARY_CONTAINER_NAME));
    }

    @Test
    public void createAccessPointAndOrdinaryContainersReturnDifferentPropertiesAsync() {
        BlobServiceAsyncClient serviceClient = serviceAsyncClient();

        StepVerifier
            .create(serviceClient.createBlobContainerWithResponse(NEW_CONTAINER_NAME, accessPointOptions())
                .flatMap(response -> response.getValue().getProperties()))
            .assertNext(BlobAccessPointTests::assertAccessPointProperties)
            .verifyComplete();

        StepVerifier
            .create(serviceClient.createBlobContainer(ORDINARY_CONTAINER_NAME)
                .flatMap(BlobContainerAsyncClient::getProperties))
            .assertNext(BlobAccessPointTests::assertOrdinaryContainerProperties)
            .verifyComplete();

        StepVerifier
            .create(serviceClient.listBlobContainers()
                .collectMap(BlobContainerItem::getName, BlobContainerItem::getProperties))
            .assertNext(listedContainers -> {
                assertAccessPointItemProperties(listedContainers.get(NEW_CONTAINER_NAME));
                assertOrdinaryItemProperties(listedContainers.get(ORDINARY_CONTAINER_NAME));
            })
            .verifyComplete();
    }

    @ParameterizedTest
    @ValueSource(booleans = { true, false })
    public void readOperationsOnAccessPointContainer(boolean createNewContainer) {
        BlobContainerClient containerClient = containerClient(prepareAccessPointContainer(createNewContainer));
        BlobClient blobClient = containerClient.getBlobClient(BLOB_NAME);

        assertAccessPointProperties(containerClient.getProperties());

        BlobProperties blobProperties = blobClient.getProperties();
        assertEquals(BLOB_CONTENT.length(), blobProperties.getBlobSize());
        assertEquals(BlobType.BLOCK_BLOB, blobProperties.getBlobType());

        assertEquals(BLOB_CONTENT, blobClient.downloadContent().toString());

        assertEquals("2345", blobClient
            .downloadContentWithResponse(new BlobDownloadContentOptions().setRange(new BlobRange(2, 4L)), null, null)
            .getValue()
            .toString());
        assertEquals("bytes=2-5", httpClient.getLastRequest().getHeaders().getValue(X_MS_RANGE));

        List<BlobItem> blobs = containerClient.listBlobs().stream().collect(Collectors.toList());
        assertEquals(1, blobs.size());
        assertEquals(BLOB_NAME, blobs.get(0).getName());
        assertEquals(BLOB_CONTENT.length(), blobs.get(0).getProperties().getContentLength());
    }

    @ParameterizedTest
    @ValueSource(booleans = { true, false })
    public void readOperationsOnAccessPointContainerAsync(boolean createNewContainer) {
        BlobContainerAsyncClient containerClient
            = containerAsyncClient(prepareAccessPointContainer(createNewContainer));
        BlobAsyncClient blobClient = containerClient.getBlobAsyncClient(BLOB_NAME);

        StepVerifier.create(containerClient.getProperties())
            .assertNext(BlobAccessPointTests::assertAccessPointProperties)
            .verifyComplete();

        StepVerifier.create(blobClient.getProperties()).assertNext(properties -> {
            assertEquals(BLOB_CONTENT.length(), properties.getBlobSize());
            assertEquals(BlobType.BLOCK_BLOB, properties.getBlobType());
        }).verifyComplete();

        StepVerifier.create(blobClient.downloadContent())
            .assertNext(content -> assertEquals(BLOB_CONTENT, content.toString()))
            .verifyComplete();

        StepVerifier
            .create(
                blobClient.downloadContentWithResponse(new BlobDownloadContentOptions().setRange(new BlobRange(2, 4L))))
            .assertNext(response -> assertEquals("2345", response.getValue().toString()))
            .verifyComplete();
        assertEquals("bytes=2-5", httpClient.getLastRequest().getHeaders().getValue(X_MS_RANGE));

        StepVerifier.create(containerClient.listBlobs().collectList()).assertNext(blobs -> {
            assertEquals(1, blobs.size());
            assertEquals(BLOB_NAME, blobs.get(0).getName());
            assertEquals(BLOB_CONTENT.length(), blobs.get(0).getProperties().getContentLength());
        }).verifyComplete();
    }

    @Test
    public void createWithFictitiousConfigurationNameFails() {
        failContainerCreation(404, "BlobAccessPointConfigurationNameNotFound");
        BlobContainerCreateOptions options
            = new BlobContainerCreateOptions().setBlobAccessPointConfigurationName("fictitiousConfiguration")
                .setBlobAccessPointConfigurationUniqueId(CONFIGURATION_UNIQUE_ID);

        BlobStorageException e
            = assertThrows(BlobStorageException.class, () -> containerClient().createWithResponse(options, null, null));

        assertEquals(BlobErrorCode.BLOB_ACCESS_POINT_CONFIGURATION_NAME_NOT_FOUND, e.getErrorCode());
        assertConfigurationSent("fictitiousConfiguration", CONFIGURATION_UNIQUE_ID);
    }

    @Test
    public void createWithFictitiousConfigurationNameFailsAsync() {
        failContainerCreation(404, "BlobAccessPointConfigurationNameNotFound");
        BlobContainerCreateOptions options
            = new BlobContainerCreateOptions().setBlobAccessPointConfigurationName("fictitiousConfiguration")
                .setBlobAccessPointConfigurationUniqueId(CONFIGURATION_UNIQUE_ID);

        StepVerifier.create(containerAsyncClient().createWithResponse(options))
            .verifyErrorSatisfies(
                e -> assertErrorCode(e, BlobErrorCode.BLOB_ACCESS_POINT_CONFIGURATION_NAME_NOT_FOUND));

        assertConfigurationSent("fictitiousConfiguration", CONFIGURATION_UNIQUE_ID);
    }

    @Test
    public void createWithMismatchedConfigurationUniqueIdFails() {
        failContainerCreation(400, "BlobAccessPointConfigurationUniqueIdMismatch");
        BlobContainerCreateOptions options
            = new BlobContainerCreateOptions().setBlobAccessPointConfigurationName(CONFIGURATION_NAME)
                .setBlobAccessPointConfigurationUniqueId(OTHER_CONFIGURATION_UNIQUE_ID);

        BlobStorageException e
            = assertThrows(BlobStorageException.class, () -> containerClient().createWithResponse(options, null, null));

        assertEquals(BlobErrorCode.BLOB_ACCESS_POINT_CONFIGURATION_UNIQUE_ID_MISMATCH, e.getErrorCode());
        assertConfigurationSent(CONFIGURATION_NAME, OTHER_CONFIGURATION_UNIQUE_ID);
    }

    @Test
    public void createWithMismatchedConfigurationUniqueIdFailsAsync() {
        failContainerCreation(400, "BlobAccessPointConfigurationUniqueIdMismatch");
        BlobContainerCreateOptions options
            = new BlobContainerCreateOptions().setBlobAccessPointConfigurationName(CONFIGURATION_NAME)
                .setBlobAccessPointConfigurationUniqueId(OTHER_CONFIGURATION_UNIQUE_ID);

        StepVerifier.create(containerAsyncClient().createWithResponse(options))
            .verifyErrorSatisfies(
                e -> assertErrorCode(e, BlobErrorCode.BLOB_ACCESS_POINT_CONFIGURATION_UNIQUE_ID_MISMATCH));

        assertConfigurationSent(CONFIGURATION_NAME, OTHER_CONFIGURATION_UNIQUE_ID);
    }

    @Test
    public void createWithUniqueIdOnlyFails() {
        failContainerCreation(400, "MissingRequiredHeader");
        BlobContainerCreateOptions options
            = new BlobContainerCreateOptions().setBlobAccessPointConfigurationUniqueId(CONFIGURATION_UNIQUE_ID);

        BlobStorageException e
            = assertThrows(BlobStorageException.class, () -> containerClient().createWithResponse(options, null, null));

        assertEquals(BlobErrorCode.MISSING_REQUIRED_HEADER, e.getErrorCode());
        assertConfigurationSent(null, CONFIGURATION_UNIQUE_ID);
    }

    @Test
    public void createWithUniqueIdOnlyFailsAsync() {
        failContainerCreation(400, "MissingRequiredHeader");
        BlobContainerCreateOptions options
            = new BlobContainerCreateOptions().setBlobAccessPointConfigurationUniqueId(CONFIGURATION_UNIQUE_ID);

        StepVerifier.create(containerAsyncClient().createWithResponse(options))
            .verifyErrorSatisfies(e -> assertErrorCode(e, BlobErrorCode.MISSING_REQUIRED_HEADER));

        assertConfigurationSent(null, CONFIGURATION_UNIQUE_ID);
    }

    /*
     * Minimal stand-in for the service. Created containers are remembered, along with any Blob Access Point binding,
     * so Get Container Properties and List Containers report the binding. Every container holds a single block blob.
     */
    private HttpResponse respond(HttpRequest request) {
        String[] pathSegments = request.getUrl().getPath().replaceFirst("^/", "").split("/", 2);
        String containerName = pathSegments[0];
        String query = request.getUrl().getQuery() == null ? "" : request.getUrl().getQuery();

        if (containerName.isEmpty()) {
            return new MockHttpResponse(request, 200,
                new HttpHeaders().set(HttpHeaderName.CONTENT_TYPE, "application/xml"),
                listContainersBody().getBytes(StandardCharsets.UTF_8));
        }

        if (pathSegments.length == 1) {
            if (request.getHttpMethod() == HttpMethod.PUT) {
                if (createContainerError != null) {
                    return createContainerError.toResponse(request);
                }
                createdContainers.add(containerName);
                if (request.getHeaders().getValue(CONFIGURATION_NAME_HEADER) != null) {
                    accessPointContainers.put(containerName,
                        accessPointHeaders(request.getHeaders().getValue(CONFIGURATION_NAME_HEADER),
                            request.getHeaders().getValue(CONFIGURATION_UNIQUE_ID_HEADER)));
                }
                return new MockHttpResponse(request, 201);
            }
            if (query.contains("comp=list")) {
                return new MockHttpResponse(request, 200,
                    new HttpHeaders().set(HttpHeaderName.CONTENT_TYPE, "application/xml"),
                    listBlobsBody(containerName).getBytes(StandardCharsets.UTF_8));
            }
            HttpHeaders headers = new HttpHeaders(getPropertiesResponseHeaders);
            HttpHeaders accessPointHeaders = accessPointContainers.get(containerName);
            if (accessPointHeaders != null) {
                accessPointHeaders.forEach(header -> headers.set(header.getName(), header.getValue()));
            }
            return new MockHttpResponse(request, 200, headers);
        }

        HttpHeaders blobHeaders = new HttpHeaders(getPropertiesResponseHeaders)
            .set(HttpHeaderName.fromString("x-ms-blob-type"), "BlockBlob");
        if (request.getHttpMethod() == HttpMethod.HEAD) {
            return new MockHttpResponse(request, 200,
                blobHeaders.set(HttpHeaderName.CONTENT_LENGTH, String.valueOf(BLOB_CONTENT.length())));
        }

        String range = request.getHeaders().getValue(X_MS_RANGE);
        if (range == null) {
            return new MockHttpResponse(request, 200,
                blobHeaders.set(HttpHeaderName.CONTENT_LENGTH, String.valueOf(BLOB_CONTENT.length())),
                BLOB_CONTENT.getBytes(StandardCharsets.UTF_8));
        }

        String[] bounds = range.substring("bytes=".length()).split("-");
        int start = Integer.parseInt(bounds[0]);
        int end = bounds.length > 1 ? Integer.parseInt(bounds[1]) : BLOB_CONTENT.length() - 1;
        String body = BLOB_CONTENT.substring(start, end + 1);
        return new MockHttpResponse(request, 206,
            blobHeaders.set(HttpHeaderName.CONTENT_LENGTH, String.valueOf(body.length()))
                .set(HttpHeaderName.CONTENT_RANGE, "bytes " + start + "-" + end + "/" + BLOB_CONTENT.length()),
            body.getBytes(StandardCharsets.UTF_8));
    }

    private static String listBlobsBody(String containerName) {
        return "<?xml version=\"1.0\" encoding=\"utf-8\"?><EnumerationResults ServiceEndpoint=\"" + ENDPOINT
            + "/\" ContainerName=\"" + containerName + "\"><Blobs><Blob><Name>" + BLOB_NAME
            + "</Name><Properties><Content-Length>" + BLOB_CONTENT.length()
            + "</Content-Length><BlobType>BlockBlob</BlobType></Properties></Blob></Blobs><NextMarker /></EnumerationResults>";
    }

    private String listContainersBody() {
        StringBuilder body
            = new StringBuilder("<?xml version=\"1.0\" encoding=\"utf-8\"?><EnumerationResults ServiceEndpoint=\"")
                .append(ENDPOINT)
                .append("/\"><Containers>");
        for (String containerName : createdContainers) {
            body.append("<Container><Name>").append(containerName).append("</Name><Properties>");
            HttpHeaders accessPointHeaders = accessPointContainers.get(containerName);
            if (accessPointHeaders != null) {
                body.append("<IsBlobAccessPointContainer>true</IsBlobAccessPointContainer>")
                    .append("<BlobAccessPointConfigurationName>")
                    .append(accessPointHeaders.getValue(CONFIGURATION_NAME_HEADER))
                    .append("</BlobAccessPointConfigurationName><BlobAccessPointConfigurationUniqueId>")
                    .append(accessPointHeaders.getValue(CONFIGURATION_UNIQUE_ID_HEADER))
                    .append("</BlobAccessPointConfigurationUniqueId>");
            }
            body.append("</Properties></Container>");
        }
        return body.append("</Containers><NextMarker /></EnumerationResults>").toString();
    }

    private static HttpHeaders accessPointHeaders(String configurationName, String configurationUniqueId) {
        return new HttpHeaders().set(IS_ACCESS_POINT_CONTAINER_HEADER, "true")
            .set(CONFIGURATION_NAME_HEADER, configurationName)
            .set(CONFIGURATION_UNIQUE_ID_HEADER, configurationUniqueId);
    }

    /*
     * The established container is the one named when the Blob Access Point configuration was created, so it is bound
     * without a Create Container call. The new container is bound by creating it with the configuration.
     */
    private String prepareAccessPointContainer(boolean createNewContainer) {
        if (createNewContainer) {
            containerClient(NEW_CONTAINER_NAME).createWithResponse(accessPointOptions(), null, null);
            return NEW_CONTAINER_NAME;
        }

        accessPointContainers.put(ESTABLISHED_CONTAINER_NAME,
            accessPointHeaders(CONFIGURATION_NAME, CONFIGURATION_UNIQUE_ID));
        return ESTABLISHED_CONTAINER_NAME;
    }

    /*
     * Error codes are the literal strings the service returns, not BlobErrorCode values, so the tests also verify the
     * generated BlobErrorCode constants match the service's wire values.
     */
    private void failContainerCreation(int statusCode, String serviceErrorCode) {
        createContainerError = new HttpResponseError(statusCode, serviceErrorCode);
    }

    private static void assertErrorCode(Throwable error, BlobErrorCode expected) {
        assertInstanceOf(BlobStorageException.class, error);
        assertEquals(expected, ((BlobStorageException) error).getErrorCode());
    }

    private static final class HttpResponseError {
        private final int statusCode;
        private final String errorCode;

        HttpResponseError(int statusCode, String errorCode) {
            this.statusCode = statusCode;
            this.errorCode = errorCode;
        }

        HttpResponse toResponse(HttpRequest request) {
            String body = "<?xml version=\"1.0\" encoding=\"utf-8\"?><Error><Code>" + errorCode
                + "</Code><Message>Mocked failure.</Message></Error>";
            return new MockHttpResponse(request, statusCode,
                new HttpHeaders().set(HttpHeaderName.CONTENT_TYPE, "application/xml")
                    .set(HttpHeaderName.fromString("x-ms-error-code"), errorCode),
                body.getBytes(StandardCharsets.UTF_8));
        }
    }

    private BlobContainerClient containerClient() {
        return containerClient(CONTAINER_NAME);
    }

    private BlobContainerClient containerClient(String containerName) {
        return containerClientBuilder(containerName).buildClient();
    }

    private BlobContainerAsyncClient containerAsyncClient() {
        return containerAsyncClient(CONTAINER_NAME);
    }

    private BlobContainerAsyncClient containerAsyncClient(String containerName) {
        return containerClientBuilder(containerName).buildAsyncClient();
    }

    private BlobContainerClientBuilder containerClientBuilder(String containerName) {
        return new BlobContainerClientBuilder().endpoint(ENDPOINT + "/" + containerName)
            .credential(new MockTokenCredential())
            .pipeline(pipeline);
    }

    private BlobServiceClient serviceClient() {
        return serviceClientBuilder().buildClient();
    }

    private BlobServiceAsyncClient serviceAsyncClient() {
        return serviceClientBuilder().buildAsyncClient();
    }

    private BlobServiceClientBuilder serviceClientBuilder() {
        return new BlobServiceClientBuilder().endpoint(ENDPOINT)
            .credential(new MockTokenCredential())
            .pipeline(pipeline);
    }

    private static BlobContainerCreateOptions accessPointOptions() {
        return new BlobContainerCreateOptions().setBlobAccessPointConfigurationName(CONFIGURATION_NAME)
            .setBlobAccessPointConfigurationUniqueId(CONFIGURATION_UNIQUE_ID);
    }

    private void assertConfigurationSent() {
        assertConfigurationSent(CONFIGURATION_NAME, CONFIGURATION_UNIQUE_ID);
    }

    private void assertConfigurationSent(String configurationName, String configurationUniqueId) {
        HttpRequest request = httpClient.getLastRequest();
        assertEquals(HttpMethod.PUT, request.getHttpMethod());
        assertEquals(configurationName, request.getHeaders().getValue(CONFIGURATION_NAME_HEADER));
        assertEquals(configurationUniqueId, request.getHeaders().getValue(CONFIGURATION_UNIQUE_ID_HEADER));
    }

    private void assertConfigurationNotSent() {
        HttpRequest request = httpClient.getLastRequest();
        assertEquals(HttpMethod.PUT, request.getHttpMethod());
        assertNull(request.getHeaders().getValue(CONFIGURATION_NAME_HEADER));
        assertNull(request.getHeaders().getValue(CONFIGURATION_UNIQUE_ID_HEADER));
    }

    private static void assertAccessPointProperties(BlobContainerProperties properties) {
        assertEquals(Boolean.TRUE, properties.isBlobAccessPointContainer());
        assertEquals(CONFIGURATION_NAME, properties.getBlobAccessPointConfigurationName());
        assertEquals(CONFIGURATION_UNIQUE_ID, properties.getBlobAccessPointConfigurationUniqueId());
    }

    private static void assertOrdinaryContainerProperties(BlobContainerProperties properties) {
        assertNull(properties.isBlobAccessPointContainer());
        assertNull(properties.getBlobAccessPointConfigurationName());
        assertNull(properties.getBlobAccessPointConfigurationUniqueId());
    }

    private static void assertAccessPointItemProperties(BlobContainerItemProperties properties) {
        assertEquals(Boolean.TRUE, properties.isBlobAccessPointContainer());
        assertEquals(CONFIGURATION_NAME, properties.getBlobAccessPointConfigurationName());
        assertEquals(CONFIGURATION_UNIQUE_ID, properties.getBlobAccessPointConfigurationUniqueId());
    }

    private static void assertOrdinaryItemProperties(BlobContainerItemProperties properties) {
        assertNull(properties.isBlobAccessPointContainer());
        assertNull(properties.getBlobAccessPointConfigurationName());
        assertNull(properties.getBlobAccessPointConfigurationUniqueId());
    }
}
