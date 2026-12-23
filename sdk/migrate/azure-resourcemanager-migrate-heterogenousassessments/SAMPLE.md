# Code snippets and samples


## HeterogeneousAssessmentOperations

- [Create](#heterogeneousassessmentoperations_create)
- [Delete](#heterogeneousassessmentoperations_delete)
- [Get](#heterogeneousassessmentoperations_get)
- [ListByParent](#heterogeneousassessmentoperations_listbyparent)

## HeterogeneousAssessmentSummaryOperations

- [Get](#heterogeneousassessmentsummaryoperations_get)
- [ListByParent](#heterogeneousassessmentsummaryoperations_listbyparent)
### HeterogeneousAssessmentOperations_Create

```java
import com.azure.resourcemanager.migrate.heterogenousassessments.models.HeterogeneousAssessmentProperties;
import java.util.Arrays;

/**
 * Samples for HeterogeneousAssessmentOperations Create.
 */
public final class HeterogeneousAssessmentOperationsCreateSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/HeterogeneousAssessmentOperations_Create_MaximumSet_Gen.json
     */
    /**
     * Sample code: HeterogeneousAssessmentOperations_Create.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void heterogeneousAssessmentOperationsCreate(
        com.azure.resourcemanager.migrate.heterogenousassessments.MigrateManager manager) {
        manager.heterogeneousAssessmentOperations()
            .define("assessmentName")
            .withExistingAssessmentProject("rgheterogeneousAssessments", "contosoProject")
            .withProperties(
                new HeterogeneousAssessmentProperties().withAssessmentArmIds(Arrays.asList("gartykxgfvqccfs")))
            .create();
    }
}
```

### HeterogeneousAssessmentOperations_Delete

```java
/**
 * Samples for HeterogeneousAssessmentOperations Delete.
 */
public final class HeterogeneousAssessmentOperationsDeleteSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/HeterogeneousAssessmentOperations_Delete_MaximumSet_Gen.json
     */
    /**
     * Sample code: HeterogeneousAssessmentOperations_Delete.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void heterogeneousAssessmentOperationsDelete(
        com.azure.resourcemanager.migrate.heterogenousassessments.MigrateManager manager) {
        manager.heterogeneousAssessmentOperations()
            .deleteWithResponse("rgheterogeneousAssessments", "contosoProject", "assessmentName",
                com.azure.core.util.Context.NONE);
    }
}
```

### HeterogeneousAssessmentOperations_Get

```java
/**
 * Samples for HeterogeneousAssessmentOperations Get.
 */
public final class HeterogeneousAssessmentOperationsGetSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/HeterogeneousAssessmentOperations_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: HeterogeneousAssessmentOperations_Get.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void heterogeneousAssessmentOperationsGet(
        com.azure.resourcemanager.migrate.heterogenousassessments.MigrateManager manager) {
        manager.heterogeneousAssessmentOperations()
            .getWithResponse("rgheterogeneousAssessments", "contosoProject", "assessmentName",
                com.azure.core.util.Context.NONE);
    }
}
```

### HeterogeneousAssessmentOperations_ListByParent

```java
/**
 * Samples for HeterogeneousAssessmentOperations ListByParent.
 */
public final class HeterogeneousAssessmentOperationsListByParentSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/HeterogeneousAssessmentOperations_ListByParent_MaximumSet_Gen.json
     */
    /**
     * Sample code: HeterogeneousAssessmentOperations_ListByParent.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void heterogeneousAssessmentOperationsListByParent(
        com.azure.resourcemanager.migrate.heterogenousassessments.MigrateManager manager) {
        manager.heterogeneousAssessmentOperations()
            .listByParent("rgheterogeneousAssessments", "contosoProject", com.azure.core.util.Context.NONE);
    }
}
```

### HeterogeneousAssessmentSummaryOperations_Get

```java
/**
 * Samples for HeterogeneousAssessmentSummaryOperations Get.
 */
public final class HeterogeneousAssessmentSummaryOperationsGetSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/HeterogeneousAssessmentSummaryOperations_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: HeterogeneousAssessmentSummaryOperations_Get.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void heterogeneousAssessmentSummaryOperationsGet(
        com.azure.resourcemanager.migrate.heterogenousassessments.MigrateManager manager) {
        manager.heterogeneousAssessmentSummaryOperations()
            .getWithResponse("rgheterogeneousAssessments", "contosoProject", "assessmentName", "PaaSPreferred",
                com.azure.core.util.Context.NONE);
    }
}
```

### HeterogeneousAssessmentSummaryOperations_ListByParent

```java
/**
 * Samples for HeterogeneousAssessmentSummaryOperations ListByParent.
 */
public final class HeterogeneousAssessmentSummaryOperationsListByParentSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/HeterogeneousAssessmentSummaryOperations_ListByParent_MaximumSet_Gen.json
     */
    /**
     * Sample code: HeterogeneousAssessmentSummaryOperations_ListByParent.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void heterogeneousAssessmentSummaryOperationsListByParent(
        com.azure.resourcemanager.migrate.heterogenousassessments.MigrateManager manager) {
        manager.heterogeneousAssessmentSummaryOperations()
            .listByParent("rgheterogeneousAssessments", "contosoProject", "assessmentName",
                com.azure.core.util.Context.NONE);
    }
}
```

