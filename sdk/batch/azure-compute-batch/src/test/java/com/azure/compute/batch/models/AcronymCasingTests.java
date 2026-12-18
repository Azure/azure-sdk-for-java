// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.compute.batch.models;

import com.azure.core.util.BinaryData;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

public class AcronymCasingTests {
    @Test
    public void vmSizePropertiesPreserveWireNames() {
        VmSizeProperties properties = new VmSizeProperties().setVCpusAvailable(4).setVCpusPerCore(2);
        HardwareProfile profile = new HardwareProfile().setVmSizeProperties(properties);
        String expected = "{\"vmSizeProperties\":{\"vCPUsAvailable\":4,\"vCPUsPerCore\":2}}";

        assertEquals(jsonObject(expected), jsonObject(BinaryData.fromObject(profile).toString()));

        HardwareProfile deserialized = BinaryData.fromString(expected).toObject(HardwareProfile.class);
        assertEquals(4, deserialized.getVmSizeProperties().getVCpusAvailable());
        assertEquals(2, deserialized.getVmSizeProperties().getVCpusPerCore());
    }

    @Test
    public void ipConfigurationPreservesWireValuesAndNames() {
        BatchPublicIpAddressConfiguration configuration = new BatchPublicIpAddressConfiguration()
            .setIpFamilies(Arrays.asList(IpFamily.IPV4, IpFamily.IPV6, IpFamily.fromString("future-family")))
            .setIpTags(Collections.singletonList(new IpTag().setIpTagType("FirstPartyUsage").setTag("SQL")));
        String expected = "{\"ipFamilies\":[\"IPv4\",\"IPv6\",\"future-family\"],"
            + "\"ipTags\":[{\"ipTagType\":\"FirstPartyUsage\",\"tag\":\"SQL\"}]}";

        assertEquals(jsonObject(expected), jsonObject(BinaryData.fromObject(configuration).toString()));

        BatchPublicIpAddressConfiguration deserialized
            = BinaryData.fromString(expected).toObject(BatchPublicIpAddressConfiguration.class);
        assertEquals(configuration.getIpFamilies(), deserialized.getIpFamilies());
        assertSame(IpFamily.IPV4, deserialized.getIpFamilies().get(0));
        assertSame(IpFamily.IPV6, deserialized.getIpFamilies().get(1));
        assertEquals("FirstPartyUsage", deserialized.getIpTags().get(0).getIpTagType());
        assertEquals("SQL", deserialized.getIpTags().get(0).getTag());
    }

    @Test
    public void publicFqdnPreservesWireName() {
        String json = "{\"name\":\"ssh\",\"protocol\":\"tcp\",\"publicIPAddress\":\"203.0.113.1\","
            + "\"publicFQDN\":\"node.example.com\",\"frontendPort\":50000,\"backendPort\":22}";
        InboundEndpoint endpoint = BinaryData.fromString(json).toObject(InboundEndpoint.class);

        assertEquals("node.example.com", endpoint.getPublicFqdn());
        assertEquals(jsonObject(json), jsonObject(BinaryData.fromObject(endpoint).toString()));
    }

    @Test
    public void ephemeralOsDiskSettingsPreservesWireName() {
        BatchDiffDiskSettings settings = new BatchDiffDiskSettings();
        BatchOsDisk disk = new BatchOsDisk().setEphemeralOsDiskSettings(settings);
        String expected = "{\"ephemeralOSDiskSettings\":{}}";

        assertSame(settings, disk.getEphemeralOsDiskSettings());
        assertEquals(jsonObject(expected), jsonObject(BinaryData.fromObject(disk).toString()));

        BatchOsDisk deserialized = BinaryData.fromString(expected).toObject(BatchOsDisk.class);
        assertEquals(jsonObject(expected),
            jsonObject(BinaryData
                .fromObject(new BatchOsDisk().setEphemeralOsDiskSettings(deserialized.getEphemeralOsDiskSettings()))
                .toString()));
    }

    private static Map<?, ?> jsonObject(String json) {
        return BinaryData.fromString(json).toObject(Map.class);
    }
}
