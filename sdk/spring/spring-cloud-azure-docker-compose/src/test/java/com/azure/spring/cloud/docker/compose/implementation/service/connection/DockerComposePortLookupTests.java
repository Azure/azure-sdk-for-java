// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.spring.cloud.docker.compose.implementation.service.connection;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.function.BiFunction;

import org.junit.jupiter.api.Test;
import org.springframework.boot.docker.compose.core.ConnectionPorts;
import org.springframework.util.ClassUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DockerComposePortLookupTests {
    @Test
    void resolvesTheMappedHostPort() {
        String expectedProtocol = hasTcpLookup() ? "tcp" : null;
        ConnectionPorts ports = stubPorts((port, protocol) -> {
            assertEquals(5672, port.intValue());
            assertEquals(expectedProtocol, protocol);
            return 45672;
        });

        assertEquals(45672, DockerComposePortLookup.getTcpHostPort(ports, 5672));
    }

    @Test
    void propagatesAMissingPortWithoutFallingBack() {
        boolean hasTcpLookup = hasTcpLookup();
        IllegalStateException missingPort = new IllegalStateException("No host port mapping found");
        ConnectionPorts ports = stubPorts((port, protocol) -> {
            if (hasTcpLookup && protocol == null) {
                return 45672;
            }
            throw missingPort;
        });

        assertSame(missingPort,
            assertThrows(IllegalStateException.class, () -> DockerComposePortLookup.getTcpHostPort(ports, 5672)));
    }

    private static boolean hasTcpLookup() {
        return ClassUtils.hasMethod(ConnectionPorts.class, "getTcp", int.class);
    }

    private static ConnectionPorts stubPorts(BiFunction<Integer, String, Integer> lookup) {
        return (ConnectionPorts) Proxy.newProxyInstance(ConnectionPorts.class.getClassLoader(),
            new Class<?>[] { ConnectionPorts.class }, (proxy, method, args) -> {
                if (method.isDefault()) {
                    return InvocationHandler.invokeDefault(proxy, method, args);
                }
                assertEquals("get", method.getName());
                return lookup.apply((int) args[0], args.length == 2 ? (String) args[1] : null);
            });
    }
}
