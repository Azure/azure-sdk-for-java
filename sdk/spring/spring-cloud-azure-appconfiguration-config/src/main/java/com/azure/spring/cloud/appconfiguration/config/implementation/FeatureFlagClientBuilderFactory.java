// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.spring.cloud.appconfiguration.config.implementation;

import java.util.Arrays;
import java.util.List;
import java.util.function.BiConsumer;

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
import com.azure.spring.cloud.autoconfigure.implementation.appconfiguration.AzureAppConfigurationProperties;

/**
 * Builds clients for dedicated App Configuration feature flag resources.
 */
class FeatureFlagClientBuilderFactory extends AbstractAzureHttpClientBuilderFactory<FeatureFlagClientBuilder> {

    private final AzureAppConfigurationProperties properties;

    FeatureFlagClientBuilderFactory(AzureAppConfigurationProperties properties) {
        this.properties = properties;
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
        return properties;
    }

    @Override
    protected List<AuthenticationDescriptor<?>> getAuthenticationDescriptors(FeatureFlagClientBuilder builder) {
        return Arrays.asList(new TokenAuthenticationDescriptor(this.tokenCredentialResolver, builder::credential));
    }

    @Override
    protected void configureService(FeatureFlagClientBuilder builder) {
        PropertyMapper map = new PropertyMapper();
        map.from(properties.getEndpoint()).to(builder::endpoint);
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
