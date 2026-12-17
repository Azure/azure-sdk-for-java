// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.spring.cloud.appconfiguration.config.implementation;

import static com.azure.spring.cloud.appconfiguration.config.implementation.TestConstants.KEY_VAULT_CONTENT_TYPE;
import static com.azure.spring.cloud.appconfiguration.config.implementation.TestConstants.TEST_CONN_STRING;
import static com.azure.spring.cloud.appconfiguration.config.implementation.TestConstants.TEST_KEY_VAULT_1;
import static com.azure.spring.cloud.appconfiguration.config.implementation.TestConstants.TEST_LABEL_VAULT_1;
import static com.azure.spring.cloud.appconfiguration.config.implementation.TestConstants.TEST_STORE_NAME;
import static com.azure.spring.cloud.appconfiguration.config.implementation.TestConstants.TEST_URI_VAULT_1;
import static com.azure.spring.cloud.appconfiguration.config.implementation.TestConstants.TEST_URI_VAULT_2;
import static com.azure.spring.cloud.appconfiguration.config.implementation.TestUtils.createSecretReference;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.fail;
import static org.mockito.Mockito.when;

import java.net.URI;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;
import org.mockito.MockitoSession;
import org.mockito.quality.Strictness;
import org.springframework.boot.context.properties.source.InvalidConfigurationPropertyValueException;

import com.azure.core.util.Configuration;
import com.azure.core.util.Context;
import com.azure.data.appconfiguration.models.ConfigurationSetting;
import com.azure.data.appconfiguration.models.SecretReferenceConfigurationSetting;
import com.azure.security.keyvault.secrets.SecretAsyncClient;
import com.azure.security.keyvault.secrets.SecretClientBuilder;
import com.azure.security.keyvault.secrets.models.KeyVaultSecret;
import com.azure.spring.cloud.appconfiguration.config.implementation.properties.AppConfigurationProperties;
import com.azure.spring.cloud.appconfiguration.config.implementation.http.policy.TracingInfo;
import com.azure.spring.cloud.appconfiguration.config.implementation.stores.AppConfigurationSecretClientManager;

public class AppConfigurationPropertySourceKeyVaultTest {

    private static final AppConfigurationProperties TEST_PROPS = new AppConfigurationProperties();

    private static final String KEY_FILTER = "/foo/";

    private static final SecretReferenceConfigurationSetting KEY_VAULT_ITEM = createSecretReference(KEY_FILTER,
        TEST_KEY_VAULT_1, TEST_URI_VAULT_1, TEST_LABEL_VAULT_1, KEY_VAULT_CONTENT_TYPE);

    private static final SecretReferenceConfigurationSetting KEY_VAULT_ITEM_INVALID_URI = createSecretReference(
        KEY_FILTER,
        TEST_KEY_VAULT_1, TEST_URI_VAULT_2, TEST_LABEL_VAULT_1, KEY_VAULT_CONTENT_TYPE);

    private AppConfigurationApplicationSettingPropertySource propertySource;

    @Mock
    private SecretClientBuilder builderMock;

    @Mock
    private AppConfigurationKeyVaultClientFactory keyVaultClientFactoryMock;

    @Mock
    private AppConfigurationSecretClientManager clientManagerMock;

    @Mock
    private AppConfigurationReplicaClient replicaClientMock;

    @Mock
    private SecretAsyncClient clientMock;

    @Mock
    private List<ConfigurationSetting> keyVaultSecretListMock;
    
    @Mock
    private Context contextMock;

    @Mock
    private FeatureFlagClient featureFlagClientMock;

    private MockitoSession session;

    @BeforeEach
    public void init() {
        session = Mockito.mockitoSession().initMocks(this).strictness(Strictness.STRICT_STUBS).startMocking();
        TestUtils.addStore(TEST_PROPS, TEST_STORE_NAME, TEST_CONN_STRING, KEY_FILTER);

        KEY_VAULT_ITEM.setContentType(KEY_VAULT_CONTENT_TYPE);

        MockitoAnnotations.openMocks(this);

        when(replicaClientMock.getTracingInfo())
            .thenReturn(new TracingInfo(false, 0, Configuration.getGlobalConfiguration()));

        String[] labelFilter = { "\0" };
        propertySource = new AppConfigurationApplicationSettingPropertySource(TEST_STORE_NAME, replicaClientMock,
            keyVaultClientFactoryMock, KEY_FILTER, labelFilter, null, featureFlagClientMock);
    }

    @AfterEach
    public void cleanup() throws Exception {
        MockitoAnnotations.openMocks(this).close();
        session.finishMocking();
    }

    @Test
    public void testKeyVaultTest() {
        List<ConfigurationSetting> settings = List.of(KEY_VAULT_ITEM);
        when(keyVaultSecretListMock.iterator()).thenReturn(settings.iterator())
            .thenReturn(Collections.emptyIterator());
        when(replicaClientMock.listSettings(Mockito.any(), Mockito.any(Context.class))).thenReturn(keyVaultSecretListMock)
            .thenReturn(keyVaultSecretListMock);

        KeyVaultSecret secret = new KeyVaultSecret("mySecret", "mySecretValue");
        when(keyVaultClientFactoryMock.getClient(Mockito.eq("https://test.vault.azure.net")))
            .thenReturn(clientManagerMock);
        when(clientManagerMock.getSecret(Mockito.any(URI.class))).thenReturn(secret);

        try {
            propertySource.initProperties(null, contextMock);
        } catch (InvalidConfigurationPropertyValueException e) {
            fail("Failed Reading in Feature Flags");
        }

        String[] keyNames = propertySource.getPropertyNames();
        String[] expectedKeyNames = settings.stream()
            .map(t -> t.getKey().substring(KEY_FILTER.length())).toArray(String[]::new);

        assertThat(keyNames).containsExactlyInAnyOrder(expectedKeyNames);
        assertThat(propertySource.getProperty(TEST_KEY_VAULT_1)).isEqualTo("mySecretValue");
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "https://test.vault.azure.net/secrets/name",
        "https://test.vault.azure.cn/secrets/name",
        "https://test.vault.usgovcloudapi.net/secrets/name",
        "https://test.managedhsm.azure.net/secrets/name"
    })
    public void acceptsSupportedKeyVaultDnsSuffixes(String secretId) {
        SecretReferenceConfigurationSetting reference = createSecretReference(KEY_FILTER, TEST_KEY_VAULT_1,
            secretId, TEST_LABEL_VAULT_1, KEY_VAULT_CONTENT_TYPE);
        List<ConfigurationSetting> settings = List.of(reference);
        when(keyVaultSecretListMock.iterator()).thenReturn(settings.iterator())
            .thenReturn(Collections.emptyIterator());
        when(replicaClientMock.listSettings(Mockito.any(), Mockito.any(Context.class))).thenReturn(keyVaultSecretListMock)
            .thenReturn(keyVaultSecretListMock);
        String host = URI.create(secretId).getHost();
        when(keyVaultClientFactoryMock.getClient("https://" + host)).thenReturn(clientManagerMock);
        when(clientManagerMock.getSecret(Mockito.any(URI.class)))
            .thenReturn(new KeyVaultSecret("secret", "secret-value"));

        propertySource.initProperties(null, contextMock);

        Mockito.verify(keyVaultClientFactoryMock).getClient("https://" + host);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "http://test.vault.azure.net/secrets/name",
        "https://unlisted.example/secrets/name",
        "https://test.vault.azure.net.example/secrets/name",
        "https://test.vault.azure.net:8443/secrets/name",
        "https://user@test.vault.azure.net/secrets/name",
        "https://vault.azure.net/secrets/name"
    })
    public void rejectsUnsupportedKeyVaultReferenceUris(String secretId) {
        SecretReferenceConfigurationSetting reference = createSecretReference(KEY_FILTER, TEST_KEY_VAULT_1,
            secretId, TEST_LABEL_VAULT_1, KEY_VAULT_CONTENT_TYPE);
        List<ConfigurationSetting> settings = List.of(reference);
        when(keyVaultSecretListMock.iterator()).thenReturn(settings.iterator())
            .thenReturn(Collections.emptyIterator());
        when(replicaClientMock.listSettings(Mockito.any(), Mockito.any(Context.class))).thenReturn(keyVaultSecretListMock)
            .thenReturn(keyVaultSecretListMock);
        Mockito.lenient().when(keyVaultClientFactoryMock.getClient(Mockito.anyString())).thenReturn(clientManagerMock);
        Mockito.lenient().when(clientManagerMock.getSecret(Mockito.any(URI.class)))
            .thenReturn(new KeyVaultSecret("secret", "secret-value"));

        InvalidConfigurationPropertyValueException exception = assertThrows(
            InvalidConfigurationPropertyValueException.class,
            () -> propertySource.initProperties(null, contextMock));

        assertEquals("<Redacted>", exception.getValue());
        assertEquals("Key Vault reference URI must use HTTPS and a supported Azure Key Vault DNS suffix.",
            exception.getReason());
        Mockito.verifyNoInteractions(keyVaultClientFactoryMock);
    }

    @Test
    public void invalidKeyVaultReferenceInvalidURITest() {
        List<ConfigurationSetting> settings = List.of(KEY_VAULT_ITEM_INVALID_URI);
        when(keyVaultSecretListMock.iterator()).thenReturn(settings.iterator())
            .thenReturn(Collections.emptyIterator());
        when(replicaClientMock.listSettings(Mockito.any(), Mockito.any(Context.class))).thenReturn(keyVaultSecretListMock)
            .thenReturn(keyVaultSecretListMock);

        InvalidConfigurationPropertyValueException exception = assertThrows(
            InvalidConfigurationPropertyValueException.class, () -> propertySource.initProperties(null, contextMock));
        assertEquals("test_key_vault_1", exception.getName());
        assertEquals("<Redacted>", exception.getValue());
        assertEquals("Invalid URI found in JSON property field 'uri' unable to parse.", exception.getReason());
    }

    @Test
    public void invalidKeyVaultReferenceParseErrorTest() {
        List<ConfigurationSetting> settings = List.of(KEY_VAULT_ITEM);
        when(keyVaultSecretListMock.iterator()).thenReturn(settings.iterator())
            .thenReturn(Collections.emptyIterator());
        when(replicaClientMock.listSettings(Mockito.any(), Mockito.any(Context.class))).thenReturn(keyVaultSecretListMock)
            .thenReturn(keyVaultSecretListMock);
        when(keyVaultClientFactoryMock.getClient(Mockito.eq("https://test.vault.azure.net")))
            .thenReturn(clientManagerMock);
        when(clientManagerMock.getSecret(Mockito.any())).thenThrow(new RuntimeException("Parse Failed"));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> propertySource.initProperties(null, contextMock));
        assertEquals("Parse Failed", exception.getMessage());
    }
}
