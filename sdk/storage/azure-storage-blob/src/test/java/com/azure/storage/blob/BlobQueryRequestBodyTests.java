// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.blob;

import com.azure.core.http.HttpClient;
import com.azure.core.http.HttpHeaders;
import com.azure.core.http.HttpPipelineBuilder;
import com.azure.core.http.HttpRequest;
import com.azure.core.http.HttpResponse;
import com.azure.core.test.http.MockHttpResponse;
import com.azure.core.util.FluxUtil;
import com.azure.storage.blob.models.BlobQueryDelimitedSerialization;
import com.azure.storage.blob.models.BlobQueryJsonSerialization;
import com.azure.storage.blob.models.BlobQueryParquetSerialization;
import com.azure.storage.blob.models.BlobQuerySerialization;
import com.azure.storage.blob.options.BlobQueryOptions;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Offline tests for the Query Blob Contents request body. Parquet takes no options, so the request carries an empty
 * ParquetTextConfiguration element only in the input serialization of a Parquet query, as the other Storage SDKs send.
 * Recorded tests don't compare request bodies, so these tests guard the body shape.
 */
public class BlobQueryRequestBodyTests {
    private static final String ENDPOINT = "https://account.blob.core.windows.net";
    private static final String PARQUET_ELEMENT = "<ParquetTextConfiguration/>";

    @ParameterizedTest
    @MethodSource("serializationSupplier")
    public void parquetConfigurationOnlyForParquetInput(BlobQuerySerialization input, BlobQuerySerialization output,
        int expectedInputParquetElements) {
        String body = sendQuery(input, output);

        assertEquals(expectedInputParquetElements, count(section(body, "InputSerialization"), PARQUET_ELEMENT));
        assertEquals(0, count(section(body, "OutputSerialization"), PARQUET_ELEMENT));
        assertEquals(expectedInputParquetElements, count(body, "ParquetTextConfiguration"));
    }

    private static Stream<Arguments> serializationSupplier() {
        return Stream.of(Arguments.of(null, null, 0), Arguments.of(delimited(), delimited(), 0),
            Arguments.of(json(), json(), 0), Arguments.of(delimited(), json(), 0),
            Arguments.of(new BlobQueryParquetSerialization(), json(), 1),
            Arguments.of(new BlobQueryParquetSerialization(), delimited(), 1));
    }

    private static BlobQueryDelimitedSerialization delimited() {
        return new BlobQueryDelimitedSerialization().setColumnSeparator(',')
            .setRecordSeparator('\n')
            .setFieldQuote('"')
            .setEscapeChar('\\')
            .setHeadersPresent(false);
    }

    private static BlobQueryJsonSerialization json() {
        return new BlobQueryJsonSerialization().setRecordSeparator('\n');
    }

    private static String sendQuery(BlobQuerySerialization input, BlobQuerySerialization output) {
        AtomicReference<String> body = new AtomicReference<>();
        HttpClient httpClient = request -> captureBody(request, body);
        BlobAsyncClient client = new BlobClientBuilder().endpoint(ENDPOINT)
            .containerName("container")
            .blobName("blob")
            .pipeline(new HttpPipelineBuilder().httpClient(httpClient).build())
            .buildAsyncClient();

        client.queryWithResponse(new BlobQueryOptions("SELECT * from BlobStorage").setInputSerialization(input)
            .setOutputSerialization(output)).block();

        assertTrue(body.get() != null && body.get().contains("<QueryRequest>"), "Expected a Query Blob Contents body");
        return body.get();
    }

    private static Mono<HttpResponse> captureBody(HttpRequest request, AtomicReference<String> body) {
        return FluxUtil.collectBytesInByteBufferStream(request.getBody()).map(bytes -> {
            body.set(new String(bytes, StandardCharsets.UTF_8));
            return new MockHttpResponse(request, 200, new HttpHeaders());
        });
    }

    private static String section(String body, String elementName) {
        Matcher matcher = Pattern.compile("<" + elementName + ">(.*?)</" + elementName + ">").matcher(body);
        return matcher.find() ? matcher.group(1) : "";
    }

    private static int count(String text, String token) {
        int count = 0;
        for (int index = text.indexOf(token); index >= 0; index = text.indexOf(token, index + token.length())) {
            count++;
        }
        return count;
    }
}
