# Evidence contract

Keep inputs and results outside both repositories. The orchestrator must
protect its verifier, plan and reviewer output from maker writes. The CLI
checks content, not identity; a shared writable directory is not enforcement.

## Plan

Freeze the [plan](../schemas/plan.json) before accepting implementation
results. Use full Git commit IDs from the verified PRs, not branch names.
Include each approved unit/playback method and its expected number of
Surefire cases. Use the actual qualified class and Java method names.
Require changelogs for affected GA follow-ups; use `[]` for a deferred STG
rollup and record the rationale in the review.

`Parity` is the default. It requires both .NET pins and `-SourceRoot`.
For `JavaOnly`, replace `sourceBase` and `sourceHead` in the example with
`"mode": "JavaOnly"` and `"javaHead": "<Java candidate SHA>"`. Keep `javaBase`,
`tests` and `changelogs`. Omit `-SourceRoot`. A mismatched Java HEAD is stale;
`Source: NotApplicable` means no .NET comparison was made.

```json
{
  "sourceBase": "<.NET base SHA>",
  "sourceHead": "<.NET head SHA>",
  "javaBase": "<Java target SHA>",
  "tests": [
    {"module":"azure-storage-common","class":"com.azure.storage.common.implementation.SasImplUtilsTests","method":"formatRequestHeadersNullReturnsNull","cases":1}
  ],
  "changelogs": ["azure-storage-common"]
}
```

Only standard Surefire method names and method-prefixed parameterized names
are matched. Custom display names require separate evidence, not a lower
case count. Git inventory excludes ignored build outputs. The fingerprint
includes Java HEAD, merge base, changed and untracked file contents, the
plan (including source pins) and service skill files.

## Review

For `JavaOnly`, review the complete Java diff against the stated change and
the baseline's observable behavior. For `Parity`, also compare against the
actual .NET diff. In both modes check all affected Java paths, including
deprecated methods, and verify assertions,
guideline citations and release notes. Where applicable, require evidence
that the regression test fails for the expected reason on the baseline and
passes on the candidate. Compilation or fixture errors do not count as red.
The engine does not infer semantic coverage or run the baseline automatically.

Return [review JSON](../schemas/review.json) with `candidate` copied from
the report, `reviewer` identifying the independent session, `evidence`
referencing the review findings, and `verdict` equal to `Verified`, `Gaps`
or `Incomplete`. Only `Verified` can pass. Changing the plan or candidate
invalidates the review. Never place credentials or raw logs in this JSON.
