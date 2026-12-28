// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.blob.implementation.util;

import com.azure.core.util.Context;
import com.azure.core.util.CoreUtils;
import com.azure.core.util.logging.ClientLogger;
import com.azure.storage.blob.BlobUrlParts;

import java.net.URL;
import java.util.Objects;

/**
 * Describes the request a {@link SessionCredential} is needed for.
 * <p>
 * The session authentication policy creates a context only for requests that are eligible for session
 * authentication. The URL is the request URL as addressed to the account: for a layout-routed request it names the
 * account authority from the {@code Host} header rather than the layout endpoint. The URL is the only description of
 * the resource; values such as the container name are derived from it here, once, so every consumer sees the same
 * value.
 * <p>
 * The context also carries the {@link SessionAcquirer} bound to the requesting client's pipeline and the context of
 * the request, so a cache shared by many clients acquires sessions through the client that asked for them.
 *
 * RESERVED FOR INTERNAL USE.
 */
final class SessionRequestContext {
    private static final ClientLogger LOGGER = new ClientLogger(SessionRequestContext.class);

    private final URL url;
    private final String containerName;
    private final SessionAcquirer acquirer;
    private final Context context;

    /**
     * Creates a new {@link SessionRequestContext}.
     *
     * @param url The URL of the resource to authenticate, as addressed to the account.
     * @param acquirer The session acquirer.
     * @param context The context of the request that triggered session acquisition.
     * @throws IllegalArgumentException if {@code url} does not address a blob container.
     */
    SessionRequestContext(URL url, SessionAcquirer acquirer, Context context) {
        this.url = Objects.requireNonNull(url, "'url' cannot be null.");
        this.containerName = BlobUrlParts.parse(url).getBlobContainerName();
        if (CoreUtils.isNullOrEmpty(containerName)) {
            throw LOGGER.logExceptionAsError(new IllegalArgumentException("'url' must address a blob container."));
        }
        this.acquirer = Objects.requireNonNull(acquirer, "'acquirer' cannot be null.");
        this.context = Objects.requireNonNull(context, "'context' cannot be null.");
    }

    /**
     * Gets the URL of the resource to authenticate, as addressed to the account.
     *
     * @return the resource URL.
     */
    URL getUrl() {
        return url;
    }

    /**
     * Gets the name of the container addressed by {@link #getUrl()}.
     *
     * @return the container name.
     */
    String getContainerName() {
        return containerName;
    }

    /**
     * Gets the acquirer that sends CreateSession requests through the requesting client's pipeline.
     *
     * @return the acquirer.
     */
    SessionAcquirer getAcquirer() {
        return acquirer;
    }

    /**
     * Gets the context of the request that triggered session acquisition.
     *
     * @return the originating request context.
     */
    Context getContext() {
        return context;
    }
}
