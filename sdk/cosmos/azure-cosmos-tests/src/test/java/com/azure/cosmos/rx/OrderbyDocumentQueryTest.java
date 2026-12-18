// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.cosmos.rx;

import com.azure.cosmos.BridgeInternal;
import com.azure.cosmos.CosmosAsyncClient;
import com.azure.cosmos.CosmosAsyncContainer;
import com.azure.cosmos.CosmosAsyncDatabase;
import com.azure.cosmos.CosmosBridgeInternal;
import com.azure.cosmos.CosmosClientBuilder;
import com.azure.cosmos.CosmosException;
import com.azure.cosmos.CosmosItemSerializerNoExceptionWrapping;
import com.azure.cosmos.CosmosNettyLeakDetectorFactory;
import com.azure.cosmos.implementation.AsyncDocumentClient;
import com.azure.cosmos.implementation.FeedResponseDiagnostics;
import com.azure.cosmos.implementation.FeedResponseListValidator;
import com.azure.cosmos.implementation.FeedResponseValidator;
import com.azure.cosmos.implementation.ImplementationBridgeHelpers;
import com.azure.cosmos.implementation.InternalObjectNode;
import com.azure.cosmos.implementation.PartitionKeyRange;
import com.azure.cosmos.implementation.QueryMetrics;
import com.azure.cosmos.implementation.Resource;
import com.azure.cosmos.implementation.ResourceValidator;
import com.azure.cosmos.implementation.Utils;
import com.azure.cosmos.implementation.Utils.ValueHolder;
import com.azure.cosmos.implementation.query.CompositeContinuationToken;
import com.azure.cosmos.implementation.query.OrderByContinuationToken;
import com.azure.cosmos.implementation.query.QueryItem;
import com.azure.cosmos.implementation.routing.Range;
import com.azure.cosmos.models.CompositePath;
import com.azure.cosmos.models.CompositePathSortOrder;
import com.azure.cosmos.models.CosmosContainerProperties;
import com.azure.cosmos.models.CosmosContainerRequestOptions;
import com.azure.cosmos.models.CosmosQueryRequestOptions;
import com.azure.cosmos.models.FeedResponse;
import com.azure.cosmos.models.IncludedPath;
import com.azure.cosmos.models.IndexingPolicy;
import com.azure.cosmos.models.ModelBridgeInternal;
import com.azure.cosmos.models.PartitionKey;
import com.azure.cosmos.util.CosmosPagedFlux;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.apache.commons.lang3.StringUtils;
import org.testng.annotations.AfterClass;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Factory;
import org.testng.annotations.Test;
import reactor.core.publisher.Flux;
import reactor.util.retry.Retry;
import reactor.test.StepVerifier;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

public class OrderbyDocumentQueryTest extends TestSuiteBase {
    public static final String PROPTYPE = "proptype";
    public static final String PROP_MIXED = "propMixed";
    private final double minQueryRequestChargePerPartition = 2.0;

    private CosmosAsyncClient client;
    private CosmosAsyncContainer createdCollection;
    private CosmosAsyncContainer roundTripsContainer;
    private CosmosAsyncContainer specialCharactersContainer;
    private int specialCharactersDocumentCount;
    private CosmosAsyncDatabase createdDatabase;
    private List<InternalObjectNode> createdDocuments = new ArrayList<>();

    private int numberOfPartitions;

    @Factory(dataProvider = "clientBuildersWithDirect")
    public OrderbyDocumentQueryTest(CosmosClientBuilder clientBuilder) {
        super(clientBuilder);
    }

    @Test(groups = { "query" }, timeOut = TIMEOUT)
    public void queryDocumentsValidateContent() throws Exception {
        // removes undefined
        InternalObjectNode expectedDocument = createdDocuments
            .stream()
            .filter(d -> d.getMap().containsKey("propInt"))
            .min(Comparator.comparing(o -> String.valueOf(o.get("propInt")))).get();

        String query = String.format("SELECT * from root r where r.propInt = %d ORDER BY r.propInt ASC"
            , expectedDocument.getInt("propInt"));

        CosmosQueryRequestOptions options = new CosmosQueryRequestOptions();

        CosmosPagedFlux<InternalObjectNode> queryObservable = createdCollection.queryItems(query, options, InternalObjectNode.class);

        List<String> expectedResourceIds = new ArrayList<>();
        expectedResourceIds.add(expectedDocument.getResourceId());

        Map<String, ResourceValidator<InternalObjectNode>> resourceIDToValidator = new HashMap<>();

        resourceIDToValidator.put(expectedDocument.getResourceId(),
            new ResourceValidator.Builder<InternalObjectNode>().areEqual(expectedDocument).build());

        FeedResponseListValidator<InternalObjectNode> validator = new FeedResponseListValidator.Builder<InternalObjectNode>()
                .numberOfPages(1)
                .containsExactly(expectedResourceIds)
                .validateAllResources(resourceIDToValidator)
                .totalRequestChargeIsAtLeast(numberOfPartitions * minQueryRequestChargePerPartition)
                .allPagesSatisfy(new FeedResponseValidator.Builder<InternalObjectNode>().hasRequestChargeHeader().build())
                .hasValidQueryMetrics(true)
                .build();

        validateQuerySuccess(queryObservable.byPage(), validator);
    }

    @Test(groups = { "query" }, timeOut = TIMEOUT)
    public void queryDocuments_NoResults() throws Exception {
        String query = "SELECT * from root r where r.id = '2' ORDER BY r.propInt";
        CosmosQueryRequestOptions options = new CosmosQueryRequestOptions();

        CosmosPagedFlux<InternalObjectNode> queryObservable = createdCollection.queryItems(query, options, InternalObjectNode.class);

        FeedResponseListValidator<InternalObjectNode> validator = new FeedResponseListValidator.Builder<InternalObjectNode>()
            .containsExactly(new ArrayList<>())
            .numberOfPages(1)
            .totalRequestChargeIsAtLeast(numberOfPartitions * minQueryRequestChargePerPartition)
            .allPagesSatisfy(new FeedResponseValidator.Builder<InternalObjectNode>()
                .hasRequestChargeHeader().build())
            .build();

        validateQuerySuccess(queryObservable.byPage(), validator);
    }

    @DataProvider(name = "sortOrder")
    public Object[][] sortOrder() {
        return new Object[][] { { "ASC" }, {"DESC"} };
    }

    @Test(groups = { "query" }, timeOut = TIMEOUT, dataProvider = "sortOrder")
    public void queryOrderBy(String sortOrder) throws Exception {
        String query = String.format("SELECT * FROM r where r.propInt != null ORDER BY r.propInt %s", sortOrder);
        CosmosQueryRequestOptions options = new CosmosQueryRequestOptions();

        int pageSize = 3;
        CosmosPagedFlux<InternalObjectNode> queryObservable = createdCollection.queryItems(query, options, InternalObjectNode.class);
        Comparator<Integer> validatorComparator = Comparator.nullsFirst(Comparator.<Integer>naturalOrder());

        List<String> expectedResourceIds = sortDocumentsAndCollectResourceIds("propInt", d -> d.getInt("propInt"), validatorComparator);
        if ("DESC".equals(sortOrder)) {
            Collections.reverse(expectedResourceIds);
        }

        int expectedPageSize = expectedNumberOfPages(expectedResourceIds.size(), pageSize);

        FeedResponseListValidator<InternalObjectNode> validator = new FeedResponseListValidator.Builder<InternalObjectNode>()
                .containsExactly(expectedResourceIds)
                .numberOfPages(expectedPageSize)
                .allPagesSatisfy(new FeedResponseValidator.Builder<InternalObjectNode>()
                        .hasRequestChargeHeader().build())
                .totalRequestChargeIsAtLeast(numberOfPartitions * minQueryRequestChargePerPartition)
                .build();

        validateQuerySuccess(queryObservable.byPage(pageSize), validator);
    }

    @Test(groups = { "query" }, timeOut = 3 * TIMEOUT)
    public void queryOrderByRoundTrips() {
        String query = "SELECT c.v FROM c where c.type='testing' order by c.v asc";
        CosmosQueryRequestOptions options = new CosmosQueryRequestOptions();

        int pageSize = 5;
        for (int i = 0; i < 100; i++) {
            CosmosPagedFlux<RoundTripDocument> queryObservable = roundTripsContainer.queryItems(query, options, RoundTripDocument.class);
            FeedResponse<RoundTripDocument> feedResponse = queryObservable.byPage(pageSize).take(1).blockFirst();
            assertThat(feedResponse.getResults().size()).isEqualTo(5);
            for (RoundTripDocument roundTripDocument : feedResponse.getResults()) {
                assertThat(roundTripDocument.v).isEqualTo(3);
            }
            Map<String, QueryMetrics> queryMetricsMap = ModelBridgeInternal.queryMetricsMap(feedResponse);
            List<QueryMetrics> queryMetrics = new ArrayList<>(queryMetricsMap.values());
            for (QueryMetrics queryMetric : queryMetrics) {
                // Only one extra page should be prefetched max
                assertThat(queryMetric.getOutputDocumentCount()).isLessThanOrEqualTo(10);
            }
            FeedResponseDiagnostics feedResponseDiagnostics = ImplementationBridgeHelpers.CosmosDiagnosticsHelper.getCosmosDiagnosticsAccessor().getFeedResponseDiagnostics(feedResponse.getCosmosDiagnostics());
            // 2 partitions 2 requests per partition + 2 prefetch requests
            assertThat(feedResponseDiagnostics.getClientSideRequestStatistics().size()).isLessThanOrEqualTo(4);
        }
    }

    @Test(groups = {"query"}, timeOut = TIMEOUT, dataProvider = "sortOrder")
    public void queryOrderByWithValue(String sortOrder) throws Exception {
        String query = String.format("SELECT value r.propInt FROM r where r.propInt != null ORDER BY r.propInt %s", sortOrder);
        CosmosQueryRequestOptions options = new CosmosQueryRequestOptions();

        int pageSize = 3;
        CosmosPagedFlux<Integer> queryObservable = createdCollection.queryItems(query, options,
                                                                                Integer.class);
        Comparator<Integer> validatorComparator = Comparator.nullsFirst(Comparator.<Integer>naturalOrder());

        List<Integer> expectedValues =
            sortDocumentsAndCollectValues("propInt",
                                               d -> d.getInt("propInt"),
                                               validatorComparator);
        if ("DESC".equals(sortOrder)) {
            Collections.reverse(expectedValues);
        }

        int expectedPageSize = expectedNumberOfPages(expectedValues.size(), pageSize);

        FeedResponseListValidator<Integer> validator = new FeedResponseListValidator.Builder<Integer>()
                                                           .containsExactlyValues(expectedValues)
                                                           .numberOfPages(expectedPageSize)
                                                           .allPagesSatisfy(new FeedResponseValidator.Builder<Integer>()
                                                                                .hasRequestChargeHeader().build())
                                                           .totalRequestChargeIsAtLeast(numberOfPartitions * minQueryRequestChargePerPartition)
                                                           .build();

        validateQuerySuccess(queryObservable.byPage(pageSize), validator);
    }

    @Test(groups = {"query"}, timeOut = TIMEOUT, dataProvider = "sortOrder")
    public void queryOrderByWithValueAndCustomFactoryMethod(String sortOrder) throws Exception {
        String query = String.format("SELECT value r.propInt FROM r where r.propInt != null ORDER BY r.propInt %s", sortOrder);
        CosmosQueryRequestOptions options = new CosmosQueryRequestOptions();
        ImplementationBridgeHelpers
            .CosmosQueryRequestOptionsHelper
            .getCosmosQueryRequestOptionsAccessor()
            .getImpl(options)
            // Custom Factory Method will always get the ObjectNode - so if VALUE function is used
            // the value needs to be extracted manually. This is intentional right now
            // to allow late-binding the decision whether we really want to surface JsonNode or ObjectNode to
            // customers if we ever make the custom factory method public
            // For now in Spark don't need to worry about extracting values - we would need a wrapper to
            // allow inferring schema anyway.
            .setCustomItemSerializer(
                new CosmosItemSerializerNoExceptionWrapping() {
                    @Override
                    public <T> Map<String, Object> serialize(T item) {
                        return null;
                    }

                    @Override
                    public <T> T deserialize(Map<String, Object> jsonNodeMap, Class<T> classType) {
                        return (T)(jsonNodeMap.get("_value"));
                    }
                });

        int pageSize = 3;
        CosmosPagedFlux<Integer> queryObservable = createdCollection.queryItems(query, options,
            Integer.class);
        Comparator<Integer> validatorComparator = Comparator.nullsFirst(Comparator.<Integer>naturalOrder());

        List<Integer> expectedValues =
            sortDocumentsAndCollectValues("propInt",
                d -> d.getInt("propInt"),
                validatorComparator);
        if ("DESC".equals(sortOrder)) {
            Collections.reverse(expectedValues);
        }

        int expectedPageSize = expectedNumberOfPages(expectedValues.size(), pageSize);

        FeedResponseListValidator<Integer> validator = new FeedResponseListValidator.Builder<Integer>()
            .containsExactlyValues(expectedValues)
            .numberOfPages(expectedPageSize)
            .allPagesSatisfy(new FeedResponseValidator.Builder<Integer>()
                .hasRequestChargeHeader().build())
            .totalRequestChargeIsAtLeast(numberOfPartitions * minQueryRequestChargePerPartition)
            .build();

        validateQuerySuccess(queryObservable.byPage(pageSize), validator);
    }

    @Test(groups = { "query" }, timeOut = TIMEOUT)
    public void queryOrderByInt() throws Exception {
        String query = "SELECT * FROM r where r.propInt != null ORDER BY r.propInt";
        CosmosQueryRequestOptions options = new CosmosQueryRequestOptions();

        int pageSize = 3;
        CosmosPagedFlux<InternalObjectNode> queryObservable = createdCollection.queryItems(query, options, InternalObjectNode.class);

        Comparator<Integer> validatorComparator = Comparator.nullsFirst(Comparator.<Integer>naturalOrder());
        List<String> expectedResourceIds = sortDocumentsAndCollectResourceIds("propInt", d -> d.getInt("propInt"), validatorComparator);
        int expectedPageSize = expectedNumberOfPages(expectedResourceIds.size(), pageSize);

        FeedResponseListValidator<InternalObjectNode> validator = new FeedResponseListValidator.Builder<InternalObjectNode>()
            .containsExactly(expectedResourceIds)
            .numberOfPages(expectedPageSize)
            .allPagesSatisfy(new FeedResponseValidator.Builder<InternalObjectNode>()
                .hasRequestChargeHeader().build())
            .totalRequestChargeIsAtLeast(numberOfPartitions * minQueryRequestChargePerPartition)
            .build();

        validateQuerySuccess(queryObservable.byPage(pageSize), validator);
    }

    @Test(groups = { "query" }, timeOut = TIMEOUT)
    public void queryOrderByString() throws Exception {
        String query = "SELECT * FROM r where r.propStr != null ORDER BY r.propStr";
        CosmosQueryRequestOptions options = new CosmosQueryRequestOptions();

        int pageSize = 3;
        CosmosPagedFlux<InternalObjectNode> queryObservable = createdCollection.queryItems(query, options, InternalObjectNode.class);

        Comparator<String> validatorComparator = Comparator.nullsFirst(Comparator.<String>naturalOrder());
        List<String> expectedResourceIds = sortDocumentsAndCollectResourceIds("propStr", d -> d.getString("propStr"), validatorComparator);
        int expectedPageSize = expectedNumberOfPages(expectedResourceIds.size(), pageSize);

        FeedResponseListValidator<InternalObjectNode> validator = new FeedResponseListValidator.Builder<InternalObjectNode>()
            .containsExactly(expectedResourceIds)
            .numberOfPages(expectedPageSize)
            .allPagesSatisfy(new FeedResponseValidator.Builder<InternalObjectNode>()
                .hasRequestChargeHeader().build())
            .totalRequestChargeIsAtLeast(numberOfPartitions * minQueryRequestChargePerPartition)
            .build();

        validateQuerySuccess(queryObservable.byPage(pageSize), validator);
    }

    @Test(groups = {"query"}, timeOut = TIMEOUT, dataProvider = "sortOrder")
    public void queryOrderByMixedTypes(String sortOrder) throws Exception {
        List<PartitionKeyRange> partitionKeyRanges = getPartitionKeyRanges(createdCollection.getId(),
                                                                           BridgeInternal
                                                                               .getContextClient(this.client));
        // Ensure its a cross partition query
        assertThat(partitionKeyRanges.size()).isGreaterThan(1);
        // We are inserting documents with int, float, string, array, object and missing propMixed.
        String query = "SELECT * FROM r ORDER BY r.propMixed ";
        CosmosQueryRequestOptions options = new CosmosQueryRequestOptions();
        List<String> sourceIds = createdDocuments.stream()
                                     .map(Resource::getId)
                                     .collect(Collectors.toList());

        int pageSize = 20;
        CosmosPagedFlux<InternalObjectNode> queryFlux = createdCollection
                                                            .queryItems(query, options, InternalObjectNode.class);

        List<InternalObjectNode> results = new ArrayList<>();
        StepVerifier.create(queryFlux.byPage(pageSize))
            .thenConsumeWhile(feedResponse -> {
                results.addAll(feedResponse.getResults());
                return true;
            }).verifyComplete();

        // Make sure all elements inserted are returned
        assertThat(results.size()).isEqualTo(createdDocuments.size());

        // Make sure all ids are present
        List<String> resultIds = results.stream().map(Resource::getId).collect(Collectors.toList());
        assertThat(resultIds).containsExactlyInAnyOrderElementsOf(sourceIds);

        // Make sure the below defined group order for mixed types match with the result grouping
        final List<String> typeList = Arrays.asList("undefined", "null", "boolean", "number", "string", "array",
                                                    "object");
        List<String> observedTypes = new ArrayList<>();

        results.forEach(item -> {
            String propType = "undefined";
            if (item.has(PROPTYPE)) {
                propType = item.getString(PROPTYPE);
            }
            if (!observedTypes.contains(propType)) {
                observedTypes.add(propType);
            } else {
                boolean equals = observedTypes.get(observedTypes.size() - 1).equals(propType);
                assertThat(equals).isTrue().as("Items of same type should be contiguous");
            }
        });

        // Esuring that the returned results are grouped in the expected order
        assertThat(observedTypes).containsExactlyElementsOf(typeList);

        // Now check ordering inside each type group
        for (String type : typeList) {
            List<InternalObjectNode> items = results.stream().filter(r -> {
                if ("undefined".equals(type)) {
                    return !r.has(PROPTYPE);
                }
                return type.equals(r.getString(PROPTYPE));
            }).collect(Collectors.toList());

            // Skip comparing undefined types
            // Skip comparing null types
            // Skip comparing Array and object types
            // Compare booleans, number and String types among their own groups to check if they are sorted
            if ("boolean".equals(type)) {
                List<Boolean> sourceList =
                    items.stream().map(n -> n.getBoolean(PROP_MIXED)).collect(Collectors.toList());
                List<Boolean> toBeSortedList = new ArrayList<>(sourceList);
                toBeSortedList.sort(Comparator.comparing(Boolean::booleanValue));
                // making sure the list before and after sorting should be the same as we get already should have got
                // properly sorted results from the query
                assertThat(toBeSortedList).containsExactlyElementsOf(sourceList);
            }
            if ("number".equals(type)) {
                List<Number> numberList =
                    items.stream().map(n -> (Number) n.get(PROP_MIXED)).collect(Collectors.toList());
                List<Number> toBeSortedList = new ArrayList<>(numberList);
                Collections.copy(toBeSortedList, numberList);
                toBeSortedList.sort(Comparator.comparingDouble(Number::doubleValue));
                // making sure the list before and after sorting should be the same as we get already should have got
                // properly sorted results from the query
                assertThat(toBeSortedList).containsExactlyElementsOf(numberList);
            }
            if ("string".equals(type)) {
                List<String> sourceList =
                    items.stream().map(n -> n.getString(PROP_MIXED)).collect(Collectors.toList());
                List<String> toBeSortedList = new ArrayList<>(sourceList);
                Collections.copy(toBeSortedList, sourceList);
                toBeSortedList.sort(Comparator.comparing(String::valueOf));
                // making sure the list before and after sorting should be the same as we get already should have got
                // properly sorted results from the query
                assertThat(toBeSortedList).containsExactlyElementsOf(sourceList);
            }
        }
    }

    private List<PartitionKeyRange> getPartitionKeyRanges(
        String containerId, AsyncDocumentClient asyncDocumentClient) {
        List<PartitionKeyRange> partitionKeyRanges = new ArrayList<>();
        List<FeedResponse<PartitionKeyRange>> partitionFeedResponseList = asyncDocumentClient
                                                                              .readPartitionKeyRanges("/dbs/" + createdDatabase.getId()
                                                                                                          + "/colls/" + containerId,
                                                                                                      new CosmosQueryRequestOptions())
                                                                              .collectList().block();
        partitionFeedResponseList.forEach(f -> partitionKeyRanges.addAll(f.getResults()));
        return partitionKeyRanges;
    }

    @DataProvider(name = "topValue")
    public Object[][] topValueParameter() {
        return new Object[][] { { 0 }, { 1 }, { 5 }, { createdDocuments.size() - 1 }, { createdDocuments.size() },
            { createdDocuments.size() + 1 }, { 2 * createdDocuments.size() } };
    }

    @Test(groups = { "query" }, timeOut = TIMEOUT, dataProvider =  "topValue")
    public void queryOrderWithTop(int topValue) throws Exception {
        String query = String.format("SELECT TOP %d * FROM r where r.propInt != null ORDER BY r.propInt", topValue);
        CosmosQueryRequestOptions options = new CosmosQueryRequestOptions();

        int pageSize = 3;
        CosmosPagedFlux<InternalObjectNode> queryObservable = createdCollection.queryItems(query, options, InternalObjectNode.class);

        Comparator<Integer> validatorComparator = Comparator.nullsFirst(Comparator.<Integer>naturalOrder());

        List<String> expectedResourceIds =
                sortDocumentsAndCollectResourceIds("propInt", d -> d.getInt("propInt"), validatorComparator)
                .stream().limit(topValue).collect(Collectors.toList());

        int expectedPageSize = expectedNumberOfPages(expectedResourceIds.size(), pageSize);

        FeedResponseListValidator<InternalObjectNode> validator = new FeedResponseListValidator.Builder<InternalObjectNode>()
                .containsExactly(expectedResourceIds)
                .numberOfPages(expectedPageSize)
                .allPagesSatisfy(new FeedResponseValidator.Builder<InternalObjectNode>()
                        .hasRequestChargeHeader().build())
                .totalRequestChargeIsAtLeast(numberOfPartitions * (topValue > 0 ? minQueryRequestChargePerPartition : 1))
                .build();

        validateQuerySuccess(queryObservable.byPage(pageSize), validator);
    }

    private <T> List<String> sortDocumentsAndCollectResourceIds(String propName, Function<InternalObjectNode, T> extractProp, Comparator<T> comparer) {
        return createdDocuments.stream()
                               .filter(d -> d.getMap().containsKey(propName)) // removes undefined
                               .sorted((d1, d2) -> comparer.compare(extractProp.apply(d1), extractProp.apply(d2)))
                               .map(Resource::getResourceId).collect(Collectors.toList());
    }

    @SuppressWarnings("unchecked")
    private <T> List<T> sortDocumentsAndCollectValues(String propName,
                                                      Function<InternalObjectNode, T> extractProp, Comparator<T> comparer) {
        return createdDocuments.stream()
                   .filter(d -> d.getMap().containsKey(propName)) // removes undefined
                   .sorted((d1, d2) -> comparer.compare(extractProp.apply(d1), extractProp.apply(d2)))
                   .map(d -> (T)d.getMap().get(propName))
                   .collect(Collectors.toList());
    }

    @Test(groups = { "query" }, timeOut = TIMEOUT)
    public void queryScopedToSinglePartition_StartWithContinuationToken() throws Exception {
        String query = "SELECT * FROM r ORDER BY r.propScopedPartitionInt ASC";
        CosmosQueryRequestOptions options = new CosmosQueryRequestOptions();
        options.setPartitionKey(new PartitionKey("duplicatePartitionKeyValue"));
        CosmosPagedFlux<InternalObjectNode> queryObservable = createdCollection.queryItems(query, options, InternalObjectNode.class);

        int preferredPageSize = 3;
        AtomicReference<FeedResponse<InternalObjectNode>> value = new AtomicReference<>();
        StepVerifier.create(queryObservable.byPage(preferredPageSize).take(1))
            .consumeNextWith(value::set)
            .verifyComplete();

        FeedResponse<InternalObjectNode> page = value.get();
        assertThat(page.getResults()).hasSize(3);

        assertThat(page.getContinuationToken()).isNotEmpty();

        queryObservable = createdCollection.queryItems(query, options, InternalObjectNode.class);

        List<InternalObjectNode> expectedDocs = createdDocuments.stream()
                                                                .filter(d -> (StringUtils.equals("duplicatePartitionKeyValue", d.getString("mypk"))))
                                                                .filter(d -> (d.getInt("propScopedPartitionInt") > 2)).collect(Collectors.toList());
        int expectedPageSize = (expectedDocs.size() + preferredPageSize - 1) / preferredPageSize;

        assertThat(expectedDocs).hasSize(10 - 3);

        FeedResponseListValidator<InternalObjectNode> validator = null;

        validator = new FeedResponseListValidator.Builder<InternalObjectNode>()
            .containsExactly(expectedDocs.stream()
                .sorted((e1, e2) -> Integer.compare(e1.getInt("propScopedPartitionInt"),
                    e2.getInt("propScopedPartitionInt")))
                .map(d -> d.getResourceId()).collect(Collectors.toList()))
            .numberOfPages(expectedPageSize)
            .allPagesSatisfy(new FeedResponseValidator.Builder<InternalObjectNode>()
                .requestChargeGreaterThanOrEqualTo(1.0).build())
            .build();

        validateQuerySuccess(queryObservable.byPage(page.getContinuationToken(), preferredPageSize), validator);
    }

    @Test(groups = { "query" }, timeOut = TIMEOUT)
	public void orderByContinuationTokenRoundTrip() throws Exception {
        {
        	// Positive
            OrderByContinuationToken orderByContinuationToken = new OrderByContinuationToken(
                    new CompositeContinuationToken(
                            "asdf",
                            new Range<String>("A", "D", false, true)),
                    new QueryItem[] {new QueryItem("{\"item\" : 42}")},
                    "rid",
                    false);
            String serialized = orderByContinuationToken.toString();
            ValueHolder<OrderByContinuationToken> outOrderByContinuationToken = new ValueHolder<OrderByContinuationToken>();

            assertThat(OrderByContinuationToken.tryParse(serialized, outOrderByContinuationToken)).isTrue();
            OrderByContinuationToken deserialized = outOrderByContinuationToken.v;
            CompositeContinuationToken compositeContinuationToken = deserialized.getCompositeContinuationToken();
            String token = compositeContinuationToken.getToken();
            Range<String> range = compositeContinuationToken.getRange();
            assertThat(token).isEqualTo("asdf");
            assertThat(range.getMin()).isEqualTo("A");
            assertThat(range.getMax()).isEqualTo("D");
            assertThat(range.isMinInclusive()).isEqualTo(false);
            assertThat(range.isMaxInclusive()).isEqualTo(true);

            QueryItem[] orderByItems = deserialized.getOrderByItems();
            assertThat(orderByItems).isNotNull();
            assertThat(orderByItems.length).isEqualTo(1);
            assertThat(orderByItems[0].getItem()).isEqualTo(42);

            String rid = deserialized.getRid();
            assertThat(rid).isEqualTo("rid");

            boolean inclusive = deserialized.getInclusive();
            assertThat(inclusive).isEqualTo(false);
        }

        {
        	// Negative
        	ValueHolder<OrderByContinuationToken> outOrderByContinuationToken = new ValueHolder<OrderByContinuationToken>();
        	assertThat(OrderByContinuationToken.tryParse("{\"property\" : \"Not a valid Order By Token\"}", outOrderByContinuationToken)).isFalse();
        }
	}
    @Test(groups = { "query" }, timeOut = TIMEOUT * 10, dataProvider = "sortOrder")
    public void queryDocumentsWithOrderByContinuationTokensInteger(String sortOrder) throws Exception {
        // Get Actual
        String query = String.format("SELECT * FROM r where r.propInt != null ORDER BY r.propInt %s", sortOrder);

        // Get Expected
        Comparator<Integer> order = sortOrder.equals("ASC")?Comparator.naturalOrder():Comparator.reverseOrder();
        Comparator<Integer> validatorComparator = Comparator.nullsFirst(order);

        List<String> expectedResourceIds = sortDocumentsAndCollectResourceIds("propInt", d -> d.getInt("propInt"), validatorComparator);
        this.queryWithContinuationTokensAndPageSizes(query, new int[] { 1, 5, 10, 100}, expectedResourceIds);
    }

    @Test(groups = { "query" }, timeOut = TIMEOUT * 10, dataProvider = "sortOrder")
    public void queryDocumentsWithOrderByContinuationTokensString(String sortOrder) throws Exception {
        // Get Actual
        String query = String.format("SELECT * FROM c ORDER BY c.id %s", sortOrder);

        // Get Expected
        Comparator<String> order = sortOrder.equals("ASC")?Comparator.naturalOrder():Comparator.reverseOrder();
        Comparator<String> validatorComparator = Comparator.nullsFirst(order);

        List<String> expectedResourceIds = sortDocumentsAndCollectResourceIds("id", d -> d.getString("id"), validatorComparator);
        this.queryWithContinuationTokensAndPageSizes(query, new int[] { 1, 5, 10, 100 }, expectedResourceIds);
    }

    @Test(groups = { "query" }, timeOut = TIMEOUT * 10, dataProvider = "sortOrder")
    public void queryDocumentsWithOrderByContinuationTokensSpecialCharacterStrings(String sortOrder) {
        String query = String.format("SELECT * FROM c ORDER BY c.sortKey %s", sortOrder);
        assertContinuationPagingMatchesFullDrain(query);
    }

    @Test(groups = { "query" }, timeOut = TIMEOUT * 10, dataProvider = "sortOrder")
    public void queryDocumentsWithMultiOrderByContinuationTokensSpecialCharacterStrings(String sortOrder) {
        String query = String.format("SELECT * FROM c ORDER BY c.sortKey %s, c.rank %s", sortOrder, sortOrder);
        assertContinuationPagingMatchesFullDrain(query);
    }

    @Test(groups = { "query" }, timeOut = TIMEOUT * 10, dataProvider = "sortOrder")
    public void queryDocumentsWithInvalidOrderByContinuationTokensString(String sortOrder) throws Exception {
        // Get Actual
        String query = String.format("SELECT * FROM c ORDER BY c.id %s", sortOrder);

        // Get Expected
        Comparator<String> validatorComparator;
        if(sortOrder.equals("ASC")) {
            validatorComparator = Comparator.nullsFirst(Comparator.<String>naturalOrder());
        }else{
            validatorComparator = Comparator.nullsFirst(Comparator.<String>reverseOrder());
        }
        List<String> expectedResourceIds = sortDocumentsAndCollectResourceIds("id", d -> d.getString("id"), validatorComparator);
        this.assertInvalidContinuationToken(query, new int[] { 1, 5, 10, 100 }, expectedResourceIds);
    }

    @Test(groups = {"query"}, timeOut = TIMEOUT, dataProvider = "sortOrder")
    public void queryOrderByArray(String sortOrder) throws Exception {
        String query = String.format("SELECT * FROM r where r.propArray != null ORDER BY r.propArray %s", sortOrder);

        int pageSize = 3;
        List<InternalObjectNode> results1 = this.queryWithContinuationTokens(query, pageSize);
        List<InternalObjectNode> results2 = this.queryWithContinuationTokens(query, this.createdDocuments.size());

        // If order by item type is array (for exampel [1, 2]), we can not get a predictable ordering, only check it always return consistent order
        // and also continuation token is not supported
        assertThat(results1.stream().map(r -> r.getResourceId()).collect(Collectors.toList()))
            .containsExactlyElementsOf(results2.stream().limit(pageSize).map(r -> r.getResourceId()).collect(Collectors.toList()));
    }

    @Test(groups = {"query"}, timeOut = TIMEOUT, dataProvider = "sortOrder")
    public void queryOrderByObject(String sortOrder) throws Exception {
        String query = String.format("SELECT * FROM r where r.propObject != null ORDER BY r.propObject %s", sortOrder);

        int pageSize = 3;
        List<InternalObjectNode> results1 = this.queryWithContinuationTokens(query, pageSize);
        List<InternalObjectNode> results2 = this.queryWithContinuationTokens(query, this.createdDocuments.size());

        // If order by item type is object (for example {"prop": "value"}, we can not get a predictable ordering, only check it always return with consistent order
        // and also continuation token is not supported
        assertThat(results1.stream().map(r -> r.getResourceId()).collect(Collectors.toList()))
            .containsExactlyElementsOf(results2.stream().limit(pageSize).map(r -> r.getResourceId()).collect(Collectors.toList()));
    }

    public InternalObjectNode createDocument(CosmosAsyncContainer cosmosContainer, Map<String, Object> keyValueProps) {
        InternalObjectNode docDefinition = getDocumentDefinition(keyValueProps);
        return BridgeInternal.getProperties(cosmosContainer.createItem(docDefinition).block());
    }

    public List<InternalObjectNode> bulkInsertDocs(CosmosAsyncContainer cosmosContainer, List<Map<String, Object>> keyValuePropsList) {

        ArrayList<InternalObjectNode> result = new ArrayList<InternalObjectNode>();

        for(Map<String, Object> keyValueProps: keyValuePropsList) {
            InternalObjectNode docDefinition = getDocumentDefinition(keyValueProps);
            result.add(docDefinition);
        }

        return insertAllItemsBlocking(cosmosContainer, result, true);
    }

    @BeforeMethod(groups = { "query" })
    public void beforeMethod() throws Exception {
        // add a cool off time
        CosmosNettyLeakDetectorFactory.resetIdentifiedLeaks();
    }

    @AfterMethod(groups = { "query" }, alwaysRun = true)
    public void afterMethod() throws Exception {
        logger.info("captureNettyLeaks: {}", captureNettyLeaks());
    }

    @BeforeClass(groups = { "query" }, timeOut = 4 * SETUP_TIMEOUT)
    public void before_OrderbyDocumentQueryTest() throws Exception {
        client = getClientBuilder().buildAsyncClient();
        createdDatabase = getSharedCosmosDatabase(client);
        createdCollection = getSharedMultiPartitionCosmosContainer(client);
        cleanUpContainer(createdCollection);
        String containerName = "roundTripsContainer-" + UUID.randomUUID();
        roundTripsContainer = createCollection(
            createdDatabase,
            new CosmosContainerProperties(containerName, "/mypk"),
            new CosmosContainerRequestOptions(),
            10100);
        waitForCollectionToBeAvailableToRead(roundTripsContainer, /* probeClient */ null);
        setupRoundTripContainer();
        setupSpecialCharactersContainer();

        List<Map<String, Object>> keyValuePropsList = new ArrayList<>();
        Map<String, Object> props;
        boolean flag = false;
        final int initialDocumentsSize = 30;

        for(int i = 0; i < initialDocumentsSize; i++) {
            props = new HashMap<>();
            props.put("propInt", i);
            props.put("propStr", String.valueOf(i));

            List<Integer> orderByArray = new ArrayList<Integer>();
            Map<String, String> orderByObject = new HashMap<>();
            for (int k = 0; k < 3; k++) {
                orderByArray.add(k + i);
                orderByObject.put("key1", String.valueOf(i));
                orderByObject.put("key2", String.valueOf(orderByArray.get(k)));
            }
            props.put("propArray", orderByArray);
            props.put("propObject", orderByObject);
            switch (i % 8) {
                case 0:
                    props.put(PROP_MIXED, i);
                    props.put(PROPTYPE, "number");
                    break;
                case 1:
                    props.put(PROP_MIXED, String.valueOf(i));
                    props.put(PROPTYPE, "string");
                    break;
                case 2:
                    props.put(PROP_MIXED, orderByArray);
                    props.put(PROPTYPE, "array");
                    break;
                case 3:
                    props.put(PROP_MIXED, orderByObject);
                    props.put(PROPTYPE, "object");
                    break;
                case 4:
                    props.put(PROP_MIXED, (float)i*3.17);
                    props.put(PROPTYPE, "number");
                    break;
                case 5:
                    props.put(PROP_MIXED, null);
                    props.put(PROPTYPE, "null");
                    break;
                case 6:
                    flag = !flag;
                    props.put(PROP_MIXED, flag);
                    props.put(PROPTYPE, "boolean");
                    break;
                default:
                    // skips the propMixed
                    break;
            }
            keyValuePropsList.add(props);
        }

        //undefined values
        props = new HashMap<>();
        keyValuePropsList.add(props);

        createdDocuments = bulkInsertDocs(createdCollection, keyValuePropsList);

        for(int i = 0; i < 10; i++) {
            Map<String, Object> p = new HashMap<>();
            p.put("propScopedPartitionInt", i);
            InternalObjectNode doc = getDocumentDefinition("duplicatePartitionKeyValue", UUID.randomUUID().toString(), p);
            createdDocuments.add(createDocument(createdCollection, doc));
        }

        numberOfPartitions = CosmosBridgeInternal.getAsyncDocumentClient(client)
                .readPartitionKeyRanges("dbs/" + createdDatabase.getId() + "/colls/" + createdCollection.getId(), (CosmosQueryRequestOptions) null)
                .flatMap(p -> Flux.fromIterable(p.getResults())).collectList().single().block().size();

        waitIfNeededForReplicasToCatchUp(getClientBuilder());
        updateCollectionIndex();
    }

    private void setupSpecialCharactersContainer() {
        CosmosContainerProperties properties =
            new CosmosContainerProperties("specialCharactersContainer-" + UUID.randomUUID(), "/mypk");
        IndexingPolicy indexingPolicy = new IndexingPolicy();
        List<List<CompositePath>> compositeIndexes = new ArrayList<>();
        for (CompositePathSortOrder order : CompositePathSortOrder.values()) {
            compositeIndexes.add(Arrays.asList(
                new CompositePath().setPath("/sortKey").setOrder(order),
                new CompositePath().setPath("/rank").setOrder(order)));
        }
        indexingPolicy.setCompositeIndexes(compositeIndexes);
        properties.setIndexingPolicy(indexingPolicy);
        specialCharactersContainer = createCollection(
            createdDatabase, properties, new CosmosContainerRequestOptions(), 10100);
        waitForCollectionToBeAvailableToRead(specialCharactersContainer, /* probeClient */ null);

        String[] sortKeys = {
            "alpha", "\"quoted\"", "back\\slash", "trailing\\", "escaped\\\"quote", "it's", "path/segment",
            "line\nbreak", "ctrl\u0001char", "emoji \uD83D\uDE00", "zulu"
        };
        List<InternalObjectNode> docs = new ArrayList<>();
        int n = 0;
        for (String sortKey : sortKeys) {
            for (int rank = 0; rank < 2; rank++) {
                InternalObjectNode doc = new InternalObjectNode();
                doc.setId("doc-" + n);
                doc.set("mypk", "pk-" + n);
                doc.set("sortKey", sortKey);
                doc.set("rank", rank);
                docs.add(doc);
                n++;
            }
        }
        specialCharactersDocumentCount = docs.size();
        insertAllItemsBlocking(specialCharactersContainer, docs, true);
    }

    private void assertContinuationPagingMatchesFullDrain(String query) {
        List<String> expectedIds = this.queryWithContinuationTokens(specialCharactersContainer, query, 1000)
            .stream().map(Resource::getId).collect(Collectors.toList());
        assertThat(expectedIds).hasSize(specialCharactersDocumentCount).doesNotHaveDuplicates();

        for (int pageSize : new int[] { 1, 2, 5 }) {
            List<String> actualIds = this.queryWithContinuationTokens(specialCharactersContainer, query, pageSize)
                .stream().map(Resource::getId).collect(Collectors.toList());
            assertThat(actualIds).as("page size %d", pageSize).containsExactlyElementsOf(expectedIds);
        }
    }

    private void setupRoundTripContainer() {
        String pk = "pk1";
        for (int i = 0; i < 15; i++) {
            RoundTripDocument doc;
            if (i < 13) {
                 doc = new RoundTripDocument(UUID.randomUUID().toString(), pk, "testing", 3);
            } else if (i == 13) {
                doc = new RoundTripDocument(UUID.randomUUID().toString(), pk, "testing", 4);
            } else {
                doc = new RoundTripDocument(UUID.randomUUID().toString(), pk, "testing", 5);
            }
            roundTripsContainer.createItem(doc).block();
        }
        pk = "pk2";
        for (int i = 0; i < 10; i++) {
            RoundTripDocument doc;
            if (i < 1) {
                doc = new RoundTripDocument(UUID.randomUUID().toString(), pk, "testing", 4);
            } else if (i < 3) {
                doc = new RoundTripDocument(UUID.randomUUID().toString(), pk, "testing", 5);
            } else if (i < 8) {
                doc = new RoundTripDocument(UUID.randomUUID().toString(), pk, "testing", 6);
            } else if (i < 9) {
               doc = new RoundTripDocument(UUID.randomUUID().toString(), pk, "testing", 7);
            } else {
                doc = new RoundTripDocument(UUID.randomUUID().toString(), pk, "testing", 8);
            }
            roundTripsContainer.createItem(doc).block();
        }
        pk = "pk3";
        for (int i = 0; i < 11; i++) {
            RoundTripDocument doc;
            if (i < 2) {
                doc = new RoundTripDocument(UUID.randomUUID().toString(), pk, "testing", 4);
            } else if (i < 5){
                doc = new RoundTripDocument(UUID.randomUUID().toString(), pk, "testing", 5);
            } else if (i < 7) {
                doc = new RoundTripDocument(UUID.randomUUID().toString(), pk, "testing", 6);
            } else if (i < 9) {
                doc = new RoundTripDocument(UUID.randomUUID().toString(), pk, "testing", 7);
            } else {
                doc = new RoundTripDocument(UUID.randomUUID().toString(), pk, "testing", 8);
            }
            roundTripsContainer.createItem(doc).block();
        }
    }

    @Test(groups = { "query" }, timeOut = TIMEOUT)
    public void queryDocumentsValidateContentWithObjectNode() throws Exception {
        // removes undefined
        InternalObjectNode expectedDocument = createdDocuments
            .stream()
            .filter(d -> d.getMap().containsKey("propInt"))
            .min(Comparator.comparing(o -> String.valueOf(o.get("propInt")))).get();

        String query = String.format("SELECT * from root r where r.propInt = %d ORDER BY r.propInt ASC"
            , expectedDocument.getInt("propInt"));

        CosmosQueryRequestOptions options = new CosmosQueryRequestOptions();

        CosmosPagedFlux<ObjectNode> queryObservable = createdCollection.queryItems(query, options, ObjectNode.class);

        List<String> expectedResourceIds = new ArrayList<>();
        expectedResourceIds.add(expectedDocument.getResourceId());

        Map<String, ResourceValidator<InternalObjectNode>> resourceIDToValidator = new HashMap<>();

        resourceIDToValidator.put(expectedDocument.getResourceId(),
            new ResourceValidator.Builder<InternalObjectNode>().areEqual(expectedDocument).build());

        FeedResponseListValidator<InternalObjectNode> validator = new FeedResponseListValidator.Builder<InternalObjectNode>()
            .numberOfPages(1)
            .containsExactly(expectedResourceIds)
            .validateAllResources(resourceIDToValidator)
            .totalRequestChargeIsAtLeast(numberOfPartitions * minQueryRequestChargePerPartition)
            .allPagesSatisfy(new FeedResponseValidator.Builder<InternalObjectNode>().hasRequestChargeHeader().build())
            .hasValidQueryMetrics(true)
            .build();

        validateQuerySuccess(queryObservable.byPage().map(response ->  ImplementationBridgeHelpers
            .FeedResponseHelper
            .getFeedResponseAccessor()
            .convertGenericType(
                response,
                objectNode -> new InternalObjectNode(objectNode)
            )), validator);
    }

    private void updateCollectionIndex() {
        CosmosContainerProperties containerProperties = createdCollection.read().block().getProperties();
        IndexingPolicy indexingPolicy = containerProperties.getIndexingPolicy();
        List<IncludedPath> includedPaths = indexingPolicy.getIncludedPaths();
        IncludedPath includedPath = new IncludedPath("/propMixed/?");
        if (!includedPaths.contains(includedPath)) {
            includedPaths.add(includedPath);
            indexingPolicy.setIncludedPaths(includedPaths);
            containerProperties.setIndexingPolicy(indexingPolicy);
            createdCollection.replace(containerProperties).block();
        }
    }

    @AfterClass(groups = { "query" }, timeOut = SHUTDOWN_TIMEOUT, alwaysRun = true)
    public void afterClass() {
        safeDeleteCollection(specialCharactersContainer);
        safeClose(client);
    }

    private void assertInvalidContinuationToken(String query, int[] pageSize, List<String> expectedIds) {
        String requestContinuation = null;
        do {
            CosmosQueryRequestOptions options = new CosmosQueryRequestOptions();

            options.setMaxDegreeOfParallelism(2);
            OrderByContinuationToken orderByContinuationToken = new OrderByContinuationToken(
                    new CompositeContinuationToken(
                            "asdf",
                            new Range<String>("A", "D", false, true)),
                    new QueryItem[] {new QueryItem("{\"item\" : 42}")},
                    "rid",
                    false);
            CosmosPagedFlux<InternalObjectNode> queryObservable = createdCollection.queryItems(query,
                    options, InternalObjectNode.class);

            //Observable<FeedResponse<Document>> firstPageObservable = queryObservable.first();
            StepVerifier.create(queryObservable.byPage(orderByContinuationToken.toString(), 1))
                .expectError(CosmosException.class)
                .verify(Duration.ofMillis(TIMEOUT));
        } while (requestContinuation != null);
    }

    private void queryWithContinuationTokensAndPageSizes(String query, int[] pageSizes, List<String> expectedIds) {
        for (int pageSize : pageSizes) {
            List<InternalObjectNode> receivedDocuments = this.queryWithContinuationTokens(query, pageSize);
            List<String> actualIds = new ArrayList<String>();
            for (InternalObjectNode document : receivedDocuments) {
                actualIds.add(document.getResourceId());
            }

            assertThat(actualIds).containsExactlyElementsOf(expectedIds);
        }
    }

    private List<InternalObjectNode> queryWithContinuationTokens(String query, int pageSize) {
        return queryWithContinuationTokens(createdCollection, query, pageSize);
    }

    private List<InternalObjectNode> queryWithContinuationTokens(CosmosAsyncContainer container, String query, int pageSize) {
        String requestContinuation = null;
        List<String> continuationTokens = new ArrayList<String>();
        List<InternalObjectNode> receivedDocuments = new ArrayList<InternalObjectNode>();
        do {
            CosmosQueryRequestOptions options = new CosmosQueryRequestOptions();

            options.setMaxDegreeOfParallelism(2);
            CosmosPagedFlux<InternalObjectNode> queryObservable = container.queryItems(query,
                    options, InternalObjectNode.class);

            //Observable<FeedResponse<Document>> firstPageObservable = queryObservable.byPage().first();
            AtomicReference<FeedResponse<InternalObjectNode>> value = new AtomicReference<>();
            StepVerifier.create(queryObservable.byPage(requestContinuation, pageSize))
                .consumeNextWith(value::set)
                .thenConsumeWhile(Objects::nonNull)
                .verifyComplete();

            FeedResponse<InternalObjectNode> firstPage = value.get();
            requestContinuation = firstPage.getContinuationToken();
            receivedDocuments.addAll(firstPage.getResults());
            continuationTokens.add(requestContinuation);
        } while (requestContinuation != null);

        return receivedDocuments;
    }

    private static InternalObjectNode getDocumentDefinition(String partitionKey, String id, Map<String, Object> keyValuePair) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\n");

        for(String key: keyValuePair.keySet()) {
            Object val = keyValuePair.get(key);
            sb.append("  ");
            sb.append("\"").append(key).append("\"").append(" :" );
            if (val == null) {
                sb.append("null");
            } else {
                sb.append(toJson(val));
            }
            sb.append(",\n");
        }

        sb.append(String.format("  \"id\": \"%s\",\n", id));
        sb.append(String.format("  \"mypk\": \"%s\"\n", partitionKey));
        sb.append("}");

        return new InternalObjectNode(sb.toString());
    }

    private static InternalObjectNode getDocumentDefinition(Map<String, Object> keyValuePair) {
        String uuid = UUID.randomUUID().toString();
        return getDocumentDefinition(uuid, uuid, keyValuePair);
    }

    private static String toJson(Object object){
        try {
            return Utils.getSimpleObjectMapper().writeValueAsString(object);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
		}
	}

    static class RoundTripDocument {
        @JsonProperty("id")
        String id;
        @JsonProperty("mypk")
        String pk;
        @JsonProperty("type")
        String type;
        @JsonProperty("v")
        int v;


        public RoundTripDocument(String id, String pk, String type, int v) {
            this.id = id;
            this.pk = pk;
            this.type = type;
            this.v = v;
        }

        public RoundTripDocument() {
        }

        public String getId() {
            return id;
        }

    }
}
