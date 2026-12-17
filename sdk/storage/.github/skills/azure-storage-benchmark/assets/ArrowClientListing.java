// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package bench;

import com.azure.core.http.HttpClient;
import com.azure.core.http.HttpHeaderName;
import com.azure.core.http.HttpHeaders;
import com.azure.core.http.HttpMethod;
import com.azure.core.http.HttpRequest;
import com.azure.core.http.HttpResponse;
import com.azure.core.http.rest.PagedResponse;
import com.azure.core.util.Context;
import com.azure.storage.blob.BlobContainerAsyncClient;
import com.azure.storage.blob.BlobContainerClient;
import com.azure.storage.blob.BlobContainerClientBuilder;
import com.azure.storage.blob.models.BlobItem;
import com.azure.storage.blob.models.BlobListDetails;
import com.azure.storage.blob.models.ListBlobsOptions;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Param;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.TimeUnit;

@State(Scope.Thread)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
public class ArrowClientListing {
    private static final Duration TIMEOUT = Duration.ofSeconds(30);
    private static final String CONTAINER = "benchmark";

    @Param("5x1")
    public String listing;

    private int rows;
    private int pages;

    private BlobContainerClient sync;
    private BlobContainerAsyncClient async;
    private ListBlobsOptions options;
    private byte[][] bodies;

    @Setup
    public void setup() throws IOException {
        String[] dimensions = listing.split("x");
        rows = Integer.parseInt(dimensions[0]);
        pages = Integer.parseInt(dimensions[1]);
        bodies = new byte[pages][];
        for (int i = 0; i < pages; i++) {
            String page = pages == 1 ? "single" : i == 0 ? "first" : i == pages - 1 ? "last" : "page" + (i + 1);
            bodies[i] = ArrowFixtures.load(pages > 2 ? listing : dimensions[0], page);
        }
        HttpClient transport = new HttpClient() {
            @Override
            public Mono<HttpResponse> send(HttpRequest request) {
                return Mono.fromSupplier(() -> respond(request));
            }

            @Override
            public HttpResponse sendSync(HttpRequest request, Context context) {
                return respond(request);
            }
        };
        BlobContainerClientBuilder builder = new BlobContainerClientBuilder()
            .endpoint("https://offline.invalid")
            .containerName(CONTAINER)
            .httpClient(transport);
        sync = builder.buildClient();
        async = builder.buildAsyncClient();
        options = new ListBlobsOptions().setMaxResultsPerPage(Math.max(1, rows))
            .setDetails(new BlobListDetails().setRetrieveMetadata(true));
    }

    void validateSync() {
        validate(sync.listBlobs(options, TIMEOUT).iterableByPage());
    }

    void validateAsync() {
        validate(async.listBlobs(options).byPage().collectList().block(TIMEOUT));
    }

    private void validate(Iterable<PagedResponse<BlobItem>> result) {
        int pageNumber = 0;
        int seen = 0;
        for (PagedResponse<BlobItem> page : result) {
            String marker = ++pageNumber < pages ? "page" + (pageNumber + 1) : null;
            if (!java.util.Objects.equals(marker, page.getContinuationToken())
                || !ArrowFixtures.CONTENT_TYPE.equals(page.getHeaders().getValue(HttpHeaderName.CONTENT_TYPE))) {
                throw new IllegalStateException("Unexpected continuation or non-Arrow response on page " + pageNumber);
            }
            int pageStart = seen;
            for (BlobItem item : page.getElements()) {
                if (!("blob-" + seen).equals(item.getName()) || item.getProperties().getContentLength() != 7L
                    || !"v2".equals(item.getMetadata().get("k2"))) {
                    throw new IllegalStateException("Unexpected client output at row " + seen);
                }
                seen++;
            }
            if (seen - pageStart != rows) {
                throw new IllegalStateException("Unexpected page size");
            }
        }
        if (pageNumber != pages) {
            throw new IllegalStateException("Unexpected page count " + pageNumber);
        }
    }

    @Benchmark
    public long listSync() {
        long count = 0;
        for (BlobItem ignored : sync.listBlobs(options, TIMEOUT)) {
            count++;
        }
        return verifyCount(count);
    }

    @Benchmark
    public long listAsync() {
        return verifyCount(async.listBlobs(options).count().block(TIMEOUT));
    }

    private long verifyCount(long count) {
        if (count != (long) rows * pages) {
            throw new IllegalStateException("Incomplete listing: " + count);
        }
        return count;
    }

    private HttpResponse respond(HttpRequest request) {
        String accept = request.getHeaders().getValue(HttpHeaderName.ACCEPT);
        if (request.getHttpMethod() != HttpMethod.GET || !("/" + CONTAINER).equals(request.getUrl().getPath())
            || accept == null || !accept.contains(ArrowFixtures.CONTENT_TYPE)) {
            throw new IllegalStateException("Expected an Arrow list request: " + request.getUrl());
        }
        String marker = null;
        boolean list = false;
        for (String field : request.getUrl().getQuery().split("&")) {
            if (field.startsWith("marker=")) {
                marker = field.substring("marker=".length());
            } else if ("comp=list".equals(field)) {
                list = true;
            }
        }
        int page = marker == null ? 1 : Integer.parseInt(marker.substring("page".length()));
        if (!list || page > pages || (marker != null && (page < 2 || !marker.equals("page" + page)))) {
            throw new IllegalStateException("Unexpected listing query: " + request.getUrl());
        }
        return new ArrowResponse(request, bodies[page - 1]);
    }

    private static final class ArrowResponse extends HttpResponse {
        private final byte[] payload;
        private final HttpHeaders headers;

        ArrowResponse(HttpRequest request, byte[] payload) {
            super(request);
            this.payload = payload;
            this.headers = new HttpHeaders().set(HttpHeaderName.CONTENT_TYPE, ArrowFixtures.CONTENT_TYPE)
                .set(HttpHeaderName.CONTENT_LENGTH, Integer.toString(payload.length));
        }

        @Override
        public int getStatusCode() {
            return 200;
        }

        @Override
        public String getHeaderValue(String name) {
            return headers.getValue(name);
        }

        @Override
        public HttpHeaders getHeaders() {
            return headers;
        }

        @Override
        public Flux<ByteBuffer> getBody() {
            return Flux.defer(() -> Flux.just(ByteBuffer.wrap(payload).asReadOnlyBuffer()));
        }

        @Override
        public InputStream getBodyAsInputStreamSync() {
            return new ByteArrayInputStream(payload);
        }

        @Override
        public Mono<InputStream> getBodyAsInputStream() {
            return Mono.fromSupplier(() -> new ByteArrayInputStream(payload));
        }

        @Override
        public Mono<byte[]> getBodyAsByteArray() {
            return Mono.fromSupplier(payload::clone);
        }

        @Override
        public Mono<String> getBodyAsString() {
            return getBodyAsString(StandardCharsets.UTF_8);
        }

        @Override
        public Mono<String> getBodyAsString(Charset charset) {
            return Mono.fromSupplier(() -> new String(payload, charset));
        }
    }
}
