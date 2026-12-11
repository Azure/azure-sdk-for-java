```java
maven {
    parent : com.azure:azure-client-sdk-parent:1.7.0
    properties : com.azure.resourcemanager:azure-resourcemanager-loadtesting:1.2.0-beta.1
    configuration {
        jacoco {
            min-line-coverage : 0.0
            min-branch-coverage : 0.0
        }
    }
    name : Microsoft Azure SDK for LoadTest Management
    description : This package contains Microsoft Azure SDK for LoadTest Management SDK. For documentation on how to use this package, please see https://aka.ms/azsdk/java/mgmt. LoadTest client provides access to LoadTest Resource and it's status operations. Package tag package-2022-12-01.
    dependencies {
        // compile scope
        com.azure:azure-core 1.62.0
        com.azure:azure-core-management 1.20.1
    }
}
module com.azure.resourcemanager.loadtesting {
    requires transitive com.azure.core.management;
    exports com.azure.resourcemanager.loadtesting;
    exports com.azure.resourcemanager.loadtesting.fluent;
    exports com.azure.resourcemanager.loadtesting.fluent.models;
    exports com.azure.resourcemanager.loadtesting.models;
    opens com.azure.resourcemanager.loadtesting.fluent.models to com.azure.core;
    opens com.azure.resourcemanager.loadtesting.models to com.azure.core;
}
package com.azure.resourcemanager.loadtesting {
    public final class LoadTestManager {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        public String apiReviewSmokeTest()
        public static LoadTestManager authenticate(TokenCredential credential, AzureProfile profile)
        public static LoadTestManager authenticate(HttpPipeline httpPipeline, AzureProfile profile)
        public static Configurable configure()
        public LoadTests loadTests()
        public Operations operations()
        public Quotas quotas()
        public LoadTestClient serviceClient()
        public static final class Configurable {
            // This class does not have any public constructors, and is not able to be instantiated using 'new'.
            public LoadTestManager authenticate(TokenCredential credential, AzureProfile profile)
            public Configurable withDefaultPollInterval(Duration defaultPollInterval)
            public Configurable withHttpClient(HttpClient httpClient)
            public Configurable withLogOptions(HttpLogOptions httpLogOptions)
            public Configurable withPolicy(HttpPipelinePolicy policy)
            public Configurable withRetryOptions(RetryOptions retryOptions)
            public Configurable withRetryPolicy(RetryPolicy retryPolicy)
            public Configurable withScope(String scope)
        }
    }
}
package com.azure.resourcemanager.loadtesting.fluent {
    public interface LoadTestClient {
        String getApiVersion()
        Duration getDefaultPollInterval()
        String getEndpoint()
        HttpPipeline getHttpPipeline()
        LoadTestsClient getLoadTests()
        OperationsClient getOperations()
        QuotasClient getQuotas()
        String getSubscriptionId()
    }
    public interface LoadTestsClient {
        SyncPoller<PollResult<LoadTestResourceInner>, LoadTestResourceInner> beginCreateOrUpdate(String resourceGroupName, String loadTestName, LoadTestResourceInner resource)
        SyncPoller<PollResult<LoadTestResourceInner>, LoadTestResourceInner> beginCreateOrUpdate(String resourceGroupName, String loadTestName, LoadTestResourceInner resource, Context context)
        SyncPoller<PollResult<Void>, Void> beginDelete(String resourceGroupName, String loadTestName)
        SyncPoller<PollResult<Void>, Void> beginDelete(String resourceGroupName, String loadTestName, Context context)
        SyncPoller<PollResult<LoadTestResourceInner>, LoadTestResourceInner> beginUpdate(String resourceGroupName, String loadTestName, LoadTestResourcePatchRequestBody properties)
        SyncPoller<PollResult<LoadTestResourceInner>, LoadTestResourceInner> beginUpdate(String resourceGroupName, String loadTestName, LoadTestResourcePatchRequestBody properties, Context context)
        LoadTestResourceInner getByResourceGroup(String resourceGroupName, String loadTestName)
        Response<LoadTestResourceInner> getByResourceGroupWithResponse(String resourceGroupName, String loadTestName, Context context)
        LoadTestResourceInner createOrUpdate(String resourceGroupName, String loadTestName, LoadTestResourceInner resource)
        LoadTestResourceInner createOrUpdate(String resourceGroupName, String loadTestName, LoadTestResourceInner resource, Context context)
        void delete(String resourceGroupName, String loadTestName)
        void delete(String resourceGroupName, String loadTestName, Context context)
        PagedIterable<LoadTestResourceInner> list()
        PagedIterable<LoadTestResourceInner> list(Context context)
        PagedIterable<LoadTestResourceInner> listByResourceGroup(String resourceGroupName)
        PagedIterable<LoadTestResourceInner> listByResourceGroup(String resourceGroupName, Context context)
        PagedIterable<OutboundEnvironmentEndpointInner> listOutboundNetworkDependenciesEndpoints(String resourceGroupName, String loadTestName)
        PagedIterable<OutboundEnvironmentEndpointInner> listOutboundNetworkDependenciesEndpoints(String resourceGroupName, String loadTestName, Context context)
        LoadTestResourceInner update(String resourceGroupName, String loadTestName, LoadTestResourcePatchRequestBody properties)
        LoadTestResourceInner update(String resourceGroupName, String loadTestName, LoadTestResourcePatchRequestBody properties, Context context)
    }
    public interface OperationsClient {
        PagedIterable<OperationInner> list()
        PagedIterable<OperationInner> list(Context context)
    }
    public interface QuotasClient {
        QuotaResourceInner get(String location, String quotaBucketName)
        CheckQuotaAvailabilityResponseInner checkAvailability(String location, String quotaBucketName, QuotaBucketRequest body)
        Response<CheckQuotaAvailabilityResponseInner> checkAvailabilityWithResponse(String location, String quotaBucketName, QuotaBucketRequest body, Context context)
        PagedIterable<QuotaResourceInner> list(String location)
        PagedIterable<QuotaResourceInner> list(String location, Context context)
        Response<QuotaResourceInner> getWithResponse(String location, String quotaBucketName, Context context)
    }
}
package com.azure.resourcemanager.loadtesting.fluent.models {
    @Fluent
    public final class CheckQuotaAvailabilityResponseInner implements JsonSerializable<CheckQuotaAvailabilityResponseInner> {
        public CheckQuotaAvailabilityResponseInner()
        public String availabilityStatus()
        public Boolean isAvailable()
        public String id()
        public String name()
        public SystemData systemData()
        public String type()
        public void validate()
        public CheckQuotaAvailabilityResponseInner withAvailabilityStatus(String availabilityStatus)
        public CheckQuotaAvailabilityResponseInner withIsAvailable(Boolean isAvailable)
    }
    @Fluent
    public final class CheckQuotaAvailabilityResponseProperties implements JsonSerializable<CheckQuotaAvailabilityResponseProperties> {
        public CheckQuotaAvailabilityResponseProperties()
        public String availabilityStatus()
        public Boolean isAvailable()
        public void validate()
        public CheckQuotaAvailabilityResponseProperties withAvailabilityStatus(String availabilityStatus)
        public CheckQuotaAvailabilityResponseProperties withIsAvailable(Boolean isAvailable)
    }
    @Fluent
    public final class LoadTestProperties implements JsonSerializable<LoadTestProperties> {
        public LoadTestProperties()
        public String dataPlaneUri()
        public String description()
        public EncryptionProperties encryption()
        public ResourceState provisioningState()
        public void validate()
        public LoadTestProperties withDescription(String description)
        public LoadTestProperties withEncryption(EncryptionProperties encryption)
    }
    @Fluent
    public final class LoadTestResourceInner extends Resource {
        public LoadTestResourceInner()
        public String dataPlaneUri()
        public String description()
        public EncryptionProperties encryption()
        public static LoadTestResourceInner fromJson(JsonReader jsonReader) throws IOException
        @Override public String id()
        public ManagedServiceIdentity identity()
        @Override public String name()
        public ResourceState provisioningState()
        public SystemData systemData()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        @Override public String type()
        public void validate()
        public LoadTestResourceInner withDescription(String description)
        public LoadTestResourceInner withEncryption(EncryptionProperties encryption)
        public LoadTestResourceInner withIdentity(ManagedServiceIdentity identity)
        @Override public LoadTestResourceInner withLocation(String location)
        @Override public LoadTestResourceInner withTags(Map<String, String> tags)
    }
    @Fluent
    public final class LoadTestResourceUpdateProperties implements JsonSerializable<LoadTestResourceUpdateProperties> {
        public LoadTestResourceUpdateProperties()
        public String description()
        public EncryptionProperties encryption()
        public void validate()
        public LoadTestResourceUpdateProperties withDescription(String description)
        public LoadTestResourceUpdateProperties withEncryption(EncryptionProperties encryption)
    }
    @Fluent
    public final class OperationInner implements JsonSerializable<OperationInner> {
        public OperationInner()
        public ActionType actionType()
        public Boolean isDataAction()
        public OperationDisplay display()
        public String name()
        public Origin origin()
        public void validate()
        public OperationInner withDisplay(OperationDisplay display)
    }
    @Immutable
    public final class OutboundEnvironmentEndpointInner implements JsonSerializable<OutboundEnvironmentEndpointInner> {
        public OutboundEnvironmentEndpointInner()
        public String category()
        public List<EndpointDependency> endpoints()
        public void validate()
    }
    @Fluent
    public final class QuotaBucketRequestProperties implements JsonSerializable<QuotaBucketRequestProperties> {
        public QuotaBucketRequestProperties()
        public Integer currentQuota()
        public Integer currentUsage()
        public QuotaBucketRequestPropertiesDimensions dimensions()
        public Integer newQuota()
        public void validate()
        public QuotaBucketRequestProperties withCurrentQuota(Integer currentQuota)
        public QuotaBucketRequestProperties withCurrentUsage(Integer currentUsage)
        public QuotaBucketRequestProperties withDimensions(QuotaBucketRequestPropertiesDimensions dimensions)
        public QuotaBucketRequestProperties withNewQuota(Integer newQuota)
    }
    @Fluent
    public final class QuotaResourceInner extends ProxyResource {
        public QuotaResourceInner()
        public static QuotaResourceInner fromJson(JsonReader jsonReader) throws IOException
        @Override public String id()
        public Integer limit()
        @Override public String name()
        public ResourceState provisioningState()
        public SystemData systemData()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        @Override public String type()
        public Integer usage()
        public void validate()
        public QuotaResourceInner withLimit(Integer limit)
        public QuotaResourceInner withUsage(Integer usage)
    }
    @Fluent
    public final class QuotaResourceProperties implements JsonSerializable<QuotaResourceProperties> {
        public QuotaResourceProperties()
        public Integer limit()
        public ResourceState provisioningState()
        public Integer usage()
        public void validate()
        public QuotaResourceProperties withLimit(Integer limit)
        public QuotaResourceProperties withUsage(Integer usage)
    }
}
package com.azure.resourcemanager.loadtesting.models {
    public final class ActionType extends ExpandableStringEnum<ActionType> {
        public static final ActionType INTERNAL = fromString("Internal");
        @Deprecated public ActionType()
        public static ActionType fromString(String name)
        public static Collection<ActionType> values()
    }
    public interface CheckQuotaAvailabilityResponse {
        String availabilityStatus()
        Boolean isAvailable()
        String id()
        CheckQuotaAvailabilityResponseInner innerModel()
        String name()
        SystemData systemData()
        String type()
    }
    @Fluent
    public final class EncryptionProperties implements JsonSerializable<EncryptionProperties> {
        public EncryptionProperties()
        public EncryptionPropertiesIdentity identity()
        public String keyUrl()
        public void validate()
        public EncryptionProperties withIdentity(EncryptionPropertiesIdentity identity)
        public EncryptionProperties withKeyUrl(String keyUrl)
    }
    @Fluent
    public final class EncryptionPropertiesIdentity implements JsonSerializable<EncryptionPropertiesIdentity> {
        public EncryptionPropertiesIdentity()
        public String resourceId()
        public Type type()
        public void validate()
        public EncryptionPropertiesIdentity withResourceId(String resourceId)
        public EncryptionPropertiesIdentity withType(Type type)
    }
    @Immutable
    public final class EndpointDependency implements JsonSerializable<EndpointDependency> {
        public EndpointDependency()
        public String description()
        public String domainName()
        public List<EndpointDetail> endpointDetails()
        public void validate()
    }
    @Immutable
    public final class EndpointDetail implements JsonSerializable<EndpointDetail> {
        public EndpointDetail()
        public Integer port()
        public void validate()
    }
    public interface LoadTestResource {
        String dataPlaneUri()
        String description()
        EncryptionProperties encryption()
        String id()
        ManagedServiceIdentity identity()
        LoadTestResourceInner innerModel()
        String location()
        String name()
        ResourceState provisioningState()
        LoadTestResource refresh()
        LoadTestResource refresh(Context context)
        Region region()
        String regionName()
        String resourceGroupName()
        SystemData systemData()
        Map<String, String> tags()
        String type()
        LoadTestResource.Update update()
        interface Definition extends DefinitionStages.Blank , DefinitionStages.WithLocation , DefinitionStages.WithResourceGroup , DefinitionStages.WithCreate {
            // This interface does not declare any API.
        }
        interface DefinitionStages {
            interface Blank extends WithLocation {
                // This interface does not declare any API.
            }
            interface WithLocation {
                WithResourceGroup withRegion(Region location)
                WithResourceGroup withRegion(String location)
            }
            interface WithResourceGroup {
                WithCreate withExistingResourceGroup(String resourceGroupName)
            }
            interface WithCreate extends DefinitionStages.WithTags , DefinitionStages.WithIdentity , DefinitionStages.WithDescription , DefinitionStages.WithEncryption {
                LoadTestResource create()
                LoadTestResource create(Context context)
            }
            interface WithTags {
                WithCreate withTags(Map<String, String> tags)
            }
            interface WithIdentity {
                WithCreate withIdentity(ManagedServiceIdentity identity)
            }
            interface WithDescription {
                WithCreate withDescription(String description)
            }
            interface WithEncryption {
                WithCreate withEncryption(EncryptionProperties encryption)
            }
        }
        interface Update extends UpdateStages.WithTags , UpdateStages.WithIdentity , UpdateStages.WithDescription , UpdateStages.WithEncryption {
            LoadTestResource apply()
            LoadTestResource apply(Context context)
        }
        interface UpdateStages {
            interface WithTags {
                Update withTags(Map<String, String> tags)
            }
            interface WithIdentity {
                Update withIdentity(ManagedServiceIdentity identity)
            }
            interface WithDescription {
                Update withDescription(String description)
            }
            interface WithEncryption {
                Update withEncryption(EncryptionProperties encryption)
            }
        }
    }
    @Fluent
    public final class LoadTestResourceListResult implements JsonSerializable<LoadTestResourceListResult> {
        public LoadTestResourceListResult()
        public String nextLink()
        public void validate()
        public List<LoadTestResourceInner> value()
        public LoadTestResourceListResult withNextLink(String nextLink)
        public LoadTestResourceListResult withValue(List<LoadTestResourceInner> value)
    }
    @Fluent
    public final class LoadTestResourcePatchRequestBody implements JsonSerializable<LoadTestResourcePatchRequestBody> {
        public LoadTestResourcePatchRequestBody()
        public String description()
        public EncryptionProperties encryption()
        public ManagedServiceIdentity identity()
        public Map<String, String> tags()
        public void validate()
        public LoadTestResourcePatchRequestBody withDescription(String description)
        public LoadTestResourcePatchRequestBody withEncryption(EncryptionProperties encryption)
        public LoadTestResourcePatchRequestBody withIdentity(ManagedServiceIdentity identity)
        public LoadTestResourcePatchRequestBody withTags(Map<String, String> tags)
    }
    public interface LoadTests {
        LoadTestResource getById(String id)
        Response<LoadTestResource> getByIdWithResponse(String id, Context context)
        LoadTestResource getByResourceGroup(String resourceGroupName, String loadTestName)
        Response<LoadTestResource> getByResourceGroupWithResponse(String resourceGroupName, String loadTestName, Context context)
        LoadTestResource.DefinitionStages.Blank define(String name)
        void delete(String resourceGroupName, String loadTestName, Context context)
        void deleteById(String id)
        void deleteByIdWithResponse(String id, Context context)
        void deleteByResourceGroup(String resourceGroupName, String loadTestName)
        PagedIterable<LoadTestResource> list()
        PagedIterable<LoadTestResource> list(Context context)
        PagedIterable<LoadTestResource> listByResourceGroup(String resourceGroupName)
        PagedIterable<LoadTestResource> listByResourceGroup(String resourceGroupName, Context context)
        PagedIterable<OutboundEnvironmentEndpoint> listOutboundNetworkDependenciesEndpoints(String resourceGroupName, String loadTestName)
        PagedIterable<OutboundEnvironmentEndpoint> listOutboundNetworkDependenciesEndpoints(String resourceGroupName, String loadTestName, Context context)
    }
    @Fluent
    public final class ManagedServiceIdentity implements JsonSerializable<ManagedServiceIdentity> {
        public ManagedServiceIdentity()
        public UUID principalId()
        public UUID tenantId()
        public ManagedServiceIdentityType type()
        public Map<String, UserAssignedIdentity> userAssignedIdentities()
        public void validate()
        public ManagedServiceIdentity withType(ManagedServiceIdentityType type)
        public ManagedServiceIdentity withUserAssignedIdentities(Map<String, UserAssignedIdentity> userAssignedIdentities)
    }
    public final class ManagedServiceIdentityType extends ExpandableStringEnum<ManagedServiceIdentityType> {
        public static final ManagedServiceIdentityType NONE = fromString("None");
        public static final ManagedServiceIdentityType SYSTEM_ASSIGNED = fromString("SystemAssigned");
        public static final ManagedServiceIdentityType USER_ASSIGNED = fromString("UserAssigned");
        public static final ManagedServiceIdentityType SYSTEM_ASSIGNED_USER_ASSIGNED = fromString("SystemAssigned,UserAssigned");
        @Deprecated public ManagedServiceIdentityType()
        public static ManagedServiceIdentityType fromString(String name)
        public static Collection<ManagedServiceIdentityType> values()
    }
    public interface Operation {
        ActionType actionType()
        Boolean isDataAction()
        OperationDisplay display()
        OperationInner innerModel()
        String name()
        Origin origin()
    }
    @Immutable
    public final class OperationDisplay implements JsonSerializable<OperationDisplay> {
        public OperationDisplay()
        public String description()
        public String operation()
        public String provider()
        public String resource()
        public void validate()
    }
    @Immutable
    public final class OperationListResult implements JsonSerializable<OperationListResult> {
        public OperationListResult()
        public String nextLink()
        public void validate()
        public List<OperationInner> value()
    }
    public interface Operations {
        PagedIterable<Operation> list()
        PagedIterable<Operation> list(Context context)
    }
    public final class Origin extends ExpandableStringEnum<Origin> {
        public static final Origin USER = fromString("user");
        public static final Origin SYSTEM = fromString("system");
        public static final Origin USER_SYSTEM = fromString("user,system");
        @Deprecated public Origin()
        public static Origin fromString(String name)
        public static Collection<Origin> values()
    }
    public interface OutboundEnvironmentEndpoint {
        String category()
        List<EndpointDependency> endpoints()
        OutboundEnvironmentEndpointInner innerModel()
    }
    @Fluent
    public final class PagedOutboundEnvironmentEndpoint implements JsonSerializable<PagedOutboundEnvironmentEndpoint> {
        public PagedOutboundEnvironmentEndpoint()
        public String nextLink()
        public void validate()
        public List<OutboundEnvironmentEndpointInner> value()
        public PagedOutboundEnvironmentEndpoint withNextLink(String nextLink)
        public PagedOutboundEnvironmentEndpoint withValue(List<OutboundEnvironmentEndpointInner> value)
    }
    @Fluent
    public final class QuotaBucketRequest implements JsonSerializable<QuotaBucketRequest> {
        public QuotaBucketRequest()
        public Integer currentQuota()
        public Integer currentUsage()
        public QuotaBucketRequestPropertiesDimensions dimensions()
        public Integer newQuota()
        public void validate()
        public QuotaBucketRequest withCurrentQuota(Integer currentQuota)
        public QuotaBucketRequest withCurrentUsage(Integer currentUsage)
        public QuotaBucketRequest withDimensions(QuotaBucketRequestPropertiesDimensions dimensions)
        public QuotaBucketRequest withNewQuota(Integer newQuota)
    }
    @Fluent
    public final class QuotaBucketRequestPropertiesDimensions implements JsonSerializable<QuotaBucketRequestPropertiesDimensions> {
        public QuotaBucketRequestPropertiesDimensions()
        public String location()
        public String subscriptionId()
        public void validate()
        public QuotaBucketRequestPropertiesDimensions withLocation(String location)
        public QuotaBucketRequestPropertiesDimensions withSubscriptionId(String subscriptionId)
    }
    public interface QuotaResource {
        String id()
        QuotaResourceInner innerModel()
        Integer limit()
        String name()
        ResourceState provisioningState()
        SystemData systemData()
        String type()
        Integer usage()
    }
    @Fluent
    public final class QuotaResourceListResult implements JsonSerializable<QuotaResourceListResult> {
        public QuotaResourceListResult()
        public String nextLink()
        public void validate()
        public List<QuotaResourceInner> value()
        public QuotaResourceListResult withNextLink(String nextLink)
        public QuotaResourceListResult withValue(List<QuotaResourceInner> value)
    }
    public interface Quotas {
        QuotaResource get(String location, String quotaBucketName)
        CheckQuotaAvailabilityResponse checkAvailability(String location, String quotaBucketName, QuotaBucketRequest body)
        Response<CheckQuotaAvailabilityResponse> checkAvailabilityWithResponse(String location, String quotaBucketName, QuotaBucketRequest body, Context context)
        PagedIterable<QuotaResource> list(String location)
        PagedIterable<QuotaResource> list(String location, Context context)
        Response<QuotaResource> getWithResponse(String location, String quotaBucketName, Context context)
    }
    public final class ResourceState extends ExpandableStringEnum<ResourceState> {
        public static final ResourceState SUCCEEDED = fromString("Succeeded");
        public static final ResourceState FAILED = fromString("Failed");
        public static final ResourceState CANCELED = fromString("Canceled");
        public static final ResourceState DELETED = fromString("Deleted");
        @Deprecated public ResourceState()
        public static ResourceState fromString(String name)
        public static Collection<ResourceState> values()
    }
    public final class Type extends ExpandableStringEnum<Type> {
        public static final Type SYSTEM_ASSIGNED = fromString("SystemAssigned");
        public static final Type USER_ASSIGNED = fromString("UserAssigned");
        @Deprecated public Type()
        public static Type fromString(String name)
        public static Collection<Type> values()
    }
    @Immutable
    public final class UserAssignedIdentity implements JsonSerializable<UserAssignedIdentity> {
        public UserAssignedIdentity()
        public UUID clientId()
        public UUID principalId()
        public void validate()
    }
}
```
