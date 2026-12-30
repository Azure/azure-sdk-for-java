// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.core.util;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

public class UrlEscapersTests {
    private static String simple = "abcABC-123";
    private static String genDelim = "abc[456#78";
    private static String safeForPath = "abc:456@78";
    private static String safeForQuery = "abc/456?78";

    @Test
    public void canEscapePathSimple() {
        PercentEscaper escaper = UrlEscapers.PATH_ESCAPER;
        String actual = escaper.escape(simple);
        Assertions.assertEquals(simple, actual);
    }

    @Test
    public void canEscapeQuerySimple() {
        PercentEscaper escaper = UrlEscapers.QUERY_ESCAPER;
        String actual = escaper.escape(simple);
        Assertions.assertEquals(simple, actual);
    }

    @Test
    public void canEscapePathWithGenDelim() {
        PercentEscaper escaper = UrlEscapers.PATH_ESCAPER;
        String actual = escaper.escape(genDelim);
        Assertions.assertEquals("abc%5B456%2378", actual);
    }

    @Test
    public void canEscapeQueryWithGenDelim() {
        PercentEscaper escaper = UrlEscapers.QUERY_ESCAPER;
        String actual = escaper.escape(genDelim);
        Assertions.assertEquals("abc%5B456%2378", actual);
    }

    @Test
    public void canEscapePathWithSafeForPath() {
        PercentEscaper escaper = UrlEscapers.PATH_ESCAPER;
        String actual = escaper.escape(safeForPath);
        Assertions.assertEquals(safeForPath, actual);
    }

    @Test
    public void canEscapeQueryWithSafeForPath() {
        PercentEscaper escaper = UrlEscapers.QUERY_ESCAPER;
        String actual = escaper.escape(safeForPath);
        Assertions.assertEquals("abc%3A456%4078", actual);
    }

    @Test
    public void canEscapePathWithSafeForQuery() {
        PercentEscaper escaper = UrlEscapers.PATH_ESCAPER;
        String actual = escaper.escape(safeForQuery);
        Assertions.assertEquals("abc%2F456%3F78", actual);
    }

    @Test
    public void canEscapeQueryWithSafeForQuery() {
        PercentEscaper escaper = UrlEscapers.QUERY_ESCAPER;
        String actual = escaper.escape(safeForQuery);
        Assertions.assertEquals(safeForQuery, actual);
    }

    @ParameterizedTest
    @MethodSource("pathEscaperSupplier")
    public void pathEscaperEncodesSingleSegment(String segment, String expected) {
        Assertions.assertEquals(expected, UrlEscapers.PATH_ESCAPER.escape(segment));
    }

    private static Stream<Arguments> pathEscaperSupplier() {
        return Stream.of(Arguments.of("abcXYZ019-._~", "abcXYZ019-._~"),
            // Sub-delimiters, ':' and '@' are valid in a path segment and kept.
            Arguments.of("!$&'()*+,;=:@", "!$&'()*+,;=:@"),
            // '/' and '%' are encoded so the value stays a single segment and isn't decoded twice.
            Arguments.of("dir/file", "dir%2Ffile"), Arguments.of("/..", "%2F.."), Arguments.of("100%", "100%25"),
            Arguments.of("a b", "a%20b"), Arguments.of("a?b#c", "a%3Fb%23c"),
            Arguments.of("\u00fc\u20ac", "%C3%BC%E2%82%AC"),
            // Dot segments aren't encoded; callers that accept untrusted segments must reject them.
            Arguments.of("..", ".."));
    }

    @Test
    public void pathEscaperOutputCanBeSetAsUrlPath() {
        String url = UrlBuilder.parse("https://account.core.windows.net")
            .setPath("/share/" + UrlEscapers.PATH_ESCAPER.escape("dir/a b:c@+%\u00fc.txt"))
            .toString();

        Assertions.assertEquals("https://account.core.windows.net/share/dir%2Fa%20b:c@+%25%C3%BC.txt", url);
    }

    @Test
    public void formEscaperUsesPlusForSpace() {
        Assertions.assertEquals("a+b%26c%3Dd", UrlEscapers.FORM_ESCAPER.escape("a b&c=d"));
    }
}
