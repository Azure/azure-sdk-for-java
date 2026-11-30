// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.cosmos.kafka.connect.implementation;

import com.azure.core.credential.AccessToken;
import com.azure.core.credential.TokenRequestContext;
import com.azure.cosmos.CosmosAsyncClient;
import com.azure.cosmos.kafka.connect.CosmosAccessToken;
import com.azure.cosmos.kafka.connect.CosmosAccessTokenProvider;
import com.azure.cosmos.kafka.connect.CosmosSinkConnector;
import com.azure.cosmos.kafka.connect.CosmosSourceConnector;
import com.azure.cosmos.kafka.connect.implementation.sink.CosmosSinkConfig;
import com.azure.cosmos.kafka.connect.implementation.source.CosmosSourceConfig;
import com.azure.cosmos.kafka.connect.implementation.source.CosmosSourceTaskConfig;
import org.apache.kafka.common.config.Config;
import org.apache.kafka.common.config.ConfigValue;
import org.mockito.MockMakers;
import org.mockito.Mockito;
import org.testng.annotations.Test;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests for the AccessTokenProvider auth type.
 */
public class CosmosAccessTokenProviderAuthTest {
    private static final String PROVIDER_CLASS_CONFIG = "azure.cosmos.auth.accessTokenProvider.class";
    private static final OffsetDateTime EXPIRES_AT = OffsetDateTime.of(2030, 1, 1, 0, 0, 0, 0, ZoneOffset.UTC);

    @Test(groups = "unit")
    public void parsesAccessTokenProviderAuthConfig() {
        Map<String, String> configs = sinkConfigWithProvider(TestTokenProvider.class.getName());
        configs.put("my.provider.setting", "value");

        CosmosAuthConfig authConfig = new CosmosSinkConfig(configs).getAccountConfig().getCosmosAuthConfig();

        assertThat(authConfig).isInstanceOf(CosmosAccessTokenProviderAuthConfig.class);
        CosmosAccessTokenProviderAuthConfig providerAuthConfig = (CosmosAccessTokenProviderAuthConfig) authConfig;
        assertThat(providerAuthConfig.getProviderClassName()).isEqualTo(TestTokenProvider.class.getName());
        assertThat(providerAuthConfig.getProviderConfigs().get("my.provider.setting")).isEqualTo("value");
        assertThat(providerAuthConfig.toString()).doesNotContain("my.provider.setting");
    }

    @Test(groups = "unit")
    public void cacheKeyIsStableForSameProviderAndConfigs() {
        Map<String, String> configs = Collections.singletonMap("k", "v");

        CosmosAccessTokenProviderAuthConfig first = new CosmosAccessTokenProviderAuthConfig(TestTokenProvider.class.getName(), configs);
        CosmosAccessTokenProviderAuthConfig second = new CosmosAccessTokenProviderAuthConfig(TestTokenProvider.class.getName(), configs);
        CosmosAccessTokenProviderAuthConfig different = new CosmosAccessTokenProviderAuthConfig(
            TestTokenProvider.class.getName(), Collections.singletonMap("k", "other"));

        assertThat(first).isEqualTo(second);
        assertThat(first.hashCode()).isEqualTo(second.hashCode());
        assertThat(first).isNotEqualTo(different);
    }

    @Test(groups = "unit")
    public void credentialReturnsProviderTokenForRequestedScopesAndClosesProvider() {
        CosmosAccessTokenProviderAuthConfig authConfig = new CosmosAccessTokenProviderAuthConfig(
            TestTokenProvider.class.getName(), Collections.singletonMap("k", "v"));
        TestTokenProvider provider = (TestTokenProvider) authConfig.createProvider();
        assertThat(provider.configs.get("k")).isEqualTo("v");

        CosmosAccessTokenProviderCredential credential = new CosmosAccessTokenProviderCredential(provider);
        TokenRequestContext request = new TokenRequestContext().addScopes("https://cosmos.azure.com/.default");

        AccessToken syncToken = credential.getTokenSync(request);
        AccessToken asyncToken = credential.getToken(request).block();

        assertThat(syncToken.getToken()).isEqualTo("token-for-https://cosmos.azure.com/.default");
        assertThat(syncToken.getExpiresAt()).isEqualTo(EXPIRES_AT);
        assertThat(asyncToken.getToken()).isEqualTo(syncToken.getToken());

        credential.close();
        assertThat(provider.closed).isTrue();
    }

    @Test(groups = "unit")
    public void credentialRejectsNullToken() {
        CosmosAccessTokenProviderCredential credential = new CosmosAccessTokenProviderCredential(new NullTokenProvider());

        assertThatThrownBy(() -> credential.getTokenSync(new TokenRequestContext().addScopes("scope")))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("returned a null token");
    }

    @Test(groups = "unit")
    public void accessTokenDoesNotExposeTokenValue() {
        assertThat(new CosmosAccessToken("secret-token", EXPIRES_AT).toString()).doesNotContain("secret-token");
        assertThatThrownBy(() -> new CosmosAccessToken("", EXPIRES_AT)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new CosmosAccessToken("token", null)).isInstanceOf(NullPointerException.class);
    }

    @Test(groups = "unit")
    public void validationRequiresLoadableProviderClass() {
        assertThat(providerClassErrors(TestTokenProvider.class.getName())).isEmpty();
        assertThat(providerClassErrors("")).anyMatch(error -> error.contains("is required"));
        assertThat(providerClassErrors("com.example.DoesNotExist")).anyMatch(error -> error.contains("can not be found"));
        assertThat(providerClassErrors(NotAProvider.class.getName())).anyMatch(error -> error.contains("must implement"));
    }

    @Test(groups = "unit")
    public void throughputControlThresholdIsRejectedWithAccessTokenProvider() {
        Map<String, String> configs = sinkConfigWithProvider(TestTokenProvider.class.getName());
        configs.put("azure.cosmos.throughputControl.enabled", "true");
        configs.put("azure.cosmos.throughputControl.group.name", "group");
        configs.put("azure.cosmos.throughputControl.targetThroughputThreshold", "0.5");
        configs.put("azure.cosmos.throughputControl.globalControl.database.name", "db");
        configs.put("azure.cosmos.throughputControl.globalControl.container.name", "container");

        assertThat(errors(configs).get("azure.cosmos.throughputControl.targetThroughputThreshold"))
            .anyMatch(error -> error.contains("not supported"));
    }

    @Test(groups = "unit")
    public void throughputControlThresholdIsRejectedWhenMainAccountUsesProviderAndControlAccountUsesMasterKey() {
        Map<String, String> configs = throughputThresholdConfig(sinkConfigWithProvider(TestTokenProvider.class.getName()));
        configs.put("azure.cosmos.throughputControl.auth.type", CosmosAuthType.MASTER_KEY.getName());
        configs.put("azure.cosmos.throughputControl.account.key", "key");

        assertThat(errors(configs).get("azure.cosmos.throughputControl.targetThroughputThreshold"))
            .anyMatch(error -> error.contains("not supported"));
    }

    @Test(groups = "unit")
    public void throughputControlThresholdIsAllowedWhenMainAccountUsesMasterKeyAndControlAccountUsesProvider() {
        Map<String, String> configs = sinkConfigWithProvider(TestTokenProvider.class.getName());
        configs.put("azure.cosmos.auth.type", CosmosAuthType.MASTER_KEY.getName());
        configs.put("azure.cosmos.account.key", "key");
        configs = throughputThresholdConfig(configs);
        configs.put("azure.cosmos.throughputControl.auth.type", CosmosAuthType.ACCESS_TOKEN_PROVIDER.getName());
        configs.put("azure.cosmos.throughputControl.auth.accessTokenProvider.class", TestTokenProvider.class.getName());

        Map<String, List<String>> errors = errors(configs);
        assertThat(errors.get("azure.cosmos.throughputControl.targetThroughputThreshold")).isEmpty();
        assertThat(errors.get("azure.cosmos.throughputControl.auth.accessTokenProvider.class")).isEmpty();
    }

    private static Map<String, String> throughputThresholdConfig(Map<String, String> configs) {
        configs.put("azure.cosmos.throughputControl.enabled", "true");
        configs.put("azure.cosmos.throughputControl.group.name", "group");
        configs.put("azure.cosmos.throughputControl.targetThroughputThreshold", "0.5");
        configs.put("azure.cosmos.throughputControl.globalControl.database.name", "db");
        configs.put("azure.cosmos.throughputControl.globalControl.container.name", "container");
        configs.put("azure.cosmos.throughputControl.account.endpoint", "https://control.documents.azure.com:443/");
        return configs;
    }

    // ---------- Lifecycle ----------

    @Test(groups = "unit")
    public void providerIsClosedOnceWhenCachedClientIsEvicted() {
        CosmosAsyncClient client = mockClient();
        CosmosClientCache cache = new CosmosClientCache(builder -> client);
        try {
            String providerId = UUID.randomUUID().toString();
            CosmosClientCacheItem item = cache.getOrCreateClient(trackingAccountConfig(providerId), "evict", null);
            TrackingProvider provider = TrackingProvider.get(providerId);
            assertThat(provider.closeCount.get()).isZero();

            cache.releaseClient(item.getClientConfig());
            cache.purgeClient(item.getClientConfig());
            cache.cleanup();

            assertThat(provider.closeCount.get()).isEqualTo(1);
            Mockito.verify(client, Mockito.times(1)).close();

            cache.close();
            assertThat(provider.closeCount.get()).isEqualTo(1);
        } finally {
            cache.close();
        }
    }

    @Test(groups = "unit")
    public void providerIsClosedOnceWhenCacheCloses() {
        CosmosAsyncClient client = mockClient();
        CosmosClientCache cache = new CosmosClientCache(builder -> client);
        String providerId = UUID.randomUUID().toString();
        CosmosAccountConfig accountConfig = trackingAccountConfig(providerId);

        CosmosClientCacheItem first = cache.getOrCreateClient(accountConfig, "close", null);
        CosmosClientCacheItem second = cache.getOrCreateClient(accountConfig, "close", null);
        assertThat(second.getClient()).isSameAs(first.getClient());
        assertThat(TrackingProvider.instanceCount(providerId)).isEqualTo(1);

        cache.close();
        cache.close();

        assertThat(TrackingProvider.get(providerId).closeCount.get()).isEqualTo(1);
        Mockito.verify(client, Mockito.times(1)).close();
    }

    @Test(groups = "unit")
    public void providerIsClosedOnceAndNothingIsCachedWhenClientConstructionFails() {
        RuntimeException buildFailure = new IllegalStateException("build failed");
        AtomicInteger buildAttempts = new AtomicInteger();
        CosmosAsyncClient client = mockClient();
        CosmosClientCache cache = new CosmosClientCache(builder -> {
            if (buildAttempts.incrementAndGet() == 1) {
                throw buildFailure;
            }
            return client;
        });
        try {
            String providerId = UUID.randomUUID().toString();
            CosmosAccountConfig accountConfig = trackingAccountConfig(providerId);

            assertThatThrownBy(() -> cache.getOrCreateClient(accountConfig, "build-failure", null)).isSameAs(buildFailure);
            assertThat(TrackingProvider.instanceCount(providerId)).isEqualTo(1);
            assertThat(TrackingProvider.instances(providerId).get(0).closeCount.get()).isEqualTo(1);

            // Nothing was cached, so the next call builds a new client with a new provider.
            cache.getOrCreateClient(accountConfig, "build-failure", null);
            assertThat(buildAttempts.get()).isEqualTo(2);
            assertThat(TrackingProvider.instanceCount(providerId)).isEqualTo(2);
            assertThat(TrackingProvider.instances(providerId).get(1).closeCount.get()).isZero();
        } finally {
            cache.close();
        }
    }

    @Test(groups = "unit")
    public void providerIsClosedAndOriginalErrorIsPreservedWhenConfigureFails() {
        AtomicInteger buildAttempts = new AtomicInteger();
        CosmosClientCache cache = new CosmosClientCache(builder -> {
            buildAttempts.incrementAndGet();
            return mockClient();
        });
        try {
            CosmosAccountConfig accountConfig = new CosmosAccountConfig(
                "https://test.documents.azure.com:443/",
                new CosmosAccessTokenProviderAuthConfig(FailingConfigureProvider.class.getName(), Collections.emptyMap()),
                "test",
                true,
                Collections.emptyList());
            int closedBefore = FailingConfigureProvider.CLOSE_COUNT.get();

            assertThatThrownBy(() -> cache.getOrCreateClient(accountConfig, "configure-failure", null))
                .isSameAs(FailingConfigureProvider.FAILURE);
            assertThat(FailingConfigureProvider.CLOSE_COUNT.get()).isEqualTo(closedBefore + 1);
            assertThat(buildAttempts.get()).isZero();

            assertThatThrownBy(() -> cache.getOrCreateClient(accountConfig, "configure-failure", null))
                .isSameAs(FailingConfigureProvider.FAILURE);
            assertThat(buildAttempts.get()).isZero();
        } finally {
            cache.close();
        }
    }

    // ---------- Throughput control and source ----------

    @Test(groups = "unit")
    public void throughputControlAccountUsesItsOwnProvider() {
        Map<String, String> configs = sinkConfigWithProvider(TestTokenProvider.class.getName());
        configs.putAll(throughputControlAccountWithProvider(OtherTestTokenProvider.class.getName()));

        assertThat(errors(configs).values()).allMatch(List::isEmpty);

        CosmosSinkConfig sinkConfig = new CosmosSinkConfig(configs);
        CosmosAuthConfig mainAuth = sinkConfig.getAccountConfig().getCosmosAuthConfig();
        CosmosAuthConfig controlAuth = ((CosmosSDKThroughputControlConfig) sinkConfig.getThroughputControlConfig())
            .getThroughputControlAccountConfig()
            .getCosmosAuthConfig();

        assertThat(((CosmosAccessTokenProviderAuthConfig) mainAuth).getProviderClassName())
            .isEqualTo(TestTokenProvider.class.getName());
        assertThat(((CosmosAccessTokenProviderAuthConfig) controlAuth).getProviderClassName())
            .isEqualTo(OtherTestTokenProvider.class.getName());
        assertThat(mainAuth).isNotEqualTo(controlAuth);
    }

    @Test(groups = "unit")
    public void throughputControlValidationRequiresLoadableProviderClass() {
        String controlClassConfig = "azure.cosmos.throughputControl.auth.accessTokenProvider.class";

        assertThat(throughputControlProviderClassErrors(OtherTestTokenProvider.class.getName(), controlClassConfig)).isEmpty();
        assertThat(throughputControlProviderClassErrors("", controlClassConfig))
            .anyMatch(error -> error.contains("is required"));
        assertThat(throughputControlProviderClassErrors("com.example.DoesNotExist", controlClassConfig))
            .anyMatch(error -> error.contains("can not be found"));
        assertThat(throughputControlProviderClassErrors(NotAProvider.class.getName(), controlClassConfig))
            .anyMatch(error -> error.contains("must implement"));
    }

    @Test(groups = "unit")
    public void sourceValidationRequiresLoadableProviderClass() {
        assertThat(sourceErrors(sourceConfigWithProvider(TestTokenProvider.class.getName())).values()).allMatch(List::isEmpty);
        assertThat(sourceErrors(sourceConfigWithProvider("")).get(PROVIDER_CLASS_CONFIG))
            .anyMatch(error -> error.contains("is required"));
        assertThat(sourceErrors(sourceConfigWithProvider("com.example.DoesNotExist")).get(PROVIDER_CLASS_CONFIG))
            .anyMatch(error -> error.contains("can not be found"));
        assertThat(sourceErrors(sourceConfigWithProvider(NotAProvider.class.getName())).get(PROVIDER_CLASS_CONFIG))
            .anyMatch(error -> error.contains("must implement"));
    }

    @Test(groups = "unit")
    public void sourceTaskConfigPropagatesProviderAuthAndProviderSettings() {
        Map<String, String> connectorConfigs = sourceConfigWithProvider(TestTokenProvider.class.getName());
        connectorConfigs.put("my.provider.setting", "value");
        connectorConfigs.putAll(throughputControlAccountWithProvider(OtherTestTokenProvider.class.getName()));

        // Mirrors CosmosSourceConnector#taskConfigs: task configs are the connector's originals plus task settings.
        Map<String, String> taskConfigs = new CosmosSourceConfig(connectorConfigs).originalsStrings();
        taskConfigs.put(CosmosSourceTaskConfig.SOURCE_FEED_RANGE_TASK_UNITS, "[]");
        taskConfigs.put(CosmosSourceTaskConfig.SOURCE_TASK_ID, "task-0");

        CosmosSourceTaskConfig taskConfig = new CosmosSourceTaskConfig(taskConfigs);
        CosmosAccessTokenProviderAuthConfig mainAuth =
            (CosmosAccessTokenProviderAuthConfig) taskConfig.getAccountConfig().getCosmosAuthConfig();
        CosmosAccessTokenProviderAuthConfig controlAuth = (CosmosAccessTokenProviderAuthConfig)
            ((CosmosSDKThroughputControlConfig) taskConfig.getThroughputControlConfig())
                .getThroughputControlAccountConfig()
                .getCosmosAuthConfig();

        assertThat(mainAuth.getProviderClassName()).isEqualTo(TestTokenProvider.class.getName());
        assertThat(controlAuth.getProviderClassName()).isEqualTo(OtherTestTokenProvider.class.getName());

        TestTokenProvider provider = (TestTokenProvider) mainAuth.createProvider();
        assertThat(provider.configs.get("my.provider.setting")).isEqualTo("value");
        assertThat(provider.configs.get(CosmosSourceTaskConfig.SOURCE_TASK_ID)).isEqualTo("task-0");
        provider.close();
    }

    // ---------- Async token failures ----------

    @Test(groups = "unit")
    public void asyncTokenRequestIsLazyAndEmitsNullTokenAsError() {
        AtomicInteger calls = new AtomicInteger();
        CosmosAccessTokenProviderCredential credential = new CosmosAccessTokenProviderCredential(new NullTokenProvider() {
            @Override
            public CosmosAccessToken getAccessToken(List<String> scopes) {
                calls.incrementAndGet();
                return null;
            }
        });

        Mono<AccessToken> token = credential.getToken(new TokenRequestContext().addScopes("scope"));
        assertThat(calls.get()).isZero();

        assertThatThrownBy(token::block)
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("returned a null token");
        assertThat(calls.get()).isEqualTo(1);
    }

    @Test(groups = "unit")
    public void asyncProviderExceptionIsEmittedAsErrorAndLaterRequestSucceeds() {
        FlakyTokenProvider provider = new FlakyTokenProvider();
        CosmosAccessTokenProviderCredential credential = new CosmosAccessTokenProviderCredential(provider);
        TokenRequestContext request = new TokenRequestContext().addScopes("scope");

        Mono<AccessToken> failed = credential.getToken(request);
        assertThat(provider.calls.get()).isZero();
        assertThatThrownBy(failed::block).isSameAs(FlakyTokenProvider.FAILURE);

        AccessToken token = credential.getToken(request).block();
        assertThat(token.getToken()).isEqualTo("token-after-retry");
        assertThat(provider.calls.get()).isEqualTo(2);
    }

    @Test(groups = "unit")
    public void asyncProviderRunsOffCallerAndNonBlockingThreads() {
        FlakyTokenProvider provider = new FlakyTokenProvider();
        provider.calls.set(1);
        CosmosAccessTokenProviderCredential credential = new CosmosAccessTokenProviderCredential(provider);
        TokenRequestContext request = new TokenRequestContext().addScopes("scope");

        // Subscribe from a non-blocking scheduler, like a Netty event loop thread in the Cosmos client.
        List<String> subscriberThreads = new CopyOnWriteArrayList<>();
        Mono.defer(() -> {
                subscriberThreads.add(Thread.currentThread().getName());
                return credential.getToken(request);
            })
            .subscribeOn(Schedulers.parallel())
            .block();

        assertThat(subscriberThreads).hasSize(1);
        assertThat(provider.threadNames).hasSize(1);
        String providerThread = provider.threadNames.get(0);
        assertThat(providerThread)
            .isNotEqualTo(Thread.currentThread().getName())
            .isNotEqualTo(subscriberThreads.get(0))
            .startsWith("boundedElastic");
    }

    private static CosmosAsyncClient mockClient() {
        return Mockito.mock(CosmosAsyncClient.class, Mockito.withSettings().mockMaker(MockMakers.INLINE));
    }

    private static CosmosAccountConfig trackingAccountConfig(String providerId) {
        return new CosmosAccountConfig(
            "https://test.documents.azure.com:443/",
            new CosmosAccessTokenProviderAuthConfig(
                TrackingProvider.class.getName(),
                Collections.singletonMap(TrackingProvider.ID_CONFIG, providerId)),
            "test",
            true,
            Collections.emptyList());
    }

    private static Map<String, String> throughputControlAccountWithProvider(String providerClass) {
        Map<String, String> configs = new HashMap<>();
        configs.put("azure.cosmos.throughputControl.enabled", "true");
        configs.put("azure.cosmos.throughputControl.group.name", "group");
        configs.put("azure.cosmos.throughputControl.targetThroughput", "100");
        configs.put("azure.cosmos.throughputControl.globalControl.database.name", "db");
        configs.put("azure.cosmos.throughputControl.globalControl.container.name", "container");
        configs.put("azure.cosmos.throughputControl.account.endpoint", "https://control.documents.azure.com:443/");
        configs.put("azure.cosmos.throughputControl.auth.type", CosmosAuthType.ACCESS_TOKEN_PROVIDER.getName());
        configs.put("azure.cosmos.throughputControl.auth.accessTokenProvider.class", providerClass);
        return configs;
    }

    private static List<String> throughputControlProviderClassErrors(String providerClass, String controlClassConfig) {
        Map<String, String> configs = sinkConfigWithProvider(TestTokenProvider.class.getName());
        configs.putAll(throughputControlAccountWithProvider(providerClass));
        return errors(configs).get(controlClassConfig);
    }

    private static Map<String, String> sourceConfigWithProvider(String providerClass) {
        Map<String, String> configs = new HashMap<>();
        configs.put("azure.cosmos.account.endpoint", "https://test.documents.azure.com:443/");
        configs.put("azure.cosmos.auth.type", CosmosAuthType.ACCESS_TOKEN_PROVIDER.getName());
        configs.put(PROVIDER_CLASS_CONFIG, providerClass);
        configs.put("azure.cosmos.source.database.name", "db");
        configs.put("azure.cosmos.source.containers.includedList", Arrays.asList("container").toString());
        return configs;
    }

    private static Map<String, List<String>> sourceErrors(Map<String, String> configs) {
        Config config = new CosmosSourceConnector().validate(configs);
        return config.configValues().stream()
            .collect(Collectors.toMap(ConfigValue::name, ConfigValue::errorMessages));
    }

    private static List<String> providerClassErrors(String providerClass) {
        return errors(sinkConfigWithProvider(providerClass)).get(PROVIDER_CLASS_CONFIG);
    }

    private static Map<String, List<String>> errors(Map<String, String> configs) {
        Config config = new CosmosSinkConnector().validate(configs);
        return config.configValues().stream()
            .collect(Collectors.toMap(ConfigValue::name, ConfigValue::errorMessages));
    }

    private static Map<String, String> sinkConfigWithProvider(String providerClass) {
        Map<String, String> configs = new HashMap<>();
        configs.put("azure.cosmos.account.endpoint", "https://test.documents.azure.com:443/");
        configs.put("azure.cosmos.auth.type", CosmosAuthType.ACCESS_TOKEN_PROVIDER.getName());
        configs.put(PROVIDER_CLASS_CONFIG, providerClass);
        configs.put("azure.cosmos.sink.database.name", "db");
        configs.put("azure.cosmos.sink.containers.topicMap", "topic#container");
        return configs;
    }

    public static class TestTokenProvider implements CosmosAccessTokenProvider {
        private Map<String, ?> configs;
        private volatile boolean closed;

        @Override
        public void configure(Map<String, ?> configs) {
            this.configs = configs;
        }

        @Override
        public CosmosAccessToken getAccessToken(List<String> scopes) {
            return new CosmosAccessToken("token-for-" + String.join(",", scopes), EXPIRES_AT);
        }

        @Override
        public void close() {
            closed = true;
        }
    }

    public static class NullTokenProvider implements CosmosAccessTokenProvider {
        @Override
        public void configure(Map<String, ?> configs) {
        }

        @Override
        public CosmosAccessToken getAccessToken(List<String> scopes) {
            return null;
        }
    }

    public static class NotAProvider {
    }

    public static class OtherTestTokenProvider extends TestTokenProvider {
    }

    /**
     * Registers every instance under the id from its configs so tests can inspect providers created by reflection.
     */
    public static class TrackingProvider implements CosmosAccessTokenProvider {
        static final String ID_CONFIG = "test.tracking.provider.id";
        private static final Map<String, List<TrackingProvider>> INSTANCES = new ConcurrentHashMap<>();

        private final AtomicInteger closeCount = new AtomicInteger();

        static TrackingProvider get(String id) {
            List<TrackingProvider> providers = instances(id);
            assertThat(providers).hasSize(1);
            return providers.get(0);
        }

        static List<TrackingProvider> instances(String id) {
            return INSTANCES.getOrDefault(id, Collections.emptyList());
        }

        static int instanceCount(String id) {
            return instances(id).size();
        }

        @Override
        public void configure(Map<String, ?> configs) {
            INSTANCES.computeIfAbsent((String) configs.get(ID_CONFIG), id -> new CopyOnWriteArrayList<>()).add(this);
        }

        @Override
        public CosmosAccessToken getAccessToken(List<String> scopes) {
            return new CosmosAccessToken("token", EXPIRES_AT);
        }

        @Override
        public void close() {
            closeCount.incrementAndGet();
        }
    }

    public static class FailingConfigureProvider implements CosmosAccessTokenProvider {
        static final RuntimeException FAILURE = new IllegalArgumentException("bad provider settings");
        static final AtomicInteger CLOSE_COUNT = new AtomicInteger();

        @Override
        public void configure(Map<String, ?> configs) {
            throw FAILURE;
        }

        @Override
        public CosmosAccessToken getAccessToken(List<String> scopes) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void close() {
            CLOSE_COUNT.incrementAndGet();
        }
    }

    /**
     * Fails the first request, then succeeds; records the thread each request ran on.
     */
    public static class FlakyTokenProvider implements CosmosAccessTokenProvider {
        static final RuntimeException FAILURE = new IllegalStateException("token source unavailable");

        private final AtomicInteger calls = new AtomicInteger();
        private final List<String> threadNames = new CopyOnWriteArrayList<>();

        @Override
        public void configure(Map<String, ?> configs) {
        }

        @Override
        public CosmosAccessToken getAccessToken(List<String> scopes) {
            threadNames.add(Thread.currentThread().getName());
            if (calls.incrementAndGet() == 1) {
                throw FAILURE;
            }
            return new CosmosAccessToken("token-after-retry", EXPIRES_AT);
        }
    }
}
