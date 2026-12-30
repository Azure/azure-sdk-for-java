// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.core.http.netty;

import com.azure.core.credential.ClientCertificateBinding;
import com.azure.core.http.HttpRequest;
import com.azure.core.http.HttpProtocolVersion;
import com.azure.core.http.ProxyOptions;
import com.azure.core.http.netty.implementation.AzureNettyHttpClientContext;
import com.azure.core.http.netty.implementation.AzureSdkHandler;
import com.azure.core.http.netty.implementation.ChallengeHolder;
import com.azure.core.http.netty.implementation.ClientCertificateBoundClients;
import com.azure.core.http.netty.implementation.ClientCertificateBoundClients.BoundClient;
import com.azure.core.http.netty.implementation.HttpProxyHandler;
import com.azure.core.http.netty.implementation.NettyUtility;
import com.azure.core.http.netty.implementation.NonProxyHostAddressResolverGroup;
import com.azure.core.util.AuthorizationChallengeHandler;
import com.azure.core.util.Configuration;
import com.azure.core.util.Context;
import com.azure.core.util.CoreUtils;
import com.azure.core.util.logging.ClientLogger;
import io.netty.buffer.PooledByteBufAllocator;
import io.netty.channel.ChannelOption;
import io.netty.channel.EventLoopGroup;
import io.netty.handler.logging.LoggingHandler;
import io.netty.handler.ssl.SslContextBuilder;
import io.netty.resolver.DefaultAddressResolverGroup;
import io.netty.resolver.NoopAddressResolverGroup;
import io.netty.util.internal.SystemPropertyUtil;
import reactor.netty.Connection;
import reactor.netty.NettyPipeline;
import reactor.netty.http.Http11SslContextSpec;
import reactor.netty.http.Http2SslContextSpec;
import reactor.netty.http.HttpDecoderSpec;
import reactor.netty.http.HttpProtocol;
import reactor.netty.http.client.HttpClient;
import reactor.netty.http.client.HttpClientRequest;
import reactor.netty.http.client.HttpResponseDecoderSpec;
import reactor.netty.resources.ConnectionProvider;
import reactor.netty.tcp.SslProvider;
import reactor.netty.transport.AddressUtils;
import reactor.netty.transport.ProxyProvider;

import javax.net.ssl.TrustManagerFactory;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.nio.ByteBuffer;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Function;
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
 * <p>
 * Builder class responsible for creating instances of {@link com.azure.core.http.HttpClient} backed by Reactor Netty.
 * The client built from this builder can support sending requests synchronously and asynchronously.
 * Use {@link com.azure.core.http.HttpClient#sendSync(HttpRequest, Context)} to send the provided request
 * synchronously with contextual information.
 * </p>
 *
 * <p>
 * <strong>Building a new HttpClient instance</strong>
 * </p>
 *
 * <!-- src_embed com.azure.core.http.netty.instantiation-simple -->
 * <pre>
 * HttpClient client = new NettyAsyncHttpClientBuilder&#40;&#41;
 *     .port&#40;8080&#41;
 *     .build&#40;&#41;;
 * </pre>
 * <!-- end com.azure.core.http.netty.instantiation-simple -->
 *
 * <p>
 * <strong>Building a new HttpClient instance using http proxy.</strong>
 * </p>
 *
 * <p>
 * Configuring the Netty client with a proxy is relevant when your application needs to communicate with Azure
 * services through a proxy server.
 * </p>
 *
 * <!-- src_embed com.azure.core.http.netty.instantiation-simple -->
 * <pre>
 * HttpClient client = new NettyAsyncHttpClientBuilder&#40;&#41;
 *     .port&#40;8080&#41;
 *     .build&#40;&#41;;
 * </pre>
 * <!-- end com.azure.core.http.netty.instantiation-simple -->
 *
 * <p>
 * <strong>Building a new HttpClient instance with HTTP/2 Support.</strong>
 * </p>
 *
 * <!-- src_embed com.azure.core.http.netty.instantiation-simple -->
 * <pre>
 * HttpClient client = new NettyAsyncHttpClientBuilder&#40;&#41;
 *     .port&#40;8080&#41;
 *     .build&#40;&#41;;
 * </pre>
 * <!-- end com.azure.core.http.netty.instantiation-simple -->
 *
 * <p>
 * It is also possible to create a Netty HttpClient that only supports HTTP/2.
 * </p>
 *
 * <!-- src_embed readme-sample-useHttp2OnlyWithConfiguredNettyClient -->
 * <pre>
 * &#47;&#47; Constructs an HttpClient that only supports HTTP&#47;2.
 * HttpClient client = new NettyAsyncHttpClientBuilder&#40;reactor.netty.http.client.HttpClient.create&#40;&#41;
 *     .protocol&#40;HttpProtocol.H2&#41;&#41;
 *     .build&#40;&#41;;
 * </pre>
 * <!-- end readme-sample-useHttp2OnlyWithConfiguredNettyClient -->
 *
 * <p>
 * <strong>Requests bound to a TLS client certificate</strong>
 * </p>
 *
 * <p>
 * Clients built by this builder support mutual TLS (mTLS) proof-of-possession (see
 * {@link com.azure.core.http.HttpClient#supportsClientCertificateBinding()}). A request whose access token is bound to a
 * client certificate goes over a connection pool used only for that certificate, configured like the builder's. It uses
 * the JDK's TLS implementation and the JVM's default trust, doesn't follow redirects, and is only sent over a connection
 * set up to present the certificate. The server can ask for the certificate during the TLS handshake or, with TLS 1.2,
 * after reading the request. A certificate's pool is closed when the certificate expires, or when more than 16
 * certificates are in use, least recently used first. When the builder is created from a Reactor Netty
 * {@link HttpClient}, these requests share that client's connection pool, and its SSL configuration doesn't apply to
 * them.
 * </p>
 *
 * @see HttpClient
 * @see NettyAsyncHttpClient
 */
public class NettyAsyncHttpClientBuilder {
    // NettyAsyncHttpClientBuilder may be instantiated many times, use a static logger.
    private static final ClientLogger LOGGER = new ClientLogger(NettyAsyncHttpClientBuilder.class);

    static {
        NettyUtility.validateNettyVersions();
    }

    private final HttpClient baseHttpClient;
    private ProxyOptions proxyOptions;
    private ConnectionProvider connectionProvider;
    private boolean enableWiretap;
    private int port = 80;
    private EventLoopGroup eventLoopGroup;
    private Configuration configuration;
    private boolean disableBufferCopy;
    private Duration connectTimeout;
    private Duration writeTimeout;
    private Duration responseTimeout;
    private Duration readTimeout;
    private HttpProtocolVersion maximumHttpVersion;
    private TrustManagerFactory clientCertificateBindingTrustManagerFactory;
    private Supplier<Instant> clientCertificateBindingClock = Instant::now;

    /**
     * Creates a new builder instance, where a builder is capable of generating multiple instances of {@link
     * com.azure.core.http.HttpClient} backed by Reactor Netty.
     */
    public NettyAsyncHttpClientBuilder() {
        this.baseHttpClient = null;
    }

    /**
     * Creates a new builder instance, where a builder is capable of generating multiple instances of {@link HttpClient}
     * based on the provided Reactor Netty HttpClient.
     *
     * <!-- src_embed com.azure.core.http.netty.from-existing-http-client -->
     * <pre>
     * &#47;&#47; Creates a reactor-netty client with netty logging enabled.
     * reactor.netty.http.client.HttpClient baseHttpClient = reactor.netty.http.client.HttpClient.create&#40;&#41;
     *     .wiretap&#40;TcpClient.class.getName&#40;&#41;, LogLevel.INFO&#41;;
     * &#47;&#47; Create an HttpClient based on above reactor-netty client and configure EventLoop count.
     * HttpClient client = new NettyAsyncHttpClientBuilder&#40;baseHttpClient&#41;
     *     .eventLoopGroup&#40;new MultiThreadIoEventLoopGroup&#40;5, NioIoHandler.newFactory&#40;&#41;&#41;&#41;
     *     .build&#40;&#41;;
     * </pre>
     * <!-- end com.azure.core.http.netty.from-existing-http-client -->
     *
     * @param nettyHttpClient base reactor netty HttpClient
     */
    public NettyAsyncHttpClientBuilder(HttpClient nettyHttpClient) {
        this.baseHttpClient = Objects.requireNonNull(nettyHttpClient, "'nettyHttpClient' cannot be null.");
    }

    /**
     * Sets the maximum HTTP protocol version the client supports.
     * <p>
     * {@link HttpProtocolVersion#HTTP_2} enables HTTP/2 with HTTP/1.1 fallback. HTTP/2 is negotiated over TLS; plain HTTP
     * requests continue to use HTTP/1.1.
     * <p>
     * By default, the client uses HTTP/1.1, or the protocols configured on the Reactor Netty client passed to
     * {@link #NettyAsyncHttpClientBuilder(HttpClient)}. An explicit maximum overrides those protocols. Passing null
     * clears the maximum and restores that default behavior.
     * <p>
     * A custom SSL context supplied in the Reactor Netty client is retained. Configure its ALPN protocols to match the
     * requested maximum HTTP version.
     *
     * <p><strong>Code Sample</strong></p>
     *
     * <!-- src_embed readme-sample-configureHttpVersion -->
     * <pre>
     * HttpClient client = new NettyAsyncHttpClientBuilder&#40;&#41;
     *     .maximumHttpVersion&#40;HttpProtocolVersion.HTTP_2&#41;
     *     .build&#40;&#41;;
     * </pre>
     * <!-- end readme-sample-configureHttpVersion -->
     *
     * @param httpVersion The maximum HTTP protocol version, or null to clear the setting.
     * @return The updated NettyAsyncHttpClientBuilder object.
     */
    public NettyAsyncHttpClientBuilder maximumHttpVersion(HttpProtocolVersion httpVersion) {
        this.maximumHttpVersion = httpVersion;
        return this;
    }

    /**
     * Creates a new Netty-backed {@link com.azure.core.http.HttpClient} instance on every call, using the configuration
     * set in the builder at the time of the build method call. Please be aware that client built from this builder can
     * support synchronously and asynchronously call of sending request. Use
     * {@link com.azure.core.http.HttpClient#sendSync(HttpRequest, Context)} to send the provided request synchronously
     * with contextual information.
     *
     * @return A new Netty-backed {@link com.azure.core.http.HttpClient} instance.
     * @throws IllegalStateException If the builder is configured to use an unknown proxy type.
     */
    public com.azure.core.http.HttpClient build() {
        HttpClient nettyHttpClient;

        Configuration buildConfiguration
            = (configuration == null) ? Configuration.getGlobalConfiguration() : configuration;

        ProxyOptions buildProxyOptions
            = proxyOptions == null ? ProxyOptions.fromConfiguration(buildConfiguration, true) : proxyOptions;

        /*
         * Only configure the custom authorization challenge handler and challenge holder when using an authenticated
         * HTTP proxy. All other proxying such as SOCKS4, SOCKS5, and anonymous HTTP will use Netty's built-in handlers.
         */
        boolean useCustomProxyHandler = shouldUseCustomProxyHandler(buildProxyOptions);
        AuthorizationChallengeHandler handler = useCustomProxyHandler
            ? new AuthorizationChallengeHandler(buildProxyOptions.getUsername(), buildProxyOptions.getPassword())
            : null;
        AtomicReference<ChallengeHolder> proxyChallengeHolder = useCustomProxyHandler ? new AtomicReference<>() : null;
        ClientSettings settings = new ClientSettings(this, buildProxyOptions, handler, proxyChallengeHolder);

        if (this.baseHttpClient != null) {
            nettyHttpClient = baseHttpClient;
        } else if (this.connectionProvider != null) {
            nettyHttpClient = HttpClient.create(this.connectionProvider);
        } else {
            nettyHttpClient = HttpClient.create();
        }

        nettyHttpClient = settings.configure(nettyHttpClient);
        ClientCertificateBoundClients boundClients
            = new ClientCertificateBoundClients(createBoundClientFactory(settings, nettyHttpClient),
                clientCertificateBindingClock, ClientCertificateBoundClients.DEFAULT_MAXIMUM_CLIENTS);

        return new NettyAsyncHttpClient(nettyHttpClient, disableBufferCopy, settings.addProxyHandler, boundClients);
    }

    /*
     * Creates the Reactor Netty clients for requests whose access token is bound to a TLS client certificate. Each
     * client presents only that certificate, using the JDK's TLS implementation, tags its connections with the
     * certificate's key ID, and doesn't follow redirects.
     */
    private Function<ClientCertificateBinding, BoundClient> createBoundClientFactory(ClientSettings settings,
        HttpClient configuredClient) {
        TrustManagerFactory trustManagerFactory = this.clientCertificateBindingTrustManagerFactory;

        if (this.baseHttpClient != null) {
            // Reactor Netty can't change the connection provider of a client, so clients bound to a certificate share
            // the connection pool of the client passed to the builder. Checking which certificate each connection was
            // set up for, before each request, keeps their connections apart.
            return binding -> new BoundClient(bindToCertificate(configuredClient, binding, trustManagerFactory), null,
                binding);
        }

        // Each certificate gets its own connection pool, configured like the builder's.
        ConnectionProvider sharedConnectionProvider = this.connectionProvider;
        return binding -> {
            ConnectionProvider ownedConnectionProvider;
            if (sharedConnectionProvider == null) {
                ownedConnectionProvider = ConnectionProvider.create("azure-sdk-client-certificate",
                    Math.max(ConnectionProvider.DEFAULT_POOL_MAX_CONNECTIONS, 500));
            } else {
                ConnectionProvider.Builder builder = sharedConnectionProvider.mutate();
                ownedConnectionProvider = builder == null ? null : builder.build();
            }

            // A connection provider that can't be copied is shared, like the pool of a client passed to the builder.
            HttpClient client = HttpClient
                .create(ownedConnectionProvider == null ? sharedConnectionProvider : ownedConnectionProvider);
            return new BoundClient(bindToCertificate(settings.configure(client), binding, trustManagerFactory),
                ownedConnectionProvider, binding);
        };
    }

    private static HttpClient bindToCertificate(HttpClient client, ClientCertificateBinding binding,
        TrustManagerFactory trustManagerFactory) {
        Consumer<SslContextBuilder> configureSslContext = sslContextBuilder -> {
            // The private key may only be usable through the Java Cryptography Architecture, so this uses the JDK's TLS
            // implementation.
            sslContextBuilder.sslProvider(io.netty.handler.ssl.SslProvider.JDK).keyManager(binding.getKeyManager());
            if (trustManagerFactory != null) {
                sslContextBuilder.trustManager(trustManagerFactory);
            }
        };

        SslProvider.GenericSslContextSpec<SslContextBuilder> sslContextSpec
            = Arrays.asList(client.configuration().protocols()).contains(HttpProtocol.H2)
                ? Http2SslContextSpec.forClient().configure(configureSslContext)
                : Http11SslContextSpec.forClient().configure(configureSslContext);

        return client.secure(spec -> spec.sslContext(sslContextSpec))
            .followRedirect(false)
            .doOnChannelInit((observer, channel, remoteAddress) -> {
                channel.attr(NettyAsyncHttpClient.CLIENT_CERTIFICATE_KEY_ID).set(binding.getKeyId());
            });
    }

    /*
     * The configuration applied to each Reactor Netty client that a built client uses. It's taken from the builder when
     * the client is built, so that later changes to the builder don't affect it.
     */
    private static final class ClientSettings {
        private final HttpProtocolVersion maximumHttpVersion;
        private final int port;
        private final boolean enableWiretap;
        private final EventLoopGroup eventLoopGroup;
        private final ProxyOptions buildProxyOptions;
        private final AuthorizationChallengeHandler handler;
        private final AtomicReference<ChallengeHolder> proxyChallengeHolder;
        private final long writeTimeout;
        private final long responseTimeout;
        private final long readTimeout;
        private final long connectTimeoutMillis;
        private final boolean addProxyHandler;

        private ClientSettings(NettyAsyncHttpClientBuilder builder, ProxyOptions buildProxyOptions,
            AuthorizationChallengeHandler handler, AtomicReference<ChallengeHolder> proxyChallengeHolder) {
            this.maximumHttpVersion = builder.maximumHttpVersion;
            this.port = builder.port;
            this.enableWiretap = builder.enableWiretap;
            this.eventLoopGroup = builder.eventLoopGroup;
            this.buildProxyOptions = buildProxyOptions;
            this.handler = handler;
            this.proxyChallengeHolder = proxyChallengeHolder;
            this.writeTimeout = getTimeout(builder.writeTimeout, builder.configuration,
                PROPERTY_AZURE_REQUEST_WRITE_TIMEOUT, DEFAULT_WRITE_TIMEOUT).toMillis();
            this.responseTimeout = getTimeout(builder.responseTimeout, builder.configuration,
                PROPERTY_AZURE_REQUEST_RESPONSE_TIMEOUT, DEFAULT_RESPONSE_TIMEOUT).toMillis();
            this.readTimeout = getTimeout(builder.readTimeout, builder.configuration,
                PROPERTY_AZURE_REQUEST_READ_TIMEOUT, DEFAULT_READ_TIMEOUT).toMillis();
            this.connectTimeoutMillis = getTimeout(builder.connectTimeout, builder.configuration,
                PROPERTY_AZURE_REQUEST_CONNECT_TIMEOUT, DEFAULT_CONNECT_TIMEOUT).toMillis();
            this.addProxyHandler = buildProxyOptions != null && handler != null;
        }

        private HttpClient configure(HttpClient nettyHttpClient) {
            // Used to track if the builder set the DefaultAddressResolverGroup. If it did, when proxying it allows the
            // no-op address resolver to be set.
            boolean setDefaultAddressResolverGroup = false;

            if (maximumHttpVersion == HttpProtocolVersion.HTTP_1_1) {
                nettyHttpClient = nettyHttpClient.protocol(HttpProtocol.HTTP11);
            } else if (maximumHttpVersion == HttpProtocolVersion.HTTP_2) {
                nettyHttpClient = nettyHttpClient.protocol(HttpProtocol.HTTP11, HttpProtocol.H2);
            }

            // Keep the pooled default while respecting allocator choices made by the application.
            if (!nettyHttpClient.configuration().options().containsKey(ChannelOption.ALLOCATOR)
                && !SystemPropertyUtil.contains("io.netty.allocator.type")) {
                // If ChannelOptions and io.netty.allocator.type wasn't configured with an allocator fallback to the
                // default setting from Netty 4.1 which was the pooled allocator. Otherwise, respect the configuration,
                // be it ChannelOptions or io.netty.allocator.type. In the future, this should be validated for if this
                // should use the new Netty 4.2 default which is an adaptive allocator.
                nettyHttpClient = nettyHttpClient.option(ChannelOption.ALLOCATOR, PooledByteBufAllocator.DEFAULT);
            }

            // If a resolver hasn't been set, set the default one.
            if (nettyHttpClient.configuration().resolver() == null) {
                nettyHttpClient = nettyHttpClient.resolver(DefaultAddressResolverGroup.INSTANCE);
                setDefaultAddressResolverGroup = true;
            }

            // Get the initial HttpResponseDecoderSpec and update it.
            // .httpResponseDecoder passes a new HttpResponseDecoderSpec and any existing configuration should be
            // updated instead of overwritten.
            HttpResponseDecoderSpec initialSpec = nettyHttpClient.configuration().decoder();
            nettyHttpClient = nettyHttpClient.port(port)
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, (int) connectTimeoutMillis)
                .httpResponseDecoder(httpResponseDecoderSpec -> {
                    int maxHeaderSize = initialSpec.maxHeaderSize();
                    if (maxHeaderSize == HttpDecoderSpec.DEFAULT_MAX_HEADER_SIZE) {
                        // Only change the max header size if it is the default value. If it's set, this was done
                        // external to the SDK and we should respect that.
                        // For now, set the max header size to 256 KB. Follow up to see if this should be configurable.
                        maxHeaderSize = 256 * 1024;
                    }

                    // TODO (alzimmer): What does validating HTTP response headers get us?
                    return initialSpec.validateHeaders(false).maxHeaderSize(maxHeaderSize);
                })
                .doOnRequest((request, connection) -> addHandler(request, connection, writeTimeout, responseTimeout,
                    readTimeout))
                .doAfterResponseSuccess((ignored, connection) -> removeHandler(connection));

            LoggingHandler loggingHandler = nettyHttpClient.configuration().loggingHandler();
            if (loggingHandler == null) {
                // Only enable wiretap if the LoggingHandler is null. If the LoggingHandler isn't null this means that a
                // base client was passed with logging enabled. 'wiretap(boolean)' is a basic API that doesn't allow
                // for in-depth settings to be done on how logging works, so setting it always can replace a customized
                // logger with a basic one that isn't as useful in troubleshooting scenarios.
                nettyHttpClient.wiretap(enableWiretap);
            }

            if (eventLoopGroup != null) {
                nettyHttpClient = nettyHttpClient.runOn(eventLoopGroup);
            }

            // Proxy configurations are present, set up a proxy in Netty.
            if (buildProxyOptions != null) {
                Pattern nonProxyHostsPattern = CoreUtils.isNullOrEmpty(buildProxyOptions.getNonProxyHosts())
                    ? null
                    : Pattern.compile(buildProxyOptions.getNonProxyHosts(), Pattern.CASE_INSENSITIVE);

                // Determine if custom handling will be used, otherwise use Netty's built-in handlers.
                if (handler != null) {
                    /*
                     * Configure the request Channel to be initialized with a ProxyHandler. The ProxyHandler is the
                     * first operation in the pipeline as it needs to handle sending a CONNECT request to the proxy
                     * before any request data is sent.
                     */
                    nettyHttpClient = nettyHttpClient.doOnChannelInit((connectionObserver, channel, socketAddress) -> {
                        if (shouldApplyProxy(socketAddress, nonProxyHostsPattern)) {
                            HttpProxyHandler httpProxyHandler
                                = new HttpProxyHandler(AddressUtils.replaceWithResolved(buildProxyOptions.getAddress()),
                                    handler, proxyChallengeHolder);
                            httpProxyHandler.setConnectTimeoutMillis(connectTimeoutMillis);
                            channel.pipeline().addFirst(NettyPipeline.ProxyHandler, httpProxyHandler);
                        }
                    });
                } else {
                    nettyHttpClient = nettyHttpClient
                        .proxy(proxy -> proxy.type(toReactorNettyProxyType(buildProxyOptions.getType()))
                            .socketAddress(buildProxyOptions.getAddress())
                            .connectTimeoutMillis(connectTimeoutMillis)
                            .username(buildProxyOptions.getUsername())
                            .password(ignored -> buildProxyOptions.getPassword())
                            .nonProxyHosts(buildProxyOptions.getNonProxyHosts()));
                }

                if (setDefaultAddressResolverGroup) {
                    if (nonProxyHostsPattern != null) {
                        // Special handling for proxy configurations with non-proxy hosts to use a resolver that can
                        // alternate between the no-op resolver for proxying situations and the default resolve for
                        // non-proxy situation.
                        nettyHttpClient
                            = nettyHttpClient.resolver(new NonProxyHostAddressResolverGroup(nonProxyHostsPattern));
                    } else {
                        // This mimics behaviors seen when Reactor Netty proxying is used.
                        nettyHttpClient = nettyHttpClient.resolver(NoopAddressResolverGroup.INSTANCE);
                    }
                }
            }

            return nettyHttpClient;
        }
    }

    /**
     * Sets the connection provider.
     *
     * <p><strong>Code Sample</strong></p>
     *
     * <!-- src_embed com.azure.core.http.netty.NettyAsyncHttpClientBuilder.connectionProvider#ConnectionProvider -->
     * <pre>
     * &#47;&#47; The following creates a connection provider which will have each connection use the base name
     * &#47;&#47; 'myHttpConnection', has a limit of 500 concurrent connections in the connection pool, has no limit on the
     * &#47;&#47; number of connection requests that can be pending when all connections are in use, and removes a connection
     * &#47;&#47; from the pool if the connection isn't used for 60 seconds.
     * ConnectionProvider connectionProvider = ConnectionProvider.builder&#40;&quot;myHttpConnection&quot;&#41;
     *     .maxConnections&#40;500&#41;
     *     .pendingAcquireMaxCount&#40;-1&#41;
     *     .maxIdleTime&#40;Duration.ofSeconds&#40;60&#41;&#41;
     *     .build&#40;&#41;;
     *
     * HttpClient client = new NettyAsyncHttpClientBuilder&#40;&#41;
     *     .connectionProvider&#40;connectionProvider&#41;
     *     .build&#40;&#41;;
     * </pre>
     * <!-- end com.azure.core.http.netty.NettyAsyncHttpClientBuilder.connectionProvider#ConnectionProvider -->
     *
     * @param connectionProvider the connection provider
     * @return the updated {@link NettyAsyncHttpClientBuilder} object.
     */
    public NettyAsyncHttpClientBuilder connectionProvider(ConnectionProvider connectionProvider) {
        // Enables overriding the default reactor-netty connection/channel pool.
        if (connectionProvider != null) {
            LOGGER.verbose("Setting ConnectionProvider for the Reactor Netty HttpClient. Please be aware of the "
                + "differences in runtime behavior when creating a default Reactor Netty HttpClient vs an HttpClient"
                + "with a specified ConnectionProvider. For more details see "
                + "https://aka.ms/azsdk/java/docs/configure-httpclient.");
        }

        this.connectionProvider = connectionProvider;
        return this;
    }

    NettyAsyncHttpClientBuilder connectionProviderInternal(ConnectionProvider connectionProvider) {
        this.connectionProvider = connectionProvider;
        return this;
    }

    // Sets the trust for the connections of requests bound to a TLS client certificate, for tests against a local server.
    NettyAsyncHttpClientBuilder clientCertificateBindingTrustManagerFactory(TrustManagerFactory trustManagerFactory) {
        this.clientCertificateBindingTrustManagerFactory = trustManagerFactory;
        return this;
    }

    // Sets the clock used to retire the connection pools of expired client certificates, for tests.
    NettyAsyncHttpClientBuilder clientCertificateBindingClock(Supplier<Instant> clock) {
        this.clientCertificateBindingClock = clock;
        return this;
    }

    /**
     * Sets the {@link ProxyOptions proxy options} that the client will use.
     *
     * @param proxyOptions The proxy configuration to use.
     * @return the updated NettyAsyncHttpClientBuilder object.
     */
    public NettyAsyncHttpClientBuilder proxy(ProxyOptions proxyOptions) {
        // proxyOptions can be null
        this.proxyOptions = proxyOptions;
        return this;
    }

    /**
     * Enables the Netty wiretap feature.
     *
     * @param enableWiretap Flag indicating wiretap status
     * @return the updated NettyAsyncHttpClientBuilder object.
     * @deprecated If logging should be enabled as the Reactor Netty level, construct the builder using
     * {@link #NettyAsyncHttpClientBuilder(HttpClient)} where the passed Reactor Netty HttpClient has logging
     * configured.
     */
    @Deprecated
    public NettyAsyncHttpClientBuilder wiretap(boolean enableWiretap) {
        this.enableWiretap = enableWiretap;
        return this;
    }

    /**
     * Sets the port which this client should connect, which by default will be set to port 80.
     *
     * @param port The port to connect to.
     * @return the updated NettyAsyncHttpClientBuilder object.
     */
    public NettyAsyncHttpClientBuilder port(int port) {
        this.port = port;
        return this;
    }

    /**
     * Sets the NIO event loop group that will be used to run IO loops.
     *
     * @param nioEventLoopGroup The {@link io.netty.channel.nio.NioEventLoopGroup} that will run IO loops.
     * @return the updated NettyAsyncHttpClientBuilder object.
     * @deprecated deprecated in favor of {@link #eventLoopGroup(EventLoopGroup)}.
     */
    @Deprecated
    public NettyAsyncHttpClientBuilder nioEventLoopGroup(io.netty.channel.nio.NioEventLoopGroup nioEventLoopGroup) {
        this.eventLoopGroup = nioEventLoopGroup;
        return this;
    }

    /**
     * Sets the IO event loop group that will be used to run IO loops.
     *
     * <p><strong>Code Samples</strong></p>
     *
     * <!-- src_embed com.azure.core.http.netty.NettyAsyncHttpClientBuilder#eventLoopGroup -->
     * <pre>
     * int threadCount = 5;
     * HttpClient client = new NettyAsyncHttpClientBuilder&#40;&#41;
     *     .eventLoopGroup&#40;new MultiThreadIoEventLoopGroup&#40;threadCount, NioIoHandler.newFactory&#40;&#41;&#41;&#41;
     *     .build&#40;&#41;;
     * </pre>
     * <!-- end com.azure.core.http.netty.NettyAsyncHttpClientBuilder#eventLoopGroup -->
     *
     * @param eventLoopGroup The {@link EventLoopGroup} that will run IO loops.
     * @return the updated NettyAsyncHttpClientBuilder object.
     */
    public NettyAsyncHttpClientBuilder eventLoopGroup(EventLoopGroup eventLoopGroup) {
        this.eventLoopGroup = eventLoopGroup;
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
     * @param configuration The configuration store used to
     * @return The updated NettyAsyncHttpClientBuilder object.
     */
    public NettyAsyncHttpClientBuilder configuration(Configuration configuration) {
        this.configuration = configuration;
        return this;
    }

    /**
     * Disables deep copy of response {@link ByteBuffer} into a heap location that is managed by this client as opposed
     * to the underlying netty library which may use direct buffer pool.
     * <br>
     * <b>
     * Caution: Disabling this is not recommended as it can lead to data corruption if the downstream consumers of the
     * response do not handle the byte buffers before netty releases them.
     * </b>
     * If copy is disabled, underlying Netty layer can potentially reclaim byte array backed by the {@code ByteBuffer}
     * upon the return of {@code onNext()}. So, users should ensure they process the {@link ByteBuffer} immediately and
     * then return.
     *
     * <!-- src_embed com.azure.core.http.netty.disabled-buffer-copy -->
     * <pre>
     * HttpClient client = new NettyAsyncHttpClientBuilder&#40;&#41;
     *     .port&#40;8080&#41;
     *     .disableBufferCopy&#40;true&#41;
     *     .build&#40;&#41;;
     *
     * client.send&#40;httpRequest&#41;
     *     .flatMapMany&#40;response -&gt; response.getBody&#40;&#41;&#41;
     *     .map&#40;byteBuffer -&gt; completeProcessingByteBuffer&#40;byteBuffer&#41;&#41;
     *     .subscribe&#40;&#41;;
     * </pre>
     * <!-- end com.azure.core.http.netty.disabled-buffer-copy -->
     *
     * @param disableBufferCopy If set to {@code true}, the client built from this builder will not deep-copy response
     * {@link ByteBuffer ByteBuffers}.
     * @return The updated {@link NettyAsyncHttpClientBuilder} object.
     */
    public NettyAsyncHttpClientBuilder disableBufferCopy(boolean disableBufferCopy) {
        this.disableBufferCopy = disableBufferCopy;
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
     * @return The updated {@link NettyAsyncHttpClientBuilder} object.
     */
    public NettyAsyncHttpClientBuilder connectTimeout(Duration connectTimeout) {
        this.connectTimeout = connectTimeout;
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
     * @return The updated {@link NettyAsyncHttpClientBuilder} object.
     */
    public NettyAsyncHttpClientBuilder writeTimeout(Duration writeTimeout) {
        this.writeTimeout = writeTimeout;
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
     *
     * @param responseTimeout Response timeout duration.
     * @return The updated {@link NettyAsyncHttpClientBuilder} object.
     */
    public NettyAsyncHttpClientBuilder responseTimeout(Duration responseTimeout) {
        this.responseTimeout = responseTimeout;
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
     * @return The updated {@link NettyAsyncHttpClientBuilder} object.
     */
    public NettyAsyncHttpClientBuilder readTimeout(Duration readTimeout) {
        this.readTimeout = readTimeout;
        return this;
    }

    private static boolean shouldUseCustomProxyHandler(ProxyOptions options) {
        return options != null && options.getUsername() != null && options.getType() == ProxyOptions.Type.HTTP;
    }

    private static ProxyProvider.Proxy toReactorNettyProxyType(ProxyOptions.Type azureProxyType) {
        switch (azureProxyType) {
            case HTTP:
                return ProxyProvider.Proxy.HTTP;

            case SOCKS4:
                return ProxyProvider.Proxy.SOCKS4;

            case SOCKS5:
                return ProxyProvider.Proxy.SOCKS5;

            default:
                throw LOGGER
                    .logExceptionAsError(new IllegalArgumentException("Unknown 'ProxyOptions.Type' enum value"));
        }
    }

    private static boolean shouldApplyProxy(SocketAddress socketAddress, Pattern nonProxyHostsPattern) {
        if (nonProxyHostsPattern == null) {
            return true;
        }

        if (!(socketAddress instanceof InetSocketAddress)) {
            return true;
        }

        InetSocketAddress inetSocketAddress = (InetSocketAddress) socketAddress;

        return !nonProxyHostsPattern.matcher(inetSocketAddress.getHostString()).matches();
    }

    /*
     * Request has started, add the Azure SDK ChannelAdapter.
     */
    private static void addHandler(HttpClientRequest request, Connection connection, long writeTimeout,
        long responseTimeout, long readTimeout) {
        AzureNettyHttpClientContext attr
            = request.currentContextView().getOrDefault(AzureNettyHttpClientContext.KEY, null);

        connection.addHandlerLast(AzureSdkHandler.HANDLER_NAME,
            new AzureSdkHandler(attr, writeTimeout, responseTimeout, readTimeout));
    }

    /*
     * Response has completed, remove the Azure SDK ChannelHandler.
     */
    private static void removeHandler(Connection connection) {
        connection.removeHandler(AzureSdkHandler.HANDLER_NAME);
    }
}
