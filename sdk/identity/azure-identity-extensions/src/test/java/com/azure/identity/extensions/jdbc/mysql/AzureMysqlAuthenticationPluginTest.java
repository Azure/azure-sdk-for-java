// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.identity.extensions.jdbc.mysql;

import com.azure.identity.extensions.implementation.template.AzureAuthenticationTemplate;
import com.mysql.cj.conf.DefaultPropertySet;
import com.mysql.cj.conf.PropertySet;
import com.mysql.cj.exceptions.CJException;
import com.mysql.cj.protocol.Protocol;
import com.mysql.cj.protocol.a.NativePacketPayload;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Answers;

import java.io.UnsupportedEncodingException;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AzureMysqlAuthenticationPluginTest {
    private static final String CLEAR_PASSWORD = "mysql_clear_password";

    Protocol<NativePacketPayload> protocol;
    Properties properties = new Properties();

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        protocol = mock(Protocol.class);
        PropertySet propertySet = mock(PropertySet.class);
        when(protocol.getPropertySet()).thenReturn(propertySet);
        when(propertySet.exposeAsProperties()).thenReturn(properties);
    }

    @Test
    void testTokenAsPasswordAsyncWithoutInit() {
        AzureAuthenticationTemplate template = new AzureAuthenticationTemplate();
        assertThrows(IllegalStateException.class, () -> template.getTokenAsPasswordAsync());
    }

    @Test
    void testPluginName() {
        AzureMysqlAuthenticationPlugin plugin = new AzureMysqlAuthenticationPlugin();
        String protocolPluginName = plugin.getProtocolPluginName();
        assertEquals(CLEAR_PASSWORD, protocolPluginName);
    }

    @Test
    void testRequiresConfidentiality() {
        AzureMysqlAuthenticationPlugin plugin = new AzureMysqlAuthenticationPlugin();
        assertTrue(plugin.requiresConfidentiality());
    }

    @Test
    void testIsReusable() {
        AzureMysqlAuthenticationPlugin plugin = new AzureMysqlAuthenticationPlugin();
        assertTrue(plugin.isReusable());
    }

    @Test
    @SuppressWarnings("unchecked")
    void testNextAuthenticationStep() throws UnsupportedEncodingException {
        AzureAuthenticationTemplate template = mock(AzureAuthenticationTemplate.class);
        when(template.getTokenAsPassword()).thenReturn("fake-password");

        Protocol<NativePacketPayload> protocol = mock(Protocol.class, Answers.RETURNS_DEEP_STUBS);
        when(protocol.getPropertySet()).thenReturn(createPropertySet("sslMode=VERIFY_IDENTITY"));
        when(protocol.getSocketConnection().isSSLEstablished()).thenReturn(true);
        when(protocol.getServerSession().getCharsetSettings().getPasswordCharacterEncoding()).thenReturn("utf-8");

        AzureMysqlAuthenticationPlugin plugin = new AzureMysqlAuthenticationPlugin(template, protocol);
        NativePacketPayload fromServer = new NativePacketPayload(new byte[0]);
        List<NativePacketPayload> toServer = new ArrayList<>();
        plugin.nextAuthenticationStep(fromServer, toServer);
        assertTrue(new String(toServer.get(0).getByteBuffer(), "utf-8").startsWith("fake-password"));
    }

    @ParameterizedTest
    @ValueSource(
        strings = {
            "sslMode=VERIFY_IDENTITY",
            "sslMode=verify_identity",
            "sslMode=VERIFY_IDENTITY;useSSL=false",
            "sslMode=VERIFY_IDENTITY;socketFactory=com.mysql.cj.protocol.StandardSocketFactory" })
    void shouldAllowVerifiedTls(String connectionProperties) {
        assertNull(AzureMysqlAuthenticationPlugin.getInsecureConnectionReason(createPropertySet(connectionProperties)));
    }

    @ParameterizedTest
    @ValueSource(
        strings = {
            "",
            "sslMode=DISABLED",
            "sslMode=PREFERRED",
            "sslMode=REQUIRED",
            "sslMode=VERIFY_CA",
            "useSSL=true",
            "useSSL=true;requireSSL=true",
            "useSSL=true;verifyServerCertificate=true",
            "sslMode=VERIFY_IDENTITY;socketFactory=com.example.TrustAllSocketFactory" })
    @SuppressWarnings("unchecked")
    void shouldNotReleaseTokenWithoutVerifiedTls(String connectionProperties) {
        AzureAuthenticationTemplate template = mock(AzureAuthenticationTemplate.class);
        when(template.getTokenAsPassword()).thenReturn("fake-password");

        Protocol<NativePacketPayload> protocol = mock(Protocol.class, Answers.RETURNS_DEEP_STUBS);
        when(protocol.getPropertySet()).thenReturn(createPropertySet(connectionProperties));
        when(protocol.getSocketConnection().isSSLEstablished()).thenReturn(true);

        AzureMysqlAuthenticationPlugin plugin = new AzureMysqlAuthenticationPlugin(template, protocol);
        List<NativePacketPayload> toServer = new ArrayList<>();
        CJException exception = assertThrows(CJException.class,
            () -> plugin.nextAuthenticationStep(new NativePacketPayload(new byte[0]), toServer));
        assertTrue(exception.getMessage().contains("VERIFY_IDENTITY"));
        assertFalse(exception.getMessage().contains("fake-password"));
        assertTrue(toServer.isEmpty());
        verify(template, never()).getTokenAsPassword();
    }

    private static PropertySet createPropertySet(String connectionProperties) {
        Properties properties = new Properties();
        for (String property : connectionProperties.split(";")) {
            if (!property.isEmpty()) {
                String[] keyValue = property.split("=", 2);
                properties.setProperty(keyValue[0], keyValue[1]);
            }
        }
        PropertySet propertySet = new DefaultPropertySet();
        propertySet.initializeProperties(properties);
        return propertySet;
    }

}
