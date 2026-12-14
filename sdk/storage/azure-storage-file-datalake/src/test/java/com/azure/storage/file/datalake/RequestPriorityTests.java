// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.file.datalake;

import com.azure.core.http.HttpHeaderName;
import com.azure.core.http.HttpRequest;
import com.azure.core.http.rest.PagedResponse;
import com.azure.core.http.rest.Response;
import com.azure.core.util.BinaryData;
import com.azure.core.util.Context;
import com.azure.storage.common.ParallelTransferOptions;
import com.azure.storage.common.implementation.Constants;
import com.azure.storage.common.test.shared.http.WireTapHttpClient;
import com.azure.storage.file.datalake.models.AccessControlChangeResult;
import com.azure.storage.file.datalake.models.DataLakeServiceProperties;
import com.azure.storage.file.datalake.models.FileSystemProperties;
import com.azure.storage.file.datalake.models.ListPathsOptions;
import com.azure.storage.file.datalake.models.PathAccessControl;
import com.azure.storage.file.datalake.models.PathAccessControlEntry;
import com.azure.storage.file.datalake.models.PathInfo;
import com.azure.storage.file.datalake.models.PathItem;
import com.azure.storage.file.datalake.models.PathProperties;
import com.azure.storage.file.datalake.options.DataLakeFileAppendOptions;
import com.azure.storage.file.datalake.options.DataLakeFileFlushOptions;
import com.azure.storage.file.datalake.options.DataLakePathCreateOptions;
import com.azure.storage.file.datalake.options.FileParallelUploadOptions;
import com.azure.storage.file.datalake.options.PathSetAccessControlRecursiveOptions;
import com.azure.storage.file.datalake.options.ReadToFileOptions;
import com.azure.storage.file.datalake.specialized.DataLakeLeaseClient;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests that the default request priority configured on a Data Lake client builder is sent with every request made to
 * the DFS and Blob endpoints by the client and the clients derived from it, and that the service applies it.
 */
public class RequestPriorityTests extends DataLakeTestBase {
    static final HttpHeaderName REQUEST_PRIORITY = HttpHeaderName.fromString("x-ms-request-priority");
    static final List<PathAccessControlEntry> ACCESS_CONTROL_LIST
        = PathAccessControlEntry.parseList("user::rwx,group::r-x,other::---");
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

    static byte[] concat(byte[] first, byte[] second) {
        return ByteBuffer.allocate(first.length + second.length).put(first).put(second).array();
    }

    private DataLakeServiceClient getPriorityServiceClient(Integer requestPriority) {
        observedRequests = new CopyOnWriteArrayList<>();
        return getServiceClientBuilder(ENVIRONMENT.getDataLakeAccount()).defaultRequestPriority(requestPriority)
            .httpClient(new WireTapHttpClient(getHttpClient(), observedRequests::add))
            .buildClient();
    }

    private DataLakeFileSystemClient createFileSystem(DataLakeServiceClient service) {
        DataLakeFileSystemClient fileSystem = service.getFileSystemClient(generateFileSystemName());
        fileSystem.create();
        return fileSystem;
    }

    @ParameterizedTest
    @MethodSource("requestPrioritySupplier")
    public void singleRequestOperations(Integer requestPriority) {
        DataLakeServiceClient service = getPriorityServiceClient(requestPriority);
        DataLakeFileSystemClient fileSystem = createFileSystem(service);
        DataLakeFileClient file = fileSystem.getFileClient(generatePathName());

        // DFS endpoint.
        Response<PathInfo> create = file.createWithResponse(new DataLakePathCreateOptions(), null, Context.NONE);
        Response<PathAccessControl> accessControl = file.getAccessControlWithResponse(false, null, null, Context.NONE);

        // Blob endpoint.
        Response<PathProperties> properties = file.getPropertiesWithResponse(null, null, Context.NONE);
        Response<FileSystemProperties> fileSystemProperties
            = fileSystem.getPropertiesWithResponse(null, null, Context.NONE);
        Response<DataLakeServiceProperties> serviceProperties = service.getPropertiesWithResponse(null, Context.NONE);

        DataLakeLeaseClient lease = createLeaseClient(file, testResourceNamer.randomUuid());
        Response<String> acquired = lease.acquireLeaseWithResponse(15, null, null, Context.NONE);
        Response<Void> released = lease.releaseLeaseWithResponse(null, null, Context.NONE);

        assertResponsePriority(create, requestPriority);
        assertResponsePriority(accessControl, requestPriority);
        assertResponsePriority(properties, requestPriority);
        assertResponsePriority(fileSystemProperties, requestPriority);
        assertResponsePriority(serviceProperties, requestPriority);
        assertResponsePriority(acquired, requestPriority);
        assertResponsePriority(released, requestPriority);
        assertRequestPriorities(observedRequests, requestPriority, 8);
    }

    @ParameterizedTest
    @MethodSource("requestPrioritySupplier")
    public void multiRequestOperations(Integer requestPriority) throws IOException {
        DataLakeServiceClient service = getPriorityServiceClient(requestPriority);
        DataLakeFileSystemClient fileSystem = createFileSystem(service);
        DataLakeDirectoryClient directory = fileSystem.getDirectoryClient(generatePathName());
        DataLakeFileClient file = directory.getFileClient(generatePathName());
        int dataSize = 4 * Constants.KB;
        byte[] data = getRandomByteArray(dataSize);
        byte[] appendData = getRandomByteArray(Constants.KB);

        directory.create();

        // Partitioned upload: create, appends, and flush.
        Response<PathInfo> upload = file.uploadWithResponse(new FileParallelUploadOptions(BinaryData.fromBytes(data))
            .setParallelTransferOptions(new ParallelTransferOptions().setBlockSizeLong((long) Constants.KB)
                .setMaxSingleUploadSizeLong((long) Constants.KB)
                .setMaxConcurrency(1)),
            null, Context.NONE);

        // Explicit append and flush.
        Response<Void> append = file.appendWithResponse(BinaryData.fromBytes(appendData), dataSize,
            new DataLakeFileAppendOptions(), null, Context.NONE);
        Response<PathInfo> flush
            = file.flushWithResponse(dataSize + appendData.length, new DataLakeFileFlushOptions(), null, Context.NONE);

        // Partitioned read with multiple ranged GETs.
        Path readPath = Files.createTempFile(generatePathName(), ".tmp");
        Files.delete(readPath);
        try {
            Response<PathProperties> read = file.readToFileWithResponse(
                new ReadToFileOptions(readPath.toString()).setRangeGetContentMd5(false)
                    .setParallelTransferOptions(
                        new ParallelTransferOptions().setBlockSizeLong((long) Constants.KB).setMaxConcurrency(1)),
                null, Context.NONE);

            assertResponsePriority(read, requestPriority);
            assertArrayEquals(concat(data, appendData), Files.readAllBytes(readPath));
        } finally {
            Files.deleteIfExists(readPath);
        }

        // Paging.
        List<PathItem> paths = new ArrayList<>();
        for (PagedResponse<PathItem> page : fileSystem
            .listPaths(new ListPathsOptions().setRecursive(true).setMaxResults(1), null)
            .iterableByPage()) {
            paths.addAll(page.getValue());
            assertResponsePriority(page, requestPriority);
        }

        // Recursive access control in batches, which sends one request per batch.
        directory.createSubdirectory(generatePathName());
        directory.createFile(generatePathName());
        Response<AccessControlChangeResult> aclResult = directory.setAccessControlRecursiveWithResponse(
            new PathSetAccessControlRecursiveOptions(ACCESS_CONTROL_LIST).setBatchSize(1), null, Context.NONE);

        assertResponsePriority(upload, requestPriority);
        assertResponsePriority(append, requestPriority);
        assertResponsePriority(flush, requestPriority);
        assertEquals(2, paths.size());
        assertEquals(2, aclResult.getValue().getCounters().getChangedDirectoriesCount());
        assertEquals(2, aclResult.getValue().getCounters().getChangedFilesCount());
        assertEquals(0, aclResult.getValue().getCounters().getFailedChangesCount());
        // Upload: create, 4 appends, and flush; append and flush; read: 5 ranged GETs; list: 2 pages; recursive ACL
        // batches.
        assertRequestPriorities(observedRequests, requestPriority, 18);
    }

    @ParameterizedTest
    @MethodSource("requestPrioritySupplier")
    public void derivedClientsInheritPriority(Integer requestPriority) {
        DataLakeServiceClient service = getPriorityServiceClient(requestPriority);
        DataLakeFileSystemClient fileSystem = createFileSystem(service);

        DataLakeDirectoryClient directory = fileSystem.getDirectoryClient(generatePathName());
        DataLakeDirectoryClient subdirectory = directory.getSubdirectoryClient(generatePathName());
        DataLakeFileClient file = subdirectory.getFileClient(generatePathName());
        DataLakeFileClient rootFile = fileSystem.getFileClient(generatePathName());

        Response<PathInfo> directoryCreate
            = directory.createWithResponse(new DataLakePathCreateOptions(), null, Context.NONE);
        Response<PathInfo> subdirectoryCreate
            = subdirectory.createWithResponse(new DataLakePathCreateOptions(), null, Context.NONE);
        Response<PathInfo> fileCreate = file.createWithResponse(new DataLakePathCreateOptions(), null, Context.NONE);
        Response<PathInfo> rootFileCreate
            = rootFile.createWithResponse(new DataLakePathCreateOptions(), null, Context.NONE);

        Response<FileSystemProperties> derivedFileSystemProperties
            = service.getFileSystemClient(fileSystem.getFileSystemName())
                .getPropertiesWithResponse(null, null, Context.NONE);

        DataLakeFileClient renamed
            = file
                .renameWithResponse(null, directory.getDirectoryPath() + "/" + generatePathName(), null, null, null,
                    Context.NONE)
                .getValue();
        Response<PathProperties> renamedProperties = renamed.getPropertiesWithResponse(null, null, Context.NONE);
        Response<PathAccessControl> renamedAccessControl
            = renamed.getAccessControlWithResponse(false, null, null, Context.NONE);

        assertResponsePriority(directoryCreate, requestPriority);
        assertResponsePriority(subdirectoryCreate, requestPriority);
        assertResponsePriority(fileCreate, requestPriority);
        assertResponsePriority(rootFileCreate, requestPriority);
        assertResponsePriority(derivedFileSystemProperties, requestPriority);
        assertResponsePriority(renamedProperties, requestPriority);
        assertResponsePriority(renamedAccessControl, requestPriority);
        assertRequestPriorities(observedRequests, requestPriority, 9);
    }
}
