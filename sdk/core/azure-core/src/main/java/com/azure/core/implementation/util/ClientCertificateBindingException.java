// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.core.implementation.util;

/**
 * The error for a request that wasn't sent because it couldn't go over a TLS connection that presents the client
 * certificate its access token is bound to. Sending the request again would fail the same way, so
 * {@link com.azure.core.http.policy.RetryPolicy} doesn't retry it.
 */
public final class ClientCertificateBindingException extends IllegalStateException {
    /**
     * Creates a {@link ClientCertificateBindingException}.
     *
     * @param message The error message.
     */
    public ClientCertificateBindingException(String message) {
        super(message);
    }
}
