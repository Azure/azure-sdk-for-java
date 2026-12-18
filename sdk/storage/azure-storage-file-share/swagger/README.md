# Azure File Storage for Java

> see https://aka.ms/autorest

### Setup

> see https://github.com/Azure/autorest.java

### Generation
> see https://github.com/Azure/autorest.java/releases for the latest version of autorest
```ps
cd <swagger-folder>
autorest
```

The input is provisionally pinned to [the change feed header Swagger PR](https://github.com/Azure/azure-rest-api-specs/pull/48967).
After that PR is merged, restore the input URL to specs `main` and verify regeneration before release.

### Code generation settings
``` yaml
use: '@autorest/java@4.1.63'
input-file: https://raw.githubusercontent.com/browndav-msft/azure-rest-api-specs/a6d7e2f774e307db4533d87be6d40e90b35496a9/specification/storage/data-plane/FileStorage/stable/2027-03-07/file.json
java: true
output-folder: ../
namespace: com.azure.storage.file.share
generate-client-as-impl: true
license-header: MICROSOFT_MIT_SMALL
enable-sync-stack: true
default-http-exception-type: com.azure.storage.file.share.implementation.models.ShareStorageExceptionInternal
models-subpackage: implementation.models
custom-types-subpackage: models
custom-types: ShareFileHttpHeaders,ShareServiceProperties,ShareCorsRule,Range,FileRange,ClearRange,ShareFileRangeList,CopyStatusType,ShareSignedIdentifier,SourceModifiedAccessConditions,ShareErrorCode,StorageServiceProperties,ShareMetrics,ShareAccessPolicy,ShareFileDownloadHeaders,LeaseDurationType,LeaseStateType,LeaseStatusType,PermissionCopyModeType,ShareAccessTier,ShareRootSquash,ShareRetentionPolicy,ShareProtocolSettings,ShareSmbSettings,SmbMultichannel,FileLastWrittenMode,ShareTokenIntent,ShareFileHandleAccessRights,FilePermissionFormat,NfsFileType,ModeCopyMode,OwnerCopyMode,UserDelegationKey,ShareNfsSettingsEncryptionInTransit,ShareSmbSettingsEncryptionInTransit,ShareNfsSettings,FilePropertySemantics
customization-class: src/main/java/ShareStorageCustomization.java
use-input-stream-for-binary: true
disable-client-builder: true
```

### Query Parameters
``` yaml
directive:
- from: swagger-document
  where: $.parameters
  transform: >
    if (!$.DirectoryPath) {
        $.DirectoryPath = {
            "name": "directoryPath",
            "in": "path",
            "description": "The path of the target directory.",
            "required": true,
            "type": "string",
            "x-ms-parameter-location": "method",
            "x-ms-skip-url-encoding": false
        };
    }
    if (!$.FilePath) {
        $.FilePath = {
            "name": "filePath",
            "in": "path",
            "description": "The path of the target file.",
            "required": true,
            "type": "string",
            "x-ms-parameter-location": "method",
            "x-ms-skip-url-encoding": false
        };
    }
    if (!$.ShareName) {
        $.ShareName = {
            "name": "shareName",
            "in": "path",
            "description": "The name of the target share.",
            "required": true,
            "type": "string",
            "x-ms-parameter-location": "method"
        };
    }
```

### Remove directoryPath from path params
``` yaml
directive:
- from: swagger-document
  where: $["x-ms-paths"]
  transform: >
    for (const property in $)
    {
        if (property.includes("/{shareName}/{directory}/{fileName}"))
        {
            $[property]["parameters"] = $[property]["parameters"].filter(function(param) {return (typeof param['$ref'] === "undefined") || (false == param['$ref'].endsWith("#/parameters/DirectoryPath"))});
        }
    }
```

### /{shareName}/{directoryPath}?restype=directory
``` yaml
directive:
- from: swagger-document
  where: $["x-ms-paths"]
  transform: >
        const op = $["/{shareName}/{directory}?restype=directory"];
        op.put.responses["201"].headers["x-ms-file-creation-time"].format = "date-time";
        op.put.responses["201"].headers["x-ms-file-last-write-time"].format = "date-time";
        op.put.responses["201"].headers["x-ms-file-change-time"].format = "date-time";
        op.get.responses["200"].headers["x-ms-file-creation-time"].format = "date-time";
        op.get.responses["200"].headers["x-ms-file-last-write-time"].format = "date-time";
        op.get.responses["200"].headers["x-ms-file-change-time"].format = "date-time";
```

### /{shareName}
``` yaml
directive:
- from: swagger-document
  where: $["x-ms-paths"]
  transform: >
        const op = $["/{shareName}"];
        op.head.responses["200"].headers["x-ms-file-creation-time"].format = "date-time";
        op.head.responses["200"].headers["x-ms-file-last-write-time"].format = "date-time";
        op.head.responses["200"].headers["x-ms-file-change-time"].format = "date-time";
```

### /{shareName}?comp=hardlinks
``` yaml
directive:
- from: swagger-document
  where: $["x-ms-paths"]
  transform: >
        const op = $["/{shareName}?comp=hardlinks"];
        op.get.responses["200"].headers["x-ms-file-creation-time"].format = "date-time";
        op.get.responses["200"].headers["x-ms-file-last-write-time"].format = "date-time";
        op.get.responses["200"].headers["x-ms-file-change-time"].format = "date-time";
```

### /{shareName}/{directory}?restype=directory&comp=rename
``` yaml
directive:
- from: swagger-document
  where: $["x-ms-paths"]
  transform: >
        const op = $["/{shareName}/{directory}?restype=directory&comp=rename"];
        op.put.responses["200"].headers["x-ms-file-creation-time"].format = "date-time";
        op.put.responses["200"].headers["x-ms-file-last-write-time"].format = "date-time";
        op.put.responses["200"].headers["x-ms-file-change-time"].format = "date-time";
```

### /{shareName}/{directory}/{fileName}?restype=hardlink
``` yaml
directive:
- from: swagger-document
  where: $["x-ms-paths"]
  transform: >
        const op = $["/{shareName}/{directory}/{fileName}?restype=hardlink"];
        op.put.responses["201"].headers["x-ms-file-creation-time"].format = "date-time";
        op.put.responses["201"].headers["x-ms-file-last-write-time"].format = "date-time";
        op.put.responses["201"].headers["x-ms-file-change-time"].format = "date-time";
```

### /{shareName}/{directory}/{fileName}?restype=symboliclink
``` yaml
directive:
- from: swagger-document
  where: $["x-ms-paths"]
  transform: >
        const op = $["/{shareName}/{directory}/{fileName}?restype=symboliclink"];
        op.put.responses["201"].headers["x-ms-file-creation-time"].format = "date-time";
        op.put.responses["201"].headers["x-ms-file-last-write-time"].format = "date-time";
        op.put.responses["201"].headers["x-ms-file-change-time"].format = "date-time";
```

### /{shareName}/{directory}/{fileName}?comp=rename
``` yaml
directive:
- from: swagger-document
  where: $["x-ms-paths"]
  transform: >
        const op = $["/{shareName}/{directory}/{fileName}?comp=rename"];
        op.put.responses["200"].headers["x-ms-file-creation-time"].format = "date-time";
        op.put.responses["200"].headers["x-ms-file-last-write-time"].format = "date-time";
        op.put.responses["200"].headers["x-ms-file-change-time"].format = "date-time";
```

### /{shareName}/{directoryPath}?restype=directory&comp=properties
``` yaml
directive:
- from: swagger-document
  where: $["x-ms-paths"]
  transform: >
        const op = $["/{shareName}/{directory}?restype=directory&comp=properties"];
        op.put.responses["200"].headers["x-ms-file-creation-time"].format = "date-time";
        op.put.responses["200"].headers["x-ms-file-last-write-time"].format = "date-time";
        op.put.responses["200"].headers["x-ms-file-change-time"].format = "date-time";
```

### /{shareName}/{filePath}
``` yaml
directive:
- from: swagger-document
  where: $["x-ms-paths"]
  transform: >
    if (!$["/{shareName}/{fileName}"]) {
        const op = $["/{shareName}/{fileName}"] = $["/{shareName}/{directory}/{fileName}"];
        const path = op.put.parameters[0].$ref.replace(/[#].*$/, "#/parameters/");
        op.get.responses["200"].headers["Content-MD5"]["x-ms-client-name"] = "contentMd5";
        op.get.responses["206"].headers["Content-MD5"]["x-ms-client-name"] = "contentMd5";
        delete op.get.responses["200"].headers["x-ms-content-md5"]["x-ms-client-name"];
        delete op.get.responses["206"].headers["x-ms-content-md5"]["x-ms-client-name"];
        op.get.responses["200"].headers["x-ms-content-md5"]["x-ms-client-name"] = "FileContentMd5";
        op.get.responses["206"].headers["x-ms-content-md5"]["x-ms-client-name"] = "FileContentMd5";
        delete $["/{shareName}/{directory}/{fileName}"];
        op.put.responses["201"].headers["x-ms-file-creation-time"].format = "date-time";
        op.put.responses["201"].headers["x-ms-file-last-write-time"].format = "date-time";
        op.put.responses["201"].headers["x-ms-file-change-time"].format = "date-time";
        op.get.responses["200"].headers["x-ms-file-creation-time"].format = "date-time";
        op.get.responses["200"].headers["x-ms-file-last-write-time"].format = "date-time";
        op.get.responses["200"].headers["x-ms-file-change-time"].format = "date-time";
        op.get.responses["206"].headers["x-ms-file-creation-time"].format = "date-time";
        op.get.responses["206"].headers["x-ms-file-last-write-time"].format = "date-time";
        op.get.responses["206"].headers["x-ms-file-change-time"].format = "date-time";
        op.head.responses["200"].headers["x-ms-file-creation-time"].format = "date-time";
        op.head.responses["200"].headers["x-ms-file-last-write-time"].format = "date-time";
        op.head.responses["200"].headers["x-ms-file-change-time"].format = "date-time";
    }
```

### /{shareName}/{filePath}?comp=properties
``` yaml
directive:
- from: swagger-document
  where: $["x-ms-paths"]
  transform: >
    if (!$["/{shareName}/{fileName}?comp=properties"]) {
        const op = $["/{shareName}/{fileName}?comp=properties"] = $["/{shareName}/{directory}/{fileName}?comp=properties"];
        delete $["/{shareName}/{directory}/{fileName}?comp=properties"];
        op.put.responses["200"].headers["x-ms-file-creation-time"].format = "date-time";
        op.put.responses["200"].headers["x-ms-file-last-write-time"].format = "date-time";
        op.put.responses["200"].headers["x-ms-file-change-time"].format = "date-time";
    }
```

### /{shareName}/{filePath}?comp=range
``` yaml
directive:
- from: swagger-document
  where: $["x-ms-paths"]
  transform: >
    if (!$["/{shareName}/{fileName}?comp=range"]) {
        const op = $["/{shareName}/{fileName}?comp=range"] = $["/{shareName}/{directory}/{fileName}?comp=range"];
        op.put.parameters[3]["x-ms-enum"].name = "ShareFileRangeWriteType";
        delete $["/{shareName}/{directory}/{fileName}?comp=range"];
    }
```

``` yaml
directive:
- from: swagger-document
  where: $["x-ms-paths"]
  transform: >
    for (const property in $)
    {
        if (property.includes("/{shareName}/{directory}/{fileName}"))
        {
            var oldName = property;
            var newName = property.replace('/{shareName}/{directory}/{fileName}', '/{shareName}/{fileName}');
            $[newName] = $[oldName];
            delete $[oldName];
        }
    }
```

### SharePropertiesInternal
``` yaml
directive:
- from: swagger-document
  where: $.definitions
  transform: >
    if (!$.SharePropertiesInternal.properties.Metadata) {
        const path = $.ShareItemInternal.properties.Metadata.$ref;
        $.SharePropertiesInternal.properties.Metadata = { "$ref": path };
    }
    $.SharePropertiesInternal.properties.Etag["x-ms-client-name"] = "eTag";
    $.SharePropertiesInternal.properties.CreationTime.xml = {"name": "Creation-Time"};
```

### ShareUsageBytes
``` yaml
directive:
- from: swagger-document
  where: $.definitions.ShareStats.properties.ShareUsageBytes
  transform: >
    $.description = "The approximate size of the data stored in bytes, rounded up to the nearest gigabyte. Note that this value may not include all recently created or recently resized files.";
    $.format = "int64";
```

### ApiVersionParameter
``` yaml
directive:
- from: swagger-document
  where: $.parameters.ApiVersionParameter
  transform: >
    $.enum = [ "2019-07-07" ];
```

### Convert FileCreationTime and FileLastWriteTime and FileChangeTime to String to Support 'now'
``` yaml
directive:
- from: swagger-document
  where: $.parameters.FileCreationTime
  transform: >
    delete $.format;
- from: swagger-document
  where: $.parameters.FileLastWriteTime
  transform: >
    delete $.format;
- from: swagger-document
  where: $.parameters.FileChangeTime
  transform: >
    delete $.format;
```

### FileRangeWriteFromUrl Constant
``` yaml
directive:
- from: swagger-document
  where: $.parameters.FileRangeWriteFromUrl
  transform: >
    delete $.default;
    delete $["x-ms-enum"];
    $["x-ms-parameter-location"] = "method";
```

### ShareErrorCode
``` yaml
directive:
- from: swagger-document
  where: $.definitions.ErrorCode
  transform: >
    $["x-ms-enum"].name = "ShareErrorCode";
```

### ShareServiceProperties, ShareMetrics, ShareCorsRule, and ShareRetentionPolicy
``` yaml
directive:
- rename-model:
    from: Metrics
    to: ShareMetrics
- rename-model:
    from: CorsRule
    to: ShareCorsRule
- rename-model:
    from: RetentionPolicy
    to: ShareRetentionPolicy
- rename-model:
    from: StorageServiceProperties
    to: ShareServiceProperties
    
- from: swagger-document
  where: $.definitions
  transform: >
    $.ShareMetrics.properties.IncludeAPIs["x-ms-client-name"] = "IncludeApis";
    $.ShareServiceProperties.xml = {"name": "StorageServiceProperties"};
    $.ShareCorsRule.xml = {"name": "CorsRule"};
- from: swagger-document
  where: $.parameters
  transform: >
    $.StorageServiceProperties.name = "ShareServiceProperties";
```

### ShareAccessPolicy and ShareSignedIdentifier
``` yaml
directive:
- rename-model:
    from: SignedIdentifier
    to: ShareSignedIdentifier
- rename-model:
    from: AccessPolicy
    to: ShareAccessPolicy
    
- from: swagger-document
  where: $.definitions
  transform: >
    $.ShareSignedIdentifier.xml = {"name": "SignedIdentifier"};
    $.ShareAccessPolicy.properties.Start["x-ms-client-name"] = "StartsOn";
    $.ShareAccessPolicy.properties.Expiry["x-ms-client-name"] = "ExpiresOn";
    $.ShareAccessPolicy.properties.Permission["x-ms-client-name"] = "Permissions";
```

### Rename FileHTTPHeaders to FileHttpHeader and remove file prefix from properties
``` yaml
directive:
- from: swagger-document
  where: $.parameters
  transform: >
    $.FileCacheControl["x-ms-parameter-grouping"].name = "share-file-http-headers";
    $.FileCacheControl["x-ms-client-name"] = "cacheControl";
    $.FileContentDisposition["x-ms-parameter-grouping"].name = "share-file-http-headers";
    $.FileContentDisposition["x-ms-client-name"] = "contentDisposition";
    $.FileContentEncoding["x-ms-parameter-grouping"].name = "share-file-http-headers";
    $.FileContentEncoding["x-ms-client-name"] = "contentEncoding";
    $.FileContentLanguage["x-ms-parameter-grouping"].name = "share-file-http-headers";
    $.FileContentLanguage["x-ms-client-name"] = "contentLanguage";
    $.FileContentMD5["x-ms-parameter-grouping"].name = "share-file-http-headers";
    $.FileContentMD5["x-ms-client-name"] = "contentMd5";
    $.FileContentType["x-ms-parameter-grouping"].name = "share-file-http-headers";
    $.FileContentType["x-ms-client-name"] = "contentType";
```

### FileRangeWriteFromUrl Constant
``` yaml
directive:
- from: swagger-document
  where: $.parameters.LeaseIdOptional
  transform: >
    delete $["x-ms-parameter-grouping"];
```

### ListSharesSegment x-ms-pageable itemName
``` yaml
directive:
- from: swagger-document
  where: $["x-ms-paths"]["/?comp=list"].get
  transform: >
    $["x-ms-pageable"].itemName = "ShareItems";
```

### Delete Directory_ListFilesAndDirectoriesSegment x-ms-pageable as autorest does not currently support multiple return types for pageable
``` yaml
directive:
- from: swagger-document
  where: $["x-ms-paths"]["/{shareName}/{directory}?restype=directory&comp=list"].get
  transform: >
    delete $["x-ms-pageable"];
```

### Delete File_GetRangeList x-ms-pageable as autorest does not currently support multiple return types for pageable
``` yaml
directive:
- from: swagger-document
  where: $["x-ms-paths"]["/{shareName}/{fileName}?comp=rangelist"].get
  transform: >
    delete $["x-ms-pageable"];
```

### Change PutRange response file-last-write-time to ISO8601
``` yaml
directive:
- from: swagger-document
  where: $["x-ms-paths"]
  transform: >
    const op = $["/{shareName}/{fileName}?comp=range"];
    op.put.responses["201"].headers["x-ms-file-last-write-time"].format = "date-time";
```

### Change PutRangeFromUrl response file-last-write-time to ISO8601
``` yaml
directive:
- from: swagger-document
  where: $["x-ms-paths"]
  transform: >
    const op = $["/{shareName}/{fileName}?comp=range&fromURL"];
    op.put.responses["201"].headers["x-ms-file-last-write-time"].format = "date-time";
```

### Change ShareFileRangeList XML name to Ranges
``` yaml
directive:
- from: swagger-document
  where: $.definitions.ShareFileRangeList
  transform: >
    $.xml = {"name": "Ranges"};
```

### Rename AccessRight to ShareFileHandleAccessRights
``` yaml
directive:
- from: swagger-document
  where: $.definitions.AccessRight
  transform: >
    $.xml = {"name": "AccessRight"};
    $["x-ms-enum"].name = "ShareFileHandleAccessRights";
```

### Rename UserDelegationKey SignedOid and SignedTid
``` yaml
directive:
- from: swagger-document
  where: $.definitions.UserDelegationKey
  transform: >
    $.properties.SignedOid["x-ms-client-name"] = "signedObjectId";
    $.properties.SignedTid["x-ms-client-name"] = "signedTenantId";
    $.properties.SignedDelegatedUserTid["x-ms-client-name"] = "signedDelegatedUserTenantId";
```

### Rename KeyInfo DelegatedUserTid
``` yaml
directive:
- from: swagger-document
  where: $.definitions.KeyInfo
  transform: >
    $.properties.DelegatedUserTid["x-ms-client-name"] = "delegatedUserTenantId";
```
