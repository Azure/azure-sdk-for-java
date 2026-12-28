// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.storage.common.implementation;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class SasImplUtilsTests {

    private Map<String, String> requestHeaders;
    private Map<String, String> requestQueryParams;

    @BeforeEach
    public void setup() {
        requestHeaders = new HashMap<>();
        requestQueryParams = new HashMap<>();
    }

    @ParameterizedTest
    @ValueSource(strings = { "\nvalue", "val\nue", "value\n", "value\r\n" })
    public void rejectLineFeedInSasField(String field) {
        SasStringToSignBuilder builder = new SasStringToSignBuilder().add("permissions", "r");

        IllegalArgumentException e
            = assertThrows(IllegalArgumentException.class, () -> builder.add("cacheControl", field));

        assertEquals("SAS field 'cacheControl' must not contain a line feed (\\n) character.", e.getMessage());
        assertFalse(e.getMessage().contains(field), e.getMessage());
    }

    @Test
    public void preserveEmptyFieldsAndLiteralPercentEncoding() {
        String stringToSign = new SasStringToSignBuilder().add("permissions", "first")
            .addEmpty()
            .add("cacheControl", "%0A")
            .add("contentType", (String) null)
            .build();

        assertEquals("first\n\n%0A\n", stringToSign);
    }

    @Test
    public void emptyRequestFieldsAreSignedAsEmpty() {
        String stringToSign = new SasStringToSignBuilder().add("permissions", "r")
            .addRequestHeaders(null)
            .addRequestQueryParameters(new HashMap<>())
            .add("cacheControl", "c")
            .build();

        assertEquals("r\n\n\nc", stringToSign);
    }

    @ParameterizedTest
    @ValueSource(booleans = { true, false })
    public void rejectLineFeedInRequestNameOrValue(boolean inName) {
        String name = inName ? "name\n" : "name";
        String value = inName ? "value" : "value\n";
        requestHeaders.put("first", "valid");
        requestHeaders.put(name, value);
        requestQueryParams.put("first", "valid");
        requestQueryParams.put(name, value);

        IllegalArgumentException headerError = assertThrows(IllegalArgumentException.class,
            () -> new SasStringToSignBuilder().addRequestHeaders(requestHeaders));
        IllegalArgumentException queryError = assertThrows(IllegalArgumentException.class,
            () -> new SasStringToSignBuilder().addRequestQueryParameters(requestQueryParams));

        String entry = inName ? "an entry name" : "an entry value";
        assertEquals("SAS field 'requestHeaders' must not contain " + entry + " with a line feed (\\n) character.",
            headerError.getMessage());
        assertEquals(
            "SAS field 'requestQueryParameters' must not contain " + entry + " with a line feed (\\n) character.",
            queryError.getMessage());
        for (IllegalArgumentException e : Arrays.asList(headerError, queryError)) {
            assertFalse(e.getMessage().contains(inName ? name : value), e.getMessage());
        }
    }

    @Test
    public void formatRequestHeadersNullReturnsNull() {
        assertNull(SasImplUtils.formatRequestHeaders(null, false));
    }

    @Test
    public void formatRequestHeadersEmptyReturnsNull() {
        assertNull(SasImplUtils.formatRequestHeaders(requestHeaders, false));
    }

    @Test
    public void formatRequestHeadersReturnsWithLastCharAsNewline() {
        requestHeaders.put("Some-Header", "someValue");
        String headerString = SasImplUtils.formatRequestHeaders(requestHeaders, true);

        assertNotEquals("", headerString);
        assertEquals("\n", headerString.substring(headerString.length() - 1));
    }

    @Test
    public void formatRequestHeadersForStringToSign() {
        requestHeaders.put(Constants.HeaderConstants.ENCRYPTION_KEY, "encryptionKeyValue");
        requestHeaders.put(Constants.HeaderConstants.CONTENT_ENCODING, "contentEncodingValue");
        requestHeaders.put(Constants.HeaderConstants.CONTENT_TYPE, "contentTypeValue");
        requestHeaders.put(Constants.HeaderConstants.CLIENT_REQUEST_ID, "clientRequestId");

        String expected
            = String.join("\n", "x-ms-encryption-key:encryptionKeyValue", "Content-Encoding:contentEncodingValue",
                "Content-Type:contentTypeValue", "x-ms-client-request-id:clientRequestId");

        String headers = SasImplUtils.formatRequestHeaders(requestHeaders, true);
        Integer newLineCount
            = Arrays.stream(headers.split("")).filter(s -> s.equals("\n")).collect(Collectors.toList()).size();

        String sortedExpected = Arrays.stream(expected.split("\n")).sorted().collect(Collectors.joining("\n")) + "\n";

        String sortedHeaders = Arrays.stream(headers.split("\n")).sorted().collect(Collectors.joining("\n")) + "\n";

        assertEquals(4, newLineCount);
        assertEquals(sortedExpected, sortedHeaders);
    }

    @Test
    public void formatRequestHeaders() {
        requestHeaders.put(Constants.HeaderConstants.ENCRYPTION_KEY, "encryptionKeyValue");
        requestHeaders.put(Constants.HeaderConstants.CONTENT_ENCODING, "contentEncodingValue");
        requestHeaders.put(Constants.HeaderConstants.CONTENT_TYPE, "contentTypeValue");
        requestHeaders.put(Constants.HeaderConstants.CLIENT_REQUEST_ID, "clientRequestId");

        String expected
            = String.join(",", "x-ms-encryption-key", "Content-Encoding", "Content-Type", "x-ms-client-request-id");

        String headers = SasImplUtils.formatRequestHeaders(requestHeaders, false);
        Integer expectedCount
            = Arrays.stream(headers.split("")).filter(s -> s.equals(",")).collect(Collectors.toList()).size() + 1;

        String sortedExpected = Arrays.stream(expected.split(",")).sorted().collect(Collectors.joining(","));
        String sortedHeaders = Arrays.stream(headers.split(",")).sorted().collect(Collectors.joining(","));

        assertEquals(4, expectedCount);
        assertEquals(sortedExpected, sortedHeaders);
    }

    @Test
    public void formatRequestQueryParamsNullReturnsNull() {
        assertNull(SasImplUtils.formatRequestQueryParameters(null, false));
    }

    @Test
    public void formatRequestQueryParamsEmptyReturnsNull() {
        assertNull(SasImplUtils.formatRequestQueryParameters(requestQueryParams, false));
    }

    @Test
    public void formatRequestQueryParamsReturnsWithFirstCharAsNewline() {
        requestQueryParams.put("someParam", "someValue");

        String queryParamString = SasImplUtils.formatRequestQueryParameters(requestQueryParams, true);

        assertNotEquals("", queryParamString);
        assertEquals("\n", queryParamString.substring(0, 1));
    }

    @Test
    public void formatRequestQueryParamsForStringToSign() {
        requestQueryParams.put("paramA", "valueA");
        requestQueryParams.put("paramB", "valueB");
        requestQueryParams.put("paramC", "valueC");
        String expected = "\nparamA:valueA\nparamB:valueB\nparamC:valueC";

        String queryParams = SasImplUtils.formatRequestQueryParameters(requestQueryParams, true);
        Integer newLineCount
            = Arrays.stream(queryParams.split("")).filter(s -> s.equals("\n")).collect(Collectors.toList()).size();
        String sortedExpected
            = "\n" + Arrays.stream(expected.substring(1).split("\n")).sorted().collect(Collectors.joining("\n"));
        String sortedQueryParams
            = "\n" + Arrays.stream(queryParams.substring(1).split("\n")).sorted().collect(Collectors.joining("\n"));

        assertEquals(3, newLineCount);
        assertEquals(sortedExpected, sortedQueryParams);
    }

    @Test
    public void formatRequestQueryParams() {
        requestQueryParams.put("paramA", "valueA");
        requestQueryParams.put("paramB", "valueB");
        requestQueryParams.put("paramC", "valueC");
        String expected = "paramA,paramB,paramC";

        String queryParams = SasImplUtils.formatRequestQueryParameters(requestQueryParams, false);
        Integer expectedCount
            = Arrays.stream(queryParams.split("")).filter(s -> s.equals(",")).collect(Collectors.toList()).size() + 1;
        String sortedExpected = Arrays.stream(expected.split(",")).sorted().collect(Collectors.joining(","));
        String sortedHeaders = Arrays.stream(queryParams.split(",")).sorted().collect(Collectors.joining(","));

        assertEquals(3, expectedCount);
        assertEquals(sortedExpected, sortedHeaders);
    }
}
