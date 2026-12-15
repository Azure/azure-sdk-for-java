// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.cosmos;

import com.azure.cosmos.implementation.AvailabilityStrategyContext;
import com.azure.cosmos.implementation.ConnectionPolicy;
import com.azure.cosmos.implementation.DocumentCollection;
import com.azure.cosmos.implementation.CrossRegionAvailabilityContextForRxDocumentServiceRequest;
import com.azure.cosmos.implementation.GlobalEndpointManager;
import com.azure.cosmos.implementation.HttpConstants;
import com.azure.cosmos.implementation.IAuthorizationTokenProvider;
import com.azure.cosmos.implementation.OpenConnectionResponse;
import com.azure.cosmos.implementation.OperationType;
import com.azure.cosmos.implementation.PartitionKeyRange;
import com.azure.cosmos.implementation.PartitionKeyRangeWrapper;
import com.azure.cosmos.implementation.PointOperationContextForCircuitBreaker;
import com.azure.cosmos.implementation.ResourceType;
import com.azure.cosmos.implementation.RxDocumentServiceRequest;
import com.azure.cosmos.implementation.SerializationDiagnosticsContext;
import com.azure.cosmos.implementation.apachecommons.collections.list.UnmodifiableList;
import com.azure.cosmos.implementation.caches.RxCollectionCache;
import com.azure.cosmos.implementation.directconnectivity.Address;
import com.azure.cosmos.implementation.directconnectivity.GatewayAddressCache;
import com.azure.cosmos.implementation.directconnectivity.GlobalAddressResolver;
import com.azure.cosmos.implementation.directconnectivity.Protocol;
import com.azure.cosmos.implementation.directconnectivity.Uri;
import com.azure.cosmos.implementation.directconnectivity.rntbd.OpenConnectionTask;
import com.azure.cosmos.implementation.directconnectivity.rntbd.ProactiveOpenConnectionsProcessor;
import com.azure.cosmos.implementation.http.HttpClient;
import com.azure.cosmos.implementation.perPartitionAutomaticFailover.PerPartitionAutomaticFailoverInfoHolder;
import com.azure.cosmos.implementation.perPartitionCircuitBreaker.GlobalPartitionEndpointManagerForPerPartitionCircuitBreaker;
import com.azure.cosmos.implementation.perPartitionCircuitBreaker.LocationHealthStatus;
import com.azure.cosmos.implementation.perPartitionCircuitBreaker.LocationSpecificHealthContext;
import com.azure.cosmos.implementation.guava25.collect.ImmutableList;
import com.azure.cosmos.implementation.perPartitionCircuitBreaker.PerPartitionCircuitBreakerInfoHolder;
import com.azure.cosmos.implementation.perPartitionCircuitBreaker.PartitionLevelCircuitBreakerConfig;
import com.azure.cosmos.implementation.perPartitionCircuitBreaker.PerPartitionCircuitBreakerMetrics;
import com.azure.cosmos.implementation.routing.RegionalRoutingContext;
import com.azure.cosmos.models.CosmosClientTelemetryConfig;
import com.azure.cosmos.models.CosmosMetricName;
import com.azure.cosmos.models.CosmosMicrometerMetricsOptions;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.Tag;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.netty.channel.ConnectTimeoutException;
import org.apache.commons.lang3.tuple.Pair;
import org.mockito.Mockito;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import reactor.core.Disposable;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import reactor.test.scheduler.VirtualTimeScheduler;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

import static com.azure.cosmos.implementation.TestUtils.mockDiagnosticsClientContext;
import static com.azure.cosmos.implementation.directconnectivity.ReflectionUtils.getClassBySimpleName;
import static org.assertj.core.api.Assertions.assertThat;

public class GlobalPartitionEndpointManagerForPPCBUnitTests {

    private static final Logger logger = LoggerFactory.getLogger(GlobalPartitionEndpointManagerForPPCBUnitTests.class);
    private final static Pair<URI, String> LocationEastUsEndpointToLocationPair = Pair.of(createUrl("https://contoso-east-us.documents.azure.com"), "eastus");
    private final static Pair<URI, String> LocationEastUs2EndpointToLocationPair = Pair.of(createUrl("https://contoso-east-us-2.documents.azure.com"), "eastus2");
    private final static Pair<URI, String> LocationCentralUsEndpointToLocationPair = Pair.of(createUrl("https://contoso-central-us.documents.azure.com"), "centralus");

    private static final boolean READ_OPERATION_TRUE = true;
    private static final String PPCB_RECOVERY_CONFIG
        = "{\"isPartitionLevelCircuitBreakerEnabled\":true,"
        + "\"circuitBreakerType\":\"CONSECUTIVE_EXCEPTION_COUNT_BASED\","
        + "\"consecutiveExceptionCountToleratedForReads\":10,"
        + "\"consecutiveExceptionCountToleratedForWrites\":5}";

    private GlobalEndpointManager globalEndpointManagerMock;

    @BeforeClass(groups = {"unit"})
    public void beforeClass() {
        this.globalEndpointManagerMock = Mockito.mock(GlobalEndpointManager.class);

        Mockito
            .when(this.globalEndpointManagerMock.getRegionName(LocationEastUsEndpointToLocationPair.getKey(), OperationType.Read))
            .thenReturn(LocationEastUsEndpointToLocationPair.getRight());
        Mockito
            .when(this.globalEndpointManagerMock.getRegionName(LocationEastUsEndpointToLocationPair.getKey(), OperationType.Create))
            .thenReturn(LocationEastUsEndpointToLocationPair.getRight());
        Mockito
            .when(this.globalEndpointManagerMock.getRegionName(LocationCentralUsEndpointToLocationPair.getKey(), OperationType.Read))
            .thenReturn(LocationCentralUsEndpointToLocationPair.getRight());
        Mockito
            .when(this.globalEndpointManagerMock.getRegionName(LocationCentralUsEndpointToLocationPair.getKey(), OperationType.Create))
            .thenReturn(LocationCentralUsEndpointToLocationPair.getRight());
        Mockito
            .when(this.globalEndpointManagerMock.getRegionName(LocationEastUs2EndpointToLocationPair.getKey(), OperationType.Read))
            .thenReturn(LocationEastUs2EndpointToLocationPair.getRight());
        Mockito
            .when(this.globalEndpointManagerMock.getRegionName(LocationEastUs2EndpointToLocationPair.getKey(), OperationType.Create))
            .thenReturn(LocationEastUs2EndpointToLocationPair.getRight());
    }

    @DataProvider(name = "partitionLevelCircuitBreakerConfigs")
    public Object[][] partitionLevelCircuitBreakerConfigs() {
        return new Object[][]{
            new Object[]{
                "{\"isPartitionLevelCircuitBreakerEnabled\": true, "
                    + "\"circuitBreakerType\": \"CONSECUTIVE_EXCEPTION_COUNT_BASED\","
                    + "\"consecutiveExceptionCountToleratedForReads\": 10,"
                    + "\"consecutiveExceptionCountToleratedForWrites\": 5,"
                    + "}",
                READ_OPERATION_TRUE
            },
            new Object[]{
                "{\"isPartitionLevelCircuitBreakerEnabled\": true, "
                    + "\"circuitBreakerType\": \"CONSECUTIVE_EXCEPTION_COUNT_BASED\","
                    + "\"consecutiveExceptionCountToleratedForReads\": 10,"
                    + "\"consecutiveExceptionCountToleratedForWrites\": 5,"
                    + "}",
                !READ_OPERATION_TRUE
            }
        };
    }

    @DataProvider(name = "nullPartitionKeyRangeHandlingArgs")
    public Object[][] nullPartitionKeyRangeHandlingArgs() {
        /*
           Dimensions:
             1) resolvedPartitionKeyRangeForCircuitBreaker present or absent
             2) isCancellationException true/false
             3) resolvedPartitionKeyRange (normal routing) present or absent (to cover early-return branch where
                resolvedPartitionKeyRangeForCircuitBreaker != null but resolvedPartitionKeyRange == null)
         */
        return new Object[][] {
            // resolvedPartitionKeyRangeForCircuitBreaker = null, cancellation=true  (should NOT throw)
            { false, true,  true  }, // keep resolvedPartitionKeyRange present (value doesn't matter here)
            // resolvedPartitionKeyRangeForCircuitBreaker = null, cancellation=false (should throw 500 / 20913)
            { false, false, true  },
            // resolvedPartitionKeyRangeForCircuitBreaker = present, but resolvedPartitionKeyRange = null AND cancellation flag irrelevant (early return, no throw)
            { true,  true,  false },
            { true,  false, false }
        };
    }

    @DataProvider(name = "addressCacheStates")
    public Object[][] addressCacheStates() {
        return new Object[][] {
            { false, false },
            { true, false },
            { true, true }
        };
    }

    @Test(groups = {"unit"}, dataProvider = "partitionLevelCircuitBreakerConfigs")
    public void recordHealthyStatus(String partitionLevelCircuitBreakerConfigAsJsonString, boolean readOperationTrue) throws IllegalAccessException, NoSuchFieldException {

        System.setProperty("COSMOS.PARTITION_LEVEL_CIRCUIT_BREAKER_CONFIG", partitionLevelCircuitBreakerConfigAsJsonString);

        try {
            GlobalPartitionEndpointManagerForPerPartitionCircuitBreaker globalPartitionEndpointManagerForCircuitBreaker
                = new GlobalPartitionEndpointManagerForPerPartitionCircuitBreaker(this.globalEndpointManagerMock);

            String pkRangeId = "0";
            String minInclusive = "AA";
            String maxExclusive = "BB";
            String collectionResourceId = "dbs/db1/colls/coll1";

            RxDocumentServiceRequest request = constructRxDocumentServiceRequestInstance(
                readOperationTrue ? OperationType.Read : OperationType.Create,
                ResourceType.Document,
                collectionResourceId,
                pkRangeId,
                collectionResourceId,
                minInclusive,
                maxExclusive,
                LocationEastUs2EndpointToLocationPair.getKey());

            globalPartitionEndpointManagerForCircuitBreaker
                .handleLocationSuccessForPartitionKeyRange(request);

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
                = (ConcurrentHashMap<PartitionKeyRangeWrapper, ?>) partitionKeyRangeToLocationSpecificUnavailabilityInfoField.get(globalPartitionEndpointManagerForCircuitBreaker);

            Object partitionAndLocationSpecificUnavailabilityInfo
                = partitionKeyRangeToLocationSpecificUnavailabilityInfo.get(new PartitionKeyRangeWrapper(request.requestContext.resolvedPartitionKeyRange, collectionResourceId));

            ConcurrentHashMap<RegionalRoutingContext, LocationSpecificHealthContext> locationEndpointToLocationSpecificContextForPartition
                = (ConcurrentHashMap<RegionalRoutingContext, LocationSpecificHealthContext>) locationEndpointToLocationSpecificContextForPartitionField.get(partitionAndLocationSpecificUnavailabilityInfo);

            LocationSpecificHealthContext locationSpecificHealthContext
                = locationEndpointToLocationSpecificContextForPartition.get(new RegionalRoutingContext(LocationEastUs2EndpointToLocationPair.getKey()));

            assertThat(locationSpecificHealthContext.isRegionAvailableToProcessRequests()).isTrue();
            assertThat(locationSpecificHealthContext.isExceptionThresholdBreached()).isFalse();
        } finally {
            System.clearProperty("COSMOS.PARTITION_LEVEL_CIRCUIT_BREAKER_CONFIG");
        }
    }

    @Test(groups = {"unit"}, dataProvider = "partitionLevelCircuitBreakerConfigs")
    public void recordHealthyToHealthyWithFailuresStatusTransition(String partitionLevelCircuitBreakerConfigAsJsonString, boolean readOperationTrue) throws IllegalAccessException, NoSuchFieldException {

        System.setProperty("COSMOS.PARTITION_LEVEL_CIRCUIT_BREAKER_CONFIG", partitionLevelCircuitBreakerConfigAsJsonString);

        try {
            GlobalPartitionEndpointManagerForPerPartitionCircuitBreaker globalPartitionEndpointManagerForCircuitBreaker
                = new GlobalPartitionEndpointManagerForPerPartitionCircuitBreaker(this.globalEndpointManagerMock);

            String pkRangeId = "0";
            String minInclusive = "AA";
            String maxExclusive = "BB";
            String collectionResourceId = "dbs/db1/colls/coll1";

            List<RegionalRoutingContext> applicableReadWriteEndpoints = ImmutableList.of(
                    LocationEastUs2EndpointToLocationPair,
                    LocationEastUsEndpointToLocationPair,
                    LocationCentralUsEndpointToLocationPair)
                .stream()
                .map(uriStringPair -> new RegionalRoutingContext(uriStringPair.getLeft()))
                .collect(Collectors.toList());

            RxDocumentServiceRequest request = constructRxDocumentServiceRequestInstance(
                readOperationTrue ? OperationType.Read : OperationType.Create,
                ResourceType.Document,
                collectionResourceId,
                pkRangeId,
                collectionResourceId,
                minInclusive,
                maxExclusive,
                LocationEastUs2EndpointToLocationPair.getKey());

            Mockito.when(this.globalEndpointManagerMock.getReadEndpoints()).thenReturn((UnmodifiableList<RegionalRoutingContext>) UnmodifiableList.unmodifiableList(applicableReadWriteEndpoints));
            Mockito.when(this.globalEndpointManagerMock.getWriteEndpoints()).thenReturn((UnmodifiableList<RegionalRoutingContext>) UnmodifiableList.unmodifiableList(applicableReadWriteEndpoints));

            globalPartitionEndpointManagerForCircuitBreaker
                .handleLocationExceptionForPartitionKeyRange(request, new RegionalRoutingContext(LocationEastUs2EndpointToLocationPair.getKey()), false);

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
                = (ConcurrentHashMap<PartitionKeyRangeWrapper, ?>) partitionKeyRangeToLocationSpecificUnavailabilityInfoField.get(globalPartitionEndpointManagerForCircuitBreaker);

            Object partitionAndLocationSpecificUnavailabilityInfo
                = partitionKeyRangeToLocationSpecificUnavailabilityInfo.get(new PartitionKeyRangeWrapper(request.requestContext.resolvedPartitionKeyRange, collectionResourceId));

            ConcurrentHashMap<RegionalRoutingContext, LocationSpecificHealthContext> locationEndpointToLocationSpecificContextForPartition
                = (ConcurrentHashMap<RegionalRoutingContext, LocationSpecificHealthContext>) locationEndpointToLocationSpecificContextForPartitionField.get(partitionAndLocationSpecificUnavailabilityInfo);

            LocationSpecificHealthContext locationSpecificHealthContext
                = locationEndpointToLocationSpecificContextForPartition.get(new RegionalRoutingContext(LocationEastUs2EndpointToLocationPair.getKey()));

            assertThat(locationSpecificHealthContext.isRegionAvailableToProcessRequests()).isTrue();
            assertThat(locationSpecificHealthContext.isExceptionThresholdBreached()).isFalse();
        } finally {
            System.clearProperty("COSMOS.PARTITION_LEVEL_CIRCUIT_BREAKER_CONFIG");
        }
    }

    @Test(groups = {"unit"}, dataProvider = "partitionLevelCircuitBreakerConfigs")
    public void recordHealthyWithFailuresToUnavailableStatusTransition(String partitionLevelCircuitBreakerConfigAsJsonString, boolean readOperationTrue) throws IllegalAccessException, NoSuchFieldException {

        System.setProperty("COSMOS.PARTITION_LEVEL_CIRCUIT_BREAKER_CONFIG", partitionLevelCircuitBreakerConfigAsJsonString);

        try {
            GlobalPartitionEndpointManagerForPerPartitionCircuitBreaker globalPartitionEndpointManagerForCircuitBreaker
                = new GlobalPartitionEndpointManagerForPerPartitionCircuitBreaker(this.globalEndpointManagerMock);

            String pkRangeId = "0";
            String minInclusive = "AA";
            String maxExclusive = "BB";
            String collectionResourceId = "dbs/db1/colls/coll1";

            List<RegionalRoutingContext> applicableReadWriteEndpoints = ImmutableList.of(
                    LocationEastUs2EndpointToLocationPair,
                    LocationEastUsEndpointToLocationPair,
                    LocationCentralUsEndpointToLocationPair)
                .stream()
                .map(uriStringPair -> new RegionalRoutingContext(uriStringPair.getLeft()))
                .collect(Collectors.toList());

            RxDocumentServiceRequest request = constructRxDocumentServiceRequestInstance(
                readOperationTrue ? OperationType.Read : OperationType.Create,
                ResourceType.Document,
                collectionResourceId,
                pkRangeId,
                collectionResourceId,
                minInclusive,
                maxExclusive,
                LocationEastUs2EndpointToLocationPair.getKey());

            Mockito.when(this.globalEndpointManagerMock.getApplicableWriteRegionalRoutingContexts(Mockito.anyList())).thenReturn((UnmodifiableList<RegionalRoutingContext>) UnmodifiableList.unmodifiableList(applicableReadWriteEndpoints));
            Mockito.when(this.globalEndpointManagerMock.getApplicableReadRegionalRoutingContexts(Mockito.anyList())).thenReturn((UnmodifiableList<RegionalRoutingContext>) UnmodifiableList.unmodifiableList(applicableReadWriteEndpoints));

            int exceptionCountToHandle
                = globalPartitionEndpointManagerForCircuitBreaker.getConsecutiveExceptionBasedCircuitBreaker().getAllowedExceptionCountToMaintainStatus(LocationHealthStatus.HealthyWithFailures, readOperationTrue);

            for (int i = 1; i <= exceptionCountToHandle; i++) {
                globalPartitionEndpointManagerForCircuitBreaker
                    .handleLocationExceptionForPartitionKeyRange(request, new RegionalRoutingContext(LocationEastUs2EndpointToLocationPair.getKey()), false);
            }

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
                = (ConcurrentHashMap<PartitionKeyRangeWrapper, ?>) partitionKeyRangeToLocationSpecificUnavailabilityInfoField.get(globalPartitionEndpointManagerForCircuitBreaker);

            Object partitionAndLocationSpecificUnavailabilityInfo
                = partitionKeyRangeToLocationSpecificUnavailabilityInfo.get(new PartitionKeyRangeWrapper(request.requestContext.resolvedPartitionKeyRange, collectionResourceId));

            ConcurrentHashMap<RegionalRoutingContext, LocationSpecificHealthContext> locationEndpointToLocationSpecificContextForPartition
                = (ConcurrentHashMap<RegionalRoutingContext, LocationSpecificHealthContext>) locationEndpointToLocationSpecificContextForPartitionField.get(partitionAndLocationSpecificUnavailabilityInfo);

            LocationSpecificHealthContext locationSpecificHealthContext
                = locationEndpointToLocationSpecificContextForPartition.get(new RegionalRoutingContext(LocationEastUs2EndpointToLocationPair.getKey()));

            assertThat(locationSpecificHealthContext.isRegionAvailableToProcessRequests()).isFalse();
            assertThat(locationSpecificHealthContext.isExceptionThresholdBreached()).isTrue();
        } finally {
            System.clearProperty("COSMOS.PARTITION_LEVEL_CIRCUIT_BREAKER_CONFIG");
        }
    }

    @Test(groups = {"unit"}, dataProvider = "partitionLevelCircuitBreakerConfigs")
    public void recordUnavailableToHealthyTentativeStatusTransition(String partitionLevelCircuitBreakerConfigAsJsonString, boolean readOperationTrue) throws IllegalAccessException, NoSuchFieldException {

        System.setProperty("COSMOS.PARTITION_LEVEL_CIRCUIT_BREAKER_CONFIG", partitionLevelCircuitBreakerConfigAsJsonString);

        try {
            GlobalPartitionEndpointManagerForPerPartitionCircuitBreaker globalPartitionEndpointManagerForCircuitBreaker
                = new GlobalPartitionEndpointManagerForPerPartitionCircuitBreaker(this.globalEndpointManagerMock);

            globalPartitionEndpointManagerForCircuitBreaker.init();

            String pkRangeId = "0";
            String minInclusive = "AA";
            String maxExclusive = "BB";
            String collectionResourceId = "dbs/db1/colls/coll1";

            List<RegionalRoutingContext> applicableReadWriteEndpoints = ImmutableList.of(
                    LocationEastUs2EndpointToLocationPair,
                    LocationEastUsEndpointToLocationPair,
                    LocationCentralUsEndpointToLocationPair)
                .stream()
                .map(uriStringPair -> new RegionalRoutingContext(uriStringPair.getLeft()))
                .collect(Collectors.toList());

            RxDocumentServiceRequest request = constructRxDocumentServiceRequestInstance(
                readOperationTrue ? OperationType.Read : OperationType.Create,
                ResourceType.Document,
                collectionResourceId,
                pkRangeId,
                collectionResourceId,
                minInclusive,
                maxExclusive,
                LocationEastUs2EndpointToLocationPair.getKey());

            Mockito.when(this.globalEndpointManagerMock.getApplicableWriteRegionalRoutingContexts(Mockito.anyList())).thenReturn((UnmodifiableList<RegionalRoutingContext>) UnmodifiableList.unmodifiableList(applicableReadWriteEndpoints));
            Mockito.when(this.globalEndpointManagerMock.getApplicableReadRegionalRoutingContexts(Mockito.anyList())).thenReturn((UnmodifiableList<RegionalRoutingContext>) UnmodifiableList.unmodifiableList(applicableReadWriteEndpoints));

            int exceptionCountToHandle
                = globalPartitionEndpointManagerForCircuitBreaker.getConsecutiveExceptionBasedCircuitBreaker().getAllowedExceptionCountToMaintainStatus(LocationHealthStatus.HealthyWithFailures, readOperationTrue);

            for (int i = 1; i <= exceptionCountToHandle; i++) {
                globalPartitionEndpointManagerForCircuitBreaker
                    .handleLocationExceptionForPartitionKeyRange(request, new RegionalRoutingContext(LocationEastUs2EndpointToLocationPair.getKey()), false);
            }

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
                = (ConcurrentHashMap<PartitionKeyRangeWrapper, ?>) partitionKeyRangeToLocationSpecificUnavailabilityInfoField.get(globalPartitionEndpointManagerForCircuitBreaker);

            Object partitionAndLocationSpecificUnavailabilityInfo
                = partitionKeyRangeToLocationSpecificUnavailabilityInfo.get(new PartitionKeyRangeWrapper(request.requestContext.resolvedPartitionKeyRange, collectionResourceId));

            ConcurrentHashMap<RegionalRoutingContext, LocationSpecificHealthContext> locationEndpointToLocationSpecificContextForPartition
                = (ConcurrentHashMap<RegionalRoutingContext, LocationSpecificHealthContext>) locationEndpointToLocationSpecificContextForPartitionField.get(partitionAndLocationSpecificUnavailabilityInfo);

            LocationSpecificHealthContext locationSpecificHealthContext
                = locationEndpointToLocationSpecificContextForPartition.get(new RegionalRoutingContext(LocationEastUs2EndpointToLocationPair.getKey()));

            assertThat(locationSpecificHealthContext.isRegionAvailableToProcessRequests()).isFalse();
            assertThat(locationSpecificHealthContext.isExceptionThresholdBreached()).isTrue();

            try {
                Thread.sleep(65_000);
            } catch (Exception ex) {
                throw new RuntimeException(ex);
            }

            locationSpecificHealthContext = locationEndpointToLocationSpecificContextForPartition.get(new RegionalRoutingContext(LocationEastUs2EndpointToLocationPair.getKey()));

            assertThat(locationSpecificHealthContext.isRegionAvailableToProcessRequests()).isTrue();
            assertThat(locationSpecificHealthContext.isExceptionThresholdBreached()).isFalse();
        } finally {
            System.clearProperty("COSMOS.PARTITION_LEVEL_CIRCUIT_BREAKER_CONFIG");
        }
    }

    @Test(groups = {"unit"}, dataProvider = "partitionLevelCircuitBreakerConfigs")
    public void recordHealthyTentativeToHealthyStatusTransition(String partitionLevelCircuitBreakerConfigAsJsonString, boolean readOperationTrue) throws IllegalAccessException, NoSuchFieldException {

        System.setProperty("COSMOS.PARTITION_LEVEL_CIRCUIT_BREAKER_CONFIG", partitionLevelCircuitBreakerConfigAsJsonString);

        try {
            GlobalPartitionEndpointManagerForPerPartitionCircuitBreaker globalPartitionEndpointManagerForCircuitBreaker
                = new GlobalPartitionEndpointManagerForPerPartitionCircuitBreaker(this.globalEndpointManagerMock);

            globalPartitionEndpointManagerForCircuitBreaker.init();

            String pkRangeId = "0";
            String minInclusive = "AA";
            String maxExclusive = "BB";
            String collectionResourceId = "dbs/db1/colls/coll1";

            List<RegionalRoutingContext> applicableReadWriteEndpoints = ImmutableList.of(
                    LocationEastUs2EndpointToLocationPair,
                    LocationEastUsEndpointToLocationPair,
                    LocationCentralUsEndpointToLocationPair)
                .stream()
                .map(uriStringPair -> new RegionalRoutingContext(uriStringPair.getLeft()))
                .collect(Collectors.toList());

            RxDocumentServiceRequest request = constructRxDocumentServiceRequestInstance(
                readOperationTrue ? OperationType.Read : OperationType.Create,
                ResourceType.Document,
                collectionResourceId,
                pkRangeId,
                collectionResourceId,
                minInclusive,
                maxExclusive,
                LocationEastUs2EndpointToLocationPair.getKey());

            Mockito.when(this.globalEndpointManagerMock.getApplicableWriteRegionalRoutingContexts(Mockito.anyList())).thenReturn((UnmodifiableList<RegionalRoutingContext>) UnmodifiableList.unmodifiableList(applicableReadWriteEndpoints));
            Mockito.when(this.globalEndpointManagerMock.getApplicableReadRegionalRoutingContexts(Mockito.anyList())).thenReturn((UnmodifiableList<RegionalRoutingContext>) UnmodifiableList.unmodifiableList(applicableReadWriteEndpoints));

            int exceptionCountToHandle
                = globalPartitionEndpointManagerForCircuitBreaker.getConsecutiveExceptionBasedCircuitBreaker().getAllowedExceptionCountToMaintainStatus(LocationHealthStatus.HealthyWithFailures, readOperationTrue);

            for (int i = 1; i <= exceptionCountToHandle; i++) {
                globalPartitionEndpointManagerForCircuitBreaker
                    .handleLocationExceptionForPartitionKeyRange(request, new RegionalRoutingContext(LocationEastUs2EndpointToLocationPair.getKey()), false);
            }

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
                = (ConcurrentHashMap<PartitionKeyRangeWrapper, ?>) partitionKeyRangeToLocationSpecificUnavailabilityInfoField.get(globalPartitionEndpointManagerForCircuitBreaker);

            Object partitionAndLocationSpecificUnavailabilityInfo
                = partitionKeyRangeToLocationSpecificUnavailabilityInfo.get(new PartitionKeyRangeWrapper(request.requestContext.resolvedPartitionKeyRange, collectionResourceId));

            ConcurrentHashMap<RegionalRoutingContext, LocationSpecificHealthContext> locationEndpointToLocationSpecificContextForPartition
                = (ConcurrentHashMap<RegionalRoutingContext, LocationSpecificHealthContext>) locationEndpointToLocationSpecificContextForPartitionField.get(partitionAndLocationSpecificUnavailabilityInfo);

            LocationSpecificHealthContext locationSpecificHealthContext
                = locationEndpointToLocationSpecificContextForPartition.get(new RegionalRoutingContext(LocationEastUs2EndpointToLocationPair.getKey()));

            assertThat(locationSpecificHealthContext.isRegionAvailableToProcessRequests()).isFalse();
            assertThat(locationSpecificHealthContext.isExceptionThresholdBreached()).isTrue();

            try {
                Thread.sleep(90_000);
            } catch (Exception ex) {
                throw new RuntimeException(ex);
            }

            locationSpecificHealthContext = locationEndpointToLocationSpecificContextForPartition.get(new RegionalRoutingContext(LocationEastUs2EndpointToLocationPair.getKey()));

            int successCountToUpgradeStatus = globalPartitionEndpointManagerForCircuitBreaker.getConsecutiveExceptionBasedCircuitBreaker().getMinimumSuccessCountForStatusUpgrade(LocationHealthStatus.HealthyTentative, readOperationTrue);

            for (int i = 1; i <= successCountToUpgradeStatus + 1; i++) {
                globalPartitionEndpointManagerForCircuitBreaker
                    .handleLocationSuccessForPartitionKeyRange(request);
            }

            assertThat(locationSpecificHealthContext.isRegionAvailableToProcessRequests()).isTrue();
            assertThat(locationSpecificHealthContext.isExceptionThresholdBreached()).isFalse();

        } finally {
            System.clearProperty("COSMOS.PARTITION_LEVEL_CIRCUIT_BREAKER_CONFIG");
        }
    }

    @Test(groups = {"unit"}, dataProvider = "partitionLevelCircuitBreakerConfigs")
    public void recordHealthyTentativeToUnavailableTransition(String partitionLevelCircuitBreakerConfigAsJsonString, boolean readOperationTrue) throws IllegalAccessException, NoSuchFieldException {

        System.setProperty("COSMOS.PARTITION_LEVEL_CIRCUIT_BREAKER_CONFIG", partitionLevelCircuitBreakerConfigAsJsonString);

        try {
            GlobalPartitionEndpointManagerForPerPartitionCircuitBreaker globalPartitionEndpointManagerForCircuitBreaker
                = new GlobalPartitionEndpointManagerForPerPartitionCircuitBreaker(this.globalEndpointManagerMock);

            globalPartitionEndpointManagerForCircuitBreaker.init();

            String pkRangeId = "0";
            String minInclusive = "AA";
            String maxExclusive = "BB";
            String collectionResourceId = "dbs/db1/colls/coll1";

            List<RegionalRoutingContext> applicableReadWriteEndpoints = ImmutableList.of(
                    LocationEastUs2EndpointToLocationPair,
                    LocationEastUsEndpointToLocationPair,
                    LocationCentralUsEndpointToLocationPair)
                .stream()
                .map(uriStringPair -> new RegionalRoutingContext(uriStringPair.getLeft()))
                .collect(Collectors.toList());

            RxDocumentServiceRequest request = constructRxDocumentServiceRequestInstance(
                readOperationTrue ? OperationType.Read : OperationType.Create,
                ResourceType.Document,
                collectionResourceId,
                pkRangeId,
                collectionResourceId,
                minInclusive,
                maxExclusive,
                LocationEastUs2EndpointToLocationPair.getKey());

            Mockito.when(this.globalEndpointManagerMock.getApplicableWriteRegionalRoutingContexts(Mockito.anyList())).thenReturn((UnmodifiableList<RegionalRoutingContext>) UnmodifiableList.unmodifiableList(applicableReadWriteEndpoints));
            Mockito.when(this.globalEndpointManagerMock.getApplicableReadRegionalRoutingContexts(Mockito.anyList())).thenReturn((UnmodifiableList<RegionalRoutingContext>) UnmodifiableList.unmodifiableList(applicableReadWriteEndpoints));

            int exceptionCountToHandle
                = globalPartitionEndpointManagerForCircuitBreaker.getConsecutiveExceptionBasedCircuitBreaker().getAllowedExceptionCountToMaintainStatus(LocationHealthStatus.HealthyWithFailures, readOperationTrue);

            for (int i = 1; i <= exceptionCountToHandle; i++) {
                globalPartitionEndpointManagerForCircuitBreaker
                    .handleLocationExceptionForPartitionKeyRange(request, new RegionalRoutingContext(LocationEastUs2EndpointToLocationPair.getKey()), false);
            }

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
                = (ConcurrentHashMap<PartitionKeyRangeWrapper, ?>) partitionKeyRangeToLocationSpecificUnavailabilityInfoField.get(globalPartitionEndpointManagerForCircuitBreaker);

            Object partitionAndLocationSpecificUnavailabilityInfo
                = partitionKeyRangeToLocationSpecificUnavailabilityInfo.get(new PartitionKeyRangeWrapper(request.requestContext.resolvedPartitionKeyRange, collectionResourceId));

            ConcurrentHashMap<RegionalRoutingContext, LocationSpecificHealthContext> locationEndpointToLocationSpecificContextForPartition
                = (ConcurrentHashMap<RegionalRoutingContext, LocationSpecificHealthContext>) locationEndpointToLocationSpecificContextForPartitionField.get(partitionAndLocationSpecificUnavailabilityInfo);

            LocationSpecificHealthContext locationSpecificHealthContext
                = locationEndpointToLocationSpecificContextForPartition.get(new RegionalRoutingContext(LocationEastUs2EndpointToLocationPair.getKey()));

            assertThat(locationSpecificHealthContext.isRegionAvailableToProcessRequests()).isFalse();
            assertThat(locationSpecificHealthContext.isExceptionThresholdBreached()).isTrue();

            try {
                Thread.sleep(65_000);
            } catch (Exception ex) {
                throw new RuntimeException(ex);
            }

            exceptionCountToHandle = globalPartitionEndpointManagerForCircuitBreaker.getConsecutiveExceptionBasedCircuitBreaker().getAllowedExceptionCountToMaintainStatus(LocationHealthStatus.HealthyTentative, readOperationTrue);

            for (int i = 1; i <= exceptionCountToHandle; i++) {
                globalPartitionEndpointManagerForCircuitBreaker
                    .handleLocationExceptionForPartitionKeyRange(request, new RegionalRoutingContext(LocationEastUs2EndpointToLocationPair.getKey()), false);
            }

            locationSpecificHealthContext = locationEndpointToLocationSpecificContextForPartition.get(new RegionalRoutingContext(LocationEastUs2EndpointToLocationPair.getKey()));

            assertThat(locationSpecificHealthContext.isRegionAvailableToProcessRequests()).isFalse();
            assertThat(locationSpecificHealthContext.isExceptionThresholdBreached()).isTrue();
        } finally {
            System.clearProperty("COSMOS.PARTITION_LEVEL_CIRCUIT_BREAKER_CONFIG");
        }
    }

    @Test(groups = {"unit"}, dataProvider = "partitionLevelCircuitBreakerConfigs")
    public void allRegionsUnavailableHandling(String partitionLevelCircuitBreakerConfigAsJsonString, boolean readOperationTrue) throws IllegalAccessException, NoSuchFieldException {
        System.setProperty("COSMOS.PARTITION_LEVEL_CIRCUIT_BREAKER_CONFIG", partitionLevelCircuitBreakerConfigAsJsonString);

        try {
            GlobalPartitionEndpointManagerForPerPartitionCircuitBreaker globalPartitionEndpointManagerForCircuitBreaker
                = new GlobalPartitionEndpointManagerForPerPartitionCircuitBreaker(this.globalEndpointManagerMock);

            globalPartitionEndpointManagerForCircuitBreaker.init();

            String pkRangeId = "0";
            String minInclusive = "AA";
            String maxExclusive = "BB";
            String collectionResourceId = "dbs/db1/colls/coll1";

            List<RegionalRoutingContext> applicableReadWriteEndpoints = ImmutableList.of(
                    LocationEastUs2EndpointToLocationPair,
                    LocationEastUsEndpointToLocationPair,
                    LocationCentralUsEndpointToLocationPair)
                .stream()
                .map(uriStringPair -> new RegionalRoutingContext(uriStringPair.getLeft()))
                .collect(Collectors.toList());

            RxDocumentServiceRequest request = constructRxDocumentServiceRequestInstance(
                readOperationTrue ? OperationType.Read : OperationType.Create,
                ResourceType.Document,
                collectionResourceId,
                pkRangeId,
                collectionResourceId,
                minInclusive,
                maxExclusive,
                LocationEastUs2EndpointToLocationPair.getKey());

            Mockito.when(this.globalEndpointManagerMock.getApplicableWriteRegionalRoutingContexts(Mockito.anyList())).thenReturn((UnmodifiableList<RegionalRoutingContext>) UnmodifiableList.unmodifiableList(applicableReadWriteEndpoints));
            Mockito.when(this.globalEndpointManagerMock.getApplicableReadRegionalRoutingContexts(Mockito.anyList())).thenReturn((UnmodifiableList<RegionalRoutingContext>) UnmodifiableList.unmodifiableList(applicableReadWriteEndpoints));

            int exceptionCountToHandle
                = globalPartitionEndpointManagerForCircuitBreaker
                .getConsecutiveExceptionBasedCircuitBreaker()
                .getAllowedExceptionCountToMaintainStatus(LocationHealthStatus.HealthyWithFailures, readOperationTrue);

            for (int i = 1; i <= exceptionCountToHandle; i++) {
                globalPartitionEndpointManagerForCircuitBreaker
                    .handleLocationExceptionForPartitionKeyRange(request, new RegionalRoutingContext(LocationEastUs2EndpointToLocationPair.getKey()), false);
                globalPartitionEndpointManagerForCircuitBreaker
                    .handleLocationExceptionForPartitionKeyRange(request, new RegionalRoutingContext(LocationEastUsEndpointToLocationPair.getKey()), false);
                globalPartitionEndpointManagerForCircuitBreaker
                    .handleLocationExceptionForPartitionKeyRange(request, new RegionalRoutingContext(LocationCentralUsEndpointToLocationPair.getKey()), false);
            }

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
                = (ConcurrentHashMap<PartitionKeyRangeWrapper, ?>) partitionKeyRangeToLocationSpecificUnavailabilityInfoField.get(globalPartitionEndpointManagerForCircuitBreaker);

            Object partitionAndLocationSpecificUnavailabilityInfo
                = partitionKeyRangeToLocationSpecificUnavailabilityInfo.get(new PartitionKeyRangeWrapper(request.requestContext.resolvedPartitionKeyRange, collectionResourceId));

            assertThat(partitionAndLocationSpecificUnavailabilityInfo).isNull();
        } finally {
            System.clearProperty("COSMOS.PARTITION_LEVEL_CIRCUIT_BREAKER_CONFIG");
        }
    }

    @Test(groups = {"unit"}, dataProvider = "partitionLevelCircuitBreakerConfigs")
    public void multiContainerBothWithSinglePartitionHealthyToUnavailableHandling(String partitionLevelCircuitBreakerConfigAsJsonString, boolean readOperationTrue) throws NoSuchFieldException, IllegalAccessException {
        System.setProperty("COSMOS.PARTITION_LEVEL_CIRCUIT_BREAKER_CONFIG", partitionLevelCircuitBreakerConfigAsJsonString);

        try {

            GlobalPartitionEndpointManagerForPerPartitionCircuitBreaker globalPartitionEndpointManagerForCircuitBreaker
                = new GlobalPartitionEndpointManagerForPerPartitionCircuitBreaker(this.globalEndpointManagerMock);

            String pkRangeId = "0";
            String minInclusive = "AA";
            String maxExclusive = "BB";
            String collectionResourceId1 = "dbs/db1/colls/coll1";
            String collectionResourceId2 = "dbs/db1/colls/coll2";

            List<RegionalRoutingContext> applicableReadWriteEndpoints = ImmutableList.of(
                    LocationEastUs2EndpointToLocationPair,
                    LocationEastUsEndpointToLocationPair,
                    LocationCentralUsEndpointToLocationPair)
                .stream()
                .map(uriStringPair -> new RegionalRoutingContext(uriStringPair.getLeft()))
                .collect(Collectors.toList());

            RxDocumentServiceRequest request1 = constructRxDocumentServiceRequestInstance(
                readOperationTrue ? OperationType.Read : OperationType.Create,
                ResourceType.Document,
                collectionResourceId1,
                pkRangeId,
                collectionResourceId1,
                minInclusive,
                maxExclusive,
                LocationEastUs2EndpointToLocationPair.getKey());

            RxDocumentServiceRequest request2 = constructRxDocumentServiceRequestInstance(
                readOperationTrue ? OperationType.Read : OperationType.Create,
                ResourceType.Document,
                collectionResourceId2,
                pkRangeId,
                collectionResourceId2,
                minInclusive,
                maxExclusive,
                LocationEastUs2EndpointToLocationPair.getKey());

            Mockito.when(this.globalEndpointManagerMock.getApplicableWriteRegionalRoutingContexts(Mockito.anyList())).thenReturn((UnmodifiableList<RegionalRoutingContext>) UnmodifiableList.unmodifiableList(applicableReadWriteEndpoints));
            Mockito.when(this.globalEndpointManagerMock.getApplicableReadRegionalRoutingContexts(Mockito.anyList())).thenReturn((UnmodifiableList<RegionalRoutingContext>) UnmodifiableList.unmodifiableList(applicableReadWriteEndpoints));

            int exceptionCountToHandle
                = globalPartitionEndpointManagerForCircuitBreaker.getConsecutiveExceptionBasedCircuitBreaker().getAllowedExceptionCountToMaintainStatus(LocationHealthStatus.HealthyWithFailures, readOperationTrue);

            for (int i = 1; i <= exceptionCountToHandle; i++) {
                globalPartitionEndpointManagerForCircuitBreaker
                    .handleLocationExceptionForPartitionKeyRange(request1, new RegionalRoutingContext(LocationEastUs2EndpointToLocationPair.getKey()), false);
            }

            globalPartitionEndpointManagerForCircuitBreaker.handleLocationSuccessForPartitionKeyRange(request2);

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
                = (ConcurrentHashMap<PartitionKeyRangeWrapper, ?>) partitionKeyRangeToLocationSpecificUnavailabilityInfoField.get(globalPartitionEndpointManagerForCircuitBreaker);

            Object partitionLevelLocationUnavailabilityInfoSnapshotForColl1
                = partitionKeyRangeToLocationSpecificUnavailabilityInfo.get(new PartitionKeyRangeWrapper(
                new PartitionKeyRange(pkRangeId, minInclusive, maxExclusive), collectionResourceId1));

            ConcurrentHashMap<RegionalRoutingContext, LocationSpecificHealthContext> locationEndpointToLocationSpecificContextForPartitionForColl1
                = (ConcurrentHashMap<RegionalRoutingContext, LocationSpecificHealthContext>) locationEndpointToLocationSpecificContextForPartitionField.get(partitionLevelLocationUnavailabilityInfoSnapshotForColl1);

            Object partitionLevelLocationUnavailabilityInfoSnapshotForColl2
                = partitionKeyRangeToLocationSpecificUnavailabilityInfo.get(new PartitionKeyRangeWrapper(
                new PartitionKeyRange(pkRangeId, minInclusive, maxExclusive), collectionResourceId2));

            ConcurrentHashMap<RegionalRoutingContext, LocationSpecificHealthContext> locationEndpointToLocationSpecificContextForPartitionForColl2
                = (ConcurrentHashMap<RegionalRoutingContext, LocationSpecificHealthContext>) locationEndpointToLocationSpecificContextForPartitionField.get(partitionLevelLocationUnavailabilityInfoSnapshotForColl2);

            LocationSpecificHealthContext locationSpecificHealthContext1
                = locationEndpointToLocationSpecificContextForPartitionForColl1.get(new RegionalRoutingContext(LocationEastUs2EndpointToLocationPair.getKey()));

            LocationSpecificHealthContext locationSpecificHealthContext2
                = locationEndpointToLocationSpecificContextForPartitionForColl2.get(new RegionalRoutingContext(LocationEastUs2EndpointToLocationPair.getKey()));

            assertThat(locationSpecificHealthContext1.isRegionAvailableToProcessRequests()).isFalse();
            assertThat(locationSpecificHealthContext1.isExceptionThresholdBreached()).isTrue();

            assertThat(locationSpecificHealthContext2.isRegionAvailableToProcessRequests()).isTrue();
            assertThat(locationSpecificHealthContext2.isExceptionThresholdBreached()).isFalse();

        } finally {
            System.clearProperty("COSMOS.PARTITION_LEVEL_CIRCUIT_BREAKER_CONFIG");
        }
    }

    @Test(groups = {"unit"}, dataProvider = "partitionLevelCircuitBreakerConfigs")
    public void allRegionsUnavailableHandlingWithMultiThreading(String partitionLevelCircuitBreakerConfigAsJsonString, boolean readOperationTrue) {

        System.setProperty("COSMOS.PARTITION_LEVEL_CIRCUIT_BREAKER_CONFIG", partitionLevelCircuitBreakerConfigAsJsonString);

        try {

            int threadPoolSizeForExecutors = 4;

            ScheduledThreadPoolExecutor executorForEastUs = new ScheduledThreadPoolExecutor(threadPoolSizeForExecutors);
            executorForEastUs.setRemoveOnCancelPolicy(true);
            executorForEastUs.setExecuteExistingDelayedTasksAfterShutdownPolicy(false);

            ScheduledThreadPoolExecutor executorForCentralUs = new ScheduledThreadPoolExecutor(threadPoolSizeForExecutors);
            executorForCentralUs.setRemoveOnCancelPolicy(true);
            executorForCentralUs.setExecuteExistingDelayedTasksAfterShutdownPolicy(false);

            ScheduledThreadPoolExecutor executorForEastUs2 = new ScheduledThreadPoolExecutor(threadPoolSizeForExecutors);
            executorForEastUs2.setRemoveOnCancelPolicy(true);
            executorForEastUs2.setExecuteExistingDelayedTasksAfterShutdownPolicy(false);

            List<ScheduledFuture<?>> scheduledFutures = new ArrayList<>();

            String pkRangeId = "0";
            String minInclusive = "AA";
            String maxExclusive = "BB";
            String collectionResourceId = "dbs/db1/colls/coll1";
            PartitionKeyRange partitionKeyRange = new PartitionKeyRange(pkRangeId, minInclusive, maxExclusive);

            List<RegionalRoutingContext> applicableReadWriteEndpoints = ImmutableList.of(
                    LocationEastUs2EndpointToLocationPair,
                    LocationEastUsEndpointToLocationPair,
                    LocationCentralUsEndpointToLocationPair)
                .stream()
                .map(uriStringPair -> new RegionalRoutingContext(uriStringPair.getLeft()))
                .collect(Collectors.toList());

            Mockito.when(this.globalEndpointManagerMock.getApplicableWriteRegionalRoutingContexts(Mockito.anyList())).thenReturn((UnmodifiableList<RegionalRoutingContext>) UnmodifiableList.unmodifiableList(applicableReadWriteEndpoints));
            Mockito.when(this.globalEndpointManagerMock.getApplicableReadRegionalRoutingContexts(Mockito.anyList())).thenReturn((UnmodifiableList<RegionalRoutingContext>) UnmodifiableList.unmodifiableList(applicableReadWriteEndpoints));

            RxDocumentServiceRequest requestCentralUs = constructRxDocumentServiceRequestInstance(
                readOperationTrue ? OperationType.Read : OperationType.Create,
                ResourceType.Document,
                collectionResourceId,
                pkRangeId,
                collectionResourceId,
                minInclusive,
                maxExclusive,
                LocationCentralUsEndpointToLocationPair.getKey());

            RxDocumentServiceRequest requestEastUs = constructRxDocumentServiceRequestInstance(
                readOperationTrue ? OperationType.Read : OperationType.Create,
                ResourceType.Document,
                collectionResourceId,
                pkRangeId,
                collectionResourceId,
                minInclusive,
                maxExclusive,
                LocationEastUsEndpointToLocationPair.getKey());

            RxDocumentServiceRequest requestEastUs2 = constructRxDocumentServiceRequestInstance(
                readOperationTrue ? OperationType.Read : OperationType.Create,
                ResourceType.Document,
                collectionResourceId,
                pkRangeId,
                collectionResourceId,
                minInclusive,
                maxExclusive,
                LocationEastUs2EndpointToLocationPair.getKey());

            GlobalPartitionEndpointManagerForPerPartitionCircuitBreaker globalPartitionEndpointManagerForCircuitBreaker
                = new GlobalPartitionEndpointManagerForPerPartitionCircuitBreaker(this.globalEndpointManagerMock);

            int exceptionCountToHandle = globalPartitionEndpointManagerForCircuitBreaker
                .getConsecutiveExceptionBasedCircuitBreaker()
                .getAllowedExceptionCountToMaintainStatus(LocationHealthStatus.HealthyWithFailures, readOperationTrue);

            for (int i = 1; i <= exceptionCountToHandle * 10; i++) {

                ScheduledFuture<?> scheduledFutureForEastUs = executorForEastUs.schedule(
                    () -> validateAllRegionsAreNotUnavailableAfterExceptionInLocation(
                        globalPartitionEndpointManagerForCircuitBreaker,
                        requestEastUs,
                        LocationEastUsEndpointToLocationPair.getKey(),
                        collectionResourceId,
                        partitionKeyRange,
                        applicableReadWriteEndpoints),
                    1,
                    TimeUnit.MILLISECONDS);

                ScheduledFuture<?> scheduledFutureForCentralUs = executorForCentralUs.schedule(
                    () -> validateAllRegionsAreNotUnavailableAfterExceptionInLocation(
                        globalPartitionEndpointManagerForCircuitBreaker,
                        requestCentralUs,
                        LocationCentralUsEndpointToLocationPair.getKey(),
                        collectionResourceId,
                        partitionKeyRange,
                        applicableReadWriteEndpoints),
                    1,
                    TimeUnit.MILLISECONDS);

                ScheduledFuture<?> scheduledFutureForEastUs2 = executorForEastUs2.schedule(
                    () -> validateAllRegionsAreNotUnavailableAfterExceptionInLocation(
                        globalPartitionEndpointManagerForCircuitBreaker,
                        requestEastUs2,
                        LocationEastUs2EndpointToLocationPair.getKey(),
                        collectionResourceId,
                        partitionKeyRange,
                        applicableReadWriteEndpoints),
                    1,
                    TimeUnit.MILLISECONDS);

                scheduledFutures.add(scheduledFutureForEastUs);
                scheduledFutures.add(scheduledFutureForCentralUs);
                scheduledFutures.add(scheduledFutureForEastUs2);
            }

            while (true) {

                boolean areTasksStillRunning = false;

                for (ScheduledFuture<?> scheduledFuture : scheduledFutures) {
                    if (!scheduledFuture.isDone()) {
                        areTasksStillRunning = true;
                        break;
                    }
                }

                if (!areTasksStillRunning) {
                    break;
                }
            }

            executorForEastUs.shutdown();
            executorForCentralUs.shutdown();
            executorForEastUs2.shutdown();
        } finally {
            System.clearProperty("COSMOS.PARTITION_LEVEL_CIRCUIT_BREAKER_CONFIG");
        }
    }

    /**
     * Validates handling in handleLocationExceptionForPartitionKeyRange when
     * resolvedPartitionKeyRangeForCircuitBreaker is absent (null) vs present under
     * different cancellation flags.
     * <p>
     * Expectations:
     * - If resolvedPartitionKeyRangeForCircuitBreaker == null AND isCancellationException == true
     * => method returns without throwing.
     * - If resolvedPartitionKeyRangeForCircuitBreaker == null AND isCancellationException == false
     * => method MUST throw CosmosException (500 / subStatus 20913).
     * - If resolvedPartitionKeyRangeForCircuitBreaker != null BUT resolvedPartitionKeyRange == null
     * => method returns early (no throw) regardless of cancellation flag.
     */
    @Test(groups = {"unit"}, dataProvider = "nullPartitionKeyRangeHandlingArgs")
    public void validateHandlingOnNullPartitionKeyRange(boolean setResolvedPartitionKeyRangeForCircuitBreaker,
                                                        boolean isCancellationException,
                                                        boolean setResolvedPartitionKeyRange) {

        GlobalPartitionEndpointManagerForPerPartitionCircuitBreaker globalPartitionEndpointManagerForPerPartitionCircuitBreaker =
            new GlobalPartitionEndpointManagerForPerPartitionCircuitBreaker(this.globalEndpointManagerMock);

        // Build a minimal request
        String collectionRid = "dbs/db1/colls/coll1";
        String pkRangeId = "0";
        String min = "AA";
        String max = "BB";

        RxDocumentServiceRequest request = RxDocumentServiceRequest.create(
            mockDiagnosticsClientContext(),
            OperationType.Read,
            ResourceType.Document);

        request.setResourceId(collectionRid);
        request.requestContext.regionalRoutingContextToRoute =
            new RegionalRoutingContext(LocationEastUs2EndpointToLocationPair.getKey());

        if (setResolvedPartitionKeyRange) {
            request.requestContext.resolvedPartitionKeyRange = new PartitionKeyRange(pkRangeId, min, max);
        }

        if (setResolvedPartitionKeyRangeForCircuitBreaker) {
            // Only set circuit-breaker partition if we also set normal routing partition OR we want to test early return branch
            PartitionKeyRange pkr = new PartitionKeyRange(pkRangeId, min, max);
            request.requestContext.resolvedPartitionKeyRangeForCircuitBreaker = pkr;
            if (!setResolvedPartitionKeyRange) {
                // Simulate split/invalid: routing partition is null while circuit breaker holder not null.
                // Code path should early-return and not throw regardless of cancellation flag.
                request.requestContext.resolvedPartitionKeyRange = null;
            }
        }

        boolean expectThrow = !isCancellationException && !setResolvedPartitionKeyRangeForCircuitBreaker;
        boolean threw = false;
        CosmosException captured = null;

        try {
            globalPartitionEndpointManagerForPerPartitionCircuitBreaker.handleLocationExceptionForPartitionKeyRange(
                request,
                new RegionalRoutingContext(LocationEastUs2EndpointToLocationPair.getKey()),
                isCancellationException);
        } catch (CosmosException ce) {
            threw = true;
            captured = ce;
        }

        if (expectThrow) {
            assertThat(threw)
                .as("Expected CosmosException when circuit-breaker PK range is null and cancellation = false")
                .isTrue();
            assertThat(captured.getStatusCode())
                .as("Status code should be 500")
                .isEqualTo(HttpConstants.StatusCodes.INTERNAL_SERVER_ERROR);
            assertThat(captured.getSubStatusCode())
                .as("Substatus should be 20913")
                .isEqualTo(HttpConstants.SubStatusCodes.PPCB_INVALID_STATE);
        } else {
            assertThat(threw)
                .as("Did not expect exception (setResolvedPartitionKeyRangeForCircuitBreaker=" +
                    setResolvedPartitionKeyRangeForCircuitBreaker +
                    ", isCancellationException=" + isCancellationException + ")")
                .isFalse();
        }
    }

    @Test(groups = "unit", dataProvider = "addressCacheStates")
    @SuppressWarnings("unchecked")
    public void scheduledRecoveryHandlesMissingAndStaleAddressCacheEntries(
        boolean populateStaleAddress,
        boolean refreshedProbeFails)
        throws Exception {

        String originalPpcbConfig = System.getProperty("COSMOS.PARTITION_LEVEL_CIRCUIT_BREAKER_CONFIG");

        URI failedRegionEndpoint = createUrl("https://contoso-east-us.documents.azure.com");
        URI healthyRegionEndpoint = createUrl("https://contoso-west-us.documents.azure.com");
        RegionalRoutingContext failedRegion = new RegionalRoutingContext(failedRegionEndpoint);
        List<RegionalRoutingContext> applicableRegions = Arrays.asList(
            failedRegion,
            new RegionalRoutingContext(healthyRegionEndpoint));
        String collectionRid = "collectionRid";
        String partitionKeyRangeId = "0";

        GlobalEndpointManager globalEndpointManager = Mockito.mock(GlobalEndpointManager.class);
        Mockito.when(globalEndpointManager.getApplicableReadRegionalRoutingContexts(Mockito.anyList()))
            .thenReturn((UnmodifiableList<RegionalRoutingContext>) UnmodifiableList.unmodifiableList(applicableRegions));
        Mockito.when(globalEndpointManager.getRegionName(failedRegionEndpoint, OperationType.Read))
            .thenReturn("East US");

        AtomicInteger addressResolutionCount = new AtomicInteger();
        List<Boolean> forceRefreshValues = new CopyOnWriteArrayList<>();
        Address staleAddress = createAddress("rntbd://stale:10250/", partitionKeyRangeId);
        Address refreshedAddress = createAddress("rntbd://refreshed:10250/", partitionKeyRangeId);
        AtomicInteger staleConnectionAttempts = new AtomicInteger();
        AtomicInteger refreshedConnectionAttempts = new AtomicInteger();

        ProactiveOpenConnectionsProcessor openConnectionsProcessor
            = Mockito.mock(ProactiveOpenConnectionsProcessor.class);
        Mockito.when(openConnectionsProcessor.submitOpenConnectionTaskOutsideLoop(
                Mockito.anyString(), Mockito.any(), Mockito.any(), Mockito.anyInt()))
            .thenAnswer(invocation -> {
                Uri uri = invocation.getArgument(2);
                Throwable failure = null;
                if (populateStaleAddress
                    && uri.getURIAsString().equals(staleAddress.getPhyicalUri())
                    && staleConnectionAttempts.incrementAndGet() == 2) {

                    failure = new ConnectTimeoutException("Cached replica address is stale");
                } else if (refreshedProbeFails
                    && uri.getURIAsString().equals(refreshedAddress.getPhyicalUri())) {

                    refreshedConnectionAttempts.incrementAndGet();
                    failure = new ConnectTimeoutException("Refreshed replica is unavailable");
                }

                return completedOpenConnectionTask(collectionRid, failedRegionEndpoint, uri, failure);
            });

        GatewayAddressCache gatewayAddressCache = new GatewayAddressCache(
            mockDiagnosticsClientContext(),
            failedRegionEndpoint,
            Protocol.TCP,
            Mockito.mock(IAuthorizationTokenProvider.class),
            null,
            Mockito.mock(HttpClient.class),
            null,
            globalEndpointManager,
            ConnectionPolicy.getDefaultPolicy(),
            openConnectionsProcessor,
            null,
            null) {
                @Override
                public Mono<List<Address>> getServerAddressesViaGatewayAsync(
                    RxDocumentServiceRequest request,
                    String requestedCollectionRid,
                    List<String> partitionKeyRangeIds,
                    boolean forceRefresh) {

                    forceRefreshValues.add(forceRefresh);
                    addressResolutionCount.incrementAndGet();
                    return Mono.just(Collections.singletonList(
                        populateStaleAddress && !forceRefresh ? staleAddress : refreshedAddress));
                }
            };

        GlobalAddressResolver globalAddressResolver = Mockito.mock(GlobalAddressResolver.class);
        Mockito.when(globalAddressResolver.getGatewayAddressCache(failedRegionEndpoint))
            .thenReturn(gatewayAddressCache);

        GlobalPartitionEndpointManagerForPerPartitionCircuitBreaker ppcbManager = null;
        try {
            System.setProperty("COSMOS.PARTITION_LEVEL_CIRCUIT_BREAKER_CONFIG", PPCB_RECOVERY_CONFIG);
            ppcbManager = new GlobalPartitionEndpointManagerForPerPartitionCircuitBreaker(globalEndpointManager);
            ppcbManager.setGlobalAddressResolver(globalAddressResolver);
            assertThat(ppcbManager.getCircuitBreakerConfig().isPartitionLevelCircuitBreakerEnabled()).isTrue();
            if (populateStaleAddress) {
                StepVerifier.create(gatewayAddressCache.submitOpenConnectionTasks(
                        new PartitionKeyRange(partitionKeyRangeId, "AA", "BB"),
                        collectionRid,
                        false))
                    .expectNextCount(1)
                    .verifyComplete();
            }

            RxDocumentServiceRequest request = constructRxDocumentServiceRequestInstance(
                OperationType.Read,
                ResourceType.Document,
                collectionRid,
                partitionKeyRangeId,
                collectionRid,
                "AA",
                "BB",
                failedRegionEndpoint);
            PartitionKeyRange partitionKeyRange = request.requestContext.resolvedPartitionKeyRange;
            for (int i = 0; i < 10; i++) {
                ppcbManager.handleLocationExceptionForPartitionKeyRange(request, failedRegion, false);
            }
            assertThat(ppcbManager.getUnavailableRegionsForPartitionKeyRange(
                request,
                collectionRid,
                partitionKeyRange)).containsExactly("East US");
            backdateUnavailableSince(ppcbManager, partitionKeyRange, collectionRid, failedRegion);

            VirtualTimeScheduler virtualTimeScheduler = VirtualTimeScheduler.getOrSet();
            Disposable recoverySubscription = invokeRecoveryPublisher(ppcbManager).subscribe();
            try {
                virtualTimeScheduler.advanceTimeBy(Duration.ofSeconds(61));
            } finally {
                recoverySubscription.dispose();
                VirtualTimeScheduler.reset();
            }

            if (refreshedProbeFails) {
                assertThat(ppcbManager.getUnavailableRegionsForPartitionKeyRange(
                    request,
                    collectionRid,
                    partitionKeyRange)).containsExactly("East US");
                assertThat(refreshedConnectionAttempts).hasValue(1);
                String diagnostics = new ObjectMapper().writeValueAsString(
                    request.requestContext.getPerPartitionCircuitBreakerInfoHolder());
                assertThat(diagnostics)
                    .contains("\"outcome\":\"Failed\"")
                    .contains("\"stage\":\"OPEN_CONNECTION_TASK\"")
                    .contains("\"type\":\"io.netty.channel.ConnectTimeoutException\"")
                    .contains("\"latestFailbackMessageByRegion\":{")
                    .contains("\"East US\":\"Refreshed replica is unavailable\"");
            } else {
                assertThat(ppcbManager.getUnavailableRegionsForPartitionKeyRange(
                    request,
                    collectionRid,
                    partitionKeyRange)).isEmpty();
                assertThat(request.requestContext.getPerPartitionCircuitBreakerInfoHolder()
                    .getPerPartitionCircuitBreakerInfoHolder()
                    .get("East US")
                    .getUnavailableSince()).isEqualTo(Instant.MAX);
                assertThat(new ObjectMapper().writeValueAsString(
                    request.requestContext.getPerPartitionCircuitBreakerInfoHolder()))
                    .contains("\"outcome\":\"Succeeded\"")
                    .doesNotContain("\"failure\"", "\"latestFailbackMessageByRegion\"");
            }

            assertThat(new ObjectMapper().writeValueAsString(
                request.requestContext.getPerPartitionCircuitBreakerInfoHolder()))
                .contains("\"lastAttemptedAt\":");

            if (populateStaleAddress) {
                assertThat(forceRefreshValues).containsExactly(false, true);
                assertThat(addressResolutionCount).hasValue(2);
                assertThat(staleConnectionAttempts).hasValue(2);
            } else {
                assertThat(forceRefreshValues).containsExactly(false);
                assertThat(addressResolutionCount).hasValue(1);
            }
        } finally {
            if (ppcbManager != null) {
                ppcbManager.close();
            }
            if (originalPpcbConfig == null) {
                System.clearProperty("COSMOS.PARTITION_LEVEL_CIRCUIT_BREAKER_CONFIG");
            } else {
                System.setProperty("COSMOS.PARTITION_LEVEL_CIRCUIT_BREAKER_CONFIG", originalPpcbConfig);
            }
        }
    }

    private static Address createAddress(String physicalUri, String partitionKeyRangeId) {
        return new Address(
            "{\"isPrimary\":true,"
                + "\"protocol\":\"rntbd\","
                + "\"physcialUri\":\"" + physicalUri + "\","
                + "\"partitionKeyRangeId\":\"" + partitionKeyRangeId + "\"}");
    }

    private static OpenConnectionTask completedOpenConnectionTask(
        String collectionRid,
        URI serviceEndpoint,
        Uri uri,
        Throwable failure) {

        OpenConnectionTask task = new OpenConnectionTask(collectionRid, serviceEndpoint, uri, 1);
        task.complete(new OpenConnectionResponse(uri, failure == null, failure, failure == null ? 1 : 0));
        return task;
    }

    @SuppressWarnings("unchecked")
    private static void backdateUnavailableSince(
        GlobalPartitionEndpointManagerForPerPartitionCircuitBreaker ppcbManager,
        PartitionKeyRange partitionKeyRange,
        String collectionRid,
        RegionalRoutingContext failedRegion) throws Exception {

        Field partitionMapField = GlobalPartitionEndpointManagerForPerPartitionCircuitBreaker.class
            .getDeclaredField("partitionKeyRangeToLocationSpecificUnavailabilityInfo");
        partitionMapField.setAccessible(true);
        Map<PartitionKeyRangeWrapper, Object> partitionMap
            = (Map<PartitionKeyRangeWrapper, Object>) partitionMapField.get(ppcbManager);
        Object partitionInfo = partitionMap.get(new PartitionKeyRangeWrapper(partitionKeyRange, collectionRid));

        Field locationMapField = partitionInfo.getClass()
            .getDeclaredField("locationEndpointToLocationSpecificContextForPartition");
        locationMapField.setAccessible(true);
        Map<RegionalRoutingContext, LocationSpecificHealthContext> locationMap
            = (Map<RegionalRoutingContext, LocationSpecificHealthContext>) locationMapField.get(partitionInfo);

        Field unavailableSinceField = LocationSpecificHealthContext.class.getDeclaredField("unavailableSince");
        unavailableSinceField.setAccessible(true);
        LocationSpecificHealthContext context = locationMap.get(failedRegion);
        // Virtual time advances the recovery scheduler but not the Instant-based unavailability duration.
        Instant backdatedUnavailableSince = Instant.now().minus(Duration.ofMinutes(2));
        unavailableSinceField.set(context, backdatedUnavailableSince);
        assertThat(context.getUnavailableSince()).isEqualTo(backdatedUnavailableSince);
    }

    private static Flux<?> invokeRecoveryPublisher(
        GlobalPartitionEndpointManagerForPerPartitionCircuitBreaker ppcbManager) {

        try {
            Method updateStaleLocationInfo = GlobalPartitionEndpointManagerForPerPartitionCircuitBreaker.class
                .getDeclaredMethod("updateStaleLocationInfo");
            updateStaleLocationInfo.setAccessible(true);
            return (Flux<?>) updateStaleLocationInfo.invoke(ppcbManager);
        } catch (ReflectiveOperationException exception) {
            return Flux.error(exception);
        }
    }

    private static void validateAllRegionsAreNotUnavailableAfterExceptionInLocation(
        GlobalPartitionEndpointManagerForPerPartitionCircuitBreaker globalPartitionEndpointManagerForCircuitBreaker,
        RxDocumentServiceRequest request,
        URI locationWithFailure,
        String collectionResourceId,
        PartitionKeyRange partitionKeyRange,
        List<RegionalRoutingContext> applicableReadWriteLocations) {

        logger.warn("Handling exception for {}", locationWithFailure.getPath());
        globalPartitionEndpointManagerForCircuitBreaker.handleLocationExceptionForPartitionKeyRange(request, new RegionalRoutingContext(locationWithFailure), false);

        List<String> unavailableRegions
            = globalPartitionEndpointManagerForCircuitBreaker.getUnavailableRegionsForPartitionKeyRange(request, collectionResourceId, partitionKeyRange);

        logger.info("Assert that all regions are not Unavailable!");
        assertThat(unavailableRegions.size()).isLessThan(applicableReadWriteLocations.size());
    }

    private RxDocumentServiceRequest constructRxDocumentServiceRequestInstance(
        OperationType operationType,
        ResourceType resourceType,
        String collectionResourceId,
        String partitionKeyRangeId,
        String collectionLink,
        String minInclusive,
        String maxExclusive,
        URI locationEndpointToRoute) {

        RxDocumentServiceRequest request = RxDocumentServiceRequest.create(
            mockDiagnosticsClientContext(),
            operationType,
            resourceType);

        request.setResourceId(collectionResourceId);

        request.requestContext.resolvedPartitionKeyRange = new PartitionKeyRange(partitionKeyRangeId, minInclusive, maxExclusive);
        request.requestContext.resolvedPartitionKeyRangeForCircuitBreaker = request.requestContext.resolvedPartitionKeyRange;

        request.requestContext.regionalRoutingContextToRoute = new RegionalRoutingContext(locationEndpointToRoute);

        request.requestContext.setExcludeRegions(Collections.emptyList());
        request.requestContext.setCrossRegionAvailabilityContext(
            new CrossRegionAvailabilityContextForRxDocumentServiceRequest(
                null,
                new PointOperationContextForCircuitBreaker(
                    new AtomicBoolean(false),
                    false,
                    collectionLink,
                    new SerializationDiagnosticsContext()),
                new AvailabilityStrategyContext(false, false),
                new AtomicBoolean(false),
                new PerPartitionCircuitBreakerInfoHolder(),
                new PerPartitionAutomaticFailoverInfoHolder()));

        return request;
    }

    @Test(groups = "unit")
    @SuppressWarnings("unchecked")
    public void failedOverPartitionCountTracksTransitionsWithoutDoubleCountingRegions() throws Exception {
        RegionalRoutingContext east = new RegionalRoutingContext(LocationEastUsEndpointToLocationPair.getKey());
        RegionalRoutingContext central = new RegionalRoutingContext(LocationCentralUsEndpointToLocationPair.getKey());
        RegionalRoutingContext healthy = new RegionalRoutingContext(LocationEastUs2EndpointToLocationPair.getKey());
        GlobalEndpointManager endpoints = Mockito.mock(GlobalEndpointManager.class);
        Mockito.when(endpoints.getApplicableReadRegionalRoutingContexts(Mockito.anyList()))
            .thenReturn((UnmodifiableList<RegionalRoutingContext>) UnmodifiableList.unmodifiableList(Arrays.asList(east, central, healthy)));
        Mockito.when(endpoints.getRegionName(east.getGatewayRegionalEndpoint(), OperationType.Read)).thenReturn("East US");
        Mockito.when(endpoints.getRegionName(central.getGatewayRegionalEndpoint(), OperationType.Read)).thenReturn("Central US");
        Mockito.when(endpoints.getRegionName(healthy.getGatewayRegionalEndpoint(), OperationType.Read)).thenReturn("East US 2");
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        RxCollectionCache collectionCache = Mockito.mock(RxCollectionCache.class);
        DocumentCollection cachedCollection = new DocumentCollection();
        cachedCollection.setResourceId("rid");
        cachedCollection.setAltLink("dbs/db/colls/orders");
        Mockito.when(collectionCache.getCachedCollectionAtNameOfRid("rid")).thenReturn(cachedCollection);
        CosmosClientTelemetryConfig telemetryConfig = new CosmosClientTelemetryConfig()
            .metricsOptions(new CosmosMicrometerMetricsOptions().meterRegistry(registry).setEnabled(true));
        try (GlobalPartitionEndpointManagerForPerPartitionCircuitBreaker manager =
                 new GlobalPartitionEndpointManagerForPerPartitionCircuitBreaker(endpoints)) {
            manager.resetCircuitBreakerConfig(PartitionLevelCircuitBreakerConfig.fromExplicitArgs(true));
            manager.setMetrics(new PerPartitionCircuitBreakerMetrics(
                registry, Tag.of("ClientCorrelationId", "a"), "account", collectionCache, telemetryConfig));
            int threshold = manager.getCircuitBreakerConfig().getConsecutiveExceptionCountToleratedForReads();
            RxDocumentServiceRequest range0 = constructRxDocumentServiceRequestInstance(OperationType.Read,
                ResourceType.Document, "rid", "0", "dbs/db/colls/orders", "AA", "BB", east.getGatewayRegionalEndpoint());
            RxDocumentServiceRequest range1 = constructRxDocumentServiceRequestInstance(OperationType.Read,
                ResourceType.Document, "rid", "1", "dbs/db/colls/orders", "BB", "CC", east.getGatewayRegionalEndpoint());

            // Below threshold: no gauge registered.
            for (int i = 0; i < threshold - 1; i++) {
                manager.handleLocationExceptionForPartitionKeyRange(range0, east, false);
            }
            String name = CosmosMetricName.PPCB_FAILED_OVER_PARTITIONS.toString();
            assertThat(registry.find(name).gauges()).isEmpty();

            // First region trips -> 1; second region on same range -> still 1; second range trips -> 2.
            manager.handleLocationExceptionForPartitionKeyRange(range0, east, false);
            Gauge gauge = registry.get(name).gauge();
            assertThat(gauge.value()).isEqualTo(1);
            for (int i = 0; i < threshold; i++) {
                manager.handleLocationExceptionForPartitionKeyRange(range0, central, false);
            }
            assertThat(gauge.value()).isEqualTo(1);
            for (int i = 0; i < threshold; i++) {
                manager.handleLocationExceptionForPartitionKeyRange(range1, east, false);
            }
            assertThat(gauge.value()).isEqualTo(2);
            assertThat(registry.getMeters()).hasSize(1);

            // Recover one region of range0 -> still 2; recover last unavailable region of range0 -> 1.
            backdateUnavailableSince(manager, range0.requestContext.resolvedPartitionKeyRange, "rid", east);
            backdateUnavailableSince(manager, range0.requestContext.resolvedPartitionKeyRange, "rid", central);
            range0.requestContext.regionalRoutingContextToRoute = east;
            manager.handleLocationSuccessForPartitionKeyRange(range0);
            assertThat(gauge.value()).isEqualTo(2);
            range0.requestContext.regionalRoutingContextToRoute = central;
            manager.handleLocationSuccessForPartitionKeyRange(range0);
            assertThat(gauge.value()).isEqualTo(1);

            // Background recovery sweep: partial recovery (2 -> 1 unavailable regions) keeps gauge at 1;
            // recovering the last unavailable region drops gauge to 0 while keeping it registered.
            for (int i = 0; i < threshold; i++) {
                manager.handleLocationExceptionForPartitionKeyRange(range1, central, false);
            }
            assertThat(gauge.value()).isEqualTo(1);
            backdateUnavailableSince(manager, range1.requestContext.resolvedPartitionKeyRange, "rid", east);
            VirtualTimeScheduler virtualTimeScheduler = VirtualTimeScheduler.getOrSet();
            Disposable recoverySubscription = invokeRecoveryPublisher(manager).subscribe();
            try {
                virtualTimeScheduler.advanceTimeBy(Duration.ofSeconds(61));
                assertThat(gauge.value()).isEqualTo(1);
                backdateUnavailableSince(manager, range1.requestContext.resolvedPartitionKeyRange, "rid", central);
                virtualTimeScheduler.advanceTimeBy(Duration.ofSeconds(61));
            } finally {
                recoverySubscription.dispose();
                VirtualTimeScheduler.reset();
            }
            assertThat(gauge.value()).isZero();
            assertThat(registry.get(name).gauge()).isSameAs(gauge);

            // Re-trip directly from HealthyTentative -> Unavailable on the same map entry -> 1.
            for (int i = 0; i < threshold; i++) {
                manager.handleLocationExceptionForPartitionKeyRange(range1, east, false);
            }
            assertThat(gauge.value()).isEqualTo(1);

            // All regions fail on range1 -> tracking entry removed and count decremented back to 0.
            for (int i = 0; i < threshold; i++) {
                manager.handleLocationExceptionForPartitionKeyRange(range1, central, false);
                manager.handleLocationExceptionForPartitionKeyRange(range1, healthy, false);
            }
            assertThat(gauge.value()).isZero();

            // Manager-level resetCircuitBreakerConfig(true) zeroes gauges; reset(false) removes them.
            for (int i = 0; i < threshold; i++) {
                manager.handleLocationExceptionForPartitionKeyRange(range1, east, false);
            }
            assertThat(gauge.value()).isEqualTo(1);
            manager.resetCircuitBreakerConfig(PartitionLevelCircuitBreakerConfig.fromExplicitArgs(true));
            assertThat(gauge.value()).isZero();
            assertThat(registry.get(name).gauge()).isSameAs(gauge);

            for (int i = 0; i < threshold; i++) {
                manager.handleLocationExceptionForPartitionKeyRange(range1, east, false);
            }
            assertThat(gauge.value()).isEqualTo(1);
            manager.resetCircuitBreakerConfig(PartitionLevelCircuitBreakerConfig.fromExplicitArgs(false));
            assertThat(registry.find(name).gauges()).isEmpty();
        } finally {
            registry.close();
        }
    }

    @Test(groups = "unit")
    @SuppressWarnings("unchecked")
    public void concurrentFailbackSuccessAndRegionFailureKeepGaugeConsistent() throws Exception {
        RegionalRoutingContext east = new RegionalRoutingContext(LocationEastUsEndpointToLocationPair.getKey());
        RegionalRoutingContext central = new RegionalRoutingContext(LocationCentralUsEndpointToLocationPair.getKey());
        RegionalRoutingContext healthy = new RegionalRoutingContext(LocationEastUs2EndpointToLocationPair.getKey());
        GlobalEndpointManager endpoints = Mockito.mock(GlobalEndpointManager.class);
        Mockito.when(endpoints.getApplicableReadRegionalRoutingContexts(Mockito.anyList()))
            .thenReturn((UnmodifiableList<RegionalRoutingContext>) UnmodifiableList.unmodifiableList(
                Arrays.asList(east, central, healthy)));
        Mockito.when(endpoints.getRegionName(east.getGatewayRegionalEndpoint(), OperationType.Read)).thenReturn("East US");
        Mockito.when(endpoints.getRegionName(central.getGatewayRegionalEndpoint(), OperationType.Read)).thenReturn("Central US");
        Mockito.when(endpoints.getRegionName(healthy.getGatewayRegionalEndpoint(), OperationType.Read)).thenReturn("East US 2");

        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        RxCollectionCache collectionCache = Mockito.mock(RxCollectionCache.class);
        DocumentCollection cachedCollection = new DocumentCollection();
        cachedCollection.setResourceId("rid");
        cachedCollection.setAltLink("dbs/db/colls/orders");
        Mockito.when(collectionCache.getCachedCollectionAtNameOfRid("rid")).thenReturn(cachedCollection);
        CosmosClientTelemetryConfig telemetryConfig = new CosmosClientTelemetryConfig()
            .metricsOptions(new CosmosMicrometerMetricsOptions().meterRegistry(registry).setEnabled(true));

        Field partitionMapField = GlobalPartitionEndpointManagerForPerPartitionCircuitBreaker.class
            .getDeclaredField("partitionKeyRangeToLocationSpecificUnavailabilityInfo");
        partitionMapField.setAccessible(true);
        Class<?> partitionInfoClass = getClassBySimpleName(
            GlobalPartitionEndpointManagerForPerPartitionCircuitBreaker.class.getDeclaredClasses(),
            "PartitionLevelLocationUnavailabilityInfo");
        assertThat(partitionInfoClass).isNotNull();
        Method recordFailbackSuccessMethod = partitionInfoClass.getDeclaredMethod(
            "recordFailbackSuccess", PartitionKeyRangeWrapper.class, RegionalRoutingContext.class, Instant.class);
        recordFailbackSuccessMethod.setAccessible(true);
        Method hasUnavailableLocationMethod = partitionInfoClass.getDeclaredMethod("hasUnavailableLocation");
        hasUnavailableLocationMethod.setAccessible(true);

        ExecutorService executor = Executors.newFixedThreadPool(2);
        try (GlobalPartitionEndpointManagerForPerPartitionCircuitBreaker manager =
                 new GlobalPartitionEndpointManagerForPerPartitionCircuitBreaker(endpoints)) {
            manager.resetCircuitBreakerConfig(PartitionLevelCircuitBreakerConfig.fromExplicitArgs(true));
            manager.setMetrics(new PerPartitionCircuitBreakerMetrics(
                registry, Tag.of("ClientCorrelationId", "a"), "account", collectionCache, telemetryConfig));

            int threshold = manager.getCircuitBreakerConfig().getConsecutiveExceptionCountToleratedForReads();
            RxDocumentServiceRequest range0 = constructRxDocumentServiceRequestInstance(
                OperationType.Read, ResourceType.Document, "rid", "0", "dbs/db/colls/orders",
                "AA", "BB", east.getGatewayRegionalEndpoint());
            PartitionKeyRange pkRange = range0.requestContext.resolvedPartitionKeyRange;
            PartitionKeyRangeWrapper wrapper = new PartitionKeyRangeWrapper(pkRange, "rid");
            String metricName = CosmosMetricName.PPCB_FAILED_OVER_PARTITIONS.toString();

            for (int iteration = 0; iteration < 1_000; iteration++) {
                manager.resetCircuitBreakerConfig(PartitionLevelCircuitBreakerConfig.fromExplicitArgs(true));
                for (int i = 0; i < threshold; i++) {
                    manager.handleLocationExceptionForPartitionKeyRange(range0, east, false);
                }
                Gauge gauge = registry.get(metricName).gauge();
                assertThat(gauge.value()).isEqualTo(1);

                for (int i = 0; i < threshold - 1; i++) {
                    manager.handleLocationExceptionForPartitionKeyRange(range0, central, false);
                }
                assertThat(manager.getUnavailableRegionsForPartitionKeyRange(range0, "rid", pkRange))
                    .containsExactly("East US");
                backdateUnavailableSince(manager, pkRange, "rid", east);

                Map<PartitionKeyRangeWrapper, Object> partitionMap =
                    (Map<PartitionKeyRangeWrapper, Object>) partitionMapField.get(manager);
                Object partitionInfo = partitionMap.get(wrapper);
                assertThat(partitionInfo).isNotNull();

                CyclicBarrier barrier = new CyclicBarrier(2);
                Future<?> failbackFuture = executor.submit(() -> {
                    barrier.await(5, TimeUnit.SECONDS);
                    recordFailbackSuccessMethod.invoke(partitionInfo, wrapper, east, Instant.now());
                    return null;
                });
                Future<?> failureFuture = executor.submit(() -> {
                    barrier.await(5, TimeUnit.SECONDS);
                    manager.handleLocationExceptionForPartitionKeyRange(range0, central, false);
                    return null;
                });

                failbackFuture.get(5, TimeUnit.SECONDS);
                failureFuture.get(5, TimeUnit.SECONDS);

                boolean hasUnavailable = (boolean) hasUnavailableLocationMethod.invoke(partitionInfo);
                assertThat(hasUnavailable).isTrue();
                assertThat(gauge.value())
                    .as("Iteration %d post-race gauge mismatch (hasUnavailableLocation=%s)", iteration, hasUnavailable)
                    .isEqualTo(hasUnavailable ? 1.0 : 0.0);

                backdateUnavailableSince(manager, pkRange, "rid", central);
                recordFailbackSuccessMethod.invoke(partitionInfo, wrapper, central, Instant.now());
                boolean hasUnavailableAfterRecovery = (boolean) hasUnavailableLocationMethod.invoke(partitionInfo);
                assertThat(hasUnavailableAfterRecovery).isFalse();
                assertThat(gauge.value())
                    .as("Iteration %d post-recovery gauge mismatch", iteration)
                    .isZero();
            }
        } finally {
            executor.shutdownNow();
            registry.close();
        }
    }

    @Test(groups = "unit")
    @SuppressWarnings("unchecked")
    public void cacheMissBeforeFillKeepsAccurateManagerOwnedCount() throws Exception {
        RegionalRoutingContext east = new RegionalRoutingContext(LocationEastUsEndpointToLocationPair.getKey());
        RegionalRoutingContext healthy = new RegionalRoutingContext(LocationEastUs2EndpointToLocationPair.getKey());
        GlobalEndpointManager endpoints = Mockito.mock(GlobalEndpointManager.class);
        Mockito.when(endpoints.getApplicableReadRegionalRoutingContexts(Mockito.anyList()))
            .thenReturn((UnmodifiableList<RegionalRoutingContext>) UnmodifiableList.unmodifiableList(
                Arrays.asList(east, healthy)));
        Mockito.when(endpoints.getRegionName(east.getGatewayRegionalEndpoint(), OperationType.Read)).thenReturn("East US");
        Mockito.when(endpoints.getRegionName(healthy.getGatewayRegionalEndpoint(), OperationType.Read)).thenReturn("East US 2");

        DocumentCollection cachedCollection = new DocumentCollection();
        cachedCollection.setResourceId("rid");
        cachedCollection.setAltLink("dbs/db/colls/orders");
        AtomicReference<DocumentCollection> cacheEntry = new AtomicReference<>(null);
        RxCollectionCache collectionCache = Mockito.mock(RxCollectionCache.class);
        Mockito.when(collectionCache.getCachedCollectionAtNameOfRid("rid")).thenAnswer(ignored -> cacheEntry.get());

        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        CosmosClientTelemetryConfig telemetryConfig = new CosmosClientTelemetryConfig()
            .metricsOptions(new CosmosMicrometerMetricsOptions().meterRegistry(registry).setEnabled(true));
        String metricName = CosmosMetricName.PPCB_FAILED_OVER_PARTITIONS.toString();

        try (GlobalPartitionEndpointManagerForPerPartitionCircuitBreaker manager =
                 new GlobalPartitionEndpointManagerForPerPartitionCircuitBreaker(endpoints)) {
            manager.resetCircuitBreakerConfig(PartitionLevelCircuitBreakerConfig.fromExplicitArgs(true));
            manager.setMetrics(new PerPartitionCircuitBreakerMetrics(
                registry, Tag.of("ClientCorrelationId", "a"), "account", collectionCache, telemetryConfig));
            int threshold = manager.getCircuitBreakerConfig().getConsecutiveExceptionCountToleratedForReads();

            RxDocumentServiceRequest range0 = constructRxDocumentServiceRequestInstance(
                OperationType.Read, ResourceType.Document, "rid", "0", "dbs/db/colls/orders",
                "AA", "BB", east.getGatewayRegionalEndpoint());
            RxDocumentServiceRequest range1 = constructRxDocumentServiceRequestInstance(
                OperationType.Read, ResourceType.Document, "rid", "1", "dbs/db/colls/orders",
                "BB", "CC", east.getGatewayRegionalEndpoint());

            // Cache miss when range0 fails over -> manager tracks count=1, no gauge registered yet.
            for (int i = 0; i < threshold; i++) {
                manager.handleLocationExceptionForPartitionKeyRange(range0, east, false);
            }
            assertThat(registry.find(metricName).gauges()).isEmpty();

            // Cache fills and range1 fails over -> gauge binds to manager's live counter and reads 2.
            cacheEntry.set(cachedCollection);
            for (int i = 0; i < threshold; i++) {
                manager.handleLocationExceptionForPartitionKeyRange(range1, east, false);
            }
            Gauge gauge = registry.get(metricName).gauge();
            assertThat(gauge.value()).isEqualTo(2);

            // Recover range0 -> 1; recover range1 -> 0; next failover on range0 -> 1.
            backdateUnavailableSince(manager, range0.requestContext.resolvedPartitionKeyRange, "rid", east);
            manager.handleLocationSuccessForPartitionKeyRange(range0);
            assertThat(gauge.value()).isEqualTo(1);

            backdateUnavailableSince(manager, range1.requestContext.resolvedPartitionKeyRange, "rid", east);
            manager.handleLocationSuccessForPartitionKeyRange(range1);
            assertThat(gauge.value()).isZero();

            for (int i = 0; i < threshold; i++) {
                manager.handleLocationExceptionForPartitionKeyRange(range0, east, false);
            }
            assertThat(gauge.value()).isEqualTo(1);
        } finally {
            registry.close();
        }
    }

    private static URI createUrl(String url) {
        try {
            return new URI(url);
        } catch (Exception e) {
            throw new IllegalArgumentException(e);
        }
    }
}
