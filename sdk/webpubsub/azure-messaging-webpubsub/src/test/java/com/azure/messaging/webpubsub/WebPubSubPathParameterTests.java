// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.messaging.webpubsub;

import com.azure.core.credential.AzureKeyCredential;
import com.azure.core.http.HttpClient;
import com.azure.core.test.http.MockHttpResponse;
import com.azure.core.test.utils.MockTokenCredential;
import com.azure.core.util.BinaryData;
import com.azure.messaging.webpubsub.models.GetClientAccessTokenOptions;
import com.azure.messaging.webpubsub.models.WebPubSubClientAccessToken;
import com.azure.messaging.webpubsub.models.WebPubSubClientProtocol;
import com.azure.messaging.webpubsub.models.WebPubSubContentType;
import com.azure.messaging.webpubsub.models.WebPubSubPermission;
import com.nimbusds.jwt.JWTParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class WebPubSubPathParameterTests {
    private WebPubSubServiceClientBuilder builder(HttpClient httpClient) {
        return new WebPubSubServiceClientBuilder().endpoint("https://example.test")
            .hub("hub")
            .credential(new AzureKeyCredential("local-test-key"))
            .httpClient(httpClient);
    }

    @ParameterizedTest
    @ValueSource(strings = { ".", ".." })
    public void rejectsDotSegments(String value) {
        HttpClient transport = request -> Mono.error(new AssertionError("A request was sent."));
        WebPubSubServiceClient client = builder(transport).buildClient();

        assertThrows(IllegalArgumentException.class, () -> builder(transport).hub(value));
        assertThrows(IllegalArgumentException.class,
            () -> client.sendToUser(value, "message", WebPubSubContentType.TEXT_PLAIN));
        assertThrows(IllegalArgumentException.class, () -> client.closeUserConnectionsWithResponse(value, null));
        assertThrows(IllegalArgumentException.class, () -> client.addUserToGroupWithResponse("group", value, null));
        assertThrows(IllegalArgumentException.class,
            () -> client.removeUserFromGroupWithResponse("group", value, null));
        assertThrows(IllegalArgumentException.class, () -> client.addUserToGroupWithResponse(value, "user", null));
        assertThrows(IllegalArgumentException.class, () -> client.closeConnectionWithResponse(value, null));
        assertThrows(IllegalArgumentException.class,
            () -> client.grantPermissionWithResponse(WebPubSubPermission.fromString(value), "connection", null));
        assertThrows(IllegalArgumentException.class, () -> client.listConnectionsInGroup(value, null));
    }

    @ParameterizedTest
    @ValueSource(strings = { ".", ".." })
    public void rejectsDotSegmentsAsync(String value) {
        HttpClient transport = request -> Mono.error(new AssertionError("A request was sent."));
        WebPubSubServiceAsyncClient client = builder(transport).buildAsyncClient();

        StepVerifier.create(client.connectionExistsWithResponse(value, null))
            .verifyError(IllegalArgumentException.class);
        StepVerifier.create(client.sendToUser(value, "message", WebPubSubContentType.TEXT_PLAIN))
            .verifyError(IllegalArgumentException.class);
        StepVerifier
            .create(client.sendToGroupWithResponse(value, BinaryData.fromString("text"),
                WebPubSubContentType.TEXT_PLAIN, 4, null))
            .verifyError(IllegalArgumentException.class);
        StepVerifier.create(client.closeUserConnectionsWithResponse(value, null))
            .verifyError(IllegalArgumentException.class);
        StepVerifier.create(client.addUserToGroupWithResponse("group", value, null))
            .verifyError(IllegalArgumentException.class);
        StepVerifier.create(client.addUserToGroupWithResponse(value, "user", null))
            .verifyError(IllegalArgumentException.class);
        StepVerifier.create(client.closeConnectionWithResponse(value, null))
            .verifyError(IllegalArgumentException.class);
        StepVerifier
            .create(client.grantPermissionWithResponse(WebPubSubPermission.fromString(value), "connection", null))
            .verifyError(IllegalArgumentException.class);
        StepVerifier.create(client.listConnectionsInGroup(value, null)).verifyError(IllegalArgumentException.class);
        StepVerifier.create(client.listConnectionsInGroup(value, null).byPage())
            .verifyError(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @CsvSource({
        "default,%2e%2e,/client/hubs/%252e%252e",
        "mqtt,team/blue sky,/clients/mqtt/hubs/team%2Fblue%20sky",
        "socketio,chat.v2,/clients/socketio/hubs/chat.v2" })
    public void clientUrlAndAudienceUseOneHubSegment(String protocol, String hub, String expectedPath)
        throws ParseException {
        HttpClient transport = request -> Mono.error(new AssertionError("A request was sent."));
        WebPubSubServiceClientBuilder clientBuilder
            = builder(transport).hub(hub).credential(new AzureKeyCredential("local-test-key-for-path-parameters-only"));
        GetClientAccessTokenOptions options = new GetClientAccessTokenOptions()
            .setWebPubSubClientProtocol(WebPubSubClientProtocol.fromString(protocol));
        for (WebPubSubClientAccessToken result : Arrays.asList(
            clientBuilder.buildClient().getClientAccessToken(options),
            clientBuilder.buildAsyncClient().getClientAccessToken(options).block())) {
            assertEquals(expectedPath, URI.create(result.getUrl()).getRawPath());
            assertEquals("https://example.test" + expectedPath,
                JWTParser.parse(result.getToken()).getJWTClaimsSet().getAudience().get(0));
        }
    }

    @Test
    public void serviceIssuedTokenUsesSameHubSegmentAsClientUrl() {
        HttpClient transport = request -> {
            assertEquals("/api/hubs/team%2Fblue/:generateToken", request.getUrl().getPath());
            return Mono.just(
                new MockHttpResponse(request, 200, "{\"token\":\"test-token\"}".getBytes(StandardCharsets.UTF_8)));
        };
        WebPubSubServiceClientBuilder clientBuilder
            = new WebPubSubServiceClientBuilder().endpoint("https://example.test")
                .hub("team/blue")
                .credential(new MockTokenCredential())
                .httpClient(transport);
        GetClientAccessTokenOptions options = new GetClientAccessTokenOptions();
        String expected = "wss://example.test/client/hubs/team%2Fblue?access_token=test-token";
        assertEquals(expected, clientBuilder.buildClient().getClientAccessToken(options).getUrl());
        assertEquals(expected, clientBuilder.buildAsyncClient().getClientAccessToken(options).block().getUrl());
    }

    @ParameterizedTest
    @ValueSource(strings = { "alice.smith", "a..b", "..." })
    public void preservesOrdinaryIds(String value) {
        List<String> paths = new ArrayList<>();
        HttpClient transport = request -> {
            paths.add(request.getUrl().getPath());
            return Mono.just(new MockHttpResponse(request, 202));
        };
        builder(transport).buildClient().sendToUser(value, "message", WebPubSubContentType.TEXT_PLAIN);
        builder(transport).buildAsyncClient().sendToGroup(value, "message", WebPubSubContentType.TEXT_PLAIN).block();

        assertEquals("/api/hubs/hub/users/" + value + "/:send", paths.get(0));
        assertEquals("/api/hubs/hub/groups/" + value + "/:send", paths.get(1));
    }
}
