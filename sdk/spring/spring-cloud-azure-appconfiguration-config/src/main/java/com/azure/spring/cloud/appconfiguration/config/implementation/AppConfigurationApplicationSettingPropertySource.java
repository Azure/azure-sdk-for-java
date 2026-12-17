// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.spring.cloud.appconfiguration.config.implementation;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.source.InvalidConfigurationPropertyValueException;
import org.springframework.util.StringUtils;

import com.azure.core.util.Context;
import com.azure.data.appconfiguration.models.ConfigurationSetting;
import com.azure.data.appconfiguration.models.FeatureFlagConfigurationSetting;
import com.azure.data.appconfiguration.models.SecretReferenceConfigurationSetting;
import com.azure.data.appconfiguration.models.SettingSelector;
import com.azure.security.keyvault.secrets.models.KeyVaultSecret;
import static com.azure.spring.cloud.appconfiguration.config.implementation.AppConfigurationConstants.FEATURE_FLAG_CONTENT_TYPE;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Azure App Configuration PropertySource unique per Store Label(Profile) combo.
 *
 * <p>
 * i.e. If connecting to 2 stores and have 2 labels set 4 AppConfigurationPropertySources need to be created.
 * </p>
 */
class AppConfigurationApplicationSettingPropertySource extends AppConfigurationPropertySource {

    private static final Logger LOGGER = LoggerFactory
        .getLogger(AppConfigurationApplicationSettingPropertySource.class);

    private final AppConfigurationKeyVaultClientFactory keyVaultClientFactory;

    private final String keyFilter;

    private final String[] labelFilters;

    private final List<String> tagsFilter;

    protected List<ConfigurationSetting> featureFlagsList = new ArrayList<>();

    private static final String SNAPSHOT_REF_CONTENT_TYPE = "application/json; profile=\"https://azconfig.io/mime-profiles/snapshot-ref\"; charset=utf-8";

    private static final String SNAPSHOT_NAME_PROPERTY = "snapshot_name";

    private static final String[] KEY_VAULT_DNS_SUFFIXES = {
        ".vault.azure.net", ".vault.azure.cn", ".vault.usgovcloudapi.net", ".managedhsm.azure.net"
    };

    private static final ObjectMapper MAPPER = new ObjectMapper();

    protected final FeatureFlagClient featureFlagClient;

    AppConfigurationApplicationSettingPropertySource(String name, AppConfigurationReplicaClient replicaClient,
        AppConfigurationKeyVaultClientFactory keyVaultClientFactory, String keyFilter, String[] labelFilters,
        List<String> tagsFilter, FeatureFlagClient featureFlagClient) {
        // The context alone does not uniquely define a PropertySource, append storeName
        // and label to uniquely define a PropertySource
        super(name + getLabelName(labelFilters), replicaClient);
        this.keyVaultClientFactory = keyVaultClientFactory;
        this.keyFilter = keyFilter;
        this.labelFilters = labelFilters;
        this.tagsFilter = tagsFilter;
        this.featureFlagClient = featureFlagClient;
    }

    /**
     * <p>
     * Gets settings from Azure/Cache to set as configurations. Updates the cache.
     * </p>
     *
     * @param keyPrefixTrimValues prefixs to trim from key values
     * @throws InvalidConfigurationPropertyValueException thrown if fails to parse Json content type
     */
    @Override
    public void initProperties(List<String> keyPrefixTrimValues, Context context)
        throws InvalidConfigurationPropertyValueException {

        replicaClient.getTracingInfo().resetAiConfigurationTracing();

        for (String label : labelFilters) {
            SettingSelector settingSelector = new SettingSelector().setKeyFilter(keyFilter + "*").setLabelFilter(label);

            if (tagsFilter != null && !tagsFilter.isEmpty()) {
                settingSelector.setTagsFilter(tagsFilter);
            }

            // * for wildcard match
            processConfigurationSettings(replicaClient.listSettings(settingSelector, context),
                settingSelector.getKeyFilter(),
                keyPrefixTrimValues, context);
        }

        featureFlagClient.processFeatureFlags(featureFlagsList, replicaClient.getOriginClient());
    }

    /**
     * Resolves snapshot references, transforms settings in order, and updates AI configuration tracing.
     *
     * @param settings settings loaded for the current selector
     * @param keyFilter selector key filter, including its trailing wildcard, used as the default trim prefix
     * @param keyPrefixTrimValues ordered key prefixes to trim, or null to derive the prefix from the key filter
     * @param context context propagated when resolving snapshot references
     * @throws InvalidConfigurationPropertyValueException if a snapshot reference, JSON value, or secret URI is invalid
     */
    protected void processConfigurationSettings(List<ConfigurationSetting> settings, String keyFilter,
        List<String> keyPrefixTrimValues, Context context)
        throws InvalidConfigurationPropertyValueException {
        // First resolve snapshot references
        settings = resolveSnapshotReferences(settings, context);

        for (ConfigurationSetting setting : settings) {
            replicaClient.getTracingInfo().updateAiConfigurationTracing(setting.getContentType());
            if (keyPrefixTrimValues == null && StringUtils.hasText(keyFilter)) {
                keyPrefixTrimValues = new ArrayList<>();
                keyPrefixTrimValues.add(keyFilter.substring(0, keyFilter.length() - 1));
            }
            processConfigurationSetting(setting, keyPrefixTrimValues);
        }
    }

    /**
     * Trims a setting's key and stores its ordinary, flattened JSON, or resolved Key Vault value, or collects
     * a snapshot feature flag for later processing. Existing properties with matching keys are overwritten.
     * Retrieval, snapshot-reference resolution, and tracing remain the caller's responsibility.
     *
     * @param setting setting to transform
     * @param keyPrefixTrimValues ordered key prefixes to trim, or null to leave prefixes intact
     * @throws InvalidConfigurationPropertyValueException if a JSON value or secret URI is invalid
     */
    void processConfigurationSetting(ConfigurationSetting setting, List<String> keyPrefixTrimValues)
        throws InvalidConfigurationPropertyValueException {
        String key = trimKey(setting.getKey(), keyPrefixTrimValues);
        if (setting instanceof SecretReferenceConfigurationSetting) {
            handleKeyVaultReference(key, (SecretReferenceConfigurationSetting) setting);
        } else if (setting instanceof FeatureFlagConfigurationSetting
            && FEATURE_FLAG_CONTENT_TYPE.equals(setting.getContentType())) {
            handleFeatureFlag(key, (FeatureFlagConfigurationSetting) setting, keyPrefixTrimValues);
        } else if (StringUtils.hasText(setting.getContentType())
            && JsonConfigurationParser.isJsonContentType(setting.getContentType())) {
            handleJson(setting, keyPrefixTrimValues);
        } else {
            properties.put(key, setting.getValue());
        }
    }

    private List<ConfigurationSetting> resolveSnapshotReferences(List<ConfigurationSetting> settings, Context context)
        throws InvalidConfigurationPropertyValueException {
        List<ConfigurationSetting> resolvedSettings = new ArrayList<>();
        for (ConfigurationSetting setting : settings) {
            if (SNAPSHOT_REF_CONTENT_TYPE.equals(setting.getContentType())) {
                String snapshotName = parseSnapshotName(setting);
                replicaClient.getTracingInfo().setUsesSnapshotReference();
                try {
                    for (ConfigurationSetting resolvedSetting : replicaClient.listSettingSnapshot(snapshotName, context)) {
                        if (!FEATURE_FLAG_CONTENT_TYPE.equals(resolvedSetting.getContentType())) {
                            resolvedSettings.add(resolvedSetting);
                        }
                    }
                } catch (com.azure.core.exception.HttpResponseException e) {
                    if (e.getResponse() == null || e.getResponse().getStatusCode() != 404) {
                        throw e;
                    }
                } finally {
                    replicaClient.getTracingInfo().resetUsesSnapshotReference();
                }
            } else if (setting instanceof FeatureFlagConfigurationSetting) {
                // Feature flags are only supported when loading a snapshot directly.
                LOGGER.warn("Feature Flag {} with key {} is being ignored when loading application settings.",
                    setting.getLabel(), setting.getKey());
            } else {
                resolvedSettings.add(setting);
            }
        }
        return resolvedSettings;
    }

    private static String parseSnapshotName(ConfigurationSetting setting)
        throws InvalidConfigurationPropertyValueException {
        if (!StringUtils.hasText(setting.getValue())) {
            throw invalidSnapshotReference(setting);
        }
        try {
            JsonNode snapshotReference = MAPPER.readTree(setting.getValue());
            JsonNode snapshotName = snapshotReference == null ? null : snapshotReference.get(SNAPSHOT_NAME_PROPERTY);
            if (snapshotName == null || !snapshotName.isString()
                || !StringUtils.hasText(snapshotName.stringValue())) {
                throw invalidSnapshotReference(setting);
            }
            return snapshotName.stringValue();
        } catch (JacksonException e) {
            throw invalidSnapshotReference(setting);
        }
    }

    private static InvalidConfigurationPropertyValueException invalidSnapshotReference(
        ConfigurationSetting setting) {
        return new InvalidConfigurationPropertyValueException(setting.getKey(), "<Redacted>",
            "Expected a JSON object containing a non-empty string property named 'snapshot_name'.");
    }

    /**
     * Given a Setting's Key Vault Reference stored in the Settings value, it will get its entry in Key Vault.
     *
     * @param key Application Setting name
     * @param secretReference {"uri": "&lt;your-vault-url&gt;/secret/&lt;secret&gt;/&lt;version&gt;"}
     * @throws InvalidConfigurationPropertyValueException
     */
    protected void handleKeyVaultReference(String key, SecretReferenceConfigurationSetting secretReference)
        throws InvalidConfigurationPropertyValueException {
        // Parsing Key Vault Reference for URI
        try {
            URI uri = new URI(secretReference.getSecretId());
            if (!isSupportedKeyVaultUri(uri)) {
                throw new InvalidConfigurationPropertyValueException(key, "<Redacted>",
                    "Key Vault reference URI must use HTTPS and a supported Azure Key Vault DNS suffix.");
            }
            KeyVaultSecret secret = keyVaultClientFactory.getClient("https://" + uri.getHost()).getSecret(uri);
            properties.put(key, secret.getValue());
        } catch (URISyntaxException e) {
            LOGGER.error("Error Retrieving Key Vault Entry for key {}.", key);
            throw new InvalidConfigurationPropertyValueException(key, "<Redacted>",
                "Invalid URI found in JSON property field 'uri' unable to parse.");
        } catch (RuntimeException e) {
            LOGGER.error("Error Retrieving Key Vault Entry for key {}.", key);
            throw e;
        }
    }

    private static boolean isSupportedKeyVaultUri(URI uri) {
        String host = uri.getHost();
        if (!"https".equalsIgnoreCase(uri.getScheme()) || host == null
            || !host.equalsIgnoreCase(uri.getRawAuthority())) {
            return false;
        }

        String normalizedHost = host.toLowerCase(Locale.ROOT);
        for (String suffix : KEY_VAULT_DNS_SUFFIXES) {
            if (normalizedHost.endsWith(suffix) && normalizedHost.length() > suffix.length()) {
                return true;
            }
        }
        return false;
    }

    void handleFeatureFlag(String key, FeatureFlagConfigurationSetting setting, List<String> trimStrings)
        throws InvalidConfigurationPropertyValueException {
        // Feature Flags are only part of this if they come from a snapshot
        featureFlagsList.add(setting);
    }

    protected void handleJson(ConfigurationSetting setting, List<String> keyPrefixTrimValues)
        throws InvalidConfigurationPropertyValueException {
        Map<String, Object> jsonSettings = JsonConfigurationParser.parseJsonSetting(setting);
        for (Entry<String, Object> jsonSetting : jsonSettings.entrySet()) {
            String key = trimKey(jsonSetting.getKey(), keyPrefixTrimValues);
            properties.put(key, jsonSetting.getValue());
        }
    }

    protected String trimKey(String key, List<String> trimStrings) {
        key = key.trim();
        if (trimStrings != null) {
            for (String trim : trimStrings) {
                if (key.startsWith(trim)) {
                    return key.substring(trim.length()).replace('/', '.');
                }
            }
        }
        return key.replace("/", ".");
    }
}
