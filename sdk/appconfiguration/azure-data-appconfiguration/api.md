```java
maven {
    parent : com.azure:azure-client-sdk-parent:1.7.0
    properties : com.azure:azure-data-appconfiguration:1.13.0-beta.1
    configuration {
        jacoco {
            min-line-coverage : 0.35
            min-branch-coverage : 0.4
        }
    }
    name : Microsoft Azure client library for App Configuration
    description : This package contains the Microsoft Azure App Configuration client library.
    dependencies {
        // compile scope
        com.azure:azure-core 1.62.0
        com.azure:azure-json 1.5.1
        com.azure:azure-core-http-netty 1.18.0
    }
}
module com.azure.data.appconfiguration {
    requires transitive com.azure.core;
    exports com.azure.data.appconfiguration;
    exports com.azure.data.appconfiguration.models;
    opens com.azure.data.appconfiguration.implementation.models to com.azure.core;
    opens com.azure.data.appconfiguration.models to com.azure.core;
}
package com.azure.data.appconfiguration {
    @ServiceClient(builder = ConfigurationClientBuilder, isAsync = true, serviceInterfaces = ConfigurationClientImpl.ConfigurationClientService)
    public final class ConfigurationAsyncClient {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        // Service Methods:
        public Mono<ConfigurationSetting> addConfigurationSetting(ConfigurationSetting setting)
        public Mono<ConfigurationSetting> addConfigurationSetting(String key, String label, String value)
        public Mono<Response<ConfigurationSetting>> addConfigurationSettingWithResponse(ConfigurationSetting setting)
        public Mono<ConfigurationSnapshot> archiveSnapshot(String snapshotName)
        public Mono<Response<ConfigurationSnapshot>> archiveSnapshotWithResponse(String snapshotName, MatchConditions matchConditions)
        public PollerFlux<PollOperationDetails, ConfigurationSnapshot> beginCreateSnapshot(String snapshotName, ConfigurationSnapshot snapshot)
        public PagedFlux<ConfigurationSetting> checkConfigurationSettings(SettingSelector selector)
        public Mono<ConfigurationSetting> getConfigurationSetting(ConfigurationSetting setting)
        public Mono<ConfigurationSetting> getConfigurationSetting(String key, String label)
        public Mono<ConfigurationSetting> getConfigurationSetting(String key, String label, OffsetDateTime acceptDateTime)
        public Mono<ConfigurationSetting> setConfigurationSetting(ConfigurationSetting setting)
        public Mono<ConfigurationSetting> setConfigurationSetting(String key, String label, String value)
        public Mono<Response<ConfigurationSetting>> getConfigurationSettingWithResponse(ConfigurationSetting setting, OffsetDateTime acceptDateTime, boolean ifChanged)
        public Mono<Response<ConfigurationSetting>> setConfigurationSettingWithResponse(ConfigurationSetting setting, boolean ifUnchanged)
        public Mono<ConfigurationSetting> deleteConfigurationSetting(ConfigurationSetting setting)
        public Mono<ConfigurationSetting> deleteConfigurationSetting(String key, String label)
        public Mono<Response<ConfigurationSetting>> deleteConfigurationSettingWithResponse(ConfigurationSetting setting, boolean ifUnchanged)
        public PagedFlux<ConfigurationSetting> listConfigurationSettings(SettingSelector selector)
        public PagedFlux<ConfigurationSetting> listConfigurationSettingsForSnapshot(String snapshotName)
        public PagedFlux<ConfigurationSetting> listConfigurationSettingsForSnapshot(String snapshotName, List<SettingFields> fields)
        public PagedFlux<SettingLabel> listLabels()
        public PagedFlux<SettingLabel> listLabels(SettingLabelSelector selector)
        public PagedFlux<ConfigurationSetting> listRevisions(SettingSelector selector)
        public PagedFlux<ConfigurationSnapshot> listSnapshots(SnapshotSelector selector)
        public Mono<ConfigurationSetting> setReadOnly(ConfigurationSetting setting, boolean isReadOnly)
        public Mono<ConfigurationSetting> setReadOnly(String key, String label, boolean isReadOnly)
        public Mono<Response<ConfigurationSetting>> setReadOnlyWithResponse(ConfigurationSetting setting, boolean isReadOnly)
        public Mono<ConfigurationSnapshot> recoverSnapshot(String snapshotName)
        public Mono<Response<ConfigurationSnapshot>> recoverSnapshotWithResponse(String snapshotName, MatchConditions matchConditions)
        public Mono<ConfigurationSnapshot> getSnapshot(String snapshotName)
        public Mono<Response<ConfigurationSnapshot>> getSnapshotWithResponse(String snapshotName, List<SnapshotFields> fields)
        // Non-Service Methods:
        public String getEndpoint()
        public void updateSyncToken(String token)
    }
    @ServiceClient(builder = ConfigurationClientBuilder, serviceInterfaces = ConfigurationClientImpl.ConfigurationClientService)
    public final class ConfigurationClient {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        // Service Methods:
        public ConfigurationSetting addConfigurationSetting(ConfigurationSetting setting)
        public ConfigurationSetting addConfigurationSetting(String key, String label, String value)
        public Response<ConfigurationSetting> addConfigurationSettingWithResponse(ConfigurationSetting setting, Context context)
        public ConfigurationSnapshot archiveSnapshot(String snapshotName)
        public Response<ConfigurationSnapshot> archiveSnapshotWithResponse(String snapshotName, MatchConditions matchConditions, Context context)
        public SyncPoller<PollOperationDetails, ConfigurationSnapshot> beginCreateSnapshot(String snapshotName, ConfigurationSnapshot snapshot, Context context)
        public PagedIterable<ConfigurationSetting> checkConfigurationSettings(SettingSelector selector)
        public PagedIterable<ConfigurationSetting> checkConfigurationSettings(SettingSelector selector, Context context)
        public ConfigurationSetting getConfigurationSetting(ConfigurationSetting setting)
        public ConfigurationSetting getConfigurationSetting(String key, String label)
        public ConfigurationSetting getConfigurationSetting(String key, String label, OffsetDateTime acceptDateTime)
        public ConfigurationSetting setConfigurationSetting(ConfigurationSetting setting)
        public ConfigurationSetting setConfigurationSetting(String key, String label, String value)
        public Response<ConfigurationSetting> getConfigurationSettingWithResponse(ConfigurationSetting setting, OffsetDateTime acceptDateTime, boolean ifChanged, Context context)
        public Response<ConfigurationSetting> setConfigurationSettingWithResponse(ConfigurationSetting setting, boolean ifUnchanged, Context context)
        public ConfigurationSetting deleteConfigurationSetting(ConfigurationSetting setting)
        public ConfigurationSetting deleteConfigurationSetting(String key, String label)
        public Response<ConfigurationSetting> deleteConfigurationSettingWithResponse(ConfigurationSetting setting, boolean ifUnchanged, Context context)
        public PagedIterable<ConfigurationSetting> listConfigurationSettings(SettingSelector selector)
        public PagedIterable<ConfigurationSetting> listConfigurationSettings(SettingSelector selector, Context context)
        public PagedIterable<ConfigurationSetting> listConfigurationSettingsForSnapshot(String snapshotName)
        public PagedIterable<ConfigurationSetting> listConfigurationSettingsForSnapshot(String snapshotName, List<SettingFields> fields, Context context)
        public PagedIterable<SettingLabel> listLabels()
        public PagedIterable<SettingLabel> listLabels(SettingLabelSelector selector)
        public PagedIterable<SettingLabel> listLabels(SettingLabelSelector selector, Context context)
        public PagedIterable<ConfigurationSetting> listRevisions(SettingSelector selector)
        public PagedIterable<ConfigurationSetting> listRevisions(SettingSelector selector, Context context)
        public PagedIterable<ConfigurationSnapshot> listSnapshots(SnapshotSelector selector)
        public PagedIterable<ConfigurationSnapshot> listSnapshots(SnapshotSelector selector, Context context)
        public ConfigurationSetting setReadOnly(ConfigurationSetting setting, boolean isReadOnly)
        public ConfigurationSetting setReadOnly(String key, String label, boolean isReadOnly)
        public Response<ConfigurationSetting> setReadOnlyWithResponse(ConfigurationSetting setting, boolean isReadOnly, Context context)
        public ConfigurationSnapshot recoverSnapshot(String snapshotName)
        public Response<ConfigurationSnapshot> recoverSnapshotWithResponse(String snapshotName, MatchConditions matchConditions, Context context)
        public ConfigurationSnapshot getSnapshot(String snapshotName)
        public Response<ConfigurationSnapshot> getSnapshotWithResponse(String snapshotName, List<SnapshotFields> fields, Context context)
        // Non-Service Methods:
        public String getEndpoint()
        public ConfigurationSetting updateConfigurationSetting(ConfigurationSetting setting)
        public void updateSyncToken(String token)
    }
    @ServiceClientBuilder(serviceClients = { ConfigurationAsyncClient, ConfigurationClient })
    public final class ConfigurationClientBuilder implements TokenCredentialTrait<ConfigurationClientBuilder> , ConnectionStringTrait<ConfigurationClientBuilder> , HttpTrait<ConfigurationClientBuilder> , ConfigurationTrait<ConfigurationClientBuilder> , EndpointTrait<ConfigurationClientBuilder> {
        public ConfigurationClientBuilder()
        @Override public ConfigurationClientBuilder addPolicy(HttpPipelinePolicy policy)
        public ConfigurationClientBuilder audience(ConfigurationAudience audience)
        @Override public ConfigurationClientBuilder clientOptions(ClientOptions clientOptions)
        @Override public ConfigurationClientBuilder configuration(Configuration configuration)
        @Override public ConfigurationClientBuilder connectionString(String connectionString)
        @Override public ConfigurationClientBuilder credential(TokenCredential tokenCredential)
        @Override public ConfigurationClientBuilder endpoint(String endpoint)
        @Override public ConfigurationClientBuilder httpClient(HttpClient client)
        @Override public ConfigurationClientBuilder httpLogOptions(HttpLogOptions logOptions)
        @Override public ConfigurationClientBuilder pipeline(HttpPipeline pipeline)
        @Override public ConfigurationClientBuilder retryOptions(RetryOptions retryOptions)
        public ConfigurationClientBuilder retryPolicy(HttpPipelinePolicy retryPolicy)
        public ConfigurationClientBuilder serviceVersion(ConfigurationServiceVersion version)
        public ConfigurationAsyncClient buildAsyncClient()
        public ConfigurationClient buildClient()
    }
    public enum ConfigurationServiceVersion implements ServiceVersion {
        V1_0("1.0"),
        V2023_10_01("2023-10-01"),
        V2023_11_01("2023-11-01");
        public static ConfigurationServiceVersion getLatest() // returns V2023_11_01
        @Override public String getVersion()
    }
}
package com.azure.data.appconfiguration.models {
    public final class ConfigurationAudience extends ExpandableStringEnum<ConfigurationAudience> {
        public static final ConfigurationAudience AZURE_CHINA = fromString("https://appconfig.azure.cn");
        public static final ConfigurationAudience AZURE_GOVERNMENT = fromString("https://appconfig.azure.us");
        public static final ConfigurationAudience AZURE_PUBLIC_CLOUD = fromString("https://appconfig.azure.com");
        @Deprecated public ConfigurationAudience()
        public static ConfigurationAudience fromString(String name)
        public static Collection<ConfigurationAudience> values()
    }
    @Fluent
    public class ConfigurationSetting implements JsonSerializable<ConfigurationSetting> {
        public static final String NO_LABEL = "\0";
        public ConfigurationSetting()
        public String getContentType()
        public ConfigurationSetting setContentType(String contentType)
        public String getDescription()
        public ConfigurationSetting setDescription(String description)
        public String getETag()
        public ConfigurationSetting setETag(String etag)
        public String getKey()
        public ConfigurationSetting setKey(String key)
        public String getLabel()
        public ConfigurationSetting setLabel(String label)
        public OffsetDateTime getLastModified()
        public boolean isReadOnly()
        public Map<String, String> getTags()
        public ConfigurationSetting setTags(Map<String, String> tags)
        @Override public String toString()
        public String getValue()
        public ConfigurationSetting setValue(String value)
    }
    @Fluent
    public final class ConfigurationSettingsFilter implements JsonSerializable<ConfigurationSettingsFilter> {
        @Generated public ConfigurationSettingsFilter(String key)
        @Generated public String getKey()
        @Generated public String getLabel()
        @Generated public ConfigurationSettingsFilter setLabel(String label)
        @Generated public List<String> getTags()
        @Generated public ConfigurationSettingsFilter setTags(List<String> tags)
    }
    @Fluent
    public final class ConfigurationSnapshot implements JsonSerializable<ConfigurationSnapshot> {
        @Generated public ConfigurationSnapshot(List<ConfigurationSettingsFilter> filters)
        @Generated public OffsetDateTime getCreatedAt()
        @Generated public String getDescription()
        @Generated public ConfigurationSnapshot setDescription(String description)
        @Generated public String getETag()
        @Generated public OffsetDateTime getExpiresAt()
        @Generated public List<ConfigurationSettingsFilter> getFilters()
        @Generated public Long getItemCount()
        @Generated public String getName()
        @Generated public Duration getRetentionPeriod()
        @Generated public ConfigurationSnapshot setRetentionPeriod(Duration retentionPeriod)
        @Generated public Long getSizeInBytes()
        @Generated public SnapshotComposition getSnapshotComposition()
        @Generated public ConfigurationSnapshot setSnapshotComposition(SnapshotComposition snapshotComposition)
        @Generated public ConfigurationSnapshotStatus getStatus()
        @Generated public Map<String, String> getTags()
        @Generated public ConfigurationSnapshot setTags(Map<String, String> tags)
    }
    public final class ConfigurationSnapshotStatus extends ExpandableStringEnum<ConfigurationSnapshotStatus> {
        @Generated public static final ConfigurationSnapshotStatus PROVISIONING = fromString("provisioning");
        @Generated public static final ConfigurationSnapshotStatus READY = fromString("ready");
        @Generated public static final ConfigurationSnapshotStatus ARCHIVED = fromString("archived");
        @Generated public static final ConfigurationSnapshotStatus FAILED = fromString("failed");
        @Deprecated @Generated public ConfigurationSnapshotStatus()
        @Generated public static ConfigurationSnapshotStatus fromString(String name)
        @Generated public static Collection<ConfigurationSnapshotStatus> values()
    }
    public final class FeatureFlagConfigurationSetting extends ConfigurationSetting {
        public static final String KEY_PREFIX = ".appconfig.featureflag/";
        public FeatureFlagConfigurationSetting(String featureId, boolean isEnabled)
        public FeatureFlagConfigurationSetting addClientFilter(FeatureFlagFilter clientFilter)
        public List<FeatureFlagFilter> getClientFilters()
        public FeatureFlagConfigurationSetting setClientFilters(List<FeatureFlagFilter> clientFilters)
        @Override public FeatureFlagConfigurationSetting setContentType(String contentType)
        public String getDescription()
        public FeatureFlagConfigurationSetting setDescription(String description)
        public String getDisplayName()
        public FeatureFlagConfigurationSetting setDisplayName(String displayName)
        public boolean isEnabled()
        public FeatureFlagConfigurationSetting setEnabled(boolean isEnabled)
        @Override public FeatureFlagConfigurationSetting setETag(String etag)
        public String getFeatureId()
        public FeatureFlagConfigurationSetting setFeatureId(String featureId)
        @Override public FeatureFlagConfigurationSetting setKey(String key)
        @Override public FeatureFlagConfigurationSetting setLabel(String label)
        @Override public FeatureFlagConfigurationSetting setTags(Map<String, String> tags)
        @Override public String getValue()
        @Override public FeatureFlagConfigurationSetting setValue(String value)
    }
    public final class FeatureFlagFilter {
        public FeatureFlagFilter(String name)
        public FeatureFlagFilter addParameter(String key, Object value)
        public String getName()
        public Map<String, Object> getParameters()
        public FeatureFlagFilter setParameters(Map<String, Object> parameters)
    }
    @Fluent
    public final class SecretReferenceConfigurationSetting extends ConfigurationSetting {
        public SecretReferenceConfigurationSetting(String key, String secretId)
        @Override public SecretReferenceConfigurationSetting setContentType(String contentType)
        @Override public SecretReferenceConfigurationSetting setETag(String etag)
        @Override public SecretReferenceConfigurationSetting setKey(String key)
        @Override public SecretReferenceConfigurationSetting setLabel(String label)
        public String getSecretId()
        public SecretReferenceConfigurationSetting setSecretId(String secretId)
        @Override public SecretReferenceConfigurationSetting setTags(Map<String, String> tags)
        @Override public String getValue()
        @Override public SecretReferenceConfigurationSetting setValue(String value)
    }
    public final class SettingFields extends ExpandableStringEnum<SettingFields> {
        @Generated public static final SettingFields KEY = fromString("key");
        @Generated public static final SettingFields LABEL = fromString("label");
        @Generated public static final SettingFields VALUE = fromString("value");
        @Generated public static final SettingFields CONTENT_TYPE = fromString("content_type");
        @Generated public static final SettingFields ETAG = fromString("etag");
        @Generated public static final SettingFields LAST_MODIFIED = fromString("last_modified");
        @Generated public static final SettingFields IS_READ_ONLY = fromString("locked");
        @Generated public static final SettingFields TAGS = fromString("tags");
        @Generated public static final SettingFields DESCRIPTION = fromString("description");
        @Deprecated @Generated public SettingFields()
        @Generated public static SettingFields fromString(String name)
        @Deprecated public static String toStringMapper(SettingFields field)
        @Generated public static Collection<SettingFields> values()
    }
    @Immutable
    public final class SettingLabel implements JsonSerializable<SettingLabel> {
        @Generated public SettingLabel()
        @Generated public String getName()
    }
    public final class SettingLabelFields extends ExpandableStringEnum<SettingLabelFields> {
        @Generated public static final SettingLabelFields NAME = fromString("name");
        @Deprecated @Generated public SettingLabelFields()
        @Generated public static SettingLabelFields fromString(String name)
        @Generated public static Collection<SettingLabelFields> values()
    }
    @Fluent
    public final class SettingLabelSelector {
        public SettingLabelSelector()
        public OffsetDateTime getAcceptDateTime()
        public SettingLabelSelector setAcceptDatetime(OffsetDateTime datetime)
        public List<SettingLabelFields> getFields()
        public SettingLabelSelector setFields(SettingLabelFields... fields)
        public SettingLabelSelector setFields(List<SettingLabelFields> fields)
        public String getNameFilter()
        public SettingLabelSelector setNameFilter(String nameFilter)
    }
    @Fluent
    public class SettingSelector {
        public SettingSelector()
        public String getAcceptDateTime()
        public SettingSelector setAcceptDatetime(OffsetDateTime datetime)
        public SettingFields[] getFields()
        public SettingSelector setFields(SettingFields... fields)
        public String getKeyFilter()
        public SettingSelector setKeyFilter(String keyFilter)
        public String getLabelFilter()
        public SettingSelector setLabelFilter(String labelFilter)
        public List<MatchConditions> getMatchConditions()
        public SettingSelector setMatchConditions(List<MatchConditions> matchConditions)
        public List<String> getTagsFilter()
        public SettingSelector setTagsFilter(List<String> tagsFilter)
        @Override public String toString()
    }
    public final class SnapshotComposition extends ExpandableStringEnum<SnapshotComposition> {
        @Generated public static final SnapshotComposition KEY = fromString("key");
        @Generated public static final SnapshotComposition KEY_LABEL = fromString("key_label");
        @Deprecated @Generated public SnapshotComposition()
        @Generated public static SnapshotComposition fromString(String name)
        @Generated public static Collection<SnapshotComposition> values()
    }
    public final class SnapshotFields extends ExpandableStringEnum<SnapshotFields> {
        @Generated public static final SnapshotFields NAME = fromString("name");
        @Generated public static final SnapshotFields STATUS = fromString("status");
        @Generated public static final SnapshotFields FILTERS = fromString("filters");
        @Generated public static final SnapshotFields SNAPSHOT_COMPOSITION = fromString("composition_type");
        @Generated public static final SnapshotFields CREATED_AT = fromString("created");
        @Generated public static final SnapshotFields EXPIRES_AT = fromString("expires");
        @Generated public static final SnapshotFields RETENTION_PERIOD = fromString("retention_period");
        @Generated public static final SnapshotFields ITEM_COUNT = fromString("items_count");
        @Generated public static final SnapshotFields SIZE_IN_BYTES = fromString("size");
        @Generated public static final SnapshotFields ETAG = fromString("etag");
        @Generated public static final SnapshotFields TAGS = fromString("tags");
        @Generated public static final SnapshotFields DESCRIPTION = fromString("description");
        @Deprecated @Generated public SnapshotFields()
        @Generated public static SnapshotFields fromString(String name)
        @Generated public static Collection<SnapshotFields> values()
    }
    @Fluent
    public final class SnapshotSelector {
        public SnapshotSelector()
        public List<SnapshotFields> getFields()
        public SnapshotSelector setFields(SnapshotFields... fields)
        public SnapshotSelector setFields(List<SnapshotFields> fields)
        public String getNameFilter()
        public SnapshotSelector setNameFilter(String nameFilter)
        public List<ConfigurationSnapshotStatus> getStatus()
        public SnapshotSelector setStatus(ConfigurationSnapshotStatus... status)
        public SnapshotSelector setStatus(List<ConfigurationSnapshotStatus> status)
        @Override public String toString()
    }
}
```
