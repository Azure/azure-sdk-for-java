// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.spring.cloud.autoconfigure.implementation.servicebus.properties;

import com.azure.core.amqp.AmqpTransportType;
import com.azure.core.management.AzureEnvironment;
import com.azure.spring.cloud.autoconfigure.implementation.context.properties.AzureGlobalProperties;
import com.azure.spring.cloud.autoconfigure.implementation.properties.utils.AzureGlobalPropertiesUtils;
import com.azure.spring.cloud.core.implementation.authentication.AuthenticationScope;
import com.azure.spring.cloud.core.properties.profile.AzureEnvironmentProperties;
import com.azure.spring.cloud.core.provider.AzureProfileOptionsProvider;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;

import java.util.Map;

import static com.azure.spring.cloud.core.provider.AzureProfileOptionsProvider.CloudType.AZURE_CHINA;
import static com.azure.spring.cloud.core.provider.AzureProfileOptionsProvider.CloudType.AZURE_US_GOVERNMENT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;

class AzureServiceBusPropertiesTest {

    @Test
    void withoutAnAuthenticationSelectionInheritsGlobalDefaults() {
        AzureGlobalProperties global = new AzureGlobalProperties();
        global.getCredential().setManagedIdentityEnabled(true);
        global.getProfile().setCloudType(AZURE_US_GOVERNMENT);
        Binder binder = new Binder(new MapConfigurationPropertySource());

        AzureServiceBusProperties properties = AzureServiceBusPropertiesConfiguration.loadDefaults(global, binder, false);

        assertTrue(properties.getCredential().isManagedIdentityEnabled());
        assertEquals(AZURE_US_GOVERNMENT, properties.getProfile().getCloudType());
    }

    @Test
    void explicitConnectionStringScopeKeepsOnlyNonCredentialDefaults() {
        AzureGlobalProperties global = new AzureGlobalProperties();
        global.getCredential().setTokenCredentialBeanName("default-credential");
        global.getProfile().setCloudType(AZURE_US_GOVERNMENT);
        Binder binder = new Binder(new MapConfigurationPropertySource());

        AzureServiceBusProperties properties = AzureServiceBusPropertiesConfiguration.loadDefaults(global, binder, true);

        assertNull(properties.getCredential().getTokenCredentialBeanName());
        assertEquals(AZURE_US_GOVERNMENT, properties.getProfile().getCloudType());
        assertEquals("default-credential", global.getCredential().getTokenCredentialBeanName());
    }

    @Test
    void loadingNonCredentialDefaultsDoesNotReadOrReplaceCredentials() {
        AzureGlobalProperties global = spy(new AzureGlobalProperties());
        global.getProfile().setCloudType(AZURE_US_GOVERNMENT);
        AzureServiceBusProperties properties = new AzureServiceBusProperties();
        properties.getCredential().setTokenCredentialBeanName("service-credential");

        AzureGlobalPropertiesUtils.loadProperties(global, properties, false);

        verify(global, never()).getCredential();
        assertEquals("service-credential", properties.getCredential().getTokenCredentialBeanName());
        assertEquals(AZURE_US_GOVERNMENT, properties.getProfile().getCloudType());
    }

    @Test
    void serviceClientIdCanKeepTheInheritedManagedIdentityMode() {
        AzureGlobalProperties global = new AzureGlobalProperties();
        global.getCredential().setManagedIdentityEnabled(true);
        Binder binder = new Binder(new MapConfigurationPropertySource(
            Map.of(AzureServiceBusProperties.PREFIX + ".credential.client-id", "service-client")));

        AzureServiceBusProperties defaults = AzureServiceBusPropertiesConfiguration.loadDefaults(global, binder, false);
        AzureServiceBusProperties properties =
            binder.bind(AzureServiceBusProperties.PREFIX, Bindable.ofInstance(defaults)).get();

        assertEquals(AuthenticationScope.SERVICE_CREDENTIAL, properties.authenticationScope());
        assertTrue(properties.getCredential().isManagedIdentityEnabled());
        assertEquals("service-client", properties.getCredential().getClientId());
    }

    @Test
    void defaultAmqpTransportTypeIsNull() {
        AzureServiceBusProperties serviceBusProperties = new AzureServiceBusProperties();

        AzureServiceBusProperties.Producer producer = serviceBusProperties.buildProducerProperties();
        AzureServiceBusProperties.Consumer consumer = serviceBusProperties.buildConsumerProperties();
        AzureServiceBusProperties.Processor processor = serviceBusProperties.buildProcessorProperties();

        assertNull(serviceBusProperties.getClient().getTransportType());
        assertNull(producer.getClient().getTransportType());
        assertNull(consumer.getClient().getTransportType());
        assertNull(processor.getClient().getTransportType());
    }

    @Test
    void defaultProfileCloudTypeIsNull() {
        AzureServiceBusProperties serviceBusProperties = new AzureServiceBusProperties();

        AzureServiceBusProperties.Producer producer = serviceBusProperties.buildProducerProperties();
        AzureServiceBusProperties.Consumer consumer = serviceBusProperties.buildConsumerProperties();
        AzureServiceBusProperties.Processor processor = serviceBusProperties.buildProcessorProperties();

        assertNull(serviceBusProperties.getProfile().getCloudType());
        assertNull(producer.getProfile().getCloudType());
        assertNull(consumer.getProfile().getCloudType());
        assertNull(processor.getProfile().getCloudType());
    }

    @Test
    void defaultDomainNameIsNull() {
        AzureServiceBusProperties serviceBusProperties = new AzureServiceBusProperties();

        AzureServiceBusProperties.Producer producer = serviceBusProperties.buildProducerProperties();
        AzureServiceBusProperties.Consumer consumer = serviceBusProperties.buildConsumerProperties();
        AzureServiceBusProperties.Processor processor = serviceBusProperties.buildProcessorProperties();

        assertNull(serviceBusProperties.getDomainName());
        assertNull(producer.getDomainName());
        assertNull(consumer.getDomainName());
        assertNull(processor.getDomainName());
    }

    @Test
    void getDomainNameFromCloud() {
        AzureServiceBusProperties serviceBusProperties = new AzureServiceBusProperties();
        serviceBusProperties.getProfile().setCloudType(AZURE_CHINA);
        assertEquals(AzureEnvironmentProperties.AZURE_CHINA.getServiceBusDomainName(),
                serviceBusProperties.getDomainName());
    }

    @Test
    void domainNameOverrideCloud() {
        AzureServiceBusProperties serviceBusProperties = new AzureServiceBusProperties();
        serviceBusProperties.setDomainName(AzureEnvironmentProperties.AZURE_US_GOVERNMENT.getServiceBusDomainName());
        serviceBusProperties.getProfile().setCloudType(AZURE_CHINA);
        assertEquals(AzureEnvironmentProperties.AZURE_US_GOVERNMENT.getServiceBusDomainName(),
                serviceBusProperties.getDomainName());
    }

    @Test
    void childrenWillInheritParent() {
        AzureServiceBusProperties serviceBusProperties = new AzureServiceBusProperties();

        serviceBusProperties.getClient().setTransportType(AmqpTransportType.AMQP_WEB_SOCKETS);
        serviceBusProperties.getProfile().setCloudType(AZURE_US_GOVERNMENT);
        String customEndpoint = "https://custom.endpoint.test";
        serviceBusProperties.setCustomEndpointAddress(customEndpoint);

        AzureServiceBusProperties.Producer producer = serviceBusProperties.buildProducerProperties();
        AzureServiceBusProperties.Consumer consumer = serviceBusProperties.buildConsumerProperties();
        AzureServiceBusProperties.Processor processor = serviceBusProperties.buildProcessorProperties();

        assertEquals(AZURE_US_GOVERNMENT, producer.getProfile().getCloudType());
        assertEquals(AzureEnvironment.AZURE_US_GOVERNMENT.getActiveDirectoryEndpoint(),
            producer.getProfile().getEnvironment().getActiveDirectoryEndpoint());
        assertEquals(AmqpTransportType.AMQP_WEB_SOCKETS, producer.getClient().getTransportType());
        assertEquals(customEndpoint, producer.getCustomEndpointAddress());

        assertEquals(AZURE_US_GOVERNMENT, consumer.getProfile().getCloudType());
        assertEquals(AzureEnvironment.AZURE_US_GOVERNMENT.getActiveDirectoryEndpoint(),
            consumer.getProfile().getEnvironment().getActiveDirectoryEndpoint());
        assertEquals(AmqpTransportType.AMQP_WEB_SOCKETS, consumer.getClient().getTransportType());
        assertEquals(customEndpoint, consumer.getCustomEndpointAddress());

        assertEquals(AZURE_US_GOVERNMENT, processor.getProfile().getCloudType());
        assertEquals(AzureEnvironment.AZURE_US_GOVERNMENT.getActiveDirectoryEndpoint(),
            processor.getProfile().getEnvironment().getActiveDirectoryEndpoint());
        assertEquals(AmqpTransportType.AMQP_WEB_SOCKETS, processor.getClient().getTransportType());
        assertEquals(customEndpoint, processor.getCustomEndpointAddress());
    }

    @Test
    void buildProducerPropertiesUseParent() {
        AzureServiceBusProperties serviceBusProperties = new AzureServiceBusProperties();
        serviceBusProperties.getProfile().setCloudType(AZURE_US_GOVERNMENT);
        serviceBusProperties.setDomainName("parent-domain");
        serviceBusProperties.getClient().setTransportType(AmqpTransportType.AMQP);

        AzureServiceBusProperties.Producer producer = serviceBusProperties.buildProducerProperties();
        assertEquals(AZURE_US_GOVERNMENT, producer.getProfile().getCloudType());
        assertEquals(AzureEnvironment.AZURE_US_GOVERNMENT.getActiveDirectoryEndpoint(),
            producer.getProfile().getEnvironment().getActiveDirectoryEndpoint());
        assertEquals("parent-domain", producer.getDomainName());
        assertEquals(AmqpTransportType.AMQP, producer.getClient().getTransportType());
    }

    @Test
    void buildProducerPropertiesUseChild() {
        AzureServiceBusProperties serviceBusProperties = new AzureServiceBusProperties();
        serviceBusProperties.getProfile().setCloudType(AZURE_US_GOVERNMENT);
        serviceBusProperties.setDomainName("parent-domain");
        serviceBusProperties.getClient().setTransportType(AmqpTransportType.AMQP);

        AzureServiceBusProperties.Producer producerProperties = serviceBusProperties.getProducer();
        producerProperties.setDomainName("child-domain");
        producerProperties.getProfile().setCloudType(AZURE_CHINA);
        producerProperties.getClient().setTransportType(AmqpTransportType.AMQP_WEB_SOCKETS);

        AzureServiceBusProperties.Producer producer = serviceBusProperties.buildProducerProperties();
        assertEquals(AZURE_CHINA, producer.getProfile().getCloudType());
        assertEquals(AzureEnvironment.AZURE_CHINA.getActiveDirectoryEndpoint(),
            producer.getProfile().getEnvironment().getActiveDirectoryEndpoint());
        assertEquals("child-domain", producer.getDomainName());
        assertEquals(AmqpTransportType.AMQP_WEB_SOCKETS, producer.getClient().getTransportType());
    }

    @Test
    void buildConsumerPropertiesUseParent() {
        AzureServiceBusProperties serviceBusProperties = new AzureServiceBusProperties();
        serviceBusProperties.getProfile().setCloudType(AZURE_US_GOVERNMENT);
        serviceBusProperties.setDomainName("parent-domain");
        serviceBusProperties.getClient().setTransportType(AmqpTransportType.AMQP);

        AzureServiceBusProperties.Consumer consumer = serviceBusProperties.buildConsumerProperties();
        assertEquals(AZURE_US_GOVERNMENT, consumer.getProfile().getCloudType());
        assertEquals(AzureEnvironment.AZURE_US_GOVERNMENT.getActiveDirectoryEndpoint(),
            consumer.getProfile().getEnvironment().getActiveDirectoryEndpoint());
        assertEquals("parent-domain", consumer.getDomainName());
        assertEquals(AmqpTransportType.AMQP, consumer.getClient().getTransportType());
    }

    @Test
    void buildConsumerPropertiesUseChild() {
        AzureServiceBusProperties serviceBusProperties = new AzureServiceBusProperties();
        serviceBusProperties.getProfile().setCloudType(AZURE_US_GOVERNMENT);
        serviceBusProperties.setDomainName("parent-domain");
        serviceBusProperties.getClient().setTransportType(AmqpTransportType.AMQP);

        AzureServiceBusProperties.Consumer consumerProperties = serviceBusProperties.getConsumer();
        consumerProperties.setDomainName("child-domain");
        consumerProperties.getProfile().setCloudType(AZURE_CHINA);
        consumerProperties.getClient().setTransportType(AmqpTransportType.AMQP_WEB_SOCKETS);

        AzureServiceBusProperties.Consumer consumer = serviceBusProperties.buildConsumerProperties();
        assertEquals(AzureProfileOptionsProvider.CloudType.AZURE_CHINA, consumer.getProfile().getCloudType());
        assertEquals(AzureEnvironment.AZURE_CHINA.getActiveDirectoryEndpoint(),
            consumer.getProfile().getEnvironment().getActiveDirectoryEndpoint());
        assertEquals("child-domain", consumer.getDomainName());
        assertEquals(AmqpTransportType.AMQP_WEB_SOCKETS, consumer.getClient().getTransportType());
    }

    @Test
    void buildProcessorPropertiesUseParent() {
        AzureServiceBusProperties serviceBusProperties = new AzureServiceBusProperties();
        serviceBusProperties.getProfile().setCloudType(AZURE_US_GOVERNMENT);
        serviceBusProperties.setDomainName("parent-domain");
        serviceBusProperties.getClient().setTransportType(AmqpTransportType.AMQP);

        AzureServiceBusProperties.Processor processor = serviceBusProperties.buildProcessorProperties();
        assertEquals(AZURE_US_GOVERNMENT, processor.getProfile().getCloudType());
        assertEquals(AzureEnvironment.AZURE_US_GOVERNMENT.getActiveDirectoryEndpoint(),
            processor.getProfile().getEnvironment().getActiveDirectoryEndpoint());
        assertEquals("parent-domain", processor.getDomainName());
    }

    @Test
    void buildProcessorPropertiesUseChild() {
        AzureServiceBusProperties serviceBusProperties = new AzureServiceBusProperties();
        serviceBusProperties.getProfile().setCloudType(AZURE_US_GOVERNMENT);
        serviceBusProperties.setDomainName("parent-domain");
        serviceBusProperties.getClient().setTransportType(AmqpTransportType.AMQP);

        AzureServiceBusProperties.Processor processorProperties = serviceBusProperties.getProcessor();
        processorProperties.getProfile().setCloudType(AZURE_CHINA);
        processorProperties.setDomainName("child-domain");
        processorProperties.getClient().setTransportType(AmqpTransportType.AMQP_WEB_SOCKETS);

        AzureServiceBusProperties.Processor processor = serviceBusProperties.buildProcessorProperties();
        assertEquals(AZURE_CHINA, processor.getProfile().getCloudType());
        assertEquals(AzureEnvironment.AZURE_CHINA.getActiveDirectoryEndpoint(),
            processor.getProfile().getEnvironment().getActiveDirectoryEndpoint());
        assertEquals("child-domain", processor.getDomainName());
        assertEquals(AmqpTransportType.AMQP_WEB_SOCKETS, processor.getClient().getTransportType());
    }
}
