// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.security.keyvault.administration.implementation;

import com.azure.core.util.logging.ClientLogger;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;

/**
 * Validates Key Vault request origins, continuation destinations and challenge resources.
 */
final class KeyVaultEndpointValidation {
    private static final ClientLogger LOGGER = new ClientLogger(KeyVaultEndpointValidation.class);

    private KeyVaultEndpointValidation() {
    }

    static boolean matchesChallengeResource(String requestHost, String scopeHost) {
        String host = normalizeChallengeHost(requestHost);
        String resource = normalizeChallengeHost(scopeHost);
        return host != null && resource != null && host.endsWith("." + resource);
    }

    private static String normalizeChallengeHost(String host) {
        if (host == null || host.isEmpty() || host.startsWith(".") || host.contains("..")) {
            return null;
        }
        // Like origin validation, require internationalized names in ASCII (punycode) form.
        // Unicode case folding can equate distinct DNS labels.
        for (int i = 0; i < host.length(); i++) {
            char c = host.charAt(i);
            if ((c < 'a' || c > 'z')
                && (c < 'A' || c > 'Z')
                && (c < '0' || c > '9')
                && c != '-'
                && c != '_'
                && c != '.') {
                return null;
            }
            if (c == '-'
                && (i == 0 || i == host.length() - 1 || host.charAt(i - 1) == '.' || host.charAt(i + 1) == '.')) {
                return null;
            }
        }
        String name = host.endsWith(".") ? host.substring(0, host.length() - 1) : host;
        return name.toLowerCase(Locale.ROOT);
    }

    static String validateNextLink(String nextLink, String endpoint) {
        try {
            String expected = getOrigin(endpoint, "Invalid configured endpoint URL.");
            String actual = getOrigin(nextLink, "Invalid continuation URL.");
            if (!expected.equals(actual)) {
                throw new IllegalArgumentException(
                    "Continuation origin " + actual + " does not match configured endpoint origin " + expected + ".");
            }
        } catch (IllegalArgumentException e) {
            throw LOGGER.logExceptionAsError(e);
        }
        return nextLink;
    }

    static String getOrigin(String url) {
        return getOrigin(url, "Invalid Key Vault URL.");
    }

    private static String getOrigin(String url, String invalidUrlMessage) {
        URI uri = parseUri(url);
        if (uri == null || uri.getRawAuthority() == null || uri.getRawFragment() != null) {
            throw new IllegalArgumentException(invalidUrlMessage);
        }
        String scheme = uri.getScheme();
        String authority = uri.getRawAuthority();
        if ((!"https".equalsIgnoreCase(scheme) && !"http".equalsIgnoreCase(scheme)) || authority.indexOf('@') >= 0) {
            throw new IllegalArgumentException(invalidUrlMessage);
        }

        String host = uri.getHost();
        int port = uri.getPort();
        if (host == null && authority.indexOf('_') >= 0 && !authority.startsWith("[")) {
            // URI does not recognize underscores in DNS-style hosts. Validate the rest of the authority with
            // a one-character stand-in, but keep the original spelling for the origin comparison.
            URI server = parseUri(scheme + "://" + authority.replace('_', 'a'));
            if (server != null && server.getHost() != null) {
                host = authority.substring(0, server.getHost().length());
                port = server.getPort();
            }
        }
        if (host == null || port < -1 || port > 65535) {
            throw new IllegalArgumentException(invalidUrlMessage);
        }
        int effectivePort = port == -1 ? ("https".equalsIgnoreCase(scheme) ? 443 : 80) : port;
        return scheme.toLowerCase(Locale.ROOT) + "://" + host.toLowerCase(Locale.ROOT) + ":" + effectivePort;
    }

    private static URI parseUri(String url) {
        try {
            return new URI(url);
        } catch (URISyntaxException ignored) {
            // Signal invalid syntax without retaining the input (possibly credentials or a cursor) in the cause.
            return null;
        }
    }
}
