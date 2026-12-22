// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.core.annotation;

import java.lang.annotation.Retention;
import java.lang.annotation.Target;

import static java.lang.annotation.ElementType.METHOD;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

/**
 * HTTP PATCH method annotation describing the parameterized request URL to a REST endpoint for resource update.
 *
 * <p>
 * The required value can be a relative URL template or an absolute URL, and may include query parameters. An absolute
 * URL must start with a protocol or a parameterized segment (otherwise the parse cannot tell if it's absolute or
 * relative).
 * </p>
 *
 * <p>If the value starts with {@code ?}, its query parameters are added to the endpoint URL without adding a path
 * segment.</p>
 *
 * <p>
 * <strong>Example 1: Relative path segments</strong>
 * </p>
 *
 * <pre>
 * {@literal @}Patch("subscriptions/{subscriptionId}/resourceGroups/{resourceGroupName}/providers/
 * Microsoft.Compute/virtualMachines/{vmName}")
 * VirtualMachine patch(@PathParam("resourceGroupName") String rgName, @PathParam("vmName") String
 * vmName, @PathParam("subscriptionId") String subscriptionId, @BodyParam VirtualMachineUpdateParameters
 * updateParameters); </pre>
 *
 * <p>
 * <strong>Example 2: Absolute path segment</strong>
 * </p>
 *
 * <pre>
 * {@literal @}Patch({vaultBaseUrl}/secrets/{secretName})
 * Secret patch(@PathParam("vaultBaseUrl" encoded = true) String vaultBaseUrl, @PathParam("secretName") String
 * secretName, @BodyParam SecretUpdateParameters updateParameters); </pre>
 */
@Retention(RUNTIME)
@Target(METHOD)
public @interface Patch {
    /**
     * Gets the parameterized request URL of the annotated method. The value can be a relative URL template, an absolute
     * URL, or a query string beginning with {@code ?}.
     *
     * @return The parameterized request URL of the annotated method.
     */
    String value();
}
