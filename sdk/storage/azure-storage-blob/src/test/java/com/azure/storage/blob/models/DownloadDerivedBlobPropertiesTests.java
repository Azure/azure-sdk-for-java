// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.blob.models;

import com.azure.core.http.HttpHeaderName;
import com.azure.core.http.HttpHeaders;
import com.azure.storage.blob.implementation.models.BlobsDownloadHeaders;
import com.azure.storage.blob.implementation.util.ModelHelper;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;

import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Unit tests for the content MD5 of the {@link BlobProperties} built from download responses, as returned by
 * {@code downloadToFile}, {@code openInputStream} and {@code openSeekableByteChannelRead}.
 */
public class DownloadDerivedBlobPropertiesTests {
    private static final HttpHeaderName X_MS_BLOB_CONTENT_MD5 = HttpHeaderName.fromString("x-ms-blob-content-md5");

    private static final String BLOB_MD5 = "t9Zj+bLRTcaix7OEPXX2fw==";
    private static final String RANGE_MD5 = "MLoPbz0kurDWXBJhiNDPVQ==";

    @Test
    public void unrangedDownloadUsesContentMd5() {
        BlobProperties properties = propertiesFrom(new HttpHeaders().set(HttpHeaderName.CONTENT_MD5, BLOB_MD5));

        assertArrayEquals(decode(BLOB_MD5), properties.getContentMd5());
    }

    @Test
    public void rangedDownloadUsesBlobContentMd5() {
        // A ranged response has no Content-MD5 unless range MD5 is requested; the blob's MD5 comes back separately.
        BlobProperties properties = propertiesFrom(
            new HttpHeaders().set(HttpHeaderName.CONTENT_RANGE, "bytes 0-9/35").set(X_MS_BLOB_CONTENT_MD5, BLOB_MD5));

        assertArrayEquals(decode(BLOB_MD5), properties.getContentMd5());
    }

    @Test
    public void rangedDownloadIgnoresRangeContentMd5() {
        BlobProperties properties = propertiesFrom(new HttpHeaders().set(HttpHeaderName.CONTENT_RANGE, "bytes 0-9/35")
            .set(HttpHeaderName.CONTENT_MD5, RANGE_MD5)
            .set(X_MS_BLOB_CONTENT_MD5, BLOB_MD5));

        assertArrayEquals(decode(BLOB_MD5), properties.getContentMd5());
    }

    @Test
    public void rangedDownloadOfBlobWithoutMd5IsNull() {
        BlobProperties properties = propertiesFrom(new HttpHeaders().set(HttpHeaderName.CONTENT_RANGE, "bytes 0-9/35")
            .set(HttpHeaderName.CONTENT_MD5, RANGE_MD5));

        assertNull(properties.getContentMd5());
    }

    private static BlobProperties propertiesFrom(HttpHeaders rawHeaders) {
        BlobDownloadHeaders headers
            = ModelHelper.populateBlobDownloadHeaders(new BlobsDownloadHeaders(rawHeaders), null);
        BlobDownloadAsyncResponse response
            = new BlobDownloadAsyncResponse(null, 206, rawHeaders, Flux.empty(), headers);
        return ModelHelper.buildBlobPropertiesResponse(response).getValue();
    }

    private static byte[] decode(String base64) {
        return Base64.getDecoder().decode(base64);
    }
}
