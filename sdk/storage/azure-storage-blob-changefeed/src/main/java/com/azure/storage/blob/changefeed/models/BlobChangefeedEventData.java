// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.blob.changefeed.models;

import com.azure.storage.blob.models.AccessTier;
import com.azure.storage.blob.models.BlobType;

import java.time.OffsetDateTime;
import java.util.Map;

/**
 * This class contains properties of a BlobChangefeedEventData.
 */
public interface BlobChangefeedEventData {

    /**
     * Gets the api.
     *
     * @return The api.
     */
    String getApi();

    /**
     * Gets the client request id.
     *
     * @return The client request id.
     */
    String getClientRequestId();

    /**
     * Gets the request id.
     *
     * @return The request id.
     */
    String getRequestId();

    /**
     * Gets the eTag.
     *
     * @return The eTag.
     */
    String getETag();

    /**
     * Gets the content type.
     *
     * @return The content type.
     */
    String getContentType();

    /**
     * Gets the content length.
     *
     * @return The content length.
     */
    Long getContentLength();

    /**
     * Gets the {@link BlobType}.
     *
     * @return {@link BlobType}.
     */
    BlobType getBlobType();

    /**
     * Gets the content offset.
     *
     * @return The content offset.
     */
    Long getContentOffset();

    /**
     * Gets the destination url.
     *
     * @return The destination url.
     */
    String getDestinationUrl();

    /**
     * Gets the source url.
     *
     * @return The source url.
     */
    String getSourceUrl();

    /**
     * Gets the blob url.
     *
     * @return The blob url.
     */
    String getBlobUrl();

    /**
     * Gets whether this operation was recursive.
     *
     * @return Whether this operation was recursive.
     */
    boolean isRecursive();

    /**
     * Gets the sequencer.
     *
     * @return The sequencer.
     */
    String getSequencer();

    /**
     * Gets the {@link BlobChangefeedOperationName operation} that triggered the event.
     *
     * @return The {@link BlobChangefeedOperationName}.
     */
    BlobChangefeedOperationName getOperationName();

    /**
     * Gets the version of the blob.
     *
     * @return The blob version.
     */
    String getBlobVersion();

    /**
     * Gets the version of the container.
     *
     * @return The container version.
     */
    String getContainerVersion();

    /**
     * Gets the version of the container that was restored. Only populated for
     * {@link BlobChangefeedOperationName#RESTORE_CONTAINER} events.
     *
     * @return The restored container version.
     */
    String getRestoredContainerVersion();

    /**
     * Gets the {@link AccessTier} of the blob.
     *
     * @return The {@link AccessTier}.
     */
    AccessTier getBlobAccessTier();

    /**
     * Gets the time the blob was created.
     *
     * @return The creation time.
     */
    OffsetDateTime getCreationTime();

    /**
     * Gets the time the blob was last accessed.
     *
     * @return The last access time.
     */
    OffsetDateTime getLastAccessTime();

    /**
     * Gets information about the state of the blob before the operation.
     *
     * @return The {@link BlobChangefeedEventPreviousInfo}.
     */
    BlobChangefeedEventPreviousInfo getPreviousInfo();

    /**
     * Gets the snapshot associated with the event.
     *
     * @return The snapshot.
     */
    String getSnapshot();

    /**
     * Gets the blob properties that were updated by the operation, keyed by property name.
     *
     * @return The updated blob properties.
     */
    Map<String, BlobChangefeedPropertyChange> getUpdatedBlobProperties();

    /**
     * Gets information about the long-running operation that triggered the event.
     *
     * @return The {@link BlobChangefeedOperationResult}.
     */
    BlobChangefeedOperationResult getLongRunningOperationInfo();

    /**
     * Gets the blob tags that were updated by the operation.
     *
     * @return The {@link BlobChangefeedTagsChange}.
     */
    BlobChangefeedTagsChange getUpdatedBlobTags();
}
