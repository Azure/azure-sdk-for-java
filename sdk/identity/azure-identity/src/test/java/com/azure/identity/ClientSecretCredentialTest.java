// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.identity;

import com.azure.core.credential.AccessToken;
import com.azure.core.credential.TokenRequestContext;
import com.azure.core.exception.ClientAuthenticationException;
import com.azure.core.http.HttpClient;
import com.azure.core.http.HttpHeaderName;
import com.azure.core.http.HttpHeaders;
import com.azure.core.http.HttpMethod;
import com.azure.core.http.HttpRequest;
import com.azure.core.http.HttpResponse;
import com.azure.core.test.http.MockHttpResponse;
import com.azure.core.util.Context;
import com.azure.identity.implementation.IdentityClient;
import com.azure.identity.implementation.IdentityClientOptions;
import com.azure.identity.implementation.IdentitySyncClient;
import com.azure.identity.util.TestUtils;
import com.microsoft.aad.msal4j.MsalServiceException;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.MockedConstruction;
import org.mockito.exceptions.misusing.InvalidUseOfMatchersException;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.fail;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.when;

public class ClientSecretCredentialTest {

    private static final String TENANT_ID = "contoso.com";
    private static final String CLIENT_ID = UUID.randomUUID().toString();
    private static final String SCOPE = "https://management.azure.com/.default";
    private static final String CAE_CLAIMS = "{\"access_token\":{\"auth_time\":{\"essential\":true}}}";

    @Test
    public void testValidSecrets() throws Exception {
        // setup
        String secret = "secret";
        String token1 = "token1";
        String token2 = "token2";
        TokenRequestContext request1 = new TokenRequestContext().addScopes("https://management.azure.com");
        TokenRequestContext request2 = new TokenRequestContext().addScopes("https://vault.azure.net");
        OffsetDateTime expiresAt = OffsetDateTime.now(ZoneOffset.UTC).plusHours(1);

        // mock
        try (MockedConstruction<IdentityClient> identityClientMock
            = mockConstruction(IdentityClient.class, (identityClient, context) -> {
                when(identityClient.authenticateWithConfidentialClientCache(any())).thenReturn(Mono.empty());
                when(identityClient.authenticateWithConfidentialClient(request1))
                    .thenReturn(TestUtils.getMockAccessToken(token1, expiresAt));
                when(identityClient.authenticateWithConfidentialClient(request2))
                    .thenReturn(TestUtils.getMockAccessToken(token2, expiresAt));
            })) {
            // test
            ClientSecretCredential credential = new ClientSecretCredentialBuilder().tenantId(TENANT_ID)
                .clientId(CLIENT_ID)
                .clientSecret(secret)
                .additionallyAllowedTenants("*")
                .build();
            StepVerifier.create(credential.getToken(request1))
                .expectNextMatches(accessToken -> token1.equals(accessToken.getToken())
                    && expiresAt.getSecond() == accessToken.getExpiresAt().getSecond())
                .verifyComplete();
            StepVerifier.create(credential.getToken(request2))
                .expectNextMatches(accessToken -> token2.equals(accessToken.getToken())
                    && expiresAt.getSecond() == accessToken.getExpiresAt().getSecond())
                .verifyComplete();
            Assertions.assertNotNull(identityClientMock);
        }

        // mock
        try (MockedConstruction<IdentitySyncClient> identityClientMock
            = mockConstruction(IdentitySyncClient.class, (identitySyncClient, context) -> {
                when(identitySyncClient.authenticateWithConfidentialClientCache(any()))
                    .thenThrow(new IllegalStateException("Test"));
                when(identitySyncClient.authenticateWithConfidentialClient(request1))
                    .thenReturn(TestUtils.getMockAccessTokenSync(token1, expiresAt));
                when(identitySyncClient.authenticateWithConfidentialClient(request2))
                    .thenReturn(TestUtils.getMockAccessTokenSync(token2, expiresAt));
            })) {
            // test
            ClientSecretCredential credential = new ClientSecretCredentialBuilder().tenantId(TENANT_ID)
                .clientId(CLIENT_ID)
                .clientSecret(secret)
                .additionallyAllowedTenants("*")
                .build();

            AccessToken accessToken = credential.getTokenSync(request1);
            Assertions.assertEquals(token1, accessToken.getToken());
            Assertions.assertTrue(expiresAt.getSecond() == accessToken.getExpiresAt().getSecond());

            accessToken = credential.getTokenSync(request2);
            Assertions.assertEquals(token2, accessToken.getToken());
            Assertions.assertTrue(expiresAt.getSecond() == accessToken.getExpiresAt().getSecond());
            Assertions.assertNotNull(identityClientMock);
        }
    }

    @Test
    public void testValidSecretsCAE() throws Exception {
        // setup
        String secret = "secret";
        String token1 = "token1";
        String token2 = "token2";
        TokenRequestContext request1
            = new TokenRequestContext().addScopes("https://management.azure.com").setCaeEnabled(true);
        TokenRequestContext request2
            = new TokenRequestContext().addScopes("https://vault.azure.net").setCaeEnabled(true);
        OffsetDateTime expiresAt = OffsetDateTime.now(ZoneOffset.UTC).plusHours(1);

        // mock
        try (MockedConstruction<IdentityClient> identityClientMock
            = mockConstruction(IdentityClient.class, (identityClient, context) -> {
                when(identityClient.authenticateWithConfidentialClientCache(any())).thenReturn(Mono.empty());
                when(identityClient.authenticateWithConfidentialClient(request1)).thenAnswer(invocation -> {
                    TokenRequestContext argument = (TokenRequestContext) invocation.getArguments()[0];
                    if (argument.getScopes().size() == 1 && argument.isCaeEnabled()) {
                        return TestUtils.getMockMsalToken(token1, expiresAt);
                    } else {
                        throw new InvalidUseOfMatchersException(
                            String.format("Argument %s does not match", (Object) argument));
                    }
                });
                when(identityClient.authenticateWithConfidentialClient(request2)).thenAnswer(invocation -> {
                    TokenRequestContext argument = (TokenRequestContext) invocation.getArguments()[0];
                    if (argument.getScopes().size() == 1 && argument.isCaeEnabled()) {
                        return TestUtils.getMockMsalToken(token2, expiresAt);
                    } else {
                        throw new InvalidUseOfMatchersException(
                            String.format("Argument %s does not match", (Object) argument));
                    }
                });
            })) {
            // test
            ClientSecretCredential credential = new ClientSecretCredentialBuilder().tenantId(TENANT_ID)
                .clientId(CLIENT_ID)
                .clientSecret(secret)
                .additionallyAllowedTenants("*")
                .build();
            StepVerifier.create(credential.getToken(request1))
                .expectNextMatches(accessToken -> token1.equals(accessToken.getToken())
                    && expiresAt.getSecond() == accessToken.getExpiresAt().getSecond())
                .verifyComplete();
            StepVerifier.create(credential.getToken(request2))
                .expectNextMatches(accessToken -> token2.equals(accessToken.getToken())
                    && expiresAt.getSecond() == accessToken.getExpiresAt().getSecond())
                .verifyComplete();
            Assertions.assertNotNull(identityClientMock);
        }

        // mock
        try (MockedConstruction<IdentitySyncClient> identityClientMock
            = mockConstruction(IdentitySyncClient.class, (identitySyncClient, context) -> {
                when(identitySyncClient.authenticateWithConfidentialClientCache(any()))
                    .thenThrow(new IllegalStateException("Test"));
                when(identitySyncClient.authenticateWithConfidentialClient(request1)).thenAnswer(invocation -> {
                    TokenRequestContext argument = (TokenRequestContext) invocation.getArguments()[0];
                    if (argument.getScopes().size() == 1 && argument.isCaeEnabled()) {
                        return TestUtils.getMockMsalTokenSync(token1, expiresAt);
                    } else {
                        throw new InvalidUseOfMatchersException(
                            String.format("Argument %s does not match", (Object) argument));
                    }
                });
                when(identitySyncClient.authenticateWithConfidentialClient(request2)).thenAnswer(invocation -> {
                    TokenRequestContext argument = (TokenRequestContext) invocation.getArguments()[0];
                    if (argument.getScopes().size() == 1 && argument.isCaeEnabled()) {
                        return TestUtils.getMockMsalTokenSync(token2, expiresAt);
                    } else {
                        throw new InvalidUseOfMatchersException(
                            String.format("Argument %s does not match", (Object) argument));
                    }
                });
            })) {
            // test
            ClientSecretCredential credential = new ClientSecretCredentialBuilder().tenantId(TENANT_ID)
                .clientId(CLIENT_ID)
                .clientSecret(secret)
                .additionallyAllowedTenants("*")
                .build();

            AccessToken accessToken = credential.getTokenSync(request1);
            Assertions.assertEquals(token1, accessToken.getToken());
            Assertions.assertTrue(expiresAt.getSecond() == accessToken.getExpiresAt().getSecond());

            accessToken = credential.getTokenSync(request2);
            Assertions.assertEquals(token2, accessToken.getToken());
            Assertions.assertTrue(expiresAt.getSecond() == accessToken.getExpiresAt().getSecond());
            Assertions.assertNotNull(identityClientMock);
        }
    }

    @Test
    public void testInvalidSecrets() throws Exception {
        // setup
        String secret = "secret";
        String badSecret = "badsecret";
        String token1 = "token1";
        TokenRequestContext request = new TokenRequestContext().addScopes("https://management.azure.com");

        // mock
        try (MockedConstruction<IdentityClient> identityClientMock
            = mockConstruction(IdentityClient.class, (identityClient, context) -> {
                when(identityClient.authenticateWithConfidentialClientCache(any())).thenReturn(Mono.empty());
                when(identityClient.authenticateWithConfidentialClient(request))
                    .thenReturn(Mono.error(new MsalServiceException("bad secret", "BadSecret")));
                when(identityClient.getIdentityClientOptions()).thenReturn(new IdentityClientOptions());
            })) {
            // test
            ClientSecretCredential credential = new ClientSecretCredentialBuilder().tenantId(TENANT_ID)
                .clientId(CLIENT_ID)
                .clientSecret(badSecret)
                .additionallyAllowedTenants("*")
                .build();
            StepVerifier.create(credential.getToken(request))
                .expectErrorMatches(e -> e instanceof MsalServiceException && "bad secret".equals(e.getMessage()))
                .verify();
            Assertions.assertNotNull(identityClientMock);
        }

        try (MockedConstruction<IdentitySyncClient> identityClientMock
            = mockConstruction(IdentitySyncClient.class, (identitySyncClient, context) -> {
                when(identitySyncClient.authenticateWithConfidentialClientCache(any()))
                    .thenThrow(new IllegalStateException("Test"));
                when(identitySyncClient.authenticateWithConfidentialClient(request))
                    .thenThrow(new MsalServiceException("bad secret", "BadSecret"));
                when(identitySyncClient.getIdentityClientOptions()).thenReturn(new IdentityClientOptions());
            })) {
            // test
            ClientSecretCredential credential = new ClientSecretCredentialBuilder().tenantId(TENANT_ID)
                .clientId(CLIENT_ID)
                .clientSecret(badSecret)
                .additionallyAllowedTenants("*")
                .build();
            try {
                credential.getTokenSync(request);
            } catch (Exception e) {
                Assertions.assertTrue(e instanceof MsalServiceException && "bad secret".equals(e.getMessage()));
            }
            Assertions.assertNotNull(identityClientMock);
        }
    }

    @Test
    public void testInvalidParameters() throws Exception {
        // setup
        String secret = "secret";
        String token1 = "token1";
        TokenRequestContext request = new TokenRequestContext().addScopes("https://management.azure.com");
        OffsetDateTime expiresOn = OffsetDateTime.now(ZoneOffset.UTC).plusHours(1);

        // mock
        try (MockedConstruction<IdentityClient> identityClientMock
            = mockConstruction(IdentityClient.class, (identityClient, context) -> {
                when(identityClient.authenticateWithConfidentialClientCache(any())).thenReturn(Mono.empty());
                when(identityClient.authenticateWithConfidentialClient(request))
                    .thenReturn(TestUtils.getMockAccessToken(token1, expiresOn));
            })) {
            // test
            try {
                new ClientSecretCredentialBuilder().clientId(CLIENT_ID)
                    .clientSecret(secret)
                    .additionallyAllowedTenants("*")
                    .build();
                fail();
            } catch (IllegalArgumentException e) {
                Assertions.assertTrue(e.getMessage().contains("tenantId"));
            }
            try {
                new ClientSecretCredentialBuilder().tenantId(TENANT_ID)
                    .clientSecret(secret)
                    .additionallyAllowedTenants("*")
                    .build();
                fail();
            } catch (IllegalArgumentException e) {
                Assertions.assertTrue(e.getMessage().contains("clientId"));
            }
            try {
                new ClientSecretCredentialBuilder().tenantId(TENANT_ID)
                    .clientId(CLIENT_ID)
                    .additionallyAllowedTenants("*")
                    .build();
                fail();
            } catch (IllegalArgumentException e) {
                Assertions.assertTrue(e.getMessage().contains("clientSecret"));
            }
            Assertions.assertNotNull(identityClientMock);
        }
    }

    @Test
    public void testInvalidAdditionalTenant() throws Exception {
        // setup
        String badSecret = "badsecret";

        TokenRequestContext request
            = new TokenRequestContext().addScopes("https://vault.azure.net/.default").setTenantId("newTenant");

        ClientSecretCredential credential = new ClientSecretCredentialBuilder().tenantId(TENANT_ID)
            .clientId(CLIENT_ID)
            .clientSecret(badSecret)
            .additionallyAllowedTenants("RANDOM")
            .build();
        StepVerifier.create(credential.getToken(request))
            .expectErrorMatches(e -> e instanceof ClientAuthenticationException
                && (e.getMessage().startsWith("The current credential is not configured to")))
            .verify();
    }

    @Test
    public void testInvalidMultiTenantAuth() throws Exception {
        // setup
        String badSecret = "badsecret";
        TokenRequestContext request
            = new TokenRequestContext().addScopes("https://vault.azure.net/.default").setTenantId("newTenant");

        ClientSecretCredential credential = new ClientSecretCredentialBuilder().tenantId(TENANT_ID)
            .clientId(CLIENT_ID)
            .clientSecret(badSecret)
            .build();
        StepVerifier.create(credential.getToken(request))
            .expectErrorMatches(e -> e instanceof ClientAuthenticationException
                && (e.getMessage().startsWith("The current credential is not configured to")))
            .verify();
    }

    @Test
    public void testValidMultiTenantAuth() throws Exception {
        // setup
        String badSecret = "badsecret";

        TokenRequestContext request
            = new TokenRequestContext().addScopes("https://vault.azure.net/.default").setTenantId("newTenant");

        ClientSecretCredential credential = new ClientSecretCredentialBuilder().tenantId(TENANT_ID)
            .clientId(CLIENT_ID)
            .clientSecret(badSecret)
            .additionallyAllowedTenants("*")
            .build();
        StepVerifier.create(credential.getToken(request))
            .expectErrorMatches(e -> e instanceof MsalServiceException)
            .verify();
    }

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    public void refreshesCachedTokenForCaeClaims(boolean async) {
        FakeEntraHttpClient http = new FakeEntraHttpClient();
        ClientSecretCredential credential = credentialWithFakeEntra(http);
        TokenRequestContext request = new TokenRequestContext().addScopes(SCOPE).setCaeEnabled(true);
        Assertions.assertEquals("access-token-1", getToken(credential, request, async).getToken());
        Assertions.assertEquals("access-token-1", getToken(credential, request, async).getToken());
        Assertions.assertEquals(1, http.tokenForms.size());

        TokenRequestContext claimsRequest
            = new TokenRequestContext().addScopes(SCOPE).setCaeEnabled(true).setClaims(CAE_CLAIMS);
        Assertions.assertEquals("access-token-2", getToken(credential, claimsRequest, async).getToken());
        Assertions.assertEquals(2, http.tokenForms.size());
        String claims = http.tokenForms.get(1).get("claims");
        Assertions.assertNotNull(claims);
        Assertions.assertTrue(claims.contains("auth_time"), claims);
        Assertions.assertTrue(claims.contains("CP1"), claims);
    }

    @Test
    public void forwardsClaimsOnAsyncTokenRequests() {
        FakeEntraHttpClient http = new FakeEntraHttpClient();
        TokenRequestContext request
            = new TokenRequestContext().addScopes(SCOPE).setCaeEnabled(true).setClaims(CAE_CLAIMS);
        getToken(credentialWithFakeEntra(http), request, true);
        Assertions.assertTrue(http.tokenForms.get(0).get("claims").contains("auth_time"));
    }

    private static ClientSecretCredential credentialWithFakeEntra(FakeEntraHttpClient http) {
        return new ClientSecretCredentialBuilder().tenantId(TENANT_ID)
            .clientId(CLIENT_ID)
            .clientSecret("secret")
            .httpClient(http)
            .disableInstanceDiscovery()
            .build();
    }

    private static AccessToken getToken(ClientSecretCredential credential, TokenRequestContext request, boolean async) {
        return async ? credential.getToken(request).block(Duration.ofSeconds(20)) : credential.getTokenSync(request);
    }

    private static final class FakeEntraHttpClient implements HttpClient {
        private final List<Map<String, String>> tokenForms = Collections.synchronizedList(new ArrayList<>());

        @Override
        public Mono<HttpResponse> send(HttpRequest request) {
            return Mono.fromSupplier(() -> sendSync(request, Context.NONE));
        }

        @Override
        public HttpResponse sendSync(HttpRequest request, Context context) {
            String authority = "https://" + request.getUrl().getAuthority();
            String tenant = request.getUrl().getPath().split("/")[1];
            if (request.getUrl().getPath().contains(".well-known/openid-configuration")) {
                String endpoint = authority + "/" + tenant + "/oauth2/v2.0/";
                return response(request, "{\"token_endpoint\":\"" + endpoint + "token\"," + "\"issuer\":\"" + authority
                    + "/" + tenant + "/v2.0\"," + "\"authorization_endpoint\":\"" + endpoint + "authorize\"}");
            }
            Assertions.assertTrue(request.getUrl().getPath().endsWith("/token"),
                "Unexpected request: " + request.getUrl());
            Assertions.assertEquals(HttpMethod.POST, request.getHttpMethod());
            Map<String, String> form = parseForm(request.getBodyAsBinaryData().toString());
            tokenForms.add(form);
            return response(request,
                "{\"token_type\":\"Bearer\",\"scope\":\"" + form.get("scope")
                    + "\",\"expires_in\":3600,\"ext_expires_in\":3600,\"access_token\":\"access-token-"
                    + tokenForms.size() + "\"}");
        }

        private static Map<String, String> parseForm(String body) {
            Map<String, String> result = new HashMap<>();
            for (String parameter : body.split("&")) {
                String[] parts = parameter.split("=", 2);
                try {
                    result.put(URLDecoder.decode(parts[0], StandardCharsets.UTF_8.name()),
                        parts.length == 1 ? "" : URLDecoder.decode(parts[1], StandardCharsets.UTF_8.name()));
                } catch (UnsupportedEncodingException e) {
                    throw new IllegalStateException(e);
                }
            }
            return result;
        }

        private static HttpResponse response(HttpRequest request, String body) {
            return new MockHttpResponse(request, 200,
                new HttpHeaders().set(HttpHeaderName.CONTENT_TYPE, "application/json"),
                body.getBytes(StandardCharsets.UTF_8));
        }
    }
}
