// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.ai.projects;

import com.azure.ai.agents.models.PageOrder;
import com.azure.ai.projects.models.AgentInsight;
import com.azure.ai.projects.models.AgentInsightRun;
import com.azure.ai.projects.models.AgentInsightRunTrigger;
import com.azure.ai.projects.models.AgentInsightSeverity;
import com.azure.ai.projects.models.AgentInsightStatus;
import com.azure.ai.projects.models.JobStatus;
import com.azure.ai.projects.models.ListAgentInsightRunsOptions;
import com.azure.ai.projects.models.ListAgentInsightsOptions;
import com.azure.core.credential.AccessToken;
import com.azure.core.credential.TokenCredential;
import com.azure.core.credential.TokenRequestContext;
import com.azure.core.http.HttpClient;
import com.azure.core.http.HttpHeaderName;
import com.azure.core.http.HttpHeaders;
import com.azure.core.http.HttpMethod;
import com.azure.core.http.HttpPipeline;
import com.azure.core.http.HttpPipelineBuilder;
import com.azure.core.http.HttpPipelineCallContext;
import com.azure.core.http.HttpPipelineNextPolicy;
import com.azure.core.http.HttpRequest;
import com.azure.core.http.HttpResponse;
import com.azure.core.http.policy.HttpPipelinePolicy;
import com.azure.core.http.rest.RequestOptions;
import com.azure.core.http.rest.Response;
import com.azure.core.test.http.MockHttpResponse;
import com.azure.core.test.utils.MockTokenCredential;
import com.azure.core.util.BinaryData;
import com.azure.core.util.Context;
import com.azure.core.util.UrlBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class FoundryFeaturesHeaderVerificationTest {
    private static final HttpHeaderName FOUNDRY_FEATURES = HttpHeaderName.fromString("Foundry-Features");
    private static final HttpHeaderName CUSTOM_PIPELINE_HEADER = HttpHeaderName.fromString("X-Custom-Pipeline");
    private static final String CUSTOM_PIPELINE_VALUE = "custom-pipeline";

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    public void agentInsightListOptionsPreserveFiltersAcrossPages(boolean async) throws UnsupportedEncodingException {
        RecordingHttpClient httpClient
            = new RecordingHttpClient(FoundryFeaturesHeaderVerificationTest::agentInsightListResponse);
        AIProjectClientBuilder builder = createBuilder(httpClient);
        ListAgentInsightsOptions options = new ListAgentInsightsOptions("monitor").setAfter("start")
            .setBefore("end")
            .setLimit(2)
            .setOrder(PageOrder.ASC)
            .setCategories(Arrays.asList("latency", "quality"))
            .setSeverities(Arrays.asList(AgentInsightSeverity.HIGH, AgentInsightSeverity.MEDIUM))
            .setStatuses(Arrays.asList(AgentInsightStatus.RESOLVED))
            .setIncludeDetails(true);

        List<String> ids = async
            ? builder.buildAgentInsightMonitorsAsyncClient()
                .listAgentInsights(options)
                .map(AgentInsight::getId)
                .collectList()
                .block()
            : builder.buildAgentInsightMonitorsClient()
                .listAgentInsights(options)
                .stream()
                .map(AgentInsight::getId)
                .collect(Collectors.toList());

        assertEquals(Arrays.asList("first", "second"), ids);
        assertAgentInsightListRequests(httpClient, "insights");
        for (HttpRequest request : httpClient.requests) {
            String query = URLDecoder.decode(request.getUrl().getQuery(), StandardCharsets.UTF_8.name());
            assertTrue(query.contains("categories=latency,quality"));
            assertTrue(query.contains("severities=high,medium"));
            assertTrue(query.contains("statuses=resolved"));
            assertTrue(query.contains("include_details=true"));
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    public void agentInsightRunListOptionsPreserveFiltersAcrossPages(boolean async) {
        RecordingHttpClient httpClient
            = new RecordingHttpClient(FoundryFeaturesHeaderVerificationTest::agentInsightListResponse);
        AIProjectClientBuilder builder = createBuilder(httpClient);
        ListAgentInsightRunsOptions options = new ListAgentInsightRunsOptions("monitor").setAfter("start")
            .setBefore("end")
            .setLimit(2)
            .setOrder(PageOrder.ASC)
            .setStatus(JobStatus.SUCCEEDED)
            .setTrigger(AgentInsightRunTrigger.SCHEDULED);

        List<String> ids = async
            ? builder.buildAgentInsightMonitorsAsyncClient()
                .listAgentInsightRuns(options)
                .map(AgentInsightRun::getId)
                .collectList()
                .block()
            : builder.buildAgentInsightMonitorsClient()
                .listAgentInsightRuns(options)
                .stream()
                .map(AgentInsightRun::getId)
                .collect(Collectors.toList());

        assertEquals(Arrays.asList("first", "second"), ids);
        assertAgentInsightListRequests(httpClient, "runs");
        for (HttpRequest request : httpClient.requests) {
            assertEquals("succeeded", UrlBuilder.parse(request.getUrl()).getQuery().get("status"));
            assertEquals("scheduled", UrlBuilder.parse(request.getUrl()).getQuery().get("trigger"));
        }
    }

    private static HttpResponse agentInsightListResponse(HttpRequest request) {
        boolean first = "start".equals(UrlBuilder.parse(request.getUrl()).getQuery().get("after"));
        return jsonResponse(request, "{\"data\":[{\"id\":\"" + (first ? "first" : "second")
            + "\"}],\"last_id\":\"next\",\"has_more\":" + first + "}");
    }

    private static void assertAgentInsightListRequests(RecordingHttpClient httpClient, String collection) {
        assertEquals(2, httpClient.requests.size());
        assertEquals("start", UrlBuilder.parse(httpClient.requests.get(0).getUrl()).getQuery().get("after"));
        assertEquals("next", UrlBuilder.parse(httpClient.requests.get(1).getUrl()).getQuery().get("after"));
        for (HttpRequest request : httpClient.requests) {
            assertEquals(HttpMethod.GET, request.getHttpMethod());
            assertEquals("/api/projects/project/agent_insight_monitors/monitor/" + collection,
                request.getUrl().getPath());
            assertEquals("end", UrlBuilder.parse(request.getUrl()).getQuery().get("before"));
            assertEquals("2", UrlBuilder.parse(request.getUrl()).getQuery().get("limit"));
            assertEquals("asc", UrlBuilder.parse(request.getUrl()).getQuery().get("order"));
            assertNull(request.getHeaders().getValue(FOUNDRY_FEATURES));
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    public void skillDeletesDiscardBodyAndPreserveResponse(boolean version) {
        RecordingHttpClient httpClient = new RecordingHttpClient(
            request -> jsonResponse(request, "{\"id\":\"skill-1\",\"name\":\"skill\",\"deleted\":true}"));
        SkillsClient client = createBuilder(httpClient).allowPreview(true).buildSkillsClient();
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
        assertEquals("Skills=V1Preview", foundryFeatures(httpClient));

        if (version) {
            client.deleteSkillVersion("skill", "1");
        } else {
            client.deleteSkill("skill");
        }
        assertEquals(2, httpClient.requests.size());
    }

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    public void skillAsyncDeletesDiscardBodyAndComplete(boolean version) {
        RecordingHttpClient httpClient = new RecordingHttpClient(
            request -> jsonResponse(request, "{\"id\":\"skill-1\",\"name\":\"skill\",\"deleted\":true}"));
        SkillsAsyncClient client = createBuilder(httpClient).allowPreview(true).buildSkillsAsyncClient();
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
        assertEquals("Skills=V1Preview", foundryFeatures(httpClient));

        StepVerifier.create(version ? client.deleteSkillVersion("skill", "1") : client.deleteSkill("skill"))
            .verifyComplete();
        assertEquals(2, httpClient.requests.size());
    }

    @Test
    public void allowPreviewAddsAreaSpecificHeaders() {
        RecordingHttpClient httpClient = new RecordingHttpClient();
        AIProjectClientBuilder builder = createBuilder(httpClient).allowPreview(true);

        builder.beta().buildBetaModelsClient().getModelVersionWithResponse("model", "1", new RequestOptions());
        assertEquals("Models=V1Preview", foundryFeatures(httpClient));

        builder.beta().buildBetaRedTeamsClient().getRedTeamWithResponse("red-team", new RequestOptions());
        assertEquals("RedTeams=V1Preview", foundryFeatures(httpClient));

        builder.beta()
            .buildBetaEvaluationTaxonomiesClient()
            .getEvaluationTaxonomyWithResponse("taxonomy", new RequestOptions());
        assertEquals("Evaluations=V1Preview", foundryFeatures(httpClient));

        builder.beta()
            .buildBetaEvaluatorsClient()
            .getCredentialsWithResponse("evaluator", "1", BinaryData.fromString("{}"), new RequestOptions());
        assertEquals("Evaluations=V1Preview", foundryFeatures(httpClient));

        builder.beta().buildBetaInsightsClient().getInsightWithResponse("insight", new RequestOptions());
        assertEquals("Insights=V1Preview", foundryFeatures(httpClient));

        builder.beta().buildBetaSchedulesClient().getScheduleWithResponse("schedule", new RequestOptions());
        assertEquals("Schedules=V1Preview", foundryFeatures(httpClient));

        builder.beta().buildBetaRoutinesClient().getRoutineWithResponse("routine", new RequestOptions());
        assertEquals("Routines=V2Preview", foundryFeatures(httpClient));

        builder.buildSkillsClient().getSkillWithResponse("skill", new RequestOptions());
        assertEquals("Skills=V1Preview", foundryFeatures(httpClient));

        builder.buildDatasetsClient().getGenerationJobWithResponse("job", new RequestOptions());
        assertEquals("DataGenerationJobs=V1Preview", foundryFeatures(httpClient));

        builder.buildEvaluationRulesClient()
            .createOrUpdateEvaluationRuleWithResponse("rule", BinaryData.fromString("{}"), new RequestOptions());
        assertEquals("Evaluations=V1Preview", foundryFeatures(httpClient));
    }

    @Test
    public void betaClientsAddAreaSpecificHeadersByDefault() {
        RecordingHttpClient httpClient = new RecordingHttpClient();
        AIProjectClientBuilder builder = createBuilder(httpClient);

        builder.beta().buildBetaModelsClient().getModelVersionWithResponse("model", "1", new RequestOptions());
        assertEquals("Models=V1Preview", foundryFeatures(httpClient));

        builder.beta().buildBetaRedTeamsClient().getRedTeamWithResponse("red-team", new RequestOptions());
        assertEquals("RedTeams=V1Preview", foundryFeatures(httpClient));

        builder.beta()
            .buildBetaEvaluationTaxonomiesClient()
            .getEvaluationTaxonomyWithResponse("taxonomy", new RequestOptions());
        assertEquals("Evaluations=V1Preview", foundryFeatures(httpClient));

        builder.beta()
            .buildBetaEvaluatorsClient()
            .getCredentialsWithResponse("evaluator", "1", BinaryData.fromString("{}"), new RequestOptions());
        assertEquals("Evaluations=V1Preview", foundryFeatures(httpClient));

        builder.beta().buildBetaInsightsClient().getInsightWithResponse("insight", new RequestOptions());
        assertEquals("Insights=V1Preview", foundryFeatures(httpClient));

        builder.beta().buildBetaSchedulesClient().getScheduleWithResponse("schedule", new RequestOptions());
        assertEquals("Schedules=V1Preview", foundryFeatures(httpClient));

        builder.beta().buildBetaRoutinesClient().getRoutineWithResponse("routine", new RequestOptions());
        assertEquals("Routines=V2Preview", foundryFeatures(httpClient));

        builder.buildSkillsClient().getSkillWithResponse("skill", new RequestOptions());
        assertNull(foundryFeatures(httpClient));

    }

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    public void agentInsightClientsDoNotAddPreviewHeaders(boolean allowPreview) {
        RecordingHttpClient httpClient = new RecordingHttpClient();
        AIProjectClientBuilder builder = createBuilder(httpClient).allowPreview(allowPreview);

        builder.buildAgentInsightMonitorsClient().getAgentInsightMonitorWithResponse("monitor", new RequestOptions());
        assertNull(foundryFeatures(httpClient));

        builder.buildAgentInsightMonitorsAsyncClient()
            .getAgentInsightMonitorWithResponse("monitor", new RequestOptions())
            .block();
        assertNull(foundryFeatures(httpClient));
    }

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    public void skillClientsOnlyAddPreviewHeaderWhenAllowed(boolean allowPreview) {
        RecordingHttpClient httpClient = new RecordingHttpClient();
        AIProjectClientBuilder builder = createBuilder(httpClient).allowPreview(allowPreview);
        String expectedHeader = allowPreview ? "Skills=V1Preview" : null;

        builder.buildSkillsClient().getSkillWithResponse("skill", new RequestOptions());
        assertEquals(expectedHeader, foundryFeatures(httpClient));

        builder.buildSkillsAsyncClient().getSkillWithResponse("skill", new RequestOptions()).block();
        assertEquals(expectedHeader, foundryFeatures(httpClient));
    }

    @Test
    public void betaHeaderDoesNotLeakToGaClientBuiltFromSameBuilder() {
        RecordingHttpClient httpClient = new RecordingHttpClient();
        AIProjectClientBuilder builder = createBuilder(httpClient);

        builder.beta().buildBetaModelsClient().getModelVersionWithResponse("model", "1", new RequestOptions());
        assertEquals("Models=V1Preview", foundryFeatures(httpClient));

        // Beta clients temporarily add their required Foundry-Features policy while their pipeline is being built.
        // The policy must not remain on the reusable builder, otherwise a later non-beta client built from the same
        // builder would silently inherit a beta opt-in header despite allowPreview defaulting to false for GA clients.
        builder.buildEvaluationRulesClient()
            .createOrUpdateEvaluationRuleWithResponse("rule", BinaryData.fromString("{}"), new RequestOptions());
        assertNull(foundryFeatures(httpClient));

        builder.buildDatasetsClient().getGenerationJobWithResponse("job", new RequestOptions());
        assertNull(foundryFeatures(httpClient));

        builder.buildDatasetsAsyncClient().getGenerationJobWithResponse("job", new RequestOptions()).block();
        assertNull(foundryFeatures(httpClient));
    }

    @Test
    public void allowPreviewDoesNotOverrideExplicitHeader() {
        RecordingHttpClient httpClient = new RecordingHttpClient();
        String explicitHeader = "Insights=V1Preview";
        RequestOptions requestOptions = new RequestOptions().setHeader(FOUNDRY_FEATURES, explicitHeader);

        AIProjectClientBuilder builder = createBuilder(httpClient).allowPreview(true);
        builder.buildDatasetsClient().getGenerationJobWithResponse("job", requestOptions);

        assertEquals(explicitHeader, foundryFeatures(httpClient));

        builder.buildDatasetsAsyncClient().getGenerationJobWithResponse("job", requestOptions).block();

        assertEquals(explicitHeader, foundryFeatures(httpClient));
    }

    @Test
    public void allowPreviewFalseDoesNotAddGaHeader() {
        RecordingHttpClient httpClient = new RecordingHttpClient();

        createBuilder(httpClient).allowPreview(false)
            .buildEvaluationRulesClient()
            .createOrUpdateEvaluationRuleWithResponse("rule", BinaryData.fromString("{}"), new RequestOptions());

        assertNull(foundryFeatures(httpClient));
    }

    @Test
    public void datasetClientsDoNotAddPreviewHeadersByDefault() {
        RecordingHttpClient httpClient = new RecordingHttpClient();
        AIProjectClientBuilder builder = createBuilder(httpClient);
        DatasetsClient datasetsClient = builder.buildDatasetsClient();
        DatasetsAsyncClient datasetsAsyncClient = builder.buildDatasetsAsyncClient();

        datasetsClient.getGenerationJobWithResponse("job", new RequestOptions());
        assertNull(foundryFeatures(httpClient));

        datasetsAsyncClient.getGenerationJobWithResponse("job", new RequestOptions()).block();
        assertNull(foundryFeatures(httpClient));

        datasetsClient.getDatasetVersionWithResponse("dataset", "1", new RequestOptions());
        assertNull(foundryFeatures(httpClient));

        datasetsAsyncClient.getDatasetVersionWithResponse("dataset", "1", new RequestOptions()).block();
        assertNull(foundryFeatures(httpClient));
    }

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    public void dataGenerationPreviewOptInPreservesCustomPipeline(boolean allowPreview) {
        RecordingHttpClient httpClient = new RecordingHttpClient();
        HttpPipeline customPipeline = createCustomPipeline(httpClient);
        int originalPolicyCount = customPipeline.getPolicyCount();
        AIProjectClientBuilder builder = createBuilder(customPipeline).allowPreview(allowPreview);
        String expectedHeader = allowPreview ? "DataGenerationJobs=V1Preview" : null;

        builder.buildDatasetsClient().getGenerationJobWithResponse("job", new RequestOptions());
        assertEquals(expectedHeader, foundryFeatures(httpClient));
        assertEquals(CUSTOM_PIPELINE_VALUE, customPipelineHeader(httpClient));

        builder.buildDatasetsAsyncClient().getGenerationJobWithResponse("job", new RequestOptions()).block();
        assertEquals(expectedHeader, foundryFeatures(httpClient));
        assertEquals(CUSTOM_PIPELINE_VALUE, customPipelineHeader(httpClient));
        assertEquals(originalPolicyCount, customPipeline.getPolicyCount());

        builder.buildConnectionsClient().getConnectionWithResponse("connection", false, new RequestOptions());
        assertNull(foundryFeatures(httpClient));
        assertEquals(CUSTOM_PIPELINE_VALUE, customPipelineHeader(httpClient));
    }

    @Test
    public void allowPreviewUsesBuiltClientFeatureHeaderWithoutPathMatching() {
        RecordingHttpClient httpClient = new RecordingHttpClient();

        createBuilder(httpClient).endpoint("https://localhost:8080/api/projects/project/evaluations/evaluation")
            .allowPreview(true)
            .buildDatasetsClient()
            .getGenerationJobWithResponse("job", new RequestOptions());

        assertEquals("DataGenerationJobs=V1Preview", foundryFeatures(httpClient));
    }

    @Test
    public void betaClientWithCustomPipelineAddsFoundryHeaderAndPreservesPipeline() {
        RecordingHttpClient httpClient = new RecordingHttpClient();
        HttpPipeline customPipeline = createCustomPipeline(httpClient);
        int originalPolicyCount = customPipeline.getPolicyCount();

        createBuilder(customPipeline).beta()
            .buildBetaModelsClient()
            .getModelVersionWithResponse("model", "1", new RequestOptions());

        assertEquals("Models=V1Preview", foundryFeatures(httpClient));
        assertEquals(CUSTOM_PIPELINE_VALUE, customPipelineHeader(httpClient));
        assertEquals(originalPolicyCount, customPipeline.getPolicyCount());
    }

    @Test
    public void customPipelineDoesNotAddEvaluationRuleHeaderUnlessAllowPreview() {
        RecordingHttpClient httpClient = new RecordingHttpClient();
        HttpPipeline customPipeline = createCustomPipeline(httpClient);

        createBuilder(customPipeline).buildEvaluationRulesClient()
            .createOrUpdateEvaluationRuleWithResponse("rule", BinaryData.fromString("{}"), new RequestOptions());

        assertNull(foundryFeatures(httpClient));
        assertEquals(CUSTOM_PIPELINE_VALUE, customPipelineHeader(httpClient));

        createBuilder(customPipeline).allowPreview(true)
            .buildEvaluationRulesClient()
            .createOrUpdateEvaluationRuleWithResponse("rule", BinaryData.fromString("{}"), new RequestOptions());

        assertEquals("Evaluations=V1Preview", foundryFeatures(httpClient));
        assertEquals(CUSTOM_PIPELINE_VALUE, customPipelineHeader(httpClient));
    }

    @Test
    public void customPipelineDoesNotOverrideExplicitFoundryHeader() {
        RecordingHttpClient httpClient = new RecordingHttpClient();
        String explicitHeader = "Insights=V1Preview";
        RequestOptions requestOptions = new RequestOptions().setHeader(FOUNDRY_FEATURES, explicitHeader);

        AIProjectClientBuilder builder = createBuilder(createCustomPipeline(httpClient)).allowPreview(true);
        builder.buildDatasetsClient().getGenerationJobWithResponse("job", requestOptions);

        assertEquals(explicitHeader, foundryFeatures(httpClient));
        assertEquals(CUSTOM_PIPELINE_VALUE, customPipelineHeader(httpClient));

        builder.buildDatasetsAsyncClient().getGenerationJobWithResponse("job", requestOptions).block();

        assertEquals(explicitHeader, foundryFeatures(httpClient));
        assertEquals(CUSTOM_PIPELINE_VALUE, customPipelineHeader(httpClient));
    }

    @Test
    public void openAIClientsUseCustomPipeline() {
        RecordingHttpClient httpClient = newOpenAIRecordingHttpClient();
        AIProjectClientBuilder builder = createBuilder(createCustomPipeline(httpClient));

        builder.buildOpenAIClient().models().list();
        assertEquals(CUSTOM_PIPELINE_VALUE, customPipelineHeader(httpClient));
        assertNull(foundryFeatures(httpClient));

        builder.buildAgentScopedOpenAIClient("agent").models().list();
        assertEquals(CUSTOM_PIPELINE_VALUE, customPipelineHeader(httpClient));
        assertNull(foundryFeatures(httpClient));
    }

    @Test
    public void openAIAsyncClientUsesAsyncTokenAcquisition() {
        RecordingHttpClient httpClient = newOpenAIRecordingHttpClient();
        new AIProjectClientBuilder().endpoint("https://localhost:8080/api/projects/project")
            .credential(new PathVerifyingCredential(false))
            .httpClient(httpClient)
            .serviceVersion(AIProjectsServiceVersion.V1)
            .buildOpenAIAsyncClient()
            .models()
            .list()
            .join();

        assertEquals("Bearer async-token",
            httpClient.getLastRequest().getHeaders().getValue(HttpHeaderName.AUTHORIZATION));
    }

    @Test
    public void openAIClientUsesSynchronousTokenAcquisition() {
        RecordingHttpClient httpClient = newOpenAIRecordingHttpClient();
        new AIProjectClientBuilder().endpoint("https://localhost:8080/api/projects/project")
            .credential(new PathVerifyingCredential(true))
            .httpClient(httpClient)
            .serviceVersion(AIProjectsServiceVersion.V1)
            .buildOpenAIClient()
            .models()
            .list();

        assertEquals("Bearer sync-token",
            httpClient.getLastRequest().getHeaders().getValue(HttpHeaderName.AUTHORIZATION));
    }

    private static RecordingHttpClient newOpenAIRecordingHttpClient() {
        return new RecordingHttpClient(FoundryFeaturesHeaderVerificationTest::openAIResponse);
    }

    private static AIProjectClientBuilder createBuilder(RecordingHttpClient httpClient) {
        return new AIProjectClientBuilder().endpoint("https://localhost:8080/api/projects/project")
            .credential(new MockTokenCredential())
            .httpClient(httpClient)
            .serviceVersion(AIProjectsServiceVersion.V1);
    }

    private static AIProjectClientBuilder createBuilder(HttpPipeline pipeline) {
        return new AIProjectClientBuilder().endpoint("https://localhost:8080/api/projects/project")
            .credential(new MockTokenCredential())
            .pipeline(pipeline)
            .serviceVersion(AIProjectsServiceVersion.V1);
    }

    private static HttpPipeline createCustomPipeline(RecordingHttpClient httpClient) {
        return new HttpPipelineBuilder().httpClient(httpClient).policies(new CustomPipelinePolicy()).build();
    }

    private static String foundryFeatures(RecordingHttpClient httpClient) {
        return httpClient.getLastRequest().getHeaders().getValue(FOUNDRY_FEATURES);
    }

    private static String customPipelineHeader(RecordingHttpClient httpClient) {
        return httpClient.getLastRequest().getHeaders().getValue(CUSTOM_PIPELINE_HEADER);
    }

    private static HttpResponse openAIResponse(HttpRequest request) {
        String path = request.getUrl().getPath();
        String responseBody = path.endsWith("/models") ? "{\"data\":[],\"object\":\"list\"}" : "{}";
        return jsonResponse(request, responseBody);
    }

    private static HttpResponse jsonResponse(HttpRequest request, String responseBody) {
        HttpHeaders responseHeaders
            = new HttpHeaders().set(HttpHeaderName.fromString("Content-Type"), "application/json");
        return new MockHttpResponse(request, 200, responseHeaders, responseBody.getBytes(StandardCharsets.UTF_8));
    }

    private static final class CustomPipelinePolicy implements HttpPipelinePolicy {
        @Override
        public Mono<HttpResponse> process(HttpPipelineCallContext context, HttpPipelineNextPolicy next) {
            context.getHttpRequest().getHeaders().set(CUSTOM_PIPELINE_HEADER, CUSTOM_PIPELINE_VALUE);
            return next.process();
        }
    }

    private static final class PathVerifyingCredential implements TokenCredential {
        private final boolean synchronous;

        private PathVerifyingCredential(boolean synchronous) {
            this.synchronous = synchronous;
        }

        @Override
        public Mono<AccessToken> getToken(TokenRequestContext request) {
            if (synchronous) {
                return Mono.error(new AssertionError("The asynchronous token API must not be called."));
            }
            return Mono.just(new AccessToken("async-token", OffsetDateTime.now().plusHours(1)));
        }

        @Override
        public AccessToken getTokenSync(TokenRequestContext request) {
            if (!synchronous) {
                throw new AssertionError("The synchronous token API must not be called.");
            }
            return new AccessToken("sync-token", OffsetDateTime.now().plusHours(1));
        }
    }

    private static final class RecordingHttpClient implements HttpClient {
        private final List<HttpRequest> requests = new ArrayList<>();
        private final Function<HttpRequest, HttpResponse> responseFactory;

        private RecordingHttpClient() {
            this(request -> jsonResponse(request, "{}"));
        }

        private RecordingHttpClient(Function<HttpRequest, HttpResponse> responseFactory) {
            this.responseFactory = responseFactory;
        }

        @Override
        public Mono<HttpResponse> send(HttpRequest request) {
            this.requests.add(request);
            return Mono.just(responseFactory.apply(request));
        }

        @Override
        public Mono<HttpResponse> send(HttpRequest request, Context context) {
            return send(request);
        }

        HttpRequest getLastRequest() {
            return this.requests.get(this.requests.size() - 1);
        }
    }
}
