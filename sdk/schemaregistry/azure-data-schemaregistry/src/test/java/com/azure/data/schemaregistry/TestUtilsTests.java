// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.data.schemaregistry;

import com.azure.core.util.Configuration;
import com.azure.core.util.ConfigurationBuilder;
import com.azure.core.util.ConfigurationSource;
import com.azure.identity.AzurePipelinesCredential;
import com.azure.identity.ClientSecretCredential;
import com.azure.identity.DefaultAzureCredential;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

public class TestUtilsTests {
    private static final String SYSTEM_OIDC_REQUEST_URI = "SYSTEM_OIDCREQUESTURI";
    private static final String[] MASKED_CONFIGURATION_KEYS = {
        "AZURESUBSCRIPTION_SERVICE_CONNECTION_ID",
        "AZURESUBSCRIPTION_CLIENT_ID",
        "AZURESUBSCRIPTION_TENANT_ID",
        "SYSTEM_ACCESSTOKEN",
        SYSTEM_OIDC_REQUEST_URI,
        "SCHEMAREGISTRY_CLIENT_ID",
        "SCHEMAREGISTRY_CLIENT_SECRET",
        "SCHEMAREGISTRY_TENANT_ID",
        "AZURE_TOKEN_CREDENTIALS",
        "AZURE_CLIENT_ID",
        "AZURE_CLIENT_SECRET",
        "AZURE_TENANT_ID",
        "AZURE_CLIENT_CERTIFICATE_PATH",
        "AZURE_CLIENT_CERTIFICATE_PASSWORD",
        "AZURE_CLIENT_SEND_CERTIFICATE_CHAIN",
        "AZURE_AUTHORITY_HOST",
        "AZURE_USERNAME",
        "AZURE_PASSWORD" };
    private static final ConfigurationSource EMPTY_CONFIGURATION_SOURCE = ignored -> Collections.emptyMap();
    private static final ConfigurationSource MASKED_CONFIGURATION_SOURCE = createMaskedConfigurationSource();

    private Configuration configuration;

    @BeforeEach
    public void createConfiguration() {
        configuration = new ConfigurationBuilder(EMPTY_CONFIGURATION_SOURCE, MASKED_CONFIGURATION_SOURCE,
            MASKED_CONFIGURATION_SOURCE).build();
    }

    @Test
    public void usesScopedServicePrincipalCredentialWhenConfigured() {
        configuration.put("SCHEMAREGISTRY_CLIENT_ID", "client-id");
        configuration.put("SCHEMAREGISTRY_CLIENT_SECRET", "client-secret");
        configuration.put("SCHEMAREGISTRY_TENANT_ID", "tenant-id");

        assertTrue(TestUtils.getTestCredential(configuration) instanceof ClientSecretCredential);
    }

    @Test
    public void prefersPipelineFederationWhenBothCredentialsAreConfigured() {
        configuration.put("AZURESUBSCRIPTION_SERVICE_CONNECTION_ID", "service-connection-id");
        configuration.put("AZURESUBSCRIPTION_CLIENT_ID", "pipeline-client-id");
        configuration.put("AZURESUBSCRIPTION_TENANT_ID", "pipeline-tenant-id");
        configuration.put("SYSTEM_ACCESSTOKEN", "pipeline-access-token");
        configuration.put(SYSTEM_OIDC_REQUEST_URI, "https://example.invalid/oidc");
        configuration.put("SCHEMAREGISTRY_CLIENT_ID", "client-id");
        configuration.put("SCHEMAREGISTRY_CLIENT_SECRET", "client-secret");
        configuration.put("SCHEMAREGISTRY_TENANT_ID", "tenant-id");

        assertTrue(TestUtils.getTestCredential(configuration) instanceof AzurePipelinesCredential);
    }

    @Test
    public void fallsBackToDefaultCredentialWhenScopedCredentialsAreAbsent() {
        assertTrue(TestUtils.getTestCredential(configuration) instanceof DefaultAzureCredential);
    }

    @Test
    public void fallsBackToDefaultCredentialWhenScopedClientIdIsAbsent() {
        configuration.put("SCHEMAREGISTRY_CLIENT_SECRET", "client-secret");
        configuration.put("SCHEMAREGISTRY_TENANT_ID", "tenant-id");

        assertTrue(TestUtils.getTestCredential(configuration) instanceof DefaultAzureCredential);
    }

    @Test
    public void fallsBackToDefaultCredentialWhenScopedClientSecretIsAbsent() {
        configuration.put("SCHEMAREGISTRY_CLIENT_ID", "client-id");
        configuration.put("SCHEMAREGISTRY_TENANT_ID", "tenant-id");

        assertTrue(TestUtils.getTestCredential(configuration) instanceof DefaultAzureCredential);
    }

    @Test
    public void fallsBackToDefaultCredentialWhenScopedTenantIdIsAbsent() {
        configuration.put("SCHEMAREGISTRY_CLIENT_ID", "client-id");
        configuration.put("SCHEMAREGISTRY_CLIENT_SECRET", "client-secret");

        assertTrue(TestUtils.getTestCredential(configuration) instanceof DefaultAzureCredential);
    }

    private static ConfigurationSource createMaskedConfigurationSource() {
        Map<String, String> maskedConfigurations = new HashMap<>();
        for (String key : MASKED_CONFIGURATION_KEYS) {
            maskedConfigurations.put(key, null);
        }
        return ignored -> maskedConfigurations;
    }
}
