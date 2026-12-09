// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.blob.changefeed.models;

import com.azure.storage.blob.models.AccessTier;

/**
 * Information about a long-running operation, such as a copy or tier change, that triggered a
 * {@link BlobChangefeedEvent}.
 */
public interface BlobChangefeedOperationResult {

    /**
     * Gets the {@link AccessTier} the blob is moving to.
     *
     * @return The destination {@link AccessTier}.
     */
    AccessTier getDestinationAccessTier();

    /**
     * Gets whether the operation was asynchronous.
     *
     * @return Whether the operation was asynchronous.
     */
    boolean isAsync();

    /**
     * Gets the copy id of the operation.
     *
     * @return The copy id.
     */
    String getCopyId();
}
