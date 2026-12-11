```java
maven {
    parent : com.azure:azure-client-sdk-parent:1.7.0
    properties : com.azure:azure-developer-loadtesting:1.2.0-beta.2
    name : Microsoft Azure SDK for Load Testing
    description : This package contains Microsoft Azure Load Testing client library.
    dependencies {
        // compile scope
        com.azure:azure-core 1.62.0
        com.azure:azure-core-http-netty 1.18.0
    }
}
module com.azure.developer.loadtesting {
    requires transitive com.azure.core;
    exports com.azure.developer.loadtesting;
    exports com.azure.developer.loadtesting.models;
    opens com.azure.developer.loadtesting.models to com.azure.core;
    opens com.azure.developer.loadtesting.implementation.models to com.azure.core;
}
package com.azure.developer.loadtesting {
    @ServiceClient(builder = LoadTestAdministrationClientBuilder, isAsync = true)
    public final class LoadTestAdministrationAsyncClient {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        // Service Methods:
        @Generated public Mono<TestAppComponents> getAppComponents(String testId)
        @Generated public Mono<Response<BinaryData>> getAppComponentsWithResponse(String testId, RequestOptions requestOptions)
        @Generated public PollerFlux<OperationStatus, LoadTest> beginCloneTest(String testId, String newTestId)
        @Generated public PollerFlux<BinaryData, BinaryData> beginCloneTest(String testId, BinaryData cloneTestRequest, RequestOptions requestOptions)
        @Generated public PollerFlux<OperationStatus, LoadTest> beginCloneTest(String testId, String newTestId, String displayName, String description)
        @Generated public PollerFlux<OperationStatus, LoadTest> beginGenerateTestPlanRecommendations(String testId)
        @Generated public PollerFlux<BinaryData, BinaryData> beginGenerateTestPlanRecommendations(String testId, RequestOptions requestOptions)
        public PollerFlux<TestFileInfo, TestFileInfo> beginUploadTestFile(String testId, String fileName, BinaryData body)
        public PollerFlux<BinaryData, BinaryData> beginUploadTestFile(String testId, String fileName, BinaryData body, RequestOptions fileUploadRequestOptions)
        @Generated public Mono<TestAppComponents> createOrUpdateAppComponents(String testId, TestAppComponents body)
        @Generated public Mono<Response<BinaryData>> createOrUpdateAppComponentsWithResponse(String testId, BinaryData body, RequestOptions requestOptions)
        @Generated public Mono<NotificationRule> createOrUpdateNotificationRule(String notificationRuleId, NotificationRule body)
        @Generated public Mono<Response<BinaryData>> createOrUpdateNotificationRuleWithResponse(String notificationRuleId, BinaryData body, RequestOptions requestOptions)
        @Generated public Mono<TestServerMetricsConfiguration> createOrUpdateServerMetricsConfig(String testId, TestServerMetricsConfiguration body)
        @Generated public Mono<Response<BinaryData>> createOrUpdateServerMetricsConfigWithResponse(String testId, BinaryData body, RequestOptions requestOptions)
        @Generated public Mono<LoadTest> createOrUpdateTest(String testId, LoadTest body)
        @Generated public Mono<TestProfile> createOrUpdateTestProfile(String testProfileId, TestProfile body)
        @Generated public Mono<Response<BinaryData>> createOrUpdateTestProfileWithResponse(String testProfileId, BinaryData body, RequestOptions requestOptions)
        @Generated public Mono<Response<BinaryData>> createOrUpdateTestWithResponse(String testId, BinaryData body, RequestOptions requestOptions)
        @Generated public Mono<Trigger> createOrUpdateTrigger(String triggerId, Trigger body)
        @Generated public Mono<Response<BinaryData>> createOrUpdateTriggerWithResponse(String triggerId, BinaryData body, RequestOptions requestOptions)
        @Generated public Mono<Void> deleteNotificationRule(String notificationRuleId)
        @Generated public Mono<Response<Void>> deleteNotificationRuleWithResponse(String notificationRuleId, RequestOptions requestOptions)
        @Generated public Mono<Void> deleteTest(String testId)
        @Generated public Mono<Void> deleteTestFile(String testId, String fileName)
        @Generated public Mono<Response<Void>> deleteTestFileWithResponse(String testId, String fileName, RequestOptions requestOptions)
        @Generated public Mono<Void> deleteTestProfile(String testProfileId)
        @Generated public Mono<Response<Void>> deleteTestProfileWithResponse(String testProfileId, RequestOptions requestOptions)
        @Generated public Mono<Response<Void>> deleteTestWithResponse(String testId, RequestOptions requestOptions)
        @Generated public Mono<Void> deleteTrigger(String triggerId)
        @Generated public Mono<Response<Void>> deleteTriggerWithResponse(String triggerId, RequestOptions requestOptions)
        @Generated public PagedFlux<NotificationRule> listNotificationRules()
        @Generated public PagedFlux<BinaryData> listNotificationRules(RequestOptions requestOptions)
        @Generated public PagedFlux<NotificationRule> listNotificationRules(String testIds, String scopes, OffsetDateTime lastModifiedStartTime, OffsetDateTime lastModifiedEndTime)
        @Generated public PagedFlux<TestFileInfo> listTestFiles(String testId)
        @Generated public PagedFlux<BinaryData> listTestFiles(String testId, RequestOptions requestOptions)
        @Generated public PagedFlux<TestProfile> listTestProfiles()
        @Generated public PagedFlux<BinaryData> listTestProfiles(RequestOptions requestOptions)
        @Generated public PagedFlux<TestProfile> listTestProfiles(OffsetDateTime lastModifiedStartTime, OffsetDateTime lastModifiedEndTime, List<String> testProfileIds, List<String> testIds)
        @Generated public PagedFlux<LoadTest> listTests()
        @Generated public PagedFlux<BinaryData> listTests(RequestOptions requestOptions)
        @Generated public PagedFlux<LoadTest> listTests(String orderBy, String search, OffsetDateTime lastModifiedStartTime, OffsetDateTime lastModifiedEndTime)
        @Generated public PagedFlux<Trigger> listTriggers()
        @Generated public PagedFlux<BinaryData> listTriggers(RequestOptions requestOptions)
        @Generated public PagedFlux<Trigger> listTriggers(String testIds, TriggerState states, OffsetDateTime lastModifiedStartTime, OffsetDateTime lastModifiedEndTime)
        @Generated public Mono<NotificationRule> getNotificationRule(String notificationRuleId)
        @Generated public Mono<Response<BinaryData>> getNotificationRuleWithResponse(String notificationRuleId, RequestOptions requestOptions)
        @Generated public Mono<OperationStatus> getOperationStatus(String operationId)
        @Generated public Mono<Response<BinaryData>> getOperationStatusWithResponse(String operationId, RequestOptions requestOptions)
        @Generated public Mono<TestServerMetricsConfiguration> getServerMetricsConfig(String testId)
        @Generated public Mono<Response<BinaryData>> getServerMetricsConfigWithResponse(String testId, RequestOptions requestOptions)
        @Generated public Mono<LoadTest> getTest(String testId)
        @Generated public Mono<TestFileInfo> getTestFile(String testId, String fileName)
        @Generated public Mono<Response<BinaryData>> getTestFileWithResponse(String testId, String fileName, RequestOptions requestOptions)
        @Generated public Mono<TestProfile> getTestProfile(String testProfileId)
        @Generated public Mono<Response<BinaryData>> getTestProfileWithResponse(String testProfileId, RequestOptions requestOptions)
        @Generated public Mono<Response<BinaryData>> getTestWithResponse(String testId, RequestOptions requestOptions)
        @Generated public Mono<Trigger> getTrigger(String triggerId)
        @Generated public Mono<Response<BinaryData>> getTriggerWithResponse(String triggerId, RequestOptions requestOptions)
    }
    @ServiceClient(builder = LoadTestAdministrationClientBuilder)
    public final class LoadTestAdministrationClient {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        // Service Methods:
        @Generated public TestAppComponents getAppComponents(String testId)
        @Generated public Response<BinaryData> getAppComponentsWithResponse(String testId, RequestOptions requestOptions)
        @Generated public SyncPoller<OperationStatus, LoadTest> beginCloneTest(String testId, String newTestId)
        @Generated public SyncPoller<BinaryData, BinaryData> beginCloneTest(String testId, BinaryData cloneTestRequest, RequestOptions requestOptions)
        @Generated public SyncPoller<OperationStatus, LoadTest> beginCloneTest(String testId, String newTestId, String displayName, String description)
        @Generated public SyncPoller<OperationStatus, LoadTest> beginGenerateTestPlanRecommendations(String testId)
        @Generated public SyncPoller<BinaryData, BinaryData> beginGenerateTestPlanRecommendations(String testId, RequestOptions requestOptions)
        public SyncPoller<TestFileInfo, TestFileInfo> beginUploadTestFile(String testId, String fileName, BinaryData body)
        public SyncPoller<BinaryData, BinaryData> beginUploadTestFile(String testId, String fileName, BinaryData body, RequestOptions fileUploadRequestOptions)
        @Generated public TestAppComponents createOrUpdateAppComponents(String testId, TestAppComponents body)
        @Generated public Response<BinaryData> createOrUpdateAppComponentsWithResponse(String testId, BinaryData body, RequestOptions requestOptions)
        @Generated public NotificationRule createOrUpdateNotificationRule(String notificationRuleId, NotificationRule body)
        @Generated public Response<BinaryData> createOrUpdateNotificationRuleWithResponse(String notificationRuleId, BinaryData body, RequestOptions requestOptions)
        @Generated public TestServerMetricsConfiguration createOrUpdateServerMetricsConfig(String testId, TestServerMetricsConfiguration body)
        @Generated public Response<BinaryData> createOrUpdateServerMetricsConfigWithResponse(String testId, BinaryData body, RequestOptions requestOptions)
        @Generated public LoadTest createOrUpdateTest(String testId, LoadTest body)
        @Generated public TestProfile createOrUpdateTestProfile(String testProfileId, TestProfile body)
        @Generated public Response<BinaryData> createOrUpdateTestProfileWithResponse(String testProfileId, BinaryData body, RequestOptions requestOptions)
        @Generated public Response<BinaryData> createOrUpdateTestWithResponse(String testId, BinaryData body, RequestOptions requestOptions)
        @Generated public Trigger createOrUpdateTrigger(String triggerId, Trigger body)
        @Generated public Response<BinaryData> createOrUpdateTriggerWithResponse(String triggerId, BinaryData body, RequestOptions requestOptions)
        @Generated public void deleteNotificationRule(String notificationRuleId)
        @Generated public Response<Void> deleteNotificationRuleWithResponse(String notificationRuleId, RequestOptions requestOptions)
        @Generated public void deleteTest(String testId)
        @Generated public void deleteTestFile(String testId, String fileName)
        @Generated public Response<Void> deleteTestFileWithResponse(String testId, String fileName, RequestOptions requestOptions)
        @Generated public void deleteTestProfile(String testProfileId)
        @Generated public Response<Void> deleteTestProfileWithResponse(String testProfileId, RequestOptions requestOptions)
        @Generated public Response<Void> deleteTestWithResponse(String testId, RequestOptions requestOptions)
        @Generated public void deleteTrigger(String triggerId)
        @Generated public Response<Void> deleteTriggerWithResponse(String triggerId, RequestOptions requestOptions)
        @Generated public PagedIterable<NotificationRule> listNotificationRules()
        @Generated public PagedIterable<BinaryData> listNotificationRules(RequestOptions requestOptions)
        @Generated public PagedIterable<NotificationRule> listNotificationRules(String testIds, String scopes, OffsetDateTime lastModifiedStartTime, OffsetDateTime lastModifiedEndTime)
        @Generated public PagedIterable<TestFileInfo> listTestFiles(String testId)
        @Generated public PagedIterable<BinaryData> listTestFiles(String testId, RequestOptions requestOptions)
        @Generated public PagedIterable<TestProfile> listTestProfiles()
        @Generated public PagedIterable<BinaryData> listTestProfiles(RequestOptions requestOptions)
        @Generated public PagedIterable<TestProfile> listTestProfiles(OffsetDateTime lastModifiedStartTime, OffsetDateTime lastModifiedEndTime, List<String> testProfileIds, List<String> testIds)
        @Generated public PagedIterable<LoadTest> listTests()
        @Generated public PagedIterable<BinaryData> listTests(RequestOptions requestOptions)
        @Generated public PagedIterable<LoadTest> listTests(String orderBy, String search, OffsetDateTime lastModifiedStartTime, OffsetDateTime lastModifiedEndTime)
        @Generated public PagedIterable<Trigger> listTriggers()
        @Generated public PagedIterable<BinaryData> listTriggers(RequestOptions requestOptions)
        @Generated public PagedIterable<Trigger> listTriggers(String testIds, TriggerState states, OffsetDateTime lastModifiedStartTime, OffsetDateTime lastModifiedEndTime)
        @Generated public NotificationRule getNotificationRule(String notificationRuleId)
        @Generated public Response<BinaryData> getNotificationRuleWithResponse(String notificationRuleId, RequestOptions requestOptions)
        @Generated public OperationStatus getOperationStatus(String operationId)
        @Generated public Response<BinaryData> getOperationStatusWithResponse(String operationId, RequestOptions requestOptions)
        @Generated public TestServerMetricsConfiguration getServerMetricsConfig(String testId)
        @Generated public Response<BinaryData> getServerMetricsConfigWithResponse(String testId, RequestOptions requestOptions)
        @Generated public LoadTest getTest(String testId)
        @Generated public TestFileInfo getTestFile(String testId, String fileName)
        @Generated public Response<BinaryData> getTestFileWithResponse(String testId, String fileName, RequestOptions requestOptions)
        @Generated public TestProfile getTestProfile(String testProfileId)
        @Generated public Response<BinaryData> getTestProfileWithResponse(String testProfileId, RequestOptions requestOptions)
        @Generated public Response<BinaryData> getTestWithResponse(String testId, RequestOptions requestOptions)
        @Generated public Trigger getTrigger(String triggerId)
        @Generated public Response<BinaryData> getTriggerWithResponse(String triggerId, RequestOptions requestOptions)
        // Non-Service Methods:
        public String apiReviewSmokeTest()
    }
    @ServiceClientBuilder(serviceClients = { LoadTestAdministrationClient, LoadTestAdministrationAsyncClient })
    public final class LoadTestAdministrationClientBuilder implements HttpTrait<LoadTestAdministrationClientBuilder> , ConfigurationTrait<LoadTestAdministrationClientBuilder> , TokenCredentialTrait<LoadTestAdministrationClientBuilder> , EndpointTrait<LoadTestAdministrationClientBuilder> {
        @Generated public LoadTestAdministrationClientBuilder()
        @Generated @Override public LoadTestAdministrationClientBuilder addPolicy(HttpPipelinePolicy customPolicy)
        @Generated @Override public LoadTestAdministrationClientBuilder clientOptions(ClientOptions clientOptions)
        @Generated @Override public LoadTestAdministrationClientBuilder configuration(Configuration configuration)
        @Generated @Override public LoadTestAdministrationClientBuilder credential(TokenCredential tokenCredential)
        @Generated @Override public LoadTestAdministrationClientBuilder endpoint(String endpoint)
        @Generated @Override public LoadTestAdministrationClientBuilder httpClient(HttpClient httpClient)
        @Generated @Override public LoadTestAdministrationClientBuilder httpLogOptions(HttpLogOptions httpLogOptions)
        @Generated @Override public LoadTestAdministrationClientBuilder pipeline(HttpPipeline pipeline)
        @Generated @Override public LoadTestAdministrationClientBuilder retryOptions(RetryOptions retryOptions)
        @Generated public LoadTestAdministrationClientBuilder retryPolicy(RetryPolicy retryPolicy)
        @Generated public LoadTestAdministrationClientBuilder serviceVersion(LoadTestingServiceVersion serviceVersion)
        @Generated public LoadTestAdministrationAsyncClient buildAsyncClient()
        @Generated public LoadTestAdministrationClient buildClient()
    }
    @ServiceClient(builder = LoadTestRunClientBuilder, isAsync = true)
    public final class LoadTestRunAsyncClient {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        // Service Methods:
        @Generated public Mono<TestRunAppComponents> getAppComponents(String testRunId)
        @Generated public Mono<Response<BinaryData>> getAppComponentsWithResponse(String testRunId, RequestOptions requestOptions)
        @Generated public PollerFlux<TestRunInsights, Void> beginGenerateTestRunInsights(String testRunId)
        @Generated public PollerFlux<BinaryData, BinaryData> beginGenerateTestRunInsights(String testRunId, RequestOptions requestOptions)
        public PollerFlux<TestProfileRun, TestProfileRun> beginTestProfileRun(String testProfileRunId, TestProfileRun body)
        public PollerFlux<BinaryData, BinaryData> beginTestProfileRun(String testProfileRunId, BinaryData body, RequestOptions testProfileRunRequestOptions)
        public PollerFlux<LoadTestRun, LoadTestRun> beginTestRun(String testRunId, LoadTestRun body)
        public PollerFlux<BinaryData, BinaryData> beginTestRun(String testRunId, BinaryData body, RequestOptions testRunRequestOptions)
        @Generated public Mono<TestRunAppComponents> createOrUpdateAppComponents(String testRunId, TestRunAppComponents body)
        @Generated public Mono<Response<BinaryData>> createOrUpdateAppComponentsWithResponse(String testRunId, BinaryData body, RequestOptions requestOptions)
        @Generated public Mono<TestRunServerMetricsConfiguration> createOrUpdateServerMetricsConfig(String testRunId, TestRunServerMetricsConfiguration body)
        @Generated public Mono<Response<BinaryData>> createOrUpdateServerMetricsConfigWithResponse(String testRunId, BinaryData body, RequestOptions requestOptions)
        @Generated public Mono<Void> deleteTestProfileRun(String testProfileRunId)
        @Generated public Mono<Response<Void>> deleteTestProfileRunWithResponse(String testProfileRunId, RequestOptions requestOptions)
        @Generated public Mono<Void> deleteTestRun(String testRunId)
        @Generated public Mono<Response<Void>> deleteTestRunWithResponse(String testRunId, RequestOptions requestOptions)
        @Generated public Mono<TestRunInsights> getLatestTestRunInsights(String testRunId)
        @Generated public Mono<Response<BinaryData>> getLatestTestRunInsightsWithResponse(String testRunId, RequestOptions requestOptions)
        @Generated public PagedFlux<String> listMetricDimensionValues(String testRunId, String name, String metricname, String metricNamespace, String timespan)
        @Generated public PagedFlux<BinaryData> listMetricDimensionValues(String testRunId, String name, String metricname, String metricNamespace, String timespan, RequestOptions requestOptions)
        @Generated public PagedFlux<String> listMetricDimensionValues(String testRunId, String name, String metricname, String metricNamespace, String timespan, TimeGrain interval)
        @Generated public PagedFlux<TimeSeriesElement> listMetrics(String testRunId, String metricname, String metricNamespace, String timespan)
        @Generated public PagedFlux<BinaryData> listMetrics(String testRunId, String metricname, String metricNamespace, String timespan, RequestOptions requestOptions)
        @Generated public PagedFlux<TimeSeriesElement> listMetrics(String testRunId, String metricname, String metricNamespace, String timespan, String aggregation, TimeGrain interval, MetricsFilters body)
        @Generated public PagedFlux<TestProfileRun> listTestProfileRuns()
        @Generated public PagedFlux<BinaryData> listTestProfileRuns(RequestOptions requestOptions)
        @Generated public PagedFlux<TestProfileRun> listTestProfileRuns(OffsetDateTime minStartDateTime, OffsetDateTime maxStartDateTime, OffsetDateTime minEndDateTime, OffsetDateTime maxEndDateTime, OffsetDateTime createdDateStartTime, OffsetDateTime createdDateEndTime, List<String> testProfileRunIds, List<String> testProfileIds, List<String> statuses)
        @Generated public PagedFlux<LoadTestRun> listTestRuns()
        @Generated public PagedFlux<BinaryData> listTestRuns(RequestOptions requestOptions)
        @Generated public PagedFlux<LoadTestRun> listTestRuns(String orderBy, String search, String testId, OffsetDateTime executionFrom, OffsetDateTime executionTo, String status, List<String> createdByTypes, List<String> testIds)
        @Generated public Mono<MetricDefinitions> getMetricDefinitions(String testRunId, String metricNamespace)
        @Generated public Mono<Response<BinaryData>> getMetricDefinitionsWithResponse(String testRunId, String metricNamespace, RequestOptions requestOptions)
        @Generated public Mono<MetricNamespaces> getMetricNamespaces(String testRunId)
        @Generated public Mono<Response<BinaryData>> getMetricNamespacesWithResponse(String testRunId, RequestOptions requestOptions)
        @Generated public Mono<TestRunServerMetricsConfiguration> getServerMetricsConfig(String testRunId)
        @Generated public Mono<Response<BinaryData>> getServerMetricsConfigWithResponse(String testRunId, RequestOptions requestOptions)
        @Generated public Mono<TestProfileRun> stopTestProfileRun(String testProfileRunId)
        @Generated public Mono<Response<BinaryData>> stopTestProfileRunWithResponse(String testProfileRunId, RequestOptions requestOptions)
        @Generated public Mono<LoadTestRun> stopTestRun(String testRunId)
        @Generated public Mono<Response<BinaryData>> stopTestRunWithResponse(String testRunId, RequestOptions requestOptions)
        @Generated public Mono<TestProfileRun> getTestProfileRun(String testProfileRunId)
        @Generated public Mono<Response<BinaryData>> getTestProfileRunWithResponse(String testProfileRunId, RequestOptions requestOptions)
        @Generated public Mono<LoadTestRun> getTestRun(String testRunId)
        @Generated public Mono<TestRunFileInfo> getTestRunFile(String testRunId, String fileName)
        @Generated public Mono<Response<BinaryData>> getTestRunFileWithResponse(String testRunId, String fileName, RequestOptions requestOptions)
        @Generated public Mono<Response<BinaryData>> getTestRunWithResponse(String testRunId, RequestOptions requestOptions)
        @Generated public Mono<TestRunInsights> updateLatestTestRunInsights(String testRunId, TestRunInsights body)
        @Generated public Mono<Response<BinaryData>> updateLatestTestRunInsightsWithResponse(String testRunId, BinaryData body, RequestOptions requestOptions)
    }
    @ServiceClient(builder = LoadTestRunClientBuilder)
    public final class LoadTestRunClient {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        // Service Methods:
        @Generated public TestRunAppComponents getAppComponents(String testRunId)
        @Generated public Response<BinaryData> getAppComponentsWithResponse(String testRunId, RequestOptions requestOptions)
        @Generated public SyncPoller<TestRunInsights, Void> beginGenerateTestRunInsights(String testRunId)
        @Generated public SyncPoller<BinaryData, BinaryData> beginGenerateTestRunInsights(String testRunId, RequestOptions requestOptions)
        public SyncPoller<TestProfileRun, TestProfileRun> beginTestProfileRun(String testProfileRunId, TestProfileRun testProfileRun)
        public SyncPoller<BinaryData, BinaryData> beginTestProfileRun(String testProfileRunId, BinaryData body, RequestOptions testProfileRunRequestOptions)
        public SyncPoller<BinaryData, BinaryData> beginTestRun(String testRunId, BinaryData body, RequestOptions testRunRequestOptions)
        @Generated public TestRunAppComponents createOrUpdateAppComponents(String testRunId, TestRunAppComponents body)
        @Generated public Response<BinaryData> createOrUpdateAppComponentsWithResponse(String testRunId, BinaryData body, RequestOptions requestOptions)
        @Generated public TestRunServerMetricsConfiguration createOrUpdateServerMetricsConfig(String testRunId, TestRunServerMetricsConfiguration body)
        @Generated public Response<BinaryData> createOrUpdateServerMetricsConfigWithResponse(String testRunId, BinaryData body, RequestOptions requestOptions)
        @Generated public void deleteTestProfileRun(String testProfileRunId)
        @Generated public Response<Void> deleteTestProfileRunWithResponse(String testProfileRunId, RequestOptions requestOptions)
        @Generated public void deleteTestRun(String testRunId)
        @Generated public Response<Void> deleteTestRunWithResponse(String testRunId, RequestOptions requestOptions)
        @Generated public TestRunInsights getLatestTestRunInsights(String testRunId)
        @Generated public Response<BinaryData> getLatestTestRunInsightsWithResponse(String testRunId, RequestOptions requestOptions)
        @Generated public PagedIterable<String> listMetricDimensionValues(String testRunId, String name, String metricname, String metricNamespace, String timespan)
        @Generated public PagedIterable<BinaryData> listMetricDimensionValues(String testRunId, String name, String metricname, String metricNamespace, String timespan, RequestOptions requestOptions)
        @Generated public PagedIterable<String> listMetricDimensionValues(String testRunId, String name, String metricname, String metricNamespace, String timespan, TimeGrain interval)
        @Generated public PagedIterable<TimeSeriesElement> listMetrics(String testRunId, String metricname, String metricNamespace, String timespan)
        @Generated public PagedIterable<BinaryData> listMetrics(String testRunId, String metricname, String metricNamespace, String timespan, RequestOptions requestOptions)
        @Generated public PagedIterable<TimeSeriesElement> listMetrics(String testRunId, String metricname, String metricNamespace, String timespan, String aggregation, TimeGrain interval, MetricsFilters body)
        @Generated public PagedIterable<TestProfileRun> listTestProfileRuns()
        @Generated public PagedIterable<BinaryData> listTestProfileRuns(RequestOptions requestOptions)
        @Generated public PagedIterable<TestProfileRun> listTestProfileRuns(OffsetDateTime minStartDateTime, OffsetDateTime maxStartDateTime, OffsetDateTime minEndDateTime, OffsetDateTime maxEndDateTime, OffsetDateTime createdDateStartTime, OffsetDateTime createdDateEndTime, List<String> testProfileRunIds, List<String> testProfileIds, List<String> statuses)
        @Generated public PagedIterable<LoadTestRun> listTestRuns()
        @Generated public PagedIterable<BinaryData> listTestRuns(RequestOptions requestOptions)
        @Generated public PagedIterable<LoadTestRun> listTestRuns(String orderBy, String search, String testId, OffsetDateTime executionFrom, OffsetDateTime executionTo, String status, List<String> createdByTypes, List<String> testIds)
        @Generated public MetricDefinitions getMetricDefinitions(String testRunId, String metricNamespace)
        @Generated public Response<BinaryData> getMetricDefinitionsWithResponse(String testRunId, String metricNamespace, RequestOptions requestOptions)
        @Generated public MetricNamespaces getMetricNamespaces(String testRunId)
        @Generated public Response<BinaryData> getMetricNamespacesWithResponse(String testRunId, RequestOptions requestOptions)
        @Generated public TestRunServerMetricsConfiguration getServerMetricsConfig(String testRunId)
        @Generated public Response<BinaryData> getServerMetricsConfigWithResponse(String testRunId, RequestOptions requestOptions)
        @Generated public TestProfileRun stopTestProfileRun(String testProfileRunId)
        @Generated public Response<BinaryData> stopTestProfileRunWithResponse(String testProfileRunId, RequestOptions requestOptions)
        @Generated public LoadTestRun stopTestRun(String testRunId)
        @Generated public Response<BinaryData> stopTestRunWithResponse(String testRunId, RequestOptions requestOptions)
        @Generated public TestProfileRun getTestProfileRun(String testProfileRunId)
        @Generated public Response<BinaryData> getTestProfileRunWithResponse(String testProfileRunId, RequestOptions requestOptions)
        @Generated public LoadTestRun getTestRun(String testRunId)
        @Generated public TestRunFileInfo getTestRunFile(String testRunId, String fileName)
        @Generated public Response<BinaryData> getTestRunFileWithResponse(String testRunId, String fileName, RequestOptions requestOptions)
        @Generated public Response<BinaryData> getTestRunWithResponse(String testRunId, RequestOptions requestOptions)
        @Generated public TestRunInsights updateLatestTestRunInsights(String testRunId, TestRunInsights body)
        @Generated public Response<BinaryData> updateLatestTestRunInsightsWithResponse(String testRunId, BinaryData body, RequestOptions requestOptions)
        // Non-Service Methods:
        public SyncPoller<LoadTestRun, LoadTestRun> beginTestRun(String testRunId, LoadTestRun testRun, String oldTestRunId)
    }
    @ServiceClientBuilder(serviceClients = { LoadTestRunClient, LoadTestRunAsyncClient })
    public final class LoadTestRunClientBuilder implements HttpTrait<LoadTestRunClientBuilder> , ConfigurationTrait<LoadTestRunClientBuilder> , TokenCredentialTrait<LoadTestRunClientBuilder> , EndpointTrait<LoadTestRunClientBuilder> {
        @Generated public LoadTestRunClientBuilder()
        @Generated @Override public LoadTestRunClientBuilder addPolicy(HttpPipelinePolicy customPolicy)
        @Generated @Override public LoadTestRunClientBuilder clientOptions(ClientOptions clientOptions)
        @Generated @Override public LoadTestRunClientBuilder configuration(Configuration configuration)
        @Generated @Override public LoadTestRunClientBuilder credential(TokenCredential tokenCredential)
        @Generated @Override public LoadTestRunClientBuilder endpoint(String endpoint)
        @Generated @Override public LoadTestRunClientBuilder httpClient(HttpClient httpClient)
        @Generated @Override public LoadTestRunClientBuilder httpLogOptions(HttpLogOptions httpLogOptions)
        @Generated @Override public LoadTestRunClientBuilder pipeline(HttpPipeline pipeline)
        @Generated @Override public LoadTestRunClientBuilder retryOptions(RetryOptions retryOptions)
        @Generated public LoadTestRunClientBuilder retryPolicy(RetryPolicy retryPolicy)
        @Generated public LoadTestRunClientBuilder serviceVersion(LoadTestingServiceVersion serviceVersion)
        @Generated public LoadTestRunAsyncClient buildAsyncClient()
        @Generated public LoadTestRunClient buildClient()
    }
    public enum LoadTestingServiceVersion implements ServiceVersion {
        V2022_11_01("2022-11-01"),
        V2023_04_01_PREVIEW("2023-04-01-preview"),
        V2024_03_01_PREVIEW("2024-03-01-preview"),
        V2024_05_01_PREVIEW("2024-05-01-preview"),
        V2024_07_01_PREVIEW("2024-07-01-preview"),
        V2024_12_01_PREVIEW("2024-12-01-preview"),
        V2025_03_01_PREVIEW("2025-03-01-preview"),
        V2025_11_01_PREVIEW("2025-11-01-preview");
        public static LoadTestingServiceVersion getLatest() // returns V2025_11_01_PREVIEW
        @Override public String getVersion()
    }
}
package com.azure.developer.loadtesting.models {
    public final class AggregationType extends ExpandableStringEnum<AggregationType> {
        @Generated public static final AggregationType AVERAGE = fromString("Average");
        @Generated public static final AggregationType COUNT = fromString("Count");
        @Generated public static final AggregationType NONE = fromString("None");
        @Generated public static final AggregationType TOTAL = fromString("Total");
        @Generated public static final AggregationType PERCENTILE75 = fromString("Percentile75");
        @Generated public static final AggregationType PERCENTILE90 = fromString("Percentile90");
        @Generated public static final AggregationType PERCENTILE95 = fromString("Percentile95");
        @Generated public static final AggregationType PERCENTILE96 = fromString("Percentile96");
        @Generated public static final AggregationType PERCENTILE97 = fromString("Percentile97");
        @Generated public static final AggregationType PERCENTILE98 = fromString("Percentile98");
        @Generated public static final AggregationType PERCENTILE99 = fromString("Percentile99");
        @Generated public static final AggregationType PERCENTILE999 = fromString("Percentile999");
        @Generated public static final AggregationType PERCENTILE9999 = fromString("Percentile9999");
        @Deprecated @Generated public AggregationType()
        @Generated public static AggregationType fromString(String name)
        @Generated public static Collection<AggregationType> values()
    }
    @Immutable
    public final class ArtifactsContainerInfo implements JsonSerializable<ArtifactsContainerInfo> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public OffsetDateTime getExpiresOn()
        @Generated public String getUrl()
    }
    @Fluent
    public final class AutoStopCriteria implements JsonSerializable<AutoStopCriteria> {
        @Generated public AutoStopCriteria()
        @Generated public Boolean isAutoStopDisabled()
        @Generated public AutoStopCriteria setAutoStopDisabled(Boolean autoStopDisabled)
        @Generated public Double getErrorRate()
        @Generated public AutoStopCriteria setErrorRate(Double errorRate)
        @Generated public Duration getErrorRateTimeWindow()
        @Generated public AutoStopCriteria setErrorRateTimeWindow(Duration errorRateTimeWindow)
        @Generated public Integer getMaximumVirtualUsersPerEngine()
        @Generated public AutoStopCriteria setMaximumVirtualUsersPerEngine(Integer maximumVirtualUsersPerEngine)
    }
    public final class CertificateType extends ExpandableStringEnum<CertificateType> {
        @Generated public static final CertificateType KEY_VAULT_CERTIFICATE_URI = fromString("AKV_CERT_URI");
        @Deprecated @Generated public CertificateType()
        @Generated public static CertificateType fromString(String name)
        @Generated public static Collection<CertificateType> values()
    }
    public final class CreatedByType extends ExpandableStringEnum<CreatedByType> {
        @Generated public static final CreatedByType USER = fromString("User");
        @Generated public static final CreatedByType SCHEDULED_TRIGGER = fromString("ScheduledTrigger");
        @Generated public static final CreatedByType AZURE_PIPELINES = fromString("AzurePipelines");
        @Generated public static final CreatedByType GITHUB_WORKFLOWS = fromString("GitHubWorkflows");
        @Deprecated @Generated public CreatedByType()
        @Generated public static CreatedByType fromString(String name)
        @Generated public static Collection<CreatedByType> values()
    }
    @Fluent
    public final class DailyRecurrence extends Recurrence {
        @Generated public DailyRecurrence()
        @Generated @Override public Frequency getFrequency()
        @Generated public static DailyRecurrence fromJson(JsonReader jsonReader) throws IOException
        @Generated public int getInterval()
        @Generated public DailyRecurrence setInterval(int interval)
        @Generated @Override public DailyRecurrence setRecurrenceEnd(RecurrenceEnd recurrenceEnd)
        @Generated @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
    }
    @Fluent
    public final class DimensionFilter implements JsonSerializable<DimensionFilter> {
        @Generated public DimensionFilter()
        @Generated public String getName()
        @Generated public DimensionFilter setName(String name)
        @Generated public List<String> getValues()
        @Generated public DimensionFilter setValues(List<String> values)
    }
    @Immutable
    public final class DimensionValue implements JsonSerializable<DimensionValue> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public String getName()
        @Generated public String getValue()
    }
    @Immutable
    public final class ErrorDetails implements JsonSerializable<ErrorDetails> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public String getCode()
        @Generated public String getMessage()
        @Generated public Map<String, List<String>> getProperties()
    }
    public final class FileValidationStatus extends ExpandableStringEnum<FileValidationStatus> {
        @Generated public static final FileValidationStatus NOT_VALIDATED = fromString("NOT_VALIDATED");
        @Generated public static final FileValidationStatus VALIDATION_SUCCESS = fromString("VALIDATION_SUCCESS");
        @Generated public static final FileValidationStatus VALIDATION_FAILURE = fromString("VALIDATION_FAILURE");
        @Generated public static final FileValidationStatus VALIDATION_INITIATED = fromString("VALIDATION_INITIATED");
        @Generated public static final FileValidationStatus VALIDATION_NOT_REQUIRED = fromString("VALIDATION_NOT_REQUIRED");
        @Deprecated @Generated public FileValidationStatus()
        @Generated public static FileValidationStatus fromString(String name)
        @Generated public static Collection<FileValidationStatus> values()
    }
    public final class Frequency extends ExpandableStringEnum<Frequency> {
        @Generated public static final Frequency CRON = fromString("Cron");
        @Generated public static final Frequency HOURLY = fromString("Hourly");
        @Generated public static final Frequency DAILY = fromString("Daily");
        @Generated public static final Frequency WEEKLY = fromString("Weekly");
        @Generated public static final Frequency MONTHLY_BY_DAYS = fromString("MonthlyByDays");
        @Generated public static final Frequency MONTHLY_BY_DATES = fromString("MonthlyByDates");
        @Deprecated @Generated public Frequency()
        @Generated public static Frequency fromString(String name)
        @Generated public static Collection<Frequency> values()
    }
    @Fluent
    public final class FunctionFlexConsumptionResourceConfiguration implements JsonSerializable<FunctionFlexConsumptionResourceConfiguration> {
        @Generated public FunctionFlexConsumptionResourceConfiguration()
        @Generated public Long getHttpConcurrency()
        @Generated public FunctionFlexConsumptionResourceConfiguration setHttpConcurrency(Long httpConcurrency)
        @Generated public long getInstanceMemoryMB()
        @Generated public FunctionFlexConsumptionResourceConfiguration setInstanceMemoryMB(long instanceMemoryMB)
    }
    @Fluent
    public final class FunctionFlexConsumptionTargetResourceConfigurations extends TargetResourceConfigurations {
        @Generated public FunctionFlexConsumptionTargetResourceConfigurations()
        @Generated public Map<String, FunctionFlexConsumptionResourceConfiguration> getConfigurations()
        @Generated public FunctionFlexConsumptionTargetResourceConfigurations setConfigurations(Map<String, FunctionFlexConsumptionResourceConfiguration> configurations)
        @Generated public static FunctionFlexConsumptionTargetResourceConfigurations fromJson(JsonReader jsonReader) throws IOException
        @Generated @Override public ResourceKind getKind()
        @Generated @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
    }
    @Fluent
    public final class HourlyRecurrence extends Recurrence {
        @Generated public HourlyRecurrence()
        @Generated @Override public Frequency getFrequency()
        @Generated public static HourlyRecurrence fromJson(JsonReader jsonReader) throws IOException
        @Generated public int getInterval()
        @Generated public HourlyRecurrence setInterval(int interval)
        @Generated @Override public HourlyRecurrence setRecurrenceEnd(RecurrenceEnd recurrenceEnd)
        @Generated @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
    }
    @Fluent
    public final class LoadTest implements JsonSerializable<LoadTest> {
        @Generated public LoadTest()
        @Generated public AutoStopCriteria getAutoStopCriteria()
        @Generated public LoadTest setAutoStopCriteria(AutoStopCriteria autoStopCriteria)
        @Generated public String getBaselineTestRunId()
        @Generated public LoadTest setBaselineTestRunId(String baselineTestRunId)
        @Generated public TestCertificate getCertificate()
        @Generated public LoadTest setCertificate(TestCertificate certificate)
        @Generated public String getCreatedBy()
        @Generated public OffsetDateTime getCreatedDateTime()
        @Generated public String getDescription()
        @Generated public LoadTest setDescription(String description)
        @Generated public String getDisplayName()
        @Generated public LoadTest setDisplayName(String displayName)
        @Generated public List<String> getEngineBuiltInIdentityIds()
        @Generated public LoadTest setEngineBuiltInIdentityIds(List<String> engineBuiltInIdentityIds)
        @Generated public LoadTestingManagedIdentityType getEngineBuiltInIdentityType()
        @Generated public LoadTest setEngineBuiltInIdentityType(LoadTestingManagedIdentityType engineBuiltInIdentityType)
        @Generated public Map<String, String> getEnvironmentVariables()
        @Generated public LoadTest setEnvironmentVariables(Map<String, String> environmentVariables)
        @Generated public Double getEstimatedVirtualUserHours()
        @Generated public TestInputArtifacts getInputArtifacts()
        @Generated public String getKeyvaultReferenceIdentityId()
        @Generated public LoadTest setKeyvaultReferenceIdentityId(String keyvaultReferenceIdentityId)
        @Generated public String getKeyvaultReferenceIdentityType()
        @Generated public LoadTest setKeyvaultReferenceIdentityType(String keyvaultReferenceIdentityType)
        @Generated public LoadTestKind getKind()
        @Generated public LoadTest setKind(LoadTestKind kind)
        @Generated public String getLastModifiedBy()
        @Generated public OffsetDateTime getLastModifiedDateTime()
        @Generated public LoadTestConfiguration getLoadTestConfiguration()
        @Generated public LoadTest setLoadTestConfiguration(LoadTestConfiguration loadTestConfiguration)
        @Generated public String getMetricsReferenceIdentityId()
        @Generated public LoadTest setMetricsReferenceIdentityId(String metricsReferenceIdentityId)
        @Generated public LoadTestingManagedIdentityType getMetricsReferenceIdentityType()
        @Generated public LoadTest setMetricsReferenceIdentityType(LoadTestingManagedIdentityType metricsReferenceIdentityType)
        @Generated public PassFailCriteria getPassFailCriteria()
        @Generated public LoadTest setPassFailCriteria(PassFailCriteria passFailCriteria)
        @Generated public TestPreferences getPreferences()
        @Generated public LoadTest setPreferences(TestPreferences preferences)
        @Generated public Boolean isPublicIpDisabled()
        @Generated public LoadTest setPublicIpDisabled(Boolean publicIpDisabled)
        @Generated public Map<String, TestSecret> getSecrets()
        @Generated public LoadTest setSecrets(Map<String, TestSecret> secrets)
        @Generated public String getSubnetId()
        @Generated public LoadTest setSubnetId(String subnetId)
        @Generated public String getTestId()
    }
    @Fluent
    public final class LoadTestConfiguration implements JsonSerializable<LoadTestConfiguration> {
        @Generated public LoadTestConfiguration()
        @Generated public Integer getEngineInstances()
        @Generated public LoadTestConfiguration setEngineInstances(Integer engineInstances)
        @Generated public OptionalLoadTestConfiguration getOptionalLoadTestConfiguration()
        @Generated public LoadTestConfiguration setOptionalLoadTestConfiguration(OptionalLoadTestConfiguration optionalLoadTestConfiguration)
        @Generated public Boolean isQuickStartTest()
        @Generated public LoadTestConfiguration setQuickStartTest(Boolean quickStartTest)
        @Generated public List<RegionalConfiguration> getRegionalLoadTestConfiguration()
        @Generated public LoadTestConfiguration setRegionalLoadTestConfiguration(List<RegionalConfiguration> regionalLoadTestConfiguration)
        @Generated public Boolean isSplitAllCsvs()
        @Generated public LoadTestConfiguration setSplitAllCsvs(Boolean splitAllCsvs)
    }
    public final class LoadTestKind extends ExpandableStringEnum<LoadTestKind> {
        @Generated public static final LoadTestKind URL = fromString("URL");
        @Generated public static final LoadTestKind JMX = fromString("JMX");
        @Generated public static final LoadTestKind LOCUST = fromString("Locust");
        @Deprecated @Generated public LoadTestKind()
        @Generated public static LoadTestKind fromString(String name)
        @Generated public static Collection<LoadTestKind> values()
    }
    @Fluent
    public final class LoadTestRun implements JsonSerializable<LoadTestRun> {
        @Generated public LoadTestRun()
        @Generated public AutoStopCriteria getAutoStopCriteria()
        @Generated public LoadTestRun setAutoStopCriteria(AutoStopCriteria autoStopCriteria)
        @Generated public TestCertificate getCertificate()
        @Generated public LoadTestRun setCertificate(TestCertificate certificate)
        @Generated public String getCreatedBy()
        @Generated public CreatedByType getCreatedByType()
        @Generated public LoadTestRun setCreatedByType(CreatedByType createdByType)
        @Generated public String getCreatedByUri()
        @Generated public OffsetDateTime getCreatedDateTime()
        @Generated public Boolean isDebugLogsEnabled()
        @Generated public LoadTestRun setDebugLogsEnabled(Boolean debugLogsEnabled)
        @Generated public String getDescription()
        @Generated public LoadTestRun setDescription(String description)
        @Generated public String getDisplayName()
        @Generated public LoadTestRun setDisplayName(String displayName)
        @Generated public Long getDuration()
        @Generated public OffsetDateTime getEndDateTime()
        @Generated public Map<String, String> getEnvironmentVariables()
        @Generated public LoadTestRun setEnvironmentVariables(Map<String, String> environmentVariables)
        @Generated public List<ErrorDetails> getErrorDetails()
        @Generated public Double getEstimatedVirtualUserHours()
        @Generated public OffsetDateTime getExecutedDateTime()
        @Generated public OffsetDateTime getExecutionEndDateTime()
        @Generated public OffsetDateTime getExecutionStartDateTime()
        @Generated public LoadTestKind getKind()
        @Generated public String getLastModifiedBy()
        @Generated public OffsetDateTime getLastModifiedDateTime()
        @Generated public LoadTestConfiguration getLoadTestConfiguration()
        @Generated public PassFailCriteria getPassFailCriteria()
        @Generated public LoadTestRun setPassFailCriteria(PassFailCriteria passFailCriteria)
        @Generated public String getPortalUrl()
        @Generated public Boolean isPublicIpDisabled()
        @Generated public Map<String, TestRunStatistics> getRegionalStatistics()
        @Generated public RequestDataLevel getRequestDataLevel()
        @Generated public LoadTestRun setRequestDataLevel(RequestDataLevel requestDataLevel)
        @Generated public Map<String, TestSecret> getSecrets()
        @Generated public LoadTestRun setSecrets(Map<String, TestSecret> secrets)
        @Generated public OffsetDateTime getStartDateTime()
        @Generated public TestRunStatus getStatus()
        @Generated public String getSubnetId()
        @Generated public TestRunArtifacts getTestArtifacts()
        @Generated public String getTestId()
        @Generated public LoadTestRun setTestId(String testId)
        @Generated public PassFailTestResult getTestResult()
        @Generated public String getTestRunId()
        @Generated public Map<String, TestRunStatistics> getTestRunStatistics()
        @Generated public Double getVirtualUserHours()
        @Generated public Integer getVirtualUsers()
    }
    @Fluent
    public final class LoadTestingAppComponent implements JsonSerializable<LoadTestingAppComponent> {
        @Generated public LoadTestingAppComponent()
        @Generated public String getDisplayName()
        @Generated public LoadTestingAppComponent setDisplayName(String displayName)
        @Generated public String getKind()
        @Generated public LoadTestingAppComponent setKind(String kind)
        @Generated public String getResourceGroup()
        @Generated public String getResourceId()
        @Generated public String getResourceName()
        @Generated public LoadTestingAppComponent setResourceName(String resourceName)
        @Generated public String getResourceType()
        @Generated public LoadTestingAppComponent setResourceType(String resourceType)
        @Generated public String getSubscriptionId()
    }
    public final class LoadTestingFileType extends ExpandableStringEnum<LoadTestingFileType> {
        @Generated public static final LoadTestingFileType JMX_FILE = fromString("JMX_FILE");
        @Generated public static final LoadTestingFileType USER_PROPERTIES = fromString("USER_PROPERTIES");
        @Generated public static final LoadTestingFileType ADDITIONAL_ARTIFACTS = fromString("ADDITIONAL_ARTIFACTS");
        @Generated public static final LoadTestingFileType ZIPPED_ARTIFACTS = fromString("ZIPPED_ARTIFACTS");
        @Generated public static final LoadTestingFileType URL_TEST_CONFIG = fromString("URL_TEST_CONFIG");
        @Generated public static final LoadTestingFileType TEST_SCRIPT = fromString("TEST_SCRIPT");
        @Generated public static final LoadTestingFileType BROWSER_RECORDING = fromString("BROWSER_RECORDING");
        @Generated public static final LoadTestingFileType TEST_PLAN_RECOMMENDATIONS = fromString("TEST_PLAN_RECOMMENDATIONS");
        @Deprecated @Generated public LoadTestingFileType()
        @Generated public static LoadTestingFileType fromString(String name)
        @Generated public static Collection<LoadTestingFileType> values()
    }
    public final class LoadTestingManagedIdentityType extends ExpandableStringEnum<LoadTestingManagedIdentityType> {
        @Generated public static final LoadTestingManagedIdentityType SYSTEM_ASSIGNED = fromString("SystemAssigned");
        @Generated public static final LoadTestingManagedIdentityType USER_ASSIGNED = fromString("UserAssigned");
        @Deprecated @Generated public LoadTestingManagedIdentityType()
        @Generated public static LoadTestingManagedIdentityType fromString(String name)
        @Generated public static Collection<LoadTestingManagedIdentityType> values()
    }
    @Immutable
    public final class MetricAvailability implements JsonSerializable<MetricAvailability> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public TimeGrain getTimeGrain()
    }
    @Immutable
    public final class MetricDefinition implements JsonSerializable<MetricDefinition> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public String getDescription()
        @Generated public List<NameAndDescription> getDimensions()
        @Generated public List<MetricAvailability> getMetricAvailabilities()
        @Generated public String getName()
        @Generated public String getNamespace()
        @Generated public AggregationType getPrimaryAggregationType()
        @Generated public List<String> getSupportedAggregationTypes()
        @Generated public MetricUnit getUnit()
    }
    @Immutable
    public final class MetricDefinitions implements JsonSerializable<MetricDefinitions> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public List<MetricDefinition> getValue()
    }
    @Immutable
    public final class MetricNamespace implements JsonSerializable<MetricNamespace> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public String getDescription()
        @Generated public String getName()
    }
    @Immutable
    public final class MetricNamespaces implements JsonSerializable<MetricNamespaces> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public List<MetricNamespace> getValue()
    }
    public final class MetricUnit extends ExpandableStringEnum<MetricUnit> {
        @Generated public static final MetricUnit NOT_SPECIFIED = fromString("NotSpecified");
        @Generated public static final MetricUnit PERCENT = fromString("Percent");
        @Generated public static final MetricUnit COUNT = fromString("Count");
        @Generated public static final MetricUnit SECONDS = fromString("Seconds");
        @Generated public static final MetricUnit MILLISECONDS = fromString("Milliseconds");
        @Generated public static final MetricUnit BYTES = fromString("Bytes");
        @Generated public static final MetricUnit BYTES_PER_SECOND = fromString("BytesPerSecond");
        @Generated public static final MetricUnit COUNT_PER_SECOND = fromString("CountPerSecond");
        @Deprecated @Generated public MetricUnit()
        @Generated public static MetricUnit fromString(String name)
        @Generated public static Collection<MetricUnit> values()
    }
    @Immutable
    public final class MetricValue implements JsonSerializable<MetricValue> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public OffsetDateTime getTimestamp()
        @Generated public Double getValue()
    }
    @Fluent
    public final class MetricsFilters implements JsonSerializable<MetricsFilters> {
        @Generated public MetricsFilters()
        @Generated public List<DimensionFilter> getFilters()
        @Generated public MetricsFilters setFilters(List<DimensionFilter> filters)
    }
    @Fluent
    public final class MonthlyRecurrenceByDates extends Recurrence {
        @Generated public MonthlyRecurrenceByDates()
        @Generated public List<Integer> getDatesInMonth()
        @Generated public MonthlyRecurrenceByDates setDatesInMonth(List<Integer> datesInMonth)
        @Generated @Override public Frequency getFrequency()
        @Generated public static MonthlyRecurrenceByDates fromJson(JsonReader jsonReader) throws IOException
        @Generated public Integer getInterval()
        @Generated public MonthlyRecurrenceByDates setInterval(Integer interval)
        @Generated @Override public MonthlyRecurrenceByDates setRecurrenceEnd(RecurrenceEnd recurrenceEnd)
        @Generated @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
    }
    @Fluent
    public final class MonthlyRecurrenceByWeekDays extends Recurrence {
        @Generated public MonthlyRecurrenceByWeekDays()
        @Generated @Override public Frequency getFrequency()
        @Generated public static MonthlyRecurrenceByWeekDays fromJson(JsonReader jsonReader) throws IOException
        @Generated public int getIndex()
        @Generated public MonthlyRecurrenceByWeekDays setIndex(int index)
        @Generated public int getInterval()
        @Generated public MonthlyRecurrenceByWeekDays setInterval(int interval)
        @Generated @Override public MonthlyRecurrenceByWeekDays setRecurrenceEnd(RecurrenceEnd recurrenceEnd)
        @Generated @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
        @Generated public List<WeekDays> getWeekDaysInMonth()
        @Generated public MonthlyRecurrenceByWeekDays setWeekDaysInMonth(List<WeekDays> weekDaysInMonth)
    }
    @Immutable
    public final class NameAndDescription implements JsonSerializable<NameAndDescription> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public String getDescription()
        @Generated public String getName()
    }
    public final class NotificationEventType extends ExpandableStringEnum<NotificationEventType> {
        @Generated public static final NotificationEventType TEST_RUN_ENDED = fromString("TestRunEnded");
        @Generated public static final NotificationEventType TEST_RUN_STARTED = fromString("TestRunStarted");
        @Generated public static final NotificationEventType TRIGGER_COMPLETED = fromString("TriggerCompleted");
        @Generated public static final NotificationEventType TRIGGER_DISABLED = fromString("TriggerDisabled");
        @Deprecated @Generated public NotificationEventType()
        @Generated public static NotificationEventType fromString(String name)
        @Generated public static Collection<NotificationEventType> values()
    }
    @Fluent
    public class NotificationRule implements JsonSerializable<NotificationRule> {
        @Generated public NotificationRule()
        @Generated public List<String> getActionGroupIds()
        @Generated public NotificationRule setActionGroupIds(List<String> actionGroupIds)
        @Generated public String getCreatedBy()
        @Generated public OffsetDateTime getCreatedDateTime()
        @Generated public String getDisplayName()
        @Generated public NotificationRule setDisplayName(String displayName)
        @Generated public String getLastModifiedBy()
        @Generated public OffsetDateTime getLastModifiedDateTime()
        @Generated public String getNotificationRuleId()
        @Generated public NotificationScopeType getScope()
    }
    public final class NotificationScopeType extends ExpandableStringEnum<NotificationScopeType> {
        @Generated public static final NotificationScopeType TESTS = fromString("Tests");
        @Deprecated @Generated public NotificationScopeType()
        @Generated public static NotificationScopeType fromString(String name)
        @Generated public static Collection<NotificationScopeType> values()
    }
    public final class OperationKind extends ExpandableStringEnum<OperationKind> {
        @Generated public static final OperationKind CLONE_TEST = fromString("CloneTest");
        @Generated public static final OperationKind GENERATE_TEST_RUN_INSIGHTS = fromString("GenerateTestRunInsights");
        @Generated public static final OperationKind TEST_PLAN_RECOMMENDATIONS = fromString("TestPlanRecommendations");
        @Deprecated @Generated public OperationKind()
        @Generated public static OperationKind fromString(String name)
        @Generated public static Collection<OperationKind> values()
    }
    public final class OperationState extends ExpandableStringEnum<OperationState> {
        @Generated public static final OperationState NOT_STARTED = fromString("NotStarted");
        @Generated public static final OperationState RUNNING = fromString("Running");
        @Generated public static final OperationState SUCCEEDED = fromString("Succeeded");
        @Generated public static final OperationState FAILED = fromString("Failed");
        @Generated public static final OperationState CANCELED = fromString("Canceled");
        @Deprecated @Generated public OperationState()
        @Generated public static OperationState fromString(String name)
        @Generated public static Collection<OperationState> values()
    }
    @Immutable
    public final class OperationStatus implements JsonSerializable<OperationStatus> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public ResponseError getError()
        @Generated public String getId()
        @Generated public OperationKind getKind()
        @Generated public OperationState getStatus()
    }
    @Fluent
    public final class OptionalLoadTestConfiguration implements JsonSerializable<OptionalLoadTestConfiguration> {
        @Generated public OptionalLoadTestConfiguration()
        @Generated public Duration getDuration()
        @Generated public OptionalLoadTestConfiguration setDuration(Duration duration)
        @Generated public String getEndpointUrl()
        @Generated public OptionalLoadTestConfiguration setEndpointUrl(String endpointUrl)
        @Generated public Integer getMaxResponseTimeInMs()
        @Generated public OptionalLoadTestConfiguration setMaxResponseTimeInMs(Integer maxResponseTimeInMs)
        @Generated public Integer getRampUpTime()
        @Generated public OptionalLoadTestConfiguration setRampUpTime(Integer rampUpTime)
        @Generated public Integer getRequestsPerSecond()
        @Generated public OptionalLoadTestConfiguration setRequestsPerSecond(Integer requestsPerSecond)
        @Generated public Integer getVirtualUsers()
        @Generated public OptionalLoadTestConfiguration setVirtualUsers(Integer virtualUsers)
    }
    public final class PassFailAction extends ExpandableStringEnum<PassFailAction> {
        @Generated public static final PassFailAction CONTINUE = fromString("continue");
        @Generated public static final PassFailAction STOP = fromString("stop");
        @Deprecated @Generated public PassFailAction()
        @Generated public static PassFailAction fromString(String name)
        @Generated public static Collection<PassFailAction> values()
    }
    public final class PassFailAggregationFunction extends ExpandableStringEnum<PassFailAggregationFunction> {
        @Generated public static final PassFailAggregationFunction COUNT = fromString("count");
        @Generated public static final PassFailAggregationFunction PERCENTAGE = fromString("percentage");
        @Generated public static final PassFailAggregationFunction AVERAGE = fromString("avg");
        @Generated public static final PassFailAggregationFunction PERCENTILE50 = fromString("p50");
        @Generated public static final PassFailAggregationFunction PERCENTILE75 = fromString("p75");
        @Generated public static final PassFailAggregationFunction PERCENTILE90 = fromString("p90");
        @Generated public static final PassFailAggregationFunction PERCENTILE95 = fromString("p95");
        @Generated public static final PassFailAggregationFunction PERCENTILE96 = fromString("p96");
        @Generated public static final PassFailAggregationFunction PERCENTILE97 = fromString("p97");
        @Generated public static final PassFailAggregationFunction PERCENTILE98 = fromString("p98");
        @Generated public static final PassFailAggregationFunction PERCENTILE99 = fromString("p99");
        @Generated public static final PassFailAggregationFunction PERCENTILE999 = fromString("p99.9");
        @Generated public static final PassFailAggregationFunction PERCENTILE9999 = fromString("p99.99");
        @Generated public static final PassFailAggregationFunction MINIMUM = fromString("min");
        @Generated public static final PassFailAggregationFunction MAXIMUM = fromString("max");
        @Deprecated @Generated public PassFailAggregationFunction()
        @Generated public static PassFailAggregationFunction fromString(String name)
        @Generated public static Collection<PassFailAggregationFunction> values()
    }
    @Fluent
    public final class PassFailCriteria implements JsonSerializable<PassFailCriteria> {
        @Generated public PassFailCriteria()
        @Generated public Map<String, PassFailMetric> getPassFailMetrics()
        @Generated public PassFailCriteria setPassFailMetrics(Map<String, PassFailMetric> passFailMetrics)
        @Generated public Map<String, PassFailServerMetric> getPassFailServerMetrics()
        @Generated public PassFailCriteria setPassFailServerMetrics(Map<String, PassFailServerMetric> passFailServerMetrics)
    }
    @Fluent
    public final class PassFailMetric implements JsonSerializable<PassFailMetric> {
        @Generated public PassFailMetric()
        @Generated public PassFailAction getAction()
        @Generated public PassFailMetric setAction(PassFailAction action)
        @Generated public Double getActualValue()
        @Generated public PassFailAggregationFunction getAggregate()
        @Generated public PassFailMetric setAggregate(PassFailAggregationFunction aggregate)
        @Generated public PfMetrics getClientMetric()
        @Generated public PassFailMetric setClientMetric(PfMetrics clientMetric)
        @Generated public String getCondition()
        @Generated public PassFailMetric setCondition(String condition)
        @Generated public String getRequestName()
        @Generated public PassFailMetric setRequestName(String requestName)
        @Generated public PassFailResult getResult()
        @Generated public Double getValue()
        @Generated public PassFailMetric setValue(Double value)
    }
    public final class PassFailResult extends ExpandableStringEnum<PassFailResult> {
        @Generated public static final PassFailResult PASSED = fromString("passed");
        @Generated public static final PassFailResult UNDETERMINED = fromString("undetermined");
        @Generated public static final PassFailResult FAILED = fromString("failed");
        @Deprecated @Generated public PassFailResult()
        @Generated public static PassFailResult fromString(String name)
        @Generated public static Collection<PassFailResult> values()
    }
    @Fluent
    public final class PassFailServerMetric implements JsonSerializable<PassFailServerMetric> {
        @Generated public PassFailServerMetric()
        @Generated public PassFailAction getAction()
        @Generated public PassFailServerMetric setAction(PassFailAction action)
        @Generated public Double getActualValue()
        @Generated public String getAggregation()
        @Generated public PassFailServerMetric setAggregation(String aggregation)
        @Generated public String getCondition()
        @Generated public PassFailServerMetric setCondition(String condition)
        @Generated public String getMetricName()
        @Generated public PassFailServerMetric setMetricName(String metricName)
        @Generated public String getMetricNamespace()
        @Generated public PassFailServerMetric setMetricNamespace(String metricNamespace)
        @Generated public String getResourceId()
        @Generated public PassFailServerMetric setResourceId(String resourceId)
        @Generated public PassFailResult getResult()
        @Generated public double getValue()
        @Generated public PassFailServerMetric setValue(double value)
    }
    public final class PassFailTestResult extends ExpandableStringEnum<PassFailTestResult> {
        @Generated public static final PassFailTestResult PASSED = fromString("PASSED");
        @Generated public static final PassFailTestResult NOT_APPLICABLE = fromString("NOT_APPLICABLE");
        @Generated public static final PassFailTestResult FAILED = fromString("FAILED");
        @Deprecated @Generated public PassFailTestResult()
        @Generated public static PassFailTestResult fromString(String name)
        @Generated public static Collection<PassFailTestResult> values()
    }
    public final class PfMetrics extends ExpandableStringEnum<PfMetrics> {
        @Generated public static final PfMetrics RESPONSE_TIME_IN_MILLISECONDS = fromString("response_time_ms");
        @Generated public static final PfMetrics LATENCY = fromString("latency");
        @Generated public static final PfMetrics ERROR = fromString("error");
        @Generated public static final PfMetrics REQUESTS = fromString("requests");
        @Generated public static final PfMetrics REQUESTS_PER_SECOND = fromString("requests_per_sec");
        @Deprecated @Generated public PfMetrics()
        @Generated public static PfMetrics fromString(String name)
        @Generated public static Collection<PfMetrics> values()
    }
    public final class RecommendationCategory extends ExpandableStringEnum<RecommendationCategory> {
        @Generated public static final RecommendationCategory THROUGHPUT_OPTIMIZED = fromString("ThroughputOptimized");
        @Generated public static final RecommendationCategory COST_OPTIMIZED = fromString("CostOptimized");
        @Deprecated @Generated public RecommendationCategory()
        @Generated public static RecommendationCategory fromString(String name)
        @Generated public static Collection<RecommendationCategory> values()
    }
    @Fluent
    public class Recurrence implements JsonSerializable<Recurrence> {
        @Generated public Recurrence()
        @Generated public Frequency getFrequency()
        @Generated public RecurrenceEnd getRecurrenceEnd()
        @Generated public Recurrence setRecurrenceEnd(RecurrenceEnd recurrenceEnd)
    }
    @Fluent
    public final class RecurrenceEnd implements JsonSerializable<RecurrenceEnd> {
        @Generated public RecurrenceEnd()
        @Generated public OffsetDateTime getEndDateTime()
        @Generated public RecurrenceEnd setEndDateTime(OffsetDateTime endDateTime)
        @Generated public Integer getNumberOfOccurrences()
        @Generated public RecurrenceEnd setNumberOfOccurrences(Integer numberOfOccurrences)
    }
    @Immutable
    public final class RecurrenceStatus implements JsonSerializable<RecurrenceStatus> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public List<OffsetDateTime> getNextScheduledDateTimes()
        @Generated public Integer getRemainingOccurrences()
    }
    @Fluent
    public final class RecurrenceWithCron extends Recurrence {
        @Generated public RecurrenceWithCron()
        @Generated public String getCronExpression()
        @Generated public RecurrenceWithCron setCronExpression(String cronExpression)
        @Generated @Override public Frequency getFrequency()
        @Generated public static RecurrenceWithCron fromJson(JsonReader jsonReader) throws IOException
        @Generated @Override public RecurrenceWithCron setRecurrenceEnd(RecurrenceEnd recurrenceEnd)
        @Generated @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
    }
    @Fluent
    public final class RegionalConfiguration implements JsonSerializable<RegionalConfiguration> {
        @Generated public RegionalConfiguration()
        @Generated public int getEngineInstances()
        @Generated public RegionalConfiguration setEngineInstances(int engineInstances)
        @Generated public String getRegion()
        @Generated public RegionalConfiguration setRegion(String region)
    }
    public final class RequestDataLevel extends ExpandableStringEnum<RequestDataLevel> {
        @Generated public static final RequestDataLevel NONE = fromString("NONE");
        @Generated public static final RequestDataLevel ERRORS = fromString("ERRORS");
        @Deprecated @Generated public RequestDataLevel()
        @Generated public static RequestDataLevel fromString(String name)
        @Generated public static Collection<RequestDataLevel> values()
    }
    public final class ResourceKind extends ExpandableStringEnum<ResourceKind> {
        @Generated public static final ResourceKind FUNCTIONS_FLEX_CONSUMPTION = fromString("FunctionsFlexConsumption");
        @Deprecated @Generated public ResourceKind()
        @Generated public static ResourceKind fromString(String name)
        @Generated public static Collection<ResourceKind> values()
    }
    @Fluent
    public final class ResourceMetric implements JsonSerializable<ResourceMetric> {
        @Generated public ResourceMetric()
        @Generated public String getAggregation()
        @Generated public ResourceMetric setAggregation(String aggregation)
        @Generated public String getDisplayDescription()
        @Generated public ResourceMetric setDisplayDescription(String displayDescription)
        @Generated public String getId()
        @Generated public String getMetricNamespace()
        @Generated public ResourceMetric setMetricNamespace(String metricNamespace)
        @Generated public String getName()
        @Generated public ResourceMetric setName(String name)
        @Generated public String getResourceId()
        @Generated public ResourceMetric setResourceId(String resourceId)
        @Generated public String getResourceType()
        @Generated public ResourceMetric setResourceType(String resourceType)
        @Generated public String getUnit()
        @Generated public ResourceMetric setUnit(String unit)
    }
    @Fluent
    public final class ScheduleTestsTrigger extends Trigger {
        @Generated public ScheduleTestsTrigger()
        @Generated @Override public ScheduleTestsTrigger setDescription(String description)
        @Generated @Override public ScheduleTestsTrigger setDisplayName(String displayName)
        @Generated public static ScheduleTestsTrigger fromJson(JsonReader jsonReader) throws IOException
        @Generated @Override public TriggerType getKind()
        @Generated public Recurrence getRecurrence()
        @Generated public ScheduleTestsTrigger setRecurrence(Recurrence recurrence)
        @Generated public RecurrenceStatus getRecurrenceStatus()
        @Generated public OffsetDateTime getStartDateTime()
        @Generated public ScheduleTestsTrigger setStartDateTime(OffsetDateTime startDateTime)
        @Generated @Override public ScheduleTestsTrigger setState(TriggerState state)
        @Generated public List<String> getTestIds()
        @Generated public ScheduleTestsTrigger setTestIds(List<String> testIds)
        @Generated @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
    }
    public final class SecretType extends ExpandableStringEnum<SecretType> {
        @Generated public static final SecretType KEY_VAULT_SECRET_URI = fromString("AKV_SECRET_URI");
        @Generated public static final SecretType SECRET_VALUE = fromString("SECRET_VALUE");
        @Deprecated @Generated public SecretType()
        @Generated public static SecretType fromString(String name)
        @Generated public static Collection<SecretType> values()
    }
    @Immutable
    public final class StateDetails implements JsonSerializable<StateDetails> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public String getMessage()
    }
    @Immutable
    public class TargetResourceConfigurations implements JsonSerializable<TargetResourceConfigurations> {
        @Generated public TargetResourceConfigurations()
        @Generated public ResourceKind getKind()
    }
    @Fluent
    public final class TestAppComponents implements JsonSerializable<TestAppComponents> {
        @Generated public TestAppComponents()
        @Generated public Map<String, LoadTestingAppComponent> getComponents()
        @Generated public TestAppComponents setComponents(Map<String, LoadTestingAppComponent> components)
        @Generated public String getCreatedBy()
        @Generated public OffsetDateTime getCreatedDateTime()
        @Generated public String getLastModifiedBy()
        @Generated public OffsetDateTime getLastModifiedDateTime()
        @Generated public String getTestId()
    }
    @Fluent
    public final class TestCertificate implements JsonSerializable<TestCertificate> {
        @Generated public TestCertificate()
        @Generated public String getName()
        @Generated public TestCertificate setName(String name)
        @Generated public CertificateType getType()
        @Generated public TestCertificate setType(CertificateType type)
        @Generated public String getValue()
        @Generated public TestCertificate setValue(String value)
    }
    @Immutable
    public final class TestFileInfo implements JsonSerializable<TestFileInfo> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public OffsetDateTime getExpiresOn()
        @Generated public String getFileName()
        @Generated public LoadTestingFileType getFileType()
        @Generated public String getUrl()
        @Generated public String getValidationFailureDetails()
        @Generated public FileValidationStatus getValidationStatus()
    }
    @Immutable
    public final class TestInputArtifacts implements JsonSerializable<TestInputArtifacts> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public List<TestFileInfo> getAdditionalFileInfo()
        @Generated public TestFileInfo getConfigFileInfo()
        @Generated public TestFileInfo getInputArtifactsZipFileInfo()
        @Generated public TestFileInfo getTestScriptFileInfo()
        @Generated public TestFileInfo getUrlTestConfigFileInfo()
        @Generated public TestFileInfo getUserPropertyFileInfo()
    }
    @Fluent
    public final class TestPreferences implements JsonSerializable<TestPreferences> {
        @Generated public TestPreferences()
        @Generated public Boolean isEnableAIErrorInsights()
        @Generated public TestPreferences setEnableAIErrorInsights(Boolean enableAIErrorInsights)
    }
    @Fluent
    public final class TestProfile implements JsonSerializable<TestProfile> {
        @Generated public TestProfile()
        @Generated public String getCreatedBy()
        @Generated public OffsetDateTime getCreatedDateTime()
        @Generated public String getDescription()
        @Generated public TestProfile setDescription(String description)
        @Generated public String getDisplayName()
        @Generated public TestProfile setDisplayName(String displayName)
        @Generated public String getLastModifiedBy()
        @Generated public OffsetDateTime getLastModifiedDateTime()
        @Generated public TargetResourceConfigurations getTargetResourceConfigurations()
        @Generated public TestProfile setTargetResourceConfigurations(TargetResourceConfigurations targetResourceConfigurations)
        @Generated public String getTargetResourceId()
        @Generated public TestProfile setTargetResourceId(String targetResourceId)
        @Generated public String getTestId()
        @Generated public TestProfile setTestId(String testId)
        @Generated public String getTestProfileId()
    }
    @Fluent
    public final class TestProfileRun implements JsonSerializable<TestProfileRun> {
        @Generated public TestProfileRun()
        @Generated public String getCreatedBy()
        @Generated public OffsetDateTime getCreatedDateTime()
        @Generated public String getDescription()
        @Generated public TestProfileRun setDescription(String description)
        @Generated public String getDisplayName()
        @Generated public TestProfileRun setDisplayName(String displayName)
        @Generated public Long getDurationInSeconds()
        @Generated public OffsetDateTime getEndDateTime()
        @Generated public List<ErrorDetails> getErrorDetails()
        @Generated public String getLastModifiedBy()
        @Generated public OffsetDateTime getLastModifiedDateTime()
        @Generated public List<TestProfileRunRecommendation> getRecommendations()
        @Generated public OffsetDateTime getStartDateTime()
        @Generated public TestProfileRunStatus getStatus()
        @Generated public TargetResourceConfigurations getTargetResourceConfigurations()
        @Generated public String getTargetResourceId()
        @Generated public String getTestProfileId()
        @Generated public TestProfileRun setTestProfileId(String testProfileId)
        @Generated public String getTestProfileRunId()
        @Generated public Map<String, TestRunDetail> getTestRunDetails()
    }
    @Immutable
    public final class TestProfileRunRecommendation implements JsonSerializable<TestProfileRunRecommendation> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public RecommendationCategory getCategory()
        @Generated public List<String> getConfigurations()
    }
    public final class TestProfileRunStatus extends ExpandableStringEnum<TestProfileRunStatus> {
        @Generated public static final TestProfileRunStatus ACCEPTED = fromString("ACCEPTED");
        @Generated public static final TestProfileRunStatus NOT_STARTED = fromString("NOTSTARTED");
        @Generated public static final TestProfileRunStatus EXECUTING = fromString("EXECUTING");
        @Generated public static final TestProfileRunStatus DONE = fromString("DONE");
        @Generated public static final TestProfileRunStatus CANCELLING = fromString("CANCELLING");
        @Generated public static final TestProfileRunStatus CANCELLED = fromString("CANCELLED");
        @Generated public static final TestProfileRunStatus FAILED = fromString("FAILED");
        @Deprecated @Generated public TestProfileRunStatus()
        @Generated public static TestProfileRunStatus fromString(String name)
        @Generated public static Collection<TestProfileRunStatus> values()
    }
    @Fluent
    public final class TestRunAppComponents implements JsonSerializable<TestRunAppComponents> {
        @Generated public TestRunAppComponents()
        @Generated public Map<String, LoadTestingAppComponent> getComponents()
        @Generated public TestRunAppComponents setComponents(Map<String, LoadTestingAppComponent> components)
        @Generated public String getCreatedBy()
        @Generated public OffsetDateTime getCreatedDateTime()
        @Generated public String getLastModifiedBy()
        @Generated public OffsetDateTime getLastModifiedDateTime()
        @Generated public String getTestRunId()
    }
    @Immutable
    public final class TestRunArtifacts implements JsonSerializable<TestRunArtifacts> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public TestRunInputArtifacts getInputArtifacts()
        @Generated public TestRunOutputArtifacts getOutputArtifacts()
    }
    @Immutable
    public final class TestRunDetail implements JsonSerializable<TestRunDetail> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public String getConfigurationId()
        @Generated public Map<String, String> getProperties()
        @Generated public TestRunStatus getStatus()
    }
    @Fluent
    public final class TestRunEndedEventCondition implements JsonSerializable<TestRunEndedEventCondition> {
        @Generated public TestRunEndedEventCondition()
        @Generated public List<PassFailTestResult> getTestRunResults()
        @Generated public TestRunEndedEventCondition setTestRunResults(List<PassFailTestResult> testRunResults)
        @Generated public List<TestRunStatus> getTestRunStatuses()
        @Generated public TestRunEndedEventCondition setTestRunStatuses(List<TestRunStatus> testRunStatuses)
    }
    @Fluent
    public final class TestRunEndedNotificationEventFilter extends TestsNotificationEventFilter {
        @Generated public TestRunEndedNotificationEventFilter()
        @Generated public TestRunEndedEventCondition getCondition()
        @Generated public TestRunEndedNotificationEventFilter setCondition(TestRunEndedEventCondition condition)
        @Generated public static TestRunEndedNotificationEventFilter fromJson(JsonReader jsonReader) throws IOException
        @Generated @Override public NotificationEventType getKind()
        @Generated @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
    }
    @Immutable
    public final class TestRunFileInfo implements JsonSerializable<TestRunFileInfo> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public OffsetDateTime getExpiresOn()
        @Generated public String getFileName()
        @Generated public LoadTestingFileType getFileType()
        @Generated public String getUrl()
        @Generated public String getValidationFailureDetails()
        @Generated public FileValidationStatus getValidationStatus()
    }
    @Immutable
    public final class TestRunInputArtifacts implements JsonSerializable<TestRunInputArtifacts> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public List<TestRunFileInfo> getAdditionalFileInfo()
        @Generated public TestRunFileInfo getConfigFileInfo()
        @Generated public TestRunFileInfo getInputArtifactsZipFileInfo()
        @Generated public TestRunFileInfo getTestScriptFileInfo()
        @Generated public TestRunFileInfo getUrlTestConfigFileInfo()
        @Generated public TestRunFileInfo getUserPropertyFileInfo()
    }
    @Immutable
    public final class TestRunInsightColumn implements JsonSerializable<TestRunInsightColumn> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public String getDataType()
        @Generated public String getName()
    }
    @Fluent
    public final class TestRunInsights implements JsonSerializable<TestRunInsights> {
        @Generated public TestRunInsights()
        @Generated public List<TestRunInsightColumn> getColumns()
        @Generated public Map<String, Map<String, String>> getRows()
        @Generated public TestRunInsights setRows(Map<String, Map<String, String>> rows)
        @Generated public OperationState getStatus()
        @Generated public Long getVersion()
    }
    @Immutable
    public final class TestRunOutputArtifacts implements JsonSerializable<TestRunOutputArtifacts> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public ArtifactsContainerInfo getArtifactsContainerInfo()
        @Generated public TestRunFileInfo getLogsFileInfo()
        @Generated public TestRunFileInfo getReportFileInfo()
        @Generated public TestRunFileInfo getResultFileInfo()
    }
    @Fluent
    public final class TestRunServerMetricsConfiguration implements JsonSerializable<TestRunServerMetricsConfiguration> {
        @Generated public TestRunServerMetricsConfiguration()
        @Generated public String getCreatedBy()
        @Generated public OffsetDateTime getCreatedDateTime()
        @Generated public String getLastModifiedBy()
        @Generated public OffsetDateTime getLastModifiedDateTime()
        @Generated public Map<String, ResourceMetric> getMetrics()
        @Generated public TestRunServerMetricsConfiguration setMetrics(Map<String, ResourceMetric> metrics)
        @Generated public String getTestRunId()
    }
    @Immutable
    public final class TestRunStartedNotificationEventFilter extends TestsNotificationEventFilter {
        @Generated public TestRunStartedNotificationEventFilter()
        @Generated public static TestRunStartedNotificationEventFilter fromJson(JsonReader jsonReader) throws IOException
        @Generated @Override public NotificationEventType getKind()
        @Generated @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
    }
    @Immutable
    public final class TestRunStatistics implements JsonSerializable<TestRunStatistics> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public Double getErrorCount()
        @Generated public Double getErrorPercentage()
        @Generated public Double getMaxResponseTime()
        @Generated public Double getMeanResponseTime()
        @Generated public Double getMedianResponseTime()
        @Generated public Double getMinResponseTime()
        @Generated public Double getPercentile75ResponseTime()
        @Generated public Double getPercentile90ResponseTime()
        @Generated public Double getPercentile95ResponseTime()
        @Generated public Double getPercentile96ResponseTime()
        @Generated public Double getPercentile97ResponseTime()
        @Generated public Double getPercentile98ResponseTime()
        @Generated public Double getPercentile9999ResponseTime()
        @Generated public Double getPercentile999ResponseTime()
        @Generated public Double getPercentile99ResponseTime()
        @Generated public Double getReceivedKBytesPerSec()
        @Generated public Double getSampleCount()
        @Generated public Double getSentKBytesPerSec()
        @Generated public Double getThroughput()
        @Generated public String getTransaction()
    }
    public final class TestRunStatus extends ExpandableStringEnum<TestRunStatus> {
        @Generated public static final TestRunStatus ACCEPTED = fromString("ACCEPTED");
        @Generated public static final TestRunStatus NOT_STARTED = fromString("NOTSTARTED");
        @Generated public static final TestRunStatus PROVISIONING = fromString("PROVISIONING");
        @Generated public static final TestRunStatus PROVISIONED = fromString("PROVISIONED");
        @Generated public static final TestRunStatus CONFIGURING = fromString("CONFIGURING");
        @Generated public static final TestRunStatus CONFIGURED = fromString("CONFIGURED");
        @Generated public static final TestRunStatus EXECUTING = fromString("EXECUTING");
        @Generated public static final TestRunStatus EXECUTED = fromString("EXECUTED");
        @Generated public static final TestRunStatus DEPROVISIONING = fromString("DEPROVISIONING");
        @Generated public static final TestRunStatus DEPROVISIONED = fromString("DEPROVISIONED");
        @Generated public static final TestRunStatus DONE = fromString("DONE");
        @Generated public static final TestRunStatus CANCELLING = fromString("CANCELLING");
        @Generated public static final TestRunStatus CANCELLED = fromString("CANCELLED");
        @Generated public static final TestRunStatus FAILED = fromString("FAILED");
        @Generated public static final TestRunStatus VALIDATION_SUCCESS = fromString("VALIDATION_SUCCESS");
        @Generated public static final TestRunStatus VALIDATION_FAILURE = fromString("VALIDATION_FAILURE");
        @Deprecated @Generated public TestRunStatus()
        @Generated public static TestRunStatus fromString(String name)
        @Generated public static Collection<TestRunStatus> values()
    }
    @Fluent
    public final class TestSecret implements JsonSerializable<TestSecret> {
        @Generated public TestSecret()
        @Generated public SecretType getType()
        @Generated public TestSecret setType(SecretType type)
        @Generated public String getValue()
        @Generated public TestSecret setValue(String value)
    }
    @Fluent
    public final class TestServerMetricsConfiguration implements JsonSerializable<TestServerMetricsConfiguration> {
        @Generated public TestServerMetricsConfiguration()
        @Generated public String getCreatedBy()
        @Generated public OffsetDateTime getCreatedDateTime()
        @Generated public String getLastModifiedBy()
        @Generated public OffsetDateTime getLastModifiedDateTime()
        @Generated public Map<String, ResourceMetric> getMetrics()
        @Generated public TestServerMetricsConfiguration setMetrics(Map<String, ResourceMetric> metrics)
        @Generated public String getTestId()
    }
    @Immutable
    public class TestsNotificationEventFilter implements JsonSerializable<TestsNotificationEventFilter> {
        @Generated public TestsNotificationEventFilter()
        @Generated public NotificationEventType getKind()
    }
    @Fluent
    public final class TestsNotificationRule extends NotificationRule {
        @Generated public TestsNotificationRule()
        @Generated @Override public TestsNotificationRule setActionGroupIds(List<String> actionGroupIds)
        @Generated @Override public TestsNotificationRule setDisplayName(String displayName)
        @Generated public Map<String, TestsNotificationEventFilter> getEventFilters()
        @Generated public TestsNotificationRule setEventFilters(Map<String, TestsNotificationEventFilter> eventFilters)
        @Generated public static TestsNotificationRule fromJson(JsonReader jsonReader) throws IOException
        @Generated @Override public NotificationScopeType getScope()
        @Generated public List<String> getTestIds()
        @Generated public TestsNotificationRule setTestIds(List<String> testIds)
        @Generated @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
    }
    public final class TimeGrain extends ExpandableStringEnum<TimeGrain> {
        @Generated public static final TimeGrain FIVE_SECONDS = fromString("PT5S");
        @Generated public static final TimeGrain TEN_SECONDS = fromString("PT10S");
        @Generated public static final TimeGrain ONE_MINUTE = fromString("PT1M");
        @Generated public static final TimeGrain FIVE_MINUTES = fromString("PT5M");
        @Generated public static final TimeGrain ONE_HOUR = fromString("PT1H");
        @Deprecated @Generated public TimeGrain()
        @Generated public static TimeGrain fromString(String name)
        @Generated public static Collection<TimeGrain> values()
    }
    @Immutable
    public final class TimeSeriesElement implements JsonSerializable<TimeSeriesElement> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        @Generated public List<MetricValue> getData()
        @Generated public List<DimensionValue> getDimensionValues()
    }
    @Fluent
    public class Trigger implements JsonSerializable<Trigger> {
        @Generated public Trigger()
        @Generated public String getCreatedBy()
        @Generated public OffsetDateTime getCreatedDateTime()
        @Generated public String getDescription()
        @Generated public Trigger setDescription(String description)
        @Generated public String getDisplayName()
        @Generated public Trigger setDisplayName(String displayName)
        @Generated public TriggerType getKind()
        @Generated public String getLastModifiedBy()
        @Generated public OffsetDateTime getLastModifiedDateTime()
        @Generated public TriggerState getState()
        @Generated public Trigger setState(TriggerState state)
        @Generated public StateDetails getStateDetails()
        @Generated public String getTriggerId()
    }
    @Immutable
    public final class TriggerCompletedNotificationEventFilter extends TestsNotificationEventFilter {
        @Generated public TriggerCompletedNotificationEventFilter()
        @Generated public static TriggerCompletedNotificationEventFilter fromJson(JsonReader jsonReader) throws IOException
        @Generated @Override public NotificationEventType getKind()
        @Generated @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
    }
    @Immutable
    public final class TriggerDisabledNotificationEventFilter extends TestsNotificationEventFilter {
        @Generated public TriggerDisabledNotificationEventFilter()
        @Generated public static TriggerDisabledNotificationEventFilter fromJson(JsonReader jsonReader) throws IOException
        @Generated @Override public NotificationEventType getKind()
        @Generated @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
    }
    public final class TriggerState extends ExpandableStringEnum<TriggerState> {
        @Generated public static final TriggerState ACTIVE = fromString("Active");
        @Generated public static final TriggerState PAUSED = fromString("Paused");
        @Generated public static final TriggerState COMPLETED = fromString("Completed");
        @Generated public static final TriggerState DISABLED = fromString("Disabled");
        @Deprecated @Generated public TriggerState()
        @Generated public static TriggerState fromString(String name)
        @Generated public static Collection<TriggerState> values()
    }
    public final class TriggerType extends ExpandableStringEnum<TriggerType> {
        @Generated public static final TriggerType SCHEDULE_TESTS_TRIGGER = fromString("ScheduleTestsTrigger");
        @Deprecated @Generated public TriggerType()
        @Generated public static TriggerType fromString(String name)
        @Generated public static Collection<TriggerType> values()
    }
    public final class WeekDays extends ExpandableStringEnum<WeekDays> {
        @Generated public static final WeekDays SUNDAY = fromString("Sunday");
        @Generated public static final WeekDays MONDAY = fromString("Monday");
        @Generated public static final WeekDays TUESDAY = fromString("Tuesday");
        @Generated public static final WeekDays WEDNESDAY = fromString("Wednesday");
        @Generated public static final WeekDays THURSDAY = fromString("Thursday");
        @Generated public static final WeekDays FRIDAY = fromString("Friday");
        @Generated public static final WeekDays SATURDAY = fromString("Saturday");
        @Deprecated @Generated public WeekDays()
        @Generated public static WeekDays fromString(String name)
        @Generated public static Collection<WeekDays> values()
    }
    @Fluent
    public final class WeeklyRecurrence extends Recurrence {
        @Generated public WeeklyRecurrence()
        @Generated public List<WeekDays> getDaysOfWeek()
        @Generated public WeeklyRecurrence setDaysOfWeek(List<WeekDays> daysOfWeek)
        @Generated @Override public Frequency getFrequency()
        @Generated public static WeeklyRecurrence fromJson(JsonReader jsonReader) throws IOException
        @Generated public Integer getInterval()
        @Generated public WeeklyRecurrence setInterval(Integer interval)
        @Generated @Override public WeeklyRecurrence setRecurrenceEnd(RecurrenceEnd recurrenceEnd)
        @Generated @Override public JsonWriter toJson(JsonWriter jsonWriter) throws IOException
    }
}
```
