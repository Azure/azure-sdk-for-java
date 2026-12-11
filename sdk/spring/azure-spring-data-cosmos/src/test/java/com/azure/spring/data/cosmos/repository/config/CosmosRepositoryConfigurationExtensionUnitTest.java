// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.spring.data.cosmos.repository.config;

import com.azure.spring.data.cosmos.repository.CosmosRepository;
import com.azure.spring.data.cosmos.repository.MultiTenantTestRepositoryConfig;
import com.azure.spring.data.cosmos.repository.TestRepositoryConfig;
import com.azure.spring.data.cosmos.repository.TestRepositoryNoMetricsConfig;
import com.azure.spring.data.cosmos.repository.TestRepositorySpELConfig;
import com.azure.spring.data.cosmos.repository.repository.AddressRepository;
import com.azure.spring.data.cosmos.repository.repository.HierarchicalPartitionKeyRepository;
import com.azure.spring.data.cosmos.repository.repository.PageablePersonRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.core.env.Environment;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.io.ResourceLoader;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.core.type.AnnotationMetadata;
import org.springframework.data.repository.config.AnnotationRepositoryConfigurationSource;
import org.springframework.data.repository.config.RepositoryConfiguration;
import org.springframework.data.repository.config.RepositoryConfigurationSource;
import org.springframework.mock.env.MockEnvironment;

import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.fail;

public class CosmosRepositoryConfigurationExtensionUnitTest {

    AnnotationMetadata metadata = AnnotationMetadata.introspect(Config.class);
    ResourceLoader loader = new PathMatchingResourcePatternResolver();
    Environment environment = new StandardEnvironment();
    RepositoryConfigurationSource configurationSource = new AnnotationRepositoryConfigurationSource(metadata,
            EnableCosmosRepositories.class, loader, environment, new DefaultListableBeanFactory(), null);

    private static void assertHashRepo(Class<?> repositoryInterface,
                                       Collection<RepositoryConfiguration<RepositoryConfigurationSource>> configs) {
        for (final RepositoryConfiguration<?> config : configs) {
            if (config.getRepositoryInterface().equals(repositoryInterface.getName())) {
                return;
            }
        }

        fail("expected to find config for repository interface "
                + repositoryInterface.getName() + ", but got: " + configs.toString());
    }

    @Test
    public void isStrictMatchIfRepositoryExtendsStoreSpecificBase() {
        final CosmosRepositoryConfigurationExtension extension = new CosmosRepositoryConfigurationExtension();
        assertHashRepo(TestRepository.class, extension.getRepositoryConfigurations(configurationSource, loader, true));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = { "true", "false" })
    public void excludesUnsupportedRepositoryOnlyOnEmulator(String testOnEmulator) {
        MockEnvironment testEnvironment = new MockEnvironment();
        if (testOnEmulator != null) {
            testEnvironment.setProperty("test.on.emulator", testOnEmulator);
        }
        for (Class<?> configClass : new Class<?>[] { TestRepositoryConfig.class, TestRepositorySpELConfig.class,
            TestRepositoryNoMetricsConfig.class, MultiTenantTestRepositoryConfig.class }) {
            RepositoryConfigurationSource source = new AnnotationRepositoryConfigurationSource(
                AnnotationMetadata.introspect(configClass), EnableCosmosRepositories.class, loader, testEnvironment,
                new DefaultListableBeanFactory(), null);
            List<String> repositories = new CosmosRepositoryConfigurationExtension()
                .getRepositoryConfigurations(source, loader, true).stream()
                .map(RepositoryConfiguration::getRepositoryInterface)
                .collect(Collectors.toList());

            assertThat(repositories).as(configClass.getSimpleName())
                .contains(AddressRepository.class.getName(), HierarchicalPartitionKeyRepository.class.getName());
            if ("true".equals(testOnEmulator)) {
                assertThat(repositories).doesNotContain(PageablePersonRepository.class.getName());
            } else {
                assertThat(repositories).contains(PageablePersonRepository.class.getName());
            }
        }
    }

    interface TestRepository extends CosmosRepository<Object, String> {
    }

    @EnableCosmosRepositories(considerNestedRepositories = true)
    static class Config {

    }
}
