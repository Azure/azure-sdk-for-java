// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.cosmos.implementation.query.orderbyquery;

import com.azure.cosmos.implementation.Document;
import com.azure.cosmos.implementation.Utils;
import com.azure.cosmos.implementation.feedranges.FeedRangeEpkImpl;
import com.azure.cosmos.implementation.query.QueryItem;
import com.azure.cosmos.implementation.query.SortOrder;
import com.azure.cosmos.implementation.routing.Range;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Checks that an {@link OrderByRowResult} built from an {@link ObjectNode} behaves the same as one
 * built from the JSON string of that node.
 */
public class OrderByRowResultTest {
    private static final FeedRangeEpkImpl FEED_RANGE =
        new FeedRangeEpkImpl(new Range<>("", "FF", true, false));
    private static final String BACKEND_CONTINUATION = "backend-continuation";

    @DataProvider(name = "rows")
    public static Object[][] rows() {
        return new Object[][] {
            // object payload, single order-by item
            { "{\"_rid\":\"AAAAAA==\",\"orderByItems\":[{\"item\":\"customer-1\"}],"
                + "\"payload\":{\"id\":\"doc1\",\"customerId\":\"customer-1\",\"_ts\":1700000000,"
                + "\"_rid\":\"AAAAAA==\",\"nested\":{\"a\":[1,2,{\"b\":null}],\"c\":true}}}" },
            // several order-by items of mixed types, including an undefined one ({})
            { "{\"_rid\":\"AAAAAB==\",\"orderByItems\":[{\"item\":\"customer-2\"},{\"item\":1700000001},"
                + "{\"item\":\"doc2\"},{}],\"payload\":{\"id\":\"doc2\",\"n\":12.5,"
                + "\"big\":123456789012345678901234567890,\"long\":9007199254740993,"
                + "\"unicode\":\"\\u00e9\\u4e2d\\ud83d\\ude00\",\"escaped\":\"a\\\"b\\\\c\\n\"}}" },
            // numeric order-by items (int, double, negative)
            { "{\"orderByItems\":[{\"item\":-3},{\"item\":2.75},{\"item\":false}],"
                + "\"payload\":{\"id\":\"doc3\",\"arr\":[]}}" },
            // non-object payloads go through the VALUE wrapping branch of getPayload()
            { "{\"orderByItems\":[{\"item\":5}],\"payload\":5}" },
            { "{\"orderByItems\":[{\"item\":\"x\"}],\"payload\":\"a string payload\"}" },
            { "{\"orderByItems\":[{\"item\":null}],\"payload\":[1,\"two\",{\"three\":3}]}" },
        };
    }

    @Test(groups = "unit", dataProvider = "rows")
    public void objectNodeConstructorMatchesStringConstructor(String json) throws Exception {
        OrderByRowResult<Document> fromString =
            new OrderByRowResult<>(json, FEED_RANGE, BACKEND_CONTINUATION);
        ObjectNode node = (ObjectNode) Utils.getSimpleObjectMapper().readTree(json);
        OrderByRowResult<Document> fromNode =
            new OrderByRowResult<>(node, FEED_RANGE, BACKEND_CONTINUATION);

        assertThat(fromNode.getPropertyBag()).isEqualTo(fromString.getPropertyBag());
        assertThat(fromNode.toJson()).isEqualTo(fromString.toJson());
        assertThat(fromNode.getResourceId()).isEqualTo(fromString.getResourceId());
        assertThat(fromNode.getSourceRange()).isSameAs(FEED_RANGE);
        assertThat(fromNode.getSourceBackendContinuationToken()).isEqualTo(BACKEND_CONTINUATION);

        Document payloadFromString = fromString.getPayload();
        Document payloadFromNode = fromNode.getPayload();
        assertThat(payloadFromNode.getPropertyBag()).isEqualTo(payloadFromString.getPropertyBag());
        assertThat(payloadFromNode.toJson()).isEqualTo(payloadFromString.toJson());

        List<QueryItem> itemsFromString = fromString.getOrderByItems();
        List<QueryItem> itemsFromNode = fromNode.getOrderByItems();
        assertThat(itemsFromNode).hasSameSizeAs(itemsFromString);
        for (int i = 0; i < itemsFromString.size(); i++) {
            assertThat(itemsFromNode.get(i).getItem()).isEqualTo(itemsFromString.get(i).getItem());
            assertThat(itemsFromNode.get(i).toJson()).isEqualTo(itemsFromString.get(i).toJson());
        }
    }

    @Test(groups = "unit")
    public void objectNodeConstructorDoesNotCopyTheTree() throws Exception {
        ObjectNode node = (ObjectNode) Utils.getSimpleObjectMapper()
            .readTree("{\"orderByItems\":[{\"item\":1}],\"payload\":{\"id\":\"doc1\"}}");

        OrderByRowResult<Document> row = new OrderByRowResult<>(node, FEED_RANGE, null);

        assertThat(row.getPropertyBag()).isSameAs(node);
    }

    @Test(groups = "unit")
    public void comparerOrdersBothKindsTheSame() throws Exception {
        List<String> rows = Arrays.asList(
            "{\"orderByItems\":[{\"item\":\"b\"},{\"item\":2}],\"payload\":{\"id\":\"1\"}}",
            "{\"orderByItems\":[{\"item\":\"a\"},{\"item\":9}],\"payload\":{\"id\":\"2\"}}",
            "{\"orderByItems\":[{\"item\":\"b\"},{\"item\":1}],\"payload\":{\"id\":\"3\"}}",
            "{\"orderByItems\":[{\"item\":\"a\"},{\"item\":3}],\"payload\":{\"id\":\"4\"}}");
        OrderbyRowComparer<Document> comparer =
            new OrderbyRowComparer<>(Arrays.asList(SortOrder.Ascending, SortOrder.Descending));

        List<OrderByRowResult<Document>> fromString = new ArrayList<>();
        List<OrderByRowResult<Document>> fromNode = new ArrayList<>();
        for (String json : rows) {
            fromString.add(new OrderByRowResult<>(json, FEED_RANGE, null));
            fromNode.add(new OrderByRowResult<>(
                (ObjectNode) Utils.getSimpleObjectMapper().readTree(json), FEED_RANGE, null));
        }
        fromString.sort(comparer);
        fromNode.sort(comparer);

        List<String> idsFromString = new ArrayList<>();
        List<String> idsFromNode = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            idsFromString.add(fromString.get(i).getPayload().getId());
            idsFromNode.add(fromNode.get(i).getPayload().getId());
        }
        assertThat(idsFromString).containsExactly("2", "4", "1", "3");
        assertThat(idsFromNode).isEqualTo(idsFromString);
    }
}
