# Blob Arrow listing

## Native, offline comparison

Package: `sdk/storage/azure-storage-blob`. The [runner](../assets/Invoke-BlobListingBenchmark.ps1) uses
PowerShell 7, Git, `tar`, Maven and an explicit JDK. No Docker, test proxy or Azure credentials are needed.
The default matrix needs no Python. For custom fixtures check `python -c "import pyarrow; print(pyarrow.__version__)"`
before approval (tested with PyArrow 26.0.1).
It builds each SHA in a disposable source snapshot, checks where the SDK classes loaded from, and rejects differences
in runtime dependency hashes or order. Use only reviewed revisions. Use a short external output path on Windows.

| Benchmark | Workload | Unit |
| --- | --- | --- |
| `ArrowDecode.decode` | One flat page with 5 or 5,000 rows via the common `InputStream` API | us/page |
| `ArrowClientListing.listSync` | One or two flat pages of 5 or 5,000 rows, SDK sync client | us/complete listing |
| `ArrowClientListing.listAsync` | Same pages, SDK async client awaited to completion | us/complete listing |

The client cases use fresh in-memory HTTP responses with `Content-Length`; they include the SDK pipeline,
mapping and pagination, but not HTTP transport or service latency. They require an Arrow `Accept` header and verify
response content type, markers, item names and metadata in an untimed run. Each JMH worker has its own clients and
awaits one listing at a time. The decoder case has no length hint; direct sized-stream and owned-byte timings are
not included in this shared comparison because the baseline does not expose those entry points.
See [SDK pagination](https://learn.microsoft.com/azure/developer/java/sdk/pagination#iterate-over-pages)
and [HTTP clients](https://learn.microsoft.com/azure/developer/java/sdk/http-client-pipeline#http-clients).

Pass full local commit SHAs. Preview first; after approval remove `-Preview` without changing inputs.

```powershell
$runner = 'sdk\storage\.github\skills\azure-storage-benchmark\assets\Invoke-BlobListingBenchmark.ps1'
& $runner -Mode Compare -Baseline $baseSha -Candidate $headSha -JdkHome $jdk25 `
    -OutputDirectory $externalPath -Preview
```

### Choose the matrix

Use quoted, comma-separated lists without spaces. Each argument replaces its own defaults.
An empty string disables that group; at least one case is required.

| Option | Default | Examples |
| --- | --- | --- |
| `-DecoderLayouts` | `'5,5000'` | `'0,11,2500x2,0+5000'`: one page per case. `x` repeats a batch; `+` appends another batch. |
| `-ClientListings` | `'5x1,5x2,5000x1,5000x2'` | `'0x1,5000x10,5000x20'`: rows per page x pages, each tested sync and async. |

Decoder layouts allow up to 5,000 total rows and 180 characters. Listings use equal-size pages with
one batch per page, at most 5,000 rows per page and at most 2,147,483,647 total rows. Empty listings
must use `0x1`. Preview the case count and totals before increasing sizes: all response bodies for a
listing are held in memory per worker. Custom cases are generated once from the baseline golden fixture
in the output directory, shared across revisions, hashed and verified before timing. Keep layout labels
in reports: `2500x2` is one 5,000-row decoder page but two 2,500-row client pages.

```powershell
& $runner -Mode Compare -Baseline $baseSha -Candidate $headSha -JdkHome $jdk25 `
    -DecoderLayouts '0,5,5000,100x50,0+5000' -ClientListings '5x1,5000x10,5000x20' `
    -OutputDirectory $externalPath -Preview
```

`Compare` runs unprofiled timing and then a separate `-prof gc` pass against the same builds. Use `-TimingOnly`
to opt out. For a small demo add `-SmallDecoder`: only `ArrowDecode.decode` with five rows is timed
(90 seconds per pass for two revisions). Untimed correctness checks still cover both sizes and both clients.
`manifest.json` lists the passes (`off` means unprofiled) and each run's JSON path.

`Verify` compiles and validates without measuring. `Smoke` times one fork briefly for a wiring check, not performance
evidence. Run A/A with `Compare`, the same SHA in both slots, and several repetitions; even repetitions reverse
the execution order. Then run A/B in a new directory. Verify meaningful changes on JDK 8, 17 and 21 if the selected
revisions build on them (`-JdkVersion` and `-JdkHome`). `Profile` uses `-Profiler gc` or `jfr` in a separate run.
`Report` reads an existing run directory without building or timing. JSON retains raw iterations and profiler
metrics; use [reporting guidance](measure.md) for an external Excel dashboard.

The bundled fixtures are gzip archives of synthetic Arrow IPC generated from the first blob row of
`sdk\storage\azure-storage-blob\src\test\resources\arrow\representative.arrow.base64`. They are unpacked outside
timing. Regenerate only when changing the scenarios, with [generate-fixtures.py](../assets/generate-fixtures.py),
PyArrow 26.0.1, the golden file as the first argument and `assets\fixtures` as the second. The runner snapshots and
hashes all benchmark inputs; no vendored SDK code needs refreshing for these cases.

## Live comparison

Use the existing Blob performance pipeline, not a new pipeline. Verify the definition points to
`sdk/storage/azure-storage-blob/perf.yml`. Inspect `perf-tests.yml` for actual argument sets and
`sdk/storage/azure-storage-perf` for registration and Java implementation. Use these preview defaults:

| Parameter | Proposed default |
| --- | --- |
| LanguageVersion / Iterations / Profile | 25 / 5 / false |
| PackageVersions | `^source$` |
| Tests | `^list-blobs-arrow$` |
| Arguments | `count (5\|5000) --parallel` |
| Clients | Both sync and async; inherit parallelism, warmup and duration from the selected rows |

Pass the regex `count (5|5000) --parallel` as one argument. Preview the actual matched rows.
For all configured sizes use `count`. Count means blobs per listing, not bytes.
The default `list-blobs` scenario doesn't check response format. Require `ListBlobsArrowTest` to check
`application/vnd.apache.arrow.stream` on every page. XML fallback invalidates the run.

1. If the scenario isn't present on both revisions, apply only the same reviewed harness changes
   (`perf-tests.yml`, `App.java`, `ListBlobsArrowTest.java`) in isolated checkouts. Verify the effective
   workload is identical. Stop on conflicts or if a client does not default to Arrow. Don't patch production code.
2. Show the upstream repository, unique temporary branch names, build count, resource use and cleanup plan
   for approval. Never run untrusted pipeline changes with live resources. Never open test PRs.
3. Record each new ref and exact commit as it is created; never overwrite an existing ref. Queue the existing
   pipeline by branch **and** commit. Immediately share each build link and verify the actual source SHA.
4. Collect `Print results.txt` mean throughput (complete listings/sec), iteration data if available, and failure
   details. Require both clients at every size. Compare source to source across runs, not the release delta column.
5. On success, error or cancellation, wait for queued builds to finish or be cancelled. Capture diagnostics.
   Remove only this run's local and remote branches, conditional on their recorded SHAs. Verify removal.
   If a ref moved or cleanup failed, leave it intact and report its name. Preserve the run manifest for recovery.
