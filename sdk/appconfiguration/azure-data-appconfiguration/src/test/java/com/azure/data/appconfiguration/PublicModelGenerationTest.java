// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.data.appconfiguration;

import com.azure.core.util.BinaryData;
import com.azure.data.appconfiguration.models.ConfigurationSettingsFilter;
import com.azure.data.appconfiguration.models.ConfigurationSnapshot;
import com.azure.data.appconfiguration.models.SettingFields;
import com.azure.data.appconfiguration.models.SettingLabel;
import com.azure.data.appconfiguration.models.SnapshotFields;
import com.azure.json.JsonProviders;
import com.azure.json.JsonReader;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.Duration;
import java.util.Collections;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PublicModelGenerationTest {
    @Test
    void fieldConstantsRetainWireNames() {
        assertEquals("locked", SettingFields.IS_READ_ONLY.toString());
        assertEquals("locked", SettingFields.toStringMapper(SettingFields.IS_READ_ONLY));
        assertEquals("composition_type", SnapshotFields.SNAPSHOT_COMPOSITION.toString());
        assertEquals("created", SnapshotFields.CREATED_AT.toString());
        assertEquals("expires", SnapshotFields.EXPIRES_AT.toString());
        assertEquals("size", SnapshotFields.SIZE_IN_BYTES.toString());
        assertEquals("items_count", SnapshotFields.ITEM_COUNT.toString());
    }

    @Test
    void settingLabelSerializationRemainsEmptyObject() {
        SettingLabel label = BinaryData.fromString("{\"name\":\"production\"}").toObject(SettingLabel.class);

        assertEquals("production", label.getName());
        assertEquals(Collections.emptyMap(), BinaryData.fromObject(label).toObject(Map.class));
    }

    @Test
    void snapshotRetentionPeriodUsesDurationAndWireSeconds() {
        ConfigurationSnapshot snapshot
            = new ConfigurationSnapshot(Collections.singletonList(new ConfigurationSettingsFilter("key")))
                .setRetentionPeriod(Duration.ofMillis(1500));

        Map<?, ?> serialized = BinaryData.fromObject(snapshot).toObject(Map.class);
        assertEquals(Duration.ofSeconds(1), snapshot.getRetentionPeriod());
        assertEquals(1L, ((Number) serialized.get("retention_period")).longValue());
        assertEquals(Duration.ofSeconds(1),
            BinaryData.fromObject(snapshot).toObject(ConfigurationSnapshot.class).getRetentionPeriod());
    }

    @Test
    void snapshotDeserializationRequiresFiltersButAllowsExplicitNull() throws IOException {
        try (JsonReader reader = JsonProviders.createReader("{}")) {
            assertThrows(IllegalStateException.class, () -> ConfigurationSnapshot.fromJson(reader));
        }

        try (JsonReader reader = JsonProviders.createReader("{\"filters\":null}")) {
            assertNull(ConfigurationSnapshot.fromJson(reader).getFilters());
        }
    }
}
