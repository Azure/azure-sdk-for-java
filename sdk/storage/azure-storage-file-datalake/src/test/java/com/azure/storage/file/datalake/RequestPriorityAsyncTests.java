// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.file.datalake;

import com.azure.core.http.HttpRequest;
import com.azure.core.util.BinaryData;
import com.azure.storage.common.ParallelTransferOptions;
import com.azure.storage.common.implementation.Constants;
import com.azure.storage.common.test.shared.http.WireTapHttpClient;
import com.azure.storage.file.datalake.models.ListPathsOptions;
import com.azure.storage.file.datalake.models.PathItem;
import com.azure.storage.file.datalake.options.DataLakeFileAppendOptions;
import com.azure.storage.file.datalake.options.DataLakeFileFlushOptions;
import com.azure.storage.file.datalake.options.DataLakePathCreateOptions;
import com.azure.storage.file.datalake.options.FileParallelUploadOptions;
import com.azure.storage.file.datalake.options.PathSetAccessControlRecursiveOptions;
import com.azure.storage.file.datalake.options.ReadToFileOptions;
import com.azure.storage.file.datalake.specialized.DataLakeLeaseAsyncClient;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import reactor.test.StepVerifier;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static com.azure.storage.file.datalake.RequestPriorityTests.ACCESS_CONTROL_LIST;
import static com.azure.storage.file.datalake.RequestPriorityTests.assertRequestPriorities;
import static com.azure.storage.file.datalake.RequestPriorityTests.assertResponsePriority;
import static com.azure.storage.file.datalake.RequestPriorityTests.concat;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Async counterpart of {@link RequestPriorityTests}.
 */
public class RequestPriorityAsyncTests extends DataLakeTestBase {
    private List<HttpRequest> observedRequests;

    private DataLakeServiceAsyncClient getPriorityServiceAsyncClient(Integer requestPriority) {
        observedRequests = new CopyOnWriteArrayList<>();
        return getServiceClientBuilder(ENVIRONMENT.getDataLakeAccount()).defaultRequestPriority(requestPriority)
            .httpClient(new WireTapHttpClient(getHttpClient(), observedRequests::add))
            .buildAsyncClient();
    }

    private DataLakeFileSystemAsyncClient createFileSystem(DataLakeServiceAsyncClient service) {
        DataLakeFileSystemAsyncClient fileSystem = service.getFileSystemAsyncClient(generateFileSystemName());
        StepVerifier.create(fileSystem.create()).verifyComplete();
        return fileSystem;
    }

    @ParameterizedTest
    @MethodSource("com.azure.storage.file.datalake.RequestPriorityTests#requestPrioritySupplier")
    public void singleRequestOperations(Integer requestPriority) {
        DataLakeServiceAsyncClient service = getPriorityServiceAsyncClient(requestPriority);
        DataLakeFileSystemAsyncClient fileSystem = createFileSystem(service);
        DataLakeFileAsyncClient file = fileSystem.getFileAsyncClient(generatePathName());

        // DFS endpoint.
        StepVerifier.create(file.createWithResponse(new DataLakePathCreateOptions()))
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();
        StepVerifier.create(file.getAccessControlWithResponse(false, null))
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();

        // Blob endpoint.
        StepVerifier.create(file.getPropertiesWithResponse(null))
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();
        StepVerifier.create(fileSystem.getPropertiesWithResponse(null))
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();
        StepVerifier.create(service.getPropertiesWithResponse())
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();

        DataLakeLeaseAsyncClient lease = createLeaseAsyncClient(file, testResourceNamer.randomUuid());
        StepVerifier.create(lease.acquireLeaseWithResponse(15, null))
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();
        StepVerifier.create(lease.releaseLeaseWithResponse(null))
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();

        assertRequestPriorities(observedRequests, requestPriority, 8);
    }

    @ParameterizedTest
    @MethodSource("com.azure.storage.file.datalake.RequestPriorityTests#requestPrioritySupplier")
    public void multiRequestOperations(Integer requestPriority) throws IOException {
        DataLakeServiceAsyncClient service = getPriorityServiceAsyncClient(requestPriority);
        DataLakeFileSystemAsyncClient fileSystem = createFileSystem(service);
        DataLakeDirectoryAsyncClient directory = fileSystem.getDirectoryAsyncClient(generatePathName());
        DataLakeFileAsyncClient file = directory.getFileAsyncClient(generatePathName());
        int dataSize = 4 * Constants.KB;
        byte[] data = getRandomByteArray(dataSize);
        byte[] appendData = getRandomByteArray(Constants.KB);

        StepVerifier.create(directory.create()).expectNextCount(1).verifyComplete();

        // Partitioned upload: create, appends, and flush.
        StepVerifier
            .create(file.uploadWithResponse(new FileParallelUploadOptions(BinaryData.fromBytes(data))
                .setParallelTransferOptions(new ParallelTransferOptions().setBlockSizeLong((long) Constants.KB)
                    .setMaxSingleUploadSizeLong((long) Constants.KB)
                    .setMaxConcurrency(1))))
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();

        // Explicit append and flush.
        StepVerifier
            .create(
                file.appendWithResponse(BinaryData.fromBytes(appendData), dataSize, new DataLakeFileAppendOptions()))
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();
        StepVerifier.create(file.flushWithResponse(dataSize + appendData.length, new DataLakeFileFlushOptions()))
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();

        // Partitioned read with multiple ranged GETs.
        Path readPath = Files.createTempFile(generatePathName(), ".tmp");
        Files.delete(readPath);
        try {
            StepVerifier
                .create(
                    file.readToFileWithResponse(new ReadToFileOptions(readPath.toString()).setRangeGetContentMd5(false)
                        .setParallelTransferOptions(
                            new ParallelTransferOptions().setBlockSizeLong((long) Constants.KB).setMaxConcurrency(1))))
                .assertNext(response -> assertResponsePriority(response, requestPriority))
                .verifyComplete();

            assertArrayEquals(concat(data, appendData), Files.readAllBytes(readPath));
        } finally {
            Files.deleteIfExists(readPath);
        }

        // Paging.
        List<PathItem> paths = new ArrayList<>();
        StepVerifier.create(fileSystem.listPaths(new ListPathsOptions().setRecursive(true).setMaxResults(1)).byPage())
            .thenConsumeWhile(page -> {
                paths.addAll(page.getValue());
                assertResponsePriority(page, requestPriority);
                return true;
            })
            .verifyComplete();

        // Recursive access control in batches, which sends one request per batch.
        StepVerifier.create(directory.createSubdirectory(generatePathName())).expectNextCount(1).verifyComplete();
        StepVerifier.create(directory.createFile(generatePathName())).expectNextCount(1).verifyComplete();
        StepVerifier.create(directory.setAccessControlRecursiveWithResponse(
            new PathSetAccessControlRecursiveOptions(ACCESS_CONTROL_LIST).setBatchSize(1))).assertNext(response -> {
                assertEquals(2, response.getValue().getCounters().getChangedDirectoriesCount());
                assertEquals(2, response.getValue().getCounters().getChangedFilesCount());
                assertEquals(0, response.getValue().getCounters().getFailedChangesCount());
            }).verifyComplete();

        assertEquals(2, paths.size());
        // Upload: create, 4 appends, and flush; append and flush; read: 5 ranged GETs; list: 2 pages; recursive ACL
        // batches.
        assertRequestPriorities(observedRequests, requestPriority, 18);
    }

    @ParameterizedTest
    @MethodSource("com.azure.storage.file.datalake.RequestPriorityTests#requestPrioritySupplier")
    public void derivedClientsInheritPriority(Integer requestPriority) {
        DataLakeServiceAsyncClient service = getPriorityServiceAsyncClient(requestPriority);
        DataLakeFileSystemAsyncClient fileSystem = createFileSystem(service);

        DataLakeDirectoryAsyncClient directory = fileSystem.getDirectoryAsyncClient(generatePathName());
        DataLakeDirectoryAsyncClient subdirectory = directory.getSubdirectoryAsyncClient(generatePathName());
        DataLakeFileAsyncClient file = subdirectory.getFileAsyncClient(generatePathName());
        DataLakeFileAsyncClient rootFile = fileSystem.getFileAsyncClient(generatePathName());

        StepVerifier.create(directory.createWithResponse(new DataLakePathCreateOptions()))
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();
        StepVerifier.create(subdirectory.createWithResponse(new DataLakePathCreateOptions()))
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();
        StepVerifier.create(file.createWithResponse(new DataLakePathCreateOptions()))
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();
        StepVerifier.create(rootFile.createWithResponse(new DataLakePathCreateOptions()))
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();
        StepVerifier
            .create(service.getFileSystemAsyncClient(fileSystem.getFileSystemName()).getPropertiesWithResponse(null))
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();

        String destinationPath = directory.getDirectoryPath() + "/" + generatePathName();
        StepVerifier
            .create(file.renameWithResponse(null, destinationPath, null, null)
                .flatMap(response -> response.getValue()
                    .getPropertiesWithResponse(null)
                    .doOnNext(properties -> assertResponsePriority(properties, requestPriority))
                    .then(response.getValue().getAccessControlWithResponse(false, null))))
            .assertNext(response -> assertResponsePriority(response, requestPriority))
            .verifyComplete();

        assertRequestPriorities(observedRequests, requestPriority, 9);
    }
}
