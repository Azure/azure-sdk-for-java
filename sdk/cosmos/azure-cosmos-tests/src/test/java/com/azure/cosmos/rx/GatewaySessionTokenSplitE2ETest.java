// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.cosmos.rx;

import com.azure.cosmos.ConsistencyLevel;
import com.azure.cosmos.CosmosAsyncClient;
import com.azure.cosmos.CosmosAsyncContainer;
import com.azure.cosmos.CosmosAsyncDatabase;
import com.azure.cosmos.CosmosBridgeInternal;
import com.azure.cosmos.CosmosClientBuilder;
import com.azure.cosmos.CosmosEndToEndOperationLatencyPolicyConfigBuilder;
import com.azure.cosmos.CosmosException;
import com.azure.cosmos.CosmosRegionSwitchHint;
import com.azure.cosmos.SessionRetryOptionsBuilder;
import com.azure.cosmos.SplitTimeoutException;
import com.azure.cosmos.implementation.ConsistencyTestsBase;
import com.azure.cosmos.implementation.DatabaseAccount;
import com.azure.cosmos.implementation.GlobalEndpointManager;
import com.azure.cosmos.implementation.HttpConstants;
import com.azure.cosmos.implementation.ISessionToken;
import com.azure.cosmos.implementation.PartitionKeyRange;
import com.azure.cosmos.implementation.RxDocumentClientImpl;
import com.azure.cosmos.implementation.RxGatewayStoreModel;
import com.azure.cosmos.implementation.RxStoreModel;
import com.azure.cosmos.implementation.SessionTokenHelper;
import com.azure.cosmos.implementation.apachecommons.lang.tuple.ImmutablePair;
import com.azure.cosmos.implementation.caches.RxPartitionKeyRangeCache;
import com.azure.cosmos.implementation.directconnectivity.ReflectionUtils;
import com.azure.cosmos.implementation.http.HttpClient;
import com.azure.cosmos.implementation.http.HttpRequest;
import com.azure.cosmos.implementation.http.HttpResponse;
import com.azure.cosmos.implementation.routing.CollectionRoutingMap;
import com.azure.cosmos.implementation.routing.PartitionKeyInternal;
import com.azure.cosmos.models.CosmosContainerProperties;
import com.azure.cosmos.models.CosmosContainerRequestOptions;
import com.azure.cosmos.models.CosmosItemRequestOptions;
import com.azure.cosmos.models.CosmosItemResponse;
import com.azure.cosmos.models.PartitionKey;
import com.azure.cosmos.models.PartitionKeyDefinition;
import com.azure.cosmos.models.ThroughputProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.mockito.Mockito;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.ITestContext;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Factory;
import org.testng.annotations.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import java.net.URI;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.StreamSupport;

import static com.azure.cosmos.rx.GatewaySessionTokenE2ETestSupport.OVERSIZED_TOKEN_MIN_BYTES;
import static com.azure.cosmos.rx.GatewaySessionTokenE2ETestSupport.WAIT;
import static com.azure.cosmos.rx.GatewaySessionTokenE2ETestSupport.assertAttemptsUseExpectedTransport;
import static com.azure.cosmos.rx.GatewaySessionTokenE2ETestSupport.assertExpectedTransportUsed;
import static com.azure.cosmos.rx.GatewaySessionTokenE2ETestSupport.assertReadSessionNotAvailable;
import static com.azure.cosmos.rx.GatewaySessionTokenE2ETestSupport.assertScopedSuccess;
import static com.azure.cosmos.rx.GatewaySessionTokenE2ETestSupport.awaitThinClientProbe;
import static com.azure.cosmos.rx.GatewaySessionTokenE2ETestSupport.buildOversizedCompoundToken;
import static com.azure.cosmos.rx.GatewaySessionTokenE2ETestSupport.cleanupDatabaseOrContainers;
import static com.azure.cosmos.rx.GatewaySessionTokenE2ETestSupport.createAdvancedBarrierToken;
import static com.azure.cosmos.rx.GatewaySessionTokenE2ETestSupport.decodeRntbdSessionToken;
import static com.azure.cosmos.rx.GatewaySessionTokenE2ETestSupport.readableRegions;
import static com.azure.cosmos.rx.GatewaySessionTokenE2ETestSupport.resolveExpectedTransport;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class GatewaySessionTokenSplitE2ETest {
    private static final Logger LOGGER = LoggerFactory.getLogger(GatewaySessionTokenSplitE2ETest.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final Duration SPLIT_WAIT = Duration.ofMinutes(15);
    private static final Duration SPLIT_POLL_INTERVAL = Duration.ofSeconds(10);

    private final CosmosClientBuilder builder;
    private boolean useThinClient;
    private CosmosAsyncClient staleReader;
    private CosmosAsyncClient observer;
    private String databaseId;
    private boolean createdOwnDatabase;
    private String containerId;
    private CosmosAsyncContainer staleContainer;
    private CosmosAsyncContainer currentContainer;
    private String collectionRid;
    private PartitionKeyDefinition partitionKeyDefinition;
    private CollectionRoutingMap beforeSplit;
    private String parentId;
    private ISessionToken parentSessionToken;
    private Map<String, ISessionToken> childProgress;
    private PartitionKeyRange child;
    private ObjectNode childItem;

    @Factory(dataProvider = "clientBuildersWithGatewayAndHttp2", dataProviderClass = TestSuiteBase.class)
    public GatewaySessionTokenSplitE2ETest(CosmosClientBuilder builder) {
        this.builder = builder.consistencyLevel(ConsistencyLevel.SESSION)
            .sessionRetryOptions(new SessionRetryOptionsBuilder()
                .regionSwitchHint(CosmosRegionSwitchHint.REMOTE_REGION_PREFERRED)
                .maxRetriesPerRegion(1)
                .minTimeoutPerRegion(Duration.ofMillis(100))
                .build());
    }

    @BeforeClass(groups = {"split", "thinclientEndpointProbe"}, timeOut = 1200000)
    public void beforeClass(ITestContext context) throws Exception {
        try {
            staleReader = builder.buildAsyncClient();
            GlobalEndpointManager globalEndpointManager = internal(staleReader).getGlobalEndpointManager();
            DatabaseAccount account = globalEndpointManager.getLatestDatabaseAccount();
            useThinClient = resolveExpectedTransport(staleReader, context);

            List<String> regions = readableRegions(staleReader, useThinClient);
            assertThat(regions)
                .as("The account must advertise at least one readable region for "
                    + (useThinClient ? "Gateway V2" : "Gateway V1"))
                .isNotEmpty();
            String region = regions.get(0);
            String regionalEndpoint = StreamSupport.stream(account.getReadableLocations().spliterator(), false)
                .filter(location -> region.equals(location.getName()))
                .findFirst().orElseThrow(() -> new IllegalStateException("No classic endpoint for " + region))
                .getEndpoint();
            assertThat(URI.create(regionalEndpoint).getHost())
                .as("Use a global ACCOUNT_HOST so the observer's regional endpoint has a separate cache")
                .isNotEqualTo(internal(staleReader).getServiceEndpoint().getHost());

            observer = builder.endpoint(regionalEndpoint)
                .preferredRegions(Collections.singletonList(region))
                .buildAsyncClient();
            if (useThinClient) {
                awaitThinClientProbe(observer);
            }
            assertThat(ReflectionUtils.getRoutingMapAsyncCacheNonBlocking(cache(staleReader)))
                .isNotSameAs(ReflectionUtils.getRoutingMapAsyncCacheNonBlocking(cache(observer)));

            String sharedDbId = TestSuiteBase.getSharedDatabaseId();
            CosmosAsyncDatabase database;
            if (sharedDbId != null) {
                database = staleReader.getDatabase(sharedDbId);
                createdOwnDatabase = false;
            } else {
                database = TestSuiteBase.createTestDatabase(staleReader, "compound-session-split");
                createdOwnDatabase = true;
            }
            databaseId = database.getId();
            containerId = "session-split-" + UUID.randomUUID();
            CosmosContainerProperties properties = new CosmosContainerProperties(containerId, "/pk");
            staleContainer = TestSuiteBase.createCollection(
                database, properties, new CosmosContainerRequestOptions(), 400, observer);
            currentContainer = observer.getDatabase(database.getId()).getContainer(containerId);
            CosmosContainerProperties actual = staleContainer.read().block(WAIT).getProperties();
            collectionRid = actual.getResourceId();
            partitionKeyDefinition = actual.getPartitionKeyDefinition();
            assertThat(awaitContainer(currentContainer).getResourceId()).isEqualTo(collectionRid);

            beforeSplit = routingMap(staleReader, null);
            assertThat(beforeSplit.getOrderedPartitionKeyRanges()).hasSize(1);
            PartitionKeyRange parent = beforeSplit.getOrderedPartitionKeyRanges().get(0);
            parentId = parent.getId();
            ObjectNode preSplitItem = itemInRange(beforeSplit, parentId, "before-split");
            CosmosItemResponse<ObjectNode> created = currentContainer.createItem(preSplitItem).block(WAIT);
            assertExpectedTransportUsed(created.getDiagnostics(), useThinClient);
            String[] parentParts = created.getSessionToken().split(":", 2);
            assertThat(parentParts).hasSize(2);
            assertThat(parentParts[0]).isEqualTo(parentId);
            parentSessionToken = SessionTokenHelper.parse(parentParts[1]);
            CosmosItemResponse<ObjectNode> read = staleContainer.readItem(
                preSplitItem.get("id").asText(),
                new PartitionKey(preSplitItem.get("pk").asText()),
                ObjectNode.class).block(WAIT);
            assertExpectedTransportUsed(read.getDiagnostics(), useThinClient);
            assertThat(routingMap(staleReader, null)).isSameAs(beforeSplit);

            // Trigger 1 real partition split and seed items on both child partitions.
            TestSuiteBase.executeControlPlaneWithRetry(
                () -> currentContainer.replaceThroughput(ThroughputProperties.createManualThroughput(10100))
                    .block(WAIT));
            CollectionRoutingMap afterSplit = awaitSplit(observer);
            List<PartitionKeyRange> children = afterSplit.getOrderedPartitionKeyRanges();
            assertThat(children).hasSize(2).allSatisfy(range -> assertThat(range.getParents()).contains(parentId));
            assertThat(children.get(0).getMinInclusive()).isEqualTo(parent.getMinInclusive());
            assertThat(children.get(0).getMaxExclusive()).isEqualTo(children.get(1).getMinInclusive());
            assertThat(children.get(1).getMaxExclusive()).isEqualTo(parent.getMaxExclusive());
            assertThat(afterSplit.tryGetRangeByPartitionKeyRangeId(parentId)).isNull();

            childProgress = new LinkedHashMap<>();
            Map<String, ObjectNode> childItems = new LinkedHashMap<>();
            for (PartitionKeyRange range : children) {
                ObjectNode item = itemInRange(afterSplit, range.getId(), "child-" + range.getId());
                CosmosItemResponse<ObjectNode> childCreated = currentContainer.createItem(item).block(WAIT);
                assertExpectedTransportUsed(childCreated.getDiagnostics(), useThinClient);
                String[] parts = childCreated.getSessionToken().split(":", 2);
                assertThat(parts[0]).isEqualTo(range.getId());
                childProgress.put(parts[0], SessionTokenHelper.parse(parts[1]));
                childItems.put(range.getId(), item);
            }
            child = children.get(0);
            childItem = childItems.get(child.getId());
        } catch (Throwable t) {
            closeClients();
            throw t;
        }
    }

    @Test(groups = {"split", "thinclientEndpointProbe"}, priority = 1, timeOut = 180000)
    public void staleReaderRefreshesOnceForChildCompoundToken() throws Exception {
        String childCompound = buildOversizedCompoundToken(childProgress, OVERSIZED_TOKEN_MIN_BYTES);
        assertThat(childCompound.length()).isGreaterThan(32 * 1024);
        assertStale(staleReader, beforeSplit, parentId, child.getId());

        try (RequestRecorder recorder = new RequestRecorder(staleReader)) {
            CosmosItemRequestOptions options = new CosmosItemRequestOptions().setSessionToken(childCompound)
                .setCosmosEndToEndOperationLatencyPolicyConfig(
                    new CosmosEndToEndOperationLatencyPolicyConfigBuilder(Duration.ofSeconds(20)).build());
            CosmosItemResponse<ObjectNode> response = staleContainer.readItem(
                childItem.get("id").asText(),
                new PartitionKey(childItem.get("pk").asText()),
                options,
                ObjectNode.class).block(WAIT);
            LOGGER.info("Stale-reader request order: {}", recorder.requestOrder);
            assertThat(recorder.requestOrder)
                .as("Only the second logical lookup should fetch metadata before the document request")
                .startsWith("lookup(false)", "lookup(true)", "pkranges").contains("document");
            assertItemMatches(response.getItem(), childItem);
            assertScopedSuccess(response.getDiagnostics(), useThinClient, options.getSessionToken(), childCompound);
            assertThat(routingMap(staleReader, null).tryGetRangeByPartitionKeyRangeId(child.getId())).isNotNull();
            String expected = child.getId() + ":" + childProgress.get(child.getId()).convertToString();
            assertThat(recorder.requests).isNotEmpty().allSatisfy(attempt ->
                assertThat(attempt.getRight()).isEqualTo(expected));
            assertAttemptsUseExpectedTransport(recorder.requests, useThinClient);
        }
    }

    @Test(groups = {"split", "thinclientEndpointProbe"}, priority = 2, timeOut = 180000)
    public void freshReaderMergesParentAndChildCompoundProgress() throws Exception {
        ISessionToken higherParentToken = childProgress.get(child.getId());
        ISessionToken lowerChildToken = higherParentToken.getLSN() > 1
            ? ConsistencyTestsBase.createSessionToken(higherParentToken, higherParentToken.getLSN() - 1)
            : higherParentToken;
        Map<String, ISessionToken> higherParentAndLowerChild = new LinkedHashMap<>();
        higherParentAndLowerChild.put(parentId, higherParentToken);
        higherParentAndLowerChild.put(child.getId(), lowerChildToken);
        String compoundToken = buildOversizedCompoundToken(higherParentAndLowerChild, OVERSIZED_TOKEN_MIN_BYTES);
        assertThat(compoundToken.length()).isGreaterThan(32 * 1024);

        try (RequestRecorder recorder = new RequestRecorder(staleReader)) {
            CosmosItemRequestOptions options = new CosmosItemRequestOptions().setSessionToken(compoundToken)
                .setCosmosEndToEndOperationLatencyPolicyConfig(
                    new CosmosEndToEndOperationLatencyPolicyConfigBuilder(Duration.ofSeconds(20)).build());
            CosmosItemResponse<ObjectNode> response = staleContainer.readItem(
                childItem.get("id").asText(),
                new PartitionKey(childItem.get("pk").asText()),
                options,
                ObjectNode.class).block(WAIT);
            assertItemMatches(response.getItem(), childItem);
            assertScopedSuccess(response.getDiagnostics(), useThinClient, options.getSessionToken(), compoundToken);
            assertThat(recorder.requestOrder).contains("lookup(false)").doesNotContain("lookup(true)");
            String expectedMergedWire = child.getId() + ":" + higherParentToken.merge(lowerChildToken).convertToString();
            assertThat(recorder.requests).isNotEmpty().allSatisfy(attempt ->
                assertThat(attempt.getRight()).isEqualTo(expectedMergedWire));
            assertAttemptsUseExpectedTransport(recorder.requests, useThinClient);
        }
    }

    @Test(groups = {"split", "thinclientEndpointProbe"}, priority = 3, timeOut = 180000)
    public void parentOnlyCompoundTokenReKeysAndEnforcesAdvancedBarrier() throws Exception {
        // 1. Non-advanced parent-only compound token preserves parent progress for the child range.
        String parentOnlyCompound = buildOversizedCompoundToken(
            Collections.singletonMap(parentId, parentSessionToken), OVERSIZED_TOKEN_MIN_BYTES);
        assertThat(parentOnlyCompound.length()).isGreaterThan(32 * 1024);
        try (RequestRecorder recorder = new RequestRecorder(staleReader)) {
            CosmosItemRequestOptions options = new CosmosItemRequestOptions().setSessionToken(parentOnlyCompound)
                .setCosmosEndToEndOperationLatencyPolicyConfig(
                    new CosmosEndToEndOperationLatencyPolicyConfigBuilder(Duration.ofSeconds(20)).build());
            CosmosItemResponse<ObjectNode> response = staleContainer.readItem(
                childItem.get("id").asText(),
                new PartitionKey(childItem.get("pk").asText()),
                options,
                ObjectNode.class).block(WAIT);
            assertItemMatches(response.getItem(), childItem);
            assertScopedSuccess(response.getDiagnostics(), useThinClient, options.getSessionToken(), parentOnlyCompound);
            String expectedParentWire = child.getId() + ":" + parentSessionToken.convertToString();
            assertThat(recorder.requests).isNotEmpty().allSatisfy(attempt ->
                assertThat(attempt.getRight()).isEqualTo(expectedParentWire));
            assertAttemptsUseExpectedTransport(recorder.requests, useThinClient);
        }

        // 2. Advanced parent-only barrier is enforced on the child range (404/1002).
        ISessionToken advancedParentToken = createAdvancedBarrierToken(
            parentSessionToken, childProgress.get(child.getId()));
        String advancedParentCompound = buildOversizedCompoundToken(
            Collections.singletonMap(parentId, advancedParentToken), OVERSIZED_TOKEN_MIN_BYTES);
        assertThat(advancedParentCompound.length()).isGreaterThan(32 * 1024);
        LOGGER.info(
            "Testing parent-only split barrier: parentId={}, childId={}, parentToken={}, childToken={}, advancedParentToken={}",
            parentId,
            child.getId(),
            parentSessionToken.convertToString(),
            childProgress.get(child.getId()).convertToString(),
            advancedParentToken.convertToString());
        try (RequestRecorder recorder = new RequestRecorder(staleReader)) {
            CosmosItemRequestOptions options = new CosmosItemRequestOptions().setSessionToken(advancedParentCompound);
            assertThatThrownBy(() -> staleContainer.readItem(
                childItem.get("id").asText(),
                new PartitionKey(childItem.get("pk").asText()),
                options,
                ObjectNode.class).block(WAIT))
                .satisfies(error -> assertReadSessionNotAvailable(error, useThinClient));
            assertThat(options.getSessionToken()).isEqualTo(advancedParentCompound);
            String expectedAdvancedWire = child.getId() + ":" + advancedParentToken.convertToString();
            assertThat(recorder.requests).isNotEmpty().allSatisfy(attempt ->
                assertThat(attempt.getRight()).isEqualTo(expectedAdvancedWire));
            assertAttemptsUseExpectedTransport(recorder.requests, useThinClient);
        }
    }

    @Test(groups = {"split", "thinclientEndpointProbe"}, priority = 4, timeOut = 180000)
    public void step5StaleReaderSkipsRetryWhenChildResponseSatisfiesBarrier() throws Exception {
        ReflectionUtils.getRoutingMapAsyncCacheNonBlocking(cache(staleReader)).set(collectionRid, beforeSplit);
        assertStale(staleReader, beforeSplit, parentId, child.getId());

        Map<String, ISessionToken> parentAndCaughtUpChildProgress = new LinkedHashMap<>();
        parentAndCaughtUpChildProgress.put(parentId, parentSessionToken);
        parentAndCaughtUpChildProgress.put(child.getId(), childProgress.get(child.getId()));
        String compoundToken = buildOversizedCompoundToken(parentAndCaughtUpChildProgress, OVERSIZED_TOKEN_MIN_BYTES);
        assertThat(compoundToken.length()).isGreaterThan(32 * 1024);

        try (RequestRecorder recorder = new RequestRecorder(staleReader)) {
            CosmosItemRequestOptions options = new CosmosItemRequestOptions().setSessionToken(compoundToken);
            CosmosItemResponse<ObjectNode> response = staleContainer.readItem(
                childItem.get("id").asText(),
                new PartitionKey(childItem.get("pk").asText()),
                options,
                ObjectNode.class).block(WAIT);
            assertItemMatches(response.getItem(), childItem);
            assertScopedSuccess(response.getDiagnostics(), useThinClient, options.getSessionToken(), compoundToken);
            assertThat(routingMap(staleReader, null).tryGetRangeByPartitionKeyRangeId(child.getId())).isNotNull();
            assertThat(recorder.requests).hasSize(1);
            assertThat(recorder.requests.get(0).getRight())
                .isEqualTo(parentId + ":" + parentSessionToken.convertToString());
            assertAttemptsUseExpectedTransport(recorder.requests, useThinClient);
        }
    }

    @Test(groups = {"split", "thinclientEndpointProbe"}, priority = 5, timeOut = 180000)
    public void step5StaleReaderRetriesOnceWhenChildResponseLagsBarrier() throws Exception {
        ReflectionUtils.getRoutingMapAsyncCacheNonBlocking(cache(staleReader)).set(collectionRid, beforeSplit);
        assertStale(staleReader, beforeSplit, parentId, child.getId());

        ISessionToken advancedChildToken = createAdvancedBarrierToken(
            parentSessionToken, childProgress.get(child.getId()));
        Map<String, ISessionToken> parentAndAdvancedChildProgress = new LinkedHashMap<>();
        parentAndAdvancedChildProgress.put(parentId, parentSessionToken);
        parentAndAdvancedChildProgress.put(child.getId(), advancedChildToken);
        String compoundToken = buildOversizedCompoundToken(parentAndAdvancedChildProgress, OVERSIZED_TOKEN_MIN_BYTES);
        assertThat(compoundToken.length()).isGreaterThan(32 * 1024);
        LOGGER.info(
            "Testing Step 5 stale parent+child split verification: parentId={}, childId={}, parentToken={}, advancedChildToken={}",
            parentId,
            child.getId(),
            parentSessionToken.convertToString(),
            advancedChildToken.convertToString());

        try (RequestRecorder recorder = new RequestRecorder(staleReader)) {
            CosmosItemRequestOptions options = new CosmosItemRequestOptions().setSessionToken(compoundToken);
            assertThatThrownBy(() -> staleContainer.readItem(
                childItem.get("id").asText(),
                new PartitionKey(childItem.get("pk").asText()),
                options,
                ObjectNode.class).block(WAIT))
                .satisfies(error -> assertReadSessionNotAvailable(error, useThinClient));
            assertThat(options.getSessionToken()).isEqualTo(compoundToken);
            assertThat(routingMap(staleReader, null).tryGetRangeByPartitionKeyRangeId(child.getId())).isNotNull();
            String expectedAttempt0Wire = parentId + ":" + parentSessionToken.convertToString();
            String expectedRetryWire = child.getId() + ":" + advancedChildToken.convertToString();
            assertThat(recorder.requests.size()).isGreaterThanOrEqualTo(2);
            assertThat(recorder.requests.get(0).getRight()).isEqualTo(expectedAttempt0Wire);
            for (int i = 1; i < recorder.requests.size(); i++) {
                assertThat(recorder.requests.get(i).getRight()).isEqualTo(expectedRetryWire);
            }
            assertAttemptsUseExpectedTransport(recorder.requests, useThinClient);
        }
    }

    @AfterClass(groups = {"split", "thinclientEndpointProbe"}, alwaysRun = true, timeOut = 360000)
    public void cleanup() {
        try {
            closeClients();
        } finally {
            cleanupDatabaseOrContainers(databaseId, createdOwnDatabase, containerId);
        }
    }

    private void closeClients() {
        if (observer != null) {
            observer.close();
            observer = null;
        }
        if (staleReader != null) {
            staleReader.close();
            staleReader = null;
        }
    }

    private static void assertItemMatches(ObjectNode actual, ObjectNode expected) {
        assertThat(actual.get("id")).isEqualTo(expected.get("id"));
        assertThat(actual.get("pk")).isEqualTo(expected.get("pk"));
        assertThat(actual.get("version")).isEqualTo(expected.get("version"));
    }

    private CollectionRoutingMap awaitSplit(CosmosAsyncClient splitObserver) throws InterruptedException {
        long deadlineNanos = System.nanoTime() + SPLIT_WAIT.toNanos();
        int initialPartitionCount = beforeSplit.getOrderedPartitionKeyRanges().size();
        CollectionRoutingMap latest = routingMap(splitObserver, null);
        while (latest.getOrderedPartitionKeyRanges().size() <= initialPartitionCount
            && System.nanoTime() < deadlineNanos) {
            Thread.sleep(SPLIT_POLL_INTERVAL.toMillis());
            latest = routingMap(splitObserver, latest);
            LOGGER.info(
                "Waiting for real split: initialRangeCount={}, currentRanges={}",
                initialPartitionCount,
                latest.getOrderedPartitionKeyRanges());
        }

        if (latest.getOrderedPartitionKeyRanges().size() <= initialPartitionCount) {
            throw new SplitTimeoutException(String.format(
                "Partition count for container '%s' did not increase beyond %d within %s; latest ranges: %s",
                currentContainer.getId(),
                initialPartitionCount,
                SPLIT_WAIT,
                latest.getOrderedPartitionKeyRanges()));
        }

        LOGGER.info("Observed real split: before={}, after={}",
            beforeSplit.getOrderedPartitionKeyRanges(), latest.getOrderedPartitionKeyRanges());
        return latest;
    }

    private void assertStale(CosmosAsyncClient reader, CollectionRoutingMap original, String expectedParentId, String childId) {
        CollectionRoutingMap cached = routingMap(reader, null);
        assertThat(cached).as("Reader must retain its genuine pre-split cache; do not silently test a refreshed reader")
            .isSameAs(original);
        assertThat(cached.tryGetRangeByPartitionKeyRangeId(expectedParentId)).isNotNull();
        assertThat(cached.tryGetRangeByPartitionKeyRangeId(childId)).isNull();
    }

    private CollectionRoutingMap routingMap(CosmosAsyncClient client, CollectionRoutingMap previous) {
        CollectionRoutingMap map = cache(client).tryLookupAsync(null, collectionRid, previous, null).block(WAIT).v;
        assertThat(map).isNotNull();
        return map;
    }

    private ObjectNode itemInRange(CollectionRoutingMap map, String rangeId, String prefix) {
        for (int i = 0; i < 10000; i++) {
            String key = prefix + "-" + i;
            PartitionKeyInternal internalKey = PartitionKeyInternal.fromObjectArray(new Object[] {key}, true);
            String epk = internalKey.getEffectivePartitionKeyString(internalKey, partitionKeyDefinition);
            if (rangeId.equals(map.getRangeByEffectivePartitionKey(epk).getId())) {
                return MAPPER.createObjectNode().put("id", key).put("pk", key).put("version", 1);
            }
        }
        throw new AssertionError("Could not find a representative partition key for real range " + rangeId);
    }

    private static CosmosContainerProperties awaitContainer(CosmosAsyncContainer container) {
        return container.read()
            .retryWhen(Retry.fixedDelay(30, Duration.ofSeconds(1))
                .filter(error -> error instanceof CosmosException && ((CosmosException) error).getStatusCode() == 404)
                .doBeforeRetry(ignored -> LOGGER.info("Waiting for container {} to become visible in the reader region", container.getId()))
                .onRetryExhaustedThrow((spec, signal) -> signal.failure()))
            .block(WAIT).getProperties();
    }

    private static RxDocumentClientImpl internal(CosmosAsyncClient client) {
        return (RxDocumentClientImpl) CosmosBridgeInternal.getAsyncDocumentClient(client);
    }

    private static RxPartitionKeyRangeCache cache(CosmosAsyncClient client) {
        return internal(client).getPartitionKeyRangeCache();
    }

    private static final class RequestRecorder implements AutoCloseable {
        private final Map<RxStoreModel, HttpClient> originals = new LinkedHashMap<>();
        private final List<RxGatewayStoreModel> spiedStores = new ArrayList<>();
        private final List<ImmutablePair<URI, String>> requests = new CopyOnWriteArrayList<>();
        private final List<String> requestOrder = new CopyOnWriteArrayList<>();
        private final RxPartitionKeyRangeCache originalCache;

        private RequestRecorder(CosmosAsyncClient client) {
            RxDocumentClientImpl internal = internal(client);
            originalCache = internal.getPartitionKeyRangeCache();
            RxPartitionKeyRangeCache cacheSpy = Mockito.spy(originalCache);
            Mockito.doAnswer(invocation -> {
                boolean forceRefresh = invocation.getArgument(3);
                return Mono.defer(() -> {
                    requestOrder.add("lookup(" + forceRefresh + ")");
                    return originalCache.tryLookupAsync(
                        invocation.getArgument(0), invocation.getArgument(1), invocation.getArgument(2),
                        forceRefresh, invocation.getArgument(4));
                });
            }).when(cacheSpy).tryLookupAsync(
                Mockito.any(), Mockito.anyString(), Mockito.any(), Mockito.anyBoolean(), Mockito.any());
            for (RxStoreModel store : new RxStoreModel[] {
                ReflectionUtils.getGatewayProxy(internal), ReflectionUtils.getThinProxy(internal)}) {
                if (store == null) {
                    continue;
                }
                if (store instanceof RxGatewayStoreModel) {
                    RxGatewayStoreModel gatewayStore = (RxGatewayStoreModel) store;
                    gatewayStore.setPartitionKeyRangeCache(cacheSpy);
                    spiedStores.add(gatewayStore);
                }
                HttpClient delegate = ReflectionUtils.getHttpClient(store);
                originals.put(store, delegate);
                ReflectionUtils.setGatewayHttpClient(store, new HttpClient() {
                    @Override
                    public Mono<HttpResponse> send(HttpRequest request) {
                        return observe(request).flatMap(delegate::send);
                    }

                    @Override
                    public Mono<HttpResponse> send(HttpRequest request, Duration timeout) {
                        return observe(request).flatMap(observed -> delegate.send(observed, timeout));
                    }

                    @Override
                    public void shutdown() {
                        delegate.shutdown();
                    }
                });
            }
        }

        private Mono<HttpRequest> observe(HttpRequest request) {
            if (request.uri().getPath().contains("/pkranges")) {
                requestOrder.add("pkranges");
            } else if (request.uri().getPath().contains("/docs/")) {
                requestOrder.add("document");
            }
            if (!request.isThinClientRequest()) {
                if (request.uri().getPath().contains("/docs/")) {
                    requests.add(new ImmutablePair<>(request.uri(), request.headers().value(HttpConstants.HttpHeaders.SESSION_TOKEN)));
                }
                return Mono.just(request);
            }
            return request.body().single().map(body -> {
                requests.add(new ImmutablePair<>(request.uri(), decodeRntbdSessionToken(body)));
                return request.withBody(Flux.just(body));
            });
        }

        @Override
        public void close() {
            for (RxGatewayStoreModel store : spiedStores) {
                store.setPartitionKeyRangeCache(originalCache);
            }
            originals.forEach(ReflectionUtils::setGatewayHttpClient);
        }
    }
}
