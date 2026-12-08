// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.blob.changefeed.implementation.models;

import com.azure.storage.blob.changefeed.models.BlobChangefeedOperationResult;
import com.azure.storage.blob.models.AccessTier;

import java.util.Map;
import java.util.Objects;

/**
 * This class contains properties of a BlobChangefeedOperationResult.
 */
final class InternalBlobChangefeedOperationResult implements BlobChangefeedOperationResult {

    private final AccessTier destinationAccessTier;
    private final boolean async;
    private final String copyId;

    /**
     * Constructs a {@link InternalBlobChangefeedOperationResult}.
     *
     * @param destinationAccessTier The destination {@link AccessTier}.
     * @param async Whether the operation was asynchronous.
     * @param copyId The copy id.
     */
    private InternalBlobChangefeedOperationResult(AccessTier destinationAccessTier, boolean async, String copyId) {
        this.destinationAccessTier = destinationAccessTier;
        this.async = async;
        this.copyId = copyId;
    }

    static InternalBlobChangefeedOperationResult fromRecord(Object a) {
        Map<?, ?> asyncOperationInfo = ChangefeedTypeValidator.nullOr("asyncOperationInfo", a, Map.class);
        if (asyncOperationInfo == null) {
            return null;
        }

        String destinationTier = ChangefeedTypeValidator.nullOr("DestinationTier",
            asyncOperationInfo.get("DestinationTier"), String.class);
        String wasAsyncOperation = ChangefeedTypeValidator.nullOr("WasAsyncOperation",
            asyncOperationInfo.get("WasAsyncOperation"), String.class);

        return new InternalBlobChangefeedOperationResult(
            destinationTier == null ? null : AccessTier.fromString(destinationTier),
            Boolean.parseBoolean(wasAsyncOperation),
            ChangefeedTypeValidator.nullOr("CopyId", asyncOperationInfo.get("CopyId"), String.class));
    }

    @Override
    public AccessTier getDestinationAccessTier() {
        return destinationAccessTier;
    }

    @Override
    public boolean isAsync() {
        return async;
    }

    @Override
    public String getCopyId() {
        return copyId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof InternalBlobChangefeedOperationResult)) {
            return false;
        }
        InternalBlobChangefeedOperationResult that = (InternalBlobChangefeedOperationResult) o;
        return async == that.async
            && Objects.equals(destinationAccessTier, that.destinationAccessTier)
            && Objects.equals(copyId, that.copyId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(destinationAccessTier, async, copyId);
    }

    @Override
    public String toString() {
        return "BlobChangefeedOperationResult{" + "destinationAccessTier=" + destinationAccessTier + ", async=" + async
            + ", copyId='" + copyId + '\'' + '}';
    }
}
