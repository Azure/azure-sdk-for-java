// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.spring.cloud.appconfiguration.config;


import com.azure.data.appconfiguration.ConfigurationClientBuilder;
import com.azure.data.appconfiguration.FeatureFlagClientBuilder;

/**
 * Creates Custom CustomClientBuilder for connecting to Azure App Configuration.
 */
public interface ConfigurationClientCustomizer {

    /**
     * Updates the ConfigurationClientBuilder for connecting to the given App Configuration.
     * @param builder ConfigurationClientBuilder
     * @param endpoint String
     */
    void customize(ConfigurationClientBuilder builder, String endpoint);

    /**
     * Updates the FeatureFlagClientBuilder for connecting to the given App Configuration store.
     *
     * <p>Override this overload to customize dedicated feature flag clients. Customizers registered for
     * {@link ConfigurationClientBuilder} are not applied to dedicated feature flag clients.</p>
     *
     * @param builder FeatureFlagClientBuilder
     * @param endpoint String
     */
    default void customize(FeatureFlagClientBuilder builder, String endpoint) {
    }

}
