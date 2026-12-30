// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.spring.cloud.appconfiguration.config.implementation;

import static com.azure.spring.cloud.appconfiguration.config.implementation.AppConfigurationConstants.EMPTY_LABEL;
import static com.azure.spring.cloud.appconfiguration.config.implementation.AppConfigurationConstants.FEATURE_FLAG_CONTENT_TYPE;
import static com.azure.spring.cloud.appconfiguration.config.implementation.TestConstants.TEST_CONN_STRING;
import static com.azure.spring.cloud.appconfiguration.config.implementation.TestConstants.TEST_KEY_1;
import static com.azure.spring.cloud.appconfiguration.config.implementation.TestConstants.TEST_KEY_2;
import static com.azure.spring.cloud.appconfiguration.config.implementation.TestConstants.TEST_KEY_3;
import static com.azure.spring.cloud.appconfiguration.config.implementation.TestConstants.TEST_LABEL_1;
import static com.azure.spring.cloud.appconfiguration.config.implementation.TestConstants.TEST_LABEL_2;
import static com.azure.spring.cloud.appconfiguration.config.implementation.TestConstants.TEST_LABEL_3;
import static com.azure.spring.cloud.appconfiguration.config.implementation.TestConstants.TEST_SLASH_KEY;
import static com.azure.spring.cloud.appconfiguration.config.implementation.TestConstants.TEST_SLASH_VALUE;
import static com.azure.spring.cloud.appconfiguration.config.implementation.TestConstants.TEST_STORE_NAME;
import static com.azure.spring.cloud.appconfiguration.config.implementation.TestConstants.TEST_VALUE_1;
import static com.azure.spring.cloud.appconfiguration.config.implementation.TestConstants.TEST_VALUE_2;
import static com.azure.spring.cloud.appconfiguration.config.implementation.TestConstants.TEST_VALUE_3;
import static com.azure.spring.cloud.appconfiguration.config.implementation.TestUtils.createItem;
import static com.azure.spring.cloud.appconfiguration.config.implementation.TestUtils.createItemFeatureFlag;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;
import org.mockito.MockitoSession;
import org.mockito.quality.Strictness;
import org.springframework.boot.context.properties.source.InvalidConfigurationPropertyValueException;

import com.azure.core.exception.HttpResponseException;
import com.azure.core.http.HttpResponse;
import com.azure.core.util.Context;
import com.azure.data.appconfiguration.models.ConfigurationSetting;
import com.azure.data.appconfiguration.models.FeatureFlagConfigurationSetting;
import com.azure.data.appconfiguration.models.SecretReferenceConfigurationSetting;
import com.azure.data.appconfiguration.models.SettingSelector;
import com.azure.security.keyvault.secrets.models.KeyVaultSecret;
import com.azure.spring.cloud.appconfiguration.config.implementation.http.policy.TracingInfo;
import com.azure.spring.cloud.appconfiguration.config.implementation.properties.AppConfigurationKeyValueSelector;
import com.azure.spring.cloud.appconfiguration.config.implementation.properties.AppConfigurationProperties;
import com.azure.spring.cloud.appconfiguration.config.implementation.stores.AppConfigurationSecretClientManager;

public class AppConfigurationApplicationSettingPropertySourceTest {

    private static final String EMPTY_CONTENT_TYPE = "";

    private static final String JSON_CONTENT_TYPE = "application/json";

    private static final String SNAPSHOT_REF_CONTENT_TYPE
        = "application/json; profile=\"https://azconfig.io/mime-profiles/snapshot-ref\"; charset=utf-8";

    private static final AppConfigurationProperties TEST_PROPS = new AppConfigurationProperties();

    private static final String KEY_FILTER = "/foo/";

    private static final ConfigurationSetting ITEM_1 = createItem(KEY_FILTER, TEST_KEY_1, TEST_VALUE_1, TEST_LABEL_1,
        EMPTY_CONTENT_TYPE);

    private static final ConfigurationSetting ITEM_2 = createItem(KEY_FILTER, TEST_KEY_2, TEST_VALUE_2, TEST_LABEL_2,
        EMPTY_CONTENT_TYPE);

    private static final ConfigurationSetting ITEM_3 = createItem(KEY_FILTER, TEST_KEY_3, TEST_VALUE_3, TEST_LABEL_3,
        EMPTY_CONTENT_TYPE);

    private static final ConfigurationSetting ITEM_NULL = createItem(KEY_FILTER, TEST_KEY_3, TEST_VALUE_3, TEST_LABEL_3,
        null);

    private static final ConfigurationSetting ITEM_INVALID_JSON = createItem(KEY_FILTER, TEST_KEY_3, TEST_VALUE_3,
        TEST_LABEL_3,
        JSON_CONTENT_TYPE);
    
    private static final FeatureFlagConfigurationSetting FEATURE_FLAG = createItemFeatureFlag("Beta",  "/0");

    private List<ConfigurationSetting> testItems = new ArrayList<>();

    private AppConfigurationApplicationSettingPropertySource propertySource;

    @Mock
    private AppConfigurationReplicaClient clientMock;

    @Mock
    private AppConfigurationKeyVaultClientFactory keyVaultClientFactoryMock;

    @Mock
    private List<ConfigurationSetting> configurationListMock;
    
    @Mock
    private Context contextMock;
    
    @Mock
    private FeatureFlagClient featureFlagClientMock;

    private MockitoSession session;

    @BeforeAll
    public static void setup() {
        TestUtils.addStore(TEST_PROPS, TEST_STORE_NAME, TEST_CONN_STRING, KEY_FILTER);
    }

    @BeforeEach
    public void init() {
        session = Mockito.mockitoSession().initMocks(this).strictness(Strictness.STRICT_STUBS).startMocking();

        MockitoAnnotations.openMocks(this);

        when(clientMock.getTracingInfo()).thenReturn(Mockito.mock(TracingInfo.class));

        testItems = new ArrayList<>();
        testItems.add(ITEM_1);
        testItems.add(ITEM_2);
        testItems.add(ITEM_3);
        testItems.add(FEATURE_FLAG);

        String[] labelFilter = { "\0" };

        propertySource = new AppConfigurationApplicationSettingPropertySource(TEST_STORE_NAME, clientMock,
            keyVaultClientFactoryMock, KEY_FILTER, labelFilter, null, featureFlagClientMock);
    }

    @AfterEach
    public void cleanup() throws Exception {
        MockitoAnnotations.openMocks(this).close();
        session.finishMocking();
    }

    @Test
    public void testPropCanBeInitAndQueried() throws IOException {
        when(configurationListMock.iterator()).thenReturn(testItems.iterator());
        when(clientMock.listSettings(Mockito.any(), Mockito.any(Context.class))).thenReturn(configurationListMock)
            .thenReturn(configurationListMock);

        propertySource.initProperties(null, contextMock);

        String[] keyNames = propertySource.getPropertyNames();
        String[] expectedKeyNames = testItems.stream().filter(config -> !(config instanceof FeatureFlagConfigurationSetting))
            .map(t -> t.getKey().substring(KEY_FILTER.length())).toArray(String[]::new);

        assertThat(keyNames).containsExactlyInAnyOrder(expectedKeyNames);

        assertThat(propertySource.getProperty(TEST_KEY_1)).isEqualTo(TEST_VALUE_1);
        assertThat(propertySource.getProperty(TEST_KEY_2)).isEqualTo(TEST_VALUE_2);
        assertThat(propertySource.getProperty(TEST_KEY_3)).isEqualTo(TEST_VALUE_3);
    }

    @ParameterizedTest
    @CsvSource(value = {
        "dev,prod|prod|dev|dev,prod",
        ",prod|prod|NO_LABEL|NO_LABEL,prod",
        "prod,|NO_LABEL|NO_LABEL|prod,NO_LABEL",
        "dev,prod,dev|dev|dev|dev,prod,dev",
        "prod,dev,prod|prod|dev|prod,dev,prod",
        "null|prod|dev|dev,prod",
        "''|NO_LABEL|NO_LABEL|NO_LABEL"
    }, delimiter = '|', nullValues = "null")
    public void lastConfiguredLabelWins(String labelFilter, String expectedLabel, String expectedFallback,
        String expectedLoadOrder) {
        String[] labels = new AppConfigurationKeyValueSelector().setLabelFilter(labelFilter)
            .getLabelFilter(List.of("dev", "prod"));
        AppConfigurationApplicationSettingPropertySource source = new AppConfigurationApplicationSettingPropertySource(
            TEST_STORE_NAME, clientMock, keyVaultClientFactoryMock, KEY_FILTER, labels, null, featureFlagClientMock);

        when(clientMock.listSettings(Mockito.any(), Mockito.any(Context.class))).thenAnswer(invocation -> {
            SettingSelector selector = invocation.getArgument(0);
            String label = selector.getLabelFilter();
            return List.of(
                new ConfigurationSetting().setKey(KEY_FILTER + "shared").setValue(label),
                new ConfigurationSetting().setKey(KEY_FILTER + ("prod".equals(label) ? "prodOnly" : "fallbackOnly"))
                    .setValue(label));
        });

        source.initProperties(null, contextMock);

        assertThat(source.getProperty("shared"))
            .isEqualTo("NO_LABEL".equals(expectedLabel) ? EMPTY_LABEL : expectedLabel);
        assertThat(source.getProperty("fallbackOnly"))
            .isEqualTo("NO_LABEL".equals(expectedFallback) ? EMPTY_LABEL : expectedFallback);

        String expectedLabels = expectedLoadOrder.replace("NO_LABEL", EMPTY_LABEL);
        assertThat(source.getName()).isEqualTo(TEST_STORE_NAME + expectedLabels);
        ArgumentCaptor<SettingSelector> selectorCaptor = ArgumentCaptor.forClass(SettingSelector.class);
        verify(clientMock, Mockito.times(expectedLabels.split(",").length))
            .listSettings(selectorCaptor.capture(), Mockito.any(Context.class));
        assertThat(selectorCaptor.getAllValues()).extracting(SettingSelector::getLabelFilter)
            .containsExactly(expectedLabels.split(","));
    }

    @Test
    public void testPropertyNameSlashConvertedToDots() throws IOException {
        ConfigurationSetting slashedProp = createItem(KEY_FILTER, TEST_SLASH_KEY, TEST_SLASH_VALUE, null,
            EMPTY_CONTENT_TYPE);
        List<ConfigurationSetting> settings = new ArrayList<>();
        settings.add(slashedProp);
        when(configurationListMock.iterator()).thenReturn(settings.iterator())
            .thenReturn(Collections.emptyIterator());
        when(clientMock.listSettings(Mockito.any(), Mockito.any(Context.class))).thenReturn(configurationListMock)
            .thenReturn(configurationListMock);

        propertySource.initProperties(null, contextMock);

        String expectedKeyName = TEST_SLASH_KEY.replace('/', '.');
        String[] actualKeyNames = propertySource.getPropertyNames();

        assertThat(actualKeyNames.length).isEqualTo(1);
        assertThat(actualKeyNames[0]).isEqualTo(expectedKeyName);
        assertThat(propertySource.getProperty(TEST_SLASH_KEY)).isNull();
        assertThat(propertySource.getProperty(expectedKeyName)).isEqualTo(TEST_SLASH_VALUE);
    }

    @Test
    public void initNullValidContentTypeTest() throws IOException {
        List<ConfigurationSetting> items = new ArrayList<>();
        items.add(ITEM_NULL);
        when(configurationListMock.iterator()).thenReturn(items.iterator())
            .thenReturn(Collections.emptyIterator());
        when(clientMock.listSettings(Mockito.any(), Mockito.any(Context.class))).thenReturn(configurationListMock);

        propertySource.initProperties(null, contextMock);

        String[] keyNames = propertySource.getPropertyNames();
        String[] expectedKeyNames = items.stream()
            .map(t -> t.getKey().substring(KEY_FILTER.length())).toArray(String[]::new);

        assertThat(keyNames).containsExactlyInAnyOrder(expectedKeyNames);
    }

    @Test
    public void jsonContentTypeWithInvalidJsonValueTest() {
        List<ConfigurationSetting> items = new ArrayList<>();
        items.add(ITEM_INVALID_JSON);
        when(configurationListMock.iterator()).thenReturn(items.iterator())
            .thenReturn(Collections.emptyIterator());
        when(clientMock.listSettings(Mockito.any(), Mockito.any(Context.class))).thenReturn(configurationListMock);

        assertThatThrownBy(() -> propertySource.initProperties(null, contextMock))
            .isInstanceOf(InvalidConfigurationPropertyValueException.class)
            .hasMessageNotContaining(ITEM_INVALID_JSON.getValue());
    }

    @Test
    public void initPropertiesWithTagsFilterTest() throws IOException {
        // Create a property source with tags filter
        String[] labelFilter = { "\0" };
        List<String> tagsFilter = Arrays.asList("env=prod", "team=backend");
        AppConfigurationApplicationSettingPropertySource taggedPropertySource
            = new AppConfigurationApplicationSettingPropertySource(TEST_STORE_NAME, clientMock,
                keyVaultClientFactoryMock, KEY_FILTER, labelFilter, tagsFilter, featureFlagClientMock);

        when(clientMock.listSettings(Mockito.any(), Mockito.any(Context.class))).thenReturn(testItems);

        taggedPropertySource.initProperties(null, contextMock);

        // Capture the SettingSelector passed to listSettings
        ArgumentCaptor<SettingSelector> selectorCaptor = ArgumentCaptor.forClass(SettingSelector.class);
        verify(clientMock).listSettings(selectorCaptor.capture(), Mockito.any(Context.class));

        SettingSelector capturedSelector = selectorCaptor.getValue();
        assertThat(capturedSelector.getTagsFilter()).isNotNull();
        assertThat(capturedSelector.getTagsFilter()).hasSize(2);
        assertThat(capturedSelector.getTagsFilter()).containsExactly("env=prod", "team=backend");
    }

    @Test
    public void initPropertiesWithNullTagsFilterTest() throws IOException {
        // Create a property source with null tags filter (default behavior)
        String[] labelFilter = { "\0" };
        AppConfigurationApplicationSettingPropertySource untaggedPropertySource
            = new AppConfigurationApplicationSettingPropertySource(TEST_STORE_NAME, clientMock,
                keyVaultClientFactoryMock, KEY_FILTER, labelFilter, null, featureFlagClientMock);

        when(clientMock.listSettings(Mockito.any(), Mockito.any(Context.class))).thenReturn(testItems);

        untaggedPropertySource.initProperties(null, contextMock);

        // Capture the SettingSelector passed to listSettings
        ArgumentCaptor<SettingSelector> selectorCaptor = ArgumentCaptor.forClass(SettingSelector.class);
        verify(clientMock).listSettings(selectorCaptor.capture(), Mockito.any(Context.class));

        SettingSelector capturedSelector = selectorCaptor.getValue();
        // Tags filter should not be set when null
        assertThat(capturedSelector.getTagsFilter()).isNull();
    }

    @Test
    public void initPropertiesWithEmptyTagsFilterTest() throws IOException {
        // Create a property source with empty tags filter
        String[] labelFilter = { "\0" };
        List<String> tagsFilter = new ArrayList<>();
        AppConfigurationApplicationSettingPropertySource emptyTagPropertySource
            = new AppConfigurationApplicationSettingPropertySource(TEST_STORE_NAME, clientMock,
                keyVaultClientFactoryMock, KEY_FILTER, labelFilter, tagsFilter, featureFlagClientMock);

        when(clientMock.listSettings(Mockito.any(), Mockito.any(Context.class))).thenReturn(testItems);

        emptyTagPropertySource.initProperties(null, contextMock);

        // Capture the SettingSelector passed to listSettings
        ArgumentCaptor<SettingSelector> selectorCaptor = ArgumentCaptor.forClass(SettingSelector.class);
        verify(clientMock).listSettings(selectorCaptor.capture(), Mockito.any(Context.class));

        SettingSelector capturedSelector = selectorCaptor.getValue();
        // Tags filter should not be set when empty
        assertThat(capturedSelector.getTagsFilter()).isNull();
    }

    @Test
    public void initPropertiesWithTagsFilterMultipleLabelsTest() throws IOException {
        // Create a property source with tags filter and multiple labels
        String[] labelFilter = { "dev", "prod" };
        List<String> tagsFilter = Arrays.asList("env=staging");
        AppConfigurationApplicationSettingPropertySource multiLabelPropertySource
            = new AppConfigurationApplicationSettingPropertySource(TEST_STORE_NAME, clientMock,
                keyVaultClientFactoryMock, KEY_FILTER, labelFilter, tagsFilter, featureFlagClientMock);

        when(clientMock.listSettings(Mockito.any(), Mockito.any(Context.class))).thenReturn(testItems);

        multiLabelPropertySource.initProperties(null, contextMock);

        // Capture all SettingSelector instances passed to listSettings (one per label)
        ArgumentCaptor<SettingSelector> selectorCaptor = ArgumentCaptor.forClass(SettingSelector.class);
        verify(clientMock, Mockito.times(2)).listSettings(selectorCaptor.capture(), Mockito.any(Context.class));

        // Both calls should have the tags filter set
        for (SettingSelector capturedSelector : selectorCaptor.getAllValues()) {
            assertThat(capturedSelector.getTagsFilter()).isNotNull();
            assertThat(capturedSelector.getTagsFilter()).containsExactly("env=staging");
        }
    }

    @Test
    public void snapshotReferenceIsResolved() throws IOException {
        ConfigurationSetting snapshotRef = new ConfigurationSetting()
            .setKey("snapshot-ref-key")
            .setValue("{\"snapshot_name\":\"my-snapshot\"}")
            .setContentType(SNAPSHOT_REF_CONTENT_TYPE);

        List<ConfigurationSetting> settingsWithRef = new ArrayList<>();
        settingsWithRef.add(snapshotRef);

        // The snapshot contains regular settings
        List<ConfigurationSetting> snapshotSettings = new ArrayList<>();
        snapshotSettings.add(createItem(KEY_FILTER, TEST_KEY_1, TEST_VALUE_1, TEST_LABEL_1, EMPTY_CONTENT_TYPE));
        snapshotSettings.add(createItem(KEY_FILTER, TEST_KEY_2, TEST_VALUE_2, TEST_LABEL_2, EMPTY_CONTENT_TYPE));

        when(clientMock.listSettings(Mockito.any(), Mockito.any(Context.class))).thenReturn(settingsWithRef);
        when(clientMock.listSettingSnapshot(Mockito.eq("my-snapshot"), Mockito.any(Context.class)))
            .thenReturn(snapshotSettings);

        propertySource.initProperties(null, contextMock);

        String[] keyNames = propertySource.getPropertyNames();
        assertThat(keyNames).hasSize(2);
        assertThat(propertySource.getProperty(TEST_KEY_1)).isEqualTo(TEST_VALUE_1);
        assertThat(propertySource.getProperty(TEST_KEY_2)).isEqualTo(TEST_VALUE_2);
        verify(clientMock.getTracingInfo()).setUsesSnapshotReference();
        verify(clientMock.getTracingInfo()).resetUsesSnapshotReference();
    }

    @Test
    public void snapshotReferenceWithMixedSettings() throws IOException {
        ConfigurationSetting snapshotRef = new ConfigurationSetting()
            .setKey("snapshot-ref-key")
            .setValue("{\"snapshot_name\":\"my-snapshot\"}")
            .setContentType(SNAPSHOT_REF_CONTENT_TYPE);
        ConfigurationSetting regularSetting = createItem(KEY_FILTER, TEST_KEY_3, TEST_VALUE_3, TEST_LABEL_3,
            EMPTY_CONTENT_TYPE);

        List<ConfigurationSetting> mixedSettings = new ArrayList<>();
        mixedSettings.add(snapshotRef);
        mixedSettings.add(regularSetting);

        List<ConfigurationSetting> snapshotSettings = new ArrayList<>();
        snapshotSettings.add(createItem(KEY_FILTER, TEST_KEY_1, TEST_VALUE_1, TEST_LABEL_1, EMPTY_CONTENT_TYPE));

        when(clientMock.listSettings(Mockito.any(), Mockito.any(Context.class))).thenReturn(mixedSettings);
        when(clientMock.listSettingSnapshot(Mockito.eq("my-snapshot"), Mockito.any(Context.class)))
            .thenReturn(snapshotSettings);

        propertySource.initProperties(null, contextMock);

        String[] keyNames = propertySource.getPropertyNames();
        assertThat(keyNames).hasSize(2);
        assertThat(propertySource.getProperty(TEST_KEY_1)).isEqualTo(TEST_VALUE_1);
        assertThat(propertySource.getProperty(TEST_KEY_3)).isEqualTo(TEST_VALUE_3);
    }

    @Test
    public void featureFlagsAreStrippedFromNonSnapshotSettings() throws IOException {
        // Feature flags outside snapshots should be ignored/stripped
        List<ConfigurationSetting> settingsWithFeatureFlag = new ArrayList<>();
        settingsWithFeatureFlag.add(ITEM_1);
        settingsWithFeatureFlag.add(FEATURE_FLAG);

        when(clientMock.listSettings(Mockito.any(), Mockito.any(Context.class))).thenReturn(settingsWithFeatureFlag);

        propertySource.initProperties(null, contextMock);

        // Only the regular setting should be loaded as a property
        String[] keyNames = propertySource.getPropertyNames();
        assertThat(keyNames).hasSize(1);
        assertThat(propertySource.getProperty(TEST_KEY_1)).isEqualTo(TEST_VALUE_1);
    }

    @Test
    public void featureFlagsFromSnapshotReferenceAreSkippedByContentType() throws IOException {
        ConfigurationSetting snapshotRef = new ConfigurationSetting()
            .setKey("snapshot-ref-key")
            .setValue("{\"snapshot_name\":\"my-snapshot\"}")
            .setContentType(SNAPSHOT_REF_CONTENT_TYPE);

        List<ConfigurationSetting> settings = new ArrayList<>();
        settings.add(snapshotRef);

        FeatureFlagConfigurationSetting featureFlag = createItemFeatureFlag("Beta", "/0");
        List<ConfigurationSetting> snapshotSettings = new ArrayList<>();
        snapshotSettings.add(createItem(KEY_FILTER, TEST_KEY_1, TEST_VALUE_1, TEST_LABEL_1, EMPTY_CONTENT_TYPE));
        snapshotSettings.add(featureFlag);
        snapshotSettings.add(createItem(KEY_FILTER, "raw-feature-flag", "not-json", TEST_LABEL_1,
            FEATURE_FLAG_CONTENT_TYPE));
        snapshotSettings.add(ITEM_NULL);

        when(clientMock.listSettings(Mockito.any(), Mockito.any(Context.class))).thenReturn(settings);
        when(clientMock.listSettingSnapshot(Mockito.eq("my-snapshot"), Mockito.any(Context.class)))
            .thenReturn(snapshotSettings);

        propertySource.initProperties(null, contextMock);

        assertThat(propertySource.featureFlagsList).isEmpty();
        assertThat(propertySource.getPropertyNames()).containsExactlyInAnyOrder(TEST_KEY_1, TEST_KEY_3);
        assertThat(propertySource.getProperty(TEST_KEY_1)).isEqualTo(TEST_VALUE_1);
        assertThat(propertySource.getProperty(TEST_KEY_3)).isEqualTo(TEST_VALUE_3);

        Mockito.verify(featureFlagClientMock).processFeatureFlags(Mockito.eq(Collections.emptyList()), Mockito.any());
    }

    @Test
    public void featureFlagClientIsCalledOnInit() throws IOException {
        when(clientMock.listSettings(Mockito.any(), Mockito.any(Context.class))).thenReturn(testItems);

        propertySource.initProperties(null, contextMock);

        Mockito.verify(featureFlagClientMock).processFeatureFlags(Mockito.anyList(), Mockito.any());
    }

    @Test
    public void invalidSnapshotReferenceIsRejected() {
        ConfigurationSetting snapshotRef = new ConfigurationSetting()
            .setKey("snapshot-ref-key")
            .setContentType(SNAPSHOT_REF_CONTENT_TYPE);

        when(clientMock.listSettings(Mockito.any(), Mockito.same(contextMock)))
            .thenReturn(List.of(snapshotRef));

        for (String invalidValue : List.of("not-json", "{}", "{\"snapshot_name\":\"\"}")) {
            snapshotRef.setValue(invalidValue);
            assertThatThrownBy(() -> propertySource.initProperties(null, contextMock))
                .isInstanceOf(InvalidConfigurationPropertyValueException.class)
                .hasMessageContaining("snapshot_name");
        }
        Mockito.verify(clientMock, Mockito.never()).listSettingSnapshot(Mockito.any(), Mockito.any());
    }

    @Test
    public void snapshotReferenceTracingIsResetAfterFailure() {
        ConfigurationSetting snapshotRef = new ConfigurationSetting()
            .setKey("snapshot-ref-key")
            .setValue("{\"snapshot_name\":\"my-snapshot\"}")
            .setContentType(SNAPSHOT_REF_CONTENT_TYPE);
        RuntimeException failure = new RuntimeException("Snapshot load failed");

        when(clientMock.listSettings(Mockito.any(), Mockito.same(contextMock)))
            .thenReturn(List.of(snapshotRef));
        when(clientMock.listSettingSnapshot("my-snapshot", contextMock)).thenThrow(failure);

        assertThatThrownBy(() -> propertySource.initProperties(null, contextMock)).isSameAs(failure);
        verify(clientMock.getTracingInfo()).setUsesSnapshotReference();
        verify(clientMock.getTracingInfo()).resetUsesSnapshotReference();
    }

    @Test
    public void snapshotReferenceRefreshContinuesToSkipFeatureFlags() throws IOException {
        FeatureFlagClient firstFeatureFlagClient = new FeatureFlagClient();
        AppConfigurationApplicationSettingPropertySource snapshotPropertySource
            = new AppConfigurationApplicationSettingPropertySource(TEST_STORE_NAME, clientMock,
                keyVaultClientFactoryMock, KEY_FILTER, new String[] { "\0" }, null, firstFeatureFlagClient);

        ConfigurationSetting firstReference = new ConfigurationSetting()
            .setKey("snapshot-ref-key")
            .setValue("{\"snapshot_name\":\"first-snapshot\"}")
            .setContentType(SNAPSHOT_REF_CONTENT_TYPE);
        ConfigurationSetting secondReference = new ConfigurationSetting()
            .setKey("snapshot-ref-key")
            .setValue("{\"snapshot_name\":\"second-snapshot\"}")
            .setContentType(SNAPSHOT_REF_CONTENT_TYPE);

        when(clientMock.listSettings(Mockito.any(), Mockito.same(contextMock)))
            .thenReturn(List.of(firstReference))
            .thenReturn(List.of(secondReference));
        when(clientMock.listSettingSnapshot("first-snapshot", contextMock))
            .thenReturn(List.of(ITEM_1, createItemFeatureFlag("Alpha", "/0"), createItemFeatureFlag("Beta", "/0")));
        when(clientMock.listSettingSnapshot("second-snapshot", contextMock))
            .thenReturn(List.of(ITEM_2, createItemFeatureFlag("Alpha", "/0"), createItemFeatureFlag("Gamma", "/0")));

        snapshotPropertySource.initProperties(null, contextMock);
        assertThat(firstFeatureFlagClient.getFeatureFlags()).isEmpty();
        assertThat(snapshotPropertySource.getPropertyNames()).containsExactly(TEST_KEY_1);
        assertThat(snapshotPropertySource.getProperty(TEST_KEY_1)).isEqualTo(TEST_VALUE_1);

        FeatureFlagClient refreshedFeatureFlagClient = new FeatureFlagClient();
        AppConfigurationApplicationSettingPropertySource refreshedPropertySource
            = new AppConfigurationApplicationSettingPropertySource(TEST_STORE_NAME, clientMock,
                keyVaultClientFactoryMock, KEY_FILTER, new String[] { "\0" }, null, refreshedFeatureFlagClient);
        refreshedPropertySource.initProperties(null, contextMock);
        assertThat(refreshedFeatureFlagClient.getFeatureFlags()).isEmpty();
        assertThat(refreshedPropertySource.getPropertyNames()).containsExactly(TEST_KEY_2);
        assertThat(refreshedPropertySource.getProperty(TEST_KEY_2)).isEqualTo(TEST_VALUE_2);
    }

    @ParameterizedTest
    @CsvSource({ "false,false", "false,true", "true,false", "true,true" })
    public void settingTransformationPreservesOrderAndSourceMetadata(boolean snapshot, boolean explicitTrim) {
        String origin = "https://origin.azconfig.io";
        String endpoint = "https://replica.azconfig.io";
        AppConfigurationApplicationSettingPropertySource source;
        if (snapshot) {
            source = new AppConfigurationSnapshotPropertySource(TEST_STORE_NAME, clientMock,
                keyVaultClientFactoryMock, "snapshot", featureFlagClientMock);
            when(clientMock.getEndpoint()).thenReturn(endpoint);
        } else {
            source = propertySource;
            when(clientMock.getOriginClient()).thenReturn(origin);
        }
        String prefix = explicitTrim ? "/custom/" : KEY_FILTER;
        ConfigurationSetting first = new ConfigurationSetting().setKey(" " + prefix + "shared ").setValue("first");
        ConfigurationSetting json = new ConfigurationSetting().setKey(prefix + "shared")
            .setContentType(JSON_CONTENT_TYPE).setValue("{\"nested\":\"json\"}");
        SecretReferenceConfigurationSetting secret = new SecretReferenceConfigurationSetting(
            prefix + "shared/nested", "https://test.vault.azure.net/secrets/secret");
        ConfigurationSetting last = new ConfigurationSetting().setKey(prefix + "shared").setValue("last");
        List<ConfigurationSetting> settings = List.of(first, json, secret, FEATURE_FLAG, last);
        if (snapshot) {
            when(clientMock.listSettingSnapshot("snapshot", contextMock)).thenReturn(settings);
        } else {
            when(clientMock.listSettings(Mockito.any(), Mockito.same(contextMock))).thenReturn(settings);
        }
        AppConfigurationSecretClientManager secretClient = Mockito.mock(AppConfigurationSecretClientManager.class);
        when(keyVaultClientFactoryMock.getClient("https://test.vault.azure.net")).thenReturn(secretClient);
        String expectedPrefix = snapshot && !explicitTrim ? ".foo." : "";
        when(secretClient.getSecret(Mockito.any())).thenAnswer(invocation -> {
            assertThat(source.getProperty(expectedPrefix + "shared.nested")).isEqualTo("json");
            return new KeyVaultSecret("secret", "secret-value");
        });

        source.initProperties(explicitTrim ? List.of(prefix) : null, contextMock);

        assertThat(source.getPropertyNames()).containsExactly(expectedPrefix + "shared", expectedPrefix + "shared.nested");
        assertThat(source.getProperty(expectedPrefix + "shared")).isEqualTo("last");
        assertThat(source.getProperty(expectedPrefix + "shared.nested")).isEqualTo("secret-value");
        assertThat(source.getName()).isEqualTo(TEST_STORE_NAME + (snapshot ? "" : EMPTY_LABEL));
        InOrder order = Mockito.inOrder(clientMock, clientMock.getTracingInfo(), secretClient, featureFlagClientMock);
        order.verify(clientMock.getTracingInfo()).resetAiConfigurationTracing();
        if (snapshot) {
            order.verify(clientMock).listSettingSnapshot("snapshot", contextMock);
        } else {
            order.verify(clientMock).listSettings(Mockito.any(), Mockito.same(contextMock));
        }
        order.verify(clientMock.getTracingInfo()).updateAiConfigurationTracing(first.getContentType());
        order.verify(clientMock.getTracingInfo()).updateAiConfigurationTracing(JSON_CONTENT_TYPE);
        order.verify(clientMock.getTracingInfo()).updateAiConfigurationTracing(secret.getContentType());
        order.verify(secretClient).getSecret(Mockito.any());
        if (snapshot) {
            order.verify(clientMock.getTracingInfo()).updateAiConfigurationTracing(FEATURE_FLAG_CONTENT_TYPE);
        }
        order.verify(clientMock.getTracingInfo()).updateAiConfigurationTracing(last.getContentType());
        order.verify(featureFlagClientMock).processFeatureFlags(
            snapshot ? List.of(FEATURE_FLAG) : Collections.emptyList(), snapshot ? endpoint : origin);
    }

    @Test
    public void missingSnapshotReferencePreservesSurroundingOverwriteOrder() {
        ConfigurationSetting reference = new ConfigurationSetting().setKey("reference")
            .setContentType(SNAPSHOT_REF_CONTENT_TYPE).setValue("{\"snapshot_name\":\"missing\"}");
        ConfigurationSetting first = new ConfigurationSetting().setKey(KEY_FILTER + "shared").setValue("first");
        ConfigurationSetting last = new ConfigurationSetting().setKey(KEY_FILTER + "shared").setValue("last");
        HttpResponse response = Mockito.mock(HttpResponse.class);
        when(response.getStatusCode()).thenReturn(404);
        when(clientMock.listSettings(Mockito.any(), Mockito.same(contextMock)))
            .thenReturn(List.of(first, reference, last));
        when(clientMock.listSettingSnapshot("missing", contextMock))
            .thenThrow(new HttpResponseException("Missing snapshot", response));

        propertySource.initProperties(null, contextMock);

        assertThat(propertySource.getPropertyNames()).containsExactly("shared");
        assertThat(propertySource.getProperty("shared")).isEqualTo("last");
        verify(clientMock.getTracingInfo()).resetUsesSnapshotReference();
    }
}
