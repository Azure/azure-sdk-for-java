// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.blob.implementation.util;

import com.azure.storage.blob.implementation.models.BlobItemInternal;
import com.azure.storage.blob.implementation.models.BlobListArrowParseException;
import com.azure.storage.blob.models.TierManagedBy;
import com.azure.storage.blob.models.TurboStatus;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Golden-payload decode tests for the vendored {@link BlobListArrowStreamReader} / {@link ArrowBlobListDeserializer}.
 * <p>
 * The fixture ({@code arrow/allcolumns.arrow.base64}) is a real Arrow IPC stream produced by the official
 * {@code arrow-vector} writer ({@code src/test/arrow-fixture-generator/ArrowFixtureGenerator.java}) and committed as a
 * frozen resource. It is a two-row page: a blob with every column the deserializer knows populated, and a virtual
 * directory whose other columns are null. These tests decode those exact bytes with the vendored reader, so any
 * regression in the vendored FlatBuffer accessors surfaces here without requiring the Arrow library on the test
 * classpath.
 */
public class BlobListArrowGoldenDecodeTests {

    @Test
    public void decodesPageWithBlobAndPrefix() throws IOException {
        ArrowBlobListDeserializer.ArrowListBlobsResult result
            = ArrowBlobListDeserializer.deserialize(openFixture("allcolumns.arrow.base64"));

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

        Map<String, String> metadata = blob.getMetadata();
        assertNotNull(metadata);
        assertEquals(2, metadata.size());
        assertEquals("v1", metadata.get("k1"));
        assertEquals("v2", metadata.get("k2"));

        BlobItemInternal prefix = items.get(1);
        assertNotNull(prefix.getName());
        assertEquals("dir/", prefix.getName().getContent());
        assertTrue(prefix.isPrefix());
        // The prefix row had no metadata entries; the reader must not surface an (empty) map for it.
        assertNull(prefix.getMetadata());
        assertNull(prefix.getProperties());
    }

    @Test
    public void allColumnsFixtureDecodesWithoutRejection() throws IOException {
        // Every column the SDK claims to handle is present in this full-schema fixture and must decode without the
        // unknown-column guard firing (no false positives) and without a type-mismatch error.
        BlobItemInternal blob
            = ArrowBlobListDeserializer.deserialize(openFixture("allcolumns.arrow.base64")).getBlobItems().get(0);

        // Spot-check one field from each Arrow type category to prove full-schema decode.
        assertEquals(Boolean.FALSE, blob.isDeleted());
        assertEquals("application/octet-stream", blob.getProperties().getContentType());
        assertEquals(7L, (long) blob.getProperties().getContentLength());
        assertEquals(1000L, blob.getProperties().getCreationTime().toEpochSecond());
        assertEquals(TurboStatus.PENDING, blob.getProperties().getTurboStatus());
        assertEquals(TierManagedBy.USER, blob.getProperties().getTierManagedBy());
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
    public void allColumnsFixturePopulatesEveryModelProperty() throws IOException {
        // Completeness guard: every property of the list-blobs model must be populated when decoding the full-schema
        // fixture. This fails if a column is in KNOWN_COLUMNS but never read by readRow, or if code generation adds a
        // property to BlobItemInternal/BlobItemPropertiesInternal without wiring it into the Arrow deserializer. A
        // property that legitimately has no Arrow column must be listed in NOT_IN_ARROW with the reason.
        BlobItemInternal blob
            = ArrowBlobListDeserializer.deserialize(openFixture("allcolumns.arrow.base64")).getBlobItems().get(0);

        List<String> missing = new ArrayList<>();
        missing.addAll(nullGetters(blob));
        missing.addAll(nullGetters(blob.getProperties()));

        assertTrue(missing.isEmpty(), "Properties not populated from the Arrow fixture: " + missing
            + ". Add the column to ArrowBlobListDeserializer (KNOWN_COLUMNS and readRow) and to ArrowFixtureGenerator,"
            + " then regenerate the fixtures (see src/test/resources/arrow/README.md), or add the getter to NOT_IN_ARROW"
            + " if the service never sends it in Arrow.");
    }

    // Getters with no corresponding Arrow column, keyed as "SimpleClassName.getter".
    private static final Set<String> NOT_IN_ARROW = new HashSet<>(Arrays.asList(
        // Only set on BlobPrefix rows, never on blob rows.
        "BlobItemInternal.isPrefix",
        // Blob expiry is only supported on hierarchical namespace (HNS) accounts, and Arrow ListBlobs on an HNS account
        // currently fails with 409 FeatureNotYetSupportedForHierarchicalNamespaceAccounts, so Expiry-Time never appears
        // in an Arrow response. Revisit if the service adds Arrow support for HNS accounts.
        "BlobItemPropertiesInternal.getExpiresOn"));

    private static List<String> nullGetters(Object model) {
        List<String> missing = new ArrayList<>();
        for (Method method : model.getClass().getMethods()) {
            String name = method.getName();
            boolean isGetter = name.startsWith("get") || name.startsWith("is");
            if (!isGetter
                || method.getParameterCount() != 0
                || Modifier.isStatic(method.getModifiers())
                || method.getDeclaringClass() == Object.class) {
                continue;
            }
            String key = model.getClass().getSimpleName() + "." + name;
            if (NOT_IN_ARROW.contains(key)) {
                continue;
            }
            try {
                if (method.invoke(model) == null) {
                    missing.add(key);
                }
            } catch (ReflectiveOperationException e) {
                throw new AssertionError("Failed to invoke " + key, e);
            }
        }
        return missing;
    }

    @Test
    public void rejectsUnknownColumn() throws IOException {
        // The service added a column a future SDK understands; this SDK must reject loudly and name the offender.
        try (InputStream stream = openFixture("reject-unknown-column.arrow.base64")) {
            BlobListArrowParseException ex
                = assertThrows(BlobListArrowParseException.class, () -> ArrowBlobListDeserializer.deserialize(stream));
            assertTrue(ex.getMessage().contains("FutureField"), "Unexpected message: " + ex.getMessage());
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
