```java
maven {
    parent : com.azure:azure-client-sdk-parent:1.7.0
    properties : com.azure.resourcemanager:azure-resourcemanager-dataprotection:1.7.0
    configuration {
        jacoco {
            min-line-coverage : 0.0
            min-branch-coverage : 0.0
        }
    }
    name : Microsoft Azure SDK for Data Protection Management
    description : This package contains Microsoft Azure SDK for Data Protection Management SDK. For documentation on how to use this package, please see https://aka.ms/azsdk/java/mgmt. Open API 2.0 Specs for Azure Data Protection service. Package api-version 2026-07-01.
    dependencies {
        // compile scope
        com.azure:azure-core 1.61.0
        com.azure:azure-core-management 1.20.0
        com.azure:azure-json 1.5.1
    }
}
module com.azure.resourcemanager.dataprotection {
    requires transitive com.azure.core.management;
    exports com.azure.resourcemanager.dataprotection;
    exports com.azure.resourcemanager.dataprotection.fluent;
    exports com.azure.resourcemanager.dataprotection.fluent.models;
    exports com.azure.resourcemanager.dataprotection.models;
    opens com.azure.resourcemanager.dataprotection.fluent.models to com.azure.core;
    opens com.azure.resourcemanager.dataprotection.models to com.azure.core;
    opens com.azure.resourcemanager.dataprotection.implementation.models to com.azure.core;
}
package com.azure.resourcemanager.dataprotection {
    public final class DataProtectionManager {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        public static DataProtectionManager authenticate(TokenCredential credential, AzureProfile profile)
        public static DataProtectionManager authenticate(HttpPipeline httpPipeline, AzureProfile profile)
        public BackupInstances backupInstances()
        public BackupInstancesExtensionRoutings backupInstancesExtensionRoutings()
        public BackupPolicies backupPolicies()
        public BackupVaultOperationResults backupVaultOperationResults()
        public BackupVaults backupVaults()
        public static Configurable configure()
        public DataProtectionOperations dataProtectionOperations()
        public DataProtections dataProtections()
        public DeletedBackupInstances deletedBackupInstances()
        public DeletedBackupVaults deletedBackupVaults()
        public DppResourceGuardProxies dppResourceGuardProxies()
        public ExportJobs exportJobs()
        public ExportJobsOperationResults exportJobsOperationResults()
        public FetchCrossRegionRestoreJobs fetchCrossRegionRestoreJobs()
        public FetchCrossRegionRestoreJobsOperations fetchCrossRegionRestoreJobsOperations()
        public FetchSecondaryRecoveryPoints fetchSecondaryRecoveryPoints()
        public Jobs jobs()
        public OperationResults operationResults()
        public OperationStatus operationStatus()
        public OperationStatusBackupVaultContexts operationStatusBackupVaultContexts()
        public OperationStatusResourceGroupContexts operationStatusResourceGroupContexts()
        public RecoveryPoints recoveryPoints()
        public ResourceGuards resourceGuards()
        public RestorableTimeRanges restorableTimeRanges()
        public DataProtectionManagementClient serviceClient()
        public static final class Configurable {
            // This class does not have any public constructors, and is not able to be instantiated using 'new'.
            public DataProtectionManager authenticate(TokenCredential credential, AzureProfile profile)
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
package com.azure.resourcemanager.dataprotection.fluent {
    public interface BackupInstancesClient {
        BackupInstanceResourceInner get(String resourceGroupName, String vaultName, String backupInstanceName)
        OperationJobExtendedInfoInner adhocBackup(String resourceGroupName, String vaultName, String backupInstanceName, TriggerBackupRequest parameters)
        OperationJobExtendedInfoInner adhocBackup(String resourceGroupName, String vaultName, String backupInstanceName, TriggerBackupRequest parameters, Context context)
        BackupInstanceResourceInner getBackupInstanceOperationResult(String resourceGroupName, String vaultName, String backupInstanceName, String operationId)
        Response<BackupInstanceResourceInner> getBackupInstanceOperationResultWithResponse(String resourceGroupName, String vaultName, String backupInstanceName, String operationId, Context context)
        SyncPoller<PollResult<OperationJobExtendedInfoInner>, OperationJobExtendedInfoInner> beginAdhocBackup(String resourceGroupName, String vaultName, String backupInstanceName, TriggerBackupRequest parameters)
        SyncPoller<PollResult<OperationJobExtendedInfoInner>, OperationJobExtendedInfoInner> beginAdhocBackup(String resourceGroupName, String vaultName, String backupInstanceName, TriggerBackupRequest parameters, Context context)
        SyncPoller<PollResult<BackupInstanceResourceInner>, BackupInstanceResourceInner> beginCreateOrUpdate(String resourceGroupName, String vaultName, String backupInstanceName, BackupInstanceResourceInner parameters)
        SyncPoller<PollResult<BackupInstanceResourceInner>, BackupInstanceResourceInner> beginCreateOrUpdate(String resourceGroupName, String vaultName, String backupInstanceName, BackupInstanceResourceInner parameters, Context context)
        SyncPoller<PollResult<Void>, Void> beginDelete(String resourceGroupName, String vaultName, String backupInstanceName)
        SyncPoller<PollResult<Void>, Void> beginDelete(String resourceGroupName, String vaultName, String backupInstanceName, Context context)
        SyncPoller<PollResult<Void>, Void> beginResumeBackups(String resourceGroupName, String vaultName, String backupInstanceName)
        SyncPoller<PollResult<Void>, Void> beginResumeBackups(String resourceGroupName, String vaultName, String backupInstanceName, Context context)
        SyncPoller<PollResult<Void>, Void> beginResumeProtection(String resourceGroupName, String vaultName, String backupInstanceName)
        SyncPoller<PollResult<Void>, Void> beginResumeProtection(String resourceGroupName, String vaultName, String backupInstanceName, Context context)
        SyncPoller<PollResult<Void>, Void> beginStopProtection(String resourceGroupName, String vaultName, String backupInstanceName)
        SyncPoller<PollResult<Void>, Void> beginStopProtection(String resourceGroupName, String vaultName, String backupInstanceName, StopProtectionRequest parameters, Context context)
        SyncPoller<PollResult<Void>, Void> beginSuspendBackups(String resourceGroupName, String vaultName, String backupInstanceName)
        SyncPoller<PollResult<Void>, Void> beginSuspendBackups(String resourceGroupName, String vaultName, String backupInstanceName, SuspendBackupRequest parameters, Context context)
        SyncPoller<PollResult<Void>, Void> beginSyncBackupInstance(String resourceGroupName, String vaultName, String backupInstanceName, SyncBackupInstanceRequest parameters)
        SyncPoller<PollResult<Void>, Void> beginSyncBackupInstance(String resourceGroupName, String vaultName, String backupInstanceName, SyncBackupInstanceRequest parameters, Context context)
        SyncPoller<PollResult<OperationJobExtendedInfoInner>, OperationJobExtendedInfoInner> beginTriggerCrossRegionRestore(String resourceGroupName, String location, CrossRegionRestoreRequestObject parameters)
        SyncPoller<PollResult<OperationJobExtendedInfoInner>, OperationJobExtendedInfoInner> beginTriggerCrossRegionRestore(String resourceGroupName, String location, CrossRegionRestoreRequestObject parameters, Context context)
        SyncPoller<PollResult<Void>, Void> beginTriggerRehydrate(String resourceGroupName, String vaultName, String backupInstanceName, AzureBackupRehydrationRequest parameters)
        SyncPoller<PollResult<Void>, Void> beginTriggerRehydrate(String resourceGroupName, String vaultName, String backupInstanceName, AzureBackupRehydrationRequest parameters, Context context)
        SyncPoller<PollResult<OperationJobExtendedInfoInner>, OperationJobExtendedInfoInner> beginTriggerRestore(String resourceGroupName, String vaultName, String backupInstanceName, AzureBackupRestoreRequest parameters)
        SyncPoller<PollResult<OperationJobExtendedInfoInner>, OperationJobExtendedInfoInner> beginTriggerRestore(String resourceGroupName, String vaultName, String backupInstanceName, AzureBackupRestoreRequest parameters, Context context)
        SyncPoller<PollResult<OperationJobExtendedInfoInner>, OperationJobExtendedInfoInner> beginValidateCrossRegionRestore(String resourceGroupName, String location, ValidateCrossRegionRestoreRequestObject parameters)
        SyncPoller<PollResult<OperationJobExtendedInfoInner>, OperationJobExtendedInfoInner> beginValidateCrossRegionRestore(String resourceGroupName, String location, ValidateCrossRegionRestoreRequestObject parameters, Context context)
        SyncPoller<PollResult<OperationJobExtendedInfoInner>, OperationJobExtendedInfoInner> beginValidateForBackup(String resourceGroupName, String vaultName, ValidateForBackupRequest parameters)
        SyncPoller<PollResult<OperationJobExtendedInfoInner>, OperationJobExtendedInfoInner> beginValidateForBackup(String resourceGroupName, String vaultName, ValidateForBackupRequest parameters, Context context)
        SyncPoller<PollResult<Void>, Void> beginValidateForModifyBackup(String resourceGroupName, String vaultName, String backupInstanceName, ValidateForModifyBackupRequest parameters)
        SyncPoller<PollResult<Void>, Void> beginValidateForModifyBackup(String resourceGroupName, String vaultName, String backupInstanceName, ValidateForModifyBackupRequest parameters, Context context)
        SyncPoller<PollResult<OperationJobExtendedInfoInner>, OperationJobExtendedInfoInner> beginValidateForRestore(String resourceGroupName, String vaultName, String backupInstanceName, ValidateRestoreRequestObject parameters)
        SyncPoller<PollResult<OperationJobExtendedInfoInner>, OperationJobExtendedInfoInner> beginValidateForRestore(String resourceGroupName, String vaultName, String backupInstanceName, ValidateRestoreRequestObject parameters, Context context)
        BackupInstanceResourceInner createOrUpdate(String resourceGroupName, String vaultName, String backupInstanceName, BackupInstanceResourceInner parameters)
        BackupInstanceResourceInner createOrUpdate(String resourceGroupName, String vaultName, String backupInstanceName, BackupInstanceResourceInner parameters, Context context)
        void delete(String resourceGroupName, String vaultName, String backupInstanceName)
        void delete(String resourceGroupName, String vaultName, String backupInstanceName, Context context)
        PagedIterable<BackupInstanceResourceInner> list(String resourceGroupName, String vaultName)
        PagedIterable<BackupInstanceResourceInner> list(String resourceGroupName, String vaultName, Context context)
        void resumeBackups(String resourceGroupName, String vaultName, String backupInstanceName)
        void resumeBackups(String resourceGroupName, String vaultName, String backupInstanceName, Context context)
        void resumeProtection(String resourceGroupName, String vaultName, String backupInstanceName)
        void resumeProtection(String resourceGroupName, String vaultName, String backupInstanceName, Context context)
        void stopProtection(String resourceGroupName, String vaultName, String backupInstanceName)
        void stopProtection(String resourceGroupName, String vaultName, String backupInstanceName, StopProtectionRequest parameters, Context context)
        void suspendBackups(String resourceGroupName, String vaultName, String backupInstanceName)
        void suspendBackups(String resourceGroupName, String vaultName, String backupInstanceName, SuspendBackupRequest parameters, Context context)
        void syncBackupInstance(String resourceGroupName, String vaultName, String backupInstanceName, SyncBackupInstanceRequest parameters)
        void syncBackupInstance(String resourceGroupName, String vaultName, String backupInstanceName, SyncBackupInstanceRequest parameters, Context context)
        OperationJobExtendedInfoInner triggerCrossRegionRestore(String resourceGroupName, String location, CrossRegionRestoreRequestObject parameters)
        OperationJobExtendedInfoInner triggerCrossRegionRestore(String resourceGroupName, String location, CrossRegionRestoreRequestObject parameters, Context context)
        void triggerRehydrate(String resourceGroupName, String vaultName, String backupInstanceName, AzureBackupRehydrationRequest parameters)
        void triggerRehydrate(String resourceGroupName, String vaultName, String backupInstanceName, AzureBackupRehydrationRequest parameters, Context context)
        OperationJobExtendedInfoInner triggerRestore(String resourceGroupName, String vaultName, String backupInstanceName, AzureBackupRestoreRequest parameters)
        OperationJobExtendedInfoInner triggerRestore(String resourceGroupName, String vaultName, String backupInstanceName, AzureBackupRestoreRequest parameters, Context context)
        OperationJobExtendedInfoInner validateCrossRegionRestore(String resourceGroupName, String location, ValidateCrossRegionRestoreRequestObject parameters)
        OperationJobExtendedInfoInner validateCrossRegionRestore(String resourceGroupName, String location, ValidateCrossRegionRestoreRequestObject parameters, Context context)
        OperationJobExtendedInfoInner validateForBackup(String resourceGroupName, String vaultName, ValidateForBackupRequest parameters)
        OperationJobExtendedInfoInner validateForBackup(String resourceGroupName, String vaultName, ValidateForBackupRequest parameters, Context context)
        void validateForModifyBackup(String resourceGroupName, String vaultName, String backupInstanceName, ValidateForModifyBackupRequest parameters)
        void validateForModifyBackup(String resourceGroupName, String vaultName, String backupInstanceName, ValidateForModifyBackupRequest parameters, Context context)
        OperationJobExtendedInfoInner validateForRestore(String resourceGroupName, String vaultName, String backupInstanceName, ValidateRestoreRequestObject parameters)
        OperationJobExtendedInfoInner validateForRestore(String resourceGroupName, String vaultName, String backupInstanceName, ValidateRestoreRequestObject parameters, Context context)
        Response<BackupInstanceResourceInner> getWithResponse(String resourceGroupName, String vaultName, String backupInstanceName, Context context)
    }
    public interface BackupInstancesExtensionRoutingsClient {
        PagedIterable<BackupInstanceResourceInner> list(String resourceId)
        PagedIterable<BackupInstanceResourceInner> list(String resourceId, Context context)
    }
    public interface BackupPoliciesClient {
        BaseBackupPolicyResourceInner get(String resourceGroupName, String vaultName, String backupPolicyName)
        BaseBackupPolicyResourceInner createOrUpdate(String resourceGroupName, String vaultName, String backupPolicyName, BaseBackupPolicyResourceInner parameters)
        Response<BaseBackupPolicyResourceInner> createOrUpdateWithResponse(String resourceGroupName, String vaultName, String backupPolicyName, BaseBackupPolicyResourceInner parameters, Context context)
        void delete(String resourceGroupName, String vaultName, String backupPolicyName)
        Response<Void> deleteWithResponse(String resourceGroupName, String vaultName, String backupPolicyName, Context context)
        PagedIterable<BaseBackupPolicyResourceInner> list(String resourceGroupName, String vaultName)
        PagedIterable<BaseBackupPolicyResourceInner> list(String resourceGroupName, String vaultName, Context context)
        Response<BaseBackupPolicyResourceInner> getWithResponse(String resourceGroupName, String vaultName, String backupPolicyName, Context context)
    }
    public interface BackupVaultOperationResultsClient {
        BackupVaultResourceInner get(String resourceGroupName, String vaultName, String operationId)
        BackupVaultOperationResultsGetResponse getWithResponse(String resourceGroupName, String vaultName, String operationId, Context context)
    }
    public interface BackupVaultsClient {
        SyncPoller<PollResult<BackupVaultResourceInner>, BackupVaultResourceInner> beginCreateOrUpdate(String resourceGroupName, String vaultName, BackupVaultResourceInner parameters)
        SyncPoller<PollResult<BackupVaultResourceInner>, BackupVaultResourceInner> beginCreateOrUpdate(String resourceGroupName, String vaultName, BackupVaultResourceInner parameters, String xMsDeletedVaultId, Context context)
        SyncPoller<PollResult<Void>, Void> beginDelete(String resourceGroupName, String vaultName)
        SyncPoller<PollResult<Void>, Void> beginDelete(String resourceGroupName, String vaultName, Context context)
        SyncPoller<PollResult<BackupVaultResourceInner>, BackupVaultResourceInner> beginUpdate(String resourceGroupName, String vaultName, PatchResourceRequestInput parameters)
        SyncPoller<PollResult<BackupVaultResourceInner>, BackupVaultResourceInner> beginUpdate(String resourceGroupName, String vaultName, PatchResourceRequestInput parameters, Context context)
        BackupVaultResourceInner getByResourceGroup(String resourceGroupName, String vaultName)
        Response<BackupVaultResourceInner> getByResourceGroupWithResponse(String resourceGroupName, String vaultName, Context context)
        CheckNameAvailabilityResultInner checkNameAvailability(String resourceGroupName, String location, CheckNameAvailabilityRequest parameters)
        Response<CheckNameAvailabilityResultInner> checkNameAvailabilityWithResponse(String resourceGroupName, String location, CheckNameAvailabilityRequest parameters, Context context)
        BackupVaultResourceInner createOrUpdate(String resourceGroupName, String vaultName, BackupVaultResourceInner parameters)
        BackupVaultResourceInner createOrUpdate(String resourceGroupName, String vaultName, BackupVaultResourceInner parameters, String xMsDeletedVaultId, Context context)
        void delete(String resourceGroupName, String vaultName)
        void delete(String resourceGroupName, String vaultName, Context context)
        PagedIterable<BackupVaultResourceInner> list()
        PagedIterable<BackupVaultResourceInner> list(Context context)
        PagedIterable<BackupVaultResourceInner> listByResourceGroup(String resourceGroupName)
        PagedIterable<BackupVaultResourceInner> listByResourceGroup(String resourceGroupName, Context context)
        BackupVaultResourceInner update(String resourceGroupName, String vaultName, PatchResourceRequestInput parameters)
        BackupVaultResourceInner update(String resourceGroupName, String vaultName, PatchResourceRequestInput parameters, Context context)
    }
    public interface DataProtectionManagementClient {
        String getApiVersion()
        BackupInstancesClient getBackupInstances()
        BackupInstancesExtensionRoutingsClient getBackupInstancesExtensionRoutings()
        BackupPoliciesClient getBackupPolicies()
        BackupVaultOperationResultsClient getBackupVaultOperationResults()
        BackupVaultsClient getBackupVaults()
        DataProtectionOperationsClient getDataProtectionOperations()
        DataProtectionsClient getDataProtections()
        Duration getDefaultPollInterval()
        DeletedBackupInstancesClient getDeletedBackupInstances()
        DeletedBackupVaultsClient getDeletedBackupVaults()
        DppResourceGuardProxiesClient getDppResourceGuardProxies()
        String getEndpoint()
        ExportJobsClient getExportJobs()
        ExportJobsOperationResultsClient getExportJobsOperationResults()
        FetchCrossRegionRestoreJobsClient getFetchCrossRegionRestoreJobs()
        FetchCrossRegionRestoreJobsOperationsClient getFetchCrossRegionRestoreJobsOperations()
        FetchSecondaryRecoveryPointsClient getFetchSecondaryRecoveryPoints()
        HttpPipeline getHttpPipeline()
        JobsClient getJobs()
        OperationResultsClient getOperationResults()
        OperationStatusClient getOperationStatus()
        OperationStatusBackupVaultContextsClient getOperationStatusBackupVaultContexts()
        OperationStatusResourceGroupContextsClient getOperationStatusResourceGroupContexts()
        RecoveryPointsClient getRecoveryPoints()
        ResourceGuardsClient getResourceGuards()
        RestorableTimeRangesClient getRestorableTimeRanges()
        String getSubscriptionId()
    }
    public interface DataProtectionOperationsClient {
        PagedIterable<OperationInner> list()
        PagedIterable<OperationInner> list(Context context)
    }
    public interface DataProtectionsClient {
        FeatureValidationResponseBaseInner checkFeatureSupport(String location, FeatureValidationRequestBase parameters)
        Response<FeatureValidationResponseBaseInner> checkFeatureSupportWithResponse(String location, FeatureValidationRequestBase parameters, Context context)
    }
    public interface DeletedBackupInstancesClient {
        DeletedBackupInstanceResourceInner get(String resourceGroupName, String vaultName, String backupInstanceName)
        SyncPoller<PollResult<Void>, Void> beginUndelete(String resourceGroupName, String vaultName, String backupInstanceName)
        SyncPoller<PollResult<Void>, Void> beginUndelete(String resourceGroupName, String vaultName, String backupInstanceName, Context context)
        PagedIterable<DeletedBackupInstanceResourceInner> list(String resourceGroupName, String vaultName)
        PagedIterable<DeletedBackupInstanceResourceInner> list(String resourceGroupName, String vaultName, Context context)
        void undelete(String resourceGroupName, String vaultName, String backupInstanceName)
        void undelete(String resourceGroupName, String vaultName, String backupInstanceName, Context context)
        Response<DeletedBackupInstanceResourceInner> getWithResponse(String resourceGroupName, String vaultName, String backupInstanceName, Context context)
    }
    public interface DeletedBackupVaultsClient {
        DeletedBackupVaultResourceInner get(String location, String deletedVaultName)
        PagedIterable<DeletedBackupVaultResourceInner> listByLocation(String location)
        PagedIterable<DeletedBackupVaultResourceInner> listByLocation(String location, Context context)
        Response<DeletedBackupVaultResourceInner> getWithResponse(String location, String deletedVaultName, Context context)
    }
    public interface DppResourceGuardProxiesClient {
        ResourceGuardProxyBaseResourceInner get(String resourceGroupName, String vaultName, String resourceGuardProxyName)
        ResourceGuardProxyBaseResourceInner createOrUpdate(String resourceGroupName, String vaultName, String resourceGuardProxyName, ResourceGuardProxyBaseResourceInner parameters)
        Response<ResourceGuardProxyBaseResourceInner> createOrUpdateWithResponse(String resourceGroupName, String vaultName, String resourceGuardProxyName, ResourceGuardProxyBaseResourceInner parameters, Context context)
        void delete(String resourceGroupName, String vaultName, String resourceGuardProxyName)
        Response<Void> deleteWithResponse(String resourceGroupName, String vaultName, String resourceGuardProxyName, Context context)
        PagedIterable<ResourceGuardProxyBaseResourceInner> list(String resourceGroupName, String vaultName)
        PagedIterable<ResourceGuardProxyBaseResourceInner> list(String resourceGroupName, String vaultName, Context context)
        UnlockDeleteResponseInner unlockDelete(String resourceGroupName, String vaultName, String resourceGuardProxyName, UnlockDeleteRequest parameters)
        Response<UnlockDeleteResponseInner> unlockDeleteWithResponse(String resourceGroupName, String vaultName, String resourceGuardProxyName, UnlockDeleteRequest parameters, Context context)
        Response<ResourceGuardProxyBaseResourceInner> getWithResponse(String resourceGroupName, String vaultName, String resourceGuardProxyName, Context context)
    }
    public interface ExportJobsClient {
        SyncPoller<PollResult<Void>, Void> beginTrigger(String resourceGroupName, String vaultName)
        SyncPoller<PollResult<Void>, Void> beginTrigger(String resourceGroupName, String vaultName, Context context)
        void trigger(String resourceGroupName, String vaultName)
        void trigger(String resourceGroupName, String vaultName, Context context)
    }
    public interface ExportJobsOperationResultsClient {
        ExportJobsResultInner get(String resourceGroupName, String vaultName, String operationId)
        Response<ExportJobsResultInner> getWithResponse(String resourceGroupName, String vaultName, String operationId, Context context)
    }
    public interface FetchCrossRegionRestoreJobsClient {
        AzureBackupJobResourceInner get(String resourceGroupName, String location, CrossRegionRestoreJobRequest parameters)
        Response<AzureBackupJobResourceInner> getWithResponse(String resourceGroupName, String location, CrossRegionRestoreJobRequest parameters, Context context)
    }
    public interface FetchCrossRegionRestoreJobsOperationsClient {
        PagedIterable<AzureBackupJobResourceInner> list(String resourceGroupName, String location, CrossRegionRestoreJobsRequest parameters)
        PagedIterable<AzureBackupJobResourceInner> list(String resourceGroupName, String location, CrossRegionRestoreJobsRequest parameters, String filter, Context context)
    }
    public interface FetchSecondaryRecoveryPointsClient {
        PagedIterable<AzureBackupRecoveryPointResourceInner> list(String resourceGroupName, String location, FetchSecondaryRPsRequestParameters parameters)
        PagedIterable<AzureBackupRecoveryPointResourceInner> list(String resourceGroupName, String location, FetchSecondaryRPsRequestParameters parameters, String filter, String skipToken, Context context)
    }
    public interface JobsClient {
        AzureBackupJobResourceInner get(String resourceGroupName, String vaultName, String jobId)
        PagedIterable<AzureBackupJobResourceInner> list(String resourceGroupName, String vaultName)
        PagedIterable<AzureBackupJobResourceInner> list(String resourceGroupName, String vaultName, Context context)
        Response<AzureBackupJobResourceInner> getWithResponse(String resourceGroupName, String vaultName, String jobId, Context context)
    }
    public interface OperationResultsClient {
        OperationJobExtendedInfoInner get(String operationId, String location)
        OperationResultsGetResponse getWithResponse(String operationId, String location, Context context)
    }
    public interface OperationStatusBackupVaultContextsClient {
        OperationResourceInner get(String resourceGroupName, String vaultName, String operationId)
        Response<OperationResourceInner> getWithResponse(String resourceGroupName, String vaultName, String operationId, Context context)
    }
    public interface OperationStatusClient {
        OperationResourceInner get(String location, String operationId)
        Response<OperationResourceInner> getWithResponse(String location, String operationId, Context context)
    }
    public interface OperationStatusResourceGroupContextsClient {
        OperationResourceInner getByResourceGroup(String resourceGroupName, String operationId)
        Response<OperationResourceInner> getByResourceGroupWithResponse(String resourceGroupName, String operationId, Context context)
    }
    public interface RecoveryPointsClient {
        AzureBackupRecoveryPointResourceInner get(String resourceGroupName, String vaultName, String backupInstanceName, String recoveryPointId)
        PagedIterable<AzureBackupRecoveryPointResourceInner> list(String resourceGroupName, String vaultName, String backupInstanceName)
        PagedIterable<AzureBackupRecoveryPointResourceInner> list(String resourceGroupName, String vaultName, String backupInstanceName, String filter, String skipToken, Context context)
        Response<AzureBackupRecoveryPointResourceInner> getWithResponse(String resourceGroupName, String vaultName, String backupInstanceName, String recoveryPointId, Context context)
    }
    public interface ResourceGuardsClient {
        PagedIterable<DppBaseResourceInner> getBackupSecurityPinRequestsObjects(String resourceGroupName, String resourceGuardsName)
        PagedIterable<DppBaseResourceInner> getBackupSecurityPinRequestsObjects(String resourceGroupName, String resourceGuardsName, Context context)
        ResourceGuardResourceInner getByResourceGroup(String resourceGroupName, String resourceGuardsName)
        Response<ResourceGuardResourceInner> getByResourceGroupWithResponse(String resourceGroupName, String resourceGuardsName, Context context)
        DppBaseResourceInner getDefaultBackupSecurityPinRequestsObject(String resourceGroupName, String resourceGuardsName, String requestName)
        Response<DppBaseResourceInner> getDefaultBackupSecurityPinRequestsObjectWithResponse(String resourceGroupName, String resourceGuardsName, String requestName, Context context)
        DppBaseResourceInner getDefaultDeleteProtectedItemRequestsObject(String resourceGroupName, String resourceGuardsName, String requestName)
        Response<DppBaseResourceInner> getDefaultDeleteProtectedItemRequestsObjectWithResponse(String resourceGroupName, String resourceGuardsName, String requestName, Context context)
        DppBaseResourceInner getDefaultDeleteResourceGuardProxyRequestsObject(String resourceGroupName, String resourceGuardsName, String requestName)
        Response<DppBaseResourceInner> getDefaultDeleteResourceGuardProxyRequestsObjectWithResponse(String resourceGroupName, String resourceGuardsName, String requestName, Context context)
        DppBaseResourceInner getDefaultDisableSoftDeleteRequestsObject(String resourceGroupName, String resourceGuardsName, String requestName)
        Response<DppBaseResourceInner> getDefaultDisableSoftDeleteRequestsObjectWithResponse(String resourceGroupName, String resourceGuardsName, String requestName, Context context)
        DppBaseResourceInner getDefaultUpdateProtectedItemRequestsObject(String resourceGroupName, String resourceGuardsName, String requestName)
        Response<DppBaseResourceInner> getDefaultUpdateProtectedItemRequestsObjectWithResponse(String resourceGroupName, String resourceGuardsName, String requestName, Context context)
        DppBaseResourceInner getDefaultUpdateProtectionPolicyRequestsObject(String resourceGroupName, String resourceGuardsName, String requestName)
        Response<DppBaseResourceInner> getDefaultUpdateProtectionPolicyRequestsObjectWithResponse(String resourceGroupName, String resourceGuardsName, String requestName, Context context)
        void delete(String resourceGroupName, String resourceGuardsName)
        PagedIterable<DppBaseResourceInner> getDeleteProtectedItemRequestsObjects(String resourceGroupName, String resourceGuardsName)
        PagedIterable<DppBaseResourceInner> getDeleteProtectedItemRequestsObjects(String resourceGroupName, String resourceGuardsName, Context context)
        PagedIterable<DppBaseResourceInner> getDeleteResourceGuardProxyRequestsObjects(String resourceGroupName, String resourceGuardsName)
        PagedIterable<DppBaseResourceInner> getDeleteResourceGuardProxyRequestsObjects(String resourceGroupName, String resourceGuardsName, Context context)
        Response<Void> deleteWithResponse(String resourceGroupName, String resourceGuardsName, Context context)
        PagedIterable<DppBaseResourceInner> getDisableSoftDeleteRequestsObjects(String resourceGroupName, String resourceGuardsName)
        PagedIterable<DppBaseResourceInner> getDisableSoftDeleteRequestsObjects(String resourceGroupName, String resourceGuardsName, Context context)
        PagedIterable<ResourceGuardResourceInner> list()
        PagedIterable<ResourceGuardResourceInner> list(Context context)
        PagedIterable<ResourceGuardResourceInner> listByResourceGroup(String resourceGroupName)
        PagedIterable<ResourceGuardResourceInner> listByResourceGroup(String resourceGroupName, Context context)
        ResourceGuardResourceInner patch(String resourceGroupName, String resourceGuardsName, PatchResourceGuardInput parameters)
        Response<ResourceGuardResourceInner> patchWithResponse(String resourceGroupName, String resourceGuardsName, PatchResourceGuardInput parameters, Context context)
        ResourceGuardResourceInner put(String resourceGroupName, String resourceGuardsName, ResourceGuardResourceInner parameters)
        Response<ResourceGuardResourceInner> putWithResponse(String resourceGroupName, String resourceGuardsName, ResourceGuardResourceInner parameters, Context context)
        PagedIterable<DppBaseResourceInner> getUpdateProtectedItemRequestsObjects(String resourceGroupName, String resourceGuardsName)
        PagedIterable<DppBaseResourceInner> getUpdateProtectedItemRequestsObjects(String resourceGroupName, String resourceGuardsName, Context context)
        PagedIterable<DppBaseResourceInner> getUpdateProtectionPolicyRequestsObjects(String resourceGroupName, String resourceGuardsName)
        PagedIterable<DppBaseResourceInner> getUpdateProtectionPolicyRequestsObjects(String resourceGroupName, String resourceGuardsName, Context context)
    }
    public interface RestorableTimeRangesClient {
        AzureBackupFindRestorableTimeRangesResponseResourceInner find(String resourceGroupName, String vaultName, String backupInstanceName, AzureBackupFindRestorableTimeRangesRequest parameters)
        Response<AzureBackupFindRestorableTimeRangesResponseResourceInner> findWithResponse(String resourceGroupName, String vaultName, String backupInstanceName, AzureBackupFindRestorableTimeRangesRequest parameters, Context context)
    }
}
package com.azure.resourcemanager.dataprotection.fluent.models {
    @Immutable
    public final class AzureBackupFindRestorableTimeRangesResponseResourceInner extends DppResource {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        public static AzureBackupFindRestorableTimeRangesResponseResourceInner fromJson(JsonReader jsonReader) throws IOException
        @Override public String id()
        @Override public String name()
        public AzureBackupFindRestorableTimeRangesResponse properties()
        @Override public SystemData systemData()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        @Override public String type()
    }
    @Immutable
    public final class AzureBackupJobResourceInner extends ProxyResource {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        public static AzureBackupJobResourceInner fromJson(JsonReader jsonReader) throws IOException
        @Override public String id()
        @Override public String name()
        public AzureBackupJob properties()
        public SystemData systemData()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        @Override public String type()
    }
    @Immutable
    public final class AzureBackupRecoveryPointResourceInner extends ProxyResource {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        public static AzureBackupRecoveryPointResourceInner fromJson(JsonReader jsonReader) throws IOException
        @Override public String id()
        @Override public String name()
        public AzureBackupRecoveryPoint properties()
        public SystemData systemData()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        @Override public String type()
    }
    @Fluent
    public final class BackupInstanceResourceInner extends ProxyResource {
        public BackupInstanceResourceInner()
        public static BackupInstanceResourceInner fromJson(JsonReader jsonReader) throws IOException
        @Override public String id()
        @Override public String name()
        public BackupInstance properties()
        public SystemData systemData()
        public Map<String, String> tags()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        @Override public String type()
        public BackupInstanceResourceInner withProperties(BackupInstance properties)
        public BackupInstanceResourceInner withTags(Map<String, String> tags)
    }
    @Fluent
    public final class BackupVaultResourceInner extends Resource {
        public BackupVaultResourceInner()
        public String etag()
        public static BackupVaultResourceInner fromJson(JsonReader jsonReader) throws IOException
        @Override public String id()
        public DppIdentityDetails identity()
        @Override public String name()
        public BackupVault properties()
        public SystemData systemData()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        @Override public String type()
        public BackupVaultResourceInner withEtag(String etag)
        public BackupVaultResourceInner withIdentity(DppIdentityDetails identity)
        @Override public BackupVaultResourceInner withLocation(String location)
        public BackupVaultResourceInner withProperties(BackupVault properties)
        @Override public BackupVaultResourceInner withTags(Map<String, String> tags)
    }
    @Fluent
    public final class BaseBackupPolicyResourceInner extends ProxyResource {
        public BaseBackupPolicyResourceInner()
        public static BaseBackupPolicyResourceInner fromJson(JsonReader jsonReader) throws IOException
        @Override public String id()
        @Override public String name()
        public BaseBackupPolicy properties()
        public SystemData systemData()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        @Override public String type()
        public BaseBackupPolicyResourceInner withProperties(BaseBackupPolicy properties)
    }
    @Immutable
    public final class CheckNameAvailabilityResultInner implements JsonSerializable<CheckNameAvailabilityResultInner> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        public String message()
        public Boolean nameAvailable()
        public String reason()
    }
    @Immutable
    public final class DeletedBackupInstanceResourceInner extends ProxyResource {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        public static DeletedBackupInstanceResourceInner fromJson(JsonReader jsonReader) throws IOException
        @Override public String id()
        @Override public String name()
        public DeletedBackupInstance properties()
        public SystemData systemData()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        @Override public String type()
    }
    @Immutable
    public final class DeletedBackupVaultResourceInner extends ProxyResource {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        public static DeletedBackupVaultResourceInner fromJson(JsonReader jsonReader) throws IOException
        @Override public String id()
        @Override public String name()
        public DeletedBackupVault properties()
        public SystemData systemData()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        @Override public String type()
    }
    @Immutable
    public final class DppBaseResourceInner extends ProxyResource {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        public static DppBaseResourceInner fromJson(JsonReader jsonReader) throws IOException
        @Override public String id()
        @Override public String name()
        public SystemData systemData()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        @Override public String type()
    }
    @Immutable
    public final class ExportJobsResultInner implements JsonSerializable<ExportJobsResultInner> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        public String blobSasKey()
        public String blobUrl()
        public String excelFileBlobSasKey()
        public String excelFileBlobUrl()
    }
    @Immutable
    public class FeatureValidationResponseBaseInner implements JsonSerializable<FeatureValidationResponseBaseInner> {
        protected FeatureValidationResponseBaseInner()
        public String objectType()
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
    @Immutable
    public final class OperationJobExtendedInfoInner extends OperationExtendedInfo {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        public static OperationJobExtendedInfoInner fromJson(JsonReader jsonReader) throws IOException
        public String jobId()
        @Override public String objectType()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
    }
    @Immutable
    public final class OperationResourceInner implements JsonSerializable<OperationResourceInner> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        public OffsetDateTime endTime()
        public ManagementError error()
        public String id()
        public String name()
        public OperationExtendedInfo properties()
        public OffsetDateTime startTime()
        public String status()
    }
    @Fluent
    public final class ResourceGuardProxyBaseResourceInner extends ProxyResource {
        public ResourceGuardProxyBaseResourceInner()
        public static ResourceGuardProxyBaseResourceInner fromJson(JsonReader jsonReader) throws IOException
        @Override public String id()
        @Override public String name()
        public ResourceGuardProxyBase properties()
        public SystemData systemData()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        @Override public String type()
        public ResourceGuardProxyBaseResourceInner withProperties(ResourceGuardProxyBase properties)
    }
    @Fluent
    public final class ResourceGuardResourceInner extends Resource {
        public ResourceGuardResourceInner()
        public String etag()
        public static ResourceGuardResourceInner fromJson(JsonReader jsonReader) throws IOException
        @Override public String id()
        @Override public String name()
        public ResourceGuard properties()
        public SystemData systemData()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        @Override public String type()
        public ResourceGuardResourceInner withEtag(String etag)
        @Override public ResourceGuardResourceInner withLocation(String location)
        public ResourceGuardResourceInner withProperties(ResourceGuard properties)
        @Override public ResourceGuardResourceInner withTags(Map<String, String> tags)
    }
    @Immutable
    public final class UnlockDeleteResponseInner implements JsonSerializable<UnlockDeleteResponseInner> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        public String unlockDeleteExpiryTime()
    }
}
package com.azure.resourcemanager.dataprotection.models {
    public final class AKSVolumeTypes extends ExpandableStringEnum<AKSVolumeTypes> {
        public static final AKSVolumeTypes AZURE_DISK = fromString("AzureDisk");
        public static final AKSVolumeTypes AZURE_FILE_SHARE_SMB = fromString("AzureFileShareSMB");
        @Deprecated public AKSVolumeTypes()
        public static AKSVolumeTypes fromString(String name)
        public static Collection<AKSVolumeTypes> values()
    }
    @Fluent
    public final class AbsoluteDeleteOption extends DeleteOption {
        public AbsoluteDeleteOption()
        public static AbsoluteDeleteOption fromJson(JsonReader jsonReader) throws IOException
        @Override public String objectType()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        @Override public AbsoluteDeleteOption withDuration(String duration)
    }
    public final class AbsoluteMarker extends ExpandableStringEnum<AbsoluteMarker> {
        public static final AbsoluteMarker ALL_BACKUP = fromString("AllBackup");
        public static final AbsoluteMarker FIRST_OF_DAY = fromString("FirstOfDay");
        public static final AbsoluteMarker FIRST_OF_MONTH = fromString("FirstOfMonth");
        public static final AbsoluteMarker FIRST_OF_WEEK = fromString("FirstOfWeek");
        public static final AbsoluteMarker FIRST_OF_YEAR = fromString("FirstOfYear");
        @Deprecated public AbsoluteMarker()
        public static AbsoluteMarker fromString(String name)
        public static Collection<AbsoluteMarker> values()
    }
    public final class ActionType extends ExpandableStringEnum<ActionType> {
        public static final ActionType INTERNAL = fromString("Internal");
        @Deprecated public ActionType()
        public static ActionType fromString(String name)
        public static Collection<ActionType> values()
    }
    @Fluent
    public final class AdHocBackupRuleOptions implements JsonSerializable<AdHocBackupRuleOptions> {
        public AdHocBackupRuleOptions()
        public String ruleName()
        public AdhocBackupTriggerOption triggerOption()
        public AdHocBackupRuleOptions withRuleName(String ruleName)
        public AdHocBackupRuleOptions withTriggerOption(AdhocBackupTriggerOption triggerOption)
    }
    @Fluent
    public final class AdhocBackupTriggerOption implements JsonSerializable<AdhocBackupTriggerOption> {
        public AdhocBackupTriggerOption()
        public String retentionTagOverride()
        public AdhocBackupTriggerOption withRetentionTagOverride(String retentionTagOverride)
    }
    @Fluent
    public final class AdhocBasedTaggingCriteria implements JsonSerializable<AdhocBasedTaggingCriteria> {
        public AdhocBasedTaggingCriteria()
        public RetentionTag tagInfo()
        public AdhocBasedTaggingCriteria withTagInfo(RetentionTag tagInfo)
    }
    @Fluent
    public final class AdhocBasedTriggerContext extends TriggerContext {
        public AdhocBasedTriggerContext()
        public static AdhocBasedTriggerContext fromJson(JsonReader jsonReader) throws IOException
        @Override public String objectType()
        public AdhocBasedTaggingCriteria taggingCriteria()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        public AdhocBasedTriggerContext withTaggingCriteria(AdhocBasedTaggingCriteria taggingCriteria)
    }
    @Fluent
    public final class AdlsBlobBackupDatasourceParameters extends BlobBackupDatasourceParameters {
        public AdlsBlobBackupDatasourceParameters()
        public static AdlsBlobBackupDatasourceParameters fromJson(JsonReader jsonReader) throws IOException
        @Override public String objectType()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        @Override public AdlsBlobBackupDatasourceParameters withContainersList(List<String> containersList)
    }
    @Fluent
    public final class AdlsBlobBackupDatasourceParametersForAutoProtection extends BackupDatasourceParameters {
        public AdlsBlobBackupDatasourceParametersForAutoProtection()
        public BlobBackupRuleBasedAutoProtectionSettings autoProtectionSettings()
        public static AdlsBlobBackupDatasourceParametersForAutoProtection fromJson(JsonReader jsonReader) throws IOException
        @Override public String objectType()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        public AdlsBlobBackupDatasourceParametersForAutoProtection withAutoProtectionSettings(BlobBackupRuleBasedAutoProtectionSettings autoProtectionSettings)
    }
    public final class AlertsState extends ExpandableStringEnum<AlertsState> {
        public static final AlertsState ENABLED = fromString("Enabled");
        public static final AlertsState DISABLED = fromString("Disabled");
        @Deprecated public AlertsState()
        public static AlertsState fromString(String name)
        public static Collection<AlertsState> values()
    }
    @Immutable
    public class AuthCredentials implements JsonSerializable<AuthCredentials> {
        public AuthCredentials()
        public String objectType()
    }
    @Immutable
    public final class AzureBackupDiscreteRecoveryPoint extends AzureBackupRecoveryPoint {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        public OffsetDateTime expiryTime()
        public String friendlyName()
        public static AzureBackupDiscreteRecoveryPoint fromJson(JsonReader jsonReader) throws IOException
        public RecoveryPointImmutabilityProperties immutabilityProperties()
        @Override public String objectType()
        public String policyName()
        public String policyVersion()
        public List<RecoveryPointDataStoreDetails> recoveryPointDataStoresDetails()
        public String recoveryPointId()
        public RecoveryPointCompletionState recoveryPointState()
        public OffsetDateTime recoveryPointTime()
        public String recoveryPointType()
        public String retentionTagName()
        public String retentionTagVersion()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
    }
    @Fluent
    public final class AzureBackupFindRestorableTimeRangesRequest implements JsonSerializable<AzureBackupFindRestorableTimeRangesRequest> {
        public AzureBackupFindRestorableTimeRangesRequest()
        public String endTime()
        public RestoreSourceDataStoreType sourceDataStoreType()
        public String startTime()
        public AzureBackupFindRestorableTimeRangesRequest withEndTime(String endTime)
        public AzureBackupFindRestorableTimeRangesRequest withSourceDataStoreType(RestoreSourceDataStoreType sourceDataStoreType)
        public AzureBackupFindRestorableTimeRangesRequest withStartTime(String startTime)
    }
    @Immutable
    public final class AzureBackupFindRestorableTimeRangesResponse implements JsonSerializable<AzureBackupFindRestorableTimeRangesResponse> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        public String objectType()
        public List<RestorableTimeRange> restorableTimeRanges()
    }
    public interface AzureBackupFindRestorableTimeRangesResponseResource {
        String id()
        AzureBackupFindRestorableTimeRangesResponseResourceInner innerModel()
        String name()
        AzureBackupFindRestorableTimeRangesResponse properties()
        SystemData systemData()
        String type()
    }
    @Immutable
    public final class AzureBackupJob implements JsonSerializable<AzureBackupJob> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        public String activityId()
        public String backupInstanceFriendlyName()
        public String backupInstanceId()
        public String dataSourceId()
        public String dataSourceLocation()
        public String dataSourceName()
        public String dataSourceSetName()
        public String dataSourceType()
        public String destinationDataStoreName()
        public String duration()
        public OffsetDateTime endTime()
        public List<UserFacingError> errorDetails()
        public String etag()
        public JobExtendedInfo extendedInfo()
        public String operation()
        public String operationCategory()
        public String policyId()
        public String policyName()
        public boolean progressEnabled()
        public String progressUrl()
        public String rehydrationPriority()
        public String restoreType()
        public String sourceDataStoreName()
        public String sourceResourceGroup()
        public String sourceSubscriptionId()
        public OffsetDateTime startTime()
        public String status()
        public String subscriptionId()
        public List<String> supportedActions()
        public boolean isUserTriggered()
        public String vaultName()
    }
    public interface AzureBackupJobResource {
        String id()
        AzureBackupJobResourceInner innerModel()
        String name()
        AzureBackupJob properties()
        SystemData systemData()
        String type()
    }
    @Fluent
    public final class AzureBackupParams extends BackupParameters {
        public AzureBackupParams()
        public String backupType()
        public static AzureBackupParams fromJson(JsonReader jsonReader) throws IOException
        @Override public String objectType()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        public AzureBackupParams withBackupType(String backupType)
    }
    @Immutable
    public class AzureBackupRecoveryPoint implements JsonSerializable<AzureBackupRecoveryPoint> {
        protected AzureBackupRecoveryPoint()
        public String objectType()
    }
    @Fluent
    public class AzureBackupRecoveryPointBasedRestoreRequest extends AzureBackupRestoreRequest {
        public AzureBackupRecoveryPointBasedRestoreRequest()
        public static AzureBackupRecoveryPointBasedRestoreRequest fromJson(JsonReader jsonReader) throws IOException
        @Override public String objectType()
        public String recoveryPointId()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        @Override public AzureBackupRecoveryPointBasedRestoreRequest withIdentityDetails(IdentityDetails identityDetails)
        public AzureBackupRecoveryPointBasedRestoreRequest withRecoveryPointId(String recoveryPointId)
        @Override public AzureBackupRecoveryPointBasedRestoreRequest withResourceGuardOperationRequests(List<String> resourceGuardOperationRequests)
        @Override public AzureBackupRecoveryPointBasedRestoreRequest withRestoreTargetInfo(RestoreTargetInfoBase restoreTargetInfo)
        @Override public AzureBackupRecoveryPointBasedRestoreRequest withSourceDataStoreType(SourceDataStoreType sourceDataStoreType)
        @Override public AzureBackupRecoveryPointBasedRestoreRequest withSourceResourceId(String sourceResourceId)
    }
    public interface AzureBackupRecoveryPointResource {
        String id()
        AzureBackupRecoveryPointResourceInner innerModel()
        String name()
        AzureBackupRecoveryPoint properties()
        SystemData systemData()
        String type()
    }
    @Fluent
    public final class AzureBackupRecoveryTimeBasedRestoreRequest extends AzureBackupRestoreRequest {
        public AzureBackupRecoveryTimeBasedRestoreRequest()
        public static AzureBackupRecoveryTimeBasedRestoreRequest fromJson(JsonReader jsonReader) throws IOException
        @Override public String objectType()
        public String recoveryPointTime()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        @Override public AzureBackupRecoveryTimeBasedRestoreRequest withIdentityDetails(IdentityDetails identityDetails)
        public AzureBackupRecoveryTimeBasedRestoreRequest withRecoveryPointTime(String recoveryPointTime)
        @Override public AzureBackupRecoveryTimeBasedRestoreRequest withResourceGuardOperationRequests(List<String> resourceGuardOperationRequests)
        @Override public AzureBackupRecoveryTimeBasedRestoreRequest withRestoreTargetInfo(RestoreTargetInfoBase restoreTargetInfo)
        @Override public AzureBackupRecoveryTimeBasedRestoreRequest withSourceDataStoreType(SourceDataStoreType sourceDataStoreType)
        @Override public AzureBackupRecoveryTimeBasedRestoreRequest withSourceResourceId(String sourceResourceId)
    }
    @Fluent
    public final class AzureBackupRehydrationRequest implements JsonSerializable<AzureBackupRehydrationRequest> {
        public AzureBackupRehydrationRequest()
        public String recoveryPointId()
        public RehydrationPriority rehydrationPriority()
        public String rehydrationRetentionDuration()
        public AzureBackupRehydrationRequest withRecoveryPointId(String recoveryPointId)
        public AzureBackupRehydrationRequest withRehydrationPriority(RehydrationPriority rehydrationPriority)
        public AzureBackupRehydrationRequest withRehydrationRetentionDuration(String rehydrationRetentionDuration)
    }
    @Fluent
    public class AzureBackupRestoreRequest implements JsonSerializable<AzureBackupRestoreRequest> {
        public AzureBackupRestoreRequest()
        public IdentityDetails identityDetails()
        public String objectType()
        public List<String> resourceGuardOperationRequests()
        public RestoreTargetInfoBase restoreTargetInfo()
        public SourceDataStoreType sourceDataStoreType()
        public String sourceResourceId()
        public AzureBackupRestoreRequest withIdentityDetails(IdentityDetails identityDetails)
        public AzureBackupRestoreRequest withResourceGuardOperationRequests(List<String> resourceGuardOperationRequests)
        public AzureBackupRestoreRequest withRestoreTargetInfo(RestoreTargetInfoBase restoreTargetInfo)
        public AzureBackupRestoreRequest withSourceDataStoreType(SourceDataStoreType sourceDataStoreType)
        public AzureBackupRestoreRequest withSourceResourceId(String sourceResourceId)
    }
    @Fluent
    public final class AzureBackupRestoreWithRehydrationRequest extends AzureBackupRecoveryPointBasedRestoreRequest {
        public AzureBackupRestoreWithRehydrationRequest()
        public static AzureBackupRestoreWithRehydrationRequest fromJson(JsonReader jsonReader) throws IOException
        @Override public String objectType()
        public RehydrationPriority rehydrationPriority()
        public String rehydrationRetentionDuration()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        @Override public AzureBackupRestoreWithRehydrationRequest withIdentityDetails(IdentityDetails identityDetails)
        @Override public AzureBackupRestoreWithRehydrationRequest withRecoveryPointId(String recoveryPointId)
        public AzureBackupRestoreWithRehydrationRequest withRehydrationPriority(RehydrationPriority rehydrationPriority)
        public AzureBackupRestoreWithRehydrationRequest withRehydrationRetentionDuration(String rehydrationRetentionDuration)
        @Override public AzureBackupRestoreWithRehydrationRequest withResourceGuardOperationRequests(List<String> resourceGuardOperationRequests)
        @Override public AzureBackupRestoreWithRehydrationRequest withRestoreTargetInfo(RestoreTargetInfoBase restoreTargetInfo)
        @Override public AzureBackupRestoreWithRehydrationRequest withSourceDataStoreType(SourceDataStoreType sourceDataStoreType)
        @Override public AzureBackupRestoreWithRehydrationRequest withSourceResourceId(String sourceResourceId)
    }
    @Fluent
    public final class AzureBackupRule extends BasePolicyRule {
        public AzureBackupRule()
        public BackupParameters backupParameters()
        public DataStoreInfoBase dataStore()
        public static AzureBackupRule fromJson(JsonReader jsonReader) throws IOException
        @Override public String objectType()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        public TriggerContext trigger()
        public AzureBackupRule withBackupParameters(BackupParameters backupParameters)
        public AzureBackupRule withDataStore(DataStoreInfoBase dataStore)
        @Override public AzureBackupRule withName(String name)
        public AzureBackupRule withTrigger(TriggerContext trigger)
    }
    @Fluent
    public final class AzureMonitorAlertSettings implements JsonSerializable<AzureMonitorAlertSettings> {
        public AzureMonitorAlertSettings()
        public AlertsState alertsForAllJobFailures()
        public AzureMonitorAlertSettings withAlertsForAllJobFailures(AlertsState alertsForAllJobFailures)
    }
    @Fluent
    public final class AzureOperationalStoreParameters extends DataStoreParameters {
        public AzureOperationalStoreParameters()
        public static AzureOperationalStoreParameters fromJson(JsonReader jsonReader) throws IOException
        @Override public String objectType()
        public String resourceGroupId()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        @Override public AzureOperationalStoreParameters withDataStoreType(DataStoreTypes dataStoreType)
        public AzureOperationalStoreParameters withResourceGroupId(String resourceGroupId)
    }
    @Fluent
    public final class AzureRetentionRule extends BasePolicyRule {
        public AzureRetentionRule()
        public Boolean isDefault()
        public static AzureRetentionRule fromJson(JsonReader jsonReader) throws IOException
        public List<SourceLifeCycle> lifecycles()
        @Override public String objectType()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        public AzureRetentionRule withIsDefault(Boolean isDefault)
        public AzureRetentionRule withLifecycles(List<SourceLifeCycle> lifecycles)
        @Override public AzureRetentionRule withName(String name)
    }
    @Immutable
    public class BackupCriteria implements JsonSerializable<BackupCriteria> {
        public BackupCriteria()
        public String objectType()
    }
    @Immutable
    public class BackupDatasourceParameters implements JsonSerializable<BackupDatasourceParameters> {
        public BackupDatasourceParameters()
        public String objectType()
    }
    @Fluent
    public class BackupInstance implements JsonSerializable<BackupInstance> {
        public BackupInstance()
        public CurrentProtectionState currentProtectionState()
        public AuthCredentials datasourceAuthCredentials()
        public Datasource dataSourceInfo()
        public DatasourceSet dataSourceSetInfo()
        public String friendlyName()
        public IdentityDetails identityDetails()
        public String objectType()
        public PolicyInfo policyInfo()
        public UserFacingError protectionErrorDetails()
        public ProtectionStatusDetails protectionStatus()
        public String provisioningState()
        public List<String> resourceGuardOperationRequests()
        public ValidationType validationType()
        public BackupInstance withDatasourceAuthCredentials(AuthCredentials datasourceAuthCredentials)
        public BackupInstance withDataSourceInfo(Datasource dataSourceInfo)
        public BackupInstance withDataSourceSetInfo(DatasourceSet dataSourceSetInfo)
        public BackupInstance withFriendlyName(String friendlyName)
        public BackupInstance withIdentityDetails(IdentityDetails identityDetails)
        public BackupInstance withObjectType(String objectType)
        public BackupInstance withPolicyInfo(PolicyInfo policyInfo)
        public BackupInstance withResourceGuardOperationRequests(List<String> resourceGuardOperationRequests)
        public BackupInstance withValidationType(ValidationType validationType)
    }
    public interface BackupInstanceResource {
        OperationJobExtendedInfo adhocBackup(TriggerBackupRequest parameters)
        OperationJobExtendedInfo adhocBackup(TriggerBackupRequest parameters, Context context)
        String id()
        BackupInstanceResourceInner innerModel()
        String name()
        BackupInstance properties()
        BackupInstanceResource refresh()
        BackupInstanceResource refresh(Context context)
        String resourceGroupName()
        void resumeBackups()
        void resumeBackups(Context context)
        void resumeProtection()
        void resumeProtection(Context context)
        void stopProtection()
        void stopProtection(StopProtectionRequest parameters, Context context)
        void suspendBackups()
        void suspendBackups(SuspendBackupRequest parameters, Context context)
        void syncBackupInstance(SyncBackupInstanceRequest parameters)
        void syncBackupInstance(SyncBackupInstanceRequest parameters, Context context)
        SystemData systemData()
        Map<String, String> tags()
        void triggerRehydrate(AzureBackupRehydrationRequest parameters)
        void triggerRehydrate(AzureBackupRehydrationRequest parameters, Context context)
        OperationJobExtendedInfo triggerRestore(AzureBackupRestoreRequest parameters)
        OperationJobExtendedInfo triggerRestore(AzureBackupRestoreRequest parameters, Context context)
        String type()
        BackupInstanceResource.Update update()
        void validateForModifyBackup(ValidateForModifyBackupRequest parameters)
        void validateForModifyBackup(ValidateForModifyBackupRequest parameters, Context context)
        OperationJobExtendedInfo validateForRestore(ValidateRestoreRequestObject parameters)
        OperationJobExtendedInfo validateForRestore(ValidateRestoreRequestObject parameters, Context context)
        interface Definition extends DefinitionStages.Blank , DefinitionStages.WithParentResource , DefinitionStages.WithCreate {
            // This interface does not declare any API.
        }
        interface DefinitionStages {
            interface Blank extends WithParentResource {
                // This interface does not declare any API.
            }
            interface WithParentResource {
                WithCreate withExistingBackupVault(String resourceGroupName, String vaultName)
            }
            interface WithCreate extends DefinitionStages.WithTags , DefinitionStages.WithProperties {
                BackupInstanceResource create()
                BackupInstanceResource create(Context context)
            }
            interface WithTags {
                WithCreate withTags(Map<String, String> tags)
            }
            interface WithProperties {
                WithCreate withProperties(BackupInstance properties)
            }
        }
        interface Update extends UpdateStages.WithTags , UpdateStages.WithProperties {
            BackupInstanceResource apply()
            BackupInstanceResource apply(Context context)
        }
        interface UpdateStages {
            interface WithTags {
                Update withTags(Map<String, String> tags)
            }
            interface WithProperties {
                Update withProperties(BackupInstance properties)
            }
        }
    }
    public interface BackupInstances {
        BackupInstanceResource get(String resourceGroupName, String vaultName, String backupInstanceName)
        OperationJobExtendedInfo adhocBackup(String resourceGroupName, String vaultName, String backupInstanceName, TriggerBackupRequest parameters)
        OperationJobExtendedInfo adhocBackup(String resourceGroupName, String vaultName, String backupInstanceName, TriggerBackupRequest parameters, Context context)
        BackupInstanceResource getBackupInstanceOperationResult(String resourceGroupName, String vaultName, String backupInstanceName, String operationId)
        Response<BackupInstanceResource> getBackupInstanceOperationResultWithResponse(String resourceGroupName, String vaultName, String backupInstanceName, String operationId, Context context)
        BackupInstanceResource getById(String id)
        Response<BackupInstanceResource> getByIdWithResponse(String id, Context context)
        BackupInstanceResource.DefinitionStages.Blank define(String name)
        void delete(String resourceGroupName, String vaultName, String backupInstanceName)
        void delete(String resourceGroupName, String vaultName, String backupInstanceName, Context context)
        void deleteById(String id)
        void deleteByIdWithResponse(String id, Context context)
        PagedIterable<BackupInstanceResource> list(String resourceGroupName, String vaultName)
        PagedIterable<BackupInstanceResource> list(String resourceGroupName, String vaultName, Context context)
        void resumeBackups(String resourceGroupName, String vaultName, String backupInstanceName)
        void resumeBackups(String resourceGroupName, String vaultName, String backupInstanceName, Context context)
        void resumeProtection(String resourceGroupName, String vaultName, String backupInstanceName)
        void resumeProtection(String resourceGroupName, String vaultName, String backupInstanceName, Context context)
        void stopProtection(String resourceGroupName, String vaultName, String backupInstanceName)
        void stopProtection(String resourceGroupName, String vaultName, String backupInstanceName, StopProtectionRequest parameters, Context context)
        void suspendBackups(String resourceGroupName, String vaultName, String backupInstanceName)
        void suspendBackups(String resourceGroupName, String vaultName, String backupInstanceName, SuspendBackupRequest parameters, Context context)
        void syncBackupInstance(String resourceGroupName, String vaultName, String backupInstanceName, SyncBackupInstanceRequest parameters)
        void syncBackupInstance(String resourceGroupName, String vaultName, String backupInstanceName, SyncBackupInstanceRequest parameters, Context context)
        OperationJobExtendedInfo triggerCrossRegionRestore(String resourceGroupName, String location, CrossRegionRestoreRequestObject parameters)
        OperationJobExtendedInfo triggerCrossRegionRestore(String resourceGroupName, String location, CrossRegionRestoreRequestObject parameters, Context context)
        void triggerRehydrate(String resourceGroupName, String vaultName, String backupInstanceName, AzureBackupRehydrationRequest parameters)
        void triggerRehydrate(String resourceGroupName, String vaultName, String backupInstanceName, AzureBackupRehydrationRequest parameters, Context context)
        OperationJobExtendedInfo triggerRestore(String resourceGroupName, String vaultName, String backupInstanceName, AzureBackupRestoreRequest parameters)
        OperationJobExtendedInfo triggerRestore(String resourceGroupName, String vaultName, String backupInstanceName, AzureBackupRestoreRequest parameters, Context context)
        OperationJobExtendedInfo validateCrossRegionRestore(String resourceGroupName, String location, ValidateCrossRegionRestoreRequestObject parameters)
        OperationJobExtendedInfo validateCrossRegionRestore(String resourceGroupName, String location, ValidateCrossRegionRestoreRequestObject parameters, Context context)
        OperationJobExtendedInfo validateForBackup(String resourceGroupName, String vaultName, ValidateForBackupRequest parameters)
        OperationJobExtendedInfo validateForBackup(String resourceGroupName, String vaultName, ValidateForBackupRequest parameters, Context context)
        void validateForModifyBackup(String resourceGroupName, String vaultName, String backupInstanceName, ValidateForModifyBackupRequest parameters)
        void validateForModifyBackup(String resourceGroupName, String vaultName, String backupInstanceName, ValidateForModifyBackupRequest parameters, Context context)
        OperationJobExtendedInfo validateForRestore(String resourceGroupName, String vaultName, String backupInstanceName, ValidateRestoreRequestObject parameters)
        OperationJobExtendedInfo validateForRestore(String resourceGroupName, String vaultName, String backupInstanceName, ValidateRestoreRequestObject parameters, Context context)
        Response<BackupInstanceResource> getWithResponse(String resourceGroupName, String vaultName, String backupInstanceName, Context context)
    }
    public interface BackupInstancesExtensionRoutings {
        PagedIterable<BackupInstanceResource> list(String resourceId)
        PagedIterable<BackupInstanceResource> list(String resourceId, Context context)
    }
    @Immutable
    public class BackupParameters implements JsonSerializable<BackupParameters> {
        public BackupParameters()
        public String objectType()
    }
    public interface BackupPolicies {
        BaseBackupPolicyResource get(String resourceGroupName, String vaultName, String backupPolicyName)
        BaseBackupPolicyResource getById(String id)
        Response<BaseBackupPolicyResource> getByIdWithResponse(String id, Context context)
        BaseBackupPolicyResource.DefinitionStages.Blank define(String name)
        void delete(String resourceGroupName, String vaultName, String backupPolicyName)
        void deleteById(String id)
        Response<Void> deleteByIdWithResponse(String id, Context context)
        Response<Void> deleteWithResponse(String resourceGroupName, String vaultName, String backupPolicyName, Context context)
        PagedIterable<BaseBackupPolicyResource> list(String resourceGroupName, String vaultName)
        PagedIterable<BaseBackupPolicyResource> list(String resourceGroupName, String vaultName, Context context)
        Response<BaseBackupPolicyResource> getWithResponse(String resourceGroupName, String vaultName, String backupPolicyName, Context context)
    }
    @Fluent
    public final class BackupPolicy extends BaseBackupPolicy {
        public BackupPolicy()
        public static BackupPolicy fromJson(JsonReader jsonReader) throws IOException
        @Override public String objectType()
        public List<BasePolicyRule> policyRules()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        @Override public BackupPolicy withDatasourceTypes(List<String> datasourceTypes)
        public BackupPolicy withPolicyRules(List<BasePolicyRule> policyRules)
    }
    @Fluent
    public final class BackupSchedule implements JsonSerializable<BackupSchedule> {
        public BackupSchedule()
        public List<String> repeatingTimeIntervals()
        public String timeZone()
        public BackupSchedule withRepeatingTimeIntervals(List<String> repeatingTimeIntervals)
        public BackupSchedule withTimeZone(String timeZone)
    }
    public final class BackupSolutionType extends ExpandableStringEnum<BackupSolutionType> {
        public static final BackupSolutionType LOGICAL_BACKUP = fromString("LogicalBackup");
        public static final BackupSolutionType PHYSICAL_BACKUP = fromString("PhysicalBackup");
        @Deprecated public BackupSolutionType()
        public static BackupSolutionType fromString(String name)
        public static Collection<BackupSolutionType> values()
    }
    @Fluent
    public final class BackupVault implements JsonSerializable<BackupVault> {
        public BackupVault()
        public BcdrSecurityLevel bcdrSecurityLevel()
        public CostManagementSettings costManagementSettings()
        public FeatureSettings featureSettings()
        public MonitoringSettings monitoringSettings()
        public ProvisioningState provisioningState()
        public List<String> replicatedRegions()
        public List<String> resourceGuardOperationRequests()
        public ResourceMoveDetails resourceMoveDetails()
        public ResourceMoveState resourceMoveState()
        public SecureScoreLevel secureScore()
        public SecuritySettings securitySettings()
        public List<StorageSetting> storageSettings()
        public Boolean isVaultProtectedByResourceGuard()
        public BackupVault withCostManagementSettings(CostManagementSettings costManagementSettings)
        public BackupVault withFeatureSettings(FeatureSettings featureSettings)
        public BackupVault withMonitoringSettings(MonitoringSettings monitoringSettings)
        public BackupVault withReplicatedRegions(List<String> replicatedRegions)
        public BackupVault withResourceGuardOperationRequests(List<String> resourceGuardOperationRequests)
        public BackupVault withSecuritySettings(SecuritySettings securitySettings)
        public BackupVault withStorageSettings(List<StorageSetting> storageSettings)
    }
    public interface BackupVaultOperationResults {
        BackupVaultResource get(String resourceGroupName, String vaultName, String operationId)
        Response<BackupVaultResource> getWithResponse(String resourceGroupName, String vaultName, String operationId, Context context)
    }
    @Immutable
    public final class BackupVaultOperationResultsGetHeaders {
        public BackupVaultOperationResultsGetHeaders(HttpHeaders rawHeaders)
        public String azureAsyncOperation()
        public String location()
        public Integer retryAfter()
    }
    public final class BackupVaultOperationResultsGetResponse extends ResponseBase<BackupVaultOperationResultsGetHeaders, BackupVaultResourceInner> {
        public BackupVaultOperationResultsGetResponse(HttpRequest request, int statusCode, HttpHeaders rawHeaders, BackupVaultResourceInner value, BackupVaultOperationResultsGetHeaders headers)
        @Override public BackupVaultResourceInner getValue()
    }
    public interface BackupVaultResource {
        String etag()
        String id()
        DppIdentityDetails identity()
        BackupVaultResourceInner innerModel()
        String location()
        String name()
        BackupVault properties()
        BackupVaultResource refresh()
        BackupVaultResource refresh(Context context)
        Region region()
        String regionName()
        String resourceGroupName()
        SystemData systemData()
        Map<String, String> tags()
        String type()
        BackupVaultResource.Update update()
        interface Definition extends DefinitionStages.Blank , DefinitionStages.WithLocation , DefinitionStages.WithResourceGroup , DefinitionStages.WithProperties , DefinitionStages.WithCreate {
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
                WithProperties withExistingResourceGroup(String resourceGroupName)
            }
            interface WithProperties {
                WithCreate withProperties(BackupVault properties)
            }
            interface WithCreate extends DefinitionStages.WithTags , DefinitionStages.WithIdentity , DefinitionStages.WithEtag , DefinitionStages.WithXMsDeletedVaultId {
                BackupVaultResource create()
                BackupVaultResource create(Context context)
            }
            interface WithTags {
                WithCreate withTags(Map<String, String> tags)
            }
            interface WithIdentity {
                WithCreate withIdentity(DppIdentityDetails identity)
            }
            interface WithEtag {
                WithCreate withEtag(String etag)
            }
            interface WithXMsDeletedVaultId {
                WithCreate withXMsDeletedVaultId(String xMsDeletedVaultId)
            }
        }
        interface Update extends UpdateStages.WithTags , UpdateStages.WithIdentity , UpdateStages.WithProperties {
            BackupVaultResource apply()
            BackupVaultResource apply(Context context)
        }
        interface UpdateStages {
            interface WithTags {
                Update withTags(Map<String, String> tags)
            }
            interface WithIdentity {
                Update withIdentity(DppIdentityDetails identity)
            }
            interface WithProperties {
                Update withProperties(PatchBackupVaultInput properties)
            }
        }
    }
    public interface BackupVaults {
        BackupVaultResource getById(String id)
        Response<BackupVaultResource> getByIdWithResponse(String id, Context context)
        BackupVaultResource getByResourceGroup(String resourceGroupName, String vaultName)
        Response<BackupVaultResource> getByResourceGroupWithResponse(String resourceGroupName, String vaultName, Context context)
        CheckNameAvailabilityResult checkNameAvailability(String resourceGroupName, String location, CheckNameAvailabilityRequest parameters)
        Response<CheckNameAvailabilityResult> checkNameAvailabilityWithResponse(String resourceGroupName, String location, CheckNameAvailabilityRequest parameters, Context context)
        BackupVaultResource.DefinitionStages.Blank define(String name)
        void delete(String resourceGroupName, String vaultName, Context context)
        void deleteById(String id)
        void deleteByIdWithResponse(String id, Context context)
        void deleteByResourceGroup(String resourceGroupName, String vaultName)
        PagedIterable<BackupVaultResource> list()
        PagedIterable<BackupVaultResource> list(Context context)
        PagedIterable<BackupVaultResource> listByResourceGroup(String resourceGroupName)
        PagedIterable<BackupVaultResource> listByResourceGroup(String resourceGroupName, Context context)
    }
    @Fluent
    public class BaseBackupPolicy implements JsonSerializable<BaseBackupPolicy> {
        public BaseBackupPolicy()
        public List<String> datasourceTypes()
        public String objectType()
        public BaseBackupPolicy withDatasourceTypes(List<String> datasourceTypes)
    }
    public interface BaseBackupPolicyResource {
        String id()
        BaseBackupPolicyResourceInner innerModel()
        String name()
        BaseBackupPolicy properties()
        BaseBackupPolicyResource refresh()
        BaseBackupPolicyResource refresh(Context context)
        String resourceGroupName()
        SystemData systemData()
        String type()
        BaseBackupPolicyResource.Update update()
        interface Definition extends DefinitionStages.Blank , DefinitionStages.WithParentResource , DefinitionStages.WithCreate {
            // This interface does not declare any API.
        }
        interface DefinitionStages {
            interface Blank extends WithParentResource {
                // This interface does not declare any API.
            }
            interface WithParentResource {
                WithCreate withExistingBackupVault(String resourceGroupName, String vaultName)
            }
            interface WithCreate extends DefinitionStages.WithProperties {
                BaseBackupPolicyResource create()
                BaseBackupPolicyResource create(Context context)
            }
            interface WithProperties {
                WithCreate withProperties(BaseBackupPolicy properties)
            }
        }
        interface Update extends UpdateStages.WithProperties {
            BaseBackupPolicyResource apply()
            BaseBackupPolicyResource apply(Context context)
        }
        interface UpdateStages {
            interface WithProperties {
                Update withProperties(BaseBackupPolicy properties)
            }
        }
    }
    @Fluent
    public class BasePolicyRule implements JsonSerializable<BasePolicyRule> {
        public BasePolicyRule()
        public String name()
        public String objectType()
        public BasePolicyRule withName(String name)
    }
    @Immutable
    public class BaseResourceProperties implements JsonSerializable<BaseResourceProperties> {
        public BaseResourceProperties()
        public ResourcePropertiesObjectType objectType()
    }
    public final class BcdrSecurityLevel extends ExpandableStringEnum<BcdrSecurityLevel> {
        public static final BcdrSecurityLevel POOR = fromString("Poor");
        public static final BcdrSecurityLevel FAIR = fromString("Fair");
        public static final BcdrSecurityLevel GOOD = fromString("Good");
        public static final BcdrSecurityLevel EXCELLENT = fromString("Excellent");
        public static final BcdrSecurityLevel NOT_SUPPORTED = fromString("NotSupported");
        @Deprecated public BcdrSecurityLevel()
        public static BcdrSecurityLevel fromString(String name)
        public static Collection<BcdrSecurityLevel> values()
    }
    @Fluent
    public final class BlobBackupAutoProtectionRule implements JsonSerializable<BlobBackupAutoProtectionRule> {
        public BlobBackupAutoProtectionRule()
        public BlobBackupRuleMode mode()
        public String objectType()
        public String pattern()
        public BlobBackupPatternType type()
        public BlobBackupAutoProtectionRule withMode(BlobBackupRuleMode mode)
        public BlobBackupAutoProtectionRule withObjectType(String objectType)
        public BlobBackupAutoProtectionRule withPattern(String pattern)
        public BlobBackupAutoProtectionRule withType(BlobBackupPatternType type)
    }
    @Fluent
    public class BlobBackupAutoProtectionSettings implements JsonSerializable<BlobBackupAutoProtectionSettings> {
        public BlobBackupAutoProtectionSettings()
        public boolean enabled()
        public String objectType()
        public BlobBackupAutoProtectionSettings withEnabled(boolean enabled)
    }
    @Fluent
    public class BlobBackupDatasourceParameters extends BackupDatasourceParameters {
        public BlobBackupDatasourceParameters()
        public List<String> containersList()
        public static BlobBackupDatasourceParameters fromJson(JsonReader jsonReader) throws IOException
        @Override public String objectType()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        public BlobBackupDatasourceParameters withContainersList(List<String> containersList)
    }
    @Fluent
    public final class BlobBackupDatasourceParametersForAutoProtection extends BackupDatasourceParameters {
        public BlobBackupDatasourceParametersForAutoProtection()
        public BlobBackupRuleBasedAutoProtectionSettings autoProtectionSettings()
        public static BlobBackupDatasourceParametersForAutoProtection fromJson(JsonReader jsonReader) throws IOException
        @Override public String objectType()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        public BlobBackupDatasourceParametersForAutoProtection withAutoProtectionSettings(BlobBackupRuleBasedAutoProtectionSettings autoProtectionSettings)
    }
    public final class BlobBackupPatternType extends ExpandableStringEnum<BlobBackupPatternType> {
        public static final BlobBackupPatternType PREFIX = fromString("Prefix");
        @Deprecated public BlobBackupPatternType()
        public static BlobBackupPatternType fromString(String name)
        public static Collection<BlobBackupPatternType> values()
    }
    @Fluent
    public final class BlobBackupRuleBasedAutoProtectionSettings extends BlobBackupAutoProtectionSettings {
        public BlobBackupRuleBasedAutoProtectionSettings()
        public static BlobBackupRuleBasedAutoProtectionSettings fromJson(JsonReader jsonReader) throws IOException
        @Override public String objectType()
        public List<BlobBackupAutoProtectionRule> rules()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        @Override public BlobBackupRuleBasedAutoProtectionSettings withEnabled(boolean enabled)
        public BlobBackupRuleBasedAutoProtectionSettings withRules(List<BlobBackupAutoProtectionRule> rules)
    }
    public final class BlobBackupRuleMode extends ExpandableStringEnum<BlobBackupRuleMode> {
        public static final BlobBackupRuleMode EXCLUDE = fromString("Exclude");
        @Deprecated public BlobBackupRuleMode()
        public static BlobBackupRuleMode fromString(String name)
        public static Collection<BlobBackupRuleMode> values()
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
        String reason()
    }
    @Fluent
    public final class CmkKekIdentity implements JsonSerializable<CmkKekIdentity> {
        public CmkKekIdentity()
        public String identityId()
        public IdentityType identityType()
        public CmkKekIdentity withIdentityId(String identityId)
        public CmkKekIdentity withIdentityType(IdentityType identityType)
    }
    @Fluent
    public final class CmkKeyVaultProperties implements JsonSerializable<CmkKeyVaultProperties> {
        public CmkKeyVaultProperties()
        public String keyUri()
        public CmkKeyVaultProperties withKeyUri(String keyUri)
    }
    @Immutable
    public final class CopyOnExpiryOption extends CopyOption {
        public CopyOnExpiryOption()
        public static CopyOnExpiryOption fromJson(JsonReader jsonReader) throws IOException
        @Override public String objectType()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
    }
    @Immutable
    public class CopyOption implements JsonSerializable<CopyOption> {
        public CopyOption()
        public String objectType()
    }
    @Fluent
    public final class CostManagementSettings implements JsonSerializable<CostManagementSettings> {
        public CostManagementSettings()
        public GranularityLevel granularityLevel()
        public CostManagementSettings withGranularityLevel(GranularityLevel granularityLevel)
    }
    @Fluent
    public final class CrossRegionRestoreDetails implements JsonSerializable<CrossRegionRestoreDetails> {
        public CrossRegionRestoreDetails()
        public String sourceBackupInstanceId()
        public String sourceRegion()
        public CrossRegionRestoreDetails withSourceBackupInstanceId(String sourceBackupInstanceId)
        public CrossRegionRestoreDetails withSourceRegion(String sourceRegion)
    }
    @Fluent
    public final class CrossRegionRestoreJobRequest implements JsonSerializable<CrossRegionRestoreJobRequest> {
        public CrossRegionRestoreJobRequest()
        public String jobId()
        public String sourceBackupVaultId()
        public String sourceRegion()
        public CrossRegionRestoreJobRequest withJobId(String jobId)
        public CrossRegionRestoreJobRequest withSourceBackupVaultId(String sourceBackupVaultId)
        public CrossRegionRestoreJobRequest withSourceRegion(String sourceRegion)
    }
    @Fluent
    public final class CrossRegionRestoreJobsRequest implements JsonSerializable<CrossRegionRestoreJobsRequest> {
        public CrossRegionRestoreJobsRequest()
        public String sourceBackupVaultId()
        public String sourceRegion()
        public CrossRegionRestoreJobsRequest withSourceBackupVaultId(String sourceBackupVaultId)
        public CrossRegionRestoreJobsRequest withSourceRegion(String sourceRegion)
    }
    @Fluent
    public final class CrossRegionRestoreRequestObject implements JsonSerializable<CrossRegionRestoreRequestObject> {
        public CrossRegionRestoreRequestObject()
        public CrossRegionRestoreDetails crossRegionRestoreDetails()
        public AzureBackupRestoreRequest restoreRequestObject()
        public CrossRegionRestoreRequestObject withCrossRegionRestoreDetails(CrossRegionRestoreDetails crossRegionRestoreDetails)
        public CrossRegionRestoreRequestObject withRestoreRequestObject(AzureBackupRestoreRequest restoreRequestObject)
    }
    @Fluent
    public final class CrossRegionRestoreSettings implements JsonSerializable<CrossRegionRestoreSettings> {
        public CrossRegionRestoreSettings()
        public CrossRegionRestoreState state()
        public CrossRegionRestoreSettings withState(CrossRegionRestoreState state)
    }
    public final class CrossRegionRestoreState extends ExpandableStringEnum<CrossRegionRestoreState> {
        public static final CrossRegionRestoreState DISABLED = fromString("Disabled");
        public static final CrossRegionRestoreState ENABLED = fromString("Enabled");
        @Deprecated public CrossRegionRestoreState()
        public static CrossRegionRestoreState fromString(String name)
        public static Collection<CrossRegionRestoreState> values()
    }
    @Fluent
    public final class CrossSubscriptionRestoreSettings implements JsonSerializable<CrossSubscriptionRestoreSettings> {
        public CrossSubscriptionRestoreSettings()
        public CrossSubscriptionRestoreState state()
        public CrossSubscriptionRestoreSettings withState(CrossSubscriptionRestoreState state)
    }
    public final class CrossSubscriptionRestoreState extends ExpandableStringEnum<CrossSubscriptionRestoreState> {
        public static final CrossSubscriptionRestoreState DISABLED = fromString("Disabled");
        public static final CrossSubscriptionRestoreState PERMANENTLY_DISABLED = fromString("PermanentlyDisabled");
        public static final CrossSubscriptionRestoreState ENABLED = fromString("Enabled");
        @Deprecated public CrossSubscriptionRestoreState()
        public static CrossSubscriptionRestoreState fromString(String name)
        public static Collection<CrossSubscriptionRestoreState> values()
    }
    public final class CurrentProtectionState extends ExpandableStringEnum<CurrentProtectionState> {
        public static final CurrentProtectionState INVALID = fromString("Invalid");
        public static final CurrentProtectionState NOT_PROTECTED = fromString("NotProtected");
        public static final CurrentProtectionState CONFIGURING_PROTECTION = fromString("ConfiguringProtection");
        public static final CurrentProtectionState PROTECTION_CONFIGURED = fromString("ProtectionConfigured");
        public static final CurrentProtectionState BACKUP_SCHEDULES_SUSPENDED = fromString("BackupSchedulesSuspended");
        public static final CurrentProtectionState RETENTION_SCHEDULES_SUSPENDED = fromString("RetentionSchedulesSuspended");
        public static final CurrentProtectionState PROTECTION_STOPPED = fromString("ProtectionStopped");
        public static final CurrentProtectionState PROTECTION_ERROR = fromString("ProtectionError");
        public static final CurrentProtectionState CONFIGURING_PROTECTION_FAILED = fromString("ConfiguringProtectionFailed");
        public static final CurrentProtectionState SOFT_DELETING = fromString("SoftDeleting");
        public static final CurrentProtectionState SOFT_DELETED = fromString("SoftDeleted");
        public static final CurrentProtectionState UPDATING_PROTECTION = fromString("UpdatingProtection");
        @Deprecated public CurrentProtectionState()
        public static CurrentProtectionState fromString(String name)
        public static Collection<CurrentProtectionState> values()
    }
    @Fluent
    public final class CustomCopyOption extends CopyOption {
        public CustomCopyOption()
        public String duration()
        public static CustomCopyOption fromJson(JsonReader jsonReader) throws IOException
        @Override public String objectType()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        public CustomCopyOption withDuration(String duration)
    }
    public interface DataProtectionOperations {
        PagedIterable<Operation> list()
        PagedIterable<Operation> list(Context context)
    }
    public interface DataProtections {
        FeatureValidationResponseBase checkFeatureSupport(String location, FeatureValidationRequestBase parameters)
        Response<FeatureValidationResponseBase> checkFeatureSupportWithResponse(String location, FeatureValidationRequestBase parameters, Context context)
    }
    @Fluent
    public final class DataStoreInfoBase implements JsonSerializable<DataStoreInfoBase> {
        public DataStoreInfoBase()
        public DataStoreTypes dataStoreType()
        public String objectType()
        public DataStoreInfoBase withDataStoreType(DataStoreTypes dataStoreType)
        public DataStoreInfoBase withObjectType(String objectType)
    }
    @Fluent
    public class DataStoreParameters implements JsonSerializable<DataStoreParameters> {
        public DataStoreParameters()
        public DataStoreTypes dataStoreType()
        public String objectType()
        public DataStoreParameters withDataStoreType(DataStoreTypes dataStoreType)
    }
    public final class DataStoreTypes extends ExpandableStringEnum<DataStoreTypes> {
        public static final DataStoreTypes OPERATIONAL_STORE = fromString("OperationalStore");
        public static final DataStoreTypes VAULT_STORE = fromString("VaultStore");
        public static final DataStoreTypes ARCHIVE_STORE = fromString("ArchiveStore");
        @Deprecated public DataStoreTypes()
        public static DataStoreTypes fromString(String name)
        public static Collection<DataStoreTypes> values()
    }
    @Fluent
    public final class Datasource implements JsonSerializable<Datasource> {
        public Datasource()
        public String datasourceType()
        public String objectType()
        public String resourceId()
        public String resourceLocation()
        public String resourceName()
        public BaseResourceProperties resourceProperties()
        public String resourceType()
        public String resourceUri()
        public Datasource withDatasourceType(String datasourceType)
        public Datasource withObjectType(String objectType)
        public Datasource withResourceId(String resourceId)
        public Datasource withResourceLocation(String resourceLocation)
        public Datasource withResourceName(String resourceName)
        public Datasource withResourceProperties(BaseResourceProperties resourceProperties)
        public Datasource withResourceType(String resourceType)
        public Datasource withResourceUri(String resourceUri)
    }
    @Fluent
    public final class DatasourceSet implements JsonSerializable<DatasourceSet> {
        public DatasourceSet()
        public String datasourceType()
        public String objectType()
        public String resourceId()
        public String resourceLocation()
        public String resourceName()
        public BaseResourceProperties resourceProperties()
        public String resourceType()
        public String resourceUri()
        public DatasourceSet withDatasourceType(String datasourceType)
        public DatasourceSet withObjectType(String objectType)
        public DatasourceSet withResourceId(String resourceId)
        public DatasourceSet withResourceLocation(String resourceLocation)
        public DatasourceSet withResourceName(String resourceName)
        public DatasourceSet withResourceProperties(BaseResourceProperties resourceProperties)
        public DatasourceSet withResourceType(String resourceType)
        public DatasourceSet withResourceUri(String resourceUri)
    }
    @Fluent
    public final class Day implements JsonSerializable<Day> {
        public Day()
        public Integer date()
        public Boolean isLast()
        public Day withDate(Integer date)
        public Day withIsLast(Boolean isLast)
    }
    public final class DayOfWeek extends ExpandableStringEnum<DayOfWeek> {
        public static final DayOfWeek FRIDAY = fromString("Friday");
        public static final DayOfWeek MONDAY = fromString("Monday");
        public static final DayOfWeek SATURDAY = fromString("Saturday");
        public static final DayOfWeek SUNDAY = fromString("Sunday");
        public static final DayOfWeek THURSDAY = fromString("Thursday");
        public static final DayOfWeek TUESDAY = fromString("Tuesday");
        public static final DayOfWeek WEDNESDAY = fromString("Wednesday");
        @Deprecated public DayOfWeek()
        public static DayOfWeek fromString(String name)
        public static Collection<DayOfWeek> values()
    }
    @Immutable
    public final class DefaultResourceProperties extends BaseResourceProperties {
        public DefaultResourceProperties()
        public static DefaultResourceProperties fromJson(JsonReader jsonReader) throws IOException
        @Override public ResourcePropertiesObjectType objectType()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
    }
    @Fluent
    public class DeleteOption implements JsonSerializable<DeleteOption> {
        public DeleteOption()
        public String duration()
        public String objectType()
        public DeleteOption withDuration(String duration)
    }
    @Immutable
    public final class DeletedBackupInstance extends BackupInstance {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Override public CurrentProtectionState currentProtectionState()
        public DeletionInfo deletionInfo()
        public static DeletedBackupInstance fromJson(JsonReader jsonReader) throws IOException
        @Override public UserFacingError protectionErrorDetails()
        @Override public ProtectionStatusDetails protectionStatus()
        @Override public String provisioningState()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
    }
    public interface DeletedBackupInstanceResource {
        String id()
        DeletedBackupInstanceResourceInner innerModel()
        String name()
        DeletedBackupInstance properties()
        SystemData systemData()
        String type()
    }
    public interface DeletedBackupInstances {
        DeletedBackupInstanceResource get(String resourceGroupName, String vaultName, String backupInstanceName)
        PagedIterable<DeletedBackupInstanceResource> list(String resourceGroupName, String vaultName)
        PagedIterable<DeletedBackupInstanceResource> list(String resourceGroupName, String vaultName, Context context)
        void undelete(String resourceGroupName, String vaultName, String backupInstanceName)
        void undelete(String resourceGroupName, String vaultName, String backupInstanceName, Context context)
        Response<DeletedBackupInstanceResource> getWithResponse(String resourceGroupName, String vaultName, String backupInstanceName, Context context)
    }
    @Immutable
    public final class DeletedBackupVault implements JsonSerializable<DeletedBackupVault> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        public BcdrSecurityLevel bcdrSecurityLevel()
        public CostManagementSettings costManagementSettings()
        public FeatureSettings featureSettings()
        public MonitoringSettings monitoringSettings()
        public String originalBackupVaultId()
        public String originalBackupVaultName()
        public String originalBackupVaultResourcePath()
        public ProvisioningState provisioningState()
        public List<String> replicatedRegions()
        public ResourceDeletionInfo resourceDeletionInfo()
        public List<String> resourceGuardOperationRequests()
        public ResourceMoveDetails resourceMoveDetails()
        public ResourceMoveState resourceMoveState()
        public SecureScoreLevel secureScore()
        public SecuritySettings securitySettings()
        public List<StorageSetting> storageSettings()
        public Boolean isVaultProtectedByResourceGuard()
    }
    public interface DeletedBackupVaultResource {
        String id()
        DeletedBackupVaultResourceInner innerModel()
        String name()
        DeletedBackupVault properties()
        SystemData systemData()
        String type()
    }
    public interface DeletedBackupVaults {
        DeletedBackupVaultResource get(String location, String deletedVaultName)
        PagedIterable<DeletedBackupVaultResource> listByLocation(String location)
        PagedIterable<DeletedBackupVaultResource> listByLocation(String location, Context context)
        Response<DeletedBackupVaultResource> getWithResponse(String location, String deletedVaultName, Context context)
    }
    @Immutable
    public final class DeletionInfo implements JsonSerializable<DeletionInfo> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        public String billingEndDate()
        public String deleteActivityId()
        public String deletionTime()
        public String scheduledPurgeTime()
    }
    public interface DppBaseResource {
        String id()
        DppBaseResourceInner innerModel()
        String name()
        SystemData systemData()
        String type()
    }
    @Fluent
    public final class DppIdentityDetails implements JsonSerializable<DppIdentityDetails> {
        public DppIdentityDetails()
        public String principalId()
        public String tenantId()
        public String type()
        public Map<String, UserAssignedIdentity> userAssignedIdentities()
        public DppIdentityDetails withType(String type)
        public DppIdentityDetails withUserAssignedIdentities(Map<String, UserAssignedIdentity> userAssignedIdentities)
    }
    @Immutable
    public class DppResource implements JsonSerializable<DppResource> {
        protected DppResource()
        public String id()
        public String name()
        public SystemData systemData()
        public String type()
    }
    public interface DppResourceGuardProxies {
        ResourceGuardProxyBaseResource get(String resourceGroupName, String vaultName, String resourceGuardProxyName)
        ResourceGuardProxyBaseResource getById(String id)
        Response<ResourceGuardProxyBaseResource> getByIdWithResponse(String id, Context context)
        ResourceGuardProxyBaseResource.DefinitionStages.Blank define(String name)
        void delete(String resourceGroupName, String vaultName, String resourceGuardProxyName)
        void deleteById(String id)
        Response<Void> deleteByIdWithResponse(String id, Context context)
        Response<Void> deleteWithResponse(String resourceGroupName, String vaultName, String resourceGuardProxyName, Context context)
        PagedIterable<ResourceGuardProxyBaseResource> list(String resourceGroupName, String vaultName)
        PagedIterable<ResourceGuardProxyBaseResource> list(String resourceGroupName, String vaultName, Context context)
        UnlockDeleteResponse unlockDelete(String resourceGroupName, String vaultName, String resourceGuardProxyName, UnlockDeleteRequest parameters)
        Response<UnlockDeleteResponse> unlockDeleteWithResponse(String resourceGroupName, String vaultName, String resourceGuardProxyName, UnlockDeleteRequest parameters, Context context)
        Response<ResourceGuardProxyBaseResource> getWithResponse(String resourceGroupName, String vaultName, String resourceGuardProxyName, Context context)
    }
    @Immutable
    public class DppResourceList implements JsonSerializable<DppResourceList> {
        protected DppResourceList()
        public String nextLink()
    }
    @Immutable
    public class DppTrackedResourceList implements JsonSerializable<DppTrackedResourceList> {
        protected DppTrackedResourceList()
        public String nextLink()
    }
    @Fluent
    public final class EncryptionSettings implements JsonSerializable<EncryptionSettings> {
        public EncryptionSettings()
        public InfrastructureEncryptionState infrastructureEncryption()
        public CmkKekIdentity kekIdentity()
        public CmkKeyVaultProperties keyVaultProperties()
        public EncryptionState state()
        public EncryptionSettings withInfrastructureEncryption(InfrastructureEncryptionState infrastructureEncryption)
        public EncryptionSettings withKekIdentity(CmkKekIdentity kekIdentity)
        public EncryptionSettings withKeyVaultProperties(CmkKeyVaultProperties keyVaultProperties)
        public EncryptionSettings withState(EncryptionState state)
    }
    public final class EncryptionState extends ExpandableStringEnum<EncryptionState> {
        public static final EncryptionState ENABLED = fromString("Enabled");
        public static final EncryptionState DISABLED = fromString("Disabled");
        public static final EncryptionState INCONSISTENT = fromString("Inconsistent");
        @Deprecated public EncryptionState()
        public static EncryptionState fromString(String name)
        public static Collection<EncryptionState> values()
    }
    public final class ExistingResourcePolicy extends ExpandableStringEnum<ExistingResourcePolicy> {
        public static final ExistingResourcePolicy SKIP = fromString("Skip");
        public static final ExistingResourcePolicy PATCH = fromString("Patch");
        @Deprecated public ExistingResourcePolicy()
        public static ExistingResourcePolicy fromString(String name)
        public static Collection<ExistingResourcePolicy> values()
    }
    public interface ExportJobs {
        void trigger(String resourceGroupName, String vaultName)
        void trigger(String resourceGroupName, String vaultName, Context context)
    }
    public interface ExportJobsOperationResults {
        ExportJobsResult get(String resourceGroupName, String vaultName, String operationId)
        Response<ExportJobsResult> getWithResponse(String resourceGroupName, String vaultName, String operationId, Context context)
    }
    public interface ExportJobsResult {
        String blobSasKey()
        String blobUrl()
        String excelFileBlobSasKey()
        String excelFileBlobUrl()
        ExportJobsResultInner innerModel()
    }
    @Fluent
    public final class FeatureSettings implements JsonSerializable<FeatureSettings> {
        public FeatureSettings()
        public CrossRegionRestoreSettings crossRegionRestoreSettings()
        public CrossSubscriptionRestoreSettings crossSubscriptionRestoreSettings()
        public FeatureSettings withCrossRegionRestoreSettings(CrossRegionRestoreSettings crossRegionRestoreSettings)
        public FeatureSettings withCrossSubscriptionRestoreSettings(CrossSubscriptionRestoreSettings crossSubscriptionRestoreSettings)
    }
    public final class FeatureSupportStatus extends ExpandableStringEnum<FeatureSupportStatus> {
        public static final FeatureSupportStatus INVALID = fromString("Invalid");
        public static final FeatureSupportStatus NOT_SUPPORTED = fromString("NotSupported");
        public static final FeatureSupportStatus ALPHA_PREVIEW = fromString("AlphaPreview");
        public static final FeatureSupportStatus PRIVATE_PREVIEW = fromString("PrivatePreview");
        public static final FeatureSupportStatus PUBLIC_PREVIEW = fromString("PublicPreview");
        public static final FeatureSupportStatus GENERALLY_AVAILABLE = fromString("GenerallyAvailable");
        @Deprecated public FeatureSupportStatus()
        public static FeatureSupportStatus fromString(String name)
        public static Collection<FeatureSupportStatus> values()
    }
    public final class FeatureType extends ExpandableStringEnum<FeatureType> {
        public static final FeatureType INVALID = fromString("Invalid");
        public static final FeatureType DATA_SOURCE_TYPE = fromString("DataSourceType");
        @Deprecated public FeatureType()
        public static FeatureType fromString(String name)
        public static Collection<FeatureType> values()
    }
    @Fluent
    public final class FeatureValidationRequest extends FeatureValidationRequestBase {
        public FeatureValidationRequest()
        public String featureName()
        public FeatureType featureType()
        public static FeatureValidationRequest fromJson(JsonReader jsonReader) throws IOException
        @Override public String objectType()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        public FeatureValidationRequest withFeatureName(String featureName)
        public FeatureValidationRequest withFeatureType(FeatureType featureType)
    }
    @Immutable
    public class FeatureValidationRequestBase implements JsonSerializable<FeatureValidationRequestBase> {
        public FeatureValidationRequestBase()
        public String objectType()
    }
    @Immutable
    public final class FeatureValidationResponse extends FeatureValidationResponseBaseInner {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        public List<SupportedFeature> features()
        public FeatureType featureType()
        public static FeatureValidationResponse fromJson(JsonReader jsonReader) throws IOException
        @Override public String objectType()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
    }
    public interface FeatureValidationResponseBase {
        FeatureValidationResponseBaseInner innerModel()
        String objectType()
    }
    public interface FetchCrossRegionRestoreJobs {
        AzureBackupJobResource get(String resourceGroupName, String location, CrossRegionRestoreJobRequest parameters)
        Response<AzureBackupJobResource> getWithResponse(String resourceGroupName, String location, CrossRegionRestoreJobRequest parameters, Context context)
    }
    public interface FetchCrossRegionRestoreJobsOperations {
        PagedIterable<AzureBackupJobResource> list(String resourceGroupName, String location, CrossRegionRestoreJobsRequest parameters)
        PagedIterable<AzureBackupJobResource> list(String resourceGroupName, String location, CrossRegionRestoreJobsRequest parameters, String filter, Context context)
    }
    @Fluent
    public final class FetchSecondaryRPsRequestParameters implements JsonSerializable<FetchSecondaryRPsRequestParameters> {
        public FetchSecondaryRPsRequestParameters()
        public String sourceBackupInstanceId()
        public String sourceRegion()
        public FetchSecondaryRPsRequestParameters withSourceBackupInstanceId(String sourceBackupInstanceId)
        public FetchSecondaryRPsRequestParameters withSourceRegion(String sourceRegion)
    }
    public interface FetchSecondaryRecoveryPoints {
        PagedIterable<AzureBackupRecoveryPointResource> list(String resourceGroupName, String location, FetchSecondaryRPsRequestParameters parameters)
        PagedIterable<AzureBackupRecoveryPointResource> list(String resourceGroupName, String location, FetchSecondaryRPsRequestParameters parameters, String filter, String skipToken, Context context)
    }
    @Fluent
    public final class GenericBackupDatasourceParameters extends BackupDatasourceParameters {
        public GenericBackupDatasourceParameters()
        public static GenericBackupDatasourceParameters fromJson(JsonReader jsonReader) throws IOException
        @Override public String objectType()
        public List<String> resourceSelectors()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        public GenericBackupDatasourceParameters withResourceSelectors(List<String> resourceSelectors)
    }
    @Fluent
    public final class GenericRestoreDatasourceCriteria extends ItemLevelRestoreCriteria {
        public GenericRestoreDatasourceCriteria()
        public static GenericRestoreDatasourceCriteria fromJson(JsonReader jsonReader) throws IOException
        @Override public String objectType()
        public ResourceListSelectionCriteria resourceSelectors()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        public GenericRestoreDatasourceCriteria withResourceSelectors(ResourceListSelectionCriteria resourceSelectors)
    }
    public final class GranularityLevel extends ExpandableStringEnum<GranularityLevel> {
        public static final GranularityLevel VAULT_LEVEL = fromString("VaultLevel");
        public static final GranularityLevel PROTECTED_ITEM_LEVEL = fromString("ProtectedItemLevel");
        public static final GranularityLevel PROTECTED_ITEM_WITH_PARENT_TAG = fromString("ProtectedItemWithParentTag");
        @Deprecated public GranularityLevel()
        public static GranularityLevel fromString(String name)
        public static Collection<GranularityLevel> values()
    }
    @Fluent
    public final class IdentityDetails implements JsonSerializable<IdentityDetails> {
        public IdentityDetails()
        public String userAssignedIdentityArmUrl()
        public Boolean useSystemAssignedIdentity()
        public IdentityDetails withUserAssignedIdentityArmUrl(String userAssignedIdentityArmUrl)
        public IdentityDetails withUseSystemAssignedIdentity(Boolean useSystemAssignedIdentity)
    }
    public final class IdentityType extends ExpandableStringEnum<IdentityType> {
        public static final IdentityType SYSTEM_ASSIGNED = fromString("SystemAssigned");
        public static final IdentityType USER_ASSIGNED = fromString("UserAssigned");
        @Deprecated public IdentityType()
        public static IdentityType fromString(String name)
        public static Collection<IdentityType> values()
    }
    @Immutable
    public final class ImmediateCopyOption extends CopyOption {
        public ImmediateCopyOption()
        public static ImmediateCopyOption fromJson(JsonReader jsonReader) throws IOException
        @Override public String objectType()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
    }
    @Fluent
    public final class ImmutabilityConfiguration implements JsonSerializable<ImmutabilityConfiguration> {
        public ImmutabilityConfiguration()
        public Integer durationInDays()
        public ImmutabilityType type()
        public ImmutabilityConfiguration withDurationInDays(Integer durationInDays)
        public ImmutabilityConfiguration withType(ImmutabilityType type)
    }
    @Fluent
    public final class ImmutabilitySettings implements JsonSerializable<ImmutabilitySettings> {
        public ImmutabilitySettings()
        public ImmutabilityConfiguration configuration()
        public ImmutabilityState state()
        public ImmutabilitySettings withConfiguration(ImmutabilityConfiguration configuration)
        public ImmutabilitySettings withState(ImmutabilityState state)
    }
    public final class ImmutabilityState extends ExpandableStringEnum<ImmutabilityState> {
        public static final ImmutabilityState DISABLED = fromString("Disabled");
        public static final ImmutabilityState UNLOCKED = fromString("Unlocked");
        public static final ImmutabilityState LOCKED = fromString("Locked");
        @Deprecated public ImmutabilityState()
        public static ImmutabilityState fromString(String name)
        public static Collection<ImmutabilityState> values()
    }
    public final class ImmutabilityType extends ExpandableStringEnum<ImmutabilityType> {
        public static final ImmutabilityType AS_PER_POLICY = fromString("AsPerPolicy");
        public static final ImmutabilityType TIME_BASED = fromString("TimeBased");
        @Deprecated public ImmutabilityType()
        public static ImmutabilityType fromString(String name)
        public static Collection<ImmutabilityType> values()
    }
    public final class InfrastructureEncryptionState extends ExpandableStringEnum<InfrastructureEncryptionState> {
        public static final InfrastructureEncryptionState ENABLED = fromString("Enabled");
        public static final InfrastructureEncryptionState DISABLED = fromString("Disabled");
        @Deprecated public InfrastructureEncryptionState()
        public static InfrastructureEncryptionState fromString(String name)
        public static Collection<InfrastructureEncryptionState> values()
    }
    @Immutable
    public final class InnerError implements JsonSerializable<InnerError> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        public Map<String, String> additionalInfo()
        public String code()
        public InnerError embeddedInnerError()
    }
    @Immutable
    public class ItemLevelRestoreCriteria implements JsonSerializable<ItemLevelRestoreCriteria> {
        public ItemLevelRestoreCriteria()
        public String objectType()
    }
    @Fluent
    public final class ItemLevelRestoreTargetInfo extends RestoreTargetInfoBase {
        public ItemLevelRestoreTargetInfo()
        public AuthCredentials datasourceAuthCredentials()
        public Datasource datasourceInfo()
        public DatasourceSet datasourceSetInfo()
        public static ItemLevelRestoreTargetInfo fromJson(JsonReader jsonReader) throws IOException
        @Override public String objectType()
        public List<ItemLevelRestoreCriteria> restoreCriteria()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        public ItemLevelRestoreTargetInfo withDatasourceAuthCredentials(AuthCredentials datasourceAuthCredentials)
        public ItemLevelRestoreTargetInfo withDatasourceInfo(Datasource datasourceInfo)
        public ItemLevelRestoreTargetInfo withDatasourceSetInfo(DatasourceSet datasourceSetInfo)
        @Override public ItemLevelRestoreTargetInfo withRecoveryOption(RecoveryOption recoveryOption)
        public ItemLevelRestoreTargetInfo withRestoreCriteria(List<ItemLevelRestoreCriteria> restoreCriteria)
        @Override public ItemLevelRestoreTargetInfo withRestoreLocation(String restoreLocation)
    }
    @Fluent
    public final class ItemPathBasedRestoreCriteria extends ItemLevelRestoreCriteria {
        public ItemPathBasedRestoreCriteria()
        public static ItemPathBasedRestoreCriteria fromJson(JsonReader jsonReader) throws IOException
        public String itemPath()
        @Override public String objectType()
        public boolean isPathRelativeToBackupItem()
        public String renameTo()
        public List<String> subItemPathPrefix()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        public ItemPathBasedRestoreCriteria withIsPathRelativeToBackupItem(boolean isPathRelativeToBackupItem)
        public ItemPathBasedRestoreCriteria withItemPath(String itemPath)
        public ItemPathBasedRestoreCriteria withRenameTo(String renameTo)
        public ItemPathBasedRestoreCriteria withSubItemPathPrefix(List<String> subItemPathPrefix)
    }
    @Immutable
    public final class JobExtendedInfo implements JsonSerializable<JobExtendedInfo> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        public Map<String, String> additionalDetails()
        public String backupInstanceState()
        public Double dataTransferredInBytes()
        public String recoveryDestination()
        public RestoreJobRecoveryPointDetails sourceRecoverPoint()
        public List<JobSubTask> subTasks()
        public RestoreJobRecoveryPointDetails targetRecoverPoint()
        public List<UserFacingWarningDetail> warningDetails()
    }
    @Immutable
    public final class JobSubTask implements JsonSerializable<JobSubTask> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        public Map<String, String> additionalDetails()
        public int taskId()
        public String taskName()
        public String taskProgress()
        public String taskStatus()
    }
    public interface Jobs {
        AzureBackupJobResource get(String resourceGroupName, String vaultName, String jobId)
        PagedIterable<AzureBackupJobResource> list(String resourceGroupName, String vaultName)
        PagedIterable<AzureBackupJobResource> list(String resourceGroupName, String vaultName, Context context)
        Response<AzureBackupJobResource> getWithResponse(String resourceGroupName, String vaultName, String jobId, Context context)
    }
    @Fluent
    public final class KubernetesClusterBackupDatasourceParameters extends BackupDatasourceParameters {
        public KubernetesClusterBackupDatasourceParameters()
        public List<NamespacedNameResource> backupHookReferences()
        public List<String> excludedNamespaces()
        public List<String> excludedResourceTypes()
        public static KubernetesClusterBackupDatasourceParameters fromJson(JsonReader jsonReader) throws IOException
        public boolean includeClusterScopeResources()
        public List<String> includedNamespaces()
        public List<String> includedResourceTypes()
        public List<AKSVolumeTypes> includedVolumeTypes()
        public List<String> labelSelectors()
        @Override public String objectType()
        public boolean snapshotVolumes()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        public KubernetesClusterBackupDatasourceParameters withBackupHookReferences(List<NamespacedNameResource> backupHookReferences)
        public KubernetesClusterBackupDatasourceParameters withExcludedNamespaces(List<String> excludedNamespaces)
        public KubernetesClusterBackupDatasourceParameters withExcludedResourceTypes(List<String> excludedResourceTypes)
        public KubernetesClusterBackupDatasourceParameters withIncludeClusterScopeResources(boolean includeClusterScopeResources)
        public KubernetesClusterBackupDatasourceParameters withIncludedNamespaces(List<String> includedNamespaces)
        public KubernetesClusterBackupDatasourceParameters withIncludedResourceTypes(List<String> includedResourceTypes)
        public KubernetesClusterBackupDatasourceParameters withIncludedVolumeTypes(List<AKSVolumeTypes> includedVolumeTypes)
        public KubernetesClusterBackupDatasourceParameters withLabelSelectors(List<String> labelSelectors)
        public KubernetesClusterBackupDatasourceParameters withSnapshotVolumes(boolean snapshotVolumes)
    }
    @Fluent
    public final class KubernetesClusterRestoreCriteria extends ItemLevelRestoreCriteria {
        public KubernetesClusterRestoreCriteria()
        public ExistingResourcePolicy conflictPolicy()
        public List<String> excludedNamespaces()
        public List<String> excludedResourceTypes()
        public static KubernetesClusterRestoreCriteria fromJson(JsonReader jsonReader) throws IOException
        public boolean includeClusterScopeResources()
        public List<String> includedNamespaces()
        public List<String> includedResourceTypes()
        public List<String> labelSelectors()
        public Map<String, String> namespaceMappings()
        @Override public String objectType()
        public PersistentVolumeRestoreMode persistentVolumeRestoreMode()
        public NamespacedNameResource resourceModifierReference()
        public List<NamespacedNameResource> restoreHookReferences()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        public KubernetesClusterRestoreCriteria withConflictPolicy(ExistingResourcePolicy conflictPolicy)
        public KubernetesClusterRestoreCriteria withExcludedNamespaces(List<String> excludedNamespaces)
        public KubernetesClusterRestoreCriteria withExcludedResourceTypes(List<String> excludedResourceTypes)
        public KubernetesClusterRestoreCriteria withIncludeClusterScopeResources(boolean includeClusterScopeResources)
        public KubernetesClusterRestoreCriteria withIncludedNamespaces(List<String> includedNamespaces)
        public KubernetesClusterRestoreCriteria withIncludedResourceTypes(List<String> includedResourceTypes)
        public KubernetesClusterRestoreCriteria withLabelSelectors(List<String> labelSelectors)
        public KubernetesClusterRestoreCriteria withNamespaceMappings(Map<String, String> namespaceMappings)
        public KubernetesClusterRestoreCriteria withPersistentVolumeRestoreMode(PersistentVolumeRestoreMode persistentVolumeRestoreMode)
        public KubernetesClusterRestoreCriteria withResourceModifierReference(NamespacedNameResource resourceModifierReference)
        public KubernetesClusterRestoreCriteria withRestoreHookReferences(List<NamespacedNameResource> restoreHookReferences)
    }
    @Fluent
    public final class KubernetesClusterVaultTierRestoreCriteria extends ItemLevelRestoreCriteria {
        public KubernetesClusterVaultTierRestoreCriteria()
        public ExistingResourcePolicy conflictPolicy()
        public List<String> excludedNamespaces()
        public List<String> excludedResourceTypes()
        public static KubernetesClusterVaultTierRestoreCriteria fromJson(JsonReader jsonReader) throws IOException
        public boolean includeClusterScopeResources()
        public List<String> includedNamespaces()
        public List<String> includedResourceTypes()
        public List<String> labelSelectors()
        public Map<String, String> namespaceMappings()
        @Override public String objectType()
        public PersistentVolumeRestoreMode persistentVolumeRestoreMode()
        public NamespacedNameResource resourceModifierReference()
        public List<NamespacedNameResource> restoreHookReferences()
        public String stagingResourceGroupId()
        public String stagingStorageAccountId()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        public KubernetesClusterVaultTierRestoreCriteria withConflictPolicy(ExistingResourcePolicy conflictPolicy)
        public KubernetesClusterVaultTierRestoreCriteria withExcludedNamespaces(List<String> excludedNamespaces)
        public KubernetesClusterVaultTierRestoreCriteria withExcludedResourceTypes(List<String> excludedResourceTypes)
        public KubernetesClusterVaultTierRestoreCriteria withIncludeClusterScopeResources(boolean includeClusterScopeResources)
        public KubernetesClusterVaultTierRestoreCriteria withIncludedNamespaces(List<String> includedNamespaces)
        public KubernetesClusterVaultTierRestoreCriteria withIncludedResourceTypes(List<String> includedResourceTypes)
        public KubernetesClusterVaultTierRestoreCriteria withLabelSelectors(List<String> labelSelectors)
        public KubernetesClusterVaultTierRestoreCriteria withNamespaceMappings(Map<String, String> namespaceMappings)
        public KubernetesClusterVaultTierRestoreCriteria withPersistentVolumeRestoreMode(PersistentVolumeRestoreMode persistentVolumeRestoreMode)
        public KubernetesClusterVaultTierRestoreCriteria withResourceModifierReference(NamespacedNameResource resourceModifierReference)
        public KubernetesClusterVaultTierRestoreCriteria withRestoreHookReferences(List<NamespacedNameResource> restoreHookReferences)
        public KubernetesClusterVaultTierRestoreCriteria withStagingResourceGroupId(String stagingResourceGroupId)
        public KubernetesClusterVaultTierRestoreCriteria withStagingStorageAccountId(String stagingStorageAccountId)
    }
    @Fluent
    public final class KubernetesPVRestoreCriteria extends ItemLevelRestoreCriteria {
        public KubernetesPVRestoreCriteria()
        public static KubernetesPVRestoreCriteria fromJson(JsonReader jsonReader) throws IOException
        public String name()
        @Override public String objectType()
        public String storageClassName()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        public KubernetesPVRestoreCriteria withName(String name)
        public KubernetesPVRestoreCriteria withStorageClassName(String storageClassName)
    }
    @Fluent
    public final class KubernetesStorageClassRestoreCriteria extends ItemLevelRestoreCriteria {
        public KubernetesStorageClassRestoreCriteria()
        public static KubernetesStorageClassRestoreCriteria fromJson(JsonReader jsonReader) throws IOException
        @Override public String objectType()
        public String provisioner()
        public String selectedStorageClassName()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        public KubernetesStorageClassRestoreCriteria withProvisioner(String provisioner)
        public KubernetesStorageClassRestoreCriteria withSelectedStorageClassName(String selectedStorageClassName)
    }
    @Fluent
    public final class MonitoringSettings implements JsonSerializable<MonitoringSettings> {
        public MonitoringSettings()
        public AzureMonitorAlertSettings azureMonitorAlertSettings()
        public MonitoringSettings withAzureMonitorAlertSettings(AzureMonitorAlertSettings azureMonitorAlertSettings)
    }
    public final class Month extends ExpandableStringEnum<Month> {
        public static final Month APRIL = fromString("April");
        public static final Month AUGUST = fromString("August");
        public static final Month DECEMBER = fromString("December");
        public static final Month FEBRUARY = fromString("February");
        public static final Month JANUARY = fromString("January");
        public static final Month JULY = fromString("July");
        public static final Month JUNE = fromString("June");
        public static final Month MARCH = fromString("March");
        public static final Month MAY = fromString("May");
        public static final Month NOVEMBER = fromString("November");
        public static final Month OCTOBER = fromString("October");
        public static final Month SEPTEMBER = fromString("September");
        @Deprecated public Month()
        public static Month fromString(String name)
        public static Collection<Month> values()
    }
    @Fluent
    public final class NamespacedNameResource implements JsonSerializable<NamespacedNameResource> {
        public NamespacedNameResource()
        public String name()
        public String namespace()
        public NamespacedNameResource withName(String name)
        public NamespacedNameResource withNamespace(String namespace)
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
    @Immutable
    public class OperationExtendedInfo implements JsonSerializable<OperationExtendedInfo> {
        protected OperationExtendedInfo()
        public String objectType()
    }
    public interface OperationJobExtendedInfo {
        OperationJobExtendedInfoInner innerModel()
        String jobId()
        String objectType()
    }
    public interface OperationResource {
        OffsetDateTime endTime()
        ManagementError error()
        String id()
        OperationResourceInner innerModel()
        String name()
        OperationExtendedInfo properties()
        OffsetDateTime startTime()
        String status()
    }
    public interface OperationResults {
        OperationJobExtendedInfo get(String operationId, String location)
        Response<OperationJobExtendedInfo> getWithResponse(String operationId, String location, Context context)
    }
    @Immutable
    public final class OperationResultsGetHeaders {
        public OperationResultsGetHeaders(HttpHeaders rawHeaders)
        public String azureAsyncOperation()
        public String location()
        public Integer retryAfter()
    }
    public final class OperationResultsGetResponse extends ResponseBase<OperationResultsGetHeaders, OperationJobExtendedInfoInner> {
        public OperationResultsGetResponse(HttpRequest request, int statusCode, HttpHeaders rawHeaders, OperationJobExtendedInfoInner value, OperationResultsGetHeaders headers)
        @Override public OperationJobExtendedInfoInner getValue()
    }
    public interface OperationStatus {
        OperationResource get(String location, String operationId)
        Response<OperationResource> getWithResponse(String location, String operationId, Context context)
    }
    public interface OperationStatusBackupVaultContexts {
        OperationResource get(String resourceGroupName, String vaultName, String operationId)
        Response<OperationResource> getWithResponse(String resourceGroupName, String vaultName, String operationId, Context context)
    }
    public interface OperationStatusResourceGroupContexts {
        OperationResource getByResourceGroup(String resourceGroupName, String operationId)
        Response<OperationResource> getByResourceGroupWithResponse(String resourceGroupName, String operationId, Context context)
    }
    public final class Origin extends ExpandableStringEnum<Origin> {
        public static final Origin USER = fromString("user");
        public static final Origin SYSTEM = fromString("system");
        public static final Origin USER_SYSTEM = fromString("user,system");
        @Deprecated public Origin()
        public static Origin fromString(String name)
        public static Collection<Origin> values()
    }
    @Fluent
    public final class PatchBackupVaultInput implements JsonSerializable<PatchBackupVaultInput> {
        public PatchBackupVaultInput()
        public CostManagementSettings costManagementSettings()
        public FeatureSettings featureSettings()
        public MonitoringSettings monitoringSettings()
        public List<String> resourceGuardOperationRequests()
        public SecuritySettings securitySettings()
        public PatchBackupVaultInput withCostManagementSettings(CostManagementSettings costManagementSettings)
        public PatchBackupVaultInput withFeatureSettings(FeatureSettings featureSettings)
        public PatchBackupVaultInput withMonitoringSettings(MonitoringSettings monitoringSettings)
        public PatchBackupVaultInput withResourceGuardOperationRequests(List<String> resourceGuardOperationRequests)
        public PatchBackupVaultInput withSecuritySettings(SecuritySettings securitySettings)
    }
    @Fluent
    public final class PatchResourceGuardInput implements JsonSerializable<PatchResourceGuardInput> {
        public PatchResourceGuardInput()
        public Map<String, String> tags()
        public PatchResourceGuardInput withTags(Map<String, String> tags)
    }
    @Fluent
    public final class PatchResourceRequestInput implements JsonSerializable<PatchResourceRequestInput> {
        public PatchResourceRequestInput()
        public DppIdentityDetails identity()
        public PatchBackupVaultInput properties()
        public Map<String, String> tags()
        public PatchResourceRequestInput withIdentity(DppIdentityDetails identity)
        public PatchResourceRequestInput withProperties(PatchBackupVaultInput properties)
        public PatchResourceRequestInput withTags(Map<String, String> tags)
    }
    public final class PersistentVolumeRestoreMode extends ExpandableStringEnum<PersistentVolumeRestoreMode> {
        public static final PersistentVolumeRestoreMode RESTORE_WITH_VOLUME_DATA = fromString("RestoreWithVolumeData");
        public static final PersistentVolumeRestoreMode RESTORE_WITHOUT_VOLUME_DATA = fromString("RestoreWithoutVolumeData");
        @Deprecated public PersistentVolumeRestoreMode()
        public static PersistentVolumeRestoreMode fromString(String name)
        public static Collection<PersistentVolumeRestoreMode> values()
    }
    @Fluent
    public final class PolicyInfo implements JsonSerializable<PolicyInfo> {
        public PolicyInfo()
        public String policyId()
        public PolicyParameters policyParameters()
        public String policyVersion()
        public PolicyInfo withPolicyId(String policyId)
        public PolicyInfo withPolicyParameters(PolicyParameters policyParameters)
    }
    @Fluent
    public final class PolicyParameters implements JsonSerializable<PolicyParameters> {
        public PolicyParameters()
        public List<BackupDatasourceParameters> backupDatasourceParametersList()
        public List<DataStoreParameters> dataStoreParametersList()
        public PolicyParameters withBackupDatasourceParametersList(List<BackupDatasourceParameters> backupDatasourceParametersList)
        public PolicyParameters withDataStoreParametersList(List<DataStoreParameters> dataStoreParametersList)
    }
    @Fluent
    public final class PostgreSqlFlexibleServerBackupDatasourceParameters extends BackupDatasourceParameters {
        public PostgreSqlFlexibleServerBackupDatasourceParameters()
        public BackupSolutionType backupSolutionType()
        public static PostgreSqlFlexibleServerBackupDatasourceParameters fromJson(JsonReader jsonReader) throws IOException
        @Override public String objectType()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        public PostgreSqlFlexibleServerBackupDatasourceParameters withBackupSolutionType(BackupSolutionType backupSolutionType)
    }
    @Immutable
    public final class ProtectionStatusDetails implements JsonSerializable<ProtectionStatusDetails> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        public UserFacingError errorDetails()
        public Status status()
    }
    public final class ProvisioningState extends ExpandableStringEnum<ProvisioningState> {
        public static final ProvisioningState FAILED = fromString("Failed");
        public static final ProvisioningState PROVISIONING = fromString("Provisioning");
        public static final ProvisioningState SUCCEEDED = fromString("Succeeded");
        public static final ProvisioningState UNKNOWN = fromString("Unknown");
        public static final ProvisioningState UPDATING = fromString("Updating");
        @Deprecated public ProvisioningState()
        public static ProvisioningState fromString(String name)
        public static Collection<ProvisioningState> values()
    }
    @Fluent
    public final class RangeBasedItemLevelRestoreCriteria extends ItemLevelRestoreCriteria {
        public RangeBasedItemLevelRestoreCriteria()
        public static RangeBasedItemLevelRestoreCriteria fromJson(JsonReader jsonReader) throws IOException
        public String maxMatchingValue()
        public String minMatchingValue()
        @Override public String objectType()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        public RangeBasedItemLevelRestoreCriteria withMaxMatchingValue(String maxMatchingValue)
        public RangeBasedItemLevelRestoreCriteria withMinMatchingValue(String minMatchingValue)
    }
    public final class RecoveryOption extends ExpandableStringEnum<RecoveryOption> {
        public static final RecoveryOption FAIL_IF_EXISTS = fromString("FailIfExists");
        @Deprecated public RecoveryOption()
        public static RecoveryOption fromString(String name)
        public static Collection<RecoveryOption> values()
    }
    public final class RecoveryPointCompletionState extends ExpandableStringEnum<RecoveryPointCompletionState> {
        public static final RecoveryPointCompletionState COMPLETED = fromString("Completed");
        public static final RecoveryPointCompletionState PARTIAL = fromString("Partial");
        @Deprecated public RecoveryPointCompletionState()
        public static RecoveryPointCompletionState fromString(String name)
        public static Collection<RecoveryPointCompletionState> values()
    }
    @Immutable
    public final class RecoveryPointDataStoreDetails implements JsonSerializable<RecoveryPointDataStoreDetails> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        public OffsetDateTime creationTime()
        public OffsetDateTime expiryTime()
        public String id()
        public String metadata()
        public OffsetDateTime rehydrationExpiryTime()
        public RehydrationStatus rehydrationStatus()
        public String state()
        public String type()
        public Boolean visible()
    }
    @Immutable
    public final class RecoveryPointImmutabilityProperties implements JsonSerializable<RecoveryPointImmutabilityProperties> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        public OffsetDateTime expiryTime()
        public boolean isImmutable()
    }
    public interface RecoveryPoints {
        AzureBackupRecoveryPointResource get(String resourceGroupName, String vaultName, String backupInstanceName, String recoveryPointId)
        PagedIterable<AzureBackupRecoveryPointResource> list(String resourceGroupName, String vaultName, String backupInstanceName)
        PagedIterable<AzureBackupRecoveryPointResource> list(String resourceGroupName, String vaultName, String backupInstanceName, String filter, String skipToken, Context context)
        Response<AzureBackupRecoveryPointResource> getWithResponse(String resourceGroupName, String vaultName, String backupInstanceName, String recoveryPointId, Context context)
    }
    public final class RehydrationPriority extends ExpandableStringEnum<RehydrationPriority> {
        public static final RehydrationPriority INVALID = fromString("Invalid");
        public static final RehydrationPriority HIGH = fromString("High");
        public static final RehydrationPriority STANDARD = fromString("Standard");
        @Deprecated public RehydrationPriority()
        public static RehydrationPriority fromString(String name)
        public static Collection<RehydrationPriority> values()
    }
    public final class RehydrationStatus extends ExpandableStringEnum<RehydrationStatus> {
        public static final RehydrationStatus CREATE_IN_PROGRESS = fromString("CREATE_IN_PROGRESS");
        public static final RehydrationStatus COMPLETED = fromString("COMPLETED");
        public static final RehydrationStatus DELETE_IN_PROGRESS = fromString("DELETE_IN_PROGRESS");
        public static final RehydrationStatus DELETED = fromString("DELETED");
        public static final RehydrationStatus FAILED = fromString("FAILED");
        @Deprecated public RehydrationStatus()
        public static RehydrationStatus fromString(String name)
        public static Collection<RehydrationStatus> values()
    }
    @Immutable
    public final class ResourceDeletionInfo implements JsonSerializable<ResourceDeletionInfo> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        public String deleteActivityId()
        public OffsetDateTime deletionTime()
        public OffsetDateTime scheduledPurgeTime()
    }
    @Fluent
    public final class ResourceGuard implements JsonSerializable<ResourceGuard> {
        public ResourceGuard()
        public Boolean allowAutoApprovals()
        public String description()
        public ProvisioningState provisioningState()
        public List<ResourceGuardOperation> resourceGuardOperations()
        public List<String> vaultCriticalOperationExclusionList()
        public ResourceGuard withVaultCriticalOperationExclusionList(List<String> vaultCriticalOperationExclusionList)
    }
    @Immutable
    public final class ResourceGuardOperation implements JsonSerializable<ResourceGuardOperation> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        public String requestResourceType()
        public String vaultCriticalOperation()
    }
    @Fluent
    public final class ResourceGuardOperationDetail implements JsonSerializable<ResourceGuardOperationDetail> {
        public ResourceGuardOperationDetail()
        public String defaultResourceRequest()
        public String vaultCriticalOperation()
        public ResourceGuardOperationDetail withDefaultResourceRequest(String defaultResourceRequest)
        public ResourceGuardOperationDetail withVaultCriticalOperation(String vaultCriticalOperation)
    }
    @Fluent
    public final class ResourceGuardProxyBase implements JsonSerializable<ResourceGuardProxyBase> {
        public ResourceGuardProxyBase()
        public String description()
        public String lastUpdatedTime()
        public List<ResourceGuardOperationDetail> resourceGuardOperationDetails()
        public String resourceGuardResourceId()
        public ResourceGuardProxyBase withDescription(String description)
        public ResourceGuardProxyBase withLastUpdatedTime(String lastUpdatedTime)
        public ResourceGuardProxyBase withResourceGuardOperationDetails(List<ResourceGuardOperationDetail> resourceGuardOperationDetails)
        public ResourceGuardProxyBase withResourceGuardResourceId(String resourceGuardResourceId)
    }
    public interface ResourceGuardProxyBaseResource {
        String id()
        ResourceGuardProxyBaseResourceInner innerModel()
        String name()
        ResourceGuardProxyBase properties()
        ResourceGuardProxyBaseResource refresh()
        ResourceGuardProxyBaseResource refresh(Context context)
        String resourceGroupName()
        SystemData systemData()
        String type()
        UnlockDeleteResponse unlockDelete(UnlockDeleteRequest parameters)
        Response<UnlockDeleteResponse> unlockDeleteWithResponse(UnlockDeleteRequest parameters, Context context)
        ResourceGuardProxyBaseResource.Update update()
        interface Definition extends DefinitionStages.Blank , DefinitionStages.WithParentResource , DefinitionStages.WithCreate {
            // This interface does not declare any API.
        }
        interface DefinitionStages {
            interface Blank extends WithParentResource {
                // This interface does not declare any API.
            }
            interface WithParentResource {
                WithCreate withExistingBackupVault(String resourceGroupName, String vaultName)
            }
            interface WithCreate extends DefinitionStages.WithProperties {
                ResourceGuardProxyBaseResource create()
                ResourceGuardProxyBaseResource create(Context context)
            }
            interface WithProperties {
                WithCreate withProperties(ResourceGuardProxyBase properties)
            }
        }
        interface Update extends UpdateStages.WithProperties {
            ResourceGuardProxyBaseResource apply()
            ResourceGuardProxyBaseResource apply(Context context)
        }
        interface UpdateStages {
            interface WithProperties {
                Update withProperties(ResourceGuardProxyBase properties)
            }
        }
    }
    public interface ResourceGuardResource {
        String etag()
        String id()
        ResourceGuardResourceInner innerModel()
        String location()
        String name()
        ResourceGuard properties()
        ResourceGuardResource refresh()
        ResourceGuardResource refresh(Context context)
        Region region()
        String regionName()
        String resourceGroupName()
        SystemData systemData()
        Map<String, String> tags()
        String type()
        ResourceGuardResource.Update update()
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
            interface WithCreate extends DefinitionStages.WithTags , DefinitionStages.WithProperties , DefinitionStages.WithEtag {
                ResourceGuardResource create()
                ResourceGuardResource create(Context context)
            }
            interface WithTags {
                WithCreate withTags(Map<String, String> tags)
            }
            interface WithProperties {
                WithCreate withProperties(ResourceGuard properties)
            }
            interface WithEtag {
                WithCreate withEtag(String etag)
            }
        }
        interface Update extends UpdateStages.WithTags {
            ResourceGuardResource apply()
            ResourceGuardResource apply(Context context)
        }
        interface UpdateStages {
            interface WithTags {
                Update withTags(Map<String, String> tags)
            }
        }
    }
    public interface ResourceGuards {
        PagedIterable<DppBaseResource> getBackupSecurityPinRequestsObjects(String resourceGroupName, String resourceGuardsName)
        PagedIterable<DppBaseResource> getBackupSecurityPinRequestsObjects(String resourceGroupName, String resourceGuardsName, Context context)
        ResourceGuardResource getById(String id)
        Response<ResourceGuardResource> getByIdWithResponse(String id, Context context)
        ResourceGuardResource getByResourceGroup(String resourceGroupName, String resourceGuardsName)
        Response<ResourceGuardResource> getByResourceGroupWithResponse(String resourceGroupName, String resourceGuardsName, Context context)
        DppBaseResource getDefaultBackupSecurityPinRequestsObject(String resourceGroupName, String resourceGuardsName, String requestName)
        Response<DppBaseResource> getDefaultBackupSecurityPinRequestsObjectWithResponse(String resourceGroupName, String resourceGuardsName, String requestName, Context context)
        DppBaseResource getDefaultDeleteProtectedItemRequestsObject(String resourceGroupName, String resourceGuardsName, String requestName)
        Response<DppBaseResource> getDefaultDeleteProtectedItemRequestsObjectWithResponse(String resourceGroupName, String resourceGuardsName, String requestName, Context context)
        DppBaseResource getDefaultDeleteResourceGuardProxyRequestsObject(String resourceGroupName, String resourceGuardsName, String requestName)
        Response<DppBaseResource> getDefaultDeleteResourceGuardProxyRequestsObjectWithResponse(String resourceGroupName, String resourceGuardsName, String requestName, Context context)
        DppBaseResource getDefaultDisableSoftDeleteRequestsObject(String resourceGroupName, String resourceGuardsName, String requestName)
        Response<DppBaseResource> getDefaultDisableSoftDeleteRequestsObjectWithResponse(String resourceGroupName, String resourceGuardsName, String requestName, Context context)
        DppBaseResource getDefaultUpdateProtectedItemRequestsObject(String resourceGroupName, String resourceGuardsName, String requestName)
        Response<DppBaseResource> getDefaultUpdateProtectedItemRequestsObjectWithResponse(String resourceGroupName, String resourceGuardsName, String requestName, Context context)
        DppBaseResource getDefaultUpdateProtectionPolicyRequestsObject(String resourceGroupName, String resourceGuardsName, String requestName)
        Response<DppBaseResource> getDefaultUpdateProtectionPolicyRequestsObjectWithResponse(String resourceGroupName, String resourceGuardsName, String requestName, Context context)
        ResourceGuardResource.DefinitionStages.Blank define(String name)
        void deleteById(String id)
        Response<Void> deleteByIdWithResponse(String id, Context context)
        void deleteByResourceGroup(String resourceGroupName, String resourceGuardsName)
        Response<Void> deleteByResourceGroupWithResponse(String resourceGroupName, String resourceGuardsName, Context context)
        PagedIterable<DppBaseResource> getDeleteProtectedItemRequestsObjects(String resourceGroupName, String resourceGuardsName)
        PagedIterable<DppBaseResource> getDeleteProtectedItemRequestsObjects(String resourceGroupName, String resourceGuardsName, Context context)
        PagedIterable<DppBaseResource> getDeleteResourceGuardProxyRequestsObjects(String resourceGroupName, String resourceGuardsName)
        PagedIterable<DppBaseResource> getDeleteResourceGuardProxyRequestsObjects(String resourceGroupName, String resourceGuardsName, Context context)
        PagedIterable<DppBaseResource> getDisableSoftDeleteRequestsObjects(String resourceGroupName, String resourceGuardsName)
        PagedIterable<DppBaseResource> getDisableSoftDeleteRequestsObjects(String resourceGroupName, String resourceGuardsName, Context context)
        PagedIterable<ResourceGuardResource> list()
        PagedIterable<ResourceGuardResource> list(Context context)
        PagedIterable<ResourceGuardResource> listByResourceGroup(String resourceGroupName)
        PagedIterable<ResourceGuardResource> listByResourceGroup(String resourceGroupName, Context context)
        PagedIterable<DppBaseResource> getUpdateProtectedItemRequestsObjects(String resourceGroupName, String resourceGuardsName)
        PagedIterable<DppBaseResource> getUpdateProtectedItemRequestsObjects(String resourceGroupName, String resourceGuardsName, Context context)
        PagedIterable<DppBaseResource> getUpdateProtectionPolicyRequestsObjects(String resourceGroupName, String resourceGuardsName)
        PagedIterable<DppBaseResource> getUpdateProtectionPolicyRequestsObjects(String resourceGroupName, String resourceGuardsName, Context context)
    }
    @Fluent
    public final class ResourceListSelectionCriteria implements JsonSerializable<ResourceListSelectionCriteria> {
        public ResourceListSelectionCriteria()
        public String objectType()
        public List<String> resourceIdentifiers()
        public Map<String, String> resourceNameOverrides()
        public ResourceListSelectionCriteria withObjectType(String objectType)
        public ResourceListSelectionCriteria withResourceIdentifiers(List<String> resourceIdentifiers)
        public ResourceListSelectionCriteria withResourceNameOverrides(Map<String, String> resourceNameOverrides)
    }
    @Immutable
    public final class ResourceMoveDetails implements JsonSerializable<ResourceMoveDetails> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        public String completionTimeUtc()
        public String operationId()
        public String sourceResourcePath()
        public String startTimeUtc()
        public String targetResourcePath()
    }
    public final class ResourceMoveState extends ExpandableStringEnum<ResourceMoveState> {
        public static final ResourceMoveState UNKNOWN = fromString("Unknown");
        public static final ResourceMoveState IN_PROGRESS = fromString("InProgress");
        public static final ResourceMoveState PREPARE_FAILED = fromString("PrepareFailed");
        public static final ResourceMoveState COMMIT_FAILED = fromString("CommitFailed");
        public static final ResourceMoveState FAILED = fromString("Failed");
        public static final ResourceMoveState PREPARE_TIMEDOUT = fromString("PrepareTimedout");
        public static final ResourceMoveState COMMIT_TIMEDOUT = fromString("CommitTimedout");
        public static final ResourceMoveState CRITICAL_FAILURE = fromString("CriticalFailure");
        public static final ResourceMoveState PARTIAL_SUCCESS = fromString("PartialSuccess");
        public static final ResourceMoveState MOVE_SUCCEEDED = fromString("MoveSucceeded");
        @Deprecated public ResourceMoveState()
        public static ResourceMoveState fromString(String name)
        public static Collection<ResourceMoveState> values()
    }
    public final class ResourcePropertiesObjectType extends ExpandableStringEnum<ResourcePropertiesObjectType> {
        public static final ResourcePropertiesObjectType DEFAULT_RESOURCE_PROPERTIES = fromString("DefaultResourceProperties");
        @Deprecated public ResourcePropertiesObjectType()
        public static ResourcePropertiesObjectType fromString(String name)
        public static Collection<ResourcePropertiesObjectType> values()
    }
    @Immutable
    public final class RestorableTimeRange implements JsonSerializable<RestorableTimeRange> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        public String endTime()
        public String objectType()
        public String startTime()
    }
    public interface RestorableTimeRanges {
        AzureBackupFindRestorableTimeRangesResponseResource find(String resourceGroupName, String vaultName, String backupInstanceName, AzureBackupFindRestorableTimeRangesRequest parameters)
        Response<AzureBackupFindRestorableTimeRangesResponseResource> findWithResponse(String resourceGroupName, String vaultName, String backupInstanceName, AzureBackupFindRestorableTimeRangesRequest parameters, Context context)
    }
    @Fluent
    public final class RestoreFilesTargetInfo extends RestoreTargetInfoBase {
        public RestoreFilesTargetInfo()
        public static RestoreFilesTargetInfo fromJson(JsonReader jsonReader) throws IOException
        @Override public String objectType()
        public TargetDetails targetDetails()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        @Override public RestoreFilesTargetInfo withRecoveryOption(RecoveryOption recoveryOption)
        @Override public RestoreFilesTargetInfo withRestoreLocation(String restoreLocation)
        public RestoreFilesTargetInfo withTargetDetails(TargetDetails targetDetails)
    }
    @Immutable
    public final class RestoreJobRecoveryPointDetails implements JsonSerializable<RestoreJobRecoveryPointDetails> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        public String recoveryPointId()
        public OffsetDateTime recoveryPointTime()
    }
    public final class RestoreSourceDataStoreType extends ExpandableStringEnum<RestoreSourceDataStoreType> {
        public static final RestoreSourceDataStoreType OPERATIONAL_STORE = fromString("OperationalStore");
        public static final RestoreSourceDataStoreType VAULT_STORE = fromString("VaultStore");
        public static final RestoreSourceDataStoreType ARCHIVE_STORE = fromString("ArchiveStore");
        @Deprecated public RestoreSourceDataStoreType()
        public static RestoreSourceDataStoreType fromString(String name)
        public static Collection<RestoreSourceDataStoreType> values()
    }
    @Fluent
    public final class RestoreTargetInfo extends RestoreTargetInfoBase {
        public RestoreTargetInfo()
        public AuthCredentials datasourceAuthCredentials()
        public Datasource datasourceInfo()
        public DatasourceSet datasourceSetInfo()
        public static RestoreTargetInfo fromJson(JsonReader jsonReader) throws IOException
        @Override public String objectType()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        public RestoreTargetInfo withDatasourceAuthCredentials(AuthCredentials datasourceAuthCredentials)
        public RestoreTargetInfo withDatasourceInfo(Datasource datasourceInfo)
        public RestoreTargetInfo withDatasourceSetInfo(DatasourceSet datasourceSetInfo)
        @Override public RestoreTargetInfo withRecoveryOption(RecoveryOption recoveryOption)
        @Override public RestoreTargetInfo withRestoreLocation(String restoreLocation)
    }
    @Fluent
    public class RestoreTargetInfoBase implements JsonSerializable<RestoreTargetInfoBase> {
        public RestoreTargetInfoBase()
        public String objectType()
        public RecoveryOption recoveryOption()
        public String restoreLocation()
        public RestoreTargetInfoBase withRecoveryOption(RecoveryOption recoveryOption)
        public RestoreTargetInfoBase withRestoreLocation(String restoreLocation)
    }
    public final class RestoreTargetLocationType extends ExpandableStringEnum<RestoreTargetLocationType> {
        public static final RestoreTargetLocationType INVALID = fromString("Invalid");
        public static final RestoreTargetLocationType AZURE_BLOBS = fromString("AzureBlobs");
        public static final RestoreTargetLocationType AZURE_FILES = fromString("AzureFiles");
        @Deprecated public RestoreTargetLocationType()
        public static RestoreTargetLocationType fromString(String name)
        public static Collection<RestoreTargetLocationType> values()
    }
    @Fluent
    public final class RetentionTag implements JsonSerializable<RetentionTag> {
        public RetentionTag()
        public String etag()
        public String id()
        public String tagName()
        public RetentionTag withTagName(String tagName)
    }
    @Fluent
    public final class ScheduleBasedBackupCriteria extends BackupCriteria {
        public ScheduleBasedBackupCriteria()
        public List<AbsoluteMarker> absoluteCriteria()
        public List<Day> daysOfMonth()
        public List<DayOfWeek> daysOfTheWeek()
        public static ScheduleBasedBackupCriteria fromJson(JsonReader jsonReader) throws IOException
        public List<Month> monthsOfYear()
        @Override public String objectType()
        public List<OffsetDateTime> scheduleTimes()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        public List<WeekNumber> weeksOfTheMonth()
        public ScheduleBasedBackupCriteria withAbsoluteCriteria(List<AbsoluteMarker> absoluteCriteria)
        public ScheduleBasedBackupCriteria withDaysOfMonth(List<Day> daysOfMonth)
        public ScheduleBasedBackupCriteria withDaysOfTheWeek(List<DayOfWeek> daysOfTheWeek)
        public ScheduleBasedBackupCriteria withMonthsOfYear(List<Month> monthsOfYear)
        public ScheduleBasedBackupCriteria withScheduleTimes(List<OffsetDateTime> scheduleTimes)
        public ScheduleBasedBackupCriteria withWeeksOfTheMonth(List<WeekNumber> weeksOfTheMonth)
    }
    @Fluent
    public final class ScheduleBasedTriggerContext extends TriggerContext {
        public ScheduleBasedTriggerContext()
        public static ScheduleBasedTriggerContext fromJson(JsonReader jsonReader) throws IOException
        @Override public String objectType()
        public BackupSchedule schedule()
        public List<TaggingCriteria> taggingCriteria()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        public ScheduleBasedTriggerContext withSchedule(BackupSchedule schedule)
        public ScheduleBasedTriggerContext withTaggingCriteria(List<TaggingCriteria> taggingCriteria)
    }
    @Fluent
    public final class SecretStoreBasedAuthCredentials extends AuthCredentials {
        public SecretStoreBasedAuthCredentials()
        public static SecretStoreBasedAuthCredentials fromJson(JsonReader jsonReader) throws IOException
        @Override public String objectType()
        public SecretStoreResource secretStoreResource()
        @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        public SecretStoreBasedAuthCredentials withSecretStoreResource(SecretStoreResource secretStoreResource)
    }
    @Fluent
    public final class SecretStoreResource implements JsonSerializable<SecretStoreResource> {
        public SecretStoreResource()
        public SecretStoreType secretStoreType()
        public String uri()
        public String value()
        public SecretStoreResource withSecretStoreType(SecretStoreType secretStoreType)
        public SecretStoreResource withUri(String uri)
        public SecretStoreResource withValue(String value)
    }
    public final class SecretStoreType extends ExpandableStringEnum<SecretStoreType> {
        public static final SecretStoreType INVALID = fromString("Invalid");
        public static final SecretStoreType AZURE_KEY_VAULT = fromString("AzureKeyVault");
        @Deprecated public SecretStoreType()
        public static SecretStoreType fromString(String name)
        public static Collection<SecretStoreType> values()
    }
    public final class SecureScoreLevel extends ExpandableStringEnum<SecureScoreLevel> {
        public static final SecureScoreLevel NONE = fromString("None");
        public static final SecureScoreLevel MINIMUM = fromString("Minimum");
        public static final SecureScoreLevel ADEQUATE = fromString("Adequate");
        public static final SecureScoreLevel MAXIMUM = fromString("Maximum");
        public static final SecureScoreLevel NOT_SUPPORTED = fromString("NotSupported");
        @Deprecated public SecureScoreLevel()
        public static SecureScoreLevel fromString(String name)
        public static Collection<SecureScoreLevel> values()
    }
    @Fluent
    public final class SecuritySettings implements JsonSerializable<SecuritySettings> {
        public SecuritySettings()
        public EncryptionSettings encryptionSettings()
        public ImmutabilitySettings immutabilitySettings()
        public SoftDeleteSettings softDeleteSettings()
        public SecuritySettings withEncryptionSettings(EncryptionSettings encryptionSettings)
        public SecuritySettings withImmutabilitySettings(ImmutabilitySettings immutabilitySettings)
        public SecuritySettings withSoftDeleteSettings(SoftDeleteSettings softDeleteSettings)
    }
    @Fluent
    public final class SoftDeleteSettings implements JsonSerializable<SoftDeleteSettings> {
        public SoftDeleteSettings()
        public Double retentionDurationInDays()
        public SoftDeleteState state()
        public SoftDeleteSettings withRetentionDurationInDays(Double retentionDurationInDays)
        public SoftDeleteSettings withState(SoftDeleteState state)
    }
    public final class SoftDeleteState extends ExpandableStringEnum<SoftDeleteState> {
        public static final SoftDeleteState OFF = fromString("Off");
        public static final SoftDeleteState ON = fromString("On");
        public static final SoftDeleteState ALWAYS_ON = fromString("AlwaysOn");
        @Deprecated public SoftDeleteState()
        public static SoftDeleteState fromString(String name)
        public static Collection<SoftDeleteState> values()
    }
    public final class SourceDataStoreType extends ExpandableStringEnum<SourceDataStoreType> {
        public static final SourceDataStoreType ARCHIVE_STORE = fromString("ArchiveStore");
        public static final SourceDataStoreType SNAPSHOT_STORE = fromString("SnapshotStore");
        public static final SourceDataStoreType OPERATIONAL_STORE = fromString("OperationalStore");
        public static final SourceDataStoreType VAULT_STORE = fromString("VaultStore");
        @Deprecated public SourceDataStoreType()
        public static SourceDataStoreType fromString(String name)
        public static Collection<SourceDataStoreType> values()
    }
    @Fluent
    public final class SourceLifeCycle implements JsonSerializable<SourceLifeCycle> {
        public SourceLifeCycle()
        public DeleteOption deleteAfter()
        public DataStoreInfoBase sourceDataStore()
        public List<TargetCopySetting> targetDataStoreCopySettings()
        public SourceLifeCycle withDeleteAfter(DeleteOption deleteAfter)
        public SourceLifeCycle withSourceDataStore(DataStoreInfoBase sourceDataStore)
        public SourceLifeCycle withTargetDataStoreCopySettings(List<TargetCopySetting> targetDataStoreCopySettings)
    }
    public final class Status extends ExpandableStringEnum<Status> {
        public static final Status CONFIGURING_PROTECTION = fromString("ConfiguringProtection");
        public static final Status CONFIGURING_PROTECTION_FAILED = fromString("ConfiguringProtectionFailed");
        public static final Status PROTECTION_CONFIGURED = fromString("ProtectionConfigured");
        public static final Status PROTECTION_STOPPED = fromString("ProtectionStopped");
        public static final Status SOFT_DELETED = fromString("SoftDeleted");
        public static final Status SOFT_DELETING = fromString("SoftDeleting");
        @Deprecated public Status()
        public static Status fromString(String name)
        public static Collection<Status> values()
    }
    @Fluent
    public final class StopProtectionRequest implements JsonSerializable<StopProtectionRequest> {
        public StopProtectionRequest()
        public List<String> resourceGuardOperationRequests()
        public StopProtectionRequest withResourceGuardOperationRequests(List<String> resourceGuardOperationRequests)
    }
    @Fluent
    public final class StorageSetting implements JsonSerializable<StorageSetting> {
        public StorageSetting()
        public StorageSettingStoreTypes datastoreType()
        public StorageSettingTypes type()
        public StorageSetting withDatastoreType(StorageSettingStoreTypes datastoreType)
        public StorageSetting withType(StorageSettingTypes type)
    }
    public final class StorageSettingStoreTypes extends ExpandableStringEnum<StorageSettingStoreTypes> {
        public static final StorageSettingStoreTypes ARCHIVE_STORE = fromString("ArchiveStore");
        public static final StorageSettingStoreTypes OPERATIONAL_STORE = fromString("OperationalStore");
        public static final StorageSettingStoreTypes VAULT_STORE = fromString("VaultStore");
        @Deprecated public StorageSettingStoreTypes()
        public static StorageSettingStoreTypes fromString(String name)
        public static Collection<StorageSettingStoreTypes> values()
    }
    public final class StorageSettingTypes extends ExpandableStringEnum<StorageSettingTypes> {
        public static final StorageSettingTypes GEO_REDUNDANT = fromString("GeoRedundant");
        public static final StorageSettingTypes LOCALLY_REDUNDANT = fromString("LocallyRedundant");
        public static final StorageSettingTypes ZONE_REDUNDANT = fromString("ZoneRedundant");
        @Deprecated public StorageSettingTypes()
        public static StorageSettingTypes fromString(String name)
        public static Collection<StorageSettingTypes> values()
    }
    @Immutable
    public final class SupportedFeature implements JsonSerializable<SupportedFeature> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        public List<String> exposureControlledFeatures()
        public String featureName()
        public FeatureSupportStatus supportStatus()
    }
    @Fluent
    public final class SuspendBackupRequest implements JsonSerializable<SuspendBackupRequest> {
        public SuspendBackupRequest()
        public List<String> resourceGuardOperationRequests()
        public SuspendBackupRequest withResourceGuardOperationRequests(List<String> resourceGuardOperationRequests)
    }
    @Fluent
    public final class SyncBackupInstanceRequest implements JsonSerializable<SyncBackupInstanceRequest> {
        public SyncBackupInstanceRequest()
        public SyncType syncType()
        public SyncBackupInstanceRequest withSyncType(SyncType syncType)
    }
    public final class SyncType extends ExpandableStringEnum<SyncType> {
        public static final SyncType DEFAULT = fromString("Default");
        public static final SyncType FORCE_RESYNC = fromString("ForceResync");
        @Deprecated public SyncType()
        public static SyncType fromString(String name)
        public static Collection<SyncType> values()
    }
    @Fluent
    public final class TaggingCriteria implements JsonSerializable<TaggingCriteria> {
        public TaggingCriteria()
        public List<BackupCriteria> criteria()
        public boolean isDefault()
        public long taggingPriority()
        public RetentionTag tagInfo()
        public TaggingCriteria withCriteria(List<BackupCriteria> criteria)
        public TaggingCriteria withIsDefault(boolean isDefault)
        public TaggingCriteria withTaggingPriority(long taggingPriority)
        public TaggingCriteria withTagInfo(RetentionTag tagInfo)
    }
    @Fluent
    public final class TargetCopySetting implements JsonSerializable<TargetCopySetting> {
        public TargetCopySetting()
        public CopyOption copyAfter()
        public DataStoreInfoBase dataStore()
        public TargetCopySetting withCopyAfter(CopyOption copyAfter)
        public TargetCopySetting withDataStore(DataStoreInfoBase dataStore)
    }
    @Fluent
    public final class TargetDetails implements JsonSerializable<TargetDetails> {
        public TargetDetails()
        public String filePrefix()
        public RestoreTargetLocationType restoreTargetLocationType()
        public String targetResourceArmId()
        public String url()
        public TargetDetails withFilePrefix(String filePrefix)
        public TargetDetails withRestoreTargetLocationType(RestoreTargetLocationType restoreTargetLocationType)
        public TargetDetails withTargetResourceArmId(String targetResourceArmId)
        public TargetDetails withUrl(String url)
    }
    @Fluent
    public final class TriggerBackupRequest implements JsonSerializable<TriggerBackupRequest> {
        public TriggerBackupRequest()
        public AdHocBackupRuleOptions backupRuleOptions()
        public TriggerBackupRequest withBackupRuleOptions(AdHocBackupRuleOptions backupRuleOptions)
    }
    @Immutable
    public class TriggerContext implements JsonSerializable<TriggerContext> {
        public TriggerContext()
        public String objectType()
    }
    @Fluent
    public final class UnlockDeleteRequest implements JsonSerializable<UnlockDeleteRequest> {
        public UnlockDeleteRequest()
        public List<String> resourceGuardOperationRequests()
        public String resourceToBeDeleted()
        public UnlockDeleteRequest withResourceGuardOperationRequests(List<String> resourceGuardOperationRequests)
        public UnlockDeleteRequest withResourceToBeDeleted(String resourceToBeDeleted)
    }
    public interface UnlockDeleteResponse {
        UnlockDeleteResponseInner innerModel()
        String unlockDeleteExpiryTime()
    }
    @Immutable
    public final class UserAssignedIdentity implements JsonSerializable<UserAssignedIdentity> {
        public UserAssignedIdentity()
        public String clientId()
        public String principalId()
    }
    @Immutable
    public final class UserFacingError implements JsonSerializable<UserFacingError> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        public String code()
        public List<UserFacingError> details()
        public InnerError innerError()
        public String message()
        public Map<String, String> properties()
        public List<String> recommendedAction()
        public Boolean isRetryable()
        public String target()
        public Boolean isUserError()
    }
    @Immutable
    public final class UserFacingWarningDetail implements JsonSerializable<UserFacingWarningDetail> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        public String resourceName()
        public UserFacingError warning()
    }
    @Fluent
    public final class ValidateCrossRegionRestoreRequestObject implements JsonSerializable<ValidateCrossRegionRestoreRequestObject> {
        public ValidateCrossRegionRestoreRequestObject()
        public CrossRegionRestoreDetails crossRegionRestoreDetails()
        public AzureBackupRestoreRequest restoreRequestObject()
        public ValidateCrossRegionRestoreRequestObject withCrossRegionRestoreDetails(CrossRegionRestoreDetails crossRegionRestoreDetails)
        public ValidateCrossRegionRestoreRequestObject withRestoreRequestObject(AzureBackupRestoreRequest restoreRequestObject)
    }
    @Fluent
    public final class ValidateForBackupRequest implements JsonSerializable<ValidateForBackupRequest> {
        public ValidateForBackupRequest()
        public BackupInstance backupInstance()
        public ValidateForBackupRequest withBackupInstance(BackupInstance backupInstance)
    }
    @Fluent
    public final class ValidateForModifyBackupRequest implements JsonSerializable<ValidateForModifyBackupRequest> {
        public ValidateForModifyBackupRequest()
        public BackupInstance backupInstance()
        public ValidateForModifyBackupRequest withBackupInstance(BackupInstance backupInstance)
    }
    @Fluent
    public final class ValidateRestoreRequestObject implements JsonSerializable<ValidateRestoreRequestObject> {
        public ValidateRestoreRequestObject()
        public AzureBackupRestoreRequest restoreRequestObject()
        public ValidateRestoreRequestObject withRestoreRequestObject(AzureBackupRestoreRequest restoreRequestObject)
    }
    public final class ValidationType extends ExpandableStringEnum<ValidationType> {
        public static final ValidationType SHALLOW_VALIDATION = fromString("ShallowValidation");
        public static final ValidationType DEEP_VALIDATION = fromString("DeepValidation");
        @Deprecated public ValidationType()
        public static ValidationType fromString(String name)
        public static Collection<ValidationType> values()
    }
    public final class WeekNumber extends ExpandableStringEnum<WeekNumber> {
        public static final WeekNumber FIRST = fromString("First");
        public static final WeekNumber FOURTH = fromString("Fourth");
        public static final WeekNumber LAST = fromString("Last");
        public static final WeekNumber SECOND = fromString("Second");
        public static final WeekNumber THIRD = fromString("Third");
        @Deprecated public WeekNumber()
        public static WeekNumber fromString(String name)
        public static Collection<WeekNumber> values()
    }
}
```
