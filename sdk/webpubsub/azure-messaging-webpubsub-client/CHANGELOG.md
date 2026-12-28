# Release History

## 1.4.0-beta.1 (Unreleased)

### Features Added

### Breaking Changes

### Bugs Fixed

- Improved handling of malformed or unexpected messages received from the service.

- `sendToGroup` and `sendEvent` now validate content sent with `WebPubSubDataFormat.JSON` and throw `IllegalArgumentException` if it is not a single valid JSON value. Valid content is written into the message as compact JSON. Previously the content was written as-is and invalid content produced a malformed message.

### Other Changes

- Upgraded `netty-codec-http` from `4.2.19.Final` to `4.2.21.Final`.

## 1.3.1 (2026-12-11)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.61.0` to version `1.62.0`.
- Upgraded `netty-codec-http` from `4.2.19.Final` to version `4.2.21.Final`.

## 1.3.0 (2026-11-04)

### Bugs Fixed

- Fixed secure WebSocket connections accepting untrusted certificates or certificates for a different hostname. Connections now validate certificates against the JDK's default trust store and verify the hostname.
- Fixed a race condition where send operations could miss fast acknowledgment responses.
- Fixed JSON payloads sent to groups or server events being encoded as strings instead of JSON values.
- Fixed WebSocket Pong frames to echo the payload of the corresponding Ping frame.
- Fixed incomplete fragmented messages being decoded when a WebSocket connection closes or its handler is removed.
- Fixed WebSocket connection attempts hanging when the peer does not complete the handshake, disconnects, or the handshake request cannot be sent. Opening handshakes now time out after 10 seconds.
- Fixed WebSocket event loop resources leaking after connection failures and remote disconnects.
- Fixed exceptions in open and close callbacks leaving operations incomplete or leaking received close frames.
- Fixed WebSocket close operations hanging when the peer does not respond or the close frame cannot be sent. Closing handshakes now force the transport closed after a 10-second timeout.
- Fixed interrupted WebSocket close operations losing the thread interrupt flag and skipping resource cleanup.
- Fixed unexpected WebSocket disconnects being reported as normal closures. Disconnects without a received close frame now report abnormal-closure status 1006.

### Other Changes

- Verbose WebSocket send logs now record the payload length in bytes instead of message contents.
- Updated WebSocket event loops and compression handling to use Netty 4.2 APIs.

## 1.2.1 (2026-11-02)

### Other Changes

#### Dependency Updates

- Upgraded `netty-codec-http` from `4.1.138.Final` to version `4.2.19.Final`.
- Upgraded `azure-core` from `1.60.0` to version `1.61.0`.

## 1.1.11 (2026-10-06)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.59.0` to version `1.60.0`.
- Upgraded `netty-codec-http` from `4.1.137.Final` to version `4.1.138.Final`.

## 1.1.10 (2026-08-18)

### Other Changes

#### Dependency Updates

- Upgraded `netty-codec-http` from `4.1.135.Final` to version `4.1.137.Final`.
- Upgraded `azure-core` from `1.58.1` to version `1.59.0`.

## 1.1.9 (2026-07-01)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.58.0` to version `1.58.1`.
- Upgraded `netty-codec-http` from `4.1.132.Final` to version `4.1.135.Final`.


## 1.1.8 (2026-05-05)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.57.1` to version `1.58.0`.
- Upgraded `netty-codec-http` from `4.1.130.Final` to version `4.1.132.Final`.

## 1.1.7 (2026-01-29)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.57.0` to version `1.57.1`.
- Upgraded `netty-codec-http` from `4.1.127.Final` to version `4.1.130.Final`.

## 1.1.6 (2025-10-27)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.56.1` to version `1.57.0`.
- Upgraded `netty-codec-http` from `4.1.126.Final` to version `4.1.127.Final`.

## 1.1.5 (2025-09-25)

### Other Changes

#### Dependency Updates

- Upgraded `netty-codec-http` from `4.1.124.Final` to version `4.1.126.Final`.
- Upgraded `azure-core` from `1.56.0` to version `1.56.1`.

## 1.1.4 (2025-08-21)

### Other Changes

#### Dependency Updates

- Upgraded `netty-codec-http` from `4.1.118.Final` to version `4.1.124.Final`.
- Upgraded `azure-core` from `1.55.5` to version `1.56.0`.

## 1.1.3 (2025-07-29)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.55.4` to version `1.55.5`.

## 1.1.2 (2025-06-19)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.55.3` to version `1.55.4`.

## 1.1.1 (2025-03-24)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.55.2` to version `1.55.3`.

## 1.1.0 (2025-02-24)

### Features Added

- Migrated serialization to `azure-json` which offers implementation agnostic serialization, providing support for
  more serialization frameworks than just Jackson.

### Breaking Changes

- Removed Jackson annotations from models and removed custom serializer for raw JSON fields.

### Bugs Fixed

- Fixes issue where text spanning more than a single WebSocketFrame are ignored. [#44130](https://github.com/Azure/azure-sdk-for-java/pull/44130)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.54.1` to version `1.55.2`.
- Upgraded `netty-codec-http` from `4.1.115.Final` to version `4.1.118.Final`.

## 1.0.9 (2024-12-04)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.53.0` to version `1.54.1`.
- Upgraded `netty-codec-http` from `4.1.112.Final` to version `4.1.115.Final`.

## 1.0.8 (2024-10-25)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.52.0` to version `1.53.0`.
- Upgraded `netty-codec-http` from `4.1.110.Final` to version `4.1.112.Final`.

## 1.0.7 (2024-09-27)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.51.0` to version `1.52.0`.

## 1.0.6 (2024-08-24)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.50.0` to version `1.51.0`.

## 1.0.5 (2024-07-26)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.49.1` to version `1.50.0`.

## 1.0.4 (2024-06-27)

### Other Changes

#### Dependency Updates

- Upgraded `netty-codec-http` from `4.1.108.Final` to version `4.1.110.Final`.
- Upgraded `azure-core` from `1.49.0` to version `1.49.1`.

## 1.0.3 (2024-05-28)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.48.0` to version `1.49.0`.

## 1.0.2 (2024-04-23)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.47.0` to version `1.48.0`.
- Upgraded `netty-codec-http` from `4.1.101.Final` to version `4.1.108.Final`.

## 1.0.1 (2024-03-20)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.45.1` to version `1.47.0`.

## 1.0.0 (2024-01-18)

### Features Added

- `WebPubSubClient` implements `Closeable` interface. User can use the "try-with-resources" statement on the client.

### Breaking Changes

- Renamed `WebPubSubDataType` to `WebPubSubDataFormat`.
- Removed `WebPubSubProtocol` class and its subclasses.
- Parameter type changed from `WebPubSubProtocol` to `WebPubSubProtocolType` on `WebPubSubClientBuilder` `protocol` method.
  Please call `.protocol(WebPubSubProtocolType.JSON_PROTOCOL)` or `.protocol(WebPubSubProtocolType.JSON_RELIABLE_PROTOCOL)`.
- Parameter type change from `Mono<String>` to `Supplier<String>` on constructor of `WebPubSubClientCredential`.
  Please call e.g. `new WebPubSubClientCredential(() -> serviceClient.getClientAccessToken(...).getUrl())`.
- Renamed `setNoEcho` method in `SendToGroupOptions` to `setEchoDisabled`.
- Renamed `isNoEcho` method in `SendToGroupOptions` to `isEchoDisabled`.

### Other Changes

- Upgraded `azure-core` from `1.38.0` to version `1.45.1`.
- Upgraded `netty-codec-http` from `4.1.89.Final` to version `4.1.101.Final`.

## 1.0.0-beta.1 (2023-04-17)

- Azure WebPubSub Client library for Java. One can use this library on your client side to manage the WebSocket client connections, join group, send message.
