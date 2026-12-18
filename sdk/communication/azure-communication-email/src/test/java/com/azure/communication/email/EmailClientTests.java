// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.communication.email;

import com.azure.communication.email.models.EmailMessage;
import com.azure.communication.email.models.EmailSendResult;
import com.azure.communication.email.models.EmailSendStatus;
import com.azure.core.http.HttpClient;
import com.azure.core.util.polling.PollResponse;
import com.azure.core.util.polling.SyncPoller;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Timeout(value = 10, unit = TimeUnit.MINUTES)
public class EmailClientTests extends EmailTestBase {

    @ParameterizedTest
    @MethodSource("getTestParameters")
    public void sendEmailCoveringAllScenarios(HttpClient httpClient) {
        EmailClient emailClient = getEmailClient(httpClient);

        EmailMessage message = createMessageCoveringAllScenarios("test subject - sendEmailCoveringAllScenarios");

        SyncPoller<EmailSendResult, EmailSendResult> poller
            = emailClient.beginSend(message).setPollInterval(getPollInterval());
        PollResponse<EmailSendResult> response = poller.waitForCompletion();

        assertEquals(EmailSendStatus.SUCCEEDED, response.getValue().getStatus());
    }
}
