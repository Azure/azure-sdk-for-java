// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.identity;

import com.azure.core.credential.TokenCredential;
import com.azure.core.http.HttpClient;
import com.azure.core.http.HttpHeaderName;
import com.azure.core.http.HttpHeaders;
import com.azure.core.http.HttpMethod;
import com.azure.core.http.HttpPipeline;
import com.azure.core.http.HttpPipelineBuilder;
import com.azure.core.http.HttpRequest;
import com.azure.core.http.HttpResponse;
import com.azure.core.http.policy.BearerTokenAuthenticationPolicy;
import com.azure.core.util.Context;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.nio.ByteBuffer;
import java.nio.charset.Charset;
import java.util.function.Supplier;

/**
 * Utility methods for working with authentication.
 */
public final class AuthenticationUtil {

    private AuthenticationUtil() {
    }

    /**
     * Creates a {@link Supplier} that provides a Bearer token from the specified credential.
     * The token is cached and will refresh when it expires.
     * <p><strong>Using the supplier:</strong></p>
     * <!-- src_embed com.azure.identity.util.getBearerTokenSupplier -->
     * <pre>
     * DefaultAzureCredential credential = new DefaultAzureCredentialBuilder&#40;&#41;.build&#40;&#41;;
     * String scope = &quot;https:&#47;&#47;cognitiveservices.azure.com&#47;.default&quot;;
     * Supplier&lt;String&gt; supplier = AuthenticationUtil.getBearerTokenSupplier&#40;credential, scope&#41;;
     *
     * &#47;&#47; This example simply uses the Azure SDK HTTP library to demonstrate setting the header.
     * &#47;&#47; Use the token as is appropriate for your circumstances.
     * HttpRequest request = new HttpRequest&#40;HttpMethod.GET, &quot;https:&#47;&#47;www.example.com&quot;&#41;;
     * request.setHeader&#40;HttpHeaderName.AUTHORIZATION, &quot;Bearer &quot; + supplier.get&#40;&#41;&#41;;
     * HttpClient client = HttpClient.createDefault&#40;&#41;;
     * client.sendSync&#40;request, Context.NONE&#41;;
     * </pre>
     * <!-- end com.azure.identity.util.getBearerTokenSupplier -->
     *
     * @param credential The {@link TokenCredential} from which to retrieve a token.
     * @param scopes The scopes as appropriate for the token you are retrieving.
     * @return A {@link Supplier} which returns the bearer token as a {@link String}.
     */
    public static Supplier<String> getBearerTokenSupplier(TokenCredential credential, String... scopes) {
        return getBearerTokenSupplier(credential, NoOpHttpClient.INSTANCE, scopes);
    }

    static Supplier<String> getBearerTokenSupplier(TokenCredential credential, HttpClient httpClient,
        String... scopes) {
        HttpPipeline pipeline
            = new HttpPipelineBuilder().policies(new BearerTokenAuthenticationPolicy(credential, scopes))
                .httpClient(httpClient)
                .build();
        return () -> {
            // The pipeline only exists to run BearerTokenAuthenticationPolicy, which retrieves and caches the token
            // from the credential and sets the Authorization header. The HttpClient never sends the request.
            HttpRequest req = new HttpRequest(HttpMethod.GET, "https://localhost");
            try (HttpResponse res = pipeline.sendSync(req, Context.NONE)) {
                return res.getRequest().getHeaders().get(HttpHeaderName.AUTHORIZATION).getValue().split(" ")[1];
            }
        };
    }

    /**
     * An {@link HttpClient} that never performs network I/O and immediately returns an empty 200 response.
     */
    static final class NoOpHttpClient implements HttpClient {
        static final NoOpHttpClient INSTANCE = new NoOpHttpClient();

        private NoOpHttpClient() {
        }

        @Override
        public Mono<HttpResponse> send(HttpRequest request) {
            return Mono.just(new NoOpHttpResponse(request));
        }

        @Override
        public HttpResponse sendSync(HttpRequest request, Context context) {
            return new NoOpHttpResponse(request);
        }
    }

    private static final class NoOpHttpResponse extends HttpResponse {
        private static final HttpHeaders EMPTY_HEADERS = new HttpHeaders();

        NoOpHttpResponse(HttpRequest request) {
            super(request);
        }

        @Override
        public int getStatusCode() {
            return 200;
        }

        @Override
        @Deprecated
        public String getHeaderValue(String name) {
            return null;
        }

        @Override
        public String getHeaderValue(HttpHeaderName headerName) {
            return null;
        }

        @Override
        public HttpHeaders getHeaders() {
            return EMPTY_HEADERS;
        }

        @Override
        public Flux<ByteBuffer> getBody() {
            return Flux.empty();
        }

        @Override
        public Mono<byte[]> getBodyAsByteArray() {
            return Mono.empty();
        }

        @Override
        public Mono<String> getBodyAsString() {
            return Mono.empty();
        }

        @Override
        public Mono<String> getBodyAsString(Charset charset) {
            return Mono.empty();
        }
    }
}
