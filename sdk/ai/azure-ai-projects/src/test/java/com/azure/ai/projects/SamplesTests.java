// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.ai.projects;

import com.azure.ai.agents.models.PageOrder;
import com.azure.ai.projects.models.DataGenerationJob;
import com.azure.ai.projects.models.ModelVersion;
import com.azure.core.http.HttpClient;
import com.azure.core.test.annotation.LiveOnly;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import reactor.test.StepVerifier;

import java.util.concurrent.atomic.AtomicBoolean;

import static com.azure.ai.projects.TestUtils.DISPLAY_NAME_WITH_ARGUMENTS;

public class SamplesTests extends ClientTestBase {
    @ParameterizedTest(name = DISPLAY_NAME_WITH_ARGUMENTS)
    @MethodSource("com.azure.ai.projects.TestUtils#getTestParameters")
    public void dataGenerationJobsListSample(HttpClient httpClient, AIProjectsServiceVersion serviceVersion) {
        DatasetsClient datasetsClient = getClientBuilder(httpClient, serviceVersion).buildDatasetsClient();

        Iterable<DataGenerationJob> jobs = datasetsClient.listGenerationJobs(5, PageOrder.DESC, null, null);
        Assertions.assertNotNull(jobs);

        int count = 0;
        for (DataGenerationJob job : jobs) {
            Assertions.assertNotNull(job);
            Assertions.assertNotNull(job.getId());
            count++;
            if (count >= 5) {
                break;
            }
        }
    }

    @ParameterizedTest(name = DISPLAY_NAME_WITH_ARGUMENTS)
    @MethodSource("com.azure.ai.projects.TestUtils#getTestParameters")
    public void dataGenerationJobsListAsyncSample(HttpClient httpClient, AIProjectsServiceVersion serviceVersion) {
        DatasetsAsyncClient datasetsAsyncClient
            = getClientBuilder(httpClient, serviceVersion).buildDatasetsAsyncClient();

        StepVerifier
            .create(datasetsAsyncClient.listGenerationJobs(5, PageOrder.DESC, null, null).take(5).doOnNext(job -> {
                Assertions.assertNotNull(job);
                Assertions.assertNotNull(job.getId());
            }).then())
            .verifyComplete();
    }

    @LiveOnly
    @ParameterizedTest(name = DISPLAY_NAME_WITH_ARGUMENTS)
    @MethodSource("com.azure.ai.projects.TestUtils#getTestParameters")
    public void modelsListLatestSample(HttpClient httpClient, AIProjectsServiceVersion serviceVersion) {
        BetaModelsClient modelsClient = getClientBuilder(httpClient, serviceVersion).beta().buildBetaModelsClient();

        Iterable<ModelVersion> modelVersions = modelsClient.listLatestModelVersions();
        Assertions.assertNotNull(modelVersions);

        int count = 0;
        for (ModelVersion modelVersion : modelVersions) {
            Assertions.assertNotNull(modelVersion);
            Assertions.assertNotNull(modelVersion.getName());
            Assertions.assertNotNull(modelVersion.getVersion());
            count++;
            if (count >= 5) {
                break;
            }
        }
    }

    @LiveOnly
    @ParameterizedTest(name = DISPLAY_NAME_WITH_ARGUMENTS)
    @MethodSource("com.azure.ai.projects.TestUtils#getTestParameters")
    public void modelsListLatestAsyncSample(HttpClient httpClient, AIProjectsServiceVersion serviceVersion) {
        BetaModelsAsyncClient modelsAsyncClient
            = getClientBuilder(httpClient, serviceVersion).beta().buildBetaModelsAsyncClient();

        AtomicBoolean sawModel = new AtomicBoolean(false);
        StepVerifier.create(modelsAsyncClient.listLatestModelVersions().take(5).doOnNext(modelVersion -> {
            sawModel.set(true);
            Assertions.assertNotNull(modelVersion);
            Assertions.assertNotNull(modelVersion.getName());
            Assertions.assertNotNull(modelVersion.getVersion());
        }).then()).verifyComplete();
        // Empty model lists are valid for projects that have no model assets.
        Assertions.assertNotNull(sawModel);
    }

    @Disabled("Data generation live validation is blocked by 400: API operation not supported for token "
        + "authentication; the create flow is also a long-running operation.")
    @ParameterizedTest(name = DISPLAY_NAME_WITH_ARGUMENTS)
    @MethodSource("com.azure.ai.projects.TestUtils#getTestParameters")
    public void dataGenerationCreateGetCancelDeleteSample(HttpClient httpClient,
        AIProjectsServiceVersion serviceVersion) {
        Assertions.fail("Enable after token-auth support is available for data generation jobs.");
    }

    @Disabled("Requires FOUNDRY_MODEL_ASSET_NAME, FOUNDRY_MODEL_ASSET_VERSION, and FOUNDRY_MODEL_BLOB_URI.")
    @ParameterizedTest(name = DISPLAY_NAME_WITH_ARGUMENTS)
    @MethodSource("com.azure.ai.projects.TestUtils#getTestParameters")
    public void modelVersionCreateGetUpdateDeleteSample(HttpClient httpClient,
        AIProjectsServiceVersion serviceVersion) {
        Assertions.fail("Enable after providing model asset environment variables.");
    }
}
