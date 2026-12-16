// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.blob;

import com.azure.core.http.HttpHeaderName;
import com.azure.core.http.HttpHeaders;
import com.azure.core.http.HttpMethod;
import com.azure.core.http.HttpRequest;
import com.azure.core.http.HttpResponse;
import com.azure.core.test.http.MockHttpResponse;
import com.azure.core.test.http.NoOpHttpClient;
import com.azure.core.test.utils.MockTokenCredential;
import com.azure.core.util.BinaryData;
import com.azure.core.util.Context;
import com.azure.core.util.DateTimeRfc1123;
import com.azure.storage.blob.models.CustomerProvidedKey;
import com.azure.storage.blob.models.ParallelTransferOptions;
import com.azure.storage.blob.options.BlobParallelUploadOptions;
import com.azure.storage.blob.specialized.BlobLeaseClientBuilder;
import com.azure.storage.blob.specialized.SpecializedBlobClientBuilder;
import com.azure.storage.common.implementation.Constants;
import com.azure.storage.common.test.shared.http.WireTapHttpClient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.io.IOException;
import java.io.OutputStream;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static com.azure.storage.blob.BlobTestBase.REQUEST_PRIORITY;
import static com.azure.storage.blob.BlobTestBase.assertRequestPriorities;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

public class BlobServiceClientBuilderTests {
    private static final String ENDPOINT = "https://account.blob.core.windows.net";
    private static final String TIMESTAMP = "2026-01-01T00:00:00.0000000Z";
    private static final CustomerProvidedKey CUSTOMER_PROVIDED_KEY
        = new CustomerProvidedKey(Base64.getEncoder().encodeToString(new byte[32]));

    @Test
    public void createBlobServiceClientWithEndpoint() {
        BlobServiceClient client = new BlobServiceClientBuilder().endpoint("https://127.0.0.1:10000")
            .httpClient(new NoOpHttpClient())
            .buildClient();

        assertEquals(client.getAccountUrl(), "https://127.0.0.1:10000/");
    }

    @Test
    public void createBlobServiceClientWithConnectionString() {
        BlobServiceClient client = new BlobServiceClientBuilder().connectionString(
            "DefaultEndpointsProtocol=https;AccountName=test;AccountKey=test;EndpointSuffix=ignored;BlobEndpoint=https://127.0.0.1:10000")
            .httpClient(new NoOpHttpClient())
            .buildClient();

        assertEquals(client.getAccountUrl(), "https://127.0.0.1:10000/");
    }

    /**
     * A fake service that accepts every request, recording each one.
     */
    private static WireTapHttpClient fakeService(List<HttpRequest> requests) {
        return new WireTapHttpClient(request -> Mono.just(respond(request)), requests::add);
    }

    private static HttpResponse respond(HttpRequest request) {
        int statusCode;
        if (request.getHttpMethod() == HttpMethod.PUT) {
            // Every lease operation except acquire returns 200.
            String leaseAction = request.getHeaders().getValue(HttpHeaderName.fromString("x-ms-lease-action"));
            statusCode = leaseAction == null || "acquire".equals(leaseAction) ? 201 : 200;
        } else if (request.getHttpMethod() == HttpMethod.DELETE) {
            statusCode = 202;
        } else {
            statusCode = 200;
        }

        HttpHeaders headers = new HttpHeaders().set(HttpHeaderName.CONTENT_LENGTH, "0")
            .set(HttpHeaderName.ETAG, "\"etag\"")
            .set(HttpHeaderName.LAST_MODIFIED, new DateTimeRfc1123(OffsetDateTime.now()).toString())
            .set(HttpHeaderName.fromString("x-ms-blob-type"), "BlockBlob")
            .set(HttpHeaderName.fromString("x-ms-sku-name"), "Standard_LRS")
            .set(HttpHeaderName.fromString("x-ms-account-kind"), "StorageV2")
            .set(HttpHeaderName.fromString("x-ms-is-hns-enabled"), "false");
        return new MockHttpResponse(request, statusCode, headers);
    }

    @ParameterizedTest
    @MethodSource("com.azure.storage.blob.BlobTestBase#requestPrioritySupplier")
    public void defaultRequestPriorityInheritedByServiceClients(Integer requestPriority) throws IOException {
        List<HttpRequest> requests = new CopyOnWriteArrayList<>();
        BlobServiceClient service = new BlobServiceClientBuilder().endpoint(ENDPOINT)
            .credential(new MockTokenCredential())
            .httpClient(fakeService(requests))
            .defaultRequestPriority(requestPriority)
            .buildClient();

        service.getAccountInfo();
        BlobContainerClient container = service.getBlobContainerClient("container");
        container.getProperties();
        container.getServiceClient().getAccountInfo();

        BlobClient blob = container.getBlobClient("blob");
        blob.getProperties();
        blob.getBlockBlobClient().getProperties();
        blob.getAppendBlobClient().getProperties();
        blob.getPageBlobClient().getProperties();
        blob.getSnapshotClient(TIMESTAMP).getProperties();
        blob.getVersionClient(TIMESTAMP).getProperties();
        blob.getEncryptionScopeClient("scope").getProperties();
        blob.getCustomerProvidedKeyClient(CUSTOMER_PROVIDED_KEY).getProperties();
        blob.getContainerClient().getProperties();
        container.getBlobVersionClient("blob", TIMESTAMP).getProperties();

        new SpecializedBlobClientBuilder().containerClient(container, "blob").buildBlockBlobClient().getProperties();
        new SpecializedBlobClientBuilder().blobClient(blob).buildPageBlobClient().getProperties();
        new BlobLeaseClientBuilder().blobClient(blob).buildClient().acquireLease(15);
        new BlobLeaseClientBuilder().containerClient(container).buildClient().acquireLease(15);

        try (OutputStream outputStream = blob.getBlockBlobClient().getBlobOutputStream(true)) {
            outputStream.write(new byte[] { 1 });
        }

        assertRequestPriorities(requests, requestPriority, 18);
    }

    @ParameterizedTest
    @MethodSource("com.azure.storage.blob.BlobTestBase#requestPrioritySupplier")
    public void defaultRequestPriorityInheritedByAsyncServiceClients(Integer requestPriority) {
        List<HttpRequest> requests = new CopyOnWriteArrayList<>();
        BlobServiceAsyncClient service = new BlobServiceClientBuilder().endpoint(ENDPOINT)
            .credential(new MockTokenCredential())
            .httpClient(fakeService(requests))
            .defaultRequestPriority(requestPriority)
            .buildAsyncClient();
        BlobContainerAsyncClient container = service.getBlobContainerAsyncClient("container");
        BlobAsyncClient blob = container.getBlobAsyncClient("blob");

        StepVerifier.create(service.getAccountInfo()
            .then(container.getProperties())
            .then(container.getServiceAsyncClient().getAccountInfo())
            .then(blob.getProperties())
            .then(blob.getBlockBlobAsyncClient().getProperties())
            .then(blob.getAppendBlobAsyncClient().getProperties())
            .then(blob.getPageBlobAsyncClient().getProperties())
            .then(blob.getSnapshotClient(TIMESTAMP).getProperties())
            .then(blob.getVersionClient(TIMESTAMP).getProperties())
            .then(blob.getEncryptionScopeAsyncClient("scope").getProperties())
            .then(blob.getCustomerProvidedKeyAsyncClient(CUSTOMER_PROVIDED_KEY).getProperties())
            .then(blob.getContainerAsyncClient().getProperties())
            .then(container.getBlobVersionAsyncClient("blob", TIMESTAMP).getProperties())
            .then(new SpecializedBlobClientBuilder().containerAsyncClient(container, "blob")
                .buildBlockBlobAsyncClient()
                .getProperties())
            .then(new SpecializedBlobClientBuilder().blobAsyncClient(blob).buildPageBlobAsyncClient().getProperties())
            .then(new BlobLeaseClientBuilder().blobAsyncClient(blob).buildAsyncClient().acquireLease(15))
            .then(new BlobLeaseClientBuilder().containerAsyncClient(container).buildAsyncClient().acquireLease(15))
            .then()).verifyComplete();

        assertRequestPriorities(requests, requestPriority, 17);
    }

    @ParameterizedTest
    @MethodSource("com.azure.storage.blob.BlobTestBase#requestPrioritySupplier")
    public void defaultRequestPrioritySentByClientBuilders(Integer requestPriority) {
        List<HttpRequest> requests = new CopyOnWriteArrayList<>();
        WireTapHttpClient httpClient = fakeService(requests);

        new BlobContainerClientBuilder().endpoint(ENDPOINT + "/container")
            .credential(new MockTokenCredential())
            .httpClient(httpClient)
            .defaultRequestPriority(requestPriority)
            .buildClient()
            .getProperties();
        new BlobClientBuilder().endpoint(ENDPOINT + "/container/blob")
            .credential(new MockTokenCredential())
            .httpClient(httpClient)
            .defaultRequestPriority(requestPriority)
            .buildClient()
            .getProperties();
        new SpecializedBlobClientBuilder().endpoint(ENDPOINT + "/container/blob")
            .credential(new MockTokenCredential())
            .httpClient(httpClient)
            .defaultRequestPriority(requestPriority)
            .buildAppendBlobClient()
            .getProperties();

        assertRequestPriorities(requests, requestPriority, 3);
    }

    @ParameterizedTest
    @ValueSource(booleans = { true, false })
    public void defaultRequestPrioritySentOnEveryUploadRequest(boolean async) {
        List<HttpRequest> requests = new CopyOnWriteArrayList<>();
        BlobServiceClientBuilder builder = new BlobServiceClientBuilder().endpoint(ENDPOINT)
            .credential(new MockTokenCredential())
            .httpClient(fakeService(requests))
            .defaultRequestPriority(5);
        BlobParallelUploadOptions options
            = new BlobParallelUploadOptions(BinaryData.fromBytes(new byte[4 * Constants.KB]))
                .setParallelTransferOptions(new ParallelTransferOptions().setBlockSizeLong((long) Constants.KB)
                    .setMaxSingleUploadSizeLong((long) Constants.KB)
                    .setMaxConcurrency(1));

        if (async) {
            StepVerifier.create(builder.buildAsyncClient()
                .getBlobContainerAsyncClient("container")
                .getBlobAsyncClient("blob")
                .uploadWithResponse(options)).expectNextCount(1).verifyComplete();
        } else {
            builder.buildClient()
                .getBlobContainerClient("container")
                .getBlobClient("blob")
                .uploadWithResponse(options, null, Context.NONE);
        }

        // 4 Put Block and 1 Put Block List requests.
        assertEquals(5, requests.size());
        assertRequestPriorities(requests, 5, 5);
    }

    @Test
    public void defaultRequestPriorityOmittedWhenUnset() {
        List<HttpRequest> requests = new CopyOnWriteArrayList<>();
        new BlobServiceClientBuilder().endpoint(ENDPOINT)
            .credential(new MockTokenCredential())
            .httpClient(fakeService(requests))
            .buildClient()
            .getBlobContainerClient("container")
            .getBlobClient("blob")
            .getProperties();

        assertEquals(1, requests.size());
        assertNull(requests.get(0).getHeaders().get(REQUEST_PRIORITY));
    }
}
