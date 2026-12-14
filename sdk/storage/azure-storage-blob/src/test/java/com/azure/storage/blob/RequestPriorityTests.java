// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.blob;

import com.azure.core.http.HttpHeaderName;
import com.azure.core.http.HttpRequest;
import com.azure.core.http.rest.PagedResponse;
import com.azure.core.http.rest.Response;
import com.azure.core.util.BinaryData;
import com.azure.core.util.Context;
import com.azure.storage.blob.models.AppendBlobItem;
import com.azure.storage.blob.models.BlobContainerProperties;
import com.azure.storage.blob.models.BlobItem;
import com.azure.storage.blob.models.BlobProperties;
import com.azure.storage.blob.models.BlockBlobItem;
import com.azure.storage.blob.models.ListBlobsOptions;
import com.azure.storage.blob.models.PageBlobItem;
import com.azure.storage.blob.models.StorageAccountInfo;
import com.azure.storage.blob.options.AppendBlobCreateOptions;
import com.azure.storage.blob.options.BlobAcquireLeaseOptions;
import com.azure.storage.blob.options.BlobDownloadToFileOptions;
import com.azure.storage.blob.options.BlobParallelUploadOptions;
import com.azure.storage.blob.options.BlobReleaseLeaseOptions;
import com.azure.storage.blob.options.BlockBlobCommitBlockListOptions;
import com.azure.storage.blob.options.BlockBlobSimpleUploadOptions;
import com.azure.storage.blob.options.PageBlobCreateOptions;
import com.azure.storage.blob.specialized.AppendBlobClient;
import com.azure.storage.blob.specialized.BlobClientBase;
import com.azure.storage.blob.specialized.BlobLeaseClient;
import com.azure.storage.blob.specialized.BlockBlobClient;
import com.azure.storage.blob.specialized.PageBlobClient;
import com.azure.storage.blob.specialized.SpecializedBlobClientBuilder;
import com.azure.storage.common.ParallelTransferOptions;
import com.azure.storage.common.implementation.Constants;
import com.azure.storage.common.test.shared.http.WireTapHttpClient;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests that the default request priority configured on a client builder is sent with every request made by the client
 * and the clients derived from it, and that the service applies it.
 */
public class RequestPriorityTests extends BlobTestBase {
    static final HttpHeaderName REQUEST_PRIORITY = HttpHeaderName.fromString("x-ms-request-priority");
    private static final int DEFAULT_SERVICE_PRIORITY = 3;

    private List<HttpRequest> observedRequests;

    static Stream<Arguments> requestPrioritySupplier() {
        return Stream.of(Arguments.of((Integer) null), Arguments.of(-1), Arguments.of(0), Arguments.of(5),
            Arguments.of(7), Arguments.of(8));
    }

    /**
     * The service honors priorities from 0 through 7. Unset or out-of-range values fall back to the default priority.
     */
    static String getEffectivePriority(Integer requestPriority) {
        return String.valueOf(requestPriority != null && requestPriority >= 0 && requestPriority <= 7
            ? requestPriority
            : DEFAULT_SERVICE_PRIORITY);
    }

    /**
     * Asserts that every observed request sent the configured priority, or no priority when none was configured.
     */
    static void assertRequestPriorities(List<HttpRequest> requests, Integer requestPriority, int minimumRequests) {
        assertTrue(requests.size() >= minimumRequests,
            "Expected at least " + minimumRequests + " requests but observed " + requests.size());
        String expected = requestPriority == null ? null : requestPriority.toString();
        for (HttpRequest request : requests) {
            assertEquals(expected, request.getHeaders().getValue(REQUEST_PRIORITY),
                "Unexpected " + REQUEST_PRIORITY + " on " + request.getHttpMethod() + " " + request.getUrl());
        }
    }

    static void assertResponsePriority(Response<?> response, Integer requestPriority) {
        assertEquals(getEffectivePriority(requestPriority), response.getHeaders().getValue(REQUEST_PRIORITY),
            "Unexpected effective priority on " + response.getRequest().getHttpMethod() + " "
                + response.getRequest().getUrl());
    }

    private BlobServiceClient getPriorityServiceClient(Integer requestPriority) {
        observedRequests = new CopyOnWriteArrayList<>();
        return getServiceClientBuilder(ENVIRONMENT.getPrimaryAccount().getCredential(),
            ENVIRONMENT.getPrimaryAccount().getBlobEndpoint()).defaultRequestPriority(requestPriority)
                .httpClient(new WireTapHttpClient(getHttpClient(), observedRequests::add))
                .buildClient();
    }

    private BlobContainerClient createContainer(BlobServiceClient service) {
        BlobContainerClient container = service.getBlobContainerClient(generateContainerName());
        container.create();
        return container;
    }

    @ParameterizedTest
    @MethodSource("requestPrioritySupplier")
    public void singleRequestOperations(Integer requestPriority) {
        BlobServiceClient service = getPriorityServiceClient(requestPriority);
        BlobContainerClient container = createContainer(service);
        BlobClient blob = container.getBlobClient(generateBlobName());

        Response<BlockBlobItem> upload = blob.uploadWithResponse(
            new BlobParallelUploadOptions(BinaryData.fromBytes(getRandomByteArray(Constants.KB))), null, Context.NONE);
        Response<BlobProperties> properties = blob.getPropertiesWithResponse(null, null, Context.NONE);
        Response<BlobContainerProperties> containerProperties
            = container.getPropertiesWithResponse(null, null, Context.NONE);
        Response<StorageAccountInfo> accountInfo = service.getAccountInfoWithResponse(null, Context.NONE);

        BlobLeaseClient lease = createLeaseClient(blob, testResourceNamer.randomUuid());
        Response<String> acquired = lease.acquireLeaseWithResponse(new BlobAcquireLeaseOptions(15), null, Context.NONE);
        Response<Void> released = lease.releaseLeaseWithResponse(new BlobReleaseLeaseOptions(), null, Context.NONE);

        assertResponsePriority(upload, requestPriority);
        assertResponsePriority(properties, requestPriority);
        assertResponsePriority(containerProperties, requestPriority);
        assertResponsePriority(accountInfo, requestPriority);
        assertResponsePriority(acquired, requestPriority);
        assertResponsePriority(released, requestPriority);
        assertRequestPriorities(observedRequests, requestPriority, 7);
    }

    @ParameterizedTest
    @MethodSource("requestPrioritySupplier")
    public void multiRequestOperations(Integer requestPriority) throws IOException {
        BlobServiceClient service = getPriorityServiceClient(requestPriority);
        BlobContainerClient container = createContainer(service);
        BlobClient blob = container.getBlobClient(generateBlobName());
        BlockBlobClient blockBlob = blob.getBlockBlobClient();
        byte[] data = getRandomByteArray(4 * Constants.KB);

        // Staged upload. Block IDs come from the test resource namer so the requests replay in playback.
        List<String> blockIds = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            String blockId = getBlockID();
            blockIds.add(blockId);
            blockBlob.stageBlock(blockId,
                BinaryData.fromBytes(Arrays.copyOfRange(data, i * Constants.KB, (i + 1) * Constants.KB)));
        }
        Response<BlockBlobItem> commit
            = blockBlob.commitBlockListWithResponse(new BlockBlobCommitBlockListOptions(blockIds), null, Context.NONE);

        // Partitioned download with multiple ranged GETs.
        Path downloadPath = Files.createTempFile(generateBlobName(), ".tmp");
        Files.delete(downloadPath);
        try {
            Response<BlobProperties> download = blob.downloadToFileWithResponse(
                new BlobDownloadToFileOptions(downloadPath.toString()).setParallelTransferOptions(
                    new ParallelTransferOptions().setBlockSizeLong((long) Constants.KB).setMaxConcurrency(1)),
                null, Context.NONE);

            assertResponsePriority(download, requestPriority);
            assertArrayEquals(data, Files.readAllBytes(downloadPath));
        } finally {
            Files.deleteIfExists(downloadPath);
        }

        // Paging.
        List<BlobItem> blobs = new ArrayList<>();
        for (PagedResponse<BlobItem> page : container.listBlobs(new ListBlobsOptions().setMaxResultsPerPage(1), null)
            .iterableByPage()) {
            blobs.addAll(page.getValue());
            assertResponsePriority(page, requestPriority);
        }

        assertResponsePriority(commit, requestPriority);
        assertEquals(1, blobs.size());
        // Container create, 4 Put Block, 1 Put Block List, 4 ranged GETs, and 1 list request.
        assertRequestPriorities(observedRequests, requestPriority, 11);
    }

    @ParameterizedTest
    @MethodSource("requestPrioritySupplier")
    public void derivedClientsInheritPriority(Integer requestPriority) {
        BlobServiceClient service = getPriorityServiceClient(requestPriority);
        BlobContainerClient container = createContainer(service);

        BlobClient blob = container.getBlobClient(generateBlobName());
        BlockBlobClient blockBlob = container.getBlobClient(generateBlobName()).getBlockBlobClient();
        AppendBlobClient appendBlob = container.getBlobClient(generateBlobName()).getAppendBlobClient();
        PageBlobClient pageBlob
            = new SpecializedBlobClientBuilder().containerClient(container, generateBlobName()).buildPageBlobClient();

        blob.upload(BinaryData.fromBytes(getRandomByteArray(Constants.KB)));
        Response<BlockBlobItem> blockUpload = blockBlob.uploadWithResponse(
            new BlockBlobSimpleUploadOptions(BinaryData.fromBytes(getRandomByteArray(Constants.KB))), null,
            Context.NONE);
        Response<AppendBlobItem> appendCreate
            = appendBlob.createWithResponse(new AppendBlobCreateOptions(), null, Context.NONE);
        Response<PageBlobItem> pageCreate
            = pageBlob.createWithResponse(new PageBlobCreateOptions(Constants.KB), null, Context.NONE);
        Response<BlobContainerProperties> parentProperties
            = blob.getContainerClient().getPropertiesWithResponse(null, null, Context.NONE);
        BlobClientBase snapshot = blob.createSnapshotWithResponse(null, null, null, Context.NONE).getValue();
        Response<BlobProperties> snapshotProperties = snapshot.getPropertiesWithResponse(null, null, Context.NONE);
        Response<StorageAccountInfo> parentServiceInfo
            = container.getServiceClient().getAccountInfoWithResponse(null, Context.NONE);

        assertResponsePriority(blockUpload, requestPriority);
        assertResponsePriority(appendCreate, requestPriority);
        assertResponsePriority(pageCreate, requestPriority);
        assertResponsePriority(parentProperties, requestPriority);
        assertResponsePriority(snapshotProperties, requestPriority);
        assertResponsePriority(parentServiceInfo, requestPriority);
        assertRequestPriorities(observedRequests, requestPriority, 9);
    }
}
