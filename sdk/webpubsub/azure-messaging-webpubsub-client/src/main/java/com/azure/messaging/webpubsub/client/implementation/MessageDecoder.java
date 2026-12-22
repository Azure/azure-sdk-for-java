// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.messaging.webpubsub.client.implementation;

import com.azure.core.util.logging.ClientLogger;
import com.azure.json.JsonProviders;
import com.azure.json.JsonReader;
import com.azure.messaging.webpubsub.client.implementation.models.WebPubSubMessage;

import java.io.IOException;

public final class MessageDecoder {
    private static final ClientLogger LOGGER = new ClientLogger(MessageDecoder.class);

    /**
     * Decodes a message received from the service.
     * <p>
     * A message that cannot be decoded is logged and skipped, so that it does not interrupt processing of subsequent
     * messages on the connection.
     *
     * @param s the message text.
     * @return the decoded message, or null if the message is malformed or not recognized.
     */
    public WebPubSubMessage decode(String s) {
        try (JsonReader jsonReader = JsonProviders.createReader(s)) {
            WebPubSubMessage message = WebPubSubMessage.fromJson(jsonReader);
            if (message == null) {
                LOGGER.atVerbose().log("Skipping message of unrecognized format or type.");
            }
            return message;
        } catch (IOException | RuntimeException e) {
            LOGGER.atWarning()
                .addKeyValue("exceptionType", e.getClass().getName())
                .log("Skipping message that could not be decoded.");
            return null;
        }
    }
}
