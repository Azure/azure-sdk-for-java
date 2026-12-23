# Code snippets and samples


## AKSAssessmentOperations

- [Create](#aksassessmentoperations_create)
- [Delete](#aksassessmentoperations_delete)
- [DownloadUrl](#aksassessmentoperations_downloadurl)
- [Get](#aksassessmentoperations_get)
- [ListByParent](#aksassessmentoperations_listbyparent)

## AKSClusterOperations

- [Get](#aksclusteroperations_get)
- [ListByParent](#aksclusteroperations_listbyparent)

## AKSCostDetailOperations

- [ListByParent](#akscostdetailoperations_listbyparent)

## AKSOptionsOperations

- [Get](#aksoptionsoperations_get)
- [ListByParent](#aksoptionsoperations_listbyparent)

## AKSSummaryOperations

- [Get](#akssummaryoperations_get)
- [ListByParent](#akssummaryoperations_listbyparent)

## AssessedWebApplicationOperations

- [Get](#assessedwebapplicationoperations_get)
- [ListByParent](#assessedwebapplicationoperations_listbyparent)
### AKSAssessmentOperations_Create

```java
import com.azure.resourcemanager.migrate.aksassessments.models.AKSAssessmentProperties;
import com.azure.resourcemanager.migrate.aksassessments.models.AKSAssessmentSettings;
import com.azure.resourcemanager.migrate.aksassessments.models.AssessmentSizingCriterion;
import com.azure.resourcemanager.migrate.aksassessments.models.AzureCurrency;
import com.azure.resourcemanager.migrate.aksassessments.models.AzureOffer;
import com.azure.resourcemanager.migrate.aksassessments.models.AzureVmCategory;
import com.azure.resourcemanager.migrate.aksassessments.models.BillingSettings;
import com.azure.resourcemanager.migrate.aksassessments.models.ConsolidationType;
import com.azure.resourcemanager.migrate.aksassessments.models.EnvironmentType;
import com.azure.resourcemanager.migrate.aksassessments.models.LicensingProgram;
import com.azure.resourcemanager.migrate.aksassessments.models.Percentile;
import com.azure.resourcemanager.migrate.aksassessments.models.PerformanceData;
import com.azure.resourcemanager.migrate.aksassessments.models.PricingTier;
import com.azure.resourcemanager.migrate.aksassessments.models.SavingsOptions;
import com.azure.resourcemanager.migrate.aksassessments.models.SavingsSettings;
import com.azure.resourcemanager.migrate.aksassessments.models.Scope;
import com.azure.resourcemanager.migrate.aksassessments.models.ScopeType;
import com.azure.resourcemanager.migrate.aksassessments.models.TimeRange;
import java.time.OffsetDateTime;

/**
 * Samples for AKSAssessmentOperations Create.
 */
public final class AKSAssessmentOperationsCreateSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/AksAssessmentOperations_Create_MaximumSet_Gen.json
     */
    /**
     * Sample code: AksAssessmentOperations_Create_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void aksAssessmentOperationsCreateMaximumSet(
        com.azure.resourcemanager.migrate.aksassessments.MigrateManager manager) {
        manager.aKSAssessmentOperations()
            .define("testaksassessment")
            .withExistingAssessmentProject("rgaksAssessments", "testProject")
            .withProperties(new AKSAssessmentProperties()
                .withScope(new Scope().withScopeType(ScopeType.SERVER_GROUP_ID)
                    .withServerGroupId("this-will-be-a-valid-arm-id")
                    .withAzureResourceGraphQuery("zyhczkubwaqjqrmyithugmedmtdjxb"))
                .withSettings(new AKSAssessmentSettings().withAzureLocation("EastUS")
                    .withCurrency(AzureCurrency.USD)
                    .withScalingFactor(20.0D)
                    .withDiscountPercentage(14.0D)
                    .withSizingCriterion(AssessmentSizingCriterion.PERFORMANCE_BASED)
                    .withPerformanceData(new PerformanceData().withPercentile(Percentile.fromString("Unknown"))
                        .withTimeRange(TimeRange.DAY)
                        .withPerfDataStartTime(OffsetDateTime.parse("2025-02-14T07:09:09.242Z"))
                        .withPerfDataEndTime(OffsetDateTime.parse("2025-02-14T07:09:09.242Z")))
                    .withSavingsSettings(new SavingsSettings().withSavingsOptions(SavingsOptions.NONE)
                        .withAzureOfferCode(AzureOffer.UNKNOWN))
                    .withBillingSettings(new BillingSettings().withLicensingProgram(LicensingProgram.EA)
                        .withSubscriptionId("572C3D3F-425D-4AE8-A935-72631EADDE56"))
                    .withEnvironmentType(EnvironmentType.PRODUCTION)
                    .withCategory(AzureVmCategory.ALL)
                    .withConsolidation(ConsolidationType.FULL)
                    .withPricingTier(PricingTier.STANDARD)))
            .create();
    }
}
```

### AKSAssessmentOperations_Delete

```java
/**
 * Samples for AKSAssessmentOperations Delete.
 */
public final class AKSAssessmentOperationsDeleteSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/AksAssessmentOperations_Delete_MaximumSet_Gen.json
     */
    /**
     * Sample code: AksAssessmentOperations_Delete_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void aksAssessmentOperationsDeleteMaximumSet(
        com.azure.resourcemanager.migrate.aksassessments.MigrateManager manager) {
        manager.aKSAssessmentOperations()
            .deleteWithResponse("rgaksAssessments", "testProject", "testaksassessment",
                com.azure.core.util.Context.NONE);
    }
}
```

### AKSAssessmentOperations_DownloadUrl

```java
import com.azure.resourcemanager.migrate.aksassessments.models.DownloadUrlRequest;

/**
 * Samples for AKSAssessmentOperations DownloadUrl.
 */
public final class AKSAssessmentOperationsDownloadUrlSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/AksAssessmentOperations_DownloadUrl_MaximumSet_Gen.json
     */
    /**
     * Sample code: AksAssessmentOperations_DownloadUrl_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void aksAssessmentOperationsDownloadUrlMaximumSet(
        com.azure.resourcemanager.migrate.aksassessments.MigrateManager manager) {
        manager.aKSAssessmentOperations()
            .downloadUrl("rgaksAssessments", "testProject", "testaksassessment", new DownloadUrlRequest(),
                com.azure.core.util.Context.NONE);
    }
}
```

### AKSAssessmentOperations_Get

```java
/**
 * Samples for AKSAssessmentOperations Get.
 */
public final class AKSAssessmentOperationsGetSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/AksAssessmentOperations_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: AksAssessmentOperations_Get_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void
        aksAssessmentOperationsGetMaximumSet(com.azure.resourcemanager.migrate.aksassessments.MigrateManager manager) {
        manager.aKSAssessmentOperations()
            .getWithResponse("rgaksAssessments", "testProject", "testaksassessment", com.azure.core.util.Context.NONE);
    }
}
```

### AKSAssessmentOperations_ListByParent

```java
/**
 * Samples for AKSAssessmentOperations ListByParent.
 */
public final class AKSAssessmentOperationsListByParentSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/AksAssessmentOperations_ListByParent_MaximumSet_Gen.json
     */
    /**
     * Sample code: AksAssessmentOperations_ListByParent_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void aksAssessmentOperationsListByParentMaximumSet(
        com.azure.resourcemanager.migrate.aksassessments.MigrateManager manager) {
        manager.aKSAssessmentOperations()
            .listByParent("rgaksAssessments", "testProject", com.azure.core.util.Context.NONE);
    }
}
```

### AKSClusterOperations_Get

```java
/**
 * Samples for AKSClusterOperations Get.
 */
public final class AKSClusterOperationsGetSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/AksClusterOperations_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: AksClusterOperations_Get_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void
        aksClusterOperationsGetMaximumSet(com.azure.resourcemanager.migrate.aksassessments.MigrateManager manager) {
        manager.aKSClusterOperations()
            .getWithResponse("rgaksAssessments", "testProject", "testaksassessment", "testaksassessment-cluster",
                com.azure.core.util.Context.NONE);
    }
}
```

### AKSClusterOperations_ListByParent

```java
/**
 * Samples for AKSClusterOperations ListByParent.
 */
public final class AKSClusterOperationsListByParentSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/AksClusterOperations_ListByParent_MaximumSet_Gen.json
     */
    /**
     * Sample code: AksClusterOperations_ListByParent_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void aksClusterOperationsListByParentMaximumSet(
        com.azure.resourcemanager.migrate.aksassessments.MigrateManager manager) {
        manager.aKSClusterOperations()
            .listByParent("rgaksAssessments", "testProject", "testaksassessment", com.azure.core.util.Context.NONE);
    }
}
```

### AKSCostDetailOperations_ListByParent

```java
/**
 * Samples for AKSCostDetailOperations ListByParent.
 */
public final class AKSCostDetailOperationsListByParentSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/AksCostDetailOperations_ListByParent_MaximumSet_Gen.json
     */
    /**
     * Sample code: AksCostDetailOperations_ListByParent_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void aksCostDetailOperationsListByParentMaximumSet(
        com.azure.resourcemanager.migrate.aksassessments.MigrateManager manager) {
        manager.aKSCostDetailOperations()
            .listByParent("rgaksAssessments", "testProject", "testaksassessment", com.azure.core.util.Context.NONE);
    }
}
```

### AKSOptionsOperations_Get

```java
/**
 * Samples for AKSOptionsOperations Get.
 */
public final class AKSOptionsOperationsGetSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/AksOptionsOperations_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: AksOptionsOperations_Get_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void
        aksOptionsOperationsGetMaximumSet(com.azure.resourcemanager.migrate.aksassessments.MigrateManager manager) {
        manager.aKSOptionsOperations()
            .getWithResponse("rgaksAssessments", "testProject", "default", com.azure.core.util.Context.NONE);
    }
}
```

### AKSOptionsOperations_ListByParent

```java
/**
 * Samples for AKSOptionsOperations ListByParent.
 */
public final class AKSOptionsOperationsListByParentSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/AksOptionsOperations_ListByParent_MaximumSet_Gen.json
     */
    /**
     * Sample code: AksOptionsOperations_ListByParent_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void aksOptionsOperationsListByParentMaximumSet(
        com.azure.resourcemanager.migrate.aksassessments.MigrateManager manager) {
        manager.aKSOptionsOperations()
            .listByParent("rgaksAssessments", "testProject", com.azure.core.util.Context.NONE);
    }
}
```

### AKSSummaryOperations_Get

```java
/**
 * Samples for AKSSummaryOperations Get.
 */
public final class AKSSummaryOperationsGetSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/AksSummaryOperations_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: AksSummaryOperations_Get_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void
        aksSummaryOperationsGetMaximumSet(com.azure.resourcemanager.migrate.aksassessments.MigrateManager manager) {
        manager.aKSSummaryOperations()
            .getWithResponse("rgaksAssessments", "testProject", "testaksassessment", "AKS",
                com.azure.core.util.Context.NONE);
    }
}
```

### AKSSummaryOperations_ListByParent

```java
/**
 * Samples for AKSSummaryOperations ListByParent.
 */
public final class AKSSummaryOperationsListByParentSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/AksSummaryOperations_ListByParent_MaximumSet_Gen.json
     */
    /**
     * Sample code: AksSummaryOperations_ListByParent_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void aksSummaryOperationsListByParentMaximumSet(
        com.azure.resourcemanager.migrate.aksassessments.MigrateManager manager) {
        manager.aKSSummaryOperations()
            .listByParent("rgaksAssessments", "testProject", "testaksassessment", com.azure.core.util.Context.NONE);
    }
}
```

### AssessedWebApplicationOperations_Get

```java
/**
 * Samples for AssessedWebApplicationOperations Get.
 */
public final class AssessedWebApplicationOperationsGetSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/AssessedWebApplicationOperations_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: AssessedWebApplicationOperations_Get_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void assessedWebApplicationOperationsGetMaximumSet(
        com.azure.resourcemanager.migrate.aksassessments.MigrateManager manager) {
        manager.assessedWebApplicationOperations()
            .getWithResponse("rgaksAssessments", "testProject", "testaksassessment", "webapp",
                com.azure.core.util.Context.NONE);
    }
}
```

### AssessedWebApplicationOperations_ListByParent

```java
/**
 * Samples for AssessedWebApplicationOperations ListByParent.
 */
public final class AssessedWebApplicationOperationsListByParentSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/AssessedWebApplicationOperations_ListByParent_MaximumSet_Gen.json
     */
    /**
     * Sample code: AssessedWebApplicationOperations_ListByParent_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void assessedWebApplicationOperationsListByParentMaximumSet(
        com.azure.resourcemanager.migrate.aksassessments.MigrateManager manager) {
        manager.assessedWebApplicationOperations()
            .listByParent("rgaksAssessments", "testProject", "testaksassessment", com.azure.core.util.Context.NONE);
    }
}
```

