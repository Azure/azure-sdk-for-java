// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.messaging.webpubsub.client.implementation;

import com.azure.core.util.BinaryData;
import com.azure.core.util.logging.ClientLogger;
import com.azure.json.JsonOptions;
import com.azure.json.JsonProviders;
import com.azure.json.JsonReader;
import com.azure.json.JsonToken;
import com.azure.json.JsonWriter;
import com.azure.messaging.webpubsub.client.implementation.models.SendEventMessage;
import com.azure.messaging.webpubsub.client.implementation.models.SendToGroupMessage;
import com.azure.messaging.webpubsub.client.implementation.models.WebPubSubMessage;
import com.azure.messaging.webpubsub.client.models.WebPubSubDataFormat;

import java.io.IOException;
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.util.Base64;
import java.util.Objects;
import java.util.function.Consumer;

public final class MessageEncoder {
    private static final ClientLogger LOGGER = new ClientLogger(MessageEncoder.class);

    private static final JsonOptions STRICT_JSON_OPTIONS = new JsonOptions().setNonNumericNumbersSupported(false);

    /**
     * Reads the content as exactly one JSON value and writes it back with a {@link JsonWriter}.
     * <p>
     * Readers of some JsonProvider implementations are lenient, e.g. they accept unescaped control characters in
     * strings or capitalized literals. Writing the value back guarantees the result is always well-formed JSON.
     *
     * @param content the content.
     * @return the re-written JSON, or null if the content is not exactly one valid JSON value.
     */
    public static String normalizeJson(String content) {
        if (content == null) {
            return null;
        }
        try (JsonReader reader = JsonProviders.createReader(content, STRICT_JSON_OPTIONS)) {
            // The writer only writes to memory. It's closed only when a complete value is written, as closing an
            // incomplete writer fails.
            StringWriter output = new StringWriter();
            JsonWriter writer = JsonProviders.createWriter(output);
            int depth = 0;
            do {
                JsonToken token = reader.nextToken();
                if (token == null) {
                    return null;
                }
                switch (token) {
                    case START_OBJECT:
                        writer.writeStartObject();
                        depth++;
                        break;

                    case START_ARRAY:
                        writer.writeStartArray();
                        depth++;
                        break;

                    case END_OBJECT:
                        writer.writeEndObject();
                        depth--;
                        break;

                    case END_ARRAY:
                        writer.writeEndArray();
                        depth--;
                        break;

                    case FIELD_NAME:
                        writer.writeFieldName(reader.getFieldName());
                        break;

                    case STRING:
                        writer.writeString(reader.getString());
                        break;

                    case NUMBER:
                        writer.writeRawValue(reader.getText());
                        break;

                    case BOOLEAN:
                        writer.writeBoolean(reader.getBoolean());
                        break;

                    case NULL:
                        writer.writeNull();
                        break;

                    default:
                        return null;
                }
            } while (depth > 0);

            JsonToken token = reader.nextToken();
            if (depth != 0 || (token != null && token != JsonToken.END_DOCUMENT)) {
                return null;
            }
            writer.close();
            return output.toString();
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    public String encode(WebPubSubMessage object) {
        if (object instanceof SendToGroupMessage) {
            updateDataForType((SendToGroupMessage) object);
        } else if (object instanceof SendEventMessage) {
            updateDataForType((SendEventMessage) object);
        }

        try (StringWriter output = new StringWriter(); JsonWriter writer = JsonProviders.createWriter(output)) {
            object.toJson(writer).flush();
            return output.toString();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void updateDataForType(SendToGroupMessage message) {
        updateDataForType(message.getDataType(), message.getData(), message::setData);
    }

    private static void updateDataForType(SendEventMessage message) {
        updateDataForType(message.getDataType(), message.getData(), message::setData);
    }

    private static void updateDataForType(String dataType, Object data, Consumer<Object> dataUpdater) {
        if (WebPubSubDataFormat.BINARY.toString().equals(dataType)
            || WebPubSubDataFormat.PROTOBUF.toString().equals(dataType)) {
            if (data instanceof BinaryData) {
                BinaryData content = (BinaryData) data;
                data = Base64.getEncoder().encodeToString(content.toBytes());
                dataUpdater.accept(data);
            }
        } else if (WebPubSubDataFormat.TEXT.toString().equals(dataType)) {
            if (data instanceof BinaryData) {
                BinaryData content = (BinaryData) data;
                data = content.toString();
                dataUpdater.accept(data);
            }
        } else if (WebPubSubDataFormat.JSON.toString().equals(dataType)) {
            // JSON content is written into the message as raw JSON, so it must be exactly one well-formed JSON value.
            String json = normalizeJson(Objects.toString(data, null));
            if (json == null) {
                throw LOGGER
                    .logExceptionAsError(new IllegalArgumentException("JSON data must be a single valid JSON value."));
            }
            dataUpdater.accept(json);
        }
    }
}
