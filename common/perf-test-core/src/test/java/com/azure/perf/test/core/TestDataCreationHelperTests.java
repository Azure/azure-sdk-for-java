// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.perf.test.core;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import reactor.core.publisher.Flux;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

public class TestDataCreationHelperTests {
    @ParameterizedTest
    @MethodSource("payloadSizes")
    public void randomByteBufferFluxCanBeConsumedTwice(int size) {
        Flux<ByteBuffer> flux = TestDataCreationHelper.createRandomByteBufferFlux(size);
        byte[] first = readBytes(flux);
        byte[] second = readBytes(flux);

        assertEquals(size, first.length);
        assertEquals(size, second.length);
        assertArrayEquals(first, second);
    }

    private static IntStream payloadSizes() {
        int blockSize = Integer.parseInt(System.getProperty("azure.core.perf.test.data.buffer.size", "1048576"));
        return IntStream.of(blockSize + 7, blockSize / 2, 2 * blockSize);
    }

    private static byte[] readBytes(Flux<ByteBuffer> flux) {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        flux.doOnNext(buffer -> {
            byte[] bytes = new byte[buffer.remaining()];
            buffer.get(bytes);
            output.write(bytes, 0, bytes.length);
        }).blockLast();
        return output.toByteArray();
    }
}
