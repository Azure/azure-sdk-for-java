// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.maps.weather;

import com.azure.core.test.utils.TestConfigurationSource;
import com.azure.core.util.Configuration;
import com.azure.core.util.ConfigurationBuilder;
import com.azure.identity.AzurePipelinesCredential;
import com.azure.identity.DefaultAzureCredential;
import org.junit.jupiter.api.Test;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

class WeatherLiveCredentialTests {
    @Test
    void usesPipelineIdentityWhenServiceConnectionIsPresent() {
        Configuration config = testConfiguration().put("AZURESUBSCRIPTION_SERVICE_CONNECTION_ID", "connection")
            .put("AZURESUBSCRIPTION_CLIENT_ID", "client")
            .put("AZURESUBSCRIPTION_TENANT_ID", "tenant")
            .put("SYSTEM_ACCESSTOKEN", "token")
            .put("SYSTEM_OIDCREQUESTURI", "https://example.invalid/oidc");

        assertInstanceOf(AzurePipelinesCredential.class, WeatherTestBase.getLiveCredential(config));

        config.remove("AZURESUBSCRIPTION_CLIENT_ID");
        assertThrows(IllegalArgumentException.class, () -> WeatherTestBase.getLiveCredential(config));
    }

    @Test
    void usesDefaultCredentialWithoutServiceConnection() {
        assertInstanceOf(DefaultAzureCredential.class, WeatherTestBase.getLiveCredential(testConfiguration()));
    }

    private static Configuration testConfiguration() {
        TestConfigurationSource source
            = new TestConfigurationSource().put("AZURESUBSCRIPTION_SERVICE_CONNECTION_ID", null)
                .put("AZURESUBSCRIPTION_CLIENT_ID", null)
                .put("AZURESUBSCRIPTION_TENANT_ID", null)
                .put("SYSTEM_ACCESSTOKEN", null)
                .put("SYSTEM_OIDCREQUESTURI", null);
        return new ConfigurationBuilder(path -> Collections.emptyMap(), source, source).build();
    }
}
