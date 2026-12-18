// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.communication.email;

import com.azure.communication.email.models.EmailAttachment;
import com.azure.communication.email.models.EmailMessage;
import com.azure.communication.email.models.EmailSendResult;
import com.azure.communication.email.models.EmailSendStatus;
import com.azure.core.http.HttpClient;
import com.azure.core.test.annotation.LiveOnly;
import com.azure.core.util.BinaryData;
import com.azure.core.util.polling.PollResponse;
import com.azure.core.util.polling.SyncPoller;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Sends a single email in LIVE mode that covers every scenario exercised by {@link EmailClientTests} and
 * {@link EmailAsyncClientTests}, keeping live runs within the Azure-managed domain's send quota.
 */
@LiveOnly
@Timeout(value = 10, unit = TimeUnit.MINUTES)
public class EmailLiveTests extends EmailTestBase {

    @Override
    protected boolean sendsLiveEmail() {
        return true;
    }

    @ParameterizedTest
    @MethodSource("getTestParameters")
    public void sendEmailCoveringAllScenarios(HttpClient httpClient) {
        EmailClient emailClient = getEmailClient(httpClient);

        EmailAttachment attachment = new EmailAttachment("attachment.txt", "text/plain", BinaryData.fromString("test"));
        EmailAttachment inlineAttachment
            = new EmailAttachment("inlineimage.jpg", "image/png", getRedPngImageData()).setContentId("inline_image");

        EmailMessage message = new EmailMessage().setSenderAddress(SENDER_ADDRESS)
            .setToRecipients(RECIPIENT_ADDRESS, SECOND_RECIPIENT_ADDRESS)
            .setCcRecipients(RECIPIENT_ADDRESS)
            .setBccRecipients(RECIPIENT_ADDRESS)
            .setSubject("test subject - sendEmailCoveringAllScenarios")
            .setBodyPlainText("test message")
            .setBodyHtml("<h1>test message<img src=\"cid:inline_image\"></h1>")
            .setAttachments(attachment, inlineAttachment);

        // The managed domain also limits status polls, so poll less often than the 1-second default when the service
        // doesn't return Retry-After.
        SyncPoller<EmailSendResult, EmailSendResult> poller
            = emailClient.beginSend(message).setPollInterval(Duration.ofSeconds(15));
        PollResponse<EmailSendResult> response = poller.waitForCompletion();

        assertEquals(EmailSendStatus.SUCCEEDED, response.getValue().getStatus());
    }
}
