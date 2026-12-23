# Code snippets and samples


## AssessmentProjectSummaryOperations

- [Get](#assessmentprojectsummaryoperations_get)
- [ListByParent](#assessmentprojectsummaryoperations_listbyparent)

## AssessmentProjectsOperations

- [Create](#assessmentprojectsoperations_create)
- [Delete](#assessmentprojectsoperations_delete)
- [GetByResourceGroup](#assessmentprojectsoperations_getbyresourcegroup)
- [List](#assessmentprojectsoperations_list)
- [ListByResourceGroup](#assessmentprojectsoperations_listbyresourcegroup)
- [Update](#assessmentprojectsoperations_update)

## Operations

- [List](#operations_list)

## PrivateEndpointConnectionOperations

- [Delete](#privateendpointconnectionoperations_delete)
- [Get](#privateendpointconnectionoperations_get)
- [ListByParent](#privateendpointconnectionoperations_listbyparent)
- [Update](#privateendpointconnectionoperations_update)

## PrivateLinkResourceOperations

- [Get](#privatelinkresourceoperations_get)
- [ListByParent](#privatelinkresourceoperations_listbyparent)
### AssessmentProjectSummaryOperations_Get

```java
/**
 * Samples for AssessmentProjectSummaryOperations Get.
 */
public final class AssessmentProjectSummaryOperationsGetSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/AssessmentProjectSummaryOperations_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: AssessmentProjectSummaryOperations_Get.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void assessmentProjectSummaryOperationsGet(
        com.azure.resourcemanager.migrate.assessmentprojects.MigrateManager manager) {
        manager.assessmentProjectSummaryOperations()
            .getWithResponse("piyushapp1", "PiyushApp15328project", "default", com.azure.core.util.Context.NONE);
    }
}
```

### AssessmentProjectSummaryOperations_ListByParent

```java
/**
 * Samples for AssessmentProjectSummaryOperations ListByParent.
 */
public final class AssessmentProjectSummaryOperationsListByParentSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/AssessmentProjectSummaryOperations_ListByParent_MaximumSet_Gen.json
     */
    /**
     * Sample code: AssessmentProjectSummaryOperations_ListByParent.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void assessmentProjectSummaryOperationsListByParent(
        com.azure.resourcemanager.migrate.assessmentprojects.MigrateManager manager) {
        manager.assessmentProjectSummaryOperations()
            .listByParent("piyushapp1", "PiyushApp15328project", com.azure.core.util.Context.NONE);
    }
}
```

### AssessmentProjectsOperations_Create

```java
import com.azure.resourcemanager.migrate.assessmentprojects.models.ProjectProperties;
import com.azure.resourcemanager.migrate.assessmentprojects.models.ProjectStatus;
import java.util.HashMap;
import java.util.Map;

/**
 * Samples for AssessmentProjectsOperations Create.
 */
public final class AssessmentProjectsOperationsCreateSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/AssessmentProjectsOperations_Create_MaximumSet_Gen.json
     */
    /**
     * Sample code: AssessmentProjectsOperations_Create.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void assessmentProjectsOperationsCreate(
        com.azure.resourcemanager.migrate.assessmentprojects.MigrateManager manager) {
        manager.assessmentProjectsOperations()
            .define("sakanwar1204project")
            .withRegion("southeastasia")
            .withExistingResourceGroup("sakanwar")
            .withTags(mapOf("Migrate Project", "sakanwar-PE-SEA"))
            .withProperties(new ProjectProperties().withAssessmentSolutionId(
                "/subscriptions/4bd2aa0f-2bd2-4d67-91a8-5a4533d58600/resourceGroups/sakanwar/providers/Microsoft.Storage/storageAccounts/sakanwar1204usa")
                .withProjectStatus(ProjectStatus.ACTIVE)
                .withPublicNetworkAccess("Disabled")
                .withCustomerStorageAccountArmId(
                    "/subscriptions/4bd2aa0f-2bd2-4d67-91a8-5a4533d58600/resourceGroups/sakanwar/providers/Microsoft.Storage/storageAccounts/sakanwar1204usa"))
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

### AssessmentProjectsOperations_Delete

```java
/**
 * Samples for AssessmentProjectsOperations Delete.
 */
public final class AssessmentProjectsOperationsDeleteSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/AssessmentProjectsOperations_Delete_MaximumSet_Gen.json
     */
    /**
     * Sample code: AssessmentProjectsOperations_Delete.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void assessmentProjectsOperationsDelete(
        com.azure.resourcemanager.migrate.assessmentprojects.MigrateManager manager) {
        manager.assessmentProjectsOperations()
            .deleteByResourceGroupWithResponse("rgmigrate", "zqrsyncwahgydqvwuchkfd", com.azure.core.util.Context.NONE);
    }
}
```

### AssessmentProjectsOperations_GetByResourceGroup

```java
/**
 * Samples for AssessmentProjectsOperations GetByResourceGroup.
 */
public final class AssessmentProjectsOperationsGetByResourceGroupSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/AssessmentProjectsOperations_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: AssessmentProjectsOperations_Get.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void
        assessmentProjectsOperationsGet(com.azure.resourcemanager.migrate.assessmentprojects.MigrateManager manager) {
        manager.assessmentProjectsOperations()
            .getByResourceGroupWithResponse("sakanwar", "sakanwar1204project", com.azure.core.util.Context.NONE);
    }
}
```

### AssessmentProjectsOperations_List

```java
/**
 * Samples for AssessmentProjectsOperations List.
 */
public final class AssessmentProjectsOperationsListSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/AssessmentProjectsOperations_ListBySubscription_MaximumSet_Gen.json
     */
    /**
     * Sample code: AssessmentProjectsOperations_ListBySubscription.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void assessmentProjectsOperationsListBySubscription(
        com.azure.resourcemanager.migrate.assessmentprojects.MigrateManager manager) {
        manager.assessmentProjectsOperations().list(com.azure.core.util.Context.NONE);
    }
}
```

### AssessmentProjectsOperations_ListByResourceGroup

```java
/**
 * Samples for AssessmentProjectsOperations ListByResourceGroup.
 */
public final class AssessmentProjectsOperationsListByResourceGroupSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/AssessmentProjectsOperations_ListByParent_MaximumSet_Gen.json
     */
    /**
     * Sample code: AssessmentProjectsOperations_ListByParent.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void assessmentProjectsOperationsListByParent(
        com.azure.resourcemanager.migrate.assessmentprojects.MigrateManager manager) {
        manager.assessmentProjectsOperations().listByResourceGroup("sakanwar", com.azure.core.util.Context.NONE);
    }
}
```

### AssessmentProjectsOperations_Update

```java
import com.azure.resourcemanager.migrate.assessmentprojects.models.AssessmentProject;
import com.azure.resourcemanager.migrate.assessmentprojects.models.ProjectProperties;
import com.azure.resourcemanager.migrate.assessmentprojects.models.ProjectStatus;
import java.util.HashMap;
import java.util.Map;

/**
 * Samples for AssessmentProjectsOperations Update.
 */
public final class AssessmentProjectsOperationsUpdateSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/AssessmentProjectsOperations_Update_MaximumSet_Gen.json
     */
    /**
     * Sample code: AssessmentProjectsOperations_Update.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void assessmentProjectsOperationsUpdate(
        com.azure.resourcemanager.migrate.assessmentprojects.MigrateManager manager) {
        AssessmentProject resource = manager.assessmentProjectsOperations()
            .getByResourceGroupWithResponse("sakanwar", "sakanwar1204project", com.azure.core.util.Context.NONE)
            .getValue();
        resource.update()
            .withTags(mapOf("Migrate Project", "sakanwar-PE-SEA"))
            .withProperties(new ProjectProperties().withAssessmentSolutionId(
                "/subscriptions/4bd2aa0f-2bd2-4d67-91a8-5a4533d58600/resourceGroups/sakanwar/providers/Microsoft.Storage/storageAccounts/sakanwar1204usa")
                .withProjectStatus(ProjectStatus.ACTIVE)
                .withPublicNetworkAccess("Disabled")
                .withCustomerStorageAccountArmId(
                    "/subscriptions/4bd2aa0f-2bd2-4d67-91a8-5a4533d58600/resourceGroups/sakanwar/providers/Microsoft.Storage/storageAccounts/sakanwar1204usa"))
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

### Operations_List

```java
/**
 * Samples for Operations List.
 */
public final class OperationsListSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/Operations_List_MaximumSet_Gen.json
     */
    /**
     * Sample code: Operations_List.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void operationsList(com.azure.resourcemanager.migrate.assessmentprojects.MigrateManager manager) {
        manager.operations().list(com.azure.core.util.Context.NONE);
    }
}
```

### PrivateEndpointConnectionOperations_Delete

```java
/**
 * Samples for PrivateEndpointConnectionOperations Delete.
 */
public final class PrivateEndpointConnectionOperationsDeleteSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/PrivateEndpointConnectionOperations_Delete_MaximumSet_Gen.json
     */
    /**
     * Sample code: PrivateEndpointConnectionOperations_Delete.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void privateEndpointConnectionOperationsDelete(
        com.azure.resourcemanager.migrate.assessmentprojects.MigrateManager manager) {
        manager.privateEndpointConnectionOperations()
            .deleteWithResponse("sakanwar", "sakanwar1204project",
                "sakanwar1204project1634pe.bf42f8a1-09f5-4ee4-aea6-a019cc60f9d7", com.azure.core.util.Context.NONE);
    }
}
```

### PrivateEndpointConnectionOperations_Get

```java
/**
 * Samples for PrivateEndpointConnectionOperations Get.
 */
public final class PrivateEndpointConnectionOperationsGetSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/PrivateEndpointConnectionOperations_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: PrivateEndpointConnectionOperations_Get.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void privateEndpointConnectionOperationsGet(
        com.azure.resourcemanager.migrate.assessmentprojects.MigrateManager manager) {
        manager.privateEndpointConnectionOperations()
            .getWithResponse("sakanwar", "sakanwar1204project",
                "sakanwar1204project1634pe.bf42f8a1-09f5-4ee4-aea6-a019cc60f9d7", com.azure.core.util.Context.NONE);
    }
}
```

### PrivateEndpointConnectionOperations_ListByParent

```java
/**
 * Samples for PrivateEndpointConnectionOperations ListByParent.
 */
public final class PrivateEndpointConnectionOperationsListByParentSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/PrivateEndpointConnectionOperations_ListByParent_MaximumSet_Gen.json
     */
    /**
     * Sample code: PrivateEndpointConnectionOperations_ListByParent.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void privateEndpointConnectionOperationsListByParent(
        com.azure.resourcemanager.migrate.assessmentprojects.MigrateManager manager) {
        manager.privateEndpointConnectionOperations()
            .listByParent("sakanwar", "sakanwar1204project", com.azure.core.util.Context.NONE);
    }
}
```

### PrivateEndpointConnectionOperations_Update

```java
import com.azure.resourcemanager.migrate.assessmentprojects.fluent.models.PrivateEndpointConnectionInner;
import com.azure.resourcemanager.migrate.assessmentprojects.models.PrivateEndpoint;
import com.azure.resourcemanager.migrate.assessmentprojects.models.PrivateEndpointConnectionProperties;
import com.azure.resourcemanager.migrate.assessmentprojects.models.PrivateEndpointServiceConnectionStatus;
import com.azure.resourcemanager.migrate.assessmentprojects.models.PrivateLinkServiceConnectionState;

/**
 * Samples for PrivateEndpointConnectionOperations Update.
 */
public final class PrivateEndpointConnectionOperationsUpdateSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/PrivateEndpointConnectionOperations_Update_MaximumSet_Gen.json
     */
    /**
     * Sample code: PrivateEndpointConnectionOperations_Update.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void privateEndpointConnectionOperationsUpdate(
        com.azure.resourcemanager.migrate.assessmentprojects.MigrateManager manager) {
        manager.privateEndpointConnectionOperations()
            .update("sakanwar", "sakanwar1204project", "sakanwar1204project1634pe.bf42f8a1-09f5-4ee4-aea6-a019cc60f9d7",
                new PrivateEndpointConnectionInner()
                    .withProperties(new PrivateEndpointConnectionProperties().withPrivateEndpoint(new PrivateEndpoint())
                        .withPrivateLinkServiceConnectionState(new PrivateLinkServiceConnectionState()
                            .withStatus(PrivateEndpointServiceConnectionStatus.APPROVED)
                            .withActionsRequired(""))),
                com.azure.core.util.Context.NONE);
    }
}
```

### PrivateLinkResourceOperations_Get

```java
/**
 * Samples for PrivateLinkResourceOperations Get.
 */
public final class PrivateLinkResourceOperationsGetSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/PrivateLinkResourceOperations_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: PrivateLinkResourceOperations_Get.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void
        privateLinkResourceOperationsGet(com.azure.resourcemanager.migrate.assessmentprojects.MigrateManager manager) {
        manager.privateLinkResourceOperations()
            .getWithResponse("sakanwar", "sakanwar1204project", "Default", com.azure.core.util.Context.NONE);
    }
}
```

### PrivateLinkResourceOperations_ListByParent

```java
/**
 * Samples for PrivateLinkResourceOperations ListByParent.
 */
public final class PrivateLinkResourceOperationsListByParentSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/PrivateLinkResourceOperations_ListByParent_MaximumSet_Gen.json
     */
    /**
     * Sample code: PrivateLinkResourceOperations_ListByParent.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void privateLinkResourceOperationsListByParent(
        com.azure.resourcemanager.migrate.assessmentprojects.MigrateManager manager) {
        manager.privateLinkResourceOperations()
            .listByParent("sakanwar", "sakanwar1204project", com.azure.core.util.Context.NONE);
    }
}
```

