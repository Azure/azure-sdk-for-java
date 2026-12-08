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
import com.azure.storage.file.share.specialized.ShareLeaseClientBuilder;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;

import java.net.URL;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests that requests are sent to the URL of the share, directory or file a client addresses. The generated operations
 * target the account URL, and each client scopes its requests to its resource path.
 */
public class ShareRequestUrlTests {
    private static final String SHARE = "share";
    private static final String FILE_ID = "13835128424026341376";

    @Test
    public void filePathIsEncodedAsOneSegment() {
        // '/' within the path is encoded, path characters such as ':', '@' and '+' are kept, and everything else is
        // percent-encoded as UTF-8.
        String path = "dir/a b:c@+%\u00fc.txt";
        String expected = "/share/dir%2Fa%20b:c@+%25%C3%BC.txt";

        assertEquals(expected,
            send(client -> client.getShareClient(SHARE).getFileClient(path).delete()).getUrl().getPath());
        assertEquals(expected,
            sendAsync(client -> client.getShareAsyncClient(SHARE).getFileClient(path).delete()).getUrl().getPath());
    }

    @Test
    public void leadingSlashOfFilePathIsRemoved() {
        assertEquals("/share/dir%2Ffile",
            send(client -> client.getShareClient(SHARE).getFileClient("/dir/file").delete()).getUrl().getPath());
        assertEquals("/share/dir%2Ffile",
            sendAsync(client -> client.getShareAsyncClient(SHARE).getFileClient("/dir/file").delete()).getUrl()
                .getPath());
    }

    @Test
    public void directoryPathIsScoped() {
        URL url = send(client -> client.getShareClient(SHARE).getDirectoryClient("dir/sub").delete()).getUrl();

        assertEquals("/share/dir%2Fsub", url.getPath());
        assertEquals("restype=directory", url.getQuery());
    }

    @Test
    public void rootDirectoryIsAddressedWithTrailingSlash() {
        URL url = send(client -> client.getShareClient(SHARE).getRootDirectoryClient().getProperties()).getUrl();

        assertEquals("/share/", url.getPath());
        assertEquals("restype=directory", url.getQuery());
    }

    @Test
    public void shareIsScoped() {
        URL url = send(client -> client.getShareClient(SHARE).delete()).getUrl();

        assertEquals("/share", url.getPath());
        assertEquals("restype=share", url.getQuery());
    }

    @Test
    public void fileIdIsSentAsQueryParameterOnTheShare() {
        URL fileUrl
            = send(client -> client.getShareClient(SHARE).getFileClientByFileId(FILE_ID).getProperties()).getUrl();
        URL directoryUrl
            = send(client -> client.getShareClient(SHARE).getDirectoryClientByFileId(FILE_ID).getProperties()).getUrl();

        assertEquals("/share", fileUrl.getPath());
        assertTrue(fileUrl.getQuery().contains("fileid=" + FILE_ID), fileUrl.toString());
        assertEquals("/share", directoryUrl.getPath());
        assertTrue(directoryUrl.getQuery().contains("fileid=" + FILE_ID), directoryUrl.toString());
        assertTrue(directoryUrl.getQuery().contains("restype=directory"), directoryUrl.toString());
    }

    @Test
    public void fileLeaseIsScopedToFile() {
        URL url = send(
            client -> new ShareLeaseClientBuilder().fileClient(client.getShareClient(SHARE).getFileClient("dir/file"))
                .buildClient()
                .acquireLease()).getUrl();

        assertEquals("/share/dir%2Ffile", url.getPath());
        assertEquals("comp=lease", url.getQuery());
    }

    private static HttpRequest send(Consumer<ShareServiceClient> operation) {
        List<HttpRequest> requests = new CopyOnWriteArrayList<>();
        operation.accept(builder(requests).buildClient());
        assertEquals(1, requests.size());
        return requests.get(0);
    }

    private static HttpRequest sendAsync(Function<ShareServiceAsyncClient, Mono<?>> operation) {
        List<HttpRequest> requests = new CopyOnWriteArrayList<>();
        operation.apply(builder(requests).buildAsyncClient()).block();
        assertEquals(1, requests.size());
        return requests.get(0);
    }

    private static ShareServiceClientBuilder builder(List<HttpRequest> requests) {
        HttpPipeline pipeline = new HttpPipelineBuilder().httpClient(request -> {
            requests.add(request);
            return Mono.just(new MockHttpResponse(request, successStatus(request.getHttpMethod()),
                new HttpHeaders().set(HttpHeaderName.fromString("x-ms-server-encrypted"), "false")
                    .set(HttpHeaderName.fromString("x-ms-request-server-encrypted"), "false")
                    .set(HttpHeaderName.fromString("x-ms-lease-id"), "lease-id")));
        }).build();
        return new ShareServiceClientBuilder().endpoint("https://account.file.core.windows.net")
            .credential(new MockTokenCredential())
            .pipeline(pipeline);
    }

    private static int successStatus(HttpMethod method) {
        switch (method) {
            case PUT:
                return 201;

            case DELETE:
                return 202;

            default:
                return 200;
        }
    }
}
