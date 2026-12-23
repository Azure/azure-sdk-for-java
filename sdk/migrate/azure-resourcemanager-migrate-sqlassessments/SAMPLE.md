# Code snippets and samples


## AssessedSqlDatabaseV3Operations

- [Get](#assessedsqldatabasev3operations_get)
- [ListByParent](#assessedsqldatabasev3operations_listbyparent)

## AssessedSqlInstanceV3Operations

- [Get](#assessedsqlinstancev3operations_get)
- [ListByParent](#assessedsqlinstancev3operations_listbyparent)

## AssessedSqlMachinesV3Operations

- [Get](#assessedsqlmachinesv3operations_get)
- [ListByParent](#assessedsqlmachinesv3operations_listbyparent)

## SqlAssessmentV3Operations

- [Create](#sqlassessmentv3operations_create)
- [Delete](#sqlassessmentv3operations_delete)
- [DownloadUrl](#sqlassessmentv3operations_downloadurl)
- [Get](#sqlassessmentv3operations_get)
- [ListByParent](#sqlassessmentv3operations_listbyparent)

## SqlAssessmentV3SummaryOperations

- [Get](#sqlassessmentv3summaryoperations_get)
- [ListByParent](#sqlassessmentv3summaryoperations_listbyparent)

## SqlGraphAssessmentOptionsOperations

- [Get](#sqlgraphassessmentoptionsoperations_get)
- [ListByParent](#sqlgraphassessmentoptionsoperations_listbyparent)
### AssessedSqlDatabaseV3Operations_Get

```java
/**
 * Samples for AssessedSqlDatabaseV3Operations Get.
 */
public final class AssessedSqlDatabaseV3OperationsGetSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/AssessedSqlDatabaseV3Operations_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: AssessedSqlDatabaseV3Operations_Get.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void
        assessedSqlDatabaseV3OperationsGet(com.azure.resourcemanager.migrate.sqlassessments.MigrateManager manager) {
        manager.assessedSqlDatabaseV3Operations()
            .getWithResponse("rgsqlAssessments", "contosoProject", "assessmentName", "db1",
                com.azure.core.util.Context.NONE);
    }
}
```

### AssessedSqlDatabaseV3Operations_ListByParent

```java
/**
 * Samples for AssessedSqlDatabaseV3Operations ListByParent.
 */
public final class AssessedSqlDatabaseV3OperationsListByParentSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/AssessedSqlDatabaseV3Operations_ListByParent_MaximumSet_Gen.json
     */
    /**
     * Sample code: AssessedSqlDatabaseV3Operations_ListByParent.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void assessedSqlDatabaseV3OperationsListByParent(
        com.azure.resourcemanager.migrate.sqlassessments.MigrateManager manager) {
        manager.assessedSqlDatabaseV3Operations()
            .listByParent("rgsqlAssessments", "contosoProject", "assessmentName", "cbywgnphlxhqdkrnzgylmumtbtbocx", 11,
                "ahjkwi", 11, com.azure.core.util.Context.NONE);
    }
}
```

### AssessedSqlInstanceV3Operations_Get

```java
/**
 * Samples for AssessedSqlInstanceV3Operations Get.
 */
public final class AssessedSqlInstanceV3OperationsGetSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/AssessedSqlInstanceV3Operations_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: AssessedSqlInstanceV3Operations_Get.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void
        assessedSqlInstanceV3OperationsGet(com.azure.resourcemanager.migrate.sqlassessments.MigrateManager manager) {
        manager.assessedSqlInstanceV3Operations()
            .getWithResponse("rgsqlAssessments", "contosoProject", "assessmentName", "sql1",
                com.azure.core.util.Context.NONE);
    }
}
```

### AssessedSqlInstanceV3Operations_ListByParent

```java
/**
 * Samples for AssessedSqlInstanceV3Operations ListByParent.
 */
public final class AssessedSqlInstanceV3OperationsListByParentSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/AssessedSqlInstanceV3Operations_ListByParent_MaximumSet_Gen.json
     */
    /**
     * Sample code: AssessedSqlInstanceV3Operations_ListByParent.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void assessedSqlInstanceV3OperationsListByParent(
        com.azure.resourcemanager.migrate.sqlassessments.MigrateManager manager) {
        manager.assessedSqlInstanceV3Operations()
            .listByParent("rgsqlAssessments", "contosoProject", "assessmentName", "tbkvgswkchdzuwegejuas", 30,
                "tvblslp", 29, com.azure.core.util.Context.NONE);
    }
}
```

### AssessedSqlMachinesV3Operations_Get

```java
/**
 * Samples for AssessedSqlMachinesV3Operations Get.
 */
public final class AssessedSqlMachinesV3OperationsGetSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/AssessedSqlMachinesV3Operations_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: AssessedSqlMachinesV3Operations_Get_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void assessedSqlMachinesV3OperationsGetMaximumSet(
        com.azure.resourcemanager.migrate.sqlassessments.MigrateManager manager) {
        manager.assessedSqlMachinesV3Operations()
            .getWithResponse("rgsqlAssessments", "contosoProject", "assessmentName", "machine1",
                com.azure.core.util.Context.NONE);
    }
}
```

### AssessedSqlMachinesV3Operations_ListByParent

```java
/**
 * Samples for AssessedSqlMachinesV3Operations ListByParent.
 */
public final class AssessedSqlMachinesV3OperationsListByParentSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/AssessedSqlMachinesV3Operations_ListByParent_MaximumSet_Gen.json
     */
    /**
     * Sample code: AssessedSqlMachinesV3Operations_ListByParent_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void assessedSqlMachinesV3OperationsListByParentMaximumSet(
        com.azure.resourcemanager.migrate.sqlassessments.MigrateManager manager) {
        manager.assessedSqlMachinesV3Operations()
            .listByParent("rgsqlAssessments", "contosoProject", "assessmentName", "xzirrhfzrsgksfgxerscseqkggcess", 27,
                "vzjkdmjvvkeuvm", 30, com.azure.core.util.Context.NONE);
    }
}
```

### SqlAssessmentV3Operations_Create

```java
import com.azure.resourcemanager.migrate.sqlassessments.models.AssessmentDetails;
import com.azure.resourcemanager.migrate.sqlassessments.models.AssessmentSizingCriterion;
import com.azure.resourcemanager.migrate.sqlassessments.models.AsyncCommitModeIntent;
import com.azure.resourcemanager.migrate.sqlassessments.models.AzureCurrency;
import com.azure.resourcemanager.migrate.sqlassessments.models.AzureLocation;
import com.azure.resourcemanager.migrate.sqlassessments.models.AzureOffer;
import com.azure.resourcemanager.migrate.sqlassessments.models.AzureSecurityOfferingType;
import com.azure.resourcemanager.migrate.sqlassessments.models.AzureSqlDataBaseType;
import com.azure.resourcemanager.migrate.sqlassessments.models.AzureSqlInstanceType;
import com.azure.resourcemanager.migrate.sqlassessments.models.AzureSqlPurchaseModel;
import com.azure.resourcemanager.migrate.sqlassessments.models.AzureSqlServiceTierV3;
import com.azure.resourcemanager.migrate.sqlassessments.models.AzureTarget;
import com.azure.resourcemanager.migrate.sqlassessments.models.AzureVmFamily;
import com.azure.resourcemanager.migrate.sqlassessments.models.BillingSettings;
import com.azure.resourcemanager.migrate.sqlassessments.models.ComputeTier;
import com.azure.resourcemanager.migrate.sqlassessments.models.EntityUptime;
import com.azure.resourcemanager.migrate.sqlassessments.models.EnvironmentType;
import com.azure.resourcemanager.migrate.sqlassessments.models.LicensingProgram;
import com.azure.resourcemanager.migrate.sqlassessments.models.MultiSubnetIntent;
import com.azure.resourcemanager.migrate.sqlassessments.models.OsLicense;
import com.azure.resourcemanager.migrate.sqlassessments.models.Percentile;
import com.azure.resourcemanager.migrate.sqlassessments.models.PerformanceData;
import com.azure.resourcemanager.migrate.sqlassessments.models.SavingsOptions;
import com.azure.resourcemanager.migrate.sqlassessments.models.SavingsSettings;
import com.azure.resourcemanager.migrate.sqlassessments.models.Scope;
import com.azure.resourcemanager.migrate.sqlassessments.models.ScopeType;
import com.azure.resourcemanager.migrate.sqlassessments.models.SqlAssessmentSettings;
import com.azure.resourcemanager.migrate.sqlassessments.models.SqlAssessmentV3Properties;
import com.azure.resourcemanager.migrate.sqlassessments.models.SqlDbSettingsV3;
import com.azure.resourcemanager.migrate.sqlassessments.models.SqlMiSettingsV3;
import com.azure.resourcemanager.migrate.sqlassessments.models.SqlServerLicense;
import com.azure.resourcemanager.migrate.sqlassessments.models.SqlVmSettings;
import com.azure.resourcemanager.migrate.sqlassessments.models.TimeRange;
import java.time.OffsetDateTime;
import java.util.Arrays;

/**
 * Samples for SqlAssessmentV3Operations Create.
 */
public final class SqlAssessmentV3OperationsCreateSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/SqlAssessmentV3Operations_Create_MaximumSet_Gen.json
     */
    /**
     * Sample code: SqlAssessmentV3Operations_Create_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void sqlAssessmentV3OperationsCreateMaximumSet(
        com.azure.resourcemanager.migrate.sqlassessments.MigrateManager manager) {
        manager.sqlAssessmentV3Operations()
            .define("assessmentName")
            .withExistingAssessmentProject("rgsqlAssessments", "contosoProject")
            .withProperties(new SqlAssessmentV3Properties()
                .withScope(new Scope().withScopeType(ScopeType.SERVER_GROUP_ID)
                    .withServerGroupId("ppxcjyrxfmpm")
                    .withAzureResourceGraphQuery("ddqs"))
                .withSettings(new SqlAssessmentSettings().withAzureLocation("vtpazagckatiezkiwol")
                    .withCurrency(AzureCurrency.UNKNOWN)
                    .withScalingFactor(27.0D)
                    .withDiscountPercentage(8.0D)
                    .withSizingCriterion(AssessmentSizingCriterion.PERFORMANCE_BASED)
                    .withPerformanceData(new PerformanceData().withPercentile(Percentile.fromString("Unknown"))
                        .withTimeRange(TimeRange.DAY)
                        .withPerfDataStartTime(OffsetDateTime.parse("2025-02-21T05:15:28.133Z"))
                        .withPerfDataEndTime(OffsetDateTime.parse("2025-02-21T05:15:28.133Z")))
                    .withSavingsSettings(new SavingsSettings().withSavingsOptions(SavingsOptions.NONE)
                        .withAzureOfferCode(AzureOffer.UNKNOWN))
                    .withBillingSettings(
                        new BillingSettings().withLicensingProgram(LicensingProgram.RETAIL).withSubscriptionId("sp"))
                    .withEnvironmentType(EnvironmentType.PRODUCTION)
                    .withOsLicense(OsLicense.UNKNOWN)
                    .withEntityUptime(new EntityUptime().withDaysPerMonth(2).withHoursPerDay(28))
                    .withPreferredTargets(Arrays.asList(AzureTarget.UNKNOWN))
                    .withAzureSqlManagedInstanceSettings(
                        new SqlMiSettingsV3().withAzureSqlServiceTier(AzureSqlServiceTierV3.SQL_SERVICE_UNKNOWN)
                            .withAzureSqlInstanceType(AzureSqlInstanceType.UNKNOWN))
                    .withAzureSqlDatabaseSettings(
                        new SqlDbSettingsV3().withAzureSqlServiceTier(AzureSqlServiceTierV3.SQL_SERVICE_UNKNOWN)
                            .withAzureSqlDataBaseType(AzureSqlDataBaseType.UNKNOWN)
                            .withAzureSqlComputeTier(ComputeTier.UNKNOWN)
                            .withAzureSqlPurchaseModel(AzureSqlPurchaseModel.UNKNOWN))
                    .withAzureSqlVmSettings(
                        new SqlVmSettings().withInstanceSeries(Arrays.asList(AzureVmFamily.UNKNOWN)))
                    .withMultiSubnetIntent(MultiSubnetIntent.NONE)
                    .withAsyncCommitModeIntent(AsyncCommitModeIntent.NONE)
                    .withIsInternetAccessAvailable(true)
                    .withDisasterRecoveryLocation(AzureLocation.UNKNOWN)
                    .withEnableHadrAssessment(true)
                    .withAzureSecurityOfferingType(AzureSecurityOfferingType.NO)
                    .withSqlServerLicense(SqlServerLicense.UNKNOWN))
                .withDetails(new AssessmentDetails())
                .withFallbackMachineAssessmentArmId("jfwkifsuigza"))
            .create();
    }
}
```

### SqlAssessmentV3Operations_Delete

```java
/**
 * Samples for SqlAssessmentV3Operations Delete.
 */
public final class SqlAssessmentV3OperationsDeleteSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/SqlAssessmentV3Operations_Delete_MaximumSet_Gen.json
     */
    /**
     * Sample code: SqlAssessmentV3Operations_Delete_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void sqlAssessmentV3OperationsDeleteMaximumSet(
        com.azure.resourcemanager.migrate.sqlassessments.MigrateManager manager) {
        manager.sqlAssessmentV3Operations()
            .deleteWithResponse("rgsqlAssessments", "contosoProject", "assessmentName",
                com.azure.core.util.Context.NONE);
    }
}
```

### SqlAssessmentV3Operations_DownloadUrl

```java
import com.azure.resourcemanager.migrate.sqlassessments.models.DownloadUrlRequest;

/**
 * Samples for SqlAssessmentV3Operations DownloadUrl.
 */
public final class SqlAssessmentV3OperationsDownloadUrlSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/SqlAssessmentV3Operations_DownloadUrl_MaximumSet_Gen.json
     */
    /**
     * Sample code: Get download URL for the assessment report.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void
        getDownloadURLForTheAssessmentReport(com.azure.resourcemanager.migrate.sqlassessments.MigrateManager manager) {
        manager.sqlAssessmentV3Operations()
            .downloadUrl("rgsqlAssessments", "contosoProject", "assessmentName", new DownloadUrlRequest(),
                com.azure.core.util.Context.NONE);
    }
}
```

### SqlAssessmentV3Operations_Get

```java
/**
 * Samples for SqlAssessmentV3Operations Get.
 */
public final class SqlAssessmentV3OperationsGetSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/SqlAssessmentV3Operations_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: SqlAssessmentV3Operations_Get_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void sqlAssessmentV3OperationsGetMaximumSet(
        com.azure.resourcemanager.migrate.sqlassessments.MigrateManager manager) {
        manager.sqlAssessmentV3Operations()
            .getWithResponse("rgsqlAssessments", "contosoProject", "assessmentName", com.azure.core.util.Context.NONE);
    }
}
```

### SqlAssessmentV3Operations_ListByParent

```java
/**
 * Samples for SqlAssessmentV3Operations ListByParent.
 */
public final class SqlAssessmentV3OperationsListByParentSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/SqlAssessmentV3Operations_ListByParent_MaximumSet_Gen.json
     */
    /**
     * Sample code: SqlAssessmentV3Operations_ListByParent_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void sqlAssessmentV3OperationsListByParentMaximumSet(
        com.azure.resourcemanager.migrate.sqlassessments.MigrateManager manager) {
        manager.sqlAssessmentV3Operations()
            .listByParent("rgsqlAssessments", "contosoProject", com.azure.core.util.Context.NONE);
    }
}
```

### SqlAssessmentV3SummaryOperations_Get

```java
/**
 * Samples for SqlAssessmentV3SummaryOperations Get.
 */
public final class SqlAssessmentV3SummaryOperationsGetSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/SqlAssessmentV3SummaryOperations_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: SqlAssessmentV3SummaryOperations_Get_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void sqlAssessmentV3SummaryOperationsGetMaximumSet(
        com.azure.resourcemanager.migrate.sqlassessments.MigrateManager manager) {
        manager.sqlAssessmentV3SummaryOperations()
            .getWithResponse("rgsqlAssessments", "contosoProject", "assessmentName", "PaaSPreferred",
                com.azure.core.util.Context.NONE);
    }
}
```

### SqlAssessmentV3SummaryOperations_ListByParent

```java
/**
 * Samples for SqlAssessmentV3SummaryOperations ListByParent.
 */
public final class SqlAssessmentV3SummaryOperationsListByParentSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/SqlAssessmentV3SummaryOperations_ListByParent_MaximumSet_Gen.json
     */
    /**
     * Sample code: SqlAssessmentV3SummaryOperations_ListByParent_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void sqlAssessmentV3SummaryOperationsListByParentMaximumSet(
        com.azure.resourcemanager.migrate.sqlassessments.MigrateManager manager) {
        manager.sqlAssessmentV3SummaryOperations()
            .listByParent("rgsqlAssessments", "contosoProject", "assessmentName", com.azure.core.util.Context.NONE);
    }
}
```

### SqlGraphAssessmentOptionsOperations_Get

```java
/**
 * Samples for SqlGraphAssessmentOptionsOperations Get.
 */
public final class SqlGraphAssessmentOptionsOperationsGetSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/SqlGraphAssessmentOptionsOperations_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: SqlGraphAssessmentOptionsOperations_Get_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void sqlGraphAssessmentOptionsOperationsGetMaximumSet(
        com.azure.resourcemanager.migrate.sqlassessments.MigrateManager manager) {
        manager.sqlGraphAssessmentOptionsOperations()
            .getWithResponse("rgsqlAssessments", "contosoProject", com.azure.core.util.Context.NONE);
    }
}
```

### SqlGraphAssessmentOptionsOperations_ListByParent

```java
/**
 * Samples for SqlGraphAssessmentOptionsOperations ListByParent.
 */
public final class SqlGraphAssessmentOptionsOperationsListByParentSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/SqlGraphAssessmentOptionsOperations_ListByParent_MaximumSet_Gen.json
     */
    /**
     * Sample code: SqlGraphAssessmentOptionsOperations_ListByParent_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void sqlGraphAssessmentOptionsOperationsListByParentMaximumSet(
        com.azure.resourcemanager.migrate.sqlassessments.MigrateManager manager) {
        manager.sqlGraphAssessmentOptionsOperations()
            .listByParent("rgsqlAssessments", "contosoProject", com.azure.core.util.Context.NONE);
    }
}
```

