// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.core.http.netty;

import com.azure.core.credential.ClientCertificateBinding;
import com.azure.core.http.HttpClient;
import com.azure.core.http.HttpHeader;
import com.azure.core.http.HttpRequest;
import com.azure.core.http.HttpResponse;
import com.azure.core.http.netty.implementation.AzureNettyHttpClientContext;
import com.azure.core.http.netty.implementation.ClientCertificateBoundClients;
import com.azure.core.http.netty.implementation.NettyAsyncHttpBufferedResponse;
import com.azure.core.http.netty.implementation.NettyAsyncHttpResponse;
import com.azure.core.http.netty.implementation.NettyUtility;
import com.azure.core.implementation.util.BinaryDataContent;
import com.azure.core.implementation.util.BinaryDataHelper;
import com.azure.core.implementation.util.ByteArrayContent;
import com.azure.core.implementation.util.ClientCertificateBindingException;
import com.azure.core.implementation.util.FileContent;
import com.azure.core.implementation.util.HttpUtils;
import com.azure.core.implementation.util.InputStreamContent;
import com.azure.core.implementation.util.SerializableContent;
import com.azure.core.implementation.util.StringContent;
import com.azure.core.util.BinaryData;
import com.azure.core.util.Context;
import com.azure.core.util.Contexts;
import com.azure.core.util.ProgressReporter;
import com.azure.core.util.logging.ClientLogger;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.Channel;
import io.netty.handler.codec.http.HttpHeaders;
import io.netty.handler.codec.http.HttpMethod;
import io.netty.handler.proxy.HttpProxyHandler;
import io.netty.handler.proxy.ProxyConnectException;
import io.netty.handler.ssl.SslHandler;
import io.netty.handler.stream.ChunkedNioFile;
import io.netty.handler.stream.ChunkedStream;
import io.netty.handler.stream.ChunkedWriteHandler;
import io.netty.util.AttributeKey;
import org.reactivestreams.Publisher;
import reactor.core.Exceptions;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.netty.Connection;
import reactor.netty.NettyOutbound;
import reactor.netty.NettyPipeline;
import reactor.netty.http.client.HttpClientRequest;
import reactor.netty.http.client.HttpClientResponse;
import reactor.util.function.Tuple2;
import reactor.util.function.Tuples;

import javax.net.ssl.SSLException;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.channels.FileChannel;
import java.nio.file.StandardOpenOption;
import java.security.cert.Certificate;
import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiFunction;

/**
 * <p>
 * The NettyAsyncHttpClient class is an implementation of the {@link HttpClient} interface using the
 * Reactor Netty library. This class is designed to handle HTTP requests and responses asynchronously, leveraging
 * the non-blocking and backpressure-ready nature of Reactor Netty.
 * </p>
 *
 * <p>
 * This class is typically instantiated using the {@link NettyAsyncHttpClientBuilder} class, which provides a
 * fluent API for configuring various aspects of the HTTP client, such as the port, whether to enable wiretapping, and
 * proxy configuration.
 * </p>
 *
 * <p>
 * <strong>Sample: Construct NettyAsyncHttpClient with Default Configuration</strong>
 * </p>
 *
 * <p>
 * The following code sample demonstrates the creation of a Netty HttpClient that uses port 80 and has no proxy.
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
 * For more ways to instantiate NettyAsyncHttpClient, refer to {@link NettyAsyncHttpClientBuilder}.
 * </p>
 *
 * @see com.azure.core.http.netty
 * @see NettyAsyncHttpClientBuilder
 * @see HttpClient
 */
class NettyAsyncHttpClient implements HttpClient {
    private static final ClientLogger LOGGER = new ClientLogger(NettyAsyncHttpClient.class);
    private static final byte[] EMPTY_BYTES = new byte[0];

    // Context key under which a caller may place an AtomicBoolean that this client sets to true when an interim
    // "100 Continue" response is observed for the request. This is an opt-in contract usable by any caller that wants
    // to learn whether the service engaged in the "Expect: 100-continue" handshake: the caller places a holder under
    // this key before sending and reads it afterward. Callers must use this same key string.
    private static final String EXPECT_CONTINUE_RECEIVED_KEY = "azure-http-client-expect-continue-received";

    // The key ID of the client certificate a connection was set up to present, set when a client bound to a
    // certificate creates the connection. Connection pools can be shared, so this tells which certificate a pooled
    // connection presents before a bound request is sent over it.
    static final AttributeKey<String> CLIENT_CERTIFICATE_KEY_ID
        = AttributeKey.valueOf("azure-client-certificate-key-id");

    final boolean disableBufferCopy;
    final boolean addProxyHandler;
    final reactor.netty.http.client.HttpClient nettyClient;
    final ClientCertificateBoundClients boundClients;

    /**
     * Creates NettyAsyncHttpClient with provided http client.
     *
     * @param nettyClient the reactor-netty http client
     * @param disableBufferCopy Determines whether deep cloning of response buffers should be disabled.
     * @param addProxyHandler Whether the custom proxy handler was added to the Netty pipeline.
     * @param boundClients The clients for requests bound to a TLS client certificate.
     */
    NettyAsyncHttpClient(reactor.netty.http.client.HttpClient nettyClient, boolean disableBufferCopy,
        boolean addProxyHandler, ClientCertificateBoundClients boundClients) {
        this.nettyClient = nettyClient;
        this.disableBufferCopy = disableBufferCopy;
        this.addProxyHandler = addProxyHandler;
        this.boundClients = boundClients;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Mono<HttpResponse> send(HttpRequest request) {
        return send(request, Context.NONE);
    }

    @Override
    public boolean supportsClientCertificateBinding() {
        return true;
    }

    @Override
    public Mono<HttpResponse> send(HttpRequest request, Context context) {
        Objects.requireNonNull(request.getHttpMethod(), "'request.getHttpMethod()' cannot be null.");
        Objects.requireNonNull(request.getUrl(), "'request.getUrl()' cannot be null.");
        Objects.requireNonNull(request.getUrl().getProtocol(), "'request.getUrl().getProtocol()' cannot be null.");

        boolean eagerlyReadResponse = (boolean) context.getData(HttpUtils.AZURE_EAGERLY_READ_RESPONSE).orElse(false);
        boolean ignoreResponseBody = (boolean) context.getData(HttpUtils.AZURE_IGNORE_RESPONSE_BODY).orElse(false);
        boolean headersEagerlyConverted
            = (boolean) context.getData(HttpUtils.AZURE_EAGERLY_CONVERT_HEADERS).orElse(false);
        Long responseTimeout = context.getData(HttpUtils.AZURE_RESPONSE_TIMEOUT)
            .filter(timeoutDuration -> timeoutDuration instanceof Duration)
            .map(timeoutDuration -> ((Duration) timeoutDuration).toMillis())
            .orElse(null);
        Contexts contexts = Contexts.with(context);
        ProgressReporter progressReporter = contexts.getHttpRequestProgressReporter();
        AtomicBoolean expectContinueReceived = context.getData(EXPECT_CONTINUE_RECEIVED_KEY)
            .filter(AtomicBoolean.class::isInstance)
            .map(AtomicBoolean.class::cast)
            .orElse(null);

        // A request whose access token is bound to a client certificate goes through the client for that certificate.
        ClientCertificateBinding binding = contexts.getClientCertificateBinding();
        reactor.netty.http.client.HttpClient client;
        try {
            client = binding == null ? nettyClient : boundClients.getClient(binding);
        } catch (RuntimeException e) {
            return Mono.error(LOGGER.logExceptionAsError(e));
        }

        return attemptAsync(client, binding, request, eagerlyReadResponse, ignoreResponseBody, headersEagerlyConverted,
            responseTimeout, progressReporter, expectContinueReceived, false);
    }

    private Mono<HttpResponse> attemptAsync(reactor.netty.http.client.HttpClient client,
        ClientCertificateBinding binding, HttpRequest request, boolean eagerlyReadResponse, boolean ignoreResponseBody,
        boolean headersEagerlyConverted, Long responseTimeout, ProgressReporter progressReporter,
        AtomicBoolean expectContinueReceived, boolean proxyRetry) {
        Flux<Tuple2<HttpResponse, HttpHeaders>> nettyRequest
            = client.request(toReactorNettyHttpMethod(request.getHttpMethod()))
                .uri(request.getUrl().toString())
                .send(bodySendDelegate(request, binding))
                .responseConnection(responseDelegate(request, disableBufferCopy, eagerlyReadResponse,
                    ignoreResponseBody, headersEagerlyConverted));

        // Attach the per-request context only when something needs it: a response-timeout override, a progress
        // reporter, or a holder to record whether an interim "100 Continue" response was observed.
        if (responseTimeout != null || progressReporter != null || expectContinueReceived != null) {
            nettyRequest = nettyRequest.contextWrite(ctx -> ctx.put(AzureNettyHttpClientContext.KEY,
                new AzureNettyHttpClientContext(responseTimeout, progressReporter, expectContinueReceived)));
        }

        return nettyRequest.single().flatMap(responseAndHeaders -> {
            HttpResponse response = responseAndHeaders.getT1();
            if (addProxyHandler && response.getStatusCode() == 407) {
                if (proxyRetry) {
                    // Exhausted retry attempt return an error.
                    return Mono.error(new HttpProxyHandler.HttpProxyConnectException(
                        "Failed to connect to proxy. Status: 407", responseAndHeaders.getT2()));
                } else {
                    // Retry the request.
                    return attemptAsync(client, binding, request, eagerlyReadResponse, ignoreResponseBody,
                        headersEagerlyConverted, responseTimeout, progressReporter, expectContinueReceived, true);
                }
            } else {
                return Mono.just(response);
            }
        })
            .onErrorResume(throwable -> shouldRetryProxyError(proxyRetry, throwable)
                ? attemptAsync(client, binding, request, eagerlyReadResponse, ignoreResponseBody,
                    headersEagerlyConverted, responseTimeout, progressReporter, expectContinueReceived, true)
                : Mono.error(throwable));
    }

    private static boolean shouldRetryProxyError(boolean proxyRetry, Throwable throwable) {
        // Only retry if this is the first attempt to connect to a proxy and the exception was caused by a failure to
        // connect to the proxy.
        // Sometimes connecting to the proxy may return an SSLException that wraps the ProxyConnectException, this
        // generally happens if the proxy is using SSL.
        return !proxyRetry
            && (throwable instanceof ProxyConnectException
                || (throwable instanceof SSLException && throwable.getCause() instanceof ProxyConnectException));
    }

    @Override
    public HttpResponse sendSync(HttpRequest request, Context context) {
        try {
            return send(request, context).block();
        } catch (Exception e) {
            Throwable unwrapped = Exceptions.unwrap(e);
            if (unwrapped instanceof RuntimeException) {
                throw LOGGER.logExceptionAsError((RuntimeException) unwrapped);
            } else if (unwrapped instanceof IOException) {
                throw LOGGER.logExceptionAsError(new UncheckedIOException((IOException) unwrapped));
            } else {
                throw LOGGER.logExceptionAsError(new RuntimeException(unwrapped));
            }
        }
    }

    /**
     * Delegate to send the request content.
     *
     * @param restRequest the Rest request contains the body to be sent
     * @param binding the client certificate the request's access token is bound to, or null
     * @return a delegate upon invocation sets the request body in reactor-netty outbound object
     */
    private static BiFunction<HttpClientRequest, NettyOutbound, Publisher<Void>>
        bodySendDelegate(final HttpRequest restRequest, final ClientCertificateBinding binding) {
        return (reactorNettyRequest, reactorNettyOutbound) -> {
            if (binding != null) {
                // Nothing has been written yet, so failing here sends nothing over a connection that can't present the
                // certificate, and the connection stays usable. Don't mark it as non-persistent: Reactor Netty only
                // fails the response with this error while the connection is persistent.
                AtomicReference<RuntimeException> mismatch = new AtomicReference<>();
                reactorNettyOutbound.withConnection(
                    connection -> mismatch.set(checkClientCertificate(connection, binding, restRequest)));
                if (mismatch.get() != null) {
                    return Mono.error(mismatch.get());
                }
            }

            for (HttpHeader hdr : restRequest.getHeaders()) {
                // Get the Netty headers from Reactor Netty and work with the Netty headers directly. This removes the
                // need to do contains checks to determine if headers added by Reactor Netty need to be overwritten.
                // Additionally, this gives direct access to the set(String, Iterable<String>) API which is more
                // performant as it only needs to validate the header name once instead of each time a value from the
                // list is added.
                // This reduces header name and header name equality checks greatly, once for getting rid of contains
                // and once for each additional value in the header.
                reactorNettyRequest.requestHeaders().set(hdr.getName(), hdr.getValuesList());
            }
            BinaryData body = restRequest.getBodyAsBinaryData();
            if (body != null) {
                BinaryDataContent bodyContent = BinaryDataHelper.getContent(body);
                if (bodyContent instanceof ByteArrayContent) {
                    // This is marginally more performant than reactorNettyOutbound.sendByteArray which
                    // adds extra operators to achieve same result.
                    // The bytes are in memory at this time anyway and Unpooled.wrappedBuffer is lightweight.
                    return reactorNettyOutbound.send(Mono.just(Unpooled.wrappedBuffer(bodyContent.toBytes())));
                } else if (bodyContent instanceof StringContent || bodyContent instanceof SerializableContent) {
                    // This defers encoding final bytes until emission happens.
                    return reactorNettyOutbound
                        .send(Mono.fromSupplier(() -> Unpooled.wrappedBuffer(bodyContent.toBytes())));
                } else if (bodyContent instanceof FileContent) {
                    return sendFile(restRequest, reactorNettyOutbound, (FileContent) bodyContent);
                } else if (bodyContent instanceof InputStreamContent) {
                    return sendInputStream(reactorNettyOutbound, (InputStreamContent) bodyContent);
                } else {
                    Flux<ByteBuf> nettyByteBufFlux = restRequest.getBody().map(Unpooled::wrappedBuffer);
                    return reactorNettyOutbound.send(nettyByteBufFlux);
                }
            } else {
                return reactorNettyOutbound;
            }
        };
    }

    /*
     * Checks that a request bound to a client certificate can go over the connection: a TLS connection set up to present
     * that certificate, which hasn't presented a different one. The connection doesn't need to have presented the
     * certificate yet, since some servers only ask for it after reading the request. Returns the error to fail the
     * request with, or null if the request can be sent.
     */
    private static RuntimeException checkClientCertificate(Connection connection, ClientCertificateBinding binding,
        HttpRequest request) {
        Channel channel = connection.channel();
        SslHandler sslHandler = getSslHandler(channel);
        String problem;
        if (sslHandler == null) {
            problem = "doesn't use TLS";
        } else if (!binding.getKeyId().equals(getClientCertificateKeyId(channel))) {
            problem = "was set up for another client certificate or none";
        } else {
            Certificate presented = getPresentedClientCertificate(sslHandler);
            if (presented == null || binding.getCertificate().equals(presented)) {
                return null;
            }

            problem = "presented a different client certificate";
        }

        return LOGGER.logExceptionAsError(
            new ClientCertificateBindingException("The connection to '" + request.getUrl().getHost() + "' " + problem
                + ", but the request's access token is bound to the client certificate with key ID '"
                + binding.getKeyId() + "', so the request wasn't sent."));
    }

    // With HTTP/2, the TLS handler and the connection's attributes are on the parent connection of the stream.
    private static SslHandler getSslHandler(Channel channel) {
        for (Channel current = channel; current != null; current = current.parent()) {
            SslHandler sslHandler = current.pipeline().get(SslHandler.class);
            if (sslHandler != null) {
                return sslHandler;
            }
        }

        return null;
    }

    private static String getClientCertificateKeyId(Channel channel) {
        for (Channel current = channel; current != null; current = current.parent()) {
            if (current.hasAttr(CLIENT_CERTIFICATE_KEY_ID)) {
                return current.attr(CLIENT_CERTIFICATE_KEY_ID).get();
            }
        }

        return null;
    }

    // Gets the client certificate the connection's TLS session presented, or null if the server hasn't asked for one
    // yet. A resumed session keeps the certificate presented when the session was created, since the client doesn't
    // present it again.
    private static Certificate getPresentedClientCertificate(SslHandler sslHandler) {
        Certificate[] certificates = sslHandler.engine().getSession().getLocalCertificates();
        return certificates == null || certificates.length == 0 ? null : certificates[0];
    }

    private static NettyOutbound sendFile(HttpRequest restRequest, NettyOutbound reactorNettyOutbound,
        FileContent fileContent) {
        // NettyOutbound uses such logic internally for ssl connections but with smaller buffer of 1KB.
        // We use simplified check here to handle https instead of original check that Netty uses
        // as other corner cases are not existent (i.e. different protocols using ssl).
        // But in case we missed them these will be still handled by Netty's logic - they'd just use 1KB chunk
        // and this check should be evolved when they're discovered.
        if (fileContent.getLength() == 0) {
            // Send an empty file using send byte array as there is less overhead.
            return reactorNettyOutbound.sendByteArray(Flux.just(EMPTY_BYTES));
        } else if (restRequest.getUrl().getProtocol().equals("https")) {
            return reactorNettyOutbound
                .sendUsing(() -> FileChannel.open(fileContent.getFile(), StandardOpenOption.READ), (c, fc) -> {
                    if (c.channel().pipeline().get(ChunkedWriteHandler.class) == null) {
                        c.addHandlerLast(NettyPipeline.ChunkedWriter, new ChunkedWriteHandler());
                    }

                    try {
                        return new ChunkedNioFile(fc, fileContent.getPosition(), fileContent.getLength(),
                            fileContent.getChunkSize());
                    } catch (IOException e) {
                        throw LOGGER.logExceptionAsError(new UncheckedIOException(e));
                    }
                }, (fc) -> {
                    try {
                        fc.close();
                    } catch (IOException e) {
                        throw LOGGER.logExceptionAsError(new UncheckedIOException(e));
                    }
                });
        } else {
            // Beware of NettyOutbound.sendFile(Path) it involves extra file length lookup.
            // This is going to use zero-copy transfer if there's no ssl
            return reactorNettyOutbound.sendFile(fileContent.getFile(), fileContent.getPosition(),
                fileContent.getLength());
        }
    }

    private static NettyOutbound sendInputStream(NettyOutbound reactorNettyOutbound, InputStreamContent bodyContent) {
        return reactorNettyOutbound.sendUsing(bodyContent::toStream, (c, stream) -> {
            if (c.channel().pipeline().get(ChunkedWriteHandler.class) == null) {
                c.addHandlerLast(NettyPipeline.ChunkedWriter, new ChunkedWriteHandler());
            }

            return new ChunkedStream(stream);
        }, (stream) -> {
            // NO-OP. We don't close streams passed to our APIs.
        });
    }

    /**
     * Delegate to receive response.
     *
     * @param restRequest the Rest request whose response this delegate handles
     * @param disableBufferCopy Flag indicating if the network response shouldn't be buffered.
     * @param eagerlyReadResponse Flag indicating if the network response should be eagerly read into memory.
     * @param ignoreResponseBody Flag indicating if the network response should be ignored.
     * @param headersEagerlyConverted Flag indicating if the Netty HttpHeaders should be eagerly converted to Azure Core
     * HttpHeaders.
     * @return a delegate upon invocation setup Rest response object
     */
    private static BiFunction<HttpClientResponse, Connection, Mono<Tuple2<HttpResponse, HttpHeaders>>> responseDelegate(
        HttpRequest restRequest, boolean disableBufferCopy, boolean eagerlyReadResponse, boolean ignoreResponseBody,
        boolean headersEagerlyConverted) {
        return (reactorNettyResponse, reactorNettyConnection) -> {
            // For now, eagerlyReadResponse and ignoreResponseBody works the same.
            // if (ignoreResponseBody) {
            // AtomicBoolean firstNext = new AtomicBoolean(true);
            // return Mono.using(() -> reactorNettyConnection, connection -> connection.inbound().receive()
            // .doOnNext(ignored -> {
            // if (!firstNext.compareAndSet(true, false)) {
            // LOGGER.log(LogLevel.WARNING, () -> "Received HTTP response body when one wasn't expected. "
            // + "Response body will be ignored as directed.");
            // }
            // })
            // .ignoreElements(), Utility::closeConnection)
            // .then(Mono.fromSupplier(() -> new NettyAsyncHttpBufferedResponse(reactorNettyResponse, restRequest,
            // EMPTY_BYTES, headersEagerlyConverted)));
            // }

            /*
             * If the response is being eagerly read into memory the flag for buffer copying can be ignored as the
             * response MUST be deeply copied to ensure it can safely be used downstream.
             */
            if (eagerlyReadResponse || ignoreResponseBody) {
                // Set up the body flux and dispose the connection once it has been received.
                return Mono.using(() -> reactorNettyConnection,
                    connection -> connection.inbound()
                        .receive()
                        .aggregate()
                        .asByteArray()
                        .switchIfEmpty(Mono.just(EMPTY_BYTES))
                        .map(bytes -> Tuples.of(new NettyAsyncHttpBufferedResponse(reactorNettyResponse, restRequest,
                            bytes, headersEagerlyConverted), reactorNettyResponse.responseHeaders())),
                    NettyUtility::closeConnection);
            } else {
                return Mono.just(Tuples.of(new NettyAsyncHttpResponse(reactorNettyResponse, reactorNettyConnection,
                    restRequest, disableBufferCopy, headersEagerlyConverted), reactorNettyResponse.responseHeaders()));
            }
        };
    }

    private static HttpMethod toReactorNettyHttpMethod(com.azure.core.http.HttpMethod azureHttpMethod) {
        switch (azureHttpMethod) {
            case GET:
                return HttpMethod.GET;

            case PUT:
                return HttpMethod.PUT;

            case HEAD:
                return HttpMethod.HEAD;

            case POST:
                return HttpMethod.POST;

            case DELETE:
                return HttpMethod.DELETE;

            case PATCH:
                return HttpMethod.PATCH;

            case TRACE:
                return HttpMethod.TRACE;

            case CONNECT:
                return HttpMethod.CONNECT;

            case OPTIONS:
                return HttpMethod.OPTIONS;

            default:
                // Should never happen
                throw LOGGER
                    .logExceptionAsError(new IllegalStateException("Unknown HttpMethod '" + azureHttpMethod + "'."));
        }
    }
}
