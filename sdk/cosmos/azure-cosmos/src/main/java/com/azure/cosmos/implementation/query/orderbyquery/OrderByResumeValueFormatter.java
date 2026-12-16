// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.cosmos.implementation.query.orderbyquery;

import com.azure.cosmos.implementation.BadRequestException;
import com.fasterxml.jackson.core.io.JsonStringEncoder;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.Iterator;
import java.util.Map;

/**
 * Converts ORDER BY resume values taken from a client-supplied continuation token into Cosmos SQL literals.
 * Only JSON value types are accepted, and every string is escaped so each value forms exactly one literal.
 */
public final class OrderByResumeValueFormatter {
    private static final String INVALID_ITEM_MESSAGE = "INVALID orderByItems in the continuation token for OrderBy~Context.";

    private OrderByResumeValueFormatter() {
    }

    /**
     * Formats a defined ORDER BY item as a Cosmos SQL literal.
     *
     * @param item the deserialized item (null, Boolean, Integer, Long, Double, String or a Jackson array/object node).
     * @return the SQL literal.
     * @throws IllegalArgumentException if the item type is not a supported ORDER BY item type.
     * @throws BadRequestException if a number is not finite or a nested value is not a JSON value.
     */
    public static String toSqlLiteral(Object item) {
        StringBuilder sb = new StringBuilder();
        if (item == null) {
            sb.append("null");
        } else if (item instanceof String) {
            appendString(sb, (String) item);
        } else if (item instanceof Boolean) {
            sb.append(((Boolean) item) ? "true" : "false");
        } else if (item instanceof Integer || item instanceof Long) {
            sb.append(item);
        } else if (item instanceof Double) {
            appendDouble(sb, (Double) item);
        } else if (item instanceof JsonNode && (((JsonNode) item).isArray() || ((JsonNode) item).isObject())) {
            appendNode(sb, (JsonNode) item);
        } else {
            // Same exception ItemTypeHelper.getOrderByItemType raised for these types before values were escaped.
            throw new IllegalArgumentException(String.format("Unexpected type: %s", item.getClass().toString()));
        }

        return sb.toString();
    }

    private static void appendNode(StringBuilder sb, JsonNode node) {
        if (node.isTextual()) {
            appendString(sb, node.textValue());
        } else if (node.isBoolean()) {
            sb.append(node.booleanValue() ? "true" : "false");
        } else if (node.isNull()) {
            sb.append("null");
        } else if (node.isIntegralNumber()) {
            sb.append(node.bigIntegerValue());
        } else if (node.isFloatingPointNumber()) {
            if (node.isBigDecimal()) {
                sb.append(node.decimalValue().toString());
            } else {
                appendDouble(sb, node.doubleValue());
            }
        } else if (node.isArray()) {
            sb.append('[');
            for (int i = 0; i < node.size(); i++) {
                if (i > 0) {
                    sb.append(", ");
                }
                appendNode(sb, node.get(i));
            }
            sb.append(']');
        } else if (node.isObject()) {
            sb.append('{');
            Iterator<Map.Entry<String, JsonNode>> fields = node.fields();
            boolean first = true;
            while (fields.hasNext()) {
                Map.Entry<String, JsonNode> field = fields.next();
                if (!first) {
                    sb.append(", ");
                }
                first = false;
                appendString(sb, field.getKey());
                sb.append(": ");
                appendNode(sb, field.getValue());
            }
            sb.append('}');
        } else {
            throw invalidItem();
        }
    }

    private static void appendString(StringBuilder sb, String value) {
        sb.append('"');
        sb.append(JsonStringEncoder.getInstance().quoteAsString(value));
        sb.append('"');
    }

    private static void appendDouble(StringBuilder sb, double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            throw invalidItem();
        }
        sb.append(value);
    }

    private static BadRequestException invalidItem() {
        return new BadRequestException(INVALID_ITEM_MESSAGE);
    }
}
