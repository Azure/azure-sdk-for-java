// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

import org.apache.arrow.memory.BufferAllocator;
import org.apache.arrow.memory.RootAllocator;
import org.apache.arrow.vector.BigIntVector;
import org.apache.arrow.vector.BitVector;
import org.apache.arrow.vector.FieldVector;
import org.apache.arrow.vector.Float8Vector;
import org.apache.arrow.vector.TimeStampMilliVector;
import org.apache.arrow.vector.TimeStampSecVector;
import org.apache.arrow.vector.UInt8Vector;
import org.apache.arrow.vector.VarCharVector;
import org.apache.arrow.vector.VectorSchemaRoot;
import org.apache.arrow.vector.complex.MapVector;
import org.apache.arrow.vector.complex.impl.UnionMapWriter;
import org.apache.arrow.vector.dictionary.Dictionary;
import org.apache.arrow.vector.dictionary.DictionaryEncoder;
import org.apache.arrow.vector.dictionary.DictionaryProvider;
import org.apache.arrow.vector.ipc.ArrowStreamWriter;
import org.apache.arrow.vector.types.FloatingPointPrecision;
import org.apache.arrow.vector.types.TimeUnit;
import org.apache.arrow.vector.types.pojo.ArrowType;
import org.apache.arrow.vector.types.pojo.DictionaryEncoding;
import org.apache.arrow.vector.types.pojo.Field;
import org.apache.arrow.vector.types.pojo.FieldType;
import org.apache.arrow.vector.types.pojo.Schema;
import org.apache.arrow.vector.util.Text;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.channels.Channels;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Generates the ListBlobs Arrow test fixtures in {@code src/test/resources/arrow} with the official Apache Arrow Java
 * writer.
 * <p>
 * The SDK only ships a vendored Arrow <em>reader</em>, so the fixtures are produced here by an independent writer and
 * committed as Base64 text. This program is not part of the regular build: Arrow's Java libraries require Java 11+,
 * while this library's baseline is Java 8. Run it with {@code Generate-ArrowFixtures.ps1} in this directory (see
 * {@code src/test/resources/arrow/README.md}).
 * <p>
 * To support a new ListBlobs property, add its column to {@link #allColumns(BufferAllocator)} using the type the
 * service sends, then regenerate. {@code BlobListArrowGoldenDecodeTests} requires the {@code allcolumns} fixture's columns to match
 * {@code ArrowBlobListDeserializer.KNOWN_COLUMNS} exactly.
 */
public final class ArrowFixtureGenerator {
    // Arrow types used by the service's ListBlobs schema.
    private static final ArrowType UTF8 = ArrowType.Utf8.INSTANCE;
    private static final ArrowType BOOL = ArrowType.Bool.INSTANCE;
    private static final ArrowType UINT64 = new ArrowType.Int(64, false);
    private static final ArrowType TIMESTAMP_SECONDS = new ArrowType.Timestamp(TimeUnit.SECOND, null);

    // Arrow types the deserializer must reject.
    private static final ArrowType INT64 = new ArrowType.Int(64, true);
    private static final ArrowType TIMESTAMP_MILLIS = new ArrowType.Timestamp(TimeUnit.MILLISECOND, null);
    private static final ArrowType FLOAT64 = new ArrowType.FloatingPoint(FloatingPointPrecision.DOUBLE);

    private ArrowFixtureGenerator() {
    }

    public static void main(String[] args) throws IOException {
        if (args.length != 1) {
            throw new IllegalArgumentException("Usage: ArrowFixtureGenerator <output directory>");
        }
        Path outputDirectory = Paths.get(args[0]);

        try (BufferAllocator allocator = new RootAllocator()) {
            write(outputDirectory, "allcolumns.arrow.base64", allColumns(allocator));
            write(outputDirectory, "reject-unknown-column.arrow.base64",
                stream(allocator, Collections.emptyMap(), column("Name", UTF8, "blob1"),
                    column("FutureField", UTF8, "surprise")));
            write(outputDirectory, "reject-float.arrow.base64",
                stream(allocator, Collections.emptyMap(), column("Score", FLOAT64, 1.5d)));
            write(outputDirectory, "reject-timestamp-milli.arrow.base64",
                stream(allocator, Collections.emptyMap(), column("Creation-Time", TIMESTAMP_MILLIS, 1000L)));
            write(outputDirectory, "reject-map-nonstring.arrow.base64",
                stream(allocator, Collections.emptyMap(), mapColumn("Metadata", INT64, entries("k1", 42L))));
            write(outputDirectory, "reject-dictionary.arrow.base64", dictionaryEncoded(allocator));
        }
    }

    /*
     * A page with two rows and a continuation marker:
     *  - a blob with every column the SDK reads populated, so decoding it exercises every reader path;
     *  - a virtual directory (ResourceType "blobprefix") with every other column null, as the service sends it.
     */
    private static byte[] allColumns(BufferAllocator allocator) throws IOException {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("NextMarker", "nextPage");
        metadata.put("NumberOfRecords", "2");

        return stream(allocator, metadata,
            column("Name", UTF8, "blob1", "dir/"),
            column("ResourceType", UTF8, "blob", "blobprefix"),
            column("Deleted", BOOL, false, null),
            column("Snapshot", UTF8, "2020-01-01T00:00:00.0000000Z", null),
            column("VersionId", UTF8, "2020-01-01T00:00:00.0000001Z", null),
            column("IsCurrentVersion", BOOL, true, null),
            column("HasVersionsOnly", BOOL, false, null),
            mapColumn("Metadata", UTF8, entries("k1", "v1", "k2", "v2"), null),
            mapColumn("OrMetadata", UTF8, entries("ok", "ov"), null),
            mapColumn("Tags", UTF8, entries("tk", "tv"), null),
            column("Creation-Time", TIMESTAMP_SECONDS, 1000L, null),
            column("Last-Modified", TIMESTAMP_SECONDS, 2000L, null),
            column("Etag", UTF8, "0x8D8D8D8D8D8D8D8", null),
            column("Content-Length", UINT64, 7L, null),
            column("Content-Type", UTF8, "application/octet-stream", null),
            column("Content-Encoding", UTF8, "gzip", null),
            column("Content-Language", UTF8, "en-US", null),
            column("Content-Disposition", UTF8, "inline", null),
            column("Cache-Control", UTF8, "no-cache", null),
            column("Content-MD5", UTF8, "AQIDBA==", null),
            column("BlobType", UTF8, "BlockBlob", null),
            column("AccessTier", UTF8, "Hot", null),
            column("AccessTierInferred", BOOL, true, null),
            column("AccessTierChangeTime", TIMESTAMP_SECONDS, 3000L, null),
            column("SmartAccessTier", UTF8, "Cool", null),
            column("TurboStatus", UTF8, "pending", null),
            column("TierManagedBy", UTF8, "user", null),
            column("LeaseStatus", UTF8, "unlocked", null),
            column("LeaseState", UTF8, "available", null),
            column("LeaseDuration", UTF8, "infinite", null),
            column("ServerEncrypted", BOOL, true, null),
            column("CustomerProvidedKeySha256", UTF8, "Pmt0R0kk2v7q5qB1QnnnQ4xQ0Q0Q0Q0Q0Q0Q0Q0Q0Q=", null),
            column("EncryptionScope", UTF8, "scope1", null),
            column("IncrementalCopy", BOOL, false, null),
            column("CopyId", UTF8, "00000000-0000-0000-0000-000000000001", null),
            column("CopyStatus", UTF8, "success", null),
            column("CopySource", UTF8, "https://account.blob.core.windows.net/container/source", null),
            column("CopyProgress", UTF8, "7/7", null),
            column("CopyCompletionTime", TIMESTAMP_SECONDS, 4000L, null),
            column("CopyStatusDescription", UTF8, "copy complete", null),
            column("CopyDestinationSnapshot", UTF8, "2020-01-02T00:00:00.0000000Z", null),
            column("x-ms-blob-sequence-number", UINT64, 42L, null),
            column("Sealed", BOOL, false, null),
            column("LegalHold", BOOL, false, null),
            column("DeletedTime", TIMESTAMP_SECONDS, 5000L, null),
            column("LastAccessTime", TIMESTAMP_SECONDS, 6000L, null),
            column("ImmutabilityPolicyUntilDate", TIMESTAMP_SECONDS, 7000L, null),
            column("ImmutabilityPolicyMode", UTF8, "unlocked", null),
            column("ArchiveStatus", UTF8, "rehydrate-pending-to-hot", null),
            column("RehydratePriority", UTF8, "High", null),
            column("TagCount", UINT64, 1L, null),
            column("RemainingRetentionDays", UINT64, 5L, null));
    }

    /*
     * A dictionary-encoded string column, which the deserializer does not support.
     */
    private static byte[] dictionaryEncoded(BufferAllocator allocator) throws IOException {
        DictionaryEncoding encoding = new DictionaryEncoding(1L, false, new ArrowType.Int(32, true));
        try (VarCharVector dictionaryValues = new VarCharVector("Name-dictionary", allocator);
            VarCharVector names = new VarCharVector("Name", allocator)) {
            setStrings(dictionaryValues, "blob1", "blob2");
            setStrings(names, "blob1", "blob2");

            Dictionary dictionary = new Dictionary(dictionaryValues, encoding);
            DictionaryProvider.MapDictionaryProvider provider = new DictionaryProvider.MapDictionaryProvider(dictionary);
            try (FieldVector encodedNames = (FieldVector) DictionaryEncoder.encode(names, dictionary);
                VectorSchemaRoot root = VectorSchemaRoot.of(encodedNames)) {
                return writeStream(root, provider);
            }
        }
    }

    private static byte[] stream(BufferAllocator allocator, Map<String, String> metadata, Column... columns)
        throws IOException {
        List<Field> fields = new ArrayList<>(columns.length);
        for (Column column : columns) {
            fields.add(column.field);
        }

        try (VectorSchemaRoot root = VectorSchemaRoot.create(new Schema(fields, metadata), allocator)) {
            root.allocateNew();
            int rowCount = columns[0].values.length;
            for (int i = 0; i < columns.length; i++) {
                fill(root.getVector(i), columns[i].values);
            }
            root.setRowCount(rowCount);
            return writeStream(root, null);
        }
    }

    private static byte[] writeStream(VectorSchemaRoot root, DictionaryProvider provider) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (ArrowStreamWriter writer = new ArrowStreamWriter(root, provider, Channels.newChannel(output))) {
            writer.start();
            writer.writeBatch();
            writer.end();
        }
        return output.toByteArray();
    }

    private static void fill(FieldVector vector, Object[] values) {
        UnionMapWriter mapWriter = vector instanceof MapVector ? ((MapVector) vector).getWriter() : null;
        for (int row = 0; row < values.length; row++) {
            Object value = values[row];
            if (value == null) {
                // Freshly allocated vectors are all-null; maps fill skipped offsets when the row count is set.
                continue;
            }
            if (vector instanceof VarCharVector) {
                ((VarCharVector) vector).setSafe(row, ((String) value).getBytes(StandardCharsets.UTF_8));
            } else if (vector instanceof BitVector) {
                ((BitVector) vector).setSafe(row, (Boolean) value ? 1 : 0);
            } else if (vector instanceof UInt8Vector) {
                ((UInt8Vector) vector).setSafe(row, (Long) value);
            } else if (vector instanceof BigIntVector) {
                ((BigIntVector) vector).setSafe(row, (Long) value);
            } else if (vector instanceof TimeStampSecVector) {
                ((TimeStampSecVector) vector).setSafe(row, (Long) value);
            } else if (vector instanceof TimeStampMilliVector) {
                ((TimeStampMilliVector) vector).setSafe(row, (Long) value);
            } else if (vector instanceof Float8Vector) {
                ((Float8Vector) vector).setSafe(row, (Double) value);
            } else if (mapWriter != null) {
                @SuppressWarnings("unchecked")
                Map<String, Object> entries = (Map<String, Object>) value;
                mapWriter.setPosition(row);
                mapWriter.startMap();
                for (Map.Entry<String, Object> entry : entries.entrySet()) {
                    mapWriter.startEntry();
                    mapWriter.key().varChar().writeVarChar(new Text(entry.getKey()));
                    if (entry.getValue() instanceof Long) {
                        mapWriter.value().bigInt().writeBigInt((Long) entry.getValue());
                    } else {
                        mapWriter.value().varChar().writeVarChar(new Text((String) entry.getValue()));
                    }
                    mapWriter.endEntry();
                }
                mapWriter.endMap();
            } else {
                throw new IllegalStateException("Unsupported vector type " + vector.getClass().getName() + " for "
                    + vector.getName());
            }
        }
    }

    private static void setStrings(VarCharVector vector, String... values) {
        vector.allocateNew();
        for (int i = 0; i < values.length; i++) {
            vector.setSafe(i, values[i].getBytes(StandardCharsets.UTF_8));
        }
        vector.setValueCount(values.length);
    }

    private static void write(Path directory, String fileName, byte[] arrowStream) throws IOException {
        Files.write(directory.resolve(fileName), Base64.getEncoder().encode(arrowStream));
        System.out.println("Wrote " + directory.resolve(fileName) + " (" + arrowStream.length + " Arrow bytes)");
    }

    private static Column column(String name, ArrowType type, Object... values) {
        return new Column(new Field(name, FieldType.nullable(type), null), values);
    }

    private static Column mapColumn(String name, ArrowType valueType, Object... values) {
        Field entries = new Field(MapVector.DATA_VECTOR_NAME, FieldType.notNullable(ArrowType.Struct.INSTANCE),
            Arrays.asList(new Field(MapVector.KEY_NAME, FieldType.notNullable(UTF8), null),
                new Field(MapVector.VALUE_NAME, FieldType.nullable(valueType), null)));
        return new Column(new Field(name, FieldType.nullable(new ArrowType.Map(false)),
            Collections.singletonList(entries)), values);
    }

    private static Map<String, Object> entries(Object... keysAndValues) {
        Map<String, Object> entries = new LinkedHashMap<>();
        for (int i = 0; i < keysAndValues.length; i += 2) {
            entries.put((String) keysAndValues[i], keysAndValues[i + 1]);
        }
        return entries;
    }

    private static final class Column {
        private final Field field;
        private final Object[] values;

        Column(Field field, Object[] values) {
            this.field = field;
            this.values = values;
        }
    }
}
