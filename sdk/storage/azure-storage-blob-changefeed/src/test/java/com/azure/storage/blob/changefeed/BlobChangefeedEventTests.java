// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.blob.changefeed;

import com.azure.json.JsonProviders;
import com.azure.json.JsonReader;
import com.azure.storage.blob.changefeed.implementation.models.InternalBlobChangefeedEvent;
import com.azure.storage.blob.changefeed.models.BlobChangefeedEvent;
import com.azure.storage.blob.changefeed.models.BlobChangefeedEventData;
import com.azure.storage.blob.changefeed.models.BlobChangefeedEventPreviousInfo;
import com.azure.storage.blob.changefeed.models.BlobChangefeedEventType;
import com.azure.storage.blob.changefeed.models.BlobChangefeedOperationName;
import com.azure.storage.blob.changefeed.models.BlobChangefeedOperationResult;
import com.azure.storage.blob.changefeed.models.BlobChangefeedPropertyChange;
import com.azure.storage.blob.changefeed.models.BlobChangefeedTagsChange;
import com.azure.storage.blob.models.AccessTier;
import com.azure.storage.blob.models.BlobType;
import com.azure.storage.internal.avro.implementation.AvroConstants;
import com.azure.storage.internal.avro.implementation.schema.primitive.AvroNullSchema;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.time.OffsetDateTime;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests deserialization of change feed events for each change feed event schema version.
 */
public class BlobChangefeedEventTests {
    private static final String TOPIC = "/subscriptions/dd40261b-437d-43d0-86cf-ef222b78fd15/resourceGroups/haambaga"
        + "/providers/Microsoft.Storage/storageAccounts/HAAMBAGA-DEV";

    @Test
    public void schemaV1() {
        BlobChangefeedEvent event = readEvent("EventSchemaV1.json");

        assertEquals(1L, event.getSchemaVersion());
        assertEquals(TOPIC, event.getTopic());
        assertEquals(
            "/blobServices/default/containers/apitestcontainerver/blobs/20220217_125928329_Blob_oaG6iu7ImEB1cX8M",
            event.getSubject());
        assertEquals(BlobChangefeedEventType.BLOB_CREATED, event.getEventType());
        assertEquals(OffsetDateTime.parse("2022-02-17T12:59:41.4003102Z"), event.getEventTime());
        assertEquals("322343e3-8020-0000-00fe-233467066726", event.getId());

        BlobChangefeedEventData data = event.getData();
        assertEquals("PutBlob", data.getApi());
        assertEquals(BlobChangefeedOperationName.PUT_BLOB, data.getOperationName());
        assertEquals("f0270546-168e-4398-8fa8-107a1ac214d2", data.getClientRequestId());
        assertEquals("322343e3-8020-0000-00fe-233467000000", data.getRequestId());
        assertEquals("0x8D9F2155CBF7928", data.getETag());
        assertEquals("application/octet-stream", data.getContentType());
        assertEquals(128L, data.getContentLength());
        assertEquals(BlobType.BLOCK_BLOB, data.getBlobType());
        assertEquals("https://www.myurl.com", data.getBlobUrl());
        assertEquals("00000000000000010000000000000002000000000000001d", data.getSequencer());

        assertNull(data.getBlobVersion());
        assertNull(data.getContainerVersion());
        assertNull(data.getRestoredContainerVersion());
        assertNull(data.getBlobAccessTier());
        assertNull(data.getContentOffset());
        assertNull(data.getCreationTime());
        assertNull(data.getLastAccessTime());
        assertNull(data.getPreviousInfo());
        assertNull(data.getSnapshot());
        assertNull(data.getUpdatedBlobProperties());
        assertNull(data.getLongRunningOperationInfo());
        assertNull(data.getUpdatedBlobTags());
    }

    @Test
    public void schemaV3() {
        BlobChangefeedEvent event = readEvent("EventSchemaV3.json");

        assertEquals(3L, event.getSchemaVersion());
        assertEquals("eefe8fc8-8020-0000-00fe-23346706daaa", event.getId());

        BlobChangefeedEventData data = event.getData();
        assertPreviousInfo(data.getPreviousInfo(), "2022-02-17T13:08:42.4825913Z");
        assertEquals("2022-02-17T16:09:16.7261278Z", data.getSnapshot());
        assertUpdatedBlobProperties(data.getUpdatedBlobProperties());

        assertNull(data.getBlobVersion());
        assertNull(data.getContainerVersion());
        assertNull(data.getBlobAccessTier());
        assertNull(data.getLongRunningOperationInfo());
        assertNull(data.getUpdatedBlobTags());
    }

    @Test
    public void schemaV4() {
        BlobChangefeedEvent event = readEvent("EventSchemaV4.json");

        assertEquals(4L, event.getSchemaVersion());

        BlobChangefeedEventData data = event.getData();
        assertEquals("2022-02-17T16:11:52.5901564Z", data.getBlobVersion());
        assertEquals("0000000000000001", data.getContainerVersion());
        assertEquals(AccessTier.ARCHIVE, data.getBlobAccessTier());
        assertPreviousInfo(data.getPreviousInfo(), "2022-02-17T13:08:42.4825913Z");
        assertUpdatedBlobProperties(data.getUpdatedBlobProperties());
        assertLongRunningOperationInfo(data.getLongRunningOperationInfo());

        assertNull(data.getUpdatedBlobTags());
    }

    @Test
    public void schemaV5() {
        BlobChangefeedEvent event = readEvent("EventSchemaV5.json");

        assertEquals(5L, event.getSchemaVersion());

        BlobChangefeedEventData data = event.getData();
        assertPreviousInfo(data.getPreviousInfo(), "2022-02-17T13:12:11.5726507Z");
        assertLongRunningOperationInfo(data.getLongRunningOperationInfo());
        assertUpdatedBlobTags(data.getUpdatedBlobTags());

        assertNull(data.getContentOffset());
        assertNull(data.getCreationTime());
    }

    @Test
    public void schemaV6() {
        BlobChangefeedEvent event = readEvent("EventSchemaV6.json");

        assertEquals(6L, event.getSchemaVersion());

        BlobChangefeedEventData data = event.getData();
        assertUpdatedBlobTags(data.getUpdatedBlobTags());
        assertEquals(256L, data.getContentOffset());
        assertEquals(OffsetDateTime.parse("2022-02-17T13:11:52.5901564Z"), data.getCreationTime());

        assertNull(data.getLastAccessTime());
    }

    @Test
    public void schemaV7() {
        BlobChangefeedEvent event = readEvent("EventSchemaV7.json");

        assertEquals(7L, event.getSchemaVersion());

        BlobChangefeedEventData data = event.getData();
        assertEquals(OffsetDateTime.parse("2022-02-17T13:11:52.5901564Z"), data.getCreationTime());
        assertEquals(OffsetDateTime.parse("2022-02-17T13:11:53.5901564Z"), data.getLastAccessTime());

        assertNull(data.getRestoredContainerVersion());
    }

    @Test
    public void schemaV8() {
        BlobChangefeedEvent event = readEvent("EventSchemaV8.json");

        assertEquals(8L, event.getSchemaVersion());
        assertEquals(TOPIC, event.getTopic());
        assertEquals(
            "/blobServices/default/containers/apitestcontainerver/blobs/20220217_131202494_Blob_oaG6iu7ImEB1cX8M",
            event.getSubject());
        assertEquals(BlobChangefeedEventType.BLOB_CREATED, event.getEventType());
        assertEquals(OffsetDateTime.parse("2022-02-17T13:12:11.5746587Z"), event.getEventTime());
        assertEquals("62616073-8020-0000-00ff-233467060cc0", event.getId());

        BlobChangefeedEventData data = event.getData();
        assertEquals(BlobChangefeedOperationName.PUT_BLOB, data.getOperationName());
        assertEquals("b3f9b39a-ae5a-45ac-afad-95ac9e9f2791", data.getClientRequestId());
        assertEquals("62616073-8020-0000-00ff-233467000000", data.getRequestId());
        assertEquals("0x8D9F2171BE32588", data.getETag());
        assertEquals("application/octet-stream", data.getContentType());
        assertEquals(128L, data.getContentLength());
        assertEquals(BlobType.BLOCK_BLOB, data.getBlobType());
        assertEquals("2022-02-17T16:11:52.5901564Z", data.getBlobVersion());
        assertEquals("0000000000000001", data.getContainerVersion());
        assertEquals(AccessTier.ARCHIVE, data.getBlobAccessTier());
        assertEquals("https://www.myurl.com", data.getBlobUrl());
        assertEquals("00000000000000010000000000000002000000000000001d", data.getSequencer());
        assertPreviousInfo(data.getPreviousInfo(), "2022-02-17T13:12:11.5726507Z");
        assertEquals("2022-02-17T16:09:16.7261278Z", data.getSnapshot());
        assertUpdatedBlobProperties(data.getUpdatedBlobProperties());
        assertLongRunningOperationInfo(data.getLongRunningOperationInfo());
        assertUpdatedBlobTags(data.getUpdatedBlobTags());
        assertEquals(256L, data.getContentOffset());
        assertEquals(OffsetDateTime.parse("2022-02-17T13:11:52.5901564Z"), data.getCreationTime());
        assertEquals(OffsetDateTime.parse("2022-02-17T13:11:53.5901564Z"), data.getLastAccessTime());

        // V8 adds restoredContainerVersion.
        assertEquals("0000000000000002", data.getRestoredContainerVersion());
    }

    @ParameterizedTest
    @ValueSource(ints = { 3, 4, 5, 6, 7, 8 })
    public void avroRecordMetadata(int schemaVersion) {
        Map<String, Object> record = readRecord("EventSchemaV" + schemaVersion + ".json");
        Map<?, ?> data = (Map<?, ?>) record.get("data");
        Map<?, ?> properties = (Map<?, ?>) data.get("blobPropertiesUpdated");

        assertEquals("BlobChangeEvent", record.get(AvroConstants.RECORD));
        assertEquals("BlobChangeEventData", data.get(AvroConstants.RECORD));
        assertEquals(6, properties.size());
        for (Object value : properties.values()) {
            Map<?, ?> change = (Map<?, ?>) value;
            assertEquals("values", change.get(AvroConstants.RECORD));
            assertEquals(3, change.size());
        }
        for (String field : new String[] {
            "previousInfo",
            "asyncOperationInfo",
            "blobTagsUpdated",
            "restorePointMarker",
            "storageDiagnostics" }) {
            Object value = data.get(field);
            if (value instanceof Map) {
                assertFalse(((Map<?, ?>) value).containsKey(AvroConstants.RECORD), field);
            }
        }
    }

    @ParameterizedTest
    @ValueSource(strings = { "ContainerCreated", "ContainerDeleted", "ContainerPropertiesUpdated" })
    public void containerEventTypes(String eventType) {
        Map<String, Object> record = readRecord("EventSchemaV8.json");
        record.put("eventType", eventType);

        assertEquals(BlobChangefeedEventType.fromString(eventType),
            InternalBlobChangefeedEvent.fromRecord(record).getEventType());
        assertTrue(BlobChangefeedEventType.values().contains(BlobChangefeedEventType.fromString(eventType)));
    }

    @Test
    public void restoreContainerEvent() {
        Map<String, Object> record = readRecord("EventSchemaV8.json");
        record.put("subject", "/blobServices/default/containers/restoredcontainer");
        record.put("eventType", "ContainerCreated");
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) record.get("data");
        data.put("api", "RestoreContainer");
        data.put("blobType", "UnspecifiedBlobType");
        data.put("containerVersion", "01DD8281632ACEF2");
        data.put("restoredContainerVersion", "01DD828149F23E3C");

        BlobChangefeedEvent event = InternalBlobChangefeedEvent.fromRecord(record);

        assertEquals(BlobChangefeedEventType.CONTAINER_CREATED, event.getEventType());
        assertEquals(BlobChangefeedOperationName.RESTORE_CONTAINER, event.getData().getOperationName());
        assertNull(event.getData().getBlobType());
        assertEquals("01DD8281632ACEF2", event.getData().getContainerVersion());
        assertEquals("01DD828149F23E3C", event.getData().getRestoredContainerVersion());
    }

    @Test
    public void unknownValuesAreExpandable() {
        Map<String, Object> record = readRecord("EventSchemaV8.json");
        record.put("eventType", "SomeFutureEventType");
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) record.get("data");
        data.put("api", "SomeFutureApi");
        data.put("blobTier", "SomeFutureTier");
        data.put("previousInfo", Collections.singletonMap("PreviousTier", "SomeFuturePreviousTier"));
        data.put("asyncOperationInfo", Collections.singletonMap("DestinationTier", "SomeFutureDestinationTier"));

        BlobChangefeedEvent event = InternalBlobChangefeedEvent.fromRecord(record);

        assertEquals("SomeFutureEventType", event.getEventType().toString());
        assertEquals("SomeFutureApi", event.getData().getOperationName().toString());
        assertEquals("SomeFutureTier", event.getData().getBlobAccessTier().toString());
        assertEquals("SomeFuturePreviousTier", event.getData().getPreviousInfo().getPreviousTier().toString());
        assertEquals("SomeFutureDestinationTier",
            event.getData().getLongRunningOperationInfo().getDestinationAccessTier().toString());
    }

    @Test
    public void falseAndMissingFlags() {
        Map<String, Object> record = readRecord("EventSchemaV8.json");
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) record.get("data");
        Map<String, Object> previousInfo = new LinkedHashMap<>();
        previousInfo.put("WasBlobSoftDeleted", "false");
        data.put("previousInfo", previousInfo);
        data.put("asyncOperationInfo", new LinkedHashMap<>());

        BlobChangefeedEventData eventData = InternalBlobChangefeedEvent.fromRecord(record).getData();

        assertFalse(eventData.getPreviousInfo().isBlobSoftDeleted());
        assertNull(eventData.getPreviousInfo().getPreviousTier());
        assertFalse(eventData.getLongRunningOperationInfo().isAsync());
        assertNull(eventData.getLongRunningOperationInfo().getDestinationAccessTier());
        assertNull(eventData.getLongRunningOperationInfo().getCopyId());
    }

    @ParameterizedTest
    @MethodSource("nullValues")
    public void nullableTimesAndAccessTiers(Object nullValue) {
        Map<String, Object> record = readRecord("EventSchemaV8.json");
        record.put("eventTime", nullValue);
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) record.get("data");
        data.put("createTime", nullValue);
        data.put("lastAccessTime", nullValue);
        data.put("blobTier", nullValue);
        data.put("previousInfo", Collections.singletonMap("PreviousTier", nullValue));
        data.put("asyncOperationInfo", Collections.singletonMap("DestinationTier", nullValue));

        BlobChangefeedEvent event = InternalBlobChangefeedEvent.fromRecord(record);

        assertNull(event.getEventTime());
        assertNull(event.getData().getCreationTime());
        assertNull(event.getData().getLastAccessTime());
        assertNull(event.getData().getBlobAccessTier());
        assertNull(event.getData().getPreviousInfo().getPreviousTier());
        assertNull(event.getData().getLongRunningOperationInfo().getDestinationAccessTier());
    }

    private static Stream<Object> nullValues() {
        return Stream.of(null, new AvroNullSchema.Null());
    }

    private static void assertPreviousInfo(BlobChangefeedEventPreviousInfo previousInfo, String softDeleteSnapshot) {
        assertNotNull(previousInfo);
        assertEquals(softDeleteSnapshot, previousInfo.getSoftDeleteSnapshot());
        assertTrue(previousInfo.isBlobSoftDeleted());
        assertEquals("2024-02-17T16:11:52.0781797Z", previousInfo.getNewBlobVersion());
        assertEquals("2022-02-17T16:11:52.0781797Z", previousInfo.getOldBlobVersion());
        assertEquals(AccessTier.HOT, previousInfo.getPreviousTier());
    }

    private static void assertUpdatedBlobProperties(Map<String, BlobChangefeedPropertyChange> properties) {
        assertNotNull(properties);
        assertEquals(6, properties.size());
        assertPropertyChange(properties, "ContentLanguage", "nl-NL", "pl-Pl");
        assertPropertyChange(properties, "CacheControl", "max-age=99", "max-age=100");
        assertPropertyChange(properties, "ContentEncoding", "gzip", "gzip, identity");
        assertPropertyChange(properties, "ContentMD5", "Q2h1Y2sgSW=", "Q2h1Y2sgSW51ZwDIAXR5IQ==");
        assertPropertyChange(properties, "ContentDisposition", "", "attachment");
        assertPropertyChange(properties, "ContentType", "application/octet-stream", "application/json");
    }

    private static void assertPropertyChange(Map<String, BlobChangefeedPropertyChange> properties, String name,
        String oldValue, String newValue) {
        BlobChangefeedPropertyChange change = properties.get(name);
        assertNotNull(change);
        assertEquals(name, change.getPropertyName());
        assertEquals(oldValue, change.getOldValue());
        assertEquals(newValue, change.getNewValue());
    }

    private static void assertLongRunningOperationInfo(BlobChangefeedOperationResult result) {
        assertNotNull(result);
        assertEquals(AccessTier.HOT, result.getDestinationAccessTier());
        assertTrue(result.isAsync());
        assertEquals("copyId", result.getCopyId());
    }

    private static void assertUpdatedBlobTags(BlobChangefeedTagsChange tags) {
        assertNotNull(tags);
        assertEquals(2, tags.getOldTags().size());
        assertEquals("Value1_3", tags.getOldTags().get("Tag1"));
        assertEquals("Value2_3", tags.getOldTags().get("Tag2"));
        assertEquals(2, tags.getNewTags().size());
        assertEquals("Value1_4", tags.getNewTags().get("Tag1"));
        assertEquals("Value2_4", tags.getNewTags().get("Tag2"));
    }

    private static BlobChangefeedEvent readEvent(String fileName) {
        return InternalBlobChangefeedEvent.fromRecord(readRecord(fileName));
    }

    /*
     * Reads a JSON change feed event into the same shape the Avro reader produces: records carry their record name
     * and integral numbers are Longs.
     */
    @SuppressWarnings("unchecked")
    private static Map<String, Object> readRecord(String fileName) {
        try (InputStream stream = BlobChangefeedEventTests.class.getClassLoader().getResourceAsStream(fileName);
            JsonReader jsonReader = JsonProviders.createReader(stream)) {
            Map<String, Object> record = (Map<String, Object>) toAvroShape(jsonReader.readUntyped());
            record.put(AvroConstants.RECORD, "BlobChangeEvent");
            ((Map<String, Object>) record.get("data")).put(AvroConstants.RECORD, "BlobChangeEventData");
            return record;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @SuppressWarnings("unchecked")
    private static Object toAvroShape(Object value) {
        if (value instanceof Map) {
            Map<String, Object> result = new LinkedHashMap<>();
            ((Map<?, ?>) value).forEach((k, v) -> result.put((String) k, toAvroShape(v)));
            Object properties = result.get("blobPropertiesUpdated");
            if (properties instanceof Map) {
                // The service's Avro schema names each property-change record "values".
                for (Object change : ((Map<?, ?>) properties).values()) {
                    ((Map<String, Object>) change).put(AvroConstants.RECORD, "values");
                }
            }
            return result;
        } else if (value instanceof List) {
            return ((List<?>) value).stream().map(BlobChangefeedEventTests::toAvroShape).collect(Collectors.toList());
        } else if (value instanceof Integer) {
            return ((Integer) value).longValue();
        }
        return value;
    }
}
