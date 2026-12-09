```java
maven {
    parent : com.azure.v2:azure-client-sdk-parent:2.0.0-beta.2
    properties : com.azure.v2:azure-core:2.0.0-beta.1
    configuration {
        jacoco {
            min-line-coverage : 0.6
            min-branch-coverage : 0.6
        }
    }
    name : Microsoft Azure Java Core V2 Library
    description : This package contains core types for Azure Java V2 clients.
    dependencies {
        // compile scope
        io.clientcore:core 1.0.0-beta.12
    }
}
module com.azure.v2.core {
    requires transitive io.clientcore.core;
    exports com.azure.v2.core.credentials;
    exports com.azure.v2.core.http.pipeline;
    exports com.azure.v2.core.http.polling;
    exports com.azure.v2.core.models;
    exports com.azure.v2.core.traits;
}
package com.azure.v2.core.credentials {
    public final class AccessTokenCache {
        public AccessTokenCache(TokenCredential tokenCredential)
        public AccessToken getToken(TokenRequestContext tokenRequestContext, boolean refreshOnContextChange)
    }
    @Metadata(MetadataProperties.FLUENT)
    public final class AzureSasCredential {
        public AzureSasCredential(String signature)
        public AzureSasCredential(String signature, Function<String, String> signatureEncoder)
        public String getSignature()
        public AzureSasCredential update(String signature)
    }
    @FunctionalInterface
    public interface TokenCredential {
        AccessToken getToken(TokenRequestContext request)
    }
    @Metadata(MetadataProperties.FLUENT)
    public class TokenRequestContext {
        public TokenRequestContext()
        public TokenRequestContext addScopes(String... scopes)
        public boolean isCaeEnabled()
        public TokenRequestContext setCaeEnabled(boolean enableCae)
        public String getClaims()
        public TokenRequestContext setClaims(String claims)
        public boolean hasScope(String scope)
        public List<String> getScopes()
        public TokenRequestContext setScopes(List<String> scopes)
        public String getTenantId()
        public TokenRequestContext setTenantId(String tenantId)
    }
}
package com.azure.v2.core.http.pipeline {
    public final class AzureSasCredentialPolicy extends HttpCredentialPolicy {
        public AzureSasCredentialPolicy(AzureSasCredential credential)
        public AzureSasCredentialPolicy(AzureSasCredential credential, boolean requireHttps)
        @Override public Response<BinaryData> process(HttpRequest httpRequest, HttpPipelineNextPolicy next)
    }
    public class BearerTokenAuthenticationPolicy extends HttpCredentialPolicy {
        public BearerTokenAuthenticationPolicy(TokenCredential credential, String... scopes)
        protected void setAuthorizationHeader(HttpRequest request, TokenRequestContext tokenRequestContext)
        public void authorizeRequest(HttpRequest httpRequest)
        public boolean authorizeRequestOnChallenge(HttpRequest httpRequest, Response<?> response)
        @Override public Response<BinaryData> process(HttpRequest httpRequest, HttpPipelineNextPolicy next)
    }
}
package com.azure.v2.core.http.polling {
    public final class ChainedPollingStrategy<T, U> implements PollingStrategy<T, U> {
        public ChainedPollingStrategy(List<PollingStrategy<T, U>> strategies)
        @Override public T cancel(PollingContext<T> pollingContext, PollResponse<T> initialResponse)
        @Override public boolean canPoll(Response<T> initialResponse)
        @Override public PollResponse<T> onInitialResponse(Response<T> response, PollingContext<T> pollingContext, Type pollResponseType)
        @Override public PollResponse<T> poll(PollingContext<T> context, Type pollResponseType)
        @Override public U getResult(PollingContext<T> context, Type resultType)
    }
    public final class DefaultPollingStrategy<T, U> implements PollingStrategy<T, U> {
        public DefaultPollingStrategy(HttpPipeline httpPipeline)
        public DefaultPollingStrategy(PollingStrategyOptions pollingStrategyOptions)
        public DefaultPollingStrategy(HttpPipeline httpPipeline, JsonSerializer serializer)
        public DefaultPollingStrategy(HttpPipeline httpPipeline, JsonSerializer serializer, RequestContext requestContext)
        public DefaultPollingStrategy(HttpPipeline httpPipeline, String endpoint, JsonSerializer serializer, RequestContext requestContext)
        @Override public T cancel(PollingContext<T> pollingContext, PollResponse<T> initialResponse)
        @Override public boolean canPoll(Response<T> initialResponse)
        @Override public PollResponse<T> onInitialResponse(Response<T> response, PollingContext<T> pollingContext, Type pollResponseType)
        @Override public PollResponse<T> poll(PollingContext<T> pollingContext, Type pollResponseType)
        @Override public U getResult(PollingContext<T> pollingContext, Type resultType)
    }
    public class LocationPollingStrategy<T, U> implements PollingStrategy<T, U> {
        public LocationPollingStrategy(HttpPipeline httpPipeline)
        public LocationPollingStrategy(PollingStrategyOptions pollingStrategyOptions)
        public LocationPollingStrategy(HttpPipeline httpPipeline, ObjectSerializer serializer)
        public LocationPollingStrategy(HttpPipeline httpPipeline, ObjectSerializer serializer, RequestContext requestContext)
        public LocationPollingStrategy(HttpPipeline httpPipeline, String endpoint, ObjectSerializer serializer, RequestContext requestContext)
        @Override public boolean canPoll(Response<T> initialResponse)
        @Override public PollResponse<T> onInitialResponse(Response<T> response, PollingContext<T> pollingContext, Type pollResponseType)
        @Override public PollResponse<T> poll(PollingContext<T> pollingContext, Type pollResponseType)
        @Override public U getResult(PollingContext<T> pollingContext, Type resultType)
    }
    public final class LongRunningOperationStatus implements ExpandableEnum<String> {
        public static final LongRunningOperationStatus NOT_STARTED = fromString("NOT_STARTED", false);
        public static final LongRunningOperationStatus IN_PROGRESS = fromString("IN_PROGRESS", false);
        public static final LongRunningOperationStatus SUCCESSFULLY_COMPLETED = fromString("SUCCESSFULLY_COMPLETED", true);
        public static final LongRunningOperationStatus FAILED = fromString("FAILED", true);
        public static final LongRunningOperationStatus USER_CANCELLED = fromString("USER_CANCELLED", true);
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        public boolean isComplete()
        public static LongRunningOperationStatus fromString(String name, boolean isComplete)
        public String getValue()
    }
    public class OperationResourcePollingStrategy<T, U> implements PollingStrategy<T, U> {
        public OperationResourcePollingStrategy(HttpPipeline httpPipeline)
        public OperationResourcePollingStrategy(HttpHeaderName operationLocationHeaderName, PollingStrategyOptions pollingStrategyOptions)
        public OperationResourcePollingStrategy(HttpPipeline httpPipeline, ObjectSerializer serializer, String operationLocationHeaderName)
        public OperationResourcePollingStrategy(HttpPipeline httpPipeline, ObjectSerializer serializer, String operationLocationHeaderName, RequestContext requestContext)
        public OperationResourcePollingStrategy(HttpPipeline httpPipeline, String endpoint, ObjectSerializer serializer, String operationLocationHeaderName, RequestContext requestContext)
        @Override public boolean canPoll(Response<T> initialResponse)
        @Override public PollResponse<T> onInitialResponse(Response<T> response, PollingContext<T> pollingContext, Type pollResponseType)
        @Override public PollResponse<T> poll(PollingContext<T> pollingContext, Type pollResponseType)
        @Override public U getResult(PollingContext<T> pollingContext, Type resultType)
    }
    public final class PollResponse<T> {
        public PollResponse(LongRunningOperationStatus status, T value)
        public PollResponse(LongRunningOperationStatus status, T value, Duration retryAfter)
        public Duration getRetryAfter()
        public LongRunningOperationStatus getStatus()
        public T getValue()
    }
    public interface Poller<T, U> {
        void cancelOperation()
        static <T, U> Poller<T, U> createPoller(Duration pollInterval, Supplier<Response<T>> initialOperation, PollingStrategy<T, U> strategy, Type pollResponseType, Type resultType)
        static <T, U> Poller<T, U> createPoller(Duration pollInterval, Function<PollingContext<T>, PollResponse<T>> syncActivationOperation, Function<PollingContext<T>, PollResponse<T>> pollOperation, BiFunction<PollingContext<T>, PollResponse<T>, T> cancelOperation, Function<PollingContext<T>, U> fetchResultOperation)
        static <T, U> Poller<T, U> createPoller(Duration pollInterval, Function<PollingContext<T>, PollResponse<T>> syncActivationOperation, Function<PollingContext<T>, PollResponse<T>> pollOperation, BiFunction<PollingContext<T>, PollResponse<T>, T> cancelOperation, Function<PollingContext<T>, U> fetchResultOperation, ScheduledExecutorService executor)
        U getFinalResult()
        U getFinalResult(Duration timeout)
        PollResponse<T> poll()
        Poller<T, U> setPollInterval(Duration pollInterval)
        PollResponse<T> waitForCompletion()
        PollResponse<T> waitForCompletion(Duration timeout)
        PollResponse<T> waitUntil(LongRunningOperationStatus statusToWaitFor)
        PollResponse<T> waitUntil(Duration timeout, LongRunningOperationStatus statusToWaitFor)
    }
    public final class PollingContext<T> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        public PollResponse<T> getActivationResponse()
        public String getData(String name)
        public PollingContext<T> setData(String name, String value)
        public PollResponse<T> getLatestResponse()
        public void setLatestResponse(PollResponse<T> latestResponse)
    }
    public interface PollingStrategy<T, U> {
        default T cancel(PollingContext<T> pollingContext, PollResponse<T> initialResponse)
        boolean canPoll(Response<T> initialResponse)
        PollResponse<T> onInitialResponse(Response<T> response, PollingContext<T> pollingContext, Type pollResponseType)
        PollResponse<T> poll(PollingContext<T> pollingContext, Type pollResponseType)
        U getResult(PollingContext<T> pollingContext, Type resultType)
    }
    @Metadata(MetadataProperties.FLUENT)
    public final class PollingStrategyOptions {
        public PollingStrategyOptions(HttpPipeline httpPipeline)
        public String getEndpoint()
        public PollingStrategyOptions setEndpoint(String endpoint)
        public HttpPipeline getHttpPipeline()
        public RequestContext getRequestContext()
        public PollingStrategyOptions setRequestContext(RequestContext context)
        public ObjectSerializer getSerializer()
        public PollingStrategyOptions setSerializer(ObjectSerializer serializer)
        public String getServiceVersion()
        public PollingStrategyOptions setServiceVersion(String serviceVersion)
    }
    public class StatusCheckPollingStrategy<T, U> implements PollingStrategy<T, U> {
        public StatusCheckPollingStrategy()
        public StatusCheckPollingStrategy(ObjectSerializer serializer)
        @Override public boolean canPoll(Response<T> initialResponse)
        @Override public PollResponse<T> onInitialResponse(Response<T> response, PollingContext<T> pollingContext, Type pollResponseType)
        @Override public PollResponse<T> poll(PollingContext<T> context, Type pollResponseType)
        @Override public U getResult(PollingContext<T> pollingContext, Type resultType)
    }
}
package com.azure.v2.core.models {
    @Metadata(MetadataProperties.IMMUTABLE)
    public final class AzureCloud implements ExpandableEnum<String> {
        public static final AzureCloud AZURE_PUBLIC_CLOUD = fromString("AZURE_PUBLIC_CLOUD");
        public static final AzureCloud AZURE_CHINA_CLOUD = fromString("AZURE_CHINA_CLOUD");
        public static final AzureCloud AZURE_US_GOVERNMENT_CLOUD = fromString("AZURE_US_GOVERNMENT");
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        public static AzureCloud fromString(String cloudName)
        @Override public String toString()
        @Override public String getValue()
    }
    @Metadata(MetadataProperties.FLUENT)
    public final class AzureResponseError implements JsonSerializable<AzureResponseError> {
        public AzureResponseError(String code, String message)
        public String getCode()
        public String getMessage()
    }
}
package com.azure.v2.core.traits {
    public interface AzureSasCredentialTrait<T extends AzureSasCredentialTrait<T>> {
        T credential(AzureSasCredential credential)
    }
    public interface ConnectionStringTrait<T extends ConnectionStringTrait<T>> {
        T connectionString(String connectionString)
    }
    public interface TokenCredentialTrait<T extends TokenCredentialTrait<T>> {
        T credential(TokenCredential credential)
    }
}
```
