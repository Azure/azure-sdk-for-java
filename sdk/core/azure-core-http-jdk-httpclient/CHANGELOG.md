# Release History

## 1.5.0-beta.1 (Unreleased)

### Features Added

### Breaking Changes

### Bugs Fixed

- Fixed `JdkHttpClient` logging a warning that the restricted `Content-Length` header would be ignored on every request
  with a body. When the value matches the request body length, or `Expect: 100-continue` enables the JDK's expect
  continue handling, the header is applied by the client, so this is now logged at verbose level.
  ([#51584](https://github.com/Azure/azure-sdk-for-java/issues/51584))

### Other Changes

## 1.4.0 (2026-12-02)

### Features Added

- Added `maximumHttpVersion` to enable HTTP/2 with HTTP/1.1 fallback. Clients created without a supplied JDK builder
  still default to HTTP/1.1.
- Added support for `HttpClientOptions.setMaximumHttpVersion` through the HTTP client provider.

### Bugs Fixed

- HTTP clients created with a supplied JDK builder now honor its explicit HTTP version instead of silently
  defaulting to HTTP/1.1.

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.61.0` to `1.62.0`.

## 1.3.0 (2026-10-27)

### Bugs Fixed

- Restricted proxy credentials to authentication challenges from the configured proxy host and port, preventing
  destination servers or other proxies from receiving them.
- Fixed synchronous response downloads losing bytes when the destination channel performs partial writes.
- Fixed timeout resolution to prefer explicit builder values, then builder-specific configuration, then global
  configuration, and finally SDK defaults.
- Fixed client construction failing when the connection timeout is disabled.
- Fixed per-call response timeout overrides incorrectly changing asynchronous response-body read timeouts.
- Fixed response timeouts expiring during otherwise valid request-body uploads.
- Fixed requests with `Expect: 100-continue` waiting indefinitely when a server sends neither an interim nor a final response. The configured response timeout now bounds the handshake wait independently of the upload.
- Added GraalVM native-image metadata (`reflect-config.json`, `native-image.properties`) so `JdkHttpClientProvider` is discoverable via `ServiceLoader` and its `GlobalJdkAsyncHttpClient` holder initializes at run time under a native image, mirroring the existing support in `azure-core-http-netty`. Previously, an application built with this module as its `HttpClientProvider` under GraalVM native-image could fail at run time with an `IllegalStateException` indicating that the default HttpClient provider could not be found on the classpath.

### Other Changes

- Documented the `jdk.httpclient.allowRestrictedHeaders` setting for explicit `Host` headers.

#### Dependency Updates

- Upgraded `azure-core` from `1.60.0` to `1.61.0`.

## 1.2.0 (2026-09-29)

### Features Added
- Requests carrying the `Expect: 100-continue` header now perform the handshake: the headers are sent and the request
  body is withheld until the service responds `100 Continue`. Previously the header was dropped and the body was sent
  immediately.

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

## 1.1.5 (2026-06-08)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.58.0` to `1.58.1`.
- Upgraded Reactor from `3.7.17` to `3.7.18`.

## 1.1.4 (2026-04-28)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.57.1` to `1.58.0`.

## 1.1.3 (2026-01-15)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.57.0` to `1.57.1`.
- Upgraded Reactor from `3.7.11` to `3.7.14`. ([#47611](https://github.com/Azure/azure-sdk-for-java/pull/47611))

## 1.1.2 (2025-10-06)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.56.1` to `1.57.0`.
- Upgraded Reactor from `3.7.9` to `3.7.11`. ([#46894](https://github.com/Azure/azure-sdk-for-java/pull/46894))

## 1.1.1 (2025-09-05)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.56.0` to `1.56.1`.

## 1.1.0 (2025-08-07)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.55.5` to `1.56.0`.
- Upgraded Reactor from `3.4.41` to `3.7.8`. ([#46207](https://github.com/Azure/azure-sdk-for-java/pull/46207))

## 1.0.5 (2025-06-26)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.55.4` to `1.55.5`.

## 1.0.4 (2025-06-05)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.55.3` to `1.55.4`.

## 1.0.3 (2025-03-10)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.55.2` to `1.55.3`.

## 1.0.2 (2025-02-20)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.55.1` to `1.55.2`.

## 1.0.1 (2025-02-12)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.55.0` to `1.55.1`.

## 1.0.0 (2025-02-06)

Initial GA of `azure-core-http-jdk-httpclient`.

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.54.1` to `1.55.0`.

## 1.0.0-beta.19 (2024-11-14)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.54.0` to `1.54.1`.

## 1.0.0-beta.18 (2024-11-01)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.53.0` to `1.54.0`.

## 1.0.0-beta.17 (2024-10-01)

### Breaking Changes

- Change the default `ExecutorService` used by `JdkHttpClientBuilder` from using what the JDK `HttpClient` instatiates
  to using `SharedExecutorService` if `JdkHttpClientBuilder.executor` isn't set.

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.52.0` to `1.53.0`.

## 1.0.0-beta.16 (2024-09-12)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.51.0` to `1.52.0`.

## 1.0.0-beta.15 (2024-07-31)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.49.1` to `1.51.0`.

## 1.0.0-beta.14 (2024-06-06)

### Features Added

- Added support for per-request response timeout. ([#40017](https://github.com/Azure/azure-sdk-for-java/pull/40017))

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.49.0` to `1.49.1`.

## 1.0.0-beta.13 (2024-05-01)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.48.0` to `1.49.0`.

## 1.0.0-beta.12 (2024-04-05)

### Features Added

- Added support for write, response, and read timeout in `JdkHttpClientBuilder`.

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.47.0` to `1.48.0`.

## 1.0.0-beta.11 (2024-03-01)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.46.0` to `1.47.0`.

## 1.0.0-beta.10 (2024-02-02)

### Other Changes

- Optimized performance of handling HTTP headers. ([#38285](https://github.com/Azure/azure-sdk-for-java/pull/38285))

#### Dependency Updates

- Upgraded `azure-core` from `1.45.1` to `1.46.0`.

## 1.0.0-beta.9 (2023-11-03)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.44.1` to `1.45.0`.

## 1.0.0-beta.8 (2023-10-17)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.44.0` to `1.44.1`.

## 1.0.0-beta.7 (2023-10-06)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.43.0` to `1.44.0`.

## 1.0.0-beta.6 (2023-09-07)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.42.0` to `1.43.0`.

## 1.0.0-beta.5 (2023-08-04)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.41.0` to `1.42.0`.

## 1.0.0-beta.4 (2023-07-06)

### Bugs Fixed

- Removed needlessly wrapping with an `UncheckedIOException` on `IOExpection` in the method of 
  `writeBodyTo(WritableByteChannel channel)` of class `JdkHttpResponseSync`.

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.40.0` to `1.41.0`.

## 1.0.0-beta.3 (2023-06-02)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.39.0` to `1.40.0`.

## 1.0.0-beta.2 (2023-05-04)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.38.0` to `1.39.0`.

## 1.0.0-beta.1 (2023-04-21)
This package's
[documentation](https://github.com/Azure/azure-sdk-for-java/blob/main/sdk/core/azure-core-http-jdk-httpclient/README.md)

Initial release. Please see the README and wiki for information on the new design.
