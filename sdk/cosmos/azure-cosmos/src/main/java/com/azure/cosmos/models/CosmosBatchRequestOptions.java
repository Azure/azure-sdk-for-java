// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.cosmos.models;

import com.azure.cosmos.ConsistencyLevel;
import com.azure.cosmos.implementation.Utils;
import com.azure.cosmos.CosmosDiagnosticsThresholds;
import com.azure.cosmos.CosmosEndToEndOperationLatencyPolicyConfig;
import com.azure.cosmos.CosmosItemSerializer;
import com.azure.cosmos.implementation.ImplementationBridgeHelpers;
import com.azure.cosmos.implementation.RequestOptions;
import com.azure.cosmos.implementation.apachecommons.collections.list.UnmodifiableList;
import com.azure.cosmos.implementation.spark.OperationContextAndListenerTuple;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Encapsulates options that can be specified for a {@link CosmosBatch}.
 */
public final class CosmosBatchRequestOptions {
    private static final Set<String> EMPTY_KEYWORD_IDENTIFIERS = Collections.unmodifiableSet(new HashSet<>());

    private ConsistencyLevel consistencyLevel;
    private String sessionToken;
    private Map<String, String> customOptions;
    private CosmosDiagnosticsThresholds thresholds = new CosmosDiagnosticsThresholds();
    private List<String> excludeRegions;

    private CosmosItemSerializer customSerializer;
    private Set<String> keywordIdentifiers;
    private String throughputControlGroupName;
    private CosmosEndToEndOperationLatencyPolicyConfig e2ePolicy;
    private OperationContextAndListenerTuple operationContextAndListenerTuple;
    private boolean disableRetryForThrottledBatchRequest = false;

    /**
     * Creates an instance of the CosmosBatchRequestOptions class
     */
    public CosmosBatchRequestOptions() {
    }


    CosmosBatchRequestOptions(CosmosBatchRequestOptions toBeCloned) {
        this.consistencyLevel = toBeCloned.consistencyLevel;
        this.sessionToken = toBeCloned.sessionToken;
        this.customOptions = toBeCloned.customOptions;
        this.thresholds = toBeCloned.thresholds;
        this.customSerializer = toBeCloned.customSerializer;
        this.throughputControlGroupName = toBeCloned.throughputControlGroupName;
        this.e2ePolicy = toBeCloned.e2ePolicy;

        if (toBeCloned.excludeRegions != null) {
            this.excludeRegions = new ArrayList<>(toBeCloned.excludeRegions);
        }

        this.disableRetryForThrottledBatchRequest = toBeCloned.disableRetryForThrottledBatchRequest;
    }

    /**
     * Gets the consistency level required for the request.
     *
     * @return the consistency level.
     */
    ConsistencyLevel getConsistencyLevel() {
        return consistencyLevel;
    }

    /**
     * Sets the consistency level required for the request.
     *
     * @param consistencyLevel the consistency level.
     * @return the TransactionalBatchRequestOptions.
     */
    CosmosBatchRequestOptions setConsistencyLevel(ConsistencyLevel consistencyLevel) {
        this.consistencyLevel = consistencyLevel;
        return this;
    }

    /**
     * Gets the token for use with session consistency.
     *
     * @return the session token.
     */
    public String getSessionToken() {
        return sessionToken;
    }

    /**
     * Sets the token for use with session consistency.
     *
     * @param sessionToken the session token.
     * @return the TransactionalBatchRequestOptions.
     */
    public CosmosBatchRequestOptions setSessionToken(String sessionToken) {
        this.sessionToken = sessionToken;
        return this;
    }

    /**
     * Allows overriding the diagnostic thresholds for a specific operation.
     * @param operationSpecificThresholds the diagnostic threshold override for this operation
     * @return the TransactionalBatchRequestOptions.
     */
    public CosmosBatchRequestOptions setDiagnosticsThresholds(
        CosmosDiagnosticsThresholds operationSpecificThresholds) {

        this.thresholds = operationSpecificThresholds;
        return this;
    }

    /**
     * Gets the diagnostic thresholds used as an override for a specific operation. If no operation specific
     * diagnostic threshold has been specified, this method will return null, although at runtime the default
     * thresholds specified at the client-level will be used.
     * @return the diagnostic thresholds used as an override for a specific operation.
     */
    public CosmosDiagnosticsThresholds getDiagnosticsThresholds() {
        return this.thresholds;
    }

    boolean shouldDisableRetryForThrottledBatchRequest() {
        return disableRetryForThrottledBatchRequest;
    }

    CosmosBatchRequestOptions setDisableRetryForThrottledBatchRequest(boolean disableRetryForThrottledBatchRequest) {
        this.disableRetryForThrottledBatchRequest = disableRetryForThrottledBatchRequest;
        return this;
    }

    RequestOptions toRequestOptions() {
        final RequestOptions requestOptions = new RequestOptions();
        requestOptions.setConsistencyLevel(getConsistencyLevel());
        requestOptions.setSessionToken(sessionToken);
        requestOptions.setDiagnosticsThresholds(thresholds);
        requestOptions.setEffectiveItemSerializer(this.customSerializer);

        if(this.customOptions != null) {
            for(Map.Entry<String, String> entry : this.customOptions.entrySet()) {
                requestOptions.setHeader(entry.getKey(), entry.getValue());
            }
        }
        requestOptions.setExcludedRegions(excludeRegions);
        requestOptions.setKeywordIdentifiers(keywordIdentifiers);
        requestOptions.setThroughputControlGroupName(this.throughputControlGroupName);
        requestOptions.setCosmosEndToEndLatencyPolicyConfig(this.e2ePolicy);
        requestOptions.setOperationContextAndListenerTuple(this.operationContextAndListenerTuple);

        return requestOptions;
    }

    /**
     * Sets additional headers to be included with this specific request.
     * <p>
     * The {@link CosmosAdditionalHeaderName} class defines exactly which headers are supported.
     * This allows per-request header customization, such as setting a workload ID
     * that overrides the client-level default set via
     * {@link com.azure.cosmos.CosmosClientBuilder#additionalHeaders(java.util.Map)}.
     * <p>
     * If the same header is also set at the client level, the request-level value
     * takes precedence.
     * <p>
     * <b>Note:</b> This method uses additive (merge) semantics — headers from multiple
     * calls are merged into the existing set. Passing {@code null} or an empty map does
     * <i>not</i> clear previously set headers. To reset headers, create a new options instance.
     *
     * @param additionalHeaders map of {@link CosmosAdditionalHeaderName} to value
     * @return the CosmosBatchRequestOptions.
     * @throws IllegalArgumentException if the workload-id value is not a valid integer
     */
    public CosmosBatchRequestOptions setAdditionalHeaders(Map<CosmosAdditionalHeaderName, String> additionalHeaders) {
        Utils.validateAdditionalHeaders(additionalHeaders);
        if (additionalHeaders != null) {
            for (Map.Entry<CosmosAdditionalHeaderName, String> entry : additionalHeaders.entrySet()) {
                this.setHeader(entry.getKey().getHeaderName(), entry.getValue());
            }
        }
        return this;
    }

    /**
     * Gets the additional headers configured on this request options instance.
     *
     * @return unmodifiable map of additional headers, or {@code null} if none are set
     */
    public Map<CosmosAdditionalHeaderName, String> getAdditionalHeaders() {
        return Utils.toAdditionalHeaders(this.getHeaders());
    }

    /**
     * Sets a header to be included with this specific request.
     *
     * @param name  the header name
     * @param value the header value
     * @return the CosmosBatchRequestOptions.
     */
    CosmosBatchRequestOptions setHeader(String name, String value) {
        if (this.customOptions == null) {
            this.customOptions = new HashMap<>();
        }
        this.customOptions.put(name, value);
        return this;
    }

    /**
     * List of regions to be excluded for the request/retries. Example "East US" or "East US, West US"
     * These regions will be excluded from the preferred regions list. If all the regions are excluded,
     * the request will be sent to the primary region for the account. The primary region is the write region in a
     * single master account and the hub region in a multi-master account.
     *
     * @param excludeRegions list of regions
     * @return the {@link CosmosBatchRequestOptions}
     */
    public CosmosBatchRequestOptions setExcludedRegions(List<String> excludeRegions) {
        this.excludeRegions = excludeRegions;
        return this;
    }

    /**
     * Gets the list of regions to be excluded for the request/retries. These regions are excluded
     * from the preferred region list.
     *
     * @return a list of excluded regions
     * */
    public List<String> getExcludedRegions() {
        if (this.excludeRegions == null) {
            return null;
        }
        return UnmodifiableList.unmodifiableList(this.excludeRegions);
    }

    /**
     * Gets the custom item serializer defined for this instance of request options
     * @return the custom item serializer
     */
    public CosmosItemSerializer getCustomItemSerializer() {
        return this.customSerializer;
    }

    /**
     * Allows specifying a custom item serializer to be used for this operation. If the serializer
     * on the request options is null, the serializer on CosmosClientBuilder is used. If both serializers
     * are null (the default), an internal Jackson ObjectMapper is ued for serialization/deserialization.
     * @param customItemSerializer the custom item serializer for this operation
     * @return  the CosmosItemRequestOptions.
     */
    public CosmosBatchRequestOptions setCustomItemSerializer(CosmosItemSerializer customItemSerializer) {
        this.customSerializer = customItemSerializer;

        return this;
    }

    /**
     * Gets the custom batch request options
     *
     * @return Map of custom request options
     */
    Map<String, String> getHeaders() {
        return this.customOptions;
    }

    /**
     * Sets the custom ids.
     *
     * @param keywordIdentifiers the custom ids.
     * @return the current request options.
     */
    public CosmosBatchRequestOptions setKeywordIdentifiers(Set<String> keywordIdentifiers) {
        if (keywordIdentifiers != null) {
            this.keywordIdentifiers = Collections.unmodifiableSet(keywordIdentifiers);
        } else {
            this.keywordIdentifiers = EMPTY_KEYWORD_IDENTIFIERS;
        }
        return this;
    }

    /**
     * Gets the custom ids.
     *
     * @return the custom ids.
     */
    public Set<String> getKeywordIdentifiers() {
        return keywordIdentifiers;
    }

    CosmosBatchRequestOptions setThroughputControlGroupName(String throughputControlGroupName) {
        this.throughputControlGroupName = throughputControlGroupName;
        return this;
    }

    CosmosBatchRequestOptions setEndToEndOperationLatencyPolicyConfig(CosmosEndToEndOperationLatencyPolicyConfig e2ePolicy) {
        this.e2ePolicy = e2ePolicy;
        return this;
    }

    /**
     * Sets the end-to-end latency policy for this transactional batch. A non-null policy overrides the client-level
     * policy for this request, even if the request policy is disabled.
     * <p>
     * The timeout starts after item serialization and assembly of the batch body. It covers request execution
     * and retries, including encoding the assembled body for transmission.
     * A timeout after dispatch does not indicate whether the batch committed. Verify the outcome before retrying
     * a batch with non-idempotent writes.
     * <p>
     * Batch latency can grow with the number of operations in the batch. Enforcing this timeout may cancel a batch
     * before it completes; callers are responsible for choosing the availability trade-off.
     *
     * @param endToEndOperationLatencyPolicyConfig the latency policy, or {@code null} to use the default behavior.
     * @return this {@link CosmosBatchRequestOptions} instance.
     */
    public CosmosBatchRequestOptions setCosmosEndToEndOperationLatencyPolicyConfig(
        CosmosEndToEndOperationLatencyPolicyConfig endToEndOperationLatencyPolicyConfig) {

        return this.setEndToEndOperationLatencyPolicyConfig(endToEndOperationLatencyPolicyConfig);
    }

    CosmosBatchRequestOptions setOperationContextAndListenerTuple(OperationContextAndListenerTuple operationContextAndListenerTuple) {
        this.operationContextAndListenerTuple = operationContextAndListenerTuple;
        return this;
    }

    ///////////////////////////////////////////////////////////////////////////////////////////
    // the following helper/accessor only helps to access this class outside of this package.//
    ///////////////////////////////////////////////////////////////////////////////////////////
    static void initialize() {
        ImplementationBridgeHelpers.CosmosBatchRequestOptionsHelper.setCosmosBatchRequestOptionsAccessor(
            new ImplementationBridgeHelpers.CosmosBatchRequestOptionsHelper.CosmosBatchRequestOptionsAccessor() {
                @Override
                public ConsistencyLevel getConsistencyLevel(CosmosBatchRequestOptions cosmosBatchRequestOptions) {
                    return cosmosBatchRequestOptions.getConsistencyLevel();
                }

                @Override
                public CosmosBatchRequestOptions setConsistencyLevel(CosmosBatchRequestOptions cosmosBatchRequestOptions, ConsistencyLevel consistencyLevel) {
                    return cosmosBatchRequestOptions.setConsistencyLevel(consistencyLevel);
                }

                @Override
                public CosmosBatchRequestOptions setHeader(CosmosBatchRequestOptions cosmosBatchRequestOptions,
                                                           String name, String value) {
                    return cosmosBatchRequestOptions.setHeader(name, value);
                }

                @Override
                public Map<String, String> getHeader(CosmosBatchRequestOptions cosmosItemRequestOptions) {
                    return cosmosItemRequestOptions.getHeaders();
                }

                @Override
                public CosmosBatchRequestOptions clone(CosmosBatchRequestOptions toBeCloned) {
                    return new CosmosBatchRequestOptions(toBeCloned);
                }

              @Override
              public CosmosBatchRequestOptions setThroughputControlGroupName(
                CosmosBatchRequestOptions cosmosBatchRequestOptions,
                String throughputControlGroupName) {
                return cosmosBatchRequestOptions.setThroughputControlGroupName(throughputControlGroupName);
              }

              @Override
              public CosmosBatchRequestOptions setEndToEndOperationLatencyPolicyConfig(
                CosmosBatchRequestOptions cosmosBatchRequestOptions,
                CosmosEndToEndOperationLatencyPolicyConfig e2ePolicy) {
                return cosmosBatchRequestOptions.setEndToEndOperationLatencyPolicyConfig(e2ePolicy);
              }

              @Override
              public CosmosBatchRequestOptions setOperationContextAndListenerTuple(
                CosmosBatchRequestOptions cosmosBatchRequestOptions,
                OperationContextAndListenerTuple operationContextAndListenerTuple) {
                return cosmosBatchRequestOptions.setOperationContextAndListenerTuple(operationContextAndListenerTuple);
              }

                @Override
                public CosmosBatchRequestOptions setDisableRetryForThrottledBatchRequest(
                    CosmosBatchRequestOptions cosmosBatchRequestOptions,
                    boolean disableRetryForThrottledBatchRequest) {
                    return cosmosBatchRequestOptions.setDisableRetryForThrottledBatchRequest(disableRetryForThrottledBatchRequest);
                }

                @Override
                public boolean shouldDisableRetryForThrottledBatchRequest(CosmosBatchRequestOptions cosmosBatchRequestOptions) {
                    return cosmosBatchRequestOptions.shouldDisableRetryForThrottledBatchRequest();
                }


            }
        );
    }

    static { initialize(); }
}
