// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.core.implementation;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for GraalVM Native Image metadata and class-initialization safety in {@code azure-core}.
 */
public class NativeImagePropertiesTests {
    private static final String NATIVE_IMAGE_PROPERTIES_PATH
        = "/META-INF/native-image/com.azure/azure-core/native-image.properties";

    @Test
    public void nativeImagePropertiesDoesNotForceBuildTimeInitialization() throws IOException {
        Properties properties = new Properties();
        try (InputStream stream = ImplUtils.class.getResourceAsStream(NATIVE_IMAGE_PROPERTIES_PATH)) {
            assertNotNull(stream, "Missing " + NATIVE_IMAGE_PROPERTIES_PATH);
            properties.load(stream);
        }

        String args = properties.getProperty("Args");
        assertNotNull(args, "Expected Args property in " + NATIVE_IMAGE_PROPERTIES_PATH);

        List<String> tokens = Arrays.asList(args.trim().split("\\s+"));
        assertTrue(tokens.contains("-H:+AddAllCharsets"), "Expected -H:+AddAllCharsets in native-image.properties");
        assertFalse(args.contains("--initialize-at-build-time"),
            "native-image.properties must not force build-time initialization");
        assertFalse(args.contains("-H:+ReportExceptionStackTraces"),
            "native-image.properties must not set builder diagnostic flags");
        assertFalse(args.contains("ReportUnsupportedElementsAtRuntime"),
            "native-image.properties must not set unsupported-elements flags");
        assertFalse(args.contains("--report-unsupported-elements-at-runtime"),
            "native-image.properties must not set unsupported-elements flags");
    }

    @Test
    public void implUtilsDoesNotEagerlyHoldCharsets() {
        assertTrue(Arrays.stream(ImplUtils.class.getDeclaredFields()).noneMatch(f -> f.getType() == Charset.class),
            "ImplUtils should resolve non-standard charsets lazily rather than during <clinit>");
    }
}
