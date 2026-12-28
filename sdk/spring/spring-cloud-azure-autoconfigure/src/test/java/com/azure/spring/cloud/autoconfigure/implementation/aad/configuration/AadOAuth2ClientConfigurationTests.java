// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.spring.cloud.autoconfigure.implementation.aad.configuration;

import com.azure.spring.cloud.autoconfigure.implementation.aad.jwk.TestJwks;
import com.azure.spring.cloud.autoconfigure.implementation.aad.configuration.properties.AadAuthenticationProperties;
import com.azure.spring.cloud.autoconfigure.implementation.aad.security.AadClientRegistrationRepository;
import com.azure.spring.cloud.autoconfigure.implementation.aad.security.OAuth2ClientAuthenticationJwkResolver;
import com.nimbusds.jose.jwk.JWK;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.util.Base64URL;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.restclient.RestClientCustomizer;
import org.springframework.boot.restclient.RestTemplateBuilder;
import org.springframework.boot.restclient.autoconfigure.RestClientBuilderConfigurer;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.mock.http.client.MockClientHttpResponse;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.oauth2.client.JwtBearerOAuth2AuthorizedClientProvider;
import org.springframework.security.oauth2.client.OAuth2AuthorizationContext;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.RefreshTokenOAuth2AuthorizedClientProvider;
import org.springframework.security.oauth2.client.endpoint.JwtBearerGrantRequest;
import org.springframework.security.oauth2.client.endpoint.OAuth2AccessTokenResponseClient;
import org.springframework.security.oauth2.client.endpoint.OAuth2AuthorizationCodeGrantRequest;
import org.springframework.security.oauth2.client.endpoint.RestClientJwtBearerTokenResponseClient;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizedClientRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.OAuth2AuthorizationException;
import org.springframework.security.oauth2.core.OAuth2RefreshToken;
import org.springframework.security.oauth2.core.endpoint.OAuth2AccessTokenResponse;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationExchange;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationResponse;
import org.springframework.security.oauth2.core.endpoint.OAuth2ParameterNames;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static com.azure.spring.cloud.autoconfigure.implementation.aad.RestTemplateTestUtil.assertRestTemplateWellConfigured;
import static com.azure.spring.cloud.autoconfigure.implementation.aad.RestTemplateTestUtil.assertTokenClientRequestFactories;
import static com.azure.spring.cloud.autoconfigure.implementation.aad.RestTemplateTestUtil.authorizationCodeTokenClient;
import static com.azure.spring.cloud.autoconfigure.implementation.aad.WebApplicationContextRunnerUtils.aadHttpAutoConfigurations;
import static com.azure.spring.cloud.autoconfigure.implementation.aad.configuration.RestTemplateProxyCustomizerTestConfiguration.FACTORY;
import static com.azure.spring.cloud.autoconfigure.implementation.aad.WebApplicationContextRunnerUtils.modernHttpWebApplicationContextRunner;
import static com.azure.spring.cloud.autoconfigure.implementation.aad.WebApplicationContextRunnerUtils.oauthClientAndResourceServerRunner;
import static com.azure.spring.cloud.autoconfigure.implementation.aad.WebApplicationContextRunnerUtils.resourceServerContextRunner;
import static com.azure.spring.cloud.autoconfigure.implementation.aad.WebApplicationContextRunnerUtils.resourceServerWithOboContextRunner;
import static com.azure.spring.cloud.autoconfigure.implementation.aad.WebApplicationContextRunnerUtils.webApplicationContextRunner;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class AadOAuth2ClientConfigurationTests {

    @Test
    void testWithoutAnyPropertiesSet() {
        new WebApplicationContextRunner()
            .withConfiguration(aadHttpAutoConfigurations())
            .withUserConfiguration(AadOAuth2ClientConfiguration.class)
            .run(context -> {
                assertThat(context).doesNotHaveBean(AadAuthenticationProperties.class);
                assertThat(context).doesNotHaveBean(ClientRegistrationRepository.class);
                assertThat(context).doesNotHaveBean(OAuth2AuthorizedClientRepository.class);
            });
    }

    @Test
    void testWithRequiredPropertiesSet() {
        oauthClientAndResourceServerRunner()
            .withPropertyValues(
                "spring.cloud.azure.active-directory.enabled=true",
                "spring.cloud.azure.active-directory.credential.client-id=fake-client-id",
                "spring.cloud.azure.active-directory.profile.tenant-id=fake-tenant-id"
            )
            .run(context -> {
                assertThat(context).hasSingleBean(AadAuthenticationProperties.class);
                assertThat(context).hasSingleBean(ClientRegistrationRepository.class);
                assertThat(context).hasSingleBean(OAuth2AuthorizedClientRepository.class);
            });
    }

    @Test
    void testWebApplication() {
        webApplicationContextRunner()
            .withPropertyValues(
                "spring.cloud.azure.active-directory.enabled=true"
            )
            .run(context -> {
                assertThat(context).hasSingleBean(AadAuthenticationProperties.class);
                assertThat(context).hasSingleBean(ClientRegistrationRepository.class);
                assertThat(context).hasSingleBean(OAuth2AuthorizedClientRepository.class);
            });
    }

    @Test
    void testResourceServer() {
        resourceServerContextRunner()
            .run(context -> assertThat(context).doesNotHaveBean(OAuth2AuthorizedClientRepository.class));
    }

    @Test
    void testResourceServerWithOboOnlyGraphClient() {
        resourceServerWithOboContextRunner()
            .withPropertyValues(
                "spring.cloud.azure.active-directory.enabled=true",
                "spring.cloud.azure.active-directory.authorization-clients.graph.scopes=https://graph.microsoft.com/User.Read")
            .run(context -> {
                final AadClientRegistrationRepository oboRepo = context.getBean(
                        AadClientRegistrationRepository.class);
                final OAuth2AuthorizedClientRepository aadOboRepo = context.getBean(
                        OAuth2AuthorizedClientRepository.class);

                ClientRegistration graph = oboRepo.findByRegistrationId("graph");
                Set<String> graphScopes = graph.getScopes();

                assertThat(aadOboRepo).isNotNull();
                assertThat(oboRepo).isExactlyInstanceOf(AadClientRegistrationRepository.class);
                assertThat(graph).isNotNull();
                assertThat(graphScopes).containsOnly("https://graph.microsoft.com/User.Read");
            });
    }

    @Test
    void testResourceServerWithOboInvalidGrantType1() {
        resourceServerWithOboContextRunner()
            .withPropertyValues(
                "spring.cloud.azure.active-directory.authorization-clients.graph.authorization-grant-type=authorization_code",
                "spring.cloud.azure.active-directory.enabled=true"
            )
            .run(context ->
                assertThrows(IllegalStateException.class, () -> context.getBean(AadAuthenticationProperties.class))
            );
    }

    @Test
    void testResourceServerWithOboInvalidGrantType2() {
        resourceServerWithOboContextRunner()
            .withPropertyValues(
                "spring.cloud.azure.active-directory.enabled=true",
                "spring.cloud.azure.active-directory.authorization-clients.graph.authorization-grant-type=on_behalf_of",
                "spring.cloud.azure.active-directory.authorization-clients.graph.authorization-grant-type = authorization_code"
            )
            .run(context ->
                assertThrows(IllegalStateException.class, () -> context.getBean(AadAuthenticationProperties.class))
            );
    }

    @Test
    void testResourceServerWithOboExistCustomAndGraphClient() {
        resourceServerWithOboContextRunner()
            .withPropertyValues(
                "spring.cloud.azure.active-directory.enabled=true",
                "spring.cloud.azure.active-directory.authorization-clients.graph.scopes=https://graph.microsoft.com/User.Read",
                "spring.cloud.azure.active-directory.authorization-clients.custom.scopes=api://52261059-e515-488e-84fd-a09a3f372814/File.Read"
            )
            .run(context -> {
                final AadClientRegistrationRepository oboRepo = context.getBean(
                        AadClientRegistrationRepository.class);
                final OAuth2AuthorizedClientRepository aadOboRepo = context.getBean(
                        OAuth2AuthorizedClientRepository.class);

                ClientRegistration graph = oboRepo.findByRegistrationId("graph");
                ClientRegistration custom = oboRepo.findByRegistrationId("custom");
                Set<String> graphScopes = graph.getScopes();
                Set<String> customScopes = custom.getScopes();

                assertThat(aadOboRepo).isNotNull();
                assertThat(oboRepo).isExactlyInstanceOf(AadClientRegistrationRepository.class);
                assertThat(graph).isNotNull();
                assertThat(customScopes).isNotNull();
                assertThat(graphScopes).containsOnly("https://graph.microsoft.com/User.Read");
                assertThat(customScopes).containsOnly("api://52261059-e515-488e-84fd-a09a3f372814/File.Read");
            });
    }

    @Test
    void defaultConverterInJwtBearerOAuth2AuthorizedClientProviderWhenNotUsingPrivateKeyJwtMethod() {
        resourceServerWithOboContextRunner()
            .withUserConfiguration(AadOAuth2ClientConfiguration.class)
            .withPropertyValues(
                "spring.cloud.azure.active-directory.enabled=true",
                "spring.cloud.azure.active-directory.authorization-clients.graph.scopes=https://graph.microsoft.com/User.Read",
                "spring.cloud.azure.active-directory.authorization-clients.graph.authorization-grant-type=on_behalf_of",
                "spring.cloud.azure.active-directory.authorization-clients.graph.scopes=api://52261059-e515-488e-84fd-a09a3f372814/File.Read"
            )
            .run(context -> {
                assertThat(context).doesNotHaveBean(OAuth2ClientAuthenticationJwkResolver.class);
                final JwtBearerOAuth2AuthorizedClientProvider jwtBearerProvider = context.getBean(
                        JwtBearerOAuth2AuthorizedClientProvider.class);
                final ClientRegistrationRepository clientRepository = context.getBean(
                        ClientRegistrationRepository.class);
                MultiValueMap<String, String> parameters = convertParameters(jwtBearerProvider, clientRepository);
                assertThat(parameters).containsEntry("requested_token_use", Arrays.asList("on_behalf_of"));
            });
    }

    @Test
    @SuppressWarnings("deprecation")
    void customConverterInJwtBearerOAuth2AuthorizedClientProviderWhenUsingPrivateKeyJwtMethod() {
        RSAKey rsaJwk = spy(TestJwks.DEFAULT_RSA_JWK);
        OAuth2ClientAuthenticationJwkResolver jwkResolver = spy(new TestOAuth2ClientAuthenticationJwkResolver(rsaJwk));
        given(jwkResolver.resolve(any())).willReturn(rsaJwk);
        given(rsaJwk.getX509CertThumbprint()).willReturn(new Base64URL("dGVzdA"));

        resourceServerWithOboContextRunner()
            .withBean(OAuth2ClientAuthenticationJwkResolver.class, () -> jwkResolver)
            .withUserConfiguration(AadOAuth2ClientConfiguration.class)
            .withPropertyValues(
                "spring.cloud.azure.active-directory.enabled=true",
                "spring.cloud.azure.active-directory.credential.client-certificate-path=/test/test.pfx",
                "spring.cloud.azure.active-directory.credential.client-certificate-password=test",
                "spring.cloud.azure.active-directory.authorization-clients.graph.scopes=https://graph.microsoft.com/User.Read",
                "spring.cloud.azure.active-directory.authorization-clients.graph.authorization-grant-type=urn:ietf:params:oauth:grant-type:jwt-bearer",
                "spring.cloud.azure.active-directory.authorization-clients.graph.scopes=api://52261059-e515-488e-84fd-a09a3f372814/File.Read",
                "spring.cloud.azure.active-directory.authorization-clients.graph.client-authentication-method=private_key_jwt"
            )
            .run(context -> {
                assertThat(context).hasSingleBean(OAuth2ClientAuthenticationJwkResolver.class);
                final JwtBearerOAuth2AuthorizedClientProvider jwtBearerProvider = context.getBean(
                        JwtBearerOAuth2AuthorizedClientProvider.class);
                final ClientRegistrationRepository clientRepository = context.getBean(
                        ClientRegistrationRepository.class);

                MultiValueMap<String, String> parameters = convertParameters(jwtBearerProvider, clientRepository);
                assertThat(parameters).containsEntry("requested_token_use", Arrays.asList("on_behalf_of"));
                assertThat(parameters).containsKey(OAuth2ParameterNames.CLIENT_ASSERTION_TYPE);
                verify(jwkResolver).resolve(clientRepository.findByRegistrationId("graph"));
            });
    }

    @ParameterizedTest(name = "Boot RestTemplateBuilder present: {0}")
    @ValueSource(booleans = {false, true})
    @SuppressWarnings("removal")
    void tokenClientsUseModernTransportWithOrWithoutBootRestTemplateBuilder(boolean withLegacyHttpBeans) {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        ClientHttpRequestFactory factory = (ClientHttpRequestFactory) ReflectionTestUtils.getField(builder, "requestFactory");
        String tokenUri = "https://example.test/token";
        String authorizationUri = "https://example.test/authorize";
        String redirectUri = "https://app.example.test/login/oauth2/code/graph";
        ClientRegistration registration = ClientRegistration.withRegistrationId("graph").clientId("test-client")
            .clientSecret("test-secret").authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
            .authorizationUri(authorizationUri).tokenUri(tokenUri).redirectUri(redirectUri).scope("User.Read").build();
        OAuth2AuthorizationRequest request = OAuth2AuthorizationRequest.authorizationCode()
            .authorizationUri(authorizationUri).clientId(registration.getClientId()).redirectUri(redirectUri).build();
        OAuth2AuthorizationResponse authorization = OAuth2AuthorizationResponse.success("test-code").redirectUri(redirectUri).build();
        OAuth2AuthorizationCodeGrantRequest grant = new OAuth2AuthorizationCodeGrantRequest(registration,
            new OAuth2AuthorizationExchange(request, authorization));
        server.expect(requestTo(tokenUri))
            .andExpect(header("X-Token-Transport", "modern"))
            .andExpect(content().formDataContains(Map.of(
                "grant_type", "authorization_code", "code", "test-code", "scope", "User.Read")))
            .andRespond(withSuccess("{\"access_token\":\"test-token\",\"token_type\":\"Bearer\"}", MediaType.APPLICATION_JSON));
        server.expect(requestTo(tokenUri))
            .andRespond(withStatus(HttpStatus.BAD_REQUEST).contentType(MediaType.APPLICATION_JSON)
                .body("{\"error\":\"invalid_grant\"}"));

        WebApplicationContextRunner runner = withLegacyHttpBeans
            ? webApplicationContextRunner() : modernHttpWebApplicationContextRunner();
        AtomicInteger successHandlerCalls = new AtomicInteger();
        runner.withBean(RestClientCustomizer.class, () -> b -> b.requestFactory(factory)
                .defaultHeader("X-Token-Transport", "modern")
                .defaultStatusHandler(HttpStatusCode::is2xxSuccessful,
                    (httpRequest, httpResponse) -> successHandlerCalls.incrementAndGet())
                .defaultStatusHandler(HttpStatusCode::is4xxClientError, (httpRequest, httpResponse) -> {
                    throw new IllegalStateException("Generic 4xx handler intercepted the OAuth2 error");
                }))
            .run(context -> {
                assertThat(context).hasNotFailed();
                if (withLegacyHttpBeans) {
                    assertThat(context).hasSingleBean(RestTemplateBuilder.class);
                } else {
                    assertThat(context).doesNotHaveBean(RestTemplateBuilder.class);
                }
                assertTokenClientRequestFactories(context, factory);
                var client = authorizationCodeTokenClient(context);
                OAuth2AccessTokenResponse response = client.getTokenResponse(grant);
                assertThat(response).isNotNull();
                assertThat(response.getAccessToken().getTokenValue()).isEqualTo("test-token");
                assertThat(successHandlerCalls.get()).isEqualTo(1);

                OAuth2AuthorizationException error = assertThrows(OAuth2AuthorizationException.class,
                    () -> client.getTokenResponse(grant));
                assertThat(error.getError().getErrorCode()).isEqualTo("invalid_grant");
                server.verify();
            });
    }

    @Test
    void refreshTokenClientPreservesOAuthErrorsWhenConfigurerReplacesBuilder() {
        RestClient.Builder replacement = RestClient.builder()
            .defaultStatusHandler(HttpStatusCode::is4xxClientError, (request, response) -> {
                throw new HttpClientErrorException(response.getStatusCode());
            })
            .requestInterceptor((request, body, execution) -> {
                request.getHeaders().add("X-Token-Transport", "replacement");
                return execution.execute(request, body);
            });
        MockRestServiceServer server = MockRestServiceServer.bindTo(replacement).build();
        String tokenUri = "https://example.test/token";
        ClientRegistration registration = ClientRegistration.withRegistrationId("graph").clientId("test-client")
            .clientSecret("test-secret").authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
            .authorizationUri("https://example.test/authorize").tokenUri(tokenUri)
            .redirectUri("https://app.example.test/login/oauth2/code/graph").build();
        Instant issuedAt = Instant.now().minusSeconds(120);
        OAuth2AccessToken expiredToken
            = new OAuth2AccessToken(OAuth2AccessToken.TokenType.BEARER, "expired", issuedAt, issuedAt.plusSeconds(60));
        OAuth2AuthorizedClient expiredClient = new OAuth2AuthorizedClient(registration, "test-user", expiredToken,
            new OAuth2RefreshToken("test-refresh-token", issuedAt));
        OAuth2AuthorizationContext authorization = OAuth2AuthorizationContext.withAuthorizedClient(expiredClient)
            .principal(new TestingAuthenticationToken("test-user", null)).build();
        MockClientHttpResponse invalidGrant = spy(new MockClientHttpResponse(
            "{\"error\":\"invalid_grant\"}".getBytes(StandardCharsets.UTF_8), HttpStatus.BAD_REQUEST));
        invalidGrant.getHeaders().setContentType(MediaType.APPLICATION_JSON);

        server.expect(requestTo(tokenUri)).andExpect(header("X-Token-Transport", "replacement"))
            .andExpect(content().formDataContains(Map.of("grant_type", "refresh_token", "refresh_token", "test-refresh-token")))
            .andRespond(withSuccess("{\"access_token\":\"refreshed\",\"token_type\":\"Bearer\"}", MediaType.APPLICATION_JSON));
        server.expect(requestTo(tokenUri)).andExpect(header("X-Token-Transport", "replacement"))
            .andRespond(request -> invalidGrant);
        server.expect(requestTo(tokenUri)).andRespond(withStatus(HttpStatus.BAD_REQUEST)
            .contentType(MediaType.APPLICATION_JSON).body("{\"error\":\"invalid_grant\"}"));

        modernHttpWebApplicationContextRunner()
            .withBean(RestClientBuilderConfigurer.class, () -> new RestClientBuilderConfigurer() {
                @Override
                public RestClient.Builder configure(RestClient.Builder builder) {
                    return replacement;
                }
            })
            .run(context -> {
                var provider = context.getBean(RefreshTokenOAuth2AuthorizedClientProvider.class);
                assertThat(provider.authorize(authorization).getAccessToken().getTokenValue()).isEqualTo("refreshed");
                OAuth2AuthorizationException error = assertThrows(OAuth2AuthorizationException.class,
                    () -> provider.authorize(authorization));
                assertThat(error.getError().getErrorCode()).isEqualTo("invalid_grant");
                verify(invalidGrant).close();
                assertThrows(HttpClientErrorException.class,
                    () -> replacement.build().post().uri(tokenUri).retrieve().toBodilessEntity());
                server.verify();
            });
    }

    @Test
    @SuppressWarnings("removal")
    void tokenClientsRetainAnExplicitRestTemplateBuilder() {
        webApplicationContextRunner()
            .withBean(RestTemplateBuilder.class, () -> new RestTemplateBuilder().requestFactory(() -> FACTORY))
            .run(context -> {
                assertThat(context).hasNotFailed();
                assertRestTemplateWellConfigured(context);
            });
    }

    @Test
    void restTemplateWellConfiguredWhenNotUsingPrivateKeyJwtMethod() {
        webApplicationContextRunner()
            .withUserConfiguration(AadOAuth2ClientConfiguration.class, RestTemplateProxyCustomizerTestConfiguration.class)
            .run(context -> {
                assertThat(context).doesNotHaveBean(OAuth2ClientAuthenticationJwkResolver.class);
                assertRestTemplateWellConfigured(context);
            });
    }

    @Test
    void restTemplateWellConfiguredWhenUsingPrivateKeyJwtMethod() {
        webApplicationContextRunner()
            .withPropertyValues(
                "spring.cloud.azure.active-directory.enabled=true",
                "spring.cloud.azure.active-directory.credential.client-certificate-path=/test/test.pfx",
                "spring.cloud.azure.active-directory.credential.client-certificate-password=test",
                "spring.cloud.azure.active-directory.authorization-clients.graph.client-authentication-method=private_key_jwt",
                "spring.cloud.azure.active-directory.authorization-clients.graph.scopes=https://graph.microsoft.com/User.Read",
                "spring.cloud.azure.active-directory.authorization-clients.graph.scopes=api://52261059-e515-488e-84fd-a09a3f372814/File.Read"
            )
            .withUserConfiguration(AadOAuth2ClientConfiguration.class, RestTemplateProxyCustomizerTestConfiguration.class)
            .run(context -> {
                assertThat(context).hasSingleBean(OAuth2ClientAuthenticationJwkResolver.class);
                assertRestTemplateWellConfigured(context);
            });
    }

    @SuppressWarnings({"unchecked"})
    private MultiValueMap<String, String> convertParameters(JwtBearerOAuth2AuthorizedClientProvider jwtBearerProvider,
                                                            ClientRegistrationRepository clientRepository) {
        OAuth2AccessTokenResponseClient<JwtBearerGrantRequest> client =
            (OAuth2AccessTokenResponseClient<JwtBearerGrantRequest>) ReflectionTestUtils.getField(jwtBearerProvider, "accessTokenResponseClient");
        assertThat(client.getClass().getSimpleName()).isEqualTo(RestClientJwtBearerTokenResponseClient.class.getSimpleName());

        Converter<JwtBearerGrantRequest, MultiValueMap<String, String>> parametersConverter =
            (Converter<JwtBearerGrantRequest, MultiValueMap<String, String>>) ReflectionTestUtils.getField(client, "parametersConverter");
        JwtBearerGrantRequest request = new JwtBearerGrantRequest(clientRepository.findByRegistrationId("graph"), mock(Jwt.class));
        return parametersConverter.convert(request);
    }

    static class TestOAuth2ClientAuthenticationJwkResolver implements OAuth2ClientAuthenticationJwkResolver {

        private final JWK jwk;

        TestOAuth2ClientAuthenticationJwkResolver(JWK jwk) {
            this.jwk = jwk;
        }

        @Override
        public JWK resolve(ClientRegistration clientRegistration) {
            return this.jwk;
        }
    }
}
