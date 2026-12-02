// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.file.share;

import com.azure.core.http.HttpHeaderName;
import com.azure.core.http.HttpHeaders;
import com.azure.core.http.HttpMethod;
import com.azure.core.http.HttpPipeline;
import com.azure.core.http.HttpPipelineBuilder;
import com.azure.core.http.HttpRequest;
import com.azure.core.test.http.MockHttpResponse;
import com.azure.core.test.utils.MockTokenCredential;
import com.azure.storage.file.share.models.CopyableFileSmbPropertiesList;
import com.azure.storage.file.share.models.NtfsFileAttributes;
import com.azure.storage.file.share.models.PermissionCopyModeType;
import com.azure.storage.file.share.options.ShareFileCopyOptions;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Tests the SMB headers {@link ShareFileClient#beginCopy} and {@link ShareFileAsyncClient#beginCopy} send for the SMB
 * properties and copy flags of a {@link ShareFileCopyOptions}.
 */
public class ShareFileCopyRequestTests {
    private static final String SOURCE_URL = "https://account.file.core.windows.net/share/source";
    private static final OffsetDateTime TIME = OffsetDateTime.parse("2026-01-02T03:04:05.1234567Z");
    private static final String SMB_TIME = "2026-01-02T03:04:05.1234567Z";

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    public void sendsSetSmbProperties(boolean async) {
        EnumSet<NtfsFileAttributes> attributes = EnumSet.of(NtfsFileAttributes.READ_ONLY, NtfsFileAttributes.ARCHIVE);
        ShareFileCopyOptions options = new ShareFileCopyOptions()
            .setSmbProperties(new FileSmbProperties().setNtfsFileAttributes(attributes)
                .setFileCreationTime(TIME)
                .setFileLastWriteTime(TIME)
                .setFileChangeTime(TIME)
                .setFilePermissionKey("permission-key"))
            .setPermissionCopyModeType(PermissionCopyModeType.OVERRIDE)
            .setIgnoreReadOnly(true)
            .setArchiveAttribute(true);

        HttpHeaders headers = sendCopy(options, async);

        assertEquals(NtfsFileAttributes.toString(attributes), headers.getValue(header("x-ms-file-attributes")));
        assertEquals(SMB_TIME, headers.getValue(header("x-ms-file-creation-time")));
        assertEquals(SMB_TIME, headers.getValue(header("x-ms-file-last-write-time")));
        assertEquals(SMB_TIME, headers.getValue(header("x-ms-file-change-time")));
        assertEquals("permission-key", headers.getValue(header("x-ms-file-permission-key")));
        assertEquals("override", headers.getValue(header("x-ms-file-permission-copy-mode")));
        assertEquals("true", headers.getValue(header("x-ms-file-copy-ignore-readonly")));
        assertEquals("true", headers.getValue(header("x-ms-file-copy-set-archive")));
    }

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    public void omitsPropertiesCopiedFromSource(boolean async) {
        ShareFileCopyOptions options = new ShareFileCopyOptions()
            .setSmbPropertiesToCopy(new CopyableFileSmbPropertiesList().setFileAttributes(true)
                .setCreatedOn(true)
                .setLastWrittenOn(true)
                .setChangedOn(true))
            .setPermissionCopyModeType(PermissionCopyModeType.SOURCE);

        HttpHeaders headers = sendCopy(options, async);

        assertNull(headers.getValue(header("x-ms-file-attributes")));
        assertNull(headers.getValue(header("x-ms-file-creation-time")));
        assertNull(headers.getValue(header("x-ms-file-last-write-time")));
        assertNull(headers.getValue(header("x-ms-file-change-time")));
        assertNull(headers.getValue(header("x-ms-file-permission-key")));
        assertEquals("source", headers.getValue(header("x-ms-file-permission-copy-mode")));
    }

    private static HttpHeaders sendCopy(ShareFileCopyOptions options, boolean async) {
        List<HttpRequest> requests = new CopyOnWriteArrayList<>();
        HttpPipeline pipeline = new HttpPipelineBuilder().httpClient(request -> {
            requests.add(request);
            HttpHeaders headers
                = new HttpHeaders().set(header("x-ms-copy-id"), "copy-id").set(header("x-ms-copy-status"), "success");
            int status = request.getHttpMethod() == HttpMethod.PUT ? 202 : 200;
            return Mono.just(new MockHttpResponse(request, status, headers));
        }).build();
        ShareFileClientBuilder builder
            = new ShareFileClientBuilder().endpoint("https://account.file.core.windows.net/share/destination")
                .credential(new MockTokenCredential())
                .pipeline(pipeline);

        if (async) {
            builder.buildFileAsyncClient().beginCopy(SOURCE_URL, options, Duration.ofMillis(1)).blockLast();
        } else {
            builder.buildFileClient().beginCopy(SOURCE_URL, options, Duration.ofMillis(1)).waitForCompletion();
        }

        List<HttpRequest> copyRequests = requests.stream()
            .filter(request -> request.getHeaders().getValue(header("x-ms-copy-source")) != null)
            .collect(Collectors.toList());
        assertEquals(1, copyRequests.size());
        return copyRequests.get(0).getHeaders();
    }

    private static HttpHeaderName header(String name) {
        return HttpHeaderName.fromString(name);
    }
}
