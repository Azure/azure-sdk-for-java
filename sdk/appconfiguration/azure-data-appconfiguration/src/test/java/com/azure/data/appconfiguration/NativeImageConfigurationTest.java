// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.data.appconfiguration;

import com.azure.data.appconfiguration.implementation.ConfigurationClientImpl;
import com.azure.json.JsonProviders;
import com.azure.json.JsonReader;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class NativeImageConfigurationTest {
    @Test
    public void proxyConfigurationMatchesServiceInterface() throws Exception {
        try (InputStream stream = NativeImageConfigurationTest.class
            .getResourceAsStream("/META-INF/native-image/com.azure/azure-data-appconfiguration/proxy-config.json")) {
            assertNotNull(stream);
            try (JsonReader reader = JsonProviders.createReader(stream)) {
                List<List<String>> proxies = reader.readArray(proxy -> proxy.readArray(JsonReader::getString));
                for (List<String> proxy : proxies) {
                    for (String interfaceName : proxy) {
                        assertTrue(Class.forName(interfaceName).isInterface(), interfaceName);
                    }
                }

                Class<?> serviceInterface = ConfigurationClientImpl.class.getDeclaredField("service").getType();
                assertEquals(Collections.singletonList(Collections.singletonList(serviceInterface.getName())), proxies);
            }
        }
    }
}
