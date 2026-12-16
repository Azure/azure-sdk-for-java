// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.cosmos.rx;

import com.azure.cosmos.CosmosAsyncClient;
import com.azure.cosmos.CosmosAsyncDatabase;
import com.azure.cosmos.CosmosBridgeInternal;
import com.azure.cosmos.CosmosDiagnostics;
import com.azure.cosmos.CosmosDiagnosticsContext;
import com.azure.cosmos.CosmosDiagnosticsRequestInfo;
import com.azure.cosmos.CosmosException;
import com.azure.cosmos.implementation.Configs;
import com.azure.cosmos.implementation.DatabaseAccount;
import com.azure.cosmos.implementation.DatabaseAccountLocation;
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
import com.azure.cosmos.implementation.ThinClientStoreModel;
import com.azure.cosmos.implementation.apachecommons.lang.tuple.ImmutablePair;
import com.azure.cosmos.implementation.directconnectivity.ReflectionUtils;
import com.azure.cosmos.implementation.directconnectivity.rntbd.RntbdConstants.RntbdRequestHeader;
import com.azure.cosmos.implementation.directconnectivity.rntbd.RntbdRequest;
import com.azure.cosmos.implementation.http.HttpRequest;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.mockito.Mockito;
import org.testng.ITestContext;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Shared E2E plumbing and invariant helpers for Gateway V1 / V2 compound session token tests.
 * Intentionally package-private and not named {@code *Test} so TestNG/Failsafe never discovers it as a test class.
 */
final class GatewaySessionTokenE2ETestSupport {
    static final Duration WAIT = Duration.ofSeconds(60);
    static final int OVERSIZED_TOKEN_MIN_BYTES = 68 * 1024;
    static final String THIN_CLIENT_PORT_INDICATOR = ":10250";

    private GatewaySessionTokenE2ETestSupport() {
    }

    static boolean resolveExpectedTransport(CosmosAsyncClient client, ITestContext context) {
        GlobalEndpointManager globalEndpointManager = ReflectionUtils.getGlobalEndpointManager(
            (RxDocumentClientImpl) CosmosBridgeInternal.getAsyncDocumentClient(client));
        DatabaseAccount account = globalEndpointManager.getLatestDatabaseAccount();
        Boolean thinClientFlag = Configs.isThinClientEnabled();
        boolean endpointProbeGroup = context != null
            && context.getIncludedGroups() != null
            && Arrays.asList(context.getIncludedGroups()).contains("thinclientEndpointProbe");
        if (Boolean.TRUE.equals(thinClientFlag)) {
            assertThat(account.getThinClientReadableLocations())
                .as("Account must advertise Gateway V2 when COSMOS.THINCLIENT_ENABLED=true")
                .isNotEmpty();
            return true;
        } else if (Boolean.FALSE.equals(thinClientFlag)) {
            assertThat(endpointProbeGroup)
                .as("thinclientEndpointProbe group must not force COSMOS.THINCLIENT_ENABLED=false")
                .isFalse();
            return false;
        } else if (endpointProbeGroup) {
            assertThat(account.getThinClientReadableLocations())
                .as("Account must advertise Gateway V2 in thinclientEndpointProbe group")
                .isNotEmpty();
            awaitThinClientProbe(client);
            return true;
        } else {
            Collection<DatabaseAccountLocation> thinLocations = account.getThinClientReadableLocations();
            if (thinLocations != null && !thinLocations.isEmpty()) {
                awaitThinClientProbe(client);
                return true;
            }
            return false;
        }
    }

    static List<String> readableRegions(CosmosAsyncClient client, boolean useThinClient) {
        GlobalEndpointManager globalEndpointManager = ReflectionUtils.getGlobalEndpointManager(
            (RxDocumentClientImpl) CosmosBridgeInternal.getAsyncDocumentClient(client));
        DatabaseAccount account = globalEndpointManager.getLatestDatabaseAccount();
        Iterable<DatabaseAccountLocation> readableLocations = useThinClient
            ? account.getThinClientReadableLocations()
            : account.getReadableLocations();
        List<String> regions = new ArrayList<>();
        if (readableLocations != null) {
            for (DatabaseAccountLocation location : readableLocations) {
                regions.add(location.getName());
            }
        }
        return regions;
    }

    static void awaitThinClientProbe(CosmosAsyncClient client) {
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

    static void assertExpectedTransportUsed(CosmosDiagnostics diagnostics, boolean useThinClient) {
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

    static void assertAttemptsUseExpectedTransport(
        List<ImmutablePair<URI, String>> attempts,
        boolean useThinClient) {

        assertThat(attempts).isNotEmpty().allSatisfy(attempt -> {
            assertThat(attempt.getLeft().getScheme()).isEqualTo("https");
            if (useThinClient) {
                assertThat(attempt.getLeft().getPort()).isEqualTo(10250);
            } else {
                assertThat(attempt.getLeft().getPort()).isNotEqualTo(10250);
            }
        });
    }

    static void assertScopedSuccess(
        CosmosDiagnostics diagnostics,
        boolean useThinClient,
        String preservedOptionsToken,
        String originalToken) {

        assertExpectedTransportUsed(diagnostics, useThinClient);
        String diagnosticsText = diagnostics.toString();
        assertThat(diagnosticsText).doesNotContain("could not be evaluated");
        assertThat(diagnosticsText).doesNotContain(originalToken);
        assertThat(preservedOptionsToken).isEqualTo(originalToken);
    }

    static void assertUnmatchedFallback(
        CosmosDiagnostics diagnostics,
        boolean useThinClient,
        String preservedOptionsToken,
        String originalToken) {

        assertExpectedTransportUsed(diagnostics, useThinClient);
        String diagnosticsText = diagnostics.toString();
        assertThat(diagnosticsText).doesNotContain(originalToken);
        assertThat(diagnosticsText).contains("could not be evaluated", "truncated, length=" + originalToken.length());
        assertThat(preservedOptionsToken).isEqualTo(originalToken);
    }

    static void assertReadSessionNotAvailable(Throwable thrown, boolean useThinClient) {
        assertThat(thrown).isInstanceOfSatisfying(CosmosException.class, error -> {
            assertThat(error.getStatusCode()).isEqualTo(404);
            assertThat(error.getSubStatusCode()).isEqualTo(HttpConstants.SubStatusCodes.READ_SESSION_NOT_AVAILABLE);
            assertExpectedTransportUsed(error.getDiagnostics(), useThinClient);
            assertThat(error.getDiagnostics().toString()).doesNotContain("could not be evaluated");
        });
    }

    static String buildOversizedCompoundToken(Map<String, ISessionToken> realTokens, int minLength) {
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

    static ISessionToken createAdvancedBarrierToken(ISessionToken parentToken, ISessionToken childToken) {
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

    static String decodeRntbdSessionToken(byte[] body) {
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

    static void cleanupDatabaseOrContainers(String databaseId, boolean createdOwnDatabase, String... containerIds) {
        if (databaseId == null) {
            return;
        }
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
                for (String containerId : containerIds) {
                    if (containerId != null) {
                        TestSuiteBase.safeDeleteCollection(database, containerId);
                    }
                }
            }
        }
    }

    static final class WireTokenRecorder implements AutoCloseable {
        private final RxDocumentClientImpl client;
        private final boolean thinClient;
        private final RxStoreModel originalProxy;
        private final RxStoreModel originalStoreModel;
        final List<String> wireTokens = new CopyOnWriteArrayList<>();
        final List<String> originalTokensSeen = new CopyOnWriteArrayList<>();

        WireTokenRecorder(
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
                        byte[] body = wireRequest.body().single().block();
                        wireTokens.add(decodeRntbdSessionToken(body));
                        return wireRequest.withBody(Flux.just(body));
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
}
