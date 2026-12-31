// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.spring.cloud.service.implementation.servicebus.factory;

import com.azure.core.amqp.AmqpRetryOptions;
import com.azure.core.amqp.AmqpTransportType;
import com.azure.core.amqp.ProxyOptions;
import com.azure.core.credential.TokenCredential;
import com.azure.core.util.ClientOptions;
import com.azure.core.util.Configuration;
import com.azure.messaging.servicebus.ServiceBusClientBuilder;
import com.azure.spring.cloud.core.implementation.authentication.AuthenticationScope;
import com.azure.spring.cloud.core.implementation.credential.descriptor.AuthenticationDescriptor;
import com.azure.spring.cloud.core.implementation.credential.descriptor.NamedKeyAuthenticationDescriptor;
import com.azure.spring.cloud.core.implementation.credential.descriptor.SasAuthenticationDescriptor;
import com.azure.spring.cloud.core.implementation.credential.descriptor.TokenAuthenticationDescriptor;
import com.azure.spring.cloud.core.implementation.factory.AbstractAzureAmqpClientBuilderFactory;
import com.azure.spring.cloud.core.implementation.properties.PropertyMapper;
import com.azure.spring.cloud.core.properties.AzureProperties;
import com.azure.spring.cloud.service.implementation.servicebus.properties.ServiceBusClientCommonProperties;
import com.azure.spring.cloud.service.implementation.servicebus.properties.ServiceBusNamespaceProperties;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;

/**
 * Service Bus client builder factory, it builds the {@link ServiceBusClientBuilder}.
 */
public class ServiceBusClientBuilderFactory extends AbstractAzureAmqpClientBuilderFactory<ServiceBusClientBuilder> {

    private final ServiceBusClientCommonProperties clientCommonProperties;
    private final AuthenticationScope authenticationScope;

    /**
     * Create a {@link ServiceBusClientBuilderFactory} instance from the {@link ServiceBusClientCommonProperties}.
     * @param serviceBusProperties the properties common to a receiver, a sender, or a processor.
     */
    public ServiceBusClientBuilderFactory(ServiceBusClientCommonProperties serviceBusProperties) {
        this.clientCommonProperties = serviceBusProperties;
        this.authenticationScope = serviceBusProperties instanceof ServiceBusNamespaceProperties namespaceProperties
            ? Objects.requireNonNull(namespaceProperties.authenticationScope(), "authenticationScope")
            : AuthenticationScope.INHERITED;
    }

    @Override
    protected BiConsumer<ServiceBusClientBuilder, ProxyOptions> consumeProxyOptions() {
        return ServiceBusClientBuilder::proxyOptions;
    }

    @Override
    protected BiConsumer<ServiceBusClientBuilder, AmqpTransportType> consumeAmqpTransportType() {
        return ServiceBusClientBuilder::transportType;
    }

    @Override
    protected BiConsumer<ServiceBusClientBuilder, AmqpRetryOptions> consumeAmqpRetryOptions() {
        return ServiceBusClientBuilder::retryOptions;
    }

    @Override
    protected BiConsumer<ServiceBusClientBuilder, ClientOptions> consumeClientOptions() {
        return ServiceBusClientBuilder::clientOptions;
    }

    @Override
    protected ServiceBusClientBuilder createBuilderInstance() {
        return new ServiceBusClientBuilder();
    }

    @Override
    protected AzureProperties getAzureProperties() {
        return this.clientCommonProperties;
    }

    @Override
    protected List<AuthenticationDescriptor<?>> getAuthenticationDescriptors(ServiceBusClientBuilder builder) {
        return Arrays.asList(
            new NamedKeyAuthenticationDescriptor(builder::credential),
            new SasAuthenticationDescriptor(builder::credential),
            new TokenAuthenticationDescriptor(this.tokenCredentialResolver, builder::credential)
        );
    }

    @Override
    protected void configureService(ServiceBusClientBuilder builder) {
        PropertyMapper mapper = new PropertyMapper();

        mapper.from(this.clientCommonProperties.getFullyQualifiedNamespace()).to(builder::fullyQualifiedNamespace);
        mapper.from(this.clientCommonProperties.getCustomEndpointAddress()).to(builder::customEndpointAddress);
        if (this.clientCommonProperties instanceof ServiceBusNamespaceProperties) {
            mapper.from(((ServiceBusNamespaceProperties) this.clientCommonProperties).getCrossEntityTransactions())
                  .whenTrue()
                  .to(t -> builder.enableCrossEntityTransactions());
        }
    }

    @Override
    protected BiConsumer<ServiceBusClientBuilder, Configuration> consumeConfiguration() {
        return ServiceBusClientBuilder::configuration;
    }

    @Override
    protected void configureCredential(ServiceBusClientBuilder builder) {
        if (authenticationScope != AuthenticationScope.CONNECTION_STRING) {
            super.configureCredential(builder);
        }
    }

    @Override
    protected void configureConnectionString(ServiceBusClientBuilder builder) {
        if (authenticationScope == AuthenticationScope.CONNECTION_STRING) {
            builder.connectionString(clientCommonProperties.getConnectionString());
        } else {
            super.configureConnectionString(builder);
        }
    }

    @Override
    protected void configureDefaultCredential(ServiceBusClientBuilder builder) {
        if (authenticationScope != AuthenticationScope.CONNECTION_STRING) {
            super.configureDefaultCredential(builder);
        }
    }

    @Override
    protected BiConsumer<ServiceBusClientBuilder, TokenCredential> consumeDefaultTokenCredential() {
        return authenticationScope == AuthenticationScope.INHERITED
            ? (builder, tokenCredential) -> builder.credential(clientCommonProperties.getFullyQualifiedNamespace(),
                tokenCredential)
            : (builder, tokenCredential) -> rejectFallback();
    }

    @Override
    protected BiConsumer<ServiceBusClientBuilder, String> consumeConnectionString() {
        return authenticationScope == AuthenticationScope.SERVICE_CREDENTIAL
            ? (builder, connectionString) -> rejectFallback() : ServiceBusClientBuilder::connectionString;
    }

    private static void rejectFallback() {
        throw new IllegalStateException("The configured spring.cloud.azure.servicebus authentication could not be resolved.");
    }
}
