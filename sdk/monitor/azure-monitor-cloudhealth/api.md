```java
maven {
    parent : com.azure:azure-client-sdk-parent:1.7.0
    properties : com.azure:azure-monitor-cloudhealth:1.0.0-beta.1
    name : Microsoft Azure SDK for DataPlane
    description : This package contains Microsoft Azure DataPlane client library.
    dependencies {
        // compile scope
        com.azure:azure-core 1.62.0
        com.azure:azure-core-http-netty 1.18.0
    }
}
module com.azure.monitor.cloudhealth {
    requires transitive com.azure.core;
    exports com.azure.monitor.cloudhealth;
    exports com.azure.monitor.cloudhealth.models;
    opens com.azure.monitor.cloudhealth.models to com.azure.core;
}
package com.azure.monitor.cloudhealth {
    @ServiceClient(builder = DataPlaneClientBuilder, isAsync = true)
    public final class DataAnnotationsAsyncClient {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        // Service Methods:
        @Generated public PagedFlux<DataAnnotation> list(String entityName)
        @Generated public PagedFlux<BinaryData> list(String entityName, RequestOptions requestOptions)
        @Generated public PagedFlux<DataAnnotation> list(String entityName, OffsetDateTime startAt, OffsetDateTime endAt, String nextMarker)
    }
    @ServiceClient(builder = DataPlaneClientBuilder)
    public final class DataAnnotationsClient {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        // Service Methods:
        @Generated public PagedIterable<DataAnnotation> list(String entityName)
        @Generated public PagedIterable<BinaryData> list(String entityName, RequestOptions requestOptions)
        @Generated public PagedIterable<DataAnnotation> list(String entityName, OffsetDateTime startAt, OffsetDateTime endAt, String nextMarker)
    }
    @ServiceClientBuilder(serviceClients = { ModelClient, EntityTransitionHistoryClient, EntityClient, EntityHealthStateHistoryClient, EntityHealthAnalysisClient, SignalHistoryClient, DataAnnotationsClient, HealthReportIngestionClient, ModelAsyncClient, EntityTransitionHistoryAsyncClient, EntityAsyncClient, EntityHealthStateHistoryAsyncClient, EntityHealthAnalysisAsyncClient, SignalHistoryAsyncClient, DataAnnotationsAsyncClient, HealthReportIngestionAsyncClient })
    public final class DataPlaneClientBuilder implements HttpTrait<DataPlaneClientBuilder> , ConfigurationTrait<DataPlaneClientBuilder> , TokenCredentialTrait<DataPlaneClientBuilder> , EndpointTrait<DataPlaneClientBuilder> {
        @Generated public DataPlaneClientBuilder()
        @Generated @Override public DataPlaneClientBuilder addPolicy(HttpPipelinePolicy customPolicy)
        @Generated @Override public DataPlaneClientBuilder clientOptions(ClientOptions clientOptions)
        @Generated @Override public DataPlaneClientBuilder configuration(Configuration configuration)
        @Generated @Override public DataPlaneClientBuilder credential(TokenCredential tokenCredential)
        @Generated @Override public DataPlaneClientBuilder endpoint(String endpoint)
        @Generated @Override public DataPlaneClientBuilder httpClient(HttpClient httpClient)
        @Generated @Override public DataPlaneClientBuilder httpLogOptions(HttpLogOptions httpLogOptions)
        @Generated @Override public DataPlaneClientBuilder pipeline(HttpPipeline pipeline)
        @Generated @Override public DataPlaneClientBuilder retryOptions(RetryOptions retryOptions)
        @Generated public DataPlaneClientBuilder retryPolicy(RetryPolicy retryPolicy)
        @Generated public DataPlaneClientBuilder serviceVersion(DataPlaneServiceVersion serviceVersion)
        @Generated public DataAnnotationsAsyncClient buildDataAnnotationsAsyncClient()
        @Generated public DataAnnotationsClient buildDataAnnotationsClient()
        @Generated public EntityAsyncClient buildEntityAsyncClient()
        @Generated public EntityClient buildEntityClient()
        @Generated public EntityHealthAnalysisAsyncClient buildEntityHealthAnalysisAsyncClient()
        @Generated public EntityHealthAnalysisClient buildEntityHealthAnalysisClient()
        @Generated public EntityHealthStateHistoryAsyncClient buildEntityHealthStateHistoryAsyncClient()
        @Generated public EntityHealthStateHistoryClient buildEntityHealthStateHistoryClient()
        @Generated public EntityTransitionHistoryAsyncClient buildEntityTransitionHistoryAsyncClient()
        @Generated public EntityTransitionHistoryClient buildEntityTransitionHistoryClient()
        @Generated public HealthReportIngestionAsyncClient buildHealthReportIngestionAsyncClient()
        @Generated public HealthReportIngestionClient buildHealthReportIngestionClient()
        @Generated public ModelAsyncClient buildModelAsyncClient()
        @Generated public ModelClient buildModelClient()
        @Generated public SignalHistoryAsyncClient buildSignalHistoryAsyncClient()
        @Generated public SignalHistoryClient buildSignalHistoryClient()
    }
    public enum DataPlaneServiceVersion implements ServiceVersion {
        V2026_10_01_PREVIEW("2026-10-01-preview");
        public static DataPlaneServiceVersion getLatest() // returns V2026_10_01_PREVIEW
        @Override public String getVersion()
    }
    @ServiceClient(builder = DataPlaneClientBuilder, isAsync = true)
    public final class EntityAsyncClient {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        // Service Methods:
        @Generated public Mono<EntityDiagnosticSnapshot> get(String entityName)
        @Generated public Mono<EntityDiagnosticSnapshot> get(String entityName, OffsetDateTime timestamp)
        @Generated public PagedFlux<EntityDiagnosisFragment> listDiagnosis(String entityName)
        @Generated public PagedFlux<BinaryData> listDiagnosis(String entityName, RequestOptions requestOptions)
        @Generated public PagedFlux<EntityDiagnosisFragment> listDiagnosis(String entityName, Integer maxDepth, String nextMarker, OffsetDateTime timestamp)
        @Generated public Mono<Response<BinaryData>> getWithResponse(String entityName, RequestOptions requestOptions)
    }
    @ServiceClient(builder = DataPlaneClientBuilder)
    public final class EntityClient {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        // Service Methods:
        @Generated public EntityDiagnosticSnapshot get(String entityName)
        @Generated public EntityDiagnosticSnapshot get(String entityName, OffsetDateTime timestamp)
        @Generated public PagedIterable<EntityDiagnosisFragment> listDiagnosis(String entityName)
        @Generated public PagedIterable<BinaryData> listDiagnosis(String entityName, RequestOptions requestOptions)
        @Generated public PagedIterable<EntityDiagnosisFragment> listDiagnosis(String entityName, Integer maxDepth, String nextMarker, OffsetDateTime timestamp)
        @Generated public Response<BinaryData> getWithResponse(String entityName, RequestOptions requestOptions)
    }
    @ServiceClient(builder = DataPlaneClientBuilder, isAsync = true)
    public final class EntityHealthAnalysisAsyncClient {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        // Service Methods:
        @Generated public Mono<EntityHealthAnalysisQueryResult> getHealthAnalysis(String entityName, List<String> lookbacks)
        @Generated public Mono<EntityHealthAnalysisQueryResult> getHealthAnalysis(String entityName, List<String> lookbacks, OffsetDateTime endAt, OffsetDateTime timestamp)
        @Generated public Mono<Response<BinaryData>> getHealthAnalysisWithResponse(String entityName, List<String> lookbacks, RequestOptions requestOptions)
    }
    @ServiceClient(builder = DataPlaneClientBuilder)
    public final class EntityHealthAnalysisClient {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        // Service Methods:
        @Generated public EntityHealthAnalysisQueryResult getHealthAnalysis(String entityName, List<String> lookbacks)
        @Generated public EntityHealthAnalysisQueryResult getHealthAnalysis(String entityName, List<String> lookbacks, OffsetDateTime endAt, OffsetDateTime timestamp)
        @Generated public Response<BinaryData> getHealthAnalysisWithResponse(String entityName, List<String> lookbacks, RequestOptions requestOptions)
    }
    @ServiceClient(builder = DataPlaneClientBuilder, isAsync = true)
    public final class EntityHealthStateHistoryAsyncClient {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        // Service Methods:
        @Generated public PagedFlux<EntityHealthStatePeriod> list(String entityName)
        @Generated public PagedFlux<BinaryData> list(String entityName, RequestOptions requestOptions)
        @Generated public PagedFlux<EntityHealthStatePeriod> list(String entityName, OffsetDateTime startAt, OffsetDateTime endAt, String nextMarker)
    }
    @ServiceClient(builder = DataPlaneClientBuilder)
    public final class EntityHealthStateHistoryClient {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        // Service Methods:
        @Generated public PagedIterable<EntityHealthStatePeriod> list(String entityName)
        @Generated public PagedIterable<BinaryData> list(String entityName, RequestOptions requestOptions)
        @Generated public PagedIterable<EntityHealthStatePeriod> list(String entityName, OffsetDateTime startAt, OffsetDateTime endAt, String nextMarker)
    }
    @ServiceClient(builder = DataPlaneClientBuilder, isAsync = true)
    public final class EntityTransitionHistoryAsyncClient {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        // Service Methods:
        @Generated public PagedFlux<HealthStateTransition> list(String entityName)
        @Generated public PagedFlux<BinaryData> list(String entityName, RequestOptions requestOptions)
        @Generated public PagedFlux<HealthStateTransition> list(String entityName, OffsetDateTime startAt, OffsetDateTime endAt, String nextMarker)
    }
    @ServiceClient(builder = DataPlaneClientBuilder)
    public final class EntityTransitionHistoryClient {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        // Service Methods:
        @Generated public PagedIterable<HealthStateTransition> list(String entityName)
        @Generated public PagedIterable<BinaryData> list(String entityName, RequestOptions requestOptions)
        @Generated public PagedIterable<HealthStateTransition> list(String entityName, OffsetDateTime startAt, OffsetDateTime endAt, String nextMarker)
    }
    @ServiceClient(builder = DataPlaneClientBuilder, isAsync = true)
    public final class HealthReportIngestionAsyncClient {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        // Service Methods:
        @Generated public Mono<IngestHealthReportResult> ingestHealthReport(String entityName, HealthReportPayload body)
        @Generated public Mono<Response<BinaryData>> ingestHealthReportWithResponse(String entityName, BinaryData body, RequestOptions requestOptions)
    }
    @ServiceClient(builder = DataPlaneClientBuilder)
    public final class HealthReportIngestionClient {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        // Service Methods:
        @Generated public IngestHealthReportResult ingestHealthReport(String entityName, HealthReportPayload body)
        @Generated public Response<BinaryData> ingestHealthReportWithResponse(String entityName, BinaryData body, RequestOptions requestOptions)
    }
    @ServiceClient(builder = DataPlaneClientBuilder, isAsync = true)
    public final class ModelAsyncClient {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        // Service Methods:
        @Generated public Mono<QueryEchoResult> status()
        @Generated public Mono<Response<BinaryData>> statusWithResponse(RequestOptions requestOptions)
    }
    @ServiceClient(builder = DataPlaneClientBuilder)
    public final class ModelClient {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        // Service Methods:
        @Generated public QueryEchoResult status()
        @Generated public Response<BinaryData> statusWithResponse(RequestOptions requestOptions)
    }
    @ServiceClient(builder = DataPlaneClientBuilder, isAsync = true)
    public final class SignalHistoryAsyncClient {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        // Service Methods:
        @Generated public PagedFlux<SignalHistoryDataPoint> list(String entityName, String signalName)
        @Generated public PagedFlux<BinaryData> list(String entityName, String signalName, RequestOptions requestOptions)
        @Generated public PagedFlux<SignalHistoryDataPoint> list(String entityName, String signalName, OffsetDateTime startAt, OffsetDateTime endAt, String nextMarker)
    }
    @ServiceClient(builder = DataPlaneClientBuilder)
    public final class SignalHistoryClient {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        // Service Methods:
        @Generated public PagedIterable<SignalHistoryDataPoint> list(String entityName, String signalName)
        @Generated public PagedIterable<BinaryData> list(String entityName, String signalName, RequestOptions requestOptions)
        @Generated public PagedIterable<SignalHistoryDataPoint> list(String entityName, String signalName, OffsetDateTime startAt, OffsetDateTime endAt, String nextMarker)
    }
}
package com.azure.monitor.cloudhealth.models {
    public final class AggregationType extends ExpandableStringEnum<AggregationType> {
        @Generated public static final AggregationType WORST_OF = fromString("WorstOf");
        @Generated public static final AggregationType BEST_OF = fromString("BestOf");
        @Generated public static final AggregationType MIN_HEALTHY = fromString("MinHealthy");
        @Generated public static final AggregationType MAX_NOT_HEALTHY = fromString("MaxNotHealthy");
        @Deprecated @Generated public AggregationType()
        @Generated public static AggregationType fromString(String name)
        @Generated public static Collection<AggregationType> values()
    }
    public final class AggregationUnit extends ExpandableStringEnum<AggregationUnit> {
        @Generated public static final AggregationUnit ABSOLUTE = fromString("Absolute");
        @Generated public static final AggregationUnit PERCENTAGE = fromString("Percentage");
        @Deprecated @Generated public AggregationUnit()
        @Generated public static AggregationUnit fromString(String name)
        @Generated public static Collection<AggregationUnit> values()
    }
    @Immutable
    public final class DataAnnotation implements JsonSerializable<DataAnnotation> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public Map<String, String> getAnnotationDetails()
        @Generated public String getAnnotationId()
        @Generated public OffsetDateTime getCreatedAt()
        @Generated public String getDescription()
    }
    @Immutable
    public final class EntityDiagnosisAggregationBound implements JsonSerializable<EntityDiagnosisAggregationBound> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public boolean isInclusive()
        @Generated public double getValue()
    }
    @Immutable
    public final class EntityDiagnosisAggregationCalculation implements JsonSerializable<EntityDiagnosisAggregationCalculation> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public EntityDiagnosisAggregationClassificationBand getClassificationBand()
        @Generated public EntityDiagnosisAggregationMetric getMetric()
        @Generated public AggregationUnit getUnit()
        @Generated public Double getValue()
    }
    @Immutable
    public final class EntityDiagnosisAggregationClassificationBand implements JsonSerializable<EntityDiagnosisAggregationClassificationBand> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public EntityDiagnosisAggregationBound getLowerBound()
        @Generated public EntityDiagnosisAggregationBound getUpperBound()
    }
    @Immutable
    public final class EntityDiagnosisAggregationEvidence implements JsonSerializable<EntityDiagnosisAggregationEvidence> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public EntityDiagnosisAggregationCalculation getCalculation()
        @Generated public EntityDiagnosticEffectiveAggregation getEffectiveAggregation()
        @Generated public HealthState getHealthState()
        @Generated public EntityDiagnosisAggregationInputCounts getInputCounts()
    }
    @Immutable
    public final class EntityDiagnosisAggregationInputCounts implements JsonSerializable<EntityDiagnosisAggregationInputCounts> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public int getDegraded()
        @Generated public int getEvaluated()
        @Generated public int getHealthy()
        @Generated public int getTotal()
        @Generated public int getUnhealthy()
        @Generated public int getUnknown()
    }
    public final class EntityDiagnosisAggregationMetric extends ExpandableStringEnum<EntityDiagnosisAggregationMetric> {
        @Generated public static final EntityDiagnosisAggregationMetric WORST_INPUT_HEALTH_STATE = fromString("WorstInputHealthState");
        @Generated public static final EntityDiagnosisAggregationMetric BEST_INPUT_HEALTH_STATE = fromString("BestInputHealthState");
        @Generated public static final EntityDiagnosisAggregationMetric HEALTHY_INPUTS = fromString("HealthyInputs");
        @Generated public static final EntityDiagnosisAggregationMetric NOT_HEALTHY_INPUTS = fromString("NotHealthyInputs");
        @Deprecated @Generated public EntityDiagnosisAggregationMetric()
        @Generated public static EntityDiagnosisAggregationMetric fromString(String name)
        @Generated public static Collection<EntityDiagnosisAggregationMetric> values()
    }
    public final class EntityDiagnosisDependencyBoundary extends ExpandableStringEnum<EntityDiagnosisDependencyBoundary> {
        @Generated public static final EntityDiagnosisDependencyBoundary CYCLE = fromString("Cycle");
        @Generated public static final EntityDiagnosisDependencyBoundary SHARED = fromString("Shared");
        @Generated public static final EntityDiagnosisDependencyBoundary HEALTH_UNKNOWN = fromString("HealthUnknown");
        @Generated public static final EntityDiagnosisDependencyBoundary DEFERRED = fromString("Deferred");
        @Generated public static final EntityDiagnosisDependencyBoundary UNAVAILABLE = fromString("Unavailable");
        @Generated public static final EntityDiagnosisDependencyBoundary MAX_DEPTH = fromString("MaxDepth");
        @Deprecated @Generated public EntityDiagnosisDependencyBoundary()
        @Generated public static EntityDiagnosisDependencyBoundary fromString(String name)
        @Generated public static Collection<EntityDiagnosisDependencyBoundary> values()
    }
    @Immutable
    public final class EntityDiagnosisDependencyEvidence implements JsonSerializable<EntityDiagnosisDependencyEvidence> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public String getAzureResourceId()
        @Generated public EntityDiagnosisDependencyBoundary getBoundary()
        @Generated public HealthState getContributedHealthState()
        @Generated public String getEntityName()
    }
    public final class EntityDiagnosisDeterminingInputCategory extends ExpandableStringEnum<EntityDiagnosisDeterminingInputCategory> {
        @Generated public static final EntityDiagnosisDeterminingInputCategory SIGNAL = fromString("Signal");
        @Generated public static final EntityDiagnosisDeterminingInputCategory SIGNAL_GROUP = fromString("SignalGroup");
        @Generated public static final EntityDiagnosisDeterminingInputCategory DEPENDENCY = fromString("Dependency");
        @Deprecated @Generated public EntityDiagnosisDeterminingInputCategory()
        @Generated public static EntityDiagnosisDeterminingInputCategory fromString(String name)
        @Generated public static Collection<EntityDiagnosisDeterminingInputCategory> values()
    }
    @Immutable
    public final class EntityDiagnosisEntityEvidence implements JsonSerializable<EntityDiagnosisEntityEvidence> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public List<EntityDiagnosisDependencyEvidence> getDependencies()
        @Generated public EntityDiagnosisAggregationEvidence getDependencyAggregation()
        @Generated public List<EntityDiagnosisDeterminingInputCategory> getDeterminingInputCategories()
        @Generated public HealthState getHealthState()
        @Generated public OffsetDateTime getLastHealthTransitionAt()
        @Generated public EntityDiagnosisOutcome getOutcome()
        @Generated public List<EntityDiagnosisSignalGroupAggregationEvidence> getSignalGroupAggregations()
        @Generated public List<EntityDiagnosisSignalEvidence> getSignals()
    }
    @Immutable
    public final class EntityDiagnosisFragment implements JsonSerializable<EntityDiagnosisFragment> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public String getAzureResourceId()
        @Generated public HealthState getContributedHealthState()
        @Generated public String getEntityName()
        @Generated public EntityDiagnosisEntityEvidence getEvidence()
        @Generated public List<String> getNonContributingDependencyNames()
        @Generated public String getParentEntityName()
        @Generated public Map<String, String> getTags()
    }
    public final class EntityDiagnosisOutcome extends ExpandableStringEnum<EntityDiagnosisOutcome> {
        @Generated public static final EntityDiagnosisOutcome CONTRIBUTING_INPUTS_AND_AGGREGATION = fromString("ContributingInputsAndAggregation");
        @Generated public static final EntityDiagnosisOutcome AGGREGATION_ONLY = fromString("AggregationOnly");
        @Generated public static final EntityDiagnosisOutcome NO_ACTIVE_DEGRADATION = fromString("NoActiveDegradation");
        @Generated public static final EntityDiagnosisOutcome HEALTH_UNKNOWN = fromString("HealthUnknown");
        @Generated public static final EntityDiagnosisOutcome EVALUATION_PENDING = fromString("EvaluationPending");
        @Deprecated @Generated public EntityDiagnosisOutcome()
        @Generated public static EntityDiagnosisOutcome fromString(String name)
        @Generated public static Collection<EntityDiagnosisOutcome> values()
    }
    @Immutable
    public final class EntityDiagnosisSignalEvidence implements JsonSerializable<EntityDiagnosisSignalEvidence> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public HealthState getHealthState()
        @Generated public EntityDiagnosisSignalHistory getHistory()
        @Generated public EntityDiagnosisSignalKind getKind()
        @Generated public String getSignalName()
    }
    @Immutable
    public final class EntityDiagnosisSignalGroupAggregationEvidence implements JsonSerializable<EntityDiagnosisSignalGroupAggregationEvidence> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public EntityDiagnosisAggregationEvidence getAggregation()
        @Generated public String getName()
    }
    @Immutable
    public final class EntityDiagnosisSignalHistory implements JsonSerializable<EntityDiagnosisSignalHistory> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public EntityDiagnosisSignalHistoryStatus getStatus()
        @Generated public boolean isTruncated()
        @Generated public List<EntityDiagnosisSignalHistoryPoint> getValue()
    }
    @Immutable
    public final class EntityDiagnosisSignalHistoryPoint implements JsonSerializable<EntityDiagnosisSignalHistoryPoint> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public HealthState getHealthState()
        @Generated public OffsetDateTime getOccurredAt()
        @Generated public Double getValue()
    }
    public final class EntityDiagnosisSignalHistoryStatus extends ExpandableStringEnum<EntityDiagnosisSignalHistoryStatus> {
        @Generated public static final EntityDiagnosisSignalHistoryStatus AVAILABLE = fromString("Available");
        @Generated public static final EntityDiagnosisSignalHistoryStatus UNAVAILABLE = fromString("Unavailable");
        @Generated public static final EntityDiagnosisSignalHistoryStatus BUDGET_LIMITED = fromString("BudgetLimited");
        @Deprecated @Generated public EntityDiagnosisSignalHistoryStatus()
        @Generated public static EntityDiagnosisSignalHistoryStatus fromString(String name)
        @Generated public static Collection<EntityDiagnosisSignalHistoryStatus> values()
    }
    public final class EntityDiagnosisSignalKind extends ExpandableStringEnum<EntityDiagnosisSignalKind> {
        @Generated public static final EntityDiagnosisSignalKind SIGNAL = fromString("Signal");
        @Generated public static final EntityDiagnosisSignalKind NESTED_HEALTH_MODEL = fromString("NestedHealthModel");
        @Generated public static final EntityDiagnosisSignalKind UNRESOLVED_SIGNAL = fromString("UnresolvedSignal");
        @Deprecated @Generated public EntityDiagnosisSignalKind()
        @Generated public static EntityDiagnosisSignalKind fromString(String name)
        @Generated public static Collection<EntityDiagnosisSignalKind> values()
    }
    @Immutable
    public final class EntityDiagnosticAggregationConfiguration implements JsonSerializable<EntityDiagnosticAggregationConfiguration> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public AggregationType getAggregationType()
        @Generated public Double getDegradedThreshold()
        @Generated public boolean isIgnoreUnknown()
        @Generated public Double getUnhealthyThreshold()
        @Generated public AggregationUnit getUnit()
    }
    public final class EntityDiagnosticAggregationResolution extends ExpandableStringEnum<EntityDiagnosticAggregationResolution> {
        @Generated public static final EntityDiagnosticAggregationResolution IMPLICIT_DEFAULT = fromString("ImplicitDefault");
        @Generated public static final EntityDiagnosticAggregationResolution CONFIGURED = fromString("Configured");
        @Generated public static final EntityDiagnosticAggregationResolution FALLBACK = fromString("Fallback");
        @Deprecated @Generated public EntityDiagnosticAggregationResolution()
        @Generated public static EntityDiagnosticAggregationResolution fromString(String name)
        @Generated public static Collection<EntityDiagnosticAggregationResolution> values()
    }
    @Immutable
    public final class EntityDiagnosticEffectiveAggregation implements JsonSerializable<EntityDiagnosticEffectiveAggregation> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public EntityDiagnosticAggregationConfiguration getConfiguration()
        @Generated public EntityDiagnosticAggregationResolution getResolution()
    }
    @Immutable
    public final class EntityDiagnosticHealthInput implements JsonSerializable<EntityDiagnosticHealthInput> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public HealthState getEffectiveHealthState()
        @Generated public String getName()
    }
    @Immutable
    public final class EntityDiagnosticSignalAggregationGroup implements JsonSerializable<EntityDiagnosticSignalAggregationGroup> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public HealthState getAggregatedHealthState()
        @Generated public EntityDiagnosticEffectiveAggregation getEffectiveAggregation()
        @Generated public List<String> getMembers()
        @Generated public String getName()
        @Generated public List<String> getUnresolvedMembers()
    }
    @Immutable
    public final class EntityDiagnosticSnapshot implements JsonSerializable<EntityDiagnosticSnapshot> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public List<EntityDiagnosticHealthInput> getDependencyInputs()
        @Generated public EntityDiagnosticEffectiveAggregation getEffectiveDependencyAggregation()
        @Generated public String getEntityName()
        @Generated public HealthState getHealthState()
        @Generated public EntityImpact getImpact()
        @Generated public OffsetDateTime getLastHealthTransitionAt()
        @Generated public EntityTransitionReason getLastHealthTransitionReason()
        @Generated public List<EntityDiagnosticSignalAggregationGroup> getSignalAggregationGroups()
        @Generated public List<EntityDiagnosticHealthInput> getSignalInputs()
        @Generated public Map<String, String> getTags()
    }
    @Immutable
    public final class EntityHealthAnalysisQueryResult implements JsonSerializable<EntityHealthAnalysisQueryResult> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public List<EntityHealthAnalysisResult> getValue()
    }
    @Immutable
    public final class EntityHealthAnalysisResult implements JsonSerializable<EntityHealthAnalysisResult> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public OffsetDateTime getEndAt()
        @Generated public Duration getLookback()
        @Generated public EntityHealthObjectiveAnalysis getObjective()
        @Generated public OffsetDateTime getStartAt()
        @Generated public EntityHealthStateDurations getStateDurations()
    }
    @Immutable
    public final class EntityHealthObjectiveAnalysis implements JsonSerializable<EntityHealthObjectiveAnalysis> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public Duration getActualNonHealthyDuration()
        @Generated public Double getActualNonHealthyPercent()
        @Generated public Duration getAllowedNonHealthyDuration()
        @Generated public Double getAllowedNonHealthyPercent()
        @Generated public EntityHealthObjectiveEvaluationStatus getEvaluationStatus()
        @Generated public Duration getExceededNonHealthyDuration()
        @Generated public Double getExceededNonHealthyPercent()
        @Generated public Double getHealthObjective()
        @Generated public Boolean isMet()
        @Generated public OffsetDateTime getTimestamp()
    }
    public final class EntityHealthObjectiveEvaluationStatus extends ExpandableStringEnum<EntityHealthObjectiveEvaluationStatus> {
        @Generated public static final EntityHealthObjectiveEvaluationStatus COMPLETE = fromString("Complete");
        @Generated public static final EntityHealthObjectiveEvaluationStatus INSUFFICIENT_COVERAGE = fromString("InsufficientCoverage");
        @Generated public static final EntityHealthObjectiveEvaluationStatus NOT_CONFIGURED = fromString("NotConfigured");
        @Deprecated @Generated public EntityHealthObjectiveEvaluationStatus()
        @Generated public static EntityHealthObjectiveEvaluationStatus fromString(String name)
        @Generated public static Collection<EntityHealthObjectiveEvaluationStatus> values()
    }
    @Immutable
    public final class EntityHealthStateDurations implements JsonSerializable<EntityHealthStateDurations> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public Duration getDegraded()
        @Generated public Duration getHealthy()
        @Generated public Duration getUnhealthy()
        @Generated public Duration getUnknown()
    }
    @Immutable
    public final class EntityHealthStatePeriod implements JsonSerializable<EntityHealthStatePeriod> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public OffsetDateTime getEndAt()
        @Generated public HealthState getHealthState()
        @Generated public OffsetDateTime getStartAt()
    }
    public final class EntityImpact extends ExpandableStringEnum<EntityImpact> {
        @Generated public static final EntityImpact STANDARD = fromString("Standard");
        @Generated public static final EntityImpact LIMITED = fromString("Limited");
        @Generated public static final EntityImpact SUPPRESSED = fromString("Suppressed");
        @Deprecated @Generated public EntityImpact()
        @Generated public static EntityImpact fromString(String name)
        @Generated public static Collection<EntityImpact> values()
    }
    public final class EntityTransitionReason extends ExpandableStringEnum<EntityTransitionReason> {
        @Generated public static final EntityTransitionReason SIGNAL_TRANSITION = fromString("SignalTransition");
        @Generated public static final EntityTransitionReason SIGNAL_EXPIRATION = fromString("SignalExpiration");
        @Generated public static final EntityTransitionReason SIGNAL_DELETION = fromString("SignalDeletion");
        @Generated public static final EntityTransitionReason CHILD_ENTITY_TRANSITION = fromString("ChildEntityTransition");
        @Generated public static final EntityTransitionReason CHILD_ENTITY_DELETION = fromString("ChildEntityDeletion");
        @Generated public static final EntityTransitionReason DEPENDENCY_CONFIG_CHANGED = fromString("DependencyConfigChanged");
        @Generated public static final EntityTransitionReason SIGNAL_AGGREGATION_CONFIG_CHANGED = fromString("SignalAggregationConfigChanged");
        @Deprecated @Generated public EntityTransitionReason()
        @Generated public static EntityTransitionReason fromString(String name)
        @Generated public static Collection<EntityTransitionReason> values()
    }
    @Fluent
    public final class HealthReportEvaluationRule implements JsonSerializable<HealthReportEvaluationRule> {
        @Generated public HealthReportEvaluationRule(ThresholdRule unhealthyRule)
        @Generated public ThresholdRule getDegradedRule()
        @Generated public HealthReportEvaluationRule setDegradedRule(ThresholdRule degradedRule)
        @Generated public ThresholdRule getUnhealthyRule()
    }
    @Fluent
    public final class HealthReportPayload implements JsonSerializable<HealthReportPayload> {
        @Generated public HealthReportPayload(String signalName, HealthState healthState)
        @Generated public String getAdditionalContext()
        @Generated public HealthReportPayload setAdditionalContext(String additionalContext)
        @Generated public String getDisplayName()
        @Generated public HealthReportPayload setDisplayName(String displayName)
        @Generated public HealthReportEvaluationRule getEvaluationRules()
        @Generated public HealthReportPayload setEvaluationRules(HealthReportEvaluationRule evaluationRules)
        @Generated public Integer getExpiresInMinutes()
        @Generated public HealthReportPayload setExpiresInMinutes(Integer expiresInMinutes)
        @Generated public HealthState getHealthState()
        @Generated public String getSignalName()
        @Generated public Double getValue()
        @Generated public HealthReportPayload setValue(Double value)
    }
    public final class HealthState extends ExpandableStringEnum<HealthState> {
        @Generated public static final HealthState HEALTHY = fromString("Healthy");
        @Generated public static final HealthState DEGRADED = fromString("Degraded");
        @Generated public static final HealthState UNHEALTHY = fromString("Unhealthy");
        @Generated public static final HealthState UNKNOWN = fromString("Unknown");
        @Deprecated @Generated public HealthState()
        @Generated public static HealthState fromString(String name)
        @Generated public static Collection<HealthState> values()
    }
    @Immutable
    public final class HealthStateTransition implements JsonSerializable<HealthStateTransition> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public HealthState getNewState()
        @Generated public OffsetDateTime getOccurredAt()
        @Generated public HealthState getPreviousState()
        @Generated public String getReason()
    }
    @Immutable
    public final class IngestHealthReportResult implements JsonSerializable<IngestHealthReportResult> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public boolean isAccepted()
    }
    @Immutable
    public final class QueryEchoResult implements JsonSerializable<QueryEchoResult> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public boolean isHealthModelExists()
        @Generated public HealthState getHealthModelState()
        @Generated public String getRootEntityName()
    }
    @Immutable
    public final class SignalHistoryDataPoint implements JsonSerializable<SignalHistoryDataPoint> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public String getAdditionalContext()
        @Generated public HealthState getHealthState()
        @Generated public OffsetDateTime getOccurredAt()
        @Generated public Double getValue()
    }
    public final class SignalOperator extends ExpandableStringEnum<SignalOperator> {
        @Generated public static final SignalOperator LESS_THAN = fromString("LessThan");
        @Generated public static final SignalOperator LESS_THAN_OR_EQUAL = fromString("LessThanOrEqual");
        @Generated public static final SignalOperator GREATER_THAN = fromString("GreaterThan");
        @Generated public static final SignalOperator GREATER_THAN_OR_EQUAL = fromString("GreaterThanOrEqual");
        @Generated public static final SignalOperator EQUAL = fromString("Equal");
        @Generated public static final SignalOperator NOT_EQUAL = fromString("NotEqual");
        @Generated public static final SignalOperator DYNAMIC = fromString("Dynamic");
        @Deprecated @Generated public SignalOperator()
        @Generated public static SignalOperator fromString(String name)
        @Generated public static Collection<SignalOperator> values()
    }
    @Fluent
    public final class ThresholdRule implements JsonSerializable<ThresholdRule> {
        @Generated public ThresholdRule(SignalOperator operator)
        @Generated public SignalOperator getOperator()
        @Generated public Double getThreshold()
        @Generated public ThresholdRule setThreshold(Double threshold)
    }
}
```
