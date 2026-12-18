// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.messaging.eventhubs;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.net.InetSocketAddress;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TestUtilsTest {
    @ParameterizedTest
    @ValueSource(strings = { "proxy.example:3128", "http://proxy.example:3128", "http://proxy.example:3128/" })
    void parsesHttpProxyAddress(String address) {
        assertEquals(InetSocketAddress.createUnresolved("proxy.example", 3128), TestUtils.parseProxyAddress(address));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = " ")
    void treatsBlankHttpProxyAddressAsUnset(String address) {
        assertNull(TestUtils.parseProxyAddress(address));
    }

    @ParameterizedTest
    @ValueSource(
        strings = {
            "http://proxy.example",
            "http://proxy.example:no-port",
            "proxy.example:65536",
            "http://proxy.example:3128/path",
            "http://user:password@proxy.example:3128" })
    void rejectsInvalidHttpProxyAddress(String address) {
        assertThrows(IllegalArgumentException.class, () -> TestUtils.parseProxyAddress(address));
    }
}
