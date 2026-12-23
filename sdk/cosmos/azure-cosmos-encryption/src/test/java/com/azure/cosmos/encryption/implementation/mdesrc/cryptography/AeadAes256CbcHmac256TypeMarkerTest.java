// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.cosmos.encryption.implementation.mdesrc.cryptography;

import org.testng.annotations.Test;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class AeadAes256CbcHmac256TypeMarkerTest {
    private static final byte STRING_MARKER = 5;
    private static final byte DOUBLE_MARKER = 3;
    private static final byte[] PLAINTEXT = "value".getBytes(StandardCharsets.UTF_8);

    @Test(groups = {"unit"})
    public void typeMarkerTagMatchesCrossSdkLayout() throws Exception {
        DataEncryptionKey key = createKey();
        AeadAes256CbcHmac256EncryptionAlgorithm algorithm =
            new AeadAes256CbcHmac256EncryptionAlgorithm(key, EncryptionType.Randomized);

        byte[] cipherText = algorithm.encrypt(PLAINTEXT, DOUBLE_MARKER);

        // HMAC input: 0x02 || marker || IV || ciphertext || 0x01; same layout as the .NET and JavaScript SDKs.
        Mac hmac = Mac.getInstance("HmacSHA256");
        hmac.init(new SecretKeySpec(key.getMacKeyBytes(), "HmacSHA256"));
        hmac.update(new byte[] {0x02, DOUBLE_MARKER});
        hmac.update(cipherText, 33, cipherText.length - 33);
        hmac.update((byte) 0x01);
        assertThat(cipherText[0]).isEqualTo((byte) 0x02);
        assertThat(Arrays.copyOfRange(cipherText, 1, 33)).isEqualTo(hmac.doFinal());
        assertThat(algorithm.decrypt(cipherText, DOUBLE_MARKER)).isEqualTo(PLAINTEXT);
    }

    @Test(groups = {"unit"})
    public void typeMarkerMismatchIsRejected() throws Exception {
        AeadAes256CbcHmac256EncryptionAlgorithm algorithm = createDeterministicAlgorithm();
        byte[] cipherText = algorithm.encrypt(PLAINTEXT, STRING_MARKER);

        assertThatThrownBy(() -> algorithm.decrypt(cipherText, DOUBLE_MARKER))
            .isInstanceOf(MicrosoftDataEncryptionException.class)
            .hasMessageContaining("authentication tag");
    }

    @Test(groups = {"unit"})
    public void versionMustMatchMode() throws Exception {
        AeadAes256CbcHmac256EncryptionAlgorithm algorithm = createDeterministicAlgorithm();
        byte[] legacy = algorithm.encrypt(PLAINTEXT);
        byte[] typed = algorithm.encrypt(PLAINTEXT, STRING_MARKER);

        assertThat(legacy[0]).isEqualTo((byte) 0x01);
        assertThat(algorithm.decrypt(legacy)).isEqualTo(PLAINTEXT);
        assertThatThrownBy(() -> algorithm.decrypt(legacy, STRING_MARKER))
            .isInstanceOf(MicrosoftDataEncryptionException.class)
            .hasMessageContaining("algorithm version 01");
        assertThatThrownBy(() -> algorithm.decrypt(typed))
            .isInstanceOf(MicrosoftDataEncryptionException.class)
            .hasMessageContaining("algorithm version 02");
    }

    @Test(groups = {"unit"})
    public void misalignedCipherTextIsRejected() throws Exception {
        AeadAes256CbcHmac256EncryptionAlgorithm algorithm = createDeterministicAlgorithm();
        byte[] cipherText = algorithm.encrypt(PLAINTEXT);

        assertThatThrownBy(() -> algorithm.decrypt(Arrays.copyOf(cipherText, cipherText.length - 1)))
            .isInstanceOf(MicrosoftDataEncryptionException.class)
            .hasMessageContaining("invalid size");
        assertThatThrownBy(() -> algorithm.decrypt(Arrays.copyOf(cipherText, cipherText.length + 1)))
            .isInstanceOf(MicrosoftDataEncryptionException.class)
            .hasMessageContaining("invalid size");
    }

    private static AeadAes256CbcHmac256EncryptionAlgorithm createDeterministicAlgorithm() throws Exception {
        return new AeadAes256CbcHmac256EncryptionAlgorithm(createKey(), EncryptionType.Deterministic);
    }

    private static DataEncryptionKey createKey() throws Exception {
        byte[] rootKey = new byte[32];
        for (int i = 0; i < rootKey.length; i++) {
            rootKey[i] = (byte) i;
        }
        return new DataEncryptionKey("typeMarkerTestKey", rootKey) { };
    }
}
