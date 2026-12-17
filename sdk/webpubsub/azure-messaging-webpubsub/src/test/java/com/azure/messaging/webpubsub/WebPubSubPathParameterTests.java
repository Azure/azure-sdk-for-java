// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.messaging.webpubsub;

import com.azure.core.credential.AzureKeyCredential;
import com.azure.core.http.HttpClient;
import com.azure.core.test.http.MockHttpResponse;
import com.azure.messaging.webpubsub.models.WebPubSubContentType;
import com.azure.messaging.webpubsub.models.WebPubSubPermission;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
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

        assertThrows(IllegalArgumentException.class,
            () -> client.sendToUser(value, "message", WebPubSubContentType.TEXT_PLAIN).block());
        assertThrows(IllegalArgumentException.class,
            () -> client.closeUserConnectionsWithResponse(value, null).block());
        assertThrows(IllegalArgumentException.class,
            () -> client.addUserToGroupWithResponse("group", value, null).block());
        assertThrows(IllegalArgumentException.class,
            () -> client.addUserToGroupWithResponse(value, "user", null).block());
        assertThrows(IllegalArgumentException.class, () -> client.closeConnectionWithResponse(value, null).block());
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
