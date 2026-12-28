// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.spring.cloud.autoconfigure.implementation.aad.security.graph;

import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestOperations;

import java.net.URI;

/**
 * Sends Graph membership requests without coupling response handling to the HTTP client.
 *
 * @param <T> the response body type
 */
@FunctionalInterface
public interface GraphMembershipRequest<T> {

    /**
     * Gets a page of Graph memberships.
     *
     * @param url the page URL
     * @param headers the request headers
     * @return the HTTP response
     */
    ResponseEntity<T> get(String url, HttpHeaders headers);

    /**
     * Creates a request using the modern HTTP client.
     *
     * @param client the HTTP client
     * @param bodyType the response body type
     * @param <T> the response body type
     * @return the membership request
     */
    static <T> GraphMembershipRequest<T> withRestClient(RestClient client, Class<T> bodyType) {
        // Graph returns nextLink already encoded; the String overload would expand and encode it again.
        return (url, headers) -> client.get().uri(URI.create(url)).headers(request -> request.addAll(headers))
            .retrieve().toEntity(bodyType);
    }

    /**
     * Creates a request that preserves the behavior of an explicitly configured legacy client.
     *
     * @param client the legacy client
     * @param bodyType the response body type
     * @param <T> the response body type
     * @return the membership request
     */
    @SuppressWarnings("removal")
    static <T> GraphMembershipRequest<T> withRestOperations(RestOperations client, Class<T> bodyType) {
        return (url, headers) -> client.exchange(url, HttpMethod.GET, new HttpEntity<>(headers), bodyType);
    }
}
