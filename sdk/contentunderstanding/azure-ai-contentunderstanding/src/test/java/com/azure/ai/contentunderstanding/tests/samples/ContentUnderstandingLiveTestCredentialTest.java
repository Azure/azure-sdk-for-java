// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.ai.contentunderstanding.tests.samples;

import com.azure.core.test.utils.TestConfigurationSource;
import com.azure.core.util.ConfigurationBuilder;
import com.azure.core.util.ConfigurationSource;
import com.azure.identity.DefaultAzureCredential;
import org.junit.jupiter.api.Test;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertFalse;

class ContentUnderstandingLiveTestCredentialTest {
    @Test
    void usesServiceConnectionInAzurePipelines() {
        ConfigurationSource empty = path -> Collections.emptyMap();
        TestConfigurationSource pipeline
            = new TestConfigurationSource().put("AZURESUBSCRIPTION_SERVICE_CONNECTION_ID", "service-connection")
                .put("AZURESUBSCRIPTION_CLIENT_ID", "client")
                .put("AZURESUBSCRIPTION_TENANT_ID", "tenant")
                .put("SYSTEM_ACCESSTOKEN", "test-token")
                .put("SYSTEM_OIDCREQUESTURI", "https://example.com/oidc");

        assertFalse(ContentUnderstandingLiveTestSetup.createCredential(
            new ConfigurationBuilder(empty, pipeline, empty).build()) instanceof DefaultAzureCredential);
    }

    @Test
    void retainsDefaultCredentialWithoutPipelineAccessToken() {
        ConfigurationSource empty = path -> Collections.emptyMap();
        TestConfigurationSource cliTask
            = new TestConfigurationSource().put("AZURESUBSCRIPTION_SERVICE_CONNECTION_ID", "service-connection")
                .put("AZURESUBSCRIPTION_CLIENT_ID", "client")
                .put("AZURESUBSCRIPTION_TENANT_ID", "tenant")
                .put("SYSTEM_ACCESSTOKEN", null)
                .put("SYSTEM_OIDCREQUESTURI", "https://example.com/oidc");

        assertInstanceOf(DefaultAzureCredential.class, ContentUnderstandingLiveTestSetup
            .createCredential(new ConfigurationBuilder(empty, cliTask, empty).build()));
    }
}
