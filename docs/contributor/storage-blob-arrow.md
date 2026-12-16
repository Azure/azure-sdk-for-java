# Maintaining Blob ListBlobs Arrow decoding

The Blob SDK reads Arrow responses with handwritten `ArrowBlobListDeserializer` and
`BlobListArrowStreamReader`. They use a curated, relocated subset of Apache Arrow metadata
accessors and the FlatBuffers Java runtime. These are not generated Storage REST clients.

## Drift guards

The guards cover different boundaries:

| Boundary | Guard |
| --- | --- |
| A service response contains a new column | The deserializer rejects unknown columns in record batches with `BlobListArrowParseException`, naming the unhandled columns. They are not silently discarded. |
| A generated ListBlobs model gains a property, or an Arrow mapping is omitted or incorrect | `BlobListArrowGoldenDecodeTests.allColumnsFixturePopulatesEveryModelProperty` compares every generated model getter with an independent expected value for the full-schema fixture through the stream decoder. |
| A generated property is not exposed by its public wrapper | `GeneratedModelExposureTests` discovers constructor proxies and checks that setting each generated property changes the public getter output, unless explicitly excluded with a reason. Stale exclusions also fail. |
| The fixture and reader's column sets diverge | `allColumnsFixtureSchemaMatchesKnownColumnSet` requires exact equality. |
| An unsupported Arrow encoding or malformed buffer reaches the reader | `BlobListArrowStreamReaderRejectionTests` exercises rejection paths. |

The model guard inspects getters on `BlobItemInternal` and `BlobItemPropertiesInternal` rather
than maintaining another list of model properties.
Each getter must have an explicit expected value in `expectedBlobItem` that differs from a newly
constructed model's default. A newly generated property therefore fails until its expected value
is supplied, even if a mapping already populates it. Decoded values must match exactly, including
timestamps, maps, tags, and MD5 bytes. For example, mapping `Content-Encoding` from `Content-Type`
fails even though both values are non-null strings. Its only
exceptions are `isPrefix` on blob rows (prefix rows are checked separately) and `getExpiresOn`
(expiry requires HNS, which does not support Arrow listing). Stale exceptions fail too.
Primitive getters must return non-default values from the fixture, so a newly generated primitive
property cannot pass by returning its default value. For example, the fixture uses `Deleted = true`
to catch an omitted assignment to that primitive boolean.

These are local/CI regression guards, not a proactive live-service schema monitor. Service
changes absent from the generated models and frozen fixtures are detected only when a response
actually contains the new column or unsupported encoding. A live listing must exercise the
relevant account features and include options to observe those changes.

Extend the existing Arrow listing tests in `ContainerApiTests` and `ContainerAsyncApiTests` when
adding service properties. Set up the feature, request its relevant `BlobListDetails` options,
and assert the returned value rather than only checking for non-null. Use the appropriate
`RequiredServiceVersion` and account capabilities. The existing Storage live-test pipeline
(`sdk\storage\tests-template.yml`) runs Blob tests with `TestMode: LIVE` in Preview; new feature
coverage belongs there, not in another frozen-schema monitor. Merely having that pipeline does
not prove that a new feature or include-option combination has been exercised.

The [generated-model-to-public-wrapper exposure guard](https://github.com/Azure/azure-sdk-for-java/blob/main/sdk/storage/azure-storage-blob/src/test/java/com/azure/storage/blob/implementation/models/GeneratedModelExposureTests.java)
protects the next boundary after Arrow decoding, and also covers other generated models wrapped
through constructor proxies. It does not replace the Arrow-to-generated-model guard.

## Responding to a new ListBlobs property

1. Confirm the service's Arrow column name and type; XML and Arrow names are not always identical.
2. Add the field to `ArrowBlobListDeserializer.KNOWN_COLUMNS` and wire it into `readRow`.
   Keep both in sync with the service's Arrow schema and the full-schema fixture.
3. Add a non-null sample (non-default for primitive getters) with the actual wire type to `allColumns` in
   `sdk\storage\azure-storage-blob\src\test\arrow-fixture-generator\ArrowFixtureGenerator.java`.
4. Add its independent expected model value to `BlobListArrowGoldenDecodeTests.expectedBlobItem`.
   Do not derive expected values from the deserializer or its column bindings.
5. Regenerate the full-schema fixture using the command below and run the focused guards.
6. Extend the relevant existing live Arrow listing tests to exercise the feature and include options.
   Verify them against a service version and account that return the property.
7. If the property intentionally has no Arrow representation, document the service limitation in
   `NOT_IN_ARROW` instead. Do not exempt a missing mapping or rewrite fixtures merely to hide a failure.

From the repository root, with Maven and a Java 11+ JDK on `PATH`:

```powershell
pwsh -NoProfile -File sdk\storage\azure-storage-blob\src\test\arrow-fixture-generator\Generate-ArrowFixtures.ps1
mvn -f sdk\storage\azure-storage-blob\pom.xml test "-Dtest=BlobListArrowGoldenDecodeTests,BlobListArrowStreamReaderRejectionTests,GeneratedModelExposureTests" "-Dspotless.skip=true"
```

The generator uses the official Arrow writer, independently of the SDK reader. Its default
version is read from the vendoring profile; `-ArrowVersion` explicitly selects a different writer
for compatibility testing. It is outside Maven's regular source sets, so it adds no Arrow runtime
dependency to the Java 8 SDK. See the [fixture inventory](https://github.com/Azure/azure-sdk-for-java/blob/main/sdk/storage/azure-storage-blob/src/test/resources/arrow/README.md).

## When to refresh vendored sources

A new Storage column using an already-supported Arrow type does **not** by itself require
re-vendoring. Neither do changes to response collection, UTF-8 decoding, or column binding.
Update the reader and fixtures instead.

Review the vendored sources when upgrading `arrow-format`/FlatBuffers, when an upstream fix
affects the retained accessors/runtime, or when a required Arrow metadata feature needs
accessors the curated subset lacks. A new unsupported wire type also requires an explicit reader
design decision; copying upstream sources alone does not add body-decoding support.

Keep the `shade-apache-arrow-format` profile in the Blob POM, the corresponding entries in
`eng\versioning\external_dependencies.txt`, and the Blob component governance manifest versions aligned.
FlatBuffers must match Arrow's `dep.fbs.version`.

The profile is a **local source-refresh tool**, not a release profile. From the repository root:

```powershell
mvn -f sdk\storage\azure-storage-blob\pom.xml package "-Dshade-apache-arrow-format" "-DskipTests" "-Dspotless.skip=true"
```

It attaches a `shade-apache-arrow-format-sources.jar` containing relocated upstream sources;
it also creates a separate attached shaded binary. Do not ship either attached artifact or
activate this profile in release automation. The normal Blob JAR must retain `module-info.class`.
The profile narrowly allows its two pinned dependencies without changing normal-build enforcement.
It excludes the project's existing vendored copies from the refresh output so they cannot mask
the upstream sources being refreshed.

Extract the attached sources under `target`, compare only the curated `apachearrow` and
`flatbuffers` packages, and port the required changes. Do not overwrite them wholesale: the
vendored classes intentionally omit unused APIs and retain local adaptations. Preserve upstream
license notices and review any new dependencies.

After a refresh, run the focused guards above and the Blob listing client tests. Build/install
Blob normally, without the refresh profile, then compile its downstream modules to verify the
Java 8 baseline and Java module dependency graph. Do not regenerate Swagger/TypeSpec code for
a vendored metadata-only change.
