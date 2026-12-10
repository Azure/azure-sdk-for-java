// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.blob.implementation.util;

import reactor.core.publisher.Mono;

/**
 * Internal contract for session credential acquisition and lifecycle management.
 * <p>
 * The session authentication policy decides which requests are eligible for a session and only asks the cache for
 * those.
 */
abstract class SessionCache {
    abstract Mono<SessionCredential> getSessionAsync(SessionRequestContext context);

    SessionCredential getSession(SessionRequestContext context) {
        return getSessionAsync(context).block();
    }

    abstract boolean invalidateSession(SessionRequestContext context, SessionCredential credential);

    abstract void refreshSession(SessionRequestContext context);
}
