// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.spring.cloud.appconfiguration.config.implementation;

import static com.azure.spring.cloud.appconfiguration.config.implementation.AppConfigurationConstants.EMPTY_LABEL;
import static com.azure.spring.cloud.appconfiguration.config.implementation.AppConfigurationConstants.FEATURE_FLAG_PREFIX;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInfo;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;
import org.mockito.MockitoSession;
import org.mockito.quality.Strictness;

import com.azure.core.util.Context;
import com.azure.data.appconfiguration.models.ConfigurationSetting;
import com.azure.data.appconfiguration.models.FeatureFlagConfigurationSetting;
import com.azure.data.appconfiguration.models.FeatureFlagSelector;
import com.azure.data.appconfiguration.models.SettingSelector;
import com.azure.spring.cloud.appconfiguration.config.implementation.AppConfigurationRefreshUtil.RefreshEventData;
import com.azure.spring.cloud.appconfiguration.config.implementation.autofailover.ReplicaLookUp;
import com.azure.spring.cloud.appconfiguration.config.implementation.configuration.WatchedConfigurationSettings;
import com.azure.spring.cloud.appconfiguration.config.implementation.feature.FeatureFlagState;
import com.azure.spring.cloud.appconfiguration.config.implementation.properties.AppConfigurationStoreMonitoring;
import com.azure.spring.cloud.appconfiguration.config.implementation.properties.AppConfigurationStoreMonitoring.AccessToken;
import com.azure.spring.cloud.appconfiguration.config.implementation.properties.AppConfigurationStoreMonitoring.PushNotification;
import com.azure.spring.cloud.appconfiguration.config.implementation.properties.ConfigStore;
import com.azure.spring.cloud.appconfiguration.config.implementation.properties.FeatureFlagKeyValueSelector;
import com.azure.spring.cloud.appconfiguration.config.implementation.properties.FeatureFlagStore;

public class AppConfigurationRefreshUtilTest {

    private static final String KEY_FILTER = "/application/*";

    @Mock
    private AppConfigurationReplicaClient clientMock;

    @Mock
    private AppConfigurationReplicaClientFactory clientFactoryMock;

    @Mock
    private AppConfigurationReplicaClient clientOriginMock;

    @Mock
    private StateHolder currentStateMock;

    @Mock
    private ConnectionManager connectionManagerMock;

    @Mock
    private ReplicaLookUp replicaLookUpMock;

    @Mock
    private Context contextMock;

    private ConfigStore configStore;

    private String endpoint;

    private AppConfigurationRefreshUtil refreshUtil;

    private final List<ConfigurationSetting> watchKeysFeatureFlags = generateFeatureFlagWatchKeys();

    private final AppConfigurationStoreMonitoring monitoring = new AppConfigurationStoreMonitoring();

    private final FeatureFlagStore featureStore = new FeatureFlagStore();

    private MockitoSession session;

    @BeforeEach
    public void setup() {
        session = Mockito.mockitoSession().initMocks(this).strictness(Strictness.STRICT_STUBS).startMocking();
        MockitoAnnotations.openMocks(this);
        configStore = new ConfigStore();

        featureStore.setEnabled(true);

        FeatureFlagKeyValueSelector ffSelect = new FeatureFlagKeyValueSelector().setKeyFilter(FEATURE_FLAG_PREFIX)
            .setLabelFilter(EMPTY_LABEL);
        featureStore.setSelects(List.of(ffSelect));
        configStore.setFeatureFlags(featureStore);

        monitoring.setEnabled(true);
        featureStore.setEnabled(true);

        refreshUtil = new AppConfigurationRefreshUtil(currentStateMock);
    }

    @AfterEach
    public void cleanup() throws Exception {
        MockitoAnnotations.openMocks(this).close();
        session.finishMocking();
    }

    @Test
    public void refreshWithoutTimeWatchKeyConfigStoreNotLoaded(TestInfo testInfo) {
        endpoint = testInfo.getDisplayName() + ".azconfig.io";
        when(clientMock.getEndpoint()).thenReturn(endpoint);
        when(currentStateMock.getLoadState(endpoint)).thenReturn(false);

        assertFalse(AppConfigurationRefreshUtil.refreshStoreCheck(clientMock, endpoint, contextMock, currentStateMock));
        assertFalse(refreshUtil.refreshStoreFeatureFlagCheck(true, clientMock, contextMock));
    }

    @Test
    public void refreshWithoutTimeWatchKeyConfigStoreWatchKeyNotReturned(TestInfo testInfo) {
        endpoint = testInfo.getDisplayName() + ".azconfig.io";
        when(clientMock.getEndpoint()).thenReturn(endpoint);

        List<ConfigurationSetting> watchKeys = generateWatchKeys();
        State newState = new State(watchKeys, Math.toIntExact(Duration.ofMinutes(10).getSeconds()), endpoint);

        // Config Store doesn't return a watch key change.
        when(clientMock.getWatchKey(Mockito.eq(KEY_FILTER), Mockito.eq(EMPTY_LABEL), Mockito.any(Context.class)))
            .thenReturn(watchKeys.get(0));
        when(currentStateMock.getLoadState(endpoint)).thenReturn(true);
        when(currentStateMock.getState(endpoint)).thenReturn(newState);

        assertFalse(AppConfigurationRefreshUtil.refreshStoreCheck(clientMock, endpoint, contextMock, currentStateMock));
        assertFalse(refreshUtil.refreshStoreFeatureFlagCheck(true, clientMock, contextMock));
    }

    @Test
    public void refreshWithoutTimeWatchKeyConfigStoreWatchKeyNoChange(TestInfo testInfo) {
        endpoint = testInfo.getDisplayName() + ".azconfig.io";
        when(clientMock.getEndpoint()).thenReturn(endpoint);

        FeatureFlagState newState = new FeatureFlagState(
            List.of(new WatchedConfigurationSettings(
                new SettingSelector().setKeyFilter(KEY_FILTER).setLabelFilter(EMPTY_LABEL), null)),
            Math.toIntExact(Duration.ofMinutes(10).getSeconds()), endpoint);

        // Config Store does return a watch key change.
        when(clientMock.checkWatchKeys(Mockito.any(SettingSelector.class), Mockito.any(Context.class)))
            .thenReturn(false);
        when(currentStateMock.getStateFeatureFlag(endpoint)).thenReturn(newState);

        assertFalse(AppConfigurationRefreshUtil.refreshStoreCheck(clientMock, endpoint, contextMock, currentStateMock));
        assertFalse(refreshUtil.refreshStoreFeatureFlagCheck(true, clientMock, contextMock));
    }

    @Test
    public void refreshWithoutTimeFeatureFlagDisabled(TestInfo testInfo) {
        endpoint = testInfo.getDisplayName() + ".azconfig.io";
        when(clientMock.getEndpoint()).thenReturn(endpoint);

        configStore.getFeatureFlags().setEnabled(false);

        assertFalse(AppConfigurationRefreshUtil.refreshStoreCheck(clientMock, endpoint, contextMock, currentStateMock));
        assertFalse(refreshUtil.refreshStoreFeatureFlagCheck(true, clientMock, contextMock));
        verify(currentStateMock, times(1)).getLoadState(Mockito.anyString());
    }

    @Test
    public void refreshWithoutTimeFeatureFlagNotLoaded(TestInfo testInfo) {
        endpoint = testInfo.getDisplayName() + ".azconfig.io";
        when(clientMock.getEndpoint()).thenReturn(endpoint);

        configStore.getFeatureFlags().setEnabled(true);

        assertFalse(AppConfigurationRefreshUtil.refreshStoreCheck(clientMock, endpoint, contextMock, currentStateMock));
        assertFalse(refreshUtil.refreshStoreFeatureFlagCheck(true, clientMock, contextMock));
        verify(currentStateMock, times(1)).getLoadState(Mockito.anyString());
    }

    @Test
    public void refreshWithoutTimeFeatureFlagNoChange(TestInfo testInfo) {
        endpoint = testInfo.getDisplayName() + ".azconfig.io";
        when(clientMock.getEndpoint()).thenReturn(endpoint);

        FeatureFlagState newState = new FeatureFlagState(
            List.of(new WatchedConfigurationSettings(
                new SettingSelector().setKeyFilter(KEY_FILTER).setLabelFilter(EMPTY_LABEL), null)),
            Math.toIntExact(Duration.ofMinutes(10).getSeconds()), endpoint);

        // Config Store doesn't return a watch key change.
        when(clientMock.checkWatchKeys(Mockito.any(SettingSelector.class), Mockito.any(Context.class)))
            .thenReturn(false);
        when(currentStateMock.getStateFeatureFlag(endpoint)).thenReturn(newState);

        assertFalse(AppConfigurationRefreshUtil.refreshStoreCheck(clientMock, endpoint, contextMock, currentStateMock));
        assertFalse(refreshUtil.refreshStoreFeatureFlagCheck(true, clientMock, contextMock));
    }

    @Test
    public void refreshWithoutTimeFeatureFlagEtagChanged(TestInfo testInfo) {
        endpoint = testInfo.getDisplayName() + ".azconfig.io";
        when(clientMock.getEndpoint()).thenReturn(endpoint);

        WatchedConfigurationSettings featureFlags = new WatchedConfigurationSettings(new SettingSelector(),
            watchKeysFeatureFlags);
        FeatureFlagState newState = new FeatureFlagState(List.of(featureFlags),
            Math.toIntExact(Duration.ofMinutes(10).getSeconds()), endpoint);

        // Config Store does return a watch key change.
        when(clientMock.checkWatchKeys(Mockito.any(SettingSelector.class), Mockito.any(Context.class)))
            .thenReturn(true);
        when(currentStateMock.getStateFeatureFlag(endpoint)).thenReturn(newState);

        assertFalse(AppConfigurationRefreshUtil.refreshStoreCheck(clientMock, endpoint, contextMock, currentStateMock));
        assertTrue(refreshUtil.refreshStoreFeatureFlagCheck(true, clientMock, contextMock));
    }

    @Test
    public void refreshStoresCheckSettingsTestNotEnabled(TestInfo testInfo) {
        endpoint = testInfo.getDisplayName() + ".azconfig.io";

        when(connectionManagerMock.getMonitoring()).thenReturn(monitoring);
        when(connectionManagerMock.getFeatureFlagStore()).thenReturn(featureStore);
        when(clientFactoryMock.getConnections()).thenReturn(Map.of(endpoint, connectionManagerMock));

        RefreshEventData eventData = refreshUtil.refreshStoresCheck(clientFactoryMock,
            Duration.ofMinutes(10),
            (long) 60, replicaLookUpMock);
        assertFalse(eventData.getDoRefresh());
        verify(clientOriginMock, times(0)).getWatchKey(Mockito.anyString(), Mockito.anyString(),
            Mockito.any(Context.class));
    }

    @Test
    public void refreshStoresCheckSettingsTestNotLoaded(TestInfo testInfo) {
        endpoint = testInfo.getDisplayName() + ".azconfig.io";

        when(connectionManagerMock.getMonitoring()).thenReturn(monitoring);
        when(connectionManagerMock.getFeatureFlagStore()).thenReturn(featureStore);
        when(clientFactoryMock.getConnections()).thenReturn(Map.of(endpoint, connectionManagerMock));

        when(currentStateMock.getLoadState(endpoint)).thenReturn(false);


        RefreshEventData eventData = refreshUtil.refreshStoresCheck(clientFactoryMock,
            Duration.ofMinutes(10), (long) 60, replicaLookUpMock);
        assertFalse(eventData.getDoRefresh());
        verify(clientOriginMock, times(0)).getWatchKey(Mockito.anyString(), Mockito.anyString(),
            Mockito.any(Context.class));
    }

    @Test
    public void refreshStoresCheckSettingsTestNotRefreshTime(TestInfo testInfo) {
        endpoint = testInfo.getDisplayName() + ".azconfig.io";
        setupFeatureFlagLoadBasic();

        // Set up state with WatchedConfigurationSettings and a future refresh time (not expired)
        WatchedConfigurationSettings watchedConfigurationSettings = new WatchedConfigurationSettings(
            new SettingSelector().setKeyFilter(KEY_FILTER).setLabelFilter(EMPTY_LABEL),
            generateWatchKeys());
        // Use a positive duration so the refresh time is in the future
        State state = new State(null, List.of(watchedConfigurationSettings),
            Math.toIntExact(Duration.ofMinutes(10).getSeconds()), endpoint);

        when(currentStateMock.getLoadState(endpoint)).thenReturn(true);
        when(currentStateMock.getState(endpoint)).thenReturn(state);
        when(clientFactoryMock.getNextActiveClient(Mockito.eq(endpoint), Mockito.booleanThat(value -> true)))
            .thenReturn(clientOriginMock);

        RefreshEventData eventData = refreshUtil.refreshStoresCheck(clientFactoryMock,
            Duration.ofMinutes(10),
            (long) 60, replicaLookUpMock);
        assertFalse(eventData.getDoRefresh());
        // Verify that checkWatchKeys is NOT called because refresh time hasn't arrived
        verify(clientOriginMock, times(0)).checkWatchKeys(Mockito.any(SettingSelector.class),
            Mockito.any(Context.class));
        verify(clientOriginMock, times(0)).getWatchKey(Mockito.anyString(), Mockito.anyString(),
            Mockito.any(Context.class));
    }

    @Test
    public void refreshStoresCheckSettingsTestNoChangeDetected(TestInfo testInfo) {
        endpoint = testInfo.getDisplayName() + ".azconfig.io";
        setupFeatureFlagLoad();

        // Set up state with WatchedConfigurationSettings
        WatchedConfigurationSettings watchedConfigurationSettings = new WatchedConfigurationSettings(
            new SettingSelector().setKeyFilter(KEY_FILTER).setLabelFilter(EMPTY_LABEL),
            generateWatchKeys());
        State state = new State(null, List.of(watchedConfigurationSettings),
            Math.toIntExact(Duration.ofMinutes(-1).getSeconds()), endpoint);

        when(currentStateMock.getLoadState(endpoint)).thenReturn(true);
        when(currentStateMock.getState(endpoint)).thenReturn(state);

        when(clientOriginMock.checkWatchKeys(Mockito.any(SettingSelector.class), Mockito.any(Context.class)))
            .thenReturn(false);

        RefreshEventData eventData = refreshUtil.refreshStoresCheck(clientFactoryMock,
            Duration.ofMinutes(10),
            (long) 60, replicaLookUpMock);
        assertFalse(eventData.getDoRefresh());
        ArgumentCaptor<Context> captorParam = ArgumentCaptor.forClass(Context.class);
        verify(clientOriginMock, times(1)).checkWatchKeys(Mockito.any(SettingSelector.class),
            captorParam.capture());
        Context testContext = captorParam.getValue();
        assertTrue((Boolean) testContext.getData("refresh").get());
        assertFalse((Boolean) testContext.getData("PushRefresh").get());
    }

    @Test
    public void refreshStoresCheckSettingsTestRefreshTimeNoChange(TestInfo testInfo) {
        endpoint = testInfo.getDisplayName() + ".azconfig.io";
        setupFeatureFlagLoad();

        // Set up state with WatchedConfigurationSettings
        WatchedConfigurationSettings watchedConfigurationSettings = new WatchedConfigurationSettings(
            new SettingSelector().setKeyFilter(KEY_FILTER).setLabelFilter(EMPTY_LABEL),
            generateWatchKeys());
        State state = new State(null, List.of(watchedConfigurationSettings),
            Math.toIntExact(Duration.ofMinutes(-1).getSeconds()), endpoint);

        when(currentStateMock.getLoadState(endpoint)).thenReturn(true);
        when(currentStateMock.getState(endpoint)).thenReturn(state);

        when(clientOriginMock.checkWatchKeys(Mockito.any(SettingSelector.class), Mockito.any(Context.class)))
            .thenReturn(false);

        RefreshEventData eventData = refreshUtil.refreshStoresCheck(clientFactoryMock,
            Duration.ofMinutes(10), (long) 60, replicaLookUpMock);
        assertFalse(eventData.getDoRefresh());
        verify(clientOriginMock, times(1)).checkWatchKeys(Mockito.any(SettingSelector.class),
            Mockito.any(Context.class));
    }

    @Test
    public void refreshStoresPushRefreshEnabledPrimary(TestInfo testInfo) {
        endpoint = testInfo.getDisplayName() + ".azconfig.io";
        setupFeatureFlagLoad();
        PushNotification pushNotificaiton = new PushNotification();
        AccessToken p1 = new AccessToken();
        p1.setName("fake name");
        p1.setSecret("value");
        pushNotificaiton.setPrimaryToken(p1);
        monitoring.setPushNotification(pushNotificaiton);
        when(connectionManagerMock.getMonitoring()).thenReturn(monitoring);

        // Set up state with WatchedConfigurationSettings
        WatchedConfigurationSettings watchedConfigurationSettings = new WatchedConfigurationSettings(
            new SettingSelector().setKeyFilter(KEY_FILTER).setLabelFilter(EMPTY_LABEL),
            generateWatchKeys());
        State state = new State(null, List.of(watchedConfigurationSettings),
            Math.toIntExact(Duration.ofMinutes(-1).getSeconds()), endpoint);

        when(currentStateMock.getLoadState(endpoint)).thenReturn(true);
        when(currentStateMock.getState(endpoint)).thenReturn(state);

        when(clientOriginMock.checkWatchKeys(Mockito.any(SettingSelector.class), Mockito.any(Context.class)))
            .thenReturn(false);

        RefreshEventData eventData = refreshUtil.refreshStoresCheck(clientFactoryMock,
            Duration.ofMinutes(10), (long) 60, replicaLookUpMock);
        assertFalse(eventData.getDoRefresh());
        ArgumentCaptor<Context> captorParam = ArgumentCaptor.forClass(Context.class);
        verify(clientOriginMock, times(1)).checkWatchKeys(Mockito.any(SettingSelector.class),
            captorParam.capture());
        Context testContext = captorParam.getValue();
        assertTrue((Boolean) testContext.getData("refresh").get());
        assertTrue((Boolean) testContext.getData("PushRefresh").get());
    }

    @Test
    public void refreshStoresPushRefreshEnabledSecondary(TestInfo testInfo) {
        endpoint = testInfo.getDisplayName() + ".azconfig.io";
        setupFeatureFlagLoad();
        PushNotification pushNotificaiton = new PushNotification();
        AccessToken p2 = new AccessToken();
        p2.setName("fake name");
        p2.setSecret("value");
        pushNotificaiton.setSecondaryToken(p2);
        monitoring.setPushNotification(pushNotificaiton);
        when(connectionManagerMock.getMonitoring()).thenReturn(monitoring);

        // Set up state with WatchedConfigurationSettings
        WatchedConfigurationSettings watchedConfigurationSettings = new WatchedConfigurationSettings(
            new SettingSelector().setKeyFilter(KEY_FILTER).setLabelFilter(EMPTY_LABEL),
            generateWatchKeys());
        State state = new State(null, List.of(watchedConfigurationSettings),
            Math.toIntExact(Duration.ofMinutes(-1).getSeconds()), endpoint);

        when(currentStateMock.getLoadState(endpoint)).thenReturn(true);
        when(currentStateMock.getState(endpoint)).thenReturn(state);

        when(clientOriginMock.checkWatchKeys(Mockito.any(SettingSelector.class), Mockito.any(Context.class)))
            .thenReturn(false);

        RefreshEventData eventData = refreshUtil.refreshStoresCheck(clientFactoryMock,
            Duration.ofMinutes(10), (long) 60, replicaLookUpMock);
        assertFalse(eventData.getDoRefresh());
        ArgumentCaptor<Context> captorParam = ArgumentCaptor.forClass(Context.class);
        verify(clientOriginMock, times(1)).checkWatchKeys(Mockito.any(SettingSelector.class),
            captorParam.capture());
        Context testContext = captorParam.getValue();
        assertTrue((Boolean) testContext.getData("refresh").get());
        assertTrue((Boolean) testContext.getData("PushRefresh").get());
    }

    @Test
    public void refreshStoresCheckSettingsTestTriggerRefresh(TestInfo testInfo) {
        endpoint = testInfo.getDisplayName() + ".azconfig.io";
        when(connectionManagerMock.getMonitoring()).thenReturn(monitoring);
        FeatureFlagStore disabledFeatureStore = new FeatureFlagStore();
        disabledFeatureStore.setEnabled(false);
        lenient().when(connectionManagerMock.getFeatureFlagStore()).thenReturn(disabledFeatureStore);
        when(clientFactoryMock.getConnections()).thenReturn(Map.of(endpoint, connectionManagerMock));

        // Refresh Time, trigger refresh
        when(clientFactoryMock.getNextActiveClient(Mockito.eq(endpoint), Mockito.booleanThat(value -> true)))
            .thenReturn(clientOriginMock);

        // Set up state with WatchedConfigurationSettings
        WatchedConfigurationSettings watchedConfigurationSettings = new WatchedConfigurationSettings(
            new SettingSelector().setKeyFilter(KEY_FILTER).setLabelFilter(EMPTY_LABEL),
            generateWatchKeys());
        State state = new State(null, List.of(watchedConfigurationSettings),
            Math.toIntExact(Duration.ofMinutes(-1).getSeconds()), endpoint);

        when(currentStateMock.getLoadState(endpoint)).thenReturn(true);
        when(currentStateMock.getState(endpoint)).thenReturn(state);

        when(clientOriginMock.checkWatchKeys(Mockito.any(SettingSelector.class), Mockito.any(Context.class)))
            .thenReturn(true);

        RefreshEventData eventData = refreshUtil.refreshStoresCheck(clientFactoryMock,
            Duration.ofMinutes(10),
            (long) 60, replicaLookUpMock);
        assertTrue(eventData.getDoRefresh());
        verify(clientOriginMock, times(1)).checkWatchKeys(Mockito.any(SettingSelector.class),
            Mockito.any(Context.class));
        verify(currentStateMock, times(1)).updateStateRefresh(Mockito.any(), Mockito.any());
    }

    @Test
    public void refreshStoresCheckFeatureFlagTestNotLoaded(TestInfo testInfo) {
        endpoint = testInfo.getDisplayName() + ".azconfig.io";
        setupFeatureFlagLoadBasic();

        // Feature flag state is not loaded (null)
        when(currentStateMock.getStateFeatureFlag(endpoint)).thenReturn(null);

        RefreshEventData eventData = refreshUtil.refreshStoresCheck(clientFactoryMock,
            Duration.ofMinutes(10),
            (long) 60, replicaLookUpMock);
        assertFalse(eventData.getDoRefresh());
        // Verify that checkWatchKeys is NOT called because feature flag state is not loaded
        verify(clientOriginMock, times(0)).checkWatchKeys(Mockito.any(SettingSelector.class),
            Mockito.any(Context.class));
        verify(clientOriginMock, times(0)).getWatchKey(Mockito.anyString(), Mockito.anyString(),
            Mockito.any(Context.class));
    }

    @Test
    public void refreshStoresCheckFeatureFlagTestNotRefreshTime(TestInfo testInfo) {
        endpoint = testInfo.getDisplayName() + ".azconfig.io";
        setupFeatureFlagLoadBasic();

        // Set up feature flag state with a future refresh time (not expired)
        WatchedConfigurationSettings featureFlags = new WatchedConfigurationSettings(
            new SettingSelector().setKeyFilter(FEATURE_FLAG_PREFIX).setLabelFilter(EMPTY_LABEL),
            watchKeysFeatureFlags);
        // Use a positive duration so the refresh time is in the future
        FeatureFlagState ffState = new FeatureFlagState(List.of(featureFlags),
            Math.toIntExact(Duration.ofMinutes(10).getSeconds()), endpoint);

        when(currentStateMock.getStateFeatureFlag(endpoint)).thenReturn(ffState);
        when(clientFactoryMock.getNextActiveClient(Mockito.eq(endpoint), Mockito.booleanThat(value -> true)))
            .thenReturn(clientOriginMock);

        RefreshEventData eventData = refreshUtil.refreshStoresCheck(clientFactoryMock,
            Duration.ofMinutes(10),
            (long) 60, replicaLookUpMock);
        assertFalse(eventData.getDoRefresh());
        // Verify that checkWatchKeys is NOT called because refresh time hasn't arrived
        verify(clientOriginMock, times(0)).checkWatchKeys(Mockito.any(SettingSelector.class),
            Mockito.any(Context.class));
        verify(clientOriginMock, times(0)).getWatchKey(Mockito.anyString(), Mockito.anyString(),
            Mockito.any(Context.class));
    }

    @Test
    public void refreshStoresCheckFeatureFlagTestNoChange(TestInfo testInfo) {
        endpoint = testInfo.getDisplayName() + ".azconfig.io";
        setupFeatureFlagLoad();

        // Set up feature flag state so it can be checked
        WatchedConfigurationSettings featureFlags = new WatchedConfigurationSettings(
            new SettingSelector().setKeyFilter(FEATURE_FLAG_PREFIX).setLabelFilter(EMPTY_LABEL),
            watchKeysFeatureFlags);
        FeatureFlagState ffState = new FeatureFlagState(List.of(featureFlags),
            Math.toIntExact(Duration.ofMinutes(-1).getSeconds()), endpoint);

        when(currentStateMock.getLoadState(endpoint)).thenReturn(true);
        when(currentStateMock.getStateFeatureFlag(endpoint)).thenReturn(ffState);
        when(clientOriginMock.checkWatchKeys(Mockito.any(), Mockito.any(Context.class))).thenReturn(false);

        RefreshEventData eventData = refreshUtil.refreshStoresCheck(clientFactoryMock,
            Duration.ofMinutes(10), (long) 60, replicaLookUpMock);
        assertFalse(eventData.getDoRefresh());
        verify(currentStateMock, times(1)).updateFeatureFlagStateRefresh(Mockito.any(), Mockito.any());
    }

    @Test
    public void refreshStoresCheckFeatureFlagTestTriggerRefresh(TestInfo testInfo) {
        endpoint = testInfo.getDisplayName() + ".azconfig.io";
        setupFeatureFlagLoad();

        // Set up feature flag state so it can be checked
        WatchedConfigurationSettings featureFlags = new WatchedConfigurationSettings(
            new SettingSelector().setKeyFilter(FEATURE_FLAG_PREFIX).setLabelFilter(EMPTY_LABEL),
            watchKeysFeatureFlags);
        FeatureFlagState ffState = new FeatureFlagState(List.of(featureFlags),
            Math.toIntExact(Duration.ofMinutes(-1).getSeconds()), endpoint);

        when(currentStateMock.getLoadState(endpoint)).thenReturn(true);
        when(currentStateMock.getStateFeatureFlag(endpoint)).thenReturn(ffState);
        when(clientOriginMock.checkWatchKeys(Mockito.any(), Mockito.any(Context.class))).thenReturn(true);

        RefreshEventData eventData = refreshUtil.refreshStoresCheck(clientFactoryMock,
            Duration.ofMinutes(10), (long) 60, replicaLookUpMock);
        assertTrue(eventData.getDoRefresh());
        verify(clientOriginMock, times(0)).getWatchKey(Mockito.anyString(), Mockito.anyString(),
            Mockito.any(Context.class));
    }

    @Test
    public void refreshStoresCheckDedicatedFeatureFlagTestTriggerRefresh(TestInfo testInfo) {
        endpoint = testInfo.getDisplayName() + ".azconfig.io";
        setupFeatureFlagLoad();

        FeatureFlagState ffState = new FeatureFlagState(List.of(),
            List.of(new FeatureFlagSelector().setNameFilter("Beta*")),
            Math.toIntExact(Duration.ofMinutes(-1).getSeconds()), endpoint);

        when(currentStateMock.getLoadState(endpoint)).thenReturn(true);
        when(currentStateMock.getStateFeatureFlag(endpoint)).thenReturn(ffState);
        when(clientOriginMock.checkFeatureFlagWatch(Mockito.any(FeatureFlagSelector.class),
            Mockito.any(Context.class))).thenReturn(true);

        RefreshEventData eventData = refreshUtil.refreshStoresCheck(clientFactoryMock,
            Duration.ofMinutes(10), (long) 60, replicaLookUpMock);

        assertTrue(eventData.getDoRefresh());
        verify(clientOriginMock).checkFeatureFlagWatch(Mockito.any(FeatureFlagSelector.class),
            Mockito.any(Context.class));
    }

    @Test
    public void minRefreshPeriodTest() {
        when(currentStateMock.getNextForcedRefresh()).thenReturn(Instant.now().minusSeconds(600));
        RefreshEventData eventData = refreshUtil.refreshStoresCheck(clientFactoryMock,
            Duration.ofMinutes(1), (long) 0, replicaLookUpMock);
        assertTrue(eventData.getDoRefresh());
        assertEquals("Minimum refresh period reached. Refreshing configurations.", eventData.getMessage());
    }

    private void setupFeatureFlagLoad() {
        setupFeatureFlagLoadBasic();
        when(clientFactoryMock.getNextActiveClient(Mockito.eq(endpoint), Mockito.booleanThat(value -> true)))
            .thenReturn(clientOriginMock);
    }

    private void setupFeatureFlagLoadBasic() {
        when(connectionManagerMock.getMonitoring()).thenReturn(monitoring);
        when(connectionManagerMock.getFeatureFlagStore()).thenReturn(featureStore);
        when(clientFactoryMock.getConnections()).thenReturn(Map.of(endpoint, connectionManagerMock));
    }

    private List<ConfigurationSetting> generateWatchKeys() {
        List<ConfigurationSetting> watchKeys = new ArrayList<>();

        ConfigurationSetting currentWatchKey = new ConfigurationSetting().setKey(KEY_FILTER).setLabel(EMPTY_LABEL)
            .setETag("current");

        watchKeys.add(currentWatchKey);
        return watchKeys;
    }

    private List<ConfigurationSetting> generateFeatureFlagWatchKeys() {
        List<ConfigurationSetting> watchKeys = new ArrayList<>();

        FeatureFlagConfigurationSetting currentWatchKey = new FeatureFlagConfigurationSetting("Alpha", false)
            .setETag("current").setLabel(EMPTY_LABEL);
        watchKeys.add(currentWatchKey);
        return watchKeys;
    }

    @Test
    public void refreshAllWithWatchedConfigurationSettingsTest(TestInfo testInfo) {
        // Test that when refreshAll is enabled, watched configuration settings are used instead of watch keys
        endpoint = testInfo.getDisplayName() + ".azconfig.io";

        when(connectionManagerMock.getMonitoring()).thenReturn(monitoring);
        FeatureFlagStore disabledFeatureStore = new FeatureFlagStore();
        disabledFeatureStore.setEnabled(false);
        lenient().when(connectionManagerMock.getFeatureFlagStore()).thenReturn(disabledFeatureStore);
        when(clientFactoryMock.getConnections()).thenReturn(Map.of(endpoint, connectionManagerMock));
        when(clientFactoryMock.getNextActiveClient(Mockito.eq(endpoint), Mockito.booleanThat(value -> true)))
            .thenReturn(clientOriginMock);

        // Set up state with WatchedConfigurationSettings
        WatchedConfigurationSettings watchedConfigurationSettings = new WatchedConfigurationSettings(
            new SettingSelector().setKeyFilter(KEY_FILTER).setLabelFilter(EMPTY_LABEL),
            generateWatchKeys());
        State state = new State(null, List.of(watchedConfigurationSettings),
            Math.toIntExact(Duration.ofMinutes(-1).getSeconds()), endpoint);

        when(currentStateMock.getLoadState(endpoint)).thenReturn(true);
        when(currentStateMock.getState(endpoint)).thenReturn(state);
        when(clientOriginMock.checkWatchKeys(Mockito.any(SettingSelector.class), Mockito.any(Context.class)))
            .thenReturn(true);

        RefreshEventData eventData = refreshUtil.refreshStoresCheck(
            clientFactoryMock, Duration.ofMinutes(10), (long) 60, replicaLookUpMock);

        assertTrue(eventData.getDoRefresh());
        // Verify checkWatchKeys is called (watched configuration settings path)
        verify(clientOriginMock, times(1)).checkWatchKeys(Mockito.any(SettingSelector.class),
            Mockito.any(Context.class));
        // Verify getWatchKey is NOT called (traditional watch key path)
        verify(clientOriginMock, times(0)).getWatchKey(Mockito.anyString(), Mockito.anyString(),
            Mockito.any(Context.class));
    }

    @Test
    public void refreshAllWithNullWatchKeysTest(TestInfo testInfo) {
        // Test that when refreshAll is enabled with null watchKeys, watched configuration settings are still used
        endpoint = testInfo.getDisplayName() + ".azconfig.io";

        when(connectionManagerMock.getMonitoring()).thenReturn(monitoring);
        FeatureFlagStore disabledFeatureStore = new FeatureFlagStore();
        disabledFeatureStore.setEnabled(false);
        when(connectionManagerMock.getFeatureFlagStore()).thenReturn(disabledFeatureStore);
        when(clientFactoryMock.getConnections()).thenReturn(Map.of(endpoint, connectionManagerMock));
        when(clientFactoryMock.getNextActiveClient(Mockito.eq(endpoint), Mockito.booleanThat(value -> true)))
            .thenReturn(clientOriginMock);

        // Set up state with null watch keys but valid watched configuration settings
        WatchedConfigurationSettings watchedConfigurationSettings = new WatchedConfigurationSettings(
            new SettingSelector().setKeyFilter(KEY_FILTER).setLabelFilter(EMPTY_LABEL), null);
        State state = new State(null, List.of(watchedConfigurationSettings),
            Math.toIntExact(Duration.ofMinutes(-1).getSeconds()), endpoint);

        when(clientOriginMock.checkWatchKeys(Mockito.any(SettingSelector.class), Mockito.any(Context.class)))
            .thenReturn(false);

        when(currentStateMock.getLoadState(endpoint)).thenReturn(true);
        when(currentStateMock.getState(endpoint)).thenReturn(state);

        RefreshEventData eventData = refreshUtil.refreshStoresCheck(
            clientFactoryMock, Duration.ofMinutes(10), (long) 60, replicaLookUpMock);

        // No change detected, so should not refresh
        assertFalse(eventData.getDoRefresh());
        verify(clientOriginMock, times(1)).checkWatchKeys(Mockito.any(SettingSelector.class),
            Mockito.any(Context.class));
    }

    @Test
    public void watchedConfigurationSettingsNoChangeTest(TestInfo testInfo) {
        // Test that watched configuration settings correctly detect no change
        endpoint = testInfo.getDisplayName() + ".azconfig.io";

        when(connectionManagerMock.getMonitoring()).thenReturn(monitoring);
        FeatureFlagStore disabledFeatureStore = new FeatureFlagStore();
        disabledFeatureStore.setEnabled(false);
        when(connectionManagerMock.getFeatureFlagStore()).thenReturn(disabledFeatureStore);
        when(clientFactoryMock.getConnections()).thenReturn(Map.of(endpoint, connectionManagerMock));
        when(clientFactoryMock.getNextActiveClient(Mockito.eq(endpoint), Mockito.booleanThat(value -> true)))
            .thenReturn(clientOriginMock);

        WatchedConfigurationSettings watchedConfigurationSettings = new WatchedConfigurationSettings(
            new SettingSelector().setKeyFilter(KEY_FILTER).setLabelFilter(EMPTY_LABEL),
            generateWatchKeys());
        State state = new State(null, List.of(watchedConfigurationSettings),
            Math.toIntExact(Duration.ofMinutes(-1).getSeconds()), endpoint);

        // Return false indicating no changes detected
        when(clientOriginMock.checkWatchKeys(Mockito.any(SettingSelector.class), Mockito.any(Context.class)))
            .thenReturn(false);

        when(currentStateMock.getLoadState(endpoint)).thenReturn(true);
        when(currentStateMock.getState(endpoint)).thenReturn(state);

        RefreshEventData eventData = refreshUtil.refreshStoresCheck(
            clientFactoryMock, Duration.ofMinutes(10), (long) 60, replicaLookUpMock);

        assertFalse(eventData.getDoRefresh());
        verify(currentStateMock, times(1)).updateStateRefresh(Mockito.any(), Mockito.any());
    }

    @Test
    public void watchedConfigurationSettingsWithChangeDetectedTest(TestInfo testInfo) {
        // Test that watched configuration settings correctly detect changes
        endpoint = testInfo.getDisplayName() + ".azconfig.io";

        when(connectionManagerMock.getMonitoring()).thenReturn(monitoring);
        FeatureFlagStore disabledFeatureStore = new FeatureFlagStore();
        disabledFeatureStore.setEnabled(false);
        when(clientFactoryMock.getConnections()).thenReturn(Map.of(endpoint, connectionManagerMock));
        when(clientFactoryMock.getNextActiveClient(Mockito.eq(endpoint), Mockito.booleanThat(value -> true)))
            .thenReturn(clientOriginMock);

        WatchedConfigurationSettings watchedConfigurationSettings = new WatchedConfigurationSettings(
            new SettingSelector().setKeyFilter(KEY_FILTER).setLabelFilter(EMPTY_LABEL),
            generateWatchKeys());
        State state = new State(null, List.of(watchedConfigurationSettings),
            Math.toIntExact(Duration.ofMinutes(-1).getSeconds()), endpoint);

        // Return true indicating changes detected
        when(clientOriginMock.checkWatchKeys(Mockito.any(SettingSelector.class), Mockito.any(Context.class)))
            .thenReturn(true);

        when(currentStateMock.getLoadState(endpoint)).thenReturn(true);
        when(currentStateMock.getState(endpoint)).thenReturn(state);

        RefreshEventData eventData = refreshUtil.refreshStoresCheck(
            clientFactoryMock, Duration.ofMinutes(10), (long) 60, replicaLookUpMock);

        assertTrue(eventData.getDoRefresh());
    }
}
