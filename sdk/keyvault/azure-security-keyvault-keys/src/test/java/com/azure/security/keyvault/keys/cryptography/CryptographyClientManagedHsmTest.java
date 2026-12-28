// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.security.keyvault.keys.cryptography;

import com.azure.core.test.TestMode;
import org.junit.jupiter.api.condition.EnabledIf;

import static com.azure.security.keyvault.keys.KeyClientTestBase.TEST_MODE;
import static com.azure.security.keyvault.keys.TestUtils.getOptionalFixtureEndpoint;

@EnabledIf("shouldRunHsmTest")
public class CryptographyClientManagedHsmTest extends CryptographyClientTest {
    public CryptographyClientManagedHsmTest() {
        this.isHsmEnabled = getOptionalFixtureEndpoint("AZURE_MANAGEDHSM_ENDPOINT", null) != null;
        this.runManagedHsmTest = shouldRunHsmTest();
    }

    public static boolean shouldRunHsmTest() {
        return getOptionalFixtureEndpoint("AZURE_MANAGEDHSM_ENDPOINT", null) != null || TEST_MODE == TestMode.PLAYBACK;
    }
}
