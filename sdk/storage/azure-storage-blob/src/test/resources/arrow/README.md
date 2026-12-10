# ListBlobs Arrow golden fixtures

These `*.arrow.base64` files are committed golden fixtures for the vendored ListBlobs Arrow
deserializer tests (`BlobListArrowGoldenDecodeTests`, `BlobListArrowStreamReaderRejectionTests`).
Each one is an Apache Arrow IPC stream that has been **Base64-encoded** before being written to disk.

The tests decode the Base64 back to the original Arrow bytes before parsing, so the on-disk
encoding is transparent to the deserializer under test.

## Naming

`<name>.arrow.base64` — `.arrow` denotes the Apache Arrow IPC stream; `.base64` denotes the
Base64 text wrapper.

## Regenerating

Every fixture is defined in
[`src/test/arrow-fixture-generator/ArrowFixtureGenerator.java`](../../arrow-fixture-generator/ArrowFixtureGenerator.java)
and written with the official Apache Arrow Java writer, independently of the SDK's vendored reader.
The generator is not part of the regular build (Arrow's Java libraries need Java 11+; this library's
baseline is Java 8), so it is run as a single-file Java program. From `sdk/storage/azure-storage-blob`,
with a Java 11+ JDK and Maven on `PATH`:

```powershell
pwsh src/test/arrow-fixture-generator/Generate-ArrowFixtures.ps1
```

The script resolves the Arrow libraries from their published POMs into the local Maven repository,
so no POM in this repository is involved.

## Adding a ListBlobs property

`BlobListArrowGoldenDecodeTests.allColumnsFixturePopulatesEveryModelProperty` fails when the generated
ListBlobs model gains a property that the Arrow deserializer doesn't populate. To fix it:

1. Add the column name to `ArrowBlobListDeserializer.KNOWN_COLUMNS` and read it in `readRow`.
2. Add the column, with the Arrow type the service sends, to `allColumns` in `ArrowFixtureGenerator`.
3. Run `Generate-ArrowFixtures.ps1`. `allColumnsFixtureSchemaMatchesKnownColumnSet` requires the
   `allcolumns` fixture's columns to match `KNOWN_COLUMNS`.

If the service never sends the property in Arrow, add its getter to `NOT_IN_ARROW` in
`BlobListArrowGoldenDecodeTests`, with the reason, instead.

## Fixtures

- `allcolumns` — a two-row page with a continuation marker: a blob with every column the deserializer
  knows populated, and a virtual directory (`ResourceType` = `blobprefix`) whose other columns are null.
- `reject-*` — streams the deserializer must reject (unknown column, unsupported types, dictionary encoding).
