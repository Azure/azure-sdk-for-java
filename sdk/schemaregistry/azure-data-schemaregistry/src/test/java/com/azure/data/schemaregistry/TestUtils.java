// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.data.schemaregistry;

import com.azure.core.credential.TokenCredential;
import com.azure.core.util.Configuration;
import com.azure.core.util.CoreUtils;
import com.azure.identity.AzurePipelinesCredentialBuilder;
import com.azure.identity.DefaultAzureCredentialBuilder;

final class TestUtils {
    private TestUtils() {
    }

    static TokenCredential getTestCredential() {
        Configuration config = Configuration.getGlobalConfiguration();
        String serviceConnectionId = config.get("AZURESUBSCRIPTION_SERVICE_CONNECTION_ID");
        if (CoreUtils.isNullOrEmpty(serviceConnectionId)) {
            return new DefaultAzureCredentialBuilder().build();
        }

        return new AzurePipelinesCredentialBuilder().serviceConnectionId(serviceConnectionId)
            .clientId(config.get("AZURESUBSCRIPTION_CLIENT_ID"))
            .tenantId(config.get("AZURESUBSCRIPTION_TENANT_ID"))
            .systemAccessToken(config.get("SYSTEM_ACCESSTOKEN"))
            .build();
    }
}
