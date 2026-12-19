// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.blob.changefeed.models;

import java.util.Map;

/**
 * Blob tags that were updated by the operation that triggered a {@link BlobChangefeedEvent}.
 */
public interface BlobChangefeedTagsChange {

    /**
     * Gets the blob tags before the operation.
     *
     * @return The old tags.
     */
    Map<String, String> getOldTags();

    /**
     * Gets the blob tags after the operation.
     *
     * @return The new tags.
     */
    Map<String, String> getNewTags();
}
