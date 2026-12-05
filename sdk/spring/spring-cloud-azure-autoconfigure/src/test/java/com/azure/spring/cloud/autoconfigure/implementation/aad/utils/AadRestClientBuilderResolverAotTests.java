// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.spring.cloud.autoconfigure.implementation.aad.utils;

import io.micrometer.observation.ObservationRegistry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Isolated;
import org.springframework.aot.test.generate.TestGenerationContext;
import org.springframework.beans.factory.annotation.AnnotatedBeanDefinition;
import org.springframework.beans.factory.support.RootBeanDefinition;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.restclient.RestClientCustomizer;
import org.springframework.boot.restclient.RestTemplateBuilder;
import org.springframework.boot.restclient.autoconfigure.RestClientAutoConfiguration;
import org.springframework.boot.restclient.autoconfigure.RestClientObservationAutoConfiguration;
import org.springframework.boot.restclient.autoconfigure.RestTemplateAutoConfiguration;
import org.springframework.boot.restclient.autoconfigure.RestTemplateObservationAutoConfiguration;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.aot.ApplicationContextAotGenerator;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.core.test.tools.CompileWithForkedClassLoader;
import org.springframework.core.test.tools.TestCompiler;
import org.springframework.http.MediaType;
import org.springframework.javapoet.ClassName;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@Isolated("AOT compilation uses a forked class loader")
@SuppressWarnings("removal")
class AadRestClientBuilderResolverAotTests {

    @Test
    @CompileWithForkedClassLoader
    void generatedBootFactoriesKeepTheModernTransportAndItsCustomization() {
        runWithGeneratedContext(runtime -> {
            assertThat(runtime.getBeanDefinition("restTemplateBuilder"))
                .isExactlyInstanceOf(RootBeanDefinition.class)
                .isNotInstanceOf(AnnotatedBeanDefinition.class);
            assertThat(runtime.containsBean("observationRestTemplateCustomizer")).isTrue();
            assertThat(runtime.containsBean("observationRestClientCustomizer")).isTrue();

            var resolved = AadRestClientBuilderResolver.resolve(runtime, runtime.getBean(RestTemplateBuilder.class));
            assertThat(resolved).as("modern transport with generated Boot beans").isPresent();
            RestClient.Builder builder = resolved.orElseThrow();
            MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
            String url = "https://example.test/keys";
            server.expect(requestTo(url)).andExpect(header("X-Aot-Customizer", "applied"))
                .andRespond(withSuccess("{\"keys\":[]}", MediaType.APPLICATION_JSON));
            assertThat(builder.build().get().uri(url).retrieve().body(String.class)).isEqualTo("{\"keys\":[]}");
            server.verify();
        });
    }

    @Test
    @CompileWithForkedClassLoader
    void generatedApplicationFactoryWithTheSameBeanNameKeepsTheLegacyTransport() {
        runWithGeneratedContext(runtime -> {
            assertThat(runtime.getBeanDefinition("restTemplateBuilder").getFactoryBeanName())
                .isEqualTo("applicationLegacyConfiguration");
            assertThat(AadRestClientBuilderResolver.resolve(runtime, runtime.getBean(RestTemplateBuilder.class)))
                .as("application RestTemplateBuilder must not be mistaken for Boot's").isEmpty();
        }, ApplicationLegacyConfiguration.class);
    }

    @SuppressWarnings("unchecked")
    private void runWithGeneratedContext(Consumer<GenericApplicationContext> assertions, Class<?>... configurations) {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            context.register(TransportConfiguration.class);
            if (configurations.length > 0) {
                context.register(configurations);
            }
            TestGenerationContext generation = new TestGenerationContext(
                ClassName.get(getClass().getPackageName(), "AadTransportAotTest"));
            ClassName initializerName = new ApplicationContextAotGenerator().processAheadOfTime(context, generation);
            generation.writeGeneratedContent();
            TestCompiler.forSystem().with(generation).compile(compiled -> {
                try (GenericApplicationContext runtime = new GenericApplicationContext()) {
                    ApplicationContextInitializer<GenericApplicationContext> initializer = compiled
                        .getInstance(ApplicationContextInitializer.class, initializerName.toString());
                    initializer.initialize(runtime);
                    runtime.refresh();
                    assertions.accept(runtime);
                }
            });
        }
    }

    @Configuration(proxyBeanMethods = false)
    @ImportAutoConfiguration({ RestClientAutoConfiguration.class, RestTemplateAutoConfiguration.class,
        RestClientObservationAutoConfiguration.class, RestTemplateObservationAutoConfiguration.class })
    static class TransportConfiguration {
        @Bean
        ObservationRegistry observationRegistry() {
            return ObservationRegistry.create();
        }

        @Bean
        RestClientCustomizer transportCustomizer() {
            return builder -> builder.defaultHeader("X-Aot-Customizer", "applied");
        }
    }

    @Configuration(value = "applicationLegacyConfiguration", proxyBeanMethods = false)
    static class ApplicationLegacyConfiguration {
        @Bean
        RestTemplateBuilder restTemplateBuilder() {
            return new RestTemplateBuilder();
        }
    }
}
