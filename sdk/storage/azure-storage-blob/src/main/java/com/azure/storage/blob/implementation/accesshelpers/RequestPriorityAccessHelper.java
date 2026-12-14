// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.blob.implementation.accesshelpers;

import com.azure.storage.blob.BlobContainerAsyncClient;
import com.azure.storage.blob.BlobContainerClient;
import com.azure.storage.blob.BlobServiceAsyncClient;
import com.azure.storage.blob.BlobServiceClient;
import com.azure.storage.blob.specialized.BlobAsyncClientBase;
import com.azure.storage.blob.specialized.BlobClientBase;

/**
 * Provides internal access to the default request priority configured on a client, which is not part of the public API.
 */
public final class RequestPriorityAccessHelper {
    private static volatile ServiceAndContainerClientAccessor serviceAndContainerClientAccessor;
    private static volatile BlobClientAccessor blobClientAccessor;

    private RequestPriorityAccessHelper() {
    }

    /**
     * Internal bridge implemented by the service and container clients.
     */
    public interface ServiceAndContainerClientAccessor {
        /**
         * Gets the default request priority of a container client.
         *
         * @param client The container client.
         * @return The default request priority, or {@code null} when none is configured.
         */
        Integer getRequestPriority(BlobContainerClient client);

        /**
         * Gets the default request priority of a container client.
         *
         * @param client The container client.
         * @return The default request priority, or {@code null} when none is configured.
         */
        Integer getRequestPriority(BlobContainerAsyncClient client);

        /**
         * Gets the default request priority of a service client.
         *
         * @param client The service client.
         * @return The default request priority, or {@code null} when none is configured.
         */
        Integer getRequestPriority(BlobServiceClient client);

        /**
         * Gets the default request priority of a service client.
         *
         * @param client The service client.
         * @return The default request priority, or {@code null} when none is configured.
         */
        Integer getRequestPriority(BlobServiceAsyncClient client);
    }

    /**
     * Internal bridge implemented by the blob clients.
     */
    public interface BlobClientAccessor {
        /**
         * Gets the default request priority of a blob client.
         *
         * @param client The blob client.
         * @return The default request priority, or {@code null} when none is configured.
         */
        Integer getRequestPriority(BlobClientBase client);

        /**
         * Gets the default request priority of a blob client.
         *
         * @param client The blob client.
         * @return The default request priority, or {@code null} when none is configured.
         */
        Integer getRequestPriority(BlobAsyncClientBase client);
    }

    /**
     * Registers the accessor implemented by the service and container clients.
     *
     * @param accessor The accessor.
     */
    public static void setServiceAndContainerClientAccessor(ServiceAndContainerClientAccessor accessor) {
        serviceAndContainerClientAccessor = accessor;
    }

    /**
     * Registers the accessor implemented by the blob clients.
     *
     * @param accessor The accessor.
     */
    public static void setBlobClientAccessor(BlobClientAccessor accessor) {
        blobClientAccessor = accessor;
    }

    /**
     * Gets the default request priority of a container client.
     *
     * @param client The container client.
     * @return The default request priority, or {@code null} when none is configured.
     */
    public static Integer getRequestPriority(BlobContainerClient client) {
        return getServiceAndContainerClientAccessor().getRequestPriority(client);
    }

    /**
     * Gets the default request priority of a container client.
     *
     * @param client The container client.
     * @return The default request priority, or {@code null} when none is configured.
     */
    public static Integer getRequestPriority(BlobContainerAsyncClient client) {
        return getServiceAndContainerClientAccessor().getRequestPriority(client);
    }

    /**
     * Gets the default request priority of a service client.
     *
     * @param client The service client.
     * @return The default request priority, or {@code null} when none is configured.
     */
    public static Integer getRequestPriority(BlobServiceClient client) {
        return getServiceAndContainerClientAccessor().getRequestPriority(client);
    }

    /**
     * Gets the default request priority of a service client.
     *
     * @param client The service client.
     * @return The default request priority, or {@code null} when none is configured.
     */
    public static Integer getRequestPriority(BlobServiceAsyncClient client) {
        return getServiceAndContainerClientAccessor().getRequestPriority(client);
    }

    /**
     * Gets the default request priority of a blob client.
     *
     * @param client The blob client.
     * @return The default request priority, or {@code null} when none is configured.
     */
    public static Integer getRequestPriority(BlobClientBase client) {
        return getBlobClientAccessor().getRequestPriority(client);
    }

    /**
     * Gets the default request priority of a blob client.
     *
     * @param client The blob client.
     * @return The default request priority, or {@code null} when none is configured.
     */
    public static Integer getRequestPriority(BlobAsyncClientBase client) {
        return getBlobClientAccessor().getRequestPriority(client);
    }

    private static ServiceAndContainerClientAccessor getServiceAndContainerClientAccessor() {
        if (serviceAndContainerClientAccessor == null) {
            // The accessor is registered when the container client class is initialized.
            initialize(BlobContainerAsyncClient.class);
        }
        return serviceAndContainerClientAccessor;
    }

    private static BlobClientAccessor getBlobClientAccessor() {
        if (blobClientAccessor == null) {
            // The accessor is registered when the blob client class is initialized.
            initialize(BlobAsyncClientBase.class);
        }
        return blobClientAccessor;
    }

    private static void initialize(Class<?> clazz) {
        try {
            Class.forName(clazz.getName(), true, clazz.getClassLoader());
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException(e);
        }
    }
}
