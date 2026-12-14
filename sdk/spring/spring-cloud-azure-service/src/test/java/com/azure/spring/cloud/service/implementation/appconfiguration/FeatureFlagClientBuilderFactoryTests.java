// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.spring.cloud.service.implementation.appconfiguration;

import com.azure.core.credential.TokenCredential;
import com.azure.core.http.policy.HttpPipelinePolicy;
import com.azure.core.http.policy.RetryPolicy;
import com.azure.core.util.HttpClientOptions;
import com.azure.data.appconfiguration.ConfigurationServiceVersion;
import com.azure.data.appconfiguration.FeatureFlagClientBuilder;
import com.azure.spring.cloud.service.implementation.AzureHttpClientBuilderFactoryBaseTests;
import com.azure.spring.cloud.service.implementation.core.http.TestHttpClient;
import org.junit.jupiter.api.Test;
import org.mockito.verification.VerificationMode;

import java.util.List;

import static org.mockito.Mockito.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class FeatureFlagClientBuilderFactoryTests extends
    AzureHttpClientBuilderFactoryBaseTests<
        FeatureFlagClientBuilder,
        AzureAppConfigurationTestProperties,
        FeatureFlagClientBuilderFactoryTests.FeatureFlagClientBuilderFactoryExt> {

    private static final String ENDPOINT = "https://abc.azconfig.io";

    @Test
    void testConnectionStringConfigured() {
        AzureAppConfigurationTestProperties properties = new AzureAppConfigurationTestProperties();
        properties.setConnectionString("test-connection-string");

        FeatureFlagClientBuilder builder = new FeatureFlagClientBuilderFactoryExt(properties).build();

        verify(builder).connectionString("test-connection-string");
        verify(builder, never()).credential(any(TokenCredential.class));
    }

    @Override
    protected AzureAppConfigurationTestProperties createMinimalServiceProperties() {
        return new AzureAppConfigurationTestProperties();
    }

    @Override
    protected FeatureFlagClientBuilderFactoryExt createClientBuilderFactoryWithMockBuilder(
        AzureAppConfigurationTestProperties properties) {
        return new FeatureFlagClientBuilderFactoryExt(properties);
    }

    @Override
    protected void buildClient(FeatureFlagClientBuilder builder) {
        builder.buildClient();
    }

    @Override
    protected void verifyServicePropertiesConfigured() {
        AzureAppConfigurationTestProperties properties = new AzureAppConfigurationTestProperties();
        properties.setEndpoint(ENDPOINT);
        properties.setServiceVersion(ConfigurationServiceVersion.V1_0);

        FeatureFlagClientBuilder builder = new FeatureFlagClientBuilderFactoryExt(properties).build();

        verify(builder).endpoint(ENDPOINT);
        verify(builder).serviceVersion(ConfigurationServiceVersion.V2026_05_01_PREVIEW);
        verify(builder, never()).serviceVersion(ConfigurationServiceVersion.V1_0);
    }

    @Override
    protected void verifyCredentialCalled(FeatureFlagClientBuilder builder,
        Class<? extends TokenCredential> tokenCredentialClass, VerificationMode mode) {
        verify(builder, mode).credential(any(tokenCredentialClass));
    }

    @Override
    protected void verifyRetryOptionsCalled(FeatureFlagClientBuilder builder,
        AzureAppConfigurationTestProperties properties, VerificationMode mode) {
        verify(builder, mode).retryPolicy(any(RetryPolicy.class));
    }

    @Override
    protected void verifyHttpClientCalled(FeatureFlagClientBuilder builder, VerificationMode mode) {
        verify(builder, mode).httpClient(any(TestHttpClient.class));
    }

    @Override
    protected HttpClientOptions getHttpClientOptions(FeatureFlagClientBuilderFactoryExt builderFactory) {
        return builderFactory.getHttpClientOptions();
    }

    @Override
    protected List<HttpPipelinePolicy> getHttpPipelinePolicies(FeatureFlagClientBuilderFactoryExt builderFactory) {
        return builderFactory.getHttpPipelinePolicies();
    }

    static class FeatureFlagClientBuilderFactoryExt extends FeatureFlagClientBuilderFactory {

        FeatureFlagClientBuilderFactoryExt(AzureAppConfigurationTestProperties properties) {
            super(properties);
        }

        @Override
        protected FeatureFlagClientBuilder createBuilderInstance() {
            return mock(FeatureFlagClientBuilder.class);
        }

        @Override
        public HttpClientOptions getHttpClientOptions() {
            return super.getHttpClientOptions();
        }

        @Override
        public List<HttpPipelinePolicy> getHttpPipelinePolicies() {
            return super.getHttpPipelinePolicies();
        }
    }
}
