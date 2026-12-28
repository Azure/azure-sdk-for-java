## Validation

Run the smallest useful checks first:

```bash
git diff --check
git diff -- sdk/storage/azure-storage-blob/src/main/java/com/azure/storage/blob/BlobServiceVersion.java \
  sdk/storage/azure-storage-common/ci.system.properties \
  sdk/storage/azure-storage-common/src/main/java/com/azure/storage/common/implementation/Constants.java \
  sdk/storage/azure-storage-file-datalake/src/main/java/com/azure/storage/file/datalake/DataLakeServiceVersion.java \
  sdk/storage/azure-storage-file-datalake/src/main/java/com/azure/storage/file/datalake/implementation/util/TransformUtils.java \
  sdk/storage/azure-storage-file-share/src/main/java/com/azure/storage/file/share/ShareServiceVersion.java \
  sdk/storage/azure-storage-queue/src/main/java/com/azure/storage/queue/QueueServiceVersion.java
```

If the user asks for build/test validation, prefer targeted Storage checks for the touched modules instead of full repo validation.
