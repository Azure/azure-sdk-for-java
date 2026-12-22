// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.resourcemanager.appservice.implementation;

import java.nio.ByteBuffer;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.concurrent.atomic.AtomicBoolean;

import com.azure.core.exception.HttpResponseException;
import com.azure.core.http.HttpHeaderName;
import com.azure.core.http.HttpHeaders;
import com.azure.core.http.HttpMethod;
import com.azure.core.http.HttpPipeline;
import com.azure.core.http.HttpPipelineBuilder;
import com.azure.core.http.HttpResponse;
import com.azure.core.management.Region;
import com.azure.core.management.profile.AzureProfile;
import com.azure.core.models.AzureCloud;
import com.azure.core.test.http.MockHttpResponse;
import com.azure.core.util.FluxUtil;
import com.azure.resourcemanager.appservice.AppServiceManager;
import com.azure.resourcemanager.appservice.models.AppServiceCertificate;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public class UtilsTests {

    @Test
    public void testWebAppPrivateRegistryImage() throws Exception {
        // completion
        Assertions.assertEquals("weidxuregistry.azurecr.io/az-func-java:v1", Utils.smartCompletionPrivateRegistryImage(
            "weidxuregistry.azurecr.io/az-func-java:v1", "https://weidxuregistry.azurecr.io"));

        // completion
        Assertions.assertEquals("weidxuregistry.azurecr.io/az-func-java:v1",
            Utils.smartCompletionPrivateRegistryImage("az-func-java:v1", "https://weidxuregistry.azurecr.io"));

        // completion
        Assertions.assertEquals("weidxuregistry.azurecr.io/weidxu/az-func-java:v1",
            Utils.smartCompletionPrivateRegistryImage("weidxu/az-func-java:v1", "https://weidxuregistry.azurecr.io"));

        // completion
        Assertions.assertEquals("weidxuregistry.azurecr.io:5000/weidxu/az-func-java:v1", Utils
            .smartCompletionPrivateRegistryImage("weidxu/az-func-java:v1", "https://weidxuregistry.azurecr.io:5000"));

        // completion
        Assertions.assertEquals("weidxuregistry.azurecr.io/weidxu/az-func-java:v1",
            Utils.smartCompletionPrivateRegistryImage("az-func-java:v1", "https://weidxuregistry.azurecr.io/weidxu"));

        // completion not happen due to possible host
        Assertions.assertEquals("host.name/az-func-java:v1", Utils
            .smartCompletionPrivateRegistryImage("host.name/az-func-java:v1", "https://weidxuregistry.azurecr.io"));

        // completion not happen due to possible port
        Assertions.assertEquals("host:port/az-func-java:v1", Utils
            .smartCompletionPrivateRegistryImage("host:port/az-func-java:v1", "https://weidxuregistry.azurecr.io"));

        // completion not happen due to no idea what it is
        Assertions.assertEquals("/az-func-java:v1",
            Utils.smartCompletionPrivateRegistryImage("/az-func-java:v1", "https://weidxuregistry.azurecr.io"));

        // completion not happen due to incorrect serviceUrl
        Assertions.assertEquals("az-func-java:v1",
            Utils.smartCompletionPrivateRegistryImage("az-func-java:v1", "weidxuregistry.azurecr.io"));
    }

    @Test
    public void testBase16() {
        testBase16Encoding("", "");
        testBase16Encoding("f", "66");
        testBase16Encoding("fo", "666F");
        testBase16Encoding("foo", "666F6F");
        testBase16Encoding("foob", "666F6F62");
        testBase16Encoding("fooba", "666F6F6261");
        testBase16Encoding("foobar", "666F6F626172");
    }

    private static void testBase16Encoding(String decoded, String encoded) {
        Assertions.assertEquals(Utils.base16Encode(decoded.getBytes(StandardCharsets.UTF_8)), encoded);
    }

    @Test
    public void testBase64Url() {
        String encoded
            = "eyJuYmYiOjE1ODI2OTM0NTIsImV4cCI6MTU4MjY5Mzc1MiwiaWF0IjoxNTgyNjkzNDUyLCJpc3MiOiJodHRwczovL3dhMS13ZWlkeHUuc2NtLmF6dXJld2Vic2l0ZXMubmV0IiwiYXVkIjoiaHR0cHM6Ly93YTEtd2VpZHh1LmF6dXJld2Vic2l0ZXMubmV0L2F6dXJlZnVuY3Rpb25zIn0";
        String decoded
            = "{\"nbf\":1582693452,\"exp\":1582693752,\"iat\":1582693452,\"iss\":\"https://wa1-weidxu.scm.azurewebsites.net\",\"aud\":\"https://wa1-weidxu.azurewebsites.net/azurefunctions\"}";
        Assertions.assertEquals(decoded, new String(Base64.getUrlDecoder().decode(encoded), StandardCharsets.UTF_8));
    }

    @Test
    public void canImportCertificateFromHttpsUrl() {
        String pfxUrl = "https://example.com/cert.pfx";
        String armAuthorization = "Bearer test-token";
        AzureProfile profile = new AzureProfile("tenant", "subscription", AzureCloud.AZURE_PUBLIC_CLOUD);
        HttpPipeline armPipeline = new HttpPipelineBuilder().httpClient(request -> {
            if (request.getHttpMethod() == HttpMethod.GET) {
                Assertions.assertEquals(pfxUrl, request.getUrl().toString());
                Assertions.assertNull(request.getHeaders().getValue(HttpHeaderName.AUTHORIZATION));
                return Mono.just(new MockHttpResponse(request, 200, new byte[] { 1, 2, 3 }));
            }

            Assertions.assertEquals(HttpMethod.PUT, request.getHttpMethod());
            Assertions.assertEquals(armAuthorization, request.getHeaders().getValue(HttpHeaderName.AUTHORIZATION));
            Assertions.assertTrue(request.getBodyAsBinaryData().toString().contains("\"pfxBlob\":\"AQID\""));
            return Mono.just(new MockHttpResponse(request, 200, "{\"name\":\"cert\"}".getBytes(StandardCharsets.UTF_8))
                .addHeader("Content-Type", "application/json"));
        }).policies((context, next) -> {
            context.getHttpRequest().setHeader(HttpHeaderName.AUTHORIZATION, armAuthorization);
            return next.process();
        }).build();

        AppServiceCertificate certificate = AppServiceManager.authenticate(armPipeline, profile)
            .certificates()
            .define("cert")
            .withRegion(Region.US_EAST)
            .withExistingResourceGroup("rg")
            .withPfxFileFromUrl(pfxUrl)
            .withPfxPassword("test-password")
            .create();
        Assertions.assertEquals("cert", certificate.name());
    }

    @Test
    public void preservesFailedDownloadBodyAfterClosingResponse() {
        AtomicBoolean closed = new AtomicBoolean();
        byte[] body = "File not found".getBytes(StandardCharsets.UTF_8);
        Utils.FileDownloader downloader = new Utils.FileDownloader(request -> Mono.just(new HttpResponse(request) {
            @Override
            public int getStatusCode() {
                return 404;
            }

            @Override
            public String getHeaderValue(String name) {
                return null;
            }

            @Override
            public HttpHeaders getHeaders() {
                return new HttpHeaders();
            }

            @Override
            public Flux<ByteBuffer> getBody() {
                return Flux.defer(() -> {
                    Assertions.assertFalse(closed.get(), "The response body is no longer readable");
                    return Flux.just(ByteBuffer.wrap(body));
                });
            }

            @Override
            public Mono<byte[]> getBodyAsByteArray() {
                return FluxUtil.collectBytesInByteBufferStream(getBody());
            }

            @Override
            public Mono<String> getBodyAsString() {
                return getBodyAsString(StandardCharsets.UTF_8);
            }

            @Override
            public Mono<String> getBodyAsString(Charset charset) {
                return getBodyAsByteArray().map(bytes -> new String(bytes, charset));
            }

            @Override
            public void close() {
                closed.set(true);
            }
        }));

        HttpResponseException exception = Assertions.assertThrows(HttpResponseException.class,
            () -> downloader.downloadFileAsync("https://example.com/cert.pfx").block());
        Assertions.assertTrue(closed.get());
        Assertions.assertTrue(exception.getMessage().contains("404"));
        Assertions.assertEquals(new String(body, StandardCharsets.UTF_8),
            exception.getResponse().getBodyAsString().block());
    }

    @Test
    public void rejectsHttpCertificateUrl() {
        Utils.FileDownloader downloader = new Utils.FileDownloader(request -> Assertions.fail("Unexpected request"));

        Assertions.assertThrows(IllegalArgumentException.class,
            () -> downloader.downloadFileAsync("http://example.com/cert.pfx").block());
    }
}
