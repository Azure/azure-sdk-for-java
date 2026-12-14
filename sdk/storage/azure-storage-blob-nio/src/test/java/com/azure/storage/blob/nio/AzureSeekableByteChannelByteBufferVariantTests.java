// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.blob.nio;

import com.azure.core.http.HttpClient;
import com.azure.core.http.HttpPipelineBuilder;
import com.azure.storage.blob.BlobClient;
import com.azure.storage.blob.BlobClientBuilder;
import com.azure.storage.blob.options.BlobInputStreamOptions;
import com.azure.storage.common.test.shared.ByteBufferState;
import com.azure.storage.common.test.shared.TestByteBufferVariant;
import com.azure.storage.common.test.shared.http.MockBlobTransferHttpClient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

import static com.azure.core.test.utils.TestUtils.assertArraysEqual;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Offline tests verifying that {@link AzureSeekableByteChannel} reads into and writes from only the bytes between a
 * buffer's position and limit, for every buffer variant (see {@link TestByteBufferVariant}).
 */
public class AzureSeekableByteChannelByteBufferVariantTests {
    private static final String ENDPOINT = "https://account.blob.core.windows.net";
    // Any path on an open file system; the channel only checks that the path's file system is open.
    private static final Path PATH = Paths.get("blob");
    private static final int DATA_LENGTH = 10_000;
    private static final int READ_BLOCK_SIZE = 4096;

    @ParameterizedTest
    @EnumSource(TestByteBufferVariant.class)
    public void writeUploadsOnlyExposedBytes(TestByteBufferVariant variant) throws IOException {
        byte[] content = randomBytes(DATA_LENGTH, 1);
        ByteBufferState src = variant.wrap(content);
        MockBlobTransferHttpClient httpClient = new MockBlobTransferHttpClient();

        AzureSeekableByteChannel channel = writeChannel(httpClient);
        assertEquals(DATA_LENGTH, channel.write(src.getBuffer()));
        channel.close();

        assertArraysEqual(content, httpClient.getBlobContent());
        // The source buffer is consumed, but its data is not modified.
        src.assertNoBytesChanged();
        src.assertPositionAndLimit(src.getOriginalLimit(), src.getOriginalLimit());
    }

    @Test
    public void writeUploadsOnlyExposedBytesOfMixedBuffers() throws IOException {
        byte[] content = randomBytes(DATA_LENGTH, 2);
        List<ByteBufferState> sources = TestByteBufferVariant.mixed(content, 1000);
        MockBlobTransferHttpClient httpClient = new MockBlobTransferHttpClient();

        AzureSeekableByteChannel channel = writeChannel(httpClient);
        for (ByteBufferState src : sources) {
            assertEquals(src.getLength(), channel.write(src.getBuffer()));
        }
        channel.close();

        assertArraysEqual(content, httpClient.getBlobContent());
        for (ByteBufferState src : sources) {
            src.assertNoBytesChanged();
        }
    }

    @ParameterizedTest
    @EnumSource(value = TestByteBufferVariant.class, names = "READ_ONLY", mode = EnumSource.Mode.EXCLUDE)
    public void readFillsOnlyExposedBytes(TestByteBufferVariant variant) throws IOException {
        byte[] blobContent = randomBytes(DATA_LENGTH, 3);
        ByteBufferState dst = variant.allocate(DATA_LENGTH);
        MockBlobTransferHttpClient httpClient = new MockBlobTransferHttpClient(blobContent);

        assertEquals(DATA_LENGTH, readChannel(httpClient).read(dst.getBuffer()));

        assertArraysEqual(blobContent, dst.getExposedBytes());
        dst.assertOnlyExposedBytesChanged();
        dst.assertPositionAndLimit(dst.getOriginalLimit(), dst.getOriginalLimit());
    }

    @Test
    public void readFillsOnlyExposedBytesOfMixedBuffers() throws IOException {
        byte[] blobContent = randomBytes(DATA_LENGTH, 4);
        MockBlobTransferHttpClient httpClient = new MockBlobTransferHttpClient(blobContent);
        AzureSeekableByteChannel channel = readChannel(httpClient);

        List<TestByteBufferVariant> variants = TestByteBufferVariant.writableVariants();
        int pieceLength = 1000;
        for (int offset = 0, i = 0; offset < DATA_LENGTH; offset += pieceLength, i++) {
            int length = Math.min(pieceLength, DATA_LENGTH - offset);
            ByteBufferState dst = variants.get(i % variants.size()).allocate(length);

            assertEquals(length, channel.read(dst.getBuffer()));

            assertArraysEqual(Arrays.copyOfRange(blobContent, offset, offset + length), dst.getExposedBytes());
            dst.assertOnlyExposedBytesChanged();
        }
    }

    private static AzureSeekableByteChannel writeChannel(HttpClient httpClient) {
        return new AzureSeekableByteChannel(
            new NioBlobOutputStream(blobClient(httpClient).getBlockBlobClient().getBlobOutputStream(true), PATH), PATH);
    }

    private static AzureSeekableByteChannel readChannel(HttpClient httpClient) {
        return new AzureSeekableByteChannel(new NioBlobInputStream(
            blobClient(httpClient).openInputStream(new BlobInputStreamOptions().setBlockSize(READ_BLOCK_SIZE)), PATH),
            PATH);
    }

    private static byte[] randomBytes(int length, long seed) {
        byte[] bytes = new byte[length];
        new Random(seed).nextBytes(bytes);
        return bytes;
    }

    private static BlobClient blobClient(HttpClient httpClient) {
        return new BlobClientBuilder().endpoint(ENDPOINT)
            .containerName("container")
            .blobName("blob")
            .pipeline(new HttpPipelineBuilder().httpClient(httpClient).build())
            .buildClient();
    }
}
