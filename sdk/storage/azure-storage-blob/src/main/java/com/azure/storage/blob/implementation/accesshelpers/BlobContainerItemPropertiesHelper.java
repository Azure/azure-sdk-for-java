// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.blob.implementation.accesshelpers;

import com.azure.storage.blob.models.BlobContainerItemProperties;

/**
 * Helper class to access non-public properties of {@link BlobContainerItemProperties} across package boundaries.
 */
public final class BlobContainerItemPropertiesHelper {
    private static BlobContainerItemPropertiesAccessor accessor;

    private BlobContainerItemPropertiesHelper() {
    }

    /**
     * Type defining the methods to access the non-public properties of a {@link BlobContainerItemProperties}
     * instance.
     */
    public interface BlobContainerItemPropertiesAccessor {
        /**
         * Gets whether blob level immutable storage is enabled on the container.
         *
         * @param properties The {@link BlobContainerItemProperties}.
         * @return Whether blob level immutable storage is enabled on the container.
         */
        Boolean isBlobLevelImmutableStorageEnabled(BlobContainerItemProperties properties);

        /**
         * Sets whether blob level immutable storage is enabled on the container.
         *
         * @param properties The {@link BlobContainerItemProperties}.
         * @param blobLevelImmutableStorageEnabled Whether blob level immutable storage is enabled on the container.
         * @return The updated {@link BlobContainerItemProperties}.
         */
        BlobContainerItemProperties setBlobLevelImmutableStorageEnabled(BlobContainerItemProperties properties,
            Boolean blobLevelImmutableStorageEnabled);
    }

    /**
     * The method called from {@link BlobContainerItemProperties} to set its accessor.
     *
     * @param accessor The accessor.
     */
    public static void setAccessor(final BlobContainerItemPropertiesAccessor accessor) {
        BlobContainerItemPropertiesHelper.accessor = accessor;
    }

    /**
     * Gets whether blob level immutable storage is enabled on the container.
     *
     * @param properties The {@link BlobContainerItemProperties}.
     * @return Whether blob level immutable storage is enabled on the container.
     */
    public static Boolean isBlobLevelImmutableStorageEnabled(BlobContainerItemProperties properties) {
        return getAccessor().isBlobLevelImmutableStorageEnabled(properties);
    }

    /**
     * Sets whether blob level immutable storage is enabled on the container.
     *
     * @param properties The {@link BlobContainerItemProperties}.
     * @param blobLevelImmutableStorageEnabled Whether blob level immutable storage is enabled on the container.
     * @return The updated {@link BlobContainerItemProperties}.
     */
    public static BlobContainerItemProperties setBlobLevelImmutableStorageEnabled(
        BlobContainerItemProperties properties, Boolean blobLevelImmutableStorageEnabled) {
        return getAccessor().setBlobLevelImmutableStorageEnabled(properties, blobLevelImmutableStorageEnabled);
    }

    private static BlobContainerItemPropertiesAccessor getAccessor() {
        // The accessor is registered by BlobContainerItemProperties' static initializer, so if it hasn't been set yet
        // creating an instance forces the class to load and register it.
        if (accessor == null) {
            new BlobContainerItemProperties();
        }

        assert accessor != null;
        return accessor;
    }
}
