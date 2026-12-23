# Code snippets and samples


## AvsAssessedMachinesV2Operations

- [Get](#avsassessedmachinesv2operations_get)
- [ListByParent](#avsassessedmachinesv2operations_listbyparent)

## AvsAssessmentV2SummaryOperations

- [Get](#avsassessmentv2summaryoperations_get)
- [ListByParent](#avsassessmentv2summaryoperations_listbyparent)

## AvsAssessmentsV2Operations

- [Create](#avsassessmentsv2operations_create)
- [Delete](#avsassessmentsv2operations_delete)
- [DownloadUrl](#avsassessmentsv2operations_downloadurl)
- [Get](#avsassessmentsv2operations_get)
- [ListByParent](#avsassessmentsv2operations_listbyparent)

## AvsGraphAssessmentOptionsOperations

- [Get](#avsgraphassessmentoptionsoperations_get)
- [ListByParent](#avsgraphassessmentoptionsoperations_listbyparent)
### AvsAssessedMachinesV2Operations_Get

```java
/**
 * Samples for AvsAssessedMachinesV2Operations Get.
 */
public final class AvsAssessedMachinesV2OperationsGetSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/AvsAssessedMachinesV2Operations_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: AvsAssessedMachinesV2Operations_Get_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void avsAssessedMachinesV2OperationsGetMaximumSet(
        com.azure.resourcemanager.migrate.avsassessments.MigrateManager manager) {
        manager.avsAssessedMachinesV2Operations()
            .getWithResponse("rgavsAssessments", "contosoProject", "assessmentName", "machine1",
                com.azure.core.util.Context.NONE);
    }
}
```

### AvsAssessedMachinesV2Operations_ListByParent

```java
/**
 * Samples for AvsAssessedMachinesV2Operations ListByParent.
 */
public final class AvsAssessedMachinesV2OperationsListByParentSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/AvsAssessedMachinesV2Operations_ListByParent_MaximumSet_Gen.json
     */
    /**
     * Sample code: AvsAssessedMachinesV2Operations_ListByParent_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void avsAssessedMachinesV2OperationsListByParentMaximumSet(
        com.azure.resourcemanager.migrate.avsassessments.MigrateManager manager) {
        manager.avsAssessedMachinesV2Operations()
            .listByParent("rgavsAssessments", "contosoProject", "assessmentName", "ozyotnnfedxreohjtgfqxmefn", 26,
                "vhdrqptyyromhgz", 7, com.azure.core.util.Context.NONE);
    }
}
```

### AvsAssessmentV2SummaryOperations_Get

```java
/**
 * Samples for AvsAssessmentV2SummaryOperations Get.
 */
public final class AvsAssessmentV2SummaryOperationsGetSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/AvsAssessmentV2SummaryOperations_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: AvsAssessmentV2SummaryOperations_Get_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void avsAssessmentV2SummaryOperationsGetMaximumSet(
        com.azure.resourcemanager.migrate.avsassessments.MigrateManager manager) {
        manager.avsAssessmentV2SummaryOperations()
            .getWithResponse("rgavsAssessments", "contosoProject", "assessmentName", "PaaSPreferred",
                com.azure.core.util.Context.NONE);
    }
}
```

### AvsAssessmentV2SummaryOperations_ListByParent

```java
/**
 * Samples for AvsAssessmentV2SummaryOperations ListByParent.
 */
public final class AvsAssessmentV2SummaryOperationsListByParentSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/AvsAssessmentV2SummaryOperations_ListByParent_MaximumSet_Gen.json
     */
    /**
     * Sample code: AvsAssessmentV2SummaryOperations_ListByParent_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void avsAssessmentV2SummaryOperationsListByParentMaximumSet(
        com.azure.resourcemanager.migrate.avsassessments.MigrateManager manager) {
        manager.avsAssessmentV2SummaryOperations()
            .listByParent("rgavsAssessments", "contosoProject", "assessmentName", com.azure.core.util.Context.NONE);
    }
}
```

### AvsAssessmentsV2Operations_Create

```java
import com.azure.resourcemanager.migrate.avsassessments.models.AssessmentDetails;
import com.azure.resourcemanager.migrate.avsassessments.models.AssessmentSizingCriterion;
import com.azure.resourcemanager.migrate.avsassessments.models.AvsAssessmentPropertiesV2;
import com.azure.resourcemanager.migrate.avsassessments.models.AvsAssessmentScenario;
import com.azure.resourcemanager.migrate.avsassessments.models.AvsAssessmentSettings;
import com.azure.resourcemanager.migrate.avsassessments.models.AzureAvsNodeType;
import com.azure.resourcemanager.migrate.avsassessments.models.AzureCurrency;
import com.azure.resourcemanager.migrate.avsassessments.models.AzureOffer;
import com.azure.resourcemanager.migrate.avsassessments.models.BillingSettings;
import com.azure.resourcemanager.migrate.avsassessments.models.EnvironmentType;
import com.azure.resourcemanager.migrate.avsassessments.models.ExternalStorageType;
import com.azure.resourcemanager.migrate.avsassessments.models.FttAndRaidLevel;
import com.azure.resourcemanager.migrate.avsassessments.models.LicensingProgram;
import com.azure.resourcemanager.migrate.avsassessments.models.Percentile;
import com.azure.resourcemanager.migrate.avsassessments.models.PerformanceData;
import com.azure.resourcemanager.migrate.avsassessments.models.SavingsOptions;
import com.azure.resourcemanager.migrate.avsassessments.models.SavingsSettings;
import com.azure.resourcemanager.migrate.avsassessments.models.Scope;
import com.azure.resourcemanager.migrate.avsassessments.models.ScopeType;
import com.azure.resourcemanager.migrate.avsassessments.models.TimeRange;
import java.time.OffsetDateTime;
import java.util.Arrays;

/**
 * Samples for AvsAssessmentsV2Operations Create.
 */
public final class AvsAssessmentsV2OperationsCreateSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/AvsAssessmentsV2Operations_Create_MaximumSet_Gen.json
     */
    /**
     * Sample code: AvsAssessmentsV2Operations_Create_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void avsAssessmentsV2OperationsCreateMaximumSet(
        com.azure.resourcemanager.migrate.avsassessments.MigrateManager manager) {
        manager.avsAssessmentsV2Operations()
            .define("assessmentName")
            .withExistingAssessmentProject("rgavsAssessments", "contosoProject")
            .withProperties(new AvsAssessmentPropertiesV2()
                .withScope(new Scope().withScopeType(ScopeType.SERVER_GROUP_ID)
                    .withServerGroupId("fxonspfmzfuiaepr")
                    .withAzureResourceGraphQuery("ylnfwgptlyzwzkotmunbx"))
                .withSettings(new AvsAssessmentSettings().withAzureLocation("actuloeieva")
                    .withCurrency(AzureCurrency.UNKNOWN)
                    .withScalingFactor(28.0D)
                    .withDiscountPercentage(27.0D)
                    .withSizingCriterion(AssessmentSizingCriterion.PERFORMANCE_BASED)
                    .withPerformanceData(new PerformanceData().withPercentile(Percentile.fromString("Unknown"))
                        .withTimeRange(TimeRange.DAY)
                        .withPerfDataStartTime(OffsetDateTime.parse("2025-02-21T05:36:34.751Z"))
                        .withPerfDataEndTime(OffsetDateTime.parse("2025-02-21T05:36:34.751Z")))
                    .withSavingsSettings(new SavingsSettings().withSavingsOptions(SavingsOptions.NONE)
                        .withAzureOfferCode(AzureOffer.UNKNOWN))
                    .withBillingSettings(new BillingSettings().withLicensingProgram(LicensingProgram.RETAIL)
                        .withSubscriptionId("xvtuenxmmjuqlhgmvev"))
                    .withEnvironmentType(EnvironmentType.PRODUCTION)
                    .withFailuresToTolerateAndRaidLevelList(Arrays.asList(FttAndRaidLevel.UNKNOWN))
                    .withVcpuOversubscription(25.0D)
                    .withNodeTypes(Arrays.asList(AzureAvsNodeType.UNKNOWN))
                    .withAvsAssessmentScenario(AvsAssessmentScenario.UNKNOWN)
                    .withExternalStorageTypes(Arrays.asList(ExternalStorageType.UNKNOWN))
                    .withCpuHeadroom(27.0D)
                    .withIsVcfByolEnabled(true)
                    .withMemOvercommit(11.0D)
                    .withDedupeCompression(26.0D)
                    .withIsStretchClusterEnabled(true))
                .withDetails(new AssessmentDetails())
                .withFallbackMachineAssessmentArmId("tpjvxfcyxsgngqdxyrrfh"))
            .create();
    }
}
```

### AvsAssessmentsV2Operations_Delete

```java
/**
 * Samples for AvsAssessmentsV2Operations Delete.
 */
public final class AvsAssessmentsV2OperationsDeleteSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/AvsAssessmentsV2Operations_Delete_MaximumSet_Gen.json
     */
    /**
     * Sample code: AvsAssessmentsV2Operations_Delete_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void avsAssessmentsV2OperationsDeleteMaximumSet(
        com.azure.resourcemanager.migrate.avsassessments.MigrateManager manager) {
        manager.avsAssessmentsV2Operations()
            .deleteWithResponse("rgavsAssessments", "contosoProject", "assessmentName",
                com.azure.core.util.Context.NONE);
    }
}
```

### AvsAssessmentsV2Operations_DownloadUrl

```java
import com.azure.resourcemanager.migrate.avsassessments.models.DownloadUrlRequest;

/**
 * Samples for AvsAssessmentsV2Operations DownloadUrl.
 */
public final class AvsAssessmentsV2OperationsDownloadUrlSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/AvsAssessmentsV2Operations_DownloadUrl_MaximumSet_Gen.json
     */
    /**
     * Sample code: Get download URL for the assessment report.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void
        getDownloadURLForTheAssessmentReport(com.azure.resourcemanager.migrate.avsassessments.MigrateManager manager) {
        manager.avsAssessmentsV2Operations()
            .downloadUrl("rgavsAssessments", "contosoProject", "assessmentName", new DownloadUrlRequest(),
                com.azure.core.util.Context.NONE);
    }
}
```

### AvsAssessmentsV2Operations_Get

```java
/**
 * Samples for AvsAssessmentsV2Operations Get.
 */
public final class AvsAssessmentsV2OperationsGetSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/AvsAssessmentsV2Operations_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: AvsAssessmentsV2Operations_Get_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void avsAssessmentsV2OperationsGetMaximumSet(
        com.azure.resourcemanager.migrate.avsassessments.MigrateManager manager) {
        manager.avsAssessmentsV2Operations()
            .getWithResponse("rgavsAssessments", "contosoProject", "assessmentName", com.azure.core.util.Context.NONE);
    }
}
```

### AvsAssessmentsV2Operations_ListByParent

```java
/**
 * Samples for AvsAssessmentsV2Operations ListByParent.
 */
public final class AvsAssessmentsV2OperationsListByParentSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/AvsAssessmentsV2Operations_ListByParent_MaximumSet_Gen.json
     */
    /**
     * Sample code: AvsAssessmentsV2Operations_ListByParent_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void avsAssessmentsV2OperationsListByParentMaximumSet(
        com.azure.resourcemanager.migrate.avsassessments.MigrateManager manager) {
        manager.avsAssessmentsV2Operations()
            .listByParent("rgavsAssessments", "contosoProject", com.azure.core.util.Context.NONE);
    }
}
```

### AvsGraphAssessmentOptionsOperations_Get

```java
/**
 * Samples for AvsGraphAssessmentOptionsOperations Get.
 */
public final class AvsGraphAssessmentOptionsOperationsGetSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/AvsGraphAssessmentOptionsOperations_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: AvsGraphAssessmentOptionsOperations_Get_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void avsGraphAssessmentOptionsOperationsGetMaximumSet(
        com.azure.resourcemanager.migrate.avsassessments.MigrateManager manager) {
        manager.avsGraphAssessmentOptionsOperations()
            .getWithResponse("rgavsAssessments", "contosoProject", com.azure.core.util.Context.NONE);
    }
}
```

### AvsGraphAssessmentOptionsOperations_ListByParent

```java
/**
 * Samples for AvsGraphAssessmentOptionsOperations ListByParent.
 */
public final class AvsGraphAssessmentOptionsOperationsListByParentSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/AvsGraphAssessmentOptionsOperations_ListByParent_MaximumSet_Gen.json
     */
    /**
     * Sample code: AvsGraphAssessmentOptionsOperations_ListByParent_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void avsGraphAssessmentOptionsOperationsListByParentMaximumSet(
        com.azure.resourcemanager.migrate.avsassessments.MigrateManager manager) {
        manager.avsGraphAssessmentOptionsOperations()
            .listByParent("rgavsAssessments", "contosoProject", com.azure.core.util.Context.NONE);
    }
}
```

