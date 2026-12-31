# Code snippets and samples


## Operations

- [List](#operations_list)

## ServiceConnector

- [CreateOrUpdate](#serviceconnector_createorupdate)
- [Delete](#serviceconnector_delete)
- [GetByResourceGroup](#serviceconnector_getbyresourcegroup)
- [List](#serviceconnector_list)
- [ListByResourceGroup](#serviceconnector_listbyresourcegroup)
- [Update](#serviceconnector_update)
### Operations_List

```java
/**
 * Samples for Operations List.
 */
public final class OperationsListSamples {
    /*
     * x-ms-original-file: 2026-11-01-preview/Operations_List.json
     */
    /**
     * Sample code: List resource provider operations.
     * 
     * @param manager Entry point to Windows365ServiceConnectorManager.
     */
    public static void listResourceProviderOperations(
        com.azure.resourcemanager.windows365.serviceconnector.Windows365ServiceConnectorManager manager) {
        manager.operations().list(com.azure.core.util.Context.NONE);
    }
}
```

### ServiceConnector_CreateOrUpdate

```java
import com.azure.resourcemanager.windows365.serviceconnector.models.ManagedServiceIdentity;
import com.azure.resourcemanager.windows365.serviceconnector.models.ManagedServiceIdentityType;
import com.azure.resourcemanager.windows365.serviceconnector.models.ServiceConnectorProperties;
import com.azure.resourcemanager.windows365.serviceconnector.models.TargetResourceIdentityMapping;
import com.azure.resourcemanager.windows365.serviceconnector.models.UserAssignedIdentity;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * Samples for ServiceConnector CreateOrUpdate.
 */
public final class ServiceConnectorCreateOrUpdateSamples {
    /*
     * x-ms-original-file: 2026-11-01-preview/ServiceConnectors_CreateWithSystemAssignedIdentity.json
     */
    /**
     * Sample code: Create a service connector with a system-assigned identity.
     * 
     * @param manager Entry point to Windows365ServiceConnectorManager.
     */
    public static void createAServiceConnectorWithASystemAssignedIdentity(
        com.azure.resourcemanager.windows365.serviceconnector.Windows365ServiceConnectorManager manager) {
        manager.serviceConnectors()
            .define("connector1")
            .withRegion("eastus2")
            .withExistingResourceGroup("rg1")
            .withProperties(new ServiceConnectorProperties())
            .withIdentity(new ManagedServiceIdentity().withType(ManagedServiceIdentityType.SYSTEM_ASSIGNED))
            .create();
    }

    /*
     * x-ms-original-file: 2026-11-01-preview/ServiceConnectors_CreateWithSystemAndUserAssignedIdentities.json
     */
    /**
     * Sample code: Create a service connector with system-assigned and multiple user-assigned identities.
     * 
     * @param manager Entry point to Windows365ServiceConnectorManager.
     */
    public static void createAServiceConnectorWithSystemAssignedAndMultipleUserAssignedIdentities(
        com.azure.resourcemanager.windows365.serviceconnector.Windows365ServiceConnectorManager manager) {
        manager.serviceConnectors()
            .define("connector1")
            .withRegion("eastus2")
            .withExistingResourceGroup("rg1")
            .withProperties(new ServiceConnectorProperties())
            .withIdentity(new ManagedServiceIdentity()
                .withType(ManagedServiceIdentityType.fromString("SystemAssigned, UserAssigned"))
                .withUserAssignedIdentities(mapOf(
                    "/subscriptions/00000000-0000-0000-0000-000000000000/resourceGroups/rg1/providers/Microsoft.ManagedIdentity/userAssignedIdentities/connector-identity-1",
                    new UserAssignedIdentity(),
                    "/subscriptions/00000000-0000-0000-0000-000000000000/resourceGroups/rg1/providers/Microsoft.ManagedIdentity/userAssignedIdentities/connector-identity-2",
                    new UserAssignedIdentity())))
            .create();
    }

    /*
     * x-ms-original-file: 2026-11-01-preview/ServiceConnectors_CreateOrUpdateWithTargetResourceIdentityMappings.json
     */
    /**
     * Sample code: Create or update a service connector with existing user-assigned identities and target resource
     * mappings.
     * 
     * @param manager Entry point to Windows365ServiceConnectorManager.
     */
    public static void createOrUpdateAServiceConnectorWithExistingUserAssignedIdentitiesAndTargetResourceMappings(
        com.azure.resourcemanager.windows365.serviceconnector.Windows365ServiceConnectorManager manager) {
        manager.serviceConnectors()
            .define("connector1")
            .withRegion("eastus2")
            .withExistingResourceGroup("rg1")
            .withProperties(new ServiceConnectorProperties().withTargetResourceIdentityMappings(Arrays.asList(
                new TargetResourceIdentityMapping().withTargetResourceId(
                    "/subscriptions/00000000-0000-0000-0000-000000000000/resourceGroups/rg1/providers/Microsoft.KeyVault/vaults/connector-vault-1")
                    .withPrincipalId("22222222-2222-4222-8222-222222222222"),
                new TargetResourceIdentityMapping().withTargetResourceId(
                    "/subscriptions/00000000-0000-0000-0000-000000000000/resourceGroups/rg1/providers/Microsoft.KeyVault/vaults/connector-vault-2")
                    .withPrincipalId("22222222-2222-4222-8222-222222222222"),
                new TargetResourceIdentityMapping().withTargetResourceId(
                    "/subscriptions/00000000-0000-0000-0000-000000000000/resourceGroups/rg1/providers/Microsoft.KeyVault/vaults/connector-vault-3")
                    .withPrincipalId("33333333-3333-4333-8333-333333333333"))))
            .withIdentity(new ManagedServiceIdentity().withType(ManagedServiceIdentityType.USER_ASSIGNED)
                .withUserAssignedIdentities(mapOf(
                    "/subscriptions/00000000-0000-0000-0000-000000000000/resourceGroups/rg1/providers/Microsoft.ManagedIdentity/userAssignedIdentities/connector-identity-1",
                    new UserAssignedIdentity(),
                    "/subscriptions/00000000-0000-0000-0000-000000000000/resourceGroups/rg1/providers/Microsoft.ManagedIdentity/userAssignedIdentities/connector-identity-2",
                    new UserAssignedIdentity())))
            .create();
    }

    /*
     * x-ms-original-file: 2026-11-01-preview/ServiceConnectors_CreateWithMultipleUserAssignedIdentities.json
     */
    /**
     * Sample code: Create a service connector with multiple user-assigned identities.
     * 
     * @param manager Entry point to Windows365ServiceConnectorManager.
     */
    public static void createAServiceConnectorWithMultipleUserAssignedIdentities(
        com.azure.resourcemanager.windows365.serviceconnector.Windows365ServiceConnectorManager manager) {
        manager.serviceConnectors()
            .define("connector1")
            .withRegion("eastus2")
            .withExistingResourceGroup("rg1")
            .withProperties(new ServiceConnectorProperties())
            .withIdentity(new ManagedServiceIdentity().withType(ManagedServiceIdentityType.USER_ASSIGNED)
                .withUserAssignedIdentities(mapOf(
                    "/subscriptions/00000000-0000-0000-0000-000000000000/resourceGroups/rg1/providers/Microsoft.ManagedIdentity/userAssignedIdentities/connector-identity-1",
                    new UserAssignedIdentity(),
                    "/subscriptions/00000000-0000-0000-0000-000000000000/resourceGroups/rg1/providers/Microsoft.ManagedIdentity/userAssignedIdentities/connector-identity-2",
                    new UserAssignedIdentity())))
            .create();
    }

    /*
     * x-ms-original-file: 2026-11-01-preview/ServiceConnectors_CreateWithUserAssignedIdentity.json
     */
    /**
     * Sample code: Create a service connector with a user-assigned identity.
     * 
     * @param manager Entry point to Windows365ServiceConnectorManager.
     */
    public static void createAServiceConnectorWithAUserAssignedIdentity(
        com.azure.resourcemanager.windows365.serviceconnector.Windows365ServiceConnectorManager manager) {
        manager.serviceConnectors()
            .define("connector1")
            .withRegion("eastus2")
            .withExistingResourceGroup("rg1")
            .withProperties(new ServiceConnectorProperties())
            .withIdentity(new ManagedServiceIdentity().withType(ManagedServiceIdentityType.USER_ASSIGNED)
                .withUserAssignedIdentities(mapOf(
                    "/subscriptions/00000000-0000-0000-0000-000000000000/resourceGroups/rg1/providers/Microsoft.ManagedIdentity/userAssignedIdentities/identity1",
                    new UserAssignedIdentity())))
            .create();
    }

    // Use "Map.of" if available
    @SuppressWarnings("unchecked")
    private static <T> Map<String, T> mapOf(Object... inputs) {
        Map<String, T> map = new HashMap<>();
        for (int i = 0; i < inputs.length; i += 2) {
            String key = (String) inputs[i];
            T value = (T) inputs[i + 1];
            map.put(key, value);
        }
        return map;
    }
}
```

### ServiceConnector_Delete

```java
/**
 * Samples for ServiceConnector Delete.
 */
public final class ServiceConnectorDeleteSamples {
    /*
     * x-ms-original-file: 2026-11-01-preview/ServiceConnectors_Delete.json
     */
    /**
     * Sample code: Delete a service connector.
     * 
     * @param manager Entry point to Windows365ServiceConnectorManager.
     */
    public static void deleteAServiceConnector(
        com.azure.resourcemanager.windows365.serviceconnector.Windows365ServiceConnectorManager manager) {
        manager.serviceConnectors()
            .deleteByResourceGroupWithResponse("rg1", "connector1", com.azure.core.util.Context.NONE);
    }
}
```

### ServiceConnector_GetByResourceGroup

```java
/**
 * Samples for ServiceConnector GetByResourceGroup.
 */
public final class ServiceConnectorGetByResourceGroupSamples {
    /*
     * x-ms-original-file: 2026-11-01-preview/ServiceConnectors_Get.json
     */
    /**
     * Sample code: Get a service connector.
     * 
     * @param manager Entry point to Windows365ServiceConnectorManager.
     */
    public static void getAServiceConnector(
        com.azure.resourcemanager.windows365.serviceconnector.Windows365ServiceConnectorManager manager) {
        manager.serviceConnectors()
            .getByResourceGroupWithResponse("rg1", "connector1", com.azure.core.util.Context.NONE);
    }
}
```

### ServiceConnector_List

```java
/**
 * Samples for ServiceConnector List.
 */
public final class ServiceConnectorListSamples {
    /*
     * x-ms-original-file: 2026-11-01-preview/ServiceConnectors_ListBySubscription.json
     */
    /**
     * Sample code: List service connectors by subscription.
     * 
     * @param manager Entry point to Windows365ServiceConnectorManager.
     */
    public static void listServiceConnectorsBySubscription(
        com.azure.resourcemanager.windows365.serviceconnector.Windows365ServiceConnectorManager manager) {
        manager.serviceConnectors().list(com.azure.core.util.Context.NONE);
    }
}
```

### ServiceConnector_ListByResourceGroup

```java
/**
 * Samples for ServiceConnector ListByResourceGroup.
 */
public final class ServiceConnectorListByResourceGroupSamples {
    /*
     * x-ms-original-file: 2026-11-01-preview/ServiceConnectors_ListByResourceGroup.json
     */
    /**
     * Sample code: List service connectors by resource group.
     * 
     * @param manager Entry point to Windows365ServiceConnectorManager.
     */
    public static void listServiceConnectorsByResourceGroup(
        com.azure.resourcemanager.windows365.serviceconnector.Windows365ServiceConnectorManager manager) {
        manager.serviceConnectors().listByResourceGroup("rg1", com.azure.core.util.Context.NONE);
    }
}
```

### ServiceConnector_Update

```java
import com.azure.resourcemanager.windows365.serviceconnector.models.ServiceConnector;
import com.azure.resourcemanager.windows365.serviceconnector.models.ServiceConnectorUpdateProperties;
import com.azure.resourcemanager.windows365.serviceconnector.models.TargetResourceIdentityMapping;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * Samples for ServiceConnector Update.
 */
public final class ServiceConnectorUpdateSamples {
    /*
     * x-ms-original-file: 2026-11-01-preview/ServiceConnectors_UpdateTargetResourceIdentityMappings.json
     */
    /**
     * Sample code: Update target resource mappings using existing user-assigned identities.
     * 
     * @param manager Entry point to Windows365ServiceConnectorManager.
     */
    public static void updateTargetResourceMappingsUsingExistingUserAssignedIdentities(
        com.azure.resourcemanager.windows365.serviceconnector.Windows365ServiceConnectorManager manager) {
        ServiceConnector resource = manager.serviceConnectors()
            .getByResourceGroupWithResponse("rg1", "connector1", com.azure.core.util.Context.NONE)
            .getValue();
        resource.update()
            .withProperties(new ServiceConnectorUpdateProperties().withTargetResourceIdentityMappings(Arrays.asList(
                new TargetResourceIdentityMapping().withTargetResourceId(
                    "/subscriptions/00000000-0000-0000-0000-000000000000/resourceGroups/rg1/providers/Microsoft.KeyVault/vaults/connector-vault-1")
                    .withPrincipalId("22222222-2222-4222-8222-222222222222"),
                new TargetResourceIdentityMapping().withTargetResourceId(
                    "/subscriptions/00000000-0000-0000-0000-000000000000/resourceGroups/rg1/providers/Microsoft.KeyVault/vaults/connector-vault-2")
                    .withPrincipalId("22222222-2222-4222-8222-222222222222"),
                new TargetResourceIdentityMapping().withTargetResourceId(
                    "/subscriptions/00000000-0000-0000-0000-000000000000/resourceGroups/rg1/providers/Microsoft.KeyVault/vaults/connector-vault-3")
                    .withPrincipalId("33333333-3333-4333-8333-333333333333"))))
            .apply();
    }

    /*
     * x-ms-original-file: 2026-11-01-preview/ServiceConnectors_Update.json
     */
    /**
     * Sample code: Update service connector tags without changing identity mappings.
     * 
     * @param manager Entry point to Windows365ServiceConnectorManager.
     */
    public static void updateServiceConnectorTagsWithoutChangingIdentityMappings(
        com.azure.resourcemanager.windows365.serviceconnector.Windows365ServiceConnectorManager manager) {
        ServiceConnector resource = manager.serviceConnectors()
            .getByResourceGroupWithResponse("rg1", "connector1", com.azure.core.util.Context.NONE)
            .getValue();
        resource.update().withTags(mapOf("environment", "production")).apply();
    }

    /*
     * x-ms-original-file: 2026-11-01-preview/ServiceConnectors_ClearTargetResourceIdentityMappings.json
     */
    /**
     * Sample code: Update a service connector to clear all target resource identity mappings.
     * 
     * @param manager Entry point to Windows365ServiceConnectorManager.
     */
    public static void updateAServiceConnectorToClearAllTargetResourceIdentityMappings(
        com.azure.resourcemanager.windows365.serviceconnector.Windows365ServiceConnectorManager manager) {
        ServiceConnector resource = manager.serviceConnectors()
            .getByResourceGroupWithResponse("rg1", "connector1", com.azure.core.util.Context.NONE)
            .getValue();
        resource.update()
            .withProperties(new ServiceConnectorUpdateProperties().withTargetResourceIdentityMappings(Arrays.asList()))
            .apply();
    }

    /*
     * x-ms-original-file: 2026-11-01-preview/ServiceConnectors_UpdateWithSystemAndUserAssignedIdentityMappings.json
     */
    /**
     * Sample code: Update target resource mappings using existing system-assigned and user-assigned identities.
     * 
     * @param manager Entry point to Windows365ServiceConnectorManager.
     */
    public static void updateTargetResourceMappingsUsingExistingSystemAssignedAndUserAssignedIdentities(
        com.azure.resourcemanager.windows365.serviceconnector.Windows365ServiceConnectorManager manager) {
        ServiceConnector resource = manager.serviceConnectors()
            .getByResourceGroupWithResponse("rg1", "connector1", com.azure.core.util.Context.NONE)
            .getValue();
        resource.update()
            .withProperties(new ServiceConnectorUpdateProperties().withTargetResourceIdentityMappings(Arrays.asList(
                new TargetResourceIdentityMapping().withTargetResourceId(
                    "/subscriptions/00000000-0000-0000-0000-000000000000/resourceGroups/rg1/providers/Microsoft.KeyVault/vaults/connector-vault-1")
                    .withPrincipalId("11111111-1111-4111-8111-111111111111"),
                new TargetResourceIdentityMapping().withTargetResourceId(
                    "/subscriptions/00000000-0000-0000-0000-000000000000/resourceGroups/rg1/providers/Microsoft.KeyVault/vaults/connector-vault-2")
                    .withPrincipalId("11111111-1111-4111-8111-111111111111"),
                new TargetResourceIdentityMapping().withTargetResourceId(
                    "/subscriptions/00000000-0000-0000-0000-000000000000/resourceGroups/rg1/providers/Microsoft.KeyVault/vaults/connector-vault-3")
                    .withPrincipalId("22222222-2222-4222-8222-222222222222"),
                new TargetResourceIdentityMapping().withTargetResourceId(
                    "/subscriptions/00000000-0000-0000-0000-000000000000/resourceGroups/rg1/providers/Microsoft.KeyVault/vaults/connector-vault-4")
                    .withPrincipalId("33333333-3333-4333-8333-333333333333"))))
            .apply();
    }

    // Use "Map.of" if available
    @SuppressWarnings("unchecked")
    private static <T> Map<String, T> mapOf(Object... inputs) {
        Map<String, T> map = new HashMap<>();
        for (int i = 0; i < inputs.length; i += 2) {
            String key = (String) inputs[i];
            T value = (T) inputs[i + 1];
            map.put(key, value);
        }
        return map;
    }
}
```

