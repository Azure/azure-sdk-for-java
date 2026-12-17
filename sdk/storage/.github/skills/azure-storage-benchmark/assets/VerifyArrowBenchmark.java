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
        for (String layout : args[1].split(",")) {
            if (layout.equals("-")) {
                continue;
            }
            ArrowDecode decoder = new ArrowDecode();
            decoder.decoderLayout = layout;
            decoder.setup();
        }
        for (String listing : args[2].split(",")) {
            if (listing.equals("-")) {
                continue;
            }
            ArrowClientListing clients = new ArrowClientListing();
            clients.listing = listing;
            clients.setup();
            clients.validateSync();
            clients.validateAsync();
            clients.listSync();
            clients.listAsync();
        }
        System.out.println("Verified decoder layouts " + args[1] + " and client listings " + args[2] + " from " + expected);
    }

    private VerifyArrowBenchmark() {
    }
}
