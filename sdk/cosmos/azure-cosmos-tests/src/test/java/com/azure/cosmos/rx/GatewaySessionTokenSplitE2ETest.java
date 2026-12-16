// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.cosmos.rx;

import com.azure.cosmos.ConsistencyLevel;
import com.azure.cosmos.CosmosAsyncClient;
import com.azure.cosmos.CosmosAsyncContainer;
import com.azure.cosmos.CosmosAsyncDatabase;
import com.azure.cosmos.CosmosBridgeInternal;
import com.azure.cosmos.CosmosClientBuilder;
import com.azure.cosmos.CosmosDiagnostics;
import com.azure.cosmos.CosmosDiagnosticsContext;
import com.azure.cosmos.CosmosDiagnosticsRequestInfo;
import com.azure.cosmos.CosmosEndToEndOperationLatencyPolicyConfigBuilder;
import com.azure.cosmos.CosmosException;
import com.azure.cosmos.CosmosRegionSwitchHint;
import com.azure.cosmos.SessionRetryOptionsBuilder;
import com.azure.cosmos.SplitTimeoutException;
import com.azure.cosmos.implementation.Configs;
import com.azure.cosmos.implementation.ConsistencyTestsBase;
import com.azure.cosmos.implementation.DatabaseAccount;
import com.azure.cosmos.implementation.DatabaseAccountLocation;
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
import com.azure.cosmos.implementation.directconnectivity.rntbd.RntbdConstants.RntbdRequestHeader;
import com.azure.cosmos.implementation.directconnectivity.rntbd.RntbdRequest;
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
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.mockito.Mockito;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.ITestContext;
import org.testng.annotations.AfterClass;
import org.testng.annotations.Factory;
import org.testng.annotations.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import java.net.URI;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.StreamSupport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class GatewaySessionTokenSplitE2ETest {
    private static final Logger LOGGER = LoggerFactory.getLogger(GatewaySessionTokenSplitE2ETest.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final Duration WAIT = Duration.ofSeconds(60);
    private static final Duration SPLIT_WAIT = Duration.ofMinutes(15);
    private static final Duration SPLIT_POLL_INTERVAL = Duration.ofSeconds(10);
    private static final int OVERSIZED_TOKEN_MIN_BYTES = 68 * 1024;
    private static final String THIN_CLIENT_PORT_INDICATOR = ":10250";

    private final CosmosClientBuilder builder;
    private boolean useThinClient;
    private String databaseId;
    private boolean createdOwnDatabase;
    private String containerId;
    private CosmosAsyncContainer staleContainer;
    private CosmosAsyncContainer currentContainer;
    private String collectionRid;
    private PartitionKeyDefinition partitionKeyDefinition;
    private CollectionRoutingMap beforeSplit;
    private ISessionToken parentSessionToken;

    @Factory(dataProvider = "clientBuildersWithGatewayAndHttp2", dataProviderClass = TestSuiteBase.class)
    public GatewaySessionTokenSplitE2ETest(CosmosClientBuilder builder) {
        this.builder = builder.consistencyLevel(ConsistencyLevel.SESSION)
            .sessionRetryOptions(new SessionRetryOptionsBuilder()
                .regionSwitchHint(CosmosRegionSwitchHint.REMOTE_REGION_PREFERRED)
                .maxRetriesPerRegion(1)
                .minTimeoutPerRegion(Duration.ofMillis(100))
                .build());
    }

    @Test(groups = {"split", "thinclientEndpointProbe"}, timeOut = 1200000)
    public void staleReaderRefreshesForChildCompoundTokenAfterRealSplit(ITestContext context) throws Exception {
        try (CosmosAsyncClient staleReader = builder.buildAsyncClient()) {
            GlobalEndpointManager globalEndpointManager = internal(staleReader).getGlobalEndpointManager();
            DatabaseAccount account = globalEndpointManager.getLatestDatabaseAccount();
            Boolean thinClientFlag = Configs.isThinClientEnabled();
            boolean endpointProbeGroup = context != null
                && context.getIncludedGroups() != null
                && Arrays.asList(context.getIncludedGroups()).contains("thinclientEndpointProbe");
            if (Boolean.TRUE.equals(thinClientFlag)) {
                assertThat(account.getThinClientReadableLocations())
                    .as("Account must advertise Gateway V2 when COSMOS.THINCLIENT_ENABLED=true")
                    .isNotEmpty();
                useThinClient = true;
            } else if (Boolean.FALSE.equals(thinClientFlag)) {
                assertThat(endpointProbeGroup)
                    .as("thinclientEndpointProbe group must not force COSMOS.THINCLIENT_ENABLED=false")
                    .isFalse();
                useThinClient = false;
            } else if (endpointProbeGroup) {
                assertThat(account.getThinClientReadableLocations())
                    .as("Account must advertise Gateway V2 in thinclientEndpointProbe group")
                    .isNotEmpty();
                useThinClient = true;
                awaitThinClientProbe(staleReader);
            } else {
                Collection<DatabaseAccountLocation> thinLocations = account.getThinClientReadableLocations();
                if (thinLocations != null && !thinLocations.isEmpty()) {
                    useThinClient = true;
                    awaitThinClientProbe(staleReader);
                } else {
                    useThinClient = false;
                }
            }

            Iterable<DatabaseAccountLocation> readableLocations = useThinClient
                ? account.getThinClientReadableLocations()
                : account.getReadableLocations();
            List<String> regions = new ArrayList<>();
            if (readableLocations != null) {
                for (DatabaseAccountLocation location : readableLocations) {
                    regions.add(location.getName());
                }
            }
            assertThat(regions)
                .as("The account must advertise at least one readable region for " + (useThinClient ? "Gateway V2" : "Gateway V1"))
                .isNotEmpty();
            String region = regions.get(0);
            String regionalEndpoint = StreamSupport.stream(account.getReadableLocations().spliterator(), false)
                .filter(location -> region.equals(location.getName()))
                .findFirst().orElseThrow(() -> new IllegalStateException("No classic endpoint for " + region))
                .getEndpoint();
            assertThat(URI.create(regionalEndpoint).getHost())
                .as("Use a global ACCOUNT_HOST so the observer's regional endpoint has a separate cache")
                .isNotEqualTo(internal(staleReader).getServiceEndpoint().getHost());
            try (CosmosAsyncClient observer = builder.endpoint(regionalEndpoint)
                     .preferredRegions(Collections.singletonList(region)).buildAsyncClient()) {
                setup(staleReader, observer);
                verifySplit(staleReader, observer);
            }
        }
    }

    private void setup(CosmosAsyncClient staleReader, CosmosAsyncClient observer) {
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
        String parentId = beforeSplit.getOrderedPartitionKeyRanges().get(0).getId();
        ObjectNode item = itemInRange(beforeSplit, parentId, "before-split");
        CosmosItemResponse<ObjectNode> created = currentContainer.createItem(item).block(WAIT);
        assertExpectedTransportUsed(created.getDiagnostics());
        String[] parentParts = created.getSessionToken().split(":", 2);
        assertThat(parentParts).hasSize(2);
        assertThat(parentParts[0]).isEqualTo(parentId);
        parentSessionToken = SessionTokenHelper.parse(parentParts[1]);
        CosmosItemResponse<ObjectNode> read = staleContainer.readItem(
            item.get("id").asText(), new PartitionKey(item.get("pk").asText()), ObjectNode.class).block(WAIT);
        assertExpectedTransportUsed(read.getDiagnostics());
        assertThat(routingMap(staleReader, null)).isSameAs(beforeSplit);
    }

    private void verifySplit(CosmosAsyncClient staleReader, CosmosAsyncClient observer) throws Exception {
        TestSuiteBase.executeControlPlaneWithRetry(
            () -> currentContainer.replaceThroughput(ThroughputProperties.createManualThroughput(10100)).block(WAIT));
        CollectionRoutingMap afterSplit = awaitSplit(observer);
        PartitionKeyRange parent = beforeSplit.getOrderedPartitionKeyRanges().get(0);
        String parentId = parent.getId();
        List<PartitionKeyRange> children = afterSplit.getOrderedPartitionKeyRanges();
        assertThat(children).hasSize(2).allSatisfy(child -> assertThat(child.getParents()).contains(parentId));
        assertThat(children.get(0).getMinInclusive()).isEqualTo(parent.getMinInclusive());
        assertThat(children.get(0).getMaxExclusive()).isEqualTo(children.get(1).getMinInclusive());
        assertThat(children.get(1).getMaxExclusive()).isEqualTo(parent.getMaxExclusive());
        assertThat(afterSplit.tryGetRangeByPartitionKeyRangeId(parentId)).isNull();

        Map<String, ISessionToken> childProgress = new LinkedHashMap<>();
        Map<String, ObjectNode> childItems = new LinkedHashMap<>();
        for (PartitionKeyRange range : children) {
            ObjectNode item = itemInRange(afterSplit, range.getId(), "child-" + range.getId());
            CosmosItemResponse<ObjectNode> created = currentContainer.createItem(item).block(WAIT);
            assertExpectedTransportUsed(created.getDiagnostics());
            String[] parts = created.getSessionToken().split(":", 2);
            assertThat(parts[0]).isEqualTo(range.getId());
            childProgress.put(parts[0], SessionTokenHelper.parse(parts[1]));
            childItems.put(range.getId(), item);
        }
        String childCompound = buildOversizedCompoundToken(childProgress, OVERSIZED_TOKEN_MIN_BYTES);
        assertThat(childCompound.length()).isGreaterThan(32 * 1024);
        PartitionKeyRange child = children.get(0);
        ObjectNode item = childItems.get(child.getId());
        assertStale(staleReader, beforeSplit, parentId, child.getId());

        try (RequestRecorder recorder = new RequestRecorder(staleReader)) {
            CosmosItemRequestOptions options = new CosmosItemRequestOptions().setSessionToken(childCompound)
                .setCosmosEndToEndOperationLatencyPolicyConfig(
                    new CosmosEndToEndOperationLatencyPolicyConfigBuilder(Duration.ofSeconds(20)).build());
            CosmosItemResponse<ObjectNode> response = staleContainer.readItem(
                item.get("id").asText(), new PartitionKey(item.get("pk").asText()), options, ObjectNode.class).block(WAIT);
            LOGGER.info("Stale-reader request order: {}", recorder.requestOrder);
            assertThat(recorder.requestOrder)
                .as("Only the second logical lookup should fetch metadata before the document request")
                .startsWith("lookup(false)", "lookup(true)", "pkranges").contains("document");
            assertThat(response.getItem().get("id")).isEqualTo(item.get("id"));
            assertThat(response.getItem().get("pk")).isEqualTo(item.get("pk"));
            assertThat(response.getItem().get("version")).isEqualTo(item.get("version"));
            assertExpectedTransportUsed(response.getDiagnostics());
            assertThat(response.getDiagnostics().toString()).doesNotContain("could not be evaluated");
            assertThat(options.getSessionToken()).isEqualTo(childCompound);
            assertThat(routingMap(staleReader, null).tryGetRangeByPartitionKeyRangeId(child.getId())).isNotNull();
            String expected = child.getId() + ":" + childProgress.get(child.getId()).convertToString();
            assertThat(recorder.requests).isNotEmpty().allSatisfy(attempt -> {
                assertThat(attempt.getRight()).isEqualTo(expected);
                assertThat(attempt.getLeft().getScheme()).isEqualTo("https");
                if (useThinClient) {
                    assertThat(attempt.getLeft().getPort()).isEqualTo(10250);
                } else {
                    assertThat(attempt.getLeft().getPort()).isNotEqualTo(10250);
                }
            });
        }

        // Verify a non-advanced parent-only compound token preserves parent progress for the child range
        // rather than downgrading to eventual consistency.
        String parentOnlyCompound = buildOversizedCompoundToken(
            Collections.singletonMap(parentId, parentSessionToken), OVERSIZED_TOKEN_MIN_BYTES);
        assertThat(parentOnlyCompound.length()).isGreaterThan(32 * 1024);
        try (RequestRecorder recorder = new RequestRecorder(staleReader)) {
            CosmosItemRequestOptions options = new CosmosItemRequestOptions().setSessionToken(parentOnlyCompound)
                .setCosmosEndToEndOperationLatencyPolicyConfig(
                    new CosmosEndToEndOperationLatencyPolicyConfigBuilder(Duration.ofSeconds(20)).build());
            CosmosItemResponse<ObjectNode> response = staleContainer.readItem(
                item.get("id").asText(), new PartitionKey(item.get("pk").asText()), options, ObjectNode.class).block(WAIT);
            assertThat(response.getItem().get("id")).isEqualTo(item.get("id"));
            assertThat(response.getItem().get("pk")).isEqualTo(item.get("pk"));
            assertThat(response.getItem().get("version")).isEqualTo(item.get("version"));
            assertExpectedTransportUsed(response.getDiagnostics());
            assertThat(response.getDiagnostics().toString()).doesNotContain("could not be evaluated");
            assertThat(options.getSessionToken()).isEqualTo(parentOnlyCompound);
            String expectedParentWire = child.getId() + ":" + parentSessionToken.convertToString();
            assertThat(recorder.requests).isNotEmpty().allSatisfy(attempt -> {
                assertThat(attempt.getRight()).isEqualTo(expectedParentWire);
                assertThat(attempt.getLeft().getScheme()).isEqualTo("https");
                if (useThinClient) {
                    assertThat(attempt.getLeft().getPort()).isEqualTo(10250);
                } else {
                    assertThat(attempt.getLeft().getPort()).isNotEqualTo(10250);
                }
            });
        }

        // Verify an advanced parent-only barrier is enforced on the child range (404/1002)
        // instead of silently succeeding via eventual fallback.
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
                item.get("id").asText(), new PartitionKey(item.get("pk").asText()), options, ObjectNode.class).block(WAIT))
                .isInstanceOfSatisfying(CosmosException.class, error -> {
                    assertThat(error.getStatusCode()).isEqualTo(404);
                    assertThat(error.getSubStatusCode())
                        .isEqualTo(HttpConstants.SubStatusCodes.READ_SESSION_NOT_AVAILABLE);
                    assertExpectedTransportUsed(error.getDiagnostics());
                    assertThat(error.getDiagnostics().toString()).doesNotContain("could not be evaluated");
                });
            assertThat(options.getSessionToken()).isEqualTo(advancedParentCompound);
            String expectedAdvancedWire = child.getId() + ":" + advancedParentToken.convertToString();
            assertThat(recorder.requests).isNotEmpty().allSatisfy(attempt -> {
                assertThat(attempt.getRight()).isEqualTo(expectedAdvancedWire);
                assertThat(attempt.getLeft().getScheme()).isEqualTo("https");
                if (useThinClient) {
                    assertThat(attempt.getLeft().getPort()).isEqualTo(10250);
                } else {
                    assertThat(attempt.getLeft().getPort()).isNotEqualTo(10250);
                }
            });
        }

        // Verify fresh-cache parent+child max-merge (0:higher,1:lower): staleReader's cache is now fresh
        // on child (with parents=[parentId]), so Pass 1 merges the higher parent and lower child segments
        // without forcing a refresh and sends child:<higherToken> on the wire.
        ISessionToken higherParentToken = childProgress.get(child.getId());
        ISessionToken lowerChildToken = higherParentToken.getLSN() > 1
            ? ConsistencyTestsBase.createSessionToken(higherParentToken, higherParentToken.getLSN() - 1)
            : higherParentToken;
        Map<String, ISessionToken> higherParentAndLowerChild = new LinkedHashMap<>();
        higherParentAndLowerChild.put(parentId, higherParentToken);
        higherParentAndLowerChild.put(child.getId(), lowerChildToken);
        String higherParentAndLowerChildCompound = buildOversizedCompoundToken(
            higherParentAndLowerChild, OVERSIZED_TOKEN_MIN_BYTES);
        assertThat(higherParentAndLowerChildCompound.length()).isGreaterThan(32 * 1024);
        try (RequestRecorder recorder = new RequestRecorder(staleReader)) {
            CosmosItemRequestOptions options = new CosmosItemRequestOptions()
                .setSessionToken(higherParentAndLowerChildCompound)
                .setCosmosEndToEndOperationLatencyPolicyConfig(
                    new CosmosEndToEndOperationLatencyPolicyConfigBuilder(Duration.ofSeconds(20)).build());
            CosmosItemResponse<ObjectNode> response = staleContainer.readItem(
                item.get("id").asText(), new PartitionKey(item.get("pk").asText()), options, ObjectNode.class).block(WAIT);
            assertThat(response.getItem().get("id")).isEqualTo(item.get("id"));
            assertThat(response.getItem().get("pk")).isEqualTo(item.get("pk"));
            assertThat(response.getItem().get("version")).isEqualTo(item.get("version"));
            assertExpectedTransportUsed(response.getDiagnostics());
            assertThat(response.getDiagnostics().toString()).doesNotContain("could not be evaluated");
            assertThat(options.getSessionToken()).isEqualTo(higherParentAndLowerChildCompound);
            assertThat(recorder.requestOrder).contains("lookup(false)").doesNotContain("lookup(true)");
            String expectedMergedWire = child.getId() + ":" + higherParentToken.merge(lowerChildToken).convertToString();
            assertThat(recorder.requests).isNotEmpty().allSatisfy(attempt -> {
                assertThat(attempt.getRight()).isEqualTo(expectedMergedWire);
                assertThat(attempt.getLeft().getScheme()).isEqualTo("https");
                if (useThinClient) {
                    assertThat(attempt.getLeft().getPort()).isEqualTo(10250);
                } else {
                    assertThat(attempt.getLeft().getPort()).isNotEqualTo(10250);
                }
            });
        }

        // Verify Step 5 caught-up 200 skips retry: re-seed the genuine pre-split routing map on staleReader
        // and send an oversized compound token containing parent + attained child LSN. Attempt 0 sends the
        // stale parent token, receives a caught-up 200 from child, refreshes the routing map, and skips retry.
        ReflectionUtils.getRoutingMapAsyncCacheNonBlocking(cache(staleReader)).set(collectionRid, beforeSplit);
        assertStale(staleReader, beforeSplit, parentId, child.getId());
        Map<String, ISessionToken> parentAndCaughtUpChildProgress = new LinkedHashMap<>();
        parentAndCaughtUpChildProgress.put(parentId, parentSessionToken);
        parentAndCaughtUpChildProgress.put(child.getId(), childProgress.get(child.getId()));
        String parentAndCaughtUpChildCompound = buildOversizedCompoundToken(
            parentAndCaughtUpChildProgress, OVERSIZED_TOKEN_MIN_BYTES);
        assertThat(parentAndCaughtUpChildCompound.length()).isGreaterThan(32 * 1024);
        try (RequestRecorder recorder = new RequestRecorder(staleReader)) {
            CosmosItemRequestOptions options = new CosmosItemRequestOptions()
                .setSessionToken(parentAndCaughtUpChildCompound);
            CosmosItemResponse<ObjectNode> response = staleContainer.readItem(
                item.get("id").asText(), new PartitionKey(item.get("pk").asText()), options, ObjectNode.class).block(WAIT);
            assertThat(response.getItem().get("id")).isEqualTo(item.get("id"));
            assertThat(response.getItem().get("pk")).isEqualTo(item.get("pk"));
            assertThat(response.getItem().get("version")).isEqualTo(item.get("version"));
            assertExpectedTransportUsed(response.getDiagnostics());
            assertThat(response.getDiagnostics().toString()).doesNotContain("could not be evaluated");
            assertThat(options.getSessionToken()).isEqualTo(parentAndCaughtUpChildCompound);
            assertThat(routingMap(staleReader, null).tryGetRangeByPartitionKeyRangeId(child.getId())).isNotNull();
            assertThat(recorder.requests).hasSize(1);
            assertThat(recorder.requests.get(0).getRight())
                .isEqualTo(parentId + ":" + parentSessionToken.convertToString());
            assertThat(recorder.requests.get(0).getLeft().getScheme()).isEqualTo("https");
            if (useThinClient) {
                assertThat(recorder.requests.get(0).getLeft().getPort()).isEqualTo(10250);
            } else {
                assertThat(recorder.requests.get(0).getLeft().getPort()).isNotEqualTo(10250);
            }
        }

        // Verify Step 5 (post-response stale-split verification): re-seed the genuine pre-split
        // routing map snapshot on staleReader and issue an oversized compound token containing BOTH
        // the parent token and a higher child barrier. Attempt 0 sends the stale parent token,
        // detects responsePkRangeId != sentRangeId on the live 200 response from the child, refreshes
        // the routing map, and retries in-region with the child's advanced barrier instead of
        // returning the stale 200.
        ReflectionUtils.getRoutingMapAsyncCacheNonBlocking(cache(staleReader)).set(collectionRid, beforeSplit);
        assertStale(staleReader, beforeSplit, parentId, child.getId());
        ISessionToken advancedChildToken = createAdvancedBarrierToken(
            parentSessionToken, childProgress.get(child.getId()));
        Map<String, ISessionToken> parentAndAdvancedChildProgress = new LinkedHashMap<>();
        parentAndAdvancedChildProgress.put(parentId, parentSessionToken);
        parentAndAdvancedChildProgress.put(child.getId(), advancedChildToken);
        String parentAndAdvancedChildCompound = buildOversizedCompoundToken(
            parentAndAdvancedChildProgress, OVERSIZED_TOKEN_MIN_BYTES);
        assertThat(parentAndAdvancedChildCompound.length()).isGreaterThan(32 * 1024);
        LOGGER.info(
            "Testing Step 5 stale parent+child split verification: parentId={}, childId={}, parentToken={}, advancedChildToken={}",
            parentId,
            child.getId(),
            parentSessionToken.convertToString(),
            advancedChildToken.convertToString());
        try (RequestRecorder recorder = new RequestRecorder(staleReader)) {
            CosmosItemRequestOptions options = new CosmosItemRequestOptions()
                .setSessionToken(parentAndAdvancedChildCompound);
            assertThatThrownBy(() -> staleContainer.readItem(
                item.get("id").asText(), new PartitionKey(item.get("pk").asText()), options, ObjectNode.class).block(WAIT))
                .isInstanceOfSatisfying(CosmosException.class, error -> {
                    assertThat(error.getStatusCode()).isEqualTo(404);
                    assertThat(error.getSubStatusCode())
                        .isEqualTo(HttpConstants.SubStatusCodes.READ_SESSION_NOT_AVAILABLE);
                    assertExpectedTransportUsed(error.getDiagnostics());
                    assertThat(error.getDiagnostics().toString()).doesNotContain("could not be evaluated");
                });
            assertThat(options.getSessionToken()).isEqualTo(parentAndAdvancedChildCompound);
            assertThat(routingMap(staleReader, null).tryGetRangeByPartitionKeyRangeId(child.getId()))
                .isNotNull();
            String expectedAttempt0Wire = parentId + ":" + parentSessionToken.convertToString();
            String expectedRetryWire = child.getId() + ":" + advancedChildToken.convertToString();
            assertThat(recorder.requests.size()).isGreaterThanOrEqualTo(2);
            assertThat(recorder.requests.get(0).getRight()).isEqualTo(expectedAttempt0Wire);
            for (int i = 1; i < recorder.requests.size(); i++) {
                assertThat(recorder.requests.get(i).getRight()).isEqualTo(expectedRetryWire);
            }
            assertThat(recorder.requests).allSatisfy(attempt -> {
                assertThat(attempt.getLeft().getScheme()).isEqualTo("https");
                if (useThinClient) {
                    assertThat(attempt.getLeft().getPort()).isEqualTo(10250);
                } else {
                    assertThat(attempt.getLeft().getPort()).isNotEqualTo(10250);
                }
            });
        }
    }

    private void assertExpectedTransportUsed(CosmosDiagnostics diagnostics) {
        if (useThinClient) {
            TestSuiteBase.assertThinClientEndpointUsed(diagnostics);
            return;
        }
        assertThat(diagnostics).isNotNull();
        CosmosDiagnosticsContext ctx = diagnostics.getDiagnosticsContext();
        assertThat(ctx).isNotNull();
        Collection<CosmosDiagnosticsRequestInfo> requests = ctx.getRequestInfo();
        assertThat(requests).isNotNull();
        assertThat(requests).isNotEmpty();
        for (CosmosDiagnosticsRequestInfo requestInfo : requests) {
            String endpoint = requestInfo.getEndpoint();
            assertThat(endpoint == null || !endpoint.contains(THIN_CLIENT_PORT_INDICATOR))
                .as("Gateway V1 request must not target thin-client endpoint (" + THIN_CLIENT_PORT_INDICATOR
                    + "), but was: " + endpoint)
                .isTrue();
        }
    }

    private CollectionRoutingMap awaitSplit(CosmosAsyncClient observer) throws InterruptedException {
        long deadlineNanos = System.nanoTime() + SPLIT_WAIT.toNanos();
        int initialPartitionCount = beforeSplit.getOrderedPartitionKeyRanges().size();
        CollectionRoutingMap latest = routingMap(observer, null);
        while (latest.getOrderedPartitionKeyRanges().size() <= initialPartitionCount
            && System.nanoTime() < deadlineNanos) {
            Thread.sleep(SPLIT_POLL_INTERVAL.toMillis());
            latest = routingMap(observer, latest);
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

    private void assertStale(CosmosAsyncClient reader, CollectionRoutingMap original, String parentId, String childId) {
        CollectionRoutingMap cached = routingMap(reader, null);
        assertThat(cached).as("Reader must retain its genuine pre-split cache; do not silently test a refreshed reader")
            .isSameAs(original);
        assertThat(cached.tryGetRangeByPartitionKeyRangeId(parentId)).isNotNull();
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

    private static ISessionToken createAdvancedBarrierToken(ISessionToken parentToken, ISessionToken childToken) {
        String[] parentSegments = parentToken.convertToString().split("#");
        String[] childSegments = childToken.convertToString().split("#");
        long version = Math.max(Long.parseLong(parentSegments[0]), Long.parseLong(childSegments[0]));
        long globalLsn = Math.max(parentToken.getLSN(), childToken.getLSN()) + 1_000_000L;
        StringBuilder sb = new StringBuilder();
        sb.append(version).append('#').append(globalLsn);
        String[] regionTemplate = childSegments.length > 2 ? childSegments : parentSegments;
        for (int i = 2; i < regionTemplate.length; i++) {
            String[] regionAndLsn = regionTemplate[i].split("=", 2);
            long localLsn = Math.max(0L, Long.parseLong(regionAndLsn[1])) + 1_000_000L;
            sb.append('#').append(regionAndLsn[0]).append('=').append(localLsn);
        }
        return SessionTokenHelper.parse(sb.toString());
    }

    private static String buildOversizedCompoundToken(Map<String, ISessionToken> realTokens, int minLength) {
        StringBuilder sb = new StringBuilder(minLength + 1024);
        for (Map.Entry<String, ISessionToken> entry : realTokens.entrySet()) {
            if (sb.length() > 0) {
                sb.append(',');
            }
            sb.append(entry.getKey()).append(':').append(entry.getValue().convertToString());
        }
        int syntheticRangeId = 100_000;
        while (sb.length() < minLength) {
            if (sb.length() > 0) {
                sb.append(',');
            }
            sb.append(syntheticRangeId++).append(":1#100#1=100#2=100");
        }
        return sb.toString();
    }

    private static RxDocumentClientImpl internal(CosmosAsyncClient client) {
        return (RxDocumentClientImpl) CosmosBridgeInternal.getAsyncDocumentClient(client);
    }

    private static RxPartitionKeyRangeCache cache(CosmosAsyncClient client) {
        return internal(client).getPartitionKeyRangeCache();
    }

    private static void awaitThinClientProbe(CosmosAsyncClient client) {
        if (Configs.isThinClientEnabled() != null) {
            return;
        }
        GlobalEndpointManager gem = internal(client).getGlobalEndpointManager();
        Boolean decision = Flux.interval(Duration.ZERO, Duration.ofMillis(100))
            .map(ignored -> gem.getProxyProbeDecision())
            .filter(Boolean.TRUE::equals)
            .next()
            .timeout(WAIT, Mono.just(Boolean.FALSE))
            .block();
        assertThat(decision)
            .as("Expected thin-client connectivity probe to succeed on Gateway V2-capable account")
            .isTrue();
    }

    @AfterClass(groups = {"split", "thinclientEndpointProbe"}, alwaysRun = true, timeOut = 360000)
    public void cleanup() {
        if (databaseId != null) {
            try (CosmosAsyncClient cleanupClient =
                TestSuiteBase.createGatewayHouseKeepingDocumentClient(true).buildAsyncClient()) {
                CosmosAsyncDatabase database = cleanupClient.getDatabase(databaseId);
                if (createdOwnDatabase) {
                    TestSuiteBase.safeDeleteDatabase(database);
                    TestSuiteBase.waitForDatabaseDeletion(cleanupClient, databaseId);
                } else {
                    TestSuiteBase.safeDeleteCollection(database, containerId);
                }
            }
        }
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
                ByteBuf buffer = Unpooled.wrappedBuffer(body);
                try {
                    buffer.writerIndex(buffer.getIntLE(0));
                    RntbdRequest decoded = RntbdRequest.decode(buffer);
                    requests.add(new ImmutablePair<>(request.uri(), decoded.getHeader(RntbdRequestHeader.SessionToken)));
                } finally {
                    buffer.release();
                }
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
