// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.cosmos;

import com.azure.cosmos.faultinjection.FaultInjectionTestBase;
import com.azure.cosmos.implementation.HttpConstants;
import com.azure.cosmos.implementation.ImplementationBridgeHelpers;
import com.azure.cosmos.implementation.OperationType;
import com.azure.cosmos.implementation.TestConfigurations;
import com.azure.cosmos.implementation.Utils;
import com.azure.cosmos.models.CosmosBulkOperationResponse;
import com.azure.cosmos.models.CosmosBulkOperations;
import com.azure.cosmos.models.CosmosContainerProperties;
import com.azure.cosmos.models.CosmosContainerRequestOptions;
import com.azure.cosmos.models.CosmosItemOperation;
import com.azure.cosmos.models.PartitionKey;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.SkipException;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Factory;
import org.testng.annotations.Test;
import reactor.core.publisher.Flux;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Fail.fail;

public class CosmosNotFoundTests extends FaultInjectionTestBase {

    private static final Logger logger = LoggerFactory.getLogger(CosmosNotFoundTests.class);

    private static final ImplementationBridgeHelpers.CosmosAsyncClientHelper.CosmosAsyncClientAccessor accessor =
        ImplementationBridgeHelpers.CosmosAsyncClientHelper.getCosmosAsyncClientAccessor();

    private CosmosAsyncClient commonAsyncClient;
    private CosmosAsyncClient houseKeepingAsyncClient;
    private CosmosAsyncContainer existingAsyncContainer;
    private CosmosAsyncDatabase testAsyncDatabase;
    private String createdItemPk;
    private TestObject objectToCreate;

    @Factory(dataProvider = "simpleClientBuildersWithoutRetryOnThrottledRequests")
    public CosmosNotFoundTests(CosmosClientBuilder clientBuilder) {
        super(clientBuilder);
    }

    @BeforeClass(groups = {"fast", "thinclient"}, timeOut = SETUP_TIMEOUT)
    public void before_CosmosNotFoundTests() {
        executeWithRetry(() -> {
            safeClose(this.commonAsyncClient);
            safeClose(this.houseKeepingAsyncClient);
            this.commonAsyncClient = getClientBuilder().buildAsyncClient();
            this.houseKeepingAsyncClient = createGatewayHouseKeepingDocumentClient(true).buildAsyncClient();

            // Get shared container and create an item in it
            CosmosAsyncContainer asyncContainer = getSharedMultiPartitionCosmosContainer(this.commonAsyncClient);
            this.existingAsyncContainer = this.commonAsyncClient.getDatabase(asyncContainer.getDatabase().getId())
                .getContainer(asyncContainer.getId());

            // Bind testAsyncDatabase to the retry-enabled housekeeping client for control-plane create/delete
            CosmosAsyncDatabase asyncDatabase = getSharedCosmosDatabase(this.houseKeepingAsyncClient);
            this.testAsyncDatabase = this.houseKeepingAsyncClient.getDatabase(asyncDatabase.getId());

            // Create a test document
            this.createdItemPk = UUID.randomUUID().toString();

            TestObject testObject = TestObject.create(this.createdItemPk);

            this.existingAsyncContainer.createItem(testObject).block();
            this.objectToCreate = testObject;
        }, 3, "CosmosNotFoundTests setup");
    }

    private void requireGatewayFactoryInstance() {
        if (CosmosBridgeInternal.getConnectionPolicy(getClientBuilder()).getConnectionMode() != ConnectionMode.GATEWAY) {
            throw new SkipException("Hardcoded Gateway V2 test runs once on the GATEWAY factory instance.");
        }
    }

    @DataProvider(name = "operationTypeProvider")
    public static Object[][] operationTypeProvider() {
        return new Object[][]{
            {OperationType.Read},
            {OperationType.Replace},
            {OperationType.Query},
            {OperationType.ReadFeed}
        };
    }

    @AfterClass(groups = {"fast", "thinclient"}, timeOut = SHUTDOWN_TIMEOUT, alwaysRun = true)
    public void afterClass() {
        safeClose(this.commonAsyncClient);
        safeClose(this.houseKeepingAsyncClient);
    }

    @Test(groups = {"fast"}, dataProvider = "operationTypeProvider", timeOut = TIMEOUT)
    public void performDocumentOperationOnNonExistentContainer(OperationType operationType) {

        CosmosAsyncClient asyncClientToUse = null;

        try {
            asyncClientToUse = getClientBuilder()
                .endpoint(TestConfigurations.HOST)
                .key(TestConfigurations.MASTER_KEY)
                .buildAsyncClient();

            // Try to read the item from a non-existent container
            String nonExistentContainerId = "NonExistentContainer_" + UUID.randomUUID();
            CosmosAsyncContainer nonExistentContainer = asyncClientToUse
                .getDatabase(existingAsyncContainer.getDatabase().getId())
                .getContainer(nonExistentContainerId);

            CosmosDiagnostics cosmosDiagnostics = this.performDocumentOperation(nonExistentContainer, operationType, this.objectToCreate, false, false, true);

            assertThat(cosmosDiagnostics).isNotNull();
            assertThat(cosmosDiagnostics.getDiagnosticsContext()).isNotNull();

            CosmosDiagnosticsContext diagnosticsContext = cosmosDiagnostics.getDiagnosticsContext();

            // Verify status code is 404 (Not Found)
            assertThat(diagnosticsContext.getStatusCode())
                .as("Status code should be 404 (Not Found)")
                .isEqualTo(HttpConstants.StatusCodes.NOTFOUND);

            // Verify sub-status code is either 0 or 1003
            assertThat(diagnosticsContext.getSubStatusCode())
                .as("Sub-status code should be 1003")
                .isIn(
                    HttpConstants.SubStatusCodes.OWNER_RESOURCE_NOT_EXISTS
                );

        } finally {
            safeClose(asyncClientToUse);
        }
    }

    @Test(groups = {"fast"}, timeOut = TIMEOUT)
    public void performBulkOnNonExistentContainer() {

        CosmosAsyncClient asyncClientToUse = null;
        try {
            asyncClientToUse = getClientBuilder()
                .endpoint(TestConfigurations.HOST)
                .key(TestConfigurations.MASTER_KEY)
                .buildAsyncClient();

            // Try to read the item from a non-existent container
            String nonExistentContainerId = "NonExistentContainer_" + UUID.randomUUID();
            CosmosAsyncContainer nonExistentContainer = asyncClientToUse
                .getDatabase(existingAsyncContainer.getDatabase().getId())
                .getContainer(nonExistentContainerId);

            List<CosmosItemOperation> cosmosItemOperations = new ArrayList<>();

            CosmosItemOperation cosmosItemOperation = CosmosBulkOperations.getReadItemOperation(
                this.objectToCreate.getId(),
                new PartitionKey(this.createdItemPk),
                TestObject.class);

            cosmosItemOperations.add(cosmosItemOperation);

            Flux<CosmosItemOperation> operationsFlux = Flux.fromIterable(cosmosItemOperations);

            nonExistentContainer.executeBulkOperations(operationsFlux).blockLast();

            fail("Bulk operation on non-existent container should have failed.");
        } catch (CosmosException ce) {

            // Verify status code is 404 (Not Found)
            assertThat(ce.getStatusCode())
                .as("Status code should be 404 (Not Found)")
                .isEqualTo(HttpConstants.StatusCodes.NOTFOUND);

            // Verify sub-status code is either 0 or 1003
            assertThat(ce.getSubStatusCode())
                .as("Sub-status code should be 1003")
                .isIn(
                    HttpConstants.SubStatusCodes.OWNER_RESOURCE_NOT_EXISTS
                );
        } finally {
            safeClose(asyncClientToUse);
        }
    }

    @Test(groups = {"thinclient"}, dataProvider = "operationTypeProvider", timeOut = TIMEOUT)
    public void performDocumentOperationOnNonExistentContainerGatewayModeV2(OperationType operationType) {
        requireGatewayFactoryInstance();
        logger.info("Running test: Read item from non-existent container in Gateway Connection Mode");

        CosmosAsyncClient v2GatewayAsyncClient = null;

        try {

            // Try to read the item from a non-existent container using Gateway mode client
            String nonExistentContainerId = "NonExistentContainer_" + UUID.randomUUID();

            // Uncomment if running locally
            // System.setProperty("COSMOS.THINCLIENT_ENABLED", "true");

            v2GatewayAsyncClient = new CosmosClientBuilder()
                .endpoint(TestConfigurations.HOST)
                .key(TestConfigurations.MASTER_KEY)
                .gatewayMode(new GatewayConnectionConfig().setHttp2ConnectionConfig(new Http2ConnectionConfig().setEnabled(true)))
                .buildAsyncClient();

            CosmosAsyncContainer nonExistentContainer = v2GatewayAsyncClient
                .getDatabase(existingAsyncContainer.getDatabase().getId())
                .getContainer(nonExistentContainerId);

            CosmosDiagnostics cosmosDiagnostics = this.performDocumentOperation(nonExistentContainer, operationType, this.objectToCreate, false, false, true);

            assertThat(cosmosDiagnostics).isNotNull();
            assertThat(cosmosDiagnostics.getDiagnosticsContext()).isNotNull();

            CosmosDiagnosticsContext diagnosticsContext = cosmosDiagnostics.getDiagnosticsContext();

            // Verify status code is 404 (Not Found)
            assertThat(diagnosticsContext.getStatusCode())
                .as("Status code should be 404 (Not Found)")
                .isEqualTo(HttpConstants.StatusCodes.NOTFOUND);

            // Verify sub-status code is 1003
            assertThat(diagnosticsContext.getSubStatusCode())
                .as("Sub-status code should be 1003")
                .isIn(
                    HttpConstants.SubStatusCodes.OWNER_RESOURCE_NOT_EXISTS
                );
        } finally {
            safeClose(v2GatewayAsyncClient);

            // Uncomment if running locally
            // System.clearProperty("COSMOS.THINCLIENT_ENABLED");
        }
    }

    @Test(groups = {"thinclient"}, timeOut = 2 * TIMEOUT, retryAnalyzer = FlakyTestRetryAnalyzer.class)
    public void performBulkOnNonExistentContainerGatewayModeV2() {
        requireGatewayFactoryInstance();
        logger.info("Running test: Read item from non-existent container in Gateway Connection Mode");

        CosmosAsyncClient v2GatewayAsyncClient = null;

        try {

            // Try to read the item from a non-existent container using Gateway mode client
            String nonExistentContainerId = "NonExistentContainer_" + UUID.randomUUID();

            // Uncomment if running locally
            // System.setProperty("COSMOS.THINCLIENT_ENABLED", "true");

            v2GatewayAsyncClient = new CosmosClientBuilder()
                .endpoint(TestConfigurations.HOST)
                .key(TestConfigurations.MASTER_KEY)
                .gatewayMode(new GatewayConnectionConfig().setHttp2ConnectionConfig(new Http2ConnectionConfig().setEnabled(true)))
                .buildAsyncClient();

            CosmosAsyncContainer nonExistentContainer = v2GatewayAsyncClient
                .getDatabase(existingAsyncContainer.getDatabase().getId())
                .getContainer(nonExistentContainerId);

            List<CosmosItemOperation> cosmosItemOperations = new ArrayList<>();

            CosmosItemOperation cosmosItemOperation = CosmosBulkOperations.getReadItemOperation(
                this.objectToCreate.getId(),
                new PartitionKey(this.createdItemPk),
                TestObject.class);

            cosmosItemOperations.add(cosmosItemOperation);

            Flux<CosmosItemOperation> operationsFlux = Flux.fromIterable(cosmosItemOperations);

            nonExistentContainer.executeBulkOperations(operationsFlux).blockLast();

            fail("Bulk operation on non-existent container should have failed.");
        } catch (CosmosException ce) {

            // Verify status code is 404 (Not Found)
            assertThat(ce.getStatusCode())
                .as("Status code should be 404 (Not Found)")
                .isEqualTo(HttpConstants.StatusCodes.NOTFOUND);

            // Verify sub-status code is either 0 or 1003
            assertThat(ce.getSubStatusCode())
                .as("Sub-status code should be 1003")
                .isIn(
                    HttpConstants.SubStatusCodes.OWNER_RESOURCE_NOT_EXISTS
                );
        } finally {
            safeClose(v2GatewayAsyncClient);

            // Uncomment if running locally
            // System.clearProperty("COSMOS.THINCLIENT_ENABLED");
        }
    }

    @Test(groups = {"fast"}, dataProvider = "operationTypeProvider", timeOut = 2 * CONTROL_PLANE_TIMEOUT)
    public void performDocumentOperationOnDeletedContainer(OperationType operationType) throws InterruptedException {

        CosmosAsyncClient clientToUse = null;
        String testContainerId = "CosmosNotFoundTestsContainer_" + UUID.randomUUID();

        try {
            // Create a dedicated container for this test using the retry-enabled housekeeping client
            CosmosContainerProperties containerProperties = new CosmosContainerProperties(testContainerId, "/mypk");
            createCollection(this.testAsyncDatabase, containerProperties, new CosmosContainerRequestOptions(), 400);

            clientToUse = getClientBuilder()
                .endpoint(TestConfigurations.HOST)
                .key(TestConfigurations.MASTER_KEY)
                .buildAsyncClient();

            CosmosAsyncContainer testContainer = clientToUse.getDatabase(this.testAsyncDatabase.getId()).getContainer(testContainerId);

            Thread.sleep(5000);

            // Delete the container using the separate retry-enabled housekeeping client
            safeDeleteCollection(this.testAsyncDatabase.getContainer(testContainerId));

            Thread.sleep(15_000);

            // Try to read the item from the deleted container using the original client

            CosmosDiagnostics cosmosDiagnostics = this.performDocumentOperation(testContainer, operationType, this.objectToCreate, false, false, true);

            assertThat(cosmosDiagnostics).isNotNull();
            assertThat(cosmosDiagnostics.getDiagnosticsContext()).isNotNull();

            CosmosDiagnosticsContext diagnosticsContext = cosmosDiagnostics.getDiagnosticsContext();

            // Verify status code is 404 (Not Found)
            assertThat(diagnosticsContext.getStatusCode())
                .as("Status code should be 404 (Not Found)")
                .isEqualTo(HttpConstants.StatusCodes.NOTFOUND);

            assertThat(diagnosticsContext.getSubStatusCode())
                .as("Sub-status code should be 1003")
                .isIn(
                    HttpConstants.SubStatusCodes.OWNER_RESOURCE_NOT_EXISTS
                );
        } finally {
            safeDeleteCollection(this.testAsyncDatabase.getContainer(testContainerId));
            safeClose(clientToUse);
        }
    }

    @Test(groups = {"fast"}, timeOut = 2 * CONTROL_PLANE_TIMEOUT, retryAnalyzer = FlakyTestRetryAnalyzer.class)
    public void performBulkOnDeletedContainer() throws InterruptedException {
        CosmosAsyncClient clientToUse = null;
        String testContainerId = "CosmosNotFoundTestsContainer_" + UUID.randomUUID();

        try {
            // Create a dedicated container for this test using the retry-enabled housekeeping client
            CosmosContainerProperties containerProperties = new CosmosContainerProperties(testContainerId, "/mypk");
            createCollection(this.testAsyncDatabase, containerProperties, new CosmosContainerRequestOptions(), 400);

            clientToUse = getClientBuilder()
                .endpoint(TestConfigurations.HOST)
                .key(TestConfigurations.MASTER_KEY)
                .buildAsyncClient();

            CosmosAsyncContainer containerToUse = clientToUse.getDatabase(this.testAsyncDatabase.getId()).getContainer(testContainerId);

            Thread.sleep(5000);

            // Create an item in the container
            TestObject testObject = TestObject.create(this.createdItemPk);
            containerToUse.createItem(testObject).block();

            // Delete the container using the separate retry-enabled housekeeping client
            safeDeleteCollection(this.testAsyncDatabase.getContainer(testContainerId));

            // Increase wait time for container deletion to propagate to all caches
            Thread.sleep(15000);

            // Try to read the item from the deleted container using the original client
            List<CosmosItemOperation> cosmosItemOperations = new ArrayList<>();

            CosmosItemOperation cosmosItemOperation = CosmosBulkOperations.getReadItemOperation(
                this.objectToCreate.getId(),
                new PartitionKey(this.createdItemPk),
                TestObject.class);

            cosmosItemOperations.add(cosmosItemOperation);

            Flux<CosmosItemOperation> operationsFlux = Flux.fromIterable(cosmosItemOperations);

            CosmosBulkOperationResponse<Object> response = containerToUse.executeBulkOperations(operationsFlux).blockLast();

            assertThat(response).isNotNull();
            assertThat(response.getException()).isNotNull();

            Exception e = response.getException();

            assertThat(e).isInstanceOf(CosmosException.class);

            CosmosException ce = Utils.as(e, CosmosException.class);

            if (ConnectionMode.DIRECT.name().equals(accessor.getConnectionMode(clientToUse))) {
                assertThat(ce.getSubStatusCode())
                    .as("Sub-status code should be 1003")
                    .isIn(HttpConstants.SubStatusCodes.OWNER_RESOURCE_NOT_EXISTS);
            }

            if (ConnectionMode.GATEWAY.name().equals(accessor.getConnectionMode(clientToUse))) {
                assertThat(ce.getSubStatusCode())
                    .as("Sub-status code should be 0")
                    .isIn(HttpConstants.SubStatusCodes.UNKNOWN);
            }
        } catch (CosmosException ce) {

            assertThat(ce.getStatusCode()).isEqualTo(HttpConstants.StatusCodes.NOTFOUND);

            if (ConnectionMode.DIRECT.name().equals(accessor.getConnectionMode(clientToUse))) {
                assertThat(ce.getSubStatusCode())
                .as("Sub-status code should be 1003")
                .isIn(HttpConstants.SubStatusCodes.OWNER_RESOURCE_NOT_EXISTS);
            }

            if (ConnectionMode.GATEWAY.name().equals(accessor.getConnectionMode(clientToUse))) {
                assertThat(ce.getSubStatusCode())
                .as("Sub-status code should be 0")
                .isIn(HttpConstants.SubStatusCodes.UNKNOWN);
            }
        } finally {
            safeDeleteCollection(this.testAsyncDatabase.getContainer(testContainerId));
            safeClose(clientToUse);
        }
    }

    @Test(groups = {"thinclient"}, dataProvider = "operationTypeProvider",
        timeOut = 2 * CONTROL_PLANE_TIMEOUT, retryAnalyzer = FlakyTestRetryAnalyzer.class)
    public void performDocumentOperationOnDeletedContainerWithGatewayV2(OperationType operationType) throws InterruptedException {
        requireGatewayFactoryInstance();
        logger.info("Running test: Read item from deleted container - Gateway V2 Connection Mode");

        CosmosAsyncClient gatewayV2AsyncClientToUse = null;
        String testContainerId = "CosmosNotFoundTestsContainer_" + UUID.randomUUID();

        try {
            // Create a dedicated container for this test using the retry-enabled housekeeping client
            CosmosContainerProperties containerProperties = new CosmosContainerProperties(testContainerId, "/mypk");
            createCollection(this.testAsyncDatabase, containerProperties, new CosmosContainerRequestOptions(), 400);

            // Uncomment if running locally
            // System.setProperty("COSMOS.THINCLIENT_ENABLED", "true");
            Http2ConnectionConfig http2ConnectionConfig = new Http2ConnectionConfig().setEnabled(true);
            GatewayConnectionConfig gatewayConnectionConfig = new GatewayConnectionConfig();
            gatewayConnectionConfig.setHttp2ConnectionConfig(http2ConnectionConfig);

            gatewayV2AsyncClientToUse = new CosmosClientBuilder()
                .endpoint(TestConfigurations.HOST)
                .key(TestConfigurations.MASTER_KEY)
                .gatewayMode(gatewayConnectionConfig)
                .buildAsyncClient();

            CosmosAsyncContainer testContainer = gatewayV2AsyncClientToUse.getDatabase(this.testAsyncDatabase.getId()).getContainer(testContainerId);

            Thread.sleep(5000);

            // Create an item in the container
            TestObject testObject = TestObject.create(this.createdItemPk);
            testContainer.createItem(testObject).block();

            // Delete the container using the separate retry-enabled housekeeping client
            safeDeleteCollection(this.testAsyncDatabase.getContainer(testContainerId));

            Thread.sleep(5000);

            // Try to read the item from the deleted container using the original client
            CosmosDiagnostics cosmosDiagnostics = this.performDocumentOperation(testContainer, operationType, this.objectToCreate, false, false, true);

            assertThat(cosmosDiagnostics).isNotNull();
            assertThat(cosmosDiagnostics.getDiagnosticsContext()).isNotNull();

            CosmosDiagnosticsContext diagnosticsContext = cosmosDiagnostics.getDiagnosticsContext();

            // Verify status code is 404 (Not Found)
            assertThat(diagnosticsContext.getStatusCode())
                .as("Status code should be 404 (Not Found)")
                .isEqualTo(HttpConstants.StatusCodes.NOTFOUND);

            // Verify sub-status code is either 0 or 1003
            assertThat(diagnosticsContext.getSubStatusCode())
                .as("Sub-status code should be 0 or 1003")
                .isIn(
                    HttpConstants.SubStatusCodes.OWNER_RESOURCE_NOT_EXISTS
                );

            if (!OperationType.Query.equals(operationType)) {
                assertThinClientEndpointUsed(cosmosDiagnostics);
            }
        } finally {
            safeDeleteCollection(this.testAsyncDatabase.getContainer(testContainerId));
            safeClose(gatewayV2AsyncClientToUse);

            // Uncomment if running locally
            // System.clearProperty("COSMOS.THINCLIENT_ENABLED");
        }
    }

    @Test(groups = {"thinclient"}, timeOut = 2 * CONTROL_PLANE_TIMEOUT)
    public void performBulkOnDeletedContainerWithGatewayV2() throws InterruptedException {
        requireGatewayFactoryInstance();
        logger.info("Running test: Read item from deleted container - Gateway V2 Connection Mode");

        CosmosAsyncClient gatewayV2AsyncClientToUse = null;
        String testContainerId = "CosmosNotFoundTestsContainer_" + UUID.randomUUID();

        try {
            // Create a dedicated container for this test using the retry-enabled housekeeping client
            CosmosContainerProperties containerProperties = new CosmosContainerProperties(testContainerId, "/mypk");
            createCollection(this.testAsyncDatabase, containerProperties, new CosmosContainerRequestOptions(), 400);

            // Uncomment if running locally
            // System.setProperty("COSMOS.THINCLIENT_ENABLED", "true");
            Http2ConnectionConfig http2ConnectionConfig = new Http2ConnectionConfig().setEnabled(true);
            GatewayConnectionConfig gatewayConnectionConfig = new GatewayConnectionConfig();
            gatewayConnectionConfig.setHttp2ConnectionConfig(http2ConnectionConfig);

            gatewayV2AsyncClientToUse = new CosmosClientBuilder()
                .endpoint(TestConfigurations.HOST)
                .key(TestConfigurations.MASTER_KEY)
                .gatewayMode(gatewayConnectionConfig)
                .buildAsyncClient();

            CosmosAsyncContainer containerToUse = gatewayV2AsyncClientToUse.getDatabase(this.testAsyncDatabase.getId()).getContainer(testContainerId);

            Thread.sleep(5000);

            // Create an item in the container
            TestObject testObject = TestObject.create(this.createdItemPk);
            containerToUse.createItem(testObject).block();

            // Delete the container using the separate retry-enabled housekeeping client
            safeDeleteCollection(this.testAsyncDatabase.getContainer(testContainerId));

            Thread.sleep(5000);

            // Try to read the item from the deleted container using the original client

            List<CosmosItemOperation> cosmosItemOperations = new ArrayList<>();

            CosmosItemOperation cosmosItemOperation = CosmosBulkOperations.getReadItemOperation(
                this.objectToCreate.getId(),
                new PartitionKey(this.createdItemPk),
                TestObject.class);

            cosmosItemOperations.add(cosmosItemOperation);

            Flux<CosmosItemOperation> operationsFlux = Flux.fromIterable(cosmosItemOperations);

            CosmosBulkOperationResponse<Object> response = containerToUse.executeBulkOperations(operationsFlux).blockLast();

            assertThat(response).isNotNull();
            assertThat(response.getException()).isNotNull();

            Exception ce = response.getException();

            assertThat(ce).isInstanceOf(CosmosException.class);

            CosmosException cosmosException = Utils.as(ce, CosmosException.class);

            assertThat(cosmosException.getStatusCode()).isEqualTo(HttpConstants.StatusCodes.NOTFOUND);
            assertThat(cosmosException.getSubStatusCode()).isEqualTo(HttpConstants.SubStatusCodes.OWNER_RESOURCE_NOT_EXISTS);
        } catch (CosmosException ce) {
            assertThat(ce.getSubStatusCode())
                .as("Sub-status code should be 1003")
                .isIn(
                    HttpConstants.SubStatusCodes.OWNER_RESOURCE_NOT_EXISTS
                );

            assertThinClientEndpointUsed(ce.getDiagnostics());
        } finally {
            safeDeleteCollection(this.testAsyncDatabase.getContainer(testContainerId));
            safeClose(gatewayV2AsyncClientToUse);

            // Uncomment if running locally
            // System.clearProperty("COSMOS.THINCLIENT_ENABLED");
        }
    }
}
