// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package bench;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.zip.GZIPInputStream;

final class ArrowFixtures {
    static final String CONTENT_TYPE = "application/vnd.apache.arrow.stream";
    static final String MARKER = "page2";

    static byte[] load(int rows, String page) throws IOException {
        try (GZIPInputStream input = new GZIPInputStream(Files.newInputStream(
            Paths.get(System.getProperty("bench.fixtures"), rows + "-" + page + ".arrow.gz")))) {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int read;
            while ((read = input.read(buffer)) != -1) {
                bytes.write(buffer, 0, read);
            }
            return bytes.toByteArray();
        }
    }

    private ArrowFixtures() {
    }
}
