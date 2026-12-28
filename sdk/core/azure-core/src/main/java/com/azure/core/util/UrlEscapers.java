// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.core.util;

/**
 * The {@link PercentEscaper percent escapers} azure-core uses to encode URL path segments, query parameters and form
 * data.
 * <p>
 * Use these when building a URL outside of a REST proxy method, for example when a client puts a resource name into
 * the URL path itself, so the URL is encoded the same way as one built from {@code @PathParam} or
 * {@code @QueryParam} values.
 */
public final class UrlEscapers {

    private static final String UNRESERVED_SYMBOLS = "-._~";
    private static final String SUB_DELIMS = "!$&'()*+,;=";

    /**
     * An escaper for a single URL path segment, the same as used for {@code @PathParam} values.
     * <p>
     * Unreserved characters ({@code A-Z a-z 0-9 - . _ ~}), sub-delimiters ({@code ! $ & ' ( ) * + , ; =}),
     * {@code ':'} and {@code '@'} are kept. Everything else, including {@code '/'} and {@code '%'}, is encoded, so the
     * result is always one path segment. Dot segments ({@code "."} and {@code ".."}) aren't encoded.
     */
    public static final PercentEscaper PATH_ESCAPER = new PercentEscaper(UNRESERVED_SYMBOLS + SUB_DELIMS + ":@", false);
    /**
     * An escaper for query parameter names and values, the same as used for {@code @QueryParam} values.
     * <p>
     * Unreserved characters, {@code '/'} and {@code '?'} are kept; everything else, including {@code '&'} and
     * {@code '='}, is encoded.
     */
    public static final PercentEscaper QUERY_ESCAPER = new PercentEscaper(UNRESERVED_SYMBOLS + "/?", false);
    /**
     * An escaper for {@code application/x-www-form-urlencoded} names and values, the same as used for
     * {@code @FormParam} values.
     * <p>
     * Unreserved characters are kept, {@code ' '} is encoded as {@code '+'}, and everything else is percent-encoded.
     */
    public static final PercentEscaper FORM_ESCAPER = new PercentEscaper(UNRESERVED_SYMBOLS, true);

    private UrlEscapers() {
    }
}
