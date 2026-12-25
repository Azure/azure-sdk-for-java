// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.identity.extensions.jdbc.postgresql;

import com.azure.identity.extensions.implementation.template.AzureAuthenticationTemplate;
import org.postgresql.plugin.AuthenticationPlugin;
import org.postgresql.plugin.AuthenticationRequestType;
import org.postgresql.util.PSQLException;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;

import static org.postgresql.util.PSQLState.INVALID_AUTHORIZATION_SPECIFICATION;
import static org.postgresql.util.PSQLState.INVALID_PASSWORD;

/**
 * The authentication plugin that enables authentication with Microsoft Entra ID.
 *
 * <p>The Microsoft Entra access token is sent to the server as a cleartext password, so this plugin only releases the
 * token over a connection whose server identity is verified: the connection must use {@code sslmode=verify-full}
 * (or {@code ssl=true} without an explicit {@code sslmode}). If {@code sslfactory} is set, it must be one of the
 * PostgreSQL JDBC driver's certificate-validating factories ({@code org.postgresql.ssl.LibPQFactory},
 * {@code org.postgresql.ssl.jdbc4.LibPQFactory}, {@code org.postgresql.ssl.DefaultJavaSSLFactory} or
 * {@code org.postgresql.ssl.SingleCertValidatingFactory}), and if {@code sslhostnameverifier} is set, it must be
 * {@code org.postgresql.ssl.PGjdbcHostnameVerifier} or {@code org.postgresql.ssl.jdbc4.LibPQFactory}. Otherwise
 * {@link #getPassword(AuthenticationRequestType)} fails without acquiring or sending a token.</p>
 */
public class AzurePostgresqlAuthenticationPlugin implements AuthenticationPlugin {

    static final String SSL_MODE_PROPERTY = "sslmode";
    static final String SSL_PROPERTY = "ssl";
    static final String SSL_FACTORY_PROPERTY = "sslfactory";
    static final String SSL_HOSTNAME_VERIFIER_PROPERTY = "sslhostnameverifier";
    static final String SSL_MODE_VERIFY_FULL = "verify-full";

    // Custom factories and hostname verifiers can't be inspected here and may accept any server, so only the
    // PostgreSQL JDBC driver implementations that validate the server certificate and host name are allowed.
    static final Set<String> VALIDATING_SSL_FACTORIES = Collections.unmodifiableSet(
        new LinkedHashSet<>(Arrays.asList("org.postgresql.ssl.LibPQFactory", "org.postgresql.ssl.jdbc4.LibPQFactory",
            "org.postgresql.ssl.DefaultJavaSSLFactory", "org.postgresql.ssl.SingleCertValidatingFactory")));
    static final Set<String> VERIFYING_HOSTNAME_VERIFIERS = Collections.unmodifiableSet(new LinkedHashSet<>(
        Arrays.asList("org.postgresql.ssl.PGjdbcHostnameVerifier", "org.postgresql.ssl.jdbc4.LibPQFactory")));

    private final AzureAuthenticationTemplate azureAuthenticationTemplate;
    private final String insecureConnectionReason;

    /**
     * Constructor with properties.
     *
     * @param properties the properties.
     */
    public AzurePostgresqlAuthenticationPlugin(Properties properties) {
        this(new AzureAuthenticationTemplate(), properties);
    }

    AzurePostgresqlAuthenticationPlugin(AzureAuthenticationTemplate azureAuthenticationTemplate,
        Properties properties) {
        this.azureAuthenticationTemplate = azureAuthenticationTemplate;
        this.azureAuthenticationTemplate.init(properties);
        this.insecureConnectionReason = getInsecureConnectionReason(properties);
    }

    /**
     * Callback method to provide the password to use for authentication.
     *
     * @param type The authentication method that the server is requesting.
     *
     *             <p>AzurePostgresqlAuthenticationPlugin is used as an extension to
     *             perform authentication with Microsoft Entra ID, the value here is CLEARTEXT_PASSWORD.</p>
     *
     *             When PostgreSQL client trying to connect with PostgreSQL server:
     *             1. Client will send startup packet to server, the server will return the AuthenticationRequestType it accepts,
     *                If the username is used to perform Microsoft Entra authentication, the server will return CLEARTEXT_PASSWORD.
     *             2. Client will do authentication (until AuthenticationOk).
     *
     * @return The password to use.
     * @throws PSQLException If the connection is not configured to verify the server identity over TLS
     *                       (see the class documentation), or if the access token cannot be acquired.
     */
    @Override
    public char[] getPassword(AuthenticationRequestType type) throws PSQLException {
        if (insecureConnectionReason != null) {
            throw new PSQLException("Refusing to send the Microsoft Entra access token: " + insecureConnectionReason
                + " The access token is sent as a cleartext password and must only be sent over TLS with verified "
                + "server identity. Set 'sslmode=verify-full' and make sure the server certificate is trusted, e.g. by "
                + "setting 'sslrootcert' or 'sslfactory=org.postgresql.ssl.DefaultJavaSSLFactory'.",
                INVALID_AUTHORIZATION_SPECIFICATION);
        }
        String password = azureAuthenticationTemplate.getTokenAsPassword();
        if (password != null) {
            return password.toCharArray();
        } else {
            throw new PSQLException("Unable to acquire access token", INVALID_PASSWORD);
        }
    }

    /**
     * Mirrors how pgjdbc resolves the effective SSL mode: an explicit {@code sslmode} wins, otherwise
     * {@code ssl=true} (or an empty {@code ssl}) means {@code verify-full}, and anything else means {@code prefer}.
     *
     * @return null if the connection verifies the server identity, otherwise the reason it does not.
     */
    static String getInsecureConnectionReason(Properties properties) {
        String sslMode = properties == null ? null : properties.getProperty(SSL_MODE_PROPERTY);
        if (sslMode == null) {
            String ssl = properties == null ? null : properties.getProperty(SSL_PROPERTY);
            boolean sslEnabled = ssl != null && (ssl.isEmpty() || Boolean.parseBoolean(ssl));
            if (!sslEnabled) {
                return "'sslmode' is not set, so the PostgreSQL JDBC driver defaults to 'prefer', which does not "
                    + "verify the server identity and may fall back to an unencrypted connection.";
            }
        } else if (!SSL_MODE_VERIFY_FULL.equals(sslMode.toLowerCase(Locale.ROOT))) {
            return "'sslmode' is '" + sslMode + "', which does not verify the server identity.";
        }
        String sslFactory = properties.getProperty(SSL_FACTORY_PROPERTY);
        if (sslFactory != null && !VALIDATING_SSL_FACTORIES.contains(sslFactory)) {
            return "'sslfactory' is '" + sslFactory + "', which is not a PostgreSQL JDBC driver SSL factory known to "
                + "validate the server certificate. Supported values are " + VALIDATING_SSL_FACTORIES + ".";
        }
        String sslHostnameVerifier = properties.getProperty(SSL_HOSTNAME_VERIFIER_PROPERTY);
        if (sslHostnameVerifier != null && !VERIFYING_HOSTNAME_VERIFIERS.contains(sslHostnameVerifier)) {
            return "'sslhostnameverifier' is '" + sslHostnameVerifier + "', which is not a PostgreSQL JDBC driver "
                + "hostname verifier known to verify the server host name. Remove it to use the driver's default "
                + "hostname verification.";
        }
        return null;
    }

    AzureAuthenticationTemplate getAzureAuthenticationTemplate() {
        return azureAuthenticationTemplate;
    }
}
