// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.communication.email;

import com.azure.communication.email.models.EmailMessage;
import com.azure.communication.email.models.EmailSendStatus;
import com.azure.core.http.HttpClient;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import reactor.test.StepVerifier;

import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

@Timeout(value = 10, unit = TimeUnit.MINUTES)
public class EmailAsyncClientTests extends EmailTestBase {

    @Override
    protected void beforeTest() {
        // The Azure-managed domain used by live tests has a low per-subscription send quota. EmailClientTests sends
        // the live email, so the async test runs only in playback and record modes.
        assumeFalse(interceptorManager.isLiveMode(),
            "Async Email tests are skipped in LIVE mode to stay within the send quota.");
        super.beforeTest();
    }

    @ParameterizedTest
    @MethodSource("getTestParameters")
    public void sendEmailCoveringAllScenarios(HttpClient httpClient) {
        EmailAsyncClient emailAsyncClient = getEmailAsyncClient(httpClient);

        EmailMessage message
            = createMessageCoveringAllScenarios("test subject - sendEmailCoveringAllScenarios - async");

        StepVerifier.create(emailAsyncClient.beginSend(message).setPollInterval(getPollInterval()).last())
            .assertNext(response -> assertEquals(EmailSendStatus.SUCCEEDED, response.getValue().getStatus()))
            .verifyComplete();
    }
}
