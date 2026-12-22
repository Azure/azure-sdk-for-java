// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.spring.cloud.appconfiguration.config.implementation;

import static com.azure.spring.cloud.appconfiguration.config.implementation.AppConfigurationConstants.EMPTY_LABEL;
import static com.azure.spring.cloud.appconfiguration.config.implementation.AppConfigurationConstants.E_TAG;
import static com.azure.spring.cloud.appconfiguration.config.implementation.AppConfigurationConstants.FEATURE_FLAG_CONTENT_TYPE;
import static com.azure.spring.cloud.appconfiguration.config.implementation.AppConfigurationConstants.FEATURE_FLAG_REFERENCE;
import static com.azure.spring.cloud.appconfiguration.config.implementation.TestConstants.DEFAULT_ROLLOUT_PERCENTAGE;
import static com.azure.spring.cloud.appconfiguration.config.implementation.TestConstants.FEATURE_LABEL;
import static com.azure.spring.cloud.appconfiguration.config.implementation.TestConstants.FEATURE_VALUE_ALL;
import static com.azure.spring.cloud.appconfiguration.config.implementation.TestConstants.FEATURE_VALUE_TELEMETRY;
import static com.azure.spring.cloud.appconfiguration.config.implementation.TestConstants.GROUPS;
import static com.azure.spring.cloud.appconfiguration.config.implementation.TestConstants.TEST_ENDPOINT;
import static com.azure.spring.cloud.appconfiguration.config.implementation.TestConstants.TEST_E_TAG;
import static com.azure.spring.cloud.appconfiguration.config.implementation.TestConstants.USERS;
import static com.azure.spring.cloud.appconfiguration.config.implementation.TestUtils.createItemFeatureFlag;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;
import org.mockito.MockitoSession;
import org.mockito.quality.Strictness;

import com.azure.core.util.Context;
import com.azure.data.appconfiguration.models.ConfigurationSetting;
import com.azure.data.appconfiguration.models.FeatureFlagConfigurationSetting;
import com.azure.data.appconfiguration.models.FeatureFlagFilter;
import com.azure.data.appconfiguration.models.SettingSelector;
import com.azure.spring.cloud.appconfiguration.config.implementation.configuration.WatchedConfigurationSettings;
import com.azure.spring.cloud.appconfiguration.config.implementation.feature.entity.Allocation;
import com.azure.spring.cloud.appconfiguration.config.implementation.feature.entity.Feature;
import com.azure.spring.cloud.appconfiguration.config.implementation.feature.entity.Variant;
import com.azure.spring.cloud.appconfiguration.config.implementation.http.policy.FeatureFlagTracing;
import com.azure.spring.cloud.appconfiguration.config.implementation.properties.FeatureFlagKeyValueSelector;

public class FeatureFlagClientTest {

    @Mock
    private AppConfigurationReplicaClient clientMock;

    private final Context context = Context.NONE;

    private FeatureFlagClient featureFlagClient;

    private String[] emptyLabelList = { "\0" };

    private static final FeatureFlagConfigurationSetting TELEMETRY_FEATURE = createItemFeatureFlag(
        ".appconfig.featureflag/", "Delta",
        FEATURE_VALUE_TELEMETRY, FEATURE_LABEL, FEATURE_FLAG_CONTENT_TYPE, TEST_E_TAG);

    private static final FeatureFlagConfigurationSetting ALL_FEATURE = createItemFeatureFlag(
        ".appconfig.featureflag/", "Delta",
        FEATURE_VALUE_ALL, FEATURE_LABEL, FEATURE_FLAG_CONTENT_TYPE, TEST_E_TAG);

    private MockitoSession session;

    @BeforeEach
    public void init() {
        session = Mockito.mockitoSession().initMocks(this).strictness(Strictness.STRICT_STUBS).startMocking();
        MockitoAnnotations.openMocks(this);

        featureFlagClient = new FeatureFlagClient();
    }

    @AfterEach
    public void cleanup() throws Exception {
        MockitoAnnotations.openMocks(this).close();
        session.finishMocking();
    }

    @Test
    public void loadFeatureFlagsTestNoFeatureFlags() {
        List<ConfigurationSetting> settings = List.of(new ConfigurationSetting().setKey("FakeKey"));
        WatchedConfigurationSettings featureFlags = new WatchedConfigurationSettings(null, settings);
        when(clientMock.listSettingsByPage(Mockito.any(), Mockito.any(Context.class))).thenReturn(featureFlags);

        List<WatchedConfigurationSettings> featureFlagsList = featureFlagClient.loadFeatureFlags(clientMock, null,
            emptyLabelList, null,
            context);
        assertEquals(0, featureFlagClient.getFeatureFlags().size());
    }

    @Test
    public void skipsMalformedJsonWithoutDiscardingValidFeatureFlags() {
        FeatureFlagConfigurationSetting malformed = mock(FeatureFlagConfigurationSetting.class);
        when(malformed.getKey()).thenReturn(".appconfig.featureflag/Broken");
        when(malformed.getContentType()).thenReturn(FEATURE_FLAG_CONTENT_TYPE);
        when(malformed.getClientFilters()).thenReturn(List.of());
        when(malformed.getValue()).thenReturn("{");

        featureFlagClient.processFeatureFlags(List.of(new FeatureFlagConfigurationSetting("Valid", true), malformed),
            TEST_ENDPOINT);

        List<Feature> features = featureFlagClient.getFeatureFlags();
        assertEquals(1, features.size());
        assertTrue(features.get(0).isEnabled());
        assertEquals("Valid", features.get(0).getId());
    }

    @Test
    public void loadFeatureFlagsTestFeatureFlags() {
        List<ConfigurationSetting> settings = List.of(new FeatureFlagConfigurationSetting("Alpha", false),
            new FeatureFlagConfigurationSetting("Beta", true));
        WatchedConfigurationSettings featureFlags = new WatchedConfigurationSettings(null, settings);
        when(clientMock.listSettingsByPage(Mockito.any(), Mockito.any(Context.class))).thenReturn(featureFlags);

        List<WatchedConfigurationSettings> featureFlagsList = featureFlagClient.loadFeatureFlags(clientMock, null,
            emptyLabelList, null,
            context);
        assertEquals(1, featureFlagsList.size());
        assertEquals(featureFlags, featureFlagsList.get(0));
        assertEquals(".appconfig.featureflag/Alpha",
            featureFlagsList.get(0).getConfigurationSettings().get(0).getKey());
        assertEquals(".appconfig.featureflag/Beta", featureFlagsList.get(0).getConfigurationSettings().get(1).getKey());
        assertEquals(2, featureFlagClient.getFeatureFlags().size());
    }

    @ParameterizedTest
    @CsvSource(value = {
        "dev,prod|true|dev,prod",
        ",prod|true|NO_LABEL,prod",
        "prod,|false|prod,NO_LABEL",
        "dev,prod,dev|false|dev,prod,dev",
        "prod,dev,prod|true|prod,dev,prod",
        "null|true|dev,prod",
        "''|false|NO_LABEL"
    }, delimiter = '|', nullValues = "null")
    public void lastConfiguredLabelWins(String labelFilter, boolean expectedEnabled, String expectedLoadOrder) {
        String[] labels = new FeatureFlagKeyValueSelector().setLabelFilter(labelFilter)
            .getLabelFilter(List.of("dev", "prod"));
        when(clientMock.listSettingsByPage(Mockito.any(), Mockito.any(Context.class))).thenAnswer(invocation -> {
            SettingSelector selector = invocation.getArgument(0);
            String label = selector.getLabelFilter();
            List<ConfigurationSetting> settings = List.of(
                new FeatureFlagConfigurationSetting("Alpha", "prod".equals(label)).setLabel(label));
            return new WatchedConfigurationSettings(null, settings);
        });

        featureFlagClient.loadFeatureFlags(clientMock, null, labels, null, context);

        assertEquals(1, featureFlagClient.getFeatureFlags().size());
        assertEquals(expectedEnabled, featureFlagClient.getFeatureFlags().get(0).isEnabled());

        String[] expectedLabels = expectedLoadOrder.replace("NO_LABEL", EMPTY_LABEL).split(",");
        ArgumentCaptor<SettingSelector> selectorCaptor = ArgumentCaptor.forClass(SettingSelector.class);
        Mockito.verify(clientMock, Mockito.times(expectedLabels.length))
            .listSettingsByPage(selectorCaptor.capture(), Mockito.any(Context.class));
        assertArrayEquals(expectedLabels, selectorCaptor.getAllValues().stream()
            .map(SettingSelector::getLabelFilter).toArray(String[]::new));
    }

    @Test
    public void loadFeatureFlagsTestMultipleLoads() {
        List<ConfigurationSetting> settings = List.of(new FeatureFlagConfigurationSetting("Alpha", false),
            new FeatureFlagConfigurationSetting("Beta", true));
        WatchedConfigurationSettings featureFlags = new WatchedConfigurationSettings(null, settings);
        when(clientMock.listSettingsByPage(Mockito.any(), Mockito.any(Context.class))).thenReturn(featureFlags);

        List<WatchedConfigurationSettings> featureFlagsList = featureFlagClient.loadFeatureFlags(clientMock, null,
            emptyLabelList, null,
            context);
        assertEquals(1, featureFlagsList.size());
        assertEquals(featureFlags, featureFlagsList.get(0));
        assertEquals(".appconfig.featureflag/Alpha",
            featureFlagsList.get(0).getConfigurationSettings().get(0).getKey());
        assertEquals(".appconfig.featureflag/Beta", featureFlagsList.get(0).getConfigurationSettings().get(1).getKey());
        assertEquals(2, featureFlagClient.getFeatureFlags().size());

        List<ConfigurationSetting> settings2 = List.of(new FeatureFlagConfigurationSetting("Alpha", true),
            new FeatureFlagConfigurationSetting("Gamma", false));
        featureFlags = new WatchedConfigurationSettings(null, settings2);
        when(clientMock.listSettingsByPage(Mockito.any(), Mockito.any(Context.class))).thenReturn(featureFlags);

        featureFlagsList = featureFlagClient.loadFeatureFlags(clientMock, null, emptyLabelList, null, context);
        assertEquals(1, featureFlagsList.size());
        assertEquals(featureFlags, featureFlagsList.get(0));
        assertEquals(".appconfig.featureflag/Alpha",
            featureFlagsList.get(0).getConfigurationSettings().get(0).getKey());
        assertEquals(".appconfig.featureflag/Gamma",
            featureFlagsList.get(0).getConfigurationSettings().get(1).getKey());
        assertEquals(3, featureFlagClient.getFeatureFlags().size());
        List<Feature> features = featureFlagClient.getFeatureFlags();
        assertTrue(features.get(0).isEnabled());
        assertTrue(features.get(1).isEnabled());
        assertFalse(features.get(2).isEnabled());
    }

    @Test
    public void loadFeatureFlagsTestTargetingFilter() {
        FeatureFlagConfigurationSetting targetingFlag = new FeatureFlagConfigurationSetting("TargetingTest", false);
        FeatureFlagFilter targetingFilter = new FeatureFlagFilter("Microsoft.Targeting");

        LinkedHashMap<String, Object> parameters = new LinkedHashMap<>();

        LinkedHashMap<String, String> users = new LinkedHashMap<>();
        users.put("0", "Jeff");
        users.put("1", "Alicia");

        LinkedHashMap<String, Object> groups = new LinkedHashMap<>();
        LinkedHashMap<String, String> ring0 = new LinkedHashMap<>();
        LinkedHashMap<String, String> ring1 = new LinkedHashMap<>();

        ring0.put("name", "Ring0");
        ring0.put("rolloutPercentage", "100");

        ring1.put("name", "Ring1");
        ring1.put("rolloutPercentage", "100");

        groups.put("0", ring0);
        groups.put("1", ring1);

        parameters.put(USERS, users);
        parameters.put(GROUPS, groups);
        parameters.put(DEFAULT_ROLLOUT_PERCENTAGE, 50);

        targetingFilter.addParameter("Audience", parameters);
        targetingFlag.addClientFilter(targetingFilter);
        List<ConfigurationSetting> settings = List.of(targetingFlag);
        WatchedConfigurationSettings featureFlags = new WatchedConfigurationSettings(null, settings);
        when(clientMock.listSettingsByPage(Mockito.any(), Mockito.any(Context.class))).thenReturn(featureFlags);

        List<WatchedConfigurationSettings> featureFlagsList = featureFlagClient.loadFeatureFlags(clientMock, null,
            emptyLabelList, null,
            context);
        assertEquals(1, featureFlagsList.size());
        assertEquals(featureFlags, featureFlagsList.get(0));
        assertEquals(".appconfig.featureflag/TargetingTest",
            featureFlagsList.get(0).getConfigurationSettings().get(0).getKey());
        assertEquals(1, featureFlagClient.getFeatureFlags().size());
    }

    @Test
    public void testAndRequirementType() {
        Feature feature = FeatureFlagClient.createFeature(ALL_FEATURE, TEST_ENDPOINT);
        assertEquals("All", feature.getConditions().getRequirementType());
    }

    @ParameterizedTest
    @CsvSource({ "'',''", "'" + EMPTY_LABEL + "',''", "prod,?label=prod" })
    public void testFeatureFlagTelemetry(String label, String suffix) {
        FeatureFlagConfigurationSetting flag = createItemFeatureFlag(
            ".appconfig.featureflag/", "Delta", FEATURE_VALUE_TELEMETRY, label, FEATURE_FLAG_CONTENT_TYPE, TEST_E_TAG);
        Feature feature = FeatureFlagClient.createFeature(flag, TEST_ENDPOINT);
        String featureFlagReference = String.format("%s/kv/%s", TEST_ENDPOINT, ".appconfig.featureflag/Delta");

        assertEquals(featureFlagReference + suffix, feature.getTelemetry().getMetadata().get(FEATURE_FLAG_REFERENCE));
        assertEquals(TEST_E_TAG, feature.getTelemetry().getMetadata().get(E_TAG));
    }

    @Test
    public void testAllocationIdInTelemetry() {
        Feature feature = FeatureFlagClient.createFeature(TELEMETRY_FEATURE, TEST_ENDPOINT);

        assertEquals("wz4oTwm3SjARe1SrmzT7", feature.getTelemetry().getMetadata().get("AllocationId"));

        feature = FeatureFlagClient.createFeature(ALL_FEATURE, TEST_ENDPOINT);
        assertNull(feature.getTelemetry());
    }

    @Test
    public void testAllocationIdWithDifferentSeed() {
        FeatureFlagConfigurationSetting featureFlag = createItemFeatureFlag(
            ".appconfig.featureflag/", "TestFeature",
            "{\"allocation\":{\"seed\":\"newSeed\"},\"telemetry\":{\"enabled\":true}}", FEATURE_LABEL,
            FEATURE_FLAG_CONTENT_TYPE, TEST_E_TAG);

        Feature feature = FeatureFlagClient.createFeature(featureFlag, TEST_ENDPOINT);
        assertEquals("RkxUK5CoaOaNWBjc55Mi", feature.getTelemetry().getMetadata().get("AllocationId"));
    }

    @Test
    public void testAllocationIdWithVariants() {
        String flagValue = "{\"allocation\": { \"percentile\": [{\"variant\": \"Off\", \"from\": 0, \"to\": 50}, {\"variant\": \"On\", \"from\": 50, \"to\": 100}], \"default_when_enabled\": \"Off2\", \"default_when_disabled\": \"Off\" }, \"telemetry\": {\"enabled\": true}}";
        FeatureFlagConfigurationSetting featureFlag = createItemFeatureFlag(
            ".appconfig.featureflag/", "TestFeature", flagValue, FEATURE_LABEL, FEATURE_FLAG_CONTENT_TYPE, TEST_E_TAG);

        Feature feature = FeatureFlagClient.createFeature(featureFlag, TEST_ENDPOINT);
        assertEquals("wGzzPy4qGy92SHnMtSvY", feature.getTelemetry().getMetadata().get("AllocationId"));
    }

    @ParameterizedTest
    @CsvSource({ "3,4n67n68lkHiV-mXQ9pR4", "4,QpL9Zm0QOhslVAkM2l4v" })
    public void testAllocationIdWithVariantDefinitions(int size, String expectedAllocationId) {
        List<String> variantDefinitions = List.of(
            "[{\"name\":\"Unused\",\"configuration_value\":{\"ignored\":true}},"
                + "{\"name\":\"Blue\",\"configuration_value\":{\"title\":\"Blue theme\",\"size\":" + size + "}}]",
            "[{\"configuration_value\":{\"size\":" + size + ",\"title\":\"Blue theme\"},\"name\":\"Blue\"},"
                + "{\"name\":\"Unused\",\"configuration_value\":{\"ignored\":false}}]");

        for (String variants : variantDefinitions) {
            String flagValue = "{\"allocation\":{\"seed\":\"synthetic-seed\",\"default_when_enabled\":\"Blue\","
                + "\"percentile\":[{\"variant\":\"Blue\",\"from\":0,\"to\":100}]},"
                + "\"telemetry\":{\"enabled\":true},\"variants\":" + variants + "}";
            FeatureFlagConfigurationSetting featureFlag = createItemFeatureFlag(
                ".appconfig.featureflag/", "TestFeature", flagValue, FEATURE_LABEL, FEATURE_FLAG_CONTENT_TYPE, TEST_E_TAG);

            Feature feature = FeatureFlagClient.createFeature(featureFlag, TEST_ENDPOINT);

            assertEquals(expectedAllocationId, feature.getTelemetry().getMetadata().get("AllocationId"));
        }
    }

    @ParameterizedTest
    @MethodSource("allocationIdReferenceVectors")
    public void allocationIdMatchesDotNetProvider(String flagValue, String expectedAllocationId) {
        FeatureFlagConfigurationSetting featureFlag = createItemFeatureFlag(
            ".appconfig.featureflag/", "TestFeature", flagValue, FEATURE_LABEL, FEATURE_FLAG_CONTENT_TYPE, TEST_E_TAG);

        Feature feature = FeatureFlagClient.createFeature(featureFlag, TEST_ENDPOINT);

        assertEquals(expectedAllocationId, feature.getTelemetry().getMetadata().get("AllocationId"));
    }

    @Test
    public void allocationIdMatchesDotNetProviderForUnicodeValues() {
        String flagValue = "{\"variants\":[{\"name\":\"Control\",\"configuration_value\":\"지금 구매하기\"},"
            + "{\"name\":\"Urgency\",\"configuration_value\":\"오늘만 20% 할인\"},"
            + "{\"name\":\"Benefit\",\"configuration_value\":\"7일 무료 체험 후 결정\"}],"
            + "\"allocation\":{\"default_when_disabled\":\"Control\",\"default_when_enabled\":\"Control\","
            + "\"percentile\":[{\"variant\":\"Control\",\"from\":0,\"to\":50},"
            + "{\"variant\":\"Urgency\",\"from\":50,\"to\":75},{\"variant\":\"Benefit\",\"from\":75,\"to\":100}],"
            + "\"seed\":\"abexp-exp\"},\"telemetry\":{\"enabled\":true}}";
        FeatureFlagConfigurationSetting flag = createItemFeatureFlag(
            ".appconfig.featureflag/", "OfferCtaCopy", flagValue, FEATURE_LABEL, FEATURE_FLAG_CONTENT_TYPE, TEST_E_TAG);

        Feature feature = FeatureFlagClient.createFeature(flag, TEST_ENDPOINT);

        assertEquals("BPCjGOUN3BKCW5VL89b3", feature.getTelemetry().getMetadata().get("AllocationId"));
    }

    // Fixed vectors from the .NET provider's FeatureManagementTests.WithAllocationId.
    private static Stream<Arguments> allocationIdReferenceVectors() {
        return Stream.of(
            Arguments.of("{\"variants\":[{\"name\":\"True_Override\",\"configuration_value\":\"default\","
                + "\"status_override\":\"Disabled\"}],\"allocation\":{\"default_when_enabled\":\"True_Override\"},"
                + "\"telemetry\":{\"enabled\":true}}", "MExY1waco2tqen4EcJKK"),
            Arguments.of("{\"variants\":[{\"name\":\"True_Override\",\"configuration_value\":{"
                + "\"someOtherKey\":{\"someSubKey\":\"someSubValue\"},\"someKey4\":[3,1,4,true],"
                + "\"someKey\":\"someValue\",\"someKey3\":3.14,\"someKey2\":3}}],"
                + "\"allocation\":{\"default_when_enabled\":\"True_Override\","
                + "\"percentile\":[{\"variant\":\"True_Override\",\"from\":0,\"to\":100}]},"
                + "\"telemetry\":{\"enabled\":true}}", "YsdJ4pQpmhYa8KEhRLUn"),
            Arguments.of("{\"variants\":[{\"name\":\"On\",\"configuration_value\":true},"
                + "{\"name\":\"Off\",\"configuration_value\":false}],"
                + "\"allocation\":{\"percentile\":[{\"variant\":\"On\",\"from\":0,\"to\":50},"
                + "{\"variant\":\"Off\",\"from\":50,\"to\":100}],"
                + "\"default_when_enabled\":\"Off\",\"default_when_disabled\":\"Off\"},"
                + "\"telemetry\":{\"enabled\":true}}", "L0m7_ulkdsaQmz6dSw4r"));
    }

    @ParameterizedTest
    @MethodSource("variantValueComparisons")
    public void allocationIdReflectsVariantValues(String firstValue, String secondValue, boolean equivalent) {
        String firstId = allocationIdForVariantValue(firstValue);
        String secondId = allocationIdForVariantValue(secondValue);

        if (equivalent) {
            assertEquals(firstId, secondId);
        } else {
            assertNotEquals(firstId, secondId);
        }
    }

    private static Stream<Arguments> variantValueComparisons() {
        return Stream.of(
            Arguments.of("\"A\"", "\"B\"", false),
            Arguments.of("1", "2", false),
            Arguments.of("true", "false", false),
            Arguments.of("[1,2]", "[2,1]", false),
            Arguments.of("{\"nested\":{\"a\":1,\"b\":2}}", "{\"nested\":{\"b\":2,\"a\":1}}", true),
            Arguments.of("[{\"a\":1,\"b\":2},null]", "[{\"b\":2,\"a\":1},null]", true),
            Arguments.of(null, "null", true),
            Arguments.of("null", "\"\"", false));
    }

    private static String allocationIdForVariantValue(String value) {
        String flagValue = "{\"variants\":[{\"name\":\"Blue\""
            + (value == null ? "" : ",\"configuration_value\":" + value)
            + "}],\"allocation\":{\"default_when_enabled\":\"Blue\"},\"telemetry\":{\"enabled\":true}}";
        FeatureFlagConfigurationSetting featureFlag = createItemFeatureFlag(
            ".appconfig.featureflag/", "TestFeature", flagValue, FEATURE_LABEL, FEATURE_FLAG_CONTENT_TYPE, TEST_E_TAG);
        Feature feature = FeatureFlagClient.createFeature(featureFlag, TEST_ENDPOINT);
        return feature.getTelemetry().getMetadata().get("AllocationId");
    }

    @Test
    public void allocationIdEscapesHtmlSensitiveCharacters() {
        assertEquals("zROKnc1qsb7-swcv7I4Y", allocationIdForVariantValue("\"\\\"&'<>+`/\""));
    }

    @Test
    public void testVariantsWithTelemetryDisabled() {
        String flagValue = "{\"variants\":[{\"name\":\"Blue\",\"configuration_value\":{\"size\":3}}],"
            + "\"allocation\":{\"default_when_enabled\":\"Blue\"},"
            + "\"telemetry\":{\"enabled\":false,\"metadata\":{\"source\":\"synthetic\"}}}";
        FeatureFlagConfigurationSetting featureFlag = createItemFeatureFlag(
            ".appconfig.featureflag/", "TestFeature", flagValue, FEATURE_LABEL, FEATURE_FLAG_CONTENT_TYPE, TEST_E_TAG);

        Feature feature = FeatureFlagClient.createFeature(featureFlag, TEST_ENDPOINT);

        assertEquals(Map.of("size", 3), feature.getVariants().get(0).getConfigurationValue());
        assertFalse(feature.getTelemetry().isEnabled());
        assertEquals(Map.of("source", "synthetic"), feature.getTelemetry().getMetadata());
    }

    @Test
    public void testAllocationIdWithEmptyAllocation() {
        FeatureFlagConfigurationSetting featureFlag = createItemFeatureFlag(
            ".appconfig.featureflag/", "TestFeature",
            "{\"allocation\":{},\"telemetry\":{\"enabled\":true}}}", FEATURE_LABEL, FEATURE_FLAG_CONTENT_TYPE,
            TEST_E_TAG);

        Feature feature = FeatureFlagClient.createFeature(featureFlag, TEST_ENDPOINT);
        assertNull(feature.getTelemetry().getMetadata().get("AllocationId"));
    }

    @Test
    public void testVariantsParsing() {
        String flagValue = "{\"id\":\"TestFeature\",\"enabled\":true,"
            + "\"variants\":["
            + "{\"name\":\"Red\",\"configuration_value\":\"#FF0000\",\"status_override\":\"Enabled\"},"
            + "{\"name\":\"Green\",\"configuration_value\":\"#00FF00\",\"status_override\":\"None\"}"
            + "]}";
        FeatureFlagConfigurationSetting featureFlag = createItemFeatureFlag(
            ".appconfig.featureflag/", "TestFeature", flagValue, FEATURE_LABEL, FEATURE_FLAG_CONTENT_TYPE, TEST_E_TAG);

        Feature feature = FeatureFlagClient.createFeature(featureFlag, TEST_ENDPOINT);

        assertNull(feature.getAllocation());
        assertEquals(2, feature.getVariants().size());

        Variant redVariant = feature.getVariants().get(0);
        assertEquals("Red", redVariant.getName());
        assertEquals("#FF0000", redVariant.getConfigurationValue());
        assertEquals("Enabled", redVariant.getStatusOverride());

        Variant greenVariant = feature.getVariants().get(1);
        assertEquals("Green", greenVariant.getName());
        assertEquals("#00FF00", greenVariant.getConfigurationValue());
        assertEquals("None", greenVariant.getStatusOverride());
    }

    @Test
    public void testAllocationParsing() {
        String flagValue = "{\"id\":\"TestFeature\",\"enabled\":true,"
            + "\"allocation\":{"
            + "\"default_when_enabled\":\"Red\","
            + "\"default_when_disabled\":\"Off\","
            + "\"seed\":\"testSeed\","
            + "\"user\":[{\"variant\":\"Green\",\"users\":[\"user1\",\"user2\"]}],"
            + "\"group\":[{\"variant\":\"Blue\",\"groups\":[\"group1\"]}],"
            + "\"percentile\":[{\"variant\":\"Red\",\"from\":0,\"to\":50},{\"variant\":\"Green\",\"from\":50,\"to\":100}]"
            + "}}";
        FeatureFlagConfigurationSetting featureFlag = createItemFeatureFlag(
            ".appconfig.featureflag/", "TestFeature", flagValue, FEATURE_LABEL, FEATURE_FLAG_CONTENT_TYPE, TEST_E_TAG);

        Feature feature = FeatureFlagClient.createFeature(featureFlag, TEST_ENDPOINT);

        assertNull(feature.getVariants());
        Allocation allocation = feature.getAllocation();
        assertEquals("Red", allocation.getDefaultWhenEnabled());
        assertEquals("Off", allocation.getDefaultWhenDisabled());
        assertEquals("testSeed", allocation.getSeed());

        assertEquals(1, allocation.getUser().size());
        assertEquals("Green", allocation.getUser().get(0).getVariant());
        assertEquals(2, allocation.getUser().get(0).getUsers().size());
        assertTrue(allocation.getUser().get(0).getUsers().contains("user1"));
        assertTrue(allocation.getUser().get(0).getUsers().contains("user2"));

        assertEquals(1, allocation.getGroup().size());
        assertEquals("Blue", allocation.getGroup().get(0).getVariant());
        assertEquals(1, allocation.getGroup().get(0).getGroups().size());
        assertTrue(allocation.getGroup().get(0).getGroups().contains("group1"));

        assertEquals(2, allocation.getPercentile().size());
        assertEquals("Red", allocation.getPercentile().get(0).getVariant());
        assertEquals(0.0, allocation.getPercentile().get(0).getFrom());
        assertEquals(50.0, allocation.getPercentile().get(0).getTo());
        assertEquals("Green", allocation.getPercentile().get(1).getVariant());
        assertEquals(50.0, allocation.getPercentile().get(1).getFrom());
        assertEquals(100.0, allocation.getPercentile().get(1).getTo());
    }

    @Test
    public void testVariantsAndAllocationTogether() {
        String flagValue = "{\"id\":\"TestFeature\",\"enabled\":true,"
            + "\"variants\":["
            + "{\"name\":\"Red\",\"configuration_value\":\"#FF0000\"},"
            + "{\"name\":\"Green\",\"configuration_value\":\"#00FF00\"}"
            + "],"
            + "\"allocation\":{"
            + "\"default_when_enabled\":\"Red\","
            + "\"percentile\":[{\"variant\":\"Red\",\"from\":0,\"to\":50},{\"variant\":\"Green\",\"from\":50,\"to\":100}]"
            + "}}";
        FeatureFlagConfigurationSetting featureFlag = createItemFeatureFlag(
            ".appconfig.featureflag/", "TestFeature", flagValue, FEATURE_LABEL, FEATURE_FLAG_CONTENT_TYPE, TEST_E_TAG);

        Feature feature = FeatureFlagClient.createFeature(featureFlag, TEST_ENDPOINT);

        // Test variants
        assertEquals(2, feature.getVariants().size());
        assertEquals("Red", feature.getVariants().get(0).getName());
        assertEquals("Green", feature.getVariants().get(1).getName());

        // Test allocation
        Allocation allocation = feature.getAllocation();
        assertEquals("Red", allocation.getDefaultWhenEnabled());
        assertEquals(2, allocation.getPercentile().size());
    }

    @Test
    public void testVariantsWithComplexConfigurationValue() {
        String flagValue = "{\"id\":\"TestFeature\",\"enabled\":true,"
            + "\"variants\":["
            + "{\"name\":\"SimpleString\",\"configuration_value\":\"hello\"},"
            + "{\"name\":\"Number\",\"configuration_value\":42},"
            + "{\"name\":\"Boolean\",\"configuration_value\":true},"
            + "{\"name\":\"Object\",\"configuration_value\":{\"key\":\"value\",\"nested\":{\"prop\":123}}}"
            + "]}";
        FeatureFlagConfigurationSetting featureFlag = createItemFeatureFlag(
            ".appconfig.featureflag/", "TestFeature", flagValue, FEATURE_LABEL, FEATURE_FLAG_CONTENT_TYPE, TEST_E_TAG);

        Feature feature = FeatureFlagClient.createFeature(featureFlag, TEST_ENDPOINT);

        assertEquals(4, feature.getVariants().size());

        assertEquals("hello", feature.getVariants().get(0).getConfigurationValue());
        assertEquals(42, feature.getVariants().get(1).getConfigurationValue());
        assertEquals(true, feature.getVariants().get(2).getConfigurationValue());

        // For complex objects, Jackson will parse them as LinkedHashMap
        assertTrue(feature.getVariants().get(3).getConfigurationValue() instanceof LinkedHashMap);
    }

    @Test
    public void testFeatureFlagWithoutVariantsOrAllocation() {
        String flagValue = "{\"id\":\"TestFeature\",\"enabled\":true}";
        FeatureFlagConfigurationSetting featureFlag = createItemFeatureFlag(
            ".appconfig.featureflag/", "TestFeature", flagValue, FEATURE_LABEL, FEATURE_FLAG_CONTENT_TYPE, TEST_E_TAG);

        Feature feature = FeatureFlagClient.createFeature(featureFlag, TEST_ENDPOINT);

        assertNull(feature.getVariants());
        assertNull(feature.getAllocation());
        assertEquals("TestFeature", feature.getId());
        assertTrue(feature.isEnabled());
    }

    @Test
    public void loadFeatureFlagsWithTagsFilterTest() {
        List<ConfigurationSetting> settings = List.of(new FeatureFlagConfigurationSetting("Alpha", false));
        WatchedConfigurationSettings featureFlags = new WatchedConfigurationSettings(null, settings);
        when(clientMock.listSettingsByPage(Mockito.any(), Mockito.any(Context.class))).thenReturn(featureFlags);

        List<String> tagsFilter = Arrays.asList("env=prod", "team=backend");
        featureFlagClient.loadFeatureFlags(clientMock, null, emptyLabelList, tagsFilter, context);

        // Capture the SettingSelector passed to listSettingsByPage
        ArgumentCaptor<SettingSelector> selectorCaptor = ArgumentCaptor.forClass(SettingSelector.class);
        Mockito.verify(clientMock).listSettingsByPage(selectorCaptor.capture(), Mockito.any(Context.class));

        SettingSelector capturedSelector = selectorCaptor.getValue();
        assertEquals(2, capturedSelector.getTagsFilter().size());
        assertEquals("env=prod", capturedSelector.getTagsFilter().get(0));
        assertEquals("team=backend", capturedSelector.getTagsFilter().get(1));
    }

    @Test
    public void loadFeatureFlagsWithNullTagsFilterTest() {
        List<ConfigurationSetting> settings = List.of(new FeatureFlagConfigurationSetting("Alpha", false));
        WatchedConfigurationSettings featureFlags = new WatchedConfigurationSettings(null, settings);
        when(clientMock.listSettingsByPage(Mockito.any(), Mockito.any(Context.class))).thenReturn(featureFlags);

        featureFlagClient.loadFeatureFlags(clientMock, null, emptyLabelList, null, context);

        // Capture the SettingSelector passed to listSettingsByPage
        ArgumentCaptor<SettingSelector> selectorCaptor = ArgumentCaptor.forClass(SettingSelector.class);
        Mockito.verify(clientMock).listSettingsByPage(selectorCaptor.capture(), Mockito.any(Context.class));

        SettingSelector capturedSelector = selectorCaptor.getValue();
        // Tags filter should not be set when null
        assertNull(capturedSelector.getTagsFilter());
    }

    @Test
    public void loadFeatureFlagsWithEmptyTagsFilterTest() {
        List<ConfigurationSetting> settings = List.of(new FeatureFlagConfigurationSetting("Alpha", false));
        WatchedConfigurationSettings featureFlags = new WatchedConfigurationSettings(null, settings);
        when(clientMock.listSettingsByPage(Mockito.any(), Mockito.any(Context.class))).thenReturn(featureFlags);

        List<String> emptyTags = List.of();
        featureFlagClient.loadFeatureFlags(clientMock, null, emptyLabelList, emptyTags, context);

        // Capture the SettingSelector passed to listSettingsByPage
        ArgumentCaptor<SettingSelector> selectorCaptor = ArgumentCaptor.forClass(SettingSelector.class);
        Mockito.verify(clientMock).listSettingsByPage(selectorCaptor.capture(), Mockito.any(Context.class));

        SettingSelector capturedSelector = selectorCaptor.getValue();
        // Tags filter should not be set when empty
        assertNull(capturedSelector.getTagsFilter());
    }

    @Test
    public void loadFeatureFlagsWithTagsFilterMultipleLabelsTest() {
        List<ConfigurationSetting> settings = List.of(new FeatureFlagConfigurationSetting("Alpha", false));
        WatchedConfigurationSettings featureFlags = new WatchedConfigurationSettings(null, settings);
        when(clientMock.listSettingsByPage(Mockito.any(), Mockito.any(Context.class))).thenReturn(featureFlags);

        String[] multiLabelList = { "dev", "prod" };
        List<String> tagsFilter = Arrays.asList("env=staging");
        featureFlagClient.loadFeatureFlags(clientMock, null, multiLabelList, tagsFilter, context);

        // Capture all SettingSelector instances passed to listFeatureFlags (one per label)
        ArgumentCaptor<SettingSelector> selectorCaptor = ArgumentCaptor.forClass(SettingSelector.class);
        Mockito.verify(clientMock, Mockito.times(2)).listSettingsByPage(selectorCaptor.capture(),
            Mockito.any(Context.class));

        // Both calls should have the tags filter set
        for (SettingSelector capturedSelector : selectorCaptor.getAllValues()) {
            assertEquals(1, capturedSelector.getTagsFilter().size());
            assertEquals("env=staging", capturedSelector.getTagsFilter().get(0));
        }
    }

    /**
     * Walks the config-level telemetry flow end-to-end: an initial load with Seed+Telemetry must populate the shared
     * FeatureFlagTracing reference that FeatureFlagClient hands to the HTTP pipeline through the request Context. The
     * same reference is read by TracingInfo on every subsequent request, so the FFFeatures string it produces must
     * track the latest load. After resetting and reloading with telemetry disabled, the reference must report Seed only.
     */
    @Test
    public void correlationContextReflectsLoadedFeatureFlagTracing() {
        FeatureFlagConfigurationSetting seedAndTelemetry = createItemFeatureFlag(
            ".appconfig.featureflag/", "SeedTelemetryFlag",
            "{\"id\":\"SeedTelemetryFlag\",\"enabled\":true,"
                + "\"allocation\":{\"seed\":\"abc\"},"
                + "\"telemetry\":{\"enabled\":true}}",
            FEATURE_LABEL, FEATURE_FLAG_CONTENT_TYPE, TEST_E_TAG);
        WatchedConfigurationSettings firstLoad = new WatchedConfigurationSettings(null,
            List.of((ConfigurationSetting) seedAndTelemetry));
        when(clientMock.listSettingsByPage(Mockito.any(), Mockito.any(Context.class))).thenReturn(firstLoad);

        // Step 2: initial load.
        featureFlagClient.loadFeatureFlags(clientMock, null, emptyLabelList, null, context);

        // Pull the live FeatureFlagTracing reference out of the Context the client received during load. This is the
        // same reference TracingInfo caches and reads on every outbound request (including refresh checks that pass
        // a null FeatureFlagTracing through the Context).
        ArgumentCaptor<Context> contextCaptor = ArgumentCaptor.forClass(Context.class);
        Mockito.verify(clientMock).listSettingsByPage(Mockito.any(), contextCaptor.capture());
        FeatureFlagTracing ffTracing = (FeatureFlagTracing) contextCaptor.getValue()
            .getData("FeatureFlagTracing").orElse(null);
        assertNotNull(ffTracing, "FeatureFlagClient must publish its tracing instance through the request Context");

        // Steps 3 + 4: the shared reference now advertises Seed+Telemetry for subsequent requests.
        assertEquals("Seed+Telemetry", ffTracing.createFFFeaturesString(),
            "FFFeatures after initial load should be Seed+Telemetry");

        // Steps 5 + 6: update FF to disable telemetry, then reset + reload (as AzureAppConfigDataLoader.load does).
        FeatureFlagConfigurationSetting seedOnly = createItemFeatureFlag(
            ".appconfig.featureflag/", "SeedTelemetryFlag",
            "{\"id\":\"SeedTelemetryFlag\",\"enabled\":true,"
                + "\"allocation\":{\"seed\":\"abc\"},"
                + "\"telemetry\":{\"enabled\":false}}",
            FEATURE_LABEL, FEATURE_FLAG_CONTENT_TYPE, TEST_E_TAG);
        WatchedConfigurationSettings secondLoad = new WatchedConfigurationSettings(null,
            List.of((ConfigurationSetting) seedOnly));
        when(clientMock.listSettingsByPage(Mockito.any(), Mockito.any(Context.class))).thenReturn(secondLoad);

        featureFlagClient.resetTelemetry();
        featureFlagClient.loadFeatureFlags(clientMock, null, emptyLabelList, null, context);

        // Steps 7 + 8: the same shared reference now advertises Seed only.
        assertEquals("Seed", ffTracing.createFFFeaturesString(),
            "FFFeatures after reload with telemetry disabled should be Seed only");
        assertFalse(ffTracing.createFFFeaturesString().contains("Telemetry"));
    }
}
