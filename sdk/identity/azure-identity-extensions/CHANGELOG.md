# Release History

## 1.4.0-beta.1 (Unreleased)

### Features Added

### Breaking Changes

- `AzurePostgresqlAuthenticationPlugin` now refuses to release the Microsoft Entra access token unless the connection verifies the server identity over TLS (`sslmode=verify-full`, or `ssl=true` without `sslmode`). If `sslfactory` or `sslhostnameverifier` is set, it must be one of the PostgreSQL JDBC driver implementations that validate the server certificate and host name; `org.postgresql.ssl.NonValidatingFactory` and custom factories or hostname verifiers are rejected. Previously the token was sent as a cleartext password even over plaintext or unverified TLS connections (for example `sslmode=require`), where it could be captured by a network attacker. Connections that don't meet this requirement now fail with a `PSQLException`. Set `sslmode=verify-full` and trust the server certificate, for example with `sslfactory=org.postgresql.ssl.DefaultJavaSSLFactory` or `sslrootcert`.
- `AzureMysqlAuthenticationPlugin` now refuses to release the Microsoft Entra access token unless the effective `sslMode` is `VERIFY_IDENTITY`. If `socketFactory` is set, it must be `com.mysql.cj.protocol.StandardSocketFactory`. Previously the token was sent as a cleartext password over any TLS connection, including ones that don't validate the server certificate (for example `sslMode=REQUIRED`), where it could be captured by a network attacker. Connections that don't meet this requirement now fail with a `CJException`. Set `sslMode=VERIFY_IDENTITY`; the server certificate is validated against the JVM's default trust store unless `trustCertificateKeyStoreUrl` is set.

### Bugs Fixed

- Updated the PostgreSQL README samples to use `sslmode=verify-full` instead of `sslmode=require`.
- Updated the MySQL README samples to use `sslMode=VERIFY_IDENTITY` instead of `sslMode=REQUIRED`.

### Other Changes

## 1.3.2 (2026-12-11)

### Other Changes

#### Dependency Updates

- Upgraded `azure-identity` from `1.19.0` to version `1.19.1`.

## 1.3.1 (2026-11-02)

### Other Changes

#### Dependency Updates

- Upgraded `azure-identity` from `1.18.7` to version `1.19.0`.

## 1.2.10 (2026-10-06)

### Other Changes

#### Dependency Updates

- Upgraded `azure-identity` from `1.18.4` to version `1.18.7`.

## 1.2.9 (2026-07-01)

### Other Changes

#### Dependency Updates

- Upgraded `azure-identity` from `1.18.3` to version `1.18.4`.


## 1.2.8 (2026-05-05)

### Other Changes

#### Dependency Updates

- Upgraded `azure-identity` from `1.18.2` to version `1.18.3`.

## 1.2.7 (2026-01-29)

### Other Changes

#### Dependency Updates

- Upgraded `azure-identity` from `1.18.1` to version `1.18.2`.

## 1.2.6 (2025-10-27)

### Other Changes

#### Dependency Updates

- Upgraded `azure-identity` from `1.18.0` to version `1.18.1`.

## 1.2.5 (2025-09-25)

### Other Changes

#### Dependency Updates

- Upgraded `azure-identity` from `1.16.3` to version `1.18.0`.

## 1.2.4 (2025-07-29)

### Other Changes

#### Dependency Updates

- Upgraded `azure-identity` from `1.16.2` to version `1.16.3`.

## 1.2.3 (2025-06-19)

### Other Changes

#### Dependency Updates

- Upgraded `azure-identity` from `1.15.4` to version `1.16.2`.

## 1.2.2 (2025-03-24)

### Other Changes

#### Dependency Updates

- Upgraded `azure-identity` from `1.15.3` to version `1.15.4`.

## 1.2.1 (2025-02-25)

### Other Changes

#### Dependency Updates

- Upgraded `azure-identity` from `1.15.0` to version `1.15.3`.

## 1.2.0 (2025-01-16)

### Features Added
- Support cache for token credential object. [#39393](https://github.com/Azure/azure-sdk-for-java/issues/39393).

### Bugs Fixed
- Fix the issue where the token acquisition timeout is not set via the property `azure.accessTokenTimeoutInSeconds`. [#43512](https://github.com/Azure/azure-sdk-for-java/issues/43512).

### Other Changes

#### Dependency Updates
- Upgraded `azure-identity` from `1.14.2` to version `1.15.0`.

## 1.1.22 (2024-12-04)

### Other Changes

#### Dependency Updates

- Upgraded `azure-identity` from `1.14.0` to version `1.14.2`.

## 1.1.21 (2024-10-28)

### Other Changes

#### Dependency Updates

- Upgraded `azure-identity` from `1.13.3` to version `1.14.0`.

## 1.1.20 (2024-09-28)

### Other Changes

#### Dependency Updates

- Upgraded `azure-identity` from `1.13.2` to version `1.13.3`.

## 1.1.19 (2024-08-25)

### Other Changes

#### Dependency Updates

- Upgraded `azure-identity` from `1.13.1` to version `1.13.2`.

## 1.1.18 (2024-07-27)

### Other Changes

#### Dependency Updates

- Upgraded `azure-identity` from `1.13.0` to version `1.13.1`.

## 1.1.17 (2024-06-25)

### Other Changes

#### Dependency Updates

- Upgraded `azure-identity` from `1.12.1` to version `1.13.0`.

## 1.1.16 (2024-05-28)

### Other Changes

#### Dependency Updates

- Upgraded `azure-identity` from `1.12.0` to version `1.12.1`.

## 1.1.15 (2024-04-23)

### Other Changes

#### Dependency Updates

- Upgraded `azure-identity` from `1.11.4` to version `1.12.0`.

## 1.1.14 (2024-03-20)

### Other Changes

#### Dependency Updates

- Upgraded `azure-identity` from `1.11.2` to version `1.11.4`.
- Upgraded `postgresql` from `42.3.8` to version `42.3.9`.

## 1.1.13 (2024-02-22)

### Other Changes

#### Dependency Updates

- Upgraded `azure-identity` from `1.11.1` to version `1.11.2`.

## 1.1.12 (2024-02-05)

### Other Changes

#### Dependency Updates

- Upgraded `azure-identity` from `1.11.0` to version `1.11.1`.

## 1.1.11 (2023-12-04)

### Other Changes

#### Dependency Updates

- Upgraded `azure-identity` from `1.11.0` to version `1.11.1`.

## 1.1.10 (2023-11-20)

### Other Changes

#### Dependency Updates

- Upgraded `azure-identity` from `1.10.4` to version `1.11.0`.

## 1.1.9 (2023-10-20)

### Other Changes

#### Dependency Updates

- Upgraded `azure-identity` from `1.10.1` to version `1.10.4`.

## 1.1.8 (2023-09-22)

### Other Changes

#### Dependency Updates

- Upgraded `azure-identity` from `1.10.0` to version `1.10.1`.

## 1.1.7 (2023-08-18)

### Other Changes

#### Dependency Updates

- Upgraded `azure-identity` from `1.9.2` to version `1.10.0`.

## 1.1.6 (2023-07-25)

### Other Changes

#### Dependency Updates

- Upgraded `azure-identity` from `1.9.1` to version `1.9.2`.

## 1.1.5 (2023-06-21)

### Other Changes

#### Dependency Updates

- Upgraded `mysql-connector-j` from `8.0.32` to version `8.0.33`.
- Upgraded `azure-identity` from `1.9.0` to version `1.9.1`.

## 1.1.4 (2023-05-23)

### Other Changes

#### Dependency Updates

- Upgraded `azure-identity` from `1.8.2` to version `1.9.0`.

## 1.1.3 (2023-04-24)

### Other Changes

#### Dependency Updates

- Upgraded `azure-identity` from `1.8.1` to version `1.8.2`.

## 1.1.2 (2023-03-18)

### Other Changes

#### Dependency Updates

- Upgraded `azure-identity` from `1.8.0` to version `1.8.1`.

## 1.1.1 (2023-02-13)

### Dependency Updates

- Upgrade Azure Identity to 1.8.0.

### Others

- Improve the performance of DefaultTokenCredentialProvider's `get()` method.

## 1.2.0-beta.1 (2023-02-06)

### Other Changes

#### Dependency Updates

- Upgraded `mysql-connector-j` from version `8.0.31` to `8.0.32`.

## 1.1.0 (2023-01-11)

This is the 1.1.0 GA version of Azure identity extensions library for Java.

### Dependency Updates

- Upgrade Azure Identity to 1.7.3.

## 1.0.0 (2022-12-05)

This is the 1.0.0 GA version of Azure identity extensions library for Java.

### Breaking Changes

- Move `azure-identity-providers-core`, `azure-identity-providers-jdbc-mysql`, `azure-identity-providers-jdbc-postgresql` into one module: `azure-identity-extensions` [#32282](https://github.com/Azure/azure-sdk-for-java/pull/32282), [#32370](https://github.com/Azure/azure-sdk-for-java/pull/32370).
  - Please note that the MySQL or PostgreSQL driver dependency needs to be explicitly added to your project now. 
- Rename `com.azure.identity.providers.mysql.AzureIdentityMysqlAuthenticationPlugin` to `com.azure.identity.extensions.jdbc.mysql.AzureMysqlAuthenticationPlugin` [#32401](https://github.com/Azure/azure-sdk-for-java/pull/32401).
- Rename `com.azure.identity.providers.postgresql.AzureIdentityPostgresqlAuthenticationPlugin` to `com.azure.identity.extensions.jdbc.postgresql.AzurePostgresqlAuthenticationPlugin` [#32401](https://github.com/Azure/azure-sdk-for-java/pull/32401).

### Bugs Fixed

- Fix passwordless feature doesn't work in AZURE_GERMANY, AZURE_CHINA, and AZURE_GOVERNMENT clouds [#31600](https://github.com/Azure/azure-sdk-for-java/pull/31600).

## 1.0.0-beta.1 (2022-09-23)

### Features Added
- Azure identity JDBC plugin library for Java. This package contains a template framework to get a token as password.
