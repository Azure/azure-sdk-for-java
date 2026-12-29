// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.spring.cloud.autoconfigure.implementation.aad.security;

import com.azure.spring.cloud.autoconfigure.implementation.aad.configuration.properties.AadAuthenticationProperties;
import com.azure.spring.cloud.autoconfigure.implementation.aad.jwk.TestJwks;
import com.azure.spring.cloud.autoconfigure.implementation.aad.security.constants.AadJwtClaimNames;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtValidationException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestTemplate;

import java.time.Instant;
import java.util.Date;
import java.util.List;

import static com.azure.spring.cloud.core.implementation.util.ReflectionUtils.getField;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class AadOidcIdTokenDecoderFactoryTests {

    private static final String CLIENT_ID = "client-id";
    private static final String TENANT_ID = "fake-tenant-id";
    private static final String ATTACKER_TENANT_ID = "attacker-tenant-id";
    private static final String JWK_SET_URI = "https://login.microsoftonline.com/common/discovery/v2.0/keys";

    @Test
    void createDecoderRejectsNullContext() {
        AadOidcIdTokenDecoderFactory factory = createFactory(TENANT_ID);
        assertThrows(IllegalArgumentException.class, () -> factory.createDecoder(null));
    }

    @Test
    void singleTenantRejectsUntrustedIssuer() {
        OAuth2TokenValidator<Jwt> validator = extractValidator(createFactory(TENANT_ID));
        Jwt jwt = idToken("https://sts.windows.net/" + ATTACKER_TENANT_ID + "/v2.0", ATTACKER_TENANT_ID);
        assertThat(validator.validate(jwt).getErrors()).isNotEmpty();
    }

    @Test
    void singleTenantAcceptsTrustedIssuer() {
        OAuth2TokenValidator<Jwt> validator = extractValidator(createFactory(TENANT_ID));
        Jwt jwt = idToken("https://login.microsoftonline.com/" + TENANT_ID + "/v2.0", TENANT_ID);
        assertThat(validator.validate(jwt).getErrors()).isEmpty();
    }

    @Test
    void multiTenantRejectsIssuerInconsistentWithTid() {
        OAuth2TokenValidator<Jwt> validator = extractValidator(createFactory("common"));
        // The issuer claims one tenant while the tid claims another: cross-tenant inconsistency must be rejected.
        Jwt jwt = idToken("https://login.microsoftonline.com/" + TENANT_ID + "/v2.0", ATTACKER_TENANT_ID);
        assertThat(validator.validate(jwt).getErrors()).isNotEmpty();
    }

    @Test
    void multiTenantAcceptsIssuerConsistentWithTid() {
        OAuth2TokenValidator<Jwt> validator = extractValidator(createFactory("common"));
        Jwt jwt = idToken("https://login.microsoftonline.com/" + TENANT_ID + "/v2.0", TENANT_ID);
        assertThat(validator.validate(jwt).getErrors()).isEmpty();
    }

    @Test
    void rejectsWrongAudience() {
        OAuth2TokenValidator<Jwt> validator = extractValidator(createFactory(TENANT_ID));
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "RS256")
                .claim(AadJwtClaimNames.ISS, "https://login.microsoftonline.com/" + TENANT_ID + "/v2.0")
                .claim(AadJwtClaimNames.TID, TENANT_ID)
                .subject("subject")
                .audience(List.of("some-other-client-id"))
                .issuedAt(Instant.now().minusSeconds(60))
                .expiresAt(Instant.now().plusSeconds(600))
                .build();
        assertThat(validator.validate(jwt).getErrors()).isNotEmpty();
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    @SuppressWarnings("removal")
    void cachesTheJwkSetAndRefreshesWhenTheSigningKeyRotates(boolean useRestClient) throws JOSEException {
        AadAuthenticationProperties properties = new AadAuthenticationProperties();
        properties.getProfile().setTenantId(TENANT_ID);
        AadOidcIdTokenDecoderFactory factory;
        MockRestServiceServer server;
        if (useRestClient) {
            RestClient.Builder builder = RestClient.builder();
            server = MockRestServiceServer.bindTo(builder).build();
            factory = AadOidcIdTokenDecoderFactory.withRestClient(JWK_SET_URI, builder.build(), properties);
        } else {
            RestTemplate template = new RestTemplate();
            server = MockRestServiceServer.bindTo(template).build();
            factory = new AadOidcIdTokenDecoderFactory(JWK_SET_URI, template, properties);
        }

        RSAKey original = TestJwks.DEFAULT_RSA_JWK;
        RSAKey rotated = new RSAKeyGenerator(2048).keyID("rotated-key").generate();
        server.expect(requestTo(JWK_SET_URI))
            .andRespond(withSuccess(new JWKSet(original.toPublicJWK()).toString(), MediaType.APPLICATION_JSON));
        server.expect(requestTo(JWK_SET_URI))
            .andRespond(withSuccess(new JWKSet(rotated.toPublicJWK()).toString(), MediaType.APPLICATION_JSON));

        String issuer = "https://login.microsoftonline.com/" + TENANT_ID + "/v2.0";
        JwtDecoder decoder = factory.createDecoder(clientRegistration());
        String originalToken = signIdToken(original, issuer);
        assertThat(decoder.decode(originalToken).getSubject()).isEqualTo("subject");
        assertThat(decoder.decode(originalToken).getSubject()).isEqualTo("subject");
        assertThat(factory.createDecoder(clientRegistration())).isSameAs(decoder);
        assertThat(decoder.decode(signIdToken(rotated, issuer)).getSubject()).isEqualTo("subject");
        String wrongIssuerToken = signIdToken(rotated, "https://wrong.example.test/issuer");
        assertThrows(JwtValidationException.class, () -> decoder.decode(wrongIssuerToken));
        server.verify();
    }

    @ParameterizedTest
    @EnumSource(names = { "NOT_FOUND", "SERVICE_UNAVAILABLE" })
    void doesNotAcceptOrCacheJwkSetsFromHttpErrors(HttpStatus errorStatus) throws JOSEException {
        RestClient.Builder builder = RestClient.builder().defaultStatusHandler(HttpStatusCode::isError,
            (request, response) -> { });
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        AadAuthenticationProperties properties = new AadAuthenticationProperties();
        properties.getProfile().setTenantId(TENANT_ID);
        JwtDecoder decoder = AadOidcIdTokenDecoderFactory.withRestClient(JWK_SET_URI, builder.build(), properties)
            .createDecoder(clientRegistration());

        RSAKey key = TestJwks.DEFAULT_RSA_JWK;
        String jwks = new JWKSet(key.toPublicJWK()).toString();
        String token = signIdToken(key, "https://login.microsoftonline.com/" + TENANT_ID + "/v2.0");
        server.expect(requestTo(JWK_SET_URI))
            .andRespond(withStatus(errorStatus).contentType(MediaType.APPLICATION_JSON).body(jwks));
        server.expect(requestTo(JWK_SET_URI)).andRespond(withSuccess(jwks, MediaType.APPLICATION_JSON));

        JwtException error = assertThrows(JwtException.class, () -> decoder.decode(token));
        assertThat(error).hasMessageContaining("JWK set request failed with HTTP status " + errorStatus.value());
        assertThat(decoder.decode(token).getSubject()).isEqualTo("subject");
        server.verify();
    }

    private static String signIdToken(RSAKey key, String issuer) throws JOSEException {
        Instant now = Instant.now();
        SignedJWT jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(key.getKeyID()).build(),
            new JWTClaimsSet.Builder().issuer(issuer).subject("subject").audience(CLIENT_ID)
                .issueTime(Date.from(now.minusSeconds(60))).expirationTime(Date.from(now.plusSeconds(600))).build());
        jwt.sign(new RSASSASigner(key));
        return jwt.serialize();
    }

    private static Jwt idToken(String issuer, String tenantId) {
        return Jwt.withTokenValue("token")
                .header("alg", "RS256")
                .claim(AadJwtClaimNames.ISS, issuer)
                .claim(AadJwtClaimNames.TID, tenantId)
                .subject("subject")
                .audience(List.of(CLIENT_ID))
                .issuedAt(Instant.now().minusSeconds(60))
                .expiresAt(Instant.now().plusSeconds(600))
                .build();
    }

    @SuppressWarnings("unchecked")
    private static OAuth2TokenValidator<Jwt> extractValidator(AadOidcIdTokenDecoderFactory factory) {
        JwtDecoder decoder = factory.createDecoder(clientRegistration());
        return (OAuth2TokenValidator<Jwt>) getField(NimbusJwtDecoder.class, "jwtValidator", decoder);
    }

    private static AadOidcIdTokenDecoderFactory createFactory(String tenantId) {
        AadAuthenticationProperties properties = new AadAuthenticationProperties();
        properties.getProfile().setTenantId(tenantId);
        properties.getCredential().setClientId(CLIENT_ID);
        return AadOidcIdTokenDecoderFactory.withRestClient(JWK_SET_URI, RestClient.create(), properties);
    }

    private static ClientRegistration clientRegistration() {
        return ClientRegistration
                .withRegistrationId("azure")
                .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri("{baseUrl}/{action}/oauth2/code/{registrationId}")
                .scope("openid")
                .authorizationUri("https://login.microsoftonline.com/common/oauth2/v2.0/authorize")
                .tokenUri("https://login.microsoftonline.com/common/oauth2/v2.0/token")
                .jwkSetUri(JWK_SET_URI)
                .clientName("azure")
                .clientId(CLIENT_ID)
                .clientSecret("client-secret")
                .build();
    }
}
