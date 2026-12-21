// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.blob.implementation.util;

import com.azure.storage.blob.implementation.models.BlobItemInternal;
import com.azure.storage.blob.implementation.models.BlobItemPropertiesInternal;
import com.azure.storage.blob.implementation.models.BlobListArrowParseException;
import com.azure.storage.blob.implementation.models.BlobName;
import com.azure.storage.blob.implementation.models.BlobTag;
import com.azure.storage.blob.implementation.models.BlobTags;
import com.azure.storage.blob.implementation.util.apachearrow.Message;
import com.azure.storage.blob.implementation.util.apachearrow.RecordBatch;
import com.azure.storage.blob.models.AccessTier;
import com.azure.storage.blob.models.ArchiveStatus;
import com.azure.storage.blob.models.BlobImmutabilityPolicyMode;
import com.azure.storage.blob.models.BlobType;
import com.azure.storage.blob.models.CopyStatusType;
import com.azure.storage.blob.models.LeaseDurationType;
import com.azure.storage.blob.models.LeaseStateType;
import com.azure.storage.blob.models.LeaseStatusType;
import com.azure.storage.blob.models.RehydratePriority;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Golden-payload decode tests for the vendored {@link BlobListArrowStreamReader} / {@link ArrowBlobListDeserializer}.
 * <p>
 * The full-schema fixture is a real Arrow IPC stream written independently by the official {@code arrow-vector}
 * writer in {@code src/test/arrow-fixture-generator}. It contains a fully populated blob and a prefix row. These tests
 * exercise the vendored reader and every generated model property without adding Arrow libraries to the SDK's test
 * classpath.
 */
public class BlobListArrowGoldenDecodeTests {
    private static final Set<String> NOT_IN_ARROW = new HashSet<>(Arrays.asList(
        // Only populated on prefix rows, which are checked separately.
        "BlobItemInternal.isPrefix",
        // Blob expiry requires HNS, where Arrow listings are not supported. Revisit when HNS supports Arrow.
        "BlobItemPropertiesInternal.getExpiresOn"));

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = { "exact", "1", "0", "-1", "8192", "invalid", "9223372036854775807", "9223372036854775808" })
    public void decodesShortReadsWithLengthHint(String hint) throws IOException {
        byte[] bytes;
        try (InputStream fixture = openFixture("representative.arrow.base64")) {
            bytes = readAll(fixture);
        }
        InputStream stream = new ByteArrayInputStream(bytes) {
            @Override
            public synchronized int read(byte[] destination, int offset, int length) {
                return super.read(destination, offset, Math.min(7, length));
            }
        };
        ArrowBlobListDeserializer.ArrowListBlobsResult result
            = ArrowBlobListDeserializer.deserialize(stream, "exact".equals(hint) ? String.valueOf(bytes.length) : hint);
        assertEquals(2, result.getBlobItems().size());
        assertEquals("blob1", result.getBlobItems().get(0).getName().getContent());
        assertEquals("dir/", result.getBlobItems().get(1).getName().getContent());
        assertEquals("nextPage", result.getNextMarker());
    }

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    public void accurateLengthReadsDirectlyIntoRetainedBuffer(boolean padded) throws IOException {
        byte[] bytes;
        try (InputStream fixture = openFixture("representative.arrow.base64")) {
            bytes = readAll(fixture);
        }
        AtomicReference<byte[]> destinationBuffer = new AtomicReference<>();
        InputStream stream = new ByteArrayInputStream(bytes) {
            @Override
            public synchronized int read(byte[] destination, int offset, int length) {
                byte[] previous = destinationBuffer.getAndSet(destination);
                if (previous != null) {
                    assertSame(previous, destination);
                }
                return super.read(destination, offset, Math.min(7, length));
            }
        };
        String contentLength = padded ? " " + bytes.length + " " : String.valueOf(bytes.length);
        BlobListArrowStreamReader.DecodedArrowStream decoded = BlobListArrowStreamReader.read(stream, contentLength);
        assertEquals(bytes.length, destinationBuffer.get().length);
        assertSame(destinationBuffer.get(), decoded.getBatches().get(0).getColumn("Name").body.array());
    }

    @Test
    public void oversizedHintDoesNotPreallocateOversizedBuffer() throws IOException {
        byte[] bytes;
        try (InputStream fixture = openFixture("representative.arrow.base64")) {
            bytes = readAll(fixture);
        }
        InputStream stream = new ByteArrayInputStream(bytes) {
            @Override
            public synchronized int read(byte[] destination, int offset, int length) {
                assertEquals(8192, destination.length);
                return super.read(destination, offset, length);
            }
        };
        assertEquals(2,
            ArrowBlobListDeserializer.deserialize(stream, String.valueOf(Long.MAX_VALUE)).getBlobItems().size());
    }

    @ParameterizedTest
    @ValueSource(ints = { -1, 0, Integer.MAX_VALUE })
    public void preservesStringOffsetBoundariesWithSpareBufferCapacity(int end) throws IOException {
        byte[] bytes;
        try (InputStream fixture = openFixture("representative.arrow.base64")) {
            bytes = readAll(fixture);
        }
        ByteBuffer buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        int schemaEnd = 8 + buffer.getInt(4);
        int metadataLength = buffer.getInt(schemaEnd + 4);
        Message message = Message.getRootAsMessage(ByteBuffer.wrap(bytes, schemaEnd + 8, metadataLength).slice());
        RecordBatch record = (RecordBatch) message.header(new RecordBatch());
        assertNotNull(record);
        int bodyStart = schemaEnd + 8 + metadataLength;
        int offsetsStart = bodyStart + (int) record.buffers(1).offset();
        int stringEnd
            = end == Integer.MAX_VALUE ? bytes.length - bodyStart - (int) record.buffers(2).offset() + 1 : end;
        buffer.putInt(offsetsStart + Integer.BYTES, stringEnd);

        if (end == 0) {
            assertEquals("",
                ArrowBlobListDeserializer.deserialize(new ByteArrayInputStream(bytes), "8192")
                    .getBlobItems()
                    .get(0)
                    .getName()
                    .getContent());
        } else {
            BlobListArrowParseException error = assertThrows(BlobListArrowParseException.class,
                () -> ArrowBlobListDeserializer.deserialize(new ByteArrayInputStream(bytes), "8192"));
            assertTrue(error.getMessage().contains("invalid offsets"), error.getMessage());
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    public void decodesOwnedBytesWithoutCopyAndHandlesUtf8(boolean buffered) throws IOException {
        byte[] bytes;
        try (InputStream fixture = openFixture("representative.arrow.base64")) {
            bytes = readAll(fixture);
        }
        replaceBytes(bytes, "blob1", "\u00e9\u732b", 0);
        replaceBytes(bytes, "k1", "\u00e9", 0);
        replaceBytes(bytes, "v1", "\u00fc", 0);
        BlobListArrowStreamReader.DecodedArrowStream decoded = BlobListArrowStreamReader.read(bytes);
        assertSame(bytes, decoded.getBatches().get(0).getColumn("Name").body.array());
        ArrowBlobListDeserializer.ArrowListBlobsResult result = buffered
            ? ArrowBlobListDeserializer.deserializeBytes(bytes)
            : ArrowBlobListDeserializer.deserialize(new ByteArrayInputStream(bytes));
        Arrays.fill(bytes, (byte) 0);
        assertEquals("\u00e9\u732b", result.getBlobItems().get(0).getName().getContent());
        assertEquals("dir/", result.getBlobItems().get(1).getName().getContent());
        assertEquals("\u00fc", result.getBlobItems().get(0).getMetadata().get("\u00e9"));
    }

    @Test
    public void bindsColumnsForEachRecordBatch() throws IOException {
        byte[] bytes;
        try (InputStream fixture = openFixture("representative.arrow.base64")) {
            bytes = readAll(fixture);
        }
        ByteBuffer buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        int schemaEnd = 8 + buffer.getInt(4);
        Message record
            = Message.getRootAsMessage(ByteBuffer.wrap(bytes, schemaEnd + 8, buffer.getInt(schemaEnd + 4)).slice());
        int recordEnd = schemaEnd + 8 + buffer.getInt(schemaEnd + 4) + (int) record.bodyLength();
        int recordLength = recordEnd - schemaEnd;
        byte[] combined = Arrays.copyOf(bytes, bytes.length + recordLength);
        System.arraycopy(bytes, schemaEnd, combined, recordEnd, bytes.length - schemaEnd);
        replaceBytes(combined, "blob1", "blob2", recordEnd);

        List<BlobItemInternal> items = ArrowBlobListDeserializer.deserializeBytes(combined).getBlobItems();
        assertEquals(4, items.size());
        assertEquals("blob1", items.get(0).getName().getContent());
        assertEquals("blob2", items.get(2).getName().getContent());
        assertTrue(items.get(1).isPrefix());
        assertTrue(items.get(3).isPrefix());
    }

    @Test
    public void preservesWrongColumnTypeError() throws IOException {
        byte[] bytes;
        try (InputStream fixture = openFixture("representative.arrow.base64")) {
            bytes = readAll(fixture);
        }
        replaceBytes(bytes, "Name", "Tags", 0);
        BlobListArrowParseException error
            = assertThrows(BlobListArrowParseException.class, () -> ArrowBlobListDeserializer.deserializeBytes(bytes));
        assertEquals("ListBlobs Arrow parse failure: field 'Tags' has unsupported map column type 'StringColumn'.",
            error.getMessage());
    }

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    public void rejectsWrongColumnTypeOnlyWhenBlobRowReadsValue(boolean blobRowHasValue) throws IOException {
        byte[] bytes;
        try (InputStream fixture = openFixture("representative.arrow.base64")) {
            bytes = readAll(fixture);
        }
        // Read the integer Content-Length column as the timestamp LastAccessTime field.
        replaceBytes(bytes, "Content-Length", "LastAccessTime", 0);
        // The column's validity bitmap is the seventh record batch buffer, after Name's and ResourceType's three each.
        // Row 1 (the prefix) always has a value, which it never reads; row 0 (the blob) has one only when requested.
        bytes[recordBatchBufferStart(bytes, 6)] = (byte) (blobRowHasValue ? 0b11 : 0b10);

        if (blobRowHasValue) {
            BlobListArrowParseException error = assertThrows(BlobListArrowParseException.class,
                () -> ArrowBlobListDeserializer.deserializeBytes(bytes));
            assertEquals("ListBlobs Arrow parse failure: field 'LastAccessTime' has unsupported timestamp column type "
                + "'IntColumn'.", error.getMessage());
        } else {
            List<BlobItemInternal> items = ArrowBlobListDeserializer.deserializeBytes(bytes).getBlobItems();
            assertEquals(2, items.size());
            assertEquals("blob1", items.get(0).getName().getContent());
            assertNull(items.get(0).getProperties().getLastAccessedOn());
            assertNull(items.get(0).getProperties().getContentLength());
            assertEquals("application/octet-stream", items.get(0).getProperties().getContentType());
            assertTrue(items.get(1).isPrefix());
        }
    }

    private static int recordBatchBufferStart(byte[] bytes, int bufferIndex) {
        ByteBuffer buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        int schemaEnd = 8 + buffer.getInt(4);
        int metadataLength = buffer.getInt(schemaEnd + 4);
        Message message = Message.getRootAsMessage(ByteBuffer.wrap(bytes, schemaEnd + 8, metadataLength).slice());
        RecordBatch record = (RecordBatch) message.header(new RecordBatch());
        assertNotNull(record);
        return schemaEnd + 8 + metadataLength + (int) record.buffers(bufferIndex).offset();
    }

    private static void replaceBytes(byte[] bytes, String original, String replacement, int start) {
        byte[] search = original.getBytes(StandardCharsets.UTF_8);
        byte[] value = replacement.getBytes(StandardCharsets.UTF_8);
        assertEquals(search.length, value.length);
        for (int i = start; i <= bytes.length - search.length; i++) {
            boolean matches = true;
            for (int j = 0; j < search.length; j++) {
                matches &= bytes[i + j] == search[j];
            }
            if (matches) {
                System.arraycopy(value, 0, bytes, i, value.length);
                return;
            }
        }
        throw new AssertionError("Fixture does not contain " + original);
    }

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    public void decodesRepresentativePayload(boolean buffered) throws IOException {
        ArrowBlobListDeserializer.ArrowListBlobsResult result
            = deserializeFixture("representative.arrow.base64", buffered);

        // Schema metadata.
        assertEquals("nextPage", result.getNextMarker());
        assertEquals(Integer.valueOf(2), result.getNumberOfRecords());

        // Two rows: one blob, one prefix.
        List<BlobItemInternal> items = result.getBlobItems();
        assertEquals(2, items.size());

        BlobItemInternal blob = items.get(0);
        assertNotNull(blob.getName());
        assertEquals("blob1", blob.getName().getContent());
        assertNull(blob.isPrefix());
        assertEquals(Boolean.FALSE, blob.isDeleted());
        assertNotNull(blob.getProperties());
        assertEquals(7L, (long) blob.getProperties().getContentLength());
        assertEquals("application/octet-stream", blob.getProperties().getContentType());
        assertNotNull(blob.getProperties().getCreationTime());
        assertEquals(1000L, blob.getProperties().getCreationTime().toEpochSecond());

        Map<String, String> metadata = blob.getMetadata();
        assertNotNull(metadata);
        assertEquals("v1", metadata.get("k1"));
        assertEquals("v2", metadata.get("k2"));

        BlobItemInternal prefix = items.get(1);
        assertNotNull(prefix.getName());
        assertEquals("dir/", prefix.getName().getContent());
        assertTrue(prefix.isPrefix());
        // The prefix row had no metadata entries; the reader must not surface an (empty) map for it.
        assertNull(prefix.getMetadata());
        assertFalse(items.isEmpty());
    }

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    public void allColumnsFixtureDecodesWithoutRejection(boolean buffered) throws IOException {
        // Every column the SDK claims to handle is present in this full-schema fixture and must decode without the
        // unknown-column guard firing (no false positives) and without a type-mismatch error.
        ArrowBlobListDeserializer.ArrowListBlobsResult result = deserializeFixture("allcolumns.arrow.base64", buffered);

        assertEquals("nextPage", result.getNextMarker());
        assertEquals(Integer.valueOf(2), result.getNumberOfRecords());
        List<BlobItemInternal> items = result.getBlobItems();
        assertEquals(2, items.size());
        BlobItemInternal blob = items.get(0);

        assertEquals("blob1", blob.getName().getContent());
        assertNull(blob.isPrefix());
        assertTrue(blob.isDeleted());
        assertEquals(7L, (long) blob.getProperties().getContentLength());
        assertEquals(1000L, blob.getProperties().getCreationTime().toEpochSecond());
        assertEquals("v1", blob.getMetadata().get("k1"));
        assertEquals("v2", blob.getMetadata().get("k2"));

        BlobItemInternal prefix = items.get(1);
        assertEquals("dir/", prefix.getName().getContent());
        assertTrue(prefix.isPrefix());
        assertNull(prefix.getProperties());
        assertNull(prefix.getMetadata());
    }

    @Test
    public void allColumnsFixtureSchemaMatchesKnownColumnSet() throws IOException {
        // Drift guard: the frozen full-schema fixture and the deserializer's known-column set must stay identical. If a
        // column is added to KNOWN_COLUMNS without regenerating the fixture (or vice versa), this fails loudly.
        Set<String> fixtureColumns;
        try (InputStream stream = openFixture("allcolumns.arrow.base64")) {
            BlobListArrowStreamReader.DecodedArrowStream decodedArrowStream = BlobListArrowStreamReader.read(stream);
            fixtureColumns = decodedArrowStream.getBatches().get(0).getColumnNames();
        }
        assertEquals(ArrowBlobListDeserializer.knownColumns(), fixtureColumns);
    }

    @Test
    public void allColumnsFixturePopulatesEveryModelProperty() throws Exception {
        BlobItemInternal blob = deserializeFixture("allcolumns.arrow.base64").getBlobItems().get(0);
        Set<String> unmatchedExclusions = new HashSet<>(NOT_IN_ARROW);
        assertModelProperties(expectedBlobItem(), blob, unmatchedExclusions);

        assertTrue(unmatchedExclusions.isEmpty(), "Stale Arrow exclusions: " + unmatchedExclusions);
    }

    @Test
    public void modelPropertyGuardRejectsWrongColumnValue() throws Exception {
        BlobItemInternal blob = deserializeFixture("allcolumns.arrow.base64").getBlobItems().get(0);
        blob.getProperties().setContentEncoding(blob.getProperties().getContentType());

        AssertionError error = assertThrows(AssertionError.class,
            () -> assertModelProperties(expectedBlobItem(), blob, new HashSet<>(NOT_IN_ARROW)));
        assertTrue(error.getMessage().contains("BlobItemPropertiesInternal.getContentEncoding"), error.getMessage());
    }

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    public void modelPropertyGuardRequiresIndependentExpectedValue(boolean primitive) throws Exception {
        BlobItemInternal blob = deserializeFixture("allcolumns.arrow.base64").getBlobItems().get(0);
        BlobItemInternal expected = expectedBlobItem();
        if (primitive) {
            expected.setDeleted(false);
        } else {
            expected.getProperties().setContentEncoding(null);
        }

        AssertionError error = assertThrows(AssertionError.class,
            () -> assertModelProperties(expected, blob, new HashSet<>(NOT_IN_ARROW)));
        String getter = primitive ? "BlobItemInternal.isDeleted" : "BlobItemPropertiesInternal.getContentEncoding";
        assertTrue(error.getMessage().contains("Missing independent expected value for " + getter), error.getMessage());
    }

    private static BlobItemInternal expectedBlobItem() {
        Map<String, String> metadata = new HashMap<>();
        metadata.put("k1", "v1");
        metadata.put("k2", "v2");

        // Independent expected values for ArrowFixtureGenerator.allColumns, not derived from the reader's bindings.
        return new BlobItemInternal().setName(new BlobName().setContent("blob1"))
            .setDeleted(true)
            .setSnapshot("2020-01-01T00:00:00.0000000Z")
            .setVersionId("2020-01-01T00:00:00.0000001Z")
            .setIsCurrentVersion(true)
            .setHasVersionsOnly(false)
            .setMetadata(metadata)
            .setObjectReplicationMetadata(Collections.singletonMap("ok", "ov"))
            .setBlobTags(
                new BlobTags().setBlobTagSet(Collections.singletonList(new BlobTag().setKey("tk").setValue("tv"))))
            .setProperties(
                new BlobItemPropertiesInternal().setCreationTime(OffsetDateTime.parse("1970-01-01T00:16:40Z"))
                    .setLastModified(OffsetDateTime.parse("1970-01-01T00:33:20Z"))
                    .setETag("0x8D8D8D8D8D8D8D8")
                    .setContentLength(7L)
                    .setContentType("application/octet-stream")
                    .setContentEncoding("gzip")
                    .setContentLanguage("en-US")
                    .setContentDisposition("inline")
                    .setCacheControl("no-cache")
                    .setContentMd5(new byte[] { 1, 2, 3, 4 })
                    .setBlobType(BlobType.BLOCK_BLOB)
                    .setAccessTier(AccessTier.HOT)
                    .setAccessTierInferred(true)
                    .setAccessTierChangeTime(OffsetDateTime.parse("1970-01-01T00:50:00Z"))
                    .setSmartAccessTier(AccessTier.COOL)
                    .setLeaseStatus(LeaseStatusType.UNLOCKED)
                    .setLeaseState(LeaseStateType.AVAILABLE)
                    .setLeaseDuration(LeaseDurationType.INFINITE)
                    .setServerEncrypted(true)
                    .setCustomerProvidedKeySha256("Pmt0R0kk2v7q5qB1QnnnQ4xQ0Q0Q0Q0Q0Q0Q0Q0Q0Q=")
                    .setEncryptionScope("scope1")
                    .setIncrementalCopy(false)
                    .setCopyId("00000000-0000-0000-0000-000000000001")
                    .setCopyStatus(CopyStatusType.SUCCESS)
                    .setCopySource("https://account.blob.core.windows.net/container/source")
                    .setCopyProgress("7/7")
                    .setCopyCompletionTime(OffsetDateTime.parse("1970-01-01T01:06:40Z"))
                    .setCopyStatusDescription("copy complete")
                    .setDestinationSnapshot("2020-01-02T00:00:00.0000000Z")
                    .setBlobSequenceNumber(42L)
                    .setIsSealed(false)
                    .setLegalHold(false)
                    .setDeletedTime(OffsetDateTime.parse("1970-01-01T01:23:20Z"))
                    .setLastAccessedOn(OffsetDateTime.parse("1970-01-01T01:40:00Z"))
                    .setImmutabilityPolicyExpiresOn(OffsetDateTime.parse("1970-01-01T01:56:40Z"))
                    .setImmutabilityPolicyMode(BlobImmutabilityPolicyMode.UNLOCKED)
                    .setArchiveStatus(ArchiveStatus.REHYDRATE_PENDING_TO_HOT)
                    .setRehydratePriority(RehydratePriority.HIGH)
                    .setTagCount(1)
                    .setRemainingRetentionDays(5));
    }

    private static void assertModelProperties(Object expected, Object model, Set<String> unmatchedExclusions)
        throws ReflectiveOperationException {
        Object defaults = model.getClass().getDeclaredConstructor().newInstance();
        for (Method method : model.getClass().getMethods()) {
            if ((!method.getName().startsWith("get") && !method.getName().startsWith("is"))
                || method.getParameterCount() != 0
                || Modifier.isStatic(method.getModifiers())
                || method.getDeclaringClass() == Object.class) {
                continue;
            }
            String key = model.getClass().getSimpleName() + "." + method.getName();
            Object expectedValue = method.invoke(expected);
            Object value = method.invoke(model);
            if (unmatchedExclusions.remove(key)) {
                assertNull(expectedValue, "Expected value supplied for excluded property " + key);
                assertNull(value, "Arrow now populates " + key + "; remove its exclusion.");
                continue;
            }

            String missingExpected = "Missing independent expected value for " + key
                + ". Update expectedBlobItem, the allColumns fixture generator, and ArrowBlobListDeserializer."
                + " See the Blob package's src/test/resources/arrow/README.md.";
            assertNotNull(expectedValue, missingExpected);
            assertFalse(Objects.deepEquals(expectedValue, method.invoke(defaults)), missingExpected);
            assertNotNull(value, "Property not populated from the Arrow fixture: " + key);
            if (expectedValue instanceof BlobItemPropertiesInternal) {
                assertModelProperties(expectedValue, value, unmatchedExclusions);
            } else if (expectedValue instanceof BlobName) {
                assertEquals(((BlobName) expectedValue).getContent(), ((BlobName) value).getContent(), key);
                assertEquals(((BlobName) expectedValue).isEncoded(), ((BlobName) value).isEncoded(), key);
            } else if (expectedValue instanceof BlobTags) {
                List<BlobTag> expectedTags = ((BlobTags) expectedValue).getBlobTagSet();
                List<BlobTag> tags = ((BlobTags) value).getBlobTagSet();
                assertNotNull(tags, key);
                assertEquals(expectedTags.size(), tags.size(), key);
                for (int i = 0; i < expectedTags.size(); i++) {
                    assertEquals(expectedTags.get(i).getKey(), tags.get(i).getKey(), key);
                    assertEquals(expectedTags.get(i).getValue(), tags.get(i).getValue(), key);
                }
            } else if (expectedValue instanceof byte[]) {
                assertArrayEquals((byte[]) expectedValue, (byte[]) value, key);
            } else {
                assertEquals(expectedValue, value, key);
            }
        }
    }

    @Test
    public void rejectsUnknownColumn() throws IOException {
        // The service added a column a future SDK understands; this SDK must reject loudly and name the offender.
        try (InputStream stream = openFixture("reject-unknown-column.arrow.base64")) {
            BlobListArrowParseException ex
                = assertThrows(BlobListArrowParseException.class, () -> ArrowBlobListDeserializer.deserialize(stream));
            assertTrue(ex.getMessage().contains("FutureField"), "Unexpected message: " + ex.getMessage());
        }
        BlobListArrowParseException ex = assertThrows(BlobListArrowParseException.class,
            () -> deserializeFixture("reject-unknown-column.arrow.base64", true));
        assertTrue(ex.getMessage().contains("FutureField"), "Unexpected message: " + ex.getMessage());
    }

    private static ArrowBlobListDeserializer.ArrowListBlobsResult deserializeFixture(String name, boolean buffered)
        throws IOException {
        try (InputStream stream = openFixture(name)) {
            return buffered
                ? ArrowBlobListDeserializer.deserializeBytes(readAll(stream))
                : ArrowBlobListDeserializer.deserialize(stream);
        }
    }

    private static ArrowBlobListDeserializer.ArrowListBlobsResult deserializeFixture(String name) throws IOException {
        try (InputStream stream = openFixture(name)) {
            return ArrowBlobListDeserializer.deserialize(stream);
        }
    }

    private static InputStream openFixture(String name) throws IOException {
        byte[] base64;
        try (InputStream resource = classpathResource("/arrow/" + name)) {
            assertNotNull(resource, "missing test fixture: arrow/" + name);
            base64 = readAll(resource);
        }
        return new ByteArrayInputStream(Base64.getDecoder().decode(base64));
    }

    /**
     * Loads a resource from the test classpath. Calling {@code getResourceAsStream} on this test's class literal is
     * equivalent to going through its class loader directly (like
     * {@code Thread.currentThread().getContextClassLoader().getResourceAsStream(...)}); we use the class literal because
     * this is a static context with no {@code this} on which to call {@code getClass()}. The leading {@code /} makes the
     * path absolute from the classpath root.
     *
     * @param absolutePath the classpath-absolute resource path, beginning with {@code /}
     * @return the resource stream, or null if the resource is not found
     */
    private static InputStream classpathResource(String absolutePath) {
        return BlobListArrowGoldenDecodeTests.class.getResourceAsStream(absolutePath);
    }

    private static byte[] readAll(InputStream in) throws IOException {
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int read;
        while ((read = in.read(buffer)) != -1) {
            out.write(buffer, 0, read);
        }
        return out.toByteArray();
    }
}
