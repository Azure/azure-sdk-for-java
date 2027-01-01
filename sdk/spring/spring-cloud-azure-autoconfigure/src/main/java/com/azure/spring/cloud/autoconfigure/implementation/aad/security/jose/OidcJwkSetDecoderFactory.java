// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.spring.cloud.autoconfigure.implementation.aad.security.jose;

import com.nimbusds.jose.RemoteKeySourceException;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.source.JWKSetCacheRefreshEvaluator;
import com.nimbusds.jose.jwk.source.JWKSetSource;
import com.nimbusds.jose.jwk.source.JWKSourceBuilder;
import com.nimbusds.jose.proc.SecurityContext;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.util.Assert;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestOperations;

import java.io.IOException;
import java.net.URI;
import java.text.ParseException;
import java.util.function.Function;

/**
 * Creates OIDC ID-token decoders with the same verification algorithm and JWK caching policy on both transports.
 */
public final class OidcJwkSetDecoderFactory {

    private OidcJwkSetDecoderFactory() {
    }

    /**
     * Returns a decoder factory for the legacy Spring Security HTTP customization API.
     *
     * @param restOperations the JWK set HTTP client
     * @return the decoder factory for a JWK set URI
     */
    @SuppressWarnings("removal")
    public static Function<String, NimbusJwtDecoder> withRestOperations(RestOperations restOperations) {
        Assert.notNull(restOperations, "restOperations cannot be null");
        return uri -> NimbusJwtDecoder.withJwkSetUri(uri).jwsAlgorithm(SignatureAlgorithm.RS256)
            .restOperations(restOperations).build();
    }

    /**
     * Returns a decoder factory that uses {@link RestClient} to retrieve JWK sets.
     *
     * @param restClient the JWK set HTTP client
     * @return the decoder factory for a JWK set URI
     */
    public static Function<String, NimbusJwtDecoder> withRestClient(RestClient restClient) {
        Assert.notNull(restClient, "restClient cannot be null");
        return uri -> {
            Assert.hasText(uri, "jwkSetUri cannot be empty");
            // Match Spring Security's URI builder when it owns the default in-memory cache.
            return NimbusJwtDecoder.withJwkSource(JWKSourceBuilder.create(new HttpJwkSetSource(restClient, uri))
                    .cache(true).refreshAheadCache(false).rateLimited(false).build())
                .jwsAlgorithm(SignatureAlgorithm.RS256)
                .build();
        };
    }

    private record HttpJwkSetSource(RestClient restClient, String uri) implements JWKSetSource<SecurityContext> {

        @Override
        public JWKSet getJWKSet(JWKSetCacheRefreshEvaluator refreshEvaluator, long currentTime, SecurityContext context)
            throws RemoteKeySourceException {
            try {
                String jwks = RestClientResourceRetriever.getJwkSet(restClient, URI.create(uri)).getBody();
                Assert.notNull(jwks, "JWK Set response body must not be null");
                return JWKSet.parse(jwks);
            } catch (RestClientException | IllegalArgumentException | IOException | ParseException ex) {
                throw new RemoteKeySourceException(ex.getMessage(), ex);
            }
        }

        @Override
        public void close() {
        }
    }
}
