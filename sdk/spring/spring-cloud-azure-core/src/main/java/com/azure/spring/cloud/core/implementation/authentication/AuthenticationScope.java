// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.spring.cloud.core.implementation.authentication;

/**
 * Indicates whether an Azure service inherits the default authentication behavior or selects an explicit method.
 *
 * @since 7.7.0
 */
public enum AuthenticationScope {
    /** Use the default credential resolution and fallback. */
    INHERITED,
    /** Use the service credential without falling back to another authentication method. */
    SERVICE_CREDENTIAL,
    /** Use the explicitly supplied connection string without resolving another credential. */
    CONNECTION_STRING
}
