// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.perf.test.core;

import com.azure.core.util.BinaryData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class RepeatingInputStreamTests {
    @Test
    public void singleByteReadsAdvanceToEnd() throws IOException {
        RepeatingInputStream stream
            = new RepeatingInputStream(BinaryData.fromBytes(new byte[] { 0x01, (byte) 0x80 }), 3);

        assertEquals(3, stream.available());
        assertEquals(1, stream.read());
        assertEquals(2, stream.available());
        assertEquals(128, stream.read());
        assertEquals(1, stream.available());
        assertEquals(1, stream.read());
        assertEquals(0, stream.available());
        assertEquals(-1, stream.read());
        assertEquals(-1, stream.read());
        assertEquals(0, stream.available());
    }

    @Test
    public void singleByteAndBulkReadsSharePosition() throws IOException {
        RepeatingInputStream stream = new RepeatingInputStream(BinaryData.fromBytes(new byte[] { 1, 2, 3 }), 6);
        byte[] buffer = new byte[4];

        assertEquals(1, stream.read());
        assertEquals(2, stream.read(buffer, 1, 2));
        assertArrayEquals(new byte[] { 0, 2, 3, 0 }, buffer);
        assertEquals(3, stream.available());
        assertEquals(1, stream.read());
        assertEquals(2, stream.read(buffer));
        assertArrayEquals(new byte[] { 2, 3, 3, 0 }, buffer);
        assertEquals(0, stream.available());
        assertEquals(-1, stream.read());
        assertEquals(-1, stream.read(buffer));
    }

    @Test
    public void zeroLengthStreamIsAtEnd() throws IOException {
        RepeatingInputStream stream = new RepeatingInputStream(BinaryData.fromBytes(new byte[] { 1 }), 0);

        assertEquals(0, stream.available());
        assertEquals(-1, stream.read());
        assertEquals(-1, stream.read(new byte[1]));
        stream.reset();
        assertEquals(-1, stream.read());
    }

    @Test
    public void markAndResetRestoreSingleBytePosition() throws IOException {
        RepeatingInputStream stream = new RepeatingInputStream(BinaryData.fromBytes(new byte[] { 1, 2, 3 }), 5);

        assertEquals(1, stream.read());
        stream.mark(3);
        assertEquals(2, stream.read());
        assertEquals(3, stream.read());
        assertEquals(-1, stream.read());
        assertEquals(-1, stream.read(new byte[1]));
        stream.reset();
        assertEquals(4, stream.available());
        assertEquals(2, stream.read());
        assertEquals(3, stream.read());
        assertEquals(-1, stream.read());
    }

    @ParameterizedTest
    @ValueSource(longs = { 0, 2, 3 })
    public void singleByteReadsHonorReadLimit(long readLimit) throws IOException {
        RepeatingInputStream stream = new RepeatingInputStream(BinaryData.fromBytes(new byte[] { 1, 2, 3 }), 5);
        stream.mark(readLimit);

        for (int i = 0; i < readLimit; i++) {
            assertEquals(i + 1, stream.read());
        }
        assertEquals(-1, stream.read());
        assertEquals(-1, stream.read(new byte[1]));
        assertEquals(5 - readLimit, stream.available());
        stream.reset();
        assertEquals(5, stream.available());
        assertEquals(readLimit == 0 ? -1 : 1, stream.read());
    }

    @ParameterizedTest
    @ValueSource(ints = { 100, 2 * 1024 * 1024 })
    public void generateRandomStream(int length) throws IOException {
        RepeatingInputStream stream = new RepeatingInputStream(length);
        assertEquals(length, stream.available());
        assertTrue(stream.markSupported());

        byte[] allBytes = readAllBytes(stream, length, length);

        assertEquals(0, stream.available());
        stream.reset();
        assertEquals(length, stream.available());

        assertContentEquals(allBytes, stream, 11);
    }

    @ParameterizedTest
    @ValueSource(ints = { 10, 100, 2 * 1024 * 1024 })
    public void generateStreamFromSource(int length) throws IOException {
        String bufferStr = "Sample content - we'll repeat this string.";
        String expected
            = String.join("", Collections.nCopies((length / bufferStr.length()) + 1, bufferStr)).substring(0, length);

        RepeatingInputStream stream = new RepeatingInputStream(BinaryData.fromString(bufferStr), length);
        assertEquals(length, stream.available());

        byte[] allBytes = readAllBytes(stream, length, length);
        assertEquals(expected, new String(allBytes, StandardCharsets.UTF_8));
        stream.reset();

        assertContentEquals(allBytes, stream, 37);
    }

    private byte[] readAllBytes(InputStream actual, int step, int length) throws IOException {
        byte[] buffer = new byte[length];
        int pos = 0;
        int read;
        while ((read = actual.read(buffer, pos, step)) > 0) {
            pos += read;
        }

        return buffer;
    }

    private void assertContentEquals(byte[] expected, InputStream actual, int step) throws IOException {
        byte[] buffer = readAllBytes(actual, step, expected.length);
        for (int i = 0; i < expected.length; i++) {
            assertEquals(expected[i], buffer[i]);
        }
    }
}
