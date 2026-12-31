// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.identity.extensions.jdbc.mysql;

import com.azure.core.util.logging.ClientLogger;
import com.azure.identity.extensions.implementation.template.AzureAuthenticationTemplate;
import com.mysql.cj.callback.MysqlCallbackHandler;
import com.mysql.cj.conf.PropertyDefinitions.SslMode;
import com.mysql.cj.conf.PropertyKey;
import com.mysql.cj.conf.PropertySet;
import com.mysql.cj.exceptions.CJException;
import com.mysql.cj.protocol.AuthenticationPlugin;
import com.mysql.cj.protocol.Protocol;
import com.mysql.cj.protocol.a.NativeConstants;
import com.mysql.cj.protocol.a.NativePacketPayload;

import java.util.List;
import java.util.Properties;

/**
 * The authentication plugin that enables authentication with Microsoft Entra ID.
 *
 * <p>The Microsoft Entra access token is sent to the server as a cleartext password, so this plugin only releases the
 * token over a connection whose server identity is verified: the effective {@code sslMode} must be
 * {@code VERIFY_IDENTITY}, and if {@code socketFactory} is set, it must be
 * {@code com.mysql.cj.protocol.StandardSocketFactory}. Otherwise authentication fails without acquiring or sending a
 * token.</p>
 */
public class AzureMysqlAuthenticationPlugin implements AuthenticationPlugin<NativePacketPayload> {
    private static final ClientLogger LOGGER = new ClientLogger(AzureMysqlAuthenticationPlugin.class);
    private static final String PLUGIN_NAME = "mysql_clear_password";
    static final String STANDARD_SOCKET_FACTORY = "com.mysql.cj.protocol.StandardSocketFactory";

    private final AzureAuthenticationTemplate azureAuthenticationTemplate;

    /**
     * Stores the protocol.SharedTokenCacheCredential
     */
    private Protocol<NativePacketPayload> protocol;

    /**
     * Default constructor of AzureMysqlAuthenticationPlugin.
     */
    public AzureMysqlAuthenticationPlugin() {
        this(new AzureAuthenticationTemplate());
    }

    AzureMysqlAuthenticationPlugin(AzureAuthenticationTemplate azureAuthenticationTemplate) {
        this.azureAuthenticationTemplate = azureAuthenticationTemplate;
    }

    AzureMysqlAuthenticationPlugin(AzureAuthenticationTemplate azureAuthenticationTemplate,
        Protocol<NativePacketPayload> protocol) {
        this.azureAuthenticationTemplate = azureAuthenticationTemplate;
        this.protocol = protocol;
    }

    @Override
    public void destroy() {
    }

    @Override
    public String getProtocolPluginName() {
        return PLUGIN_NAME;
    }

    @Override
    public void init(Protocol<NativePacketPayload> protocol) {
        this.protocol = protocol;
        Properties properties = protocol.getPropertySet().exposeAsProperties();
        azureAuthenticationTemplate.init(properties);
    }

    @Override
    public void init(Protocol<NativePacketPayload> protocol, MysqlCallbackHandler callbackHandler) {
        this.init(protocol);
    }

    @Override
    public boolean isReusable() {
        return true;
    }

    @Override
    public boolean nextAuthenticationStep(NativePacketPayload fromServer, List<NativePacketPayload> toServer) {

        /*
         * See com.mysql.cj.protocol.a.authentication.MysqlClearPasswordPlugin
         */
        toServer.clear();
        NativePacketPayload response;

        if (fromServer == null) {
            response = new NativePacketPayload(new byte[0]);
        } else {
            String insecureConnectionReason = getInsecureConnectionReason(protocol.getPropertySet());
            if (insecureConnectionReason != null) {
                throw LOGGER.logExceptionAsError(new CJException("Refusing to send the Microsoft Entra access token: "
                    + insecureConnectionReason + " The access token is sent as a cleartext password and must only be "
                    + "sent over TLS with verified server identity. Set 'sslMode=VERIFY_IDENTITY' and make sure the "
                    + "server certificate is trusted, e.g. by the JVM's default trust store or "
                    + "'trustCertificateKeyStoreUrl'."));
            }
            if (protocol.getSocketConnection().isSSLEstablished()) {
                try {
                    String password = azureAuthenticationTemplate.getTokenAsPassword();
                    byte[] content = password
                        .getBytes(protocol.getServerSession().getCharsetSettings().getPasswordCharacterEncoding());
                    response = new NativePacketPayload(content);
                    response.setPosition(response.getPayloadLength());
                    response.writeInteger(NativeConstants.IntegerDataType.INT1, 0);
                    response.setPosition(0);
                } catch (Exception uee) {
                    LOGGER.error(uee.getMessage(), uee);
                    response = new NativePacketPayload(new byte[0]);
                }
            } else {
                response = new NativePacketPayload(new byte[0]);
            }
        }

        toServer.add(response);
        return true;
    }

    /**
     * Does this plugin require the connection itself to be confidential (i.e. tls/ssl)...Highly recommended to return "true" for plugins that return the
     * credentials in the clear.
     *
     * @return true if secure connection is required
     */
    @Override
    public boolean requiresConfidentiality() {
        return true;
    }

    @Override
    public void setAuthenticationParameters(String username, String password) {
    }

    /**
     * Uses the effective {@code sslMode} resolved by MySQL Connector/J, which already accounts for the legacy
     * {@code useSSL}, {@code requireSSL} and {@code verifyServerCertificate} properties.
     *
     * @return null if the connection verifies the server identity, otherwise the reason it does not.
     */
    static String getInsecureConnectionReason(PropertySet propertySet) {
        SslMode sslMode
            = propertySet == null ? null : propertySet.<SslMode>getEnumProperty(PropertyKey.sslMode).getValue();
        if (sslMode != SslMode.VERIFY_IDENTITY) {
            return "'sslMode' is '" + sslMode + "', which does not verify the server identity.";
        }
        // A custom socket factory performs its own TLS handshake and may accept any server certificate.
        String socketFactory = propertySet.getStringProperty(PropertyKey.socketFactory).getValue();
        if (socketFactory != null && !STANDARD_SOCKET_FACTORY.equals(socketFactory)) {
            return "'socketFactory' is '" + socketFactory + "', which is not the MySQL Connector/J socket factory "
                + "known to validate the server certificate. Remove it to use '" + STANDARD_SOCKET_FACTORY + "'.";
        }
        return null;
    }

}
