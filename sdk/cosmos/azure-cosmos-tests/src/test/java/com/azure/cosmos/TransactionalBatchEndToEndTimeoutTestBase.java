// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.cosmos;

import com.azure.cosmos.implementation.Configs;
import com.azure.cosmos.implementation.HttpConstants;
import com.azure.cosmos.implementation.OperationCancelledException;
import com.azure.cosmos.implementation.directconnectivity.Protocol;
import com.azure.cosmos.models.CosmosBatch;
import com.azure.cosmos.models.CosmosBatchRequestOptions;
import com.azure.cosmos.models.CosmosBatchResponse;
import com.azure.cosmos.models.CosmosRequestOptions;
import com.azure.cosmos.models.PartitionKey;
import com.azure.cosmos.rx.TestSuiteBase;
import com.azure.cosmos.test.faultinjection.FaultInjectionConditionBuilder;
import com.azure.cosmos.test.faultinjection.FaultInjectionConnectionType;
import com.azure.cosmos.test.faultinjection.FaultInjectionOperationType;
import com.azure.cosmos.test.faultinjection.FaultInjectionResultBuilders;
import com.azure.cosmos.test.faultinjection.FaultInjectionRule;
import com.azure.cosmos.test.faultinjection.FaultInjectionRuleBuilder;
import com.azure.cosmos.test.faultinjection.FaultInjectionServerErrorType;
import com.azure.cosmos.test.implementation.faultinjection.FaultInjectorProvider;
import org.testng.SkipException;
import reactor.test.StepVerifier;

import java.time.Duration;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.testng.Assert.expectThrows;

abstract class TransactionalBatchEndToEndTimeoutTestBase extends TestSuiteBase {
    TransactionalBatchEndToEndTimeoutTestBase(CosmosClientBuilder clientBuilder) {
        super(clientBuilder);
    }

    void verifyRequestPolicyOverridesClientPolicy(Consumer<CosmosDiagnostics> verifyRouting) {
        CosmosEndToEndOperationLatencyPolicyConfig rejectingPolicy =
            new CosmosEndToEndOperationLatencyPolicyConfigBuilder(Duration.ofSeconds(-1)).build();
        CosmosBatchRequestOptions enabledOptions = new CosmosBatchRequestOptions()
            .setCosmosEndToEndOperationLatencyPolicyConfig(
                new CosmosEndToEndOperationLatencyPolicyConfigBuilder(Duration.ofSeconds(30)).build());
        CosmosBatchRequestOptions disabledOptions = new CosmosBatchRequestOptions()
            .setCosmosEndToEndOperationLatencyPolicyConfig(
                new CosmosEndToEndOperationLatencyPolicyConfigBuilder(null).enable(false).build());

        try (CosmosClient client = copyBatchTestClientBuilder()
            .endToEndOperationLatencyPolicyConfig(rejectingPolicy)
            .buildClient()) {
            CosmosAsyncContainer sharedContainer = getSharedMultiPartitionCosmosContainer(
                client.asyncClient());
            CosmosContainer container = client.getDatabase(sharedContainer.getDatabase().getId())
                .getContainer(sharedContainer.getId());
            CosmosBatch batch = missingItemBatch();

            CosmosBatchResponse enabledResponse = container.executeCosmosBatch(batch, enabledOptions);
            assertThat(enabledResponse.getStatusCode()).isEqualTo(HttpConstants.StatusCodes.NOTFOUND);
            verifyRouting.accept(enabledResponse.getDiagnostics());
            assertThat(container.executeCosmosBatch(batch, disabledOptions).getStatusCode())
                .isEqualTo(HttpConstants.StatusCodes.NOTFOUND);

            if (!Configs.isDefaultE2ETimeoutDisabledForNonPointOperations()) {
                OperationCancelledException inherited = expectThrows(OperationCancelledException.class,
                    () -> container.executeCosmosBatch(batch));
                assertThat(inherited.getSubStatusCode())
                    .isEqualTo(HttpConstants.SubStatusCodes.NEGATIVE_TIMEOUT_PROVIDED);
                assertThat(inherited.getDiagnostics()).isNotNull();
            } else {
                assertThat(container.executeCosmosBatch(batch).getStatusCode())
                    .isEqualTo(HttpConstants.StatusCodes.NOTFOUND);
            }
        }
    }

    void verifyTimeoutSpansThrottleRetries(Consumer<CosmosDiagnostics> verifyRouting) {
        ConnectionMode connectionMode = getClientBuilder().buildConnectionPolicy().getConnectionMode();
        if (connectionMode == ConnectionMode.DIRECT
            && BridgeInternal.extractConfigs(getClientBuilder()).getProtocol() != Protocol.TCP) {
            throw new SkipException("Direct fault injection requires TCP");
        }

        FaultInjectionConnectionType connectionType =
            connectionMode == ConnectionMode.DIRECT
                ? FaultInjectionConnectionType.DIRECT : FaultInjectionConnectionType.GATEWAY;
        int maxRetries = 8;
        ThrottlingRetryOptions retryOptions = new ThrottlingRetryOptions()
            .setMaxRetryAttemptsOnThrottledRequests(maxRetries)
            .setMaxRetryWaitTime(Duration.ofSeconds(10));
        try (CosmosAsyncClient client = copyBatchTestClientBuilder()
            .throttlingRetryOptions(retryOptions)
            .buildAsyncClient()) {
            CosmosAsyncContainer container = getSharedMultiPartitionCosmosContainer(client);
            CosmosBatch batch = missingItemBatch();
            StepVerifier.create(container.executeCosmosBatch(batch))
                .assertNext(response -> {
                    assertThat(response.getStatusCode()).isEqualTo(HttpConstants.StatusCodes.NOTFOUND);
                    verifyRouting.accept(response.getDiagnostics());
                })
                .expectComplete()
                .verify(Duration.ofSeconds(30));

            FaultInjectionRule rule = new FaultInjectionRuleBuilder("batch-throttling")
                .condition(new FaultInjectionConditionBuilder().operationType(FaultInjectionOperationType.BATCH_ITEM)
                    .connectionType(connectionType).build())
                .result(FaultInjectionResultBuilders.getResultBuilder(FaultInjectionServerErrorType.TOO_MANY_REQUEST)
                    .build())
                .build();
            FaultInjectorProvider injectorProvider = (FaultInjectorProvider) container
                .getOrConfigureFaultInjectorProvider(() -> new FaultInjectorProvider(container));
            injectorProvider.configureFaultInjectionRules(Arrays.asList(rule)).block();
            try {
                CosmosBatchRequestOptions options = new CosmosBatchRequestOptions()
                    .setCosmosEndToEndOperationLatencyPolicyConfig(
                        new CosmosEndToEndOperationLatencyPolicyConfigBuilder(Duration.ofSeconds(2)).build());
                StepVerifier.create(container.executeCosmosBatch(batch, options))
                    .expectErrorSatisfies(error -> assertThat(error)
                        .isInstanceOfSatisfying(OperationCancelledException.class, exception -> {
                            assertThat(exception.getSubStatusCode())
                                .isEqualTo(HttpConstants.SubStatusCodes.CLIENT_OPERATION_TIMEOUT);
                            assertThat(exception.getDiagnostics()).isNotNull();
                            assertThat(BridgeInternal.getRetryContext(exception.getDiagnostics())
                                .getStatusAndSubStatusCodes())
                                .anySatisfy(status -> assertThat(status[0])
                                    .isEqualTo(HttpConstants.StatusCodes.TOO_MANY_REQUESTS));
                        }))
                    .verify(Duration.ofSeconds(15));
                long timedAttempts = rule.getHitCount();
                assertThat(timedAttempts).isBetween(2L, (long) maxRetries);

                StepVerifier.create(container.executeCosmosBatch(batch))
                    .expectErrorSatisfies(error -> assertThat(error)
                        .isInstanceOfSatisfying(CosmosException.class, exception -> assertThat(exception.getStatusCode())
                            .isEqualTo(HttpConstants.StatusCodes.TOO_MANY_REQUESTS)))
                    .verify(Duration.ofSeconds(15));
                assertThat(rule.getHitCount() - timedAttempts).isEqualTo(maxRetries + 1L);
            } finally {
                rule.disable();
            }
        }
    }

    void verifyOperationPolicyOverridesRequestPolicy(Consumer<CosmosDiagnostics> verifyRouting) {
        CosmosEndToEndOperationLatencyPolicyConfig rejectingPolicy =
            new CosmosEndToEndOperationLatencyPolicyConfigBuilder(Duration.ofSeconds(-1)).build();
        CosmosEndToEndOperationLatencyPolicyConfig allowingPolicy =
            new CosmosEndToEndOperationLatencyPolicyConfigBuilder(Duration.ofSeconds(30)).build();
        String rejectTag = "batch-e2e-policy-reject-" + UUID.randomUUID();
        String disableTag = "batch-e2e-policy-disable-" + UUID.randomUUID();
        String controlTag = "batch-e2e-policy-control-" + UUID.randomUUID();
        List<String> matchedTags = new CopyOnWriteArrayList<>();

        CosmosOperationPolicy policy = details -> {
            CosmosDiagnosticsContext ctx = details.getDiagnosticsContext();
            Set<String> tags = ctx.getKeywordIdentifiers();
            if (!"Batch".equals(ctx.getOperationType()) || !ctx.getSpanName().contains("transactionalBatch")
                || tags == null) {
                return;
            }
            if (tags.contains(rejectTag)) {
                matchedTags.add(rejectTag);
                details.setRequestOptions(new CosmosRequestOptions().setCosmosEndToEndLatencyPolicyConfig(rejectingPolicy));
            } else if (tags.contains(disableTag)) {
                matchedTags.add(disableTag);
                details.setRequestOptions(new CosmosRequestOptions().setCosmosEndToEndLatencyPolicyConfig(
                    new CosmosEndToEndOperationLatencyPolicyConfigBuilder(null).enable(false).build()));
            }
        };

        try (CosmosAsyncClient client = copyBatchTestClientBuilder().addOperationPolicy(policy).buildAsyncClient()) {
            CosmosAsyncContainer container = getSharedMultiPartitionCosmosContainer(client);
            CosmosBatch batch = missingItemBatch();

            // The callback replaces an explicit enabled request policy with a rejecting one.
            StepVerifier.create(container.executeCosmosBatch(batch, taggedOptions(allowingPolicy, rejectTag)))
                .expectErrorSatisfies(error -> assertNegativeTimeoutCancellation(error))
                .verify(Duration.ofSeconds(30));
            // The callback disables an explicit rejecting request policy.
            StepVerifier.create(container.executeCosmosBatch(batch, taggedOptions(rejectingPolicy, disableTag)))
                .assertNext(response -> {
                    assertThat(response.getStatusCode()).isEqualTo(HttpConstants.StatusCodes.NOTFOUND);
                    verifyRouting.accept(response.getDiagnostics());
                })
                .expectComplete()
                .verify(Duration.ofSeconds(30));

            // Nonmatching batches keep their original request policies.
            StepVerifier.create(container.executeCosmosBatch(batch, taggedOptions(allowingPolicy, controlTag)))
                .assertNext(response -> {
                    assertThat(response.getStatusCode()).isEqualTo(HttpConstants.StatusCodes.NOTFOUND);
                    verifyRouting.accept(response.getDiagnostics());
                })
                .expectComplete()
                .verify(Duration.ofSeconds(30));
            StepVerifier.create(container.executeCosmosBatch(batch, taggedOptions(rejectingPolicy, controlTag)))
                .expectErrorSatisfies(error -> assertNegativeTimeoutCancellation(error))
                .verify(Duration.ofSeconds(30));

            assertThat(matchedTags).containsExactly(rejectTag, disableTag);
        }
    }

    private static CosmosBatchRequestOptions taggedOptions(
        CosmosEndToEndOperationLatencyPolicyConfig e2ePolicy, String tag) {

        return new CosmosBatchRequestOptions()
            .setCosmosEndToEndOperationLatencyPolicyConfig(e2ePolicy)
            .setKeywordIdentifiers(Collections.singleton(tag));
    }

    private static void assertNegativeTimeoutCancellation(Throwable error) {
        assertThat(error).isInstanceOfSatisfying(OperationCancelledException.class, exception -> {
            assertThat(exception.getSubStatusCode()).isEqualTo(HttpConstants.SubStatusCodes.NEGATIVE_TIMEOUT_PROVIDED);
            assertThat(exception.getDiagnostics()).isNotNull();
        });
    }

    private CosmosClientBuilder copyBatchTestClientBuilder() {
        return BridgeInternal.injectConfigs(
            copyCosmosClientBuilder(getClientBuilder()), BridgeInternal.extractConfigs(getClientBuilder()));
    }

    private static CosmosBatch missingItemBatch() {
        String id = UUID.randomUUID().toString();
        CosmosBatch batch = CosmosBatch.createCosmosBatch(new PartitionKey(id));
        batch.readItemOperation(id);
        return batch;
    }
}
