// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.common.test.shared.http;

import com.azure.core.http.HttpClient;
import com.azure.core.http.HttpHeaderName;
import com.azure.core.http.HttpHeaders;
import com.azure.core.http.HttpMethod;
import com.azure.core.http.HttpRequest;
import com.azure.core.http.HttpResponse;
import com.azure.core.test.http.MockHttpResponse;
import com.azure.core.util.FluxUtil;
import reactor.core.publisher.Mono;

import java.io.ByteArrayOutputStream;
import java.io.UncheckedIOException;
import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A minimal stand-in for the Blob service, for offline tests that check which bytes a client sends or receives.
 * <p>
 * It captures the content of each PUT request, keyed by its {@code comp} query parameter, along with the content of
 * staged blocks, so a test can reconstruct the uploaded blob with {@link #getBlobContent()}. If created with blob
 * content, it also serves GET requests from that content, honoring the {@code x-ms-range} header.
 */
public final class MockBlobTransferHttpClient implements HttpClient {
    private static final HttpHeaderName X_MS_RANGE = HttpHeaderName.fromString("x-ms-range");
    private static final Pattern RANGE_PATTERN = Pattern.compile("bytes=(\\d+)-(\\d+)?");
    private static final Pattern LATEST_BLOCK_PATTERN = Pattern.compile("<Latest>([^<]+)</Latest>");

    private final byte[] blobContent;
    private final Map<String, byte[]> bodies = new HashMap<>();
    private final Map<String, byte[]> stagedBlocks = new HashMap<>();

    /**
     * Creates a client that only accepts uploads.
     */
    public MockBlobTransferHttpClient() {
        this(null);
    }

    /**
     * Creates a client that accepts uploads and serves downloads of the given content.
     *
     * @param blobContent The content returned by GET requests, or null to reject them.
     */
    public MockBlobTransferHttpClient(byte[] blobContent) {
        this.blobContent = blobContent;
    }

    @Override
    public Mono<HttpResponse> send(HttpRequest request) {
        if (request.getHttpMethod() == HttpMethod.PUT) {
            return capture(request);
        } else if (request.getHttpMethod() == HttpMethod.GET && blobContent != null) {
            return Mono.just(download(request));
        }
        return Mono.error(new IllegalStateException("Unexpected request: " + request.getHttpMethod()));
    }

    /**
     * Gets the content of the last PUT request with the given {@code comp} query parameter, or of the last Put Blob
     * request when null.
     *
     * @param comp The {@code comp} query parameter, or null for Put Blob.
     * @return The request content, or null if there was no such request.
     */
    public synchronized byte[] getBody(String comp) {
        return bodies.get(comp);
    }

    /**
     * Gets the number of distinct blocks staged.
     *
     * @return The number of staged blocks.
     */
    public synchronized int getStagedBlockCount() {
        return stagedBlocks.size();
    }

    /**
     * Gets the content of the blob as it would be after the upload, from either the Put Blob request or the staged
     * blocks in the order they were committed.
     *
     * @return The uploaded blob content, or null if nothing was uploaded.
     */
    public synchronized byte[] getBlobContent() {
        byte[] commitBody = bodies.get("blocklist");
        if (commitBody == null) {
            return bodies.get(null);
        }
        ByteArrayOutputStream content = new ByteArrayOutputStream();
        Matcher matcher = LATEST_BLOCK_PATTERN.matcher(new String(commitBody, StandardCharsets.UTF_8));
        while (matcher.find()) {
            byte[] block = stagedBlocks.get(matcher.group(1));
            content.write(block, 0, block.length);
        }
        return content.toByteArray();
    }

    private Mono<HttpResponse> capture(HttpRequest request) {
        Mono<byte[]> body = request.getBody() == null
            ? Mono.just(new byte[0])
            : FluxUtil.collectBytesInByteBufferStream(request.getBody());
        return body.map(bytes -> {
            String comp = getQueryParameter(request, "comp");
            synchronized (this) {
                bodies.put(comp, bytes);
                if ("block".equals(comp)) {
                    stagedBlocks.put(getQueryParameter(request, "blockid"), bytes);
                }
            }
            // Some upload responses must say whether the content was encrypted by the service.
            return new MockHttpResponse(request, 201,
                new HttpHeaders().set(HttpHeaderName.fromString("x-ms-request-server-encrypted"), "true"));
        });
    }

    private HttpResponse download(HttpRequest request) {
        HttpHeaders headers = new HttpHeaders().set(HttpHeaderName.ETAG, "\"0x8D000000000000\"")
            .set(HttpHeaderName.fromString("x-ms-blob-type"), "BlockBlob");

        String range = request.getHeaders().getValue(X_MS_RANGE);
        if (range == null) {
            headers.set(HttpHeaderName.CONTENT_LENGTH, String.valueOf(blobContent.length));
            return new MockHttpResponse(request, 200, headers, blobContent);
        }

        Matcher matcher = RANGE_PATTERN.matcher(range);
        if (!matcher.matches()) {
            throw new IllegalStateException("Unexpected range: " + range);
        }
        int start = Integer.parseInt(matcher.group(1));
        int end = matcher.group(2) == null
            ? blobContent.length - 1
            : Math.min(Integer.parseInt(matcher.group(2)), blobContent.length - 1);
        byte[] body = Arrays.copyOfRange(blobContent, start, end + 1);
        headers.set(HttpHeaderName.CONTENT_LENGTH, String.valueOf(body.length))
            .set(HttpHeaderName.CONTENT_RANGE, "bytes " + start + "-" + end + "/" + blobContent.length);
        return new MockHttpResponse(request, 206, headers, body);
    }

    private static String getQueryParameter(HttpRequest request, String name) {
        String query = request.getUrl().getQuery();
        if (query == null) {
            return null;
        }
        for (String parameter : query.split("&")) {
            if (parameter.startsWith(name + "=")) {
                try {
                    return URLDecoder.decode(parameter.substring(name.length() + 1), "UTF-8");
                } catch (UnsupportedEncodingException e) {
                    throw new UncheckedIOException(e);
                }
            }
        }
        return null;
    }
}
