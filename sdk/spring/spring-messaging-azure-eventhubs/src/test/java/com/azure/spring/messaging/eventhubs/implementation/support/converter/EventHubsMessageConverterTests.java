// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.spring.messaging.eventhubs.implementation.support.converter;

import com.azure.messaging.eventhubs.EventData;
import com.azure.spring.messaging.AzureHeaders;
import com.azure.spring.messaging.eventhubs.support.EventHubsHeaders;
import com.azure.spring.messaging.converter.AzureMessageConverter;
import com.azure.spring.messaging.converter.UnaryAzureMessageConverterTests;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageHeaders;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.messaging.support.NativeMessageHeaderAccessor.NATIVE_HEADERS;

public class EventHubsMessageConverterTests extends UnaryAzureMessageConverterTests<EventData> {

    private static final String EVENT_DATA = "event-hub-test-string";

    private static final String PARTITION_KEY = "abc";
    private static final Instant ENQUEUED_TIME = Instant.now().minus(1, ChronoUnit.DAYS);
    private static final Long OFFSET = 1234567890L;
    private static final Long SEQUENCE_NUMBER = 123456L;

    @Override
    public AzureMessageConverter<EventData, EventData> getConverter() {
        return new EventHubsMessageConverter();
    }

    @Override
    protected Class<EventData> getTargetClass() {
        return EventData.class;
    }

    @Override
    protected void assertMessageHeadersEqual(EventData azureMessage, Message<?> message) {
        assertEquals(azureMessage.getProperties().get(headerProperties), message.getHeaders().get(headerProperties));
    }

    @Test
    public void testNonUtf8DecodingPayload() {
        String utf16Payload = new String(payload.getBytes(), StandardCharsets.UTF_16);
        Message<String> message = MessageBuilder.withPayload(utf16Payload).build();
        EventData azureMessage = getConverter().fromMessage(message, getTargetClass());
        assertEquals(utf16Payload, azureMessage.getBodyAsString());
        assertNotEquals(payload, azureMessage.getBodyAsString());
    }

    @Test
    public void testConvertCustomHeadersToEventData() {
        Map<String, Object> headerMap = new HashMap<>();
        headerMap.put("fake-header", "fake-value");
        headerMap.put(EventHubsMessageConverter.TARGET_PROTOCOL, "kafka");
        MessageHeaders headers = new MessageHeaders(headerMap);

        EventData eventData = new EventData(EVENT_DATA);

        EventHubsMessageConverter converter = new EventHubsMessageConverter();
        converter.setCustomHeaders(headers, eventData);

        assertEquals(eventData.getProperties().get("fake-header"), "fake-value");
        assertEquals(eventData.getProperties().get(EventHubsMessageConverter.TARGET_PROTOCOL), "amqp");
        assertEquals(eventData.getBodyAsString(), EVENT_DATA);
    }

    @Test
    public void testCustomHeadersFromEventData() {
        EventData eventData = new EventData(EVENT_DATA);
        eventData.getProperties().put("fake-header", "fake-value");

        EventHubsMessageConverter converter = new EventHubsMessageConverter();
        Map<String, Object> headerHeadersMap = converter.buildCustomHeaders(eventData);
        assertEquals(headerHeadersMap.get("fake-header"), "fake-value");
        assertEquals(eventData.getBodyAsString(), EVENT_DATA);
    }

    @Test
    @SuppressWarnings("deprecation")
    void nonNullSystemPropertiesTakePrecedenceOverApplicationProperties() {
        EventData eventData = mock(EventData.class);
        Map<String, Object> systemProperties = new HashMap<>();
        systemProperties.put("shared", "system-value");
        systemProperties.put("system-only", "kept");
        systemProperties.put("empty-system-value", null);
        when(eventData.getSystemProperties()).thenReturn(systemProperties);
        when(eventData.getProperties()).thenReturn(Map.of(
            "shared", "application-value", "application-only", "kept", "empty-system-value", "application-value"));
        when(eventData.getBody()).thenReturn(EVENT_DATA.getBytes(StandardCharsets.UTF_8));
        Object localHeader = new Object();

        MessageHeaders headers = getConverter()
            .toMessage(eventData, Map.of(AzureHeaders.CHECKPOINTER, localHeader), String.class)
            .getHeaders();

        assertEquals("system-value", headers.get("shared"));
        assertEquals("kept", headers.get("system-only"));
        assertEquals("kept", headers.get("application-only"));
        assertEquals("application-value", headers.get("empty-system-value"));
        assertSame(localHeader, headers.get(AzureHeaders.CHECKPOINTER));
    }

    @Test
    void applicationPropertiesCannotSetSharedOrEventHubsControlHeaders() {
        String otherServiceHeader = "azure_service_bus_enqueued_time";
        EventData eventData = new EventData(EVENT_DATA);
        eventData.getProperties().put(AzureHeaders.NAME, "local-destination");
        eventData.getProperties().put(AzureHeaders.PARTITION_KEY, "application-partition");
        eventData.getProperties().put(EventHubsHeaders.LAST_ENQUEUED_EVENT_PROPERTIES, "application-property");
        eventData.getProperties().put(otherServiceHeader, "application-time");
        eventData.getProperties().put("azure_eventhubs_customer_segment", "retail");

        MessageHeaders headers = getConverter().toMessage(eventData, String.class).getHeaders();

        assertFalse(headers.containsKey(AzureHeaders.NAME));
        assertFalse(headers.containsKey(EventHubsHeaders.LAST_ENQUEUED_EVENT_PROPERTIES));
        assertEquals("application-time", headers.get(otherServiceHeader));
        assertEquals(eventData.getPartitionKey(), headers.get(AzureHeaders.PARTITION_KEY));
        assertEquals("retail", headers.get("azure_eventhubs_customer_segment"));
    }

    @Test
    void outgoingEventDataDoesNotCarryLocalDestinationHeader() {
        Message<String> message = MessageBuilder.withPayload(EVENT_DATA)
            .setHeader(AzureHeaders.NAME, "local-destination")
            .setHeader("custom", "kept")
            .build();
        EventData eventData = getConverter().fromMessage(message, EventData.class);
        assertFalse(eventData.getProperties().containsKey(AzureHeaders.NAME));
        assertEquals("kept", eventData.getProperties().get("custom"));

        eventData.getProperties().put(AzureHeaders.NAME, "local-destination");
        EventData converted = getConverter().fromMessage(MessageBuilder.withPayload(eventData).build(), EventData.class);
        assertFalse(converted.getProperties().containsKey(AzureHeaders.NAME));
        assertEquals("kept", converted.getProperties().get("custom"));
    }

    @Test
    public void testNativeHeadersFromEventData() {
        EventData eventData = new EventData(EVENT_DATA);
        String nativeHeadersString = "{\"spanId\":[\"spanId-1\", \"spanId-2\"],\"spanTraceId\":[\"spanTraceId-1\", \"spanTraceId-2\"]}";
        eventData.getProperties().put(NATIVE_HEADERS, nativeHeadersString);

        EventHubsMessageConverter converter = new EventHubsMessageConverter();
        Map<String, Object> headerHeadersMap = converter.buildCustomHeaders(eventData);
        assertEquals(headerHeadersMap.get(NATIVE_HEADERS).getClass(), String.class);
    }

    @Test
    public void testIgnoredHeadersScreenedOut() {
        Map<String, Object> headerMap = new HashMap<>();
        headerMap.put(EventHubsHeaders.PARTITION_KEY, PARTITION_KEY);
        headerMap.put(EventHubsHeaders.BATCH_CONVERTED_PARTITION_KEY, PARTITION_KEY);
        headerMap.put(EventHubsHeaders.ENQUEUED_TIME, ENQUEUED_TIME);
        headerMap.put(EventHubsHeaders.BATCH_CONVERTED_ENQUEUED_TIME, ENQUEUED_TIME);
        headerMap.put(EventHubsHeaders.OFFSET, OFFSET);
        headerMap.put(EventHubsHeaders.BATCH_CONVERTED_OFFSET, OFFSET);
        headerMap.put(EventHubsHeaders.SEQUENCE_NUMBER, SEQUENCE_NUMBER);
        headerMap.put(EventHubsHeaders.BATCH_CONVERTED_SEQUENCE_NUMBER, SEQUENCE_NUMBER);
        headerMap.put(EventHubsHeaders.BATCH_CONVERTED_SYSTEM_PROPERTIES, "test");
        headerMap.put(EventHubsHeaders.BATCH_CONVERTED_APPLICATION_PROPERTIES, "test");
        MessageHeaders headers = new MessageHeaders(headerMap);

        EventData eventData = new EventData(EVENT_DATA);

        EventHubsMessageConverter converter = new EventHubsMessageConverter();
        converter.setCustomHeaders(headers, eventData);

        assertFalse(eventData.getProperties().containsKey(EventHubsHeaders.PARTITION_KEY));
        assertFalse(eventData.getProperties().containsKey(EventHubsHeaders.BATCH_CONVERTED_PARTITION_KEY));
        assertFalse(eventData.getProperties().containsKey(EventHubsHeaders.ENQUEUED_TIME));
        assertFalse(eventData.getProperties().containsKey(EventHubsHeaders.BATCH_CONVERTED_ENQUEUED_TIME));
        assertFalse(eventData.getProperties().containsKey(EventHubsHeaders.OFFSET));
        assertFalse(eventData.getProperties().containsKey(EventHubsHeaders.BATCH_CONVERTED_OFFSET));
        assertFalse(eventData.getProperties().containsKey(EventHubsHeaders.SEQUENCE_NUMBER));
        assertFalse(eventData.getProperties().containsKey(EventHubsHeaders.BATCH_CONVERTED_SEQUENCE_NUMBER));
        assertFalse(eventData.getProperties().containsKey(EventHubsHeaders.BATCH_CONVERTED_SYSTEM_PROPERTIES));
        assertFalse(eventData.getProperties().containsKey(EventHubsHeaders.BATCH_CONVERTED_APPLICATION_PROPERTIES));
    }

    @Test
    public void testSystemPropertiesConvertedFromEventData() {
        EventData eventData = new EventData(EVENT_DATA);

        EventHubsMessageConverter converter = new EventHubsMessageConverter();
        Map<String, Object> headerHeadersMap = converter.buildCustomHeaders(eventData);

        assertTrue(headerHeadersMap.containsKey(EventHubsHeaders.ENQUEUED_TIME));
        assertTrue(headerHeadersMap.containsKey(EventHubsHeaders.OFFSET));
        assertTrue(headerHeadersMap.containsKey(EventHubsHeaders.SEQUENCE_NUMBER));
        assertTrue(headerHeadersMap.containsKey(EventHubsHeaders.PARTITION_KEY));
    }
}
