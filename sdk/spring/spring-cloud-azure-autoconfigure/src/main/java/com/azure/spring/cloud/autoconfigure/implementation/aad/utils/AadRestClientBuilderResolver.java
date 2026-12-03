// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.spring.cloud.autoconfigure.implementation.aad.utils;

import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.beans.factory.BeanFactoryUtils;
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
import org.springframework.boot.restclient.autoconfigure.RestClientAutoConfiguration;
import org.springframework.boot.restclient.autoconfigure.RestClientBuilderConfigurer;
import org.springframework.boot.restclient.autoconfigure.RestClientObservationAutoConfiguration;
import org.springframework.boot.restclient.autoconfigure.RestTemplateAutoConfiguration;
import org.springframework.boot.restclient.autoconfigure.RestTemplateBuilderConfigurer;
import org.springframework.boot.restclient.autoconfigure.RestTemplateObservationAutoConfiguration;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.ResolvableType;
import org.springframework.core.type.MethodMetadata;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.web.client.ResponseErrorHandler;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriTemplateHandler;

import java.time.Duration;
import java.util.Arrays;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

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
        return resolve(context, templateBuilder, RestClient::builder);
    }

    @SuppressWarnings("removal")
    static Optional<RestClient.Builder> resolve(@Nullable ApplicationContext context,
        @Nullable RestTemplateBuilder templateBuilder, Supplier<RestClient.Builder> builderSupplier) {
        if (context == null) {
            return Optional.empty();
        }
        return resolveConfigurer(context, templateBuilder)
            .map(configurer -> configureBuilder(context, configurer, builderSupplier.get()));
    }

    /**
     * Resolves the HTTP client for JWT requests using the configured timeouts on the default request factory.
     * An application configurer owns builder customization, as in {@link #resolve}. If it delegates
     * to Boot's configurer, the delegated factory can replace the JWT default.
     * A request factory installed by a configurer or a {@link RestClientCustomizer} takes precedence
     * over the default JWT timeouts.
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
    private static Optional<RestClientBuilderConfigurer> resolveConfigurer(ApplicationContext context,
        @Nullable RestTemplateBuilder templateBuilder) {
        if (templateBuilder == null) {
            return Optional.of(context.getBean(RestClientBuilderConfigurer.class));
        }
        if (!(context instanceof ConfigurableApplicationContext configurable)) {
            return Optional.empty();
        }
        ConfigurableListableBeanFactory beanFactory = configurable.getBeanFactory();
        ConfigurableListableBeanFactory builderOwner = findBootTemplateBeanOwner(beanFactory, RestTemplateBuilder.class);
        if (builderOwner == null || templateBuilder != context.getBean(RestTemplateBuilder.class)) {
            return Optional.empty();
        }
        ConfigurableListableBeanFactory configurerOwner
            = findBootTemplateBeanOwner(builderOwner, RestTemplateBuilderConfigurer.class);
        // An inherited builder can already carry customizations that the child shadows.
        if (configurerOwner == null
            || (builderOwner != beanFactory && findBootTemplateBeanOwner(beanFactory, RestTemplateBuilderConfigurer.class) == null)
            || hasLegacyTemplateCustomization(beanFactory, beanFactory)
            || (configurerOwner != beanFactory && hasLegacyTemplateCustomization(configurerOwner, beanFactory))
            || hasCustomLegacyBuilderSettings(templateBuilder, configurerOwner)) {
            return Optional.empty();
        }
        return Optional.ofNullable(context.getBeanProvider(RestClientBuilderConfigurer.class).getIfAvailable());
    }

    @SuppressWarnings("removal")
    private static boolean hasCustomLegacyBuilderSettings(RestTemplateBuilder templateBuilder,
        BeanFactory configurerOwner) {
        // Disable detection on a copy so only an explicitly configured factory builder is compared.
        if (templateBuilder.getClass() != RestTemplateBuilder.class
            || templateBuilder.detectRequestFactory(false).requestFactoryBuilder()
                != requestFactoryBuilders(configurerOwner).getIfAvailable()) {
            return true;
        }

        HttpClientSettings expectedSettings = getHttpClientSettings(configurerOwner);
        RestTemplate probe = new RestTemplate();
        ClientHttpRequestFactory probeFactory = probe.getRequestFactory();
        UriTemplateHandler defaultUriHandler = probe.getUriTemplateHandler();
        ResponseErrorHandler defaultErrorHandler = probe.getErrorHandler();
        AtomicBoolean customSettings = new AtomicBoolean();
        // Inspect a copy without invoking the application's factory builder or template customizers.
        templateBuilder.requestFactoryBuilder(settings -> {
            customSettings.set(!expectedSettings.equals(settings));
            return probeFactory;
        }).customizers().configure(probe);
        return customSettings.get()
            || !probe.getInterceptors().isEmpty()
            || !probe.getClientHttpRequestInitializers().isEmpty()
            || probe.getUriTemplateHandler() != defaultUriHandler
            || probe.getErrorHandler() != defaultErrorHandler;
    }

    private static RestClient.Builder configureBuilder(ApplicationContext context, RestClientBuilderConfigurer configurer,
        RestClient.Builder builder) {
        if (context.getParent() != null && configurer.getClass() == RestClientBuilderConfigurer.class
            && context instanceof ConfigurableApplicationContext configurable) {
            ConfigurableListableBeanFactory beanFactory = configurable.getBeanFactory();
            ConfigurableListableBeanFactory owner
                = findBeanOwner(beanFactory, RestClientBuilderConfigurer.class, RestClientAutoConfiguration.class);
            if (owner != null && owner != beanFactory) {
                // The inherited Boot configurer captured the parent's settings and customizers, not the child's.
                return applyCustomizers(context, builder.requestFactory(createDefaultRequestFactory(context, UnaryOperator.identity())));
            }
        }
        return configurer.configure(builder);
    }

    private static RestClient buildWithTimeouts(ApplicationContext context, RestClientBuilderConfigurer configurer,
        Duration connectTimeout, Duration readTimeout) {
        RestClient.Builder builder = RestClient.builder().requestFactory(
            createDefaultRequestFactory(context, settings -> settings.withTimeouts(connectTimeout, readTimeout)));
        if (configurer.getClass() != RestClientBuilderConfigurer.class) {
            return configurer.configure(builder).build();
        }
        // Boot's default configurer would replace the timed factory with one using global settings.
        return applyCustomizers(context, builder).build();
    }

    private static ClientHttpRequestFactory createDefaultRequestFactory(ApplicationContext context,
        UnaryOperator<HttpClientSettings> customizeSettings) {
        ClientHttpRequestFactoryBuilder<?> factoryBuilder = requestFactoryBuilders(context)
            .getIfAvailable(() -> ClientHttpRequestFactoryBuilder.detect(context.getClassLoader()));
        return factoryBuilder.build(customizeSettings.apply(getHttpClientSettings(context)));
    }

    private static HttpClientSettings getHttpClientSettings(BeanFactory beanFactory) {
        return beanFactory.getBeanProvider(HttpClientSettings.class).getIfAvailable(HttpClientSettings::defaults);
    }

    private static ObjectProvider<ClientHttpRequestFactoryBuilder<?>> requestFactoryBuilders(BeanFactory beanFactory) {
        return beanFactory.getBeanProvider(ResolvableType.forClass(ClientHttpRequestFactoryBuilder.class));
    }

    private static RestClient.Builder applyCustomizers(ApplicationContext context, RestClient.Builder builder) {
        context.getBeanProvider(RestClientCustomizer.class).orderedStream().forEach(customizer -> customizer.customize(builder));
        return builder;
    }

    @SuppressWarnings("removal")
    private static boolean hasLegacyTemplateCustomization(ConfigurableListableBeanFactory templateFactory,
        ConfigurableListableBeanFactory clientFactory) {
        if (BeanFactoryUtils.beanNamesForTypeIncludingAncestors(templateFactory, RestTemplateRequestCustomizer.class).length > 0) {
            return true;
        }
        String[] names = BeanFactoryUtils.beanNamesForTypeIncludingAncestors(templateFactory, RestTemplateCustomizer.class);
        return names.length > 0 && (names.length != 1
            || findBeanOwner(templateFactory, names[0], RestTemplateObservationAutoConfiguration.class) == null
            || Arrays.stream(BeanFactoryUtils.beanNamesForTypeIncludingAncestors(
                clientFactory, RestClientCustomizer.class, true, false))
                .noneMatch(name -> findBeanOwner(clientFactory, name, RestClientObservationAutoConfiguration.class) != null));
    }

    @SuppressWarnings("removal")
    private static @Nullable ConfigurableListableBeanFactory findBootTemplateBeanOwner(
        ConfigurableListableBeanFactory beanFactory, Class<?> type) {
        return findBeanOwner(beanFactory, type, RestTemplateAutoConfiguration.class);
    }

    private static @Nullable ConfigurableListableBeanFactory findBeanOwner(ConfigurableListableBeanFactory beanFactory,
        Class<?> type, Class<?> source) {
        String[] names = BeanFactoryUtils.beanNamesForTypeIncludingAncestors(beanFactory, type, true, false);
        return names.length == 1 ? findBeanOwner(beanFactory, names[0], source) : null;
    }

    private static @Nullable ConfigurableListableBeanFactory findBeanOwner(ConfigurableListableBeanFactory beanFactory,
        String beanName, Class<?> source) {
        while (!beanFactory.containsLocalBean(beanName)) {
            if (!(beanFactory.getParentBeanFactory() instanceof ConfigurableListableBeanFactory parent)) {
                return null;
            }
            beanFactory = parent;
        }
        if (!beanFactory.containsBeanDefinition(beanName)) {
            return null;
        }
        BeanDefinition definition = beanFactory.getBeanDefinition(beanName);
        if (definition instanceof AnnotatedBeanDefinition annotated) {
            MethodMetadata method = annotated.getFactoryMethodMetadata();
            return method != null && source.getName().equals(method.getDeclaringClassName()) ? beanFactory : null;
        }
        // AOT keeps the factory bean name even when Spring no longer exposes the annotation metadata.
        String factoryBeanName = definition.getFactoryBeanName();
        return factoryBeanName != null
            && beanFactory.containsBeanDefinition(factoryBeanName)
            && source.equals(beanFactory.getType(factoryBeanName, false)) ? beanFactory : null;
    }
}
