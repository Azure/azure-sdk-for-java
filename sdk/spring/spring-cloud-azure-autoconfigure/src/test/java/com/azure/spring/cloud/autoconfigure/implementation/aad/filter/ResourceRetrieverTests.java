// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.spring.cloud.autoconfigure.implementation.aad.filter;

import com.azure.spring.cloud.autoconfigure.implementation.aad.configuration.AadAuthenticationFilterAutoConfiguration;
import com.azure.spring.cloud.autoconfigure.implementation.aad.security.jose.RestClientResourceRetriever;
import com.azure.spring.cloud.autoconfigure.implementation.aad.security.jose.RestOperationsResourceRetriever;
import com.azure.spring.cloud.autoconfigure.implementation.aad.utils.AadRestClientBuilderResolver;
import com.azure.spring.cloud.autoconfigure.implementation.context.AzureGlobalPropertiesAutoConfiguration;
import com.nimbusds.jose.util.ResourceRetriever;
import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationHandler;
import io.micrometer.observation.ObservationRegistry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.HttpClientSettings;
import org.springframework.boot.restclient.RestClientCustomizer;
import org.springframework.boot.restclient.RestTemplateBuilder;
import org.springframework.boot.restclient.RestTemplateCustomizer;
import org.springframework.boot.restclient.autoconfigure.RestClientBuilderConfigurer;
import org.springframework.boot.restclient.autoconfigure.RestClientObservationAutoConfiguration;
import org.springframework.boot.restclient.autoconfigure.RestTemplateObservationAutoConfiguration;
import org.springframework.boot.ssl.SslBundle;
import org.springframework.boot.test.context.FilteredClassLoader;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.observation.ClientRequestObservationContext;
import org.springframework.security.oauth2.server.resource.authentication.BearerTokenAuthenticationToken;
import org.springframework.test.web.client.ExpectedCount;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.UnaryOperator;

import static com.azure.spring.cloud.autoconfigure.implementation.aad.WebApplicationContextRunnerUtils.aadHttpAutoConfigurations;
import static com.azure.spring.cloud.autoconfigure.implementation.aad.WebApplicationContextRunnerUtils.aadModernHttpAutoConfigurations;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class ResourceRetrieverTests {
    private final WebApplicationContextRunner contextRunner = aadContextRunner(aadHttpAutoConfigurations());

    private static WebApplicationContextRunner aadContextRunner(AutoConfigurations http) {
        return new WebApplicationContextRunner()
            .withConfiguration(http)
            .withConfiguration(AutoConfigurations.of(
                AzureGlobalPropertiesAutoConfiguration.class, AadAuthenticationFilterAutoConfiguration.class))
            .withClassLoader(new FilteredClassLoader(BearerTokenAuthenticationToken.class))
            .withPropertyValues(
                "spring.cloud.azure.active-directory.enabled=true",
                "spring.cloud.azure.active-directory.credential.client-id=fake-client-id",
                "spring.cloud.azure.active-directory.credential.client-secret=fake-client-secret");
    }

    @Test
    void resourceRetrieverDefaultConfig() {
        this.contextRunner
            .withPropertyValues(
                "spring.cloud.azure.active-directory.enabled=true"
            )
            .run(context -> {
                assertThat(context).hasSingleBean(ResourceRetriever.class);
                final ResourceRetriever retriever = context.getBean(ResourceRetriever.class);
                assertThat(retriever).isInstanceOf(RestClientResourceRetriever.class);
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

        ClientHttpRequestFactory factory = (ClientHttpRequestFactory) ReflectionTestUtils.getField(builder, "requestFactory");
        aadContextRunner(aadModernHttpAutoConfigurations())
            .withBean(RestClient.Builder.class, () -> RestClient.builder().requestInterceptor(
                (request, body, execution) -> {
                    throw new AssertionError("SCA used the application's unrelated RestClient.Builder");
                }))
            .withBean(ClientHttpRequestFactoryBuilder.class, () -> legacyFactoryBuilder)
            .withBean(RestClientCustomizer.class, () -> client -> client.requestFactory(factory))
            .run(context -> {
                assertThat(context).hasNotFailed();
                assertThat(context).hasSingleBean(RestClient.Builder.class);
                assertThat(context.getBean(ResourceRetriever.class).retrieveResource(uri.toURL()).getContent())
                    .isEqualTo(jwks);
                server.verify();
            });
    }

    @Test
    @SuppressWarnings("removal")
    void postProcessedBootBuilderKeepsItsLegacyRequestFactory() {
        URI uri = URI.create("https://example.test/keys");
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        ClientHttpRequestFactory factory = (ClientHttpRequestFactory) ReflectionTestUtils.getField(builder, "requestFactory");
        server.expect(requestTo(uri)).andRespond(withSuccess("{\"keys\":[]}", MediaType.APPLICATION_JSON));

        contextRunner
            .withBean(BeanPostProcessor.class,
                () -> customizeLegacyBuilder(legacyBuilder -> legacyBuilder.requestFactory(() -> factory)))
            .run(context -> {
                ResourceRetriever retriever = context.getBean(ResourceRetriever.class);
                assertThat(retriever).as("transport for the post-processed Boot builder")
                    .isInstanceOf(RestOperationsResourceRetriever.class);
                assertThat(retriever.retrieveResource(uri.toURL()).getContent()).isEqualTo("{\"keys\":[]}");
                assertThat(AadRestClientBuilderResolver.resolveWithTimeouts(context, context.getBean(RestTemplateBuilder.class),
                    Duration.ofSeconds(2), Duration.ofSeconds(3))).isEmpty();
                server.verify();
            });
    }

    @Test
    @SuppressWarnings("removal")
    void postProcessedBootBuilderKeepsItsLegacyInterceptors() {
        URI uri = URI.create("https://example.test/keys");
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        ClientHttpRequestFactory factory = (ClientHttpRequestFactory) ReflectionTestUtils.getField(builder, "requestFactory");
        server.expect(requestTo(uri)).andExpect(header("X-Legacy-Interceptor", "applied"))
            .andRespond(withSuccess("{\"keys\":[]}", MediaType.APPLICATION_JSON));
        ClientHttpRequestFactoryBuilder<ClientHttpRequestFactory> factoryBuilder = settings -> factory;

        contextRunner.withBean(ClientHttpRequestFactoryBuilder.class, () -> factoryBuilder)
            .withBean(BeanPostProcessor.class, () -> customizeLegacyBuilder(legacyBuilder ->
                legacyBuilder.additionalInterceptors((request, body, execution) -> {
                    request.getHeaders().set("X-Legacy-Interceptor", "applied");
                    return execution.execute(request, body);
                })))
            .run(context -> {
                ResourceRetriever retriever = context.getBean(ResourceRetriever.class);
                assertThat(retriever.retrieveResource(uri.toURL()).getContent()).isEqualTo("{\"keys\":[]}");
                assertThat(retriever).isInstanceOf(RestOperationsResourceRetriever.class);
                assertThat(AadRestClientBuilderResolver.resolveWithTimeouts(context, context.getBean(RestTemplateBuilder.class),
                    Duration.ofSeconds(2), Duration.ofSeconds(3))).isEmpty();
                server.verify();
            });
    }

    @Test
    @SuppressWarnings("removal")
    void postProcessedBootBuilderKeepsItsLegacySslBundle() {
        URI uri = URI.create("https://example.test/keys");
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        ClientHttpRequestFactory factory = (ClientHttpRequestFactory) ReflectionTestUtils.getField(builder, "requestFactory");
        server.expect(requestTo(uri)).andRespond(withSuccess("{\"keys\":[]}", MediaType.APPLICATION_JSON));
        SslBundle globalBundle = mock(SslBundle.class);
        SslBundle legacyBundle = mock(SslBundle.class);
        AtomicInteger factoryBuilds = new AtomicInteger();
        AtomicReference<SslBundle> requestBundle = new AtomicReference<>();
        ClientHttpRequestFactoryBuilder<ClientHttpRequestFactory> factoryBuilder = settings -> {
            factoryBuilds.incrementAndGet();
            return (requestUri, method) -> {
                requestBundle.set(settings.sslBundle());
                return factory.createRequest(requestUri, method);
            };
        };

        contextRunner.withBean(HttpClientSettings.class, () -> HttpClientSettings.defaults().withSslBundle(globalBundle))
            .withBean(ClientHttpRequestFactoryBuilder.class, () -> factoryBuilder)
            .withBean(BeanPostProcessor.class, () -> customizeLegacyBuilder(legacyBuilder ->
                legacyBuilder.sslBundle(legacyBundle)))
            .run(context -> {
                ResourceRetriever retriever = context.getBean(ResourceRetriever.class);
                assertThat(retriever.retrieveResource(uri.toURL()).getContent()).isEqualTo("{\"keys\":[]}");
                assertThat(requestBundle.get()).as("SSL bundle of the JWKS request").isSameAs(legacyBundle);
                int builds = factoryBuilds.get();
                assertThat(AadRestClientBuilderResolver.resolveWithTimeouts(context, context.getBean(RestTemplateBuilder.class),
                    Duration.ofSeconds(2), Duration.ofSeconds(3))).isEmpty();
                assertThat(factoryBuilds.get()).as("factory builds during transport selection").isEqualTo(builds);
                server.verify();
            });
    }

    @SuppressWarnings("removal")
    private static BeanPostProcessor customizeLegacyBuilder(UnaryOperator<RestTemplateBuilder> customize) {
        return new BeanPostProcessor() {
            @Override
            public Object postProcessAfterInitialization(Object bean, String beanName) {
                return bean instanceof RestTemplateBuilder legacyBuilder ? customize.apply(legacyBuilder) : bean;
            }
        };
    }

    @Test
    @SuppressWarnings("removal")
    void childJwksRequestsUseVisibleModernCustomizersWithInheritedBootBuilders() {
        URI uri = URI.create("https://example.test/keys");
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        ClientHttpRequestFactory factory = (ClientHttpRequestFactory) ReflectionTestUtils.getField(builder, "requestFactory");
        server.expect(ExpectedCount.twice(), requestTo(uri)).andExpect(header("X-Parent-Customizer", "parent"))
            .andExpect(request -> assertThat(request.getHeaders().get("X-Transport")).containsExactly("child"))
            .andRespond(withSuccess("{\"keys\":[]}", MediaType.APPLICATION_JSON));

        new ApplicationContextRunner().withConfiguration(aadHttpAutoConfigurations())
            .withBean("parentCustomizer", RestClientCustomizer.class,
                () -> client -> client.defaultHeader("X-Parent-Customizer", "parent"))
            .withBean("transportCustomizer", RestClientCustomizer.class,
                () -> client -> client.defaultHeader("X-Transport", "shadowed"))
            .run(parent -> aadContextRunner(aadModernHttpAutoConfigurations()).withParent(parent)
                .withBean(ClientHttpRequestFactoryBuilder.class, ClientHttpRequestFactoryBuilder::simple)
                .withBean("transportCustomizer", RestClientCustomizer.class,
                    () -> client -> client.requestFactory(factory).defaultHeader("X-Transport", "child"))
                .run(context -> {
                    assertThat(context.getBean(RestClientBuilderConfigurer.class))
                        .isSameAs(parent.getBean(RestClientBuilderConfigurer.class));
                    RestTemplateBuilder legacyBuilder = context.getBean(RestTemplateBuilder.class);
                    assertThat(legacyBuilder).isSameAs(parent.getBean(RestTemplateBuilder.class));
                    ResourceRetriever retriever = context.getBean(ResourceRetriever.class);
                    assertThat(retriever).as("modern transport with inherited Boot defaults")
                        .isInstanceOf(RestClientResourceRetriever.class);
                    assertThat(retriever.retrieveResource(uri.toURL()).getContent()).isEqualTo("{\"keys\":[]}");

                    RestClient jwtClient = AadRestClientBuilderResolver.resolveWithTimeouts(context, legacyBuilder,
                        Duration.ofSeconds(2), Duration.ofSeconds(3)).orElseThrow();
                    assertThat(new RestClientResourceRetriever(jwtClient).retrieveResource(uri.toURL()).getContent())
                        .isEqualTo("{\"keys\":[]}");
                    server.verify();
                }));
    }

    @Test
    @SuppressWarnings("removal")
    void childKeepsTheLegacyCustomizationAlreadyAppliedToTheInheritedBuilder() {
        URI uri = URI.create("https://example.test/keys");
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        ClientHttpRequestFactory factory = (ClientHttpRequestFactory) ReflectionTestUtils.getField(builder, "requestFactory");
        server.expect(requestTo(uri)).andRespond(withSuccess("{\"keys\":[]}", MediaType.APPLICATION_JSON));

        new ApplicationContextRunner().withConfiguration(aadHttpAutoConfigurations())
            .withBean("legacyCustomizer", RestTemplateCustomizer.class,
                () -> template -> template.setRequestFactory(factory))
            .run(parent -> aadContextRunner(aadModernHttpAutoConfigurations()).withParent(parent)
                .withBean("legacyCustomizer", String.class, () -> "shadowed")
                .run(context -> {
                    ResourceRetriever retriever = context.getBean(ResourceRetriever.class);
                    assertThat(retriever).isInstanceOf(RestOperationsResourceRetriever.class);
                    assertThat(retriever.retrieveResource(uri.toURL()).getContent()).isEqualTo("{\"keys\":[]}");
                    server.verify();
                }));
    }

    @Test
    @SuppressWarnings("removal")
    void jwksRequestUsesTheCustomConfigurerAndKeepsJwtTimeouts() {
        URI uri = URI.create("https://example.test/keys");
        Duration connectTimeout = Duration.ofSeconds(2);
        Duration readTimeout = Duration.ofSeconds(3);
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        ClientHttpRequestFactory factory = (ClientHttpRequestFactory) ReflectionTestUtils.getField(builder, "requestFactory");
        server.expect(requestTo(uri)).andExpect(header("X-Custom-Configurer", "jwks"))
            .andRespond(withSuccess("{\"keys\":[]}", MediaType.APPLICATION_JSON));
        ClientHttpRequestFactoryBuilder<ClientHttpRequestFactory> factoryBuilder = settings -> (requestUri, method) -> {
            assertThat(settings.connectTimeout()).isEqualTo(connectTimeout);
            assertThat(settings.readTimeout()).isEqualTo(readTimeout);
            return factory.createRequest(requestUri, method);
        };

        contextRunner
            .withBean(ClientHttpRequestFactoryBuilder.class, () -> factoryBuilder)
            .withBean(RestClientBuilderConfigurer.class, () -> new RestClientBuilderConfigurer() {
                @Override
                public RestClient.Builder configure(RestClient.Builder client) {
                    return client.requestInterceptor((request, body, execution) -> {
                        request.getHeaders().set("X-Custom-Configurer", "jwks");
                        return execution.execute(request, body);
                    });
                }
            })
            .run(context -> {
                RestClient client = AadRestClientBuilderResolver.resolveWithTimeouts(context,
                    context.getBean(RestTemplateBuilder.class), connectTimeout, readTimeout).orElseThrow();
                ResourceRetriever retriever = new RestClientResourceRetriever(client);
                assertThat(retriever.retrieveResource(uri.toURL()).getContent()).isEqualTo("{\"keys\":[]}");
                server.verify();
            });
    }

    @ParameterizedTest(name = "delegating configurer: {0}, explicit factory: {1}")
    @CsvSource({ "false,false", "false,true", "true,false", "true,true" })
    @SuppressWarnings("removal")
    void jwtTimeoutsAreLocalDefaultsAndCustomizersRunOnce(boolean delegatingConfigurer, boolean explicitFactory) {
        URI uri = URI.create("https://example.test/keys");
        Duration connectTimeout = Duration.ofSeconds(2);
        Duration readTimeout = Duration.ofSeconds(3);
        HttpClientSettings globalSettings = HttpClientSettings.defaults().withSslBundle(mock(SslBundle.class))
            .withTimeouts(Duration.ofSeconds(11), Duration.ofSeconds(13));
        AtomicInteger interceptorInvocations = new AtomicInteger();
        AtomicReference<HttpClientSettings> requestSettings = new AtomicReference<>();
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        ClientHttpRequestFactory factory = (ClientHttpRequestFactory) ReflectionTestUtils.getField(builder, "requestFactory");
        server.expect(ExpectedCount.twice(), requestTo(uri)).andExpect(header("X-App-Customizer", "applied"))
            .andExpect(request -> assertThat(request.getHeaders().getFirst("X-Delegating-Configurer"))
                .isEqualTo(delegatingConfigurer ? "applied" : null))
            .andRespond(withSuccess("{\"keys\":[]}", MediaType.APPLICATION_JSON));
        ClientHttpRequestFactoryBuilder<ClientHttpRequestFactory> factoryBuilder = settings -> (requestUri, method) -> {
            requestSettings.set(settings);
            return factory.createRequest(requestUri, method);
        };

        WebApplicationContextRunner runner = contextRunner
            .withBean(HttpClientSettings.class, () -> globalSettings)
            .withBean(ClientHttpRequestFactoryBuilder.class, () -> factoryBuilder)
            .withBean(RestClientCustomizer.class, () -> client -> {
                if (explicitFactory) {
                    client.requestFactory(factory);
                }
                client.defaultHeader("X-App-Customizer", "applied")
                    .requestInterceptor((request, body, execution) -> {
                        interceptorInvocations.incrementAndGet();
                        return execution.execute(request, body);
                    });
            });
        if (delegatingConfigurer) {
            runner = runner.withBean(BeanPostProcessor.class, () -> new BeanPostProcessor() {
                @Override
                public Object postProcessAfterInitialization(Object bean, String beanName) {
                    if (bean instanceof RestClientBuilderConfigurer delegate) {
                        return new RestClientBuilderConfigurer() {
                            @Override
                            public RestClient.Builder configure(RestClient.Builder client) {
                                return delegate.configure(client).defaultHeader("X-Delegating-Configurer", "applied");
                            }
                        };
                    }
                    return bean;
                }
            });
        }
        runner.run(context -> {
            RestTemplateBuilder legacyBuilder = context.getBean(RestTemplateBuilder.class);
            RestClient client = AadRestClientBuilderResolver.resolveWithTimeouts(
                context, legacyBuilder, connectTimeout, readTimeout).orElseThrow();
            ResourceRetriever retriever = new RestClientResourceRetriever(client);
            assertThat(retriever.retrieveResource(uri.toURL()).getContent()).isEqualTo("{\"keys\":[]}");
            HttpClientSettings jwtSettings = delegatingConfigurer
                ? globalSettings : globalSettings.withTimeouts(connectTimeout, readTimeout);
            assertThat(requestSettings.getAndSet(null)).as("effective JWT request settings")
                .isEqualTo(explicitFactory ? null : jwtSettings);
            assertThat(interceptorInvocations.get()).as("interceptor executions per JWKS request").isEqualTo(1);

            RestClient regularClient = context.getBean(RestClient.Builder.class).build();
            assertThat(regularClient.get().uri(uri).retrieve().body(String.class)).isEqualTo("{\"keys\":[]}");
            assertThat(requestSettings.get()).as("effective settings for an application client")
                .isEqualTo(explicitFactory ? null : globalSettings);
            assertThat(interceptorInvocations.get()).isEqualTo(2);
            server.verify();
        });
    }

    @Test
    @SuppressWarnings("removal")
    void bootObservationKeepsTheModernTransportAndRecordsTheRequest() {
        URI uri = URI.create("https://example.test/keys");
        AtomicInteger observations = new AtomicInteger();
        ObservationRegistry registry = ObservationRegistry.create();
        registry.observationConfig().observationHandler(new ObservationHandler<ClientRequestObservationContext>() {
            @Override
            public boolean supportsContext(Observation.Context context) {
                return context instanceof ClientRequestObservationContext;
            }

            @Override
            public void onStop(ClientRequestObservationContext context) {
                observations.incrementAndGet();
            }
        });
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        ClientHttpRequestFactory factory = (ClientHttpRequestFactory) ReflectionTestUtils.getField(builder, "requestFactory");
        server.expect(requestTo(uri)).andRespond(withSuccess("{\"keys\":[]}", MediaType.APPLICATION_JSON));

        contextRunner.withConfiguration(AutoConfigurations.of(RestTemplateObservationAutoConfiguration.class,
                RestClientObservationAutoConfiguration.class))
            .withBean(ObservationRegistry.class, () -> registry)
            .withBean(RestClientCustomizer.class, () -> client -> client.requestFactory(factory))
            .run(context -> {
                assertThat(context).hasNotFailed().hasBean("observationRestTemplateCustomizer")
                    .hasBean("observationRestClientCustomizer");
                ResourceRetriever retriever = context.getBean(ResourceRetriever.class);
                assertThat(retriever).isInstanceOf(RestClientResourceRetriever.class);
                retriever.retrieveResource(uri.toURL());
                server.verify();
                assertThat(observations.get()).isEqualTo(1);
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
                assertThat(retriever).isInstanceOf(RestClientResourceRetriever.class);
            });
    }
}
