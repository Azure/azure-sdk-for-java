// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.blob.changefeed.implementation.models;

import com.azure.storage.blob.changefeed.models.BlobChangefeedPropertyChange;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * This class contains properties of a BlobChangefeedPropertyChange.
 */
public class InternalBlobChangefeedPropertyChange implements BlobChangefeedPropertyChange {

    private final String propertyName;
    private final String oldValue;
    private final String newValue;

    /**
     * Constructs a {@link InternalBlobChangefeedPropertyChange}.
     *
     * @param propertyName The property name.
     * @param oldValue The old value.
     * @param newValue The new value.
     */
    public InternalBlobChangefeedPropertyChange(String propertyName, String oldValue, String newValue) {
        this.propertyName = propertyName;
        this.oldValue = oldValue;
        this.newValue = newValue;
    }

    static Map<String, BlobChangefeedPropertyChange> fromRecord(Object u) {
        Map<?, ?> updatedProperties = ChangefeedTypeValidator.nullOr("blobPropertiesUpdated", u, Map.class);
        if (updatedProperties == null) {
            return null;
        }

        Map<String, BlobChangefeedPropertyChange> result = new LinkedHashMap<>();
        for (Map.Entry<?, ?> entry : updatedProperties.entrySet()) {
            String propertyName
                = ChangefeedTypeValidator.nullOr("blobPropertiesUpdated key", entry.getKey(), String.class);
            Map<?, ?> change = ChangefeedTypeValidator.nullOr(propertyName, entry.getValue(), Map.class);
            if (change == null) {
                continue;
            }
            result.put(propertyName,
                new InternalBlobChangefeedPropertyChange(propertyName,
                    ChangefeedTypeValidator.nullOr("previous", change.get("previous"), String.class),
                    ChangefeedTypeValidator.nullOr("current", change.get("current"), String.class)));
        }
        return Collections.unmodifiableMap(result);
    }

    @Override
    public String getPropertyName() {
        return propertyName;
    }

    @Override
    public String getOldValue() {
        return oldValue;
    }

    @Override
    public String getNewValue() {
        return newValue;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof InternalBlobChangefeedPropertyChange)) {
            return false;
        }
        InternalBlobChangefeedPropertyChange that = (InternalBlobChangefeedPropertyChange) o;
        return Objects.equals(propertyName, that.propertyName)
            && Objects.equals(oldValue, that.oldValue)
            && Objects.equals(newValue, that.newValue);
    }

    @Override
    public int hashCode() {
        return Objects.hash(propertyName, oldValue, newValue);
    }

    @Override
    public String toString() {
        return "BlobChangefeedPropertyChange{" + "propertyName='" + propertyName + '\'' + ", oldValue='" + oldValue
            + '\'' + ", newValue='" + newValue + '\'' + '}';
    }
}
