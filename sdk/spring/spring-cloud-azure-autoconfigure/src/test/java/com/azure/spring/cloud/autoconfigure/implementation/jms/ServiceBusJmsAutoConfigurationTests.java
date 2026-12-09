// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.spring.cloud.autoconfigure.implementation.jms;

import com.azure.core.credential.AccessToken;
import com.azure.identity.extensions.implementation.credential.provider.TokenCredentialProvider;
import com.azure.servicebus.jms.ServiceBusJmsConnectionFactory;
import com.azure.spring.cloud.autoconfigure.implementation.context.properties.AzureGlobalProperties;
import com.azure.spring.cloud.autoconfigure.implementation.jms.properties.AzureServiceBusJmsProperties;
import com.azure.spring.cloud.core.provider.connectionstring.StaticConnectionStringProvider;
import com.azure.spring.cloud.core.service.AzureServiceType;
import jakarta.jms.ConnectionFactory;
import jakarta.jms.Session;
import org.apache.qpid.jms.JmsConnectionFactory;
import org.apache.qpid.jms.policy.JmsDefaultDeserializationPolicy;
import org.apache.qpid.jms.policy.JmsDeserializationPolicy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.messaginghub.pooled.jms.JmsPoolConnectionFactory;
import org.mockito.MockedStatic;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.jms.autoconfigure.DefaultJmsListenerContainerFactoryConfigurer;
import org.springframework.boot.jms.autoconfigure.JmsAutoConfiguration;
import org.springframework.boot.jms.autoconfigure.JmsProperties;
import org.springframework.boot.test.context.FilteredClassLoader;
import org.springframework.boot.test.context.assertj.AssertableApplicationContext;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jms.config.DefaultJmsListenerContainerFactory;
import org.springframework.jms.config.JmsListenerEndpoint;
import org.springframework.jms.connection.CachingConnectionFactory;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.jms.listener.DefaultMessageListenerContainer;
import org.springframework.test.util.ReflectionTestUtils;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.time.Duration;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Date;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

class ServiceBusJmsAutoConfigurationTests {

    static final String CONNECTION_STRING = "Endpoint=sb://host/;SharedAccessKeyName=sasKeyName;"
        + "SharedAccessKey=sasKey";

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
        .withBean(AzureGlobalProperties.class, AzureGlobalProperties::new)
        .withConfiguration(AutoConfigurations.of(
            JmsAutoConfiguration.class,
            ServiceBusJmsAutoConfiguration.class));

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    @ResourceLock(Resources.SYSTEM_PROPERTIES)
    void rejectsUnlistedObjectTypesByDefault(boolean passwordless) {
        TokenCredentialProvider provider = mock(TokenCredentialProvider.class);
        when(provider.get()).thenReturn(request -> Mono.just(
            new AccessToken("test-token", OffsetDateTime.now().plusHours(1))));
        try (MockedStatic<TokenCredentialProvider> providers = mockStatic(TokenCredentialProvider.class)) {
            providers.when(() -> TokenCredentialProvider.createDefault(any())).thenReturn(provider);
            this.contextRunner
                .withPropertyValues(
                    "spring.jms.servicebus.pricing-tier=premium",
                    "spring.jms.servicebus.connection-string=" + CONNECTION_STRING,
                    "spring.jms.servicebus.passwordless-enabled=" + passwordless,
                    "spring.jms.servicebus.namespace=test-namespace")
                .withSystemProperties(
                    JmsDefaultDeserializationPolicy.ALLOWLIST_PROPERTY + "=*",
                    JmsDefaultDeserializationPolicy.DENYLIST_PROPERTY + "=")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    CachingConnectionFactory templateFactory
                        = (CachingConnectionFactory) context.getBean(JmsTemplate.class).getConnectionFactory();
                    assertThat(deserializationPolicy(templateFactory.getTargetConnectionFactory())
                        .isTrustedType(null, UUID.class)).as("template rejects an unlisted type").isFalse();
                    for (String bean : new String[] {"jmsListenerContainerFactory", "topicJmsListenerContainerFactory"}) {
                        DefaultMessageListenerContainer container = context.getBean(bean, DefaultJmsListenerContainerFactory.class)
                            .createListenerContainer(mock(JmsListenerEndpoint.class));
                        assertThat(deserializationPolicy(container.getConnectionFactory()).isTrustedType(null, UUID.class))
                            .as("%s rejects an unlisted type", bean).isFalse();
                    }
                });
        }
    }

    @Test
    void appliesDeserializationEntriesAddedProgrammatically() {
        AzureServiceBusJmsProperties properties = new AzureServiceBusJmsProperties();
        properties.setConnectionString(CONNECTION_STRING);
        properties.getDeserialization().getAllowList().add(UUID.class.getName());
        properties.getDeserialization().getAllowList().add(Date.class.getName());
        properties.getDeserialization().getDenyList().add(Date.class.getName());

        ServiceBusJmsConnectionFactory factory = new ServiceBusJmsConnectionFactoryProvider(properties, List.of())
            .createDefaultServiceBusJmsConnectionFactory();

        JmsDeserializationPolicy policy = deserializationPolicy(factory);
        assertThat(policy.isTrustedType(null, UUID.class)).isTrue();
        assertThat(policy.isTrustedType(null, Date.class)).isFalse();
    }

    @Test
    @ResourceLock(Resources.SYSTEM_PROPERTIES)
    void appliesBoundAllowListAndRetainsUnspecifiedJvmDenyList() {
        this.contextRunner
            .withPropertyValues(
                "spring.jms.servicebus.pricing-tier=premium",
                "spring.jms.servicebus.connection-string=" + CONNECTION_STRING,
                "spring.jms.servicebus.pool.enabled=true",
                "spring.jms.servicebus.deserialization.allow-list[0]=java.util",
                "spring.jms.servicebus.deserialization.allow-list[1]=java.net.URI")
            .withSystemProperties(
                JmsDefaultDeserializationPolicy.ALLOWLIST_PROPERTY + "=java.time",
                JmsDefaultDeserializationPolicy.DENYLIST_PROPERTY + "=java.util.Date")
            .run(context -> {
                assertThat(context).hasNotFailed();
                JmsPoolConnectionFactory pooledFactory = context.getBean(JmsPoolConnectionFactory.class);
                JmsDeserializationPolicy policy = deserializationPolicy(pooledFactory.getConnectionFactory());
                assertThat(policy.isTrustedType(null, UUID.class)).isTrue();
                assertThat(policy.isTrustedType(null, URI.class)).isTrue();
                assertThat(policy.isTrustedType(null, Date.class)).isFalse();
                assertThat(policy.isTrustedType(null, LocalDate.class)).isFalse();
            });
    }

    @Test
    @ResourceLock(Resources.SYSTEM_PROPERTIES)
    void explicitDenyListReplacesJvmDenyListAndTakesPrecedence() {
        this.contextRunner
            .withPropertyValues(
                "spring.jms.servicebus.pricing-tier=premium",
                "spring.jms.servicebus.connection-string=" + CONNECTION_STRING,
                "spring.jms.cache.enabled=false",
                "spring.jms.servicebus.deserialization.allow-list=java.util",
                "spring.jms.servicebus.deserialization.deny-list=java.util.Date")
            .withSystemProperties(JmsDefaultDeserializationPolicy.DENYLIST_PROPERTY + "=java.util.UUID")
            .run(context -> {
                assertThat(context).hasNotFailed();
                JmsDeserializationPolicy policy = deserializationPolicy(context.getBean(ServiceBusJmsConnectionFactory.class));
                assertThat(policy.isTrustedType(null, UUID.class)).isTrue();
                assertThat(policy.isTrustedType(null, Date.class)).isFalse();
            });
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "*", "java.util.*", "java..util", "java. util", "java.util&other=value"})
    void rejectsMalformedAllowListEntryAtStartup(String entry) {
        this.contextRunner
            .withPropertyValues(
                "spring.jms.servicebus.pricing-tier=premium",
                "spring.jms.servicebus.connection-string=" + CONNECTION_STRING,
                "spring.jms.servicebus.deserialization.allow-list[0]=java.util.UUID",
                "spring.jms.servicebus.deserialization.allow-list[1]=" + entry)
            .run(context -> assertThat(context.getStartupFailure())
                .hasRootCauseInstanceOf(IllegalArgumentException.class)
                .hasStackTraceContaining("Invalid entry at 'spring.jms.servicebus.deserialization.allow-list[1]'"));
    }

    private static JmsDeserializationPolicy deserializationPolicy(Object factory) {
        assertThat(factory).isInstanceOf(ServiceBusJmsConnectionFactory.class);
        JmsConnectionFactory delegate = (JmsConnectionFactory) ReflectionTestUtils.getField(factory, "factory");
        assertThat(delegate).isNotNull();
        return delegate.getDeserializationPolicy();
    }

    private void testQueueJmsListenerContainerFactoryWithCustomSettings(AssertableApplicationContext loaded) {
        DefaultJmsListenerContainerFactory listenerContainerFactory =
            (DefaultJmsListenerContainerFactory) loaded.getBean("jmsListenerContainerFactory");
        DefaultMessageListenerContainer container =
            listenerContainerFactory.createListenerContainer(mock(JmsListenerEndpoint.class));
        assertThat(container.isPubSubDomain()).isFalse().as("Pub sub domain should be false.");
        assertThat(container.isAutoStartup()).isFalse();
        assertThat(container.getSessionAcknowledgeMode()).isEqualTo(Session.CLIENT_ACKNOWLEDGE);
        assertThat(container.getConcurrentConsumers()).isEqualTo(2);
        assertThat(container.getMaxConcurrentConsumers()).isEqualTo(10);
        assertThat(container).hasFieldOrPropertyWithValue("receiveTimeout", 2000L);
        assertThat(container.isReplyPubSubDomain()).isFalse();
        assertThat(container.getReplyQosSettings()).isNotNull();
        assertThat(container.getReplyQosSettings().getPriority()).isEqualTo(1);
        assertThat(container.isSubscriptionDurable()).isFalse();
        assertThat(container.isSubscriptionShared()).isFalse();
        assertThat(container.getPhase()).isEqualTo(2147483647);
        assertThat(container.getClientId()).isNull();
    }

    private void testTopicJmsListenerContainerFactoryWithCustomSettings(AssertableApplicationContext loaded) {
        DefaultJmsListenerContainerFactory listenerContainerFactory =
            (DefaultJmsListenerContainerFactory) loaded.getBean("topicJmsListenerContainerFactory");
        DefaultMessageListenerContainer container =
            listenerContainerFactory.createListenerContainer(mock(JmsListenerEndpoint.class));
        assertThat(container.isPubSubDomain()).isTrue().as("Pub sub domain should be true.");
        assertThat(container.isAutoStartup()).isFalse();
        assertThat(container.getSessionAcknowledgeMode()).isEqualTo(Session.CLIENT_ACKNOWLEDGE);
        assertThat(container.getConcurrentConsumers()).isEqualTo(2);
        assertThat(container.getMaxConcurrentConsumers()).isEqualTo(10);
        assertThat(container).hasFieldOrPropertyWithValue("receiveTimeout", 2000L);
        assertThat(container.isReplyPubSubDomain()).isFalse();
        assertThat(container.getReplyQosSettings()).isNotNull();
        assertThat(container.getReplyQosSettings().getPriority()).isEqualTo(1);
        assertThat(container.isSubscriptionDurable()).isTrue();
        assertThat(container.isSubscriptionShared()).isFalse();
        assertThat(container.getPhase()).isEqualTo(2147483647);
    }

    @ParameterizedTest
    @ValueSource(classes = {ConnectionFactory.class, JmsConnectionFactory.class, JmsTemplate.class})
    void autoconfigurationNotEnabled(Class<?> clz) {
        this.contextRunner
            .withClassLoader(new FilteredClassLoader(clz))
            .run(context -> {
                assertThat(context).doesNotHaveBean(AzureServiceBusJmsProperties.class);
                assertThat(context).doesNotHaveBean(ServiceBusJmsAutoConfiguration.class);
            });
    }

    @Test
    void contextFailedByConnectionStringNotConfigured() {
        this.contextRunner
            .run(context ->
                assertThrows(IllegalStateException.class,
                    () -> context.getBean(AzureServiceBusJmsProperties.class)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"Ba", " ", "basic"})
    void contextFailedByPricingTierNotCorrectlyConfigured(String pricingTier) {
        this.contextRunner
            .withPropertyValues(
                "spring.jms.servicebus.pricing-tier=" + pricingTier,
                "spring.jms.servicebus.connection-string=" + CONNECTION_STRING)
            .run(context ->
                assertThrows(IllegalStateException.class,
                    () -> context.getBean(AzureServiceBusJmsProperties.class))
            );

    }

    @ParameterizedTest
    @ValueSource(strings = {"premium"})
    void autoconfigurationEnabledAndContextSuccessWithPremiumTier(String pricingTier) {
        this.contextRunner
            .withPropertyValues(
                "spring.jms.servicebus.pricing-tier=" + pricingTier,
                "spring.jms.servicebus.connection-string=" + CONNECTION_STRING)
            .run(context -> {
                assertThat(context).hasSingleBean(AzureServiceBusJmsProperties.class);
                assertThat(context).hasSingleBean(ServiceBusJmsAutoConfiguration.class);
                assertThat(context).hasSingleBean(ConnectionFactory.class);
                assertThat(context).hasSingleBean(JmsTemplate.class);
                assertThat(context).hasSingleBean(DefaultJmsListenerContainerFactoryConfigurer.class);
                assertThat(context).hasBean("jmsListenerContainerFactory");
                assertThat(context).hasBean("topicJmsListenerContainerFactory");
                assertThat(context).doesNotHaveBean("amqpOpenPropertiesCustomizer");
            });
    }

    @ParameterizedTest
    @ValueSource(strings = {"standard"})
    void autoconfigurationEnabledAndContextSuccessWithStandardTier(String pricingTier) {
        this.contextRunner
            .withPropertyValues(
                "spring.jms.servicebus.pricing-tier=" + pricingTier,
                "spring.jms.servicebus.connection-string=" + CONNECTION_STRING)
            .run(context -> {
                assertThat(context).hasSingleBean(AzureServiceBusJmsProperties.class);
                assertThat(context).hasSingleBean(ServiceBusJmsAutoConfiguration.class);
                assertThat(context).hasSingleBean(ConnectionFactory.class);
                assertThat(context).hasSingleBean(JmsTemplate.class);
                assertThat(context).hasSingleBean(DefaultJmsListenerContainerFactoryConfigurer.class);
                assertThat(context).hasBean("jmsListenerContainerFactory");
                assertThat(context).hasBean("topicJmsListenerContainerFactory");
                assertThat(context).hasBean("amqpOpenPropertiesCustomizer");
            });
    }

    @ParameterizedTest
    @ValueSource(strings = {"standard", "premium"})
    void autoconfigurationDisabled(String pricingTier) {
        this.contextRunner
            .withPropertyValues(
                "spring.jms.servicebus.enabled=false",
                "spring.jms.servicebus.pricing-tier=" + pricingTier,
                "spring.jms.servicebus.connection-string=" + CONNECTION_STRING)
            .run(context -> assertThat(context).doesNotHaveBean(AzureServiceBusJmsProperties.class));
    }

    @Test
    void autoconfigurationDisabledCase2() {
        this.contextRunner
            .withPropertyValues(
                "spring.jms.servicebus.enabled=false")
            .run(context -> assertThat(context).doesNotHaveBean(AzureServiceBusJmsProperties.class));
    }

    @ParameterizedTest
    @ValueSource(strings = {"standard", "premium"})
    void doesNotHaveBeanOfAzureServiceBusJmsPropertiesBeanPostProcessor(String pricingTier) {
        this.contextRunner
            .withPropertyValues(
                "spring.jms.servicebus.pricing-tier=" + pricingTier,
                "spring.jms.servicebus.connection-string=" + CONNECTION_STRING)
            .run(context -> assertThat(context).doesNotHaveBean(AzureServiceBusJmsPropertiesBeanPostProcessor.class));
    }

    @ParameterizedTest
    @ValueSource(strings = {"standard", "premium"})
    void doesHaveBeanOfAzureServiceBusJmsPropertiesBeanPostProcessor(String pricingTier) {
        this.contextRunner
            .withPropertyValues(
                "spring.jms.servicebus.pricing-tier=" + pricingTier)
            .withUserConfiguration(UserMockConfiguration.class)
            .run(context -> {
                assertThat(context).hasSingleBean(AzureServiceBusJmsPropertiesBeanPostProcessor.class);
                String actual = context.getBean(AzureServiceBusJmsProperties.class).getConnectionString();
                assertThat(actual).isEqualTo(CONNECTION_STRING);
            });
    }

    @Configuration
    static class UserMockConfiguration {
        @Bean
        StaticConnectionStringProvider<AzureServiceType.ServiceBus> connectionStringProvider() {
            return new StaticConnectionStringProvider<>(AzureServiceType.SERVICE_BUS, CONNECTION_STRING);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"standard", "premium"})
    void connectionFactoryIsAutowiredIntoJmsTemplateBean(String pricingTier) {
        this.contextRunner
            .withPropertyValues(
                "spring.jms.servicebus.pricing-tier=" + pricingTier,
                "spring.jms.servicebus.connection-string=" + CONNECTION_STRING)
            .run(context -> {
                ConnectionFactory connectionFactory = context.getBean(ConnectionFactory.class);
                assertSame(connectionFactory, context.getBean(JmsTemplate.class).getConnectionFactory());
            });
    }

    @ParameterizedTest
    @ValueSource(strings = {"standard", "premium"})
    void jmsPropertiesConfiguredCorrectly(String pricingTier) {
        this.contextRunner
            .withPropertyValues(
                "spring.jms.servicebus.pricing-tier=" + pricingTier,
                "spring.jms.listener.autoStartup=false",
                "spring.jms.listener.session.acknowledge-mode=client",
                "spring.jms.listener.minConcurrency=2",
                "spring.jms.listener.receiveTimeout=2s",
                "spring.jms.listener.maxConcurrency=10",
                "spring.jms.servicebus.connection-string=" + CONNECTION_STRING
            )
            .run(context -> {
                assertThat(context).hasSingleBean(JmsProperties.class);
                JmsProperties jmsProperties = context.getBean(JmsProperties.class);
                assertThat(jmsProperties.getListener().isAutoStartup()).isFalse();
                assertThat(jmsProperties.getListener().getSession().getAcknowledgeMode().getMode()).isEqualTo((Session.CLIENT_ACKNOWLEDGE));
                assertThat(jmsProperties.getListener().formatConcurrency()).isEqualTo("2-10");
                assertThat(jmsProperties.getListener().getReceiveTimeout()).isEqualTo(Duration.ofSeconds(2));
                assertThat(jmsProperties.getListener().getMaxConcurrency()).isEqualTo(10);
            });
    }

    @ParameterizedTest
    @ValueSource(strings = {"standard", "premium"})
    void jmsServiceBusPropertiesConfigured(String pricingTier) {
        this.contextRunner
            .withPropertyValues(
                "spring.jms.servicebus.pricing-tier=" + pricingTier,
                "spring.jms.servicebus.connection-string=" + CONNECTION_STRING,
                "spring.jms.servicebus.topic-client-id=cid",
                "spring.jms.servicebus.idle-timeout=123s")
            .run(context -> {
                assertThat(context).hasSingleBean(AzureServiceBusJmsProperties.class);
                assertThat(context.getBean(AzureServiceBusJmsProperties.class).getConnectionString()).isEqualTo(CONNECTION_STRING);
                assertThat(context.getBean(AzureServiceBusJmsProperties.class).getTopicClientId()).isEqualTo("cid");
                assertThat(context.getBean(AzureServiceBusJmsProperties.class).getIdleTimeout().getSeconds()).isEqualTo(123);
            });
    }

    @ParameterizedTest
    @ValueSource(strings = {"standard", "premium"})
    void jmsListenerContainerFactoryConfiguredCorrectly(String pricingTier) {
        this.contextRunner
            .withPropertyValues(
                "spring.jms.servicebus.pricing-tier=" + pricingTier,
                "spring.jms.listener.autoStartup=false",
                "spring.jms.listener.session.acknowledge-mode=client",
                "spring.jms.listener.minConcurrency=2",
                "spring.jms.listener.receiveTimeout=2s",
                "spring.jms.listener.maxConcurrency=10",
                "spring.jms.servicebus.connection-string=" + CONNECTION_STRING,
                "spring.jms.servicebus.topic-client-id=cid",
                "spring.jms.servicebus.idle-timeout=123",
                "spring.jms.servicebus.listener.reply-pub-sub-domain=false",
                "spring.jms.servicebus.listener.reply-qos-settings.priority=1")
            .run(context -> {
                testQueueJmsListenerContainerFactoryWithCustomSettings(context);
                testTopicJmsListenerContainerFactoryWithCustomSettings(context);
            });
    }

    @ParameterizedTest
    @ValueSource(strings = {"standard", "premium"})
    void cachingConnectionFactoryBeanConfiguredByDefault(String pricingTier) {
        this.contextRunner
            .withPropertyValues(
                "spring.jms.servicebus.pricing-tier=" + pricingTier,
                "spring.jms.servicebus.connection-string=" + CONNECTION_STRING)
            .run(context -> {
                assertThat(context).hasSingleBean(CachingConnectionFactory.class);
                assertThat(context).doesNotHaveBean(ServiceBusJmsConnectionFactory.class);
                assertThat(context).doesNotHaveBean(JmsPoolConnectionFactory.class);
            });
    }

    @ParameterizedTest
    @ValueSource(strings = {"standard", "premium"})
    void jmsPoolConnectionFactoryBeanConfiguredExplicitly(String pricingTier) {
        this.contextRunner
            .withPropertyValues(
                "spring.jms.servicebus.pricing-tier=" + pricingTier,
                "spring.jms.servicebus.connection-string=" + CONNECTION_STRING,
                "spring.jms.servicebus.pool.enabled=true"
            )
            .run(context -> {
                    assertThat(context).hasSingleBean(JmsPoolConnectionFactory.class);
                    assertThat(context).doesNotHaveBean(ServiceBusJmsConnectionFactory.class);
                    assertThat(context).doesNotHaveBean(CachingConnectionFactory.class);
                }
            );
    }

    @ParameterizedTest
    @ValueSource(strings = {"standard", "premium"})
    void cachingConnectionFactoryBeanConfiguredByPoolEnableCacheEnable(String pricingTier) {
        this.contextRunner
            .withPropertyValues(
                "spring.jms.servicebus.pricing-tier=" + pricingTier,
                "spring.jms.servicebus.connection-string=" + CONNECTION_STRING,
                "spring.jms.servicebus.pool.enabled=true",
                "spring.jms.cache.enabled=true"
            )
            .run(context -> {
                    assertThat(context).hasSingleBean(CachingConnectionFactory.class);
                    assertThat(context).doesNotHaveBean(ServiceBusJmsConnectionFactory.class);
                    assertThat(context).doesNotHaveBean(JmsPoolConnectionFactory.class);
                }
            );
    }

    @ParameterizedTest
    @ValueSource(strings = {"standard", "premium"})
    void jmsPoolConnectionFactoryBeanConfiguredByPoolEnableCacheDisable(String pricingTier) {
        this.contextRunner
            .withPropertyValues(
                "spring.jms.servicebus.pricing-tier=" + pricingTier,
                "spring.jms.servicebus.connection-string=" + CONNECTION_STRING,
                "spring.jms.servicebus.pool.enabled=true",
                "spring.jms.cache.enabled=false"
            )
            .run(context -> {
                    assertThat(context).hasSingleBean(JmsPoolConnectionFactory.class);
                    assertThat(context).doesNotHaveBean(ServiceBusJmsConnectionFactory.class);
                    assertThat(context).doesNotHaveBean(CachingConnectionFactory.class);
                }
            );
    }

    @ParameterizedTest
    @ValueSource(strings = {"standard", "premium"})
    void cachingConnectionFactoryBeanConfiguredByCacheEnable(String pricingTier) {
        this.contextRunner
            .withPropertyValues(
                "spring.jms.servicebus.pricing-tier=" + pricingTier,
                "spring.jms.servicebus.connection-string=" + CONNECTION_STRING,
                "spring.jms.cache.enabled=true"
            )
            .run(context -> {
                assertThat(context).hasSingleBean(CachingConnectionFactory.class);
                assertThat(context).doesNotHaveBean(ServiceBusJmsConnectionFactory.class);
                assertThat(context).doesNotHaveBean(JmsPoolConnectionFactory.class);
            });
    }

    @ParameterizedTest
    @ValueSource(strings = {"standard", "premium"})
    void cachingConnectionFactoryBeanConfiguredByPoolDisableCacheEnable(String pricingTier) {
        this.contextRunner
            .withPropertyValues(
                "spring.jms.servicebus.pricing-tier=" + pricingTier,
                "spring.jms.servicebus.connection-string=" + CONNECTION_STRING,
                "spring.jms.cache.enabled=true",
                "spring.jms.servicebus.pool.enabled=false"
            )
            .run(context -> {
                assertThat(context).hasSingleBean(CachingConnectionFactory.class);
                assertThat(context).doesNotHaveBean(ServiceBusJmsConnectionFactory.class);
                assertThat(context).doesNotHaveBean(JmsPoolConnectionFactory.class);
            });
    }

    @ParameterizedTest
    @ValueSource(strings = {"standard", "premium"})
    void cachingConnectionFactoryBeanConfiguredByPoolDisable(String pricingTier) {
        this.contextRunner
            .withPropertyValues(
                "spring.jms.servicebus.pricing-tier=" + pricingTier,
                "spring.jms.servicebus.connection-string=" + CONNECTION_STRING,
                "spring.jms.servicebus.pool.enabled=false"
            )
            .run(context -> {
                assertThat(context).hasSingleBean(CachingConnectionFactory.class);
                assertThat(context).doesNotHaveBean(ServiceBusJmsConnectionFactory.class);
                assertThat(context).doesNotHaveBean(JmsPoolConnectionFactory.class);
            });
    }

    @ParameterizedTest
    @ValueSource(strings = {"standard", "premium"})
    void nativeConnectionFactoryBeanConfiguredByCacheDisable(String pricingTier) {
        this.contextRunner
            .withPropertyValues(
                "spring.jms.servicebus.pricing-tier=" + pricingTier,
                "spring.jms.servicebus.connection-string=" + CONNECTION_STRING,
                "spring.jms.cache.enabled=false"
            )
            .run(context -> {
                    assertThat(context).hasSingleBean(ServiceBusJmsConnectionFactory.class);
                    assertThat(context).doesNotHaveBean(CachingConnectionFactory.class);
                    assertThat(context).doesNotHaveBean(JmsPoolConnectionFactory.class);
                }
            );
    }

    @ParameterizedTest
    @ValueSource(strings = {"standard", "premium"})
    void nativeConnectionFactoryBeanConfiguredByPoolDisableCacheDisable(String pricingTier) {
        this.contextRunner
            .withPropertyValues(
                "spring.jms.servicebus.pricing-tier=" + pricingTier,
                "spring.jms.servicebus.connection-string=" + CONNECTION_STRING,
                "spring.jms.cache.enabled=false",
                "spring.jms.servicebus.pool.enabled=false"
            )
            .run(context -> {
                    assertThat(context).hasSingleBean(ServiceBusJmsConnectionFactory.class);
                    assertThat(context).doesNotHaveBean(CachingConnectionFactory.class);
                    assertThat(context).doesNotHaveBean(JmsPoolConnectionFactory.class);
                }
            );
    }

    // Tests for listener container ConnectionFactory type verification

    @ParameterizedTest
    @ValueSource(strings = {"standard", "premium"})
    void listenerContainerUsesDedicatedServiceBusConnectionFactoryByDefault(String pricingTier) {
        this.contextRunner
            .withPropertyValues(
                "spring.jms.servicebus.pricing-tier=" + pricingTier,
                "spring.jms.servicebus.connection-string=" + CONNECTION_STRING
            )
            .run(context -> {
                // Sender bean is CachingConnectionFactory
                CachingConnectionFactory senderBean = context.getBean(CachingConnectionFactory.class);
                assertThat(senderBean).isNotNull();
                
                // Get the listener factories and create containers to verify ConnectionFactory
                DefaultJmsListenerContainerFactory queueFactory = context.getBean("jmsListenerContainerFactory", DefaultJmsListenerContainerFactory.class);
                DefaultJmsListenerContainerFactory topicFactory = context.getBean("topicJmsListenerContainerFactory", DefaultJmsListenerContainerFactory.class);
                
                // Create containers to access their ConnectionFactory
                DefaultMessageListenerContainer queueContainer = queueFactory.createListenerContainer(mock(JmsListenerEndpoint.class));
                DefaultMessageListenerContainer topicContainer = topicFactory.createListenerContainer(mock(JmsListenerEndpoint.class));
                
                // Verify listener container uses dedicated ServiceBusJmsConnectionFactory, NOT the sender's CachingConnectionFactory bean
                assertThat(queueContainer.getConnectionFactory())
                    .isInstanceOf(ServiceBusJmsConnectionFactory.class)
                    .isNotSameAs(senderBean);
                assertThat(topicContainer.getConnectionFactory())
                    .isInstanceOf(ServiceBusJmsConnectionFactory.class)
                    .isNotSameAs(senderBean);
                
                // Verify both containers share the same dedicated instance (memoized)
                assertThat(queueContainer.getConnectionFactory()).isSameAs(topicContainer.getConnectionFactory());
            });
    }

    @ParameterizedTest
    @ValueSource(strings = {"standard", "premium"})
    void listenerContainerUsesCachingConnectionFactoryWhenExplicitlyEnabled(String pricingTier) {
        this.contextRunner
            .withPropertyValues(
                "spring.jms.servicebus.pricing-tier=" + pricingTier,
                "spring.jms.servicebus.connection-string=" + CONNECTION_STRING,
                "spring.jms.cache.enabled=true"
            )
            .run(context -> {
                // Both sender and listener container use CachingConnectionFactory bean
                CachingConnectionFactory sharedBean = context.getBean(CachingConnectionFactory.class);
                assertThat(sharedBean).isNotNull();
                
                // Get the listener factories and create containers
                DefaultJmsListenerContainerFactory queueFactory = context.getBean("jmsListenerContainerFactory", DefaultJmsListenerContainerFactory.class);
                DefaultJmsListenerContainerFactory topicFactory = context.getBean("topicJmsListenerContainerFactory", DefaultJmsListenerContainerFactory.class);
                
                DefaultMessageListenerContainer queueContainer = queueFactory.createListenerContainer(mock(JmsListenerEndpoint.class));
                DefaultMessageListenerContainer topicContainer = topicFactory.createListenerContainer(mock(JmsListenerEndpoint.class));
                
                // Verify listener container uses the same CachingConnectionFactory bean as sender
                assertThat(queueContainer.getConnectionFactory()).isSameAs(sharedBean);
                assertThat(topicContainer.getConnectionFactory()).isSameAs(sharedBean);
            });
    }

    @ParameterizedTest
    @ValueSource(strings = {"standard", "premium"})
    void listenerContainerUsesPoolConnectionFactoryWhenExplicitlyEnabled(String pricingTier) {
        this.contextRunner
            .withPropertyValues(
                "spring.jms.servicebus.pricing-tier=" + pricingTier,
                "spring.jms.servicebus.connection-string=" + CONNECTION_STRING,
                "spring.jms.servicebus.pool.enabled=true"
            )
            .run(context -> {
                // Both sender and listener container use JmsPoolConnectionFactory bean
                JmsPoolConnectionFactory sharedBean = context.getBean(JmsPoolConnectionFactory.class);
                assertThat(sharedBean).isNotNull();
                
                // Get the listener factories and create containers
                DefaultJmsListenerContainerFactory queueFactory = context.getBean("jmsListenerContainerFactory", DefaultJmsListenerContainerFactory.class);
                DefaultJmsListenerContainerFactory topicFactory = context.getBean("topicJmsListenerContainerFactory", DefaultJmsListenerContainerFactory.class);
                
                DefaultMessageListenerContainer queueContainer = queueFactory.createListenerContainer(mock(JmsListenerEndpoint.class));
                DefaultMessageListenerContainer topicContainer = topicFactory.createListenerContainer(mock(JmsListenerEndpoint.class));
                
                // Verify listener container uses the same JmsPoolConnectionFactory bean as sender
                assertThat(queueContainer.getConnectionFactory()).isSameAs(sharedBean);
                assertThat(topicContainer.getConnectionFactory()).isSameAs(sharedBean);
            });
    }

    @ParameterizedTest
    @ValueSource(strings = {"standard", "premium"})
    void listenerContainerUsesDedicatedServiceBusConnectionFactoryWhenPoolEnabledAndCacheDisabled(String pricingTier) {
        this.contextRunner
            .withPropertyValues(
                "spring.jms.servicebus.pricing-tier=" + pricingTier,
                "spring.jms.servicebus.connection-string=" + CONNECTION_STRING,
                "spring.jms.servicebus.pool.enabled=true",
                "spring.jms.cache.enabled=false"
            )
            .run(context -> {
                JmsPoolConnectionFactory senderBean = context.getBean(JmsPoolConnectionFactory.class);
                Object pooledTarget = senderBean.getConnectionFactory();
                DefaultJmsListenerContainerFactory queueFactory = context.getBean(
                    "jmsListenerContainerFactory", DefaultJmsListenerContainerFactory.class);
                DefaultJmsListenerContainerFactory topicFactory = context.getBean(
                    "topicJmsListenerContainerFactory", DefaultJmsListenerContainerFactory.class);

                DefaultMessageListenerContainer queueContainer =
                    queueFactory.createListenerContainer(mock(JmsListenerEndpoint.class));
                DefaultMessageListenerContainer topicContainer =
                    topicFactory.createListenerContainer(mock(JmsListenerEndpoint.class));

                assertThat(queueContainer.getConnectionFactory())
                    .isInstanceOf(ServiceBusJmsConnectionFactory.class)
                    .isNotSameAs(pooledTarget);
                assertThat(topicContainer.getConnectionFactory())
                    .isInstanceOf(ServiceBusJmsConnectionFactory.class)
                    .isNotSameAs(pooledTarget)
                    .isSameAs(queueContainer.getConnectionFactory());
            });
    }

    @ParameterizedTest
    @ValueSource(strings = {"standard", "premium"})
    void listenerContainerUsesDedicatedServiceBusConnectionFactoryWhenPoolDisabled(String pricingTier) {
        this.contextRunner
            .withPropertyValues(
                "spring.jms.servicebus.pricing-tier=" + pricingTier,
                "spring.jms.servicebus.connection-string=" + CONNECTION_STRING,
                "spring.jms.servicebus.pool.enabled=false"
            )
            .run(context -> {
                // Sender uses CachingConnectionFactory bean
                CachingConnectionFactory senderBean = context.getBean(CachingConnectionFactory.class);
                assertThat(senderBean).isNotNull();
                
                // Get the listener factories and create containers
                DefaultJmsListenerContainerFactory queueFactory = context.getBean("jmsListenerContainerFactory", DefaultJmsListenerContainerFactory.class);
                DefaultJmsListenerContainerFactory topicFactory = context.getBean("topicJmsListenerContainerFactory", DefaultJmsListenerContainerFactory.class);
                
                DefaultMessageListenerContainer queueContainer = queueFactory.createListenerContainer(mock(JmsListenerEndpoint.class));
                DefaultMessageListenerContainer topicContainer = topicFactory.createListenerContainer(mock(JmsListenerEndpoint.class));
                
                // Listener container creates dedicated ServiceBusJmsConnectionFactory, NOT the sender's bean
                assertThat(queueContainer.getConnectionFactory())
                    .isInstanceOf(ServiceBusJmsConnectionFactory.class)
                    .isNotSameAs(senderBean);
                assertThat(topicContainer.getConnectionFactory())
                    .isInstanceOf(ServiceBusJmsConnectionFactory.class)
                    .isNotSameAs(senderBean);
                
                // Verify both containers share the same dedicated instance (memoized)
                assertThat(queueContainer.getConnectionFactory()).isSameAs(topicContainer.getConnectionFactory());
            });
    }
}
