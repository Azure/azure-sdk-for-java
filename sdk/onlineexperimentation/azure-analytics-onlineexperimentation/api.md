```java
maven {
    parent : com.azure:azure-client-sdk-parent:1.7.0
    properties : com.azure:azure-analytics-onlineexperimentation:1.0.0
    name : Microsoft Azure SDK for Online Experimentation
    description : This package contains Microsoft Azure Online Experimentation client library.
    dependencies {
        // compile scope
        com.azure:azure-core 1.62.0
        com.azure:azure-core-http-netty 1.18.0
    }
}
module com.azure.analytics.onlineexperimentation {
    requires transitive com.azure.core;
    exports com.azure.analytics.onlineexperimentation;
    exports com.azure.analytics.onlineexperimentation.models;
    opens com.azure.analytics.onlineexperimentation.models to com.azure.core;
}
package com.azure.analytics.onlineexperimentation {
    @ServiceClient(builder = OnlineExperimentationClientBuilder, isAsync = true)
    public final class OnlineExperimentationAsyncClient {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        // Service Methods:
        public Mono<ExperimentMetric> activateMetric(String experimentMetricId)
        public Mono<ExperimentMetric> activateMetric(String experimentMetricId, String ifMatch)
        public Mono<Response<ExperimentMetric>> activateMetricWithResponse(String experimentMetricId)
        public Mono<Response<ExperimentMetric>> activateMetricWithResponse(String experimentMetricId, String ifMatch)
        public Mono<ExperimentMetric> createMetric(String experimentMetricId, ExperimentMetric resource)
        public Mono<Response<ExperimentMetric>> createMetricWithResponse(String experimentMetricId, ExperimentMetric resource)
        @Generated public Mono<ExperimentMetric> createOrUpdateMetric(String experimentMetricId, ExperimentMetric resource)
        @Generated public Mono<ExperimentMetric> createOrUpdateMetric(String experimentMetricId, ExperimentMetric resource, RequestConditions requestConditions)
        @Generated public Mono<Response<BinaryData>> createOrUpdateMetricWithResponse(String experimentMetricId, BinaryData resource, RequestOptions requestOptions)
        public Mono<Response<ExperimentMetric>> createOrUpdateMetricWithResponse(String experimentMetricId, ExperimentMetric resource, RequestOptions requestOptions)
        public Mono<ExperimentMetric> deactivateMetric(String experimentMetricId)
        public Mono<ExperimentMetric> deactivateMetric(String experimentMetricId, String ifMatch)
        public Mono<Response<ExperimentMetric>> deactivateMetricWithResponse(String experimentMetricId)
        public Mono<Response<ExperimentMetric>> deactivateMetricWithResponse(String experimentMetricId, String ifMatch)
        @Generated public Mono<Void> deleteMetric(String experimentMetricId)
        @Generated public Mono<Void> deleteMetric(String experimentMetricId, RequestConditions requestConditions)
        @Generated public Mono<Response<Void>> deleteMetricWithResponse(String experimentMetricId, RequestOptions requestOptions)
        @Generated public PagedFlux<ExperimentMetric> listMetrics()
        @Generated public PagedFlux<BinaryData> listMetrics(RequestOptions requestOptions)
        @Generated public PagedFlux<ExperimentMetric> listMetrics(Integer top, Integer skip)
        @Generated public Mono<ExperimentMetric> getMetric(String experimentMetricId)
        @Generated public Mono<ExperimentMetric> getMetric(String experimentMetricId, RequestConditions requestConditions)
        @Generated public Mono<Response<BinaryData>> getMetricWithResponse(String experimentMetricId, RequestOptions requestOptions)
        public Mono<ExperimentMetric> updateMetric(String experimentMetricId, ExperimentMetric resource)
        public Mono<ExperimentMetric> updateMetric(String experimentMetricId, ExperimentMetric resource, String ifMatch)
        public Mono<Response<ExperimentMetric>> updateMetricWithResponse(String experimentMetricId, ExperimentMetric resource)
        public Mono<Response<ExperimentMetric>> updateMetricWithResponse(String experimentMetricId, ExperimentMetric resource, String ifMatch)
        @Generated public Mono<ExperimentMetricValidationResult> validateMetric(ExperimentMetric body)
        @Generated public Mono<Response<BinaryData>> validateMetricWithResponse(BinaryData body, RequestOptions requestOptions)
    }
    @ServiceClient(builder = OnlineExperimentationClientBuilder)
    public final class OnlineExperimentationClient {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        // Service Methods:
        public ExperimentMetric activateMetric(String experimentMetricId)
        public ExperimentMetric activateMetric(String experimentMetricId, String ifMatch)
        public Response<ExperimentMetric> activateMetricWithResponse(String experimentMetricId, RequestOptions requestOptions)
        public ExperimentMetric createMetric(String experimentMetricId, ExperimentMetric resource)
        public Response<ExperimentMetric> createMetricWithResponse(String experimentMetricId, ExperimentMetric resource, RequestOptions requestOptions)
        @Generated public ExperimentMetric createOrUpdateMetric(String experimentMetricId, ExperimentMetric resource)
        @Generated public ExperimentMetric createOrUpdateMetric(String experimentMetricId, ExperimentMetric resource, RequestConditions requestConditions)
        @Generated public Response<BinaryData> createOrUpdateMetricWithResponse(String experimentMetricId, BinaryData resource, RequestOptions requestOptions)
        public Response<ExperimentMetric> createOrUpdateMetricWithResponse(String experimentMetricId, ExperimentMetric resource, RequestOptions requestOptions)
        public ExperimentMetric deactivateMetric(String experimentMetricId)
        public ExperimentMetric deactivateMetric(String experimentMetricId, String ifMatch)
        public Response<ExperimentMetric> deactivateMetricWithResponse(String experimentMetricId, RequestOptions requestOptions)
        @Generated public void deleteMetric(String experimentMetricId)
        @Generated public void deleteMetric(String experimentMetricId, RequestConditions requestConditions)
        @Generated public Response<Void> deleteMetricWithResponse(String experimentMetricId, RequestOptions requestOptions)
        @Generated public PagedIterable<ExperimentMetric> listMetrics()
        @Generated public PagedIterable<BinaryData> listMetrics(RequestOptions requestOptions)
        @Generated public PagedIterable<ExperimentMetric> listMetrics(Integer top, Integer skip)
        @Generated public ExperimentMetric getMetric(String experimentMetricId)
        @Generated public ExperimentMetric getMetric(String experimentMetricId, RequestConditions requestConditions)
        @Generated public Response<BinaryData> getMetricWithResponse(String experimentMetricId, RequestOptions requestOptions)
        public ExperimentMetric updateMetric(String experimentMetricId, ExperimentMetric resource)
        public ExperimentMetric updateMetric(String experimentMetricId, ExperimentMetric resource, String ifMatch)
        public Response<ExperimentMetric> updateMetricWithResponse(String experimentMetricId, ExperimentMetric resource, RequestOptions requestOptions)
        @Generated public ExperimentMetricValidationResult validateMetric(ExperimentMetric body)
        @Generated public Response<BinaryData> validateMetricWithResponse(BinaryData body, RequestOptions requestOptions)
        // Non-Service Methods:
        public String apiReviewSmokeTest()
    }
    @ServiceClientBuilder(serviceClients = { OnlineExperimentationClient, OnlineExperimentationAsyncClient })
    public final class OnlineExperimentationClientBuilder implements HttpTrait<OnlineExperimentationClientBuilder> , ConfigurationTrait<OnlineExperimentationClientBuilder> , TokenCredentialTrait<OnlineExperimentationClientBuilder> , EndpointTrait<OnlineExperimentationClientBuilder> {
        @Generated public OnlineExperimentationClientBuilder()
        @Generated @Override public OnlineExperimentationClientBuilder addPolicy(HttpPipelinePolicy customPolicy)
        @Generated @Override public OnlineExperimentationClientBuilder clientOptions(ClientOptions clientOptions)
        @Generated @Override public OnlineExperimentationClientBuilder configuration(Configuration configuration)
        @Generated @Override public OnlineExperimentationClientBuilder credential(TokenCredential tokenCredential)
        @Generated @Override public OnlineExperimentationClientBuilder endpoint(String endpoint)
        @Generated @Override public OnlineExperimentationClientBuilder httpClient(HttpClient httpClient)
        @Generated @Override public OnlineExperimentationClientBuilder httpLogOptions(HttpLogOptions httpLogOptions)
        @Generated @Override public OnlineExperimentationClientBuilder pipeline(HttpPipeline pipeline)
        @Generated @Override public OnlineExperimentationClientBuilder retryOptions(RetryOptions retryOptions)
        @Generated public OnlineExperimentationClientBuilder retryPolicy(RetryPolicy retryPolicy)
        @Generated public OnlineExperimentationClientBuilder serviceVersion(OnlineExperimentationServiceVersion serviceVersion)
        @Generated public OnlineExperimentationAsyncClient buildAsyncClient()
        @Generated public OnlineExperimentationClient buildClient()
    }
    public enum OnlineExperimentationServiceVersion implements ServiceVersion {
        V2025_05_31_PREVIEW("2025-05-31-preview");
        public static OnlineExperimentationServiceVersion getLatest() // returns V2025_05_31_PREVIEW
        @Override public String getVersion()
    }
}
package com.azure.analytics.onlineexperimentation.models {
    @Fluent
    public final class AggregatedValue implements JsonSerializable<AggregatedValue> {
        @Generated public AggregatedValue()
        @Generated public String getEventName()
        @Generated public AggregatedValue setEventName(String eventName)
        @Generated public String getEventProperty()
        @Generated public AggregatedValue setEventProperty(String eventProperty)
        @Generated public String getFilter()
        @Generated public AggregatedValue setFilter(String filter)
    }
    @Fluent
    public final class AverageMetricDefinition extends ExperimentMetricDefinition {
        @Generated public AverageMetricDefinition()
        @Generated public static AverageMetricDefinition fromJson(JsonReader jsonReader) throws IOException
        @Generated @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        @Generated @Override public ExperimentMetricType getType()
        @Generated public AggregatedValue getValue()
        @Generated public AverageMetricDefinition setValue(AggregatedValue value)
    }
    public final class DesiredDirection extends ExpandableStringEnum<DesiredDirection> {
        @Generated public static final DesiredDirection INCREASE = fromString("Increase");
        @Generated public static final DesiredDirection DECREASE = fromString("Decrease");
        @Generated public static final DesiredDirection NEUTRAL = fromString("Neutral");
        @Deprecated @Generated public DesiredDirection()
        @Generated public static DesiredDirection fromString(String name)
        @Generated public static Collection<DesiredDirection> values()
    }
    public final class DiagnosticCode extends ExpandableStringEnum<DiagnosticCode> {
        @Generated public static final DiagnosticCode FAILED_SCHEMA_VALIDATION = fromString("FailedSchemaValidation");
        @Generated public static final DiagnosticCode INVALID_EVENT_CONDITION = fromString("InvalidEventCondition");
        @Generated public static final DiagnosticCode UNSUPPORTED_EVENT_CONDITION = fromString("UnsupportedEventCondition");
        @Generated public static final DiagnosticCode INVALID_EXPERIMENT_METRIC_DEFINITION = fromString("InvalidExperimentMetricDefinition");
        @Deprecated @Generated public DiagnosticCode()
        @Generated public static DiagnosticCode fromString(String name)
        @Generated public static Collection<DiagnosticCode> values()
    }
    @Immutable
    public final class DiagnosticDetail implements JsonSerializable<DiagnosticDetail> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public DiagnosticCode getCode()
        @Generated public String getMessage()
    }
    @Fluent
    public final class EventCountMetricDefinition extends ExperimentMetricDefinition {
        @Generated public EventCountMetricDefinition()
        @Generated public ObservedEvent getEvent()
        @Generated public EventCountMetricDefinition setEvent(ObservedEvent event)
        @Generated public static EventCountMetricDefinition fromJson(JsonReader jsonReader) throws IOException
        @Generated @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        @Generated @Override public ExperimentMetricType getType()
    }
    @Fluent
    public final class EventRateMetricDefinition extends ExperimentMetricDefinition {
        @Generated public EventRateMetricDefinition()
        @Generated public ObservedEvent getEvent()
        @Generated public EventRateMetricDefinition setEvent(ObservedEvent event)
        @Generated public static EventRateMetricDefinition fromJson(JsonReader jsonReader) throws IOException
        @Generated public String getRateCondition()
        @Generated public EventRateMetricDefinition setRateCondition(String rateCondition)
        @Generated @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        @Generated @Override public ExperimentMetricType getType()
    }
    @Fluent
    public final class ExperimentMetric implements JsonSerializable<ExperimentMetric> {
        @Generated public ExperimentMetric()
        @Generated public List<String> getCategories()
        @Generated public ExperimentMetric setCategories(List<String> categories)
        @Generated public ExperimentMetricDefinition getDefinition()
        @Generated public ExperimentMetric setDefinition(ExperimentMetricDefinition definition)
        @Generated public String getDescription()
        @Generated public ExperimentMetric setDescription(String description)
        @Generated public DesiredDirection getDesiredDirection()
        @Generated public ExperimentMetric setDesiredDirection(DesiredDirection desiredDirection)
        @Generated public String getDisplayName()
        @Generated public ExperimentMetric setDisplayName(String displayName)
        @Generated public String getETag()
        @Generated public String getId()
        @Generated public OffsetDateTime getLastModifiedAt()
        @Generated public LifecycleStage getLifecycle()
        @Generated public ExperimentMetric setLifecycle(LifecycleStage lifecycle)
    }
    @Immutable
    public class ExperimentMetricDefinition implements JsonSerializable<ExperimentMetricDefinition> {
        @Generated public ExperimentMetricDefinition()
        @Generated public ExperimentMetricType getType()
    }
    public final class ExperimentMetricType extends ExpandableStringEnum<ExperimentMetricType> {
        @Generated public static final ExperimentMetricType EVENT_COUNT = fromString("EventCount");
        @Generated public static final ExperimentMetricType USER_COUNT = fromString("UserCount");
        @Generated public static final ExperimentMetricType EVENT_RATE = fromString("EventRate");
        @Generated public static final ExperimentMetricType USER_RATE = fromString("UserRate");
        @Generated public static final ExperimentMetricType SUM = fromString("Sum");
        @Generated public static final ExperimentMetricType AVERAGE = fromString("Average");
        @Generated public static final ExperimentMetricType PERCENTILE = fromString("Percentile");
        @Deprecated @Generated public ExperimentMetricType()
        @Generated public static ExperimentMetricType fromString(String name)
        @Generated public static Collection<ExperimentMetricType> values()
    }
    @Immutable
    public final class ExperimentMetricValidationResult implements JsonSerializable<ExperimentMetricValidationResult> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public List<DiagnosticDetail> getDiagnostics()
        @Generated public boolean isValid()
    }
    public final class LifecycleStage extends ExpandableStringEnum<LifecycleStage> {
        @Generated public static final LifecycleStage ACTIVE = fromString("Active");
        @Generated public static final LifecycleStage INACTIVE = fromString("Inactive");
        @Deprecated @Generated public LifecycleStage()
        @Generated public static LifecycleStage fromString(String name)
        @Generated public static Collection<LifecycleStage> values()
    }
    @Fluent
    public final class ObservedEvent implements JsonSerializable<ObservedEvent> {
        @Generated public ObservedEvent()
        public ObservedEvent(String eventName)
        @Generated public String getEventName()
        @Generated public ObservedEvent setEventName(String eventName)
        @Generated public String getFilter()
        @Generated public ObservedEvent setFilter(String filter)
    }
    @Fluent
    public final class PercentileMetricDefinition extends ExperimentMetricDefinition {
        @Generated public PercentileMetricDefinition()
        @Generated public static PercentileMetricDefinition fromJson(JsonReader jsonReader) throws IOException
        @Generated public double getPercentile()
        @Generated public PercentileMetricDefinition setPercentile(double percentile)
        @Generated @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        @Generated @Override public ExperimentMetricType getType()
        @Generated public AggregatedValue getValue()
        @Generated public PercentileMetricDefinition setValue(AggregatedValue value)
    }
    @Fluent
    public final class SumMetricDefinition extends ExperimentMetricDefinition {
        @Generated public SumMetricDefinition()
        @Generated public static SumMetricDefinition fromJson(JsonReader jsonReader) throws IOException
        @Generated @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        @Generated @Override public ExperimentMetricType getType()
        @Generated public AggregatedValue getValue()
        @Generated public SumMetricDefinition setValue(AggregatedValue value)
    }
    @Fluent
    public final class UserCountMetricDefinition extends ExperimentMetricDefinition {
        @Generated public UserCountMetricDefinition()
        @Generated public ObservedEvent getEvent()
        @Generated public UserCountMetricDefinition setEvent(ObservedEvent event)
        @Generated public static UserCountMetricDefinition fromJson(JsonReader jsonReader) throws IOException
        @Generated @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        @Generated @Override public ExperimentMetricType getType()
    }
    @Fluent
    public final class UserRateMetricDefinition extends ExperimentMetricDefinition {
        @Generated public UserRateMetricDefinition()
        @Generated public ObservedEvent getEndEvent()
        @Generated public UserRateMetricDefinition setEndEvent(ObservedEvent endEvent)
        @Generated public static UserRateMetricDefinition fromJson(JsonReader jsonReader) throws IOException
        @Generated public ObservedEvent getStartEvent()
        @Generated public UserRateMetricDefinition setStartEvent(ObservedEvent startEvent)
        @Generated @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        @Generated @Override public ExperimentMetricType getType()
    }
}
```
