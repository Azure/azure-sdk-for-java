# Code snippets and samples


## ArcApplications

- [Get](#arcapplications_get)
- [List](#arcapplications_list)

## ArcCertificates

- [Get](#arccertificates_get)
- [List](#arccertificates_list)

## ArcDeviceInfos

- [Get](#arcdeviceinfos_get)
- [List](#arcdeviceinfos_list)

## ArcFirmwareResources

- [Get](#arcfirmwareresources_get)
- [List](#arcfirmwareresources_list)

## ArcGroups

- [Get](#arcgroups_get)
- [List](#arcgroups_list)

## ArcServices

- [Get](#arcservices_get)
- [List](#arcservices_list)

## ArcUsers

- [Get](#arcusers_get)
- [List](#arcusers_list)

## ArcWindowsRoles

- [Get](#arcwindowsroles_get)
- [List](#arcwindowsroles_list)

## Operations

- [List](#operations_list)

## VmApplications

- [Get](#vmapplications_get)
- [List](#vmapplications_list)

## VmCertificates

- [Get](#vmcertificates_get)
- [List](#vmcertificates_list)

## VmDeviceInfos

- [Get](#vmdeviceinfos_get)
- [List](#vmdeviceinfos_list)

## VmFirmwareResources

- [Get](#vmfirmwareresources_get)
- [List](#vmfirmwareresources_list)

## VmGroups

- [Get](#vmgroups_get)
- [List](#vmgroups_list)

## VmServices

- [Get](#vmservices_get)
- [List](#vmservices_list)

## VmUsers

- [Get](#vmusers_get)
- [List](#vmusers_list)

## VmWindowsRoles

- [Get](#vmwindowsroles_get)
- [List](#vmwindowsroles_list)
### ArcApplications_Get

```java
/**
 * Samples for ArcApplications Get.
 */
public final class ArcApplicationsGetSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/getArcApplication.json
     */
    /**
     * Sample code: Get an application inventory item for an Arc machine.
     * 
     * @param manager Entry point to GuestConfigurationInventoryManager.
     */
    public static void getAnApplicationInventoryItemForAnArcMachine(
        com.azure.resourcemanager.guestconfiguration.inventory.GuestConfigurationInventoryManager manager) {
        manager.arcApplications()
            .getWithResponse("myResourceGroupName", "myMachineName", "GoogleChrome", com.azure.core.util.Context.NONE);
    }
}
```

### ArcApplications_List

```java
/**
 * Samples for ArcApplications List.
 */
public final class ArcApplicationsListSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/listArcApplications.json
     */
    /**
     * Sample code: List all application inventory items for an Arc machine.
     * 
     * @param manager Entry point to GuestConfigurationInventoryManager.
     */
    public static void listAllApplicationInventoryItemsForAnArcMachine(
        com.azure.resourcemanager.guestconfiguration.inventory.GuestConfigurationInventoryManager manager) {
        manager.arcApplications().list("myResourceGroupName", "myMachineName", com.azure.core.util.Context.NONE);
    }
}
```

### ArcCertificates_Get

```java
/**
 * Samples for ArcCertificates Get.
 */
public final class ArcCertificatesGetSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/getArcCertificate.json
     */
    /**
     * Sample code: Get a certificate inventory item for an Arc machine.
     * 
     * @param manager Entry point to GuestConfigurationInventoryManager.
     */
    public static void getACertificateInventoryItemForAnArcMachine(
        com.azure.resourcemanager.guestconfiguration.inventory.GuestConfigurationInventoryManager manager) {
        manager.arcCertificates()
            .getWithResponse("myResourceGroupName", "myMachineName", "A1B2C3D4E5F6A7B8C9D0E1F2A3B4C5D6E7F8A9B0",
                com.azure.core.util.Context.NONE);
    }
}
```

### ArcCertificates_List

```java
/**
 * Samples for ArcCertificates List.
 */
public final class ArcCertificatesListSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/listArcCertificates.json
     */
    /**
     * Sample code: List all certificate inventory items for an Arc machine.
     * 
     * @param manager Entry point to GuestConfigurationInventoryManager.
     */
    public static void listAllCertificateInventoryItemsForAnArcMachine(
        com.azure.resourcemanager.guestconfiguration.inventory.GuestConfigurationInventoryManager manager) {
        manager.arcCertificates().list("myResourceGroupName", "myMachineName", com.azure.core.util.Context.NONE);
    }
}
```

### ArcDeviceInfos_Get

```java
/**
 * Samples for ArcDeviceInfos Get.
 */
public final class ArcDeviceInfosGetSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/getArcDeviceInfo.json
     */
    /**
     * Sample code: Get a device info inventory item for an Arc machine.
     * 
     * @param manager Entry point to GuestConfigurationInventoryManager.
     */
    public static void getADeviceInfoInventoryItemForAnArcMachine(
        com.azure.resourcemanager.guestconfiguration.inventory.GuestConfigurationInventoryManager manager) {
        manager.arcDeviceInfos()
            .getWithResponse("myResourceGroupName", "myMachineName", "MyPC", com.azure.core.util.Context.NONE);
    }
}
```

### ArcDeviceInfos_List

```java
/**
 * Samples for ArcDeviceInfos List.
 */
public final class ArcDeviceInfosListSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/listArcDeviceInfos.json
     */
    /**
     * Sample code: List all device info inventory items for an Arc machine.
     * 
     * @param manager Entry point to GuestConfigurationInventoryManager.
     */
    public static void listAllDeviceInfoInventoryItemsForAnArcMachine(
        com.azure.resourcemanager.guestconfiguration.inventory.GuestConfigurationInventoryManager manager) {
        manager.arcDeviceInfos().list("myResourceGroupName", "myMachineName", com.azure.core.util.Context.NONE);
    }
}
```

### ArcFirmwareResources_Get

```java
/**
 * Samples for ArcFirmwareResources Get.
 */
public final class ArcFirmwareResourcesGetSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/getArcFirmwareResource.json
     */
    /**
     * Sample code: Get a firmware inventory item for an Arc machine.
     * 
     * @param manager Entry point to GuestConfigurationInventoryManager.
     */
    public static void getAFirmwareInventoryItemForAnArcMachine(
        com.azure.resourcemanager.guestconfiguration.inventory.GuestConfigurationInventoryManager manager) {
        manager.arcFirmwareResources()
            .getWithResponse("myResourceGroupName", "myMachineName", "1b9a7a11-7f5c-48c6-90c8-726c10bc5dea",
                com.azure.core.util.Context.NONE);
    }
}
```

### ArcFirmwareResources_List

```java
/**
 * Samples for ArcFirmwareResources List.
 */
public final class ArcFirmwareResourcesListSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/listArcFirmwareResources.json
     */
    /**
     * Sample code: List all firmware inventory items for an Arc machine.
     * 
     * @param manager Entry point to GuestConfigurationInventoryManager.
     */
    public static void listAllFirmwareInventoryItemsForAnArcMachine(
        com.azure.resourcemanager.guestconfiguration.inventory.GuestConfigurationInventoryManager manager) {
        manager.arcFirmwareResources().list("myResourceGroupName", "myMachineName", com.azure.core.util.Context.NONE);
    }
}
```

### ArcGroups_Get

```java
/**
 * Samples for ArcGroups Get.
 */
public final class ArcGroupsGetSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/getArcGroup.json
     */
    /**
     * Sample code: Get a group inventory item for an Arc machine.
     * 
     * @param manager Entry point to GuestConfigurationInventoryManager.
     */
    public static void getAGroupInventoryItemForAnArcMachine(
        com.azure.resourcemanager.guestconfiguration.inventory.GuestConfigurationInventoryManager manager) {
        manager.arcGroups()
            .getWithResponse("myResourceGroupName", "myMachineName", "Administrators",
                com.azure.core.util.Context.NONE);
    }
}
```

### ArcGroups_List

```java
/**
 * Samples for ArcGroups List.
 */
public final class ArcGroupsListSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/listArcGroups.json
     */
    /**
     * Sample code: List all group inventory items for an Arc machine.
     * 
     * @param manager Entry point to GuestConfigurationInventoryManager.
     */
    public static void listAllGroupInventoryItemsForAnArcMachine(
        com.azure.resourcemanager.guestconfiguration.inventory.GuestConfigurationInventoryManager manager) {
        manager.arcGroups().list("myResourceGroupName", "myMachineName", com.azure.core.util.Context.NONE);
    }
}
```

### ArcServices_Get

```java
/**
 * Samples for ArcServices Get.
 */
public final class ArcServicesGetSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/getArcService.json
     */
    /**
     * Sample code: Get a service inventory item for an Arc machine.
     * 
     * @param manager Entry point to GuestConfigurationInventoryManager.
     */
    public static void getAServiceInventoryItemForAnArcMachine(
        com.azure.resourcemanager.guestconfiguration.inventory.GuestConfigurationInventoryManager manager) {
        manager.arcServices()
            .getWithResponse("myResourceGroupName", "myMachineName", "W3SVC", com.azure.core.util.Context.NONE);
    }
}
```

### ArcServices_List

```java
/**
 * Samples for ArcServices List.
 */
public final class ArcServicesListSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/listArcServices.json
     */
    /**
     * Sample code: List all service inventory items for an Arc machine.
     * 
     * @param manager Entry point to GuestConfigurationInventoryManager.
     */
    public static void listAllServiceInventoryItemsForAnArcMachine(
        com.azure.resourcemanager.guestconfiguration.inventory.GuestConfigurationInventoryManager manager) {
        manager.arcServices().list("myResourceGroupName", "myMachineName", com.azure.core.util.Context.NONE);
    }
}
```

### ArcUsers_Get

```java
/**
 * Samples for ArcUsers Get.
 */
public final class ArcUsersGetSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/getArcUser.json
     */
    /**
     * Sample code: Get a user account inventory item for an Arc machine.
     * 
     * @param manager Entry point to GuestConfigurationInventoryManager.
     */
    public static void getAUserAccountInventoryItemForAnArcMachine(
        com.azure.resourcemanager.guestconfiguration.inventory.GuestConfigurationInventoryManager manager) {
        manager.arcUsers()
            .getWithResponse("myResourceGroupName", "myMachineName", "jsmith", com.azure.core.util.Context.NONE);
    }
}
```

### ArcUsers_List

```java
/**
 * Samples for ArcUsers List.
 */
public final class ArcUsersListSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/listArcUsers.json
     */
    /**
     * Sample code: List all user account inventory items for an Arc machine.
     * 
     * @param manager Entry point to GuestConfigurationInventoryManager.
     */
    public static void listAllUserAccountInventoryItemsForAnArcMachine(
        com.azure.resourcemanager.guestconfiguration.inventory.GuestConfigurationInventoryManager manager) {
        manager.arcUsers().list("myResourceGroupName", "myMachineName", com.azure.core.util.Context.NONE);
    }
}
```

### ArcWindowsRoles_Get

```java
/**
 * Samples for ArcWindowsRoles Get.
 */
public final class ArcWindowsRolesGetSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/getArcWindowsRole.json
     */
    /**
     * Sample code: Get a windows role inventory item for an Arc machine.
     * 
     * @param manager Entry point to GuestConfigurationInventoryManager.
     */
    public static void getAWindowsRoleInventoryItemForAnArcMachine(
        com.azure.resourcemanager.guestconfiguration.inventory.GuestConfigurationInventoryManager manager) {
        manager.arcWindowsRoles()
            .getWithResponse("myResourceGroupName", "myMachineName", "AD-Domain-Services",
                com.azure.core.util.Context.NONE);
    }
}
```

### ArcWindowsRoles_List

```java
/**
 * Samples for ArcWindowsRoles List.
 */
public final class ArcWindowsRolesListSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/listArcWindowsRoles.json
     */
    /**
     * Sample code: List all windows role inventory items for an Arc machine.
     * 
     * @param manager Entry point to GuestConfigurationInventoryManager.
     */
    public static void listAllWindowsRoleInventoryItemsForAnArcMachine(
        com.azure.resourcemanager.guestconfiguration.inventory.GuestConfigurationInventoryManager manager) {
        manager.arcWindowsRoles().list("myResourceGroupName", "myMachineName", com.azure.core.util.Context.NONE);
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
     * Sample code: Lists all of the available GuestConfiguration Inventory REST API operations.
     * 
     * @param manager Entry point to GuestConfigurationInventoryManager.
     */
    public static void listsAllOfTheAvailableGuestConfigurationInventoryRESTAPIOperations(
        com.azure.resourcemanager.guestconfiguration.inventory.GuestConfigurationInventoryManager manager) {
        manager.operations().list(com.azure.core.util.Context.NONE);
    }
}
```

### VmApplications_Get

```java
/**
 * Samples for VmApplications Get.
 */
public final class VmApplicationsGetSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/getVmApplication.json
     */
    /**
     * Sample code: Get an application inventory item for a virtual machine.
     * 
     * @param manager Entry point to GuestConfigurationInventoryManager.
     */
    public static void getAnApplicationInventoryItemForAVirtualMachine(
        com.azure.resourcemanager.guestconfiguration.inventory.GuestConfigurationInventoryManager manager) {
        manager.vmApplications()
            .getWithResponse("myResourceGroupName", "myVmName", "GoogleChrome", com.azure.core.util.Context.NONE);
    }
}
```

### VmApplications_List

```java
/**
 * Samples for VmApplications List.
 */
public final class VmApplicationsListSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/listVmApplications.json
     */
    /**
     * Sample code: List all application inventory items for a virtual machine.
     * 
     * @param manager Entry point to GuestConfigurationInventoryManager.
     */
    public static void listAllApplicationInventoryItemsForAVirtualMachine(
        com.azure.resourcemanager.guestconfiguration.inventory.GuestConfigurationInventoryManager manager) {
        manager.vmApplications().list("myResourceGroupName", "myVMName", com.azure.core.util.Context.NONE);
    }
}
```

### VmCertificates_Get

```java
/**
 * Samples for VmCertificates Get.
 */
public final class VmCertificatesGetSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/getVmCertificate.json
     */
    /**
     * Sample code: Get a certificate inventory item for a virtual machine.
     * 
     * @param manager Entry point to GuestConfigurationInventoryManager.
     */
    public static void getACertificateInventoryItemForAVirtualMachine(
        com.azure.resourcemanager.guestconfiguration.inventory.GuestConfigurationInventoryManager manager) {
        manager.vmCertificates()
            .getWithResponse("myResourceGroupName", "myVmName", "A1B2C3D4E5F6A7B8C9D0E1F2A3B4C5D6E7F8A9B0",
                com.azure.core.util.Context.NONE);
    }
}
```

### VmCertificates_List

```java
/**
 * Samples for VmCertificates List.
 */
public final class VmCertificatesListSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/listVmCertificates.json
     */
    /**
     * Sample code: List all certificate inventory items for a virtual machine.
     * 
     * @param manager Entry point to GuestConfigurationInventoryManager.
     */
    public static void listAllCertificateInventoryItemsForAVirtualMachine(
        com.azure.resourcemanager.guestconfiguration.inventory.GuestConfigurationInventoryManager manager) {
        manager.vmCertificates().list("myResourceGroupName", "myVMName", com.azure.core.util.Context.NONE);
    }
}
```

### VmDeviceInfos_Get

```java
/**
 * Samples for VmDeviceInfos Get.
 */
public final class VmDeviceInfosGetSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/getVmDeviceInfo.json
     */
    /**
     * Sample code: Get a device info inventory item for a virtual machine.
     * 
     * @param manager Entry point to GuestConfigurationInventoryManager.
     */
    public static void getADeviceInfoInventoryItemForAVirtualMachine(
        com.azure.resourcemanager.guestconfiguration.inventory.GuestConfigurationInventoryManager manager) {
        manager.vmDeviceInfos()
            .getWithResponse("myResourceGroupName", "myVmName", "MyPC", com.azure.core.util.Context.NONE);
    }
}
```

### VmDeviceInfos_List

```java
/**
 * Samples for VmDeviceInfos List.
 */
public final class VmDeviceInfosListSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/listVmDeviceInfos.json
     */
    /**
     * Sample code: List all device info inventory items for a virtual machine.
     * 
     * @param manager Entry point to GuestConfigurationInventoryManager.
     */
    public static void listAllDeviceInfoInventoryItemsForAVirtualMachine(
        com.azure.resourcemanager.guestconfiguration.inventory.GuestConfigurationInventoryManager manager) {
        manager.vmDeviceInfos().list("myResourceGroupName", "myVMName", com.azure.core.util.Context.NONE);
    }
}
```

### VmFirmwareResources_Get

```java
/**
 * Samples for VmFirmwareResources Get.
 */
public final class VmFirmwareResourcesGetSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/getVmFirmwareResource.json
     */
    /**
     * Sample code: Get a firmware inventory item for a virtual machine.
     * 
     * @param manager Entry point to GuestConfigurationInventoryManager.
     */
    public static void getAFirmwareInventoryItemForAVirtualMachine(
        com.azure.resourcemanager.guestconfiguration.inventory.GuestConfigurationInventoryManager manager) {
        manager.vmFirmwareResources()
            .getWithResponse("myResourceGroupName", "myVmName", "1b9a7a11-7f5c-48c6-90c8-726c10bc5dea",
                com.azure.core.util.Context.NONE);
    }
}
```

### VmFirmwareResources_List

```java
/**
 * Samples for VmFirmwareResources List.
 */
public final class VmFirmwareResourcesListSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/listVmFirmwareResources.json
     */
    /**
     * Sample code: List all firmware inventory items for a virtual machine.
     * 
     * @param manager Entry point to GuestConfigurationInventoryManager.
     */
    public static void listAllFirmwareInventoryItemsForAVirtualMachine(
        com.azure.resourcemanager.guestconfiguration.inventory.GuestConfigurationInventoryManager manager) {
        manager.vmFirmwareResources().list("myResourceGroupName", "myVMName", com.azure.core.util.Context.NONE);
    }
}
```

### VmGroups_Get

```java
/**
 * Samples for VmGroups Get.
 */
public final class VmGroupsGetSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/getVmGroup.json
     */
    /**
     * Sample code: Get a group inventory item for a virtual machine.
     * 
     * @param manager Entry point to GuestConfigurationInventoryManager.
     */
    public static void getAGroupInventoryItemForAVirtualMachine(
        com.azure.resourcemanager.guestconfiguration.inventory.GuestConfigurationInventoryManager manager) {
        manager.vmGroups()
            .getWithResponse("myResourceGroupName", "myVmName", "Administrators", com.azure.core.util.Context.NONE);
    }
}
```

### VmGroups_List

```java
/**
 * Samples for VmGroups List.
 */
public final class VmGroupsListSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/listVmGroups.json
     */
    /**
     * Sample code: List all group inventory items for a virtual machine.
     * 
     * @param manager Entry point to GuestConfigurationInventoryManager.
     */
    public static void listAllGroupInventoryItemsForAVirtualMachine(
        com.azure.resourcemanager.guestconfiguration.inventory.GuestConfigurationInventoryManager manager) {
        manager.vmGroups().list("myResourceGroupName", "myVMName", com.azure.core.util.Context.NONE);
    }
}
```

### VmServices_Get

```java
/**
 * Samples for VmServices Get.
 */
public final class VmServicesGetSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/getVmService.json
     */
    /**
     * Sample code: Get a service inventory item for a virtual machine.
     * 
     * @param manager Entry point to GuestConfigurationInventoryManager.
     */
    public static void getAServiceInventoryItemForAVirtualMachine(
        com.azure.resourcemanager.guestconfiguration.inventory.GuestConfigurationInventoryManager manager) {
        manager.vmServices()
            .getWithResponse("myResourceGroupName", "myVmName", "W3SVC", com.azure.core.util.Context.NONE);
    }
}
```

### VmServices_List

```java
/**
 * Samples for VmServices List.
 */
public final class VmServicesListSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/listVmServices.json
     */
    /**
     * Sample code: List all service inventory items for a virtual machine.
     * 
     * @param manager Entry point to GuestConfigurationInventoryManager.
     */
    public static void listAllServiceInventoryItemsForAVirtualMachine(
        com.azure.resourcemanager.guestconfiguration.inventory.GuestConfigurationInventoryManager manager) {
        manager.vmServices().list("myResourceGroupName", "myVMName", com.azure.core.util.Context.NONE);
    }
}
```

### VmUsers_Get

```java
/**
 * Samples for VmUsers Get.
 */
public final class VmUsersGetSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/getVmUser.json
     */
    /**
     * Sample code: Get a user account inventory item for a virtual machine.
     * 
     * @param manager Entry point to GuestConfigurationInventoryManager.
     */
    public static void getAUserAccountInventoryItemForAVirtualMachine(
        com.azure.resourcemanager.guestconfiguration.inventory.GuestConfigurationInventoryManager manager) {
        manager.vmUsers()
            .getWithResponse("myResourceGroupName", "myVmName", "jsmith", com.azure.core.util.Context.NONE);
    }
}
```

### VmUsers_List

```java
/**
 * Samples for VmUsers List.
 */
public final class VmUsersListSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/listVmUsers.json
     */
    /**
     * Sample code: List all user account inventory items for a virtual machine.
     * 
     * @param manager Entry point to GuestConfigurationInventoryManager.
     */
    public static void listAllUserAccountInventoryItemsForAVirtualMachine(
        com.azure.resourcemanager.guestconfiguration.inventory.GuestConfigurationInventoryManager manager) {
        manager.vmUsers().list("myResourceGroupName", "myVMName", com.azure.core.util.Context.NONE);
    }
}
```

### VmWindowsRoles_Get

```java
/**
 * Samples for VmWindowsRoles Get.
 */
public final class VmWindowsRolesGetSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/getVmWindowsRole.json
     */
    /**
     * Sample code: Get a windows role inventory item for a virtual machine.
     * 
     * @param manager Entry point to GuestConfigurationInventoryManager.
     */
    public static void getAWindowsRoleInventoryItemForAVirtualMachine(
        com.azure.resourcemanager.guestconfiguration.inventory.GuestConfigurationInventoryManager manager) {
        manager.vmWindowsRoles()
            .getWithResponse("myResourceGroupName", "myVmName", "AD-Domain-Services", com.azure.core.util.Context.NONE);
    }
}
```

### VmWindowsRoles_List

```java
/**
 * Samples for VmWindowsRoles List.
 */
public final class VmWindowsRolesListSamples {
    /*
     * x-ms-original-file: 2026-03-19-preview/listVmWindowsRoles.json
     */
    /**
     * Sample code: List all windows role inventory items for a virtual machine.
     * 
     * @param manager Entry point to GuestConfigurationInventoryManager.
     */
    public static void listAllWindowsRoleInventoryItemsForAVirtualMachine(
        com.azure.resourcemanager.guestconfiguration.inventory.GuestConfigurationInventoryManager manager) {
        manager.vmWindowsRoles().list("myResourceGroupName", "myVMName", com.azure.core.util.Context.NONE);
    }
}
```

