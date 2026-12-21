// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.blob.implementation.util;

import reactor.core.publisher.Mono;

/**
 * Internal contract for session credential acquisition and lifecycle management.
 * <p>
 * The session authentication policy decides which requests are eligible for a session and only asks the cache for
 * those. {@link #getSessionAsync(SessionRequestContext)} has three outcomes:
 * <ul>
 *     <li>A session credential: the policy signs and sends the request with session authentication.</li>
 *     <li>Empty: no session is available for this request, and the policy sends it with bearer authentication.</li>
 *     <li>An error: the policy propagates the error to the caller.</li>
 * </ul>
 */
abstract class SessionCache {
    abstract Mono<SessionCredential> getSessionAsync(SessionRequestContext context);

    /**
     * Gets a session synchronously, with the same outcomes as {@link #getSessionAsync(SessionRequestContext)}.
     *
     * @param context The request-scoped session parameters.
     * @return The session credential, or {@code null} when no session is available.
     */
    SessionCredential getSession(SessionRequestContext context) {
        return getSessionAsync(context).block();
    }

    abstract boolean invalidateSession(SessionRequestContext context, SessionCredential credential);

    abstract void refreshSession(SessionRequestContext context);
}
