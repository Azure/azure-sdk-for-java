// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.spring.cloud.appconfiguration.config.implementation;

import static com.azure.spring.cloud.appconfiguration.config.implementation.AppConfigurationConstants.CONDITIONS;
import static com.azure.spring.cloud.appconfiguration.config.implementation.AppConfigurationConstants.DEFAULT_REQUIREMENT_TYPE;
import static com.azure.spring.cloud.appconfiguration.config.implementation.AppConfigurationConstants.E_TAG;
import static com.azure.spring.cloud.appconfiguration.config.implementation.AppConfigurationConstants.FEATURE_FLAG_CONTENT_TYPE;
import static com.azure.spring.cloud.appconfiguration.config.implementation.AppConfigurationConstants.FEATURE_FLAG_PREFIX;
import static com.azure.spring.cloud.appconfiguration.config.implementation.AppConfigurationConstants.FEATURE_FLAG_REFERENCE;
import static com.azure.spring.cloud.appconfiguration.config.implementation.AppConfigurationConstants.REQUIREMENT_TYPE_SERVICE;
import static com.azure.spring.cloud.appconfiguration.config.implementation.AppConfigurationConstants.SELECT_ALL_FEATURE_FLAGS;
import static com.azure.spring.cloud.appconfiguration.config.implementation.AppConfigurationConstants.TELEMETRY;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import com.azure.core.util.Context;
import com.azure.data.appconfiguration.models.ConfigurationSetting;
import com.azure.data.appconfiguration.models.FeatureFilter;
import com.azure.data.appconfiguration.models.FeatureFlag;
import com.azure.data.appconfiguration.models.FeatureFlagAllocation;
import com.azure.data.appconfiguration.models.FeatureFlagConfigurationSetting;
import com.azure.data.appconfiguration.models.FeatureFlagFilter;
import com.azure.data.appconfiguration.models.FeatureFlagSelector;
import com.azure.data.appconfiguration.models.FeatureFlagVariantDefinition;
import com.azure.data.appconfiguration.models.RequirementType;
import com.azure.data.appconfiguration.models.SettingSelector;
import com.azure.spring.cloud.appconfiguration.config.implementation.configuration.WatchedConfigurationSettings;
import com.azure.spring.cloud.appconfiguration.config.implementation.feature.entity.Allocation;
import com.azure.spring.cloud.appconfiguration.config.implementation.feature.entity.Feature;
import com.azure.spring.cloud.appconfiguration.config.implementation.feature.entity.FeatureTelemetry;
import com.azure.spring.cloud.appconfiguration.config.implementation.feature.entity.Variant;
import com.azure.spring.cloud.appconfiguration.config.implementation.http.policy.FeatureFlagTracing;
import com.azure.spring.cloud.appconfiguration.config.implementation.properties.FeatureFlagKeyValueSelector;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

/**
 * Loads sets of feature flags, and de-duplicates the results with previously loaded feature flags. Newer Feature Flags
 * take priority.
 */
@Component
class FeatureFlagLoader {

    private static final Logger LOGGER = LoggerFactory
        .getLogger(FeatureFlagLoader.class);

    private final Map<String, Feature> properties = new LinkedHashMap<>();

    private static final ObjectMapper CASE_INSENSITIVE_MAPPER = JsonMapper.builder()
        .configure(MapperFeature.ACCEPT_CASE_INSENSITIVE_PROPERTIES, true).build();
    
    private final FeatureFlagTracing tracing = new FeatureFlagTracing();

    /**
     * <p>
     * Gets settings from Azure/Cache to set as configurations. Updates the cache.
     * </p>
     *
     * <p>
     * <b>Note</b>: Doesn't update Feature Management, just stores values in cache. Call {@code initFeatures} to update
     * Feature Management, but make sure its done in the last {@code AppConfigurationPropertySource}
     * AppConfigurationPropertySource}
     * </p>
     *
     */
    List<WatchedConfigurationSettings> loadFeatureFlags(AppConfigurationReplicaClient replicaClient, String customKeyFilter,
        String[] labelFilter, List<String> tagsFilter, Context context) {
        List<WatchedConfigurationSettings> loadedFeatureFlags = new ArrayList<>();

        String keyFilter = SELECT_ALL_FEATURE_FLAGS;

        if (StringUtils.hasText(customKeyFilter)) {
            keyFilter = FEATURE_FLAG_PREFIX + customKeyFilter;
        }

        List<String> labels = new ArrayList<>(Arrays.asList(labelFilter));
        Collections.reverse(labels);

        Context featureFlagContext = context.addData("FeatureFlagTracing", tracing);

        for (String label : labels) {
            SettingSelector settingSelector = new SettingSelector().setKeyFilter(keyFilter).setLabelFilter(label);

            if (tagsFilter != null && !tagsFilter.isEmpty()) {
                settingSelector.setTagsFilter(tagsFilter);
            }

            WatchedConfigurationSettings features = replicaClient.listSettingsByPage(settingSelector, featureFlagContext);
            loadedFeatureFlags.add(processFeatureFlags(features, replicaClient.getOriginClient()));
        }
        return loadedFeatureFlags;
    }

    /**
     * Loads dedicated feature flag resources and retains their selectors for refresh checks.
     *
     * @param replicaClient the active replica client
     * @param selector the Spring feature flag selector
     * @param labelFilter selected labels in Spring priority order
     * @param tagsFilter selected tags
     * @param context request context
     * @return the selectors with page ETags captured from the load
     */
    List<FeatureFlagSelector> loadEnhancedFeatureFlags(AppConfigurationReplicaClient replicaClient,
        FeatureFlagKeyValueSelector selector, String[] labelFilter, List<String> tagsFilter, Context context) {
        List<FeatureFlagSelector> watchedSelectors = new ArrayList<>();
        List<String> labels = new ArrayList<>(Arrays.asList(labelFilter));
        Collections.reverse(labels);

        String nameFilter = StringUtils.hasText(selector.getNameFilter())
            ? selector.getNameFilter() : selector.getKeyFilter();
        Context featureFlagContext = context.addData("FeatureFlagTracing", tracing);

        for (String label : labels) {
            FeatureFlagSelector featureFlagSelector = new FeatureFlagSelector().setLabelFilter(label);
            if (StringUtils.hasText(nameFilter)) {
                featureFlagSelector.setNameFilter(nameFilter);
            }
            if (tagsFilter != null && !tagsFilter.isEmpty()) {
                featureFlagSelector.setTagsFilter(tagsFilter);
            }

            List<FeatureFlag> featureFlags = replicaClient.listFeatureFlagsByPage(featureFlagSelector,
                featureFlagContext);
            for (FeatureFlag featureFlag : featureFlags) {
                updateTelemetry(featureFlag);
                properties.put(FEATURE_FLAG_PREFIX + featureFlag.getName(),
                    createFeature(featureFlag, replicaClient.getOriginClient()));
            }
            watchedSelectors.add(featureFlagSelector);
        }
        return watchedSelectors;
    }

    WatchedConfigurationSettings processFeatureFlags(WatchedConfigurationSettings features, String endpoint) {
        processFeatureFlags(features.getConfigurationSettings(), endpoint);
        return features;
    }

    void processFeatureFlags(List<ConfigurationSetting> features, String endpoint) {
        // Reading In Features
        for (ConfigurationSetting setting : features) {
            if (setting instanceof FeatureFlagConfigurationSetting
                && FEATURE_FLAG_CONTENT_TYPE.equals(setting.getContentType())) {
                FeatureFlagConfigurationSetting featureFlag = (FeatureFlagConfigurationSetting) setting;
                updateTelemetry(featureFlag);
                Feature feature = createFeature(featureFlag, endpoint);
                if (feature != null) {
                    properties.put(featureFlag.getKey(), feature);
                } else {
                    LOGGER.warn("Skipping invalid feature flag: {}", featureFlag.getKey());
                }
            }
        }
    }

    /**
     * Creates a {@code Feature} from a {@code KeyValueItem}
     *
     * @param item Used to create Features before being converted to be set into properties.
     * @return Feature created from KeyValueItem
     */
    protected static Feature createFeature(FeatureFlagConfigurationSetting item, String originEndpoint) {
        String requirementType = DEFAULT_REQUIREMENT_TYPE;
        FeatureTelemetry featureTelemetry = null;
        Feature feature = null;
        try {
            JsonNode node = CASE_INSENSITIVE_MAPPER.readTree(item.getValue());
            JsonNode conditions = node.get(CONDITIONS);
            if (conditions != null && conditions.get(REQUIREMENT_TYPE_SERVICE) != null) {
                requirementType = conditions.get(REQUIREMENT_TYPE_SERVICE).asString();
            }
            JsonNode telemetryNode = node.get(TELEMETRY);
            if (telemetryNode != null && !telemetryNode.isEmpty()) {
                featureTelemetry = CASE_INSENSITIVE_MAPPER.convertValue(telemetryNode, FeatureTelemetry.class);
            }

            feature = new Feature(item, requirementType, featureTelemetry);

            // Parse variants if present
            JsonNode variantsNode = node.get("variants");
            if (variantsNode != null && variantsNode.isArray()) {
                List<Variant> variants = new ArrayList<>();
                for (JsonNode variantNode : variantsNode) {
                    Variant variant = CASE_INSENSITIVE_MAPPER.convertValue(variantNode, Variant.class);
                    variants.add(variant);
                }
                feature.setVariants(variants);
            }

            // Parse allocation if present
            JsonNode allocationNode = node.get("allocation");
            if (allocationNode != null && !allocationNode.isNull()) {
                Allocation allocation = CASE_INSENSITIVE_MAPPER.convertValue(allocationNode, Allocation.class);
                feature.setAllocation(allocation);
            }

            if (feature.getTelemetry() != null) {
                final FeatureTelemetry telemetry = feature.getTelemetry();
                if (telemetry.isEnabled()) {
                    final Map<String, String> originMetadata = telemetry.getMetadata();
                    originMetadata.put(E_TAG, item.getETag());
                    if (originEndpoint != null && !originEndpoint.isEmpty()) {
                        final String labelPart = !StringUtils.hasText(item.getLabel()) ? ""
                            : String.format("?label=%s", item.getLabel());
                        originMetadata.put(FEATURE_FLAG_REFERENCE,
                            String.format("%s/kv/%s%s", originEndpoint, item.getKey(), labelPart));
                    }
                    originMetadata.put("AllocationId", generateAllocationId(node));
                }
            }
        } catch (JacksonException e) {
            LOGGER.error("Error parsing feature flag value for key: {}", item.getKey(), e);
        }
        return feature;
    }

    private static Feature createFeature(FeatureFlag item, String originEndpoint) {
        String requirementType = DEFAULT_REQUIREMENT_TYPE;
        List<FeatureFlagFilter> clientFilters = new ArrayList<>();
        if (item.getConditions() != null) {
            RequirementType resourceRequirementType = item.getConditions().getRequirementType();
            if (resourceRequirementType != null) {
                requirementType = resourceRequirementType.toString();
            }
            if (item.getConditions().getFilters() != null) {
                for (FeatureFilter filter : item.getConditions().getFilters()) {
                    FeatureFlagFilter clientFilter = new FeatureFlagFilter(filter.getName());
                    if (filter.getParameters() != null) {
                        Map<String, Object> parameters = new LinkedHashMap<>();
                        filter.getParameters().forEach((name, value) ->
                            parameters.put(name, parseFilterParameter(value)));
                        clientFilter.setParameters(parameters);
                    }
                    clientFilters.add(clientFilter);
                }
            }
        }

        FeatureTelemetry telemetry = null;
        if (item.getTelemetry() != null) {
            telemetry = new FeatureTelemetry();
            telemetry.setEnabled(item.getTelemetry().isEnabled());
            if (item.getTelemetry().getMetadata() != null) {
                telemetry.setMetadata(new LinkedHashMap<>(item.getTelemetry().getMetadata()));
            }
        }

        Feature feature = new Feature(item.getName(), item.getDescription(), item.isEnabled(), clientFilters,
            requirementType, telemetry);
        List<Variant> variants = createVariants(item.getVariants());
        feature.setVariants(variants);
        feature.setAllocation(createAllocation(item.getAllocation()));

        if (telemetry != null && telemetry.isEnabled()) {
            Map<String, String> metadata = telemetry.getMetadata();
            metadata.put(E_TAG, item.getETag());
            if (originEndpoint != null && !originEndpoint.isEmpty()) {
                String labelPart = !StringUtils.hasText(item.getLabel())
                    ? "" : String.format("?label=%s", item.getLabel());
                metadata.put(FEATURE_FLAG_REFERENCE,
                    String.format("%s/ff/%s%s", originEndpoint, item.getName(), labelPart));
            }
            metadata.put("AllocationId", generateResourceAllocationId(feature.getAllocation(), variants));
        }
        return feature;
    }

    private static Object parseFilterParameter(String value) {
        if (StringUtils.hasText(value)) {
            String trimmedValue = value.trim();
            if (trimmedValue.startsWith("{") || trimmedValue.startsWith("[")) {
                try {
                    JsonNode node = CASE_INSENSITIVE_MAPPER.readTree(value);
                    return CASE_INSENSITIVE_MAPPER.convertValue(node, Object.class);
                } catch (JacksonException e) {
                    return value;
                }
            }
        }
        return value;
    }

    private static List<Variant> createVariants(List<FeatureFlagVariantDefinition> definitions) {
        if (definitions == null) {
            return null;
        }
        List<Variant> variants = new ArrayList<>();
        for (FeatureFlagVariantDefinition definition : definitions) {
            Object value = definition.getValue();
            if (value != null && definition.getContentType() != null
                && definition.getContentType().toLowerCase(java.util.Locale.ROOT).startsWith("application/json")) {
                try {
                    JsonNode valueNode = CASE_INSENSITIVE_MAPPER.readTree((String) value);
                    value = CASE_INSENSITIVE_MAPPER.convertValue(valueNode, Object.class);
                } catch (JacksonException e) {
                    LOGGER.warn("Error parsing JSON value for feature flag variant: {}", definition.getName(), e);
                }
            }
            String statusOverride = definition.getStatusOverride() == null
                ? null : definition.getStatusOverride().toString();
            variants.add(new Variant(definition.getName(), value, statusOverride));
        }
        return variants;
    }

    private static Allocation createAllocation(FeatureFlagAllocation resourceAllocation) {
        if (resourceAllocation == null) {
            return null;
        }
        Allocation allocation = new Allocation();
        allocation.setDefaultWhenDisabled(resourceAllocation.getDefaultWhenDisabled());
        allocation.setDefaultWhenEnabled(resourceAllocation.getDefaultWhenEnabled());
        allocation.setSeed(resourceAllocation.getSeed());

        if (resourceAllocation.getUser() != null) {
            List<Allocation.UserAllocation> users = new ArrayList<>();
            resourceAllocation.getUser().forEach(user -> {
                Allocation.UserAllocation converted = new Allocation.UserAllocation();
                converted.setVariant(user.getVariant());
                converted.setUsers(user.getUsers());
                users.add(converted);
            });
            allocation.setUser(users);
        }
        if (resourceAllocation.getGroup() != null) {
            List<Allocation.GroupAllocation> groups = new ArrayList<>();
            resourceAllocation.getGroup().forEach(group -> {
                Allocation.GroupAllocation converted = new Allocation.GroupAllocation();
                converted.setVariant(group.getVariant());
                converted.setGroups(group.getGroups());
                groups.add(converted);
            });
            allocation.setGroup(groups);
        }
        if (resourceAllocation.getPercentile() != null) {
            List<Allocation.PercentileAllocation> percentiles = new ArrayList<>();
            resourceAllocation.getPercentile().forEach(percentile -> {
                Allocation.PercentileAllocation converted = new Allocation.PercentileAllocation();
                converted.setVariant(percentile.getVariant());
                converted.setFrom(percentile.getFrom());
                converted.setTo(percentile.getTo());
                percentiles.add(converted);
            });
            allocation.setPercentile(percentiles);
        }
        return allocation;
    }

    private static String generateResourceAllocationId(Allocation allocation, List<Variant> variants) {
        if (allocation == null) {
            return null;
        }
        List<String> allocatedVariants = new ArrayList<>();
        StringBuilder allocationId = new StringBuilder("seed=").append(
            allocation.getSeed() == null ? "" : allocation.getSeed());
        String defaultWhenEnabled = allocation.getDefaultWhenEnabled();
        if (defaultWhenEnabled != null) {
            allocatedVariants.add(defaultWhenEnabled);
        }
        allocationId.append("\ndefault_when_enabled=").append(defaultWhenEnabled == null ? "" : defaultWhenEnabled);

        List<Allocation.PercentileAllocation> percentileAllocations = allocation.getPercentile() == null
            ? new ArrayList<>() : allocation.getPercentile().stream()
                .filter(p -> p.getFrom() != null && p.getTo() != null && !p.getFrom().equals(p.getTo()))
                .sorted(Comparator.comparing(Allocation.PercentileAllocation::getFrom))
                .collect(Collectors.toList());
        allocationId.append("\npercentiles=");
        for (Allocation.PercentileAllocation percentile : percentileAllocations) {
            if (percentile.getVariant() != null) {
                allocatedVariants.add(percentile.getVariant());
            }
            allocationId.append(percentile.getFrom()).append(",")
                .append(Base64.getEncoder().encodeToString(
                    Objects.toString(percentile.getVariant(), "").getBytes(StandardCharsets.UTF_8)))
                .append(",").append(percentile.getTo()).append(";");
        }
        if (!percentileAllocations.isEmpty()) {
            allocationId.setLength(allocationId.length() - 1);
        }

        if (allocatedVariants.isEmpty() && allocation.getSeed() == null) {
            return null;
        }

        allocationId.append("\nvariants=");
        if (variants != null) {
            List<Variant> sortedVariants = variants.stream()
                .filter(variant -> allocatedVariants.contains(variant.getName()))
                .sorted(Comparator.comparing(Variant::getName))
                .collect(Collectors.toList());
            for (Variant variant : sortedVariants) {
                allocationId.append(Base64.getEncoder().encodeToString(
                    Objects.toString(variant.getName(), "").getBytes(StandardCharsets.UTF_8))).append(",");
                Object configurationValue = variant.getConfigurationValue();
                if (configurationValue instanceof Map<?, ?>) {
                    Map<String, Object> configMap = new TreeMap<>();
                    ((Map<?, ?>) configurationValue).forEach((key, value) -> {
                        if (key instanceof String) {
                            configMap.put((String) key, value);
                        }
                    });
                    allocationId.append(configMap);
                }
                allocationId.append(";");
            }
            if (!sortedVariants.isEmpty()) {
                allocationId.setLength(allocationId.length() - 1);
            }
        }

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(allocationId.toString().getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(Arrays.copyOf(hashBytes, 15));
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not available", e);
        }
    }

    /**
     * @return the properties
     */
    public List<Feature> getFeatureFlags() {
        return properties.values().stream().toList();
    }
    
    public void resetTelemetry() {
        tracing.resetFeatureFilterTelemetry();
    }
    
    /**
     * Looks at each filter used in a Feature Flag to check what types it is using.
     * 
     * @param featureFlag FeatureFlagConfigurationSetting
     * @param tracing The TracingInfo for this store.
     */
    private void updateTelemetry(FeatureFlagConfigurationSetting featureFlag) {
        for (FeatureFlagFilter filter : featureFlag.getClientFilters()) {
            tracing.updateFeatureFilterTelemetry(filter.getName());
        }

        // Track telemetry and seed usage from the feature flag value
        try {
            JsonNode node = CASE_INSENSITIVE_MAPPER.readTree(featureFlag.getValue());

            // Check for telemetry enabled
            JsonNode telemetryNode = node.get(TELEMETRY);
            if (telemetryNode != null && !telemetryNode.isEmpty()) {
                JsonNode enabledNode = telemetryNode.get("enabled");
                if (enabledNode != null && enabledNode.asBoolean()) {
                    tracing.setUsesTelemetry();
                }
            }

            // Check for allocation seed
            JsonNode allocationNode = node.get("allocation");
            if (allocationNode != null && allocationNode.has("seed")) {
                tracing.setUsesSeed();
            }

            // Track max variants
            JsonNode variantsNode = node.get("variants");
            if (variantsNode != null && variantsNode.isArray()) {
                tracing.updateMaxVariants(variantsNode.size());
            }
        } catch (JacksonException e) {
            LOGGER.warn("Error parsing feature flag telemetry for key: {}", featureFlag.getKey(), e);
        }
    }

    private void updateTelemetry(FeatureFlag featureFlag) {
        if (featureFlag.getConditions() != null && featureFlag.getConditions().getFilters() != null) {
            for (FeatureFilter filter : featureFlag.getConditions().getFilters()) {
                tracing.updateFeatureFilterTelemetry(filter.getName());
            }
        }
        if (featureFlag.getTelemetry() != null && featureFlag.getTelemetry().isEnabled()) {
            tracing.setUsesTelemetry();
        }
        if (featureFlag.getAllocation() != null && featureFlag.getAllocation().getSeed() != null) {
            tracing.setUsesSeed();
        }
        if (featureFlag.getVariants() != null) {
            tracing.updateMaxVariants(featureFlag.getVariants().size());
        }
    }

    /**
     * Generates a unique allocation ID for the feature flag based on its configuration.
     *
     * @param featureFlagValue The feature flag value as a map.
     * @return A unique allocation ID or null if the allocation is not valid.
     */
    static String generateAllocationId(JsonNode featureFlagValue) {
        StringBuilder allocationId = new StringBuilder();
        List<String> allocatedVariants = new ArrayList<>();

        // Retrieve allocation object
        JsonNode allocation = featureFlagValue.get("allocation");
        if (allocation == null) {
            return null;
        }

        // Seed
        allocationId.append("seed=").append(allocation.has("seed") ? allocation.get("seed").asString() : "");

        // DefaultWhenEnabled
        if (allocation.has("default_when_enabled")) {
            allocatedVariants.add(allocation.get("default_when_enabled").asString());
        }
        allocationId.append("\ndefault_when_enabled=").append(allocation.has("default_when_enabled") ? allocation.get("default_when_enabled").asString() : "");

        // Percentile
        allocationId.append("\npercentiles=");
        JsonNode percentile = allocation.get("percentile");
        List<JsonNode> percentileAllocations = new ArrayList<>();
        if (percentile != null && percentile.isArray()) {
            percentile.forEach(p -> {
                if (!Objects.equals(p.get("from").asString(), p.get("to").asString())) {
                    percentileAllocations.add(p);
                }
            });
            percentileAllocations.sort(Comparator.comparing(p -> p.get("from").asInt()));
        }

        for (JsonNode percentileAllocation : percentileAllocations) {
            if (percentileAllocation.has("variant")) {
                allocatedVariants.add(percentileAllocation.get("variant").asString());
            }
        }

        allocationId.append(percentileAllocations.stream()
            .map(pa -> pa.get("from") + ","
                + Base64.getEncoder().encodeToString(pa.get("variant").asString().getBytes(StandardCharsets.UTF_8)) + ","
                + pa.get("to"))
            .collect(Collectors.joining(";")));

        if (allocatedVariants.isEmpty() && (allocation.get("seed") == null)) {
            return null;
        }

        // Variants
        allocationId.append("\nvariants=");
        List<Map<String, Object>> variantsValue = new ArrayList<>();
        JsonNode variantsNode = featureFlagValue.get("variants");
        if (variantsNode != null && variantsNode.isArray()) {
            variantsNode.forEach(variantNode -> {
                if (variantNode.isObject()) {
                    Map<String, Object> variantMap = new LinkedHashMap<>();
                    variantNode.properties().iterator().forEachRemaining(entry -> variantMap.put(entry.getKey(), entry.getValue()));
                    variantsValue.add(variantMap);
                }
            });
        }
        if (!variantsValue.isEmpty()) {
            List<Map<String, Object>> sortedVariants = variantsValue.stream()
                .filter(v -> allocatedVariants.contains((String) v.get("name")))
                .sorted(Comparator.comparing(v -> (String) v.get("name")))
                .collect(Collectors.toList());

            for (Map<String, Object> variant : sortedVariants) {
                allocationId.append(Base64.getEncoder().encodeToString(((String) variant.get("name")).getBytes(StandardCharsets.UTF_8))).append(",");
                Object configValue = variant.get("configuration_value");
                if (configValue instanceof Map) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> configMap = (Map<String, Object>) configValue;
                    allocationId.append(new TreeMap<>(configMap).toString());
                }
                allocationId.append(";");
            }
            if (!sortedVariants.isEmpty()) {
                allocationId.setLength(allocationId.length() - 1); // Remove trailing semicolon
            }
        }

        // Create a SHA-256 hash of the allocationId
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(allocationId.toString().getBytes(StandardCharsets.UTF_8));

            // Encode the first 15 bytes in Base64 URL-safe format
            return Base64.getUrlEncoder().withoutPadding().encodeToString(Arrays.copyOf(hashBytes, 15));
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not available", e);
        }
    }
}
