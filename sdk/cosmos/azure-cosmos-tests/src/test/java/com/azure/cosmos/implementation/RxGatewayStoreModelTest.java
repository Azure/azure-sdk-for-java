// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.cosmos.implementation;

import com.azure.cosmos.ConsistencyLevel;
import com.azure.cosmos.CosmosException;
import com.azure.cosmos.ReadConsistencyStrategy;
import com.azure.cosmos.implementation.caches.RxClientCollectionCache;
import com.azure.cosmos.implementation.caches.RxPartitionKeyRangeCache;
import com.azure.cosmos.implementation.directconnectivity.GatewayServiceConfigurationReader;
import com.azure.cosmos.implementation.directconnectivity.ReflectionUtils;
import com.azure.cosmos.implementation.http.HttpClient;
import com.azure.cosmos.implementation.http.HttpHeaders;
import com.azure.cosmos.implementation.http.HttpRequest;
import com.azure.cosmos.implementation.http.HttpResponse;
import com.azure.cosmos.implementation.routing.CollectionRoutingMap;
import com.azure.cosmos.implementation.routing.PartitionKeyInternal;
import com.azure.cosmos.implementation.routing.PartitionKeyRangeIdentity;
import com.azure.cosmos.implementation.routing.Range;
import com.azure.cosmos.implementation.routing.RegionalRoutingContext;
import com.azure.cosmos.models.CosmosClientTelemetryConfig;
import com.azure.cosmos.models.CosmosMetricTagName;
import com.azure.cosmos.models.CosmosMicrometerMetricsOptions;
import com.azure.cosmos.models.PartitionKeyDefinition;
import com.azure.cosmos.models.PartitionKind;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.PooledByteBufAllocator;
import io.netty.buffer.Unpooled;
import io.netty.channel.ConnectTimeoutException;
import io.netty.handler.codec.http.HttpResponseStatus;
import io.netty.handler.timeout.ReadTimeoutException;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import reactor.core.publisher.Mono;
import reactor.core.publisher.Sinks;
import reactor.test.StepVerifier;

import java.lang.reflect.Method;
import java.net.SocketException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static com.azure.cosmos.implementation.TestUtils.mockDiagnosticsClientContext;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.fail;
import static org.mockito.ArgumentMatchers.any;

public class RxGatewayStoreModelTest {
    private final static int TIMEOUT = 10000;

    @Test(groups = "unit")
    public void latestUserAgentIsAppliedToGatewayRequest() throws Exception {
        DiagnosticsClientContext clientContext = mockDiagnosticsClientContext();
        UserAgentContainer userAgentContainer = new UserAgentContainer();
        userAgentContainer.setSuffix("test-application");
        RxGatewayStoreModel storeModel = new RxGatewayStoreModel(
            clientContext,
            Mockito.mock(ISessionContainer.class),
            ConsistencyLevel.SESSION,
            QueryCompatibilityMode.Default,
            userAgentContainer,
            Mockito.mock(GlobalEndpointManager.class),
            Mockito.mock(HttpClient.class),
            ApiType.SQL,
            null);

        userAgentContainer.setFeatureEnabledFlagsAsSuffix(
            Collections.singleton(UserAgentFeatureFlags.ThinClient));
        userAgentContainer.addFeatureEnabledFlag(UserAgentFeatureFlags.EncryptionMixedArrayOptOut);

        RxDocumentServiceRequest request = RxDocumentServiceRequest.create(
            clientContext,
            OperationType.Read,
            ResourceType.Document,
            "/dbs/db/colls/col/docs/doc",
            null,
            (Object) null);

        HttpRequest httpRequest = storeModel.wrapInHttpRequest(request, new URI("https://localhost"));

        assertThat(httpRequest.headers().value(HttpConstants.HttpHeaders.USER_AGENT))
            .isEqualTo(userAgentContainer.getUserAgent())
            .endsWith("test-application|F84");
    }

    @Test(groups = "unit")
    public void requestUserAgentOverrideIsPreservedCaseInsensitively() throws Exception {
        DiagnosticsClientContext clientContext = mockDiagnosticsClientContext();
        UserAgentContainer userAgentContainer = new UserAgentContainer();
        RxGatewayStoreModel storeModel = new RxGatewayStoreModel(
            clientContext,
            Mockito.mock(ISessionContainer.class),
            ConsistencyLevel.SESSION,
            QueryCompatibilityMode.Default,
            userAgentContainer,
            Mockito.mock(GlobalEndpointManager.class),
            Mockito.mock(HttpClient.class),
            ApiType.SQL,
            null);

        String requestUserAgent = userAgentContainer.getUserAgent();
        userAgentContainer.setFeatureEnabledFlagsAsSuffix(
            Collections.singleton(UserAgentFeatureFlags.PerPartitionCircuitBreaker));

        RxDocumentServiceRequest request = RxDocumentServiceRequest.create(
            clientContext,
            OperationType.Read,
            ResourceType.DatabaseAccount,
            "",
            Collections.singletonMap("user-agent", requestUserAgent),
            (Object) null);

        HttpRequest httpRequest = storeModel.wrapInHttpRequest(request, new URI("https://localhost"));

        assertThat(httpRequest.headers().value(HttpConstants.HttpHeaders.USER_AGENT))
            .isEqualTo(requestUserAgent);
    }

    @DataProvider(name = "sessionTokenConfigProvider")
    public Object[][] sessionTokenConfigProvider() {
        return new Object[][]{
            // defaultConsistencyLevel, requestConsistencyLevel,requestOperationType, requestResourceType, sessionTokenFromUser, finalSessionTokenType

            // Skip applying session token for master operation
            {ConsistencyLevel.SESSION, null, OperationType.Read, ResourceType.Offer, true, SessionTokenType.NONE},
            {ConsistencyLevel.SESSION, null, OperationType.Read, ResourceType.Database, true, SessionTokenType.NONE},
            {ConsistencyLevel.SESSION, null, OperationType.Read, ResourceType.User, true, SessionTokenType.NONE},
            {ConsistencyLevel.SESSION, null, OperationType.Read, ResourceType.UserDefinedType, true, SessionTokenType.NONE},
            {ConsistencyLevel.SESSION, null, OperationType.Read, ResourceType.Permission, true, SessionTokenType.NONE},
            {ConsistencyLevel.SESSION, null, OperationType.Read, ResourceType.Topology, true, SessionTokenType.NONE},
            {ConsistencyLevel.SESSION, null, OperationType.Read, ResourceType.DatabaseAccount, true, SessionTokenType.NONE},
            {ConsistencyLevel.SESSION, null, OperationType.ReadFeed, ResourceType.PartitionKeyRange, false, SessionTokenType.NONE},
            {ConsistencyLevel.SESSION, null, OperationType.Read, ResourceType.DocumentCollection, false, SessionTokenType.NONE},
            {ConsistencyLevel.SESSION, null, OperationType.Read, ResourceType.Trigger, false, SessionTokenType.NONE},
            {ConsistencyLevel.SESSION, null, OperationType.Read, ResourceType.UserDefinedFunction, false, SessionTokenType.NONE},
            {ConsistencyLevel.SESSION, null, OperationType.Create, ResourceType.StoredProcedure, false, SessionTokenType.NONE},
            {ConsistencyLevel.SESSION, null, OperationType.QueryPlan, ResourceType.Document, false, SessionTokenType.NONE},

            // skip applying the session token when Eventual Consistency is explicitly requested
            // on request-level for data plane operations.
            {ConsistencyLevel.SESSION, ConsistencyLevel.EVENTUAL, OperationType.Read, ResourceType.Document, false, SessionTokenType.NONE},
            {ConsistencyLevel.SESSION, ConsistencyLevel.EVENTUAL, OperationType.Query, ResourceType.Document, true, SessionTokenType.NONE},

            // skip applying the session token if default and request consistency level is not session
            {ConsistencyLevel.EVENTUAL, null, OperationType.Read, ResourceType.Document, false, SessionTokenType.NONE},
            {ConsistencyLevel.BOUNDED_STALENESS, null, OperationType.Create, ResourceType.Document, true, SessionTokenType.NONE},
            {ConsistencyLevel.STRONG, null, OperationType.Query, ResourceType.Document, false, SessionTokenType.NONE},
            {ConsistencyLevel.CONSISTENT_PREFIX, null, OperationType.Delete, ResourceType.Document, true, SessionTokenType.NONE},

            // Apply session token for other scenarios
            {ConsistencyLevel.SESSION, null, OperationType.Read, ResourceType.Document, true, SessionTokenType.USER},
            {ConsistencyLevel.BOUNDED_STALENESS, ConsistencyLevel.SESSION, OperationType.Create, ResourceType.Document, true, SessionTokenType.USER},
            {ConsistencyLevel.SESSION, ConsistencyLevel.SESSION, OperationType.Query, ResourceType.Document, false, SessionTokenType.SDK},
            {ConsistencyLevel.STRONG, ConsistencyLevel.SESSION, OperationType.ExecuteJavaScript, ResourceType.StoredProcedure, false, SessionTokenType.SDK}
        };
    }

    @DataProvider(name = "gatewayResponseStatuses")
    public Object[][] gatewayResponseStatuses() {
        return new Object[][] {{200, true}, {503, true}, {200, false}, {503, false}};
    }

    @Test(groups = "unit", dataProvider = "gatewayResponseStatuses")
    public void gatewayDiagnosticsCaptureAttemptRequestUri(int statusCode, boolean endpointTagEnabled) throws Exception {
        DiagnosticsClientContext clientContext = mockDiagnosticsClientContext();
        HttpResponse httpResponse = new HttpResponse() {
            @Override public int statusCode() { return statusCode; }
            @Override public String headerValue(String name) { return null; }
            @Override public HttpHeaders headers() { return new HttpHeaders(); }
            @Override public Mono<ByteBuf> body() { return Mono.just(Unpooled.EMPTY_BUFFER); }
            @Override public Mono<String> bodyAsString() { return Mono.just(""); }
            @Override public void close() {}
        };
        AtomicReference<HttpRequest> sentRequest = new AtomicReference<>();
        HttpClient httpClient = Mockito.mock(HttpClient.class);
        Mockito.doAnswer(invocation -> {
            HttpRequest request = invocation.getArgument(0);
            sentRequest.set(request);
            httpResponse.withRequest(request);
            return Mono.just(httpResponse);
        }).when(httpClient).send(any(HttpRequest.class), any(Duration.class));

        GatewayServiceConfigurationReader configurationReader = Mockito.mock(GatewayServiceConfigurationReader.class);
        Mockito.doReturn(ConsistencyLevel.SESSION).when(configurationReader).getDefaultConsistencyLevel();
        CosmosClientTelemetryConfig telemetryConfig = new CosmosClientTelemetryConfig().metricsOptions(
            new CosmosMicrometerMetricsOptions()
                .configureDefaultTagNames(
                    endpointTagEnabled ? CosmosMetricTagName.SERVICE_ENDPOINT : CosmosMetricTagName.DEFAULT)
                .setEnabled(true));
        RxGatewayStoreModel storeModel = new RxGatewayStoreModel(
            clientContext, Mockito.mock(ISessionContainer.class), ConsistencyLevel.SESSION,
            QueryCompatibilityMode.Default, new UserAgentContainer(), Mockito.mock(GlobalEndpointManager.class),
            httpClient, null, null, telemetryConfig);
        storeModel.setGatewayServiceConfigurationReader(configurationReader);

        RxDocumentServiceRequest request = RxDocumentServiceRequest.createFromName(
            clientContext, OperationType.Read, "/dbs/db/colls/col/docs/docId", ResourceType.Document);
        request.setResponseTimeout(Duration.ofMillis(TIMEOUT));
        request.requestContext.cosmosDiagnostics = clientContext.createDiagnostics();
        URI requestUri = URI.create("https://account.documents.azure.com:10250/dbs/db/colls/col/docs/docId");
        AtomicReference<CosmosException> exception = new AtomicReference<>();
        Mono<RxDocumentServiceResponse> result = storeModel.performRequestInternal(request, requestUri);
        if (statusCode == 200) {
            StepVerifier.create(result).expectNextCount(1).verifyComplete();
        } else {
            StepVerifier.create(result)
                .expectErrorSatisfies(error -> {
                    assertThat(error).isInstanceOf(CosmosException.class);
                    exception.set((CosmosException) error);
                    assertThat(exception.get().getStatusCode()).isEqualTo(statusCode);
                })
                .verify(Duration.ofMillis(TIMEOUT));
        }

        ClientSideRequestStatistics statistics = ImplementationBridgeHelpers.CosmosDiagnosticsHelper
            .getCosmosDiagnosticsAccessor()
            .getClientSideRequestStatistics(request.requestContext.cosmosDiagnostics)
            .iterator().next();
        assertThat(statistics.getGatewayStatisticsList()).hasSize(1);
        ClientSideRequestStatistics.GatewayStatistics gatewayStatistics = statistics.getGatewayStatisticsList().get(0);
        assertThat(gatewayStatistics.getRequestUri()).isEqualTo(sentRequest.get().uri());
        assertThat(gatewayStatistics.getEndpoint()).isEqualTo(sentRequest.get().uri().toString());
        if (endpointTagEnabled) {
            assertThat(gatewayStatistics.getServiceEndpointMetricTag())
                .isSameAs(storeModel.getServiceEndpointMetricTag(sentRequest.get().uri()));
            assertThat(gatewayStatistics.getServiceEndpointMetricTag().getValue())
                .isEqualTo("account.documents.azure.com_10250");
        } else {
            assertThat(gatewayStatistics.getServiceEndpointMetricTag()).isNull();
        }
        if (statusCode == 200) {
            assertThat(gatewayStatistics.getRequestUri()).isSameAs(sentRequest.get().uri());
        } else {
            assertThat(gatewayStatistics.getRequestUri()).isSameAs(ImplementationBridgeHelpers.CosmosExceptionHelper
                .getCosmosExceptionAccessor().getRequestUri(exception.get()).getURI());
        }
    }

    @Test(groups = "unit")
    public void readTimeout() throws Exception {
        DiagnosticsClientContext clientContext = mockDiagnosticsClientContext();
        ISessionContainer sessionContainer = Mockito.mock(ISessionContainer.class);
        QueryCompatibilityMode queryCompatibilityMode = QueryCompatibilityMode.Default;
        UserAgentContainer userAgentContainer = new UserAgentContainer();
        GlobalEndpointManager globalEndpointManager = Mockito.mock(GlobalEndpointManager.class);

        RegionalRoutingContext regionalRoutingContext = new RegionalRoutingContext(new URI("https://localhost"));

        Mockito.doReturn(regionalRoutingContext)
                .when(globalEndpointManager).resolveServiceEndpoint(any());
        HttpClient httpClient = Mockito.mock(HttpClient.class);
        Mockito.doReturn(Mono.error(ReadTimeoutException.INSTANCE))
                .when(httpClient).send(any(HttpRequest.class), any(Duration.class));

        GatewayServiceConfigurationReader gatewayServiceConfigurationReader = Mockito.mock(GatewayServiceConfigurationReader.class);
        Mockito.doReturn(ConsistencyLevel.SESSION)
            .when(gatewayServiceConfigurationReader).getDefaultConsistencyLevel();
        RxGatewayStoreModel storeModel = new RxGatewayStoreModel(clientContext,
                sessionContainer,
                ConsistencyLevel.SESSION,
                queryCompatibilityMode,
                userAgentContainer,
                globalEndpointManager,
                httpClient,
            null,
            null);
        storeModel.setGatewayServiceConfigurationReader(gatewayServiceConfigurationReader);

        RxDocumentServiceRequest dsr = RxDocumentServiceRequest.createFromName(clientContext,
                OperationType.Read, "/dbs/db/colls/col/docs/docId", ResourceType.Document);
        dsr.getHeaders().put("key", "value");
        dsr.requestContext = new DocumentServiceRequestContext();
        dsr.requestContext.regionalRoutingContextToRoute = regionalRoutingContext;

        Mono<RxDocumentServiceResponse> resp = storeModel.processMessage(dsr);
        validateFailure(resp, FailureValidator.builder()
                .instanceOf(CosmosException.class)
                .causeInstanceOf(ReadTimeoutException.class)
                .documentClientExceptionHeaderRequestContainsEntry("key", "value")
                .statusCode(HttpConstants.StatusCodes.REQUEST_TIMEOUT)
                .subStatusCode(HttpConstants.SubStatusCodes.GATEWAY_ENDPOINT_READ_TIMEOUT)
                .build());
    }

    @Test(groups = "unit")
    public void serviceUnavailable() throws Exception {
        DiagnosticsClientContext clientContext = mockDiagnosticsClientContext();
        ISessionContainer sessionContainer = Mockito.mock(ISessionContainer.class);
        QueryCompatibilityMode queryCompatibilityMode = QueryCompatibilityMode.Default;
        UserAgentContainer userAgentContainer = new UserAgentContainer();
        GlobalEndpointManager globalEndpointManager = Mockito.mock(GlobalEndpointManager.class);

        RegionalRoutingContext regionalRoutingContext = new RegionalRoutingContext(new URI("https://localhost"));
        Mockito.doReturn(regionalRoutingContext)
               .when(globalEndpointManager).resolveServiceEndpoint(any());
        HttpClient httpClient = Mockito.mock(HttpClient.class);
        Mockito.doReturn(Mono.error(new SocketException("Dummy SocketException")))
               .when(httpClient).send(any(HttpRequest.class), any(Duration.class));

        GatewayServiceConfigurationReader gatewayServiceConfigurationReader = Mockito.mock(GatewayServiceConfigurationReader.class);
        Mockito.doReturn(ConsistencyLevel.SESSION)
               .when(gatewayServiceConfigurationReader).getDefaultConsistencyLevel();
        RxGatewayStoreModel storeModel = new RxGatewayStoreModel(clientContext,
            sessionContainer,
            ConsistencyLevel.SESSION,
            queryCompatibilityMode,
            userAgentContainer,
            globalEndpointManager,
            httpClient,
            null,
            null);
        storeModel.setGatewayServiceConfigurationReader(gatewayServiceConfigurationReader);

        RxDocumentServiceRequest dsr = RxDocumentServiceRequest.createFromName(clientContext,
            OperationType.Read, "/dbs/db/colls/col/docs/docId", ResourceType.Document);
        dsr.getHeaders().put("key", "value");
        dsr.requestContext = new DocumentServiceRequestContext();
        dsr.requestContext.regionalRoutingContextToRoute = regionalRoutingContext;

        Mono<RxDocumentServiceResponse> resp = storeModel.processMessage(dsr);
        validateFailure(resp, FailureValidator.builder()
                                              .instanceOf(CosmosException.class)
                                              .causeInstanceOf(SocketException.class)
                                              .documentClientExceptionHeaderRequestContainsEntry("key", "value")
                                              .statusCode(HttpConstants.StatusCodes.SERVICE_UNAVAILABLE)
                                              .subStatusCode(HttpConstants.SubStatusCodes.GATEWAY_ENDPOINT_UNAVAILABLE)
                                              .build());
    }

    @Test(groups = "unit", dataProvider = "sessionTokenConfigProvider")
    public void applySessionToken(
        ConsistencyLevel defaultConsistency,
        ConsistencyLevel requestConsistency,
        OperationType operationType,
        ResourceType resourceType,
        boolean sessionTokenFromUser,
        SessionTokenType finalSessionTokenType) throws Exception {

        String sdkLocalSessionTokenValue = "1#100#1=20#2=5#3=30";
        String sdkPartitionLocalSessionToken = "0:" + sdkLocalSessionTokenValue;
        String userControlledSessionToken = "1#99";
        ApiType apiType = ApiType.SQL;
        DiagnosticsClientContext clientContext = mockDiagnosticsClientContext();
        ISessionContainer sessionContainer = Mockito.mock(ISessionContainer.class);
        Mockito.doReturn(SessionTokenHelper.parse(sdkLocalSessionTokenValue))
            .when(sessionContainer).resolvePartitionLocalSessionToken(any(), Mockito.eq("0"));

        GlobalEndpointManager globalEndpointManager = Mockito.mock(GlobalEndpointManager.class);

        URI locationEndpointToRoute = new URI("https://localhost");
        RegionalRoutingContext regionalRoutingContext = new RegionalRoutingContext(locationEndpointToRoute);

        Mockito.doReturn(regionalRoutingContext)
            .when(globalEndpointManager).resolveServiceEndpoint(any());

        HttpClient httpClient = Mockito.mock(HttpClient.class);
        Mockito.doReturn(Mono.error(ReadTimeoutException.INSTANCE))
            .when(httpClient).send(any(HttpRequest.class), any(Duration.class));

        GatewayServiceConfigurationReader gatewayServiceConfigurationReader = Mockito.mock(GatewayServiceConfigurationReader.class);
        Mockito.doReturn(defaultConsistency)
            .when(gatewayServiceConfigurationReader).getDefaultConsistencyLevel();

        RxGatewayStoreModel storeModel = new RxGatewayStoreModel(
            clientContext,
            sessionContainer,
            defaultConsistency,
            QueryCompatibilityMode.Default,
            new UserAgentContainer(),
            globalEndpointManager,
            httpClient,
            apiType,
            null);
        storeModel.setGatewayServiceConfigurationReader(gatewayServiceConfigurationReader);

        DocumentCollection collection = new DocumentCollection();
        collection.setResourceId("ccZ1ANCszwk=");
        PartitionKeyRange range0 = new PartitionKeyRange("0", "", "FF");
        CollectionRoutingMap routingMap = Mockito.mock(CollectionRoutingMap.class);
        Mockito.when(routingMap.getRangeByPartitionKeyRangeId("0")).thenReturn(range0);
        RxClientCollectionCache collectionCache = Mockito.mock(RxClientCollectionCache.class);
        RxPartitionKeyRangeCache rangeCache = Mockito.mock(RxPartitionKeyRangeCache.class);
        Mockito.when(collectionCache.resolveCollectionAsync(Mockito.any(), Mockito.any()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(collection)));
        Mockito.when(rangeCache.tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.isNull(), Mockito.isNull()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(routingMap)));
        storeModel.setCollectionCache(collectionCache);
        storeModel.setPartitionKeyRangeCache(rangeCache);

        RxDocumentServiceRequest dsr = RxDocumentServiceRequest.createFromName(
            clientContext,
            operationType,
            "/fakeResourceFullName",
            resourceType);
        dsr.getHeaders().put(HttpConstants.HttpHeaders.PARTITION_KEY_RANGE_ID, "0");

        if (resourceType != ResourceType.DatabaseAccount) {
            dsr.requestContext.regionalRoutingContextToRoute = regionalRoutingContext;
        } else {
            dsr.setEndpointOverride(locationEndpointToRoute);
        }

        if (sessionTokenFromUser) {
            dsr.getHeaders().put(HttpConstants.HttpHeaders.SESSION_TOKEN, userControlledSessionToken);
        }
        if (requestConsistency != null) {
            dsr.getHeaders().put(HttpConstants.HttpHeaders.CONSISTENCY_LEVEL, requestConsistency.toString());
        }

        Mono<RxDocumentServiceResponse> resp = storeModel.processMessage(dsr);
        validateFailure(resp, FailureValidator.builder()
            .instanceOf(CosmosException.class)
            .causeInstanceOf(ReadTimeoutException.class)
            .statusCode(HttpConstants.StatusCodes.REQUEST_TIMEOUT).build());

        if (finalSessionTokenType == SessionTokenType.USER) {
            // Session token is passed only for read request, unless its batch operation, or its multi master create
            if(!dsr.isReadOnlyRequest() && dsr.getOperationType() != OperationType.Batch){
                assertThat(dsr.getHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN)).isNull();
            } else {
                assertThat(dsr.getHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN)).isEqualTo(userControlledSessionToken);
            }
        } else if(finalSessionTokenType == SessionTokenType.SDK) {
            // Session token is passed only for read request, unless its batch operation, or its multi master create
            if(!dsr.isReadOnlyRequest() && dsr.getOperationType() != OperationType.Batch){
                assertThat(dsr.getHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN)).isNull();
            } else {
                assertThat(dsr.getHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN)).isEqualTo(sdkPartitionLocalSessionToken);
            }
        } else {
            assertThat(dsr.getHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN)).isNull();
        }
        Mockito.verify(sessionContainer, Mockito.never()).resolveGlobalSessionToken(any());
    }

    @Test(groups = "unit")
    public void validateApiType() throws Exception {
        String sdkGlobalSessionToken = "1#100#1=20#2=5#3=30";
        ApiType apiType = ApiType.SQL;
        DiagnosticsClientContext clientContext = mockDiagnosticsClientContext();
        ISessionContainer sessionContainer = Mockito.mock(ISessionContainer.class);
        Mockito.doReturn(sdkGlobalSessionToken).when(sessionContainer).resolveGlobalSessionToken(any());

        GlobalEndpointManager globalEndpointManager = Mockito.mock(GlobalEndpointManager.class);

        Mockito.doReturn(new RegionalRoutingContext(new URI("https://localhost")))
            .when(globalEndpointManager).resolveServiceEndpoint(any());

        HttpClient httpClient = Mockito.mock(HttpClient.class);
        ArgumentCaptor<HttpRequest> httpClientRequestCaptor = ArgumentCaptor.forClass(HttpRequest.class);
        Mockito.when(httpClient.send(any(), any())).thenReturn(Mono.error(new ConnectTimeoutException()));

        RxGatewayStoreModel storeModel = new RxGatewayStoreModel(
            clientContext,
            sessionContainer,
            ConsistencyLevel.SESSION,
            QueryCompatibilityMode.Default,
            new UserAgentContainer(),
            globalEndpointManager,
            httpClient,
            apiType,
            null);

        RxDocumentServiceRequest dsr = RxDocumentServiceRequest.createFromName(
            clientContext,
            OperationType.Query,
            "/fakeResourceFullName",
            ResourceType.Document);

        try {
            storeModel.performRequest(dsr).block();
            fail("Request should fail");
        } catch (Exception e) {
            //no-op
        }

        Mockito.verify(httpClient).send(httpClientRequestCaptor.capture(), any());
        HttpRequest httpRequest = httpClientRequestCaptor.getValue();
        HttpHeaders headers = ReflectionUtils.getHttpHeaders(httpRequest);
        assertThat(headers.toMap().get(HttpConstants.HttpHeaders.API_TYPE)).isEqualTo(apiType.toString());
    }

    public void validateFailure(Mono<RxDocumentServiceResponse> observable,
                                FailureValidator validator) {
        validateFailure(observable, validator, TIMEOUT);
    }

    public static void validateFailure(Mono<RxDocumentServiceResponse> observable,
                                       FailureValidator validator,
                                       long timeout) {
        StepVerifier.create(observable)
            .expectErrorSatisfies(validator::validate)
            .verify(Duration.ofMillis(timeout));
    }

    /**
     * Verifies that when a request is cancelled while the retained ByteBuf is queued in
     * publishOn's async boundary, the doFinally safety net properly releases the buffer.
     *
     * Uses a Sinks.One to control body emission timing and a concrete HttpResponse subclass
     * to avoid Mockito final-method interception issues with withRequest().
     *
     * The body's doFinally simulates ByteBufFlux.aggregate()'s auto-release behavior
     * (one release for the aggregate's reference), while the production code's retain()
     * adds a second reference that must be released by our safety net on cancellation.
     */
    @Test(groups = "unit")
    public void cancelledRequestReleasesRetainedByteBuf() throws Exception {
        int leakCount = 0;
        int iterations = 20;

        for (int i = 0; i < iterations; i++) {
            if (runCancelAfterRetainIteration()) {
                leakCount++;
            }
        }

        assertThat(leakCount)
            .as("ByteBuf should not leak on cancellation (leaked in %d of %d iterations)", leakCount, iterations)
            .isEqualTo(0);
    }

    private boolean runCancelAfterRetainIteration() throws Exception {
        DiagnosticsClientContext clientContext = mockDiagnosticsClientContext();
        ISessionContainer sessionContainer = Mockito.mock(ISessionContainer.class);
        GlobalEndpointManager globalEndpointManager = Mockito.mock(GlobalEndpointManager.class);

        RegionalRoutingContext regionalRoutingContext = new RegionalRoutingContext(new URI("https://localhost"));
        Mockito.doReturn(regionalRoutingContext)
               .when(globalEndpointManager).resolveServiceEndpoint(any());

        // Use pooled buffer to detect leaks in production-like conditions
        ByteBuf trackedBuf = PooledByteBufAllocator.DEFAULT.buffer(64);
        trackedBuf.writeBytes("{\"id\":\"test\"}".getBytes());

        Sinks.One<ByteBuf> bodySink = Sinks.one();
        AtomicBoolean aggregateReleased = new AtomicBoolean(false);

        // Simulate ByteBufFlux.aggregate() behavior: emit via Sink, auto-release in doFinally
        Mono<ByteBuf> bodyMono = bodySink.asMono()
            .doFinally(signal -> {
                if (!aggregateReleased.getAndSet(true) && trackedBuf.refCnt() > 0) {
                    trackedBuf.release();
                }
            });

        // Use a concrete HttpResponse to avoid Mockito intercepting final withRequest() method
        HttpResponse httpResponse = new HttpResponse() {
            @Override public int statusCode() { return 200; }
            @Override public String headerValue(String name) { return null; }
            @Override public HttpHeaders headers() { return new HttpHeaders(); }
            @Override public Mono<ByteBuf> body() { return bodyMono; }
            @Override public Mono<String> bodyAsString() { return Mono.just(""); }
            @Override public void close() {}
        };

        HttpClient httpClient = Mockito.mock(HttpClient.class);
        Mockito.doAnswer(invocation -> {
            HttpRequest req = invocation.getArgument(0);
            httpResponse.withRequest(req);
            return Mono.just(httpResponse);
        }).when(httpClient).send(any(HttpRequest.class), any(Duration.class));

        GatewayServiceConfigurationReader gatewayServiceConfigurationReader
            = Mockito.mock(GatewayServiceConfigurationReader.class);
        Mockito.doReturn(ConsistencyLevel.SESSION)
               .when(gatewayServiceConfigurationReader).getDefaultConsistencyLevel();

        RxGatewayStoreModel storeModel = new RxGatewayStoreModel(clientContext,
            sessionContainer,
            ConsistencyLevel.SESSION,
            QueryCompatibilityMode.Default,
            new UserAgentContainer(),
            globalEndpointManager,
            httpClient,
            null,
            null);
        storeModel.setGatewayServiceConfigurationReader(gatewayServiceConfigurationReader);

        RxDocumentServiceRequest dsr = RxDocumentServiceRequest.createFromName(clientContext,
            OperationType.Read, "/dbs/db/colls/col/docs/docId", ResourceType.Document);
        dsr.requestContext = new DocumentServiceRequestContext();
        dsr.requestContext.regionalRoutingContextToRoute = regionalRoutingContext;

        // Subscribe to processMessage
        reactor.core.Disposable disposable = storeModel.processMessage(dsr)
            .subscribe(r -> {}, e -> {}, () -> {});

        // Wait for the subscription chain to establish (flatMap subscribes to body())
        Thread.sleep(50);

        // Emit the body buffer. This triggers retain() synchronously in the map operator
        // (refCnt goes from 1 to 2). The retained buffer then enters publishOn's async queue.
        bodySink.tryEmitValue(trackedBuf);

        // Cancel immediately - the element is likely in publishOn's queue, creating the race
        // condition where doOnDiscard may not fire
        disposable.dispose();

        // Allow time for doFinally safety net and aggregate cleanup to execute
        Thread.sleep(500);

        int finalRefCnt = trackedBuf.refCnt();
        if (finalRefCnt > 0) {
            // Clean up to avoid poisoning the allocator
            while (trackedBuf.refCnt() > 0) {
                trackedBuf.release();
            }
            return true; // leaked
        }
        return false;
    }

    /**
     * Verifies that client-level additionalHeaders (e.g., workload-id) are injected into
     * outgoing HTTP requests by performRequest(). This covers metadata requests
     * (collection cache, partition key range) that don't go through getRequestHeaders().
     */
    @Test(groups = "unit")
    public void additionalHeadersInjectedInPerformRequest() throws Exception {
        DiagnosticsClientContext clientContext = mockDiagnosticsClientContext();
        ISessionContainer sessionContainer = Mockito.mock(ISessionContainer.class);
        GlobalEndpointManager globalEndpointManager = Mockito.mock(GlobalEndpointManager.class);

        Mockito.doReturn(new RegionalRoutingContext(new URI("https://localhost")))
            .when(globalEndpointManager).resolveServiceEndpoint(any());

        HttpClient httpClient = Mockito.mock(HttpClient.class);
        ArgumentCaptor<HttpRequest> httpClientRequestCaptor = ArgumentCaptor.forClass(HttpRequest.class);
        Mockito.when(httpClient.send(any(), any())).thenReturn(Mono.error(new ConnectTimeoutException()));

        Map<String, String> additionalHeaders = new HashMap<>();
        additionalHeaders.put(HttpConstants.HttpHeaders.WORKLOAD_ID, "25");

        RxGatewayStoreModel storeModel = new RxGatewayStoreModel(
            clientContext,
            sessionContainer,
            ConsistencyLevel.SESSION,
            QueryCompatibilityMode.Default,
            new UserAgentContainer(),
            globalEndpointManager,
            httpClient,
            null,
            additionalHeaders);

        // Simulate a metadata request (e.g., collection cache lookup) — no additionalHeaders on the request itself
        RxDocumentServiceRequest dsr = RxDocumentServiceRequest.createFromName(
            clientContext,
            OperationType.Read,
            "/dbs/db/colls/col",
            ResourceType.DocumentCollection);
        dsr.requestContext = new DocumentServiceRequestContext();
        dsr.requestContext.regionalRoutingContextToRoute = new RegionalRoutingContext(new URI("https://localhost"));

        try {
            storeModel.performRequest(dsr).block();
            fail("Request should fail");
        } catch (Exception e) {
            // expected
        }

        Mockito.verify(httpClient).send(httpClientRequestCaptor.capture(), any());
        HttpRequest httpRequest = httpClientRequestCaptor.getValue();
        HttpHeaders headers = ReflectionUtils.getHttpHeaders(httpRequest);
        assertThat(headers.toMap().get(HttpConstants.HttpHeaders.WORKLOAD_ID)).isEqualTo("25");
    }

    /**
     * Verifies that request-level headers take precedence over client-level additionalHeaders.
     * If a request already has workload-id set (e.g., via getRequestHeaders()), performRequest()
     * should NOT overwrite it.
     */
    @Test(groups = "unit")
    public void requestLevelHeadersTakePrecedenceOverAdditionalHeaders() throws Exception {
        DiagnosticsClientContext clientContext = mockDiagnosticsClientContext();
        ISessionContainer sessionContainer = Mockito.mock(ISessionContainer.class);
        GlobalEndpointManager globalEndpointManager = Mockito.mock(GlobalEndpointManager.class);

        Mockito.doReturn(new RegionalRoutingContext(new URI("https://localhost")))
            .when(globalEndpointManager).resolveServiceEndpoint(any());

        HttpClient httpClient = Mockito.mock(HttpClient.class);
        ArgumentCaptor<HttpRequest> httpClientRequestCaptor = ArgumentCaptor.forClass(HttpRequest.class);
        Mockito.when(httpClient.send(any(), any())).thenReturn(Mono.error(new ConnectTimeoutException()));

        Map<String, String> additionalHeaders = new HashMap<>();
        additionalHeaders.put(HttpConstants.HttpHeaders.WORKLOAD_ID, "10");

        RxGatewayStoreModel storeModel = new RxGatewayStoreModel(
            clientContext,
            sessionContainer,
            ConsistencyLevel.SESSION,
            QueryCompatibilityMode.Default,
            new UserAgentContainer(),
            globalEndpointManager,
            httpClient,
            null,
            additionalHeaders);

        RxDocumentServiceRequest dsr = RxDocumentServiceRequest.createFromName(
            clientContext,
            OperationType.Read,
            "/dbs/db/colls/col/docs/doc1",
            ResourceType.Document);
        dsr.requestContext = new DocumentServiceRequestContext();
        dsr.requestContext.regionalRoutingContextToRoute = new RegionalRoutingContext(new URI("https://localhost"));

        // Simulate request-level header already set (e.g., by getRequestHeaders())
        dsr.getHeaders().put(HttpConstants.HttpHeaders.WORKLOAD_ID, "42");

        try {
            storeModel.performRequest(dsr).block();
            fail("Request should fail");
        } catch (Exception e) {
            // expected
        }

        Mockito.verify(httpClient).send(httpClientRequestCaptor.capture(), any());
        HttpRequest httpRequest = httpClientRequestCaptor.getValue();
        HttpHeaders headers = ReflectionUtils.getHttpHeaders(httpRequest);
        // Request-level header "42" should win over client-level "10"
        assertThat(headers.toMap().get(HttpConstants.HttpHeaders.WORKLOAD_ID)).isEqualTo("42");
    }

    /**
     * Verifies that when additionalHeaders is null, performRequest() still works normally
     * without injecting any extra headers.
     */
    @Test(groups = "unit")
    public void nullAdditionalHeadersDoesNotAffectPerformRequest() throws Exception {
        DiagnosticsClientContext clientContext = mockDiagnosticsClientContext();
        ISessionContainer sessionContainer = Mockito.mock(ISessionContainer.class);
        GlobalEndpointManager globalEndpointManager = Mockito.mock(GlobalEndpointManager.class);

        Mockito.doReturn(new RegionalRoutingContext(new URI("https://localhost")))
            .when(globalEndpointManager).resolveServiceEndpoint(any());

        HttpClient httpClient = Mockito.mock(HttpClient.class);
        ArgumentCaptor<HttpRequest> httpClientRequestCaptor = ArgumentCaptor.forClass(HttpRequest.class);
        Mockito.when(httpClient.send(any(), any())).thenReturn(Mono.error(new ConnectTimeoutException()));

        RxGatewayStoreModel storeModel = new RxGatewayStoreModel(
            clientContext,
            sessionContainer,
            ConsistencyLevel.SESSION,
            QueryCompatibilityMode.Default,
            new UserAgentContainer(),
            globalEndpointManager,
            httpClient,
            null,
            null);

        RxDocumentServiceRequest dsr = RxDocumentServiceRequest.createFromName(
            clientContext,
            OperationType.Read,
            "/dbs/db/colls/col",
            ResourceType.DocumentCollection);
        dsr.requestContext = new DocumentServiceRequestContext();
        dsr.requestContext.regionalRoutingContextToRoute = new RegionalRoutingContext(new URI("https://localhost"));

        try {
            storeModel.performRequest(dsr).block();
            fail("Request should fail");
        } catch (Exception e) {
            // expected
        }

        Mockito.verify(httpClient).send(httpClientRequestCaptor.capture(), any());
        HttpRequest httpRequest = httpClientRequestCaptor.getValue();
        HttpHeaders headers = ReflectionUtils.getHttpHeaders(httpRequest);
        // No workload-id header should be present
        assertThat(headers.toMap().get(HttpConstants.HttpHeaders.WORKLOAD_ID)).isNull();
    }

    // ───────────────────────────────────────────────────────────────────────────
    // ReadConsistencyStrategy × isEffectiveSessionConsistency tests
    // ───────────────────────────────────────────────────────────────────────────

    /**
     * Data provider for testing session-token application through the
     * {@code isEffectiveSessionConsistency} priority chain:
     *   request-level RCS > client-level RCS (header) > request CL > account default.
     *
     * Every row uses OperationType.Read + ResourceType.Document (data-plane read)
     * with no user-supplied session token, so the outcome depends solely on whether
     * {@code isEffectiveSessionConsistency} returns true (SDK token applied) or false
     * (no token).
     *
     * Parameters:
     *   defaultConsistencyLevel       – account-level default
     *   requestConsistencyLevel       – request-level ConsistencyLevel header (nullable)
     *   requestContextRCS             – request-level ReadConsistencyStrategy on requestContext (nullable)
     *   clientHeaderRCS               – client-level ReadConsistencyStrategy header string (nullable)
     *   expectSessionTokenApplied     – true ⇒ SDK session token expected; false ⇒ no token
     */
    @DataProvider(name = "readConsistencyStrategySessionTokenProvider")
    public Object[][] readConsistencyStrategySessionTokenProvider() {
        return new Object[][]{
            // ── Request-level RCS (highest priority) ──

            // RCS=SESSION overrides everything → session token applied
            {ConsistencyLevel.EVENTUAL, null, ReadConsistencyStrategy.SESSION, null, true},

            // RCS=EVENTUAL overrides even account-default=SESSION → no token
            {ConsistencyLevel.SESSION, null, ReadConsistencyStrategy.EVENTUAL, null, false},

            // RCS=DEFAULT is transparent → falls through to account default=SESSION → applied
            {ConsistencyLevel.SESSION, null, ReadConsistencyStrategy.DEFAULT, null, true},

            // RCS=DEFAULT is transparent → falls through to account default=EVENTUAL → no token
            {ConsistencyLevel.EVENTUAL, null, ReadConsistencyStrategy.DEFAULT, null, false},

            // ── Client-level RCS header (second priority) ──

            // Client header RCS=Session → session token applied
            {ConsistencyLevel.EVENTUAL, null, null, ReadConsistencyStrategy.SESSION.toString(), true},

            // Client header RCS=Eventual → no token
            {ConsistencyLevel.SESSION, null, null, ReadConsistencyStrategy.EVENTUAL.toString(), false},

            // Client header RCS=Default is transparent → falls through to account default=SESSION
            {ConsistencyLevel.SESSION, null, null, ReadConsistencyStrategy.DEFAULT.toString(), true},

            // ── No RCS, request-level ConsistencyLevel (third priority) ──

            // CL=SESSION → session token applied
            {ConsistencyLevel.EVENTUAL, ConsistencyLevel.SESSION, null, null, true},

            // CL=EVENTUAL → no token
            {ConsistencyLevel.SESSION, ConsistencyLevel.EVENTUAL, null, null, false},

            // ── No RCS, no request CL → account default (lowest priority) ──

            // Account default=SESSION → applied
            {ConsistencyLevel.SESSION, null, null, null, true},

            // Account default=EVENTUAL → no token
            {ConsistencyLevel.EVENTUAL, null, null, null, false},

            // ── Request-level RCS overrides client-level RCS ──

            // Request RCS=SESSION beats client RCS=Eventual → applied
            {ConsistencyLevel.EVENTUAL, null, ReadConsistencyStrategy.SESSION, ReadConsistencyStrategy.EVENTUAL.toString(), true},

            // Request RCS=EVENTUAL beats client RCS=Session → no token
            {ConsistencyLevel.SESSION, null, ReadConsistencyStrategy.EVENTUAL, ReadConsistencyStrategy.SESSION.toString(), false},

            // ── Quorum-read RCS (LATEST_COMMITTED / GLOBAL_STRONG) must NEVER attach a session token ──
            // These strategies execute quorum reads server-side; sending a session token would mask
            // any future regression that weakens them back to session reads.

            // Request RCS=LATEST_COMMITTED on SESSION-default account → no token
            {ConsistencyLevel.SESSION, null, ReadConsistencyStrategy.LATEST_COMMITTED, null, false},

            // Request RCS=LATEST_COMMITTED on EVENTUAL-default account → no token
            {ConsistencyLevel.EVENTUAL, null, ReadConsistencyStrategy.LATEST_COMMITTED, null, false},

            // Request RCS=LATEST_COMMITTED on STRONG-default account → no token
            {ConsistencyLevel.STRONG, null, ReadConsistencyStrategy.LATEST_COMMITTED, null, false},

            // Request RCS=GLOBAL_STRONG on STRONG-default account → no token
            {ConsistencyLevel.STRONG, null, ReadConsistencyStrategy.GLOBAL_STRONG, null, false},

            // Client header RCS=LatestCommitted on SESSION-default account → no token
            {ConsistencyLevel.SESSION, null, null, ReadConsistencyStrategy.LATEST_COMMITTED.toString(), false},

            // Client header RCS=GlobalStrong on STRONG-default account → no token
            {ConsistencyLevel.STRONG, null, null, ReadConsistencyStrategy.GLOBAL_STRONG.toString(), false},

            // Request RCS=LATEST_COMMITTED beats client header RCS=Session → no token (quorum wins)
            {ConsistencyLevel.SESSION, null, ReadConsistencyStrategy.LATEST_COMMITTED, ReadConsistencyStrategy.SESSION.toString(), false},

            // Request RCS=SESSION beats client header RCS=LatestCommitted → token applied (session wins by request-level priority)
            {ConsistencyLevel.EVENTUAL, null, ReadConsistencyStrategy.SESSION, ReadConsistencyStrategy.LATEST_COMMITTED.toString(), true},

            // ── Account default=STRONG without any RCS override → quorum read, no token ──
            {ConsistencyLevel.STRONG, null, null, null, false},

            // Account default=STRONG with request CL=SESSION → request CL wins → token applied
            {ConsistencyLevel.STRONG, ConsistencyLevel.SESSION, null, null, true},
        };
    }

    /**
     * Validates that {@code isEffectiveSessionConsistency} (private, tested indirectly
     * via {@code processMessage → applySessionToken}) correctly walks the 4-branch
     * priority chain when ReadConsistencyStrategy is involved.
     *
     * Uses a data-plane read (Read/Document) with no user session token, so the only
     * variable is the consistency resolution. If session consistency is effective the
     * SDK-maintained global session token must be present; otherwise it must be absent.
     */
    @Test(groups = "unit", dataProvider = "readConsistencyStrategySessionTokenProvider")
    public void applySessionTokenWithReadConsistencyStrategy(
        ConsistencyLevel defaultConsistency,
        ConsistencyLevel requestConsistency,
        ReadConsistencyStrategy requestContextRCS,
        String clientHeaderRCS,
        boolean expectSessionTokenApplied) throws Exception {

        String sdkLocalSessionTokenValue = "1#100#1=20#2=5#3=30";
        String sdkPartitionLocalSessionToken = "0:" + sdkLocalSessionTokenValue;
        DiagnosticsClientContext clientContext = mockDiagnosticsClientContext();
        ISessionContainer sessionContainer = Mockito.mock(ISessionContainer.class);
        Mockito.doReturn(SessionTokenHelper.parse(sdkLocalSessionTokenValue))
            .when(sessionContainer).resolvePartitionLocalSessionToken(any(), Mockito.eq("0"));

        GlobalEndpointManager globalEndpointManager = Mockito.mock(GlobalEndpointManager.class);
        URI locationEndpointToRoute = new URI("https://localhost");
        RegionalRoutingContext regionalRoutingContext = new RegionalRoutingContext(locationEndpointToRoute);
        Mockito.doReturn(regionalRoutingContext)
            .when(globalEndpointManager).resolveServiceEndpoint(any());

        HttpClient httpClient = Mockito.mock(HttpClient.class);
        Mockito.doReturn(Mono.error(ReadTimeoutException.INSTANCE))
            .when(httpClient).send(any(HttpRequest.class), any(Duration.class));

        GatewayServiceConfigurationReader gatewayServiceConfigurationReader =
            Mockito.mock(GatewayServiceConfigurationReader.class);
        Mockito.doReturn(defaultConsistency)
            .when(gatewayServiceConfigurationReader).getDefaultConsistencyLevel();

        RxGatewayStoreModel storeModel = new RxGatewayStoreModel(
            clientContext,
            sessionContainer,
            defaultConsistency,
            QueryCompatibilityMode.Default,
            new UserAgentContainer(),
            globalEndpointManager,
            httpClient,
            ApiType.SQL,
            null);
        storeModel.setGatewayServiceConfigurationReader(gatewayServiceConfigurationReader);

        DocumentCollection collection = new DocumentCollection();
        collection.setResourceId("ccZ1ANCszwk=");
        PartitionKeyRange range0 = new PartitionKeyRange("0", "", "FF");
        CollectionRoutingMap routingMap = Mockito.mock(CollectionRoutingMap.class);
        Mockito.when(routingMap.getRangeByPartitionKeyRangeId("0")).thenReturn(range0);
        RxClientCollectionCache collectionCache = Mockito.mock(RxClientCollectionCache.class);
        RxPartitionKeyRangeCache rangeCache = Mockito.mock(RxPartitionKeyRangeCache.class);
        Mockito.when(collectionCache.resolveCollectionAsync(Mockito.any(), Mockito.any()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(collection)));
        Mockito.when(rangeCache.tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.isNull(), Mockito.isNull()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(routingMap)));
        storeModel.setCollectionCache(collectionCache);
        storeModel.setPartitionKeyRangeCache(rangeCache);

        RxDocumentServiceRequest dsr = RxDocumentServiceRequest.createFromName(
            clientContext,
            OperationType.Read,
            "/fakeResourceFullName",
            ResourceType.Document);
        dsr.getHeaders().put(HttpConstants.HttpHeaders.PARTITION_KEY_RANGE_ID, "0");
        dsr.requestContext.regionalRoutingContextToRoute = regionalRoutingContext;

        // Set request-level ReadConsistencyStrategy on requestContext (highest priority)
        if (requestContextRCS != null) {
            dsr.requestContext.readConsistencyStrategy = requestContextRCS;
        }

        // Set client-level ReadConsistencyStrategy header (second priority)
        if (clientHeaderRCS != null) {
            dsr.getHeaders().put(HttpConstants.HttpHeaders.READ_CONSISTENCY_STRATEGY, clientHeaderRCS);
        }

        // Set request-level ConsistencyLevel header (third priority)
        if (requestConsistency != null) {
            dsr.getHeaders().put(HttpConstants.HttpHeaders.CONSISTENCY_LEVEL, requestConsistency.toString());
        }

        // Drive the request through processMessage → applySessionToken → isEffectiveSessionConsistency
        Mono<RxDocumentServiceResponse> resp = storeModel.processMessage(dsr);
        validateFailure(resp, FailureValidator.builder()
            .instanceOf(CosmosException.class)
            .causeInstanceOf(ReadTimeoutException.class)
            .statusCode(HttpConstants.StatusCodes.REQUEST_TIMEOUT).build());

        if (expectSessionTokenApplied) {
            assertThat(dsr.getHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN))
                .as("Session token should be applied (isEffectiveSessionConsistency=true)")
                .isEqualTo(sdkPartitionLocalSessionToken);
        } else {
            assertThat(dsr.getHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN))
                .as("Session token should NOT be applied (isEffectiveSessionConsistency=false)")
                .isNull();
        }
        Mockito.verify(sessionContainer, Mockito.never()).resolveGlobalSessionToken(any());
    }

    /**
     * Matrix for {@link RxGatewayStoreModel#resolveEffectiveConsistencyHeaders(Map, ReadConsistencyStrategy)}.
     *
     * Columns:
     *   requestContextRCS    – request-level ReadConsistencyStrategy (nullable)
     *   initialHeaderRCS     – existing x-ms-cosmos-read-consistency-strategy header value (nullable = absent)
     *   initialHeaderCL      – existing x-ms-consistency-level header value (nullable = absent)
     *   expectedHeaderRCS    – expected RCS header value after the call (null = must be absent)
     *   expectedHeaderCL     – expected CL header value after the call (null = must be absent)
     */
    @DataProvider(name = "resolveEffectiveConsistencyHeadersProvider")
    public Object[][] resolveEffectiveConsistencyHeadersProvider() {
        return new Object[][]{
            // 1. Request-level non-DEFAULT wins → CL stripped, RCS set from requestContext
            {ReadConsistencyStrategy.LATEST_COMMITTED, null, "Session",
                ReadConsistencyStrategy.LATEST_COMMITTED.toString(), null},

            // 2. Request-level DEFAULT is transparent → header RCS (Eventual) wins → CL stripped
            {ReadConsistencyStrategy.DEFAULT, ReadConsistencyStrategy.EVENTUAL.toString(), "Session",
                ReadConsistencyStrategy.EVENTUAL.toString(), null},

            // 3. Both null → CL governs, RCS stays absent
            {null, null, "Session",
                null, "Session"},

            // 4. Both null/DEFAULT → strip stale DEFAULT sentinel from header, CL untouched
            {ReadConsistencyStrategy.DEFAULT, ReadConsistencyStrategy.DEFAULT.toString(), "Session",
                null, "Session"},

            // 5. Header-only non-DEFAULT (GlobalStrong) → CL stripped, RCS preserved
            {null, ReadConsistencyStrategy.GLOBAL_STRONG.toString(), "Session",
                ReadConsistencyStrategy.GLOBAL_STRONG.toString(), null},

            // 6. Request-level beats header on conflict → request RCS overwrites header, CL stripped
            {ReadConsistencyStrategy.EVENTUAL, ReadConsistencyStrategy.LATEST_COMMITTED.toString(), "Strong",
                ReadConsistencyStrategy.EVENTUAL.toString(), null},

            // 7. Empty header value treated as absent (Strings.isNullOrEmpty) → no-op on headers
            {null, "", "Session",
                "", "Session"},

            // 8. Unknown header value (not a known RCS) → helper returns null → stale header stripped
            {null, "Bogus", "Session",
                null, "Session"},

            // 9. Request-level SESSION wins → CL stripped, RCS set to Session
            {ReadConsistencyStrategy.SESSION, null, "Eventual",
                ReadConsistencyStrategy.SESSION.toString(), null},

            // 10. No CL present, request-level non-DEFAULT → RCS set, CL stays absent
            {ReadConsistencyStrategy.GLOBAL_STRONG, null, null,
                ReadConsistencyStrategy.GLOBAL_STRONG.toString(), null},
        };
    }

    /**
     * Validates that {@link RxGatewayStoreModel#resolveEffectiveConsistencyHeaders(Map, ReadConsistencyStrategy)}:
     * <ul>
     *   <li>strips {@code x-ms-consistency-level} when an effective non-DEFAULT RCS is resolved,</li>
     *   <li>strips a stale {@code x-ms-cosmos-read-consistency-strategy} header (including the
     *       {@code DEFAULT} sentinel) when no effective non-DEFAULT RCS is resolved,</li>
     *   <li>preserves {@code x-ms-consistency-level} when no RCS wins.</li>
     * </ul>
     *
     * This is the cross-cutting safety net that protects both GW V1 (HTTP) and GW V2 (RNTBD via
     * ThinClientStoreModel) from emitting a stale {@code DEFAULT} header on the wire.
     */
    @Test(groups = "unit", dataProvider = "resolveEffectiveConsistencyHeadersProvider")
    public void resolveEffectiveConsistencyHeaders_stripsDefaultAndCanonicalizes(
        ReadConsistencyStrategy requestContextRCS,
        String initialHeaderRCS,
        String initialHeaderCL,
        String expectedHeaderRCS,
        String expectedHeaderCL) {

        Map<String, String> headers = new HashMap<>();
        if (initialHeaderRCS != null) {
            headers.put(HttpConstants.HttpHeaders.READ_CONSISTENCY_STRATEGY, initialHeaderRCS);
        }
        if (initialHeaderCL != null) {
            headers.put(HttpConstants.HttpHeaders.CONSISTENCY_LEVEL, initialHeaderCL);
        }

        RxGatewayStoreModel.resolveEffectiveConsistencyHeaders(headers, requestContextRCS);

        if (expectedHeaderRCS == null) {
            assertThat(headers.get(HttpConstants.HttpHeaders.READ_CONSISTENCY_STRATEGY))
                .as("x-ms-cosmos-read-consistency-strategy should be absent")
                .isNull();
        } else {
            assertThat(headers.get(HttpConstants.HttpHeaders.READ_CONSISTENCY_STRATEGY))
                .as("x-ms-cosmos-read-consistency-strategy should equal expected value")
                .isEqualTo(expectedHeaderRCS);
        }

        if (expectedHeaderCL == null) {
            assertThat(headers.get(HttpConstants.HttpHeaders.CONSISTENCY_LEVEL))
                .as("x-ms-consistency-level should be absent")
                .isNull();
        } else {
            assertThat(headers.get(HttpConstants.HttpHeaders.CONSISTENCY_LEVEL))
                .as("x-ms-consistency-level should equal expected value")
                .isEqualTo(expectedHeaderCL);
        }
    }

    @Test(groups = "unit")
    public void gatewayAddsNoRetry449Header() throws Exception {
        DiagnosticsClientContext clientContext = mockDiagnosticsClientContext();
        ISessionContainer sessionContainer = Mockito.mock(ISessionContainer.class);
        GlobalEndpointManager globalEndpointManager = Mockito.mock(GlobalEndpointManager.class);

        Mockito.doReturn(new RegionalRoutingContext(new URI("https://localhost")))
            .when(globalEndpointManager).resolveServiceEndpoint(any());

        HttpClient httpClient = Mockito.mock(HttpClient.class);
        ArgumentCaptor<HttpRequest> httpClientRequestCaptor = ArgumentCaptor.forClass(HttpRequest.class);
        Mockito.when(httpClient.send(any(), any())).thenReturn(Mono.error(new ConnectTimeoutException()));

        RxGatewayStoreModel storeModel = new RxGatewayStoreModel(
            clientContext,
            sessionContainer,
            ConsistencyLevel.SESSION,
            QueryCompatibilityMode.Default,
            new UserAgentContainer(),
            globalEndpointManager,
            httpClient,
            null,
            null);

        RxDocumentServiceRequest request = RxDocumentServiceRequest.createFromName(
            clientContext,
            OperationType.Read,
            "/dbs/db/colls/col/docs/doc1",
            ResourceType.Document);
        request.requestContext = new DocumentServiceRequestContext();
        request.requestContext.regionalRoutingContextToRoute = new RegionalRoutingContext(new URI("https://localhost"));

        try {
            storeModel.performRequest(request).block();
            fail("Request should fail");
        } catch (Exception expectedException) {
            // expected
        }

        Mockito.verify(httpClient).send(httpClientRequestCaptor.capture(), any());
        HttpHeaders headers = ReflectionUtils.getHttpHeaders(httpClientRequestCaptor.getValue());
        assertThat(headers.toMap().get(HttpConstants.HttpHeaders.NO_RETRY_449)).isEqualTo("true");
    }

    @Test(groups = "unit")
    public void gatewayOverridesNoRetry449Header() throws Exception {
        DiagnosticsClientContext clientContext = mockDiagnosticsClientContext();
        ISessionContainer sessionContainer = Mockito.mock(ISessionContainer.class);
        GlobalEndpointManager globalEndpointManager = Mockito.mock(GlobalEndpointManager.class);

        Mockito.doReturn(new RegionalRoutingContext(new URI("https://localhost")))
            .when(globalEndpointManager).resolveServiceEndpoint(any());

        HttpClient httpClient = Mockito.mock(HttpClient.class);
        ArgumentCaptor<HttpRequest> httpClientRequestCaptor = ArgumentCaptor.forClass(HttpRequest.class);
        Mockito.when(httpClient.send(any(), any())).thenReturn(Mono.error(new ConnectTimeoutException()));

        Map<String, String> additionalHeaders = new HashMap<>();
        additionalHeaders.put(HttpConstants.HttpHeaders.NO_RETRY_449, "false");
        RxGatewayStoreModel storeModel = new RxGatewayStoreModel(
            clientContext,
            sessionContainer,
            ConsistencyLevel.SESSION,
            QueryCompatibilityMode.Default,
            new UserAgentContainer(),
            globalEndpointManager,
            httpClient,
            null,
            additionalHeaders);

        RxDocumentServiceRequest request = RxDocumentServiceRequest.createFromName(
            clientContext,
            OperationType.Read,
            "/dbs/db/colls/col/docs/doc1",
            ResourceType.Document);
        request.requestContext = new DocumentServiceRequestContext();
        request.requestContext.regionalRoutingContextToRoute = new RegionalRoutingContext(new URI("https://localhost"));
        request.getHeaders().put(HttpConstants.HttpHeaders.NO_RETRY_449, "false");

        try {
            storeModel.performRequest(request).block();
            fail("Request should fail");
        } catch (Exception expectedException) {
            // expected
        }

        Mockito.verify(httpClient).send(httpClientRequestCaptor.capture(), any());
        HttpHeaders headers = ReflectionUtils.getHttpHeaders(httpClientRequestCaptor.getValue());
        assertThat(headers.toMap().get(HttpConstants.HttpHeaders.NO_RETRY_449)).isEqualTo("true");
    }

    @Test(groups = "unit")
    public void gatewayRetryWithTimeoutUsesStrongConsistencyFromGatewayServiceConfigurationReader() throws Exception {
        DiagnosticsClientContext clientContext = mockDiagnosticsClientContext();
        GatewayServiceConfigurationReader gatewayServiceConfigurationReader = Mockito.mock(GatewayServiceConfigurationReader.class);
        Mockito.doReturn(ConsistencyLevel.STRONG)
            .when(gatewayServiceConfigurationReader).getDefaultConsistencyLevel();

        RxGatewayStoreModel storeModel = new RxGatewayStoreModel(
            clientContext,
            Mockito.mock(ISessionContainer.class),
            ConsistencyLevel.SESSION,
            QueryCompatibilityMode.Default,
            new UserAgentContainer(),
            Mockito.mock(GlobalEndpointManager.class),
            Mockito.mock(HttpClient.class),
            null,
            null);
        storeModel.setGatewayServiceConfigurationReader(gatewayServiceConfigurationReader);

        assertThat(getGatewayRetryWithTimeoutInSeconds(storeModel)).isEqualTo(60);
    }

    @Test(groups = "unit")
    public void gatewayRetryWithTimeoutFallsBackToDefaultConsistencyWhenGatewayServiceConfigurationReaderIsNull()
        throws Exception {

        RxGatewayStoreModel storeModel = new RxGatewayStoreModel(
            mockDiagnosticsClientContext(),
            Mockito.mock(ISessionContainer.class),
            ConsistencyLevel.STRONG,
            QueryCompatibilityMode.Default,
            new UserAgentContainer(),
            Mockito.mock(GlobalEndpointManager.class),
            Mockito.mock(HttpClient.class),
            null,
            null);

        assertThat(getGatewayRetryWithTimeoutInSeconds(storeModel)).isEqualTo(60);
    }

    private static int getGatewayRetryWithTimeoutInSeconds(RxGatewayStoreModel storeModel) throws Exception {
        Method getGatewayRetryWithTimeoutInSeconds = RxGatewayStoreModel.class
            .getDeclaredMethod("getGatewayRetryWithTimeoutInSeconds");
        getGatewayRetryWithTimeoutInSeconds.setAccessible(true);

        return (int) getGatewayRetryWithTimeoutInSeconds.invoke(storeModel);
    }

    /**
     * Error bodies that {@code validateOrThrow} must turn into a CosmosException carrying the
     * real HTTP status (400 here) rather than leaking the parse failure as statusCode 0.
     *
     * Columns: description, rawBody, expectMessageContains (null = don't assert message content).
     * The Gateway V2 / thin-client proxy can return a non-JSON body (optionally NUL-padded) or a
     * valid-but-non-object JSON value (scalar / array) for query-plan failures; both must fall back
     * cleanly. A valid CosmosError JSON body must still parse and preserve its message.
     */
    @DataProvider(name = "validateOrThrowErrorBodyProvider")
    public Object[][] validateOrThrowErrorBodyProvider() {
        return new Object[][]{
            {"NUL-padded plain text", "Query plan generation failed\u0000\u0000\u0000\u0000", "Query plan generation failed"},
            {"JSON scalar string", "\"BadRequest\"", null},
            {"JSON array", "[1,2,3]", null},
            {"JSON number", "42", null},
            {"valid CosmosError JSON", "{\"code\":\"BadRequest\",\"message\":\"bad query syntax\"}", "bad query syntax"},
            {"empty body", "", null},
        };
    }

    /**
     * Locks the contract of the {@code validateOrThrow} fallback: regardless of the shape of the
     * error body the proxy returns, the thrown {@link CosmosException} must carry the real HTTP
     * status code (400) and never the leaked statusCode 0. The non-object-JSON rows (scalar/array/
     * number) specifically guard the ClassCastException path that previously escaped the catch.
     */
    @Test(groups = "unit", dataProvider = "validateOrThrowErrorBodyProvider")
    public void validateOrThrowPreservesStatusCodeForMalformedBodies(
        String description,
        String rawBody,
        String expectMessageContains) throws Exception {

        RxGatewayStoreModel storeModel = new RxGatewayStoreModel(
            mockDiagnosticsClientContext(),
            Mockito.mock(ISessionContainer.class),
            ConsistencyLevel.SESSION,
            QueryCompatibilityMode.Default,
            new UserAgentContainer(),
            Mockito.mock(GlobalEndpointManager.class),
            Mockito.mock(HttpClient.class),
            null,
            null);

        RxDocumentServiceRequest dsr = RxDocumentServiceRequest.createFromName(
            mockDiagnosticsClientContext(),
            OperationType.QueryPlan,
            "/dbs/db/colls/col",
            ResourceType.Document);
        dsr.requestContext = new DocumentServiceRequestContext();

        ByteBuf bodyBuf = Unpooled.wrappedBuffer(rawBody.getBytes(StandardCharsets.UTF_8));

        try {
            invokeValidateOrThrow(storeModel, dsr, HttpResponseStatus.BAD_REQUEST, new HttpHeaders(), bodyBuf);
            fail("validateOrThrow should have thrown a CosmosException for: " + description);
        } catch (java.lang.reflect.InvocationTargetException invocationTargetException) {
            Throwable cause = invocationTargetException.getCause();
            assertThat(cause)
                .as("validateOrThrow should throw CosmosException for: " + description)
                .isInstanceOf(CosmosException.class);
            CosmosException cosmosException = (CosmosException) cause;
            assertThat(cosmosException.getStatusCode())
                .as("status code must be preserved (never statusCode 0) for: " + description)
                .isEqualTo(HttpConstants.StatusCodes.BADREQUEST);
            if (expectMessageContains != null) {
                assertThat(cosmosException.getMessage())
                    .as("error message should be preserved for: " + description)
                    .contains(expectMessageContains);
            }
        }
    }

    private static void invokeValidateOrThrow(RxGatewayStoreModel storeModel,
                                              RxDocumentServiceRequest request,
                                              HttpResponseStatus status,
                                              HttpHeaders headers,
                                              ByteBuf retainedBodyAsByteBuf) throws Exception {
        Method validateOrThrow = RxGatewayStoreModel.class.getDeclaredMethod(
            "validateOrThrow",
            RxDocumentServiceRequest.class,
            HttpResponseStatus.class,
            HttpHeaders.class,
            ByteBuf.class);
        validateOrThrow.setAccessible(true);
        validateOrThrow.invoke(storeModel, request, status, headers, retainedBodyAsByteBuf);
    }

    @DataProvider(name = "compoundPointOperations")
    public Object[][] compoundPointOperations() {
        return new Object[][] {
            {OperationType.Read},
            {OperationType.Create},
            {OperationType.Upsert},
            {OperationType.Replace}
        };
    }

    @Test(groups = "unit", dataProvider = "compoundPointOperations")
    public void compoundSessionTokenPointReadAndWriteScopedOnWire(OperationType operationType) throws Exception {
        DiagnosticsClientContext clientContext = mockDiagnosticsClientContext();
        AtomicReference<HttpRequest> sentRequest = new AtomicReference<>();
        HttpClient httpClient = mockCapturingHttpClient(sentRequest);
        RxGatewayStoreModel storeModel = createGatewayModelWithHttpClient(clientContext, httpClient, Mockito.mock(ISessionContainer.class));

        PartitionKeyDefinition definition = new PartitionKeyDefinition();
        definition.setPaths(Collections.singletonList("/pk"));
        DocumentCollection collection = new DocumentCollection();
        collection.setResourceId("ccZ1ANCszwk=");
        collection.setPartitionKey(definition);

        PartitionKeyRange targetRange = new PartitionKeyRange("1", "05C1D0", "FF");
        CollectionRoutingMap routingMap = Mockito.mock(CollectionRoutingMap.class);
        Mockito.when(routingMap.getRangeByEffectivePartitionKey(Mockito.anyString())).thenReturn(targetRange);
        Mockito.when(routingMap.tryGetRangeByPartitionKeyRangeId("1")).thenReturn(targetRange);

        RxClientCollectionCache collectionCache = Mockito.mock(RxClientCollectionCache.class);
        RxPartitionKeyRangeCache rangeCache = Mockito.mock(RxPartitionKeyRangeCache.class);
        Mockito.when(collectionCache.resolveCollectionAsync(Mockito.any(), Mockito.any()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(collection)));
        Mockito.when(rangeCache.tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.isNull(), Mockito.eq(false), Mockito.any()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(routingMap)));
        storeModel.setCollectionCache(collectionCache);
        storeModel.setPartitionKeyRangeCache(rangeCache);

        String originalToken = "0:1#10#1=10,1:1#20#1=20,2:1#30#1=30";
        RxDocumentServiceRequest request = RxDocumentServiceRequest.createFromName(
            clientContext, operationType, "/dbs/db/colls/col/docs/doc1", ResourceType.Document);
        request.setResponseTimeout(Duration.ofMillis(TIMEOUT));
        request.setPartitionKeyInternal(PartitionKeyInternal.fromObjectArray(Collections.singletonList("pkVal"), true));
        request.getHeaders().put(HttpConstants.HttpHeaders.SESSION_TOKEN, originalToken);

        storeModel.performRequestInternal(request, URI.create("https://localhost/dbs/db/colls/col/docs/doc1")).block();

        assertThat(sentRequest.get()).isNotNull();
        assertThat(sentRequest.get().headers().value(HttpConstants.HttpHeaders.SESSION_TOKEN))
            .isEqualTo("1:1#20#1=20");
        assertThat(request.getHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN)).isEqualTo(originalToken);
        assertThat(request.requestContext.resolvedPartitionKeyRange).isSameAs(targetRange);
        assertThat(request.requestContext.sessionToken).isEqualTo(SessionTokenHelper.parse("1#20#1=20"));
        assertThat(request.requestContext.getSessionTokenEvaluationResults()).isEmpty();
        Mockito.verify(rangeCache, Mockito.never()).tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.eq(routingMap), Mockito.eq(true), Mockito.any());
    }

    @DataProvider(name = "epkOverlapCounts")
    public Object[][] epkOverlapCounts() {
        return new Object[][] {
            {1, "1:1#20#1=20"},
            {2, null}
        };
    }

    @Test(groups = "unit", dataProvider = "epkOverlapCounts")
    public void compoundSessionTokenSingleRangeEpkAndHpkPrefixQuery(
        int overlapCount, String expectedWireToken) throws Exception {

        DiagnosticsClientContext clientContext = mockDiagnosticsClientContext();
        AtomicReference<HttpRequest> sentRequest = new AtomicReference<>();
        HttpClient httpClient = mockCapturingHttpClient(sentRequest);
        RxGatewayStoreModel storeModel = createGatewayModelWithHttpClient(clientContext, httpClient, Mockito.mock(ISessionContainer.class));

        PartitionKeyDefinition definition = new PartitionKeyDefinition();
        definition.setKind(PartitionKind.MULTI_HASH);
        definition.setPaths(Arrays.asList("/tenantId", "/userId"));
        DocumentCollection collection = new DocumentCollection();
        collection.setResourceId("ccZ1ANCszwk=");
        collection.setPartitionKey(definition);

        PartitionKeyRange range0 = new PartitionKeyRange("0", "", "05C1D0");
        PartitionKeyRange range1 = new PartitionKeyRange("1", "05C1D0", "FF");
        List<PartitionKeyRange> overlapping = overlapCount == 1
            ? Collections.singletonList(range1)
            : Arrays.asList(range0, range1);

        CollectionRoutingMap routingMap = Mockito.mock(CollectionRoutingMap.class);
        Mockito.when(routingMap.getOverlappingRanges(new Range<>("05C1D8", "05C1DC", true, false)))
            .thenReturn(overlapping);
        Mockito.when(routingMap.tryGetRangeByPartitionKeyRangeId("1")).thenReturn(range1);

        RxClientCollectionCache collectionCache = Mockito.mock(RxClientCollectionCache.class);
        RxPartitionKeyRangeCache rangeCache = Mockito.mock(RxPartitionKeyRangeCache.class);
        Mockito.when(collectionCache.resolveCollectionAsync(Mockito.any(), Mockito.any()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(collection)));
        Mockito.when(rangeCache.tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.isNull(), Mockito.eq(false), Mockito.any()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(routingMap)));
        Mockito.when(rangeCache.tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.eq(routingMap), Mockito.eq(true), Mockito.any()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(routingMap)));
        storeModel.setCollectionCache(collectionCache);
        storeModel.setPartitionKeyRangeCache(rangeCache);

        String originalToken = "0:1#10#1=10,1:1#20#1=20";
        RxDocumentServiceRequest request = RxDocumentServiceRequest.createFromName(
            clientContext, OperationType.Query, "/dbs/db/colls/col/docs", ResourceType.Document);
        request.setResponseTimeout(Duration.ofMillis(TIMEOUT));
        // Partial HPK (1 of 2 components) must NOT be hashed as a full point key.
        request.setPartitionKeyInternal(PartitionKeyInternal.fromObjectArray(Collections.singletonList("tenant-0"), true));
        request.getHeaders().put(HttpConstants.HttpHeaders.READ_FEED_KEY_TYPE, "effectivepartitionkeyrange");
        request.getHeaders().put(HttpConstants.HttpHeaders.START_EPK, "05C1D8");
        request.getHeaders().put(HttpConstants.HttpHeaders.END_EPK, "05C1DC");
        request.getHeaders().put(HttpConstants.HttpHeaders.SESSION_TOKEN, originalToken);

        storeModel.performRequestInternal(request, URI.create("https://localhost/dbs/db/colls/col/docs")).block();

        assertThat(sentRequest.get()).isNotNull();
        assertThat(sentRequest.get().headers().value(HttpConstants.HttpHeaders.SESSION_TOKEN))
            .isEqualTo(expectedWireToken);
        assertThat(request.getHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN)).isEqualTo(originalToken);
        assertThat(request.getEffectivePartitionKey()).isNull();
        Mockito.verify(routingMap, Mockito.never()).getRangeByEffectivePartitionKey(Mockito.anyString());
        if (expectedWireToken != null) {
            assertThat(request.requestContext.resolvedPartitionKeyRange).isSameAs(range1);
            assertThat(request.requestContext.getSessionTokenEvaluationResults()).isEmpty();
        } else {
            assertThat(request.requestContext.resolvedPartitionKeyRange).isNull();
            assertThat(request.requestContext.sessionToken).isNull();
            assertThat(request.requestContext.getSessionTokenEvaluationResults()).hasSize(1);
        }
    }

    @Test(groups = "unit")
    public void compoundSessionTokenStaleParentCacheRefreshesOnceOnSplit() throws Exception {
        DiagnosticsClientContext clientContext = mockDiagnosticsClientContext();
        AtomicReference<HttpRequest> sentRequest = new AtomicReference<>();
        HttpClient httpClient = mockCapturingHttpClient(sentRequest);
        RxGatewayStoreModel storeModel = createGatewayModelWithHttpClient(clientContext, httpClient, Mockito.mock(ISessionContainer.class));

        PartitionKeyDefinition definition = new PartitionKeyDefinition();
        definition.setPaths(Collections.singletonList("/pk"));
        DocumentCollection collection = new DocumentCollection();
        collection.setResourceId("ccZ1ANCszwk=");
        collection.setPartitionKey(definition);

        PartitionKeyRange staleParent = new PartitionKeyRange("0", "", "FF");
        PartitionKeyRange splitChild = new PartitionKeyRange("1", "", "05C1D0", Collections.singletonList("0"));

        CollectionRoutingMap cached = Mockito.mock(CollectionRoutingMap.class);
        CollectionRoutingMap refreshed = Mockito.mock(CollectionRoutingMap.class);
        Mockito.when(cached.getRangeByEffectivePartitionKey(Mockito.anyString())).thenReturn(staleParent);
        Mockito.when(cached.tryGetRangeByPartitionKeyRangeId("0")).thenReturn(staleParent);
        Mockito.when(refreshed.getRangeByEffectivePartitionKey(Mockito.anyString())).thenReturn(splitChild);
        Mockito.when(refreshed.tryGetRangeByPartitionKeyRangeId("1")).thenReturn(splitChild);

        RxClientCollectionCache collectionCache = Mockito.mock(RxClientCollectionCache.class);
        RxPartitionKeyRangeCache rangeCache = Mockito.mock(RxPartitionKeyRangeCache.class);
        Mockito.when(collectionCache.resolveCollectionAsync(Mockito.any(), Mockito.any()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(collection)));
        Mockito.when(rangeCache.tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.isNull(), Mockito.eq(false), Mockito.any()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(cached)));
        Mockito.when(rangeCache.tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.eq(cached), Mockito.eq(true), Mockito.any()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(refreshed)));
        storeModel.setCollectionCache(collectionCache);
        storeModel.setPartitionKeyRangeCache(rangeCache);

        String originalToken = "1:1#10#1=10,2:1#20#1=20";
        RxDocumentServiceRequest request = RxDocumentServiceRequest.createFromName(
            clientContext, OperationType.Read, "/dbs/db/colls/col/docs/doc1", ResourceType.Document);
        request.setResponseTimeout(Duration.ofMillis(TIMEOUT));
        request.setPartitionKeyInternal(PartitionKeyInternal.fromObjectArray(Collections.singletonList("pkVal"), true));
        request.getHeaders().put(HttpConstants.HttpHeaders.SESSION_TOKEN, originalToken);

        storeModel.performRequestInternal(request, URI.create("https://localhost/dbs/db/colls/col/docs/doc1")).block();

        Mockito.verify(rangeCache, Mockito.times(1)).tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.isNull(), Mockito.eq(false), Mockito.any());
        Mockito.verify(rangeCache, Mockito.times(1)).tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.eq(cached), Mockito.eq(true), Mockito.any());
        Mockito.verifyNoMoreInteractions(rangeCache);
        assertThat(sentRequest.get().headers().value(HttpConstants.HttpHeaders.SESSION_TOKEN))
            .isEqualTo("1:1#10#1=10");
        assertThat(request.getHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN)).isEqualTo(originalToken);
        assertThat(request.requestContext.resolvedPartitionKeyRange).isSameAs(splitChild);
        assertThat(request.requestContext.getSessionTokenEvaluationResults()).isEmpty();
    }

    @DataProvider(name = "parentOnlyCompoundTokens")
    public Object[][] parentOnlyCompoundTokens() {
        return new Object[][] {
            {"0:1#10#1=10,9:1#20#1=20", "1:1#10#1=10", "1#10#1=10"},
            {"0:1#1000000#1=1000000,9:1#20#1=20", "1:1#1000000#1=1000000", "1#1000000#1=1000000"}
        };
    }

    @Test(groups = "unit", dataProvider = "parentOnlyCompoundTokens")
    public void compoundSessionTokenParentOnlyPreservedAfterOneRefresh(
        String originalToken, String expectedWireToken, String expectedParsedToken) throws Exception {

        DiagnosticsClientContext clientContext = mockDiagnosticsClientContext();
        AtomicReference<HttpRequest> sentRequest = new AtomicReference<>();
        HttpClient httpClient = mockCapturingHttpClient(sentRequest);
        RxGatewayStoreModel storeModel = createGatewayModelWithHttpClient(
            clientContext, httpClient, Mockito.mock(ISessionContainer.class));

        PartitionKeyDefinition definition = new PartitionKeyDefinition();
        definition.setPaths(Collections.singletonList("/pk"));
        DocumentCollection collection = new DocumentCollection();
        collection.setResourceId("ccZ1ANCszwk=");
        collection.setPartitionKey(definition);

        PartitionKeyRange child = new PartitionKeyRange("1", "", "05C1D0", Collections.singletonList("0"));
        CollectionRoutingMap cached = Mockito.mock(CollectionRoutingMap.class);
        CollectionRoutingMap refreshed = Mockito.mock(CollectionRoutingMap.class);
        Mockito.when(cached.getRangeByPartitionKeyRangeId("1")).thenReturn(child);
        Mockito.when(cached.tryGetRangeByPartitionKeyRangeId("1")).thenReturn(child);
        Mockito.when(refreshed.getRangeByPartitionKeyRangeId("1")).thenReturn(child);
        Mockito.when(refreshed.tryGetRangeByPartitionKeyRangeId("1")).thenReturn(child);

        RxClientCollectionCache collectionCache = Mockito.mock(RxClientCollectionCache.class);
        RxPartitionKeyRangeCache rangeCache = Mockito.mock(RxPartitionKeyRangeCache.class);
        Mockito.when(collectionCache.resolveCollectionAsync(Mockito.any(), Mockito.any()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(collection)));
        Mockito.when(rangeCache.tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.isNull(), Mockito.eq(false), Mockito.any()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(cached)));
        Mockito.when(rangeCache.tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.eq(cached), Mockito.eq(true), Mockito.any()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(refreshed)));
        storeModel.setCollectionCache(collectionCache);
        storeModel.setPartitionKeyRangeCache(rangeCache);

        RxDocumentServiceRequest request = RxDocumentServiceRequest.createFromName(
            clientContext, OperationType.Read, "/dbs/db/colls/col/docs/doc1", ResourceType.Document);
        request.setResponseTimeout(Duration.ofMillis(TIMEOUT));
        request.setPartitionKeyRangeIdentity(new PartitionKeyRangeIdentity("1"));
        request.getHeaders().put(HttpConstants.HttpHeaders.SESSION_TOKEN, originalToken);

        storeModel.performRequestInternal(request, URI.create("https://localhost/dbs/db/colls/col/docs/doc1")).block();

        Mockito.verify(rangeCache, Mockito.times(1)).tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.isNull(), Mockito.eq(false), Mockito.any());
        Mockito.verify(rangeCache, Mockito.times(1)).tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.eq(cached), Mockito.eq(true), Mockito.any());
        Mockito.verifyNoMoreInteractions(rangeCache);
        assertThat(sentRequest.get().headers().value(HttpConstants.HttpHeaders.SESSION_TOKEN))
            .isEqualTo(expectedWireToken);
        assertThat(request.getHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN)).isEqualTo(originalToken);
        assertThat(request.requestContext.resolvedPartitionKeyRange).isSameAs(child);
        assertThat(request.requestContext.sessionToken).isEqualTo(SessionTokenHelper.parse(expectedParsedToken));
        assertThat(request.requestContext.getSessionTokenEvaluationResults()).isEmpty();
    }

    @Test(groups = "unit")
    public void compoundSessionTokenStaleIntermediateRangeRefreshesInsteadOfUsingParent() throws Exception {
        DiagnosticsClientContext clientContext = mockDiagnosticsClientContext();
        AtomicReference<HttpRequest> sentRequest = new AtomicReference<>();
        HttpClient httpClient = mockCapturingHttpClient(sentRequest);
        RxGatewayStoreModel storeModel = createGatewayModelWithHttpClient(
            clientContext, httpClient, Mockito.mock(ISessionContainer.class));

        PartitionKeyDefinition definition = new PartitionKeyDefinition();
        definition.setPaths(Collections.singletonList("/pk"));
        DocumentCollection collection = new DocumentCollection();
        collection.setResourceId("ccZ1ANCszwk=");
        collection.setPartitionKey(definition);

        PartitionKeyRange staleIntermediate = new PartitionKeyRange("1", "", "05C1D0", Collections.singletonList("0"));
        PartitionKeyRange grandchild = new PartitionKeyRange("3", "", "05C1B0", Arrays.asList("0", "1"));
        CollectionRoutingMap cached = Mockito.mock(CollectionRoutingMap.class);
        CollectionRoutingMap refreshed = Mockito.mock(CollectionRoutingMap.class);
        Mockito.when(cached.getRangeByEffectivePartitionKey(Mockito.anyString())).thenReturn(staleIntermediate);
        Mockito.when(cached.tryGetRangeByPartitionKeyRangeId("1")).thenReturn(staleIntermediate);
        Mockito.when(refreshed.getRangeByEffectivePartitionKey(Mockito.anyString())).thenReturn(grandchild);
        Mockito.when(refreshed.tryGetRangeByPartitionKeyRangeId("3")).thenReturn(grandchild);

        RxClientCollectionCache collectionCache = Mockito.mock(RxClientCollectionCache.class);
        RxPartitionKeyRangeCache rangeCache = Mockito.mock(RxPartitionKeyRangeCache.class);
        Mockito.when(collectionCache.resolveCollectionAsync(Mockito.any(), Mockito.any()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(collection)));
        Mockito.when(rangeCache.tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.isNull(), Mockito.eq(false), Mockito.any()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(cached)));
        Mockito.when(rangeCache.tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.eq(cached), Mockito.eq(true), Mockito.any()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(refreshed)));
        storeModel.setCollectionCache(collectionCache);
        storeModel.setPartitionKeyRangeCache(rangeCache);

        String originalToken = "0:1#10#1=10,3:1#50#1=50";
        RxDocumentServiceRequest request = RxDocumentServiceRequest.createFromName(
            clientContext, OperationType.Read, "/dbs/db/colls/col/docs/doc1", ResourceType.Document);
        request.setResponseTimeout(Duration.ofMillis(TIMEOUT));
        request.setPartitionKeyInternal(PartitionKeyInternal.fromObjectArray(Collections.singletonList("pkVal"), true));
        request.getHeaders().put(HttpConstants.HttpHeaders.SESSION_TOKEN, originalToken);

        storeModel.performRequestInternal(request, URI.create("https://localhost/dbs/db/colls/col/docs/doc1")).block();

        Mockito.verify(rangeCache, Mockito.times(1)).tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.isNull(), Mockito.eq(false), Mockito.any());
        Mockito.verify(rangeCache, Mockito.times(1)).tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.eq(cached), Mockito.eq(true), Mockito.any());
        Mockito.verifyNoMoreInteractions(rangeCache);
        assertThat(sentRequest.get().headers().value(HttpConstants.HttpHeaders.SESSION_TOKEN))
            .isEqualTo("3:1#50#1=50");
        assertThat(request.getHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN)).isEqualTo(originalToken);
        assertThat(request.requestContext.resolvedPartitionKeyRange).isSameAs(grandchild);
        assertThat(request.requestContext.sessionToken).isEqualTo(SessionTokenHelper.parse("1#50#1=50"));
        assertThat(request.requestContext.getSessionTokenEvaluationResults()).isEmpty();
    }

    @DataProvider(name = "mergedCompoundTokens")
    public Object[][] mergedCompoundTokens() {
        return new Object[][] {
            // description, token, targetId, parentId, expectedWireToken, expectRefresh
            {"semicolon delimited", "0:1#10#1=10;1:1#20#1=20", "1", null, "1:1#20#1=20", false},
            {"duplicate target merged", "0:1#10#1=10,0:1#25#1=25", "0", null, "0:1#25#1=25", false},
            {"child and higher parent merged on pass 1", "0:1#100#1=100,1:1#50#1=50", "1", "0", "1:1#100#1=100", false},
            {"duplicate parent merged on pass 2", "0:1#10#1=10,0:1#30#1=30", "1", "0", "1:1#30#1=30", true}
        };
    }

    @Test(groups = "unit", dataProvider = "mergedCompoundTokens")
    public void compoundSessionTokenMergesDuplicatesParentsAndSemicolons(
        String description,
        String originalToken,
        String targetId,
        String parentId,
        String expectedWireToken,
        boolean expectRefresh) throws Exception {

        DiagnosticsClientContext clientContext = mockDiagnosticsClientContext();
        AtomicReference<HttpRequest> sentRequest = new AtomicReference<>();
        HttpClient httpClient = mockCapturingHttpClient(sentRequest);
        RxGatewayStoreModel storeModel = createGatewayModelWithHttpClient(
            clientContext, httpClient, Mockito.mock(ISessionContainer.class));

        PartitionKeyDefinition definition = new PartitionKeyDefinition();
        definition.setPaths(Collections.singletonList("/pk"));
        DocumentCollection collection = new DocumentCollection();
        collection.setResourceId("ccZ1ANCszwk=");
        collection.setPartitionKey(definition);

        PartitionKeyRange target = new PartitionKeyRange(
            targetId, "", "FF", parentId == null ? null : Collections.singletonList(parentId));
        CollectionRoutingMap cached = Mockito.mock(CollectionRoutingMap.class);
        CollectionRoutingMap refreshed = Mockito.mock(CollectionRoutingMap.class);
        Mockito.when(cached.getRangeByPartitionKeyRangeId(targetId)).thenReturn(target);
        Mockito.when(cached.tryGetRangeByPartitionKeyRangeId(targetId)).thenReturn(target);
        Mockito.when(refreshed.getRangeByPartitionKeyRangeId(targetId)).thenReturn(target);
        Mockito.when(refreshed.tryGetRangeByPartitionKeyRangeId(targetId)).thenReturn(target);

        RxClientCollectionCache collectionCache = Mockito.mock(RxClientCollectionCache.class);
        RxPartitionKeyRangeCache rangeCache = Mockito.mock(RxPartitionKeyRangeCache.class);
        Mockito.when(collectionCache.resolveCollectionAsync(Mockito.any(), Mockito.any()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(collection)));
        Mockito.when(rangeCache.tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.isNull(), Mockito.eq(false), Mockito.any()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(cached)));
        Mockito.when(rangeCache.tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.eq(cached), Mockito.eq(true), Mockito.any()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(refreshed)));
        storeModel.setCollectionCache(collectionCache);
        storeModel.setPartitionKeyRangeCache(rangeCache);

        RxDocumentServiceRequest request = RxDocumentServiceRequest.createFromName(
            clientContext, OperationType.Read, "/dbs/db/colls/col/docs/doc1", ResourceType.Document);
        request.setResponseTimeout(Duration.ofMillis(TIMEOUT));
        request.setPartitionKeyRangeIdentity(new PartitionKeyRangeIdentity(targetId));
        request.getHeaders().put(HttpConstants.HttpHeaders.SESSION_TOKEN, originalToken);

        storeModel.performRequestInternal(request, URI.create("https://localhost/dbs/db/colls/col/docs/doc1")).block();

        assertThat(sentRequest.get().headers().value(HttpConstants.HttpHeaders.SESSION_TOKEN))
            .as(description)
            .isEqualTo(expectedWireToken);
        assertThat(request.getHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN))
            .as(description)
            .isEqualTo(originalToken);
        assertThat(request.requestContext.getSessionTokenEvaluationResults()).as(description).isEmpty();
        Mockito.verify(rangeCache, Mockito.times(expectRefresh ? 1 : 0)).tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.eq(cached), Mockito.eq(true), Mockito.any());
    }

    @DataProvider(name = "nullMetadataLookupCases")
    public Object[][] nullMetadataLookupCases() {
        return new Object[][] {
            {"null collection value", true, false, false, IllegalStateException.class},
            {"null cached routing map", false, true, false, CollectionRoutingMapNotFoundException.class},
            {"null refreshed routing map", false, false, true, CollectionRoutingMapNotFoundException.class}
        };
    }

    @Test(groups = "unit", dataProvider = "nullMetadataLookupCases")
    public void compoundSessionTokenNullMetadataHolderFailsFastWithoutHttpSend(
        String description,
        boolean nullCollection,
        boolean nullCachedMap,
        boolean nullRefreshedMap,
        Class<? extends Throwable> expectedError) throws Exception {

        DiagnosticsClientContext clientContext = mockDiagnosticsClientContext();
        HttpClient httpClient = Mockito.mock(HttpClient.class);
        RxGatewayStoreModel storeModel = createGatewayModelWithHttpClient(
            clientContext, httpClient, Mockito.mock(ISessionContainer.class));

        PartitionKeyDefinition definition = new PartitionKeyDefinition();
        definition.setPaths(Collections.singletonList("/pk"));
        DocumentCollection collection = new DocumentCollection();
        collection.setResourceId("ccZ1ANCszwk=");
        collection.setPartitionKey(definition);

        CollectionRoutingMap cached = Mockito.mock(CollectionRoutingMap.class);
        RxClientCollectionCache collectionCache = Mockito.mock(RxClientCollectionCache.class);
        RxPartitionKeyRangeCache rangeCache = Mockito.mock(RxPartitionKeyRangeCache.class);
        Mockito.when(collectionCache.resolveCollectionAsync(Mockito.any(), Mockito.any()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(nullCollection ? null : collection)));
        Mockito.when(rangeCache.tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.isNull(), Mockito.eq(false), Mockito.any()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(nullCachedMap ? null : cached)));
        Mockito.when(rangeCache.tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.eq(cached), Mockito.eq(true), Mockito.any()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(nullRefreshedMap ? null : cached)));
        storeModel.setCollectionCache(collectionCache);
        storeModel.setPartitionKeyRangeCache(rangeCache);

        String originalToken = "8:1#10#1=10,9:1#20#1=20";
        RxDocumentServiceRequest request = RxDocumentServiceRequest.createFromName(
            clientContext, OperationType.Read, "/dbs/db/colls/col/docs/doc1", ResourceType.Document);
        request.setResponseTimeout(Duration.ofMillis(TIMEOUT));
        request.setPartitionKeyRangeIdentity(new PartitionKeyRangeIdentity("0"));
        request.getHeaders().put(HttpConstants.HttpHeaders.SESSION_TOKEN, originalToken);

        StepVerifier.create(
                storeModel.performRequestInternal(request, URI.create("https://localhost/dbs/db/colls/col/docs/doc1")))
            .expectError(expectedError)
            .verify(Duration.ofMillis(TIMEOUT));

        Mockito.verify(httpClient, Mockito.never()).send(any(), any());
        assertThat(request.getHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN))
            .as(description)
            .isEqualTo(originalToken);
    }

    @Test(groups = "unit")
    public void compoundSessionTokenParentBarrierFailsFastWhenRefreshReturnsNullRoutingMap() throws Exception {
        DiagnosticsClientContext clientContext = mockDiagnosticsClientContext();
        HttpClient httpClient = Mockito.mock(HttpClient.class);
        RxGatewayStoreModel storeModel = createGatewayModelWithHttpClient(
            clientContext, httpClient, Mockito.mock(ISessionContainer.class));

        PartitionKeyDefinition definition = new PartitionKeyDefinition();
        definition.setPaths(Collections.singletonList("/pk"));
        DocumentCollection collection = new DocumentCollection();
        collection.setResourceId("ccZ1ANCszwk=");
        collection.setPartitionKey(definition);

        PartitionKeyRange child = new PartitionKeyRange("1", "", "05C1D0", Collections.singletonList("0"));
        CollectionRoutingMap cached = Mockito.mock(CollectionRoutingMap.class);
        Mockito.when(cached.getRangeByPartitionKeyRangeId("1")).thenReturn(child);
        Mockito.when(cached.tryGetRangeByPartitionKeyRangeId("1")).thenReturn(child);

        RxClientCollectionCache collectionCache = Mockito.mock(RxClientCollectionCache.class);
        RxPartitionKeyRangeCache rangeCache = Mockito.mock(RxPartitionKeyRangeCache.class);
        Mockito.when(collectionCache.resolveCollectionAsync(Mockito.any(), Mockito.any()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(collection)));
        Mockito.when(rangeCache.tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.isNull(), Mockito.eq(false), Mockito.any()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(cached)));
        Mockito.when(rangeCache.tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.eq(cached), Mockito.eq(true), Mockito.any()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(null)));
        storeModel.setCollectionCache(collectionCache);
        storeModel.setPartitionKeyRangeCache(rangeCache);

        String originalToken = "0:1#1000000#1=1000000,9:1#20#1=20";
        RxDocumentServiceRequest request = RxDocumentServiceRequest.createFromName(
            clientContext, OperationType.Read, "/dbs/db/colls/col/docs/doc1", ResourceType.Document);
        request.setResponseTimeout(Duration.ofMillis(TIMEOUT));
        request.setPartitionKeyRangeIdentity(new PartitionKeyRangeIdentity("1"));
        request.getHeaders().put(HttpConstants.HttpHeaders.SESSION_TOKEN, originalToken);

        StepVerifier.create(
                storeModel.performRequestInternal(request, URI.create("https://localhost/dbs/db/colls/col/docs/doc1")))
            .expectError(CollectionRoutingMapNotFoundException.class)
            .verify(Duration.ofMillis(TIMEOUT));

        Mockito.verify(rangeCache, Mockito.times(1)).tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.isNull(), Mockito.eq(false), Mockito.any());
        Mockito.verify(rangeCache, Mockito.times(1)).tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.eq(cached), Mockito.eq(true), Mockito.any());
        Mockito.verify(httpClient, Mockito.never()).send(any(), any());
        assertThat(request.getHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN)).isEqualTo(originalToken);
    }

    @Test(groups = "unit")
    public void compoundSessionTokenCacheExceptionStillPropagates() throws Exception {
        DiagnosticsClientContext clientContext = mockDiagnosticsClientContext();
        HttpClient httpClient = Mockito.mock(HttpClient.class);
        RxGatewayStoreModel storeModel = createGatewayModelWithHttpClient(
            clientContext, httpClient, Mockito.mock(ISessionContainer.class));

        RxClientCollectionCache collectionCache = Mockito.mock(RxClientCollectionCache.class);
        RxPartitionKeyRangeCache rangeCache = Mockito.mock(RxPartitionKeyRangeCache.class);
        Mockito.when(collectionCache.resolveCollectionAsync(Mockito.any(), Mockito.any()))
            .thenReturn(Mono.error(new IllegalStateException("cache failure")));
        storeModel.setCollectionCache(collectionCache);
        storeModel.setPartitionKeyRangeCache(rangeCache);

        RxDocumentServiceRequest request = RxDocumentServiceRequest.createFromName(
            clientContext, OperationType.Read, "/dbs/db/colls/col/docs/doc1", ResourceType.Document);
        request.setResponseTimeout(Duration.ofMillis(TIMEOUT));
        request.getHeaders().put(HttpConstants.HttpHeaders.SESSION_TOKEN, "0:1#10#1=10,1:1#20#1=20");

        StepVerifier.create(
                storeModel.performRequestInternal(request, URI.create("https://localhost/dbs/db/colls/col/docs/doc1")))
            .expectErrorMessage("cache failure")
            .verify(Duration.ofMillis(TIMEOUT));
        Mockito.verify(httpClient, Mockito.never()).send(any(), any());
    }

    @DataProvider(name = "unscopableCompoundCases")
    public Object[][] unscopableCompoundCases() {
        return new Object[][] {
            // description, token, targetId, parentId, hasTargetInMap, setIdentity
            {"unrelated ranges only", "8:1#10#1=10,9:1#20#1=20", "0", null, true, true},
            {"unrelated ranges with parent", "8:1#10#1=10,9:1#20#1=20", "1", "0", true, true},
            {"missing target in request", "0:1#10#1=10,1:1#20#1=20", "0", null, true, false},
            {"missing target in routing map", "0:1#10#1=10,1:1#20#1=20", "0", null, false, true}
        };
    }

    @Test(groups = "unit", dataProvider = "unscopableCompoundCases")
    public void compoundSessionTokenUnmatchedOmitsWireHeaderAndRecordsEvaluation(
        String description,
        String originalToken,
        String targetId,
        String parentId,
        boolean hasTargetInMap,
        boolean setIdentity) throws Exception {

        DiagnosticsClientContext clientContext = mockDiagnosticsClientContext();
        AtomicReference<HttpRequest> sentRequest = new AtomicReference<>();
        HttpClient httpClient = mockCapturingHttpClient(sentRequest);
        RxGatewayStoreModel storeModel = createGatewayModelWithHttpClient(clientContext, httpClient, Mockito.mock(ISessionContainer.class));

        PartitionKeyDefinition definition = new PartitionKeyDefinition();
        definition.setPaths(Collections.singletonList("/pk"));
        DocumentCollection collection = new DocumentCollection();
        collection.setResourceId("ccZ1ANCszwk=");
        collection.setPartitionKey(definition);

        PartitionKeyRange target = new PartitionKeyRange(
            targetId, "", "FF", parentId == null ? null : Collections.singletonList(parentId));
        CollectionRoutingMap cached = Mockito.mock(CollectionRoutingMap.class);
        CollectionRoutingMap refreshed = Mockito.mock(CollectionRoutingMap.class);
        if (hasTargetInMap) {
            Mockito.when(cached.getRangeByPartitionKeyRangeId(targetId)).thenReturn(target);
            Mockito.when(cached.tryGetRangeByPartitionKeyRangeId(targetId)).thenReturn(target);
            Mockito.when(refreshed.getRangeByPartitionKeyRangeId(targetId)).thenReturn(target);
            Mockito.when(refreshed.tryGetRangeByPartitionKeyRangeId(targetId)).thenReturn(target);
        }

        RxClientCollectionCache collectionCache = Mockito.mock(RxClientCollectionCache.class);
        RxPartitionKeyRangeCache rangeCache = Mockito.mock(RxPartitionKeyRangeCache.class);
        Mockito.when(collectionCache.resolveCollectionAsync(Mockito.any(), Mockito.any()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(collection)));
        Mockito.when(rangeCache.tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.isNull(), Mockito.eq(false), Mockito.any()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(cached)));
        Mockito.when(rangeCache.tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.eq(cached), Mockito.eq(true), Mockito.any()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(refreshed)));
        storeModel.setCollectionCache(collectionCache);
        storeModel.setPartitionKeyRangeCache(rangeCache);

        RxDocumentServiceRequest request = RxDocumentServiceRequest.createFromName(
            clientContext, OperationType.Read, "/dbs/db/colls/col/docs/doc1", ResourceType.Document);
        request.setResponseTimeout(Duration.ofMillis(TIMEOUT));
        request.requestContext.resolvedCollectionRid = collection.getResourceId();
        request.requestContext.sessionToken = SessionTokenHelper.parse("1#99#1=99");
        if (setIdentity) {
            request.setPartitionKeyRangeIdentity(new PartitionKeyRangeIdentity(targetId));
        }
        request.getHeaders().put(HttpConstants.HttpHeaders.SESSION_TOKEN, originalToken);

        storeModel.performRequestInternal(request, URI.create("https://localhost/dbs/db/colls/col/docs/doc1")).block();

        assertThat(sentRequest.get()).as(description).isNotNull();
        assertThat(sentRequest.get().headers().value(HttpConstants.HttpHeaders.SESSION_TOKEN))
            .as(description)
            .isNull();
        assertThat(request.getHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN))
            .as(description)
            .isEqualTo(originalToken);
        assertThat(request.requestContext.sessionToken).as(description).isNull();
        assertThat(request.requestContext.getSessionTokenEvaluationResults())
            .as(description)
            .hasSize(1)
            .allSatisfy(entry -> assertThat(entry).contains(originalToken, "could not be evaluated"));
        Mockito.verify(rangeCache, Mockito.times(1)).tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.eq(cached), Mockito.eq(true), Mockito.any());
    }

    @DataProvider(name = "malformedCompoundTokens")
    public Object[][] malformedCompoundTokens() {
        return new Object[][] {
            {"0:1#10#1=10,malformed"},
            {"0:1#10#1=10,9:not-a-vector"},
            {"0:not-a-vector,1:1#20#1=20"},
            {"0:1#10#1=10,0:1#20#1=20,9:not-a-vector"},
            {"malformed,0:1#10#1=10"}
        };
    }

    @Test(groups = "unit", dataProvider = "malformedCompoundTokens")
    public void compoundSessionTokenMalformedSegmentThrowsBeforeHttpSend(String malformedToken) throws Exception {
        DiagnosticsClientContext clientContext = mockDiagnosticsClientContext();
        HttpClient httpClient = Mockito.mock(HttpClient.class);
        RxGatewayStoreModel storeModel = createGatewayModelWithHttpClient(clientContext, httpClient, Mockito.mock(ISessionContainer.class));

        PartitionKeyDefinition definition = new PartitionKeyDefinition();
        definition.setPaths(Collections.singletonList("/pk"));
        DocumentCollection collection = new DocumentCollection();
        collection.setResourceId("ccZ1ANCszwk=");
        collection.setPartitionKey(definition);

        PartitionKeyRange range0 = new PartitionKeyRange("0", "", "FF");
        CollectionRoutingMap routingMap = Mockito.mock(CollectionRoutingMap.class);
        Mockito.when(routingMap.getRangeByPartitionKeyRangeId("0")).thenReturn(range0);
        Mockito.when(routingMap.tryGetRangeByPartitionKeyRangeId("0")).thenReturn(range0);

        RxClientCollectionCache collectionCache = Mockito.mock(RxClientCollectionCache.class);
        RxPartitionKeyRangeCache rangeCache = Mockito.mock(RxPartitionKeyRangeCache.class);
        Mockito.when(collectionCache.resolveCollectionAsync(Mockito.any(), Mockito.any()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(collection)));
        Mockito.when(rangeCache.tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.isNull(), Mockito.eq(false), Mockito.any()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(routingMap)));
        storeModel.setCollectionCache(collectionCache);
        storeModel.setPartitionKeyRangeCache(rangeCache);

        RxDocumentServiceRequest request = RxDocumentServiceRequest.createFromName(
            clientContext, OperationType.Read, "/dbs/db/colls/col/docs/doc1", ResourceType.Document);
        request.setResponseTimeout(Duration.ofMillis(TIMEOUT));
        request.setPartitionKeyRangeIdentity(new PartitionKeyRangeIdentity("0"));
        request.getHeaders().put(HttpConstants.HttpHeaders.SESSION_TOKEN, malformedToken);

        StepVerifier.create(
                storeModel.performRequestInternal(request, URI.create("https://localhost/dbs/db/colls/col/docs/doc1")))
            .expectErrorSatisfies(error -> {
                assertThat(error).isInstanceOf(BadRequestException.class);
                assertThat(((CosmosException) error).getStatusCode()).isEqualTo(HttpConstants.StatusCodes.BADREQUEST);
            })
            .verify(Duration.ofMillis(TIMEOUT));

        Mockito.verify(httpClient, Mockito.never()).send(any(), any());
        assertThat(request.getHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN)).isEqualTo(malformedToken);
    }

    @Test(groups = "unit")
    public void compoundSessionTokenPreservedAcrossRetriesAndAvailabilityHedgeClones() throws Exception {
        DiagnosticsClientContext clientContext = mockDiagnosticsClientContext();
        List<HttpRequest> sentRequests = new ArrayList<>();
        HttpClient httpClient = Mockito.mock(HttpClient.class);
        Mockito.doAnswer(invocation -> {
            HttpRequest req = invocation.getArgument(0);
            sentRequests.add(req);
            HttpResponse response = new HttpResponse() {
                @Override public int statusCode() { return 200; }
                @Override public String headerValue(String name) { return null; }
                @Override public HttpHeaders headers() { return new HttpHeaders(); }
                @Override public Mono<ByteBuf> body() { return Mono.just(Unpooled.EMPTY_BUFFER); }
                @Override public Mono<String> bodyAsString() { return Mono.just(""); }
                @Override public void close() {}
            };
            response.withRequest(req);
            return Mono.just(response);
        }).when(httpClient).send(any(HttpRequest.class), any(Duration.class));

        RxGatewayStoreModel storeModel = createGatewayModelWithHttpClient(clientContext, httpClient, Mockito.mock(ISessionContainer.class));

        PartitionKeyDefinition definition = new PartitionKeyDefinition();
        definition.setPaths(Collections.singletonList("/pk"));
        DocumentCollection collection = new DocumentCollection();
        collection.setResourceId("ccZ1ANCszwk=");
        collection.setPartitionKey(definition);

        PartitionKeyRange parentRange = new PartitionKeyRange("0", "", "FF");
        PartitionKeyRange childRange = new PartitionKeyRange("1", "", "05C1D0", Collections.singletonList("0"));
        CollectionRoutingMap mapBeforeSplit = Mockito.mock(CollectionRoutingMap.class);
        CollectionRoutingMap mapAfterSplit = Mockito.mock(CollectionRoutingMap.class);
        Mockito.when(mapBeforeSplit.getRangeByEffectivePartitionKey(Mockito.anyString())).thenReturn(parentRange);
        Mockito.when(mapBeforeSplit.tryGetRangeByPartitionKeyRangeId("0")).thenReturn(parentRange);
        Mockito.when(mapAfterSplit.getRangeByEffectivePartitionKey(Mockito.anyString())).thenReturn(childRange);
        Mockito.when(mapAfterSplit.tryGetRangeByPartitionKeyRangeId("1")).thenReturn(childRange);

        AtomicReference<CollectionRoutingMap> activeMap = new AtomicReference<>(mapBeforeSplit);
        RxClientCollectionCache collectionCache = Mockito.mock(RxClientCollectionCache.class);
        RxPartitionKeyRangeCache rangeCache = Mockito.mock(RxPartitionKeyRangeCache.class);
        Mockito.when(collectionCache.resolveCollectionAsync(Mockito.any(), Mockito.any()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(collection)));
        Mockito.when(rangeCache.tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.isNull(), Mockito.eq(false), Mockito.any()))
            .thenAnswer(inv -> Mono.just(new Utils.ValueHolder<>(activeMap.get())));
        storeModel.setCollectionCache(collectionCache);
        storeModel.setPartitionKeyRangeCache(rangeCache);

        String originalToken = "0:1#10#1=10,1:1#20#1=20";
        RxDocumentServiceRequest primary = RxDocumentServiceRequest.createFromName(
            clientContext, OperationType.Read, "/dbs/db/colls/col/docs/doc1", ResourceType.Document);
        primary.setResponseTimeout(Duration.ofMillis(TIMEOUT));
        primary.setPartitionKeyInternal(PartitionKeyInternal.fromObjectArray(Collections.singletonList("pkVal"), true));
        primary.getHeaders().put(HttpConstants.HttpHeaders.SESSION_TOKEN, originalToken);

        URI uri = URI.create("https://localhost/dbs/db/colls/col/docs/doc1");

        // Attempt 1 (pre-split): scopes to range 0
        storeModel.performRequestInternal(primary, uri).block();
        // Hedge clone created from primary after attempt 1
        RxDocumentServiceRequest hedgeClone = primary.clone();

        // Simulate routing map update after split before retry + hedge attempt
        activeMap.set(mapAfterSplit);
        storeModel.performRequestInternal(primary, uri).block();
        storeModel.performRequestInternal(hedgeClone, uri).block();

        assertThat(sentRequests).hasSize(3);
        assertThat(sentRequests.get(0).headers().value(HttpConstants.HttpHeaders.SESSION_TOKEN))
            .isEqualTo("0:1#10#1=10");
        assertThat(sentRequests.get(1).headers().value(HttpConstants.HttpHeaders.SESSION_TOKEN))
            .isEqualTo("1:1#20#1=20");
        assertThat(sentRequests.get(2).headers().value(HttpConstants.HttpHeaders.SESSION_TOKEN))
            .isEqualTo("1:1#20#1=20");
        assertThat(primary.getHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN)).isEqualTo(originalToken);
        assertThat(hedgeClone.getHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN)).isEqualTo(originalToken);
    }

    @Test(groups = "unit")
    public void applySessionTokenHandlesSingleRangeEpkAndPartialHpkWithoutGlobalFallback() throws Exception {
        DiagnosticsClientContext clientContext = mockDiagnosticsClientContext();
        AtomicReference<HttpRequest> sentRequest = new AtomicReference<>();
        HttpClient httpClient = mockCapturingHttpClient(sentRequest);
        ISessionContainer sessionContainer = Mockito.mock(ISessionContainer.class);
        ISessionToken localToken = SessionTokenHelper.parse("1#25#1=25");
        Mockito.when(sessionContainer.resolvePartitionLocalSessionToken(any(), Mockito.eq("1")))
            .thenReturn(localToken);
        Mockito.when(sessionContainer.resolveGlobalSessionToken(any()))
            .thenReturn("0:1#10#1=10,1:1#25#1=25");

        RxGatewayStoreModel storeModel = createGatewayModelWithHttpClient(clientContext, httpClient, sessionContainer);

        PartitionKeyDefinition definition = new PartitionKeyDefinition();
        definition.setKind(PartitionKind.MULTI_HASH);
        definition.setPaths(Arrays.asList("/tenantId", "/userId"));
        DocumentCollection collection = new DocumentCollection();
        collection.setResourceId("ccZ1ANCszwk=");
        collection.setPartitionKey(definition);

        PartitionKeyRange range0 = new PartitionKeyRange("0", "", "05C1D0");
        PartitionKeyRange range1 = new PartitionKeyRange("1", "05C1D0", "FF");
        CollectionRoutingMap routingMap = Mockito.mock(CollectionRoutingMap.class);
        Mockito.when(routingMap.getOverlappingRanges(new Range<>("05C1D8", "05C1DC", true, false)))
            .thenReturn(Collections.singletonList(range1));
        Mockito.when(routingMap.getOverlappingRanges(new Range<>("", "FF", true, false)))
            .thenReturn(Arrays.asList(range0, range1));

        RxClientCollectionCache collectionCache = Mockito.mock(RxClientCollectionCache.class);
        RxPartitionKeyRangeCache rangeCache = Mockito.mock(RxPartitionKeyRangeCache.class);
        Mockito.when(collectionCache.resolveCollectionAsync(Mockito.any(), Mockito.any()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(collection)));
        Mockito.when(rangeCache.tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.isNull(), Mockito.isNull()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(routingMap)));
        Mockito.when(rangeCache.tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.isNull(), Mockito.eq(false), Mockito.any()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(routingMap)));
        Mockito.when(rangeCache.tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.eq(routingMap), Mockito.eq(true), Mockito.any()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(routingMap)));
        storeModel.setCollectionCache(collectionCache);
        storeModel.setPartitionKeyRangeCache(rangeCache);

        // Case 1: Single-range EPK + partial HPK resolves partition-local session token without global fallback.
        RxDocumentServiceRequest singleRangeReq = RxDocumentServiceRequest.createFromName(
            clientContext, OperationType.Query, "/dbs/db/colls/col/docs", ResourceType.Document);
        singleRangeReq.setResponseTimeout(Duration.ofMillis(TIMEOUT));
        singleRangeReq.setPartitionKeyInternal(
            PartitionKeyInternal.fromObjectArray(Collections.singletonList("tenant-0"), true));
        singleRangeReq.getHeaders().put(HttpConstants.HttpHeaders.READ_FEED_KEY_TYPE, "effectivepartitionkeyrange");
        singleRangeReq.getHeaders().put(HttpConstants.HttpHeaders.START_EPK, "05C1D8");
        singleRangeReq.getHeaders().put(HttpConstants.HttpHeaders.END_EPK, "05C1DC");

        storeModel.processMessage(singleRangeReq).block();

        assertThat(sentRequest.get().headers().value(HttpConstants.HttpHeaders.SESSION_TOKEN))
            .isEqualTo("1:1#25#1=25");
        assertThat(singleRangeReq.getEffectivePartitionKey()).isNull();
        Mockito.verify(routingMap, Mockito.never()).getRangeByEffectivePartitionKey(Mockito.anyString());
        Mockito.verify(sessionContainer, Mockito.never()).resolveGlobalSessionToken(singleRangeReq);

        // Case 2: Multi-range EPK cannot resolve a single partition — omit ambient session token without
        // calling resolveGlobalSessionToken, without forcing a routing-map refresh, and without logging a warning.
        RxDocumentServiceRequest multiRangeReq = RxDocumentServiceRequest.createFromName(
            clientContext, OperationType.Query, "/dbs/db/colls/col/docs", ResourceType.Document);
        multiRangeReq.setResponseTimeout(Duration.ofMillis(TIMEOUT));
        multiRangeReq.setPartitionKeyInternal(
            PartitionKeyInternal.fromObjectArray(Collections.singletonList("tenant-0"), true));
        multiRangeReq.getHeaders().put(HttpConstants.HttpHeaders.READ_FEED_KEY_TYPE, "EffectivePartitionKeyRange");
        multiRangeReq.getHeaders().put(HttpConstants.HttpHeaders.START_EPK, "");
        multiRangeReq.getHeaders().put(HttpConstants.HttpHeaders.END_EPK, "FF");

        storeModel.processMessage(multiRangeReq).block();

        Mockito.verify(sessionContainer, Mockito.never()).resolveGlobalSessionToken(any());
        Mockito.verify(rangeCache, Mockito.never()).tryLookupAsync(
            Mockito.any(), Mockito.anyString(), Mockito.any(), Mockito.eq(true), Mockito.any());
        assertThat(multiRangeReq.getHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN)).isNull();
        assertThat(sentRequest.get().headers().value(HttpConstants.HttpHeaders.SESSION_TOKEN)).isNull();
        assertThat(multiRangeReq.requestContext.getSessionTokenEvaluationResults()).isEmpty();
    }

    @Test(groups = "unit")
    public void applySessionTokenOmitsAmbientTokenWhenCachesOrMetadataAreMissing() throws Exception {
        DiagnosticsClientContext clientContext = mockDiagnosticsClientContext();
        AtomicReference<HttpRequest> sentRequest = new AtomicReference<>();
        HttpClient httpClient = mockCapturingHttpClient(sentRequest);
        ISessionContainer sessionContainer = Mockito.mock(ISessionContainer.class);
        Mockito.when(sessionContainer.resolveGlobalSessionToken(any()))
            .thenReturn("0:1#10#1=10,1:1#25#1=25");

        // 1. Null caches
        RxGatewayStoreModel storeModel = createGatewayModelWithHttpClient(clientContext, httpClient, sessionContainer);
        RxDocumentServiceRequest noCacheReq = RxDocumentServiceRequest.createFromName(
            clientContext, OperationType.Read, "/dbs/db/colls/col/docs/doc1", ResourceType.Document);
        noCacheReq.setResponseTimeout(Duration.ofMillis(TIMEOUT));
        storeModel.processMessage(noCacheReq).block();
        assertThat(sentRequest.get().headers().value(HttpConstants.HttpHeaders.SESSION_TOKEN)).isNull();
        assertThat(noCacheReq.getHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN)).isNull();

        // 2. Empty routing map lookup
        DocumentCollection collection = new DocumentCollection();
        collection.setResourceId("ccZ1ANCszwk=");
        RxClientCollectionCache collectionCache = Mockito.mock(RxClientCollectionCache.class);
        RxPartitionKeyRangeCache rangeCache = Mockito.mock(RxPartitionKeyRangeCache.class);
        Mockito.when(collectionCache.resolveCollectionAsync(Mockito.any(), Mockito.any()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(collection)));
        Mockito.when(rangeCache.tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.isNull(), Mockito.isNull()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(null)));
        storeModel.setCollectionCache(collectionCache);
        storeModel.setPartitionKeyRangeCache(rangeCache);

        RxDocumentServiceRequest nullRoutingMapReq = RxDocumentServiceRequest.createFromName(
            clientContext, OperationType.Read, "/dbs/db/colls/col/docs/doc1", ResourceType.Document);
        nullRoutingMapReq.setResponseTimeout(Duration.ofMillis(TIMEOUT));
        nullRoutingMapReq.getHeaders().put(HttpConstants.HttpHeaders.PARTITION_KEY_RANGE_ID, "0");
        storeModel.processMessage(nullRoutingMapReq).block();
        assertThat(sentRequest.get().headers().value(HttpConstants.HttpHeaders.SESSION_TOKEN)).isNull();
        assertThat(nullRoutingMapReq.getHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN)).isNull();

        Mockito.verify(sessionContainer, Mockito.never()).resolveGlobalSessionToken(any());
    }

    @DataProvider(name = "directPartitionKeyRangeIdHeaders")
    public Object[][] directPartitionKeyRangeIdHeaders() {
        return new Object[][] {
            {"1"},
            {"ccZ1ANCszwk=,1"}
        };
    }

    @Test(groups = "unit", dataProvider = "directPartitionKeyRangeIdHeaders")
    public void compoundSessionTokenResolvesDirectPartitionKeyRangeIdHeader(String headerValue) throws Exception {
        DiagnosticsClientContext clientContext = mockDiagnosticsClientContext();
        AtomicReference<HttpRequest> sentRequest = new AtomicReference<>();
        HttpClient httpClient = mockCapturingHttpClient(sentRequest);
        RxGatewayStoreModel storeModel = createGatewayModelWithHttpClient(
            clientContext, httpClient, Mockito.mock(ISessionContainer.class));

        PartitionKeyDefinition definition = new PartitionKeyDefinition();
        definition.setPaths(Collections.singletonList("/pk"));
        DocumentCollection collection = new DocumentCollection();
        collection.setResourceId("ccZ1ANCszwk=");
        collection.setPartitionKey(definition);

        PartitionKeyRange range1 = new PartitionKeyRange("1", "05C1D0", "FF");
        CollectionRoutingMap routingMap = Mockito.mock(CollectionRoutingMap.class);
        Mockito.when(routingMap.getRangeByPartitionKeyRangeId("1")).thenReturn(range1);
        Mockito.when(routingMap.tryGetRangeByPartitionKeyRangeId("1")).thenReturn(range1);

        RxClientCollectionCache collectionCache = Mockito.mock(RxClientCollectionCache.class);
        RxPartitionKeyRangeCache rangeCache = Mockito.mock(RxPartitionKeyRangeCache.class);
        Mockito.when(collectionCache.resolveCollectionAsync(Mockito.any(), Mockito.any()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(collection)));
        Mockito.when(rangeCache.tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.isNull(), Mockito.eq(false), Mockito.any()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(routingMap)));
        storeModel.setCollectionCache(collectionCache);
        storeModel.setPartitionKeyRangeCache(rangeCache);

        String originalToken = "0:1#10#1=10,1:1#20#1=20";
        RxDocumentServiceRequest request = RxDocumentServiceRequest.createFromName(
            clientContext, OperationType.Query, "/dbs/db/colls/col/docs", ResourceType.Document);
        request.setResponseTimeout(Duration.ofMillis(TIMEOUT));
        // Set PARTITION_KEY_RANGE_ID directly in headers (without setting PartitionKeyRangeIdentity).
        request.getHeaders().put(HttpConstants.HttpHeaders.PARTITION_KEY_RANGE_ID, headerValue);
        request.getHeaders().put(HttpConstants.HttpHeaders.SESSION_TOKEN, originalToken);
        assertThat(request.getPartitionKeyRangeIdentity()).isNull();

        storeModel.performRequestInternal(request, URI.create("https://localhost/dbs/db/colls/col/docs")).block();

        assertThat(sentRequest.get().headers().value(HttpConstants.HttpHeaders.SESSION_TOKEN))
            .isEqualTo("1:1#20#1=20");
        assertThat(request.getHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN)).isEqualTo(originalToken);
        assertThat(request.requestContext.resolvedPartitionKeyRange).isSameAs(range1);
        assertThat(request.requestContext.getSessionTokenEvaluationResults()).isEmpty();
        Mockito.verify(rangeCache, Mockito.never()).tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.eq(routingMap), Mockito.eq(true), Mockito.any());
    }

    @Test(groups = "unit")
    public void systemKeyContainerWithEmptyPartitionKeyScopesExplicitCompoundSessionToken() throws Exception {
        DiagnosticsClientContext clientContext = mockDiagnosticsClientContext();
        AtomicReference<HttpRequest> sentRequest = new AtomicReference<>();
        HttpClient httpClient = mockCapturingHttpClient(sentRequest);
        RxGatewayStoreModel storeModel = createGatewayModelWithHttpClient(
            clientContext, httpClient, Mockito.mock(ISessionContainer.class));

        DocumentCollection collection = new DocumentCollection(
            "{\"id\":\"col\",\"_rid\":\"ccZ1ANCszwk=\",\"partitionKey\":{\"paths\":[\"/_partitionKey\"],\"kind\":\"Hash\",\"systemKey\":true}}");

        PartitionKeyRange range0 = new PartitionKeyRange("0", "", "FF");
        CollectionRoutingMap routingMap = Mockito.mock(CollectionRoutingMap.class);
        Mockito.when(routingMap.getRangeByEffectivePartitionKey(Mockito.anyString())).thenReturn(range0);
        Mockito.when(routingMap.tryGetRangeByPartitionKeyRangeId("0")).thenReturn(range0);

        RxClientCollectionCache collectionCache = Mockito.mock(RxClientCollectionCache.class);
        RxPartitionKeyRangeCache rangeCache = Mockito.mock(RxPartitionKeyRangeCache.class);
        Mockito.when(collectionCache.resolveCollectionAsync(Mockito.any(), Mockito.any()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(collection)));
        Mockito.when(rangeCache.tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.isNull(), Mockito.eq(false), Mockito.any()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(routingMap)));
        storeModel.setCollectionCache(collectionCache);
        storeModel.setPartitionKeyRangeCache(rangeCache);

        String originalToken = "0:1#10#1=10,1:1#20#1=20";
        RxDocumentServiceRequest request = RxDocumentServiceRequest.createFromName(
            clientContext, OperationType.Read, "/dbs/db/colls/col/docs/doc1", ResourceType.Document);
        request.setResponseTimeout(Duration.ofMillis(TIMEOUT));
        request.setPartitionKeyInternal(PartitionKeyInternal.Empty);
        request.getHeaders().put(HttpConstants.HttpHeaders.SESSION_TOKEN, originalToken);

        storeModel.performRequestInternal(request, URI.create("https://localhost/dbs/db/colls/col/docs/doc1")).block();

        assertThat(sentRequest.get().headers().value(HttpConstants.HttpHeaders.SESSION_TOKEN))
            .isEqualTo("0:1#10#1=10");
        assertThat(request.getHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN)).isEqualTo(originalToken);
        assertThat(request.requestContext.resolvedPartitionKeyRange).isSameAs(range0);
        assertThat(request.requestContext.getSessionTokenEvaluationResults()).isEmpty();
        Mockito.verify(rangeCache, Mockito.never()).tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.eq(routingMap), Mockito.eq(true), Mockito.any());
    }

    @Test(groups = "unit")
    public void systemKeyContainerWithEmptyPartitionKeyResolvesAmbientSessionToken() throws Exception {
        DiagnosticsClientContext clientContext = mockDiagnosticsClientContext();
        AtomicReference<HttpRequest> sentRequest = new AtomicReference<>();
        HttpClient httpClient = mockCapturingHttpClient(sentRequest);
        ISessionContainer sessionContainer = Mockito.mock(ISessionContainer.class);
        ISessionToken localToken = SessionTokenHelper.parse("1#15#1=15");
        Mockito.when(sessionContainer.resolvePartitionLocalSessionToken(any(), Mockito.eq("0")))
            .thenReturn(localToken);
        RxGatewayStoreModel storeModel = createGatewayModelWithHttpClient(clientContext, httpClient, sessionContainer);

        DocumentCollection collection = new DocumentCollection(
            "{\"id\":\"col\",\"_rid\":\"ccZ1ANCszwk=\",\"partitionKey\":{\"paths\":[\"/_partitionKey\"],\"kind\":\"Hash\",\"systemKey\":true}}");
        PartitionKeyRange range0 = new PartitionKeyRange("0", "", "FF");
        CollectionRoutingMap routingMap = Mockito.mock(CollectionRoutingMap.class);
        Mockito.when(routingMap.getRangeByEffectivePartitionKey(Mockito.anyString())).thenReturn(range0);

        RxClientCollectionCache collectionCache = Mockito.mock(RxClientCollectionCache.class);
        RxPartitionKeyRangeCache rangeCache = Mockito.mock(RxPartitionKeyRangeCache.class);
        Mockito.when(collectionCache.resolveCollectionAsync(Mockito.any(), Mockito.any()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(collection)));
        Mockito.when(rangeCache.tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.isNull(), Mockito.isNull()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(routingMap)));
        storeModel.setCollectionCache(collectionCache);
        storeModel.setPartitionKeyRangeCache(rangeCache);

        RxDocumentServiceRequest request = RxDocumentServiceRequest.createFromName(
            clientContext, OperationType.Read, "/dbs/db/colls/col/docs/doc1", ResourceType.Document);
        request.setResponseTimeout(Duration.ofMillis(TIMEOUT));
        request.setPartitionKeyInternal(PartitionKeyInternal.Empty);

        storeModel.processMessage(request).block();

        assertThat(sentRequest.get().headers().value(HttpConstants.HttpHeaders.SESSION_TOKEN))
            .isEqualTo("0:1#15#1=15");
        assertThat(request.requestContext.resolvedPartitionKeyRange).isSameAs(range0);
        Mockito.verify(sessionContainer).resolvePartitionLocalSessionToken(request, "0");
        Mockito.verify(sessionContainer, Mockito.never()).resolveGlobalSessionToken(any());
    }

    @DataProvider(name = "nullCacheCombinations")
    public Object[][] nullCacheCombinations() {
        return new Object[][] {
            {false, false},
            {true, false},
            {false, true}
        };
    }

    @Test(groups = "unit", dataProvider = "nullCacheCombinations")
    public void compoundSessionTokenWithNullCachesDoesNotThrowOrStripHeader(
        boolean hasCollectionCache, boolean hasRangeCache) throws Exception {

        DiagnosticsClientContext clientContext = mockDiagnosticsClientContext();
        AtomicReference<HttpRequest> sentRequest = new AtomicReference<>();
        HttpClient httpClient = mockCapturingHttpClient(sentRequest);
        RxGatewayStoreModel storeModel = createGatewayModelWithHttpClient(clientContext, httpClient, Mockito.mock(ISessionContainer.class));
        if (hasCollectionCache) {
            storeModel.setCollectionCache(Mockito.mock(RxClientCollectionCache.class));
        }
        if (hasRangeCache) {
            storeModel.setPartitionKeyRangeCache(Mockito.mock(RxPartitionKeyRangeCache.class));
        }

        String originalToken = "0:1#10#1=10,1:1#20#1=20";
        RxDocumentServiceRequest request = RxDocumentServiceRequest.createFromName(
            clientContext, OperationType.Read, "/dbs/db/colls/col/docs/doc1", ResourceType.Document);
        request.setResponseTimeout(Duration.ofMillis(TIMEOUT));
        request.getHeaders().put(HttpConstants.HttpHeaders.SESSION_TOKEN, originalToken);

        storeModel.performRequestInternal(request, URI.create("https://localhost/dbs/db/colls/col/docs/doc1")).block();

        assertThat(sentRequest.get()).isNotNull();
        assertThat(sentRequest.get().headers().value(HttpConstants.HttpHeaders.SESSION_TOKEN))
            .isEqualTo(originalToken);
        assertThat(request.getHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN)).isEqualTo(originalToken);
    }

    @DataProvider(name = "processMessageCompoundSessionTokenGatingCases")
    public Object[][] processMessageCompoundSessionTokenGatingCases() {
        return new Object[][] {
            {"Eventual read strips compound token", OperationType.Read, ConsistencyLevel.EVENTUAL, false, true},
            {"Strong read strips compound token", OperationType.Read, ConsistencyLevel.STRONG, false, true},
            {"Single-master Create strips compound token", OperationType.Create, ConsistencyLevel.SESSION, false, true},
            {"Multi-master Create scopes compound token", OperationType.Create, ConsistencyLevel.SESSION, true, false},
            {"Batch scopes compound token", OperationType.Batch, ConsistencyLevel.SESSION, false, false},
            {"QueryPlan strips compound token", OperationType.QueryPlan, ConsistencyLevel.SESSION, true, true}
        };
    }

    @Test(groups = "unit", dataProvider = "processMessageCompoundSessionTokenGatingCases")
    public void processMessageCompoundSessionTokenGatingByConsistencyAndOperation(
        String description,
        OperationType operationType,
        ConsistencyLevel consistencyLevel,
        boolean useMultipleWriteLocations,
        boolean expectStripped) throws Exception {

        DiagnosticsClientContext clientContext = mockDiagnosticsClientContext();
        AtomicReference<HttpRequest> sentRequest = new AtomicReference<>();
        HttpClient httpClient = mockCapturingHttpClient(sentRequest);
        RxGatewayStoreModel storeModel = createGatewayModelWithHttpClient(
            clientContext, httpClient, Mockito.mock(ISessionContainer.class));
        storeModel.setUseMultipleWriteLocations(useMultipleWriteLocations);

        PartitionKeyDefinition definition = new PartitionKeyDefinition();
        definition.setPaths(Collections.singletonList("/pk"));
        DocumentCollection collection = new DocumentCollection();
        collection.setResourceId("ccZ1ANCszwk=");
        collection.setPartitionKey(definition);

        PartitionKeyRange range0 = new PartitionKeyRange("0", "", "FF");
        CollectionRoutingMap routingMap = Mockito.mock(CollectionRoutingMap.class);
        Mockito.when(routingMap.getRangeByEffectivePartitionKey(Mockito.anyString())).thenReturn(range0);
        Mockito.when(routingMap.tryGetRangeByPartitionKeyRangeId("0")).thenReturn(range0);

        RxClientCollectionCache collectionCache = Mockito.mock(RxClientCollectionCache.class);
        RxPartitionKeyRangeCache rangeCache = Mockito.mock(RxPartitionKeyRangeCache.class);
        Mockito.when(collectionCache.resolveCollectionAsync(Mockito.any(), Mockito.any()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(collection)));
        Mockito.when(rangeCache.tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.isNull(), Mockito.eq(false), Mockito.any()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(routingMap)));
        storeModel.setCollectionCache(collectionCache);
        storeModel.setPartitionKeyRangeCache(rangeCache);

        String originalToken = "0:1#10#1=10,1:1#20#1=20";
        RxDocumentServiceRequest request = RxDocumentServiceRequest.createFromName(
            clientContext, operationType, "/dbs/db/colls/col/docs/doc1", ResourceType.Document);
        request.setResponseTimeout(Duration.ofMillis(TIMEOUT));
        request.setPartitionKeyInternal(PartitionKeyInternal.fromObjectArray(Collections.singletonList("pkVal"), true));
        request.getHeaders().put(HttpConstants.HttpHeaders.CONSISTENCY_LEVEL, consistencyLevel.toString());
        request.getHeaders().put(HttpConstants.HttpHeaders.SESSION_TOKEN, originalToken);

        storeModel.processMessage(request).block();

        assertThat(sentRequest.get()).as(description).isNotNull();
        if (expectStripped) {
            assertThat(sentRequest.get().headers().value(HttpConstants.HttpHeaders.SESSION_TOKEN))
                .as(description)
                .isNull();
            assertThat(request.getHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN))
                .as(description)
                .isNull();
            Mockito.verifyNoInteractions(rangeCache);
        } else {
            assertThat(sentRequest.get().headers().value(HttpConstants.HttpHeaders.SESSION_TOKEN))
                .as(description)
                .isEqualTo("0:1#10#1=10");
            assertThat(request.getHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN))
                .as(description)
                .isEqualTo(originalToken);
            Mockito.verify(rangeCache, Mockito.times(1)).tryLookupAsync(
                Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.isNull(), Mockito.eq(false), Mockito.any());
        }
    }

    @Test(groups = "unit")
    public void step5StaleParentSplitLagging200RetriesOnceWithChildToken() throws Exception {
        DiagnosticsClientContext clientContext = mockDiagnosticsClientContext();
        List<HttpRequest> sentRequests = new ArrayList<>();
        ByteBuf staleBody = PooledByteBufAllocator.DEFAULT.buffer();
        staleBody.writeCharSequence("{\"id\":\"stale\"}", StandardCharsets.UTF_8);
        ByteBuf freshBody = PooledByteBufAllocator.DEFAULT.buffer();
        freshBody.writeCharSequence("{\"id\":\"fresh\"}", StandardCharsets.UTF_8);

        HttpHeaders staleHeaders = new HttpHeaders();
        staleHeaders.set(HttpConstants.HttpHeaders.PARTITION_KEY_RANGE_ID, "ccZ1ANCszwk=,1");
        staleHeaders.set(HttpConstants.HttpHeaders.SESSION_TOKEN, "1:1#150#1=150");
        HttpHeaders freshHeaders = new HttpHeaders();
        freshHeaders.set(HttpConstants.HttpHeaders.PARTITION_KEY_RANGE_ID, "1");
        freshHeaders.set(HttpConstants.HttpHeaders.SESSION_TOKEN, "1:1#200#1=200");

        HttpClient httpClient = mockSequenceHttpClient(
            sentRequests,
            Arrays.asList(
                mockHttpResponse(200, staleHeaders, staleBody),
                mockHttpResponse(200, freshHeaders, freshBody)));

        RxGatewayStoreModel storeModel = createGatewayModelWithHttpClient(
            clientContext, httpClient, Mockito.mock(ISessionContainer.class));
        RxPartitionKeyRangeCache rangeCache = configureStaleParentSplitCaches(storeModel, "0", "1", Collections.singletonList("0"), false);

        String originalToken = "0:1#100#1=100,1:1#200#1=200";
        RxDocumentServiceRequest request = createPointRequest(clientContext, OperationType.Read, originalToken);

        RxDocumentServiceResponse response = storeModel
            .performRequestInternal(request, URI.create("https://localhost/dbs/db/colls/col/docs/doc1"))
            .block();

        assertThat(sentRequests).hasSize(2);
        assertThat(sentRequests.get(0).headers().value(HttpConstants.HttpHeaders.SESSION_TOKEN))
            .isEqualTo("0:1#100#1=100");
        assertThat(sentRequests.get(1).headers().value(HttpConstants.HttpHeaders.SESSION_TOKEN))
            .isEqualTo("1:1#200#1=200");
        assertThat(response).isNotNull();
        assertThat(response.getResponseBody().get("id").asText()).isEqualTo("fresh");
        assertThat(response.getResponseHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN))
            .isEqualTo("1:1#200#1=200");
        assertThat(staleBody.refCnt()).isZero();
        assertThat(request.getHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN)).isEqualTo(originalToken);
        Mockito.verify(rangeCache, Mockito.times(1)).tryLookupAsync(
            Mockito.any(), Mockito.eq("ccZ1ANCszwk="), Mockito.notNull(), Mockito.eq(true), Mockito.any());
    }

    @Test(groups = "unit")
    public void step5StaleParentSplitCaughtUp200SkipsRetry() throws Exception {
        DiagnosticsClientContext clientContext = mockDiagnosticsClientContext();
        List<HttpRequest> sentRequests = new ArrayList<>();
        HttpHeaders caughtUpHeaders = new HttpHeaders();
        caughtUpHeaders.set(HttpConstants.HttpHeaders.PARTITION_KEY_RANGE_ID, "1");
        caughtUpHeaders.set(HttpConstants.HttpHeaders.SESSION_TOKEN, "1:1#250#1=250");

        HttpClient httpClient = mockSequenceHttpClient(
            sentRequests,
            Collections.singletonList(mockHttpResponse(200, caughtUpHeaders, Unpooled.EMPTY_BUFFER)));

        RxGatewayStoreModel storeModel = createGatewayModelWithHttpClient(
            clientContext, httpClient, Mockito.mock(ISessionContainer.class));
        RxPartitionKeyRangeCache rangeCache = configureStaleParentSplitCaches(storeModel, "0", "1", Collections.singletonList("0"), false);

        String originalToken = "0:1#100#1=100,1:1#200#1=200";
        RxDocumentServiceRequest request = createPointRequest(clientContext, OperationType.Read, originalToken);

        RxDocumentServiceResponse response = storeModel
            .performRequestInternal(request, URI.create("https://localhost/dbs/db/colls/col/docs/doc1"))
            .block();

        assertThat(sentRequests).hasSize(1);
        assertThat(sentRequests.get(0).headers().value(HttpConstants.HttpHeaders.SESSION_TOKEN))
            .isEqualTo("0:1#100#1=100");
        assertThat(response).isNotNull();
        assertThat(response.getResponseHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN))
            .isEqualTo("1:1#250#1=250");
        assertThat(request.requestContext.resolvedPartitionKeyRange.getId()).isEqualTo("1");
        Mockito.verify(rangeCache, Mockito.times(1)).tryLookupAsync(
            Mockito.any(), Mockito.eq("ccZ1ANCszwk="), Mockito.notNull(), Mockito.eq(true), Mockito.any());
    }

    @Test(groups = "unit")
    public void step5StaleParentSplitLagging404OnReadRetriesOnceAndDoesNotRetry404_1002() throws Exception {
        DiagnosticsClientContext clientContext = mockDiagnosticsClientContext();
        List<HttpRequest> sentRequests = new ArrayList<>();
        HttpHeaders notFoundHeaders = new HttpHeaders();
        notFoundHeaders.set(HttpConstants.HttpHeaders.PARTITION_KEY_RANGE_ID, "1");
        notFoundHeaders.set(HttpConstants.HttpHeaders.SESSION_TOKEN, "1:1#150#1=150");
        HttpHeaders freshHeaders = new HttpHeaders();
        freshHeaders.set(HttpConstants.HttpHeaders.PARTITION_KEY_RANGE_ID, "1");
        freshHeaders.set(HttpConstants.HttpHeaders.SESSION_TOKEN, "1:1#200#1=200");

        HttpClient httpClient = mockSequenceHttpClient(
            sentRequests,
            Arrays.asList(
                mockHttpResponse(404, notFoundHeaders, Unpooled.wrappedBuffer("{\"code\":\"NotFound\"}".getBytes(StandardCharsets.UTF_8))),
                mockHttpResponse(200, freshHeaders, Unpooled.EMPTY_BUFFER)));

        RxGatewayStoreModel storeModel = createGatewayModelWithHttpClient(
            clientContext, httpClient, Mockito.mock(ISessionContainer.class));
        RxPartitionKeyRangeCache rangeCache = configureStaleParentSplitCaches(storeModel, "0", "1", Collections.singletonList("0"), false);

        String originalToken = "0:1#100#1=100,1:1#200#1=200";
        RxDocumentServiceRequest request = createPointRequest(clientContext, OperationType.Read, originalToken);

        RxDocumentServiceResponse response = storeModel
            .performRequestInternal(request, URI.create("https://localhost/dbs/db/colls/col/docs/doc1"))
            .block();

        assertThat(sentRequests).hasSize(2);
        assertThat(sentRequests.get(0).headers().value(HttpConstants.HttpHeaders.SESSION_TOKEN))
            .isEqualTo("0:1#100#1=100");
        assertThat(sentRequests.get(1).headers().value(HttpConstants.HttpHeaders.SESSION_TOKEN))
            .isEqualTo("1:1#200#1=200");
        assertThat(response).isNotNull();
        assertThat(response.getStatusCode()).isEqualTo(200);
        Mockito.verify(rangeCache, Mockito.times(1)).tryLookupAsync(
            Mockito.any(), Mockito.eq("ccZ1ANCszwk="), Mockito.notNull(), Mockito.eq(true), Mockito.any());

        // 404/1002 (READ_SESSION_NOT_AVAILABLE) must NOT be retried by Step 5.
        List<HttpRequest> sent1002 = new ArrayList<>();
        HttpHeaders headers1002 = new HttpHeaders();
        headers1002.set(HttpConstants.HttpHeaders.PARTITION_KEY_RANGE_ID, "1");
        headers1002.set(HttpConstants.HttpHeaders.SESSION_TOKEN, "1:1#150#1=150");
        headers1002.set(HttpConstants.HttpHeaders.SUB_STATUS, String.valueOf(HttpConstants.SubStatusCodes.READ_SESSION_NOT_AVAILABLE));

        HttpClient httpClient1002 = mockSequenceHttpClient(
            sent1002,
            Collections.singletonList(mockHttpResponse(
                404, headers1002, Unpooled.wrappedBuffer("{\"code\":\"NotFound\"}".getBytes(StandardCharsets.UTF_8)))));
        RxGatewayStoreModel storeModel1002 = createGatewayModelWithHttpClient(
            clientContext, httpClient1002, Mockito.mock(ISessionContainer.class));
        RxPartitionKeyRangeCache rangeCache1002 = configureStaleParentSplitCaches(
            storeModel1002, "0", "1", Collections.singletonList("0"), false);

        RxDocumentServiceRequest request1002 = createPointRequest(clientContext, OperationType.Read, originalToken);
        StepVerifier.create(storeModel1002.performRequestInternal(
                request1002, URI.create("https://localhost/dbs/db/colls/col/docs/doc1")))
            .expectErrorSatisfies(t -> {
                assertThat(t).isInstanceOf(CosmosException.class);
                CosmosException ce = (CosmosException) t;
                assertThat(ce.getStatusCode()).isEqualTo(404);
                assertThat(ce.getSubStatusCode()).isEqualTo(HttpConstants.SubStatusCodes.READ_SESSION_NOT_AVAILABLE);
            })
            .verify(Duration.ofMillis(TIMEOUT));
        assertThat(sent1002).hasSize(1);
        Mockito.verify(rangeCache1002, Mockito.never()).tryLookupAsync(
            Mockito.any(), Mockito.eq("ccZ1ANCszwk="), Mockito.notNull(), Mockito.eq(true), Mockito.any());
    }

    @DataProvider(name = "step5NonRetryableWriteCases")
    public Object[][] step5NonRetryableWriteCases() {
        return new Object[][] {
            {OperationType.Replace, 200},
            {OperationType.Replace, 404},
            {OperationType.Replace, 412},
            {OperationType.Patch, 404},
            {OperationType.Patch, 412},
            {OperationType.Delete, 404},
            {OperationType.Delete, 412},
            {OperationType.Create, 201},
            {OperationType.Create, 409},
            {OperationType.Create, 404},
            {OperationType.Upsert, 404},
            {OperationType.Batch, 404},
            {OperationType.ExecuteJavaScript, 404}
        };
    }

    @Test(groups = "unit", dataProvider = "step5NonRetryableWriteCases")
    public void step5NeverRetriesAnyWriteOperation(
        OperationType operationType,
        int statusCode) throws Exception {

        DiagnosticsClientContext clientContext = mockDiagnosticsClientContext();
        List<HttpRequest> sentRequests = new ArrayList<>();
        HttpHeaders splitHeaders = new HttpHeaders();
        splitHeaders.set(HttpConstants.HttpHeaders.PARTITION_KEY_RANGE_ID, "1");
        splitHeaders.set(HttpConstants.HttpHeaders.SESSION_TOKEN, "1:1#150#1=150");

        ByteBuf body = statusCode >= 400
            ? Unpooled.wrappedBuffer("{\"code\":\"Err\"}".getBytes(StandardCharsets.UTF_8))
            : Unpooled.EMPTY_BUFFER;
        HttpClient httpClient = mockSequenceHttpClient(
            sentRequests,
            Collections.singletonList(mockHttpResponse(statusCode, splitHeaders, body)));

        RxGatewayStoreModel storeModel = createGatewayModelWithHttpClient(
            clientContext, httpClient, Mockito.mock(ISessionContainer.class));
        storeModel.setUseMultipleWriteLocations(true);
        RxPartitionKeyRangeCache rangeCache = configureStaleParentSplitCaches(
            storeModel, "0", "1", Collections.singletonList("0"), false);

        String originalToken = "0:1#100#1=100,1:1#200#1=200";
        RxDocumentServiceRequest request = createPointRequest(clientContext, operationType, originalToken);

        if (statusCode < 400) {
            RxDocumentServiceResponse response = storeModel
                .performRequestInternal(request, URI.create("https://localhost/dbs/db/colls/col/docs/doc1"))
                .block();
            assertThat(response).isNotNull();
            assertThat(response.getStatusCode()).isEqualTo(statusCode);
        } else {
            StepVerifier.create(storeModel.performRequestInternal(
                    request, URI.create("https://localhost/dbs/db/colls/col/docs/doc1")))
                .expectErrorSatisfies(t -> {
                    assertThat(t).isInstanceOf(CosmosException.class);
                    assertThat(((CosmosException) t).getStatusCode()).isEqualTo(statusCode);
                })
                .verify(Duration.ofMillis(TIMEOUT));
        }

        assertThat(sentRequests).hasSize(1);
        Mockito.verify(rangeCache, Mockito.never()).tryLookupAsync(
            Mockito.any(), Mockito.eq("ccZ1ANCszwk="), Mockito.notNull(), Mockito.eq(true), Mockito.any());
    }

    @Test(groups = "unit")
    public void step5StalePreMergeMultiParentLagging200MergesParentsAndRetriesOnce() throws Exception {
        DiagnosticsClientContext clientContext = mockDiagnosticsClientContext();
        List<HttpRequest> sentRequests = new ArrayList<>();
        HttpHeaders laggingHeaders = new HttpHeaders();
        laggingHeaders.set(HttpConstants.HttpHeaders.PARTITION_KEY_RANGE_ID, "2");
        laggingHeaders.set(HttpConstants.HttpHeaders.SESSION_TOKEN, "2:1#120#1=120");
        HttpHeaders freshHeaders = new HttpHeaders();
        freshHeaders.set(HttpConstants.HttpHeaders.PARTITION_KEY_RANGE_ID, "2");
        freshHeaders.set(HttpConstants.HttpHeaders.SESSION_TOKEN, "2:1#150#1=150");

        HttpClient httpClient = mockSequenceHttpClient(
            sentRequests,
            Arrays.asList(
                mockHttpResponse(200, laggingHeaders, Unpooled.EMPTY_BUFFER),
                mockHttpResponse(200, freshHeaders, Unpooled.EMPTY_BUFFER)));

        RxGatewayStoreModel storeModel = createGatewayModelWithHttpClient(
            clientContext, httpClient, Mockito.mock(ISessionContainer.class));
        RxPartitionKeyRangeCache rangeCache = configureStaleParentSplitCaches(
            storeModel, "0", "2", Arrays.asList("0", "1"), false);

        String originalToken = "0:1#100#1=100,1:1#150#1=150";
        RxDocumentServiceRequest request = createPointRequest(clientContext, OperationType.Read, originalToken);

        RxDocumentServiceResponse response = storeModel
            .performRequestInternal(request, URI.create("https://localhost/dbs/db/colls/col/docs/doc1"))
            .block();

        assertThat(sentRequests).hasSize(2);
        assertThat(sentRequests.get(0).headers().value(HttpConstants.HttpHeaders.SESSION_TOKEN))
            .isEqualTo("0:1#100#1=100");
        assertThat(sentRequests.get(1).headers().value(HttpConstants.HttpHeaders.SESSION_TOKEN))
            .isEqualTo("2:1#150#1=150");
        assertThat(response).isNotNull();
        assertThat(response.getResponseHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN))
            .isEqualTo("2:1#150#1=150");
        Mockito.verify(rangeCache, Mockito.times(1)).tryLookupAsync(
            Mockito.any(), Mockito.eq("ccZ1ANCszwk="), Mockito.notNull(), Mockito.eq(true), Mockito.any());
    }

    @Test(groups = "unit")
    public void step5SplitRefreshReturnsNullFailsFastWithCollectionRoutingMapNotFoundException() throws Exception {
        DiagnosticsClientContext clientContext = mockDiagnosticsClientContext();
        List<HttpRequest> sentRequests = new ArrayList<>();
        ByteBuf staleBody = PooledByteBufAllocator.DEFAULT.buffer();
        staleBody.writeCharSequence("{\"id\":\"stale\"}", StandardCharsets.UTF_8);
        HttpHeaders laggingHeaders = new HttpHeaders();
        laggingHeaders.set(HttpConstants.HttpHeaders.PARTITION_KEY_RANGE_ID, "1");
        laggingHeaders.set(HttpConstants.HttpHeaders.SESSION_TOKEN, "1:1#150#1=150");

        HttpClient httpClient = mockSequenceHttpClient(
            sentRequests,
            Collections.singletonList(mockHttpResponse(200, laggingHeaders, staleBody)));

        RxGatewayStoreModel storeModel = createGatewayModelWithHttpClient(
            clientContext, httpClient, Mockito.mock(ISessionContainer.class));
        configureStaleParentSplitCaches(storeModel, "0", "1", Collections.singletonList("0"), true);

        String originalToken = "0:1#100#1=100,1:1#200#1=200";
        RxDocumentServiceRequest request = createPointRequest(clientContext, OperationType.Read, originalToken);

        StepVerifier.create(storeModel.performRequestInternal(
                request, URI.create("https://localhost/dbs/db/colls/col/docs/doc1")))
            .expectError(CollectionRoutingMapNotFoundException.class)
            .verify(Duration.ofMillis(TIMEOUT));

        assertThat(sentRequests).hasSize(1);
        assertThat(staleBody.refCnt()).isZero();
    }

    @Test(groups = "unit")
    public void step5FallsBackToResponseSessionTokenPrefixWhenPkRangeIdHeaderAbsent() throws Exception {
        DiagnosticsClientContext clientContext = mockDiagnosticsClientContext();
        List<HttpRequest> sentRequests = new ArrayList<>();
        HttpHeaders laggingHeaders = new HttpHeaders();
        laggingHeaders.set(HttpConstants.HttpHeaders.SESSION_TOKEN, "1:1#150#1=150");
        HttpHeaders freshHeaders = new HttpHeaders();
        freshHeaders.set(HttpConstants.HttpHeaders.SESSION_TOKEN, "1:1#200#1=200");

        HttpClient httpClient = mockSequenceHttpClient(
            sentRequests,
            Arrays.asList(
                mockHttpResponse(200, laggingHeaders, Unpooled.EMPTY_BUFFER),
                mockHttpResponse(200, freshHeaders, Unpooled.EMPTY_BUFFER)));

        RxGatewayStoreModel storeModel = createGatewayModelWithHttpClient(
            clientContext, httpClient, Mockito.mock(ISessionContainer.class));
        RxPartitionKeyRangeCache rangeCache = configureStaleParentSplitCaches(
            storeModel, "0", "1", Collections.singletonList("0"), false);

        String originalToken = "0:1#100#1=100,1:1#200#1=200";
        RxDocumentServiceRequest request = createPointRequest(clientContext, OperationType.Read, originalToken);

        RxDocumentServiceResponse response = storeModel
            .performRequestInternal(request, URI.create("https://localhost/dbs/db/colls/col/docs/doc1"))
            .block();

        assertThat(sentRequests).hasSize(2);
        assertThat(sentRequests.get(0).headers().value(HttpConstants.HttpHeaders.SESSION_TOKEN))
            .isEqualTo("0:1#100#1=100");
        assertThat(sentRequests.get(1).headers().value(HttpConstants.HttpHeaders.SESSION_TOKEN))
            .isEqualTo("1:1#200#1=200");
        assertThat(response).isNotNull();
        assertThat(response.getResponseHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN))
            .isEqualTo("1:1#200#1=200");
        Mockito.verify(rangeCache, Mockito.times(1)).tryLookupAsync(
            Mockito.any(), Mockito.eq("ccZ1ANCszwk="), Mockito.notNull(), Mockito.eq(true), Mockito.any());
    }

    private static RxDocumentServiceRequest createPointRequest(
        DiagnosticsClientContext clientContext,
        OperationType operationType,
        String sessionToken) {

        RxDocumentServiceRequest request = RxDocumentServiceRequest.createFromName(
            clientContext, operationType, "/dbs/db/colls/col/docs/doc1", ResourceType.Document);
        request.setResponseTimeout(Duration.ofMillis(TIMEOUT));
        request.setPartitionKeyInternal(PartitionKeyInternal.fromObjectArray(Collections.singletonList("pkVal"), true));
        request.getHeaders().put(HttpConstants.HttpHeaders.SESSION_TOKEN, sessionToken);
        return request;
    }

    private static RxPartitionKeyRangeCache configureStaleParentSplitCaches(
        RxGatewayStoreModel storeModel,
        String staleRangeId,
        String refreshedRangeId,
        List<String> refreshedParents,
        boolean nullOnRefresh) {

        PartitionKeyDefinition definition = new PartitionKeyDefinition();
        definition.setPaths(Collections.singletonList("/pk"));
        DocumentCollection collection = new DocumentCollection();
        collection.setResourceId("ccZ1ANCszwk=");
        collection.setPartitionKey(definition);

        PartitionKeyRange staleRange = new PartitionKeyRange(staleRangeId, "", "FF");
        PartitionKeyRange refreshedRange = new PartitionKeyRange(refreshedRangeId, "", "FF", refreshedParents);

        CollectionRoutingMap cachedMap = Mockito.mock(CollectionRoutingMap.class);
        Mockito.when(cachedMap.getRangeByEffectivePartitionKey(Mockito.anyString())).thenReturn(staleRange);
        Mockito.when(cachedMap.tryGetRangeByPartitionKeyRangeId(staleRangeId)).thenReturn(staleRange);

        CollectionRoutingMap refreshedMap = Mockito.mock(CollectionRoutingMap.class);
        Mockito.when(refreshedMap.getRangeByEffectivePartitionKey(Mockito.anyString())).thenReturn(refreshedRange);
        Mockito.when(refreshedMap.tryGetRangeByPartitionKeyRangeId(refreshedRangeId)).thenReturn(refreshedRange);

        RxClientCollectionCache collectionCache = Mockito.mock(RxClientCollectionCache.class);
        RxPartitionKeyRangeCache rangeCache = Mockito.mock(RxPartitionKeyRangeCache.class);
        Mockito.when(collectionCache.resolveCollectionAsync(Mockito.any(), Mockito.any()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(collection)));
        Mockito.when(rangeCache.tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.isNull(), Mockito.eq(false), Mockito.any()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(cachedMap)));
        Mockito.when(rangeCache.tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.eq(cachedMap), Mockito.eq(true), Mockito.any()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(nullOnRefresh ? null : refreshedMap)));

        storeModel.setCollectionCache(collectionCache);
        storeModel.setPartitionKeyRangeCache(rangeCache);
        return rangeCache;
    }

    private static HttpResponse mockHttpResponse(int statusCode, HttpHeaders headers, ByteBuf body) {
        return new HttpResponse() {
            @Override public int statusCode() { return statusCode; }
            @Override public String headerValue(String name) { return headers.value(name); }
            @Override public HttpHeaders headers() { return headers; }
            @Override public Mono<ByteBuf> body() {
                // Mirror Reactor Netty ByteBufFlux auto-release after downstream retains the emitted buffer.
                return Mono.just(body).doFinally(signal -> {
                    if (body != Unpooled.EMPTY_BUFFER && body.refCnt() > 0) {
                        body.release();
                    }
                });
            }
            @Override public Mono<String> bodyAsString() { return Mono.just(""); }
            @Override public void close() {}
        };
    }

    private static HttpClient mockSequenceHttpClient(
        List<HttpRequest> sentRequests,
        List<HttpResponse> responses) {

        HttpClient httpClient = Mockito.mock(HttpClient.class);
        AtomicInteger callIndex = new AtomicInteger();
        Mockito.doAnswer(invocation -> {
            HttpRequest req = invocation.getArgument(0);
            sentRequests.add(req);
            int idx = callIndex.getAndIncrement();
            HttpResponse response = responses.get(idx);
            response.withRequest(req);
            return Mono.just(response);
        }).when(httpClient).send(any(HttpRequest.class), any(Duration.class));
        return httpClient;
    }

    private static HttpClient mockCapturingHttpClient(AtomicReference<HttpRequest> sentRequest) {
        HttpClient httpClient = Mockito.mock(HttpClient.class);
        Mockito.doAnswer(invocation -> {
            HttpRequest req = invocation.getArgument(0);
            sentRequest.set(req);
            HttpResponse response = new HttpResponse() {
                @Override public int statusCode() { return 200; }
                @Override public String headerValue(String name) { return null; }
                @Override public HttpHeaders headers() { return new HttpHeaders(); }
                @Override public Mono<ByteBuf> body() { return Mono.just(Unpooled.EMPTY_BUFFER); }
                @Override public Mono<String> bodyAsString() { return Mono.just(""); }
                @Override public void close() {}
            };
            response.withRequest(req);
            return Mono.just(response);
        }).when(httpClient).send(any(HttpRequest.class), any(Duration.class));
        return httpClient;
    }

    private static RxGatewayStoreModel createGatewayModelWithHttpClient(
        DiagnosticsClientContext clientContext,
        HttpClient httpClient,
        ISessionContainer sessionContainer) throws Exception {

        GlobalEndpointManager globalEndpointManager = Mockito.mock(GlobalEndpointManager.class);
        Mockito.doReturn(new RegionalRoutingContext(new URI("https://localhost")))
            .when(globalEndpointManager).resolveServiceEndpoint(any());
        GatewayServiceConfigurationReader configReader = Mockito.mock(GatewayServiceConfigurationReader.class);
        Mockito.doReturn(ConsistencyLevel.SESSION).when(configReader).getDefaultConsistencyLevel();
        RxGatewayStoreModel storeModel = new RxGatewayStoreModel(
            clientContext,
            sessionContainer,
            ConsistencyLevel.SESSION,
            QueryCompatibilityMode.Default,
            new UserAgentContainer(),
            globalEndpointManager,
            httpClient,
            ApiType.SQL,
            null);
        storeModel.setGatewayServiceConfigurationReader(configReader);
        return storeModel;
    }

    enum SessionTokenType {
        NONE, // no session token applied
        USER, // userControlled session token
        SDK  // SDK maintained session token
    }
}
