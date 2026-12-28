// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.messaging.webpubsub.client.implementation;

import com.azure.json.JsonReader;
import com.azure.json.JsonToken;

import java.io.IOException;

/**
 * Helpers for reading protocol message fields from a {@link JsonReader}.
 */
public final class JsonReaderUtils {

    private JsonReaderUtils() {
    }

    /**
     * Reads the current token as a String field value.
     * <p>
     * JSON null is read as null. A JSON object or array is rejected, so that a nested value can never be read as
     * fields of the enclosing message.
     *
     * @param reader The JsonReader positioned on the field value.
     * @return The String value, or null if the value is JSON null.
     * @throws IllegalStateException If the current token is the start of a JSON object or array.
     * @throws IOException If the value cannot be read.
     */
    public static String readString(JsonReader reader) throws IOException {
        JsonToken token = reader.currentToken();
        if (token == JsonToken.NULL) {
            return null;
        }
        if (token == JsonToken.START_OBJECT || token == JsonToken.START_ARRAY) {
            throw new IllegalStateException("Unexpected token '" + token + "' for a string field.");
        }
        return reader.getString();
    }
}
