# Compound Session Token Partition Scoping Specification

- **Status:** Implemented (PR #51626, building on PR #51102), including Step 5 Post-Response Stale-Split Verification
- **Date:** 2026-12-15 (created 2026-12-14)

## Table of Contents

1. [Overview and Motivation](#1-overview-and-motivation)
2. [Cases Requiring Compound Session Token Scoping](#2-cases-requiring-compound-session-token-scoping)
3. [Actions Taken to Determine Scope](#3-actions-taken-to-determine-scope)
4. [Behavior When a Compound Session Token Cannot Be Scoped](#4-behavior-when-a-compound-session-token-cannot-be-scoped)
5. [Error Conditions vs. Fallback Conditions](#5-error-conditions-vs-fallback-conditions)
6. [State Ownership, Retries, and Concurrency](#6-state-ownership-retries-and-concurrency)
7. [Transport Comparison (Gateway V1, Gateway V2, Direct)](#7-transport-comparison-gateway-v1-gateway-v2-direct)
8. [Validation and Acceptance Matrix](#8-validation-and-acceptance-matrix)

---

## 1. Overview and Motivation

A **compound session token** is a comma- or semicolon-separated list of `<pkRangeId>:<vectorSessionToken>` segments (for example, `0:1#10#1=10,1:1#20#1=20,...` or `0:1#10#1=10;1:1#20#1=20`) representing session progress across multiple physical partitions.

Every data-plane wire request in the Azure Cosmos DB Java SDK targets a single physical `PartitionKeyRange` (including cross-partition queries, `readDocuments`, and change feed, which fan out into per-range requests before entering the transport layer). Sending an unscoped compound token on the wire breaks both Gateway transports:

- **Gateway V2 (Thin Client / RNTBD)**: The RNTBD backend requires a single partition-local token and rejects multi-range compound tokens.
- **Gateway V1 (Compute Gateway / HTTP/2)**: Kestrel's default `Limits.Http2.MaxRequestHeaderFieldSize` is **32 KiB** per header field (`CosmosKestrelHttpRuntime.cs` raises total header size to 100 KiB but leaves the per-field HTTP/2 limit at 32 KiB). A compound `x-ms-session-token` larger than 32 KiB triggers an HTTP/2 `GOAWAY`, tearing down the shared TCP connection and aborting sibling in-flight streams (`503 / 10001`).

Both Gateway V1 (`RxGatewayStoreModel`) and Gateway V2 (`ThinClientStoreModel extends RxGatewayStoreModel`) therefore share a unified per-attempt compound session token scoping pipeline.

### Non-Goals

- **No changes to effective consistency-level or `ReadConsistencyStrategy` resolution**: How the SDK determines effective consistency (`isEffectiveSessionConsistency`, `resolveEffectiveReadConsistencyStrategy`, `resolveEffectiveConsistencyHeaders`) and which requests qualify for session tokens remain completely unchanged.
- **No changes to requested consistency headers**: Even when a compound token cannot be scoped and is omitted from the wire, `x-ms-consistency-level` and `x-ms-cosmos-read-consistency-strategy` are left untouched.
- **No changes to Direct-mode session token handling** (`StoreReader`, `ConsistencyWriter`, `SessionTokenHelper.getLocalSessionToken`) or single-segment token pass-through.

---

## 2. Cases Requiring Compound Session Token Scoping

### 2.1 Entry Preconditions

Scoping executes in `RxGatewayStoreModel.performRequestInternal` (after existing, unchanged consistency and master-operation gating in `applySessionToken`) **if and only if all of the following hold**:

1. **Data-plane request eligible for session tokens** *(existing, unchanged rules in `applySessionToken`)*:
   - Not a master operation (`!ReplicatedResourceClientUtils.isMasterResource(resourceType)`, not stored-procedure CRUD, and not `OperationType.QueryPlan`).
   - Effective consistency is `Session` (using the existing, unchanged `ReadConsistencyStrategy` / `x-ms-consistency-level` / account-default precedence).
   - Operation is either a **read-only request**, a **`Batch` operation**, or a **write on a multi-master account** (`useMultipleWriteLocations == true`).
2. **Compound token present**: `SessionTokenHelper.isCompoundSessionToken(token)` returns `true` (`token != null && (token.indexOf(',') >= 0 || token.indexOf(';') >= 0)`).
3. **Metadata caches available**: `this.collectionCache != null && this.partitionKeyRangeCache != null`.

### 2.2 Request Eligibility Matrix

| Request Scenario | `x-ms-session-token` Input | Requires Compound Scoping? | Action Taken |
|---|---|---|---|
| **Explicit compound token on data-plane read** (point read, single-partition query, cross-partition query fan-out, HPK-prefix query, change feed, `ReadFeed`) | `0:...,1:...` or `0:...;1:...` (contains `,` or `;`) | **Yes** | Runs `prepareCompoundSessionToken` per attempt; overrides wire header/RNTBD token without mutating `request.getHeaders()`. |
| **Explicit compound token on `Batch` or multi-master write** (Create, Upsert, Replace, Patch, Delete, ExecuteJavaScript) | `0:...,1:...` or `0:...;1:...` (contains `,` or `;`) | **Yes** | Same per-attempt scoping path. |
| **Explicit compound token on single-master non-Batch write** | `0:...,1:...` | **No** | `applySessionToken` removes `x-ms-session-token` before `performRequestInternal`. |
| **Explicit compound token under non-Session consistency** (Eventual, ConsistentPrefix, BoundedStaleness, Strong) | `0:...,1:...` | **No** | `applySessionToken` removes `x-ms-session-token` before `performRequestInternal`. |
| **Master / control-plane operation or `QueryPlan`** (Database, Collection, Offer, PartitionKeyRange, User, Permission, Trigger, UDF, StoredProcedure CRUD, `QueryPlan`) | Any (including compound) | **No** | `applySessionToken` strips `x-ms-session-token` before `performRequestInternal`. |
| **Explicit single-segment token** (no `,` or `;`, e.g., `1:1#20#1=20` or gone parent `0:1#100`) | Single segment | **No** | Fast-path bypass (`indexOf(',') < 0 && indexOf(';') < 0`); forwarded verbatim with zero extra metadata lookups. |
| **Ambient session (no explicit header)** on Session-consistent read / Batch / multi-master write | Absent / empty | **No (resolved directly as partition-local)** | `applySessionToken` resolves a single physical range (`PARTITION_KEY_RANGE_ID` -> single physical PK / `PartitionKeyInternal.Empty` -> single-range `START_EPK`/`END_EPK`) and writes a single-range token via `SessionTokenHelper.setPartitionLocalSessionToken`. If no single range or metadata is available, no ambient token is added (no `resolveGlobalSessionToken` fallback). |
| **Standalone / bootstrap `RxGatewayStoreModel` without caches** (`collectionCache == null` or `partitionKeyRangeCache == null`) | Compound token | **No** | `shouldScopeCompoundSessionToken` returns `false`; header passes through unchanged without NPE. |

### 2.3 Compound Session Token Types Matrix

Once a request qualifies under Section 2.1, every compound token shape resolves deterministically based on token content and whether the client's cached `CollectionRoutingMap` is fresh or stale *(example assumes parent `0` split to child `1`, or parents `0` and `1` merged to `2`, or multi-level split `0 -> 1 -> 3`)*:

| # | Compound Token Type | Example | Cached Map Fresh | Cached Map Stale (Pre-Split / Pre-Merge) |
|---|---|---|---|---|
| 1 | **Active target + siblings** (`,` or `;`, including mixed delimiters and `>100 KiB` tokens) | `1:1#200,2:1#50` or `1:1#200;2:1#50` | **Pass 1:** sends `1:1#200` (0 refreshes) | **Pass 1 miss -> Pass 2:** refreshes once, sends `1:1#200` |
| 2 | **Duplicate target segments** | `1:1#100,1:1#200,2:1#50` | **Pass 1:** merges via `ISessionToken.merge` -> sends `1:1#200` (0 refreshes) | **Pass 1 miss -> Pass 2:** refreshes once, merges -> sends `1:1#200` |
| 3 | **Target + parent(s)** | `0:1#100,1:1#200` | **Pass 1:** merges `0 + 1` -> sends `1:1#200` (0 refreshes) | **Pass 1** sends `0:1#100` -> **Step 5:** response returns from `1 != 0`; refreshes once; if response LSN `< 1#200`, performs **1 in-region retry** with `1:1#200` |
| 4 | **Parent-only (post-split)** | `0:1#100,9:1#20` | **Pass 1 miss -> Pass 2:** re-keys parent `0` -> sends `1:1#100` | **Pass 1:** sends `0:1#100` (no newer child segment exists; response refreshes cache for next request) |
| 5 | **Multi-parent (post-merge `0,1 -> 2`)** | `0:1#100,1:1#150` | **Pass 1 miss -> Pass 2:** merges `0 + 1`, re-keys -> sends `2:1#150` | **Pass 1** sends `0:1#100` -> **Step 5:** response returns from `2 != 0`; refreshes once, merges `0 + 1`; if response LSN `< 1#150`, performs **1 in-region retry** with `2:1#150` |
| 6 | **Grandparent + grandchild (`0 -> 1 -> 3`)** | `0:1#100,3:1#300` | **Pass 1** (cache at `3`): sends `3:1#300` (0 refreshes) | **Cache at intermediate `1`:** Pass 1 misses -> Pass 2 refreshes to `3`, sends `3:1#300`. **Cache at `0`:** Pass 1 sends `0:1#100` -> **Step 5:** sees `3 != 0`, refreshes to `3`, retries once with `3:1#300` if lagging |
| 7 | **Cross-version merge** (e.g., region add/remove bumped version `1 -> 2`) | `0:1#500#1=500,1:2#50#1=50` | **Pass 1:** `VectorSessionToken.merge` picks higher version (`2`), takes its region set and false-progress-protected `globalLsn` | Same after Pass 2 / Step 5 refresh |
| 8 | **Target + unrelated / unknown ranges** | `1:1#200,999:1#10` | **Pass 1:** validates all segments, ignores `999`, sends `1:1#200` (0 refreshes) | **Pass 1 miss -> Pass 2:** refreshes once, sends `1:1#200` |
| 9 | **Unrelated ranges only / empty delimiters / whitespace-mismatched IDs** | `98:1#10,99:1#20` or `,,,` or `"0:1#10, 1:1#20"` | **Pass 2 -> Fallback:** omits wire token (eventual) + bounded 512-char diagnostic + `WARN` | Same |
| 10 | **Valid token + unresolved / multi-range target** | `0:1#10,1:1#20` (multi-range EPK or gone `pkRangeId`) | **Pass 2 -> Fallback:** omits wire token (gone `pkRangeId` gets `410/1002` -> split recovery retries children with preserved token) | Same |
| 11 | **Incompatible same-version region sets when merging matching segments** | `0:5#100#1=100,0:5#200#1=200#2=50` | **Fail-fast:** `VectorSessionToken.merge` throws `InternalServerErrorException` (`INVALID_REGIONS_IN_SESSION_TOKEN`), matching Compute Gateway & Direct | Same |
| 12 | **Malformed segment anywhere** (missing `:`, extra `:`, invalid vector, trailing space, legacy V1 `0:500`) | `1:1#200,bad` or `1:1#200,2:invalid` | **Fail-fast:** throws `BadRequestException` (`CosmosException`, HTTP 400), no wire request | Same |
| 13 | **Valid token + missing metadata (`ValueHolder(null)`)** | Any valid token when cache returns `null` | **Fail-fast:** throws `IllegalStateException` / `CollectionRoutingMapNotFoundException`, no wire request | Same |

*(Note on container delete + recreate with the same name: stale `collectionCache` receives `410 / 1000` (`InvalidPartitionException`), refreshes `collectionCache`, and retries with the preserved compound token; matching numeric range IDs with higher old LSNs surface `404 / 1002`, identical across Direct, Gateway V1, and Gateway V2 since Cosmos DB session tokens do not encode collection RID.)*

---

## 3. Actions Taken to Determine Scope

Before sending each Gateway attempt (including retries and hedges), the SDK narrows a compound session token down to a single physical partition in four pre-send steps (using at most one forced routing-map refresh), followed by a post-response verification step for stale-cache point splits:

```mermaid
flowchart TD
    A[Request with compound session token] --> B[1. Load container partition-key definition<br/>and cached partition map]
    B --> C[2. Identify the single target physical partition]
    C --> D[3. Pass 1: Require an exact target match,<br/>then merge matching target and parent segments]
    D -- Found --> E[4. Send only that partition's merged token on the wire<br/>keep original token intact]
    D -- Not found --> F[Refresh the partition map once<br/>and re-identify the target partition]
    F --> G[Pass 2: Merge all matching target<br/>and parent partition segments]
    G -- Found --> E
    G -- Not found --> H[Cannot be scoped: omit wire session token<br/>record diagnostics + WARN log]
    E --> I[5. If response pkRangeId != sentRangeId<br/>and eligible op lags refreshed child token,<br/>refresh once and retry once in-region]
```

### Step 1 — Load Container Metadata and Partition Map
The SDK resolves the container's partition-key definition and fetches the container's cached physical partition map (routing map). Missing metadata (`collection.v == null`, `cached.v == null`, or `refreshed.v == null`) fails fast rather than falling back to eventual consistency (Section 5).

### Step 2 — Identify the Single Target Physical Partition
Using the partition map, the SDK determines which single physical partition the request targets, checking sources in priority order:

1. **Already-resolved partition**: Reuse a previously resolved partition only if it is still the exact active entry in the current partition map.
2. **Explicit physical partition ID**: If the request already carries a target partition-key range ID (for example, from cross-partition query fan-out, change feed, or a direct partition-range header), look up that partition directly.
3. **Full logical partition key (or empty system-key sentinel)**: If the request carries a complete logical partition key (every path component populated) — or the empty sentinel used for `PartitionKey.NONE` on system-key containers — hash it to an effective partition key (EPK) and look up the owning physical partition. Partial hierarchical partition keys (prefixes with fewer components than defined paths) are deliberately skipped here so they are not mis-hashed as point keys.
4. **Narrowed EPK range**: If the request specifies a start/end EPK range (such as a partial hierarchical partition key query or explicit EPK feed range), find all overlapping physical partitions and use the result **only if it overlaps exactly one physical partition**.

If none of these yields a single physical partition, the target is treated as unresolved.

### Step 3 — Select the Partition's Progress (Two-Pass Matching)
While scanning the compound token (splitting on `,` and `;`), the SDK validates **every** `<partitionId>:<vector>` segment upfront (failing fast with `BadRequestException` on any malformed segment, even an unrelated one), then selects and merges the applicable progress (matching Compute Gateway's `SessionTokenHelper.GetLocalSessionToken` and Java Direct mode):

- **Pass 1 (Cached partition map — exact target match required)**: Look for segments matching `{target.getId()} ∪ target.getParents()`, but proceed on Pass 1 **only if at least one exact `target.getId()` match is present**.
  - Requiring an exact target match on Pass 1 ensures that if the local partition map is stale (for example, it still knows about a pre-split parent or intermediate partition while the caller's token already contains a newer post-split child), Pass 1 misses and triggers a refresh to discover the newer child partition.
  - When at least one exact target match is found, all matching target and parent segments (including duplicate entries) are merged via `ISessionToken.merge(...)` and the SDK proceeds directly to Step 4 with zero refresh.
- **Pass 2 (After one forced refresh — target + parent merge)**: If Pass 1 returns `null`, the SDK refreshes the partition map **once**, re-identifies the target physical partition, and merges all matching segments in `{refreshedTarget.getId()} ∪ refreshedTarget.getParents()` via `ISessionToken.merge(...)`, labeling the merged result with `refreshedTarget.getId()` so read-your-writes barriers are preserved across splits and merges. If no segment matches (or `refreshedTarget == null`), the SDK falls back to omitting the wire token (see Section 4).

### Step 4 — Write Only to the Per-Attempt Wire Request
The SDK **never** overwrites the caller's original compound token on the request or options. Instead, it writes `<targetPartitionId>:<scopedToken>` (or omits the token when it cannot be scoped) only onto the outgoing per-attempt HTTP headers (Gateway V1) or RNTBD frame (Gateway V2).

### Step 5 — Post-Response Stale-Split Verification (Single In-Region Retry)

Unlike Direct mode (where contacting a gone parent replica returns `410 / 1002`), point-key-routed Gateway operations (`readItem`, single-PK `queryItems`, `Batch`, `ExecuteJavaScript`, and multi-master point writes) send `PartitionKey` / point `EffectivePartitionKey` rather than `PartitionKeyRangeId`. Compute Gateway and Thin Proxy absorb splits internally for point keys and return `200` / `304` / `404-0` / `412` directly from the new child partition. If the client's cache was stale on parent `0` and the caller's compound token carried **both** `0` and newer child `1` (`0:1#100,1:1#200`), Pass 1 matched `0` without refreshing and could receive a response from a lagging replica of child `1` (e.g., at `1#150`).

Step 5 closes this window in `RxGatewayStoreModel` (shared identically by Gateway V1 and Gateway V2 via inheritance) **without** speculative pre-send `/pkranges` calls or mutable cooldown state by relying strictly on the server's authoritative response headers (`PARTITION_KEY_RANGE_ID` — stripping any `<collectionRid>,` prefix — falling back to the `<pkRangeId>:` prefix of response `x-ms-session-token`) and strongly consistent `/pkranges` metadata:

| # | Operation | Response / Error | `responsePkRangeId` vs `sentRange` | Refreshed `requiredToken` vs `responseToken` | Action |
|---|---|---|---|---|---|
| 1 | Any | Any | Equal or absent | — | **No refresh, no retry** (99.99% fast path — zero I/O, zero parsing). |
| 2 | Read-only (`Read`, `Query`, `SqlQuery`, `ReadFeed`) | `2xx` / `304` / `404-0` | Different (`"1" != "0"`) | `requiredToken == null` | Refresh map once; **no retry** (no barrier for child `"1"`). |
| 3 | Read-only | `2xx` / `304` / `404-0` | Different | `requiredToken.isValid(responseToken) == true` | Refresh map once; **no retry** (replica already caught up to `requiredToken`). |
| 4 | Read-only | `2xx` / `304` | Different | `responseToken` absent, lags (`isValid == false`), or throws region mismatch | Refresh map once; **1 in-region retry** with `1:<requiredToken>`. |
| 5 | Read-only | `404 / 0` (`NotFoundException`, substatus `!= 1002`) | Different | `responseToken` absent, lags, or throws region mismatch | Refresh map once; **1 in-region retry** with `1:<requiredToken>` (newly written item missing on lagging replica). |
| 6 | Read-only | `404 / 1002`, `410 / 1002`, `429`, `503`, `400`, etc. | Any | — | **No Step-5 retry** — existing retry policies already retry with preserved original compound token. |
| 7 | Multi-master `Replace`, `Patch`, `Delete` | `404 / 0` (substatus `!= 1002`) or `412` (`PreconditionFailed`) | Different | `responseToken` absent, lags, or throws region mismatch | Refresh map once; **1 in-region retry** with `1:<requiredToken>` (nothing committed on server; lagging replica had missing doc or stale ETag). |
| 8 | Multi-master `Replace`, `Patch`, `Delete` | `404 / 0` or `412` | Different | `requiredToken == null` or `isValid == true` | Refresh map once; **no retry** (item genuinely absent or real ETag conflict). |
| 9 | Any write (`Create`, `Upsert`, `Replace`, `Patch`, `Delete`, `Batch`, `ExecuteJavaScript`) | `2xx` | Different | — | **Never retry** (already committed); `captureSessionTokenAndHandlePartitionSplit` refreshes cache for subsequent requests. |
| 10 | `Create`, `Upsert`, `Batch`, `ExecuteJavaScript` | Any error (`409`, `404/0`, `412`, etc.) | Different | — | **Never Step-5 retry** (non-idempotent / operations with side effects). |
| 11 | Eligible row (2–5, 7–8) | Split detected; forced refresh returns `null` or throws | Different | Refresh failed | **Propagate failure** (`CollectionRoutingMapNotFoundException` or lookup error) — never silently return an unverified stale response. |

**Resolution and buffer safety during Step 5:** Because `/pkranges` reads from master under Strong consistency, the forced refresh returns the active routing map containing `responsePkRangeId`. Step 5 looks up `refreshed.v.tryGetRangeByPartitionKeyRangeId(responsePkRangeId)` (falling back to `resolveCompoundSessionTokenRange` if needed) to obtain the real `PartitionKeyRange` and its `parents`, then re-scopes `originalToken` with `includeParents = true`. Calling `executePreparedRequest(request, requestUri)` directly structurally caps the retry to **at most one** in-region attempt against the same endpoint. Because `StoreResponse` already releases its underlying Netty `ByteBuf` in `StoreResponse.parseResponsePayload`'s `finally` block during construction, discarding a stale `RxDocumentServiceResponse` requires no manual buffer release and leaks nothing.

---

## 4. Behavior When a Compound Session Token Cannot Be Scoped

### 4.1 Exhaustive List of Fallback Conditions

A syntactically valid compound session token **cannot be scoped** for an attempt if metadata lookup succeeds and, after at most one forced routing-map refresh, **any** of the following holds:

1. **Unresolved target physical range** (`refreshedTarget == null`):
   - Request carries no range ID, no single physical partition key, and no single-range EPK interval; OR
   - Request's `START_EPK`/`END_EPK` overlaps `0` or `>1` physical ranges; OR
   - Request's explicit `PartitionKeyRangeIdentity` refers to a range ID that no longer exists in the refreshed routing map (e.g., an obsolete pre-split parent range ID).
2. **No applicable segment in the token**: Neither `refreshedTarget.getId()` nor any ID in `refreshedTarget.getParents()` appears in the compound token (for example, a token containing only unrelated range IDs, empty delimiters, or tokens from another container).

### 4.2 Exact Observable Actions Taken on Fallback

When Pass 2 returns `null`, the SDK executes the following deterministic sequence:

1. **Clear scoped progress**: Sets `request.requestContext.sessionToken = null`.
2. **Do not substitute ambient session state**: `sessionContainer` is never consulted as a fallback for an explicit caller-supplied token.
3. **Omit the session token on the wire (eventual consistency fallback for that attempt)**:
   - Gateway V1: `x-ms-session-token` is removed from the outgoing `HttpHeaders`.
   - Gateway V2: RNTBD `SessionToken` (`0x0005`) is omitted from the outgoing frame.
   - Requested consistency headers (`x-ms-consistency-level` / `x-ms-cosmos-read-consistency-strategy`) are **not** modified.
4. **Record bounded diagnostic entry in `CosmosDiagnostics`** (`SessionTokenHelper.recordUnmatchedSessionToken`):
   - Always adds a message to `request.requestContext.getSessionTokenEvaluationResults()` (serialized into `GatewayStatistics.sessionTokenEvaluationResults`), regardless of log configuration.
   - If `originalToken.length() > 512` (`MAX_DIAGNOSTIC_SESSION_TOKEN_LENGTH`), truncates the token in diagnostics to the first 512 characters plus `"... (truncated, length=<N>)"` so oversized (>32 KiB) tokens do not bloat `CosmosDiagnostics`.
   - Format: `"The session token : <token-or-truncated> for pkRangeId : <targetId-or-empty> and collectionRid : <collectionRid> could not be evaluated, the request will fallback to eventual consistency."`
5. **Emit `WARN` log (config-gated)**:
   - If `Configs.shouldLogIncorrectlyMappedSessionToken()` (`COSMOS.SHOULD_LOG_INCORRECTLY_MAPPED_USER_SESSION_TOKEN`, default `true`) is enabled, logs the full `originalToken`, `pkRangeId`, and `collectionRid` at `WARN`.
6. **Do not synthesize split exceptions**: Scoping does **not** throw `PartitionKeyRangeGoneException`. If the request carried a stale `PartitionKeyRangeIdentity` that caused `refreshedTarget == null`, the wire request proceeds without a session token, the backend returns `410 / 1002`, and existing split-recovery policies (`PartitionKeyRangeGoneRetryPolicy` / `FeedRangeContinuation`) split and retry against the new child ranges using the **preserved original compound token**.
7. **Preserve caller state**: `request.getHeaders().get(SESSION_TOKEN)` and the caller's request options (`CosmosItemRequestOptions` / `CosmosQueryRequestOptions`) remain untouched.

---

## 5. Error Conditions vs. Fallback Conditions

Eventual-consistency fallback applies **only** to syntactically valid tokens when metadata lookup succeeds. The following conditions remain hard errors and **never** fall back to eventual consistency:

| Condition | Behavior | Wire Request Sent? |
|---|---|---|
| **Malformed segment anywhere in the token** (missing `:`, extra `:`, invalid vector format — even in an unrelated segment or after a valid/duplicate match) | Fails fast client-side with `BadRequestException` (`CosmosException`, HTTP 400) via `SessionTokenHelper.tryParse(...)` | **No** — fails fast before HTTP dispatch. |
| **Incompatible same-version region sets when merging matching segments** | `VectorSessionToken.merge(...)` throws `InternalServerErrorException` (`INVALID_REGIONS_IN_SESSION_TOKEN`), matching Compute Gateway and Direct mode | **No** |
| **Collection cache returns `null` (`collection.v == null`) or errors** | Fails fast with `IllegalStateException("Collection cannot be null")` or the underlying lookup exception | **No** |
| **Routing map cache returns `null` (`cached.v == null` or `refreshed.v == null`) or errors** (including during Step 5 refresh) | Fails fast with `CollectionRoutingMapNotFoundException` or the underlying lookup exception | **No** (or discards stale response in Step 5) |
| **Unattainable LSN in a matched target or parent segment** (e.g., `lsn + 1_000_000`) | Scoped `<targetId>:<advancedToken>` is sent on the wire; backend enforces the barrier and returns `404 / 1002 (READ_SESSION_NOT_AVAILABLE)` | **Yes** — barrier enforced. |

### Why Malformed Tokens and Missing Metadata Fail Fast (and Parity Notes)

- **Preserving prior Gateway V1 rejection behavior**: Before client-side scoping, Gateway V1 forwarded the full compound token to Compute Gateway, where the server's `SessionTokenHelper.GetLocalSessionToken` parsed **every** comma- or semicolon-separated segment and rejected any malformed segment (even an unrelated one) with **HTTP 400 (`CosmosException`, `statusCode == 400`)**. Once the client strips non-matching segments before sending, Compute Gateway never sees those segments — so validating all segments client-side prevents a previously rejected 400 from silently succeeding with 200.
- **Direct `BadRequestException` parity**: `scopeCompoundSessionToken` uses `SessionTokenHelper.tryParse(...)` and throws `BadRequestException` (`CosmosException`, HTTP 400) directly for every malformed segment (both invalid `:` structure and invalid vector syntax) rather than `SessionTokenHelper.parse(...)`'s wrapped `RuntimeException`, preserving exact exception-type parity with prior Gateway V1 behavior.
- **Fail-fast on `null` metadata holders**: `RxPartitionKeyRangeCache.tryLookupAsync` converts non-1002 metadata `404` responses into `ValueHolder(null)`. Silently falling back to an omitted session token on `collection.v == null`, `cached.v == null`, or `refreshed.v == null` would dispatch a tokenless data read and discard a valid caller session barrier (for example, a parent-only advanced barrier after a split when the forced refresh returns `ValueHolder(null)`). Failing fast with `IllegalStateException` / `CollectionRoutingMapNotFoundException` guarantees no tokenless read is sent when metadata resolution fails.

---

## 6. State Ownership, Retries, and Concurrency

- **Original token preserved on the logical request**: `request.getHeaders().get(SESSION_TOKEN)` is never overwritten during scoping or serialization; only the fresh per-attempt wire copy (`HttpHeaders` on V1, `RntbdRequest` on V2) receives the narrowed token or omission.
- **Retries (`GatewayRetryWithRetryPolicy`, `ClientRetryPolicy`, `PartitionKeyRangeGoneRetryPolicy`)**: Because preparation runs inside `performRequestInternal` on each attempt and the logical request retains the original compound token, every retry re-evaluates against the latest routing map (for example, re-scoping from parent `0` on attempt 1 to child `1` on attempt 2 after a split).
- **Post-response split retry safety**: Step 5 invokes `executePreparedRequest(request, requestUri)` directly (structurally capped at one in-region retry, so it cannot loop), never retries committed writes, and safely discards any stale response without leaking Netty buffers (`StoreResponse` releases its `ByteBuf` on construction).
- **Concurrent availability hedges**: `RxDocumentServiceRequest.clone()` deep-copies `headers` and clones `requestContext` (`resolvedPartitionKeyRange`, `sessionToken`), so primary and hedged attempts scope and serialize independently without racing on shared maps or fields.
- **Unrelated unknown range IDs**: Unknown or repeated **non-matching** range IDs in the compound token do not veto a valid match for the target (or parent) range, provided every segment is syntactically valid.

---

## 7. Transport Comparison (Gateway V1, Gateway V2, Direct)

| Aspect | Gateway V1 (`RxGatewayStoreModel`) | Gateway V2 (`ThinClientStoreModel`) | Direct Mode (`StoreReader` / `ConsistencyWriter`) |
|---|---|---|---|
| **Compound token preparation** | Shared `RxGatewayStoreModel.prepareCompoundSessionToken` | Inherited from `RxGatewayStoreModel` | `SessionTokenHelper.setPartitionLocalSessionToken` (`getLocalSessionToken`) |
| **How original token is preserved** | Logical request untouched; scoped token written only to fresh per-attempt HTTP `HttpHeaders` | Logical request untouched; scoped token written only to per-attempt `RntbdRequest` | Overwrites `request.getHeaders()` in place, then restores original token on terminate (`setOriginalSessionToken`) |
| **Parent-range inheritance** | Merged with target on Pass 1 (if exact target present) and Pass 2 (after 1 refresh) | Merged with target on Pass 1 (if exact target present) and Pass 2 (after 1 refresh) | Always merged across target + parents |
| **Stale-cache parent+child split recovery** | Step 5 response-header verification + 1 in-region retry | Step 5 inherited from `RxGatewayStoreModel` | Backend replica returns `410 / 1002` -> refresh & retry |
| **Duplicate target/parent entries** | Merged via `ISessionToken.merge(...)` | Merged via `ISessionToken.merge(...)` | Merged via `highestSessionToken.merge(...)` |
| **Fallback when scoping fails** | Omit `x-ms-session-token` (eventual) + bounded diagnostic + `WARN` | Omit RNTBD `SessionToken` (eventual) + bounded diagnostic + `WARN` | Omit `x-ms-session-token` (eventual) + diagnostic + `WARN` |
| **Ambient token when range unresolved** | Omitted (no `resolveGlobalSessionToken` fallback) | Omitted (no `resolveGlobalSessionToken` fallback) | N/A (address resolution always resolves a single range) |

---

## 8. Validation and Acceptance Matrix

All scenarios below are implemented and verified in PR #51626:

| Case | Verification Coverage | Test Suite |
|---|---|---|
| Exact match & merging (point ops, single-range EPK, HPK prefix, direct `PARTITION_KEY_RANGE_ID` header, system-key `PartitionKeyInternal.Empty`, `,`/`;` delimiters, duplicate target/parent merging, child+parent merging) | Wire token equals `<targetId>:<mergedToken>`; original compound header unchanged; zero refresh when exact target matches on Pass 1 | `RxGatewayStoreModelTest`, `ThinClientRangeHeadersTest`, `SessionTokenHelperTests`, `GatewayCompoundSessionTokenE2ETest` |
| Stale parent cache + post-split child compound token (including stale intermediate range with parent & grandchild in token) | Pass 1 misses (no exact match for stale intermediate); exactly 1 forced refresh; Pass 2 selects/merges child/grandchild token | `RxGatewayStoreModelTest`, `GatewaySessionTokenSplitE2ETest` |
| Post-split parent-only compound token (single parent, duplicate parent, multi-parent merge, and advanced parent barrier) | Pass 1 misses; 1 forced refresh; Pass 2 re-keys merged parent progress as `<childId>:<token>`; advanced parent barrier enforced with `404/1002` | `SessionTokenHelperTests`, `RxGatewayStoreModelTest`, `GatewaySessionTokenSplitE2ETest` |
| Fallback cases (missing target, multi-range EPK overlap, unrelated ranges only) | Wire token omitted (`null` / absent RNTBD token); bounded (`<= 512` char preview + `length=`) diagnostic recorded; `WARN` gated by config | `SessionTokenHelperTests`, `RxGatewayStoreModelTest`, `GatewayCompoundSessionTokenE2ETest` |
| Missing metadata (`collection.v == null`, `cached.v == null`, `refreshed.v == null` including after parent-only Pass-1 miss) | Fails fast with `IllegalStateException` / `CollectionRoutingMapNotFoundException`; `HttpClient.send` never invoked | `RxGatewayStoreModelTest`, `ThinClientRangeHeadersTest` |
| Malformed segment (matching or non-matching) | Throws `BadRequestException` (`CosmosException`, HTTP 400); `HttpClient.send` never invoked | `SessionTokenHelperTests`, `RxGatewayStoreModelTest` |
| Null-cache safety (`collectionCache == null` or `partitionKeyRangeCache == null`) | No NPE; compound header passes through unchanged | `RxGatewayStoreModelTest` |
| Retries and concurrent cross-region availability hedges | Original compound token preserved across attempts and hedge clones | `RxGatewayStoreModelTest`, `GatewayCompoundSessionTokenE2ETest` |
| >32 KiB (68 KiB) compound tokens over live HTTP/2 Gateway V1 & Gateway V2 | Zero HTTP/2 `GOAWAY` / `503-10001`; single-partition wire tokens verified end-to-end | `GatewayCompoundSessionTokenE2ETest`, `GatewaySessionTokenSplitE2ETest` |
| Step 5: stale parent cache (`0`) + compound token `0:1#100,1:1#200` + lagging `200` (`1:1#150`) | Refreshes routing map once, discards stale response (0 `ByteBuf` leaks), executes 1 in-region retry with `1:1#200`, returns retry response (tested on both V1 and V2, including `<collectionRid>,<pkRangeId>` header format and `SESSION_TOKEN` prefix fallback) | `RxGatewayStoreModelTest`, `ThinClientRangeHeadersTest` |
| Step 5: stale parent cache (`0`) + compound token `0:1#100,1:1#200` + caught-up `200` (`1:1#250`) | Refreshes routing map once, skips retry (`1#200.isValid(1#250) == true`), returns initial `200` (1 wire request total) | `RxGatewayStoreModelTest` |
| Step 5: stale parent cache (`0`) + lagging `404/0` on read or `404/0` / `412` on multi-master `Replace`/`Patch`/`Delete` (vs. `404/1002` or single-master) | Refreshes routing map once, executes 1 in-region retry with `1:1#200`; `404/1002` and single-master writes are not retried in Step 5 | `RxGatewayStoreModelTest` |
| Step 5: stale parent cache (`0`) + `2xx` write or `Create`/`Upsert`/`Batch`/`ExecuteJavaScript` error | Never retries in Step 5 (1 wire request total, 0 forced refreshes) | `RxGatewayStoreModelTest` |
| Step 5: stale pre-merge cache (`0`) + multi-parent token `0:1#100,1:1#150` + lagging `200` from merged child `2` (`2:1#120`) | Refreshes routing map once, merges `0 + 1`, executes 1 in-region retry with `2:1#150` | `RxGatewayStoreModelTest` |
| Step 5: split detected + forced refresh returns `ValueHolder(null)` | Discards stale response (0 `ByteBuf` leaks) and fails fast with `CollectionRoutingMapNotFoundException` | `RxGatewayStoreModelTest` |
