// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.cosmos.models;

import com.azure.cosmos.CosmosEndToEndOperationLatencyPolicyConfig;
import com.azure.cosmos.CosmosEndToEndOperationLatencyPolicyConfigBuilder;
import org.testng.annotations.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

public class CosmosBatchRequestOptionsTests {
    @Test(groups = {"unit"})
    public void latencyPolicySurvivesCopyAndCanBeCleared() {
        CosmosEndToEndOperationLatencyPolicyConfig policy =
            new CosmosEndToEndOperationLatencyPolicyConfigBuilder(Duration.ofSeconds(1)).build();
        CosmosBatchRequestOptions original = new CosmosBatchRequestOptions()
            .setCosmosEndToEndOperationLatencyPolicyConfig(policy);
        CosmosBatchRequestOptions copy = new CosmosBatchRequestOptions(original);

        assertThat(copy.toRequestOptions().getCosmosEndToEndLatencyPolicyConfig()).isSameAs(policy);
        original.setCosmosEndToEndOperationLatencyPolicyConfig(null);
        assertThat(original.toRequestOptions().getCosmosEndToEndLatencyPolicyConfig()).isNull();
        assertThat(copy.toRequestOptions().getCosmosEndToEndLatencyPolicyConfig()).isSameAs(policy);
    }
}
