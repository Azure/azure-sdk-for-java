// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.spring.cloud.autoconfigure.implementation.servicebus.properties;

import com.azure.spring.cloud.autoconfigure.implementation.context.properties.AzureGlobalProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.service.connection.ConnectionDetails;
import org.springframework.boot.context.properties.bind.BindResult;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;
import org.springframework.util.StringUtils;

@ConditionalOnClass(ConnectionDetails.class)
@ConditionalOnBean(AzureServiceBusConnectionDetails.class)
class ConfigurationWithConnectionDetailsBean {

    private final Environment environment;
    private final AzureGlobalProperties globalProperties;
    private final AzureServiceBusConnectionDetails connectionDetails;

    ConfigurationWithConnectionDetailsBean(
        Environment environment,
        AzureGlobalProperties globalProperties,
        AzureServiceBusConnectionDetails connectionDetails) {
        this.environment = environment;
        this.globalProperties = globalProperties;
        this.connectionDetails = connectionDetails;
    }

    @Bean
    AzureServiceBusProperties azureServiceBusProperties() {
        Binder binder = Binder.get(environment);
        String connectionString = connectionDetails.getConnectionString();
        AzureServiceBusProperties propertiesLoadFromGlobalProperties =
            AzureServiceBusPropertiesConfiguration.loadDefaults(globalProperties, binder, StringUtils.hasText(connectionString));
        BindResult<AzureServiceBusProperties> bindResult = binder
            .bind(AzureServiceBusProperties.PREFIX, Bindable.ofInstance(propertiesLoadFromGlobalProperties));
        AzureServiceBusProperties properties = bindResult.isBound() ? bindResult.get()
            : propertiesLoadFromGlobalProperties;
        properties.setConnectionString(connectionString);
        properties.setNamespace(null);
        return properties;
    }

}
