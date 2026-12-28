// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.blob.changefeed.models;

/**
 * A blob property that was updated by the operation that triggered a {@link BlobChangefeedEvent}.
 */
public interface BlobChangefeedPropertyChange {

    /**
     * Gets the name of the property that was updated.
     *
     * @return The property name.
     */
    String getPropertyName();

    /**
     * Gets the value of the property before the operation.
     *
     * @return The old value.
     */
    String getOldValue();

    /**
     * Gets the value of the property after the operation.
     *
     * @return The new value.
     */
    String getNewValue();
}
