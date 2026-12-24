# Code snippets and samples


## ModelDeployments

- [CreateOrUpdate](#modeldeployments_createorupdate)
- [Delete](#modeldeployments_delete)
- [Get](#modeldeployments_get)
- [ListByModelsService](#modeldeployments_listbymodelsservice)
- [Update](#modeldeployments_update)

## ModelsServices

- [CreateOrUpdate](#modelsservices_createorupdate)
- [Delete](#modelsservices_delete)
- [GetByResourceGroup](#modelsservices_getbyresourcegroup)
- [List](#modelsservices_list)
- [ListByResourceGroup](#modelsservices_listbyresourcegroup)
- [Update](#modelsservices_update)

## Operations

- [List](#operations_list)
### ModelDeployments_CreateOrUpdate

```java
import com.azure.resourcemanager.foundrylocal.models.AzureMlCustomModelSource;
import com.azure.resourcemanager.foundrylocal.models.CatalogModel;
import com.azure.resourcemanager.foundrylocal.models.ComputeType;
import com.azure.resourcemanager.foundrylocal.models.CustomModel;
import com.azure.resourcemanager.foundrylocal.models.ExtendedLocation;
import com.azure.resourcemanager.foundrylocal.models.ExtendedLocationType;
import com.azure.resourcemanager.foundrylocal.models.MaasFormat;
import com.azure.resourcemanager.foundrylocal.models.MaasModel;
import com.azure.resourcemanager.foundrylocal.models.MaasSku;
import com.azure.resourcemanager.foundrylocal.models.ModelDeploymentProperties;
import com.azure.resourcemanager.foundrylocal.models.ResourceLimits;
import com.azure.resourcemanager.foundrylocal.models.ResourceRequests;
import com.azure.resourcemanager.foundrylocal.models.ResourceRequirements;
import com.azure.resourcemanager.foundrylocal.models.RuntimeType;
import com.azure.resourcemanager.foundrylocal.models.WorkloadType;

/**
 * Samples for ModelDeployments CreateOrUpdate.
 */
public final class ModelDeploymentsCreateOrUpdateSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/ModelDeployments_CreateOrUpdate_ChangeCustomModel.json
     */
    /**
     * Sample code: Change the version of a registered custom model.
     * 
     * @param manager Entry point to FoundryLocalManager.
     */
    public static void
        changeTheVersionOfARegisteredCustomModel(com.azure.resourcemanager.foundrylocal.FoundryLocalManager manager) {
        manager.modelDeployments()
            .define("registered-model")
            .withRegion("eastus2")
            .withExistingModelsService("rg1", "edge")
            .withProperties(new ModelDeploymentProperties()
                .withModel(new CustomModel().withSource(new AzureMlCustomModelSource()
                    .withAssetId("azureml://registries/private-registry/models/my-model/versions/8")))
                .withWorkloadType(WorkloadType.GENERATIVE)
                .withReplicas(1))
            .withExtendedLocation(new ExtendedLocation().withName(
                "/subscriptions/00000000-0000-0000-0000-000000000000/resourceGroups/rg1/providers/Microsoft.ExtendedLocation/customLocations/my-custom-location")
                .withType(ExtendedLocationType.CUSTOM_LOCATION))
            .create();
    }

    /*
     * x-ms-original-file: 2026-12-01-preview/ModelDeployments_CreateOrUpdate_ChangeModel.json
     */
    /**
     * Sample code: Change the catalog model of a ModelDeployment.
     * 
     * @param manager Entry point to FoundryLocalManager.
     */
    public static void
        changeTheCatalogModelOfAModelDeployment(com.azure.resourcemanager.foundrylocal.FoundryLocalManager manager) {
        manager.modelDeployments()
            .define("phi-4-deployment")
            .withRegion("eastus2")
            .withExistingModelsService("rg1", "edge")
            .withProperties(new ModelDeploymentProperties()
                .withModel(new CatalogModel().withAssetId("azureml://registries/azureml/models/phi-4/versions/2"))
                .withWorkloadType(WorkloadType.GENERATIVE)
                .withReplicas(1))
            .withExtendedLocation(new ExtendedLocation().withName(
                "/subscriptions/00000000-0000-0000-0000-000000000000/resourceGroups/rg1/providers/Microsoft.ExtendedLocation/customLocations/my-custom-location")
                .withType(ExtendedLocationType.CUSTOM_LOCATION))
            .create();
    }

    /*
     * x-ms-original-file: 2026-12-01-preview/ModelDeployments_CreateOrUpdate_MaasCapacity.json
     */
    /**
     * Sample code: Change the capacity of a MaaS deployment.
     * 
     * @param manager Entry point to FoundryLocalManager.
     */
    public static void
        changeTheCapacityOfAMaaSDeployment(com.azure.resourcemanager.foundrylocal.FoundryLocalManager manager) {
        manager.modelDeployments()
            .define("maas-model")
            .withRegion("eastus2")
            .withExistingModelsService("rg1", "edge")
            .withProperties(new ModelDeploymentProperties()
                .withModel(new MaasModel().withFormat(MaasFormat.OPEN_AI)
                    .withModelName("gpt-4o")
                    .withModelVersion("2024-08-06")
                    .withBackendRef("configured-backend")
                    .withMaasDeploymentName("gpt-4o-edge")
                    .withSku(new MaasSku().withName("ProvisionedManaged").withCapacity(120)))
                .withWorkloadType(WorkloadType.GENERATIVE)
                .withReplicas(1))
            .withExtendedLocation(new ExtendedLocation().withName(
                "/subscriptions/00000000-0000-0000-0000-000000000000/resourceGroups/rg1/providers/Microsoft.ExtendedLocation/customLocations/my-custom-location")
                .withType(ExtendedLocationType.CUSTOM_LOCATION))
            .create();
    }

    /*
     * x-ms-original-file: 2026-12-01-preview/ModelDeployments_CreateOrUpdate_AzureML_AssetId.json
     */
    /**
     * Sample code: Deploy a registered custom AzureML model by asset ID.
     * 
     * @param manager Entry point to FoundryLocalManager.
     */
    public static void deployARegisteredCustomAzureMLModelByAssetID(
        com.azure.resourcemanager.foundrylocal.FoundryLocalManager manager) {
        manager.modelDeployments()
            .define("registered-model")
            .withRegion("eastus2")
            .withExistingModelsService("rg1", "edge")
            .withProperties(
                new ModelDeploymentProperties()
                    .withModel(new CustomModel().withSource(new AzureMlCustomModelSource()
                        .withAssetId("azureml://registries/private-registry/models/my-model/versions/7")))
                    .withReplicas(1))
            .withExtendedLocation(new ExtendedLocation().withName(
                "/subscriptions/00000000-0000-0000-0000-000000000000/resourceGroups/rg1/providers/Microsoft.ExtendedLocation/customLocations/my-custom-location")
                .withType(ExtendedLocationType.CUSTOM_LOCATION))
            .create();
    }

    /*
     * x-ms-original-file: 2026-12-01-preview/ModelDeployments_CreateOrUpdate_AzureML.json
     */
    /**
     * Sample code: Deploy an inline custom AzureML model.
     * 
     * @param manager Entry point to FoundryLocalManager.
     */
    public static void
        deployAnInlineCustomAzureMLModel(com.azure.resourcemanager.foundrylocal.FoundryLocalManager manager) {
        manager.modelDeployments()
            .define("custom-model")
            .withRegion("eastus2")
            .withExistingModelsService("rg1", "edge")
            .withProperties(new ModelDeploymentProperties()
                .withModel(new CustomModel().withTask("chat-completion")
                    .withSource(new AzureMlCustomModelSource().withRegistry("private-registry")
                        .withModel("my-model")
                        .withTag("latest")))
                .withCompute(ComputeType.CPU)
                .withWorkloadType(WorkloadType.GENERATIVE)
                .withRuntime(RuntimeType.ONNX_GENAI)
                .withReplicas(1))
            .withExtendedLocation(new ExtendedLocation().withName(
                "/subscriptions/00000000-0000-0000-0000-000000000000/resourceGroups/rg1/providers/Microsoft.ExtendedLocation/customLocations/my-custom-location")
                .withType(ExtendedLocationType.CUSTOM_LOCATION))
            .create();
    }

    /*
     * x-ms-original-file: 2026-12-01-preview/ModelDeployments_CreateOrUpdate_Maas.json
     */
    /**
     * Sample code: Deploy a Models-as-a-Service model.
     * 
     * @param manager Entry point to FoundryLocalManager.
     */
    public static void
        deployAModelsAsAServiceModel(com.azure.resourcemanager.foundrylocal.FoundryLocalManager manager) {
        manager.modelDeployments()
            .define("maas-model")
            .withRegion("eastus2")
            .withExistingModelsService("rg1", "edge")
            .withProperties(new ModelDeploymentProperties()
                .withModel(new MaasModel().withFormat(MaasFormat.OPEN_AI)
                    .withModelName("gpt-4o")
                    .withModelVersion("2024-08-06")
                    .withBackendRef("configured-backend")
                    .withMaasDeploymentName("gpt-4o-edge")
                    .withSku(new MaasSku().withName("ProvisionedManaged").withCapacity(100)))
                .withWorkloadType(WorkloadType.GENERATIVE)
                .withReplicas(1))
            .withExtendedLocation(new ExtendedLocation().withName(
                "/subscriptions/00000000-0000-0000-0000-000000000000/resourceGroups/rg1/providers/Microsoft.ExtendedLocation/customLocations/my-custom-location")
                .withType(ExtendedLocationType.CUSTOM_LOCATION))
            .create();
    }

    /*
     * x-ms-original-file: 2026-12-01-preview/ModelDeployments_CreateOrUpdate.json
     */
    /**
     * Sample code: Create or update a ModelDeployment.
     * 
     * @param manager Entry point to FoundryLocalManager.
     */
    public static void
        createOrUpdateAModelDeployment(com.azure.resourcemanager.foundrylocal.FoundryLocalManager manager) {
        manager.modelDeployments()
            .define("phi-4-deployment")
            .withRegion("eastus2")
            .withExistingModelsService("rg1", "edge")
            .withProperties(
                new ModelDeploymentProperties()
                    .withModel(new CatalogModel().withAssetId("azureml://registries/azureml/models/phi-4/versions/1"))
                    .withWorkloadType(WorkloadType.GENERATIVE)
                    .withReplicas(1)
                    .withResources(new ResourceRequirements()
                        .withRequests(new ResourceRequests().withCpu("100m").withMemory("256Mi"))
                        .withLimits(new ResourceLimits().withCpu("1000m").withMemory("1Gi").withGpu(1))))
            .withExtendedLocation(new ExtendedLocation().withName(
                "/subscriptions/00000000-0000-0000-0000-000000000000/resourceGroups/rg1/providers/Microsoft.ExtendedLocation/customLocations/my-custom-location")
                .withType(ExtendedLocationType.CUSTOM_LOCATION))
            .create();
    }
}
```

### ModelDeployments_Delete

```java
/**
 * Samples for ModelDeployments Delete.
 */
public final class ModelDeploymentsDeleteSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/ModelDeployments_Delete.json
     */
    /**
     * Sample code: Delete a ModelDeployment.
     * 
     * @param manager Entry point to FoundryLocalManager.
     */
    public static void deleteAModelDeployment(com.azure.resourcemanager.foundrylocal.FoundryLocalManager manager) {
        manager.modelDeployments().delete("rg1", "edge", "phi-4-deployment", com.azure.core.util.Context.NONE);
    }
}
```

### ModelDeployments_Get

```java
/**
 * Samples for ModelDeployments Get.
 */
public final class ModelDeploymentsGetSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/ModelDeployments_Get.json
     */
    /**
     * Sample code: Get a ModelDeployment.
     * 
     * @param manager Entry point to FoundryLocalManager.
     */
    public static void getAModelDeployment(com.azure.resourcemanager.foundrylocal.FoundryLocalManager manager) {
        manager.modelDeployments().getWithResponse("rg1", "edge", "phi-4-deployment", com.azure.core.util.Context.NONE);
    }
}
```

### ModelDeployments_ListByModelsService

```java
/**
 * Samples for ModelDeployments ListByModelsService.
 */
public final class ModelDeploymentsListByModelsServiceSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/ModelDeployments_ListByModelsService.json
     */
    /**
     * Sample code: List ModelDeployments by ModelsService.
     * 
     * @param manager Entry point to FoundryLocalManager.
     */
    public static void
        listModelDeploymentsByModelsService(com.azure.resourcemanager.foundrylocal.FoundryLocalManager manager) {
        manager.modelDeployments().listByModelsService("rg1", "edge", com.azure.core.util.Context.NONE);
    }
}
```

### ModelDeployments_Update

```java
import com.azure.resourcemanager.foundrylocal.models.ModelDeployment;
import com.azure.resourcemanager.foundrylocal.models.ModelDeploymentUpdateProperties;
import java.util.HashMap;
import java.util.Map;

/**
 * Samples for ModelDeployments Update.
 */
public final class ModelDeploymentsUpdateSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/ModelDeployments_Update.json
     */
    /**
     * Sample code: Update a ModelDeployment.
     * 
     * @param manager Entry point to FoundryLocalManager.
     */
    public static void updateAModelDeployment(com.azure.resourcemanager.foundrylocal.FoundryLocalManager manager) {
        ModelDeployment resource = manager.modelDeployments()
            .getWithResponse("rg1", "edge", "phi-4-deployment", com.azure.core.util.Context.NONE)
            .getValue();
        resource.update()
            .withTags(mapOf("environment", "production"))
            .withProperties(new ModelDeploymentUpdateProperties().withReplicas(3))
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

### ModelsServices_CreateOrUpdate

```java
import com.azure.resourcemanager.foundrylocal.models.ExtendedLocation;
import com.azure.resourcemanager.foundrylocal.models.ExtendedLocationType;
import com.azure.resourcemanager.foundrylocal.models.ModelsServiceProperties;
import java.util.HashMap;
import java.util.Map;

/**
 * Samples for ModelsServices CreateOrUpdate.
 */
public final class ModelsServicesCreateOrUpdateSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/ModelsServices_CreateOrUpdate.json
     */
    /**
     * Sample code: Create or update a ModelsService.
     * 
     * @param manager Entry point to FoundryLocalManager.
     */
    public static void
        createOrUpdateAModelsService(com.azure.resourcemanager.foundrylocal.FoundryLocalManager manager) {
        manager.modelsServices()
            .define("edge")
            .withRegion("eastus2")
            .withExistingResourceGroup("rg1")
            .withExtendedLocation(new ExtendedLocation().withName(
                "/subscriptions/00000000-0000-0000-0000-000000000000/resourceGroups/rg1/providers/Microsoft.ExtendedLocation/customLocations/my-custom-location")
                .withType(ExtendedLocationType.CUSTOM_LOCATION))
            .withTags(mapOf("environment", "test"))
            .withProperties(new ModelsServiceProperties().withDisplayName("Edge models"))
            .create();
    }

    /*
     * x-ms-original-file: 2026-12-01-preview/ModelsServices_CreateOrUpdate_Minimal.json
     */
    /**
     * Sample code: Create a ModelsService with only the required properties.
     * 
     * @param manager Entry point to FoundryLocalManager.
     */
    public static void createAModelsServiceWithOnlyTheRequiredProperties(
        com.azure.resourcemanager.foundrylocal.FoundryLocalManager manager) {
        manager.modelsServices()
            .define("edge")
            .withRegion("eastus2")
            .withExistingResourceGroup("rg1")
            .withExtendedLocation(new ExtendedLocation().withName(
                "/subscriptions/00000000-0000-0000-0000-000000000000/resourceGroups/rg1/providers/Microsoft.ExtendedLocation/customLocations/my-custom-location")
                .withType(ExtendedLocationType.CUSTOM_LOCATION))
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

### ModelsServices_Delete

```java
/**
 * Samples for ModelsServices Delete.
 */
public final class ModelsServicesDeleteSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/ModelsServices_Delete.json
     */
    /**
     * Sample code: Delete a ModelsService and its ARM-managed deployments.
     * 
     * @param manager Entry point to FoundryLocalManager.
     */
    public static void deleteAModelsServiceAndItsARMManagedDeployments(
        com.azure.resourcemanager.foundrylocal.FoundryLocalManager manager) {
        manager.modelsServices().delete("rg1", "edge", com.azure.core.util.Context.NONE);
    }
}
```

### ModelsServices_GetByResourceGroup

```java
/**
 * Samples for ModelsServices GetByResourceGroup.
 */
public final class ModelsServicesGetByResourceGroupSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/ModelsServices_Get.json
     */
    /**
     * Sample code: Get a ModelsService.
     * 
     * @param manager Entry point to FoundryLocalManager.
     */
    public static void getAModelsService(com.azure.resourcemanager.foundrylocal.FoundryLocalManager manager) {
        manager.modelsServices().getByResourceGroupWithResponse("rg1", "edge", com.azure.core.util.Context.NONE);
    }
}
```

### ModelsServices_List

```java
/**
 * Samples for ModelsServices List.
 */
public final class ModelsServicesListSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/ModelsServices_ListBySubscription.json
     */
    /**
     * Sample code: List ModelsServices by subscription.
     * 
     * @param manager Entry point to FoundryLocalManager.
     */
    public static void
        listModelsServicesBySubscription(com.azure.resourcemanager.foundrylocal.FoundryLocalManager manager) {
        manager.modelsServices().list(com.azure.core.util.Context.NONE);
    }
}
```

### ModelsServices_ListByResourceGroup

```java
/**
 * Samples for ModelsServices ListByResourceGroup.
 */
public final class ModelsServicesListByResourceGroupSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/ModelsServices_ListByResourceGroup.json
     */
    /**
     * Sample code: List ModelsServices by resource group.
     * 
     * @param manager Entry point to FoundryLocalManager.
     */
    public static void
        listModelsServicesByResourceGroup(com.azure.resourcemanager.foundrylocal.FoundryLocalManager manager) {
        manager.modelsServices().listByResourceGroup("rg1", com.azure.core.util.Context.NONE);
    }
}
```

### ModelsServices_Update

```java
import com.azure.resourcemanager.foundrylocal.models.ModelsService;
import com.azure.resourcemanager.foundrylocal.models.ModelsServiceUpdateProperties;
import java.util.HashMap;
import java.util.Map;

/**
 * Samples for ModelsServices Update.
 */
public final class ModelsServicesUpdateSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/ModelsServices_Update.json
     */
    /**
     * Sample code: Update a ModelsService display name.
     * 
     * @param manager Entry point to FoundryLocalManager.
     */
    public static void
        updateAModelsServiceDisplayName(com.azure.resourcemanager.foundrylocal.FoundryLocalManager manager) {
        ModelsService resource = manager.modelsServices()
            .getByResourceGroupWithResponse("rg1", "edge", com.azure.core.util.Context.NONE)
            .getValue();
        resource.update()
            .withProperties(new ModelsServiceUpdateProperties().withDisplayName("Production models"))
            .apply();
    }

    /*
     * x-ms-original-file: 2026-12-01-preview/ModelsServices_Update_Full.json
     */
    /**
     * Sample code: Update ModelsService tags and display name.
     * 
     * @param manager Entry point to FoundryLocalManager.
     */
    public static void
        updateModelsServiceTagsAndDisplayName(com.azure.resourcemanager.foundrylocal.FoundryLocalManager manager) {
        ModelsService resource = manager.modelsServices()
            .getByResourceGroupWithResponse("rg1", "edge", com.azure.core.util.Context.NONE)
            .getValue();
        resource.update()
            .withTags(mapOf("environment", "production"))
            .withProperties(new ModelsServiceUpdateProperties().withDisplayName("Production models"))
            .apply();
    }

    /*
     * x-ms-original-file: 2026-12-01-preview/ModelsServices_Update_Tags.json
     */
    /**
     * Sample code: Update ModelsService tags.
     * 
     * @param manager Entry point to FoundryLocalManager.
     */
    public static void updateModelsServiceTags(com.azure.resourcemanager.foundrylocal.FoundryLocalManager manager) {
        ModelsService resource = manager.modelsServices()
            .getByResourceGroupWithResponse("rg1", "edge", com.azure.core.util.Context.NONE)
            .getValue();
        resource.update().withTags(mapOf("environment", "production")).apply();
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
     * x-ms-original-file: 2026-12-01-preview/Operations_List.json
     */
    /**
     * Sample code: List provider operations.
     * 
     * @param manager Entry point to FoundryLocalManager.
     */
    public static void listProviderOperations(com.azure.resourcemanager.foundrylocal.FoundryLocalManager manager) {
        manager.operations().list(com.azure.core.util.Context.NONE);
    }
}
```

