// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.spring.cloud.appconfiguration.config.implementation;

import java.io.UncheckedIOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.springframework.util.StringUtils;

import com.azure.core.exception.HttpResponseException;
import com.azure.core.http.HttpHeaderName;
import com.azure.core.http.MatchConditions;
import com.azure.core.http.rest.PagedIterable;
import com.azure.core.http.rest.PagedResponse;
import com.azure.core.util.Context;
import com.azure.data.appconfiguration.ConfigurationClient;
import com.azure.data.appconfiguration.models.ConfigurationSetting;
import com.azure.data.appconfiguration.models.FeatureFlag;
import com.azure.data.appconfiguration.models.FeatureFlagSelector;
import com.azure.data.appconfiguration.models.ConfigurationSnapshot;
import com.azure.data.appconfiguration.models.SettingSelector;
import com.azure.data.appconfiguration.models.SnapshotComposition;
import com.azure.spring.cloud.appconfiguration.config.implementation.configuration.WatchedConfigurationSettings;
import com.azure.spring.cloud.appconfiguration.config.implementation.http.policy.TracingInfo;

import io.netty.handler.codec.http.HttpResponseStatus;

/**
 * Client for connecting to App Configuration when multiple replicas are in use.
 * 
 * The client automatically retries retryable HTTP errors (429, 408, 5xx) and implements backoff logic to prevent
 * overwhelming failing replicas.
 */
class AppConfigurationReplicaClient {
    private static final long INITIAL_BACKOFF_OFFSET_MS = 1L;

    /** HTTP status code for "Not Modified" responses */
    private static final int HTTP_NOT_MODIFIED = 304;

    private final String endpoint;

    private final String originClient;

    private final ConfigurationClient client;

    private final com.azure.data.appconfiguration.FeatureFlagClient featureFlagClient;

    private final TracingInfo tracingInfo;

    private Instant backoffEndTime;

    private int failedAttempts;

    /**
     * Holds Configuration Client and info needed to manage backoff.
     * @param endpoint client endpoint
     * @param originClient origin client identifier
     * @param client Configuration Client to App Configuration store
     * @param tracingInfo tracing info for this client
     */
    AppConfigurationReplicaClient(String endpoint, String originClient, ConfigurationClient client,
        TracingInfo tracingInfo) {
        this(endpoint, originClient, client, null, tracingInfo);
    }

    /**
     * Holds configuration and dedicated feature flag clients and info needed to manage backoff.
     * @param endpoint client endpoint
     * @param originClient origin client identifier
     * @param client Configuration Client to App Configuration store
     * @param featureFlagClient client for dedicated feature flag resources, if enabled
     * @param tracingInfo tracing info for this client
     */
    AppConfigurationReplicaClient(String endpoint, String originClient, ConfigurationClient client,
        com.azure.data.appconfiguration.FeatureFlagClient featureFlagClient, TracingInfo tracingInfo) {
        this.endpoint = endpoint;
        this.originClient = originClient;
        this.client = client;
        this.featureFlagClient = featureFlagClient;
        this.tracingInfo = tracingInfo;
        this.backoffEndTime = Instant.now().minusMillis(INITIAL_BACKOFF_OFFSET_MS);
        this.failedAttempts = 0;
    }

    /**
     * @return backOffEndTime
     */
    Instant getBackoffEndTime() {
        return backoffEndTime;
    }

    /**
     * Updates the backoff time and increases the number of failed attempts.
     * @param backoffEndTime next time this client can be used.
     */
    void updateBackoffEndTime(Instant backoffEndTime) {
        this.backoffEndTime = backoffEndTime;
        this.failedAttempts += 1;
    }

    /**
     * @return number of failed attempts
     */
    int getFailedAttempts() {
        return failedAttempts;
    }

    /**
     * @return endpoint
     */
    String getEndpoint() {
        return endpoint;
    }

    /**
     * @return originClient
     */
    String getOriginClient() {
        return originClient;
    }

    /**
     * @return tracingInfo for this client
     */
    TracingInfo getTracingInfo() {
        return tracingInfo;
    }

    /**
     * Gets the Configuration Setting for the given config store that match the Setting Selector criteria. Follows
     * retry-after-ms header.
     *
     * @param key String value of the watch key
     * @param label String value of the watch key, use \0 for null.
     * @param context Azure SDK context for request correlation
     * @return The first returned configuration.
     * @throws HttpResponseException if the request fails
     */
    ConfigurationSetting getWatchKey(String key, String label, Context context)
        throws HttpResponseException {
        try {
            ConfigurationSetting selector = new ConfigurationSetting().setKey(key).setLabel(label);
            ConfigurationSetting watchKey = NormalizeNull
                .normalizeNullLabel(
                    client.getConfigurationSettingWithResponse(selector, null, false, context).getValue());
            this.failedAttempts = 0;
            return watchKey;
        } catch (HttpResponseException e) {
            throw handleHttpResponseException(e);
        } catch (UncheckedIOException e) {
            throw new AppConfigurationStatusException(e.getMessage(), null, null);
        }
    }

    /**
     * Gets a list of Configuration Settings from the given config store that match the Setting Selector criteria.
     *
     * @param settingSelector Information on which setting to pull. i.e. number of results, key value...
     * @param context Azure SDK context for request correlation
     * @return List of Configuration Settings.
     * @throws HttpResponseException if the request fails
     */
    List<ConfigurationSetting> listSettings(SettingSelector settingSelector, Context context)
        throws HttpResponseException {
        List<ConfigurationSetting> configurationSettings = new ArrayList<>();
        try {
            PagedIterable<ConfigurationSetting> settings = client.listConfigurationSettings(settingSelector, context);
            settings.forEach(setting -> {
                configurationSettings.add(NormalizeNull.normalizeNullLabel(setting));
            });
            // Needs to happen after or we don't know if the request succeeded or failed.
            this.failedAttempts = 0;
            return configurationSettings;
        } catch (HttpResponseException e) {
            throw handleHttpResponseException(e);
        } catch (UncheckedIOException e) {
            throw new AppConfigurationStatusException(e.getMessage(), null, null);
        }
    }

    /**
     * Lists configuration settings page by page, capturing ETags for collection-based refresh monitoring.
     *
     * @param settingSelector selector criteria for configuration settings
     * @param context Azure SDK context for request correlation
     * @return WatchedConfigurationSettings containing the retrieved settings and match conditions
     * @throws HttpResponseException if the request fails
     */
    WatchedConfigurationSettings listSettingsByPage(SettingSelector settingSelector, Context context) {
        List<ConfigurationSetting> configurationSettings = new ArrayList<>();
        List<MatchConditions> checks = new ArrayList<>();
        try {
            client.listConfigurationSettings(settingSelector, context).streamByPage().forEach(pagedResponse -> {
                checks.add(
                    new MatchConditions().setIfNoneMatch(pagedResponse.getHeaders().getValue(HttpHeaderName.ETAG)));
                for (ConfigurationSetting setting : pagedResponse.getValue()) {
                    configurationSettings.add(NormalizeNull.normalizeNullLabel(setting));
                }
            });

            // Needs to happen after or we don't know if the request succeeded or failed.
            this.failedAttempts = 0;
            settingSelector.setMatchConditions(checks);
            return new WatchedConfigurationSettings(settingSelector, configurationSettings);
        } catch (HttpResponseException e) {
            throw handleHttpResponseException(e);
        } catch (UncheckedIOException e) {
            throw new AppConfigurationStatusException(e.getMessage(), null, null);
        }
    }

    /**
     * Lists dedicated feature flags page by page and captures ETags for refresh monitoring.
     *
     * @param selector selector criteria for dedicated feature flags
     * @param context Azure SDK context for request correlation
     * @return the retrieved feature flags and page match conditions
     * @throws HttpResponseException if the request fails
     */
    List<FeatureFlag> listFeatureFlagsByPage(FeatureFlagSelector selector, Context context) {
        List<FeatureFlag> featureFlags = new ArrayList<>();
        List<MatchConditions> checks = new ArrayList<>();
        try {
            featureFlagClient.listFeatureFlags(selector, context).streamByPage().forEach(pagedResponse -> {
                checks.add(
                    new MatchConditions().setIfNoneMatch(pagedResponse.getHeaders().getValue(HttpHeaderName.ETAG)));
                if (pagedResponse.getValue() != null) {
                    featureFlags.addAll(pagedResponse.getValue());
                }
            });

            this.failedAttempts = 0;
            selector.setMatchConditions(checks);
            return featureFlags;
        } catch (HttpResponseException e) {
            throw handleHttpResponseException(e);
        } catch (UncheckedIOException e) {
            throw new AppConfigurationStatusException(e.getMessage(), null, null);
        }
    }

    /**
     * Lists configuration settings from a specific snapshot.
     * 
     * @param snapshotName the name of the snapshot to retrieve settings from
     * @param context Azure SDK context for request correlation
     * @return list of configuration settings from the snapshot
     * @throws IllegalArgumentException if the snapshot is not of type KEY
     * @throws HttpResponseException if the request fails
     */
    List<ConfigurationSetting> listSettingSnapshot(String snapshotName, Context context) {
        List<ConfigurationSetting> configurationSettings = new ArrayList<>();
        try {
            // Because Spring always refreshes all we still have to load snapshots on refresh to build the property
            // sources.
            ConfigurationSnapshot snapshot = client.getSnapshotWithResponse(snapshotName, null, context).getValue();
            if (!SnapshotComposition.KEY.equals(snapshot.getSnapshotComposition())) {
                throw new IllegalArgumentException("Snapshot " + snapshotName + " needs to be of type Key.");
            }

            PagedIterable<ConfigurationSetting> settings
                = client.listConfigurationSettingsForSnapshot(snapshotName, null, context);
            this.failedAttempts = 0;
            settings.forEach(setting -> configurationSettings.add(NormalizeNull.normalizeNullLabel(setting)));
            return configurationSettings;
        } catch (HttpResponseException e) {
            throw handleHttpResponseException(e);
        } catch (UncheckedIOException e) {
            throw new AppConfigurationStatusException(e.getMessage(), null, null);
        }
    }

    /**
     * Checks if any watched configuration settings have been modified by comparing ETags.
     *
     * @param settingSelector selector with match conditions to check for modifications
     * @param context Azure SDK context for request correlation
     * @return true if any settings have been modified, false otherwise
     * @throws HttpResponseException if the request fails
     */
    boolean checkWatchKeys(SettingSelector settingSelector, Context context) {
        try {
            List<PagedResponse<ConfigurationSetting>> results = client
                .listConfigurationSettings(settingSelector, context)
                .streamByPage().filter(pagedResponse -> pagedResponse.getStatusCode() != HTTP_NOT_MODIFIED).toList();
            this.failedAttempts = 0;
            return !results.isEmpty();
        } catch (HttpResponseException e) {
            throw handleHttpResponseException(e);
        } catch (UncheckedIOException e) {
            throw new AppConfigurationStatusException(e.getMessage(), null, null);
        }
    }

    /**
     * Checks whether dedicated feature flags matching the selector have changed.
     *
     * @param selector selector with page match conditions from the previous load
     * @param context Azure SDK context for request correlation
     * @return {@code true} if any page has changed
     * @throws HttpResponseException if the request fails
     */
    boolean checkFeatureFlagWatch(FeatureFlagSelector selector, Context context) {
        try {
            boolean changed = featureFlagClient.listFeatureFlags(selector, context)
                .streamByPage()
                .anyMatch(pagedResponse -> pagedResponse.getStatusCode() != HTTP_NOT_MODIFIED);
            this.failedAttempts = 0;
            return changed;
        } catch (HttpResponseException e) {
            throw handleHttpResponseException(e);
        } catch (UncheckedIOException e) {
            throw new AppConfigurationStatusException(e.getMessage(), null, null);
        }
    }

    /**
     * Update the sync token for a client store.
     * @param syncToken the sync token.
     */
    void updateSyncToken(String syncToken) {
        if (StringUtils.hasText(syncToken)) {
            // Dedicated feature flags do not support push refresh, so only update the configuration client.
            client.updateSyncToken(syncToken);
        }
    }

    /**
     * Handles HTTP response exceptions by determining if they are retryable.
     * 
     * @param e the HTTP response exception to handle
     * @return an AppConfigurationStatusException for retryable errors, or the original exception for non-retryable
     * errors
     */
    private HttpResponseException handleHttpResponseException(HttpResponseException e) {
        if (e.getResponse() != null) {
            int statusCode = e.getResponse().getStatusCode();

            if (statusCode == HttpResponseStatus.TOO_MANY_REQUESTS.code()
                || statusCode == HttpResponseStatus.REQUEST_TIMEOUT.code()
                || statusCode >= HttpResponseStatus.INTERNAL_SERVER_ERROR.code()) {
                return new AppConfigurationStatusException(e.getMessage(), e.getResponse(), e.getValue());
            }
        }
        return e;
    }

}
