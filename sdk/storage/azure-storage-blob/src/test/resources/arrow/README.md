# ListBlobs Arrow golden fixtures

These `*.arrow.base64` files are committed golden fixtures for the internal ListBlobs Arrow
deserializer tests (`BlobListArrowGoldenDecodeTests`, `BlobListArrowStreamReaderRejectionTests`).
Each one is an Apache Arrow IPC stream that has been **Base64-encoded** before being written to disk.

The tests decode the Base64 back to the original Arrow bytes before parsing, so the on-disk
encoding is transparent to the deserializer under test.

## Naming

`<name>.arrow.base64` — `.arrow` denotes the Apache Arrow IPC stream; `.base64` denotes the
Base64 text wrapper.

## Maintenance

From the repository root, with Java 11+ and Maven on `PATH`:

```powershell
pwsh -NoProfile -File sdk\storage\azure-storage-blob\src\test\arrow-fixture-generator\Generate-ArrowFixtures.ps1
mvn -f sdk\storage\azure-storage-blob\pom.xml test "-Dtest=BlobListArrowGoldenDecodeTests,BlobListArrowStreamReaderRejectionTests,GeneratedModelExposureTests"
```

The [generator](https://github.com/Azure/azure-sdk-for-java/blob/main/sdk/storage/azure-storage-blob/src/test/arrow-fixture-generator/ArrowFixtureGenerator.java) uses the official Apache
Arrow writer, not the SDK reader, and remains outside the regular SDK build.

- `allcolumns` is a two-row page with every supported column populated on a blob and a virtual
  directory whose other columns are null. It drives the generated-model completeness and exact-value
  guard. Keep the independent expected values in `BlobListArrowGoldenDecodeTests.expectedBlobItem`
  aligned with the generator when adding a column.
- `representative` is a frozen payload used by the reader and container client tests. Some reader
  tests depend on its exact buffer layout, so the generator does not replace it.
- `reject-*` cover unknown columns, unsupported types, and dictionary encoding.

### Adding a service column

Confirm the Arrow column name and wire type, then update `ArrowBlobListDeserializer.KNOWN_COLUMNS`
and `readRow`. Add a non-default sample to the generator and an independent expected value to
`BlobListArrowGoldenDecodeTests.expectedBlobItem`. Regenerate the fixtures and run the focused
tests above. Use `NOT_IN_ARROW` only for documented service limitations, not missing mappings.
`GeneratedModelExposureTests` guards the next boundary: a generated property must change a value
returned by a public wrapper getter, or have a documented exclusion. Exceptions do not count.

Frozen fixtures cannot reveal fields absent from both the fixtures and generated models. Extend
the existing live Arrow listing tests with the service version, account features, and include
options that return the new column, and assert its value.

### Refreshing vendored sources

Adding a column of an already supported type does not require refreshing vendored code. Refresh
only for an upstream version or fix that affects the retained sources, or when new metadata
accessors are needed. Keep the Blob POM, `eng/versioning/external_dependencies.txt`, and the
Blob component governance manifest in sync. Match FlatBuffers to Arrow's `dep.fbs.version`.

Run the source-refresh profile from the repository root with JDK 17 or later:

```powershell
mvn -f sdk\storage\azure-storage-blob\pom.xml package "-Dshade-apache-arrow-format" "-DskipTests"
```

Extract the attached `shade-apache-arrow-format-sources.jar` under `target` and compare the
relocated `apachearrow` and `flatbuffers` packages. Port only the needed changes and preserve
local adaptations and upstream notices. Never use the refresh profile to release the SDK.
Run the focused tests again, build Blob without the profile, and verify downstream compilation.
