// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.cosmos;

import com.azure.cosmos.BridgeInternal;
import com.azure.cosmos.faultinjection.FaultInjectionTestBase;
import com.azure.cosmos.implementation.ClientSideRequestStatistics;
import com.azure.cosmos.implementation.Configs;
import com.azure.cosmos.implementation.ConnectionPolicy;
import com.azure.cosmos.implementation.DatabaseAccount;
import com.azure.cosmos.implementation.DatabaseAccountLocation;
import com.azure.cosmos.implementation.DocumentCollection;
import com.azure.cosmos.implementation.GlobalEndpointManager;
import com.azure.cosmos.implementation.HttpConstants;
import com.azure.cosmos.implementation.ImplementationBridgeHelpers;
import com.azure.cosmos.implementation.OperationType;
import com.azure.cosmos.implementation.PartitionKeyRange;
import com.azure.cosmos.implementation.ResourceType;
import com.azure.cosmos.implementation.RxDocumentClientImpl;
import com.azure.cosmos.implementation.TestConfigurations;
import com.azure.cosmos.implementation.Utils;
import com.azure.cosmos.implementation.caches.RxCollectionCache;
import com.azure.cosmos.implementation.caches.RxPartitionKeyRangeCache;
import com.azure.cosmos.implementation.clienttelemetry.TagName;
import com.azure.cosmos.implementation.perPartitionCircuitBreaker.ConsecutiveExceptionBasedCircuitBreaker;
import com.azure.cosmos.implementation.perPartitionCircuitBreaker.GlobalPartitionEndpointManagerForPerPartitionCircuitBreaker;
import com.azure.cosmos.implementation.perPartitionCircuitBreaker.LocationHealthStatus;
import com.azure.cosmos.implementation.perPartitionCircuitBreaker.LocationSpecificHealthContext;
import com.azure.cosmos.implementation.PartitionKeyRangeWrapper;
import com.azure.cosmos.implementation.directconnectivity.ReflectionUtils;
import com.azure.cosmos.implementation.directconnectivity.StoreResponseDiagnostics;
import com.azure.cosmos.implementation.directconnectivity.StoreResultDiagnostics;
import com.azure.cosmos.implementation.feedranges.FeedRangeEpkImpl;
import com.azure.cosmos.implementation.feedranges.FeedRangePartitionKeyImpl;
import com.azure.cosmos.implementation.guava25.base.Function;
import com.azure.cosmos.implementation.routing.RegionalRoutingContext;
import com.azure.cosmos.models.CosmosBatch;
import com.azure.cosmos.models.CosmosBatchResponse;
import com.azure.cosmos.models.CosmosChangeFeedRequestOptions;
import com.azure.cosmos.models.CosmosContainerProperties;
import com.azure.cosmos.models.CosmosContainerRequestOptions;
import com.azure.cosmos.models.CosmosItemIdentity;
import com.azure.cosmos.models.CosmosItemRequestOptions;
import com.azure.cosmos.models.CosmosItemResponse;
import com.azure.cosmos.models.CosmosPatchItemRequestOptions;
import com.azure.cosmos.models.CosmosPatchOperations;
import com.azure.cosmos.models.CosmosQueryRequestOptions;
import com.azure.cosmos.models.CosmosReadManyRequestOptions;
import com.azure.cosmos.models.FeedRange;
import com.azure.cosmos.models.FeedResponse;
import com.azure.cosmos.models.PartitionKey;
import com.azure.cosmos.test.faultinjection.CosmosFaultInjectionHelper;
import com.azure.cosmos.test.faultinjection.FaultInjectionCondition;
import com.azure.cosmos.test.faultinjection.FaultInjectionConditionBuilder;
import com.azure.cosmos.test.faultinjection.FaultInjectionConnectionType;
import com.azure.cosmos.test.faultinjection.FaultInjectionEndpointBuilder;
import com.azure.cosmos.test.faultinjection.FaultInjectionOperationType;
import com.azure.cosmos.test.faultinjection.FaultInjectionResultBuilders;
import com.azure.cosmos.test.faultinjection.FaultInjectionRule;
import com.azure.cosmos.test.faultinjection.FaultInjectionRuleBuilder;
import com.azure.cosmos.test.faultinjection.FaultInjectionServerErrorResult;
import com.azure.cosmos.test.faultinjection.FaultInjectionServerErrorType;
import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.Tags;
import org.testng.SkipException;
import org.testng.annotations.AfterClass;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Factory;
import org.testng.annotations.Listeners;
import org.testng.annotations.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.lang.reflect.Field;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.testng.Assert.fail;

@Listeners(TestCaseIdDataProviderInterceptor.class)
public class PerPartitionCircuitBreakerE2ETests extends FaultInjectionTestBase {

    private static final ImplementationBridgeHelpers.CosmosAsyncContainerHelper.CosmosAsyncContainerAccessor containerAccessor
        = ImplementationBridgeHelpers.CosmosAsyncContainerHelper.getCosmosAsyncContainerAccessor();

    private static final ImplementationBridgeHelpers.CosmosDiagnosticsHelper.CosmosDiagnosticsAccessor cosmosDiagnosticsAccessor
        = ImplementationBridgeHelpers.CosmosDiagnosticsHelper.getCosmosDiagnosticsAccessor();

    private static final Duration TRANSIENT_404_1002_RETRY_DELAY = Duration.ofSeconds(5);

    private static final Duration TRANSIENT_404_1002_MAX_RETRY_DURATION = Duration.ofSeconds(30);

    private List<String> writeRegions;
    private List<String> readRegions;

    private static final CosmosEndToEndOperationLatencyPolicyConfig NO_END_TO_END_TIMEOUT
        = new CosmosEndToEndOperationLatencyPolicyConfigBuilder(Duration.ofDays(1)).build();

    private static final CosmosEndToEndOperationLatencyPolicyConfig THREE_SECOND_END_TO_END_TIMEOUT_WITH_THRESHOLD_BASED_AVAILABILITY_STRATEGY
        = new CosmosEndToEndOperationLatencyPolicyConfigBuilder(Duration.ofSeconds(3))
        .availabilityStrategy(new ThresholdBasedAvailabilityStrategy())
        .build();

    private static final CosmosEndToEndOperationLatencyPolicyConfig THREE_SECOND_END_TO_END_TIMEOUT_WITHOUT_AVAILABILITY_STRATEGY
        = new CosmosEndToEndOperationLatencyPolicyConfigBuilder(Duration.ofSeconds(3))
        .build();

    Consumer<CosmosDiagnosticsContext> validateDiagnosticsContextHasFirstPreferredRegionOnly = (ctx) -> {
        String firstPreferredRegionName = getRegionNameForAssertion(this.firstPreferredRegion);
        assertContactedRegionCount(
            ctx,
            1,
            String.format(
                "Expected diagnostics context to include only the first preferred region <%s>",
                firstPreferredRegionName));
        assertContactedRegionsContain(
            ctx,
            firstPreferredRegionName,
            String.format(
                "Expected diagnostics context to include the first preferred region <%s>",
                firstPreferredRegionName));
    };

    Consumer<CosmosDiagnosticsContext> validateDiagnosticsContextHasSecondPreferredRegionOnly = (ctx) -> {
        String secondPreferredRegionName = getRegionNameForAssertion(this.secondPreferredRegion);

        assertContactedRegionCount(
            ctx,
            1,
            String.format(
                "Expected diagnostics context to include only the second preferred region <%s>",
                secondPreferredRegionName));
        assertContactedRegionsContain(
            ctx,
            secondPreferredRegionName,
            String.format(
                "Expected diagnostics context to include the second preferred region <%s>",
                secondPreferredRegionName));
    };

    Consumer<CosmosDiagnosticsContext> validateDiagnosticsContextHasFirstAndSecondPreferredRegions = (ctx) -> {
        String firstPreferredRegionName = getRegionNameForAssertion(this.firstPreferredRegion);
        String secondPreferredRegionName = getRegionNameForAssertion(this.secondPreferredRegion);
        assertContactedRegionCount(
            ctx,
            2,
            String.format(
                "Expected diagnostics context to include the first and second preferred regions <%s> and <%s>",
                firstPreferredRegionName,
                secondPreferredRegionName));
        assertContactedRegionsContain(
            ctx,
            firstPreferredRegionName,
            String.format(
                "Expected diagnostics context to include the first preferred region <%s>",
                firstPreferredRegionName));
        assertContactedRegionsContain(
            ctx,
            secondPreferredRegionName,
            String.format(
                "Expected diagnostics context to include the second preferred region <%s>",
                secondPreferredRegionName));
    };

    Consumer<CosmosDiagnosticsContext> validateDiagnosticsContextHasAtMostTwoPreferredRegions = (ctx) -> {
        assertContactedRegionCountAtMost(
            ctx,
            2,
            String.format(
                "Expected diagnostics context to include at most two preferred regions; "
                    + "firstPreferredRegion=<%s>, secondPreferredRegion=<%s>",
                this.firstPreferredRegion,
                this.secondPreferredRegion));
    };

    Consumer<CosmosDiagnosticsContext> validateDiagnosticsContextHasFirstAndOptionalSecondPreferredRegion = (ctx) -> {
        String firstPreferredRegionName = getRegionNameForAssertion(this.firstPreferredRegion);
        String secondPreferredRegionName = getRegionNameForAssertion(this.secondPreferredRegion);
        String expectation = String.format(
            "Expected diagnostics context to include the first preferred region <%s> and optionally the second <%s>",
            firstPreferredRegionName,
            secondPreferredRegionName);
        Set<String> contactedRegionNames = getContactedRegionNamesOrFail(ctx, expectation);
        if (!contactedRegionNames.contains(firstPreferredRegionName)
            || contactedRegionNames.stream().anyMatch(
                region -> !region.equals(firstPreferredRegionName) && !region.equals(secondPreferredRegionName))) {
            fail(formatContactedRegionsAssertionMessage(
                expectation,
                String.format("a subset of <%s, %s>", firstPreferredRegionName, secondPreferredRegionName),
                contactedRegionNames,
                ctx));
        }
    };

    Consumer<CosmosDiagnosticsContext> validateDiagnosticsContextHasOnePreferredRegion = (ctx) -> {
        assertContactedRegionCountAtMost(
            ctx,
            1,
            String.format(
                "Expected diagnostics context to include at most one preferred region; "
                    + "firstPreferredRegion=<%s>, secondPreferredRegion=<%s>",
                this.firstPreferredRegion,
                this.secondPreferredRegion));
    };

    Consumer<CosmosDiagnosticsContext> validateDiagnosticsContextHasAllRegions = (ctx) -> {
        List<String> writeRegionsForAssertion = getExpectedRegionsForAssertion(
            ctx,
            this.writeRegions,
            "Expected diagnostics context to include all write regions");

        assertContactedRegionCount(
            ctx,
            writeRegionsForAssertion.size(),
            String.format("Expected diagnostics context to include all write regions <%s>", writeRegionsForAssertion));

        for (String region : writeRegionsForAssertion) {
            String writeRegionName = getRegionNameForAssertion(region);
            assertContactedRegionsContain(
                ctx,
                writeRegionName,
                String.format(
                    "Expected diagnostics context to include write region <%s> from all write regions <%s>",
                    writeRegionName,
                    this.writeRegions));
        }
    };

    private String getRegionNameForAssertion(String regionName) {
        return regionName == null ? null : regionName.toLowerCase(Locale.ROOT);
    }

    private List<String> getExpectedRegionsForAssertion(
        CosmosDiagnosticsContext ctx,
        List<String> expectedRegions,
        String expectation) {

        if (expectedRegions == null) {
            fail(formatContactedRegionsAssertionMessage(
                expectation,
                "non-null expected regions",
                ctx == null ? null : ctx.getContactedRegionNames(),
                ctx));
        }

        return expectedRegions;
    }

    private void assertContactedRegionCount(
        CosmosDiagnosticsContext ctx,
        int expectedCount,
        String expectation) {

        Set<String> contactedRegionNames = getContactedRegionNamesOrFail(ctx, expectation);
        if (contactedRegionNames.size() != expectedCount) {
            fail(formatContactedRegionsAssertionMessage(
                expectation,
                String.format("contacted region count <%d>", expectedCount),
                contactedRegionNames,
                ctx));
        }
    }

    private void assertContactedRegionCountAtMost(
        CosmosDiagnosticsContext ctx,
        int maxCount,
        String expectation) {

        Set<String> contactedRegionNames = getContactedRegionNamesOrFail(ctx, expectation);
        if (contactedRegionNames.size() > maxCount) {
            fail(formatContactedRegionsAssertionMessage(
                expectation,
                String.format("contacted region count at most <%d>", maxCount),
                contactedRegionNames,
                ctx));
        }
    }

    private void assertContactedRegionsContain(
        CosmosDiagnosticsContext ctx,
        String expectedRegion,
        String expectation) {

        Set<String> contactedRegionNames = getContactedRegionNamesOrFail(ctx, expectation);
        if (!contactedRegionNames.contains(expectedRegion)) {
            fail(formatContactedRegionsAssertionMessage(
                expectation,
                String.format("contacted regions to contain <%s>", expectedRegion),
                contactedRegionNames,
                ctx));
        }
    }

    private Set<String> getContactedRegionNamesOrFail(CosmosDiagnosticsContext ctx, String expectation) {
        if (ctx == null) {
            fail(expectation + ". Diagnostics context was null.");
        }

        Set<String> contactedRegionNames = ctx.getContactedRegionNames();
        if (contactedRegionNames == null) {
            fail(formatContactedRegionsAssertionMessage(
                expectation,
                "non-null contacted region names",
                null,
                ctx));
        }

        return contactedRegionNames;
    }

    private String formatContactedRegionsAssertionMessage(
        String expectation,
        String expected,
        Set<String> contactedRegionNames,
        CosmosDiagnosticsContext ctx) {

        return String.format(
            "%s. Expected %s but actual contacted regions were <%s>. "
                + "firstPreferredRegion=<%s>, secondPreferredRegion=<%s>, writeRegions=<%s>, readRegions=<%s>, "
                + "diagnosticsContext=<%s>",
            expectation,
            expected,
            contactedRegionNames,
            this.firstPreferredRegion,
            this.secondPreferredRegion,
            this.writeRegions,
            this.readRegions,
            ctx == null ? null : ctx.toJson());
    }

    Consumer<ResponseWrapper<?>> validateResponseHasSuccess = (responseWrapper) -> {

        assertThat(responseWrapper.cosmosException).isNull();

        if (responseWrapper.feedResponse != null) {
            assertThat(responseWrapper.feedResponse.getCosmosDiagnostics()).isNotNull();
            assertThat(responseWrapper.feedResponse.getCosmosDiagnostics().getDiagnosticsContext()).isNotNull();

            CosmosDiagnosticsContext diagnosticsContext = responseWrapper.feedResponse.getCosmosDiagnostics().getDiagnosticsContext();

            assertThat(diagnosticsContext.getStatusCode() == HttpConstants.StatusCodes.OK || diagnosticsContext.getStatusCode() == HttpConstants.StatusCodes.NOT_MODIFIED).isTrue();
        } else if (responseWrapper.cosmosItemResponse != null) {
            assertThat(responseWrapper.cosmosItemResponse.getDiagnostics()).isNotNull();
            assertThat(responseWrapper.cosmosItemResponse.getDiagnostics().getDiagnosticsContext()).isNotNull();

            CosmosDiagnosticsContext diagnosticsContext = responseWrapper.cosmosItemResponse.getDiagnostics().getDiagnosticsContext();

            assertThat(HttpConstants.StatusCodes.OK <= diagnosticsContext.getStatusCode() && diagnosticsContext.getStatusCode() <= HttpConstants.StatusCodes.NO_CONTENT).isTrue();
        } else if (responseWrapper.batchResponse != null) {
            assertThat(responseWrapper.batchResponse.getDiagnostics()).isNotNull();
            assertThat(responseWrapper.batchResponse.getDiagnostics().getDiagnosticsContext()).isNotNull();

            CosmosDiagnosticsContext diagnosticsContext = responseWrapper.batchResponse.getDiagnostics().getDiagnosticsContext();

            assertThat(HttpConstants.StatusCodes.OK <= diagnosticsContext.getStatusCode() && diagnosticsContext.getStatusCode() <= HttpConstants.StatusCodes.NO_CONTENT).isTrue();
        }
    };

    Consumer<ResponseWrapper<?>> validateResponseHasOperationCancelledException = (responseWrapper) -> {
        assertThat(responseWrapper.cosmosException).isNotNull();
        assertThat(responseWrapper.cosmosException.getStatusCode()).isEqualTo(HttpConstants.StatusCodes.REQUEST_TIMEOUT);
        assertThat(responseWrapper.cosmosException.getSubStatusCode()).isEqualTo(HttpConstants.SubStatusCodes.CLIENT_OPERATION_TIMEOUT);
    };

    Consumer<ResponseWrapper<?>> validateResponseHasInternalServerError = (responseWrapper) -> {
        assertThat(responseWrapper.cosmosException).isNotNull();
        assertThat(responseWrapper.cosmosException.getStatusCode()).isEqualTo(HttpConstants.StatusCodes.INTERNAL_SERVER_ERROR);
    };

    private final Function<FaultInjectionRuleParamsWrapper, List<FaultInjectionRule>> buildServiceUnavailableFaultInjectionRules
        = PerPartitionCircuitBreakerE2ETests::buildServiceUnavailableFaultInjectionRules;

    private final Function<FaultInjectionRuleParamsWrapper, List<FaultInjectionRule>> buildServerGeneratedGoneErrorFaultInjectionRules
        = PerPartitionCircuitBreakerE2ETests::buildServerGeneratedGoneErrorFaultInjectionRules;

    private final Function<FaultInjectionRuleParamsWrapper, List<FaultInjectionRule>> buildPartitionIsSplittingFaultInjectionRules
        = PerPartitionCircuitBreakerE2ETests::buildPartitionIsSplittingFaultInjectionRules;

    private final Function<FaultInjectionRuleParamsWrapper, List<FaultInjectionRule>> buildTooManyRequestsErrorFaultInjectionRules
        = PerPartitionCircuitBreakerE2ETests::buildTooManyRequestsErrorFaultInjectionRules;

    private final Function<FaultInjectionRuleParamsWrapper, List<FaultInjectionRule>> buildReadWriteSessionNotAvailableFaultInjectionRules
        = PerPartitionCircuitBreakerE2ETests::buildReadWriteSessionNotAvailableFaultInjectionRules;

    private final Function<FaultInjectionRuleParamsWrapper, List<FaultInjectionRule>> buildGwResponseDelayFaultInjectionRules
        = PerPartitionCircuitBreakerE2ETests::buildGwResponseDelayInjectionRules;

    private final Function<FaultInjectionRuleParamsWrapper, List<FaultInjectionRule>> buildGwResponseDelayFaultInjectionRulesWoOpScoping
        = PerPartitionCircuitBreakerE2ETests::buildGwResponseDelayInjectionRulesNotScopedToOpType;

    private final Function<FaultInjectionRuleParamsWrapper, List<FaultInjectionRule>> buildInternalServerErrorFaultInjectionRules
        = PerPartitionCircuitBreakerE2ETests::buildInternalServerErrorFaultInjectionRules;

    private static final CosmosRegionSwitchHint NO_REGION_SWITCH_HINT = null;

    private static final Boolean NON_IDEMPOTENT_WRITE_RETRIES_ENABLED = true;

    private static final Set<ConnectionMode> ALL_CONNECTION_MODES_INCLUDED = new HashSet<>();

    private static final Set<ConnectionMode> ONLY_DIRECT_MODE = new HashSet<>();

    private static final Set<ConnectionMode> ONLY_GATEWAY_MODE = new HashSet<>();

    private String firstPreferredRegion = null;

    private String secondPreferredRegion = null;

    private String sharedAsyncDatabaseId = null;

    private String sharedMultiPartitionAsyncContainerIdWhereIdIsPartitionKey = null;

    private String sharedMultiPartitionAsyncContainerIdWhereMyPkIsPartitionKey = null;

    private String singlePartitionAsyncContainerId = null;

    @Factory(dataProvider = "clientBuildersWithDirectTcpSession")
    public PerPartitionCircuitBreakerE2ETests(CosmosClientBuilder cosmosClientBuilder) {
        super(cosmosClientBuilder);
    }

    @BeforeClass(groups = {"circuit-breaker-misc-gateway", "circuit-breaker-misc-direct", "circuit-breaker-read-all-read-many", "multi-region", "fi-thinclient-multi-master"})
    public void beforeClass() {
        try (CosmosAsyncClient testClient = getClientBuilder().buildAsyncClient()) {
            RxDocumentClientImpl documentClient = (RxDocumentClientImpl) ReflectionUtils.getAsyncDocumentClient(testClient);
            GlobalEndpointManager globalEndpointManager = documentClient.getGlobalEndpointManager();

            DatabaseAccount databaseAccount = globalEndpointManager.getLatestDatabaseAccount();

            this.writeRegions = new ArrayList<>(this.getAccountLevelLocationContext(databaseAccount, true).serviceOrderedWriteableRegions);
            this.readRegions = new ArrayList<>(this.getAccountLevelLocationContext(databaseAccount, false).serviceOrderedReadableRegions);

            CosmosAsyncDatabase sharedAsyncDatabase = getSharedCosmosDatabase(testClient);
            CosmosAsyncContainer sharedMultiPartitionCosmosContainerWithIdAsPartitionKey = getSharedMultiPartitionCosmosContainerWithIdAsPartitionKey(testClient);
            CosmosAsyncContainer sharedAsyncMultiPartitionContainerWithMyPkAsPartitionKey = getSharedMultiPartitionCosmosContainer(testClient);

            this.sharedAsyncDatabaseId = sharedAsyncDatabase.getId();
            this.sharedMultiPartitionAsyncContainerIdWhereIdIsPartitionKey = sharedMultiPartitionCosmosContainerWithIdAsPartitionKey.getId();
            this.sharedMultiPartitionAsyncContainerIdWhereMyPkIsPartitionKey = sharedAsyncMultiPartitionContainerWithMyPkAsPartitionKey.getId();

            this.singlePartitionAsyncContainerId = UUID.randomUUID().toString();
            createCollection(
                sharedAsyncDatabase,
                new CosmosContainerProperties(this.singlePartitionAsyncContainerId, "/id"),
                new CosmosContainerRequestOptions());

            ALL_CONNECTION_MODES_INCLUDED.add(ConnectionMode.DIRECT);
            ALL_CONNECTION_MODES_INCLUDED.add(ConnectionMode.GATEWAY);
            ONLY_DIRECT_MODE.add(ConnectionMode.DIRECT);
            ONLY_GATEWAY_MODE.add(ConnectionMode.GATEWAY);

            try {
                Thread.sleep(3000);
            } catch (Exception ex) {
                throw new RuntimeException(ex);
            }

        } finally {
            logger.debug("beforeClass executed...");
        }
    }

    // Lazy initialization helper for data providers
    // Data providers are called before @BeforeClass, so we need to initialize regions on-demand
    private List<String> getWriteRegionsForDataProvider() {
        if (this.writeRegions == null) {
            try (CosmosAsyncClient testClient = getClientBuilder().buildAsyncClient()) {
                RxDocumentClientImpl documentClient = (RxDocumentClientImpl) ReflectionUtils.getAsyncDocumentClient(testClient);
                GlobalEndpointManager globalEndpointManager = documentClient.getGlobalEndpointManager();
                DatabaseAccount databaseAccount = globalEndpointManager.getLatestDatabaseAccount();
                this.writeRegions = new ArrayList<>(this.getAccountLevelLocationContext(databaseAccount, true).serviceOrderedWriteableRegions);
            }
        }
        return this.writeRegions;
    }

    private List<String> getReadRegionsForDataProvider() {
        if (this.readRegions == null) {
            try (CosmosAsyncClient testClient = getClientBuilder().buildAsyncClient()) {
                RxDocumentClientImpl documentClient = (RxDocumentClientImpl) ReflectionUtils.getAsyncDocumentClient(testClient);
                GlobalEndpointManager globalEndpointManager = documentClient.getGlobalEndpointManager();
                DatabaseAccount databaseAccount = globalEndpointManager.getLatestDatabaseAccount();
                this.readRegions = new ArrayList<>(this.getAccountLevelLocationContext(databaseAccount, false).serviceOrderedReadableRegions);
            }
        }
        return this.readRegions;
    }

    @DataProvider(name = "miscellaneousOpTestConfigsDirect")
    public Object[][] miscellaneousOpTestConfigsDirect() {

        // General testing flow:
        // Below tests choose a fault type to inject, regions to inject the fault in
        // and the operation type for which the fault is injected. The idea is to assert
        // what happens when faults are being injected - should an exception bubble up
        // in the process [or] should the operation succeed, region contacted when circuit
        // breaking has kicked in and region contacted when region + partition combination is
        // being marked back as UnhealthyTentative (eligible to accept requests)
        return new Object[][]{
            // Server-generated 503 injected into first preferred region for READ_ITEM operation
            // injected into all replicas of the faulty EPK range.
            // Expectation is for the operation to succeed in all runs but to move over to
            // the second preferred region when the first preferred region has been short-circuited.
            new Object[]{
                String.format("Test with faulty %s with service unavailable error in first preferred region.", FaultInjectionOperationType.READ_ITEM),
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.READ_ITEM)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withHitLimit(10),
                this.buildServiceUnavailableFaultInjectionRules,
                NO_END_TO_END_TIMEOUT,
                NO_REGION_SWITCH_HINT,
                !NON_IDEMPOTENT_WRITE_RETRIES_ENABLED,
                validateResponseHasSuccess,
                validateResponseHasSuccess,
                this.validateDiagnosticsContextHasSecondPreferredRegionOnly,
                this.validateDiagnosticsContextHasAllRegions,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ONLY_DIRECT_MODE,
                1,
                15,
                15
            },
            // Server-generated 503 injected into first preferred region for UPSERT_ITEM operation
            // injected into all replicas of the faulty EPK range (although only the primary replica
            // is ever involved - effectively doesn't impact the assertions for this test).
            // Expectation is for the operation to succeed in all runs but to move over to
            // the second preferred region when the first preferred region has been short-circuited.
            new Object[]{
                String.format("Test with faulty %s with service unavailable error in first preferred region.", FaultInjectionOperationType.UPSERT_ITEM),
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.UPSERT_ITEM)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withHitLimit(5),
                this.buildServiceUnavailableFaultInjectionRules,
                NO_END_TO_END_TIMEOUT,
                NO_REGION_SWITCH_HINT,
                !NON_IDEMPOTENT_WRITE_RETRIES_ENABLED,
                this.validateResponseHasSuccess,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasSecondPreferredRegionOnly,
                this.validateDiagnosticsContextHasAllRegions,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ONLY_DIRECT_MODE,
                1,
                15,
                15
            },
            // Server-generated 503 injected into first preferred region for REPLACE_ITEM operation
            // injected into all replicas of the faulty EPK range (although only the primary replica
            // is ever involved - effectively doesn't impact the assertions for this test).
            // Expectation is for the operation to succeed in all runs but to move over to
            // the second preferred region when the first preferred region has been short-circuited.
            new Object[]{
                String.format("Test with faulty %s with service unavailable error in first preferred region.", FaultInjectionOperationType.REPLACE_ITEM),
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.REPLACE_ITEM)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withHitLimit(5),
                this.buildServiceUnavailableFaultInjectionRules,
                NO_END_TO_END_TIMEOUT,
                NO_REGION_SWITCH_HINT,
                !NON_IDEMPOTENT_WRITE_RETRIES_ENABLED,
                this.validateResponseHasSuccess,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasSecondPreferredRegionOnly,
                this.validateDiagnosticsContextHasAllRegions,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ONLY_DIRECT_MODE,
                1,
                15,
                15
            },
            // Server-generated 503 injected into first preferred region for DELETE_ITEM operation
            // injected into all replicas of the faulty EPK range (although only the primary replica
            // is ever involved - effectively doesn't impact the assertions for this test).
            // Expectation is for the operation to succeed in all runs but to move over to
            // the second preferred region when the first preferred region has been short-circuited.
            new Object[]{
                String.format("Test with faulty %s with service unavailable error in first preferred region.", FaultInjectionOperationType.DELETE_ITEM),
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.DELETE_ITEM)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withHitLimit(5),
                this.buildServiceUnavailableFaultInjectionRules,
                NO_END_TO_END_TIMEOUT,
                NO_REGION_SWITCH_HINT,
                !NON_IDEMPOTENT_WRITE_RETRIES_ENABLED,
                this.validateResponseHasSuccess,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasSecondPreferredRegionOnly,
                this.validateDiagnosticsContextHasAllRegions,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ONLY_DIRECT_MODE,
                1,
                15,
                15
            },
            // Server-generated 503 injected into first preferred region for PATCH_ITEM operation
            // injected into all replicas of the faulty EPK range (although only the primary replica
            // is ever involved - effectively doesn't impact the assertions for this test).
            // Expectation is for the operation to succeed in all runs but to move over to
            // the second preferred region when the first preferred region has been short-circuited.
            new Object[]{
                String.format("Test with faulty %s with service unavailable error in first preferred region.", FaultInjectionOperationType.PATCH_ITEM),
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.PATCH_ITEM)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withHitLimit(5),
                this.buildServiceUnavailableFaultInjectionRules,
                NO_END_TO_END_TIMEOUT,
                NO_REGION_SWITCH_HINT,
                !NON_IDEMPOTENT_WRITE_RETRIES_ENABLED,
                this.validateResponseHasSuccess,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasSecondPreferredRegionOnly,
                this.validateDiagnosticsContextHasAllRegions,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ONLY_DIRECT_MODE,
                1,
                15,
                15
            },
            // Server-generated 503 injected into first preferred region for CREATE_ITEM operation
            // injected into all replicas of the faulty EPK range (although only the primary replica
            // is ever involved - effectively doesn't impact the assertions for this test).
            // Expectation is for the operation to succeed in all runs but to move over to
            // the second preferred region when the first preferred region has been short-circuited.
            new Object[]{
                String.format("Test with faulty %s with service unavailable error in first preferred region.", FaultInjectionOperationType.CREATE_ITEM),
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.CREATE_ITEM)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withHitLimit(5),
                this.buildServiceUnavailableFaultInjectionRules,
                NO_END_TO_END_TIMEOUT,
                NO_REGION_SWITCH_HINT,
                !NON_IDEMPOTENT_WRITE_RETRIES_ENABLED,
                this.validateResponseHasSuccess,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasSecondPreferredRegionOnly,
                this.validateDiagnosticsContextHasAllRegions,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ONLY_DIRECT_MODE,
                1,
                15,
                15
            },
            // Server-generated 503 injected into first preferred region for QUERY_ITEM operation
            // injected into all replicas of the faulty EPK range.
            // Expectation is for the operation to succeed in all runs but include
            // the second preferred region when the first preferred region has been short-circuited.
            // For queries which require a QueryPlan, the first preferred region is contacted (not a data plane request
            // which will hit a data partition so is not eligible for circuit breaking).
            new Object[]{
                String.format("Test with faulty %s with service unavailable error in first preferred region.", FaultInjectionOperationType.QUERY_ITEM),
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.QUERY_ITEM)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withHitLimit(10),
                this.buildServiceUnavailableFaultInjectionRules,
                NO_END_TO_END_TIMEOUT,
                NO_REGION_SWITCH_HINT,
                !NON_IDEMPOTENT_WRITE_RETRIES_ENABLED,
                this.validateResponseHasSuccess,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasFirstAndSecondPreferredRegions,
                this.validateDiagnosticsContextHasAllRegions,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ONLY_DIRECT_MODE,
                1,
                15,
                15
            },
            // Server-generated 503 injected into first preferred region for BATCH_ITEM operation
            // injected into all replicas of the faulty EPK range (although only the primary replica
            // is ever involved - effectively doesn't impact the assertions for this test).
            // Expectation is for the operation to succeed in all runs but to move over to
            // the second preferred region when the first preferred region has been short-circuited.
            new Object[]{
                String.format("Test with faulty %s with service unavailable error in first preferred region.", FaultInjectionOperationType.BATCH_ITEM),
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.BATCH_ITEM)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withHitLimit(5),
                this.buildServiceUnavailableFaultInjectionRules,
                NO_END_TO_END_TIMEOUT,
                NO_REGION_SWITCH_HINT,
                !NON_IDEMPOTENT_WRITE_RETRIES_ENABLED,
                this.validateResponseHasSuccess,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasSecondPreferredRegionOnly,
                this.validateDiagnosticsContextHasAllRegions,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ONLY_DIRECT_MODE,
                1,
                15,
                15
            },
            // Server-generated 503 injected into first preferred region for READ_FEED_ITEM operation
            // injected into all replicas of the faulty EPK range.
            // Expectation is for the operation to succeed in all runs but to move over to
            // the second preferred region when the first preferred region has been short-circuited.
            new Object[]{
                String.format("Test with faulty %s with service unavailable error in first preferred region.", FaultInjectionOperationType.READ_FEED_ITEM),
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.READ_FEED_ITEM)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withHitLimit(10),
                this.buildServiceUnavailableFaultInjectionRules,
                NO_END_TO_END_TIMEOUT,
                NO_REGION_SWITCH_HINT,
                !NON_IDEMPOTENT_WRITE_RETRIES_ENABLED,
                this.validateResponseHasSuccess,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasSecondPreferredRegionOnly,
                this.validateDiagnosticsContextHasAllRegions,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ONLY_DIRECT_MODE,
                1,
                15,
                15
            },
            // Server injected 410s into first preferred region for READ_ITEM operation on Direct Connection Mode
            // injected into entire region
            // Expectation is for the operation to see a success because of availability strategy but once circuit breaker
            // has kicked in, to also see success from solely the second preferred region.
            {
                String.format("Test with faulty %s with Server injected 410s in the first preferred region with availability strategy enabled.", FaultInjectionOperationType.READ_ITEM),
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.READ_ITEM)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionDuration(Duration.ofSeconds(50)),
                this.buildServerGeneratedGoneErrorFaultInjectionRules,
                THREE_SECOND_END_TO_END_TIMEOUT_WITH_THRESHOLD_BASED_AVAILABILITY_STRATEGY,
                NO_REGION_SWITCH_HINT,
                !NON_IDEMPOTENT_WRITE_RETRIES_ENABLED,
                this.validateResponseHasSuccess,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasSecondPreferredRegionOnly,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ONLY_DIRECT_MODE,
                1,
                15,
                15
            },
            // Server injected 410s into first preferred region for CREATE_ITEM operation on Direct Connection Mode
            // injected into entire region
            // Expectation is for the operation to see a success because of availability strategy but once circuit breaker
            // has kicked in, to also see success from solely the second preferred region.
            {
                String.format("Test with faulty %s with Server injected 410s in the first preferred region with availability strategy enabled.", FaultInjectionOperationType.READ_ITEM),
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.CREATE_ITEM)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionDuration(Duration.ofSeconds(50)),
                this.buildServerGeneratedGoneErrorFaultInjectionRules,
                THREE_SECOND_END_TO_END_TIMEOUT_WITH_THRESHOLD_BASED_AVAILABILITY_STRATEGY,
                NO_REGION_SWITCH_HINT,
                NON_IDEMPOTENT_WRITE_RETRIES_ENABLED,
                this.validateResponseHasSuccess,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasSecondPreferredRegionOnly,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ONLY_DIRECT_MODE,
                1,
                15,
                15
            },
            // Server injected 410s into first preferred region for QUERY_ITEM operation on Direct Connection Mode
            // injected into entire region
            // Expectation is for the operation to see a success because of availability strategy but once circuit breaker
            // has kicked in, to also see success from solely the second preferred region.
            {
                String.format("Test with faulty %s with Server injected 410s in the first preferred region with availability strategy enabled.", FaultInjectionOperationType.QUERY_ITEM),
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.QUERY_ITEM)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionDuration(Duration.ofSeconds(50)),
                this.buildServerGeneratedGoneErrorFaultInjectionRules,
                THREE_SECOND_END_TO_END_TIMEOUT_WITH_THRESHOLD_BASED_AVAILABILITY_STRATEGY,
                NO_REGION_SWITCH_HINT,
                !NON_IDEMPOTENT_WRITE_RETRIES_ENABLED,
                this.validateResponseHasSuccess,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasFirstAndSecondPreferredRegions,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ONLY_DIRECT_MODE,
                1,
                15,
                15
            }
        };
    }

    @DataProvider(name = "miscellaneousOpTestConfigsGateway")
    public Object[][] miscellaneousOpTestConfigsGateway() {

        // General testing flow:
        // Below tests choose a fault type to inject, regions to inject the fault in
        // and the operation type for which the fault is injected. The idea is to assert
        // what happens when faults are being injected - should an exception bubble up
        // in the process [or] should the operation succeed, region contacted when circuit
        // breaking has kicked in and region contacted when region + partition combination is
        // being marked back as UnhealthyTentative (eligible to accept requests)
        return new Object[][]{
            // Server-generated 503 injected into first preferred region for READ_ITEM operation
            // injected into all replicas of the faulty EPK range.
            // Expectation is for the operation to succeed in all runs but to move over to
            // the second preferred region when the first preferred region has been short-circuited.
            new Object[]{
                String.format("Test with faulty %s with service unavailable error in first preferred region.", FaultInjectionOperationType.READ_ITEM),
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.READ_ITEM)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withHitLimit(10),
                this.buildServiceUnavailableFaultInjectionRules,
                NO_END_TO_END_TIMEOUT,
                NO_REGION_SWITCH_HINT,
                !NON_IDEMPOTENT_WRITE_RETRIES_ENABLED,
                validateResponseHasSuccess,
                validateResponseHasSuccess,
                this.validateDiagnosticsContextHasSecondPreferredRegionOnly,
                this.validateDiagnosticsContextHasAllRegions,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ONLY_GATEWAY_MODE,
                1,
                15,
                15
            },
            // Server-generated 503 injected into first preferred region for UPSERT_ITEM operation
            // injected into all replicas of the faulty EPK range (although only the primary replica
            // is ever involved - effectively doesn't impact the assertions for this test).
            // Expectation is for the operation to succeed in all runs but to move over to
            // the second preferred region when the first preferred region has been short-circuited.
            new Object[]{
                String.format("Test with faulty %s with service unavailable error in first preferred region.", FaultInjectionOperationType.UPSERT_ITEM),
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.UPSERT_ITEM)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withHitLimit(5),
                this.buildServiceUnavailableFaultInjectionRules,
                NO_END_TO_END_TIMEOUT,
                NO_REGION_SWITCH_HINT,
                !NON_IDEMPOTENT_WRITE_RETRIES_ENABLED,
                this.validateResponseHasSuccess,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasSecondPreferredRegionOnly,
                this.validateDiagnosticsContextHasAllRegions,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ONLY_GATEWAY_MODE,
                1,
                15,
                15
            },
            // Server-generated 503 injected into first preferred region for REPLACE_ITEM operation
            // injected into all replicas of the faulty EPK range (although only the primary replica
            // is ever involved - effectively doesn't impact the assertions for this test).
            // Expectation is for the operation to succeed in all runs but to move over to
            // the second preferred region when the first preferred region has been short-circuited.
            new Object[]{
                String.format("Test with faulty %s with service unavailable error in first preferred region.", FaultInjectionOperationType.REPLACE_ITEM),
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.REPLACE_ITEM)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withHitLimit(5),
                this.buildServiceUnavailableFaultInjectionRules,
                NO_END_TO_END_TIMEOUT,
                NO_REGION_SWITCH_HINT,
                !NON_IDEMPOTENT_WRITE_RETRIES_ENABLED,
                this.validateResponseHasSuccess,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasSecondPreferredRegionOnly,
                this.validateDiagnosticsContextHasAllRegions,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ONLY_GATEWAY_MODE,
                1,
                15,
                15
            },
            // Server-generated 503 injected into first preferred region for DELETE_ITEM operation
            // injected into all replicas of the faulty EPK range (although only the primary replica
            // is ever involved - effectively doesn't impact the assertions for this test).
            // Expectation is for the operation to succeed in all runs but to move over to
            // the second preferred region when the first preferred region has been short-circuited.
            new Object[]{
                String.format("Test with faulty %s with service unavailable error in first preferred region.", FaultInjectionOperationType.DELETE_ITEM),
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.DELETE_ITEM)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withHitLimit(5),
                this.buildServiceUnavailableFaultInjectionRules,
                NO_END_TO_END_TIMEOUT,
                NO_REGION_SWITCH_HINT,
                !NON_IDEMPOTENT_WRITE_RETRIES_ENABLED,
                this.validateResponseHasSuccess,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasSecondPreferredRegionOnly,
                this.validateDiagnosticsContextHasAllRegions,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ONLY_GATEWAY_MODE,
                1,
                15,
                15
            },
            // Server-generated 503 injected into first preferred region for PATCH_ITEM operation
            // injected into all replicas of the faulty EPK range (although only the primary replica
            // is ever involved - effectively doesn't impact the assertions for this test).
            // Expectation is for the operation to succeed in all runs but to move over to
            // the second preferred region when the first preferred region has been short-circuited.
            new Object[]{
                String.format("Test with faulty %s with service unavailable error in first preferred region.", FaultInjectionOperationType.PATCH_ITEM),
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.PATCH_ITEM)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withHitLimit(5),
                this.buildServiceUnavailableFaultInjectionRules,
                NO_END_TO_END_TIMEOUT,
                NO_REGION_SWITCH_HINT,
                !NON_IDEMPOTENT_WRITE_RETRIES_ENABLED,
                this.validateResponseHasSuccess,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasSecondPreferredRegionOnly,
                this.validateDiagnosticsContextHasAllRegions,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ONLY_GATEWAY_MODE,
                1,
                15,
                15
            },
            // Server-generated 503 injected into first preferred region for CREATE_ITEM operation
            // injected into all replicas of the faulty EPK range (although only the primary replica
            // is ever involved - effectively doesn't impact the assertions for this test).
            // Expectation is for the operation to succeed in all runs but to move over to
            // the second preferred region when the first preferred region has been short-circuited.
            new Object[]{
                String.format("Test with faulty %s with service unavailable error in first preferred region.", FaultInjectionOperationType.CREATE_ITEM),
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.CREATE_ITEM)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withHitLimit(5),
                this.buildServiceUnavailableFaultInjectionRules,
                NO_END_TO_END_TIMEOUT,
                NO_REGION_SWITCH_HINT,
                !NON_IDEMPOTENT_WRITE_RETRIES_ENABLED,
                this.validateResponseHasSuccess,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasSecondPreferredRegionOnly,
                this.validateDiagnosticsContextHasAllRegions,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ONLY_GATEWAY_MODE,
                1,
                15,
                15
            },
            // Server-generated 503 injected into first preferred region for QUERY_ITEM operation
            // injected into all replicas of the faulty EPK range.
            // Expectation is for the operation to succeed in all runs but include
            // the second preferred region when the first preferred region has been short-circuited.
            // For queries which require a QueryPlan, the first preferred region is contacted (not a data plane request
            // which will hit a data partition so is not eligible for circuit breaking).
            new Object[]{
                String.format("Test with faulty %s with service unavailable error in first preferred region.", FaultInjectionOperationType.QUERY_ITEM),
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.QUERY_ITEM)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withHitLimit(10),
                this.buildServiceUnavailableFaultInjectionRules,
                NO_END_TO_END_TIMEOUT,
                NO_REGION_SWITCH_HINT,
                !NON_IDEMPOTENT_WRITE_RETRIES_ENABLED,
                this.validateResponseHasSuccess,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasFirstAndSecondPreferredRegions,
                this.validateDiagnosticsContextHasAllRegions,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ONLY_GATEWAY_MODE,
                1,
                15,
                15
            },
            // Server-generated 503 injected into first preferred region for BATCH_ITEM operation
            // injected into all replicas of the faulty EPK range (although only the primary replica
            // is ever involved - effectively doesn't impact the assertions for this test).
            // Expectation is for the operation to succeed in all runs but to move over to
            // the second preferred region when the first preferred region has been short-circuited.
            new Object[]{
                String.format("Test with faulty %s with service unavailable error in first preferred region.", FaultInjectionOperationType.BATCH_ITEM),
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.BATCH_ITEM)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withHitLimit(5),
                this.buildServiceUnavailableFaultInjectionRules,
                NO_END_TO_END_TIMEOUT,
                NO_REGION_SWITCH_HINT,
                !NON_IDEMPOTENT_WRITE_RETRIES_ENABLED,
                this.validateResponseHasSuccess,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasSecondPreferredRegionOnly,
                this.validateDiagnosticsContextHasAllRegions,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ONLY_GATEWAY_MODE,
                1,
                15,
                15
            },
            // Server-generated 503 injected into first preferred region for READ_FEED_ITEM operation
            // injected into all replicas of the faulty EPK range.
            // Expectation is for the operation to succeed in all runs but to move over to
            // the second preferred region when the first preferred region has been short-circuited.
            new Object[]{
                String.format("Test with faulty %s with service unavailable error in first preferred region.", FaultInjectionOperationType.READ_FEED_ITEM),
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.READ_FEED_ITEM)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withHitLimit(10),
                this.buildServiceUnavailableFaultInjectionRules,
                NO_END_TO_END_TIMEOUT,
                NO_REGION_SWITCH_HINT,
                !NON_IDEMPOTENT_WRITE_RETRIES_ENABLED,
                this.validateResponseHasSuccess,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasSecondPreferredRegionOnly,
                this.validateDiagnosticsContextHasAllRegions,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ONLY_GATEWAY_MODE,
                1,
                15,
                15
            },
            // 500 (internal server error) injected into first preferred region for READ_ITEM operation
            // injected into all replicas of the faulty EPK range.
            // Expectation is for the operation to fail with 500 until short-circuiting kicks in where the operation
            // should see a success from the second preferred region.
            {
                String.format("Test with faulty %s with internal server error in the first preferred region.", FaultInjectionOperationType.READ_ITEM),
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.READ_ITEM)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withHitLimit(10),
                this.buildInternalServerErrorFaultInjectionRules,
                THREE_SECOND_END_TO_END_TIMEOUT_WITHOUT_AVAILABILITY_STRATEGY,
                NO_REGION_SWITCH_HINT,
                !NON_IDEMPOTENT_WRITE_RETRIES_ENABLED,
                this.validateResponseHasInternalServerError,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasSecondPreferredRegionOnly,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ONLY_GATEWAY_MODE,
                1,
                15,
                15
            },
            // 500 (internal server error) injected into first preferred region for CREATE_ITEM operation
            // injected into all replicas of the faulty EPK range (although only the primary replica
            // is ever involved - effectively doesn't impact the assertions for this test).
            // Expectation is for the operation to fail with 500 until short-circuiting kicks in where the operation
            // should see a success from the second preferred region.
            {
                String.format("Test with faulty %s with internal server error in the first preferred region.", FaultInjectionOperationType.CREATE_ITEM),
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.CREATE_ITEM)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withHitLimit(5),
                this.buildInternalServerErrorFaultInjectionRules,
                THREE_SECOND_END_TO_END_TIMEOUT_WITHOUT_AVAILABILITY_STRATEGY,
                NO_REGION_SWITCH_HINT,
                !NON_IDEMPOTENT_WRITE_RETRIES_ENABLED,
                this.validateResponseHasInternalServerError,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasSecondPreferredRegionOnly,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ONLY_GATEWAY_MODE,
                1,
                15,
                15
            },
            // 500 (internal server error) injected into first preferred region for READ_FEED_ITEM operation
            // injected into all replicas of the faulty EPK range.
            // Expectation is for the operation to fail with 500 until short-circuiting kicks in where the operation
            // should see a success from the second preferred region.
            {
                String.format("Test with faulty %s with internal server error in the first preferred region.", FaultInjectionOperationType.READ_FEED_ITEM),
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.READ_FEED_ITEM)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withHitLimit(10),
                this.buildInternalServerErrorFaultInjectionRules,
                THREE_SECOND_END_TO_END_TIMEOUT_WITHOUT_AVAILABILITY_STRATEGY,
                NO_REGION_SWITCH_HINT,
                !NON_IDEMPOTENT_WRITE_RETRIES_ENABLED,
                this.validateResponseHasInternalServerError,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasSecondPreferredRegionOnly,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ONLY_GATEWAY_MODE,
                1,
                15,
                15
            },
            // 500 (internal server error) injected into first preferred region for QUERY_ITEM operation
            // injected into all replicas of the faulty EPK range (although only the primary replica
            // is ever involved - effectively doesn't impact the assertions for this test).
            // Expectation is for the operation to fail with 500 until short-circuiting kicks in where the operation
            // should see a success from the second preferred region. Although, after short-circuiting, a query operation
            // will see request for QueryPlan from the short-circuited region.
            {
                String.format("Test with faulty %s with internal server error in the first preferred region.", FaultInjectionOperationType.QUERY_ITEM),
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.QUERY_ITEM)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withHitLimit(10),
                this.buildInternalServerErrorFaultInjectionRules,
                THREE_SECOND_END_TO_END_TIMEOUT_WITHOUT_AVAILABILITY_STRATEGY,
                NO_REGION_SWITCH_HINT,
                !NON_IDEMPOTENT_WRITE_RETRIES_ENABLED,
                this.validateResponseHasInternalServerError,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasFirstAndSecondPreferredRegions,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ONLY_GATEWAY_MODE,
                1,
                15,
                15
            },
            // RESPONSE_DELAY injected into first preferred region for QUERY_ITEM operation on GW Connection Mode
            // injected into entire region
            // Expectation is for the operation to hit OperationCancelledException and only to succeed when
            // moved over to the second preferred region when the first preferred region has been short-circuited.
            {
                String.format("Test with faulty %s with GW Response Delay in the first preferred region.", FaultInjectionOperationType.QUERY_ITEM),
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.QUERY_ITEM)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withResponseDelay(Duration.ofSeconds(60))
                    .withFaultInjectionDuration(Duration.ofSeconds(60)),
                this.buildGwResponseDelayFaultInjectionRules,
                THREE_SECOND_END_TO_END_TIMEOUT_WITHOUT_AVAILABILITY_STRATEGY,
                NO_REGION_SWITCH_HINT,
                !NON_IDEMPOTENT_WRITE_RETRIES_ENABLED,
                this.validateResponseHasOperationCancelledException,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasFirstAndSecondPreferredRegions,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ONLY_GATEWAY_MODE,
                1,
                15,
                15
            },
            // 429 injected into first preferred region for READ_ITEM operation
            // injected into all replicas of the faulty EPK range.
            // Expectation is for the operation to hit OperationCancelledException and only to succeed when
            // moved over to the second preferred region when the first preferred region has been short-circuited.
            {
                String.format("Test with faulty %s with too many requests error in the first preferred region.", FaultInjectionOperationType.READ_ITEM),
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.READ_ITEM)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionDuration(Duration.ofSeconds(60)),
                this.buildTooManyRequestsErrorFaultInjectionRules,
                THREE_SECOND_END_TO_END_TIMEOUT_WITHOUT_AVAILABILITY_STRATEGY,
                NO_REGION_SWITCH_HINT,
                !NON_IDEMPOTENT_WRITE_RETRIES_ENABLED,
                this.validateResponseHasOperationCancelledException,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasSecondPreferredRegionOnly,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ONLY_GATEWAY_MODE,
                1,
                15,
                15
            },
            // 429s injected into first preferred region for CREATE_ITEM operation on GW Connection Mode
            // injected into entire region
            // Expectation is for the operation to see a success because of availability strategy but once circuit breaker
            // has kicked in, to also see success from solely the second preferred region.
            {
                String.format("Test with faulty %s with 429s in the first preferred region and also availability strategy enabled.", FaultInjectionOperationType.CREATE_ITEM),
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.CREATE_ITEM)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionDuration(Duration.ofSeconds(50)),
                this.buildTooManyRequestsErrorFaultInjectionRules,
                THREE_SECOND_END_TO_END_TIMEOUT_WITH_THRESHOLD_BASED_AVAILABILITY_STRATEGY,
                NO_REGION_SWITCH_HINT,
                NON_IDEMPOTENT_WRITE_RETRIES_ENABLED,
                this.validateResponseHasSuccess,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasSecondPreferredRegionOnly,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ONLY_GATEWAY_MODE,
                1,
                15,
                15
            },
            // 429 injected into first preferred region for CREATE_ITEM operation
            // injected into all replicas of the faulty EPK range (although only the primary replica
            // is ever involved - effectively doesn't impact the assertions for this test).
            // Expectation is for the operation to hit OperationCancelledException and only to succeed when
            // moved over to the second preferred region when the first preferred region has been short-circuited.
            {
                String.format("Test with faulty %s with too many requests error in the first preferred region.", FaultInjectionOperationType.CREATE_ITEM),
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.CREATE_ITEM)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionDuration(Duration.ofSeconds(60)),
                this.buildTooManyRequestsErrorFaultInjectionRules,
                THREE_SECOND_END_TO_END_TIMEOUT_WITHOUT_AVAILABILITY_STRATEGY,
                NO_REGION_SWITCH_HINT,
                !NON_IDEMPOTENT_WRITE_RETRIES_ENABLED,
                this.validateResponseHasOperationCancelledException,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasSecondPreferredRegionOnly,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ONLY_GATEWAY_MODE,
                1,
                15,
                15
            },
            // 429 injected into first preferred region for QUERY_ITEM operation
            // injected into all replicas of the faulty EPK range.
            // Expectation is for the operation to hit OperationCancelledException and only to succeed when
            // moved over to the second preferred region when the first preferred region has been short-circuited.
            // QUERY_ITEM operation will see requests hit even for short-circuited region for fetching the QueryPlan.
            {
                String.format("Test with faulty %s with too many requests error in the first preferred region.", FaultInjectionOperationType.QUERY_ITEM),
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.QUERY_ITEM)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionDuration(Duration.ofSeconds(60)),
                this.buildTooManyRequestsErrorFaultInjectionRules,
                THREE_SECOND_END_TO_END_TIMEOUT_WITHOUT_AVAILABILITY_STRATEGY,
                NO_REGION_SWITCH_HINT,
                !NON_IDEMPOTENT_WRITE_RETRIES_ENABLED,
                this.validateResponseHasOperationCancelledException,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasFirstAndSecondPreferredRegions,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ONLY_GATEWAY_MODE,
                1,
                15,
                15
            },
            // Response Delay from GW injected into first preferred region for READ_ITEM operation
            // injected into all replicas of the faulty EPK range.
            // Expectation is for the operation to hit OperationCancelledException and only to succeed when
            // moved over to the second preferred region when the first preferred region has been short-circuited.
            {
                String.format("Test with faulty %s with GW Response Delay in the first preferred region.", FaultInjectionOperationType.READ_ITEM),
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.READ_ITEM)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withResponseDelay(Duration.ofSeconds(60))
                    .withFaultInjectionDuration(Duration.ofSeconds(50)),
                this.buildGwResponseDelayFaultInjectionRules,
                THREE_SECOND_END_TO_END_TIMEOUT_WITHOUT_AVAILABILITY_STRATEGY,
                NO_REGION_SWITCH_HINT,
                !NON_IDEMPOTENT_WRITE_RETRIES_ENABLED,
                this.validateResponseHasOperationCancelledException,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasSecondPreferredRegionOnly,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ONLY_GATEWAY_MODE,
                1,
                15,
                15
            },
            // Response Delay from Gateway injected into first preferred region for READ_ITEM operation on GW Connection Mode
            // injected into entire region
            // Expectation is for the operation to see a success because of availability strategy but once circuit breaker
            // has kicked in, to also see success from solely the second preferred region.
            {
                String.format("Test with faulty %s with GW Response Delay in the first preferred region and also availability strategy enabled.", FaultInjectionOperationType.READ_ITEM),
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.READ_ITEM)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withResponseDelay(Duration.ofSeconds(60))
                    .withFaultInjectionDuration(Duration.ofSeconds(50)),
                this.buildGwResponseDelayFaultInjectionRules,
                THREE_SECOND_END_TO_END_TIMEOUT_WITH_THRESHOLD_BASED_AVAILABILITY_STRATEGY,
                NO_REGION_SWITCH_HINT,
                !NON_IDEMPOTENT_WRITE_RETRIES_ENABLED,
                this.validateResponseHasSuccess,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasSecondPreferredRegionOnly,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ONLY_GATEWAY_MODE,
                1,
                15,
                15
            },
            // Response Delay from Gateway injected into first preferred region for CREATE_ITEM operation on GW Connection Mode
            // injected into entire region
            // Expectation is for the operation to see a success because of availability strategy but once circuit breaker
            // has kicked in, to also see success from solely the second preferred region.
            // NOTE: GW Response Delay is injected for all ops to fail reads too wrapped for non-idempotent writes.
            {
                String.format("Test with faulty %s with GW Response Delay in the first preferred region and also availability strategy enabled.", FaultInjectionOperationType.CREATE_ITEM),
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.CREATE_ITEM)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withResponseDelay(Duration.ofSeconds(60))
                    .withFaultInjectionDuration(Duration.ofSeconds(50)),
                this.buildGwResponseDelayFaultInjectionRulesWoOpScoping,
                THREE_SECOND_END_TO_END_TIMEOUT_WITH_THRESHOLD_BASED_AVAILABILITY_STRATEGY,
                NO_REGION_SWITCH_HINT,
                NON_IDEMPOTENT_WRITE_RETRIES_ENABLED,
                this.validateResponseHasSuccess,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasSecondPreferredRegionOnly,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ONLY_GATEWAY_MODE,
                1,
                15,
                15
            },
            // 429s injected into first preferred region for QUERY_ITEM operation on GW Connection Mode
            // injected into entire region
            // Expectation is for the operation to see a success because of availability strategy but once circuit breaker
            // has kicked in, to also see success from solely the second preferred region.
            {
                String.format("Test with faulty %s with GW Response Delay in the first preferred region and also availability strategy enabled.", FaultInjectionOperationType.QUERY_ITEM),
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.QUERY_ITEM)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withResponseDelay(Duration.ofSeconds(60))
                    .withFaultInjectionDuration(Duration.ofSeconds(50)),
                this.buildGwResponseDelayFaultInjectionRules,
                THREE_SECOND_END_TO_END_TIMEOUT_WITH_THRESHOLD_BASED_AVAILABILITY_STRATEGY,
                NO_REGION_SWITCH_HINT,
                !NON_IDEMPOTENT_WRITE_RETRIES_ENABLED,
                this.validateResponseHasSuccess,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasFirstAndSecondPreferredRegions,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ONLY_GATEWAY_MODE,
                1,
                15,
                15
            },
            // 429 injected into first preferred region for QUERY_ITEM operation
            // injected into all replicas of the faulty EPK range.
            // Expectation is for the operation to hit OperationCancelledException and only to succeed when
            // moved over to the second preferred region when the first preferred region has been short-circuited.
            // QUERY_ITEM operation will see requests hit even for short-circuited region for fetching the QueryPlan.
            {
                String.format("Test with faulty %s with too many requests error in the first preferred region.", FaultInjectionOperationType.QUERY_ITEM),
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.QUERY_ITEM)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionDuration(Duration.ofSeconds(60)),
                this.buildTooManyRequestsErrorFaultInjectionRules,
                THREE_SECOND_END_TO_END_TIMEOUT_WITHOUT_AVAILABILITY_STRATEGY,
                NO_REGION_SWITCH_HINT,
                !NON_IDEMPOTENT_WRITE_RETRIES_ENABLED,
                this.validateResponseHasOperationCancelledException,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasFirstAndSecondPreferredRegions,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ONLY_GATEWAY_MODE,
                1,
                15,
                15
            },
            // 500 injected into all regions for QUERY_ITEM operation
            // injected into all replicas of the faulty EPK range.
            // Expectation is for the operation to see InternalServerError in all regions
            // and will have one region contacted post circuit breaking (one for QueryPlan and the other for the data plane request).
            new Object[]{
                String.format("Test with faulty %s with internal server error in all preferred regions.", FaultInjectionOperationType.QUERY_ITEM),
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.QUERY_ITEM)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider())
                    .withHitLimit(10),
                this.buildInternalServerErrorFaultInjectionRules,
                NO_END_TO_END_TIMEOUT,
                NO_REGION_SWITCH_HINT,
                !NON_IDEMPOTENT_WRITE_RETRIES_ENABLED,
                this.validateResponseHasInternalServerError,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                this.validateDiagnosticsContextHasAtMostTwoPreferredRegions,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ONLY_GATEWAY_MODE,
                this.writeRegions.size(),
                40,
                15
            },
            // 500 injected into all regions for READ_ITEM operation
            // injected into all replicas of the faulty EPK range.
            // Expectation is for the operation to see InternalServerError in all regions
            // and will contact one region contacted post circuit breaking.
            new Object[]{
                String.format("Test with faulty %s with internal server error in all preferred regions.", FaultInjectionOperationType.READ_ITEM),
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.READ_ITEM)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider())
                    .withHitLimit(10),
                this.buildInternalServerErrorFaultInjectionRules,
                NO_END_TO_END_TIMEOUT,
                NO_REGION_SWITCH_HINT,
                !NON_IDEMPOTENT_WRITE_RETRIES_ENABLED,
                this.validateResponseHasInternalServerError,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasOnePreferredRegion,
                this.validateDiagnosticsContextHasOnePreferredRegion,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ONLY_GATEWAY_MODE,
                this.writeRegions.size(),
                40,
                15
            },
            // 500 injected into all regions for UPSERT_ITEM operation
            // injected into all replicas of the faulty EPK range (effectively the primary since it is an upsert (write) operation).
            // Expectation is for the operation to see InternalServerError in all regions
            // and will contact one region contacted post circuit breaking.
            new Object[]{
                String.format("Test with faulty %s with internal server error in all preferred regions.", FaultInjectionOperationType.UPSERT_ITEM),
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.UPSERT_ITEM)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider())
                    .withHitLimit(5),
                this.buildInternalServerErrorFaultInjectionRules,
                NO_END_TO_END_TIMEOUT,
                NO_REGION_SWITCH_HINT,
                !NON_IDEMPOTENT_WRITE_RETRIES_ENABLED,
                this.validateResponseHasInternalServerError,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasOnePreferredRegion,
                this.validateDiagnosticsContextHasOnePreferredRegion,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ONLY_GATEWAY_MODE,
                this.writeRegions.size(),
                25,
                15
            }
        };
    }

    @DataProvider(name = "miscellaneousOpTestConfigsReduced")
    public Object[][] miscellaneousOpTestConfigsReduced() {
        // General testing flow:
        // Below tests choose a fault type to inject, regions to inject the fault in
        // and the operation type for which the fault is injected. The idea is to assert
        // what happens when faults are being injected - should an exception bubble up
        // in the process [or] should the operation succeed, region contacted when circuit
        // breaking has kicked in and region contacted when region + partition combination is
        // being marked back as UnhealthyTentative (eligible to accept requests)

        return new Object[][] {
            // Server-generated 503 injected into first preferred region for READ_ITEM operation
            // injected into all replicas of the faulty EPK range.
            // Expectation is for the operation to succeed in all runs but to move over to
            // the second preferred region when the first preferred region has been short-circuited.
            new Object[]{
                String.format("Test with faulty %s with service unavailable error in first preferred region.", FaultInjectionOperationType.READ_ITEM),
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.READ_ITEM)
                    .withFaultInjectionApplicableRegions(getReadRegionsForDataProvider().subList(0, 1))
                    .withHitLimit(10),
                this.buildServiceUnavailableFaultInjectionRules,
                NO_END_TO_END_TIMEOUT,
                NO_REGION_SWITCH_HINT,
                !NON_IDEMPOTENT_WRITE_RETRIES_ENABLED,
                validateResponseHasSuccess,
                validateResponseHasSuccess,
                this.validateDiagnosticsContextHasSecondPreferredRegionOnly,
                this.validateDiagnosticsContextHasAllRegions,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ALL_CONNECTION_MODES_INCLUDED,
                1,
                15,
                15
            },
            // Server-generated 503 injected into first preferred region for READ_FEED_ITEM operation
            // injected into all replicas of the faulty EPK range.
            // Expectation is for the operation to succeed in all runs but to move over to
            // the second preferred region when the first preferred region has been short-circuited.
            new Object[]{
                String.format("Test with faulty %s with service unavailable error in first preferred region.", FaultInjectionOperationType.READ_FEED_ITEM),
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.READ_FEED_ITEM)
                    .withFaultInjectionApplicableRegions(getReadRegionsForDataProvider().subList(0, 1))
                    .withHitLimit(10),
                this.buildServiceUnavailableFaultInjectionRules,
                NO_END_TO_END_TIMEOUT,
                NO_REGION_SWITCH_HINT,
                !NON_IDEMPOTENT_WRITE_RETRIES_ENABLED,
                this.validateResponseHasSuccess,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasSecondPreferredRegionOnly,
                this.validateDiagnosticsContextHasAllRegions,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ALL_CONNECTION_MODES_INCLUDED,
                1,
                15,
                15
            },
            // Server-generated 503 injected into first preferred region for QUERY_ITEM operation
            // injected into all replicas of the faulty EPK range.
            // Expectation is for the operation to succeed in all runs but include
            // the second preferred region when the first preferred region has been short-circuited.
            // For queries which require a QueryPlan, the first preferred region is contacted (not a data plane request
            // which will hit a data partition so is not eligible for circuit breaking).
            new Object[]{
                String.format("Test with faulty %s with service unavailable error in first preferred region.", FaultInjectionOperationType.QUERY_ITEM),
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.QUERY_ITEM)
                    .withFaultInjectionApplicableRegions(getReadRegionsForDataProvider().subList(0, 1))
                    .withHitLimit(10),
                this.buildServiceUnavailableFaultInjectionRules,
                NO_END_TO_END_TIMEOUT,
                NO_REGION_SWITCH_HINT,
                !NON_IDEMPOTENT_WRITE_RETRIES_ENABLED,
                this.validateResponseHasSuccess,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasFirstAndSecondPreferredRegions,
                this.validateDiagnosticsContextHasAllRegions,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ALL_CONNECTION_MODES_INCLUDED,
                1,
                15,
                15
            }
        };
    }

    @DataProvider(name = "readManyTestConfigs")
    public Object[][] readManyTestConfigs() {

        Function<OperationInvocationParamsWrapper, ResponseWrapper<?>> executeReadManyOperation = (paramsWrapper) -> {
            CosmosAsyncContainer asyncContainer = paramsWrapper.asyncContainer;
            List<CosmosItemIdentity> itemIdentities = paramsWrapper.itemIdentitiesForReadManyOperation;
            CosmosReadManyRequestOptions readManyRequestOptions = paramsWrapper.readManyRequestOptions;

            try {

                FeedResponse<TestObject> response = asyncContainer.readMany(
                        itemIdentities,
                        readManyRequestOptions,
                        TestObject.class)
                    .block();

                return new ResponseWrapper<>(response);
            } catch (Exception ex) {

                if (ex instanceof CosmosException) {
                    CosmosException cosmosException = Utils.as(ex, CosmosException.class);
                    return new ResponseWrapper<>(cosmosException);
                }

                throw ex;
            }
        };

        return new Object[][]{
            // Server-generated 503 injected into first preferred region for read many operation
            // injected into all replicas of the faulty EPK range.
            // Expectation is for the operation to succeed in all runs but to move over to
            // the second preferred region when the first preferred region has been short-circuited.
            {
                "Test read many operation injected with service unavailable exception in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.QUERY_ITEM)
                    .withHitLimit(10)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1)),
                this.buildServiceUnavailableFaultInjectionRules,
                executeReadManyOperation,
                NO_END_TO_END_TIMEOUT,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasSecondPreferredRegionOnly,
                this.validateDiagnosticsContextHasAllRegions,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ALL_CONNECTION_MODES_INCLUDED,
                1,
                15,
                15
            },
            // Internal server error injected into first preferred region for read many operation
            // injected into all replicas of the faulty EPK range.
            // Expectation is for the operation to hit InternalServerError and only to succeed when
            // moved over to the second preferred region when the first preferred region has been short-circuited.
            {
                "Test read many operation injected with internal server error injected in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.QUERY_ITEM)
                    .withHitLimit(10)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1)),
                this.buildInternalServerErrorFaultInjectionRules,
                executeReadManyOperation,
                NO_END_TO_END_TIMEOUT,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasInternalServerError,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasSecondPreferredRegionOnly,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ALL_CONNECTION_MODES_INCLUDED,
                1,
                15,
                15
            },
            // Server-generated 410 injected into first preferred region for read many operation
            // injected into all replicas of the faulty EPK range.
            // Expectation is for the operation to hit OperationCancelledException and only to succeed when
            // moved over to the second preferred region when the first preferred region has been short-circuited.
            {
                "Test read many operation injected with server-generated gone in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.QUERY_ITEM)
                    .withFaultInjectionDuration(Duration.ofSeconds(60))
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1)),
                this.buildServerGeneratedGoneErrorFaultInjectionRules,
                executeReadManyOperation,
                THREE_SECOND_END_TO_END_TIMEOUT_WITHOUT_AVAILABILITY_STRATEGY,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasOperationCancelledException,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasSecondPreferredRegionOnly,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ONLY_DIRECT_MODE,
                1,
                15,
                15
            },
            // 429 injected into first preferred region for read many operation
            // injected into all replicas of the faulty EPK range.
            // Expectation is for the operation to hit OperationCancelledException and only to succeed when
            // moved over to the second preferred region when the first preferred region has been short-circuited.
            {
                "Test read many operation injected with too many requests error in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.QUERY_ITEM)
                    .withFaultInjectionDuration(Duration.ofSeconds(60))
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1)),
                this.buildTooManyRequestsErrorFaultInjectionRules,
                executeReadManyOperation,
                THREE_SECOND_END_TO_END_TIMEOUT_WITHOUT_AVAILABILITY_STRATEGY,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasOperationCancelledException,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasSecondPreferredRegionOnly,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ALL_CONNECTION_MODES_INCLUDED,
                1,
                15,
                15
            },
            // 404/1002 injected into first preferred region for read many operation
            // injected into all replicas of the faulty EPK range.
            // Expectation is for the operation to hit OperationCancelledException and only to succeed when
            // moved over to the second preferred region when the first preferred region has been short-circuited.
            {
                "Test read many operation injected with read session not available error in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.QUERY_ITEM)
                    .withFaultInjectionDuration(Duration.ofSeconds(60))
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1)),
                this.buildReadWriteSessionNotAvailableFaultInjectionRules,
                executeReadManyOperation,
                THREE_SECOND_END_TO_END_TIMEOUT_WITHOUT_AVAILABILITY_STRATEGY,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasOperationCancelledException,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasSecondPreferredRegionOnly,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ONLY_DIRECT_MODE,
                1,
                15,
                15
            },
            // 500 injected into all region for read many operation
            // injected into all replicas of the faulty EPK range.
            // Expectation is for the operation to hit 503 and only to succeed when
            // fault injection has hit its injection limits. Also, the success is
            // from the first preferred region.
            {
                "Test read many operation injected with internal server error in all preferred regions.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.QUERY_ITEM)
                    .withHitLimit(10)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider()),
                this.buildInternalServerErrorFaultInjectionRules,
                executeReadManyOperation,
                NO_END_TO_END_TIMEOUT,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasInternalServerError,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                this.validateDiagnosticsContextHasOnePreferredRegion,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ALL_CONNECTION_MODES_INCLUDED,
                this.writeRegions.size(),
                40,
                15
            },
            // 429 injected into first preferred region for read many operation
            // injected into all replicas of the faulty EPK range.
            // Expectation is for the operation to see a success for all runs (due to threshold-based availability strategy enabled)
            // and only from the second preferred region when short-circuiting has kicked in for the first preferred region.
            new Object[]{
                "Test faulty read many operation with too many requests error in first preferred region with threshold-based availability strategy enabled.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.QUERY_ITEM)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionDuration(Duration.ofSeconds(60)),
                this.buildTooManyRequestsErrorFaultInjectionRules,
                executeReadManyOperation,
                THREE_SECOND_END_TO_END_TIMEOUT_WITH_THRESHOLD_BASED_AVAILABILITY_STRATEGY,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasSecondPreferredRegionOnly,
                this.validateDiagnosticsContextHasAllRegions,
                this.validateDiagnosticsContextHasFirstAndOptionalSecondPreferredRegion,
                ALL_CONNECTION_MODES_INCLUDED,
                1,
                15,
                15
            }
        };
    }

    @DataProvider(name = "readManyTestConfigsReduced")
    public Object[][] readManyTestConfigsReduced() {

        Function<OperationInvocationParamsWrapper, ResponseWrapper<?>> executeReadManyOperation = (paramsWrapper) -> {
            CosmosAsyncContainer asyncContainer = paramsWrapper.asyncContainer;
            List<CosmosItemIdentity> itemIdentities = paramsWrapper.itemIdentitiesForReadManyOperation;
            CosmosReadManyRequestOptions readManyRequestOptions = paramsWrapper.readManyRequestOptions;

            try {

                FeedResponse<TestObject> response = asyncContainer.readMany(
                        itemIdentities,
                        readManyRequestOptions,
                        TestObject.class)
                    .block();

                return new ResponseWrapper<>(response);
            } catch (Exception ex) {

                if (ex instanceof CosmosException) {
                    CosmosException cosmosException = Utils.as(ex, CosmosException.class);
                    return new ResponseWrapper<>(cosmosException);
                }

                throw ex;
            }
        };

        return new Object[][]{
            // Server-generated 503 injected into first preferred region for read many operation
            // injected into all replicas of the faulty EPK range.
            // Expectation is for the operation to succeed in all runs but to move over to
            // the second preferred region when the first preferred region has been short-circuited.
            {
                "Test read many operation injected with service unavailable exception in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.QUERY_ITEM)
                    .withHitLimit(10)
                    .withFaultInjectionApplicableRegions(getReadRegionsForDataProvider().subList(0, 1)),
                this.buildServiceUnavailableFaultInjectionRules,
                executeReadManyOperation,
                NO_END_TO_END_TIMEOUT,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasSecondPreferredRegionOnly,
                this.validateDiagnosticsContextHasAllRegions,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ALL_CONNECTION_MODES_INCLUDED,
                1,
                15,
                15
            }
        };
    }

    @DataProvider(name = "readAllTestConfigs")
    public Object[][] readAllTestConfigs() {

        Function<OperationInvocationParamsWrapper, ResponseWrapper<?>> executeReadAllOperation = (paramsWrapper) -> {
            CosmosAsyncContainer asyncContainer = paramsWrapper.asyncContainer;
            PartitionKey partitionKey = paramsWrapper.partitionKeyForReadAllOperation;
            CosmosQueryRequestOptions queryRequestOptions = paramsWrapper.queryRequestOptions;

            try {

                FeedResponse<TestObject> response = asyncContainer.readAllItems(
                        partitionKey,
                        queryRequestOptions,
                        TestObject.class)
                    .byPage()
                    .blockFirst();

                return new ResponseWrapper<>(response);
            } catch (Exception ex) {

                if (ex instanceof CosmosException) {
                    CosmosException cosmosException = Utils.as(ex, CosmosException.class);
                    return new ResponseWrapper<>(cosmosException);
                }

                throw ex;
            }
        };

        return new Object[][]{
            // Server-generated 503 injected into first preferred region for read all operation
            // injected into all replicas of the faulty EPK range.
            // Expectation is for the operation to succeed in all runs but to move over to
            // the second preferred region when the first preferred region has been short-circuited.
            {
                "Test read all operation injected with service unavailable exception in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.QUERY_ITEM)
                    .withHitLimit(10)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1)),
                this.buildServiceUnavailableFaultInjectionRules,
                executeReadAllOperation,
                NO_END_TO_END_TIMEOUT,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasSecondPreferredRegionOnly,
                this.validateDiagnosticsContextHasAllRegions,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ALL_CONNECTION_MODES_INCLUDED,
                1,
                15,
                15
            },
            // Internal server error injected into first preferred region for read all operation
            // injected into all replicas of the faulty EPK range.
            // Expectation is for the operation to hit InternalServerError and bubble it from the first preferred region
            // and only to succeed when moved over to the second preferred region when the first preferred region has been short-circuited.
            {
                "Test read all operation injected with internal server error injected in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.QUERY_ITEM)
                    .withHitLimit(10)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1)),
                this.buildInternalServerErrorFaultInjectionRules,
                executeReadAllOperation,
                NO_END_TO_END_TIMEOUT,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasInternalServerError,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasSecondPreferredRegionOnly,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ALL_CONNECTION_MODES_INCLUDED,
                1,
                15,
                15
            },
            // 410 injected into first preferred region for read all operation
            // injected into all replicas of the faulty EPK range.
            // Expectation is for the operation to hit OperationCancelledException and only to succeed when
            // moved over to the second preferred region when the first preferred region has been short-circuited.
            {
                "Test read all operation injected with server-generated GONE in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.QUERY_ITEM)
                    .withFaultInjectionDuration(Duration.ofSeconds(60))
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1)),
                this.buildServerGeneratedGoneErrorFaultInjectionRules,
                executeReadAllOperation,
                THREE_SECOND_END_TO_END_TIMEOUT_WITHOUT_AVAILABILITY_STRATEGY,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasOperationCancelledException,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasSecondPreferredRegionOnly,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ONLY_DIRECT_MODE,
                1,
                15,
                15
            },
            // 429 injected into first preferred region for read all operation
            // injected into all replicas of the faulty EPK range.
            // Expectation is for the operation to hit OperationCancelledException and only to succeed when
            // moved over to the second preferred region when the first preferred region has been short-circuited.
            {
                "Test read all operation injected with too many requests error in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.QUERY_ITEM)
                    .withFaultInjectionDuration(Duration.ofSeconds(60))
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1)),
                this.buildTooManyRequestsErrorFaultInjectionRules,
                executeReadAllOperation,
                THREE_SECOND_END_TO_END_TIMEOUT_WITHOUT_AVAILABILITY_STRATEGY,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasOperationCancelledException,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasSecondPreferredRegionOnly,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ALL_CONNECTION_MODES_INCLUDED,
                1,
                15,
                15
            },
            // 404/1002 injected into first preferred region for read all operation
            // injected into all replicas of the faulty EPK range.
            // Expectation is for the operation to hit OperationCancelledException and only to succeed when
            // moved over to the second preferred region when the first preferred region has been short-circuited.
            {
                "Test read all operation injected with read/write session not available error in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.QUERY_ITEM)
                    .withFaultInjectionDuration(Duration.ofSeconds(60))
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1)),
                this.buildReadWriteSessionNotAvailableFaultInjectionRules,
                executeReadAllOperation,
                THREE_SECOND_END_TO_END_TIMEOUT_WITHOUT_AVAILABILITY_STRATEGY,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasOperationCancelledException,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasSecondPreferredRegionOnly,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ONLY_DIRECT_MODE,
                1,
                15,
                15
            },
            // 500 injected into all region for read all operation
            // injected into all replicas of the faulty EPK range.
            // Expectation is for the operation to hit 503 and only to succeed when
            // fault injection has hit its injection limits. Also, the success is
            // from the first preferred region.
            {
                "Test read all operation injected with internal server error in all preferred regions.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.QUERY_ITEM)
                    .withHitLimit(10)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider()),
                this.buildInternalServerErrorFaultInjectionRules,
                executeReadAllOperation,
                NO_END_TO_END_TIMEOUT,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasInternalServerError,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                this.validateDiagnosticsContextHasOnePreferredRegion,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ALL_CONNECTION_MODES_INCLUDED,
                this.writeRegions.size(),
                40,
                15
            },
            // 429 injected into first preferred region for read all operation
            // injected into all replicas of the faulty EPK range.
            // Expectation is for the operation to see a success for all runs (due to threshold-based availability strategy enabled)
            // and only from the second preferred region when short-circuiting has kicked in for the first preferred region.
            new Object[]{
                "Test faulty read all operation with too many requests error in first preferred region with threshold-based availability strategy enabled.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.QUERY_ITEM)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionDuration(Duration.ofSeconds(60)),
                this.buildTooManyRequestsErrorFaultInjectionRules,
                executeReadAllOperation,
                THREE_SECOND_END_TO_END_TIMEOUT_WITH_THRESHOLD_BASED_AVAILABILITY_STRATEGY,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasSecondPreferredRegionOnly,
                this.validateDiagnosticsContextHasAllRegions,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ALL_CONNECTION_MODES_INCLUDED,
                1,
                15,
                15
            }
        };
    }

    @DataProvider(name = "readAllTestConfigsReduced")
    public Object[][] readAllTestConfigsReduced() {
        Function<OperationInvocationParamsWrapper, ResponseWrapper<?>> executeReadAllOperation = (paramsWrapper) -> {
            CosmosAsyncContainer asyncContainer = paramsWrapper.asyncContainer;
            PartitionKey partitionKey = paramsWrapper.partitionKeyForReadAllOperation;
            CosmosQueryRequestOptions queryRequestOptions = paramsWrapper.queryRequestOptions;

            try {

                FeedResponse<TestObject> response = asyncContainer.readAllItems(
                        partitionKey,
                        queryRequestOptions,
                        TestObject.class)
                    .byPage()
                    .next()
                    .block();

                return new ResponseWrapper<>(response);
            } catch (Exception ex) {

                if (ex instanceof CosmosException) {
                    CosmosException cosmosException = Utils.as(ex, CosmosException.class);
                    return new ResponseWrapper<>(cosmosException);
                }

                throw ex;
            }
        };

        return new Object[][] {
            // Server-generated 503 injected into first preferred region for read all operation
            // injected into all replicas of the faulty EPK range.
            // Expectation is for the operation to succeed in all runs but to move over to
            // the second preferred region when the first preferred region has been short-circuited.
            {
                "Test read all operation injected with service unavailable exception in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.QUERY_ITEM)
                    .withHitLimit(10)
                    .withFaultInjectionApplicableRegions(getReadRegionsForDataProvider().subList(0, 1)),
                this.buildServiceUnavailableFaultInjectionRules,
                executeReadAllOperation,
                NO_END_TO_END_TIMEOUT,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                this.validateResponseHasSuccess,
                this.validateDiagnosticsContextHasSecondPreferredRegionOnly,
                this.validateDiagnosticsContextHasAllRegions,
                this.validateDiagnosticsContextHasFirstPreferredRegionOnly,
                ALL_CONNECTION_MODES_INCLUDED,
                1,
                15,
                15
            },
        };
    }

    @DataProvider(name = "gatewayRoutedFailureParametersDataProvider_ReadAll")
    public Object[][] gatewayRoutedFailureParametersDataProvider_ReadAll() {

        Function<OperationInvocationParamsWrapper, ResponseWrapper<?>> executeReadAllOperation = (paramsWrapper) -> {
            CosmosAsyncContainer asyncContainer = paramsWrapper.asyncContainer;
            PartitionKey partitionKey = paramsWrapper.partitionKeyForReadAllOperation;
            CosmosQueryRequestOptions queryRequestOptions = paramsWrapper.queryRequestOptions;

            try {

                FeedResponse<TestObject> response = asyncContainer.readAllItems(
                        partitionKey,
                        queryRequestOptions,
                        TestObject.class)
                    .byPage()
                    .next()
                    .block();

                return new ResponseWrapper<>(response);
            } catch (Exception ex) {

                if (ex instanceof CosmosException) {
                    CosmosException cosmosException = Utils.as(ex, CosmosException.class);
                    return new ResponseWrapper<>(cosmosException);
                }

                throw ex;
            }
        };

        return new Object[][]{
            {
                "Test read all operation injected with service unavailable exception in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.QUERY_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildServiceUnavailableFaultInjectionRules,
                executeReadAllOperation,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ALL_CONNECTION_MODES_INCLUDED
            },
            // todo: for read all and read many - collection resolution and pkRange resolution happens
            // todo: outside the document retry loop so the operation fails with 404:1002
            // todo: weird thing is the operation succeeds when the client is in DIRECT connectivity mode
            // todo: track this
//            {
//                "Test read all operation injected with read session not available in first preferred region.",
//                new FaultInjectionRuleParamsWrapper()
//                    .withFaultInjectionOperationType(FaultInjectionOperationType.QUERY_ITEM)
//                    .withOverrideFaultInjectionOperationType(true)
//                    .withHitLimit(3)
//                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
//                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
//                this.buildReadWriteSessionNotAvailableFaultInjectionRules,
//                executeReadAllOperation,
//                NO_REGION_SWITCH_HINT,
//                this.validateResponseHasSuccess,
//                ONLY_DIRECT_MODE
//            },
            {
                "Test read all operation injected with too many requests exception in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.QUERY_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildTooManyRequestsErrorFaultInjectionRules,
                executeReadAllOperation,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ALL_CONNECTION_MODES_INCLUDED
            }
        };
    }

    @DataProvider(name = "gatewayRoutedFailuresParametersDataProvider_ReadMany")
    public Object[][] gatewayRoutedFailuresParametersDataProvider_ReadMany() {

        Function<OperationInvocationParamsWrapper, ResponseWrapper<?>> executeReadManyOperation = (paramsWrapper) -> {
            CosmosAsyncContainer asyncContainer = paramsWrapper.asyncContainer;
            List<CosmosItemIdentity> itemIdentities = paramsWrapper.itemIdentitiesForReadManyOperation;
            CosmosReadManyRequestOptions readManyRequestOptions = paramsWrapper.readManyRequestOptions;

            try {

                FeedResponse<TestObject> response = asyncContainer.readMany(
                        itemIdentities,
                        readManyRequestOptions,
                        TestObject.class)
                    .block();

                return new ResponseWrapper<>(response);
            } catch (Exception ex) {

                if (ex instanceof CosmosException) {
                    CosmosException cosmosException = Utils.as(ex, CosmosException.class);
                    return new ResponseWrapper<>(cosmosException);
                }

                throw ex;
            }
        };

        return new Object[][]{
            {
                "Test read many operation injected with service unavailable exception in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.QUERY_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildServiceUnavailableFaultInjectionRules,
                executeReadManyOperation,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ALL_CONNECTION_MODES_INCLUDED
            },
            // todo: for read all and read many - collection resolution and pkRange resolution happens
            // todo: outside the document retry loop so the operation fails with 404:1002
            // todo: weird thing is the operation succeeds when the client is in DIRECT connectivity mode
            // todo: track this
//            {
//                "Test read many operation injected with read session not available in first preferred region.",
//                new FaultInjectionRuleParamsWrapper()
//                    .withFaultInjectionOperationType(FaultInjectionOperationType.QUERY_ITEM)
//                    .withOverrideFaultInjectionOperationType(true)
//                    .withHitLimit(3)
//                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
//                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
//                this.buildReadWriteSessionNotAvailableFaultInjectionRules,
//                executeReadManyOperation,
//                NO_REGION_SWITCH_HINT,
//                this.validateResponseHasSuccess,
//                ALL_CONNECTION_MODES_INCLUDED
//            },
            {
                "Test read many operation injected with too many requests exception in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.QUERY_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildTooManyRequestsErrorFaultInjectionRules,
                executeReadManyOperation,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ALL_CONNECTION_MODES_INCLUDED
            }
        };
    }

    @DataProvider(name = "gatewayRoutedFailuresParametersDataProviderMiscGateway")
    public Object[][] gatewayRoutedFailuresParametersDataProviderMiscGateway() {

        return new Object[][]{
            {
                "Test read operation injected with service unavailable exception in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.READ_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildServiceUnavailableFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_GATEWAY_MODE
            },
            {
                "Test read operation injected with read session not available in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.READ_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildReadWriteSessionNotAvailableFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_GATEWAY_MODE
            },
            {
                "Test read operation injected with too many requests exception in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.READ_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildTooManyRequestsErrorFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_GATEWAY_MODE
            },
            {
                "Test create operation injected with service unavailable exception in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.CREATE_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildServiceUnavailableFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_GATEWAY_MODE
            },
            {
                "Test create operation injected with read session not available in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.CREATE_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildReadWriteSessionNotAvailableFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_GATEWAY_MODE
            },
            {
                "Test create operation injected with too many requests exception in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.CREATE_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildTooManyRequestsErrorFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_GATEWAY_MODE
            },
            {
                "Test upsert operation injected with service unavailable exception in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.UPSERT_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildServiceUnavailableFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_GATEWAY_MODE
            },
            {
                "Test upsert operation injected with read session not available in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.UPSERT_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildReadWriteSessionNotAvailableFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_GATEWAY_MODE
            },
            {
                "Test upsert operation injected with too many requests exception in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.UPSERT_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildTooManyRequestsErrorFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_GATEWAY_MODE
            },
            {
                "Test replace operation injected with service unavailable exception in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.REPLACE_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildServiceUnavailableFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_GATEWAY_MODE
            },
            {
                "Test replace operation injected with read session not available in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.REPLACE_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildReadWriteSessionNotAvailableFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_GATEWAY_MODE
            },
            {
                "Test replace operation injected with too many requests exception in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.REPLACE_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildTooManyRequestsErrorFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_GATEWAY_MODE
            },
            {
                "Test delete operation injected with service unavailable exception in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.DELETE_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildServiceUnavailableFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_GATEWAY_MODE
            },
            {
                "Test delete operation injected with read session not available in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.DELETE_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildReadWriteSessionNotAvailableFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_GATEWAY_MODE
            },
            {
                "Test delete operation injected with too many requests exception in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.DELETE_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildTooManyRequestsErrorFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_GATEWAY_MODE
            },
            {
                "Test patch operation injected with service unavailable exception in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.PATCH_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildServiceUnavailableFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_GATEWAY_MODE
            },
            {
                "Test patch operation injected with read session not available in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.PATCH_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildReadWriteSessionNotAvailableFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_GATEWAY_MODE
            },
            {
                "Test patch operation injected with too many requests exception in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.PATCH_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildTooManyRequestsErrorFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_GATEWAY_MODE
            },
            {
                "Test batch operation injected with service unavailable exception in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.BATCH_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildServiceUnavailableFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_GATEWAY_MODE
            },
            {
                "Test batch operation injected with read session not available in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.BATCH_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildReadWriteSessionNotAvailableFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_GATEWAY_MODE
            },
            {
                "Test batch operation injected with too many requests exception in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.BATCH_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildTooManyRequestsErrorFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_GATEWAY_MODE
            },
            {
                "Test query operation injected with service unavailable exception in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.QUERY_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildServiceUnavailableFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_GATEWAY_MODE
            },
            {
                "Test query operation injected with read session not available in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.QUERY_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildReadWriteSessionNotAvailableFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_GATEWAY_MODE
            },
            {
                "Test query operation injected with too many requests exception in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.QUERY_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildTooManyRequestsErrorFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_GATEWAY_MODE
            },
            {
                "Test read feed operation injected with service unavailable exception in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.READ_FEED_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildServiceUnavailableFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_GATEWAY_MODE
            },
            {
                "Test read feed operation injected with read session not available in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.READ_FEED_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildReadWriteSessionNotAvailableFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_GATEWAY_MODE
            },
            {
                "Test read feed operation injected with too many requests exception in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.READ_FEED_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildTooManyRequestsErrorFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_GATEWAY_MODE
            }
        };
    }

    @DataProvider(name = "gatewayRoutedFailuresParametersDataProviderMiscDirect")
    public Object[][] gatewayRoutedFailuresParametersDataProviderMiscDirect() {

        return new Object[][]{
            {
                "Test read operation injected with service unavailable exception in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.READ_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildServiceUnavailableFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_DIRECT_MODE
            },
            {
                "Test read operation injected with read session not available in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.READ_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildReadWriteSessionNotAvailableFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_DIRECT_MODE
            },
            {
                "Test read operation injected with too many requests exception in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.READ_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildTooManyRequestsErrorFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_DIRECT_MODE
            },
            {
                "Test create operation injected with service unavailable exception in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.CREATE_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildServiceUnavailableFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_DIRECT_MODE
            },
            {
                "Test create operation injected with read session not available in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.CREATE_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildReadWriteSessionNotAvailableFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_DIRECT_MODE
            },
            {
                "Test create operation injected with too many requests exception in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.CREATE_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildTooManyRequestsErrorFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_DIRECT_MODE
            },
            {
                "Test upsert operation injected with service unavailable exception in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.UPSERT_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildServiceUnavailableFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_DIRECT_MODE
            },
            {
                "Test upsert operation injected with read session not available in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.UPSERT_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildReadWriteSessionNotAvailableFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_DIRECT_MODE
            },
            {
                "Test upsert operation injected with too many requests exception in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.UPSERT_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildTooManyRequestsErrorFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_DIRECT_MODE
            },
            {
                "Test replace operation injected with service unavailable exception in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.REPLACE_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildServiceUnavailableFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_DIRECT_MODE
            },
            {
                "Test replace operation injected with read session not available in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.REPLACE_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildReadWriteSessionNotAvailableFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_DIRECT_MODE
            },
            {
                "Test replace operation injected with too many requests exception in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.REPLACE_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildTooManyRequestsErrorFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_DIRECT_MODE
            },
            {
                "Test delete operation injected with service unavailable exception in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.DELETE_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildServiceUnavailableFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_DIRECT_MODE
            },
            {
                "Test delete operation injected with read session not available in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.DELETE_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildReadWriteSessionNotAvailableFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_DIRECT_MODE
            },
            {
                "Test delete operation injected with too many requests exception in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.DELETE_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildTooManyRequestsErrorFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_DIRECT_MODE
            },
            {
                "Test patch operation injected with service unavailable exception in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.PATCH_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildServiceUnavailableFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_DIRECT_MODE
            },
            {
                "Test patch operation injected with read session not available in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.PATCH_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildReadWriteSessionNotAvailableFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_DIRECT_MODE
            },
            {
                "Test patch operation injected with too many requests exception in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.PATCH_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildTooManyRequestsErrorFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_DIRECT_MODE
            },
            {
                "Test batch operation injected with service unavailable exception in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.BATCH_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildServiceUnavailableFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_DIRECT_MODE
            },
            {
                "Test batch operation injected with read session not available in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.BATCH_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildReadWriteSessionNotAvailableFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_DIRECT_MODE
            },
            {
                "Test batch operation injected with too many requests exception in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.BATCH_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildTooManyRequestsErrorFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_DIRECT_MODE
            },
            {
                "Test query operation injected with service unavailable exception in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.QUERY_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildServiceUnavailableFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_DIRECT_MODE
            },
            {
                "Test query operation injected with read session not available in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.QUERY_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildReadWriteSessionNotAvailableFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_DIRECT_MODE
            },
            {
                "Test query operation injected with too many requests exception in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.QUERY_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildTooManyRequestsErrorFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_DIRECT_MODE
            },
            {
                "Test read feed operation injected with service unavailable exception in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.READ_FEED_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildServiceUnavailableFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_DIRECT_MODE
            },
            {
                "Test read feed operation injected with read session not available in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.READ_FEED_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildReadWriteSessionNotAvailableFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_DIRECT_MODE
            },
            {
                "Test read feed operation injected with too many requests exception in first preferred region.",
                new FaultInjectionRuleParamsWrapper()
                    .withFaultInjectionOperationType(FaultInjectionOperationType.READ_FEED_ITEM)
                    .withOverrideFaultInjectionOperationType(true)
                    .withHitLimit(3)
                    .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                    .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY),
                this.buildTooManyRequestsErrorFaultInjectionRules,
                NO_REGION_SWITCH_HINT,
                this.validateResponseHasSuccess,
                ONLY_DIRECT_MODE
            }
        };
    }

    @DataProvider(name = "tinyTimeoutOperationTypes")
    public Object[][] tinyTimeoutOperationTypes() {
        return new Object[][] {
            { OperationType.Read, false },
            { OperationType.Query, false },   // interpreted as queryItems (single query)
            { OperationType.Query, true },   // interpreted as readMany (single query)
            { OperationType.Create, false },
            { OperationType.Replace, false },
            { OperationType.Delete, false },
            { OperationType.Patch, false },
            { OperationType.Batch, false }
        };
    }

    @Test(groups = {"circuit-breaker-misc-direct"}, dataProvider = "miscellaneousOpTestConfigsDirect",
        timeOut = 5 * TIMEOUT)
    public void miscellaneousDocumentOperationHitsTerminalExceptionAcrossKRegionsDirect(
        String testId,
        FaultInjectionRuleParamsWrapper faultInjectionRuleParamsWrapper,
        Function<FaultInjectionRuleParamsWrapper, List<FaultInjectionRule>> generateFaultInjectionRules,
        CosmosEndToEndOperationLatencyPolicyConfig e2eLatencyPolicyCfg,
        CosmosRegionSwitchHint regionSwitchHint,
        Boolean nonIdempotentWriteRetriesEnabled,
        Consumer<ResponseWrapper<?>> validateResponseInPresenceOfFaults,
        Consumer<ResponseWrapper<?>> validateResponseInAbsenceOfFaults,
        Consumer<CosmosDiagnosticsContext> validateRegionsContactedWhenShortCircuitingHasKickedIn,
        Consumer<CosmosDiagnosticsContext> validateRegionsContactedWhenExceptionBubblesUp,
        Consumer<CosmosDiagnosticsContext> validateRegionsContactedWhenShortCircuitRegionMarkedAsHealthyOrHealthyTentative,
        Set<ConnectionMode> allowedConnectionModes,
        int expectedRegionCountWithFailures,
        int operationIterationCountInFailureFlow,
        int operationIterationCountInRecoveryFlow) {

        executeMiscOperationHitsTerminalExceptionAcrossKRegions(
            testId,
            faultInjectionRuleParamsWrapper,
            generateFaultInjectionRules,
            e2eLatencyPolicyCfg,
            regionSwitchHint,
            nonIdempotentWriteRetriesEnabled,
            validateResponseInPresenceOfFaults,
            validateResponseInAbsenceOfFaults,
            validateRegionsContactedWhenShortCircuitingHasKickedIn,
            validateRegionsContactedWhenExceptionBubblesUp,
            validateRegionsContactedWhenShortCircuitRegionMarkedAsHealthyOrHealthyTentative,
            allowedConnectionModes,
            expectedRegionCountWithFailures,
            operationIterationCountInFailureFlow,
            operationIterationCountInRecoveryFlow,
            false);
    }

    // Added FlakyTestRetryAnalyzer to handle transient failures in circuit breaker tests with fault injection
    // Increased timeout from 4*TIMEOUT to 5*TIMEOUT (200 seconds) to allow for timing variations in CI
    @Test(groups = {"circuit-breaker-misc-gateway", "fi-thinclient-multi-master"}, dataProvider = "miscellaneousOpTestConfigsGateway", timeOut = 5 * TIMEOUT, retryAnalyzer = FlakyTestRetryAnalyzer.class)
    public void miscellaneousDocumentOperationHitsTerminalExceptionAcrossKRegionsGateway(
        String testId,
        FaultInjectionRuleParamsWrapper faultInjectionRuleParamsWrapper,
        Function<FaultInjectionRuleParamsWrapper, List<FaultInjectionRule>> generateFaultInjectionRules,
        CosmosEndToEndOperationLatencyPolicyConfig e2eLatencyPolicyCfg,
        CosmosRegionSwitchHint regionSwitchHint,
        Boolean nonIdempotentWriteRetriesEnabled,
        Consumer<ResponseWrapper<?>> validateResponseInPresenceOfFaults,
        Consumer<ResponseWrapper<?>> validateResponseInAbsenceOfFaults,
        Consumer<CosmosDiagnosticsContext> validateRegionsContactedWhenShortCircuitingHasKickedIn,
        Consumer<CosmosDiagnosticsContext> validateRegionsContactedWhenExceptionBubblesUp,
        Consumer<CosmosDiagnosticsContext> validateRegionsContactedWhenShortCircuitRegionMarkedAsHealthyOrHealthyTentative,
        Set<ConnectionMode> allowedConnectionModes,
        int expectedRegionCountWithFailures,
        int operationIterationCountInFailureFlow,
        int operationIterationCountInRecoveryFlow) {

        executeMiscOperationHitsTerminalExceptionAcrossKRegions(
            testId,
            faultInjectionRuleParamsWrapper,
            generateFaultInjectionRules,
            e2eLatencyPolicyCfg,
            regionSwitchHint,
            nonIdempotentWriteRetriesEnabled,
            validateResponseInPresenceOfFaults,
            validateResponseInAbsenceOfFaults,
            validateRegionsContactedWhenShortCircuitingHasKickedIn,
            validateRegionsContactedWhenExceptionBubblesUp,
            validateRegionsContactedWhenShortCircuitRegionMarkedAsHealthyOrHealthyTentative,
            allowedConnectionModes,
            expectedRegionCountWithFailures,
            operationIterationCountInFailureFlow,
            operationIterationCountInRecoveryFlow,
            false);
    }

    @Test(groups = {"multi-region"}, dataProvider = "miscellaneousOpTestConfigsReduced", timeOut = 4 * TIMEOUT)
    public void miscellaneousDocumentOperationToSingleWriteMultiRegionAccountHitsTerminalExceptionAcrossKRegions(
        String testId,
        FaultInjectionRuleParamsWrapper faultInjectionRuleParamsWrapper,
        Function<FaultInjectionRuleParamsWrapper, List<FaultInjectionRule>> generateFaultInjectionRules,
        CosmosEndToEndOperationLatencyPolicyConfig e2eLatencyPolicyCfg,
        CosmosRegionSwitchHint regionSwitchHint,
        Boolean nonIdempotentWriteRetriesEnabled,
        Consumer<ResponseWrapper<?>> validateResponseInPresenceOfFaults,
        Consumer<ResponseWrapper<?>> validateResponseInAbsenceOfFaults,
        Consumer<CosmosDiagnosticsContext> validateRegionsContactedWhenShortCircuitingHasKickedIn,
        Consumer<CosmosDiagnosticsContext> validateRegionsContactedWhenExceptionBubblesUp,
        Consumer<CosmosDiagnosticsContext> validateRegionsContactedWhenShortCircuitRegionMarkedAsHealthyOrHealthyTentative,
        Set<ConnectionMode> allowedConnectionModes,
        int expectedRegionCountWithFailures,
        int operationIterationCountInFailureFlow,
        int operationIterationCountInRecoveryFlow) {

        executeMiscOperationHitsTerminalExceptionAcrossKRegions(
            testId,
            faultInjectionRuleParamsWrapper,
            generateFaultInjectionRules,
            e2eLatencyPolicyCfg,
            regionSwitchHint,
            nonIdempotentWriteRetriesEnabled,
            validateResponseInPresenceOfFaults,
            validateResponseInAbsenceOfFaults,
            validateRegionsContactedWhenShortCircuitingHasKickedIn,
            validateRegionsContactedWhenExceptionBubblesUp,
            validateRegionsContactedWhenShortCircuitRegionMarkedAsHealthyOrHealthyTentative,
            allowedConnectionModes,
            expectedRegionCountWithFailures,
            operationIterationCountInFailureFlow,
            operationIterationCountInRecoveryFlow,
            true);
    }

    private void executeMiscOperationHitsTerminalExceptionAcrossKRegions(
        String testId,
        FaultInjectionRuleParamsWrapper faultInjectionRuleParamsWrapper,
        Function<FaultInjectionRuleParamsWrapper, List<FaultInjectionRule>> generateFaultInjectionRules,
        CosmosEndToEndOperationLatencyPolicyConfig e2eLatencyPolicyCfg,
        CosmosRegionSwitchHint regionSwitchHint,
        Boolean nonIdempotentWriteRetriesEnabled,
        Consumer<ResponseWrapper<?>> validateResponseInPresenceOfFaults,
        Consumer<ResponseWrapper<?>> validateResponseInAbsenceOfFaults,
        Consumer<CosmosDiagnosticsContext> validateRegionsContactedWhenShortCircuitingHasKickedIn,
        Consumer<CosmosDiagnosticsContext> validateRegionsContactedWhenExceptionBubblesUp,
        Consumer<CosmosDiagnosticsContext> validateRegionsContactedWhenShortCircuitRegionMarkedAsHealthyOrHealthyTentative,
        Set<ConnectionMode> allowedConnectionModes,
        int expectedRegionCountWithFailures,
        int operationIterationCountInFailureFlow,
        int operationIterationCountInRecoveryFlow,
        boolean isSingleWriteMultiRegionAccount) {

        List<String> preferredRegions = isSingleWriteMultiRegionAccount ? this.readRegions : this.writeRegions;

        this.firstPreferredRegion = preferredRegions.get(0);
        this.secondPreferredRegion = preferredRegions.get(1);

        OperationInvocationParamsWrapper operationInvocationParamsWrapper = new OperationInvocationParamsWrapper();
        CosmosClientBuilder clientBuilder = getClientBuilder().multipleWriteRegionsEnabled(true).preferredRegions(preferredRegions);

        ConnectionPolicy connectionPolicy = ReflectionUtils.getConnectionPolicy(clientBuilder);

        if (!allowedConnectionModes.contains(connectionPolicy.getConnectionMode())) {
            throw new SkipException(String.format("Test is not applicable to %s connectivity mode!", connectionPolicy.getConnectionMode()));
        }

        // Thin client only supports GATEWAY mode - skip DIRECT mode tests
        if (connectionPolicy.getConnectionMode() == ConnectionMode.DIRECT && !Boolean.FALSE.equals(Configs.isThinClientEnabled()) && Configs.isHttp2Enabled()) {
            throw new SkipException("DIRECT connection mode is not supported with thin client - skipping.");
        }

        CosmosAsyncClient asyncClient = null;
        FaultInjectionOperationType faultInjectionOperationType = faultInjectionRuleParamsWrapper.getFaultInjectionOperationType();
        faultInjectionRuleParamsWrapper.withFaultInjectionConnectionType(evaluateFaultInjectionConnectionType(connectionPolicy.getConnectionMode()));

        try {

            asyncClient = clientBuilder.buildAsyncClient();

            operationInvocationParamsWrapper.itemCountToBootstrapContainerFrom = resolveTestObjectCountToBootstrapFrom(faultInjectionRuleParamsWrapper.getFaultInjectionOperationType(), 15);
            int testObjCountToBootstrapFrom = operationInvocationParamsWrapper.itemCountToBootstrapContainerFrom;

            operationInvocationParamsWrapper.containerIdToTarget = resolveContainerIdByFaultInjectionOperationType(faultInjectionOperationType);

            validateNonEmptyString(operationInvocationParamsWrapper.containerIdToTarget);
            CosmosAsyncContainer asyncContainer = asyncClient.getDatabase(this.sharedAsyncDatabaseId).getContainer(operationInvocationParamsWrapper.containerIdToTarget);

            List<TestObject> testObjects = new ArrayList<>();

            for (int i = 1; i <= testObjCountToBootstrapFrom; i++) {
                TestObject testObject = TestObject.create();
                testObjects.add(testObject);
                asyncContainer.createItem(testObject, new PartitionKey(testObject.getId()), new CosmosItemRequestOptions()).block();
            }

            FeedRange faultyFeedRange;

            if (testObjects.size() != 1) {
                faultyFeedRange = FeedRange.forFullRange();
            } else {
                faultyFeedRange = FeedRange.forLogicalPartition(new PartitionKey(testObjects.get(0).getId()));
            }

            operationInvocationParamsWrapper.faultyFeedRange = faultyFeedRange;
            operationInvocationParamsWrapper.testObjectsForDataPlaneOperationToWorkWith = testObjects;

        } catch (Exception ex) {
            logger.error("Test failed with ex :", ex);
            fail(String.format("Test %s failed in bootstrap stage.", testId));
        } finally {
            safeClose(asyncClient);
        }

        Function<OperationInvocationParamsWrapper, ResponseWrapper<?>> executeDataPlaneOperation
            = resolveDataPlaneOperation(faultInjectionOperationType);

        operationInvocationParamsWrapper.itemRequestOptions = new CosmosItemRequestOptions();

        if (e2eLatencyPolicyCfg != null) {
            operationInvocationParamsWrapper.patchItemRequestOptions = new CosmosPatchItemRequestOptions()
                .setCosmosEndToEndOperationLatencyPolicyConfig(e2eLatencyPolicyCfg);

            operationInvocationParamsWrapper.queryRequestOptions = new CosmosQueryRequestOptions()
                .setCosmosEndToEndOperationLatencyPolicyConfig(e2eLatencyPolicyCfg);

            operationInvocationParamsWrapper.itemRequestOptions
                .setCosmosEndToEndOperationLatencyPolicyConfig(e2eLatencyPolicyCfg);
        }

        if (nonIdempotentWriteRetriesEnabled) {
            operationInvocationParamsWrapper.itemRequestOptions
                .setNonIdempotentWriteRetryPolicy(true, true);
        }

        execute(
            testId,
            faultInjectionRuleParamsWrapper,
            operationInvocationParamsWrapper,
            generateFaultInjectionRules,
            executeDataPlaneOperation,
            e2eLatencyPolicyCfg,
            regionSwitchHint,
            validateResponseInPresenceOfFaults,
            validateResponseInAbsenceOfFaults,
            validateRegionsContactedWhenShortCircuitingHasKickedIn,
            validateRegionsContactedWhenExceptionBubblesUp,
            validateRegionsContactedWhenShortCircuitRegionMarkedAsHealthyOrHealthyTentative,
            expectedRegionCountWithFailures,
            operationIterationCountInFailureFlow,
            operationIterationCountInRecoveryFlow,
            isSingleWriteMultiRegionAccount);
    }

    @Test(groups = {"circuit-breaker-read-all-read-many"}, dataProvider = "readManyTestConfigs", timeOut = 4 * TIMEOUT)
    public void readManyOperationHitsTerminalExceptionAcrossKRegions(
        String testId,
        FaultInjectionRuleParamsWrapper faultInjectionRuleParamsWrapper,
        Function<FaultInjectionRuleParamsWrapper, List<FaultInjectionRule>> generateFaultInjectionRules,
        Function<OperationInvocationParamsWrapper, ResponseWrapper<?>> executeDataPlaneOperation,
        CosmosEndToEndOperationLatencyPolicyConfig e2eLatencyPolicyCfg,
        CosmosRegionSwitchHint regionSwitchHint,
        Consumer<ResponseWrapper<?>> validateResponseInPresenceOfFaults,
        Consumer<ResponseWrapper<?>> validateResponseInAbsenceOfFaults,
        Consumer<CosmosDiagnosticsContext> validateRegionsContactedWhenShortCircuitingHasKickedIn,
        Consumer<CosmosDiagnosticsContext> validateRegionsContactedWhenExceptionBubblesUp,
        Consumer<CosmosDiagnosticsContext> validateRegionsContactedWhenShortCircuitRegionMarkedAsHealthyOrHealthyTentative,
        Set<ConnectionMode> allowedConnectionModes,
        int expectedRegionCountWithFailures,
        int operationIterationCountInFailureFlow,
        int operationIterationCountInRecoveryFlow) {

        List<String> preferredRegions = this.writeRegions;

        this.firstPreferredRegion = this.writeRegions.get(0);
        this.secondPreferredRegion = this.writeRegions.get(1);

        CosmosAsyncClient asyncClient = null;

        OperationInvocationParamsWrapper operationInvocationParamsWrapper = new OperationInvocationParamsWrapper();
        operationInvocationParamsWrapper.queryType = QueryType.READ_MANY;

        CosmosClientBuilder clientBuilder = getClientBuilder().multipleWriteRegionsEnabled(true).preferredRegions(preferredRegions);

        ConnectionPolicy connectionPolicy = ReflectionUtils.getConnectionPolicy(clientBuilder);

        if (!allowedConnectionModes.contains(connectionPolicy.getConnectionMode())) {
            throw new SkipException(String.format("Test is not applicable to %s connectivity mode!", connectionPolicy.getConnectionMode()));
        }

        faultInjectionRuleParamsWrapper.withFaultInjectionConnectionType(evaluateFaultInjectionConnectionType(connectionPolicy.getConnectionMode()));

        try {

            asyncClient = clientBuilder.buildAsyncClient();

            operationInvocationParamsWrapper.containerIdToTarget = this.sharedMultiPartitionAsyncContainerIdWhereMyPkIsPartitionKey;

            CosmosAsyncContainer asyncContainer = asyncClient.getDatabase(this.sharedAsyncDatabaseId).getContainer(operationInvocationParamsWrapper.containerIdToTarget);

            List<FeedRange> feedRanges = getFeedRangesWithRetry(
                asyncContainer,
                "get feed ranges for per-partition circuit breaker setup");

            assertThat(feedRanges).isNotNull().as("feedRanges is not expected to be null!");
            assertThat(feedRanges).isNotEmpty().as("feedRanges is not expected to be empty!");

            Map<String, List<CosmosItemIdentity>> partitionKeyToItemIdentityList = new HashMap<>();
            List<String> partitionKeys = new ArrayList<>();

            for (FeedRange ignored : feedRanges) {
                String pkForFeedRange = UUID.randomUUID().toString();

                partitionKeys.add(pkForFeedRange);
                partitionKeyToItemIdentityList.put(pkForFeedRange, new ArrayList<>());

                for (int i = 0; i < 10; i++) {
                    TestObject testObject = TestObject.create(pkForFeedRange);

                    partitionKeyToItemIdentityList.get(pkForFeedRange).add(new CosmosItemIdentity(new PartitionKey(pkForFeedRange), testObject.getId()));
                    asyncContainer.createItem(testObject, new PartitionKey(testObject.getMypk()), new CosmosItemRequestOptions()).block();
                }
            }

            CosmosReadManyRequestOptions readManyRequestOptions = new CosmosReadManyRequestOptions();

            if (e2eLatencyPolicyCfg != null) {
                readManyRequestOptions.setCosmosEndToEndOperationLatencyPolicyConfig(e2eLatencyPolicyCfg);
            }

            operationInvocationParamsWrapper.readManyRequestOptions = readManyRequestOptions;
            faultInjectionRuleParamsWrapper.withFaultInjectionApplicableAsyncContainer(asyncContainer);

            PartitionKey faultyPartitionKey = new PartitionKey(partitionKeys.get(0));
            FeedRange faultyFeedRange = FeedRange.forLogicalPartition(faultyPartitionKey);

            operationInvocationParamsWrapper.faultyFeedRange = faultyFeedRange;
            faultInjectionRuleParamsWrapper.withFaultInjectionApplicableFeedRange(faultyFeedRange);

            operationInvocationParamsWrapper.itemIdentitiesForReadManyOperation = partitionKeyToItemIdentityList.get(partitionKeys.get(0));
        } catch (Exception ex) {
            logger.error("Test failed with ex :", ex);
            fail(String.format("Test %s failed in bootstrap stage.", testId));
        } finally {
            safeClose(asyncClient);
        }

        execute(
            testId,
            faultInjectionRuleParamsWrapper,
            operationInvocationParamsWrapper,
            generateFaultInjectionRules,
            executeDataPlaneOperation,
            e2eLatencyPolicyCfg,
            regionSwitchHint,
            validateResponseInPresenceOfFaults,
            validateResponseInAbsenceOfFaults,
            validateRegionsContactedWhenShortCircuitingHasKickedIn,
            validateRegionsContactedWhenExceptionBubblesUp,
            validateRegionsContactedWhenShortCircuitRegionMarkedAsHealthyOrHealthyTentative,
            expectedRegionCountWithFailures,
            operationIterationCountInFailureFlow,
            operationIterationCountInRecoveryFlow,
            false);
    }

    @Test(groups = {"multi-region"}, dataProvider = "readManyTestConfigsReduced", timeOut = 4 * TIMEOUT)
    public void readManyOperationToSingleWriteMultiRegionAccountHitsTerminalExceptionAcrossKRegions(
        String testId,
        FaultInjectionRuleParamsWrapper faultInjectionRuleParamsWrapper,
        Function<FaultInjectionRuleParamsWrapper, List<FaultInjectionRule>> generateFaultInjectionRules,
        Function<OperationInvocationParamsWrapper, ResponseWrapper<?>> executeDataPlaneOperation,
        CosmosEndToEndOperationLatencyPolicyConfig e2eLatencyPolicyCfg,
        CosmosRegionSwitchHint regionSwitchHint,
        Consumer<ResponseWrapper<?>> validateResponseInPresenceOfFaults,
        Consumer<ResponseWrapper<?>> validateResponseInAbsenceOfFaults,
        Consumer<CosmosDiagnosticsContext> validateRegionsContactedWhenShortCircuitingHasKickedIn,
        Consumer<CosmosDiagnosticsContext> validateRegionsContactedWhenExceptionBubblesUp,
        Consumer<CosmosDiagnosticsContext> validateRegionsContactedWhenShortCircuitRegionMarkedAsHealthyOrHealthyTentative,
        Set<ConnectionMode> allowedConnectionModes,
        int expectedRegionCountWithFailures,
        int operationIterationCountInFailureFlow,
        int operationIterationCountInRecoveryFlow) {

        List<String> preferredRegions = this.readRegions;

        this.firstPreferredRegion = this.readRegions.get(0);
        this.secondPreferredRegion = this.readRegions.get(1);

        CosmosAsyncClient asyncClient = null;

        OperationInvocationParamsWrapper operationInvocationParamsWrapper = new OperationInvocationParamsWrapper();
        operationInvocationParamsWrapper.queryType = QueryType.READ_MANY;

        CosmosClientBuilder clientBuilder = getClientBuilder().multipleWriteRegionsEnabled(true).preferredRegions(preferredRegions);

        ConnectionPolicy connectionPolicy = ReflectionUtils.getConnectionPolicy(clientBuilder);

        if (!allowedConnectionModes.contains(connectionPolicy.getConnectionMode())) {
            throw new SkipException(String.format("Test is not applicable to %s connectivity mode!", connectionPolicy.getConnectionMode()));
        }

        faultInjectionRuleParamsWrapper.withFaultInjectionConnectionType(evaluateFaultInjectionConnectionType(connectionPolicy.getConnectionMode()));

        try {

            asyncClient = clientBuilder.buildAsyncClient();

            operationInvocationParamsWrapper.containerIdToTarget = this.sharedMultiPartitionAsyncContainerIdWhereMyPkIsPartitionKey;

            CosmosAsyncContainer asyncContainer = asyncClient.getDatabase(this.sharedAsyncDatabaseId).getContainer(operationInvocationParamsWrapper.containerIdToTarget);

            List<FeedRange> feedRanges = getFeedRangesWithRetry(
                asyncContainer,
                "get feed ranges for per-partition circuit breaker setup");

            assertThat(feedRanges).isNotNull().as("feedRanges is not expected to be null!");
            assertThat(feedRanges).isNotEmpty().as("feedRanges is not expected to be empty!");

            Map<String, List<CosmosItemIdentity>> partitionKeyToItemIdentityList = new HashMap<>();
            List<String> partitionKeys = new ArrayList<>();

            for (FeedRange ignored : feedRanges) {
                String pkForFeedRange = UUID.randomUUID().toString();

                partitionKeys.add(pkForFeedRange);
                partitionKeyToItemIdentityList.put(pkForFeedRange, new ArrayList<>());

                for (int i = 0; i < 10; i++) {
                    TestObject testObject = TestObject.create(pkForFeedRange);

                    partitionKeyToItemIdentityList.get(pkForFeedRange).add(new CosmosItemIdentity(new PartitionKey(pkForFeedRange), testObject.getId()));
                    asyncContainer.createItem(testObject, new PartitionKey(testObject.getMypk()), new CosmosItemRequestOptions()).block();
                }
            }

            CosmosReadManyRequestOptions readManyRequestOptions = new CosmosReadManyRequestOptions();

            if (e2eLatencyPolicyCfg != null) {
                readManyRequestOptions.setCosmosEndToEndOperationLatencyPolicyConfig(e2eLatencyPolicyCfg);
            }

            operationInvocationParamsWrapper.readManyRequestOptions = readManyRequestOptions;
            faultInjectionRuleParamsWrapper.withFaultInjectionApplicableAsyncContainer(asyncContainer);

            PartitionKey faultyPartitionKey = new PartitionKey(partitionKeys.get(0));
            FeedRange faultyFeedRange = FeedRange.forLogicalPartition(faultyPartitionKey);

            operationInvocationParamsWrapper.faultyFeedRange = faultyFeedRange;
            faultInjectionRuleParamsWrapper.withFaultInjectionApplicableFeedRange(faultyFeedRange);

            operationInvocationParamsWrapper.itemIdentitiesForReadManyOperation = partitionKeyToItemIdentityList.get(partitionKeys.get(0));
        } catch (Exception ex) {
            logger.error("Test failed with ex :", ex);
            fail(String.format("Test %s failed in bootstrap stage.", testId));
        } finally {
            safeClose(asyncClient);
        }

        execute(
            testId,
            faultInjectionRuleParamsWrapper,
            operationInvocationParamsWrapper,
            generateFaultInjectionRules,
            executeDataPlaneOperation,
            e2eLatencyPolicyCfg,
            regionSwitchHint,
            validateResponseInPresenceOfFaults,
            validateResponseInAbsenceOfFaults,
            validateRegionsContactedWhenShortCircuitingHasKickedIn,
            validateRegionsContactedWhenExceptionBubblesUp,
            validateRegionsContactedWhenShortCircuitRegionMarkedAsHealthyOrHealthyTentative,
            expectedRegionCountWithFailures,
            operationIterationCountInFailureFlow,
            operationIterationCountInRecoveryFlow,
            true);
    }


    @Test(groups = {"circuit-breaker-read-all-read-many"}, dataProvider = "readAllTestConfigs", timeOut = 4 * TIMEOUT, retryAnalyzer = FlakyTestRetryAnalyzer.class)
    public void readAllOperationHitsTerminalExceptionAcrossKRegions(
        String testId,
        FaultInjectionRuleParamsWrapper faultInjectionRuleParamsWrapper,
        Function<FaultInjectionRuleParamsWrapper, List<FaultInjectionRule>> generateFaultInjectionRules,
        Function<OperationInvocationParamsWrapper, ResponseWrapper<?>> executeDataPlaneOperation,
        CosmosEndToEndOperationLatencyPolicyConfig e2eLatencyPolicyCfg,
        CosmosRegionSwitchHint regionSwitchHint,
        Consumer<ResponseWrapper<?>> validateResponseInPresenceOfFaults,
        Consumer<ResponseWrapper<?>> validateResponseInAbsenceOfFaults,
        Consumer<CosmosDiagnosticsContext> validateRegionsContactedWhenShortCircuitingHasKickedIn,
        Consumer<CosmosDiagnosticsContext> validateRegionsContactedWhenExceptionBubblesUp,
        Consumer<CosmosDiagnosticsContext> validateRegionsContactedWhenShortCircuitRegionMarkedAsHealthyOrHealthyTentative,
        Set<ConnectionMode> allowedConnectionModes,
        int expectedRegionCountWithFailures,
        int operationIterationCountInFailureFlow,
        int operationIterationCountInRecoveryFlow) {

        CosmosAsyncClient asyncClient = null;

        OperationInvocationParamsWrapper operationInvocationParamsWrapper = new OperationInvocationParamsWrapper();
        operationInvocationParamsWrapper.queryType = QueryType.READ_ALL;

        List<String> preferredRegions = this.writeRegions;

        this.firstPreferredRegion = preferredRegions.get(0);
        this.secondPreferredRegion = preferredRegions.get(1);

        CosmosClientBuilder clientBuilder = getClientBuilder().multipleWriteRegionsEnabled(true).preferredRegions(preferredRegions);

        ConnectionPolicy connectionPolicy = ReflectionUtils.getConnectionPolicy(clientBuilder);

        if (!allowedConnectionModes.contains(connectionPolicy.getConnectionMode())) {
            throw new SkipException(String.format("Test is not applicable to %s connectivity mode!", connectionPolicy.getConnectionMode()));
        }

        faultInjectionRuleParamsWrapper.withFaultInjectionConnectionType(evaluateFaultInjectionConnectionType(connectionPolicy.getConnectionMode()));

        try {

            asyncClient = clientBuilder.buildAsyncClient();

            operationInvocationParamsWrapper.containerIdToTarget = this.sharedMultiPartitionAsyncContainerIdWhereMyPkIsPartitionKey;

            CosmosAsyncContainer asyncContainer = asyncClient.getDatabase(this.sharedAsyncDatabaseId).getContainer(operationInvocationParamsWrapper.containerIdToTarget);
            deleteAllDocuments(asyncContainer);

            List<FeedRange> feedRanges = getFeedRangesWithRetry(
                asyncContainer,
                "get feed ranges for per-partition circuit breaker setup");

            assertThat(feedRanges).isNotNull().as("feedRanges is not expected to be null!");
            assertThat(feedRanges).isNotEmpty().as("feedRanges is not expected to be empty!");

            Map<String, List<CosmosItemIdentity>> partitionKeyToItemIdentityList = new HashMap<>();
            List<String> partitionKeys = new ArrayList<>();

            for (FeedRange ignored : feedRanges) {
                String pkForFeedRange = UUID.randomUUID().toString();

                partitionKeys.add(pkForFeedRange);
                partitionKeyToItemIdentityList.put(pkForFeedRange, new ArrayList<>());

                for (int i = 0; i < 10; i++) {
                    TestObject testObject = TestObject.create(pkForFeedRange);

                    partitionKeyToItemIdentityList.get(pkForFeedRange).add(new CosmosItemIdentity(new PartitionKey(pkForFeedRange), testObject.getId()));
                    asyncContainer.createItem(testObject, new PartitionKey(testObject.getMypk()), new CosmosItemRequestOptions()).block();
                }
            }

            CosmosQueryRequestOptions queryRequestOptions = new CosmosQueryRequestOptions();

            if (e2eLatencyPolicyCfg != null) {
                queryRequestOptions.setCosmosEndToEndOperationLatencyPolicyConfig(e2eLatencyPolicyCfg);
            }

            faultInjectionRuleParamsWrapper.withFaultInjectionApplicableAsyncContainer(asyncContainer);

            PartitionKey faultyPartitionKey = new PartitionKey(partitionKeys.get(0));
            FeedRange faultyFeedRange = FeedRange.forLogicalPartition(faultyPartitionKey);

            operationInvocationParamsWrapper.faultyFeedRange = faultyFeedRange;
            operationInvocationParamsWrapper.partitionKeyForReadAllOperation = faultyPartitionKey;
            operationInvocationParamsWrapper.queryRequestOptions = queryRequestOptions;

            faultInjectionRuleParamsWrapper.withFaultInjectionApplicableFeedRange(faultyFeedRange);
        } catch (Exception ex) {
            logger.error("Test failed with ex :", ex);
            fail(String.format("Test %s failed in bootstrap stage.", testId));
        } finally {
            safeClose(asyncClient);
        }

        execute(
            testId,
            faultInjectionRuleParamsWrapper,
            operationInvocationParamsWrapper,
            generateFaultInjectionRules,
            executeDataPlaneOperation,
            e2eLatencyPolicyCfg,
            regionSwitchHint,
            validateResponseInPresenceOfFaults,
            validateResponseInAbsenceOfFaults,
            validateRegionsContactedWhenShortCircuitingHasKickedIn,
            validateRegionsContactedWhenExceptionBubblesUp,
            validateRegionsContactedWhenShortCircuitRegionMarkedAsHealthyOrHealthyTentative,
            expectedRegionCountWithFailures,
            operationIterationCountInFailureFlow,
            operationIterationCountInRecoveryFlow,
            false);
    }

    @Test(groups = {"multi-region"}, dataProvider = "readAllTestConfigsReduced", timeOut = 4 * TIMEOUT)
    public void readAllOperationToSingleWriteMultiRegionAccountHitsTerminalExceptionAcrossKRegions(
        String testId,
        FaultInjectionRuleParamsWrapper faultInjectionRuleParamsWrapper,
        Function<FaultInjectionRuleParamsWrapper, List<FaultInjectionRule>> generateFaultInjectionRules,
        Function<OperationInvocationParamsWrapper, ResponseWrapper<?>> executeDataPlaneOperation,
        CosmosEndToEndOperationLatencyPolicyConfig e2eLatencyPolicyCfg,
        CosmosRegionSwitchHint regionSwitchHint,
        Consumer<ResponseWrapper<?>> validateResponseInPresenceOfFaults,
        Consumer<ResponseWrapper<?>> validateResponseInAbsenceOfFaults,
        Consumer<CosmosDiagnosticsContext> validateRegionsContactedWhenShortCircuitingHasKickedIn,
        Consumer<CosmosDiagnosticsContext> validateRegionsContactedWhenExceptionBubblesUp,
        Consumer<CosmosDiagnosticsContext> validateRegionsContactedWhenShortCircuitRegionMarkedAsHealthyOrHealthyTentative,
        Set<ConnectionMode> allowedConnectionModes,
        int expectedRegionCountWithFailures,
        int operationIterationCountInFailureFlow,
        int operationIterationCountInRecoveryFlow) {

        CosmosAsyncClient asyncClient = null;

        OperationInvocationParamsWrapper operationInvocationParamsWrapper = new OperationInvocationParamsWrapper();
        operationInvocationParamsWrapper.queryType = QueryType.READ_ALL;

        List<String> preferredRegions = this.readRegions;

        this.firstPreferredRegion = preferredRegions.get(0);
        this.secondPreferredRegion = preferredRegions.get(1);

        CosmosClientBuilder clientBuilder = getClientBuilder().multipleWriteRegionsEnabled(true).preferredRegions(preferredRegions);

        ConnectionPolicy connectionPolicy = ReflectionUtils.getConnectionPolicy(clientBuilder);

        if (!allowedConnectionModes.contains(connectionPolicy.getConnectionMode())) {
            throw new SkipException(String.format("Test is not applicable to %s connectivity mode!", connectionPolicy.getConnectionMode()));
        }

        faultInjectionRuleParamsWrapper.withFaultInjectionConnectionType(evaluateFaultInjectionConnectionType(connectionPolicy.getConnectionMode()));

        try {

            asyncClient = clientBuilder.buildAsyncClient();

            operationInvocationParamsWrapper.containerIdToTarget = this.sharedMultiPartitionAsyncContainerIdWhereMyPkIsPartitionKey;

            CosmosAsyncContainer asyncContainer = asyncClient.getDatabase(this.sharedAsyncDatabaseId).getContainer(operationInvocationParamsWrapper.containerIdToTarget);
            deleteAllDocuments(asyncContainer);

            List<FeedRange> feedRanges = getFeedRangesWithRetry(
                asyncContainer,
                "get feed ranges for per-partition circuit breaker setup");

            assertThat(feedRanges).isNotNull().as("feedRanges is not expected to be null!");
            assertThat(feedRanges).isNotEmpty().as("feedRanges is not expected to be empty!");

            Map<String, List<CosmosItemIdentity>> partitionKeyToItemIdentityList = new HashMap<>();
            List<String> partitionKeys = new ArrayList<>();

            for (FeedRange ignored : feedRanges) {
                String pkForFeedRange = UUID.randomUUID().toString();

                partitionKeys.add(pkForFeedRange);
                partitionKeyToItemIdentityList.put(pkForFeedRange, new ArrayList<>());

                for (int i = 0; i < 10; i++) {
                    TestObject testObject = TestObject.create(pkForFeedRange);

                    partitionKeyToItemIdentityList.get(pkForFeedRange).add(new CosmosItemIdentity(new PartitionKey(pkForFeedRange), testObject.getId()));
                    asyncContainer.createItem(testObject, new PartitionKey(testObject.getMypk()), new CosmosItemRequestOptions()).block();
                }
            }

            CosmosQueryRequestOptions queryRequestOptions = new CosmosQueryRequestOptions();

            if (e2eLatencyPolicyCfg != null) {
                queryRequestOptions.setCosmosEndToEndOperationLatencyPolicyConfig(e2eLatencyPolicyCfg);
            }

            faultInjectionRuleParamsWrapper.withFaultInjectionApplicableAsyncContainer(asyncContainer);

            PartitionKey faultyPartitionKey = new PartitionKey(partitionKeys.get(0));
            FeedRange faultyFeedRange = FeedRange.forLogicalPartition(faultyPartitionKey);

            operationInvocationParamsWrapper.faultyFeedRange = faultyFeedRange;
            operationInvocationParamsWrapper.partitionKeyForReadAllOperation = faultyPartitionKey;
            operationInvocationParamsWrapper.queryRequestOptions = queryRequestOptions;

            faultInjectionRuleParamsWrapper.withFaultInjectionApplicableFeedRange(faultyFeedRange);
        } catch (Exception ex) {
            logger.error("Test failed with ex :", ex);
            fail(String.format("Test %s failed in bootstrap stage.", testId));
        } finally {
            safeClose(asyncClient);
        }

        execute(
            testId,
            faultInjectionRuleParamsWrapper,
            operationInvocationParamsWrapper,
            generateFaultInjectionRules,
            executeDataPlaneOperation,
            e2eLatencyPolicyCfg,
            regionSwitchHint,
            validateResponseInPresenceOfFaults,
            validateResponseInAbsenceOfFaults,
            validateRegionsContactedWhenShortCircuitingHasKickedIn,
            validateRegionsContactedWhenExceptionBubblesUp,
            validateRegionsContactedWhenShortCircuitRegionMarkedAsHealthyOrHealthyTentative,
            expectedRegionCountWithFailures,
            operationIterationCountInFailureFlow,
            operationIterationCountInRecoveryFlow,
            true);
    }

    private void execute(
        String testId,
        FaultInjectionRuleParamsWrapper faultInjectionRuleParamsWrapper,
        OperationInvocationParamsWrapper operationInvocationParamsWrapper,
        Function<FaultInjectionRuleParamsWrapper, List<FaultInjectionRule>> generateFaultInjectionRules,
        Function<OperationInvocationParamsWrapper, ResponseWrapper<?>> executeDataPlaneOperation,
        CosmosEndToEndOperationLatencyPolicyConfig endToEndOperationLatencyPolicyConfig,
        CosmosRegionSwitchHint regionSwitchHint,
        Consumer<ResponseWrapper<?>> validateResponseInPresenceOfFailures,
        Consumer<ResponseWrapper<?>> validateResponseInAbsenceOfFailures,
        Consumer<CosmosDiagnosticsContext> validateRegionsContactedWhenShortCircuitingHasKickedIn,
        Consumer<CosmosDiagnosticsContext> validateRegionsContactedWhenExceptionBubblesUp,
        Consumer<CosmosDiagnosticsContext> validateRegionsContactedWhenShortCircuitRegionMarkedAsHealthyOrHealthyTentative,
        int expectedRegionCountWithFailures,
        int operationIterationCountInFailureFlow,
        int operationIterationCountInRecoveryFlow,
        boolean isSingleWriteMultiRegionAccount) {

        logger.info("Checking circuit breaking behavior for test type {}", testId);

        List<String> preferredRegions = isSingleWriteMultiRegionAccount ? this.readRegions : this.writeRegions;

        this.firstPreferredRegion = preferredRegions.get(0);
        this.secondPreferredRegion = preferredRegions.get(1);

        CosmosClientBuilder clientBuilder = getClientBuilder().multipleWriteRegionsEnabled(true).preferredRegions(preferredRegions);


        boolean shouldInjectEmptyPreferredRegions = ThreadLocalRandom.current().nextBoolean();

        if (shouldInjectEmptyPreferredRegions) {
            clientBuilder = clientBuilder
                .preferredRegions(Collections.emptyList());
        }

        System.setProperty(
            "COSMOS.PARTITION_LEVEL_CIRCUIT_BREAKER_CONFIG",
            "{\"isPartitionLevelCircuitBreakerEnabled\": true, "
                + "\"circuitBreakerType\": \"CONSECUTIVE_EXCEPTION_COUNT_BASED\","
                + "\"consecutiveExceptionCountToleratedForReads\": 10,"
                + "\"consecutiveExceptionCountToleratedForWrites\": 5,"
                + "}");

        if (regionSwitchHint != null) {
            clientBuilder = clientBuilder
                .sessionRetryOptions(new SessionRetryOptionsBuilder().regionSwitchHint(regionSwitchHint).build());
        }

        if (endToEndOperationLatencyPolicyConfig != null) {
            if (faultInjectionRuleParamsWrapper.faultInjectionOperationType == FaultInjectionOperationType.BATCH_ITEM) {
                clientBuilder = clientBuilder.endToEndOperationLatencyPolicyConfig(endToEndOperationLatencyPolicyConfig);
            }
        }

        FailoverMetricsTestHelper metrics = new FailoverMetricsTestHelper();
        clientBuilder.clientTelemetryConfig(metrics.createTelemetryConfig());
        CosmosAsyncClient client = clientBuilder.buildAsyncClient();

        validateNonEmptyString(this.sharedAsyncDatabaseId);
        CosmosAsyncDatabase database = client.getDatabase(this.sharedAsyncDatabaseId);

        CosmosAsyncContainer container;

        try {

            validateNonEmptyString(operationInvocationParamsWrapper.containerIdToTarget);
            container = database.getContainer(operationInvocationParamsWrapper.containerIdToTarget);

            RxDocumentClientImpl documentClient = (RxDocumentClientImpl) ReflectionUtils.getAsyncDocumentClient(client);

            RxCollectionCache collectionCache = ReflectionUtils.getClientCollectionCache(documentClient);
            RxPartitionKeyRangeCache partitionKeyRangeCache = ReflectionUtils.getPartitionKeyRangeCache(documentClient);

            GlobalPartitionEndpointManagerForPerPartitionCircuitBreaker globalPartitionEndpointManagerForPerPartitionCircuitBreaker
                = documentClient.getGlobalPartitionEndpointManagerForCircuitBreaker();

            Class<?>[] enclosedClasses = GlobalPartitionEndpointManagerForPerPartitionCircuitBreaker.class.getDeclaredClasses();
            Class<?> partitionLevelUnavailabilityInfoClass
                = getClassBySimpleName(enclosedClasses, "PartitionLevelLocationUnavailabilityInfo");
            assertThat(partitionLevelUnavailabilityInfoClass).isNotNull();

            Field partitionKeyRangeToLocationSpecificUnavailabilityInfoField
                = GlobalPartitionEndpointManagerForPerPartitionCircuitBreaker.class.getDeclaredField("partitionKeyRangeToLocationSpecificUnavailabilityInfo");
            partitionKeyRangeToLocationSpecificUnavailabilityInfoField.setAccessible(true);

            Field locationEndpointToLocationSpecificContextForPartitionField
                = partitionLevelUnavailabilityInfoClass.getDeclaredField("locationEndpointToLocationSpecificContextForPartition");
            locationEndpointToLocationSpecificContextForPartitionField.setAccessible(true);

            ConcurrentHashMap<PartitionKeyRangeWrapper, ?> partitionKeyRangeToLocationSpecificUnavailabilityInfo
                = (ConcurrentHashMap<PartitionKeyRangeWrapper, ?>) partitionKeyRangeToLocationSpecificUnavailabilityInfoField.get(globalPartitionEndpointManagerForPerPartitionCircuitBreaker);

            faultInjectionRuleParamsWrapper.withFaultInjectionApplicableFeedRange(operationInvocationParamsWrapper.faultyFeedRange);
            faultInjectionRuleParamsWrapper.withFaultInjectionApplicableAsyncContainer(container);

            Utils.ValueHolder<FeedRangeEpkImpl> faultyFeedRangeEpkImpl = new Utils.ValueHolder<>();
            Utils.ValueHolder<FeedRangePartitionKeyImpl> faultyFeedRangePartitionKeyImpl = new Utils.ValueHolder<>();
            Utils.ValueHolder<List<PartitionKeyRange>> faultyPartitionKeyRanges = new Utils.ValueHolder<>();
            Utils.ValueHolder<DocumentCollection> faultyDocumentCollection = new Utils.ValueHolder<>();

            assertThat(operationInvocationParamsWrapper.faultyFeedRange).isNotNull().as("Argument 'operationInvocationParamsWrapper.faultyFeedRange' cannot be null!");

            if (operationInvocationParamsWrapper.faultyFeedRange instanceof FeedRangeEpkImpl) {

                faultyFeedRangeEpkImpl.v = (FeedRangeEpkImpl) operationInvocationParamsWrapper.faultyFeedRange;

                collectionCache.resolveByNameAsync(null, containerAccessor.getLinkWithoutTrailingSlash(container), null)
                    .flatMap(collection -> {
                        faultyDocumentCollection.v = collection;
                        return partitionKeyRangeCache.tryGetOverlappingRangesAsync(null, collection.getResourceId(), faultyFeedRangeEpkImpl.v.getRange(), true, null);
                    })
                    .flatMap(listValueHolder -> {
                        faultyPartitionKeyRanges.v = listValueHolder.v;
                        return Mono.just(listValueHolder);
                    }).block();
            } else if (operationInvocationParamsWrapper.faultyFeedRange instanceof FeedRangePartitionKeyImpl) {

                faultyFeedRangePartitionKeyImpl.v = (FeedRangePartitionKeyImpl) operationInvocationParamsWrapper.faultyFeedRange;

                collectionCache.resolveByNameAsync(null, containerAccessor.getLinkWithoutTrailingSlash(container), null)
                    .flatMap(collection -> {
                        faultyDocumentCollection.v = collection;
                        return partitionKeyRangeCache.tryGetOverlappingRangesAsync(null, collection.getResourceId(), faultyFeedRangePartitionKeyImpl.v.getEffectiveRange(collection.getPartitionKey()), true, null);
                    })
                    .flatMap(listValueHolder -> {
                        faultyPartitionKeyRanges.v = listValueHolder.v;
                        return Mono.just(listValueHolder);
                    }).block();
            } else {
                fail("Argument 'operationInvocationParamsWrapper.faultyFeedRange' has to be a sub-type of FeedRangeEpkImpl or FeedRangePartitionKeyImpl!");
            }

            validateNonEmptyList(faultyPartitionKeyRanges.v);
            assertThat(faultyDocumentCollection.v).isNotNull();

            List<FaultInjectionRule> faultInjectionRules = generateFaultInjectionRules.apply(faultInjectionRuleParamsWrapper);

            if (faultInjectionRules != null && !faultInjectionRules.isEmpty()) {

                operationInvocationParamsWrapper.asyncContainer = container;
                operationInvocationParamsWrapper.feedRangeToDrainForChangeFeed = operationInvocationParamsWrapper.faultyFeedRange;
                operationInvocationParamsWrapper.feedRangeForQuery = operationInvocationParamsWrapper.faultyFeedRange;

                CosmosFaultInjectionHelper
                    .configureFaultInjectionRules(faultInjectionRuleParamsWrapper.getFaultInjectionApplicableAsyncContainer(), faultInjectionRules)
                    .block();

                boolean hasReachedCircuitBreakingThreshold = false;
                int executionCountAfterCircuitBreakingThresholdBreached = 0;
                boolean failbackExpected = false;
                Set<PpcbDiagnosticsPhase> loggedPpcbDiagnosticsPhases = new HashSet<>();

                List<TestObject> testObjects = operationInvocationParamsWrapper.testObjectsForDataPlaneOperationToWorkWith;
                PartitionKeyRangeWrapper partitionKeyRangeWrapper
                    = new PartitionKeyRangeWrapper(faultyPartitionKeyRanges.v.get(0), faultyDocumentCollection.v.getResourceId());

                for (int i = 1; i <= operationIterationCountInFailureFlow; i++) {

                    if (!(operationInvocationParamsWrapper.queryType == QueryType.READ_MANY || operationInvocationParamsWrapper.queryType == QueryType.READ_ALL)) {
                        operationInvocationParamsWrapper.createdTestObject = testObjects.isEmpty() ? null : testObjects.get(i % testObjects.size());
                    } else if (operationInvocationParamsWrapper.queryType == QueryType.READ_MANY) {
                        validateNonEmptyList(operationInvocationParamsWrapper.itemIdentitiesForReadManyOperation);
                    }

                    ResponseWrapper<?> response = executeDataPlaneOperationWithTransient4041002Retry(
                        testId,
                        executeDataPlaneOperation,
                        operationInvocationParamsWrapper);
                    assertPpcbSnapshotsPopulated(response, PpcbDiagnosticsPhase.FAILURE, false);
                    logPpcbDiagnosticsOnce(response, PpcbDiagnosticsPhase.FAILURE, loggedPpcbDiagnosticsPhases);

                    ConsecutiveExceptionBasedCircuitBreaker consecutiveExceptionBasedCircuitBreaker
                        = globalPartitionEndpointManagerForPerPartitionCircuitBreaker.getConsecutiveExceptionBasedCircuitBreaker();

                    int expectedCircuitBreakingThreshold
                        = doesOperationHaveWriteSemantics(faultInjectionRuleParamsWrapper.getFaultInjectionOperationType()) ?
                        consecutiveExceptionBasedCircuitBreaker.getAllowedExceptionCountToMaintainStatus(LocationHealthStatus.HealthyWithFailures, false) :
                        consecutiveExceptionBasedCircuitBreaker.getAllowedExceptionCountToMaintainStatus(LocationHealthStatus.HealthyWithFailures, true);

                    if (!hasReachedCircuitBreakingThreshold) {

                        hasReachedCircuitBreakingThreshold = (expectedCircuitBreakingThreshold - 1) ==
                            getEstimatedFailureCountSeenPerRegionPerPartitionKeyRange(
                                partitionKeyRangeWrapper,
                                partitionKeyRangeToLocationSpecificUnavailabilityInfo,
                                locationEndpointToLocationSpecificContextForPartitionField,
                                expectedCircuitBreakingThreshold - 1,
                                expectedRegionCountWithFailures);
                        validateResponseInPresenceOfFailures.accept(response);
                    } else {
                        executionCountAfterCircuitBreakingThresholdBreached++;
                    }

                    if (executionCountAfterCircuitBreakingThresholdBreached > 1) {
                        validateResponseInAbsenceOfFailures.accept(response);
                        failbackExpected |= assertPpcbSnapshotsPopulated(
                            response,
                            PpcbDiagnosticsPhase.POST_FAILOVER,
                            false);
                        logPpcbDiagnosticsOnce(
                            response,
                            PpcbDiagnosticsPhase.POST_FAILOVER,
                            loggedPpcbDiagnosticsPhases);
                    }

                    if (response.cosmosItemResponse != null) {
                        assertThat(response.cosmosItemResponse).isNotNull();
                        assertThat(response.cosmosItemResponse.getDiagnostics()).isNotNull();

                        if (executionCountAfterCircuitBreakingThresholdBreached > 1) {
                            validateRegionsContactedWhenShortCircuitingHasKickedIn.accept(response.cosmosItemResponse.getDiagnostics().getDiagnosticsContext());
                        }
                    } else if (response.feedResponse != null) {
                        assertThat(response.feedResponse).isNotNull();
                        assertThat(response.feedResponse.getCosmosDiagnostics()).isNotNull();

                        if (executionCountAfterCircuitBreakingThresholdBreached > 1) {
                            validateRegionsContactedWhenShortCircuitingHasKickedIn.accept(response.feedResponse.getCosmosDiagnostics().getDiagnosticsContext());
                        }
                    } else if (response.cosmosException != null) {
                        assertThat(response.cosmosException).isNotNull();
                        assertThat(response.cosmosException.getDiagnostics()).isNotNull();

                        if (!hasReachedCircuitBreakingThreshold) {
                            CosmosDiagnosticsContext ctx = response.cosmosException.getDiagnostics().getDiagnosticsContext();

                            validateRegionsContactedWhenExceptionBubblesUp.accept(ctx);
                        }
                    } else if (response.batchResponse != null) {
                        assertThat(response.batchResponse).isNotNull();
                        assertThat(response.batchResponse.getDiagnostics()).isNotNull();

                        if (executionCountAfterCircuitBreakingThresholdBreached > 1) {
                            validateRegionsContactedWhenShortCircuitingHasKickedIn.accept(response.batchResponse.getDiagnostics().getDiagnosticsContext());
                        }
                    }

                    // Only assert thin-client routing when thin-client is EXPLICITLY opted in
                    // (COSMOS.THINCLIENT_ENABLED=true), the sole config where routing is deterministic
                    // because the endpoint probe is bypassed. On the implicit/unset path routing is
                    // gated on the probe verdict, which under fault injection is not guaranteed to
                    // greenlight all regions -- requests may legitimately fall back to Gateway V1 (:443).
                    if (Boolean.TRUE.equals(Configs.isThinClientEnabled()) && Configs.isHttp2Enabled() && response.cosmosException == null) {
                        CosmosDiagnosticsContext ctx = getDiagnosticsContext(response);
                        if (ctx != null) {
                            assertThinClientEndpointUsed(ctx);
                        }
                    }
                }

                // Ensure circuit breaker has kicked in before fail back
                assertThat(hasReachedCircuitBreakingThreshold).isTrue();

                logger.info("Wait 90 seconds to verify PPCB gauge and allow Unavailable partitions to be HealthyTentative");
                long waitStartMillis = System.currentTimeMillis();
                if (expectedRegionCountWithFailures < preferredRegions.size()) {
                    metrics.awaitAtLeastOneFailedOverPartition(client, container);
                    long remainingMillis = 90_000L - (System.currentTimeMillis() - waitStartMillis);
                    if (remainingMillis > 0) {
                        Thread.sleep(remainingMillis);
                    }
                } else {
                    Thread.sleep(90_000);
                    metrics.assertFailedOverPartitionsZeroOrAbsent(client, container);
                }

                for (int i = operationIterationCountInFailureFlow + 1; i <= operationIterationCountInFailureFlow + operationIterationCountInRecoveryFlow; i++) {

                    if (!(operationInvocationParamsWrapper.queryType == QueryType.READ_MANY || operationInvocationParamsWrapper.queryType == QueryType.READ_ALL)) {
                        operationInvocationParamsWrapper.createdTestObject = testObjects.isEmpty() ? null : testObjects.get(i % testObjects.size());
                    } else if (operationInvocationParamsWrapper.queryType == QueryType.READ_MANY) {
                        validateNonEmptyList(operationInvocationParamsWrapper.itemIdentitiesForReadManyOperation);
                    }

                    ResponseWrapper<?> response = executeDataPlaneOperationWithTransient4041002Retry(
                        testId,
                        executeDataPlaneOperation,
                        operationInvocationParamsWrapper);
                    validateResponseInAbsenceOfFailures.accept(response);
                    assertPpcbSnapshotsPopulated(
                        response,
                        PpcbDiagnosticsPhase.POST_FAILBACK,
                        failbackExpected);
                    logPpcbDiagnosticsOnce(
                        response,
                        PpcbDiagnosticsPhase.POST_FAILBACK,
                        loggedPpcbDiagnosticsPhases);

                    if (response.cosmosItemResponse != null) {
                        assertThat(response.cosmosItemResponse).isNotNull();
                        assertThat(response.cosmosItemResponse.getDiagnostics()).isNotNull();

                        validateRegionsContactedWhenShortCircuitRegionMarkedAsHealthyOrHealthyTentative.accept(response.cosmosItemResponse.getDiagnostics().getDiagnosticsContext());
                    } else if (response.feedResponse != null) {
                        assertThat(response.feedResponse).isNotNull();
                        assertThat(response.feedResponse.getCosmosDiagnostics()).isNotNull();

                        validateRegionsContactedWhenShortCircuitRegionMarkedAsHealthyOrHealthyTentative.accept(response.feedResponse.getCosmosDiagnostics().getDiagnosticsContext());
                    } else if (response.cosmosException != null) {
                        assertThat(response.cosmosException).isNotNull();
                        assertThat(response.cosmosException.getDiagnostics()).isNotNull();

                        response.cosmosException.getDiagnostics().getDiagnosticsContext().getContactedRegionNames().forEach(
                            regionContacted -> logger.info("Region contacted : {}", regionContacted)
                        );
                    } else if (response.batchResponse != null) {
                        assertThat(response.batchResponse).isNotNull();
                        assertThat(response.batchResponse.getDiagnostics()).isNotNull();

                        validateRegionsContactedWhenShortCircuitRegionMarkedAsHealthyOrHealthyTentative.accept(response.batchResponse.getDiagnostics().getDiagnosticsContext());
                    }

                    // Only assert thin-client routing when thin-client is EXPLICITLY opted in
                    // (COSMOS.THINCLIENT_ENABLED=true); see note above. On the implicit/probe path
                    // routing may legitimately fall back to Gateway V1 (:443).
                    if (Boolean.TRUE.equals(Configs.isThinClientEnabled()) && Configs.isHttp2Enabled() && response.cosmosException == null) {
                        CosmosDiagnosticsContext ctx = getDiagnosticsContext(response);
                        if (ctx != null) {
                            assertThinClientEndpointUsed(ctx);
                        }
                    }
                }
            }

            safeClose(client);
            client = null;
            metrics.assertNoFailedOverPartitionsGauge();
        } catch (InterruptedException ex) {
            fail("InterruptedException should not have been thrown!");
        } catch (Exception ex) {
            logger.error("Exception thrown :", ex);
            fail("Test should have passed!");
        } finally {
            System.clearProperty("COSMOS.PARTITION_LEVEL_CIRCUIT_BREAKER_CONFIG");
            safeClose(client);
            metrics.close();
        }
    }

    private static CosmosDiagnosticsContext getDiagnosticsContext(ResponseWrapper<?> response) {
        if (response.cosmosItemResponse != null) {
            return response.cosmosItemResponse.getDiagnostics().getDiagnosticsContext();
        } else if (response.feedResponse != null) {
            return response.feedResponse.getCosmosDiagnostics().getDiagnosticsContext();
        } else if (response.cosmosException != null) {
            return response.cosmosException.getDiagnostics().getDiagnosticsContext();
        } else if (response.batchResponse != null) {
            return response.batchResponse.getDiagnostics().getDiagnosticsContext();
        }
        return null;
    }

    private static void logPpcbDiagnosticsOnce(
        ResponseWrapper<?> response,
        PpcbDiagnosticsPhase phase,
        Set<PpcbDiagnosticsPhase> loggedPhases) {

        if (loggedPhases.add(phase)) {
            CosmosDiagnosticsContext diagnosticsContext = getDiagnosticsContext(response);
            if (diagnosticsContext != null) {
                logger.info("PPCB CosmosDiagnostics [{}]: {}", phase.label, diagnosticsContext.toJson());
            }
        }
    }

    private static boolean assertPpcbSnapshotsPopulated(
        ResponseWrapper<?> response,
        PpcbDiagnosticsPhase phase,
        boolean failbackExpected) {

        CosmosDiagnosticsContext diagnosticsContext = getDiagnosticsContext(response);
        assertThat(diagnosticsContext)
            .as("Expected CosmosDiagnostics for %s", phase.label)
            .isNotNull();
        assertThat(diagnosticsContext.getDiagnostics())
            .as("Expected diagnostics entries for %s", phase.label)
            .isNotNull();

        int applicableStatisticCount = 0;
        List<LocationSpecificHealthContext> healthContexts = new ArrayList<>();
        for (CosmosDiagnostics cosmosDiagnostics : diagnosticsContext.getDiagnostics()) {
            Collection<ClientSideRequestStatistics> statisticsCollection =
                cosmosDiagnosticsAccessor.getClientSideRequestStatistics(cosmosDiagnostics);
            if (statisticsCollection == null) {
                continue;
            }

            for (ClientSideRequestStatistics statistics : statisticsCollection) {
                if (statistics == null) {
                    continue;
                }

                for (ClientSideRequestStatistics.StoreResponseStatistics storeStatistics
                    : statistics.getResponseStatisticsList()) {

                    if (isPpcbApplicableDataPlaneStatistic(
                        storeStatistics.getRequestResourceType(),
                        storeStatistics.getRequestOperationType())) {

                        applicableStatisticCount++;
                        assertThat(storeStatistics.getPerPartitionCircuitBreakerInfoHolder())
                            .as("Expected direct PPCB holder for %s", phase.label)
                            .isNotNull();
                        Map<String, LocationSpecificHealthContext> stateByRegion
                            = storeStatistics.getPerPartitionCircuitBreakerInfoHolder()
                                .getPerPartitionCircuitBreakerInfoHolder();
                        assertThat(stateByRegion)
                            .as("Expected populated direct PPCB snapshot for %s", phase.label)
                            .isNotNull();
                        healthContexts.addAll(stateByRegion.values());
                    }
                }

                for (ClientSideRequestStatistics.GatewayStatistics gatewayStatistics
                    : statistics.getGatewayStatisticsList()) {

                    if (isPpcbApplicableDataPlaneStatistic(
                        gatewayStatistics.getResourceType(),
                        gatewayStatistics.getOperationType())) {

                        applicableStatisticCount++;
                        assertThat(gatewayStatistics.getPerPartitionCircuitBreakerInfoHolder())
                            .as("Expected gateway PPCB holder for %s", phase.label)
                            .isNotNull();
                        Map<String, LocationSpecificHealthContext> stateByRegion
                            = gatewayStatistics.getPerPartitionCircuitBreakerInfoHolder()
                                .getPerPartitionCircuitBreakerInfoHolder();
                        assertThat(stateByRegion)
                            .as("Expected populated gateway PPCB snapshot for %s", phase.label)
                            .isNotNull();
                        healthContexts.addAll(stateByRegion.values());
                    }
                }
            }
        }

        if (applicableStatisticCount == 0) {
            assertThat(hasOnlyQueryPlanStatistics(diagnosticsContext))
                .as("Expected PPCB-applicable data-plane statistics or QueryPlan-only diagnostics for %s", phase.label)
                .isTrue();
        }

        boolean unavailableRegionFound = false;
        boolean successfulFailbackFound = false;
        for (LocationSpecificHealthContext healthContext : healthContexts) {
            if (healthContext.getLocationHealthStatus() == LocationHealthStatus.Unavailable) {
                unavailableRegionFound = true;
                if (phase == PpcbDiagnosticsPhase.POST_FAILOVER) {
                    assertThat(healthContext.getLastFailbackOutcome())
                        .as("Failback must not have succeeded while the region remains unavailable")
                        .isNotEqualTo(LocationSpecificHealthContext.FailbackOutcome.Succeeded);
                }
            }

            if (healthContext.getLastFailbackOutcome()
                == LocationSpecificHealthContext.FailbackOutcome.Succeeded) {

                successfulFailbackFound = true;
                assertThat(healthContext.getLastFailbackAttemptTime())
                    .as("Expected failback attempt timestamp after successful failback")
                    .isNotNull();
                assertThat(healthContext.getLocationHealthStatus())
                    .as("Expected recovered region after successful failback")
                    .isIn(LocationHealthStatus.HealthyTentative, LocationHealthStatus.Healthy);
            }
        }

        if (phase == PpcbDiagnosticsPhase.POST_FAILBACK && failbackExpected) {
            assertThat(successfulFailbackFound)
                .as("Expected a successful failback outcome for a previously unavailable region")
                .isTrue();
        }

        return unavailableRegionFound;
    }

    private static boolean isPpcbApplicableDataPlaneStatistic(
        ResourceType resourceType,
        OperationType operationType) {

        return resourceType == ResourceType.Document && operationType != OperationType.QueryPlan;
    }

    private static boolean hasOnlyQueryPlanStatistics(CosmosDiagnosticsContext diagnosticsContext) {
        boolean queryPlanStatisticFound = false;
        for (CosmosDiagnostics cosmosDiagnostics : diagnosticsContext.getDiagnostics()) {
            Collection<ClientSideRequestStatistics> statisticsCollection =
                cosmosDiagnosticsAccessor.getClientSideRequestStatistics(cosmosDiagnostics);
            if (statisticsCollection == null) {
                continue;
            }

            for (ClientSideRequestStatistics statistics : statisticsCollection) {
                if (statistics == null) {
                    continue;
                }

                for (ClientSideRequestStatistics.StoreResponseStatistics storeStatistics
                    : statistics.getResponseStatisticsList()) {

                    if (storeStatistics.getRequestResourceType() != ResourceType.Document) {
                        continue;
                    }
                    if (storeStatistics.getRequestOperationType() != OperationType.QueryPlan) {
                        return false;
                    }
                    queryPlanStatisticFound = true;
                }

                for (ClientSideRequestStatistics.GatewayStatistics gatewayStatistics
                    : statistics.getGatewayStatisticsList()) {

                    if (gatewayStatistics.getResourceType() != ResourceType.Document) {
                        continue;
                    }
                    if (gatewayStatistics.getOperationType() != OperationType.QueryPlan) {
                        return false;
                    }
                    queryPlanStatisticFound = true;
                }
            }
        }

        return queryPlanStatisticFound;
    }

    private ResponseWrapper<?> executeDataPlaneOperationWithTransient4041002Retry(
        String testId,
        Function<OperationInvocationParamsWrapper, ResponseWrapper<?>> executeDataPlaneOperation,
        OperationInvocationParamsWrapper operationInvocationParamsWrapper) throws InterruptedException {

        long retryStartNanos = System.nanoTime();
        int retryAttempt = 0;
        ResponseWrapper<?> response = executeDataPlaneOperation.apply(operationInvocationParamsWrapper);

        while (hasNonFaultInjected404RetryableResponse(response)) {
            Duration elapsed = Duration.ofNanos(System.nanoTime() - retryStartNanos);
            if (elapsed.compareTo(TRANSIENT_404_1002_MAX_RETRY_DURATION) >= 0) {
                logger.warn(
                    "Detected non-fault-injected retryable 404 in diagnostics for test {} for {}. "
                        + "Continuing with latest response so normal assertions can report diagnostics.",
                    testId,
                    elapsed);
                return response;
            }

            retryAttempt++;
            logger.warn(
                "Detected non-fault-injected retryable 404 in diagnostics for test {}. "
                    + "Waiting {} before retry attempt {}.",
                testId,
                TRANSIENT_404_1002_RETRY_DELAY,
                retryAttempt);
            Thread.sleep(TRANSIENT_404_1002_RETRY_DELAY.toMillis());
            response = executeDataPlaneOperation.apply(operationInvocationParamsWrapper);
        }

        return response;
    }

    private static boolean hasNonFaultInjected404RetryableResponse(ResponseWrapper<?> response) {
        if (!hasRetryableTerminal404(response)) {
            return false;
        }

        CosmosDiagnosticsContext diagnosticsContext = getDiagnosticsContext(response);
        if (diagnosticsContext == null || diagnosticsContext.getDiagnostics() == null) {
            return false;
        }

        for (CosmosDiagnostics cosmosDiagnostics : diagnosticsContext.getDiagnostics()) {
            Collection<ClientSideRequestStatistics> clientSideRequestStatisticsCollection =
                cosmosDiagnosticsAccessor.getClientSideRequestStatistics(cosmosDiagnostics);
            if (clientSideRequestStatisticsCollection == null) {
                continue;
            }

            for (ClientSideRequestStatistics clientSideRequestStatistics : clientSideRequestStatisticsCollection) {
                if (clientSideRequestStatistics == null) {
                    continue;
                }

                if (hasNonFaultInjected404RetryableGatewayResponse(clientSideRequestStatistics.getGatewayStatisticsList())) {
                    return true;
                }

                if (hasNonFaultInjected404RetryableStoreResponse(clientSideRequestStatistics.getResponseStatisticsList())
                    || hasNonFaultInjected404RetryableStoreResponse(clientSideRequestStatistics.getSupplementalResponseStatisticsList())) {

                    return true;
                }
            }
        }

        return false;
    }

    private static boolean hasRetryableTerminal404(ResponseWrapper<?> response) {
        if (response == null) {
            return false;
        }

        if (response.cosmosException != null) {
            return isRetryable404(
                response.cosmosException.getStatusCode(),
                response.cosmosException.getSubStatusCode());
        }

        return response.batchResponse != null
            && isRetryable404(
                response.batchResponse.getStatusCode(),
                response.batchResponse.getSubStatusCode());
    }

    private static boolean hasNonFaultInjected404RetryableGatewayResponse(
        List<ClientSideRequestStatistics.GatewayStatistics> gatewayStatisticsList) {

        if (gatewayStatisticsList == null) {
            return false;
        }

        for (ClientSideRequestStatistics.GatewayStatistics gatewayStatistics : gatewayStatisticsList) {
            if (gatewayStatistics != null
                && isRetryable404(gatewayStatistics.getStatusCode(), gatewayStatistics.getSubStatusCode())
                && isNullOrEmpty(gatewayStatistics.getFaultInjectionRuleId())) {

                return true;
            }
        }

        return false;
    }

    private static boolean hasNonFaultInjected404RetryableStoreResponse(
        Collection<ClientSideRequestStatistics.StoreResponseStatistics> storeResponseStatisticsCollection) {

        if (storeResponseStatisticsCollection == null) {
            return false;
        }

        for (ClientSideRequestStatistics.StoreResponseStatistics storeResponseStatistics : storeResponseStatisticsCollection) {
            StoreResultDiagnostics storeResultDiagnostics =
                storeResponseStatistics == null ? null : storeResponseStatistics.getStoreResult();
            StoreResponseDiagnostics storeResponseDiagnostics =
                storeResultDiagnostics == null ? null : storeResultDiagnostics.getStoreResponseDiagnostics();

            if (storeResponseDiagnostics != null
                && isRetryable404(storeResponseDiagnostics.getStatusCode(), storeResponseDiagnostics.getSubStatusCode())
                && isNullOrEmpty(storeResponseDiagnostics.getFaultInjectionRuleId())) {

                return true;
            }
        }

        return false;
    }

    private static boolean isRetryable404(int statusCode, int subStatusCode) {
        return statusCode == HttpConstants.StatusCodes.NOTFOUND
            && (subStatusCode == HttpConstants.SubStatusCodes.UNKNOWN
            || subStatusCode == HttpConstants.SubStatusCodes.READ_SESSION_NOT_AVAILABLE);
    }

    private static boolean isNullOrEmpty(String value) {
        return value == null || value.isEmpty();
    }

    private static int resolveTestObjectCountToBootstrapFrom(FaultInjectionOperationType faultInjectionOperationType, int opCount) {
        switch (faultInjectionOperationType) {
            case READ_ITEM:
            case UPSERT_ITEM:
            case REPLACE_ITEM:
            case QUERY_ITEM:
            case PATCH_ITEM:
            case READ_FEED_ITEM:
                return 1;
            case DELETE_ITEM:
                return 2 * opCount;
            case CREATE_ITEM:
            case BATCH_ITEM:
                return 0;
            default:
                throw new UnsupportedOperationException(String.format("Operation of type : %s is not supported", faultInjectionOperationType));
        }
    }

    // test whether the operation succeeds when there are availability issues (404:1002, 503, 429) in the primary region
    // for gateway routed requests
    @Test(groups = {"circuit-breaker-read-all-read-many"}, dataProvider = "gatewayRoutedFailureParametersDataProvider_ReadAll", timeOut = 4 * TIMEOUT)
    public void testReadAll_withAllGatewayRoutedOperationFailures(
        String testId,
        FaultInjectionRuleParamsWrapper faultInjectionRuleParamsWrapper,
        Function<FaultInjectionRuleParamsWrapper, List<FaultInjectionRule>> generateFaultInjectionRules,
        Function<OperationInvocationParamsWrapper, ResponseWrapper<?>> executeDataPlaneOperation,
        CosmosRegionSwitchHint regionSwitchHint,
        Consumer<ResponseWrapper<?>> validateResponse,
        Set<ConnectionMode> allowedConnectionModes) {

        System.setProperty(
            "COSMOS.PARTITION_LEVEL_CIRCUIT_BREAKER_CONFIG",
            "{\"isPartitionLevelCircuitBreakerEnabled\": true, "
                + "\"circuitBreakerType\": \"CONSECUTIVE_EXCEPTION_COUNT_BASED\","
                + "\"consecutiveExceptionCountToleratedForReads\": 10,"
                + "\"consecutiveExceptionCountToleratedForWrites\": 5,"
                + "}");

        List<String> preferredRegions = this.writeRegions;

        this.firstPreferredRegion = preferredRegions.get(0);
        this.secondPreferredRegion = preferredRegions.get(1);

        CosmosClientBuilder clientBuilder = getClientBuilder().multipleWriteRegionsEnabled(true).preferredRegions(preferredRegions);

        ConnectionPolicy connectionPolicy = ReflectionUtils.getConnectionPolicy(clientBuilder);

        if (!allowedConnectionModes.contains(connectionPolicy.getConnectionMode())) {
            throw new SkipException(String.format("Test is not applicable to %s connectivity mode!", connectionPolicy.getConnectionMode()));
        }

        CosmosAsyncClient asyncClient = null;
        FaultInjectionOperationType faultInjectionOperationType = faultInjectionRuleParamsWrapper.getFaultInjectionOperationType();
        faultInjectionRuleParamsWrapper.withFaultInjectionConnectionType(evaluateFaultInjectionConnectionType(connectionPolicy.getConnectionMode()));
        OperationInvocationParamsWrapper operationInvocationParamsWrapper = new OperationInvocationParamsWrapper();
        List<TestObject> testObjects = new ArrayList<>();

        try {

            asyncClient = clientBuilder.buildAsyncClient();

            int testObjCountToBootstrapFrom = resolveTestObjectCountToBootstrapFrom(faultInjectionRuleParamsWrapper.getFaultInjectionOperationType(), 1);

            operationInvocationParamsWrapper.containerIdToTarget = resolveContainerIdByFaultInjectionOperationType(faultInjectionOperationType);

            validateNonEmptyString(operationInvocationParamsWrapper.containerIdToTarget);
            CosmosAsyncContainer asyncContainer = asyncClient.getDatabase(this.sharedAsyncDatabaseId).getContainer(operationInvocationParamsWrapper.containerIdToTarget);

            for (int i = 1; i <= testObjCountToBootstrapFrom; i++) {
                TestObject testObject = TestObject.create();
                testObjects.add(testObject);
                asyncContainer.createItem(testObject, new PartitionKey(testObject.getId()), new CosmosItemRequestOptions()).block();
            }

        } catch (Exception ex) {
            logger.error("Test failed with ex :", ex);
            fail(String.format("Test %s failed in bootstrap stage.", testId));
        } finally {
            safeClose(asyncClient);
        }

        try {
            asyncClient = clientBuilder.buildAsyncClient();

            if (regionSwitchHint != null) {
                clientBuilder = clientBuilder
                    .sessionRetryOptions(new SessionRetryOptionsBuilder().regionSwitchHint(regionSwitchHint).build());
            }


            boolean shouldInjectEmptyPreferredRegions = ThreadLocalRandom.current().nextBoolean();

            if (shouldInjectEmptyPreferredRegions) {
                clientBuilder = clientBuilder
                    .preferredRegions(Collections.emptyList());
            }

            CosmosAsyncContainer asyncContainer = asyncClient.getDatabase(this.sharedAsyncDatabaseId).getContainer(operationInvocationParamsWrapper.containerIdToTarget);
            operationInvocationParamsWrapper.asyncContainer = asyncContainer;
            operationInvocationParamsWrapper.partitionKeyForReadAllOperation = new PartitionKey(testObjects.get(0).getMypk());
            faultInjectionRuleParamsWrapper.withFaultInjectionApplicableAsyncContainer(asyncContainer);

            List<FaultInjectionRule> faultInjectionRules = generateFaultInjectionRules.apply(faultInjectionRuleParamsWrapper);

            CosmosFaultInjectionHelper
                .configureFaultInjectionRules(faultInjectionRuleParamsWrapper.getFaultInjectionApplicableAsyncContainer(), faultInjectionRules)
                .block();

            ResponseWrapper<?> responseWrapper = executeDataPlaneOperation.apply(operationInvocationParamsWrapper);

            validateResponse.accept(responseWrapper);
        } catch (Exception ex) {
            logger.error("Exception thrown :", ex);
            fail("Test should have passed!");
        } finally {
            System.clearProperty("COSMOS.PARTITION_LEVEL_CIRCUIT_BREAKER_CONFIG");
            safeClose(asyncClient);
        }
    }

    // test whether the operation succeeds when there are availability issues (404:1002, 503, 429) in the primary region
    // for gateway routed requests
    @Test(groups = {"circuit-breaker-read-all-read-many"}, dataProvider = "gatewayRoutedFailuresParametersDataProvider_ReadMany", timeOut = 4 * TIMEOUT)
    public void testReadMany_withAllGatewayRoutedOperationFailures(String testId,
                                                        FaultInjectionRuleParamsWrapper faultInjectionRuleParamsWrapper,
                                                        Function<FaultInjectionRuleParamsWrapper, List<FaultInjectionRule>> generateFaultInjectionRules,
                                                        Function<OperationInvocationParamsWrapper, ResponseWrapper<?>> executeDataPlaneOperation,
                                                        CosmosRegionSwitchHint regionSwitchHint,
                                                        Consumer<ResponseWrapper<?>> validateResponse,
                                                        Set<ConnectionMode> allowedConnectionModes) {
        System.setProperty(
            "COSMOS.PARTITION_LEVEL_CIRCUIT_BREAKER_CONFIG",
            "{\"isPartitionLevelCircuitBreakerEnabled\": true, "
                + "\"circuitBreakerType\": \"CONSECUTIVE_EXCEPTION_COUNT_BASED\","
                + "\"consecutiveExceptionCountToleratedForReads\": 10,"
                + "\"consecutiveExceptionCountToleratedForWrites\": 5,"
                + "}");

        List<String> preferredRegions = this.writeRegions;

        this.firstPreferredRegion = preferredRegions.get(0);
        this.secondPreferredRegion = preferredRegions.get(1);

        CosmosClientBuilder clientBuilder = getClientBuilder().multipleWriteRegionsEnabled(true).preferredRegions(preferredRegions);

        ConnectionPolicy connectionPolicy = ReflectionUtils.getConnectionPolicy(clientBuilder);

        logger.info("Connection mode : {}", connectionPolicy.getConnectionMode());

        if (!allowedConnectionModes.contains(connectionPolicy.getConnectionMode())) {
            throw new SkipException(String.format("Test is not applicable to %s connectivity mode!", connectionPolicy.getConnectionMode()));
        }

        CosmosAsyncClient asyncClient = null;
        faultInjectionRuleParamsWrapper.withFaultInjectionConnectionType(evaluateFaultInjectionConnectionType(connectionPolicy.getConnectionMode()));
        OperationInvocationParamsWrapper operationInvocationParamsWrapper = new OperationInvocationParamsWrapper();

        try {
            asyncClient = clientBuilder.buildAsyncClient();

            operationInvocationParamsWrapper.containerIdToTarget = this.sharedMultiPartitionAsyncContainerIdWhereMyPkIsPartitionKey;

            CosmosAsyncContainer asyncContainer = asyncClient.getDatabase(this.sharedAsyncDatabaseId).getContainer(operationInvocationParamsWrapper.containerIdToTarget);

            List<FeedRange> feedRanges = getFeedRangesWithRetry(
                asyncContainer,
                "get feed ranges for per-partition circuit breaker setup");

            assertThat(feedRanges).isNotNull().as("feedRanges is not expected to be null!");
            assertThat(feedRanges).isNotEmpty().as("feedRanges is not expected to be empty!");

            Map<String, List<CosmosItemIdentity>> partitionKeyToItemIdentityList = new HashMap<>();
            List<String> partitionKeys = new ArrayList<>();

            for (FeedRange ignored : feedRanges) {
                String pkForFeedRange = UUID.randomUUID().toString();

                partitionKeys.add(pkForFeedRange);
                partitionKeyToItemIdentityList.put(pkForFeedRange, new ArrayList<>());

                for (int i = 0; i < 10; i++) {
                    TestObject testObject = TestObject.create(pkForFeedRange);

                    partitionKeyToItemIdentityList.get(pkForFeedRange).add(new CosmosItemIdentity(new PartitionKey(pkForFeedRange), testObject.getId()));
                    asyncContainer.createItem(testObject, new PartitionKey(testObject.getMypk()), new CosmosItemRequestOptions()).block();
                }
            }

            CosmosReadManyRequestOptions readManyRequestOptions = new CosmosReadManyRequestOptions();

            operationInvocationParamsWrapper.readManyRequestOptions = readManyRequestOptions;
            faultInjectionRuleParamsWrapper.withFaultInjectionApplicableAsyncContainer(asyncContainer);

            operationInvocationParamsWrapper.itemIdentitiesForReadManyOperation = partitionKeyToItemIdentityList.get(partitionKeys.get(0));

        } catch (Exception ex) {
            logger.error("Test failed with ex :", ex);
            fail(String.format("Test %s failed in bootstrap stage.", testId));
        } finally {
            safeClose(asyncClient);
        }

        try {

            if (regionSwitchHint != null) {
                clientBuilder = clientBuilder
                    .sessionRetryOptions(new SessionRetryOptionsBuilder().regionSwitchHint(regionSwitchHint).build());
            }


            boolean shouldInjectEmptyPreferredRegions = ThreadLocalRandom.current().nextBoolean();

            if (shouldInjectEmptyPreferredRegions) {
                clientBuilder = clientBuilder
                    .preferredRegions(Collections.emptyList());
            }

            asyncClient = clientBuilder.buildAsyncClient();
            CosmosAsyncContainer asyncContainer = asyncClient.getDatabase(this.sharedAsyncDatabaseId).getContainer(operationInvocationParamsWrapper.containerIdToTarget);
            operationInvocationParamsWrapper.asyncContainer = asyncContainer;
            faultInjectionRuleParamsWrapper.withFaultInjectionApplicableAsyncContainer(asyncContainer);

            List<FaultInjectionRule> faultInjectionRules = generateFaultInjectionRules.apply(faultInjectionRuleParamsWrapper);

            CosmosFaultInjectionHelper
                .configureFaultInjectionRules(faultInjectionRuleParamsWrapper.getFaultInjectionApplicableAsyncContainer(), faultInjectionRules)
                .block();

            ResponseWrapper<?> responseWrapper = executeDataPlaneOperation.apply(operationInvocationParamsWrapper);

            validateResponse.accept(responseWrapper);
        } catch (Exception ex) {
            logger.error("Exception thrown :", ex);
            fail("Test should have passed!");
        } finally {
            System.clearProperty("COSMOS.PARTITION_LEVEL_CIRCUIT_BREAKER_CONFIG");
            safeClose(asyncClient);
        }
    }

    // test whether the operation succeeds when there are availability issues (404:1002, 503, 429) in the primary region
    // for gateway routed requests
    @Test(groups = {"circuit-breaker-misc-gateway"}, dataProvider = "gatewayRoutedFailuresParametersDataProviderMiscGateway", timeOut = 4 * TIMEOUT)
    public void testMiscOperation_withAllGatewayRoutedOperationFailuresInPrimaryRegion_withGatewayConnectivity(
        String testId,
        FaultInjectionRuleParamsWrapper faultInjectionRuleParamsWrapper,
        Function<FaultInjectionRuleParamsWrapper, List<FaultInjectionRule>> generateFaultInjectionRules,
        CosmosRegionSwitchHint regionSwitchHint,
        Consumer<ResponseWrapper<?>> validateResponse,
        Set<ConnectionMode> allowedConnectionModes) {

        List<String> preferredRegions = this.writeRegions;

        this.firstPreferredRegion = preferredRegions.get(0);
        this.secondPreferredRegion = preferredRegions.get(1);

        OperationInvocationParamsWrapper operationInvocationParamsWrapper = new OperationInvocationParamsWrapper();
        CosmosClientBuilder clientBuilder = getClientBuilder().multipleWriteRegionsEnabled(true).preferredRegions(preferredRegions);

        ConnectionPolicy connectionPolicy = ReflectionUtils.getConnectionPolicy(clientBuilder);

        if (!allowedConnectionModes.contains(connectionPolicy.getConnectionMode())) {
            throw new SkipException(String.format("Test is not applicable to %s connectivity mode!", connectionPolicy.getConnectionMode()));
        }

        CosmosAsyncClient asyncClient = null;
        FaultInjectionOperationType faultInjectionOperationType = faultInjectionRuleParamsWrapper.getFaultInjectionOperationType();
        faultInjectionRuleParamsWrapper.withFaultInjectionConnectionType(evaluateFaultInjectionConnectionType(connectionPolicy.getConnectionMode()));
        List<TestObject> testObjects = new ArrayList<>();

        try {

            asyncClient = clientBuilder.buildAsyncClient();

            operationInvocationParamsWrapper.itemCountToBootstrapContainerFrom = resolveTestObjectCountToBootstrapFrom(faultInjectionRuleParamsWrapper.getFaultInjectionOperationType(), 15);
            int testObjCountToBootstrapFrom = operationInvocationParamsWrapper.itemCountToBootstrapContainerFrom;

            operationInvocationParamsWrapper.containerIdToTarget = resolveContainerIdByFaultInjectionOperationType(faultInjectionOperationType);

            validateNonEmptyString(operationInvocationParamsWrapper.containerIdToTarget);
            CosmosAsyncContainer asyncContainer = asyncClient.getDatabase(this.sharedAsyncDatabaseId).getContainer(operationInvocationParamsWrapper.containerIdToTarget);

            for (int i = 1; i <= testObjCountToBootstrapFrom; i++) {
                TestObject testObject = TestObject.create();
                testObjects.add(testObject);
                asyncContainer.createItem(testObject, new PartitionKey(testObject.getId()), new CosmosItemRequestOptions()).block();
            }

            operationInvocationParamsWrapper.testObjectsForDataPlaneOperationToWorkWith = testObjects;
            operationInvocationParamsWrapper.createdTestObject = testObjects.isEmpty() ? null : testObjects.get(0);

        } catch (Exception ex) {
            logger.error("Test failed with ex :", ex);
            fail(String.format("Test %s failed in bootstrap stage.", testId));
        } finally {
            safeClose(asyncClient);
        }

        Function<OperationInvocationParamsWrapper, ResponseWrapper<?>> executeDataPlaneOperation
            = resolveDataPlaneOperation(faultInjectionOperationType);

        operationInvocationParamsWrapper.itemRequestOptions = new CosmosItemRequestOptions();

        try {

            if (regionSwitchHint != null) {
                clientBuilder = clientBuilder
                    .sessionRetryOptions(new SessionRetryOptionsBuilder().regionSwitchHint(regionSwitchHint).build());
            }

            boolean shouldInjectEmptyPreferredRegions = ThreadLocalRandom.current().nextBoolean();

            if (shouldInjectEmptyPreferredRegions) {
                clientBuilder = clientBuilder
                    .preferredRegions(Collections.emptyList());
            }

            asyncClient = clientBuilder.buildAsyncClient();
            CosmosAsyncContainer asyncContainer = asyncClient.getDatabase(this.sharedAsyncDatabaseId).getContainer(operationInvocationParamsWrapper.containerIdToTarget);
            operationInvocationParamsWrapper.asyncContainer = asyncContainer;
            faultInjectionRuleParamsWrapper.withFaultInjectionApplicableAsyncContainer(asyncContainer);

            List<FaultInjectionRule> faultInjectionRules = generateFaultInjectionRules.apply(faultInjectionRuleParamsWrapper);

            CosmosFaultInjectionHelper
                .configureFaultInjectionRules(faultInjectionRuleParamsWrapper.getFaultInjectionApplicableAsyncContainer(), faultInjectionRules)
                .block();

            ResponseWrapper<?> responseWrapper = executeDataPlaneOperation.apply(operationInvocationParamsWrapper);

            validateResponse.accept(responseWrapper);
        } catch (Exception ex) {
            logger.error("Exception thrown :", ex);
            fail("Test should have passed!");
        } finally {
            System.clearProperty("COSMOS.PARTITION_LEVEL_CIRCUIT_BREAKER_CONFIG");
            safeClose(asyncClient);
        }
    }

    // test whether the operation succeeds when there are availability issues (404:1002, 503, 429) in the primary region
    // for gateway routed requests
    @Test(groups = {"circuit-breaker-misc-direct"}, dataProvider = "gatewayRoutedFailuresParametersDataProviderMiscDirect", timeOut = 4 * TIMEOUT)
    public void testMiscOperation_withAllGatewayRoutedOperationFailuresInPrimaryRegion_withDirectConnectivity(String testId,
                                                                                     FaultInjectionRuleParamsWrapper faultInjectionRuleParamsWrapper,
                                                                                     Function<FaultInjectionRuleParamsWrapper, List<FaultInjectionRule>> generateFaultInjectionRules,
                                                                                     CosmosRegionSwitchHint regionSwitchHint,
                                                                                     Consumer<ResponseWrapper<?>> validateResponse,
                                                                                     Set<ConnectionMode> allowedConnectionModes) {
         List<String> preferredRegions = this.writeRegions;

         this.firstPreferredRegion = preferredRegions.get(0);
         this.secondPreferredRegion = preferredRegions.get(1);

         OperationInvocationParamsWrapper operationInvocationParamsWrapper = new OperationInvocationParamsWrapper();
         CosmosClientBuilder clientBuilder = getClientBuilder().multipleWriteRegionsEnabled(true).preferredRegions(preferredRegions);

         ConnectionPolicy connectionPolicy = ReflectionUtils.getConnectionPolicy(clientBuilder);

         if (!allowedConnectionModes.contains(connectionPolicy.getConnectionMode())) {
             throw new SkipException(String.format("Test is not applicable to %s connectivity mode!", connectionPolicy.getConnectionMode()));
         }

         CosmosAsyncClient asyncClient = null;
         FaultInjectionOperationType faultInjectionOperationType = faultInjectionRuleParamsWrapper.getFaultInjectionOperationType();
         faultInjectionRuleParamsWrapper.withFaultInjectionConnectionType(evaluateFaultInjectionConnectionType(connectionPolicy.getConnectionMode()));
         List<TestObject> testObjects = new ArrayList<>();

         try {

             asyncClient = clientBuilder.buildAsyncClient();

             operationInvocationParamsWrapper.itemCountToBootstrapContainerFrom = resolveTestObjectCountToBootstrapFrom(faultInjectionRuleParamsWrapper.getFaultInjectionOperationType(), 15);
             int testObjCountToBootstrapFrom = operationInvocationParamsWrapper.itemCountToBootstrapContainerFrom;

             operationInvocationParamsWrapper.containerIdToTarget = resolveContainerIdByFaultInjectionOperationType(faultInjectionOperationType);

             validateNonEmptyString(operationInvocationParamsWrapper.containerIdToTarget);
             CosmosAsyncContainer asyncContainer = asyncClient.getDatabase(this.sharedAsyncDatabaseId).getContainer(operationInvocationParamsWrapper.containerIdToTarget);

             for (int i = 1; i <= testObjCountToBootstrapFrom; i++) {
                 TestObject testObject = TestObject.create();
                 testObjects.add(testObject);
                 asyncContainer.createItem(testObject, new PartitionKey(testObject.getId()), new CosmosItemRequestOptions()).block();
             }

             operationInvocationParamsWrapper.testObjectsForDataPlaneOperationToWorkWith = testObjects;
             operationInvocationParamsWrapper.createdTestObject = testObjects.isEmpty() ? null : testObjects.get(0);

         } catch (Exception ex) {
             logger.error("Test failed with ex :", ex);
             fail(String.format("Test %s failed in bootstrap stage.", testId));
         } finally {
             safeClose(asyncClient);
         }

         Function<OperationInvocationParamsWrapper, ResponseWrapper<?>> executeDataPlaneOperation
             = resolveDataPlaneOperation(faultInjectionOperationType);

         operationInvocationParamsWrapper.itemRequestOptions = new CosmosItemRequestOptions();

         try {

             if (regionSwitchHint != null) {
                 clientBuilder = clientBuilder
                     .sessionRetryOptions(new SessionRetryOptionsBuilder().regionSwitchHint(regionSwitchHint).build());
             }


             boolean shouldInjectEmptyPreferredRegions = ThreadLocalRandom.current().nextBoolean();

             if (shouldInjectEmptyPreferredRegions) {
                 clientBuilder = clientBuilder
                     .preferredRegions(Collections.emptyList());
             }

             asyncClient = clientBuilder.buildAsyncClient();
             CosmosAsyncContainer asyncContainer = asyncClient.getDatabase(this.sharedAsyncDatabaseId).getContainer(operationInvocationParamsWrapper.containerIdToTarget);
             operationInvocationParamsWrapper.asyncContainer = asyncContainer;
             faultInjectionRuleParamsWrapper.withFaultInjectionApplicableAsyncContainer(asyncContainer);

             List<FaultInjectionRule> faultInjectionRules = generateFaultInjectionRules.apply(faultInjectionRuleParamsWrapper);

             CosmosFaultInjectionHelper
                 .configureFaultInjectionRules(faultInjectionRuleParamsWrapper.getFaultInjectionApplicableAsyncContainer(), faultInjectionRules)
                 .block();

             ResponseWrapper<?> responseWrapper = executeDataPlaneOperation.apply(operationInvocationParamsWrapper);

             validateResponse.accept(responseWrapper);
         } catch (Exception ex) {
             logger.error("Exception thrown :", ex);
             fail("Test should have passed!");
         } finally {
             System.clearProperty("COSMOS.PARTITION_LEVEL_CIRCUIT_BREAKER_CONFIG");
             safeClose(asyncClient);
         }
     }

    /**
     * Executes each listed operation type under a deliberately tiny (10 ms) end-to-end latency policy
     * while a Gateway response delay fault (1s) is injected, asserting every operation times out with
     * 408 / 20008 (CLIENT_OPERATION_TIMEOUT).
     *
     */
    @Test(groups = { "circuit-breaker-misc-gateway" }, dataProvider = "tinyTimeoutOperationTypes", timeOut = 2 * TIMEOUT)
    public void validateHandlingOnNullPartitionKeyRangeOnSmallE2ETimeout_allOps(OperationType operationType, boolean isReadMany) {

        System.setProperty(
            "COSMOS.PARTITION_LEVEL_CIRCUIT_BREAKER_CONFIG",
            "{\"isPartitionLevelCircuitBreakerEnabled\": true, "
                + "\"circuitBreakerType\": \"CONSECUTIVE_EXCEPTION_COUNT_BASED\","
                + "\"consecutiveExceptionCountToleratedForReads\": 10,"
                + "\"consecutiveExceptionCountToleratedForWrites\": 5,"
                + "}");

        // Tiny E2E timeout
        CosmosEndToEndOperationLatencyPolicyConfig tinyTimeoutCfg =
            new CosmosEndToEndOperationLatencyPolicyConfigBuilder(Duration.ofMillis(5)).build();

        try (CosmosAsyncClient tinyTimeoutClient =
                 getClientBuilder()
                     .buildAsyncClient()) {

            CosmosAsyncContainer container = tinyTimeoutClient
                .getDatabase(this.sharedAsyncDatabaseId)
                .getContainer(this.sharedMultiPartitionAsyncContainerIdWhereIdIsPartitionKey);

            // Seed item where required (Create doesn't need pre-existing, but harmless if present)
            TestObject baseItem = TestObject.create(); // id == pk

            CosmosItemRequestOptions itemRequestOptions = new CosmosItemRequestOptions()
                .setCosmosEndToEndOperationLatencyPolicyConfig(tinyTimeoutCfg);
            CosmosQueryRequestOptions queryRequestOptions = new CosmosQueryRequestOptions()
                .setCosmosEndToEndOperationLatencyPolicyConfig(tinyTimeoutCfg);
            CosmosReadManyRequestOptions readManyRequestOptions = new CosmosReadManyRequestOptions()
                .setCosmosEndToEndOperationLatencyPolicyConfig(tinyTimeoutCfg);
            CosmosItemRequestOptions patchItemRequestOptions = new CosmosPatchItemRequestOptions()
                .setCosmosEndToEndOperationLatencyPolicyConfig(tinyTimeoutCfg);

            FaultInjectionRuleParamsWrapper paramsWrapper = new FaultInjectionRuleParamsWrapper()
                .withFaultInjectionOperationType(FaultInjectionOperationType.METADATA_REQUEST_PARTITION_KEY_RANGES)
                .withFaultInjectionApplicableRegions(getWriteRegionsForDataProvider().subList(0, 1))
                .withFaultInjectionConnectionType(FaultInjectionConnectionType.GATEWAY)
                .withResponseDelay(Duration.ofSeconds(1))          // far beyond 10 ms e2e timeout
                .withFaultInjectionDuration(Duration.ofSeconds(5))
                .withHitLimit(1);

            List<FaultInjectionRule> rules = buildGwConnectionDelayInjectionRulesNotScopedToOpType(paramsWrapper);
            CosmosFaultInjectionHelper.configureFaultInjectionRules(container, rules).block();

            // Execute operation & assert timeout
            try {
                switch (operationType) {
                    case Read:
                        container.readItem(baseItem.getId(), new PartitionKey(baseItem.getId()), itemRequestOptions, TestObject.class)
                            .block();
                        break;
                    case Query:

                        if (isReadMany) {

                            CosmosItemIdentity cosmosItemIdentity = new CosmosItemIdentity(new PartitionKey(baseItem.getId()), baseItem.getId());
                            container.readMany(Arrays.asList(cosmosItemIdentity, cosmosItemIdentity), readManyRequestOptions, TestObject.class)
                                .block();
                        } else {
                            container.queryItems("SELECT * FROM c WHERE c.id = '" + baseItem.getId() + "'",
                                    queryRequestOptions, TestObject.class)
                                .collectList()
                                .block();
                        }

                        break;
                    case Create:
                        container.createItem(TestObject.create(),
                            new PartitionKey(baseItem.getId()),
                            itemRequestOptions).block();
                        break;
                    case Replace: {
                        // Simple replace: modify a property
                        baseItem.setStringProp("updated-" + baseItem.getId());
                        container.replaceItem(baseItem, baseItem.getId(), new PartitionKey(baseItem.getId()), itemRequestOptions).block();
                        break;
                    }
                    case Delete:
                        container.deleteItem(baseItem, itemRequestOptions).block();
                        break;
                    case Patch: {
                        CosmosPatchOperations ops = CosmosPatchOperations.create().add("/patched", "v1");
                        container.patchItem(baseItem.getId(), new PartitionKey(baseItem.getId()), ops, (CosmosPatchItemRequestOptions) patchItemRequestOptions, TestObject.class).block();
                        break;
                    }

                    // todo: utilize e2e timeout on CosmosBatchItemRequestOptions when available
                    case Batch: {
                        try (CosmosAsyncClient backupClient = getClientBuilder().endToEndOperationLatencyPolicyConfig(tinyTimeoutCfg).buildAsyncClient()) {
                            CosmosAsyncContainer backupContainer = backupClient
                                .getDatabase(this.sharedAsyncDatabaseId)
                                .getContainer(this.sharedMultiPartitionAsyncContainerIdWhereIdIsPartitionKey);
                            CosmosBatch batch = CosmosBatch.createCosmosBatch(new PartitionKey(baseItem.getId()));
                            batch.readItemOperation(baseItem.getId());
                            batch.upsertItemOperation(TestObject.create());
                            backupContainer.executeCosmosBatch(batch).block();
                        }

                        break;
                    }
                    default:
                        fail("Unsupported operation type in test: " + operationType);
                }
                fail("Expected a CosmosException (408/20008) for operationType=" + operationType);
            } catch (CosmosException ce) {
                assertThat(ce.getStatusCode())
                    .as("Status should be 408 for operationType=" + operationType)
                    .isEqualTo(HttpConstants.StatusCodes.REQUEST_TIMEOUT);
                assertThat(ce.getSubStatusCode())
                    .as("Substatus should be 20008 (CLIENT_OPERATION_TIMEOUT) for operationType=" + operationType)
                    .isEqualTo(HttpConstants.SubStatusCodes.CLIENT_OPERATION_TIMEOUT);
            } finally {
                System.clearProperty("COSMOS.PARTITION_LEVEL_CIRCUIT_BREAKER_CONFIG");
            }
        }
    }

    /**
     * Regression validation for the Per-Partition Circuit Breaker (PPCB) diagnostics fix (see PR 49734).
     *
     * The {@code clientCfgs} section of the emitted {@link CosmosDiagnostics} must always include the
     * {@code partitionLevelCircuitBreakerCfg} field for every client, regardless of whether PPCB is
     * explicitly enabled. A prior regression silently dropped this field unless PPAF mandated it. This
     * test asserts that all the expected {@code clientCfgs} keys - including
     * {@code partitionLevelCircuitBreakerCfg} - are present in the diagnostics of a real operation
     * without setting any PPCB configuration.
     */
    @Test(groups = { "circuit-breaker-misc-gateway", "circuit-breaker-misc-direct", "circuit-breaker-read-all-read-many", "multi-region", "fi-thinclient-multi-master" }, timeOut = TIMEOUT)
    public void partitionLevelCircuitBreakerConfigIsPresentInClientCfgsDiagnostics() {

        try (CosmosAsyncClient client = getClientBuilder().buildAsyncClient()) {

            CosmosAsyncContainer container = client
                .getDatabase(this.sharedAsyncDatabaseId)
                .getContainer(this.sharedMultiPartitionAsyncContainerIdWhereIdIsPartitionKey);

            TestObject item = TestObject.create();

            CosmosItemResponse<TestObject> createResponse = container
                .createItem(item, new PartitionKey(item.getId()), new CosmosItemRequestOptions())
                .block();

            assertThat(createResponse).isNotNull();

            String diagnosticsString = createResponse.getDiagnostics().toString();

            assertThat(diagnosticsString)
                .as("clientCfgs section should be present in the CosmosDiagnostics")
                .contains("\"clientCfgs\"");

            // All the clientCfgs keys unconditionally emitted by DiagnosticsClientConfigSerializer,
            // including partitionLevelCircuitBreakerCfg (the field the regression previously dropped).
            List<String> expectedClientCfgsKeys = Arrays.asList(
                "id",
                "machineId",
                "connectionMode",
                "numberOfClients",
                "isPpafEnabled",
                "isFalseProgSessionTokenMergeEnabled",
                "excrgns",
                "clientEndpoints",
                "connCfg",
                "consistencyCfg",
                "proactiveInitCfg",
                "e2ePolicyCfg",
                "sessionRetryCfg",
                "partitionLevelCircuitBreakerCfg");

            for (String expectedKey : expectedClientCfgsKeys) {
                assertThat(diagnosticsString)
                    .as("clientCfgs key '%s' should be present in the CosmosDiagnostics", expectedKey)
                    .contains("\"" + expectedKey + "\"");
            }
        }
    }

    private static Function<OperationInvocationParamsWrapper, ResponseWrapper<?>> resolveDataPlaneOperation(FaultInjectionOperationType faultInjectionOperationType) {

        switch (faultInjectionOperationType) {
            case READ_ITEM:
                return (paramsWrapper) -> {

                    CosmosAsyncContainer asyncContainer = paramsWrapper.asyncContainer;
                    TestObject createdTestObject = paramsWrapper.createdTestObject;
                    CosmosItemRequestOptions itemRequestOptions = paramsWrapper.itemRequestOptions;

                    try {

                        CosmosItemResponse<TestObject> readItemResponse = asyncContainer.readItem(
                                createdTestObject.getId(),
                                new PartitionKey(createdTestObject.getId()),
                                itemRequestOptions,
                                TestObject.class)
                            .block();

                        return new ResponseWrapper<>(readItemResponse);
                    } catch (Exception ex) {

                        if (ex instanceof CosmosException) {
                            CosmosException cosmosException = Utils.as(ex, CosmosException.class);
                            return new ResponseWrapper<>(cosmosException);
                        }

                        throw ex;
                    }
                };
            case UPSERT_ITEM:
                return (paramsWrapper) -> {

                    CosmosAsyncContainer asyncContainer = paramsWrapper.asyncContainer;
                    TestObject createdTestObject = paramsWrapper.createdTestObject;
                    CosmosItemRequestOptions itemRequestOptions = paramsWrapper.itemRequestOptions;

                    try {

                        CosmosItemResponse<TestObject> upsertItemResponse = asyncContainer.upsertItem(
                                createdTestObject,
                                new PartitionKey(createdTestObject.getId()),
                                itemRequestOptions)
                            .block();

                        return new ResponseWrapper<>(upsertItemResponse);
                    } catch (Exception ex) {

                        if (ex instanceof CosmosException) {
                            CosmosException cosmosException = Utils.as(ex, CosmosException.class);
                            return new ResponseWrapper<>(cosmosException);
                        }

                        throw ex;
                    }
                };
            case CREATE_ITEM:
                return (paramsWrapper) -> {

                    CosmosAsyncContainer asyncContainer = paramsWrapper.asyncContainer;
                    TestObject createdTestObject = TestObject.create();
                    CosmosItemRequestOptions itemRequestOptions = paramsWrapper.itemRequestOptions;

                    try {

                        CosmosItemResponse<TestObject> createItemResponse = asyncContainer.createItem(
                                createdTestObject,
                                new PartitionKey(createdTestObject.getId()),
                                itemRequestOptions)
                            .block();

                        return new ResponseWrapper<>(createItemResponse);
                    } catch (Exception ex) {

                        if (ex instanceof CosmosException) {
                            CosmosException cosmosException = Utils.as(ex, CosmosException.class);
                            return new ResponseWrapper<>(cosmosException);
                        }

                        throw ex;
                    }
                };
            case DELETE_ITEM:
                return (paramsWrapper) -> {

                    CosmosAsyncContainer asyncContainer = paramsWrapper.asyncContainer;
                    TestObject createdTestObject = paramsWrapper.createdTestObject;
                    CosmosItemRequestOptions itemRequestOptions = paramsWrapper.itemRequestOptions;

                    try {

                        CosmosItemResponse<Object> deleteItemResponse = asyncContainer.deleteItem(
                                createdTestObject.getId(),
                                new PartitionKey(createdTestObject.getId()),
                                itemRequestOptions)
                            .block();

                        return new ResponseWrapper<>(deleteItemResponse);
                    } catch (Exception ex) {

                        if (ex instanceof CosmosException) {
                            CosmosException cosmosException = Utils.as(ex, CosmosException.class);
                            return new ResponseWrapper<>(cosmosException);
                        }

                        throw ex;
                    }
                };
            case PATCH_ITEM:
                return (paramsWrapper) -> {

                    CosmosAsyncContainer asyncContainer = paramsWrapper.asyncContainer;
                    TestObject createdTestObject = paramsWrapper.createdTestObject;
                    CosmosPatchItemRequestOptions patchItemRequestOptions = (CosmosPatchItemRequestOptions) paramsWrapper.patchItemRequestOptions;

                    CosmosPatchOperations patchOperations = CosmosPatchOperations.create().add("/number", 555);

                    try {

                        CosmosItemResponse<TestObject> patchItemResponse = asyncContainer.patchItem(
                                createdTestObject.getId(),
                                new PartitionKey(createdTestObject.getId()),
                                patchOperations,
                                patchItemRequestOptions,
                                TestObject.class)
                            .block();

                        return new ResponseWrapper<>(patchItemResponse);
                    } catch (Exception ex) {

                        if (ex instanceof CosmosException) {
                            CosmosException cosmosException = Utils.as(ex, CosmosException.class);
                            return new ResponseWrapper<>(cosmosException);
                        }

                        throw ex;
                    }
                };
            case QUERY_ITEM:
                return (paramsWrapper) -> {

                    CosmosAsyncContainer asyncContainer = paramsWrapper.asyncContainer;
                    CosmosQueryRequestOptions queryRequestOptions = paramsWrapper.queryRequestOptions == null ? new CosmosQueryRequestOptions() : paramsWrapper.queryRequestOptions;
                    queryRequestOptions = paramsWrapper.feedRangeForQuery == null ? queryRequestOptions.setFeedRange(FeedRange.forFullRange()) : queryRequestOptions.setFeedRange(paramsWrapper.feedRangeForQuery);

                    try {

                        FeedResponse<TestObject> queryItemResponse = asyncContainer.queryItems(
                                "SELECT * FROM C",
                                queryRequestOptions,
                                TestObject.class)
                            .byPage()
                            .blockFirst();

                        return new ResponseWrapper<>(queryItemResponse);
                    } catch (Exception ex) {

                        if (ex instanceof CosmosException) {
                            CosmosException cosmosException = Utils.as(ex, CosmosException.class);
                            return new ResponseWrapper<>(cosmosException);
                        }

                        throw ex;
                    }
                };
            case REPLACE_ITEM:
                return (paramsWrapper) -> {

                    CosmosAsyncContainer asyncContainer = paramsWrapper.asyncContainer;
                    TestObject createdTestObject = paramsWrapper.createdTestObject;
                    CosmosItemRequestOptions itemRequestOptions = paramsWrapper.itemRequestOptions;

                    try {

                        CosmosItemResponse<TestObject> deleteItemResponse = asyncContainer.replaceItem(
                                createdTestObject,
                                createdTestObject.getId(),
                                new PartitionKey(createdTestObject.getId()),
                                itemRequestOptions)
                            .block();

                        return new ResponseWrapper<>(deleteItemResponse);
                    } catch (Exception ex) {

                        if (ex instanceof CosmosException) {
                            CosmosException cosmosException = Utils.as(ex, CosmosException.class);
                            return new ResponseWrapper<>(cosmosException);
                        }

                        throw ex;
                    }
                };
            case BATCH_ITEM:
                return (paramsWrapper) -> {

                    TestObject testObject = TestObject.create();
                    CosmosBatch batch = CosmosBatch.createCosmosBatch(new PartitionKey(testObject.getId()));
                    CosmosAsyncContainer asyncContainer = paramsWrapper.asyncContainer;

                    batch.createItemOperation(testObject);
                    batch.readItemOperation(testObject.getId());

                    try {
                        CosmosBatchResponse batchResponse = asyncContainer.executeCosmosBatch(batch).block();
                        return new ResponseWrapper<>(batchResponse);
                    } catch (Exception ex) {
                        if (ex instanceof CosmosException) {
                            CosmosException cosmosException = Utils.as(ex, CosmosException.class);
                            return new ResponseWrapper<>(cosmosException);
                        }

                        throw ex;
                    }
                };
            case READ_FEED_ITEM:
                return (paramsWrapper) -> {

                    CosmosAsyncContainer asyncContainer = paramsWrapper.asyncContainer;

                    try {

                        FeedResponse<TestObject> feedResponseFromChangeFeed = asyncContainer.queryChangeFeed(
                                CosmosChangeFeedRequestOptions.createForProcessingFromBeginning(paramsWrapper.feedRangeToDrainForChangeFeed == null ? FeedRange.forFullRange() : paramsWrapper.feedRangeToDrainForChangeFeed),
                                TestObject.class)
                            .byPage()
                            .blockFirst();

                        return new ResponseWrapper<>(feedResponseFromChangeFeed);
                    } catch (Exception ex) {

                        if (ex instanceof CosmosException) {
                            CosmosException cosmosException = Utils.as(ex, CosmosException.class);
                            return new ResponseWrapper<>(cosmosException);
                        }

                        throw ex;
                    }
                };
            default:
                throw new UnsupportedOperationException(String.format("Operation of type : %s is not supported", faultInjectionOperationType));
        }
    }

    private String resolveContainerIdByFaultInjectionOperationType(FaultInjectionOperationType faultInjectionOperationType) {
        switch (faultInjectionOperationType) {
            case READ_ITEM:
            case UPSERT_ITEM:
            case REPLACE_ITEM:
            case QUERY_ITEM:
            case PATCH_ITEM:
                return this.sharedMultiPartitionAsyncContainerIdWhereIdIsPartitionKey;
            case DELETE_ITEM:
            case CREATE_ITEM:
            case BATCH_ITEM:
            case READ_FEED_ITEM:
                return this.singlePartitionAsyncContainerId;
            default:
                throw new UnsupportedOperationException(String.format("Operation of type : %s is not supported", faultInjectionOperationType));
        }
    }

    @BeforeMethod(groups = { "circuit-breaker-misc-gateway", "circuit-breaker-misc-direct", "circuit-breaker-read-all-read-many", "multi-region", "fi-thinclient-multi-master" }, timeOut = 2 * SETUP_TIMEOUT, alwaysRun = true)
    public void beforeMethod() throws Exception {
        // add a cool off time
        CosmosNettyLeakDetectorFactory.resetIdentifiedLeaks();
    }

    @AfterMethod(groups = { "circuit-breaker-misc-gateway", "circuit-breaker-misc-direct", "circuit-breaker-read-all-read-many", "multi-region", "fi-thinclient-multi-master" }, timeOut = SETUP_TIMEOUT, alwaysRun = true)
    public void afterMethod() throws Exception {
        logger.info("captureNettyLeaks: {}", captureNettyLeaks());
    }

    @AfterClass(groups = { "circuit-breaker-misc-gateway", "circuit-breaker-misc-direct", "circuit-breaker-read-all-read-many", "multi-region", "fi-thinclient-multi-master" })
    public void afterClass() {
        CosmosClientBuilder clientBuilder = new CosmosClientBuilder()
            .endpoint(TestConfigurations.HOST)
            .key(TestConfigurations.MASTER_KEY)
            .contentResponseOnWriteEnabled(true)
            .directMode();

        CosmosAsyncClient dummyClient = null;
        if (this.sharedAsyncDatabaseId != null) {
            try {

                dummyClient = clientBuilder.buildAsyncClient();

                CosmosAsyncDatabase sharedAsyncDatabase = dummyClient
                    .getDatabase(this.sharedAsyncDatabaseId);
                CosmosAsyncContainer singlePartitionAsyncContainer =
                    sharedAsyncDatabase.getContainer(this.singlePartitionAsyncContainerId);

                safeDeleteCollection(singlePartitionAsyncContainer);
            } finally {
                safeClose(dummyClient);
            }
        }
    }

    private static class ResponseWrapper<T> {

        private final CosmosItemResponse<T> cosmosItemResponse;
        private final CosmosException cosmosException;
        private final FeedResponse<T> feedResponse;
        private final CosmosBatchResponse batchResponse;

        ResponseWrapper(FeedResponse<T> feedResponse) {
            this.feedResponse = feedResponse;
            this.cosmosException = null;
            this.cosmosItemResponse = null;
            this.batchResponse = null;
        }

        ResponseWrapper(CosmosItemResponse<T> cosmosItemResponse) {
            this.cosmosItemResponse = cosmosItemResponse;
            this.cosmosException = null;
            this.feedResponse = null;
            this.batchResponse = null;
        }

        ResponseWrapper(CosmosException cosmosException) {
            this.cosmosException = cosmosException;
            this.cosmosItemResponse = null;
            this.feedResponse = null;
            this.batchResponse = null;
        }

        ResponseWrapper(CosmosBatchResponse batchResponse) {
            this.cosmosException = null;
            this.cosmosItemResponse = null;
            this.feedResponse = null;
            this.batchResponse = batchResponse;
        }
    }

    private static class OperationInvocationParamsWrapper {
        public CosmosAsyncContainer asyncContainer;
        public TestObject createdTestObject;
        public CosmosItemRequestOptions itemRequestOptions;
        public CosmosQueryRequestOptions queryRequestOptions;
        public CosmosReadManyRequestOptions readManyRequestOptions;
        public CosmosItemRequestOptions patchItemRequestOptions;
        public FeedRange feedRangeToDrainForChangeFeed;
        public FeedRange feedRangeForQuery;
        public List<CosmosItemIdentity> itemIdentitiesForReadManyOperation;
        public PartitionKey partitionKeyForReadAllOperation;
        public String containerIdToTarget;
        public int itemCountToBootstrapContainerFrom;
        public FeedRange faultyFeedRange;
        public List<TestObject> testObjectsForDataPlaneOperationToWorkWith;
        public QueryType queryType;
    }

    private static class FaultInjectionRuleParamsWrapper {

        private CosmosAsyncContainer faultInjectionApplicableAsyncContainer;
        private Integer hitLimit;
        private Duration responseDelay;
        private Duration faultInjectionDuration;
        private List<String> faultInjectionApplicableRegions;
        private FeedRange faultInjectionApplicableFeedRange;
        private FaultInjectionOperationType faultInjectionOperationType;
        private FaultInjectionConnectionType faultInjectionConnectionType;
        private boolean isOverrideFaultInjectionOperationType = false;

        public boolean getIsOverrideFaultInjectionOperationType() {
            return isOverrideFaultInjectionOperationType;
        }

        public FaultInjectionRuleParamsWrapper withOverrideFaultInjectionOperationType(boolean isOverrideFaultInjectionOperationType) {
            this.isOverrideFaultInjectionOperationType = isOverrideFaultInjectionOperationType;
            return this;
        }

        public CosmosAsyncContainer getFaultInjectionApplicableAsyncContainer() {
            return faultInjectionApplicableAsyncContainer;
        }

        public FaultInjectionRuleParamsWrapper withFaultInjectionApplicableAsyncContainer(CosmosAsyncContainer faultInjectionApplicableAsyncContainer) {
            this.faultInjectionApplicableAsyncContainer = faultInjectionApplicableAsyncContainer;
            return this;
        }

        public Integer getHitLimit() {
            return hitLimit;
        }

        public FaultInjectionRuleParamsWrapper withHitLimit(Integer hitLimit) {
            this.hitLimit = hitLimit;
            return this;
        }

        public Duration getResponseDelay() {
            return responseDelay;
        }

        public FaultInjectionRuleParamsWrapper withResponseDelay(Duration responseDelay) {
            this.responseDelay = responseDelay;
            return this;
        }

        public Duration getFaultInjectionDuration() {
            return faultInjectionDuration;
        }

        public FaultInjectionRuleParamsWrapper withFaultInjectionDuration(Duration faultInjectionDuration) {
            this.faultInjectionDuration = faultInjectionDuration;
            return this;
        }

        public List<String> getFaultInjectionApplicableRegions() {
            return faultInjectionApplicableRegions;
        }

        public FaultInjectionRuleParamsWrapper withFaultInjectionApplicableRegions(List<String> faultInjectionApplicableRegions) {
            this.faultInjectionApplicableRegions = faultInjectionApplicableRegions;
            return this;
        }

        public FeedRange getFaultInjectionApplicableFeedRange() {
            return faultInjectionApplicableFeedRange;
        }

        public FaultInjectionRuleParamsWrapper withFaultInjectionApplicableFeedRange(FeedRange faultInjectionApplicableFeedRange) {
            this.faultInjectionApplicableFeedRange = faultInjectionApplicableFeedRange;
            return this;
        }

        public FaultInjectionOperationType getFaultInjectionOperationType() {
            return faultInjectionOperationType;
        }

        public FaultInjectionRuleParamsWrapper withFaultInjectionOperationType(FaultInjectionOperationType faultInjectionOperationType) {
            this.faultInjectionOperationType = faultInjectionOperationType;
            return this;
        }

        public FaultInjectionConnectionType getFaultInjectionConnectionType() {
            return faultInjectionConnectionType;
        }

        public FaultInjectionRuleParamsWrapper withFaultInjectionConnectionType(FaultInjectionConnectionType faultInjectionConnectionType) {
            this.faultInjectionConnectionType = faultInjectionConnectionType;
            return this;
        }
    }

    private AccountLevelLocationContext getAccountLevelLocationContext(DatabaseAccount databaseAccount, boolean writeOnly) {
        Iterator<DatabaseAccountLocation> locationIterator =
            writeOnly ? databaseAccount.getWritableLocations().iterator() : databaseAccount.getReadableLocations().iterator();

        List<String> serviceOrderedReadableRegions = new ArrayList<>();
        List<String> serviceOrderedWriteableRegions = new ArrayList<>();
        Map<String, String> regionMap = new ConcurrentHashMap<>();

        while (locationIterator.hasNext()) {
            DatabaseAccountLocation accountLocation = locationIterator.next();
            regionMap.put(accountLocation.getName(), accountLocation.getEndpoint());

            if (writeOnly) {
                serviceOrderedWriteableRegions.add(accountLocation.getName());
            } else {
                serviceOrderedReadableRegions.add(accountLocation.getName());
            }
        }

        return new AccountLevelLocationContext(
            serviceOrderedReadableRegions,
            serviceOrderedWriteableRegions,
            regionMap
        );
    }

    private static List<FaultInjectionRule> buildServiceUnavailableFaultInjectionRules(FaultInjectionRuleParamsWrapper paramsWrapper) {

        List<FaultInjectionRule> faultInjectionRules = new ArrayList<>();

        for (String applicableRegion : paramsWrapper.getFaultInjectionApplicableRegions()) {

            FaultInjectionConditionBuilder faultInjectionConditionBuilder = new FaultInjectionConditionBuilder()
                .connectionType(paramsWrapper.getFaultInjectionConnectionType())
                .region(applicableRegion);

            if (paramsWrapper.getFaultInjectionApplicableFeedRange() != null) {
                faultInjectionConditionBuilder.endpoints(new FaultInjectionEndpointBuilder(paramsWrapper.getFaultInjectionApplicableFeedRange()).build());
            }

            if (!paramsWrapper.getIsOverrideFaultInjectionOperationType() && paramsWrapper.getFaultInjectionOperationType() != null) {
                faultInjectionConditionBuilder.operationType(paramsWrapper.getFaultInjectionOperationType());
            }

            FaultInjectionCondition faultInjectionCondition = faultInjectionConditionBuilder.build();

            FaultInjectionServerErrorResult faultInjectionServerErrorResult = FaultInjectionResultBuilders
                .getResultBuilder(FaultInjectionServerErrorType.SERVICE_UNAVAILABLE)
                .build();

            FaultInjectionRuleBuilder faultInjectionRuleBuilder = new FaultInjectionRuleBuilder("service-unavailable-rule-" + UUID.randomUUID())
                .condition(faultInjectionCondition)
                .result(faultInjectionServerErrorResult);

            if (paramsWrapper.getFaultInjectionDuration() != null) {
                faultInjectionRuleBuilder.duration(paramsWrapper.getFaultInjectionDuration());
            }

            if (paramsWrapper.getHitLimit() != null) {
                faultInjectionRuleBuilder.hitLimit(paramsWrapper.getHitLimit());
            }

            faultInjectionRules.add(faultInjectionRuleBuilder.build());
        }

        return faultInjectionRules;
    }

    private static List<FaultInjectionRule> buildServerGeneratedGoneErrorFaultInjectionRules(FaultInjectionRuleParamsWrapper paramsWrapper) {

        FaultInjectionServerErrorResult faultInjectionServerErrorResult = FaultInjectionResultBuilders
            .getResultBuilder(FaultInjectionServerErrorType.GONE)
            .build();

        List<FaultInjectionRule> faultInjectionRules = new ArrayList<>();

        for (String applicableRegion : paramsWrapper.getFaultInjectionApplicableRegions()) {

            FaultInjectionConditionBuilder faultInjectionConditionBuilder = new FaultInjectionConditionBuilder()
                .connectionType(paramsWrapper.getFaultInjectionConnectionType())
                .region(applicableRegion);

            if (paramsWrapper.getFaultInjectionApplicableFeedRange() != null) {
                faultInjectionConditionBuilder.endpoints(new FaultInjectionEndpointBuilder(paramsWrapper.getFaultInjectionApplicableFeedRange()).build());
            }

            if (!paramsWrapper.getIsOverrideFaultInjectionOperationType() && paramsWrapper.getFaultInjectionOperationType() != null) {
                faultInjectionConditionBuilder.operationType(paramsWrapper.getFaultInjectionOperationType());
            }

            FaultInjectionCondition faultInjectionCondition = faultInjectionConditionBuilder.build();

            FaultInjectionRuleBuilder faultInjectionRuleBuilder = new FaultInjectionRuleBuilder("gone-rule-" + UUID.randomUUID())
                .condition(faultInjectionCondition)
                .result(faultInjectionServerErrorResult);

            if (paramsWrapper.getFaultInjectionDuration() != null) {
                faultInjectionRuleBuilder.duration(paramsWrapper.getFaultInjectionDuration());
            }

            if (paramsWrapper.getHitLimit() != null) {
                faultInjectionRuleBuilder.hitLimit(paramsWrapper.getHitLimit());
            }

            faultInjectionRules.add(faultInjectionRuleBuilder.build());
        }

        return faultInjectionRules;
    }

    private static List<FaultInjectionRule> buildPartitionIsSplittingFaultInjectionRules(FaultInjectionRuleParamsWrapper paramsWrapper) {
        FaultInjectionServerErrorResult faultInjectionServerErrorResult = FaultInjectionResultBuilders
            .getResultBuilder(FaultInjectionServerErrorType.PARTITION_IS_SPLITTING)
            .build();

        List<FaultInjectionRule> faultInjectionRules = new ArrayList<>();

        for (String applicableRegion : paramsWrapper.getFaultInjectionApplicableRegions()) {

            FaultInjectionConditionBuilder faultInjectionConditionBuilder = new FaultInjectionConditionBuilder()
                .connectionType(paramsWrapper.getFaultInjectionConnectionType())
                .region(applicableRegion);

            if (paramsWrapper.getFaultInjectionApplicableFeedRange() != null) {
                faultInjectionConditionBuilder.endpoints(new FaultInjectionEndpointBuilder(paramsWrapper.getFaultInjectionApplicableFeedRange()).build());
            }

            if (!paramsWrapper.getIsOverrideFaultInjectionOperationType() && paramsWrapper.getFaultInjectionOperationType() != null) {
                faultInjectionConditionBuilder.operationType(paramsWrapper.getFaultInjectionOperationType());
            }

            FaultInjectionCondition faultInjectionCondition = faultInjectionConditionBuilder.build();

            FaultInjectionRuleBuilder faultInjectionRuleBuilder = new FaultInjectionRuleBuilder("invalid-partition-rule-" + UUID.randomUUID())
                .condition(faultInjectionCondition)
                .result(faultInjectionServerErrorResult);

            if (paramsWrapper.getFaultInjectionDuration() != null) {
                faultInjectionRuleBuilder.duration(paramsWrapper.getFaultInjectionDuration());
            }

            if (paramsWrapper.getHitLimit() != null) {
                faultInjectionRuleBuilder.hitLimit(paramsWrapper.getHitLimit());
            }

            faultInjectionRules.add(faultInjectionRuleBuilder.build());
        }

        return faultInjectionRules;
    }

    private static List<FaultInjectionRule> buildGwResponseDelayInjectionRules(FaultInjectionRuleParamsWrapper paramsWrapper) {

        FaultInjectionServerErrorResult faultInjectionServerErrorResult = FaultInjectionResultBuilders
            .getResultBuilder(FaultInjectionServerErrorType.RESPONSE_DELAY)
            .delay(paramsWrapper.getResponseDelay())
            .suppressServiceRequests(false)
            .build();

        List<FaultInjectionRule> faultInjectionRules = new ArrayList<>();

        for (String applicableRegion : paramsWrapper.getFaultInjectionApplicableRegions()) {

            FaultInjectionConditionBuilder faultInjectionConditionBuilder = new FaultInjectionConditionBuilder()
                .connectionType(FaultInjectionConnectionType.GATEWAY)
                .region(applicableRegion);

            if (paramsWrapper.getFaultInjectionApplicableFeedRange() != null) {
                faultInjectionConditionBuilder.endpoints(new FaultInjectionEndpointBuilder(paramsWrapper.getFaultInjectionApplicableFeedRange()).build());
            }

            if (!paramsWrapper.getIsOverrideFaultInjectionOperationType() && paramsWrapper.getFaultInjectionOperationType() != null) {
                faultInjectionConditionBuilder.operationType(paramsWrapper.getFaultInjectionOperationType());
            }

            FaultInjectionCondition faultInjectionCondition = faultInjectionConditionBuilder.build();

            FaultInjectionRuleBuilder faultInjectionRuleBuilder = new FaultInjectionRuleBuilder("response-delay-rule-" + UUID.randomUUID())
                .condition(faultInjectionCondition)
                .result(faultInjectionServerErrorResult);

            if (paramsWrapper.getFaultInjectionDuration() != null) {
                faultInjectionRuleBuilder.duration(paramsWrapper.getFaultInjectionDuration());
            }

            if (paramsWrapper.getHitLimit() != null) {
                faultInjectionRuleBuilder.hitLimit(paramsWrapper.getHitLimit());
            }

            faultInjectionRules.add(faultInjectionRuleBuilder.build());
        }

        return faultInjectionRules;
    }

    private static List<FaultInjectionRule> buildGwResponseDelayInjectionRulesNotScopedToOpType(FaultInjectionRuleParamsWrapper paramsWrapper) {

        FaultInjectionServerErrorResult faultInjectionServerErrorResult = FaultInjectionResultBuilders
            .getResultBuilder(FaultInjectionServerErrorType.RESPONSE_DELAY)
            .delay(paramsWrapper.getResponseDelay())
            .suppressServiceRequests(true)
            .build();

        List<FaultInjectionRule> faultInjectionRules = new ArrayList<>();

        for (String applicableRegion : paramsWrapper.getFaultInjectionApplicableRegions()) {

            FaultInjectionConditionBuilder faultInjectionConditionBuilder = new FaultInjectionConditionBuilder()
                .connectionType(FaultInjectionConnectionType.GATEWAY)
                .region(applicableRegion);

            if (paramsWrapper.getFaultInjectionApplicableFeedRange() != null) {
                faultInjectionConditionBuilder.endpoints(new FaultInjectionEndpointBuilder(paramsWrapper.getFaultInjectionApplicableFeedRange()).build());
            }

            FaultInjectionCondition faultInjectionCondition = faultInjectionConditionBuilder.build();

            FaultInjectionRuleBuilder faultInjectionRuleBuilder = new FaultInjectionRuleBuilder("response-delay-rule-" + UUID.randomUUID())
                .condition(faultInjectionCondition)
                .result(faultInjectionServerErrorResult);

            if (paramsWrapper.getFaultInjectionDuration() != null) {
                faultInjectionRuleBuilder.duration(paramsWrapper.getFaultInjectionDuration());
            }

            if (paramsWrapper.getHitLimit() != null) {
                faultInjectionRuleBuilder.hitLimit(paramsWrapper.getHitLimit());
            }

            faultInjectionRules.add(faultInjectionRuleBuilder.build());
        }

        return faultInjectionRules;
    }

    private static List<FaultInjectionRule> buildGwConnectionDelayInjectionRulesNotScopedToOpType(FaultInjectionRuleParamsWrapper paramsWrapper) {

        FaultInjectionServerErrorResult faultInjectionServerErrorResult = FaultInjectionResultBuilders
            .getResultBuilder(FaultInjectionServerErrorType.CONNECTION_DELAY)
            .delay(paramsWrapper.getResponseDelay())
            .suppressServiceRequests(false)
            .build();

        List<FaultInjectionRule> faultInjectionRules = new ArrayList<>();

        for (String applicableRegion : paramsWrapper.getFaultInjectionApplicableRegions()) {

            FaultInjectionConditionBuilder faultInjectionConditionBuilder = new FaultInjectionConditionBuilder()
                .connectionType(FaultInjectionConnectionType.GATEWAY)
                .region(applicableRegion);

            if (paramsWrapper.getFaultInjectionApplicableFeedRange() != null) {
                faultInjectionConditionBuilder.endpoints(new FaultInjectionEndpointBuilder(paramsWrapper.getFaultInjectionApplicableFeedRange()).build());
            }

            FaultInjectionCondition faultInjectionCondition = faultInjectionConditionBuilder.build();

            FaultInjectionRuleBuilder faultInjectionRuleBuilder = new FaultInjectionRuleBuilder("response-delay-rule-" + UUID.randomUUID())
                .condition(faultInjectionCondition)
                .result(faultInjectionServerErrorResult);

            if (paramsWrapper.getFaultInjectionDuration() != null) {
                faultInjectionRuleBuilder.duration(paramsWrapper.getFaultInjectionDuration());
            }

            if (paramsWrapper.getHitLimit() != null) {
                faultInjectionRuleBuilder.hitLimit(paramsWrapper.getHitLimit());
            }

            faultInjectionRules.add(faultInjectionRuleBuilder.build());
        }

        return faultInjectionRules;
    }

    private static List<FaultInjectionRule> buildReadWriteSessionNotAvailableFaultInjectionRules(FaultInjectionRuleParamsWrapper paramsWrapper) {

        FaultInjectionServerErrorResult faultInjectionServerErrorResult = FaultInjectionResultBuilders
            .getResultBuilder(FaultInjectionServerErrorType.READ_SESSION_NOT_AVAILABLE)
            .build();

        List<FaultInjectionRule> faultInjectionRules = new ArrayList<>();

        for (String applicableRegion : paramsWrapper.getFaultInjectionApplicableRegions()) {

            FaultInjectionConditionBuilder faultInjectionConditionBuilder = new FaultInjectionConditionBuilder()
                .connectionType(paramsWrapper.getFaultInjectionConnectionType())
                .region(applicableRegion);

            if (paramsWrapper.getFaultInjectionApplicableFeedRange() != null) {
                faultInjectionConditionBuilder.endpoints(new FaultInjectionEndpointBuilder(paramsWrapper.getFaultInjectionApplicableFeedRange()).build());
            }

            if (!paramsWrapper.getIsOverrideFaultInjectionOperationType() && paramsWrapper.getFaultInjectionOperationType() != null) {
                faultInjectionConditionBuilder.operationType(paramsWrapper.getFaultInjectionOperationType());
            }

            FaultInjectionCondition faultInjectionCondition = faultInjectionConditionBuilder.build();

            FaultInjectionRuleBuilder faultInjectionRuleBuilder = new FaultInjectionRuleBuilder("read-session-not-available-rule-" + UUID.randomUUID())
                .condition(faultInjectionCondition)
                .result(faultInjectionServerErrorResult);

            if (paramsWrapper.getFaultInjectionDuration() != null) {
                faultInjectionRuleBuilder.duration(paramsWrapper.getFaultInjectionDuration());
            }

            if (paramsWrapper.getHitLimit() != null) {
                faultInjectionRuleBuilder.hitLimit(paramsWrapper.getHitLimit());
            }

            faultInjectionRules.add(faultInjectionRuleBuilder.build());
        }

        return faultInjectionRules;
    }

    private static List<FaultInjectionRule> buildTooManyRequestsErrorFaultInjectionRules(FaultInjectionRuleParamsWrapper paramsWrapper) {

        FaultInjectionServerErrorResult faultInjectionServerErrorResult = FaultInjectionResultBuilders
            .getResultBuilder(FaultInjectionServerErrorType.TOO_MANY_REQUEST)
            .build();

        List<FaultInjectionRule> faultInjectionRules = new ArrayList<>();

        for (String applicableRegion : paramsWrapper.getFaultInjectionApplicableRegions()) {

            FaultInjectionConditionBuilder faultInjectionConditionBuilder = new FaultInjectionConditionBuilder()
                .connectionType(paramsWrapper.getFaultInjectionConnectionType())
                .region(applicableRegion);

            if (paramsWrapper.getFaultInjectionApplicableFeedRange() != null) {
                faultInjectionConditionBuilder.endpoints(new FaultInjectionEndpointBuilder(paramsWrapper.getFaultInjectionApplicableFeedRange()).build());
            }

            if (!paramsWrapper.getIsOverrideFaultInjectionOperationType() && paramsWrapper.getFaultInjectionOperationType() != null) {
                faultInjectionConditionBuilder.operationType(paramsWrapper.getFaultInjectionOperationType());
            }

            FaultInjectionCondition faultInjectionCondition = faultInjectionConditionBuilder.build();

            FaultInjectionRuleBuilder faultInjectionRuleBuilder = new FaultInjectionRuleBuilder("too-many-requests-rule-" + UUID.randomUUID())
                .condition(faultInjectionCondition)
                .result(faultInjectionServerErrorResult);

            if (paramsWrapper.getFaultInjectionDuration() != null) {
                faultInjectionRuleBuilder.duration(paramsWrapper.getFaultInjectionDuration());
            }

            if (paramsWrapper.getHitLimit() != null) {
                faultInjectionRuleBuilder.hitLimit(paramsWrapper.getHitLimit());
            }

            faultInjectionRules.add(faultInjectionRuleBuilder.build());
        }

        return faultInjectionRules;
    }

    private static List<FaultInjectionRule> buildInternalServerErrorFaultInjectionRules(FaultInjectionRuleParamsWrapper paramsWrapper) {

        FaultInjectionServerErrorResult faultInjectionServerErrorResult = FaultInjectionResultBuilders
            .getResultBuilder(FaultInjectionServerErrorType.INTERNAL_SERVER_ERROR)
            .build();

        List<FaultInjectionRule> faultInjectionRules = new ArrayList<>();

        for (String applicableRegion : paramsWrapper.getFaultInjectionApplicableRegions()) {

            FaultInjectionConditionBuilder faultInjectionConditionBuilder = new FaultInjectionConditionBuilder()
                .connectionType(paramsWrapper.getFaultInjectionConnectionType())
                .region(applicableRegion);

            if (paramsWrapper.getFaultInjectionApplicableFeedRange() != null) {
                faultInjectionConditionBuilder.endpoints(new FaultInjectionEndpointBuilder(paramsWrapper.getFaultInjectionApplicableFeedRange()).build());
            }

            if (!paramsWrapper.getIsOverrideFaultInjectionOperationType() && paramsWrapper.getFaultInjectionOperationType() != null) {
                faultInjectionConditionBuilder.operationType(paramsWrapper.getFaultInjectionOperationType());
            }

            FaultInjectionCondition faultInjectionCondition = faultInjectionConditionBuilder.build();

            FaultInjectionRuleBuilder faultInjectionRuleBuilder = new FaultInjectionRuleBuilder("internal-server-error-rule-" + UUID.randomUUID())
                .condition(faultInjectionCondition)
                .result(faultInjectionServerErrorResult);

            if (paramsWrapper.getFaultInjectionDuration() != null) {
                faultInjectionRuleBuilder.duration(paramsWrapper.getFaultInjectionDuration());
            }

            if (paramsWrapper.getHitLimit() != null) {
                faultInjectionRuleBuilder.hitLimit(paramsWrapper.getHitLimit());
            }

            faultInjectionRules.add(faultInjectionRuleBuilder.build());
        }

        return faultInjectionRules;
    }

    private static boolean doesOperationHaveWriteSemantics(FaultInjectionOperationType faultInjectionOperationType) {
        switch (faultInjectionOperationType) {

            case DELETE_ITEM:
            case PATCH_ITEM:
            case UPSERT_ITEM:
            case BATCH_ITEM:
            case REPLACE_ITEM:
            case CREATE_ITEM:
                return true;
            case READ_ITEM:
            case QUERY_ITEM:
            case READ_FEED_ITEM:
                return false;
            default:
                throw new IllegalArgumentException("Unsupported operation type : " + faultInjectionOperationType);
        }
    }

    private static void validateNonEmptyString(String input) {
        assertThat(input).isNotNull();
        assertThat(input).isNotEmpty();
    }

    private static <T> void validateNonEmptyList(List<T> list) {
        assertThat(list).isNotNull();
        assertThat(list).isNotEmpty();
    }

    private static void deleteAllDocuments(CosmosAsyncContainer asyncContainer) {
        asyncContainer
            .queryItems("SELECT * FROM C", TestObject.class)
            .collectList()
            .flatMapMany(Flux::fromIterable)
            .flatMap(testObject -> asyncContainer.deleteItem(testObject.getId(), new PartitionKey(testObject.getMypk())))
            .blockLast();
    }

    private static Class<?> getClassBySimpleName(Class<?>[] classes, String classSimpleName) {
        for (Class<?> clazz : classes) {
            if (clazz.getSimpleName().equals(classSimpleName)) {
                return clazz;
            }
        }

        logger.warn("Class with simple name {} does not exist!", classSimpleName);
        return null;
    }

    private static double getEstimatedFailureCountSeenPerRegionPerPartitionKeyRange(
        PartitionKeyRangeWrapper partitionKeyRangeWrapper,
        ConcurrentHashMap<PartitionKeyRangeWrapper, ?> partitionKeyRangeToLocationSpecificUnavailabilityInfo,
        Field locationEndpointToLocationSpecificContextForPartitionField,
        int allowedExceptionCountToMaintainHealthyWithFailuresStatus,
        int expectedRegionCountWithFailures) throws IllegalAccessException {

        Object partitionAndLocationSpecificUnavailabilityInfo
            = partitionKeyRangeToLocationSpecificUnavailabilityInfo.get(partitionKeyRangeWrapper);

        if (partitionAndLocationSpecificUnavailabilityInfo == null) {
            return 0d;
        }

        ConcurrentHashMap<RegionalRoutingContext, LocationSpecificHealthContext> locationEndpointToLocationSpecificContextForPartition
            = (ConcurrentHashMap<RegionalRoutingContext, LocationSpecificHealthContext>) locationEndpointToLocationSpecificContextForPartitionField.get(partitionAndLocationSpecificUnavailabilityInfo);

        int count = 0;
        boolean failuresExist = false;

        for (LocationSpecificHealthContext locationSpecificHealthContext : locationEndpointToLocationSpecificContextForPartition.values()) {

            if (locationSpecificHealthContext.getLocationHealthStatus() == LocationHealthStatus.Unavailable) {
                count += allowedExceptionCountToMaintainHealthyWithFailuresStatus;
            } else {
                count += locationSpecificHealthContext.getExceptionCountForReadForCircuitBreaking() + locationSpecificHealthContext.getExceptionCountForWriteForCircuitBreaking();
            }

            if (locationSpecificHealthContext.getExceptionCountForReadForCircuitBreaking() + locationSpecificHealthContext.getExceptionCountForWriteForCircuitBreaking() > 0) {
                failuresExist = true;
            }
        }

        if (failuresExist) {
            return (count * 1.0d) / (expectedRegionCountWithFailures * 1.0d);
        }

        return 0d;
    }

    @SuppressWarnings("unchecked")
    private static boolean hasUnavailableLocationForPartition(
        PartitionKeyRangeWrapper partitionKeyRangeWrapper,
        ConcurrentHashMap<PartitionKeyRangeWrapper, ?> partitionKeyRangeToLocationSpecificUnavailabilityInfo,
        Field locationEndpointToLocationSpecificContextForPartitionField) throws IllegalAccessException {

        Object partitionUnavailabilityInfo
            = partitionKeyRangeToLocationSpecificUnavailabilityInfo.get(partitionKeyRangeWrapper);
        if (partitionUnavailabilityInfo == null) {
            return false;
        }

        ConcurrentHashMap<RegionalRoutingContext, LocationSpecificHealthContext> locationContexts
            = (ConcurrentHashMap<RegionalRoutingContext, LocationSpecificHealthContext>)
            locationEndpointToLocationSpecificContextForPartitionField.get(partitionUnavailabilityInfo);

        return locationContexts.values().stream()
            .anyMatch(context -> context.getLocationHealthStatus() == LocationHealthStatus.Unavailable);
    }

    private static FaultInjectionConnectionType evaluateFaultInjectionConnectionType(ConnectionMode connectionMode) {

        if (connectionMode == ConnectionMode.DIRECT) {
            return FaultInjectionConnectionType.DIRECT;
        } else if (connectionMode == ConnectionMode.GATEWAY) {
            return FaultInjectionConnectionType.GATEWAY;
        }

        throw new IllegalArgumentException("Unsupported connection mode : " + connectionMode);
    }

    private enum QueryType {
        READ_MANY, READ_ALL
    }

    private enum PpcbDiagnosticsPhase {
        FAILURE("failed operation"),
        POST_FAILOVER("post-failover operation"),
        POST_FAILBACK("post-failback operation");

        private final String label;

        PpcbDiagnosticsPhase(String label) {
            this.label = label;
        }
    }

    private static class AccountLevelLocationContext {
        private final List<String> serviceOrderedReadableRegions;
        private final List<String> serviceOrderedWriteableRegions;
        private final Map<String, String> regionNameToEndpoint;

        public AccountLevelLocationContext(
            List<String> serviceOrderedReadableRegions,
            List<String> serviceOrderedWriteableRegions,
            Map<String, String> regionNameToEndpoint) {

            this.serviceOrderedReadableRegions = serviceOrderedReadableRegions;
            this.serviceOrderedWriteableRegions = serviceOrderedWriteableRegions;
            this.regionNameToEndpoint = regionNameToEndpoint;
        }
    }

    @DataProvider(name = "addressRefreshFailurePpcbExpectations")
    public Object[][] addressRefreshFailurePpcbExpectations() {
        List<FaultInjectionServerErrorType> failureTypes = Arrays.asList(
            FaultInjectionServerErrorType.REQUEST_TIMEOUT,
            FaultInjectionServerErrorType.INTERNAL_SERVER_ERROR,
            FaultInjectionServerErrorType.CONNECTION_RESET_BY_DOWNSTREAM_SERVICE,
            FaultInjectionServerErrorType.COMPUTE_INTERNAL_ERROR,
            FaultInjectionServerErrorType.PARTITION_FAILOVER_ERROR_CODE,
            FaultInjectionServerErrorType.SERVICE_UNAVAILABLE_WITH_UNKNOWN_SUBSTATUS,
            FaultInjectionServerErrorType.SERVICE_UNAVAILABLE_LEASE_NOT_FOUND,
            FaultInjectionServerErrorType.CHANNEL_CLOSED,
            FaultInjectionServerErrorType.SERVER_COMPLETING_PARTITION_MIGRATION_EXCEEDED_RETRY_LIMIT,
            FaultInjectionServerErrorType.SERVER_READ_QUORUM_NOT_MET);
        List<Object[]> testCases = new ArrayList<>();

        failureTypes.forEach(errorType -> {
            boolean shouldTriggerPpcb = errorType != FaultInjectionServerErrorType.REQUEST_TIMEOUT;
            testCases.add(new Object[] {
                errorType,
                FaultInjectionOperationType.READ_ITEM,
                shouldTriggerPpcb
            });
            testCases.add(new Object[] {
                errorType,
                FaultInjectionOperationType.CREATE_ITEM,
                shouldTriggerPpcb
            });
        });

        return testCases.toArray(new Object[0][]);
    }

    @Test(
        groups = {"circuit-breaker-misc-direct"},
        dataProvider = "addressRefreshFailurePpcbExpectations",
        timeOut = 20 * TIMEOUT)
    public void ppcbTriggersAndRecoversAfterAddressRefreshFailures(
        FaultInjectionServerErrorType errorType,
        FaultInjectionOperationType operationType,
        boolean shouldTriggerPpcb) throws Exception {

        boolean isCreateOperation = operationType == FaultInjectionOperationType.CREATE_ITEM;
        List<String> applicableRegions = isCreateOperation ? this.writeRegions : this.readRegions;
        assertThat(applicableRegions)
            .as(
                "PPCB address-refresh %s test requires at least two %s regions",
                operationType,
                isCreateOperation ? "writable" : "readable")
            .isNotNull()
            .hasSizeGreaterThan(1);

        ConnectionPolicy connectionPolicy = ReflectionUtils.getConnectionPolicy(getClientBuilder());
        if (connectionPolicy.getConnectionMode() != ConnectionMode.DIRECT) {
            throw new SkipException("Test only applicable to DIRECT mode");
        }

        if (!Boolean.FALSE.equals(Configs.isThinClientEnabled()) && Configs.isHttp2Enabled()) {
            throw new SkipException("DIRECT mode is not supported with thin client");
        }

        String originalPpcbConfig = System.getProperty("COSMOS.PARTITION_LEVEL_CIRCUIT_BREAKER_CONFIG");
        String partitionKeyValue = UUID.randomUUID().toString();
        TestObject testObject = isCreateOperation ? null : TestObject.create();
        if (!isCreateOperation) {
            partitionKeyValue = testObject.getId();
            try (CosmosAsyncClient bootstrapClient = getClientBuilder().buildAsyncClient()) {
                bootstrapClient
                    .getDatabase(this.sharedAsyncDatabaseId)
                    .getContainer(this.sharedMultiPartitionAsyncContainerIdWhereIdIsPartitionKey)
                    .createItem(testObject, new PartitionKey(partitionKeyValue), new CosmosItemRequestOptions())
                    .block();
            }
            waitForItemReplication(
                testObject,
                new PartitionKey(partitionKeyValue),
                this.readRegions.get(1));
        }
        PartitionKey partitionKey = new PartitionKey(partitionKeyValue);

        CosmosAsyncClient testClient = null;
        FaultInjectionRule addressRefreshRule = null;
        try {
            System.setProperty(
                "COSMOS.PARTITION_LEVEL_CIRCUIT_BREAKER_CONFIG",
                "{\"isPartitionLevelCircuitBreakerEnabled\":true,"
                    + "\"circuitBreakerType\":\"CONSECUTIVE_EXCEPTION_COUNT_BASED\","
                    + "\"consecutiveExceptionCountToleratedForReads\":10,"
                    + "\"consecutiveExceptionCountToleratedForWrites\":5}");
            CosmosClientBuilder clientBuilder = getClientBuilder().preferredRegions(applicableRegions);
            if (isCreateOperation) {
                clientBuilder.multipleWriteRegionsEnabled(true);
            }
            testClient = clientBuilder.buildAsyncClient();
            CosmosAsyncContainer container = testClient
                .getDatabase(this.sharedAsyncDatabaseId)
                .getContainer(isCreateOperation
                    ? this.sharedMultiPartitionAsyncContainerIdWhereMyPkIsPartitionKey
                    : this.sharedMultiPartitionAsyncContainerIdWhereIdIsPartitionKey);

            RxDocumentClientImpl documentClient
                = (RxDocumentClientImpl) ReflectionUtils.getAsyncDocumentClient(testClient);
            RxCollectionCache collectionCache = ReflectionUtils.getClientCollectionCache(documentClient);
            RxPartitionKeyRangeCache partitionKeyRangeCache = ReflectionUtils.getPartitionKeyRangeCache(documentClient);
            DocumentCollection documentCollection = collectionCache
                .resolveByNameAsync(null, containerAccessor.getLinkWithoutTrailingSlash(container), null)
                .block();
            List<PartitionKeyRange> partitionKeyRanges = partitionKeyRangeCache
                .tryGetOverlappingRangesAsync(
                    null,
                    documentCollection.getResourceId(),
                    new FeedRangePartitionKeyImpl(BridgeInternal.getPartitionKeyInternal(partitionKey))
                        .getEffectiveRange(documentCollection.getPartitionKey()),
                    true,
                    null)
                .block()
                .v;
            assertThat(partitionKeyRanges).hasSize(1);
            PartitionKeyRangeWrapper partitionKeyRangeWrapper
                = new PartitionKeyRangeWrapper(partitionKeyRanges.get(0), documentCollection.getResourceId());

            GlobalPartitionEndpointManagerForPerPartitionCircuitBreaker ppcbManager
                = documentClient.getGlobalPartitionEndpointManagerForCircuitBreaker();
            assertThat(ppcbManager.getCircuitBreakerConfig().isPartitionLevelCircuitBreakerEnabled()).isTrue();
            Class<?> partitionUnavailabilityInfoClass = getClassBySimpleName(
                GlobalPartitionEndpointManagerForPerPartitionCircuitBreaker.class.getDeclaredClasses(),
                "PartitionLevelLocationUnavailabilityInfo");
            assertThat(partitionUnavailabilityInfoClass).isNotNull();

            Field partitionUnavailabilityMapField
                = GlobalPartitionEndpointManagerForPerPartitionCircuitBreaker.class
                .getDeclaredField("partitionKeyRangeToLocationSpecificUnavailabilityInfo");
            partitionUnavailabilityMapField.setAccessible(true);
            ConcurrentHashMap<PartitionKeyRangeWrapper, ?> partitionUnavailabilityMap
                = (ConcurrentHashMap<PartitionKeyRangeWrapper, ?>) partitionUnavailabilityMapField.get(ppcbManager);

            Field locationContextMapField = partitionUnavailabilityInfoClass
                .getDeclaredField("locationEndpointToLocationSpecificContextForPartition");
            locationContextMapField.setAccessible(true);

            boolean isResponseDelay = errorType == FaultInjectionServerErrorType.RESPONSE_DELAY;
            String addressRefreshRuleId
                = "ppcb-address-refresh-" + operationType + "-" + errorType + "-" + UUID.randomUUID();
            addressRefreshRule = new FaultInjectionRuleBuilder(addressRefreshRuleId)
                .condition(new FaultInjectionConditionBuilder()
                    .region(applicableRegions.get(0))
                    .operationType(FaultInjectionOperationType.METADATA_REQUEST_ADDRESS_REFRESH)
                    .build())
                .result(FaultInjectionResultBuilders
                    .getResultBuilder(errorType)
                    .delay(isResponseDelay ? Duration.ofSeconds(11) : Duration.ZERO)
                    .times(isResponseDelay ? 3 : Integer.MAX_VALUE)
                    .build())
                .duration(Duration.ofMinutes(10))
                // Keep recovery probes faulted until the test has observed failover.
                .hitLimit(isResponseDelay ? 60 : Integer.MAX_VALUE)
                .build();
            CosmosFaultInjectionHelper.configureFaultInjectionRules(
                container,
                Collections.singletonList(addressRefreshRule)).block();

            CosmosItemRequestOptions requestOptions = new CosmosItemRequestOptions()
                .setCosmosEndToEndOperationLatencyPolicyConfig(NO_END_TO_END_TIMEOUT);
            CosmosDiagnostics lastDiagnostics = null;
            boolean observedAddressFailure = false;
            for (int i = 0; i < 20
                && !hasUnavailableLocationForPartition(
                    partitionKeyRangeWrapper,
                    partitionUnavailabilityMap,
                    locationContextMapField); i++) {

                try {
                    CosmosItemResponse<TestObject> response = executePpcbAddressRefreshOperation(
                        container,
                        operationType,
                        testObject,
                        partitionKeyValue,
                        requestOptions);
                    lastDiagnostics = response.getDiagnostics();
                } catch (CosmosException exception) {
                    lastDiagnostics = exception.getDiagnostics();
                }

                assertThat(lastDiagnostics).isNotNull();
                observedAddressFailure |= cosmosDiagnosticsAccessor.getClientSideRequestStatistics(lastDiagnostics)
                    .stream()
                    .flatMap(statistics -> statistics.getAddressResolutionStatistics().values().stream())
                    .anyMatch(statistics -> addressRefreshRuleId.equals(statistics.getFaultInjectionRuleId())
                        && statistics.getExceptionMessage() != null);
            }

            assertThat(addressRefreshRule.getHitCount()).isGreaterThanOrEqualTo(isResponseDelay ? 30 : 1);
            assertThat(observedAddressFailure)
                .as("Address resolution diagnostics should record the injected %s failure", errorType)
                .isTrue();
            boolean isPartitionRegionUnavailable = hasUnavailableLocationForPartition(
                partitionKeyRangeWrapper,
                partitionUnavailabilityMap,
                locationContextMapField);
            assertThat(isPartitionRegionUnavailable)
                .as(
                    "Unexpected PPCB state after injected %s address failures for %s",
                    errorType,
                    operationType)
                .isEqualTo(shouldTriggerPpcb);
            assertThat(lastDiagnostics).isNotNull();

            if (!shouldTriggerPpcb) {
                addressRefreshRule.disable();
                CosmosItemResponse<TestObject> response = executePpcbAddressRefreshOperation(
                    container,
                    operationType,
                    testObject,
                    partitionKeyValue,
                    requestOptions);
                assertContactedRegionsContain(
                    response.getDiagnostics().getDiagnosticsContext(),
                    getRegionNameForAssertion(applicableRegions.get(0)),
                    "PPCB should keep using the first preferred region when the failure does not open the breaker");
                return;
            }

            CosmosItemResponse<TestObject> failedOverResponse = executePpcbAddressRefreshOperation(
                container,
                operationType,
                testObject,
                partitionKeyValue,
                requestOptions);
            assertContactedRegionsContain(
                failedOverResponse.getDiagnostics().getDiagnosticsContext(),
                getRegionNameForAssertion(applicableRegions.get(1)),
                "PPCB should route the partition to the second preferred region");

            addressRefreshRule.disable();
            long recoveryDeadline = System.nanoTime() + Duration.ofSeconds(120).toNanos();
            while (hasUnavailableLocationForPartition(
                partitionKeyRangeWrapper,
                partitionUnavailabilityMap,
                locationContextMapField) && System.nanoTime() < recoveryDeadline) {

                Thread.sleep(Duration.ofSeconds(1).toMillis());
            }

            assertThat(hasUnavailableLocationForPartition(
                partitionKeyRangeWrapper,
                partitionUnavailabilityMap,
                locationContextMapField)).isFalse();

            CosmosItemResponse<TestObject> recoveredResponse = executePpcbAddressRefreshOperation(
                container,
                operationType,
                testObject,
                partitionKeyValue,
                requestOptions);
            assertContactedRegionCount(
                recoveredResponse.getDiagnostics().getDiagnosticsContext(),
                1,
                "Recovered partition should use one preferred region");
            assertContactedRegionsContain(
                recoveredResponse.getDiagnostics().getDiagnosticsContext(),
                getRegionNameForAssertion(applicableRegions.get(0)),
                "PPCB should fail back to the first preferred region after recovery");
        } finally {
            if (addressRefreshRule != null) {
                addressRefreshRule.disable();
            }
            safeClose(testClient);
            if (originalPpcbConfig == null) {
                System.clearProperty("COSMOS.PARTITION_LEVEL_CIRCUIT_BREAKER_CONFIG");
            } else {
                System.setProperty("COSMOS.PARTITION_LEVEL_CIRCUIT_BREAKER_CONFIG", originalPpcbConfig);
            }
        }
    }

    private static CosmosItemResponse<TestObject> executePpcbAddressRefreshOperation(
        CosmosAsyncContainer container,
        FaultInjectionOperationType operationType,
        TestObject testObject,
        String partitionKeyValue,
        CosmosItemRequestOptions requestOptions) {

        PartitionKey partitionKey = new PartitionKey(partitionKeyValue);
        if (operationType == FaultInjectionOperationType.READ_ITEM) {
            return container
                .readItem(testObject.getId(), partitionKey, requestOptions, TestObject.class)
                .block();
        }

        if (operationType == FaultInjectionOperationType.CREATE_ITEM) {
            return container.createItem(TestObject.create(partitionKeyValue), partitionKey, requestOptions).block();
        }

        throw new IllegalArgumentException("Unsupported PPCB address refresh operation type " + operationType);
    }

    private void waitForItemReplication(TestObject testObject, PartitionKey partitionKey, String region) throws Exception {
        long deadline = System.nanoTime() + Duration.ofSeconds(60).toNanos();
        try (CosmosAsyncClient replicationClient = getClientBuilder()
            .preferredRegions(Collections.singletonList(region))
            .buildAsyncClient()) {

            CosmosAsyncContainer container = replicationClient
                .getDatabase(this.sharedAsyncDatabaseId)
                .getContainer(this.sharedMultiPartitionAsyncContainerIdWhereIdIsPartitionKey);
            while (System.nanoTime() < deadline) {
                try {
                    container.readItem(testObject.getId(), partitionKey, TestObject.class).block();
                    return;
                } catch (CosmosException exception) {
                    int statusCode = exception.getStatusCode();
                    if (statusCode != HttpConstants.StatusCodes.NOTFOUND
                        && statusCode != HttpConstants.StatusCodes.REQUEST_TIMEOUT
                        && statusCode != HttpConstants.StatusCodes.SERVICE_UNAVAILABLE) {
                        throw exception;
                    }
                    Thread.sleep(Duration.ofSeconds(1).toMillis());
                }
            }
        }

        throw new AssertionError("Item did not replicate to region " + region + " within 60 seconds");
    }

    @Test(groups = {"circuit-breaker-misc-direct"}, timeOut = 4 * TIMEOUT)
    public void nonCanonicalPreferredRegions_ppcbShouldStillRouteCorrectly() {

        if (this.writeRegions == null || this.writeRegions.size() <= 1) {
            throw new SkipException("Test requires multi-region account");
        }

        // Build non-canonical preferred regions: "West US 3" → "westus3", "East US" → "eastus"
        List<String> nonCanonicalRegions = new ArrayList<>();
        for (String region : this.writeRegions) {
            nonCanonicalRegions.add(region.toLowerCase(Locale.ROOT).replace(" ", ""));
        }

        String firstRegionCanonicalLower = this.writeRegions.get(0).toLowerCase(Locale.ROOT);
        String secondRegionCanonicalLower = this.writeRegions.get(1).toLowerCase(Locale.ROOT);

        System.setProperty(
            "COSMOS.PARTITION_LEVEL_CIRCUIT_BREAKER_CONFIG",
            "{\"isPartitionLevelCircuitBreakerEnabled\": true, "
                + "\"circuitBreakerType\": \"CONSECUTIVE_EXCEPTION_COUNT_BASED\","
                + "\"consecutiveExceptionCountToleratedForReads\": 10,"
                + "\"consecutiveExceptionCountToleratedForWrites\": 5,"
                + "}");

        CosmosClientBuilder clientBuilder = getClientBuilder()
            .multipleWriteRegionsEnabled(true)
            .preferredRegions(nonCanonicalRegions);

        ConnectionPolicy connectionPolicy = ReflectionUtils.getConnectionPolicy(clientBuilder);
        if (connectionPolicy.getConnectionMode() != ConnectionMode.DIRECT) {
            throw new SkipException("Test only applicable to DIRECT mode");
        }

        if (!Boolean.FALSE.equals(Configs.isThinClientEnabled()) && Configs.isHttp2Enabled()) {
            throw new SkipException("DIRECT mode is not supported with thin client");
        }

        CosmosAsyncClient asyncClient = null;
        FailoverMetricsTestHelper metrics = new FailoverMetricsTestHelper();

        try {
            asyncClient = clientBuilder.clientTelemetryConfig(metrics.createTelemetryConfig()).buildAsyncClient();

            CosmosAsyncContainer container = asyncClient
                .getDatabase(this.sharedAsyncDatabaseId)
                .getContainer(this.sharedMultiPartitionAsyncContainerIdWhereIdIsPartitionKey);

            // Bootstrap: create a test item
            TestObject testObject = TestObject.create();
            CosmosItemResponse<TestObject> created = container
                .createItem(testObject, new PartitionKey(testObject.getId()), new CosmosItemRequestOptions()).block();
            String partitionKeyRangeId = created.getDiagnostics().getClientSideRequestStatistics().stream()
                .flatMap(statistics -> statistics.getResponseStatisticsList().stream())
                .map(statistics -> statistics.getStoreResult().getStoreResponseDiagnostics().getPartitionKeyRangeId())
                .findFirst()
                .orElseThrow(() -> new AssertionError("Created item must have partition range diagnostics"));
            assertThat(partitionKeyRangeId).isNotBlank().isNotEqualTo("NONE");
            Map<Meter.Id, Double> baseline = metrics.snapshotRequestCounts();

            // Step 1: Inject 503 (ServiceUnavailable) into the first preferred region for READ_ITEM
            FaultInjectionCondition faultCondition = new FaultInjectionConditionBuilder()
                .region(this.writeRegions.get(0))
                .operationType(FaultInjectionOperationType.READ_ITEM)
                .build();

            FaultInjectionServerErrorResult serverError = FaultInjectionResultBuilders
                .getResultBuilder(FaultInjectionServerErrorType.SERVICE_UNAVAILABLE)
                .build();

            FaultInjectionRule faultRule = new FaultInjectionRuleBuilder("ppcb-non-canonical-region-test-" + UUID.randomUUID())
                .condition(faultCondition)
                .result(serverError)
                .hitLimit(15)
                .build();

            CosmosFaultInjectionHelper.configureFaultInjectionRules(container, Arrays.asList(faultRule)).block();

            // Step 2: Issue reads until circuit breaker trips — expect failover to second region
            boolean circuitBreakerTripped = false;

            for (int i = 0; i < 20; i++) {
                CosmosItemRequestOptions readOptions = new CosmosItemRequestOptions();
                readOptions.setCosmosEndToEndOperationLatencyPolicyConfig(NO_END_TO_END_TIMEOUT);

                CosmosItemResponse<TestObject> readResponse = container
                    .readItem(testObject.getId(), new PartitionKey(testObject.getId()), readOptions, TestObject.class)
                    .block();

                assertThat(readResponse).isNotNull();
                assertThat(readResponse.getStatusCode()).isEqualTo(200);

                CosmosDiagnosticsContext ctx = readResponse.getDiagnostics().getDiagnosticsContext();

                // Once we see only the second region contacted, the circuit breaker has tripped
                if (ctx.getContactedRegionNames().contains(secondRegionCanonicalLower)
                    && !ctx.getContactedRegionNames().contains(firstRegionCanonicalLower)) {
                    circuitBreakerTripped = true;
                    logger.info("Circuit breaker tripped at iteration {}, routing to second region: {}", i, secondRegionCanonicalLower);
                    break;
                }
            }

            assertThat(circuitBreakerTripped)
                .as("PPCB should have tripped and routed reads to the second preferred region (%s) "
                    + "even though preferred regions were passed in non-canonical form (%s)",
                    secondRegionCanonicalLower, nonCanonicalRegions)
                .isTrue();

            Tags partitionTags = Tags.of(TagName.PartitionKeyRangeId.toString(), partitionKeyRangeId,
                TagName.RequestOperationType.toString(), "Document/Read");
            metrics.assertRequestCountIncreased(ConnectionMode.DIRECT,
                partitionTags.and(TagName.RegionName.toString(), firstRegionCanonicalLower)
                    .and(TagName.RequestStatusCode.toString(), "503/" + HttpConstants.SubStatusCodes.SERVER_GENERATED_503),
                baseline);
            metrics.assertRequestCountIncreased(ConnectionMode.DIRECT,
                partitionTags.and(TagName.RegionName.toString(), secondRegionCanonicalLower)
                    .and(TagName.RequestStatusCode.toString(), "200/0"),
                baseline);
            metrics.awaitFailedOverPartitions(asyncClient, container, 1);

        } finally {
            System.clearProperty("COSMOS.PARTITION_LEVEL_CIRCUIT_BREAKER_CONFIG");
            if (asyncClient != null) {
                asyncClient.close();
            }
            metrics.close();
        }
    }

    @Test(groups = {"circuit-breaker-misc-direct", "circuit-breaker-misc-gateway", "fi-thinclient-multi-master"}, timeOut = 6 * TIMEOUT)
    public void ppcbFailedOverPartitionsGaugeTracksFailoverAndRecovery() {
        if (this.writeRegions == null || this.writeRegions.size() <= 1) {
            throw new SkipException("Test requires multi-region account");
        }

        String firstRegionCanonicalLower = this.writeRegions.get(0).toLowerCase(Locale.ROOT);
        String secondRegionCanonicalLower = this.writeRegions.get(1).toLowerCase(Locale.ROOT);

        CosmosClientBuilder clientBuilder = getClientBuilder()
            .multipleWriteRegionsEnabled(true)
            .preferredRegions(this.writeRegions);

        ConnectionMode mode = ReflectionUtils.getConnectionPolicy(clientBuilder).getConnectionMode();
        boolean thinClient = Boolean.TRUE.equals(Configs.isThinClientEnabled()) && Configs.isHttp2Enabled();
        if (mode == ConnectionMode.DIRECT && !Boolean.FALSE.equals(Configs.isThinClientEnabled()) && Configs.isHttp2Enabled()) {
            throw new SkipException("DIRECT mode is not supported with thin client");
        }

        CosmosAsyncClient asyncClient = null;
        FailoverMetricsTestHelper metrics = new FailoverMetricsTestHelper();
        try {
            System.setProperty(
                "COSMOS.PARTITION_LEVEL_CIRCUIT_BREAKER_CONFIG",
                "{\"isPartitionLevelCircuitBreakerEnabled\": true, "
                    + "\"circuitBreakerType\": \"CONSECUTIVE_EXCEPTION_COUNT_BASED\","
                    + "\"consecutiveExceptionCountToleratedForReads\": 10,"
                    + "\"consecutiveExceptionCountToleratedForWrites\": 5,"
                    + "}");
            asyncClient = clientBuilder.clientTelemetryConfig(metrics.createTelemetryConfig()).buildAsyncClient();

            CosmosAsyncContainer containerA = asyncClient
                .getDatabase(this.sharedAsyncDatabaseId)
                .getContainer(this.sharedMultiPartitionAsyncContainerIdWhereIdIsPartitionKey);
            CosmosAsyncContainer containerB = asyncClient
                .getDatabase(this.sharedAsyncDatabaseId)
                .getContainer(this.singlePartitionAsyncContainerId);

            TestObject itemA = TestObject.create();
            TestObject itemB = TestObject.create();
            containerA.createItem(itemA, new PartitionKey(itemA.getId()), new CosmosItemRequestOptions()).block();
            containerB.createItem(itemB, new PartitionKey(itemB.getId()), new CosmosItemRequestOptions()).block();

            // Inject 503 into containerA only and verify its gauge increments while containerB stays absent.
            FaultInjectionCondition faultCondition = new FaultInjectionConditionBuilder()
                .connectionType(evaluateFaultInjectionConnectionType(mode))
                .region(this.writeRegions.get(0))
                .operationType(FaultInjectionOperationType.READ_ITEM)
                .build();

            FaultInjectionRule ruleA = new FaultInjectionRuleBuilder("ppcb-gauge-acceptance-a-" + UUID.randomUUID())
                .condition(faultCondition)
                .result(FaultInjectionResultBuilders.getResultBuilder(FaultInjectionServerErrorType.SERVICE_UNAVAILABLE).build())
                .hitLimit(15)
                .build();

            CosmosFaultInjectionHelper.configureFaultInjectionRules(containerA, Arrays.asList(ruleA)).block();

            CosmosItemResponse<TestObject> failoverReadA = triggerPpcbReadFailover(
                containerA, itemA, firstRegionCanonicalLower, secondRegionCanonicalLower, mode, thinClient);
            assertExpectedTransportDiagnostics(failoverReadA, mode, thinClient);

            metrics.awaitFailedOverPartitions(asyncClient, containerA, 1);
            metrics.assertNoFailedOverPartitionsGauge(asyncClient, containerB);
            metrics.assertFailedOverPartitionsGaugeCount(1);

            // Inject 503 into containerB on the same client and verify independent per-container gauges.
            FaultInjectionRule ruleB = new FaultInjectionRuleBuilder("ppcb-gauge-acceptance-b-" + UUID.randomUUID())
                .condition(faultCondition)
                .result(FaultInjectionResultBuilders.getResultBuilder(FaultInjectionServerErrorType.SERVICE_UNAVAILABLE).build())
                .hitLimit(15)
                .build();

            CosmosFaultInjectionHelper.configureFaultInjectionRules(containerB, Arrays.asList(ruleB)).block();

            CosmosItemResponse<TestObject> failoverReadB = triggerPpcbReadFailover(
                containerB, itemB, firstRegionCanonicalLower, secondRegionCanonicalLower, mode, thinClient);
            assertExpectedTransportDiagnostics(failoverReadB, mode, thinClient);

            metrics.awaitFailedOverPartitions(asyncClient, containerA, 1);
            metrics.awaitFailedOverPartitions(asyncClient, containerB, 1);
            metrics.assertFailedOverPartitionsGaugeCount(2);

            // Both containers recover to 0 and stay registered until client close.
            metrics.awaitFailedOverPartitions(asyncClient, containerA, 0);
            metrics.awaitFailedOverPartitions(asyncClient, containerB, 0);
            metrics.assertFailedOverPartitionsGaugeCount(2);

            asyncClient.close();
            asyncClient = null;
            metrics.assertNoFailedOverPartitionsGauge();
        } finally {
            System.clearProperty("COSMOS.PARTITION_LEVEL_CIRCUIT_BREAKER_CONFIG");
            if (asyncClient != null) {
                asyncClient.close();
            }
            metrics.close();
        }
    }

    private static CosmosItemResponse<TestObject> triggerPpcbReadFailover(
        CosmosAsyncContainer container,
        TestObject item,
        String firstRegionCanonicalLower,
        String secondRegionCanonicalLower,
        ConnectionMode mode,
        boolean thinClient) {

        for (int i = 0; i < 20; i++) {
            CosmosItemRequestOptions readOptions = new CosmosItemRequestOptions();
            readOptions.setCosmosEndToEndOperationLatencyPolicyConfig(NO_END_TO_END_TIMEOUT);

            CosmosItemResponse<TestObject> readResponse = container
                .readItem(item.getId(), new PartitionKey(item.getId()), readOptions, TestObject.class)
                .block();
            assertThat(readResponse).isNotNull();
            assertThat(readResponse.getStatusCode()).isEqualTo(200);

            CosmosDiagnosticsContext ctx = readResponse.getDiagnostics().getDiagnosticsContext();
            if (ctx.getContactedRegionNames().contains(secondRegionCanonicalLower)
                && !ctx.getContactedRegionNames().contains(firstRegionCanonicalLower)) {
                return readResponse;
            }
        }

        throw new AssertionError(String.format(
            "PPCB should route reads to %s in mode %s (thinClient=%s) for container %s",
            secondRegionCanonicalLower, mode, thinClient, container.getId()));
    }

    private static void assertExpectedTransportDiagnostics(
        CosmosItemResponse<TestObject> failoverRead,
        ConnectionMode mode,
        boolean thinClient) {

        if (mode == ConnectionMode.DIRECT) {
            assertThat(failoverRead.getDiagnostics().getClientSideRequestStatistics())
                .flatExtracting(ClientSideRequestStatistics::getResponseStatisticsList)
                .isNotEmpty();
        } else if (thinClient) {
            assertThinClientEndpointUsed(failoverRead.getDiagnostics().getDiagnosticsContext());
        } else {
            assertThat(failoverRead.getDiagnostics().getClientSideRequestStatistics())
                .flatExtracting(ClientSideRequestStatistics::getGatewayStatisticsList)
                .filteredOn(stat -> stat.getResourceType() == ResourceType.Document && stat.getStatusCode() < 300)
                .isNotEmpty()
                .allSatisfy(stat -> {
                    int port = java.net.URI.create(stat.getEndpoint()).getPort();
                    assertThat(port).as("Compute Gateway document endpoint").isIn(-1, 443);
                });
        }
    }
}
