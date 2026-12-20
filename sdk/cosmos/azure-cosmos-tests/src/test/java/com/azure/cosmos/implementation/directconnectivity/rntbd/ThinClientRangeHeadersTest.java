// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.cosmos.implementation.directconnectivity.rntbd;

import com.azure.cosmos.ConsistencyLevel;
import com.azure.cosmos.implementation.ApiType;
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
import com.azure.cosmos.implementation.QueryCompatibilityMode;
import com.azure.cosmos.implementation.RxDocumentServiceRequest;
import com.azure.cosmos.implementation.RxGatewayStoreModel;
import com.azure.cosmos.implementation.SessionTokenHelper;
import com.azure.cosmos.implementation.ThinClientStoreModel;
import com.azure.cosmos.implementation.UserAgentContainer;
import com.azure.cosmos.implementation.Utils;
import com.azure.cosmos.implementation.caches.RxClientCollectionCache;
import com.azure.cosmos.implementation.caches.RxPartitionKeyRangeCache;
import com.azure.cosmos.implementation.directconnectivity.WFConstants;
import com.azure.cosmos.implementation.http.HttpClient;
import com.azure.cosmos.implementation.http.HttpHeaders;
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
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static com.azure.cosmos.implementation.directconnectivity.rntbd.RntbdConstants.RntbdRequestHeader;
import static org.assertj.core.api.Assertions.assertThat;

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
    public void sqlPredicatesOnPhysicalLeavesDoNotAcquireBackendFilters() throws Exception {
        ThinClientStoreModel model = createModel();
        RxGatewayStoreModel gateway = createGatewayModel();
        for (String predicate : Arrays.asList("c.pk = 'a'", "c.pk IN ('a', 'b')")) {
            RxDocumentServiceRequest request = createRequest(OperationType.Query, "10", "20");
            request.setContentBytes(("{\"query\":\"SELECT VALUE COUNT(1) FROM c WHERE " + predicate + "\"}")
                .getBytes(StandardCharsets.UTF_8));
            HttpHeaders headers = gateway.wrapInHttpRequest(request, new URI("https://localhost")).headers();
            assertThat(headers.value(HttpConstants.HttpHeaders.START_EPK)).isNull();
            assertThat(headers.value(HttpConstants.HttpHeaders.END_EPK)).isNull();
            assertThat(headers.value(HttpConstants.HttpHeaders.READ_FEED_KEY_TYPE)).isNull();
            Map<Short, byte[]> tokens = serialize(model, request);
            assertThat(tokens.get(RntbdRequestHeader.StartEpkHash.id())).containsExactly(HexConvert.hexToBytes("10"));
            assertThat(tokens.get(RntbdRequestHeader.EndEpkHash.id())).containsExactly(HexConvert.hexToBytes("20"));
            assertThat(tokens).doesNotContainKeys(RntbdRequestHeader.StartEpk.id(), RntbdRequestHeader.EndEpk.id(),
                RntbdRequestHeader.ReadFeedKeyType.id(), RntbdRequestHeader.PartialPartitionKey.id());
        }
    }

    @Test(groups = "unit")
    public void partialKeyRoutesToPhysicalLeafWithFullPrefixFallback() throws Exception {
        RxDocumentServiceRequest request = createRequest(OperationType.Query, "1020", "20");
        String prefix = "[\"tenant\"]";
        request.getHeaders().put(HttpConstants.HttpHeaders.PARTIAL_PARTITION_KEY, prefix);
        request.getHeaders().put(HttpConstants.HttpHeaders.START_EPK, "10");
        request.getHeaders().put(HttpConstants.HttpHeaders.END_EPK, "10FF");
        request.getHeaders().put(HttpConstants.HttpHeaders.READ_FEED_KEY_TYPE,
            ReadFeedKeyType.EffectivePartitionKeyRange.name());

        HttpHeaders gateway = createGatewayModel()
            .wrapInHttpRequest(request, new URI("https://localhost")).headers();
        assertThat(gateway.value(HttpConstants.HttpHeaders.PARTIAL_PARTITION_KEY)).isEqualTo(prefix);
        assertThat(gateway.value(HttpConstants.HttpHeaders.PARTITION_KEY)).isNull();
        assertThat(gateway.value(HttpConstants.HttpHeaders.START_EPK)).isEqualTo("10");
        assertThat(gateway.value(HttpConstants.HttpHeaders.END_EPK)).isEqualTo("10FF");

        RntbdRequest direct = RntbdRequest.from(new RntbdRequestArgs(request));
        assertThat(direct.<String>getHeader(RntbdRequestHeader.PartialPartitionKey)).isEqualTo(prefix);
        Map<Short, byte[]> tokens = serialize(createModel(), request);
        assertThat(tokens.get((short) 0x0108)).containsExactly(prefix.getBytes(StandardCharsets.UTF_8));
        assertThat(tokens.get(RntbdRequestHeader.StartEpkHash.id())).containsExactly(HexConvert.hexToBytes("1020"));
        assertThat(tokens.get(RntbdRequestHeader.EndEpkHash.id())).containsExactly(HexConvert.hexToBytes("20"));
        assertThat(tokens.get(RntbdRequestHeader.StartEpk.id())).containsExactly("10".getBytes(StandardCharsets.UTF_8));
        assertThat(tokens.get(RntbdRequestHeader.EndEpk.id())).containsExactly("10FF".getBytes(StandardCharsets.UTF_8));
        assertThat(tokens).doesNotContainKeys(RntbdRequestHeader.PartitionKey.id(),
            RntbdRequestHeader.EffectivePartitionKey.id());
    }

    @Test(groups = "unit")
    public void fullKeyUsesPointRoutingWithoutRangeFilters() throws Exception {
        RxDocumentServiceRequest request = createRequest(OperationType.Query, "", "FF");
        PartitionKeyDefinition definition = new PartitionKeyDefinition();
        definition.setPaths(Arrays.asList("/tenant"));
        PartitionKeyInternal key = PartitionKeyInternal.fromObjectArray(Arrays.asList("tenant"), true);
        request.setPartitionKeyDefinition(definition);
        request.setPartitionKeyInternal(key);
        request.getHeaders().put(HttpConstants.HttpHeaders.PARTITION_KEY, key.toJson());
        Map<Short, byte[]> tokens = serialize(createModel(), request);
        assertThat(tokens.get(RntbdRequestHeader.EffectivePartitionKey.id()))
            .containsExactly(key.getEffectivePartitionKeyBytes(key, definition));
        assertThat(tokens).doesNotContainKeys(RntbdRequestHeader.StartEpkHash.id(), RntbdRequestHeader.EndEpkHash.id(),
            RntbdRequestHeader.StartEpk.id(), RntbdRequestHeader.EndEpk.id(), RntbdRequestHeader.ReadFeedKeyType.id(),
            RntbdRequestHeader.PartialPartitionKey.id());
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
            {true, false, "0:1#10#1=10,1:1#20#1=20", "0", null, true},
            {true, false, "0:1#10#1=10,9:1#20#1=20", "0", null, true},
            {true, false, "0:1#999#1=999#2=999,1:1#10#1=10", "1", "0", true},
            {false, true, "1:1#10#1=10,2:1#20#1=20", "1", "0", true},
            {false, false, "0:1#10#1=10,1:1#20#1=20", "0", null, false},
            {true, false, "0:1#10#1=10,9:1#20#1=20", "1", "0", false},
            {true, false, "0:1#10#1=10,0:1#20#2=20", "0", null, false}
        };
    }

    @Test(groups = "unit", dataProvider = "compoundSessionTokenTopologies")
    public void scopesCompoundSessionTokenWithAtMostOneRefresh(
        boolean cachedMatch, boolean refreshedMatch, String originalToken, String targetId, String parentId,
        boolean expectToken)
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
        Mockito.verify(rangeCache, Mockito.times(cachedMatch && expectToken ? 0 : 1)).tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.eq(cached), Mockito.eq(true), Mockito.any());
        Mockito.verify(rangeCache).tryLookupAsync(
            Mockito.any(), Mockito.eq(collection.getResourceId()), Mockito.isNull(), Mockito.eq(false), Mockito.any());
        Mockito.verifyNoMoreInteractions(rangeCache);
        assertThat(request.getHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN)).isEqualTo(originalToken);
        if (expectToken) {
            assertThat(request.requestContext.resolvedPartitionKeyRange).isSameAs(target);
            assertThat(request.requestContext.sessionToken).isEqualTo(SessionTokenHelper.parse("1#10#1=10"));
            assertThat(request.requestContext.getSessionTokenEvaluationResults()).isEmpty();
            assertThat(serialize(model, request).get(RntbdRequestHeader.SessionToken.id()))
                .containsExactly((targetId + ":1#10#1=10").getBytes(StandardCharsets.UTF_8));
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

    private static RxGatewayStoreModel createGatewayModel() {
        DiagnosticsClientContext context = Mockito.mock(DiagnosticsClientContext.class);
        Mockito.when(context.getConfig()).thenReturn(new DiagnosticsClientContext.DiagnosticsClientConfig());
        return new RxGatewayStoreModel(context, Mockito.mock(ISessionContainer.class), ConsistencyLevel.SESSION,
            QueryCompatibilityMode.Default, new UserAgentContainer(), Mockito.mock(GlobalEndpointManager.class),
            Mockito.mock(HttpClient.class), ApiType.SQL, null);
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
        return new ThinClientStoreModel(context, Mockito.mock(ISessionContainer.class), ConsistencyLevel.SESSION,
            new UserAgentContainer(), endpoints, httpClient, null);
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
