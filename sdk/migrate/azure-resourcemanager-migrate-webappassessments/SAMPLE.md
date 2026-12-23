# Code snippets and samples


## AssessedWebAppsV3Operations

- [Get](#assessedwebappsv3operations_get)
- [ListByParent](#assessedwebappsv3operations_listbyparent)

## WebAppAssessmentV3Operations

- [Create](#webappassessmentv3operations_create)
- [Delete](#webappassessmentv3operations_delete)
- [DownloadUrl](#webappassessmentv3operations_downloadurl)
- [Get](#webappassessmentv3operations_get)
- [ListByParent](#webappassessmentv3operations_listbyparent)

## WebAppAssessmentV3SummaryOperations

- [Get](#webappassessmentv3summaryoperations_get)
- [ListByParent](#webappassessmentv3summaryoperations_listbyparent)

## WebAppGraphAssessmentOptionsOperations

- [Get](#webappgraphassessmentoptionsoperations_get)
- [ListByParent](#webappgraphassessmentoptionsoperations_listbyparent)

## WebAppServicePlansOperations

- [Get](#webappserviceplansoperations_get)
- [ListByParent](#webappserviceplansoperations_listbyparent)
### AssessedWebAppsV3Operations_Get

```java
/**
 * Samples for AssessedWebAppsV3Operations Get.
 */
public final class AssessedWebAppsV3OperationsGetSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/AssessedWebAppsV3Operations_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: AssessedWebAppsV3Operations_Get_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void assessedWebAppsV3OperationsGetMaximumSet(
        com.azure.resourcemanager.migrate.webappassessments.MigrateManager manager) {
        manager.assessedWebAppsV3Operations()
            .getWithResponse("rgwebAppAssessments", "contosoProject", "assessmentName", "webapp1",
                com.azure.core.util.Context.NONE);
    }
}
```

### AssessedWebAppsV3Operations_ListByParent

```java
/**
 * Samples for AssessedWebAppsV3Operations ListByParent.
 */
public final class AssessedWebAppsV3OperationsListByParentSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/AssessedWebAppsV3Operations_ListByParent_MaximumSet_Gen.json
     */
    /**
     * Sample code: AssessedWebAppsV3Operations_ListByParent_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void assessedWebAppsV3OperationsListByParentMaximumSet(
        com.azure.resourcemanager.migrate.webappassessments.MigrateManager manager) {
        manager.assessedWebAppsV3Operations()
            .listByParent("rgwebAppAssessments", "contosoProject", "assessmentName", com.azure.core.util.Context.NONE);
    }
}
```

### WebAppAssessmentV3Operations_Create

```java
import com.azure.resourcemanager.migrate.webappassessments.models.AppSvcContainerSettings;
import com.azure.resourcemanager.migrate.webappassessments.models.AppSvcNativeSettings;
import com.azure.resourcemanager.migrate.webappassessments.models.AssessmentDetails;
import com.azure.resourcemanager.migrate.webappassessments.models.AssessmentSizingCriterion;
import com.azure.resourcemanager.migrate.webappassessments.models.AzureCurrency;
import com.azure.resourcemanager.migrate.webappassessments.models.AzureOffer;
import com.azure.resourcemanager.migrate.webappassessments.models.AzureSecurityOfferingType;
import com.azure.resourcemanager.migrate.webappassessments.models.BillingSettings;
import com.azure.resourcemanager.migrate.webappassessments.models.EnvironmentType;
import com.azure.resourcemanager.migrate.webappassessments.models.LicensingProgram;
import com.azure.resourcemanager.migrate.webappassessments.models.Percentile;
import com.azure.resourcemanager.migrate.webappassessments.models.PerformanceData;
import com.azure.resourcemanager.migrate.webappassessments.models.SavingsOptions;
import com.azure.resourcemanager.migrate.webappassessments.models.SavingsSettings;
import com.azure.resourcemanager.migrate.webappassessments.models.Scope;
import com.azure.resourcemanager.migrate.webappassessments.models.ScopeType;
import com.azure.resourcemanager.migrate.webappassessments.models.TimeRange;
import com.azure.resourcemanager.migrate.webappassessments.models.WebAppAssessmentSettings;
import com.azure.resourcemanager.migrate.webappassessments.models.WebAppAssessmentV3Properties;
import java.time.OffsetDateTime;

/**
 * Samples for WebAppAssessmentV3Operations Create.
 */
public final class WebAppAssessmentV3OperationsCreateSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/WebAppAssessmentV3Operations_Create_MaximumSet_Gen.json
     */
    /**
     * Sample code: WebAppAssessmentV3Operations_Create_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void webAppAssessmentV3OperationsCreateMaximumSet(
        com.azure.resourcemanager.migrate.webappassessments.MigrateManager manager) {
        manager.webAppAssessmentV3Operations()
            .define("assessmentName")
            .withExistingAssessmentProject("rgwebAppAssessments", "contosoProject")
            .withProperties(new WebAppAssessmentV3Properties()
                .withScope(new Scope().withScopeType(ScopeType.SERVER_GROUP_ID)
                    .withServerGroupId("sxwigkygd")
                    .withAzureResourceGraphQuery("mjonozzzflcglhdb"))
                .withSettings(new WebAppAssessmentSettings().withAzureLocation("khzvggbrcnpkzrqdtvvyytc")
                    .withCurrency(AzureCurrency.UNKNOWN)
                    .withScalingFactor(6.0D)
                    .withDiscountPercentage(12.0D)
                    .withSizingCriterion(AssessmentSizingCriterion.PERFORMANCE_BASED)
                    .withPerformanceData(new PerformanceData().withPercentile(Percentile.fromString("Unknown"))
                        .withTimeRange(TimeRange.DAY)
                        .withPerfDataStartTime(OffsetDateTime.parse("2025-02-21T06:18:34.789Z"))
                        .withPerfDataEndTime(OffsetDateTime.parse("2025-02-21T06:18:34.789Z")))
                    .withSavingsSettings(new SavingsSettings().withSavingsOptions(SavingsOptions.NONE)
                        .withAzureOfferCode(AzureOffer.UNKNOWN))
                    .withBillingSettings(new BillingSettings().withLicensingProgram(LicensingProgram.RETAIL)
                        .withSubscriptionId("lakvxkjeqpajer"))
                    .withEnvironmentType(EnvironmentType.PRODUCTION)
                    .withAppSvcNativeSettings(new AppSvcNativeSettings().withIsolationRequired(true))
                    .withAppSvcContainerSettings(new AppSvcContainerSettings().withIsolationRequired(true))
                    .withAzureSecurityOfferingType(AzureSecurityOfferingType.NO))
                .withDetails(new AssessmentDetails())
                .withFallbackMachineAssessmentArmId("gfjcubgnh"))
            .create();
    }
}
```

### WebAppAssessmentV3Operations_Delete

```java
/**
 * Samples for WebAppAssessmentV3Operations Delete.
 */
public final class WebAppAssessmentV3OperationsDeleteSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/WebAppAssessmentV3Operations_Delete_MaximumSet_Gen.json
     */
    /**
     * Sample code: WebAppAssessmentV3Operations_Delete_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void webAppAssessmentV3OperationsDeleteMaximumSet(
        com.azure.resourcemanager.migrate.webappassessments.MigrateManager manager) {
        manager.webAppAssessmentV3Operations()
            .deleteWithResponse("rgwebAppAssessments", "contosoProject", "assessmentName",
                com.azure.core.util.Context.NONE);
    }
}
```

### WebAppAssessmentV3Operations_DownloadUrl

```java
import com.azure.resourcemanager.migrate.webappassessments.models.DownloadUrlRequest;

/**
 * Samples for WebAppAssessmentV3Operations DownloadUrl.
 */
public final class WebAppAssessmentV3OperationsDownloadUrlSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/WebAppAssessmentV3Operations_DownloadUrl_MaximumSet_Gen.json
     */
    /**
     * Sample code: WebAppAssessmentV3Operations_DownloadUrl_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void webAppAssessmentV3OperationsDownloadUrlMaximumSet(
        com.azure.resourcemanager.migrate.webappassessments.MigrateManager manager) {
        manager.webAppAssessmentV3Operations()
            .downloadUrl("rgwebAppAssessments", "contosoProject", "assessmentName", new DownloadUrlRequest(),
                com.azure.core.util.Context.NONE);
    }
}
```

### WebAppAssessmentV3Operations_Get

```java
/**
 * Samples for WebAppAssessmentV3Operations Get.
 */
public final class WebAppAssessmentV3OperationsGetSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/WebAppAssessmentV3Operations_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: WebAppAssessmentV3Operations_Get_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void webAppAssessmentV3OperationsGetMaximumSet(
        com.azure.resourcemanager.migrate.webappassessments.MigrateManager manager) {
        manager.webAppAssessmentV3Operations()
            .getWithResponse("rgwebAppAssessments", "contosoProject", "assessmentName",
                com.azure.core.util.Context.NONE);
    }
}
```

### WebAppAssessmentV3Operations_ListByParent

```java
/**
 * Samples for WebAppAssessmentV3Operations ListByParent.
 */
public final class WebAppAssessmentV3OperationsListByParentSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/WebAppAssessmentV3Operations_ListByParent_MaximumSet_Gen.json
     */
    /**
     * Sample code: WebAppAssessmentV3Operations_ListByParent_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void webAppAssessmentV3OperationsListByParentMaximumSet(
        com.azure.resourcemanager.migrate.webappassessments.MigrateManager manager) {
        manager.webAppAssessmentV3Operations()
            .listByParent("rgwebAppAssessments", "contosoProject", com.azure.core.util.Context.NONE);
    }
}
```

### WebAppAssessmentV3SummaryOperations_Get

```java
/**
 * Samples for WebAppAssessmentV3SummaryOperations Get.
 */
public final class WebAppAssessmentV3SummaryOperationsGetSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/WebAppAssessmentV3SummaryOperations_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: WebAppAssessmentV3SummaryOperations_Get_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void webAppAssessmentV3SummaryOperationsGetMaximumSet(
        com.azure.resourcemanager.migrate.webappassessments.MigrateManager manager) {
        manager.webAppAssessmentV3SummaryOperations()
            .getWithResponse("rgwebAppAssessments", "contosoProject", "assessmentName", "PaaSPreferred",
                com.azure.core.util.Context.NONE);
    }
}
```

### WebAppAssessmentV3SummaryOperations_ListByParent

```java
/**
 * Samples for WebAppAssessmentV3SummaryOperations ListByParent.
 */
public final class WebAppAssessmentV3SummaryOperationsListByParentSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/WebAppAssessmentV3SummaryOperations_ListByParent_MaximumSet_Gen.json
     */
    /**
     * Sample code: WebAppAssessmentV3SummaryOperations_ListByParent_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void webAppAssessmentV3SummaryOperationsListByParentMaximumSet(
        com.azure.resourcemanager.migrate.webappassessments.MigrateManager manager) {
        manager.webAppAssessmentV3SummaryOperations()
            .listByParent("rgwebAppAssessments", "contosoProject", "assessmentName", com.azure.core.util.Context.NONE);
    }
}
```

### WebAppGraphAssessmentOptionsOperations_Get

```java
/**
 * Samples for WebAppGraphAssessmentOptionsOperations Get.
 */
public final class WebAppGraphAssessmentOptionsOperationsGetSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/WebAppGraphAssessmentOptionsOperations_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: WebAppGraphAssessmentOptionsOperations_Get_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void webAppGraphAssessmentOptionsOperationsGetMaximumSet(
        com.azure.resourcemanager.migrate.webappassessments.MigrateManager manager) {
        manager.webAppGraphAssessmentOptionsOperations()
            .getWithResponse("rgwebAppAssessments", "contosoProject", com.azure.core.util.Context.NONE);
    }
}
```

### WebAppGraphAssessmentOptionsOperations_ListByParent

```java
/**
 * Samples for WebAppGraphAssessmentOptionsOperations ListByParent.
 */
public final class WebAppGraphAssessmentOptionsOperationsListByParentSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/WebAppGraphAssessmentOptionsOperations_ListByParent_MaximumSet_Gen.json
     */
    /**
     * Sample code: WebAppGraphAssessmentOptionsOperations_ListByParent_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void webAppGraphAssessmentOptionsOperationsListByParentMaximumSet(
        com.azure.resourcemanager.migrate.webappassessments.MigrateManager manager) {
        manager.webAppGraphAssessmentOptionsOperations()
            .listByParent("rgwebAppAssessments", "contosoProject", com.azure.core.util.Context.NONE);
    }
}
```

### WebAppServicePlansOperations_Get

```java
/**
 * Samples for WebAppServicePlansOperations Get.
 */
public final class WebAppServicePlansOperationsGetSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/WebAppServicePlansOperations_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: WebAppServicePlansOperations_Get_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void webAppServicePlansOperationsGetMaximumSet(
        com.azure.resourcemanager.migrate.webappassessments.MigrateManager manager) {
        manager.webAppServicePlansOperations()
            .getWithResponse("rgwebAppAssessments", "contosoProject", "assessmentName", "sp1",
                com.azure.core.util.Context.NONE);
    }
}
```

### WebAppServicePlansOperations_ListByParent

```java
/**
 * Samples for WebAppServicePlansOperations ListByParent.
 */
public final class WebAppServicePlansOperationsListByParentSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/WebAppServicePlansOperations_ListByParent_MaximumSet_Gen.json
     */
    /**
     * Sample code: WebAppServicePlansOperations_ListByParent_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void webAppServicePlansOperationsListByParentMaximumSet(
        com.azure.resourcemanager.migrate.webappassessments.MigrateManager manager) {
        manager.webAppServicePlansOperations()
            .listByParent("rgwebAppAssessments", "contosoProject", "assessmentName", com.azure.core.util.Context.NONE);
    }
}
```

