// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.spring.cloud.appconfiguration.config.implementation.feature;

import java.time.Instant;
import java.util.List;

import com.azure.data.appconfiguration.models.FeatureFlagSelector;
import com.azure.spring.cloud.appconfiguration.config.implementation.configuration.WatchedConfigurationSettings;

public class FeatureFlagState {

    private final List<WatchedConfigurationSettings> watchKeys;

    private final List<FeatureFlagSelector> resourceWatchSelectors;

    private final Instant nextRefreshCheck;

    private final String originEndpoint;

    public FeatureFlagState(List<WatchedConfigurationSettings> watchKeys, int refreshInterval, String originEndpoint) {
        this(watchKeys, List.of(), refreshInterval, originEndpoint);
    }

    public FeatureFlagState(List<WatchedConfigurationSettings> watchKeys,
        List<FeatureFlagSelector> resourceWatchSelectors, int refreshInterval, String originEndpoint) {
        this.watchKeys = watchKeys;
        this.resourceWatchSelectors = resourceWatchSelectors;
        nextRefreshCheck = Instant.now().plusSeconds(refreshInterval);
        this.originEndpoint = originEndpoint;
    }

    public FeatureFlagState(FeatureFlagState oldState, Instant newRefresh) {
        this.watchKeys = oldState.getWatchKeys();
        this.resourceWatchSelectors = oldState.getResourceWatchSelectors();
        this.nextRefreshCheck = newRefresh;
        this.originEndpoint = oldState.getOriginEndpoint();
    }

    /**
     * @return the watchKeys
     */
    public List<WatchedConfigurationSettings> getWatchKeys() {
        return watchKeys;
    }

    /**
     * @return the dedicated resource selectors used to check feature flag changes
     */
    public List<FeatureFlagSelector> getResourceWatchSelectors() {
        return resourceWatchSelectors;
    }

    /**
     * @return the nextRefreshCheck
     */
    public Instant getNextRefreshCheck() {
        return nextRefreshCheck;
    }

    /**
     * @return the originEndpoint
     */
    public String getOriginEndpoint() {
        return originEndpoint;
    }

}
