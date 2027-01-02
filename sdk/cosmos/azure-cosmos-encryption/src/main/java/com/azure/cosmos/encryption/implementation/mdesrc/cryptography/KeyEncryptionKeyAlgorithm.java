/*
 * Copyright (c) Microsoft Corporation. All rights reserved. Licensed under the MIT License.
 */

package com.azure.cosmos.encryption.implementation.mdesrc.cryptography;

/**
 * Represents the encryption algorithms supported for key encryption.
 *
 */
public enum KeyEncryptionKeyAlgorithm {
    /**
     *  RSA public key cryptography algorithm with Optimal Asymmetric Encryption Padding (OAEP) padding.
     */
    RSA_OAEP("RSA-OAEP"),
    /**
     * RSA OAEP with SHA-256.
     */
    RSA_OAEP_256("RSA-OAEP-256"),
    /**
     * AES Key Wrap with a 256-bit key.
     */
    A256KW("A256KW");

    private final String wireName;

    KeyEncryptionKeyAlgorithm(String wireName) {
        this.wireName = wireName;
    }

    public String getWireName() {
        return wireName;
    }

    public static KeyEncryptionKeyAlgorithm fromMetadata(String algorithm) {
        if (algorithm == null || algorithm.isEmpty()) {
            return RSA_OAEP;
        }
        for (KeyEncryptionKeyAlgorithm supported : values()) {
            if (supported.wireName.equals(algorithm)) {
                return supported;
            }
        }
        throw new IllegalArgumentException("Unsupported key wrap algorithm in EncryptionKeyWrapMetadata: '"
            + algorithm + "'");
    }
}
