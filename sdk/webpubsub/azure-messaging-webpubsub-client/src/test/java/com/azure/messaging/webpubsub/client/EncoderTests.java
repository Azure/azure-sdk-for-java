// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.messaging.webpubsub.client;

import com.azure.core.util.BinaryData;
import com.azure.messaging.webpubsub.client.implementation.MessageEncoder;
import com.azure.messaging.webpubsub.client.implementation.models.SendEventMessage;
import com.azure.messaging.webpubsub.client.implementation.models.SendToGroupMessage;
import com.azure.messaging.webpubsub.client.models.WebPubSubDataFormat;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class EncoderTests {
    private final MessageEncoder encoder = new MessageEncoder();

    @Test
    public void testSendToGroupJsonMessage() {
        SendToGroupMessage message = new SendToGroupMessage().setAckId(1L)
            .setGroup("group")
            .setDataType(WebPubSubDataFormat.JSON.toString())
            .setData(BinaryData.fromString("{\"key\":\"value\"}"));

        assertEquals("{\"type\":\"sendToGroup\",\"ackId\":1,\"group\":\"group\",\"noEcho\":false,\"dataType\":\"json\","
            + "\"data\":{\"key\":\"value\"}}", encoder.encode(message));
    }

    @Test
    public void testSendEventJsonMessage() {
        SendEventMessage message = new SendEventMessage().setAckId(2L)
            .setEvent("event")
            .setDataType(WebPubSubDataFormat.JSON.toString())
            .setData(BinaryData.fromString("[1,2]"));

        assertEquals("{\"type\":\"event\",\"ackId\":2,\"event\":\"event\",\"dataType\":\"json\",\"data\":[1,2]}",
            encoder.encode(message));
    }

    @Test
    public void testSendToGroupTextMessage() {
        SendToGroupMessage message = new SendToGroupMessage().setAckId(3L)
            .setGroup("group")
            .setDataType(WebPubSubDataFormat.TEXT.toString())
            .setData(BinaryData.fromString("{\"key\":\"value\"}"));

        assertEquals("{\"type\":\"sendToGroup\",\"ackId\":3,\"group\":\"group\",\"noEcho\":false,\"dataType\":\"text\","
            + "\"data\":\"{\\\"key\\\":\\\"value\\\"}\"}", encoder.encode(message));
    }

    @ParameterizedTest
    @MethodSource("validJsonData")
    public void testJsonDataIsWrittenAsCompactJson(String json, String expected) {
        SendEventMessage message = new SendEventMessage().setAckId(4L)
            .setEvent("event")
            .setDataType(WebPubSubDataFormat.JSON.toString())
            .setData(BinaryData.fromString(json));

        assertEquals(
            "{\"type\":\"event\",\"ackId\":4,\"event\":\"event\",\"dataType\":\"json\",\"data\":" + expected + "}",
            encoder.encode(message));
    }

    private static Stream<Arguments> validJsonData() {
        return Stream.of(Arguments.of("\"hello\"", "\"hello\""), Arguments.of("42", "42"),
            Arguments.of("1.5e3", "1.5e3"), Arguments.of("true", "true"), Arguments.of("null", "null"),
            Arguments.of("\"line\\nbreak\"", "\"line\\nbreak\""), Arguments.of("\"caf\\u00e9\"", "\"caf\u00e9\""),
            Arguments.of("[1, {\"a\": \"b\"}]", "[1,{\"a\":\"b\"}]"),
            Arguments.of(" {\"key\":\"value\"} ", "{\"key\":\"value\"}"),
            Arguments.of("{\"a\":{\"b\":[1,[2,{}]]},\"c\":null}", "{\"a\":{\"b\":[1,[2,{}]]},\"c\":null}"));
    }

    @ParameterizedTest
    @ValueSource(
        strings = {
            "",
            "   ",
            "{\"key\":\"value\"},\"group\":\"other\"",
            "1,\"type\":\"joinGroup\"",
            "{\"key\":\"value\"}}",
            "{\"key\":",
            "1 2",
            "'text'",
            "{\"key\":1} // comment",
            "NaN" })
    public void testInvalidJsonDataThrows(String json) {
        SendToGroupMessage groupMessage = new SendToGroupMessage().setAckId(5L)
            .setGroup("group")
            .setDataType(WebPubSubDataFormat.JSON.toString())
            .setData(BinaryData.fromString(json));
        SendEventMessage eventMessage = new SendEventMessage().setAckId(6L)
            .setEvent("event")
            .setDataType(WebPubSubDataFormat.JSON.toString())
            .setData(BinaryData.fromString(json));

        assertThrows(IllegalArgumentException.class, () -> encoder.encode(groupMessage));
        assertThrows(IllegalArgumentException.class, () -> encoder.encode(eventMessage));
    }
}
