// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.ai.agents.models;

import com.azure.json.JsonProviders;
import com.azure.json.JsonReader;
import com.azure.json.JsonWriter;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ImageGenToolOpenAIDedupSerializationTests {
    @Test
    public void imageGenToolPreservesOpenAIComplexityAndSvg() throws IOException {
        String json = "{\"type\":\"image_generation\",\"complexity\":\"low\","
            + "\"svg\":{\"model\":\"gpt-image-1\",\"reasoning\":{\"effort\":\"high\"}}}";

        ImageGenTool tool;
        try (JsonReader reader = JsonProviders.createReader(json)) {
            tool = ImageGenTool.fromJson(reader);
        }

        assertNotNull(tool.getComplexity());
        assertNotNull(tool.getSvg());
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (JsonWriter writer = JsonProviders.createWriter(output)) {
            tool.toJson(writer).flush();
        }
        String serialized = new String(output.toByteArray(), StandardCharsets.UTF_8);
        assertTrue(serialized.contains("\"complexity\":\"low\""));
        assertTrue(serialized.contains("\"svg\":{"));
        assertTrue(serialized.contains("\"effort\":\"high\""));
    }
}
