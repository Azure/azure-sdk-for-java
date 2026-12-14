// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.spring.cloud.appconfiguration.config.implementation;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;

import com.azure.data.appconfiguration.models.FeatureFlagSelector;
import com.azure.data.appconfiguration.models.ConfigurationSetting;
import com.azure.spring.cloud.appconfiguration.config.implementation.configuration.WatchedConfigurationSettings;
import com.azure.spring.cloud.appconfiguration.config.implementation.feature.FeatureFlagState;

/**
 * Thread-safe holder for managing refresh state of Azure App Configuration stores.
 * 
 * <p>
 * Maintains state for configuration settings, feature flags, and refresh intervals across multiple configuration
 * stores. Implements exponential backoff for failed refresh attempts and coordinates the timing of refresh operations.
 * </p>
 * 
 * <p>
 * This class is registered in the BootstrapContext during initial configuration loading and promoted to the main
 * ApplicationContext for use during refresh operations.
 * </p>
 */
public class StateHolder {

    /** Maximum jitter in seconds to add when expiring state to prevent thundering herd. */
    private static final int MAX_JITTER = 15;

    /** Map of configuration store endpoints to their refresh state. */
    private final Map<String, State> state = new ConcurrentHashMap<>();

    /** Map of configuration store endpoints to their feature flag refresh state. */
    private final Map<String, FeatureFlagState> featureFlagState = new ConcurrentHashMap<>();

    /** Map tracking whether each configuration store has been successfully loaded. */
    private final Map<String, Boolean> loadState = new ConcurrentHashMap<>();

    /** Number of client-level refresh attempts for backoff calculation. */
    private int clientRefreshAttempts = 1;

    /** The next time a forced refresh should occur across all stores. */
    private Instant nextForcedRefresh;

    /**
     * Creates a new StateHolder instance.
     */
    public StateHolder() {
    }

    /**
     * Retrieves the refresh state for a specific configuration store.
     * @param originEndpoint the endpoint for the origin config store
     * @return the State for the specified store, or null if not found
     */
    public State getState(String originEndpoint) {
        return state.get(originEndpoint);
    }

    /**
     * Retrieves the feature flag refresh state for a specific configuration store.
     * @param originEndpoint the endpoint for the origin config store
     * @return the FeatureFlagState for the specified store, or null if not found
     */
    public FeatureFlagState getStateFeatureFlag(String originEndpoint) {
        return featureFlagState.get(originEndpoint);
    }

    /**
     * Checks if a configuration store has been successfully loaded.
     * @param originEndpoint the endpoint of the store to check
     * @return true if the store has been loaded, false otherwise
     */
    public boolean getLoadState(String originEndpoint) {
        return loadState.getOrDefault(originEndpoint, false);
    }

    /**
     * Gets the next time a forced refresh should occur across all stores.
     * @return the Instant of the next forced refresh, or null if not set
     */
    public Instant getNextForcedRefresh() {
        return nextForcedRefresh;
    }

    /**
     * Sets the refresh state for a configuration store.
     * @param originEndpoint the store's origin endpoint
     * @param watchKeys list of configuration watch keys that can trigger a refresh event
     * @param duration refresh duration
     */
    public void setState(String originEndpoint, List<ConfigurationSetting> watchKeys, Duration duration) {
        state.put(originEndpoint, new State(watchKeys, Math.toIntExact(duration.getSeconds()), originEndpoint));
    }

    /**
     * Sets the refresh state for a configuration store with collection monitoring.
     * @param originEndpoint the store's origin endpoint
     * @param watchKeys list of configuration watch keys that can trigger a refresh event
     * @param collectionWatchKeys list of collection monitoring configurations that can trigger a refresh event
     * @param duration refresh duration
     */
    public void setState(String originEndpoint, List<ConfigurationSetting> watchKeys,
        List<WatchedConfigurationSettings> collectionWatchKeys, Duration duration) {
        state.put(originEndpoint,
            new State(watchKeys, collectionWatchKeys, Math.toIntExact(duration.getSeconds()), originEndpoint));
    }

    /**
     * Sets the feature flag refresh state for a configuration store.
     * @param originEndpoint the store's origin endpoint
     * @param watchKeys list of feature flag watch keys that can trigger a refresh event
     * @param duration refresh duration
     */
    public void setStateFeatureFlag(String originEndpoint, List<WatchedConfigurationSettings> watchKeys,
        Duration duration) {
        setStateFeatureFlag(originEndpoint, watchKeys, List.of(), duration);
    }

    /**
     * Sets the feature flag refresh state for a configuration store.
     * @param originEndpoint the store's origin endpoint
     * @param watchKeys key-value feature flag watch keys
     * @param resourceWatchSelectors dedicated feature flag resource selectors
     * @param duration refresh duration
     */
    public void setStateFeatureFlag(String originEndpoint, List<WatchedConfigurationSettings> watchKeys,
        List<FeatureFlagSelector> resourceWatchSelectors, Duration duration) {
        featureFlagState.put(originEndpoint,
            new FeatureFlagState(watchKeys, resourceWatchSelectors, Math.toIntExact(duration.getSeconds()),
                originEndpoint));
    }

    /**
     * Updates the configuration state with a new refresh time based on the duration.
     * @param state the current State to update
     * @param duration the duration to add to the current time for the next refresh
     */
    void updateStateRefresh(State state, Duration duration) {
        this.state.put(state.getOriginEndpoint(),
            new State(state, Instant.now().plusSeconds(Math.toIntExact(duration.getSeconds()))));
    }

    /**
     * Updates the feature flag state with a new refresh time based on the duration.
     * @param state the current FeatureFlagState to update
     * @param duration the duration to add to the current time for the next refresh
     */
    public void updateFeatureFlagStateRefresh(FeatureFlagState state, Duration duration) {
        this.featureFlagState.put(state.getOriginEndpoint(),
            new FeatureFlagState(state, Instant.now().plusSeconds(Math.toIntExact(duration.getSeconds()))));
    }

    /**
     * Expires the state for a configuration store by setting a new refresh time with random jitter. The jitter helps
     * prevent thundering herd when multiple stores refresh simultaneously.
     * @param originEndpoint the endpoint of the store to expire
     */
    public void expireState(String originEndpoint) {
        State oldState = state.get(originEndpoint);
        if (oldState == null) {
            return;
        }
        long wait = (long) (new SecureRandom().nextDouble() * MAX_JITTER);

        long timeLeft = ((oldState.getNextRefreshCheck().toEpochMilli() - (Instant.now().toEpochMilli())) / 1000);
        if (wait < timeLeft) {
            state.put(originEndpoint, new State(oldState, Instant.now().plusSeconds(wait)));
        }
    }

    /**
     * @param originEndpoint the configuration store connected to.
     * @param loaded true if the configuration store was loaded.
     */
    public void setLoadState(String originEndpoint, boolean loaded) {
        loadState.put(originEndpoint, loaded);
    }

    /**
     * Sets the next forced refresh time. Called after a successful load or refresh.
     * @param refreshPeriod the duration from now until the next forced refresh; if null, no refresh is scheduled
     */
    public void setNextForcedRefresh(Duration refreshPeriod) {
        if (refreshPeriod != null) {
            nextForcedRefresh = Instant.now().plusSeconds(refreshPeriod.getSeconds());
        }
    }

    /**
     * Updates the next refresh time for all stores using exponential backoff on failures. Sets a minimum value until
     * the next refresh. If a refresh interval has passed or is smaller than the calculated backoff time, the refresh
     * interval is set to the backoff time. This prevents excessive refresh attempts during transient failures.
     * @param refreshInterval period between refresh checks
     * @param defaultMinBackoff minimum backoff duration between checks in seconds
     */
    public void updateNextRefreshTime(Duration refreshInterval, Long defaultMinBackoff) {
        if (refreshInterval != null) {
            Instant newForcedRefresh = getNextRefreshCheck(nextForcedRefresh,
                clientRefreshAttempts, refreshInterval.getSeconds(), defaultMinBackoff);

            if (newForcedRefresh.compareTo(nextForcedRefresh) != 0) {
                clientRefreshAttempts += 1;
            }
            nextForcedRefresh = newForcedRefresh;
        }

        for (Entry<String, State> entry : state.entrySet()) {
            State storeState = entry.getValue();
            Instant newRefresh = getNextRefreshCheck(storeState.getNextRefreshCheck(),
                storeState.getRefreshAttempt(), (long) storeState.getRefreshInterval(), defaultMinBackoff);

            State updatedState;
            if (newRefresh.compareTo(storeState.getNextRefreshCheck()) != 0) {
                updatedState = new State(storeState.incrementRefreshAttempt(), newRefresh);
            } else {
                updatedState = new State(storeState, newRefresh);
            }
            this.state.put(entry.getKey(), updatedState);
        }
    }

    /**
     * Calculates the amount of time to the next refresh, if a refresh fails. Takes current Refresh date into account
     * for watch keys. Used for checking client refresh-interval only.
     * @param nextRefreshCheck next refresh for the whole client
     * @param attempt refresh attempt for the client
     * @param interval the Refresh Interval
     * @param defaultMinBackoff min backoff between checks
     * @return new Refresh Date
     */
    private Instant getNextRefreshCheck(Instant nextRefreshCheck, int attempt, Long interval,
        Long defaultMinBackoff) {
        // The refresh interval is only updated if it is expired.
        if (!Instant.now().isAfter(nextRefreshCheck)) {
            return nextRefreshCheck;
        }

        int durationPeriod = Math.toIntExact(interval);

        Instant now = Instant.now();

        if (durationPeriod <= defaultMinBackoff) {
            return now.plusSeconds(interval);
        }

        return now.plusNanos(
            BackoffTimeCalculator.calculateBackoff(attempt));
    }

}
