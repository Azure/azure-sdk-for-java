// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.cosmos;

import org.testng.annotations.Factory;
import org.testng.annotations.Test;

// Runs batch timeout scenarios over thin client (Gateway V2); thinclient lane forces routing without the probe race.
public class TransactionalBatchThinClientEndToEndTimeoutTests extends TransactionalBatchEndToEndTimeoutTestBase {
    @Factory(dataProvider = "clientBuildersWithGatewayAndHttp2")
    public TransactionalBatchThinClientEndToEndTimeoutTests(CosmosClientBuilder clientBuilder) {
        super(clientBuilder);
    }

    @Test(groups = {"thinclient"}, timeOut = TIMEOUT)
    public void transactionalBatchUsesRequestPolicyInsteadOfClientPolicy() {
        verifyRequestPolicyOverridesClientPolicy(diagnostics -> assertThinClientEndpointUsed(diagnostics));
    }

    @Test(groups = {"thinclient"}, timeOut = TIMEOUT)
    public void transactionalBatchTimeoutIncludesThrottleRetries() {
        verifyTimeoutSpansThrottleRetries(diagnostics -> assertThinClientEndpointUsed(diagnostics));
    }

    @Test(groups = {"thinclient"}, timeOut = TIMEOUT)
    public void transactionalBatchOperationPolicyOverridesRequestPolicy() {
        verifyOperationPolicyOverridesRequestPolicy(diagnostics -> assertThinClientEndpointUsed(diagnostics));
    }
}
