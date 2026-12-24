# Release History

## 1.5.0 (2026-12-24)

- Azure Resource Manager Chaos client library for Java. This package contains Microsoft Azure SDK for Chaos Management SDK. Chaos Management Client. Package api-version 2026-11-01. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Features Added

- Package API version: Microsoft.Chaos to `2026-11-01`.

## 1.4.0 (2026-11-04)

- Azure Resource Manager Chaos client library for Java. This package contains Microsoft Azure SDK for Chaos Management SDK. Chaos Management Client. Package api-version 2026-11-01. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Breaking Changes

#### `models.ChaosTargetListSelector` was modified

* `validate()` was removed

#### `models.OperationDisplay` was modified

* `validate()` was removed

#### `models.ChaosTargetSimpleFilterParameters` was modified

* `validate()` was removed

#### `models.ContinuousAction` was modified

* `validate()` was removed

#### `models.ChaosExperimentStep` was modified

* `validate()` was removed

#### `models.ChaosExperimentAction` was modified

* `validate()` was removed

#### `models.ChaosTargetQuerySelector` was modified

* `validate()` was removed

#### `models.ChaosTargetFilter` was modified

* `validate()` was removed

#### `models.ChaosTargetSimpleFilter` was modified

* `validate()` was removed

#### `models.BranchStatus` was modified

* `validate()` was removed

#### `models.ResourceIdentity` was modified

* `validate()` was removed

#### `models.ChaosExperimentBranch` was modified

* `validate()` was removed

#### `models.DiscreteAction` was modified

* `validate()` was removed

#### `models.ActionStatus` was modified

* `validate()` was removed

#### `models.ExperimentExecutionActionTargetDetailsProperties` was modified

* `validate()` was removed

#### `models.ExperimentUpdate` was modified

* `validate()` was removed

#### `models.UserAssignedIdentity` was modified

* `validate()` was removed

#### `models.DelayAction` was modified

* `validate()` was removed

#### `models.ExperimentExecutionDetailsPropertiesRunInformation` was modified

* `validate()` was removed

#### `models.StepStatus` was modified

* `validate()` was removed

#### `models.CapabilityTypePropertiesRuntimeProperties` was modified

* `validate()` was removed

#### `models.ExperimentExecutionActionTargetDetailsError` was modified

* `validate()` was removed

#### `models.KeyValuePair` was modified

* `validate()` was removed

#### `models.ChaosTargetSelector` was modified

* `validate()` was removed

#### `models.TargetReference` was modified

* `validate()` was removed

### Features Added

* `models.ScenarioRuns` was added

* `models.WorkspaceDiscoveryAccessWarning` was added

* `models.ScenarioRunEffectiveTarget` was added

* `models.ResourceStateError` was added

* `models.RunAfterBehavior` was added

* `models.ActionSupportedTargetType` was added

* `models.ScenarioRunProperties` was added

* `models.ScenarioTemplateProperties` was added

* `models.WorkspaceUpdateProperties` was added

* `models.ConnectionStatus` was added

* `models.WorkspaceCustomerManagedKeyOnboarding` was added

* `models.WorkspaceDiscoveryPermissionWarning` was added

* `models.Scenario$DefinitionStages` was added

* `models.RecommendationStatus` was added

* `models.ScenarioRunsGetResponse` was added

* `models.CustomerDataStorageProperties` was added

* `models.ParameterType` was added

* `models.ResourceTargeting` was added

* `models.EntraIdentity` was added

* `models.PermissionsFixSummary` was added

* `models.ZoneResolutionInfo` was added

* `models.ScenarioErrors` was added

* `models.PermissionsFix` was added

* `models.WorkspaceProperties` was added

* `models.WorkspaceDiscoveryResourceCoverageSummary` was added

* `models.Workspace$Update` was added

* `models.WorkspaceDiscoveries` was added

* `models.WorkspaceDiscoveryStatus` was added

* `models.WorkspaceDiscoveryScopeCoverageSummary` was added

* `models.Recommendation` was added

* `models.Validation` was added

* `models.WorkspaceEvaluationStatus` was added

* `models.ScenarioConfiguration` was added

* `models.Scenario$UpdateStages` was added

* `models.WorkspaceDiscovery` was added

* `models.Workspace` was added

* `models.FailureBehavior` was added

* `models.ScenarioConfiguration$UpdateStages` was added

* `models.ActionPropertiesParametersSchema` was added

* `models.WorkspaceEncryptionStatus` was added

* `models.ActionErrorDetail` was added

* `models.ScenarioRunWarningDetail` was added

* `models.WorkspaceEvaluations` was added

* `models.DiscoveredResourceProperties` was added

* `models.Action` was added

* `models.ScenarioRunResource` was added

* `models.ScenarioAction` was added

* `models.ValidationProperties` was added

* `models.ZoneResolutionMapping` was added

* `models.Connection$Update` was added

* `models.ScenarioConfiguration$DefinitionStages` was added

* `models.WorkspaceDiscoveryWarning` was added

* `models.WorkspaceUpdate` was added

* `models.ActionVersion` was added

* `models.Scenario$Update` was added

* `models.ScenarioTemplate` was added

* `models.ScenarioTemplates` was added

* `models.ScenarioActionSelector` was added

* `models.ScenarioTemplateVersions` was added

* `models.ActionKind` was added

* `models.ScenarioTemplateVersion` was added

* `models.DiscoveredResource` was added

* `models.Workspaces` was added

* `models.WorkspaceEncryption` was added

* `models.Scenario$Definition` was added

* `models.ScenarioRunSummaryAction` was added

* `models.RoleAssignmentResult` was added

* `models.ScenarioConfigurationProperties` was added

* `models.ScenarioRunsGetHeaders` was added

* `models.ScenarioTemplateVersionProperties` was added

* `models.ConnectionKind` was added

* `models.TemplateEvaluationResultItem` was added

* `models.ScenarioRun` was added

* `models.ActionLifecycle` was added

* `models.WorkspaceDiscoveryCompleteness` was added

* `models.Scenarios` was added

* `models.WorkspaceCustomerManagedKeyEncryptionPatchMergePatchUpdateOrCreate` was added

* `models.ScenarioProperties` was added

* `models.ScenarioParameter` was added

* `models.ExternalResource` was added

* `models.ActionDependencyType` was added

* `models.ActionError` was added

* `models.WorkspaceCustomerManagedKeyEncryption` was added

* `models.ConnectionProperties` was added

* `models.WorkspaceDiscoveryResourceWarning` was added

* `models.ScenarioRunSummaryResource` was added

* `models.WorkspaceEvaluationProperties` was added

* `models.FixResourcePermissionsRequest` was added

* `models.WorkspaceEncryptionState` was added

* `models.DiscoveredResources` was added

* `models.RoleAssignmentStatus` was added

* `models.Workspace$Definition` was added

* `models.ActionDependency` was added

* `models.PermissionError` was added

* `models.ZoneResolutionMode` was added

* `models.ParameterFormatType` was added

* `models.ScenarioParameterFormat` was added

* `models.Actions` was added

* `models.PermissionsFixState` was added

* `models.Connection$UpdateStages` was added

* `models.Scenario` was added

* `models.WorkspaceDiscoveryWarningReason` was added

* `models.WorkspaceDiscoveryCoverageSummary` was added

* `models.ScenarioSummaryState` was added

* `models.RoleAssignmentError` was added

* `models.ScenarioConfiguration$Definition` was added

* `models.ScenarioRunWarning` was added

* `models.Connection$Definition` was added

* `models.Connection` was added

* `models.WorkspaceEncryptionPatchMergePatchUpdateOrCreate` was added

* `models.WorkspaceEncryptionProtection` was added

* `models.Workspace$DefinitionStages` was added

* `models.WorkspaceDiscoveryProperties` was added

* `models.OperationError` was added

* `models.ScenarioActionSelectorName` was added

* `models.PhysicalToLogicalZoneMapping` was added

* `models.ResourceTargetingCriteria` was added

* `models.ActionVersions` was added

* `models.PermissionsFixProperties` was added

* `models.WorkspaceEvaluation` was added

* `models.ScenarioValidationState` was added

* `models.ScenarioConfiguration$Update` was added

* `models.ScenarioConfigurations` was added

* `models.ScenarioRunState` was added

* `models.Connections` was added

* `models.Connection$DefinitionStages` was added

* `models.Workspace$UpdateStages` was added

* `models.ScenarioRunTargetState` was added

* `models.RunAfter` was added

#### `models.ProvisioningState` was modified

* `RUNNING` was added

#### `models.Experiment` was modified

* `customerDataStorage()` was added

#### `models.Experiment$Definition` was modified

* `withCustomerDataStorage(models.CustomerDataStorageProperties)` was added

#### `models.ExperimentExecution` was modified

* `provisioningState()` was added

#### `models.ExperimentExecutionDetails` was modified

* `provisioningState()` was added

#### `models.Capability` was modified

* `provisioningState()` was added

#### `ChaosManager` was modified

* `discoveredResources()` was added
* `scenarioTemplates()` was added
* `scenarioTemplateVersions()` was added
* `scenarioRuns()` was added
* `workspaceDiscoveries()` was added
* `workspaces()` was added
* `scenarioConfigurations()` was added
* `scenarios()` was added
* `workspaceEvaluations()` was added
* `actionVersions()` was added
* `connections()` was added
* `actions()` was added

## 1.4.0-beta.2 (2026-07-28)

- Azure Resource Manager Chaos client library for Java. This package contains Microsoft Azure SDK for Chaos Management SDK. Chaos Management Client. Package api-version 2026-08-01-preview. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Breaking Changes

#### `models.ConfigurationExclusions` was removed

#### `models.ScenarioEvaluationResultItem` was removed

#### `models.ConfigurationFilters` was removed

#### `models.Workspace` was modified

* `refreshRecommendations(com.azure.core.util.Context)` was removed
* `refreshRecommendations()` was removed

#### `models.Workspaces` was modified

* `refreshRecommendations(java.lang.String,java.lang.String)` was removed
* `refreshRecommendations(java.lang.String,java.lang.String,com.azure.core.util.Context)` was removed

#### `models.ScenarioConfigurationProperties` was modified

* `withFilters(models.ConfigurationFilters)` was removed
* `filters()` was removed
* `exclusions()` was removed
* `withExclusions(models.ConfigurationExclusions)` was removed

#### `models.WorkspaceEvaluationProperties` was modified

* `numScenariosEvaluatedCancelled()` was removed
* `numScenariosToEvaluate()` was removed
* `numScenariosEvaluatedSucceeded()` was removed
* `numScenariosEvaluatedFailed()` was removed

### Features Added

* `models.ConnectionStatus` was added

* `models.ResourceTargeting` was added

* `models.WorkspaceDiscoveryStatus` was added

* `models.WorkspaceDiscovery` was added

* `models.Connection$Update` was added

* `models.ConnectionKind` was added

* `models.TemplateEvaluationResultItem` was added

* `models.ConnectionProperties` was added

* `models.Connection$UpdateStages` was added

* `models.Connection$Definition` was added

* `models.Connection` was added

* `models.WorkspaceDiscoveryProperties` was added

* `models.ResourceTargetingCriteria` was added

* `models.Connections` was added

* `models.Connection$DefinitionStages` was added

#### `models.ScenarioRunProperties` was modified

* `resourceSnapshotId()` was added
* `excludedResources()` was added

#### `models.Workspace` was modified

* `discover()` was added
* `evaluate(com.azure.core.util.Context)` was added
* `evaluate()` was added
* `discover(com.azure.core.util.Context)` was added

#### `models.ValidationProperties` was modified

* `excludedResources()` was added
* `resources()` was added

#### `models.Workspaces` was modified

* `evaluate(java.lang.String,java.lang.String,com.azure.core.util.Context)` was added
* `discover(java.lang.String,java.lang.String,com.azure.core.util.Context)` was added
* `discover(java.lang.String,java.lang.String)` was added
* `evaluate(java.lang.String,java.lang.String)` was added

#### `models.ScenarioConfigurationProperties` was modified

* `resourceTargeting()` was added
* `withResourceTargeting(models.ResourceTargeting)` was added

#### `models.WorkspaceEvaluationProperties` was modified

* `numTemplatesToEvaluate()` was added
* `numTemplatesEvaluatedCancelled()` was added
* `numTemplatesEvaluatedFailed()` was added
* `resourceSnapshotId()` was added
* `numTemplatesEvaluatedSucceeded()` was added

#### `models.PermissionError` was modified

* `errorMessage()` was added

#### `ChaosManager` was modified

* `connections()` was added

## 1.4.0-beta.1 (2026-05-26)

- Azure Resource Manager Chaos client library for Java. This package contains Microsoft Azure SDK for Chaos Management SDK. Chaos Management Client. Package api-version 2026-05-01-preview. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).
- Azure Resource Manager Chaos client library for Java. This package contains Microsoft Azure SDK for Chaos Management SDK. Chaos Management Client. Package api-version 2025-01-01. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Breaking Changes

#### `models.ChaosTargetListSelector` was modified

* `validate()` was removed

#### `models.OperationDisplay` was modified

* `validate()` was removed

#### `models.ChaosTargetSimpleFilterParameters` was modified

* `validate()` was removed

#### `models.ResourceIdentity` was modified

* `validate()` was removed

#### `models.ContinuousAction` was modified

* `validate()` was removed

#### `models.ChaosExperimentBranch` was modified

* `validate()` was removed

#### `models.ChaosExperimentStep` was modified

* `validate()` was removed

#### `models.ChaosExperimentAction` was modified

* `validate()` was removed

#### `models.DiscreteAction` was modified

* `validate()` was removed

#### `models.ActionStatus` was modified

* `validate()` was removed

#### `models.ExperimentExecutionActionTargetDetailsProperties` was modified

* `validate()` was removed

#### `models.ExperimentUpdate` was modified

* `validate()` was removed

#### `models.UserAssignedIdentity` was modified

* `validate()` was removed

#### `models.DelayAction` was modified

* `validate()` was removed

#### `models.ChaosTargetQuerySelector` was modified

* `validate()` was removed

#### `models.ExperimentExecutionDetailsPropertiesRunInformation` was modified

* `validate()` was removed

#### `models.StepStatus` was modified

* `validate()` was removed

#### `models.CapabilityTypePropertiesRuntimeProperties` was modified

* `validate()` was removed

#### `models.ExperimentExecutionActionTargetDetailsError` was modified

* `validate()` was removed

#### `models.KeyValuePair` was modified

* `validate()` was removed

#### `models.ChaosTargetFilter` was modified

* `validate()` was removed

#### `models.ChaosTargetSimpleFilter` was modified

* `validate()` was removed

#### `models.BranchStatus` was modified

* `validate()` was removed

#### `models.ChaosTargetSelector` was modified

* `validate()` was removed

#### `models.TargetReference` was modified

* `validate()` was removed

### Features Added

* `models.ScenarioConfigurationProperties` was added

* `models.ScenarioRunsGetHeaders` was added

* `models.ScenarioRuns` was added

* `models.ConfigurationExclusions` was added

* `models.PrivateAccessProperties` was added

* `models.PrivateEndpointConnectionProperties` was added

* `models.ResourceStateError` was added

* `models.PrivateAccess` was added

* `models.ScenarioRun` was added

* `models.RunAfterBehavior` was added

* `models.ActionSupportedTargetType` was added

* `models.ScenarioConfigurationsExecuteResponse` was added

* `models.ActionLifecycle` was added

* `models.PrivateEndpointConnection` was added

* `models.Scenarios` was added

* `models.PrivateEndpointServiceConnectionStatus` was added

* `models.ScenarioRunsCancelResponse` was added

* `models.ScenarioProperties` was added

* `models.ScenarioRunProperties` was added

* `models.ScenarioParameter` was added

* `models.ExternalResource` was added

* `models.ActionDependencyType` was added

* `models.Scenario$DefinitionStages` was added

* `models.ScenarioEvaluationResultItem` was added

* `models.RecommendationStatus` was added

* `models.ScenarioRunsGetResponse` was added

* `models.CustomerDataStorageProperties` was added

* `models.ParameterType` was added

* `models.EntraIdentity` was added

* `models.PrivateLinkResource` was added

* `models.WorkspaceEvaluationProperties` was added

* `models.FixResourcePermissionsRequest` was added

* `models.PermissionsFixSummary` was added

* `models.PrivateAccess$Update` was added

* `models.ZoneResolutionInfo` was added

* `models.ScenarioErrors` was added

* `models.DiscoveredResources` was added

* `models.PermissionsFix` was added

* `models.WorkspaceProperties` was added

* `models.RoleAssignmentStatus` was added

* `models.Workspace$Update` was added

* `models.Workspace$Definition` was added

* `models.PublicNetworkAccessOption` was added

* `models.ActionDependency` was added

* `models.PermissionError` was added

* `models.ZoneResolutionMode` was added

* `models.Recommendation` was added

* `models.Validation` was added

* `models.ConfigurationFilters` was added

* `models.WorkspaceEvaluationStatus` was added

* `models.ScenarioConfiguration` was added

* `models.Scenario$UpdateStages` was added

* `models.PrivateAccessPatch` was added

* `models.PrivateAccess$DefinitionStages` was added

* `models.Workspace` was added

* `models.ScenarioConfiguration$UpdateStages` was added

* `models.Actions` was added

* `models.PermissionsFixState` was added

* `models.ActionPropertiesParametersSchema` was added

* `models.PrivateLinkResourceProperties` was added

* `models.Scenario` was added

* `models.PrivateAccess$Definition` was added

* `models.PrivateLinkServiceConnectionState` was added

* `models.ScenarioSummaryState` was added

* `models.RoleAssignmentError` was added

* `models.ScenarioConfiguration$Definition` was added

* `models.PrivateEndpoint` was added

* `models.DiscoveredResourceProperties` was added

* `models.Action` was added

* `models.ScenarioRunResource` was added

* `models.ScenarioAction` was added

* `models.ValidationProperties` was added

* `models.Workspace$DefinitionStages` was added

* `models.PrivateAccess$UpdateStages` was added

* `models.ZoneResolutionMapping` was added

* `models.ScenarioConfiguration$DefinitionStages` was added

* `models.WorkspaceUpdate` was added

* `models.OperationError` was added

* `models.PrivateAccesses` was added

* `models.PhysicalToLogicalZoneMapping` was added

* `models.ActionVersion` was added

* `models.ActionVersions` was added

* `models.PrivateLinkResourceListResult` was added

* `models.Scenario$Update` was added

* `models.PermissionsFixProperties` was added

* `models.ActionKind` was added

* `models.WorkspaceEvaluation` was added

* `models.DiscoveredResource` was added

* `models.Workspaces` was added

* `models.ScenarioValidationState` was added

* `models.Scenario$Definition` was added

* `models.ScenarioConfiguration$Update` was added

* `models.ScenarioConfigurations` was added

* `models.ScenarioRunsCancelHeaders` was added

* `models.ScenarioRunState` was added

* `models.ScenarioRunSummaryAction` was added

* `models.Workspace$UpdateStages` was added

* `models.RoleAssignmentResult` was added

* `models.ScenarioConfigurationsExecuteHeaders` was added

* `models.RunAfter` was added

#### `models.ExperimentExecution` was modified

* `provisioningState()` was added

#### `models.ProvisioningState` was modified

* `RUNNING` was added

#### `models.Experiment` was modified

* `customerDataStorage()` was added

#### `models.ExperimentExecutionDetails` was modified

* `provisioningState()` was added

#### `models.Experiment$Definition` was modified

* `withCustomerDataStorage(models.CustomerDataStorageProperties)` was added

#### `models.Capability` was modified

* `provisioningState()` was added

#### `ChaosManager` was modified

* `scenarioConfigurations()` was added
* `actionVersions()` was added
* `discoveredResources()` was added
* `privateAccesses()` was added
* `actions()` was added
* `scenarios()` was added
* `workspaces()` was added
* `scenarioRuns()` was added

## 1.3.0 (2025-05-15)

- Azure Resource Manager Chaos client library for Java. This package contains Microsoft Azure SDK for Chaos Management SDK. Chaos Management Client. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Breaking Changes

#### `models.TargetListResult` was removed

#### `models.OperationListResult` was removed

#### `models.CapabilityTypeListResult` was removed

#### `models.ExperimentListResult` was removed

#### `models.ExperimentExecutionListResult` was removed

#### `models.ResourceIdentityType` was removed

#### `models.TargetTypeListResult` was removed

#### `models.CapabilityListResult` was removed

#### `models.TargetType` was modified

* `location()` was removed

#### `models.UserAssignedIdentity` was modified

* `java.util.UUID clientId()` -> `java.lang.String clientId()`
* `java.util.UUID principalId()` -> `java.lang.String principalId()`

#### `models.ResourceIdentity` was modified

* `withType(models.ResourceIdentityType)` was removed
* `models.ResourceIdentityType type()` -> `models.ManagedServiceIdentityType type()`

#### `models.DelayAction` was modified

* `java.lang.String type()` -> `models.ExperimentActionType type()`

#### `models.ContinuousAction` was modified

* `java.lang.String type()` -> `models.ExperimentActionType type()`

#### `models.CapabilityType` was modified

* `location()` was removed

#### `models.Operations` was modified

* `listAll(com.azure.core.util.Context)` was removed
* `listAll()` was removed

#### `models.ChaosExperimentAction` was modified

* `java.lang.String type()` -> `models.ExperimentActionType type()`

#### `models.DiscreteAction` was modified

* `java.lang.String type()` -> `models.ExperimentActionType type()`

#### `models.ChaosTargetSelector` was modified

* `additionalProperties()` was removed
* `withAdditionalProperties(java.util.Map)` was removed

### Features Added

* `implementation.models.TargetTypeListResult` was added

* `models.ExperimentActionType` was added

* `implementation.models.TargetListResult` was added

* `models.ManagedServiceIdentityType` was added

* `implementation.models.ExperimentListResult` was added

* `implementation.models.OperationListResult` was added

* `implementation.models.CapabilityTypeListResult` was added

* `implementation.models.CapabilityListResult` was added

* `implementation.models.ExperimentExecutionListResult` was added

#### `models.ResourceIdentity` was modified

* `withType(models.ManagedServiceIdentityType)` was added

#### `models.CapabilityType` was modified

* `requiredAzureRoleDefinitionIds()` was added

#### `models.ExperimentExecution` was modified

* `systemData()` was added

#### `models.OperationStatus` was modified

* `resourceId()` was added
* `operations()` was added
* `percentComplete()` was added

#### `models.Operations` was modified

* `list(com.azure.core.util.Context)` was added
* `list()` was added

## 1.2.0 (2024-12-19)

- Azure Resource Manager Chaos client library for Java. This package contains Microsoft Azure SDK for Chaos Management SDK. Chaos Management Client. Package tag package-2024-01. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Breaking Changes

#### Serialization/Deserialization change

- `Jackson` is removed from dependency and no longer supported.

##### Migration Guide

If you are using `Jackson`/`ObjectMapper` for manual serialization/deserialization, configure your `ObjectMapper` for backward compatibility:
```java
objectMapper.registerModule(com.azure.core.serializer.json.jackson.JacksonJsonProvider.getJsonSerializableDatabindModule());
```

#### `models.OperationStatus` was modified

* `java.lang.String endTime()` -> `java.time.OffsetDateTime endTime()`
* `java.lang.String startTime()` -> `java.time.OffsetDateTime startTime()`

### Features Added

#### `models.ChaosTargetListSelector` was modified

* `type()` was added

#### `models.DelayAction` was modified

* `type()` was added

#### `models.ChaosTargetQuerySelector` was modified

* `type()` was added

#### `models.ContinuousAction` was modified

* `type()` was added

#### `models.ChaosTargetFilter` was modified

* `type()` was added

#### `models.ChaosTargetSimpleFilter` was modified

* `type()` was added

#### `models.ChaosExperimentAction` was modified

* `type()` was added

#### `models.DiscreteAction` was modified

* `type()` was added

#### `models.ChaosTargetSelector` was modified

* `type()` was added

## 1.1.0 (2024-03-15)

- Azure Resource Manager Chaos client library for Java. This package contains Microsoft Azure SDK for Chaos Management SDK. Chaos Management Client. Package tag package-2024-01. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Features Added

#### `models.ExperimentUpdate` was modified

* `tags()` was added
* `withTags(java.util.Map)` was added

#### `models.Experiment$Update` was modified

* `withTags(java.util.Map)` was added

## 1.0.0 (2023-11-16)

- Azure Resource Manager Chaos client library for Java. This package contains Microsoft Azure SDK for Chaos Management SDK. Chaos Management Client. Package tag package-2023-11. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Breaking Changes

* `models.ExperimentStatusListResult` was removed

* `models.Selector` was removed

* `models.SimpleFilter` was removed

* `models.Action` was removed

* `models.ExperimentCancelOperationResult` was removed

* `models.ExperimentExecutionDetailsListResult` was removed

* `models.Filter` was removed

* `models.Branch` was removed

* `models.QuerySelector` was removed

* `models.SimpleFilterParameters` was removed

* `models.Step` was removed

* `models.ExperimentStatus` was removed

* `models.ListSelector` was removed

* `models.ExperimentStartOperationResult` was removed

#### `models.ExperimentExecutionDetails` was modified

* `stopDateTime()` was removed
* `experimentId()` was removed
* `lastActionDateTime()` was removed
* `createdDateTime()` was removed
* `startDateTime()` was removed

#### `models.DelayAction` was modified

* `models.Action withName(java.lang.String)` -> `models.ChaosExperimentAction withName(java.lang.String)`

#### `models.ContinuousAction` was modified

* `models.Action withName(java.lang.String)` -> `models.ChaosExperimentAction withName(java.lang.String)`

#### `models.Experiments` was modified

* `getExecutionDetailsWithResponse(java.lang.String,java.lang.String,java.lang.String,com.azure.core.util.Context)` was removed
* `listAllStatuses(java.lang.String,java.lang.String)` was removed
* `models.ExperimentCancelOperationResult cancel(java.lang.String,java.lang.String)` -> `void cancel(java.lang.String,java.lang.String)`
* `deleteByResourceGroupWithResponse(java.lang.String,java.lang.String,com.azure.core.util.Context)` was removed
* `listExecutionDetails(java.lang.String,java.lang.String,com.azure.core.util.Context)` was removed
* `cancelWithResponse(java.lang.String,java.lang.String,com.azure.core.util.Context)` was removed
* `getExecutionDetails(java.lang.String,java.lang.String,java.lang.String)` was removed
* `listAllStatuses(java.lang.String,java.lang.String,com.azure.core.util.Context)` was removed
* `listExecutionDetails(java.lang.String,java.lang.String)` was removed
* `models.ExperimentStartOperationResult start(java.lang.String,java.lang.String)` -> `void start(java.lang.String,java.lang.String)`
* `com.azure.core.http.rest.Response deleteByIdWithResponse(java.lang.String,com.azure.core.util.Context)` -> `void deleteByIdWithResponse(java.lang.String,com.azure.core.util.Context)`
* `getStatusWithResponse(java.lang.String,java.lang.String,java.lang.String,com.azure.core.util.Context)` was removed
* `startWithResponse(java.lang.String,java.lang.String,com.azure.core.util.Context)` was removed
* `getStatus(java.lang.String,java.lang.String,java.lang.String)` was removed

#### `models.Experiment$Definition` was modified

* `withStartOnCreation(java.lang.Boolean)` was removed

#### `models.Experiment` was modified

* `startWithResponse(com.azure.core.util.Context)` was removed
* `models.ExperimentStartOperationResult start()` -> `void start()`
* `models.ExperimentCancelOperationResult cancel()` -> `void cancel()`
* `cancelWithResponse(com.azure.core.util.Context)` was removed
* `startOnCreation()` was removed

#### `models.DiscreteAction` was modified

* `models.Action withName(java.lang.String)` -> `models.ChaosExperimentAction withName(java.lang.String)`

### Features Added

* `models.ChaosTargetListSelector` was added

* `models.ChaosTargetSimpleFilterParameters` was added

* `models.ChaosTargetQuerySelector` was added

* `models.ExperimentExecutionListResult` was added

* `models.ExperimentExecution` was added

* `models.ChaosExperimentBranch` was added

* `models.ChaosTargetFilter` was added

* `models.ChaosTargetSimpleFilter` was added

* `models.OperationStatus` was added

* `models.ChaosExperimentStep` was added

* `models.ProvisioningState` was added

* `models.ChaosExperimentAction` was added

* `models.ChaosTargetSelector` was added

* `models.OperationStatuses` was added

#### `models.ExperimentExecutionDetails` was modified

* `stoppedAt()` was added
* `startedAt()` was added
* `lastActionAt()` was added

#### `models.Experiments` was modified

* `executionDetails(java.lang.String,java.lang.String,java.lang.String)` was added
* `executionDetailsWithResponse(java.lang.String,java.lang.String,java.lang.String,com.azure.core.util.Context)` was added
* `getExecution(java.lang.String,java.lang.String,java.lang.String)` was added
* `listAllExecutions(java.lang.String,java.lang.String,com.azure.core.util.Context)` was added
* `cancel(java.lang.String,java.lang.String,com.azure.core.util.Context)` was added
* `start(java.lang.String,java.lang.String,com.azure.core.util.Context)` was added
* `getExecutionWithResponse(java.lang.String,java.lang.String,java.lang.String,com.azure.core.util.Context)` was added
* `delete(java.lang.String,java.lang.String,com.azure.core.util.Context)` was added
* `listAllExecutions(java.lang.String,java.lang.String)` was added

#### `models.Experiment` was modified

* `provisioningState()` was added
* `start(com.azure.core.util.Context)` was added
* `cancel(com.azure.core.util.Context)` was added

#### `ChaosManager` was modified

* `operationStatuses()` was added

## 1.0.0-beta.1 (2023-07-27)

- Azure Resource Manager Chaos client library for Java. This package contains Microsoft Azure SDK for Chaos Management SDK. Chaos Management Client. Package tag package-2023-04-15-preview. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).
