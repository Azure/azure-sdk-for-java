// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.cosmos.implementation.feedranges;

import com.azure.cosmos.BridgeInternal;
import com.azure.cosmos.implementation.Constants;
import com.azure.cosmos.implementation.DocumentCollection;
import com.azure.cosmos.implementation.GoneException;
import com.azure.cosmos.implementation.HttpConstants;
import com.azure.cosmos.implementation.IRoutingMapProvider;
import com.azure.cosmos.implementation.InvalidPartitionException;
import com.azure.cosmos.implementation.JsonSerializable;
import com.azure.cosmos.implementation.MetadataDiagnosticsContext;
import com.azure.cosmos.implementation.OperationType;
import com.azure.cosmos.implementation.PartitionKeyRange;
import com.azure.cosmos.implementation.ReadFeedKeyType;
import com.azure.cosmos.implementation.ResourceType;
import com.azure.cosmos.implementation.RxDocumentServiceRequest;
import com.azure.cosmos.implementation.Utils;
import com.azure.cosmos.implementation.apachecommons.collections.list.UnmodifiableList;
import com.azure.cosmos.implementation.routing.PartitionKeyInternalHelper;
import com.azure.cosmos.implementation.routing.PartitionKeyRangeIdentity;
import com.azure.cosmos.implementation.routing.Range;
import com.azure.cosmos.models.ModelBridgeInternal;
import com.azure.cosmos.models.PartitionKind;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import static com.azure.cosmos.implementation.guava25.base.Preconditions.checkNotNull;

public final class FeedRangeEpkImpl extends FeedRangeInternal {
    private static final FeedRangeEpkImpl fullRangeEPK =
        new FeedRangeEpkImpl(PartitionKeyInternalHelper.FullRange);

    private final Range<String> range;

    public static Range<String> intersect(Range<String> requestedRange, Range<String> physicalRange) {
        // The ranges overlap, and the physical range has an inclusive minimum and exclusive maximum.
        boolean useRequestedMin = requestedRange.getMin().compareTo(physicalRange.getMin()) >= 0;
        boolean useRequestedMax = requestedRange.getMax().compareTo(physicalRange.getMax()) < 0;
        return new Range<>(
            useRequestedMin ? requestedRange.getMin() : physicalRange.getMin(),
            useRequestedMax ? requestedRange.getMax() : physicalRange.getMax(),
            !useRequestedMin || requestedRange.isMinInclusive(),
            useRequestedMax && requestedRange.isMaxInclusive());
    }

    // After an HPK split, the same boundary may be stored with extra zero-filled hash components.
    public static boolean sameHpkBoundary(String left, String right) {
        String shorter = left.length() <= right.length() ? left : right;
        String longer = left.length() <= right.length() ? right : left;
        if (!longer.startsWith(shorter)) {
            return false;
        }
        for (int i = shorter.length(); i < longer.length(); i++) {
            if (longer.charAt(i) != '0') {
                return false;
            }
        }
        return true;
    }

    private boolean matchesHpkRange(Range<String> other) {
        return this.range.isMinInclusive() == other.isMinInclusive()
            && this.range.isMaxInclusive() == other.isMaxInclusive()
            && sameHpkBoundary(this.range.getMin(), other.getMin())
            && sameHpkBoundary(this.range.getMax(), other.getMax());
    }

    public FeedRangeEpkImpl(final Range<String> range) {
        checkNotNull(range, "Argument 'range' must not be null");
        if (range.getMin().compareTo(range.getMax()) > 0) {
            throw new IllegalArgumentException("The provided range is incorrect min is larger than max");
        }
        this.range = range;
    }

    public Range<String> getRange() {
        return this.range;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        FeedRangeEpkImpl that = (FeedRangeEpkImpl)o;
        return Objects.equals(this.range, that.range);
    }

    @Override
    public int hashCode() {
        return Objects.hash(range);
    }

    public static FeedRangeEpkImpl forFullRange() {
        return fullRangeEPK;
    }

    @Override
    public Mono<Range<String>> getEffectiveRange(
        IRoutingMapProvider routingMapProvider,
        MetadataDiagnosticsContext metadataDiagnosticsCtx,
        Mono<Utils.ValueHolder<DocumentCollection>> collectionResolutionMono) {

        return Mono.just(this.range);
    }

    @Override
    public Mono<List<String>> getPartitionKeyRanges(
        IRoutingMapProvider routingMapProvider,
        RxDocumentServiceRequest request,
        Mono<Utils.ValueHolder<DocumentCollection>> collectionResolutionMono) {

        checkNotNull(
            routingMapProvider,
            "Argument 'routingMapProvider' must not be null");
        checkNotNull(
            request,
            "Argument 'request' must not be null");
        checkNotNull(
            collectionResolutionMono,
            "Argument 'collectionResolutionMono' must not be null");

        MetadataDiagnosticsContext metadataDiagnosticsCtx =
            BridgeInternal.getMetaDataDiagnosticContext(request.requestContext.cosmosDiagnostics);

        return collectionResolutionMono
            .flatMap(documentCollectionResourceResponse -> {

                final DocumentCollection collection = documentCollectionResourceResponse.v;
                if (collection == null) {
                    throw new IllegalStateException("Collection cannot be null");
                }

                final String containerRid = collection.getResourceId();

                return routingMapProvider
                    .tryGetOverlappingRangesAsync(
                        metadataDiagnosticsCtx,
                        containerRid,
                        this.range,
                        false,
                        null)
                    .flatMap(pkRangeHolder -> {
                        final ArrayList<String> rangeList = new ArrayList<>();

                        if (pkRangeHolder.v != null) {
                            final List<PartitionKeyRange> pkRanges = pkRangeHolder.v;
                            for (final PartitionKeyRange pkRange : pkRanges) {
                                rangeList.add(pkRange.getId());
                            }
                        }

                        return Mono.just(UnmodifiableList.unmodifiableList(rangeList));
                    });
            });
    }

    @Override
    public Mono<RxDocumentServiceRequest> populateFeedRangeFilteringHeaders(
        IRoutingMapProvider routingMapProvider,
        RxDocumentServiceRequest request,
        Mono<Utils.ValueHolder<DocumentCollection>> collectionResolutionMono) {

        checkNotNull(
            routingMapProvider,
            "Argument 'routingMapProvider' must not be null");
        checkNotNull(
            request,
            "Argument 'request' must not be null");
        checkNotNull(
            collectionResolutionMono,
            "Argument 'collectionResolutionMono' must not be null");

        if (request.getOperationType() == OperationType.QueryPlan) {
            return Mono.just(request);
        }

        MetadataDiagnosticsContext metadataDiagnosticsCtx =
            BridgeInternal.getMetaDataDiagnosticContext(request.requestContext.cosmosDiagnostics);

        return collectionResolutionMono
            .flatMap(documentCollectionResourceResponse -> {

                final DocumentCollection collection = documentCollectionResourceResponse.v;
                if (collection == null) {
                    throw new IllegalStateException("Collection cannot be null");
                }

                final String containerRid = collection.getResourceId();
                request.setEffectiveRange(this.range);

                return routingMapProvider
                    .tryGetOverlappingRangesAsync(
                        metadataDiagnosticsCtx,
                        containerRid,
                        this.range,
                        false,
                        null)
                    .flatMap(pkRangeHolder -> {
                        if (pkRangeHolder == null) {
                            return Mono.error(new InvalidPartitionException(
                                String.format("Stale cache for collection rid '%s'.", containerRid)
                            ));
                        }

                        final List<PartitionKeyRange> pkRanges = pkRangeHolder.v;
                        if (pkRanges == null) {
                            return Mono.error(new InvalidPartitionException(
                                String.format(
                                        "Stale cache for collection rid '%s', EpkRange '%s': pkRanges are null",
                                        containerRid,
                                        this.range)));
                        }
                        if (pkRanges.size() == 0) {
                            return Mono.error(new InvalidPartitionException(
                                    String.format(
                                            "Stale cache for collection rid '%s', EpkRange '%s': pkRanges are empty",
                                            containerRid,
                                            this.range)));
                        }

                        // For epk range filtering we can end up in one of 3 cases:
                        if (pkRanges.size() > 1) {

                            // 1) The EpkRange spans more than one physical partition
                            // In this case it means we have encountered a split and
                            // we need to bubble that up to the higher layers to update their
                            // datastructures
                            GoneException goneException = new GoneException(
                                    String.format(
                                            "EpkRange %s spans %s physical partitions: %s",
                                            this.range,
                                            pkRanges.size(),
                                            pkRanges.stream().map(pkRange -> pkRange.getId()).collect(Collectors.toList())));
                            BridgeInternal.setSubStatusCode(
                                goneException,
                                HttpConstants.SubStatusCodes.PARTITION_KEY_RANGE_GONE);

                            return Mono.error(goneException);
                        }

                        PartitionKeyRange physical = pkRanges.get(0);
                        request.routeTo(new PartitionKeyRangeIdentity(physical.getId()));
                        Range<String> physicalRange = physical.toRange();
                        Map<String, String> headers = request.getHeaders();
                        boolean hpkQuery = request.getOperationType() == OperationType.Query
                            && request.getResourceType() == ResourceType.Document
                            && collection.getPartitionKey().getKind() == PartitionKind.MULTI_HASH;
                        boolean wholePartition = hpkQuery
                            ? matchesHpkRange(physicalRange) : this.range.equals(physicalRange);
                        Range<String> filter = wholePartition ? null : this.range;
                        if (hpkQuery && request.getPartialPartitionKey() != null
                            && !request.getPartialPartitionKey().getComponents().isEmpty()
                            && !headers.containsKey(HttpConstants.HttpHeaders.PARTITION_KEY)) {
                            Range<String> prefix = request.getPartialPartitionKey()
                                .getEPKRangeForPrefixPartitionKey(collection.getPartitionKey());
                            // A narrower continuation or explicit feed range still needs its own filter.
                            if (matchesHpkRange(intersect(prefix, physicalRange))) {
                                headers.put(HttpConstants.HttpHeaders.PARTIAL_PARTITION_KEY,
                                    request.getPartialPartitionKey().toJson());
                                // Older backends need the entire prefix. The range id selects the leaf.
                                filter = prefix;
                            }
                        }

                        if (filter != null) {
                            headers.put(HttpConstants.HttpHeaders.READ_FEED_KEY_TYPE,
                                ReadFeedKeyType.EffectivePartitionKeyRange.name());
                            headers.put(HttpConstants.HttpHeaders.START_EPK, filter.getMin());
                            headers.put(HttpConstants.HttpHeaders.END_EPK, filter.getMax());
                        }
                        request.setHasFeedRangeFilteringBeenApplied(true);
                        return Mono.just(request);
                    });
            });
    }

    @Override
    public void populatePropertyBag() {
        super.populatePropertyBag();
        setProperties(this, false);
    }

    @Override
    public void setProperties(JsonSerializable serializable, boolean populateProperties) {
        checkNotNull(serializable, "Argument 'serializable' must not be null.");
        if (populateProperties) {
            super.populatePropertyBag();
        }

        if (this.range != null) {
            ModelBridgeInternal.populatePropertyBag(this.range);
            serializable.set(Constants.Properties.RANGE, this.range);
        }
    }

    @Override
    public void removeProperties(JsonSerializable serializable) {
        checkNotNull(serializable, "Argument 'serializable' must not be null.");
        serializable.remove(Constants.Properties.RANGE);
    }
}
