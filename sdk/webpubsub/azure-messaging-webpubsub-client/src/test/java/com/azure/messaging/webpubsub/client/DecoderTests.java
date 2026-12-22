// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.messaging.webpubsub.client;

import com.azure.messaging.webpubsub.client.implementation.MessageDecoder;
import com.azure.messaging.webpubsub.client.implementation.models.AckMessage;
import com.azure.messaging.webpubsub.client.implementation.models.ConnectedMessage;
import com.azure.messaging.webpubsub.client.implementation.models.DisconnectedMessage;
import com.azure.messaging.webpubsub.client.implementation.models.GroupDataMessage;
import com.azure.messaging.webpubsub.client.implementation.models.ServerDataMessage;
import com.azure.messaging.webpubsub.client.models.WebPubSubDataFormat;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.charset.StandardCharsets;

public class DecoderTests {

    private final MessageDecoder decoder = new MessageDecoder();

    @Test
    public void testConnected() {
        ConnectedMessage message = (ConnectedMessage) decoder.decode(
            "{\n" + "    \"type\": \"system\",\n" + "    \"event\": \"connected\",\n" + "    \"userId\": \"user1\",\n"
                + "    \"connectionId\": \"abcdefghijklmnop\",\n" + "    \"reconnectionToken\": \"<token>\"\n" + "}");

        Assertions.assertEquals("user1", message.getUserId());
        Assertions.assertEquals("abcdefghijklmnop", message.getConnectionId());
        Assertions.assertEquals("<token>", message.getReconnectionToken());

        message = (ConnectedMessage) decoder.decode("{\n" + "    \"type\": \"system\",\n"
            + "    \"event\": \"connected\",\n" + "    \"connectionId\": \"abcdefghijklmnop\"\n" + "}");

        Assertions.assertEquals("abcdefghijklmnop", message.getConnectionId());
    }

    @Test
    public void testDisconnected() {
        DisconnectedMessage message = (DisconnectedMessage) decoder.decode("{\n" + "    \"type\": \"system\",\n"
            + "    \"event\": \"disconnected\",\n" + "    \"message\": \"reason\"\n" + "}");

        Assertions.assertEquals("reason", message.getReason());
    }

    @Test
    public void testAck() {
        AckMessage message = (AckMessage) decoder
            .decode("{\n" + "    \"type\": \"ack\",\n" + "    \"ackId\": 1,\n" + "    \"success\": false,\n"
                + "    \"error\": {\n" + "        \"name\": \"Forbidden|InternalServerError|Duplicate\",\n"
                + "        \"message\": \"<error_detail>\"\n" + "    }\n" + "}");

        Assertions.assertEquals(1, message.getAckId());
        Assertions.assertFalse(message.isSuccess());
        Assertions.assertEquals("Forbidden|InternalServerError|Duplicate", message.getError().getName());
        Assertions.assertEquals("<error_detail>", message.getError().getMessage());

        message = (AckMessage) decoder
            .decode("{\n" + "    \"type\": \"ack\",\n" + "    \"ackId\": 2,\n" + "    \"success\": true\n" + "}");

        Assertions.assertEquals(2, message.getAckId());
        Assertions.assertTrue(message.isSuccess());
    }

    @Test
    public void testGroupMessage() {
        GroupDataMessage message
            = (GroupDataMessage) decoder.decode("{\n" + "    \"sequenceId\": 1,\n" + "    \"type\": \"message\",\n"
                + "    \"from\": \"group\",\n" + "    \"group\": \"<group_name>\",\n" + "    \"dataType\": \"json\",\n"
                + "    \"data\" : {\"key\":\"value\"},\n" + "    \"fromUserId\": \"abc\"\n" + "}");

        Assertions.assertEquals(1, message.getSequenceId());
        Assertions.assertEquals("<group_name>", message.getGroup());
        Assertions.assertEquals(WebPubSubDataFormat.JSON, message.getDataType());
        Assertions.assertEquals("{\"key\":\"value\"}", message.getData().toString());
        Assertions.assertEquals("abc", message.getFromUserId());

        message = (GroupDataMessage) decoder.decode("{\n" + "    \"sequenceId\": 2,\n" + "    \"type\": \"message\",\n"
            + "    \"from\": \"group\",\n" + "    \"group\": \"<group_name>\",\n" + "    \"dataType\": \"text\",\n"
            + "    \"data\" : \"text\",\n" + "    \"fromUserId\": \"abc\"\n" + "}");

        Assertions.assertEquals(2, message.getSequenceId());
        Assertions.assertEquals("<group_name>", message.getGroup());
        Assertions.assertEquals(WebPubSubDataFormat.TEXT, message.getDataType());
        Assertions.assertEquals("text", message.getData().toString());
        Assertions.assertEquals("abc", message.getFromUserId());

        message = (GroupDataMessage) decoder.decode("{\n" + "    \"sequenceId\": 3,\n" + "    \"type\": \"message\",\n"
            + "    \"from\": \"group\",\n" + "    \"group\": \"<group_name>\",\n" + "    \"dataType\": \"binary\",\n"
            + "    \"data\" : \"ZGF0YQ==\",\n" + "    \"fromUserId\": \"abc\"\n" + "}");

        Assertions.assertEquals(3, message.getSequenceId());
        Assertions.assertEquals("<group_name>", message.getGroup());
        Assertions.assertEquals(WebPubSubDataFormat.BINARY, message.getDataType());
        Assertions.assertEquals("data", new String(message.getData().toBytes(), StandardCharsets.UTF_8));
        Assertions.assertEquals("abc", message.getFromUserId());

        message = (GroupDataMessage) decoder.decode(
            "{\n" + "    \"type\": \"message\",\n" + "    \"from\": \"group\",\n" + "    \"group\": \"<group_name>\",\n"
                + "    \"dataType\": \"text\",\n" + "    \"data\" : \"text\"\n" + "}");

        Assertions.assertEquals("<group_name>", message.getGroup());
        Assertions.assertEquals(WebPubSubDataFormat.TEXT, message.getDataType());
        Assertions.assertEquals("text", message.getData().toString());
    }

    @Test
    public void testServerMessage() {
        ServerDataMessage message = (ServerDataMessage) decoder.decode("{\n" + "    \"type\": \"message\",\n"
            + "    \"from\": \"server\",\n" + "    \"dataType\": \"text\",\n" + "    \"data\" : \"text\"\n" + "}");

        Assertions.assertEquals(WebPubSubDataFormat.TEXT, message.getDataType());
        Assertions.assertEquals("text", message.getData().toString());
    }

    @Test
    public void testGroupMessageWithJsonScalarData() {
        GroupDataMessage message = (GroupDataMessage) decoder.decode(groupJsonMessage("\"hello\""));
        Assertions.assertEquals(WebPubSubDataFormat.JSON, message.getDataType());
        Assertions.assertEquals("\"hello\"", message.getData().toString());
        Assertions.assertEquals("hello", message.getData().toObject(String.class));
        Assertions.assertEquals("<group_name>", message.getGroup());
        Assertions.assertEquals(1L, message.getSequenceId());

        // A JSON string that looks like another JSON type must remain a string.
        message = (GroupDataMessage) decoder.decode(groupJsonMessage("\"123\""));
        Assertions.assertEquals("\"123\"", message.getData().toString());
        message = (GroupDataMessage) decoder.decode(groupJsonMessage("\"{\\\"key\\\":1}\""));
        Assertions.assertEquals("{\"key\":1}", message.getData().toObject(String.class));
        message = (GroupDataMessage) decoder.decode(groupJsonMessage("\"\""));
        Assertions.assertEquals("\"\"", message.getData().toString());

        message = (GroupDataMessage) decoder.decode(groupJsonMessage("123"));
        Assertions.assertEquals("123", message.getData().toString());
        message = (GroupDataMessage) decoder.decode(groupJsonMessage("true"));
        Assertions.assertEquals("true", message.getData().toString());
        message = (GroupDataMessage) decoder.decode(groupJsonMessage("[1,\"a\"]"));
        Assertions.assertEquals("[1,\"a\"]", message.getData().toString());
        message = (GroupDataMessage) decoder.decode(groupJsonMessage("null"));
        Assertions.assertNull(message.getData());
    }

    @Test
    public void testServerMessageWithJsonStringData() {
        ServerDataMessage message = (ServerDataMessage) decoder.decode("{\"type\":\"message\",\"from\":\"server\","
            + "\"dataType\":\"json\",\"data\":\"hello\",\"sequenceId\":5}");

        Assertions.assertEquals(WebPubSubDataFormat.JSON, message.getDataType());
        Assertions.assertEquals("\"hello\"", message.getData().toString());
        Assertions.assertEquals(5L, message.getSequenceId());
    }

    @ParameterizedTest
    @ValueSource(
        strings = {
            "\"hello\"",
            "\"{\\\"type\\\":\\\"message\\\"}\"",
            "123",
            "1.5",
            "true",
            "null",
            "[]",
            "[{\"type\":\"message\",\"from\":\"group\",\"group\":\"g\",\"dataType\":\"text\",\"data\":\"x\"}]",
            "{}",
            "{\"type\":\"unknown\"}",
            "not json",
            "",
            "{\"type\":\"message\"" })
    public void testUnexpectedTopLevelPayloadIsIgnored(String payload) {
        Assertions.assertNull(Assertions.assertDoesNotThrow(() -> decoder.decode(payload)));
    }

    @ParameterizedTest
    @ValueSource(
        strings = {
            // Discriminator with unexpected types
            "{\"type\":{\"nested\":\"message\"},\"from\":\"group\",\"group\":\"g\",\"dataType\":\"text\",\"data\":\"x\"}",
            "{\"type\":[\"message\"],\"from\":\"group\",\"group\":\"g\",\"dataType\":\"text\",\"data\":\"x\"}",
            "{\"type\":\"message\",\"from\":{},\"group\":\"g\",\"dataType\":\"text\",\"data\":\"x\"}",
            // Group message with unexpected field types
            "{\"type\":\"message\",\"from\":\"group\",\"group\":\"g\",\"dataType\":\"text\",\"data\":\"x\","
                + "\"sequenceId\":\"abc\"}",
            "{\"type\":\"message\",\"from\":\"group\",\"group\":\"g\",\"dataType\":\"text\",\"data\":\"x\","
                + "\"sequenceId\":{}}",
            "{\"type\":\"message\",\"from\":\"group\",\"group\":\"g\",\"dataType\":\"binary\",\"data\":\"%%%\"}",
            "{\"type\":\"message\",\"from\":\"group\",\"group\":\"g\",\"dataType\":\"binary\",\"data\":{\"a\":1}}",
            // Server message with unexpected field types
            "{\"type\":\"message\",\"from\":\"server\",\"dataType\":\"protobuf\",\"data\":\"%%%\"}",
            "{\"type\":\"message\",\"from\":\"server\",\"dataType\":\"text\",\"data\":\"x\",\"sequenceId\":true}",
            // System messages with unexpected field types
            "{\"type\":\"system\",\"event\":\"connected\",\"connectionId\":{\"connectionId\":\"c\"}}",
            "{\"type\":\"system\",\"event\":\"connected\",\"connectionId\":\"c\",\"userId\":[\"u\"]}",
            // Ack messages with unexpected field types
            "{\"type\":\"ack\",\"ackId\":\"1\",\"success\":true}",
            "{\"type\":\"ack\",\"ackId\":1,\"success\":\"true\"}",
            "{\"type\":\"ack\",\"ackId\":1,\"success\":false,\"error\":\"Forbidden\"}",
            // Sequence ack with unexpected field type
            "{\"type\":\"sequenceAck\",\"sequenceId\":\"1\"}" })
    public void testMessageWithUnexpectedFieldTypesIsIgnored(String payload) {
        Assertions.assertNull(Assertions.assertDoesNotThrow(() -> decoder.decode(payload)));
    }

    @Test
    public void testNestedFieldsDoNotOverrideOuterFields() {
        // A nested object in a string field must not be read as fields of the enclosing message.
        Assertions.assertNull(decoder.decode("{\"type\":\"system\",\"event\":\"connected\",\"connectionId\":\"c\","
            + "\"userId\":{\"connectionId\":\"other\"},\"reconnectionToken\":\"t\"}"));

        // Unknown fields with nested values are still skipped as before.
        ConnectedMessage message = (ConnectedMessage) decoder.decode("{\"type\":\"system\",\"event\":\"connected\","
            + "\"extra\":{\"connectionId\":\"other\"},\"connectionId\":\"c\",\"userId\":\"u\"}");
        Assertions.assertEquals("c", message.getConnectionId());
        Assertions.assertEquals("u", message.getUserId());
    }

    private static String groupJsonMessage(String data) {
        return "{\"sequenceId\":1,\"type\":\"message\",\"from\":\"group\",\"group\":\"<group_name>\","
            + "\"dataType\":\"json\",\"data\":" + data + ",\"fromUserId\":\"abc\"}";
    }
}
