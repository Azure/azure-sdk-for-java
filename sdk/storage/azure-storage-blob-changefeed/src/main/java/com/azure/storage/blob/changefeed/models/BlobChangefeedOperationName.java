// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.blob.changefeed.models;

import com.azure.core.util.ExpandableStringEnum;

import java.util.Collection;

/**
 * This class represents the storage operation that triggered a {@link BlobChangefeedEvent}.
 */
public final class BlobChangefeedOperationName extends ExpandableStringEnum<BlobChangefeedOperationName> {

    /**
     * Static value UnspecifiedApi for BlobChangefeedOperationName.
     */
    public static final BlobChangefeedOperationName UNSPECIFIED_API = fromString("UnspecifiedApi");

    /**
     * Static value PutBlob for BlobChangefeedOperationName.
     */
    public static final BlobChangefeedOperationName PUT_BLOB = fromString("PutBlob");

    /**
     * Static value PutBlockList for BlobChangefeedOperationName.
     */
    public static final BlobChangefeedOperationName PUT_BLOCK_LIST = fromString("PutBlockList");

    /**
     * Static value CopyBlob for BlobChangefeedOperationName.
     */
    public static final BlobChangefeedOperationName COPY_BLOB = fromString("CopyBlob");

    /**
     * Static value DeleteBlob for BlobChangefeedOperationName.
     */
    public static final BlobChangefeedOperationName DELETE_BLOB = fromString("DeleteBlob");

    /**
     * Static value SetBlobMetadata for BlobChangefeedOperationName.
     */
    public static final BlobChangefeedOperationName SET_BLOB_METADATA = fromString("SetBlobMetadata");

    /**
     * Static value ControlEvent for BlobChangefeedOperationName.
     */
    public static final BlobChangefeedOperationName CONTROL_EVENT = fromString("ControlEvent");

    /**
     * Static value UndeleteBlob for BlobChangefeedOperationName.
     */
    public static final BlobChangefeedOperationName UNDELETE_BLOB = fromString("UndeleteBlob");

    /**
     * Static value SetBlobProperties for BlobChangefeedOperationName.
     */
    public static final BlobChangefeedOperationName SET_BLOB_PROPERTIES = fromString("SetBlobProperties");

    /**
     * Static value SnapshotBlob for BlobChangefeedOperationName.
     */
    public static final BlobChangefeedOperationName SNAPSHOT_BLOB = fromString("SnapshotBlob");

    /**
     * Static value SetBlobTier for BlobChangefeedOperationName.
     */
    public static final BlobChangefeedOperationName SET_BLOB_TIER = fromString("SetBlobTier");

    /**
     * Static value AbortCopyBlob for BlobChangefeedOperationName.
     */
    public static final BlobChangefeedOperationName ABORT_COPY_BLOB = fromString("AbortCopyBlob");

    /**
     * Static value SetBlobTags for BlobChangefeedOperationName.
     */
    public static final BlobChangefeedOperationName SET_BLOB_TAGS = fromString("SetBlobTags");

    /**
     * Static value CreateRestorePointMarker for BlobChangefeedOperationName.
     */
    public static final BlobChangefeedOperationName CREATE_RESTORE_POINT_MARKER
        = fromString("CreateRestorePointMarker");

    /**
     * Static value AppendBlock for BlobChangefeedOperationName.
     */
    public static final BlobChangefeedOperationName APPEND_BLOCK = fromString("AppendBlock");

    /**
     * Static value UpdateLastAccessTime for BlobChangefeedOperationName.
     */
    public static final BlobChangefeedOperationName UPDATE_LAST_ACCESS_TIME = fromString("UpdateLastAccessTime");

    /**
     * Static value CreateContainer for BlobChangefeedOperationName.
     */
    public static final BlobChangefeedOperationName CREATE_CONTAINER = fromString("CreateContainer");

    /**
     * Static value DeleteContainer for BlobChangefeedOperationName.
     */
    public static final BlobChangefeedOperationName DELETE_CONTAINER = fromString("DeleteContainer");

    /**
     * Static value RestoreContainer for BlobChangefeedOperationName.
     */
    public static final BlobChangefeedOperationName RESTORE_CONTAINER = fromString("RestoreContainer");

    /**
     * Static value SetContainerMetadata for BlobChangefeedOperationName.
     */
    public static final BlobChangefeedOperationName SET_CONTAINER_METADATA = fromString("SetContainerMetadata");

    /**
     * Creates a new instance of {@link BlobChangefeedOperationName} with no string value.
     *
     * @deprecated Please use {@link #fromString(String)} to create an instance of BlobChangefeedOperationName.
     */
    @Deprecated
    public BlobChangefeedOperationName() {
    }

    /**
     * Creates or finds a BlobChangefeedOperationName from its string representation.
     *
     * @param name a name to look for.
     * @return the corresponding BlobChangefeedOperationName.
     */
    public static BlobChangefeedOperationName fromString(String name) {
        return fromString(name, BlobChangefeedOperationName.class);
    }

    /**
     * Gets known BlobChangefeedOperationName values.
     *
     * @return known BlobChangefeedOperationName values.
     */
    public static Collection<BlobChangefeedOperationName> values() {
        return values(BlobChangefeedOperationName.class);
    }
}
