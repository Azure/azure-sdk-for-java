// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.file.datalake;

import com.azure.core.http.HttpClient;
import com.azure.core.http.HttpHeaderName;
import com.azure.core.http.HttpHeaders;
import com.azure.core.http.HttpRequest;
import com.azure.core.http.HttpResponse;
import com.azure.core.http.rest.PagedResponse;
import com.azure.core.test.annotation.DoNotRecord;
import com.azure.core.test.http.MockHttpResponse;
import com.azure.storage.common.test.shared.http.WireTapHttpClient;
import com.azure.storage.file.datalake.models.DataLakeFileLayoutRange;
import com.azure.storage.file.datalake.models.DataLakeRequestConditions;
import com.azure.storage.file.datalake.models.CustomerProvidedKey;
import com.azure.storage.file.datalake.models.FileRange;
import com.azure.storage.file.datalake.options.DataLakeFileGetLayoutOptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class DataLakeFileLayoutPaginationTests {
    private static final String NEXT_MARKER = "page-two";
    private static final String FIRST_PAGE_ETAG = "\"0x8DFIRSTPAGE\"";
    private static final long FILE_SIZE = 200;
    private static final String FILE_CONTENT_TYPE = "application/octet-stream";
    private static final HttpHeaderName X_MS_BLOB_CONTENT_LENGTH
        = HttpHeaderName.fromString("x-ms-blob-content-length");
    private static final HttpHeaderName X_MS_BLOB_CONTENT_TYPE = HttpHeaderName.fromString("x-ms-blob-content-type");
    private static final HttpHeaderName X_MS_ACCESS_TIER = HttpHeaderName.fromString("x-ms-access-tier");
    private static final HttpHeaderName X_MS_ACCESS_TIER_INFERRED
        = HttpHeaderName.fromString("x-ms-access-tier-inferred");
    private static final HttpHeaderName X_MS_SMART_ACCESS_TIER = HttpHeaderName.fromString("x-ms-smart-access-tier");
    private static final HttpHeaderName X_MS_ENCRYPTION_SCOPE = HttpHeaderName.fromString("x-ms-encryption-scope");
    private static final String ENCRYPTION_SCOPE = "layout-scope";
    private static final HttpHeaderName X_MS_RANGE = HttpHeaderName.fromString("x-ms-range");
    private static final HttpHeaderName X_MS_LEASE_ID = HttpHeaderName.fromString("x-ms-lease-id");
    private static final HttpHeaderName X_MS_ENCRYPTION_KEY = HttpHeaderName.fromString("x-ms-encryption-key");
    private static final HttpHeaderName X_MS_ENCRYPTION_KEY_SHA256
        = HttpHeaderName.fromString("x-ms-encryption-key-sha256");
    private static final String FIRST_PAGE = "<?xml version=\"1.0\" encoding=\"utf-8\"?>"
        + "<BlobLayout><Ranges><Range Start=\"0\" End=\"99\" EndpointIndex=\"0\" /></Ranges>"
        + "<Endpoints><Endpoint Index=\"0\" Value=\"https://host-a:443\" /></Endpoints><NextMarker>" + NEXT_MARKER
        + "</NextMarker></BlobLayout>";
    private static final String SECOND_PAGE = "<?xml version=\"1.0\" encoding=\"utf-8\"?>"
        + "<BlobLayout><Ranges><Range Start=\"100\" End=\"199\" EndpointIndex=\"0\" /></Ranges>"
        + "<Endpoints><Endpoint Index=\"0\" Value=\"https://host-b:443\" /></Endpoints></BlobLayout>";

    @ParameterizedTest
    @ValueSource(classes = { DataLakeFileClient.class, DataLakeFileAsyncClient.class })
    public void getLayoutIsPublic(Class<?> clientClass) throws NoSuchMethodException {
        assertNotNull(clientClass.getMethod("getLayout"));
        assertNotNull(clientClass.getMethod("getLayout", DataLakeFileGetLayoutOptions.class));
    }

    @Test
    @DoNotRecord
    public void asyncGetLayoutRetrievesOnePageAtATimeAndLocksContinuation() {
        LayoutHttpClient httpClient = new LayoutHttpClient();
        DataLakeFileAsyncClient client = asyncClient(httpClient);

        List<PagedResponse<DataLakeFileLayoutRange>> pages = new ArrayList<>();
        client.getLayout().byPage().doOnNext(pages::add).blockLast();

        assertEquals(2, pages.size());
        assertEquals(2, httpClient.requests.size());
        assertNull(httpClient.requests.get(0).getHeaders().getValue(HttpHeaderName.IF_MATCH));
        assertEquals(FIRST_PAGE_ETAG, httpClient.requests.get(1).getHeaders().getValue(HttpHeaderName.IF_MATCH));
        assertTrue(httpClient.requests.get(1).getUrl().toString().contains("marker=" + NEXT_MARKER));
        assertFirstPageMetadataPreserved(pages);
    }

    @Test
    @DoNotRecord
    public void syncGetLayoutRetrievesOnePageAtATime() {
        LayoutHttpClient httpClient = new LayoutHttpClient();
        DataLakeFileClient client = syncClient(httpClient);

        List<PagedResponse<DataLakeFileLayoutRange>> pages = new ArrayList<>();
        for (PagedResponse<DataLakeFileLayoutRange> page : client.getLayout().iterableByPage()) {
            pages.add(page);
            assertEquals(pages.size(), httpClient.requests.size());
        }

        assertEquals(2, pages.size());
        assertFirstPageMetadataPreserved(pages);
    }

    @Test
    @DoNotRecord
    public void syncGetLayoutForwardsRangeAndConditions() {
        WireTapHttpClient httpClient = new WireTapHttpClient(new LayoutHttpClient());
        DataLakeRequestConditions conditions = new DataLakeRequestConditions().setLeaseId("lease-id")
            .setIfMatch("\"caller-match\"")
            .setIfNoneMatch("\"caller-none-match\"");
        DataLakeFileGetLayoutOptions options
            = new DataLakeFileGetLayoutOptions().setRange(new FileRange(0, FILE_SIZE)).setRequestConditions(conditions);

        assertEquals(2, syncClient(httpClient).getLayout(options).stream().count());

        assertLayoutRequestPreserved(httpClient, conditions);
    }

    @Test
    @DoNotRecord
    public void asyncGetLayoutForwardsRangeAndConditions() {
        WireTapHttpClient httpClient = new WireTapHttpClient(new LayoutHttpClient());
        DataLakeRequestConditions conditions = new DataLakeRequestConditions().setLeaseId("lease-id")
            .setIfMatch("\"caller-match\"")
            .setIfNoneMatch("\"caller-none-match\"");
        DataLakeFileGetLayoutOptions options
            = new DataLakeFileGetLayoutOptions().setRange(new FileRange(0, FILE_SIZE)).setRequestConditions(conditions);

        assertEquals(2L, asyncClient(httpClient).getLayout(options).count().block());

        assertLayoutRequestPreserved(httpClient, conditions);
    }

    @Test
    @DoNotRecord
    public void syncGetLayoutPreservesDerivedClientKeys() {
        WireTapHttpClient httpClient = cpkLayoutHttpClient();
        DataLakeFileClient original = syncClient(httpClient);
        CustomerProvidedKey firstKey = new CustomerProvidedKey(new byte[32]);
        byte[] replacementBytes = new byte[32];
        replacementBytes[0] = 1;
        CustomerProvidedKey replacementKey = new CustomerProvidedKey(replacementBytes);
        DataLakeFileClient keyed = original.getCustomerProvidedKeyClient(firstKey);

        keyed.getLayout().iterableByPage().iterator().next();
        assertCpkHeaders(httpClient, firstKey);

        DataLakeFileClient rekeyed = keyed.getCustomerProvidedKeyClient(replacementKey);
        rekeyed.getLayout().iterableByPage().iterator().next();
        assertCpkHeaders(httpClient, replacementKey);

        rekeyed.getCustomerProvidedKeyClient(null).getLayout().iterableByPage().iterator().next();
        assertCpkHeaders(httpClient, null);

        original.getLayout().iterableByPage().iterator().next();
        assertCpkHeaders(httpClient, null);

        keyed.getLayout().iterableByPage().iterator().next();
        assertCpkHeaders(httpClient, firstKey);
        assertEquals(5, httpClient.getRequestCount());
    }

    @Test
    @DoNotRecord
    public void asyncGetLayoutPreservesDerivedClientKeys() {
        WireTapHttpClient httpClient = cpkLayoutHttpClient();
        DataLakeFileAsyncClient original = asyncClient(httpClient);
        CustomerProvidedKey firstKey = new CustomerProvidedKey(new byte[32]);
        byte[] replacementBytes = new byte[32];
        replacementBytes[0] = 1;
        CustomerProvidedKey replacementKey = new CustomerProvidedKey(replacementBytes);
        DataLakeFileAsyncClient keyed = original.getCustomerProvidedKeyAsyncClient(firstKey);

        keyed.getLayout().byPage().next().block();
        assertCpkHeaders(httpClient, firstKey);

        DataLakeFileAsyncClient rekeyed = keyed.getCustomerProvidedKeyAsyncClient(replacementKey);
        rekeyed.getLayout().byPage().next().block();
        assertCpkHeaders(httpClient, replacementKey);

        rekeyed.getCustomerProvidedKeyAsyncClient(null).getLayout().byPage().next().block();
        assertCpkHeaders(httpClient, null);

        original.getLayout().byPage().next().block();
        assertCpkHeaders(httpClient, null);

        keyed.getLayout().byPage().next().block();
        assertCpkHeaders(httpClient, firstKey);
        assertEquals(5, httpClient.getRequestCount());
    }

    private static WireTapHttpClient cpkLayoutHttpClient() {
        return new WireTapHttpClient(request -> Mono.just(
            new MockHttpResponse(request, 200, new HttpHeaders().set(HttpHeaderName.CONTENT_TYPE, "application/xml"),
                SECOND_PAGE.getBytes(StandardCharsets.UTF_8))));
    }

    private static void assertCpkHeaders(WireTapHttpClient httpClient, CustomerProvidedKey key) {
        HttpHeaders headers = httpClient.getLastRequest().getHeaders();
        assertEquals(key == null ? null : key.getKey(), headers.getValue(X_MS_ENCRYPTION_KEY));
        assertEquals(key == null ? null : key.getKeySha256(), headers.getValue(X_MS_ENCRYPTION_KEY_SHA256));
    }

    private static void assertLayoutRequestPreserved(WireTapHttpClient httpClient,
        DataLakeRequestConditions conditions) {
        assertEquals(2, httpClient.getRequestCount());
        HttpHeaders headers = httpClient.getLastRequest().getHeaders();
        assertEquals("bytes=0-199", headers.getValue(X_MS_RANGE));
        assertEquals("lease-id", headers.getValue(X_MS_LEASE_ID));
        assertEquals(FIRST_PAGE_ETAG, headers.getValue(HttpHeaderName.IF_MATCH));
        assertEquals("\"caller-none-match\"", headers.getValue(HttpHeaderName.IF_NONE_MATCH));
        assertEquals("\"caller-match\"", conditions.getIfMatch());
    }

    private static void assertFirstPageMetadataPreserved(List<PagedResponse<DataLakeFileLayoutRange>> pages) {
        PagedResponse<DataLakeFileLayoutRange> firstPage = pages.get(0);
        assertEquals(1, firstPage.getValue().size());
        assertEquals(URI.create("https://host-a:443"), firstPage.getValue().get(0).getEndpoint());
        assertNotNull(firstPage.getHeaders().getValue(HttpHeaderName.ETAG));
        assertEquals(String.valueOf(FILE_SIZE), firstPage.getHeaders().getValue(X_MS_BLOB_CONTENT_LENGTH));
        assertEquals(FILE_CONTENT_TYPE, firstPage.getHeaders().getValue(X_MS_BLOB_CONTENT_TYPE));
        assertEquals("Smart", firstPage.getHeaders().getValue(X_MS_ACCESS_TIER));
        assertEquals("Hot", firstPage.getHeaders().getValue(X_MS_SMART_ACCESS_TIER));
        assertEquals("true", firstPage.getHeaders().getValue(X_MS_ACCESS_TIER_INFERRED));
        assertEquals(ENCRYPTION_SCOPE, firstPage.getHeaders().getValue(X_MS_ENCRYPTION_SCOPE));
    }

    private static DataLakeFileAsyncClient asyncClient(HttpClient httpClient) {
        return new DataLakePathClientBuilder().endpoint("https://account.dfs.core.windows.net/filesystem/path")
            .setAnonymousAccess()
            .httpClient(httpClient)
            .buildFileAsyncClient();
    }

    private static DataLakeFileClient syncClient(HttpClient httpClient) {
        return new DataLakePathClientBuilder().endpoint("https://account.dfs.core.windows.net/filesystem/path")
            .setAnonymousAccess()
            .httpClient(httpClient)
            .buildFileClient();
    }

    private static final class LayoutHttpClient implements HttpClient {
        private final List<HttpRequest> requests = new ArrayList<>();

        @Override
        public Mono<HttpResponse> send(HttpRequest request) {
            requests.add(request);
            boolean firstPage = requests.size() == 1;
            HttpHeaders headers = new HttpHeaders().set(HttpHeaderName.CONTENT_TYPE, "application/xml")
                .set(X_MS_BLOB_CONTENT_LENGTH, String.valueOf(FILE_SIZE))
                .set(X_MS_BLOB_CONTENT_TYPE, FILE_CONTENT_TYPE)
                .set(X_MS_ACCESS_TIER, "Smart")
                .set(X_MS_ACCESS_TIER_INFERRED, "true")
                .set(X_MS_SMART_ACCESS_TIER, "Hot")
                .set(X_MS_ENCRYPTION_SCOPE, ENCRYPTION_SCOPE);
            if (firstPage) {
                headers.set(HttpHeaderName.ETAG, FIRST_PAGE_ETAG);
            }
            String body = firstPage ? FIRST_PAGE : SECOND_PAGE;
            return Mono.just(new MockHttpResponse(request, 200, headers, body.getBytes(StandardCharsets.UTF_8)));
        }
    }
}
