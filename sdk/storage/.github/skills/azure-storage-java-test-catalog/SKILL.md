---
name: azure-storage-java-test-catalog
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

1. Inspect every changed .NET test method and its parameterized cases, including
   unit, mock/wiring, recorded, live-only, and failure-path tests. Carry forward
   the source's live-only reasons and relevant test setup.

2. Build a mapping in the session store:

   | Source test/cases | Java class and method | Placement evidence | Mode | Production behavior asserted | Status or exclusion reason |
   |---|---|---|---|---|---|
   | Actual source symbols | Existing or planned symbols | Existing owning tests inspected; justification if a new file is necessary | Unit / recorded / live-only | Concrete request, result, or failure | Existing / planned / excluded |

   One Java parameterized test may cover several .NET cases, but identify the
   actual cases. An exclusion needs evidence, not merely a missing fixture.

3. Follow [test placement](#test-placement). Name the existing destination files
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

## Test placement

- **Existing files are the default.** Read the tests for the owning operation
  and client, including their sync/async counterparts and setup/cleanup.
  Service-backed tests normally belong in the established API test files:
  for example, Blob `BlobApiTests` / `BlobAsyncApiTests`, Data Lake
  `FileApiTest` / `FileAsyncApiTests`, or the existing service, container,
  file-system, directory, specialized-blob, and lease API test classes.
  Follow the actual names; not every file ends in `ApiTests`.
- **A cross-cutting option is not a reason for a new file.** Put related cases
  beside the existing operation/client coverage. A scenario that starts with
  service-client configuration and exercises derived clients can belong in
  the existing `ServiceApiTests` / `ServiceAsyncApiTests`. Do not copy a .NET
  feature-specific test-class layout into Java, or treat an older dedicated
  Java feature class as sufficient justification for another one.
- **New files are exceptions, commonly for isolated mocks.** First look for an
  existing builder, unit, or wiring test home. A separate class is appropriate
  when its fake transport or specialized fixture needs isolation and no
  existing file fits. Document which existing files were considered and the
  concrete incompatibility; convenience or feature naming is not enough.
  Mocking alone is not sufficient: use an existing builder/unit test class
  when it can own the fake transport and propagation assertions. Keep
  service-backed cases out of a mock-only class.
- **Reuse helpers, not new scaffolding.** Keep shared assertions and argument
  sources in the existing test base or established test utility when needed
  by several classes. Do not retain an otherwise empty feature test class
  just to host helpers or preserve a recording name.
- **Account for recordings before moving tests.** Class/method names,
  parameterized case order, and setup calls can determine fixture paths and
  recorded resource-variable consumption. Record the old-to-new mapping and
  follow the [recording workflow](../azure-storage-test-recording/SKILL.md).
  Preserve every case and assertion; do not re-record unchanged interactions
  merely to accommodate a move.

## Implement mode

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
