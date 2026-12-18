// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.cosmos.implementation;

import com.azure.cosmos.BridgeInternal;
import com.azure.cosmos.CosmosException;
import com.azure.cosmos.implementation.apachecommons.lang.StringUtils;
import com.azure.cosmos.implementation.caches.RxClientCollectionCache;
import com.azure.cosmos.implementation.caches.RxPartitionKeyRangeCache;
import com.azure.cosmos.implementation.routing.CollectionRoutingMap;
import com.azure.cosmos.implementation.routing.PartitionKeyInternal;
import com.azure.cosmos.implementation.routing.PartitionKeyInternalHelper;
import com.azure.cosmos.implementation.routing.PartitionKeyRangeIdentity;
import com.azure.cosmos.implementation.routing.Range;
import com.azure.cosmos.models.PartitionKeyDefinition;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Package-private helper that scopes compound {@code x-ms-session-token} headers to a single
 * physical {@link PartitionKeyRange} for Gateway V1 ({@link RxGatewayStoreModel}) and Gateway V2
 * ({@link ThinClientStoreModel}), including post-response stale-split verification for read-only
 * requests.
 */
final class CompoundSessionTokenScoper {

    private CompoundSessionTokenScoper() {
    }

    static Mono<RxDocumentServiceResponse> executeWithCompoundSessionTokenScoping(
        RxDocumentServiceRequest request,
        RxClientCollectionCache collectionCache,
        RxPartitionKeyRangeCache partitionKeyRangeCache,
        Supplier<Mono<RxDocumentServiceResponse>> executeAction) {

        return prepare(request, collectionCache, partitionKeyRangeCache)
            .flatMap(context -> executeAction.get()
                .flatMap(response -> retryOnStaleSplit(
                    request, context, response, null, partitionKeyRangeCache, executeAction))
                .onErrorResume(CosmosException.class, dce -> retryOnStaleSplit(
                    request, context, null, dce, partitionKeyRangeCache, executeAction)));
    }

    /**
     * Returns the per-attempt single-partition wire session token prepared by
     * {@link #prepare(RxDocumentServiceRequest, RxClientCollectionCache, RxPartitionKeyRangeCache)},
     * or {@code null} when the compound token could not be scoped (signaling eventual-consistency
     * omission on the wire). The caller's original compound token remains untouched on
     * {@code request.getHeaders()} for retries and availability hedges.
     */
    static String resolveWireSessionToken(RxDocumentServiceRequest request) {
        ISessionToken token = request.requestContext.sessionToken;
        PartitionKeyRange resolvedRange = request.requestContext.resolvedPartitionKeyRange;
        if (token != null && resolvedRange != null) {
            return SessionTokenHelper.concatPartitionKeyRangeIdWithSessionToken(
                resolvedRange.getId(),
                token.convertToString());
        }
        return null;
    }

    static boolean isSinglePhysicalPartitionKey(
        PartitionKeyDefinition definition,
        PartitionKeyInternal partitionKeyInternal) {

        return definition != null
            && (PartitionKeyInternal.Empty.equals(partitionKeyInternal)
                || PartitionKeyHelper.isFullPartitionKey(definition, partitionKeyInternal));
    }

    static PartitionKeyRange resolveSinglePartitionEpkRange(
        RxDocumentServiceRequest request,
        CollectionRoutingMap routingMap) {

        String start = request.getHeaders().get(HttpConstants.HttpHeaders.START_EPK);
        String end = request.getHeaders().get(HttpConstants.HttpHeaders.END_EPK);
        if (start != null && end != null && ReadFeedKeyType.EffectivePartitionKeyRange.name().equalsIgnoreCase(
            request.getHeaders().get(HttpConstants.HttpHeaders.READ_FEED_KEY_TYPE))) {
            List<PartitionKeyRange> ranges = routingMap.getOverlappingRanges(new Range<>(start, end, true, false));
            if (ranges != null && ranges.size() == 1) {
                return ranges.get(0);
            }
        }
        return null;
    }

    private static Mono<Context> prepare(
        RxDocumentServiceRequest request,
        RxClientCollectionCache collectionCache,
        RxPartitionKeyRangeCache partitionKeyRangeCache) {

        String originalToken = request.getHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN);
        MetadataDiagnosticsContext diagnostics =
            BridgeInternal.getMetaDataDiagnosticContext(request.requestContext.cosmosDiagnostics);

        return collectionCache.resolveCollectionAsync(diagnostics, request)
            .flatMap(collection -> {
                if (collection == null || collection.v == null) {
                    return Mono.error(new IllegalStateException("Collection cannot be null"));
                }
                String collectionRid = collection.v.getResourceId();
                PartitionKeyDefinition definition = collection.v.getPartitionKey();
                request.setPartitionKeyDefinition(definition);

                return partitionKeyRangeCache.tryLookupAsync(
                    diagnostics, collectionRid, null, false, request.properties)
                    .flatMap(cachedHolder -> {
                        CollectionRoutingMap cachedMap = requireRoutingMap(cachedHolder, collectionRid);
                        PartitionKeyRange target = resolveRange(request, definition, cachedMap);
                        ISessionToken token = SessionTokenHelper.scopeCompoundSessionToken(originalToken, target);
                        if (token != null) {
                            request.requestContext.sessionToken = token;
                            return Mono.just(new Context(collectionRid, definition, cachedMap, diagnostics));
                        }

                        return partitionKeyRangeCache.tryLookupAsync(
                            diagnostics, collectionRid, cachedMap, true, request.properties)
                            .map(refreshedHolder -> {
                                CollectionRoutingMap refreshedMap = requireRoutingMap(refreshedHolder, collectionRid);
                                PartitionKeyRange refreshedTarget = resolveRange(request, definition, refreshedMap);
                                ISessionToken refreshedToken = SessionTokenHelper.scopeCompoundSessionToken(
                                    originalToken, refreshedTarget, true);
                                request.requestContext.sessionToken = refreshedToken;
                                if (refreshedToken == null) {
                                    SessionTokenHelper.recordUnmatchedSessionToken(
                                        request, originalToken, refreshedTarget != null ? refreshedTarget.getId() : "");
                                }
                                return new Context(collectionRid, definition, refreshedMap, diagnostics);
                            });
                    });
            });
    }

    private static Mono<RxDocumentServiceResponse> retryOnStaleSplit(
        RxDocumentServiceRequest request,
        Context context,
        RxDocumentServiceResponse response,
        CosmosException error,
        RxPartitionKeyRangeCache partitionKeyRangeCache,
        Supplier<Mono<RxDocumentServiceResponse>> retryAction) {

        if (!isEligibleForStaleSplitRetry(request, response, error)) {
            return passthrough(response, error);
        }

        PartitionKeyRange sentRange = request.requestContext.resolvedPartitionKeyRange;
        if (sentRange == null) {
            return passthrough(response, error);
        }

        Map<String, String> responseHeaders = response != null
            ? response.getResponseHeaders()
            : error.getResponseHeaders();
        String responsePkRangeId = extractResponsePartitionKeyRangeId(responseHeaders);
        if (StringUtils.isEmpty(responsePkRangeId) || responsePkRangeId.equals(sentRange.getId())) {
            return passthrough(response, error);
        }

        return partitionKeyRangeCache.tryLookupAsync(
            context.diagnostics, context.collectionRid, context.routingMap, true, request.properties)
            .flatMap(refreshedHolder -> {
                CollectionRoutingMap refreshedMap = requireRoutingMap(refreshedHolder, context.collectionRid);
                PartitionKeyRange refreshedTarget = refreshedMap.tryGetRangeByPartitionKeyRangeId(responsePkRangeId);
                if (refreshedTarget == null) {
                    refreshedTarget = resolveRange(request, context.definition, refreshedMap);
                }
                request.requestContext.resolvedPartitionKeyRange = refreshedTarget;

                String originalToken = request.getHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN);
                ISessionToken requiredToken = SessionTokenHelper.scopeCompoundSessionToken(
                    originalToken, refreshedTarget, true);
                if (requiredToken == null) {
                    return passthrough(response, error);
                }

                String responseSessionToken = responseHeaders.get(HttpConstants.HttpHeaders.SESSION_TOKEN);
                Utils.ValueHolder<ISessionToken> responseTokenHolder = Utils.ValueHolder.initialize(null);
                ISessionToken responseToken = SessionTokenHelper.tryParse(responseSessionToken, responseTokenHolder)
                    ? responseTokenHolder.v
                    : null;
                if (responseToken != null && isResponseTokenSatisfyingRequired(requiredToken, responseToken)) {
                    return passthrough(response, error);
                }

                request.requestContext.sessionToken = requiredToken;
                return retryAction.get();
            });
    }

    private static PartitionKeyRange resolveRange(
        RxDocumentServiceRequest request,
        PartitionKeyDefinition definition,
        CollectionRoutingMap routingMap) {

        PartitionKeyRange range = request.requestContext.resolvedPartitionKeyRange;
        if (range == null || routingMap.tryGetRangeByPartitionKeyRangeId(range.getId()) != range) {
            PartitionKeyRangeIdentity pkRangeIdentity = request.getPartitionKeyRangeIdentity();
            if (pkRangeIdentity == null) {
                String pkRangeIdHeader = request.getHeaders().get(HttpConstants.HttpHeaders.PARTITION_KEY_RANGE_ID);
                if (StringUtils.isNotEmpty(pkRangeIdHeader)) {
                    pkRangeIdentity = PartitionKeyRangeIdentity.fromHeader(pkRangeIdHeader);
                }
            }
            if (pkRangeIdentity != null) {
                range = routingMap.getRangeByPartitionKeyRangeId(pkRangeIdentity.getPartitionKeyRangeId());
            } else if (isSinglePhysicalPartitionKey(definition, request.getPartitionKeyInternal())) {
                String epk = PartitionKeyInternalHelper.getEffectivePartitionKeyString(
                    request.getPartitionKeyInternal(), definition);
                request.setEffectivePartitionKey(epk);
                range = routingMap.getRangeByEffectivePartitionKey(epk);
            } else {
                range = resolveSinglePartitionEpkRange(request, routingMap);
            }
        }
        request.requestContext.resolvedPartitionKeyRange = range;
        return range;
    }

    private static boolean isEligibleForStaleSplitRetry(
        RxDocumentServiceRequest request,
        RxDocumentServiceResponse response,
        CosmosException error) {

        if (!request.isReadOnlyRequest()) {
            return false;
        }

        if (response != null) {
            return true;
        }

        return error != null
            && error.getStatusCode() == HttpConstants.StatusCodes.NOTFOUND
            && !Exceptions.isSubStatusCode(error, HttpConstants.SubStatusCodes.READ_SESSION_NOT_AVAILABLE);
    }

    private static String extractResponsePartitionKeyRangeId(Map<String, String> responseHeaders) {
        if (responseHeaders == null) {
            return null;
        }
        String pkRangeIdHeader = responseHeaders.get(HttpConstants.HttpHeaders.PARTITION_KEY_RANGE_ID);
        if (StringUtils.isNotEmpty(pkRangeIdHeader)) {
            int commaIndex = pkRangeIdHeader.lastIndexOf(',');
            String pkRangeId = commaIndex >= 0 ? pkRangeIdHeader.substring(commaIndex + 1) : pkRangeIdHeader;
            if (StringUtils.isNotEmpty(pkRangeId)) {
                return pkRangeId;
            }
        }
        String responseSessionToken = responseHeaders.get(HttpConstants.HttpHeaders.SESSION_TOKEN);
        if (StringUtils.isNotEmpty(responseSessionToken)
            && !SessionTokenHelper.isCompoundSessionToken(responseSessionToken)) {
            int colonIndex = responseSessionToken.indexOf(':');
            if (colonIndex > 0) {
                return responseSessionToken.substring(0, colonIndex);
            }
        }
        return null;
    }

    private static boolean isResponseTokenSatisfyingRequired(
        ISessionToken requiredToken,
        ISessionToken responseToken) {

        try {
            return requiredToken.isValid(responseToken);
        } catch (InternalServerErrorException e) {
            // Incompatible region sets for the same version: conservatively retry once with requiredToken.
            return false;
        }
    }

    private static CollectionRoutingMap requireRoutingMap(
        Utils.ValueHolder<CollectionRoutingMap> holder,
        String collectionRid) {

        if (holder == null || holder.v == null) {
            throw new CollectionRoutingMapNotFoundException(
                "No collection routing map found for collection rid " + collectionRid);
        }
        return holder.v;
    }

    private static Mono<RxDocumentServiceResponse> passthrough(
        RxDocumentServiceResponse response,
        CosmosException error) {

        return response != null ? Mono.just(response) : Mono.error(error);
    }

    private static final class Context {
        private final String collectionRid;
        private final PartitionKeyDefinition definition;
        private final CollectionRoutingMap routingMap;
        private final MetadataDiagnosticsContext diagnostics;

        private Context(
            String collectionRid,
            PartitionKeyDefinition definition,
            CollectionRoutingMap routingMap,
            MetadataDiagnosticsContext diagnostics) {
            this.collectionRid = collectionRid;
            this.definition = definition;
            this.routingMap = routingMap;
            this.diagnostics = diagnostics;
        }
    }
}
