// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.blob.implementation.accesshelpers;

import com.azure.storage.blob.implementation.models.ContainersGetPropertiesHeaders;
import com.azure.storage.blob.models.BlobContainerProperties;

/**
 * Helper class to access private values of {@link BlobContainerProperties} across package boundaries.
 */
public final class BlobContainerPropertiesConstructorProxy {
    private static BlobContainerPropertiesConstructorAccessor accessor;

    private BlobContainerPropertiesConstructorProxy() {
    }

    /**
     * Interface defining the methods that access non-public APIs of a {@link BlobContainerProperties} instance.
     */
    public interface BlobContainerPropertiesConstructorAccessor {
        /**
         * Creates a new instance of {@link BlobContainerProperties} from the headers of a get properties response.
         *
         * @param headers The get container properties response headers.
         * @return A new instance of {@link BlobContainerProperties}.
         */
        BlobContainerProperties create(ContainersGetPropertiesHeaders headers);
    }

    /**
     * The method called from the static initializer of {@link BlobContainerProperties} to set its accessor.
     *
     * @param accessor The {@link BlobContainerProperties} accessor.
     */
    public static void setAccessor(final BlobContainerPropertiesConstructorAccessor accessor) {
        BlobContainerPropertiesConstructorProxy.accessor = accessor;
    }

    /**
     * Creates a new instance of {@link BlobContainerProperties} from the headers of a get properties response.
     *
     * @param headers The get container properties response headers.
     * @return A new instance of {@link BlobContainerProperties}.
     */
    public static BlobContainerProperties create(ContainersGetPropertiesHeaders headers) {
        // The accessor is set by the static initializer of BlobContainerProperties, so if it hasn't been set yet this
        // throwaway instance triggers that initializer.
        if (accessor == null) {
            new BlobContainerProperties(null, null, null, null, null, null, null, false, false);
        }

        assert accessor != null;
        return accessor.create(headers);
    }
}
