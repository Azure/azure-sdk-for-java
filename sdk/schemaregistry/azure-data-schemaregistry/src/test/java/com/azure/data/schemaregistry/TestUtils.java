// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.data.schemaregistry;

import com.azure.core.credential.TokenCredential;
import com.azure.core.util.Configuration;
import com.azure.core.util.CoreUtils;
import com.azure.identity.AzurePipelinesCredentialBuilder;
import com.azure.identity.ClientSecretCredentialBuilder;
import com.azure.identity.DefaultAzureCredentialBuilder;

final class TestUtils {
    private TestUtils() {
    }

    static TokenCredential getTestCredential() {
        return getTestCredential(Configuration.getGlobalConfiguration());
    }

    static TokenCredential getTestCredential(Configuration config) {
        String serviceConnectionId = config.get("AZURESUBSCRIPTION_SERVICE_CONNECTION_ID");
        if (!CoreUtils.isNullOrEmpty(serviceConnectionId)) {
            return new AzurePipelinesCredentialBuilder().configuration(config)
                .serviceConnectionId(serviceConnectionId)
                .clientId(config.get("AZURESUBSCRIPTION_CLIENT_ID"))
                .tenantId(config.get("AZURESUBSCRIPTION_TENANT_ID"))
                .systemAccessToken(config.get("SYSTEM_ACCESSTOKEN"))
                .build();
        }

        String clientId = config.get("SCHEMAREGISTRY_CLIENT_ID");
        String clientSecret = config.get("SCHEMAREGISTRY_CLIENT_SECRET");
        String tenantId = config.get("SCHEMAREGISTRY_TENANT_ID");
        if (!CoreUtils.isNullOrEmpty(clientId)
            && !CoreUtils.isNullOrEmpty(clientSecret)
            && !CoreUtils.isNullOrEmpty(tenantId)) {
            return new ClientSecretCredentialBuilder().configuration(config)
                .clientId(clientId)
                .clientSecret(clientSecret)
                .tenantId(tenantId)
                .build();
        }

        return new DefaultAzureCredentialBuilder().configuration(config).build();
    }
}
