// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.spring.cloud.autoconfigure.implementation.aad.utils;

import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.AnnotatedBeanDefinition;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.HttpClientSettings;
import org.springframework.boot.restclient.RestClientCustomizer;
import org.springframework.boot.restclient.RestTemplateBuilder;
import org.springframework.boot.restclient.RestTemplateCustomizer;
import org.springframework.boot.restclient.RestTemplateRequestCustomizer;
import org.springframework.boot.restclient.autoconfigure.RestClientBuilderConfigurer;
import org.springframework.boot.restclient.autoconfigure.RestClientObservationAutoConfiguration;
import org.springframework.boot.restclient.autoconfigure.RestTemplateAutoConfiguration;
import org.springframework.boot.restclient.autoconfigure.RestTemplateBuilderConfigurer;
import org.springframework.boot.restclient.autoconfigure.RestTemplateObservationAutoConfiguration;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.ResolvableType;
import org.springframework.core.type.MethodMetadata;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.Arrays;
import java.util.Optional;

/**
 * Selects the modern HTTP builder when using it would not bypass legacy HTTP configuration.
 * Spring Framework's {@code RestTemplate} is deprecated since 7.1 for removal in 8.0.
 */
public final class AadRestClientBuilderResolver {

    private AadRestClientBuilderResolver() {
    }

    /**
     * Resolves the HTTP builder for the default AAD transport.
     *
     * @param context the application context, if available
     * @param templateBuilder the legacy builder, or {@code null} if none is configured
     * @return the modern builder, or empty when the legacy transport should be used
     */
    @SuppressWarnings("removal")
    public static Optional<RestClient.Builder> resolve(@Nullable ApplicationContext context,
        @Nullable RestTemplateBuilder templateBuilder) {
        return resolveConfigurer(context, templateBuilder).map(configurer -> configurer.configure(RestClient.builder()));
    }

    /**
     * Resolves the HTTP client for JWT requests using the configured timeouts on the default request factory.
     * An application configurer owns builder customization, as in {@link #resolve}.
     * If an application configurer or a {@link RestClientCustomizer} installs a different request factory,
     * that factory's settings take precedence over the default JWT timeouts.
     *
     * @param context the application context
     * @param templateBuilder the legacy builder, or {@code null} if none is configured
     * @param connectTimeout the JWT connection timeout
     * @param readTimeout the JWT read timeout
     * @return the configured HTTP client, or empty when the legacy transport should be used
     */
    @SuppressWarnings("removal")
    public static Optional<RestClient> resolveWithTimeouts(ApplicationContext context,
        @Nullable RestTemplateBuilder templateBuilder, Duration connectTimeout, Duration readTimeout) {
        return resolveConfigurer(context, templateBuilder)
            .map(configurer -> buildWithTimeouts(context, configurer, connectTimeout, readTimeout));
    }

    @SuppressWarnings("removal")
    private static Optional<RestClientBuilderConfigurer> resolveConfigurer(@Nullable ApplicationContext context,
        @Nullable RestTemplateBuilder templateBuilder) {
        if (context == null) {
            return Optional.empty();
        }
        if (templateBuilder == null) {
            return Optional.of(context.getBean(RestClientBuilderConfigurer.class));
        }
        if (!(context instanceof ConfigurableApplicationContext configurable) || context.getParent() != null) {
            return Optional.empty();
        }
        ConfigurableListableBeanFactory beanFactory = configurable.getBeanFactory();
        if (isBootTemplateBean(beanFactory, RestTemplateBuilder.class)
            && isBootTemplateBean(beanFactory, RestTemplateBuilderConfigurer.class)
            && !hasLegacyTemplateCustomizer(beanFactory)
            && beanFactory.getBeanNamesForType(RestTemplateRequestCustomizer.class).length == 0
            && templateBuilder == context.getBean(RestTemplateBuilder.class)) {
            return Optional.ofNullable(context.getBeanProvider(RestClientBuilderConfigurer.class).getIfAvailable());
        }
        return Optional.empty();
    }

    private static RestClient buildWithTimeouts(ApplicationContext context, RestClientBuilderConfigurer configurer,
        Duration connectTimeout, Duration readTimeout) {
        ObjectProvider<ClientHttpRequestFactoryBuilder<?>> factoryBuilders = context.getBeanProvider(
            ResolvableType.forClass(ClientHttpRequestFactoryBuilder.class));
        ClientHttpRequestFactoryBuilder<?> factoryBuilder
            = factoryBuilders.getIfAvailable(() -> ClientHttpRequestFactoryBuilder.detect(context.getClassLoader()));
        HttpClientSettings clientSettings = context.getBeanProvider(HttpClientSettings.class)
            .getIfAvailable(HttpClientSettings::defaults)
            .withTimeouts(connectTimeout, readTimeout);
        RestClient.Builder builder = RestClient.builder().requestFactory(factoryBuilder.build(clientSettings));
        if (configurer.getClass() != RestClientBuilderConfigurer.class) {
            return configurer.configure(builder).build();
        }
        // Boot's default configurer would replace the timed factory with one using global settings.
        context.getBeanProvider(RestClientCustomizer.class).orderedStream().forEach(customizer -> customizer.customize(builder));
        return builder.build();
    }

    @SuppressWarnings("removal")
    private static boolean hasLegacyTemplateCustomizer(ConfigurableListableBeanFactory beanFactory) {
        String[] names = beanFactory.getBeanNamesForType(RestTemplateCustomizer.class);
        return names.length > 0
            && (names.length != 1
                || !isBeanFrom(beanFactory, names[0], RestTemplateObservationAutoConfiguration.class)
                || Arrays.stream(beanFactory.getBeanNamesForType(RestClientCustomizer.class, true, false))
                    .noneMatch(name -> isBeanFrom(beanFactory, name, RestClientObservationAutoConfiguration.class)));
    }

    @SuppressWarnings("removal")
    private static boolean isBootTemplateBean(ConfigurableListableBeanFactory beanFactory, Class<?> type) {
        String[] names = beanFactory.getBeanNamesForType(type, true, false);
        return names.length == 1 && isBeanFrom(beanFactory, names[0], RestTemplateAutoConfiguration.class);
    }

    private static boolean isBeanFrom(ConfigurableListableBeanFactory beanFactory, String beanName, Class<?> source) {
        if (!beanFactory.containsBeanDefinition(beanName)) {
            return false;
        }
        BeanDefinition definition = beanFactory.getBeanDefinition(beanName);
        if (definition instanceof AnnotatedBeanDefinition annotated) {
            MethodMetadata method = annotated.getFactoryMethodMetadata();
            return method != null && source.getName().equals(method.getDeclaringClassName());
        }
        // AOT keeps the factory bean name even when Spring no longer exposes the annotation metadata.
        String factoryBeanName = definition.getFactoryBeanName();
        return factoryBeanName != null
            && beanFactory.containsBeanDefinition(factoryBeanName)
            && source.equals(beanFactory.getType(factoryBeanName, false));
    }
}
