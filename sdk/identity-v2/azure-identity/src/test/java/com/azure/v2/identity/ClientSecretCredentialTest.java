// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.v2.identity;

import com.azure.v2.identity.exceptions.CredentialAuthenticationException;
import com.azure.v2.identity.implementation.client.ConfidentialClient;
import com.azure.v2.identity.util.TestUtils;
import com.azure.v2.core.credentials.TokenRequestContext;
import com.microsoft.aad.msal4j.MsalServiceException;
import io.clientcore.core.credentials.oauth.AccessToken;
import io.clientcore.core.http.client.HttpClient;
import io.clientcore.core.http.models.HttpHeaderName;
import io.clientcore.core.http.models.HttpHeaders;
import io.clientcore.core.http.models.HttpMethod;
import io.clientcore.core.http.models.HttpRequest;
import io.clientcore.core.http.models.Response;
import io.clientcore.core.models.binarydata.BinaryData;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.MockedConstruction;
import org.mockito.exceptions.misusing.InvalidUseOfMatchersException;

import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.when;

public class ClientSecretCredentialTest {

    private static final String TENANT_ID = "contoso.com";
    private static final String CLIENT_ID = UUID.randomUUID().toString();
    private static final String SCOPE = "https://management.azure.com/.default";

    @Test
    public void testValidSecrets() {
        // setup
        String secret = "secret";
        String token1 = "token1";
        String token2 = "token2";
        TokenRequestContext request1 = new TokenRequestContext().addScopes("https://management.azure.com");
        TokenRequestContext request2 = new TokenRequestContext().addScopes("https://vault.azure.net");
        OffsetDateTime expiresAt = OffsetDateTime.now(ZoneOffset.UTC).plusHours(1);

        // mock
        try (MockedConstruction<ConfidentialClient> identityClientMock
            = mockConstruction(ConfidentialClient.class, (identitySyncClient, context) -> {
                when(identitySyncClient.authenticateWithCache(any())).thenThrow(new IllegalStateException("Test"));
                when(identitySyncClient.authenticate(request1))
                    .thenReturn(TestUtils.getMockAccessToken(token1, expiresAt));
                when(identitySyncClient.authenticate(request2))
                    .thenReturn(TestUtils.getMockAccessToken(token2, expiresAt));
            })) {
            // test
            ClientSecretCredential credential = new ClientSecretCredentialBuilder().tenantId(TENANT_ID)
                .clientId(CLIENT_ID)
                .clientSecret(secret)
                .additionallyAllowedTenants("*")
                .build();

            AccessToken accessToken = credential.getToken(request1);
            Assertions.assertEquals(token1, accessToken.getToken());
            Assertions.assertTrue(expiresAt.getSecond() == accessToken.getExpiresAt().getSecond());

            accessToken = credential.getToken(request2);
            Assertions.assertEquals(token2, accessToken.getToken());
            Assertions.assertTrue(expiresAt.getSecond() == accessToken.getExpiresAt().getSecond());
            Assertions.assertNotNull(identityClientMock);
        }
    }

    @Test
    public void testValidSecretsCAE() {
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
        try (MockedConstruction<ConfidentialClient> identityClientMock
            = mockConstruction(ConfidentialClient.class, (identitySyncClient, context) -> {
                when(identitySyncClient.authenticateWithCache(any())).thenThrow(new IllegalStateException("Test"));
                when(identitySyncClient.authenticate(request1)).thenAnswer(invocation -> {
                    TokenRequestContext argument = (TokenRequestContext) invocation.getArguments()[0];
                    if (argument.getScopes().size() == 1 && argument.isCaeEnabled()) {
                        return TestUtils.getMockMsalToken(token1, expiresAt);
                    } else {
                        throw new InvalidUseOfMatchersException(
                            String.format("Argument %s does not match", (Object) argument));
                    }
                });
                when(identitySyncClient.authenticate(request2)).thenAnswer(invocation -> {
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

            AccessToken accessToken = credential.getToken(request1);
            Assertions.assertEquals(token1, accessToken.getToken());
            Assertions.assertTrue(expiresAt.getSecond() == accessToken.getExpiresAt().getSecond());

            accessToken = credential.getToken(request2);
            Assertions.assertEquals(token2, accessToken.getToken());
            Assertions.assertTrue(expiresAt.getSecond() == accessToken.getExpiresAt().getSecond());
            Assertions.assertNotNull(identityClientMock);
        }
    }

    @Test
    public void testInvalidSecrets() {
        // setup
        String secret = "secret";
        String badSecret = "badsecret";
        String token1 = "token1";
        TokenRequestContext request = new TokenRequestContext().addScopes("https://management.azure.com");

        try (MockedConstruction<ConfidentialClient> identityClientMock
            = mockConstruction(ConfidentialClient.class, (confidentialClient, context) -> {
                when(confidentialClient.authenticateWithCache(any())).thenThrow(new IllegalStateException("Test"));
                when(confidentialClient.authenticate(request))
                    .thenThrow(new MsalServiceException("bad secret", "BadSecret"));
            })) {
            // test
            ClientSecretCredential credential = new ClientSecretCredentialBuilder().tenantId(TENANT_ID)
                .clientId(CLIENT_ID)
                .clientSecret(badSecret)
                .additionallyAllowedTenants("*")
                .build();

            CredentialAuthenticationException ex
                = assertThrows(CredentialAuthenticationException.class, () -> credential.getToken(request));
            assertTrue(ex.getMessage().startsWith("bad secret"));

            Assertions.assertNotNull(identityClientMock);
        }
    }

    @Test
    public void testInvalidParameters() {
        // setup
        String secret = "secret";
        String token1 = "token1";
        TokenRequestContext request = new TokenRequestContext().addScopes("https://management.azure.com");
        OffsetDateTime expiresOn = OffsetDateTime.now(ZoneOffset.UTC).plusHours(1);

        // mock
        try (MockedConstruction<ConfidentialClient> identityClientMock
            = mockConstruction(ConfidentialClient.class, (identityClient, context) -> {
                when(identityClient.authenticateWithCache(any())).thenReturn(null);
                when(identityClient.authenticate(request)).thenReturn(TestUtils.getMockAccessToken(token1, expiresOn));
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
    public void refreshesCachedTokenForCaeClaims() {
        FakeEntraHttpClient http = new FakeEntraHttpClient();
        ClientSecretCredential credential = new ClientSecretCredentialBuilder().tenantId(TENANT_ID)
            .clientId(CLIENT_ID)
            .clientSecret("secret")
            .httpClient(http)
            .disableInstanceDiscovery()
            .build();
        TokenRequestContext request = new TokenRequestContext().addScopes(SCOPE).setCaeEnabled(true);
        assertEquals("access-token-1", credential.getToken(request).getToken());
        assertEquals("access-token-1", credential.getToken(request).getToken());
        assertEquals(1, http.tokenForms.size());

        TokenRequestContext claimsRequest = new TokenRequestContext().addScopes(SCOPE)
            .setCaeEnabled(true)
            .setClaims("{\"access_token\":{\"auth_time\":{\"essential\":true}}}");
        assertEquals("access-token-2", credential.getToken(claimsRequest).getToken());
        assertEquals(2, http.tokenForms.size());
        String claims = http.tokenForms.get(1).get("claims");
        assertNotNull(claims);
        assertTrue(claims.contains("auth_time"), claims);
        assertTrue(claims.contains("CP1"), claims);
    }

    private static final class FakeEntraHttpClient implements HttpClient {
        private final List<Map<String, String>> tokenForms = Collections.synchronizedList(new ArrayList<>());

        @Override
        public Response<BinaryData> send(HttpRequest request) {
            String authority = "https://" + request.getUri().getAuthority();
            String tenant = request.getUri().getPath().split("/")[1];
            if (request.getUri().getPath().contains(".well-known/openid-configuration")) {
                String endpoint = authority + "/" + tenant + "/oauth2/v2.0/";
                return response(request, "{\"token_endpoint\":\"" + endpoint + "token\"," + "\"issuer\":\"" + authority
                    + "/" + tenant + "/v2.0\"," + "\"authorization_endpoint\":\"" + endpoint + "authorize\"}");
            }
            assertTrue(request.getUri().getPath().endsWith("/token"), "Unexpected request: " + request.getUri());
            assertEquals(HttpMethod.POST, request.getHttpMethod());
            Map<String, String> form = parseForm(request.getBody().toString());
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

        private static Response<BinaryData> response(HttpRequest request, String body) {
            return new Response<>(request, 200, new HttpHeaders().set(HttpHeaderName.CONTENT_TYPE, "application/json"),
                BinaryData.fromString(body));
        }
    }
}
