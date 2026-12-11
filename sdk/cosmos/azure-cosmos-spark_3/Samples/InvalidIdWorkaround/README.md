# Repair invalid item IDs before deleting with Spark

This synthetic-data notebook demonstrates the [documented invalid-ID workaround][invalid-id]:
query an item, Base64-encode its ID, replace the **existing item by RID**, then delete
the encoded ID normally using the Cosmos DB Spark connector. It is not a connector
fix, a production migration, or a create-copy/delete workaround.

Live execution is **disabled by default** and the source notebook has no saved
outputs. See [validation](#observed-live-validation-2026-12-08) for observed results
and untested environments.

## Requirements

- Spark **4.0.x**, Scala **2.13**, JDK **17** (for example, [Databricks Runtime 17.3 LTS][runtime]).
- Install this pinned Maven library on the cluster:
  `com.azure.cosmos.spark:azure-cosmos-spark_4-0_2-13:4.47.0`.
  Do not add a separate Cosmos SDK dependency or override the bundled shaded SDK.
- An approved network path to a **provisioned-throughput Azure Cosmos DB for NoSQL**
  account. The sample requests a manual **400 RU/s** container with partition key
  `/pk`; no serverless or autoscale fallback.
- Key-based authentication already enabled, with permission to create/delete a
  disposable database, and an existing Databricks secret containing that key.
  The notebook does not fetch Azure management keys or change account settings,
  network access, roles, or TLS verification.

## Import and run

1. Import [CosmosInvalidIdWorkaround.scala][notebook] as a
   **Scala source notebook** in Azure Databricks. Attach the compatible cluster
   with the pinned connector installed; restart after library/configuration changes.
2. In the configuration cell near the top, set `cosmosEndpoint`,
   `cosmosSecretScope`, and `cosmosSecretKeyName`. These are the endpoint and
   **names** of an existing Databricks secret scope and account-key secret, not
   credentials. Leave `RUN_LIVE_DEMO = false`. Never paste the account key into
   cells, widgets, source, command-line arguments, output, or Spark defaults files.
3. Configure cluster `spark.redaction.regex` to include
   `(?i)secret|password|token|key`. Disable verbose HTTP wire logging; do not display
   Spark options or configuration.
4. **Run all from the top** with the switch left `false`: no secret retrieval or
   account access occurs. After reviewing cost and cleanup below, opt in with
   `true` and Run all again. The final cell validates configuration, calls
   `dbutils.secrets.get(scope = cosmosSecretScope, key = cosmosSecretKeyName)`,
   and passes the secret directly to the runner without displaying it. See the
   [Databricks secrets utility reference][secrets] for scope/key access.
5. Review the `CASE` and `RESULT MATRIX` output. Share only redacted outputs, not
   platform logs or configuration. Keep the committed notebook output-free.

## What the live cell does

Separate annotated cells define the executable stages:
`setup`, `seedAndQuery`, `originalDelete`, `repairByRid`, `repairedDelete`, and
`cleanup`. The small `runDemo` runner owns all live resources under one
`try/finally`; defining a stage does not execute it. A typed `Fixture` and explicit
RID carry identity between stages; result JSON is output only.
Do not invoke stages manually or retain a `Demo` across cells. Restart and Run all
after edits to avoid stale definitions. Re-running starts a new disposable run,
not a resume; inspect the previously printed database name after interruption.

Setup sends a signed **read-only** probe, then creates a UUID-named database
(`invalid-id-demo-<uuid>`) and container. No existing data is selected for mutation.
Four synthetic fixtures use separate partitions: `uri-reference` (valid control),
`/uri-reference`, `uri/reference`, and `uri-reference/`.

Each fixture uses SDK `createItem`, bulk Spark `ItemDelete`, then an exact query.
Slash IDs can be stored yet survive a completed delete or cause HTTP 400/0.

If an invalid-ID fixture survives, the sample:

1. Discovers it with the guide's slash/hash/question-mark/backslash predicate,
   retaining body, partition key, RID, and ETag in driver memory.
2. Computes `Base64.getUrlEncoder.encodeToString(id.getBytes(UTF_8))` and rejects
   collisions in the same partition or encoded IDs over a conservative 255 UTF-8
   bytes. This uses the URL-safe alphabet (`-` and `_` instead of `+` and `/`),
   retains padding, and round-trips with `Base64.getUrlDecoder`.
3. Constructs `client.getDatabase(databaseRid).getContainer(containerRid)` and calls
   `replaceItem` with the queried document RID, `If-Match` ETag, and unchanged
   partition key. It checks the item's `_self` against those resource IDs before
   replacement. The SDK handles addressing, authentication, and HTTP transport.
4. Requires fresh queries to confirm the same RID, unchanged user payload except
   `id`, and absence of the old literal ID.
5. Uses ordinary Spark `ItemDelete` on the encoded ID, then fresh queries to
   confirm deletion rather than treating Spark completion as proof.

Only invalid-ID Spark failures with HTTP **400/0 or 404/0** may proceed.
`expectedDeleteRejection` also recognizes the pinned connector's serialized bulk
`DELETE` description when Spark drops its cause, failing closed on unknown or
inconsistent formats. This is **reproduction-only handling**, not a parser
applications need for RID repair. All other failures, including 409/412 and
timeouts, abort; there is no upsert fallback or application-level write retry.
SDK/connector internal retries still apply. SDK waits are bounded to 45 seconds
and Spark writes to 180 seconds; cancellation does not guarantee server work stopped.

SDK queries use session tokens and at most 50 pages. Spark's delete session token
is not exposed, so bounded polling is not a cross-client consistency guarantee.
A surviving control or unconfirmed repaired delete fails. Seeding HTTP 400 is
reported as setup rejection, never as a deletion reproduction.

`CosmosAsyncClientCache.getCosmosClientFromCache` exposes the connector's shaded
client as `Object`; the notebook checks its type and uses bundled SDK/Jackson APIs.
It closes the **cache handle**, never the shared client. This is pinned to 4.47.0,
not a source-compatibility promise for other versions.

## Destructive operations, cost, and cleanup

**The live cell creates billable resources and deletes its synthetic data.** You pay
for the Spark cluster, provisioned container throughput (400 RU/s), storage, and
other applicable account charges while resources exist. Use an account approved for
disposable demonstrations, and do not write into the generated container from elsewhere.

Cleanup deletes **only the newly created database** after rechecking its RID,
including on failed stages. Reporting, database cleanup, and cache release are
attempted explicitly and independently. Notebook-authored safety explanations
remain actionable; external nonfatal failures expose only stage/type and available
HTTP status/activity ID, never raw request diagnostics. Secondary nonfatal errors
are suppressed on the primary; cleanup-only failure throws. Fatal/control errors
and interruption propagate unchanged, taking precedence over ordinary failures;
an already-observed interrupt is cleared during bounded cleanup/cache release and
restored before returning to the caller.

A lost create response, kernel termination, or failed cleanup can leave billable
resources. Retain the printed database name; after interruption, verify ownership
through authorized tooling and delete that exact database. Never perform account-
or prefix-wide cleanup.

## Limits before adapting to real data

This notebook does not scan or migrate existing data. Back up data, stop competing
writers, define collision handling, and update application references to renamed IDs.
Encoding changes the public ID; it is not transparent URL escaping. An ETag protects
the source snapshot, but destination uniqueness still arbitrates concurrent creates.
The preflight collision check is not a transaction.

Replacement resets `_ts` and can extend relative TTL. Review change-feed consumers,
trigger behavior, indexing, and downstream references separately. The sample removes
only the known system fields `_rid`, `_self`, `_etag`, `_ts`, and `_attachments`;
special server-managed user schemas need separate review. It supports string IDs
and string `/pk` fixtures only, does not truncate/hash IDs, and does not change the
partition key. The detection query is limited to the public guide's four invalid
characters, not all possible malformed identifiers.

## Observed live validation (2026-12-08)

The simplified staged workflow ran against a live provisioned-throughput account:
Spark **4.0.0** `local[1]`, Scala **2.13.16**, JDK **17.0.20.1**, unchanged connector
**4.47.0**, Gateway mode. After the read-only probe it used only a new UUID database
and 400 RU/s `/pk` container. The harness called `runDemo` with driver-injected
credentials, not the Databricks secret API.

| Synthetic ID | Original Spark delete | Fresh query afterward | RID repair | Encoded-ID Spark delete and fresh query |
|---|---|---|---|---|
| `uri-reference` | Completed | Absent | Not needed | Not needed |
| `/uri-reference` | Completed | Same RID survived | HTTP 200; same RID and payload | Completed; absent |
| `uri/reference` | Failed with HTTP 400/substatus 0 | Same RID survived | HTTP 200; same RID and payload | Completed; absent |
| `uri-reference/` | Completed | Same RID survived | HTTP 200; same RID and payload | Completed; absent |

All seeds returned 201; each repair retained RID/payload/partition, removed the old
ID, and the final delete left zero matches. Completed Spark writes are **not**
reported as observed HTTP 404 responses.

Cleanup returned 204 and an independent signed read of that database returned 404.
No existing data or settings changed. Credentials, account identifiers, raw logs,
and executed output are not included here.

Offline validation compiled and executed the cells in order with a throwing
secret-API stub, checking no offline access and configuration rejection before
lookup. Session-only regression tests cover failure classification, typed identity,
and primary/cleanup/reporting/release failure combinations, including constructor
lease-release failure, excluded-error propagation through executor and Reactor
wrappers, and asynchronous cleanup after interruption. The current notebook also
completed the above live workflow; injected failure branches were tested offline.
**Databricks UI, real
secret access, other runtimes/connectors, concurrent writers, and kernel-interruption
recovery were not tested.** This is not production migration validation.

## Offline validation

The `.scala` source notebook is the single maintained artifact; there is no
generator or Jupyter copy. Run all with `RUN_LIVE_DEMO = false` to execute its
brief encoding, payload, and size-guard checks without account access. For a
standalone Scala compile, copy only the import/object definition cell to a scratch
file and call `CosmosInvalidIdWorkaround.selfTest()` with the pinned Spark/connector
classpath; this does not validate the stage cells or Databricks APIs.
Clear cell results before exporting, and do not commit compiled artifacts,
executed outputs, or account diagnostics.

## References

- [Troubleshoot not found: invalid character in an item ID][invalid-id]
- [Connector client-cache API][client-cache]
- [Databricks secrets utility][secrets]
- [Replace a document and optimistic concurrency][replace]

[notebook]: https://github.com/Azure/azure-sdk-for-java/blob/main/sdk/cosmos/azure-cosmos-spark_3/Samples/InvalidIdWorkaround/CosmosInvalidIdWorkaround.scala
[runtime]: https://learn.microsoft.com/azure/databricks/release-notes/runtime/17.3lts
[invalid-id]: https://learn.microsoft.com/azure/cosmos-db/troubleshoot-not-found#invalid-character-in-an-item-id
[client-cache]: https://github.com/Azure/azure-sdk-for-java/blob/main/sdk/cosmos/azure-cosmos-spark_3/src/main/scala/com/azure/cosmos/spark/udf/CosmosAsyncClientCache.scala
[secrets]: https://learn.microsoft.com/azure/databricks/dev-tools/databricks-utils#secrets-utility-dbutilssecrets
[replace]: https://learn.microsoft.com/rest/api/cosmos-db/replace-a-document
