# PPCB failed-over physical partition count

- **Status:** Implemented and live-validated (Direct, Compute Gateway, Thin-Client; multi-container)
- **Date:** 2026-12-03
- **Author:** Not specified

[Metric contract](#1-metric-contract) | [Source of truth](#2-source-of-truth) | [Collection](#3-collection-and-publication) | [Lifecycle and cost](#4-lifecycle-and-cost) | [Validation](#5-acceptance-tests) | [Decisions](#6-decisions-for-review)

## 1. Metric contract

An operator needs to know how many distinct physical partitions **this Cosmos client** considers failed over for **this container**. Request counters answer a different question: a busy failed-over range can generate thousands of attempts, and an idle range can remain failed over without generating any. Summing this gauge across clients would count *client observations*, not unique partitions in the account.

**Agreed definition:** Count PPCB's own tracked range entries. An entry contributes **one** to its container while PPCB marks at least one of its regions as `Unavailable`, regardless of how many regions are unavailable. When all regions recover or the entry is removed, it contributes nothing. This measures the client's breaker state, not the service's partition inventory or whether a retry succeeded elsewhere.

| External contract | Value |
| --- | --- |
| Instrument | Micrometer gauge `cosmos.client.ppcb.failed_over_partitions`; base unit: `count`. Its value is the current count of tracked partition ranges with at least one unavailable region, not a cumulative count of failover events. |
| Identity | Reuse the existing `ClientCorrelationId` tag, preserving the exact value emitted by the client's other SDK meters when unique on the `MeterRegistry`. On active collision with another live client on the same `MeterRegistry`, PPCB appends an internal numeric suffix (e.g. `<id>_2`, `<id>_3`) for this gauge only so each live client keeps an independent gauge and isolated lifecycle without modifying other SDK meters. Pair it with the existing `Container` tag (`account/database/container`); do not export a new client-instance tag or the container RID. Multiple handles to the same container on one client share one series. |
| Excluded dimensions | No range ID, logical partition key, region, endpoint, operation, status, or read/write label, even if enabled on other meters. |
| Scope and gate | Client-side only. When PPCB and client Micrometer metrics (`OperationSummary`) are enabled, this gauge is enabled automatically. No additional customer setting is required. Existing per-meter options can still disable it. Configuring metrics must **never** enable PPCB. Request diagnostic thresholds do not apply. |
| Non-goals | No service-side partition inventory, PPAF failover, account failover, request counting, new public client/container getter, or change to routing, retries, probes, or failback. |

Example: for one client and container, range `0` is unavailable in two regions and range `3` in one. The gauge is **2**, not 3. Recovering just one of range `0`'s two regions leaves the gauge at **2**. A second client may legitimately report a different value for the same container.

## 2. Source of truth

- Each [document client](https://github.com/Azure/azure-sdk-for-java/blob/main/sdk/cosmos/azure-cosmos/src/main/java/com/azure/cosmos/implementation/RxDocumentClientImpl.java) creates its PPCB manager. The [manager](https://github.com/Azure/azure-sdk-for-java/blob/main/sdk/cosmos/azure-cosmos/src/main/java/com/azure/cosmos/implementation/perPartitionCircuitBreaker/GlobalPartitionEndpointManagerForPerPartitionCircuitBreaker.java) owns the range-to-regional-health map. `getUnavailableRegionsForPartitionKeyRange` excludes exactly `LocationHealthStatus.Unavailable`. `HealthyWithFailures` and `HealthyTentative` are **not** exclusions. The size of the whole map therefore does not give the failed-over count.
- The [range wrapper](https://github.com/Azure/azure-sdk-for-java/blob/main/sdk/cosmos/azure-cosmos/src/main/java/com/azure/cosmos/implementation/PartitionKeyRangeWrapper.java) already carries the collection RID and range. The manager's `updateStaleLocationInfo` periodically recovers unavailable partitions using the [configured default interval](https://github.com/Azure/azure-sdk-for-java/blob/main/sdk/cosmos/azure-cosmos/src/main/java/com/azure/cosmos/implementation/Configs.java) (60 seconds). If no alternate location is available the manager drops the range entry; a configuration reset clears the map. Neither case warrants a synthetic failed-over count.
- [Range equality](https://github.com/Azure/azure-sdk-for-java/blob/main/sdk/cosmos/azure-cosmos/src/main/java/com/azure/cosmos/implementation/PartitionKeyRange.java) includes the range ID and its bounds. If PPCB tracks two entries with the same ID but different bounds, each is evaluated independently. The meter does not deduplicate IDs across topology changes or change the breaker's key.
- The **count belongs to the underlying client**, not to the correlation ID. Each [async client](https://github.com/Azure/azure-sdk-for-java/blob/main/sdk/cosmos/azure-cosmos/src/main/java/com/azure/cosmos/CosmosAsyncClient.java) creates its effective `ClientCorrelationId` tag and registers its configured registry with [client telemetry](https://github.com/Azure/azure-sdk-for-java/blob/main/sdk/cosmos/azure-cosmos/src/main/java/com/azure/cosmos/implementation/clienttelemetry/ClientTelemetryMetrics.java), which uses a shared composite registry. The [default ID](https://github.com/Azure/azure-sdk-for-java/blob/main/sdk/cosmos/azure-cosmos/src/main/java/com/azure/cosmos/implementation/RxDocumentClientImpl.java) distinguishes client instances in the process. When unique on a `MeterRegistry`, `PerPartitionCircuitBreakerMetrics` preserves that exact `ClientCorrelationId`. If another live client on the same `MeterRegistry` overrides its correlation ID to an already-claimed value, `PerPartitionCircuitBreakerMetrics` claims an internal suffixed value (`<id>_2`, `<id>_3`, ...) at construction and releases it on `close()`—scoped strictly to the PPCB gauge so `CosmosAsyncClient.clientCorrelationTag` for other SDK meters is unchanged—ensuring each live client keeps an independent gauge and isolated teardown lifecycle. Process/host identity remains the exporter's responsibility.
- Use the container RID internally and the standard `Container` tag externally. Bind the RID to a fully qualified container name using only identity already available locally in the collection cache. Skip registration if the binding is unknown; do not make a metadata call or publish ambiguous `NONE` labels. When a same-name container is recreated, ignore stale RIDs so an old container cannot pollute the replacement's count.

## 3. Collection and publication

**Implemented flow:** per-partition `AtomicBoolean countedAsFailedOver` on `PartitionLevelLocationUnavailabilityInfo` -> per-container `AtomicLong` in `PerPartitionCircuitBreakerMetrics` -> Micrometer gauge reads the `AtomicLong` directly.

1. Track a single `AtomicBoolean countedAsFailedOver` on each `PartitionLevelLocationUnavailabilityInfo` inside the existing `partitionKeyRangeToLocationSpecificUnavailabilityInfo` map. Do not touch `updateStaleLocationInfo()`'s Reactor pipeline or add an extra scan loop over tracked partitions.
2. Increment the container's `AtomicLong` once when a partition range's failure threshold is breached with failover possible and `countedAsFailedOver.compareAndSet(false, true)` succeeds. Additional unavailable regions on the same range see `countedAsFailedOver == true` and do not double-count.
3. Decrement the container's `AtomicLong` (clamped at `>= 0`) when the range's last unavailable region recovers (in `handleLocationSuccessForPartitionKeyRange` or `recordFailbackSuccess`) or when the entry is removed because no alternate region remains, guarded by `countedAsFailedOver.compareAndSet(true, false)`. On the healthy request path, `countedAsFailedOver.get()` is a single volatile boolean read (`false`).
4. Slight transient out-of-sync counts during concurrent reset/recovery races are acceptable. Catch and rate-limit-log any telemetry exception so telemetry never impacts routing or recovery. No extra metadata requests, address lookups, connection probes, or background threads.

## 4. Lifecycle and cost

The **sparse** gauge avoids registering every container a long-lived client has ever opened:

| Condition | Observable behavior |
| --- | --- |
| Disabled or never observed failed over | No series. Absence is not a measured zero. |
| First partition range transitions to `Unavailable` (with failover possible) | Register the gauge once for `(ClientCorrelationId, Container)` backed by an `AtomicLong` and increment it. Repeated failures on the same range create no meters and do not double-count. |
| Last failed-over range recovers or is removed | Decrement the `AtomicLong` to `0` (clamped at `>= 0`). Keep the same gauge registered at zero until the client closes while telemetry remains enabled. If a range fails over again, increment the same gauge. No expiry timer. |
| Config reset | If PPCB stays enabled, reset all container counters to `0` while keeping gauges registered. If PPCB is disabled, remove owned gauges and clear state. |
| Meter disabled or client closed | Stop updating, drop that client's counters, and retire meters it exclusively owns. Do not remove another client's meter from a shared registry. |

With the meter off, register no meters and allocate no counter maps. For 100,000 failed-over entries in one container, the meter needs **one `AtomicLong`, one RID mapping, and one gauge**; PPCB's existing health map is not meter storage. Each gauge read is O(1).

Retained gauges and series scale with the number of distinct containers **ever observed failed over by each live client**, not the number of partitions, regions, or containers merely accessed. Closing the client releases its meters; backend retention is separate.

## 5. Acceptance tests

Deterministic unit tests use controlled health states, `VirtualTimeScheduler`, and a `SimpleMeterRegistry`:

| Scenario | Expected observation |
| --- | --- |
| Below-threshold failures; one region then two excluded for one range; exclude a second range | No initial series, then `1 -> 1 -> 2`; arbitrary repeated requests and retries do not change it. |
| 100,000 failed-over increments in one container | One gauge reports `100000` with constant meter cardinality (no per-range telemetry objects). |
| Partial recovery, last-region recovery via request success, and background failback with no new requests | The first range counts until its **last** exclusion clears. Background failback brings the gauge to `0` without a new customer request. |
| Two clients sharing a registry with distinct effective IDs (default and custom); two handles for one container | Each gauge uses the exact `ClientCorrelationId` and `Container` values on that client's existing metrics. Counts remain independent; handles do not duplicate meters. Closing one client leaves the other's gauge intact. |
| Two clients sharing a registry override their correlation IDs to the same value and access the same container | Breaker state and gauges remain independent: the first live client keeps the exact `ClientCorrelationId` and the second receives a suffixed `ClientCorrelationId` (`<id>_2`, ...). Closing either client removes only its own gauge; a subsequent client can reclaim a released ID cleanly without colliding with remaining live clients, and double-closing a client cannot release a reclaimed claim. |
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

## 6. Decisions for review

- **Confirmed:** Maintain a running per-container `AtomicLong` updated via a per-partition `AtomicBoolean countedAsFailedOver` on `PartitionLevelLocationUnavailabilityInfo` (`++` on `0 -> >=1` unavailable region, `--` when all regions recover or the entry is removed). No extra `for`-loop scan and zero changes to `updateStaleLocationInfo()`'s Reactor pipeline. Slight transient out-of-sync counts are acceptable.
- **Confirmed lifecycle:** Enable automatically when PPCB and client metrics (`OperationSummary`) are enabled. Register on first observed failover, not on first container access. After recovery keep reporting zero for the previously affected container until client close; no expiry timer.
- **Confirmed tags:** Reuse existing `ClientCorrelationId` and `Container` (`account/database/container`) tags via zero-I/O local cache lookup; do not modify existing `TagName` or `ClientTelemetryMetrics` behavior.
- **Duplicate `ClientCorrelationId` isolation:** Unlike counters (which sum observations across clients), gauges with identical tags on the same `MeterRegistry` collide and allow one client's teardown to remove another live client's gauge. `PerPartitionCircuitBreakerMetrics` preserves the exact `ClientCorrelationId` when unique on the registry, and appends an internal numeric suffix (`<id>_2`, `<id>_3`, ...) only on active duplicate-ID collision within the same `MeterRegistry` (scoped to PPCB only, leaving `CosmosAsyncClient.clientCorrelationTag` unchanged for other SDK meters) so each live client keeps an independent gauge and isolated lifecycle.
- **Alternatives rejected:** Periodic full-map sweep / Reactor pipeline hooks added unnecessary complexity and an extra scan loop; scanning on every scrape couples SDK cost to exporter polling frequency.
