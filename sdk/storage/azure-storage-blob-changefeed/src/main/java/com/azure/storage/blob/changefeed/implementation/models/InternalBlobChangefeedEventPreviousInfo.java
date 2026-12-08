// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.blob.changefeed.implementation.models;

import com.azure.storage.blob.changefeed.models.BlobChangefeedEventPreviousInfo;
import com.azure.storage.blob.models.AccessTier;

import java.util.Map;
import java.util.Objects;

/**
 * This class contains properties of a BlobChangefeedEventPreviousInfo.
 */
public class InternalBlobChangefeedEventPreviousInfo implements BlobChangefeedEventPreviousInfo {

    private final String softDeleteSnapshot;
    private final boolean blobSoftDeleted;
    private final String newBlobVersion;
    private final String oldBlobVersion;
    private final AccessTier previousTier;

    /**
     * Constructs a {@link InternalBlobChangefeedEventPreviousInfo}.
     *
     * @param softDeleteSnapshot The soft delete snapshot.
     * @param blobSoftDeleted Whether the blob was soft deleted.
     * @param newBlobVersion The new blob version.
     * @param oldBlobVersion The old blob version.
     * @param previousTier The previous {@link AccessTier}.
     */
    public InternalBlobChangefeedEventPreviousInfo(String softDeleteSnapshot, boolean blobSoftDeleted,
        String newBlobVersion, String oldBlobVersion, AccessTier previousTier) {
        this.softDeleteSnapshot = softDeleteSnapshot;
        this.blobSoftDeleted = blobSoftDeleted;
        this.newBlobVersion = newBlobVersion;
        this.oldBlobVersion = oldBlobVersion;
        this.previousTier = previousTier;
    }

    static InternalBlobChangefeedEventPreviousInfo fromRecord(Object p) {
        Map<?, ?> previousInfo = ChangefeedTypeValidator.nullOr("previousInfo", p, Map.class);
        if (previousInfo == null) {
            return null;
        }

        String wasBlobSoftDeleted = ChangefeedTypeValidator.nullOr("WasBlobSoftDeleted",
            previousInfo.get("WasBlobSoftDeleted"), String.class);
        String previousTier
            = ChangefeedTypeValidator.nullOr("PreviousTier", previousInfo.get("PreviousTier"), String.class);

        return new InternalBlobChangefeedEventPreviousInfo(
            ChangefeedTypeValidator.nullOr("SoftDeleteSnapshot", previousInfo.get("SoftDeleteSnapshot"), String.class),
            Boolean.parseBoolean(wasBlobSoftDeleted),
            ChangefeedTypeValidator.nullOr("BlobVersion", previousInfo.get("BlobVersion"), String.class),
            ChangefeedTypeValidator.nullOr("LastVersion", previousInfo.get("LastVersion"), String.class),
            previousTier == null ? null : AccessTier.fromString(previousTier));
    }

    @Override
    public String getSoftDeleteSnapshot() {
        return softDeleteSnapshot;
    }

    @Override
    public boolean isBlobSoftDeleted() {
        return blobSoftDeleted;
    }

    @Override
    public String getNewBlobVersion() {
        return newBlobVersion;
    }

    @Override
    public String getOldBlobVersion() {
        return oldBlobVersion;
    }

    @Override
    public AccessTier getPreviousTier() {
        return previousTier;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof InternalBlobChangefeedEventPreviousInfo)) {
            return false;
        }
        InternalBlobChangefeedEventPreviousInfo that = (InternalBlobChangefeedEventPreviousInfo) o;
        return blobSoftDeleted == that.blobSoftDeleted
            && Objects.equals(softDeleteSnapshot, that.softDeleteSnapshot)
            && Objects.equals(newBlobVersion, that.newBlobVersion)
            && Objects.equals(oldBlobVersion, that.oldBlobVersion)
            && Objects.equals(previousTier, that.previousTier);
    }

    @Override
    public int hashCode() {
        return Objects.hash(softDeleteSnapshot, blobSoftDeleted, newBlobVersion, oldBlobVersion, previousTier);
    }

    @Override
    public String toString() {
        return "BlobChangefeedEventPreviousInfo{" + "softDeleteSnapshot='" + softDeleteSnapshot + '\''
            + ", blobSoftDeleted=" + blobSoftDeleted + ", newBlobVersion='" + newBlobVersion + '\''
            + ", oldBlobVersion='" + oldBlobVersion + '\'' + ", previousTier=" + previousTier + '}';
    }
}
