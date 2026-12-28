// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.blob.changefeed.models;

import com.azure.core.util.ExpandableStringEnum;

import java.util.Collection;

/**
 * This class represents the different BlobChangefeedEventTypes.
 */
public final class BlobChangefeedEventType extends ExpandableStringEnum<BlobChangefeedEventType> {

    /**
     * Static value BlobCreated for BlobChangefeedEventType.
     */
    public static final BlobChangefeedEventType BLOB_CREATED = fromString("BlobCreated");

    /**
     * Static value BlobDeleted for BlobChangefeedEventType.
     */
    public static final BlobChangefeedEventType BLOB_DELETED = fromString("BlobDeleted");

    /**
     * Static value UnspecifiedEventType for BlobChangefeedEventType.
     */
    public static final BlobChangefeedEventType UNSPECIFIED_EVENT_TYPE = fromString("UnspecifiedEventType");

    /**
     * Static value BlobPropertiesUpdated for BlobChangefeedEventType.
     */
    public static final BlobChangefeedEventType BLOB_PROPERTIES_UPDATED = fromString("BlobPropertiesUpdated");

    /**
     * Static value BlobSnapshotCreated for BlobChangefeedEventType.
     */
    public static final BlobChangefeedEventType BLOB_SNAPSHOT_CREATED = fromString("BlobSnapshotCreated");

    /**
     * Static value Control for BlobChangefeedEventType.
     */
    public static final BlobChangefeedEventType CONTROL = fromString("Control");

    /**
     * Static value BlobTierChanged for BlobChangefeedEventType.
     */
    public static final BlobChangefeedEventType BLOB_TIER_CHANGED = fromString("BlobTierChanged");

    /**
     * Static value BlobAsyncOperationInitiated for BlobChangefeedEventType.
     */
    public static final BlobChangefeedEventType BLOB_ASYNC_OPERATION_INITIATED
        = fromString("BlobAsyncOperationInitiated");

    /**
     * Static value RestorePointMarkerCreated for BlobChangefeedEventType.
     */
    public static final BlobChangefeedEventType RESTORE_POINT_MARKER_CREATED = fromString("RestorePointMarkerCreated");

    /**
     * Static value AppendBlobDataUpdated for BlobChangefeedEventType.
     */
    public static final BlobChangefeedEventType APPEND_BLOB_DATA_UPDATED = fromString("AppendBlobDataUpdated");

    /**
     * Static value BlobLastAccessTimeUpdated for BlobChangefeedEventType.
     */
    public static final BlobChangefeedEventType BLOB_LAST_ACCESS_TIME_UPDATED = fromString("BlobLastAccessTimeUpdated");

    /**
     * Static value ContainerCreated for BlobChangefeedEventType.
     */
    public static final BlobChangefeedEventType CONTAINER_CREATED = fromString("ContainerCreated");

    /**
     * Static value ContainerDeleted for BlobChangefeedEventType.
     */
    public static final BlobChangefeedEventType CONTAINER_DELETED = fromString("ContainerDeleted");

    /**
     * Static value ContainerPropertiesUpdated for BlobChangefeedEventType.
     */
    public static final BlobChangefeedEventType CONTAINER_PROPERTIES_UPDATED = fromString("ContainerPropertiesUpdated");

    /**
     * Creates a new instance of {@link BlobChangefeedEventType} with no string value.
     *
     * @deprecated Please use {@link #fromString(String)} to create an instance of BlobChangefeedEventType.
     */
    @Deprecated
    public BlobChangefeedEventType() {
    }

    /**
     * Creates or finds a BlobChangefeedEventType from its string representation.
     *
     * @param name a name to look for.
     * @return the corresponding BlobChangefeedEventType.
     */
    public static BlobChangefeedEventType fromString(String name) {
        return fromString(name, BlobChangefeedEventType.class);
    }

    /**
     * Gets known BlobChangefeedEventType values.
     *
     * @return known BlobChangefeedEventType values.
     */
    public static Collection<BlobChangefeedEventType> values() {
        return values(BlobChangefeedEventType.class);
    }
}
