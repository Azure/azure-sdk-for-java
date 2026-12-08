// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.common.implementation;

import com.azure.core.annotation.ExpectedResponses;
import com.azure.core.annotation.Get;
import com.azure.core.annotation.Host;
import com.azure.core.annotation.HostParam;
import com.azure.core.annotation.QueryParam;
import com.azure.core.annotation.ServiceInterface;
import com.azure.core.http.HttpPipelineBuilder;
import com.azure.core.http.HttpRequest;
import com.azure.core.http.rest.RequestOptions;
import com.azure.core.http.rest.Response;
import com.azure.core.http.rest.RestProxy;
import com.azure.core.test.http.MockHttpResponse;
import com.azure.core.util.Context;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import reactor.core.publisher.Mono;

import java.net.URL;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class ResourcePathTests {
    private static final String ACCOUNT_URL = "https://account.file.core.windows.net";
    private static final String PATH_STYLE_ACCOUNT_URL = "http://127.0.0.1:10000/devstoreaccount1";

    @ParameterizedTest
    @MethodSource("encodePathSegmentSupplier")
    public void encodePathSegment(String segment, String expected) {
        assertEquals(expected, ResourcePath.encodePathSegment(segment));
    }

    private static Stream<Arguments> encodePathSegmentSupplier() {
        return Stream.of(Arguments.of("abc-XYZ_0.9~", "abc-XYZ_0.9~"),
            // Sub-delims, ':' and '@' are valid in a path segment and are kept.
            Arguments.of("!$&'()*+,;=:@", "!$&'()*+,;=:@"), Arguments.of("a b", "a%20b"), Arguments.of("a/b", "a%2Fb"),
            Arguments.of("100%", "100%25"), Arguments.of("a%20b", "a%2520b"), Arguments.of("q?#", "q%3F%23"),
            Arguments.of("\u00fc\u6587", "%C3%BC%E6%96%87"), Arguments.of("", ""));
    }

    @ParameterizedTest
    @MethodSource("ofSupplier")
    public void of(String accountUrl, String[] segments, String expected) {
        assertEquals(expected, ResourcePath.of(accountUrl, segments).getPath());
    }

    private static Stream<Arguments> ofSupplier() {
        return Stream.of(Arguments.of(ACCOUNT_URL, new String[] { "share" }, "/share"),
            Arguments.of(ACCOUNT_URL + "/", new String[] { "share" }, "/share"),
            Arguments.of(ACCOUNT_URL, new String[] { "share", "dir/file name" }, "/share/dir%2Ffile%20name"),
            // An empty segment addresses the share root directory with a trailing slash.
            Arguments.of(ACCOUNT_URL, new String[] { "share", "" }, "/share/"),
            // Segments are encoded exactly as given: a leading slash is encoded, not removed.
            Arguments.of(ACCOUNT_URL, new String[] { "share", "/dir" }, "/share/%2Fdir"),
            Arguments.of(ACCOUNT_URL, new String[] { "/.." }, "/%2F.."),
            // The account path of a path-style endpoint is kept as a prefix, without trailing slashes.
            Arguments.of(PATH_STYLE_ACCOUNT_URL, new String[] { "queue" }, "/devstoreaccount1/queue"),
            Arguments.of(PATH_STYLE_ACCOUNT_URL + "//", new String[] { "queue" }, "/devstoreaccount1/queue"));
    }

    @Test
    public void ofRejectsNullSegment() {
        assertThrows(NullPointerException.class, () -> ResourcePath.of(ACCOUNT_URL, "share", null));
    }

    @Test
    public void append() {
        ResourcePath queue = ResourcePath.of(PATH_STYLE_ACCOUNT_URL, "queue");
        ResourcePath messages = queue.append("messages");

        assertEquals("/devstoreaccount1/queue/messages", messages.getPath());
        assertEquals("/devstoreaccount1/queue/messages/message%20id", messages.append("message id").getPath());
        assertEquals("/devstoreaccount1/queue", queue.getPath());
    }

    // A message ID with a leading slash stays a single segment, so it can't resolve to the queue or its messages.
    @ParameterizedTest
    @MethodSource("appendKeepsLeadingSlashSupplier")
    public void appendKeepsLeadingSlash(String segment, String expected) {
        assertEquals(expected, ResourcePath.of(ACCOUNT_URL, "queue", "messages").append(segment).getPath());
    }

    private static Stream<Arguments> appendKeepsLeadingSlashSupplier() {
        return Stream.of(Arguments.of("/..", "/queue/messages/%2F.."), Arguments.of("/.", "/queue/messages/%2F."),
            Arguments.of("/", "/queue/messages/%2F"), Arguments.of("/id", "/queue/messages/%2Fid"));
    }

    @Test
    public void appendRejectsNullSegment() {
        // A null message ID must not turn a request for one message into one for all of them.
        assertThrows(NullPointerException.class, () -> ResourcePath.of(ACCOUNT_URL, "queue").append("messages", null));
    }

    // These segments would resolve to the parent (or grandparent) path, e.g. deleting the queue instead of a message.
    @ParameterizedTest
    @ValueSource(strings = { "", ".", ".." })
    public void appendRejectsSegmentAddressingParent(String segment) {
        ResourcePath messages = ResourcePath.of(ACCOUNT_URL, "queue", "messages");

        assertThrows(IllegalArgumentException.class, () -> messages.append(segment));
        assertThrows(IllegalArgumentException.class, () -> messages.append("id", segment));
    }

    @Test
    public void appendToAccountThrows() {
        assertThrows(IllegalStateException.class, () -> ResourcePath.account().append("queue"));
    }

    @Test
    public void accountHasNoPath() {
        assertNull(ResourcePath.account().getPath());
    }

    @Test
    public void requestIsSentToResourcePathKeepingRouteQuery() {
        URL url = send(ACCOUNT_URL, ResourcePath.of(ACCOUNT_URL, "share", "dir/file"));

        assertEquals("/share/dir%2Ffile", url.getPath());
        assertEquals("comp=metadata", url.getQuery());
    }

    @Test
    public void accountRequestKeepsAccountUrl() {
        URL url = send(PATH_STYLE_ACCOUNT_URL, ResourcePath.account());

        assertEquals("/devstoreaccount1", url.getPath());
        assertEquals("comp=metadata", url.getQuery());
    }

    @Test
    public void queryParameterIsAddedToRequest() {
        URL url = send(ACCOUNT_URL, ResourcePath.of(ACCOUNT_URL, "share").withQueryParameter("fileid", "1 2"));

        assertEquals("/share", url.getPath());
        assertEquals("comp=metadata&fileid=1%202", url.getQuery());
    }

    @Test
    public void contextIsPassedToPipeline() {
        List<Object> values = new CopyOnWriteArrayList<>();
        TestService service
            = RestProxy.create(TestService.class, new HttpPipelineBuilder().policies((context, next) -> {
                context.getData("key").ifPresent(values::add);
                return next.process();
            }).httpClient(request -> Mono.just(new MockHttpResponse(request, 200))).build());

        service
            .get(ACCOUNT_URL, "metadata",
                ResourcePath.of(ACCOUNT_URL, "share").requestOptions(new Context("key", "value")), Context.NONE)
            .block();

        assertEquals(1, values.size());
        assertEquals("value", values.get(0));
    }

    private static URL send(String accountUrl, ResourcePath resourcePath) {
        List<HttpRequest> requests = new CopyOnWriteArrayList<>();
        TestService service = RestProxy.create(TestService.class, new HttpPipelineBuilder().httpClient(request -> {
            requests.add(request);
            return Mono.just(new MockHttpResponse(request, 200));
        }).build());

        service.get(accountUrl, "metadata", resourcePath.requestOptions(null), Context.NONE).block();

        assertEquals(1, requests.size());
        return requests.get(0).getUrl();
    }

    // Mirrors the shape of the TypeSpec-generated operation groups, which target the account URL.
    @Host("{url}")
    @ServiceInterface(name = "ResourcePathTests")
    private interface TestService {
        @Get("/")
        @ExpectedResponses({ 200 })
        Mono<Response<Void>> get(@HostParam("url") String url, @QueryParam("comp") String comp,
            RequestOptions requestOptions, Context context);
    }
}
