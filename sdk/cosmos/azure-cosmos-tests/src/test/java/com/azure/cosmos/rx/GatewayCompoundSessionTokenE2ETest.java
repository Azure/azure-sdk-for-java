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
import com.azure.cosmos.CosmosEndToEndOperationLatencyPolicyConfig;
import com.azure.cosmos.CosmosEndToEndOperationLatencyPolicyConfigBuilder;
import com.azure.cosmos.CosmosException;
import com.azure.cosmos.CosmosRegionSwitchHint;
import com.azure.cosmos.SessionRetryOptionsBuilder;
import com.azure.cosmos.ThresholdBasedAvailabilityStrategy;
import com.azure.cosmos.implementation.Configs;
import com.azure.cosmos.implementation.ConsistencyTestsBase;
import com.azure.cosmos.implementation.DatabaseAccount;
import com.azure.cosmos.implementation.DatabaseAccountLocation;
import com.azure.cosmos.implementation.GlobalEndpointManager;
import com.azure.cosmos.implementation.HttpConstants;
import com.azure.cosmos.implementation.ISessionToken;
import com.azure.cosmos.implementation.OperationType;
import com.azure.cosmos.implementation.PartitionKeyRange;
import com.azure.cosmos.implementation.ResourceType;
import com.azure.cosmos.implementation.RxDocumentClientImpl;
import com.azure.cosmos.implementation.RxDocumentServiceRequest;
import com.azure.cosmos.implementation.RxGatewayStoreModel;
import com.azure.cosmos.implementation.RxStoreModel;
import com.azure.cosmos.implementation.SessionTokenHelper;
import com.azure.cosmos.implementation.ThinClientStoreModel;
import com.azure.cosmos.implementation.directconnectivity.ReflectionUtils;
import com.azure.cosmos.implementation.directconnectivity.rntbd.RntbdConstants.RntbdRequestHeader;
import com.azure.cosmos.implementation.directconnectivity.rntbd.RntbdRequest;
import com.azure.cosmos.implementation.http.HttpRequest;
import com.azure.cosmos.implementation.routing.CollectionRoutingMap;
import com.azure.cosmos.implementation.routing.HexConvert;
import com.azure.cosmos.implementation.routing.RegionNameNormalizer;
import com.azure.cosmos.models.CosmosBatch;
import com.azure.cosmos.models.CosmosBatchRequestOptions;
import com.azure.cosmos.models.CosmosBatchResponse;
import com.azure.cosmos.models.CosmosContainerProperties;
import com.azure.cosmos.models.CosmosContainerRequestOptions;
import com.azure.cosmos.models.CosmosItemRequestOptions;
import com.azure.cosmos.models.CosmosItemResponse;
import com.azure.cosmos.models.CosmosQueryRequestOptions;
import com.azure.cosmos.models.FeedResponse;
import com.azure.cosmos.models.PartitionKey;
import com.azure.cosmos.models.PartitionKeyBuilder;
import com.azure.cosmos.models.PartitionKeyDefinition;
import com.azure.cosmos.models.PartitionKeyDefinitionVersion;
import com.azure.cosmos.models.PartitionKind;
import com.azure.cosmos.test.faultinjection.CosmosFaultInjectionHelper;
import com.azure.cosmos.test.faultinjection.FaultInjectionConditionBuilder;
import com.azure.cosmos.test.faultinjection.FaultInjectionConnectionType;
import com.azure.cosmos.test.faultinjection.FaultInjectionOperationType;
import com.azure.cosmos.test.faultinjection.FaultInjectionResultBuilders;
import com.azure.cosmos.test.faultinjection.FaultInjectionRule;
import com.azure.cosmos.test.faultinjection.FaultInjectionRuleBuilder;
import com.azure.cosmos.test.faultinjection.FaultInjectionServerErrorType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;
import org.mockito.Mockito;
import org.testng.ITestContext;
import org.testng.SkipException;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Factory;
import org.testng.annotations.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class GatewayCompoundSessionTokenE2ETest {
    private static final Duration WAIT = Duration.ofSeconds(60);
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final int OVERSIZED_TOKEN_MIN_BYTES = 68 * 1024;
    private static final String THIN_CLIENT_PORT_INDICATOR = ":10250";

    private final CosmosClientBuilder builder;
    private final Map<String, ISessionToken> tokens = new LinkedHashMap<>();
    private final Map<String, ObjectNode> representatives = new LinkedHashMap<>();
    private final List<ObjectNode> items = new ArrayList<>();
    private final Map<String, ISessionToken> hpkTokens = new LinkedHashMap<>();
    private final List<String> hpkTenant0Ids = new ArrayList<>();

    private boolean useThinClient;
    private String databaseId;
    private boolean createdOwnDatabase;
    private String itemsContainerId;
    private String hpkContainerId;
    private List<String> regions = Collections.emptyList();
    private String oversizedCompoundToken;
    private String oversizedHpkCompoundToken;
    private String oversizedUnscopableToken;

    @Factory(dataProvider = "clientBuildersWithGatewayAndHttp2", dataProviderClass = TestSuiteBase.class)
    public GatewayCompoundSessionTokenE2ETest(CosmosClientBuilder builder) {
        this.builder = builder.consistencyLevel(ConsistencyLevel.SESSION)
            .sessionRetryOptions(new SessionRetryOptionsBuilder()
                .regionSwitchHint(CosmosRegionSwitchHint.REMOTE_REGION_PREFERRED)
                .maxRetriesPerRegion(1)
                .minTimeoutPerRegion(Duration.ofMillis(100))
                .build());
    }

    @BeforeClass(groups = {"fast", "thinclient", "thinclientEndpointProbe"}, timeOut = 300000)
    public void setup(ITestContext context) {
        try (CosmosAsyncClient writer = builder.buildAsyncClient()) {
            GlobalEndpointManager globalEndpointManager = ReflectionUtils.getGlobalEndpointManager(
                (RxDocumentClientImpl) CosmosBridgeInternal.getAsyncDocumentClient(writer));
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
                awaitThinClientProbe(writer);
            } else {
                Collection<DatabaseAccountLocation> thinLocations = account.getThinClientReadableLocations();
                if (thinLocations != null && !thinLocations.isEmpty()) {
                    useThinClient = true;
                    awaitThinClientProbe(writer);
                } else {
                    useThinClient = false;
                }
            }

            Iterable<DatabaseAccountLocation> readableLocations = useThinClient
                ? account.getThinClientReadableLocations()
                : account.getReadableLocations();
            if (readableLocations != null) {
                List<String> resolvedRegions = new ArrayList<>();
                for (DatabaseAccountLocation location : readableLocations) {
                    resolvedRegions.add(location.getName());
                }
                regions = resolvedRegions;
            }
            if (!regions.isEmpty()) {
                builder.preferredRegions(regions);
            }

            String sharedDbId = TestSuiteBase.getSharedDatabaseId();
            CosmosAsyncDatabase database;
            if (sharedDbId != null) {
                database = writer.getDatabase(sharedDbId);
                createdOwnDatabase = false;
            } else {
                database = TestSuiteBase.createTestDatabase(writer, "compound-session");
                createdOwnDatabase = true;
            }
            databaseId = database.getId();

            itemsContainerId = "session-items-" + UUID.randomUUID();
            CosmosAsyncContainer container = TestSuiteBase.createCollection(
                database,
                new CosmosContainerProperties(itemsContainerId, "/pk"),
                new CosmosContainerRequestOptions(),
                10100);
            assertThat(container.getFeedRanges().block(WAIT)).hasSizeGreaterThanOrEqualTo(2);

            for (int i = 0; i < 128 && (tokens.size() < 2 || items.size() < 6); i++) {
                ObjectNode item = MAPPER.createObjectNode()
                    .put("id", "item-" + i)
                    .put("pk", "partition-" + i)
                    .put("version", i + 1);
                CosmosItemResponse<ObjectNode> response = container.createItem(item).block(WAIT);
                assertExpectedTransportUsed(response.getDiagnostics());
                items.add(item);
                assertThat(response.getSessionToken()).isNotBlank();
                for (String segment : response.getSessionToken().split(",")) {
                    String[] parts = segment.split(":", 2);
                    assertThat(parts).hasSize(2);
                    tokens.merge(parts[0], SessionTokenHelper.parse(parts[1]), ISessionToken::merge);
                    representatives.put(parts[0], item);
                }
            }
            assertThat(tokens).as("Fixture must cover distinct physical ranges").hasSizeGreaterThanOrEqualTo(2);

            hpkContainerId = "session-hpk-" + UUID.randomUUID();
            PartitionKeyDefinition hpkDefinition = new PartitionKeyDefinition();
            hpkDefinition.setKind(PartitionKind.MULTI_HASH);
            hpkDefinition.setVersion(PartitionKeyDefinitionVersion.V2);
            hpkDefinition.setPaths(Arrays.asList("/tenantId", "/userId"));
            CosmosAsyncContainer hpkContainer = TestSuiteBase.createCollection(
                database,
                new CosmosContainerProperties(hpkContainerId, hpkDefinition),
                new CosmosContainerRequestOptions(),
                10100);
            assertThat(hpkContainer.getFeedRanges().block(WAIT)).hasSizeGreaterThanOrEqualTo(2);

            for (int tenant = 0; tenant < 16; tenant++) {
                for (int user = 0; user < 3; user++) {
                    String id = "tenant-" + tenant + "-user-" + user;
                    ObjectNode item = MAPPER.createObjectNode()
                        .put("id", id)
                        .put("tenantId", "tenant-" + tenant)
                        .put("userId", "user-" + user);
                    CosmosItemResponse<ObjectNode> created = hpkContainer.createItem(item).block(WAIT);
                    assertExpectedTransportUsed(created.getDiagnostics());
                    String[] parts = created.getSessionToken().split(":", 2);
                    hpkTokens.merge(parts[0], SessionTokenHelper.parse(parts[1]), ISessionToken::merge);
                    if (tenant == 0) {
                        hpkTenant0Ids.add(id);
                    }
                }
            }
            assertThat(hpkTokens).as("HPK fixture must cover at least two physical partitions")
                .hasSizeGreaterThanOrEqualTo(2);

            oversizedCompoundToken = buildOversizedCompoundToken(tokens, OVERSIZED_TOKEN_MIN_BYTES);
            oversizedHpkCompoundToken = buildOversizedCompoundToken(hpkTokens, OVERSIZED_TOKEN_MIN_BYTES);
            oversizedUnscopableToken = buildOversizedCompoundToken(Collections.emptyMap(), OVERSIZED_TOKEN_MIN_BYTES);

            assertThat(oversizedCompoundToken.length()).isGreaterThan(32 * 1024);
            assertThat(oversizedHpkCompoundToken.length()).isGreaterThan(32 * 1024);
            assertThat(oversizedUnscopableToken.length()).isGreaterThan(32 * 1024);
        }
    }

    @DataProvider
    public Object[][] metadataModes() {
        return new Object[][] {{false}, {true}};
    }

    // Verify oversized (>32 KB) compound progress is scoped on the wire for point reads and resumed queries
    // with cold or warm metadata across both Gateway V1 and Gateway V2.
    @Test(groups = {"fast", "thinclient", "thinclientEndpointProbe"}, dataProvider = "metadataModes", timeOut = 180000)
    public void replayOversizedCompoundTokenThroughPointReadsAndResumedQuery(boolean preloadMetadata) throws Exception {
        try (CosmosAsyncClient reader = buildReadyClient()) {
            CosmosAsyncContainer container = reader.getDatabase(databaseId).getContainer(itemsContainerId);
            if (preloadMetadata) {
                container.getFeedRanges().block(WAIT);
            }

            try (WireTokenRecorder recorder = new WireTokenRecorder(reader, useThinClient, OperationType.Read)) {
                CosmosItemRequestOptions options = new CosmosItemRequestOptions()
                    .setSessionToken(oversizedCompoundToken)
                    .setCosmosEndToEndOperationLatencyPolicyConfig(policy(false));
                for (Map.Entry<String, ObjectNode> entry : representatives.entrySet()) {
                    String expectedRangeId = entry.getKey();
                    ObjectNode item = entry.getValue();
                    CosmosItemResponse<ObjectNode> response = container.readItem(
                        item.get("id").asText(),
                        new PartitionKey(item.get("pk").asText()),
                        options,
                        ObjectNode.class).block(WAIT);
                    assertThat(response.getItem().get("version")).isEqualTo(item.get("version"));
                    assertExpectedTransportUsed(response.getDiagnostics());
                    assertThat(response.getDiagnostics().toString()).doesNotContain("could not be evaluated");
                    assertThat(recorder.wireTokens)
                        .contains(expectedRangeId + ":" + tokens.get(expectedRangeId).convertToString());
                }
                assertThat(options.getSessionToken()).isEqualTo(oversizedCompoundToken);
                assertThat(recorder.wireTokens).hasSize(representatives.size());
                assertThat(recorder.wireTokens).allSatisfy(wireToken -> {
                    assertThat(wireToken).isNotBlank();
                    assertThat(wireToken).doesNotContain(",");
                    assertThat(wireToken.length()).isLessThan(512);
                });
                assertThat(recorder.originalTokensSeen).allSatisfy(
                    original -> assertThat(original).isEqualTo(oversizedCompoundToken));
            }

            try (WireTokenRecorder recorder = new WireTokenRecorder(reader, useThinClient, OperationType.Query)) {
                List<String> ids = new ArrayList<>();
                String continuation = null;
                int pages = 0;
                do {
                    CosmosQueryRequestOptions query = new CosmosQueryRequestOptions()
                        .setSessionToken(oversizedCompoundToken)
                        .setCosmosEndToEndOperationLatencyPolicyConfig(policy(false));
                    FeedResponse<ObjectNode> page = container.queryItems("SELECT * FROM c", query, ObjectNode.class)
                        .byPage(continuation, 2).next().block(WAIT);
                    assertThat(page).isNotNull();
                    for (ObjectNode item : page.getResults()) {
                        ids.add(item.get("id").asText());
                        assertThat(items).anySatisfy(expected -> {
                            assertThat(item.get("id")).isEqualTo(expected.get("id"));
                            assertThat(item.get("version")).isEqualTo(expected.get("version"));
                        });
                    }
                    assertExpectedTransportUsed(page.getCosmosDiagnostics());
                    assertThat(page.getCosmosDiagnostics().toString()).doesNotContain("could not be evaluated");
                    assertThat(query.getSessionToken()).isEqualTo(oversizedCompoundToken);
                    continuation = page.getContinuationToken();
                    assertThat(++pages).isLessThan(100);
                } while (continuation != null);

                assertThat(ids).containsExactlyInAnyOrderElementsOf(
                    items.stream().map(item -> item.get("id").asText()).collect(Collectors.toList()));
                assertThat(pages).isGreaterThan(1);
                assertThat(recorder.wireTokens).isNotEmpty();
                assertThat(recorder.wireTokens).allSatisfy(wireToken -> {
                    assertThat(wireToken).isNotBlank();
                    assertThat(wireToken).doesNotContain(",");
                    assertThat(wireToken.length()).isLessThan(512);
                });
                assertThat(recorder.originalTokensSeen).allSatisfy(
                    original -> assertThat(original).isEqualTo(oversizedCompoundToken));
            }
        }
    }

    @DataProvider
    public Object[][] crossPartitionTokenScopes() {
        return new Object[][] {{false}, {true}};
    }

    @Test(groups = {"fast", "thinclient", "thinclientEndpointProbe"}, dataProvider = "crossPartitionTokenScopes", timeOut = 180000)
    public void crossPartitionQueryScopesEachTransportRequestToOnePhysicalRange(boolean duplicateTarget)
        throws Exception {

        assertThat(tokens).as("Fixture must contain progress from at least two physical partitions")
            .hasSizeGreaterThanOrEqualTo(2);
        Map<String, ISessionToken> expectedProgress = new LinkedHashMap<>(tokens);
        String originalToken = oversizedCompoundToken;
        if (duplicateTarget) {
            Map.Entry<String, ISessionToken> target = tokens.entrySet().iterator().next();
            ISessionToken duplicateEntry = target.getValue();
            if (duplicateEntry.getLSN() > 1) {
                duplicateEntry = ConsistencyTestsBase.createSessionToken(duplicateEntry, duplicateEntry.getLSN() - 1);
            }
            // Place the lower duplicate AFTER the higher segment to prove max-merge rather than last-wins.
            originalToken = oversizedCompoundToken + "," + target.getKey() + ":" + duplicateEntry.convertToString();
            expectedProgress.put(target.getKey(), target.getValue().merge(duplicateEntry));
        }
        try (CosmosAsyncClient reader = buildReadyClient()) {
            CosmosAsyncContainer container = reader.getDatabase(databaseId).getContainer(itemsContainerId);
            CosmosQueryRequestOptions options = new CosmosQueryRequestOptions()
                .setSessionToken(originalToken)
                .setCosmosEndToEndOperationLatencyPolicyConfig(policy(false));

            assertQueryTransportScopes(
                reader,
                container,
                expectedProgress,
                options,
                items.stream().map(item -> item.get("id").asText()).collect(Collectors.toList()),
                tokens.size());
        }
    }

    @Test(groups = {"fast", "thinclient", "thinclientEndpointProbe"}, timeOut = 300000)
    public void hierarchicalPrefixQueryScopesOversizedCompoundProgressWithoutWideningEpkRange() throws Exception {
        try (CosmosAsyncClient reader = buildReadyClient()) {
            CosmosAsyncContainer container = reader.getDatabase(databaseId).getContainer(hpkContainerId);
            CosmosQueryRequestOptions options = new CosmosQueryRequestOptions()
                .setSessionToken(oversizedHpkCompoundToken)
                .setPartitionKey(new PartitionKeyBuilder().add("tenant-0").build())
                .setCosmosEndToEndOperationLatencyPolicyConfig(policy(false));

            assertQueryTransportScopes(reader, container, hpkTokens, options, hpkTenant0Ids, 1);
        }
    }

    @DataProvider
    public Object[][] targetProgress() {
        return new Object[][] {{true, false}, {false, false}, {true, true}, {false, true}};
    }

    // Verify unmatched or duplicate compound progress is omitted on the wire with helper diagnostics
    // (eventual fallback) without switching transports.
    @Test(groups = {"fast", "thinclient", "thinclientEndpointProbe"}, dataProvider = "targetProgress", timeOut = 180000)
    public void unrelatedOrUnmatchedOversizedProgressFallsBackCleanly(
        boolean includeTargetProgress, boolean unknownRange) throws Exception {

        try (CosmosAsyncClient reader = buildReadyClient()) {
            CosmosAsyncContainer container = reader.getDatabase(databaseId).getContainer(itemsContainerId);
            Map.Entry<String, ObjectNode> target = representatives.entrySet().iterator().next();
            ObjectNode item = target.getValue();
            Map<String, ISessionToken> progress = new LinkedHashMap<>(tokens);
            if (!includeTargetProgress) {
                progress.remove(target.getKey());
            }
            String original = buildOversizedCompoundToken(progress, OVERSIZED_TOKEN_MIN_BYTES);
            if (unknownRange) {
                original += ",2147483647:1#0";
            }

            try (WireTokenRecorder recorder = new WireTokenRecorder(reader, useThinClient, OperationType.Read)) {
                CosmosItemRequestOptions options = new CosmosItemRequestOptions()
                    .setSessionToken(original)
                    .setCosmosEndToEndOperationLatencyPolicyConfig(policy(false));
                CosmosItemResponse<ObjectNode> response = container.readItem(
                    item.get("id").asText(),
                    new PartitionKey(item.get("pk").asText()),
                    options,
                    ObjectNode.class).block(WAIT);
                assertThat(response.getItem().get("version")).isEqualTo(item.get("version"));
                assertExpectedTransportUsed(response.getDiagnostics());
                String diagnosticsText = response.getDiagnostics().toString();
                assertThat(diagnosticsText).doesNotContain(original);
                if (!includeTargetProgress) {
                    assertThat(diagnosticsText).contains(
                        "could not be evaluated", "truncated, length=" + original.length());
                    assertThat(recorder.wireTokens).containsExactly((String) null);
                } else {
                    assertThat(diagnosticsText).doesNotContain("could not be evaluated");
                    assertThat(recorder.wireTokens)
                        .containsExactly(target.getKey() + ":" + tokens.get(target.getKey()).convertToString());
                }
                assertThat(options.getSessionToken()).isEqualTo(original);
            }
        }
    }

    @Test(groups = {"fast", "thinclient", "thinclientEndpointProbe"}, timeOut = 180000)
    public void duplicateTargetMergesAndUnmatchedQueryFallbackOmitsWireHeader() throws Exception {
        try (CosmosAsyncClient reader = buildReadyClient()) {
            CosmosAsyncContainer container = reader.getDatabase(databaseId).getContainer(itemsContainerId);
            Map.Entry<String, ObjectNode> target = representatives.entrySet().iterator().next();
            ObjectNode item = target.getValue();

            // 1. Duplicate target range inside an oversized compound token merges to max progress on point read
            // (place lower duplicate AFTER higher segment to prove max-merge rather than last-wins).
            ISessionToken existingTargetToken = tokens.get(target.getKey());
            ISessionToken lowerDuplicate = existingTargetToken.getLSN() > 1
                ? ConsistencyTestsBase.createSessionToken(existingTargetToken, existingTargetToken.getLSN() - 1)
                : existingTargetToken;
            String duplicateTargetToken = oversizedCompoundToken
                + "," + target.getKey() + ":" + lowerDuplicate.convertToString();
            try (WireTokenRecorder recorder = new WireTokenRecorder(reader, useThinClient, OperationType.Read)) {
                CosmosItemRequestOptions options = new CosmosItemRequestOptions()
                    .setSessionToken(duplicateTargetToken)
                    .setCosmosEndToEndOperationLatencyPolicyConfig(policy(false));
                CosmosItemResponse<ObjectNode> response = container.readItem(
                    item.get("id").asText(),
                    new PartitionKey(item.get("pk").asText()),
                    options,
                    ObjectNode.class).block(WAIT);
                assertThat(response.getItem().get("version")).isEqualTo(item.get("version"));
                assertExpectedTransportUsed(response.getDiagnostics());
                String diagnosticsText = response.getDiagnostics().toString();
                assertThat(diagnosticsText).doesNotContain("could not be evaluated");
                assertThat(diagnosticsText).doesNotContain(duplicateTargetToken);
                assertThat(options.getSessionToken()).isEqualTo(duplicateTargetToken);
                assertThat(recorder.wireTokens).containsExactly(
                    target.getKey() + ":" + existingTargetToken.merge(lowerDuplicate).convertToString());
            }

            // 2. Oversized unscopable token (no matching range ID) on cross-partition query
            try (WireTokenRecorder recorder = new WireTokenRecorder(reader, useThinClient, OperationType.Query)) {
                CosmosQueryRequestOptions queryOptions = new CosmosQueryRequestOptions()
                    .setSessionToken(oversizedUnscopableToken)
                    .setCosmosEndToEndOperationLatencyPolicyConfig(policy(false));
                List<FeedResponse<ObjectNode>> pages = container
                    .queryItems("SELECT * FROM c", queryOptions, ObjectNode.class)
                    .byPage(4)
                    .collectList()
                    .block(WAIT);
                List<String> actualIds = pages.stream()
                    .flatMap(p -> p.getResults().stream())
                    .map(doc -> doc.get("id").asText())
                    .collect(Collectors.toList());
                assertThat(actualIds).containsExactlyInAnyOrderElementsOf(
                    items.stream().map(doc -> doc.get("id").asText()).collect(Collectors.toList()));
                assertThat(pages).allSatisfy(p -> {
                    assertExpectedTransportUsed(p.getCosmosDiagnostics());
                    assertThat(p.getCosmosDiagnostics().toString()).doesNotContain(oversizedUnscopableToken);
                });
                assertThat(pages).anySatisfy(p -> assertThat(p.getCosmosDiagnostics().toString())
                    .contains("could not be evaluated", "truncated, length=" + oversizedUnscopableToken.length()));
                assertThat(recorder.wireTokens).isNotEmpty();
                assertThat(recorder.wireTokens).allSatisfy(wireToken -> assertThat(wireToken).isNull());
            }
        }
    }

    // Verify an unattainable session position inside an oversized token fails with 404/1002 instead of silently
    // dropping required progress.
    @Test(groups = {"fast", "thinclient", "thinclientEndpointProbe"}, timeOut = 180000)
    public void advancedTargetProgressInsideOversizedTokenIsNotSilentlyDropped() throws Exception {
        try (CosmosAsyncClient reader = buildReadyClient()) {
            CosmosAsyncContainer container = reader.getDatabase(databaseId).getContainer(itemsContainerId);
            Map.Entry<String, ObjectNode> target = representatives.entrySet().iterator().next();
            Map<String, ISessionToken> advanced = new LinkedHashMap<>(tokens);
            ISessionToken token = advanced.get(target.getKey());
            advanced.put(target.getKey(), ConsistencyTestsBase.createSessionToken(token, token.getLSN() + 1_000_000));
            String oversizedAdvancedToken = buildOversizedCompoundToken(advanced, OVERSIZED_TOKEN_MIN_BYTES);
            ObjectNode item = target.getValue();
            CosmosItemRequestOptions options = new CosmosItemRequestOptions()
                .setSessionToken(oversizedAdvancedToken);

            assertThatThrownBy(() -> container.readItem(
                item.get("id").asText(),
                new PartitionKey(item.get("pk").asText()),
                options,
                ObjectNode.class).block(WAIT))
                .isInstanceOfSatisfying(CosmosException.class, error -> {
                    assertThat(error.getStatusCode()).isEqualTo(404);
                    assertThat(error.getSubStatusCode())
                        .isEqualTo(HttpConstants.SubStatusCodes.READ_SESSION_NOT_AVAILABLE);
                    assertExpectedTransportUsed(error.getDiagnostics());
                });
        }
    }

    // Verify ambient session resolution for a partial HPK prefix query uses a single-range session token on the wire.
    @Test(groups = {"fast", "thinclient", "thinclientEndpointProbe"}, timeOut = 180000)
    public void ambientPartialHpkPrefixQueryUsesSingleRangeSessionToken() throws Exception {
        try (CosmosAsyncClient client = buildReadyClient()) {
            CosmosAsyncContainer hpkContainer = client.getDatabase(databaseId).getContainer(hpkContainerId);
            List<FeedResponse<ObjectNode>> warmPages = hpkContainer
                .queryItems("SELECT * FROM c", new CosmosQueryRequestOptions(), ObjectNode.class)
                .byPage(50)
                .collectList()
                .block(WAIT);
            assertThat(warmPages).isNotEmpty();

            try (WireTokenRecorder recorder = new WireTokenRecorder(client, useThinClient, OperationType.Query)) {
                CosmosQueryRequestOptions prefixOptions = new CosmosQueryRequestOptions()
                    .setPartitionKey(new PartitionKeyBuilder().add("tenant-0").build());
                List<FeedResponse<ObjectNode>> pages = hpkContainer
                    .queryItems("SELECT * FROM c", prefixOptions, ObjectNode.class)
                    .byPage(10)
                    .collectList()
                    .block(WAIT);
                List<String> actualIds = pages.stream()
                    .flatMap(p -> p.getResults().stream())
                    .map(doc -> doc.get("id").asText())
                    .collect(Collectors.toList());

                assertThat(actualIds).containsExactlyInAnyOrderElementsOf(hpkTenant0Ids);
                assertThat(pages).allSatisfy(p -> assertExpectedTransportUsed(p.getCosmosDiagnostics()));
                assertThat(recorder.wireTokens).isNotEmpty();
                assertThat(recorder.wireTokens).allSatisfy(wireToken -> {
                    assertThat(wireToken).isNotBlank();
                    assertThat(wireToken).doesNotContain(",");
                });
            }
        }
    }

    // Verify semicolon-delimited oversized tokens scope identically and malformed segments fail fast with HTTP 400
    // before any wire request is sent.
    @Test(groups = {"fast", "thinclient", "thinclientEndpointProbe"}, timeOut = 180000)
    public void semicolonDelimitedOversizedTokenScopesAndMalformedTokenFailsFastWith400() throws Exception {
        try (CosmosAsyncClient reader = buildReadyClient()) {
            CosmosAsyncContainer container = reader.getDatabase(databaseId).getContainer(itemsContainerId);
            Map.Entry<String, ObjectNode> target = representatives.entrySet().iterator().next();
            ObjectNode item = target.getValue();
            String expectedWireToken = target.getKey() + ":" + tokens.get(target.getKey()).convertToString();

            String semicolonToken = oversizedCompoundToken.replace(',', ';');
            assertThat(semicolonToken.length()).isGreaterThan(32 * 1024);
            assertThat(semicolonToken).doesNotContain(",");
            try (WireTokenRecorder recorder = new WireTokenRecorder(reader, useThinClient, OperationType.Read)) {
                CosmosItemRequestOptions options = new CosmosItemRequestOptions()
                    .setSessionToken(semicolonToken)
                    .setCosmosEndToEndOperationLatencyPolicyConfig(policy(false));
                CosmosItemResponse<ObjectNode> response = container.readItem(
                    item.get("id").asText(),
                    new PartitionKey(item.get("pk").asText()),
                    options,
                    ObjectNode.class).block(WAIT);
                assertThat(response.getItem().get("version")).isEqualTo(item.get("version"));
                assertExpectedTransportUsed(response.getDiagnostics());
                assertThat(response.getDiagnostics().toString()).doesNotContain("could not be evaluated");
                assertThat(options.getSessionToken()).isEqualTo(semicolonToken);
                assertThat(recorder.wireTokens).containsExactly(expectedWireToken);
                assertThat(recorder.originalTokensSeen).allSatisfy(
                    original -> assertThat(original).isEqualTo(semicolonToken));
            }

            String malformedToken = oversizedCompoundToken + ",999:not-a-vector";
            try (WireTokenRecorder recorder = new WireTokenRecorder(reader, useThinClient, OperationType.Read)) {
                CosmosItemRequestOptions options = new CosmosItemRequestOptions()
                    .setSessionToken(malformedToken)
                    .setCosmosEndToEndOperationLatencyPolicyConfig(policy(false));
                assertThatThrownBy(() -> container.readItem(
                    item.get("id").asText(),
                    new PartitionKey(item.get("pk").asText()),
                    options,
                    ObjectNode.class).block(WAIT))
                    .isInstanceOfSatisfying(CosmosException.class, error ->
                        assertThat(error.getStatusCode()).isEqualTo(400));
                assertThat(options.getSessionToken()).isEqualTo(malformedToken);
                assertThat(recorder.wireTokens).isEmpty();
            }
        }
    }

    // Verify TransactionalBatch with an oversized compound token scopes the wire session token to one physical range.
    @Test(groups = {"fast", "thinclient", "thinclientEndpointProbe"}, timeOut = 180000)
    public void batchWithOversizedCompoundTokenScopesWireSessionToken() throws Exception {
        try (CosmosAsyncClient reader = buildReadyClient()) {
            CosmosAsyncContainer container = reader.getDatabase(databaseId).getContainer(itemsContainerId);
            Map.Entry<String, ObjectNode> target = representatives.entrySet().iterator().next();
            ObjectNode item = target.getValue();
            String expectedWireToken = target.getKey() + ":" + tokens.get(target.getKey()).convertToString();

            CosmosBatch batch = CosmosBatch.createCosmosBatch(new PartitionKey(item.get("pk").asText()));
            batch.readItemOperation(item.get("id").asText());
            CosmosBatchRequestOptions batchOptions = new CosmosBatchRequestOptions()
                .setSessionToken(oversizedCompoundToken);

            try (WireTokenRecorder recorder = new WireTokenRecorder(reader, useThinClient, OperationType.Batch)) {
                CosmosBatchResponse batchResponse = container.executeCosmosBatch(batch, batchOptions).block(WAIT);
                assertThat(batchResponse).isNotNull();
                assertThat(batchResponse.isSuccessStatusCode()).isTrue();
                assertExpectedTransportUsed(batchResponse.getDiagnostics());
                assertThat(batchResponse.getDiagnostics().toString()).doesNotContain("could not be evaluated");
                assertThat(batchResponse.getDiagnostics().toString()).doesNotContain(oversizedCompoundToken);
                assertThat(batchOptions.getSessionToken()).isEqualTo(oversizedCompoundToken);
                assertThat(recorder.wireTokens).containsExactly(expectedWireToken);
                assertThat(recorder.originalTokensSeen).allSatisfy(
                    original -> assertThat(original).isEqualTo(oversizedCompoundToken));
            }
        }
    }

    // Verify delayed-primary point and query hedges preserve the caller's oversized compound token across regions.
    @Test(groups = {"fast", "thinclient", "thinclientEndpointProbe"}, timeOut = 180000)
    public void forcedPointAndQueryHedgesRetainCompoundProgress() throws Exception {
        if (regions.size() < 2) {
            throw new SkipException("Forced live hedging requires at least two readable regions");
        }
        try (CosmosAsyncClient reader = buildReadyClient()) {
            CosmosAsyncContainer container = reader.getDatabase(databaseId).getContainer(itemsContainerId);
            ObjectNode item = representatives.values().iterator().next();
            for (FaultInjectionOperationType operation : new FaultInjectionOperationType[] {
                FaultInjectionOperationType.READ_ITEM, FaultInjectionOperationType.QUERY_ITEM}) {
                FaultInjectionRule rule = new FaultInjectionRuleBuilder("compound-session-" + operation)
                    .condition(new FaultInjectionConditionBuilder()
                        .region(regions.get(0))
                        .connectionType(FaultInjectionConnectionType.GATEWAY)
                        .operationType(operation)
                        .build())
                    .result(FaultInjectionResultBuilders.getResultBuilder(FaultInjectionServerErrorType.RESPONSE_DELAY)
                        .delay(Duration.ofSeconds(3))
                        .build())
                    .build();
                OperationType trackedOperation = operation == FaultInjectionOperationType.READ_ITEM
                    ? OperationType.Read
                    : OperationType.Query;
                try {
                    CosmosFaultInjectionHelper.configureFaultInjectionRules(container, Collections.singletonList(rule))
                        .block(WAIT);
                    try (WireTokenRecorder recorder = new WireTokenRecorder(reader, useThinClient, trackedOperation)) {
                        CosmosDiagnostics diagnostics;
                        if (operation == FaultInjectionOperationType.READ_ITEM) {
                            CosmosItemRequestOptions options = new CosmosItemRequestOptions()
                                .setSessionToken(oversizedCompoundToken)
                                .setCosmosEndToEndOperationLatencyPolicyConfig(policy(true));
                            CosmosItemResponse<ObjectNode> response = container.readItem(
                                item.get("id").asText(),
                                new PartitionKey(item.get("pk").asText()),
                                options,
                                ObjectNode.class).block(WAIT);
                            assertThat(response.getItem().get("version")).isEqualTo(item.get("version"));
                            assertThat(options.getSessionToken()).isEqualTo(oversizedCompoundToken);
                            diagnostics = response.getDiagnostics();
                        } else {
                            CosmosQueryRequestOptions options = new CosmosQueryRequestOptions()
                                .setSessionToken(oversizedCompoundToken)
                                .setPartitionKey(new PartitionKey(item.get("pk").asText()))
                                .setCosmosEndToEndOperationLatencyPolicyConfig(policy(true));
                            FeedResponse<ObjectNode> response = container.queryItems(
                                "SELECT * FROM c", options, ObjectNode.class).byPage().next().block(WAIT);
                            assertThat(response.getResults()).anySatisfy(actual ->
                                assertThat(actual.get("version")).isEqualTo(item.get("version")));
                            assertThat(options.getSessionToken()).isEqualTo(oversizedCompoundToken);
                            diagnostics = response.getCosmosDiagnostics();
                        }
                        assertThat(rule.getHitCount()).as("Primary-region request must hit the delay rule").isPositive();
                        assertThat(diagnostics.getContactedRegionNames().stream()
                            .map(RegionNameNormalizer::normalize)
                            .collect(Collectors.toList()))
                            .contains(RegionNameNormalizer.normalize(regions.get(1)));
                        assertExpectedTransportUsed(diagnostics);
                        assertThat(recorder.wireTokens.size()).isGreaterThanOrEqualTo(2);
                        assertThat(recorder.wireTokens).allSatisfy(wireToken -> {
                            assertThat(wireToken).isNotBlank();
                            assertThat(wireToken).doesNotContain(",");
                            assertThat(wireToken.length()).isLessThan(512);
                        });
                        assertThat(recorder.originalTokensSeen).allSatisfy(
                            original -> assertThat(original).isEqualTo(oversizedCompoundToken));
                    }
                } finally {
                    rule.disable();
                    CosmosFaultInjectionHelper.configureFaultInjectionRules(container, Collections.emptyList())
                        .block(WAIT);
                }
            }
        }
    }

    @AfterClass(groups = {"fast", "thinclient", "thinclientEndpointProbe"}, alwaysRun = true, timeOut = 360000)
    public void cleanup() {
        if (databaseId != null) {
            try (CosmosAsyncClient cleanupClient =
                TestSuiteBase.createGatewayHouseKeepingDocumentClient(true).buildAsyncClient()) {
                CosmosAsyncDatabase database = cleanupClient.getDatabase(databaseId);
                if (createdOwnDatabase) {
                    for (int attempt = 0; attempt < 3; attempt++) {
                        TestSuiteBase.safeDeleteDatabase(database);
                        try {
                            database.read().block(Duration.ofSeconds(15));
                        } catch (Exception e) {
                            Throwable unwrapped = reactor.core.Exceptions.unwrap(e);
                            CosmosException cosmosException = unwrapped instanceof CosmosException
                                ? (CosmosException) unwrapped
                                : (unwrapped.getCause() instanceof CosmosException
                                    ? (CosmosException) unwrapped.getCause()
                                    : null);
                            if (cosmosException != null
                                && cosmosException.getStatusCode() == HttpConstants.StatusCodes.NOTFOUND) {
                                return;
                            }
                        }
                    }
                    TestSuiteBase.waitForDatabaseDeletion(cleanupClient, databaseId);
                } else {
                    TestSuiteBase.safeDeleteCollection(database, itemsContainerId);
                    TestSuiteBase.safeDeleteCollection(database, hpkContainerId);
                }
            }
        }
    }

    private CosmosAsyncClient buildReadyClient() {
        CosmosAsyncClient client = builder.buildAsyncClient();
        if (useThinClient) {
            awaitThinClientProbe(client);
        }
        return client;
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

    private void assertQueryTransportScopes(
        CosmosAsyncClient reader,
        CosmosAsyncContainer container,
        Map<String, ISessionToken> progress,
        CosmosQueryRequestOptions options,
        List<String> expectedIds,
        int expectedRangeCount) throws Exception {

        RxDocumentClientImpl client = (RxDocumentClientImpl) CosmosBridgeInternal.getAsyncDocumentClient(reader);
        String collectionRid = container.read().block(WAIT).getProperties().getResourceId();
        CollectionRoutingMap topology = client.getPartitionKeyRangeCache()
            .tryLookupAsync(null, collectionRid, null, null).block(WAIT).v;
        assertThat(topology.getOrderedPartitionKeyRanges()).hasSizeGreaterThanOrEqualTo(2);
        String originalToken = options.getSessionToken();
        try (QueryScopeRecorder recorder = new QueryScopeRecorder(
            client, useThinClient, topology, progress, originalToken)) {

            List<FeedResponse<ObjectNode>> pages = container.queryItems("SELECT * FROM c", options, ObjectNode.class)
                .byPage(2).collectList().block(WAIT);
            List<String> actualIds = new ArrayList<>();
            boolean sawFallback = false;
            for (FeedResponse<ObjectNode> page : pages) {
                assertExpectedTransportUsed(page.getCosmosDiagnostics());
                String pageDiag = page.getCosmosDiagnostics().toString();
                assertThat(pageDiag).doesNotContain(originalToken);
                sawFallback |= pageDiag.contains("could not be evaluated");
                page.getResults().forEach(item -> actualIds.add(item.get("id").asText()));
            }
            assertThat(sawFallback).as("Only an intentionally unscopable range should report fallback")
                .isEqualTo(progress.containsValue(null));
            assertThat(actualIds).containsExactlyInAnyOrderElementsOf(expectedIds);
            assertThat(recorder.rangeIds).as("Distinct physical targets entering transport")
                .hasSize(expectedRangeCount);
            assertThat(recorder.wireRangeIds).containsExactlyInAnyOrderElementsOf(recorder.rangeIds);
            assertThat(options.getSessionToken()).isEqualTo(originalToken);
        }
    }

    private static void awaitThinClientProbe(CosmosAsyncClient client) {
        if (Configs.isThinClientEnabled() != null) {
            return;
        }
        GlobalEndpointManager gem = ReflectionUtils.getGlobalEndpointManager(
            (RxDocumentClientImpl) CosmosBridgeInternal.getAsyncDocumentClient(client));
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

    private static CosmosEndToEndOperationLatencyPolicyConfig policy(boolean hedge) {
        CosmosEndToEndOperationLatencyPolicyConfigBuilder policyBuilder =
            new CosmosEndToEndOperationLatencyPolicyConfigBuilder(Duration.ofSeconds(20));
        if (hedge) {
            policyBuilder.availabilityStrategy(new ThresholdBasedAvailabilityStrategy(
                Duration.ofMillis(100), Duration.ofMillis(100)));
        }
        return policyBuilder.build();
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

    private static String decodeRntbdSessionToken(byte[] body) {
        ByteBuf buffer = Unpooled.wrappedBuffer(body);
        try {
            buffer.writerIndex(buffer.getIntLE(0));
            RntbdRequest decoded = RntbdRequest.decode(buffer);
            String token = decoded.getHeader(RntbdRequestHeader.SessionToken);
            return token == null || token.isEmpty() ? null : token;
        } finally {
            buffer.release();
        }
    }

    private static final class WireTokenRecorder implements AutoCloseable {
        private final RxDocumentClientImpl client;
        private final boolean thinClient;
        private final RxStoreModel originalProxy;
        private final RxStoreModel originalStoreModel;
        private final List<String> wireTokens = new CopyOnWriteArrayList<>();
        private final List<String> originalTokensSeen = new CopyOnWriteArrayList<>();

        private WireTokenRecorder(
            CosmosAsyncClient asyncClient, boolean thinClient, OperationType trackedOperation) throws Exception {

            this.client = (RxDocumentClientImpl) CosmosBridgeInternal.getAsyncDocumentClient(asyncClient);
            this.thinClient = thinClient;
            this.originalStoreModel = ReflectionUtils.getRxServerStoreModel(client);

            if (thinClient) {
                this.originalProxy = ReflectionUtils.getThinProxy(client);
                assertThat(originalProxy).isInstanceOf(ThinClientStoreModel.class);
                ThinClientStoreModel spy = Mockito.spy((ThinClientStoreModel) originalProxy);
                Mockito.doAnswer(invocation -> {
                    RxDocumentServiceRequest request = invocation.getArgument(0);
                    HttpRequest wireRequest = (HttpRequest) invocation.callRealMethod();
                    if (request.getResourceType() == ResourceType.Document
                        && request.getOperationType() == trackedOperation) {
                        originalTokensSeen.add(request.getHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN));
                        return wireRequest.withBody(wireRequest.body().doOnNext(body ->
                            wireTokens.add(decodeRntbdSessionToken(body))));
                    }
                    return wireRequest;
                }).when(spy).wrapInHttpRequest(Mockito.any(), Mockito.any());
                ReflectionUtils.setThinProxy(client, spy);
            } else {
                this.originalProxy = ReflectionUtils.getGatewayProxy(client);
                assertThat(originalProxy).isInstanceOf(RxGatewayStoreModel.class);
                RxGatewayStoreModel spy = Mockito.spy((RxGatewayStoreModel) originalProxy);
                Mockito.doAnswer(invocation -> {
                    RxDocumentServiceRequest request = invocation.getArgument(0);
                    HttpRequest wireRequest = (HttpRequest) invocation.callRealMethod();
                    if (request.getResourceType() == ResourceType.Document
                        && request.getOperationType() == trackedOperation) {
                        originalTokensSeen.add(request.getHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN));
                        wireTokens.add(wireRequest.headers().value(HttpConstants.HttpHeaders.SESSION_TOKEN));
                    }
                    return wireRequest;
                }).when(spy).wrapInHttpRequest(Mockito.any(), Mockito.any());
                ReflectionUtils.setGatewayProxy(client, spy);
                if (originalStoreModel == originalProxy) {
                    ReflectionUtils.setServerStoreModel(client, spy);
                }
            }
        }

        @Override
        public void close() {
            if (thinClient) {
                ReflectionUtils.setThinProxy(client, originalProxy);
            } else {
                ReflectionUtils.setGatewayProxy(client, originalProxy);
                ReflectionUtils.setServerStoreModel(client, originalStoreModel);
            }
        }
    }

    private static final class QueryScopeRecorder implements AutoCloseable {
        private final RxDocumentClientImpl client;
        private final boolean thinClient;
        private final RxStoreModel originalProxy;
        private final RxStoreModel originalStoreModel;
        private final Set<String> rangeIds = ConcurrentHashMap.newKeySet();
        private final Set<String> wireRangeIds = ConcurrentHashMap.newKeySet();

        private QueryScopeRecorder(
            RxDocumentClientImpl client,
            boolean thinClient,
            CollectionRoutingMap topology,
            Map<String, ISessionToken> progress,
            String originalToken) throws Exception {

            this.client = client;
            this.thinClient = thinClient;
            this.originalStoreModel = ReflectionUtils.getRxServerStoreModel(client);

            RxGatewayStoreModel spy;
            if (thinClient) {
                this.originalProxy = ReflectionUtils.getThinProxy(client);
                assertThat(originalProxy).isInstanceOf(ThinClientStoreModel.class);
                spy = Mockito.spy((ThinClientStoreModel) originalProxy);
            } else {
                this.originalProxy = ReflectionUtils.getGatewayProxy(client);
                assertThat(originalProxy).isInstanceOf(RxGatewayStoreModel.class);
                spy = Mockito.spy((RxGatewayStoreModel) originalProxy);
            }

            Mockito.doAnswer(invocation -> {
                RxDocumentServiceRequest request = invocation.getArgument(0);
                if (isDocumentQuery(request)) {
                    assertThat(request.getEffectiveRange()).as("Each query attempt must have an EPK scope").isNotNull();
                    List<PartitionKeyRange> ranges = topology.getOverlappingRanges(request.getEffectiveRange());
                    assertThat(ranges).as("A data query entering the transport must overlap exactly one physical range")
                        .hasSize(1);
                    assertThat(request.getPartitionKeyRangeIdentity()).isNotNull();
                    String rangeId = request.getPartitionKeyRangeIdentity().getPartitionKeyRangeId();
                    assertThat(rangeId).isEqualTo(ranges.get(0).getId());
                    assertThat(request.getHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN))
                        .isEqualTo(originalToken);
                    rangeIds.add(rangeId);
                }
                return invocation.callRealMethod();
            }).when(spy).performRequestInternal(Mockito.any(), Mockito.any());

            Mockito.doAnswer(invocation -> {
                RxDocumentServiceRequest request = invocation.getArgument(0);
                HttpRequest wireRequest = (HttpRequest) invocation.callRealMethod();
                if (!isDocumentQuery(request)) {
                    return wireRequest;
                }
                String rangeId = request.getPartitionKeyRangeIdentity().getPartitionKeyRangeId();
                assertThat(request.requestContext.resolvedPartitionKeyRange.getId()).isEqualTo(rangeId);
                assertThat(progress).containsKey(rangeId);
                ISessionToken expectedProgress = progress.get(rangeId);
                assertThat(request.requestContext.sessionToken).isEqualTo(expectedProgress);
                if (expectedProgress == null) {
                    assertThat(request.requestContext.getSessionTokenEvaluationResults())
                        .hasSize(1)
                        .allSatisfy(result -> {
                            assertThat(result).contains(
                                "could not be evaluated",
                                "pkRangeId : " + rangeId,
                                "truncated, length=" + originalToken.length());
                            assertThat(result.length()).isLessThan(1024);
                        });
                } else {
                    assertThat(request.requestContext.getSessionTokenEvaluationResults()).isEmpty();
                }

                if (thinClient) {
                    String expectedRntbdToken = expectedProgress == null
                        ? ""
                        : rangeId + ":" + expectedProgress.convertToString();
                    return wireRequest.withBody(wireRequest.body().doOnNext(body -> {
                        ByteBuf buffer = Unpooled.wrappedBuffer(body);
                        try {
                            buffer.writerIndex(buffer.getIntLE(0));
                            RntbdRequest decoded = RntbdRequest.decode(buffer);
                            assertThat(decoded.<String>getHeader(RntbdRequestHeader.SessionToken))
                                .isEqualTo(expectedRntbdToken);
                            ByteBuf start = decoded.getHeader(RntbdRequestHeader.StartEpkHash);
                            try {
                                assertThat(ByteBufUtil.getBytes(start))
                                    .containsExactly(HexConvert.hexToBytes(request.getEffectiveRange().getMin()));
                            } finally {
                                start.release();
                            }
                            ByteBuf end = decoded.getHeader(RntbdRequestHeader.EndEpkHash);
                            try {
                                assertThat(ByteBufUtil.getBytes(end))
                                    .containsExactly(HexConvert.hexToBytes(request.getEffectiveRange().getMax()));
                            } finally {
                                end.release();
                            }
                            assertThat(request.getHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN))
                                .isEqualTo(originalToken);
                            wireRangeIds.add(rangeId);
                        } finally {
                            buffer.release();
                        }
                    }));
                } else {
                    String expectedHttpToken = expectedProgress == null
                        ? null
                        : rangeId + ":" + expectedProgress.convertToString();
                    assertThat(wireRequest.headers().value(HttpConstants.HttpHeaders.SESSION_TOKEN))
                        .isEqualTo(expectedHttpToken);
                    assertThat(request.getHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN))
                        .isEqualTo(originalToken);
                    wireRangeIds.add(rangeId);
                    return wireRequest;
                }
            }).when(spy).wrapInHttpRequest(Mockito.any(), Mockito.any());

            if (thinClient) {
                ReflectionUtils.setThinProxy(client, spy);
            } else {
                ReflectionUtils.setGatewayProxy(client, spy);
                if (originalStoreModel == originalProxy) {
                    ReflectionUtils.setServerStoreModel(client, spy);
                }
            }
        }

        private static boolean isDocumentQuery(RxDocumentServiceRequest request) {
            return request.getOperationType() == OperationType.Query
                && request.getResourceType() == ResourceType.Document;
        }

        @Override
        public void close() {
            if (thinClient) {
                ReflectionUtils.setThinProxy(client, originalProxy);
            } else {
                ReflectionUtils.setGatewayProxy(client, originalProxy);
                ReflectionUtils.setServerStoreModel(client, originalStoreModel);
            }
        }
    }
}
