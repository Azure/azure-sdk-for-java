// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.spring.cloud.appconfiguration.config.web.implementation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.FilteredClassLoader;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.cloud.bus.BusProperties;
import org.springframework.cloud.bus.event.Destination;
import org.springframework.cloud.context.refresh.ContextRefresher;

import com.azure.spring.cloud.appconfiguration.config.AppConfigurationRefresh;
import com.azure.spring.cloud.appconfiguration.config.web.implementation.pullrefresh.AppConfigurationEventListener;
import com.azure.spring.cloud.appconfiguration.config.web.implementation.pushbusrefresh.AppConfigurationBusRefreshEndpoint;
import com.azure.spring.cloud.appconfiguration.config.web.implementation.pushbusrefresh.AppConfigurationBusRefreshEventListener;
import com.azure.spring.cloud.appconfiguration.config.web.implementation.pushrefresh.AppConfigurationRefreshEndpoint;
import com.azure.spring.cloud.appconfiguration.config.web.implementation.pushrefresh.AppConfigurationRefreshEventListener;

class AppConfigurationWebAutoConfigurationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
        .withUserConfiguration(AppConfigurationWebAutoConfiguration.class)
        .withPropertyValues("spring.cloud.azure.appconfiguration.stores[0].endpoint=https://config.example");

    @Test
    void backsOffWhenAppConfigurationRefreshIsAbsent() {
        contextRunner.run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context).doesNotHaveBean(AppConfigurationEventListener.class);
            assertThat(context).doesNotHaveBean(AppConfigurationRefreshEndpoint.class);
            assertThat(context).doesNotHaveBean(AppConfigurationBusRefreshEndpoint.class);
        });
    }

    @Test
    void retainsRequestRefreshWhenActuatorIsAbsent() {
        contextRunner.withBean(AppConfigurationRefresh.class, () -> mock(AppConfigurationRefresh.class))
            .withClassLoader(new FilteredClassLoader("org.springframework.boot.actuate"))
            .run(context -> {
                assertThat(context).hasNotFailed();
                assertThat(context).hasSingleBean(AppConfigurationEventListener.class);
                assertThat(context).doesNotHaveBean(AppConfigurationRefreshEndpoint.class);
                assertThat(context).doesNotHaveBean(AppConfigurationBusRefreshEndpoint.class);
            });
    }

    @Test
    void configuresPushRefreshWithoutSpringCloudBus() {
        contextRunner.withBean(AppConfigurationRefresh.class, () -> mock(AppConfigurationRefresh.class))
            .withBean(ContextRefresher.class, () -> mock(ContextRefresher.class))
            .withClassLoader(new FilteredClassLoader("org.springframework.cloud.bus"))
            .run(context -> {
                assertThat(context).hasNotFailed();
                assertThat(context).hasSingleBean(AppConfigurationEventListener.class);
                assertThat(context).hasSingleBean(AppConfigurationRefreshEndpoint.class);
                assertThat(context).hasSingleBean(AppConfigurationRefreshEventListener.class);
                assertThat(context).doesNotHaveBean(AppConfigurationBusRefreshEndpoint.class);
                assertThat(context).doesNotHaveBean(AppConfigurationBusRefreshEventListener.class);
            });
    }

    @Test
    void configuresPushAndBusRefreshWhenCollaboratorsExist() {
        contextRunner.withBean(AppConfigurationRefresh.class, () -> mock(AppConfigurationRefresh.class))
            .withBean(ContextRefresher.class, () -> mock(ContextRefresher.class))
            .withBean(BusProperties.class, BusProperties::new)
            .withBean(Destination.Factory.class, () -> original -> () -> original)
            .run(context -> {
                assertThat(context).hasNotFailed();
                assertThat(context).hasSingleBean(AppConfigurationEventListener.class);
                assertThat(context).hasSingleBean(AppConfigurationRefreshEndpoint.class);
                assertThat(context).hasSingleBean(AppConfigurationRefreshEventListener.class);
                assertThat(context).hasSingleBean(AppConfigurationBusRefreshEndpoint.class);
                assertThat(context).hasSingleBean(AppConfigurationBusRefreshEventListener.class);
            });
    }
}
