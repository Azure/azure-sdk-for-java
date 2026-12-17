# Release History

## 1.6.0-beta.2 (2026-12-17)

- Azure Resource Manager CognitiveServices client library for Java. This package contains Microsoft Azure SDK for CognitiveServices Management SDK. Cognitive Services Management Client. Package api-version 2026-11-15-preview. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Features Added

- Package API version: Microsoft.CognitiveServices to `2026-11-15-preview`.

## 1.6.0-beta.1 (2026-11-16)

- Azure Resource Manager CognitiveServices client library for Java. This package contains Microsoft Azure SDK for CognitiveServices Management SDK. Cognitive Services Management Client. Package api-version 2026-11-15-preview. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Breaking Changes

#### `models.RaiPolicies` was modified

* `deleteByIdWithResponse(java.lang.String,com.azure.core.util.Context)` was removed
* `delete(java.lang.String,java.lang.String,java.lang.String,com.azure.core.util.Context)` was removed

### Features Added

* `models.ManagedComputeDeployment$Update` was added

* `models.RaiAcsAnnotatorType` was added

* `models.AttachedAksCluster$DefinitionStages` was added

* `models.Compute$DefinitionStages` was added

* `models.AccountCostControls` was added

* `models.CostControlPatchProperties` was added

* `models.AttachedAksCluster$Update` was added

* `models.ProjectCostControlsCreateOrUpdateResponse` was added

* `models.VmPriority` was added

* `models.RaiAcsAgentStartupInterventionPoint` was added

* `models.RaiAcsInterventionPoint` was added

* `models.Workbench$DefinitionStages` was added

* `models.ComputeType` was added

* `models.ComputeOperationStatusProperties` was added

* `models.RaiBinding$UpdateStages` was added

* `models.Workbench$Definition` was added

* `models.RaiAcsPolicyTarget` was added

* `models.ToolControlType` was added

* `models.AttachedAksClusterExtensionProfile` was added

* `models.RaiBindings` was added

* `models.ArcDeployment` was added

* `models.AccountCostControlsUpdateHeaders` was added

* `models.CostControlPatch` was added

* `models.EvaluateDeploymentPoliciesResponse` was added

* `models.ManagedComputeDeployment$UpdateStages` was added

* `models.CostControlThresholdType` was added

* `models.RaiPoliciesCreateOrUpdateResponse` was added

* `models.ProjectCostControlsUpdateResponse` was added

* `models.WorkbenchProvisioningState` was added

* `models.RaiRegos` was added

* `models.Workbench$Update` was added

* `models.RaiAcsManifest` was added

* `models.EvaluateDeploymentPoliciesRequest` was added

* `models.AttachedAksClusterProjectBindingStage` was added

* `models.CostControlFilter` was added

* `models.CostControlGrouping` was added

* `models.ProjectCostControl$Update` was added

* `models.CostControlTimePeriodPatch` was added

* `models.RaiRegosGetHeaders` was added

* `models.RaiAcsPostModelCallInterventionPoint` was added

* `models.RaiAcsPreModelCallInterventionPoint` was added

* `models.ArcDeploymentProvisioningDetails` was added

* `models.RaiAcsPolicyDefinitionType` was added

* `models.Computes` was added

* `models.RaiBindingsCreateOrUpdateHeaders` was added

* `models.AdapterDeployment$Update` was added

* `models.AdapterDeployment$DefinitionStages` was added

* `models.DeleteRequestClusterDisposition` was added

* `models.ConnectivityEndpoints` was added

* `models.SshSettings` was added

* `models.CostControlConnections` was added

* `models.ProjectCostControl$Definition` was added

* `models.RaiBinding` was added

* `models.AttachedAksClusterProvisioningStage` was added

* `models.Compute$Update` was added

* `models.RaiBindingProperties` was added

* `models.RaiAcsInterventionPoints` was added

* `models.ArcDeploymentUpdateProperties` was added

* `models.ComputeOperationStatusType` was added

* `models.ProjectCostControl$DefinitionStages` was added

* `models.RaiRegosCreateOrUpdateResponse` was added

* `models.CostControlFilterName` was added

* `models.AdapterDeploymentsGetHeaders` was added

* `models.RaiRegoReference` was added

* `models.CapabilitySettings` was added

* `models.AdapterDeployment` was added

* `models.AccountCostControlsCreateOrUpdateResponse` was added

* `models.AccountCostControlsGetResponse` was added

* `models.ProjectCostControlsCreateOrUpdateHeaders` was added

* `models.AttachedAksClusterListItem` was added

* `models.WorkbenchUpdateProperties` was added

* `models.ManagedComputeDeployment$DefinitionStages` was added

* `models.CostControlTimeGrain` was added

* `models.RaiBindingsGetResponse` was added

* `models.WorkbenchProperties` was added

* `models.RaiRego$UpdateStages` was added

* `models.RaiAcsToolInterventionPoint` was added

* `models.AttachedAksClusterIntegrationResourceStatus` was added

* `models.ToolControlsDefaultAction` was added

* `models.RaiAcsAnnotatorDefinition` was added

* `models.ContainerInstanceComputeProperties` was added

* `models.RaiAcsToolDefinition` was added

* `models.AttachedAksClusterExtensionInstallationMode` was added

* `models.ArcDeployments` was added

* `models.AttachedAksClusterProperties` was added

* `models.AttachedAksClusterStatus` was added

* `models.ArcDeploymentComputeType` was added

* `models.ProjectCostControl` was added

* `models.RaiAcsAnnotationBinding` was added

* `models.AdapterDeploymentLastOperation` was added

* `models.AdapterDeployment$UpdateStages` was added

* `models.ManagedComputeDeployment$Definition` was added

* `models.CostControlProviderProperties` was added

* `models.AttachedAksClusterCapability` was added

* `models.ArcDeploymentModel` was added

* `models.CostControlNotificationPatch` was added

* `models.ProjectCostControl$UpdateStages` was added

* `models.PolicyEvaluationOutcome` was added

* `models.DeploymentSpeculativeDecoding` was added

* `models.AgentHostingConfiguration` was added

* `models.RaiPolicyFormat` was added

* `models.ClusterComputeProperties` was added

* `models.ComputeOperations` was added

* `models.AttachedAksClusters` was added

* `models.RaiBindingsGetHeaders` was added

* `models.RaiRegosGetResponse` was added

* `models.RaiAcsModerationSubjectFormat` was added

* `models.ProjectCostControlsCheckExistenceResponse` was added

* `models.RaiAcsPolicyTargetKind` was added

* `models.AccountCostControl$Definition` was added

* `models.ProjectCostControls` was added

* `models.AttachedAksClusterListProperties` was added

* `models.AdapterDeploymentOperationType` was added

* `models.ArcDeploymentSku` was added

* `models.ManagedComputeDeploymentRoutes` was added

* `models.CostControlAdditionalInfoFilter` was added

* `models.ArcDeploymentResourceRequirements` was added

* `models.AttachedAksClusterHealthState` was added

* `models.AttachedAksClusterRoleAssignmentStatus` was added

* `models.ProjectCostControlsCheckExistenceHeaders` was added

* `models.AttachedAksClusterCapabilityStatus` was added

* `models.ArcDeployment$UpdateStages` was added

* `models.RaiBinding$Definition` was added

* `models.RaiBinding$Update` was added

* `models.AdapterDeploymentOperationState` was added

* `models.ArcDeploymentRuntime` was added

* `models.ManagedComputeDeploymentInfo` was added

* `models.Compute$UpdateStages` was added

* `models.RaiRegoEncoding` was added

* `models.RaiBindingsCreateOrUpdateResponse` was added

* `models.AttachedAksClusterConnectorRegistration` was added

* `models.ManagedComputeDeployments` was added

* `models.RaiAcsToolNameSelector` was added

* `models.ArcDeployment$Definition` was added

* `models.ArcDeployment$DefinitionStages` was added

* `models.AttachedAksClusterExtensionConfiguration` was added

* `models.RaiAcsAgentShutdownInterventionPoint` was added

* `models.RaiPoliciesGetHeaders` was added

* `models.ArcDeploymentUpdate` was added

* `models.CostControlProperties` was added

* `models.AgentHostingType` was added

* `models.ToolControlEntry` was added

* `models.Compute$Definition` was added

* `models.AttachedAksClusterHealthComponent` was added

* `models.CostControlNotification` was added

* `models.ArcDeploymentPatchKubernetesResources` was added

* `models.RaiRego` was added

* `models.WorkbenchUpdate` was added

* `models.ComputeProperties` was added

* `models.FoundryAutoUpgradeMode` was added

* `models.AttachedAksCluster$UpdateStages` was added

* `models.EvaluateDeploymentPoliciesDeploymentProperties` was added

* `models.ManagedComputeDeployment` was added

* `models.CostControlTimePeriod` was added

* `models.RaiRego$Definition` was added

* `models.ComputeOperationStatus` was added

* `models.RaiAcsPolicyBinding` was added

* `models.RaiAcsHarmConfiguration` was added

* `models.ProjectCostControlsGetResponse` was added

* `models.CostControlProviderPropertiesPatch` was added

* `models.AdapterDeployment$Definition` was added

* `models.AdapterDeploymentProperties` was added

* `models.ArcDeploymentVllmParameters` was added

* `models.AdapterDeploymentsGetResponse` was added

* `models.ArcDeploymentSkuName` was added

* `models.AttachedAksClusterProjectBinding` was added

* `models.WorkbenchStatus` was added

* `models.PolicyExpressionEvaluationDetails` was added

* `models.RaiPolicyCustomExternalSafetyProviderReference` was added

* `models.AccountCostControlsCreateOrUpdateHeaders` was added

* `models.Pool` was added

* `models.ManagedComputeUsage` was added

* `models.AccountCostControlsCheckExistenceResponse` was added

* `models.ArcDeploymentKubernetesResources` was added

* `models.ListParameterProviderNamespace` was added

* `models.ManagedComputeUsagesOperationGroups` was added

* `models.AccountCostControl$UpdateStages` was added

* `models.AccountCostControl$Update` was added

* `models.AccountCostControl` was added

* `models.ArcDeploymentCpuMemoryResourceRequirements` was added

* `models.CostControlActionPatch` was added

* `models.CostControlAction` was added

* `models.CostControlGroupingName` was added

* `models.RaiPoliciesGetResponse` was added

* `models.AccountCostControl$DefinitionStages` was added

* `models.DeploymentPolicyEvaluationResult` was added

* `models.RaiBinding$DefinitionStages` was added

* `models.ManagedComputeDeploymentProvisioningDetails` was added

* `models.AttachedAksClusterAccountIdentityStatus` was added

* `models.FoundryAutoUpgrade` was added

* `models.ManagedComputeDeploymentProperties` was added

* `models.ProjectCostControlsGetHeaders` was added

* `models.ArcDeployment$Update` was added

* `models.CostControlActionType1` was added

* `models.RaiRegoProperties` was added

* `models.PatchResourceSku` was added

* `models.CostControlCategory` was added

* `models.AttachedAksCluster$Definition` was added

* `models.RaiAcsModerationBindingExtension` was added

* `models.GatedModelAccessProperties` was added

* `models.CostControlNotificationOperator3` was added

* `models.CostControlNotificationOperator2` was added

* `models.ToolControls` was added

* `models.RaiAcsRegoPolicyDefinition` was added

* `models.RaiRego$DefinitionStages` was added

* `models.Workbench$UpdateStages` was added

* `models.RaiPoliciesCreateOrUpdateHeaders` was added

* `models.AttachedAksCluster` was added

* `models.AttachedAksClusterIdentityStatus` was added

* `models.ListParameterProviderNamespace1` was added

* `models.Compute` was added

* `models.AccountCostControlsCheckExistenceHeaders` was added

* `models.Workbenches` was added

* `models.RaiRego$Update` was added

* `models.AccountCostControlsGetHeaders` was added

* `models.RaiRegosCreateOrUpdateHeaders` was added

* `models.ArcDeploymentProperties` was added

* `models.ComputeProvisioningState` was added

* `models.PolicyAssignmentEvaluationDetails` was added

* `models.ArcDeploymentPatchCpuMemoryResourceRequirements` was added

* `models.AttachedAksClusterAiManagerStatus` was added

* `models.AttachedAksClusterHealthReason` was added

* `models.EvaluateDeploymentPoliciesDeployment` was added

* `models.ManagedClusterAgentHostingConfiguration` was added

* `models.RaiAcsHarmCategory` was added

* `models.AttachedAksClusterHealthStatus` was added

* `models.AccountCostControlsUpdateResponse` was added

* `models.AttachedAksClusterReadinessStatus` was added

* `models.ProjectCostControlsUpdateHeaders` was added

* `models.Workbench` was added

* `models.AdapterDeployments` was added

#### `models.Accounts` was modified

* `evaluateDeploymentPoliciesWithResponse(java.lang.String,java.lang.String,models.EvaluateDeploymentPoliciesRequest,com.azure.core.util.Context)` was added
* `evaluateDeploymentPolicies(java.lang.String,java.lang.String,models.EvaluateDeploymentPoliciesRequest)` was added

#### `models.RaiPolicy$Definition` was modified

* `withIfNoneMatch(java.lang.String)` was added
* `withIfMatch(java.lang.String)` was added

#### `CognitiveServicesManager` was modified

* `projectCostControls()` was added
* `managedComputeUsagesOperationGroups()` was added
* `raiRegos()` was added
* `computes()` was added
* `computeOperations()` was added
* `workbenches()` was added
* `arcDeployments()` was added
* `attachedAksClusters()` was added
* `raiBindings()` was added
* `accountCostControls()` was added
* `managedComputeDeployments()` was added
* `adapterDeployments()` was added

#### `models.ProjectProperties` was modified

* `toolControls()` was added
* `withToolControls(models.ToolControls)` was added
* `withCapabilitySettings(models.CapabilitySettings)` was added
* `capabilitySettings()` was added

#### `models.ProvisioningState` was modified

* `EXTENSION_UNREACHABLE` was added

#### `models.Account` was modified

* `evaluateDeploymentPoliciesWithResponse(models.EvaluateDeploymentPoliciesRequest,com.azure.core.util.Context)` was added
* `evaluateDeploymentPolicies(models.EvaluateDeploymentPoliciesRequest)` was added

#### `models.AccountProperties` was modified

* `capabilitySettings()` was added
* `withCapabilitySettings(models.CapabilitySettings)` was added
* `withAgentHostingConfigurations(java.util.List)` was added
* `withFoundryAutoUpgrade(models.FoundryAutoUpgrade)` was added
* `withCostControlConnections(models.CostControlConnections)` was added
* `agentHostingConfigurations()` was added
* `foundryAutoUpgrade()` was added
* `costControlConnections()` was added

#### `models.ConnectionCategory` was modified

* `OPEN_API` was added

#### `models.RaiPolicyContentSource` was modified

* `POST_MODEL_CALL` was added
* `AGENT_SHUTDOWN` was added
* `PRE_MODEL_CALL` was added
* `AGENT_STARTUP` was added

#### `models.RaiPolicyProperties` was modified

* `format()` was added
* `withFormat(models.RaiPolicyFormat)` was added
* `acs()` was added
* `acsRegos()` was added
* `customExternalSafetyProviders()` was added
* `withAcs(models.RaiAcsManifest)` was added
* `withCustomExternalSafetyProviders(java.util.List)` was added
* `withAcsRegos(java.util.List)` was added

#### `models.DeploymentProperties` was modified

* `speculativeDecoding()` was added
* `withSpeculativeDecoding(models.DeploymentSpeculativeDecoding)` was added

#### `models.RaiPolicies` was modified

* `deleteByIdWithResponse(java.lang.String,java.lang.String,com.azure.core.util.Context)` was added
* `delete(java.lang.String,java.lang.String,java.lang.String,java.lang.String,com.azure.core.util.Context)` was added

#### `models.RaiPolicy$Update` was modified

* `withIfNoneMatch(java.lang.String)` was added
* `withIfMatch(java.lang.String)` was added

## 1.5.0 (2026-11-11)

- Azure Resource Manager CognitiveServices client library for Java. This package contains Microsoft Azure SDK for CognitiveServices Management SDK. Cognitive Services Management Client. Package api-version 2026-11-01. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Breaking Changes

#### `models.CustomTopicConfig` was removed

#### `models.DefenderForAISettingResult` was removed

#### `models.AccountModelListResult` was removed

#### `models.RaiContentFilterListResult` was removed

#### `models.RaiTopicResult` was removed

#### `models.CommitmentPlanAccountAssociationListResult` was removed

#### `models.RaiBlockListItemsResult` was removed

#### `models.DeploymentSkuListResult` was removed

#### `models.NetworkSecurityPerimeterConfigurationList` was removed

#### `models.DeploymentListResult` was removed

#### `models.RaiPolicyListResult` was removed

#### `models.AzureEntityResource` was removed

#### `models.ProjectListResult` was removed

#### `models.OperationListResult` was removed

#### `models.EncryptionScopeListResult` was removed

#### `models.ModelCapacityListResult` was removed

#### `models.ModelListResult` was removed

#### `models.CommitmentPlanListResult` was removed

#### `models.AccountListResult` was removed

#### `models.CommitmentTierListResult` was removed

#### `models.RaiTopicConfig` was removed

#### `models.ResourceSkuListResult` was removed

#### `models.QuotaTierListResult` was removed

#### `models.ConnectionPropertiesV2BasicResourceArmPaginatedResult` was removed

#### `models.RaiBlockListResult` was removed

#### `models.RegenerateKeyParameters` was modified

* `validate()` was removed

#### `models.Sku` was modified

* `validate()` was removed

#### `models.ResourceSkuRestrictions` was modified

* `ResourceSkuRestrictions()` was changed to private access
* `withType(models.ResourceSkuRestrictionsType)` was removed
* `withRestrictionInfo(models.ResourceSkuRestrictionInfo)` was removed
* `validate()` was removed
* `withValues(java.util.List)` was removed
* `withReasonCode(models.ResourceSkuRestrictionsReasonCode)` was removed

#### `models.ApiProperties` was modified

* `validate()` was removed

#### `models.NetworkSecurityPerimeterConfigurationProperties` was modified

* `NetworkSecurityPerimeterConfigurationProperties()` was changed to private access
* `withProvisioningIssues(java.util.List)` was removed
* `withNetworkSecurityPerimeter(models.NetworkSecurityPerimeter)` was removed
* `withResourceAssociation(models.NetworkSecurityPerimeterConfigurationAssociationInfo)` was removed
* `validate()` was removed
* `withProfile(models.NetworkSecurityPerimeterProfileInfo)` was removed

#### `models.DeploymentCapacitySettings` was modified

* `validate()` was removed

#### `models.OperationDisplay` was modified

* `OperationDisplay()` was changed to private access
* `validate()` was removed

#### `models.CheckSkuAvailabilityParameter` was modified

* `validate()` was removed

#### `models.RaiBlocklistItems` was modified

* `batchDeleteWithResponse(java.lang.String,java.lang.String,java.lang.String,java.lang.Object,com.azure.core.util.Context)` was removed
* `batchDelete(java.lang.String,java.lang.String,java.lang.String,java.lang.Object)` was removed

#### `models.NetworkSecurityPerimeterAccessRule` was modified

* `NetworkSecurityPerimeterAccessRule()` was changed to private access
* `withProperties(models.NetworkSecurityPerimeterAccessRuleProperties)` was removed
* `validate()` was removed
* `withName(java.lang.String)` was removed

#### `models.CapabilityHostProperties` was modified

* `validate()` was removed

#### `models.ConnectionPropertiesV2` was modified

* `validate()` was removed

#### `models.ConnectionAccessKey` was modified

* `validate()` was removed

#### `models.CustomKeysConnectionProperties` was modified

* `validate()` was removed

#### `models.PrivateLinkResource` was modified

* `PrivateLinkResource()` was changed to private access
* `validate()` was removed
* `withProperties(models.PrivateLinkResourceProperties)` was removed

#### `models.RaiBlocklistProperties` was modified

* `validate()` was removed

#### `models.SkuAvailability` was modified

* `SkuAvailability()` was changed to private access
* `withSkuName(java.lang.String)` was removed
* `validate()` was removed
* `withKind(java.lang.String)` was removed
* `withMessage(java.lang.String)` was removed
* `withReason(java.lang.String)` was removed
* `withType(java.lang.String)` was removed
* `withSkuAvailable(java.lang.Boolean)` was removed

#### `models.RequestMatchPattern` was modified

* `RequestMatchPattern()` was changed to private access
* `validate()` was removed
* `withMethod(java.lang.String)` was removed
* `withPath(java.lang.String)` was removed

#### `models.AccountKeyAuthTypeConnectionProperties` was modified

* `validate()` was removed

#### `models.NetworkSecurityPerimeterAccessRulePropertiesSubscriptionsItem` was modified

* `NetworkSecurityPerimeterAccessRulePropertiesSubscriptionsItem()` was changed to private access
* `withId(java.lang.String)` was removed
* `validate()` was removed

#### `models.CommitmentQuota` was modified

* `CommitmentQuota()` was changed to private access
* `validate()` was removed
* `withUnit(java.lang.String)` was removed
* `withQuantity(java.lang.Long)` was removed

#### `models.AccessKeyAuthTypeConnectionProperties` was modified

* `validate()` was removed

#### `models.ConnectionApiKey` was modified

* `validate()` was removed

#### `models.ModelCapacityCalculatorWorkloadRequestParam` was modified

* `validate()` was removed

#### `models.ReplacementConfig` was modified

* `ReplacementConfig()` was changed to private access
* `validate()` was removed
* `withUpgradeOnExpiryLeadTimeDays(java.lang.Integer)` was removed
* `withAutoUpgradeStartDate(java.time.OffsetDateTime)` was removed
* `withTargetModelName(java.lang.String)` was removed
* `withTargetModelVersion(java.lang.String)` was removed

#### `models.CalculateModelCapacityParameter` was modified

* `validate()` was removed

#### `models.UserOwnedStorage` was modified

* `validate()` was removed

#### `models.CheckDomainAvailabilityParameter` was modified

* `validate()` was removed

#### `models.NetworkSecurityPerimeterProfileInfo` was modified

* `NetworkSecurityPerimeterProfileInfo()` was changed to private access
* `withAccessRules(java.util.List)` was removed
* `withDiagnosticSettingsVersion(java.lang.Long)` was removed
* `withName(java.lang.String)` was removed
* `validate()` was removed
* `withAccessRulesVersion(java.lang.Long)` was removed
* `withEnabledLogCategories(java.util.List)` was removed

#### `models.ModelSku` was modified

* `ModelSku()` was changed to private access
* `withDeprecationDate(java.time.OffsetDateTime)` was removed
* `withUsageName(java.lang.String)` was removed
* `withName(java.lang.String)` was removed
* `withCapacity(models.CapacityConfig)` was removed
* `withCost(java.util.List)` was removed
* `withRateLimits(java.util.List)` was removed
* `validate()` was removed

#### `models.ProjectProperties` was modified

* `validate()` was removed

#### `models.RaiBlocklistItemProperties` was modified

* `validate()` was removed

#### `models.CommitmentPlanAssociation` was modified

* `CommitmentPlanAssociation()` was changed to private access
* `validate()` was removed
* `withCommitmentPlanId(java.lang.String)` was removed
* `withCommitmentPlanLocation(java.lang.String)` was removed

#### `models.RaiPolicyProperties` was modified

* `customTopics()` was removed
* `validate()` was removed
* `withCustomTopics(java.util.List)` was removed

#### `models.SkuChangeInfo` was modified

* `SkuChangeInfo()` was changed to private access
* `validate()` was removed
* `withCountOfUpgradesAfterDowngrades(java.lang.Float)` was removed
* `withLastChangeDate(java.lang.String)` was removed
* `withCountOfDowngrades(java.lang.Float)` was removed

#### `models.NetworkSecurityPerimeterConfigurationAssociationInfo` was modified

* `NetworkSecurityPerimeterConfigurationAssociationInfo()` was changed to private access
* `withName(java.lang.String)` was removed
* `validate()` was removed
* `withAccessMode(java.lang.String)` was removed

#### `models.DeploymentProperties` was modified

* `validate()` was removed

#### `models.QuotaLimit` was modified

* `QuotaLimit()` was changed to private access
* `withRenewalPeriod(java.lang.Float)` was removed
* `withRules(java.util.List)` was removed
* `withCount(java.lang.Float)` was removed
* `validate()` was removed

#### `models.OAuth2AuthTypeConnectionProperties` was modified

* `validate()` was removed

#### `models.ApiKeyAuthConnectionProperties` was modified

* `validate()` was removed

#### `models.RaiBlocklistItemBulkRequest` was modified

* `validate()` was removed

#### `models.MetricName` was modified

* `MetricName()` was changed to private access
* `validate()` was removed
* `withLocalizedValue(java.lang.String)` was removed
* `withValue(java.lang.String)` was removed

#### `models.AccountSku` was modified

* `AccountSku()` was changed to private access
* `withResourceType(java.lang.String)` was removed
* `withSku(models.Sku)` was removed
* `validate()` was removed

#### `models.MultiRegionSettings` was modified

* `validate()` was removed

#### `models.PatchResourceTags` was modified

* `validate()` was removed

#### `models.ConnectionUsernamePassword` was modified

* `validate()` was removed

#### `models.NetworkInjection` was modified

* `validate()` was removed

#### `models.ModelDeprecationInfo` was modified

* `ModelDeprecationInfo()` was changed to private access
* `validate()` was removed
* `withInference(java.lang.String)` was removed
* `withFineTune(java.lang.String)` was removed
* `withDeprecationStatus(models.DeprecationStatus)` was removed

#### `models.PrivateLinkServiceConnectionState` was modified

* `validate()` was removed

#### `models.QuotaTierUpgradeEligibilityInfo` was modified

* `QuotaTierUpgradeEligibilityInfo()` was changed to private access
* `validate()` was removed
* `withUpgradeAvailabilityStatus(models.UpgradeAvailabilityStatus)` was removed
* `withUpgradeUnavailabilityReason(java.lang.String)` was removed
* `withNextTierName(java.lang.String)` was removed
* `withUpgradeApplicableDate(java.time.OffsetDateTime)` was removed

#### `models.BillingMeterInfo` was modified

* `BillingMeterInfo()` was changed to private access
* `validate()` was removed
* `withUnit(java.lang.String)` was removed
* `withMeterId(java.lang.String)` was removed
* `withName(java.lang.String)` was removed

#### `models.ConnectionOAuth2` was modified

* `validate()` was removed
* `java.util.UUID clientId()` -> `java.lang.String clientId()`
* `withClientId(java.util.UUID)` was removed

#### `models.ConnectionServicePrincipal` was modified

* `validate()` was removed

#### `models.ConnectionSharedAccessSignature` was modified

* `validate()` was removed

#### `models.ProvisioningIssueProperties` was modified

* `ProvisioningIssueProperties()` was changed to private access
* `validate()` was removed
* `withDescription(java.lang.String)` was removed
* `withSuggestedResourceIds(java.util.List)` was removed
* `withSeverity(java.lang.String)` was removed
* `withIssueType(java.lang.String)` was removed
* `withSuggestedAccessRules(java.util.List)` was removed

#### `models.ResourceBase` was modified

* `validate()` was removed

#### `models.VirtualNetworkRule` was modified

* `validate()` was removed

#### `models.ServicePrincipalAuthTypeConnectionProperties` was modified

* `validate()` was removed

#### `models.ThrottlingRule` was modified

* `ThrottlingRule()` was changed to private access
* `validate()` was removed
* `withKey(java.lang.String)` was removed
* `withMatchPatterns(java.util.List)` was removed
* `withMinCount(java.lang.Float)` was removed
* `withCount(java.lang.Float)` was removed
* `withDynamicThrottlingEnabled(java.lang.Boolean)` was removed
* `withRenewalPeriod(java.lang.Float)` was removed

#### `models.AbusePenalty` was modified

* `AbusePenalty()` was changed to private access
* `withExpiration(java.time.OffsetDateTime)` was removed
* `withRateLimitPercentage(java.lang.Float)` was removed
* `withAction(models.AbusePenaltyAction)` was removed
* `validate()` was removed

#### `models.CommitmentCost` was modified

* `CommitmentCost()` was changed to private access
* `withOverageMeterId(java.lang.String)` was removed
* `validate()` was removed
* `withCommitmentMeterId(java.lang.String)` was removed

#### `models.NetworkSecurityPerimeterAccessRuleProperties` was modified

* `NetworkSecurityPerimeterAccessRuleProperties()` was changed to private access
* `withDirection(models.NspAccessRuleDirection)` was removed
* `withAddressPrefixes(java.util.List)` was removed
* `withFullyQualifiedDomainNames(java.util.List)` was removed
* `validate()` was removed
* `withNetworkSecurityPerimeters(java.util.List)` was removed
* `withSubscriptions(java.util.List)` was removed

#### `models.PatchResourceTagsAndSku` was modified

* `validate()` was removed

#### `models.CapacityConfig` was modified

* `CapacityConfig()` was changed to private access
* `withDefaultProperty(java.lang.Integer)` was removed
* `validate()` was removed
* `withStep(java.lang.Integer)` was removed
* `withMaximum(java.lang.Integer)` was removed
* `withMinimum(java.lang.Integer)` was removed
* `withAllowedValues(java.util.List)` was removed

#### `models.RaiContentFilterProperties` was modified

* `RaiContentFilterProperties()` was changed to private access
* `validate()` was removed
* `withIsMultiLevelFilter(java.lang.Boolean)` was removed
* `withName(java.lang.String)` was removed
* `withSource(models.RaiPolicyContentSource)` was removed

#### `models.ModelSkuCapacityProperties` was modified

* `ModelSkuCapacityProperties()` was changed to private access
* `withSkuName(java.lang.String)` was removed
* `withModel(models.DeploymentModel)` was removed
* `validate()` was removed
* `withAvailableCapacity(java.lang.Float)` was removed
* `withAvailableFinetuneCapacity(java.lang.Float)` was removed

#### `models.SkuCapability` was modified

* `SkuCapability()` was changed to private access
* `withName(java.lang.String)` was removed
* `withValue(java.lang.String)` was removed
* `validate()` was removed

#### `models.NetworkRuleSet` was modified

* `validate()` was removed

#### `models.Usage` was modified

* Changed from a class to an interface.
* `Usage()` was removed
* `withLimit(java.lang.Double)` was removed
* `withUnit(models.UnitType)` was removed
* `withStatus(models.QuotaUsageStatus)` was removed
* `toJson(com.azure.json.JsonWriter)` was removed
* `withCurrentValue(java.lang.Double)` was removed
* `validate()` was removed
* `withQuotaPeriod(java.lang.String)` was removed
* `fromJson(com.azure.json.JsonReader)` was removed
* `withName(models.MetricName)` was removed
* `withNextResetTime(java.lang.String)` was removed

#### `models.Encryption` was modified

* `validate()` was removed

#### `models.PatAuthTypeConnectionProperties` was modified

* `validate()` was removed

#### `models.NoneAuthTypeConnectionProperties` was modified

* `validate()` was removed

#### `models.RaiBlocklistConfig` was modified

* `validate()` was removed

#### `models.RegionSetting` was modified

* `validate()` was removed

#### `models.ProvisioningIssue` was modified

* `ProvisioningIssue()` was changed to private access
* `validate()` was removed
* `withProperties(models.ProvisioningIssueProperties)` was removed
* `withName(java.lang.String)` was removed

#### `models.Identity` was modified

* `validate()` was removed

#### `models.CommitmentPeriod` was modified

* `validate()` was removed

#### `models.PrivateEndpoint` was modified

* `validate()` was removed

#### `models.NetworkSecurityPerimeter` was modified

* `NetworkSecurityPerimeter()` was changed to private access
* `validate()` was removed
* `withId(java.lang.String)` was removed
* `withPerimeterGuid(java.lang.String)` was removed
* `withLocation(java.lang.String)` was removed

#### `models.ConnectionUpdateContent` was modified

* `validate()` was removed

#### `models.ConnectionManagedIdentity` was modified

* `validate()` was removed

#### `models.RaiTopicProperties` was modified

* `validate()` was removed

#### `models.RaiPolicyContentFilter` was modified

* `validate()` was removed

#### `models.CustomKeys` was modified

* `validate()` was removed

#### `models.UserOwnedAmlWorkspace` was modified

* `validate()` was removed

#### `models.DeploymentModel` was modified

* `validate()` was removed

#### `models.RaiMonitorConfig` was modified

* `validate()` was removed

#### `models.AccountProperties` was modified

* `validate()` was removed

#### `models.ManagedIdentityAuthTypeConnectionProperties` was modified

* `validate()` was removed

#### `models.PrivateEndpointConnectionProperties` was modified

* `validate()` was removed

#### `models.ResourceSkuRestrictionInfo` was modified

* `ResourceSkuRestrictionInfo()` was changed to private access
* `withZones(java.util.List)` was removed
* `validate()` was removed
* `withLocations(java.util.List)` was removed

#### `models.CalculateModelCapacityResultEstimatedCapacity` was modified

* `CalculateModelCapacityResultEstimatedCapacity()` was changed to private access
* `withValue(java.lang.Integer)` was removed
* `validate()` was removed
* `withDeployableValue(java.lang.Integer)` was removed

#### `models.ModelCapacityCalculatorWorkload` was modified

* `validate()` was removed

#### `models.ProjectCapabilityHosts` was modified

* `createOrUpdate(java.lang.String,java.lang.String,java.lang.String,java.lang.String,fluent.models.CapabilityHostInner)` was removed
* `models.CapabilityHost get(java.lang.String,java.lang.String,java.lang.String,java.lang.String)` -> `models.ProjectCapabilityHost get(java.lang.String,java.lang.String,java.lang.String,java.lang.String)`
* `createOrUpdate(java.lang.String,java.lang.String,java.lang.String,java.lang.String,fluent.models.CapabilityHostInner,com.azure.core.util.Context)` was removed

#### `models.KeyVaultProperties` was modified

* `validate()` was removed

#### `models.EncryptionScopeProperties` was modified

* `validate()` was removed

#### `models.UserAssignedIdentity` was modified

* `validate()` was removed

#### `models.ConnectionAccountKey` was modified

* `validate()` was removed

#### `models.DeploymentScaleSettings` was modified

* `validate()` was removed

#### `models.SasAuthTypeConnectionProperties` was modified

* `validate()` was removed

#### `models.UsernamePasswordAuthTypeConnectionProperties` was modified

* `validate()` was removed

#### `models.AadAuthTypeConnectionProperties` was modified

* `validate()` was removed

#### `models.CallRateLimit` was modified

* `CallRateLimit()` was changed to private access
* `withCount(java.lang.Float)` was removed
* `withRules(java.util.List)` was removed
* `validate()` was removed
* `withRenewalPeriod(java.lang.Float)` was removed

#### `models.CommitmentPlanProperties` was modified

* `validate()` was removed

#### `models.PrivateLinkResourceProperties` was modified

* `PrivateLinkResourceProperties()` was changed to private access
* `withRequiredZoneNames(java.util.List)` was removed
* `validate()` was removed

#### `models.IpRule` was modified

* `validate()` was removed

#### `models.QuotaTierProperties` was modified

* `validate()` was removed

#### `models.CustomBlocklistConfig` was modified

* `validate()` was removed

#### `models.ConnectionPersonalAccessToken` was modified

* `validate()` was removed

### Features Added

* `models.SafetyProviderConfig` was added

* `models.ServiceTagOutboundRuleDestination` was added

* `models.AgentApplication$Update` was added

* `models.RaiEgressManagedIdentityRef` was added

* `models.RaiEgressHeaderValueRef` was added

* `models.HostedAgentDeployment` was added

* `models.AgentDeploymentType` was added

* `models.ProjectCapabilityHostProperties` was added

* `models.IdentityKind` was added

* `models.AgenticApplicationProperties` was added

* `models.CertificateBundleReference` was added

* `models.PrivateEndpointOutboundRule` was added

* `models.OutboundRuleBasicResource$Definition` was added

* `models.AgentDeploymentProvisioningState` was added

* `models.ProjectCapabilityHost` was added

* `models.AgentReference` was added

* `models.ProjectCapabilityHost$DefinitionStages` was added

* `models.ApplicationTrafficRoutingPolicy` was added

* `models.ManagedComputeCapacities` was added

* `models.RaiExternalSafetyProviderSchema$DefinitionStages` was added

* `models.ManagedNetworkSettings` was added

* `models.AgentDeploymentProperties` was added

* `models.TrafficRoutingProtocol` was added

* `models.RaiEgressHeaderTransform` was added

* `models.RaiToolLabels` was added

* `models.RaiExternalSafetyProviderSchema$Definition` was added

* `models.OutboundRuleBasicResource$UpdateStages` was added

* `models.OutboundRules` was added

* `models.ManagedNetworkSettingsProperties` was added

* `models.RaiExternalSafetyProviderSchema$Update` was added

* `models.RaiSafetyProviderConfig` was added

* `models.ManagedNetworkSettingsPropertiesBasicResource` was added

* `models.AgentReferenceResourceArmPaginatedResult` was added

* `models.ProjectCapabilityHost$Definition` was added

* `models.VersionedAgentReference` was added

* `models.OutboundRuleBasicResource$DefinitionStages` was added

* `models.IsolationMode` was added

* `models.ManagedNetworkSettingsPropertiesBasicResource$UpdateStages` was added

* `models.RaiToolLabel$DefinitionStages` was added

* `models.AgentDeployment$UpdateStages` was added

* `models.RaiEgressSecretRef` was added

* `models.ManagedComputeCapacity` was added

* `models.RaiEgressRewriteTarget` was added

* `models.AgentApplications` was added

* `models.OrganizationSharedBuiltInAuthorizationPolicy` was added

* `models.ServiceTagOutboundRule` was added

* `models.QuotaScopeType` was added

* `models.ManagedNetworkProvisionOptions` was added

* `models.RaiActionType` was added

* `models.RaiExternalSafetyProviderSchemaProperties` was added

* `models.AgentApplication$Definition` was added

* `models.ManagedNetworkSettingsPropertiesBasicResource$DefinitionStages` was added

* `models.ProjectCapabilityHost$Update` was added

* `models.TrustedCertificateSourceType` was added

* `models.RaiEgressRuleType` was added

* `models.OutboundRulesOperations` was added

* `models.RaiEgressRule` was added

* `models.RaiEgressPolicyConfig` was added

* `models.RaiToolLabel` was added

* `models.OutboundRuleBasicResource$Update` was added

* `models.RuleStatus` was added

* `models.ManagedNetworkStatus` was added

* `models.IdentityManagementType` was added

* `models.AgentDeployment$Definition` was added

* `models.RaiExternalSafetyProviderSchema` was added

* `models.RaiToolLabel$UpdateStages` was added

* `models.RaiToolLabel$Definition` was added

* `models.ServiceTier` was added

* `models.RaiEgressDefaultAction` was added

* `models.OutboundRule` was added

* `models.IdentityProvisioningState` was added

* `models.RuleAction` was added

* `models.ManagedNetworkProvisioningState` was added

* `models.ApplicationAuthorizationPolicy` was added

* `models.AgentApplication$UpdateStages` was added

* `models.DeploymentState` was added

* `models.TrustedCertificateSource` was added

* `models.AssignedIdentity` was added

* `models.ManagedAgentDeployment` was added

* `models.FirewallSku` was added

* `models.PrivateEndpointOutboundRuleDestination` was added

* `models.ManagedNetworkSettingsPropertiesBasicResource$Update` was added

* `models.OutboundRuleBasicResource` was added

* `models.RaiToolLabelPropertiesAccountScope` was added

* `models.ManagedNetworkSettingsOperations` was added

* `models.ChannelsBuiltInAuthorizationPolicy` was added

* `models.AgentApplication$DefinitionStages` was added

* `models.RaiEgressHeaderOperation` was added

* `models.RoleBasedBuiltInAuthorizationPolicy` was added

* `models.RaiExternalSafetyProvidersOperations` was added

* `models.AgentProtocolVersion` was added

* `models.DeploymentSizeCapacity` was added

* `models.FqdnOutboundRule` was added

* `models.RoutingMode` was added

* `models.AgentProtocol` was added

* `models.ManagedNetworkSettingsBasicResource` was added

* `models.AgentDeployment$DefinitionStages` was added

* `models.RaiToolLabelPropertiesProjectScopesItem` was added

* `models.ManagedNetworkProvisionStatus` was added

* `models.AgentDeploymentState` was added

* `models.ManagedComputeCapacityProperties` was added

* `models.RaiExternalSafetyProviders` was added

* `models.ManagedNetworkKind` was added

* `models.SubscriptionRaiPolicies` was added

* `models.RaiEgressRuleMatch` was added

* `models.ProjectCapabilityHost$UpdateStages` was added

* `models.RaiEgressScheme` was added

* `models.ManagedNetworkSettingsEx` was added

* `models.RaiExternalSafetyProviderSchema$UpdateStages` was added

* `models.RaiEgressMode` was added

* `models.AgenticApplicationProvisioningState` was added

* `models.AgentDeployment$Update` was added

* `models.TrafficRoutingRule` was added

* `models.RaiEgressRuleActionType` was added

* `models.AgentDeployment` was added

* `models.RaiEgressRuleAction` was added

* `models.RuleType` was added

* `models.AgentReferenceProperties` was added

* `models.AgentApplication` was added

* `models.RaiToolLabelProperties` was added

* `models.DeploymentRouting` was added

* `models.RuleCategory` was added

* `models.BuiltInAuthorizationScheme` was added

* `models.ManagedNetworkSettingsPropertiesBasicResource$Definition` was added

* `models.AgentDeployments` was added

* `models.ManagedNetworkProvisions` was added

* `models.TestRaiExternalSafetyProviders` was added

* `models.RaiToolLabel$Update` was added

#### `models.RaiBlocklistItems` was modified

* `batchDelete(java.lang.String,java.lang.String,java.lang.String,java.util.List)` was added
* `batchDeleteWithResponse(java.lang.String,java.lang.String,java.lang.String,java.util.List,com.azure.core.util.Context)` was added

#### `models.CapabilityHostProperties` was modified

* `enablePublicHostingEnvironment()` was added
* `withEnablePublicHostingEnvironment(java.lang.Boolean)` was added

#### `models.ConnectionAuthType` was modified

* `AGENTIC_IDENTITY_TOKEN` was added
* `PROJECT_MANAGED_IDENTITY` was added
* `AGENTIC_USER` was added
* `AGENT_USER_IMPERSONATION` was added
* `USER_ENTRA_TOKEN` was added
* `ACCOUNT_MANAGED_IDENTITY` was added
* `DELEGATED_SAS` was added

#### `CognitiveServicesManager` was modified

* `managedNetworkProvisions()` was added
* `outboundRulesOperations()` was added
* `raiToolLabels()` was added
* `agentApplications()` was added
* `testRaiExternalSafetyProviders()` was added
* `subscriptionRaiPolicies()` was added
* `managedNetworkSettingsOperations()` was added
* `outboundRules()` was added
* `agentDeployments()` was added
* `raiExternalSafetyProvidersOperations()` was added
* `raiExternalSafetyProviders()` was added
* `managedComputeCapacities()` was added

#### `models.RaiPolicyContentSource` was modified

* `POST_RUN` was added
* `PRE_RUN` was added
* `POST_TOOL_CALL` was added
* `PRE_TOOL_CALL` was added

#### `models.RaiPolicyProperties` was modified

* `withEgressPolicy(models.RaiEgressPolicyConfig)` was added
* `safetyProviders()` was added
* `withSafetyProviders(java.util.List)` was added
* `egressPolicy()` was added

#### `models.DeploymentProperties` was modified

* `withDeploymentState(models.DeploymentState)` was added
* `routing()` was added
* `withContextCacheContainerId(java.lang.String)` was added
* `serviceTier()` was added
* `withRouting(models.DeploymentRouting)` was added
* `contextCacheContainerId()` was added
* `withServiceTier(models.ServiceTier)` was added
* `deploymentState()` was added

#### `models.ConnectionOAuth2` was modified

* `withClientId(java.lang.String)` was added

#### `models.ModelSkuCapacityProperties` was modified

* `scopeId()` was added
* `scopeType()` was added

#### `models.Usage` was modified

* `id()` was added
* `scopeType()` was added
* `scopeId()` was added
* `innerModel()` was added
* `type()` was added

#### `models.AccountCapabilityHosts` was modified

* `list(java.lang.String,java.lang.String)` was added
* `list(java.lang.String,java.lang.String,com.azure.core.util.Context)` was added

#### `models.RaiPolicyContentFilter` was modified

* `withAction(models.RaiActionType)` was added
* `action()` was added

#### `models.AccountProperties` was modified

* `trustedCertificateSources()` was added
* `a365LoggingEnabled()` was added
* `withTrustedCertificateSources(java.util.List)` was added
* `withA365LoggingEnabled(java.lang.Boolean)` was added

#### `models.Deployment` was modified

* `pauseWithResponse(com.azure.core.util.Context)` was added
* `resumeWithResponse(com.azure.core.util.Context)` was added
* `pause()` was added
* `resume()` was added

#### `models.ConnectionCategory` was modified

* `DATABRICKS` was added
* `POWER_PLATFORM_ENVIRONMENT` was added
* `REMOTE_TOOL` was added
* `SHAREPOINT` was added
* `APP_INSIGHTS` was added
* `MICROSOFT_FABRIC` was added
* `GROUNDING_WITH_CUSTOM_SEARCH` was added
* `API_MANAGEMENT` was added
* `MODEL_GATEWAY` was added
* `AZURE_CONTAINER_APP_ENVIRONMENT` was added
* `REMOTE_A2A` was added
* `APP_CONFIG` was added
* `GROUNDING_WITH_BING_SEARCH` was added
* `AZURE_KEY_VAULT` was added

#### `models.ProjectCapabilityHosts` was modified

* `deleteById(java.lang.String)` was added
* `define(java.lang.String)` was added
* `deleteByIdWithResponse(java.lang.String,com.azure.core.util.Context)` was added
* `list(java.lang.String,java.lang.String,java.lang.String)` was added
* `list(java.lang.String,java.lang.String,java.lang.String,com.azure.core.util.Context)` was added
* `getByIdWithResponse(java.lang.String,com.azure.core.util.Context)` was added
* `getById(java.lang.String)` was added

#### `models.Deployments` was modified

* `resume(java.lang.String,java.lang.String,java.lang.String)` was added
* `pauseWithResponse(java.lang.String,java.lang.String,java.lang.String,com.azure.core.util.Context)` was added
* `resumeWithResponse(java.lang.String,java.lang.String,java.lang.String,com.azure.core.util.Context)` was added
* `pause(java.lang.String,java.lang.String,java.lang.String)` was added

## 1.5.0-beta.5 (2026-10-10)

- Azure Resource Manager CognitiveServices client library for Java. This package contains Microsoft Azure SDK for CognitiveServices Management SDK. Cognitive Services Management Client. Package api-version 2026-09-15-preview. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Breaking Changes

#### `models.Workbench$Definition` was modified

* `withRegion(java.lang.String)` was removed
* `withTags(java.util.Map)` was removed
* `withRegion(com.azure.core.management.Region)` was removed

#### `models.Workbench$Update` was modified

* `withTags(java.util.Map)` was removed
* `withProperties(models.WorkbenchProperties)` was removed

#### `models.Compute$Update` was modified

* `withTags(java.util.Map)` was removed

#### `models.WorkbenchProperties` was modified

* `models.ComputeProvisioningState provisioningState()` -> `models.WorkbenchProvisioningState provisioningState()`

#### `models.Compute$Definition` was modified

* `withTags(java.util.Map)` was removed

#### `models.RaiPolicies` was modified

* `deleteByIdWithResponse(java.lang.String,com.azure.core.util.Context)` was removed
* `delete(java.lang.String,java.lang.String,java.lang.String,com.azure.core.util.Context)` was removed

#### `models.Compute` was modified

* `tags()` was removed

#### `models.Workbench` was modified

* `regionName()` was removed
* `tags()` was removed
* `location()` was removed
* `region()` was removed

### Features Added

* `models.CostControlPatchProperties` was added

* `models.CostControlPeriod` was added

* `models.RaiAcsInterventionPoint` was added

* `models.CostControlsCreateOrUpdateHeaders` was added

* `models.RaiBinding$UpdateStages` was added

* `models.RaiAcsPolicyTarget` was added

* `models.RaiBindings` was added

* `models.CostControlDimension` was added

* `models.CostControlPatch` was added

* `models.CostControlsGetHeaders` was added

* `models.CostControlThresholdType` was added

* `models.RaiPoliciesCreateOrUpdateResponse` was added

* `models.WorkbenchProvisioningState` was added

* `models.RaiRegos` was added

* `models.RaiAcsManifest` was added

* `models.RaiRegosGetHeaders` was added

* `models.RaiAcsEmptyObject` was added

* `models.RaiAcsPolicyDefinitionType` was added

* `models.CostControlUnit` was added

* `models.RaiBindingsCreateOrUpdateHeaders` was added

* `models.AdapterDeployment$Update` was added

* `models.AdapterDeployment$DefinitionStages` was added

* `models.CostControlConnections` was added

* `models.RaiBinding` was added

* `models.RaiBindingProperties` was added

* `models.RaiAcsInterventionPoints` was added

* `models.RaiRegosCreateOrUpdateResponse` was added

* `models.CostControl$Update` was added

* `models.AdapterDeploymentsGetHeaders` was added

* `models.RaiRegoReference` was added

* `models.AdapterDeployment` was added

* `models.WorkbenchUpdateProperties` was added

* `models.RaiBindingsGetResponse` was added

* `models.RaiRego$UpdateStages` was added

* `models.CostControlRule` was added

* `models.RaiAcsToolInterventionPoint` was added

* `models.RaiAcsToolDefinition` was added

* `models.CostControlThresholdAction` was added

* `models.CostControl$Definition` was added

* `models.AdapterDeploymentLastOperation` was added

* `models.AdapterDeployment$UpdateStages` was added

* `models.RaiPolicyFormat` was added

* `models.CostControl$UpdateStages` was added

* `models.RaiBindingsGetHeaders` was added

* `models.RaiRegosGetResponse` was added

* `models.RaiAcsModerationSubjectFormat` was added

* `models.CostControlMatch` was added

* `models.RaiAcsPolicyTargetKind` was added

* `models.AdapterDeploymentOperationType` was added

* `models.RaiBinding$Definition` was added

* `models.RaiBinding$Update` was added

* `models.AdapterDeploymentOperationState` was added

* `models.RaiRegoEncoding` was added

* `models.RaiBindingsCreateOrUpdateResponse` was added

* `models.RaiAcsToolNameSelector` was added

* `models.RaiPoliciesGetHeaders` was added

* `models.CostControlProperties` was added

* `models.RaiRego` was added

* `models.WorkbenchUpdate` was added

* `models.RaiRego$Definition` was added

* `models.RaiAcsPolicyBinding` was added

* `models.RaiAcsHarmConfiguration` was added

* `models.AdapterDeployment$Definition` was added

* `models.AdapterDeploymentProperties` was added

* `models.AdapterDeploymentsGetResponse` was added

* `models.CostControls` was added

* `models.WorkbenchStatus` was added

* `models.RaiPolicyCustomExternalSafetyProviderReference` was added

* `models.CostControlDimensionType` was added

* `models.CostControlsUpdateResponse` was added

* `models.RaiPoliciesGetResponse` was added

* `models.RaiBinding$DefinitionStages` was added

* `models.CostControl$DefinitionStages` was added

* `models.RaiRegoProperties` was added

* `models.RaiAcsModerationBindingExtension` was added

* `models.GatedModelAccessProperties` was added

* `models.CostControlThreshold` was added

* `models.RaiAcsRegoPolicyDefinition` was added

* `models.RaiRego$DefinitionStages` was added

* `models.RaiPoliciesCreateOrUpdateHeaders` was added

* `models.CostControlsGetResponse` was added

* `models.RaiRego$Update` was added

* `models.RaiRegosCreateOrUpdateHeaders` was added

* `models.CostControl` was added

* `models.RaiAcsHarmCategory` was added

* `models.CostControlsCreateOrUpdateResponse` was added

* `models.AdapterDeployments` was added

* `models.CostControlsUpdateHeaders` was added

#### `models.RaiPolicy$Definition` was modified

* `withIfMatch(java.lang.String)` was added
* `withIfNoneMatch(java.lang.String)` was added

#### `CognitiveServicesManager` was modified

* `costControls()` was added
* `raiBindings()` was added
* `adapterDeployments()` was added
* `raiRegos()` was added

#### `models.Workbench$Update` was modified

* `withProperties(models.WorkbenchUpdateProperties)` was added

#### `models.WorkbenchProperties` was modified

* `withInstanceType(java.lang.String)` was added
* `instanceType()` was added
* `gpuCount()` was added
* `status()` was added
* `withGpuCount(java.lang.Integer)` was added

#### `models.AccountProperties` was modified

* `costControlIds()` was added
* `costControlConnections()` was added
* `withCostControlConnections(models.CostControlConnections)` was added
* `withCostControlIds(java.util.List)` was added

#### `models.ConnectionCategory` was modified

* `OPEN_API` was added

#### `models.RaiPolicyProperties` was modified

* `withFormat(models.RaiPolicyFormat)` was added
* `withCustomExternalSafetyProviders(java.util.List)` was added
* `withAcs(models.RaiAcsManifest)` was added
* `acs()` was added
* `withAcsRegos(java.util.List)` was added
* `format()` was added
* `acsRegos()` was added
* `customExternalSafetyProviders()` was added

#### `models.DeploymentProperties` was modified

* `withCostControlIds(java.util.List)` was added
* `costControlIds()` was added

#### `models.RaiPolicies` was modified

* `deleteByIdWithResponse(java.lang.String,java.lang.String,com.azure.core.util.Context)` was added
* `delete(java.lang.String,java.lang.String,java.lang.String,java.lang.String,com.azure.core.util.Context)` was added

#### `models.ManagedComputeDeploymentProperties` was modified

* `gatedModelAccess()` was added
* `withGatedModelAccess(models.GatedModelAccessProperties)` was added

#### `models.RaiPolicy$Update` was modified

* `withIfNoneMatch(java.lang.String)` was added
* `withIfMatch(java.lang.String)` was added

#### `models.Usage` was modified

* `type()` was added
* `id()` was added

## 1.5.0-beta.4 (2026-08-27)

- Azure Resource Manager CognitiveServices client library for Java. This package contains Microsoft Azure SDK for CognitiveServices Management SDK. Cognitive Services Management Client. Package api-version 2026-07-15-preview. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Breaking Changes

#### `models.ConnectionPropertiesV2BasicResource$DefinitionStages` was modified

* `withExistingProject(java.lang.String,java.lang.String,java.lang.String)` was removed in stage 1

#### `models.VmPriority` was modified

* `LOW_PRIORITY` was removed

#### `models.AccountConnections` was modified

* `updateWithResponse(java.lang.String,java.lang.String,java.lang.String,models.ConnectionUpdateContent,com.azure.core.util.Context)` was removed
* `update(java.lang.String,java.lang.String,java.lang.String)` was removed
* `create(java.lang.String,java.lang.String,java.lang.String)` was removed
* `createWithResponse(java.lang.String,java.lang.String,java.lang.String,fluent.models.ConnectionPropertiesV2BasicResourceInner,com.azure.core.util.Context)` was removed

#### `models.ConnectionPropertiesV2BasicResource$Definition` was modified

* `withExistingProject(java.lang.String,java.lang.String,java.lang.String)` was removed

#### `models.Compute$Definition` was modified

* `withRegion(com.azure.core.management.Region)` was removed
* `withRegion(java.lang.String)` was removed

#### `models.ProjectConnections` was modified

* `getById(java.lang.String)` was removed
* `deleteById(java.lang.String)` was removed
* `define(java.lang.String)` was removed
* `deleteByIdWithResponse(java.lang.String,com.azure.core.util.Context)` was removed
* `getByIdWithResponse(java.lang.String,com.azure.core.util.Context)` was removed

#### `models.Compute` was modified

* `regionName()` was removed
* `location()` was removed
* `region()` was removed

### Features Added

* `models.ArcDeployment$UpdateStages` was added

* `models.ArcDeploymentRuntime` was added

* `models.ArcDeployment$Definition` was added

* `models.ArcDeployment$DefinitionStages` was added

* `models.ArcDeployment` was added

* `models.ArcDeploymentUpdate` was added

* `models.AgentHostingType` was added

* `models.ArcDeploymentPatchKubernetesResources` was added

* `models.ArcDeploymentVllmParameters` was added

* `models.ArcDeploymentSkuName` was added

* `models.ArcDeploymentProvisioningDetails` was added

* `models.ArcDeploymentKubernetesResources` was added

* `models.ArcDeploymentUpdateProperties` was added

* `models.CapabilitySettings` was added

* `models.ArcDeploymentCpuMemoryResourceRequirements` was added

* `models.ArcDeployment$Update` was added

* `models.ArcDeployments` was added

* `models.ArcDeploymentComputeType` was added

* `models.ArcDeploymentModel` was added

* `models.AgentHostingConfiguration` was added

* `models.ArcDeploymentProperties` was added

* `models.ArcDeploymentPatchCpuMemoryResourceRequirements` was added

* `models.ManagedClusterAgentHostingConfiguration` was added

* `models.ArcDeploymentSku` was added

* `models.ArcDeploymentResourceRequirements` was added

#### `models.VmPriority` was modified

* `SPOT` was added

#### `models.AccountConnections` was modified

* `getByIdWithResponse(java.lang.String,com.azure.core.util.Context)` was added
* `getById(java.lang.String)` was added
* `deleteByIdWithResponse(java.lang.String,com.azure.core.util.Context)` was added
* `deleteById(java.lang.String)` was added
* `define(java.lang.String)` was added

#### `models.ConnectionPropertiesV2BasicResource$Definition` was modified

* `withExistingAccount(java.lang.String,java.lang.String)` was added

#### `CognitiveServicesManager` was modified

* `arcDeployments()` was added

#### `models.ComputeProperties` was modified

* `location()` was added
* `withLocation(java.lang.String)` was added

#### `models.ProjectProperties` was modified

* `withCapabilitySettings(models.CapabilitySettings)` was added
* `capabilitySettings()` was added

#### `models.DeploymentProperties` was modified

* `withContextCacheContainerId(java.lang.String)` was added
* `contextCacheContainerId()` was added

#### `models.ProvisioningState` was modified

* `EXTENSION_UNREACHABLE` was added

#### `models.ProjectConnections` was modified

* `update(java.lang.String,java.lang.String,java.lang.String,java.lang.String)` was added
* `create(java.lang.String,java.lang.String,java.lang.String,java.lang.String)` was added
* `createWithResponse(java.lang.String,java.lang.String,java.lang.String,java.lang.String,fluent.models.ConnectionPropertiesV2BasicResourceInner,com.azure.core.util.Context)` was added
* `updateWithResponse(java.lang.String,java.lang.String,java.lang.String,java.lang.String,models.ConnectionUpdateContent,com.azure.core.util.Context)` was added

#### `models.ContainerInstanceComputeProperties` was modified

* `withLocation(java.lang.String)` was added

#### `models.AccountProperties` was modified

* `withA365LoggingEnabled(java.lang.Boolean)` was added
* `a365LoggingEnabled()` was added
* `withCapabilitySettings(models.CapabilitySettings)` was added
* `withAgentHostingConfigurations(java.util.List)` was added
* `agentHostingConfigurations()` was added
* `capabilitySettings()` was added

#### `models.ClusterComputeProperties` was modified

* `withLocation(java.lang.String)` was added

## 1.5.0-beta.3 (2026-06-26)

- Azure Resource Manager CognitiveServices client library for Java. This package contains Microsoft Azure SDK for CognitiveServices Management SDK. Cognitive Services Management Client. Package api-version 2026-05-15-preview. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Breaking Changes

#### `models.ManagedComputeCapacityProperties` was modified

* `location()` was removed

### Features Added

* `models.RaiEgressManagedIdentityRef` was added

* `models.RaiEgressHeaderValueRef` was added

* `models.RaiEgressHeaderTransform` was added

* `models.RaiEgressSecretRef` was added

* `models.RaiEgressRewriteTarget` was added

* `models.RaiEgressRuleType` was added

* `models.RaiEgressRule` was added

* `models.RaiEgressPolicyConfig` was added

* `models.RaiEgressDefaultAction` was added

* `models.RaiEgressHeaderOperation` was added

* `models.RaiEgressRuleMatch` was added

* `models.RaiEgressScheme` was added

* `models.RaiEgressMode` was added

* `models.DeploymentSpeculativeDecoding` was added

* `models.RaiEgressRuleActionType` was added

* `models.RaiEgressRuleAction` was added

#### `models.RaiPolicyProperties` was modified

* `egressPolicy()` was added
* `withEgressPolicy(models.RaiEgressPolicyConfig)` was added

#### `models.DeploymentProperties` was modified

* `speculativeDecoding()` was added
* `withSpeculativeDecoding(models.DeploymentSpeculativeDecoding)` was added

#### `models.ManagedComputeDeploymentProperties` was modified

* `capabilities()` was added

## 1.5.0-beta.2 (2026-05-26)

- Azure Resource Manager CognitiveServices client library for Java. This package contains Microsoft Azure SDK for CognitiveServices Management SDK. Cognitive Services Management Client. Package api-version 2026-03-15-preview. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Features Added

* `models.ManagedComputeDeployment$Update` was added

* `models.Compute$DefinitionStages` was added

* `models.ManagedComputeDeploymentInfo` was added

* `models.VmPriority` was added

* `models.Compute$UpdateStages` was added

* `models.Workbench$DefinitionStages` was added

* `models.ComputeType` was added

* `models.ManagedComputeDeployments` was added

* `models.Workbench$Definition` was added

* `models.ManagedComputeCapacities` was added

* `models.EvaluateDeploymentPoliciesResponse` was added

* `models.Compute$Definition` was added

* `models.ManagedComputeDeployment$UpdateStages` was added

* `models.ComputeProperties` was added

* `models.EvaluateDeploymentPoliciesDeploymentProperties` was added

* `models.ManagedComputeDeployment` was added

* `models.Workbench$Update` was added

* `models.ManagedComputeCapacity` was added

* `models.EvaluateDeploymentPoliciesRequest` was added

* `models.PolicyExpressionEvaluationDetails` was added

* `models.Computes` was added

* `models.Pool` was added

* `models.ManagedComputeUsage` was added

* `models.ConnectivityEndpoints` was added

* `models.SshSettings` was added

* `models.Compute$Update` was added

* `models.ManagedComputeUsagesOperationGroups` was added

* `models.DeploymentPolicyEvaluationResult` was added

* `models.ManagedComputeDeploymentProvisioningDetails` was added

* `models.ManagedComputeDeployment$DefinitionStages` was added

* `models.ManagedComputeDeploymentProperties` was added

* `models.WorkbenchProperties` was added

* `models.PatchResourceSku` was added

* `models.ContainerInstanceComputeProperties` was added

* `models.DeploymentSizeCapacity` was added

* `models.Workbench$UpdateStages` was added

* `models.Compute` was added

* `models.ManagedComputeCapacityProperties` was added

* `models.ManagedComputeDeployment$Definition` was added

* `models.Workbenches` was added

* `models.PolicyEvaluationOutcome` was added

* `models.ComputeProvisioningState` was added

* `models.ClusterComputeProperties` was added

* `models.PolicyAssignmentEvaluationDetails` was added

* `models.EvaluateDeploymentPoliciesDeployment` was added

* `models.ManagedComputeDeploymentRoutes` was added

* `models.Workbench` was added

#### `models.Accounts` was modified

* `evaluateDeploymentPolicies(java.lang.String,java.lang.String,models.EvaluateDeploymentPoliciesRequest)` was added
* `evaluateDeploymentPoliciesWithResponse(java.lang.String,java.lang.String,models.EvaluateDeploymentPoliciesRequest,com.azure.core.util.Context)` was added

#### `CognitiveServicesManager` was modified

* `managedComputeUsagesOperationGroups()` was added
* `workbenches()` was added
* `managedComputeCapacities()` was added
* `computes()` was added
* `managedComputeDeployments()` was added

#### `models.Account` was modified

* `evaluateDeploymentPoliciesWithResponse(models.EvaluateDeploymentPoliciesRequest,com.azure.core.util.Context)` was added
* `evaluateDeploymentPolicies(models.EvaluateDeploymentPoliciesRequest)` was added

## 1.5.0-beta.1 (2026-04-30)

- Azure Resource Manager CognitiveServices client library for Java. This package contains Microsoft Azure SDK for CognitiveServices Management SDK. Cognitive Services Management Client. Package api-version 2026-01-15-preview. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Breaking Changes

#### `models.CustomTopicConfig` was removed

#### `models.DefenderForAISettingResult` was removed

#### `models.AccountModelListResult` was removed

#### `models.RaiContentFilterListResult` was removed

#### `models.RaiTopicResult` was removed

#### `models.CommitmentPlanAccountAssociationListResult` was removed

#### `models.RaiBlockListItemsResult` was removed

#### `models.DeploymentSkuListResult` was removed

#### `models.NetworkSecurityPerimeterConfigurationList` was removed

#### `models.DeploymentListResult` was removed

#### `models.RaiPolicyListResult` was removed

#### `models.AzureEntityResource` was removed

#### `models.ProjectListResult` was removed

#### `models.OperationListResult` was removed

#### `models.EncryptionScopeListResult` was removed

#### `models.ModelCapacityListResult` was removed

#### `models.ModelListResult` was removed

#### `models.CommitmentPlanListResult` was removed

#### `models.AccountListResult` was removed

#### `models.CommitmentTierListResult` was removed

#### `models.RaiTopicConfig` was removed

#### `models.ResourceSkuListResult` was removed

#### `models.QuotaTierListResult` was removed

#### `models.ConnectionPropertiesV2BasicResourceArmPaginatedResult` was removed

#### `models.RaiBlockListResult` was removed

#### `models.ConnectionPropertiesV2BasicResource$DefinitionStages` was modified

* `withExistingAccount(java.lang.String,java.lang.String)` was removed in stage 1

#### `models.RegenerateKeyParameters` was modified

* `validate()` was removed

#### `models.Sku` was modified

* `validate()` was removed

#### `models.ResourceSkuRestrictions` was modified

* `ResourceSkuRestrictions()` was changed to private access
* `validate()` was removed
* `withRestrictionInfo(models.ResourceSkuRestrictionInfo)` was removed
* `withValues(java.util.List)` was removed
* `withReasonCode(models.ResourceSkuRestrictionsReasonCode)` was removed
* `withType(models.ResourceSkuRestrictionsType)` was removed

#### `models.ApiProperties` was modified

* `validate()` was removed

#### `models.NetworkSecurityPerimeterConfigurationProperties` was modified

* `NetworkSecurityPerimeterConfigurationProperties()` was changed to private access
* `validate()` was removed
* `withNetworkSecurityPerimeter(models.NetworkSecurityPerimeter)` was removed
* `withProfile(models.NetworkSecurityPerimeterProfileInfo)` was removed
* `withResourceAssociation(models.NetworkSecurityPerimeterConfigurationAssociationInfo)` was removed
* `withProvisioningIssues(java.util.List)` was removed

#### `models.DeploymentCapacitySettings` was modified

* `validate()` was removed

#### `models.OperationDisplay` was modified

* `OperationDisplay()` was changed to private access
* `validate()` was removed

#### `models.CheckSkuAvailabilityParameter` was modified

* `validate()` was removed

#### `models.RaiBlocklistItems` was modified

* `batchDeleteWithResponse(java.lang.String,java.lang.String,java.lang.String,java.lang.Object,com.azure.core.util.Context)` was removed
* `batchDelete(java.lang.String,java.lang.String,java.lang.String,java.lang.Object)` was removed

#### `models.NetworkSecurityPerimeterAccessRule` was modified

* `NetworkSecurityPerimeterAccessRule()` was changed to private access
* `withProperties(models.NetworkSecurityPerimeterAccessRuleProperties)` was removed
* `withName(java.lang.String)` was removed
* `validate()` was removed

#### `models.CapabilityHostProperties` was modified

* `validate()` was removed

#### `models.ConnectionPropertiesV2` was modified

* `validate()` was removed

#### `models.ConnectionAccessKey` was modified

* `validate()` was removed

#### `models.CustomKeysConnectionProperties` was modified

* `validate()` was removed

#### `models.PrivateLinkResource` was modified

* `PrivateLinkResource()` was changed to private access
* `validate()` was removed
* `withProperties(models.PrivateLinkResourceProperties)` was removed

#### `models.AccountConnections` was modified

* `getByIdWithResponse(java.lang.String,com.azure.core.util.Context)` was removed
* `deleteById(java.lang.String)` was removed
* `define(java.lang.String)` was removed
* `deleteByIdWithResponse(java.lang.String,com.azure.core.util.Context)` was removed
* `getById(java.lang.String)` was removed

#### `models.RaiBlocklistProperties` was modified

* `validate()` was removed

#### `models.SkuAvailability` was modified

* `SkuAvailability()` was changed to private access
* `validate()` was removed
* `withType(java.lang.String)` was removed
* `withSkuAvailable(java.lang.Boolean)` was removed
* `withKind(java.lang.String)` was removed
* `withMessage(java.lang.String)` was removed
* `withReason(java.lang.String)` was removed
* `withSkuName(java.lang.String)` was removed

#### `models.RequestMatchPattern` was modified

* `RequestMatchPattern()` was changed to private access
* `withMethod(java.lang.String)` was removed
* `validate()` was removed
* `withPath(java.lang.String)` was removed

#### `models.ConnectionPropertiesV2BasicResource$Definition` was modified

* `withExistingAccount(java.lang.String,java.lang.String)` was removed

#### `models.AccountKeyAuthTypeConnectionProperties` was modified

* `validate()` was removed

#### `models.NetworkSecurityPerimeterAccessRulePropertiesSubscriptionsItem` was modified

* `NetworkSecurityPerimeterAccessRulePropertiesSubscriptionsItem()` was changed to private access
* `validate()` was removed
* `withId(java.lang.String)` was removed

#### `models.CommitmentQuota` was modified

* `CommitmentQuota()` was changed to private access
* `withUnit(java.lang.String)` was removed
* `validate()` was removed
* `withQuantity(java.lang.Long)` was removed

#### `models.AccessKeyAuthTypeConnectionProperties` was modified

* `validate()` was removed

#### `models.ConnectionApiKey` was modified

* `validate()` was removed

#### `models.ModelCapacityCalculatorWorkloadRequestParam` was modified

* `validate()` was removed

#### `models.ReplacementConfig` was modified

* `ReplacementConfig()` was changed to private access
* `validate()` was removed
* `withTargetModelVersion(java.lang.String)` was removed
* `withAutoUpgradeStartDate(java.time.OffsetDateTime)` was removed
* `withUpgradeOnExpiryLeadTimeDays(java.lang.Integer)` was removed
* `withTargetModelName(java.lang.String)` was removed

#### `models.CalculateModelCapacityParameter` was modified

* `validate()` was removed

#### `models.UserOwnedStorage` was modified

* `validate()` was removed

#### `models.CheckDomainAvailabilityParameter` was modified

* `validate()` was removed

#### `models.NetworkSecurityPerimeterProfileInfo` was modified

* `NetworkSecurityPerimeterProfileInfo()` was changed to private access
* `withDiagnosticSettingsVersion(java.lang.Long)` was removed
* `withAccessRules(java.util.List)` was removed
* `withEnabledLogCategories(java.util.List)` was removed
* `validate()` was removed
* `withName(java.lang.String)` was removed
* `withAccessRulesVersion(java.lang.Long)` was removed

#### `models.ModelSku` was modified

* `ModelSku()` was changed to private access
* `validate()` was removed
* `withCapacity(models.CapacityConfig)` was removed
* `withName(java.lang.String)` was removed
* `withUsageName(java.lang.String)` was removed
* `withDeprecationDate(java.time.OffsetDateTime)` was removed
* `withCost(java.util.List)` was removed
* `withRateLimits(java.util.List)` was removed

#### `models.ProjectProperties` was modified

* `validate()` was removed

#### `models.RaiBlocklistItemProperties` was modified

* `validate()` was removed

#### `models.CommitmentPlanAssociation` was modified

* `CommitmentPlanAssociation()` was changed to private access
* `validate()` was removed
* `withCommitmentPlanLocation(java.lang.String)` was removed
* `withCommitmentPlanId(java.lang.String)` was removed

#### `models.RaiPolicyProperties` was modified

* `withCustomTopics(java.util.List)` was removed
* `validate()` was removed
* `customTopics()` was removed

#### `models.SkuChangeInfo` was modified

* `SkuChangeInfo()` was changed to private access
* `withLastChangeDate(java.lang.String)` was removed
* `validate()` was removed
* `withCountOfDowngrades(java.lang.Float)` was removed
* `withCountOfUpgradesAfterDowngrades(java.lang.Float)` was removed

#### `models.NetworkSecurityPerimeterConfigurationAssociationInfo` was modified

* `NetworkSecurityPerimeterConfigurationAssociationInfo()` was changed to private access
* `withName(java.lang.String)` was removed
* `withAccessMode(java.lang.String)` was removed
* `validate()` was removed

#### `models.DeploymentProperties` was modified

* `validate()` was removed

#### `models.QuotaLimit` was modified

* `QuotaLimit()` was changed to private access
* `validate()` was removed
* `withCount(java.lang.Float)` was removed
* `withRenewalPeriod(java.lang.Float)` was removed
* `withRules(java.util.List)` was removed

#### `models.OAuth2AuthTypeConnectionProperties` was modified

* `validate()` was removed

#### `models.ApiKeyAuthConnectionProperties` was modified

* `validate()` was removed

#### `models.RaiBlocklistItemBulkRequest` was modified

* `validate()` was removed

#### `models.MetricName` was modified

* `MetricName()` was changed to private access
* `validate()` was removed
* `withValue(java.lang.String)` was removed
* `withLocalizedValue(java.lang.String)` was removed

#### `models.AccountSku` was modified

* `AccountSku()` was changed to private access
* `validate()` was removed
* `withResourceType(java.lang.String)` was removed
* `withSku(models.Sku)` was removed

#### `models.MultiRegionSettings` was modified

* `validate()` was removed

#### `models.PatchResourceTags` was modified

* `validate()` was removed

#### `models.ConnectionUsernamePassword` was modified

* `validate()` was removed

#### `models.NetworkInjection` was modified

* `validate()` was removed

#### `models.ModelDeprecationInfo` was modified

* `ModelDeprecationInfo()` was changed to private access
* `withFineTune(java.lang.String)` was removed
* `validate()` was removed
* `withInference(java.lang.String)` was removed
* `withDeprecationStatus(models.DeprecationStatus)` was removed

#### `models.PrivateLinkServiceConnectionState` was modified

* `validate()` was removed

#### `models.QuotaTierUpgradeEligibilityInfo` was modified

* `QuotaTierUpgradeEligibilityInfo()` was changed to private access
* `withNextTierName(java.lang.String)` was removed
* `withUpgradeApplicableDate(java.time.OffsetDateTime)` was removed
* `validate()` was removed
* `withUpgradeUnavailabilityReason(java.lang.String)` was removed
* `withUpgradeAvailabilityStatus(models.UpgradeAvailabilityStatus)` was removed

#### `models.BillingMeterInfo` was modified

* `BillingMeterInfo()` was changed to private access
* `withMeterId(java.lang.String)` was removed
* `withUnit(java.lang.String)` was removed
* `validate()` was removed
* `withName(java.lang.String)` was removed

#### `models.ConnectionOAuth2` was modified

* `validate()` was removed
* `java.util.UUID clientId()` -> `java.lang.String clientId()`
* `withClientId(java.util.UUID)` was removed

#### `models.ConnectionServicePrincipal` was modified

* `validate()` was removed

#### `models.ConnectionSharedAccessSignature` was modified

* `validate()` was removed

#### `models.ProvisioningIssueProperties` was modified

* `ProvisioningIssueProperties()` was changed to private access
* `withIssueType(java.lang.String)` was removed
* `withSuggestedResourceIds(java.util.List)` was removed
* `withSuggestedAccessRules(java.util.List)` was removed
* `withSeverity(java.lang.String)` was removed
* `withDescription(java.lang.String)` was removed
* `validate()` was removed

#### `models.ResourceBase` was modified

* `validate()` was removed

#### `models.VirtualNetworkRule` was modified

* `validate()` was removed

#### `models.ServicePrincipalAuthTypeConnectionProperties` was modified

* `validate()` was removed

#### `models.ThrottlingRule` was modified

* `ThrottlingRule()` was changed to private access
* `withKey(java.lang.String)` was removed
* `withCount(java.lang.Float)` was removed
* `validate()` was removed
* `withMinCount(java.lang.Float)` was removed
* `withMatchPatterns(java.util.List)` was removed
* `withRenewalPeriod(java.lang.Float)` was removed
* `withDynamicThrottlingEnabled(java.lang.Boolean)` was removed

#### `models.AbusePenalty` was modified

* `AbusePenalty()` was changed to private access
* `withRateLimitPercentage(java.lang.Float)` was removed
* `validate()` was removed
* `withExpiration(java.time.OffsetDateTime)` was removed
* `withAction(models.AbusePenaltyAction)` was removed

#### `models.CommitmentCost` was modified

* `CommitmentCost()` was changed to private access
* `validate()` was removed
* `withOverageMeterId(java.lang.String)` was removed
* `withCommitmentMeterId(java.lang.String)` was removed

#### `models.NetworkSecurityPerimeterAccessRuleProperties` was modified

* `NetworkSecurityPerimeterAccessRuleProperties()` was changed to private access
* `validate()` was removed
* `withNetworkSecurityPerimeters(java.util.List)` was removed
* `withAddressPrefixes(java.util.List)` was removed
* `withFullyQualifiedDomainNames(java.util.List)` was removed
* `withSubscriptions(java.util.List)` was removed
* `withDirection(models.NspAccessRuleDirection)` was removed

#### `models.PatchResourceTagsAndSku` was modified

* `validate()` was removed

#### `models.CapacityConfig` was modified

* `CapacityConfig()` was changed to private access
* `withAllowedValues(java.util.List)` was removed
* `withDefaultProperty(java.lang.Integer)` was removed
* `validate()` was removed
* `withMaximum(java.lang.Integer)` was removed
* `withStep(java.lang.Integer)` was removed
* `withMinimum(java.lang.Integer)` was removed

#### `models.RaiContentFilterProperties` was modified

* `RaiContentFilterProperties()` was changed to private access
* `withSource(models.RaiPolicyContentSource)` was removed
* `withIsMultiLevelFilter(java.lang.Boolean)` was removed
* `withName(java.lang.String)` was removed
* `validate()` was removed

#### `models.ModelSkuCapacityProperties` was modified

* `ModelSkuCapacityProperties()` was changed to private access
* `withModel(models.DeploymentModel)` was removed
* `withAvailableCapacity(java.lang.Float)` was removed
* `validate()` was removed
* `withSkuName(java.lang.String)` was removed
* `withAvailableFinetuneCapacity(java.lang.Float)` was removed

#### `models.ProjectConnections` was modified

* `updateWithResponse(java.lang.String,java.lang.String,java.lang.String,java.lang.String,models.ConnectionUpdateContent,com.azure.core.util.Context)` was removed
* `update(java.lang.String,java.lang.String,java.lang.String,java.lang.String)` was removed
* `createWithResponse(java.lang.String,java.lang.String,java.lang.String,java.lang.String,fluent.models.ConnectionPropertiesV2BasicResourceInner,com.azure.core.util.Context)` was removed
* `create(java.lang.String,java.lang.String,java.lang.String,java.lang.String)` was removed

#### `models.SkuCapability` was modified

* `SkuCapability()` was changed to private access
* `validate()` was removed
* `withName(java.lang.String)` was removed
* `withValue(java.lang.String)` was removed

#### `models.NetworkRuleSet` was modified

* `validate()` was removed

#### `models.Usage` was modified

* `Usage()` was removed
* `fromJson(com.azure.json.JsonReader)` was removed
* `java.lang.Double currentValue()` -> `java.lang.Double currentValue()`
* `models.UnitType unit()` -> `models.UnitType unit()`
* `withCurrentValue(java.lang.Double)` was removed
* `java.lang.String nextResetTime()` -> `java.lang.String nextResetTime()`
* `models.QuotaUsageStatus status()` -> `models.QuotaUsageStatus status()`
* `withUnit(models.UnitType)` was removed
* `withName(models.MetricName)` was removed
* `java.lang.String quotaPeriod()` -> `java.lang.String quotaPeriod()`
* `withStatus(models.QuotaUsageStatus)` was removed
* `models.MetricName name()` -> `models.MetricName name()`
* `toJson(com.azure.json.JsonWriter)` was removed
* `validate()` was removed
* `withLimit(java.lang.Double)` was removed
* `withQuotaPeriod(java.lang.String)` was removed
* `withNextResetTime(java.lang.String)` was removed
* `java.lang.Double limit()` -> `java.lang.Double limit()`

#### `models.Encryption` was modified

* `validate()` was removed

#### `models.PatAuthTypeConnectionProperties` was modified

* `validate()` was removed

#### `models.NoneAuthTypeConnectionProperties` was modified

* `validate()` was removed

#### `models.RaiBlocklistConfig` was modified

* `validate()` was removed

#### `models.RegionSetting` was modified

* `validate()` was removed

#### `models.ProvisioningIssue` was modified

* `ProvisioningIssue()` was changed to private access
* `validate()` was removed
* `withName(java.lang.String)` was removed
* `withProperties(models.ProvisioningIssueProperties)` was removed

#### `models.Identity` was modified

* `validate()` was removed

#### `models.CommitmentPeriod` was modified

* `validate()` was removed

#### `models.PrivateEndpoint` was modified

* `validate()` was removed

#### `models.NetworkSecurityPerimeter` was modified

* `NetworkSecurityPerimeter()` was changed to private access
* `withId(java.lang.String)` was removed
* `withLocation(java.lang.String)` was removed
* `withPerimeterGuid(java.lang.String)` was removed
* `validate()` was removed

#### `models.ConnectionUpdateContent` was modified

* `validate()` was removed

#### `models.ConnectionManagedIdentity` was modified

* `validate()` was removed

#### `models.RaiTopicProperties` was modified

* `validate()` was removed

#### `models.RaiPolicyContentFilter` was modified

* `validate()` was removed

#### `models.CustomKeys` was modified

* `validate()` was removed

#### `models.UserOwnedAmlWorkspace` was modified

* `validate()` was removed

#### `models.DeploymentModel` was modified

* `validate()` was removed

#### `models.RaiMonitorConfig` was modified

* `validate()` was removed

#### `models.AccountProperties` was modified

* `validate()` was removed

#### `models.ManagedIdentityAuthTypeConnectionProperties` was modified

* `validate()` was removed

#### `models.PrivateEndpointConnectionProperties` was modified

* `validate()` was removed

#### `models.ResourceSkuRestrictionInfo` was modified

* `ResourceSkuRestrictionInfo()` was changed to private access
* `withLocations(java.util.List)` was removed
* `withZones(java.util.List)` was removed
* `validate()` was removed

#### `models.CalculateModelCapacityResultEstimatedCapacity` was modified

* `CalculateModelCapacityResultEstimatedCapacity()` was changed to private access
* `validate()` was removed
* `withValue(java.lang.Integer)` was removed
* `withDeployableValue(java.lang.Integer)` was removed

#### `models.ModelCapacityCalculatorWorkload` was modified

* `validate()` was removed

#### `models.ProjectCapabilityHosts` was modified

* `models.CapabilityHost get(java.lang.String,java.lang.String,java.lang.String,java.lang.String)` -> `models.ProjectCapabilityHost get(java.lang.String,java.lang.String,java.lang.String,java.lang.String)`
* `createOrUpdate(java.lang.String,java.lang.String,java.lang.String,java.lang.String,fluent.models.CapabilityHostInner,com.azure.core.util.Context)` was removed
* `createOrUpdate(java.lang.String,java.lang.String,java.lang.String,java.lang.String,fluent.models.CapabilityHostInner)` was removed

#### `models.KeyVaultProperties` was modified

* `validate()` was removed

#### `models.EncryptionScopeProperties` was modified

* `validate()` was removed

#### `models.UserAssignedIdentity` was modified

* `validate()` was removed

#### `models.ConnectionAccountKey` was modified

* `validate()` was removed

#### `models.DeploymentScaleSettings` was modified

* `validate()` was removed

#### `models.SasAuthTypeConnectionProperties` was modified

* `validate()` was removed

#### `models.UsernamePasswordAuthTypeConnectionProperties` was modified

* `validate()` was removed

#### `models.AadAuthTypeConnectionProperties` was modified

* `validate()` was removed

#### `models.CallRateLimit` was modified

* `CallRateLimit()` was changed to private access
* `withRenewalPeriod(java.lang.Float)` was removed
* `withRules(java.util.List)` was removed
* `withCount(java.lang.Float)` was removed
* `validate()` was removed

#### `models.CommitmentPlanProperties` was modified

* `validate()` was removed

#### `models.PrivateLinkResourceProperties` was modified

* `PrivateLinkResourceProperties()` was changed to private access
* `validate()` was removed
* `withRequiredZoneNames(java.util.List)` was removed

#### `models.IpRule` was modified

* `validate()` was removed

#### `models.QuotaTierProperties` was modified

* `validate()` was removed

#### `models.CustomBlocklistConfig` was modified

* `validate()` was removed

#### `models.ConnectionPersonalAccessToken` was modified

* `validate()` was removed

### Features Added

* `models.SafetyProviderConfig` was added

* `models.ServiceTagOutboundRuleDestination` was added

* `models.AgentApplication$Update` was added

* `models.HostedAgentDeployment` was added

* `models.AgentDeploymentType` was added

* `models.ProjectCapabilityHostProperties` was added

* `models.IdentityKind` was added

* `models.AgenticApplicationProperties` was added

* `models.ComputeOperationStatusProperties` was added

* `models.PrivateEndpointOutboundRule` was added

* `models.OutboundRuleBasicResource$Definition` was added

* `models.AgentDeploymentProvisioningState` was added

* `models.ProjectCapabilityHost` was added

* `models.AgentReference` was added

* `models.ProjectCapabilityHost$DefinitionStages` was added

* `models.ApplicationTrafficRoutingPolicy` was added

* `models.RaiExternalSafetyProviderSchema$DefinitionStages` was added

* `models.ManagedNetworkSettings` was added

* `models.AgentDeploymentProperties` was added

* `models.TrafficRoutingProtocol` was added

* `models.RaiToolLabels` was added

* `models.RaiExternalSafetyProviderSchema$Definition` was added

* `models.OutboundRuleBasicResource$UpdateStages` was added

* `models.OutboundRules` was added

* `models.ManagedNetworkSettingsProperties` was added

* `models.RaiExternalSafetyProviderSchema$Update` was added

* `models.RaiSafetyProviderConfig` was added

* `models.ManagedNetworkSettingsPropertiesBasicResource` was added

* `models.AgentReferenceResourceArmPaginatedResult` was added

* `models.FoundryAutoUpgradeMode` was added

* `models.ProjectCapabilityHost$Definition` was added

* `models.VersionedAgentReference` was added

* `models.OutboundRuleBasicResource$DefinitionStages` was added

* `models.IsolationMode` was added

* `models.ManagedNetworkSettingsPropertiesBasicResource$UpdateStages` was added

* `models.RaiToolLabel$DefinitionStages` was added

* `models.AgentDeployment$UpdateStages` was added

* `models.ComputeOperationStatus` was added

* `models.AgentApplications` was added

* `models.OrganizationSharedBuiltInAuthorizationPolicy` was added

* `models.ServiceTagOutboundRule` was added

* `models.QuotaScopeType` was added

* `models.ManagedNetworkProvisionOptions` was added

* `models.RaiActionType` was added

* `models.RaiExternalSafetyProviderSchemaProperties` was added

* `models.AgentApplication$Definition` was added

* `models.ManagedNetworkSettingsPropertiesBasicResource$DefinitionStages` was added

* `models.ProjectCapabilityHost$Update` was added

* `models.OutboundRulesOperations` was added

* `models.RaiToolLabel` was added

* `models.OutboundRuleBasicResource$Update` was added

* `models.RuleStatus` was added

* `models.ManagedNetworkStatus` was added

* `models.IdentityManagementType` was added

* `models.AgentDeployment$Definition` was added

* `models.RaiExternalSafetyProviderSchema` was added

* `models.RaiToolLabel$UpdateStages` was added

* `models.RaiToolLabel$Definition` was added

* `models.ComputeOperationStatusType` was added

* `models.ServiceTier` was added

* `models.OutboundRule` was added

* `models.IdentityProvisioningState` was added

* `models.RuleAction` was added

* `models.ManagedNetworkProvisioningState` was added

* `models.ApplicationAuthorizationPolicy` was added

* `models.AgentApplication$UpdateStages` was added

* `models.DeploymentState` was added

* `models.AssignedIdentity` was added

* `models.FoundryAutoUpgrade` was added

* `models.ManagedAgentDeployment` was added

* `models.FirewallSku` was added

* `models.PrivateEndpointOutboundRuleDestination` was added

* `models.ManagedNetworkSettingsPropertiesBasicResource$Update` was added

* `models.OutboundRuleBasicResource` was added

* `models.RaiToolLabelPropertiesAccountScope` was added

* `models.ManagedNetworkSettingsOperations` was added

* `models.ChannelsBuiltInAuthorizationPolicy` was added

* `models.AgentApplication$DefinitionStages` was added

* `models.RoleBasedBuiltInAuthorizationPolicy` was added

* `models.RaiExternalSafetyProvidersOperations` was added

* `models.AgentProtocolVersion` was added

* `models.FqdnOutboundRule` was added

* `models.RoutingMode` was added

* `models.AgentProtocol` was added

* `models.ManagedNetworkSettingsBasicResource` was added

* `models.AgentDeployment$DefinitionStages` was added

* `models.RaiToolLabelPropertiesProjectScopesItem` was added

* `models.ManagedNetworkProvisionStatus` was added

* `models.AgentDeploymentState` was added

* `models.RaiExternalSafetyProviders` was added

* `models.ManagedNetworkKind` was added

* `models.SubscriptionRaiPolicies` was added

* `models.ProjectCapabilityHost$UpdateStages` was added

* `models.ManagedNetworkSettingsEx` was added

* `models.RaiExternalSafetyProviderSchema$UpdateStages` was added

* `models.AgenticApplicationProvisioningState` was added

* `models.AgentDeployment$Update` was added

* `models.TrafficRoutingRule` was added

* `models.AgentDeployment` was added

* `models.ComputeOperations` was added

* `models.RuleType` was added

* `models.AgentReferenceProperties` was added

* `models.AgentApplication` was added

* `models.RaiToolLabelProperties` was added

* `models.DeploymentRouting` was added

* `models.RuleCategory` was added

* `models.BuiltInAuthorizationScheme` was added

* `models.ManagedNetworkSettingsPropertiesBasicResource$Definition` was added

* `models.AgentDeployments` was added

* `models.ManagedNetworkProvisions` was added

* `models.TestRaiExternalSafetyProviders` was added

* `models.RaiToolLabel$Update` was added

#### `models.RaiBlocklistItems` was modified

* `batchDeleteWithResponse(java.lang.String,java.lang.String,java.lang.String,java.util.List,com.azure.core.util.Context)` was added
* `batchDelete(java.lang.String,java.lang.String,java.lang.String,java.util.List)` was added

#### `models.CapabilityHostProperties` was modified

* `withEnablePublicHostingEnvironment(java.lang.Boolean)` was added
* `enablePublicHostingEnvironment()` was added

#### `models.AccountConnections` was modified

* `create(java.lang.String,java.lang.String,java.lang.String)` was added
* `createWithResponse(java.lang.String,java.lang.String,java.lang.String,fluent.models.ConnectionPropertiesV2BasicResourceInner,com.azure.core.util.Context)` was added
* `updateWithResponse(java.lang.String,java.lang.String,java.lang.String,models.ConnectionUpdateContent,com.azure.core.util.Context)` was added
* `update(java.lang.String,java.lang.String,java.lang.String)` was added

#### `models.ConnectionAuthType` was modified

* `AGENTIC_IDENTITY_TOKEN` was added
* `PROJECT_MANAGED_IDENTITY` was added
* `AGENTIC_USER` was added
* `AGENT_USER_IMPERSONATION` was added
* `USER_ENTRA_TOKEN` was added
* `ACCOUNT_MANAGED_IDENTITY` was added
* `DELEGATED_SAS` was added

#### `models.ConnectionPropertiesV2BasicResource$Definition` was modified

* `withExistingProject(java.lang.String,java.lang.String,java.lang.String)` was added

#### `CognitiveServicesManager` was modified

* `managedNetworkSettingsOperations()` was added
* `raiToolLabels()` was added
* `managedNetworkProvisions()` was added
* `raiExternalSafetyProviders()` was added
* `testRaiExternalSafetyProviders()` was added
* `agentDeployments()` was added
* `outboundRulesOperations()` was added
* `raiExternalSafetyProvidersOperations()` was added
* `agentApplications()` was added
* `outboundRules()` was added
* `subscriptionRaiPolicies()` was added
* `computeOperations()` was added

#### `models.RaiPolicyContentSource` was modified

* `POST_RUN` was added
* `PRE_RUN` was added
* `POST_TOOL_CALL` was added
* `PRE_TOOL_CALL` was added

#### `models.RaiPolicyProperties` was modified

* `withSafetyProviders(java.util.List)` was added
* `safetyProviders()` was added

#### `models.DeploymentProperties` was modified

* `routing()` was added
* `withServiceTier(models.ServiceTier)` was added
* `deploymentState()` was added
* `serviceTier()` was added
* `withRouting(models.DeploymentRouting)` was added
* `withDeploymentState(models.DeploymentState)` was added

#### `models.ConnectionOAuth2` was modified

* `withClientId(java.lang.String)` was added

#### `models.ModelSkuCapacityProperties` was modified

* `scopeType()` was added
* `scopeId()` was added

#### `models.ProjectConnections` was modified

* `deleteById(java.lang.String)` was added
* `deleteByIdWithResponse(java.lang.String,com.azure.core.util.Context)` was added
* `define(java.lang.String)` was added
* `getById(java.lang.String)` was added
* `getByIdWithResponse(java.lang.String,com.azure.core.util.Context)` was added

#### `models.Usage` was modified

* `scopeType()` was added
* `scopeId()` was added
* `innerModel()` was added

#### `models.AccountCapabilityHosts` was modified

* `list(java.lang.String,java.lang.String)` was added
* `list(java.lang.String,java.lang.String,com.azure.core.util.Context)` was added

#### `models.RaiPolicyContentFilter` was modified

* `action()` was added
* `withAction(models.RaiActionType)` was added

#### `models.AccountProperties` was modified

* `withFoundryAutoUpgrade(models.FoundryAutoUpgrade)` was added
* `foundryAutoUpgrade()` was added

#### `models.Deployment` was modified

* `resumeWithResponse(com.azure.core.util.Context)` was added
* `resume()` was added
* `pauseWithResponse(com.azure.core.util.Context)` was added
* `pause()` was added

#### `models.ConnectionCategory` was modified

* `DATABRICKS` was added
* `POWER_PLATFORM_ENVIRONMENT` was added
* `REMOTE_TOOL` was added
* `SHAREPOINT` was added
* `APP_INSIGHTS` was added
* `MICROSOFT_FABRIC` was added
* `GROUNDING_WITH_CUSTOM_SEARCH` was added
* `API_MANAGEMENT` was added
* `MODEL_GATEWAY` was added
* `AZURE_CONTAINER_APP_ENVIRONMENT` was added
* `REMOTE_A2A` was added
* `APP_CONFIG` was added
* `GROUNDING_WITH_BING_SEARCH` was added
* `AZURE_KEY_VAULT` was added

#### `models.ProjectCapabilityHosts` was modified

* `list(java.lang.String,java.lang.String,java.lang.String,com.azure.core.util.Context)` was added
* `getById(java.lang.String)` was added
* `deleteById(java.lang.String)` was added
* `deleteByIdWithResponse(java.lang.String,com.azure.core.util.Context)` was added
* `getByIdWithResponse(java.lang.String,com.azure.core.util.Context)` was added
* `define(java.lang.String)` was added
* `list(java.lang.String,java.lang.String,java.lang.String)` was added

#### `models.Deployments` was modified

* `resume(java.lang.String,java.lang.String,java.lang.String)` was added
* `resumeWithResponse(java.lang.String,java.lang.String,java.lang.String,com.azure.core.util.Context)` was added
* `pause(java.lang.String,java.lang.String,java.lang.String)` was added
* `pauseWithResponse(java.lang.String,java.lang.String,java.lang.String,com.azure.core.util.Context)` was added

## 1.4.0 (2025-10-24)

- Azure Resource Manager CognitiveServices client library for Java. This package contains Microsoft Azure SDK for CognitiveServices Management SDK. Cognitive Services Management Client. Package tag package-2025-09-01. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Features Added

* `models.CustomTopicConfig` was added

* `models.UpgradeAvailabilityStatus` was added

* `models.RaiTopic` was added

* `models.ReplacementConfig` was added

* `models.TierUpgradePolicy` was added

* `models.RaiTopicResult` was added

* `models.RaiTopics` was added

* `models.QuotaTier$DefinitionStages` was added

* `models.QuotaTierUpgradeEligibilityInfo` was added

* `models.QuotaTiers` was added

* `models.RaiTopicConfig` was added

* `models.RaiTopic$DefinitionStages` was added

* `models.DeprecationStatus` was added

* `models.RaiTopic$Definition` was added

* `models.RaiTopic$Update` was added

* `models.QuotaTier` was added

* `models.QuotaTier$Definition` was added

* `models.RaiTopicProperties` was added

* `models.QuotaTier$UpdateStages` was added

* `models.QuotaTierListResult` was added

* `models.QuotaTier$Update` was added

* `models.QuotaTierProperties` was added

* `models.RaiTopic$UpdateStages` was added

#### `models.AccountModel` was modified

* `modelCatalogAssetId()` was added
* `replacementConfig()` was added

#### `models.PrivateLinkResource` was modified

* `systemData()` was added

#### `CognitiveServicesManager` was modified

* `quotaTiers()` was added
* `raiTopics()` was added

#### `models.RaiPolicyProperties` was modified

* `customTopics()` was added
* `withCustomTopics(java.util.List)` was added

#### `models.ModelDeprecationInfo` was modified

* `withDeprecationStatus(models.DeprecationStatus)` was added
* `deprecationStatus()` was added

#### `models.AzureEntityResource` was modified

* `systemData()` was added

#### `models.CapabilityHost` was modified

* `systemData()` was added

#### `models.ConnectionPropertiesV2BasicResource` was modified

* `systemData()` was added

#### `models.RaiContentFilter` was modified

* `systemData()` was added

#### `models.AccountProperties` was modified

* `withStoredCompletionsDisabled(java.lang.Boolean)` was added
* `storedCompletionsDisabled()` was added

#### `models.NetworkSecurityPerimeterConfiguration` was modified

* `systemData()` was added

#### `models.ModelCapacityListResultValueItem` was modified

* `systemData()` was added

## 1.3.0 (2025-09-16)

- Azure Resource Manager CognitiveServices client library for Java. This package contains Microsoft Azure SDK for CognitiveServices Management SDK. Cognitive Services Management Client. Package tag package-2025-06-01. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Breaking Changes

#### `models.NetworkInjections` was removed

#### `models.AccountProperties` was modified

* `models.NetworkInjections networkInjections()` -> `java.util.List networkInjections()`
* `withNetworkInjections(models.NetworkInjections)` was removed

### Features Added

* `models.NetworkInjection` was added

#### `models.AccountProperties` was modified

* `withNetworkInjections(java.util.List)` was added

## 1.2.0 (2025-07-21)

- Azure Resource Manager CognitiveServices client library for Java. This package contains Microsoft Azure SDK for CognitiveServices Management SDK. Cognitive Services Management Client. Package tag package-2025-06-01. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Features Added

* `models.ProjectListResult` was added

* `models.Project$Update` was added

* `models.ConnectionOAuth2` was added

* `models.CapabilityHost$Update` was added

* `models.ConnectionServicePrincipal` was added

* `models.ConnectionSharedAccessSignature` was added

* `models.CapabilityHost$UpdateStages` was added

* `models.CapabilityHost` was added

* `models.ResourceBase` was added

* `models.ConnectionPropertiesV2BasicResource` was added

* `models.ServicePrincipalAuthTypeConnectionProperties` was added

* `models.CapabilityHost$Definition` was added

* `models.CapabilityHostKind` was added

* `models.CapabilityHostProperties` was added

* `models.Project$UpdateStages` was added

* `models.ConnectionPropertiesV2` was added

* `models.ConnectionAccessKey` was added

* `models.CustomKeysConnectionProperties` was added

* `models.ProjectConnections` was added

* `models.AccountConnections` was added

* `models.ConnectionAuthType` was added

* `models.ManagedPERequirement` was added

* `models.Project$Definition` was added

* `models.PatAuthTypeConnectionProperties` was added

* `models.ConnectionPropertiesV2BasicResource$Definition` was added

* `models.NoneAuthTypeConnectionProperties` was added

* `models.AccountKeyAuthTypeConnectionProperties` was added

* `models.AccessKeyAuthTypeConnectionProperties` was added

* `models.ConnectionApiKey` was added

* `models.AccountCapabilityHosts` was added

* `models.ManagedPEStatus` was added

* `models.ConnectionUpdateContent` was added

* `models.ConnectionManagedIdentity` was added

* `models.ConnectionPropertiesV2BasicResource$Update` was added

* `models.CapabilityHostProvisioningState` was added

* `models.CustomKeys` was added

* `models.ManagedIdentityAuthTypeConnectionProperties` was added

* `models.ProjectProperties` was added

* `models.ConnectionCategory` was added

* `models.ProjectCapabilityHosts` was added

* `models.Projects` was added

* `models.Project` was added

* `models.OAuth2AuthTypeConnectionProperties` was added

* `models.ApiKeyAuthConnectionProperties` was added

* `models.Project$DefinitionStages` was added

* `models.ConnectionAccountKey` was added

* `models.NetworkInjections` was added

* `models.SasAuthTypeConnectionProperties` was added

* `models.UsernamePasswordAuthTypeConnectionProperties` was added

* `models.CapabilityHost$DefinitionStages` was added

* `models.ConnectionPropertiesV2BasicResourceArmPaginatedResult` was added

* `models.ConnectionGroup` was added

* `models.AadAuthTypeConnectionProperties` was added

* `models.ConnectionUsernamePassword` was added

* `models.ConnectionPropertiesV2BasicResource$DefinitionStages` was added

* `models.ConnectionPropertiesV2BasicResource$UpdateStages` was added

* `models.ConnectionPersonalAccessToken` was added

* `models.ScenarioType` was added

#### `CognitiveServicesManager` was modified

* `projectConnections()` was added
* `projects()` was added
* `projectCapabilityHosts()` was added
* `accountCapabilityHosts()` was added
* `accountConnections()` was added

#### `models.AccountProperties` was modified

* `withDefaultProject(java.lang.String)` was added
* `associatedProjects()` was added
* `networkInjections()` was added
* `withAssociatedProjects(java.util.List)` was added
* `defaultProject()` was added
* `withNetworkInjections(models.NetworkInjections)` was added
* `allowProjectManagement()` was added
* `withAllowProjectManagement(java.lang.Boolean)` was added

#### `models.DeploymentProperties` was modified

* `spilloverDeploymentName()` was added
* `withSpilloverDeploymentName(java.lang.String)` was added

## 1.2.0-beta.1 (2025-05-22)

- Azure Resource Manager CognitiveServices client library for Java. This package contains Microsoft Azure SDK for CognitiveServices Management SDK. Cognitive Services Management Client. Package tag package-preview-2025-04-01-preview. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Features Added

* `models.ProjectListResult` was added

* `models.Project$Update` was added

* `models.ConnectionOAuth2` was added

* `models.CapabilityHost$Update` was added

* `models.ConnectionServicePrincipal` was added

* `models.ConnectionSharedAccessSignature` was added

* `models.CapabilityHost$UpdateStages` was added

* `models.CapabilityHost` was added

* `models.ResourceBase` was added

* `models.ConnectionPropertiesV2BasicResource` was added

* `models.ServicePrincipalAuthTypeConnectionProperties` was added

* `models.CapabilityHost$Definition` was added

* `models.CapabilityHostKind` was added

* `models.CapabilityHostProperties` was added

* `models.Project$UpdateStages` was added

* `models.ConnectionPropertiesV2` was added

* `models.ConnectionAccessKey` was added

* `models.CustomKeysConnectionProperties` was added

* `models.ProjectConnections` was added

* `models.AccountConnections` was added

* `models.ConnectionAuthType` was added

* `models.ManagedPERequirement` was added

* `models.Project$Definition` was added

* `models.PatAuthTypeConnectionProperties` was added

* `models.ConnectionPropertiesV2BasicResource$Definition` was added

* `models.NoneAuthTypeConnectionProperties` was added

* `models.AccountKeyAuthTypeConnectionProperties` was added

* `models.AccessKeyAuthTypeConnectionProperties` was added

* `models.ConnectionApiKey` was added

* `models.AccountCapabilityHosts` was added

* `models.ManagedPEStatus` was added

* `models.ConnectionUpdateContent` was added

* `models.ConnectionManagedIdentity` was added

* `models.ConnectionPropertiesV2BasicResource$Update` was added

* `models.CapabilityHostProvisioningState` was added

* `models.CustomKeys` was added

* `models.ManagedIdentityAuthTypeConnectionProperties` was added

* `models.ProjectProperties` was added

* `models.ConnectionCategory` was added

* `models.ProjectCapabilityHosts` was added

* `models.Projects` was added

* `models.Project` was added

* `models.OAuth2AuthTypeConnectionProperties` was added

* `models.ApiKeyAuthConnectionProperties` was added

* `models.Project$DefinitionStages` was added

* `models.ConnectionAccountKey` was added

* `models.NetworkInjections` was added

* `models.SasAuthTypeConnectionProperties` was added

* `models.UsernamePasswordAuthTypeConnectionProperties` was added

* `models.CapabilityHost$DefinitionStages` was added

* `models.ConnectionPropertiesV2BasicResourceArmPaginatedResult` was added

* `models.ConnectionGroup` was added

* `models.AadAuthTypeConnectionProperties` was added

* `models.ConnectionUsernamePassword` was added

* `models.ConnectionPropertiesV2BasicResource$DefinitionStages` was added

* `models.ConnectionPropertiesV2BasicResource$UpdateStages` was added

* `models.ConnectionPersonalAccessToken` was added

* `models.ScenarioType` was added

#### `CognitiveServicesManager` was modified

* `projectCapabilityHosts()` was added
* `projects()` was added
* `projectConnections()` was added
* `accountConnections()` was added
* `accountCapabilityHosts()` was added

#### `models.AccountProperties` was modified

* `withAssociatedProjects(java.util.List)` was added
* `withDefaultProject(java.lang.String)` was added
* `defaultProject()` was added
* `associatedProjects()` was added
* `withNetworkInjections(models.NetworkInjections)` was added
* `allowProjectManagement()` was added
* `withAllowProjectManagement(java.lang.Boolean)` was added
* `networkInjections()` was added

#### `models.DeploymentProperties` was modified

* `spilloverDeploymentName()` was added
* `withSpilloverDeploymentName(java.lang.String)` was added

## 1.1.0 (2024-11-22)

- Azure Resource Manager CognitiveServices client library for Java. This package contains Microsoft Azure SDK for CognitiveServices Management SDK. Cognitive Services Management Client. Package tag package-2024-10. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Breaking Changes
#### Serialization/Deserialization change

- `Jackson` is removed from dependency and no longer supported.

##### Migration Guide

If you are using `Jackson`/`ObjectMapper` for manual serialization/deserialization, configure your `ObjectMapper` for backward compatibility:
```java
objectMapper.registerModule(com.azure.core.serializer.json.jackson.JacksonJsonProvider.getJsonSerializableDatabindModule());
```

#### `models.Deployment$Update` was modified

* `withProperties(models.DeploymentProperties)` was removed

### Features Added

* `models.BillingMeterInfo` was added

* `models.EncryptionScopeListResult` was added

* `models.EncryptionScopeProvisioningState` was added

* `models.DeploymentModelVersionUpgradeOption` was added

* `models.RaiBlocklist$DefinitionStages` was added

* `models.ProvisioningIssueProperties` was added

* `models.RaiPolicies` was added

* `models.Usages` was added

* `models.NetworkSecurityPerimeterConfigurationProperties` was added

* `models.ModelCapacityListResult` was added

* `models.RaiPolicy$Definition` was added

* `models.DeploymentCapacitySettings` was added

* `models.RaiContentFilter` was added

* `models.AbusePenalty` was added

* `models.NetworkSecurityPerimeterAccessRuleProperties` was added

* `models.RaiBlocklist$Update` was added

* `models.RaiPolicy$DefinitionStages` was added

* `models.RaiBlocklistItems` was added

* `models.ModelListResult` was added

* `models.NetworkSecurityPerimeterAccessRule` was added

* `models.CapacityConfig` was added

* `models.RaiContentFilterProperties` was added

* `models.RaiBlocklistItem$DefinitionStages` was added

* `models.CalculateModelCapacityResult` was added

* `models.DefenderForAISettingResult` was added

* `models.ModelSkuCapacityProperties` was added

* `models.RaiContentFilters` was added

* `models.RaiBlocklistProperties` was added

* `models.DefenderForAISetting$Update` was added

* `models.RaiPolicy$Update` was added

* `models.EncryptionScope$DefinitionStages` was added

* `models.RaiBlocklistConfig` was added

* `models.NetworkSecurityPerimeterAccessRulePropertiesSubscriptionsItem` was added

* `models.RaiContentFilterListResult` was added

* `models.NetworkSecurityPerimeterConfigurations` was added

* `models.ByPassSelection` was added

* `models.ProvisioningIssue` was added

* `models.EncryptionScopes` was added

* `models.RaiBlocklist$Definition` was added

* `models.ModelCapacityCalculatorWorkloadRequestParam` was added

* `models.RaiPolicy` was added

* `models.NetworkSecurityPerimeter` was added

* `models.SkuResource` was added

* `models.CalculateModelCapacityParameter` was added

* `models.AbusePenaltyAction` was added

* `models.ContentLevel` was added

* `models.NspAccessRuleDirection` was added

* `models.RaiPolicyContentFilter` was added

* `models.RaiBlocklistItem$Definition` was added

* `models.DefenderForAISetting$DefinitionStages` was added

* `models.UserOwnedAmlWorkspace` was added

* `models.NetworkSecurityPerimeterProfileInfo` was added

* `models.ModelSku` was added

* `models.Models` was added

* `models.DefenderForAISettings` was added

* `models.LocationBasedModelCapacities` was added

* `models.RaiMonitorConfig` was added

* `models.RaiPolicyContentSource` was added

* `models.ModelCapacities` was added

* `models.RaiBlocklistItemProperties` was added

* `models.RaiBlockListItemsResult` was added

* `models.CalculateModelCapacityResultEstimatedCapacity` was added

* `models.RaiPolicy$UpdateStages` was added

* `models.ModelCapacityCalculatorWorkload` was added

* `models.RaiBlocklist$UpdateStages` was added

* `models.RaiPolicyProperties` was added

* `models.RaiBlocklistItem$UpdateStages` was added

* `models.DefenderForAISetting$Definition` was added

* `models.NetworkSecurityPerimeterConfigurationAssociationInfo` was added

* `models.NetworkSecurityPerimeterConfiguration` was added

* `models.EncryptionScopeProperties` was added

* `models.RaiBlocklistItem$Update` was added

* `models.RaiBlocklistItemBulkRequest` was added

* `models.RaiPolicyMode` was added

* `models.ModelCapacityListResultValueItem` was added

* `models.DefenderForAISettingState` was added

* `models.DefenderForAISetting` was added

* `models.Model` was added

* `models.RaiBlocklistItem` was added

* `models.EncryptionScope` was added

* `models.RaiBlocklist` was added

* `models.DefenderForAISetting$UpdateStages` was added

* `models.EncryptionScopeState` was added

* `models.DeploymentSkuListResult` was added

* `models.RaiBlocklists` was added

* `models.EncryptionScope$UpdateStages` was added

* `models.EncryptionScope$Update` was added

* `models.RaiBlockListResult` was added

* `models.NetworkSecurityPerimeterConfigurationList` was added

* `models.EncryptionScope$Definition` was added

* `models.RaiPolicyType` was added

* `models.CustomBlocklistConfig` was added

* `models.RaiPolicyListResult` was added

#### `models.ResourceProviders` was modified

* `calculateModelCapacity(models.CalculateModelCapacityParameter)` was added
* `calculateModelCapacityWithResponse(models.CalculateModelCapacityParameter,com.azure.core.util.Context)` was added

#### `models.RegenerateKeyParameters` was modified

* `toJson(com.azure.json.JsonWriter)` was added
* `fromJson(com.azure.json.JsonReader)` was added

#### `models.AzureEntityResource` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `name()` was added
* `type()` was added
* `id()` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.OperationListResult` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.CommitmentPlanAccountAssociation$Definition` was modified

* `withTags(java.util.Map)` was added

#### `models.CommitmentPlanAccountAssociation$Update` was modified

* `withTags(java.util.Map)` was added

#### `models.Sku` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.AccountModel` was modified

* `publisher()` was added
* `source()` was added
* `skus()` was added
* `sourceAccount()` was added
* `isDefaultVersion()` was added

#### `models.ResourceSkuRestrictions` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.ApiProperties` was modified

* `toJson(com.azure.json.JsonWriter)` was added
* `fromJson(com.azure.json.JsonReader)` was added

#### `models.VirtualNetworkRule` was modified

* `toJson(com.azure.json.JsonWriter)` was added
* `fromJson(com.azure.json.JsonReader)` was added

#### `models.ThrottlingRule` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.OperationDisplay` was modified

* `toJson(com.azure.json.JsonWriter)` was added
* `fromJson(com.azure.json.JsonReader)` was added

#### `models.CommitmentCost` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.CheckSkuAvailabilityParameter` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.PatchResourceTagsAndSku` was modified

* `toJson(com.azure.json.JsonWriter)` was added
* `fromJson(com.azure.json.JsonReader)` was added

#### `models.PrivateLinkResource` was modified

* `id()` was added
* `fromJson(com.azure.json.JsonReader)` was added
* `type()` was added
* `name()` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.SkuAvailability` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.SkuCapability` was modified

* `toJson(com.azure.json.JsonWriter)` was added
* `fromJson(com.azure.json.JsonReader)` was added

#### `models.NetworkRuleSet` was modified

* `bypass()` was added
* `toJson(com.azure.json.JsonWriter)` was added
* `withBypass(models.ByPassSelection)` was added
* `fromJson(com.azure.json.JsonReader)` was added

#### `models.RequestMatchPattern` was modified

* `toJson(com.azure.json.JsonWriter)` was added
* `fromJson(com.azure.json.JsonReader)` was added

#### `models.CommitmentPlanListResult` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.AccountListResult` was modified

* `toJson(com.azure.json.JsonWriter)` was added
* `fromJson(com.azure.json.JsonReader)` was added

#### `models.Usage` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.Encryption` was modified

* `toJson(com.azure.json.JsonWriter)` was added
* `fromJson(com.azure.json.JsonReader)` was added

#### `models.CommitmentQuota` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.AccountModelListResult` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.CommitmentTierListResult` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.RegionSetting` was modified

* `toJson(com.azure.json.JsonWriter)` was added
* `fromJson(com.azure.json.JsonReader)` was added

#### `models.Deployment$Update` was modified

* `withSku(models.Sku)` was added
* `withTags(java.util.Map)` was added

#### `models.Identity` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.CommitmentPeriod` was modified

* `toJson(com.azure.json.JsonWriter)` was added
* `fromJson(com.azure.json.JsonReader)` was added

#### `models.PrivateEndpoint` was modified

* `toJson(com.azure.json.JsonWriter)` was added
* `fromJson(com.azure.json.JsonReader)` was added

#### `models.UserOwnedStorage` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `CognitiveServicesManager` was modified

* `usages()` was added
* `raiContentFilters()` was added
* `raiPolicies()` was added
* `networkSecurityPerimeterConfigurations()` was added
* `raiBlocklists()` was added
* `defenderForAISettings()` was added
* `locationBasedModelCapacities()` was added
* `models()` was added
* `encryptionScopes()` was added
* `modelCapacities()` was added
* `raiBlocklistItems()` was added

#### `models.CheckDomainAvailabilityParameter` was modified

* `toJson(com.azure.json.JsonWriter)` was added
* `fromJson(com.azure.json.JsonReader)` was added

#### `models.UsageListResult` was modified

* `nextLink()` was added

#### `models.CommitmentPlanAccountAssociationListResult` was modified

* `toJson(com.azure.json.JsonWriter)` was added
* `fromJson(com.azure.json.JsonReader)` was added

#### `models.DeploymentModel` was modified

* `withPublisher(java.lang.String)` was added
* `withSourceAccount(java.lang.String)` was added
* `fromJson(com.azure.json.JsonReader)` was added
* `publisher()` was added
* `sourceAccount()` was added
* `toJson(com.azure.json.JsonWriter)` was added
* `source()` was added
* `withSource(java.lang.String)` was added

#### `models.AccountProperties` was modified

* `amlWorkspace()` was added
* `withRaiMonitorConfig(models.RaiMonitorConfig)` was added
* `abusePenalty()` was added
* `fromJson(com.azure.json.JsonReader)` was added
* `raiMonitorConfig()` was added
* `toJson(com.azure.json.JsonWriter)` was added
* `withAmlWorkspace(models.UserOwnedAmlWorkspace)` was added

#### `models.Deployment` was modified

* `sku()` was added
* `tags()` was added

#### `models.PrivateEndpointConnectionProperties` was modified

* `toJson(com.azure.json.JsonWriter)` was added
* `fromJson(com.azure.json.JsonReader)` was added

#### `models.ResourceSkuRestrictionInfo` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.CommitmentPlanAssociation` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.SkuChangeInfo` was modified

* `toJson(com.azure.json.JsonWriter)` was added
* `fromJson(com.azure.json.JsonReader)` was added

#### `models.KeyVaultProperties` was modified

* `toJson(com.azure.json.JsonWriter)` was added
* `fromJson(com.azure.json.JsonReader)` was added

#### `models.DeploymentProperties` was modified

* `parentDeploymentName()` was added
* `versionUpgradeOption()` was added
* `withCapacitySettings(models.DeploymentCapacitySettings)` was added
* `dynamicThrottlingEnabled()` was added
* `toJson(com.azure.json.JsonWriter)` was added
* `withParentDeploymentName(java.lang.String)` was added
* `withVersionUpgradeOption(models.DeploymentModelVersionUpgradeOption)` was added
* `withCurrentCapacity(java.lang.Integer)` was added
* `currentCapacity()` was added
* `fromJson(com.azure.json.JsonReader)` was added
* `rateLimits()` was added
* `capacitySettings()` was added

#### `models.QuotaLimit` was modified

* `toJson(com.azure.json.JsonWriter)` was added
* `fromJson(com.azure.json.JsonReader)` was added

#### `models.UserAssignedIdentity` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.Deployments` was modified

* `listSkus(java.lang.String,java.lang.String,java.lang.String)` was added
* `listSkus(java.lang.String,java.lang.String,java.lang.String,com.azure.core.util.Context)` was added

#### `models.MetricName` was modified

* `toJson(com.azure.json.JsonWriter)` was added
* `fromJson(com.azure.json.JsonReader)` was added

#### `models.ResourceSkuListResult` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.DeploymentScaleSettings` was modified

* `toJson(com.azure.json.JsonWriter)` was added
* `fromJson(com.azure.json.JsonReader)` was added

#### `models.AccountSku` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.MultiRegionSettings` was modified

* `toJson(com.azure.json.JsonWriter)` was added
* `fromJson(com.azure.json.JsonReader)` was added

#### `models.PatchResourceTags` was modified

* `toJson(com.azure.json.JsonWriter)` was added
* `fromJson(com.azure.json.JsonReader)` was added

#### `models.CallRateLimit` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.CommitmentPlanProperties` was modified

* `provisioningIssues()` was added
* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.ModelDeprecationInfo` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.PrivateLinkServiceConnectionState` was modified

* `toJson(com.azure.json.JsonWriter)` was added
* `fromJson(com.azure.json.JsonReader)` was added

#### `models.PrivateLinkResourceProperties` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.CommitmentPlanAccountAssociation` was modified

* `tags()` was added

#### `models.Deployment$Definition` was modified

* `withSku(models.Sku)` was added
* `withTags(java.util.Map)` was added

#### `models.IpRule` was modified

* `toJson(com.azure.json.JsonWriter)` was added
* `fromJson(com.azure.json.JsonReader)` was added

#### `models.DeploymentListResult` was modified

* `toJson(com.azure.json.JsonWriter)` was added
* `fromJson(com.azure.json.JsonReader)` was added

## 1.1.0-beta.2 (2024-10-31)

- Azure Resource Manager CognitiveServices client library for Java. This package contains Microsoft Azure SDK for CognitiveServices Management SDK. Cognitive Services Management Client. Package tag package-2023-05. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Features Added

#### `models.CheckDomainAvailabilityParameter` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.RegenerateKeyParameters` was modified

* `toJson(com.azure.json.JsonWriter)` was added
* `fromJson(com.azure.json.JsonReader)` was added

#### `models.AzureEntityResource` was modified

* `name()` was added
* `type()` was added
* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added
* `id()` was added

#### `models.OperationListResult` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.CommitmentPlanAccountAssociationListResult` was modified

* `toJson(com.azure.json.JsonWriter)` was added
* `fromJson(com.azure.json.JsonReader)` was added

#### `models.Sku` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.DeploymentModel` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.ModelSku` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.AccountProperties` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.ResourceSkuRestrictions` was modified

* `toJson(com.azure.json.JsonWriter)` was added
* `fromJson(com.azure.json.JsonReader)` was added

#### `models.ApiProperties` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.VirtualNetworkRule` was modified

* `toJson(com.azure.json.JsonWriter)` was added
* `fromJson(com.azure.json.JsonReader)` was added

#### `models.PrivateEndpointConnectionProperties` was modified

* `toJson(com.azure.json.JsonWriter)` was added
* `fromJson(com.azure.json.JsonReader)` was added

#### `models.ResourceSkuRestrictionInfo` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.CommitmentPlanAssociation` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.ThrottlingRule` was modified

* `toJson(com.azure.json.JsonWriter)` was added
* `fromJson(com.azure.json.JsonReader)` was added

#### `models.AbusePenalty` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.OperationDisplay` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.CommitmentCost` was modified

* `toJson(com.azure.json.JsonWriter)` was added
* `fromJson(com.azure.json.JsonReader)` was added

#### `models.SkuChangeInfo` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.CheckSkuAvailabilityParameter` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.KeyVaultProperties` was modified

* `toJson(com.azure.json.JsonWriter)` was added
* `fromJson(com.azure.json.JsonReader)` was added

#### `models.ModelListResult` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.DeploymentProperties` was modified

* `toJson(com.azure.json.JsonWriter)` was added
* `fromJson(com.azure.json.JsonReader)` was added

#### `models.QuotaLimit` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.PatchResourceTagsAndSku` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.CapacityConfig` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.UserAssignedIdentity` was modified

* `toJson(com.azure.json.JsonWriter)` was added
* `fromJson(com.azure.json.JsonReader)` was added

#### `models.MetricName` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.PrivateLinkResource` was modified

* `id()` was added
* `name()` was added
* `type()` was added
* `toJson(com.azure.json.JsonWriter)` was added
* `fromJson(com.azure.json.JsonReader)` was added

#### `models.ResourceSkuListResult` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.SkuAvailability` was modified

* `toJson(com.azure.json.JsonWriter)` was added
* `fromJson(com.azure.json.JsonReader)` was added

#### `models.SkuCapability` was modified

* `toJson(com.azure.json.JsonWriter)` was added
* `fromJson(com.azure.json.JsonReader)` was added

#### `models.NetworkRuleSet` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.RequestMatchPattern` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.DeploymentScaleSettings` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.CommitmentPlanListResult` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.AccountListResult` was modified

* `toJson(com.azure.json.JsonWriter)` was added
* `fromJson(com.azure.json.JsonReader)` was added

#### `models.AccountSku` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.MultiRegionSettings` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.Encryption` was modified

* `toJson(com.azure.json.JsonWriter)` was added
* `fromJson(com.azure.json.JsonReader)` was added

#### `models.PatchResourceTags` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.CallRateLimit` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.CommitmentPlanProperties` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.CommitmentQuota` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.ModelDeprecationInfo` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.PrivateLinkServiceConnectionState` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.PrivateLinkResourceProperties` was modified

* `toJson(com.azure.json.JsonWriter)` was added
* `fromJson(com.azure.json.JsonReader)` was added

#### `models.AccountModelListResult` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.CommitmentTierListResult` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.IpRule` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.RegionSetting` was modified

* `toJson(com.azure.json.JsonWriter)` was added
* `fromJson(com.azure.json.JsonReader)` was added

#### `models.Identity` was modified

* `toJson(com.azure.json.JsonWriter)` was added
* `fromJson(com.azure.json.JsonReader)` was added

#### `models.CommitmentPeriod` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.PrivateEndpoint` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.DeploymentListResult` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

#### `models.UserOwnedStorage` was modified

* `fromJson(com.azure.json.JsonReader)` was added
* `toJson(com.azure.json.JsonWriter)` was added

## 1.1.0-beta.1 (2023-07-19)

- Azure Resource Manager CognitiveServices client library for Java. This package contains Microsoft Azure SDK for CognitiveServices Management SDK. Cognitive Services Management Client. Package tag package-2023-05. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Breaking Changes

#### `models.Usage` was modified

* `validate()` was removed
* `withLimit(java.lang.Double)` was removed
* `models.MetricName name()` -> `models.MetricName name()`
* `withCurrentValue(java.lang.Double)` was removed
* `withNextResetTime(java.lang.String)` was removed
* `java.lang.String quotaPeriod()` -> `java.lang.String quotaPeriod()`
* `withStatus(models.QuotaUsageStatus)` was removed
* `java.lang.Double currentValue()` -> `java.lang.Double currentValue()`
* `withUnit(models.UnitType)` was removed
* `java.lang.String nextResetTime()` -> `java.lang.String nextResetTime()`
* `models.UnitType unit()` -> `models.UnitType unit()`
* `java.lang.Double limit()` -> `java.lang.Double limit()`
* `withName(models.MetricName)` was removed
* `withQuotaPeriod(java.lang.String)` was removed
* `models.QuotaUsageStatus status()` -> `models.QuotaUsageStatus status()`

### Features Added

* `models.AbusePenaltyAction` was added

* `models.DeploymentModelVersionUpgradeOption` was added

* `models.ModelSku` was added

* `models.Models` was added

* `models.Usages` was added

* `models.AbusePenalty` was added

* `models.ModelListResult` was added

* `models.CapacityConfig` was added

* `models.Model` was added

#### `CognitiveServicesManager` was modified

* `models()` was added
* `usages()` was added

#### `models.UsageListResult` was modified

* `nextLink()` was added

#### `models.DeploymentModel` was modified

* `source()` was added
* `withSource(java.lang.String)` was added

#### `models.AccountModel` was modified

* `source()` was added
* `skus()` was added
* `isDefaultVersion()` was added

#### `models.AccountProperties` was modified

* `abusePenalty()` was added

#### `models.Deployment` was modified

* `sku()` was added

#### `models.DeploymentProperties` was modified

* `withVersionUpgradeOption(models.DeploymentModelVersionUpgradeOption)` was added
* `versionUpgradeOption()` was added
* `rateLimits()` was added

#### `models.Usage` was modified

* `innerModel()` was added

#### `models.CommitmentPlanProperties` was modified

* `provisioningIssues()` was added

#### `models.Deployment$Definition` was modified

* `withSku(models.Sku)` was added

#### `models.Deployment$Update` was modified

* `withSku(models.Sku)` was added

## 1.0.0 (2023-02-24)

- Azure Resource Manager CognitiveServices client library for Java. This package contains Microsoft Azure SDK for CognitiveServices Management SDK. Cognitive Services Management Client. Package tag package-2022-12. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

## 1.0.0-beta.7 (2023-02-21)

- Azure Resource Manager CognitiveServices client library for Java. This package contains Microsoft Azure SDK for CognitiveServices Management SDK. Cognitive Services Management Client. Package tag package-2022-12. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Breaking Changes

#### `models.CommitmentPlan$DefinitionStages` was modified

* `withExistingAccount(java.lang.String,java.lang.String)` was removed in stage 1

#### `models.CommitmentPlan$Update` was modified

* `withProperties(models.CommitmentPlanProperties)` was removed

#### `models.CommitmentPlans` was modified

* `deleteByIdWithResponse(java.lang.String,com.azure.core.util.Context)` was removed
* `define(java.lang.String)` was removed
* `deleteById(java.lang.String)` was removed

#### `models.CommitmentPlan$Definition` was modified

* `withExistingAccount(java.lang.String,java.lang.String)` was removed

### Features Added

* `models.CommitmentPlanProvisioningState` was added

* `models.CommitmentPlanAccountAssociation$Definition` was added

* `models.CommitmentPlanAccountAssociation$Update` was added

* `models.CommitmentPlanAccountAssociationListResult` was added

* `models.CommitmentPlanAccountAssociation$UpdateStages` was added

* `models.CommitmentPlanAssociation` was added

* `models.PatchResourceTagsAndSku` was added

* `models.CommitmentPlanAccountAssociation$DefinitionStages` was added

* `models.MultiRegionSettings` was added

* `models.PatchResourceTags` was added

* `models.CommitmentPlanAccountAssociation` was added

* `models.RoutingMethods` was added

* `models.RegionSetting` was added

* `models.ModelLifecycleStatus` was added

#### `models.AccountModel` was modified

* `finetuneCapabilities()` was added
* `lifecycleStatus()` was added

#### `models.AccountProperties` was modified

* `withLocations(models.MultiRegionSettings)` was added
* `commitmentPlanAssociations()` was added
* `locations()` was added

#### `models.CommitmentPlan` was modified

* `kind()` was added
* `location()` was added
* `sku()` was added
* `region()` was added
* `regionName()` was added
* `tags()` was added

#### `models.CommitmentPlan$Update` was modified

* `withTags(java.util.Map)` was added
* `withSku(models.Sku)` was added

#### `models.CommitmentPlanProperties` was modified

* `provisioningState()` was added
* `withCommitmentPlanGuid(java.lang.String)` was added
* `commitmentPlanGuid()` was added

#### `models.CommitmentPlans` was modified

* `deleteAssociation(java.lang.String,java.lang.String,java.lang.String)` was added
* `deleteAssociation(java.lang.String,java.lang.String,java.lang.String,com.azure.core.util.Context)` was added
* `getByResourceGroupWithResponse(java.lang.String,java.lang.String,com.azure.core.util.Context)` was added
* `listByResourceGroup(java.lang.String)` was added
* `getAssociation(java.lang.String,java.lang.String,java.lang.String)` was added
* `deletePlan(java.lang.String,java.lang.String,com.azure.core.util.Context)` was added
* `definePlan(java.lang.String)` was added
* `defineAssociation(java.lang.String)` was added
* `deletePlanById(java.lang.String)` was added
* `getAssociationWithResponse(java.lang.String,java.lang.String,java.lang.String,com.azure.core.util.Context)` was added
* `listPlansBySubscription(com.azure.core.util.Context)` was added
* `deleteAssociationByIdWithResponse(java.lang.String,com.azure.core.util.Context)` was added
* `listByResourceGroup(java.lang.String,com.azure.core.util.Context)` was added
* `listPlansBySubscription()` was added
* `deleteAssociationById(java.lang.String)` was added
* `createOrUpdate(java.lang.String,java.lang.String,java.lang.String,fluent.models.CommitmentPlanInner)` was added
* `listAssociations(java.lang.String,java.lang.String)` was added
* `deletePlan(java.lang.String,java.lang.String)` was added
* `getAssociationById(java.lang.String)` was added
* `deletePlanByIdWithResponse(java.lang.String,com.azure.core.util.Context)` was added
* `createOrUpdateWithResponse(java.lang.String,java.lang.String,java.lang.String,fluent.models.CommitmentPlanInner,com.azure.core.util.Context)` was added
* `getAssociationByIdWithResponse(java.lang.String,com.azure.core.util.Context)` was added
* `listAssociations(java.lang.String,java.lang.String,com.azure.core.util.Context)` was added
* `getByResourceGroup(java.lang.String,java.lang.String)` was added

#### `models.CommitmentPlan$Definition` was modified

* `withTags(java.util.Map)` was added
* `withKind(java.lang.String)` was added
* `withRegion(java.lang.String)` was added
* `withSku(models.Sku)` was added
* `withRegion(com.azure.core.management.Region)` was added
* `withExistingResourceGroup(java.lang.String)` was added

## 1.0.0-beta.6 (2022-11-23)

- Azure Resource Manager CognitiveServices client library for Java. This package contains Microsoft Azure SDK for CognitiveServices Management SDK. Cognitive Services Management Client. Package tag package-2022-10. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Features Added

#### `models.DeploymentModel` was modified

* `callRateLimit()` was added

#### `models.AccountModel` was modified

* `callRateLimit()` was added

#### `models.DeploymentProperties` was modified

* `raiPolicyName()` was added
* `callRateLimit()` was added
* `withRaiPolicyName(java.lang.String)` was added
* `capabilities()` was added

## 1.0.0-beta.5 (2022-06-20)

- Azure Resource Manager CognitiveServices client library for Java. This package contains Microsoft Azure SDK for CognitiveServices Management SDK. Cognitive Services Management Client. Package tag package-2022-03. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Features Added

#### `models.Deployment` was modified

* `resourceGroupName()` was added

#### `models.Account` was modified

* `resourceGroupName()` was added

#### `models.CommitmentPlan` was modified

* `resourceGroupName()` was added

#### `models.PrivateEndpointConnection` was modified

* `resourceGroupName()` was added

## 1.0.0-beta.4 (2022-04-11)

- Azure Resource Manager CognitiveServices client library for Java. This package contains Microsoft Azure SDK for CognitiveServices Management SDK. Cognitive Services Management Client. Package tag package-2022-03. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Features Added

* `models.AccountModel` was added

* `models.ModelDeprecationInfo` was added

* `models.AccountModelListResult` was added

#### `CognitiveServicesManager` was modified

* `authenticate(com.azure.core.http.HttpPipeline,com.azure.core.management.profile.AzureProfile)` was added

#### `models.Accounts` was modified

* `listModels(java.lang.String,java.lang.String)` was added
* `listModels(java.lang.String,java.lang.String,com.azure.core.util.Context)` was added

#### `models.AccountProperties` was modified

* `withDynamicThrottlingEnabled(java.lang.Boolean)` was added
* `deletionDate()` was added
* `dynamicThrottlingEnabled()` was added
* `scheduledPurgeDate()` was added

#### `CognitiveServicesManager$Configurable` was modified

* `withRetryOptions(com.azure.core.http.policy.RetryOptions)` was added

#### `models.DeploymentScaleSettings` was modified

* `activeCapacity()` was added

## 1.0.0-beta.3 (2021-11-17)

- Azure Resource Manager CognitiveServices client library for Java. This package contains Microsoft Azure SDK for CognitiveServices Management SDK. Cognitive Services Management Client. Package tag package-2021-10. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Features Added

* `models.DeploymentProvisioningState` was added

* `models.CommitmentPlan$UpdateStages` was added

* `models.DeploymentModel` was added

* `models.CommitmentTiers` was added

* `models.Deployment` was added

* `models.Deployment$UpdateStages` was added

* `models.CommitmentCost` was added

* `models.CommitmentTier` was added

* `models.DeploymentProperties` was added

* `models.Deployments` was added

* `models.DeploymentScaleSettings` was added

* `models.CommitmentPlanListResult` was added

* `models.Deployment$DefinitionStages` was added

* `models.CommitmentPlan$DefinitionStages` was added

* `models.CommitmentPlan` was added

* `models.CommitmentPlan$Update` was added

* `models.CommitmentPlanProperties` was added

* `models.CommitmentPlans` was added

* `models.CommitmentQuota` was added

* `models.HostingModel` was added

* `models.CommitmentTierListResult` was added

* `models.Deployment$Definition` was added

* `models.DeploymentScaleType` was added

* `models.Deployment$Update` was added

* `models.CommitmentPeriod` was added

* `models.DeploymentListResult` was added

* `models.CommitmentPlan$Definition` was added

#### `CognitiveServicesManager` was modified

* `deployments()` was added
* `commitmentTiers()` was added
* `commitmentPlans()` was added

#### `models.CheckDomainAvailabilityParameter` was modified

* `kind()` was added
* `withKind(java.lang.String)` was added

#### `models.DomainAvailability` was modified

* `kind()` was added

#### `CognitiveServicesManager$Configurable` was modified

* `withScope(java.lang.String)` was added

## 1.0.0-beta.2 (2021-05-24)

- Azure Resource Manager CognitiveServices client library for Java. This package contains Microsoft Azure SDK for CognitiveServices Management SDK. Cognitive Services Management Client. Package tag package-2021-04. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).

### Breaking Change

* `models.OperationEntity` was removed

* `models.CheckDomainAvailabilityResult` was removed

* `models.CognitiveServicesAccount` was removed

* `models.ResourceSkusResult` was removed

* `models.CheckSkuAvailabilityResultList` was removed

* `models.CognitiveServicesAccountSkuChangeInfo` was removed

* `models.CognitiveServicesAccountListResult` was removed

* `models.CognitiveServicesAccountApiProperties` was removed

* `models.CognitiveServicesAccountKeys` was removed

* `models.CognitiveServicesResourceAndSku` was removed

* `models.OperationEntityListResult` was removed

* `models.CheckSkuAvailabilityResult` was removed

* `models.OperationDisplayInfo` was removed

* `models.UsagesResult` was removed

* `models.CognitiveServicesAccount$Update` was removed

* `models.CognitiveServicesAccountEnumerateSkusResult` was removed

* `models.CognitiveServicesAccountProperties` was removed

* `models.CognitiveServicesAccount$DefinitionStages` was removed

* `models.IdentityType` was removed

* `models.CognitiveServicesAccount$UpdateStages` was removed

* `models.CognitiveServicesAccount$Definition` was removed

#### `models.ResourceProviders` was modified

* `models.CheckDomainAvailabilityResult checkDomainAvailability(models.CheckDomainAvailabilityParameter)` -> `models.DomainAvailability checkDomainAvailability(models.CheckDomainAvailabilityParameter)`
* `models.CheckSkuAvailabilityResultList checkSkuAvailability(java.lang.String,models.CheckSkuAvailabilityParameter)` -> `models.SkuAvailabilityListResult checkSkuAvailability(java.lang.String,models.CheckSkuAvailabilityParameter)`

#### `models.Accounts` was modified

* `com.azure.core.http.rest.Response deleteByIdWithResponse(java.lang.String,com.azure.core.util.Context)` -> `void deleteByIdWithResponse(java.lang.String,com.azure.core.util.Context)`
* `getUsages(java.lang.String,java.lang.String)` was removed
* `getUsagesWithResponse(java.lang.String,java.lang.String,java.lang.String,com.azure.core.util.Context)` was removed
* `models.CognitiveServicesAccountEnumerateSkusResult listSkus(java.lang.String,java.lang.String)` -> `models.AccountSkuListResult listSkus(java.lang.String,java.lang.String)`
* `models.CognitiveServicesAccountKeys regenerateKey(java.lang.String,java.lang.String,models.RegenerateKeyParameters)` -> `models.ApiKeys regenerateKey(java.lang.String,java.lang.String,models.RegenerateKeyParameters)`
* `deleteWithResponse(java.lang.String,java.lang.String,com.azure.core.util.Context)` was removed
* `models.CognitiveServicesAccount$DefinitionStages$Blank define(java.lang.String)` -> `models.Account$DefinitionStages$Blank define(java.lang.String)`
* `models.CognitiveServicesAccountKeys listKeys(java.lang.String,java.lang.String)` -> `models.ApiKeys listKeys(java.lang.String,java.lang.String)`
* `models.CognitiveServicesAccount getByResourceGroup(java.lang.String,java.lang.String)` -> `models.Account getByResourceGroup(java.lang.String,java.lang.String)`
* `models.CognitiveServicesAccount getById(java.lang.String)` -> `models.Account getById(java.lang.String)`

#### `models.PrivateEndpointConnections` was modified

* `deleteWithResponse(java.lang.String,java.lang.String,java.lang.String,com.azure.core.util.Context)` was removed
* `com.azure.core.http.rest.Response deleteByIdWithResponse(java.lang.String,com.azure.core.util.Context)` -> `void deleteByIdWithResponse(java.lang.String,com.azure.core.util.Context)`

#### `models.UserAssignedIdentity` was modified

* `withClientId(java.lang.String)` was removed
* `withPrincipalId(java.lang.String)` was removed

#### `models.Identity` was modified

* `models.IdentityType type()` -> `models.ResourceIdentityType type()`
* `withType(models.IdentityType)` was removed

### New Feature

* `models.AzureEntityResource` was added

* `models.OperationListResult` was added

* `models.ActionType` was added

* `models.UsageListResult` was added

* `models.SkuAvailabilityListResult` was added

* `models.AccountProperties` was added

* `models.ApiProperties` was added

* `models.ApiKeys` was added

* `models.DeletedAccounts` was added

* `models.DomainAvailability` was added

* `models.Origin` was added

* `models.ThrottlingRule` was added

* `models.Operation` was added

* `models.OperationDisplay` was added

* `models.SkuChangeInfo` was added

* `models.QuotaLimit` was added

* `models.Account$UpdateStages` was added

* `models.ResourceIdentityType` was added

* `models.PrivateEndpointConnectionProvisioningState` was added

* `models.ResourceSkuListResult` was added

* `models.SkuAvailability` was added

* `models.RequestMatchPattern` was added

* `models.Account$Definition` was added

* `models.Account$Update` was added

* `models.AccountListResult` was added

* `models.AccountSku` was added

* `models.Account` was added

* `models.CallRateLimit` was added

* `models.AccountSkuListResult` was added

* `models.Account$DefinitionStages` was added

#### `CognitiveServicesManager` was modified

* `deletedAccounts()` was added

#### `models.Sku` was modified

* `capacity()` was added
* `family()` was added
* `withFamily(java.lang.String)` was added
* `withSize(java.lang.String)` was added
* `withTier(models.SkuTier)` was added
* `size()` was added
* `withCapacity(java.lang.Integer)` was added

#### `models.Accounts` was modified

* `listUsagesWithResponse(java.lang.String,java.lang.String,java.lang.String,com.azure.core.util.Context)` was added
* `listUsages(java.lang.String,java.lang.String)` was added
* `delete(java.lang.String,java.lang.String,com.azure.core.util.Context)` was added

#### `models.ResourceSkuRestrictions` was modified

* `withRestrictionInfo(models.ResourceSkuRestrictionInfo)` was added
* `withValues(java.util.List)` was added
* `withReasonCode(models.ResourceSkuRestrictionsReasonCode)` was added
* `withType(models.ResourceSkuRestrictionsType)` was added

#### `models.PrivateEndpointConnectionProperties` was modified

* `provisioningState()` was added

#### `models.ResourceSkuRestrictionInfo` was modified

* `withLocations(java.util.List)` was added
* `withZones(java.util.List)` was added

#### `models.PrivateEndpointConnections` was modified

* `delete(java.lang.String,java.lang.String,java.lang.String,com.azure.core.util.Context)` was added

#### `models.KeyVaultProperties` was modified

* `identityClientId()` was added
* `withIdentityClientId(java.lang.String)` was added

#### `models.MetricName` was modified

* `withValue(java.lang.String)` was added
* `withLocalizedValue(java.lang.String)` was added

#### `models.Usage` was modified

* `withNextResetTime(java.lang.String)` was added
* `withQuotaPeriod(java.lang.String)` was added
* `withUnit(models.UnitType)` was added
* `withCurrentValue(java.lang.Double)` was added
* `withName(models.MetricName)` was added
* `withLimit(java.lang.Double)` was added

#### `models.Identity` was modified

* `withType(models.ResourceIdentityType)` was added

#### `models.PrivateEndpointConnection` was modified

* `systemData()` was added

#### `models.UserOwnedStorage` was modified

* `identityClientId()` was added
* `withIdentityClientId(java.lang.String)` was added

## 1.0.0-beta.1 (2021-04-14)

- Azure Resource Manager CognitiveServices client library for Java. This package contains Microsoft Azure SDK for CognitiveServices Management SDK. Cognitive Services Management Client. Package tag package-2017-04. For documentation on how to use this package, please see [Azure Management Libraries for Java](https://aka.ms/azsdk/java/mgmt).
