// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.spring.messaging.implementation.converter;

import com.azure.spring.messaging.AzureHeaders;
import com.azure.spring.messaging.converter.AzureMessageConverter;
import com.azure.spring.messaging.converter.ConversionException;
import org.springframework.lang.NonNull;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageHeaders;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.util.Assert;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Abstract class handles common conversion logic between &lt;T&gt; and {@link Message}
 *
 */
@SuppressWarnings("deprecation")
public abstract class AbstractJacksonAzureMessageConverter<I, O> implements AzureMessageConverter<I, O> {

    // Keep service-specific names aligned with EventHubsHeaders and ServiceBusMessageHeaders.
    private static final Set<String> AZURE_CONTROL_HEADERS = Set.of(
        AzureHeaders.NAME,
        AzureHeaders.PARTITION_ID,
        AzureHeaders.RAW_PARTITION_ID,
        AzureHeaders.PARTITION_KEY,
        AzureHeaders.BATCH_CONVERTED_PARTITION_KEY,
        AzureHeaders.CHECKPOINTER,
        AzureHeaders.MESSAGE_SESSION,
        "azure_eventhubs_enqueued_time",
        "azure_eventhubs_batch_converted_enqueued_time",
        "azure_eventhubs_offset",
        "azure_eventhubs_batch_converted_offset",
        "azure_eventhubs_sequence_number",
        "azure_eventhubs_batch_converted_sequence_number",
        "azure_eventhubs_last_enqueued_event_properties",
        "azure_eventhubs_batch_converted_system_properties",
        "azure_eventhubs_batch_converted_application_properties",
        "azure_service_bus_correlation_id",
        "azure_service_bus_message_id",
        "azure_service_bus_partition_key",
        "azure_service_bus_to",
        "azure_service_bus_time_to_live",
        "azure_service_bus_scheduled_enqueue_time",
        "azure_service_bus_reply_to_session_id",
        "azure_service_bus_session_id",
        "azure_service_bus_received_message_context",
        "azure_service_bus_dead_letter_error_description",
        "azure_service_bus_dead_letter_reason",
        "azure_service_bus_dead_letter_source",
        "azure_service_bus_delivery_count",
        "azure_service_bus_enqueued_sequence_number",
        "azure_service_bus_enqueued_time",
        "azure_service_bus_expires_at",
        "azure_service_bus_lock_token",
        "azure_service_bus_locked_until",
        "azure_service_bus_sequence_number",
        "azure_service_bus_state",
        "azure_service_bus_subject");

    /**
     * Get the object mapper.
     * @return the object mapper.
     */
    protected abstract ObjectMapper getObjectMapper();

    /**
     * Convert payload object to byte array.
     * @param object The payload object.
     * @return The byte array.
     * @throws ConversionException When fail to convert the object to bytes.
     */
    protected byte[] toPayload(Object object) {
        try {
            return getObjectMapper().writeValueAsBytes(object);
        } catch (JacksonException e) {
            throw new ConversionException("Failed to write JSON: " + object, e);
        }
    }

    /**
     * Convert payload from byte array to object.
     *
     * @param payload The payload byte array.
     * @param payloadType The target type of payload.
     * @param <U> The type class.
     * @return The converted object.
     * @throws ConversionException When fail to convert to object from byte array.
     */
    protected <U> U fromPayload(Object payload, Class<U> payloadType) {
        try {
            return getObjectMapper().readerFor(payloadType).readValue((byte[]) payload);
        } catch (JacksonException e) {
            throw new ConversionException("Failed to read JSON: " + Arrays.toString((byte[]) payload), e);
        }
    }

    @Override
    public O fromMessage(@NonNull Message<?> message, @NonNull Class<O> targetClass) {
        O azureMessage = internalFromMessage(message, targetClass);

        setCustomHeaders(message.getHeaders(), azureMessage);

        return azureMessage;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <U> Message<U> toMessage(@NonNull I azureMessage,
                                    Map<String, Object> headers,
                                    @NonNull Class<U> targetPayloadClass) {
        Map<String, Object> mergedHeaders = new HashMap<>();
        mergedHeaders.putAll(buildCustomHeaders(azureMessage));
        mergedHeaders.putAll(headers);
        return (Message<U>) internalToMessage(azureMessage, mergedHeaders, targetPayloadClass);
    }

    /**
     * Get the payload of the received Azure message.
     * @param azureMessage the received Azure message.
     * @return message payload.
     */
    protected abstract Object getPayload(I azureMessage);

    /**
     * Build an Azure message from the Spring {@link Message}'s payload, when the payload is a String.
     * @param payload the String payload.
     * @return the Azure message.
     */
    protected abstract O fromString(String payload);

    /**
     * Build an Azure message from the Spring {@link Message}'s payload, when the payload is a byte array.
     * @param payload the byte array payload.
     * @return the Azure message.
     */
    protected abstract O fromByte(byte[] payload);

    /**
     * Set the custom headers for messages to be sent to different brokers.
     * @param headers the custom headers.
     * @param azureMessage the message to be sent.
     */
    protected void setCustomHeaders(MessageHeaders headers, O azureMessage) {
    }

    /**
     * Build custom headers from messages received from brokers.
     * @param azureMessage the received Azure message.
     * @return the headers.
     */
    protected Map<String, Object> buildCustomHeaders(I azureMessage) {
        return emptyHeaders();
    }

    /**
     * Determines whether an application property has the exact name of a reserved Azure message header.
     *
     * @param name the application property name.
     * @return whether the property is reserved.
     */
    protected static boolean isAzureControlHeader(String name) {
        return AZURE_CONTROL_HEADERS.contains(name);
    }


    private  Map<String, Object> emptyHeaders() {
        return new HashMap<>();
    }

    private O internalFromMessage(Message<?> message, Class<O> targetClass) {
        Object payload = message.getPayload();

        if (targetClass.isInstance(payload)) {
            return targetClass.cast(payload);
        }

        if (payload instanceof String) {
            return fromString((String) payload);
        }

        if (payload instanceof byte[]) {
            return fromByte((byte[]) payload);
        }

        return fromByte(toPayload(payload));
    }

    /**
     * Convert the message received from Azure service to Spring {@link Message} according to the target payload class.
     * @param azureMessage the message received from Azure service
     * @param headers the headers built from the received Azure message.
     * @param targetPayloadClass the target payload class.
     * @param <U> the target payload class.
     * @return the converted Spring message.
     */
    protected  <U> Message<?> internalToMessage(I azureMessage, Map<String, Object> headers, Class<U> targetPayloadClass) {
        Object payload = getPayload(azureMessage);
        Assert.isTrue(payload != null, "payload must not be null");
        if (targetPayloadClass.isInstance(azureMessage)) {
            return MessageBuilder.withPayload(azureMessage).copyHeaders(headers).build();
        }

        if (targetPayloadClass == String.class) {
            return MessageBuilder.withPayload(new String((byte[]) payload, StandardCharsets.UTF_8)).copyHeaders(headers).build();
        }

        if (targetPayloadClass == byte[].class) {
            return MessageBuilder.withPayload(payload).copyHeaders(headers).build();
        }

        return MessageBuilder.withPayload(fromPayload(payload, targetPayloadClass)).copyHeaders(headers).build();
    }
}
