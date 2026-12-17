// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package bench;

import com.azure.storage.blob.implementation.util.ArrowBlobListDeserializer;
import com.azure.storage.blob.implementation.util.ArrowBlobListDeserializer.ArrowListBlobsResult;
import com.azure.storage.blob.implementation.models.BlobItemInternal;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Param;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.concurrent.TimeUnit;

@State(Scope.Benchmark)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
public class ArrowDecode {
    @Param("5")
    public String decoderLayout;

    private byte[] payload;

    @Setup
    public void setup() throws IOException {
        int rows = 0;
        for (String batch : decoderLayout.split("\\+")) {
            String[] dimensions = batch.split("x");
            rows += Integer.parseInt(dimensions[0]) * (dimensions.length == 1 ? 1 : Integer.parseInt(dimensions[1]));
        }
        payload = ArrowFixtures.load(decoderLayout, "single");
        verify(decode(), rows);
    }

    static void verify(ArrowListBlobsResult result, int rows) {
        if (result.getBlobItems().size() != rows || result.getNextMarker() != null
            || !Integer.valueOf(rows).equals(result.getNumberOfRecords())) {
            throw new IllegalStateException("Unexpected Arrow listing size or continuation");
        }
        for (int i = 0; i < rows; i++) {
            BlobItemInternal item = result.getBlobItems().get(i);
            if (!("blob-" + i).equals(item.getName().getContent()) || item.getProperties().getContentLength() != 7L
                || !"v2".equals(item.getMetadata().get("k2"))) {
                throw new IllegalStateException("Unexpected decoder output at row " + i);
            }
        }
    }

    @Benchmark
    public ArrowListBlobsResult decode() {
        return ArrowBlobListDeserializer.deserialize(new ByteArrayInputStream(payload));
    }
}
