// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.core.http.jdk.httpclient.implementation;

import com.azure.core.http.HttpHeader;
import com.azure.core.util.logging.ClientLogger;

import java.util.AbstractMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;

/**
 * This class is a {@link Map} implementation that filters out headers that are not allowed to be set on an HTTP
 * request.
 * <p>
 * Based on logic used in {@link java.net.http.HttpHeaders#of(Map, BiPredicate)} it's known that the headers will be
 * accessed using {@link Map#forEach(BiConsumer)}. Give that, this class can be optimized to use the forEach method
 * on the raw HttpHeaders map used in azure-core which can filter out the headers that are not allowed to be set using
 * the known lowercase header names, then return the cased header name and values.
 */
final class HeaderFilteringMap extends AbstractMap<String, List<String>> {
    private final Map<String, HttpHeader> rawHeaders;
    private final Set<String> restrictedHeaders;
    private final ClientLogger logger;
    private final long bodyLength;
    private final boolean expectContinue;

    /**
     * Creates a new HeaderFilteringMap.
     *
     * @param rawHeaders The raw headers map.
     * @param restrictedHeaders The header filter.
     * @param logger The logger to log any errors.
     * @param bodyLength The content length of the request body publisher.
     * @param expectContinue Whether the request uses the JDK's {@code Expect: 100-continue} handling.
     */
    HeaderFilteringMap(Map<String, HttpHeader> rawHeaders, Set<String> restrictedHeaders, ClientLogger logger,
        long bodyLength, boolean expectContinue) {
        this.rawHeaders = rawHeaders;
        this.restrictedHeaders = restrictedHeaders;
        this.logger = logger;
        this.bodyLength = bodyLength;
        this.expectContinue = expectContinue;
    }

    @Override
    public Set<Entry<String, List<String>>> entrySet() {
        throw logger.logExceptionAsError(
            new UnsupportedOperationException("The only operation permitted by this Map is forEach."));
    }

    @Override
    public void forEach(BiConsumer<? super String, ? super List<String>> action) {
        rawHeaders.forEach((headerName, header) -> {
            if (!restrictedHeaders.contains(headerName)) {
                action.accept(header.getName(), header.getValuesList());
            } else if (isAppliedByClient(headerName, header.getValue(), bodyLength, expectContinue)) {
                logger.atVerbose()
                    .addKeyValue("headerName", headerName)
                    .log("The header is restricted by 'java.net.http.HttpClient' and won't be set directly. Its value "
                        + "is applied through the request configuration instead.");
            } else {
                logger.atWarning()
                    .addKeyValue("headerName", headerName)
                    .log("The header is restricted by 'java.net.http.HttpClient' and will be ignored. To allow this "
                        + "header to be set on the request, configure 'jdk.httpclient.allowRestrictedHeaders' with the "
                        + "header added in the comma-separated list.");
            }
        });
    }

    /**
     * Determines whether a restricted header's value is still honored by the JDK request without passing the header
     * through.
     * <p>
     * {@code Content-Length} is honored when it matches the length of the request body publisher, and
     * {@code Expect: 100-continue} is honored when the request enables
     * {@link java.net.http.HttpRequest#expectContinue()}.
     *
     * @param headerName The lowercase header name.
     * @param headerValue The header value.
     * @param bodyLength The content length of the request body publisher.
     * @param expectContinue Whether the request enables {@link java.net.http.HttpRequest#expectContinue()}.
     * @return Whether the header's value is applied by the client.
     */
    static boolean isAppliedByClient(String headerName, String headerValue, long bodyLength, boolean expectContinue) {
        if (headerValue == null) {
            return false;
        }

        if ("content-length".equals(headerName)) {
            try {
                return Long.parseLong(headerValue.trim()) == bodyLength;
            } catch (NumberFormatException ignored) {
                return false;
            }
        }

        if (!"expect".equals(headerName) || !expectContinue) {
            return false;
        }

        for (String expectation : headerValue.split(",")) {
            if (!"100-continue".equalsIgnoreCase(expectation.trim())) {
                return false;
            }
        }

        return true;
    }
}
