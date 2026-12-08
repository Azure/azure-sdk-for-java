// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.blob.changefeed.implementation.models;

import com.azure.storage.blob.changefeed.models.BlobChangefeedEventData;
import com.azure.storage.blob.changefeed.models.BlobChangefeedEventPreviousInfo;
import com.azure.storage.blob.changefeed.models.BlobChangefeedOperationName;
import com.azure.storage.blob.changefeed.models.BlobChangefeedOperationResult;
import com.azure.storage.blob.changefeed.models.BlobChangefeedPropertyChange;
import com.azure.storage.blob.changefeed.models.BlobChangefeedTagsChange;
import com.azure.storage.blob.models.AccessTier;
import com.azure.storage.blob.models.BlobType;
import com.azure.storage.internal.avro.implementation.AvroConstants;
import com.azure.storage.internal.avro.implementation.schema.AvroSchema;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.Objects;

/**
 * This class contains properties of a BlobChangefeedEventData.
 */
public class InternalBlobChangefeedEventData implements BlobChangefeedEventData {

    private final String api;
    private final String clientRequestId;
    private final String requestId;
    private final String eTag;
    private final String contentType;
    private final Long contentLength;
    private final BlobType blobType;
    private final Long contentOffset;
    private final String destinationUrl;
    private final String sourceUrl;
    private final String blobUrl;
    private final boolean recursive;
    private final String sequencer;
    private final String blobVersion;
    private final String containerVersion;
    private final String restoredContainerVersion;
    private final AccessTier blobAccessTier;
    private final OffsetDateTime creationTime;
    private final OffsetDateTime lastAccessTime;
    private final BlobChangefeedEventPreviousInfo previousInfo;
    private final String snapshot;
    private final Map<String, BlobChangefeedPropertyChange> updatedBlobProperties;
    private final BlobChangefeedOperationResult longRunningOperationInfo;
    private final BlobChangefeedTagsChange updatedBlobTags;

    /**
     * Constructs a {@link InternalBlobChangefeedEventData}.
     *
     * @param api The api.
     * @param clientRequestId The client request id.
     * @param requestId The request id.
     * @param eTag The eTag.
     * @param contentType The content type.
     * @param contentLength The content length.
     * @param blobType {@link BlobType}
     * @param contentOffset The content offset.
     * @param destinationUrl The destination url.
     * @param sourceUrl The source url.
     * @param blobUrl The blob url.
     * @param recursive Whether this operation was recursive.
     * @param sequencer The sequencer.
     */
    public InternalBlobChangefeedEventData(String api, String clientRequestId, String requestId, String eTag,
        String contentType, Long contentLength, BlobType blobType, Long contentOffset, String destinationUrl,
        String sourceUrl, String blobUrl, boolean recursive, String sequencer) {
        this(api, clientRequestId, requestId, eTag, contentType, contentLength, blobType, contentOffset, destinationUrl,
            sourceUrl, blobUrl, recursive, sequencer, null, null, null, null, null, null, null, null, null, null, null);
    }

    /**
     * Constructs a {@link InternalBlobChangefeedEventData}.
     *
     * @param api The api.
     * @param clientRequestId The client request id.
     * @param requestId The request id.
     * @param eTag The eTag.
     * @param contentType The content type.
     * @param contentLength The content length.
     * @param blobType {@link BlobType}
     * @param contentOffset The content offset.
     * @param destinationUrl The destination url.
     * @param sourceUrl The source url.
     * @param blobUrl The blob url.
     * @param recursive Whether this operation was recursive.
     * @param sequencer The sequencer.
     * @param blobVersion The blob version.
     * @param containerVersion The container version.
     * @param restoredContainerVersion The restored container version.
     * @param blobAccessTier The blob {@link AccessTier}.
     * @param creationTime The blob creation time.
     * @param lastAccessTime The blob last access time.
     * @param previousInfo The {@link BlobChangefeedEventPreviousInfo}.
     * @param snapshot The snapshot.
     * @param updatedBlobProperties The updated blob properties.
     * @param longRunningOperationInfo The {@link BlobChangefeedOperationResult}.
     * @param updatedBlobTags The {@link BlobChangefeedTagsChange}.
     */
    private InternalBlobChangefeedEventData(String api, String clientRequestId, String requestId, String eTag,
        String contentType, Long contentLength, BlobType blobType, Long contentOffset, String destinationUrl,
        String sourceUrl, String blobUrl, boolean recursive, String sequencer, String blobVersion,
        String containerVersion, String restoredContainerVersion, AccessTier blobAccessTier,
        OffsetDateTime creationTime, OffsetDateTime lastAccessTime, BlobChangefeedEventPreviousInfo previousInfo,
        String snapshot, Map<String, BlobChangefeedPropertyChange> updatedBlobProperties,
        BlobChangefeedOperationResult longRunningOperationInfo, BlobChangefeedTagsChange updatedBlobTags) {
        this.api = api;
        this.clientRequestId = clientRequestId;
        this.requestId = requestId;
        this.eTag = eTag;
        this.contentType = contentType;
        this.contentLength = contentLength;
        this.blobType = blobType;
        this.contentOffset = contentOffset;
        this.destinationUrl = destinationUrl;
        this.sourceUrl = sourceUrl;
        this.blobUrl = blobUrl;
        this.recursive = recursive;
        this.sequencer = sequencer;
        this.blobVersion = blobVersion;
        this.containerVersion = containerVersion;
        this.restoredContainerVersion = restoredContainerVersion;
        this.blobAccessTier = blobAccessTier;
        this.creationTime = creationTime;
        this.lastAccessTime = lastAccessTime;
        this.previousInfo = previousInfo;
        this.snapshot = snapshot;
        this.updatedBlobProperties = updatedBlobProperties;
        this.longRunningOperationInfo = longRunningOperationInfo;
        this.updatedBlobTags = updatedBlobTags;
    }

    static InternalBlobChangefeedEventData fromRecord(Object d) {
        AvroSchema.checkType("data", d, Map.class);
        Map<?, ?> data = (Map<?, ?>) d;

        if (!data.get(AvroConstants.RECORD).equals("BlobChangeEventData")) {
            throw new IllegalArgumentException("Not a valid BlobChangefeedEventData.");
        }

        Object api = data.get("api");
        Object clientRequestId = data.get("clientRequestId");
        Object requestId = data.get("requestId");
        Object eTag = data.get("etag");
        Object contentType = data.get("contentType");
        Object contentLength = data.get("contentLength");
        Object blobType = data.get("blobType");
        Object contentOffset = data.get("contentOffset");
        Object destinationUrl = data.get("destinationUrl");
        Object sourceUrl = data.get("sourceUrl");
        Object blobUrl = data.get("url");
        Object recursive = data.get("recursive");
        Object sequencer = data.get("sequencer");
        Object blobVersion = data.get("blobVersion");
        Object containerVersion = data.get("containerVersion");
        Object restoredContainerVersion = data.get("restoredContainerVersion");
        Object blobTier = data.get("blobTier");
        Object creationTime = data.get("createTime");
        Object lastAccessTime = data.get("lastAccessTime");
        Object previousInfo = data.get("previousInfo");
        Object snapshot = data.get("snapshot");
        Object blobPropertiesUpdated = data.get("blobPropertiesUpdated");
        Object asyncOperationInfo = data.get("asyncOperationInfo");
        Object blobTagsUpdated = data.get("blobTagsUpdated");

        return new InternalBlobChangefeedEventData(ChangefeedTypeValidator.nullOr("api", api, String.class),
            ChangefeedTypeValidator.nullOr("clientRequestId", clientRequestId, String.class),
            ChangefeedTypeValidator.nullOr("requestId", requestId, String.class),
            ChangefeedTypeValidator.nullOr("etag", eTag, String.class),
            ChangefeedTypeValidator.nullOr("contentType", contentType, String.class),
            ChangefeedTypeValidator.nullOr("contentLength", contentLength, Long.class),
            ChangefeedTypeValidator.isNull(blobType)
                ? null
                : BlobType.fromString(ChangefeedTypeValidator.nullOr("blobType", blobType, String.class)),
            ChangefeedTypeValidator.nullOr("contentOffset", contentOffset, Long.class),
            ChangefeedTypeValidator.nullOr("destinationUrl", destinationUrl, String.class),
            ChangefeedTypeValidator.nullOr("sourceUrl", sourceUrl, String.class),
            ChangefeedTypeValidator.nullOr("url", blobUrl, String.class),
            Boolean.TRUE.equals(ChangefeedTypeValidator.nullOr("recursive", recursive, Boolean.class)),
            ChangefeedTypeValidator.nullOr("sequencer", sequencer, String.class),
            ChangefeedTypeValidator.nullOr("blobVersion", blobVersion, String.class),
            ChangefeedTypeValidator.nullOr("containerVersion", containerVersion, String.class),
            ChangefeedTypeValidator.nullOr("restoredContainerVersion", restoredContainerVersion, String.class),
            ChangefeedTypeValidator.isNull(blobTier)
                ? null
                : AccessTier.fromString(ChangefeedTypeValidator.nullOr("blobTier", blobTier, String.class)),
            toOffsetDateTime("createTime", creationTime), toOffsetDateTime("lastAccessTime", lastAccessTime),
            InternalBlobChangefeedEventPreviousInfo.fromRecord(previousInfo),
            ChangefeedTypeValidator.nullOr("snapshot", snapshot, String.class),
            InternalBlobChangefeedPropertyChange.fromRecord(blobPropertiesUpdated),
            InternalBlobChangefeedOperationResult.fromRecord(asyncOperationInfo),
            InternalBlobChangefeedTagsChange.fromRecord(blobTagsUpdated));
    }

    private static OffsetDateTime toOffsetDateTime(String name, Object o) {
        String value = ChangefeedTypeValidator.nullOr(name, o, String.class);
        return value == null ? null : OffsetDateTime.parse(value);
    }

    @Override
    public String getApi() {
        return api;
    }

    @Override
    public String getClientRequestId() {
        return clientRequestId;
    }

    @Override
    public String getRequestId() {
        return requestId;
    }

    @Override
    public String getETag() {
        return eTag;
    }

    @Override
    public String getContentType() {
        return contentType;
    }

    @Override
    public Long getContentLength() {
        return contentLength;
    }

    @Override
    public BlobType getBlobType() {
        return blobType;
    }

    @Override
    public Long getContentOffset() {
        return contentOffset;
    }

    @Override
    public String getDestinationUrl() {
        return destinationUrl;
    }

    @Override
    public String getSourceUrl() {
        return sourceUrl;
    }

    @Override
    public String getBlobUrl() {
        return blobUrl;
    }

    @Override
    public boolean isRecursive() {
        return recursive;
    }

    @Override
    public String getSequencer() {
        return sequencer;
    }

    @Override
    public BlobChangefeedOperationName getOperationName() {
        return api == null ? null : BlobChangefeedOperationName.fromString(api);
    }

    @Override
    public String getBlobVersion() {
        return blobVersion;
    }

    @Override
    public String getContainerVersion() {
        return containerVersion;
    }

    @Override
    public String getRestoredContainerVersion() {
        return restoredContainerVersion;
    }

    @Override
    public AccessTier getBlobAccessTier() {
        return blobAccessTier;
    }

    @Override
    public OffsetDateTime getCreationTime() {
        return creationTime;
    }

    @Override
    public OffsetDateTime getLastAccessTime() {
        return lastAccessTime;
    }

    @Override
    public BlobChangefeedEventPreviousInfo getPreviousInfo() {
        return previousInfo;
    }

    @Override
    public String getSnapshot() {
        return snapshot;
    }

    @Override
    public Map<String, BlobChangefeedPropertyChange> getUpdatedBlobProperties() {
        return updatedBlobProperties;
    }

    @Override
    public BlobChangefeedOperationResult getLongRunningOperationInfo() {
        return longRunningOperationInfo;
    }

    @Override
    public BlobChangefeedTagsChange getUpdatedBlobTags() {
        return updatedBlobTags;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof InternalBlobChangefeedEventData)) {
            return false;
        }
        InternalBlobChangefeedEventData that = (InternalBlobChangefeedEventData) o;
        return Objects.equals(getApi(), that.getApi())
            && Objects.equals(getClientRequestId(), that.getClientRequestId())
            && Objects.equals(getRequestId(), that.getRequestId())
            && Objects.equals(getETag(), that.getETag())
            && Objects.equals(getContentType(), that.getContentType())
            && Objects.equals(getContentLength(), that.getContentLength())
            && getBlobType() == that.getBlobType()
            && Objects.equals(getContentOffset(), that.getContentOffset())
            && Objects.equals(getDestinationUrl(), that.getDestinationUrl())
            && Objects.equals(getSourceUrl(), that.getSourceUrl())
            && Objects.equals(getBlobUrl(), that.getBlobUrl())
            && Objects.equals(isRecursive(), that.isRecursive())
            && Objects.equals(getSequencer(), that.getSequencer())
            && Objects.equals(getBlobVersion(), that.getBlobVersion())
            && Objects.equals(getContainerVersion(), that.getContainerVersion())
            && Objects.equals(getRestoredContainerVersion(), that.getRestoredContainerVersion())
            && Objects.equals(getBlobAccessTier(), that.getBlobAccessTier())
            && Objects.equals(getCreationTime(), that.getCreationTime())
            && Objects.equals(getLastAccessTime(), that.getLastAccessTime())
            && Objects.equals(getPreviousInfo(), that.getPreviousInfo())
            && Objects.equals(getSnapshot(), that.getSnapshot())
            && Objects.equals(getUpdatedBlobProperties(), that.getUpdatedBlobProperties())
            && Objects.equals(getLongRunningOperationInfo(), that.getLongRunningOperationInfo())
            && Objects.equals(getUpdatedBlobTags(), that.getUpdatedBlobTags());
    }

    @Override
    public int hashCode() {
        return Objects.hash(getApi(), getClientRequestId(), getRequestId(), getETag(), getContentType(),
            getContentLength(), getBlobType(), getContentOffset(), getDestinationUrl(), getSourceUrl(), getBlobUrl(),
            isRecursive(), getSequencer(), getBlobVersion(), getContainerVersion(), getRestoredContainerVersion(),
            getBlobAccessTier(), getCreationTime(), getLastAccessTime(), getPreviousInfo(), getSnapshot(),
            getUpdatedBlobProperties(), getLongRunningOperationInfo(), getUpdatedBlobTags());
    }

    @Override
    public String toString() {
        return "BlobChangefeedEventData{" + "api='" + api + '\'' + ", clientRequestId='" + clientRequestId + '\''
            + ", requestId='" + requestId + '\'' + ", eTag='" + eTag + '\'' + ", contentType='" + contentType + '\''
            + ", contentLength=" + contentLength + ", blobType=" + blobType + ", contentOffset=" + contentOffset
            + ", destinationUrl='" + destinationUrl + '\'' + ", sourceUrl='" + sourceUrl + '\'' + ", blobUrl='"
            + blobUrl + '\'' + ", recursive=" + recursive + ", sequencer='" + sequencer + '\'' + ", blobVersion='"
            + blobVersion + '\'' + ", containerVersion='" + containerVersion + '\'' + ", restoredContainerVersion='"
            + restoredContainerVersion + '\'' + ", blobAccessTier=" + blobAccessTier + ", creationTime=" + creationTime
            + ", lastAccessTime=" + lastAccessTime + ", previousInfo=" + previousInfo + ", snapshot='" + snapshot + '\''
            + ", updatedBlobProperties=" + updatedBlobProperties + ", longRunningOperationInfo="
            + longRunningOperationInfo + ", updatedBlobTags=" + updatedBlobTags + '}';
    }
}
