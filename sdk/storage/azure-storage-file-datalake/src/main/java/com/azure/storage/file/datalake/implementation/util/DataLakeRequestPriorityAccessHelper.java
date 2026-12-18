// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.file.datalake.implementation.util;

import com.azure.storage.file.datalake.DataLakeFileSystemAsyncClient;
import com.azure.storage.file.datalake.DataLakeFileSystemClient;
import com.azure.storage.file.datalake.DataLakePathAsyncClient;
import com.azure.storage.file.datalake.DataLakePathClient;

/**
 * Provides internal access to the default request priority configured on a Data Lake client, which is not part of the
 * public API.
 */
public final class DataLakeRequestPriorityAccessHelper {
    private static volatile DataLakeRequestPriorityAccessor accessor;

    private DataLakeRequestPriorityAccessHelper() {
    }

    /**
     * Internal bridge implemented by the Data Lake clients.
     */
    public interface DataLakeRequestPriorityAccessor {
        /**
         * Gets the default request priority of a path client.
         *
         * @param client The path client.
         * @return The default request priority, or {@code null} when none is configured.
         */
        Integer getRequestPriority(DataLakePathClient client);

        /**
         * Gets the default request priority of a path client.
         *
         * @param client The path client.
         * @return The default request priority, or {@code null} when none is configured.
         */
        Integer getRequestPriority(DataLakePathAsyncClient client);

        /**
         * Gets the default request priority of a file system client.
         *
         * @param client The file system client.
         * @return The default request priority, or {@code null} when none is configured.
         */
        Integer getRequestPriority(DataLakeFileSystemClient client);

        /**
         * Gets the default request priority of a file system client.
         *
         * @param client The file system client.
         * @return The default request priority, or {@code null} when none is configured.
         */
        Integer getRequestPriority(DataLakeFileSystemAsyncClient client);
    }

    /**
     * Registers the accessor implemented by the Data Lake clients.
     *
     * @param accessor The accessor.
     */
    public static void setAccessor(DataLakeRequestPriorityAccessor accessor) {
        DataLakeRequestPriorityAccessHelper.accessor = accessor;
    }

    /**
     * Gets the default request priority of a path client.
     *
     * @param client The path client.
     * @return The default request priority, or {@code null} when none is configured.
     */
    public static Integer getRequestPriority(DataLakePathClient client) {
        return getAccessor().getRequestPriority(client);
    }

    /**
     * Gets the default request priority of a path client.
     *
     * @param client The path client.
     * @return The default request priority, or {@code null} when none is configured.
     */
    public static Integer getRequestPriority(DataLakePathAsyncClient client) {
        return getAccessor().getRequestPriority(client);
    }

    /**
     * Gets the default request priority of a file system client.
     *
     * @param client The file system client.
     * @return The default request priority, or {@code null} when none is configured.
     */
    public static Integer getRequestPriority(DataLakeFileSystemClient client) {
        return getAccessor().getRequestPriority(client);
    }

    /**
     * Gets the default request priority of a file system client.
     *
     * @param client The file system client.
     * @return The default request priority, or {@code null} when none is configured.
     */
    public static Integer getRequestPriority(DataLakeFileSystemAsyncClient client) {
        return getAccessor().getRequestPriority(client);
    }

    private static DataLakeRequestPriorityAccessor getAccessor() {
        if (accessor == null) {
            // The accessor is registered when the path client class is initialized.
            try {
                Class.forName(DataLakePathAsyncClient.class.getName(), true,
                    DataLakePathAsyncClient.class.getClassLoader());
            } catch (ClassNotFoundException e) {
                throw new IllegalStateException(e);
            }
        }
        return accessor;
    }
}
