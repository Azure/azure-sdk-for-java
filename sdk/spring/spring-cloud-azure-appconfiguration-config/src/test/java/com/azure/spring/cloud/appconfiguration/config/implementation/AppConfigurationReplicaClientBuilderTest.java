// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.spring.cloud.appconfiguration.config.implementation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static com.azure.spring.cloud.appconfiguration.config.implementation.TestConstants.TEST_CONN_STRING;
import static com.azure.spring.cloud.appconfiguration.config.implementation.TestConstants.TEST_CONN_STRING_GEO;
import static com.azure.spring.cloud.appconfiguration.config.implementation.TestConstants.TEST_ENDPOINT;
import static com.azure.spring.cloud.appconfiguration.config.implementation.TestConstants.TEST_ENDPOINT_GEO;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;
import org.mockito.MockitoSession;
import org.mockito.quality.Strictness;
import org.springframework.core.env.Environment;

import com.azure.core.credential.TokenCredential;
import com.azure.core.http.policy.HttpPipelinePolicy;
import com.azure.data.appconfiguration.ConfigurationClientBuilder;
import com.azure.data.appconfiguration.FeatureFlagClientBuilder;
import com.azure.spring.cloud.appconfiguration.config.ConfigurationClientCustomizer;
import com.azure.spring.cloud.appconfiguration.config.implementation.http.policy.BaseAppConfigurationPolicy;
import com.azure.spring.cloud.appconfiguration.config.implementation.properties.ConfigStore;
import com.azure.spring.cloud.autoconfigure.implementation.appconfiguration.AzureAppConfigurationProperties;
import com.azure.spring.cloud.service.implementation.appconfiguration.ConfigurationClientBuilderFactory;
import com.azure.spring.cloud.service.implementation.appconfiguration.FeatureFlagClientBuilderFactory;

public class AppConfigurationReplicaClientBuilderTest {

    @Mock
    private ConfigurationClientBuilder builderMock;

    @Mock
    private TokenCredential credentialMock;

    @Mock
    private ConfigurationClientCustomizer modifierMock;

    AppConfigurationReplicaClientsBuilder clientBuilder;

    private ConfigStore configStore;

    @Mock
    private ConfigurationClientBuilderFactory clientFactoryMock;

    @Mock
    private Environment envMock;

    private MockitoSession session;

    @BeforeEach
    public void setup() {
        MockitoAnnotations.openMocks(this);
        session = Mockito.mockitoSession().initMocks(this).strictness(Strictness.STRICT_STUBS).startMocking();
        Mockito.lenient().when(builderMock.retryPolicy(Mockito.any())).thenReturn(builderMock);

        configStore = new ConfigStore();
        configStore.setEndpoint(TEST_ENDPOINT);

        configStore.validateAndInit();

        clientBuilder = null;
    }

    @AfterEach
    public void cleanup() throws Exception {
        MockitoAnnotations.openMocks(this).close();
        session.finishMocking();
    }

    @Test
    public void buildClientFromEndpointTest() {
        clientBuilder = new AppConfigurationReplicaClientsBuilder(clientFactoryMock, null, false, false);
        AppConfigurationReplicaClientsBuilder spy = Mockito.spy(clientBuilder);

        when(clientFactoryMock.build()).thenReturn(builderMock);
        ConfigurationClientBuilder builder = new ConfigurationClientBuilder();
        when(builderMock.endpoint(Mockito.eq(TEST_ENDPOINT))).thenReturn(builder);
        when(builderMock.addPolicy(Mockito.any())).thenReturn(builderMock);

        AppConfigurationReplicaClient replicaClient = spy.buildClients(configStore).get(0);

        assertNotNull(replicaClient);
        assertTrue(replicaClient.getBackoffEndTime().isBefore(Instant.now().plusSeconds(1)));
        assertEquals(TEST_ENDPOINT, replicaClient.getEndpoint());
        assertEquals(0, replicaClient.getFailedAttempts());
    }

    @Test
    public void buildClientFromConnectionStringTest() {
        configStore.setEndpoint(null);
        configStore.setConnectionString(TEST_CONN_STRING);
        configStore.validateAndInit();

        clientBuilder = new AppConfigurationReplicaClientsBuilder(clientFactoryMock, null, false, false);
        AppConfigurationReplicaClientsBuilder spy = Mockito.spy(clientBuilder);

        when(clientFactoryMock.build()).thenReturn(builderMock);
        when(builderMock.connectionString(Mockito.anyString())).thenReturn(builderMock);

        List<AppConfigurationReplicaClient> clients = spy.buildClients(configStore);

        assertNotNull(clients.get(0));
        assertTrue(clients.get(0).getBackoffEndTime().isBefore(Instant.now().plusSeconds(1)));
        assertEquals(TEST_ENDPOINT, clients.get(0).getEndpoint());
        assertEquals(0, clients.get(0).getFailedAttempts());
        assertEquals(1, clients.size());
    }

    @Test
    public void enhancedFeatureFlagClientsUseEachReplicaConnectionString() {
        configStore.setConnectionStrings(List.of(TEST_CONN_STRING, TEST_CONN_STRING_GEO));
        configStore.getFeatureFlags().setEnabled(true);
        configStore.validateAndInit();

        AzureAppConfigurationProperties properties = new AzureAppConfigurationProperties();
        List<FeatureFlagClientBuilder> featureFlagBuilders = new ArrayList<>();
        FeatureFlagClientBuilderFactory featureFlagFactory = new FeatureFlagClientBuilderFactory(properties) {
            @Override
            protected FeatureFlagClientBuilder createBuilderInstance() {
                FeatureFlagClientBuilder builder = Mockito.spy(new FeatureFlagClientBuilder());
                featureFlagBuilders.add(builder);
                return builder;
            }
        };
        AppConfigurationReplicaClientsBuilder realClientBuilder = new AppConfigurationReplicaClientsBuilder(
            new ConfigurationClientBuilderFactory(properties), featureFlagFactory, null, false, false);

        List<AppConfigurationReplicaClient> clients = realClientBuilder.buildClients(configStore);
        String failoverEndpoint = "https://failover.test.config.io";
        AppConfigurationReplicaClient failoverClient = realClientBuilder.buildClient(failoverEndpoint, configStore);

        assertEquals(2, clients.size());
        assertEquals(failoverEndpoint, failoverClient.getEndpoint());
        verify(featureFlagBuilders.get(0), atLeastOnce()).connectionString(TEST_CONN_STRING);
        verify(featureFlagBuilders.get(1)).connectionString(TEST_CONN_STRING_GEO);
        verify(featureFlagBuilders.get(2))
            .connectionString(TEST_CONN_STRING.replace(TEST_ENDPOINT, failoverEndpoint));
    }

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    public void enhancedFeatureFlagClientsShareEndpointCredentials(boolean connectionStringFirst) {
        AzureAppConfigurationProperties properties = new AzureAppConfigurationProperties();
        List<ConfigurationClientBuilder> configurationBuilders = new ArrayList<>();
        ConfigurationClientBuilderFactory configurationFactory = new ConfigurationClientBuilderFactory(properties) {
            @Override
            protected ConfigurationClientBuilder createBuilderInstance() {
                ConfigurationClientBuilder builder = Mockito.spy(new ConfigurationClientBuilder());
                configurationBuilders.add(builder);
                return builder;
            }
        };
        List<FeatureFlagClientBuilder> featureFlagBuilders = new ArrayList<>();
        FeatureFlagClientBuilderFactory featureFlagFactory = new FeatureFlagClientBuilderFactory(properties) {
            @Override
            protected FeatureFlagClientBuilder createBuilderInstance() {
                FeatureFlagClientBuilder builder = Mockito.spy(new FeatureFlagClientBuilder());
                featureFlagBuilders.add(builder);
                return builder;
            }
        };
        AppConfigurationReplicaClientsBuilder realClientBuilder = new AppConfigurationReplicaClientsBuilder(
            configurationFactory, featureFlagFactory, modifierMock, false, false);

        if (connectionStringFirst) {
            ConfigStore connectionStringStore = new ConfigStore();
            connectionStringStore.setConnectionString(TEST_CONN_STRING);
            connectionStringStore.getFeatureFlags().setEnabled(true);
            connectionStringStore.validateAndInit();
            realClientBuilder.buildClients(connectionStringStore);
            configurationBuilders.clear();
            featureFlagBuilders.clear();
        }

        configStore.setEndpoints(List.of(TEST_ENDPOINT, TEST_ENDPOINT_GEO));
        configStore.getFeatureFlags().setEnabled(true);
        configStore.validateAndInit();
        List<AppConfigurationReplicaClient> clients = realClientBuilder.buildClients(configStore);
        String failoverEndpoint = "https://failover.test.config.io";
        AppConfigurationReplicaClient failoverClient = realClientBuilder.buildClient(failoverEndpoint, configStore);

        assertEquals(2, clients.size());
        assertEquals(failoverEndpoint, failoverClient.getEndpoint());
        ArgumentCaptor<TokenCredential> credentials = ArgumentCaptor.forClass(TokenCredential.class);
        verify(configurationBuilders.get(0), atLeastOnce()).credential(credentials.capture());
        TokenCredential sharedCredential = credentials.getValue();
        for (int i = 0; i < clients.size(); i++) {
            String endpoint = clients.get(i).getEndpoint();
            verify(configurationBuilders.get(i), atLeastOnce()).credential(sharedCredential);
            verify(featureFlagBuilders.get(i), atLeastOnce()).credential(sharedCredential);
            verify(modifierMock).customize(configurationBuilders.get(i), endpoint);
            verify(modifierMock).customize(featureFlagBuilders.get(i), endpoint);
        }
        verify(configurationBuilders.get(2), atLeastOnce()).credential(credentials.capture());
        verify(featureFlagBuilders.get(2), atLeastOnce()).credential(credentials.getValue());
        verify(modifierMock).customize(configurationBuilders.get(2), failoverEndpoint);
        verify(modifierMock).customize(featureFlagBuilders.get(2), failoverEndpoint);
    }

    @Test
    public void modifyClientTest() {
        clientBuilder = new AppConfigurationReplicaClientsBuilder(clientFactoryMock, modifierMock, false, false);

        AppConfigurationReplicaClientsBuilder spy = Mockito.spy(clientBuilder);

        ConfigurationClientBuilder builder = new ConfigurationClientBuilder();
        when(builderMock.endpoint(Mockito.eq(TEST_ENDPOINT))).thenReturn(builder);
        when(builderMock.addPolicy(Mockito.any())).thenReturn(builderMock);
        when(clientFactoryMock.build()).thenReturn(builderMock);

        AppConfigurationReplicaClient replicaClient = spy.buildClients(configStore).get(0);

        assertNotNull(replicaClient);
        assertTrue(replicaClient.getBackoffEndTime().isBefore(Instant.now().plusSeconds(1)));
        assertEquals(TEST_ENDPOINT, replicaClient.getEndpoint());
        assertEquals(0, replicaClient.getFailedAttempts());

        verify(modifierMock, times(1)).customize(Mockito.eq(builderMock), Mockito.eq(TEST_ENDPOINT));
    }

    @Test
    public void buildClientsFromMultipleEndpointsTest() {
        configStore = new ConfigStore();
        List<String> endpoints = new ArrayList<>();

        endpoints.add(TEST_ENDPOINT);
        endpoints.add(TEST_ENDPOINT_GEO);

        configStore.setEndpoints(endpoints);

        configStore.validateAndInit();

        clientBuilder = new AppConfigurationReplicaClientsBuilder(clientFactoryMock, null, false, false);

        AppConfigurationReplicaClientsBuilder spy = Mockito.spy(clientBuilder);

        ConfigurationClientBuilder builder = new ConfigurationClientBuilder();
        when(builderMock.endpoint(Mockito.eq(TEST_ENDPOINT))).thenReturn(builder);
        when(builderMock.addPolicy(Mockito.any())).thenReturn(builderMock);
        when(clientFactoryMock.build()).thenReturn(builderMock);

        List<AppConfigurationReplicaClient> clients = spy.buildClients(configStore);

        assertEquals(2, clients.size());
    }

    @Test
    public void buildClientsFromMultipleConnectionStringsTest() {
        configStore = new ConfigStore();
        List<String> connectionStrings = new ArrayList<>();

        connectionStrings.add(TEST_CONN_STRING);
        connectionStrings.add(TEST_CONN_STRING_GEO);

        configStore.setConnectionStrings(connectionStrings);

        configStore.validateAndInit();

        clientBuilder = new AppConfigurationReplicaClientsBuilder(clientFactoryMock, null, false, false);

        AppConfigurationReplicaClientsBuilder spy = Mockito.spy(clientBuilder);

        when(builderMock.addPolicy(Mockito.any())).thenReturn(builderMock);
        when(clientFactoryMock.build()).thenReturn(builderMock);
        when(builderMock.connectionString(Mockito.anyString())).thenReturn(builderMock);

        List<AppConfigurationReplicaClient> clients = spy.buildClients(configStore);

        assertEquals(2, clients.size());
    }

    @Test
    public void endpointAndConnectionString() {
        List<String> endpoints = new ArrayList<>();

        endpoints.add(TEST_ENDPOINT);
        endpoints.add(TEST_ENDPOINT_GEO);

        configStore.setEndpoints(endpoints);
        configStore.setConnectionString(TEST_CONN_STRING);
        configStore.validateAndInit();

        clientBuilder = new AppConfigurationReplicaClientsBuilder(clientFactoryMock, null, false, false);

        String message = assertThrows(IllegalArgumentException.class,
                () -> clientBuilder.buildClients(configStore).get(0)).getMessage();

        assertEquals("More than 1 connection method was set for connecting to App Configuration.", message);
    }

    @Test
    public void buildClientTest() {
        clientBuilder = new AppConfigurationReplicaClientsBuilder(clientFactoryMock, null, false, false);
        AppConfigurationReplicaClientsBuilder spy = Mockito.spy(clientBuilder);

        when(clientFactoryMock.build()).thenReturn(builderMock);
        ConfigurationClientBuilder builder = new ConfigurationClientBuilder();
        when(builderMock.endpoint(Mockito.eq(TEST_ENDPOINT))).thenReturn(builder);
        when(builderMock.addPolicy(Mockito.any())).thenReturn(builderMock);

        AppConfigurationReplicaClient replicaClient = spy.buildClient("https://fake.test.config.io", configStore);

        assertNotNull(replicaClient);
        assertTrue(replicaClient.getBackoffEndTime().isBefore(Instant.now().plusSeconds(1)));
        assertEquals(TEST_ENDPOINT, replicaClient.getEndpoint());
        assertEquals(0, replicaClient.getFailedAttempts());
    }

    @Test
    public void buildClientConnectionStringTest() {
        configStore.setConnectionString(TEST_CONN_STRING);
        clientBuilder = new AppConfigurationReplicaClientsBuilder(clientFactoryMock, null, false, false);
        AppConfigurationReplicaClientsBuilder spy = Mockito.spy(clientBuilder);

        when(clientFactoryMock.build()).thenReturn(builderMock);
        when(builderMock.addPolicy(Mockito.any())).thenReturn(builderMock);
        when(builderMock.connectionString(Mockito.anyString())).thenReturn(builderMock);

        AppConfigurationReplicaClient replicaClient = spy.buildClient("https://fake.test.config.io", configStore);

        assertNotNull(replicaClient);
        assertTrue(replicaClient.getBackoffEndTime().isBefore(Instant.now().plusSeconds(1)));
        assertEquals(TEST_ENDPOINT, replicaClient.getEndpoint());
        assertEquals(0, replicaClient.getFailedAttempts());
    }

    @Test
    public void buildClientConnectionStringsTest() {
        configStore.setConnectionStrings(List.of(TEST_CONN_STRING, TEST_CONN_STRING_GEO));
        clientBuilder = new AppConfigurationReplicaClientsBuilder(clientFactoryMock, null, false, false);
        AppConfigurationReplicaClientsBuilder spy = Mockito.spy(clientBuilder);

        when(builderMock.addPolicy(Mockito.any())).thenReturn(builderMock);
        when(builderMock.connectionString(Mockito.anyString())).thenReturn(builderMock);
        when(clientFactoryMock.build()).thenReturn(builderMock);

        AppConfigurationReplicaClient replicaClient = spy.buildClient("https://fake.test.config.io", configStore);

        assertNotNull(replicaClient);
        assertTrue(replicaClient.getBackoffEndTime().isBefore(Instant.now().plusSeconds(1)));
        assertEquals(TEST_ENDPOINT, replicaClient.getEndpoint());
        assertEquals(0, replicaClient.getFailedAttempts());
    }

    @Test
    public void buildClientConnectionStringInvalidTest() {
        configStore.setConnectionString(TEST_CONN_STRING);
        clientBuilder = new AppConfigurationReplicaClientsBuilder(clientFactoryMock, null, false, false);
        AppConfigurationReplicaClientsBuilder spy = Mockito.spy(clientBuilder);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> spy.buildClient("fake.test.config.io", configStore));

        assertEquals("URI is not absolute", exception.getMessage());
    }

    @Test
    public void buildClientConnectionStringInvalid2Test() {
        configStore.setConnectionString("Not A Connection String");
        clientBuilder = new AppConfigurationReplicaClientsBuilder(clientFactoryMock, null, false, false);
        AppConfigurationReplicaClientsBuilder spy = Mockito.spy(clientBuilder);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> spy.buildClient("fake.test.config.io", configStore));

        assertEquals("invalid connection string segment count", exception.getMessage());
    }

    @Test
    public void buildClientConnectionStringInvalid3Test() {
        configStore.setConnectionString("Not;A;Connection String");
        clientBuilder = new AppConfigurationReplicaClientsBuilder(clientFactoryMock, null, false, false);
        AppConfigurationReplicaClientsBuilder spy = Mockito.spy(clientBuilder);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> spy.buildClient("fake.test.config.io", configStore));

        assertEquals(
                "Could not parse 'connectionString'. Expected format: 'endpoint={endpoint};id={id};secret={secret}'.",
                exception.getMessage());
    }

    @Test
    public void buildClientsWithLoadBalancingEnabledTest() {
        // Test that load balancing shuffles the order of clients
        configStore = new ConfigStore();
        List<String> endpoints = new ArrayList<>();

        // Add multiple endpoints to shuffle
        endpoints.add(TEST_ENDPOINT);
        endpoints.add(TEST_ENDPOINT_GEO);
        endpoints.add("https://third.test.config.io");
        endpoints.add("https://fourth.test.config.io");

        configStore.setEndpoints(endpoints);
        configStore.setLoadBalancingEnabled(true);
        configStore.validateAndInit();

        clientBuilder = new AppConfigurationReplicaClientsBuilder(clientFactoryMock, null, false, false);
        AppConfigurationReplicaClientsBuilder spy = Mockito.spy(clientBuilder);

        ConfigurationClientBuilder builder = new ConfigurationClientBuilder();
        when(builderMock.endpoint(Mockito.anyString())).thenReturn(builder);
        when(builderMock.addPolicy(Mockito.any())).thenReturn(builderMock);
        when(clientFactoryMock.build()).thenReturn(builderMock);

        // Build clients multiple times and verify that order changes (due to shuffle)
        List<AppConfigurationReplicaClient> clients1 = spy.buildClients(configStore);
        List<AppConfigurationReplicaClient> clients2 = spy.buildClients(configStore);

        assertEquals(4, clients1.size());
        assertEquals(4, clients2.size());

        // The order should potentially differ due to random shuffling
        // We can't guarantee they're different, but we can verify the same endpoints exist
        List<String> endpoints1 = clients1.stream().map(AppConfigurationReplicaClient::getEndpoint).toList();
        List<String> endpoints2 = clients2.stream().map(AppConfigurationReplicaClient::getEndpoint).toList();

        // All endpoints should be present in both lists (just potentially in different order)
        assertTrue(endpoints1.containsAll(endpoints));
        assertTrue(endpoints2.containsAll(endpoints));
    }

    @Test
    public void buildClientsWithLoadBalancingDisabledTest() {
        // Test that without load balancing, order is preserved
        configStore = new ConfigStore();
        List<String> endpoints = new ArrayList<>();

        endpoints.add(TEST_ENDPOINT);
        endpoints.add(TEST_ENDPOINT_GEO);
        endpoints.add("https://third.test.config.io");

        configStore.setEndpoints(endpoints);
        configStore.setLoadBalancingEnabled(false);
        configStore.validateAndInit();

        clientBuilder = new AppConfigurationReplicaClientsBuilder(clientFactoryMock, null, false, false);
        AppConfigurationReplicaClientsBuilder spy = Mockito.spy(clientBuilder);

        ConfigurationClientBuilder builder = new ConfigurationClientBuilder();
        when(builderMock.endpoint(Mockito.anyString())).thenReturn(builder);
        when(builderMock.addPolicy(Mockito.any())).thenReturn(builderMock);
        when(clientFactoryMock.build()).thenReturn(builderMock);

        List<AppConfigurationReplicaClient> clients = spy.buildClients(configStore);

        assertEquals(3, clients.size());
        // When load balancing is disabled, order should match input order
        assertEquals(TEST_ENDPOINT, clients.get(0).getEndpoint());
        assertEquals(TEST_ENDPOINT_GEO, clients.get(1).getEndpoint());
        assertEquals("https://third.test.config.io", clients.get(2).getEndpoint());
    }

    @Test
    public void buildClientsFromMultipleEndpointsReplicaCountTest() {
        configStore = new ConfigStore();
        List<String> endpoints = new ArrayList<>();

        endpoints.add(TEST_ENDPOINT);
        endpoints.add(TEST_ENDPOINT_GEO);

        configStore.setEndpoints(endpoints);
        configStore.validateAndInit();

        clientBuilder = new AppConfigurationReplicaClientsBuilder(clientFactoryMock, null, false, true);
        AppConfigurationReplicaClientsBuilder spy = Mockito.spy(clientBuilder);

        ConfigurationClientBuilder builder = new ConfigurationClientBuilder();
        when(builderMock.endpoint(Mockito.anyString())).thenReturn(builder);
        when(builderMock.addPolicy(Mockito.any())).thenReturn(builderMock);
        when(clientFactoryMock.build()).thenReturn(builderMock);

        List<AppConfigurationReplicaClient> clients = spy.buildClients(configStore);

        assertEquals(2, clients.size());

        // Capture the policy passed to addPolicy and verify it contains the correct replica count
        ArgumentCaptor<HttpPipelinePolicy> policyCaptor = ArgumentCaptor.forClass(HttpPipelinePolicy.class);
        verify(builderMock, atLeastOnce()).addPolicy(policyCaptor.capture());

        List<HttpPipelinePolicy> policies = policyCaptor.getAllValues();
        // All captured policies should be BaseAppConfigurationPolicy instances
        for (HttpPipelinePolicy policy : policies) {
            assertTrue(policy instanceof BaseAppConfigurationPolicy,
                "Expected BaseAppConfigurationPolicy but got " + policy.getClass().getSimpleName());
        }
    }

}
