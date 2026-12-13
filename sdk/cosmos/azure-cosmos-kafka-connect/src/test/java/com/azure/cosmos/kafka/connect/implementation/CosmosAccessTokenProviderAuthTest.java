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
import org.testng.SkipException;
import org.testng.annotations.Test;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;
import java.io.ByteArrayOutputStream;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.jar.JarFile;
import java.util.stream.Collectors;
import java.util.stream.Stream;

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

    // ---------- Kafka Connect plugin class loading ----------

    @Test(groups = "unit")
    public void providerIsLoadedThroughContextClassLoader() throws Exception {
        try (URLClassLoader pluginLoader = compileExternalProviders()) {
            String providerClass = "external.ExternalProvider";

            // Not visible to the connector's own class loader...
            assertThat(CosmosAccessTokenProviderAuthConfig.validateProviderClass(providerClass)).contains("can not be found");

            // ...but loadable through the context class loader, as under the Kafka Connect plugin class loader.
            withContextClassLoader(pluginLoader, () -> {
                assertThat(CosmosAccessTokenProviderAuthConfig.validateProviderClass(providerClass)).isNull();

                CosmosAccessTokenProvider provider = new CosmosAccessTokenProviderAuthConfig(
                    providerClass, Collections.singletonMap("token", "external-token")).createProvider();
                assertThat(provider.getClass().getClassLoader()).isSameAs(pluginLoader);
                assertThat(provider.getAccessToken(Collections.singletonList("scope")).getToken()).isEqualTo("external-token");
            });
        }
    }

    @Test(groups = "unit")
    public void pluginProviderClassErrorsAreClear() throws Exception {
        try (URLClassLoader pluginLoader = compileExternalProviders()) {
            withContextClassLoader(pluginLoader, () -> {
                assertThat(CosmosAccessTokenProviderAuthConfig.validateProviderClass("external.DoesNotExist"))
                    .contains("can not be found");
                assertThat(CosmosAccessTokenProviderAuthConfig.validateProviderClass("external.NotAProvider"))
                    .contains("must implement");

                assertThat(CosmosAccessTokenProviderAuthConfig.validateProviderClass("external.PrivateConstructorProvider"))
                    .isNull();
                assertThatThrownBy(() -> createProvider("external.PrivateConstructorProvider"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("public no-argument constructor");
            });
        }
    }

    @Test(groups = "unit")
    public void pluginProviderWithMissingDependencyFailsWithClearError() throws Exception {
        try (URLClassLoader pluginLoader = compileExternalProviders()) {
            withContextClassLoader(pluginLoader, () -> {
                // The provider's superclass is missing, so the provider itself can not be loaded.
                assertThat(CosmosAccessTokenProviderAuthConfig.validateProviderClass("external.MissingSuperclassProvider"))
                    .contains("or one of its dependencies could not be loaded")
                    .contains("external/MissingBase");

                // The provider loads, but a class it uses at construction time is missing.
                assertThatThrownBy(() -> createProvider("external.MissingDependencyProvider"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("or one of its dependencies could not be loaded")
                    .hasMessageContaining("external/MissingDependency")
                    .hasCauseInstanceOf(NoClassDefFoundError.class);
            });
        }
    }

    private static CosmosAccessTokenProvider createProvider(String providerClass) {
        return new CosmosAccessTokenProviderAuthConfig(providerClass, Collections.emptyMap()).createProvider();
    }

    private static void withContextClassLoader(ClassLoader classLoader, Runnable action) {
        Thread thread = Thread.currentThread();
        ClassLoader original = thread.getContextClassLoader();
        thread.setContextClassLoader(classLoader);
        try {
            action.run();
        } finally {
            thread.setContextClassLoader(original);
        }
    }

    /**
     * Compiles provider classes into a separate directory, like a provider jar on a Kafka Connect plugin path, and
     * removes the classes that represent dependencies missing from the plugin path.
     */
    private static URLClassLoader compileExternalProviders() throws Exception {
        Path classesDir = compileExternalProviders(
            Paths.get(CosmosAccessTokenProvider.class.getProtectionDomain().getCodeSource().getLocation().toURI()));

        Files.delete(classesDir.resolve("external").resolve("MissingBase.class"));
        Files.delete(classesDir.resolve("external").resolve("MissingDependency.class"));

        return new URLClassLoader(
            new URL[] { classesDir.toUri().toURL() },
            CosmosAccessTokenProvider.class.getClassLoader());
    }

    /**
     * Compiles the external provider classes against the given connector classes or jar and returns the output
     * directory, which plays the role of a provider jar on the Kafka Connect plugin path.
     */
    private static Path compileExternalProviders(Path connectorClasspath) throws Exception {
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) {
            throw new SkipException("A JDK is required to compile the external provider classes");
        }

        String providerInterface = CosmosAccessTokenProvider.class.getName();
        String accessToken = CosmosAccessToken.class.getName();
        String tokenMethod = "public " + accessToken + " getAccessToken(java.util.List<String> scopes) {"
            + " return new " + accessToken + "(\"token\", java.time.OffsetDateTime.now().plusHours(1)); }";
        String configureMethod = "public void configure(java.util.Map<String, ?> configs) { }";

        Map<String, String> sources = new HashMap<>();
        sources.put("ExternalProvider", "public class ExternalProvider implements " + providerInterface + " {"
            + " private String token;"
            + " public void configure(java.util.Map<String, ?> configs) { token = (String) configs.get(\"token\"); }"
            + " public " + accessToken + " getAccessToken(java.util.List<String> scopes) {"
            + " return new " + accessToken + "(token, java.time.OffsetDateTime.now().plusHours(1)); } }");
        sources.put("NotAProvider", "public class NotAProvider { }");
        sources.put("PrivateConstructorProvider", "public class PrivateConstructorProvider implements " + providerInterface
            + " { private PrivateConstructorProvider() { } " + configureMethod + " " + tokenMethod + " }");
        sources.put("MissingBase", "public abstract class MissingBase implements " + providerInterface + " { }");
        sources.put("MissingSuperclassProvider", "public class MissingSuperclassProvider extends MissingBase {"
            + " " + configureMethod + " " + tokenMethod + " }");
        sources.put("MissingDependency", "public class MissingDependency { }");
        sources.put("MissingDependencyProvider", "public class MissingDependencyProvider implements " + providerInterface
            + " { private final Object dependency = new MissingDependency(); " + configureMethod + " " + tokenMethod + " }");

        Path sourceDir = Files.createTempDirectory("cosmos-provider-src");
        Path classesDir = Files.createTempDirectory("cosmos-provider-plugin");
        List<String> sourceFiles = new ArrayList<>();
        for (Map.Entry<String, String> source : sources.entrySet()) {
            Path file = sourceDir.resolve(source.getKey() + ".java");
            Files.write(file, ("package external; " + source.getValue()).getBytes(StandardCharsets.UTF_8));
            sourceFiles.add(file.toString());
        }

        List<String> arguments = new ArrayList<>(
            Arrays.asList("-classpath", connectorClasspath.toString(), "-d", classesDir.toString()));
        arguments.addAll(sourceFiles);
        ByteArrayOutputStream compilerOutput = new ByteArrayOutputStream();
        int result = compiler.run(null, compilerOutput, compilerOutput, arguments.toArray(new String[0]));
        assertThat(result).as(compilerOutput.toString(StandardCharsets.UTF_8.name())).isZero();
        return classesDir;
    }

    // ---------- Shaded connector artifact ----------

    @Test(groups = "unit")
    public void externalProviderWorksWithShadedConnectorArtifact() throws Exception {
        Path shadedJar = findShadedConnectorJar();
        Path providerClasses = compileExternalProviders(shadedJar);

        // Kafka Connect loads a plugin directory (connector jar plus provider jar) in one isolated, child-first class
        // loader and makes it the thread context class loader while the connector runs.
        try (URLClassLoader pluginLoader = new PluginClassLoader(
            new URL[] { shadedJar.toUri().toURL(), providerClasses.toUri().toURL() },
            CosmosAccessTokenProviderAuthTest.class.getClassLoader())) {

            withContextClassLoader(pluginLoader, () -> {
                try {
                    Class<?> authConfigClass =
                        pluginLoader.loadClass(CosmosAccessTokenProviderAuthConfig.class.getName());
                    Class<?> credentialClass =
                        pluginLoader.loadClass(CosmosAccessTokenProviderCredential.class.getName());
                    Class<?> providerInterface = pluginLoader.loadClass(CosmosAccessTokenProvider.class.getName());
                    assertThat(authConfigClass.getClassLoader()).isSameAs(pluginLoader);
                    assertThat(providerInterface.getClassLoader()).isSameAs(pluginLoader);

                    // The connector's azure-core is relocated, which is why the provider API uses only JDK types.
                    Class<?> tokenRequestContextClass =
                        pluginLoader.loadClass(SHADING_PREFIX + "." + TokenRequestContext.class.getName());
                    Method getTokenSync = credentialClass.getMethod("getTokenSync", tokenRequestContextClass);

                    Method validate = authConfigClass.getMethod("validateProviderClass", String.class);
                    assertThat(validate.invoke(null, "external.ExternalProvider")).isNull();
                    assertThat((String) validate.invoke(null, "external.NotAProvider")).contains("must implement");
                    assertThat((String) validate.invoke(null, "external.DoesNotExist")).contains("can not be found");

                    Object authConfig = authConfigClass
                        .getConstructor(String.class, Map.class)
                        .newInstance("external.ExternalProvider", Collections.singletonMap("token", "shaded-token"));
                    Object provider = authConfigClass.getMethod("createProvider").invoke(authConfig);
                    assertThat(provider.getClass().getName()).isEqualTo("external.ExternalProvider");
                    assertThat(provider.getClass().getClassLoader()).isSameAs(pluginLoader);

                    Object credential = credentialClass.getConstructor(providerInterface).newInstance(provider);
                    Object requestContext = tokenRequestContextClass.getConstructor().newInstance();
                    tokenRequestContextClass
                        .getMethod("addScopes", String[].class)
                        .invoke(requestContext, (Object) new String[] { "https://cosmos.azure.com/.default" });
                    Object accessToken = getTokenSync.invoke(credential, requestContext);
                    assertThat(accessToken.getClass().getName())
                        .isEqualTo(SHADING_PREFIX + "." + AccessToken.class.getName());
                    assertThat(accessToken.getClass().getMethod("getToken").invoke(accessToken)).isEqualTo("shaded-token");

                    credentialClass.getMethod("close").invoke(credential);
                } catch (ReflectiveOperationException e) {
                    throw new AssertionError(e);
                }
            });
        }
    }

    private static final String SHADING_PREFIX = "azure_cosmos_kafka_connect";

    /**
     * Finds the shaded connector jar that {@code mvn package} builds (the unit tests run in the verify phase, after it).
     */
    private static Path findShadedConnectorJar() throws Exception {
        Path target = Paths.get(CosmosAccessTokenProvider.class.getProtectionDomain().getCodeSource().getLocation().toURI())
            .getParent();
        try (Stream<Path> files = Files.list(target)) {
            List<Path> jars = files
                .filter(path -> {
                    String name = path.getFileName().toString();
                    return name.startsWith("azure-cosmos-kafka-connect-") && name.endsWith(".jar")
                        && !name.endsWith("-sources.jar") && !name.endsWith("-javadoc.jar");
                })
                .collect(Collectors.toList());
            for (Path jar : jars) {
                try (JarFile jarFile = new JarFile(jar.toFile())) {
                    if (jarFile.getEntry(SHADING_PREFIX + "/com/azure/core/credential/AccessToken.class") != null) {
                        return jar;
                    }
                }
            }
        }

        throw new SkipException("The shaded connector jar was not found in " + target + "; run 'mvn package' first");
    }

    /**
     * Child-first class loader that, like Kafka Connect's PluginClassLoader, takes only JDK, Kafka and SLF4J classes
     * from the worker class path and everything else from the plugin directory.
     */
    private static final class PluginClassLoader extends URLClassLoader {
        PluginClassLoader(URL[] urls, ClassLoader parent) {
            super(urls, parent);
        }

        @Override
        protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
            synchronized (getClassLoadingLock(name)) {
                if (name.startsWith("java.") || name.startsWith("javax.") || name.startsWith("org.apache.kafka.")
                    || name.startsWith("org.slf4j.")) {
                    return super.loadClass(name, resolve);
                }

                Class<?> loaded = findLoadedClass(name);
                if (loaded == null) {
                    try {
                        loaded = findClass(name);
                    } catch (ClassNotFoundException e) {
                        loaded = super.loadClass(name, false);
                    }
                }
                if (resolve) {
                    resolveClass(loaded);
                }
                return loaded;
            }
        }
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
