// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.spring.cloud.autoconfigure.implementation.jms;

import com.azure.core.credential.TokenCredential;
import com.azure.identity.extensions.implementation.credential.TokenCredentialProviderOptions;
import com.azure.identity.extensions.implementation.credential.provider.TokenCredentialProvider;
import com.azure.servicebus.jms.ServiceBusJmsConnectionFactory;
import com.azure.servicebus.jms.ServiceBusJmsConnectionFactorySettings;
import com.azure.spring.cloud.autoconfigure.implementation.jms.properties.AzureServiceBusJmsProperties;
import com.azure.spring.cloud.autoconfigure.jms.AzureServiceBusJmsConnectionFactoryCustomizer;
import com.azure.spring.cloud.autoconfigure.jms.AzureServiceBusJmsConnectionFactoryFactory;
import org.springframework.util.Assert;
import org.springframework.util.StringUtils;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.regex.Pattern;

import static com.azure.spring.cloud.autoconfigure.implementation.util.SpringPasswordlessPropertiesUtils.enhancePasswordlessProperties;

class ServiceBusJmsConnectionFactoryProvider {
    private static final String DESERIALIZATION_PREFIX = AzureServiceBusJmsProperties.PREFIX + ".deserialization.";
    private static final String JAVA_IDENTIFIER
        = "\\p{javaJavaIdentifierStart}[\\p{javaJavaIdentifierPart}&&[^\\p{javaIdentifierIgnorable}]]*";
    private static final Pattern JAVA_NAME = Pattern.compile(JAVA_IDENTIFIER + "(\\." + JAVA_IDENTIFIER + ")*");

    private final AzureServiceBusJmsProperties properties;
    private final List<AzureServiceBusJmsConnectionFactoryCustomizer> factoryCustomizers;
    private final boolean passwordlessEnabled;
    private String hostName;
    private TokenCredentialProvider tokenCredentialProvider;

    ServiceBusJmsConnectionFactoryProvider(
        AzureServiceBusJmsProperties properties,
        List<AzureServiceBusJmsConnectionFactoryCustomizer> factoryCustomizers) {
        Assert.notNull(properties, "Properties must not be null");
        this.properties = properties;
        this.factoryCustomizers = (factoryCustomizers != null) ? factoryCustomizers : Collections.emptyList();
        this.passwordlessEnabled = properties.isPasswordlessEnabled();
    }

    ServiceBusJmsConnectionFactory createDefaultServiceBusJmsConnectionFactory() {
        ServiceBusJmsConnectionFactorySettings settings = createConnectionFactorySettings();
        if (!passwordlessEnabled) {
            return new ServiceBusJmsConnectionFactory(properties.getConnectionString(), settings);
        }

        initializePasswordlessStateIfNeeded();
        Assert.state(tokenCredentialProvider != null, "TokenCredentialProvider must not be null when passwordless is enabled");
        Assert.state(hostName != null, "Host name must not be null when passwordless is enabled");
        TokenCredential tokenCredential = tokenCredentialProvider.get();
        Assert.notNull(tokenCredential, "TokenCredentialProvider must provide a non-null TokenCredential");
        return new ServiceBusJmsConnectionFactory(tokenCredential, hostName, settings);
    }

    private ServiceBusJmsConnectionFactorySettings createConnectionFactorySettings() {
        AzureServiceBusJmsProperties.Deserialization deserialization = this.properties.getDeserialization();
        Map<String, String> options = new HashMap<>();
        // An explicit empty allow list overrides Qpid's permissive JVM default.
        options.put("jms.deserializationPolicy.allowList",
            validatedDeserializationList(deserialization.getAllowList(), "allow-list", false));
        if (!deserialization.getDenyList().isEmpty()) {
            options.put("jms.deserializationPolicy.denyList",
                validatedDeserializationList(deserialization.getDenyList(), "deny-list", true));
        }
        return new ServiceBusJmsConnectionFactorySettings(options);
    }

    private static String validatedDeserializationList(List<String> entries, String property, boolean allowWildcard) {
        for (int i = 0; i < entries.size(); i++) {
            String entry = entries.get(i);
            if (allowWildcard && "*".equals(entry)) {
                continue;
            }
            if (entry == null || !JAVA_NAME.matcher(entry).matches()) {
                throw new IllegalArgumentException("Invalid entry at '" + DESERIALIZATION_PREFIX + property + "[" + i
                    + "]': expected a Java class or package name" + (allowWildcard ? " or '*'" : "") + ".");
            }
        }
        return String.join(",", entries);
    }

    private synchronized void initializePasswordlessStateIfNeeded() {
        if (tokenCredentialProvider != null && hostName != null) {
            return;
        }

        hostName = properties.getNamespace()
            + "."
            + properties.getProfile().getEnvironment().getServiceBusDomainName();

        Properties passwordlessProperties = properties.toPasswordlessProperties();
        enhancePasswordlessProperties(
            AzureServiceBusJmsProperties.PREFIX,
            properties,
            passwordlessProperties);

        tokenCredentialProvider = TokenCredentialProvider.createDefault(
            new TokenCredentialProviderOptions(passwordlessProperties));
    }

    ServiceBusJmsConnectionFactory createConnectionFactory(
        AzureServiceBusJmsConnectionFactoryFactory instanceFactory) {
        Assert.notNull(instanceFactory, "AzureServiceBusJmsConnectionFactoryFactory must not be null");
        ServiceBusJmsConnectionFactory factory = createConnectionFactoryInstance(instanceFactory);
        Assert.notNull(
            factory,
            "AzureServiceBusJmsConnectionFactoryFactory must create a non-null ServiceBusJmsConnectionFactory");
        setClientId(factory);
        setPrefetchPolicy(factory);
        customize(factory);
        return factory;
    }

    private <T extends ServiceBusJmsConnectionFactory> void setClientId(T factory) {
        if (StringUtils.hasText(this.properties.getTopicClientId())) {
            factory.setClientId(this.properties.getTopicClientId());
        }
    }

    private <T extends ServiceBusJmsConnectionFactory> void setPrefetchPolicy(T factory) {
        AzureServiceBusJmsProperties.PrefetchPolicy prefetchProperties = this.properties.getPrefetchPolicy();
        factory.getSettings().getConfigurationOptions().put("jms.prefetchPolicy.durableTopicPrefetch",
            String.valueOf(prefetchProperties.getDurableTopicPrefetch()));
        factory.getSettings().getConfigurationOptions().put("jms.prefetchPolicy.queueBrowserPrefetch",
            String.valueOf(prefetchProperties.getQueueBrowserPrefetch()));
        factory.getSettings().getConfigurationOptions().put("jms.prefetchPolicy.queuePrefetch",
            String.valueOf(prefetchProperties.getQueuePrefetch()));
        factory.getSettings().getConfigurationOptions().put("jms.prefetchPolicy.topicPrefetch",
            String.valueOf(prefetchProperties.getTopicPrefetch()));
    }

    private ServiceBusJmsConnectionFactory createConnectionFactoryInstance(
        AzureServiceBusJmsConnectionFactoryFactory instanceFactory) {
        return instanceFactory.createServiceBusJmsConnectionFactory();
    }

    private void customize(ServiceBusJmsConnectionFactory connectionFactory) {
        for (AzureServiceBusJmsConnectionFactoryCustomizer factoryCustomizer : this.factoryCustomizers) {
            factoryCustomizer.customize(connectionFactory);
        }
    }
}
