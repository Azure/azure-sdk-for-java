// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.spring.cloud.appconfiguration.config.implementation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.boot.bootstrap.DefaultBootstrapContext;
import org.springframework.boot.context.config.ConfigDataLocationResolverContext;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.mock.env.MockEnvironment;

import com.azure.spring.cloud.appconfiguration.config.implementation.properties.AppConfigurationProperties;
import com.azure.spring.cloud.appconfiguration.config.implementation.properties.ConfigStore;

class AzureAppConfigBootstrapRegistrarTest {

    private static final String ENDPOINT = "https://config.example";
    private static final String PREFIX = AppConfigurationProperties.CONFIG_PREFIX + ".";

    @Test
    void bindsNestedPropertiesBeforeTheApplicationContextExists() {
        MockEnvironment environment = environment()
            .withProperty(PREFIX + "startup-timeout", "45s")
            .withProperty(PREFIX + "refresh-interval", "2s")
            .withProperty(PREFIX + "stores[0].selects[0].key-filter", "/settings/")
            .withProperty(PREFIX + "stores[0].selects[0].label-filter", "production")
            .withProperty(PREFIX + "stores[0].trim-key-prefix[0]", "/settings/")
            .withProperty(PREFIX + "stores[0].feature-flags.enabled", "true")
            .withProperty(PREFIX + "stores[0].monitoring.enabled", "true")
            .withProperty(PREFIX + "stores[0].monitoring.refresh-interval", "5s")
            .withProperty(PREFIX + "stores[0].monitoring.triggers[0].key", "sentinel")
            .withProperty(PREFIX + "stores[0].monitoring.triggers[0].label", "production")
            .withProperty(PREFIX + "stores[1].enabled", "false");
        DefaultBootstrapContext bootstrap = new DefaultBootstrapContext();

        AppConfigurationProperties properties = loadProperties(environment, bootstrap);

        assertEquals(Duration.ofSeconds(45), properties.getStartupTimeout());
        assertEquals(Duration.ofSeconds(2), properties.getRefreshInterval());
        assertEquals(2, properties.getStores().size());
        assertFalse(properties.getStores().get(1).isEnabled());
        ConfigStore store = properties.getStores().get(0);
        assertEquals("/settings/", store.getSelects().get(0).getKeyFilter());
        assertEquals("production", store.getSelects().get(0).getLabelFilter());
        assertEquals(List.of("/settings/"), store.getTrimKeyPrefix());
        assertTrue(store.getFeatureFlags().getEnabled());
        assertTrue(store.getMonitoring().isEnabled());
        assertEquals(Duration.ofSeconds(5), store.getMonitoring().getRefreshInterval());
        assertEquals("sentinel", store.getMonitoring().getTriggers().get(0).getKey());
        assertEquals("production", store.getMonitoring().getTriggers().get(0).getLabel());
    }

    @Test
    void promotesTheLoadedBootstrapStateWithoutReplacingIt() {
        DefaultBootstrapContext bootstrap = new DefaultBootstrapContext();
        loadProperties(environment(), bootstrap);
        StateHolder state = bootstrap.get(StateHolder.class);
        state.setLoadState(ENDPOINT, true);

        try (GenericApplicationContext applicationContext = new GenericApplicationContext()) {
            bootstrap.close(applicationContext);
            applicationContext.refresh();

            assertSame(state, applicationContext.getBean("appConfigurationStateHolder", StateHolder.class));
            assertTrue(applicationContext.getBean(StateHolder.class).getLoadState(ENDPOINT));
        }
    }

    @Test
    void keepsBootstrapStateIsolatedBetweenApplicationContexts() {
        DefaultBootstrapContext first = new DefaultBootstrapContext();
        DefaultBootstrapContext second = new DefaultBootstrapContext();
        loadProperties(environment(), first);
        loadProperties(environment(), second);
        first.get(StateHolder.class).setLoadState(ENDPOINT, true);

        try (GenericApplicationContext firstContext = new GenericApplicationContext();
            GenericApplicationContext secondContext = new GenericApplicationContext()) {
            first.close(firstContext);
            second.close(secondContext);
            firstContext.refresh();
            secondContext.refresh();

            StateHolder firstState = firstContext.getBean(StateHolder.class);
            StateHolder secondState = secondContext.getBean(StateHolder.class);
            assertNotSame(firstState, secondState);
            assertTrue(firstState.getLoadState(ENDPOINT));
            assertFalse(secondState.getLoadState(ENDPOINT));
        }
    }

    @Test
    void preservesAnExistingApplicationContextStateHolder() {
        DefaultBootstrapContext bootstrap = new DefaultBootstrapContext();
        loadProperties(environment(), bootstrap);
        StateHolder existing = new StateHolder();
        existing.setLoadState(ENDPOINT, true);

        try (GenericApplicationContext applicationContext = new GenericApplicationContext()) {
            applicationContext.getBeanFactory().registerSingleton("appConfigurationStateHolder", existing);

            bootstrap.close(applicationContext);
            applicationContext.refresh();

            assertSame(existing, applicationContext.getBean(StateHolder.class));
            assertTrue(existing.getLoadState(ENDPOINT));
        }
    }

    private static MockEnvironment environment() {
        return new MockEnvironment()
            .withProperty(PREFIX + "stores[0].endpoint", ENDPOINT)
            .withProperty(PREFIX + "stores[0].replica-discovery-enabled", "false");
    }

    private static AppConfigurationProperties loadProperties(MockEnvironment environment,
        DefaultBootstrapContext bootstrap) {
        ConfigDataLocationResolverContext context = mock(ConfigDataLocationResolverContext.class);
        when(context.getBinder()).thenReturn(Binder.get(environment));
        when(context.getBootstrapContext()).thenReturn(bootstrap);
        return new AzureAppConfigDataLocationResolver().loadProperties(context);
    }
}
