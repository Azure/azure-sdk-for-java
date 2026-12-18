// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.file.datalake;

import com.azure.core.http.HttpHeaderName;
import com.azure.core.http.HttpHeaders;
import com.azure.core.http.HttpMethod;
import com.azure.core.http.HttpPipeline;
import com.azure.core.http.HttpRequest;
import com.azure.core.http.HttpResponse;
import com.azure.core.test.http.MockHttpResponse;
import com.azure.core.test.http.NoOpHttpClient;
import com.azure.core.test.utils.MockTokenCredential;
import com.azure.core.util.DateTimeRfc1123;
import com.azure.storage.blob.SessionContext;
import com.azure.storage.blob.SessionContext.SessionMode;
import com.azure.storage.common.StorageSharedKeyCredential;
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

import static com.azure.storage.file.datalake.DataLakeTestBase.REQUEST_PRIORITY;
import static com.azure.storage.file.datalake.DataLakeTestBase.assertRequestPriorities;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class DataLakeServiceClientBuilderTests {
    private static final String PRIORITY_TEST_ENDPOINT = "https://account.dfs.core.windows.net";

    private static final String ENDPOINT = "https://account.blob.core.windows.net/";

    @Test
    public void defaultTokenCredentialClientsUseBearerPolicyWithoutSessions() {
        DataLakeServiceClient client = new DataLakeServiceClientBuilder().endpoint(ENDPOINT)
            .credential(new MockTokenCredential())
            .httpClient(new NoOpHttpClient())
            .buildClient();

        HttpPipeline pipeline = client.blobServiceClient.getHttpPipeline();
        assertFalse(hasPolicyOfType(pipeline, "SessionAuthenticationPolicy"));
        assertTrue(hasPolicyOfType(pipeline, "StorageBearerTokenChallengeAuthorizationPolicy"));
    }

    @Test
    public void disablingSessionsRemovesSessionPolicyButKeepsBearerPolicy() {
        DataLakeServiceClient client = new DataLakeServiceClientBuilder().endpoint(ENDPOINT)
            .credential(new MockTokenCredential())
            .httpClient(new NoOpHttpClient())
            .sessionContext(new SessionContext().setSessionMode(SessionMode.DISABLED))
            .buildClient();

        HttpPipeline pipeline = client.blobServiceClient.getHttpPipeline();
        assertFalse(hasPolicyOfType(pipeline, "SessionAuthenticationPolicy"));
        assertTrue(hasPolicyOfType(pipeline, "StorageBearerTokenChallengeAuthorizationPolicy"));
    }

    @Test
    public void fileSystemClientsReuseTheServiceSessionPipeline() {
        DataLakeServiceClient client = new DataLakeServiceClientBuilder().endpoint(ENDPOINT)
            .credential(new MockTokenCredential())
            .httpClient(new NoOpHttpClient())
            .sessionContext(new SessionContext().setSessionMode(SessionMode.ENABLED))
            .buildClient();

        DataLakeFileSystemClient fileSystemClient = client.getFileSystemClient("filesystem");

        HttpPipeline pipeline = fileSystemClient.getBlobContainerClient().getHttpPipeline();
        assertSame(client.blobServiceClient.getHttpPipeline(), pipeline);
        assertTrue(hasPolicyOfType(pipeline, "SessionAuthenticationPolicy"));
    }

    @Test
    public void sharedKeyCredentialDoesNotUseBearerOrSessionPolicies() {
        DataLakeServiceClient client = new DataLakeServiceClientBuilder().endpoint(ENDPOINT)
            .credential(new StorageSharedKeyCredential("account", "accountKey"))
            .httpClient(new NoOpHttpClient())
            .buildClient();

        HttpPipeline pipeline = client.blobServiceClient.getHttpPipeline();
        assertFalse(hasPolicyOfType(pipeline, "SessionAuthenticationPolicy"));
        assertFalse(hasPolicyOfType(pipeline, "StorageBearerTokenChallengeAuthorizationPolicy"));
    }

    @Test
    public void nullSessionContextUseBearerPolicyWithoutSessions() {
        DataLakeServiceClient client = assertDoesNotThrow(() -> new DataLakeServiceClientBuilder().endpoint(ENDPOINT)
            .credential(new MockTokenCredential())
            .httpClient(new NoOpHttpClient())
            .sessionContext(null)
            .buildClient());

        HttpPipeline pipeline = client.blobServiceClient.getHttpPipeline();
        assertFalse(hasPolicyOfType(pipeline, "SessionAuthenticationPolicy"));
        assertTrue(hasPolicyOfType(pipeline, "StorageBearerTokenChallengeAuthorizationPolicy"));
    }

    @Test
    public void defaultSessionContextUseBearerPolicyWithoutSessions() {
        DataLakeServiceClient client = new DataLakeServiceClientBuilder().endpoint(ENDPOINT)
            .credential(new MockTokenCredential())
            .httpClient(new NoOpHttpClient())
            .sessionContext(new SessionContext())
            .buildClient();

        HttpPipeline pipeline = client.blobServiceClient.getHttpPipeline();
        assertFalse(hasPolicyOfType(pipeline, "SessionAuthenticationPolicy"));
        assertTrue(hasPolicyOfType(pipeline, "StorageBearerTokenChallengeAuthorizationPolicy"));
    }

    @Test
    public void sessionContextOnlyEnableSessionsOnTheBlobPipeline() {
        DataLakeServiceClient client = new DataLakeServiceClientBuilder().endpoint(ENDPOINT)
            .credential(new MockTokenCredential())
            .httpClient(new NoOpHttpClient())
            .sessionContext(new SessionContext().setSessionMode(SessionMode.ENABLED))
            .buildClient();

        assertFalse(hasPolicyOfType(client.getHttpPipeline(), "SessionAuthenticationPolicy"));
        assertTrue(hasPolicyOfType(client.getHttpPipeline(), "StorageBearerTokenChallengeAuthorizationPolicy"));
        assertTrue(hasPolicyOfType(client.blobServiceClient.getHttpPipeline(), "SessionAuthenticationPolicy"));
    }

    @Test
    public void nullSessionModeUsesBearerPolicyWithoutSessions() {
        DataLakeServiceClient client = new DataLakeServiceClientBuilder().endpoint(ENDPOINT)
            .credential(new MockTokenCredential())
            .httpClient(new NoOpHttpClient())
            .sessionContext(new SessionContext().setSessionMode(SessionMode.ENABLED).setSessionMode(null))
            .buildClient();

        HttpPipeline pipeline = client.blobServiceClient.getHttpPipeline();
        assertFalse(hasPolicyOfType(pipeline, "SessionAuthenticationPolicy"));
        assertTrue(hasPolicyOfType(pipeline, "StorageBearerTokenChallengeAuthorizationPolicy"));
    }

    @Test
    public void nullSessionModeAsyncUsesBearerPolicyWithoutSessions() {
        DataLakeServiceAsyncClient client = new DataLakeServiceClientBuilder().endpoint(ENDPOINT)
            .credential(new MockTokenCredential())
            .httpClient(new NoOpHttpClient())
            .sessionContext(new SessionContext().setSessionMode(SessionMode.ENABLED).setSessionMode(null))
            .buildAsyncClient();

        HttpPipeline pipeline
            = client.getFileSystemAsyncClient("filesystem").getBlobContainerAsyncClient().getHttpPipeline();
        assertFalse(hasPolicyOfType(pipeline, "SessionAuthenticationPolicy"));
        assertTrue(hasPolicyOfType(pipeline, "StorageBearerTokenChallengeAuthorizationPolicy"));
    }

    private static boolean hasPolicyOfType(HttpPipeline pipeline, String simpleClassName) {
        for (int i = 0; i < pipeline.getPolicyCount(); i++) {
            if (pipeline.getPolicy(i).getClass().getSimpleName().equals(simpleClassName)) {
                return true;
            }
        }

        return false;
    }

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
    @MethodSource("com.azure.storage.file.datalake.DataLakeTestBase#requestPrioritySupplier")
    public void defaultRequestPriorityInheritedByServiceClients(Integer requestPriority) {
        List<HttpRequest> requests = new CopyOnWriteArrayList<>();
        DataLakeServiceClient service = new DataLakeServiceClientBuilder().endpoint(PRIORITY_TEST_ENDPOINT)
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
    @MethodSource("com.azure.storage.file.datalake.DataLakeTestBase#requestPrioritySupplier")
    public void defaultRequestPriorityInheritedByAsyncServiceClients(Integer requestPriority) {
        List<HttpRequest> requests = new CopyOnWriteArrayList<>();
        DataLakeServiceAsyncClient service = new DataLakeServiceClientBuilder().endpoint(PRIORITY_TEST_ENDPOINT)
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
    @MethodSource("com.azure.storage.file.datalake.DataLakeTestBase#requestPrioritySupplier")
    public void defaultRequestPrioritySentByClientBuilders(Integer requestPriority) {
        List<HttpRequest> requests = new CopyOnWriteArrayList<>();
        WireTapHttpClient httpClient = fakeService(requests);

        new DataLakeFileSystemClientBuilder().endpoint(PRIORITY_TEST_ENDPOINT + "/filesystem")
            .credential(new MockTokenCredential())
            .httpClient(httpClient)
            .defaultRequestPriority(requestPriority)
            .buildClient()
            .getProperties();
        DataLakeFileClient file = new DataLakePathClientBuilder().endpoint(PRIORITY_TEST_ENDPOINT + "/filesystem/file")
            .credential(new MockTokenCredential())
            .httpClient(httpClient)
            .defaultRequestPriority(requestPriority)
            .buildFileClient();
        file.getProperties();
        file.delete();
        new DataLakePathClientBuilder().endpoint(PRIORITY_TEST_ENDPOINT + "/filesystem/directory")
            .credential(new MockTokenCredential())
            .httpClient(httpClient)
            .defaultRequestPriority(requestPriority)
            .buildDirectoryClient()
            .getProperties();

        assertRequestPriorities(requests, requestPriority, 4);
        assertBothEndpointsUsed(requests);
    }

    @Test
    public void defaultRequestPriorityOmittedWhenUnset() {
        List<HttpRequest> requests = new CopyOnWriteArrayList<>();
        DataLakeFileClient file = new DataLakeServiceClientBuilder().endpoint(PRIORITY_TEST_ENDPOINT)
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
