// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.spring.cloud.service.implementation.appconfiguration;

import com.azure.core.credential.TokenCredential;
import com.azure.core.http.HttpClient;
import com.azure.core.http.HttpPipeline;
import com.azure.core.http.policy.HttpLogOptions;
import com.azure.core.http.policy.HttpPipelinePolicy;
import com.azure.core.http.policy.RetryPolicy;
import com.azure.core.util.ClientOptions;
import com.azure.core.util.Configuration;
import com.azure.data.appconfiguration.ConfigurationServiceVersion;
import com.azure.data.appconfiguration.FeatureFlagClientBuilder;
import com.azure.spring.cloud.core.implementation.credential.descriptor.AuthenticationDescriptor;
import com.azure.spring.cloud.core.implementation.credential.descriptor.TokenAuthenticationDescriptor;
import com.azure.spring.cloud.core.implementation.factory.AbstractAzureHttpClientBuilderFactory;
import com.azure.spring.cloud.core.implementation.properties.PropertyMapper;
import com.azure.spring.cloud.core.properties.AzureProperties;

import java.util.Arrays;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * Azure App Configuration feature flag client builder factory, it builds the {@link FeatureFlagClientBuilder}.
 *
 * <p>Dedicated feature flag resources use API version {@code 2026-05-01-preview}, independently of the
 * configuration client service version.</p>
 */
public class FeatureFlagClientBuilderFactory extends AbstractAzureHttpClientBuilderFactory<FeatureFlagClientBuilder> {

    private final ConfigurationClientProperties configurationClientProperties;

    /**
     * Create a {@link FeatureFlagClientBuilderFactory} instance with a {@link ConfigurationClientProperties}.
     * @param configurationClientProperties the properties for the feature flag client.
     */
    public FeatureFlagClientBuilderFactory(ConfigurationClientProperties configurationClientProperties) {
        this.configurationClientProperties = configurationClientProperties;
    }

    @Override
    protected BiConsumer<FeatureFlagClientBuilder, ClientOptions> consumeClientOptions() {
        return FeatureFlagClientBuilder::clientOptions;
    }

    @Override
    protected BiConsumer<FeatureFlagClientBuilder, HttpClient> consumeHttpClient() {
        return FeatureFlagClientBuilder::httpClient;
    }

    @Override
    protected BiConsumer<FeatureFlagClientBuilder, HttpPipelinePolicy> consumeHttpPipelinePolicy() {
        return FeatureFlagClientBuilder::addPolicy;
    }

    @Override
    protected BiConsumer<FeatureFlagClientBuilder, HttpPipeline> consumeHttpPipeline() {
        return FeatureFlagClientBuilder::pipeline;
    }

    @Override
    protected BiConsumer<FeatureFlagClientBuilder, HttpLogOptions> consumeHttpLogOptions() {
        return FeatureFlagClientBuilder::httpLogOptions;
    }

    @Override
    protected BiConsumer<FeatureFlagClientBuilder, RetryPolicy> consumeRetryPolicy() {
        return FeatureFlagClientBuilder::retryPolicy;
    }

    @Override
    protected FeatureFlagClientBuilder createBuilderInstance() {
        return new FeatureFlagClientBuilder();
    }

    @Override
    protected AzureProperties getAzureProperties() {
        return configurationClientProperties;
    }

    @Override
    protected List<AuthenticationDescriptor<?>> getAuthenticationDescriptors(FeatureFlagClientBuilder builder) {
        return Arrays.asList(new TokenAuthenticationDescriptor(this.tokenCredentialResolver, builder::credential));
    }

    @Override
    protected void configureService(FeatureFlagClientBuilder builder) {
        PropertyMapper map = new PropertyMapper();
        map.from(configurationClientProperties.getEndpoint()).to(builder::endpoint);
        builder.serviceVersion(ConfigurationServiceVersion.V2026_05_01_PREVIEW);
    }

    @Override
    protected BiConsumer<FeatureFlagClientBuilder, Configuration> consumeConfiguration() {
        return FeatureFlagClientBuilder::configuration;
    }

    @Override
    protected BiConsumer<FeatureFlagClientBuilder, TokenCredential> consumeDefaultTokenCredential() {
        return FeatureFlagClientBuilder::credential;
    }

    @Override
    protected BiConsumer<FeatureFlagClientBuilder, String> consumeConnectionString() {
        return FeatureFlagClientBuilder::connectionString;
    }
}
