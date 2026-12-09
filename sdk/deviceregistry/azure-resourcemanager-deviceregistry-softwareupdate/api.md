```java
maven {
    parent : com.azure:azure-client-sdk-parent:1.7.0
    properties : com.azure.resourcemanager:azure-resourcemanager-deviceregistry-softwareupdate:1.0.0-beta.1
    configuration {
        jacoco {
            min-line-coverage : 0.0
            min-branch-coverage : 0.0
        }
    }
    name : Microsoft Azure SDK for Device Registry Software Update Management
    description : This package contains Microsoft Azure SDK for Device Registry Software Update Management SDK. For documentation on how to use this package, please see https://aka.ms/azsdk/java/mgmt. Microsoft Device Update resource provider. Package api-version 2026-11-02-preview.
    dependencies {
        // compile scope
        com.azure:azure-core 1.62.0
        com.azure:azure-core-management 1.20.1
    }
}
module com.azure.resourcemanager.deviceregistry.softwareupdate {
    requires transitive com.azure.core.management;
    exports com.azure.resourcemanager.deviceregistry.softwareupdate;
    exports com.azure.resourcemanager.deviceregistry.softwareupdate.fluent;
    exports com.azure.resourcemanager.deviceregistry.softwareupdate.fluent.models;
    exports com.azure.resourcemanager.deviceregistry.softwareupdate.models;
    opens com.azure.resourcemanager.deviceregistry.softwareupdate.fluent.models to com.azure.core;
    opens com.azure.resourcemanager.deviceregistry.softwareupdate.models to com.azure.core;
    opens com.azure.resourcemanager.deviceregistry.softwareupdate.implementation.models to com.azure.core;
}
package com.azure.resourcemanager.deviceregistry.softwareupdate {
    public final class DeviceRegistrySoftwareUpdateManager {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        public static DeviceRegistrySoftwareUpdateManager authenticate(TokenCredential credential, AzureProfile profile)
        public static DeviceRegistrySoftwareUpdateManager authenticate(HttpPipeline httpPipeline, AzureProfile profile)
        public static Configurable configure()
        public Operations operations()
        public DeviceRegistrySoftwareUpdateManagementClient serviceClient()
        public UpdateInstances updateInstances()
        public static final class Configurable {
            // This class does not have any public constructors, and is not able to be instantiated using 'new'.
            public DeviceRegistrySoftwareUpdateManager authenticate(TokenCredential credential, AzureProfile profile)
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
package com.azure.resourcemanager.deviceregistry.softwareupdate.fluent {
    public interface DeviceRegistrySoftwareUpdateManagementClient {
        String getApiVersion()
        Duration getDefaultPollInterval()
        String getEndpoint()
        HttpPipeline getHttpPipeline()
        OperationsClient getOperations()
        String getSubscriptionId()
        UpdateInstancesClient getUpdateInstances()
    }
    public interface OperationsClient {
        PagedIterable<OperationInner> list()
        PagedIterable<OperationInner> list(Context context)
    }
    public interface UpdateInstancesClient {
        SyncPoller<PollResult<UpdateInstanceInner>, UpdateInstanceInner> beginCreate(String resourceGroupName, String updateInstanceName, UpdateInstanceInner resource)
        SyncPoller<PollResult<UpdateInstanceInner>, UpdateInstanceInner> beginCreate(String resourceGroupName, String updateInstanceName, UpdateInstanceInner resource, Context context)
        SyncPoller<PollResult<Void>, Void> beginDelete(String resourceGroupName, String updateInstanceName)
        SyncPoller<PollResult<Void>, Void> beginDelete(String resourceGroupName, String updateInstanceName, Context context)
        SyncPoller<PollResult<UpdateInstanceInner>, UpdateInstanceInner> beginUpdate(String resourceGroupName, String updateInstanceName, UpdateInstanceUpdate properties)
        SyncPoller<PollResult<UpdateInstanceInner>, UpdateInstanceInner> beginUpdate(String resourceGroupName, String updateInstanceName, UpdateInstanceUpdate properties, Context context)
        UpdateInstanceInner getByResourceGroup(String resourceGroupName, String updateInstanceName)
        Response<UpdateInstanceInner> getByResourceGroupWithResponse(String resourceGroupName, String updateInstanceName, Context context)
        CheckNameAvailabilityResultInner checkNameAvailability(CheckNameAvailabilityRequest body)
        Response<CheckNameAvailabilityResultInner> checkNameAvailabilityWithResponse(CheckNameAvailabilityRequest body, Context context)
        UpdateInstanceInner create(String resourceGroupName, String updateInstanceName, UpdateInstanceInner resource)
        UpdateInstanceInner create(String resourceGroupName, String updateInstanceName, UpdateInstanceInner resource, Context context)
        void delete(String resourceGroupName, String updateInstanceName)
        void delete(String resourceGroupName, String updateInstanceName, Context context)
        PagedIterable<UpdateInstanceInner> list()
        PagedIterable<UpdateInstanceInner> list(Context context)
        PagedIterable<UpdateInstanceInner> listByResourceGroup(String resourceGroupName)
        PagedIterable<UpdateInstanceInner> listByResourceGroup(String resourceGroupName, Context context)
        UpdateInstanceInner update(String resourceGroupName, String updateInstanceName, UpdateInstanceUpdate properties)
        UpdateInstanceInner update(String resourceGroupName, String updateInstanceName, UpdateInstanceUpdate properties, Context context)
    }
}
package com.azure.resourcemanager.deviceregistry.softwareupdate.fluent.models {
    @Immutable
    public final class AccountLinkingInner implements JsonSerializable<AccountLinkingInner> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        public AccountLinkingState linkingState()
        public String namespaceResourceId()
    }
    @Immutable
    public final class CheckNameAvailabilityResultInner implements JsonSerializable<CheckNameAvailabilityResultInner> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        public String message()
        public Boolean nameAvailable()
        public CheckNameAvailabilityReason reason()
    }
    @Immutable
    public final class OperationInner implements JsonSerializable<OperationInner> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        public ActionType actionType()
        public Boolean isDataAction()
        public OperationDisplay display()
        public String name()
        public Origin origin()
    }
    @Fluent
    public final class UpdateInstanceInner extends Resource {
        public UpdateInstanceInner()
        public static UpdateInstanceInner fromJson(JsonReader jsonReader) throws IOException
        @Override public String id()
        public ManagedServiceIdentity identity()
        @Override public String name()
        public UpdateInstancePropertiesInner properties()
        public SystemData systemData()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        @Override public String type()
        public UpdateInstanceInner withIdentity(ManagedServiceIdentity identity)
        @Override public UpdateInstanceInner withLocation(String location)
        public UpdateInstanceInner withProperties(UpdateInstancePropertiesInner properties)
        @Override public UpdateInstanceInner withTags(Map<String, String> tags)
    }
    @Immutable
    public final class UpdateInstancePropertiesInner implements JsonSerializable<UpdateInstancePropertiesInner> {
        public UpdateInstancePropertiesInner()
        public AccountLinkingInner linking()
        public ProvisioningState provisioningState()
        public String serviceAddress()
    }
}
package com.azure.resourcemanager.deviceregistry.softwareupdate.models {
    public interface AccountLinking {
        AccountLinkingInner innerModel()
        AccountLinkingState linkingState()
        String namespaceResourceId()
    }
    public final class AccountLinkingState extends ExpandableStringEnum<AccountLinkingState> {
        public static final AccountLinkingState IN_PROGRESS = fromString("InProgress");
        public static final AccountLinkingState SUCCEEDED = fromString("Succeeded");
        public static final AccountLinkingState ORPHANED = fromString("Orphaned");
        @Deprecated public AccountLinkingState()
        public static AccountLinkingState fromString(String name)
        public static Collection<AccountLinkingState> values()
    }
    public final class ActionType extends ExpandableStringEnum<ActionType> {
        public static final ActionType INTERNAL = fromString("Internal");
        @Deprecated public ActionType()
        public static ActionType fromString(String name)
        public static Collection<ActionType> values()
    }
    public final class CheckNameAvailabilityReason extends ExpandableStringEnum<CheckNameAvailabilityReason> {
        public static final CheckNameAvailabilityReason INVALID = fromString("Invalid");
        public static final CheckNameAvailabilityReason ALREADY_EXISTS = fromString("AlreadyExists");
        @Deprecated public CheckNameAvailabilityReason()
        public static CheckNameAvailabilityReason fromString(String name)
        public static Collection<CheckNameAvailabilityReason> values()
    }
    @Fluent
    public final class CheckNameAvailabilityRequest implements JsonSerializable<CheckNameAvailabilityRequest> {
        public CheckNameAvailabilityRequest()
        public String name()
        public String type()
        public CheckNameAvailabilityRequest withName(String name)
        public CheckNameAvailabilityRequest withType(String type)
    }
    public interface CheckNameAvailabilityResult {
        CheckNameAvailabilityResultInner innerModel()
        String message()
        Boolean nameAvailable()
        CheckNameAvailabilityReason reason()
    }
    @Fluent
    public final class ManagedServiceIdentity implements JsonSerializable<ManagedServiceIdentity> {
        public ManagedServiceIdentity()
        public String principalId()
        public String tenantId()
        public ManagedServiceIdentityType type()
        public Map<String, UserAssignedIdentity> userAssignedIdentities()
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
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        public String description()
        public String operation()
        public String provider()
        public String resource()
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
    public final class ProvisioningState extends ExpandableStringEnum<ProvisioningState> {
        public static final ProvisioningState SUCCEEDED = fromString("Succeeded");
        public static final ProvisioningState FAILED = fromString("Failed");
        public static final ProvisioningState CANCELED = fromString("Canceled");
        public static final ProvisioningState ACCEPTED = fromString("Accepted");
        public static final ProvisioningState CREATING = fromString("Creating");
        public static final ProvisioningState DELETING = fromString("Deleting");
        @Deprecated public ProvisioningState()
        public static ProvisioningState fromString(String name)
        public static Collection<ProvisioningState> values()
    }
    public interface UpdateInstance {
        String id()
        ManagedServiceIdentity identity()
        UpdateInstanceInner innerModel()
        String location()
        String name()
        UpdateInstanceProperties properties()
        UpdateInstance refresh()
        UpdateInstance refresh(Context context)
        Region region()
        String regionName()
        String resourceGroupName()
        SystemData systemData()
        Map<String, String> tags()
        String type()
        UpdateInstance.Update update()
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
            interface WithCreate extends DefinitionStages.WithTags , DefinitionStages.WithProperties , DefinitionStages.WithIdentity {
                UpdateInstance create()
                UpdateInstance create(Context context)
            }
            interface WithTags {
                WithCreate withTags(Map<String, String> tags)
            }
            interface WithProperties {
                WithCreate withProperties(UpdateInstancePropertiesInner properties)
            }
            interface WithIdentity {
                WithCreate withIdentity(ManagedServiceIdentity identity)
            }
        }
        interface Update extends UpdateStages.WithTags , UpdateStages.WithIdentity {
            UpdateInstance apply()
            UpdateInstance apply(Context context)
        }
        interface UpdateStages {
            interface WithTags {
                Update withTags(Map<String, String> tags)
            }
            interface WithIdentity {
                Update withIdentity(ManagedServiceIdentity identity)
            }
        }
    }
    public interface UpdateInstanceProperties {
        UpdateInstancePropertiesInner innerModel()
        AccountLinking linking()
        ProvisioningState provisioningState()
        String serviceAddress()
    }
    @Fluent
    public final class UpdateInstanceUpdate implements JsonSerializable<UpdateInstanceUpdate> {
        public UpdateInstanceUpdate()
        public ManagedServiceIdentity identity()
        public Map<String, String> tags()
        public UpdateInstanceUpdate withIdentity(ManagedServiceIdentity identity)
        public UpdateInstanceUpdate withTags(Map<String, String> tags)
    }
    public interface UpdateInstances {
        UpdateInstance getById(String id)
        Response<UpdateInstance> getByIdWithResponse(String id, Context context)
        UpdateInstance getByResourceGroup(String resourceGroupName, String updateInstanceName)
        Response<UpdateInstance> getByResourceGroupWithResponse(String resourceGroupName, String updateInstanceName, Context context)
        CheckNameAvailabilityResult checkNameAvailability(CheckNameAvailabilityRequest body)
        Response<CheckNameAvailabilityResult> checkNameAvailabilityWithResponse(CheckNameAvailabilityRequest body, Context context)
        UpdateInstance.DefinitionStages.Blank define(String name)
        void delete(String resourceGroupName, String updateInstanceName, Context context)
        void deleteById(String id)
        void deleteByIdWithResponse(String id, Context context)
        void deleteByResourceGroup(String resourceGroupName, String updateInstanceName)
        PagedIterable<UpdateInstance> list()
        PagedIterable<UpdateInstance> list(Context context)
        PagedIterable<UpdateInstance> listByResourceGroup(String resourceGroupName)
        PagedIterable<UpdateInstance> listByResourceGroup(String resourceGroupName, Context context)
    }
    @Immutable
    public final class UserAssignedIdentity implements JsonSerializable<UserAssignedIdentity> {
        public UserAssignedIdentity()
        public String clientId()
        public String principalId()
    }
}
```
