// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.communication.email;

import com.azure.communication.email.models.EmailMessage;
import com.azure.communication.email.models.EmailSendStatus;
import com.azure.core.credential.AzureKeyCredential;
import com.azure.core.http.HttpClient;
import com.azure.core.http.HttpHeaderName;
import com.azure.core.http.HttpHeaders;
import com.azure.core.http.HttpMethod;
import com.azure.core.http.HttpRequest;
import com.azure.core.http.HttpResponse;
import com.azure.core.test.http.MockHttpResponse;
import com.azure.core.test.http.NoOpHttpClient;
import com.azure.json.JsonProviders;
import com.azure.json.JsonReader;
import com.azure.json.models.JsonObject;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class EmailSingleBodyTests {
    private static final String ENDPOINT = "https://localhost";
    private static final EmailServiceVersion SERVICE_VERSION = EmailServiceVersion.getLatest();
    private static final String OPERATION_LOCATION
        = ENDPOINT + "/emails/operations/test-operation?api-version=" + SERVICE_VERSION.getVersion();
    private static final String SEND_URL = ENDPOINT + "/emails:send?api-version=" + SERVICE_VERSION.getVersion();
    private static final String ACCEPTED_RESPONSE = "{\"id\":\"test-operation\",\"status\":\"Running\"}";
    private static final String COMPLETED_RESPONSE = "{\"id\":\"test-operation\",\"status\":\"Succeeded\"}";

    @ParameterizedTest
    @MethodSource("singleBodyMessages")
    public void syncClientSerializesSingleBodyMessages(EmailMessage message, String plainText, String html)
        throws IOException {
        CapturingHttpClient httpClient = new CapturingHttpClient();
        EmailClient client = createBuilder(httpClient).buildClient();

        client.beginSend(message).setPollInterval(Duration.ofMillis(1)).waitForCompletion();

        assertSerializedBody(httpClient.getRequestBody(), plainText, html);
    }

    @ParameterizedTest
    @MethodSource("singleBodyMessages")
    public void asyncClientSerializesSingleBodyMessages(EmailMessage message, String plainText, String html)
        throws IOException {
        CapturingHttpClient httpClient = new CapturingHttpClient();
        EmailAsyncClient client = createBuilder(httpClient).buildAsyncClient();

        StepVerifier.create(client.beginSend(message).setPollInterval(Duration.ofMillis(1)).last())
            .assertNext(result -> assertEquals(EmailSendStatus.SUCCEEDED, result.getValue().getStatus()))
            .verifyComplete();

        assertSerializedBody(httpClient.getRequestBody(), plainText, html);
    }

    private static EmailClientBuilder createBuilder(HttpClient httpClient) {
        return new EmailClientBuilder().endpoint(ENDPOINT)
            .credential(new AzureKeyCredential("dGVzdC1rZXk="))
            .serviceVersion(SERVICE_VERSION)
            .httpClient(httpClient);
    }

    private static Stream<Arguments> singleBodyMessages() {
        return Stream.of(
            Arguments.of(new EmailMessage().setSenderAddress("sender@contoso.com")
                .setToRecipients("recipient@contoso.com")
                .setSubject("plain text only")
                .setBodyPlainText("plain body"), "plain body", null),
            Arguments.of(new EmailMessage().setSenderAddress("sender@contoso.com")
                .setToRecipients("recipient@contoso.com")
                .setSubject("HTML only")
                .setBodyHtml("<p>HTML body</p>"), null, "<p>HTML body</p>"));
    }

    private static void assertSerializedBody(String requestBody, String plainText, String html) throws IOException {
        assertNotNull(requestBody);
        try (JsonReader reader = JsonProviders.createReader(requestBody)) {
            JsonObject message = JsonObject.fromJson(reader);
            assertTrue(message.hasProperty("content"));
            JsonObject content = message.getProperty("content").asObject();
            assertBodyField(content, "plainText", plainText);
            assertBodyField(content, "html", html);
        }
    }

    private static void assertBodyField(JsonObject content, String name, String value) {
        if (value == null) {
            assertFalse(content.hasProperty(name));
        } else {
            assertEquals(value, content.getProperty(name).asString().getValue());
        }
    }

    private static final class CapturingHttpClient extends NoOpHttpClient {
        private final AtomicReference<String> requestBody = new AtomicReference<>();

        @Override
        public Mono<HttpResponse> send(HttpRequest request) {
            if (HttpMethod.POST.equals(request.getHttpMethod())) {
                if (!SEND_URL.equals(request.getUrl().toString())) {
                    return Mono.error(new IllegalStateException("Unexpected send URL: " + request.getUrl()));
                }
                requestBody.set(new String(request.getBodyAsBinaryData().toBytes(), StandardCharsets.UTF_8));
                HttpHeaders headers
                    = new HttpHeaders().set(HttpHeaderName.fromString("Operation-Location"), OPERATION_LOCATION)
                        .set(HttpHeaderName.RETRY_AFTER, "0");
                return Mono.just(
                    new MockHttpResponse(request, 202, headers, ACCEPTED_RESPONSE.getBytes(StandardCharsets.UTF_8)));
            }

            if (HttpMethod.GET.equals(request.getHttpMethod())
                && OPERATION_LOCATION.equals(request.getUrl().toString())) {
                return Mono
                    .just(new MockHttpResponse(request, 200, COMPLETED_RESPONSE.getBytes(StandardCharsets.UTF_8)));
            }

            return Mono.error(
                new IllegalStateException("Unexpected request: " + request.getHttpMethod() + " " + request.getUrl()));
        }

        private String getRequestBody() {
            return requestBody.get();
        }
    }
}
