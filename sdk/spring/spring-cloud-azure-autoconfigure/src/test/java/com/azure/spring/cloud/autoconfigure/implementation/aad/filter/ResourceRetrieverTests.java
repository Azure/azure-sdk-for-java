// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.spring.cloud.autoconfigure.implementation.aad.filter;

import com.azure.spring.cloud.autoconfigure.implementation.aad.configuration.AadAuthenticationFilterAutoConfiguration;
import com.azure.spring.cloud.autoconfigure.implementation.aad.security.jose.RestOperationsResourceRetriever;
import com.azure.spring.cloud.autoconfigure.implementation.context.AzureGlobalPropertiesAutoConfiguration;
import com.nimbusds.jose.util.ResourceRetriever;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.converter.autoconfigure.HttpMessageConvertersAutoConfiguration;
import org.springframework.boot.restclient.autoconfigure.RestClientAutoConfiguration;
import org.springframework.boot.restclient.autoconfigure.RestTemplateAutoConfiguration;
import org.springframework.boot.test.context.FilteredClassLoader;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.security.oauth2.server.resource.authentication.BearerTokenAuthenticationToken;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.net.URI;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class ResourceRetrieverTests {
    private final WebApplicationContextRunner contextRunner = new WebApplicationContextRunner()
        .withConfiguration(AutoConfigurations.of(
            AzureGlobalPropertiesAutoConfiguration.class,
            AadAuthenticationFilterAutoConfiguration.class,
            HttpMessageConvertersAutoConfiguration.class,
            RestTemplateAutoConfiguration.class))
        .withClassLoader(new FilteredClassLoader(BearerTokenAuthenticationToken.class))
        .withPropertyValues(
            "spring.cloud.azure.active-directory.enabled=true",
            "spring.cloud.azure.active-directory.credential.client-id=fake-client-id",
            "spring.cloud.azure.active-directory.credential.client-secret=fake-client-secret"
        );

    @Test
    void resourceRetrieverDefaultConfig() {
        this.contextRunner
            .withPropertyValues(
                "spring.cloud.azure.active-directory.enabled=true"
            )
            .run(context -> {
                assertThat(context).hasSingleBean(ResourceRetriever.class);
                final ResourceRetriever retriever = context.getBean(ResourceRetriever.class);
                assertThat(retriever).isInstanceOf(RestOperationsResourceRetriever.class);
            });
    }

    @Test
    void defaultResourceRetrieverUsesTheRestClientAndSendsJwkAcceptHeader() {
        URI uri = URI.create("https://example.test/keys");
        String jwks = "{\"keys\":[]}";
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo(uri)).andExpect(request -> assertThat(request.getHeaders().getAccept())
            .containsExactly(MediaType.APPLICATION_JSON, MediaType.parseMediaType("application/jwk-set+json")))
            .andRespond(withSuccess(jwks, MediaType.APPLICATION_JSON));
        ClientHttpRequestFactoryBuilder<ClientHttpRequestFactory> legacyFactoryBuilder =
            settings -> (requestUri, method) -> {
                throw new AssertionError("Default JWKS retrieval used the legacy HTTP client");
            };

        contextRunner.withConfiguration(AutoConfigurations.of(RestClientAutoConfiguration.class))
            .withBean(RestClient.Builder.class, () -> builder)
            .withBean(ClientHttpRequestFactoryBuilder.class, () -> legacyFactoryBuilder)
            .run(context -> {
                assertThat(context).hasNotFailed();
                assertThat(context.getBean(ResourceRetriever.class).retrieveResource(uri.toURL()).getContent())
                    .isEqualTo(jwks);
                server.verify();
            });
    }

    @Test
    void resourceRetrieverIsConfigurable() {
        this.contextRunner
            .withPropertyValues(
                "spring.cloud.azure.active-directory.enabled=true",
                "spring.cloud.azure.active-directory.jwt-connect-timeout=1234",
                "spring.cloud.azure.active-directory.jwt-read-timeout=1234",
                "spring.cloud.azure.active-directory.jwt-size-limit=123400")
            .run(context -> {
                assertThat(context).hasSingleBean(ResourceRetriever.class);
                final ResourceRetriever retriever = context.getBean(ResourceRetriever.class);
                assertThat(retriever).isInstanceOf(RestOperationsResourceRetriever.class);
            });
    }
}
