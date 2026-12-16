// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.file.datalake;

import com.azure.core.http.HttpClient;
import com.azure.core.http.HttpHeaderName;
import com.azure.core.http.HttpHeaders;
import com.azure.core.test.http.MockHttpResponse;
import com.azure.core.test.utils.MockTokenCredential;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.nio.charset.StandardCharsets;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Blob level immutable storage can't be enabled on the test accounts, and the service omits the value for non-HNS
 * accounts, so these cases are covered with mocked responses. The recorded tests cover the disabled case.
 */
public class FileSystemBlobLevelImmutableStorageTests {
    private static final String ENDPOINT = "https://account.dfs.core.windows.net";

    @ParameterizedTest
    @MethodSource("blobLevelImmutableStorageValues")
    public void getProperties(String serviceValue, Boolean expected) {
        HttpClient httpClient = getPropertiesClient(serviceValue);
        DataLakeFileSystemClient client = getFileSystemClientBuilder(httpClient).buildClient();

        assertEquals(expected, client.getProperties().hasBlobLevelImmutableStorage());
    }

    @ParameterizedTest
    @MethodSource("blobLevelImmutableStorageValues")
    public void getPropertiesAsync(String serviceValue, Boolean expected) {
        HttpClient httpClient = getPropertiesClient(serviceValue);
        DataLakeFileSystemAsyncClient client = getFileSystemClientBuilder(httpClient).buildAsyncClient();

        StepVerifier.create(client.getProperties())
            .assertNext(properties -> assertEquals(expected, properties.hasBlobLevelImmutableStorage()))
            .verifyComplete();
    }

    @ParameterizedTest
    @MethodSource("blobLevelImmutableStorageValues")
    public void listFileSystems(String serviceValue, Boolean expected) {
        HttpClient httpClient = listFileSystemsClient(serviceValue);
        DataLakeServiceClient client = getServiceClientBuilder(httpClient).buildClient();

        assertEquals(expected,
            client.listFileSystems().iterator().next().getProperties().hasBlobLevelImmutableStorage());
    }

    @ParameterizedTest
    @MethodSource("blobLevelImmutableStorageValues")
    public void listFileSystemsAsync(String serviceValue, Boolean expected) {
        HttpClient httpClient = listFileSystemsClient(serviceValue);
        DataLakeServiceAsyncClient client = getServiceClientBuilder(httpClient).buildAsyncClient();

        StepVerifier.create(client.listFileSystems())
            .assertNext(item -> assertEquals(expected, item.getProperties().hasBlobLevelImmutableStorage()))
            .verifyComplete();
    }

    private static Stream<Arguments> blobLevelImmutableStorageValues() {
        return Stream.of(Arguments.of("true", Boolean.TRUE), Arguments.of(null, null));
    }

    private static HttpClient getPropertiesClient(String serviceValue) {
        HttpHeaders headers = new HttpHeaders();
        if (serviceValue != null) {
            headers.set(HttpHeaderName.fromString("x-ms-blob-level-immutable-storage-enabled"), serviceValue);
        }

        return request -> Mono.just(new MockHttpResponse(request, 200, headers));
    }

    private static HttpClient listFileSystemsClient(String serviceValue) {
        String element = serviceValue == null
            ? ""
            : "<BlobLevelImmutableStorageEnabled>" + serviceValue + "</BlobLevelImmutableStorageEnabled>";
        byte[] body = ("<?xml version=\"1.0\" encoding=\"utf-8\"?><EnumerationResults><Containers><Container>"
            + "<Name>filesystem</Name><Properties>" + element + "</Properties></Container></Containers>"
            + "<NextMarker /></EnumerationResults>").getBytes(StandardCharsets.UTF_8);

        return request -> Mono.just(new MockHttpResponse(request, 200,
            new HttpHeaders().set(HttpHeaderName.CONTENT_TYPE, "application/xml"), body));
    }

    private static DataLakeFileSystemClientBuilder getFileSystemClientBuilder(HttpClient httpClient) {
        return new DataLakeFileSystemClientBuilder().endpoint(ENDPOINT)
            .fileSystemName("filesystem")
            .credential(new MockTokenCredential())
            .httpClient(httpClient);
    }

    private static DataLakeServiceClientBuilder getServiceClientBuilder(HttpClient httpClient) {
        // The service client rejects listing without a credential policy, so let the builder construct the pipeline.
        return new DataLakeServiceClientBuilder().endpoint(ENDPOINT)
            .credential(new MockTokenCredential())
            .httpClient(httpClient);
    }
}
