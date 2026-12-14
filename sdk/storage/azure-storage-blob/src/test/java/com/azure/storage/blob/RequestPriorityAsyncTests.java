// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.blob;

import com.azure.core.http.HttpRequest;
import com.azure.core.util.BinaryData;
import com.azure.storage.blob.models.BlobItem;
import com.azure.storage.blob.models.ListBlobsOptions;
import com.azure.storage.blob.options.AppendBlobCreateOptions;
import com.azure.storage.blob.options.BlobAcquireLeaseOptions;
import com.azure.storage.blob.options.BlobDownloadToFileOptions;
import com.azure.storage.blob.options.BlobParallelUploadOptions;
import com.azure.storage.blob.options.BlobReleaseLeaseOptions;
import com.azure.storage.blob.options.BlockBlobCommitBlockListOptions;
import com.azure.storage.blob.options.BlockBlobSimpleUploadOptions;
import com.azure.storage.blob.options.PageBlobCreateOptions;
import com.azure.storage.blob.specialized.AppendBlobAsyncClient;
import com.azure.storage.blob.specialized.BlobLeaseAsyncClient;
import com.azure.storage.blob.specialized.BlockBlobAsyncClient;
import com.azure.storage.blob.specialized.PageBlobAsyncClient;
import com.azure.storage.blob.specialized.SpecializedBlobClientBuilder;
import com.azure.storage.common.ParallelTransferOptions;
import com.azure.storage.common.implementation.Constants;
import com.azure.storage.common.test.shared.http.WireTapHttpClient;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import reactor.test.StepVerifier;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static com.azure.storage.blob.RequestPriorityTests.assertRequestPriorities;
import static com.azure.storage.blob.RequestPriorityTests.assertResponsePriority;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Async counterpart of {@link RequestPriorityTests}.
 */
public class RequestPriorityAsyncTests extends BlobTestBase {
    private List<HttpRequest> observedRequests;

    private BlobServiceAsyncClient getPriorityServiceAsyncClient(Integer requestPriority) {
        observedRequests = new CopyOnWriteArrayList<>();
        return getServiceClientBuilder(ENVIRONMENT.getPrimaryAccount().getCredential(),
            ENVIRONMENT.getPrimaryAccount().getBlobEndpoint()).defaultRequestPriority(requestPriority)
                .httpClient(new WireTapHttpClient(getHttpClient(), observedRequests::add))
                .buildAsyncClient();
    }

    private BlobContainerAsyncClient createContainer(BlobServiceAsyncClient service) {
        BlobContainerAsyncClient container = service.getBlobContainerAsyncClient(generateContainerName());
        StepVerifier.create(container.create()).verifyComplete();
        return container;
    }

    @ParameterizedTest
    @MethodSource("com.azure.storage.blob.RequestPriorityTests#requestPrioritySupplier")
    public void singleRequestOperations(Integer requestPriority) {
        BlobServiceAsyncClient service = getPriorityServiceAsyncClient(requestPriority);
        BlobContainerAsyncClient container = createContainer(service);
        BlobAsyncClient blob = container.getBlobAsyncClient(generateBlobName());

        StepVerifier
            .create(blob.uploadWithResponse(
                new BlobParallelUploadOptions(BinaryData.fromBytes(getRandomByteArray(Constants.KB)))))
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();
        StepVerifier.create(blob.getPropertiesWithResponse(null))
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();
        StepVerifier.create(container.getPropertiesWithResponse(null))
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();
        StepVerifier.create(service.getAccountInfoWithResponse())
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();

        BlobLeaseAsyncClient lease = createLeaseAsyncClient(blob, testResourceNamer.randomUuid());
        StepVerifier.create(lease.acquireLeaseWithResponse(new BlobAcquireLeaseOptions(15)))
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();
        StepVerifier.create(lease.releaseLeaseWithResponse(new BlobReleaseLeaseOptions()))
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();

        assertRequestPriorities(observedRequests, requestPriority, 7);
    }

    @ParameterizedTest
    @MethodSource("com.azure.storage.blob.RequestPriorityTests#requestPrioritySupplier")
    public void multiRequestOperations(Integer requestPriority) throws IOException {
        BlobServiceAsyncClient service = getPriorityServiceAsyncClient(requestPriority);
        BlobContainerAsyncClient container = createContainer(service);
        BlobAsyncClient blob = container.getBlobAsyncClient(generateBlobName());
        BlockBlobAsyncClient blockBlob = blob.getBlockBlobAsyncClient();
        byte[] data = getRandomByteArray(4 * Constants.KB);

        // Staged upload. Block IDs come from the test resource namer so the requests replay in playback.
        List<String> blockIds = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            String blockId = getBlockID();
            blockIds.add(blockId);
            StepVerifier
                .create(blockBlob.stageBlock(blockId,
                    BinaryData.fromBytes(Arrays.copyOfRange(data, i * Constants.KB, (i + 1) * Constants.KB))))
                .verifyComplete();
        }
        StepVerifier.create(blockBlob.commitBlockListWithResponse(new BlockBlobCommitBlockListOptions(blockIds)))
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();

        // Partitioned download with multiple ranged GETs.
        Path downloadPath = Files.createTempFile(generateBlobName(), ".tmp");
        Files.delete(downloadPath);
        try {
            StepVerifier
                .create(blob.downloadToFileWithResponse(
                    new BlobDownloadToFileOptions(downloadPath.toString()).setParallelTransferOptions(
                        new ParallelTransferOptions().setBlockSizeLong((long) Constants.KB).setMaxConcurrency(1))))
                .assertNext(response -> assertResponsePriority(response, requestPriority))
                .verifyComplete();

            assertArrayEquals(data, Files.readAllBytes(downloadPath));
        } finally {
            Files.deleteIfExists(downloadPath);
        }

        // Paging.
        List<BlobItem> blobs = new ArrayList<>();
        StepVerifier.create(container.listBlobs(new ListBlobsOptions().setMaxResultsPerPage(1)).byPage())
            .thenConsumeWhile(page -> {
                blobs.addAll(page.getValue());
                assertResponsePriority(page, requestPriority);
                return true;
            })
            .verifyComplete();

        assertEquals(1, blobs.size());
        // Container create, 4 Put Block, 1 Put Block List, 4 ranged GETs, and 1 list request.
        assertRequestPriorities(observedRequests, requestPriority, 11);
    }

    @ParameterizedTest
    @MethodSource("com.azure.storage.blob.RequestPriorityTests#requestPrioritySupplier")
    public void derivedClientsInheritPriority(Integer requestPriority) {
        BlobServiceAsyncClient service = getPriorityServiceAsyncClient(requestPriority);
        BlobContainerAsyncClient container = createContainer(service);

        BlobAsyncClient blob = container.getBlobAsyncClient(generateBlobName());
        BlockBlobAsyncClient blockBlob = container.getBlobAsyncClient(generateBlobName()).getBlockBlobAsyncClient();
        AppendBlobAsyncClient appendBlob = container.getBlobAsyncClient(generateBlobName()).getAppendBlobAsyncClient();
        PageBlobAsyncClient pageBlob
            = new SpecializedBlobClientBuilder().containerAsyncClient(container, generateBlobName())
                .buildPageBlobAsyncClient();

        StepVerifier.create(blob.upload(BinaryData.fromBytes(getRandomByteArray(Constants.KB))))
            .expectNextCount(1)
            .verifyComplete();
        StepVerifier
            .create(blockBlob.uploadWithResponse(
                new BlockBlobSimpleUploadOptions(BinaryData.fromBytes(getRandomByteArray(Constants.KB)))))
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();
        StepVerifier.create(appendBlob.createWithResponse(new AppendBlobCreateOptions()))
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();
        StepVerifier.create(pageBlob.createWithResponse(new PageBlobCreateOptions(Constants.KB)))
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();
        StepVerifier.create(blob.getContainerAsyncClient().getPropertiesWithResponse(null))
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();
        StepVerifier
            .create(blob.createSnapshotWithResponse(null, null)
                .flatMap(response -> response.getValue().getPropertiesWithResponse(null)))
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();
        StepVerifier.create(container.getServiceAsyncClient().getAccountInfoWithResponse())
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();

        assertRequestPriorities(observedRequests, requestPriority, 9);
    }
}
