// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.spring.cloud.service.implementation.servicebus.properties;

import com.azure.spring.cloud.core.implementation.authentication.AuthenticationScope;

/**
 * Azure Service Bus related properties.
 */
public interface ServiceBusNamespaceProperties extends ServiceBusClientCommonProperties {

    Boolean getCrossEntityTransactions();

    /**
     * Returns the authentication scope selected for this namespace.
     * @return the selected scope, or {@link AuthenticationScope#INHERITED} when the default resolution should be used
     */
    default AuthenticationScope authenticationScope() {
        return AuthenticationScope.INHERITED;
    }

}
