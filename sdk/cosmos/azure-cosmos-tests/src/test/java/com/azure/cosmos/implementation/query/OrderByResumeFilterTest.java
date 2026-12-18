// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.cosmos.implementation.query;

import com.azure.cosmos.implementation.BadRequestException;
import com.azure.cosmos.implementation.Utils;
import com.azure.cosmos.implementation.Utils.ValueHolder;
import com.azure.cosmos.implementation.query.orderbyquery.OrderByResumeValueFormatter;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Arrays;
import java.util.Collections;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class OrderByResumeFilterTest {
    private static final ObjectMapper MAPPER = Utils.getSimpleObjectMapper();
    private static final String EXPRESSION = "c.title";
    private static final String TARGET_PREFIX = "(" + EXPRESSION + " >= ";
    private static final String TYPE_CLAUSES = "( OR IS_[A-Z]+\\(c\\.title\\))*\\)";

    @DataProvider(name = "stringItems")
    public Object[][] stringItems() {
        return new Object[][] {
            { "plain title" },
            { "He said \"hello\"" },
            { "{\"nested\": \"json text\"}" },
            { "back\\slash" },
            { "trailing\\" },
            { "quote\"and\\\"escaped" },
            { "ctrl\n\t\u0001" },
            { "" },
        };
    }

    @Test(groups = { "unit" }, dataProvider = "stringItems")
    public void stringItemIsEmittedAsSingleEscapedLiteral(String value) throws Exception {
        String filter = filters(tokenWithItems("[{\"item\":" + MAPPER.writeValueAsString(value) + "}]"))
            .getFilterForTargetRange();
        assertThat(filter).startsWith(TARGET_PREFIX);
        String remainder = filter.substring(TARGET_PREFIX.length());

        // The literal must be exactly one string token followed only by the SDK's type-ordering clauses.
        try (JsonParser parser = MAPPER.getFactory().createParser(remainder)) {
            assertThat(parser.nextToken()).isEqualTo(JsonToken.VALUE_STRING);
            assertThat(parser.getText()).isEqualTo(value);
            int end = (int) parser.getCurrentLocation().getCharOffset();
            assertThat(remainder.substring(end)).matches(TYPE_CLAUSES);
        }
    }

    @DataProvider(name = "nonStringItems")
    public Object[][] nonStringItems() {
        return new Object[][] {
            { "null", "null" },
            { "true", "true" },
            { "false", "false" },
            { "42", "42" },
            { "-9007199254740993", "-9007199254740993" },
            { "1.5", "1.5" },
            { "[1,\"a\\\"b\",null,123456789012345678901234567890,1.25]", "[1, \"a\\\"b\", null, 123456789012345678901234567890, 1.25]" },
            { "{\"k\\\"\":{\"n\":[true]}}", "{\"k\\\"\": {\"n\": [true]}}" },
        };
    }

    @Test(groups = { "unit" }, dataProvider = "nonStringItems")
    public void nonStringItemsRemainSupported(String itemJson, String expectedLiteral) {
        assertThat(targetLiteral(tokenWithItems("[{\"item\":" + itemJson + "}]"))).isEqualTo(expectedLiteral);
    }

    @Test(groups = { "unit" })
    public void undefinedItemUsesIsDefinedFilter() {
        OrderByDocumentQueryExecutionContext.FormattedFilterInfo info = filters(tokenWithItems("[{}]"));

        assertThat(info.getFilterForTargetRange()).startsWith("(true OR IS_NULL(" + EXPRESSION + ")");
    }

    @Test(groups = { "unit" })
    public void singleOrderByDescendingExclusiveFiltersMatchExactly() {
        OrderByDocumentQueryExecutionContext.FormattedFilterInfo info = OrderByDocumentQueryExecutionContext.getFormattedFilters(
            Collections.singletonList(EXPRESSION),
            tokenWithItems("[{\"item\":\"5\\\" tall OR wide\"}]").getOrderByItems(),
            Collections.singletonList(SortOrder.Descending),
            false);

        String types = " OR NOT IS_DEFINED(c.title) OR IS_NULL(c.title) OR IS_BOOLEAN(c.title) OR IS_NUMBER(c.title))";
        assertThat(info.getFilterForRangesLeftOfTheTargetRange()).isEqualTo("(c.title < \"5\\\" tall OR wide\"" + types);
        assertThat(info.getFilterForTargetRange()).isEqualTo("(c.title < \"5\\\" tall OR wide\"" + types);
        assertThat(info.getFilterForRangesRightOfTheTargetRange()).isEqualTo("(c.title <= \"5\\\" tall OR wide\"" + types);
    }

    @Test(groups = { "unit" })
    public void multipleOrderByFiltersMatchExactly() {
        OrderByDocumentQueryExecutionContext.FormattedFilterInfo info = OrderByDocumentQueryExecutionContext.getFormattedFilters(
            Arrays.asList("c.a", "c.b"),
            tokenWithItems("[{\"item\":\"C:\\\\temp\\\\\"},{\"item\":\"5\\\" tall OR wide\"}]").getOrderByItems(),
            Arrays.asList(SortOrder.Ascending, SortOrder.Descending),
            true);

        String a = "\"C:\\\\temp\\\\\"";
        String b = "\"5\\\" tall OR wide\"";
        String firstColumn = "((c.a > " + a + " OR IS_ARRAY(c.a) OR IS_OBJECT(c.a))) OR ((c.a = " + a + ") AND (c.b ";
        String bTypes = " OR NOT IS_DEFINED(c.b) OR IS_NULL(c.b) OR IS_BOOLEAN(c.b) OR IS_NUMBER(c.b)))";
        assertThat(info.getFilterForRangesLeftOfTheTargetRange()).isEqualTo(firstColumn + "< " + b + bTypes);
        assertThat(info.getFilterForTargetRange()).isEqualTo(firstColumn + "<= " + b + bTypes);
        assertThat(info.getFilterForRangesRightOfTheTargetRange()).isEqualTo(firstColumn + "<= " + b + bTypes);
    }

    @Test(groups = { "unit" })
    public void mismatchedOrderByItemCountThrowsIllegalArgument() {
        OrderByContinuationToken token = tokenWithItems("[{\"item\":1},{\"item\":2}]");

        assertThatThrownBy(() -> filters(token)).isExactlyInstanceOf(IllegalArgumentException.class)
            .hasMessage("expressions.size() != orderByItems.length");
    }

    @Test(groups = { "unit" })
    public void unsupportedTopLevelItemThrowsIllegalArgument() {
        OrderByContinuationToken token = tokenWithItems("[{\"item\":123456789012345678901234567890}]");

        assertThatThrownBy(() -> filters(token)).isExactlyInstanceOf(IllegalArgumentException.class)
            .hasMessage("Unexpected type: class com.fasterxml.jackson.databind.node.BigIntegerNode");
    }

    @Test(groups = { "unit" })
    public void unsupportedLaterItemThrowsIllegalArgumentBeforeFormatting() {
        QueryItem[] items = {
            itemOf(JsonNodeFactory.instance.numberNode(Double.POSITIVE_INFINITY)),
            itemOf(JsonNodeFactory.instance.numberNode(new BigInteger("123456789012345678901234567890")))
        };

        assertThatThrownBy(() -> OrderByDocumentQueryExecutionContext.getFormattedFilters(
            Arrays.asList("c.a", "c.b"),
            items,
            Arrays.asList(SortOrder.Ascending, SortOrder.Ascending),
            true)).isExactlyInstanceOf(IllegalArgumentException.class)
            .hasMessage("Unexpected type: class com.fasterxml.jackson.databind.node.BigIntegerNode");
    }

    @DataProvider(name = "overflowingTokenItems")
    public Object[][] overflowingTokenItems() {
        return new Object[][] {
            { "1e400", "\"Infinity\"" },
            { "-1e400", "\"-Infinity\"" },
            { "[1e400]", "[\"Infinity\"]" },
            { "{\"a\":1e400}", "{\"a\": \"Infinity\"}" },
        };
    }

    @Test(groups = { "unit" }, dataProvider = "overflowingTokenItems")
    public void overflowingTokenNumbersAreReadAsStrings(String itemJson, String expectedLiteral) {
        // Token parsing re-serializes items, so an overflowing number arrives as the string "Infinity", as before.
        assertThat(targetLiteral(tokenWithItems("[{\"item\":" + itemJson + "}]"))).isEqualTo(expectedLiteral);
    }

    @DataProvider(name = "nonFiniteItems")
    public Object[][] nonFiniteItems() {
        JsonNodeFactory f = JsonNodeFactory.instance;
        return new Object[][] {
            { f.numberNode(Double.POSITIVE_INFINITY) },
            { f.numberNode(Double.NEGATIVE_INFINITY) },
            { f.numberNode(Double.NaN) },
            { f.arrayNode().add(Double.POSITIVE_INFINITY) },
            { f.objectNode().put("a", Float.NaN) },
        };
    }

    @Test(groups = { "unit" }, dataProvider = "nonFiniteItems")
    public void nonFiniteNumbersAreBadRequest(JsonNode value) {
        assertThatThrownBy(() -> OrderByDocumentQueryExecutionContext.getFormattedFilters(
            Collections.singletonList(EXPRESSION),
            new QueryItem[] { itemOf(value) },
            Collections.singletonList(SortOrder.Ascending),
            true)).isInstanceOfSatisfying(BadRequestException.class, e -> {
                assertThat(e.getStatusCode()).isEqualTo(400);
                assertThat(e.getMessage()).contains("INVALID orderByItems in the continuation token for OrderByDocumentQueryExecutionContext.");
            });
    }

    @Test(groups = { "unit" })
    public void nonAsciiAndControlCharactersAreUnicodeEscaped() {
        assertThat(OrderByResumeValueFormatter.toSqlLiteral("a\u0001\u007f\u00e9\ud83d\ude00/'"))
            .isEqualTo("\"a\\u0001\\u007f\\u00e9\\ud83d\\ude00/'\"");
    }

    @Test(groups = { "unit" })
    public void floatAndDecimalNodesKeepTheirPrecision() {
        ArrayNode node = JsonNodeFactory.instance.arrayNode().add(0.1f).add(new BigDecimal("1.10")).add(7L);

        assertThat(OrderByResumeValueFormatter.toSqlLiteral(node)).isEqualTo("[0.1, 1.10, 7]");
    }

    @Test(groups = { "unit" })
    public void excessiveNestingIsBadRequest() {
        ArrayNode root = JsonNodeFactory.instance.arrayNode();
        ArrayNode current = root;
        for (int i = 1; i < 1000; i++) {
            current = current.addArray();
        }
        assertThat(OrderByResumeValueFormatter.toSqlLiteral(root)).startsWith("[[[");

        current.addArray();
        assertThatThrownBy(() -> OrderByResumeValueFormatter.toSqlLiteral(root))
            .isInstanceOf(BadRequestException.class);
    }

    private static String targetLiteral(OrderByContinuationToken token) {
        String filter = filters(token).getFilterForTargetRange();
        assertThat(filter).startsWith(TARGET_PREFIX);
        String remainder = filter.substring(TARGET_PREFIX.length());
        Matcher matcher = Pattern.compile("^(.*?)(" + TYPE_CLAUSES + ")$").matcher(remainder);
        assertThat(matcher.matches()).isTrue();
        return matcher.group(1);
    }

    private static OrderByDocumentQueryExecutionContext.FormattedFilterInfo filters(OrderByContinuationToken token) {
        return OrderByDocumentQueryExecutionContext.getFormattedFilters(
            Collections.singletonList(EXPRESSION),
            token.getOrderByItems(),
            Collections.singletonList(SortOrder.Ascending),
            true);
    }

    private static QueryItem itemOf(JsonNode value) {
        ObjectNode node = JsonNodeFactory.instance.objectNode();
        node.set("item", value);
        return new QueryItem(node);
    }

    private static OrderByContinuationToken tokenWithItems(String orderByItemsJson) {
        String json = "{\"compositeToken\":\"{\\\"token\\\":null,\\\"range\\\":{\\\"min\\\":\\\"\\\",\\\"max\\\":\\\"FF\\\"}}\","
            + "\"orderByItems\":" + orderByItemsJson + ",\"rid\":\"lLgcAPdC2dkBAAAAAAAAAA==\",\"inclusive\":true}";
        ValueHolder<OrderByContinuationToken> out = new ValueHolder<>();
        assertThat(OrderByContinuationToken.tryParse(json, out)).isTrue();
        return out.v;
    }
}
