# Code snippets and samples


## HypervCollectorsOperations

- [Create](#hypervcollectorsoperations_create)
- [Delete](#hypervcollectorsoperations_delete)
- [Get](#hypervcollectorsoperations_get)
- [ListByParent](#hypervcollectorsoperations_listbyparent)

## ImportCollectorsOperations

- [Create](#importcollectorsoperations_create)
- [Delete](#importcollectorsoperations_delete)
- [Get](#importcollectorsoperations_get)
- [ListByParent](#importcollectorsoperations_listbyparent)

## ImportSqlCollectorOperations

- [Create](#importsqlcollectoroperations_create)
- [Delete](#importsqlcollectoroperations_delete)
- [Get](#importsqlcollectoroperations_get)
- [ListByParent](#importsqlcollectoroperations_listbyparent)

## ServerCollectorsOperations

- [Create](#servercollectorsoperations_create)
- [Delete](#servercollectorsoperations_delete)
- [Get](#servercollectorsoperations_get)
- [ListByParent](#servercollectorsoperations_listbyparent)

## SqlCollectorOperations

- [Create](#sqlcollectoroperations_create)
- [Delete](#sqlcollectoroperations_delete)
- [Get](#sqlcollectoroperations_get)
- [ListByParent](#sqlcollectoroperations_listbyparent)

## VmwareCollectorsOperations

- [Create](#vmwarecollectorsoperations_create)
- [Delete](#vmwarecollectorsoperations_delete)
- [Get](#vmwarecollectorsoperations_get)
- [ListByParent](#vmwarecollectorsoperations_listbyparent)

## WebAppCollectorOperations

- [Create](#webappcollectoroperations_create)
- [Delete](#webappcollectoroperations_delete)
- [Get](#webappcollectoroperations_get)
- [ListByParent](#webappcollectoroperations_listbyparent)
### HypervCollectorsOperations_Create

```java
import com.azure.resourcemanager.migrate.collectors.models.CollectorAgentPropertiesBase;
import com.azure.resourcemanager.migrate.collectors.models.CollectorAgentSpnPropertiesBase;
import com.azure.resourcemanager.migrate.collectors.models.CollectorPropertiesBaseWithAgent;
import java.time.OffsetDateTime;

/**
 * Samples for HypervCollectorsOperations Create.
 */
public final class HypervCollectorsOperationsCreateSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/HypervCollectorsOperations_Create_MaximumSet_Gen.json
     */
    /**
     * Sample code: HypervCollectorsOperations_Create.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void
        hypervCollectorsOperationsCreate(com.azure.resourcemanager.migrate.collectors.MigrateManager manager) {
        manager.hypervCollectorsOperations()
            .define("test-697cecollector")
            .withExistingAssessmentProject("ayagrawRG", "app18700project")
            .withProperties(new CollectorPropertiesBaseWithAgent()
                .withAgentProperties(new CollectorAgentPropertiesBase().withId("12f1d90f-b3fa-4926-8893-e56803a09af0")
                    .withVersion("2.0.1993.19")
                    .withLastHeartbeatUtc(OffsetDateTime.parse("2022-07-07T14:25:35.708325Z"))
                    .withSpnDetails(new CollectorAgentSpnPropertiesBase()
                        .withAuthority("https://login.windows.net/72f988bf-86f1-41af-91ab-2d7cd011db47")
                        .withApplicationId("e3bd6eaa-980b-40ae-a30e-2a5069ba097c")
                        .withAudience("e3bd6eaa-980b-40ae-a30e-2a5069ba097c")
                        .withObjectId("01b9f9e2-2d82-414c-adaa-09ce259b6b44")
                        .withTenantId("72f988bf-86f1-41af-91ab-2d7cd011db47")))
                .withDiscoverySiteId(
                    "/subscriptions/4bd2aa0f-2bd2-4d67-91a8-5a4533d58600/resourceGroups/ayagrawRG/providers/Microsoft.OffAzure/HyperVSites/test-60527site"))
            .create();
    }
}
```

### HypervCollectorsOperations_Delete

```java
/**
 * Samples for HypervCollectorsOperations Delete.
 */
public final class HypervCollectorsOperationsDeleteSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/HypervCollectorsOperations_Delete_MaximumSet_Gen.json
     */
    /**
     * Sample code: HypervCollectorsOperations_Delete.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void
        hypervCollectorsOperationsDelete(com.azure.resourcemanager.migrate.collectors.MigrateManager manager) {
        manager.hypervCollectorsOperations()
            .deleteWithResponse("ayagrawRG", "app18700project", "test-697cecollector",
                com.azure.core.util.Context.NONE);
    }
}
```

### HypervCollectorsOperations_Get

```java
/**
 * Samples for HypervCollectorsOperations Get.
 */
public final class HypervCollectorsOperationsGetSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/HypervCollectorsOperations_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: HypervCollectorsOperations_Get.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void
        hypervCollectorsOperationsGet(com.azure.resourcemanager.migrate.collectors.MigrateManager manager) {
        manager.hypervCollectorsOperations()
            .getWithResponse("ayagrawRG", "app18700project", "test-697cecollector", com.azure.core.util.Context.NONE);
    }
}
```

### HypervCollectorsOperations_ListByParent

```java
/**
 * Samples for HypervCollectorsOperations ListByParent.
 */
public final class HypervCollectorsOperationsListByParentSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/HypervCollectorsOperations_ListByParent_MaximumSet_Gen.json
     */
    /**
     * Sample code: HypervCollectorsOperations_ListByParent_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void hypervCollectorsOperationsListByParentMaximumSet(
        com.azure.resourcemanager.migrate.collectors.MigrateManager manager) {
        manager.hypervCollectorsOperations()
            .listByParent("ayagrawRG", "app18700project", com.azure.core.util.Context.NONE);
    }
}
```

### ImportCollectorsOperations_Create

```java
import com.azure.resourcemanager.migrate.collectors.models.CollectorPropertiesBase;

/**
 * Samples for ImportCollectorsOperations Create.
 */
public final class ImportCollectorsOperationsCreateSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/ImportCollectorsOperations_Create_MaximumSet_Gen.json
     */
    /**
     * Sample code: ImportCollectorsOperations_Create.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void
        importCollectorsOperationsCreate(com.azure.resourcemanager.migrate.collectors.MigrateManager manager) {
        manager.importCollectorsOperations()
            .define("importCollectore7d5")
            .withExistingAssessmentProject("ayagrawRG", "app18700project")
            .withProperties(new CollectorPropertiesBase().withDiscoverySiteId(
                "/subscriptions/4bd2aa0f-2bd2-4d67-91a8-5a4533d58600/resourcegroups/ayagrawRG/providers/microsoft.offazure/importsites/actualSEA37d4importSite"))
            .create();
    }
}
```

### ImportCollectorsOperations_Delete

```java
/**
 * Samples for ImportCollectorsOperations Delete.
 */
public final class ImportCollectorsOperationsDeleteSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/ImportCollectorsOperations_Delete_MaximumSet_Gen.json
     */
    /**
     * Sample code: ImportCollectorsOperations_Delete.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void
        importCollectorsOperationsDelete(com.azure.resourcemanager.migrate.collectors.MigrateManager manager) {
        manager.importCollectorsOperations()
            .deleteWithResponse("ayagrawRG", "app18700project", "importCollectore7d5",
                com.azure.core.util.Context.NONE);
    }
}
```

### ImportCollectorsOperations_Get

```java
/**
 * Samples for ImportCollectorsOperations Get.
 */
public final class ImportCollectorsOperationsGetSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/ImportCollectorsOperations_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: ImportCollectorsOperations_Get.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void
        importCollectorsOperationsGet(com.azure.resourcemanager.migrate.collectors.MigrateManager manager) {
        manager.importCollectorsOperations()
            .getWithResponse("ayagrawRG", "app18700project", "importCollectore7d5", com.azure.core.util.Context.NONE);
    }
}
```

### ImportCollectorsOperations_ListByParent

```java
/**
 * Samples for ImportCollectorsOperations ListByParent.
 */
public final class ImportCollectorsOperationsListByParentSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/ImportCollectorsOperations_ListByParent_MaximumSet_Gen.json
     */
    /**
     * Sample code: ImportCollectorsOperations_ListByParent_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void importCollectorsOperationsListByParentMaximumSet(
        com.azure.resourcemanager.migrate.collectors.MigrateManager manager) {
        manager.importCollectorsOperations()
            .listByParent("ayagrawRG", "app18700project", com.azure.core.util.Context.NONE);
    }
}
```

### ImportSqlCollectorOperations_Create

```java
import com.azure.resourcemanager.migrate.collectors.models.ImportSqlCollectorProperties;

/**
 * Samples for ImportSqlCollectorOperations Create.
 */
public final class ImportSqlCollectorOperationsCreateSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/ImportSqlCollectorOperations_Create_MaximumSet_Gen.json
     */
    /**
     * Sample code: ImportSqlCollectorOperations_Create_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void importSqlCollectorOperationsCreateMaximumSet(
        com.azure.resourcemanager.migrate.collectors.MigrateManager manager) {
        manager.importSqlCollectorOperations()
            .define("importCollector")
            .withExistingAssessmentProject("rgsqlAssessments", "contosoProject")
            .withProperties(new ImportSqlCollectorProperties().withDiscoverySiteId(
                "/subscriptions/C1DB66AE-BCF9-42FD-ADC2-390E0721C351/resourceGroups/rgsqlAssessments/providers/Microsoft.OffAzure/MasterSites/testproject8566mastersite/SqlSites/testproject8566sqlsites"))
            .create();
    }
}
```

### ImportSqlCollectorOperations_Delete

```java
/**
 * Samples for ImportSqlCollectorOperations Delete.
 */
public final class ImportSqlCollectorOperationsDeleteSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/ImportSqlCollectorOperations_Delete_MaximumSet_Gen.json
     */
    /**
     * Sample code: ImportSqlCollectorOperations_Delete_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void importSqlCollectorOperationsDeleteMaximumSet(
        com.azure.resourcemanager.migrate.collectors.MigrateManager manager) {
        manager.importSqlCollectorOperations()
            .deleteWithResponse("rgsqlAssessments", "contosoProject", "importCollector",
                com.azure.core.util.Context.NONE);
    }
}
```

### ImportSqlCollectorOperations_Get

```java
/**
 * Samples for ImportSqlCollectorOperations Get.
 */
public final class ImportSqlCollectorOperationsGetSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/ImportSqlCollectorOperations_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: ImportSqlCollectorOperations_Get_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void
        importSqlCollectorOperationsGetMaximumSet(com.azure.resourcemanager.migrate.collectors.MigrateManager manager) {
        manager.importSqlCollectorOperations()
            .getWithResponse("rgsqlAssessments", "contosoProject", "importCollector", com.azure.core.util.Context.NONE);
    }
}
```

### ImportSqlCollectorOperations_ListByParent

```java
/**
 * Samples for ImportSqlCollectorOperations ListByParent.
 */
public final class ImportSqlCollectorOperationsListByParentSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/ImportSqlCollectorOperations_ListByParent_MaximumSet_Gen.json
     */
    /**
     * Sample code: ImportSqlCollectorOperations_ListByParent_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void importSqlCollectorOperationsListByParentMaximumSet(
        com.azure.resourcemanager.migrate.collectors.MigrateManager manager) {
        manager.importSqlCollectorOperations()
            .listByParent("rgsqlAssessments", "contosoProject", com.azure.core.util.Context.NONE);
    }
}
```

### ServerCollectorsOperations_Create

```java
import com.azure.resourcemanager.migrate.collectors.models.CollectorAgentPropertiesBase;
import com.azure.resourcemanager.migrate.collectors.models.CollectorAgentSpnPropertiesBase;
import com.azure.resourcemanager.migrate.collectors.models.CollectorPropertiesBaseWithAgent;

/**
 * Samples for ServerCollectorsOperations Create.
 */
public final class ServerCollectorsOperationsCreateSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/ServerCollectorsOperations_Create_MaximumSet_Gen.json
     */
    /**
     * Sample code: ServerCollectorsOperations_Create.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void
        serverCollectorsOperationsCreate(com.azure.resourcemanager.migrate.collectors.MigrateManager manager) {
        manager.serverCollectorsOperations()
            .define("walter389fcollector")
            .withExistingAssessmentProject("ayagrawRG", "app18700project")
            .withProperties(new CollectorPropertiesBaseWithAgent()
                .withAgentProperties(new CollectorAgentPropertiesBase().withId("498e4965-bbb1-47c2-8613-345baff9c509")
                    .withSpnDetails(new CollectorAgentSpnPropertiesBase()
                        .withAuthority("https://login.windows.net/72f988bf-86f1-41af-91ab-2d7cd011db47")
                        .withApplicationId("65153d2f-9afb-44e8-b3ca-1369150b7354")
                        .withAudience("65153d2f-9afb-44e8-b3ca-1369150b7354")
                        .withObjectId("ddde6f96-87c8-420b-9d4d-f16a5090519e")
                        .withTenantId("72f988bf-86f1-41af-91ab-2d7cd011db47")))
                .withDiscoverySiteId(
                    "/subscriptions/4bd2aa0f-2bd2-4d67-91a8-5a4533d58600/resourceGroups/ayagrawRG/providers/Microsoft.OffAzure/ServerSites/walter7155site"))
            .create();
    }
}
```

### ServerCollectorsOperations_Delete

```java
/**
 * Samples for ServerCollectorsOperations Delete.
 */
public final class ServerCollectorsOperationsDeleteSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/ServerCollectorsOperations_Delete_MaximumSet_Gen.json
     */
    /**
     * Sample code: ServerCollectorsOperations_Delete.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void
        serverCollectorsOperationsDelete(com.azure.resourcemanager.migrate.collectors.MigrateManager manager) {
        manager.serverCollectorsOperations()
            .deleteWithResponse("ayagrawRG", "app18700project", "walter389fcollector",
                com.azure.core.util.Context.NONE);
    }
}
```

### ServerCollectorsOperations_Get

```java
/**
 * Samples for ServerCollectorsOperations Get.
 */
public final class ServerCollectorsOperationsGetSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/ServerCollectorsOperations_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: ServerCollectorsOperations_Get.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void
        serverCollectorsOperationsGet(com.azure.resourcemanager.migrate.collectors.MigrateManager manager) {
        manager.serverCollectorsOperations()
            .getWithResponse("ayagrawRG", "app18700project", "walter389fcollector", com.azure.core.util.Context.NONE);
    }
}
```

### ServerCollectorsOperations_ListByParent

```java
/**
 * Samples for ServerCollectorsOperations ListByParent.
 */
public final class ServerCollectorsOperationsListByParentSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/ServerCollectorsOperations_ListByParent_MaximumSet_Gen.json
     */
    /**
     * Sample code: ServerCollectorsOperations_ListByParent_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void serverCollectorsOperationsListByParentMaximumSet(
        com.azure.resourcemanager.migrate.collectors.MigrateManager manager) {
        manager.serverCollectorsOperations()
            .listByParent("ayagrawRG", "app18700project", com.azure.core.util.Context.NONE);
    }
}
```

### SqlCollectorOperations_Create

```java
import com.azure.resourcemanager.migrate.collectors.models.CollectorAgentPropertiesBase;
import com.azure.resourcemanager.migrate.collectors.models.CollectorAgentSpnPropertiesBase;
import com.azure.resourcemanager.migrate.collectors.models.CollectorPropertiesBaseWithAgent;

/**
 * Samples for SqlCollectorOperations Create.
 */
public final class SqlCollectorOperationsCreateSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/SqlCollectorOperations_Create_MaximumSet_Gen.json
     */
    /**
     * Sample code: SqlCollectorOperations_Create.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void
        sqlCollectorOperationsCreate(com.azure.resourcemanager.migrate.collectors.MigrateManager manager) {
        manager.sqlCollectorOperations()
            .define("fci-test0c1esqlsitecollector")
            .withExistingAssessmentProject("rgmigrate", "fci-test6904project")
            .withProperties(new CollectorPropertiesBaseWithAgent()
                .withAgentProperties(
                    new CollectorAgentPropertiesBase().withId("630da710-4d44-41f7-a189-72fe3db5502b-agent")
                        .withSpnDetails(new CollectorAgentSpnPropertiesBase()
                            .withAuthority("https://login.windows.net/72f988bf-86f1-41af-91ab-2d7cd011db47")
                            .withApplicationId("db9c4c3d-477c-4d5a-817b-318276713565")
                            .withAudience("db9c4c3d-477c-4d5a-817b-318276713565")
                            .withObjectId("e50236ad-ad07-47d4-af71-ed7b52d200d5")
                            .withTenantId("72f988bf-86f1-41af-91ab-2d7cd011db47")))
                .withDiscoverySiteId(
                    "/subscriptions/4bd2aa0f-2bd2-4d67-91a8-5a4533d58600/resourceGroups/bansalankit-rg/providers/Microsoft.OffAzure/MasterSites/fci-ankit-test6065mastersite/SqlSites/fci-ankit-test6065sqlsites"))
            .create();
    }
}
```

### SqlCollectorOperations_Delete

```java
/**
 * Samples for SqlCollectorOperations Delete.
 */
public final class SqlCollectorOperationsDeleteSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/SqlCollectorOperations_Delete_MaximumSet_Gen.json
     */
    /**
     * Sample code: SqlCollectorOperations_Delete.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void
        sqlCollectorOperationsDelete(com.azure.resourcemanager.migrate.collectors.MigrateManager manager) {
        manager.sqlCollectorOperations()
            .deleteWithResponse("rgmigrate", "fci-test6904project", "fci-test0c1esqlsitecollector",
                com.azure.core.util.Context.NONE);
    }
}
```

### SqlCollectorOperations_Get

```java
/**
 * Samples for SqlCollectorOperations Get.
 */
public final class SqlCollectorOperationsGetSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/SqlCollectorOperations_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: SqlCollectorOperations_Get.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void sqlCollectorOperationsGet(com.azure.resourcemanager.migrate.collectors.MigrateManager manager) {
        manager.sqlCollectorOperations()
            .getWithResponse("rgmigrate", "fci-test6904project", "fci-test0c1esqlsitecollector",
                com.azure.core.util.Context.NONE);
    }
}
```

### SqlCollectorOperations_ListByParent

```java
/**
 * Samples for SqlCollectorOperations ListByParent.
 */
public final class SqlCollectorOperationsListByParentSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/SqlCollectorOperations_ListByParent_MaximumSet_Gen.json
     */
    /**
     * Sample code: SqlCollectorOperations_ListByParent_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void sqlCollectorOperationsListByParentMaximumSet(
        com.azure.resourcemanager.migrate.collectors.MigrateManager manager) {
        manager.sqlCollectorOperations()
            .listByParent("rgmigrate", "fci-test6904project", com.azure.core.util.Context.NONE);
    }
}
```

### VmwareCollectorsOperations_Create

```java
import com.azure.resourcemanager.migrate.collectors.models.CollectorAgentPropertiesBase;
import com.azure.resourcemanager.migrate.collectors.models.CollectorAgentSpnPropertiesBase;
import com.azure.resourcemanager.migrate.collectors.models.CollectorPropertiesBaseWithAgent;
import java.time.OffsetDateTime;

/**
 * Samples for VmwareCollectorsOperations Create.
 */
public final class VmwareCollectorsOperationsCreateSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/VmwareCollectorsOperations_Create_MaximumSet_Gen.json
     */
    /**
     * Sample code: VmwareCollectorsOperations_Create.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void
        vmwareCollectorsOperationsCreate(com.azure.resourcemanager.migrate.collectors.MigrateManager manager) {
        manager.vmwareCollectorsOperations()
            .define("Vmware2258collector")
            .withExistingAssessmentProject("ayagrawRG", "app18700project")
            .withProperties(new CollectorPropertiesBaseWithAgent()
                .withAgentProperties(new CollectorAgentPropertiesBase().withId("fe243486-3318-41fa-aaba-c48b5df75308")
                    .withVersion("1.0.8.383")
                    .withLastHeartbeatUtc(OffsetDateTime.parse("2022-03-29T12:10:08.9167289Z"))
                    .withSpnDetails(new CollectorAgentSpnPropertiesBase()
                        .withAuthority("https://login.windows.net/72f988bf-86f1-41af-91ab-2d7cd011db47")
                        .withApplicationId("82b3e452-c0e8-4662-8347-58282925ae84")
                        .withAudience("82b3e452-c0e8-4662-8347-58282925ae84")
                        .withObjectId("3fc89111-1405-4938-9214-37aa4739401d")
                        .withTenantId("72f988bf-86f1-41af-91ab-2d7cd011db47")))
                .withDiscoverySiteId(
                    "/subscriptions/4bd2aa0f-2bd2-4d67-91a8-5a4533d58600/resourceGroups/ayagrawRG/providers/Microsoft.OffAzure/VMwareSites/Vmware2744site"))
            .create();
    }
}
```

### VmwareCollectorsOperations_Delete

```java
/**
 * Samples for VmwareCollectorsOperations Delete.
 */
public final class VmwareCollectorsOperationsDeleteSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/VmwareCollectorsOperations_Delete_MaximumSet_Gen.json
     */
    /**
     * Sample code: VmwareCollectorsOperations_Delete.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void
        vmwareCollectorsOperationsDelete(com.azure.resourcemanager.migrate.collectors.MigrateManager manager) {
        manager.vmwareCollectorsOperations()
            .deleteWithResponse("ayagrawRG", "app18700project", "Vmware2258collector",
                com.azure.core.util.Context.NONE);
    }
}
```

### VmwareCollectorsOperations_Get

```java
/**
 * Samples for VmwareCollectorsOperations Get.
 */
public final class VmwareCollectorsOperationsGetSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/VmwareCollectorsOperations_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: VmwareCollectorsOperations_Get.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void
        vmwareCollectorsOperationsGet(com.azure.resourcemanager.migrate.collectors.MigrateManager manager) {
        manager.vmwareCollectorsOperations()
            .getWithResponse("ayagrawRG", "app18700project", "Vmware2258collector", com.azure.core.util.Context.NONE);
    }
}
```

### VmwareCollectorsOperations_ListByParent

```java
/**
 * Samples for VmwareCollectorsOperations ListByParent.
 */
public final class VmwareCollectorsOperationsListByParentSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/VmwareCollectorsOperations_ListByParent_MaximumSet_Gen.json
     */
    /**
     * Sample code: VmwareCollectorsOperations_ListByParent_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void vmwareCollectorsOperationsListByParentMaximumSet(
        com.azure.resourcemanager.migrate.collectors.MigrateManager manager) {
        manager.vmwareCollectorsOperations()
            .listByParent("ayagrawRG", "app18700project", com.azure.core.util.Context.NONE);
    }
}
```

### WebAppCollectorOperations_Create

```java
import com.azure.resourcemanager.migrate.collectors.models.CollectorAgentPropertiesBase;
import com.azure.resourcemanager.migrate.collectors.models.CollectorAgentSpnPropertiesBase;
import com.azure.resourcemanager.migrate.collectors.models.CollectorPropertiesBaseWithAgent;
import java.time.OffsetDateTime;

/**
 * Samples for WebAppCollectorOperations Create.
 */
public final class WebAppCollectorOperationsCreateSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/WebAppCollectorOperations_Create_MaximumSet_Gen.json
     */
    /**
     * Sample code: WebAppCollectorOperations_Create.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void
        webAppCollectorOperationsCreate(com.azure.resourcemanager.migrate.collectors.MigrateManager manager) {
        manager.webAppCollectorOperations()
            .define("collector1")
            .withExistingAssessmentProject("rgopenapi", "sumukk-ccy-bcs4557project")
            .withProperties(new CollectorPropertiesBaseWithAgent()
                .withAgentProperties(
                    new CollectorAgentPropertiesBase().withId("fed93df5-b787-4e3f-a764-e3d2b9101a59-agent")
                        .withLastHeartbeatUtc(OffsetDateTime.parse("2023-11-03T05:43:02.078Z"))
                        .withSpnDetails(new CollectorAgentSpnPropertiesBase()
                            .withAuthority("https://login.microsoftonline.com/72f988bf-86f1-41af-91ab-2d7cd011db47")
                            .withApplicationId("2f70d5e8-7adc-4c64-910a-7031079efc6e")
                            .withAudience("2f70d5e8-7adc-4c64-910a-7031079efc6e")
                            .withObjectId("2f70d5e8-7adc-4c64-910a-7031079efc6e")
                            .withTenantId("2f70d5e8-7adc-4c64-910a-7031079efc6e")))
                .withDiscoverySiteId(
                    "/subscriptions/4bd2aa0f-2bd2-4d67-91a8-5a4533d58600/resourceGroups/sumukk-ccy-bcs/providers/Microsoft.OffAzure/MasterSites/sumukk-ccy-bcs9880mastersite/WebAppSites/sumukk-ccy-bcs9880webappsites"))
            .create();
    }
}
```

### WebAppCollectorOperations_Delete

```java
/**
 * Samples for WebAppCollectorOperations Delete.
 */
public final class WebAppCollectorOperationsDeleteSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/WebAppCollectorOperations_Delete_MaximumSet_Gen.json
     */
    /**
     * Sample code: WebAppCollectorOperations_Delete.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void
        webAppCollectorOperationsDelete(com.azure.resourcemanager.migrate.collectors.MigrateManager manager) {
        manager.webAppCollectorOperations()
            .deleteWithResponse("rgopenapi", "sumukk-ccy-bcs4557project", "collector1",
                com.azure.core.util.Context.NONE);
    }
}
```

### WebAppCollectorOperations_Get

```java
/**
 * Samples for WebAppCollectorOperations Get.
 */
public final class WebAppCollectorOperationsGetSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/WebAppCollectorOperations_Get_MaximumSet_Gen.json
     */
    /**
     * Sample code: WebAppCollectorOperations_Get.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void
        webAppCollectorOperationsGet(com.azure.resourcemanager.migrate.collectors.MigrateManager manager) {
        manager.webAppCollectorOperations()
            .getWithResponse("rgopenapi", "sumukk-ccy-bcs4557project", "collector1", com.azure.core.util.Context.NONE);
    }
}
```

### WebAppCollectorOperations_ListByParent

```java
/**
 * Samples for WebAppCollectorOperations ListByParent.
 */
public final class WebAppCollectorOperationsListByParentSamples {
    /*
     * x-ms-original-file: 2024-03-03-preview/WebAppCollectorOperations_ListByParent_MaximumSet_Gen.json
     */
    /**
     * Sample code: WebAppCollectorOperations_ListByParent_MaximumSet.
     * 
     * @param manager Entry point to MigrateManager.
     */
    public static void webAppCollectorOperationsListByParentMaximumSet(
        com.azure.resourcemanager.migrate.collectors.MigrateManager manager) {
        manager.webAppCollectorOperations()
            .listByParent("rgopenapi", "sumukk-ccy-bcs4557project", com.azure.core.util.Context.NONE);
    }
}
```

