// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.cosmos.implementation.query;

import com.azure.cosmos.implementation.ClientSideRequestStatistics;
import com.azure.cosmos.implementation.Document;
import com.azure.cosmos.implementation.QueryMetrics;
import com.azure.cosmos.implementation.RequestChargeTracker;
import com.azure.cosmos.implementation.feedranges.FeedRangeEpkImpl;
import com.azure.cosmos.implementation.query.orderbyquery.OrderByRowResult;
import com.azure.cosmos.implementation.query.orderbyquery.OrderbyRowComparer;
import com.azure.cosmos.implementation.routing.Range;
import com.azure.cosmos.models.FeedResponse;
import org.testng.annotations.Test;
import reactor.core.publisher.Flux;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Checks that the ORDER BY merge steps wrap each backend row in an {@link OrderByRowResult}
 * without writing it to a JSON string and parsing it again.
 */
public class OrderByUtilsTest {
    private static final FeedRangeEpkImpl LEFT_RANGE = new FeedRangeEpkImpl(new Range<>("", "80", true, false));
    private static final FeedRangeEpkImpl RIGHT_RANGE = new FeedRangeEpkImpl(new Range<>("80", "FF", true, false));

    @Test(groups = "unit")
    public void orderedMergeReusesTheBackendJsonTree() {
        List<Document> leftRows = Arrays.asList(row("a", 1), row("c", 3), row("e", 5));
        List<Document> rightRows = Arrays.asList(row("b", 2), row("d", 4));

        OrderbyRowComparer<Document> comparer =
            new OrderbyRowComparer<>(Collections.singletonList(SortOrder.Ascending));
        List<OrderByRowResult<Document>> results = OrderByUtils.orderedMerge(
                comparer,
                new RequestChargeTracker(),
                Arrays.asList(producer(LEFT_RANGE, leftRows), producer(RIGHT_RANGE, rightRows)),
                new ConcurrentHashMap<>(),
                new ConcurrentHashMap<>(),
                new ArrayList<>())
            .collectList()
            .block();

        assertThat(results).isNotNull();
        assertThat(ids(results)).containsExactly("a", "b", "c", "d", "e");
        assertSharesSourceTrees(results, leftRows, rightRows);
        for (OrderByRowResult<Document> result : results) {
            FeedRangeEpkImpl expectedRange = result.getPayload().getId().matches("[ace]") ? LEFT_RANGE : RIGHT_RANGE;
            assertThat(result.getSourceRange()).isSameAs(expectedRange);
            assertThat(result.getSourceBackendContinuationToken()).isEqualTo("continuation-" + expectedRange.getRange().getMin());
        }
    }

    @Test(groups = "unit")
    public void nonStreamingOrderedMergeReusesTheBackendJsonTree() {
        List<Document> leftRows = Arrays.asList(row("c", 3), row("a", 1), row("e", 5));
        List<Document> rightRows = Arrays.asList(row("d", 4), row("b", 2));

        OrderbyRowComparer<Document> comparer =
            new OrderbyRowComparer<>(Collections.singletonList(SortOrder.Ascending));
        Map<String, QueryMetrics> queryMetrics = new ConcurrentHashMap<>();
        List<ClientSideRequestStatistics> statistics = new ArrayList<>();
        List<OrderByRowResult<Document>> results = NonStreamingOrderByUtils.nonStreamingOrderedMerge(
                comparer,
                new RequestChargeTracker(),
                Arrays.asList(producer(LEFT_RANGE, leftRows), producer(RIGHT_RANGE, rightRows)),
                10,
                queryMetrics,
                statistics)
            .collectList()
            .block();

        assertThat(results).isNotNull();
        assertThat(ids(results)).containsExactlyInAnyOrder("a", "b", "c", "d", "e");
        assertSharesSourceTrees(results, leftRows, rightRows);
        for (OrderByRowResult<Document> result : results) {
            assertThat(result.getOrderByItems()).hasSize(1);
            assertThat(result.getSourceBackendContinuationToken()).isNull();
        }
    }

    private static Document row(String id, int sortValue) {
        return new Document("{\"_rid\":\"rid-" + id + "\",\"orderByItems\":[{\"item\":" + sortValue + "}],"
            + "\"payload\":{\"id\":\"" + id + "\",\"value\":" + sortValue + ",\"tags\":[\"x\",\"y\"]}}");
    }

    @SuppressWarnings("unchecked")
    private static DocumentProducer<Document> producer(FeedRangeEpkImpl range, List<Document> rows) {
        DocumentProducer<Document> producer = mock(DocumentProducer.class);
        FeedResponse<Document> page = FeedResponseBuilder.queryFeedResponseBuilder(Document.class)
            .withResults(new ArrayList<>(rows))
            .withContinuationToken("continuation-" + range.getRange().getMin())
            .build();
        DocumentProducer<Document>.DocumentProducerFeedResponse response =
            producer.new DocumentProducerFeedResponse(page, range);
        when(producer.produceAsync()).thenReturn(Flux.just(response));
        return producer;
    }

    private static List<String> ids(List<OrderByRowResult<Document>> results) {
        return results.stream().map(r -> r.getPayload().getId()).collect(Collectors.toList());
    }

    @SafeVarargs
    private static void assertSharesSourceTrees(List<OrderByRowResult<Document>> results, List<Document>... sources) {
        Map<Object, Boolean> sourceTrees = new IdentityHashMap<>();
        for (List<Document> source : sources) {
            for (Document document : source) {
                sourceTrees.put(document.getPropertyBag(), Boolean.TRUE);
            }
        }
        for (OrderByRowResult<Document> result : results) {
            assertThat(sourceTrees.containsKey(result.getPropertyBag()))
                .as("row %s should wrap the backend JSON tree, not a re-parsed copy", result.getPayload().getId())
                .isTrue();
        }
    }
}
