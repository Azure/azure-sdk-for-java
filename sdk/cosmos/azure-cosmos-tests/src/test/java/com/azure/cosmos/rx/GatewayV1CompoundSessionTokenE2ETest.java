// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.cosmos.rx;

import com.azure.cosmos.ConsistencyLevel;
import com.azure.cosmos.CosmosAsyncClient;
import com.azure.cosmos.CosmosAsyncContainer;
import com.azure.cosmos.CosmosAsyncDatabase;
import com.azure.cosmos.CosmosBridgeInternal;
import com.azure.cosmos.CosmosClientBuilder;
import com.azure.cosmos.CosmosException;
import com.azure.cosmos.CosmosRegionSwitchHint;
import com.azure.cosmos.SessionRetryOptionsBuilder;
import com.azure.cosmos.implementation.Configs;
import com.azure.cosmos.implementation.ConsistencyTestsBase;
import com.azure.cosmos.implementation.GlobalEndpointManager;
import com.azure.cosmos.implementation.HttpConstants;
import com.azure.cosmos.implementation.ISessionToken;
import com.azure.cosmos.implementation.OperationType;
import com.azure.cosmos.implementation.ResourceType;
import com.azure.cosmos.implementation.RxDocumentClientImpl;
import com.azure.cosmos.implementation.RxDocumentServiceRequest;
import com.azure.cosmos.implementation.RxGatewayStoreModel;
import com.azure.cosmos.implementation.RxStoreModel;
import com.azure.cosmos.implementation.SessionTokenHelper;
import com.azure.cosmos.implementation.directconnectivity.ReflectionUtils;
import com.azure.cosmos.implementation.http.HttpRequest;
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
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.mockito.Mockito;
import org.testng.SkipException;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Factory;
import org.testng.annotations.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class GatewayV1CompoundSessionTokenE2ETest {
    private static final Duration WAIT = Duration.ofSeconds(60);
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final int OVERSIZED_TOKEN_MIN_BYTES = 68 * 1024;

    private final CosmosClientBuilder builder;
    private final Map<String, ISessionToken> tokens = new LinkedHashMap<>();
    private final Map<String, ObjectNode> representatives = new LinkedHashMap<>();
    private final List<ObjectNode> items = new ArrayList<>();
    private final Map<String, ISessionToken> hpkTokens = new LinkedHashMap<>();
    private final List<String> hpkTenant0Ids = new ArrayList<>();

    private String databaseId;
    private boolean createdOwnDatabase;
    private String itemsContainerId;
    private String hpkContainerId;
    private String oversizedCompoundToken;
    private String oversizedHpkCompoundToken;
    private String oversizedUnscopableToken;

    @Factory(dataProvider = "clientBuildersWithGatewayAndHttp2", dataProviderClass = TestSuiteBase.class)
    public GatewayV1CompoundSessionTokenE2ETest(CosmosClientBuilder builder) {
        this.builder = builder.consistencyLevel(ConsistencyLevel.SESSION)
            .sessionRetryOptions(new SessionRetryOptionsBuilder()
                .regionSwitchHint(CosmosRegionSwitchHint.REMOTE_REGION_PREFERRED)
                .maxRetriesPerRegion(1)
                .minTimeoutPerRegion(Duration.ofMillis(100))
                .build());
    }

    @BeforeClass(groups = {"fast"}, timeOut = 300000)
    public void setup() {
        if (Boolean.TRUE.equals(Configs.isThinClientEnabled())) {
            throw new SkipException("Gateway V1 compound session token E2E test requires Gateway V1 transport");
        }

        try (CosmosAsyncClient writer = builder.buildAsyncClient()) {
            GlobalEndpointManager globalEndpointManager = ReflectionUtils.getGlobalEndpointManager(
                (RxDocumentClientImpl) CosmosBridgeInternal.getAsyncDocumentClient(writer));
            if (!Boolean.FALSE.equals(Configs.isThinClientEnabled())
                && globalEndpointManager.hasThinClientReadLocations()) {
                throw new SkipException(
                    "Gateway V1 compound session token E2E test skipped because COSMOS.THINCLIENT_ENABLED is not "
                        + "false and the account advertises Gateway V2 thin-client endpoints (probe decision: "
                        + globalEndpointManager.getProxyProbeDecision() + ")");
            }
            String sharedDbId = TestSuiteBase.getSharedDatabaseId();
            CosmosAsyncDatabase database;
            if (sharedDbId != null) {
                database = writer.getDatabase(sharedDbId);
                createdOwnDatabase = false;
            } else {
                database = TestSuiteBase.createTestDatabase(writer, "gw1-compound-session");
                createdOwnDatabase = true;
            }
            databaseId = database.getId();

            itemsContainerId = "gw1-session-items-" + UUID.randomUUID();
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
                items.add(item);
                assertThat(response.getSessionToken()).isNotBlank();
                for (String segment : response.getSessionToken().split(",")) {
                    String[] parts = segment.split(":", 2);
                    assertThat(parts).hasSize(2);
                    tokens.merge(parts[0], SessionTokenHelper.parse(parts[1]), ISessionToken::merge);
                    representatives.put(parts[0], item);
                }
            }
            assertThat(tokens).as("Fixture must cover at least two physical partitions").hasSizeGreaterThanOrEqualTo(2);

            hpkContainerId = "gw1-session-hpk-" + UUID.randomUUID();
            PartitionKeyDefinition hpkDef = new PartitionKeyDefinition();
            hpkDef.setKind(PartitionKind.MULTI_HASH);
            hpkDef.setVersion(PartitionKeyDefinitionVersion.V2);
            hpkDef.setPaths(Arrays.asList("/tenantId", "/userId"));
            CosmosAsyncContainer hpkContainer = TestSuiteBase.createCollection(
                database,
                new CosmosContainerProperties(hpkContainerId, hpkDef),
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

    @Test(groups = {"fast"}, dataProvider = "metadataModes", timeOut = 180000)
    public void pointReadsWithOversizedCompoundTokenScopeOnWire(boolean preloadMetadata) throws Exception {
        try (CosmosAsyncClient reader = builder.buildAsyncClient()) {
            CosmosAsyncContainer container = reader.getDatabase(databaseId).getContainer(itemsContainerId);
            if (preloadMetadata) {
                container.getFeedRanges().block(WAIT);
            }
            try (GatewayWireRecorder recorder = new GatewayWireRecorder(reader, OperationType.Read)) {
                CosmosItemRequestOptions options = new CosmosItemRequestOptions()
                    .setSessionToken(oversizedCompoundToken);
                for (Map.Entry<String, ObjectNode> entry : representatives.entrySet()) {
                    String expectedRangeId = entry.getKey();
                    ObjectNode item = entry.getValue();
                    CosmosItemResponse<ObjectNode> response = container.readItem(
                        item.get("id").asText(),
                        new PartitionKey(item.get("pk").asText()),
                        options,
                        ObjectNode.class).block(WAIT);
                    assertThat(response.getItem().get("version")).isEqualTo(item.get("version"));
                    assertThat(response.getDiagnostics().toString()).doesNotContain("could not be evaluated");
                    assertThat(options.getSessionToken()).isEqualTo(oversizedCompoundToken);
                    assertThat(recorder.wireTokens)
                        .contains(expectedRangeId + ":" + tokens.get(expectedRangeId).convertToString());
                }
                assertThat(recorder.wireTokens).hasSize(representatives.size());
                assertThat(recorder.wireTokens).allSatisfy(wireToken -> {
                    assertThat(wireToken).isNotNull();
                    assertThat(wireToken).doesNotContain(",");
                    assertThat(wireToken.length()).isLessThan(512);
                });
                assertThat(recorder.originalTokensSeen).allSatisfy(
                    original -> assertThat(original).isEqualTo(oversizedCompoundToken));
            }
        }
    }

    @Test(groups = {"fast"}, timeOut = 180000)
    public void crossPartitionQueryWithOversizedCompoundTokenScopesEachRange() throws Exception {
        try (CosmosAsyncClient reader = builder.buildAsyncClient()) {
            CosmosAsyncContainer container = reader.getDatabase(databaseId).getContainer(itemsContainerId);
            try (GatewayWireRecorder recorder = new GatewayWireRecorder(reader, OperationType.Query)) {
                List<String> actualIds = new ArrayList<>();
                String continuation = null;
                int pages = 0;
                do {
                    CosmosQueryRequestOptions options = new CosmosQueryRequestOptions()
                        .setSessionToken(oversizedCompoundToken);
                    FeedResponse<ObjectNode> page = container.queryItems("SELECT * FROM c", options, ObjectNode.class)
                        .byPage(continuation, 2).next().block(WAIT);
                    assertThat(page).isNotNull();
                    assertThat(page.getCosmosDiagnostics().toString()).doesNotContain("could not be evaluated");
                    assertThat(options.getSessionToken()).isEqualTo(oversizedCompoundToken);
                    page.getResults().forEach(item -> actualIds.add(item.get("id").asText()));
                    continuation = page.getContinuationToken();
                    assertThat(++pages).isLessThan(100);
                } while (continuation != null);

                assertThat(actualIds).containsExactlyInAnyOrderElementsOf(
                    items.stream().map(item -> item.get("id").asText()).collect(Collectors.toList()));
                assertThat(pages).isGreaterThan(1);
                assertThat(recorder.wireTokens).isNotEmpty();
                assertThat(recorder.wireTokens).allSatisfy(wireToken -> {
                    assertThat(wireToken).isNotNull();
                    assertThat(wireToken).doesNotContain(",");
                    assertThat(wireToken.length()).isLessThan(512);
                });
                assertThat(recorder.originalTokensSeen).allSatisfy(
                    original -> assertThat(original).isEqualTo(oversizedCompoundToken));
            }
        }
    }

    @Test(groups = {"fast"}, timeOut = 180000)
    public void hierarchicalPrefixQueryWithOversizedCompoundTokenScopesOnWire() throws Exception {
        try (CosmosAsyncClient reader = builder.buildAsyncClient()) {
            CosmosAsyncContainer container = reader.getDatabase(databaseId).getContainer(hpkContainerId);
            try (GatewayWireRecorder recorder = new GatewayWireRecorder(reader, OperationType.Query)) {
                CosmosQueryRequestOptions options = new CosmosQueryRequestOptions()
                    .setSessionToken(oversizedHpkCompoundToken)
                    .setPartitionKey(new PartitionKeyBuilder().add("tenant-0").build());
                List<String> actualIds = container.queryItems("SELECT * FROM c", options, ObjectNode.class)
                    .byPage(2)
                    .collectList()
                    .block(WAIT)
                    .stream()
                    .flatMap(page -> {
                        assertThat(page.getCosmosDiagnostics().toString()).doesNotContain("could not be evaluated");
                        return page.getResults().stream();
                    })
                    .map(item -> item.get("id").asText())
                    .collect(Collectors.toList());

                assertThat(actualIds).containsExactlyInAnyOrderElementsOf(hpkTenant0Ids);
                assertThat(options.getSessionToken()).isEqualTo(oversizedHpkCompoundToken);
                assertThat(recorder.wireTokens).isNotEmpty();
                assertThat(recorder.wireTokens).allSatisfy(wireToken -> {
                    assertThat(wireToken).isNotNull();
                    assertThat(wireToken).doesNotContain(",");
                    assertThat(wireToken.length()).isLessThan(512);
                });
                assertThat(recorder.originalTokensSeen).allSatisfy(
                    original -> assertThat(original).isEqualTo(oversizedHpkCompoundToken));
            }
        }
    }

    @Test(groups = {"fast"}, timeOut = 180000)
    public void unscopableOversizedCompoundTokenFallsBackToEventualOnWire() throws Exception {
        try (CosmosAsyncClient reader = builder.buildAsyncClient()) {
            CosmosAsyncContainer container = reader.getDatabase(databaseId).getContainer(itemsContainerId);
            Map.Entry<String, ObjectNode> target = representatives.entrySet().iterator().next();
            ObjectNode item = target.getValue();

            // 1. Oversized token with no matching range ID on point read
            try (GatewayWireRecorder recorder = new GatewayWireRecorder(reader, OperationType.Read)) {
                CosmosItemRequestOptions options = new CosmosItemRequestOptions()
                    .setSessionToken(oversizedUnscopableToken);
                CosmosItemResponse<ObjectNode> response = container.readItem(
                    item.get("id").asText(),
                    new PartitionKey(item.get("pk").asText()),
                    options,
                    ObjectNode.class).block(WAIT);
                assertThat(response.getItem().get("version")).isEqualTo(item.get("version"));
                assertThat(response.getDiagnostics().toString()).contains("could not be evaluated");
                assertThat(options.getSessionToken()).isEqualTo(oversizedUnscopableToken);
                assertThat(recorder.wireTokens).containsExactly((String) null);
            }

            // 2. Oversized token with duplicate target range entries on point read
            String duplicateTargetToken = target.getKey() + ":" + tokens.get(target.getKey()).convertToString()
                + "," + oversizedCompoundToken;
            try (GatewayWireRecorder recorder = new GatewayWireRecorder(reader, OperationType.Read)) {
                CosmosItemRequestOptions options = new CosmosItemRequestOptions()
                    .setSessionToken(duplicateTargetToken);
                CosmosItemResponse<ObjectNode> response = container.readItem(
                    item.get("id").asText(),
                    new PartitionKey(item.get("pk").asText()),
                    options,
                    ObjectNode.class).block(WAIT);
                assertThat(response.getItem().get("version")).isEqualTo(item.get("version"));
                assertThat(response.getDiagnostics().toString()).contains("could not be evaluated");
                assertThat(options.getSessionToken()).isEqualTo(duplicateTargetToken);
                assertThat(recorder.wireTokens).containsExactly((String) null);
            }

            // 3. Oversized unscopable token on cross-partition query
            try (GatewayWireRecorder recorder = new GatewayWireRecorder(reader, OperationType.Query)) {
                CosmosQueryRequestOptions queryOptions = new CosmosQueryRequestOptions()
                    .setSessionToken(oversizedUnscopableToken);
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
                assertThat(pages).anySatisfy(p ->
                    assertThat(p.getCosmosDiagnostics().toString()).contains("could not be evaluated"));
                assertThat(recorder.wireTokens).isNotEmpty();
                assertThat(recorder.wireTokens).allSatisfy(wireToken -> assertThat(wireToken).isNull());
            }
        }
    }

    @Test(groups = {"fast"}, timeOut = 180000)
    public void advancedTargetProgressInsideOversizedCompoundTokenIsEnforced() throws Exception {
        try (CosmosAsyncClient reader = builder.buildAsyncClient()) {
            CosmosAsyncContainer container = reader.getDatabase(databaseId).getContainer(itemsContainerId);
            Map.Entry<String, ObjectNode> target = representatives.entrySet().iterator().next();
            Map<String, ISessionToken> advanced = new LinkedHashMap<>(tokens);
            ISessionToken current = advanced.get(target.getKey());
            advanced.put(target.getKey(), ConsistencyTestsBase.createSessionToken(current, current.getLSN() + 1_000_000));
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
                });
        }
    }

    @Test(groups = {"fast"}, timeOut = 180000)
    public void ambientPartialHpkPrefixQueryUsesSingleRangeSessionToken() throws Exception {
        try (CosmosAsyncClient client = builder.buildAsyncClient()) {
            CosmosAsyncContainer hpkContainer = client.getDatabase(databaseId).getContainer(hpkContainerId);
            // Warm ambient session container across both physical partitions of the HPK container.
            List<FeedResponse<ObjectNode>> warmPages = hpkContainer
                .queryItems("SELECT * FROM c", new CosmosQueryRequestOptions(), ObjectNode.class)
                .byPage(50)
                .collectList()
                .block(WAIT);
            assertThat(warmPages).isNotEmpty();

            try (GatewayWireRecorder recorder = new GatewayWireRecorder(client, OperationType.Query)) {
                CosmosQueryRequestOptions prefixOptions = new CosmosQueryRequestOptions()
                    .setPartitionKey(new PartitionKeyBuilder().add("tenant-0").build());
                List<String> actualIds = hpkContainer
                    .queryItems("SELECT * FROM c", prefixOptions, ObjectNode.class)
                    .byPage(10)
                    .collectList()
                    .block(WAIT)
                    .stream()
                    .flatMap(p -> p.getResults().stream())
                    .map(doc -> doc.get("id").asText())
                    .collect(Collectors.toList());

                assertThat(actualIds).containsExactlyInAnyOrderElementsOf(hpkTenant0Ids);
                assertThat(recorder.wireTokens).isNotEmpty();
                assertThat(recorder.wireTokens).allSatisfy(wireToken -> {
                    assertThat(wireToken).isNotBlank();
                    assertThat(wireToken).doesNotContain(",");
                });
            }
        }
    }

    @AfterClass(groups = {"fast"}, alwaysRun = true, timeOut = 360000)
    public void cleanup() {
        if (databaseId != null) {
            try (CosmosAsyncClient cleanupClient = builder.buildAsyncClient()) {
                CosmosAsyncDatabase database = cleanupClient.getDatabase(databaseId);
                if (createdOwnDatabase) {
                    TestSuiteBase.safeDeleteDatabase(database);
                    TestSuiteBase.waitForDatabaseDeletion(cleanupClient, databaseId);
                } else {
                    TestSuiteBase.safeDeleteCollection(database, itemsContainerId);
                    TestSuiteBase.safeDeleteCollection(database, hpkContainerId);
                }
            }
        }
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

    private static final class GatewayWireRecorder implements AutoCloseable {
        private final RxDocumentClientImpl client;
        private final RxStoreModel originalGatewayProxy;
        private final RxStoreModel originalStoreModel;
        private final List<String> wireTokens = new CopyOnWriteArrayList<>();
        private final List<String> originalTokensSeen = new CopyOnWriteArrayList<>();

        private GatewayWireRecorder(CosmosAsyncClient asyncClient, OperationType trackedOperation) throws Exception {
            this.client = (RxDocumentClientImpl) CosmosBridgeInternal.getAsyncDocumentClient(asyncClient);
            this.originalGatewayProxy = ReflectionUtils.getGatewayProxy(client);
            this.originalStoreModel = ReflectionUtils.getRxServerStoreModel(client);
            assertThat(originalGatewayProxy).isInstanceOf(RxGatewayStoreModel.class);

            RxGatewayStoreModel spy = Mockito.spy((RxGatewayStoreModel) originalGatewayProxy);
            Mockito.doAnswer(invocation -> {
                RxDocumentServiceRequest request = invocation.getArgument(0);
                HttpRequest httpRequest = (HttpRequest) invocation.callRealMethod();
                if (request.getResourceType() == ResourceType.Document
                    && request.getOperationType() == trackedOperation) {
                    originalTokensSeen.add(request.getHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN));
                    wireTokens.add(httpRequest.headers().value(HttpConstants.HttpHeaders.SESSION_TOKEN));
                }
                return httpRequest;
            }).when(spy).wrapInHttpRequest(Mockito.any(), Mockito.any());

            ReflectionUtils.setGatewayProxy(client, spy);
            if (originalStoreModel == originalGatewayProxy) {
                ReflectionUtils.setServerStoreModel(client, spy);
            }
        }

        @Override
        public void close() {
            ReflectionUtils.setGatewayProxy(client, originalGatewayProxy);
            ReflectionUtils.setServerStoreModel(client, originalStoreModel);
        }
    }
}
