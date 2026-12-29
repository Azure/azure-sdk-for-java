// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.spring.cloud.docker.compose.implementation.service.connection;

import java.lang.reflect.Method;
import java.util.Objects;

import org.springframework.boot.docker.compose.core.ConnectionPorts;
import org.springframework.util.ReflectionUtils;

/**
 * Resolves host ports across Spring Boot Docker Compose versions.
 */
public final class DockerComposePortLookup {
    private static final Method TCP_PORT_LOOKUP = findTcpPortLookup();

    private DockerComposePortLookup() {
    }

    /**
     * Gets the host port mapped to an emulator's TCP container port.
     *
     * @param ports the container's port mappings
     * @param containerPort the TCP port inside the container
     * @return the mapped port on the host
     * @throws IllegalStateException if the container port is not mapped
     */
    public static int getTcpHostPort(ConnectionPorts ports, int containerPort) {
        return (int) ReflectionUtils.invokeMethod(TCP_PORT_LOOKUP, ports, containerPort);
    }

    private static Method findTcpPortLookup() {
        Method tcpLookup = ReflectionUtils.findMethod(ConnectionPorts.class, "getTcp", int.class);
        // Earlier Spring Boot 4.x patch releases only expose the protocol-agnostic lookup.
        return tcpLookup != null ? tcpLookup : Objects.requireNonNull(
            ReflectionUtils.findMethod(ConnectionPorts.class, "get", int.class),
            "Spring Boot ConnectionPorts has no supported port lookup method");
    }
}
