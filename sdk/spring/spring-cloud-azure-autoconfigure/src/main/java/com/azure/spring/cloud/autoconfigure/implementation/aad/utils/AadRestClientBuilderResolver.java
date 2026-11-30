// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.spring.cloud.autoconfigure.implementation.aad.utils;

import org.springframework.beans.factory.annotation.AnnotatedBeanDefinition;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.boot.restclient.RestTemplateBuilder;
import org.springframework.boot.restclient.RestTemplateCustomizer;
import org.springframework.boot.restclient.RestTemplateRequestCustomizer;
import org.springframework.boot.restclient.autoconfigure.RestTemplateAutoConfiguration;
import org.springframework.boot.restclient.autoconfigure.RestTemplateBuilderConfigurer;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.type.MethodMetadata;
import org.springframework.web.client.RestClient;

import java.util.Optional;

/**
 * Selects the modern HTTP builder when using it would not bypass legacy HTTP configuration.
 */
public final class AadRestClientBuilderResolver {

    private AadRestClientBuilderResolver() {
    }

    /**
     * Resolves the HTTP builder for the default AAD transport.
     *
     * @param context the application context, if available
     * @param templateBuilder the builder used by the legacy transport
     * @return the modern builder, or empty when the legacy transport should be used
     */
    @SuppressWarnings("removal")
    public static Optional<RestClient.Builder> resolve(ApplicationContext context, RestTemplateBuilder templateBuilder) {
        if (!(context instanceof ConfigurableApplicationContext configurable) || context.getParent() != null) {
            return Optional.empty();
        }
        ConfigurableListableBeanFactory beanFactory = configurable.getBeanFactory();
        if (isBootTemplateBean(beanFactory, RestTemplateBuilder.class)
            && isBootTemplateBean(beanFactory, RestTemplateBuilderConfigurer.class)
            && beanFactory.getBeanNamesForType(RestTemplateCustomizer.class).length == 0
            && beanFactory.getBeanNamesForType(RestTemplateRequestCustomizer.class).length == 0
            && templateBuilder == context.getBean(RestTemplateBuilder.class)) {
            return Optional.ofNullable(context.getBeanProvider(RestClient.Builder.class).getIfUnique());
        }
        return Optional.empty();
    }

    @SuppressWarnings("removal")
    private static boolean isBootTemplateBean(ConfigurableListableBeanFactory beanFactory, Class<?> type) {
        String[] names = beanFactory.getBeanNamesForType(type, true, false);
        if (names.length != 1 || !beanFactory.containsBeanDefinition(names[0])
            || !(beanFactory.getBeanDefinition(names[0]) instanceof AnnotatedBeanDefinition definition)) {
            return false;
        }
        MethodMetadata method = definition.getFactoryMethodMetadata();
        return method != null && RestTemplateAutoConfiguration.class.getName().equals(method.getDeclaringClassName());
    }
}
