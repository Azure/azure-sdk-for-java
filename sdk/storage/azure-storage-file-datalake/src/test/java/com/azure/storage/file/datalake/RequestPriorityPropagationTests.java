// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.file.datalake;

import com.azure.core.http.HttpHeaderName;
import com.azure.core.http.HttpHeaders;
import com.azure.core.http.HttpMethod;
import com.azure.core.http.HttpRequest;
import com.azure.core.http.HttpResponse;
import com.azure.core.test.http.MockHttpResponse;
import com.azure.core.test.utils.MockTokenCredential;
import com.azure.core.util.DateTimeRfc1123;
import com.azure.storage.common.test.shared.http.WireTapHttpClient;
import com.azure.storage.file.datalake.specialized.DataLakeLeaseClientBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static com.azure.storage.file.datalake.RequestPriorityTests.REQUEST_PRIORITY;
import static com.azure.storage.file.datalake.RequestPriorityTests.assertRequestPriorities;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Offline tests that the default request priority configured on a Data Lake builder reaches every request sent to the
 * DFS and Blob endpoints by the built client and by the clients derived from it.
 */
public class RequestPriorityPropagationTests {
    private static final String ENDPOINT = "https://account.dfs.core.windows.net";

    /**
     * A fake service that accepts every request, recording each one.
     */
    private static WireTapHttpClient fakeService(List<HttpRequest> requests) {
        return new WireTapHttpClient(request -> Mono.just(respond(request)), requests::add);
    }

    private static HttpResponse respond(HttpRequest request) {
        // Path creation, rename, and lease acquisition return 201; everything else used here returns 200.
        int statusCode = request.getHttpMethod() == HttpMethod.PUT ? 201 : 200;
        HttpHeaders headers = new HttpHeaders().set(HttpHeaderName.CONTENT_LENGTH, "0")
            .set(HttpHeaderName.ETAG, "\"etag\"")
            .set(HttpHeaderName.LAST_MODIFIED, new DateTimeRfc1123(OffsetDateTime.now()).toString())
            .set(HttpHeaderName.fromString("x-ms-blob-type"), "BlockBlob");
        return new MockHttpResponse(request, statusCode, headers);
    }

    private static void assertBothEndpointsUsed(List<HttpRequest> requests) {
        assertTrue(requests.stream().anyMatch(request -> request.getUrl().getHost().contains(".dfs.")),
            "Expected requests to the DFS endpoint.");
        assertTrue(requests.stream().anyMatch(request -> request.getUrl().getHost().contains(".blob.")),
            "Expected requests to the Blob endpoint.");
    }

    @ParameterizedTest
    @MethodSource("com.azure.storage.file.datalake.RequestPriorityTests#requestPrioritySupplier")
    public void serviceClientAndDerivedClients(Integer requestPriority) {
        List<HttpRequest> requests = new CopyOnWriteArrayList<>();
        DataLakeServiceClient service = new DataLakeServiceClientBuilder().endpoint(ENDPOINT)
            .credential(new MockTokenCredential())
            .httpClient(fakeService(requests))
            .defaultRequestPriority(requestPriority)
            .buildClient();

        DataLakeFileSystemClient fileSystem = service.getFileSystemClient("filesystem");
        fileSystem.getProperties();
        DataLakeDirectoryClient directory = fileSystem.getDirectoryClient("directory");
        directory.getProperties();
        directory.getSubdirectoryClient("subdirectory").getProperties();
        DataLakeFileClient file = directory.getFileClient("file");
        file.getProperties();
        file.delete();
        fileSystem.getFileClient("root").getProperties();
        file.rename(null, "directory/renamed").getProperties();

        new DataLakeLeaseClientBuilder().fileClient(file).buildClient().acquireLease(15);
        new DataLakeLeaseClientBuilder().directoryClient(directory).buildClient().acquireLease(15);
        new DataLakeLeaseClientBuilder().fileSystemClient(fileSystem).buildClient().acquireLease(15);

        assertRequestPriorities(requests, requestPriority, 11);
        assertBothEndpointsUsed(requests);
    }

    @ParameterizedTest
    @MethodSource("com.azure.storage.file.datalake.RequestPriorityTests#requestPrioritySupplier")
    public void asyncServiceClientAndDerivedClients(Integer requestPriority) {
        List<HttpRequest> requests = new CopyOnWriteArrayList<>();
        DataLakeServiceAsyncClient service = new DataLakeServiceClientBuilder().endpoint(ENDPOINT)
            .credential(new MockTokenCredential())
            .httpClient(fakeService(requests))
            .defaultRequestPriority(requestPriority)
            .buildAsyncClient();
        DataLakeFileSystemAsyncClient fileSystem = service.getFileSystemAsyncClient("filesystem");
        DataLakeDirectoryAsyncClient directory = fileSystem.getDirectoryAsyncClient("directory");
        DataLakeFileAsyncClient file = directory.getFileAsyncClient("file");

        StepVerifier.create(fileSystem.getProperties()
            .then(directory.getProperties())
            .then(directory.getSubdirectoryAsyncClient("subdirectory").getProperties())
            .then(file.getProperties())
            .then(file.delete())
            .then(fileSystem.getFileAsyncClient("root").getProperties())
            .then(file.rename(null, "directory/renamed").flatMap(DataLakePathAsyncClient::getProperties))
            .then(new DataLakeLeaseClientBuilder().fileAsyncClient(file).buildAsyncClient().acquireLease(15))
            .then(new DataLakeLeaseClientBuilder().directoryAsyncClient(directory).buildAsyncClient().acquireLease(15))
            .then(
                new DataLakeLeaseClientBuilder().fileSystemAsyncClient(fileSystem).buildAsyncClient().acquireLease(15))
            .then()).verifyComplete();

        assertRequestPriorities(requests, requestPriority, 11);
        assertBothEndpointsUsed(requests);
    }

    @ParameterizedTest
    @MethodSource("com.azure.storage.file.datalake.RequestPriorityTests#requestPrioritySupplier")
    public void clientBuildersSendPriority(Integer requestPriority) {
        List<HttpRequest> requests = new CopyOnWriteArrayList<>();
        WireTapHttpClient httpClient = fakeService(requests);

        new DataLakeFileSystemClientBuilder().endpoint(ENDPOINT + "/filesystem")
            .credential(new MockTokenCredential())
            .httpClient(httpClient)
            .defaultRequestPriority(requestPriority)
            .buildClient()
            .getProperties();
        DataLakeFileClient file = new DataLakePathClientBuilder().endpoint(ENDPOINT + "/filesystem/file")
            .credential(new MockTokenCredential())
            .httpClient(httpClient)
            .defaultRequestPriority(requestPriority)
            .buildFileClient();
        file.getProperties();
        file.delete();
        new DataLakePathClientBuilder().endpoint(ENDPOINT + "/filesystem/directory")
            .credential(new MockTokenCredential())
            .httpClient(httpClient)
            .defaultRequestPriority(requestPriority)
            .buildDirectoryClient()
            .getProperties();

        assertRequestPriorities(requests, requestPriority, 4);
        assertBothEndpointsUsed(requests);
    }

    @Test
    public void unsetPriorityIsOmitted() {
        List<HttpRequest> requests = new CopyOnWriteArrayList<>();
        DataLakeFileClient file = new DataLakeServiceClientBuilder().endpoint(ENDPOINT)
            .credential(new MockTokenCredential())
            .httpClient(fakeService(requests))
            .buildClient()
            .getFileSystemClient("filesystem")
            .getFileClient("file");
        file.getProperties();
        file.delete();

        assertEquals(2, requests.size());
        for (HttpRequest request : requests) {
            assertNull(request.getHeaders().get(REQUEST_PRIORITY));
        }
        assertBothEndpointsUsed(requests);
    }
}
