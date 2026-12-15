// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.cosmos.implementation.directconnectivity.rntbd;

import com.azure.cosmos.ConsistencyLevel;
import com.azure.cosmos.implementation.CollectionRoutingMapNotFoundException;
import com.azure.cosmos.implementation.DatabaseAccount;
import com.azure.cosmos.implementation.DiagnosticsClientContext;
import com.azure.cosmos.implementation.DocumentCollection;
import com.azure.cosmos.implementation.GlobalEndpointManager;
import com.azure.cosmos.implementation.HttpConstants;
import com.azure.cosmos.implementation.ISessionContainer;
import com.azure.cosmos.implementation.OperationType;
import com.azure.cosmos.implementation.PartitionKeyRange;
import com.azure.cosmos.implementation.ReadFeedKeyType;
import com.azure.cosmos.implementation.ResourceType;
import com.azure.cosmos.implementation.RxDocumentServiceRequest;
import com.azure.cosmos.implementation.RxDocumentServiceResponse;
import com.azure.cosmos.implementation.SessionTokenHelper;
import com.azure.cosmos.implementation.ThinClientStoreModel;
import com.azure.cosmos.implementation.UserAgentContainer;
import com.azure.cosmos.implementation.Utils;
import com.azure.cosmos.implementation.caches.RxClientCollectionCache;
import com.azure.cosmos.implementation.caches.RxPartitionKeyRangeCache;
import com.azure.cosmos.implementation.directconnectivity.WFConstants;
import com.azure.cosmos.implementation.http.HttpClient;
import com.azure.cosmos.implementation.http.HttpHeaders;
import com.azure.cosmos.implementation.http.HttpRequest;
import com.azure.cosmos.implementation.http.HttpResponse;
import com.azure.cosmos.implementation.routing.CollectionRoutingMap;
import com.azure.cosmos.implementation.routing.HexConvert;
import com.azure.cosmos.implementation.routing.PartitionKeyInternal;
import com.azure.cosmos.implementation.routing.PartitionKeyRangeIdentity;
import com.azure.cosmos.models.PartitionKeyDefinition;
import com.azure.cosmos.models.PartitionKind;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;
import org.mockito.Mockito;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static com.azure.cosmos.implementation.directconnectivity.rntbd.RntbdConstants.RntbdRequestHeader;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class ThinClientRangeHeadersTest {
    @DataProvider
    public Object[][] ranges() {
        return new Object[][] {
            {OperationType.Query, null, null, "05C1D0", "05C1E0"},
            {OperationType.Query, "05C1D8", "05C1DC", "05C1D0", "05C1E0"},
            {OperationType.Query, "", "05C1DC", "", "FF"},
            {OperationType.Query, "05C1D8", "FF", "", "FF"},
            {OperationType.Query, null, null, "", "FF"},
            {OperationType.ReadFeed, null, null, "05C1D0", "05C1E0"},
            {OperationType.ReadFeed, "05C1D8", "05C1DC", "05C1D0", "05C1E0"},
            {OperationType.ReadFeed, "", "05C1DC", "", "FF"},
            {OperationType.ReadFeed, "05C1D8", "FF", "", "FF"},
            {OperationType.ReadFeed, null, null, "", "FF"}
        };
    }

    @Test(groups = "unit", dataProvider = "ranges")
    public void preservesRangeAcrossRepeatedSerialization(
        OperationType operation, String requestedMin, String requestedMax, String physicalMin, String physicalMax)
        throws Exception {

        ThinClientStoreModel model = createModel();
        RxDocumentServiceRequest request = createRequest(operation, physicalMin, physicalMax);
        request.getHeaders().put(WFConstants.BackendHeaders.COLLECTION_RID, "stale-rid");
        if (requestedMin != null) {
            request.getHeaders().put(HttpConstants.HttpHeaders.READ_FEED_KEY_TYPE,
                ReadFeedKeyType.EffectivePartitionKeyRange.name());
            request.getHeaders().put(HttpConstants.HttpHeaders.START_EPK, requestedMin);
            request.getHeaders().put(HttpConstants.HttpHeaders.END_EPK, requestedMax);
        }

        for (int attempt = 0; attempt < 2; attempt++) {
            Map<Short, byte[]> tokens = serialize(model, request);
            assertThat(tokens.get(RntbdRequestHeader.StartEpkHash.id()))
                .containsExactly(HexConvert.hexToBytes(requestedMin == null ? physicalMin : requestedMin));
            assertThat(tokens.get(RntbdRequestHeader.EndEpkHash.id()))
                .containsExactly(HexConvert.hexToBytes(requestedMax == null ? physicalMax : requestedMax));
            assertThat(tokens.get(RntbdRequestHeader.CollectionRid.id()))
                .containsExactly("ccZ1ANCszwk=".getBytes(StandardCharsets.UTF_8));
            assertThat(tokens).doesNotContainKey(RntbdRequestHeader.EffectivePartitionKey.id());
            if (requestedMin == null) {
                assertThat(tokens).doesNotContainKeys(RntbdRequestHeader.ReadFeedKeyType.id(),
                    RntbdRequestHeader.StartEpk.id(), RntbdRequestHeader.EndEpk.id());
            } else {
                assertThat(tokens.get(RntbdRequestHeader.ReadFeedKeyType.id())).containsExactly((byte) 3);
                if (requestedMin.isEmpty()) {
                    assertThat(tokens).doesNotContainKey(RntbdRequestHeader.StartEpk.id());
                } else {
                    assertThat(tokens.get(RntbdRequestHeader.StartEpk.id()))
                        .containsExactly(requestedMin.getBytes(StandardCharsets.UTF_8));
                }
                assertThat(tokens.get(RntbdRequestHeader.EndEpk.id()))
                    .containsExactly(requestedMax.getBytes(StandardCharsets.UTF_8));
            }
        }
    }

    @DataProvider
    public Object[][] hierarchicalSessionTokens() {
        return new Object[][] {{false}, {true}};
    }

    @Test(groups = "unit", dataProvider = "hierarchicalSessionTokens")
    public void narrowedRangeTakesPrecedenceOverHierarchicalPrefixPointRouting(boolean compound) throws Exception {
        RxDocumentServiceRequest request = createRequest(OperationType.Query, "", "FF");
        PartitionKeyDefinition definition = new PartitionKeyDefinition();
        definition.setKind(PartitionKind.MULTI_HASH);
        definition.setPaths(Arrays.asList("/tenantId", "/userId"));
        request.setPartitionKeyDefinition(definition);
        request.setPartitionKeyInternal(PartitionKeyInternal.fromObjectArray(Arrays.asList("tenant"), true));
        request.getHeaders().put(HttpConstants.HttpHeaders.READ_FEED_KEY_TYPE, "effectivepartitionkeyrange");
        request.getHeaders().put(HttpConstants.HttpHeaders.START_EPK, "05C1D8");
        request.getHeaders().put(HttpConstants.HttpHeaders.END_EPK, "05C1DC");
        request.setContentBytes("{\"query\":\"SELECT * FROM c\"}".getBytes(StandardCharsets.UTF_8));
        String originalToken = "0:1#10#1=10,1:1#20#1=20";
        if (compound) {
            request.requestContext.resolvedPartitionKeyRange = new PartitionKeyRange("1", "", "FF");
            request.requestContext.sessionToken = SessionTokenHelper.parse("1#20#1=20");
            request.getHeaders().put(HttpConstants.HttpHeaders.SESSION_TOKEN, originalToken);
        }

        ThinClientStoreModel model = createModel();
        Map<Short, byte[]> tokens = serialize(model, request);
        assertThat(tokens).doesNotContainKey(RntbdRequestHeader.EffectivePartitionKey.id());
        assertThat(tokens.get(RntbdRequestHeader.StartEpkHash.id())).containsExactly(HexConvert.hexToBytes("05C1D8"));
        assertThat(tokens.get(RntbdRequestHeader.EndEpkHash.id())).containsExactly(HexConvert.hexToBytes("05C1DC"));
        assertThat(tokens.get(RntbdRequestHeader.StartEpk.id())).containsExactly("05C1D8".getBytes(StandardCharsets.UTF_8));
        assertThat(tokens.get(RntbdRequestHeader.EndEpk.id())).containsExactly("05C1DC".getBytes(StandardCharsets.UTF_8));
        assertThat(tokens.get(RntbdRequestHeader.ReadFeedKeyType.id())).containsExactly((byte) 3);
        if (compound) {
            assertThat(tokens.get(RntbdRequestHeader.SessionToken.id()))
                .containsExactly("1:1#20#1=20".getBytes(StandardCharsets.UTF_8));
            assertThat(request.getHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN)).isEqualTo(originalToken);
            byte[] body = model.wrapInHttpRequest(request, new URI("https://localhost:10250")).body().single().block();
            ByteBuf buffer = Unpooled.wrappedBuffer(body);
            try {
                buffer.writerIndex(buffer.getIntLE(0));
                RntbdRequest decoded = RntbdRequest.decode(buffer);
                assertThat(decoded.<String>getHeader(RntbdRequestHeader.SessionToken)).isEqualTo("1:1#20#1=20");
                ByteBuf start = decoded.getHeader(RntbdRequestHeader.StartEpkHash);
                try {
                    assertThat(ByteBufUtil.getBytes(start)).containsExactly(HexConvert.hexToBytes("05C1D8"));
                } finally {
                    start.release();
                }
                ByteBuf end = decoded.getHeader(RntbdRequestHeader.EndEpkHash);
                try {
                    assertThat(ByteBufUtil.getBytes(end)).containsExactly(HexConvert.hexToBytes("05C1DC"));
                } finally {
                    end.release();
                }
            } finally {
                buffer.release();
            }
        }
    }

    @Test(groups = "unit")
    public void queryPlanDoesNotAcquirePhysicalRoutingHashes() throws Exception {
        Map<Short, byte[]> tokens = serialize(createModel(), createRequest(OperationType.QueryPlan, "", "FF"));
        assertThat(tokens).doesNotContainKeys(RntbdRequestHeader.StartEpkHash.id(),
            RntbdRequestHeader.EndEpkHash.id(), RntbdRequestHeader.EffectivePartitionKey.id());
    }

    @DataProvider
    public Object[][] compoundSessionTokenTopologies() {
        return new Object[][] {
            // cachedMatch, refreshedMatch, originalToken, targetId, parentId, expectedToken, expectRefresh
            {true, false, "0:1#10#1=10,1:1#20#1=20", "0", null, "1#10#1=10", false},
            {true, false, "0:1#10#1=10;1:1#20#1=20", "0", null, "1#10#1=10", false},
            {true, false, "0:1#10#1=10,9:1#20#1=20", "0", null, "1#10#1=10", false},
            {true, false, "0:1#999#1=999,1:1#10#1=10", "1", "0", "1#999#1=999", false},
            {false, true, "1:1#10#1=10,2:1#20#1=20", "1", "0", "1#10#1=10", true},
            {false, false, "0:1#10#1=10,1:1#20#1=20", "0", null, null, true},
            {true, false, "0:1#10#1=10,9:1#20#1=20", "1", "0", "1#10#1=10", true},
            {true, false, "0:1#10#1=10,0:1#20#1=20", "1", "0", "1#20#1=20", true},
            {true, false, "0:1#10#1=10,0:1#20#1=20", "0", null, "1#20#1=20", false},
            {true, false, "8:1#10#1=10,9:1#20#1=20", "0", null, null, true}
        };
    }

    @Test(groups = "unit", dataProvider = "compoundSessionTokenTopologies")
    public void scopesCompoundSessionTokenWithAtMostOneRefresh(
        boolean cachedMatch, boolean refreshedMatch, String originalToken, String targetId, String parentId,
        String expectedToken, boolean expectRefresh)
        throws Exception {
        HttpClient httpClient = Mockito.mock(HttpClient.class);
        Mockito.when(httpClient.send(Mockito.any(), Mockito.any())).thenReturn(Mono.empty());
        ThinClientStoreModel model = createModel(httpClient);
        RxDocumentServiceRequest request = createRequest(OperationType.Read, "", "FF");
        request.getHeaders().put(HttpConstants.HttpHeaders.SESSION_TOKEN, originalToken);
        if (!refreshedMatch) {
            request.setPartitionKeyRangeIdentity(new PartitionKeyRangeIdentity(targetId));
        }
        request.setPartitionKeyInternal(PartitionKeyInternal.fromObjectArray(Collections.singletonList("testPk"), true));
        request.requestContext.resolvedPartitionKeyRange = new PartitionKeyRange("0", "", "FF");
        request.requestContext.sessionToken = SessionTokenHelper.parse("1#99#1=99");

        PartitionKeyDefinition definition = new PartitionKeyDefinition();
        definition.setPaths(Collections.singletonList("/partitionKey"));
        DocumentCollection collection = new DocumentCollection();
        collection.setResourceId("ccZ1ANCszwk=");
        collection.setPartitionKey(definition);
        RxClientCollectionCache collectionCache = Mockito.mock(RxClientCollectionCache.class);
        Mockito.when(collectionCache.resolveCollectionAsync(Mockito.any(), Mockito.eq(request)))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(collection)));
        model.setCollectionCache(collectionCache);

        CollectionRoutingMap cached = Mockito.mock(CollectionRoutingMap.class);
        CollectionRoutingMap refreshed = Mockito.mock(CollectionRoutingMap.class);
        PartitionKeyRange target = new PartitionKeyRange(
            targetId, "", "FF", parentId == null ? null : Collections.singletonList(parentId));
        if (cachedMatch) {
            Mockito.when(cached.getRangeByPartitionKeyRangeId(targetId)).thenReturn(target);
            Mockito.when(cached.tryGetRangeByPartitionKeyRangeId(targetId)).thenReturn(target);
            Mockito.when(refreshed.getRangeByPartitionKeyRangeId(targetId)).thenReturn(target);
            Mockito.when(refreshed.tryGetRangeByPartitionKeyRangeId(targetId)).thenReturn(target);
        }
        if (refreshedMatch) {
            PartitionKeyRange staleParent = new PartitionKeyRange(parentId, "", "FF");
            Mockito.when(cached.getRangeByEffectivePartitionKey(Mockito.anyString())).thenReturn(staleParent);
            Mockito.when(cached.tryGetRangeByPartitionKeyRangeId(parentId)).thenReturn(staleParent);
            Mockito.when(refreshed.getRangeByEffectivePartitionKey(Mockito.anyString())).thenReturn(target);
            Mockito.when(refreshed.tryGetRangeByPartitionKeyRangeId(targetId)).thenReturn(target);
        }
        RxPartitionKeyRangeCache rangeCache = Mockito.mock(RxPartitionKeyRangeCache.class);
        Mockito.when(rangeCache.tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.isNull(), Mockito.eq(false), Mockito.any()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(cached)));
        Mockito.when(rangeCache.tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.eq(cached), Mockito.eq(true), Mockito.any()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(refreshed)));
        model.setPartitionKeyRangeCache(rangeCache);

        model.performRequestInternal(request, new URI("https://localhost:10250")).block();

        Mockito.verify(httpClient).send(Mockito.any(), Mockito.any());
        Mockito.verify(collectionCache, Mockito.times(1)).resolveCollectionAsync(Mockito.any(), Mockito.eq(request));
        assertThat(request.getPartitionKeyDefinition()).isSameAs(definition);
        Mockito.verify(rangeCache, Mockito.times(expectRefresh ? 1 : 0)).tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.eq(cached), Mockito.eq(true), Mockito.any());
        Mockito.verify(rangeCache).tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.isNull(), Mockito.eq(false), Mockito.any());
        Mockito.verifyNoMoreInteractions(rangeCache);
        assertThat(request.getHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN)).isEqualTo(originalToken);
        if (expectedToken != null) {
            assertThat(request.requestContext.resolvedPartitionKeyRange).isSameAs(target);
            assertThat(request.requestContext.sessionToken).isEqualTo(SessionTokenHelper.parse(expectedToken));
            assertThat(request.requestContext.getSessionTokenEvaluationResults()).isEmpty();
            assertThat(serialize(model, request).get(RntbdRequestHeader.SessionToken.id()))
                .containsExactly((targetId + ":" + expectedToken).getBytes(StandardCharsets.UTF_8));
        } else {
            if (cachedMatch) {
                assertThat(request.requestContext.resolvedPartitionKeyRange).isSameAs(target);
            } else {
                assertThat(request.requestContext.resolvedPartitionKeyRange).isNull();
            }
            assertThat(request.requestContext.sessionToken).isNull();
            assertThat(request.requestContext.getSessionTokenEvaluationResults()).hasSize(1);
            assertThat(serialize(model, request)).doesNotContainKey(RntbdRequestHeader.SessionToken.id());
        }
    }

    @DataProvider
    public Object[][] wireSessionTokens() {
        return new Object[][] {
            {"0:1#10#1=10,1:1#20#1=20", "1#10#1=10", "0:1#10#1=10"},
            {"0:1#10#1=10,1:1#20#1=20", null, null},
            {"0:1#10#1=10", "1#99#1=99", "0:1#10#1=10"},
            {null, "1#99#1=99", null},
            {"", "1#99#1=99", null}
        };
    }

    @Test(groups = "unit", dataProvider = "wireSessionTokens")
    public void serializesSessionTokenWithoutCloningOrChangingOriginalHeader(
        String originalToken, String scopedToken, String expectedWireToken) throws Exception {

        ThinClientStoreModel model = createModel();
        RxDocumentServiceRequest request = Mockito.spy(createRequest(OperationType.Query, "", "FF"));
        request.requestContext.resolvedPartitionKeyRange = new PartitionKeyRange("0", "", "FF");
        request.requestContext.sessionToken = scopedToken == null ? null : SessionTokenHelper.parse(scopedToken);
        if (originalToken != null) {
            request.getHeaders().put(HttpConstants.HttpHeaders.SESSION_TOKEN, originalToken);
        }

        for (int attempt = 0; attempt < 2; attempt++) {
            Map<Short, byte[]> tokens = serialize(model, request);
            if (expectedWireToken == null) {
                assertThat(tokens).doesNotContainKey(RntbdRequestHeader.SessionToken.id());
            } else {
                assertThat(tokens.get(RntbdRequestHeader.SessionToken.id()))
                    .containsExactly(expectedWireToken.getBytes(StandardCharsets.UTF_8));
            }
            assertThat(request.getHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN)).isEqualTo(originalToken);
        }
        Mockito.verify(request, Mockito.never()).clone();
    }

    @Test(groups = "unit")
    public void failsFastWhenRefreshReturnsNullRoutingMapForParentOnlyBarrier() throws Exception {
        HttpClient httpClient = Mockito.mock(HttpClient.class);
        ThinClientStoreModel model = createModel(httpClient);
        String originalToken = "0:1#1000000#1=1000000,9:1#20#1=20";
        RxDocumentServiceRequest request = createRequest(OperationType.Read, "", "FF");
        request.setPartitionKeyRangeIdentity(new PartitionKeyRangeIdentity("1"));
        request.getHeaders().put(HttpConstants.HttpHeaders.SESSION_TOKEN, originalToken);

        PartitionKeyDefinition definition = new PartitionKeyDefinition();
        definition.setPaths(Collections.singletonList("/partitionKey"));
        DocumentCollection collection = new DocumentCollection();
        collection.setResourceId("ccZ1ANCszwk=");
        collection.setPartitionKey(definition);
        RxClientCollectionCache collectionCache = Mockito.mock(RxClientCollectionCache.class);
        Mockito.when(collectionCache.resolveCollectionAsync(Mockito.any(), Mockito.eq(request)))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(collection)));
        model.setCollectionCache(collectionCache);

        PartitionKeyRange child = new PartitionKeyRange("1", "", "05C1D0", Collections.singletonList("0"));
        CollectionRoutingMap cached = Mockito.mock(CollectionRoutingMap.class);
        Mockito.when(cached.getRangeByPartitionKeyRangeId("1")).thenReturn(child);
        Mockito.when(cached.tryGetRangeByPartitionKeyRangeId("1")).thenReturn(child);

        RxPartitionKeyRangeCache rangeCache = Mockito.mock(RxPartitionKeyRangeCache.class);
        Mockito.when(rangeCache.tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.isNull(), Mockito.eq(false), Mockito.any()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(cached)));
        Mockito.when(rangeCache.tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.eq(cached), Mockito.eq(true), Mockito.any()))
            .thenReturn(Mono.just(new Utils.ValueHolder<>(null)));
        model.setPartitionKeyRangeCache(rangeCache);

        assertThatThrownBy(() -> model.performRequestInternal(request, new URI("https://localhost:10250")).block())
            .isInstanceOf(CollectionRoutingMapNotFoundException.class);

        Mockito.verify(httpClient, Mockito.never()).send(Mockito.any(), Mockito.any());
        assertThat(request.getHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN)).isEqualTo(originalToken);
    }

    @Test(groups = "unit")
    public void omitsCompoundSessionTokenWhenResolvedRangeIsNull() throws Exception {
        ThinClientStoreModel model = createModel();
        RxDocumentServiceRequest request = createRequest(OperationType.QueryPlan, "", "FF");
        request.requestContext.resolvedPartitionKeyRange = null;
        request.requestContext.sessionToken = SessionTokenHelper.parse("1#10#1=10");
        String originalToken = "0:1#10#1=10,1:1#20#1=20";
        request.getHeaders().put(HttpConstants.HttpHeaders.SESSION_TOKEN, originalToken);

        Map<Short, byte[]> tokens = serialize(model, request);
        assertThat(tokens).doesNotContainKey(RntbdRequestHeader.SessionToken.id());
        assertThat(request.getHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN)).isEqualTo(originalToken);
    }

    @Test(groups = "unit")
    public void step5StaleParentSplitLagging200RetriesOnceWithChildToken() throws Exception {
        List<Map<Short, byte[]>> sentRntbdTokens = new ArrayList<>();
        AtomicInteger callIndex = new AtomicInteger();

        RxDocumentServiceRequest request = RxDocumentServiceRequest.createFromName(
            Mockito.mock(DiagnosticsClientContext.class),
            OperationType.Read,
            "/dbs/db/colls/coll/docs/doc1",
            ResourceType.Document);
        request.setResourceId("ccZ1ANCszwk=");
        request.setResponseTimeout(Duration.ofSeconds(10));
        request.setPartitionKeyInternal(PartitionKeyInternal.fromObjectArray(Collections.singletonList("pkVal"), true));
        String originalToken = "0:1#100#1=100,1:1#200#1=200";
        request.getHeaders().put(HttpConstants.HttpHeaders.SESSION_TOKEN, originalToken);

        Map<String, String> laggingHeaders = new HashMap<>();
        laggingHeaders.put(HttpConstants.HttpHeaders.PARTITION_KEY_RANGE_ID, "1");
        laggingHeaders.put(HttpConstants.HttpHeaders.SESSION_TOKEN, "1#150#1=150");
        Map<String, String> freshHeaders = new HashMap<>();
        freshHeaders.put(HttpConstants.HttpHeaders.PARTITION_KEY_RANGE_ID, "1");
        freshHeaders.put(HttpConstants.HttpHeaders.SESSION_TOKEN, "1#200#1=200");

        List<ByteBuf> encodedResponses = Arrays.asList(
            encodeRntbdResponse(request, 200, laggingHeaders),
            encodeRntbdResponse(request, 200, freshHeaders));

        HttpClient httpClient = Mockito.mock(HttpClient.class);
        Mockito.when(httpClient.send(Mockito.any(), Mockito.any())).thenAnswer(invocation -> {
            HttpRequest httpRequest = invocation.getArgument(0);
            byte[] body = httpRequest.body().single().block();
            sentRntbdTokens.add(decodeRntbdTokens(body, request));
            ByteBuf responseBuf = encodedResponses.get(callIndex.getAndIncrement());
            HttpResponse response = new HttpResponse() {
                @Override public int statusCode() { return 200; }
                @Override public String headerValue(String name) { return null; }
                @Override public HttpHeaders headers() { return new HttpHeaders(); }
                @Override public Mono<ByteBuf> body() {
                    return Mono.just(responseBuf).doFinally(signal -> {
                        if (responseBuf != Unpooled.EMPTY_BUFFER && responseBuf.refCnt() > 0) {
                            responseBuf.release();
                        }
                    });
                }
                @Override public Mono<String> bodyAsString() { return Mono.just(""); }
                @Override public void close() {}
            };
            response.withRequest(httpRequest);
            return Mono.just(response);
        });

        ThinClientStoreModel model = createModel(httpClient);
        PartitionKeyDefinition definition = new PartitionKeyDefinition();
        definition.setPaths(Collections.singletonList("/pk"));
        DocumentCollection collection = new DocumentCollection();
        collection.setResourceId("ccZ1ANCszwk=");
        collection.setPartitionKey(definition);

        PartitionKeyRange parent0 = new PartitionKeyRange("0", "", "FF");
        PartitionKeyRange child1 = new PartitionKeyRange("1", "", "FF", Collections.singletonList("0"));
        CollectionRoutingMap cached = Mockito.mock(CollectionRoutingMap.class);
        Mockito.when(cached.getRangeByEffectivePartitionKey(Mockito.anyString())).thenReturn(parent0);
        Mockito.when(cached.tryGetRangeByPartitionKeyRangeId("0")).thenReturn(parent0);
        CollectionRoutingMap refreshed = Mockito.mock(CollectionRoutingMap.class);
        Mockito.when(refreshed.getRangeByEffectivePartitionKey(Mockito.anyString())).thenReturn(child1);
        Mockito.when(refreshed.tryGetRangeByPartitionKeyRangeId("1")).thenReturn(child1);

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
        model.setCollectionCache(collectionCache);
        model.setPartitionKeyRangeCache(rangeCache);

        RxDocumentServiceResponse response = model
            .performRequestInternal(request, new URI("https://localhost:10250"))
            .block();

        assertThat(sentRntbdTokens).hasSize(2);
        assertThat(new String(sentRntbdTokens.get(0).get(RntbdRequestHeader.SessionToken.id()), StandardCharsets.UTF_8))
            .isEqualTo("0:1#100#1=100");
        assertThat(new String(sentRntbdTokens.get(1).get(RntbdRequestHeader.SessionToken.id()), StandardCharsets.UTF_8))
            .isEqualTo("1:1#200#1=200");
        assertThat(response).isNotNull();
        assertThat(response.getResponseHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN))
            .isEqualTo("1:1#200#1=200");
        assertThat(encodedResponses.get(0).refCnt()).isZero();
        assertThat(request.getHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN)).isEqualTo(originalToken);
        Mockito.verify(rangeCache, Mockito.times(1)).tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.eq(cached), Mockito.eq(true), Mockito.any());
    }

    private static ByteBuf encodeRntbdResponse(
        RxDocumentServiceRequest request,
        int statusCode,
        Map<String, String> headers) {

        RntbdResponse rntbdResponse = new RntbdResponse(
            request.getActivityId(), statusCode, headers, Unpooled.EMPTY_BUFFER);
        ByteBuf out = Unpooled.buffer();
        rntbdResponse.encode(out);
        return out;
    }

    private static ThinClientStoreModel createModel() {
        return createModel(Mockito.mock(HttpClient.class));
    }

    private static ThinClientStoreModel createModel(HttpClient httpClient) {
        DiagnosticsClientContext context = Mockito.mock(DiagnosticsClientContext.class);
        Mockito.when(context.getConfig()).thenReturn(new DiagnosticsClientContext.DiagnosticsClientConfig());
        DatabaseAccount account = Mockito.mock(DatabaseAccount.class);
        Mockito.when(account.getId()).thenReturn("test-account");
        GlobalEndpointManager endpoints = Mockito.mock(GlobalEndpointManager.class);
        Mockito.when(endpoints.getLatestDatabaseAccount()).thenReturn(account);
        ThinClientStoreModel model = new ThinClientStoreModel(context, Mockito.mock(ISessionContainer.class),
            ConsistencyLevel.SESSION, new UserAgentContainer(), endpoints, httpClient, null);
        model.setCollectionCache(Mockito.mock(RxClientCollectionCache.class));
        model.setPartitionKeyRangeCache(Mockito.mock(RxPartitionKeyRangeCache.class));
        return model;
    }

    private static RxDocumentServiceRequest createRequest(OperationType operation, String min, String max) {
        RxDocumentServiceRequest request = RxDocumentServiceRequest.createFromName(
            Mockito.mock(DiagnosticsClientContext.class), operation, "/dbs/db/colls/coll/docs", ResourceType.Document);
        request.setResourceId("ccZ1ANCszwk=");
        PartitionKeyRange physicalRange = new PartitionKeyRange();
        physicalRange.setMinInclusive(min);
        physicalRange.setMaxExclusive(max);
        request.requestContext.resolvedPartitionKeyRange = physicalRange;
        return request;
    }

    private static Map<Short, byte[]> serialize(ThinClientStoreModel model, RxDocumentServiceRequest request)
        throws Exception {
        byte[] body = model.wrapInHttpRequest(request, new URI("https://localhost:10250"))
            .body().single().block();
        return decodeRntbdTokens(body, request);
    }

    private static Map<Short, byte[]> decodeRntbdTokens(byte[] body, RxDocumentServiceRequest request) {
        ByteBuf buffer = Unpooled.wrappedBuffer(body);
        try {
            int headerLength = buffer.readIntLE();
            RntbdRequestFrame frame = RntbdRequestFrame.decode(buffer);
            assertThat(frame.getActivityId()).isEqualTo(request.getActivityId());
            Map<Short, byte[]> tokens = new HashMap<>();
            while (buffer.readerIndex() < headerLength) {
                short id = buffer.readShortLE();
                int type = buffer.readUnsignedByte();
                int length;
                switch (type) {
                    case 0x00: length = 1; break;
                    case 0x01: length = 2; break;
                    case 0x02:
                    case 0x03:
                    case 0x0D: length = 4; break;
                    case 0x04:
                    case 0x05:
                    case 0x0E: length = 8; break;
                    case 0x06: length = 16; break;
                    case 0x07:
                    case 0x0A: length = buffer.readUnsignedByte(); break;
                    case 0x08:
                    case 0x0B: length = buffer.readUnsignedShortLE(); break;
                    case 0x09:
                    case 0x0C: length = buffer.readIntLE(); break;
                    default: throw new AssertionError("Unexpected RNTBD token type: " + type);
                }
                byte[] value = new byte[length];
                buffer.readBytes(value);
                assertThat(tokens.put(id, value)).as("Duplicate wire token 0x%04X", id).isNull();
            }
            assertThat(buffer.readerIndex()).isEqualTo(headerLength);
            return tokens;
        } finally {
            buffer.release();
        }
    }
}
