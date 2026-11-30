// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.spring.cloud.autoconfigure.implementation.aad.security.graph;

import com.azure.spring.cloud.autoconfigure.implementation.aad.configuration.properties.AadAuthenticationProperties;
import com.azure.spring.cloud.autoconfigure.implementation.aad.security.AadOAuth2UserService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.restclient.RestTemplateBuilder;
import org.springframework.boot.restclient.autoconfigure.RestClientAutoConfiguration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.ExpectedCount;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestTemplate;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.Optional;

import static com.azure.spring.cloud.autoconfigure.implementation.aad.WebApplicationContextRunnerUtils.webApplicationContextRunner;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.http.HttpHeaders.AUTHORIZATION;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withNoContent;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class GraphClientTest {

    private static final String FAKE_ACCESS_TOKEN = "fake-accesstoken";
    private static final String FAKE_GRAPH_MEMBERSHIP_URI = "http://localhost:8080/v1.0/me/memberOf";

    @Test
    void webLoginFollowsEncodedGraphNextLinkWithoutReencoding() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        ClientHttpRequestFactory factory = (ClientHttpRequestFactory) ReflectionTestUtils.getField(builder, "requestFactory");
        ClientHttpRequestFactoryBuilder<ClientHttpRequestFactory> factoryBuilder = settings -> factory;

        webApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(RestClientAutoConfiguration.class))
            .withBean(ClientHttpRequestFactoryBuilder.class, () -> factoryBuilder)
            .run(context -> {
                assertThat(context).hasNotFailed();
                String firstPage = context.getBean(AadAuthenticationProperties.class).getGraphMembershipUri();
                String nextPage = firstPage + "?$skiptoken=first%2Bsecond%3D%3D";
                server.expect(requestTo(firstPage)).andExpect(method(HttpMethod.GET))
                    .andExpect(header(AUTHORIZATION, "Bearer " + FAKE_ACCESS_TOKEN))
                    .andRespond(withSuccess("""
                        {"@odata.nextLink":"%s","value":[
                          {"@odata.type":"#microsoft.graph.group","id":"one","displayName":"first"}
                        ]}
                        """.formatted(nextPage), MediaType.APPLICATION_JSON));
                server.expect(requestTo(nextPage)).andExpect(method(HttpMethod.GET))
                    .andExpect(header(AUTHORIZATION, "Bearer " + FAKE_ACCESS_TOKEN))
                    .andRespond(withSuccess("""
                        {"value":[{"@odata.type":"#microsoft.graph.group","id":"two","displayName":"second"}]}
                        """, MediaType.APPLICATION_JSON));

                GraphClient graphClient = (GraphClient) ReflectionTestUtils.getField(
                    context.getBean(AadOAuth2UserService.class), "graphClient");
                GroupInformation groups = graphClient.getGroupInformation(FAKE_ACCESS_TOKEN);
                assertThat(groups.getGroupsIds()).containsExactlyInAnyOrder("one", "two");
                assertThat(groups.getGroupsNames()).containsExactlyInAnyOrder("first", "second");
                server.verify();
            });
    }

    @Test
    @SuppressWarnings("removal")
    void webLoginRetainsExplicitLegacyGraphTransport() {
        RestTemplate template = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(template).build();
        webApplicationContextRunner()
            .withBean(RestTemplateBuilder.class, () -> new RestTemplateBuilder().requestFactory(template::getRequestFactory))
            .withBean(RestClient.Builder.class, () -> RestClient.builder().requestFactory((uri, method) -> {
                throw new AssertionError("The explicit legacy Graph builder must take precedence");
            }))
            .run(context -> {
                assertThat(context).hasNotFailed();
                server.expect(requestTo(context.getBean(AadAuthenticationProperties.class).getGraphMembershipUri()))
                    .andRespond(withSuccess("""
                        {"value":[{"@odata.type":"#microsoft.graph.group","id":"one","displayName":"first"}]}
                        """, MediaType.APPLICATION_JSON));
                GraphClient graphClient = (GraphClient) ReflectionTestUtils.getField(
                    context.getBean(AadOAuth2UserService.class), "graphClient");
                assertThat(graphClient.getGroupInformation(FAKE_ACCESS_TOKEN).getGroupsIds()).containsExactly("one");
                server.verify();
            });
    }

    @Test
    void testGetUserMembershipsCorrectly() {
        Memberships memberships = new Memberships(null, new ArrayList<>());
        RestTemplate restTemplate = new RestTemplate();
        GraphClient graphClient = new GraphClient(new AadAuthenticationProperties(), restTemplate);
        MockRestServiceServer mockServer = MockRestServiceServer.createServer(restTemplate);
        mockServer.expect(ExpectedCount.once(), requestTo(FAKE_GRAPH_MEMBERSHIP_URI)).andRespond(withSuccess(JsonMapper.builder().build().writeValueAsString(memberships), MediaType.APPLICATION_JSON));

        Optional<Memberships> userMemberships = graphClient.getUserMemberships(FAKE_ACCESS_TOKEN, FAKE_GRAPH_MEMBERSHIP_URI);

        assertTrue(userMemberships.isPresent());
    }

    @Test
    void testGetUserMembershipsWithNoContentError() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer mockServer = MockRestServiceServer.bindTo(builder).build();
        GraphClient graphClient = GraphClient.withRestClient(new AadAuthenticationProperties(), builder.build());
        mockServer.expect(ExpectedCount.once(), requestTo(FAKE_GRAPH_MEMBERSHIP_URI)).andRespond(withNoContent());

        Optional<Memberships> userMemberships = graphClient.getUserMemberships(FAKE_ACCESS_TOKEN, FAKE_GRAPH_MEMBERSHIP_URI);

        assertFalse(userMemberships.isPresent());
    }

    @Test
    void testGetUserMembershipsWithNotFoundError() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer mockServer = MockRestServiceServer.bindTo(builder).build();
        GraphClient graphClient = GraphClient.withRestClient(new AadAuthenticationProperties(), builder.build());
        mockServer.expect(ExpectedCount.once(), requestTo(FAKE_GRAPH_MEMBERSHIP_URI)).andRespond(withStatus(HttpStatus.NOT_FOUND));

        Optional<Memberships> userMemberships = graphClient.getUserMemberships(FAKE_ACCESS_TOKEN, FAKE_GRAPH_MEMBERSHIP_URI);

        assertFalse(userMemberships.isPresent());
    }

    @Test
    void testGetUserMembershipsWithInternalServerError() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer mockServer = MockRestServiceServer.bindTo(builder).build();
        GraphClient graphClient = GraphClient.withRestClient(new AadAuthenticationProperties(), builder.build());
        mockServer.expect(ExpectedCount.once(), requestTo(FAKE_GRAPH_MEMBERSHIP_URI)).andRespond(withServerError());

        Optional<Memberships> userMemberships = graphClient.getUserMemberships(FAKE_ACCESS_TOKEN, FAKE_GRAPH_MEMBERSHIP_URI);

        assertFalse(userMemberships.isPresent());
    }

}
