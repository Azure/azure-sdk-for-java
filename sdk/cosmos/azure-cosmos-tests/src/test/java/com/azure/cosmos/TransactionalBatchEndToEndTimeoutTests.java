// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.cosmos;

import org.testng.annotations.Factory;
import org.testng.annotations.Test;

// Runs on Direct, routing Gateway, and the emulator's compute-gateway endpoint (port 9999).
public class TransactionalBatchEndToEndTimeoutTests extends TransactionalBatchEndToEndTimeoutTestBase {
    @Factory(dataProvider = "clientBuildersWithDirectSessionIncludeComputeGateway")
    public TransactionalBatchEndToEndTimeoutTests(CosmosClientBuilder clientBuilder) {
        super(clientBuilder);
    }

    @Test(groups = {"fast", "emulator"}, timeOut = TIMEOUT)
    public void transactionalBatchUsesRequestPolicyInsteadOfClientPolicy() {
        verifyRequestPolicyOverridesClientPolicy(diagnostics -> { });
    }

    @Test(groups = {"fast", "emulator"}, timeOut = TIMEOUT)
    public void transactionalBatchTimeoutIncludesThrottleRetries() {
        verifyTimeoutSpansThrottleRetries(diagnostics -> { });
    }

    @Test(groups = {"fast", "emulator"}, timeOut = TIMEOUT)
    public void transactionalBatchOperationPolicyOverridesRequestPolicy() {
        verifyOperationPolicyOverridesRequestPolicy(diagnostics -> { });
    }
}
