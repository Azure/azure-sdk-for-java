// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.blob.options;

import com.azure.core.annotation.Fluent;
import com.azure.storage.blob.models.BlobErrorCode;
import com.azure.storage.blob.models.PublicAccessType;

import java.util.Map;

/**
 * Extended options that may be passed when creating a Blob Container.
 */
@Fluent
public class BlobContainerCreateOptions {
    private Map<String, String> metadata;
    PublicAccessType publicAccessType;
    private String blobAccessPointConfigurationName;
    private String blobAccessPointConfigurationUniqueId;

    /**
     * Creates a new instance of {@link BlobContainerCreateOptions}.
     */
    public BlobContainerCreateOptions() {
    }

    /**
     * Gets the metadata to associate with the blob.
     *
     * @return The metadata to associate with the blob.
     */
    public Map<String, String> getMetadata() {
        return metadata;
    }

    /**
     * Sets the metadata to associate with the blob.
     *
     * @param metadata The metadata to associate with the blob.
     * @return The updated options
     */
    public BlobContainerCreateOptions setMetadata(Map<String, String> metadata) {
        this.metadata = metadata;
        return this;
    }

    /**
     * Gets the public access type associated with the blob.
     *
     * @return The public access type associated with the blob.
     */
    public PublicAccessType getPublicAccessType() {
        return publicAccessType;
    }

    /**
     * Sets the public access type to associate with the blob.
     *
     * @param accessType The public access type to associate with the blob.
     * @return The updated options.
     */
    public BlobContainerCreateOptions setPublicAccessType(PublicAccessType accessType) {
        publicAccessType = accessType;
        return this;
    }

    /**
     * Gets the name of the Blob Access Point configuration to bind to the container at creation.
     *
     * @return The name of the Blob Access Point configuration to bind to the container.
     */
    public String getBlobAccessPointConfigurationName() {
        return blobAccessPointConfigurationName;
    }

    /**
     * Sets the name of the Blob Access Point configuration to bind to the container at creation. Must be set together
     * with {@link #setBlobAccessPointConfigurationUniqueId(String) the configuration's unique ID}; the service rejects a
     * request that sets only one of them with {@link BlobErrorCode#MISSING_REQUIRED_HEADER}, and a name that matches no
     * configuration with {@link BlobErrorCode#BLOB_ACCESS_POINT_CONFIGURATION_NAME_NOT_FOUND}. The binding cannot be
     * changed after the container is created.
     *
     * @param blobAccessPointConfigurationName The name of the Blob Access Point configuration to bind to the
     * container.
     * @return The updated options.
     */
    public BlobContainerCreateOptions setBlobAccessPointConfigurationName(String blobAccessPointConfigurationName) {
        this.blobAccessPointConfigurationName = blobAccessPointConfigurationName;
        return this;
    }

    /**
     * Gets the unique ID of the Blob Access Point configuration to bind to the container at creation.
     *
     * @return The unique ID of the Blob Access Point configuration to bind to the container.
     */
    public String getBlobAccessPointConfigurationUniqueId() {
        return blobAccessPointConfigurationUniqueId;
    }

    /**
     * Sets the unique ID of the Blob Access Point configuration to bind to the container at creation. Must be set
     * together with {@link #setBlobAccessPointConfigurationName(String) the configuration name}; the service validates
     * that both identify the same configuration and rejects a mismatch with
     * {@link BlobErrorCode#BLOB_ACCESS_POINT_CONFIGURATION_UNIQUE_ID_MISMATCH}.
     *
     * @param blobAccessPointConfigurationUniqueId The unique ID of the Blob Access Point configuration to bind to the
     * container.
     * @return The updated options.
     */
    public BlobContainerCreateOptions
        setBlobAccessPointConfigurationUniqueId(String blobAccessPointConfigurationUniqueId) {
        this.blobAccessPointConfigurationUniqueId = blobAccessPointConfigurationUniqueId;
        return this;
    }
}
