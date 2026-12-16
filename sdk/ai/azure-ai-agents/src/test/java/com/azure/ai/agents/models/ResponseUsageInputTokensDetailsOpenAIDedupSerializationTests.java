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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ResponseUsageInputTokensDetailsOpenAIDedupSerializationTests {
    @Test
    public void usagePreservesOpenAICacheWriteTokensDetails() throws IOException {
        String json = "{\"cached_tokens\":0,\"cache_write_tokens\":12,"
            + "\"cache_write_tokens_details\":{\"ttl_30m_tokens\":5,\"ttl_12h_tokens\":7}}";

        ResponseUsageInputTokensDetails details;
        try (JsonReader reader = JsonProviders.createReader(json)) {
            details = ResponseUsageInputTokensDetails.fromJson(reader);
        }

        assertNotNull(details.getCacheWriteTokensDetails());
        assertEquals(5L, details.getCacheWriteTokensDetails().ttl30mTokens());
        assertEquals(7L, details.getCacheWriteTokensDetails().ttl12hTokens());
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (JsonWriter writer = JsonProviders.createWriter(output)) {
            details.toJson(writer).flush();
        }
        String serialized = new String(output.toByteArray(), StandardCharsets.UTF_8);
        assertTrue(serialized.contains("\"cache_write_tokens_details\":{"));
        assertTrue(serialized.contains("\"ttl_30m_tokens\":5"));
        assertTrue(serialized.contains("\"ttl_12h_tokens\":7"));
    }
}
