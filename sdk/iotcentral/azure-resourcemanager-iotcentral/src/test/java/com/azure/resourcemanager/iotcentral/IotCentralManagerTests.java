// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.resourcemanager.iotcentral;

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
import com.azure.resourcemanager.iotcentral.models.AppAvailabilityInfo;
import com.azure.resourcemanager.iotcentral.models.AppTemplate;
import com.azure.resourcemanager.iotcentral.models.OperationInputs;
import com.azure.resourcemanager.resources.ResourceManager;
import com.azure.resourcemanager.resources.fluentcore.policy.ProviderRegistrationPolicy;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.stream.Collectors;

public class IotCentralManagerTests extends TestProxyTestBase {
    private static final Random RANDOM = new Random();
    private static final Region REGION = Region.US_WEST;
    private String resourceGroupName = "rg" + randomPadding();
    private IotCentralManager iotCentralManager;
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

        iotCentralManager = IotCentralManager.configure()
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
    public void testIotCentralReadOperations() {
        // Azure IoT Central no longer allows new application creation, so exercise the read-only management
        // operations instead.
        String appName = "app" + randomPadding();
        // @embedmeStart
        List<AppTemplate> templates = iotCentralManager.apps().listTemplates().stream().collect(Collectors.toList());
        AppAvailabilityInfo subdomainAvailability = iotCentralManager.apps()
            .checkSubdomainAvailability(new OperationInputs().withName(appName).withType("IoTApps"));
        // @embedmeEnd
        Assertions.assertFalse(templates.isEmpty());
        Assertions.assertTrue(templates.stream().allMatch(template -> !CoreUtils.isNullOrEmpty(template.manifestId())));
        Assertions.assertNotNull(subdomainAvailability.nameAvailable());

        AppAvailabilityInfo nameAvailability = iotCentralManager.apps()
            .checkNameAvailability(new OperationInputs().withName(appName).withType("IoTApps"));
        Assertions.assertNotNull(nameAvailability.nameAvailable());

        Assertions.assertTrue(iotCentralManager.operations()
            .list()
            .stream()
            .anyMatch(operation -> operation.name() != null
                && operation.name().toLowerCase(Locale.ROOT).startsWith("microsoft.iotcentral/iotapps/")));

        String resourceGroupSegment = "/resourcegroups/" + resourceGroupName.toLowerCase(Locale.ROOT) + "/";
        Assertions.assertTrue(iotCentralManager.apps()
            .listByResourceGroup(resourceGroupName)
            .stream()
            .allMatch(app -> app.id().toLowerCase(Locale.ROOT).contains(resourceGroupSegment)));
        Assertions
            .assertTrue(iotCentralManager.apps().list().stream().allMatch(app -> !CoreUtils.isNullOrEmpty(app.id())));
    }

    private static String randomPadding() {
        return String.format("%05d", Math.abs(RANDOM.nextInt() % 100000));
    }

}
