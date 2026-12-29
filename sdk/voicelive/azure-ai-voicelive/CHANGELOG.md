# Release History

## 1.2.0-beta.1 (Unreleased)

### Features Added

### Breaking Changes

### Bugs Fixed

### Other Changes

## 1.1.2 (2026-12-22)

### Bugs Fixed

- Limit MCP tool definitions in telemetry to the tool type and server label.

## 1.1.1 (2026-10-23)

### Bugs Fixed

- Disabled redirects during WebSocket handshakes to prevent credentials from being forwarded to redirect destinations.

## 1.1.0 (2026-08-03)

### Features Added

- **Streaming input text** into a conversation item:
  - New `ClientEventInputTextDelta` (`input_text.delta`) and `ClientEventInputTextDone` (`input_text.done`), each with optional `contentIndex`
  - New `ClientEventType.INPUT_TEXT_DELTA` and `ClientEventType.INPUT_TEXT_DONE` values
- **Echo cancellation reference source**: `AudioEchoCancellation` is now `@Fluent` and exposes `referenceSource` (new `EchoCancellationReferenceSource` enum with `SERVER` / `CLIENT`) and `channels` for stereo input where channel 1 is the client-supplied echo reference
- **Azure realtime native voices**: new `AzureRealtimeNativeVoice` (type `azure-realtime-native`) and `AzureRealtimeNativeVoiceName` expandable enum (`AARTI`, `ANDREW`, `AVA`, `DENISE`, `DIYA`, `ELSA`, `FLORIAN`, `FRANCISCA`, `MEERA`, `XIAOXIAO`, `YUNXI`, `XIMENA`) for use with the `azure-realtime` model
- **Parallel tool calls**: `VoiceLiveSessionOptions.setParallelToolCalls(Boolean)` / `isParallelToolCalls()` (and matching accessors on `VoiceLiveSessionResponse`) to control whether the model may invoke tools in parallel
- **Hosted agent invocation passthrough**:
  - `ResponseCreateParams.setInvokeInput(Map<String, BinaryData>)` / `getInvokeInput()` to attach input data for a hosted agent invocation on a single response request
  - New `ServerEventResponseInvocationDelta` (`response.invocation.delta`) and `ServerEventType.RESPONSE_INVOCATION_DELTA` pass through non-speech SSE events from the hosted agent
- **Session expiration**: `VoiceLiveSessionResponse.getExpiresAt()` / `setExpiresAt(OffsetDateTime)` expose the server-assigned session expiration time (serialized on the wire as seconds since epoch)

### Other Changes

- Regenerated against the `2026-07-15` (GA) VoiceLive TypeSpec.
- Added service API version `V2026_07_15` and made it the default used by `VoiceLiveClientBuilder`. `VoiceLiveServiceVersion.getLatest()` now returns `V2026_07_15`. The previous default `V2026_04_10` remains available for callers that pin to it.
- The following APIs introduced in `1.1.0-beta.1` are not part of this GA release: WebRTC SDP negotiation (`ClientEventRtcCallSdpCreate`, `ServerEventRtcCallSdpCreated`, `ServerEventRtcCallError`, `RtcCallErrorDetails`, and the `rtc.call.*` event-type values), output audio buffer playback lifecycle events (`ServerEventOutputAudioBufferStarted`, `ServerEventOutputAudioBufferStopped`, and the `output_audio_buffer.started` / `output_audio_buffer.stopped` `ServerEventType` values), and smart audio-based end-of-turn detection (`SmartEndOfTurnDetection` and the `EouDetectionModel.SMART_END_OF_TURN_DETECTION` value).

## 1.1.0-beta.1 (2026-06-02)

### Features Added

- **WebRTC SDP negotiation** for browser/native WebRTC clients:
  - New `ClientEventRtcCallSdpCreate` (`rtc.call.sdp.create`) to send an SDP offer with an optional initial `VoiceLiveSessionOptions`
  - New `ServerEventRtcCallSdpCreated` (`rtc.call.sdp.created`) carrying the SDP answer and `rtcCallId`
  - New `ServerEventRtcCallError` (`rtc.call.error`) with structured `RtcCallErrorDetails` (type/code/message) and originating operation
- **Streaming input text** into a conversation item:
  - New `ClientEventInputTextDelta` (`input_text.delta`) and `ClientEventInputTextDone` (`input_text.done`), each with optional `contentIndex`
- **Output audio buffer playback lifecycle**:
  - New `ServerEventOutputAudioBufferStarted` (`output_audio_buffer.started`) and `ServerEventOutputAudioBufferStopped` (`output_audio_buffer.stopped`), each exposing `responseId`
- **Smart audio-based end-of-turn detection**: new `SmartEndOfTurnDetection` (`smart_end_of_turn_detection`) `EouDetection` variant with `thresholdLevel` and `timeoutMs`; new `EouDetectionModel.SMART_END_OF_TURN_DETECTION` value
- **Echo cancellation reference source**: `AudioEchoCancellation` is now `@Fluent` and exposes `referenceSource` (new `EchoCancellationReferenceSource` enum with `SERVER` / `CLIENT`) and `channels` for stereo input where channel 1 is the client-supplied echo reference
- **Azure realtime native voices**: new `AzureRealtimeNativeVoice` (type `azure-realtime-native`) and `AzureRealtimeNativeVoiceName` expandable enum (`AARTI`, `ANDREW`, `AVA`, `DENISE`, `DIYA`, `ELSA`, `FLORIAN`, `FRANCISCA`, `MEERA`, `XIAOXIAO`, `YUNXI`, `XIMENA`) for use with the `azure-realtime` model
- **Parallel tool calls**: `VoiceLiveSessionOptions.setParallelToolCalls(Boolean)` / `isParallelToolCalls()` (and matching getter on `VoiceLiveSessionResponse`) to control whether the model may invoke tools in parallel
- **Hosted agent invocation passthrough**:
  - `ResponseCreateParams.setInvokeInput(Map<String, BinaryData>)` to attach input data for a hosted agent invocation on a single response request (preview)
  - New `ServerEventResponseInvocationDelta` (`response.invocation.delta`) passes through non-speech SSE events from the hosted agent

### Other Changes

- Regenerated against `2026-06-01-preview` VoiceLive TypeSpec. The default service API version used by `VoiceLiveClientBuilder` is unchanged (`V2026_04_10`, GA).

## 1.0.0 (2026-06-01)

This is the first General Availability (GA) release of the Azure VoiceLive client library for Java.

### Breaking Changes

- Narrowed `VoiceLiveAsyncClient` session startup to three overloads:
  - `startSession()`
  - `startSession(String, VoiceLiveRequestOptions)`
  - `startSession(AgentSessionConfig, VoiceLiveRequestOptions)`
- Renamed token-count accessors on token statistic models (JSON wire format unchanged):
  - `CachedTokenDetails.getTextTokens()` / `getAudioTokens()` / `getImageTokens()` → `getTextTokenCount()` / `getAudioTokenCount()` / `getImageTokenCount()`
  - `InputTokenDetails.getCachedTokens()` / `getTextTokens()` / `getAudioTokens()` / `getImageTokens()` → `getCachedTokenCount()` / `getTextTokenCount()` / `getAudioTokenCount()` / `getImageTokenCount()`
  - `OutputTokenDetails.getTextTokens()` / `getAudioTokens()` / `getReasoningTokens()` → `getTextTokenCount()` / `getAudioTokenCount()` / `getReasoningTokenCount()`
  - `ResponseTokenStatistics.getTotalTokens()` / `getInputTokens()` / `getOutputTokens()` → `getTotalTokenCount()` / `getInputTokenCount()` / `getOutputTokenCount()`
- `RequestImageContentPart` URL accessor renamed and JSON field changed:
  - `getUrl()` / `setUrl(String)` → `getImageUrl()` / `setImageUrl(String)`
  - JSON property `url` → `image_url`
- Renamed base event types for client↔server symmetry:
  - `ClientEvent` (base for outbound events) → `SessionClientEvent`
  - `SessionUpdate` (base for inbound events) → `SessionServerEvent`
  - `VoiceLiveSessionAsyncClient.receiveEvents()` now returns `Flux<SessionServerEvent>`
  - `VoiceLiveSessionAsyncClient.sendEvent(...)` now accepts `SessionClientEvent`
- Renamed MCP-related model types to Pascal case (`MCP*` → `Mcp*`): `McpApprovalType`, `McpServer`, `McpTool`, `McpApprovalResponseRequestItem`, `ResponseMcpApprovalRequestItem`, `ResponseMcpApprovalResponseItem`, `ResponseMcpCallItem`, `ResponseMcpListToolItem`.
- `VoiceLiveSessionAsyncClient.truncateConversation(String, int, int)` now accepts a `java.time.Duration` for the audio-end position instead of raw milliseconds. The two-argument overload (`itemId`, `contentIndex`) is preserved and defaults to `Duration.ZERO`.
- Removed `sendInputAudio(byte[])`; use `sendInputAudio(BinaryData)` (wrap raw bytes with `BinaryData.fromBytes(...)`).
- `AgentSessionConfig.toQueryParameters()` is no longer part of the public API; the conversion is handled internally by `VoiceLiveAsyncClient`.
- `VoiceLiveSessionOptions.setAnimation(...)` renamed to `setAnimationOptions(...)`.
- `AnimationOptions.setOutputs(...)` / `getOutputs()` renamed to `setOutputTypes(...)` / `getOutputTypes()`.
- `LogProbProperties.getLogprob()` renamed to `getLogProb()`.
- `SessionUpdateConversationItemInputAudioTranscriptionCompleted.getLogprobs()` renamed to `getLogProbs()`.
- Removed preview service versions from `VoiceLiveServiceVersion`; only GA versions remain (`V2025_10_01`, `V2026_04_10`). The latest version is now `V2026_04_10`.

### Features Added

- **Avatar voice synchronization** for video avatars:
  - New `AzureVoiceType.AVATAR_VOICE_SYNC` and `AzureAvatarVoiceSyncVoice` class
  - New server events `ServerEventSessionAvatarSwitchToSpeaking` / `ServerEventSessionAvatarSwitchToIdle`
  - New `ServerEventResponseVideoDelta` for streaming avatar video frames
  - New `ClientEventOutputAudioBufferClear` (`output_audio_buffer.clear`) and `ServerEventOutputAudioBufferCleared` (`output_audio_buffer.cleared`) for clearing the avatar output audio buffer
- **Web search and file search tool calls**:
  - New `ItemType.WEB_SEARCH_CALL`, `ItemType.FILE_SEARCH_CALL`
  - New `ResponseWebSearchCallItem` (with `ResponseWebSearchCallItemStatus`) and `ResponseFileSearchCallItem` (with `ResponseFileSearchCallItemStatus`, plus `FileSearchResult` results)
  - New lifecycle server events: `ServerEventResponseWebSearchCall{Searching,InProgress,Completed}` and `ServerEventResponseFileSearchCall{Searching,InProgress,Completed}`
- **Transcription enhancements**:
  - New transcription models on `AudioInputTranscriptionOptionsModel`: `GPT_4O_TRANSCRIBE_DIARIZE`, `MAI_TRANSCRIBE_1`
  - New `TranscriptionPhrase` and `TranscriptionWord` types with timing/confidence information
  - `SessionUpdateConversationItemInputAudioTranscriptionCompleted` now exposes `getLogProbs()` and `getPhrases()`
  - New `ServerEventResponseAudioTranscriptAnnotationAdded` event
- **Session include options and metadata**:
  - New `SessionIncludeOption` expandable enum for opting into additional response payloads (e.g. logprobs, phrases, file-search results)
  - `VoiceLiveSessionOptions` and `VoiceLiveSessionResponse` now expose `include` (`List<SessionIncludeOption>`) and `metadata` (`Map<String,String>`, up to 16 entries)
- **Personal voice models**: added `PersonalVoiceModels.DRAGON_HDOMNI_LATEST_NEURAL` and `MAI_VOICE_1`
- **Reasoning token usage**: `OutputTokenDetails.getReasoningTokenCount()` exposes reasoning token counts
- **Interim response on response.create**: `ResponseCreateParams.setInterimResponse(BinaryData)` lets callers attach interim response config to a single response request
- Restored no-arg `VoiceLiveAsyncClient.startSession()` overload (uses the deployment's default model).
- Significantly improved Javadoc for `ServerVadTurnDetection`, `AzureCustomVoice`, `AzurePersonalVoice`, `AzureStandardVoice`, `AzureSemanticVadTurnDetection*`, and other model types

### Other Changes

- Updated default service API version to `2026-04-10` (GA).

## 1.0.0-beta.6 (2026-05-01)

### Features Added

- Added built-in OpenTelemetry tracing support for voice sessions following GenAI Semantic Conventions:
  - Defaults to `GlobalOpenTelemetry.getOrNoop()` for automatic Java agent detection with zero-cost no-op fallback
  - Emits spans for `connect`, `send`, `recv`, and `close` operations with Python-aligned VoiceLive telemetry semantics
  - Session-level counters: turn count, interruption count, audio bytes sent/received, first token latency, MCP call/list-tools counts
  - Tracks response and item hierarchy IDs (`response_id`, `conversation_id`, `item_id`, `call_id`, `previous_item_id`, `output_index`) on send/recv spans
  - Captures agent/session config attributes on connect spans (`gen_ai.agent.*`, `gen_ai.system_instructions`, `gen_ai.request.*`)
  - Adds OpenTelemetry metrics (`gen_ai.client.operation.duration`, `gen_ai.client.token.usage`) with provider/server/model dimensions
  - Content recording controlled via `OTEL_INSTRUMENTATION_GENAI_CAPTURE_MESSAGE_CONTENT` environment variable (with legacy `AZURE_TRACING_GEN_AI_CONTENT_RECORDING_ENABLED` fallback)
- Added `GlobalTracingSample.java` demonstrating OpenTelemetry integration

### Bugs Fixed

- Fixed DNS resolution failures (`UnknownHostException`) on networks with limited IPv6 support by switching the WebSocket client from Netty's async DNS resolver to the JDK's native DNS resolver (`DefaultAddressResolverGroup`).
- Removed unnecessary `subscribeOn(Schedulers.boundedElastic())` from event parsing pipeline to avoid per-event thread pool scheduling overhead.

### Other Changes

- Changed default service API version from `2025-10-01` to `2026-01-01-preview`

## 1.0.0-beta.5 (2026-02-13)

### Features Added

- Added `AgentSessionConfig` class for configuring Azure AI Foundry agent sessions:
  - Constructor takes required `agentName` and `projectName` parameters
  - Fluent setters for optional parameters: `setAgentVersion()`, `setConversationId()`, `setAuthenticationIdentityClientId()`, `setFoundryResourceOverride()`
  - `toQueryParameters()` method for converting configuration to WebSocket query parameters
- Added new `startSession(AgentSessionConfig)` overload to `VoiceLiveAsyncClient` for connecting directly to Azure AI Foundry agents
- Added `startSession(AgentSessionConfig, VoiceLiveRequestOptions)` overload for agent sessions with custom request options
- Added `Scene` class for configuring avatar's zoom level, position, rotation and movement amplitude in the video frame
- Added `scene` property to `AvatarConfiguration` for avatar scene configuration
- Added `outputAuditAudio` property to `AvatarConfiguration` to enable audit audio forwarding via WebSocket for review/debugging purposes
- Added `ServerEventWarning` and `ServerEventWarningDetails` classes for non-interrupting warning events
- Added `ServerEventType.WARNING` enum value
- Added interim response configuration for handling latency and tool calls (replaces filler response):
  - `InterimResponseConfigBase` base class for interim response configurations
  - `StaticInterimResponseConfig` for static/random text interim responses
  - `LlmInterimResponseConfig` for LLM-generated context-aware interim responses
  - `InterimResponseConfigType` enum (static_interim_response, llm_interim_response)
  - `InterimResponseTrigger` enum for trigger conditions (latency, tool)
  - Added `interimResponse` property to `VoiceLiveSessionOptions` and `VoiceLiveSessionResponse`

### Breaking Changes

- Changed token authentication scope from `https://cognitiveservices.azure.com/.default` to `https://ai.azure.com/.default`
- Removed `FoundryAgentTool` class - use `AgentSessionConfig` with `startSession(AgentSessionConfig)` for direct agent connections instead
- Removed `FoundryAgentContextType` enum
- Removed `ResponseFoundryAgentCallItem` class
- Removed Foundry agent call lifecycle server events: `ServerEventResponseFoundryAgentCallArgumentsDelta`, `ServerEventResponseFoundryAgentCallArgumentsDone`, `ServerEventResponseFoundryAgentCallInProgress`, `ServerEventResponseFoundryAgentCallCompleted`, `ServerEventResponseFoundryAgentCallFailed`
- Removed `ItemType.FOUNDRY_AGENT_CALL` enum value
- Removed `ToolType.FOUNDRY_AGENT` enum value
- Removed `ServerEventType.MCP_APPROVAL_REQUEST` and `ServerEventType.MCP_APPROVAL_RESPONSE` enum values
- Renamed filler response API to interim response:
  - `FillerResponseConfigBase` → `InterimResponseConfigBase`
  - `BasicFillerResponseConfig` → `StaticInterimResponseConfig`
  - `LlmFillerResponseConfig` → `LlmInterimResponseConfig`
  - `FillerResponseConfigType` → `InterimResponseConfigType`
  - `FillerTrigger` → `InterimResponseTrigger`
  - `VoiceLiveSessionOptions.getFillerResponse()`/`setFillerResponse()` → `getInterimResponse()`/`setInterimResponse()`
  - Type values changed: `static_filler` → `static_interim_response`, `llm_filler` → `llm_interim_response`

## 1.0.0-beta.4 (2026-02-09)

### Features Added

- Added `VoiceLiveRequestOptions` class for per-request customization:
  - Supports custom query parameters via `addCustomQueryParameter(String key, String value)` method
  - Supports custom headers via `addCustomHeader(String name, String value)` and `setCustomHeaders(HttpHeaders)` methods
  - Custom parameters and headers can be passed to session creation methods
- Enhanced session creation with new overloads:
  - Added `startSession(String model, VoiceLiveRequestOptions requestOptions)` for model with custom options
  - Added `startSession(VoiceLiveRequestOptions requestOptions)` for custom options without explicit model parameter
  - Original `startSession(String model)` and `startSession()` methods preserved for backward compatibility
- Added Foundry Agent tool support:
  - `FoundryAgentTool` for integrating Foundry agents as tools in VoiceLive sessions
  - `FoundryAgentContextType` enum for configuring agent context (no_context, agent_context)
  - `ResponseFoundryAgentCallItem` for tracking Foundry agent call responses
  - Foundry agent call lifecycle events: `ServerEventResponseFoundryAgentCallArgumentsDelta`, `ServerEventResponseFoundryAgentCallArgumentsDone`, `ServerEventResponseFoundryAgentCallInProgress`, `ServerEventResponseFoundryAgentCallCompleted`, `ServerEventResponseFoundryAgentCallFailed`
  - `ItemType.FOUNDRY_AGENT_CALL` and `ToolType.FOUNDRY_AGENT` discriminator values
- Added filler response configuration for handling latency and tool calls (renamed to interim response in 1.0.0-beta.5):
  - `FillerResponseConfigBase` base class for filler response configurations
  - `BasicFillerResponseConfig` for static/random text filler responses
  - `LlmFillerResponseConfig` for LLM-generated context-aware filler responses
  - `FillerResponseConfigType` enum (static_filler, llm_filler)
  - `FillerTrigger` enum for trigger conditions (latency, tool)
  - Added `fillerResponse` property to `VoiceLiveSessionOptions` and `VoiceLiveSessionResponse`
- Added reasoning effort configuration for reasoning models:
  - `ReasoningEffort` enum with levels: none, minimal, low, medium, high, xhigh
  - Added `reasoningEffort` property to `VoiceLiveSessionOptions`, `VoiceLiveSessionResponse`, and `ResponseCreateParams`
- Added metadata support:
  - Added `metadata` property to `ResponseCreateParams` and `SessionResponse` for attaching key-value pairs
- Added custom text normalization URL support for Azure voices:
  - Added `customTextNormalizationUrl` property to `AzureCustomVoice`, `AzurePersonalVoice`, and `AzureStandardVoice`

### Bugs Fixed

- Fixed `OutputAudioFormat` enum values from dash-separated to underscore-separated:
  - `pcm16-8000hz` → `pcm16_8000hz`
  - `pcm16-16000hz` → `pcm16_16000hz`

## 1.0.0-beta.3 (2025-12-03)

### Features Added

- Added image input support for multimodal conversations:
  - `RequestImageContentPart` for including images in conversation messages with URL references
  - `RequestImageContentPartDetail` enum for controlling image detail level (auto, low, high)
  - `ContentPartType.INPUT_IMAGE` discriminator for image content parts
- Added avatar configuration enhancements:
  - `AvatarConfiguration` class for configuring avatar streaming and behavior with ICE servers, character selection, style, and video parameters
  - `AvatarConfigTypes` enum for video and photo avatar types
  - `AvatarOutputProtocol` enum supporting WebRTC and WebSocket protocols
  - `PhotoAvatarBaseModes` enum with VASA-1 model support
- Added token usage tracking improvements:
  - `CachedTokenDetails` for tracking cached text, audio, and image tokens
  - Enhanced `InputTokenDetails` with image token tracking and cached token details
- Added MCP call lifecycle events:
  - `ServerEventResponseMcpCallInProgress` for tracking ongoing MCP calls
  - `ServerEventResponseMcpCallCompleted` for successful MCP call completion
  - `ServerEventResponseMcpCallFailed` for failed MCP calls
- Added two new OpenAI voices: `OpenAIVoiceName.MARIN` and `OpenAIVoiceName.CEDAR`
- Enhanced `AzurePersonalVoice` with additional customization options:
  - Custom lexicon URL support for pronunciation customization
  - Locale preferences with `preferLocales` for multilingual scenarios
  - Voice style, pitch, rate, and volume controls for fine-tuned voice characteristics

## 1.0.0-beta.2 (2025-11-14)

### Features Added

- Added Model Context Protocol (MCP) support for tool integration:
  - `MCPServer` class for defining MCP server configurations with server label, URL, authorization, headers, and tool restrictions
  - `MCPTool` class representing MCP tool definitions with name, description, input schema, and annotations
  - `ResponseMCPListToolItem` for listing available tools on an MCP server
  - `ResponseMCPCallItem` for MCP tool call responses with arguments, output, and error handling
  - `ResponseMCPApprovalRequestItem` and `ResponseMCPApprovalResponseItem` for tool call approval workflow
  - Server events: `ServerEventMcpListToolsInProgress`, `ServerEventMcpListToolsCompleted`, `ServerEventMcpListToolsFailed`
  - Server events: `ServerEventResponseMcpCallArgumentsDelta`, `ServerEventResponseMcpCallArgumentsDone`
  - New `ToolType.MCP` for MCP-based tool definitions
  - New `ServerEventType` constants for MCP-related events

### Other Changes

#### Dependency Updates

- Dependency versions remain unchanged from `1.0.0-beta.1`.

## 1.0.0-beta.1 (2025-11-10)

- Initial release of Azure VoiceLive client library for Java. This library enables real-time, bidirectional voice conversations with AI assistants using WebSocket-based streaming communication.

### Features Added

- `VoiceLiveAsyncClient` for managing real-time voice communication sessions with Azure VoiceLive service
- `VoiceLiveSessionAsyncClient` for WebSocket-based bidirectional streaming of audio and events
- `VoiceLiveClientBuilder` with support for both API Key and Azure AD token authentication
- Real-time audio input streaming with support for PCM16 format at 24kHz sample rate
- Audio output streaming with automatic delta decoding
- Server-side Voice Activity Detection (VAD) with configurable thresholds and turn detection
- Audio enhancements including noise reduction and echo cancellation
- Input audio transcription support using Whisper models
- Conversation management with support for adding, deleting, and truncating conversation items
- Response generation control with support for interruption and cancellation
- Configurable session options including voice selection, modalities, and audio formats
- Support for OpenAI voices (Alloy, Ash, Ballad, Coral, Echo, Sage, Shimmer, Verse)
- Support for Azure voices including AzureStandardVoice, AzureCustomVoice, and AzurePersonalVoice
- Audio turn management for multi-turn conversations
- Avatar connection support for video-enabled scenarios
- Comprehensive sample applications demonstrating microphone input, audio playback, and complete voice assistant implementations
