---
name: azure-storage-benchmark
license: MIT
metadata:
  version: "1.1.1"
description: 'Compare Azure Storage Java performance across revisions. Use for Storage JMH benchmarks, allocation profiling, Blob Arrow listings or saved Storage benchmark reports. Not for other services, ordinary unit tests or CI troubleshooting.'
---

# Benchmark Storage Java SDK changes

## Review the run before doing work

1. Identify the package under `sdk/storage` and the operation. For Blob Arrow read [the scenario](references/blob-arrow.md).
   Otherwise locate the package's existing JMH benchmarks or performance project and its documented invocation.
   If no compatible scenario exists, explain what's missing instead of substituting another package or timing unit tests.
2. For a PR, resolve its current head and merge base with its target branch. Use the actual head, not a synthetic
   merge, last release, or remembered SHA. Keep proposed changes as a separate candidate only if requested.
   For a branch default to its committed tip versus its merge base with upstream main. Disclose excluded local changes.
3. Present `metadata.version` from this file and a table **Input | Purpose | Default | Proposed**.
   Mark overrides, missing required inputs and unavailable tools. Show the exact revisions, cases, estimated duration,
   output directory, and any remote actions. Use the runner's preview if available, otherwise the defaults below.
4. Ask **Would you like to change anything before running?** Offer **Run as shown**, **Change settings**, **Cancel**.
   Wait for explicit confirmation. Validate edits, retain unchanged settings, and present the updated preview again.
   Cancellation or silence starts nothing. Preview-only requests stop here. Never silently switch JDK, scope or location.

## Defaults

| Input | Default |
| --- | --- |
| Package and scenario | Infer from request or PR; ask if ambiguous |
| Mode | Local comparison; smoke for a quick check; report only for saved results |
| Environment | Native JDK 25, Maven, Git, no containers, no live resources |
| Scope | One focused operation, one worker, one outstanding operation per worker |
| Offline Blob Arrow matrix | Decoder batches `5,5000`; client rows x pages `5x1,5x2,5000x1,5000x2`. Show exact layouts, totals and custom fixture prerequisites. |
| JMH comparison | 3 forks, 5 warmups and 10 measurements of 1 second each per case |
| Smoke | 1 fork, 1 warmup and 1 measurement of 1 second; not performance evidence |
| Profiling | Blob Arrow Compare: unprofiled timing, then separate GC pass unless `-TimingOnly`. Smoke: timing only. JFR on request only. |
| Output | New session directory outside the repository; JSON, Markdown and agent-generated Excel |

Estimate timed seconds as revisions x parameter combinations x methods x forks x seconds per fork,
including warmups, multiplied by repetitions and passes. Show the cost of each pass. List build, startup,
profiling overhead and queue time separately. Report mode requires saved
inputs, not a build or new run. For live mode show the pipeline settings instead of JMH settings.

## Execute only the approved comparison

- Use separate disposable checkouts at the pinned SHAs outside the user's checkout. Never switch, stash, reset or
  commit on their branches. Review relevant build and pipeline changes before executing PR code.
- Keep harness, fixtures, dependencies outside the change, JVM flags and hardware constant. Verify the loaded
  package comes from each build, not a stale installed artifact. Run sequentially, alternate revision order
  across repetitions and await all asynchronous work. Stop on wrong output or missing cases.
- Use [local JMH and reporting](references/measure.md) or the scenario's existing live pipeline.
  For Blob Arrow use the native runner described in the scenario. Start with untimed `Verify` after
  harness changes. For A/A pass the same SHA as both revisions. Measure A/A variation before treating
  a repeatable change above 5% as worth investigating; 5% alone does not establish significance.
  Never push, provision resources or queue a pipeline without explicit approval of those actions.
- Preserve results before removing disposable checkouts. Report failed cases and any cleanup still required.
  Record this skill's version in every report. When changing this workflow, bump `metadata.version` using
  semantic versioning; keep benchmark source hashes separate from the skill version.
