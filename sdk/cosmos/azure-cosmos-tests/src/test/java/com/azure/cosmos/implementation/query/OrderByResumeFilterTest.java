// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.cosmos.implementation.query;

import com.azure.cosmos.implementation.BadRequestException;
import com.azure.cosmos.implementation.Utils;
import com.azure.cosmos.implementation.Utils.ValueHolder;
import com.azure.cosmos.implementation.query.orderbyquery.OrderByResumeValueFormatter;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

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
    public void multipleOrderByItemsAreEscaped() {
        OrderByContinuationToken token = tokenWithItems("[{\"item\":\"a\\\"b\"},{\"item\":7}]");

        String filter = OrderByDocumentQueryExecutionContext.getFormattedFilters(
            Arrays.asList("c.a", "c.b"),
            token.getOrderByItems(),
            Arrays.asList(SortOrder.Ascending, SortOrder.Descending),
            true).getFilterForTargetRange();

        assertThat(filter).contains("c.a = \"a\\\"b\"").contains("c.b <= 7");
    }

    @Test(groups = { "unit" })
    public void mismatchedOrderByItemCountIsBadRequest() {
        OrderByContinuationToken token = tokenWithItems("[{\"item\":1},{\"item\":2}]");

        assertThatThrownBy(() -> filters(token)).isInstanceOf(BadRequestException.class);
    }

    @Test(groups = { "unit" })
    public void unsupportedTopLevelItemIsBadRequest() {
        OrderByContinuationToken token = tokenWithItems("[{\"item\":123456789012345678901234567890}]");

        assertThatThrownBy(() -> filters(token)).isInstanceOf(BadRequestException.class);
    }

    @Test(groups = { "unit" })
    public void unsupportedValuesAreBadRequest() {
        assertThatThrownBy(() -> OrderByResumeValueFormatter.toSqlLiteral(Double.NaN))
            .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> OrderByResumeValueFormatter.toSqlLiteral(Double.POSITIVE_INFINITY))
            .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> OrderByResumeValueFormatter.toSqlLiteral(new Object()))
            .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> OrderByResumeValueFormatter.toSqlLiteral(MAPPER.getNodeFactory().binaryNode(new byte[] { 1 })))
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

    private static OrderByContinuationToken tokenWithItems(String orderByItemsJson) {
        String json = "{\"compositeToken\":\"{\\\"token\\\":null,\\\"range\\\":{\\\"min\\\":\\\"\\\",\\\"max\\\":\\\"FF\\\"}}\","
            + "\"orderByItems\":" + orderByItemsJson + ",\"rid\":\"lLgcAPdC2dkBAAAAAAAAAA==\",\"inclusive\":true}";
        ValueHolder<OrderByContinuationToken> out = new ValueHolder<>();
        assertThat(OrderByContinuationToken.tryParse(json, out)).isTrue();
        return out.v;
    }
}
