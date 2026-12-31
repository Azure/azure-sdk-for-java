// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.identity.extensions.jdbc.postgresql;

import com.azure.identity.extensions.implementation.template.AzureAuthenticationTemplate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.postgresql.plugin.AuthenticationRequestType;
import org.postgresql.util.PSQLException;

import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AzurePostgresqlAuthenticationPluginTest {

    private static Properties verifiedTlsProperties() {
        Properties properties = new Properties();
        properties.setProperty("sslmode", "verify-full");
        return properties;
    }

    @Test
    void testTokenCredentialProvider() {
        Properties properties = new Properties();
        AzurePostgresqlAuthenticationPlugin plugin = new AzurePostgresqlAuthenticationPlugin(properties);
        assertNotNull(plugin.getAzureAuthenticationTemplate());
    }

    @Test
    void shouldThrowPSQLException() {
        Properties properties = verifiedTlsProperties();
        AzureAuthenticationTemplate template = mock(AzureAuthenticationTemplate.class);
        when(template.getTokenAsPassword()).thenReturn(null);
        AzurePostgresqlAuthenticationPlugin plugin = new AzurePostgresqlAuthenticationPlugin(template, properties);
        assertThrowsExactly(PSQLException.class, () -> plugin.getPassword(AuthenticationRequestType.MD5_PASSWORD));
    }

    @Test
    void testGetPassword() throws PSQLException {
        Properties properties = verifiedTlsProperties();
        AzureAuthenticationTemplate template = mock(AzureAuthenticationTemplate.class);
        when(template.getTokenAsPassword()).thenReturn("fake-password");
        AzurePostgresqlAuthenticationPlugin plugin = new AzurePostgresqlAuthenticationPlugin(template, properties);
        assertEquals(new String(plugin.getPassword(AuthenticationRequestType.MD5_PASSWORD)),
            template.getTokenAsPassword());
    }

    @ParameterizedTest
    @CsvSource(
        value = {
            "VERIFY-FULL, NULL, NULL, NULL",
            "NULL, true, NULL, NULL",
            "NULL, '', NULL, NULL",
            "verify-full, false, NULL, NULL",
            "verify-full, NULL, org.postgresql.ssl.LibPQFactory, NULL",
            "verify-full, NULL, org.postgresql.ssl.jdbc4.LibPQFactory, NULL",
            "verify-full, NULL, org.postgresql.ssl.DefaultJavaSSLFactory, NULL",
            "verify-full, NULL, org.postgresql.ssl.SingleCertValidatingFactory, NULL",
            "verify-full, NULL, NULL, org.postgresql.ssl.PGjdbcHostnameVerifier",
            "verify-full, NULL, NULL, org.postgresql.ssl.jdbc4.LibPQFactory" },
        nullValues = "NULL")
    void shouldReleaseTokenWhenServerIdentityIsVerified(String sslMode, String ssl, String sslFactory,
        String sslHostnameVerifier) throws PSQLException {
        Properties properties = createSslProperties(sslMode, ssl, sslFactory, sslHostnameVerifier);
        AzureAuthenticationTemplate template = mock(AzureAuthenticationTemplate.class);
        when(template.getTokenAsPassword()).thenReturn("fake-password");
        AzurePostgresqlAuthenticationPlugin plugin = new AzurePostgresqlAuthenticationPlugin(template, properties);
        assertEquals("fake-password", new String(plugin.getPassword(AuthenticationRequestType.CLEARTEXT_PASSWORD)));
    }

    @ParameterizedTest
    @CsvSource(
        value = {
            "NULL, NULL, NULL, NULL",
            "NULL, false, NULL, NULL",
            "disable, NULL, NULL, NULL",
            "allow, NULL, NULL, NULL",
            "prefer, NULL, NULL, NULL",
            "require, true, NULL, NULL",
            "verify-ca, NULL, NULL, NULL",
            "verify-full, NULL, org.postgresql.ssl.NonValidatingFactory, NULL",
            "NULL, true, org.postgresql.ssl.NonValidatingFactory, NULL",
            "verify-full, NULL, com.example.TrustAllSSLSocketFactory, NULL",
            "verify-full, NULL, NULL, com.example.AcceptAllHostnameVerifier",
            "NULL, true, org.postgresql.ssl.DefaultJavaSSLFactory, com.example.AcceptAllHostnameVerifier" },
        nullValues = "NULL")
    void shouldNotReleaseTokenWithoutVerifiedTls(String sslMode, String ssl, String sslFactory,
        String sslHostnameVerifier) {
        Properties properties = createSslProperties(sslMode, ssl, sslFactory, sslHostnameVerifier);
        AzureAuthenticationTemplate template = mock(AzureAuthenticationTemplate.class);
        when(template.getTokenAsPassword()).thenReturn("fake-password");
        AzurePostgresqlAuthenticationPlugin plugin = new AzurePostgresqlAuthenticationPlugin(template, properties);

        PSQLException exception = assertThrowsExactly(PSQLException.class,
            () -> plugin.getPassword(AuthenticationRequestType.CLEARTEXT_PASSWORD));
        assertTrue(exception.getMessage().contains("verify-full"));
        assertFalse(exception.getMessage().contains("fake-password"));
        verify(template, never()).getTokenAsPassword();
    }

    private static Properties createSslProperties(String sslMode, String ssl, String sslFactory,
        String sslHostnameVerifier) {
        Properties properties = new Properties();
        if (sslMode != null) {
            properties.setProperty("sslmode", sslMode);
        }
        if (ssl != null) {
            properties.setProperty("ssl", ssl);
        }
        if (sslFactory != null) {
            properties.setProperty("sslfactory", sslFactory);
        }
        if (sslHostnameVerifier != null) {
            properties.setProperty("sslhostnameverifier", sslHostnameVerifier);
        }
        return properties;
    }

}
