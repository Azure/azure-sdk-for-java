// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.security.keyvault.keys.cryptography;

import com.azure.core.http.HttpClient;
import com.azure.core.test.TestMode;
import com.azure.core.util.BinaryData;
import com.azure.core.util.logging.ClientLogger;
import com.azure.core.util.logging.LogLevel;
import com.azure.security.keyvault.keys.KeyClient;
import com.azure.security.keyvault.keys.KeyClientTestBase;
import com.azure.security.keyvault.keys.cryptography.models.DecryptResult;
import com.azure.security.keyvault.keys.cryptography.models.EncryptParameters;
import com.azure.security.keyvault.keys.cryptography.models.EncryptResult;
import com.azure.security.keyvault.keys.cryptography.models.EncryptionAlgorithm;
import com.azure.security.keyvault.keys.cryptography.models.KeyWrapAlgorithm;
import com.azure.security.keyvault.keys.cryptography.models.SecureKeyWrapAlgorithm;
import com.azure.security.keyvault.keys.cryptography.models.SecureUnwrapResult;
import com.azure.security.keyvault.keys.cryptography.models.SecureWrapResult;
import com.azure.security.keyvault.keys.cryptography.models.SignResult;
import com.azure.security.keyvault.keys.cryptography.models.SignatureAlgorithm;
import com.azure.security.keyvault.keys.cryptography.models.UnwrapResult;
import com.azure.security.keyvault.keys.cryptography.models.VerifyResult;
import com.azure.security.keyvault.keys.cryptography.models.WrapResult;
import com.azure.security.keyvault.keys.models.CreateEcKeyOptions;
import com.azure.security.keyvault.keys.models.CreateRsaKeyOptions;
import com.azure.security.keyvault.keys.models.JsonWebKey;
import com.azure.security.keyvault.keys.models.KeyCurveName;
import com.azure.security.keyvault.keys.models.KeyOperation;
import com.azure.security.keyvault.keys.models.KeyReleasePolicy;
import com.azure.security.keyvault.keys.models.KeyVaultKey;
import com.azure.security.keyvault.keys.models.KeyVaultKeyIdentifier;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.security.InvalidAlgorithmParameterException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.Provider;
import java.security.Security;
import java.security.spec.ECGenParameterSpec;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static com.azure.security.keyvault.keys.TestUtils.buildSyncAssertingClient;
import static com.azure.security.keyvault.keys.TestUtils.getOptionalFixtureEndpoint;
import static com.azure.security.keyvault.keys.cryptography.TestHelper.DISPLAY_NAME_WITH_ARGUMENTS;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

public class CryptographyClientTest extends CryptographyClientTestBase {
    private static final ClientLogger LOGGER = new ClientLogger(CryptographyClientTest.class);

    private KeyClient client;

    @Override
    protected void beforeTest() {
        beforeTestSetup();
    }

    private void initializeKeyClient(HttpClient httpClient) {
        client = getKeyClientBuilder(
            buildSyncAssertingClient(
                interceptorManager.isPlaybackMode() ? interceptorManager.getPlaybackClient() : httpClient),
            getEndpoint(), null).buildClient();
    }

    CryptographyClient initializeCryptographyClient(String keyId, HttpClient httpClient,
        CryptographyServiceVersion serviceVersion) {
        return getCryptographyClientBuilder(
            buildSyncAssertingClient(
                interceptorManager.isPlaybackMode() ? interceptorManager.getPlaybackClient() : httpClient),
            serviceVersion).keyIdentifier(keyId).disableKeyCaching().buildClient();
    }

    @ParameterizedTest(name = DISPLAY_NAME_WITH_ARGUMENTS)
    @MethodSource("com.azure.security.keyvault.keys.cryptography.TestHelper#getTestParameters")
    public void encryptDecryptRsa(HttpClient httpClient, CryptographyServiceVersion serviceVersion) throws Exception {
        initializeKeyClient(httpClient);

        encryptDecryptRsaRunner(keyPair -> {
            JsonWebKey key = JsonWebKey.fromRsa(keyPair);
            String keyName = testResourceNamer.randomName("testRsaKey", 20);
            KeyVaultKey importedKey = client.importKey(keyName, key);
            CryptographyClient cryptoClient
                = initializeCryptographyClient(importedKey.getId(), httpClient, serviceVersion);

            List<EncryptionAlgorithm> algorithms = Arrays.asList(EncryptionAlgorithm.RSA1_5,
                EncryptionAlgorithm.RSA_OAEP, EncryptionAlgorithm.RSA_OAEP_256);

            for (EncryptionAlgorithm algorithm : algorithms) {
                // Test variables
                byte[] plaintext = new byte[100];

                new Random(0x1234567L).nextBytes(plaintext);

                EncryptResult encryptResult = cryptoClient.encrypt(algorithm, plaintext);

                assertEquals(encryptResult.getAlgorithm(), algorithm);
                assertNotNull(encryptResult.getCipherText());

                String keyId = encryptResult.getKeyId();

                assertNotNull(keyId);

                // Ensure the keyId includes the key version
                assertNotNull(new KeyVaultKeyIdentifier(keyId).getVersion(), "keyId does not contain key version.");

                DecryptResult decryptResult = cryptoClient.decrypt(algorithm, encryptResult.getCipherText());

                assertArrayEquals(decryptResult.getPlainText(), plaintext);
            }
        });
    }

    @Test
    public void encryptDecryptRsaLocal() throws Exception {
        encryptDecryptRsaRunner(keyPair -> {
            JsonWebKey key = JsonWebKey.fromRsa(keyPair, Arrays.asList(KeyOperation.ENCRYPT, KeyOperation.DECRYPT));
            CryptographyClient cryptoClient = initializeCryptographyClient(key);
            List<EncryptionAlgorithm> algorithms
                = Arrays.asList(EncryptionAlgorithm.RSA1_5, EncryptionAlgorithm.RSA_OAEP);

            for (EncryptionAlgorithm algorithm : algorithms) {
                // Test variables
                byte[] plainText = new byte[100];

                new Random(0x1234567L).nextBytes(plainText);

                EncryptResult encryptResult = cryptoClient.encrypt(algorithm, plainText);
                DecryptResult decryptResult = cryptoClient.decrypt(algorithm, encryptResult.getCipherText());

                assertArrayEquals(decryptResult.getPlainText(), plainText);
            }
        });
    }

    @ParameterizedTest(name = DISPLAY_NAME_WITH_ARGUMENTS)
    @MethodSource("com.azure.security.keyvault.keys.cryptography.TestHelper#getTestParameters")
    public void wrapUnwrapRsa(HttpClient httpClient, CryptographyServiceVersion serviceVersion) throws Exception {
        initializeKeyClient(httpClient);

        encryptDecryptRsaRunner(keyPair -> {
            JsonWebKey key = JsonWebKey.fromRsa(keyPair);
            String keyName = testResourceNamer.randomName("testRsaKeyWrapUnwrap", 25);
            KeyVaultKey importedKey = client.importKey(keyName, key);
            CryptographyClient cryptoClient
                = initializeCryptographyClient(importedKey.getId(), httpClient, serviceVersion);
            List<KeyWrapAlgorithm> algorithms
                = Arrays.asList(KeyWrapAlgorithm.RSA1_5, KeyWrapAlgorithm.RSA_OAEP, KeyWrapAlgorithm.RSA_OAEP_256);

            for (KeyWrapAlgorithm algorithm : algorithms) {
                // Test variables
                byte[] plaintext = new byte[100];

                new Random(0x1234567L).nextBytes(plaintext);

                WrapResult wrapResult = cryptoClient.wrapKey(algorithm, plaintext);

                assertEquals(wrapResult.getAlgorithm(), algorithm);
                assertNotNull(wrapResult.getEncryptedKey());

                String keyId = wrapResult.getKeyId();

                assertNotNull(keyId);

                // Ensure the keyId includes the key version
                assertNotNull(new KeyVaultKeyIdentifier(keyId).getVersion(), "keyId does not contain key version.");

                UnwrapResult unwrapResult = cryptoClient.unwrapKey(algorithm, wrapResult.getEncryptedKey());

                assertArrayEquals(unwrapResult.getKey(), plaintext);
            }
        });
    }

    @Test
    public void wrapUnwrapRsaLocal() throws Exception {
        encryptDecryptRsaRunner(keyPair -> {
            JsonWebKey key = JsonWebKey.fromRsa(keyPair, Arrays.asList(KeyOperation.WRAP_KEY, KeyOperation.UNWRAP_KEY));
            CryptographyClient cryptoClient = initializeCryptographyClient(key);
            List<KeyWrapAlgorithm> algorithms = Arrays.asList(KeyWrapAlgorithm.RSA1_5, KeyWrapAlgorithm.RSA_OAEP);

            for (KeyWrapAlgorithm algorithm : algorithms) {
                // Test variables
                byte[] plainText = new byte[100];

                new Random(0x1234567L).nextBytes(plainText);

                WrapResult wrapResult = cryptoClient.wrapKey(algorithm, plainText);
                UnwrapResult unwrapResult = cryptoClient.unwrapKey(algorithm, wrapResult.getEncryptedKey());

                assertArrayEquals(unwrapResult.getKey(), plainText);
            }
        });
    }

    @ParameterizedTest(name = DISPLAY_NAME_WITH_ARGUMENTS)
    @MethodSource("com.azure.security.keyvault.keys.cryptography.TestHelper#getTestParameters")
    public void secureWrapUnwrap(HttpClient httpClient, CryptographyServiceVersion serviceVersion) {
        boolean attestationConfigured = getTestMode() == TestMode.PLAYBACK
            || getOptionalFixtureEndpoint("AZURE_KEYVAULT_ATTESTATION_URL", null) != null;

        Assumptions.assumeTrue(runManagedHsmTest && attestationConfigured);
        Assumptions.assumeTrue(serviceVersion.ordinal() >= CryptographyServiceVersion.V2026_04_01.ordinal(),
            "Secure wrap and unwrap require service version 2026-04-01 or newer.");

        initializeKeyClient(httpClient);

        String attestationUrl = getOptionalFixtureEndpoint("AZURE_KEYVAULT_ATTESTATION_URL", "https://localhost:8080");
        String releasePolicyContents = "{" + "\"anyOf\": [" + "{" + "\"allOf\": [" + "{" + "\"claim\": \"sdk-test\","
            + "\"equals\": \"true\"" + "}" + "]," + "\"authority\": \"" + attestationUrl + "\"" + "}" + "],"
            + "\"version\": \"1.0.0\"" + "}";

        // Secure wrap/unwrap keys must be HSM-backed and created with the secure wrap/unwrap operations and a release
        // policy that governs which target environments (TEEs) the wrapping key may be released into.
        String keyName = testResourceNamer.randomName("secureWrapKey", 25);
        CreateRsaKeyOptions createRsaKeyOptions = new CreateRsaKeyOptions(keyName).setKeySize(2048)
            .setHardwareProtected(true)
            .setKeyOperations(KeyOperation.fromString("secureWrapKey"), KeyOperation.fromString("secureUnwrapKey"))
            .setReleasePolicy(new KeyReleasePolicy(BinaryData.fromString(releasePolicyContents)));

        KeyVaultKey wrappingKey = client.createRsaKey(createRsaKeyOptions);

        // Secure wrap is remote-only, so bind a remote crypto client to the wrapping key.
        CryptographyClient cryptoClient = initializeCryptographyClient(wrappingKey.getId(), httpClient, serviceVersion);

        // Securely wrap a key generated inside the HSM trusted execution environment.
        SecureWrapResult wrapResult = cryptoClient.secureWrapKey(SecureKeyWrapAlgorithm.RSA_OAEP_256);

        assertEquals(SecureKeyWrapAlgorithm.RSA_OAEP_256, wrapResult.getAlgorithm());
        assertNotNull(wrapResult.getEncryptedKey());
        assertEquals(wrappingKey.getId(), wrapResult.getKeyId());

        // Secure unwrap releases the wrapped key into a target TEE proven by a Microsoft Azure Attestation (MAA) token.
        String targetAttestationToken = "testAttestationToken";

        if (getTestMode() != TestMode.PLAYBACK) {
            if (!attestationUrl.endsWith("/")) {
                attestationUrl = attestationUrl + "/";
            }

            targetAttestationToken = KeyClientTestBase.getAttestationToken(attestationUrl + "generate-test-token");
        }

        SecureUnwrapResult unwrapResult = cryptoClient.secureUnwrapKey(SecureKeyWrapAlgorithm.RSA_OAEP_256,
            wrapResult.getEncryptedKey(), targetAttestationToken);

        assertEquals(SecureKeyWrapAlgorithm.RSA_OAEP_256, unwrapResult.getAlgorithm());
        assertNotNull(unwrapResult.getKey());
        assertEquals(wrappingKey.getId(), unwrapResult.getKeyId());
    }

    @ParameterizedTest(name = DISPLAY_NAME_WITH_ARGUMENTS)
    @MethodSource("com.azure.security.keyvault.keys.cryptography.TestHelper#getTestParameters")
    public void signVerifyEc(HttpClient httpClient, CryptographyServiceVersion serviceVersion) {
        initializeKeyClient(httpClient);

        signVerifyEcRunner(signVerifyEcData -> {
            KeyCurveName curve = signVerifyEcData.getCurve();
            Map<KeyCurveName, SignatureAlgorithm> curveToSignature = signVerifyEcData.getCurveToSignature();
            Map<KeyCurveName, String> messageDigestAlgorithm = signVerifyEcData.getMessageDigestAlgorithm();
            String keyName = testResourceNamer.randomName("testEcKey" + curve.toString(), 20);
            CreateEcKeyOptions createEcKeyOptions
                = new CreateEcKeyOptions(keyName).setKeyOperations(KeyOperation.SIGN, KeyOperation.VERIFY)
                    .setCurveName(curve);
            KeyVaultKey keyVaultKey = client.createEcKey(createEcKeyOptions);
            CryptographyClient cryptographyClient
                = initializeCryptographyClient(keyVaultKey.getId(), httpClient, serviceVersion);

            try {
                byte[] data = new byte[100];

                new Random(0x1234567L).nextBytes(data);

                MessageDigest md = MessageDigest.getInstance(messageDigestAlgorithm.get(curve));

                md.update(data);

                byte[] digest = md.digest();

                SignResult signResult = cryptographyClient.sign(curveToSignature.get(curve), digest);

                assertEquals(signResult.getAlgorithm(), curveToSignature.get(curve));
                assertNotNull(signResult.getSignature());

                String keyId = signResult.getKeyId();

                assertNotNull(keyId);

                // Ensure the keyId includes the key version
                assertNotNull(new KeyVaultKeyIdentifier(keyId).getVersion(), "keyId does not contain key version.");

                Boolean verifyStatus
                    = cryptographyClient.verify(curveToSignature.get(curve), digest, signResult.getSignature())
                        .isValid();

                assertTrue(verifyStatus);
            } catch (NoSuchAlgorithmException e) {
                fail(e);
            }
        });
    }

    @ParameterizedTest(name = DISPLAY_NAME_WITH_ARGUMENTS)
    @MethodSource("com.azure.security.keyvault.keys.cryptography.TestHelper#getTestParameters")
    public void signDataVerifyEc(HttpClient httpClient, CryptographyServiceVersion serviceVersion) {
        initializeKeyClient(httpClient);

        signVerifyEcRunner(signVerifyEcData -> {
            KeyCurveName curve = signVerifyEcData.getCurve();
            Map<KeyCurveName, SignatureAlgorithm> curveToSignature = signVerifyEcData.getCurveToSignature();
            String keyName = testResourceNamer.randomName("testEcKey" + curve.toString(), 20);
            CreateEcKeyOptions createEcKeyOptions
                = new CreateEcKeyOptions(keyName).setKeyOperations(KeyOperation.SIGN, KeyOperation.VERIFY)
                    .setCurveName(curve);
            KeyVaultKey keyVaultKey = client.createEcKey(createEcKeyOptions);
            CryptographyClient cryptographyClient
                = initializeCryptographyClient(keyVaultKey.getId(), httpClient, serviceVersion);

            byte[] plaintext = new byte[100];

            new Random(0x1234567L).nextBytes(plaintext);

            SignResult signResult = cryptographyClient.signData(curveToSignature.get(curve), plaintext);

            assertEquals(signResult.getAlgorithm(), curveToSignature.get(curve));
            assertNotNull(signResult.getSignature());

            String keyId = signResult.getKeyId();

            assertNotNull(keyId);

            // Ensure the keyId includes the key version
            assertNotNull(new KeyVaultKeyIdentifier(keyId).getVersion(), "keyId does not contain key version.");

            Boolean verifyStatus
                = cryptographyClient.verifyData(curveToSignature.get(curve), plaintext, signResult.getSignature())
                    .isValid();

            assertTrue(verifyStatus);
        });
    }

    @ParameterizedTest(name = DISPLAY_NAME_WITH_ARGUMENTS)
    @MethodSource("com.azure.security.keyvault.keys.cryptography.TestHelper#getTestParameters")
    public void signVerifyRsa(HttpClient httpClient, CryptographyServiceVersion serviceVersion) throws Exception {
        initializeKeyClient(httpClient);

        encryptDecryptRsaRunner(keyPair -> {
            JsonWebKey key = JsonWebKey.fromRsa(keyPair);
            String keyName = testResourceNamer.randomName("testRsaKeySignVerify", 25);
            KeyVaultKey importedKey = client.importKey(keyName, key);
            CryptographyClient cryptoClient
                = initializeCryptographyClient(importedKey.getId(), httpClient, serviceVersion);
            List<SignatureAlgorithm> algorithms
                = Arrays.asList(SignatureAlgorithm.RS256, SignatureAlgorithm.RS384, SignatureAlgorithm.RS512);

            Map<SignatureAlgorithm, String> messageDigestAlgorithm = new HashMap<>();

            messageDigestAlgorithm.put(SignatureAlgorithm.RS256, "SHA-256");
            messageDigestAlgorithm.put(SignatureAlgorithm.RS384, "SHA-384");
            messageDigestAlgorithm.put(SignatureAlgorithm.RS512, "SHA-512");

            for (SignatureAlgorithm algorithm : algorithms) {
                try {
                    byte[] data = new byte[100];

                    new Random(0x1234567L).nextBytes(data);

                    MessageDigest md = MessageDigest.getInstance(messageDigestAlgorithm.get(algorithm));

                    md.update(data);

                    byte[] digest = md.digest();

                    SignResult signResult = cryptoClient.sign(algorithm, digest);

                    assertEquals(signResult.getAlgorithm(), algorithm);
                    assertNotNull(signResult.getSignature());

                    String keyId = signResult.getKeyId();

                    assertNotNull(keyId);

                    // Ensure the keyId includes the key version
                    assertNotNull(new KeyVaultKeyIdentifier(keyId).getVersion(), "keyId does not contain key version.");

                    VerifyResult verifyResult = cryptoClient.verify(algorithm, digest, signResult.getSignature());

                    assertTrue(verifyResult.isValid());
                } catch (NoSuchAlgorithmException e) {
                    fail(e);
                }
            }
        });
    }

    @ParameterizedTest(name = DISPLAY_NAME_WITH_ARGUMENTS)
    @MethodSource("com.azure.security.keyvault.keys.cryptography.TestHelper#getTestParameters")
    public void signDataVerifyRsa(HttpClient httpClient, CryptographyServiceVersion serviceVersion) throws Exception {
        initializeKeyClient(httpClient);

        encryptDecryptRsaRunner(keyPair -> {
            JsonWebKey key = JsonWebKey.fromRsa(keyPair);
            String keyName = testResourceNamer.randomName("testRsaKeySignVerify", 25);
            KeyVaultKey importedKey = client.importKey(keyName, key);
            CryptographyClient cryptoClient
                = initializeCryptographyClient(importedKey.getId(), httpClient, serviceVersion);
            List<SignatureAlgorithm> algorithms
                = Arrays.asList(SignatureAlgorithm.RS256, SignatureAlgorithm.RS384, SignatureAlgorithm.RS512);

            for (SignatureAlgorithm algorithm : algorithms) {
                byte[] plaintext = new byte[100];

                new Random(0x1234567L).nextBytes(plaintext);

                SignResult signResult = cryptoClient.signData(algorithm, plaintext);

                assertEquals(signResult.getAlgorithm(), algorithm);
                assertNotNull(signResult.getSignature());

                String keyId = signResult.getKeyId();

                assertNotNull(keyId);

                // Ensure the keyId includes the key version
                assertNotNull(new KeyVaultKeyIdentifier(keyId).getVersion(), "keyId does not contain key version.");

                VerifyResult verifyResult = cryptoClient.verifyData(algorithm, plaintext, signResult.getSignature());

                assertTrue(verifyResult.isValid());
            }
        });
    }

    @Test
    public void signDataVerifyEcLocal() {
        signVerifyEcRunner(signVerifyEcData -> {
            KeyPair keyPair;
            Provider provider = null;

            try {
                String algorithmName = "EC";
                Provider[] providers = Security.getProviders();

                for (Provider currentProvider : providers) {
                    if (currentProvider.containsValue(algorithmName)) {
                        provider = currentProvider;

                        break;
                    }
                }

                if (provider == null) {
                    for (Provider currentProvider : providers) {
                        System.out.println(currentProvider.getName());
                    }

                    fail(String.format("No suitable security provider for algorithm %s was found.", algorithmName));
                }

                final KeyPairGenerator generator = KeyPairGenerator.getInstance(algorithmName, provider);
                ECGenParameterSpec spec
                    = new ECGenParameterSpec(signVerifyEcData.getCurveToSpec().get(signVerifyEcData.getCurve()));

                generator.initialize(spec);

                keyPair = generator.generateKeyPair();
            } catch (InvalidAlgorithmParameterException | NoSuchAlgorithmException e) {
                // Could not generate a KeyPair from the given JsonWebKey.
                // It's likely this happened for key curve secp256k1, which is not supported on Java 16+.
                LOGGER.log(LogLevel.VERBOSE, () -> "Failed to generate key pair from JsonWebKey.", e);

                return;
            }

            JsonWebKey jsonWebKey
                = JsonWebKey.fromEc(keyPair, provider, Arrays.asList(KeyOperation.SIGN, KeyOperation.VERIFY));
            KeyCurveName curve = signVerifyEcData.getCurve();
            Map<KeyCurveName, SignatureAlgorithm> curveToSignature = signVerifyEcData.getCurveToSignature();
            CryptographyClient cryptographyClient = initializeCryptographyClient(jsonWebKey);

            byte[] plainText = new byte[100];

            new Random(0x1234567L).nextBytes(plainText);

            SignResult signResult = cryptographyClient.signData(curveToSignature.get(curve), plainText);
            VerifyResult verifyResult
                = cryptographyClient.verifyData(curveToSignature.get(curve), plainText, signResult.getSignature());

            assertTrue(verifyResult.isValid());
        });
    }

    @Test
    public void encryptDecryptAes128CbcLocal() throws NoSuchAlgorithmException {
        byte[] plaintext = "My16BitPlaintext".getBytes();
        byte[] iv = "My16BytesTestIv.".getBytes();
        EncryptParameters encryptParameters = EncryptParameters.createA128CbcParameters(plaintext, iv);

        encryptDecryptAesCbc(128, encryptParameters);
    }

    @Test
    public void encryptDecryptAes192CbcLocal() throws NoSuchAlgorithmException {
        byte[] plaintext = "My16BitPlaintext".getBytes();
        byte[] iv = "My16BytesTestIv.".getBytes();
        EncryptParameters encryptParameters = EncryptParameters.createA192CbcParameters(plaintext, iv);

        encryptDecryptAesCbc(256, encryptParameters);
    }

    @Test
    public void encryptDecryptAes256CbcLocal() throws NoSuchAlgorithmException {
        byte[] plaintext = "My16BitPlaintext".getBytes();
        byte[] iv = "My16BytesTestIv.".getBytes();
        EncryptParameters encryptParameters = EncryptParameters.createA256CbcParameters(plaintext, iv);

        encryptDecryptAesCbc(256, encryptParameters);
    }

    @Test
    public void encryptDecryptAes128CbcPadLocal() throws NoSuchAlgorithmException {
        byte[] plaintext = "My16BitPlaintext".getBytes();
        byte[] iv = "My16BytesTestIv.".getBytes();
        EncryptParameters encryptParameters = EncryptParameters.createA128CbcPadParameters(plaintext, iv);

        encryptDecryptAesCbc(128, encryptParameters);
    }

    @Test
    public void encryptDecryptAes192CbcPadLocal() throws NoSuchAlgorithmException {
        byte[] plaintext = "My16BitPlaintext".getBytes();
        byte[] iv = "My16BytesTestIv.".getBytes();
        EncryptParameters encryptParameters = EncryptParameters.createA192CbcPadParameters(plaintext, iv);

        encryptDecryptAesCbc(192, encryptParameters);
    }

    @Test
    public void encryptDecryptAes256CbcPadLocal() throws NoSuchAlgorithmException {
        byte[] plaintext = "My16BitPlaintext".getBytes();
        byte[] iv = "My16BytesTestIv.".getBytes();
        EncryptParameters encryptParameters = EncryptParameters.createA256CbcPadParameters(plaintext, iv);

        encryptDecryptAesCbc(256, encryptParameters);
    }
}
