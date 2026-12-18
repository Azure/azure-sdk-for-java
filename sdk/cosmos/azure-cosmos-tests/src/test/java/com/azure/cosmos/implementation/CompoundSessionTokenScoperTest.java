// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.cosmos.implementation;

import com.azure.cosmos.ConsistencyLevel;
import com.azure.cosmos.CosmosException;
import com.azure.cosmos.implementation.caches.RxClientCollectionCache;
import com.azure.cosmos.implementation.caches.RxPartitionKeyRangeCache;
import com.azure.cosmos.implementation.directconnectivity.GatewayServiceConfigurationReader;
import com.azure.cosmos.implementation.http.HttpClient;
import com.azure.cosmos.implementation.http.HttpHeaders;
import com.azure.cosmos.implementation.http.HttpRequest;
import com.azure.cosmos.implementation.http.HttpResponse;
import com.azure.cosmos.implementation.routing.CollectionRoutingMap;
import com.azure.cosmos.implementation.routing.PartitionKeyInternal;
import com.azure.cosmos.implementation.routing.PartitionKeyRangeIdentity;
import com.azure.cosmos.implementation.routing.Range;
import com.azure.cosmos.implementation.routing.RegionalRoutingContext;
import com.azure.cosmos.models.PartitionKeyDefinition;
import com.azure.cosmos.models.PartitionKind;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.PooledByteBufAllocator;
import io.netty.buffer.Unpooled;
import org.mockito.Mockito;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static com.azure.cosmos.implementation.TestUtils.mockDiagnosticsClientContext;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;

public class CompoundSessionTokenScoperTest {
    private static final int TIMEOUT = 10000;
    private static final String COLLECTION_RID = "ccZ1ANCszwk=";
    private static final URI DOC_URI = URI.create("https://localhost/dbs/db/colls/col/docs/doc1");
    private static final URI DOCS_URI = URI.create("https://localhost/dbs/db/colls/col/docs");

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
        PartitionKeyRange targetRange = new PartitionKeyRange("1", "05C1D0", "FF");
        ScoperFixture fixture = ScoperFixture.singleRange(targetRange, null);

        String originalToken = "0:1#10#1=10,1:1#20#1=20,2:1#30#1=30";
        RxDocumentServiceRequest request = createPointRequest(fixture.clientContext, operationType, originalToken);

        fixture.storeModel.performRequestInternal(request, DOC_URI).block();

        assertScopedSuccess(fixture.lastSentRequest(), request, originalToken, "1:1#20#1=20", fixture.rangeCache, 0);
        assertThat(request.requestContext.resolvedPartitionKeyRange).isSameAs(targetRange);
        assertThat(request.requestContext.sessionToken).isEqualTo(SessionTokenHelper.parse("1#20#1=20"));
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

        PartitionKeyDefinition definition = new PartitionKeyDefinition();
        definition.setKind(PartitionKind.MULTI_HASH);
        definition.setPaths(Arrays.asList("/tenantId", "/userId"));
        DocumentCollection collection = new DocumentCollection();
        collection.setResourceId(COLLECTION_RID);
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

        ScoperFixture fixture = ScoperFixture.withMaps(collection, routingMap, routingMap);

        String originalToken = "0:1#10#1=10,1:1#20#1=20";
        RxDocumentServiceRequest request = RxDocumentServiceRequest.createFromName(
            fixture.clientContext, OperationType.Query, "/dbs/db/colls/col/docs", ResourceType.Document);
        request.setResponseTimeout(Duration.ofMillis(TIMEOUT));
        // Partial HPK (1 of 2 components) must NOT be hashed as a full point key.
        request.setPartitionKeyInternal(PartitionKeyInternal.fromObjectArray(Collections.singletonList("tenant-0"), true));
        request.getHeaders().put(HttpConstants.HttpHeaders.READ_FEED_KEY_TYPE, "effectivepartitionkeyrange");
        request.getHeaders().put(HttpConstants.HttpHeaders.START_EPK, "05C1D8");
        request.getHeaders().put(HttpConstants.HttpHeaders.END_EPK, "05C1DC");
        request.getHeaders().put(HttpConstants.HttpHeaders.SESSION_TOKEN, originalToken);

        fixture.storeModel.performRequestInternal(request, DOCS_URI).block();

        assertThat(request.getEffectivePartitionKey()).isNull();
        Mockito.verify(routingMap, Mockito.never()).getRangeByEffectivePartitionKey(Mockito.anyString());
        if (expectedWireToken != null) {
            assertScopedSuccess(fixture.lastSentRequest(), request, originalToken, expectedWireToken, fixture.rangeCache, 0);
            assertThat(request.requestContext.resolvedPartitionKeyRange).isSameAs(range1);
        } else {
            assertUnmatchedFallback(fixture.lastSentRequest(), request, originalToken, fixture.rangeCache, "multi-range EPK");
            assertThat(request.requestContext.resolvedPartitionKeyRange).isNull();
        }
    }

    @Test(groups = "unit")
    public void compoundSessionTokenStaleParentCacheRefreshesOnceOnSplit() throws Exception {
        PartitionKeyRange staleParent = new PartitionKeyRange("0", "", "FF");
        PartitionKeyRange splitChild = new PartitionKeyRange("1", "", "05C1D0", Collections.singletonList("0"));
        ScoperFixture fixture = ScoperFixture.singleRange(staleParent, splitChild);

        String originalToken = "1:1#10#1=10,2:1#20#1=20";
        RxDocumentServiceRequest request = createPointRequest(fixture.clientContext, OperationType.Read, originalToken);

        fixture.storeModel.performRequestInternal(request, DOC_URI).block();

        assertScopedSuccess(fixture.lastSentRequest(), request, originalToken, "1:1#10#1=10", fixture.rangeCache, 1);
        assertThat(request.requestContext.resolvedPartitionKeyRange).isSameAs(splitChild);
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

        PartitionKeyRange child = new PartitionKeyRange("1", "", "05C1D0", Collections.singletonList("0"));
        ScoperFixture fixture = ScoperFixture.singleRange(child, child);

        RxDocumentServiceRequest request = createIdentityRequest(fixture.clientContext, "1", originalToken);

        fixture.storeModel.performRequestInternal(request, DOC_URI).block();

        assertScopedSuccess(fixture.lastSentRequest(), request, originalToken, expectedWireToken, fixture.rangeCache, 1);
        assertThat(request.requestContext.resolvedPartitionKeyRange).isSameAs(child);
        assertThat(request.requestContext.sessionToken).isEqualTo(SessionTokenHelper.parse(expectedParsedToken));
    }

    @Test(groups = "unit")
    public void compoundSessionTokenStaleIntermediateRangeRefreshesInsteadOfUsingParent() throws Exception {
        PartitionKeyRange staleIntermediate = new PartitionKeyRange("1", "", "05C1D0", Collections.singletonList("0"));
        PartitionKeyRange grandchild = new PartitionKeyRange("3", "", "05C1B0", Arrays.asList("0", "1"));
        ScoperFixture fixture = ScoperFixture.singleRange(staleIntermediate, grandchild);

        String originalToken = "0:1#10#1=10,3:1#50#1=50";
        RxDocumentServiceRequest request = createPointRequest(fixture.clientContext, OperationType.Read, originalToken);

        fixture.storeModel.performRequestInternal(request, DOC_URI).block();

        assertScopedSuccess(fixture.lastSentRequest(), request, originalToken, "3:1#50#1=50", fixture.rangeCache, 1);
        assertThat(request.requestContext.resolvedPartitionKeyRange).isSameAs(grandchild);
    }

    @DataProvider(name = "mergedCompoundTokens")
    public Object[][] mergedCompoundTokens() {
        return new Object[][] {
            {"semicolon delimiter", "0:1#10#1=10;1:1#20#1=20", "1", null, "1:1#20#1=20", false},
            {"mixed comma and semicolon delimiters", "0:1#10#1=10,1:1#20#1=20;2:1#30#1=30", "1", null, "1:1#20#1=20", false},
            {"duplicate target merged to max", "0:1#10#1=10,0:1#20#1=20,1:1#5#1=5", "0", null, "0:1#20#1=20", false},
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

        PartitionKeyRange target = new PartitionKeyRange(
            targetId, "", "FF", parentId == null ? null : Collections.singletonList(parentId));
        ScoperFixture fixture = ScoperFixture.singleRange(target, target);

        RxDocumentServiceRequest request = createIdentityRequest(fixture.clientContext, targetId, originalToken);

        fixture.storeModel.performRequestInternal(request, DOC_URI).block();

        assertScopedSuccess(
            fixture.lastSentRequest(), request, originalToken, expectedWireToken, fixture.rangeCache, expectRefresh ? 1 : 0);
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

        CollectionRoutingMap cached = Mockito.mock(CollectionRoutingMap.class);
        ScoperFixture fixture = ScoperFixture.withRawHolders(
            nullCollection ? null : defaultCollection(),
            nullCachedMap ? null : cached,
            nullRefreshedMap ? null : cached);

        String originalToken = "8:1#10#1=10,9:1#20#1=20";
        RxDocumentServiceRequest request = createIdentityRequest(fixture.clientContext, "0", originalToken);

        assertFailFastWithoutWireSend(
            fixture.storeModel.performRequestInternal(request, DOC_URI),
            expectedError,
            fixture.httpClient,
            request,
            originalToken);
    }

    @Test(groups = "unit")
    public void compoundSessionTokenParentBarrierFailsFastWhenRefreshReturnsNullRoutingMap() throws Exception {
        PartitionKeyRange child = new PartitionKeyRange("1", "", "05C1D0", Collections.singletonList("0"));
        CollectionRoutingMap cached = mockRoutingMapForRange(child);
        ScoperFixture fixture = ScoperFixture.withRawHolders(defaultCollection(), cached, null);

        String originalToken = "0:1#1000000#1=1000000,9:1#20#1=20";
        RxDocumentServiceRequest request = createIdentityRequest(fixture.clientContext, "1", originalToken);

        assertFailFastWithoutWireSend(
            fixture.storeModel.performRequestInternal(request, DOC_URI),
            CollectionRoutingMapNotFoundException.class,
            fixture.httpClient,
            request,
            originalToken);

        Mockito.verify(fixture.rangeCache, Mockito.times(1)).tryLookupAsync(
            Mockito.any(), Mockito.eq(COLLECTION_RID), Mockito.isNull(), Mockito.eq(false), Mockito.any());
        Mockito.verify(fixture.rangeCache, Mockito.times(1)).tryLookupAsync(
            Mockito.any(), Mockito.eq(COLLECTION_RID), Mockito.eq(cached), Mockito.eq(true), Mockito.any());
    }

    @Test(groups = "unit")
    public void compoundSessionTokenCacheExceptionStillPropagates() throws Exception {
        DiagnosticsClientContext clientContext = mockDiagnosticsClientContext();
        HttpClient httpClient = Mockito.mock(HttpClient.class);
        RxGatewayStoreModel storeModel = createGatewayModel(clientContext, httpClient);

        RxClientCollectionCache collectionCache = Mockito.mock(RxClientCollectionCache.class);
        RxPartitionKeyRangeCache rangeCache = Mockito.mock(RxPartitionKeyRangeCache.class);
        Mockito.when(collectionCache.resolveCollectionAsync(Mockito.any(), Mockito.any()))
            .thenReturn(Mono.error(new IllegalStateException("cache failure")));
        storeModel.setCollectionCache(collectionCache);
        storeModel.setPartitionKeyRangeCache(rangeCache);

        String originalToken = "0:1#10#1=10,1:1#20#1=20";
        RxDocumentServiceRequest request = RxDocumentServiceRequest.createFromName(
            clientContext, OperationType.Read, "/dbs/db/colls/col/docs/doc1", ResourceType.Document);
        request.setResponseTimeout(Duration.ofMillis(TIMEOUT));
        request.getHeaders().put(HttpConstants.HttpHeaders.SESSION_TOKEN, originalToken);

        StepVerifier.create(storeModel.performRequestInternal(request, DOC_URI))
            .expectErrorMessage("cache failure")
            .verify(Duration.ofMillis(TIMEOUT));
        Mockito.verify(httpClient, Mockito.never()).send(any(), any());
    }

    @DataProvider(name = "unmatchedCompoundCases")
    public Object[][] unmatchedCompoundCases() {
        return new Object[][] {
            {"unrelated ranges only", "8:1#10#1=10,9:1#20#1=20", "0", null, true, true},
            {"unrelated ranges with parent", "8:1#10#1=10,9:1#20#1=20", "1", "0", true, true},
            {"missing target in request", "0:1#10#1=10,1:1#20#1=20", "0", null, true, false},
            {"missing target in routing map", "0:1#10#1=10,1:1#20#1=20", "0", null, false, true}
        };
    }

    @Test(groups = "unit", dataProvider = "unmatchedCompoundCases")
    public void compoundSessionTokenUnmatchedOmitsWireHeaderAndRecordsEvaluation(
        String description,
        String originalToken,
        String targetId,
        String parentId,
        boolean hasTargetInMap,
        boolean setIdentity) throws Exception {

        PartitionKeyRange target = new PartitionKeyRange(
            targetId, "", "FF", parentId == null ? null : Collections.singletonList(parentId));
        CollectionRoutingMap cached = hasTargetInMap ? mockRoutingMapForRange(target) : Mockito.mock(CollectionRoutingMap.class);
        CollectionRoutingMap refreshed = hasTargetInMap ? mockRoutingMapForRange(target) : Mockito.mock(CollectionRoutingMap.class);
        ScoperFixture fixture = ScoperFixture.withMaps(defaultCollection(), cached, refreshed);

        RxDocumentServiceRequest request = RxDocumentServiceRequest.createFromName(
            fixture.clientContext, OperationType.Read, "/dbs/db/colls/col/docs/doc1", ResourceType.Document);
        request.setResponseTimeout(Duration.ofMillis(TIMEOUT));
        request.requestContext.resolvedCollectionRid = COLLECTION_RID;
        request.requestContext.sessionToken = SessionTokenHelper.parse("1#99#1=99");
        if (setIdentity) {
            request.setPartitionKeyRangeIdentity(new PartitionKeyRangeIdentity(targetId));
        }
        request.getHeaders().put(HttpConstants.HttpHeaders.SESSION_TOKEN, originalToken);

        fixture.storeModel.performRequestInternal(request, DOC_URI).block();

        assertUnmatchedFallback(fixture.lastSentRequest(), request, originalToken, fixture.rangeCache, description);
        assertThat(request.requestContext.getSessionTokenEvaluationResults())
            .as(description)
            .allSatisfy(entry -> assertThat(entry).contains(originalToken, "could not be evaluated"));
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
        PartitionKeyRange range0 = new PartitionKeyRange("0", "", "FF");
        CollectionRoutingMap routingMap = mockRoutingMapForRange(range0);
        ScoperFixture fixture = ScoperFixture.withRawHolders(defaultCollection(), routingMap, routingMap);

        RxDocumentServiceRequest request = createIdentityRequest(fixture.clientContext, "0", malformedToken);

        StepVerifier.create(fixture.storeModel.performRequestInternal(request, DOC_URI))
            .expectErrorSatisfies(error -> {
                assertThat(error).isInstanceOf(BadRequestException.class);
                assertThat(((CosmosException) error).getStatusCode()).isEqualTo(HttpConstants.StatusCodes.BADREQUEST);
            })
            .verify(Duration.ofMillis(TIMEOUT));

        Mockito.verify(fixture.httpClient, Mockito.never()).send(any(), any());
        assertThat(request.getHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN)).isEqualTo(malformedToken);
    }

    @Test(groups = "unit")
    public void compoundSessionTokenPreservedAcrossRetriesAndAvailabilityHedgeClones() throws Exception {
        DiagnosticsClientContext clientContext = mockDiagnosticsClientContext();
        List<HttpRequest> sentRequests = new ArrayList<>();
        HttpClient httpClient = mockSequenceHttpClient(
            sentRequests,
            Arrays.asList(
                mockHttpResponse(200, new HttpHeaders(), Unpooled.EMPTY_BUFFER),
                mockHttpResponse(200, new HttpHeaders(), Unpooled.EMPTY_BUFFER),
                mockHttpResponse(200, new HttpHeaders(), Unpooled.EMPTY_BUFFER)));

        RxGatewayStoreModel storeModel = createGatewayModel(clientContext, httpClient);
        DocumentCollection collection = defaultCollection();

        PartitionKeyRange parentRange = new PartitionKeyRange("0", "", "FF");
        PartitionKeyRange childRange = new PartitionKeyRange("1", "", "05C1D0", Collections.singletonList("0"));
        CollectionRoutingMap mapBeforeSplit = mockRoutingMapForRange(parentRange);
        CollectionRoutingMap mapAfterSplit = mockRoutingMapForRange(childRange);

        AtomicReference<CollectionRoutingMap> activeMap = new AtomicReference<>(mapBeforeSplit);
        RxClientCollectionCache collectionCache = Mockito.mock(RxClientCollectionCache.class);
        RxPartitionKeyRangeCache rangeCache = Mockito.mock(RxPartitionKeyRangeCache.class);
        Mockito.when(collectionCache.resolveCollectionAsync(Mockito.any(), Mockito.any()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(collection)));
        Mockito.when(rangeCache.tryLookupAsync(
            Mockito.any(), Mockito.eq(COLLECTION_RID), Mockito.isNull(), Mockito.eq(false), Mockito.any()))
            .thenAnswer(inv -> Mono.just(new Utils.ValueHolder<>(activeMap.get())));
        storeModel.setCollectionCache(collectionCache);
        storeModel.setPartitionKeyRangeCache(rangeCache);

        String originalToken = "0:1#10#1=10,1:1#20#1=20";
        RxDocumentServiceRequest primary = createPointRequest(clientContext, OperationType.Read, originalToken);

        storeModel.performRequestInternal(primary, DOC_URI).block();
        RxDocumentServiceRequest hedgeClone = primary.clone();

        activeMap.set(mapAfterSplit);
        storeModel.performRequestInternal(primary, DOC_URI).block();
        storeModel.performRequestInternal(hedgeClone, DOC_URI).block();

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

    @DataProvider(name = "directPartitionKeyRangeIdHeaders")
    public Object[][] directPartitionKeyRangeIdHeaders() {
        return new Object[][] {
            {"1"},
            {"ccZ1ANCszwk=,1"}
        };
    }

    @Test(groups = "unit", dataProvider = "directPartitionKeyRangeIdHeaders")
    public void compoundSessionTokenResolvesDirectPartitionKeyRangeIdHeader(String headerValue) throws Exception {
        PartitionKeyRange range1 = new PartitionKeyRange("1", "05C1D0", "FF");
        ScoperFixture fixture = ScoperFixture.singleRange(range1, null);

        String originalToken = "0:1#10#1=10,1:1#20#1=20";
        RxDocumentServiceRequest request = RxDocumentServiceRequest.createFromName(
            fixture.clientContext, OperationType.Query, "/dbs/db/colls/col/docs", ResourceType.Document);
        request.setResponseTimeout(Duration.ofMillis(TIMEOUT));
        request.getHeaders().put(HttpConstants.HttpHeaders.PARTITION_KEY_RANGE_ID, headerValue);
        request.getHeaders().put(HttpConstants.HttpHeaders.SESSION_TOKEN, originalToken);
        assertThat(request.getPartitionKeyRangeIdentity()).isNull();

        fixture.storeModel.performRequestInternal(request, DOCS_URI).block();

        assertScopedSuccess(fixture.lastSentRequest(), request, originalToken, "1:1#20#1=20", fixture.rangeCache, 0);
        assertThat(request.requestContext.resolvedPartitionKeyRange).isSameAs(range1);
    }

    @Test(groups = "unit")
    public void systemKeyContainerWithEmptyPartitionKeyScopesExplicitCompoundSessionToken() throws Exception {
        DocumentCollection collection = new DocumentCollection(
            "{\"id\":\"col\",\"_rid\":\"ccZ1ANCszwk=\",\"partitionKey\":{\"paths\":[\"/_partitionKey\"],\"kind\":\"Hash\",\"systemKey\":true}}");
        PartitionKeyRange range0 = new PartitionKeyRange("0", "", "FF");
        ScoperFixture fixture = ScoperFixture.withMaps(collection, mockRoutingMapForRange(range0), null);

        String originalToken = "0:1#10#1=10,1:1#20#1=20";
        RxDocumentServiceRequest request = RxDocumentServiceRequest.createFromName(
            fixture.clientContext, OperationType.Read, "/dbs/db/colls/col/docs/doc1", ResourceType.Document);
        request.setResponseTimeout(Duration.ofMillis(TIMEOUT));
        request.setPartitionKeyInternal(PartitionKeyInternal.Empty);
        request.getHeaders().put(HttpConstants.HttpHeaders.SESSION_TOKEN, originalToken);

        fixture.storeModel.performRequestInternal(request, DOC_URI).block();

        assertScopedSuccess(fixture.lastSentRequest(), request, originalToken, "0:1#10#1=10", fixture.rangeCache, 0);
        assertThat(request.requestContext.resolvedPartitionKeyRange).isSameAs(range0);
    }

    @Test(groups = "unit")
    public void step5StaleParentSplitLagging200RetriesOnceWithChildToken() throws Exception {
        ByteBuf staleBody = PooledByteBufAllocator.DEFAULT.buffer();
        staleBody.writeCharSequence("{\"id\":\"stale\"}", StandardCharsets.UTF_8);
        ByteBuf freshBody = PooledByteBufAllocator.DEFAULT.buffer();
        freshBody.writeCharSequence("{\"id\":\"fresh\"}", StandardCharsets.UTF_8);

        ScoperFixture fixture = ScoperFixture.forStaleSplit(
            "0",
            "1",
            Collections.singletonList("0"),
            false,
            Arrays.asList(
                mockHttpResponse(200, headersWithRangeAndToken("ccZ1ANCszwk=,1", "1:1#150#1=150"), staleBody),
                mockHttpResponse(200, headersWithRangeAndToken("1", "1:1#200#1=200"), freshBody)));

        String originalToken = "0:1#100#1=100,1:1#200#1=200";
        RxDocumentServiceRequest request = createPointRequest(fixture.clientContext, OperationType.Read, originalToken);

        RxDocumentServiceResponse response = fixture.storeModel.performRequestInternal(request, DOC_URI).block();

        assertThat(fixture.sentRequests).hasSize(2);
        assertThat(fixture.sentRequests.get(0).headers().value(HttpConstants.HttpHeaders.SESSION_TOKEN))
            .isEqualTo("0:1#100#1=100");
        assertScopedSuccess(fixture.sentRequests.get(1), request, originalToken, "1:1#200#1=200", fixture.rangeCache, 1);
        assertThat(response).isNotNull();
        assertThat(response.getResponseBody().get("id").asText()).isEqualTo("fresh");
        assertThat(response.getResponseHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN))
            .isEqualTo("1:1#200#1=200");
        assertThat(staleBody.refCnt()).isZero();
    }

    @Test(groups = "unit")
    public void step5StaleParentSplitCaughtUp200SkipsRetry() throws Exception {
        ScoperFixture fixture = ScoperFixture.forStaleSplit(
            "0",
            "1",
            Collections.singletonList("0"),
            false,
            Collections.singletonList(
                mockHttpResponse(200, headersWithRangeAndToken("1", "1:1#250#1=250"), Unpooled.EMPTY_BUFFER)));

        String originalToken = "0:1#100#1=100,1:1#200#1=200";
        RxDocumentServiceRequest request = createPointRequest(fixture.clientContext, OperationType.Read, originalToken);

        RxDocumentServiceResponse response = fixture.storeModel.performRequestInternal(request, DOC_URI).block();

        assertThat(fixture.sentRequests).hasSize(1);
        assertScopedSuccess(fixture.sentRequests.get(0), request, originalToken, "0:1#100#1=100", fixture.rangeCache, 1);
        assertThat(response).isNotNull();
        assertThat(response.getResponseHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN))
            .isEqualTo("1:1#250#1=250");
        assertThat(request.requestContext.resolvedPartitionKeyRange.getId()).isEqualTo("1");
    }

    @Test(groups = "unit")
    public void step5StaleParentSplitLagging404OnReadRetriesOnceAndDoesNotRetry404_1002() throws Exception {
        ScoperFixture fixture = ScoperFixture.forStaleSplit(
            "0",
            "1",
            Collections.singletonList("0"),
            false,
            Arrays.asList(
                mockHttpResponse(
                    404,
                    headersWithRangeAndToken("1", "1:1#150#1=150"),
                    Unpooled.wrappedBuffer("{\"code\":\"NotFound\"}".getBytes(StandardCharsets.UTF_8))),
                mockHttpResponse(200, headersWithRangeAndToken("1", "1:1#200#1=200"), Unpooled.EMPTY_BUFFER)));

        String originalToken = "0:1#100#1=100,1:1#200#1=200";
        RxDocumentServiceRequest request = createPointRequest(fixture.clientContext, OperationType.Read, originalToken);

        RxDocumentServiceResponse response = fixture.storeModel.performRequestInternal(request, DOC_URI).block();

        assertThat(fixture.sentRequests).hasSize(2);
        assertThat(fixture.sentRequests.get(0).headers().value(HttpConstants.HttpHeaders.SESSION_TOKEN))
            .isEqualTo("0:1#100#1=100");
        assertScopedSuccess(fixture.sentRequests.get(1), request, originalToken, "1:1#200#1=200", fixture.rangeCache, 1);
        assertThat(response).isNotNull();
        assertThat(response.getStatusCode()).isEqualTo(200);

        // 404/1002 (READ_SESSION_NOT_AVAILABLE) must NOT be retried by Step 5.
        HttpHeaders headers1002 = headersWithRangeAndToken("1", "1:1#150#1=150");
        headers1002.set(
            HttpConstants.HttpHeaders.SUB_STATUS,
            String.valueOf(HttpConstants.SubStatusCodes.READ_SESSION_NOT_AVAILABLE));
        ScoperFixture fixture1002 = ScoperFixture.forStaleSplit(
            "0",
            "1",
            Collections.singletonList("0"),
            false,
            Collections.singletonList(mockHttpResponse(
                404, headers1002, Unpooled.wrappedBuffer("{\"code\":\"NotFound\"}".getBytes(StandardCharsets.UTF_8)))));

        RxDocumentServiceRequest request1002 = createPointRequest(fixture1002.clientContext, OperationType.Read, originalToken);
        StepVerifier.create(fixture1002.storeModel.performRequestInternal(request1002, DOC_URI))
            .expectErrorSatisfies(t -> {
                assertThat(t).isInstanceOf(CosmosException.class);
                CosmosException ce = (CosmosException) t;
                assertThat(ce.getStatusCode()).isEqualTo(404);
                assertThat(ce.getSubStatusCode()).isEqualTo(HttpConstants.SubStatusCodes.READ_SESSION_NOT_AVAILABLE);
            })
            .verify(Duration.ofMillis(TIMEOUT));
        assertThat(fixture1002.sentRequests).hasSize(1);
        Mockito.verify(fixture1002.rangeCache, Mockito.never()).tryLookupAsync(
            Mockito.any(), Mockito.eq(COLLECTION_RID), Mockito.notNull(), Mockito.eq(true), Mockito.any());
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
    public void step5NeverRetriesAnyWriteOperation(OperationType operationType, int statusCode) throws Exception {
        ByteBuf body = statusCode >= 400
            ? Unpooled.wrappedBuffer("{\"code\":\"Err\"}".getBytes(StandardCharsets.UTF_8))
            : Unpooled.EMPTY_BUFFER;
        ScoperFixture fixture = ScoperFixture.forStaleSplit(
            "0",
            "1",
            Collections.singletonList("0"),
            false,
            Collections.singletonList(
                mockHttpResponse(statusCode, headersWithRangeAndToken("1", "1:1#150#1=150"), body)));
        fixture.storeModel.setUseMultipleWriteLocations(true);

        String originalToken = "0:1#100#1=100,1:1#200#1=200";
        RxDocumentServiceRequest request = createPointRequest(fixture.clientContext, operationType, originalToken);

        if (statusCode < 400) {
            RxDocumentServiceResponse response = fixture.storeModel.performRequestInternal(request, DOC_URI).block();
            assertThat(response).isNotNull();
            assertThat(response.getStatusCode()).isEqualTo(statusCode);
        } else {
            StepVerifier.create(fixture.storeModel.performRequestInternal(request, DOC_URI))
                .expectErrorSatisfies(t -> {
                    assertThat(t).isInstanceOf(CosmosException.class);
                    assertThat(((CosmosException) t).getStatusCode()).isEqualTo(statusCode);
                })
                .verify(Duration.ofMillis(TIMEOUT));
        }

        assertThat(fixture.sentRequests).hasSize(1);
        Mockito.verify(fixture.rangeCache, Mockito.never()).tryLookupAsync(
            Mockito.any(), Mockito.eq(COLLECTION_RID), Mockito.notNull(), Mockito.eq(true), Mockito.any());
    }

    @Test(groups = "unit")
    public void step5StalePreMergeMultiParentLagging200MergesParentsAndRetriesOnce() throws Exception {
        ScoperFixture fixture = ScoperFixture.forStaleSplit(
            "0",
            "2",
            Arrays.asList("0", "1"),
            false,
            Arrays.asList(
                mockHttpResponse(200, headersWithRangeAndToken("2", "2:1#120#1=120"), Unpooled.EMPTY_BUFFER),
                mockHttpResponse(200, headersWithRangeAndToken("2", "2:1#150#1=150"), Unpooled.EMPTY_BUFFER)));

        String originalToken = "0:1#100#1=100,1:1#150#1=150";
        RxDocumentServiceRequest request = createPointRequest(fixture.clientContext, OperationType.Read, originalToken);

        RxDocumentServiceResponse response = fixture.storeModel.performRequestInternal(request, DOC_URI).block();

        assertThat(fixture.sentRequests).hasSize(2);
        assertThat(fixture.sentRequests.get(0).headers().value(HttpConstants.HttpHeaders.SESSION_TOKEN))
            .isEqualTo("0:1#100#1=100");
        assertScopedSuccess(fixture.sentRequests.get(1), request, originalToken, "2:1#150#1=150", fixture.rangeCache, 1);
        assertThat(response).isNotNull();
        assertThat(response.getResponseHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN))
            .isEqualTo("2:1#150#1=150");
    }

    @Test(groups = "unit")
    public void step5SplitRefreshReturnsNullFailsFastWithCollectionRoutingMapNotFoundException() throws Exception {
        ByteBuf staleBody = PooledByteBufAllocator.DEFAULT.buffer();
        staleBody.writeCharSequence("{\"id\":\"stale\"}", StandardCharsets.UTF_8);

        ScoperFixture fixture = ScoperFixture.forStaleSplit(
            "0",
            "1",
            Collections.singletonList("0"),
            true,
            Collections.singletonList(
                mockHttpResponse(200, headersWithRangeAndToken("1", "1:1#150#1=150"), staleBody)));

        String originalToken = "0:1#100#1=100,1:1#200#1=200";
        RxDocumentServiceRequest request = createPointRequest(fixture.clientContext, OperationType.Read, originalToken);

        StepVerifier.create(fixture.storeModel.performRequestInternal(request, DOC_URI))
            .expectError(CollectionRoutingMapNotFoundException.class)
            .verify(Duration.ofMillis(TIMEOUT));

        assertThat(fixture.sentRequests).hasSize(1);
        assertThat(staleBody.refCnt()).isZero();
    }

    @Test(groups = "unit")
    public void step5FallsBackToResponseSessionTokenPrefixWhenPkRangeIdHeaderAbsent() throws Exception {
        HttpHeaders laggingHeaders = new HttpHeaders();
        laggingHeaders.set(HttpConstants.HttpHeaders.SESSION_TOKEN, "1:1#150#1=150");
        HttpHeaders freshHeaders = new HttpHeaders();
        freshHeaders.set(HttpConstants.HttpHeaders.SESSION_TOKEN, "1:1#200#1=200");

        ScoperFixture fixture = ScoperFixture.forStaleSplit(
            "0",
            "1",
            Collections.singletonList("0"),
            false,
            Arrays.asList(
                mockHttpResponse(200, laggingHeaders, Unpooled.EMPTY_BUFFER),
                mockHttpResponse(200, freshHeaders, Unpooled.EMPTY_BUFFER)));

        String originalToken = "0:1#100#1=100,1:1#200#1=200";
        RxDocumentServiceRequest request = createPointRequest(fixture.clientContext, OperationType.Read, originalToken);

        RxDocumentServiceResponse response = fixture.storeModel.performRequestInternal(request, DOC_URI).block();

        assertThat(fixture.sentRequests).hasSize(2);
        assertThat(fixture.sentRequests.get(0).headers().value(HttpConstants.HttpHeaders.SESSION_TOKEN))
            .isEqualTo("0:1#100#1=100");
        assertScopedSuccess(fixture.sentRequests.get(1), request, originalToken, "1:1#200#1=200", fixture.rangeCache, 1);
        assertThat(response).isNotNull();
        assertThat(response.getResponseHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN))
            .isEqualTo("1:1#200#1=200");
    }

    private static void assertScopedSuccess(
        HttpRequest wireRequest,
        RxDocumentServiceRequest request,
        String originalToken,
        String expectedWireToken,
        RxPartitionKeyRangeCache rangeCache,
        int expectedForcedRefreshes) {

        assertThat(wireRequest).isNotNull();
        assertThat(wireRequest.headers().value(HttpConstants.HttpHeaders.SESSION_TOKEN)).isEqualTo(expectedWireToken);
        assertThat(request.getHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN)).isEqualTo(originalToken);
        assertThat(request.requestContext.getSessionTokenEvaluationResults()).isEmpty();
        Mockito.verify(rangeCache, Mockito.times(expectedForcedRefreshes)).tryLookupAsync(
            Mockito.any(), Mockito.eq(COLLECTION_RID), Mockito.notNull(), Mockito.eq(true), Mockito.any());
    }

    private static void assertUnmatchedFallback(
        HttpRequest wireRequest,
        RxDocumentServiceRequest request,
        String originalToken,
        RxPartitionKeyRangeCache rangeCache,
        String description) {

        assertThat(wireRequest).as(description).isNotNull();
        assertThat(wireRequest.headers().value(HttpConstants.HttpHeaders.SESSION_TOKEN)).as(description).isNull();
        assertThat(request.getHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN))
            .as(description)
            .isEqualTo(originalToken);
        assertThat(request.requestContext.sessionToken).as(description).isNull();
        assertThat(request.requestContext.getSessionTokenEvaluationResults()).as(description).hasSize(1);
        Mockito.verify(rangeCache, Mockito.times(1)).tryLookupAsync(
            Mockito.any(), Mockito.eq(COLLECTION_RID), Mockito.notNull(), Mockito.eq(true), Mockito.any());
    }

    private static void assertFailFastWithoutWireSend(
        Mono<RxDocumentServiceResponse> result,
        Class<? extends Throwable> expectedError,
        HttpClient httpClient,
        RxDocumentServiceRequest request,
        String originalToken) {

        StepVerifier.create(result)
            .expectError(expectedError)
            .verify(Duration.ofMillis(TIMEOUT));
        Mockito.verify(httpClient, Mockito.never()).send(any(), any());
        assertThat(request.getHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN)).isEqualTo(originalToken);
    }

    private static DocumentCollection defaultCollection() {
        PartitionKeyDefinition definition = new PartitionKeyDefinition();
        definition.setPaths(Collections.singletonList("/pk"));
        DocumentCollection collection = new DocumentCollection();
        collection.setResourceId(COLLECTION_RID);
        collection.setPartitionKey(definition);
        return collection;
    }

    private static CollectionRoutingMap mockRoutingMapForRange(PartitionKeyRange range) {
        CollectionRoutingMap map = Mockito.mock(CollectionRoutingMap.class);
        Mockito.when(map.getRangeByEffectivePartitionKey(Mockito.anyString())).thenReturn(range);
        Mockito.when(map.getRangeByPartitionKeyRangeId(range.getId())).thenReturn(range);
        Mockito.when(map.tryGetRangeByPartitionKeyRangeId(range.getId())).thenReturn(range);
        return map;
    }

    private static HttpHeaders headersWithRangeAndToken(String pkRangeId, String sessionToken) {
        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpConstants.HttpHeaders.PARTITION_KEY_RANGE_ID, pkRangeId);
        headers.set(HttpConstants.HttpHeaders.SESSION_TOKEN, sessionToken);
        return headers;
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

    private static RxDocumentServiceRequest createIdentityRequest(
        DiagnosticsClientContext clientContext,
        String rangeId,
        String sessionToken) {

        RxDocumentServiceRequest request = RxDocumentServiceRequest.createFromName(
            clientContext, OperationType.Read, "/dbs/db/colls/col/docs/doc1", ResourceType.Document);
        request.setResponseTimeout(Duration.ofMillis(TIMEOUT));
        request.setPartitionKeyRangeIdentity(new PartitionKeyRangeIdentity(rangeId));
        request.getHeaders().put(HttpConstants.HttpHeaders.SESSION_TOKEN, sessionToken);
        return request;
    }

    private static HttpResponse mockHttpResponse(int statusCode, HttpHeaders headers, ByteBuf body) {
        return new HttpResponse() {
            @Override public int statusCode() { return statusCode; }
            @Override public String headerValue(String name) { return headers.value(name); }
            @Override public HttpHeaders headers() { return headers; }
            @Override public Mono<ByteBuf> body() {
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

    private static RxGatewayStoreModel createGatewayModel(
        DiagnosticsClientContext clientContext,
        HttpClient httpClient) throws Exception {

        GlobalEndpointManager globalEndpointManager = Mockito.mock(GlobalEndpointManager.class);
        Mockito.doReturn(new RegionalRoutingContext(new URI("https://localhost")))
            .when(globalEndpointManager).resolveServiceEndpoint(any());
        GatewayServiceConfigurationReader configReader = Mockito.mock(GatewayServiceConfigurationReader.class);
        Mockito.doReturn(ConsistencyLevel.SESSION).when(configReader).getDefaultConsistencyLevel();
        RxGatewayStoreModel storeModel = new RxGatewayStoreModel(
            clientContext,
            Mockito.mock(ISessionContainer.class),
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

    private static final class ScoperFixture {
        private final DiagnosticsClientContext clientContext;
        private final HttpClient httpClient;
        private final List<HttpRequest> sentRequests;
        private final RxGatewayStoreModel storeModel;
        private final RxPartitionKeyRangeCache rangeCache;

        private ScoperFixture(
            DiagnosticsClientContext clientContext,
            HttpClient httpClient,
            List<HttpRequest> sentRequests,
            RxGatewayStoreModel storeModel,
            RxPartitionKeyRangeCache rangeCache) {

            this.clientContext = clientContext;
            this.httpClient = httpClient;
            this.sentRequests = sentRequests;
            this.storeModel = storeModel;
            this.rangeCache = rangeCache;
        }

        private HttpRequest lastSentRequest() {
            return sentRequests.isEmpty() ? null : sentRequests.get(sentRequests.size() - 1);
        }

        private static ScoperFixture singleRange(
            PartitionKeyRange cachedRange,
            PartitionKeyRange refreshedRange) throws Exception {

            CollectionRoutingMap cached = mockRoutingMapForRange(cachedRange);
            CollectionRoutingMap refreshed = refreshedRange == null ? null : mockRoutingMapForRange(refreshedRange);
            return withMaps(defaultCollection(), cached, refreshed);
        }

        private static ScoperFixture withMaps(
            DocumentCollection collection,
            CollectionRoutingMap cached,
            CollectionRoutingMap refreshed) throws Exception {

            List<HttpRequest> sentRequests = new ArrayList<>();
            HttpClient httpClient = mockSequenceHttpClient(
                sentRequests,
                Collections.singletonList(mockHttpResponse(200, new HttpHeaders(), Unpooled.EMPTY_BUFFER)));
            return build(collection, cached, refreshed, false, httpClient, sentRequests);
        }

        private static ScoperFixture withRawHolders(
            DocumentCollection collection,
            CollectionRoutingMap cached,
            CollectionRoutingMap refreshed) throws Exception {

            HttpClient httpClient = Mockito.mock(HttpClient.class);
            return build(collection, cached, refreshed, true, httpClient, new ArrayList<>());
        }

        private static ScoperFixture forStaleSplit(
            String staleRangeId,
            String refreshedRangeId,
            List<String> refreshedParents,
            boolean nullOnRefresh,
            List<HttpResponse> responses) throws Exception {

            PartitionKeyRange staleRange = new PartitionKeyRange(staleRangeId, "", "FF");
            PartitionKeyRange refreshedRange = new PartitionKeyRange(refreshedRangeId, "", "FF", refreshedParents);
            CollectionRoutingMap cached = mockRoutingMapForRange(staleRange);
            CollectionRoutingMap refreshed = nullOnRefresh ? null : mockRoutingMapForRange(refreshedRange);
            List<HttpRequest> sentRequests = new ArrayList<>();
            HttpClient httpClient = mockSequenceHttpClient(sentRequests, responses);
            return build(defaultCollection(), cached, refreshed, nullOnRefresh, httpClient, sentRequests);
        }

        private static ScoperFixture build(
            DocumentCollection collection,
            CollectionRoutingMap cached,
            CollectionRoutingMap refreshed,
            boolean stubRefreshEvenIfNull,
            HttpClient httpClient,
            List<HttpRequest> sentRequests) throws Exception {

            DiagnosticsClientContext clientContext = mockDiagnosticsClientContext();
            RxGatewayStoreModel storeModel = createGatewayModel(clientContext, httpClient);
            RxClientCollectionCache collectionCache = Mockito.mock(RxClientCollectionCache.class);
            RxPartitionKeyRangeCache rangeCache = Mockito.mock(RxPartitionKeyRangeCache.class);

            Mockito.when(collectionCache.resolveCollectionAsync(Mockito.any(), Mockito.any()))
                .thenReturn(Mono.just(new Utils.ValueHolder<>(collection)));
            Mockito.when(rangeCache.tryLookupAsync(
                Mockito.any(), Mockito.eq(COLLECTION_RID), Mockito.isNull(), Mockito.eq(false), Mockito.any()))
                .thenReturn(Mono.just(new Utils.ValueHolder<>(cached)));
            if (refreshed != null || stubRefreshEvenIfNull) {
                Mockito.when(rangeCache.tryLookupAsync(
                    Mockito.any(), Mockito.eq(COLLECTION_RID), Mockito.eq(cached), Mockito.eq(true), Mockito.any()))
                    .thenReturn(Mono.just(new Utils.ValueHolder<>(refreshed)));
            }

            storeModel.setCollectionCache(collectionCache);
            storeModel.setPartitionKeyRangeCache(rangeCache);
            return new ScoperFixture(clientContext, httpClient, sentRequests, storeModel, rangeCache);
        }
    }
}
