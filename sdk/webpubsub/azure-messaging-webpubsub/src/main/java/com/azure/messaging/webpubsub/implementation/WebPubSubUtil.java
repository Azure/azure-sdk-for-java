// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.messaging.webpubsub.implementation;

import com.azure.core.util.BinaryData;
import com.azure.core.util.logging.ClientLogger;
import com.azure.json.JsonProviders;
import com.azure.json.JsonReader;
import com.azure.messaging.webpubsub.models.WebPubSubClientAccessToken;
import com.azure.messaging.webpubsub.models.WebPubSubClientProtocol;

import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Utility class for centralizing token extraction code.
 */
public final class WebPubSubUtil {
    private static final ClientLogger LOGGER = new ClientLogger(WebPubSubUtil.class);
    private static final String TOKEN = "token";

    /**
     * Extracts the token from BinaryData response of generateClientToken API.
     *
     * @param binaryData The response BinaryData.
     * @return The token extracted from the JSON payload of the generateClientToken API.
     */
    public static String getToken(BinaryData binaryData) {
        try (JsonReader jsonReader = JsonProviders.createReader(binaryData.toString())) {
            return jsonReader.readObject(reader -> {
                while (reader.nextToken() != com.azure.json.JsonToken.END_OBJECT) {
                    String fieldName = reader.getFieldName();
                    reader.nextToken();

                    if (TOKEN.equals(fieldName)) {
                        return reader.getString();
                    }
                }

                return null;
            });
        } catch (IOException e) {
            LOGGER.logThrowableAsError(new IllegalStateException("Unable to find token in the response", e));
        }
        return null;
    }

    /**
     * Builds the audience used for signing and for the client connection URL.
     *
     * @param endpoint The Web PubSub endpoint.
     * @param hub The name of the hub.
     * @param protocol The client protocol.
     * @return The HTTP or HTTPS audience URL.
     */
    public static String getClientAudience(String endpoint, String hub, WebPubSubClientProtocol protocol) {
        final String path;
        switch (protocol.toString()) {
            case "mqtt":
                path = "clients/mqtt/hubs/";
                break;

            case "socketio":
                path = "clients/socketio/hubs/";
                break;

            default:
                path = "client/hubs/";
                break;
        }
        try {
            // A path segment encodes spaces as %20, not the form-encoded '+'.
            String hubSegment = URLEncoder.encode(hub, StandardCharsets.UTF_8.name()).replace("+", "%20");
            return endpoint + (endpoint.endsWith("/") ? "" : "/") + path + hubSegment;
        } catch (UnsupportedEncodingException e) {
            throw LOGGER.logExceptionAsError(new IllegalStateException(e));
        }
    }

    /**
     * Creates a new instance of {@link WebPubSubClientAccessToken}.
     *
     * @param token The JWT token.
     * @param audience The HTTP or HTTPS audience URL.
     * @return A new instance of {@link WebPubSubClientAccessToken}.
     */
    public static WebPubSubClientAccessToken createToken(String token, String audience) {
        final String clientUrl = audience.replaceFirst("^http", "ws");
        final String url = clientUrl + "?access_token=" + token;
        return new WebPubSubClientAccessToken(token, url);
    }

    /**
     * Rejects path parameters that would navigate to another resource.
     *
     * @param value The path parameter value.
     * @param name The parameter name.
     */
    public static void validatePathParameter(String value, String name) {
        if (".".equals(value) || "..".equals(value)) {
            throw LOGGER.logExceptionAsError(new IllegalArgumentException(name + " cannot be '.' or '..'."));
        }
    }

    private WebPubSubUtil() {
        // no instances
    }

}
