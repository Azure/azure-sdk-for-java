# Repair invalid item IDs before deleting with Spark

This synthetic-data notebook demonstrates the [documented invalid-ID workaround][invalid-id]:
query an item, Base64-encode its ID, replace the **existing item by RID**, then delete
the encoded ID normally using the Cosmos DB Spark connector. It is not a connector
fix, a production migration, or a create-copy/delete workaround.

**Live-validated on 2026-12-02 using disposable synthetic data.** See the
[observed results](#observed-live-validation-2026-12-02) for the tested runtime and
scope. Live execution remains disabled by default; the notebook contains no saved
outputs. Service rejection of a fixture is not a reproduction.

## Requirements

- Spark **3.5.x**, Scala **2.12**, JDK **11 or 17**. The JDK HTTP client requires
  Java 11 even though the connector also supports Java 8.
- Install this pinned Maven library on the cluster:
  `com.azure.cosmos.spark:azure-cosmos-spark_3-5_2-12:4.47.0`.
  Do not override the connector's shaded Cosmos SDK. This deliberately version-pinned
  demonstration does not claim the same behavior on newer connector releases.
- An approved network path to a **provisioned-throughput Azure Cosmos DB for NoSQL**
  account. The sample requests a manual **400 RU/s** container with partition key
  `/pk`. It does not fall back to serverless or autoscale.
- Key-based authentication already enabled, with permission to create/delete a
  disposable database. This sample uses signed REST requests to demonstrate explicit
  RID addressing, and the same injected key for Spark. It does not retrieve keys or
  change account settings, firewall rules, roles, or TLS verification.

## Import and run

1. Import [CosmosInvalidIdWorkaround.scala](CosmosInvalidIdWorkaround.scala) as a
   **Scala source notebook** in Azure Databricks, or import
   [CosmosInvalidIdWorkaround.ipynb](CosmosInvalidIdWorkaround.ipynb) into a notebook
   environment with a Spark-enabled Scala kernel. Attach the compatible cluster
   with the pinned connector installed; restart after library/configuration changes.
2. Before running, inject `COSMOS_ENDPOINT` and `COSMOS_KEY` into the **driver
   environment** through your platform's secret management. Never paste secrets into
   cells, widgets, source, command-line arguments, output, or Spark defaults files.
   For an interactive secret API, adapt the two `sys.env` reads in `run()` without
   returning credentials as a cell result.
3. Configure cluster `spark.redaction.regex` to include
   `(?i)secret|password|token|key`. Disable verbose HTTP wire logging; do not display
   Spark options or configuration.
4. Run the definition and offline-check cells. With `RUN_LIVE_DEMO = false`, **no
   account access occurs**. Review the cost and cleanup warnings below before
   explicitly changing that switch to `true` and running the live cell.
5. Review the `CASE` and `RESULT MATRIX` output. Share only redacted outputs, not
   platform logs or configuration. Keep the committed notebook output-free.

## What the live cell does

It first sends a signed **read-only** connectivity request, then creates a UUID-named
database (`invalid-id-demo-<uuid>`) and a new container. No existing database or
container is selected for mutation. The four fixtures are `uri-reference` (valid
control), `/uri-reference`, `uri/reference`, and `uri-reference/`. Each uses its own
partition key and synthetic payload.

For each fixture, it attempts ordinary REST creation, then a bulk Spark `ItemDelete`
and a fresh exact ID/partition query. Literal slash IDs can be stored by ordinary
REST creation. On affected paths a delete may ignore HTTP 404/substatus 0 while the
same RID survives, or an embedded slash may cause HTTP 400/substatus 0. These are
possible observations, not guaranteed results or inferred Spark item statuses.

If an invalid-ID fixture survives, the sample:

1. Discovers it using the guide's slash/hash/question-mark/backslash predicate.
2. Preserves its body, partition key, RID, and ETag in driver memory.
3. Computes `Base64(UTF8(id)).replace('/', '!')` and rejects collisions in the same
   partition or encoded IDs over a conservative 255 UTF-8 bytes.
4. Sends a RID-addressed `PUT` to the item's `_self` link with `If-Match` and the
   unchanged partition key. The RID-based HMAC resource is the lowercase document
   RID, not the name path or the entire self-link.
5. Requires fresh queries to confirm the same RID, unchanged user payload except
   `id`, and absence of the old literal ID.
6. Uses ordinary Spark `ItemDelete` on the encoded ID, then fresh queries to
   confirm deletion rather than treating Spark completion as proof.

Only Cosmos HTTP **400/0 or 404/0** exceptions from an invalid-ID Spark attempt may
proceed to discovery. Unexpected failures, REST 409/412, timeouts, or failed
invariants stop the workflow; there is no overwrite/upsert fallback or
application-level write retry. Spark and the connector can apply their own internal
retries. When Spark drops a non-serializable executor exception's cause, the sample
recognizes only connector 4.47.0's serialized bulk `DELETE` exception with matching
HTTP status and substatus 0. Unrecognized or inconsistent descriptions abort repair;
this is not a general-purpose exception parser. HTTP calls have a 45-second timeout; each Spark write has a 180-second
wait bound. A Spark timeout aborts repair because cancellation does not guarantee
that server work has stopped.

REST queries paginate with continuation/session tokens up to 50 pages. Spark's
delete session token is not exposed here, so bounded follow-up polling is not a
cross-client consistency guarantee. A surviving control or an unconfirmed repaired
delete fails rather than claiming success. Seeding HTTP 400 is reported as setup
rejection and skipped, not as evidence about delete behavior.

## Destructive operations, cost, and cleanup

**The live cell creates billable resources and deletes its synthetic data.** You pay
for the Spark cluster, provisioned container throughput (400 RU/s), storage, and
other applicable account charges while resources exist. Use an account approved for
disposable demonstrations, and do not write into the generated container from elsewhere.

The `finally` block attempts to delete **only the newly created database** after
checking its RID again. Failures are surfaced. A lost create response, process/kernel
termination, or a cleanup error can leave resources behind and continue billing.
The notebook prints the UUID database name before creation. Retain that name; after
an interruption, inspect the account through your normal authorized tooling, verify
that database belongs to this run, and delete that exact disposable database.
Never use an account-wide or prefix-wide cleanup command.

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

## Observed live validation (2026-12-02)

The Scala implementation was compiled and executed end-to-end against a live
provisioned-throughput account using Spark **3.5.3** in `local[1]` mode, Scala
**2.12.18**, JDK **17.0.20.1**, and the unchanged shaded connector **4.47.0** in
Gateway mode. After a successful signed read-only probe, the run used only a new
UUID-named database and a manual 400 RU/s `/pk` container.

| Synthetic ID | Original Spark delete | Fresh query afterward | RID repair | Encoded-ID Spark delete and fresh query |
|---|---|---|---|---|
| `uri-reference` | Completed | Absent | Not needed | Not needed |
| `/uri-reference` | Completed | Same RID survived | HTTP 200; same RID and payload | Completed; absent |
| `uri/reference` | Failed with HTTP 400/substatus 0 | Same RID survived | HTTP 200; same RID and payload | Completed; absent |
| `uri-reference/` | Completed | Same RID survived | HTTP 200; same RID and payload | Completed; absent |

All four fixtures were created with HTTP 201. For each repaired item, exact queries
confirmed that the old ID was absent, the new ID retained the original RID and user
payload with an unchanged partition key, and the final delete left zero matching
items. Completed original Spark writes are **not** reported as HTTP 404 responses:
the observed result is successful Spark completion with an item still present.

Cleanup returned HTTP 204 after the database RID check; an independent signed read
of that exact disposable database then returned HTTP 404. No pre-existing data or
account configuration was changed. Credentials, account identifiers, raw logs, and
executed notebook output are intentionally not included here.

This validates the sample's Scala implementation and the four fixtures in that
environment, not all account configurations or a production migration. Import and
execution in Databricks/Jupyter UI, other runtimes/connectors, and interruption or
concurrent-writer scenarios were not tested.

## Offline validation and regeneration

`CosmosInvalidIdWorkaround.scala` is the source of truth. Python **3.9+**, standard
library only, regenerates the Jupyter notebook:

```shell
python build_notebook.py
python build_notebook.py --check
```

For a standalone offline compile, run these commands from this sample directory.
Set `SPARK_HOME` to an existing Spark 3.5 / Scala 2.12 installation,
`COSMOS_CONNECTOR_JAR` to the pinned connector JAR, and `SAMPLE_CHECK_DIR` to an
empty scratch directory **outside the repository**. Use `;` instead of `:` as the
classpath separator on Windows.

```shell
python build_notebook.py --check --compile-dir "$SAMPLE_CHECK_DIR"
java -cp "$SPARK_HOME/jars/*" scala.tools.nsc.Main -usejavacp -classpath "$SPARK_HOME/jars/*:$COSMOS_CONNECTOR_JAR" -d "$SAMPLE_CHECK_DIR" "$SAMPLE_CHECK_DIR/NotebookCheck.scala"
java -cp "$SAMPLE_CHECK_DIR:$SPARK_HOME/jars/*:$COSMOS_CONNECTOR_JAR" CosmosInvalidIdWorkaround
```

The final command runs `selfTest()` only: HTTP-date formatting, encoding/round trips, payload preservation,
RID path rejection, size/type guards, and expected versus unsafe Spark failure
classification. It does not create a Spark session, read secrets, or send requests.
Do **not** pass `--live` for offline validation. Do not commit generated compile
targets, classes, executed notebook outputs, or account diagnostics.

## References

- [Troubleshoot not found: invalid character in an item ID][invalid-id]
- [REST authentication and signing][rest-auth]
- [Replace a document and optimistic concurrency][replace]

[invalid-id]: https://learn.microsoft.com/en-us/azure/cosmos-db/troubleshoot-not-found#invalid-character-in-an-item-id
[rest-auth]: https://learn.microsoft.com/en-us/rest/api/cosmos-db/access-control-on-cosmosdb-resources
[replace]: https://learn.microsoft.com/en-us/rest/api/cosmos-db/replace-a-document
