// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.spring.cloud.autoconfigure.implementation.aad.utils;

import org.jspecify.annotations.Nullable;
import org.springframework.boot.restclient.RestTemplateBuilder;
import org.springframework.context.ApplicationContext;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.http.converter.FormHttpMessageConverter;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.HttpMessageConverters;
import org.springframework.security.oauth2.client.http.OAuth2ErrorResponseErrorHandler;
import org.springframework.security.oauth2.core.http.converter.OAuth2AccessTokenResponseHttpMessageConverter;
import org.springframework.util.ReflectionUtils;
import org.springframework.web.client.RestClient;

import java.util.List;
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
     * @param templateBuilder the legacy builder, or {@code null} if none is configured
     * @return the configured token client
     */
    @SuppressWarnings("removal")
    public static RestClient create(@Nullable ApplicationContext context, @Nullable RestTemplateBuilder templateBuilder) {
        OAuth2ErrorResponseErrorHandler oauthErrors = new OAuth2ErrorResponseErrorHandler();
        // Status handlers are tried in registration order, so register OAuth2 handling before application defaults.
        RestClient.Builder initialBuilder = RestClient.builder().defaultStatusHandler(HttpStatusCode::isError,
            (request, response) -> oauthErrors.handleError(request.getURI(), request.getMethod(), response));
        return AadRestClientBuilderResolver.resolve(context, templateBuilder, () -> initialBuilder)
            .map(builder -> createTokenClient(builder, builder == initialBuilder ? null : oauthErrors))
            .orElseGet(() -> RestClient.create(createOAuth2AccessTokenResponseClientRestTemplate(templateBuilder)));
    }

    private static RestClient createTokenClient(RestClient.Builder builder,
        @Nullable OAuth2ErrorResponseErrorHandler replacementErrorHandler) {
        RestClient.Builder tokenBuilder = builder.clone();
        if (replacementErrorHandler != null) {
            // A replacement may already have generic status handlers. Handle token errors before those handlers run.
            tokenBuilder.requestInterceptors(interceptors -> interceptors.add(0, (request, body, execution) -> {
                ClientHttpResponse response = execution.execute(request, body);
                boolean handedOff = false;
                try {
                    if (response.getStatusCode().isError()) {
                        replacementErrorHandler.handleError(request.getURI(), request.getMethod(), response);
                    }
                    handedOff = true;
                    return response;
                } finally {
                    // RestClient cannot close a response that was not returned to it.
                    if (!handedOff) {
                        response.close();
                    }
                }
            }));
        }
        List<HttpMessageConverter<?>> tokenConverters = List.of(
            new FormHttpMessageConverter(), new OAuth2AccessTokenResponseHttpMessageConverter());
        if (CONVERTER_LIST_CUSTOMIZATION_AVAILABLE) {
            tokenBuilder.configureMessageConverters(converters -> converters.configureMessageConvertersList(list -> {
                list.clear();
                list.addAll(tokenConverters);
            }));
        } else {
            configureEarlyFrameworkConverters(tokenBuilder, tokenConverters);
        }
        return tokenBuilder.build();
    }

    @SuppressWarnings("removal")
    private static void configureEarlyFrameworkConverters(RestClient.Builder builder,
        List<HttpMessageConverter<?>> tokenConverters) {
        // Early Framework 7.0 releases put this list ahead of Boot's default converters.
        builder.messageConverters(tokenConverters);
    }
}
