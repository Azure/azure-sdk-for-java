// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.file.datalake.options;

import com.azure.core.annotation.Fluent;
import com.azure.storage.file.datalake.models.PublicAccessType;

import java.util.Map;

/**
 * Extended options that may be passed when creating a file system.
 */
@Fluent
public final class DataLakeFileSystemCreateOptions {
    private Map<String, String> metadata;
    private PublicAccessType publicAccessType;
    private String blobAccessPointConfigurationName;
    private String blobAccessPointConfigurationUniqueId;

    /**
     * Creates a new instance of {@link DataLakeFileSystemCreateOptions}.
     */
    public DataLakeFileSystemCreateOptions() {
    }

    /**
     * Gets the metadata to associate with the file system.
     *
     * @return The metadata to associate with the file system.
     */
    public Map<String, String> getMetadata() {
        return metadata;
    }

    /**
     * Sets the metadata to associate with the file system.
     *
     * @param metadata Metadata to associate with the file system. If there is leading or trailing whitespace in any
     * metadata key or value, it must be removed or encoded.
     * @return The updated options.
     */
    public DataLakeFileSystemCreateOptions setMetadata(Map<String, String> metadata) {
        this.metadata = metadata;
        return this;
    }

    /**
     * Gets how the data in this file system is available to the public.
     *
     * @return The public access type for the file system.
     */
    public PublicAccessType getPublicAccessType() {
        return publicAccessType;
    }

    /**
     * Sets how the data in this file system is available to the public. See the x-ms-blob-public-access header in the
     * Azure Docs for more information. Pass null for no public access.
     *
     * @param publicAccessType The public access type for the file system.
     * @return The updated options.
     */
    public DataLakeFileSystemCreateOptions setPublicAccessType(PublicAccessType publicAccessType) {
        this.publicAccessType = publicAccessType;
        return this;
    }

    /**
     * Gets the name of the Blob Access Point configuration to bind to the file system at creation.
     *
     * @return The name of the Blob Access Point configuration to bind to the file system.
     */
    public String getBlobAccessPointConfigurationName() {
        return blobAccessPointConfigurationName;
    }

    /**
     * Sets the name of the Blob Access Point configuration to bind to the file system at creation. If the unique ID is
     * not set, the service resolves and stores it. The binding cannot be changed after the file system is created.
     *
     * @param blobAccessPointConfigurationName The name of the Blob Access Point configuration to bind to the file
     * system.
     * @return The updated options.
     */
    public DataLakeFileSystemCreateOptions
        setBlobAccessPointConfigurationName(String blobAccessPointConfigurationName) {
        this.blobAccessPointConfigurationName = blobAccessPointConfigurationName;
        return this;
    }

    /**
     * Gets the unique ID of the Blob Access Point configuration to bind to the file system at creation.
     *
     * @return The unique ID of the Blob Access Point configuration to bind to the file system.
     */
    public String getBlobAccessPointConfigurationUniqueId() {
        return blobAccessPointConfigurationUniqueId;
    }

    /**
     * Sets the unique ID of the Blob Access Point configuration to bind to the file system at creation. When set along
     * with {@link #setBlobAccessPointConfigurationName(String) the configuration name}, the service validates that
     * both identify the same configuration.
     *
     * @param blobAccessPointConfigurationUniqueId The unique ID of the Blob Access Point configuration to bind to the
     * file system.
     * @return The updated options.
     */
    public DataLakeFileSystemCreateOptions
        setBlobAccessPointConfigurationUniqueId(String blobAccessPointConfigurationUniqueId) {
        this.blobAccessPointConfigurationUniqueId = blobAccessPointConfigurationUniqueId;
        return this;
    }
}
