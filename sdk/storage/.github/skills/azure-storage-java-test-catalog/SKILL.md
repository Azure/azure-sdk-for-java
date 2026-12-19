---
name: azure-storage-java-test-catalog
metadata:
  version: "1.3.0"
description: 'Map .NET Storage tests to Java and implement missing coverage. Use when planning feature-parity coverage, preserving live-only cases, or porting API, unit, and production-wiring tests into the existing Java test layout.'
---

# Map and implement parity tests

Read the [execution boundaries](../README.md#execution-boundaries).

## Inputs and modes

Use the complete source test inventory and Java source/test convention survey.
In **plan mode**, produce the mapping before implementation without editing
tests. In **implement mode**, use that mapping to add coverage against the
finished production path. If implementation changes the plan, update it
explicitly rather than dropping a case.

## Plan mode

Cross-check each shared scenario against every sibling package and distinct
legacy path. Map both affected and unchanged cases to real caller assertions
or cite why not applicable. Shared helper tests alone cannot prove routing.

1. Inspect every changed .NET test method and its parameterized cases, including
   unit, mock/wiring, recorded, live-only, and failure-path tests. Carry forward
   the source's live-only reasons and relevant test setup.

2. Build a mapping in the session store. Link each case to its
   [behavior ID](../azure-storage-net-pr-analysis/references/compare-sdk-behavior.md).
   Include behavior without a .NET test: derive the assertion from cited
   production and contract evidence, and label it as additional Java coverage.
   For example, if omission sends no header but explicit `false` sends
   `false`, assert both outgoing requests, not just the options getter.

   | Behavior ID and source test/cases | Java class and method | Placement evidence | Mode | Production path and assertion | Status or exclusion reason |
   |---|---|---|---|---|---|
   | Actual source symbols | Existing or planned symbols | Existing owning tests inspected; justification if a new file is necessary | Unit / recorded / live-only | Concrete request, result, or failure | Existing / planned / excluded |

   One Java parameterized test may cover several .NET cases, but identify the
   actual cases. An exclusion needs evidence, not merely a missing fixture.

   Map each independent implementation, including applicable deprecated
   paths, to a public entry point and a specific assertion. For validation
   changes, pair rejection cases with valid controls and inputs ignored by
   the selected mode or version. Check that valid output stays unchanged.
   A passing test count cannot establish which paths ran.

3. Follow [test placement](references/test-placement.md). Name the existing destination files
   in the mapping before creating any test file.

4. Include separate sync and async paths when both changed, sibling modules
   sharing the implementation, new/old service versions, omitted values,
   error behavior, and relevant request/response mappings. Preserve a .NET
   `[LiveOnly]` case using the Java module's `@LiveOnly` convention and reason;
   do not quietly convert it into a playback-only test.

5. Produce explicit Maven selectors for the planned classes/methods, expected
   cases, and resource capabilities. Do not select an entire module by default.

### Plan-mode done signal

Every changed source case maps to existing coverage, planned coverage, or an
explained exclusion; Java placement, selectors, and recording/live requirements
are known. Every proposed new test file has an explicit, evidence-backed reason
that the existing test files are unsuitable.

## Implement mode

Implement executable counterparts for applicable service-backed .NET cases
even when live execution or recording is not authorized. Defer the run,
not the test. A mock or a list of planned scenarios is not a replacement.

For each affected format, decode representative populated and absent values
through the production path. Update the owning fixtures and document how to
reproduce them. For Blob listings, exercise XML and Arrow independently;
keep exact schema checks against `allcolumns.arrow.base64`. Never add missing
columns to the observed set in a test or substitute name checks for decoding.

1. Implement the mapped tests against production clients and shared helpers.
   A helper-only test is not a substitute for proving the actual client's
   routing, policy, caching, or response-construction behavior.

2. For request capture, check the existing test-shared `WireTapHttpClient` and
   fake HTTP response helpers before adding another capture abstraction.
   Prefer a narrow fake transport or collaborator over mocking an entire
   concrete client. Match the repository's JUnit and test-proxy conventions.

3. Assert the real behavior: headers and payloads, correct endpoint or selected
   response, failures, omitted/default values, and cross-call isolation where
   relevant. Keep test IDs, clocks, and resource names deterministic using
   established helpers so the same test can replay.

4. Compile production and test sources for the selected modules. During
   iteration do not run unrelated suites or record tests just to address a
   compilation failure. Update the catalog with actual Java method names and
   review every added test file against the placement decision before handing
   off to recording.

5. Hand the exact selectors, expected test counts, live-only cases, and account
   capabilities to
   [azure-storage-test-recording](../azure-storage-test-recording/SKILL.md).

### Implement-mode done signal

The catalog names actual, compiled Java tests for every non-excluded case.
Report remaining gaps explicitly. Tests are not yet considered verified until
the selected executions and applicable playback have succeeded.
