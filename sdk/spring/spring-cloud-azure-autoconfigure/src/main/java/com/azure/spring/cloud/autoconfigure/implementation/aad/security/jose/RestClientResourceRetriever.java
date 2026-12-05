// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.spring.cloud.autoconfigure.implementation.aad.security.jose;

import com.nimbusds.jose.util.Resource;
import com.nimbusds.jose.util.ResourceRetriever;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;

/**
 * Retrieves a JWK set using a configured Spring {@link RestClient}.
 */
public final class RestClientResourceRetriever implements ResourceRetriever {

    private static final MediaType APPLICATION_JWK_SET_JSON = new MediaType("application", "jwk-set+json");

    private final RestClient restClient;

    /**
     * Creates a retriever for JWK set requests.
     *
     * @param restClient the client used for requests
     */
    public RestClientResourceRetriever(RestClient restClient) {
        this.restClient = restClient;
    }

    @Override
    public Resource retrieveResource(URL url) throws IOException {
        ResponseEntity<String> response;
        try {
            response = getJwkSet(restClient, url.toURI());
        } catch (RestClientException | URISyntaxException | IllegalArgumentException ex) {
            throw new IOException(ex);
        }
        return new Resource(response.getBody(), "UTF-8");
    }

    static ResponseEntity<String> getJwkSet(RestClient client, URI uri) throws IOException {
        ResponseEntity<String> response = client.get().uri(uri).accept(MediaType.APPLICATION_JSON, APPLICATION_JWK_SET_JSON)
            .retrieve().toEntity(String.class);
        if (response.getStatusCode().isError()) {
            throw new IOException("JWK set request failed with HTTP status " + response.getStatusCode());
        }
        return response;
    }
}
