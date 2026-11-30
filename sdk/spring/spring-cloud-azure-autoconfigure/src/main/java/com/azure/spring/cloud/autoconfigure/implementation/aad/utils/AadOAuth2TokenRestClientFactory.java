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
import org.springframework.http.HttpStatusCode;
import org.springframework.http.converter.FormHttpMessageConverter;
import org.springframework.http.converter.HttpMessageConverters;
import org.springframework.security.oauth2.client.http.OAuth2ErrorResponseErrorHandler;
import org.springframework.security.oauth2.core.http.converter.OAuth2AccessTokenResponseHttpMessageConverter;
import org.springframework.util.ReflectionUtils;
import org.springframework.web.client.RestClient;

import java.util.function.Consumer;

import static com.azure.spring.cloud.autoconfigure.implementation.aad.utils.AadRestTemplateCreator.createOAuth2AccessTokenResponseClientRestTemplate;

/**
 * Builds the HTTP client used by Microsoft Entra ID and Azure AD B2C token exchanges.
 */
public final class AadOAuth2TokenRestClientFactory {

    // Earlier Framework 7.0 releases cannot replace the complete converter list through the new API.
    private static final boolean CONVERTER_LIST_CUSTOMIZATION_AVAILABLE = ReflectionUtils.findMethod(
        HttpMessageConverters.ClientBuilder.class, "configureMessageConvertersList", Consumer.class) != null;

    private AadOAuth2TokenRestClientFactory() {
    }

    /**
     * Builds a token client without bypassing a legacy builder supplied by the caller.
     *
     * @param context the application context, if available
     * @param templateBuilder the builder used by the legacy token path
     * @return the configured token client
     */
    @SuppressWarnings("removal")
    public static RestClient create(ApplicationContext context, RestTemplateBuilder templateBuilder) {
        if (CONVERTER_LIST_CUSTOMIZATION_AVAILABLE && usesDefaultTemplateBuilder(context, templateBuilder)) {
            RestClient.Builder builder = context.getBeanProvider(RestClient.Builder.class).getIfUnique();
            if (builder != null) {
                return createTokenClient(builder);
            }
        }
        return RestClient.create(createOAuth2AccessTokenResponseClientRestTemplate(templateBuilder));
    }

    @SuppressWarnings("removal")
    private static boolean usesDefaultTemplateBuilder(ApplicationContext context, RestTemplateBuilder builder) {
        if (!(context instanceof ConfigurableApplicationContext configurable) || context.getParent() != null) {
            return false;
        }
        ConfigurableListableBeanFactory beanFactory = configurable.getBeanFactory();
        return isBootTemplateBean(beanFactory, RestTemplateBuilder.class)
            && isBootTemplateBean(beanFactory, RestTemplateBuilderConfigurer.class)
            && beanFactory.getBeanNamesForType(RestTemplateCustomizer.class).length == 0
            && beanFactory.getBeanNamesForType(RestTemplateRequestCustomizer.class).length == 0
            && builder == context.getBean(RestTemplateBuilder.class);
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

    private static RestClient createTokenClient(RestClient.Builder builder) {
        OAuth2ErrorResponseErrorHandler oauthErrors = new OAuth2ErrorResponseErrorHandler();
        return builder.clone()
            .configureMessageConverters(converters -> converters.configureMessageConvertersList(list -> {
                list.clear();
                list.add(new FormHttpMessageConverter());
                list.add(new OAuth2AccessTokenResponseHttpMessageConverter());
            }))
            .defaultStatusHandler(HttpStatusCode::isError,
                (request, response) -> oauthErrors.handleError(request.getURI(), request.getMethod(), response))
            .build();
    }
}
