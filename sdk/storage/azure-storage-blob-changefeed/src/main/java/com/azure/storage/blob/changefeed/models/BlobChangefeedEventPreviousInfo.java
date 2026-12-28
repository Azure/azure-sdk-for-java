// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.blob.changefeed.models;

import com.azure.storage.blob.models.AccessTier;

/**
 * Information about the state of the blob before the operation that triggered a {@link BlobChangefeedEvent}.
 */
public interface BlobChangefeedEventPreviousInfo {

    /**
     * Gets the snapshot that was created when the blob was soft deleted.
     *
     * @return The soft delete snapshot.
     */
    String getSoftDeleteSnapshot();

    /**
     * Gets whether the blob was soft deleted before the operation.
     *
     * @return Whether the blob was soft deleted.
     */
    boolean isBlobSoftDeleted();

    /**
     * Gets the version of the blob created by the operation.
     *
     * @return The new blob version.
     */
    String getNewBlobVersion();

    /**
     * Gets the version of the blob before the operation.
     *
     * @return The old blob version.
     */
    String getOldBlobVersion();

    /**
     * Gets the {@link AccessTier} of the blob before the operation.
     *
     * @return The previous {@link AccessTier}.
     */
    AccessTier getPreviousTier();
}
