# Release History

## 1.4.0-beta.1 (Unreleased)

### Features Added

### Breaking Changes

### Bugs Fixed

### Other Changes

## 1.3.0 (2026-10-02)

- Azure Resource Manager IoT Operations client library for Java. This package contains Microsoft Azure SDK for IoT Operations Management SDK. Microsoft.IoTOperations Resource Provider management API. Package api-version 2026-10-01. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Features Added

* `models.DataflowGraphDestinationSchemaSerializationFormat` was added

* `models.InstanceSku` was added

* `models.DataflowGraphDestinationSchemaSettings` was added

* `models.InstanceSkuName` was added

#### `models.InstanceResource` was modified

* `sku()` was added

#### `models.InstanceResource$Definition` was modified

* `withSku(models.InstanceSku)` was added

#### `models.DataflowGraphDestinationNodeSettings` was modified

* `outputSchemaSettings()` was added
* `withOutputSchemaSettings(models.DataflowGraphDestinationSchemaSettings)` was added

## 1.2.0 (2026-07-28)

- Azure Resource Manager IoT Operations client library for Java. This package contains Microsoft Azure SDK for IoT Operations Management SDK. Microsoft.IoTOperations Resource Provider management API. Package api-version 2026-07-01. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Features Added

* `models.HighPriorityMessagesBackpressureHandling` was added

* `models.AkriConnectorTemplateExecAction` was added

* `models.AkriConnectorTemplateReadinessProbe` was added

#### `models.BrokerProperties` was modified

* `withHighPriorityMessagesBackpressureHandling(models.HighPriorityMessagesBackpressureHandling)` was added
* `highPriorityMessagesBackpressureHandling()` was added

#### `models.AkriConnectorTemplateRuntimeImageConfigurationSettings` was modified

* `readinessProbe()` was added
* `withReadinessProbe(models.AkriConnectorTemplateReadinessProbe)` was added

## 1.1.0 (2026-04-09)

- Azure Resource Manager IoT Operations client library for Java. This package contains Microsoft Azure SDK for IoT Operations Management SDK. Microsoft.IoTOperations Resource Provider management API. Package api-version 2026-03-01. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Breaking Changes

#### `models.DataflowEndpointLocalStorage` was modified

* `validate()` was removed

#### `models.DataflowEndpointDataExplorer` was modified

* `validate()` was removed

#### `models.BrokerAuthenticatorMethodCustom` was modified

* `validate()` was removed

#### `models.Frontend` was modified

* `validate()` was removed

#### `models.DataflowEndpointAuthenticationAccessToken` was modified

* `validate()` was removed

#### `models.OperationDisplay` was modified

* `validate()` was removed

#### `models.Traces` was modified

* `validate()` was removed

#### `models.DataflowBuiltInTransformationMap` was modified

* `validate()` was removed

#### `models.DataflowEndpointKafkaAuthentication` was modified

* `validate()` was removed

#### `models.BrokerAuthenticatorCustomAuth` was modified

* `validate()` was removed

#### `models.SelfCheck` was modified

* `validate()` was removed

#### `models.BrokerProperties` was modified

* `validate()` was removed

#### `models.DiagnosticsLogs` was modified

* `validate()` was removed

#### `models.AuthorizationRule` was modified

* `validate()` was removed

#### `models.DataflowEndpointAuthenticationServiceAccountToken` was modified

* `validate()` was removed

#### `models.ClientConfig` was modified

* `validate()` was removed

#### `models.DataflowEndpointAuthenticationX509` was modified

* `validate()` was removed

#### `models.DataflowEndpointFabricOneLakeNames` was modified

* `validate()` was removed

#### `models.AdvancedSettings` was modified

* `validate()` was removed

#### `models.DataflowSourceOperationSettings` was modified

* `validate()` was removed

#### `models.DataflowEndpointAuthenticationSasl` was modified

* `validate()` was removed

#### `models.DataflowEndpointFabricOneLakeAuthentication` was modified

* `validate()` was removed

#### `models.DataflowEndpointDataLakeStorage` was modified

* `validate()` was removed

#### `models.BrokerAuthenticatorMethods` was modified

* `validate()` was removed

#### `models.ListenerPort` was modified

* `validate()` was removed

#### `models.SelfTracing` was modified

* `validate()` was removed

#### `models.TlsProperties` was modified

* `validate()` was removed

#### `models.BrokerResourceRule` was modified

* `validate()` was removed

#### `models.BatchingConfiguration` was modified

* `validate()` was removed

#### `models.DiskBackedMessageBuffer` was modified

* `validate()` was removed

#### `models.CertManagerCertificateSpec` was modified

* `validate()` was removed

#### `models.CertManagerIssuerRef` was modified

* `validate()` was removed

#### `models.SubscriberQueueLimit` was modified

* `validate()` was removed

#### `models.BrokerAuthenticatorMethodX509` was modified

* `validate()` was removed

#### `models.DataflowDestinationOperationSettings` was modified

* `validate()` was removed

#### `models.VolumeClaimResourceRequirements` was modified

* `validate()` was removed

#### `models.DataflowBuiltInTransformationSettings` was modified

* `validate()` was removed

#### `models.InstanceProperties` was modified

* `validate()` was removed

#### `models.DataflowOperation` was modified

* `validate()` was removed

#### `models.BrokerAuthenticatorMethodSat` was modified

* `validate()` was removed

#### `models.DataflowEndpointFabricOneLake` was modified

* `validate()` was removed

#### `models.VolumeClaimSpecSelector` was modified

* `validate()` was removed

#### `models.DataflowEndpointAuthenticationUserAssignedManagedIdentity` was modified

* `validate()` was removed

#### `models.DataflowEndpointDataExplorerAuthentication` was modified

* `validate()` was removed

#### `models.ProfileDiagnostics` was modified

* `validate()` was removed

#### `models.BrokerDiagnostics` was modified

* `validate()` was removed

#### `models.PrincipalDefinition` was modified

* `validate()` was removed

#### `models.DataflowEndpointAuthenticationSystemAssignedManagedIdentity` was modified

* `validate()` was removed

#### `models.DataflowEndpointProperties` was modified

* `validate()` was removed

#### `models.DataflowProperties` was modified

* `validate()` was removed

#### `models.ManagedServiceIdentity` was modified

* `validate()` was removed

#### `models.SchemaRegistryRef` was modified

* `validate()` was removed

#### `models.Cardinality` was modified

* `validate()` was removed

#### `models.DataflowBuiltInTransformationDataset` was modified

* `validate()` was removed

#### `models.InstancePatchModel` was modified

* `validate()` was removed

#### `models.ExtendedLocation` was modified

* `validate()` was removed

#### `models.VolumeClaimSpecSelectorMatchExpressions` was modified

* `validate()` was removed

#### `models.BrokerAuthorizationProperties` was modified

* `validate()` was removed

#### `models.UserAssignedIdentity` was modified

* `validate()` was removed

#### `models.BrokerAuthenticatorMethodX509Attributes` was modified

* `validate()` was removed

#### `models.LocalKubernetesReference` was modified

* `validate()` was removed

#### `models.DataflowEndpointMqttAuthentication` was modified

* `validate()` was removed

#### `models.BrokerListenerProperties` was modified

* `validate()` was removed

#### `models.DataflowProfileProperties` was modified

* `validate()` was removed

#### `models.VolumeClaimSpec` was modified

* `validate()` was removed

#### `models.DataflowEndpointDataLakeStorageAuthentication` was modified

* `validate()` was removed

#### `models.AuthorizationConfig` was modified

* `validate()` was removed

#### `models.Metrics` was modified

* `validate()` was removed

#### `models.StateStoreResourceRule` was modified

* `validate()` was removed

#### `models.BackendChain` was modified

* `validate()` was removed

#### `models.X509ManualCertificate` was modified

* `validate()` was removed

#### `models.CertManagerPrivateKey` was modified

* `validate()` was removed

#### `models.DataflowEndpointKafka` was modified

* `validate()` was removed

#### `models.BrokerAuthenticationProperties` was modified

* `validate()` was removed

#### `models.KubernetesReference` was modified

* `validate()` was removed

#### `models.DataflowBuiltInTransformationFilter` was modified

* `validate()` was removed

#### `models.DataflowEndpointMqtt` was modified

* `validate()` was removed

#### `models.DataflowEndpointKafkaBatching` was modified

* `validate()` was removed

#### `models.TlsCertMethod` was modified

* `validate()` was removed

#### `models.CertManagerCertOptions` was modified

* `validate()` was removed

#### `models.GenerateResourceLimits` was modified

* `validate()` was removed

#### `models.SanForCert` was modified

* `validate()` was removed

### Features Added

* `models.DataflowGraphDestinationHeaderAction` was added

* `models.RegistryEndpoints` was added

* `models.DataflowGraphNodeGraphSettings` was added

* `models.AkriConnectorResource$UpdateStages` was added

* `models.AkriConnectorsContainerRegistry` was added

* `models.DataflowGraphConnectionSchemaSettings` was added

* `models.AkriConnectorTemplateBucketizedAllocation` was added

* `models.AkriConnectorTemplateResource$Update` was added

* `models.RegistryEndpointSystemAssignedManagedIdentitySettings` was added

* `models.AkriConnectorTemplateManagedConfigurationType` was added

* `models.RegistryEndpointTrustedSigningKeyType` was added

* `models.DataflowGraphResource$Update` was added

* `models.AkriConnectorTemplateTrustList` was added

* `models.RegistryEndpointTrustedSigningKey` was added

* `models.AkriConnectorTemplateDeviceInboundEndpointType` was added

* `models.AkriConnectorsMqttProtocolType` was added

* `models.RegistryEndpointUserAssignedIdentityAuthentication` was added

* `models.AkriConnectorsImagePullSecret` was added

* `models.DataflowGraphSourceNode` was added

* `models.AkriConnectorTemplateAllocation` was added

* `models.AkriConnectors` was added

* `models.AkriServiceProperties` was added

* `models.BrokerStateStoreKeyType` was added

* `models.AkriConnectorsTag` was added

* `models.DataflowGraphResource` was added

* `models.BrokerPersistence` was added

* `models.AkriConnectorsMqttConnectionConfiguration` was added

* `models.DataflowGraphDestinationAddIfNotPresentHeaderAction` was added

* `models.AkriConnectorsImagePullPolicy` was added

* `models.AkriConnectorResource$Definition` was added

* `models.BrokerSubscriberQueueCustomPolicySettings` was added

* `models.AkriConnectorsServiceAccountTokenSettings` was added

* `models.RegistryEndpointTrustedSigningKeyConfigMap` was added

* `models.BrokerStateStoreDynamic` was added

* `models.BrokerStateStoreCustomPolicy` was added

* `models.DataflowStatus` was added

* `models.VolumeClaimResourceRequirementsClaims` was added

* `models.AkriConnectorTemplateRuntimeConfigurationType` was added

* `models.DataflowGraphConnectionOutput` was added

* `models.AkriConnectorTemplateAllocationPolicy` was added

* `models.AkriConnectorAllocatedDevice` was added

* `models.AkriConnectorsRegistrySettings` was added

* `models.AkriConnectorProperties` was added

* `models.DataflowDestinationRemoveHeaderAction` was added

* `models.RegistryEndpointResource$Update` was added

* `models.AkriServiceResource` was added

* `models.AkriConnectorTemplateManagedConfigurationSettings` was added

* `models.RegistryEndpointAuthentication` was added

* `models.RegistryEndpointSystemAssignedIdentityAuthentication` was added

* `models.AkriServiceResource$DefinitionStages` was added

* `models.BrokerPersistencePolicyMode` was added

* `models.RegistryEndpointTrustedSigningKeySecret` was added

* `models.BrokerAuthenticatorValidationMethods` was added

* `models.RegistryEndpointAnonymousAuthentication` was added

* `models.BrokerStateStorePolicyResources` was added

* `models.BrokerStateStorePolicy` was added

* `models.AkriConnectorTemplateRuntimeImageConfiguration` was added

* `models.DataflowOpenTelemetryAuthentication` was added

* `models.AkriServiceResource$UpdateStages` was added

* `models.AzureDeviceRegistryNamespaceRef` was added

* `models.AkriConnectorTemplateProperties` was added

* `models.AkriConnectorsSecret` was added

* `models.RegistryEndpointResource` was added

* `models.DataflowHeaderActionType` was added

* `models.AkriConnectorTemplateManagedConfiguration` was added

* `models.AkriConnectorTemplateDiagnostics` was added

* `models.DataflowEndpointAuthenticationAnonymous` was added

* `models.DataflowOpenTelemetryX509CertificateAuthentication` was added

* `models.BrokerRetainMessagesSettings` was added

* `models.AkriConnectorTemplates` was added

* `models.SecretProviderClassRef` was added

* `models.DataflowOpenTelemetryAnonymousAuthentication` was added

* `models.DataflowGraphResource$DefinitionStages` was added

* `models.RegistryEndpointAuthenticationMethod` was added

* `models.DataflowProfileStatus` was added

* `models.AkriConnectorTemplateRuntimeConfiguration` was added

* `models.AkriConnectorsMqttAuthenticationMethod` was added

* `models.AkriConnectorStatus` was added

* `models.BrokerSubscriberQueuePolicy` was added

* `models.AkriConnectorsTagDigestSettings` was added

* `models.AkriConnectorTemplateRuntimeStatefulSetConfiguration` was added

* `models.DataflowGraphSourceSettings` was added

* `models.AkriConnectorTemplateAioMetadata` was added

* `models.AkriConnectorTemplatePersistentVolumeClaim` was added

* `models.ResourceHealthState` was added

* `models.AkriServiceStatus` was added

* `models.AkriConnectorsServiceAccountAuthentication` was added

* `models.AkriConnectorsMqttAuthentication` was added

* `models.RegistryEndpointAnonymousSettings` was added

* `models.InstanceFeature` was added

* `models.DataflowGraphs` was added

* `models.BrokerStateStorePolicySettings` was added

* `models.BrokerRetainMessagesDynamic` was added

* `models.DataflowGraphDestinationNodeSettings` was added

* `models.RegistryEndpointArtifactPullSecretSettings` was added

* `models.ResourceHealthStatus` was added

* `models.DataflowGraphResource$Definition` was added

* `models.BrokerRetainMessagesCustomPolicy` was added

* `models.AkriConnectorTemplateRuntimeImageConfigurationSettings` was added

* `models.DataflowGraphDestinationRemoveHeaderAction` was added

* `models.RegistryEndpointUserAssignedManagedIdentitySettings` was added

* `models.AkriServiceResource$Definition` was added

* `models.RegistryEndpointArtifactPullSecretAuthentication` was added

* `models.RegistryEndpointResource$DefinitionStages` was added

* `models.DataflowEndpointHostType` was added

* `models.DataflowGraphNodeType` was added

* `models.AkriServices` was added

* `models.AkriConnectorsRegistrySettingsType` was added

* `models.BrokerStatus` was added

* `models.AkriConnectorsRegistryEndpointRef` was added

* `models.DataflowGraphStatus` was added

* `models.BrokerPersistenceEncryption` was added

* `models.BrokerRetainMessagesPolicy` was added

* `models.DataflowEndpointOpenTelemetry` was added

* `models.DataflowGraphGraphNode` was added

* `models.AkriConnectorTemplateResource$DefinitionStages` was added

* `models.DataflowDestinationHeaderAction` was added

* `models.DataflowGraphNodeConnection` was added

* `models.RegistryEndpointResource$Definition` was added

* `models.DataflowGraphGraphNodeConfiguration` was added

* `models.AkriConnectorsDigest` was added

* `models.AkriConnectorResource$DefinitionStages` was added

* `models.DataflowGraphDestinationHeaderActionType` was added

* `models.AkriConnectorTemplateResource$Definition` was added

* `models.DataflowOpenTelemetryServiceAccountAuthentication` was added

* `models.DataflowGraphConnectionSchemaSerializationFormat` was added

* `models.DataflowGraphResource$UpdateStages` was added

* `models.AkriServiceResource$Update` was added

* `models.BrokerSubscriberQueueCustomPolicy` was added

* `models.RegistryEndpointResource$UpdateStages` was added

* `models.AkriConnectorsTagDigestType` was added

* `models.AkriConnectorResource` was added

* `models.BrokerSubscriberQueueDynamic` was added

* `models.InstanceFeatureMode` was added

* `models.DataflowGraphDestinationAddOrReplaceHeaderAction` was added

* `models.AkriConnectorTemplateResource$UpdateStages` was added

* `models.AkriConnectorsDiagnosticsLogs` was added

* `models.DataflowGraphDestinationNode` was added

* `models.DataflowGraphConnectionInput` was added

* `models.DataflowGraphProperties` was added

* `models.AkriConnectorResource$Update` was added

* `models.DataflowDestinationAddIfNotPresentHeaderAction` was added

* `models.AkriConnectorsContainerRegistrySettings` was added

* `models.AkriConnectorTemplateResource` was added

* `models.DataflowGraphNode` was added

* `models.RegistryEndpointProperties` was added

* `models.DataflowOpenTelemetryAuthenticationMethod` was added

* `models.DataflowDestinationAddOrReplaceHeaderAction` was added

#### `IoTOperationsManager` was modified

* `dataflowGraphs()` was added
* `registryEndpoints()` was added
* `akriConnectorTemplates()` was added
* `akriServices()` was added
* `akriConnectors()` was added

#### `models.BrokerProperties` was modified

* `healthState()` was added
* `withPersistence(models.BrokerPersistence)` was added
* `status()` was added
* `persistence()` was added

#### `models.BrokerAuthenticatorMethodX509` was modified

* `additionalValidation()` was added
* `withAdditionalValidation(models.BrokerAuthenticatorValidationMethods)` was added

#### `models.DataflowDestinationOperationSettings` was modified

* `headers()` was added
* `withHeaders(java.util.List)` was added

#### `models.VolumeClaimResourceRequirements` was modified

* `claims()` was added
* `withClaims(java.util.List)` was added

#### `models.InstanceProperties` was modified

* `adrNamespaceRef()` was added
* `withAdrNamespaceRef(models.AzureDeviceRegistryNamespaceRef)` was added
* `withDefaultSecretProviderClassRef(models.SecretProviderClassRef)` was added
* `withFeatures(java.util.Map)` was added
* `features()` was added
* `defaultSecretProviderClassRef()` was added
* `healthState()` was added

#### `models.DataflowEndpointProperties` was modified

* `hostType()` was added
* `withOpenTelemetrySettings(models.DataflowEndpointOpenTelemetry)` was added
* `withHostType(models.DataflowEndpointHostType)` was added
* `openTelemetrySettings()` was added
* `healthState()` was added

#### `models.DataflowProperties` was modified

* `status()` was added
* `withRequestDiskPersistence(models.OperationalMode)` was added
* `requestDiskPersistence()` was added
* `healthState()` was added

#### `models.BrokerAuthorizationProperties` was modified

* `healthState()` was added

#### `models.BrokerListenerProperties` was modified

* `healthState()` was added

#### `models.EndpointType` was modified

* `OPEN_TELEMETRY` was added

#### `models.DataflowProfileProperties` was modified

* `healthState()` was added
* `status()` was added

#### `models.BrokerAuthenticationProperties` was modified

* `healthState()` was added

## 1.0.0 (2024-12-16)

- Azure Resource Manager IoT Operations client library for Java. This package contains Microsoft Azure SDK for IoT Operations Management SDK. Microsoft.IoTOperations Resource Provider management API. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Features Added

- The first stable release for the azure-resourcemanager-iotoperations Java SDK.

## 1.0.0-beta.1 (2024-10-21)

- Azure Resource Manager IoT Operations client library for Java. This package contains Microsoft Azure SDK for IoT Operations Management SDK. Microsoft.IoTOperations Resource Provider management API. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Features Added

- Initial release for the azure-resourcemanager-iotoperations Java SDK.
