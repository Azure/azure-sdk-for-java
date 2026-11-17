# Release History

## 1.5.0-beta.1 (Unreleased)

### Features Added

- Added support for requests whose access token is bound to a TLS client certificate, for mutual TLS (mTLS)
  proof-of-possession. Each certificate gets its own Vert.x HTTP client, using the JDK's SSL engine and TLS 1.2 with the
  client's trust settings, and a bound request is only sent over a connection that presented its certificate.

### Breaking Changes

### Bugs Fixed

### Other Changes

## 1.4.0 (2026-12-02)

### Features Added

- Added `maximumHttpVersion` to select HTTP/1.1 or HTTP/2 with HTTP/1.1 fallback without changing defaults or mutating
  caller-supplied Vert.x options.
- Added support for `HttpClientOptions.setMaximumHttpVersion` through the HTTP client provider.
- Added support for azure-core's `AZURE_NON_PROXY_PARSER_VERSION` setting. With version `2`, non-proxy hosts are
  matched the same way as in the other HTTP clients, and the proxy is set on each request to a host that doesn't match
  them. Version `1`, the default, still converts them to Vert.x's non-proxy host list, which can bypass the proxy for
  the wrong hosts. For example, `10.*` bypasses the proxy for `100.64.0.1`, and entries without a wildcard are compared
  case-sensitively.

### Bugs Fixed

- Fixed the `Expect: 100-continue` fallback wait starting before the request headers were written. Time the headers
  spent reaching the wire, such as on the first request in a JVM, shortened the wait for `100 Continue` and could
  cause the body to be sent before the service had a chance to answer.

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.61.0` to `1.62.0`.
- Upgraded `vertx-codegen` and `vertx-core` from `4.5.35` to `4.5.36`.

## 1.3.0 (2026-10-27)

### Features Added

- Added support for Vert.x 5.1.1 and 5.2 while retaining compatibility with Vert.x 4.5 and 5.0.

### Bugs Fixed

- Fixed HTTP/2 requests with an explicit `Host` header sending a conflicting URL-derived `:authority`. The override
  now passes the `Host` value unchanged as `:authority` while the connection still uses the request URL.
- Fixed streaming responses reading and buffering data without downstream demand. Cancelling response consumption
  now resets the HTTP exchange without closing unrelated HTTP/2 streams.
- Fixed timeout resolution to prefer explicit builder values, then builder-specific configuration, then global
  configuration, and finally SDK defaults.
- Fixed a bug where requests with a streaming body, such as `Flux<ByteBuffer>` or `InputStream`, would never be sent
  when running with Vert.x 5.x.
- Fixed response timeouts and request cancellation leaving HTTP exchanges active and occupying pooled connections,
  including reset failures caused by incompatible method return types in Vert.x 5.x.
- Fixed the SDK write timeout continuing to run after writing completed, incorrectly terminating slow responses.
- Fixed excessive retention of canceled write-timeout tasks during streamed uploads with many small buffers.
- Fixed `IllegalStateException: Result is already complete` being thrown when ending a streamed request body failed
  after the request had already failed or completed, for example because the connection was closed.

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.60.0` to `1.61.0`.
- Upgraded `vertx-codegen` and `vertx-core` from `4.5.32` to `4.5.35`.

## 1.2.0 (2026-09-29)

### Features Added
- Requests carrying the `Expect: 100-continue` header now perform the handshake: the headers are sent with
  `sendHead()` and the request body is written from `continueHandler()`, rather than sending headers and body
  together.
  If the service does not answer the expectation the body is sent after a one second fallback, so the request does
  not stall.

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.59.1` to `1.60.0`.

## 1.1.7 (2026-08-27)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.59.0` to `1.59.1`.

## 1.1.6 (2026-08-12)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.58.1` to `1.59.0`.
- Upgraded Reactor from `3.7.18` to `3.7.19`.
- Upgraded `vertx-codegen` from `4.5.27` to `4.5.32`.
- Upgraded `vertx-core` from `4.5.27` to `4.5.32`.

## 1.1.5 (2026-06-08)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.58.0` to `1.58.1`.
- Upgraded Reactor from `3.7.17` to `3.7.18`.
- Upgraded `vertx-codegen` from `4.5.26` to `4.5.27`.
- Upgraded `vertx-core` from `4.5.26` to `4.5.27`.

## 1.1.4 (2026-04-28)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.57.1` to `1.58.0`.
- Upgraded Reactor from `3.7.14` to `3.7.17`.
- Upgraded `vertx-codegen` from `4.5.23` to `4.5.26`.
- Upgraded `vertx-core` from `4.5.23` to `4.5.26`.

## 1.1.3 (2026-01-15)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.57.0` to `1.57.1`.
- Upgraded Reactor from `3.7.11` to `3.7.14`. ([#47611](https://github.com/Azure/azure-sdk-for-java/pull/47611))
- Upgraded `vertx-codegen` from `4.5.17` to `4.5.23`.
- Upgraded `vertx-core` from `4.5.17` to `4.5.23`.

## 1.1.2 (2025-10-06)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.56.1` to `1.57.0`.
- Upgraded Reactor from `3.7.9` to `3.7.11`. ([#46894](https://github.com/Azure/azure-sdk-for-java/pull/46894))

## 1.1.1 (2025-09-05)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.56.0` to `1.56.1`.
- Upgraded Vert.x from `4.5.15` to `4.5.17`. ([#46430](https://github.com/Azure/azure-sdk-for-java/pull/46430))

## 1.1.0 (2025-08-07)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.55.5` to `1.56.0`.
- Upgraded Reactor from `3.4.41` to `3.7.8`. ([#46207](https://github.com/Azure/azure-sdk-for-java/pull/46207))

## 1.0.5 (2025-06-26)

### Bugs Fixed

- Fixed a bug where Vert.x 5.x would throw an error when attempting to create a `VertxHttpClient`. ([#45709](https://github.com/Azure/azure-sdk-for-java/pull/45709))

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.55.4` to `1.55.5`.

## 1.0.4 (2025-06-05)

### Bugs 

- Fixed a bug where `TooLongHttpHeaderException` would be thrown if an Azure service returned HTTP headers that exceeded
  the default 8 KB limit. The new limit is now 256 KB when the default of 8 KB is seen. ([#45291](https://github.com/Azure/azure-sdk-for-java/pull/45291))

### Other Changes

- Few small changes to implementation to improve support for Vert.x 5.x.

#### Dependency Updates

- Upgraded `azure-core` from `1.55.3` to `1.55.4`.
- Upgraded Vertx from `4.5.13` to `4.5.15`.

## 1.0.3 (2025-03-10)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.55.2` to `1.55.3`.
- Upgraded `vertx-codegen` from `4.5.10` to `4.5.13`.

## 1.0.2 (2025-02-20)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.55.1` to `1.55.2`.

## 1.0.1 (2025-02-12)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.55.0` to `1.55.1`.

## 1.0.0 (2025-02-06)

Initial GA of `azure-core-http-vertx`.

### Bugs Fixed

- Fixed a bug where a request would fail with `IllegalStateException("Result is already complete")` when multiple
  exceptions happened during the request. When multiple exceptions happen, the first exception is now thrown and 
  subsequent exceptions are added to the suppressed exceptions of the first exception. ([#43402](https://github.com/Azure/azure-sdk-for-java/pull/43402))

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.54.1` to `1.55.0`.

## 1.0.0-beta.24 (2024-11-14)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.54.0` to `1.54.1`.

## 1.0.0-beta.23 (2024-11-01)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.53.0` to `1.54.0`.

## 1.0.0-beta.22 (2024-10-01)

### Breaking Changes

- Renamed `VertxAsyncHttpClient` to `VertxHttpClient`, `VertxAsyncHttpClientBuilder` to `VertxHttpClientBuilder`, and
  `VertxAsyncHttpClientProvider` to `VertxHttpClientProvider`.

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.52.0` to `1.53.0`.
- Upgraded Vert.x from `4.5.8` to `4.5.10`.

## 1.0.0-beta.21 (2024-09-12)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.51.0` to `1.52.0`.

## 1.0.0-beta.20 (2024-07-31)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.49.1` to `1.51.0`.

## 1.0.0-beta.19 (2024-06-06)

### Features Added

- Added support for response timeout and per-request response timeout. ([#40017](https://github.com/Azure/azure-sdk-for-java/pull/40017))

### Breaking Changes

- Removed `VertxAsyncHttpClientBuilder.idleTimeout`, renamed `readIdleTimeout` to `readTimeout` and `writeIdleTimeout`
  to `writeTimeout` in `VertxAsyncHttpClientBuilder`. ([#40017](https://github.com/Azure/azure-sdk-for-java/pull/40017))

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.49.0` to `1.49.1`.
- Upgraded Vertx from `4.5.7` to `4.5.8`.

## 1.0.0-beta.18 (2024-05-01)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.48.0` to `1.49.0`.

## 1.0.0-beta.17 (2024-04-05)

### Bugs Fixed

- Fixed a bug where memory from a shared pool wasn't copied on use, leading to potential memory corruption issues if
  it wasn't consumed before the pool reclaimed it.
- Standardized errors returned by `VertxAsyncHttpClient` to use `IOException` when issues happened in the underlying
  `Vertx` client, instead of the `RuntimeException` used by `Vertx` itself.

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.47.0` to `1.48.0`.
- Upgraded Vertx from `4.5.4` to `4.5.7`.

## 1.0.0-beta.16 (2024-03-01)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.46.0` to `1.47.0`.
- Upgraded Vertx from `4.5.0` to `4.5.4`.

## 1.0.0-beta.15 (2024-02-02)

### Bugs Fixed

- Removed usage of `Scheduler`, resolving issues with GraalVM. ([#3704](https://github.com/Azure/azure-sdk-for-java/pull/37041)) 

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.45.1` to `1.46.0`.

## 1.0.0-beta.14 (2023-11-03)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.44.1` to `1.45.0`.

## 1.0.0-beta.13 (2023-10-17)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.44.0` to `1.44.1`.

## 1.0.0-beta.12 (2023-10-06)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.43.0` to `1.44.0`.

## 1.0.0-beta.11 (2023-09-07)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.42.0` to `1.43.0`.

## 1.0.0-beta.10 (2023-08-04)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.41.0` to `1.42.0`.

## 1.0.0-beta.9 (2023-07-06)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.40.0` to `1.41.0`.

## 1.0.0-beta.8 (2023-06-02)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.39.0` to `1.40.0`.

## 1.0.0-beta.7 (2023-05-04)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.38.0` to `1.39.0`.

## 1.0.0-beta.6 (2023-04-07)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.37.0` to `1.38.0`.

## 1.0.0-beta.5 (2023-03-02)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.36.0` to `1.37.0`.

## 1.0.0-beta.4 (2023-02-01)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.35.0` to `1.36.0`.

## 1.0.0-beta.3 (2023-01-05)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.34.0` to `1.35.0`.
- Upgraded Vertx from `4.3.3` to `4.3.7`.

## 1.0.0-beta.2 (2022-11-04)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.33.0` to `1.34.0`.

## 1.0.0-beta.1 (2022-10-07)

### Features Added

- Initial release. Please see the README and wiki for information on the new design.
