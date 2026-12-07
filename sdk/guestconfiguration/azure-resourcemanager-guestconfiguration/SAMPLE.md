# Code snippets and samples


## ArcMachineInventoryApplications

- [Get](#arcmachineinventoryapplications_get)
- [List](#arcmachineinventoryapplications_list)

## ArcMachineInventoryCertificates

- [Get](#arcmachineinventorycertificates_get)
- [List](#arcmachineinventorycertificates_list)

## ArcMachineInventoryDeviceInfos

- [Get](#arcmachineinventorydeviceinfos_get)
- [List](#arcmachineinventorydeviceinfos_list)

## ArcMachineInventoryFirmwareResources

- [Get](#arcmachineinventoryfirmwareresources_get)
- [List](#arcmachineinventoryfirmwareresources_list)

## ArcMachineInventoryGroups

- [Get](#arcmachineinventorygroups_get)
- [List](#arcmachineinventorygroups_list)

## ArcMachineInventoryServices

- [Get](#arcmachineinventoryservices_get)
- [List](#arcmachineinventoryservices_list)

## ArcMachineInventoryUsers

- [Get](#arcmachineinventoryusers_get)
- [List](#arcmachineinventoryusers_list)

## ArcMachineInventoryWindowsRoles

- [Get](#arcmachineinventorywindowsroles_get)
- [List](#arcmachineinventorywindowsroles_list)

## GuestConfigurationAssignmentReports

- [Get](#guestconfigurationassignmentreports_get)
- [List](#guestconfigurationassignmentreports_list)

## GuestConfigurationAssignmentReportsVMSS

- [Get](#guestconfigurationassignmentreportsvmss_get)
- [List](#guestconfigurationassignmentreportsvmss_list)

## GuestConfigurationAssignments

- [CreateOrUpdate](#guestconfigurationassignments_createorupdate)
- [Delete](#guestconfigurationassignments_delete)
- [Get](#guestconfigurationassignments_get)
- [List](#guestconfigurationassignments_list)
- [ListByResourceGroup](#guestconfigurationassignments_listbyresourcegroup)
- [SubscriptionList](#guestconfigurationassignments_subscriptionlist)

## GuestConfigurationAssignmentsVMSS

- [CreateOrUpdate](#guestconfigurationassignmentsvmss_createorupdate)
- [Delete](#guestconfigurationassignmentsvmss_delete)
- [Get](#guestconfigurationassignmentsvmss_get)
- [List](#guestconfigurationassignmentsvmss_list)

## GuestConfigurationConnectedVMwarevSphereAssignments

- [CreateOrUpdate](#guestconfigurationconnectedvmwarevsphereassignments_createorupdate)
- [Delete](#guestconfigurationconnectedvmwarevsphereassignments_delete)
- [Get](#guestconfigurationconnectedvmwarevsphereassignments_get)
- [List](#guestconfigurationconnectedvmwarevsphereassignments_list)

## GuestConfigurationConnectedVMwarevSphereAssignmentsReports

- [Get](#guestconfigurationconnectedvmwarevsphereassignmentsreports_get)
- [List](#guestconfigurationconnectedvmwarevsphereassignmentsreports_list)

## GuestConfigurationHCRPAssignmentReports

- [Get](#guestconfigurationhcrpassignmentreports_get)
- [List](#guestconfigurationhcrpassignmentreports_list)

## GuestConfigurationHCRPAssignments

- [CreateOrUpdate](#guestconfigurationhcrpassignments_createorupdate)
- [Delete](#guestconfigurationhcrpassignments_delete)
- [Get](#guestconfigurationhcrpassignments_get)
- [List](#guestconfigurationhcrpassignments_list)

## Operations

- [List](#operations_list)

## VirtualMachineInventoryApplications

- [Get](#virtualmachineinventoryapplications_get)
- [List](#virtualmachineinventoryapplications_list)

## VirtualMachineInventoryCertificates

- [Get](#virtualmachineinventorycertificates_get)
- [List](#virtualmachineinventorycertificates_list)

## VirtualMachineInventoryDeviceInfos

- [Get](#virtualmachineinventorydeviceinfos_get)
- [List](#virtualmachineinventorydeviceinfos_list)

## VirtualMachineInventoryFirmwareResources

- [Get](#virtualmachineinventoryfirmwareresources_get)
- [List](#virtualmachineinventoryfirmwareresources_list)

## VirtualMachineInventoryGroups

- [Get](#virtualmachineinventorygroups_get)
- [List](#virtualmachineinventorygroups_list)

## VirtualMachineInventoryServices

- [Get](#virtualmachineinventoryservices_get)
- [List](#virtualmachineinventoryservices_list)

## VirtualMachineInventoryUsers

- [Get](#virtualmachineinventoryusers_get)
- [List](#virtualmachineinventoryusers_list)

## VirtualMachineInventoryWindowsRoles

- [Get](#virtualmachineinventorywindowsroles_get)
- [List](#virtualmachineinventorywindowsroles_list)
### ArcMachineInventoryApplications_Get

```java
/**
 * Samples for ArcMachineInventoryApplications Get.
 */
public final class ArcMachineInventoryApplicationsGetSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/arcMachineInventoryApplicationsGet.json
     */
    /**
     * Sample code: Get a application of an Arc-enabled machine.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void getAApplicationOfAnArcEnabledMachine(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.arcMachineInventoryApplications()
            .getWithResponse("myResourceGroup", "myArcMachine", "sample1", com.azure.core.util.Context.NONE);
    }
}
```

### ArcMachineInventoryApplications_List

```java
/**
 * Samples for ArcMachineInventoryApplications List.
 */
public final class ArcMachineInventoryApplicationsListSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/arcMachineInventoryApplicationsList.json
     */
    /**
     * Sample code: List the applications of an Arc-enabled machine.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void listTheApplicationsOfAnArcEnabledMachine(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.arcMachineInventoryApplications()
            .list("myResourceGroup", "myArcMachine", com.azure.core.util.Context.NONE);
    }
}
```

### ArcMachineInventoryCertificates_Get

```java
/**
 * Samples for ArcMachineInventoryCertificates Get.
 */
public final class ArcMachineInventoryCertificatesGetSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/arcMachineInventoryCertificatesGet.json
     */
    /**
     * Sample code: Get a certificate of an Arc-enabled machine.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void getACertificateOfAnArcEnabledMachine(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.arcMachineInventoryCertificates()
            .getWithResponse("myResourceGroup", "myArcMachine", "sample1", com.azure.core.util.Context.NONE);
    }
}
```

### ArcMachineInventoryCertificates_List

```java
/**
 * Samples for ArcMachineInventoryCertificates List.
 */
public final class ArcMachineInventoryCertificatesListSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/arcMachineInventoryCertificatesList.json
     */
    /**
     * Sample code: List the certificates of an Arc-enabled machine.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void listTheCertificatesOfAnArcEnabledMachine(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.arcMachineInventoryCertificates()
            .list("myResourceGroup", "myArcMachine", com.azure.core.util.Context.NONE);
    }
}
```

### ArcMachineInventoryDeviceInfos_Get

```java
/**
 * Samples for ArcMachineInventoryDeviceInfos Get.
 */
public final class ArcMachineInventoryDeviceInfosGetSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/arcMachineInventoryDeviceInfosGet.json
     */
    /**
     * Sample code: Get the device information of an Arc-enabled machine.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void getTheDeviceInformationOfAnArcEnabledMachine(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.arcMachineInventoryDeviceInfos()
            .getWithResponse("myResourceGroup", "myArcMachine", "sample1", com.azure.core.util.Context.NONE);
    }
}
```

### ArcMachineInventoryDeviceInfos_List

```java
/**
 * Samples for ArcMachineInventoryDeviceInfos List.
 */
public final class ArcMachineInventoryDeviceInfosListSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/arcMachineInventoryDeviceInfosList.json
     */
    /**
     * Sample code: List the device information of an Arc-enabled machine.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void listTheDeviceInformationOfAnArcEnabledMachine(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.arcMachineInventoryDeviceInfos()
            .list("myResourceGroup", "myArcMachine", com.azure.core.util.Context.NONE);
    }
}
```

### ArcMachineInventoryFirmwareResources_Get

```java
/**
 * Samples for ArcMachineInventoryFirmwareResources Get.
 */
public final class ArcMachineInventoryFirmwareResourcesGetSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/arcMachineInventoryFirmwareResourcesGet.json
     */
    /**
     * Sample code: Get a firmware resource of an Arc-enabled machine.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void getAFirmwareResourceOfAnArcEnabledMachine(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.arcMachineInventoryFirmwareResources()
            .getWithResponse("myResourceGroup", "myArcMachine", "sample1", com.azure.core.util.Context.NONE);
    }
}
```

### ArcMachineInventoryFirmwareResources_List

```java
/**
 * Samples for ArcMachineInventoryFirmwareResources List.
 */
public final class ArcMachineInventoryFirmwareResourcesListSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/arcMachineInventoryFirmwareResourcesList.json
     */
    /**
     * Sample code: List the firmware resources of an Arc-enabled machine.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void listTheFirmwareResourcesOfAnArcEnabledMachine(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.arcMachineInventoryFirmwareResources()
            .list("myResourceGroup", "myArcMachine", com.azure.core.util.Context.NONE);
    }
}
```

### ArcMachineInventoryGroups_Get

```java
/**
 * Samples for ArcMachineInventoryGroups Get.
 */
public final class ArcMachineInventoryGroupsGetSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/arcMachineInventoryGroupsGet.json
     */
    /**
     * Sample code: Get a local group of an Arc-enabled machine.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void getALocalGroupOfAnArcEnabledMachine(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.arcMachineInventoryGroups()
            .getWithResponse("myResourceGroup", "myArcMachine", "sample1", com.azure.core.util.Context.NONE);
    }
}
```

### ArcMachineInventoryGroups_List

```java
/**
 * Samples for ArcMachineInventoryGroups List.
 */
public final class ArcMachineInventoryGroupsListSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/arcMachineInventoryGroupsList.json
     */
    /**
     * Sample code: List the local groups of an Arc-enabled machine.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void listTheLocalGroupsOfAnArcEnabledMachine(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.arcMachineInventoryGroups().list("myResourceGroup", "myArcMachine", com.azure.core.util.Context.NONE);
    }
}
```

### ArcMachineInventoryServices_Get

```java
/**
 * Samples for ArcMachineInventoryServices Get.
 */
public final class ArcMachineInventoryServicesGetSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/arcMachineInventoryServicesGet.json
     */
    /**
     * Sample code: Get a service of an Arc-enabled machine.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void getAServiceOfAnArcEnabledMachine(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.arcMachineInventoryServices()
            .getWithResponse("myResourceGroup", "myArcMachine", "sample1", com.azure.core.util.Context.NONE);
    }
}
```

### ArcMachineInventoryServices_List

```java
/**
 * Samples for ArcMachineInventoryServices List.
 */
public final class ArcMachineInventoryServicesListSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/arcMachineInventoryServicesList.json
     */
    /**
     * Sample code: List the services of an Arc-enabled machine.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void listTheServicesOfAnArcEnabledMachine(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.arcMachineInventoryServices().list("myResourceGroup", "myArcMachine", com.azure.core.util.Context.NONE);
    }
}
```

### ArcMachineInventoryUsers_Get

```java
/**
 * Samples for ArcMachineInventoryUsers Get.
 */
public final class ArcMachineInventoryUsersGetSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/arcMachineInventoryUsersGet.json
     */
    /**
     * Sample code: Get a local user of an Arc-enabled machine.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void getALocalUserOfAnArcEnabledMachine(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.arcMachineInventoryUsers()
            .getWithResponse("myResourceGroup", "myArcMachine", "sample1", com.azure.core.util.Context.NONE);
    }
}
```

### ArcMachineInventoryUsers_List

```java
/**
 * Samples for ArcMachineInventoryUsers List.
 */
public final class ArcMachineInventoryUsersListSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/arcMachineInventoryUsersList.json
     */
    /**
     * Sample code: List the local users of an Arc-enabled machine.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void listTheLocalUsersOfAnArcEnabledMachine(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.arcMachineInventoryUsers().list("myResourceGroup", "myArcMachine", com.azure.core.util.Context.NONE);
    }
}
```

### ArcMachineInventoryWindowsRoles_Get

```java
/**
 * Samples for ArcMachineInventoryWindowsRoles Get.
 */
public final class ArcMachineInventoryWindowsRolesGetSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/arcMachineInventoryWindowsRolesGet.json
     */
    /**
     * Sample code: Get a Windows role of an Arc-enabled machine.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void getAWindowsRoleOfAnArcEnabledMachine(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.arcMachineInventoryWindowsRoles()
            .getWithResponse("myResourceGroup", "myArcMachine", "sample1", com.azure.core.util.Context.NONE);
    }
}
```

### ArcMachineInventoryWindowsRoles_List

```java
/**
 * Samples for ArcMachineInventoryWindowsRoles List.
 */
public final class ArcMachineInventoryWindowsRolesListSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/arcMachineInventoryWindowsRolesList.json
     */
    /**
     * Sample code: List the Windows roles of an Arc-enabled machine.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void listTheWindowsRolesOfAnArcEnabledMachine(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.arcMachineInventoryWindowsRoles()
            .list("myResourceGroup", "myArcMachine", com.azure.core.util.Context.NONE);
    }
}
```

### GuestConfigurationAssignmentReports_Get

```java
/**
 * Samples for GuestConfigurationAssignmentReports Get.
 */
public final class GuestConfigurationAssignmentReportsGetSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/getGuestConfigurationAssignmentReportById.json
     */
    /**
     * Sample code: Get a guest configuration assignment report by Id for a virtual machine.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void getAGuestConfigurationAssignmentReportByIdForAVirtualMachine(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.guestConfigurationAssignmentReports()
            .getWithResponse("myResourceGroupName", "AuditSecureProtocol", "7367cbb8-ae99-47d0-a33b-a283564d2cb1",
                "myvm", com.azure.core.util.Context.NONE);
    }
}
```

### GuestConfigurationAssignmentReports_List

```java
/**
 * Samples for GuestConfigurationAssignmentReports List.
 */
public final class GuestConfigurationAssignmentReportsListSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/listAllGuestConfigurationAssignmentReports.json
     */
    /**
     * Sample code: List all guest configuration assignments for a virtual machine.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void listAllGuestConfigurationAssignmentsForAVirtualMachine(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.guestConfigurationAssignmentReports()
            .listWithResponse("myResourceGroupName", "AuditSecureProtocol", "myVMName",
                com.azure.core.util.Context.NONE);
    }
}
```

### GuestConfigurationAssignmentReportsVMSS_Get

```java
/**
 * Samples for GuestConfigurationAssignmentReportsVMSS Get.
 */
public final class GuestConfigurationAssignmentReportsVMSSGetSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/getVMSSGuestConfigurationAssignmentReportById.json
     */
    /**
     * Sample code: Get a guest configuration assignment report by Id for a virtual machine scale set.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void getAGuestConfigurationAssignmentReportByIdForAVirtualMachineScaleSet(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.guestConfigurationAssignmentReportsVMSS()
            .getWithResponse("myResourceGroupName", "myvmss", "AuditSecureProtocol",
                "7367cbb8-ae99-47d0-a33b-a283564d2cb1", com.azure.core.util.Context.NONE);
    }
}
```

### GuestConfigurationAssignmentReportsVMSS_List

```java
/**
 * Samples for GuestConfigurationAssignmentReportsVMSS List.
 */
public final class GuestConfigurationAssignmentReportsVMSSListSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/listAllVMSSGuestConfigurationAssignmentReports.json
     */
    /**
     * Sample code: List all reports for the VMSS guest configuration assignment with latest report first.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void listAllReportsForTheVMSSGuestConfigurationAssignmentWithLatestReportFirst(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.guestConfigurationAssignmentReportsVMSS()
            .list("myResourceGroupName", "myVMSSName", "AuditSecureProtocol", com.azure.core.util.Context.NONE);
    }
}
```

### GuestConfigurationAssignments_CreateOrUpdate

```java
import com.azure.resourcemanager.guestconfiguration.models.AssignmentType;
import com.azure.resourcemanager.guestconfiguration.models.ConfigurationParameter;
import com.azure.resourcemanager.guestconfiguration.models.GuestConfigurationAssignmentProperties;
import com.azure.resourcemanager.guestconfiguration.models.GuestConfigurationNavigation;
import java.util.Arrays;

/**
 * Samples for GuestConfigurationAssignments CreateOrUpdate.
 */
public final class GuestConfigurationAssignmentsCreateOrUpdateSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/createOrUpdateGuestConfigurationAssignment.json
     */
    /**
     * Sample code: Create or update guest configuration assignment.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void createOrUpdateGuestConfigurationAssignment(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.guestConfigurationAssignments()
            .define("NotInstalledApplicationForWindows")
            .withExistingVirtualMachine("myResourceGroupName", "myVMName")
            .withRegion("westcentralus")
            .withProperties(new GuestConfigurationAssignmentProperties()
                .withGuestConfiguration(new GuestConfigurationNavigation().withName("NotInstalledApplicationForWindows")
                    .withVersion("1.0.0.3")
                    .withContentUri("https://thisisfake/pacakge")
                    .withContentHash("123contenthash")
                    .withContentManagedIdentity("test_identity")
                    .withAssignmentType(AssignmentType.APPLY_AND_AUTO_CORRECT)
                    .withConfigurationParameter(Arrays.asList(new ConfigurationParameter()
                        .withName("[InstalledApplication]NotInstalledApplicationResource1;Name")
                        .withValue("NotePad,sql"))))
                .withContext("Azure policy"))
            .create();
    }
}
```

### GuestConfigurationAssignments_Delete

```java
/**
 * Samples for GuestConfigurationAssignments Delete.
 */
public final class GuestConfigurationAssignmentsDeleteSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/deleteGuestConfigurationAssignment.json
     */
    /**
     * Sample code: Delete an guest configuration assignment.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void deleteAnGuestConfigurationAssignment(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.guestConfigurationAssignments()
            .deleteWithResponse("myResourceGroupName", "SecureProtocol", "myVMName", com.azure.core.util.Context.NONE);
    }
}
```

### GuestConfigurationAssignments_Get

```java
/**
 * Samples for GuestConfigurationAssignments Get.
 */
public final class GuestConfigurationAssignmentsGetSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/getGuestConfigurationAssignment.json
     */
    /**
     * Sample code: Get a guest configuration assignment.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void getAGuestConfigurationAssignment(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.guestConfigurationAssignments()
            .getWithResponse("myResourceGroupName", "SecureProtocol", "myVMName", com.azure.core.util.Context.NONE);
    }
}
```

### GuestConfigurationAssignments_List

```java
/**
 * Samples for GuestConfigurationAssignments List.
 */
public final class GuestConfigurationAssignmentsListSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/listGuestConfigurationAssignments.json
     */
    /**
     * Sample code: List all guest configuration assignments for a virtual machine.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void listAllGuestConfigurationAssignmentsForAVirtualMachine(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.guestConfigurationAssignments()
            .list("myResourceGroupName", "myVMName", com.azure.core.util.Context.NONE);
    }
}
```

### GuestConfigurationAssignments_ListByResourceGroup

```java
/**
 * Samples for GuestConfigurationAssignments ListByResourceGroup.
 */
public final class GuestConfigurationAssignmentsListByResourceGroupSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/listRGGuestConfigurationAssignments.json
     */
    /**
     * Sample code: List all guest configuration assignments for a resource group.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void listAllGuestConfigurationAssignmentsForAResourceGroup(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.guestConfigurationAssignments()
            .listByResourceGroup("myResourceGroupName", com.azure.core.util.Context.NONE);
    }
}
```

### GuestConfigurationAssignments_SubscriptionList

```java
/**
 * Samples for GuestConfigurationAssignments SubscriptionList.
 */
public final class GuestConfigurationAssignmentsSubscriptionListSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/listSubGuestConfigurationAssignments.json
     */
    /**
     * Sample code: List all guest configuration assignments for a subscription.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void listAllGuestConfigurationAssignmentsForASubscription(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.guestConfigurationAssignments().subscriptionList(com.azure.core.util.Context.NONE);
    }
}
```

### GuestConfigurationAssignmentsVMSS_CreateOrUpdate

```java
import com.azure.resourcemanager.guestconfiguration.fluent.models.GuestConfigurationAssignmentInner;
import com.azure.resourcemanager.guestconfiguration.models.AssignmentType;
import com.azure.resourcemanager.guestconfiguration.models.ConfigurationParameter;
import com.azure.resourcemanager.guestconfiguration.models.GuestConfigurationAssignmentProperties;
import com.azure.resourcemanager.guestconfiguration.models.GuestConfigurationNavigation;
import java.util.Arrays;

/**
 * Samples for GuestConfigurationAssignmentsVMSS CreateOrUpdate.
 */
public final class GuestConfigurationAssignmentsVMSSCreateOrUpdateSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/createOrUpdateGuestConfigurationVMSSAssignment.json
     */
    /**
     * Sample code: Create or update guest configuration assignment.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void createOrUpdateGuestConfigurationAssignment(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.guestConfigurationAssignmentsVMSS()
            .createOrUpdateWithResponse("myResourceGroupName", "myVMSSName", "NotInstalledApplicationForWindows",
                new GuestConfigurationAssignmentInner().withLocation("westcentralus")
                    .withProperties(new GuestConfigurationAssignmentProperties().withGuestConfiguration(
                        new GuestConfigurationNavigation().withName("NotInstalledApplicationForWindows")
                            .withVersion("1.0.0.3")
                            .withContentUri("https://thisisfake/pacakge")
                            .withContentHash("123contenthash")
                            .withContentManagedIdentity("test_identity")
                            .withAssignmentType(AssignmentType.APPLY_AND_AUTO_CORRECT)
                            .withConfigurationParameter(Arrays.asList(new ConfigurationParameter()
                                .withName("[InstalledApplication]NotInstalledApplicationResource1;Name")
                                .withValue("NotePad,sql"))))
                        .withContext("Azure policy")),
                com.azure.core.util.Context.NONE);
    }
}
```

### GuestConfigurationAssignmentsVMSS_Delete

```java
/**
 * Samples for GuestConfigurationAssignmentsVMSS Delete.
 */
public final class GuestConfigurationAssignmentsVMSSDeleteSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/deleteGuestConfigurationVMSSAssignment.json
     */
    /**
     * Sample code: Delete an guest configuration assignment for VMSS.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void deleteAnGuestConfigurationAssignmentForVMSS(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.guestConfigurationAssignmentsVMSS()
            .deleteWithResponse("myResourceGroupName", "myVMSSName", "SecureProtocol",
                com.azure.core.util.Context.NONE);
    }
}
```

### GuestConfigurationAssignmentsVMSS_Get

```java
/**
 * Samples for GuestConfigurationAssignmentsVMSS Get.
 */
public final class GuestConfigurationAssignmentsVMSSGetSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/getVMSSGuestConfigurationAssignment.json
     */
    /**
     * Sample code: Get a VMSS guest configuration assignment.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void getAVMSSGuestConfigurationAssignment(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.guestConfigurationAssignmentsVMSS()
            .getWithResponse("myResourceGroupName", "myVMSSName", "SecureProtocol", com.azure.core.util.Context.NONE);
    }
}
```

### GuestConfigurationAssignmentsVMSS_List

```java
/**
 * Samples for GuestConfigurationAssignmentsVMSS List.
 */
public final class GuestConfigurationAssignmentsVMSSListSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/listVMSSGuestConfigurationAssignments.json
     */
    /**
     * Sample code: List all guest configuration assignments for VMSS.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void listAllGuestConfigurationAssignmentsForVMSS(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.guestConfigurationAssignmentsVMSS()
            .list("myResourceGroupName", "myVMSSName", com.azure.core.util.Context.NONE);
    }
}
```

### GuestConfigurationConnectedVMwarevSphereAssignments_CreateOrUpdate

```java
import com.azure.resourcemanager.guestconfiguration.fluent.models.GuestConfigurationAssignmentInner;
import com.azure.resourcemanager.guestconfiguration.models.AssignmentType;
import com.azure.resourcemanager.guestconfiguration.models.ConfigurationParameter;
import com.azure.resourcemanager.guestconfiguration.models.GuestConfigurationAssignmentProperties;
import com.azure.resourcemanager.guestconfiguration.models.GuestConfigurationNavigation;
import java.util.Arrays;

/**
 * Samples for GuestConfigurationConnectedVMwarevSphereAssignments CreateOrUpdate.
 */
public final class GuestConfigurationConnectedVMwarevSphereAssignmentsCreateOrUpdateSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/createOrUpdateGuestConfigurationConnectedVMwarevSphereAssignment.json
     */
    /**
     * Sample code: Create or update guest configuration assignment.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void createOrUpdateGuestConfigurationAssignment(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.guestConfigurationConnectedVMwarevSphereAssignments()
            .createOrUpdateWithResponse("myResourceGroupName", "myVMName", "NotInstalledApplicationForWindows",
                new GuestConfigurationAssignmentInner().withLocation("westcentralus")
                    .withProperties(new GuestConfigurationAssignmentProperties().withGuestConfiguration(
                        new GuestConfigurationNavigation().withName("NotInstalledApplicationForWindows")
                            .withVersion("1.0.0.0")
                            .withContentUri("https://thisisfake/pacakge")
                            .withContentHash("123contenthash")
                            .withAssignmentType(AssignmentType.APPLY_AND_AUTO_CORRECT)
                            .withConfigurationParameter(Arrays.asList(new ConfigurationParameter()
                                .withName("[InstalledApplication]NotInstalledApplicationResource1;Name")
                                .withValue("NotePad,sql"))))
                        .withContext("Azure policy")),
                com.azure.core.util.Context.NONE);
    }
}
```

### GuestConfigurationConnectedVMwarevSphereAssignments_Delete

```java
/**
 * Samples for GuestConfigurationConnectedVMwarevSphereAssignments Delete.
 */
public final class GuestConfigurationConnectedVMwarevSphereAssignmentsDeleteSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/deleteGuestConfigurationConnectedVMwarevSphereAssignment.json
     */
    /**
     * Sample code: Delete an guest configuration assignment.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void deleteAnGuestConfigurationAssignment(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.guestConfigurationConnectedVMwarevSphereAssignments()
            .deleteWithResponse("myResourceGroupName", "myVMName", "SecureProtocol", com.azure.core.util.Context.NONE);
    }
}
```

### GuestConfigurationConnectedVMwarevSphereAssignments_Get

```java
/**
 * Samples for GuestConfigurationConnectedVMwarevSphereAssignments Get.
 */
public final class GuestConfigurationConnectedVMwarevSphereAssignmentsGetSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/getGuestConfigurationConnectedVMwarevSphereAssignment.json
     */
    /**
     * Sample code: Get a guest configuration assignment.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void getAGuestConfigurationAssignment(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.guestConfigurationConnectedVMwarevSphereAssignments()
            .getWithResponse("myResourceGroupName", "myVMName", "SecureProtocol", com.azure.core.util.Context.NONE);
    }
}
```

### GuestConfigurationConnectedVMwarevSphereAssignments_List

```java
/**
 * Samples for GuestConfigurationConnectedVMwarevSphereAssignments List.
 */
public final class GuestConfigurationConnectedVMwarevSphereAssignmentsListSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/listGuestConfigurationConnectedVMwarevSphereAssignments.json
     */
    /**
     * Sample code: List all guest configuration assignments for a virtual machine.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void listAllGuestConfigurationAssignmentsForAVirtualMachine(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.guestConfigurationConnectedVMwarevSphereAssignments()
            .list("myResourceGroupName", "myVMName", com.azure.core.util.Context.NONE);
    }
}
```

### GuestConfigurationConnectedVMwarevSphereAssignmentsReports_Get

```java
/**
 * Samples for GuestConfigurationConnectedVMwarevSphereAssignmentsReports Get.
 */
public final class GuestConfigurationConnectedVMwarevSphereAssignmentsReportsGetSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/getGuestConfigurationConnectedVMwarevSphereAssignmentReportById.json
     */
    /**
     * Sample code: Get a guest configuration assignment report by Id for a virtual machine.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void getAGuestConfigurationAssignmentReportByIdForAVirtualMachine(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.guestConfigurationConnectedVMwarevSphereAssignmentsReports()
            .getWithResponse("myResourceGroupName", "myvm", "AuditSecureProtocol",
                "7367cbb8-ae99-47d0-a33b-a283564d2cb1", com.azure.core.util.Context.NONE);
    }
}
```

### GuestConfigurationConnectedVMwarevSphereAssignmentsReports_List

```java
/**
 * Samples for GuestConfigurationConnectedVMwarevSphereAssignmentsReports List.
 */
public final class GuestConfigurationConnectedVMwarevSphereAssignmentsReportsListSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/listAllGuestConfigurationConnectedVMwarevSphereAssignmentsReports.json
     */
    /**
     * Sample code: List all guest configuration assignments for a virtual machine.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void listAllGuestConfigurationAssignmentsForAVirtualMachine(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.guestConfigurationConnectedVMwarevSphereAssignmentsReports()
            .listWithResponse("myResourceGroupName", "myVMName", "AuditSecureProtocol",
                com.azure.core.util.Context.NONE);
    }
}
```

### GuestConfigurationHCRPAssignmentReports_Get

```java
/**
 * Samples for GuestConfigurationHCRPAssignmentReports Get.
 */
public final class GuestConfigurationHCRPAssignmentReportsGetSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/getGuestConfigurationHCRPAssignmentReportById.json
     */
    /**
     * Sample code: Get a guest configuration assignment report by Id for a virtual machine.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void getAGuestConfigurationAssignmentReportByIdForAVirtualMachine(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.guestConfigurationHCRPAssignmentReports()
            .getWithResponse("myResourceGroupName", "AuditSecureProtocol", "7367cbb8-ae99-47d0-a33b-a283564d2cb1",
                "myMachineName", com.azure.core.util.Context.NONE);
    }
}
```

### GuestConfigurationHCRPAssignmentReports_List

```java
/**
 * Samples for GuestConfigurationHCRPAssignmentReports List.
 */
public final class GuestConfigurationHCRPAssignmentReportsListSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/listAllGuestConfigurationHCRPAssignmentReports.json
     */
    /**
     * Sample code: List all guest configuration assignments for a virtual machine.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void listAllGuestConfigurationAssignmentsForAVirtualMachine(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.guestConfigurationHCRPAssignmentReports()
            .listWithResponse("myResourceGroupName", "AuditSecureProtocol", "myMachineName",
                com.azure.core.util.Context.NONE);
    }
}
```

### GuestConfigurationHCRPAssignments_CreateOrUpdate

```java
import com.azure.resourcemanager.guestconfiguration.fluent.models.GuestConfigurationAssignmentInner;
import com.azure.resourcemanager.guestconfiguration.models.AssignmentType;
import com.azure.resourcemanager.guestconfiguration.models.ConfigurationParameter;
import com.azure.resourcemanager.guestconfiguration.models.GuestConfigurationAssignmentProperties;
import com.azure.resourcemanager.guestconfiguration.models.GuestConfigurationNavigation;
import java.util.Arrays;

/**
 * Samples for GuestConfigurationHCRPAssignments CreateOrUpdate.
 */
public final class GuestConfigurationHCRPAssignmentsCreateOrUpdateSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/createOrUpdateGuestConfigurationHCRPAssignment.json
     */
    /**
     * Sample code: Create or update guest configuration assignment.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void createOrUpdateGuestConfigurationAssignment(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.guestConfigurationHCRPAssignments()
            .createOrUpdateWithResponse("NotInstalledApplicationForWindows", "myResourceGroupName", "myMachineName",
                new GuestConfigurationAssignmentInner().withLocation("westcentralus")
                    .withProperties(new GuestConfigurationAssignmentProperties().withGuestConfiguration(
                        new GuestConfigurationNavigation().withName("NotInstalledApplicationForWindows")
                            .withVersion("1.0.0.3")
                            .withContentUri("https://thisisfake/pacakge")
                            .withContentHash("123contenthash")
                            .withAssignmentType(AssignmentType.APPLY_AND_AUTO_CORRECT)
                            .withConfigurationParameter(Arrays.asList(new ConfigurationParameter()
                                .withName("[InstalledApplication]NotInstalledApplicationResource1;Name")
                                .withValue("NotePad,sql"))))
                        .withContext("Azure policy")),
                com.azure.core.util.Context.NONE);
    }
}
```

### GuestConfigurationHCRPAssignments_Delete

```java
/**
 * Samples for GuestConfigurationHCRPAssignments Delete.
 */
public final class GuestConfigurationHCRPAssignmentsDeleteSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/deleteGuestConfigurationHCRPAssignment.json
     */
    /**
     * Sample code: Delete an guest configuration assignment.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void deleteAnGuestConfigurationAssignment(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.guestConfigurationHCRPAssignments()
            .deleteWithResponse("myResourceGroupName", "SecureProtocol", "myMachineName",
                com.azure.core.util.Context.NONE);
    }
}
```

### GuestConfigurationHCRPAssignments_Get

```java
/**
 * Samples for GuestConfigurationHCRPAssignments Get.
 */
public final class GuestConfigurationHCRPAssignmentsGetSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/getGuestConfigurationHCRPAssignment.json
     */
    /**
     * Sample code: Get a guest configuration assignment.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void getAGuestConfigurationAssignment(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.guestConfigurationHCRPAssignments()
            .getWithResponse("myResourceGroupName", "SecureProtocol", "myMachineName",
                com.azure.core.util.Context.NONE);
    }
}
```

### GuestConfigurationHCRPAssignments_List

```java
/**
 * Samples for GuestConfigurationHCRPAssignments List.
 */
public final class GuestConfigurationHCRPAssignmentsListSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/listGuestConfigurationHCRPAssignments.json
     */
    /**
     * Sample code: List all guest configuration assignments for a virtual machine.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void listAllGuestConfigurationAssignmentsForAVirtualMachine(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.guestConfigurationHCRPAssignments()
            .list("myResourceGroupName", "myMachineName", com.azure.core.util.Context.NONE);
    }
}
```

### Operations_List

```java
/**
 * Samples for Operations List.
 */
public final class OperationsListSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/listOperations.json
     */
    /**
     * Sample code: Lists all of the available GuestConfiguration REST API operations.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void listsAllOfTheAvailableGuestConfigurationRESTAPIOperations(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.operations().list(com.azure.core.util.Context.NONE);
    }
}
```

### VirtualMachineInventoryApplications_Get

```java
/**
 * Samples for VirtualMachineInventoryApplications Get.
 */
public final class VirtualMachineInventoryApplicationsGetSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/virtualMachineInventoryApplicationsGet.json
     */
    /**
     * Sample code: Get a application of a virtual machine.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void getAApplicationOfAVirtualMachine(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.virtualMachineInventoryApplications()
            .getWithResponse("myResourceGroup", "myVm", "sample1", com.azure.core.util.Context.NONE);
    }
}
```

### VirtualMachineInventoryApplications_List

```java
/**
 * Samples for VirtualMachineInventoryApplications List.
 */
public final class VirtualMachineInventoryApplicationsListSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/virtualMachineInventoryApplicationsList.json
     */
    /**
     * Sample code: List the applications of a virtual machine.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void listTheApplicationsOfAVirtualMachine(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.virtualMachineInventoryApplications().list("myResourceGroup", "myVm", com.azure.core.util.Context.NONE);
    }
}
```

### VirtualMachineInventoryCertificates_Get

```java
/**
 * Samples for VirtualMachineInventoryCertificates Get.
 */
public final class VirtualMachineInventoryCertificatesGetSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/virtualMachineInventoryCertificatesGet.json
     */
    /**
     * Sample code: Get a certificate of a virtual machine.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void getACertificateOfAVirtualMachine(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.virtualMachineInventoryCertificates()
            .getWithResponse("myResourceGroup", "myVm", "sample1", com.azure.core.util.Context.NONE);
    }
}
```

### VirtualMachineInventoryCertificates_List

```java
/**
 * Samples for VirtualMachineInventoryCertificates List.
 */
public final class VirtualMachineInventoryCertificatesListSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/virtualMachineInventoryCertificatesList.json
     */
    /**
     * Sample code: List the certificates of a virtual machine.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void listTheCertificatesOfAVirtualMachine(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.virtualMachineInventoryCertificates().list("myResourceGroup", "myVm", com.azure.core.util.Context.NONE);
    }
}
```

### VirtualMachineInventoryDeviceInfos_Get

```java
/**
 * Samples for VirtualMachineInventoryDeviceInfos Get.
 */
public final class VirtualMachineInventoryDeviceInfosGetSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/virtualMachineInventoryDeviceInfosGet.json
     */
    /**
     * Sample code: Get the device information of a virtual machine.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void getTheDeviceInformationOfAVirtualMachine(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.virtualMachineInventoryDeviceInfos()
            .getWithResponse("myResourceGroup", "myVm", "sample1", com.azure.core.util.Context.NONE);
    }
}
```

### VirtualMachineInventoryDeviceInfos_List

```java
/**
 * Samples for VirtualMachineInventoryDeviceInfos List.
 */
public final class VirtualMachineInventoryDeviceInfosListSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/virtualMachineInventoryDeviceInfosList.json
     */
    /**
     * Sample code: List the device information of a virtual machine.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void listTheDeviceInformationOfAVirtualMachine(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.virtualMachineInventoryDeviceInfos().list("myResourceGroup", "myVm", com.azure.core.util.Context.NONE);
    }
}
```

### VirtualMachineInventoryFirmwareResources_Get

```java
/**
 * Samples for VirtualMachineInventoryFirmwareResources Get.
 */
public final class VirtualMachineInventoryFirmwareResourcesGetSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/virtualMachineInventoryFirmwareResourcesGet.json
     */
    /**
     * Sample code: Get a firmware resource of a virtual machine.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void getAFirmwareResourceOfAVirtualMachine(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.virtualMachineInventoryFirmwareResources()
            .getWithResponse("myResourceGroup", "myVm", "sample1", com.azure.core.util.Context.NONE);
    }
}
```

### VirtualMachineInventoryFirmwareResources_List

```java
/**
 * Samples for VirtualMachineInventoryFirmwareResources List.
 */
public final class VirtualMachineInventoryFirmwareResourcesListSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/virtualMachineInventoryFirmwareResourcesList.json
     */
    /**
     * Sample code: List the firmware resources of a virtual machine.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void listTheFirmwareResourcesOfAVirtualMachine(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.virtualMachineInventoryFirmwareResources()
            .list("myResourceGroup", "myVm", com.azure.core.util.Context.NONE);
    }
}
```

### VirtualMachineInventoryGroups_Get

```java
/**
 * Samples for VirtualMachineInventoryGroups Get.
 */
public final class VirtualMachineInventoryGroupsGetSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/virtualMachineInventoryGroupsGet.json
     */
    /**
     * Sample code: Get a local group of a virtual machine.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void getALocalGroupOfAVirtualMachine(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.virtualMachineInventoryGroups()
            .getWithResponse("myResourceGroup", "myVm", "sample1", com.azure.core.util.Context.NONE);
    }
}
```

### VirtualMachineInventoryGroups_List

```java
/**
 * Samples for VirtualMachineInventoryGroups List.
 */
public final class VirtualMachineInventoryGroupsListSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/virtualMachineInventoryGroupsList.json
     */
    /**
     * Sample code: List the local groups of a virtual machine.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void listTheLocalGroupsOfAVirtualMachine(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.virtualMachineInventoryGroups().list("myResourceGroup", "myVm", com.azure.core.util.Context.NONE);
    }
}
```

### VirtualMachineInventoryServices_Get

```java
/**
 * Samples for VirtualMachineInventoryServices Get.
 */
public final class VirtualMachineInventoryServicesGetSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/virtualMachineInventoryServicesGet.json
     */
    /**
     * Sample code: Get a service of a virtual machine.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void
        getAServiceOfAVirtualMachine(com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.virtualMachineInventoryServices()
            .getWithResponse("myResourceGroup", "myVm", "sample1", com.azure.core.util.Context.NONE);
    }
}
```

### VirtualMachineInventoryServices_List

```java
/**
 * Samples for VirtualMachineInventoryServices List.
 */
public final class VirtualMachineInventoryServicesListSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/virtualMachineInventoryServicesList.json
     */
    /**
     * Sample code: List the services of a virtual machine.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void listTheServicesOfAVirtualMachine(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.virtualMachineInventoryServices().list("myResourceGroup", "myVm", com.azure.core.util.Context.NONE);
    }
}
```

### VirtualMachineInventoryUsers_Get

```java
/**
 * Samples for VirtualMachineInventoryUsers Get.
 */
public final class VirtualMachineInventoryUsersGetSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/virtualMachineInventoryUsersGet.json
     */
    /**
     * Sample code: Get a local user of a virtual machine.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void
        getALocalUserOfAVirtualMachine(com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.virtualMachineInventoryUsers()
            .getWithResponse("myResourceGroup", "myVm", "sample1", com.azure.core.util.Context.NONE);
    }
}
```

### VirtualMachineInventoryUsers_List

```java
/**
 * Samples for VirtualMachineInventoryUsers List.
 */
public final class VirtualMachineInventoryUsersListSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/virtualMachineInventoryUsersList.json
     */
    /**
     * Sample code: List the local users of a virtual machine.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void listTheLocalUsersOfAVirtualMachine(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.virtualMachineInventoryUsers().list("myResourceGroup", "myVm", com.azure.core.util.Context.NONE);
    }
}
```

### VirtualMachineInventoryWindowsRoles_Get

```java
/**
 * Samples for VirtualMachineInventoryWindowsRoles Get.
 */
public final class VirtualMachineInventoryWindowsRolesGetSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/virtualMachineInventoryWindowsRolesGet.json
     */
    /**
     * Sample code: Get a Windows role of a virtual machine.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void getAWindowsRoleOfAVirtualMachine(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.virtualMachineInventoryWindowsRoles()
            .getWithResponse("myResourceGroup", "myVm", "sample1", com.azure.core.util.Context.NONE);
    }
}
```

### VirtualMachineInventoryWindowsRoles_List

```java
/**
 * Samples for VirtualMachineInventoryWindowsRoles List.
 */
public final class VirtualMachineInventoryWindowsRolesListSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/virtualMachineInventoryWindowsRolesList.json
     */
    /**
     * Sample code: List the Windows roles of a virtual machine.
     * 
     * @param manager Entry point to GuestConfigurationManager.
     */
    public static void listTheWindowsRolesOfAVirtualMachine(
        com.azure.resourcemanager.guestconfiguration.GuestConfigurationManager manager) {
        manager.virtualMachineInventoryWindowsRoles().list("myResourceGroup", "myVm", com.azure.core.util.Context.NONE);
    }
}
```

