// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.cosmos.encryption.implementation;

import com.azure.cosmos.BridgeInternal;
import com.azure.cosmos.CosmosAsyncContainer;
import com.azure.cosmos.CosmosItemSerializer;
import com.azure.cosmos.encryption.CosmosEncryptionAsyncClient;
import com.azure.cosmos.encryption.implementation.keyprovider.EncryptionKeyStoreProviderImpl;
import com.azure.cosmos.encryption.implementation.mdesrc.cryptography.EncryptionType;
import com.azure.cosmos.encryption.implementation.mdesrc.cryptography.ProtectedDataEncryptionKey;
import com.azure.cosmos.encryption.implementation.mdesrc.cryptography.SqlSerializerFactory;
import com.azure.cosmos.encryption.models.CosmosEncryptionType;
import com.azure.cosmos.encryption.implementation.mdesrc.cryptography.MicrosoftDataEncryptionException;
import com.azure.cosmos.implementation.ImplementationBridgeHelpers;
import com.azure.cosmos.implementation.Utils;
import com.azure.cosmos.implementation.apachecommons.lang.StringUtils;
import com.azure.cosmos.implementation.apachecommons.lang.tuple.Pair;
import com.azure.cosmos.models.ClientEncryptionIncludedPath;
import com.azure.cosmos.models.ClientEncryptionPolicy;
import com.azure.cosmos.models.CosmosClientEncryptionKeyProperties;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.BinaryNode;
import com.fasterxml.jackson.databind.node.BooleanNode;
import com.fasterxml.jackson.databind.node.DoubleNode;
import com.fasterxml.jackson.databind.node.JsonNodeType;
import com.fasterxml.jackson.databind.node.LongNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.node.TextNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;
import reactor.util.retry.Retry;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

public class EncryptionProcessor {
    private final static Logger LOGGER = LoggerFactory.getLogger(EncryptionProcessor.class);
    private final CosmosEncryptionAsyncClient encryptionCosmosClient;
    private final CosmosAsyncContainer cosmosAsyncContainer;
    private final EncryptionSettings encryptionSettings;
    private final AtomicBoolean isEncryptionSettingsInitDone;
    private final boolean mixedArrayEncryptionEnabled;
    private ClientEncryptionPolicy clientEncryptionPolicy;
    private String containerRid;
    private String databaseRid;
    private List<String> partitionKeyPaths;
    private CosmosClientEncryptionKeyProperties cosmosClientEncryptionKeyProperties;
    private final EncryptionKeyStoreProviderImpl encryptionKeyStoreProviderImpl;
    private final static ImplementationBridgeHelpers.CosmosContainerPropertiesHelper.CosmosContainerPropertiesAccessor cosmosContainerPropertiesAccessor = ImplementationBridgeHelpers.CosmosContainerPropertiesHelper.getCosmosContainerPropertiesAccessor();
    private final static EncryptionImplementationBridgeHelpers.CosmosEncryptionAsyncClientHelper.CosmosEncryptionAsyncClientAccessor cosmosEncryptionAsyncClientAccessor =
        EncryptionImplementationBridgeHelpers.CosmosEncryptionAsyncClientHelper.getCosmosEncryptionAsyncClientAccessor();

    public EncryptionProcessor(CosmosAsyncContainer cosmosAsyncContainer,
                               CosmosEncryptionAsyncClient encryptionCosmosClient) {
        if (cosmosAsyncContainer == null) {
            throw new IllegalStateException("encryptionCosmosContainer is null");
        }

        if (encryptionCosmosClient == null) {
            throw new IllegalStateException("encryptionCosmosClient is null");
        }
        this.mixedArrayEncryptionEnabled =
            cosmosEncryptionAsyncClientAccessor.isMixedArrayEncryptionEnabled(encryptionCosmosClient);
        this.cosmosAsyncContainer = cosmosAsyncContainer;
        this.encryptionCosmosClient = encryptionCosmosClient;
        this.isEncryptionSettingsInitDone = new AtomicBoolean(false);
        this.encryptionKeyStoreProviderImpl = cosmosEncryptionAsyncClientAccessor.getEncryptionKeyStoreProviderImpl(this.encryptionCosmosClient);
        this.encryptionSettings = new EncryptionSettings();
    }

    /**
     * Builds up and caches the Encryption Setting by getting the cached entries of Client Encryption Policy and the
     * corresponding keys.
     * Sets up the MDE Algorithm for encryption and decryption by initializing the KeyEncryptionKey and
     * ProtectedDataEncryptionKey.
     *
     * @return Mono
     */
    public Mono<Void> initializeEncryptionSettingsAsync(boolean isRetry) {
        // update the property level setting.
        if (this.isEncryptionSettingsInitDone.get()) {
            throw new IllegalStateException("The Encryption Processor has already been initialized. ");
        }
        Map<String, EncryptionSettings> settingsByDekId = new ConcurrentHashMap<>();
        return cosmosEncryptionAsyncClientAccessor.getContainerPropertiesAsync(this.encryptionCosmosClient,
            this.cosmosAsyncContainer, isRetry).flatMap(cosmosContainerProperties ->
        {
            this.containerRid = cosmosContainerProperties.getResourceId();
            this.databaseRid = cosmosContainerPropertiesAccessor.getSelfLink(cosmosContainerProperties).split("/")[1];

            if (!cosmosContainerProperties.getPartitionKeyDefinition().getPaths().isEmpty()) {
                this.partitionKeyPaths = cosmosContainerProperties.getPartitionKeyDefinition().getPaths();
            } else {
                this.partitionKeyPaths = new ArrayList<>();
            }

            this.encryptionSettings.setDatabaseRid(this.databaseRid);
            this.encryptionSettings.setPartitionKeyPaths(partitionKeyPaths);
            if (cosmosContainerProperties.getClientEncryptionPolicy() == null) {
                this.isEncryptionSettingsInitDone.set(true);
                return Mono.empty();
            }
            this.clientEncryptionPolicy = cosmosContainerProperties.getClientEncryptionPolicy();
            AtomicReference<Mono<List<Object>>> sequentialList = new AtomicReference<>();
            List<Mono<Object>> monoList = new ArrayList<>();
            this.clientEncryptionPolicy.getIncludedPaths().stream()
                .map(clientEncryptionIncludedPath -> clientEncryptionIncludedPath.getClientEncryptionKeyId()).distinct().forEach(clientEncryptionKeyId -> {
                AtomicBoolean forceRefreshClientEncryptionKey = new AtomicBoolean(false);
                AtomicBoolean forceRefreshClientEncryptionKeyGateway = new AtomicBoolean(false);
                AtomicReference<String> existingCekEtag = new AtomicReference<>();
                Mono<Object> clientEncryptionPropertiesMono =
                    cosmosEncryptionAsyncClientAccessor.getClientEncryptionPropertiesAsync(this.encryptionCosmosClient,
                        clientEncryptionKeyId, this.databaseRid, this.cosmosAsyncContainer, forceRefreshClientEncryptionKey.get(),
                        existingCekEtag.get(), forceRefreshClientEncryptionKeyGateway.get())
                        .publishOn(Schedulers.boundedElastic())
                        .flatMap(keyProperties -> {
                            cosmosClientEncryptionKeyProperties = keyProperties;
                            ProtectedDataEncryptionKey protectedDataEncryptionKey;
                            try {
                                // we pull out the Encrypted Client Encryption Key and Build the Protected Data
                                // Encryption key
                                // Here a request is sent out to unwrap using the Master Key configured via the Key
                                // Encryption Key.
                                protectedDataEncryptionKey =
                                    this.encryptionSettings.buildProtectedDataEncryptionKey(keyProperties,
                                        this.encryptionKeyStoreProviderImpl,
                                        clientEncryptionKeyId);
                            } catch (Exception ex) {
                                return Mono.error(ex);
                            }
                            EncryptionSettings encryptionSettings = new EncryptionSettings();
                            encryptionSettings.setDatabaseRid(this.databaseRid);
                            encryptionSettings.setEncryptionSettingTimeToLive(Instant.now().plus(Duration.ofMinutes(Constants.CACHED_ENCRYPTION_SETTING_DEFAULT_DEFAULT_TTL_IN_MINUTES)));
                            encryptionSettings.setClientEncryptionKeyId(clientEncryptionKeyId);
                            encryptionSettings.setDataEncryptionKey(protectedDataEncryptionKey);
                            settingsByDekId.put(clientEncryptionKeyId, encryptionSettings);
                            return Mono.empty();
                        }).retryWhen(Retry.withThrowable((throwableFlux -> throwableFlux.flatMap(throwable -> {
                        //TODO DO we need to check for MicrosoftDataEncryptionException too ?
                        // ProtectedDataEncryptionKey.getOrCreate throws Exception object and not specific
                        // exceptions

                        // The access to master key was revoked. Try to fetch the latest ClientEncryptionKeyProperties
                        // from the backend.
                        // This will succeed provided the user has rewraped the Client Encryption Key with right set of
                        // meta data.
                        // This is based on the AKV provider implementaion so we expect a RequestFailedException in case
                        // other providers are used in unwrap implementation.
                        InvalidKeyException invalidKeyException = Utils.as(throwable, InvalidKeyException.class);
                        if (invalidKeyException != null && !forceRefreshClientEncryptionKey.get()) {
                            forceRefreshClientEncryptionKey.set(true);
                            return Mono.delay(Duration.ZERO).flux();
                        }
                        // Retrying again to force refresh the gateway cache to fetch the latest client
                        // encryption key to build ProtectedDataEncryptionKey object for the encryption setting.
                        if (invalidKeyException != null && !forceRefreshClientEncryptionKeyGateway.get()) {
                            forceRefreshClientEncryptionKeyGateway.set(true);
                            existingCekEtag.set(cosmosClientEncryptionKeyProperties.getETag());
                            return Mono.delay(Duration.ZERO).flux();
                        }
                        return Flux.error(throwable);
                    }))));
                monoList.add(clientEncryptionPropertiesMono);
            });
            sequentialList.set(Flux.mergeSequential(monoList).collectList());
            return sequentialList.get().map(objects -> {
                return Mono.empty();
            });
        }).flatMap(ignoreVoid -> {
            boolean authenticateTypeMarker = EncryptionSettings.isTypeMarkerAuthenticated(clientEncryptionPolicy);
            for (ClientEncryptionIncludedPath propertyToEncrypt : clientEncryptionPolicy.getIncludedPaths()) {
                EncryptionType encryptionType = EncryptionType.Plaintext;
                switch (CosmosEncryptionType.get(propertyToEncrypt.getEncryptionType())) {
                    case DETERMINISTIC:
                        encryptionType = EncryptionType.Deterministic;
                        break;
                    case RANDOMIZED:
                        encryptionType = EncryptionType.Randomized;
                        break;
                    default:
                        LOGGER.debug("Invalid encryption type {}", propertyToEncrypt.getEncryptionType());
                        break;
                }
                String propertyName = propertyToEncrypt.getPath().substring(1);
                try {
                    this.encryptionSettings.setEncryptionSettingForProperty(propertyName,
                        EncryptionSettings.create(settingsByDekId.get(propertyToEncrypt.getClientEncryptionKeyId()),
                            encryptionType, authenticateTypeMarker),
                        settingsByDekId.get(propertyToEncrypt.getClientEncryptionKeyId()).getEncryptionSettingTimeToLive());
                } catch (MicrosoftDataEncryptionException ex) {
                    return Mono.error(ex);
                }
            }
            this.isEncryptionSettingsInitDone.set(true);
            return Mono.empty();
        });
    }

    public Mono<Void> initEncryptionSettingsIfNotInitializedAsync() {
        if (!this.isEncryptionSettingsInitDone.get()) {
            return initializeEncryptionSettingsAsync(false).then(Mono.empty());
        }
        return Mono.empty();
    }

    public ClientEncryptionPolicy getClientEncryptionPolicy() {
        return clientEncryptionPolicy;
    }

    void setClientEncryptionPolicy(ClientEncryptionPolicy clientEncryptionPolicy) {
        this.clientEncryptionPolicy = clientEncryptionPolicy;
    }

    /**
     * Gets the container that has items which are to be encrypted.
     *
     * @return the CosmosContainer
     */
    public CosmosAsyncContainer getCosmosAsyncContainer() {
        return this.cosmosAsyncContainer;
    }

    /**
     * Gets the encrypted cosmos client.
     *
     * @return encryptionCosmosClient
     */
    public CosmosEncryptionAsyncClient getEncryptionCosmosClient() {
        return encryptionCosmosClient;
    }

    public EncryptionSettings getEncryptionSettings() {
        return encryptionSettings;
    }

    public Mono<byte[]> encrypt(byte[] payload) {
        if (LOGGER.isDebugEnabled()) {
            LOGGER.debug("Encrypting byte[] of size [{}] on thread [{}]",
                payload == null ? null : payload.length,
                Thread.currentThread().getName());
        }
        ObjectNode itemJObj = Utils.parse(payload, ObjectNode.class, CosmosItemSerializer.DEFAULT_SERIALIZER);
        return encrypt(itemJObj);
    }

    public Mono<byte[]> encrypt(JsonNode itemJObj) {

        if (itemJObj != null) {
            Utils.validateIdValue(itemJObj.get(Constants.PROPERTY_NAME_ID));
        }

        return encryptObjectNode(itemJObj).map(
            encryptedObjectNode -> EncryptionUtils.serializeJsonToByteArray(
                CosmosItemSerializer.DEFAULT_SERIALIZER,
                encryptedObjectNode));
    }

    public Mono<JsonNode> encryptPatchNode(JsonNode itemObj, String patchPropertyPath) {
        assert (itemObj != null);
        return initEncryptionSettingsIfNotInitializedAsync().then(Mono.defer(() -> {
            for (ClientEncryptionIncludedPath includedPath : this.clientEncryptionPolicy.getIncludedPaths()) {
                if (StringUtils.isEmpty(includedPath.getPath()) || includedPath.getPath().charAt(0) != '/' || includedPath.getPath().lastIndexOf('/') != 0) {
                    return Mono.error(new IllegalArgumentException("Invalid encryption path: " + includedPath.getPath()));
                }
            }

            for (ClientEncryptionIncludedPath includedPath : this.clientEncryptionPolicy.getIncludedPaths()) {
                String propertyName = includedPath.getPath().substring(1);
                String relativePatchPropertyPath = patchPropertyPath.substring(1);
                if (relativePatchPropertyPath.equals(propertyName) || relativePatchPropertyPath.startsWith(propertyName + "/")) {
                    if (itemObj.isValueNode()) {
                        return this.encryptionSettings.getEncryptionSettingForPropertyAsync(propertyName,
                            this).flatMap(settings -> {
                            try {
                                return Mono.just(EncryptionUtils.getSimpleObjectMapper().readTree(EncryptionUtils.getSimpleObjectMapper()
                                    .writeValueAsString(encryptAndSerializeValue(settings,
                                    null, itemObj, propertyName))));
                            } catch (MicrosoftDataEncryptionException | JsonProcessingException ex) {
                                return Mono.error(ex);
                            }
                        });
                    } else {
                        return this.encryptionSettings.getEncryptionSettingForPropertyAsync(propertyName,
                            this).flatMap(settings -> {
                            try {
                                return Mono.just(encryptAndSerializePatchProperty(settings,
                                    itemObj, propertyName));
                            } catch (MicrosoftDataEncryptionException | JsonProcessingException ex) {
                                return Mono.error(ex);
                            }
                        });
                    }
                }
            }
            return Mono.empty();
        }));
    }

    public Mono<JsonNode> encryptObjectNode(JsonNode itemJObj) {
        assert (itemJObj != null);
        return initEncryptionSettingsIfNotInitializedAsync().then(Mono.defer(() -> {
            for (ClientEncryptionIncludedPath includedPath : this.clientEncryptionPolicy.getIncludedPaths()) {
                if (StringUtils.isEmpty(includedPath.getPath()) || includedPath.getPath().charAt(0) != '/' || includedPath.getPath().lastIndexOf('/') != 0) {
                    return Mono.error(new IllegalArgumentException("Invalid encryption path: " + includedPath.getPath()));
                }
            }
            List<Mono<Void>> encryptionMonoList = new ArrayList<>();
            for (ClientEncryptionIncludedPath includedPath : this.clientEncryptionPolicy.getIncludedPaths()) {
                String propertyName = includedPath.getPath().substring(1);
                JsonNode propertyValueHolder = itemJObj.get(propertyName);

                // Even null in the JSON is a JToken with Type Null, this null check is just a sanity check
                if (propertyValueHolder != null && !propertyValueHolder.isNull()) {
                    Mono<Void> voidMono = this.encryptionSettings.getEncryptionSettingForPropertyAsync(propertyName,
                        this).flatMap(settings -> {
                        try {
                            encryptAndSerializeProperty(settings, itemJObj, propertyValueHolder, propertyName);
                        } catch (MicrosoftDataEncryptionException | JsonProcessingException ex) {
                            return Mono.error(ex);
                        }
                        return Mono.empty();
                    });
                    encryptionMonoList.add(voidMono);
                }
            }
            Mono<List<Void>> listMono = Flux.mergeSequential(encryptionMonoList).collectList();
            return listMono.map(ignoreVoid -> itemJObj);
        }));
    }

    @SuppressWarnings("unchecked")
    public JsonNode encryptAndSerializePatchProperty(EncryptionSettings encryptionSettings,
                                                   JsonNode propertyValueHolder, String propertyName) throws MicrosoftDataEncryptionException, JsonProcessingException {
        if (propertyValueHolder.isObject()) {
            for (Iterator<Map.Entry<String, JsonNode>> it = propertyValueHolder.fields(); it.hasNext(); ) {
                Map.Entry<String, JsonNode> child = it.next();
                if (child.getValue().isObject() || child.getValue().isArray()) {
                    JsonNode encryptedValue = encryptAndSerializePatchProperty(encryptionSettings, child.getValue(), child.getKey());
                    assert propertyValueHolder instanceof ObjectNode;
                    ((ObjectNode) propertyValueHolder).set(child.getKey(), encryptedValue);
                } else if (!child.getValue().isNull()){
                    assert propertyValueHolder instanceof ObjectNode;
                    encryptAndSerializeValue(encryptionSettings, (ObjectNode) propertyValueHolder, child.getValue(),
                        child.getKey());
                }
            }
        }

        else if (propertyValueHolder.isArray()) {
            assert propertyValueHolder instanceof ArrayNode;
            ArrayNode arrayNode = (ArrayNode) propertyValueHolder;
            encryptPatchArray(encryptionSettings, arrayNode, propertyName);
            return arrayNode;
        } else {
            encryptAndSerializeValue(encryptionSettings, null, propertyValueHolder, propertyName);
        }
        return propertyValueHolder;
    }

    public void encryptAndSerializeProperty(EncryptionSettings encryptionSettings, JsonNode objectNode,
                                            JsonNode propertyValueHolder, String propertyName) throws MicrosoftDataEncryptionException, JsonProcessingException {

        if (propertyValueHolder.isObject()) {
            for (Iterator<Map.Entry<String, JsonNode>> it = propertyValueHolder.fields(); it.hasNext(); ) {
                Map.Entry<String, JsonNode> child = it.next();
                if (child.getValue().isObject() || child.getValue().isArray()) {
                    encryptAndSerializeProperty(encryptionSettings, (ObjectNode) propertyValueHolder,
                        child.getValue(), propertyName);
                } else if (!child.getValue().isNull()) {
                    encryptAndSerializeValue(encryptionSettings, (ObjectNode) propertyValueHolder, child.getValue(),
                        child.getKey());
                }
            }
        } else if (propertyValueHolder.isArray()) {
            encryptArray(encryptionSettings, (ArrayNode) propertyValueHolder, propertyName);
        } else {
            encryptAndSerializeValue(encryptionSettings, (ObjectNode) objectNode, propertyValueHolder, propertyName);
        }
    }

    private void encryptPatchArray(EncryptionSettings encryptionSettings, ArrayNode arrayNode,
                                   String propertyName) throws MicrosoftDataEncryptionException, JsonProcessingException {
        if (this.mixedArrayEncryptionEnabled) {
            encryptMixedPatchArray(encryptionSettings, arrayNode, propertyName);
        } else {
            encryptLegacyPatchArray(encryptionSettings, arrayNode, propertyName);
        }
    }

    private void encryptMixedPatchArray(EncryptionSettings encryptionSettings, ArrayNode arrayNode,
                                        String propertyName) throws MicrosoftDataEncryptionException, JsonProcessingException {
        ArrayNode encryptedArray = arrayNode.arrayNode();
        for (Iterator<JsonNode> arrayIterator = arrayNode.elements(); arrayIterator.hasNext(); ) {
            JsonNode nodeInArray = arrayIterator.next();
            if (nodeInArray.isObject() || nodeInArray.isArray()) {
                encryptedArray.add(encryptAndSerializePatchProperty(encryptionSettings, nodeInArray, propertyName));
            } else if (!nodeInArray.isNull()) {
                encryptedArray.add(encryptAndSerializeValue(encryptionSettings, null, nodeInArray, StringUtils.EMPTY));
            } else {
                encryptedArray.add(nodeInArray);
            }
        }
        arrayNode.removeAll();
        arrayNode.addAll(encryptedArray);
    }

    private void encryptLegacyPatchArray(EncryptionSettings encryptionSettings, ArrayNode arrayNode,
                                         String propertyName) throws MicrosoftDataEncryptionException, JsonProcessingException {
        if (arrayNode.size() == 0) {
            return;
        }
        if (arrayNode.elements().next().isObject() || arrayNode.elements().next().isArray()) {
            List<JsonNode> encryptedArray = new ArrayList<>();
            for (Iterator<JsonNode> arrayIterator = arrayNode.elements(); arrayIterator.hasNext(); ) {
                JsonNode nodeInArray = arrayIterator.next();
                if (nodeInArray.isArray()) {
                    encryptedArray.add(encryptAndSerializePatchProperty(encryptionSettings, nodeInArray, propertyName));
                } else {
                    for (Iterator<Map.Entry<String, JsonNode>> it = nodeInArray.fields(); it.hasNext(); ) {
                        Map.Entry<String, JsonNode> child = it.next();
                        if (child.getValue().isObject() || child.getValue().isArray()) {
                            JsonNode encryptedValue = encryptAndSerializePatchProperty(encryptionSettings,
                                child.getValue(), child.getKey());
                            ((ObjectNode) nodeInArray).set(child.getKey(), encryptedValue);
                        } else if (!child.getValue().isNull()) {
                            encryptAndSerializeValue(encryptionSettings, (ObjectNode) nodeInArray, child.getValue(),
                                child.getKey());
                        }
                    }
                    encryptedArray.add(nodeInArray);
                }
            }
            arrayNode.removeAll();
            for (JsonNode encryptedValue : encryptedArray) {
                arrayNode.add(encryptedValue);
            }
        } else {
            List<byte[]> encryptedArray = new ArrayList<>();
            for (Iterator<JsonNode> it = arrayNode.elements(); it.hasNext(); ) {
                encryptedArray.add(encryptAndSerializeValue(encryptionSettings, null, it.next(), StringUtils.EMPTY));
            }
            arrayNode.removeAll();
            for (byte[] encryptedValue : encryptedArray) {
                arrayNode.add(encryptedValue);
            }
        }
    }

    private void encryptLegacyArray(EncryptionSettings encryptionSettings, ArrayNode arrayNode,
                                    String propertyName) throws MicrosoftDataEncryptionException, JsonProcessingException {
        Iterator<JsonNode> checkArrayIterator = arrayNode.elements();
        boolean hasElements = checkArrayIterator.hasNext();
        if (hasElements) {
            JsonNode nextNode = checkArrayIterator.next();
            hasElements &= nextNode.isObject() || nextNode.isArray();
        }
        if (hasElements) {
            for (Iterator<JsonNode> arrayIterator = arrayNode.elements(); arrayIterator.hasNext(); ) {
                JsonNode nodeInArray = arrayIterator.next();
                if (nodeInArray.isArray()) {
                    encryptAndSerializeProperty(encryptionSettings, (ObjectNode) null, nodeInArray, StringUtils.EMPTY);
                } else {
                    for (Iterator<Map.Entry<String, JsonNode>> it = nodeInArray.fields(); it.hasNext(); ) {
                        Map.Entry<String, JsonNode> child = it.next();
                        if (child.getValue().isObject() || child.getValue().isArray()) {
                            encryptAndSerializeProperty(encryptionSettings, (ObjectNode) nodeInArray,
                                child.getValue(), propertyName);
                        } else if (!child.getValue().isNull()) {
                            encryptAndSerializeValue(encryptionSettings, (ObjectNode) nodeInArray, child.getValue(),
                                child.getKey());
                        }
                    }
                }
            }
        } else {
            List<byte[]> encryptedArray = new ArrayList<>();
            for (Iterator<JsonNode> it = arrayNode.elements(); it.hasNext(); ) {
                encryptedArray.add(encryptAndSerializeValue(encryptionSettings, null, it.next(), StringUtils.EMPTY));
            }
            arrayNode.removeAll();
            for (byte[] encryptedValue : encryptedArray) {
                arrayNode.add(encryptedValue);
            }
        }
    }

    private void encryptArray(EncryptionSettings encryptionSettings, ArrayNode arrayNode,
                              String propertyName) throws MicrosoftDataEncryptionException, JsonProcessingException {
        if (this.mixedArrayEncryptionEnabled) {
            encryptMixedArray(encryptionSettings, arrayNode);
        } else {
            encryptLegacyArray(encryptionSettings, arrayNode, propertyName);
        }
    }

    private void encryptMixedArray(EncryptionSettings encryptionSettings,
                                   ArrayNode arrayNode) throws MicrosoftDataEncryptionException, JsonProcessingException {
        ArrayNode encryptedArray = arrayNode.arrayNode();
        for (Iterator<JsonNode> arrayIterator = arrayNode.elements(); arrayIterator.hasNext(); ) {
            JsonNode nodeInArray = arrayIterator.next();
            if (nodeInArray.isObject() || nodeInArray.isArray()) {
                encryptAndSerializeProperty(encryptionSettings, (ObjectNode) null, nodeInArray, StringUtils.EMPTY);
                encryptedArray.add(nodeInArray);
            } else if (!nodeInArray.isNull()) {
                encryptedArray.add(encryptAndSerializeValue(encryptionSettings, null, nodeInArray, StringUtils.EMPTY));
            } else {
                encryptedArray.add(nodeInArray);
            }
        }
        arrayNode.removeAll();
        arrayNode.addAll(encryptedArray);
    }

    public String encryptAndSerializeValue(EncryptionSettings encryptionSettings, String propertyValue, String propertyName) throws MicrosoftDataEncryptionException {
        JsonNode propertyValueHolder = toJsonNode(propertyValue.getBytes(StandardCharsets.US_ASCII), TypeMarker.STRING);
        if (propertyName.equals(Constants.PROPERTY_NAME_ID)) {
            return new String(encryptAndSerializeValue(encryptionSettings, null, propertyValueHolder, propertyName), StandardCharsets.UTF_8);
        } else {
            return BinaryNode.valueOf(encryptAndSerializeValue(encryptionSettings, null, propertyValueHolder, propertyName)).asText();
        }
    }

    /**
     * Encrypts a serialized value and prefixes the type marker. Under policy format version 3+ the marker is
     * covered by the authentication tag.
     *
     * @param encryptionSettings settings for the property
     * @param typeMarker type marker of the plaintext
     * @param plainText serialized plaintext
     * @return type marker followed by the ciphertext
     * @throws MicrosoftDataEncryptionException if encryption fails
     */
    public static byte[] encryptWithTypeMarker(EncryptionSettings encryptionSettings, TypeMarker typeMarker,
                                               byte[] plainText) throws MicrosoftDataEncryptionException {
        byte marker = (byte) typeMarker.getValue();
        byte[] cipherText = encryptionSettings.isAuthenticateTypeMarker()
            ? encryptionSettings.getAeadAes256CbcHmac256EncryptionAlgorithm().encrypt(plainText, marker)
            : encryptionSettings.getAeadAes256CbcHmac256EncryptionAlgorithm().encrypt(plainText);
        byte[] cipherTextWithTypeMarker = new byte[cipherText.length + 1];
        cipherTextWithTypeMarker[0] = marker;
        System.arraycopy(cipherText, 0, cipherTextWithTypeMarker, 1, cipherText.length);
        return cipherTextWithTypeMarker;
    }

    public byte[] encryptAndSerializeValue(EncryptionSettings encryptionSettings, ObjectNode objectNode,
                                           JsonNode propertyValueHolder, String propertyName) throws MicrosoftDataEncryptionException {
        byte[] cipherTextWithTypeMarker;
        if (propertyName.equals(Constants.PROPERTY_NAME_ID)) {
            if (propertyValueHolder.getNodeType() != JsonNodeType.STRING) {
                throw new IllegalArgumentException("Unsupported argument type. The value to escape has to be string " +
                    "type. Please refer to https://aka.ms/CosmosClientEncryption for more details.");
            }
        }
        Pair<TypeMarker, byte[]> typeMarkerPair = toByteArray(propertyValueHolder);
        cipherTextWithTypeMarker = encryptWithTypeMarker(encryptionSettings, typeMarkerPair.getLeft(),
            typeMarkerPair.getRight());

        if (propertyName.equals(Constants.PROPERTY_NAME_ID)) {
            // case: id does not support '/','\','?','#'. Convert Base64 string to Uri safe string
            String base64UriSafeString =  convertToBase64UriSafeString(cipherTextWithTypeMarker);
            if (objectNode != null && !objectNode.isNull()) {
                objectNode.put(propertyName, base64UriSafeString);
            }
            return base64UriSafeString.getBytes(StandardCharsets.UTF_8);
        }

        if (objectNode != null && !objectNode.isNull()) {
            objectNode.put(propertyName, cipherTextWithTypeMarker);
        }
        return cipherTextWithTypeMarker;
    }

    public Mono<Pair<byte[], JsonNode>> decrypt(byte[] input, CosmosItemSerializer itemSerializer) {
        if (LOGGER.isDebugEnabled()) {
            LOGGER.debug("Encrypting byte[] of size [{}] on thread [{}]",
                input == null ? null : input.length,
                Thread.currentThread().getName());
        }

        if (input == null || input.length == 0) {
            return Mono.empty();
        }

        ObjectNode itemJObj = Utils.parse(input, ObjectNode.class, CosmosItemSerializer.DEFAULT_SERIALIZER);
        return decrypt(itemJObj, itemSerializer);
    }

    public Mono<Pair<byte[], JsonNode>> decrypt(JsonNode itemJObj, CosmosItemSerializer itemSerializer) {
        return decryptJsonNode(itemJObj).map(decryptedObjectNode -> Pair.of(
            EncryptionUtils.serializeJsonToByteArray(itemSerializer, decryptedObjectNode),
            decryptedObjectNode));
    }

    public Mono<JsonNode> decryptJsonNode(JsonNode itemJObj) {
        assert (itemJObj != null);
        if (itemJObj.isValueNode()) {
            return Mono.just(itemJObj);
        }
        return initEncryptionSettingsIfNotInitializedAsync().then(Mono.defer(() -> {
            for (ClientEncryptionIncludedPath includedPath : this.clientEncryptionPolicy.getIncludedPaths()) {
                if (StringUtils.isEmpty(includedPath.getPath()) || includedPath.getPath().charAt(0) != '/' || includedPath.getPath().lastIndexOf('/') != 0) {
                    return Mono.error(new IllegalArgumentException("Invalid encryption path: " + includedPath.getPath()));
                }
            }
            List<Mono<Void>> encryptionMonoList = new ArrayList<>();
            for (ClientEncryptionIncludedPath includedPath : this.clientEncryptionPolicy.getIncludedPaths()) {
                String propertyName = includedPath.getPath().substring(1);
                // TODO: moderakh should support JPath
                JsonNode propertyValueHolder = itemJObj.get(propertyName);

                // Even null in the JSON is a JToken with Type Null, this null check is just a sanity check
                if (propertyValueHolder != null && !propertyValueHolder.isNull()) {
                    Mono<Void> voidMono = this.encryptionSettings.getEncryptionSettingForPropertyAsync(propertyName,
                        this).flatMap(settings -> {
                        try {
                            decryptAndSerializeProperty(settings, itemJObj, propertyValueHolder, propertyName);
                        } catch (MicrosoftDataEncryptionException | JsonProcessingException ex) {
                            return Mono.error(ex);
                        } catch (IOException e) {
                            e.printStackTrace();
                        }
                        return Mono.empty();
                    });
                    encryptionMonoList.add(voidMono);
                }
            }
            Mono<List<Void>> listMono = Flux.mergeSequential(encryptionMonoList).collectList();
            return listMono.map(aVoid -> itemJObj);
        }));
    }

    public void decryptAndSerializeProperty(EncryptionSettings encryptionSettings, JsonNode objectNode,
                                            JsonNode propertyValueHolder, String propertyName) throws MicrosoftDataEncryptionException, IOException {

        if (propertyValueHolder.isObject()) {
            for (Iterator<Map.Entry<String, JsonNode>> it = propertyValueHolder.fields(); it.hasNext(); ) {
                Map.Entry<String, JsonNode> child = it.next();
                if (child.getValue().isObject() || child.getValue().isArray()) {
                    decryptAndSerializeProperty(encryptionSettings, (ObjectNode) propertyValueHolder,
                        child.getValue(), propertyName);
                } else if (!child.getValue().isNull()) {
                    decryptAndSerializeValue(encryptionSettings, (ObjectNode) propertyValueHolder, child.getValue(),
                        child.getKey());
                }
            }
        } else if (propertyValueHolder.isArray()) {
            decryptArray(encryptionSettings, (ArrayNode) propertyValueHolder, propertyName);
        } else {
            decryptAndSerializeValue(encryptionSettings, (ObjectNode) objectNode, propertyValueHolder, propertyName);
        }
    }

    private void decryptArray(EncryptionSettings encryptionSettings, ArrayNode arrayNode,
                              String propertyName) throws MicrosoftDataEncryptionException, IOException {
        if (this.mixedArrayEncryptionEnabled) {
            decryptMixedArray(encryptionSettings, arrayNode, propertyName);
        } else {
            decryptLegacyArray(encryptionSettings, arrayNode, propertyName);
        }
    }

    private void decryptMixedArray(EncryptionSettings encryptionSettings, ArrayNode arrayNode,
                                   String propertyName) throws MicrosoftDataEncryptionException, IOException {
        List<JsonNode> decryptedArray = new ArrayList<>();
        int index = 0;
        for (Iterator<JsonNode> arrayIterator = arrayNode.elements(); arrayIterator.hasNext(); index++) {
            JsonNode nodeInArray = arrayIterator.next();
            if (nodeInArray.isObject() || nodeInArray.isArray()) {
                decryptAndSerializeProperty(encryptionSettings, (ObjectNode) null, nodeInArray, propertyName);
                decryptedArray.add(nodeInArray);
            } else if (!nodeInArray.isNull()) {
                decryptedArray.add(decryptArrayValue(encryptionSettings, nodeInArray, propertyName, index));
            } else {
                decryptedArray.add(nodeInArray);
            }
        }
        arrayNode.removeAll();
        for (JsonNode decryptedValue : decryptedArray) {
            arrayNode.add(decryptedValue);
        }
    }

    private void decryptLegacyArray(EncryptionSettings encryptionSettings, ArrayNode arrayNode,
                                    String propertyName) throws MicrosoftDataEncryptionException, IOException {
        Iterator<JsonNode> checkArrayIterator = arrayNode.elements();
        boolean hasElements = checkArrayIterator.hasNext();
        if (hasElements) {
            JsonNode nextNode = checkArrayIterator.next();
            hasElements &= nextNode.isObject() || nextNode.isArray();
        }
        if (hasElements) {
            for (Iterator<JsonNode> arrayIterator = arrayNode.elements(); arrayIterator.hasNext(); ) {
                JsonNode nodeInArray = arrayIterator.next();
                if (nodeInArray.isArray()) {
                    decryptAndSerializeProperty(encryptionSettings, (ObjectNode) null, nodeInArray, StringUtils.EMPTY);
                } else {
                    for (Iterator<Map.Entry<String, JsonNode>> it = nodeInArray.fields(); it.hasNext(); ) {
                        Map.Entry<String, JsonNode> child = it.next();
                        if (child.getValue().isObject() || child.getValue().isArray()) {
                            decryptAndSerializeProperty(encryptionSettings, (ObjectNode) nodeInArray,
                                child.getValue(), propertyName);
                        } else if (!child.getValue().isNull()) {
                            decryptAndSerializeValue(encryptionSettings, (ObjectNode) nodeInArray, child.getValue(),
                                child.getKey());
                        }
                    }
                }
            }
        } else {
            List<JsonNode> decryptedArray = new ArrayList<>();
            int index = 0;
            for (Iterator<JsonNode> it = arrayNode.elements(); it.hasNext(); index++) {
                decryptedArray.add(decryptArrayValue(encryptionSettings, it.next(), propertyName, index));
            }
            arrayNode.removeAll();
            for (JsonNode decryptedValue : decryptedArray) {
                arrayNode.add(decryptedValue);
            }
        }
    }

    private JsonNode decryptArrayValue(EncryptionSettings encryptionSettings, JsonNode nodeInArray,
                                       String propertyName, int index) {
        try {
            return decryptAndSerializeValue(encryptionSettings, null, nodeInArray, StringUtils.EMPTY);
        } catch (MicrosoftDataEncryptionException | IOException | IllegalArgumentException ex) {
            throw new IllegalStateException("Unable to decrypt array element at index " + index
                + " in encrypted property '/" + propertyName + "'. For confirmed legacy mixed arrays, migrate "
                + "the item or temporarily set "
                + "-D" + EncryptionConfigs.MIXED_ARRAYS_ENABLED + "=false or "
                + EncryptionConfigs.MIXED_ARRAYS_ENABLED_VARIABLE + "=false before creating clients. "
                + "Opt-out restores legacy reads/writes and may leave scalars unencrypted. "
                + "Check the cause for key or ciphertext errors.", ex);
        }
    }

    public JsonNode decryptAndSerializeValue(EncryptionSettings encryptionSettings, ObjectNode objectNode,
                                             JsonNode propertyValueHolder, String propertyName) throws MicrosoftDataEncryptionException, IOException {
        byte[] cipherTextWithTypeMarker;
        if (propertyName.equals(Constants.PROPERTY_NAME_ID)) {
            if (propertyValueHolder.getNodeType() == JsonNodeType.NULL) {
                return null;
            }
            if (!propertyValueHolder.isTextual()) {
                throw new IllegalArgumentException("Expected an encrypted string value for property '"
                    + propertyName + "'.");
            }
            cipherTextWithTypeMarker = convertFromBase64UriSafeString(propertyValueHolder.asText());
        } else {
            cipherTextWithTypeMarker = propertyValueHolder.binaryValue();
        }
        // A valid value carries a type marker followed by at least one byte of ciphertext.
        if (cipherTextWithTypeMarker == null || cipherTextWithTypeMarker.length < 2) {
            throw new IllegalArgumentException("Expected a non-empty ciphertext value for property '"
                + propertyName + "'.");
        }
        byte marker = cipherTextWithTypeMarker[0];
        TypeMarker typeMarker = TypeMarker.valueOf(marker)
            .filter(candidate -> candidate != TypeMarker.NULL)
            .orElseThrow(() -> new IllegalArgumentException("Unsupported type marker "
                + (marker & 0xFF) + " for encrypted property '" + propertyName + "'."));
        byte[] cipherText = Arrays.copyOfRange(cipherTextWithTypeMarker, 1, cipherTextWithTypeMarker.length);
        byte[] plainText = encryptionSettings.isAuthenticateTypeMarker()
            ? encryptionSettings.getAeadAes256CbcHmac256EncryptionAlgorithm().decrypt(cipherText, marker)
            : encryptionSettings.getAeadAes256CbcHmac256EncryptionAlgorithm().decrypt(cipherText);
        JsonNode decryptedValue = toJsonNode(plainText, typeMarker);
        if (objectNode != null && !objectNode.isNull()) {
            objectNode.set(propertyName, decryptedValue);
        }
        return decryptedValue;
    }

    public static Pair<TypeMarker, byte[]> toByteArray(JsonNode jsonNode) {
        try {
            SqlSerializerFactory sqlSerializerFactory = new SqlSerializerFactory();
            switch (jsonNode.getNodeType()) {
                case BOOLEAN:
                    return Pair.of(TypeMarker.BOOLEAN,
                        sqlSerializerFactory.getDefaultSerializer(Boolean.class).serialize(jsonNode.asBoolean()));
                case NUMBER:
                    if (jsonNode.isInt() || jsonNode.isLong()) {
                        return Pair.of(TypeMarker.LONG,
                            sqlSerializerFactory.getDefaultSerializer(Long.class).serialize(jsonNode.asLong()));
                    } else if (jsonNode.isFloat() || jsonNode.isDouble()) {
                        return Pair.of(TypeMarker.DOUBLE,
                            sqlSerializerFactory.getDefaultSerializer(Double.class).serialize(jsonNode.asDouble()));
                    }
                    break;
                case STRING:
                    return Pair.of(TypeMarker.STRING,
                        SqlSerializerFactory.getOrCreate("varchar", -1, 0, 0, StandardCharsets.UTF_8.toString()).serialize(jsonNode.asText()));
            }
        } catch (MicrosoftDataEncryptionException ex) {
            throw BridgeInternal.createCosmosException("Unable to convert JSON to byte[]", ex, null, 0, null);
        }
        throw BridgeInternal.createCosmosException(0,
            "Invalid or Unsupported Data Type Passed " + jsonNode.getNodeType());
    }

    public static JsonNode toJsonNode(byte[] serializedBytes, TypeMarker typeMarker) {
        try {
            SqlSerializerFactory sqlSerializerFactory = new SqlSerializerFactory();
            switch (typeMarker) {
                case BOOLEAN:
                    requireSerializedWidth(serializedBytes, sqlSerializerFactory, Boolean.class, Boolean.FALSE, typeMarker);
                    return BooleanNode.valueOf((boolean) sqlSerializerFactory.getDefaultSerializer(Boolean.class).deserialize(serializedBytes));
                case LONG:
                    requireSerializedWidth(serializedBytes, sqlSerializerFactory, Long.class, 0L, typeMarker);
                    return LongNode.valueOf((long) sqlSerializerFactory.getDefaultSerializer(Long.class).deserialize(serializedBytes));
                case DOUBLE:
                    requireSerializedWidth(serializedBytes, sqlSerializerFactory, Double.class, 0d, typeMarker);
                    return DoubleNode.valueOf((double) sqlSerializerFactory.getDefaultSerializer(Double.class).deserialize(serializedBytes));
                case STRING:
                    return TextNode.valueOf((String) SqlSerializerFactory.getOrCreate("varchar",
                        -1, 0, 0, StandardCharsets.UTF_8.toString()).deserialize(serializedBytes));
            }
        } catch (MicrosoftDataEncryptionException ex) {
            throw BridgeInternal.createCosmosException("Unable to convert byte[] to JSON", ex, null, 0, null);
        }
        throw BridgeInternal.createCosmosException(0, "Invalid or Unsupported Data Type Passed " + typeMarker);
    }

    // Fixed-width scalars must decode from exactly the width their serializer produces.
    private static void requireSerializedWidth(byte[] serializedBytes, SqlSerializerFactory sqlSerializerFactory,
                                               Class<?> clazz, Object sample, TypeMarker typeMarker)
        throws MicrosoftDataEncryptionException {
        int expectedWidth = sqlSerializerFactory.getDefaultSerializer(clazz).serialize(sample).length;
        if (serializedBytes == null || serializedBytes.length != expectedWidth) {
            throw new IllegalArgumentException("Decrypted value has an invalid length for type " + typeMarker + ".");
        }
    }

    private String convertToBase64UriSafeString(byte[] bytesToProcess) {
        // Base 64 Encoding with URL and Filename Safe Alphabet  https://datatracker.ietf.org/doc/html/rfc4648#section-5
        // https://docs.microsoft.com/en-us/azure/cosmos-db/concepts-limits#per-item-limits, due to base64 conversion and encryption
        // the permissible size of the property will further reduce.
        return Base64.getUrlEncoder().encodeToString(bytesToProcess);
    }

    private byte[] convertFromBase64UriSafeString(String base64UriSafeString) {
        return Base64.getUrlDecoder().decode(base64UriSafeString);
    }

    public enum TypeMarker {
        NULL(1), // not used
        BOOLEAN(2),
        DOUBLE(3),
        LONG(4),
        STRING(5);
        private final int value;

        public static Optional<TypeMarker> valueOf(int value) {
            return Arrays.stream(values())
                .filter(legNo -> legNo.value == value)
                .findFirst();
        }

        TypeMarker(int value) {
            this.value = value;
        }

        public int getValue() {
            return value;
        }
    }

    public String getContainerRid() {
        return containerRid;
    }
    public AtomicBoolean getIsEncryptionSettingsInitDone(){
        return this.isEncryptionSettingsInitDone;
    }

    EncryptionKeyStoreProviderImpl getEncryptionKeyStoreProviderImpl() {
        return encryptionKeyStoreProviderImpl;
    }
}
