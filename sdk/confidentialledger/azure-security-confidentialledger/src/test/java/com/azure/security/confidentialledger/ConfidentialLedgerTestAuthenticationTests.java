// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.security.confidentialledger;

import com.azure.core.test.utils.TestConfigurationSource;
import com.azure.core.util.Configuration;
import com.azure.core.util.ConfigurationBuilder;
import org.junit.jupiter.api.Test;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ConfidentialLedgerTestAuthenticationTests {
    @Test
    void buildsCredentialForFederatedServiceConnection() {
        Configuration configuration
            = pipelineConfiguration().putProperty("SYSTEM_ACCESSTOKEN", "job-access-token").build();
        assertNotNull(ConfidentialLedgerClientTestBase.createPipelineCredential(configuration));
    }

    @Test
    void leavesLocalAuthenticationInPlaceWithoutServiceConnection() {
        Configuration configuration = emptyConfiguration().build();
        assertNull(ConfidentialLedgerClientTestBase.createPipelineCredential(configuration));
    }

    @Test
    void doesNotFallBackWhenFederatedJobTokenIsMissing() {
        assertThrows(IllegalArgumentException.class,
            () -> ConfidentialLedgerClientTestBase.createPipelineCredential(pipelineConfiguration().build()));
    }

    @Test
    void rejectsBlankFederatedJobToken() {
        Configuration configuration = pipelineConfiguration().putProperty("SYSTEM_ACCESSTOKEN", " ").build();
        assertThrows(IllegalArgumentException.class,
            () -> ConfidentialLedgerClientTestBase.createPipelineCredential(configuration));
    }

    private static ConfigurationBuilder pipelineConfiguration() {
        return emptyConfiguration().putProperty("AZURESUBSCRIPTION_SERVICE_CONNECTION_ID", "service-connection")
            .putProperty("AZURESUBSCRIPTION_CLIENT_ID", "client-id")
            .putProperty("AZURESUBSCRIPTION_TENANT_ID", "tenant-id")
            .putProperty("SYSTEM_OIDCREQUESTURI", "https://example.com/oidc");
    }

    private static ConfigurationBuilder emptyConfiguration() {
        TestConfigurationSource disabledFallback
            = new TestConfigurationSource().put("AZURESUBSCRIPTION_SERVICE_CONNECTION_ID", null)
                .put("SYSTEM_ACCESSTOKEN", null);
        return new ConfigurationBuilder(ignored -> Collections.emptyMap(), disabledFallback, disabledFallback);
    }
}
