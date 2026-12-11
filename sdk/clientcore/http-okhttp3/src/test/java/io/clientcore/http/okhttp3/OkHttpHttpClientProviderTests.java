// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package io.clientcore.http.okhttp3;

import io.clientcore.core.http.models.ProxyOptions;
import io.clientcore.core.utils.configuration.Configuration;
import org.junit.jupiter.api.Test;

import java.net.Proxy;
import java.net.ProxySelector;
import java.net.URI;
import java.util.List;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests {@link OkHttpHttpClientProvider}.
 */
public class OkHttpHttpClientProviderTests {
    private static final URI PROXY_TARGET_URI = URI.create("https://example.com");

    @Test
    public void testGetSharedClient() {
        OkHttpHttpClient okHttpHttpClient = (OkHttpHttpClient) new OkHttpHttpClientProvider().getSharedInstance();
        ProxyOptions environmentProxy = ProxyOptions.fromConfiguration(Configuration.getGlobalConfiguration());

        if (environmentProxy == null) {
            assertNull(okHttpHttpClient.httpClient.proxy());
        } else {
            // Proxy isn't configured on the OkHttp HttpClient when a proxy exists, the ProxySelector is configured.
            ProxySelector proxySelector = okHttpHttpClient.httpClient.proxySelector();

            assertNotNull(proxySelector);
            assertProxyAddressOrBypass(proxySelector, environmentProxy);
        }
    }

    @Test
    public void testGetNewClient() {
        OkHttpHttpClient httpClient = (OkHttpHttpClient) new OkHttpHttpClientProvider().getNewInstance();
        ProxyOptions environmentProxy = ProxyOptions.fromConfiguration(Configuration.getGlobalConfiguration());

        if (environmentProxy == null) {
            assertNull(httpClient.httpClient.proxy());
        } else {
            // Proxy isn't configured on the OkHttp HttpClient when a proxy exists, the ProxySelector is configured.
            ProxySelector proxySelector = httpClient.httpClient.proxySelector();
            assertNotNull(proxySelector);
            assertProxyAddressOrBypass(proxySelector, environmentProxy);
        }
    }

    private static void assertProxyAddressOrBypass(ProxySelector proxySelector, ProxyOptions environmentProxy) {
        String nonProxyHosts = environmentProxy.getNonProxyHosts();
        Pattern nonProxyHostsPattern
            = nonProxyHosts == null ? null : Pattern.compile(nonProxyHosts, Pattern.CASE_INSENSITIVE);
        if (nonProxyHostsPattern != null && nonProxyHostsPattern.matcher(PROXY_TARGET_URI.getHost()).matches()) {
            assertDirectRoute(proxySelector.select(PROXY_TARGET_URI));
        } else {
            assertEquals(environmentProxy.getAddress(), proxySelector.select(PROXY_TARGET_URI).get(0).address());
        }
    }

    private static void assertDirectRoute(List<Proxy> proxies) {
        assertTrue(proxies == null || (proxies.size() == 1 && Proxy.NO_PROXY.equals(proxies.get(0))));
    }
}
