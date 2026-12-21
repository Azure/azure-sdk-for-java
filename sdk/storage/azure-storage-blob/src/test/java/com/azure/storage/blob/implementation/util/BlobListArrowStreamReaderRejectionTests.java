// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.blob.implementation.util;

import com.azure.storage.blob.implementation.models.BlobListArrowParseException;
import com.azure.storage.blob.implementation.util.apachearrow.Buffer;
import com.azure.storage.blob.implementation.util.apachearrow.Message;
import com.azure.storage.blob.implementation.util.apachearrow.MessageHeader;
import com.azure.storage.blob.implementation.util.apachearrow.RecordBatch;
import com.azure.storage.blob.implementation.util.flatbuffers.Struct;
import com.azure.storage.blob.implementation.util.flatbuffers.Table;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Parity tests for Arrow IPC content the ListBlobs reader intentionally rejects or treats as an error. The payloads
 * are committed golden fixtures (see {@code src/test/resources/arrow}) originally produced with the official
 * {@code arrow-vector} writer, so these tests validate the vendored reader's rejection paths against genuine Arrow
 * output with no Arrow dependency. The remaining cases cover malformed/edge inputs that the writer cannot produce
 * (null and empty streams).
 */
public class BlobListArrowStreamReaderRejectionTests {

    @Test
    public void preservesReadFailureAndDoesNotCloseCallerStream() {
        IOException cause = new IOException("test read failure");
        InputStream stream = new InputStream() {
            @Override
            public int read() throws IOException {
                throw cause;
            }

            @Override
            public void close() {
                throw new AssertionError("The caller owns this stream");
            }
        };
        BlobListArrowParseException error
            = assertThrows(BlobListArrowParseException.class, () -> ArrowBlobListDeserializer.deserialize(stream, "1"));
        assertEquals("ListBlobs Arrow parse failure: unable to read IPC stream.", error.getMessage());
        assertSame(cause, error.getCause());
    }

    @Test
    public void rejectsNullBytes() {
        BlobListArrowParseException error
            = assertThrows(BlobListArrowParseException.class, () -> ArrowBlobListDeserializer.deserializeBytes(null));
        assertEquals("ListBlobs Arrow parse failure: input byte array is null.", error.getMessage());
    }

    @Test
    public void rejectsBytesWithNoSchema() {
        BlobListArrowParseException ex = assertThrows(BlobListArrowParseException.class,
            () -> ArrowBlobListDeserializer.deserializeBytes(new byte[0]));
        assertTrue(ex.getMessage().contains("stream contained no schema"), "Unexpected message: " + ex.getMessage());
    }

    @Test
    public void sizeHintDoesNotHideTruncatedMetadata() {
        byte[] bytes = { -1, -1, -1, -1, 16, 0, 0, 0 };
        BlobListArrowParseException error = assertThrows(BlobListArrowParseException.class,
            () -> ArrowBlobListDeserializer.deserialize(new ByteArrayInputStream(bytes), "8192"));
        assertEquals("ListBlobs Arrow parse failure: message metadata length is out of bounds.", error.getMessage());
    }

    @Test
    public void rejectsNullStream() {
        BlobListArrowParseException ex
            = assertThrows(BlobListArrowParseException.class, () -> ArrowBlobListDeserializer.deserialize(null));
        assertTrue(ex.getMessage().contains("input stream is null"), "Unexpected message: " + ex.getMessage());
    }

    @Test
    public void rejectsStreamWithNoSchema() {
        InputStream stream = new ByteArrayInputStream(new byte[0]);
        BlobListArrowParseException ex
            = assertThrows(BlobListArrowParseException.class, () -> ArrowBlobListDeserializer.deserialize(stream));
        assertTrue(ex.getMessage().contains("stream contained no schema"), "Unexpected message: " + ex.getMessage());
    }

    @Test
    public void rejectsDictionaryEncodedStreams() throws IOException {
        assertRejected("reject-dictionary.arrow.base64", "dictionary-encoded streams are not supported");
    }

    @Test
    public void rejectsUnsupportedColumnType() throws IOException {
        assertRejected("reject-float.arrow.base64", "unsupported Arrow type 'FloatingPoint'");
    }

    @Test
    public void rejectsUnsupportedTimestampUnit() throws IOException {
        assertRejected("reject-timestamp-milli.arrow.base64", "unsupported timestamp unit 'MILLISECOND'");
    }

    @Test
    public void rejectsMapWithNonStringValues() throws IOException {
        assertRejected("reject-map-nonstring.arrow.base64", "map entries must be string keys and values");
    }

    @Test
    public void decodesValidAndEmptyStringValues() {
        BlobListArrowStreamReader.StringColumn column
            = stringColumn(new int[] { 0, 2, 2 }, "hi".getBytes(StandardCharsets.UTF_8), 2);
        assertEquals("hi", column.get(0));
        assertEquals("", column.get(1));
    }

    @Test
    public void rejectsDecreasingStringOffsets() {
        assertInvalidString(stringColumn(new int[] { 2, 1 }, "hi".getBytes(StandardCharsets.UTF_8), 2));
    }

    @Test
    public void rejectsOverflowingStringLength() {
        assertInvalidString(
            stringColumn(new int[] { Integer.MAX_VALUE, Integer.MIN_VALUE }, "hi".getBytes(StandardCharsets.UTF_8), 2));
    }

    @Test
    public void rejectsNegativeStringOffset() {
        assertInvalidString(stringColumn(new int[] { -1, 1 }, "hi".getBytes(StandardCharsets.UTF_8), 2));
    }

    @Test
    public void rejectsStringOffsetBeyondDataBuffer() {
        assertInvalidString(stringColumn(new int[] { 0, 3 }, "hi".getBytes(StandardCharsets.UTF_8), 2));
    }

    @Test
    public void rejectsTruncatedStringOffsetsBuffer() {
        BlobListArrowStreamReader.StringColumn column
            = stringColumn(new int[] { 0, 2 }, "hi".getBytes(StandardCharsets.UTF_8), 2);
        BlobListArrowParseException ex = assertThrows(BlobListArrowParseException.class, () -> column.get(1));
        assertTrue(ex.getMessage().contains("offsets buffer is too short"), "Unexpected message: " + ex.getMessage());
    }

    @ParameterizedTest
    @ValueSource(longs = { -1, Long.MAX_VALUE, 4294967296L })
    public void rejectsBufferOutsideRecordBatchBody(long offset) throws Exception {
        byte[] bytes;
        try (InputStream stream = openFixture("representative.arrow.base64")) {
            bytes = readAll(stream);
        }
        corruptFirstRecordBatchBufferOffset(bytes, offset);

        BlobListArrowParseException ex
            = assertThrows(BlobListArrowParseException.class, () -> ArrowBlobListDeserializer.deserializeBytes(bytes));
        assertTrue(ex.getMessage().contains("outside the message body"), "Unexpected message: " + ex.getMessage());
        ex = assertThrows(BlobListArrowParseException.class,
            () -> ArrowBlobListDeserializer.deserialize(new ByteArrayInputStream(bytes)));
        assertTrue(ex.getMessage().contains("outside the message body"), "Unexpected message: " + ex.getMessage());
        ex = assertThrows(BlobListArrowParseException.class,
            () -> ArrowBlobListDeserializer.deserialize(new ByteArrayInputStream(bytes), "8192"));
        assertTrue(ex.getMessage().contains("outside the message body"), "Unexpected message: " + ex.getMessage());
    }

    @ParameterizedTest
    @ValueSource(longs = { Long.MAX_VALUE - 1, Long.MAX_VALUE })
    public void rejectsOverflowingMessageBodyLength(long bodyLength) throws Exception {
        byte[] bytes;
        try (InputStream stream = openFixture("representative.arrow.base64")) {
            bytes = readAll(stream);
        }
        corruptFirstRecordBatchBodyLength(bytes, bodyLength);

        assertBodyLengthRejected(() -> ArrowBlobListDeserializer.deserializeBytes(bytes));
        assertBodyLengthRejected(() -> ArrowBlobListDeserializer.deserialize(new ByteArrayInputStream(bytes), "8192"));
    }

    // region helpers

    private static void corruptFirstRecordBatchBodyLength(byte[] bytes, long newBodyLength) throws Exception {
        ByteBuffer stream = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        int pos = 0;
        while (pos + 8 <= bytes.length) {
            int metadataLength = stream.getInt(pos + 4);
            pos += 8;
            ByteBuffer messageBuffer
                = ByteBuffer.wrap(bytes, pos, metadataLength).slice().order(ByteOrder.LITTLE_ENDIAN);
            Message message = Message.getRootAsMessage(messageBuffer);
            if (message.headerType() == MessageHeader.RECORD_BATCH) {
                Field tablePosition = Table.class.getDeclaredField("bb_pos");
                tablePosition.setAccessible(true);
                int tablePos = tablePosition.getInt(message);
                int vtablePos = tablePos - messageBuffer.getInt(tablePos);
                int bodyLengthOffset = messageBuffer.getShort(vtablePos + 10);
                stream.putLong(messageBuffer.arrayOffset() + tablePos + bodyLengthOffset, newBodyLength);
                return;
            }
            pos += metadataLength + (int) message.bodyLength();
        }
        throw new IllegalStateException("fixture contains no record batch");
    }

    /**
     * Overwrites the offset of the first buffer in the first record batch of a modern (continuation-marker) stream.
     */
    private static void corruptFirstRecordBatchBufferOffset(byte[] bytes, long newOffset) throws Exception {
        ByteBuffer stream = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        int pos = 0;
        while (pos + 8 <= bytes.length) {
            int metadataLength = stream.getInt(pos + 4);
            pos += 8;
            ByteBuffer messageBuffer
                = ByteBuffer.wrap(bytes, pos, metadataLength).slice().order(ByteOrder.LITTLE_ENDIAN);
            Message message = Message.getRootAsMessage(messageBuffer);
            if (message.headerType() == MessageHeader.RECORD_BATCH) {
                Buffer buffer = ((RecordBatch) message.header(new RecordBatch())).buffers(0);
                Field bbPos = Struct.class.getDeclaredField("bb_pos");
                bbPos.setAccessible(true);
                stream.putLong(messageBuffer.arrayOffset() + bbPos.getInt(buffer), newOffset);
                return;
            }
            pos += metadataLength + (int) message.bodyLength();
        }
        throw new IllegalStateException("fixture contains no record batch");
    }

    private static void assertBodyLengthRejected(Runnable decode) {
        BlobListArrowParseException ex = assertThrows(BlobListArrowParseException.class, decode::run);
        assertEquals("ListBlobs Arrow parse failure: message body length is out of bounds.", ex.getMessage());
    }

    @Test
    public void rejectsOverflowingMapSpan() {
        BlobListArrowStreamReader.StringColumn child = stringColumn(new int[] { 0, 1 }, new byte[] { 1 }, 1);
        BlobListArrowStreamReader.MapColumn map = mapColumn(-1_000_000_000, 2_000_000_000, child);
        assertThrows(BlobListArrowParseException.class, () -> map.get(0));
    }

    @Test
    public void decodesAllMapEntriesBeyondInitialCapacityHint() {
        byte[] data = "abcdefghijklm".getBytes(StandardCharsets.UTF_8);
        int[] offsets = new int[data.length + 1];
        for (int i = 0; i < offsets.length; i++) {
            offsets[i] = i;
        }
        BlobListArrowStreamReader.StringColumn child = stringColumn(offsets, data, data.length);
        Map<String, String> result = mapColumn(0, data.length, child).get(0);
        assertEquals(data.length, result.size());
        for (byte entry : data) {
            String key = String.valueOf((char) entry);
            assertEquals(key, result.get(key));
        }
    }

    private static BlobListArrowStreamReader.MapColumn mapColumn(int start, int end,
        BlobListArrowStreamReader.StringColumn child) {
        ByteBuffer offsets = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN);
        offsets.putInt(start).putInt(end);
        return new BlobListArrowStreamReader.MapColumn(1, null, new BlobListArrowStreamReader.BufferRegion(0, 8), child,
            child, offsets, 0);
    }

    private static BlobListArrowStreamReader.StringColumn stringColumn(int[] offsets, byte[] data,
        long declaredDataLength) {
        ByteBuffer body = ByteBuffer.allocate(offsets.length * 4 + data.length).order(ByteOrder.LITTLE_ENDIAN);
        for (int offset : offsets) {
            body.putInt(offset);
        }
        body.put(data);
        return new BlobListArrowStreamReader.StringColumn(offsets.length - 1, null,
            new BlobListArrowStreamReader.BufferRegion(0, offsets.length * 4L),
            new BlobListArrowStreamReader.BufferRegion(offsets.length * 4L, declaredDataLength), body, 0);
    }

    private static void assertInvalidString(BlobListArrowStreamReader.StringColumn column) {
        BlobListArrowParseException ex = assertThrows(BlobListArrowParseException.class, () -> column.get(0));
        assertTrue(ex.getMessage().contains("invalid offsets"), "Unexpected message: " + ex.getMessage());
    }

    private static void assertRejected(String fixture, String expectedMessageFragment) throws IOException {
        try (InputStream stream = openFixture(fixture)) {
            BlobListArrowParseException ex
                = assertThrows(BlobListArrowParseException.class, () -> ArrowBlobListDeserializer.deserialize(stream));
            assertTrue(ex.getMessage().contains(expectedMessageFragment), "Unexpected message: " + ex.getMessage());
        }
        try (InputStream stream = openFixture(fixture)) {
            byte[] bytes = readAll(stream);
            BlobListArrowParseException ex = assertThrows(BlobListArrowParseException.class,
                () -> ArrowBlobListDeserializer.deserializeBytes(bytes));
            assertTrue(ex.getMessage().contains(expectedMessageFragment), "Unexpected message: " + ex.getMessage());
        }
    }

    private static InputStream openFixture(String name) throws IOException {
        byte[] base64;
        try (InputStream resource
            = BlobListArrowStreamReaderRejectionTests.class.getResourceAsStream("/arrow/" + name)) {
            assertNotNull(resource, "missing test fixture: arrow/" + name);
            base64 = readAll(resource);
        }
        return new ByteArrayInputStream(Base64.getDecoder().decode(base64));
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

    //endregion
}
