// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.resourcemanager.fluidrelay;

import com.azure.core.credential.TokenCredential;
import com.azure.core.http.policy.HttpLogDetailLevel;
import com.azure.core.http.policy.HttpLogOptions;
import com.azure.core.management.AzureEnvironment;
import com.azure.core.management.Region;
import com.azure.core.management.profile.AzureProfile;
import com.azure.core.test.TestProxyTestBase;
import com.azure.core.test.annotation.LiveOnly;
import com.azure.core.util.Configuration;
import com.azure.core.util.CoreUtils;
import com.azure.resourcemanager.test.utils.TestUtilities;
import com.azure.resourcemanager.fluidrelay.models.FluidRelayServer;
import com.azure.resourcemanager.fluidrelay.models.OperationResult;
import com.azure.resourcemanager.resources.ResourceManager;
import com.azure.resourcemanager.resources.fluentcore.policy.ProviderRegistrationPolicy;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.stream.Collectors;

public class FluidRelayManagerTests extends TestProxyTestBase {
    private static final Random RANDOM = new Random();
    private static final Region REGION = Region.US_WEST2;
    private String resourceGroupName = "rg" + randomPadding();
    private FluidRelayManager fluidRelayManager;
    private ResourceManager resourceManager;
    private boolean testEnv;

    @Override
    public void beforeTest() {
        final TokenCredential credential = TestUtilities.getTokenCredentialForTest(getTestMode());
        final AzureProfile profile = new AzureProfile(AzureEnvironment.AZURE);

        resourceManager = ResourceManager.configure()
            .withLogOptions(new HttpLogOptions().setLogLevel(HttpLogDetailLevel.BASIC))
            .authenticate(credential, profile)
            .withDefaultSubscription();

        fluidRelayManager = FluidRelayManager.configure()
            .withPolicy(new ProviderRegistrationPolicy(resourceManager))
            .withLogOptions(new HttpLogOptions().setLogLevel(HttpLogDetailLevel.BASIC))
            .authenticate(credential, profile);

        // use AZURE_RESOURCE_GROUP_NAME if run in LIVE CI
        String testResourceGroup = Configuration.getGlobalConfiguration().get("AZURE_RESOURCE_GROUP_NAME");
        testEnv = !CoreUtils.isNullOrEmpty(testResourceGroup);
        if (testEnv) {
            resourceGroupName = testResourceGroup;
        } else {
            resourceManager.resourceGroups().define(resourceGroupName).withRegion(REGION).create();
        }
    }

    @Override
    protected void afterTest() {
        if (!testEnv) {
            resourceManager.resourceGroups().beginDeleteByName(resourceGroupName);
        }
    }

    @Test
    @LiveOnly
    public void testListFluidRelayResources() {
        // Azure Fluid Relay no longer allows new server creation ("New tenant creation is disabled by Azure Fluid
        // Relay.") ahead of its retirement, so exercise the read-only management operations instead.
        // @embedmeStart
        List<OperationResult> operations
            = fluidRelayManager.fluidRelayOperations().list().stream().collect(Collectors.toList());
        List<FluidRelayServer> servers = fluidRelayManager.fluidRelayServers()
            .listByResourceGroup(resourceGroupName)
            .stream()
            .collect(Collectors.toList());
        // @embedmeEnd
        Assertions.assertTrue(operations.stream()
            .anyMatch(operation -> operation.name() != null
                && operation.name().toLowerCase(Locale.ROOT).startsWith("microsoft.fluidrelay/fluidrelayservers/")));
        String resourceGroupSegment = "/resourcegroups/" + resourceGroupName.toLowerCase(Locale.ROOT) + "/";
        Assertions.assertTrue(
            servers.stream().allMatch(server -> server.id().toLowerCase(Locale.ROOT).contains(resourceGroupSegment)));
        Assertions.assertTrue(fluidRelayManager.fluidRelayServers()
            .list()
            .stream()
            .allMatch(server -> !CoreUtils.isNullOrEmpty(server.id())));
    }

    private static String randomPadding() {
        return String.format("%05d", Math.abs(RANDOM.nextInt() % 100000));
    }

}
