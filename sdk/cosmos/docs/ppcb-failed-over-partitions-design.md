# PPCB failed-over physical partition count

- **Status:** Implemented and live-validated (Direct, Compute Gateway, Thin-Client)
- **Date:** 2026-12-03
- **Author:** Not specified

[Metric contract](#1-metric-contract) | [Source of truth](#2-source-of-truth) | [Collection](#3-collection-and-publication) | [Lifecycle and cost](#4-lifecycle-and-cost) | [Validation](#5-acceptance-tests) | [Decisions](#6-decisions-for-review)

## 1. Metric contract

An operator needs to know how many distinct physical partitions **this Cosmos client** considers failed over for **this container**. Request counters answer a different question: a busy failed-over range can generate thousands of attempts, and an idle range can remain failed over without generating any. Summing this gauge across clients would count *client observations*, not unique partitions in the account.

**Agreed definition:** Count PPCB's own tracked range entries. An entry contributes **one** to its container if the recovery sweep observes at least one of its regions as `Unavailable`, regardless of how many regions are unavailable. An entry with no exclusions, or one no longer tracked, contributes nothing. This measures the client's breaker state, not the service's partition inventory or whether a retry succeeded elsewhere.

| Proposed external contract | Value |
| --- | --- |
| Instrument | Micrometer gauge `cosmos.client.ppcb.failed_over_partitions`; base unit: `count`. Its value is the number of failed-over range entries observed in the last completed PPCB sweep, not a cumulative count of failover events. |
| Identity | Reuse the existing `ClientCorrelationId` tag, with exactly the value emitted by the client's other SDK meters. Pair it with the existing `Container` tag (`account/database/container`); do not export a new client-instance tag or the container RID. Multiple handles to the same container on one client share one series. |
| Excluded dimensions | No range ID, logical partition key, region, endpoint, operation, status, or read/write label, even if enabled on other meters. |
| Scope and gate | Client-side only. When PPCB and client Micrometer metrics are enabled, this gauge is enabled automatically. No additional customer setting is required. Existing per-meter options can still disable it. Configuring metrics must **never** enable PPCB. Request diagnostic thresholds do not apply. |
| Non-goals | No service-side partition inventory, PPAF failover, account failover, request counting, new public client/container getter, or change to routing, retries, probes, or failback. |

Example: for one client and container, range `0` is unavailable in two regions and range `3` in one. The gauge is **2**, not 3. Recovering just one of range `0`'s two regions leaves the gauge at **2**. A second client may legitimately report a different value for the same container.

## 2. Source of truth

- Each [document client](../azure-cosmos/src/main/java/com/azure/cosmos/implementation/RxDocumentClientImpl.java) creates its PPCB manager. The [manager](../azure-cosmos/src/main/java/com/azure/cosmos/implementation/perPartitionCircuitBreaker/GlobalPartitionEndpointManagerForPerPartitionCircuitBreaker.java) owns the range-to-regional-health map. `getUnavailableRegionsForPartitionKeyRange` excludes exactly `LocationHealthStatus.Unavailable`. `HealthyWithFailures` and `HealthyTentative` are **not** exclusions. The size of the whole map therefore does not give the failed-over count.
- The [range wrapper](../azure-cosmos/src/main/java/com/azure/cosmos/implementation/PartitionKeyRangeWrapper.java) already carries the collection RID and range. The manager's `updateStaleLocationInfo` periodically traverses this map for recovery; the [configured default interval](../azure-cosmos/src/main/java/com/azure/cosmos/implementation/Configs.java) is 60 seconds. If no alternate location is available the manager can drop a range entry; a configuration reset clears the map. Neither case warrants a synthetic failed-over count.
- [Range equality](../azure-cosmos/src/main/java/com/azure/cosmos/implementation/PartitionKeyRange.java) includes the range ID and its bounds. If PPCB tracks two entries with the same ID but different bounds, each is evaluated independently. The meter does not deduplicate IDs across topology changes or change the breaker's key.
- The **count belongs to the underlying client**, not to the correlation ID. Each [async client](../azure-cosmos/src/main/java/com/azure/cosmos/CosmosAsyncClient.java) creates its effective `ClientCorrelationId` tag and registers its configured registry with [client telemetry](../azure-cosmos/src/main/java/com/azure/cosmos/implementation/clienttelemetry/ClientTelemetryMetrics.java), which uses a shared composite registry. The [default ID](../azure-cosmos/src/main/java/com/azure/cosmos/implementation/RxDocumentClientImpl.java) distinguishes client instances in the process. If callers override it with the same value, the clients still have independent breaker states, but Micrometer cannot distinguish two gauges with the same name and tags in the same registry. Per-client dashboards require distinct effective correlation IDs. Process/host identity remains the exporter's responsibility.
- Use the container RID internally and the standard `Container` tag externally. Bind the RID to a fully qualified container name using only identity already available locally. Defer publication if the binding is unknown; do not make a metadata call or publish ambiguous `NONE` labels. When a same-name container is recreated, publish the replacement RID's count, never an old RID's count under the reused name.

## 3. Collection and publication

**Proposed flow:** existing PPCB recovery sweep -> one running count per affected container RID -> completed per-client count snapshot -> Micrometer gauge reads one cached value.

1. When enabled, start a fresh accumulator for each sweep. `updateStaleLocationInfo` already builds the list of unavailable regional contexts for each range entry. When that list is non-empty, increment the count for the entry's collection RID **once**, before the list is emitted as individual recovery tasks. Do not rescan regions, collect the recovery stream, or store range IDs for telemetry. Leave probe and routing behavior unchanged.
2. Publish only a **completed traversal**, without waiting for successful probes. The metric is a weakly consistent observation of a concurrent map, not a transaction. A transition during a sweep may appear in that snapshot or the next. Stable state must be reflected by the end of the next full traversal that starts after the transition. A state that opens and closes between observations may never appear.
3. Publish the completed snapshot synchronously at the end of the existing background sweep, swapping one volatile map per client so scrapes remain O(1) without walking the manager map or updating counters on the request path. Do not add a second background scheduler or queue.
4. A partial, failed, or cancelled traversal is **not** an empty snapshot. Keep the last complete observation rather than publishing a false zero. Catch and rate-limit-log any telemetry exception so it never terminates the recovery stream. Discard in-flight publications from before reset, disable, or close. No extra metadata requests, address lookups, connection probes, or independent full-map polling task.

## 4. Lifecycle and cost

The proposed **sparse** gauge avoids registering every container a long-lived client has ever opened:

| Condition | Observable behavior |
| --- | --- |
| Disabled, never observed failed over, or not yet sampled | No series. Absence is not a measured zero. |
| At least one range observed `Unavailable` | Register once for the pair; update its count on subsequent completed sweeps. Repeated errors/reads create no meters. |
| Previously positive pair now has no excluded ranges | Publish `0` on the first completed sweep that observes recovery. Keep the same gauge registered at zero until the client closes while telemetry remains enabled. If a range fails over again, update that gauge. There is no expiry timer. |
| Split, removal, or config reset | Follow the manager, not a second topology model. Once an old range is absent from the source it stops counting; children count only if independently excluded. An enabled reset invalidates older publications and reconciles prior counts against fresh state. Do not enumerate service partitions to correct stale manager entries. |
| PPCB/meter disabled, or client closed | Stop collecting, drop that client's snapshots, and retire meters it exclusively owns. Do not remove another client's meter from a shared registry. An in-flight sweep must not recreate a retired meter. |

With the meter off, allocate no accumulator, register no meters, and schedule no telemetry work. With it on, there is no additional request-path scan, lock, allocation, or counter update. For one client, the sweep holds one mutable numeric count per currently affected container, without allocating a counter object for each increment. For 100,000 unavailable entries in one container, the meter needs **one accumulator entry and one gauge**; PPCB's existing health map and recovery tasks are not meter storage. Each gauge read is O(1). The 60-second default is a **cadence**, not an end-to-end freshness guarantee: sweep duration, scheduling, and export intervals add delay.

Retained gauges and series scale with the number of distinct containers **ever observed failed over by each live client**, not the number of partitions, regions, or containers merely accessed. A long-lived client can therefore retain many zero-valued gauges if many different containers have failed over during its lifetime. Closing the client releases its meters; backend retention is separate.

## 5. Acceptance tests

Planned validation, not results. Use controlled health states, sweep boundaries, a fake clock, and a Micrometer registry for deterministic tests; avoid minute-long sleeps.

| Scenario | Expected observation |
| --- | --- |
| Below-threshold failures; one region then two excluded for one range; exclude a second range | No initial series, then `1 -> 1 -> 2`; arbitrary repeated requests and retries do not change it. |
| 100,000 unavailable entries in one container, some with multiple unavailable regions | After one complete sweep, one gauge reports `100000`. The accumulator has one container entry; allocation profiling against the same recovery sweep with the meter off should show no per-range telemetry objects. |
| Partial recovery, last-region recovery to `HealthyTentative`, and background failback with no new requests | The first range counts until its **last** exclusion clears. A previously affected container reaches `0` without a request to trigger metric emission. |
| Two clients sharing a registry with distinct effective IDs (default and custom); two handles for one container | Each gauge uses the exact `ClientCorrelationId` and `Container` values on that client's existing metrics. Counts remain independent; handles do not duplicate meters. Closing one client leaves the other's gauge intact. |
| Two clients sharing a registry override their correlation IDs to the same value and access the same container | Breaker state remains independent. The registry exposes at most one series for that meter name and tag set. Do not assert a combined value or generate an instance suffix. |
| Same container name in two databases; missing local RID/name binding; delete and recreate under the same name | Fully qualified names distinguish the databases. No unresolved-name series or metadata I/O. A late snapshot for the deleted RID cannot overwrite the replacement's value. |
| No-alternate-region removal, reset during collection, split/old range removal, close racing publication | Following a complete fresh sweep there is no ghost count, double-counted parent, or resurrected meter. A failed sweep never emits partial counts or a false zero. |
| Default enablement and disabled paths | With PPCB and client metrics enabled and no gauge-specific configuration, the first observed exclusion produces a gauge. With PPCB disabled, no registry, or the meter explicitly disabled, there is no collection or registration. |
| Recovery, idle sweeps, recurrence, and client close | A previously positive gauge stays registered at `0` through subsequent healthy sweeps, regardless of elapsed time. The next exclusion raises the same gauge; closing the client removes it. A never-affected container has no gauge throughout. |
| Cardinality and cost | With a fixed client/container population, increase ranges and regions by an order of magnitude: meter count and tag keys must remain unchanged. Compare meter off/on for request throughput, p99 latency, allocations, sweep duration, and recovery progress, including a slow registry. Instrumented checks must show no new request-path metric updates, network calls, or scrape-time scans. Verify the agreed regression budget before shipping. |
| PPAF without PPCB | A cross-region retry caused by PPAF alone must not produce a positive PPCB gauge. |

### Targeted live acceptance runs

After implementation, run a small selection from the [PPCB end-to-end tests](../azure-cosmos-tests/src/test/java/com/azure/cosmos/PerPartitionCircuitBreakerE2ETests.java). Require at least one passing, non-skipped gauge assertion in **each of three paths: Direct, Compute Gateway, and Thin-Client**. Compute Gateway and Thin-Client both use a Gateway-mode client; the mode or test group alone is not evidence of which path served the item request. Use the same gauge name and tags for all three; the path is test evidence, not a new metric dimension.

| Client path | Candidate | Acceptance signal |
| --- | --- | --- |
| Direct | `nonCanonicalPreferredRegions_ppcbShouldStillRouteCorrectly` | Keep its assertions on routing to the second region and regional request counters. With the single item range still excluded in the first region, observe a gauge value of `1` for the expected client/container. |
| Compute Gateway | `miscellaneousDocumentOperationHitsTerminalExceptionAcrossKRegionsGateway`, first-region `503` / `READ_ITEM` row of `miscellaneousOpTestConfigsGateway`, with Thin-Client disabled | Verify the successful item read used the Compute Gateway endpoint in request diagnostics. Preserve the regional routing assertions and observe `1` while the range is excluded, then `0` on the same gauge after a completed recovery sweep. |
| Thin-Client | Run the same `READ_ITEM` row separately on a Thin-Client-capable multi-write account with Thin-Client explicitly enabled and HTTP/2 enabled (`fi-thinclient-multi-master`) | Require the existing `assertThinClientEndpointUsed` diagnostic check on a successful item read as well as the same gauge and routing assertions. A fallback to Compute Gateway, a skipped invocation, or an unavailable account does not satisfy this row. |
| Additional write candidate | First-region `503` / `UPSERT_ITEM` row in the same data provider | Exercise a write on a multi-write account; verify the gauge becomes positive without a separate operation-tagged series. This does not replace any of the three required paths. |

Keep the exclusion active through a sweep; a short-lived trip between sweeps is not sufficient. Use bounded waits for observations, not fixed sleeps. Check fresh test reports for the actual mode, selected scenario, and pass/skip status. Leave scale, timing races, and exact lifecycle sequencing to deterministic tests.

## 6. Decisions for review

- **Confirmed:** Count each PPCB-tracked range entry with at least one exclusion once during the existing recovery sweep. Maintain counts per client/container, not a set of partition IDs, and reuse the existing `ClientCorrelationId` tag. Some staleness is acceptable; avoid partition-level series and request-path work.
- **Confirmed lifecycle:** Enable automatically when PPCB and client metrics are enabled. Register on first observed failover, not on first container access. After recovery keep reporting zero for the previously affected container until client close; no expiry timer.
- **Proposed label binding:** Reuse the customer-facing `Container` tag with a local RID/name binding.
- **Existing telemetry limitation:** The SDK's operation counter already records both clients' calls in one series when the meter name and all effective tags match. Unlike a counter, a gauge does not add observations from its sources. For separate PPCB readings, leave the generated correlation IDs in place or configure distinct values. The proposed gauge adds no collision-specific tag and promises no cross-client aggregate.
- **Open before shipping:** Agree on freshness under sustained load, whether a prolonged lack of completed snapshots should surface as unknown instead of last-known, and measured overhead limits. If recovery backpressure prevents timely observations, revisit the collection boundary rather than changing retry or recovery behavior for telemetry.
- **Alternatives not recommended for v1:** Counting cross-region requests conflates traffic with state. Incrementing/decrementing on every transition requires exact accounting across multi-region recovery, removal, and reset. Scanning on every scrape makes SDK cost depend on how often exporters poll. A snapshot of state already visited by PPCB avoids those dependencies.
