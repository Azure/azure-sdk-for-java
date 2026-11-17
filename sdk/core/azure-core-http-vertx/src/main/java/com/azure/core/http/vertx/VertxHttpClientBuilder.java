// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.core.http.vertx;

import com.azure.core.http.HttpClient;
import com.azure.core.http.HttpProtocolVersion;
import com.azure.core.http.ProxyOptions;
import com.azure.core.http.vertx.implementation.ClientCertificateBinder;
import com.azure.core.http.vertx.implementation.ClientCertificateBoundClients;
import com.azure.core.implementation.ReflectionUtils;
import com.azure.core.implementation.ReflectiveInvoker;
import com.azure.core.implementation.util.ProxyOptionsAccessHelper;
import com.azure.core.util.Configuration;
import com.azure.core.util.CoreUtils;
import com.azure.core.util.logging.ClientLogger;
import io.vertx.core.Vertx;
import io.vertx.core.http.HttpClientOptions;
import io.vertx.core.http.HttpVersion;
import io.vertx.core.net.ProxyType;

import java.lang.reflect.Method;
import java.net.InetSocketAddress;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.Iterator;
import java.util.ServiceLoader;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.BiFunction;
import java.util.function.Supplier;
import java.util.regex.Pattern;

import static com.azure.core.implementation.util.HttpUtils.DEFAULT_CONNECT_TIMEOUT;
import static com.azure.core.implementation.util.HttpUtils.DEFAULT_READ_TIMEOUT;
import static com.azure.core.implementation.util.HttpUtils.DEFAULT_RESPONSE_TIMEOUT;
import static com.azure.core.implementation.util.HttpUtils.DEFAULT_WRITE_TIMEOUT;
import static com.azure.core.implementation.util.HttpUtils.getTimeout;
import static com.azure.core.util.Configuration.PROPERTY_AZURE_REQUEST_CONNECT_TIMEOUT;
import static com.azure.core.util.Configuration.PROPERTY_AZURE_REQUEST_READ_TIMEOUT;
import static com.azure.core.util.Configuration.PROPERTY_AZURE_REQUEST_RESPONSE_TIMEOUT;
import static com.azure.core.util.Configuration.PROPERTY_AZURE_REQUEST_WRITE_TIMEOUT;

/**
 * Builds a {@link VertxHttpClient}.
 *
 * <p>
 * <strong>Requests bound to a TLS client certificate</strong>
 * </p>
 *
 * <p>
 * Clients built by this builder support mutual TLS (mTLS) proof-of-possession (see
 * {@link HttpClient#supportsClientCertificateBinding()}). A request whose access token is bound to a client certificate
 * goes through a Vert.x HTTP client used only for that certificate, created on the same {@link Vertx} instance with a
 * copy of the client's {@link HttpClientOptions}, so it keeps their trust settings. It uses the JDK's SSL engine and TLS
 * 1.2, doesn't follow redirects, and is only sent once its connection has presented the certificate. A certificate's
 * Vert.x client is retired when the certificate expires, or when more than 16 certificates are in use, least recently
 * used first, and closed once the responses of its requests have ended.
 * </p>
 */
public class VertxHttpClientBuilder {
    private static final ClientLogger LOGGER = new ClientLogger(VertxHttpClientBuilder.class);
    private static final Pattern NON_PROXY_HOSTS_SPLIT = Pattern.compile("(?<!\\\\)\\|");
    private static final Pattern NON_PROXY_HOST_REMOVE_SANITIZATION
        = Pattern.compile("(\\?|\\\\|\\(|\\)|\\\\E|\\\\Q|\\.\\.)");
    private static final Pattern NON_PROXY_HOST_DOT_STAR = Pattern.compile("(\\.\\*)");

    private static final BiFunction<Vertx, HttpClientOptions, io.vertx.core.http.HttpClient> VERTX_HTTP_CLIENT_FACTORY;
    static {
        // In order to support both Vert.x 4.5 and 5.x reflection is needed to properly create Vert.x's HttpClient from
        // HttpClientOptions.
        // While Vertx.createHttpClient(HttpClientOptions) is available in both versions, there are binary changes that
        // make this incompatible without the use of reflection.
        BiFunction<Vertx, HttpClientOptions, io.vertx.core.http.HttpClient> vertxHttpClientFactory;
        try {
            Method method = Vertx.class.getDeclaredMethod("createHttpClient", HttpClientOptions.class);
            ReflectiveInvoker invoker = ReflectionUtils.getMethodInvoker(Vertx.class, method, true);
            vertxHttpClientFactory = (vertx, options) -> {
                try {
                    return (io.vertx.core.http.HttpClient) invoker.invokeWithArguments(vertx, options);
                } catch (Exception e) {
                    if (e instanceof RuntimeException) {
                        throw LOGGER.logExceptionAsError((RuntimeException) e);
                    } else {
                        throw LOGGER
                            .logExceptionAsError(new RuntimeException("Failed to invoke Vertx.createHttpClient", e));
                    }
                }
            };
        } catch (Exception ex) {
            // Fail here as the method isn't available and this HttpClient wouldn't be usable anyway.
            throw LOGGER.logExceptionAsError(new IllegalStateException(ex));
        }

        VERTX_HTTP_CLIENT_FACTORY = vertxHttpClientFactory;
    }

    private Duration connectTimeout;
    private Duration writeTimeout;
    private Duration responseTimeout;
    private Duration readTimeout;
    private ProxyOptions proxyOptions;
    private Configuration configuration;
    private HttpClientOptions httpClientOptions;
    private Vertx vertx;
    private HttpProtocolVersion maximumHttpVersion;
    private Supplier<Instant> clientCertificateBindingClock = Instant::now;

    /**
     * Creates an instance of {@link VertxHttpClientBuilder}.
     */
    public VertxHttpClientBuilder() {
    }

    /**
     * Sets the maximum HTTP protocol version the client supports.
     * <p>
     * {@link HttpProtocolVersion#HTTP_2} enables HTTP/2 with HTTP/1.1 fallback and enables TLS protocol negotiation
     * through ALPN. For plain HTTP requests, Vert.x's HTTP/2 cleartext upgrade configuration applies.
     * <p>
     * By default, the client uses HTTP/1.1, or the protocols configured in {@link #httpClientOptions(HttpClientOptions)}.
     * An explicit maximum overrides the protocol and ALPN settings in a copy of those options. Passing null clears the
     * maximum and restores the original options.
     *
     * <p><strong>Code Sample</strong></p>
     *
     * <!-- src_embed readme-sample-configureHttpVersion -->
     * <pre>
     * HttpClient client = new VertxHttpClientBuilder&#40;&#41;
     *     .maximumHttpVersion&#40;HttpProtocolVersion.HTTP_2&#41;
     *     .build&#40;&#41;;
     * </pre>
     * <!-- end readme-sample-configureHttpVersion -->
     *
     * @param httpVersion The maximum HTTP protocol version, or null to clear the setting.
     * @return The updated VertxHttpClientBuilder object.
     */
    public VertxHttpClientBuilder maximumHttpVersion(HttpProtocolVersion httpVersion) {
        this.maximumHttpVersion = httpVersion;
        return this;
    }

    /**
     * Sets the connection timeout for a request to be sent.
     * <p>
     * The connection timeout begins once the request attempts to connect to the remote host and finishes once the
     * connection is resolved.
     * <p>
     * If {@code connectTimeout} is null either {@link Configuration#PROPERTY_AZURE_REQUEST_CONNECT_TIMEOUT} or a
     * 10-second timeout will be used, if it is a {@link Duration} less than or equal to zero then no timeout will be
     * applied. When applying the timeout the greatest of one millisecond and the value of {@code connectTimeout} will
     * be used.
     * <p>
     * By default, the connection timeout is 10 seconds.
     *
     * @param connectTimeout Connect timeout duration.
     * @return The updated OkHttpAsyncHttpClientBuilder object.
     */
    public VertxHttpClientBuilder connectTimeout(Duration connectTimeout) {
        // setConnectionTimeout can be null
        this.connectTimeout = connectTimeout;
        return this;
    }

    /**
     * Sets the read timeout duration used when reading the server response.
     * <p>
     * The read timeout begins once the first response read is triggered after the server response is received. This
     * timeout triggers periodically but won't fire its operation if another read operation has completed between when
     * the timeout is triggered and completes.
     * <p>
     * If {@code readTimeout} is null or {@link Configuration#PROPERTY_AZURE_REQUEST_READ_TIMEOUT} or a 60-second
     * timeout will be used, if it is a {@link Duration} less than or equal to zero then no timeout period will be
     * applied to response read. When applying the timeout the greatest of one millisecond and the value of {@code
     * readTimeout} will be used.
     *
     * @param readTimeout Read timeout duration.
     * @return The updated OkHttpAsyncHttpClientBuilder object.
     */
    public VertxHttpClientBuilder readTimeout(Duration readTimeout) {
        this.readTimeout = readTimeout;
        return this;
    }

    /**
     * Sets the response timeout duration used when waiting for a server to reply.
     * <p>
     * The response timeout begins once the request write completes and finishes once the first response read is
     * triggered when the server response is received.
     * <p>
     * If {@code responseTimeout} is null either {@link Configuration#PROPERTY_AZURE_REQUEST_RESPONSE_TIMEOUT} or a
     * 60-second timeout will be used, if it is a {@link Duration} less than or equal to zero then no timeout will be
     * applied to the response. When applying the timeout the greatest of one millisecond and the value of {@code
     * responseTimeout} will be used.
     * <p>
     * Given OkHttp doesn't have an equivalent timeout for just responses, this is handled manually.
     *
     * @param responseTimeout Response timeout duration.
     * @return The updated VertxHttpClientBuilder object.
     */
    public VertxHttpClientBuilder responseTimeout(Duration responseTimeout) {
        this.responseTimeout = responseTimeout;
        return this;
    }

    /**
     * Sets the writing timeout for a request to be sent.
     * <p>
     * The writing timeout does not apply to the entire request but to the request being sent over the wire. For example
     * a request body which emits {@code 10} {@code 8KB} buffers will trigger {@code 10} write operations, the last
     * write tracker will update when each operation completes and the outbound buffer will be periodically checked to
     * determine if it is still draining.
     * <p>
     * If {@code writeTimeout} is null either {@link Configuration#PROPERTY_AZURE_REQUEST_WRITE_TIMEOUT} or a 60-second
     * timeout will be used, if it is a {@link Duration} less than or equal to zero then no write timeout will be
     * applied. When applying the timeout the greatest of one millisecond and the value of {@code writeTimeout} will be
     * used.
     *
     * @param writeTimeout Write operation timeout duration.
     * @return The updated VertxHttpClientBuilder object.
     */
    public VertxHttpClientBuilder writeTimeout(Duration writeTimeout) {
        this.writeTimeout = writeTimeout;
        return this;
    }

    /**
     * Sets proxy configuration.
     *
     * @param proxyOptions The proxy configuration to use.
     * @return The updated VertxHttpClientBuilder object.
     */
    public VertxHttpClientBuilder proxy(ProxyOptions proxyOptions) {
        this.proxyOptions = proxyOptions;
        return this;
    }

    /**
     * Sets the configuration store that is used during construction of the HTTP client.
     * <p>
     * The default configuration store is the {@link Configuration#getGlobalConfiguration() global configuration store}.
     * Timeouts explicitly set on this builder take precedence over this store, then the global store, then the default
     * timeout. Use {@link Configuration#NONE} to bypass other configuration settings during construction; unset
     * timeouts still fall back to the global store.
     *
     * @param configuration The configuration store.
     * @return The updated VertxHttpClientBuilder object.
     */
    public VertxHttpClientBuilder configuration(Configuration configuration) {
        this.configuration = configuration;
        return this;
    }

    /**
     * Sets custom {@link HttpClientOptions} for the constructed {@link io.vertx.core.http.HttpClient}.
     *
     * @param httpClientOptions The options of the web client.
     * @return The updated VertxHttpClientBuilder object
     */
    public VertxHttpClientBuilder httpClientOptions(HttpClientOptions httpClientOptions) {
        this.httpClientOptions = httpClientOptions;
        return this;
    }

    /**
     * Sets a custom {@link Vertx} instance that the constructed {@link io.vertx.core.http.HttpClient} will be created
     * with.
     *
     * @param vertx The vertx instance.
     * @return The updated VertxHttpClientBuilder object
     */
    public VertxHttpClientBuilder vertx(Vertx vertx) {
        this.vertx = vertx;
        return this;
    }

    // Sets the clock used to retire the clients of TLS client certificates that expired, for tests.
    VertxHttpClientBuilder clientCertificateBindingClock(Supplier<Instant> clock) {
        this.clientCertificateBindingClock = clock;
        return this;
    }

    /**
     * Creates a new Vert.x {@link HttpClient} instance on every call, using the configuration set in the builder at the
     * time of the build method call.
     *
     * @return A new Vert.x backed {@link HttpClient} instance.
     */
    public HttpClient build() {
        Vertx configuredVertx = this.vertx;
        if (configuredVertx == null) {
            ServiceLoader<VertxProvider> vertxProviders
                = ServiceLoader.load(VertxProvider.class, VertxProvider.class.getClassLoader());
            configuredVertx = getVertx(vertxProviders.iterator());
        }

        HttpClientOptions buildOptions = this.httpClientOptions;
        io.vertx.core.net.ProxyOptions requestProxyOptions = null;
        Pattern nonProxyHostsPattern = null;
        Duration writeTimeout = Duration.ZERO;
        if (buildOptions == null) {
            writeTimeout = getTimeout(this.writeTimeout, configuration, PROPERTY_AZURE_REQUEST_WRITE_TIMEOUT,
                DEFAULT_WRITE_TIMEOUT);
            buildOptions = new HttpClientOptions().setIdleTimeoutUnit(TimeUnit.MILLISECONDS)
                .setConnectTimeout((int) getTimeout(this.connectTimeout, configuration,
                    PROPERTY_AZURE_REQUEST_CONNECT_TIMEOUT, DEFAULT_CONNECT_TIMEOUT).toMillis())
                .setReadIdleTimeout((int) getTimeout(this.readTimeout, configuration,
                    PROPERTY_AZURE_REQUEST_READ_TIMEOUT, DEFAULT_READ_TIMEOUT).toMillis());

            // For now, set the max header size to 256 KB. Follow up to see if this should be configurable.
            buildOptions.setMaxHeaderSize(256 * 1024);

            Configuration buildConfiguration
                = (configuration == null) ? Configuration.getGlobalConfiguration() : configuration;

            ProxyOptions buildProxyOptions
                = (proxyOptions == null) ? ProxyOptions.fromConfiguration(buildConfiguration, true) : proxyOptions;

            if (buildProxyOptions != null) {
                io.vertx.core.net.ProxyOptions vertxProxyOptions = new io.vertx.core.net.ProxyOptions();
                InetSocketAddress proxyAddress = buildProxyOptions.getAddress();

                if (proxyAddress != null) {
                    vertxProxyOptions.setHost(proxyAddress.getHostName());
                    vertxProxyOptions.setPort(proxyAddress.getPort());
                }

                String proxyUsername = buildProxyOptions.getUsername();
                String proxyPassword = buildProxyOptions.getPassword();
                if (!CoreUtils.isNullOrEmpty(proxyUsername) && !CoreUtils.isNullOrEmpty(proxyPassword)) {
                    vertxProxyOptions.setUsername(proxyUsername);
                    vertxProxyOptions.setPassword(proxyPassword);
                }

                ProxyOptions.Type type = buildProxyOptions.getType();
                if (type != null) {
                    try {
                        ProxyType proxyType = ProxyType.valueOf(type.name());
                        vertxProxyOptions.setType(proxyType);
                    } catch (IllegalArgumentException e) {
                        throw LOGGER.logExceptionAsError(
                            new IllegalArgumentException("Unknown Vert.x proxy type: " + type.name(), e));
                    }
                }

                String nonProxyHosts = buildProxyOptions.getNonProxyHosts();
                if (CoreUtils.isNullOrEmpty(nonProxyHosts)) {
                    buildOptions.setProxyOptions(vertxProxyOptions);
                } else if (ProxyOptionsAccessHelper.getNonProxyHostsParserVersion(buildProxyOptions) == 2) {
                    // Vert.x can't match the non-proxy hosts regex, and a request can't opt out of a proxy set on
                    // HttpClientOptions. Instead, VertxHttpClient sets the proxy on each request whose host doesn't
                    // match.
                    requestProxyOptions = vertxProxyOptions;
                    nonProxyHostsPattern = Pattern.compile(nonProxyHosts, Pattern.CASE_INSENSITIVE);
                } else {
                    for (String nonProxyHost : removeNonProxyHostsSanitation(nonProxyHosts)) {
                        buildOptions.addNonProxyHost(nonProxyHost);
                    }

                    buildOptions.setProxyOptions(vertxProxyOptions);
                }
            }
        }

        if (maximumHttpVersion != null) {
            buildOptions = new HttpClientOptions(buildOptions);
            if (maximumHttpVersion == HttpProtocolVersion.HTTP_1_1) {
                buildOptions.setProtocolVersion(HttpVersion.HTTP_1_1)
                    .setUseAlpn(false)
                    .setAlpnVersions(Collections.singletonList(HttpVersion.HTTP_1_1));
            } else if (maximumHttpVersion == HttpProtocolVersion.HTTP_2) {
                buildOptions.setProtocolVersion(HttpVersion.HTTP_2)
                    .setUseAlpn(true)
                    .setAlpnVersions(Arrays.asList(HttpVersion.HTTP_2, HttpVersion.HTTP_1_1));
            }
        }

        io.vertx.core.http.HttpClient client = VERTX_HTTP_CLIENT_FACTORY.apply(configuredVertx, buildOptions);

        // Clients for requests bound to a TLS client certificate are created on the same Vert.x instance, from the
        // options as they are now.
        Vertx boundVertx = configuredVertx;
        HttpClientOptions boundOptions = new HttpClientOptions(buildOptions);
        ClientCertificateBoundClients boundClients = new ClientCertificateBoundClients(
            binding -> VERTX_HTTP_CLIENT_FACTORY.apply(boundVertx,
                ClientCertificateBinder.bindToCertificate(boundOptions, binding)),
            clientCertificateBindingClock, ClientCertificateBoundClients.DEFAULT_MAXIMUM_CLIENTS);

        return new VertxHttpClient(
            client, buildOptions, requestProxyOptions, nonProxyHostsPattern, getTimeout(this.responseTimeout,
                configuration, PROPERTY_AZURE_REQUEST_RESPONSE_TIMEOUT, DEFAULT_RESPONSE_TIMEOUT),
            writeTimeout, boundClients);
    }

    static Vertx getVertx(Iterator<VertxProvider> iterator) {
        Vertx configuredVertx;
        if (iterator.hasNext()) {
            VertxProvider provider = iterator.next();
            configuredVertx = provider.createVertx();
            LOGGER.verbose("Using {} as the VertxProvider.", provider.getClass().getName());

            while (iterator.hasNext()) {
                VertxProvider ignoredProvider = iterator.next();
                LOGGER.warning("Multiple VertxProviders were found on the classpath, ignoring {}.",
                    ignoredProvider.getClass().getName());
            }
        } else {
            configuredVertx = DefaultVertx.DEFAULT_VERTX.getVertx();
        }

        return configuredVertx;
    }

    /**
     * Reverses non-proxy host string sanitization applied by {@link ProxyOptions}.
     * <p>
     * This is necessary as Vert.x will apply its own sanitization logic. It's only used for non-proxy hosts converted
     * by version 1 of the {@link ProxyOptions} parser.
     *
     * @param nonProxyHosts The list of non-proxy hosts
     * @return String array of proxy host strings without sanitation.
     */
    private String[] removeNonProxyHostsSanitation(String nonProxyHosts) {
        String nonProxyHostsSanitationRemoved
            = NON_PROXY_HOST_REMOVE_SANITIZATION.matcher(nonProxyHosts).replaceAll("");

        nonProxyHostsSanitationRemoved
            = NON_PROXY_HOST_DOT_STAR.matcher(nonProxyHostsSanitationRemoved).replaceAll("*");

        return NON_PROXY_HOSTS_SPLIT.split(nonProxyHostsSanitationRemoved);
    }

    // Enum Singleton Pattern
    private enum DefaultVertx {
        DEFAULT_VERTX(Vertx.vertx());

        private final Vertx vertx;

        DefaultVertx(Vertx vertx) {
            this.vertx = vertx;
            Runtime.getRuntime().addShutdownHook(new Thread(getVertxCloseRunnable(vertx)));
        }

        private Vertx getVertx() {
            return vertx;
        }
    }

    /**
     * Gets a {@link Runnable} to close the embedded {@link Vertx} instance on shutdown.
     *
     * @param vertxToClose The {@link Vertx} instance to close on shutdown
     * @return The {@link Runnable} action to close the embedded {@link Vertx} instance
     */
    private static Runnable getVertxCloseRunnable(Vertx vertxToClose) {
        return () -> {
            CountDownLatch latch = new CountDownLatch(1);
            if (vertxToClose != null) {
                vertxToClose.close().andThen(event -> {
                    if (event.failed() && event.cause() != null) {
                        LOGGER.logThrowableAsError(event.cause());
                    }
                    latch.countDown();
                });
            }

            try {
                if (!latch.await(1, TimeUnit.MINUTES)) {
                    LOGGER.warning("Timeout closing Vertx");
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        };
    }
}
