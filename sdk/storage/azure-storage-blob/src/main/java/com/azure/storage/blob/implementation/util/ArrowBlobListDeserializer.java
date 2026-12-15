// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.blob.implementation.util;

import com.azure.storage.blob.implementation.models.BlobItemInternal;
import com.azure.storage.blob.implementation.models.BlobItemPropertiesInternal;
import com.azure.storage.blob.implementation.models.BlobListArrowParseException;
import com.azure.storage.blob.implementation.models.BlobName;
import com.azure.storage.blob.implementation.util.BlobListArrowStreamReader.Batch;
import com.azure.storage.blob.implementation.util.BlobListArrowStreamReader.BoolColumn;
import com.azure.storage.blob.implementation.util.BlobListArrowStreamReader.Column;
import com.azure.storage.blob.implementation.util.BlobListArrowStreamReader.IntColumn;
import com.azure.storage.blob.implementation.util.BlobListArrowStreamReader.MapColumn;
import com.azure.storage.blob.implementation.util.BlobListArrowStreamReader.DecodedArrowStream;
import com.azure.storage.blob.implementation.util.BlobListArrowStreamReader.StringColumn;
import com.azure.storage.blob.implementation.util.BlobListArrowStreamReader.TimestampColumn;
import com.azure.storage.blob.models.AccessTier;
import com.azure.storage.blob.models.ArchiveStatus;
import com.azure.storage.blob.models.BlobImmutabilityPolicyMode;
import com.azure.storage.blob.models.BlobType;
import com.azure.storage.blob.models.CopyStatusType;
import com.azure.storage.blob.models.LeaseDurationType;
import com.azure.storage.blob.models.LeaseStateType;
import com.azure.storage.blob.models.LeaseStatusType;
import com.azure.storage.blob.models.RehydratePriority;

import java.io.InputStream;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Deserializes an Apache Arrow IPC stream from the ListBlobs response into a list of {@link BlobItemInternal} objects.
 */
public final class ArrowBlobListDeserializer {
    private static final ColumnName[] COLUMN_NAMES = ColumnName.values();

    /**
     * The authoritative set of Arrow column names this deserializer knows how to read. It must mirror exactly the
     * field names requested by {@link #readRow(BoundColumns, int)}; the {@code allcolumns} golden fixture drift-guard
     * test asserts they stay in sync. Any column present in the response schema but absent from this set means the
     * service has emitted a field this SDK version does not understand, which {@link #validateKnownColumns(Batch)}
     * rejects.
     */
    private static final Set<String> KNOWN_COLUMNS = Collections
        .unmodifiableSet(Arrays.stream(COLUMN_NAMES).map(column -> column.fieldName).collect(Collectors.toSet()));

    private enum ColumnName {
        NAME("Name"),
        RESOURCE_TYPE("ResourceType"),
        DELETED("Deleted"),
        SNAPSHOT("Snapshot"),
        VERSION_ID("VersionId"),
        IS_CURRENT_VERSION("IsCurrentVersion"),
        HAS_VERSIONS_ONLY("HasVersionsOnly"),
        METADATA("Metadata"),
        OR_METADATA("OrMetadata"),
        TAGS("Tags"),
        CREATION_TIME("Creation-Time"),
        LAST_MODIFIED("Last-Modified"),
        ETAG("Etag"),
        CONTENT_LENGTH("Content-Length"),
        CONTENT_TYPE("Content-Type"),
        CONTENT_ENCODING("Content-Encoding"),
        CONTENT_LANGUAGE("Content-Language"),
        CONTENT_DISPOSITION("Content-Disposition"),
        CACHE_CONTROL("Cache-Control"),
        CONTENT_MD5("Content-MD5"),
        BLOB_TYPE("BlobType"),
        ACCESS_TIER("AccessTier"),
        ACCESS_TIER_INFERRED("AccessTierInferred"),
        ACCESS_TIER_CHANGE_TIME("AccessTierChangeTime"),
        SMART_ACCESS_TIER("SmartAccessTier"),
        LEASE_STATUS("LeaseStatus"),
        LEASE_STATE("LeaseState"),
        LEASE_DURATION("LeaseDuration"),
        SERVER_ENCRYPTED("ServerEncrypted"),
        CUSTOMER_PROVIDED_KEY_SHA256("CustomerProvidedKeySha256"),
        ENCRYPTION_SCOPE("EncryptionScope"),
        INCREMENTAL_COPY("IncrementalCopy"),
        COPY_ID("CopyId"),
        COPY_STATUS("CopyStatus"),
        COPY_SOURCE("CopySource"),
        COPY_PROGRESS("CopyProgress"),
        COPY_COMPLETION_TIME("CopyCompletionTime"),
        COPY_STATUS_DESCRIPTION("CopyStatusDescription"),
        COPY_DESTINATION_SNAPSHOT("CopyDestinationSnapshot"),
        BLOB_SEQUENCE_NUMBER("x-ms-blob-sequence-number"),
        SEALED("Sealed"),
        LEGAL_HOLD("LegalHold"),
        DELETED_TIME("DeletedTime"),
        LAST_ACCESS_TIME("LastAccessTime"),
        IMMUTABILITY_POLICY_UNTIL_DATE("ImmutabilityPolicyUntilDate"),
        IMMUTABILITY_POLICY_MODE("ImmutabilityPolicyMode"),
        ARCHIVE_STATUS("ArchiveStatus"),
        REHYDRATE_PRIORITY("RehydratePriority"),
        TAG_COUNT("TagCount"),
        REMAINING_RETENTION_DAYS("RemainingRetentionDays");

        private final String fieldName;

        ColumnName(String fieldName) {
            this.fieldName = fieldName;
        }
    }

    private ArrowBlobListDeserializer() {
    }

    /**
     * Exposes the authoritative set of columns this deserializer understands, for the drift-guard test that asserts it
     * stays in sync with the full-schema golden fixture. Package-private: not part of the public API.
     *
     * @return the immutable set of known column names
     */
    static Set<String> knownColumns() {
        return KNOWN_COLUMNS;
    }

    /**
     * Deserializes an Arrow IPC stream into blob items and pagination metadata.
     *
     * @param arrowStream the Arrow IPC input stream from the service response
     * @return the deserialized result containing blob items and next marker
     * @throws BlobListArrowParseException if deserialization fails
     */
    public static ArrowListBlobsResult deserialize(InputStream arrowStream) {
        return deserialize(arrowStream, null);
    }

    /**
     * Deserializes an Arrow IPC stream, using the Content-Length header only as a buffer allocation hint.
     * The caller remains responsible for closing the stream.
     *
     * @param arrowStream the Arrow IPC input stream
     * @param contentLength the optional Content-Length header value
     * @return the deserialized result
     * @throws BlobListArrowParseException if deserialization fails
     */
    public static ArrowListBlobsResult deserialize(InputStream arrowStream, String contentLength) {
        if (arrowStream == null) {
            throw new BlobListArrowParseException("ListBlobs Arrow parse failure: input stream is null.");
        }
        return deserialize(BlobListArrowStreamReader.read(arrowStream, contentLength));
    }

    /**
     * Deserializes an already-buffered Arrow IPC response without copying the response bytes.
     *
     * @param bytes the response bytes, which must not be modified until this method returns.
     * @return the deserialized result containing blob items and next marker; the input bytes are not retained.
     * @throws BlobListArrowParseException if the input is null or deserialization fails.
     */
    public static ArrowListBlobsResult deserializeBytes(byte[] bytes) {
        if (bytes == null) {
            throw new BlobListArrowParseException("ListBlobs Arrow parse failure: input byte array is null.");
        }
        return deserialize(BlobListArrowStreamReader.read(bytes));
    }

    private static ArrowListBlobsResult deserialize(DecodedArrowStream decodedArrowStream) {
        List<BlobItemInternal> results = new ArrayList<>();
        String nextMarker = null;
        Integer numberOfRecords = null;

        Map<String, String> schemaMetadata = decodedArrowStream.getSchemaMetadata();
        if (schemaMetadata != null) {
            nextMarker = schemaMetadata.get("NextMarker");
            if (nextMarker != null && nextMarker.isEmpty()) {
                nextMarker = null;
            }

            String numberOfRecordsStr = schemaMetadata.get("NumberOfRecords");
            if (numberOfRecordsStr != null && !numberOfRecordsStr.isEmpty()) {
                try {
                    numberOfRecords = Integer.parseInt(numberOfRecordsStr);
                } catch (NumberFormatException e) {
                    throw new BlobListArrowParseException(
                        "ListBlobs Arrow parse failure: schema metadata 'NumberOfRecords' isn't a valid integer.", e);
                }
            }
        }

        for (Batch batch : decodedArrowStream.getBatches()) {
            validateKnownColumns(batch);
            BoundColumns columns = new BoundColumns(batch);
            int rowCount = batch.getRowCount();
            for (int i = 0; i < rowCount; i++) {
                results.add(readRow(columns, i));
            }
        }

        return new ArrowListBlobsResult(results, nextMarker, numberOfRecords);
    }

    /**
     * Fails loudly if the batch schema contains any column this deserializer does not handle, so that a newly added
     * service field surfaces as an error instead of being silently dropped.
     *
     * @param batch the record batch to validate
     * @throws BlobListArrowParseException if the batch contains one or more columns absent from {@link #KNOWN_COLUMNS}
     */
    private static void validateKnownColumns(Batch batch) {
        List<String> unknownColumns = null;
        for (String columnName : batch.getColumnNames()) {
            if (!KNOWN_COLUMNS.contains(columnName)) {
                if (unknownColumns == null) {
                    unknownColumns = new ArrayList<>();
                }
                unknownColumns.add(columnName);
            }
        }

        if (unknownColumns != null) {
            Collections.sort(unknownColumns);
            throw new BlobListArrowParseException(
                "ListBlobs Arrow parse failure: response contains unhandled column(s) " + unknownColumns + ".");
        }
    }

    private static BlobItemInternal readRow(BoundColumns columns, int index) {
        BlobItemInternal item = new BlobItemInternal();

        String name = getVarChar(columns, ColumnName.NAME, index);
        if (name != null) {
            item.setName(new BlobName().setContent(name));
        }

        String resourceType = getVarChar(columns, ColumnName.RESOURCE_TYPE, index);
        if ("blobprefix".equals(resourceType)) {
            item.setIsPrefix(true);
            return item;
        }

        BlobItemPropertiesInternal properties = new BlobItemPropertiesInternal();

        Boolean deleted = getBit(columns, ColumnName.DELETED, index);
        if (deleted != null) {
            item.setDeleted(deleted);
        }

        item.setSnapshot(getVarChar(columns, ColumnName.SNAPSHOT, index));
        item.setVersionId(getVarChar(columns, ColumnName.VERSION_ID, index));
        item.setIsCurrentVersion(getBit(columns, ColumnName.IS_CURRENT_VERSION, index));
        item.setHasVersionsOnly(getBit(columns, ColumnName.HAS_VERSIONS_ONLY, index));

        Map<String, String> metadata = getMap(columns, ColumnName.METADATA, index);
        if (metadata != null) {
            item.setMetadata(metadata);
        }

        Map<String, String> orMetadata = getMap(columns, ColumnName.OR_METADATA, index);
        if (orMetadata != null) {
            item.setObjectReplicationMetadata(orMetadata);
        }

        Map<String, String> tags = getMap(columns, ColumnName.TAGS, index);
        if (tags != null) {
            item.setBlobTags(ModelHelper.toBlobTags(tags));
        }

        properties.setCreationTime(getTimestamp(columns, ColumnName.CREATION_TIME, index));
        properties.setLastModified(getTimestamp(columns, ColumnName.LAST_MODIFIED, index));
        properties.setETag(getVarChar(columns, ColumnName.ETAG, index));
        properties.setContentLength(getUInt64(columns, ColumnName.CONTENT_LENGTH, index));
        properties.setContentType(getVarChar(columns, ColumnName.CONTENT_TYPE, index));
        properties.setContentEncoding(getVarChar(columns, ColumnName.CONTENT_ENCODING, index));
        properties.setContentLanguage(getVarChar(columns, ColumnName.CONTENT_LANGUAGE, index));
        properties.setContentDisposition(getVarChar(columns, ColumnName.CONTENT_DISPOSITION, index));
        properties.setCacheControl(getVarChar(columns, ColumnName.CACHE_CONTROL, index));

        String contentMd5 = getVarChar(columns, ColumnName.CONTENT_MD5, index);
        if (contentMd5 != null) {
            properties.setContentMd5(Base64.getDecoder().decode(contentMd5));
        }

        String blobType = getVarChar(columns, ColumnName.BLOB_TYPE, index);
        if (blobType != null) {
            properties.setBlobType(BlobType.fromString(blobType));
        }

        String accessTier = getVarChar(columns, ColumnName.ACCESS_TIER, index);
        if (accessTier != null) {
            properties.setAccessTier(AccessTier.fromString(accessTier));
        }
        properties.setAccessTierInferred(getBit(columns, ColumnName.ACCESS_TIER_INFERRED, index));
        properties.setAccessTierChangeTime(getTimestamp(columns, ColumnName.ACCESS_TIER_CHANGE_TIME, index));

        String smartAccessTier = getVarChar(columns, ColumnName.SMART_ACCESS_TIER, index);
        if (smartAccessTier != null) {
            properties.setSmartAccessTier(AccessTier.fromString(smartAccessTier));
        }

        String leaseStatus = getVarChar(columns, ColumnName.LEASE_STATUS, index);
        if (leaseStatus != null) {
            properties.setLeaseStatus(LeaseStatusType.fromString(leaseStatus));
        }
        String leaseState = getVarChar(columns, ColumnName.LEASE_STATE, index);
        if (leaseState != null) {
            properties.setLeaseState(LeaseStateType.fromString(leaseState));
        }
        String leaseDuration = getVarChar(columns, ColumnName.LEASE_DURATION, index);
        if (leaseDuration != null) {
            properties.setLeaseDuration(LeaseDurationType.fromString(leaseDuration));
        }

        properties.setServerEncrypted(getBit(columns, ColumnName.SERVER_ENCRYPTED, index));
        properties.setCustomerProvidedKeySha256(getVarChar(columns, ColumnName.CUSTOMER_PROVIDED_KEY_SHA256, index));
        properties.setEncryptionScope(getVarChar(columns, ColumnName.ENCRYPTION_SCOPE, index));
        properties.setIncrementalCopy(getBit(columns, ColumnName.INCREMENTAL_COPY, index));

        properties.setCopyId(getVarChar(columns, ColumnName.COPY_ID, index));
        String copyStatus = getVarChar(columns, ColumnName.COPY_STATUS, index);
        if (copyStatus != null) {
            properties.setCopyStatus(CopyStatusType.fromString(copyStatus));
        }
        properties.setCopySource(getVarChar(columns, ColumnName.COPY_SOURCE, index));
        properties.setCopyProgress(getVarChar(columns, ColumnName.COPY_PROGRESS, index));
        properties.setCopyCompletionTime(getTimestamp(columns, ColumnName.COPY_COMPLETION_TIME, index));
        properties.setCopyStatusDescription(getVarChar(columns, ColumnName.COPY_STATUS_DESCRIPTION, index));
        properties.setDestinationSnapshot(getVarChar(columns, ColumnName.COPY_DESTINATION_SNAPSHOT, index));

        properties.setBlobSequenceNumber(getUInt64(columns, ColumnName.BLOB_SEQUENCE_NUMBER, index));

        properties.setIsSealed(getBit(columns, ColumnName.SEALED, index));
        properties.setLegalHold(getBit(columns, ColumnName.LEGAL_HOLD, index));
        properties.setDeletedTime(getTimestamp(columns, ColumnName.DELETED_TIME, index));
        properties.setLastAccessedOn(getTimestamp(columns, ColumnName.LAST_ACCESS_TIME, index));
        properties
            .setImmutabilityPolicyExpiresOn(getTimestamp(columns, ColumnName.IMMUTABILITY_POLICY_UNTIL_DATE, index));

        String immutabilityMode = getVarChar(columns, ColumnName.IMMUTABILITY_POLICY_MODE, index);
        if (immutabilityMode != null) {
            properties.setImmutabilityPolicyMode(BlobImmutabilityPolicyMode.fromString(immutabilityMode));
        }

        String archiveStatus = getVarChar(columns, ColumnName.ARCHIVE_STATUS, index);
        if (archiveStatus != null) {
            properties.setArchiveStatus(ArchiveStatus.fromString(archiveStatus));
        }

        String rehydratePriority = getVarChar(columns, ColumnName.REHYDRATE_PRIORITY, index);
        if (rehydratePriority != null) {
            properties.setRehydratePriority(RehydratePriority.fromString(rehydratePriority));
        }

        Long tagCount = getUInt64(columns, ColumnName.TAG_COUNT, index);
        if (tagCount != null) {
            properties.setTagCount(tagCount.intValue());
        }
        Long remainingRetentionDays = getUInt64(columns, ColumnName.REMAINING_RETENTION_DAYS, index);
        if (remainingRetentionDays != null) {
            properties.setRemainingRetentionDays(remainingRetentionDays.intValue());
        }

        item.setProperties(properties);
        return item;
    }

    /**
     * A record batch's columns resolved by {@link ColumnName} ordinal, with each column's type resolved once per batch.
     * A column whose decoded type doesn't match the type its field is read as is left out of the typed arrays, so it
     * fails only when a row reads a non-null value from it, as the per-row lookups did.
     */
    private static final class BoundColumns {
        private final Column[] columns = new Column[COLUMN_NAMES.length];
        private final StringColumn[] strings = new StringColumn[COLUMN_NAMES.length];
        private final IntColumn[] ints = new IntColumn[COLUMN_NAMES.length];
        private final BoolColumn[] bools = new BoolColumn[COLUMN_NAMES.length];
        private final TimestampColumn[] timestamps = new TimestampColumn[COLUMN_NAMES.length];
        private final MapColumn[] maps = new MapColumn[COLUMN_NAMES.length];

        BoundColumns(Batch batch) {
            for (ColumnName name : COLUMN_NAMES) {
                int ordinal = name.ordinal();
                Column column = batch.getColumn(name.fieldName);
                columns[ordinal] = column;
                if (column instanceof StringColumn) {
                    strings[ordinal] = (StringColumn) column;
                } else if (column instanceof IntColumn) {
                    ints[ordinal] = (IntColumn) column;
                } else if (column instanceof BoolColumn) {
                    bools[ordinal] = (BoolColumn) column;
                } else if (column instanceof TimestampColumn) {
                    timestamps[ordinal] = (TimestampColumn) column;
                } else if (column instanceof MapColumn) {
                    maps[ordinal] = (MapColumn) column;
                }
            }
        }
    }

    /*
     * Handles a field that isn't bound with the requested type: an absent column or a null cell reads as null, and a
     * non-null cell in a column of another type is rejected.
     */
    private static <T> T unboundValue(BoundColumns columns, ColumnName name, int index, String typeLabel) {
        Column column = columns.columns[name.ordinal()];
        if (column == null || column.isNull(index)) {
            return null;
        }
        throw new BlobListArrowParseException("ListBlobs Arrow parse failure: field '" + name.fieldName
            + "' has unsupported " + typeLabel + " column type '" + column.getClass().getSimpleName() + "'.");
    }

    // region Arrow helpers

    private static String getVarChar(BoundColumns columns, ColumnName name, int index) {
        StringColumn column = columns.strings[name.ordinal()];
        if (column == null) {
            return unboundValue(columns, name, index, "string");
        }
        return column.isNull(index) ? null : column.get(index);
    }

    private static Long getUInt64(BoundColumns columns, ColumnName name, int index) {
        IntColumn column = columns.ints[name.ordinal()];
        if (column == null) {
            return unboundValue(columns, name, index, "integer");
        }
        return column.isNull(index) ? null : column.get(index);
    }

    private static Boolean getBit(BoundColumns columns, ColumnName name, int index) {
        BoolColumn column = columns.bools[name.ordinal()];
        if (column == null) {
            return unboundValue(columns, name, index, "boolean");
        }
        return column.isNull(index) ? null : column.get(index);
    }

    private static OffsetDateTime getTimestamp(BoundColumns columns, ColumnName name, int index) {
        TimestampColumn column = columns.timestamps[name.ordinal()];
        if (column == null) {
            return unboundValue(columns, name, index, "timestamp");
        }
        if (column.isNull(index)) {
            return null;
        }
        return OffsetDateTime.ofInstant(Instant.ofEpochSecond(column.getEpochSeconds(index)), ZoneOffset.UTC);
    }

    private static Map<String, String> getMap(BoundColumns columns, ColumnName name, int index) {
        MapColumn column = columns.maps[name.ordinal()];
        if (column == null) {
            return unboundValue(columns, name, index, "map");
        }
        return column.isNull(index) ? null : column.get(index);
    }

    /**
     * Result of deserializing an Arrow ListBlobs response.
     */
    public static final class ArrowListBlobsResult {
        private final List<BlobItemInternal> blobItems;
        private final String nextMarker;
        private final Integer numberOfRecords;

        /**
         * Creates an ArrowListBlobsResult.
         *
         * @param blobItems       the deserialized blob items
         * @param nextMarker      the continuation token for the next page, or null if this is the last page
         * @param numberOfRecords the total number of records reported by the service, or null if not present
         */
        public ArrowListBlobsResult(List<BlobItemInternal> blobItems, String nextMarker, Integer numberOfRecords) {
            this.blobItems = blobItems;
            this.nextMarker = nextMarker;
            this.numberOfRecords = numberOfRecords;
        }

        /**
         * @return the deserialized blob items
         */
        public List<BlobItemInternal> getBlobItems() {
            return blobItems;
        }

        /**
         * @return the continuation token for the next page, or null if this is the last page
         */
        public String getNextMarker() {
            return nextMarker;
        }

        /**
         * @return the total number of records reported by the service, or null if not present
         */
        public Integer getNumberOfRecords() {
            return numberOfRecords;
        }
    }

    //endregion
}
