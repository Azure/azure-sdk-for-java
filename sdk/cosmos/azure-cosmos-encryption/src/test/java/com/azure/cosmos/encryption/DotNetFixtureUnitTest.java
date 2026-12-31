// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.cosmos.encryption;

import com.azure.core.cryptography.KeyEncryptionKeyResolver;
import com.azure.cosmos.CosmosAsyncContainer;
import com.azure.cosmos.CosmosItemSerializer;
import com.azure.cosmos.encryption.implementation.EncryptionImplementationBridgeHelpers;
import com.azure.cosmos.encryption.implementation.EncryptionProcessor;
import com.azure.cosmos.encryption.implementation.keyprovider.EncryptionKeyStoreProviderImpl;
import com.azure.cosmos.implementation.ImplementationBridgeHelpers;
import com.azure.cosmos.models.ClientEncryptionPolicy;
import com.azure.cosmos.models.CosmosClientEncryptionKeyProperties;
import com.azure.cosmos.models.CosmosContainerProperties;
import com.azure.cosmos.models.EncryptionKeyWrapMetadata;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.mockito.Mockito;
import org.testng.annotations.Test;
import reactor.core.publisher.Mono;

import java.io.IOException;
import java.io.InputStream;
import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;

public class DotNetFixtureUnitTest {
    private static final ObjectMapper MAPPER = new ObjectMapper()
        .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    @Test(groups = "unit")
    public void decryptDotNetFixture() throws IOException {
        CosmosAsyncContainer container = Mockito.mock(CosmosAsyncContainer.class);
        CosmosEncryptionAsyncClient client = Mockito.mock(CosmosEncryptionAsyncClient.class);
        EncryptionImplementationBridgeHelpers.CosmosEncryptionAsyncClientHelper.CosmosEncryptionAsyncClientAccessor
            accessor = EncryptionImplementationBridgeHelpers.CosmosEncryptionAsyncClientHelper
                .getCosmosEncryptionAsyncClientAccessor();
        KeyEncryptionKeyResolver resolver = new TestSuiteBase.TestKeyEncryptionKeyResolver();
        Mockito.when(client.getKeyEncryptionKeyResolver()).thenReturn(resolver);
        Mockito.when(accessor.getEncryptionKeyStoreProviderImpl(client))
            .thenReturn(new EncryptionKeyStoreProviderImpl(resolver, "TEST_KEY_RESOLVER"));
        Mockito.when(accessor.isMixedArrayEncryptionEnabled(client)).thenReturn(true);

        CosmosContainerProperties properties = new CosmosContainerProperties("dotNetFixture", "/mypk")
            .setClientEncryptionPolicy(new ClientEncryptionPolicy(TestSuiteBase.getPaths(2), 2));
        ImplementationBridgeHelpers.CosmosContainerPropertiesHelper.getCosmosContainerPropertiesAccessor()
            .setSelfLink(properties, "dbs/fixtureDb/colls/dotNetFixture");
        Mockito.when(accessor.getContainerPropertiesAsync(client, Mockito.eq(container), Mockito.anyBoolean()))
            .thenReturn(Mono.just(properties));
        for (String file : new String[] {"ClientEncryptionKey1.json", "ClientEncryptionKey2.json"}) {
            JsonNode key = readFixture(file);
            String id = key.get("id").asText();
            CosmosClientEncryptionKeyProperties keyProperties = new CosmosClientEncryptionKeyProperties(id,
                key.get("encryptionAlgorithm").asText(), key.get("wrappedDataEncryptionKey").binaryValue(),
                MAPPER.treeToValue(key.get("keyWrapMetadata"), EncryptionKeyWrapMetadata.class));
            Mockito.when(accessor.getClientEncryptionPropertiesAsync(client, Mockito.eq(id),
                Mockito.anyString(), Mockito.eq(container), Mockito.anyBoolean(), Mockito.nullable(String.class),
                Mockito.anyBoolean())).thenReturn(Mono.just(keyProperties));
        }

        EncryptionProcessor processor = new EncryptionProcessor(container, client);
        JsonNode decrypted = processor.decrypt(readFixture("EncryptedPOCO.json"), CosmosItemSerializer.DEFAULT_SERIALIZER)
            .block().getRight();
        assertThat(MAPPER.treeToValue(decrypted, EncryptionPojo.class))
            .usingRecursiveComparison().isEqualTo(MAPPER.treeToValue(readFixture("POCO.json"), EncryptionPojo.class));
    }

    private static JsonNode readFixture(String name) throws IOException {
        try (InputStream fixture = DotNetFixtureUnitTest.class.getResourceAsStream("/dotnetEncryption/" + name)) {
            return MAPPER.readTree(Objects.requireNonNull(fixture, name));
        }
    }
}
