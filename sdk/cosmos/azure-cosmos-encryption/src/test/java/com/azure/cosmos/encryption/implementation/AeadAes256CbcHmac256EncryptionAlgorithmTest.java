// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.cosmos.encryption.implementation;

import com.azure.cosmos.encryption.implementation.mdesrc.cryptography.AeadAes256CbcHmac256EncryptionAlgorithm;
import com.azure.cosmos.encryption.implementation.mdesrc.cryptography.EncryptionType;
import com.azure.cosmos.encryption.implementation.mdesrc.cryptography.MicrosoftDataEncryptionException;
import com.azure.cosmos.encryption.implementation.mdesrc.cryptography.ProtectedDataEncryptionKey;
import org.assertj.core.api.SoftAssertions;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;

public class AeadAes256CbcHmac256EncryptionAlgorithmTest {
    // Synthetic key and fixtures generated with azure-cosmos-encryption 2.32.0.
    private static final String FIXTURE_KEY = "ykSJMgxVkZX6m1aSQtIHbkZKBTMPeW/pcU+5zGJCWrw=";

    private static final String INVALID_TAG_FAILURE = MicrosoftDataEncryptionException.class.getName()
        + ": The specified ciphertext has an invalid authentication tag.";
    private static final byte[] PLAINTEXT = "0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.UTF_8);
    // 8 is the serialized size of a LONG; the others cover both sides of the AES block boundary.
    private static final int[] PLAINTEXT_SIZES = {0, 8, 15, 16, 32};
    private static final int TAG_OFFSET = 1;
    private static final int TAG_LENGTH = 32;
    private static final int IV_OFFSET = TAG_OFFSET + TAG_LENGTH;
    private static final int ENCRYPTED_VALUE_OFFSET = IV_OFFSET + 16;

    @DataProvider
    public Object[][] encryptionTypes() {
        return new Object[][] {{EncryptionType.Deterministic}, {EncryptionType.Randomized}};
    }

    @DataProvider
    public Object[][] plaintextSizesAndEncryptionTypes() {
        return Arrays.stream(PLAINTEXT_SIZES)
            .boxed()
            .flatMap(size -> Arrays.stream(encryptionTypes()).map(type -> new Object[] {size, type[0]}))
            .toArray(Object[][]::new);
    }

    @Test(groups = "unit", dataProvider = "plaintextSizesAndEncryptionTypes")
    public void decryptRejectsChangeToAnyAuthenticationTagByte(int size, EncryptionType type) throws Exception {
        AeadAes256CbcHmac256EncryptionAlgorithm algorithm = createAlgorithm(type);
        byte[] ciphertext = algorithm.encrypt(Arrays.copyOf(PLAINTEXT, size));

        SoftAssertions softly = new SoftAssertions();
        for (int tagByte = 0; tagByte < TAG_LENGTH; tagByte++) {
            byte[] changed = ciphertext.clone();
            changed[TAG_OFFSET + tagByte] ^= 1;
            softly.assertThat(decryptOutcome(algorithm, changed))
                .as("plaintext size %s, %s, tag byte %s", size, type, tagByte)
                .isEqualTo(INVALID_TAG_FAILURE);
        }
        softly.assertAll();
    }

    @Test(groups = "unit", dataProvider = "encryptionTypes")
    public void decryptRejectsChangeToInitializationVectorOrEncryptedValue(EncryptionType type) throws Exception {
        AeadAes256CbcHmac256EncryptionAlgorithm algorithm = createAlgorithm(type);
        byte[] ciphertext = algorithm.encrypt(Arrays.copyOf(PLAINTEXT, 8));

        SoftAssertions softly = new SoftAssertions();
        for (int offset : new int[] {IV_OFFSET, ENCRYPTED_VALUE_OFFSET}) {
            byte[] changed = ciphertext.clone();
            changed[offset] ^= 1;
            softly.assertThat(decryptOutcome(algorithm, changed))
                .as("%s, byte at offset %s", type, offset)
                .isEqualTo(INVALID_TAG_FAILURE);
        }
        softly.assertAll();
    }

    @Test(groups = "unit", dataProvider = "encryptionTypes")
    public void decryptWithIncorrectKeyReportsInvalidAuthenticationTag(EncryptionType type) throws Exception {
        byte[] key = Base64.getDecoder().decode(FIXTURE_KEY);
        AeadAes256CbcHmac256EncryptionAlgorithm writer = createAlgorithm(key, type);
        byte[] otherKey = key.clone();
        otherKey[0] ^= 1;
        AeadAes256CbcHmac256EncryptionAlgorithm reader = createAlgorithm(otherKey, type);
        byte[] ciphertext = writer.encrypt("hello".getBytes(StandardCharsets.UTF_8));

        assertThatThrownBy(() -> reader.decrypt(ciphertext))
            .isExactlyInstanceOf(MicrosoftDataEncryptionException.class)
            .hasMessage("The specified ciphertext has an invalid authentication tag.");
    }

    @Test(groups = "unit", dataProvider = "encryptionTypes")
    public void decryptPreservesPlaintextAcrossBlockBoundaries(EncryptionType type) throws Exception {
        AeadAes256CbcHmac256EncryptionAlgorithm algorithm = createAlgorithm(type);
        for (int length : PLAINTEXT_SIZES) {
            byte[] value = Arrays.copyOf(PLAINTEXT, length);
            assertThat(algorithm.decrypt(algorithm.encrypt(value))).as("plaintext size %s", length).isEqualTo(value);
        }
    }

    @DataProvider
    public Object[][] previousReleaseCiphertexts() {
        return new Object[][] {
            {EncryptionType.Deterministic, "hello",
                "AaJUEnke6ZIdegdcGaF4J5OenEJ3HOTJXv98YtmtHTZZmuNptlcIPlMhYS1NliJYvEneT14MjoxF1UJLoVVR9DY="},
            {EncryptionType.Deterministic, "A longer fixture from the released writer.",
                "AZfj2FJVgYXd6M4UU2Ku7PuuWhEdZxTeKTeFQhIz4p6MjP58C6XcZ3ePnym7bTqYE1QUXqUQ65ZDYPYXwbsifC2"
                    + "CBYIqSILOelSn4zustZCi/plwbxygZ7dWRqO8rEJ8NA=="},
            {EncryptionType.Randomized, "hello",
                "ATRtyN2TNLz4Jz7oT8IeKnFwXiKi1siFNOMNE075+JPe4JNNCpC2EmCaUIo/gfph8bFGjWVdrdi2kAh7A/+geWE="},
            {EncryptionType.Randomized, "A longer fixture from the released writer.",
                "AXk9U+X6wHKVXCg0EoqOhMghVWLVO0TT4GL72t/C8VNhzLsgRGplXs9E9jkeWMcNAQKGal0eAjXhDPXCZylN1Cv"
                    + "QfbXUnKnyqRfpQRlW2CJvqZwtTVHJj1ZzGoEgfFP1zQ=="}
        };
    }

    @Test(groups = "unit", dataProvider = "previousReleaseCiphertexts")
    public void decryptPreviousReleaseCiphertext(EncryptionType type, String plaintext, String ciphertext)
        throws Exception {
        AeadAes256CbcHmac256EncryptionAlgorithm algorithm = createAlgorithm(type);
        assertThat(algorithm.decrypt(Base64.getDecoder().decode(ciphertext)))
            .isEqualTo(plaintext.getBytes(StandardCharsets.UTF_8));
    }

    private static String decryptOutcome(AeadAes256CbcHmac256EncryptionAlgorithm algorithm, byte[] ciphertext) {
        Throwable failure = catchThrowable(() -> algorithm.decrypt(ciphertext));
        return failure == null ? "accepted" : failure.toString();
    }

    private static AeadAes256CbcHmac256EncryptionAlgorithm createAlgorithm(EncryptionType type) throws Exception {
        return createAlgorithm(Base64.getDecoder().decode(FIXTURE_KEY), type);
    }

    private static AeadAes256CbcHmac256EncryptionAlgorithm createAlgorithm(byte[] key, EncryptionType type)
        throws Exception {
        return new AeadAes256CbcHmac256EncryptionAlgorithm(new ProtectedDataEncryptionKey("fixture", key), type);
    }
}
