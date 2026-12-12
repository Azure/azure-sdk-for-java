# Release History

## 12.3.0-beta.2 (Unreleased)

### Features Added

### Breaking Changes

### Bugs Fixed

### Other Changes

## 12.3.0-beta.1 (2026-11-14)

### Features Added

- Added support for `2026-11-01-preview`, now the default service version. Previously supported GA service versions remain available.
- Added synchronous and asynchronous graph queries, typed results, query planning, diagnostics, statistics, and provenance models.
- Added `GraphQueryError` for opt-in typed parsing of graph error bodies without changing existing exceptions.
- Added `listIndexesWithMetadata` and `listIndexStatsSummaryWithMetadata` to read optional service-supplied total counts while preserving existing listing APIs. The preview contract does not define a count-request parameter.
- Added graph extraction, enrichment cache, graph retrieval activities and references, and updated knowledge source and model options.
- Added `none`, `diverse`, and `balanced` vector topic graph retrieval, facet-backed filter hint auto-configuration, and random scoring.
- Restored preview search options, including more-like-this and agentic search, and exposed query diagnostics on paged responses.
- Carried forward the October GA knowledge base retrieval APIs: closeable synchronous and direct typed asynchronous event streams, query-source authorization options and overloads, and nullable numeric completion status codes. Work IQ authorization remains available in the November preview.
- Added typed `RequestOptions` listing overloads and aligned `KnowledgeBaseIndexedSqlReference` with the GA `getDocumentUrl()` getter.
- Carried forward the final October GA `GetDocumentOptions` and synchronous/asynchronous document lookup overloads, including authorization headers, elevated read, selected fields, and caller `RequestOptions` precedence.

### Breaking Changes

- Removed `SearchServiceVersion.V2026_08_01_PREVIEW`; `V2026_11_01_PREVIEW` is now the only supported preview service version.
- Removed preview `queryHints` from `AzureBlobKnowledgeSourceParameters` and `IndexedSharePointKnowledgeSourceParameters`, and `queryHintOverrides` from their runtime parameter models, to match the November contract in [spec PR #47300](https://github.com/Azure/azure-rest-api-specs/pull/47300). These properties remain supported on `SearchIndexKnowledgeSourceParameters` and `SearchIndexKnowledgeSourceParams`, respectively; `topicGraph` is not a replacement for query hints.
- Removed preview query hints and query hint overrides from other non-SearchIndex knowledge sources, and their query hint processing activity properties, to match the service contract.
- Aligned preview streaming APIs with the October GA signatures: synchronous `retrieveStream` returns a `CloseableIterableStream<KnowledgeBaseRetrievalStreamEvent>` instead of accepting a callback, and asynchronous `retrieveStream` emits typed events directly instead of `ServerSentEvent` envelopes.
- Removed preview-only `ServerSentEvent`, `ServerSentEventListener`, `UnknownKnowledgeBaseRetrievalStreamEvent`, and `KnowledgeBaseRetrievalStatusCode` types. As in GA, stream event wrappers have SDK-only constructors and are not JSON models; unknown events expose only their names. SQL references expose `getDocumentUrl()` instead of `getDocUrl()`.

### Bugs Fixed

- Forwarded topic graph profile and organization access expiration settings from field-builder annotations.
- Added field-builder annotations for sensitivity label IDs and names, source document IDs, and SharePoint site URLs, and forwarded permission filter settings to generated search fields.
- Fixed convenience search requests dropping preview query language, spelling, rewriting, hybrid, semantic field, and authorization options.
- Carried forward SSE decoding, cancellation, backpressure, buffer ownership, and response-cleanup fixes.
- Aligned file delete and update argument order with GA: knowledge source `name` precedes `fileId`.
- Corrected file update and delete argument order in the File knowledge source preview sample, including cleanup.
- Updated the preview retrieval response parsing sample to use an existing knowledge base without modifying or deleting resources.
- Preserved HTTP status, headers, and error bodies when polling preview file ingestion operations fails, instead of throwing an unrelated exception.

### Other Changes

- Added integrated November-preview feature walkthroughs for Topic Graph, graph extraction/retrieval, native file
  ingestion pollers, KB tools, random scoring, automatic query hints, compatible providers, GenAI prompt execution,
  native GPT-6 retrieval, and agentic retrieval.
  Hardened freshness sample cleanup to preserve resources not created by the run.
- Restored the opt-in Content Understanding skillset sample and index statistics pagination and indexer-runtime examples.
- Deprecated `BasicField.isSensitivityLabel()`, which has no effect when building search fields. Use `isSensitivityLabelId()` for sensitivity label ID filtering or `isSensitivityLabelName()` for sensitivity label names. The legacy member and its default remain unchanged for compatibility.

#### Dependency Updates

- Carried forward the GA dependency baselines: `azure-core` 1.61.0 and `azure-core-http-netty` 1.17.0.

## 12.2.1 (2026-12-11)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.62.0` to version `1.62.0`.
- Upgraded `azure-core-http-netty` from `1.18.0` to version `1.18.0`.

## 12.2.0 (2026-11-13)

These release notes compare `12.2.0` with the previous GA release, `12.1.1`. Changes that apply only when upgrading
from a preview release are not included.

### Features Added

- Added support for the `2026-10-01` GA service version, which is now the default service version.
- Added `SearchOptions.moreLikeThis` to find documents similar to an existing document.
- Added `GetDocumentOptions` and three-argument `getDocumentWithResponse` overloads on `SearchClient` and
  `SearchAsyncClient` to group document lookup authorization, elevated-read, and selected-field options while
  preserving existing overloads, including `getDocument(key, null)`.
- Added query-source authorization and elevated-read controls to `SearchOptions` and document lookup overloads, and
  query-source authorization overloads and a header-only `KnowledgeBaseRetrievalOptions.querySourceAuthorization`
  option to knowledge base retrieval. Non-null explicit authorization arguments override the option; null falls
  back to the option.
- Added document-level permission configuration through `SearchField.permissionFilter`, `organizationAccessExpiration`,
  and `sharepointSiteUrl`, `SearchIndex.permissionFilterOption`, and `SharePointConnectorAppRegistration`.
- Added `SearchIndexerDataSourceConnection.indexerPermissionOptions`,
  `IndexingParametersConfiguration.refreshAllAcls`, and
  `SearchIndexerDataUserAssignedIdentity.federatedIdentityClientId` for permission ingestion and federated identity.
- Added `SearchIndexerClient.resync` and `SearchIndexerAsyncClient.resync` to resynchronize indexed permissions.
- Added `SearchIndexerStatus.runtime` and `SearchServiceStatistics.indexersRuntime`, including used and remaining
  runtime and the reporting period.
- Added service-driven pagination and name-prefix filtering for resource listings, with `ListingSearchType` and
  `search`, `searchType`, and `pageSize` query parameters. Added typed request-options overloads for synonym maps,
  indexers, data sources, skillsets, and indexes with selected properties.
- Added pageable index statistics through `listIndexStatsSummary` and `IndexStatisticsSummary`.
- Added file knowledge sources and multipart file upload, update, listing, and deletion APIs on `SearchIndexClient`
  and `SearchIndexAsyncClient`, with file metadata, directory-like prefixes, parsing and extraction modes, and
  retrieval parameter, reference, and activity models.
- Added `KnowledgeSourceFileCapacity` and `KnowledgeSourceStatus.fileCapacity` for maximum file size, maximum file
  count, and remaining file count.
- Added indexed SQL and indexed SharePoint knowledge sources, their retrieval parameter, reference, and activity
  models, SQL content and embedding column mappings, and SharePoint container selection.
- Added knowledge source ingestion permission options and network access mode, and
  `SearchIndexKnowledgeSourceParameters.baseFilter`.
- Added low and medium retrieval reasoning effort, answer-synthesis and extractive-data output modes, retrieval and
  answer instructions, and CORS configuration on knowledge bases.
- Added model-based `createOrUpdateKnowledgeBase` and typed knowledge base/source update response overloads on
  `SearchIndexAsyncClient`.
- Added conversation messages, reasoning effort, output mode, and maximum output document counts to knowledge
  retrieval requests. Added constructors for message content and image URLs, and a writable message role.
- Added `alwaysQuerySource`, `failOnError`, and `maxOutputDocuments` to knowledge source retrieval parameters, and
  `language`, `market`, `count`, and `freshness` to web knowledge source configuration.
- Added typed source, query-planning, and answer-synthesis activity records, activity timestamps and warnings, model
  and deployment details, and citation URLs on search-index, Azure Blob, and indexed OneLake references.
- Added typed `retrieveStream` APIs returning `CloseableIterableStream<KnowledgeBaseRetrievalStreamEvent>` on the
  synchronous retrieval client and `Flux<KnowledgeBaseRetrievalStreamEvent>` on the asynchronous client. Events
  include retrieval start, activity start and completion, answers, references, errors, and response completion.
  Response-completion events expose their numeric status code as `Integer`, including unknown status values.
- Added `modelName` and `modelDeployment` to `ContentUnderstandingSkill`, fixed-size and semantic chunking method
  selection, and token-based chunking units.
- Added `GPT54`, `GPT55`, `GPT56SOL`, `GPT56TERRA`, and `GPT56LUNA` to `AzureOpenAIModelName`.

### Breaking Changes

These removals correct preview-only APIs accidentally exposed by the GA specification. The corresponding features
were not supported by the previous GA service API. The specification correction was signed off as a bug fix in
[Azure/azure-rest-api-specs#47112](https://github.com/Azure/azure-rest-api-specs/pull/47112).
Removing these published Java APIs remains a source and binary compatibility break, despite the lack of supported
service behavior.

The following APIs were public in GA `12.1.1` and have been removed in `12.2.0`:

- Removed `AIFoundryModelCatalogName`, `AzureMachineLearningParameters`, and `AzureMachineLearningVectorizer`.
- Removed `VectorizableImageBinaryQuery` and `VectorizableImageUrlQuery`, along with `VectorQueryKind.IMAGE_BINARY`
  and `VectorQueryKind.IMAGE_URL`.
- Removed `VectorFilterMode.STRICT_POST_FILTER`.
- Removed `KnowledgeBaseAgenticReasoningActivityRecord.getRetrievalReasoningEffort()`. For streaming retrieval,
  the effective reasoning effort is available through
  `KnowledgeBaseRetrievalStartedStreamEvent.getValue().getReasoningEffort()`.

### Bugs Fixed

- Fixed knowledge source status deserialization for compact synchronization intervals such as `1d`, while
  preserving the existing Java `Duration` API.

## 12.1.1 (2026-11-02)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.60.0` to version `1.61.0`.
- Upgraded `azure-core-http-netty` from `1.16.8` to version `1.17.0`.

## 12.0.3 (2026-10-06)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core-http-netty` from `1.16.6` to version `1.16.8`.
- Upgraded `azure-core` from `1.59.0` to version `1.60.0`.

## 12.1.0-beta.2 (2026-08-28)

### Features Added

- Added support for the `2026-08-01-Preview` service version, which is now the default service version.
- Added File knowledge source file management APIs on `SearchIndexClient`/`SearchIndexAsyncClient`, including
  `uploadKnowledgeSourceFileMultipart` and `updateKnowledgeSourceFile`, along with the supporting models
  `FileUploadMetadata`, `ContentFileDetails`, `UploadKnowledgeSourceFileMultipartRequest`,
  `UpdateKnowledgeSourceFileRequest`, and `FileKnowledgeSourceExtractionMode`.
- Added knowledge source query hint and boosting models: `SearchIndexKnowledgeSourceQueryHints`,
  `SearchIndexKnowledgeSourceBoost`, `SearchIndexKnowledgeSourceBoostKind`,
  `SearchIndexKnowledgeSourceFieldValueBoost`, `SearchIndexKnowledgeSourceMultiWordExpressionBoost`,
  `SearchIndexKnowledgeSourceFilterHint`, and `KnowledgeSourceResultsProcessing`.
- Added knowledge base retrieval models `KnowledgeBaseActivityRecordModel`, `KnowledgeBaseQueryHintProcessing`,
  `KnowledgeBaseRetrieveDefaults`, and `KnowledgeRetrievalAutoReasoningEffort`.
- Added `EntraAppAuthentication`, `KnowledgeSourceNetworkAccessMode`, `ServedImage`, and `ListingSearchType` models.
- Added typed server-sent event `retrieveStream` APIs to `KnowledgeBaseRetrievalClient` and
  `KnowledgeBaseRetrievalAsyncClient`, reusable `ServerSentEvent` and `ServerSentEventListener` models, and event
  wrappers derived from `KnowledgeBaseRetrievalStreamEvent`, including `UnknownKnowledgeBaseRetrievalStreamEvent` for
  forward-compatible handling of unrecognized event names.

### Breaking Changes

- `WorkIQKnowledgeSource` now takes a
  `com.azure.search.documents.indexes.models.WorkIQKnowledgeSourceParameters`.
- Removed the offset-based `listIndexesWithSelectedProperties(List<String> select, Integer top, Integer skip, Boolean count)`
  overload from `SearchIndexClient`/`SearchIndexAsyncClient`. Use `listIndexesWithSelectedProperties()` or
  `listIndexesWithSelectedProperties(List<String> select)`.
- Changed `listIndexStatsSummary` overload parameters from `(Integer top, Integer skip, Boolean count)` to
  `(String search, Integer pageSize, ListingSearchType searchType)`.
- Changed the `KnowledgeBaseRetrievalClient`/`KnowledgeBaseRetrievalAsyncClient` `retrieve` overload from
  `retrieve(KnowledgeBaseRetrievalOptions, String)` to
  `retrieve(KnowledgeBaseRetrievalOptions, String querySourceAuthorization, String queryWorkIQSourceAuthorization)`.
- Replaced `getModelName()` with `getModel().getModelName()` on `KnowledgeBaseModelAnswerSynthesisActivityRecord`,
  `KnowledgeBaseModelQueryPlanningActivityRecord`, and `KnowledgeBaseModelWebSummarizationActivityRecord`.
- Removed the `McpServerToolInclusionMode` and `WorkIQAttribution` models.

### Bugs Fixed

- Fixed knowledge source status deserialization for compact synchronization intervals such as `1d` while preserving
  the existing Java `Duration` API.

## 12.0.2 (2026-08-18)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.58.1` to version `1.59.0`.
- Upgraded `azure-core-http-netty` from `1.16.5` to version `1.16.6`.

## 12.0.1 (2026-07-01)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.58.0` to version `1.58.1`.
- Upgraded `azure-core-http-netty` from `1.16.4` to version `1.16.5`.


## 12.1.0-beta.1 (2026-05-28)

### Features Added

- Added support for the `2026-05-01-Preview` service version.
- Added new knowledge source types: `FabricDataAgentKnowledgeSource`, `FabricOntologyKnowledgeSource`, `FileKnowledgeSource`, `IndexedSharePointKnowledgeSource`, `IndexedSqlKnowledgeSource`, `McpServerKnowledgeSource`, `RemoteSharePointKnowledgeSource`, and `WorkIQKnowledgeSource`.
- Added MCP server knowledge source types including `McpServerAuthentication`, `McpServerOutputParsing`, and `McpServerTool`.
- Added knowledge base reference types: `KnowledgeBaseFabricDataAgentReference`, `KnowledgeBaseFabricOntologyReference`, `KnowledgeBaseFileReference`, `KnowledgeBaseIndexedSharePointReference`, `KnowledgeBaseIndexedSqlReference`, `KnowledgeBaseMcpServerReference`, `KnowledgeBaseRemoteSharePointReference`, and `KnowledgeBaseWorkIQReference`.
- Added `FreshnessPolicy` model for knowledge source freshness configuration.
- Added `ContentColumnMapping` and `EmbeddingColumnMapping` models.
- Added `SharePointConnectorAppRegistration` for SharePoint connector authentication.
- Added `PurviewSensitivityLabelInfo` model.
- Added `WorkIQAttribution` model.
- Added `AssetStore` model.
- Added `failOnError`, `maxOutputDocuments`, and `enableImageServing` properties to knowledge source parameters.
- Added knowledge source params subtypes: `FabricDataAgentKnowledgeSourceParams`, `FabricOntologyKnowledgeSourceParams`, `FileKnowledgeSourceParams`, `IndexedSharePointKnowledgeSourceParams`, `IndexedSqlKnowledgeSourceParams`, `McpServerKnowledgeSourceParams`, `RemoteSharePointKnowledgeSourceParams`, and `WorkIQKnowledgeSourceParams`.
- Added `ImageServingStatistics` model for knowledge base image content retrieval.

### Breaking Changes

- Renamed `AIServices` to `AiServices`, including `getAIServices()`/`setAIServices()` to `getAiServices()`/`setAiServices()` on `KnowledgeSourceIngestionParameters`.
- Renamed `getInputTokens()`/`getOutputTokens()` to `getInputTokensCount()`/`getOutputTokensCount()` on `KnowledgeBaseModelWebSummarizationActivityRecord`.
- Changed `KnowledgeBaseRetrievalClient` and `KnowledgeBaseRetrievalAsyncClient` `retrieve()` and `retrieveWithResponse()` signatures — client is now scoped to a single knowledge base at construction; `knowledgeBaseName` parameter replaced with `KnowledgeBaseRetrievalOptions`.



## 12.0.0 (2026-04-10)

### Features Added
- Added support for the `2026-04-01` service version
- Added `KnowledgeBaseRetrievalClient` for retrieval operations on knowledge bases
- Added management types for knowledge bases, including `KnowledgeBase`, `KnowledgeBaseModel`,`KnowledgeBaseAzureOpenAIModel`, and `KnowledgeSourceReference`
- Added support for new knowledge source types such as Azure Blob, Search Index, Web, and OneLake knowledge sources
- Added knowledge base retrieval request and response models, including message content and reference metadata
- Added knowledge base activity tracking models `KnowledgeBaseActivityRecord` and `KnowledgeBaseActivityRecordType`
- Added knowledge source ingestion and status models `KnowledgeSourceIngestionParameters`, `KnowledgeSourceStatistics`, `KnowledgeSourceStatus` and `SynchronizationState`
- Added AI skill types `ChatCompletionSkill`, `ContentUnderstandingSkill`, and `DocumentIntelligenceLayoutSkill` 
- Added `AzureMachineLearningParameters` and `AzureMachineLearningVectorizer` for Azure Machine Learning integration
- Added `SearchIndexResponse` for handling search responses with knowledge base results
- Added `NativeBlobSoftDeleteDeletionDetectionPolicy` for Azure Blob Storage data source soft delete detection
- Added `VectorizableImageBinaryQuery` and `VectorizableImageUrlQuery` for image-based vector queries
- Added `DebugInfo` support for image-based queries
- Added `aliasCounter` to `SearchServiceCounters` for alias resource tracking
- Added `maxCumulativeIndexerRuntimeSeconds` to `ServiceLimits` for monitoring indexer runtime limits
- Added `LookupDocument` model for document lookup responses
- Added `AIServicesAccountIdentity` and `AIServicesAccountKey` for Azure AI Services authentication


### Breaking Changes
- Removed `EntityRecognitionSkill`, `EntityRecognitionSkillVersion`, `SentimentSkill`, and `SentimentSkillVersion`
  which were previously deprecated. Use `EntityRecognitionSkillV3` and `SentimentSkillV3` instead.


## 11.8.1 (2026-01-29)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core-serializer-json-jackson` from `1.6.2` to version `1.6.3`.
- Upgraded `azure-core-http-netty` from `1.16.2` to version `1.16.3`.
- Upgraded `azure-json` from `1.5.0` to version `1.5.1`.
- Upgraded `azure-core` from `1.57.0` to version `1.57.1`.

## 11.9.0-beta.1 (2025-11-17)

### Features Added

- Added back all service preview features dropped in `2025-09-01` service version release.
- Added optional parameter `x-ms-enable-elevated-read` for elevated read access that bypasses document-level permission checks.
- Added statistical aggregation properties to `FacetResult`: `avg`, `min`, `max`, and `cardinality` for enhanced analytics.
- Added support for new Azure OpenAI models: `gpt-5`, `gpt-5-mini`, and `gpt-5-nano`.
- Added support for `sharepoint` data source type in `SearchIndexerDataSourceType`.
- Added support for new `KnowledgeSourceKind` types: `web`, `remoteSharePoint`, `indexedSharePoint`, and `indexedOneLake`.
- Added `purviewEnabled` property to `SearchIndex` for Microsoft Purview integration.
- Added `maxCumulativeIndexerRuntimeSeconds` property to `ServiceLimits` for runtime monitoring.
- Added required `runtime` property to `SearchIndexerStatus` and `indexersRuntime` property to `ServiceStatistics`.
- Added `product` enum value to `ScoringFunctionAggregation`.
- Added enhanced knowledge source parameters: `sourceDataFields`, `searchFields`, `semanticConfigurationName` in `SearchIndexKnowledgeSourceParameters`.
- Added Azure Data Lake Storage Gen2 support with `isAdlsGen2` and `ingestionParameters` in `AzureBlobKnowledgeSourceParameters`.
- Added partial content response support (HTTP 206) for knowledge base operations.
- Added `error` property to `KnowledgeBaseActivityRecord` for enhanced error handling.
- Added enhanced knowledge source parameters: `includeReferences`, `includeReferenceSourceData`, `alwaysQuerySource`, `rerankerThreshold` in `SearchIndexKnowledgeSourceParams`.

### Breaking Changes

- **Knowledge Agent to Knowledge Base Migration**: Complete API rename from Knowledge Agent to Knowledge Base.
  - All `KnowledgeAgent*` classes renamed to `KnowledgeBase*` (e.g., `KnowledgeAgent` → `KnowledgeBase`).
  - API paths changed from `/agents` to `/knowledgebases`.
  - Client parameter `AgentNameParameter` renamed to `KnowledgeBaseNameParameter`.
  - All agent-related activity record types updated with new naming convention
- Removed deprecated Knowledge Agent classes: `KnowledgeAgentOutputConfiguration`, `KnowledgeAgentRequestLimits`, `KnowledgeAgentModel`, `KnowledgeAgentModelKind`, `KnowledgeAgentAzureOpenAIModel`.
- Removed properties from `KnowledgeSourceReference`:`includeReferences`,`includeReferenceSourceData`,`alwaysQuerySource`,`maxSubQueries`,`rerankerThreshold`
- Removed `sourceDataSelect` property from `SearchIndexKnowledgeSourceParameters`.
- Removed properties from `AzureBlobKnowledgeSourceParameters`: `identity`, `embeddingModel`, `chatCompletionModel`, `ingestionSchedule`, `disableImageVerbalization`.

- Updated `RescoringOptions` to match what was changed in `11.8.0` release.
    - `isEnableRescoring` -> `isRescoringEnabled`
    - `setEnableRescoring` -> `setRescoringEnabled`
- Changed `RankingOrder.RE_RANKER_SCORE` to `RankingOrder.RERANKER_SCORE`.
- Changed `SearchOptions.getDebug` and `.setDebug` to `.getDebugMode` and `.setDebugMode`.
- Default `SearchServiceVersion` changed from `2025_09_01` to `V2025_08_01_PREVIEW`.

### Bugs Fixed

- Fixed a bug where multiple iterations / subscriptions of `SearchPagedFlux` and `SearchPagedIterable` would return the
  same first page result of the initial iteration / subscription.

## 11.8.0 (2025-10-10)

### Features Added

- Added support for `2025-09-01` service version.
    - Support for reranker boosted scores in search results and the ability to sort results on either reranker or reranker
      boosted scores in `SemanticConfiguration.rankingOrder`.
    - Support for `VectorSearchCompression.RescoringOptions` to configure how vector compression handles the original
      vector when indexing and how vectors are used during rescoring.
    - Added `SearchIndex.description` to provide a textual description of the index.
    - Support for `LexicalNormalizer` when defining `SearchIndex`, `SimpleField`, and `SearchableField` and the ability to
      use it when analyzing text with `SearchIndexClient.analyzeText` and `SearchIndexAsyncClient.analyzeText`.
    - Support `DocumentIntelligenceLayoutSkill` skillset skill and `OneLake` `SearchIndexerDataSourceConnection` data source.
    - Support for `QueryDebugMode` in searching to retrieve detailed information about search processing. Only `vector` is
      supported for `QueryDebugMode`.

### Breaking Changes

- All features from `11.8.0-beta.x` versions that weren't GA'd in `2025-09-01` were removed.
- `VectorSearchCompression.rerankWithOriginalVectors` and `VectorSearchCompression.defaultOversampling` don't work with
  `2025-09-01` and were replaced by `VectorSearchCompression.RescoringOptions.enabledRescoring` and
  `VectorSearchCompression.RescoringOptions.defaultOversampling`. If using `2024-07-01` continue using the old properties,
  otherwise if using `2025-09-01` use the new properties in `RescoringOptions`.

### Other Changes

- Upgraded `azure-core` from `1.56.1` to version `1.57.0`.
- Upgraded `azure-core-http-netty` from `1.16.1` to version `1.16.2`.
- Upgraded `azure-core-serializer-json-jackson` from `1.6.1` to version `1.6.2`.

## 11.7.10 (2025-09-25)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core-http-netty` from `1.16.0` to version `1.16.1`.
- Upgraded `azure-core` from `1.56.0` to version `1.56.1`.
- Upgraded `azure-core-serializer-json-jackson` from `1.6.0` to version `1.6.1`.

## 11.8.0-beta.8 (2025-09-05)

### Features Added

- Support for `2025-08-01-Preview` service version.
  - Added support for Knowledge Agent knowledge sources.
  - Added support for Knowledge Agent answer synthesis.
  - Added `VectorFilterMode.STRICT_POST_FILTER`.

### Breaking Changes

- Dropped support for `2025-05-01-Preview` service version.
- Knowledge Agent target indexes were removed as `2025-08-01-Preview` replaced that concept with knowledge sources,
  a richer concept that allows for knowledge agent to consume information from more than just Search indexes.

## 11.7.9 (2025-08-21)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.55.5` to version `1.56.0`.
- Upgraded `azure-core-http-netty` from `1.15.13` to version `1.16.0`.
- Upgraded `azure-core-serializer-json-jackson` from `1.5.10` to version `1.6.0`.

## 11.7.8 (2025-07-29)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.55.4` to version `1.55.5`.
- Upgraded `azure-core-http-netty` from `1.15.12` to version `1.15.13`.
- Upgraded `azure-core-serializer-json-jackson` from `1.5.9` to version `1.5.10`.

## 11.7.7 (2025-06-11)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.55.3` to version `1.55.4`.
- Upgraded `azure-core-http-netty` from `1.15.11` to version `1.15.12`.
- Upgraded `azure-core-serializer-json-jackson` from `1.5.8` to version `1.5.9`.

## 11.8.0-beta.7 (2025-05-16)

### Features Added

- Added new `KnowledgeAgent` apis to index clients and introduced new `SearchKnowledgeAgentClient` for managing and querying Knowledge Agents,
enabling multi-index grounding for agentic retrieval.
- Added a method overloads for search client operations to include the `querySourceAuthentication` parameter, allowing users to specify the authentication method for the query source.
- Added a `resync` method to indexer clients to resync selective options from the data source to be re-ingested by the indexer.
- Added `permissionFilter` to Field Builder annotations, indication whether a field should be used as a permission filter.
- Added `rerankerBoostedScore` to `SemanticSearchResult` and updated `SemanticConfiguration` with a new `rankingOrder` property.
- Introduced new skill `ChatCompletionSkill` that integrates with Azure AI Foundry.
- Enhanced `DocumentIntelligenceLayoutSkill` with new properties: `ChunkingProperties`, `ExtractionOptions`, and `OutputFormat`.
- Added `IndexerPermissionOptions` to `SearchIndexerDataSourceConnection` to support ingestion of various types of permission data.
- Introduced sub-field vector support (multi-vectors) via `VectorQuery.Fields`, and added new query option `VectorQuery.PerDocumentVectorLimit`.

## 11.8.0-beta.6 (2025-04-17)

### Features Added

- Introduced new api `getIndexStatsSummary` into `SearchIndexClient` and `SearchIndexAsyncClient` to enable the retrieval of index stats summary.
- Introduced `flightingOptIn` field onto `SemanticConfiguration` to enable flighting opt-in for semantic search.

### Other Changes

- Binary Quantization now supports configuring `rescoringOptions` to `true` with `rescoreStorageMethod` set to `discardOriginals`.

## 11.7.6 (2025-03-24)

### Other Changes

#### Dependency Updates

- Upgraded `azure-json` from `1.4.0` to version `1.5.0`.
- Upgraded `azure-core-http-netty` from `1.15.10` to version `1.15.11`.
- Upgraded `azure-core-serializer-json-jackson` from `1.5.7` to version `1.5.8`.
- Upgraded `azure-core` from `1.55.2` to version `1.55.3`.

## 11.7.5 (2025-02-25)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core-http-netty` from `1.15.7` to version `1.15.10`.
- Upgraded `azure-core-serializer-json-jackson` from `1.5.4` to version `1.5.7`.
- Upgraded `azure-json` from `1.3.0` to version `1.4.0`.
- Upgraded `azure-core` from `1.54.1` to version `1.55.2`.

## 11.8.0-beta.5 (2025-02-18)

### Bugs Fixed

- Fixed bug that made 2024-11-01-preview service version inaccessible.

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.54.1` to version `1.55.1`.
- Upgraded `azure-core-http-netty` from `1.15.7` to version `1.15.9`.
- Upgraded `azure-core-serializer-json-jackson` from `1.5.4` to version `1.5.6`.

## 11.7.4 (2024-12-04)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.53.0` to version `1.54.1`.
- Upgraded `azure-core-http-netty` from `1.15.5` to version `1.15.7`.
- Upgraded `azure-core-serializer-json-jackson` from `1.5.2` to version `1.5.4`.

## 11.8.0-beta.4 (2024-11-22)

### Bugs Fixed

 - Fixed bug in the serialization of `SearchDocumentsResult` `debuginfo` property.
 - Fixed missing properties bug in `SemanticSearchResults`.
   - Added missing properties `debugInfo` and `semanticQueryRewritesResultType`.

## 11.8.0-beta.3 (2024-11-20)

### Bugs Fixed

- Fixed a bug where `SearchOptions` was missing setters for `QueryDebugMode`, `QueryLanguage`, and `QuerySpellerType`.

## 11.8.0-beta.2 (2024-11-18)

### Features Added 

- `FacetResults` is now a recursive data structure to support hierarchical aggregation and facet filtering.
- `QueryAnswer` now supports a `maxCharLength` option to limit the character length of the answer.
- `QueryCaption` now supports a `maxCharLength` option to limit the character length of the caption.
- `VectorizableTextQuery` now supports a `queryRewrites` option to specify the number query rewrites the service will generate.
- `SemanticSearchOptions` now supports a `queryRewrites` option to specify the number query rewrites the service will generate.
- `VectorSearchCompression` now supports configuring the `rescoringOptions`.
- `IndexingParametersConfiguration` now supports two additional options for `MarkdownParsingSubmode` and `MarkdownHeaderDepth`.
- Added a new skill: `DocumentIntelligenceLayoutSkill` that extracts content and layout information (as markdown), via Azure AI Services, from files within the enrichment pipeline.
- Added 2 subtypes of `CognitiveServiceAccounts`: `AzureCognitiveServiceAccount` and `AzureCognitiveServiceAccountKey`.

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.52.0` to version `1.54.1`.
- Upgraded `azure-core-http-netty` from `1.15.4` to version `1.15.7`.
- Upgraded `azure-core-serializer-json-jackson` from `1.5.1` to version `1.5.4`.

## 11.7.3 (2024-10-27)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core-http-netty` from `1.15.4` to version `1.15.5`.
- Upgraded `azure-core-serializer-json-jackson` from `1.5.1` to version `1.5.2`.
- Upgraded `azure-core` from `1.52.0` to version `1.53.0`.

## 11.7.2 (2024-09-27)

### Other Changes

#### Dependency Updates

- Upgraded `azure-json` from `1.2.0` to version `1.3.0`.
- Upgraded `azure-core-http-netty` from `1.15.3` to version `1.15.4`.
- Upgraded `azure-core-serializer-json-jackson` from `1.5.0` to version `1.5.1`.
- Upgraded `azure-core` from `1.51.0` to version `1.52.0`.

## 11.8.0-beta.1 (2024-09-23)

### Features Added

- `VectorSearchCompression` now supports `truncationDimension` which allows for specifying the number of dimensions to 
  truncate vectors to.
- `SplitSkill` now supports tokenization.
- `VectorQuery` now supports `filterOverride` which allow for vector queries to override the broader SearchRequest.filter to allow for vector queries to have more specific configurations
- `DocumentDebugInfo` is extended with vector scores for the result.

### Other Changes

- Migrate Search test from local auth to Microsoft Entra authentication.

#### Dependency Updates

- Upgraded `azure-core` from `1.51.0` to version `1.52.0`.
- Upgraded `azure-core-http-netty` from `1.15.3` to version `1.15.4`.
- Upgraded `azure-core-serializer-json-jackson` from `1.5.` to version `1.5.1`.
- Upgraded `azure-json` from `1.2.0` to version `1.3.0`.

## 11.7.1 (2024-08-24)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core-serializer-json-jackson` from `1.4.14` to version `1.5.0`.
- Upgraded `azure-core` from `1.50.0` to version `1.51.0`.
- Upgraded `azure-core-http-netty` from `1.15.2` to version `1.15.3`.
- Upgraded `azure-json` from `1.1.0` to version `1.2.0`.

## 11.7.0 (2024-07-17)

### Features Added

- Added support for `2024-07-01` service version.
- `SemanticSearchOptions` now supports `semanticQuery`, which allows for specifying a semantic query that is only used
  for semantic reranking.
- `VectorQuery` now supports `oversampling` and `weight`, which allows for specifying richer configurations on how
  vector queries affect search results.
- Added support for `VectorizableTextQuery`, which allows for passing a text-based query that is vectorized service-side
  by `VectorSearchVectorizer`s configured on the index so that vectorization doesn't need to happen before querying.
- Added support for "bring your own endpoint" with `VectorSearchVectorizer`, with implementations `AzureOpenAIVectorizer`
  and `WebApiVectorizer`. This enables the service to use a user-provided configuration for vectorizing text, rather 
  than requiring all client-side calls to vectorize before querying, allowing for easier standardization of vectorization.
- Added support for compression with `VectorSearchCompression`, with implementations `BinaryQuantizationCompression`
  and `ScalarQuantizationCompression`. This allows for reducing the size of vectors in the index, which can reduce
  storage costs and improve querying performance.
- Added support for `VectorEncodingFormat`, which allows for specifying the encoding format of the vector data.
- Added support for `AzureOpenAIEmbeddingSkill`, which is a skill that uses the Azure OpenAI service to create text 
  embeddings during indexing.
- Added support for index projections with `SearchIndexerIndexProjection`, which allows for specifying how indexed 
  documents are projected in the index (or indexes).
- Added support for "narrow" types in `SearchFieldDataType`. This allows for specifying smaller types for vector fields
  to reduce storage costs and improve querying performance.
- Added support for `SearchIndexerDataIdentity`, which allows for specifying the identity for the data source for the 
  indexer.
- `SearchField` and `SearchableField` now support `stored` and `vectorEncodingFormat` configurations. `stored` allows
  for specifying behaviors on how the index will retain vector data (enabling the ability to reduce storage costs), and
  `vectorEncodingFormat` allows for specifying the encoding format of the vector data.
- `OcrSkill` now supports `OcrLineEnding`, which allows for specifying the line ending character used by the OCR skill.
- `SplitSkill` now supports `maximumPagesToTake` and `pageOverlapLength`, which allows for specifying how the split
  skill behaves when splitting documents into pages.
- `SearchServiceLimits` now supports `maxStoragePerIndexInBytes`, which shows the maximum storage allowed per index.

### Breaking Changes

- All service concepts that have been in preview but not included in the `2024-07-01` GA have been removed. This
  includes concepts such as index aliases, normalizers, Azure Machine Learning skills, hybrid search, and more.

### Other Changes

- All polymorphic models now expose their discriminator value through a getter, where the getter is named after the
  discriminator property such as `getOdataType()`. Super most polymorphic classes are no longer `abstract` to allow for
  direct instantiation of the class.

#### Dependency Updates

- Upgraded `azure-core` from `1.49.1` to version `1.50.0`.
- Upgraded `azure-core-http-netty` from `1.15.1` to version `1.15.2`.
- Upgraded `azure-core-serializer-json-jackson` from `1.4.13` to version `1.4.14`.

## 11.6.6 (2024-06-27)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core-serializer-json-jackson` from `1.4.12` to version `1.4.13`.
- Upgraded `azure-core` from `1.49.0` to version `1.49.1`.
- Upgraded `azure-core-http-netty` from `1.15.0` to version `1.15.1`.

## 11.6.5 (2024-05-28)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core-serializer-json-jackson` from `1.4.11` to version `1.4.12`.
- Upgraded `azure-core` from `1.48.0` to version `1.49.0`.
- Upgraded `azure-core-http-netty` from `1.14.2` to version `1.15.0`.

## 11.7.0-beta.3 (2024-05-07)

### Features Added

- Added support for `Byte[]` and `List<Byte>` in `FieldBuilder`
- Added support for `HybridSearch`
- Index models added: `AIServicesVisionParameters`, `AIServicesVisionVectorizer`, `AIStudioModelCatalogName`,
  `AzureMachineLearningParameters`, `AzureMachineLearningVectorizer`, `AzureOpenAIModelName`, `VectorEncodingFormat`,
 `VisionVectorizeSkill`
- Search models added: `HybridCountAndFacetMode`, `HybridSearch`, `SearchScoreThreshold`, `VectorSimilarityThreshold`, 
 `VectorThreshold`, `VectorThresholdKind`, `VectorizableImageBinaryQuery`, `VectorizableImageUrlQuery`

### Other Changes

- Sample added for creating a vector fields index with reduced dimensions.

#### Dependency Updates

- Upgraded `azure-core` from `1.48.0` to version `1.49.0`.
- Upgraded `azure-core-http-netty` from `1.14.2` to version `1.15.0`.
- Upgraded `azure-core-serializer-json-jackson` from `1.4.11` to version `1.4.12`.

## 11.6.4 (2024-04-23)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.47.0` to version `1.48.0`.
- Upgraded `azure-core-http-netty` from `1.14.1` to version `1.14.2`.
- Upgraded `azure-core-serializer-json-jackson` from `1.4.10` to version `1.4.11`.

## 11.6.3 (2024-03-20)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core-serializer-json-jackson` from `1.4.9` to version `1.4.10`.
- Upgraded `azure-core` from `1.46.0` to version `1.47.0`.
- Upgraded `azure-core-http-netty` from `1.14.0` to version `1.14.1`.

## 11.7.0-beta.2 (2024-03-11)

### Features Added

- Added support for the java types `Byte` and `Short` to FieldBuilder.
- Added support for "isStored" annotation to FieldBuilder.
- Added `VectorSearchCompressionConfiguration` to `VectorSearch`

### Breaking Changes

- Replaced `SearchErrorException` with `ErrorResponseException`

### Other Changes

#### Dependency Updates

- Upgraded `azure-core-serializer-json-jackson` to version `1.4.10`.
- Upgraded `azure-core-http-netty` to version `1.14.1`.
- Upgraded `azure-core` to version `1.47.0`.

## 11.6.2 (2024-02-22)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.45.1` to version `1.46.0`.
- Upgraded `azure-core-http-netty` from `1.13.11` to version `1.14.0`.

## 11.7.0-beta.1 (2024-02-09)

### Features Added

- Exposing HttpPipeline within clients.

### Other Changes

- Rebranding Azure Cognitive Search to Azure AI Search within the SDK.
- Updated JavaDoc to assist with developer experience.
- Sample added to show how to maintain a consistent sessionId across multiple requests.

## 11.6.1 (2023-12-06)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core-serializer-json-jackson` from `1.4.7` to version `1.4.8`.
- Upgraded `azure-core-http-netty` from `1.13.10` to version `1.13.11`.
- Upgraded `azure-core` from `1.45.0` to version `1.45.1`.

## 11.6.0 (2023-11-13)

### Features Added

- Support for `VectorQuery` and configuring a `SearchIndex` for vector query and vector `SearchField`.
- Support for semantic search and configuring a `SearchIndex` semantic searching.
- Added `EntityLinkingSkill`, `PiiDetectionSkill`, a new version of `EntityRecognitionSkill` and support for setting 
  which version to use, and a new version of `SentimentSkill` and support for setting which version to use.

### Breaking Changes

- Deprecated `V1` version of `EntityRecognitionSkill` and `SentimentSkill` as these are deprecated on the service.
- Replaced Jackson Databind annotations with `azure-json` functionality for Search service models.

### Other Changes

#### Dependency Updates

- Upgraded `azure-core-http-netty` from `1.13.9` to version `1.13.10`.
- Upgraded `azure-core-serializer-json-jackson` from `1.4.6` to version `1.4.7`.
- Upgraded `azure-core` from `1.44.1` to version `1.45.0`.

## 11.5.12 (2023-10-20)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core-http-netty` from `1.13.7` to version `1.13.9`.
- Upgraded `azure-core-serializer-json-jackson` from `1.4.4` to version `1.4.6`.
- Upgraded `azure-core` from `1.43.0` to version `1.44.1`.

## 11.6.0-beta.10 (2023-10-12)

### Features Added

- `SemanticQuery` has been added to `SearchOptions`, allowing the setting of a separate search query that will be solely 
  used for semantic reranking, semantic captions and semantic answers.

### Breaking Changes

- `SearchQueryVector` model has been replaced by `VectorQuery`.
- `SearchOptions` instance method `SearchOptions setVectors(List<SearchQueryVector>)` has been replaced by `SearchOptions setVectorQueries(List<VectorQuery>)`.
- `SearchOptions` instance method `SearchOptions setVectors(SearchQueryVector...)` has been replaced by `SearchOptions setVectorQueries(VectorQuery...)`.
- `SearchOptions` instance method `List<SearchQueryVector> getVectors()` has been replaced by `List<VectorQuery> getVectorQueries()`.
- `VectorSearch` instance property `List<VectorSearchAlgorithmConfiguration> algorithmConfigurations` has been replaced by properties `List<VectorSearchProfile> profiles`, 
  `List<VectorSearchAlgorithmConfiguration> algorithms`, and `List<VectorSearchVectorizer> vectorizers`.

### Other Changes

- Added additional models to support vector search.
- Updated vector search samples to use `VectorQuery`.

#### Dependency Updates

- Upgraded `azure-core-http-netty` from `1.13.7` to version `1.13.8`.
- Upgraded `azure-core-serializer-json-jackson` from `1.4.4` to version `1.4.5`.
- Upgraded `azure-core` from `1.43.0` to version `1.44.0`.

## 11.5.11 (2023-09-22)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core-http-netty` from `1.13.6` to version `1.13.7`.
- Upgraded `azure-core-serializer-json-jackson` from `1.4.3` to version `1.4.4`.
- Upgraded `azure-core` from `1.42.0` to version `1.43.0`.

## 11.6.0-beta.9 (2023-09-15)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core-http-netty` from `1.13.6` to version `1.13.7`.
- Upgraded `azure-core-serializer-json-jackson` from `1.4.3` to version `1.4.4`.
- Upgraded `azure-core` from `1.42.0` to version `1.43.0`.

## 11.5.10 (2023-08-18)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core-serializer-json-jackson` from `1.4.2` to version `1.4.3`.
- Upgraded `azure-core-http-netty` from `1.13.5` to version `1.13.6`.
- Upgraded `azure-core` from `1.41.0` to version `1.42.0`.

## 11.6.0-beta.8 (2023-08-11)

### Features Added

- Added FieldBuilder support for float data types.
- Added support for multi-vector searches.
- Adjusted method for setting `fields` in `SearchQueryVector` from `SearchQueryVector setFields(String)` to `SearchQueryVector setFields(String...)` for convenience.

### Breaking Changes

- `SearchOptions` method `SearchOptions setVector(SearchQueryVector)` has been replaced with `SearchOptions setVectors(SearchQueryVector...)` and `SearchOptions setVectors(List<SearchQueryVector>)`
- `SearchOptions` method `SearchQueryVector getVector()` has been replaced with `List<SearchQueryVector> getVectors()`

### Other Changes

- Added sample for multi-vector search.

#### Dependency Updates

- Upgraded `azure-core-http-netty` from `1.13.5` to version `1.13.6`.
- Upgraded `azure-core-serializer-json-jackson` from `1.4.2` to version `1.4.3`.
- Upgraded `azure-core` from `1.41.0` to version `1.42.0`.

## 11.5.9 (2023-07-25)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core-http-netty` from `1.13.4` to version `1.13.5`.
- Upgraded `azure-core-serializer-json-jackson` from `1.4.1` to version `1.4.2`.
- Upgraded `azure-core` from `1.40.0` to version `1.41.0`.

## 11.6.0-beta.7 (2023-07-11)

### Features Added

- Added support for [Vector Search](https://learn.microsoft.com/azure/search/vector-search-overview) ([Examples](https://github.com/Azure/azure-sdk-for-java/blob/main/sdk/search/azure-search-documents/src/samples/java/com/azure/search/documents/VectorSearchExample.java)).

### Breaking Changes

- Deprecated `EntityRecognitionSkillVersion.V1` and `SentimentSkillVersion.V1`, and corresponding constructors in
  `EntityRecognitionSkill` and `SentimentSkill`, use `EntityRecognitionSkillVersion.V3` and `SentimentSkillVersion.V3`
  instead. See [Cognitive Search skill deprecated](https://learn.microsoft.com/azure/search/cognitive-search-skill-deprecated) 
  for more details.

### Other Changes

- Migrate test recordings to assets repo.

## 11.5.8 (2023-06-09)

### Other Changes

- Properly set Index and Search Analyzer names in FieldBuilder

#### Dependency Updates

- Upgraded `azure-core` from `1.39.0` to version `1.40.0`.
- Upgraded `azure-core-serializer-json-jackson` from `1.4.0` to version `1.4.1`.
- Upgraded `azure-core-http-netty` from `1.13.3` to version `1.13.4`.

## 11.5.7 (2023-05-23)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core-http-netty` from `1.13.2` to version `1.13.3`.
- Upgraded `azure-core` from `1.38.0` to version `1.39.0`.
- Upgraded `azure-core-serializer-json-jackson` from `1.3.1` to version `1.4.0`.

## 11.6.0-beta.6 (2023-05-15)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.38.0` to version `1.39.0`.
- Upgraded `azure-core-http-netty` from `1.13.2` to version `1.13.3`.
- Upgraded `azure-core-serializer-json-jackson` from `1.3.1` to version `1.4.0`.
- Upgraded `azure-json` from `1.0.0` to version `1.0.1`.

## 11.5.6 (2023-04-21)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.37.0` to version `1.38.0`.
- Upgraded `azure-core-http-netty` from `1.13.1` to version `1.13.2`.
- Upgraded `azure-core-serializer-json-jackson` from `1.3.0` to version `1.3.1`.

## 11.5.5 (2023-03-16)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core-http-netty` from `1.13.0` to version `1.13.1`.
- Upgraded `azure-core-serializer-json-jackson` from `1.2.25` to version `1.3.0`.
- Upgraded `azure-core` from `1.36.0` to version `1.37.0`.

## 11.6.0-beta.5 (2023-02-13)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.35.0` to version `1.36.0`.
- Upgraded `azure-core-http-netty` from `1.12.8` to version `1.13.0`.
- Upgraded `azure-core-serializer-json-jackson` from `1.2.24` to version `1.2.25`.

## 11.5.4 (2023-02-13)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.35.0` to version `1.36.0`.
- Upgraded `azure-core-http-netty` from `1.12.8` to version `1.13.0`.
- Upgraded `azure-core-serializer-json-jackson` from `1.2.24` to version `1.2.25`.

## 11.6.0-beta.4 (2023-01-13)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.34.0` to version `1.35.0`.
- Upgraded `azure-core-http-netty` from `1.12.7` to version `1.12.8`.
- Upgraded `azure-core-serializer-json-jackson` from `1.2.23` to version `1.2.24`.

## 11.5.3 (2023-01-12)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.34.0` to version `1.35.0`.
- Upgraded `azure-core-http-netty` from `1.12.7` to version `1.12.8`.
- Upgraded `azure-core-serializer-json-jackson` from `1.2.23` to version `1.2.24`.

## 11.6.0-beta.3 (2022-11-11)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.33.0` to version `1.34.0`.
- Upgraded `azure-core-http-netty` from `1.12.6` to version `1.12.7`.
- Upgraded `azure-core-serializer-json-jackson` from `1.2.22` to version `1.2.23`.

## 11.5.2 (2022-11-10)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.33.0` to version `1.34.0`.
- Upgraded `azure-core-http-netty` from `1.12.6` to version `1.12.7`.
- Upgraded `azure-core-serializer-json-jackson` from `1.2.22` to version `1.2.23`.

## 11.6.0-beta.2 (2022-10-12)

### Bugs Fixed

- [Bug fix for incorrect JSON property names](https://github.com/Azure/azure-sdk-for-java/pull/31388)
- 
### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.32.0` to version `1.33.0`.
- Upgraded `azure-core-http-netty` from `1.12.5` to version `1.12.6`.
- Upgraded `azure-core-serializer-json-jackson` from `1.2.21` to version `1.2.22`.

## 11.5.1 (2022-10-12)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.32.0` to version `1.33.0`.
- Upgraded `azure-core-http-netty` from `1.12.5` to version `1.12.6`.
- Upgraded `azure-core-serializer-json-jackson` from `1.2.21` to version `1.2.22`.

## 11.6.0-beta.1 (2022-09-06)

### Features Added

- All features from the `11.5.x` betas that weren't included in `11.5.0`.

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.31.0` to version `1.32.0`.
- Upgraded `azure-core-http-netty` from `1.12.4` to version `1.12.5`.
- Upgraded `azure-core-serializer-json-jackson` from `1.2.20` to version `1.2.21`.

## 11.5.0 (2022-09-06)

### Features Added

- Added multi-cloud support via `SearchAudience` to allow users to select the Azure cloud where the resource is located. ([#30331](https://github.com/Azure/azure-sdk-for-java/pull/30331))
- Added interfaces from `com.azure.core.client.traits` to `SearchIndexerClientBuilder`, `SearchIndexClientBuilder`
  and `SearchClientBuilder`.

### Other Changes

- Doesn't include other features added in the `11.5.x` betas. To continue using those features upgrade to `11.6.0-beta.1`.

#### Dependency Updates

- Upgraded `azure-core` from `1.31.0` to version `1.32.0`.
- Upgraded `azure-core-http-netty` from `1.12.4` to version `1.12.5`.
- Upgraded `azure-core-serializer-json-jackson` from `1.2.20` to version `1.2.21`.

## 11.4.13 (2022-08-19)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.30.0` to version `1.31.0`.
- Upgraded `azure-core-http-netty` from `1.12.3` to version `1.12.4`.
- Upgraded `azure-core-serializer-json-jackson` from `1.2.19` to version `1.2.20`.

## 11.5.0-beta.12 (2022-08-17)

### Features Added

- Added multi-cloud support via `SearchAudience` to allow users to select the Azure cloud where the resource is located. ([#30331](https://github.com/Azure/azure-sdk-for-java/pull/30331))
- Added new languages to `ImageAnalysisSkillLanguage` and `OcrSkillLanguage`. ([#30363](https://github.com/Azure/azure-sdk-for-java/pull/30363))

### Other Changes

- Added fluent setter overloads to subclasses that return the subclass type instead of the super class type
  allowing for fluent calls to maintain type instead of requiring a type cast.

#### Dependency Updates

- Upgraded `azure-core` from `1.30.0` to version `1.31.0`.
- Upgraded `azure-core-http-netty` from `1.12.3` to version `1.12.4`.
- Upgraded `azure-core-serializer-json-jackson` from `1.2.19` to version `1.2.20`.

## 11.5.0-beta.11 (2022-07-01)

### Features Added

- Added support for `LexicalNormalizer`s in `SimpleField` and `SearchableField` annotations.

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.29.1` to version `1.30.0`.
- Upgraded `azure-core-http-netty` from `1.12.2` to version `1.12.3`.
- Upgraded `azure-core-serializer-json-jackson` from `1.2.18` to version `1.2.19`.

## 11.4.12 (2022-07-01)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.29.1` to version `1.30.0`.
- Upgraded `azure-core-http-netty` from `1.12.2` to version `1.12.3`.
- Upgraded `azure-core-serializer-json-jackson` from `1.2.18` to version `1.2.19`.

## 11.5.0-beta.10 (2022-06-07)

### Bugs Fixed

- Fixed a bug where a custom `ObjectSerializer`'s output wasn't being respected in regard to null field values. ([#29238](https://github.com/Azure/azure-sdk-for-java/pull/29238))

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.28.0` to version `1.29.1`.
- Upgraded `azure-core-http-netty` from `1.12.0` to version `1.12.2`.
- Upgraded `azure-core-serializer-json-jackson` from `1.2.16` to version `1.2.18`.

## 11.4.11 (2022-06-07)

### Bugs Fixed

- Fixed a bug where a custom `ObjectSerializer`'s output wasn't being respected in regard to null field values. ([#29238](https://github.com/Azure/azure-sdk-for-java/pull/29238))

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.28.0` to version `1.29.1`.
- Upgraded `azure-core-http-netty` from `1.12.0` to version `1.12.2`.
- Upgraded `azure-core-serializer-json-jackson` from `1.2.16` to version `1.2.18`.

## 11.4.10 (2022-05-12)

### Other Changes

#### Dependency Updates
- Upgraded `azure-core` from `1.27.0` to version `1.28.0`.
- Upgraded `azure-core-http-netty` from `1.11.9` to version `1.12.0`.
- Upgraded `azure-core-serializer-json-jackson` from `1.2.15` to version `1.2.16`.

## 11.5.0-beta.9 (2022-05-10)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.27.0` to version `1.28.0`.
- Upgraded `azure-core-http-netty` from `1.11.9` to version `1.12.0`.
- Upgraded `azure-core-serializer-json-jackson` from `1.2.15` to version `1.2.16`.

## 11.5.0-beta.8 (2022-04-08)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.26.0` to version `1.27.0`.
- Upgraded `azure-core-http-netty` from `1.11.8` to version `1.11.9`.
- Upgraded `azure-core-serializer-json-jackson` from `1.2.14` to version `1.2.15`.

## 11.4.9 (2022-04-08)

### Other Changes

#### Dependency Updates
- Upgraded `azure-core` from `1.26.0` to version `1.27.0`.
- Upgraded `azure-core-http-netty` from `1.11.8` to version `1.11.9`.
- Upgraded `azure-core-serializer-json-jackson` from `1.2.14` to version `1.2.15`.

## 11.5.0-beta.7 (2022-03-10)

### Features Added

- Added support to create, update and delete aliases via the `SearchIndexClient`.

### Other Changes

- Updated all `ClientLogger`s to be static constants instead of instance variables.

#### Dependency Updates

- Upgraded `azure-core` from `1.25.0` to version `1.26.0`.
- Upgraded `azure-core-http-netty` from `1.11.7` to version `1.11.8`.
- Upgraded `azure-core-serializer-json-jackson` from `1.2.13` to version `1.2.14`.

## 11.4.8 (2022-03-10)

### Other Changes

- Updated all `ClientLogger`s to be static constants instead of instance variables.

#### Dependency Updates

- Upgraded `azure-core` from `1.25.0` to version `1.26.0`.
- Upgraded `azure-core-http-netty` from `1.11.7` to version `1.11.8`.
- Upgraded `azure-core-serializer-json-jackson` from `1.2.13` to version `1.2.14`.

## 11.5.0-beta.6 (2022-02-08)

### Features Added

- Added `Unk` as an `OcrSkillLanguage` value. The values are used to set the default language code for the 
  [OCR cognitive skill](https://docs.microsoft.com/azure/search/cognitive-search-skill-ocr).
- Support for [`AzureMachineLearningSkill`](https://docs.microsoft.com/azure/search/cognitive-search-aml-skill). The 
  AML skill allows you to extend AI enrichment with a custom [Azure Machine Learning](https://docs.microsoft.com/azure/machine-learning/overview-what-is-azure-machine-learning) 
  (AML) model. Once an AML model is [trained and deployed](https://docs.microsoft.com/azure/machine-learning/concept-azure-machine-learning-architecture#workspace), 
  an AML skill integrates it into AI enrichment.
- Added interfaces from `com.azure.core.client.traits` to `SearchIndexerClientBuilder`, `SearchIndexClientBuilder` 
  and `SearchClientBuilder`

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.24.1` to version `1.25.0`.
- Upgraded `azure-core-http-netty` from `1.11.6` to version `1.11.7`.
- Upgraded `azure-core-serializer-json-jackson` from `1.2.12` to version `1.2.13`.

## 11.4.7 (2022-02-08)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.24.1` to version `1.25.0`.
- Upgraded `azure-core-http-netty` from `1.11.6` to version `1.11.7`.
- Upgraded `azure-core-serializer-json-jackson` from `1.2.12` to version `1.2.13`.

## 11.4.6 (2022-01-24)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.22.0` to version `1.24.1`.
- Upgraded `azure-core-http-netty` from `1.11.2` to version `1.11.6`.
- Upgraded `azure-core-serializer-json-jackson` from `1.2.9` to version `1.2.12`.

## 11.5.0-beta.5 (2021-11-24)

### Features Added

- Added support for [Semantic Search](https://docs.microsoft.com/azure/search/semantic-search-overview). `SearchOptions` 
  now support specifying `SemanticSettings` to influence the search behavior.

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.21.0` to version `1.22.0`.
- Upgraded `azure-core-http-netty` from `1.11.1` to version `1.11.2`.
- Upgraded `azure-core-serializer-json-jackson` from `1.2.8` to version `1.2.9`.

## 11.4.5 (2021-11-15)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` from `1.21.0` to version `1.22.0`.
- Upgraded `azure-core-http-netty` from `1.11.1` to version `1.11.2`.
- Upgraded `azure-core-serializer-json-jackson` from `1.2.8` to version `1.2.9`.

## 11.4.4 (2021-10-13)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` and other dependencies for the library.
- 
## 11.5.0-beta.4 (2021-10-12)

### Features Added

- Added APIs to [reset documents](https://docs.microsoft.com/azure/search/search-howto-run-reset-indexers#reset-docs-preview) 
  and [skills](https://docs.microsoft.com/azure/search/search-howto-run-reset-indexers#reset-skills-preview).

### Breaking Changes

- Renamed `QueryAnswer` to `QueryAnswerType`, `QueryCaption` to `QueryCaptionType`, and `QuerySpeller` to `QuerySpellerType`.
- Renamed `SearchOptions` `queryCaptionHighlight` to `queryCaptionHighlightEnabled`.

### Other Changes

#### Dependency Updates

- Updated `azure-core` from `1.20.0` to `1.21.0`.
- Updated `azure-core-http-netty` from `1.11.0` to `1.11.1`.
- Updated `azure-core-serializer-json-jackson` from `1.2.7` to `1.2.8`.

## 11.4.3 (2021-09-09)

### Other Changes

#### Dependency Updates

- Upgraded `azure-core` and other dependencies for the library.

## 11.5.0-beta.3 (2021-09-08)

### Features Added

- Added `CreateOrUpdateDataSourceConnectionOptions`, `CreateOrUpdateIndexerOptions`, and `CreateOrUpdateSkillsetOptions`
  to support passing new parameters to REST API calls.
- Added support for `LexicalNormalizerName` in `AnalyzeTextOptions`.
- Added `queryCaptionHighlight` to `SearchOptions`.

### Breaking Changes

- Renamed `Captions` to `QueryCaption`.
- Exceptions are now thrown in `EntityRecognitionSkill` and `SentimentSkill` when properties are being set in unsupported
  skill versions.

### Other Changes

#### Dependency Updates

- Updated `azure-core` from `1.19.0` to `1.20.0`.
- Updated `azure-core-http-netty` from `1.10.2` to `1.11.0`.
- Updated `azure-core-serializer-json-jackson` from `1.2.6` to `1.2.7`.

## 11.5.0-beta.2 (2021-08-11)

### Features Added

- Added support for indexer caching.

### Dependency Updates

- Updated `azure-core` from `1.18.0` to `1.19.0`.
- Updated `azure-core-http-netty` from `1.10.1` to `1.10.2`.
- Updated `azure-core-serializer-json-jackson` from `1.2.5` to `1.2.6`.

## 11.4.2 (2021-08-11)

### Dependency Updates

- Updated `azure-core` from `1.18.0` to `1.19.0`.
- Updated `azure-core-http-netty` from `1.10.1` to `1.10.2`.
- Updated `azure-core-serializer-json-jackson` from `1.2.5` to `1.2.6`.

## 11.4.1 (2021-08-06)

### Dependency Updates

- Updated `azure-core` from `1.17.0` to `1.18.0`.
- Updated `azure-core-http-netty` from `1.10.0` to `1.10.1`.
- Updated `azure-core-serializer-json-jackson` from `1.2.4` to `1.2.5`.

## 11.5.0-beta.1 (2021-07-20)

### Features Added

- Added support for service version `2021-04-30-Preview`. Default version is now `2021-04-30-Preview`.
- Added Semantic Search capability to `SearchClient` and `SearchAsyncClient`.
- Added the ability to configure AAD authentication in client builders to enable AAD authentication in clients.
- Added support for Normalizers in `SearchField` and `SearchIndex` with `CustomNormalizer` and `LexicalNormalizer`.
- Added new versions of `EntityRecognitionSkill` and `SentimentSkill`. Added `PiiDetectionSkill`.
- Added support for indexer data identity.

### Dependency Updates

- Updated `azure-core` from `1.17.0` to `1.18.0`.
- Updated `azure-core-http-netty` from `1.10.0` to `1.10.1`.
- Updated `azure-core-serializer-json-jackson` from `1.2.4` to `1.2.5`.

## 11.4.0 (2021-06-08)

### Features Added

- Added the ability to configure Knowledge Store in skillsets.
- Added factory method to `SynonymMap` to enable creation from a file.
- Added support for `Edm.GeographyPoint` in `FieldBuilder` when property has type `GeoPoint`.
- Added support for geography based filtering in `SearchFilter` when `GeoPosition`, `GeoPoint`, `GeoLineString`, or
  `GeoPolygon` are used as formatting arguments.
- Added new skills `CustomEntityLookupSkill` and `DocumentExtractionSkill` and new skill versions for
  `KeyPhraseExtractionSkill` and `LanguageDetectionSkill`.
- Added support for the ADLS Gen 2 Indexer data source type.
- Added skillset counts to `SearchServiceCounters`.
- Added additional log messages to `SearchIndexingBufferedSender` and `SearchIndexingBufferedAsyncSender`.

### Breaking Changes

- Removed support for service version `2020-06-30-Preview`. Default version is now `2020-06-30`.
- Removed Semantic Search capability to `SearchClient` and `SearchAsyncClient`.
- Removed support for Normalizers in `SearchField` and `SearchIndex` with `CustomNormalizer` and `LexicalNormalizer`.

### Dependency Updates

- Updated `azure-core` from `1.16.0` to `1.17.0`.
- Updated `azure-core-http-netty` from `1.9.2` to `1.10.0`.
- Updated `azure-core-serializer-json-jackson` from `1.2.3` to `1.2.4`.
- Updated Jackson from `2.12.2` to `2.12.3`.
- Updated Reactor from `3.4.5` to `3.4.6`.
- Updated Reactor Netty from `1.0.6` to `1.0.7`.

## 11.3.2 (2021-05-11)

### Dependency Updates

- Updated `azure-core` from `1.15.0` to `1.16.0`.
- Updated `azure-core-http-netty` from `1.9.1` to `1.9.2`.
- Updated `azure-core-serializer-json-jackson` from `1.2.2` to `1.2.3`.

## 11.4.0-beta.2 (2021-05-10)

### Features Added

- Added Semantic Search capability to `SearchClient` and `SearchAsyncClient`.
- Added the ability to configure Knowledge Store in skillsets.
- Added factory method to `SynonymMap` to enable creation from a file.

### Dependency Updates

- Updated `azure-core` from `1.15.0` to `1.16.0`.
- Updated `azure-core-http-netty` from `1.9.1` to `1.9.2`.
- Updated `azure-core-serializer-json-jackson` from `1.2.2` to `1.2.3`.

## 11.3.1 (2021-04-08)

### Dependency Updates

- Updated `azure-core` from `1.14.0` to `1.15.0`.
- Updated `azure-core-http-netty` from `1.9.0` to `1.9.1`.
- Updated `azure-core-serializer-json-jackson` from `1.2.0` to `1.2.2`.
- Updated Jackson from `2.12.1` to `2.12.2`.

## 11.4.0-beta.1 (2021-04-06)

### New Features

- Clients now default to using service version `2020-06-30-Preview`.
- Added support for `Edm.GeographyPoint` in `FieldBuilder` when property has type `GeoPoint`.
- Added support for geography based filtering in `SearchFilter` when `GeoPosition`, `GeoPoint`, `GeoLineString`, or
  `GeoPolygon` are used as formatting arguments.
- Added support for Normalizers in `SearchField` and `SearchIndex` with `CustomNormalizer` and `LexicalNormalizer`.
- Added new skills `CustomEntityLookupSkill` and `DocumentExtractionSkill` and new skill versions for 
  `KeyPhraseExtractionSkill` and `LanguageDetectionSkill`.
- Added support for the ADLS Gen 2 Indexer data source type.
- Added skillset counts to `SearchServiceCounters`.  
- Added additional log messages to `SearchIndexingBufferedSender` and `SearchIndexingBufferedAsyncSender`.

### Dependency Updates

- Updated `azure-core` from `1.14.0` to `1.15.0`.
- Updated Jackson from `2.12.1` to `2.12.2`.

### Breaking Changes

- Updated Jackson annotations to include `required = true` when service must receive or return the property.

## 11.3.0 (2021-03-10)

### Dependency Updates

- Updated `azure-core` from `1.13.0` to `1.14.0`.
- Updated Jackson from `2.11.3` to `2.12.1`.
- Updated Reactor from `3.3.12.RELEASE` to `3.4.3`.
- Updated Reactor Netty from `0.9.15.RELEASE` to `1.0.4`.

## 11.2.0 (2021-02-10)

### New Features

- Added a builder, `SearchIndexingBufferedSenderBuilder<T>`, to configure and construct `SearchIndexingBufferedSender<T>`.
- Added `SearchClientBuilder.bufferedSender(TypeReference)` to create a `SearchIndexingBufferedSenderBuilder<T>` with
  base configuration passed from `SearchClientBuilder`.
- Added `OnActionAddedOptions<T>`, `OnActionErrorOptions<T>`, `OnActionSentOptions<T>`, and `OnActionSucceededOptions<T>`
  as request options for the on action callback methods in `SearchIndexingBufferedSender`.
- Added `ClientOptions` APIs to all builders to allow re-using common client configurations.
- All changes from the 11.2.0-beta.3, 11.2.0-beta.2, and 11.2.0-beta.1 releases listed below.

### Breaking Changes

- Removed `SearchIndexingBufferedSenderOptions` and `SearchClient.getSearchIndexingBufferedSender` and 
  `SearchAsyncClient.getSearchIndexingBufferedSender`.
- Changed buffered sender configuration options from `autoFlushWindow` to `autoFlushInterval`, 
  `maxRetries` to `maxRetriesPerAction`, `retryDelay` to `throttlingDelay`, `maxRetryDelay` to `maxThrottlingDelay`
  and `onActionErrorBiConsumer` to `onActionErrorConsumer`.
- Renamed `BlobIndexerPDFTextRotationAlgorithm` to `BlobIndexerPdfTextRotationAlgorithm`.

### Dependency updates

- Updated `azure-core` to `1.13.0`.
- Updated `azure-core-http-netty` to `1.8.0`.

## 11.1.3 (2021-01-15)

### Dependency updates

- Updated `azure-core` to `1.12.0`.
- Updated `azure-core-http-netty` to `1.7.1`.

## 11.2.0-beta.3 (2020-11-10)

### New Features

- Added encryption key to `SearchIndexer`, `SearchIndexerDataSourceConnection`, and `SearchIndexerSkillset`.
- Added ability to configure initial batch size and retry back-offs to `SearchIndexingBufferedSenderOptions`.

### Breaking Changes

- Removed `SearchIndexingBufferedSender.getBatchSize()`.
- `SearchIndexingBufferedSenderOptions` now throws on invalid values instead of falling back to default.

## 11.1.2 (2020-11-10)

### Dependency updates

- Updated `azure-core` version.

## 11.2.0-beta.2 (2020-10-06)

### New Features

- Added `SearchFilter` to help aid creation of OData filter expressions.
- Added required parameter `documentKeyRetriever` to `SearchIndexingBufferedSender` to better correlate response documents to sent documents.
- Added `ClientOptions` to all builders to support setting `applicationId` in `User-Agent` string and headers that need to be applied to each request.
- Added support for `HttpPipelinePosition` in client builders to determine when an `HttpPipelinePolicy` will be invoked.

### Breaking Changes

- Renamed `SearchBatchClient` and `SearchBatchAsyncClient` to `SearchIndexingBufferedSender` and `SearchIndexingBufferedAsyncSender`.
- Removed `SearchBatchClientBuilder` for options bag `SearchIndexingBufferedSenderOptions`.
- Renamed `getSearchBatchClient` to `getSearchIndexingBufferedSender` in `SearchClient`.
- Made `SearchIdexingBufferedSender` generic typed.
- Removed `IndexingHooks` in favor of individual callbacks.
- Removed the ability to configure `batchSize` on buffered sender and changed the default to 500 instead of 1000.
- Changed `onActionRemoved` to `onActionSent`.

## 11.1.1 (2020-10-02)

### Dependency Updates

- Updated `azure-core` version.

## 11.2.0-beta.1 (2020-09-10)

### New Features

- Added `SearchBatchClient` and `SearchBatchAsyncClient` which handle automatically creating and sending document batches.
- Added `IndexingHook` interface to provide callback functionality when indexing documents with batching clients.
- Added `IndexingParametersConfiguration`, and related enums, to offer strongly type configuration for `IndexingParameters`.
- Added `ScoringStatistics` and `SessionId` to `SearchOptions`.

### Breaking Changes

- Updated Jackson annotations to include `required = true` when service must receive or return the property.

### Bug Fixes

- Changed `Fluent` annotations to `Immutable` when the class is immutable.

## 11.1.0 (2020-09-09)

### New Features

- GA release of `buildSearchFields` on `SearchIndexClient` and `SearchIndexAsyncClient`.
- GA release of `JsonSerializer` functionality for `SearchClient` and `SearchAsyncClient`.
- GA release of default `HttpLogOptions` on client builders.

### Breaking Changes

- Renamed `SearchableFieldProperty` to `SearchableField` and `SimpleFieldProperty` to `SimpleField`.
- Renamed `FieldBuilderOptions.setConverter` to `FieldBuilderOptions.setJsonSerializer`.
- Replaced `ObjectSerializer` setters in builders with `JsonSerializer` to better represent the type requirement.

### Bug Fixes

- Deprecated getter `OcrSkill.setShouldDetectOrientation()` and replaced with correct Javabeans named `isShouldDetectOrientation()`.

## 11.1.0-beta.1 (2020-08-12)

- Added `buildSearchFields` API to `SearchIndexClient` and `SearchIndexAsyncClient` to aid in creating `SearchField`s from the passed `Class`.
- Added `SearchableFieldProperty`, `SimpleFieldProperty`, and `FieldBuilderIgnore` to annotate `Class`es passed into `buildSearchFields`.
- Added `getDefaultLogOptions` to `SearchClientBuilder`, `SearchIndexClientBuilder`, and `SearchIndexerClientBuilder`. Updated client construction to use default log options by default.
- Added the ability for clients to accept a `JsonSerializer` to specify a custom JSON serialization layer when dealing with Search documents.

## 11.0.0 (2020-07-13)

- Changed version to 11.0.0.
- Removed preview version `SearchClientOptions.ServiceVersion.V2019_05_06_Preview` and added version `SearchClientOptions.ServiceVersion.V2020_06_30`.

### New Features

- Added `IndexDocumentsOptions` used to configure document operations.

### Breaking Changes

- Moved search result metadata to `SearchPagedFlux` and `SearchPagedIterable` from `SearchPagedResponse`.
- Changed many model classes from fluent setter pattern to immutable constructor pattern.
- Removed `RequestOptions` from APIs, instead use pipeline context to pass per method contextual information.
- Removed strongly type GeoJSON classes.

### Bug Fixes

- Removed `implementation` classes from APIs.

## 1.0.0-beta.4 (2020-06-09)

- Split `SearchServiceClient` into two clients `SearchIndexClient`, `SearchIndexerClient`.
- Split `SearchServiceAsyncClient` into two clients `SearchIndexAsyncClient`, `SearchIndexerAsyncClient`.
- Added `SearchIndexClientBuilder` to build sync client `SearchIndexClient` and async client `SearchIndexAsyncClient`.
- Added `SearchIndexerClientBuilder` to build sync client `SearchIndexerClient` and async client `SearchIndexerAsyncClient`.
- Removed `SearchServiceClientBuilder`.
- Renamed `SearchIndexClient` to `SearchClient` and `SearchIndexAsyncClient` to `SearchAsyncClient`.
- Put all models used `SearchIndexClient` and `SearchIndexerClient` (same for async clients) under `com.azure.search.documents.indexes`.
- Removed `SearchIndexerDataSource` to `SearchIndexerDataSourceConnection`.
- Renamed methods on `SearchIndexerClient` and `SearchIndexerAsyncClient` idiomatically matching "DataSource" to "DataSourceConnection".
- Removed `DataSourceCredential` and `AzureActiveDirectoryApplicationCredentials`
and uplifted the properties to `SearchIndexerDataSourceConnection` and `SearchResourceEncryptionKey` respectively.
- Removed `select` parameter from list service resource APIs.
- Added list names APIs for each search service resource. (e.g. `listSearchIndexNames`, `listSearchIndexerNames`, `listDataSourceNames`, `listSkillsetNames`, `listSynonymMapNames`)
- Removed deprecated versions and removed the V2 suffix. SDK is currently having `EdgeNGramTokenFilter`, `KeywordTokenizer`, `LuceneStandardTokenizer`,
`NGramTokenFilter`, and `PathHierarchyTokenizer`.
- Renamed `Similarity` to `SimilarityAlgorithm`.
- Renamed `Suggester` to `SearchSuggester`.
- Renamed fields `synonymMaps` to `synonymMapNames`, `analyzer` to `analyzerName`,
`searchAnalyzer` to `searchAnalyzerName` and `indexAnalyzer` to `indexAnalyzerName`
in `SearchField`, `SearchableField`.
- Renamed `SimpleField` to `SimpleFieldBuilder`, `SearchableField` to `SearchableFieldBuilder`
and `ComplexField` to `ComplexFieldBuilder`.

## 1.0.0-beta.3 (2020-05-05)

- Replaced `isRetrievable` API with `isHidden`, parameter name changed from `retrievable` to `hidden`.
- Changed Azure Search service version from `2019-05-06` to `2019-05-06-Preview`.
- Changed `createOrUpdate` and `delete` APIs in `SearchServiceClient` to use boolean `onlyIfUnchanged` instead of `MatchConditions`.
- Updated reactor core to `3.3.5.RELEASE`.
- Added helper class `FieldBuilder` which converts a strongly-typed model class to `List<Field>`.
- Added annotations `FieldIgnore`, `SimpleFieldProperty`, and `SearchableFieldProperty` to define the `Field` on model properties.
- Added fluent class `SimpleField`, `SearchableField`, and `ComplexField` to build `Field`.

## 1.0.0-beta.2 (2020-04-06)

Version 1.0.0-beta.2 is the consecutive beta version of 11.0.0-beta.1. The version is made because we renamed
the search client library module name and namespace.

- Renamed the azure-search module to azure-search-documents.
- Changed the namespace com.azure.search to com.azure.search.documents.
- Added support for continuation tokens to resume server-side paging.
- Replaced `SearchApiKeyCredential` with `AzureKeyCredential`.
- Moved `AzureKeyCredentialPolicy` to Azure Core.
- Fixed a bug where the Date header wouldn't be updated with a new value on request retry.
- Changed the field type of `CustomAnalyzer`.
- Made `RangeFacetResult` and `ValueFacetResult` object strongly typed.
- Added helper function for IndexBatchException.
- Added ScoringParameter class.
- Refactored some boolean field getter.
- Made `IndexDocumentsBatch` APIs plurality.

## 11.0.0-beta.1 (2020-03-10)

Version 11.0.0-beta.1 is a preview of our efforts in creating a client library that is developer-friendly, idiomatic
to the Java ecosystem, and as consistent across different languages and platforms as possible. The principles that guide
our efforts can be found in the [Azure SDK Design Guidelines for Java](https://azure.github.io/azure-sdk/java_introduction.html).

- Initial release. Please see the README and wiki for information on the new design.
