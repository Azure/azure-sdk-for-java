// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.file.datalake;

import com.azure.core.credential.AzureSasCredential;
import com.azure.core.http.HttpHeaderName;
import com.azure.core.http.HttpHeaders;
import com.azure.core.http.HttpMethod;
import com.azure.core.http.HttpRequest;
import com.azure.core.http.HttpResponse;
import com.azure.core.test.http.MockHttpResponse;
import com.azure.storage.common.test.shared.http.WireTapHttpClient;
import com.azure.storage.file.datalake.models.DataLakeStorageException;
import com.azure.storage.file.datalake.models.FileSystemItem;
import com.azure.storage.file.datalake.models.FileSystemItemProperties;
import com.azure.storage.file.datalake.models.FileSystemProperties;
import com.azure.storage.file.datalake.models.PublicAccessType;
import com.azure.storage.file.datalake.options.DataLakeFileSystemCreateOptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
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
 * Offline tests for Blob Access Point file systems: configuration values sent on file system creation, values read
 * from Get Properties and List File Systems, and service errors surfaced as {@link DataLakeStorageException}. These run
 * against a mocked service because a live Blob Access Point setup is costly to maintain.
 */
public class DataLakeBlobAccessPointTests {
    private static final String DFS_ENDPOINT = "https://account.dfs.core.windows.net";
    private static final String FILE_SYSTEM_NAME = "filesystem";
    private static final String ORDINARY_FILE_SYSTEM_NAME = "ordinaryfilesystem";
    private static final String CONFIGURATION_NAME = "accessPointConfiguration";
    private static final String CONFIGURATION_UNIQUE_ID = "00000000-0000-0000-0000-000000000001";
    private static final HttpHeaderName CONFIGURATION_NAME_HEADER
        = HttpHeaderName.fromString("x-ms-blob-access-point-configuration-name");
    private static final HttpHeaderName CONFIGURATION_UNIQUE_ID_HEADER
        = HttpHeaderName.fromString("x-ms-blob-access-point-configuration-unique-id");
    private static final HttpHeaderName IS_ACCESS_POINT_CONTAINER_HEADER
        = HttpHeaderName.fromString("x-ms-is-blob-access-point-container");
    private static final HttpHeaderName METADATA_HEADER = HttpHeaderName.fromString("x-ms-meta-key");
    private static final HttpHeaderName PUBLIC_ACCESS_HEADER = HttpHeaderName.fromString("x-ms-blob-public-access");

    private Set<String> createdFileSystems;
    private Map<String, HttpHeaders> accessPointFileSystems;
    private String createErrorCode;
    private WireTapHttpClient httpClient;

    @BeforeEach
    public void setup() {
        createdFileSystems = ConcurrentHashMap.newKeySet();
        accessPointFileSystems = new ConcurrentHashMap<>();
        createErrorCode = null;
        httpClient = new WireTapHttpClient(request -> Mono.just(respond(request)));
    }

    @Test
    public void createAccessPointAndOrdinaryFileSystemsReturnDifferentProperties() {
        DataLakeServiceClient serviceClient = serviceClientBuilder().buildClient();

        DataLakeFileSystemClient accessPointFileSystem
            = serviceClient.createFileSystemWithResponse(FILE_SYSTEM_NAME, accessPointOptions(), null).getValue();
        assertConfigurationSent();
        DataLakeFileSystemClient ordinaryFileSystem = serviceClient.createFileSystem(ORDINARY_FILE_SYSTEM_NAME);
        assertConfigurationNotSent();

        assertAccessPointProperties(accessPointFileSystem.getProperties());
        assertOrdinaryProperties(ordinaryFileSystem.getProperties());

        Map<String, FileSystemItemProperties> listedFileSystems = serviceClient.listFileSystems()
            .stream()
            .collect(Collectors.toMap(FileSystemItem::getName, FileSystemItem::getProperties));
        assertAccessPointItemProperties(listedFileSystems.get(FILE_SYSTEM_NAME));
        assertOrdinaryItemProperties(listedFileSystems.get(ORDINARY_FILE_SYSTEM_NAME));
    }

    @Test
    public void createAccessPointAndOrdinaryFileSystemsReturnDifferentPropertiesAsync() {
        DataLakeServiceAsyncClient serviceClient = serviceClientBuilder().buildAsyncClient();

        StepVerifier.create(serviceClient.createFileSystemWithResponse(FILE_SYSTEM_NAME, accessPointOptions()))
            .expectNextCount(1)
            .verifyComplete();
        assertConfigurationSent();
        StepVerifier.create(serviceClient.createFileSystem(ORDINARY_FILE_SYSTEM_NAME))
            .expectNextCount(1)
            .verifyComplete();
        assertConfigurationNotSent();

        StepVerifier.create(serviceClient.getFileSystemAsyncClient(FILE_SYSTEM_NAME).getProperties())
            .assertNext(DataLakeBlobAccessPointTests::assertAccessPointProperties)
            .verifyComplete();
        StepVerifier.create(serviceClient.getFileSystemAsyncClient(ORDINARY_FILE_SYSTEM_NAME).getProperties())
            .assertNext(DataLakeBlobAccessPointTests::assertOrdinaryProperties)
            .verifyComplete();

        StepVerifier
            .create(serviceClient.listFileSystems().collectMap(FileSystemItem::getName, FileSystemItem::getProperties))
            .assertNext(listedFileSystems -> {
                assertAccessPointItemProperties(listedFileSystems.get(FILE_SYSTEM_NAME));
                assertOrdinaryItemProperties(listedFileSystems.get(ORDINARY_FILE_SYSTEM_NAME));
            })
            .verifyComplete();
    }

    @Test
    public void createIfNotExistsSendsConfiguration() {
        assertTrue(fileSystemClientBuilder().buildClient()
            .createIfNotExistsWithResponse(accessPointOptions(), null, null)
            .getValue());

        assertConfigurationSent();
    }

    @Test
    public void createIfNotExistsSendsConfigurationAsync() {
        StepVerifier
            .create(fileSystemClientBuilder().buildAsyncClient().createIfNotExistsWithResponse(accessPointOptions()))
            .assertNext(response -> assertTrue(response.getValue()))
            .verifyComplete();

        assertConfigurationSent();
    }

    @Test
    public void createWithNullOptionsOmitsHeaders() {
        fileSystemClientBuilder().buildClient().createWithResponse((DataLakeFileSystemCreateOptions) null, null, null);

        assertConfigurationNotSent();
    }

    @Test
    public void createWithNullOptionsOmitsHeadersAsync() {
        StepVerifier
            .create(
                fileSystemClientBuilder().buildAsyncClient().createWithResponse((DataLakeFileSystemCreateOptions) null))
            .expectNextCount(1)
            .verifyComplete();

        assertConfigurationNotSent();
    }

    @Test
    public void createWithFictitiousConfigurationNameFails() {
        createErrorCode = "BlobAccessPointConfigurationNameNotFound";
        DataLakeFileSystemClient fileSystemClient = fileSystemClientBuilder().buildClient();

        DataLakeStorageException e = assertThrows(DataLakeStorageException.class,
            () -> fileSystemClient.createWithResponse(accessPointOptions(), null, null));

        assertEquals("BlobAccessPointConfigurationNameNotFound", e.getErrorCode());
    }

    @Test
    public void createWithFictitiousConfigurationNameFailsAsync() {
        createErrorCode = "BlobAccessPointConfigurationNameNotFound";

        StepVerifier.create(fileSystemClientBuilder().buildAsyncClient().createWithResponse(accessPointOptions()))
            .verifyErrorSatisfies(e -> {
                assertInstanceOf(DataLakeStorageException.class, e);
                assertEquals("BlobAccessPointConfigurationNameNotFound", ((DataLakeStorageException) e).getErrorCode());
            });
    }

    /*
     * Minimal stand-in for the Blob endpoint, which file system operations are sent to. Created file systems are
     * remembered, along with any Blob Access Point binding, so Get Properties and List File Systems report the binding.
     */
    private HttpResponse respond(HttpRequest request) {
        String fileSystemName = request.getUrl().getPath().replaceFirst("^/", "");

        if (fileSystemName.isEmpty()) {
            return new MockHttpResponse(request, 200,
                new HttpHeaders().set(HttpHeaderName.CONTENT_TYPE, "application/xml"),
                listFileSystemsBody().getBytes(StandardCharsets.UTF_8));
        }

        if (request.getHttpMethod() == HttpMethod.PUT) {
            if (createErrorCode != null) {
                String body = "<?xml version=\"1.0\" encoding=\"utf-8\"?><Error><Code>" + createErrorCode
                    + "</Code><Message>Mocked failure.</Message></Error>";
                return new MockHttpResponse(request, 404,
                    new HttpHeaders().set(HttpHeaderName.CONTENT_TYPE, "application/xml")
                        .set(HttpHeaderName.fromString("x-ms-error-code"), createErrorCode),
                    body.getBytes(StandardCharsets.UTF_8));
            }
            createdFileSystems.add(fileSystemName);
            if (request.getHeaders().getValue(CONFIGURATION_NAME_HEADER) != null) {
                accessPointFileSystems.put(fileSystemName,
                    new HttpHeaders().set(IS_ACCESS_POINT_CONTAINER_HEADER, "true")
                        .set(CONFIGURATION_NAME_HEADER, request.getHeaders().getValue(CONFIGURATION_NAME_HEADER))
                        .set(CONFIGURATION_UNIQUE_ID_HEADER,
                            request.getHeaders().getValue(CONFIGURATION_UNIQUE_ID_HEADER)));
            }
            return new MockHttpResponse(request, 201);
        }

        HttpHeaders headers = new HttpHeaders().set(HttpHeaderName.ETAG, "\"0x8D0000000000000\"")
            .set(HttpHeaderName.LAST_MODIFIED, "Mon, 07 Dec 2026 12:00:00 GMT");
        HttpHeaders accessPointHeaders = accessPointFileSystems.get(fileSystemName);
        if (accessPointHeaders != null) {
            accessPointHeaders.forEach(header -> headers.set(header.getName(), header.getValue()));
        }
        return new MockHttpResponse(request, 200, headers);
    }

    private String listFileSystemsBody() {
        StringBuilder body
            = new StringBuilder("<?xml version=\"1.0\" encoding=\"utf-8\"?><EnumerationResults ServiceEndpoint=\"")
                .append(DFS_ENDPOINT)
                .append("/\"><Containers>");
        for (String fileSystemName : createdFileSystems) {
            body.append("<Container><Name>").append(fileSystemName).append("</Name><Properties>");
            HttpHeaders accessPointHeaders = accessPointFileSystems.get(fileSystemName);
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

    private DataLakeServiceClientBuilder serviceClientBuilder() {
        return new DataLakeServiceClientBuilder().endpoint(DFS_ENDPOINT)
            .credential(new AzureSasCredential("sig=fake"))
            .httpClient(httpClient);
    }

    private DataLakeFileSystemClientBuilder fileSystemClientBuilder() {
        return new DataLakeFileSystemClientBuilder().endpoint(DFS_ENDPOINT + "/" + FILE_SYSTEM_NAME)
            .credential(new AzureSasCredential("sig=fake"))
            .httpClient(httpClient);
    }

    private static DataLakeFileSystemCreateOptions accessPointOptions() {
        return new DataLakeFileSystemCreateOptions().setMetadata(Collections.singletonMap("key", "value"))
            .setPublicAccessType(PublicAccessType.CONTAINER)
            .setBlobAccessPointConfigurationName(CONFIGURATION_NAME)
            .setBlobAccessPointConfigurationUniqueId(CONFIGURATION_UNIQUE_ID);
    }

    private void assertConfigurationSent() {
        HttpHeaders headers = lastCreateRequestHeaders();
        assertEquals("value", headers.getValue(METADATA_HEADER));
        assertEquals("container", headers.getValue(PUBLIC_ACCESS_HEADER));
        assertEquals(CONFIGURATION_NAME, headers.getValue(CONFIGURATION_NAME_HEADER));
        assertEquals(CONFIGURATION_UNIQUE_ID, headers.getValue(CONFIGURATION_UNIQUE_ID_HEADER));
    }

    private void assertConfigurationNotSent() {
        HttpHeaders headers = lastCreateRequestHeaders();
        assertNull(headers.getValue(CONFIGURATION_NAME_HEADER));
        assertNull(headers.getValue(CONFIGURATION_UNIQUE_ID_HEADER));
    }

    private HttpHeaders lastCreateRequestHeaders() {
        HttpRequest request = httpClient.getLastRequest();
        assertEquals(HttpMethod.PUT, request.getHttpMethod());
        return request.getHeaders();
    }

    private static void assertAccessPointProperties(FileSystemProperties properties) {
        assertEquals(Boolean.TRUE, properties.isBlobAccessPointContainer());
        assertEquals(CONFIGURATION_NAME, properties.getBlobAccessPointConfigurationName());
        assertEquals(CONFIGURATION_UNIQUE_ID, properties.getBlobAccessPointConfigurationUniqueId());
    }

    private static void assertOrdinaryProperties(FileSystemProperties properties) {
        assertNull(properties.isBlobAccessPointContainer());
        assertNull(properties.getBlobAccessPointConfigurationName());
        assertNull(properties.getBlobAccessPointConfigurationUniqueId());
    }

    private static void assertAccessPointItemProperties(FileSystemItemProperties properties) {
        assertEquals(Boolean.TRUE, properties.isBlobAccessPointContainer());
        assertEquals(CONFIGURATION_NAME, properties.getBlobAccessPointConfigurationName());
        assertEquals(CONFIGURATION_UNIQUE_ID, properties.getBlobAccessPointConfigurationUniqueId());
    }

    private static void assertOrdinaryItemProperties(FileSystemItemProperties properties) {
        assertNull(properties.isBlobAccessPointContainer());
        assertNull(properties.getBlobAccessPointConfigurationName());
        assertNull(properties.getBlobAccessPointConfigurationUniqueId());
    }
}
