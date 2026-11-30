// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.spring.cloud.autoconfigure.implementation.aad.filter;

import com.azure.core.util.logging.ClientLogger;
import com.azure.core.util.logging.LogLevel;
import com.azure.spring.cloud.autoconfigure.implementation.aad.configuration.AadAuthenticationFilterAutoConfiguration;
import com.azure.spring.cloud.autoconfigure.implementation.aad.configuration.properties.AadAuthenticationProperties;
import com.azure.spring.cloud.autoconfigure.implementation.context.AzureGlobalPropertiesAutoConfiguration;
import com.nimbusds.jose.JWSObject;
import com.nimbusds.jwt.JWTClaimsSet;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.converter.autoconfigure.HttpMessageConvertersAutoConfiguration;
import org.springframework.boot.restclient.autoconfigure.RestClientAutoConfiguration;
import org.springframework.boot.restclient.autoconfigure.RestTemplateAutoConfiguration;
import org.springframework.boot.test.context.FilteredClassLoader;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.security.oauth2.server.resource.authentication.BearerTokenAuthenticationToken;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.util.StringUtils;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.Files;
import java.text.ParseException;
import java.util.HashMap;
import java.util.Map;

import static com.azure.spring.cloud.autoconfigure.implementation.aad.WebApplicationContextRunnerUtils.withWebApplicationOrResourceServerWithOboPropertyValues;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.http.HttpHeaders.ACCEPT;
import static org.springframework.http.HttpHeaders.AUTHORIZATION;
import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

class UserPrincipalMicrosoftGraphTests {
    private static final ClientLogger LOGGER = new ClientLogger(UserPrincipalMicrosoftGraphTests.class);

    private static String userGroupsJson;

    static {
        try {
            final ObjectMapper objectMapper = new ObjectMapper();
            final Map<String, Object> json = objectMapper.readValue(UserPrincipalMicrosoftGraphTests.class
                    .getClassLoader().getResourceAsStream("aad/microsoft-graph-user-groups.json"),
                new TypeReference<HashMap<String, Object>>() {
                });
            userGroupsJson = objectMapper.writeValueAsString(json);
        } catch (JacksonException e) {
            LOGGER.log(LogLevel.VERBOSE, () -> "Failed to load user groups json.", e);
            userGroupsJson = null;
        }
        assertNotNull(userGroupsJson);
    }

    @Test
    @SuppressWarnings("removal")
    void filterFollowsEncodedGraphNextLinkWithoutReencoding() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer mockServer = MockRestServiceServer.bindTo(builder).build();
        ClientHttpRequestFactory factory = (ClientHttpRequestFactory) ReflectionTestUtils.getField(builder, "requestFactory");
        ClientHttpRequestFactoryBuilder<ClientHttpRequestFactory> factoryBuilder = settings -> factory;
        String accessToken = "test-graph-token";

        new WebApplicationContextRunner()
            .withClassLoader(new FilteredClassLoader(BearerTokenAuthenticationToken.class))
            .withConfiguration(AutoConfigurations.of(AzureGlobalPropertiesAutoConfiguration.class,
                AadAuthenticationFilterAutoConfiguration.class, HttpMessageConvertersAutoConfiguration.class,
                RestTemplateAutoConfiguration.class, RestClientAutoConfiguration.class))
            .withPropertyValues(withWebApplicationOrResourceServerWithOboPropertyValues())
            .withBean(ClientHttpRequestFactoryBuilder.class, () -> factoryBuilder)
            .run(context -> {
                assertThat(context).hasNotFailed();
                String firstPage = context.getBean(AadAuthenticationProperties.class).getGraphMembershipUri();
                String nextPage = firstPage + "?$skiptoken=first%2Bsecond%3D%3D";
                mockServer.expect(requestTo(firstPage))
                    .andExpect(method(HttpMethod.GET))
                    .andExpect(header(ACCEPT, APPLICATION_JSON_VALUE))
                    .andExpect(header(AUTHORIZATION, "Bearer " + accessToken))
                    .andRespond(withStatus(HttpStatus.OK).contentType(MediaType.APPLICATION_JSON).body("""
                        {"@odata.nextLink":"%s","value":[
                          {"@odata.type":"#microsoft.graph.group","id":"zero","displayName":"group0"}
                        ]}
                        """.formatted(nextPage)));
                mockServer.expect(requestTo(nextPage))
                    .andExpect(method(HttpMethod.GET))
                    .andExpect(header(ACCEPT, APPLICATION_JSON_VALUE))
                    .andExpect(header(AUTHORIZATION, "Bearer " + accessToken))
                    .andRespond(withStatus(HttpStatus.OK).contentType(MediaType.APPLICATION_JSON).body(userGroupsJson));

                AadGraphClient client = (AadGraphClient) ReflectionTestUtils.getField(
                    context.getBean(AadAuthenticationFilter.class), "aadGraphClient");
                try {
                    assertThat(client.getGroups(accessToken))
                        .containsExactlyInAnyOrder("group0", "group1", "group2", "group3");
                } catch (IOException e) {
                    throw new AssertionError("Could not read the mocked Graph group response", e);
                }
                mockServer.verify();

                mockServer.reset();
                mockServer.expect(requestTo(firstPage)).andRespond(withStatus(HttpStatus.NOT_FOUND));
                assertThrows(HttpClientErrorException.NotFound.class, () -> client.getGroups(accessToken));
                mockServer.verify();
            });
    }

    @Test
    void userPrincipalIsSerializable() throws ParseException, IOException, ClassNotFoundException {
        final File tmpOutputFile = File.createTempFile("test-user-principal", "txt");

        try (FileOutputStream fileOutputStream = new FileOutputStream(tmpOutputFile);
             ObjectOutputStream objectOutputStream = new ObjectOutputStream(fileOutputStream);
             FileInputStream fileInputStream = new FileInputStream(tmpOutputFile);
             ObjectInputStream objectInputStream = new ObjectInputStream(fileInputStream)) {

            final JWSObject jwsObject = JWSObject.parse(TestConstants.JWT_TOKEN);
            final JWTClaimsSet jwtClaimsSet = new JWTClaimsSet.Builder().subject("fake-subject").build();
            final UserPrincipal principal = new UserPrincipal("", jwsObject, jwtClaimsSet);

            objectOutputStream.writeObject(principal);

            final UserPrincipal serializedPrincipal = (UserPrincipal) objectInputStream.readObject();

            assertNotNull(serializedPrincipal, "Serialized UserPrincipal not null");
            assertTrue(StringUtils.hasText(serializedPrincipal.getKeyId()), "Serialized UserPrincipal kid not empty");
            assertNotNull(serializedPrincipal.getClaims(), "Serialized UserPrincipal claims not null.");
            assertTrue(serializedPrincipal.getClaims().size() > 0, "Serialized UserPrincipal claims not empty.");
        } finally {
            Files.deleteIfExists(tmpOutputFile.toPath());
        }
    }
}
