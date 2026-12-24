// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.security.keyvault.secrets.implementation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class KeyVaultEndpointValidationTest {
    @Test
    public void challengeComparisonRequiresAsciiLabelsIndependentlyOfOriginValidation() {
        String unicodeHost = "b\u00fccher.example";
        String asciiHost = "xn--bcher-kva.example";
        assertFalse(KeyVaultEndpointValidation.matchesChallengeResource("unit." + unicodeHost, asciiHost));
        assertFalse(KeyVaultEndpointValidation.matchesChallengeResource("unit." + asciiHost, unicodeHost));
        assertFalse(KeyVaultEndpointValidation.matchesChallengeResource("unit." + unicodeHost, unicodeHost));
        assertFalse(KeyVaultEndpointValidation.matchesChallengeResource(unicodeHost, "example"));
        assertFalse(KeyVaultEndpointValidation.matchesChallengeResource("unit.\u212Aey.example", "key.example"));
        assertFalse(KeyVaultEndpointValidation.matchesChallengeResource("unit.key.example", "\u212Aey.example"));
        for (String invalid : new String[] {
            null,
            "",
            ".",
            ".service.example",
            "unit..service.example",
            "unit-.service.example",
            "unit.-label.service.example",
            "unit!dev.service.example",
            "unit+dev.service.example",
            "unit dev.service.example",
            "unit@dev.service.example",
            "unit:dev.service.example" }) {
            assertFalse(KeyVaultEndpointValidation.matchesChallengeResource(invalid, "service.example"));
            assertFalse(KeyVaultEndpointValidation.matchesChallengeResource("unit.service.example", invalid));
        }
        assertFalse(KeyVaultEndpointValidation.matchesChallengeResource("service.example", "service.example"));
        assertFalse(KeyVaultEndpointValidation.matchesChallengeResource("unitservice.example", "service.example"));
        assertFalse(KeyVaultEndpointValidation.matchesChallengeResource(".vault.azure.net", "vault.azure.net"));
        assertFalse(KeyVaultEndpointValidation.matchesChallengeResource("unit.vault.azure.net", ".vault.azure.net"));
        assertTrue(KeyVaultEndpointValidation.matchesChallengeResource("unit_dev.SERVICE.example", "service.EXAMPLE."));
        assertTrue(KeyVaultEndpointValidation.matchesChallengeResource("unit.xn--bcher-kva.example.",
            "XN--BCHER-KVA.example"));
        for (String suffix : new String[] {
            "vault.azure.net",
            "vault.azure.cn",
            "vault.usgovcloudapi.net",
            "vault.microsoftazure.de",
            "managedhsm.azure.net",
            "managedhsm.azure.cn",
            "managedhsm.usgovcloudapi.net",
            "managedhsm.microsoftazure.de" }) {
            assertTrue(KeyVaultEndpointValidation.matchesChallengeResource("unit." + suffix, suffix), suffix);
            assertTrue(KeyVaultEndpointValidation.matchesChallengeResource("unit.region." + suffix, suffix), suffix);
        }
    }

    @Test
    public void acceptsSameOriginAbsoluteHttpUrlsWithoutChangingContinuation() {
        // URI-level coverage only, not a guarantee of transport support for every host syntax.
        String[][] origins = {
            { "https://vault.azure.net", "HTTPS://VAULT.AZURE.NET:443" },
            { "https://vault.usgovcloudapi.net:443", "https://VAULT.USGOVCLOUDAPI.NET" },
            { "https://vault.azure.cn", "https://vault.azure.cn:443" },
            { "https://vault.managedhsm.azure.net", "https://VAULT.MANAGEDHSM.AZURE.NET:443" },
            { "https://arbitrary.example:8443", "HTTPS://ARBITRARY.EXAMPLE:8443" },
            { "https://keyvault_emulator:8443", "HTTPS://KEYVAULT_EMULATOR:8443" },
            { "https://kv_dev.local", "https://KV_DEV.local:443" },
            { "https://localhost", "https://LOCALHOST:443" },
            { "https://127.0.0.1:8443", "https://127.0.0.1:8443" },
            { "https://[2001:db8::a]", "https://[2001:DB8::A]:443" },
            { "https://xn--bcher-kva.example.", "https://XN--BCHER-KVA.EXAMPLE.:443" },
            { "http://localhost", "HTTP://LOCALHOST:80" },
            { "http://localhost:8080", "http://LOCALHOST:8080" } };
        for (String[] origin : origins) {
            String nextLink = origin[1] + "/path%2Fpart/../page?skip=a%2Bb%3D&value=%23&empty=";
            assertEquals(nextLink, KeyVaultEndpointValidation.validateNextLink(nextLink, origin[0] + "/base/"));
            assertEquals(KeyVaultEndpointValidation.getOrigin(origin[0]),
                KeyVaultEndpointValidation.getOrigin(origin[1]));
        }
    }

    @Test
    public void originMismatchReportsOnlyTheTwoOrigins() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> KeyVaultEndpointValidation
            .validateNextLink("https://kv-dev:8443/page?cursor=private", "https://kv_dev:8443/private-path"));
        assertEquals("Continuation origin https://kv-dev:8443 does not match configured endpoint origin "
            + "https://kv_dev:8443.", error.getMessage());
        // The parsing stand-in is never used as the hostname in the origin comparison.
        assertThrows(IllegalArgumentException.class,
            () -> KeyVaultEndpointValidation.validateNextLink("https://kvadev/page", "https://kv_dev"));
        assertThrows(IllegalArgumentException.class,
            () -> KeyVaultEndpointValidation.validateNextLink("https://kv_dev:8443/page", "https://kv_dev"));
    }

    @Test
    public void invalidPagingUrlIdentifiesTheArgumentWithoutDisclosingItsValue() {
        String valid = "https://kv_dev:8443";
        String malformed = valid + "/private-path?cursor=%xy";
        IllegalArgumentException badLink = assertThrows(IllegalArgumentException.class,
            () -> KeyVaultEndpointValidation.validateNextLink(malformed, valid));
        assertEquals("Invalid continuation URL.", badLink.getMessage());
        assertNull(badLink.getCause());

        IllegalArgumentException badEndpoint = assertThrows(IllegalArgumentException.class,
            () -> KeyVaultEndpointValidation.validateNextLink(valid + "/page", malformed));
        assertEquals("Invalid configured endpoint URL.", badEndpoint.getMessage());
        assertNull(badEndpoint.getCause());
    }

    @Test
    public void malformedCustomEndpointsDoNotDiscloseTheInput() {
        for (String invalid : new String[] {
            "https://user@kv_dev:8443/page",
            "https://kv_dev:bad/page",
            "https://kv_dev:65536/page",
            "https://kv_dev/page#private",
            "https://kv_dev/path with spaces",
            "https://kv_dev/page?bad=%xy",
            "https://kv_dev.b\u00fccher.example/page" }) {
            IllegalArgumentException error
                = assertThrows(IllegalArgumentException.class, () -> KeyVaultEndpointValidation.getOrigin(invalid));
            assertEquals("Invalid Key Vault URL.", error.getMessage());
            assertNull(error.getCause());
        }
    }

    @Test
    public void rejectsForeignOrMalformedOrigins() {
        assertThrows(IllegalArgumentException.class,
            () -> KeyVaultEndpointValidation.getOrigin("https://b\u00fccher.example"));
        String endpoint = "https://vault.example";
        String[] continuations = {
            "https://other.example/page",
            "http://vault.example/page",
            "https://vault.example:8443/page",
            "https://vault.example.other.example/page",
            "https://user@vault.example/page",
            "https://vault.example@other.example/page",
            "https://vault.example:invalid/page",
            "https://vault.example:65536/page",
            "https://vault.example:-2/page",
            "https://vault.example/bad path",
            "https://vault.example/page#fragment",
            "https://vault.example/page?bad=%xy",
            "/page",
            "//vault.example/page",
            "https:///page",
            "file://vault.example/page" };
        for (String continuation : continuations) {
            assertThrows(IllegalArgumentException.class,
                () -> KeyVaultEndpointValidation.validateNextLink(continuation, endpoint), continuation);
        }
    }
}
