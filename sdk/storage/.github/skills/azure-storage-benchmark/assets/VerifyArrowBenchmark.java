// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package bench;

import com.azure.storage.blob.BlobContainerClient;
import com.azure.storage.blob.implementation.util.ArrowBlobListDeserializer;

import java.nio.file.Path;
import java.nio.file.Paths;

public final class VerifyArrowBenchmark {
    public static void main(String[] args) throws Exception {
        Path expected = Paths.get(args[0]).toRealPath();
        for (Class<?> type : new Class<?>[] { BlobContainerClient.class, ArrowBlobListDeserializer.class }) {
            Path actual = Paths.get(type.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();
            if (!expected.equals(actual)) {
                throw new IllegalStateException(type.getName() + " loaded from " + actual + ", expected " + expected);
            }
        }
        for (int rows : new int[] { 5, 5000 }) {
            ArrowDecode decoder = new ArrowDecode();
            decoder.rows = rows;
            decoder.setup();
            for (int pages : new int[] { 1, 2 }) {
                ArrowClientListing clients = new ArrowClientListing();
                clients.rows = rows;
                clients.pages = pages;
                clients.setup();
                clients.validateSync();
                clients.validateAsync();
                clients.listSync();
                clients.listAsync();
            }
        }
        System.out.println("Verified decoder and sync/async paging at both sizes from " + expected);
    }

    private VerifyArrowBenchmark() {
    }
}
