// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package io.clientcore.core.implementation.http.client;

import io.clientcore.core.http.models.HttpHeaders;
import io.clientcore.core.instrumentation.logging.ClientLogger;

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
 * on the raw HttpHeaders map used in clientcore which can filter out the headers that are not allowed to be set using
 * the known lowercase header names, then return the cased header name and values.
 */
final class HeaderFilteringMap extends AbstractMap<String, List<String>> {
    private final HttpHeaders headers;
    private final Set<String> restrictedHeaders;
    private final ClientLogger logger;
    private final long bodyLength;

    /**
     * Creates a new HeaderFilteringMap.
     *
     * @param headers The headers.
     * @param restrictedHeaders The header filter.
     * @param logger The logger to log any errors.
     * @param bodyLength The content length of the request body publisher.
     */
    HeaderFilteringMap(HttpHeaders headers, Set<String> restrictedHeaders, ClientLogger logger, long bodyLength) {
        this.headers = headers;
        this.restrictedHeaders = restrictedHeaders;
        this.logger = logger;
        this.bodyLength = bodyLength;
    }

    @Override
    public Set<Entry<String, List<String>>> entrySet() {
        throw logger.throwableAtError().log("The only operation permitted by this Map is forEach.", UnsupportedOperationException::new);
    }

    @Override
    public void forEach(BiConsumer<? super String, ? super List<String>> action) {
        headers.stream().forEach(header -> {
            String headerName = header.getName().getCaseInsensitiveName();
            if (!restrictedHeaders.contains(headerName)) {
                action.accept(header.getName().getValue(), header.getValues());
            } else if (isContentLengthApplied(headerName, header.getValue(), bodyLength)) {
                logger.atVerbose()
                    .addKeyValue("headerName", header.getName())
                    .log("The header is restricted by 'java.net.http.HttpClient' and won't be set directly. Its value "
                        + "is applied through the request configuration instead.");
            } else {
                logger.atWarning()
                    .addKeyValue("headerName", header.getName())
                    .log("The header is restricted by 'java.net.http.HttpClient' and will be ignored. To allow this "
                        + "header to be set on the request, configure 'jdk.httpclient.allowRestrictedHeaders' with the "
                        + "header added in the comma-separated list.");
            }
        });
    }

    /*
     * Content-Length sizes the request body publisher, so when it matches the body that is sent, filtering the header
     * loses nothing.
     */
    private static boolean isContentLengthApplied(String headerName, String headerValue, long bodyLength) {
        if (!"content-length".equals(headerName) || headerValue == null) {
            return false;
        }

        try {
            return Long.parseLong(headerValue.trim()) == bodyLength;
        } catch (NumberFormatException ignored) {
            return false;
        }
    }
}
