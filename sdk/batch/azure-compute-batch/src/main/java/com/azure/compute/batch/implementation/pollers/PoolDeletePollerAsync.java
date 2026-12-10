// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.compute.batch.implementation.pollers;

import com.azure.compute.batch.BatchAsyncClient;
import com.azure.compute.batch.models.BatchErrorException;
import com.azure.compute.batch.models.BatchPool;
import com.azure.core.http.rest.RequestOptions;
import com.azure.core.util.Context;
import com.azure.core.util.polling.LongRunningOperationStatus;
import com.azure.core.util.polling.PollResponse;
import com.azure.core.util.polling.PollingContext;
import reactor.core.publisher.Mono;

import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * Async poller class used by {@code beginDeletePool} to implement polling logic for deleting a {@link BatchPool}.
 * Returns {@link BatchPool} values during polling and the final {@link BatchPool} state observed before deletion
 * completes.
 */
public final class PoolDeletePollerAsync {

    private final BatchAsyncClient batchAsyncClient;
    private final String poolId;
    private final RequestOptions options;
    private final Context requestContext;

    /**
     * Creates a new {@link PoolDeletePollerAsync}.
     *
     * @param batchAsyncClient The {@link BatchAsyncClient} used to interact with the Batch service.
     * @param poolId The ID of the Pool being deleted.
     * @param options Optional request options for service calls.
     */
    public PoolDeletePollerAsync(BatchAsyncClient batchAsyncClient, String poolId, RequestOptions options) {
        this.batchAsyncClient = batchAsyncClient;
        this.poolId = poolId;
        this.options = options;
        this.requestContext = options == null ? Context.NONE : options.getContext();
    }

    /**
     * Activation operation to start the delete.
     *
     * @return A function that starts or resumes deletion, or completes if the pool no longer exists.
     */
    public Function<PollingContext<BatchPool>, Mono<PollResponse<BatchPool>>> getActivationOperation() {
        return context -> batchAsyncClient.deletePoolWithResponse(poolId, options)
            .thenReturn(new PollResponse<BatchPool>(LongRunningOperationStatus.IN_PROGRESS, null))
            .onErrorResume(BatchErrorException.class, ex -> {
                if (isPoolError(ex, 409, "PoolBeingDeleted")) {
                    return Mono.just(new PollResponse<>(LongRunningOperationStatus.IN_PROGRESS, null));
                }
                if (isPoolError(ex, 404, "PoolNotFound")) {
                    return Mono.just(new PollResponse<>(LongRunningOperationStatus.SUCCESSFULLY_COMPLETED, null));
                }
                return Mono.error(ex);
            });
    }

    /**
     * Poll operation to check if the pool is still being deleted or is gone.
     *
     * @return A function that polls the pool and returns a PollResponse with the current operation status.
     */
    public Function<PollingContext<BatchPool>, Mono<PollResponse<BatchPool>>> getPollOperation() {
        return context -> {
            RequestOptions pollOptions = new RequestOptions().setContext(this.requestContext);
            return batchAsyncClient.getPoolWithResponse(poolId, pollOptions).map(response -> {
                BatchPool pool = response.getValue().toObject(BatchPool.class);

                return new PollResponse<>(LongRunningOperationStatus.IN_PROGRESS, pool);
            })
                .onErrorResume(BatchErrorException.class,
                    ex -> isPoolError(ex, 404, "PoolNotFound")
                        ? Mono.just(new PollResponse<>(LongRunningOperationStatus.SUCCESSFULLY_COMPLETED,
                            context.getLatestResponse() == null ? null : context.getLatestResponse().getValue()))
                        : Mono.error(ex));
        };
    }

    private static boolean isPoolError(BatchErrorException exception, int statusCode, String errorCode) {
        return exception.getResponse() != null
            && exception.getResponse().getStatusCode() == statusCode
            && exception.getValue() != null
            && errorCode.equals(exception.getValue().getCode());
    }

    /**
     * Cancel operation (not supported for delete).
     *
     * @return A function that always returns an empty Mono, indicating cancellation is unsupported.
     */
    public BiFunction<PollingContext<BatchPool>, PollResponse<BatchPool>, Mono<BatchPool>> getCancelOperation() {
        return (context, pollResponse) -> Mono.empty();
    }

    /**
     * Final result fetch operation.
     *
     * @return A function that returns the final {@link BatchPool} state observed during polling, or an empty
     * {@link Mono} if no state was captured.
     */
    public Function<PollingContext<BatchPool>, Mono<BatchPool>> getFetchResultOperation() {
        return context -> {
            PollResponse<BatchPool> latestResponse = context.getLatestResponse();
            return latestResponse == null ? Mono.empty() : Mono.justOrEmpty(latestResponse.getValue());
        };
    }
}
