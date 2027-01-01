# PPCB failed-over physical partition count

- **Status:** Implemented and live-validated (Direct, Compute Gateway, Thin-Client; multi-container)
- **Date:** 2026-12-03

[Metric contract](#1-metric-contract) | [Source of truth](#2-source-of-truth) | [Collection](#3-collection-and-publication) | [Lifecycle and cost](#4-lifecycle-and-cost) | [Validation](#5-acceptance-tests) | [Rejected alternatives](#6-rejected-alternatives)

## 1. Metric contract

An operator needs to know how many distinct physical partitions **this Cosmos client** considers failed over for **this container**. Request counters answer a different question: a busy failed-over range can generate thousands of attempts, and an idle range can remain failed over without generating any. Summing this gauge across clients would count *client observations*, not unique partitions in the account.

**Agreed definition:** Count PPCB's own tracked range entries. An entry contributes **one** to its container while PPCB marks at least one of its regions as `Unavailable`, regardless of how many regions are unavailable. When all regions recover or the entry is removed, it contributes nothing. This measures the client's breaker state, not the service's partition inventory or whether a retry succeeded elsewhere.

| External contract | Value |
| --- | --- |
| Instrument | Micrometer gauge `cosmos.client.ppcb.failed_over_partitions`; base unit: `count`. Its value is the current count of tracked partition ranges with at least one unavailable region, not a cumulative count of failover events. |
| Identity | Reuse the existing `ClientCorrelationId` tag, preserving the exact value emitted by the client's other SDK meters when unique on the `MeterRegistry`. On active collision with another live client on the same `MeterRegistry`, PPCB appends an internal numeric suffix (`<id>#2`, `<id>#3`, ..., using `#` which `ClientTelemetryMetrics.escape()` always percent-encodes so a suffix can never match another client's real ID) for this gauge only so each live client keeps an independent gauge and isolated lifecycle without modifying other SDK meters. Pair it with the existing `Container` tag (`account/database/container`); do not export a new client-instance tag or the container RID. Multiple handles to the same container on one client share one series. |
| Excluded dimensions | No range ID, logical partition key, region, endpoint, operation, status, or read/write label, even if enabled on other meters. |
| Scope and gate | Client-side only. When PPCB and client Micrometer metrics (`OperationSummary`) are enabled, this gauge is enabled automatically. No additional customer setting is required. Existing per-meter options can still disable it. Configuring metrics must **never** enable PPCB. Request diagnostic thresholds do not apply. |
| Non-goals | No service-side partition inventory, PPAF failover, account failover, request counting, new public client/container getter, or change to routing, retries, probes, or failback. |

Example: for one client and container, range `0` is unavailable in two regions and range `3` in one. The gauge is **2**, not 3. Recovering just one of range `0`'s two regions leaves the gauge at **2**. A second client may legitimately report a different value for the same container.

## 2. Source of truth

- Each [document client](https://github.com/Azure/azure-sdk-for-java/blob/main/sdk/cosmos/azure-cosmos/src/main/java/com/azure/cosmos/implementation/RxDocumentClientImpl.java) creates its own [PPCB manager](https://github.com/Azure/azure-sdk-for-java/blob/main/sdk/cosmos/azure-cosmos/src/main/java/com/azure/cosmos/implementation/perPartitionCircuitBreaker/GlobalPartitionEndpointManagerForPerPartitionCircuitBreaker.java), which owns the range-to-regional-health map. Only `LocationHealthStatus.Unavailable` counts as an exclusion (`HealthyWithFailures` and `HealthyTentative` do not), so raw map size is not the failed-over count.
- The [range wrapper](https://github.com/Azure/azure-sdk-for-java/blob/main/sdk/cosmos/azure-cosmos/src/main/java/com/azure/cosmos/implementation/PartitionKeyRangeWrapper.java) carries the collection RID and [range](https://github.com/Azure/azure-sdk-for-java/blob/main/sdk/cosmos/azure-cosmos/src/main/java/com/azure/cosmos/implementation/PartitionKeyRange.java) (equality includes range ID and bounds, so each tracked entry is counted independently). `updateStaleLocationInfo` recovers unavailable partitions on its [configured default interval](https://github.com/Azure/azure-sdk-for-java/blob/main/sdk/cosmos/azure-cosmos/src/main/java/com/azure/cosmos/implementation/Configs.java) (60 seconds), while all-regions-unavailable removal and config resets drop tracking entries rather than emitting synthetic counts.
- Each [async client](https://github.com/Azure/azure-sdk-for-java/blob/main/sdk/cosmos/azure-cosmos/src/main/java/com/azure/cosmos/CosmosAsyncClient.java) owns its effective `ClientCorrelationId` (defaulting to the per-client ID from [RxDocumentClientImpl](https://github.com/Azure/azure-sdk-for-java/blob/main/sdk/cosmos/azure-cosmos/src/main/java/com/azure/cosmos/implementation/RxDocumentClientImpl.java)) and registers its `MeterRegistry` with [client telemetry](https://github.com/Azure/azure-sdk-for-java/blob/main/sdk/cosmos/azure-cosmos/src/main/java/com/azure/cosmos/implementation/clienttelemetry/ClientTelemetryMetrics.java); process/host identity remains the exporter's responsibility.
- Container RIDs are resolved to `Container` tags via zero-I/O local collection-cache peeks only. Unknown bindings and stale RIDs from deleted/recreated containers are skipped rather than triggering metadata I/O or emitting `NONE`.

## 3. Collection and publication

**Implemented flow:** manager-owned per-RID `AtomicLong` (`failedOverPartitionCountByCollectionRid`) updated inline via per-partition `AtomicReference<AtomicLong> countedCounter` on `PartitionLevelLocationUnavailabilityInfo` -> `PerPartitionCircuitBreakerMetrics` lazily registers a sparse Micrometer gauge storing the bound `rid` and reading `Math.max(0L, counter.get())` directly from the manager's map.

1. Track `AtomicReference<AtomicLong> countedCounter` on each `PartitionLevelLocationUnavailabilityInfo` inside `partitionKeyRangeToLocationSpecificUnavailabilityInfo`, without modifying `updateStaleLocationInfo()`'s Reactor pipeline or adding a scan loop.
2. When a partition range breaches its failure threshold with failover possible and `countedCounter.compareAndSet(null, counter)` succeeds inside `compute(...)`, the manager increments its own per-RID `AtomicLong` inline and notifies `PerPartitionCircuitBreakerMetrics.ensureGaugeRegistered(collectionRid)` outside the map compute. Additional unavailable regions on the same range see `countedCounter != null` and do not double-count.
3. When the last unavailable region recovers (`handleLocationSuccessForPartitionKeyRange` or `recordFailbackSuccess`) or the entry is removed because no alternate region remains, `countedCounter.compareAndSet(counter, null)` succeeds and the manager decrements that exact `AtomicLong` inline (calling `metrics.refreshEnabledState()` to honor dynamic meter disablement). In `recordFailbackSuccess`, immediately re-check `hasUnavailableLocation()` and map membership (`partitionKeyRangeToLocationSpecificUnavailabilityInfo.get(wrapper) == this`) after clearing `countedCounter`; if another region became unavailable concurrently and `compareAndSet(null, counter)` restores it, skip the decrement. On the healthy request path, `countedCounter.get()` is a single volatile read (`null`).
4. `PerPartitionCircuitBreakerMetrics` lazily registers gauges per container via `gaugesByContainer.computeIfAbsent(...)`, storing only the active `collectionRid` and reading `failedOverPartitionCountByCollectionRid.get(rid)` (clamped at `>= 0`, `0` when absent) on each scrape. On `resetCircuitBreakerConfig(true)`, `clear()` drops old per-RID counters so gauges immediately read `0` while any new post-clear failover is preserved without race or counter swap; same-name recreated containers naturally bind to the new RID's counter.
5. At construction, claim the client's `ClientCorrelationId` value in an `IdentityHashMap<MeterRegistry, Set<String>>` (appending `#2`, `#3`, ... until unclaimed on active collision within the same `MeterRegistry`) and release it idempotently in `close()` (dropping the registry entry once empty). Catch any telemetry exception and log a warning (`LOGGER.warn`) so metrics never impact routing, recovery, or teardown.

## 4. Lifecycle and cost

The **sparse** gauge avoids registering every container a long-lived client has ever opened:

| Condition | Observable behavior |
| --- | --- |
| Disabled or never observed failed over | No series. Absence is not a measured zero. |
| First partition range transitions to `Unavailable` (with failover possible) | Register the gauge once for `(ClientCorrelationId, Container)` backed by an `AtomicLong` and increment it. Repeated failures on the same range create no meters and do not double-count. |
| Last failed-over range recovers or is removed | Decrement the `AtomicLong` (gauge clamps at `>= 0` on read). Keep the same gauge registered at zero until the client closes while telemetry remains enabled. If a range fails over again, increment the same gauge. No expiry timer. |
| Config reset | If PPCB stays enabled, clearing the manager's per-RID counter map causes existing gauges to read `0` while staying registered. If PPCB is disabled, remove owned gauges and clear state. |
| Meter disabled or client closed | Stop binding new gauges and retire the client's registered meters without removing another client's meters from a shared registry. |

With the meter off, register no meters and allocate no gauge or RID-tag entries. For 100,000 failed-over entries in one container, PPCB needs **one `AtomicLong`, one RID mapping, and one gauge**; PPCB's existing health map is not meter storage. Each gauge read is O(1).

Retained gauges and series scale with the number of distinct containers **ever observed failed over by each live client**, not the number of partitions, regions, or containers merely accessed. Closing the client releases its meters; backend retention is separate.

## 5. Acceptance tests

Deterministic unit tests use controlled health states, `VirtualTimeScheduler`, and a `SimpleMeterRegistry`:

| Scenario | Expected observation |
| --- | --- |
| Below-threshold failures; one region then two excluded for one range; exclude a second range | No initial series, then `1 -> 1 -> 2`; arbitrary repeated requests and retries do not change it. |
| 100,000 failed-over increments in one container | One gauge reports `100000` with constant meter cardinality (no per-range telemetry objects). |
| Partial recovery, last-region recovery via request success, and background failback with no new requests | The first range counts until its **last** exclusion clears. Background failback brings the gauge to `0` without a new customer request. |
| Two clients sharing a registry with distinct effective IDs (default and custom); two handles for one container | Each gauge uses the exact `ClientCorrelationId` and `Container` values on that client's existing metrics. Counts remain independent; handles do not duplicate meters. Closing one client leaves the other's gauge intact. |
| Two clients sharing a registry override their correlation IDs to the same value | First live client keeps the exact ID and second receives a suffix (`#2`, ...); closing either removes only its own gauge, released IDs are cleanly reclaimed, and double-close does not drop a reclaimed claim. |
| Concurrent failback/failure race, cache miss before cache fill, and paused `ensureGaugeRegistered` vs. disable/reset | Post-race gauge matches `hasUnavailableLocation ? 1 : 0`; cache miss followed by fill binds directly to the manager's live counter without underflow; paused `ensureGaugeRegistered` does not register after disable or reset. |
| Same container name in two databases; missing local RID/name binding; delete and recreate under the same name | Fully qualified names distinguish the databases. No unresolved-name series or metadata I/O. A stale deleted RID cannot increment the replacement container's gauge. |
| No-alternate-region removal, config reset (enabled and disabled), and client close | Removal decrements back to `0`; enabled reset zeroes gauges; disabled reset and close remove owned gauges and ignore subsequent updates. |
| Default enablement and disabled paths | With PPCB and client metrics enabled and no gauge-specific configuration, the first exclusion produces a gauge. With PPCB disabled, no registry, or the meter explicitly disabled, there is no registration. |
| PPAF without PPCB | A cross-region retry caused by PPAF alone must not produce a positive PPCB gauge. |

### Targeted live acceptance runs

Run a small selection from the [PPCB end-to-end tests](https://github.com/Azure/azure-sdk-for-java/blob/main/sdk/cosmos/azure-cosmos-tests/src/test/java/com/azure/cosmos/PerPartitionCircuitBreakerE2ETests.java). Require at least one passing, non-skipped gauge assertion in **each of three paths: Direct, Compute Gateway, and Thin-Client**. Compute Gateway and Thin-Client both use a Gateway-mode client; the mode or test group alone is not evidence of which path served the item request. Use the same gauge name and tags for all three; the path is test evidence, not a new metric dimension.

| Client path | Candidate | Acceptance signal |
| --- | --- | --- |
| Direct | `ppcbFailedOverPartitionsGaugeTracksFailoverAndRecovery` + `nonCanonicalPreferredRegions_ppcbShouldStillRouteCorrectly` | Keep assertions on routing to the second region and regional request counters. Observe `1` while excluded, `0` after recovery, and gauge removal on `close()`. |
| Compute Gateway | `ppcbFailedOverPartitionsGaugeTracksFailoverAndRecovery` with Thin-Client disabled | Verify the successful item read used the Compute Gateway (`:443`) endpoint in request diagnostics. Observe `1` while excluded, `0` after recovery, and removal on `close()`. |
| Thin-Client | Same test on a Thin-Client-capable multi-write account with Thin-Client explicitly enabled and HTTP/2 enabled (`fi-thinclient-multi-master`) | Require the existing `assertThinClientEndpointUsed` (`:10250`) diagnostic check on a successful item read as well as the same gauge and routing assertions. |
| Shared `execute(...)` matrix | All `execute(...)`-driven PPCB E2E tests | Verify `gauge >= 1` for partial-region failures (or `0`/absent when all applicable regions fail) during the existing recovery wait, and gauge removal after `close()`. |

## 6. Rejected alternatives

- **Periodic full-map scan or scrape-time scan:** Scanning `partitionKeyRangeToLocationSpecificUnavailabilityInfo` inside `updateStaleLocationInfo()` adds Reactor pipeline complexity and a periodic full scan; scanning on every Micrometer scrape couples SDK CPU cost to exporter polling frequency. Maintaining manager-owned per-RID `AtomicLong`s via `countedCounter` keeps reads O(1) and leaves `updateStaleLocationInfo()` untouched.
- **Eager registration or TTL-expiring gauges:** Registering a gauge on every opened container inflates cardinality for healthy clients; expiring recovered gauges on a background timer adds scheduler overhead and makes `0` indistinguishable from absence after recovery. Sparse registration retained at `0` until client `close()` gives clear recovery visibility with bounded cardinality.
- **Exporting a new `ClientInstanceId` tag:** Adding a third tag breaks tag symmetry with existing `cosmos.client.*` meters and increases series cardinality even for well-behaved single-client applications. Preserving `ClientCorrelationId` when unique and suffixing only on active duplicate-ID collision within the same `MeterRegistry` keeps the common case zero-overhead.
