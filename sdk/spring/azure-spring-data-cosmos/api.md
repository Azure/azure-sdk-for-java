```java
maven {
    parent : com.azure:azure-client-sdk-parent:1.7.0
    properties : com.azure:azure-spring-data-cosmos:7.6.0
    configuration {
        jacoco {
            min-line-coverage : 0.18
            min-branch-coverage : 0.17
        }
    }
    name : Spring Data for Azure Cosmos DB SQL API
    description : Spring Data for Azure Cosmos DB SQL API
    dependencies {
        // compile scope
        org.springframework:spring-core 7.1.0
        org.springframework:spring-web 7.1.0
        org.springframework:spring-beans 7.1.0
        org.springframework:spring-context 7.1.0
        org.springframework:spring-tx 7.1.0
        org.springframework.data:spring-data-commons 4.2.0
        org.springframework:spring-expression 7.1.0
        org.springframework.boot:spring-boot-persistence 4.2.0
        org.springframework.boot:spring-boot-data-commons 4.2.0
        com.azure:azure-cosmos 4.83.0
        com.fasterxml.jackson.module:jackson-module-parameter-names 2.21.8
        com.fasterxml.jackson.datatype:jackson-datatype-jdk8 2.21.8
        com.fasterxml.jackson.core:jackson-annotations 2.21
        org.javatuples:javatuples 1.2
        javax.annotation:javax.annotation-api 1.3.2
        org.apache.commons:commons-lang3 3.21.0
        org.slf4j:slf4j-api 2.0.20
        // provided scope
        com.google.code.findbugs:jsr305 3.0.2
    }
}
module com.azure.spring.data.cosmos {
    requires transitive com.azure.cosmos;
    requires com.fasterxml.jackson.datatype.jdk8;
    requires com.fasterxml.jackson.module.paramnames;
    requires java.desktop;
    requires org.apache.commons.lang3;
    requires org.slf4j;
    requires spring.beans;
    requires spring.context;
    requires spring.core;
    requires spring.data.commons;
    requires spring.boot.data.commons;
    requires spring.expression;
    requires spring.tx;
    requires spring.web;
    exports com.azure.spring.data.cosmos;
    exports com.azure.spring.data.cosmos.common;
    exports com.azure.spring.data.cosmos.config;
    exports com.azure.spring.data.cosmos.core.convert;
    exports com.azure.spring.data.cosmos.core;
    exports com.azure.spring.data.cosmos.core.mapping;
    exports com.azure.spring.data.cosmos.exception;
    exports com.azure.spring.data.cosmos.repository;
    exports com.azure.spring.data.cosmos.repository.config;
    exports com.azure.spring.data.cosmos.repository.support;
    opens com.azure.spring.data.cosmos.config to spring.core;
    opens com.azure.spring.data.cosmos.core.mapping to spring.core;
    opens com.azure.spring.data.cosmos.repository.support to spring.beans;
}
package com.azure.spring.data.cosmos {
    public final class Constants {
        public static final String DEFAULT_CONTAINER_NAME = "";
        public static final boolean DEFAULT_INDEXING_POLICY_OVERWRITE_POLICY = false;
        public static final boolean DEFAULT_INDEXING_POLICY_AUTOMATIC = true;
        public static final IndexingMode DEFAULT_INDEXING_POLICY_MODE = IndexingMode.CONSISTENT;
        public static final String DEFAULT_REPOSITORY_IMPLEMENT_POSTFIX = "Impl";
        public static final int DEFAULT_TIME_TO_LIVE = -1 ;
        public static final boolean DEFAULT_AUTO_CREATE_CONTAINER = true;
        public static final boolean DEFAULT_AUTO_SCALE = false;
        public static final String ID_PROPERTY_NAME = "id";
        public static final String ETAG_PROPERTY_DEFAULT_NAME = "_etag";
        public static final String COSMOS_MODULE_NAME = "cosmos";
        public static final String COSMOS_MODULE_PREFIX = "cosmos";
        public static final String USER_AGENT_SUFFIX = AZURE_SPRING_DATA_COSMOS + "/";
        public static final String OBJECT_MAPPER_BEAN_NAME = "cosmosObjectMapper";
        public static final String AUDITING_HANDLER_BEAN_NAME = "cosmosAuditingHandler";
        public static final String ISO_8601_COMPATIBLE_DATE_PATTERN = "yyyy-MM-dd'T'HH:mm:ss:SSSXXX";
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
    }
    public class CosmosFactory {
        protected String databaseName ;
        public CosmosFactory(CosmosAsyncClient cosmosAsyncClient, String databaseName)
        public CosmosAsyncClient getCosmosAsyncClient()
        public static CosmosAsyncClient createCosmosAsyncClient(CosmosClientBuilder cosmosClientBuilder)
        public String getDatabaseName()
        public String overrideContainerName()
    }
}
package com.azure.spring.data.cosmos.common {
    public class CosmosUtils {
        public CosmosUtils()
        public static void fillAndProcessCosmosExceptionDiagnostics(ResponseDiagnosticsProcessor responseDiagnosticsProcessor, CosmosException cosmosException)
        public static <T> void fillAndProcessResponseDiagnostics(ResponseDiagnosticsProcessor responseDiagnosticsProcessor, CosmosDiagnostics cosmosDiagnostics, FeedResponse<T> feedResponse)
        public static String getStringIDValue(Object idValue)
    }
    public class ExpressionResolver {
        public ExpressionResolver(BeanFactory beanFactory)
        public static String resolveExpression(String expression)
    }
    public final class MacAddress {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        public static String getHashMac()
    }
    public final class Memoizer<I, O> {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        public static <I, O> Function<I, O> memoize(Function<I, O> function)
    }
    public final class PropertyLoader {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        public static String getProjectVersion()
    }
}
package com.azure.spring.data.cosmos.config {
    @Configuration
    public abstract class AbstractCosmosConfiguration extends CosmosConfigurationSupport {
        public AbstractCosmosConfiguration()
        @Bean public CosmosAsyncClient cosmosAsyncClient(CosmosClientBuilder cosmosClientBuilder)
        @Bean public CosmosConfig cosmosConfig()
        @Bean public CosmosFactory cosmosFactory(CosmosAsyncClient cosmosAsyncClient)
        @Bean public CosmosTemplate cosmosTemplate(CosmosFactory cosmosFactory, CosmosConfig cosmosConfig, MappingCosmosConverter mappingCosmosConverter)
        @Bean public MappingCosmosConverter mappingCosmosConverter(CosmosMappingContext cosmosMappingContext)
        @Bean public ReactiveCosmosTemplate reactiveCosmosTemplate(CosmosFactory cosmosFactory, CosmosConfig cosmosConfig, MappingCosmosConverter mappingCosmosConverter)
    }
    public class CosmosConfig {
        @ConstructorProperties public CosmosConfig(ResponseDiagnosticsProcessor responseDiagnosticsProcessor, boolean queryMetricsEnabled)
        @ConstructorProperties public CosmosConfig(ResponseDiagnosticsProcessor responseDiagnosticsProcessor, DatabaseThroughputConfig databaseThroughputConfig, boolean queryMetricsEnabled)
        public DatabaseThroughputConfig getDatabaseThroughputConfig()
        public boolean isIndexMetricsEnabled()
        public int getMaxBufferedItemCount()
        public int getMaxDegreeOfParallelism()
        public boolean isQueryMetricsEnabled()
        public int getResponseContinuationTokenLimitInKb()
        public ResponseDiagnosticsProcessor getResponseDiagnosticsProcessor()
        public static CosmosConfigBuilder builder()
        public static class CosmosConfigBuilder {
            // This class does not have any public constructors, and is not able to be instantiated using 'new'.
            public CosmosConfigBuilder enableDatabaseThroughput(boolean autoscale, int requestUnits)
            public CosmosConfigBuilder enableIndexMetrics(boolean indexMetricsEnabled)
            public CosmosConfigBuilder enableQueryMetrics(boolean queryMetricsEnabled)
            public CosmosConfigBuilder maxBufferedItemCount(int maxBufferedItemCount)
            public CosmosConfigBuilder maxDegreeOfParallelism(int maxDegreeOfParallelism)
            public CosmosConfigBuilder responseContinuationTokenLimitInKb(int responseContinuationTokenLimitInKb)
            public CosmosConfigBuilder responseDiagnosticsProcessor(ResponseDiagnosticsProcessor responseDiagnosticsProcessor)
            @Override public String toString()
            public CosmosConfig build()
        }
    }
    public abstract class CosmosConfigurationSupport {
        public CosmosConfigurationSupport()
        @Bean public CosmosMappingContext cosmosMappingContext() throws ClassNotFoundException
        protected abstract String getDatabaseName()
        @Bean public ExpressionResolver expressionResolver(BeanFactory beanFactory)
        protected Set<Class<?>> getInitialEntitySet() throws ClassNotFoundException
        protected Collection<String> getMappingBasePackages()
        protected Set<Class<?>> scanForEntities(String basePackage) throws ClassNotFoundException
    }
    public class DatabaseThroughputConfig {
        public DatabaseThroughputConfig(boolean autoScale, int requestUnits)
        public boolean isAutoScale()
        public int getRequestUnits()
        @Override public String toString()
    }
}
package com.azure.spring.data.cosmos.core {
    public interface CosmosOperations {
        String getContainerName(Class<?> domainType)
        CosmosContainerProperties getContainerProperties(String containerName)
        MappingCosmosConverter getConverter()
        long count(String containerName)
        <T> long count(CosmosQuery query, String containerName)
        <T> long count(SqlQuerySpec querySpec, String containerName)
        CosmosContainerProperties createContainerIfNotExists(CosmosEntityInformation<?, ?> information)
        <T> Iterable<T> delete(CosmosQuery query, Class<T> domainType, String containerName)
        void deleteAll(String containerName, Class<?> domainType)
        void deleteById(String containerName, Object id, PartitionKey partitionKey)
        void deleteContainer(String containerName)
        <S extends T, T> void deleteEntities(CosmosEntityInformation<T, ?> information, Iterable<S> entities)
        <T> void deleteEntity(String containerName, T entity)
        <T> Boolean exists(CosmosQuery query, Class<T> domainType, String containerName)
        <T> Iterable<T> find(CosmosQuery query, Class<T> domainType, String containerName)
        <T> Iterable<T> findAll(Class<T> domainType)
        <T> Iterable<T> findAll(String containerName, Class<T> domainType)
        <T> Iterable<T> findAll(PartitionKey partitionKey, Class<T> domainType)
        <T> Page<T> findAll(Pageable pageable, Class<T> domainType, String containerName)
        <T> T findById(Object id, Class<T> domainType)
        <T> T findById(String containerName, Object id, Class<T> domainType)
        <T> T findById(Object id, Class<T> domainType, PartitionKey partitionKey)
        <T, ID> Iterable<T> findByIds(Iterable<ID> ids, Class<T> domainType, String containerName)
        <T> T insert(T objectToSave, PartitionKey partitionKey)
        <T> T insert(String containerName, T objectToSave)
        <T> T insert(String containerName, T objectToSave, PartitionKey partitionKey)
        <S extends T, T> Iterable<S> insertAll(CosmosEntityInformation<T, ?> information, Iterable<S> entities)
        <T> Page<T> paginationQuery(CosmosQuery query, Class<T> domainType, String containerName)
        <T> T patch(Object id, PartitionKey partitionKey, Class<T> domainType, CosmosPatchOperations patchOperations)
        <T> T patch(Object id, PartitionKey partitionKey, Class<T> domainType, CosmosPatchOperations patchOperations, CosmosPatchItemRequestOptions options)
        CosmosContainerProperties replaceContainerProperties(String containerName, CosmosContainerProperties properties)
        <T> Page<T> runPaginationQuery(SqlQuerySpec querySpec, Pageable pageable, Class<?> domainType, Class<T> returnType)
        <T> Iterable<T> runQuery(SqlQuerySpec querySpec, Class<?> domainType, Class<T> returnType)
        <T> Iterable<T> runQuery(SqlQuerySpec querySpec, Sort sort, Class<?> domainType, Class<T> returnType)
        <T> Slice<T> runSliceQuery(SqlQuerySpec querySpec, Pageable pageable, Class<?> domainType, Class<T> returnType)
        <T> Slice<T> sliceQuery(CosmosQuery query, Class<T> domainType, String containerName)
        long sum(SqlQuerySpec querySpec, String containerName)
        <T> void upsert(T object)
        <T> void upsert(String containerName, T object)
        <T> T upsertAndReturnEntity(String containerName, T object)
    }
    public class CosmosTemplate implements CosmosOperations , ApplicationContextAware {
        public CosmosTemplate(CosmosFactory cosmosFactory, CosmosConfig cosmosConfig, MappingCosmosConverter mappingCosmosConverter)
        public CosmosTemplate(CosmosAsyncClient client, String databaseName, CosmosConfig cosmosConfig, MappingCosmosConverter mappingCosmosConverter)
        public CosmosTemplate(CosmosFactory cosmosFactory, CosmosConfig cosmosConfig, MappingCosmosConverter mappingCosmosConverter, IsNewAwareAuditingHandler cosmosAuditingHandler)
        public CosmosTemplate(CosmosAsyncClient client, String databaseName, CosmosConfig cosmosConfig, MappingCosmosConverter mappingCosmosConverter, IsNewAwareAuditingHandler cosmosAuditingHandler)
        public void setApplicationContext(ApplicationContext applicationContext) throws BeansException
        public boolean containerExists(String containerName)
        @Override public String getContainerName(Class<?> domainType)
        public String getContainerNameOverride(String containerName)
        @Override public CosmosContainerProperties getContainerProperties(String containerName)
        @Override public MappingCosmosConverter getConverter()
        @Override public long count(String containerName)
        @Override public <T> long count(CosmosQuery query, String containerName)
        @Override public <T> long count(SqlQuerySpec querySpec, String containerName)
        @Override public CosmosContainerProperties createContainerIfNotExists(CosmosEntityInformation<?, ?> information)
        @Override public <T> Iterable<T> delete(CosmosQuery query, Class<T> domainType, String containerName)
        public void deleteAll(String containerName, Class<?> domainType)
        public void deleteById(String containerName, Object id, PartitionKey partitionKey)
        @Override public void deleteContainer(String containerName)
        @Override public <S extends T, T> void deleteEntities(CosmosEntityInformation<T, ?> information, Iterable<S> entities)
        @Override public <T> void deleteEntity(String containerName, T entity)
        public <T> Boolean exists(CosmosQuery query, Class<T> domainType, String containerName)
        public <T> Iterable<T> find(CosmosQuery query, Class<T> domainType, String containerName)
        public <T> Iterable<T> findAll(Class<T> domainType)
        public <T> Iterable<T> findAll(String containerName, Class<T> domainType)
        @Override public <T> Iterable<T> findAll(PartitionKey partitionKey, Class<T> domainType)
        @Override public <T> Page<T> findAll(Pageable pageable, Class<T> domainType, String containerName)
        public <T> T findById(Object id, Class<T> domainType)
        @Override public <T> T findById(Object id, Class<T> domainType, PartitionKey partitionKey)
        public <T> T findById(String containerName, Object id, Class<T> domainType)
        @Override public <T, ID> Iterable<T> findByIds(Iterable<ID> ids, Class<T> domainType, String containerName)
        public <T> T insert(T objectToSave, PartitionKey partitionKey)
        @Override public <T> T insert(String containerName, T objectToSave)
        public <T> T insert(String containerName, T objectToSave, PartitionKey partitionKey)
        public <S extends T, T> Iterable<S> insertAll(CosmosEntityInformation<T, ?> information, Iterable<S> entities)
        @Override public <T> Page<T> paginationQuery(CosmosQuery query, Class<T> domainType, String containerName)
        @Override public <T> T patch(Object id, PartitionKey partitionKey, Class<T> domainType, CosmosPatchOperations patchOperations)
        public <T> T patch(Object id, PartitionKey partitionKey, Class<T> domainType, CosmosPatchOperations patchOperations, CosmosPatchItemRequestOptions options)
        @Override public CosmosContainerProperties replaceContainerProperties(String containerName, CosmosContainerProperties properties)
        @Override public <T> Page<T> runPaginationQuery(SqlQuerySpec querySpec, Pageable pageable, Class<?> domainType, Class<T> returnType)
        @Override public <T> Iterable<T> runQuery(SqlQuerySpec querySpec, Class<?> domainType, Class<T> returnType)
        @Override public <T> Iterable<T> runQuery(SqlQuerySpec querySpec, Sort sort, Class<?> domainType, Class<T> returnType)
        @Override public <T> Slice<T> runSliceQuery(SqlQuerySpec querySpec, Pageable pageable, Class<?> domainType, Class<T> returnType)
        @Override public <T> Slice<T> sliceQuery(CosmosQuery query, Class<T> domainType, String containerName)
        @Override public long sum(SqlQuerySpec querySpec, String containerName)
        public <T> void upsert(T object)
        public <T> void upsert(String containerName, T object)
        public <T> T upsertAndReturnEntity(String containerName, T object)
    }
    public interface ReactiveCosmosOperations {
        String getContainerName(Class<?> domainType)
        Mono<CosmosContainerProperties> getContainerProperties(String containerName)
        MappingCosmosConverter getConverter()
        Mono<Long> count(String containerName)
        Mono<Long> count(CosmosQuery query, String containerName)
        Mono<Long> count(SqlQuerySpec querySpec, String containerName)
        Mono<CosmosContainerResponse> createContainerIfNotExists(CosmosEntityInformation<?, ?> information)
        <T> Flux<T> delete(CosmosQuery query, Class<T> domainType, String containerName)
        Mono<Void> deleteAll(String containerName, Class<?> domainType)
        Mono<Void> deleteById(String containerName, Object id, PartitionKey partitionKey)
        void deleteContainer(String containerName)
        <S extends T, T> Mono<Void> deleteEntities(CosmosEntityInformation<T, ?> entityInformation, Iterable<S> entities)
        <S extends T, T> Mono<Void> deleteEntities(CosmosEntityInformation<T, ?> entityInformation, Flux<S> entities)
        <T> Mono<Void> deleteEntity(String containerName, T entity)
        Mono<Boolean> exists(CosmosQuery query, Class<?> domainType, String containerName)
        Mono<Boolean> existsById(Object id, Class<?> domainType, String containerName)
        <T> Flux<T> find(CosmosQuery query, Class<T> domainType, String containerName)
        <T> Flux<T> findAll(Class<T> domainType)
        <T> Flux<T> findAll(String containerName, Class<T> domainType)
        <T> Flux<T> findAll(PartitionKey partitionKey, Class<T> domainType)
        <T> Mono<T> findById(Object id, Class<T> domainType)
        <T> Mono<T> findById(String containerName, Object id, Class<T> domainType)
        <T> Mono<T> findById(Object id, Class<T> domainType, PartitionKey partitionKey)
        <T> Mono<T> insert(T objectToSave, PartitionKey partitionKey)
        <T> Mono<T> insert(String containerName, T objectToSave)
        <T> Mono<T> insert(String containerName, T objectToSave, PartitionKey partitionKey)
        <S extends T, T> Flux<S> insertAll(CosmosEntityInformation<T, ?> entityInformation, Iterable<S> entities)
        <S extends T, T> Flux<S> insertAll(CosmosEntityInformation<T, ?> entityInformation, Flux<S> entities)
        <T> Mono<T> patch(Object id, PartitionKey partitionKey, Class<T> domainType, CosmosPatchOperations patchOperations)
        <T> Mono<T> patch(Object id, PartitionKey partitionKey, Class<T> domainType, CosmosPatchOperations patchOperations, CosmosPatchItemRequestOptions options)
        Mono<CosmosContainerProperties> replaceContainerProperties(String containerName, CosmosContainerProperties properties)
        <T> Flux<T> runQuery(SqlQuerySpec querySpec, Class<?> domainType, Class<T> returnType)
        <T> Flux<T> runQuery(SqlQuerySpec querySpec, Sort sort, Class<?> domainType, Class<T> returnType)
        Mono<Long> sum(SqlQuerySpec querySpec, String containerName)
        <T> Mono<T> upsert(T object)
        <T> Mono<T> upsert(String containerName, T object)
    }
    public class ReactiveCosmosTemplate implements ReactiveCosmosOperations , ApplicationContextAware {
        public ReactiveCosmosTemplate(CosmosFactory cosmosFactory, CosmosConfig cosmosConfig, MappingCosmosConverter mappingCosmosConverter)
        public ReactiveCosmosTemplate(CosmosAsyncClient client, String databaseName, CosmosConfig cosmosConfig, MappingCosmosConverter mappingCosmosConverter)
        public ReactiveCosmosTemplate(CosmosFactory cosmosFactory, CosmosConfig cosmosConfig, MappingCosmosConverter mappingCosmosConverter, IsNewAwareAuditingHandler cosmosAuditingHandler)
        public ReactiveCosmosTemplate(CosmosAsyncClient client, String databaseName, CosmosConfig cosmosConfig, MappingCosmosConverter mappingCosmosConverter, IsNewAwareAuditingHandler cosmosAuditingHandler)
        public void setApplicationContext(ApplicationContext applicationContext) throws BeansException
        @Override public String getContainerName(Class<?> domainType)
        public String getContainerNameOverride(String containerName)
        @Override public Mono<CosmosContainerProperties> getContainerProperties(String containerName)
        @Override public MappingCosmosConverter getConverter()
        @Override public Mono<Long> count(String containerName)
        @Override public Mono<Long> count(CosmosQuery query, String containerName)
        @Override public Mono<Long> count(SqlQuerySpec querySpec, String containerName)
        @Override public Mono<CosmosContainerResponse> createContainerIfNotExists(CosmosEntityInformation<?, ?> information)
        @Override public <T> Flux<T> delete(CosmosQuery query, Class<T> domainType, String containerName)
        @Override public Mono<Void> deleteAll(String containerName, Class<?> domainType)
        @Override public Mono<Void> deleteById(String containerName, Object id, PartitionKey partitionKey)
        @Override public void deleteContainer(String containerName)
        public <S extends T, T> Mono<Void> deleteEntities(CosmosEntityInformation<T, ?> entityInformation, Iterable<S> entities)
        public <S extends T, T> Mono<Void> deleteEntities(CosmosEntityInformation<T, ?> entityInformation, Flux<S> entities)
        public <T> Mono<Void> deleteEntity(String containerName, T entity)
        @Override public Mono<Boolean> exists(CosmosQuery query, Class<?> domainType, String containerName)
        public Mono<Boolean> existsById(Object id, Class<?> domainType, String containerName)
        @Override public <T> Flux<T> find(CosmosQuery query, Class<T> domainType, String containerName)
        @Override public <T> Flux<T> findAll(Class<T> domainType)
        @Override public <T> Flux<T> findAll(String containerName, Class<T> domainType)
        @Override public <T> Flux<T> findAll(PartitionKey partitionKey, Class<T> domainType)
        @Override public <T> Mono<T> findById(Object id, Class<T> domainType)
        @Override public <T> Mono<T> findById(String containerName, Object id, Class<T> domainType)
        @Override public <T> Mono<T> findById(Object id, Class<T> domainType, PartitionKey partitionKey)
        public <T> Mono<T> insert(T objectToSave)
        public <T> Mono<T> insert(T objectToSave, PartitionKey partitionKey)
        @Override public <T> Mono<T> insert(String containerName, T objectToSave)
        public <T> Mono<T> insert(String containerName, T objectToSave, PartitionKey partitionKey)
        public <S extends T, T> Flux<S> insertAll(CosmosEntityInformation<T, ?> entityInformation, Iterable<S> entities)
        public <S extends T, T> Flux<S> insertAll(CosmosEntityInformation<T, ?> entityInformation, Flux<S> entities)
        @Override public <T> Mono<T> patch(Object id, PartitionKey partitionKey, Class<T> domainType, CosmosPatchOperations patchOperations)
        public <T> Mono<T> patch(Object id, PartitionKey partitionKey, Class<T> domainType, CosmosPatchOperations patchOperations, CosmosPatchItemRequestOptions options)
        @Override public Mono<CosmosContainerProperties> replaceContainerProperties(String containerName, CosmosContainerProperties properties)
        @Override public <T> Flux<T> runQuery(SqlQuerySpec querySpec, Class<?> domainType, Class<T> returnType)
        @Override public <T> Flux<T> runQuery(SqlQuerySpec querySpec, Sort sort, Class<?> domainType, Class<T> returnType)
        @Override public Mono<Long> sum(SqlQuerySpec querySpec, String containerName)
        @Override public <T> Mono<T> upsert(T object)
        @Override public <T> Mono<T> upsert(String containerName, T object)
    }
    public class ResponseDiagnostics {
        public ResponseDiagnostics(CosmosDiagnostics cosmosDiagnostics, CosmosResponseStatistics cosmosResponseStatistics)
        public CosmosDiagnostics getCosmosDiagnostics()
        public CosmosResponseStatistics getCosmosResponseStatistics()
        @Override public String toString()
        public static class CosmosResponseStatistics {
            public <T> CosmosResponseStatistics(FeedResponse<T> feedResponse)
            public String getActivityId()
            public double getRequestCharge()
            @Override public String toString()
        }
    }
    public interface ResponseDiagnosticsProcessor {
        void processResponseDiagnostics(ResponseDiagnostics responseDiagnostics)
    }
}
package com.azure.spring.data.cosmos.core.convert {
    public class MappingCosmosConverter implements EntityConverter<CosmosPersistentEntity<?>, CosmosPersistentProperty, Object, JsonNode> , ApplicationContextAware {
        protected final MappingContext<? extends CosmosPersistentEntity<?>, CosmosPersistentProperty> mappingContext ;
        protected GenericConversionService conversionService ;
        public MappingCosmosConverter(MappingContext<? extends CosmosPersistentEntity<?>, CosmosPersistentProperty> mappingContext, ObjectMapper objectMapper)
        public ApplicationContext getApplicationContext()
        @Override public void setApplicationContext(ApplicationContext applicationContext)
        @Override public ConversionService getConversionService()
        public MappingContext<? extends CosmosPersistentEntity<?>, CosmosPersistentProperty> getMappingContext()
        @Override public <R> R read(Class<R> type, JsonNode jsonNode)
        public <T> JsonNode repopulateTransientFields(JsonNode responseItem, Map<Field, Object> transientValues)
        public static Object toCosmosDbValue(Object fromPropertyValue)
        public <T> List<String> getTransientFields(T objectToSave, CosmosEntityInformation<T, ?> entityInfo)
        public <T> Map<Field, Object> getTransientFieldsMap(T object, List<String> transientFields)
        @Override public void write(Object source, JsonNode sink)
        public JsonNode writeJsonNode(Object sourceEntity)
        public <T> JsonNode writeJsonNode(Object sourceEntity, List<String> transientFields)
    }
    public class ObjectMapperFactory {
        public ObjectMapperFactory()
        public static ObjectMapper getObjectMapper()
    }
}
package com.azure.spring.data.cosmos.core.generator {
    public abstract class AbstractQueryGenerator {
        protected AbstractQueryGenerator()
        protected SqlQuerySpec generateCosmosCountQuery(CosmosQuery query, String queryHead)
        protected SqlQuerySpec generateCosmosQuery(CosmosQuery query, String queryHead)
    }
    public class CountQueryGenerator extends AbstractQueryGenerator implements QuerySpecGenerator {
        public CountQueryGenerator()
        @Override public SqlQuerySpec generateCosmos(CosmosQuery query)
    }
    public class FindQuerySpecGenerator extends AbstractQueryGenerator implements QuerySpecGenerator {
        public FindQuerySpecGenerator()
        @Override public SqlQuerySpec generateCosmos(CosmosQuery query)
    }
    public class NativeQueryGenerator {
        public NativeQueryGenerator()
        public SqlQuerySpec generateCountQuery(SqlQuerySpec querySpec)
        public SqlQuerySpec generateSortedQuery(SqlQuerySpec querySpec, Sort sort)
        public static NativeQueryGenerator getInstance()
    }
    public interface QuerySpecGenerator {
        SqlQuerySpec generateCosmos(CosmosQuery query)
    }
}
package com.azure.spring.data.cosmos.core.mapping {
    public class BasicCosmosPersistentEntity<T> extends BasicPersistentEntity<T, CosmosPersistentProperty> implements CosmosPersistentEntity<T> , ApplicationContextAware {
        public BasicCosmosPersistentEntity(TypeInformation<T> typeInformation)
        public void setApplicationContext(ApplicationContext applicationContext) throws BeansException
        public String getCollection()
        @Override public String getContainer()
        @Override public String getLanguage()
    }
    public class BasicCosmosPersistentProperty extends AnnotationBasedPersistentProperty<CosmosPersistentProperty> implements CosmosPersistentProperty {
        public BasicCosmosPersistentProperty(Property property, CosmosPersistentEntity<?> owner, SimpleTypeHolder simpleTypeHolder)
        @Override protected Association<CosmosPersistentProperty> createAssociation()
        @Override public boolean isIdProperty()
    }
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.ANNOTATION_TYPE)
    public @annotation CompositeIndex {
        CompositeIndexPath[] paths() default { }
    }
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.ANNOTATION_TYPE)
    public @annotation CompositeIndexPath {
        String path() default ""
        CompositePathSortOrder order() default CompositePathSortOrder.ASCENDING
    }
    @Inherited
    @Persistent
    @Retention(RetentionPolicy.RUNTIME)
    @Target({ ElementType.TYPE })
    public @annotation Container {
        String containerName() default Constants.DEFAULT_CONTAINER_NAME
        String ru() default ""
        int timeToLive() default Constants.DEFAULT_TIME_TO_LIVE
        boolean autoCreateContainer() default Constants.DEFAULT_AUTO_CREATE_CONTAINER
        String partitionKeyPath() default ""
        String[] hierarchicalPartitionKeyPaths() default { }
        boolean autoScale() default Constants.DEFAULT_AUTO_SCALE
    }
    @Inherited
    @Persistent
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.TYPE)
    public @annotation CosmosIndexingPolicy {
        boolean overwritePolicy() default Constants.DEFAULT_INDEXING_POLICY_OVERWRITE_POLICY
        boolean automatic() default Constants.DEFAULT_INDEXING_POLICY_AUTOMATIC
        IndexingMode mode() default IndexingMode.CONSISTENT
        String[] includePaths() default { }
        String[] excludePaths() default { }
        CompositeIndex[] compositeIndexes() default { }
    }
    public class CosmosMappingContext extends AbstractMappingContext<BasicCosmosPersistentEntity<?>, CosmosPersistentProperty> {
        public CosmosMappingContext()
        @Override public void setApplicationContext(ApplicationContext applicationContext)
        @Override protected <T> BasicCosmosPersistentEntity<T> createPersistentEntity(TypeInformation<T> typeInformation)
        @Override public CosmosPersistentProperty createPersistentProperty(Property property, BasicCosmosPersistentEntity<?> owner, SimpleTypeHolder simpleTypeHolder)
    }
    public interface CosmosPersistentEntity<T> extends PersistentEntity<T, CosmosPersistentProperty> {
        String getContainer()
        String getLanguage()
    }
    public interface CosmosPersistentProperty extends PersistentProperty<CosmosPersistentProperty> {
        // This interface does not declare any API.
    }
    @Inherited
    @Persistent
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.TYPE)
    public @annotation CosmosUniqueKey {
        String[] paths() default { }
    }
    @Inherited
    @Persistent
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.TYPE)
    public @annotation CosmosUniqueKeyPolicy {
        CosmosUniqueKey[] uniqueKeys() default { }
    }
    @Documented
    @Import(CosmosAuditingRegistrar)
    @Inherited
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.TYPE)
    public @annotation EnableCosmosAuditing {
        String auditorAwareRef() default ""
        boolean setDates() default true
        boolean modifyOnCreate() default true
        String dateTimeProviderRef() default ""
    }
    @Retention(RUNTIME)
    @Target(FIELD)
    public @annotation GeneratedValue {
        // This annotation does not declare any members.
    }
    @Inherited
    @Retention(RetentionPolicy.RUNTIME)
    @Target({ ElementType.FIELD })
    public @annotation PartitionKey {
        String value() default ""
    }
}
package com.azure.spring.data.cosmos.core.mapping.event {
    public abstract class AbstractCosmosEventListener<E> implements ApplicationListener<CosmosMappingEvent<?>> {
        public AbstractCosmosEventListener()
        public void onAfterLoad(AfterLoadEvent<E> event)
        @Override public void onApplicationEvent(CosmosMappingEvent<?> event)
    }
    public class AfterLoadEvent<T> extends CosmosMappingEvent<JsonNode> {
        public AfterLoadEvent(JsonNode document, Class<T> type, String containerName)
        public Class<T> getType()
    }
    public class CosmosMappingEvent<T> extends ApplicationEvent {
        public CosmosMappingEvent(T source, JsonNode document, String containerName)
        @Nullable public String getContainerName()
        @Nullable public JsonNode getDocument()
        @Override public T getSource()
    }
}
package com.azure.spring.data.cosmos.core.query {
    public class CosmosPageImpl<T> extends PageImpl<T> {
        public CosmosPageImpl(List<T> content, Pageable pageable, long total)
        @Override public boolean equals(Object o)
        @Override public int hashCode()
        @Override public boolean hasNext()
        @Override public boolean isLast()
        @Override public long getTotalElements()
        @Override public int getTotalPages()
    }
    public class CosmosPageRequest extends PageRequest {
        public CosmosPageRequest(int page, int size, String requestContinuation)
        public CosmosPageRequest(int page, int size, String requestContinuation, Sort sort)
        @Override public boolean equals(Object obj)
        @Override public int hashCode()
        @Override public PageRequest next()
        public static CosmosPageRequest of(int page, int size, String requestContinuation, Sort sort)
        public static CosmosPageRequest of(long offset, int page, int size, String requestContinuation, Sort sort)
        @Override public long getOffset()
        public String getRequestContinuation()
    }
    public class CosmosQuery {
        public CosmosQuery(Criteria criteria)
        public Criteria getCriteria()
        public Optional<Criteria> getCriteriaByType(CriteriaType criteriaType)
        public boolean isCrossPartitionQuery(List<String> partitionKeys)
        public boolean hasPartitionKeyCriteria(String partitionKeyFieldName)
        public int getLimit()
        @Deprecated public void setLimit(int limit)
        public long getOffset()
        public Pageable getPageable()
        public <T> Optional<Object> getPartitionKeyValue(Class<T> domainType)
        public Sort getSort()
        public CosmosQuery with(Sort sort)
        public CosmosQuery with(Pageable pageable)
        public CosmosQuery withLimit(int limit)
        public CosmosQuery withOffsetAndLimit(long offset, int limit)
    }
    public class CosmosSliceImpl<T> extends SliceImpl<T> {
        public CosmosSliceImpl(List<T> content, Pageable pageable, boolean hasNext)
        @Override public boolean equals(Object o)
        @Override public int hashCode()
    }
    public final class Criteria {
        // This class does not have any public constructors, and is not able to be instantiated using 'new'.
        public Part.IgnoreCaseType getIgnoreCase()
        public static Criteria getInstance(CriteriaType type)
        public static Criteria getInstance(CriteriaType type, Criteria left, Criteria right)
        public static Criteria getInstance(CriteriaType type, String subject, List<Object> values, Part.IgnoreCaseType ignoreCase)
        public List<Criteria> getSubCriteria()
        public String getSubject()
        public List<Object> getSubjectValues()
        public CriteriaType getType()
    }
    public enum CriteriaType {
        ALL(""),
        IS_EQUAL("="),
        OR("OR"),
        AND("AND"),
        NOT("<>"),
        BEFORE("<"),
        AFTER(">"),
        IN("IN"),
        NOT_IN("NOT IN"),
        IS_NULL("IS_NULL"),
        IS_NOT_NULL("NOT IS_NULL"),
        LESS_THAN("<"),
        LESS_THAN_EQUAL("<="),
        GREATER_THAN(">"),
        GREATER_THAN_EQUAL(">="),
        CONTAINING("CONTAINS"),
        ENDS_WITH("ENDSWITH"),
        STARTS_WITH("STARTSWITH"),
        TRUE("= true"),
        FALSE("= false"),
        BETWEEN("BETWEEN"),
        ARRAY_CONTAINS("ARRAY_CONTAINS"),
        STRING_EQUALS("STRINGEQUALS"),
        NOT_CONTAINING("NOT CONTAINS");
        public static boolean isBinary(CriteriaType type)
        public static boolean isClosed(CriteriaType type)
        public static boolean isFunction(CriteriaType type)
        public static boolean isFunctionWithCaseSensitiveSupport(CriteriaType type)
        public static boolean isPartTypeSupported(Part.Type partType)
        public static boolean isPartTypeUnSupported(Part.Type partType)
        public String getSqlKeyword()
        public static CriteriaType toCriteriaType(Part.Type partType)
        public static boolean isUnary(CriteriaType type)
    }
}
package com.azure.spring.data.cosmos.exception {
    public class ConfigurationException extends DataAccessException {
        public ConfigurationException(String msg)
        public ConfigurationException(String msg, Throwable cause)
    }
    public class CosmosAccessException extends DataAccessException {
        protected final CosmosException cosmosException ;
        public CosmosAccessException(String msg)
        public CosmosAccessException(String msg, Throwable cause)
        public CosmosAccessException(String msg, Exception cause)
        public CosmosException getCosmosException()
    }
    public final class CosmosBadRequestException extends CosmosAccessException {
        public CosmosBadRequestException(String msg, Throwable cause)
    }
    public final class CosmosConflictException extends CosmosAccessException {
        public CosmosConflictException(String msg, Throwable cause)
    }
    public class CosmosExceptionUtils {
        public CosmosExceptionUtils()
        public static <T> Mono<T> exceptionHandler(String message, Throwable throwable, ResponseDiagnosticsProcessor responseDiagnosticsProcessor)
        public static <T> Mono<T> findAPIExceptionHandler(String message, Throwable throwable, ResponseDiagnosticsProcessor responseDiagnosticsProcessor)
    }
    public final class CosmosForbiddenException extends CosmosAccessException {
        public CosmosForbiddenException(String msg, Throwable cause)
    }
    public final class CosmosGoneException extends CosmosAccessException {
        public CosmosGoneException(String msg, Throwable cause)
    }
    public final class CosmosInternalServerErrorException extends CosmosAccessException {
        public CosmosInternalServerErrorException(String msg, Throwable cause)
    }
    public final class CosmosInvalidPartitionException extends CosmosAccessException {
        public CosmosInvalidPartitionException(String msg, Throwable cause)
    }
    public final class CosmosMethodNotAllowedException extends CosmosAccessException {
        public CosmosMethodNotAllowedException(String msg, Throwable cause)
    }
    public final class CosmosNotFoundException extends CosmosAccessException {
        public CosmosNotFoundException(String msg, Throwable cause)
    }
    public final class CosmosOperationCancelledException extends CosmosAccessException {
        public CosmosOperationCancelledException(String msg, Throwable cause)
    }
    public final class CosmosPartitionIsMigratingException extends CosmosAccessException {
        public CosmosPartitionIsMigratingException(String msg, Throwable cause)
    }
    public final class CosmosPartitionKeyRangeGoneException extends CosmosAccessException {
        public CosmosPartitionKeyRangeGoneException(String msg, Throwable cause)
    }
    public final class CosmosPartitionKeyRangeIsSplittingException extends CosmosAccessException {
        public CosmosPartitionKeyRangeIsSplittingException(String msg, Throwable cause)
    }
    public final class CosmosPreconditionFailedException extends CosmosAccessException {
        public CosmosPreconditionFailedException(String msg, Throwable cause)
    }
    public final class CosmosRequestEntityTooLargeException extends CosmosAccessException {
        public CosmosRequestEntityTooLargeException(String msg, Throwable cause)
    }
    public final class CosmosRequestRateTooLargeException extends CosmosAccessException {
        public CosmosRequestRateTooLargeException(String msg, Throwable cause)
    }
    public final class CosmosRequestTimeoutException extends CosmosAccessException {
        public CosmosRequestTimeoutException(String msg, Throwable cause)
    }
    public final class CosmosRetryWithException extends CosmosAccessException {
        public CosmosRetryWithException(String msg, Throwable cause)
    }
    public final class CosmosServiceUnavailableException extends CosmosAccessException {
        public CosmosServiceUnavailableException(String msg, Throwable cause)
    }
    public final class CosmosUnauthorizedException extends CosmosAccessException {
        public CosmosUnauthorizedException(String msg, Throwable cause)
    }
    public class DatabaseCreationException extends DataAccessException {
        public DatabaseCreationException(String msg)
        public DatabaseCreationException(String msg, Throwable cause)
    }
    public class IllegalCollectionException extends DataAccessException {
        public IllegalCollectionException(String msg)
        public IllegalCollectionException(String msg, Throwable cause)
    }
    public class IllegalQueryException extends DataAccessException {
        public IllegalQueryException(String msg)
        public IllegalQueryException(String msg, Throwable cause)
    }
}
package com.azure.spring.data.cosmos.repository {
    @NoRepositoryBean
    public interface CosmosRepository<T, ID extends Serializable> extends PagingAndSortingRepository<T, ID> , CrudRepository<T, ID> {
        void deleteById(ID id, PartitionKey partitionKey)
        Iterable<T> findAll(PartitionKey partitionKey)
        Optional<T> findById(ID id, PartitionKey partitionKey)
        <S extends T> S save(ID id, PartitionKey partitionKey, Class<S> domainType, CosmosPatchOperations patchOperations)
        <S extends T> S save(ID id, PartitionKey partitionKey, Class<S> domainType, CosmosPatchOperations patchOperations, CosmosPatchItemRequestOptions options)
    }
    @QueryAnnotation
    @Retention(RetentionPolicy.RUNTIME)
    @Target({ ElementType.METHOD, ElementType.ANNOTATION_TYPE })
    public @annotation Query {
        String value() default ""
    }
    @NoRepositoryBean
    public interface ReactiveCosmosRepository<T, K> extends ReactiveSortingRepository<T, K> , ReactiveCrudRepository<T, K> {
        Mono<Void> deleteById(K id, PartitionKey partitionKey)
        Flux<T> findAll(PartitionKey partitionKey)
        Mono<T> findById(K id, PartitionKey partitionKey)
        <S extends T> Mono<S> save(K id, PartitionKey partitionKey, Class<S> domainType, CosmosPatchOperations patchOperations)
        <S extends T> Mono<S> save(K id, PartitionKey partitionKey, Class<S> domainType, CosmosPatchOperations patchOperations, CosmosPatchItemRequestOptions options)
    }
}
package com.azure.spring.data.cosmos.repository.config {
    public class CosmosRepositoriesRegistrar extends RepositoryBeanDefinitionRegistrarSupport {
        public CosmosRepositoriesRegistrar()
        @Override protected Class<? extends Annotation> getAnnotation()
        @Override protected RepositoryConfigurationExtension getExtension()
    }
    public class CosmosRepositoryConfigurationExtension extends RepositoryConfigurationExtensionSupport {
        public CosmosRepositoryConfigurationExtension()
        @Override protected Collection<Class<? extends Annotation>> getIdentifyingAnnotations()
        @Override protected Collection<Class<?>> getIdentifyingTypes()
        @Override public String getModuleName()
        @Override public String getModulePrefix()
        @Override public void postProcess(BeanDefinitionBuilder builder, AnnotationRepositoryConfigurationSource source)
        @Override public void registerBeansForRoot(BeanDefinitionRegistry registry, RepositoryConfigurationSource config)
        public String getRepositoryFactoryBeanClassName()
        @Override protected boolean useRepositoryConfiguration(RepositoryMetadata metadata)
    }
    @Documented
    @Import(CosmosRepositoriesRegistrar)
    @Inherited
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.TYPE)
    public @annotation EnableCosmosRepositories {
        String[] value() default { }
        String[] basePackages() default { }
        Class<?>[] basePackageClasses() default { }
        Filter[] includeFilters() default { }
        Filter[] excludeFilters() default { }
        String repositoryImplementationPostfix() default Constants.DEFAULT_REPOSITORY_IMPLEMENT_POSTFIX
        String namedQueriesLocation() default ""
        QueryLookupStrategy.Key queryLookupStrategy() default QueryLookupStrategy.Key.CREATE_IF_NOT_FOUND
        Class<?> repositoryFactoryBeanClass() default CosmosRepositoryFactoryBean
        Class<?> repositoryBaseClass() default DefaultRepositoryBaseClass
        boolean considerNestedRepositories() default false
        String cosmosTemplateRef() default "cosmosTemplate"
    }
    @Documented
    @Import(ReactiveCosmosRepositoriesRegistrar)
    @Inherited
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.TYPE)
    public @annotation EnableReactiveCosmosRepositories {
        String[] value() default { }
        String[] basePackages() default { }
        Class<?>[] basePackageClasses() default { }
        Filter[] includeFilters() default { }
        Filter[] excludeFilters() default { }
        String repositoryImplementationPostfix() default Constants.DEFAULT_REPOSITORY_IMPLEMENT_POSTFIX
        String namedQueriesLocation() default ""
        QueryLookupStrategy.Key queryLookupStrategy() default QueryLookupStrategy.Key.CREATE_IF_NOT_FOUND
        Class<?> repositoryFactoryBeanClass() default ReactiveCosmosRepositoryFactoryBean
        Class<?> repositoryBaseClass() default DefaultRepositoryBaseClass
        boolean considerNestedRepositories() default false
        String reactiveCosmosTemplateRef() default "reactiveCosmosTemplate"
    }
    public class ReactiveCosmosRepositoriesRegistrar extends RepositoryBeanDefinitionRegistrarSupport {
        public ReactiveCosmosRepositoriesRegistrar()
        @Override protected Class<? extends Annotation> getAnnotation()
        @Override protected RepositoryConfigurationExtension getExtension()
    }
    public class ReactiveCosmosRepositoryConfigurationExtension extends RepositoryConfigurationExtensionSupport {
        public ReactiveCosmosRepositoryConfigurationExtension()
        @Override protected Collection<Class<? extends Annotation>> getIdentifyingAnnotations()
        @Override protected Collection<Class<?>> getIdentifyingTypes()
        @Override public String getModuleName()
        @Override public String getModulePrefix()
        @Override public void postProcess(BeanDefinitionBuilder builder, AnnotationRepositoryConfigurationSource source)
        @Override public void registerBeansForRoot(BeanDefinitionRegistry registry, RepositoryConfigurationSource config)
        public String getRepositoryFactoryBeanClassName()
        @Override protected boolean useRepositoryConfiguration(RepositoryMetadata metadata)
    }
}
package com.azure.spring.data.cosmos.repository.query {
    public abstract class AbstractCosmosQuery implements RepositoryQuery {
        protected final CosmosOperations operations ;
        public AbstractCosmosQuery(CosmosQueryMethod method, CosmosOperations operations)
        protected boolean isCollectionQuery()
        protected abstract boolean isCountQuery()
        protected abstract CosmosQuery createQuery(CosmosParameterAccessor accessor)
        protected abstract boolean isDeleteQuery()
        @Override public Object execute(Object[] parameters)
        protected CosmosQueryExecution getExecution(CosmosParameterAccessor accessor, ReturnedType returnedType)
        protected abstract boolean isExistsQuery()
        protected boolean isPageQuery()
        public CosmosQueryMethod getQueryMethod()
        protected boolean isSliceQuery()
    }
    public abstract class AbstractReactiveCosmosQuery implements RepositoryQuery {
        protected final ReactiveCosmosOperations operations ;
        public AbstractReactiveCosmosQuery(ReactiveCosmosQueryMethod method, ReactiveCosmosOperations operations)
        protected abstract boolean isCountQuery()
        protected abstract CosmosQuery createQuery(ReactiveCosmosParameterAccessor accessor)
        protected abstract boolean isDeleteQuery()
        @Override public Object execute(Object[] parameters)
        protected ReactiveCosmosQueryExecution getExecution(ReturnedType returnedType)
        protected abstract boolean isExistsQuery()
        protected boolean isPageQuery()
        public ReactiveCosmosQueryMethod getQueryMethod()
    }
    public interface CosmosEntityMetadata<T> extends EntityMetadata<T> {
        String getContainerName()
    }
    public class CosmosParameter extends Parameter {
        public CosmosParameter(MethodParameter parameter)
        @Override public boolean isSpecialParameter()
    }
    public interface CosmosParameterAccessor extends ParameterAccessor {
        Object[] getValues()
    }
    public class CosmosParameterParameterAccessor extends ParametersParameterAccessor implements CosmosParameterAccessor {
        public CosmosParameterParameterAccessor(CosmosQueryMethod method, Object[] values)
        @Override public Object[] getValues()
    }
    public class CosmosParameters extends Parameters<CosmosParameters, CosmosParameter> {
        public CosmosParameters(Method method)
        @Override protected CosmosParameters createFrom(List<CosmosParameter> parameters)
    }
    public class CosmosQueryCreator extends AbstractQueryCreator<CosmosQuery, Criteria> {
        public CosmosQueryCreator(PartTree tree, CosmosParameterAccessor accessor, MappingContext<?, CosmosPersistentProperty> mappingContext)
        @Override protected Criteria and(Part part, Criteria base, Iterator<Object> parameters)
        @Override protected CosmosQuery complete(Criteria criteria, Sort sort)
        @Override protected Criteria create(Part part, Iterator<Object> parameters)
        @Override protected Criteria or(Criteria base, Criteria criteria)
    }
    public interface CosmosQueryExecution {
        Object execute(CosmosQuery query, Class<?> type, String container)
        final class ContainerExecution implements CosmosQueryExecution {
            public ContainerExecution(CosmosOperations operations)
            @Override public Object execute(CosmosQuery query, Class<?> type, String container)
        }
        final class MultiEntityExecution implements CosmosQueryExecution {
            public MultiEntityExecution(CosmosOperations operations)
            @Override public Object execute(CosmosQuery query, Class<?> type, String container)
        }
        final class SingleEntityExecution implements CosmosQueryExecution {
            public SingleEntityExecution(CosmosOperations operations, ReturnedType returnedType)
            @Override public Object execute(CosmosQuery query, Class<?> type, String collection)
        }
        final class ExistsExecution implements CosmosQueryExecution {
            public ExistsExecution(CosmosOperations operations)
            @Override public Object execute(CosmosQuery query, Class<?> type, String container)
        }
        final class DeleteExecution implements CosmosQueryExecution {
            public DeleteExecution(CosmosOperations operations)
            @Override public Object execute(CosmosQuery query, Class<?> type, String container)
        }
        final class PagedExecution implements CosmosQueryExecution {
            public PagedExecution(CosmosOperations operations, Pageable pageable)
            @Override public Object execute(CosmosQuery query, Class<?> type, String container)
        }
        final class SliceExecution implements CosmosQueryExecution {
            public SliceExecution(CosmosOperations operations, Pageable pageable)
            @Override public Object execute(CosmosQuery query, Class<?> type, String container)
        }
        final class CountExecution implements CosmosQueryExecution {
            public CountExecution(CosmosOperations operations)
            @Override public Object execute(CosmosQuery query, Class<?> type, String container)
        }
    }
    public class CosmosQueryMethod extends QueryMethod {
        public CosmosQueryMethod(Method method, RepositoryMetadata metadata, ProjectionFactory factory)
        @Override public EntityMetadata<?> getEntityInformation()
        public boolean hasAnnotatedQuery()
        @Nullable public String getQueryAnnotation()
    }
    public class PartTreeCosmosQuery extends AbstractCosmosQuery {
        public PartTreeCosmosQuery(CosmosQueryMethod method, CosmosOperations operations)
        @Override protected boolean isCountQuery()
        @Override protected CosmosQuery createQuery(CosmosParameterAccessor accessor)
        @Override protected boolean isDeleteQuery()
        @Override protected boolean isExistsQuery()
    }
    public class PartTreeReactiveCosmosQuery extends AbstractReactiveCosmosQuery {
        public PartTreeReactiveCosmosQuery(ReactiveCosmosQueryMethod method, ReactiveCosmosOperations operations)
        protected boolean isCountQuery()
        @Override protected CosmosQuery createQuery(ReactiveCosmosParameterAccessor accessor)
        @Override protected boolean isDeleteQuery()
        @Override protected boolean isExistsQuery()
    }
    public interface ReactiveCosmosEntityMetadata<T> extends EntityMetadata<T> {
        String getContainerName()
    }
    public interface ReactiveCosmosParameterAccessor extends ParameterAccessor {
        Object[] getValues()
    }
    public class ReactiveCosmosParameterParameterAccessor extends ParametersParameterAccessor implements ReactiveCosmosParameterAccessor {
        public ReactiveCosmosParameterParameterAccessor(ReactiveCosmosQueryMethod method, Object[] values)
        @Override public Object[] getValues()
    }
    public class ReactiveCosmosQueryCreator extends AbstractQueryCreator<CosmosQuery, Criteria> {
        public ReactiveCosmosQueryCreator(PartTree tree, ReactiveCosmosParameterAccessor accessor, MappingContext<?, CosmosPersistentProperty> mappingContext)
        @Override protected Criteria and(Part part, Criteria base, Iterator<Object> parameters)
        @Override protected CosmosQuery complete(Criteria criteria, Sort sort)
        @Override protected Criteria create(Part part, Iterator<Object> parameters)
        @Override protected Criteria or(Criteria base, Criteria criteria)
    }
    public interface ReactiveCosmosQueryExecution {
        Object execute(CosmosQuery query, Class<?> type, String container)
        final class ContainerExecution implements ReactiveCosmosQueryExecution {
            public ContainerExecution(ReactiveCosmosOperations operations)
            @Override public Object execute(CosmosQuery query, Class<?> type, String container)
        }
        final class MultiEntityExecution implements ReactiveCosmosQueryExecution {
            public MultiEntityExecution(ReactiveCosmosOperations operations)
            @Override public Object execute(CosmosQuery query, Class<?> type, String container)
        }
        final class SingleEntityExecution implements ReactiveCosmosQueryExecution {
            public SingleEntityExecution(ReactiveCosmosOperations operations, ReturnedType returnedType)
            @Override public Object execute(CosmosQuery query, Class<?> type, String container)
        }
        final class ExistsExecution implements ReactiveCosmosQueryExecution {
            public ExistsExecution(ReactiveCosmosOperations operations)
            @Override public Object execute(CosmosQuery query, Class<?> type, String container)
        }
        final class DeleteExecution implements ReactiveCosmosQueryExecution {
            public DeleteExecution(ReactiveCosmosOperations operations)
            @Override public Object execute(CosmosQuery query, Class<?> type, String container)
        }
        final class CountExecution implements ReactiveCosmosQueryExecution {
            public CountExecution(ReactiveCosmosOperations operations)
            @Override public Object execute(CosmosQuery query, Class<?> type, String container)
        }
    }
    public class ReactiveCosmosQueryMethod extends QueryMethod {
        public ReactiveCosmosQueryMethod(Method method, RepositoryMetadata metadata, ProjectionFactory factory)
        @Override public EntityMetadata<?> getEntityInformation()
        public boolean hasAnnotatedQuery()
        @Nullable public String getQueryAnnotation()
        public Class<?> getReactiveWrapper()
    }
    public class SimpleCosmosEntityMetadata<T> implements CosmosEntityMetadata<T> {
        public SimpleCosmosEntityMetadata(Class<T> type, CosmosEntityInformation<T, String> entityInformation)
        public String getCollectionName()
        public String getContainerName()
        public Class<T> getJavaType()
    }
    public class SimpleReactiveCosmosEntityMetadata<T> implements ReactiveCosmosEntityMetadata<T> {
        public SimpleReactiveCosmosEntityMetadata(Class<T> type, CosmosEntityInformation<T, String> entityInformation)
        public String getCollectionName()
        @Override public String getContainerName()
        public Class<T> getJavaType()
    }
}
package com.azure.spring.data.cosmos.repository.support {
    public class CosmosEntityInformation<T, ID> extends AbstractEntityInformation<T, ID> {
        public CosmosEntityInformation(Class<T> domainType)
        public boolean isAutoCreateContainer()
        public boolean isAutoScale()
        public String getContainerName()
        public ID getId(T entity)
        public Field getIdField()
        public String getIdFieldName()
        public Class<ID> getIdType()
        @NonNull public IndexingPolicy getIndexingPolicy()
        public boolean isIndexingPolicySpecified()
        public static CosmosEntityInformation<?, ?> getInstance(Class<?> domainClass)
        @Override public boolean isNew(T entity)
        public boolean isOverwriteIndexingPolicy()
        public String getPartitionKeyFieldName()
        public Object getPartitionKeyFieldValue(T entity)
        public String getPartitionKeyPath()
        public Integer getRequestUnit()
        public boolean shouldGenerateId()
        public Integer getTimeToLive()
        public List<String> getTransientFields()
        public UniqueKeyPolicy getUniqueKeyPolicy()
        public boolean isVersioned()
        public String getVersionFieldName()
        public String getVersionFieldValue(Object entity)
    }
    public class CosmosRepositoryFactory extends RepositoryFactorySupport {
        public CosmosRepositoryFactory(CosmosOperations cosmosOperations)
        @Override public <T, ID> EntityInformation<T, ID> getEntityInformation(Class<T> domainType)
        @Override protected Optional<QueryLookupStrategy> getQueryLookupStrategy(QueryLookupStrategy.Key key, ValueExpressionDelegate valueExpressionDelegate)
        @Override protected Class<?> getRepositoryBaseClass(RepositoryMetadata metadata)
        @Override protected Object getTargetRepository(RepositoryInformation information)
    }
    public class CosmosRepositoryFactoryBean<T extends Repository<S, ID>, S, ID extends Serializable> extends RepositoryFactoryBeanSupport<T, S, ID> {
        public CosmosRepositoryFactoryBean(Class<? extends T> repositoryInterface)
        @Override public void afterPropertiesSet()
        public void setCosmosOperations(CosmosOperations operations)
        @Override protected final RepositoryFactorySupport createRepositoryFactory()
        protected RepositoryFactorySupport getFactoryInstance()
        @Override protected void setMappingContext(MappingContext<?, ?> mappingContext)
    }
    public class IndexPolicyCompareService {
        public IndexPolicyCompareService()
        public static boolean policyNeedsUpdate(IndexingPolicy existingPolicy, IndexingPolicy newPolicy)
    }
    public class ReactiveCosmosRepositoryFactory extends ReactiveRepositoryFactorySupport {
        public ReactiveCosmosRepositoryFactory(ReactiveCosmosOperations cosmosOperations)
        @Override public <T, ID> EntityInformation<T, ID> getEntityInformation(Class<T> domainType)
        @Override protected Optional<QueryLookupStrategy> getQueryLookupStrategy(QueryLookupStrategy.Key key, ValueExpressionDelegate valueExpressionDelegate)
        @Override protected Class<?> getRepositoryBaseClass(RepositoryMetadata metadata)
        @Override protected Object getTargetRepository(RepositoryInformation information)
    }
    public class ReactiveCosmosRepositoryFactoryBean<T extends Repository<S, K>, S, K extends Serializable> extends RepositoryFactoryBeanSupport<T, S, K> {
        public ReactiveCosmosRepositoryFactoryBean(Class<? extends T> repositoryInterface)
        @Override public void afterPropertiesSet()
        @Override protected final RepositoryFactorySupport createRepositoryFactory()
        protected RepositoryFactorySupport getFactoryInstance()
        @Override protected void setMappingContext(MappingContext<?, ?> mappingContext)
        public void setReactiveCosmosOperations(ReactiveCosmosOperations operations)
    }
    public class SimpleCosmosRepository<T, ID extends Serializable> implements CosmosRepository<T, ID> {
        public SimpleCosmosRepository(CosmosEntityInformation<T, ID> metadata, CosmosOperations dbOperations)
        @Override public long count()
        @Override public void delete(T entity)
        @Override public void deleteAll()
        @Override public void deleteAll(Iterable<? extends T> entities)
        @Override public void deleteAllById(Iterable<? extends ID> ids)
        @Override public void deleteById(ID id)
        @Override public void deleteById(ID id, PartitionKey partitionKey)
        @Override public boolean existsById(ID primaryKey)
        @Override public Iterable<T> findAll()
        @Override public Iterable<T> findAll(Sort sort)
        @Override public Page<T> findAll(Pageable pageable)
        @Override public Iterable<T> findAll(PartitionKey partitionKey)
        @Override public Iterable<T> findAllById(Iterable<ID> ids)
        @Override public Optional<T> findById(ID id)
        @Override public Optional<T> findById(ID id, PartitionKey partitionKey)
        @Override public <S extends T> S save(S entity)
        @Override public <S extends T> S save(ID id, PartitionKey partitionKey, Class<S> domainType, CosmosPatchOperations patchOperations)
        @Override public <S extends T> S save(ID id, PartitionKey partitionKey, Class<S> domainType, CosmosPatchOperations patchOperations, CosmosPatchItemRequestOptions options)
        @Override public <S extends T> Iterable<S> saveAll(Iterable<S> entities)
    }
    public class SimpleReactiveCosmosRepository<T, K extends Serializable> implements ReactiveCosmosRepository<T, K> {
        public SimpleReactiveCosmosRepository(CosmosEntityInformation<T, K> metadata, ReactiveCosmosOperations reactiveCosmosOperations)
        @Override public Mono<Long> count()
        @Override public Mono<Void> delete(T entity)
        @Override public Mono<Void> deleteAll()
        @Override public Mono<Void> deleteAll(Iterable<? extends T> entities)
        @Override public Mono<Void> deleteAll(Publisher<? extends T> entityStream)
        @Override public Mono<Void> deleteAllById(Iterable<? extends K> ids)
        @Override public Mono<Void> deleteById(K id)
        @Override public Mono<Void> deleteById(Publisher<K> publisher)
        @Override public Mono<Void> deleteById(K id, PartitionKey partitionKey)
        @Override public Mono<Boolean> existsById(K id)
        @Override public Mono<Boolean> existsById(Publisher<K> publisher)
        @Override public Flux<T> findAll()
        @Override public Flux<T> findAll(Sort sort)
        @Override public Flux<T> findAll(PartitionKey partitionKey)
        @Override public Flux<T> findAllById(Iterable<K> ids)
        @Override public Flux<T> findAllById(Publisher<K> ids)
        @Override public Mono<T> findById(K id)
        @Override public Mono<T> findById(Publisher<K> publisher)
        @Override public Mono<T> findById(K id, PartitionKey partitionKey)
        @Override public <S extends T> Mono<S> save(S entity)
        @Override public <S extends T> Mono<S> save(K id, PartitionKey partitionKey, Class<S> domainType, CosmosPatchOperations patchOperations)
        @Override public <S extends T> Mono<S> save(K id, PartitionKey partitionKey, Class<S> domainType, CosmosPatchOperations patchOperations, CosmosPatchItemRequestOptions options)
        @Override public <S extends T> Flux<S> saveAll(Iterable<S> entities)
        @Override public <S extends T> Flux<S> saveAll(Publisher<S> entityStream)
    }
    public class StringBasedCosmosQuery extends AbstractCosmosQuery {
        public StringBasedCosmosQuery(CosmosQueryMethod queryMethod, CosmosOperations dbOperations)
        @Override protected boolean isCountQuery()
        @Override protected CosmosQuery createQuery(CosmosParameterAccessor accessor)
        @Override protected boolean isDeleteQuery()
        @Override public Object execute(Object[] parameters)
        @Override protected boolean isExistsQuery()
    }
    public class StringBasedReactiveCosmosQuery extends AbstractReactiveCosmosQuery {
        public StringBasedReactiveCosmosQuery(ReactiveCosmosQueryMethod queryMethod, ReactiveCosmosOperations dbOperations)
        protected boolean isCountQuery()
        @Override protected CosmosQuery createQuery(ReactiveCosmosParameterAccessor accessor)
        @Override protected boolean isDeleteQuery()
        @Override public Object execute(Object[] parameters)
        @Override protected boolean isExistsQuery()
        protected boolean isSumQuery()
    }
}
```
