// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.spring.cloud.autoconfigure.implementation.servicebus.properties;

import com.azure.spring.cloud.autoconfigure.implementation.context.properties.AzureGlobalProperties;
import com.azure.spring.cloud.autoconfigure.implementation.properties.core.authentication.TokenCredentialConfigurationProperties;
import com.azure.spring.cloud.autoconfigure.implementation.properties.utils.AzureGlobalPropertiesUtils;
import com.azure.spring.cloud.core.implementation.authentication.AuthenticationScope;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.context.annotation.Import;
import org.springframework.util.StringUtils;

import static com.azure.spring.cloud.autoconfigure.implementation.servicebus.properties.AzureServiceBusProperties.PREFIX;

@Import({
    ConfigurationWithConnectionDetailsBean.class,
    ConfigurationWithoutConnectionDetailsBean.class,
})
@EnableConfigurationProperties
public class AzureServiceBusPropertiesConfiguration {

    static AzureServiceBusProperties loadDefaults(AzureGlobalProperties global, Binder binder,
        boolean localConnectionString) {
        String credentialPrefix = PREFIX + ".credential";
        TokenCredentialConfigurationProperties local = binder
            .bind(credentialPrefix, TokenCredentialConfigurationProperties.class)
            .orElseGet(TokenCredentialConfigurationProperties::new);
        Boolean localManagedIdentity = binder.bind(credentialPrefix + ".managed-identity-enabled", Boolean.class)
            .orElse(null);
        TokenCredentialConfigurationProperties inherited = global.getCredential();
        boolean localClientId = StringUtils.hasText(local.getClientId());
        boolean localTokenOptions = hasOtherTokenCredentialOptions(local);
        boolean inheritedManagedIdentity = inherited.isManagedIdentityEnabled()
            && !hasOtherTokenCredentialOptions(inherited);
        boolean inheritManagedIdentityMode = !localConnectionString && localManagedIdentity == null && localClientId
            && !localTokenOptions && inheritedManagedIdentity;

        AuthenticationScope scope;
        if (local.isManagedIdentityEnabled() || localTokenOptions || inheritManagedIdentityMode) {
            scope = AuthenticationScope.SERVICE_CREDENTIAL;
        } else if (localConnectionString) {
            scope = AuthenticationScope.CONNECTION_STRING;
        } else if (localClientId || (Boolean.FALSE.equals(localManagedIdentity) && inherited.isManagedIdentityEnabled())) {
            scope = AuthenticationScope.SERVICE_CREDENTIAL;
        } else {
            scope = AuthenticationScope.INHERITED;
        }

        boolean inheritCredential = scope == AuthenticationScope.INHERITED;
        AzureServiceBusProperties properties =
            AzureGlobalPropertiesUtils.loadProperties(global, new AzureServiceBusProperties(), inheritCredential);
        properties.setAuthenticationScope(scope);

        // A service client ID can specialize the global managed-identity mode without inheriting another identity.
        if (inheritManagedIdentityMode) {
            properties.getCredential().setManagedIdentityEnabled(true);
        } else if (local.isManagedIdentityEnabled() && local.getClientId() == null && !localTokenOptions
            && inheritedManagedIdentity) {
            properties.getCredential().setClientId(inherited.getClientId());
        }
        return properties;
    }

    private static boolean hasOtherTokenCredentialOptions(TokenCredentialConfigurationProperties options) {
        return StringUtils.hasText(options.getTokenCredentialBeanName()) || StringUtils.hasText(options.getClientSecret())
            || StringUtils.hasText(options.getClientCertificatePath())
            || StringUtils.hasText(options.getClientCertificatePassword()) || StringUtils.hasText(options.getUsername())
            || StringUtils.hasText(options.getPassword());
    }
}
