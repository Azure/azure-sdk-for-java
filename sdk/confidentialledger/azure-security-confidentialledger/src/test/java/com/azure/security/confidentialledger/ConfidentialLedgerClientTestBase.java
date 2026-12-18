// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.security.confidentialledger;

import com.azure.core.credential.AccessToken;
import com.azure.core.credential.TokenCredential;
import com.azure.core.credential.TokenRequestContext;
import com.azure.core.http.HttpClient;
import com.azure.core.http.HttpHeaderName;
import com.azure.core.http.netty.NettyAsyncHttpClientBuilder;
import com.azure.core.http.policy.BearerTokenAuthenticationPolicy;
import com.azure.core.http.policy.HttpLogDetailLevel;
import com.azure.core.http.policy.HttpLogOptions;
import com.azure.core.http.policy.HttpPipelinePolicy;
import com.azure.core.http.rest.RequestOptions;
import com.azure.core.http.rest.Response;
import com.azure.core.test.TestMode;
import com.azure.core.test.TestProxyTestBase;
import com.azure.core.test.models.TestProxyRecordingOptions;
import com.azure.core.test.models.TestProxySanitizer;
import com.azure.core.test.models.TestProxySanitizerType;
import com.azure.core.util.BinaryData;
import com.azure.core.util.Configuration;
import com.azure.core.util.CoreUtils;
import com.azure.core.util.logging.ClientLogger;
import com.azure.core.util.logging.LogLevel;
import com.azure.identity.AzurePipelinesCredential;
import com.azure.identity.AzurePipelinesCredentialBuilder;
import com.azure.identity.AzurePowerShellCredentialBuilder;
import com.azure.identity.DefaultAzureCredentialBuilder;
import com.azure.json.models.JsonElement;
import com.azure.json.models.JsonObject;
import com.azure.json.models.JsonString;
import com.azure.security.confidentialledger.certificate.ConfidentialLedgerCertificateClient;
import com.azure.security.confidentialledger.certificate.ConfidentialLedgerCertificateClientBuilder;
import io.netty.handler.ssl.SslContext;
import io.netty.handler.ssl.SslContextBuilder;
import org.junit.jupiter.api.Assertions;
import reactor.core.publisher.Mono;

import javax.net.ssl.SSLException;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class ConfidentialLedgerClientTestBase extends TestProxyTestBase {
    private static final ClientLogger LOGGER = new ClientLogger(ConfidentialLedgerClientTestBase.class);

    protected static final String TRANSACTION_ID = "transactionId";
    protected static final String COLLECTION_ID = "collectionId";
    protected static final String LEDGER_SCOPE = "https://confidential-ledger.azure.com/.default";
    protected static final BinaryData BINARY_DATA
        = BinaryData.fromString("{\"contents\":\"New ledger entry contents.\"}");

    protected ConfidentialLedgerClient confidentialLedgerClient;
    protected ConfidentialLedgerClientBuilder confidentialLedgerClientBuilder;
    protected ConfidentialLedgerCertificateClient confidentialLedgerCertificateClient;
    protected TokenCredential ledgerCredential;

    @Override
    protected void beforeTest() {
        ConfidentialLedgerCertificateClientBuilder confidentialLedgerCertificateClientBuilder
            = new ConfidentialLedgerCertificateClientBuilder()
                .certificateEndpoint(ConfidentialLedgerEnvironment.getConfidentialLedgerIdentityUrl())
                .httpLogOptions(new HttpLogOptions().setLogLevel(HttpLogDetailLevel.BODY));

        if (getTestMode() == TestMode.PLAYBACK) {
            confidentialLedgerCertificateClientBuilder.httpClient(interceptorManager.getPlaybackClient())
                .credential(request -> Mono.just(new AccessToken("this_is_a_token", OffsetDateTime.MAX)));
            addSanitizers();
        } else if (getTestMode() == TestMode.RECORD) {
            confidentialLedgerCertificateClientBuilder.addPolicy(interceptorManager.getRecordPolicy())
                .credential(new DefaultAzureCredentialBuilder().build());
            addSanitizers();
        } else if (getTestMode() == TestMode.LIVE) {
            AzurePipelinesCredential pipelineCredential
                = createPipelineCredential(Configuration.getGlobalConfiguration());
            confidentialLedgerCertificateClientBuilder.credential(
                pipelineCredential == null ? new AzurePowerShellCredentialBuilder().build() : pipelineCredential);
            ledgerCredential
                = pipelineCredential == null ? new DefaultAzureCredentialBuilder().build() : pipelineCredential;
        }

        confidentialLedgerCertificateClient = confidentialLedgerCertificateClientBuilder.buildClient();

        Response<BinaryData> ledgerIdentityWithResponse = confidentialLedgerCertificateClient
            .getLedgerIdentityWithResponse(ConfidentialLedgerEnvironment.getConfidentialLedgerName(), null);
        BinaryData identityResponse = ledgerIdentityWithResponse.getValue();

        JsonObject jsonObject = identityResponse.toObject(JsonObject.class);
        String ledgerTlsCertificate = ((JsonString) jsonObject.getProperty("ledgerTlsCertificate")).getValue();
        String body = ledgerTlsCertificate.replace("\n", "").replace("\r", "");
        if (getTestMode() == TestMode.RECORD) {
            interceptorManager.setProxyRecordingOptions(new TestProxyRecordingOptions()
                .setTransportOptions(new TestProxyRecordingOptions.ProxyTransport().settLSValidationCert(body)));
        }

        reactor.netty.http.client.HttpClient reactorClient = null;

        try {
            SslContext sslContext = SslContextBuilder.forClient()
                .trustManager(new ByteArrayInputStream(ledgerTlsCertificate.getBytes(StandardCharsets.UTF_8)))
                .build();
            reactorClient = reactor.netty.http.client.HttpClient.create()
                .secure(sslContextSpec -> sslContextSpec.sslContext(sslContext));
        } catch (SSLException ex) {
            LOGGER.log(LogLevel.VERBOSE, () -> "Caught SSL exception", ex);
            Assertions.fail();
        }

        HttpClient httpClient = new NettyAsyncHttpClientBuilder(reactorClient).wiretap(true).build();

        confidentialLedgerClientBuilder = new ConfidentialLedgerClientBuilder()
            .ledgerEndpoint(ConfidentialLedgerEnvironment.getConfidentialLedgerUrl())
            .httpLogOptions(new HttpLogOptions().setLogLevel(HttpLogDetailLevel.BASIC));

        if (getTestMode() == TestMode.PLAYBACK) {
            confidentialLedgerClientBuilder.httpClient(interceptorManager.getPlaybackClient())
                .addPolicy(
                    createTestAuthPolicy(request -> Mono.just(new AccessToken("this_is_a_token", OffsetDateTime.MAX))));
            addSanitizers();
        } else if (getTestMode() == TestMode.RECORD) {
            ledgerCredential = new DefaultAzureCredentialBuilder().build();
            confidentialLedgerClientBuilder.addPolicy(interceptorManager.getRecordPolicy())
                .httpClient(httpClient)
                .addPolicy(createTestAuthPolicy(ledgerCredential));
            addSanitizers();
        } else if (getTestMode() == TestMode.LIVE) {
            confidentialLedgerClientBuilder
                .addPolicy(new BearerTokenAuthenticationPolicy(ledgerCredential, LEDGER_SCOPE))
                .httpClient(httpClient);
        }
        confidentialLedgerClient = confidentialLedgerClientBuilder.buildClient();
    }

    private static AzurePipelinesCredential createPipelineCredential(Configuration configuration) {
        // AzurePowerShell@5 exports this ID when it authenticates with workload identity federation.
        String serviceConnectionId = configuration.get("AZURESUBSCRIPTION_SERVICE_CONNECTION_ID");
        if (CoreUtils.isNullOrEmpty(serviceConnectionId)) {
            return null;
        }

        String systemAccessToken = configuration.get("SYSTEM_ACCESSTOKEN");
        if (systemAccessToken == null || systemAccessToken.trim().isEmpty()) {
            throw new IllegalArgumentException("SYSTEM_ACCESSTOKEN is required for federated ledger tests.");
        }

        return new AzurePipelinesCredentialBuilder().configuration(configuration)
            .serviceConnectionId(serviceConnectionId)
            .clientId(configuration.get("AZURESUBSCRIPTION_CLIENT_ID"))
            .tenantId(configuration.get("AZURESUBSCRIPTION_TENANT_ID"))
            .systemAccessToken(systemAccessToken)
            .build();
    }

    private void addSanitizers() {
        interceptorManager.addSanitizers(Arrays.asList(
            new TestProxySanitizer("(?<=/ledgerIdentity/)([^/?]+)", "java-sdk-live-tests-ledger",
                TestProxySanitizerType.URL),
            new TestProxySanitizer("(?<=/app/users/)([^/?]+)", "d958292f-5b70-4b66-9502-562217cc7eaa",
                TestProxySanitizerType.URL),
            new TestProxySanitizer("(?<=/app/ledgerUsers/)([^/?]+)", "sanitized-user-oid",
                TestProxySanitizerType.URL)));
    }

    /**
     * Posts and asserts that an entry was added.  Useful for tests that require a ledger entry.
     *
     * @return The transaction id associated with the ledger entry.
     */
    protected String postLedgerEntry() throws IOException {
        // Arrange
        final RequestOptions options = new RequestOptions();
        final String contents = BINARY_DATA.toString();

        // Act
        final Response<BinaryData> response
            = confidentialLedgerClient.createLedgerEntryWithResponse(BINARY_DATA, options);

        // Assert
        assertEquals(200, response.getStatusCode());

        JsonObject jsonObject = response.getValue().toObject(JsonObject.class);
        JsonElement collectionIdNode = jsonObject.getProperty("collectionId");

        assertNotNull(collectionIdNode);
        assertEquals("subledger:0", ((JsonString) collectionIdNode).getValue());

        String transactionId
            = response.getHeaders().get(HttpHeaderName.fromString("x-ms-ccf-transaction-id")).getValue();

        assertNotNull(transactionId, "transaction id should exist on headers.");

        return transactionId;
    }

    /**
     * Creates an auth policy that adds a Bearer token without checking the HTTPS scheme.
     * This is needed because the test proxy runs on HTTP, and BearerTokenAuthenticationPolicy
     * refuses to send tokens over non-HTTPS connections.
     */
    private static HttpPipelinePolicy createTestAuthPolicy(TokenCredential credential) {
        return (context, next) -> {
            TokenRequestContext tokenRequestContext = new TokenRequestContext().addScopes(LEDGER_SCOPE);
            return credential.getToken(tokenRequestContext).flatMap(token -> {
                context.getHttpRequest().getHeaders().set(HttpHeaderName.AUTHORIZATION, "Bearer " + token.getToken());
                return next.process();
            });
        };
    }
}
