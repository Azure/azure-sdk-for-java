```java
maven {
    parent : com.azure:azure-client-sdk-parent:1.7.0
    properties : com.azure:azure-storage-queue:12.33.0-beta.2
    name : Microsoft Azure client library for Queue Storage
    description : This module contains client library for Microsoft Azure Queue Storage.
    dependencies {
        // compile scope
        com.azure:azure-xml 1.2.1
        com.azure:azure-core 1.62.0
        com.azure:azure-core-http-netty 1.18.0
        com.azure:azure-storage-common 12.37.0-beta.2
    }
}
module com.azure.storage.queue {
    requires transitive com.azure.storage.common;
    exports com.azure.storage.queue;
    exports com.azure.storage.queue.models;
    exports com.azure.storage.queue.sas;
    opens com.azure.storage.queue.models to com.azure.core;
    opens com.azure.storage.queue.implementation to com.azure.core;
    opens com.azure.storage.queue.implementation.models to com.azure.core;
}
package com.azure.storage.queue {
    @ServiceClient(builder = QueueClientBuilder, isAsync = true)
    public final class QueueAsyncClient {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        // Service Methods:
        public PagedFlux<QueueSignedIdentifier> getAccessPolicy()
        public Mono<Void> setAccessPolicy(Iterable<QueueSignedIdentifier> permissions)
        public Mono<Response<Void>> setAccessPolicyWithResponse(Iterable<QueueSignedIdentifier> permissions)
        public Mono<Void> clearMessages()
        public Mono<Response<Void>> clearMessagesWithResponse()
        public Mono<Void> create()
        public Mono<Boolean> createIfNotExists()
        public Mono<Response<Boolean>> createIfNotExistsWithResponse(Map<String, String> metadata)
        public Mono<Response<Void>> createWithResponse(Map<String, String> metadata)
        public Mono<Void> delete()
        public Mono<Boolean> deleteIfExists()
        public Mono<Response<Boolean>> deleteIfExistsWithResponse()
        public Mono<Void> deleteMessage(String messageId, String popReceipt)
        public Mono<Response<Void>> deleteMessageWithResponse(String messageId, String popReceipt)
        public Mono<Response<Void>> deleteWithResponse()
        public Mono<Void> setMetadata(Map<String, String> metadata)
        public Mono<Response<Void>> setMetadataWithResponse(Map<String, String> metadata)
        public Mono<PeekedMessageItem> peekMessage()
        public PagedFlux<PeekedMessageItem> peekMessages(Integer maxMessages)
        public Mono<QueueProperties> getProperties()
        public Mono<Response<QueueProperties>> getPropertiesWithResponse()
        public Mono<QueueMessageItem> receiveMessage()
        public PagedFlux<QueueMessageItem> receiveMessages(Integer maxMessages)
        public PagedFlux<QueueMessageItem> receiveMessages(Integer maxMessages, Duration visibilityTimeout)
        public Mono<SendMessageResult> sendMessage(String messageText)
        public Mono<SendMessageResult> sendMessage(BinaryData message)
        public Mono<Response<SendMessageResult>> sendMessageWithResponse(String messageText, Duration visibilityTimeout, Duration timeToLive)
        public Mono<Response<SendMessageResult>> sendMessageWithResponse(BinaryData message, Duration visibilityTimeout, Duration timeToLive)
        public Mono<UpdateMessageResult> updateMessage(String messageId, String popReceipt, String messageText, Duration visibilityTimeout)
        public Mono<Response<UpdateMessageResult>> updateMessageWithResponse(String messageId, String popReceipt, String messageText, Duration visibilityTimeout)
        // Non-Service Methods:
        public String getAccountName()
        public String generateSas(QueueServiceSasSignatureValues queueServiceSasSignatureValues)
        public String generateSas(QueueServiceSasSignatureValues queueServiceSasSignatureValues, Context context)
        public String generateSas(QueueServiceSasSignatureValues queueServiceSasSignatureValues, Consumer<String> stringToSignHandler, Context context)
        public String generateUserDelegationSas(QueueServiceSasSignatureValues queueServiceSasSignatureValues, UserDelegationKey userDelegationKey)
        public String generateUserDelegationSas(QueueServiceSasSignatureValues queueServiceSasSignatureValues, UserDelegationKey userDelegationKey, Consumer<String> stringToSignHandler, Context context)
        public HttpPipeline getHttpPipeline()
        public QueueMessageEncoding getMessageEncoding()
        public String getQueueName()
        public String getQueueUrl()
        public QueueServiceVersion getServiceVersion()
    }
    @ServiceClient(builder = QueueClientBuilder)
    public final class QueueClient {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        // Service Methods:
        public PagedIterable<QueueSignedIdentifier> getAccessPolicy()
        public void setAccessPolicy(List<QueueSignedIdentifier> permissions)
        public Response<Void> setAccessPolicyWithResponse(List<QueueSignedIdentifier> permissions, Duration timeout, Context context)
        public void clearMessages()
        public Response<Void> clearMessagesWithResponse(Duration timeout, Context context)
        public void create()
        public boolean createIfNotExists()
        public Response<Boolean> createIfNotExistsWithResponse(Map<String, String> metadata, Duration timeout, Context context)
        public Response<Void> createWithResponse(Map<String, String> metadata, Duration timeout, Context context)
        public void delete()
        public boolean deleteIfExists()
        public Response<Boolean> deleteIfExistsWithResponse(Duration timeout, Context context)
        public void deleteMessage(String messageId, String popReceipt)
        public Response<Void> deleteMessageWithResponse(String messageId, String popReceipt, Duration timeout, Context context)
        public Response<Void> deleteWithResponse(Duration timeout, Context context)
        public void setMetadata(Map<String, String> metadata)
        public Response<Void> setMetadataWithResponse(Map<String, String> metadata, Duration timeout, Context context)
        public PeekedMessageItem peekMessage()
        public PagedIterable<PeekedMessageItem> peekMessages(Integer maxMessages, Duration timeout, Context context)
        public QueueProperties getProperties()
        public Response<QueueProperties> getPropertiesWithResponse(Duration timeout, Context context)
        public QueueMessageItem receiveMessage()
        public PagedIterable<QueueMessageItem> receiveMessages(Integer maxMessages)
        public PagedIterable<QueueMessageItem> receiveMessages(Integer maxMessages, Duration visibilityTimeout, Duration timeout, Context context)
        public SendMessageResult sendMessage(String messageText)
        public SendMessageResult sendMessage(BinaryData message)
        public Response<SendMessageResult> sendMessageWithResponse(String messageText, Duration visibilityTimeout, Duration timeToLive, Duration timeout, Context context)
        public Response<SendMessageResult> sendMessageWithResponse(BinaryData message, Duration visibilityTimeout, Duration timeToLive, Duration timeout, Context context)
        public UpdateMessageResult updateMessage(String messageId, String popReceipt, String messageText, Duration visibilityTimeout)
        public Response<UpdateMessageResult> updateMessageWithResponse(String messageId, String popReceipt, String messageText, Duration visibilityTimeout, Duration timeout, Context context)
        // Non-Service Methods:
        public String getAccountName()
        public String generateSas(QueueServiceSasSignatureValues queueServiceSasSignatureValues)
        public String generateSas(QueueServiceSasSignatureValues queueServiceSasSignatureValues, Context context)
        public String generateSas(QueueServiceSasSignatureValues queueServiceSasSignatureValues, Consumer<String> stringToSignHandler, Context context)
        public String generateUserDelegationSas(QueueServiceSasSignatureValues queueServiceSasSignatureValues, UserDelegationKey userDelegationKey)
        public String generateUserDelegationSas(QueueServiceSasSignatureValues queueServiceSasSignatureValues, UserDelegationKey userDelegationKey, Consumer<String> stringToSignHandler, Context context)
        public HttpPipeline getHttpPipeline()
        public QueueMessageEncoding getMessageEncoding()
        public String getQueueName()
        public String getQueueUrl()
        public QueueServiceVersion getServiceVersion()
        public void updateMetadata(Map<String, String> metadata)
    }
    @ServiceClientBuilder(serviceClients = { QueueClient, QueueAsyncClient })
    public final class QueueClientBuilder implements TokenCredentialTrait<QueueClientBuilder> , ConnectionStringTrait<QueueClientBuilder> , AzureNamedKeyCredentialTrait<QueueClientBuilder> , AzureSasCredentialTrait<QueueClientBuilder> , HttpTrait<QueueClientBuilder> , ConfigurationTrait<QueueClientBuilder> , EndpointTrait<QueueClientBuilder> {
        public QueueClientBuilder()
        @Override public QueueClientBuilder addPolicy(HttpPipelinePolicy pipelinePolicy)
        public QueueClientBuilder audience(QueueAudience audience)
        @Override public QueueClientBuilder clientOptions(ClientOptions clientOptions)
        @Override public QueueClientBuilder configuration(Configuration configuration)
        @Override public QueueClientBuilder connectionString(String connectionString)
        public QueueClientBuilder credential(StorageSharedKeyCredential credential)
        @Override public QueueClientBuilder credential(AzureNamedKeyCredential credential)
        @Override public QueueClientBuilder credential(TokenCredential credential)
        @Override public QueueClientBuilder credential(AzureSasCredential credential)
        public static HttpLogOptions getDefaultHttpLogOptions()
        @Override public QueueClientBuilder endpoint(String endpoint)
        @Override public QueueClientBuilder httpClient(HttpClient httpClient)
        @Override public QueueClientBuilder httpLogOptions(HttpLogOptions logOptions)
        public QueueClientBuilder messageEncoding(QueueMessageEncoding messageEncoding)
        @Override public QueueClientBuilder pipeline(HttpPipeline httpPipeline)
        public QueueClientBuilder processMessageDecodingError(Consumer<QueueMessageDecodingError> processMessageDecodingErrorHandler)
        public QueueClientBuilder processMessageDecodingErrorAsync(Function<QueueMessageDecodingError, Mono<Void>> processMessageDecodingErrorAsyncHandler)
        public QueueClientBuilder queueName(String queueName)
        public QueueClientBuilder retryOptions(RequestRetryOptions retryOptions)
        @Override public QueueClientBuilder retryOptions(RetryOptions retryOptions)
        public QueueClientBuilder sasToken(String sasToken)
        public QueueClientBuilder serviceVersion(QueueServiceVersion version)
        public QueueAsyncClient buildAsyncClient()
        public QueueClient buildClient()
    }
    public enum QueueMessageEncoding {
        NONE,
        BASE64;
    }
    @ServiceClient(builder = QueueServiceClientBuilder, isAsync = true)
    public final class QueueServiceAsyncClient {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        // Service Methods:
        public Mono<QueueAsyncClient> createQueue(String queueName)
        public Mono<Response<QueueAsyncClient>> createQueueWithResponse(String queueName, Map<String, String> metadata)
        public Mono<Void> deleteQueue(String queueName)
        public Mono<Response<Void>> deleteQueueWithResponse(String queueName)
        public PagedFlux<QueueItem> listQueues()
        public PagedFlux<QueueItem> listQueues(QueuesSegmentOptions options)
        public Mono<QueueServiceProperties> getProperties()
        public Mono<Void> setProperties(QueueServiceProperties properties)
        public Mono<Response<QueueServiceProperties>> getPropertiesWithResponse()
        public Mono<Response<Void>> setPropertiesWithResponse(QueueServiceProperties properties)
        public Mono<QueueServiceStatistics> getStatistics()
        public Mono<Response<QueueServiceStatistics>> getStatisticsWithResponse()
        public Mono<UserDelegationKey> getUserDelegationKey(OffsetDateTime start, OffsetDateTime expiry)
        public Mono<Response<UserDelegationKey>> getUserDelegationKeyWithResponse(QueueGetUserDelegationKeyOptions options)
        public Mono<Response<UserDelegationKey>> getUserDelegationKeyWithResponse(OffsetDateTime start, OffsetDateTime expiry)
        // Non-Service Methods:
        public String getAccountName()
        public String generateAccountSas(AccountSasSignatureValues accountSasSignatureValues)
        public String generateAccountSas(AccountSasSignatureValues accountSasSignatureValues, Context context)
        public String generateAccountSas(AccountSasSignatureValues accountSasSignatureValues, Consumer<String> stringToSignHandler, Context context)
        public HttpPipeline getHttpPipeline()
        public QueueMessageEncoding getMessageEncoding()
        public QueueAsyncClient getQueueAsyncClient(String queueName)
        public String getQueueServiceUrl()
        public QueueServiceVersion getServiceVersion()
    }
    @ServiceClient(builder = QueueServiceClientBuilder)
    public final class QueueServiceClient {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        // Service Methods:
        public QueueClient createQueue(String queueName)
        public Response<QueueClient> createQueueWithResponse(String queueName, Map<String, String> metadata, Duration timeout, Context context)
        public void deleteQueue(String queueName)
        public Response<Void> deleteQueueWithResponse(String queueName, Duration timeout, Context context)
        public PagedIterable<QueueItem> listQueues()
        public PagedIterable<QueueItem> listQueues(QueuesSegmentOptions options, Duration timeout, Context context)
        public QueueServiceProperties getProperties()
        public void setProperties(QueueServiceProperties properties)
        public Response<QueueServiceProperties> getPropertiesWithResponse(Duration timeout, Context context)
        public Response<Void> setPropertiesWithResponse(QueueServiceProperties properties, Duration timeout, Context context)
        public QueueServiceStatistics getStatistics()
        public Response<QueueServiceStatistics> getStatisticsWithResponse(Duration timeout, Context context)
        public UserDelegationKey getUserDelegationKey(OffsetDateTime start, OffsetDateTime expiry)
        public Response<UserDelegationKey> getUserDelegationKeyWithResponse(QueueGetUserDelegationKeyOptions options, Duration timeout, Context context)
        public Response<UserDelegationKey> getUserDelegationKeyWithResponse(OffsetDateTime start, OffsetDateTime expiry, Duration timeout, Context context)
        // Non-Service Methods:
        public String getAccountName()
        public String generateAccountSas(AccountSasSignatureValues accountSasSignatureValues)
        public String generateAccountSas(AccountSasSignatureValues accountSasSignatureValues, Context context)
        public String generateAccountSas(AccountSasSignatureValues accountSasSignatureValues, Consumer<String> stringToSignHandler, Context context)
        public HttpPipeline getHttpPipeline()
        public QueueMessageEncoding getMessageEncoding()
        public QueueClient getQueueClient(String queueName)
        public String getQueueServiceUrl()
        public QueueServiceVersion getServiceVersion()
    }
    @ServiceClientBuilder(serviceClients = { QueueServiceClient, QueueServiceAsyncClient })
    public final class QueueServiceClientBuilder implements TokenCredentialTrait<QueueServiceClientBuilder> , ConnectionStringTrait<QueueServiceClientBuilder> , AzureNamedKeyCredentialTrait<QueueServiceClientBuilder> , AzureSasCredentialTrait<QueueServiceClientBuilder> , HttpTrait<QueueServiceClientBuilder> , ConfigurationTrait<QueueServiceClientBuilder> , EndpointTrait<QueueServiceClientBuilder> {
        public QueueServiceClientBuilder()
        @Override public QueueServiceClientBuilder addPolicy(HttpPipelinePolicy pipelinePolicy)
        public QueueServiceClientBuilder audience(QueueAudience audience)
        @Override public QueueServiceClientBuilder clientOptions(ClientOptions clientOptions)
        @Override public QueueServiceClientBuilder configuration(Configuration configuration)
        public QueueServiceClientBuilder connectionString(String connectionString)
        public QueueServiceClientBuilder credential(StorageSharedKeyCredential credential)
        @Override public QueueServiceClientBuilder credential(AzureNamedKeyCredential credential)
        @Override public QueueServiceClientBuilder credential(TokenCredential credential)
        @Override public QueueServiceClientBuilder credential(AzureSasCredential credential)
        public static HttpLogOptions getDefaultHttpLogOptions()
        @Override public QueueServiceClientBuilder endpoint(String endpoint)
        @Override public QueueServiceClientBuilder httpClient(HttpClient httpClient)
        @Override public QueueServiceClientBuilder httpLogOptions(HttpLogOptions logOptions)
        public QueueServiceClientBuilder messageEncoding(QueueMessageEncoding messageEncoding)
        @Override public QueueServiceClientBuilder pipeline(HttpPipeline httpPipeline)
        public QueueServiceClientBuilder processMessageDecodingError(Consumer<QueueMessageDecodingError> processMessageDecodingErrorHandler)
        public QueueServiceClientBuilder processMessageDecodingErrorAsync(Function<QueueMessageDecodingError, Mono<Void>> processMessageDecodingErrorAsyncHandler)
        public QueueServiceClientBuilder retryOptions(RequestRetryOptions retryOptions)
        @Override public QueueServiceClientBuilder retryOptions(RetryOptions retryOptions)
        public QueueServiceClientBuilder sasToken(String sasToken)
        public QueueServiceClientBuilder serviceVersion(QueueServiceVersion version)
        public QueueServiceAsyncClient buildAsyncClient()
        public QueueServiceClient buildClient()
    }
    public enum QueueServiceVersion implements ServiceVersion {
        V2019_02_02("2019-02-02"),
        V2019_07_07("2019-07-07"),
        V2019_12_12("2019-12-12"),
        V2020_02_10("2020-02-10"),
        V2020_04_08("2020-04-08"),
        V2020_06_12("2020-06-12"),
        V2020_08_04("2020-08-04"),
        V2020_10_02("2020-10-02"),
        V2020_12_06("2020-12-06"),
        V2021_02_12("2021-02-12"),
        V2021_04_10("2021-04-10"),
        V2021_06_08("2021-06-08"),
        V2021_08_06("2021-08-06"),
        V2021_10_04("2021-10-04"),
        V2021_12_02("2021-12-02"),
        V2022_11_02("2022-11-02"),
        V2023_01_03("2023-01-03"),
        V2023_05_03("2023-05-03"),
        V2023_08_03("2023-08-03"),
        V2023_11_03("2023-11-03"),
        V2024_02_04("2024-02-04"),
        V2024_05_04("2024-05-04"),
        V2024_08_04("2024-08-04"),
        V2024_11_04("2024-11-04"),
        V2025_01_05("2025-01-05"),
        V2025_05_05("2025-05-05"),
        V2025_07_05("2025-07-05"),
        V2025_11_05("2025-11-05"),
        V2026_02_06("2026-02-06"),
        V2026_04_06("2026-04-06"),
        V2026_06_06("2026-06-06"),
        V2026_10_06("2026-10-06"),
        V2026_12_06("2026-12-06"),
        V2027_03_07("2027-03-07");
        public static QueueServiceVersion getLatest() // returns V2027_03_07
        @Override public String getVersion()
    }
}
package com.azure.storage.queue.models {
    @Fluent
    public final class GeoReplication implements XmlSerializable<GeoReplication> {
        @Generated public GeoReplication()
        @Generated public OffsetDateTime getLastSyncTime()
        @Generated public GeoReplication setLastSyncTime(OffsetDateTime lastSyncTime)
        @Generated public GeoReplicationStatus getStatus()
        @Generated public GeoReplication setStatus(GeoReplicationStatus status)
    }
    public final class GeoReplicationStatus extends ExpandableStringEnum<GeoReplicationStatus> {
        @Generated public static final GeoReplicationStatus LIVE = fromString("live");
        @Generated public static final GeoReplicationStatus BOOTSTRAP = fromString("bootstrap");
        @Generated public static final GeoReplicationStatus UNAVAILABLE = fromString("unavailable");
        @Deprecated @Generated public GeoReplicationStatus()
        @Generated public static GeoReplicationStatus fromString(String name)
        @Generated public static Collection<GeoReplicationStatus> values()
    }
    @Fluent
    public final class PeekedMessageItem implements XmlSerializable<PeekedMessageItem> {
        public PeekedMessageItem()
        public BinaryData getBody()
        public PeekedMessageItem setBody(BinaryData body)
        public long getDequeueCount()
        public PeekedMessageItem setDequeueCount(long dequeueCount)
        public OffsetDateTime getExpirationTime()
        public PeekedMessageItem setExpirationTime(OffsetDateTime expirationTime)
        public OffsetDateTime getInsertionTime()
        public PeekedMessageItem setInsertionTime(OffsetDateTime insertionTime)
        public String getMessageId()
        public PeekedMessageItem setMessageId(String messageId)
        @Deprecated public String getMessageText()
        @Deprecated public PeekedMessageItem setMessageText(String messageText)
    }
    @Fluent
    public final class QueueAccessPolicy implements XmlSerializable<QueueAccessPolicy> {
        @Generated public QueueAccessPolicy()
        @Generated public OffsetDateTime getExpiresOn()
        @Generated public QueueAccessPolicy setExpiresOn(OffsetDateTime expiresOn)
        @Generated public String getPermissions()
        @Generated public QueueAccessPolicy setPermissions(String permissions)
        @Generated public OffsetDateTime getStartsOn()
        @Generated public QueueAccessPolicy setStartsOn(OffsetDateTime startsOn)
    }
    @Fluent
    public final class QueueAnalyticsLogging implements XmlSerializable<QueueAnalyticsLogging> {
        @Generated public QueueAnalyticsLogging()
        @Generated public boolean isDelete()
        @Generated public QueueAnalyticsLogging setDelete(boolean delete)
        @Generated public boolean isRead()
        @Generated public QueueAnalyticsLogging setRead(boolean read)
        @Generated public QueueRetentionPolicy getRetentionPolicy()
        @Generated public QueueAnalyticsLogging setRetentionPolicy(QueueRetentionPolicy retentionPolicy)
        @Generated public String getVersion()
        @Generated public QueueAnalyticsLogging setVersion(String version)
        @Generated public boolean isWrite()
        @Generated public QueueAnalyticsLogging setWrite(boolean write)
    }
    public class QueueAudience extends ExpandableStringEnum<QueueAudience> {
        public static final QueueAudience AZURE_PUBLIC_CLOUD = fromString("https://storage.azure.com/");
        @Deprecated public QueueAudience()
        public static QueueAudience createQueueServiceAccountAudience(String storageAccountName)
        public static QueueAudience fromString(String audience)
        public static Collection<QueueAudience> values()
    }
    @Fluent
    public final class QueueCorsRule implements XmlSerializable<QueueCorsRule> {
        @Generated public QueueCorsRule()
        @Generated public String getAllowedHeaders()
        @Generated public QueueCorsRule setAllowedHeaders(String allowedHeaders)
        @Generated public String getAllowedMethods()
        @Generated public QueueCorsRule setAllowedMethods(String allowedMethods)
        @Generated public String getAllowedOrigins()
        @Generated public QueueCorsRule setAllowedOrigins(String allowedOrigins)
        @Generated public String getExposedHeaders()
        @Generated public QueueCorsRule setExposedHeaders(String exposedHeaders)
        @Generated public int getMaxAgeInSeconds()
        @Generated public QueueCorsRule setMaxAgeInSeconds(int maxAgeInSeconds)
    }
    public final class QueueErrorCode extends ExpandableStringEnum<QueueErrorCode> {
        @Generated public static final QueueErrorCode ACCOUNT_ALREADY_EXISTS = fromString("AccountAlreadyExists");
        @Generated public static final QueueErrorCode ACCOUNT_BEING_CREATED = fromString("AccountBeingCreated");
        @Generated public static final QueueErrorCode ACCOUNT_IS_DISABLED = fromString("AccountIsDisabled");
        @Generated public static final QueueErrorCode AUTHENTICATION_FAILED = fromString("AuthenticationFailed");
        @Generated public static final QueueErrorCode AUTHORIZATION_FAILURE = fromString("AuthorizationFailure");
        @Generated public static final QueueErrorCode CONDITION_HEADERS_NOT_SUPPORTED = fromString("ConditionHeadersNotSupported");
        @Generated public static final QueueErrorCode CONDITION_NOT_MET = fromString("ConditionNotMet");
        @Generated public static final QueueErrorCode EMPTY_METADATA_KEY = fromString("EmptyMetadataKey");
        @Generated public static final QueueErrorCode INSUFFICIENT_ACCOUNT_PERMISSIONS = fromString("InsufficientAccountPermissions");
        @Generated public static final QueueErrorCode INTERNAL_ERROR = fromString("InternalError");
        @Generated public static final QueueErrorCode INVALID_AUTHENTICATION_INFO = fromString("InvalidAuthenticationInfo");
        @Generated public static final QueueErrorCode INVALID_HEADER_VALUE = fromString("InvalidHeaderValue");
        @Generated public static final QueueErrorCode INVALID_HTTP_VERB = fromString("InvalidHttpVerb");
        @Generated public static final QueueErrorCode INVALID_INPUT = fromString("InvalidInput");
        @Generated public static final QueueErrorCode INVALID_MD5 = fromString("InvalidMd5");
        @Generated public static final QueueErrorCode INVALID_METADATA = fromString("InvalidMetadata");
        @Generated public static final QueueErrorCode INVALID_QUERY_PARAMETER_VALUE = fromString("InvalidQueryParameterValue");
        @Generated public static final QueueErrorCode INVALID_RANGE = fromString("InvalidRange");
        @Generated public static final QueueErrorCode INVALID_RESOURCE_NAME = fromString("InvalidResourceName");
        @Generated public static final QueueErrorCode INVALID_URI = fromString("InvalidUri");
        @Generated public static final QueueErrorCode INVALID_XML_DOCUMENT = fromString("InvalidXmlDocument");
        @Generated public static final QueueErrorCode INVALID_XML_NODE_VALUE = fromString("InvalidXmlNodeValue");
        @Generated public static final QueueErrorCode MD5MISMATCH = fromString("Md5Mismatch");
        @Generated public static final QueueErrorCode METADATA_TOO_LARGE = fromString("MetadataTooLarge");
        @Generated public static final QueueErrorCode MISSING_CONTENT_LENGTH_HEADER = fromString("MissingContentLengthHeader");
        @Generated public static final QueueErrorCode MISSING_REQUIRED_QUERY_PARAMETER = fromString("MissingRequiredQueryParameter");
        @Generated public static final QueueErrorCode MISSING_REQUIRED_HEADER = fromString("MissingRequiredHeader");
        @Generated public static final QueueErrorCode MISSING_REQUIRED_XML_NODE = fromString("MissingRequiredXmlNode");
        @Generated public static final QueueErrorCode MULTIPLE_CONDITION_HEADERS_NOT_SUPPORTED = fromString("MultipleConditionHeadersNotSupported");
        @Generated public static final QueueErrorCode OPERATION_TIMED_OUT = fromString("OperationTimedOut");
        @Generated public static final QueueErrorCode OUT_OF_RANGE_INPUT = fromString("OutOfRangeInput");
        @Generated public static final QueueErrorCode OUT_OF_RANGE_QUERY_PARAMETER_VALUE = fromString("OutOfRangeQueryParameterValue");
        @Generated public static final QueueErrorCode REQUEST_BODY_TOO_LARGE = fromString("RequestBodyTooLarge");
        @Generated public static final QueueErrorCode RESOURCE_TYPE_MISMATCH = fromString("ResourceTypeMismatch");
        @Generated public static final QueueErrorCode REQUEST_URL_FAILED_TO_PARSE = fromString("RequestUrlFailedToParse");
        @Generated public static final QueueErrorCode RESOURCE_ALREADY_EXISTS = fromString("ResourceAlreadyExists");
        @Generated public static final QueueErrorCode RESOURCE_NOT_FOUND = fromString("ResourceNotFound");
        @Generated public static final QueueErrorCode SERVER_BUSY = fromString("ServerBusy");
        @Generated public static final QueueErrorCode UNSUPPORTED_HEADER = fromString("UnsupportedHeader");
        @Generated public static final QueueErrorCode UNSUPPORTED_XML_NODE = fromString("UnsupportedXmlNode");
        @Generated public static final QueueErrorCode UNSUPPORTED_QUERY_PARAMETER = fromString("UnsupportedQueryParameter");
        @Generated public static final QueueErrorCode UNSUPPORTED_HTTP_VERB = fromString("UnsupportedHttpVerb");
        @Generated public static final QueueErrorCode INVALID_MARKER = fromString("InvalidMarker");
        @Generated public static final QueueErrorCode MESSAGE_NOT_FOUND = fromString("MessageNotFound");
        @Generated public static final QueueErrorCode MESSAGE_TOO_LARGE = fromString("MessageTooLarge");
        @Generated public static final QueueErrorCode POP_RECEIPT_MISMATCH = fromString("PopReceiptMismatch");
        @Generated public static final QueueErrorCode QUEUE_ALREADY_EXISTS = fromString("QueueAlreadyExists");
        @Generated public static final QueueErrorCode QUEUE_BEING_DELETED = fromString("QueueBeingDeleted");
        @Generated public static final QueueErrorCode QUEUE_DISABLED = fromString("QueueDisabled");
        @Generated public static final QueueErrorCode QUEUE_NOT_EMPTY = fromString("QueueNotEmpty");
        @Generated public static final QueueErrorCode QUEUE_NOT_FOUND = fromString("QueueNotFound");
        @Generated public static final QueueErrorCode AUTHORIZATION_SOURCE_IPMISMATCH = fromString("AuthorizationSourceIPMismatch");
        @Generated public static final QueueErrorCode AUTHORIZATION_PROTOCOL_MISMATCH = fromString("AuthorizationProtocolMismatch");
        @Generated public static final QueueErrorCode AUTHORIZATION_PERMISSION_MISMATCH = fromString("AuthorizationPermissionMismatch");
        @Generated public static final QueueErrorCode AUTHORIZATION_SERVICE_MISMATCH = fromString("AuthorizationServiceMismatch");
        @Generated public static final QueueErrorCode AUTHORIZATION_RESOURCE_TYPE_MISMATCH = fromString("AuthorizationResourceTypeMismatch");
        @Generated public static final QueueErrorCode FEATURE_VERSION_MISMATCH = fromString("FeatureVersionMismatch");
        @Deprecated @Generated public QueueErrorCode()
        @Generated public static QueueErrorCode fromString(String name)
        @Generated public static Collection<QueueErrorCode> values()
    }
    @Fluent
    public class QueueGetUserDelegationKeyOptions {
        public QueueGetUserDelegationKeyOptions(OffsetDateTime expiresOn)
        public String getDelegatedUserTenantId()
        public QueueGetUserDelegationKeyOptions setDelegatedUserTenantId(String delegatedUserTenantId)
        public OffsetDateTime getExpiresOn()
        public OffsetDateTime getStartsOn()
        public QueueGetUserDelegationKeyOptions setStartsOn(OffsetDateTime startsOn)
    }
    @Fluent
    public final class QueueItem implements XmlSerializable<QueueItem> {
        @Generated public QueueItem()
        @Generated public Map<String, String> getMetadata()
        @Generated public QueueItem setMetadata(Map<String, String> metadata)
        @Generated public String getName()
        @Generated public QueueItem setName(String name)
    }
    @Immutable
    public final class QueueMessageDecodingError {
        public QueueMessageDecodingError(QueueAsyncClient queueAsyncClient, QueueClient queueClient, QueueMessageItem queueMessageItem, PeekedMessageItem peekedMessageItem, Exception cause)
        public Exception getCause()
        public PeekedMessageItem getPeekedMessageItem()
        public QueueAsyncClient getQueueAsyncClient()
        public QueueClient getQueueClient()
        public QueueMessageItem getQueueMessageItem()
    }
    @Fluent
    public final class QueueMessageItem implements XmlSerializable<QueueMessageItem> {
        public QueueMessageItem()
        public BinaryData getBody()
        public QueueMessageItem setBody(BinaryData body)
        public long getDequeueCount()
        public QueueMessageItem setDequeueCount(long dequeueCount)
        public OffsetDateTime getExpirationTime()
        public QueueMessageItem setExpirationTime(OffsetDateTime expirationTime)
        public OffsetDateTime getInsertionTime()
        public QueueMessageItem setInsertionTime(OffsetDateTime insertionTime)
        public String getMessageId()
        public QueueMessageItem setMessageId(String messageId)
        @Deprecated public String getMessageText()
        @Deprecated public QueueMessageItem setMessageText(String messageText)
        public String getPopReceipt()
        public QueueMessageItem setPopReceipt(String popReceipt)
        public OffsetDateTime getTimeNextVisible()
        public QueueMessageItem setTimeNextVisible(OffsetDateTime timeNextVisible)
    }
    @Fluent
    public final class QueueMetrics implements XmlSerializable<QueueMetrics> {
        @Generated public QueueMetrics()
        @Generated public boolean isEnabled()
        @Generated public QueueMetrics setEnabled(boolean enabled)
        @Generated public Boolean isIncludeApis()
        @Generated public QueueMetrics setIncludeApis(Boolean includeApis)
        @Generated public QueueRetentionPolicy getRetentionPolicy()
        @Generated public QueueMetrics setRetentionPolicy(QueueRetentionPolicy retentionPolicy)
        @Generated public String getVersion()
        @Generated public QueueMetrics setVersion(String version)
    }
    @Immutable
    public final class QueueProperties {
        @Deprecated public QueueProperties(Map<String, String> metadata, int approximateMessagesCount)
        public QueueProperties(Map<String, String> metadata, long approximateMessagesCount)
        @Deprecated public int getApproximateMessagesCount()
        public long getApproximateMessagesCountLong()
        public Map<String, String> getMetadata()
    }
    @Fluent
    public final class QueueRetentionPolicy implements XmlSerializable<QueueRetentionPolicy> {
        @Generated public QueueRetentionPolicy()
        @Generated public Integer getDays()
        @Generated public QueueRetentionPolicy setDays(Integer days)
        @Generated public boolean isEnabled()
        @Generated public QueueRetentionPolicy setEnabled(boolean enabled)
    }
    @Fluent
    public final class QueueServiceProperties implements XmlSerializable<QueueServiceProperties> {
        @Generated public QueueServiceProperties()
        @Generated public QueueAnalyticsLogging getAnalyticsLogging()
        @Generated public QueueServiceProperties setAnalyticsLogging(QueueAnalyticsLogging analyticsLogging)
        @Generated public List<QueueCorsRule> getCors()
        @Generated public QueueServiceProperties setCors(List<QueueCorsRule> cors)
        @Generated public QueueMetrics getHourMetrics()
        @Generated public QueueServiceProperties setHourMetrics(QueueMetrics hourMetrics)
        @Generated public QueueMetrics getMinuteMetrics()
        @Generated public QueueServiceProperties setMinuteMetrics(QueueMetrics minuteMetrics)
    }
    @Fluent
    public final class QueueServiceStatistics implements XmlSerializable<QueueServiceStatistics> {
        @Generated public QueueServiceStatistics()
        @Generated public GeoReplication getGeoReplication()
        @Generated public QueueServiceStatistics setGeoReplication(GeoReplication geoReplication)
    }
    @Fluent
    public final class QueueSignedIdentifier implements XmlSerializable<QueueSignedIdentifier> {
        @Generated public QueueSignedIdentifier()
        @Generated public QueueAccessPolicy getAccessPolicy()
        @Generated public QueueSignedIdentifier setAccessPolicy(QueueAccessPolicy accessPolicy)
        @Generated public String getId()
        @Generated public QueueSignedIdentifier setId(String id)
    }
    public final class QueueStorageException extends HttpResponseException {
        public QueueStorageException(String message, HttpResponse response, Object value)
        public QueueErrorCode getErrorCode()
        public String getServiceMessage()
        public int getStatusCode()
    }
    @Fluent
    public final class QueuesSegmentOptions {
        public QueuesSegmentOptions()
        public boolean isIncludeMetadata()
        public QueuesSegmentOptions setIncludeMetadata(boolean includeMetadata)
        public Integer getMaxResultsPerPage()
        public QueuesSegmentOptions setMaxResultsPerPage(Integer maxResultsPerPage)
        public String getPrefix()
        public QueuesSegmentOptions setPrefix(String prefix)
    }
    @Fluent
    public final class SendMessageResult implements XmlSerializable<SendMessageResult> {
        @Generated public SendMessageResult()
        @Generated public OffsetDateTime getExpirationTime()
        @Generated public SendMessageResult setExpirationTime(OffsetDateTime expirationTime)
        @Generated public OffsetDateTime getInsertionTime()
        @Generated public SendMessageResult setInsertionTime(OffsetDateTime insertionTime)
        @Generated public String getMessageId()
        @Generated public SendMessageResult setMessageId(String messageId)
        @Generated public String getPopReceipt()
        @Generated public SendMessageResult setPopReceipt(String popReceipt)
        @Generated public OffsetDateTime getTimeNextVisible()
        @Generated public SendMessageResult setTimeNextVisible(OffsetDateTime timeNextVisible)
    }
    @Immutable
    public final class UpdateMessageResult {
        public UpdateMessageResult(String popReceipt, OffsetDateTime timeNextVisible)
        public String getPopReceipt()
        public OffsetDateTime getTimeNextVisible()
    }
    @Fluent
    public final class UserDelegationKey implements XmlSerializable<UserDelegationKey> {
        @Generated public UserDelegationKey()
        @Generated public String getSignedDelegatedUserTenantId()
        @Generated public UserDelegationKey setSignedDelegatedUserTenantId(String signedDelegatedUserTenantId)
        @Generated public OffsetDateTime getSignedExpiry()
        @Generated public UserDelegationKey setSignedExpiry(OffsetDateTime signedExpiry)
        @Generated public String getSignedObjectId()
        @Generated public UserDelegationKey setSignedObjectId(String signedObjectId)
        @Generated public String getSignedService()
        @Generated public UserDelegationKey setSignedService(String signedService)
        @Generated public OffsetDateTime getSignedStart()
        @Generated public UserDelegationKey setSignedStart(OffsetDateTime signedStart)
        @Generated public String getSignedTenantId()
        @Generated public UserDelegationKey setSignedTenantId(String signedTenantId)
        @Generated public String getSignedVersion()
        @Generated public UserDelegationKey setSignedVersion(String signedVersion)
        @Generated public String getValue()
        @Generated public UserDelegationKey setValue(String value)
    }
}
package com.azure.storage.queue.sas {
    public final class QueueSasPermission {
        public QueueSasPermission()
        public QueueSasPermission setAddPermission(boolean hasAddPermission)
        public boolean hasAddPermission()
        public boolean hasProcessPermission()
        public boolean hasReadPermission()
        public boolean hasUpdatePermission()
        public static QueueSasPermission parse(String permissionString)
        public QueueSasPermission setProcessPermission(boolean hasProcessPermission)
        public QueueSasPermission setReadPermission(boolean hasReadPermission)
        @Override public String toString()
        public QueueSasPermission setUpdatePermission(boolean hasUpdatePermission)
    }
    @Deprecated
    public final class QueueServiceSasQueryParameters extends BaseSasQueryParameters {
        @Deprecated public QueueServiceSasQueryParameters(Map<String, String[]> queryParametersMap, boolean removeSasParametersFromMap)
        @Deprecated public String encode()
        @Deprecated public String getIdentifier()
    }
    public final class QueueServiceSasSignatureValues {
        @Deprecated public QueueServiceSasSignatureValues()
        public QueueServiceSasSignatureValues(String identifier)
        public QueueServiceSasSignatureValues(OffsetDateTime expiryTime, QueueSasPermission permissions)
        public String getDelegatedUserObjectId()
        public QueueServiceSasSignatureValues setDelegatedUserObjectId(String delegatedUserObjectId)
        public OffsetDateTime getExpiryTime()
        public QueueServiceSasSignatureValues setExpiryTime(OffsetDateTime expiryTime)
        @Deprecated public QueueServiceSasQueryParameters generateSasQueryParameters(StorageSharedKeyCredential storageSharedKeyCredentials)
        @Deprecated public String getId()
        public String getIdentifier()
        public QueueServiceSasSignatureValues setIdentifier(String identifier)
        public String getPermissions()
        public QueueServiceSasSignatureValues setPermissions(QueueSasPermission permissions)
        public SasProtocol getProtocol()
        public QueueServiceSasSignatureValues setProtocol(SasProtocol protocol)
        @Deprecated public String getQueueName()
        @Deprecated public QueueServiceSasSignatureValues setQueueName(String queueName)
        public SasIpRange getSasIpRange()
        public QueueServiceSasSignatureValues setSasIpRange(SasIpRange sasIpRange)
        public OffsetDateTime getStartTime()
        public QueueServiceSasSignatureValues setStartTime(OffsetDateTime startTime)
        public String getVersion()
        @Deprecated public QueueServiceSasSignatureValues setVersion(String version)
    }
}
```
