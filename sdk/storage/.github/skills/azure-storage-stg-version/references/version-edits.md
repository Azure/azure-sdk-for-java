## Files to update

The current known Storage all-service-version pattern changes these files:

```text
sdk/storage/azure-storage-blob/src/main/java/com/azure/storage/blob/BlobServiceVersion.java
sdk/storage/azure-storage-common/ci.system.properties
sdk/storage/azure-storage-common/src/main/java/com/azure/storage/common/implementation/Constants.java
sdk/storage/azure-storage-file-datalake/src/main/java/com/azure/storage/file/datalake/DataLakeServiceVersion.java
sdk/storage/azure-storage-file-datalake/src/main/java/com/azure/storage/file/datalake/implementation/util/TransformUtils.java
sdk/storage/azure-storage-file-share/src/main/java/com/azure/storage/file/share/ShareServiceVersion.java
sdk/storage/azure-storage-queue/src/main/java/com/azure/storage/queue/QueueServiceVersion.java
```

Search before editing in case the repo added new Storage service-version surfaces since this skill was written:

```bash
git grep -n "Service version {@code" -- sdk/storage
git grep -n "TARGET_STORAGE_VERSION\|SAS_SERVICE_VERSION\|AZURE_LIVE_TEST_SERVICE_VERSION\|AZURE_STORAGE_SAS_SERVICE_VERSION" -- sdk/storage
```

## Edit pattern

Given:

```text
service version = 2026-10-06
enum value      = V2026_10_06
previous enum   = latest existing enum, for example V2026_06_06
```

Apply these changes:

1. In each service enum:
   - `BlobServiceVersion`
   - `DataLakeServiceVersion`
   - `ShareServiceVersion`
   - `QueueServiceVersion`

   Add the new enum after the current latest enum:

   ```java
   /**
    * Service version {@code 2026-10-06}.
    */
   V2026_10_06("2026-10-06");
   ```

   Convert the previous latest enum terminator from `;` to `,`, and update `getLatest()` to return the new enum.

2. In `sdk/storage/azure-storage-common/ci.system.properties`, update:

   ```properties
   AZURE_LIVE_TEST_SERVICE_VERSION=V2026_10_06
   AZURE_STORAGE_SAS_SERVICE_VERSION=2026-10-06
   ```

3. In `Constants.java`, update:

   ```java
   Configuration.getGlobalConfiguration().get(PROPERTY_AZURE_STORAGE_SAS_SERVICE_VERSION, "2026-10-06")
   ```

   and:

   ```java
   public static final String TARGET_STORAGE_VERSION = "2026-10-06";
   ```

4. In `TransformUtils.java`, update `toBlobServiceVersion(DataLakeServiceVersion version)` to map the new Data Lake enum to the matching Blob enum:

   ```java
   case V2026_10_06:
       return BlobServiceVersion.V2026_10_06;
   ```
