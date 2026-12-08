// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.blob.changefeed.implementation.models;

import com.azure.storage.blob.changefeed.models.BlobChangefeedTagsChange;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * This class contains properties of a BlobChangefeedTagsChange.
 */
final class InternalBlobChangefeedTagsChange implements BlobChangefeedTagsChange {

    private final Map<String, String> oldTags;
    private final Map<String, String> newTags;

    /**
     * Constructs a {@link InternalBlobChangefeedTagsChange}.
     *
     * @param oldTags The old tags.
     * @param newTags The new tags.
     */
    private InternalBlobChangefeedTagsChange(Map<String, String> oldTags, Map<String, String> newTags) {
        this.oldTags = oldTags == null ? null : Collections.unmodifiableMap(new LinkedHashMap<>(oldTags));
        this.newTags = newTags == null ? null : Collections.unmodifiableMap(new LinkedHashMap<>(newTags));
    }

    static InternalBlobChangefeedTagsChange fromRecord(Object t) {
        Map<?, ?> tagsUpdated = ChangefeedTypeValidator.nullOr("blobTagsUpdated", t, Map.class);
        if (tagsUpdated == null) {
            return null;
        }

        return new InternalBlobChangefeedTagsChange(toTags("previous", tagsUpdated.get("previous")),
            toTags("current", tagsUpdated.get("current")));
    }

    private static Map<String, String> toTags(String name, Object t) {
        Map<?, ?> tags = ChangefeedTypeValidator.nullOr(name, t, Map.class);
        if (tags == null) {
            return null;
        }

        Map<String, String> result = new LinkedHashMap<>();
        for (Map.Entry<?, ?> entry : tags.entrySet()) {
            result.put(ChangefeedTypeValidator.nullOr(name + " key", entry.getKey(), String.class),
                ChangefeedTypeValidator.nullOr(name + " value", entry.getValue(), String.class));
        }
        return result;
    }

    @Override
    public Map<String, String> getOldTags() {
        return oldTags;
    }

    @Override
    public Map<String, String> getNewTags() {
        return newTags;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof InternalBlobChangefeedTagsChange)) {
            return false;
        }
        InternalBlobChangefeedTagsChange that = (InternalBlobChangefeedTagsChange) o;
        return Objects.equals(oldTags, that.oldTags) && Objects.equals(newTags, that.newTags);
    }

    @Override
    public int hashCode() {
        return Objects.hash(oldTags, newTags);
    }

    @Override
    public String toString() {
        return "BlobChangefeedTagsChange{" + "oldTags=" + oldTags + ", newTags=" + newTags + '}';
    }
}
