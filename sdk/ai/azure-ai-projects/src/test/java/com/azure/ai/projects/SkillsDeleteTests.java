// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.ai.projects;

import com.azure.core.http.HttpClient;
import com.azure.core.http.HttpHeaderName;
import com.azure.core.http.HttpHeaders;
import com.azure.core.http.HttpMethod;
import com.azure.core.http.HttpRequest;
import com.azure.core.http.rest.RequestOptions;
import com.azure.core.http.rest.Response;
import com.azure.core.test.http.MockHttpResponse;
import com.azure.core.test.utils.MockTokenCredential;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

public class SkillsDeleteTests {
    private static final String DELETION_BODY = "{\"id\":\"skill-1\",\"name\":\"skill\",\"deleted\":true}";

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    public void skillDeletesDiscardBodyAndPreserveResponse(boolean version) {
        List<HttpRequest> requests = new ArrayList<>();
        SkillsClient client = createBuilder(requests).buildSkillsClient();
        RequestOptions options
            = new RequestOptions().addHeader(HttpHeaderName.fromString("X-Delete-Test"), "preserved");

        Response<Void> response = version
            ? client.deleteSkillVersionWithResponse("skill", "1", options)
            : client.deleteSkillWithResponse("skill", options);

        assertNull(response.getValue());
        assertEquals(200, response.getStatusCode());
        assertEquals("application/json", response.getHeaders().getValue(HttpHeaderName.CONTENT_TYPE));
        assertEquals("preserved", response.getRequest().getHeaders().getValue("X-Delete-Test"));
        assertEquals(HttpMethod.DELETE, response.getRequest().getHttpMethod());
        assertEquals("/api/projects/project/skills/skill" + (version ? "/versions/1" : ""),
            response.getRequest().getUrl().getPath());

        if (version) {
            client.deleteSkillVersion("skill", "1");
        } else {
            client.deleteSkill("skill");
        }
        assertEquals(2, requests.size());
    }

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    public void skillAsyncDeletesDiscardBodyAndComplete(boolean version) {
        List<HttpRequest> requests = new ArrayList<>();
        SkillsAsyncClient client = createBuilder(requests).buildSkillsAsyncClient();
        RequestOptions options
            = new RequestOptions().addHeader(HttpHeaderName.fromString("X-Delete-Test"), "preserved");

        Mono<Response<Void>> response = version
            ? client.deleteSkillVersionWithResponse("skill", "1", options)
            : client.deleteSkillWithResponse("skill", options);
        StepVerifier.create(response).assertNext(value -> {
            assertNull(value.getValue());
            assertEquals(200, value.getStatusCode());
            assertEquals("application/json", value.getHeaders().getValue(HttpHeaderName.CONTENT_TYPE));
            assertEquals("preserved", value.getRequest().getHeaders().getValue("X-Delete-Test"));
            assertEquals(HttpMethod.DELETE, value.getRequest().getHttpMethod());
            assertEquals("/api/projects/project/skills/skill" + (version ? "/versions/1" : ""),
                value.getRequest().getUrl().getPath());
        }).verifyComplete();

        StepVerifier.create(version ? client.deleteSkillVersion("skill", "1") : client.deleteSkill("skill"))
            .verifyComplete();
        assertEquals(2, requests.size());
    }

    private static AIProjectClientBuilder createBuilder(List<HttpRequest> requests) {
        HttpClient httpClient = request -> {
            requests.add(request);
            return Mono.just(new MockHttpResponse(request, 200,
                new HttpHeaders().set(HttpHeaderName.CONTENT_TYPE, "application/json"),
                DELETION_BODY.getBytes(StandardCharsets.UTF_8)));
        };
        return new AIProjectClientBuilder().endpoint("https://localhost:8080/api/projects/project")
            .credential(new MockTokenCredential())
            .httpClient(httpClient)
            .serviceVersion(AIProjectsServiceVersion.V1);
    }
}
