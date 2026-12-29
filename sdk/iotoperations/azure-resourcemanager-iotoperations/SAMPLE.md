# Code snippets and samples


## AioApplicationConfiguration

- [CreateOrUpdate](#aioapplicationconfiguration_createorupdate)
- [Delete](#aioapplicationconfiguration_delete)
- [Get](#aioapplicationconfiguration_get)
- [ListByAioApplicationDefinitionResource](#aioapplicationconfiguration_listbyaioapplicationdefinitionresource)

## AioApplicationConfigurationV1

- [CreateOrUpdate](#aioapplicationconfigurationv1_createorupdate)
- [Delete](#aioapplicationconfigurationv1_delete)
- [Get](#aioapplicationconfigurationv1_get)
- [ListByAioApplicationProfileResource](#aioapplicationconfigurationv1_listbyaioapplicationprofileresource)

## AioApplicationDefinition

- [CreateOrUpdate](#aioapplicationdefinition_createorupdate)
- [Delete](#aioapplicationdefinition_delete)
- [Get](#aioapplicationdefinition_get)
- [ListByInstanceResource](#aioapplicationdefinition_listbyinstanceresource)

## AioApplicationProfile

- [CreateOrUpdate](#aioapplicationprofile_createorupdate)
- [Delete](#aioapplicationprofile_delete)
- [Get](#aioapplicationprofile_get)
- [ListByInstanceResource](#aioapplicationprofile_listbyinstanceresource)

## AioConnectorApplicationConfiguration

- [CreateOrUpdate](#aioconnectorapplicationconfiguration_createorupdate)
- [Delete](#aioconnectorapplicationconfiguration_delete)
- [Get](#aioconnectorapplicationconfiguration_get)
- [ListByAioApplicationProfileResource](#aioconnectorapplicationconfiguration_listbyaioapplicationprofileresource)

## AioConnectorConfiguration

- [CreateOrUpdate](#aioconnectorconfiguration_createorupdate)
- [Delete](#aioconnectorconfiguration_delete)
- [Get](#aioconnectorconfiguration_get)
- [ListByAioApplicationDefinitionResource](#aioconnectorconfiguration_listbyaioapplicationdefinitionresource)

## AkriConnector

- [CreateOrUpdate](#akriconnector_createorupdate)
- [Delete](#akriconnector_delete)
- [Get](#akriconnector_get)
- [ListByTemplate](#akriconnector_listbytemplate)

## AkriConnectorTemplate

- [CreateOrUpdate](#akriconnectortemplate_createorupdate)
- [Delete](#akriconnectortemplate_delete)
- [Get](#akriconnectortemplate_get)
- [ListByInstanceResource](#akriconnectortemplate_listbyinstanceresource)

## AkriService

- [CreateOrUpdate](#akriservice_createorupdate)
- [Delete](#akriservice_delete)
- [Get](#akriservice_get)
- [ListByInstanceResource](#akriservice_listbyinstanceresource)

## Broker

- [CreateOrUpdate](#broker_createorupdate)
- [Delete](#broker_delete)
- [Get](#broker_get)
- [ListByResourceGroup](#broker_listbyresourcegroup)

## BrokerAuthentication

- [CreateOrUpdate](#brokerauthentication_createorupdate)
- [Delete](#brokerauthentication_delete)
- [Get](#brokerauthentication_get)
- [ListByResourceGroup](#brokerauthentication_listbyresourcegroup)

## BrokerAuthorization

- [CreateOrUpdate](#brokerauthorization_createorupdate)
- [Delete](#brokerauthorization_delete)
- [Get](#brokerauthorization_get)
- [ListByResourceGroup](#brokerauthorization_listbyresourcegroup)

## BrokerListener

- [CreateOrUpdate](#brokerlistener_createorupdate)
- [Delete](#brokerlistener_delete)
- [Get](#brokerlistener_get)
- [ListByResourceGroup](#brokerlistener_listbyresourcegroup)

## Dataflow

- [CreateOrUpdate](#dataflow_createorupdate)
- [Delete](#dataflow_delete)
- [Get](#dataflow_get)
- [ListByResourceGroup](#dataflow_listbyresourcegroup)

## DataflowEndpoint

- [CreateOrUpdate](#dataflowendpoint_createorupdate)
- [Delete](#dataflowendpoint_delete)
- [Get](#dataflowendpoint_get)
- [ListByResourceGroup](#dataflowendpoint_listbyresourcegroup)

## DataflowGraph

- [CreateOrUpdate](#dataflowgraph_createorupdate)
- [Delete](#dataflowgraph_delete)
- [Get](#dataflowgraph_get)
- [ListByDataflowProfile](#dataflowgraph_listbydataflowprofile)

## DataflowProfile

- [CreateOrUpdate](#dataflowprofile_createorupdate)
- [Delete](#dataflowprofile_delete)
- [Get](#dataflowprofile_get)
- [ListByResourceGroup](#dataflowprofile_listbyresourcegroup)

## EdgeRegistry

- [CreateOrUpdate](#edgeregistry_createorupdate)
- [Delete](#edgeregistry_delete)
- [Get](#edgeregistry_get)
- [ListByInstanceResource](#edgeregistry_listbyinstanceresource)

## Instance

- [CreateOrUpdate](#instance_createorupdate)
- [Delete](#instance_delete)
- [GetByResourceGroup](#instance_getbyresourcegroup)
- [List](#instance_list)
- [ListByResourceGroup](#instance_listbyresourcegroup)
- [Update](#instance_update)

## McpAuthorizationPolicy

- [CreateOrUpdate](#mcpauthorizationpolicy_createorupdate)
- [Delete](#mcpauthorizationpolicy_delete)
- [Get](#mcpauthorizationpolicy_get)
- [ListByInstanceResource](#mcpauthorizationpolicy_listbyinstanceresource)

## McpGateway

- [CreateOrUpdate](#mcpgateway_createorupdate)
- [Delete](#mcpgateway_delete)
- [Get](#mcpgateway_get)
- [ListByInstanceResource](#mcpgateway_listbyinstanceresource)

## McpServerConnection

- [CreateOrUpdate](#mcpserverconnection_createorupdate)
- [Delete](#mcpserverconnection_delete)
- [Get](#mcpserverconnection_get)
- [ListByInstanceResource](#mcpserverconnection_listbyinstanceresource)

## Operations

- [List](#operations_list)

## RegistryEndpoint

- [CreateOrUpdate](#registryendpoint_createorupdate)
- [Delete](#registryendpoint_delete)
- [Get](#registryendpoint_get)
- [ListByInstanceResource](#registryendpoint_listbyinstanceresource)
### AioApplicationConfiguration_CreateOrUpdate

```java
import com.azure.resourcemanager.iotoperations.models.AioApplicationConfigurationDiagnostics;
import com.azure.resourcemanager.iotoperations.models.AioApplicationConfigurationProperties;
import com.azure.resourcemanager.iotoperations.models.AioApplicationConfigurationResources;
import com.azure.resourcemanager.iotoperations.models.AioApplicationExposedService;
import com.azure.resourcemanager.iotoperations.models.AioApplicationExposedServicePort;
import com.azure.resourcemanager.iotoperations.models.AioApplicationExposedServiceProtocol;
import com.azure.resourcemanager.iotoperations.models.AioApplicationImageConfiguration;
import com.azure.resourcemanager.iotoperations.models.AioApplicationImageConfigurationSettings;
import com.azure.resourcemanager.iotoperations.models.AioApplicationIntegration;
import com.azure.resourcemanager.iotoperations.models.AioApplicationMqttBrokerAllAccess;
import com.azure.resourcemanager.iotoperations.models.AioApplicationResourceQuantities;
import com.azure.resourcemanager.iotoperations.models.AioApplicationStateStoreAllAccess;
import com.azure.resourcemanager.iotoperations.models.AkriConnectorsDiagnosticsLogs;
import com.azure.resourcemanager.iotoperations.models.AkriConnectorsImagePullPolicy;
import java.util.Arrays;

/**
 * Samples for AioApplicationConfiguration CreateOrUpdate.
 */
public final class AioApplicationConfigurationCreateOrUpdateSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/AioApplicationConfiguration_CreateOrUpdate_MinimumSet_Gen.json
     */
    /**
     * Sample code: AioApplicationConfiguration_CreateOrUpdate_MinimumSet.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void aioApplicationConfigurationCreateOrUpdateMinimumSet(
        com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.aioApplicationConfigurations()
            .define("edge-application-configuration-1")
            .withExistingAioApplicationDefinition("rgiotoperations", "aio-instance", "application-definition-1")
            .withProperties(new AioApplicationConfigurationProperties()
                .withRuntimeConfiguration(new AioApplicationImageConfiguration()
                    .withImageConfigurationSettings(new AioApplicationImageConfigurationSettings())))
            .create();
    }

    /*
     * x-ms-original-file: 2026-12-01-preview/AioApplicationConfiguration_CreateOrUpdate_MaximumSet_Gen.json
     */
    /**
     * Sample code: AioApplicationConfiguration_CreateOrUpdate.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void aioApplicationConfigurationCreateOrUpdate(
        com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.aioApplicationConfigurations()
            .define("edge-application-configuration-1")
            .withExistingAioApplicationDefinition("rgiotoperations", "aio-instance", "application-definition-1")
            .withProperties(new AioApplicationConfigurationProperties()
                .withDiagnostics(new AioApplicationConfigurationDiagnostics()
                    .withLogs(new AkriConnectorsDiagnosticsLogs().withLevel("info")))
                .withServices(Arrays.asList(new AioApplicationExposedService().withName("http")
                    .withPorts(Arrays.asList(new AioApplicationExposedServicePort().withName("http")
                        .withPort(8080)
                        .withProtocol(AioApplicationExposedServiceProtocol.HTTP)))))
                .withAioIntegration(
                    new AioApplicationIntegration().withMqttBroker(new AioApplicationMqttBrokerAllAccess())
                        .withStateStore(new AioApplicationStateStoreAllAccess()))
                .withRuntimeConfiguration(new AioApplicationImageConfiguration()
                    .withImageConfigurationSettings(new AioApplicationImageConfigurationSettings()
                        .withImagePullPolicy(AkriConnectorsImagePullPolicy.IF_NOT_PRESENT)
                        .withReplicas(1)
                        .withResources(new AioApplicationConfigurationResources()
                            .withLimits(new AioApplicationResourceQuantities().withCpu("1").withMemory("1Gi"))))))
            .create();
    }
}
```

### AioApplicationConfiguration_Delete

```java
/**
 * Samples for AioApplicationConfiguration Delete.
 */
public final class AioApplicationConfigurationDeleteSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/AioApplicationConfiguration_Delete_MaximumSet_Gen.json
     */
    /**
     * Sample code: AioApplicationConfiguration_Delete.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        aioApplicationConfigurationDelete(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.aioApplicationConfigurations()
            .delete("rgiotoperations", "aio-instance", "application-definition-1", "edge-application-configuration-1",
                com.azure.core.util.Context.NONE);
    }
}
```

### AioApplicationConfiguration_Get

```java
/**
 * Samples for AioApplicationConfiguration Get.
 */
public final class AioApplicationConfigurationGetSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/AioApplicationConfiguration_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: AioApplicationConfiguration_Get.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        aioApplicationConfigurationGet(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.aioApplicationConfigurations()
            .getWithResponse("rgiotoperations", "aio-instance", "application-definition-1",
                "edge-application-configuration-1", com.azure.core.util.Context.NONE);
    }
}
```

### AioApplicationConfiguration_ListByAioApplicationDefinitionResource

```java
/**
 * Samples for AioApplicationConfiguration ListByAioApplicationDefinitionResource.
 */
public final class AioApplicationConfigurationListByAioApplicationDefinitionResourceSamples {
    /*
     * x-ms-original-file:
     * 2026-12-01-preview/AioApplicationConfiguration_ListByAioApplicationDefinitionResource_MaximumSet_Gen.json
     */
    /**
     * Sample code: AioApplicationConfiguration_ListByAioApplicationDefinitionResource.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void aioApplicationConfigurationListByAioApplicationDefinitionResource(
        com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.aioApplicationConfigurations()
            .listByAioApplicationDefinitionResource("rgiotoperations", "aio-instance", "application-definition-1",
                com.azure.core.util.Context.NONE);
    }
}
```

### AioApplicationConfigurationV1_CreateOrUpdate

```java
import com.azure.resourcemanager.iotoperations.models.AioApplicationConfigurationDiagnostics;
import com.azure.resourcemanager.iotoperations.models.AioApplicationConfigurationProperties;
import com.azure.resourcemanager.iotoperations.models.AioApplicationExposedService;
import com.azure.resourcemanager.iotoperations.models.AioApplicationExposedServicePort;
import com.azure.resourcemanager.iotoperations.models.AioApplicationExposedServiceProtocol;
import com.azure.resourcemanager.iotoperations.models.AioApplicationImageConfiguration;
import com.azure.resourcemanager.iotoperations.models.AioApplicationImageConfigurationSettings;
import com.azure.resourcemanager.iotoperations.models.AioApplicationIntegration;
import com.azure.resourcemanager.iotoperations.models.AioApplicationMqttBrokerAllAccess;
import com.azure.resourcemanager.iotoperations.models.AioApplicationStateStoreAllAccess;
import com.azure.resourcemanager.iotoperations.models.AkriConnectorsDiagnosticsLogs;
import com.azure.resourcemanager.iotoperations.models.AkriConnectorsImagePullPolicy;
import java.util.Arrays;

/**
 * Samples for AioApplicationConfigurationV1 CreateOrUpdate.
 */
public final class AioApplicationConfigurationV1CreateOrUpdateSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/V1_AioApplicationConfiguration_CreateOrUpdate_MaximumSet_Gen.json
     */
    /**
     * Sample code: AioApplicationConfigurationV1_CreateOrUpdate.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void aioApplicationConfigurationV1CreateOrUpdate(
        com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.aioApplicationConfigurationV1s()
            .define("edge-application-configuration-1")
            .withExistingAkriApplicationProfile("rgiotoperations", "aio-instance", "application-profile-1")
            .withProperties(new AioApplicationConfigurationProperties()
                .withDiagnostics(new AioApplicationConfigurationDiagnostics()
                    .withLogs(new AkriConnectorsDiagnosticsLogs().withLevel("info")))
                .withServices(Arrays.asList(new AioApplicationExposedService().withName("http")
                    .withPorts(Arrays.asList(new AioApplicationExposedServicePort().withName("http")
                        .withPort(8080)
                        .withProtocol(AioApplicationExposedServiceProtocol.HTTP)))))
                .withAioIntegration(
                    new AioApplicationIntegration().withMqttBroker(new AioApplicationMqttBrokerAllAccess())
                        .withStateStore(new AioApplicationStateStoreAllAccess()))
                .withRuntimeConfiguration(new AioApplicationImageConfiguration()
                    .withImageConfigurationSettings(new AioApplicationImageConfigurationSettings()
                        .withImagePullPolicy(AkriConnectorsImagePullPolicy.IF_NOT_PRESENT)
                        .withReplicas(1))))
            .create();
    }

    /*
     * x-ms-original-file: 2026-12-01-preview/V1_AioApplicationConfiguration_CreateOrUpdate_MinimumSet_Gen.json
     */
    /**
     * Sample code: AioApplicationConfigurationV1_CreateOrUpdate_MinimumSet.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void aioApplicationConfigurationV1CreateOrUpdateMinimumSet(
        com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.aioApplicationConfigurationV1s()
            .define("edge-application-configuration-1")
            .withExistingAkriApplicationProfile("rgiotoperations", "aio-instance", "application-profile-1")
            .withProperties(new AioApplicationConfigurationProperties()
                .withRuntimeConfiguration(new AioApplicationImageConfiguration()
                    .withImageConfigurationSettings(new AioApplicationImageConfigurationSettings())))
            .create();
    }
}
```

### AioApplicationConfigurationV1_Delete

```java
/**
 * Samples for AioApplicationConfigurationV1 Delete.
 */
public final class AioApplicationConfigurationV1DeleteSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/V1_AioApplicationConfiguration_Delete_MaximumSet_Gen.json
     */
    /**
     * Sample code: AioApplicationConfigurationV1_Delete.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        aioApplicationConfigurationV1Delete(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.aioApplicationConfigurationV1s()
            .delete("rgiotoperations", "aio-instance", "application-profile-1", "edge-application-configuration-1",
                com.azure.core.util.Context.NONE);
    }
}
```

### AioApplicationConfigurationV1_Get

```java
/**
 * Samples for AioApplicationConfigurationV1 Get.
 */
public final class AioApplicationConfigurationV1GetSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/V1_AioApplicationConfiguration_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: AioApplicationConfigurationV1_Get.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        aioApplicationConfigurationV1Get(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.aioApplicationConfigurationV1s()
            .getWithResponse("rgiotoperations", "aio-instance", "application-profile-1",
                "edge-application-configuration-1", com.azure.core.util.Context.NONE);
    }
}
```

### AioApplicationConfigurationV1_ListByAioApplicationProfileResource

```java
/**
 * Samples for AioApplicationConfigurationV1 ListByAioApplicationProfileResource.
 */
public final class AioApplicationConfigurationV1ListByAioApplicationProfileResourceSamples {
    /*
     * x-ms-original-file:
     * 2026-12-01-preview/V1_AioApplicationConfiguration_ListByAioApplicationProfileResource_MaximumSet_Gen.json
     */
    /**
     * Sample code: AioApplicationConfigurationV1_ListByAioApplicationProfileResource.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void aioApplicationConfigurationV1ListByAioApplicationProfileResource(
        com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.aioApplicationConfigurationV1s()
            .listByAioApplicationProfileResource("rgiotoperations", "aio-instance", "application-profile-1",
                com.azure.core.util.Context.NONE);
    }
}
```

### AioApplicationDefinition_CreateOrUpdate

```java
import com.azure.resourcemanager.iotoperations.models.AioApplicationDefinitionImage;
import com.azure.resourcemanager.iotoperations.models.AioApplicationDefinitionMetadata;
import com.azure.resourcemanager.iotoperations.models.AioApplicationDefinitionProperties;
import com.azure.resourcemanager.iotoperations.models.AioApplicationDefinitionResources;
import com.azure.resourcemanager.iotoperations.models.AioApplicationResourceQuantities;
import com.azure.resourcemanager.iotoperations.models.AioApplicationSource;
import com.azure.resourcemanager.iotoperations.models.AioApplicationType;
import com.azure.resourcemanager.iotoperations.models.AkriConnectorsContainerRegistry;
import com.azure.resourcemanager.iotoperations.models.AkriConnectorsContainerRegistrySettings;
import com.azure.resourcemanager.iotoperations.models.AkriConnectorsImagePullSecret;
import com.azure.resourcemanager.iotoperations.models.AkriConnectorsTag;
import com.azure.resourcemanager.iotoperations.models.ExtendedLocation;
import com.azure.resourcemanager.iotoperations.models.ExtendedLocationType;
import java.util.Arrays;

/**
 * Samples for AioApplicationDefinition CreateOrUpdate.
 */
public final class AioApplicationDefinitionCreateOrUpdateSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/AioApplicationDefinition_CreateOrUpdate_MaximumSet_Gen.json
     */
    /**
     * Sample code: AioApplicationDefinition_CreateOrUpdate.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        aioApplicationDefinitionCreateOrUpdate(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.aioApplicationDefinitions()
            .define("application-definition-1")
            .withExistingInstance("rgiotoperations", "aio-instance")
            .withProperties(new AioApplicationDefinitionProperties()
                .withAioMetadata(
                    new AioApplicationDefinitionMetadata().withAioMinVersion("1.2.0").withAioMaxVersion("1.4.0"))
                .withApplicationMetadataRef("akri-connectors/rest-metadata:0.5.0")
                .withImageDetails(new AioApplicationDefinitionImage().withImageName("akri-connectors/rest")
                    .withRegistrySettings(new AkriConnectorsContainerRegistry().withContainerRegistrySettings(
                        new AkriConnectorsContainerRegistrySettings().withRegistry("akribuilds.azurecr.io")
                            .withImagePullSecrets(Arrays
                                .asList(new AkriConnectorsImagePullSecret().withSecretRef("fakeTokenPlaceholder")))))
                    .withTagDigestSettings(new AkriConnectorsTag().withTag("0.5.0-20250825.4")))
                .withApplicationSource(AioApplicationSource.MARKETPLACE)
                .withApplicationType(AioApplicationType.CONNECTOR)
                .withResources(new AioApplicationDefinitionResources()
                    .withRequests(new AioApplicationResourceQuantities().withCpu("250m").withMemory("512Mi"))))
            .withExtendedLocation(new ExtendedLocation().withName(
                "/subscriptions/F8C729F9-DF9C-4743-848F-96EE433D8E53/resourceGroups/rgiotoperations/providers/Microsoft.ExtendedLocation/customLocations/aio-cluster")
                .withType(ExtendedLocationType.CUSTOM_LOCATION))
            .create();
    }

    /*
     * x-ms-original-file: 2026-12-01-preview/AioApplicationDefinition_CreateOrUpdate_MinimumSet_Gen.json
     */
    /**
     * Sample code: AioApplicationDefinition_CreateOrUpdate_MinimumSet.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void aioApplicationDefinitionCreateOrUpdateMinimumSet(
        com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.aioApplicationDefinitions()
            .define("application-definition-1")
            .withExistingInstance("rgiotoperations", "aio-instance")
            .withProperties(new AioApplicationDefinitionProperties()
                .withApplicationMetadataRef("applications/temperature-monitor:1.0.0")
                .withImageDetails(new AioApplicationDefinitionImage().withImageName("applications/temperature-monitor"))
                .withApplicationSource(AioApplicationSource.USER_DEFINED)
                .withApplicationType(AioApplicationType.AIO_APPLICATION))
            .create();
    }
}
```

### AioApplicationDefinition_Delete

```java
/**
 * Samples for AioApplicationDefinition Delete.
 */
public final class AioApplicationDefinitionDeleteSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/AioApplicationDefinition_Delete_MaximumSet_Gen.json
     */
    /**
     * Sample code: AioApplicationDefinition_Delete.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        aioApplicationDefinitionDelete(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.aioApplicationDefinitions()
            .delete("rgiotoperations", "aio-instance", "application-definition-1", com.azure.core.util.Context.NONE);
    }
}
```

### AioApplicationDefinition_Get

```java
/**
 * Samples for AioApplicationDefinition Get.
 */
public final class AioApplicationDefinitionGetSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/AioApplicationDefinition_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: AioApplicationDefinition_Get.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        aioApplicationDefinitionGet(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.aioApplicationDefinitions()
            .getWithResponse("rgiotoperations", "aio-instance", "application-definition-1",
                com.azure.core.util.Context.NONE);
    }
}
```

### AioApplicationDefinition_ListByInstanceResource

```java
/**
 * Samples for AioApplicationDefinition ListByInstanceResource.
 */
public final class AioApplicationDefinitionListByInstanceResourceSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/AioApplicationDefinition_ListByInstanceResource_MaximumSet_Gen.json
     */
    /**
     * Sample code: AioApplicationDefinition_ListByInstanceResource.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void aioApplicationDefinitionListByInstanceResource(
        com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.aioApplicationDefinitions()
            .listByInstanceResource("rgiotoperations", "aio-instance", com.azure.core.util.Context.NONE);
    }
}
```

### AioApplicationProfile_CreateOrUpdate

```java
import com.azure.resourcemanager.iotoperations.models.AioApplicationDefinitionImage;
import com.azure.resourcemanager.iotoperations.models.AioApplicationDefinitionMetadata;
import com.azure.resourcemanager.iotoperations.models.AioApplicationDefinitionProperties;
import com.azure.resourcemanager.iotoperations.models.AioApplicationDefinitionResources;
import com.azure.resourcemanager.iotoperations.models.AioApplicationResourceQuantities;
import com.azure.resourcemanager.iotoperations.models.AioApplicationSource;
import com.azure.resourcemanager.iotoperations.models.AioApplicationType;
import com.azure.resourcemanager.iotoperations.models.AkriConnectorsContainerRegistry;
import com.azure.resourcemanager.iotoperations.models.AkriConnectorsContainerRegistrySettings;
import com.azure.resourcemanager.iotoperations.models.AkriConnectorsImagePullSecret;
import com.azure.resourcemanager.iotoperations.models.AkriConnectorsTag;
import com.azure.resourcemanager.iotoperations.models.ExtendedLocation;
import com.azure.resourcemanager.iotoperations.models.ExtendedLocationType;
import java.util.Arrays;

/**
 * Samples for AioApplicationProfile CreateOrUpdate.
 */
public final class AioApplicationProfileCreateOrUpdateSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/V1_AioApplicationProfile_CreateOrUpdate_MaximumSet_Gen.json
     */
    /**
     * Sample code: AioApplicationProfile_CreateOrUpdate.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        aioApplicationProfileCreateOrUpdate(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.aioApplicationProfiles()
            .define("application-profile-1")
            .withExistingInstance("rgiotoperations", "aio-instance")
            .withProperties(new AioApplicationDefinitionProperties()
                .withAioMetadata(
                    new AioApplicationDefinitionMetadata().withAioMinVersion("1.2.0").withAioMaxVersion("1.4.0"))
                .withApplicationMetadataRef("akri-connectors/rest-metadata:0.5.0")
                .withImageDetails(new AioApplicationDefinitionImage().withImageName("akri-connectors/rest")
                    .withRegistrySettings(new AkriConnectorsContainerRegistry().withContainerRegistrySettings(
                        new AkriConnectorsContainerRegistrySettings().withRegistry("akribuilds.azurecr.io")
                            .withImagePullSecrets(Arrays
                                .asList(new AkriConnectorsImagePullSecret().withSecretRef("fakeTokenPlaceholder")))))
                    .withTagDigestSettings(new AkriConnectorsTag().withTag("0.5.0-20250825.4")))
                .withApplicationSource(AioApplicationSource.USER_DEFINED)
                .withApplicationType(AioApplicationType.AIO_APPLICATION)
                .withResources(new AioApplicationDefinitionResources()
                    .withRequests(new AioApplicationResourceQuantities().withCpu("250m").withMemory("512Mi"))))
            .withExtendedLocation(new ExtendedLocation().withName(
                "/subscriptions/F8C729F9-DF9C-4743-848F-96EE433D8E53/resourceGroups/rgiotoperations/providers/Microsoft.ExtendedLocation/customLocations/aio-cluster")
                .withType(ExtendedLocationType.CUSTOM_LOCATION))
            .create();
    }

    /*
     * x-ms-original-file: 2026-12-01-preview/V1_AioApplicationProfile_CreateOrUpdate_MinimumSet_Gen.json
     */
    /**
     * Sample code: AioApplicationProfile_CreateOrUpdate_MinimumSet.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void aioApplicationProfileCreateOrUpdateMinimumSet(
        com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.aioApplicationProfiles()
            .define("application-profile-1")
            .withExistingInstance("rgiotoperations", "aio-instance")
            .withProperties(new AioApplicationDefinitionProperties()
                .withApplicationMetadataRef("applications/temperature-monitor:1.0.0")
                .withImageDetails(new AioApplicationDefinitionImage().withImageName("applications/temperature-monitor"))
                .withApplicationSource(AioApplicationSource.USER_DEFINED)
                .withApplicationType(AioApplicationType.AIO_APPLICATION))
            .create();
    }
}
```

### AioApplicationProfile_Delete

```java
/**
 * Samples for AioApplicationProfile Delete.
 */
public final class AioApplicationProfileDeleteSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/V1_AioApplicationProfile_Delete_MaximumSet_Gen.json
     */
    /**
     * Sample code: AioApplicationProfile_Delete.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        aioApplicationProfileDelete(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.aioApplicationProfiles()
            .delete("rgiotoperations", "aio-instance", "application-profile-1", com.azure.core.util.Context.NONE);
    }
}
```

### AioApplicationProfile_Get

```java
/**
 * Samples for AioApplicationProfile Get.
 */
public final class AioApplicationProfileGetSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/V1_AioApplicationProfile_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: AioApplicationProfile_Get.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void aioApplicationProfileGet(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.aioApplicationProfiles()
            .getWithResponse("rgiotoperations", "aio-instance", "application-profile-1",
                com.azure.core.util.Context.NONE);
    }
}
```

### AioApplicationProfile_ListByInstanceResource

```java
/**
 * Samples for AioApplicationProfile ListByInstanceResource.
 */
public final class AioApplicationProfileListByInstanceResourceSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/V1_AioApplicationProfile_ListByInstanceResource_MaximumSet_Gen.json
     */
    /**
     * Sample code: AioApplicationProfile_ListByInstanceResource.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void aioApplicationProfileListByInstanceResource(
        com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.aioApplicationProfiles()
            .listByInstanceResource("rgiotoperations", "aio-instance", com.azure.core.util.Context.NONE);
    }
}
```

### AioConnectorApplicationConfiguration_CreateOrUpdate

```java
import com.azure.core.util.BinaryData;
import com.azure.resourcemanager.iotoperations.models.AioApplicationConfigurationDiagnostics;
import com.azure.resourcemanager.iotoperations.models.AioApplicationExposedService;
import com.azure.resourcemanager.iotoperations.models.AioApplicationExposedServicePort;
import com.azure.resourcemanager.iotoperations.models.AioApplicationExposedServiceProtocol;
import com.azure.resourcemanager.iotoperations.models.AioApplicationImageConfiguration;
import com.azure.resourcemanager.iotoperations.models.AioApplicationImageConfigurationSettings;
import com.azure.resourcemanager.iotoperations.models.AioApplicationIntegration;
import com.azure.resourcemanager.iotoperations.models.AioApplicationMqttBrokerAllAccess;
import com.azure.resourcemanager.iotoperations.models.AioApplicationPersistentVolumeClaim;
import com.azure.resourcemanager.iotoperations.models.AioApplicationStateStoreAllAccess;
import com.azure.resourcemanager.iotoperations.models.AioApplicationTrustList;
import com.azure.resourcemanager.iotoperations.models.AioConnectorApplicationBucketizedAllocation;
import com.azure.resourcemanager.iotoperations.models.AioConnectorApplicationConfigurationProperties;
import com.azure.resourcemanager.iotoperations.models.AioConnectorApplicationDeviceConfiguration;
import com.azure.resourcemanager.iotoperations.models.AioConnectorApplicationDeviceInboundEndpointType;
import com.azure.resourcemanager.iotoperations.models.AkriConnectorTemplateExecAction;
import com.azure.resourcemanager.iotoperations.models.AkriConnectorTemplateReadinessProbe;
import com.azure.resourcemanager.iotoperations.models.AkriConnectorsDiagnosticsLogs;
import com.azure.resourcemanager.iotoperations.models.AkriConnectorsImagePullPolicy;
import com.azure.resourcemanager.iotoperations.models.AkriConnectorsSecret;
import com.azure.resourcemanager.iotoperations.models.ServiceType;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * Samples for AioConnectorApplicationConfiguration CreateOrUpdate.
 */
public final class AioConnectorApplicationConfigurationCreateOrUpdateSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/V1_AioConnectorApplicationConfiguration_CreateOrUpdate_MinimumSet_Gen.json
     */
    /**
     * Sample code: AioConnectorApplicationConfiguration_CreateOrUpdate_MinimumSet.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void aioConnectorApplicationConfigurationCreateOrUpdateMinimumSet(
        com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.aioConnectorApplicationConfigurations()
            .define("connector-application-configuration-1")
            .withExistingAkriApplicationProfile("rgiotoperations", "aio-instance", "application-profile-1")
            .withProperties(new AioConnectorApplicationConfigurationProperties()
                .withRuntimeConfiguration(new AioApplicationImageConfiguration()
                    .withImageConfigurationSettings(new AioApplicationImageConfigurationSettings()))
                .withDeviceConfiguration(new AioConnectorApplicationDeviceConfiguration()
                    .withAllocation(new AioConnectorApplicationBucketizedAllocation())
                    .withDeviceInboundEndpointTypes(Arrays.asList(
                        new AioConnectorApplicationDeviceInboundEndpointType().withEndpointType("Microsoft.Rest")))))
            .create();
    }

    /*
     * x-ms-original-file: 2026-12-01-preview/V1_AioConnectorApplicationConfiguration_CreateOrUpdate_MaximumSet_Gen.json
     */
    /**
     * Sample code: AioConnectorApplicationConfiguration_CreateOrUpdate.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void aioConnectorApplicationConfigurationCreateOrUpdate(
        com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.aioConnectorApplicationConfigurations()
            .define("connector-application-configuration-1")
            .withExistingAkriApplicationProfile("rgiotoperations", "aio-instance", "application-profile-1")
            .withProperties(new AioConnectorApplicationConfigurationProperties()
                .withConfiguration(
                    mapOf("configKey1", BinaryData.fromBytes("configValue1".getBytes(StandardCharsets.UTF_8)),
                        "retryCount", BinaryData.fromBytes("3".getBytes(StandardCharsets.UTF_8)), "features",
                        BinaryData.fromBytes("{telemetryEnabled=true}".getBytes(StandardCharsets.UTF_8))))
                .withDiagnostics(new AioApplicationConfigurationDiagnostics()
                    .withLogs(new AkriConnectorsDiagnosticsLogs().withLevel("info")))
                .withServices(Arrays.asList(new AioApplicationExposedService().withName("http")
                    .withServiceType(ServiceType.CLUSTER_IP)
                    .withPorts(Arrays.asList(new AioApplicationExposedServicePort().withName("http")
                        .withPort(8080)
                        .withProtocol(AioApplicationExposedServiceProtocol.HTTP)))))
                .withAioIntegration(
                    new AioApplicationIntegration().withMqttBroker(new AioApplicationMqttBrokerAllAccess())
                        .withStateStore(new AioApplicationStateStoreAllAccess()))
                .withRuntimeConfiguration(new AioApplicationImageConfiguration()
                    .withImageConfigurationSettings(new AioApplicationImageConfigurationSettings()
                        .withImagePullPolicy(AkriConnectorsImagePullPolicy.IF_NOT_PRESENT)
                        .withPersistentVolumeClaims(
                            Arrays.asList(new AioApplicationPersistentVolumeClaim().withClaimName("akri-pvc-data")
                                .withMountPath("/var/akri/data")))
                        .withReadinessProbe(new AkriConnectorTemplateReadinessProbe().withExec(
                            new AkriConnectorTemplateExecAction().withCommand(Arrays.asList("cat", "/tmp/ready"))))
                        .withReplicas(1)
                        .withSecrets(Arrays.asList(new AkriConnectorsSecret().withSecretKey("fakeTokenPlaceholder")
                            .withSecretAlias("fakeTokenPlaceholder")
                            .withSecretRef("fakeTokenPlaceholder")))
                        .withTrustSettings(
                            new AioApplicationTrustList().withTrustListSecretRef("fakeTokenPlaceholder"))))
                .withDeviceConfiguration(new AioConnectorApplicationDeviceConfiguration()
                    .withAllocation(new AioConnectorApplicationBucketizedAllocation().withBucketSize(10))
                    .withDeviceInboundEndpointTypes(Arrays.asList(new AioConnectorApplicationDeviceInboundEndpointType()
                        .withDisplayName("Microsoft REST connector")
                        .withEndpointType("Microsoft.Rest")
                        .withVersion("0.0.1")))))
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

### AioConnectorApplicationConfiguration_Delete

```java
/**
 * Samples for AioConnectorApplicationConfiguration Delete.
 */
public final class AioConnectorApplicationConfigurationDeleteSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/V1_AioConnectorApplicationConfiguration_Delete_MaximumSet_Gen.json
     */
    /**
     * Sample code: AioConnectorApplicationConfiguration_Delete.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void aioConnectorApplicationConfigurationDelete(
        com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.aioConnectorApplicationConfigurations()
            .delete("rgiotoperations", "aio-instance", "application-profile-1", "connector-application-configuration-1",
                com.azure.core.util.Context.NONE);
    }
}
```

### AioConnectorApplicationConfiguration_Get

```java
/**
 * Samples for AioConnectorApplicationConfiguration Get.
 */
public final class AioConnectorApplicationConfigurationGetSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/V1_AioConnectorApplicationConfiguration_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: AioConnectorApplicationConfiguration_Get.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        aioConnectorApplicationConfigurationGet(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.aioConnectorApplicationConfigurations()
            .getWithResponse("rgiotoperations", "aio-instance", "application-profile-1",
                "connector-application-configuration-1", com.azure.core.util.Context.NONE);
    }
}
```

### AioConnectorApplicationConfiguration_ListByAioApplicationProfileResource

```java
/**
 * Samples for AioConnectorApplicationConfiguration ListByAioApplicationProfileResource.
 */
public final class AioConnectorApplicationConfigurationListByAioApplicationProfileResourceSamples {
    /*
     * x-ms-original-file:
     * 2026-12-01-preview/V1_AioConnectorApplicationConfiguration_ListByAioApplicationProfileResource_MaximumSet_Gen.
     * json
     */
    /**
     * Sample code: AioConnectorApplicationConfiguration_ListByAioApplicationProfileResource.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void aioConnectorApplicationConfigurationListByAioApplicationProfileResource(
        com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.aioConnectorApplicationConfigurations()
            .listByAioApplicationProfileResource("rgiotoperations", "aio-instance", "application-profile-1",
                com.azure.core.util.Context.NONE);
    }
}
```

### AioConnectorConfiguration_CreateOrUpdate

```java
import com.azure.core.util.BinaryData;
import com.azure.resourcemanager.iotoperations.models.AioApplicationConfigurationDiagnostics;
import com.azure.resourcemanager.iotoperations.models.AioApplicationExposedService;
import com.azure.resourcemanager.iotoperations.models.AioApplicationExposedServicePort;
import com.azure.resourcemanager.iotoperations.models.AioApplicationExposedServiceProtocol;
import com.azure.resourcemanager.iotoperations.models.AioApplicationImageConfiguration;
import com.azure.resourcemanager.iotoperations.models.AioApplicationImageConfigurationSettings;
import com.azure.resourcemanager.iotoperations.models.AioApplicationIntegration;
import com.azure.resourcemanager.iotoperations.models.AioApplicationMqttBrokerAllAccess;
import com.azure.resourcemanager.iotoperations.models.AioApplicationPersistentVolumeClaim;
import com.azure.resourcemanager.iotoperations.models.AioApplicationStateStoreAllAccess;
import com.azure.resourcemanager.iotoperations.models.AioApplicationTrustList;
import com.azure.resourcemanager.iotoperations.models.AioConnectorApplicationBucketizedAllocation;
import com.azure.resourcemanager.iotoperations.models.AioConnectorApplicationDeviceConfiguration;
import com.azure.resourcemanager.iotoperations.models.AioConnectorApplicationDeviceInboundEndpointType;
import com.azure.resourcemanager.iotoperations.models.AioConnectorConfigurationProperties;
import com.azure.resourcemanager.iotoperations.models.AkriConnectorTemplateExecAction;
import com.azure.resourcemanager.iotoperations.models.AkriConnectorTemplateReadinessProbe;
import com.azure.resourcemanager.iotoperations.models.AkriConnectorsDiagnosticsLogs;
import com.azure.resourcemanager.iotoperations.models.AkriConnectorsImagePullPolicy;
import com.azure.resourcemanager.iotoperations.models.AkriConnectorsSecret;
import com.azure.resourcemanager.iotoperations.models.ServiceType;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * Samples for AioConnectorConfiguration CreateOrUpdate.
 */
public final class AioConnectorConfigurationCreateOrUpdateSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/AioConnectorConfiguration_CreateOrUpdate_MinimumSet_Gen.json
     */
    /**
     * Sample code: AioConnectorConfiguration_CreateOrUpdate_MinimumSet.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void aioConnectorConfigurationCreateOrUpdateMinimumSet(
        com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.aioConnectorConfigurations()
            .define("connector-application-configuration-1")
            .withExistingAioApplicationDefinition("rgiotoperations", "aio-instance", "application-definition-1")
            .withProperties(new AioConnectorConfigurationProperties()
                .withRuntimeConfiguration(new AioApplicationImageConfiguration()
                    .withImageConfigurationSettings(new AioApplicationImageConfigurationSettings()))
                .withDeviceConfiguration(new AioConnectorApplicationDeviceConfiguration()
                    .withAllocation(new AioConnectorApplicationBucketizedAllocation())
                    .withDeviceInboundEndpointTypes(Arrays.asList(
                        new AioConnectorApplicationDeviceInboundEndpointType().withEndpointType("Microsoft.Rest")))))
            .create();
    }

    /*
     * x-ms-original-file: 2026-12-01-preview/AioConnectorConfiguration_CreateOrUpdate_MaximumSet_Gen.json
     */
    /**
     * Sample code: AioConnectorConfiguration_CreateOrUpdate.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        aioConnectorConfigurationCreateOrUpdate(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.aioConnectorConfigurations()
            .define("connector-application-configuration-1")
            .withExistingAioApplicationDefinition("rgiotoperations", "aio-instance", "application-definition-1")
            .withProperties(new AioConnectorConfigurationProperties()
                .withConfiguration(
                    mapOf("configKey1", BinaryData.fromBytes("configValue1".getBytes(StandardCharsets.UTF_8)),
                        "retryCount", BinaryData.fromBytes("3".getBytes(StandardCharsets.UTF_8)), "features",
                        BinaryData.fromBytes("{telemetryEnabled=true}".getBytes(StandardCharsets.UTF_8))))
                .withDiagnostics(new AioApplicationConfigurationDiagnostics()
                    .withLogs(new AkriConnectorsDiagnosticsLogs().withLevel("info")))
                .withServices(Arrays.asList(new AioApplicationExposedService().withName("http")
                    .withServiceType(ServiceType.CLUSTER_IP)
                    .withPorts(Arrays.asList(new AioApplicationExposedServicePort().withName("http")
                        .withPort(8080)
                        .withProtocol(AioApplicationExposedServiceProtocol.HTTP)))))
                .withAioIntegration(
                    new AioApplicationIntegration().withMqttBroker(new AioApplicationMqttBrokerAllAccess())
                        .withStateStore(new AioApplicationStateStoreAllAccess()))
                .withRuntimeConfiguration(new AioApplicationImageConfiguration()
                    .withImageConfigurationSettings(new AioApplicationImageConfigurationSettings()
                        .withImagePullPolicy(AkriConnectorsImagePullPolicy.IF_NOT_PRESENT)
                        .withPersistentVolumeClaims(
                            Arrays.asList(new AioApplicationPersistentVolumeClaim().withClaimName("akri-pvc-data")
                                .withMountPath("/var/akri/data")))
                        .withReadinessProbe(new AkriConnectorTemplateReadinessProbe().withExec(
                            new AkriConnectorTemplateExecAction().withCommand(Arrays.asList("cat", "/tmp/ready"))))
                        .withReplicas(1)
                        .withSecrets(Arrays.asList(new AkriConnectorsSecret().withSecretKey("fakeTokenPlaceholder")
                            .withSecretAlias("fakeTokenPlaceholder")
                            .withSecretRef("fakeTokenPlaceholder")))
                        .withTrustSettings(
                            new AioApplicationTrustList().withTrustListSecretRef("fakeTokenPlaceholder"))))
                .withDeviceConfiguration(new AioConnectorApplicationDeviceConfiguration()
                    .withAllocation(new AioConnectorApplicationBucketizedAllocation().withBucketSize(10))
                    .withDeviceInboundEndpointTypes(Arrays.asList(new AioConnectorApplicationDeviceInboundEndpointType()
                        .withDisplayName("Microsoft REST connector")
                        .withEndpointType("Microsoft.Rest")
                        .withVersion("0.0.1")))))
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

### AioConnectorConfiguration_Delete

```java
/**
 * Samples for AioConnectorConfiguration Delete.
 */
public final class AioConnectorConfigurationDeleteSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/AioConnectorConfiguration_Delete_MaximumSet_Gen.json
     */
    /**
     * Sample code: AioConnectorConfiguration_Delete.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        aioConnectorConfigurationDelete(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.aioConnectorConfigurations()
            .delete("rgiotoperations", "aio-instance", "application-definition-1",
                "connector-application-configuration-1", com.azure.core.util.Context.NONE);
    }
}
```

### AioConnectorConfiguration_Get

```java
/**
 * Samples for AioConnectorConfiguration Get.
 */
public final class AioConnectorConfigurationGetSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/AioConnectorConfiguration_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: AioConnectorConfiguration_Get.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        aioConnectorConfigurationGet(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.aioConnectorConfigurations()
            .getWithResponse("rgiotoperations", "aio-instance", "application-definition-1",
                "connector-application-configuration-1", com.azure.core.util.Context.NONE);
    }
}
```

### AioConnectorConfiguration_ListByAioApplicationDefinitionResource

```java
/**
 * Samples for AioConnectorConfiguration ListByAioApplicationDefinitionResource.
 */
public final class AioConnectorConfigurationListByAioApplicationDefinitionResourceSamples {
    /*
     * x-ms-original-file:
     * 2026-12-01-preview/AioConnectorConfiguration_ListByAioApplicationDefinitionResource_MaximumSet_Gen.json
     */
    /**
     * Sample code: AioConnectorConfiguration_ListByAioApplicationDefinitionResource.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void aioConnectorConfigurationListByAioApplicationDefinitionResource(
        com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.aioConnectorConfigurations()
            .listByAioApplicationDefinitionResource("rgiotoperations", "aio-instance", "application-definition-1",
                com.azure.core.util.Context.NONE);
    }
}
```

### AkriConnector_CreateOrUpdate

```java
import com.azure.resourcemanager.iotoperations.models.AkriConnectorProperties;
import com.azure.resourcemanager.iotoperations.models.ExtendedLocation;
import com.azure.resourcemanager.iotoperations.models.ExtendedLocationType;

/**
 * Samples for AkriConnector CreateOrUpdate.
 */
public final class AkriConnectorCreateOrUpdateSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/AkriConnector_CreateOrUpdate_MaximumSet_Gen.json
     */
    /**
     * Sample code: AkriConnector_CreateOrUpdate_MaximumSet.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        akriConnectorCreateOrUpdateMaximumSet(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.akriConnectors()
            .define("resource-name123")
            .withExistingAkriConnectorTemplate("rgiotoperations", "resource-name123", "resource-name123")
            .withProperties(new AkriConnectorProperties())
            .withExtendedLocation(new ExtendedLocation().withName(
                "subscriptions/0000000-0000-0000-0000-000000000000/resourceGroups/resourceGroup123/providers/Microsoft.ExtendedLocation/customLocations/resource-name123")
                .withType(ExtendedLocationType.CUSTOM_LOCATION))
            .create();
    }
}
```

### AkriConnector_Delete

```java
/**
 * Samples for AkriConnector Delete.
 */
public final class AkriConnectorDeleteSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/AkriConnector_Delete_MaximumSet_Gen.json
     */
    /**
     * Sample code: AkriConnector_Delete_MaximumSet.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        akriConnectorDeleteMaximumSet(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.akriConnectors()
            .delete("rgiotoperations", "resource-name123", "resource-name123", "resource-name123",
                com.azure.core.util.Context.NONE);
    }
}
```

### AkriConnector_Get

```java
/**
 * Samples for AkriConnector Get.
 */
public final class AkriConnectorGetSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/AkriConnector_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: AkriConnector_Get_MaximumSet.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        akriConnectorGetMaximumSet(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.akriConnectors()
            .getWithResponse("rgiotoperations", "resource-name123", "resource-name123", "resource-name123",
                com.azure.core.util.Context.NONE);
    }
}
```

### AkriConnector_ListByTemplate

```java
/**
 * Samples for AkriConnector ListByTemplate.
 */
public final class AkriConnectorListByTemplateSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/AkriConnector_ListByTemplate_MaximumSet_Gen.json
     */
    /**
     * Sample code: AkriConnector_ListByTemplate_MaximumSet.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        akriConnectorListByTemplateMaximumSet(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.akriConnectors()
            .listByTemplate("rgiotoperations", "resource-name123", "resource-name123",
                com.azure.core.util.Context.NONE);
    }
}
```

### AkriConnectorTemplate_CreateOrUpdate

```java
import com.azure.core.util.BinaryData;
import com.azure.resourcemanager.iotoperations.models.AkriConnectorTemplateAioMetadata;
import com.azure.resourcemanager.iotoperations.models.AkriConnectorTemplateBucketizedAllocation;
import com.azure.resourcemanager.iotoperations.models.AkriConnectorTemplateDeviceInboundEndpointType;
import com.azure.resourcemanager.iotoperations.models.AkriConnectorTemplateDiagnostics;
import com.azure.resourcemanager.iotoperations.models.AkriConnectorTemplateExecAction;
import com.azure.resourcemanager.iotoperations.models.AkriConnectorTemplateManagedConfiguration;
import com.azure.resourcemanager.iotoperations.models.AkriConnectorTemplatePersistentVolumeClaim;
import com.azure.resourcemanager.iotoperations.models.AkriConnectorTemplateProperties;
import com.azure.resourcemanager.iotoperations.models.AkriConnectorTemplateReadinessProbe;
import com.azure.resourcemanager.iotoperations.models.AkriConnectorTemplateRuntimeImageConfiguration;
import com.azure.resourcemanager.iotoperations.models.AkriConnectorTemplateRuntimeImageConfigurationSettings;
import com.azure.resourcemanager.iotoperations.models.AkriConnectorTemplateTrustList;
import com.azure.resourcemanager.iotoperations.models.AkriConnectorsContainerRegistry;
import com.azure.resourcemanager.iotoperations.models.AkriConnectorsContainerRegistrySettings;
import com.azure.resourcemanager.iotoperations.models.AkriConnectorsDiagnosticsLogs;
import com.azure.resourcemanager.iotoperations.models.AkriConnectorsImagePullPolicy;
import com.azure.resourcemanager.iotoperations.models.AkriConnectorsImagePullSecret;
import com.azure.resourcemanager.iotoperations.models.AkriConnectorsMqttConnectionConfiguration;
import com.azure.resourcemanager.iotoperations.models.AkriConnectorsMqttProtocolType;
import com.azure.resourcemanager.iotoperations.models.AkriConnectorsSecret;
import com.azure.resourcemanager.iotoperations.models.AkriConnectorsServiceAccountAuthentication;
import com.azure.resourcemanager.iotoperations.models.AkriConnectorsServiceAccountTokenSettings;
import com.azure.resourcemanager.iotoperations.models.AkriConnectorsTag;
import com.azure.resourcemanager.iotoperations.models.ExtendedLocation;
import com.azure.resourcemanager.iotoperations.models.ExtendedLocationType;
import com.azure.resourcemanager.iotoperations.models.OperationalMode;
import com.azure.resourcemanager.iotoperations.models.TlsProperties;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * Samples for AkriConnectorTemplate CreateOrUpdate.
 */
public final class AkriConnectorTemplateCreateOrUpdateSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/AkriConnectorTemplate_CreateOrUpdate_MaximumSet_Gen.json
     */
    /**
     * Sample code: AkriConnectorTemplate_CreateOrUpdate_MaximumSet.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void akriConnectorTemplateCreateOrUpdateMaximumSet(
        com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.akriConnectorTemplates()
            .define("resource-name123")
            .withExistingInstance("rgiotoperations", "resource-name123")
            .withProperties(new AkriConnectorTemplateProperties()
                .withAioMetadata(
                    new AkriConnectorTemplateAioMetadata().withAioMinVersion("1.2.0").withAioMaxVersion("1.4.0"))
                .withRuntimeConfiguration(new AkriConnectorTemplateManagedConfiguration()
                    .withManagedConfigurationSettings(new AkriConnectorTemplateRuntimeImageConfiguration()
                        .withAllocation(new AkriConnectorTemplateBucketizedAllocation().withBucketSize(10))
                        .withPersistentVolumeClaims(Arrays
                            .asList(new AkriConnectorTemplatePersistentVolumeClaim().withClaimName("akri-pvc-data")
                                .withMountPath("/var/akri/data")))
                        .withAdditionalConfiguration(mapOf("configKey1", "fakeTokenPlaceholder"))
                        .withPersistentVolumeClaimTemplates(Arrays.asList(mapOf("metadata",
                            BinaryData.fromBytes("{name=akri-pvc-template}".getBytes(StandardCharsets.UTF_8)), "spec",
                            BinaryData.fromBytes("{accessModes=[ReadWriteOnce], resources={requests={storage=1Gi}}}"
                                .getBytes(StandardCharsets.UTF_8)))))
                        .withSecrets(Arrays.asList(new AkriConnectorsSecret().withSecretKey("fakeTokenPlaceholder")
                            .withSecretAlias("fakeTokenPlaceholder")
                            .withSecretRef("fakeTokenPlaceholder")))
                        .withTrustSettings(
                            new AkriConnectorTemplateTrustList().withTrustListSecretRef("fakeTokenPlaceholder"))
                        .withImageConfigurationSettings(new AkriConnectorTemplateRuntimeImageConfigurationSettings()
                            .withImageName("akri-connectors/rest")
                            .withImagePullPolicy(AkriConnectorsImagePullPolicy.IF_NOT_PRESENT)
                            .withReadinessProbe(new AkriConnectorTemplateReadinessProbe()
                                .withExec(new AkriConnectorTemplateExecAction()
                                    .withCommand(Arrays.asList("cat", "/tmp/ready")))
                                .withFailureThreshold(3)
                                .withInitialDelaySeconds(5)
                                .withPeriodSeconds(10)
                                .withSuccessThreshold(1)
                                .withTimeoutSeconds(2))
                            .withReplicas(3)
                            .withRegistrySettings(new AkriConnectorsContainerRegistry().withContainerRegistrySettings(
                                new AkriConnectorsContainerRegistrySettings().withRegistry("akribuilds.azurecr.io")
                                    .withImagePullSecrets(Arrays.asList(
                                        new AkriConnectorsImagePullSecret().withSecretRef("fakeTokenPlaceholder")))))
                            .withTagDigestSettings(new AkriConnectorsTag().withTag("0.5.0-20250825.4")))))
                .withDiagnostics(new AkriConnectorTemplateDiagnostics()
                    .withLogs(new AkriConnectorsDiagnosticsLogs().withLevel("info")))
                .withDeviceInboundEndpointTypes(Arrays.asList(
                    new AkriConnectorTemplateDeviceInboundEndpointType().withDisplayName("Microsoft REST connector")
                        .withEndpointType("Microsoft.Rest")
                        .withVersion("0.0.1")))
                .withMqttConnectionConfiguration(new AkriConnectorsMqttConnectionConfiguration()
                    .withAuthentication(
                        new AkriConnectorsServiceAccountAuthentication().withServiceAccountTokenSettings(
                            new AkriConnectorsServiceAccountTokenSettings().withAudience("MQ-SAT")))
                    .withHost("aio-broker:18883")
                    .withProtocol(AkriConnectorsMqttProtocolType.MQTT)
                    .withKeepAliveSeconds(10)
                    .withMaxInflightMessages(10)
                    .withSessionExpirySeconds(60)
                    .withTls(new TlsProperties().withMode(OperationalMode.ENABLED)
                        .withTrustedCaCertificateConfigMapRef("azure-iot-operations-aio-ca-trust-bundle")))
                .withConnectorMetadataRef("akri-connectors/metadata:0.5.0"))
            .withExtendedLocation(new ExtendedLocation().withName(
                "/subscriptions/F8C729F9-DF9C-4743-848F-96EE433D8E53/resourceGroups/rgiotoperations/providers/Microsoft.ExtendedLocation/customLocations/resource-123")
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

### AkriConnectorTemplate_Delete

```java
/**
 * Samples for AkriConnectorTemplate Delete.
 */
public final class AkriConnectorTemplateDeleteSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/AkriConnectorTemplate_Delete_MaximumSet_Gen.json
     */
    /**
     * Sample code: AkriConnectorTemplate_Delete_MaximumSet.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        akriConnectorTemplateDeleteMaximumSet(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.akriConnectorTemplates()
            .delete("rgiotoperations", "resource-name123", "resource-name123", com.azure.core.util.Context.NONE);
    }
}
```

### AkriConnectorTemplate_Get

```java
/**
 * Samples for AkriConnectorTemplate Get.
 */
public final class AkriConnectorTemplateGetSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/AkriConnectorTemplate_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: AkriConnectorTemplate_Get_MaximumSet.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        akriConnectorTemplateGetMaximumSet(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.akriConnectorTemplates()
            .getWithResponse("rgiotoperations", "resource-name123", "resource-name123",
                com.azure.core.util.Context.NONE);
    }

    /*
     * x-ms-original-file: 2026-12-01-preview/AkriConnectorTemplate_Get_Managed_Rest.json
     */
    /**
     * Sample code: AkriConnectorTemplate_Get_Managed_Rest.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        akriConnectorTemplateGetManagedRest(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.akriConnectorTemplates()
            .getWithResponse("rgiotoperations", "resource-name123", "resource-name123",
                com.azure.core.util.Context.NONE);
    }
}
```

### AkriConnectorTemplate_ListByInstanceResource

```java
/**
 * Samples for AkriConnectorTemplate ListByInstanceResource.
 */
public final class AkriConnectorTemplateListByInstanceResourceSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/AkriConnectorTemplate_ListByInstanceResource_MaximumSet_Gen.json
     */
    /**
     * Sample code: AkriConnectorTemplate_ListByInstanceResource_MaximumSet.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void akriConnectorTemplateListByInstanceResourceMaximumSet(
        com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.akriConnectorTemplates()
            .listByInstanceResource("rgiotoperations", "resource-name123", com.azure.core.util.Context.NONE);
    }
}
```

### AkriService_CreateOrUpdate

```java
import com.azure.resourcemanager.iotoperations.models.AkriServiceProperties;
import com.azure.resourcemanager.iotoperations.models.ExtendedLocation;
import com.azure.resourcemanager.iotoperations.models.ExtendedLocationType;

/**
 * Samples for AkriService CreateOrUpdate.
 */
public final class AkriServiceCreateOrUpdateSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/AkriService_CreateOrUpdate_MaximumSet_Gen.json
     */
    /**
     * Sample code: AkriService_CreateOrUpdate_MaximumSet - generated by [MaximumSet] rule.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void akriServiceCreateOrUpdateMaximumSetGeneratedByMaximumSetRule(
        com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.akriServices()
            .define("resource-name123")
            .withExistingInstance("rgiotoperations", "resource-name123")
            .withProperties(new AkriServiceProperties())
            .withExtendedLocation(new ExtendedLocation().withName(
                "/subscriptions/F8C729F9-DF9C-4743-848F-96EE433D8E53/resourceGroups/rgiotoperations/providers/Microsoft.ExtendedLocation/customLocations/resource-123")
                .withType(ExtendedLocationType.CUSTOM_LOCATION))
            .create();
    }
}
```

### AkriService_Delete

```java
/**
 * Samples for AkriService Delete.
 */
public final class AkriServiceDeleteSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/AkriService_Delete_MaximumSet_Gen.json
     */
    /**
     * Sample code: AkriService_Delete_MaximumSet.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        akriServiceDeleteMaximumSet(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.akriServices()
            .delete("rgiotoperations", "resource-name123", "resource-name123", com.azure.core.util.Context.NONE);
    }
}
```

### AkriService_Get

```java
/**
 * Samples for AkriService Get.
 */
public final class AkriServiceGetSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/AkriService_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: AkriService_Get_MaximumSet.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void akriServiceGetMaximumSet(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.akriServices()
            .getWithResponse("rgiotoperations", "resource-name123", "resource-name123",
                com.azure.core.util.Context.NONE);
    }
}
```

### AkriService_ListByInstanceResource

```java
/**
 * Samples for AkriService ListByInstanceResource.
 */
public final class AkriServiceListByInstanceResourceSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/AkriService_ListByInstanceResource_MaximumSet_Gen.json
     */
    /**
     * Sample code: AkriService_ListByInstanceResource_MaximumSet.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void akriServiceListByInstanceResourceMaximumSet(
        com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.akriServices()
            .listByInstanceResource("rgiotoperations", "resource-name123", com.azure.core.util.Context.NONE);
    }
}
```

### Broker_CreateOrUpdate

```java
import com.azure.resourcemanager.iotoperations.models.AdvancedSettings;
import com.azure.resourcemanager.iotoperations.models.BackendChain;
import com.azure.resourcemanager.iotoperations.models.BrokerDiagnostics;
import com.azure.resourcemanager.iotoperations.models.BrokerMemoryProfile;
import com.azure.resourcemanager.iotoperations.models.BrokerPersistence;
import com.azure.resourcemanager.iotoperations.models.BrokerPersistenceEncryption;
import com.azure.resourcemanager.iotoperations.models.BrokerProperties;
import com.azure.resourcemanager.iotoperations.models.BrokerRetainMessagesCustomPolicy;
import com.azure.resourcemanager.iotoperations.models.BrokerRetainMessagesDynamic;
import com.azure.resourcemanager.iotoperations.models.BrokerRetainMessagesSettings;
import com.azure.resourcemanager.iotoperations.models.BrokerStateStoreCustomPolicy;
import com.azure.resourcemanager.iotoperations.models.BrokerStateStoreDynamic;
import com.azure.resourcemanager.iotoperations.models.BrokerStateStoreKeyType;
import com.azure.resourcemanager.iotoperations.models.BrokerStateStorePolicyResources;
import com.azure.resourcemanager.iotoperations.models.BrokerStateStorePolicySettings;
import com.azure.resourcemanager.iotoperations.models.BrokerSubscriberQueueCustomPolicy;
import com.azure.resourcemanager.iotoperations.models.BrokerSubscriberQueueCustomPolicySettings;
import com.azure.resourcemanager.iotoperations.models.BrokerSubscriberQueueDynamic;
import com.azure.resourcemanager.iotoperations.models.Cardinality;
import com.azure.resourcemanager.iotoperations.models.CertManagerCertOptions;
import com.azure.resourcemanager.iotoperations.models.CertManagerPrivateKey;
import com.azure.resourcemanager.iotoperations.models.ClientConfig;
import com.azure.resourcemanager.iotoperations.models.DiagnosticsLogs;
import com.azure.resourcemanager.iotoperations.models.DiskBackedMessageBuffer;
import com.azure.resourcemanager.iotoperations.models.ExtendedLocation;
import com.azure.resourcemanager.iotoperations.models.ExtendedLocationType;
import com.azure.resourcemanager.iotoperations.models.Frontend;
import com.azure.resourcemanager.iotoperations.models.GenerateResourceLimits;
import com.azure.resourcemanager.iotoperations.models.HighPriorityMessagesBackpressureHandling;
import com.azure.resourcemanager.iotoperations.models.KubernetesReference;
import com.azure.resourcemanager.iotoperations.models.LocalKubernetesReference;
import com.azure.resourcemanager.iotoperations.models.Metrics;
import com.azure.resourcemanager.iotoperations.models.OperationalMode;
import com.azure.resourcemanager.iotoperations.models.OperatorValues;
import com.azure.resourcemanager.iotoperations.models.PrivateKeyAlgorithm;
import com.azure.resourcemanager.iotoperations.models.PrivateKeyRotationPolicy;
import com.azure.resourcemanager.iotoperations.models.SelfCheck;
import com.azure.resourcemanager.iotoperations.models.SelfTracing;
import com.azure.resourcemanager.iotoperations.models.SubscriberMessageDropStrategy;
import com.azure.resourcemanager.iotoperations.models.SubscriberQueueLimit;
import com.azure.resourcemanager.iotoperations.models.Traces;
import com.azure.resourcemanager.iotoperations.models.VolumeClaimResourceRequirements;
import com.azure.resourcemanager.iotoperations.models.VolumeClaimResourceRequirementsClaims;
import com.azure.resourcemanager.iotoperations.models.VolumeClaimSpec;
import com.azure.resourcemanager.iotoperations.models.VolumeClaimSpecSelector;
import com.azure.resourcemanager.iotoperations.models.VolumeClaimSpecSelectorMatchExpressions;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * Samples for Broker CreateOrUpdate.
 */
public final class BrokerCreateOrUpdateSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/Broker_CreateOrUpdate_Minimal.json
     */
    /**
     * Sample code: Broker_CreateOrUpdate_Minimal.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        brokerCreateOrUpdateMinimal(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.brokers()
            .define("resource-name123")
            .withExistingInstance("rgiotoperations", "resource-name123")
            .withProperties(new BrokerProperties().withMemoryProfile(BrokerMemoryProfile.TINY))
            .withExtendedLocation(new ExtendedLocation().withName(
                "/subscriptions/F8C729F9-DF9C-4743-848F-96EE433D8E53/resourceGroups/rgiotoperations/providers/Microsoft.ExtendedLocation/customLocations/resource-123")
                .withType(ExtendedLocationType.CUSTOM_LOCATION))
            .create();
    }

    /*
     * x-ms-original-file: 2026-12-01-preview/Broker_CreateOrUpdate_Complex.json
     */
    /**
     * Sample code: Broker_CreateOrUpdate_Complex.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        brokerCreateOrUpdateComplex(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.brokers()
            .define("resource-name123")
            .withExistingInstance("rgiotoperations", "resource-name123")
            .withProperties(new BrokerProperties()
                .withCardinality(new Cardinality()
                    .withBackendChain(new BackendChain().withPartitions(2).withRedundancyFactor(2).withWorkers(2))
                    .withFrontend(new Frontend().withReplicas(2).withWorkers(2)))
                .withDiskBackedMessageBuffer(new DiskBackedMessageBuffer().withMaxSize("50M"))
                .withGenerateResourceLimits(new GenerateResourceLimits().withCpu(OperationalMode.ENABLED))
                .withMemoryProfile(BrokerMemoryProfile.MEDIUM))
            .withExtendedLocation(new ExtendedLocation().withName(
                "/subscriptions/F8C729F9-DF9C-4743-848F-96EE433D8E53/resourceGroups/rgiotoperations/providers/Microsoft.ExtendedLocation/customLocations/resource-123")
                .withType(ExtendedLocationType.CUSTOM_LOCATION))
            .create();
    }

    /*
     * x-ms-original-file: 2026-12-01-preview/Broker_CreateOrUpdate_MaximumSet_Gen.json
     */
    /**
     * Sample code: Broker_CreateOrUpdate.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void brokerCreateOrUpdate(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.brokers()
            .define("resource-name123")
            .withExistingInstance("rgiotoperations", "resource-name123")
            .withProperties(
                new BrokerProperties()
                    .withAdvanced(new AdvancedSettings()
                        .withClients(new ClientConfig().withMaxSessionExpirySeconds(3859)
                            .withMaxMessageExpirySeconds(3263)
                            .withMaxPacketSizeBytes(3029)
                            .withSubscriberQueueLimit(new SubscriberQueueLimit().withLength(6L)
                                .withStrategy(SubscriberMessageDropStrategy.NONE))
                            .withMaxReceiveMaximum(2365)
                            .withMaxKeepAliveSeconds(3744))
                        .withEncryptInternalTraffic(OperationalMode.ENABLED)
                        .withInternalCerts(new CertManagerCertOptions().withDuration("bchrc")
                            .withRenewBefore("xkafmpgjfifkwwrhkswtopdnne")
                            .withPrivateKey(new CertManagerPrivateKey().withAlgorithm(PrivateKeyAlgorithm.EC256)
                                .withRotationPolicy(PrivateKeyRotationPolicy.ALWAYS))))
                    .withCardinality(new Cardinality()
                        .withBackendChain(new BackendChain().withPartitions(11).withRedundancyFactor(5).withWorkers(15))
                        .withFrontend(new Frontend().withReplicas(2).withWorkers(6)))
                    .withDiagnostics(new BrokerDiagnostics()
                        .withLogs(new DiagnosticsLogs().withLevel("rnmwokumdmebpmfxxxzvvjfdywotav"))
                        .withMetrics(new Metrics().withPrometheusPort(7581))
                        .withSelfCheck(new SelfCheck().withMode(OperationalMode.ENABLED)
                            .withIntervalSeconds(158)
                            .withTimeoutSeconds(14))
                        .withTraces(new Traces().withMode(OperationalMode.ENABLED)
                            .withCacheSizeMegabytes(28)
                            .withSelfTracing(
                                new SelfTracing().withMode(OperationalMode.ENABLED).withIntervalSeconds(22))
                            .withSpanChannelCapacity(1000)))
                    .withDiskBackedMessageBuffer(new DiskBackedMessageBuffer().withMaxSize("500M")
                        .withEphemeralVolumeClaimSpec(new VolumeClaimSpec().withVolumeName("c")
                            .withVolumeMode("rxvpksjuuugqnqzeiprocknbn")
                            .withStorageClassName("sseyhrjptkhrqvpdpjmornkqvon")
                            .withAccessModes(Arrays.asList("nuluhigrbb"))
                            .withDataSource(new LocalKubernetesReference().withApiGroup("npqapyksvvpkohujx")
                                .withKind("wazgyb")
                                .withName("cwhsgxxcxsyppoefm"))
                            .withDataSourceRef(new KubernetesReference().withApiGroup("mnfnykznjjsoqpfsgdqioupt")
                                .withKind("odynqzekfzsnawrctaxg")
                                .withName("envszivbbmixbyddzg")
                                .withNamespace("etcfzvxqd"))
                            .withResources(new VolumeClaimResourceRequirements()
                                .withLimits(mapOf("key2719", "fakeTokenPlaceholder"))
                                .withRequests(mapOf("key2909", "fakeTokenPlaceholder"))
                                .withClaims(Arrays
                                    .asList(new VolumeClaimResourceRequirementsClaims().withName("ephemeral-claim"))))
                            .withSelector(new VolumeClaimSpecSelector()
                                .withMatchExpressions(Arrays.asList(
                                    new VolumeClaimSpecSelectorMatchExpressions().withKey("fakeTokenPlaceholder")
                                        .withOperator(OperatorValues.IN)
                                        .withValues(Arrays.asList("slmpajlywqvuyknipgztsonqyybt"))))
                                .withMatchLabels(mapOf("key6673", "fakeTokenPlaceholder"))))
                        .withPersistentVolumeClaimSpec(new VolumeClaimSpec().withVolumeName("c")
                            .withVolumeMode("rxvpksjuuugqnqzeiprocknbn")
                            .withStorageClassName("sseyhrjptkhrqvpdpjmornkqvon")
                            .withAccessModes(Arrays.asList("nuluhigrbb"))
                            .withDataSource(new LocalKubernetesReference().withApiGroup("npqapyksvvpkohujx")
                                .withKind("wazgyb")
                                .withName("cwhsgxxcxsyppoefm"))
                            .withDataSourceRef(new KubernetesReference().withApiGroup("mnfnykznjjsoqpfsgdqioupt")
                                .withKind("odynqzekfzsnawrctaxg")
                                .withName("envszivbbmixbyddzg")
                                .withNamespace("etcfzvxqd"))
                            .withResources(new VolumeClaimResourceRequirements()
                                .withLimits(mapOf("key2719", "fakeTokenPlaceholder"))
                                .withRequests(mapOf("key2909", "fakeTokenPlaceholder"))
                                .withClaims(Arrays
                                    .asList(new VolumeClaimResourceRequirementsClaims().withName("persistent-claim"))))
                            .withSelector(new VolumeClaimSpecSelector()
                                .withMatchExpressions(Arrays.asList(
                                    new VolumeClaimSpecSelectorMatchExpressions().withKey("fakeTokenPlaceholder")
                                        .withOperator(OperatorValues.IN)
                                        .withValues(Arrays.asList("slmpajlywqvuyknipgztsonqyybt"))))
                                .withMatchLabels(mapOf("key6673", "fakeTokenPlaceholder")))))
                    .withGenerateResourceLimits(new GenerateResourceLimits().withCpu(OperationalMode.ENABLED))
                    .withHighPriorityMessagesBackpressureHandling(HighPriorityMessagesBackpressureHandling.ACCEPT)
                    .withMemoryProfile(BrokerMemoryProfile.TINY)
                    .withPersistence(new BrokerPersistence().withMaxSize("1G")
                        .withPersistentVolumeClaimSpec(new VolumeClaimSpec().withStorageClassName("local-path")
                            .withAccessModes(Arrays.asList("ReadWriteOncePod"))
                            .withResources(new VolumeClaimResourceRequirements().withRequests(mapOf("storage", "1Gi"))
                                .withClaims(Arrays.asList(
                                    new VolumeClaimResourceRequirementsClaims().withName("persistence-claim")))))
                        .withRetain(
                            new BrokerRetainMessagesCustomPolicy().withRetainSettings(new BrokerRetainMessagesSettings()
                                .withTopics(Arrays.asList("telemetry/#", "alerts/+/critical"))
                                .withDynamic(new BrokerRetainMessagesDynamic().withMode(OperationalMode.ENABLED))))
                        .withStateStore(new BrokerStateStoreCustomPolicy()
                            .withStateStoreSettings(new BrokerStateStorePolicySettings()
                                .withStateStoreResources(Arrays.asList(
                                    new BrokerStateStorePolicyResources().withKeyType(BrokerStateStoreKeyType.PATTERN)
                                        .withKeys(Arrays.asList("session/*"))))
                                .withDynamic(new BrokerStateStoreDynamic().withMode(OperationalMode.ENABLED))))
                        .withSubscriberQueue(new BrokerSubscriberQueueCustomPolicy()
                            .withSubscriberQueueSettings(new BrokerSubscriberQueueCustomPolicySettings()
                                .withSubscriberClientIds(Arrays.asList("telemetry-*"))
                                .withDynamic(new BrokerSubscriberQueueDynamic().withMode(OperationalMode.ENABLED))))
                        .withEncryption(new BrokerPersistenceEncryption().withMode(OperationalMode.ENABLED))))
            .withExtendedLocation(new ExtendedLocation().withName(
                "/subscriptions/F8C729F9-DF9C-4743-848F-96EE433D8E53/resourceGroups/rgiotoperations/providers/Microsoft.ExtendedLocation/customLocations/resource-123")
                .withType(ExtendedLocationType.CUSTOM_LOCATION))
            .create();
    }

    /*
     * x-ms-original-file: 2026-12-01-preview/Broker_CreateOrUpdate_Simple.json
     */
    /**
     * Sample code: Broker_CreateOrUpdate_Simple.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        brokerCreateOrUpdateSimple(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.brokers()
            .define("resource-name123")
            .withExistingInstance("rgiotoperations", "resource-name123")
            .withProperties(new BrokerProperties()
                .withCardinality(new Cardinality()
                    .withBackendChain(new BackendChain().withPartitions(2).withRedundancyFactor(2).withWorkers(2))
                    .withFrontend(new Frontend().withReplicas(2).withWorkers(2)))
                .withGenerateResourceLimits(new GenerateResourceLimits().withCpu(OperationalMode.ENABLED))
                .withMemoryProfile(BrokerMemoryProfile.LOW))
            .withExtendedLocation(new ExtendedLocation().withName(
                "/subscriptions/F8C729F9-DF9C-4743-848F-96EE433D8E53/resourceGroups/rgiotoperations/providers/Microsoft.ExtendedLocation/customLocations/resource-123")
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

### Broker_Delete

```java
/**
 * Samples for Broker Delete.
 */
public final class BrokerDeleteSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/Broker_Delete_MaximumSet_Gen.json
     */
    /**
     * Sample code: Broker_Delete.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void brokerDelete(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.brokers()
            .delete("rgiotoperations", "resource-name123", "resource-name123", com.azure.core.util.Context.NONE);
    }
}
```

### Broker_Get

```java
/**
 * Samples for Broker Get.
 */
public final class BrokerGetSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/Broker_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: Broker_Get.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void brokerGet(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.brokers()
            .getWithResponse("rgiotoperations", "resource-name123", "resource-name123",
                com.azure.core.util.Context.NONE);
    }
}
```

### Broker_ListByResourceGroup

```java
/**
 * Samples for Broker ListByResourceGroup.
 */
public final class BrokerListByResourceGroupSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/Broker_ListByResourceGroup_MaximumSet_Gen.json
     */
    /**
     * Sample code: Broker_ListByResourceGroup.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void brokerListByResourceGroup(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.brokers().listByResourceGroup("rgiotoperations", "resource-name123", com.azure.core.util.Context.NONE);
    }
}
```

### BrokerAuthentication_CreateOrUpdate

```java
import com.azure.resourcemanager.iotoperations.models.BrokerAuthenticationMethod;
import com.azure.resourcemanager.iotoperations.models.BrokerAuthenticationProperties;
import com.azure.resourcemanager.iotoperations.models.BrokerAuthenticatorCustomAuth;
import com.azure.resourcemanager.iotoperations.models.BrokerAuthenticatorMethodCustom;
import com.azure.resourcemanager.iotoperations.models.BrokerAuthenticatorMethodSat;
import com.azure.resourcemanager.iotoperations.models.BrokerAuthenticatorMethodX509;
import com.azure.resourcemanager.iotoperations.models.BrokerAuthenticatorMethodX509Attributes;
import com.azure.resourcemanager.iotoperations.models.BrokerAuthenticatorMethods;
import com.azure.resourcemanager.iotoperations.models.BrokerAuthenticatorValidationMethods;
import com.azure.resourcemanager.iotoperations.models.ExtendedLocation;
import com.azure.resourcemanager.iotoperations.models.ExtendedLocationType;
import com.azure.resourcemanager.iotoperations.models.X509ManualCertificate;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * Samples for BrokerAuthentication CreateOrUpdate.
 */
public final class BrokerAuthenticationCreateOrUpdateSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/BrokerAuthentication_CreateOrUpdate_MaximumSet_Gen.json
     */
    /**
     * Sample code: BrokerAuthentication_CreateOrUpdate.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        brokerAuthenticationCreateOrUpdate(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.brokerAuthentications()
            .define("resource-name123")
            .withExistingBroker("rgiotoperations", "resource-name123", "resource-name123")
            .withProperties(new BrokerAuthenticationProperties().withAuthenticationMethods(
                Arrays.asList(new BrokerAuthenticatorMethods().withMethod(BrokerAuthenticationMethod.CUSTOM)
                    .withCustomSettings(new BrokerAuthenticatorMethodCustom()
                        .withAuth(new BrokerAuthenticatorCustomAuth()
                            .withX509(new X509ManualCertificate().withSecretRef("fakeTokenPlaceholder")))
                        .withCaCertConfigMap("pdecudefqyolvncbus")
                        .withEndpoint("https://www.example.com")
                        .withHeaders(mapOf("key8518", "fakeTokenPlaceholder")))
                    .withServiceAccountTokenSettings(
                        new BrokerAuthenticatorMethodSat().withAudiences(Arrays.asList("jqyhyqatuydg")))
                    .withX509Settings(new BrokerAuthenticatorMethodX509()
                        .withAuthorizationAttributes(mapOf("key3384",
                            new BrokerAuthenticatorMethodX509Attributes()
                                .withAttributes(mapOf("key186", "fakeTokenPlaceholder"))
                                .withSubject("jpgwctfeixitptfgfnqhua")))
                        .withTrustedClientCaCert("vlctsqddl")
                        .withAdditionalValidation(BrokerAuthenticatorValidationMethods.AZURE_DEVICE_REGISTRY)))))
            .withExtendedLocation(new ExtendedLocation().withName(
                "/subscriptions/F8C729F9-DF9C-4743-848F-96EE433D8E53/resourceGroups/rgiotoperations/providers/Microsoft.ExtendedLocation/customLocations/resource-123")
                .withType(ExtendedLocationType.CUSTOM_LOCATION))
            .create();
    }

    /*
     * x-ms-original-file: 2026-12-01-preview/BrokerAuthentication_CreateOrUpdate_Complex.json
     */
    /**
     * Sample code: BrokerAuthentication_CreateOrUpdate_Complex.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void brokerAuthenticationCreateOrUpdateComplex(
        com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.brokerAuthentications()
            .define("resource-name123")
            .withExistingBroker("rgiotoperations", "resource-name123", "resource-name123")
            .withProperties(new BrokerAuthenticationProperties().withAuthenticationMethods(Arrays.asList(
                new BrokerAuthenticatorMethods().withMethod(BrokerAuthenticationMethod.SERVICE_ACCOUNT_TOKEN)
                    .withServiceAccountTokenSettings(
                        new BrokerAuthenticatorMethodSat().withAudiences(Arrays.asList("aio-internal"))),
                new BrokerAuthenticatorMethods().withMethod(BrokerAuthenticationMethod.X509)
                    .withX509Settings(new BrokerAuthenticatorMethodX509().withAuthorizationAttributes(mapOf("root",
                        new BrokerAuthenticatorMethodX509Attributes().withAttributes(mapOf("organization", "contoso"))
                            .withSubject("CN = Contoso Root CA Cert, OU = Engineering, C = US"),
                        "intermediate",
                        new BrokerAuthenticatorMethodX509Attributes()
                            .withAttributes(mapOf("city", "seattle", "foo", "bar"))
                            .withSubject("CN = Contoso Intermediate CA"),
                        "smart-fan",
                        new BrokerAuthenticatorMethodX509Attributes().withAttributes(mapOf("building", "17"))
                            .withSubject("CN = smart-fan")))
                        .withTrustedClientCaCert("my-ca")))))
            .withExtendedLocation(new ExtendedLocation().withName(
                "/subscriptions/F8C729F9-DF9C-4743-848F-96EE433D8E53/resourceGroups/rgiotoperations/providers/Microsoft.ExtendedLocation/customLocations/resource-123")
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

### BrokerAuthentication_Delete

```java
/**
 * Samples for BrokerAuthentication Delete.
 */
public final class BrokerAuthenticationDeleteSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/BrokerAuthentication_Delete_MaximumSet_Gen.json
     */
    /**
     * Sample code: BrokerAuthentication_Delete.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        brokerAuthenticationDelete(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.brokerAuthentications()
            .delete("rgiotoperations", "resource-name123", "resource-name123", "resource-name123",
                com.azure.core.util.Context.NONE);
    }
}
```

### BrokerAuthentication_Get

```java
/**
 * Samples for BrokerAuthentication Get.
 */
public final class BrokerAuthenticationGetSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/BrokerAuthentication_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: BrokerAuthentication_Get.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void brokerAuthenticationGet(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.brokerAuthentications()
            .getWithResponse("rgiotoperations", "resource-name123", "resource-name123", "resource-name123",
                com.azure.core.util.Context.NONE);
    }
}
```

### BrokerAuthentication_ListByResourceGroup

```java
/**
 * Samples for BrokerAuthentication ListByResourceGroup.
 */
public final class BrokerAuthenticationListByResourceGroupSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/BrokerAuthentication_ListByResourceGroup_MaximumSet_Gen.json
     */
    /**
     * Sample code: BrokerAuthentication_ListByResourceGroup.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        brokerAuthenticationListByResourceGroup(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.brokerAuthentications()
            .listByResourceGroup("rgiotoperations", "resource-name123", "resource-name123",
                com.azure.core.util.Context.NONE);
    }
}
```

### BrokerAuthorization_CreateOrUpdate

```java
import com.azure.resourcemanager.iotoperations.models.AuthorizationConfig;
import com.azure.resourcemanager.iotoperations.models.AuthorizationRule;
import com.azure.resourcemanager.iotoperations.models.BrokerAuthorizationProperties;
import com.azure.resourcemanager.iotoperations.models.BrokerResourceDefinitionMethods;
import com.azure.resourcemanager.iotoperations.models.BrokerResourceRule;
import com.azure.resourcemanager.iotoperations.models.ExtendedLocation;
import com.azure.resourcemanager.iotoperations.models.ExtendedLocationType;
import com.azure.resourcemanager.iotoperations.models.OperationalMode;
import com.azure.resourcemanager.iotoperations.models.PrincipalDefinition;
import com.azure.resourcemanager.iotoperations.models.StateStoreResourceDefinitionMethods;
import com.azure.resourcemanager.iotoperations.models.StateStoreResourceKeyTypes;
import com.azure.resourcemanager.iotoperations.models.StateStoreResourceRule;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * Samples for BrokerAuthorization CreateOrUpdate.
 */
public final class BrokerAuthorizationCreateOrUpdateSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/BrokerAuthorization_CreateOrUpdate_MaximumSet_Gen.json
     */
    /**
     * Sample code: BrokerAuthorization_CreateOrUpdate.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        brokerAuthorizationCreateOrUpdate(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.brokerAuthorizations()
            .define("resource-name123")
            .withExistingBroker("rgiotoperations", "resource-name123", "resource-name123")
            .withProperties(new BrokerAuthorizationProperties()
                .withAuthorizationPolicies(new AuthorizationConfig().withCache(OperationalMode.ENABLED)
                    .withRules(Arrays.asList(new AuthorizationRule()
                        .withBrokerResources(
                            Arrays.asList(new BrokerResourceRule().withMethod(BrokerResourceDefinitionMethods.CONNECT)
                                .withClientIds(Arrays.asList("nlc"))
                                .withTopics(Arrays.asList("wvuca"))))
                        .withPrincipals(new PrincipalDefinition()
                            .withAttributes(Arrays.asList(mapOf("key5526", "fakeTokenPlaceholder")))
                            .withClientIds(Arrays.asList("smopeaeddsygz"))
                            .withUsernames(Arrays.asList("iozngyqndrteikszkbasinzdjtm")))
                        .withStateStoreResources(
                            Arrays.asList(new StateStoreResourceRule().withKeyType(StateStoreResourceKeyTypes.PATTERN)
                                .withKeys(Arrays.asList("tkounsqtwvzyaklxjqoerpu"))
                                .withMethod(StateStoreResourceDefinitionMethods.READ)))))))
            .withExtendedLocation(new ExtendedLocation().withName(
                "/subscriptions/F8C729F9-DF9C-4743-848F-96EE433D8E53/resourceGroups/rgiotoperations/providers/Microsoft.ExtendedLocation/customLocations/resource-123")
                .withType(ExtendedLocationType.CUSTOM_LOCATION))
            .create();
    }

    /*
     * x-ms-original-file: 2026-12-01-preview/BrokerAuthorization_CreateOrUpdate_Simple.json
     */
    /**
     * Sample code: BrokerAuthorization_CreateOrUpdate_Simple.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        brokerAuthorizationCreateOrUpdateSimple(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.brokerAuthorizations()
            .define("resource-name123")
            .withExistingBroker("rgiotoperations", "resource-name123", "resource-name123")
            .withProperties(new BrokerAuthorizationProperties()
                .withAuthorizationPolicies(new AuthorizationConfig().withCache(OperationalMode.ENABLED)
                    .withRules(Arrays.asList(new AuthorizationRule()
                        .withBrokerResources(
                            Arrays.asList(new BrokerResourceRule().withMethod(BrokerResourceDefinitionMethods.CONNECT),
                                new BrokerResourceRule().withMethod(BrokerResourceDefinitionMethods.SUBSCRIBE)
                                    .withTopics(Arrays.asList("topic", "topic/with/wildcard/#"))))
                        .withPrincipals(new PrincipalDefinition()
                            .withAttributes(Arrays.asList(mapOf("floor", "floor1", "site", "site1")))
                            .withClientIds(Arrays.asList("my-client-id")))
                        .withStateStoreResources(
                            Arrays.asList(new StateStoreResourceRule().withKeyType(StateStoreResourceKeyTypes.PATTERN)
                                .withKeys(Arrays.asList("*"))
                                .withMethod(StateStoreResourceDefinitionMethods.READ_WRITE)))))))
            .withExtendedLocation(new ExtendedLocation().withName(
                "/subscriptions/F8C729F9-DF9C-4743-848F-96EE433D8E53/resourceGroups/rgiotoperations/providers/Microsoft.ExtendedLocation/customLocations/resource-123")
                .withType(ExtendedLocationType.CUSTOM_LOCATION))
            .create();
    }

    /*
     * x-ms-original-file: 2026-12-01-preview/BrokerAuthorization_CreateOrUpdate_Complex.json
     */
    /**
     * Sample code: BrokerAuthorization_CreateOrUpdate_Complex.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        brokerAuthorizationCreateOrUpdateComplex(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.brokerAuthorizations()
            .define("resource-name123")
            .withExistingBroker("rgiotoperations", "resource-name123", "resource-name123")
            .withProperties(new BrokerAuthorizationProperties()
                .withAuthorizationPolicies(new AuthorizationConfig().withCache(OperationalMode.ENABLED)
                    .withRules(Arrays.asList(new AuthorizationRule()
                        .withBrokerResources(Arrays.asList(
                            new BrokerResourceRule().withMethod(BrokerResourceDefinitionMethods.CONNECT)
                                .withClientIds(Arrays.asList("{principal.attributes.building}*")),
                            new BrokerResourceRule().withMethod(BrokerResourceDefinitionMethods.PUBLISH)
                                .withTopics(Arrays.asList(
                                    "sensors/{principal.attributes.building}/{principal.clientId}/telemetry/*")),
                            new BrokerResourceRule().withMethod(BrokerResourceDefinitionMethods.SUBSCRIBE)
                                .withTopics(Arrays.asList("commands/{principal.attributes.organization}"))))
                        .withPrincipals(new PrincipalDefinition()
                            .withAttributes(Arrays.asList(mapOf("building", "17", "organization", "contoso")))
                            .withUsernames(Arrays.asList("temperature-sensor", "humidity-sensor")))
                        .withStateStoreResources(Arrays.asList(
                            new StateStoreResourceRule().withKeyType(StateStoreResourceKeyTypes.PATTERN)
                                .withKeys(Arrays.asList("myreadkey", "myotherkey?", "mynumerickeysuffix[0-9]",
                                    "clients:{principal.clientId}:*"))
                                .withMethod(StateStoreResourceDefinitionMethods.READ),
                            new StateStoreResourceRule().withKeyType(StateStoreResourceKeyTypes.BINARY)
                                .withKeys(Arrays.asList("MTE2IDEwMSAxMTUgMTE2"))
                                .withMethod(StateStoreResourceDefinitionMethods.READ_WRITE)))))))
            .withExtendedLocation(new ExtendedLocation().withName(
                "/subscriptions/F8C729F9-DF9C-4743-848F-96EE433D8E53/resourceGroups/rgiotoperations/providers/Microsoft.ExtendedLocation/customLocations/resource-123")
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

### BrokerAuthorization_Delete

```java
/**
 * Samples for BrokerAuthorization Delete.
 */
public final class BrokerAuthorizationDeleteSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/BrokerAuthorization_Delete_MaximumSet_Gen.json
     */
    /**
     * Sample code: BrokerAuthorization_Delete.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void brokerAuthorizationDelete(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.brokerAuthorizations()
            .delete("rgiotoperations", "resource-name123", "resource-name123", "resource-name123",
                com.azure.core.util.Context.NONE);
    }
}
```

### BrokerAuthorization_Get

```java
/**
 * Samples for BrokerAuthorization Get.
 */
public final class BrokerAuthorizationGetSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/BrokerAuthorization_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: BrokerAuthorization_Get.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void brokerAuthorizationGet(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.brokerAuthorizations()
            .getWithResponse("rgiotoperations", "resource-name123", "resource-name123", "resource-name123",
                com.azure.core.util.Context.NONE);
    }
}
```

### BrokerAuthorization_ListByResourceGroup

```java
/**
 * Samples for BrokerAuthorization ListByResourceGroup.
 */
public final class BrokerAuthorizationListByResourceGroupSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/BrokerAuthorization_ListByResourceGroup_MaximumSet_Gen.json
     */
    /**
     * Sample code: BrokerAuthorization_ListByResourceGroup.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        brokerAuthorizationListByResourceGroup(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.brokerAuthorizations()
            .listByResourceGroup("rgiotoperations", "resource-name123", "resource-name123",
                com.azure.core.util.Context.NONE);
    }
}
```

### BrokerListener_CreateOrUpdate

```java
import com.azure.resourcemanager.iotoperations.models.BrokerListenerProperties;
import com.azure.resourcemanager.iotoperations.models.BrokerProtocolType;
import com.azure.resourcemanager.iotoperations.models.CertManagerCertificateSpec;
import com.azure.resourcemanager.iotoperations.models.CertManagerIssuerKind;
import com.azure.resourcemanager.iotoperations.models.CertManagerIssuerRef;
import com.azure.resourcemanager.iotoperations.models.CertManagerPrivateKey;
import com.azure.resourcemanager.iotoperations.models.ExtendedLocation;
import com.azure.resourcemanager.iotoperations.models.ExtendedLocationType;
import com.azure.resourcemanager.iotoperations.models.ListenerPort;
import com.azure.resourcemanager.iotoperations.models.PrivateKeyAlgorithm;
import com.azure.resourcemanager.iotoperations.models.PrivateKeyRotationPolicy;
import com.azure.resourcemanager.iotoperations.models.SanForCert;
import com.azure.resourcemanager.iotoperations.models.ServiceType;
import com.azure.resourcemanager.iotoperations.models.TlsCertMethod;
import com.azure.resourcemanager.iotoperations.models.TlsCertMethodMode;
import com.azure.resourcemanager.iotoperations.models.X509ManualCertificate;
import java.util.Arrays;

/**
 * Samples for BrokerListener CreateOrUpdate.
 */
public final class BrokerListenerCreateOrUpdateSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/BrokerListener_CreateOrUpdate_MaximumSet_Gen.json
     */
    /**
     * Sample code: BrokerListener_CreateOrUpdate.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        brokerListenerCreateOrUpdate(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.brokerListeners()
            .define("resource-name123")
            .withExistingBroker("rgiotoperations", "resource-name123", "resource-name123")
            .withProperties(new BrokerListenerProperties().withServiceName("tpfiszlapdpxktx")
                .withPorts(Arrays.asList(new ListenerPort().withAuthenticationRef("tjvdroaqqy")
                    .withAuthorizationRef("fakeTokenPlaceholder")
                    .withNodePort(7281)
                    .withPort(1268)
                    .withProtocol(BrokerProtocolType.MQTT)
                    .withTls(new TlsCertMethod().withMode(TlsCertMethodMode.AUTOMATIC)
                        .withCertManagerCertificateSpec(new CertManagerCertificateSpec().withDuration("qmpeffoksron")
                            .withSecretName("fakeTokenPlaceholder")
                            .withRenewBefore("hutno")
                            .withIssuerRef(new CertManagerIssuerRef().withGroup("jtmuladdkpasfpoyvewekmiy")
                                .withKind(CertManagerIssuerKind.ISSUER)
                                .withName("ocwoqpgucvjrsuudtjhb"))
                            .withPrivateKey(new CertManagerPrivateKey().withAlgorithm(PrivateKeyAlgorithm.EC256)
                                .withRotationPolicy(PrivateKeyRotationPolicy.ALWAYS))
                            .withSan(new SanForCert().withDns(Arrays.asList("xhvmhrrhgfsapocjeebqtnzarlj"))
                                .withIp(Arrays.asList("zbgugfzcgsmegevzktsnibyuyp"))))
                        .withManual(new X509ManualCertificate().withSecretRef("fakeTokenPlaceholder")))))
                .withServiceType(ServiceType.CLUSTER_IP))
            .withExtendedLocation(new ExtendedLocation().withName(
                "/subscriptions/F8C729F9-DF9C-4743-848F-96EE433D8E53/resourceGroups/rgiotoperations/providers/Microsoft.ExtendedLocation/customLocations/resource-123")
                .withType(ExtendedLocationType.CUSTOM_LOCATION))
            .create();
    }

    /*
     * x-ms-original-file: 2026-12-01-preview/BrokerListener_CreateOrUpdate_Simple.json
     */
    /**
     * Sample code: BrokerListener_CreateOrUpdate_Simple.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        brokerListenerCreateOrUpdateSimple(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.brokerListeners()
            .define("resource-name123")
            .withExistingBroker("rgiotoperations", "resource-name123", "resource-name123")
            .withProperties(new BrokerListenerProperties().withPorts(Arrays.asList(new ListenerPort().withPort(1883))))
            .withExtendedLocation(new ExtendedLocation().withName(
                "/subscriptions/F8C729F9-DF9C-4743-848F-96EE433D8E53/resourceGroups/rgiotoperations/providers/Microsoft.ExtendedLocation/customLocations/resource-123")
                .withType(ExtendedLocationType.CUSTOM_LOCATION))
            .create();
    }

    /*
     * x-ms-original-file: 2026-12-01-preview/BrokerListener_CreateOrUpdate_Complex.json
     */
    /**
     * Sample code: BrokerListener_CreateOrUpdate_Complex.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        brokerListenerCreateOrUpdateComplex(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.brokerListeners()
            .define("resource-name123")
            .withExistingBroker("rgiotoperations", "resource-name123", "resource-name123")
            .withProperties(new BrokerListenerProperties()
                .withPorts(Arrays.asList(
                    new ListenerPort().withAuthenticationRef("example-authentication")
                        .withPort(8080)
                        .withProtocol(BrokerProtocolType.WEB_SOCKETS),
                    new ListenerPort().withAuthenticationRef("example-authentication")
                        .withPort(8443)
                        .withProtocol(BrokerProtocolType.WEB_SOCKETS)
                        .withTls(new TlsCertMethod().withMode(TlsCertMethodMode.AUTOMATIC)
                            .withCertManagerCertificateSpec(new CertManagerCertificateSpec()
                                .withIssuerRef(new CertManagerIssuerRef().withKind(CertManagerIssuerKind.ISSUER)
                                    .withName("example-issuer")))),
                    new ListenerPort().withAuthenticationRef("example-authentication").withPort(1883),
                    new ListenerPort().withAuthenticationRef("example-authentication")
                        .withPort(8883)
                        .withTls(new TlsCertMethod().withMode(TlsCertMethodMode.MANUAL)
                            .withManual(new X509ManualCertificate().withSecretRef("fakeTokenPlaceholder")))))
                .withServiceType(ServiceType.LOAD_BALANCER))
            .withExtendedLocation(new ExtendedLocation().withName(
                "/subscriptions/F8C729F9-DF9C-4743-848F-96EE433D8E53/resourceGroups/rgiotoperations/providers/Microsoft.ExtendedLocation/customLocations/resource-123")
                .withType(ExtendedLocationType.CUSTOM_LOCATION))
            .create();
    }
}
```

### BrokerListener_Delete

```java
/**
 * Samples for BrokerListener Delete.
 */
public final class BrokerListenerDeleteSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/BrokerListener_Delete_MaximumSet_Gen.json
     */
    /**
     * Sample code: BrokerListener_Delete.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void brokerListenerDelete(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.brokerListeners()
            .delete("rgiotoperations", "resource-name123", "resource-name123", "resource-name123",
                com.azure.core.util.Context.NONE);
    }
}
```

### BrokerListener_Get

```java
/**
 * Samples for BrokerListener Get.
 */
public final class BrokerListenerGetSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/BrokerListener_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: BrokerListener_Get.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void brokerListenerGet(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.brokerListeners()
            .getWithResponse("rgiotoperations", "resource-name123", "resource-name123", "resource-name123",
                com.azure.core.util.Context.NONE);
    }
}
```

### BrokerListener_ListByResourceGroup

```java
/**
 * Samples for BrokerListener ListByResourceGroup.
 */
public final class BrokerListenerListByResourceGroupSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/BrokerListener_ListByResourceGroup_MaximumSet_Gen.json
     */
    /**
     * Sample code: BrokerListener_ListByResourceGroup.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        brokerListenerListByResourceGroup(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.brokerListeners()
            .listByResourceGroup("rgiotoperations", "resource-name123", "resource-name123",
                com.azure.core.util.Context.NONE);
    }
}
```

### Dataflow_CreateOrUpdate

```java
import com.azure.resourcemanager.iotoperations.models.DataflowBuiltInTransformationDataset;
import com.azure.resourcemanager.iotoperations.models.DataflowBuiltInTransformationFilter;
import com.azure.resourcemanager.iotoperations.models.DataflowBuiltInTransformationMap;
import com.azure.resourcemanager.iotoperations.models.DataflowBuiltInTransformationSettings;
import com.azure.resourcemanager.iotoperations.models.DataflowDestinationAddIfNotPresentHeaderAction;
import com.azure.resourcemanager.iotoperations.models.DataflowDestinationAddOrReplaceHeaderAction;
import com.azure.resourcemanager.iotoperations.models.DataflowDestinationOperationSettings;
import com.azure.resourcemanager.iotoperations.models.DataflowDestinationRemoveHeaderAction;
import com.azure.resourcemanager.iotoperations.models.DataflowMappingType;
import com.azure.resourcemanager.iotoperations.models.DataflowOperation;
import com.azure.resourcemanager.iotoperations.models.DataflowProperties;
import com.azure.resourcemanager.iotoperations.models.DataflowSourceOperationSettings;
import com.azure.resourcemanager.iotoperations.models.ExtendedLocation;
import com.azure.resourcemanager.iotoperations.models.ExtendedLocationType;
import com.azure.resourcemanager.iotoperations.models.FilterType;
import com.azure.resourcemanager.iotoperations.models.OperationType;
import com.azure.resourcemanager.iotoperations.models.OperationalMode;
import com.azure.resourcemanager.iotoperations.models.SourceSerializationFormat;
import com.azure.resourcemanager.iotoperations.models.TransformationSerializationFormat;
import java.util.Arrays;

/**
 * Samples for Dataflow CreateOrUpdate.
 */
public final class DataflowCreateOrUpdateSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/Dataflow_CreateOrUpdate_FilterToTopic.json
     */
    /**
     * Sample code: Dataflow_CreateOrUpdate_FilterToTopic.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        dataflowCreateOrUpdateFilterToTopic(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.dataflows()
            .define("mqtt-filter-to-topic")
            .withExistingDataflowProfile("rgiotoperations", "resource-name123", "resource-name123")
            .withProperties(
                new DataflowProperties().withMode(OperationalMode.ENABLED)
                    .withOperations(
                        Arrays.asList(
                            new DataflowOperation().withOperationType(OperationType.SOURCE)
                                .withName("source1")
                                .withSourceSettings(new DataflowSourceOperationSettings()
                                    .withEndpointRef("aio-builtin-broker-endpoint")
                                    .withDataSources(Arrays.asList("azure-iot-operations/data/thermostat"))),
                            new DataflowOperation().withOperationType(OperationType.BUILT_IN_TRANSFORMATION)
                                .withName("transformation1")
                                .withBuiltInTransformationSettings(new DataflowBuiltInTransformationSettings()
                                    .withFilter(Arrays
                                        .asList(new DataflowBuiltInTransformationFilter().withType(FilterType.FILTER)
                                            .withDescription("filter-datapoint")
                                            .withInputs(Arrays.asList("temperature.Value", "\"Tag 10\".Value"))
                                            .withExpression("$1 > 9000 && $2 >= 8000")))
                                    .withMap(Arrays.asList(new DataflowBuiltInTransformationMap()
                                        .withType(DataflowMappingType.PASS_THROUGH)
                                        .withInputs(Arrays.asList("*"))
                                        .withOutput("*")))),
                            new DataflowOperation().withOperationType(OperationType.DESTINATION)
                                .withName("destination1")
                                .withDestinationSettings(new DataflowDestinationOperationSettings()
                                    .withEndpointRef("aio-builtin-broker-endpoint")
                                    .withDataDestination("data/filtered/thermostat")))))
            .withExtendedLocation(new ExtendedLocation().withName(
                "/subscriptions/F8C729F9-DF9C-4743-848F-96EE433D8E53/resourceGroups/rgiotoperations/providers/Microsoft.ExtendedLocation/customLocations/resource-123")
                .withType(ExtendedLocationType.CUSTOM_LOCATION))
            .create();
    }

    /*
     * x-ms-original-file: 2026-12-01-preview/Dataflow_CreateOrUpdate_MaximumSet_Gen.json
     */
    /**
     * Sample code: Dataflow_CreateOrUpdate.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void dataflowCreateOrUpdate(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.dataflows()
            .define("resource-name123")
            .withExistingDataflowProfile("rgiotoperations", "resource-name123", "resource-name123")
            .withProperties(
                new DataflowProperties().withMode(OperationalMode.ENABLED)
                    .withRequestDiskPersistence(OperationalMode.DISABLED)
                    .withOperations(Arrays.asList(new DataflowOperation().withOperationType(OperationType.SOURCE)
                        .withName("knnafvkwoeakm")
                        .withSourceSettings(new DataflowSourceOperationSettings()
                            .withEndpointRef("iixotodhvhkkfcfyrkoveslqig")
                            .withAssetRef("zayyykwmckaocywdkohmu")
                            .withSerializationFormat(SourceSerializationFormat.JSON)
                            .withSchemaRef("pknmdzqll")
                            .withDataSources(Arrays.asList("chkkpymxhp")))
                        .withBuiltInTransformationSettings(new DataflowBuiltInTransformationSettings()
                            .withSerializationFormat(TransformationSerializationFormat.DELTA)
                            .withSchemaRef("mcdc")
                            .withDatasets(
                                Arrays.asList(new DataflowBuiltInTransformationDataset().withKey("fakeTokenPlaceholder")
                                    .withDescription("Lorem ipsum odor amet, consectetuer adipiscing elit.")
                                    .withSchemaRef("n")
                                    .withInputs(Arrays.asList("mosffpsslifkq"))
                                    .withExpression("aatbwomvflemsxialv")))
                            .withFilter(
                                Arrays.asList(new DataflowBuiltInTransformationFilter().withType(FilterType.FILTER)
                                    .withDescription("Lorem ipsum odor amet, consectetuer adipiscing elit.")
                                    .withInputs(Arrays.asList("sxmjkbntgb"))
                                    .withExpression("n")))
                            .withMap(Arrays.asList(
                                new DataflowBuiltInTransformationMap().withType(DataflowMappingType.NEW_PROPERTIES)
                                    .withDescription("Lorem ipsum odor amet, consectetuer adipiscing elit.")
                                    .withInputs(Arrays.asList("xsbxuk"))
                                    .withExpression("txoiltogsarwkzalsphvlmt")
                                    .withOutput("nvgtmkfl"))))
                        .withDestinationSettings(
                            new DataflowDestinationOperationSettings().withEndpointRef("kybkchnzimerguekuvqlqiqdvvrt")
                                .withDataDestination("cbrh")
                                .withHeaders(Arrays.asList(
                                    new DataflowDestinationAddIfNotPresentHeaderAction().withKey("fakeTokenPlaceholder")
                                        .withValue("trace-12345"),
                                    new DataflowDestinationRemoveHeaderAction().withKey("fakeTokenPlaceholder"),
                                    new DataflowDestinationAddOrReplaceHeaderAction().withKey("fakeTokenPlaceholder")
                                        .withValue("iot-operations")))))))
            .withExtendedLocation(new ExtendedLocation().withName(
                "/subscriptions/F8C729F9-DF9C-4743-848F-96EE433D8E53/resourceGroups/rgiotoperations/providers/Microsoft.ExtendedLocation/customLocations/resource-123")
                .withType(ExtendedLocationType.CUSTOM_LOCATION))
            .create();
    }

    /*
     * x-ms-original-file: 2026-12-01-preview/Dataflow_CreateOrUpdate_ComplexContextualization.json
     */
    /**
     * Sample code: Dataflow_CreateOrUpdate_ComplexContextualization.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void dataflowCreateOrUpdateComplexContextualization(
        com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.dataflows()
            .define("aio-to-adx-contexualized")
            .withExistingDataflowProfile("rgiotoperations", "resource-name123", "resource-name123")
            .withProperties(
                new DataflowProperties().withMode(OperationalMode.ENABLED)
                    .withOperations(Arrays.asList(
                        new DataflowOperation().withOperationType(OperationType.SOURCE)
                            .withName("source1")
                            .withSourceSettings(new DataflowSourceOperationSettings()
                                .withEndpointRef("aio-builtin-broker-endpoint")
                                .withDataSources(Arrays.asList("azure-iot-operations/data/thermostat"))),
                        new DataflowOperation().withOperationType(OperationType.BUILT_IN_TRANSFORMATION)
                            .withName("transformation1")
                            .withBuiltInTransformationSettings(new DataflowBuiltInTransformationSettings()
                                .withDatasets(Arrays
                                    .asList(new DataflowBuiltInTransformationDataset().withKey("fakeTokenPlaceholder")
                                        .withInputs(Arrays.asList("$source.country", "$context.country"))
                                        .withExpression("$1 == $2")))
                                .withMap(Arrays.asList(
                                    new DataflowBuiltInTransformationMap().withInputs(Arrays.asList("*"))
                                        .withOutput("*"),
                                    new DataflowBuiltInTransformationMap()
                                        .withInputs(Arrays.asList("$context(quality).*"))
                                        .withOutput("enriched.*")))),
                        new DataflowOperation().withOperationType(OperationType.DESTINATION)
                            .withName("destination1")
                            .withDestinationSettings(
                                new DataflowDestinationOperationSettings().withEndpointRef("adx-endpoint")
                                    .withDataDestination("mytable")))))
            .withExtendedLocation(new ExtendedLocation().withName(
                "/subscriptions/F8C729F9-DF9C-4743-848F-96EE433D8E53/resourceGroups/rgiotoperations/providers/Microsoft.ExtendedLocation/customLocations/resource-123")
                .withType(ExtendedLocationType.CUSTOM_LOCATION))
            .create();
    }

    /*
     * x-ms-original-file: 2026-12-01-preview/Dataflow_CreateOrUpdate_ComplexEventHub.json
     */
    /**
     * Sample code: Dataflow_CreateOrUpdate_ComplexEventHub.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        dataflowCreateOrUpdateComplexEventHub(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.dataflows()
            .define("aio-to-event-hub-transformed")
            .withExistingDataflowProfile("rgiotoperations", "resource-name123", "resource-name123")
            .withProperties(
                new DataflowProperties().withMode(OperationalMode.ENABLED)
                    .withOperations(
                        Arrays
                            .asList(
                                new DataflowOperation().withOperationType(OperationType.SOURCE)
                                    .withName("source1")
                                    .withSourceSettings(new DataflowSourceOperationSettings()
                                        .withEndpointRef("aio-builtin-broker-endpoint")
                                        .withDataSources(Arrays.asList("azure-iot-operations/data/thermostat"))),
                                new DataflowOperation().withOperationType(OperationType.BUILT_IN_TRANSFORMATION)
                                    .withBuiltInTransformationSettings(new DataflowBuiltInTransformationSettings()
                                        .withFilter(Arrays.asList(new DataflowBuiltInTransformationFilter()
                                            .withInputs(Arrays.asList("temperature.Value", "\"Tag 10\".Value"))
                                            .withExpression("$1 > 9000 && $2 >= 8000")))
                                        .withMap(Arrays.asList(
                                            new DataflowBuiltInTransformationMap().withInputs(Arrays.asList("*"))
                                                .withOutput("*"),
                                            new DataflowBuiltInTransformationMap()
                                                .withInputs(Arrays.asList("temperature.Value", "\"Tag 10\".Value"))
                                                .withExpression("($1+$2)/2")
                                                .withOutput("AvgTemp.Value"),
                                            new DataflowBuiltInTransformationMap().withInputs(Arrays.asList())
                                                .withExpression("true")
                                                .withOutput("dataflow-processed"),
                                            new DataflowBuiltInTransformationMap()
                                                .withInputs(Arrays.asList("temperature.SourceTimestamp"))
                                                .withExpression("")
                                                .withOutput(""),
                                            new DataflowBuiltInTransformationMap()
                                                .withInputs(Arrays.asList("\"Tag 10\""))
                                                .withExpression("")
                                                .withOutput("pressure"),
                                            new DataflowBuiltInTransformationMap()
                                                .withInputs(Arrays.asList("temperature.Value"))
                                                .withExpression("cToF($1)")
                                                .withOutput("temperatureF.Value"),
                                            new DataflowBuiltInTransformationMap()
                                                .withInputs(Arrays.asList("\"Tag 10\".Value"))
                                                .withExpression("scale ($1,0,10,0,100)")
                                                .withOutput("\"Scale Tag 10\".Value")))),
                                new DataflowOperation().withOperationType(OperationType.DESTINATION)
                                    .withName("destination1")
                                    .withDestinationSettings(
                                        new DataflowDestinationOperationSettings().withEndpointRef("event-hub-endpoint")
                                            .withDataDestination("myuniqueeventhub")))))
            .withExtendedLocation(new ExtendedLocation().withName(
                "/subscriptions/F8C729F9-DF9C-4743-848F-96EE433D8E53/resourceGroups/rgiotoperations/providers/Microsoft.ExtendedLocation/customLocations/resource-123")
                .withType(ExtendedLocationType.CUSTOM_LOCATION))
            .create();
    }

    /*
     * x-ms-original-file: 2026-12-01-preview/Dataflow_CreateOrUpdate_SimpleFabric.json
     */
    /**
     * Sample code: Dataflow_CreateOrUpdate_SimpleFabric.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        dataflowCreateOrUpdateSimpleFabric(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.dataflows()
            .define("aio-to-fabric")
            .withExistingDataflowProfile("rgiotoperations", "resource-name123", "resource-name123")
            .withProperties(
                new DataflowProperties().withMode(OperationalMode.ENABLED)
                    .withOperations(
                        Arrays
                            .asList(
                                new DataflowOperation().withOperationType(OperationType.SOURCE)
                                    .withName("source1")
                                    .withSourceSettings(new DataflowSourceOperationSettings()
                                        .withEndpointRef("aio-builtin-broker-endpoint")
                                        .withDataSources(Arrays.asList("azure-iot-operations/data/thermostat"))),
                                new DataflowOperation().withOperationType(OperationType.BUILT_IN_TRANSFORMATION)
                                    .withBuiltInTransformationSettings(new DataflowBuiltInTransformationSettings()
                                        .withSerializationFormat(TransformationSerializationFormat.PARQUET)
                                        .withSchemaRef("aio-sr://exampleNamespace/exmapleParquetSchema:1.0.0")),
                                new DataflowOperation().withOperationType(OperationType.DESTINATION)
                                    .withName("destination1")
                                    .withDestinationSettings(
                                        new DataflowDestinationOperationSettings().withEndpointRef("fabric-endpoint")
                                            .withDataDestination("telemetryTable")))))
            .withExtendedLocation(new ExtendedLocation().withName(
                "/subscriptions/F8C729F9-DF9C-4743-848F-96EE433D8E53/resourceGroups/rgiotoperations/providers/Microsoft.ExtendedLocation/customLocations/resource-123")
                .withType(ExtendedLocationType.CUSTOM_LOCATION))
            .create();
    }

    /*
     * x-ms-original-file: 2026-12-01-preview/Dataflow_CreateOrUpdate_SimpleEventGrid.json
     */
    /**
     * Sample code: Dataflow_CreateOrUpdate_SimpleEventGrid.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        dataflowCreateOrUpdateSimpleEventGrid(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.dataflows()
            .define("aio-to-event-grid")
            .withExistingDataflowProfile("rgiotoperations", "resource-name123", "resource-name123")
            .withProperties(new DataflowProperties().withMode(OperationalMode.ENABLED)
                .withOperations(Arrays.asList(
                    new DataflowOperation().withOperationType(OperationType.SOURCE)
                        .withName("source1")
                        .withSourceSettings(
                            new DataflowSourceOperationSettings().withEndpointRef("aio-builtin-broker-endpoint")
                                .withDataSources(Arrays.asList("thermostats/+/telemetry/temperature/#"))),
                    new DataflowOperation().withOperationType(OperationType.DESTINATION)
                        .withName("destination1")
                        .withDestinationSettings(
                            new DataflowDestinationOperationSettings().withEndpointRef("event-grid-endpoint")
                                .withDataDestination("factory/telemetry")))))
            .withExtendedLocation(new ExtendedLocation().withName(
                "/subscriptions/F8C729F9-DF9C-4743-848F-96EE433D8E53/resourceGroups/rgiotoperations/providers/Microsoft.ExtendedLocation/customLocations/resource-123")
                .withType(ExtendedLocationType.CUSTOM_LOCATION))
            .create();
    }
}
```

### Dataflow_Delete

```java
/**
 * Samples for Dataflow Delete.
 */
public final class DataflowDeleteSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/Dataflow_Delete_MaximumSet_Gen.json
     */
    /**
     * Sample code: Dataflow_Delete.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void dataflowDelete(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.dataflows()
            .delete("rgiotoperations", "resource-name123", "resource-name123", "resource-name123",
                com.azure.core.util.Context.NONE);
    }
}
```

### Dataflow_Get

```java
/**
 * Samples for Dataflow Get.
 */
public final class DataflowGetSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/Dataflow_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: Dataflow_Get.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void dataflowGet(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.dataflows()
            .getWithResponse("rgiotoperations", "resource-name123", "resource-name123", "resource-name123",
                com.azure.core.util.Context.NONE);
    }
}
```

### Dataflow_ListByResourceGroup

```java
/**
 * Samples for Dataflow ListByResourceGroup.
 */
public final class DataflowListByResourceGroupSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/Dataflow_ListByProfileResource_MaximumSet_Gen.json
     */
    /**
     * Sample code: Dataflow_ListByProfileResource.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        dataflowListByProfileResource(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.dataflows()
            .listByResourceGroup("rgiotoperations", "resource-name123", "resource-name123",
                com.azure.core.util.Context.NONE);
    }
}
```

### DataflowEndpoint_CreateOrUpdate

```java
import com.azure.resourcemanager.iotoperations.models.BatchingConfiguration;
import com.azure.resourcemanager.iotoperations.models.BrokerProtocolType;
import com.azure.resourcemanager.iotoperations.models.CloudEventAttributeType;
import com.azure.resourcemanager.iotoperations.models.DataExplorerAuthMethod;
import com.azure.resourcemanager.iotoperations.models.DataLakeStorageAuthMethod;
import com.azure.resourcemanager.iotoperations.models.DataflowEndpointAuthenticationAccessToken;
import com.azure.resourcemanager.iotoperations.models.DataflowEndpointAuthenticationSasl;
import com.azure.resourcemanager.iotoperations.models.DataflowEndpointAuthenticationSaslType;
import com.azure.resourcemanager.iotoperations.models.DataflowEndpointAuthenticationServiceAccountToken;
import com.azure.resourcemanager.iotoperations.models.DataflowEndpointAuthenticationSystemAssignedManagedIdentity;
import com.azure.resourcemanager.iotoperations.models.DataflowEndpointAuthenticationUserAssignedManagedIdentity;
import com.azure.resourcemanager.iotoperations.models.DataflowEndpointAuthenticationX509;
import com.azure.resourcemanager.iotoperations.models.DataflowEndpointDataExplorer;
import com.azure.resourcemanager.iotoperations.models.DataflowEndpointDataExplorerAuthentication;
import com.azure.resourcemanager.iotoperations.models.DataflowEndpointDataLakeStorage;
import com.azure.resourcemanager.iotoperations.models.DataflowEndpointDataLakeStorageAuthentication;
import com.azure.resourcemanager.iotoperations.models.DataflowEndpointFabricOneLake;
import com.azure.resourcemanager.iotoperations.models.DataflowEndpointFabricOneLakeAuthentication;
import com.azure.resourcemanager.iotoperations.models.DataflowEndpointFabricOneLakeNames;
import com.azure.resourcemanager.iotoperations.models.DataflowEndpointFabricPathType;
import com.azure.resourcemanager.iotoperations.models.DataflowEndpointHostType;
import com.azure.resourcemanager.iotoperations.models.DataflowEndpointKafka;
import com.azure.resourcemanager.iotoperations.models.DataflowEndpointKafkaAcks;
import com.azure.resourcemanager.iotoperations.models.DataflowEndpointKafkaAuthentication;
import com.azure.resourcemanager.iotoperations.models.DataflowEndpointKafkaBatching;
import com.azure.resourcemanager.iotoperations.models.DataflowEndpointKafkaCompression;
import com.azure.resourcemanager.iotoperations.models.DataflowEndpointKafkaPartitionStrategy;
import com.azure.resourcemanager.iotoperations.models.DataflowEndpointLocalStorage;
import com.azure.resourcemanager.iotoperations.models.DataflowEndpointMqtt;
import com.azure.resourcemanager.iotoperations.models.DataflowEndpointMqttAuthentication;
import com.azure.resourcemanager.iotoperations.models.DataflowEndpointOpenTelemetry;
import com.azure.resourcemanager.iotoperations.models.DataflowEndpointProperties;
import com.azure.resourcemanager.iotoperations.models.DataflowOpenTelemetryServiceAccountAuthentication;
import com.azure.resourcemanager.iotoperations.models.EndpointType;
import com.azure.resourcemanager.iotoperations.models.ExtendedLocation;
import com.azure.resourcemanager.iotoperations.models.ExtendedLocationType;
import com.azure.resourcemanager.iotoperations.models.FabricOneLakeAuthMethod;
import com.azure.resourcemanager.iotoperations.models.KafkaAuthMethod;
import com.azure.resourcemanager.iotoperations.models.MqttAuthMethod;
import com.azure.resourcemanager.iotoperations.models.MqttRetainType;
import com.azure.resourcemanager.iotoperations.models.OperationalMode;
import com.azure.resourcemanager.iotoperations.models.TlsProperties;

/**
 * Samples for DataflowEndpoint CreateOrUpdate.
 */
public final class DataflowEndpointCreateOrUpdateSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/DataflowEndpoint_CreateOrUpdate_EventGrid.json
     */
    /**
     * Sample code: DataflowEndpoint_CreateOrUpdate_EventGrid.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        dataflowEndpointCreateOrUpdateEventGrid(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.dataflowEndpoints()
            .define("event-grid-endpoint")
            .withExistingInstance("rgiotoperations", "resource-name123")
            .withProperties(new DataflowEndpointProperties().withEndpointType(EndpointType.MQTT)
                .withMqttSettings(new DataflowEndpointMqtt()
                    .withAuthentication(new DataflowEndpointMqttAuthentication()
                        .withMethod(MqttAuthMethod.SYSTEM_ASSIGNED_MANAGED_IDENTITY)
                        .withSystemAssignedManagedIdentitySettings(
                            new DataflowEndpointAuthenticationSystemAssignedManagedIdentity()))
                    .withHost("example.westeurope-1.ts.eventgrid.azure.net:8883")
                    .withTls(new TlsProperties().withMode(OperationalMode.ENABLED))))
            .withExtendedLocation(new ExtendedLocation().withName(
                "/subscriptions/F8C729F9-DF9C-4743-848F-96EE433D8E53/resourceGroups/rgiotoperations/providers/Microsoft.ExtendedLocation/customLocations/resource-123")
                .withType(ExtendedLocationType.CUSTOM_LOCATION))
            .create();
    }

    /*
     * x-ms-original-file: 2026-12-01-preview/DataflowEndpoint_CreateOrUpdate_ADLSv2.json
     */
    /**
     * Sample code: DataflowEndpoint_CreateOrUpdate_ADLSv2.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        dataflowEndpointCreateOrUpdateADLSv2(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.dataflowEndpoints()
            .define("adlsv2-endpoint")
            .withExistingInstance("rgiotoperations", "resource-name123")
            .withProperties(new DataflowEndpointProperties().withEndpointType(EndpointType.DATA_LAKE_STORAGE)
                .withDataLakeStorageSettings(
                    new DataflowEndpointDataLakeStorage()
                        .withAuthentication(
                            new DataflowEndpointDataLakeStorageAuthentication()
                                .withMethod(DataLakeStorageAuthMethod.ACCESS_TOKEN)
                                .withAccessTokenSettings(new DataflowEndpointAuthenticationAccessToken()
                                    .withSecretRef("fakeTokenPlaceholder")))
                        .withHost("example.blob.core.windows.net")))
            .withExtendedLocation(new ExtendedLocation().withName(
                "/subscriptions/F8C729F9-DF9C-4743-848F-96EE433D8E53/resourceGroups/rgiotoperations/providers/Microsoft.ExtendedLocation/customLocations/resource-123")
                .withType(ExtendedLocationType.CUSTOM_LOCATION))
            .create();
    }

    /*
     * x-ms-original-file: 2026-12-01-preview/DataflowEndpoint_CreateOrUpdate_EventHub.json
     */
    /**
     * Sample code: DataflowEndpoint_CreateOrUpdate_EventHub.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        dataflowEndpointCreateOrUpdateEventHub(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.dataflowEndpoints()
            .define("event-hub-endpoint")
            .withExistingInstance("rgiotoperations", "resource-name123")
            .withProperties(new DataflowEndpointProperties().withEndpointType(EndpointType.KAFKA)
                .withKafkaSettings(new DataflowEndpointKafka()
                    .withAuthentication(new DataflowEndpointKafkaAuthentication()
                        .withMethod(KafkaAuthMethod.SYSTEM_ASSIGNED_MANAGED_IDENTITY)
                        .withSystemAssignedManagedIdentitySettings(
                            new DataflowEndpointAuthenticationSystemAssignedManagedIdentity()))
                    .withConsumerGroupId("aiodataflows")
                    .withHost("example.servicebus.windows.net:9093")
                    .withTls(new TlsProperties().withMode(OperationalMode.ENABLED))))
            .withExtendedLocation(new ExtendedLocation().withName(
                "/subscriptions/F8C729F9-DF9C-4743-848F-96EE433D8E53/resourceGroups/rgiotoperations/providers/Microsoft.ExtendedLocation/customLocations/resource-123")
                .withType(ExtendedLocationType.CUSTOM_LOCATION))
            .create();
    }

    /*
     * x-ms-original-file: 2026-12-01-preview/DataflowEndpoint_CreateOrUpdate_MaximumSet_Gen.json
     */
    /**
     * Sample code: DataflowEndpoint_CreateOrUpdate.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        dataflowEndpointCreateOrUpdate(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.dataflowEndpoints()
            .define("resource-name123")
            .withExistingInstance("rgiotoperations", "resource-name123")
            .withProperties(
                new DataflowEndpointProperties().withEndpointType(EndpointType.DATA_EXPLORER)
                    .withHostType(DataflowEndpointHostType.FABRIC_RT)
                    .withDataExplorerSettings(
                        new DataflowEndpointDataExplorer()
                            .withAuthentication(
                                new DataflowEndpointDataExplorerAuthentication()
                                    .withMethod(DataExplorerAuthMethod.SYSTEM_ASSIGNED_MANAGED_IDENTITY)
                                    .withSystemAssignedManagedIdentitySettings(
                                        new DataflowEndpointAuthenticationSystemAssignedManagedIdentity()
                                            .withAudience("psxomrfbhoflycm"))
                                    .withUserAssignedManagedIdentitySettings(
                                        new DataflowEndpointAuthenticationUserAssignedManagedIdentity()
                                            .withClientId("fb90f267-8872-431a-a76a-a1cec5d3c4d2")
                                            .withScope("zop")
                                            .withTenantId("ed060aa2-71ff-4d3f-99c4-a9138356fdec")))
                            .withDatabase("yqcdpjsifm")
                            .withHost("<cluster>.<region>.kusto.windows.net")
                            .withBatching(new BatchingConfiguration().withLatencySeconds(9312).withMaxMessages(9028)))
                    .withDataLakeStorageSettings(
                        new DataflowEndpointDataLakeStorage()
                            .withAuthentication(new DataflowEndpointDataLakeStorageAuthentication()
                                .withMethod(DataLakeStorageAuthMethod.SYSTEM_ASSIGNED_MANAGED_IDENTITY)
                                .withAccessTokenSettings(new DataflowEndpointAuthenticationAccessToken()
                                    .withSecretRef("fakeTokenPlaceholder"))
                                .withSystemAssignedManagedIdentitySettings(
                                    new DataflowEndpointAuthenticationSystemAssignedManagedIdentity()
                                        .withAudience("psxomrfbhoflycm"))
                                .withUserAssignedManagedIdentitySettings(
                                    new DataflowEndpointAuthenticationUserAssignedManagedIdentity()
                                        .withClientId("fb90f267-8872-431a-a76a-a1cec5d3c4d2")
                                        .withScope("zop")
                                        .withTenantId("ed060aa2-71ff-4d3f-99c4-a9138356fdec")))
                            .withHost("<account>.blob.core.windows.net")
                            .withBatching(new BatchingConfiguration().withLatencySeconds(9312).withMaxMessages(9028)))
                    .withFabricOneLakeSettings(new DataflowEndpointFabricOneLake()
                        .withAuthentication(new DataflowEndpointFabricOneLakeAuthentication()
                            .withMethod(FabricOneLakeAuthMethod.SYSTEM_ASSIGNED_MANAGED_IDENTITY)
                            .withSystemAssignedManagedIdentitySettings(
                                new DataflowEndpointAuthenticationSystemAssignedManagedIdentity()
                                    .withAudience("psxomrfbhoflycm"))
                            .withUserAssignedManagedIdentitySettings(
                                new DataflowEndpointAuthenticationUserAssignedManagedIdentity()
                                    .withClientId("fb90f267-8872-431a-a76a-a1cec5d3c4d2")
                                    .withScope("zop")
                                    .withTenantId("ed060aa2-71ff-4d3f-99c4-a9138356fdec")))
                        .withNames(new DataflowEndpointFabricOneLakeNames().withLakehouseName("wpeathi")
                            .withWorkspaceName("nwgmitkbljztgms"))
                        .withOneLakePathType(DataflowEndpointFabricPathType.FILES)
                        .withHost("https://<host>.fabric.microsoft.com")
                        .withBatching(new BatchingConfiguration().withLatencySeconds(9312).withMaxMessages(9028)))
                    .withKafkaSettings(new DataflowEndpointKafka()
                        .withAuthentication(new DataflowEndpointKafkaAuthentication()
                            .withMethod(KafkaAuthMethod.SYSTEM_ASSIGNED_MANAGED_IDENTITY)
                            .withSystemAssignedManagedIdentitySettings(
                                new DataflowEndpointAuthenticationSystemAssignedManagedIdentity()
                                    .withAudience("psxomrfbhoflycm"))
                            .withUserAssignedManagedIdentitySettings(
                                new DataflowEndpointAuthenticationUserAssignedManagedIdentity()
                                    .withClientId("fb90f267-8872-431a-a76a-a1cec5d3c4d2")
                                    .withScope("zop")
                                    .withTenantId("ed060aa2-71ff-4d3f-99c4-a9138356fdec"))
                            .withSaslSettings(new DataflowEndpointAuthenticationSasl()
                                .withSaslType(DataflowEndpointAuthenticationSaslType.PLAIN)
                                .withSecretRef("fakeTokenPlaceholder"))
                            .withX509CertificateSettings(
                                new DataflowEndpointAuthenticationX509().withSecretRef("fakeTokenPlaceholder")))
                        .withConsumerGroupId("ukkzcjiyenhxokat")
                        .withHost("pwcqfiqclcgneolpewnyavoulbip")
                        .withBatching(new DataflowEndpointKafkaBatching().withMode(OperationalMode.ENABLED)
                            .withLatencyMs(3679)
                            .withMaxBytes(8887)
                            .withMaxMessages(2174))
                        .withCopyMqttProperties(OperationalMode.ENABLED)
                        .withCompression(DataflowEndpointKafkaCompression.NONE)
                        .withKafkaAcks(DataflowEndpointKafkaAcks.ZERO)
                        .withPartitionStrategy(DataflowEndpointKafkaPartitionStrategy.DEFAULT)
                        .withTls(new TlsProperties().withMode(OperationalMode.ENABLED)
                            .withTrustedCaCertificateConfigMapRef("tectjjvukvelsreihwadh"))
                        .withCloudEventAttributes(CloudEventAttributeType.fromString("PassThrough")))
                    .withLocalStorageSettings(
                        new DataflowEndpointLocalStorage().withPersistentVolumeClaimRef("jjwqwvd"))
                    .withMqttSettings(new DataflowEndpointMqtt()
                        .withAuthentication(new DataflowEndpointMqttAuthentication()
                            .withMethod(MqttAuthMethod.SYSTEM_ASSIGNED_MANAGED_IDENTITY)
                            .withSystemAssignedManagedIdentitySettings(
                                new DataflowEndpointAuthenticationSystemAssignedManagedIdentity()
                                    .withAudience("psxomrfbhoflycm"))
                            .withUserAssignedManagedIdentitySettings(
                                new DataflowEndpointAuthenticationUserAssignedManagedIdentity()
                                    .withClientId("fb90f267-8872-431a-a76a-a1cec5d3c4d2")
                                    .withScope("zop")
                                    .withTenantId("ed060aa2-71ff-4d3f-99c4-a9138356fdec"))
                            .withServiceAccountTokenSettings(new DataflowEndpointAuthenticationServiceAccountToken()
                                .withAudience("ejbklrbxgjaqleoycgpje"))
                            .withX509CertificateSettings(
                                new DataflowEndpointAuthenticationX509().withSecretRef("fakeTokenPlaceholder")))
                        .withClientIdPrefix("kkljsdxdirfhwxtkavldekeqhv")
                        .withHost("nyhnxqnbspstctl")
                        .withProtocol(BrokerProtocolType.MQTT)
                        .withKeepAliveSeconds(0)
                        .withRetain(MqttRetainType.KEEP)
                        .withMaxInflightMessages(0)
                        .withQos(1)
                        .withSessionExpirySeconds(0)
                        .withTls(new TlsProperties().withMode(OperationalMode.ENABLED)
                            .withTrustedCaCertificateConfigMapRef("tectjjvukvelsreihwadh"))
                        .withCloudEventAttributes(CloudEventAttributeType.fromString("PassThrough")))
                    .withOpenTelemetrySettings(new DataflowEndpointOpenTelemetry().withHost("otel-collector:4317")
                        .withBatching(new BatchingConfiguration().withLatencySeconds(30).withMaxMessages(1000))
                        .withTls(new TlsProperties().withMode(OperationalMode.ENABLED)
                            .withTrustedCaCertificateConfigMapRef("otel-ca-bundle"))
                        .withAuthentication(new DataflowOpenTelemetryServiceAccountAuthentication()
                            .withServiceAccountTokenSettings(new DataflowEndpointAuthenticationServiceAccountToken()
                                .withAudience("otel-collector")))))
            .withExtendedLocation(new ExtendedLocation().withName(
                "/subscriptions/F8C729F9-DF9C-4743-848F-96EE433D8E53/resourceGroups/rgiotoperations/providers/Microsoft.ExtendedLocation/customLocations/resource-123")
                .withType(ExtendedLocationType.CUSTOM_LOCATION))
            .create();
    }

    /*
     * x-ms-original-file: 2026-12-01-preview/DataflowEndpoint_CreateOrUpdate_ADX.json
     */
    /**
     * Sample code: DataflowEndpoint_CreateOrUpdate_ADX.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        dataflowEndpointCreateOrUpdateADX(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.dataflowEndpoints()
            .define("adx-endpoint")
            .withExistingInstance("rgiotoperations", "resource-name123")
            .withProperties(new DataflowEndpointProperties().withEndpointType(EndpointType.DATA_EXPLORER)
                .withDataExplorerSettings(new DataflowEndpointDataExplorer()
                    .withAuthentication(new DataflowEndpointDataExplorerAuthentication()
                        .withMethod(DataExplorerAuthMethod.SYSTEM_ASSIGNED_MANAGED_IDENTITY)
                        .withSystemAssignedManagedIdentitySettings(
                            new DataflowEndpointAuthenticationSystemAssignedManagedIdentity()))
                    .withDatabase("example-database")
                    .withHost("example.westeurope.kusto.windows.net")
                    .withBatching(new BatchingConfiguration().withLatencySeconds(9312).withMaxMessages(9028))))
            .withExtendedLocation(new ExtendedLocation().withName(
                "/subscriptions/F8C729F9-DF9C-4743-848F-96EE433D8E53/resourceGroups/rgiotoperations/providers/Microsoft.ExtendedLocation/customLocations/resource-123")
                .withType(ExtendedLocationType.CUSTOM_LOCATION))
            .create();
    }

    /*
     * x-ms-original-file: 2026-12-01-preview/DataflowEndpoint_CreateOrUpdate_Fabric.json
     */
    /**
     * Sample code: DataflowEndpoint_CreateOrUpdate_Fabric.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        dataflowEndpointCreateOrUpdateFabric(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.dataflowEndpoints()
            .define("fabric-endpoint")
            .withExistingInstance("rgiotoperations", "resource-name123")
            .withProperties(new DataflowEndpointProperties().withEndpointType(EndpointType.FABRIC_ONE_LAKE)
                .withFabricOneLakeSettings(new DataflowEndpointFabricOneLake()
                    .withAuthentication(new DataflowEndpointFabricOneLakeAuthentication()
                        .withMethod(FabricOneLakeAuthMethod.SYSTEM_ASSIGNED_MANAGED_IDENTITY)
                        .withSystemAssignedManagedIdentitySettings(
                            new DataflowEndpointAuthenticationSystemAssignedManagedIdentity()))
                    .withNames(new DataflowEndpointFabricOneLakeNames().withLakehouseName("example-lakehouse")
                        .withWorkspaceName("example-workspace"))
                    .withOneLakePathType(DataflowEndpointFabricPathType.TABLES)
                    .withHost("onelake.dfs.fabric.microsoft.com")))
            .withExtendedLocation(new ExtendedLocation().withName(
                "/subscriptions/F8C729F9-DF9C-4743-848F-96EE433D8E53/resourceGroups/rgiotoperations/providers/Microsoft.ExtendedLocation/customLocations/resource-123")
                .withType(ExtendedLocationType.CUSTOM_LOCATION))
            .create();
    }

    /*
     * x-ms-original-file: 2026-12-01-preview/DataflowEndpoint_CreateOrUpdate_LocalStorage.json
     */
    /**
     * Sample code: DataflowEndpoint_CreateOrUpdate_LocalStorage.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void dataflowEndpointCreateOrUpdateLocalStorage(
        com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.dataflowEndpoints()
            .define("local-storage-endpoint")
            .withExistingInstance("rgiotoperations", "resource-name123")
            .withProperties(new DataflowEndpointProperties().withEndpointType(EndpointType.LOCAL_STORAGE)
                .withLocalStorageSettings(
                    new DataflowEndpointLocalStorage().withPersistentVolumeClaimRef("example-pvc")))
            .withExtendedLocation(new ExtendedLocation().withName(
                "/subscriptions/F8C729F9-DF9C-4743-848F-96EE433D8E53/resourceGroups/rgiotoperations/providers/Microsoft.ExtendedLocation/customLocations/resource-123")
                .withType(ExtendedLocationType.CUSTOM_LOCATION))
            .create();
    }

    /*
     * x-ms-original-file: 2026-12-01-preview/DataflowEndpoint_CreateOrUpdate_AIO.json
     */
    /**
     * Sample code: DataflowEndpoint_CreateOrUpdate_AIO.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        dataflowEndpointCreateOrUpdateAIO(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.dataflowEndpoints()
            .define("aio-builtin-broker-endpoint")
            .withExistingInstance("rgiotoperations", "resource-name123")
            .withProperties(
                new DataflowEndpointProperties().withEndpointType(EndpointType.MQTT)
                    .withMqttSettings(new DataflowEndpointMqtt()
                        .withAuthentication(
                            new DataflowEndpointMqttAuthentication().withMethod(MqttAuthMethod.fromString("Kubernetes"))
                                .withServiceAccountTokenSettings(new DataflowEndpointAuthenticationServiceAccountToken()
                                    .withAudience("aio-internal")))
                        .withHost("aio-broker:18883")
                        .withTls(new TlsProperties().withMode(OperationalMode.ENABLED)
                            .withTrustedCaCertificateConfigMapRef("aio-ca-trust-bundle-test-only"))))
            .withExtendedLocation(new ExtendedLocation().withName(
                "/subscriptions/F8C729F9-DF9C-4743-848F-96EE433D8E53/resourceGroups/rgiotoperations/providers/Microsoft.ExtendedLocation/customLocations/resource-123")
                .withType(ExtendedLocationType.CUSTOM_LOCATION))
            .create();
    }

    /*
     * x-ms-original-file: 2026-12-01-preview/DataflowEndpoint_CreateOrUpdate_MQTT.json
     */
    /**
     * Sample code: DataflowEndpoint_CreateOrUpdate_MQTT.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        dataflowEndpointCreateOrUpdateMQTT(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.dataflowEndpoints()
            .define("generic-mqtt-broker-endpoint")
            .withExistingInstance("rgiotoperations", "resource-name123")
            .withProperties(new DataflowEndpointProperties().withEndpointType(EndpointType.MQTT)
                .withMqttSettings(new DataflowEndpointMqtt()
                    .withAuthentication(
                        new DataflowEndpointMqttAuthentication().withMethod(MqttAuthMethod.X509CERTIFICATE)
                            .withX509CertificateSettings(
                                new DataflowEndpointAuthenticationX509().withSecretRef("fakeTokenPlaceholder")))
                    .withClientIdPrefix("factory-gateway")
                    .withHost("example.broker.local:1883")
                    .withProtocol(BrokerProtocolType.WEB_SOCKETS)
                    .withKeepAliveSeconds(60)
                    .withRetain(MqttRetainType.KEEP)
                    .withMaxInflightMessages(100)
                    .withQos(1)
                    .withSessionExpirySeconds(3600)
                    .withTls(new TlsProperties().withMode(OperationalMode.DISABLED))))
            .withExtendedLocation(new ExtendedLocation().withName(
                "/subscriptions/F8C729F9-DF9C-4743-848F-96EE433D8E53/resourceGroups/rgiotoperations/providers/Microsoft.ExtendedLocation/customLocations/resource-123")
                .withType(ExtendedLocationType.CUSTOM_LOCATION))
            .create();
    }

    /*
     * x-ms-original-file: 2026-12-01-preview/DataflowEndpoint_CreateOrUpdate_Kafka.json
     */
    /**
     * Sample code: DataflowEndpoint_CreateOrUpdate_Kafka.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        dataflowEndpointCreateOrUpdateKafka(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.dataflowEndpoints()
            .define("generic-kafka-endpoint")
            .withExistingInstance("rgiotoperations", "resource-name123")
            .withProperties(new DataflowEndpointProperties().withEndpointType(EndpointType.KAFKA)
                .withKafkaSettings(new DataflowEndpointKafka()
                    .withAuthentication(new DataflowEndpointKafkaAuthentication().withMethod(KafkaAuthMethod.SASL)
                        .withSaslSettings(new DataflowEndpointAuthenticationSasl()
                            .withSaslType(DataflowEndpointAuthenticationSaslType.PLAIN)
                            .withSecretRef("fakeTokenPlaceholder")))
                    .withConsumerGroupId("dataflows")
                    .withHost("example.kafka.local:9093")
                    .withBatching(new DataflowEndpointKafkaBatching().withMode(OperationalMode.ENABLED)
                        .withLatencyMs(5)
                        .withMaxBytes(1000000)
                        .withMaxMessages(100000))
                    .withCopyMqttProperties(OperationalMode.ENABLED)
                    .withCompression(DataflowEndpointKafkaCompression.GZIP)
                    .withKafkaAcks(DataflowEndpointKafkaAcks.ALL)
                    .withPartitionStrategy(DataflowEndpointKafkaPartitionStrategy.DEFAULT)
                    .withTls(new TlsProperties().withMode(OperationalMode.ENABLED)
                        .withTrustedCaCertificateConfigMapRef("ca-certificates"))
                    .withCloudEventAttributes(CloudEventAttributeType.PROPAGATE)))
            .withExtendedLocation(new ExtendedLocation().withName(
                "/subscriptions/F8C729F9-DF9C-4743-848F-96EE433D8E53/resourceGroups/rgiotoperations/providers/Microsoft.ExtendedLocation/customLocations/resource-123")
                .withType(ExtendedLocationType.CUSTOM_LOCATION))
            .create();
    }
}
```

### DataflowEndpoint_Delete

```java
/**
 * Samples for DataflowEndpoint Delete.
 */
public final class DataflowEndpointDeleteSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/DataflowEndpoint_Delete_MaximumSet_Gen.json
     */
    /**
     * Sample code: DataflowEndpoint_Delete.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void dataflowEndpointDelete(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.dataflowEndpoints()
            .delete("rgiotoperations", "resource-name123", "resource-name123", com.azure.core.util.Context.NONE);
    }
}
```

### DataflowEndpoint_Get

```java
/**
 * Samples for DataflowEndpoint Get.
 */
public final class DataflowEndpointGetSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/DataflowEndpoint_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: DataflowEndpoint_Get.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void dataflowEndpointGet(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.dataflowEndpoints()
            .getWithResponse("rgiotoperations", "resource-name123", "resource-name123",
                com.azure.core.util.Context.NONE);
    }
}
```

### DataflowEndpoint_ListByResourceGroup

```java
/**
 * Samples for DataflowEndpoint ListByResourceGroup.
 */
public final class DataflowEndpointListByResourceGroupSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/DataflowEndpoint_ListByResourceGroup_MaximumSet_Gen.json
     */
    /**
     * Sample code: DataflowEndpoint_ListByResourceGroup.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        dataflowEndpointListByResourceGroup(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.dataflowEndpoints()
            .listByResourceGroup("rgiotoperations", "resource-name123", com.azure.core.util.Context.NONE);
    }
}
```

### DataflowGraph_CreateOrUpdate

```java
import com.azure.resourcemanager.iotoperations.models.DataflowGraphConnectionInput;
import com.azure.resourcemanager.iotoperations.models.DataflowGraphConnectionOutput;
import com.azure.resourcemanager.iotoperations.models.DataflowGraphConnectionSchemaSerializationFormat;
import com.azure.resourcemanager.iotoperations.models.DataflowGraphConnectionSchemaSettings;
import com.azure.resourcemanager.iotoperations.models.DataflowGraphDestinationAddIfNotPresentHeaderAction;
import com.azure.resourcemanager.iotoperations.models.DataflowGraphDestinationAddOrReplaceHeaderAction;
import com.azure.resourcemanager.iotoperations.models.DataflowGraphDestinationNode;
import com.azure.resourcemanager.iotoperations.models.DataflowGraphDestinationNodeSettings;
import com.azure.resourcemanager.iotoperations.models.DataflowGraphDestinationRemoveHeaderAction;
import com.azure.resourcemanager.iotoperations.models.DataflowGraphFileStore;
import com.azure.resourcemanager.iotoperations.models.DataflowGraphGraphNode;
import com.azure.resourcemanager.iotoperations.models.DataflowGraphGraphNodeConfiguration;
import com.azure.resourcemanager.iotoperations.models.DataflowGraphNodeConnection;
import com.azure.resourcemanager.iotoperations.models.DataflowGraphNodeGraphSettings;
import com.azure.resourcemanager.iotoperations.models.DataflowGraphProperties;
import com.azure.resourcemanager.iotoperations.models.DataflowGraphSourceNode;
import com.azure.resourcemanager.iotoperations.models.DataflowGraphSourceSettings;
import com.azure.resourcemanager.iotoperations.models.ExtendedLocation;
import com.azure.resourcemanager.iotoperations.models.ExtendedLocationType;
import com.azure.resourcemanager.iotoperations.models.OperationalMode;
import java.util.Arrays;

/**
 * Samples for DataflowGraph CreateOrUpdate.
 */
public final class DataflowGraphCreateOrUpdateSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/DataflowGraph_CreateOrUpdate_MaximumSet_Gen.json
     */
    /**
     * Sample code: DataflowGraph_CreateOrUpdate_MaximumSet.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        dataflowGraphCreateOrUpdateMaximumSet(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.dataflowGraphs()
            .define("resource-123")
            .withExistingDataflowProfile("rgiotoperations", "resource-123", "resource-123")
            .withProperties(
                new DataflowGraphProperties().withMode(OperationalMode.ENABLED)
                    .withRequestDiskPersistence(OperationalMode.ENABLED)
                    .withFileStores(Arrays.asList(
                        new DataflowGraphFileStore().withPersistentVolumeClaimRef("input-data")
                            .withSubPath("models")
                            .withId("models")
                            .withReadOnly(true),
                        new DataflowGraphFileStore().withPersistentVolumeClaimRef("output-data")
                            .withSubPath("results")
                            .withId("results")
                            .withReadOnly(false)))
                    .withNodes(
                        Arrays
                            .asList(
                                new DataflowGraphSourceNode().withName("temperature")
                                    .withSourceSettings(new DataflowGraphSourceSettings().withEndpointRef("default")
                                        .withDataSources(Arrays.asList("telemetry/temperature"))),
                                new DataflowGraphGraphNode().withName("my-graph")
                                    .withGraphSettings(new DataflowGraphNodeGraphSettings()
                                        .withRegistryEndpointRef("my-registry-endpoint")
                                        .withArtifact("my-wasm-module:1.4.3")
                                        .withConfiguration(Arrays.asList(
                                            new DataflowGraphGraphNodeConfiguration().withKey("fakeTokenPlaceholder")
                                                .withValue("value1"),
                                            new DataflowGraphGraphNodeConfiguration().withKey("fakeTokenPlaceholder")
                                                .withValue("value2")))),
                                new DataflowGraphDestinationNode().withName("alert")
                                    .withDestinationSettings(
                                        new DataflowGraphDestinationNodeSettings()
                                            .withEndpointRef("default")
                                            .withDataDestination("telemetry/temperature/alert")),
                                new DataflowGraphDestinationNode().withName("fabric")
                                    .withDestinationSettings(
                                        new DataflowGraphDestinationNodeSettings().withEndpointRef("fabric")
                                            .withDataDestination("my-table")
                                            .withHeaders(Arrays.asList(
                                                new DataflowGraphDestinationAddIfNotPresentHeaderAction().withKey(
                                                    "fakeTokenPlaceholder").withValue("trace-12345"),
                                                new DataflowGraphDestinationRemoveHeaderAction().withKey(
                                                    "fakeTokenPlaceholder"),
                                                new DataflowGraphDestinationAddOrReplaceHeaderAction()
                                                    .withKey("fakeTokenPlaceholder")
                                                    .withValue("iot-operations"))))))
                    .withNodeConnections(
                        Arrays
                            .asList(
                                new DataflowGraphNodeConnection()
                                    .withFrom(
                                        new DataflowGraphConnectionInput().withName("temperature")
                                            .withSchema(new DataflowGraphConnectionSchemaSettings()
                                                .withSerializationFormat(
                                                    DataflowGraphConnectionSchemaSerializationFormat.AVRO)
                                                .withSchemaRef("aio-sr://namespace/temperature:1")))
                                    .withTo(new DataflowGraphConnectionOutput().withName("my-graph")),
                                new DataflowGraphNodeConnection()
                                    .withFrom(
                                        new DataflowGraphConnectionInput().withName("my-graph.alert-output")
                                            .withSchema(new DataflowGraphConnectionSchemaSettings()
                                                .withSerializationFormat(
                                                    DataflowGraphConnectionSchemaSerializationFormat.AVRO)
                                                .withSchemaRef("aio-sr://namespace/alert:1")))
                                    .withTo(new DataflowGraphConnectionOutput().withName("fabric")),
                                new DataflowGraphNodeConnection()
                                    .withFrom(new DataflowGraphConnectionInput().withName("my-graph.normal-output")
                                        .withSchema(new DataflowGraphConnectionSchemaSettings()
                                            .withSerializationFormat(
                                                DataflowGraphConnectionSchemaSerializationFormat.AVRO)
                                            .withSchemaRef("aio-sr://namespace/alert:1")))
                                    .withTo(new DataflowGraphConnectionOutput().withName("fabric")))))
            .withExtendedLocation(new ExtendedLocation().withName(
                "/subscriptions/F8C729F9-DF9C-4743-848F-96EE433D8E53/resourceGroups/rgiotoperations/providers/Microsoft.ExtendedLocation/customLocations/resource-123")
                .withType(ExtendedLocationType.CUSTOM_LOCATION))
            .create();
    }
}
```

### DataflowGraph_Delete

```java
/**
 * Samples for DataflowGraph Delete.
 */
public final class DataflowGraphDeleteSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/DataflowGraph_Delete_MaximumSet_Gen.json
     */
    /**
     * Sample code: DataflowGraph_Delete_MaximumSet.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        dataflowGraphDeleteMaximumSet(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.dataflowGraphs()
            .delete("rgiotoperations", "resource-123", "resource-123", "resource-123",
                com.azure.core.util.Context.NONE);
    }
}
```

### DataflowGraph_Get

```java
/**
 * Samples for DataflowGraph Get.
 */
public final class DataflowGraphGetSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/DataflowGraph_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: DataflowGraph_Get_MaximumSet.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        dataflowGraphGetMaximumSet(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.dataflowGraphs()
            .getWithResponse("rgiotoperations", "resource-123", "resource-123", "resource-123",
                com.azure.core.util.Context.NONE);
    }
}
```

### DataflowGraph_ListByDataflowProfile

```java
/**
 * Samples for DataflowGraph ListByDataflowProfile.
 */
public final class DataflowGraphListByDataflowProfileSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/DataflowGraph_ListByDataflowProfile_MaximumSet_Gen.json
     */
    /**
     * Sample code: DataflowGraph_ListByDataflowProfile_MaximumSet.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void dataflowGraphListByDataflowProfileMaximumSet(
        com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.dataflowGraphs()
            .listByDataflowProfile("rgiotoperations", "resource-123", "resource-123", com.azure.core.util.Context.NONE);
    }
}
```

### DataflowProfile_CreateOrUpdate

```java
import com.azure.resourcemanager.iotoperations.models.DataflowProfileProperties;
import com.azure.resourcemanager.iotoperations.models.DiagnosticsLogs;
import com.azure.resourcemanager.iotoperations.models.ExtendedLocation;
import com.azure.resourcemanager.iotoperations.models.ExtendedLocationType;
import com.azure.resourcemanager.iotoperations.models.Metrics;
import com.azure.resourcemanager.iotoperations.models.ProfileDiagnostics;

/**
 * Samples for DataflowProfile CreateOrUpdate.
 */
public final class DataflowProfileCreateOrUpdateSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/DataflowProfile_CreateOrUpdate_MaximumSet_Gen.json
     */
    /**
     * Sample code: DataflowProfile_CreateOrUpdate.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        dataflowProfileCreateOrUpdate(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.dataflowProfiles()
            .define("resource-name123")
            .withExistingInstance("rgiotoperations", "resource-name123")
            .withProperties(new DataflowProfileProperties().withDiagnostics(
                new ProfileDiagnostics().withLogs(new DiagnosticsLogs().withLevel("rnmwokumdmebpmfxxxzvvjfdywotav"))
                    .withMetrics(new Metrics().withPrometheusPort(7581)))
                .withInstanceCount(14))
            .withExtendedLocation(new ExtendedLocation().withName(
                "/subscriptions/F8C729F9-DF9C-4743-848F-96EE433D8E53/resourceGroups/rgiotoperations/providers/Microsoft.ExtendedLocation/customLocations/resource-123")
                .withType(ExtendedLocationType.CUSTOM_LOCATION))
            .create();
    }

    /*
     * x-ms-original-file: 2026-12-01-preview/DataflowProfile_CreateOrUpdate_Minimal.json
     */
    /**
     * Sample code: DataflowProfile_CreateOrUpdate_Minimal.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        dataflowProfileCreateOrUpdateMinimal(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.dataflowProfiles()
            .define("aio-dataflowprofile")
            .withExistingInstance("rgiotoperations", "resource-name123")
            .withProperties(new DataflowProfileProperties().withInstanceCount(1))
            .withExtendedLocation(new ExtendedLocation().withName(
                "/subscriptions/F8C729F9-DF9C-4743-848F-96EE433D8E53/resourceGroups/rgiotoperations/providers/Microsoft.ExtendedLocation/customLocations/resource-123")
                .withType(ExtendedLocationType.CUSTOM_LOCATION))
            .create();
    }

    /*
     * x-ms-original-file: 2026-12-01-preview/DataflowProfile_CreateOrUpdate_Multi.json
     */
    /**
     * Sample code: DataflowProfile_CreateOrUpdate_Multi.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        dataflowProfileCreateOrUpdateMulti(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.dataflowProfiles()
            .define("aio-dataflowprofile")
            .withExistingInstance("rgiotoperations", "resource-name123")
            .withProperties(new DataflowProfileProperties().withInstanceCount(3))
            .withExtendedLocation(new ExtendedLocation().withName(
                "/subscriptions/F8C729F9-DF9C-4743-848F-96EE433D8E53/resourceGroups/rgiotoperations/providers/Microsoft.ExtendedLocation/customLocations/resource-123")
                .withType(ExtendedLocationType.CUSTOM_LOCATION))
            .create();
    }
}
```

### DataflowProfile_Delete

```java
/**
 * Samples for DataflowProfile Delete.
 */
public final class DataflowProfileDeleteSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/DataflowProfile_Delete_MaximumSet_Gen.json
     */
    /**
     * Sample code: DataflowProfile_Delete.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void dataflowProfileDelete(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.dataflowProfiles()
            .delete("rgiotoperations", "resource-name123", "resource-name123", com.azure.core.util.Context.NONE);
    }
}
```

### DataflowProfile_Get

```java
/**
 * Samples for DataflowProfile Get.
 */
public final class DataflowProfileGetSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/DataflowProfile_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: DataflowProfile_Get.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void dataflowProfileGet(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.dataflowProfiles()
            .getWithResponse("rgiotoperations", "resource-name123", "resource-name123",
                com.azure.core.util.Context.NONE);
    }
}
```

### DataflowProfile_ListByResourceGroup

```java
/**
 * Samples for DataflowProfile ListByResourceGroup.
 */
public final class DataflowProfileListByResourceGroupSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/DataflowProfile_ListByResourceGroup_MaximumSet_Gen.json
     */
    /**
     * Sample code: DataflowProfile_ListByResourceGroup.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        dataflowProfileListByResourceGroup(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.dataflowProfiles()
            .listByResourceGroup("rgiotoperations", "resource-name123", com.azure.core.util.Context.NONE);
    }
}
```

### EdgeRegistry_CreateOrUpdate

```java
import com.azure.resourcemanager.iotoperations.models.EdgeRegistryProperties;
import com.azure.resourcemanager.iotoperations.models.ExtendedLocation;
import com.azure.resourcemanager.iotoperations.models.ExtendedLocationType;

/**
 * Samples for EdgeRegistry CreateOrUpdate.
 */
public final class EdgeRegistryCreateOrUpdateSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/EdgeRegistry_CreateOrUpdate_MinimumSet_Gen.json
     */
    /**
     * Sample code: EdgeRegistry_CreateOrUpdate_MinimumSet.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        edgeRegistryCreateOrUpdateMinimumSet(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.edgeRegistries()
            .define("edge-registry")
            .withExistingInstance("rgiotoperations", "aio-instance")
            .withProperties(new EdgeRegistryProperties())
            .create();
    }

    /*
     * x-ms-original-file: 2026-12-01-preview/EdgeRegistry_CreateOrUpdate_MaximumSet_Gen.json
     */
    /**
     * Sample code: EdgeRegistry_CreateOrUpdate_MaximumSet.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        edgeRegistryCreateOrUpdateMaximumSet(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.edgeRegistries()
            .define("edge-registry")
            .withExistingInstance("rgiotoperations", "aio-instance")
            .withProperties(new EdgeRegistryProperties())
            .withExtendedLocation(new ExtendedLocation().withName(
                "/subscriptions/5ce7b0e2-8e44-4517-9151-43e3d7b6f985/resourceGroups/rgiotoperations/providers/Microsoft.ExtendedLocation/customLocations/aio-location")
                .withType(ExtendedLocationType.CUSTOM_LOCATION))
            .create();
    }
}
```

### EdgeRegistry_Delete

```java
/**
 * Samples for EdgeRegistry Delete.
 */
public final class EdgeRegistryDeleteSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/EdgeRegistry_Delete_MaximumSet_Gen.json
     */
    /**
     * Sample code: EdgeRegistry_Delete_MaximumSet.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        edgeRegistryDeleteMaximumSet(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.edgeRegistries()
            .delete("rgiotoperations", "aio-instance", "edge-registry", com.azure.core.util.Context.NONE);
    }
}
```

### EdgeRegistry_Get

```java
/**
 * Samples for EdgeRegistry Get.
 */
public final class EdgeRegistryGetSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/EdgeRegistry_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: EdgeRegistry_Get_MaximumSet.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void edgeRegistryGetMaximumSet(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.edgeRegistries()
            .getWithResponse("rgiotoperations", "aio-instance", "edge-registry", com.azure.core.util.Context.NONE);
    }
}
```

### EdgeRegistry_ListByInstanceResource

```java
/**
 * Samples for EdgeRegistry ListByInstanceResource.
 */
public final class EdgeRegistryListByInstanceResourceSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/EdgeRegistry_ListByInstanceResource_MaximumSet_Gen.json
     */
    /**
     * Sample code: EdgeRegistry_ListByInstanceResource_MaximumSet.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void edgeRegistryListByInstanceResourceMaximumSet(
        com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.edgeRegistries()
            .listByInstanceResource("rgiotoperations", "aio-instance", com.azure.core.util.Context.NONE);
    }
}
```

### Instance_CreateOrUpdate

```java
import com.azure.resourcemanager.iotoperations.models.AzureDeviceRegistryNamespaceRef;
import com.azure.resourcemanager.iotoperations.models.ExtendedLocation;
import com.azure.resourcemanager.iotoperations.models.ExtendedLocationType;
import com.azure.resourcemanager.iotoperations.models.InstanceFeature;
import com.azure.resourcemanager.iotoperations.models.InstanceFeatureMode;
import com.azure.resourcemanager.iotoperations.models.InstanceProperties;
import com.azure.resourcemanager.iotoperations.models.InstanceSku;
import com.azure.resourcemanager.iotoperations.models.InstanceSkuName;
import com.azure.resourcemanager.iotoperations.models.ManagedServiceIdentity;
import com.azure.resourcemanager.iotoperations.models.ManagedServiceIdentityType;
import com.azure.resourcemanager.iotoperations.models.OperationalMode;
import com.azure.resourcemanager.iotoperations.models.SchemaRegistryRef;
import com.azure.resourcemanager.iotoperations.models.SecretProviderClassRef;
import java.util.HashMap;
import java.util.Map;

/**
 * Samples for Instance CreateOrUpdate.
 */
public final class InstanceCreateOrUpdateSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/Instance_CreateOrUpdate_MaximumSet_Gen.json
     */
    /**
     * Sample code: Instance_CreateOrUpdate.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void instanceCreateOrUpdate(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.instances()
            .define("aio-instance")
            .withRegion("eastus2")
            .withExistingResourceGroup("rgiotoperations")
            .withExtendedLocation(new ExtendedLocation().withName(
                "/subscriptions/F8C729F9-DF9C-4743-848F-96EE433D8E53/resourceGroups/rgiotoperations/providers/Microsoft.ExtendedLocation/customLocations/resource-123")
                .withType(ExtendedLocationType.CUSTOM_LOCATION))
            .withTags(mapOf())
            .withProperties(new InstanceProperties().withDescription("kpqtgocs")
                .withSchemaRegistryRef(new SchemaRegistryRef().withResourceId(
                    "/subscriptions/0000000-0000-0000-0000-000000000000/resourceGroups/resourceGroup123/providers/Microsoft.DeviceRegistry/schemaRegistries/resource-name123"))
                .withDefaultSecretProviderClassRef(new SecretProviderClassRef().withResourceId(
                    "/subscriptions/F8C729F9-DF9C-4743-848F-96EE433D8E53/resourceGroups/rgiotoperations/providers/Microsoft.SecretSyncController/azureKeyVaultSecretProviderClasses/aio-default-spc"))
                .withFeatures(mapOf("preview-feature-x",
                    new InstanceFeature().withMode(InstanceFeatureMode.PREVIEW)
                        .withSettings(mapOf("setting-a", OperationalMode.ENABLED))))
                .withAdrNamespaceRef(new AzureDeviceRegistryNamespaceRef().withResourceId(
                    "/subscriptions/F8C729F9-DF9C-4743-848F-96EE433D8E53/resourceGroups/rgiotoperations/providers/Microsoft.DeviceRegistry/namespaces/aio-namespace")))
            .withIdentity(new ManagedServiceIdentity().withType(ManagedServiceIdentityType.NONE)
                .withUserAssignedIdentities(mapOf()))
            .withSku(new InstanceSku().withName(InstanceSkuName.STANDARD))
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

### Instance_Delete

```java
/**
 * Samples for Instance Delete.
 */
public final class InstanceDeleteSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/Instance_Delete_MaximumSet_Gen.json
     */
    /**
     * Sample code: Instance_Delete.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void instanceDelete(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.instances().delete("rgiotoperations", "aio-instance", com.azure.core.util.Context.NONE);
    }
}
```

### Instance_GetByResourceGroup

```java
/**
 * Samples for Instance GetByResourceGroup.
 */
public final class InstanceGetByResourceGroupSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/Instance_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: Instance_Get.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void instanceGet(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.instances()
            .getByResourceGroupWithResponse("rgiotoperations", "aio-instance", com.azure.core.util.Context.NONE);
    }
}
```

### Instance_List

```java
/**
 * Samples for Instance List.
 */
public final class InstanceListSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/Instance_ListBySubscription_MaximumSet_Gen.json
     */
    /**
     * Sample code: Instance_ListBySubscription.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        instanceListBySubscription(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.instances().list(com.azure.core.util.Context.NONE);
    }
}
```

### Instance_ListByResourceGroup

```java
/**
 * Samples for Instance ListByResourceGroup.
 */
public final class InstanceListByResourceGroupSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/Instance_ListByResourceGroup_MaximumSet_Gen.json
     */
    /**
     * Sample code: Instance_ListByResourceGroup.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        instanceListByResourceGroup(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.instances().listByResourceGroup("rgiotoperations", com.azure.core.util.Context.NONE);
    }
}
```

### Instance_Update

```java
import com.azure.resourcemanager.iotoperations.models.InstanceResource;
import com.azure.resourcemanager.iotoperations.models.ManagedServiceIdentity;
import com.azure.resourcemanager.iotoperations.models.ManagedServiceIdentityType;
import java.util.HashMap;
import java.util.Map;

/**
 * Samples for Instance Update.
 */
public final class InstanceUpdateSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/Instance_Update_MaximumSet_Gen.json
     */
    /**
     * Sample code: Instance_Update.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void instanceUpdate(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        InstanceResource resource = manager.instances()
            .getByResourceGroupWithResponse("rgiotoperations", "aio-instance", com.azure.core.util.Context.NONE)
            .getValue();
        resource.update()
            .withTags(mapOf())
            .withIdentity(new ManagedServiceIdentity().withType(ManagedServiceIdentityType.NONE)
                .withUserAssignedIdentities(mapOf()))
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

### McpAuthorizationPolicy_CreateOrUpdate

```java
import com.azure.resourcemanager.iotoperations.models.ExtendedLocation;
import com.azure.resourcemanager.iotoperations.models.ExtendedLocationType;
import com.azure.resourcemanager.iotoperations.models.McpAuthorizationAction;
import com.azure.resourcemanager.iotoperations.models.McpAuthorizationPolicyProperties;
import com.azure.resourcemanager.iotoperations.models.McpAuthorizationPolicyRule;
import com.azure.resourcemanager.iotoperations.models.McpAuthorizationRolePrincipal;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * Samples for McpAuthorizationPolicy CreateOrUpdate.
 */
public final class McpAuthorizationPolicyCreateOrUpdateSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/McpAuthorizationPolicy_CreateOrUpdate_MaximumSet_Gen.json
     */
    /**
     * Sample code: McpAuthorizationPolicy_CreateOrUpdate_MaximumSet.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void mcpAuthorizationPolicyCreateOrUpdateMaximumSet(
        com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.mcpAuthorizationPolicies()
            .define("resource-123")
            .withExistingInstance("rgiotoperations", "resource-123")
            .withProperties(new McpAuthorizationPolicyProperties().withPolicies(
                Arrays.asList(new McpAuthorizationPolicyRule().withAction(McpAuthorizationAction.TOOL_CALL)
                    .withPrincipal(new McpAuthorizationRolePrincipal().withRole("Reader"))
                    .withResources(Arrays.asList("list_assets", "get_asset"))
                    .withContext(mapOf()))))
            .withExtendedLocation(new ExtendedLocation().withName(
                "/subscriptions/F8C729F9-DF9C-4743-848F-96EE433D8E53/resourceGroups/rgiotoperations/providers/Microsoft.ExtendedLocation/customLocations/resource-123")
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

### McpAuthorizationPolicy_Delete

```java
/**
 * Samples for McpAuthorizationPolicy Delete.
 */
public final class McpAuthorizationPolicyDeleteSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/McpAuthorizationPolicy_Delete_MaximumSet_Gen.json
     */
    /**
     * Sample code: McpAuthorizationPolicy_Delete_MaximumSet.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        mcpAuthorizationPolicyDeleteMaximumSet(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.mcpAuthorizationPolicies()
            .delete("rgiotoperations", "resource-123", "resource-123", com.azure.core.util.Context.NONE);
    }
}
```

### McpAuthorizationPolicy_Get

```java
/**
 * Samples for McpAuthorizationPolicy Get.
 */
public final class McpAuthorizationPolicyGetSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/McpAuthorizationPolicy_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: McpAuthorizationPolicy_Get_MaximumSet.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        mcpAuthorizationPolicyGetMaximumSet(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.mcpAuthorizationPolicies()
            .getWithResponse("rgiotoperations", "resource-123", "resource-123", com.azure.core.util.Context.NONE);
    }
}
```

### McpAuthorizationPolicy_ListByInstanceResource

```java
/**
 * Samples for McpAuthorizationPolicy ListByInstanceResource.
 */
public final class McpAuthorizationPolicyListByInstanceResourceSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/McpAuthorizationPolicy_ListByInstanceResource_MaximumSet_Gen.json
     */
    /**
     * Sample code: McpAuthorizationPolicy_ListByInstanceResource_MaximumSet.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void mcpAuthorizationPolicyListByInstanceResourceMaximumSet(
        com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.mcpAuthorizationPolicies()
            .listByInstanceResource("rgiotoperations", "resource-123", com.azure.core.util.Context.NONE);
    }
}
```

### McpGateway_CreateOrUpdate

```java
import com.azure.resourcemanager.iotoperations.models.BrokerAuthenticatorMethodSat;
import com.azure.resourcemanager.iotoperations.models.CertManagerCertificateSpec;
import com.azure.resourcemanager.iotoperations.models.CertManagerIssuerKind;
import com.azure.resourcemanager.iotoperations.models.CertManagerIssuerRef;
import com.azure.resourcemanager.iotoperations.models.CertManagerPrivateKey;
import com.azure.resourcemanager.iotoperations.models.McpGatewayAuthentication;
import com.azure.resourcemanager.iotoperations.models.McpGatewayEndpoint;
import com.azure.resourcemanager.iotoperations.models.McpGatewayProperties;
import com.azure.resourcemanager.iotoperations.models.PrivateKeyAlgorithm;
import com.azure.resourcemanager.iotoperations.models.PrivateKeyRotationPolicy;
import com.azure.resourcemanager.iotoperations.models.SanForCert;
import com.azure.resourcemanager.iotoperations.models.ServiceAccountTokenMethod;
import com.azure.resourcemanager.iotoperations.models.TlsCertMethod;
import com.azure.resourcemanager.iotoperations.models.TlsCertMethodMode;
import com.azure.resourcemanager.iotoperations.models.X509ManualCertificate;
import java.util.Arrays;

/**
 * Samples for McpGateway CreateOrUpdate.
 */
public final class McpGatewayCreateOrUpdateSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/McpGateway_CreateOrUpdate_Manual.json
     */
    /**
     * Sample code: McpGateway_CreateOrUpdate_Manual.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        mcpGatewayCreateOrUpdateManual(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.mcpGateways()
            .define("customer-gateway")
            .withExistingInstance("rgiotoperations", "my-aio-instance")
            .withProperties(new McpGatewayProperties().withEndpoint(new McpGatewayEndpoint().withServicePort(443)
                .withAuthentication(
                    new McpGatewayAuthentication().withMethod(ServiceAccountTokenMethod.SERVICE_ACCOUNT_TOKEN)
                        .withServiceAccountTokenSettings(new BrokerAuthenticatorMethodSat()
                            .withAudiences(Arrays.asList("aio-mcp-frontend", "customer-mcp-client"))))
                .withTls(new TlsCertMethod().withMode(TlsCertMethodMode.MANUAL)
                    .withManual(new X509ManualCertificate().withSecretRef("fakeTokenPlaceholder")))))
            .create();
    }

    /*
     * x-ms-original-file: 2026-12-01-preview/McpGateway_CreateOrUpdate_Automatic.json
     */
    /**
     * Sample code: McpGateway_CreateOrUpdate_Automatic.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        mcpGatewayCreateOrUpdateAutomatic(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.mcpGateways()
            .define("default")
            .withExistingInstance("rgiotoperations", "my-aio-instance")
            .withProperties(new McpGatewayProperties().withEndpoint(new McpGatewayEndpoint()
                .withAuthentication(
                    new McpGatewayAuthentication().withMethod(ServiceAccountTokenMethod.SERVICE_ACCOUNT_TOKEN)
                        .withServiceAccountTokenSettings(
                            new BrokerAuthenticatorMethodSat().withAudiences(Arrays.asList("aio-mcp-frontend"))))
                .withTls(new TlsCertMethod().withMode(TlsCertMethodMode.AUTOMATIC)
                    .withCertManagerCertificateSpec(new CertManagerCertificateSpec().withDuration("720h")
                        .withSecretName("fakeTokenPlaceholder")
                        .withRenewBefore("240h")
                        .withIssuerRef(new CertManagerIssuerRef().withKind(CertManagerIssuerKind.ISSUER)
                            .withName("customer-issuer"))
                        .withPrivateKey(new CertManagerPrivateKey().withAlgorithm(PrivateKeyAlgorithm.EC256)
                            .withRotationPolicy(PrivateKeyRotationPolicy.ALWAYS))
                        .withSan(new SanForCert().withDns(Arrays.asList("mcp.example.com")).withIp(Arrays.asList()))))))
            .create();
    }
}
```

### McpGateway_Delete

```java
/**
 * Samples for McpGateway Delete.
 */
public final class McpGatewayDeleteSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/McpGateway_Delete.json
     */
    /**
     * Sample code: McpGateway_Delete.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void mcpGatewayDelete(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.mcpGateways().delete("rgiotoperations", "my-aio-instance", "default", com.azure.core.util.Context.NONE);
    }
}
```

### McpGateway_Get

```java
/**
 * Samples for McpGateway Get.
 */
public final class McpGatewayGetSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/McpGateway_Get.json
     */
    /**
     * Sample code: McpGateway_Get.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void mcpGatewayGet(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.mcpGateways()
            .getWithResponse("rgiotoperations", "my-aio-instance", "default", com.azure.core.util.Context.NONE);
    }
}
```

### McpGateway_ListByInstanceResource

```java
/**
 * Samples for McpGateway ListByInstanceResource.
 */
public final class McpGatewayListByInstanceResourceSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/McpGateway_ListByInstanceResource.json
     */
    /**
     * Sample code: McpGateway_ListByInstanceResource.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        mcpGatewayListByInstanceResource(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.mcpGateways()
            .listByInstanceResource("rgiotoperations", "my-aio-instance", com.azure.core.util.Context.NONE);
    }
}
```

### McpServerConnection_CreateOrUpdate

```java
import com.azure.resourcemanager.iotoperations.models.ExtendedLocation;
import com.azure.resourcemanager.iotoperations.models.ExtendedLocationType;
import com.azure.resourcemanager.iotoperations.models.McpAuthorizationPolicyReference;
import com.azure.resourcemanager.iotoperations.models.McpServerConnectionAuthentication;
import com.azure.resourcemanager.iotoperations.models.McpServerConnectionDisabledAuthorization;
import com.azure.resourcemanager.iotoperations.models.McpServerConnectionPolicyBasedAuthorization;
import com.azure.resourcemanager.iotoperations.models.McpServerConnectionProperties;
import com.azure.resourcemanager.iotoperations.models.McpServerConnectionService;
import com.azure.resourcemanager.iotoperations.models.McpServerConnectionServiceAccountTokenSettings;
import com.azure.resourcemanager.iotoperations.models.ServiceAccountTokenMethod;

/**
 * Samples for McpServerConnection CreateOrUpdate.
 */
public final class McpServerConnectionCreateOrUpdateSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/McpServerConnection_CreateOrUpdate_MaximumSet_Gen.json
     */
    /**
     * Sample code: McpServerConnection_CreateOrUpdate_MaximumSet.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void mcpServerConnectionCreateOrUpdateMaximumSet(
        com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.mcpServerConnections()
            .define("resource-123")
            .withExistingInstance("rgiotoperations", "resource-123")
            .withProperties(
                new McpServerConnectionProperties()
                    .withService(new McpServerConnectionService().withName("aio-mcp")
                        .withNamespace("azure-iot-operations")
                        .withPort(443)
                        .withPath("/mcp"))
                    .withTrustedCaCertificateConfigMapRef("aio-trust-bundle-ca")
                    .withMcpProtocolVersion("2026-07-28")
                    .withAuthentication(new McpServerConnectionAuthentication()
                        .withMethod(ServiceAccountTokenMethod.SERVICE_ACCOUNT_TOKEN)
                        .withServiceAccountTokenSettings(
                            new McpServerConnectionServiceAccountTokenSettings().withAudience("aio-internal")))
                    .withAuthorization(new McpServerConnectionPolicyBasedAuthorization()
                        .withPolicyRef(new McpAuthorizationPolicyReference().withName("aio-mcp-policy-v1"))))
            .withExtendedLocation(new ExtendedLocation().withName(
                "/subscriptions/F8C729F9-DF9C-4743-848F-96EE433D8E53/resourceGroups/rgiotoperations/providers/Microsoft.ExtendedLocation/customLocations/resource-123")
                .withType(ExtendedLocationType.CUSTOM_LOCATION))
            .create();
    }

    /*
     * x-ms-original-file: 2026-12-01-preview/McpServerConnection_CreateOrUpdate_Minimal.json
     */
    /**
     * Sample code: McpServerConnection_CreateOrUpdate_Minimal.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        mcpServerConnectionCreateOrUpdateMinimal(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.mcpServerConnections()
            .define("resource-123")
            .withExistingInstance("rgiotoperations", "resource-123")
            .withProperties(
                new McpServerConnectionProperties().withService(new McpServerConnectionService().withName("aio-mcp"))
                    .withAuthorization(new McpServerConnectionDisabledAuthorization()))
            .withExtendedLocation(new ExtendedLocation().withName(
                "/subscriptions/F8C729F9-DF9C-4743-848F-96EE433D8E53/resourceGroups/rgiotoperations/providers/Microsoft.ExtendedLocation/customLocations/resource-123")
                .withType(ExtendedLocationType.CUSTOM_LOCATION))
            .create();
    }
}
```

### McpServerConnection_Delete

```java
/**
 * Samples for McpServerConnection Delete.
 */
public final class McpServerConnectionDeleteSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/McpServerConnection_Delete_MaximumSet_Gen.json
     */
    /**
     * Sample code: McpServerConnection_Delete_MaximumSet.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        mcpServerConnectionDeleteMaximumSet(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.mcpServerConnections()
            .delete("rgiotoperations", "resource-123", "resource-123", com.azure.core.util.Context.NONE);
    }
}
```

### McpServerConnection_Get

```java
/**
 * Samples for McpServerConnection Get.
 */
public final class McpServerConnectionGetSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/McpServerConnection_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: McpServerConnection_Get_MaximumSet.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        mcpServerConnectionGetMaximumSet(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.mcpServerConnections()
            .getWithResponse("rgiotoperations", "resource-123", "resource-123", com.azure.core.util.Context.NONE);
    }
}
```

### McpServerConnection_ListByInstanceResource

```java
/**
 * Samples for McpServerConnection ListByInstanceResource.
 */
public final class McpServerConnectionListByInstanceResourceSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/McpServerConnection_ListByInstanceResource_MaximumSet_Gen.json
     */
    /**
     * Sample code: McpServerConnection_ListByInstanceResource_MaximumSet.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void mcpServerConnectionListByInstanceResourceMaximumSet(
        com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.mcpServerConnections()
            .listByInstanceResource("rgiotoperations", "resource-123", com.azure.core.util.Context.NONE);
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
     * x-ms-original-file: 2026-12-01-preview/Operations_List_MaximumSet_Gen.json
     */
    /**
     * Sample code: Operations_List.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void operationsList(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.operations().list(com.azure.core.util.Context.NONE);
    }
}
```

### RegistryEndpoint_CreateOrUpdate

```java
import com.azure.resourcemanager.iotoperations.models.ExtendedLocation;
import com.azure.resourcemanager.iotoperations.models.ExtendedLocationType;
import com.azure.resourcemanager.iotoperations.models.RegistryEndpointProperties;
import com.azure.resourcemanager.iotoperations.models.RegistryEndpointTrustedSigningKeyConfigMap;
import com.azure.resourcemanager.iotoperations.models.RegistryEndpointTrustedSigningKeySecret;
import com.azure.resourcemanager.iotoperations.models.RegistryEndpointUserAssignedIdentityAuthentication;
import com.azure.resourcemanager.iotoperations.models.RegistryEndpointUserAssignedManagedIdentitySettings;
import java.util.Arrays;

/**
 * Samples for RegistryEndpoint CreateOrUpdate.
 */
public final class RegistryEndpointCreateOrUpdateSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/RegistryEndpoint_CreateOrUpdate_MaximumSet_Gen.json
     */
    /**
     * Sample code: RegistryEndpoint_CreateOrUpdate_MaximumSet.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        registryEndpointCreateOrUpdateMaximumSet(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.registryEndpoints()
            .define("resource-123")
            .withExistingInstance("rgiotoperations", "resource-123")
            .withProperties(new RegistryEndpointProperties().withHost("contoso.azurecr.io")
                .withAuthentication(new RegistryEndpointUserAssignedIdentityAuthentication()
                    .withUserAssignedManagedIdentitySettings(new RegistryEndpointUserAssignedManagedIdentitySettings()
                        .withClientId("fb90f267-8872-431a-a76a-a1cec5d3c4d2")
                        .withScope("https://management.azure.com/.default")
                        .withTenantId("ed060aa2-71ff-4d3f-99c4-a9138356fdec")))
                .withCodeSigningCas(
                    Arrays.asList(new RegistryEndpointTrustedSigningKeySecret().withSecretRef("fakeTokenPlaceholder"),
                        new RegistryEndpointTrustedSigningKeyConfigMap().withConfigMapRef("my-configmap"))))
            .withExtendedLocation(new ExtendedLocation().withName(
                "/subscriptions/F8C729F9-DF9C-4743-848F-96EE433D8E53/resourceGroups/rgiotoperations/providers/Microsoft.ExtendedLocation/customLocations/resource-123")
                .withType(ExtendedLocationType.CUSTOM_LOCATION))
            .create();
    }
}
```

### RegistryEndpoint_Delete

```java
/**
 * Samples for RegistryEndpoint Delete.
 */
public final class RegistryEndpointDeleteSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/RegistryEndpoint_Delete_MaximumSet_Gen.json
     */
    /**
     * Sample code: RegistryEndpoint_Delete_MaximumSet.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        registryEndpointDeleteMaximumSet(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.registryEndpoints()
            .delete("rgiotoperations", "resource-123", "resource-123", com.azure.core.util.Context.NONE);
    }
}
```

### RegistryEndpoint_Get

```java
/**
 * Samples for RegistryEndpoint Get.
 */
public final class RegistryEndpointGetSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/RegistryEndpoint_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: RegistryEndpoint_Get_MaximumSet.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void
        registryEndpointGetMaximumSet(com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.registryEndpoints()
            .getWithResponse("rgiotoperations", "resource-123", "resource-123", com.azure.core.util.Context.NONE);
    }
}
```

### RegistryEndpoint_ListByInstanceResource

```java
/**
 * Samples for RegistryEndpoint ListByInstanceResource.
 */
public final class RegistryEndpointListByInstanceResourceSamples {
    /*
     * x-ms-original-file: 2026-12-01-preview/RegistryEndpoint_ListByInstanceResource_MaximumSet_Gen.json
     */
    /**
     * Sample code: RegistryEndpoint_ListByInstanceResource_MaximumSet.
     * 
     * @param manager Entry point to IoTOperationsManager.
     */
    public static void registryEndpointListByInstanceResourceMaximumSet(
        com.azure.resourcemanager.iotoperations.IoTOperationsManager manager) {
        manager.registryEndpoints()
            .listByInstanceResource("rgiotoperations", "resource-123", com.azure.core.util.Context.NONE);
    }
}
```

