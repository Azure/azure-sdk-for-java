// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.blob.models;

import com.azure.core.annotation.Immutable;
import com.azure.storage.blob.implementation.accesshelpers.BlobContainerPropertiesConstructorProxy;
import com.azure.storage.blob.implementation.models.ContainersGetPropertiesHeaders;

import java.time.OffsetDateTime;
import java.util.Map;

/**
 * This class contains the response information returned from the service when getting container properties.
 */
@Immutable
public final class BlobContainerProperties {

    private final Map<String, String> metadata;
    private final String eTag;
    private final OffsetDateTime lastModified;
    private final LeaseDurationType leaseDuration;
    private final LeaseStateType leaseState;
    private final LeaseStatusType leaseStatus;
    private final PublicAccessType blobPublicAccess;
    private final boolean hasImmutabilityPolicy;
    private final boolean hasLegalHold;
    private final String defaultEncryptionScope;
    private final Boolean encryptionScopeOverridePrevented;
    private final Boolean isImmutableStorageWithVersioningEnabled;
    private final Boolean isBlobAccessPointContainer;
    private final String blobAccessPointConfigurationName;
    private final String blobAccessPointConfigurationUniqueId;

    static {
        BlobContainerPropertiesConstructorProxy.setAccessor(BlobContainerProperties::new);
    }

    /**
     * Constructs a {@link BlobContainerProperties}.
     *
     * @param metadata Metadata associated with the container.
     * @param eTag ETag of the container.
     * @param lastModified Datetime when the container was last modified.
     * @param leaseDuration Type of the lease on the container.
     * @param leaseState State of the lease on the container.
     * @param leaseStatus Status of the lease on the container.
     * @param blobPublicAccess Public access status for the container.
     * @param hasImmutabilityPolicy Flag indicating if the container has an immutability policy set on it.
     * @param hasLegalHold Flag indicating if the container has a legal hold.
     */
    public BlobContainerProperties(final Map<String, String> metadata, final String eTag,
        final OffsetDateTime lastModified, final LeaseDurationType leaseDuration, final LeaseStateType leaseState,
        final LeaseStatusType leaseStatus, final PublicAccessType blobPublicAccess, final boolean hasImmutabilityPolicy,
        final boolean hasLegalHold) {
        this(metadata, eTag, lastModified, leaseDuration, leaseState, leaseStatus, blobPublicAccess,
            hasImmutabilityPolicy, hasLegalHold, null, false);
    }

    /**
     * Constructs a {@link BlobContainerProperties}.
     *
     * @param metadata Metadata associated with the container.
     * @param eTag ETag of the container.
     * @param lastModified Datetime when the container was last modified.
     * @param leaseDuration Type of the lease on the container.
     * @param leaseState State of the lease on the container.
     * @param leaseStatus Status of the lease on the container.
     * @param blobPublicAccess Public access status for the container.
     * @param hasImmutabilityPolicy Flag indicating if the container has an immutability policy set on it.
     * @param hasLegalHold Flag indicating if the container has a legal hold.
     * @param defaultEncryptionScope The container's default encryption scope to encrypt blobs with.
     * @param encryptionScopeOverridePrevented Whether or not a container's default encryption scope can be overridden
     */
    public BlobContainerProperties(final Map<String, String> metadata, final String eTag,
        final OffsetDateTime lastModified, final LeaseDurationType leaseDuration, final LeaseStateType leaseState,
        final LeaseStatusType leaseStatus, final PublicAccessType blobPublicAccess, final boolean hasImmutabilityPolicy,
        final boolean hasLegalHold, final String defaultEncryptionScope,
        final Boolean encryptionScopeOverridePrevented) {
        this(metadata, eTag, lastModified, leaseDuration, leaseState, leaseStatus, blobPublicAccess,
            hasImmutabilityPolicy, hasLegalHold, defaultEncryptionScope, encryptionScopeOverridePrevented, null);
    }

    /**
     * Constructs a {@link BlobContainerProperties}.
     *
     * @param metadata Metadata associated with the container.
     * @param eTag ETag of the container.
     * @param lastModified Datetime when the container was last modified.
     * @param leaseDuration Type of the lease on the container.
     * @param leaseState State of the lease on the container.
     * @param leaseStatus Status of the lease on the container.
     * @param blobPublicAccess Public access status for the container.
     * @param hasImmutabilityPolicy Flag indicating if the container has an immutability policy set on it.
     * @param hasLegalHold Flag indicating if the container has a legal hold.
     * @param defaultEncryptionScope The container's default encryption scope to encrypt blobs with.
     * @param encryptionScopeOverridePrevented Whether or not a container's default encryption scope can be overridden
     * @param isImmutableStorageWithVersioningEnabled Whether or not immutable storage with versioning is enabled on
     *                                                this container.
     */
    public BlobContainerProperties(final Map<String, String> metadata, final String eTag,
        final OffsetDateTime lastModified, final LeaseDurationType leaseDuration, final LeaseStateType leaseState,
        final LeaseStatusType leaseStatus, final PublicAccessType blobPublicAccess, final boolean hasImmutabilityPolicy,
        final boolean hasLegalHold, final String defaultEncryptionScope, final Boolean encryptionScopeOverridePrevented,
        final Boolean isImmutableStorageWithVersioningEnabled) {
        this.metadata = metadata;
        this.eTag = eTag;
        this.lastModified = lastModified;
        this.leaseDuration = leaseDuration;
        this.leaseState = leaseState;
        this.leaseStatus = leaseStatus;
        this.blobPublicAccess = blobPublicAccess;
        this.hasImmutabilityPolicy = hasImmutabilityPolicy;
        this.hasLegalHold = hasLegalHold;
        this.defaultEncryptionScope = defaultEncryptionScope;
        this.encryptionScopeOverridePrevented = encryptionScopeOverridePrevented;
        this.isImmutableStorageWithVersioningEnabled = isImmutableStorageWithVersioningEnabled;
        this.isBlobAccessPointContainer = null;
        this.blobAccessPointConfigurationName = null;
        this.blobAccessPointConfigurationUniqueId = null;
    }

    private BlobContainerProperties(ContainersGetPropertiesHeaders hd) {
        this.metadata = hd.getXMsMeta();
        this.eTag = hd.getETag();
        this.lastModified = hd.getLastModified();
        this.leaseDuration = hd.getXMsLeaseDuration();
        this.leaseState = hd.getXMsLeaseState();
        this.leaseStatus = hd.getXMsLeaseStatus();
        this.blobPublicAccess = hd.getXMsBlobPublicAccess();
        this.hasImmutabilityPolicy = Boolean.TRUE.equals(hd.isXMsHasImmutabilityPolicy());
        this.hasLegalHold = Boolean.TRUE.equals(hd.isXMsHasLegalHold());
        this.defaultEncryptionScope = hd.getXMsDefaultEncryptionScope();
        this.encryptionScopeOverridePrevented = hd.isXMsDenyEncryptionScopeOverride();
        this.isImmutableStorageWithVersioningEnabled = hd.isXMsImmutableStorageWithVersioningEnabled();
        this.isBlobAccessPointContainer = hd.isXMsIsBlobAccessPointContainer();
        this.blobAccessPointConfigurationName = hd.getXMsBlobAccessPointConfigurationName();
        this.blobAccessPointConfigurationUniqueId = hd.getXMsBlobAccessPointConfigurationUniqueId();
    }

    /**
     * Gets the metadata associated with the container.
     *
     * @return the metadata associated with the container
     */
    public Map<String, String> getMetadata() {
        return metadata;
    }

    /**
     * Gets the eTag of the container.
     *
     * @return the eTag of the container
     */
    public String getETag() {
        return eTag;
    }

    /**
     * Gets the time the container was last modified.
     *
     * @return the time the container was last modified
     */
    public OffsetDateTime getLastModified() {
        return lastModified;
    }

    /**
     * Gets the type of lease on the container.
     *
     * @return the type of lease on the container
     */
    public LeaseDurationType getLeaseDuration() {
        return leaseDuration;
    }

    /**
     * Gets the lease state of the container.
     *
     * @return the lease state of the container
     */
    public LeaseStateType getLeaseState() {
        return leaseState;
    }

    /**
     * Gets the lease status of the container.
     *
     * @return the lease status of the container
     */
    public LeaseStatusType getLeaseStatus() {
        return leaseStatus;
    }

    /**
     * Gets the access type for the container.
     *
     * @return the access type for the container
     */
    public PublicAccessType getBlobPublicAccess() {
        return blobPublicAccess;
    }

    /**
     * Gets the immutability status for the container.
     *
     * @return the immutability status for the container
     */
    public boolean hasImmutabilityPolicy() {
        return hasImmutabilityPolicy;
    }

    /**
     * Gets the legal hold status for the container.
     *
     * @return the legal hold status for the container
     */
    public boolean hasLegalHold() {
        return hasLegalHold;
    }

    /**
     * Gets the container's default encryption scope.
     *
     * @return the container's default encryption scope
     */
    public String getDefaultEncryptionScope() {
        return defaultEncryptionScope;
    }

    /**
     * Gets the container's deny encryption scope override property.
     *
     * @return the container's deny encryption scope override property.
     */
    public Boolean isEncryptionScopeOverridePrevented() {
        return encryptionScopeOverridePrevented;
    }

    /**
     * Gets whether immutable storage with versioning is enabled on this container.
     *
     * @return Whether immutable storage with versioning is enabled on this container.
     */
    public Boolean isImmutableStorageWithVersioningEnabled() {
        return isImmutableStorageWithVersioningEnabled;
    }

    /**
     * Gets whether this is a Blob Access Point container.
     *
     * @return Whether this is a Blob Access Point container, or {@code null} for ordinary containers.
     */
    public Boolean isBlobAccessPointContainer() {
        return isBlobAccessPointContainer;
    }

    /**
     * Gets the name of the Blob Access Point configuration bound to the container.
     *
     * @return The name of the Blob Access Point configuration bound to the container, or {@code null} for ordinary
     * containers.
     */
    public String getBlobAccessPointConfigurationName() {
        return blobAccessPointConfigurationName;
    }

    /**
     * Gets the unique ID of the Blob Access Point configuration bound to the container.
     *
     * @return The unique ID of the Blob Access Point configuration bound to the container, or {@code null} for
     * ordinary containers.
     */
    public String getBlobAccessPointConfigurationUniqueId() {
        return blobAccessPointConfigurationUniqueId;
    }
}
