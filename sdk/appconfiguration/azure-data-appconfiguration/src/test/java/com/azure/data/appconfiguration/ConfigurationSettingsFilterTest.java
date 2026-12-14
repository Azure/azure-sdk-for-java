// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.data.appconfiguration;

import com.azure.data.appconfiguration.models.ConfigurationSettingsFilter;
import com.azure.json.JsonProviders;
import com.azure.json.JsonReader;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ConfigurationSettingsFilterTest {
    @Test
    void deserializationRequiresKeyPropertyButAllowsExplicitNull() throws IOException {
        try (JsonReader reader = JsonProviders.createReader("{}")) {
            assertThrows(IllegalStateException.class, () -> ConfigurationSettingsFilter.fromJson(reader));
        }

        try (JsonReader reader = JsonProviders.createReader("{\"key\":null}")) {
            assertNull(ConfigurationSettingsFilter.fromJson(reader).getKey());
        }
    }
}
