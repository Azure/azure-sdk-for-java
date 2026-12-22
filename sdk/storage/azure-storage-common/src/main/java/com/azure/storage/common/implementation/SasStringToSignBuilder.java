// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.common.implementation;

import com.azure.storage.common.sas.SasIpRange;
import com.azure.storage.common.sas.SasProtocol;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.StringJoiner;

/**
 * Builds a SAS string-to-sign, whose fields are separated by line feeds.
 * <p>
 * Each field is validated as it's added, so a value containing a line feed can't be mistaken for a field separator.
 *
 * RESERVED FOR INTERNAL USE.
 */
public final class SasStringToSignBuilder {
    private final StringJoiner fields = new StringJoiner("\n");

    /**
     * Adds a single-line field.
     *
     * @param fieldName The name of the field, used in the error message if the value is invalid.
     * @param value The value of the field. {@code null} is signed as an empty field.
     * @return The updated builder.
     * @throws IllegalArgumentException If the value contains a line feed.
     */
    public SasStringToSignBuilder add(String fieldName, String value) {
        SasImplUtils.validateSasField(fieldName, value);
        fields.add(value == null ? "" : value);
        return this;
    }

    /**
     * Adds a time field, formatted as an ISO 8601 UTC timestamp.
     *
     * @param fieldName The name of the field.
     * @param value The value of the field. {@code null} is signed as an empty field.
     * @return The updated builder.
     */
    public SasStringToSignBuilder add(String fieldName, OffsetDateTime value) {
        return add(fieldName, value == null ? null : Constants.ISO_8601_UTC_DATE_FORMATTER.format(value));
    }

    /**
     * Adds an IP range field.
     *
     * @param fieldName The name of the field.
     * @param value The value of the field. {@code null} is signed as an empty field.
     * @return The updated builder.
     * @throws IllegalArgumentException If the value contains a line feed.
     */
    public SasStringToSignBuilder add(String fieldName, SasIpRange value) {
        return add(fieldName, value == null ? null : value.toString());
    }

    /**
     * Adds a protocol field.
     *
     * @param fieldName The name of the field.
     * @param value The value of the field. {@code null} is signed as an empty field.
     * @return The updated builder.
     */
    public SasStringToSignBuilder add(String fieldName, SasProtocol value) {
        return add(fieldName, value == null ? null : value.toString());
    }

    /**
     * Adds an empty field, such as one reserved for a value this SDK doesn't set.
     *
     * @return The updated builder.
     */
    public SasStringToSignBuilder addEmpty() {
        fields.add("");
        return this;
    }

    /**
     * Adds the signed request headers, one {@code name:value} line per header.
     *
     * @param requestHeaders The signed request headers, or {@code null} if there are none.
     * @return The updated builder.
     * @throws IllegalArgumentException If a header name or value contains a line feed.
     */
    public SasStringToSignBuilder addRequestHeaders(Map<String, String> requestHeaders) {
        String formatted = SasImplUtils.formatRequestHeaders(requestHeaders, true);
        fields.add(formatted == null ? "" : formatted);
        return this;
    }

    /**
     * Adds the signed request query parameters, one {@code name:value} line per parameter.
     *
     * @param requestQueryParameters The signed request query parameters, or {@code null} if there are none.
     * @return The updated builder.
     * @throws IllegalArgumentException If a parameter name or value contains a line feed.
     */
    public SasStringToSignBuilder addRequestQueryParameters(Map<String, String> requestQueryParameters) {
        String formatted = SasImplUtils.formatRequestQueryParameters(requestQueryParameters, true);
        fields.add(formatted == null ? "" : formatted);
        return this;
    }

    /**
     * Gets the string-to-sign.
     *
     * @return The fields joined with line feeds.
     */
    public String build() {
        return fields.toString();
    }
}
