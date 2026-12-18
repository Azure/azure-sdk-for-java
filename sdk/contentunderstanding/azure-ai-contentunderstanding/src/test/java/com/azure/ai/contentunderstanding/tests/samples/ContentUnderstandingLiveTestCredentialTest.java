// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.ai.contentunderstanding.tests.samples;

import com.azure.core.util.Configuration;
import com.azure.core.util.ConfigurationBuilder;
import com.azure.core.util.ConfigurationSource;
import com.azure.identity.DefaultAzureCredential;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class ContentUnderstandingLiveTestCredentialTest {
    @Test
    void usesServiceConnectionInAzurePipelines() {
        assertFalse(ContentUnderstandingLiveTestSetup
            .createCredential(pipelineConfiguration()) instanceof DefaultAzureCredential);
    }

    @ParameterizedTest
    @ValueSource(strings = { "SYSTEM_ACCESSTOKEN", "SYSTEM_OIDCREQUESTURI" })
    void retainsDefaultCredentialWhenPipelineConfigurationIsIncomplete(String missingInput) {
        Configuration configuration = pipelineConfiguration();
        // An empty override prevents Configuration from falling back to the real CI environment.
        configuration.put(missingInput, "");
        assertInstanceOf(DefaultAzureCredential.class,
            ContentUnderstandingLiveTestSetup.createCredential(configuration));
    }

    private static Configuration pipelineConfiguration() {
        ConfigurationSource empty = path -> Collections.emptyMap();
        return new ConfigurationBuilder(empty, empty, empty).build()
            .put("AZURESUBSCRIPTION_SERVICE_CONNECTION_ID", "service-connection")
            .put("AZURESUBSCRIPTION_CLIENT_ID", "client")
            .put("AZURESUBSCRIPTION_TENANT_ID", "tenant")
            .put("SYSTEM_ACCESSTOKEN", "test-token")
            .put("SYSTEM_OIDCREQUESTURI", "https://example.com/oidc");
    }
}
