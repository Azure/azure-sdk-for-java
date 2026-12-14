// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.spring.cloud.appconfiguration.config.implementation;

import java.util.List;

import com.azure.data.appconfiguration.models.FeatureFlagSelector;
import com.azure.spring.cloud.appconfiguration.config.implementation.configuration.WatchedConfigurationSettings;

final class FeatureFlagLoadResult {
    private final List<WatchedConfigurationSettings> keyValueWatchKeys;

    private final List<FeatureFlagSelector> resourceWatchSelectors;

    FeatureFlagLoadResult(List<WatchedConfigurationSettings> keyValueWatchKeys,
        List<FeatureFlagSelector> resourceWatchSelectors) {
        this.keyValueWatchKeys = keyValueWatchKeys;
        this.resourceWatchSelectors = resourceWatchSelectors;
    }

    List<WatchedConfigurationSettings> getKeyValueWatchKeys() {
        return keyValueWatchKeys;
    }

    List<FeatureFlagSelector> getResourceWatchSelectors() {
        return resourceWatchSelectors;
    }
}
