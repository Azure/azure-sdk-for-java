/*
 * Copyright (c) Microsoft Corporation. All rights reserved.
 * Licensed under the MIT License.
 *
 */

package com.azure.cosmos;

import com.azure.cosmos.implementation.Configs;
import com.azure.cosmos.implementation.HttpConstants;
import com.azure.cosmos.implementation.OperationType;
import com.azure.cosmos.implementation.RxDocumentServiceRequest;
import com.azure.cosmos.implementation.Utils;
import com.azure.cosmos.implementation.directconnectivity.ReflectionUtils;
import com.azure.cosmos.implementation.directconnectivity.TransportClient;
import com.azure.cosmos.implementation.directconnectivity.Uri;
import com.azure.cosmos.models.CosmosBatch;
import com.azure.cosmos.models.CosmosBatchResponse;
import com.azure.cosmos.models.CosmosBulkOperationResponse;
import com.azure.cosmos.models.CosmosBulkOperations;
import com.azure.cosmos.models.CosmosContainerProperties;
import com.azure.cosmos.models.CosmosItemOperation;
import com.azure.cosmos.models.CosmosItemRequestOptions;
import com.azure.cosmos.models.CosmosItemResponse;
import com.azure.cosmos.models.CosmosQueryRequestOptions;
import com.azure.cosmos.models.CosmosTriggerProperties;
import com.azure.cosmos.models.CosmosTriggerResponse;
import com.azure.cosmos.models.FeedResponse;
import com.azure.cosmos.models.PartitionKey;
import com.azure.cosmos.models.TriggerOperation;
import com.azure.cosmos.models.TriggerType;
import com.azure.cosmos.rx.TestSuiteBase;
import com.fasterxml.jackson.core.JsonParseException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.json.JsonReadFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.assertj.core.api.Fail;
import org.testng.SkipException;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Factory;
import org.testng.annotations.Test;
import reactor.core.Exceptions;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Signal;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.fail;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.spy;

public class CosmosItemIdEncodingTest extends TestSuiteBase {
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper().configure(
        JsonReadFeature.ALLOW_UNESCAPED_CONTROL_CHARS.mappedFeature(),
        true
    );

    private CosmosClient client;
    private CosmosContainer container;
    private CosmosAsyncContainer asyncContainer;
    private TransportClient originalTransportClient;
    private final List<String> batchRequestBodies = new CopyOnWriteArrayList<>();

    @Factory(dataProvider = "clientBuildersWithDirectSessionIncludeComputeGateway")
    public CosmosItemIdEncodingTest(CosmosClientBuilder clientBuilder) {
        super(clientBuilder.contentResponseOnWriteEnabled(true));
    }

    @BeforeClass(groups = { "emulator" }, timeOut = SETUP_TIMEOUT)
    public void before_CosmosItemTest() {
        assertThat(this.client).isNull();
        CosmosContainerProperties containerProperties = getCollectionDefinitionWithRangeRangeIndex();
        logger.info("Creating separate container {} for ItemIdEncoding tests to prevent leaving " +
            "any left-overs with weird encoded ids in the shared container.", containerProperties.getId());
        try {
            this.client = getClientBuilder().buildClient();
            getSharedCosmosDatabase(this.client.asyncClient()).createContainer(containerProperties).block();
            this.asyncContainer = getSharedCosmosDatabase(this.client.asyncClient())
                .getContainer(containerProperties.getId());
            this.container = client
                .getDatabase(asyncContainer.getDatabase().getId())
                .getContainer(asyncContainer.getId());
        } catch (Exception error) {
            String message = String.format(
                "Failed creating separate container %s for ItemIdEncoding tests to prevent leaving " +
                    "any left-overs with weird encoded ids in the shared container.",
                containerProperties.getId());

            logger.error(message, error);

            fail(message);
        }

        logger.info("Finished creating separate container {} for ItemIdEncoding tests to prevent leaving " +
            "any left-overs with weird encoded ids in the shared container.", containerProperties.getId());

        if (client.asyncClient().getConnectionPolicy().getConnectionMode() == ConnectionMode.DIRECT) {
            originalTransportClient = ReflectionUtils.getTransportClient(client);
            TransportClient capturingTransportClient = spy(originalTransportClient);
            doAnswer(invocation -> {
                RxDocumentServiceRequest request = invocation.getArgument(1);
                if (request.getOperationType() == OperationType.Batch) {
                    batchRequestBodies.add(new String(request.getContentAsByteArray(), StandardCharsets.UTF_8));
                }
                return originalTransportClient.invokeResourceOperationAsync(invocation.getArgument(0), request);
            }).when(capturingTransportClient).invokeResourceOperationAsync(any(Uri.class), any(RxDocumentServiceRequest.class));
            ReflectionUtils.setTransportClient(client, capturingTransportClient);
        }
    }

    @AfterClass(groups = { "emulator" }, timeOut = SHUTDOWN_TIMEOUT, alwaysRun = true)
    public void afterClass() {
        assertThat(this.client).isNotNull();
        if (originalTransportClient != null) {
            ReflectionUtils.setTransportClient(client, originalTransportClient);
        }
        if (this.container != null) {
            container.delete();
        }
        this.client.close();
    }

    @Test(groups = { "emulator" }, timeOut = TIMEOUT)
    public void bulkWritesRejectInvalidIdsWithoutDiscardingValidItems() {
        String previousSetting = System.getProperty(Configs.PREVENT_INVALID_ID_CHARS);
        try {
            System.setProperty(Configs.PREVENT_INVALID_ID_CHARS, "false");
            for (boolean upsert : new boolean[] { false, true }) {
                String partitionId = UUID.randomUUID().toString();
                PartitionKey partitionKey = new PartitionKey(partitionId);
                String invalidId = partitionId + "/invalid";
                CosmosItemOperation invalid = bulkWrite(upsert, invalidId, partitionId);
                CosmosItemOperation valid = bulkWrite(upsert, partitionId, partitionId);
                batchRequestBodies.clear();

                List<CosmosBulkOperationResponse<String>> responses = asyncContainer
                    .<String>executeBulkOperations(Flux.just(invalid, valid))
                    .collectList().block(Duration.ofSeconds(30));

                assertThat(responses).hasSize(2);
                for (CosmosBulkOperationResponse<String> response : responses) {
                    assertThat(response.getBatchContext()).isEqualTo(response.getOperation().getContext());
                    if (response.getOperation() == invalid) {
                        assertThat(response.getException()).isInstanceOfSatisfying(
                            CosmosException.class, this::assertLocalInvalidId);
                    } else {
                        assertThat(response.getOperation()).isSameAs(valid);
                        assertThat(response.getException()).isNull();
                        assertThat(response.getResponse().isSuccessStatusCode()).isTrue();
                    }
                }
                assertThat(container.readItem(partitionId, partitionKey, ObjectNode.class)
                    .getItem().get("id").asText()).isEqualTo(partitionId);
                if (originalTransportClient != null) {
                    assertThat(batchRequestBodies).isNotEmpty().allSatisfy(body ->
                        assertThat(body).doesNotContain(invalidId));
                }
            }
        } finally {
            restoreIdValidationSetting(previousSetting);
        }
    }

    @Test(groups = { "emulator" }, timeOut = TIMEOUT)
    public void transactionalWritesRejectInvalidIdsBeforeDispatchingAnyItems() {
        String previousSetting = System.getProperty(Configs.PREVENT_INVALID_ID_CHARS);
        try {
            System.setProperty(Configs.PREVENT_INVALID_ID_CHARS, "false");
            for (boolean upsert : new boolean[] { false, true }) {
                String partitionId = UUID.randomUUID().toString();
                PartitionKey partitionKey = new PartitionKey(partitionId);
                batchRequestBodies.clear();
                CosmosBatch control = CosmosBatch.createCosmosBatch(partitionKey);
                control.createItemOperation(getDocumentDefinition(partitionId + "-control").put("mypk", partitionId));
                assertThat(asyncContainer.executeCosmosBatch(control).block(Duration.ofSeconds(30))
                    .isSuccessStatusCode()).isTrue();
                if (originalTransportClient != null) {
                    assertThat(batchRequestBodies).isNotEmpty();
                }
                batchRequestBodies.clear();

                CosmosBatch batch = CosmosBatch.createCosmosBatch(partitionKey);
                for (String id : new String[] { partitionId, partitionId + "/invalid", partitionId + "-last" }) {
                    ObjectNode item = getDocumentDefinition(id).put("mypk", partitionId);
                    if (upsert) {
                        batch.upsertItemOperation(item);
                    } else {
                        batch.createItemOperation(item);
                    }
                }
                assertThatThrownBy(() -> asyncContainer.executeCosmosBatch(batch).block(Duration.ofSeconds(30)))
                    .isInstanceOfSatisfying(CosmosException.class, this::assertLocalInvalidId);
                if (originalTransportClient != null) {
                    assertThat(batchRequestBodies).isEmpty();
                }
                for (String id : new String[] { partitionId, partitionId + "-last" }) {
                    assertThatThrownBy(() -> container.readItem(id, partitionKey, ObjectNode.class))
                        .isInstanceOfSatisfying(CosmosException.class, error ->
                            assertThat(error.getStatusCode()).isEqualTo(HttpConstants.StatusCodes.NOTFOUND));
                }
            }
        } finally {
            restoreIdValidationSetting(previousSetting);
        }
    }

    @Test(groups = { "emulator" }, timeOut = TIMEOUT)
    public void disabledIdValidationAllowsBulkAndBatchDispatch() {
        if (originalTransportClient == null) {
            throw new SkipException("Write dispatch observation requires Direct transport.");
        }
        String previousSetting = System.getProperty(Configs.PREVENT_INVALID_ID_CHARS);
        try {
            System.setProperty(Configs.PREVENT_INVALID_ID_CHARS, "true");
            for (boolean upsert : new boolean[] { false, true }) {
                String partitionId = UUID.randomUUID().toString();
                String invalidId = partitionId + "/invalid";
                batchRequestBodies.clear();
                List<CosmosBulkOperationResponse<String>> responses = asyncContainer
                    .<String>executeBulkOperations(Flux.just(bulkWrite(upsert, invalidId, partitionId)))
                    .collectList().block(Duration.ofSeconds(30));
                assertThat(responses).hasSize(1);
                assertThat(batchRequestBodies).anySatisfy(body -> assertThat(body).contains(invalidId));
                batchRequestBodies.clear();

                CosmosBatch batch = CosmosBatch.createCosmosBatch(new PartitionKey(partitionId));
                ObjectNode item = getDocumentDefinition(invalidId).put("mypk", partitionId);
                if (upsert) {
                    batch.upsertItemOperation(item);
                } else {
                    batch.createItemOperation(item);
                }
                // Disabling local validation permits dispatch, not necessarily service acceptance.
                Signal<CosmosBatchResponse> outcome = asyncContainer.executeCosmosBatch(batch)
                    .materialize().block(Duration.ofSeconds(30));
                assertThat(outcome).isNotNull();
                if (outcome.isOnError()) {
                    assertThat(outcome.getThrowable()).isInstanceOf(CosmosException.class);
                }
                assertThat(batchRequestBodies).anySatisfy(body -> assertThat(body).contains(invalidId));
            }
        } finally {
            restoreIdValidationSetting(previousSetting);
        }
    }

    private CosmosItemOperation bulkWrite(boolean upsert, String id, String partitionId) {
        ObjectNode item = getDocumentDefinition(id).put("mypk", partitionId);
        return upsert
            ? CosmosBulkOperations.getUpsertItemOperation(item, new PartitionKey(partitionId), id)
            : CosmosBulkOperations.getCreateItemOperation(item, new PartitionKey(partitionId), id);
    }

    private void assertLocalInvalidId(CosmosException error) {
        assertThat(error.getStatusCode()).isEqualTo(HttpConstants.StatusCodes.BADREQUEST);
        assertThat(error.getSubStatusCode()).isEqualTo(HttpConstants.SubStatusCodes.INVALID_ID_VALUE);
    }

    private void restoreIdValidationSetting(String previousSetting) {
        if (previousSetting == null) {
            System.clearProperty(Configs.PREVENT_INVALID_ID_CHARS);
        } else {
            System.setProperty(Configs.PREVENT_INVALID_ID_CHARS, previousSetting);
        }
    }

    @Test(groups = { "emulator" }, timeOut = TIMEOUT)
    public void plainVanillaId() {
        TestScenario scenario = new TestScenario(
            "PlainVanillaId",
            "Test" + UUID.randomUUID(),
            new TestScenarioExpectations(
                ConnectionMode.GATEWAY.toString(),
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.NO_CONTENT,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.NO_CONTENT),
            new TestScenarioExpectations(
                "COMPUTE_GATEWAY",
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.NO_CONTENT,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.NO_CONTENT),
            new TestScenarioExpectations(
                ConnectionMode.DIRECT.toString(),
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.NO_CONTENT,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.NO_CONTENT));

        this.executeTestCase(scenario);
    }

    @Test(groups = { "emulator" }, timeOut = TIMEOUT)
    public void containerIdWithUnicodeCharacter() {
        TestScenario scenario = new TestScenario(
            "ContainerIdWithUnicode鱀",
            "Test" + UUID.randomUUID(),
            new TestScenarioExpectations(
                ConnectionMode.GATEWAY.toString(),
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.NO_CONTENT,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.NO_CONTENT),
            new TestScenarioExpectations(
                "COMPUTE_GATEWAY",
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.NO_CONTENT,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.NO_CONTENT),
            new TestScenarioExpectations(
                ConnectionMode.DIRECT.toString(),
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.NO_CONTENT,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.NO_CONTENT));

        this.executeTestCase(scenario);
    }

    @Test(groups = { "emulator" }, timeOut = TIMEOUT)
    public void idWithWhitespaces() {
        TestScenario scenario = new TestScenario(
            "IdWithWhitespaces",
            "This is a test" + UUID.randomUUID(),
            new TestScenarioExpectations(
                ConnectionMode.GATEWAY.toString(),
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.NO_CONTENT,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.NO_CONTENT),
            new TestScenarioExpectations(
                "COMPUTE_GATEWAY",
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.NO_CONTENT,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.NO_CONTENT),
            new TestScenarioExpectations(
                ConnectionMode.DIRECT.toString(),
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.NO_CONTENT,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.NO_CONTENT));

        this.executeTestCase(scenario);
    }

    @Test(groups = { "emulator" }, timeOut = TIMEOUT)
    public void idStartingWithWhitespace() {
        TestScenario scenario = new TestScenario(
            "IdStartingWithWhitespace",
            " Test" + UUID.randomUUID(),
            new TestScenarioExpectations(
                ConnectionMode.GATEWAY.toString(),
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.NO_CONTENT,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.NO_CONTENT),
            new TestScenarioExpectations(
                "COMPUTE_GATEWAY",
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.NO_CONTENT,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.NO_CONTENT),
            new TestScenarioExpectations(
                ConnectionMode.DIRECT.toString(),
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.NO_CONTENT,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.NO_CONTENT));

        this.executeTestCase(scenario);
    }

    @Test(groups = { "emulator" }, timeOut = TIMEOUT)
    public void idStartingWithWhitespaces() {
        TestScenario scenario = new TestScenario(
            "IdStartingWithWhitespaces",
            "  Test" + UUID.randomUUID(),
            new TestScenarioExpectations(
                ConnectionMode.GATEWAY.toString(),
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.NO_CONTENT,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.NO_CONTENT),
            new TestScenarioExpectations(
                "COMPUTE_GATEWAY",
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.NO_CONTENT,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.NO_CONTENT),
            new TestScenarioExpectations(
                ConnectionMode.DIRECT.toString(),
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.NO_CONTENT,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.NO_CONTENT));

        this.executeTestCase(scenario);
    }

    @Test(groups = { "emulator" }, timeOut = TIMEOUT)
    public void idEndingWithWhitespace() {
        TestScenario scenario = new TestScenario(
            "IdEndingWithWhitespace",
             UUID.randomUUID() + "Test ",
            new TestScenarioExpectations(
                ConnectionMode.GATEWAY.toString(),
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.UNAUTHORIZED,
                HttpConstants.StatusCodes.UNAUTHORIZED,
                HttpConstants.StatusCodes.UNAUTHORIZED,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.NO_CONTENT),
            new TestScenarioExpectations(
                "COMPUTE_GATEWAY",
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.NO_CONTENT,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.NO_CONTENT),
            new TestScenarioExpectations(
                ConnectionMode.DIRECT.toString(),
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.NO_CONTENT,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.NO_CONTENT));

        this.executeTestCase(scenario);
    }

    @Test(groups = { "emulator" }, timeOut = TIMEOUT)
    public void idEndingWithWhitespaces() {
        TestScenario scenario = new TestScenario(
            "IdEndingWithWhitespaces",
             UUID.randomUUID() + "Test   ",
            new TestScenarioExpectations(
                ConnectionMode.GATEWAY.toString(),
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.UNAUTHORIZED,
                HttpConstants.StatusCodes.UNAUTHORIZED,
                HttpConstants.StatusCodes.UNAUTHORIZED,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.NO_CONTENT),
            new TestScenarioExpectations(
                "COMPUTE_GATEWAY",
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.NO_CONTENT,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.NO_CONTENT),
            new TestScenarioExpectations(
                ConnectionMode.DIRECT.toString(),
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.NO_CONTENT,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.NO_CONTENT));

        this.executeTestCase(scenario);
    }

    @Test(groups = { "emulator" }, timeOut = TIMEOUT)
    public void idWithUnicodeCharacters() {
        TestScenario scenario = new TestScenario(
            "IdWithUnicodeCharacters",
            "WithUnicode鱀" + UUID.randomUUID(),
            new TestScenarioExpectations(
                ConnectionMode.GATEWAY.toString(),
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.NO_CONTENT,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.NO_CONTENT),
            new TestScenarioExpectations(
                "COMPUTE_GATEWAY",
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.NO_CONTENT,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.NO_CONTENT),
            new TestScenarioExpectations(
                ConnectionMode.DIRECT.toString(),
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.NO_CONTENT,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.NO_CONTENT));

        this.executeTestCase(scenario);
    }

    @Test(groups = { "emulator" }, timeOut = TIMEOUT)
    public void idWithAllowedSpecialCharacters() {
        TestScenario scenario = new TestScenario(
            "IdWithAllowedSpecialCharacters",
            "WithAllowedSpecial,=.:~+-@()^${}[]!_Chars" + UUID.randomUUID(),
            new TestScenarioExpectations(
                ConnectionMode.GATEWAY.toString(),
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.NO_CONTENT,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.NO_CONTENT),
            new TestScenarioExpectations(
                "COMPUTE_GATEWAY",
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.NO_CONTENT,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.NO_CONTENT),
            new TestScenarioExpectations(
                ConnectionMode.DIRECT.toString(),
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.NO_CONTENT,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.NO_CONTENT));

        this.executeTestCase(scenario);
    }

    @Test(groups = { "emulator" }, timeOut = TIMEOUT)
    public void idWithBase64EncodedIdCharacters() {
        String base64EncodedId = "BQE1D3PdG4N4bzU9TKaCIM3qc0TVcZ2/Y3jnsRfwdHC1ombkX3F1dot/SG0/UTq9AbgdX3kOWoP6qL6lJqWeKgV3zwWWPZO/t5X0ehJzv9LGkWld07LID2rhWhGT6huBM6Q=";
        String safeBase64EncodedId = base64EncodedId.replace("/", "-");

        TestScenario scenario = new TestScenario(
            "IdWithBase64EncodedIdCharacters",
            safeBase64EncodedId + UUID.randomUUID(),
            new TestScenarioExpectations(
                ConnectionMode.GATEWAY.toString(),
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.NO_CONTENT,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.NO_CONTENT),
            new TestScenarioExpectations(
                "COMPUTE_GATEWAY",
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.NO_CONTENT,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.NO_CONTENT),
            new TestScenarioExpectations(
                ConnectionMode.DIRECT.toString(),
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.NO_CONTENT,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.NO_CONTENT));

        this.executeTestCase(scenario);
    }

    @Test(groups = { "emulator" }, timeOut = TIMEOUT)
    public void idEndingWithPercentEncodedWhitespace() {
        TestScenario scenario = new TestScenario(
            "IdEndingWithPercentEncodedWhitespace",
            "IdEndingWithPercentEncodedWhitespace%20" + UUID.randomUUID(),
            new TestScenarioExpectations(
                ConnectionMode.GATEWAY.toString(),
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.UNAUTHORIZED,
                HttpConstants.StatusCodes.UNAUTHORIZED,
                HttpConstants.StatusCodes.UNAUTHORIZED,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.UNAUTHORIZED),
            new TestScenarioExpectations(
                "COMPUTE_GATEWAY",
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.NO_CONTENT,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.UNAUTHORIZED),
            new TestScenarioExpectations(
                ConnectionMode.DIRECT.toString(),
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.NO_CONTENT,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.UNAUTHORIZED));

        this.executeTestCase(scenario);
    }

    @Test(groups = { "emulator" }, timeOut = TIMEOUT)
    public void idWithPercentEncodedSpecialChar() {
        TestScenario scenario = new TestScenario(
            "IdWithPercentEncodedSpecialChar",
            "WithPercentEncodedSpecialChar%E9%B1%80" + UUID.randomUUID(),
            new TestScenarioExpectations(
                ConnectionMode.GATEWAY.toString(),
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.UNAUTHORIZED,
                HttpConstants.StatusCodes.UNAUTHORIZED,
                HttpConstants.StatusCodes.UNAUTHORIZED,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.UNAUTHORIZED),
            new TestScenarioExpectations(
                "COMPUTE_GATEWAY",
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.NO_CONTENT,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.UNAUTHORIZED),
            new TestScenarioExpectations(
                ConnectionMode.DIRECT.toString(),
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.NO_CONTENT,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.UNAUTHORIZED));

        this.executeTestCase(scenario);
    }

    @Test(groups = { "emulator" }, timeOut = TIMEOUT)
    public void idWithDisallowedCharQuestionMark() {
        TestScenario scenario = new TestScenario(
            "IdWithDisallowedCharQuestionMark",
            "Disallowed?Chars" + UUID.randomUUID(),
            new TestScenarioExpectations(
                ConnectionMode.GATEWAY.toString(),
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.NO_CONTENT,
                HttpConstants.StatusCodes.OK,
                -1,
                HttpConstants.StatusCodes.NOTFOUND),
            new TestScenarioExpectations(
                "COMPUTE_GATEWAY",
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.NO_CONTENT,
                HttpConstants.StatusCodes.OK,
                -1,
                HttpConstants.StatusCodes.NOTFOUND),
            new TestScenarioExpectations(
                ConnectionMode.DIRECT.toString(),
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.NO_CONTENT,
                HttpConstants.StatusCodes.OK,
                -1,
                HttpConstants.StatusCodes.NOTFOUND));

        this.executeTestCase(scenario);
    }

    @Test(groups = { "emulator" }, timeOut = TIMEOUT)
    public void idWithDisallowedCharForwardSlash() {
        TestScenario scenario = new TestScenario(
            "IdWithDisallowedCharForwardSlash",
            "Disallowed/Chars" + UUID.randomUUID(),
            new TestScenarioExpectations(
                ConnectionMode.GATEWAY.toString(),
                HttpConstants.StatusCodes.CREATED,
                -1 , // Non-CosmosException - in this case IllegalArgumentException
                -1,
                -1,
                HttpConstants.StatusCodes.OK,
                -1,
                -1),
            new TestScenarioExpectations(
                "COMPUTE_GATEWAY",
                HttpConstants.StatusCodes.CREATED,
                -1 , // Non-CosmosException - in this case IllegalArgumentException
                -1,
                -1,
                HttpConstants.StatusCodes.OK,
                -1,
                -1),
            new TestScenarioExpectations(
                ConnectionMode.DIRECT.toString(),
                HttpConstants.StatusCodes.CREATED,
                -1 , // Non-CosmosException - in this case IllegalArgumentException
                -1,
                -1,
                HttpConstants.StatusCodes.OK,
                -1,
                -1));

        this.executeTestCase(scenario);
    }

    @Test(groups = { "emulator" }, timeOut = TIMEOUT)
    public void idWithDisallowedCharForwardSlashButIdValidationEnabled() {
        TestScenario scenario = new TestScenario(
            "IdWithDisallowedCharForwardSlashButIdValidationEnabled",
            "Disallowed/Chars" + UUID.randomUUID(),
            true,
            new TestScenarioExpectations(
                ConnectionMode.GATEWAY.toString(),
                HttpConstants.StatusCodes.BADREQUEST,
                -1 , // Non-CosmosException - in this case IllegalArgumentException
                -1,
                -1,
                HttpConstants.StatusCodes.OK,
                -1,
                -1),
            new TestScenarioExpectations(
                "COMPUTE_GATEWAY",
                HttpConstants.StatusCodes.BADREQUEST,
                -1 , // Non-CosmosException - in this case IllegalArgumentException
                -1,
                -1,
                HttpConstants.StatusCodes.OK,
                -1,
                -1),
            new TestScenarioExpectations(
                ConnectionMode.DIRECT.toString(),
                HttpConstants.StatusCodes.BADREQUEST,
                -1 , // Non-CosmosException - in this case IllegalArgumentException
                -1,
                -1,
                HttpConstants.StatusCodes.OK,
                -1,
                -1));

        this.executeTestCase(scenario);
    }

    @Test(groups = { "emulator" }, timeOut = TIMEOUT)
    public void idWithDisallowedCharBackSlash() {
        TestScenario scenario = new TestScenario(
            "IdWithDisallowedCharBackSlash",
            "Disallowed\\\\Chars" + UUID.randomUUID(),
            new TestScenarioExpectations(
                ConnectionMode.GATEWAY.toString(),
                HttpConstants.StatusCodes.BADREQUEST,
                HttpConstants.StatusCodes.BADREQUEST,
                HttpConstants.StatusCodes.BADREQUEST,
                HttpConstants.StatusCodes.BADREQUEST,
                HttpConstants.StatusCodes.OK,
                -1,
                HttpConstants.StatusCodes.UNAUTHORIZED),
            new TestScenarioExpectations(
                "COMPUTE_GATEWAY",
                HttpConstants.StatusCodes.BADREQUEST,
                HttpConstants.StatusCodes.BADREQUEST,
                HttpConstants.StatusCodes.BADREQUEST,
                HttpConstants.StatusCodes.BADREQUEST,
                HttpConstants.StatusCodes.OK,
                -1,
                HttpConstants.StatusCodes.UNAUTHORIZED),
            new TestScenarioExpectations(
                ConnectionMode.DIRECT.toString(),
                HttpConstants.StatusCodes.BADREQUEST,
                HttpConstants.StatusCodes.BADREQUEST,
                HttpConstants.StatusCodes.BADREQUEST,
                HttpConstants.StatusCodes.BADREQUEST,
                HttpConstants.StatusCodes.OK,
                -1,
                HttpConstants.StatusCodes.UNAUTHORIZED));

        this.executeTestCase(scenario);
    }

    @Test(groups = { "emulator" }, timeOut = TIMEOUT)
    public void idWithDisallowedCharPoundSign() {
        TestScenario scenario = new TestScenario(
            "IdWithDisallowedCharPoundSign",
            "Disallowed#Chars" + UUID.randomUUID(),
            new TestScenarioExpectations(
                ConnectionMode.GATEWAY.toString(),
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.UNAUTHORIZED,
                HttpConstants.StatusCodes.UNAUTHORIZED,
                HttpConstants.StatusCodes.UNAUTHORIZED,
                HttpConstants.StatusCodes.OK,
                -1,
                HttpConstants.StatusCodes.UNAUTHORIZED),
            new TestScenarioExpectations(
                "COMPUTE_GATEWAY",
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.NO_CONTENT,
                HttpConstants.StatusCodes.OK,
                -1,
                HttpConstants.StatusCodes.UNAUTHORIZED),
            new TestScenarioExpectations(
                ConnectionMode.DIRECT.toString(),
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.NO_CONTENT,
                HttpConstants.StatusCodes.OK,
                -1,
                HttpConstants.StatusCodes.UNAUTHORIZED));

        this.executeTestCase(scenario);
    }

    @Test(groups = { "emulator" }, timeOut = TIMEOUT)
    public void idWithCarriageReturn() {
        TestScenario scenario = new TestScenario(
            "IdWithCarriageReturn",
            "With\rCarriageReturn" + UUID.randomUUID(),
            new TestScenarioExpectations(
                ConnectionMode.GATEWAY.toString(),
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.BADREQUEST,
                HttpConstants.StatusCodes.BADREQUEST,
                HttpConstants.StatusCodes.BADREQUEST,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.BADREQUEST),
            new TestScenarioExpectations(
                "COMPUTE_GATEWAY",
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.NO_CONTENT,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.BADREQUEST),
            new TestScenarioExpectations(
                ConnectionMode.DIRECT.toString(),
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.NO_CONTENT,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.BADREQUEST));

        this.executeTestCase(scenario);
    }

    @Test(groups = { "emulator" }, timeOut = TIMEOUT)
    public void idWithTab() {
        TestScenario scenario = new TestScenario(
            "IdWithTab",
            "With\tTab" + UUID.randomUUID(),
            new TestScenarioExpectations(
                ConnectionMode.GATEWAY.toString(),
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.BADREQUEST,
                HttpConstants.StatusCodes.BADREQUEST,
                HttpConstants.StatusCodes.BADREQUEST,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.BADREQUEST),
            new TestScenarioExpectations(
                "COMPUTE_GATEWAY",
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.NO_CONTENT,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.BADREQUEST),
            new TestScenarioExpectations(
                ConnectionMode.DIRECT.toString(),
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.NO_CONTENT,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.BADREQUEST));

        this.executeTestCase(scenario);
    }

    @Test(groups = { "emulator" }, timeOut = TIMEOUT)
    public void idWithLineFeed() {
        TestScenario scenario = new TestScenario(
            "IdWithLineFeed",
            "With\nLineFeed" + UUID.randomUUID(),
            new TestScenarioExpectations(
                ConnectionMode.GATEWAY.toString(),
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.BADREQUEST,
                HttpConstants.StatusCodes.BADREQUEST,
                HttpConstants.StatusCodes.BADREQUEST,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.BADREQUEST),
            new TestScenarioExpectations(
                "COMPUTE_GATEWAY",
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.NO_CONTENT,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.BADREQUEST),
            new TestScenarioExpectations(
                ConnectionMode.DIRECT.toString(),
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.NO_CONTENT,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.BADREQUEST));

        this.executeTestCase(scenario);
    }

    @Test(groups = { "emulator" }, timeOut = TIMEOUT)
    public void idWithNonAsciiCharacter() {
        TestScenario scenario = new TestScenario(
            "idWithNonAsciiCharacter",
            "táá" + UUID.randomUUID(),
            new TestScenarioExpectations(
                ConnectionMode.GATEWAY.toString(),
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.NO_CONTENT,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.NO_CONTENT),
            new TestScenarioExpectations(
                "COMPUTE_GATEWAY",
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.NO_CONTENT,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.NO_CONTENT),
            new TestScenarioExpectations(
                ConnectionMode.DIRECT.toString(),
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.NO_CONTENT,
                HttpConstants.StatusCodes.OK,
                HttpConstants.StatusCodes.CREATED,
                HttpConstants.StatusCodes.NO_CONTENT));

        this.executeTestCase(scenario);
    }

    private void executeTestCase(TestScenario scenario) {
        TestScenarioExpectations expected =
            this.getConnectionPolicy().getConnectionMode() == ConnectionMode.DIRECT ?
                scenario.direct : this.getClientBuilder().getEndpoint().contains(COMPUTE_GATEWAY_EMULATOR_PORT) ?
                    scenario.computeGateway : scenario.gateway;

        logger.info("Scenario: {}, Id: \"{}\"", scenario.name, scenario.id);

        if (scenario.idValidationEnabled) {
            System.setProperty(Configs.PREVENT_INVALID_ID_CHARS, "false");
        }

        try {
            // create pre-trigger and post-trigger
            String preTriggerId = scenario.id + "pre-" + UUID.randomUUID();
            String postTriggerId = scenario.id + "post" + UUID.randomUUID();
            createTrigger(preTriggerId, TriggerType.PRE, expected.ExpectedTriggerCreateStatusCode);
            createTrigger(postTriggerId, TriggerType.POST, expected.ExpectedTriggerCreateStatusCode);

            try {
                CosmosItemRequestOptions itemRequestOptions = new CosmosItemRequestOptions();
                if (expected.ExpectedTriggerCreateStatusCode == HttpConstants.StatusCodes.OK) {
                    itemRequestOptions.setPreTriggerInclude(Arrays.asList(preTriggerId));
                    itemRequestOptions.setPostTriggerInclude(Arrays.asList(postTriggerId));
                }

                CosmosItemResponse<ObjectNode> response = this.container.createItem(
                    getDocumentDefinition(scenario.id),
                    new PartitionKey(scenario.id),
                    itemRequestOptions);

                deserializeAndValidatePayload(response, scenario.id, expected.ExpectedCreateStatusCode);
            } catch (Throwable throwable) {
                CosmosException cosmosError = Utils.as(Exceptions.unwrap(throwable), CosmosException.class);
                if (cosmosError == null) {
                    Fail.fail(
                        "Unexpected exception type " + Exceptions.unwrap(throwable).getClass().getName(),
                        throwable);
                }

                logger.error(cosmosError.toString());

                assertThat(cosmosError.getStatusCode())
                    .isEqualTo(expected.ExpectedCreateStatusCode);

                return;
            }

            try {
                CosmosItemResponse<ObjectNode> response = this.container.readItem(
                    scenario.id,
                    new PartitionKey(scenario.id),
                    ObjectNode.class);

                deserializeAndValidatePayload(response, scenario.id, expected.ExpectedReadStatusCode);
            } catch (Throwable throwable) {
                CosmosException cosmosError = Utils.as(Exceptions.unwrap(throwable), CosmosException.class);
                if (cosmosError == null) {
                    if (expected.ExpectedReadStatusCode == -1) {
                        return;
                    }

                    Fail.fail(
                        "Unexpected exception type " + Exceptions.unwrap(throwable).getClass().getName(),
                        throwable);
                }
                if (cosmosError.getStatusCode() == 0 &&
                    cosmosError.getCause() instanceof IllegalArgumentException &&
                    cosmosError.getCause().getCause() instanceof JsonParseException &&
                    (cosmosError.getCause().toString().contains("<TITLE>Bad Request</TITLE>") ||
                    cosmosError.getCause().getCause().toString().contains("<TITLE>Bad Request</TITLE>"))) {

                    logger.info("HTML BAD REQUEST", cosmosError);
                    assertThat(expected.ExpectedReadStatusCode).isEqualTo(400);
                    return;
                } else {
                    logger.info("BAD REQUEST", cosmosError);
                    assertThat(cosmosError.getStatusCode()).isEqualTo(expected.ExpectedReadStatusCode);
                }
            }

            try {
                CosmosItemResponse<ObjectNode> response = this.container.replaceItem(
                    getDocumentDefinition(scenario.id),
                    scenario.id,
                    new PartitionKey(scenario.id),
                    null);

                deserializeAndValidatePayload(response, scenario.id, expected.ExpectedReplaceStatusCode);
            } catch (Throwable throwable) {
                CosmosException cosmosError = Utils.as(Exceptions.unwrap(throwable), CosmosException.class);
                if (cosmosError == null) {
                    Fail.fail(
                        "Unexpected exception type " + Exceptions.unwrap(throwable).getClass().getName(),
                        throwable);
                }
                assertThat(cosmosError.getStatusCode()).isEqualTo(expected.ExpectedReplaceStatusCode);
            }

            validateQueryOperation(scenario.id, scenario.id, expected.ExpectedQueryStatusCode);

            try {
                CosmosItemResponse<Object> response = this.container.deleteItem(
                    scenario.id,
                    new PartitionKey(scenario.id),
                    (CosmosItemRequestOptions) null);

                assertThat(response.getStatusCode()).isEqualTo(expected.ExpectedDeleteStatusCode);
            } catch (Throwable throwable) {
                CosmosException cosmosError = Utils.as(Exceptions.unwrap(throwable), CosmosException.class);
                if (cosmosError == null) {
                    Fail.fail(
                        "Unexpected exception type " + Exceptions.unwrap(throwable).getClass().getName(),
                        throwable);
                }
                assertThat(cosmosError.getStatusCode()).isEqualTo(expected.ExpectedDeleteStatusCode);
            }

            deleteTrigger(preTriggerId, expected.ExpectedTriggerDeleteStatusCode);
            deleteTrigger(postTriggerId, expected.ExpectedTriggerDeleteStatusCode);
        } finally {
            System.clearProperty(Configs.PREVENT_INVALID_ID_CHARS);
        }
    }

    private void deleteTrigger(String triggerId, int expectedStatusCode) {
        try {
            CosmosTriggerResponse response = this.container.getScripts().getTrigger(triggerId).delete();
            assertThat(response.getStatusCode()).isEqualTo(HttpConstants.StatusCodes.NO_CONTENT);
        } catch (Throwable throwable) {
            CosmosException cosmosError = Utils.as(Exceptions.unwrap(throwable), CosmosException.class);
            if (cosmosError == null) {
                if (expectedStatusCode == -1) {
                    return;
                }

                Fail.fail(
                    "Unexpected exception type " + Exceptions.unwrap(throwable).getClass().getName(),
                    throwable);
            }
            if (cosmosError.getStatusCode() == 0 &&
                cosmosError.getCause() instanceof IllegalArgumentException &&
                cosmosError.getCause().getCause() instanceof JsonParseException &&
                (cosmosError.getCause().toString().contains("<TITLE>Bad Request</TITLE>") ||
                    cosmosError.getCause().getCause().toString().contains("<TITLE>Bad Request</TITLE>"))) {

                logger.info("HTML BAD REQUEST", cosmosError);
                assertThat(expectedStatusCode).isEqualTo(400);
            } else {
                logger.info("BAD REQUEST", cosmosError);
                assertThat(cosmosError.getStatusCode()).isEqualTo(expectedStatusCode);
            }
        }
    }

    private void createTrigger(String triggerId, TriggerType triggerType, int expectedStatusCode) {
        try {
            CosmosTriggerProperties preTrigger = new CosmosTriggerProperties(
                triggerId,
                "function() {var x = 10;}"
            );
            preTrigger.setTriggerOperation(TriggerOperation.CREATE);
            preTrigger.setTriggerType(triggerType);
            CosmosTriggerResponse triggerResponse = this.container.getScripts().createTrigger(preTrigger);
            assertThat(triggerResponse.getStatusCode()).isEqualTo(HttpConstants.StatusCodes.CREATED);

            if (expectedStatusCode == -1) {
                fail("Create trigger should have failed with IllegalArgumentException with trigger id " + triggerId);
            }
        } catch (Throwable throwable) {
            CosmosException cosmosError = Utils.as(Exceptions.unwrap(throwable), CosmosException.class);
            if (cosmosError == null) {
                if (expectedStatusCode == -1) {
                    return;
                }

                Fail.fail(
                    "Unexpected exception type " + Exceptions.unwrap(throwable).getClass().getName(),
                    throwable);
            }
            assertThat(cosmosError.getStatusCode()).isEqualTo(expectedStatusCode);
        }
    }

    private void validateQueryOperation(String id, String pkValue, int expectedStatusCode) {
        try {

            String query = "select TOP 1 * from c"; // using a query type which will force query plan to happen
            CosmosQueryRequestOptions queryRequestOptions = new CosmosQueryRequestOptions();
            queryRequestOptions.setPartitionKey(new PartitionKey(pkValue));
            Iterator<FeedResponse<ObjectNode>> results = this.container.queryItems(query, queryRequestOptions, ObjectNode.class)
                                                                       .iterableByPage().iterator();
            List<ObjectNode> items = new ArrayList<>();
            while (results.hasNext()) {
                items.addAll(results.next().getResults());
            }

            assertThat(items.size()).isEqualTo(1);
            assertThat(items.get(0).get("id").asText()).isEqualTo(id);
            assertThat(items.get(0).get("mypk").asText()).isEqualTo(id);
        } catch (Throwable throwable) {
            CosmosException cosmosError = Utils.as(Exceptions.unwrap(throwable), CosmosException.class);
            if (cosmosError == null) {
                Fail.fail(
                    "Unexpected exception type " + Exceptions.unwrap(throwable).getClass().getName(),
                    throwable);
            }

            logger.error(cosmosError.toString());

            assertThat(cosmosError.getStatusCode()).isEqualTo(expectedStatusCode);
        }
    }

    private void deserializeAndValidatePayload(
        CosmosItemResponse<ObjectNode> response,
        String expectedId,
        int expectedStatusCode) {

        assertThat(response.getStatusCode()).isEqualTo(expectedStatusCode);
        assertThat(response.getItem().get("id").asText()).isEqualTo(expectedId);
        assertThat(response.getItem().get("mypk").asText()).isEqualTo(expectedId);
    }

    private ObjectNode getDocumentDefinition(String documentId) {
        String json = String.format(
            "{ \"id\": \"%s\", \"mypk\": \"%s\" }",
            documentId,
            documentId);

        try {
            return
                OBJECT_MAPPER.readValue(json, ObjectNode.class);
        } catch (JsonProcessingException jsonError) {
            fail("No json processing error expected", jsonError);

            throw new IllegalStateException("No json processing error expected", jsonError);
        }
    }

    private static class TestScenarioExpectations {

        public TestScenarioExpectations(
            String connectionMode,
            int expectedCreateStatusCode,
            int expectedReadStatusCode,
            int expectedReplaceStatusCode,
            int expectedDeleteStatusCode,
            int expectedQueryStatusCode,
            int expectedTriggerCreateStatusCode,
            int expectedTriggerDeleteStatusCode
        ) {
            this.ConnectionMode = connectionMode;
            this.ExpectedCreateStatusCode = expectedCreateStatusCode;
            this.ExpectedReadStatusCode = expectedReadStatusCode;
            this.ExpectedReplaceStatusCode = expectedReplaceStatusCode;
            this.ExpectedDeleteStatusCode = expectedDeleteStatusCode;
            this.ExpectedQueryStatusCode = expectedQueryStatusCode;
            this.ExpectedTriggerCreateStatusCode = expectedTriggerCreateStatusCode;
            this.ExpectedTriggerDeleteStatusCode = expectedTriggerDeleteStatusCode;
        }

        public String ConnectionMode;

        public int ExpectedCreateStatusCode;

        public int ExpectedReadStatusCode;

        public int ExpectedReplaceStatusCode;

        public int ExpectedDeleteStatusCode;

        public int ExpectedQueryStatusCode;

        public int ExpectedTriggerCreateStatusCode;

        public int ExpectedTriggerDeleteStatusCode;
    }

    private static class TestScenario {

        public TestScenario(
            String name,
            String id,
            TestScenarioExpectations gateway,
            TestScenarioExpectations computeGateway,
            TestScenarioExpectations direct) {

            this(name, id, false, gateway, computeGateway, direct);
        }

        public TestScenario(
            String name,
            String id,
            boolean idValidationEnabled,
            TestScenarioExpectations gateway,
            TestScenarioExpectations computeGateway,
            TestScenarioExpectations direct) {

            this.name = name;
            this.id = id;
            this.gateway = gateway;
            this.computeGateway = computeGateway;
            this.direct = direct;
            this.idValidationEnabled = idValidationEnabled;
        }

        public String name;

        public String id;

        public boolean idValidationEnabled;

        public TestScenarioExpectations gateway;

        public TestScenarioExpectations computeGateway;

        public TestScenarioExpectations direct;
    }
}
