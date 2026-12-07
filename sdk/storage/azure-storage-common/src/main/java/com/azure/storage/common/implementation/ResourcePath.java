// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.common.implementation;

import com.azure.core.http.HttpRequest;
import com.azure.core.http.rest.RequestOptions;
import com.azure.core.util.Context;
import com.azure.core.util.UrlBuilder;
import com.azure.core.util.logging.ClientLogger;

import java.net.MalformedURLException;
import java.nio.charset.StandardCharsets;

/**
 * The resource that requests from an account-scoped TypeSpec-generated client are sent to.
 * <p>
 * The generated operation groups target the account URL ({@code @HostParam("url")}). A client for a share, directory,
 * file or queue creates a {@link ResourcePath} once, and {@link #requestOptions(Context)} adds a request callback that
 * sets each request's URL path to the resource, keeping the route's query string. Setting the resource as the URL path,
 * rather than including it in the host URL, avoids the {@code /?} sequence azure-core inserts when joining a host that
 * has a path to a query-only route, which the service rejects for some operations (such as directory rename) with
 * {@code InvalidResourceName}.
 * <p>
 * The path is percent-encoded when the {@link ResourcePath} is created, so the per-request work is limited to setting
 * it on the request URL.
 */
public final class ResourcePath {
    private static final ClientLogger LOGGER = new ClientLogger(ResourcePath.class);

    // Matches azure-core's RestProxy @PathParam encoding (UrlEscapers.PATH_ESCAPER): percent-encodes a path segment,
    // keeping RFC 3986 pchars (unreserved + sub-delims + ':' + '@') and encoding everything else, notably '/' -> %2F.
    // Utility.urlEncode (URLEncoder) over-encodes pchars such as ':' -> %3A, which diverges from the shipped clients.
    private static final char[] HEX = "0123456789ABCDEF".toCharArray();
    private static final String PATH_SAFE_SYMBOLS = "-._~!$&'()*+,;=:@";

    private final String path;
    private final String queryParameterName;
    private final String queryParameterValue;

    private ResourcePath(String path, String queryParameterName, String queryParameterValue) {
        this.path = path;
        this.queryParameterName = queryParameterName;
        this.queryParameterValue = queryParameterValue;
    }

    /**
     * Gets the {@link ResourcePath} for account-level operations, whose requests are sent to the account URL unchanged.
     *
     * @return The account {@link ResourcePath}.
     */
    public static ResourcePath account() {
        return new ResourcePath(null, null, null);
    }

    /**
     * Creates the {@link ResourcePath} of a resource within an account.
     * <p>
     * The account URL's own path is kept as a prefix. It is present for path-style endpoints (such as the Azurite
     * emulator's {@code http://127.0.0.1:10000/devstoreaccount1}) and empty for {@code account.<service>.core.*}
     * endpoints, where the account is the host. Each segment is percent-encoded as a single unit, so a {@code '/'}
     * inside a segment (such as a directory or file path) is encoded as {@code %2F}, matching the {@code @PathParam}
     * URL shape the clients shipped with. A {@code null} segment is skipped, one leading {@code '/'} is removed from a
     * segment, and an empty segment adds a trailing {@code '/'} (as for a share's root directory, {@code share/}).
     *
     * @param accountUrl The client's account URL.
     * @param segments The unencoded segments of the resource path, such as the share name then the file path.
     * @return The {@link ResourcePath} of the resource.
     */
    public static ResourcePath of(String accountUrl, String... segments) {
        String accountPath = UrlBuilder.parse(accountUrl).getPath();
        StringBuilder path = new StringBuilder();
        if (accountPath != null) {
            int end = accountPath.length();
            while (end > 0 && accountPath.charAt(end - 1) == '/') {
                end--;
            }
            path.append(accountPath, 0, end);
        }
        appendSegments(path, segments);
        return new ResourcePath(path.toString(), null, null);
    }

    /**
     * Creates the {@link ResourcePath} of a child resource, such as a queue's messages or a single message.
     * <p>
     * Unlike {@link #of(String, String...)}, a {@code null} segment is rejected rather than skipped, so a missing child
     * name can't turn a request for the child into a request for its parent (for example, deleting all of a queue's
     * messages instead of one).
     *
     * @param segments The unencoded segments to append, encoded as in {@link #of(String, String...)}.
     * @return The {@link ResourcePath} of the child resource.
     * @throws IllegalStateException If this is the {@link #account()} path, whose URL path isn't known.
     * @throws NullPointerException If a segment is {@code null}.
     */
    public ResourcePath append(String... segments) {
        if (path == null) {
            throw LOGGER.logExceptionAsError(new IllegalStateException(
                "Segments can't be appended to the account path. Use ResourcePath.of(accountUrl, segments)."));
        }
        for (String segment : segments) {
            if (segment == null) {
                throw LOGGER.logExceptionAsError(new NullPointerException("'segments' can't contain null."));
            }
        }
        StringBuilder childPath = new StringBuilder(path);
        appendSegments(childPath, segments);
        return new ResourcePath(childPath.toString(), queryParameterName, queryParameterValue);
    }

    /**
     * Creates a copy of this {@link ResourcePath} whose requests also carry a query parameter, such as the
     * {@code fileid} that addresses a file or directory by ID.
     *
     * @param name The query parameter name.
     * @param value The unencoded query parameter value.
     * @return The {@link ResourcePath} with the query parameter.
     */
    public ResourcePath withQueryParameter(String name, String value) {
        return new ResourcePath(path, name, value);
    }

    /**
     * Gets the percent-encoded URL path requests are sent to.
     *
     * @return The URL path, or {@code null} for the {@link #account()} path, whose requests keep the account URL.
     */
    public String getPath() {
        return path;
    }

    /**
     * Creates the {@link RequestOptions} for a request to this resource.
     *
     * @param context The {@link Context} to pass through the pipeline; may be {@code null}.
     * @return A new {@link RequestOptions} that sends the request to this resource.
     */
    public RequestOptions requestOptions(Context context) {
        RequestOptions requestOptions = new RequestOptions();
        if (context != null) {
            requestOptions.setContext(context);
        }
        if (path != null) {
            requestOptions.addRequestCallback(this::setPath);
        }
        if (queryParameterName != null) {
            requestOptions.addQueryParam(queryParameterName, queryParameterValue);
        }
        return requestOptions;
    }

    private void setPath(HttpRequest request) {
        UrlBuilder urlBuilder = UrlBuilder.parse(request.getUrl());
        urlBuilder.setPath(path);
        try {
            request.setUrl(urlBuilder.toUrl());
        } catch (MalformedURLException e) {
            throw LOGGER.logExceptionAsError(new IllegalStateException(e));
        }
    }

    private static void appendSegments(StringBuilder path, String... segments) {
        for (String segment : segments) {
            if (segment == null) {
                continue;
            }
            String normalized = segment.startsWith("/") ? segment.substring(1) : segment;
            path.append('/').append(encodePathSegment(normalized));
        }
    }

    static String encodePathSegment(String value) {
        StringBuilder encoded = new StringBuilder(value.length());
        for (byte rawByte : value.getBytes(StandardCharsets.UTF_8)) {
            int b = rawByte & 0xFF;
            if ((b >= 'a' && b <= 'z')
                || (b >= 'A' && b <= 'Z')
                || (b >= '0' && b <= '9')
                || PATH_SAFE_SYMBOLS.indexOf(b) >= 0) {
                encoded.append((char) b);
            } else {
                encoded.append('%').append(HEX[b >> 4]).append(HEX[b & 0xF]);
            }
        }
        return encoded.toString();
    }
}
