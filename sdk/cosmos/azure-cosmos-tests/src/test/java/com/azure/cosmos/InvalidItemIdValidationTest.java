// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.cosmos;

import com.azure.cosmos.implementation.AsyncDocumentClient;
import com.azure.cosmos.implementation.Configs;
import com.azure.cosmos.implementation.ConnectionPolicy;
import com.azure.cosmos.implementation.CosmosBulkExecutionOptionsImpl;
import com.azure.cosmos.implementation.CosmosTransactionalBulkExecutionOptionsImpl;
import com.azure.cosmos.implementation.DiagnosticsProvider;
import com.azure.cosmos.implementation.DocumentCollection;
import com.azure.cosmos.implementation.HttpConstants;
import com.azure.cosmos.implementation.JsonSerializable;
import com.azure.cosmos.implementation.PartitionKeyRange;
import com.azure.cosmos.implementation.RequestOptions;
import com.azure.cosmos.implementation.Utils;
import com.azure.cosmos.implementation.batch.BatchExecutor;
import com.azure.cosmos.implementation.batch.BulkExecutor;
import com.azure.cosmos.implementation.batch.CosmosBatchBulkOperation;
import com.azure.cosmos.implementation.batch.CosmosBulkTransactionalBatchResponse;
import com.azure.cosmos.implementation.batch.CosmosItemOperationBase;
import com.azure.cosmos.implementation.batch.ItemBatchOperation;
import com.azure.cosmos.implementation.batch.ItemBulkOperation;
import com.azure.cosmos.implementation.batch.PartitionKeyRangeServerBatchRequest;
import com.azure.cosmos.implementation.batch.ServerBatchRequest;
import com.azure.cosmos.implementation.batch.TransactionalBulkExecutor;
import com.azure.cosmos.implementation.routing.CollectionRoutingMap;
import com.azure.cosmos.implementation.routing.PartitionKeyInternalHelper;
import com.azure.cosmos.models.CosmosBatch;
import com.azure.cosmos.models.CosmosBatchRequestOptions;
import com.azure.cosmos.models.CosmosBatchResponse;
import com.azure.cosmos.models.CosmosBulkOperationResponse;
import com.azure.cosmos.models.CosmosItemOperation;
import com.azure.cosmos.models.CosmosItemOperationType;
import com.azure.cosmos.models.CosmosPatchOperations;
import com.azure.cosmos.models.ModelBridgeInternal;
import com.azure.cosmos.models.PartitionKey;
import com.azure.cosmos.models.PartitionKeyDefinition;
import com.azure.cosmos.models.PartitionKeyDefinitionVersion;
import com.azure.cosmos.models.PartitionKind;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Test(groups = "unit", singleThreaded = true)
public class InvalidItemIdValidationTest {
    private String previousSetting;
    private AsyncDocumentClient documentClient;
    private CosmosAsyncContainer container;
    private DocumentCollection collection;
    private List<CosmosItemOperation> dispatchedOperations;

    @BeforeMethod
    public void setUp() {
        previousSetting = System.getProperty(Configs.PREVENT_INVALID_ID_CHARS);
        System.setProperty(Configs.PREVENT_INVALID_ID_CHARS, "false");
        documentClient = mock(AsyncDocumentClient.class, RETURNS_DEEP_STUBS);
        CosmosAsyncClient client = mock(CosmosAsyncClient.class);
        when(client.getDocClientWrapper()).thenReturn(documentClient);
        container = new CosmosAsyncContainer("container", new CosmosAsyncDatabase("database", client));
        when(documentClient.getConnectionPolicy()).thenReturn(ConnectionPolicy.getDefaultPolicy());
        when(documentClient.getEffectiveItemSerializer(any())).thenAnswer(invocation -> {
            CosmosItemSerializer serializer = invocation.getArgument(0);
            return serializer == null ? CosmosItemSerializer.DEFAULT_SERIALIZER : serializer;
        });

        DiagnosticsProvider diagnostics = mock(DiagnosticsProvider.class);
        when(client.getDiagnosticsProvider()).thenReturn(diagnostics);
        doAnswer(invocation -> invocation.getArgument(0)).when(diagnostics).traceEnabledBatchResponsePublisher(
            any(), any(), anyString(), anyString(), anyString(), same(client),
            nullable(ConsistencyLevel.class), any(), any(), any(), nullable(Integer.class));

        PartitionKeyDefinition definition = new PartitionKeyDefinition();
        definition.setPaths(Collections.singletonList("/pk"));
        collection = new DocumentCollection();
        collection.setResourceId("collectionRid");
        collection.setPartitionKey(definition);
        when(documentClient.getCollectionCache()
            .resolveByNameAsync(isNull(), anyString(), isNull(), isNull(), any()))
            .thenReturn(Mono.just(collection));
        CollectionRoutingMap routingMap = mock(CollectionRoutingMap.class);
        when(routingMap.getRangeByEffectivePartitionKey(anyString()))
            .thenReturn(new PartitionKeyRange("0", "", "FF"));
        when(documentClient.getPartitionKeyRangeCache()
            .tryLookupAsync(isNull(), eq("collectionRid"), isNull(), isNull()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(routingMap)));

        dispatchedOperations = Collections.synchronizedList(new ArrayList<>());
        doAnswer(invocation -> {
            ServerBatchRequest request = invocation.getArgument(1);
            dispatchedOperations.addAll(request.getOperations());
            return Mono.just(batchResponse(request, 201));
        }).when(documentClient).executeBatchRequest(
            anyString(), any(), any(), anyBoolean(), anyBoolean(), anyBoolean());
    }

    @AfterMethod(alwaysRun = true)
    public void tearDown() {
        if (previousSetting == null) {
            System.clearProperty(Configs.PREVENT_INVALID_ID_CHARS);
        } else {
            System.setProperty(Configs.PREVENT_INVALID_ID_CHARS, previousSetting);
        }
    }

    @DataProvider
    public Object[][] writeTypes() {
        return new Object[][] {
            { CosmosItemOperationType.CREATE },
            { CosmosItemOperationType.UPSERT },
            { CosmosItemOperationType.REPLACE }
        };
    }

    @Test(dataProvider = "writeTypes")
    public void validatesSerializedWriteBodies(CosmosItemOperationType type) {
        for (boolean bulk : new boolean[] { false, true }) {
            CosmosItemOperationBase operation = operation(type, bulk, item("invalid/id"));
            assertInvalidId(() -> operation.getSerializedOperation(CosmosItemSerializer.DEFAULT_SERIALIZER));
            assertInvalidId(() -> operation(type, bulk, new JsonSerializable("{\"id\":\"invalid/id\"}"))
                .getSerializedOperation(CosmosItemSerializer.DEFAULT_SERIALIZER));

            JsonSerializable valid = operation(type, bulk, item("valid-id"))
                .getSerializedOperation(CosmosItemSerializer.DEFAULT_SERIALIZER);
            assertThat(valid.getObject("resourceBody").get("id").asText()).isEqualTo("valid-id");
        }
    }

    @Test(dataProvider = "writeTypes")
    public void validationUsesCustomSerializerOutput(CosmosItemOperationType type) {
        for (boolean bulk : new boolean[] { false, true }) {
            AtomicInteger count = new AtomicInteger();
            CosmosItemOperationBase rejected = operation(type, bulk, item("valid"));
            assertInvalidId(() -> rejected.getSerializedOperation(serializer("serialized/invalid", count)));
            assertThat(count).hasValue(1);

            count.set(0);
            CosmosItemOperationBase accepted = operation(type, bulk, item("original/invalid"));
            CosmosItemSerializer serializer = serializer("serialized-valid", count);
            JsonSerializable serialized = accepted.getSerializedOperation(serializer);
            assertThat(serialized.getObject("resourceBody").get("id").asText()).isEqualTo("serialized-valid");
            accepted.getSerializedLength(serializer);
            accepted.getSerializedOperation(serializer);
            assertThat(count).hasValue(1);
        }
    }

    @Test
    public void bulkRejectsOnlyInvalidItemsAndCompletes() {
        for (List<String> ids : Arrays.asList(
            Arrays.asList("bad/first", "valid", "bad/last"),
            Arrays.asList("valid-first", "bad/middle", "valid-last"),
            Arrays.asList("bad/first", "bad/last"),
            IntStream.range(0, 600)
                .mapToObj(index -> index % 2 == 0 ? "invalid/" + index : "valid-" + index)
                .collect(Collectors.toList()),
            IntStream.range(0, 600).mapToObj(index -> "invalid/" + index).collect(Collectors.toList()),
            Collections.<String>emptyList())) {

            dispatchedOperations.clear();
            AtomicInteger subscriptions = new AtomicInteger();
            List<CosmosItemOperation> operations = new ArrayList<>();
            for (String id : ids) {
                operations.add(new ItemBulkOperation<>(
                    CosmosItemOperationType.UPSERT, null, new PartitionKey("pk"), null, item(id), id));
            }
            CosmosBulkExecutionOptionsImpl options = new CosmosBulkExecutionOptionsImpl();
            options.setMaxConcurrentCosmosPartitions(1);
            BulkExecutor<String> executor = new BulkExecutor<>(
                container, Flux.defer(() -> {
                    subscriptions.incrementAndGet();
                    return Flux.fromIterable(operations);
                }), options);
            try {
                List<CosmosBulkOperationResponse<String>> responses =
                    executor.execute().collectList().block(Duration.ofSeconds(10));
                assertThat(subscriptions).hasValue(1);
                assertThat(responses).hasSize(ids.size());
                for (CosmosBulkOperationResponse<String> response : responses) {
                    String id = response.getOperation().getContext();
                    assertThat(response.getOperation()).isIn(operations);
                    assertThat(response.getBatchContext()).isEqualTo(id);
                    if (id.contains("/")) {
                        assertThat(response.getException()).isInstanceOf(CosmosException.class);
                        assertCosmosInvalidId((CosmosException) response.getException());
                        assertThat(dispatchedOperations).doesNotContain(response.getOperation());
                    } else {
                        assertThat(response.getException()).isNull();
                        assertThat(response.getResponse().isSuccessStatusCode()).isTrue();
                        assertThat(dispatchedOperations).contains(response.getOperation());
                    }
                }
                assertThat(dispatchedOperations).hasSize((int) ids.stream().filter(id -> !id.contains("/")).count());
            } finally {
                executor.dispose();
            }
        }
    }

    @Test
    public void invalidBatchDoesNotDispatchAnyOperations() {
        for (int invalidIndex = 0; invalidIndex < 3; invalidIndex++) {
            CosmosBatch batch = CosmosBatch.createCosmosBatch(new PartitionKey("pk"));
            for (int i = 0; i < 3; i++) {
                batch.upsertItemOperation(item(i == invalidIndex ? "invalid/id" : "valid-" + i));
            }
            Mono<CosmosBatchResponse> response =
                Mono.defer(() -> new BatchExecutor(container, batch, new RequestOptions(), false).executeAsync());
            assertInvalidId(() -> response.block(Duration.ofSeconds(10)));
        }
        verify(documentClient, never()).executeBatchRequest(
            anyString(), any(), any(), anyBoolean(), anyBoolean(), anyBoolean());
    }

    @Test
    public void bulkValidationPreservesOtherPartitionsAndThrottlingRetries() {
        String otherKey = PartitionKeyInternalHelper.getEffectivePartitionKeyString(
            BridgeInternal.getPartitionKeyInternal(new PartitionKey("other")), collection.getPartitionKey());
        CollectionRoutingMap routingMap = mock(CollectionRoutingMap.class);
        when(routingMap.getRangeByEffectivePartitionKey(anyString()))
            .thenAnswer(invocation -> new PartitionKeyRange(
                otherKey.equals(invocation.getArgument(0)) ? "1" : "0", "", "FF"));
        when(documentClient.getPartitionKeyRangeCache()
            .tryLookupAsync(isNull(), eq("collectionRid"), isNull(), isNull()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(routingMap)));

        CosmosItemOperation first = operation(CosmosItemOperationType.UPSERT, true, item("valid-first"));
        CosmosItemOperation invalid = operation(CosmosItemOperationType.UPSERT, true, item("invalid/id"));
        CosmosItemOperation other = new ItemBulkOperation<>(
            CosmosItemOperationType.CREATE, null, new PartitionKey("other"), null,
            item("valid-other").put("pk", "other"), null);
        Map<CosmosItemOperation, AtomicInteger> attempts = new ConcurrentHashMap<>();
        Set<String> ranges = ConcurrentHashMap.newKeySet();
        doAnswer(invocation -> {
            PartitionKeyRangeServerBatchRequest request = invocation.getArgument(1);
            ranges.add(request.getPartitionKeyRangeId());
            assertThat(request.getOperations()).doesNotContain(invalid).hasSize(1);
            CosmosItemOperation operation = request.getOperations().get(0);
            int attempt = attempts.computeIfAbsent(operation, ignored -> new AtomicInteger()).incrementAndGet();
            return Mono.just(batchResponse(request, operation == first && attempt == 1 ? 429 : 201));
        }).when(documentClient).executeBatchRequest(
            anyString(), any(), any(), anyBoolean(), anyBoolean(), anyBoolean());
        CosmosBulkExecutionOptionsImpl options = new CosmosBulkExecutionOptionsImpl();
        options.setMaxConcurrentCosmosPartitions(2);
        options.setInitialMicroBatchSize(1);
        options.setMaxMicroBatchSize(1);
        BulkExecutor<Void> executor = new BulkExecutor<>(container, Flux.just(first, invalid, other), options);
        try {
            List<CosmosBulkOperationResponse<Void>> responses =
                executor.execute().collectList().block(Duration.ofSeconds(10));
            assertThat(responses).hasSize(3);
            assertThat(ranges).containsExactlyInAnyOrder("0", "1");
            assertThat(attempts.get(first)).hasValue(2);
            assertThat(attempts.get(other)).hasValue(1);
            assertThat(attempts).doesNotContainKey(invalid);
            for (CosmosBulkOperationResponse<Void> response : responses) {
                if (response.getOperation() == invalid) {
                    assertCosmosInvalidId((CosmosException) response.getException());
                } else {
                    assertThat(response.getException()).isNull();
                    assertThat(response.getResponse().isSuccessStatusCode()).isTrue();
                }
            }
        } finally {
            executor.dispose();
        }
    }

    @Test
    public void bulkValidationReusesCustomSerializerForHierarchicalIdRouting() {
        PartitionKeyDefinition definition = new PartitionKeyDefinition();
        definition.setKind(PartitionKind.MULTI_HASH);
        definition.setVersion(PartitionKeyDefinitionVersion.V2);
        definition.setPaths(Arrays.asList("/pk", "/id"));
        collection.setPartitionKey(definition);

        for (String id : new String[] { "serialized-valid", "serialized/invalid" }) {
            dispatchedOperations.clear();
            AtomicInteger count = new AtomicInteger();
            CosmosItemSerializer serializer = serializer(id, count);
            ItemBulkOperation<?, String> operation = new ItemBulkOperation<>(
                CosmosItemOperationType.CREATE, null, new PartitionKey("pk"), null, item("original/id"), "context");
            CosmosBulkExecutionOptionsImpl options = new CosmosBulkExecutionOptionsImpl();
            options.setMaxConcurrentCosmosPartitions(1);
            options.setCustomItemSerializer(serializer);
            BulkExecutor<String> executor = new BulkExecutor<>(container, Flux.just(operation), options);
            try {
                List<CosmosBulkOperationResponse<String>> responses =
                    executor.execute().collectList().block(Duration.ofSeconds(10));
                assertThat(responses).hasSize(1);
                assertThat(count).hasValue(1);
                if (id.contains("/")) {
                    assertCosmosInvalidId((CosmosException) responses.get(0).getException());
                    assertThat(dispatchedOperations).isEmpty();
                } else {
                    assertThat(responses.get(0).getException()).isNull();
                    JsonSerializable serialized = operation.getSerializedOperation(serializer);
                    assertThat(serialized.getString("partitionKey")).contains(id);
                    assertThat(serialized.getObject("resourceBody").get("id").asText()).isEqualTo(id);
                    assertThat(count).hasValue(1);
                }
            } finally {
                executor.dispose();
            }
        }
    }

    @Test
    public void transactionalBulkRejectsInvalidBatchAndContinues() {
        CosmosAsyncContainer batchContainer = spy(container);
        doAnswer(invocation -> {
            CosmosBatch batch = invocation.getArgument(0);
            CosmosBatchRequestOptions options = invocation.getArgument(1);
            return Mono.defer(() -> new BatchExecutor(
                container, batch, ModelBridgeInternal.toRequestOptions(options), false).executeAsync());
        }).when(batchContainer).executeCosmosBatch(any(), any());
        CosmosBatch valid = CosmosBatch.createCosmosBatch(new PartitionKey("pk"));
        valid.upsertItemOperation(item("valid"));
        CosmosBatch invalid = CosmosBatch.createCosmosBatch(new PartitionKey("pk"));
        invalid.upsertItemOperation(item("not-dispatched"));
        invalid.upsertItemOperation(item("invalid/id"));
        CosmosBatchBulkOperation validOperation = new CosmosBatchBulkOperation(valid);
        CosmosBatchBulkOperation invalidOperation = new CosmosBatchBulkOperation(invalid);
        CosmosTransactionalBulkExecutionOptionsImpl options = new CosmosTransactionalBulkExecutionOptionsImpl();
        options.setMaxConcurrentCosmosPartitions(1);
        TransactionalBulkExecutor executor = new TransactionalBulkExecutor(
            batchContainer, Flux.just(invalidOperation, validOperation), options);
        try {
            List<CosmosBulkTransactionalBatchResponse> responses =
                executor.execute().collectList().block(Duration.ofSeconds(10));
            assertThat(responses).hasSize(2);
            for (CosmosBulkTransactionalBatchResponse response : responses) {
                if (response.getCosmosBatchBulkOperation() == invalidOperation) {
                    assertCosmosInvalidId((CosmosException) response.getException());
                } else {
                    assertThat(response.getCosmosBatchBulkOperation()).isSameAs(validOperation);
                    assertThat(response.getException()).isNull();
                    assertThat(response.getResponse().isSuccessStatusCode()).isTrue();
                }
            }
            assertThat(dispatchedOperations).hasSize(1);
            assertThat(dispatchedOperations.get(0).<ObjectNode>getItem().get("id").asText()).isEqualTo("valid");
        } finally {
            executor.dispose();
        }
    }

    @Test
    public void disabledBulkAndBatchDispatchInvalidIds() {
        for (String setting : new String[] { "true", null }) {
            if (setting == null) {
                System.clearProperty(Configs.PREVENT_INVALID_ID_CHARS);
            } else {
                System.setProperty(Configs.PREVENT_INVALID_ID_CHARS, setting);
            }
            CosmosItemOperation bulkOperation = operation(CosmosItemOperationType.CREATE, true, item("invalid/id"));
            CosmosBulkExecutionOptionsImpl options = new CosmosBulkExecutionOptionsImpl();
            options.setMaxConcurrentCosmosPartitions(1);
            options.setInitialMicroBatchSize(1);
            BulkExecutor<Void> executor = new BulkExecutor<>(container, Flux.just(bulkOperation), options);
            try {
                List<CosmosBulkOperationResponse<Void>> responses =
                    executor.execute().collectList().block(Duration.ofSeconds(10));
                assertThat(responses).hasSize(1);
                assertThat(responses.get(0).getException()).isNull();
                assertThat(dispatchedOperations).contains(bulkOperation);
            } finally {
                executor.dispose();
            }

            CosmosBatch batch = CosmosBatch.createCosmosBatch(new PartitionKey("pk"));
            batch.createItemOperation(item("invalid/id"));
            assertThat(new BatchExecutor(container, batch, new RequestOptions(), false)
                .executeAsync().block(Duration.ofSeconds(10)).isSuccessStatusCode()).isTrue();
        }
    }

    @Test(dataProvider = "writeTypes")
    public void disabledValidationPreservesWriteBodies(CosmosItemOperationType type) {
        for (String setting : new String[] { "true", null }) {
            if (setting == null) {
                System.clearProperty(Configs.PREVENT_INVALID_ID_CHARS);
            } else {
                System.setProperty(Configs.PREVENT_INVALID_ID_CHARS, setting);
            }
            for (boolean bulk : new boolean[] { false, true }) {
                JsonSerializable serialized = operation(type, bulk, item("invalid/id"))
                    .getSerializedOperation(CosmosItemSerializer.DEFAULT_SERIALIZER);
                assertThat(serialized.getObject("resourceBody").get("id").asText()).isEqualTo("invalid/id");
            }
        }
    }

    @Test
    public void validationDoesNotChangeAddressingOrServiceOwnedIdChecks() {
        for (boolean bulk : new boolean[] { false, true }) {
            for (CosmosItemOperationType type : new CosmosItemOperationType[] {
                CosmosItemOperationType.READ, CosmosItemOperationType.DELETE }) {
                operation(type, bulk, null).getSerializedOperation(CosmosItemSerializer.DEFAULT_SERIALIZER);
            }
            operation(CosmosItemOperationType.PATCH, bulk, CosmosPatchOperations.create().set("/value", "value"))
                .getSerializedOperation(CosmosItemSerializer.DEFAULT_SERIALIZER);
            operation(CosmosItemOperationType.CREATE, bulk, Utils.getSimpleObjectMapper().createObjectNode())
                .getSerializedOperation(CosmosItemSerializer.DEFAULT_SERIALIZER);
            operation(CosmosItemOperationType.CREATE, bulk, Utils.getSimpleObjectMapper().createObjectNode().put("id", 1))
                .getSerializedOperation(CosmosItemSerializer.DEFAULT_SERIALIZER);
        }
    }

    private CosmosItemOperationBase operation(CosmosItemOperationType type, boolean bulk, Object item) {
        return bulk
            ? new ItemBulkOperation<>(type, "address/id", new PartitionKey("pk"), null, item, null)
            : new ItemBatchOperation<>(type, "address/id", new PartitionKey("pk"), null, item);
    }

    private ObjectNode item(String id) {
        return Utils.getSimpleObjectMapper().createObjectNode().put("id", id).put("pk", "pk");
    }

    private CosmosItemSerializer serializer(String id, AtomicInteger count) {
        return new CosmosItemSerializer() {
            @Override
            public <T> Map<String, Object> serialize(T item) {
                count.incrementAndGet();
                return Collections.singletonMap("id", id);
            }

            @Override
            public <T> T deserialize(Map<String, Object> jsonNodeMap, Class<T> classType) {
                throw new UnsupportedOperationException();
            }
        };
    }

    private CosmosBatchResponse batchResponse(ServerBatchRequest request, int statusCode) {
        CosmosBatchResponse response = ModelBridgeInternal.createCosmosBatchResponse(
            200, 0, null, Collections.emptyMap(), null);
        request.getOperations().forEach(operation -> ModelBridgeInternal.addCosmosBatchResultInResponse(
            response, Collections.singletonList(ModelBridgeInternal.createCosmosBatchResult(
                null, 0, null, statusCode, Duration.ZERO, 0, operation))));
        return response;
    }

    private void assertInvalidId(org.assertj.core.api.ThrowableAssert.ThrowingCallable operation) {
        assertThatThrownBy(operation).isInstanceOfSatisfying(CosmosException.class, this::assertCosmosInvalidId);
    }

    private void assertCosmosInvalidId(CosmosException exception) {
        assertThat(exception).isNotNull();
        assertThat(exception.getStatusCode()).isEqualTo(400);
        assertThat(exception.getSubStatusCode()).isEqualTo(HttpConstants.SubStatusCodes.INVALID_ID_VALUE);
    }
}
