// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.communication.email;

import com.azure.core.http.HttpClient;
import com.azure.core.http.policy.HttpPipelinePolicy;
import com.azure.core.test.TestMode;
import com.azure.core.test.TestProxyTestBase;
import com.azure.core.test.models.CustomMatcher;
import com.azure.core.util.BinaryData;
import com.azure.core.util.Configuration;
import org.junit.jupiter.params.provider.Arguments;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assumptions.assumeFalse;

public class EmailTestBase extends TestProxyTestBase {

    protected static final String CONNECTION_STRING = Configuration.getGlobalConfiguration()
        .get("COMMUNICATION_CONNECTION_STRING_EMAIL",
            "endpoint=https://REDACTED.communication.azure.com/;accesskey=QWNjZXNzS2V5");

    protected static final String RECIPIENT_ADDRESS
        = Configuration.getGlobalConfiguration().get("RECIPIENT_ADDRESS", "customer@contoso.com");

    protected static final String SECOND_RECIPIENT_ADDRESS
        = Configuration.getGlobalConfiguration().get("SECOND_RECIPIENT_ADDRESS", "customer2@contoso.com");

    protected static final String SENDER_ADDRESS
        = Configuration.getGlobalConfiguration().get("SENDER_ADDRESS", "sender@domain.com");

    @Override
    protected void beforeTest() {
        // The live Email resource uses an Azure-managed domain with a low per-subscription send quota. Only
        // EmailLiveTests sends real email, in one message covering every scenario; the per-scenario tests run in
        // playback and record modes only.
        assumeFalse(interceptorManager.isLiveMode() && !sendsLiveEmail(),
            "Per-scenario Email tests are skipped in LIVE mode to stay within the send quota.");

        if (!interceptorManager.isLiveMode()) {
            interceptorManager.removeSanitizers("AZSDK3493", "AZSDK3430");
        }
    }

    /**
     * Whether the test class sends real email in LIVE mode.
     *
     * @return true if the test class sends real email in LIVE mode.
     */
    protected boolean sendsLiveEmail() {
        return false;
    }

    protected static BinaryData getRedPngImageData() {
        String base64String
            = "iVBORw0KGgoAAAANSUhEUgAAAAUAAAAFCAIAAAACDbGyAAAAEUlEQVR4nGP8z4ACmBgo4wMAUJEBCfBOwRcAAAAASUVORK5CYII=";
        byte[] decodedBytes = Base64.getDecoder().decode(base64String);
        return BinaryData.fromBytes(decodedBytes);
    }

    protected EmailClient getEmailClient(HttpClient httpClient) {
        return getEmailClientBuilder(httpClient).buildClient();
    }

    protected EmailAsyncClient getEmailAsyncClient(HttpClient httpClient) {
        return getEmailClientBuilder(httpClient).buildAsyncClient();
    }

    private EmailClientBuilder getEmailClientBuilder(HttpClient httpClient) {
        EmailClientBuilder emailClientBuilder = new EmailClientBuilder().connectionString(CONNECTION_STRING)
            .httpClient(getHttpClientOrUsePlayback(httpClient));
        if (interceptorManager.isPlaybackMode()) {
            interceptorManager.addMatchers(Arrays.asList(new CustomMatcher()
                .setHeadersKeyOnlyMatch(Arrays.asList("x-ms-content-sha256", "x-ms-hmac-string-to-sign-base64"))
                .setComparingBodies(false)));
        }
        if (getTestMode() == TestMode.RECORD) {
            HttpPipelinePolicy recordPolicy = interceptorManager.getRecordPolicy();
            emailClientBuilder.addPolicy(recordPolicy);
        }

        if (!interceptorManager.isLiveMode()) {
            // Remove `operation-location` sanitizers from list of common sanitizers
            interceptorManager.removeSanitizers("AZSDK2030");
        }

        return emailClientBuilder;
    }

    static Stream<Arguments> getTestParameters() {
        // When this issues is closed, the newer version of junit will have better support for cartesian product of
        // arguments - https://github.com/junit-team/junit5/issues/1427
        List<Arguments> argumentsList = new ArrayList<>();

        getHttpClients().forEach(httpClient -> argumentsList.add(Arguments.of(httpClient)));

        return argumentsList.stream();
    }
}
