---
name: azure-storage-test-recording
metadata:
  version: "1.1.0"
description: 'Run selected Java Storage tests, record new feature interactions, verify playback, and prepare recording assets. Use when validating Storage parity with test-proxy recordings; not for rerunning entire suites or masking a CI failure by recording again.'
---

# Verify selected tests and recordings

Read the [execution boundaries](../README.md#execution-boundaries) and the
repository's [test-proxy guide](../../../../../docs/test-proxy-migration.md).

## Inputs

Exact module and test selectors, expected cases, existing recording layout,
required account capabilities, and permission for live requests and any asset
publication. Never print account credentials or require a private credential
profile tool.

## Steps

1. Compile the selected tests first. Separate ordinary unit tests, recordable
   service tests, and `@LiveOnly` cases. Run unit tests without live credentials.
   Confirm the requested methods actually executed; zero tests or skipped
   cases do not count as passing behavior.

2. Use existing fixtures where the interaction did not change. A missing new
   fixture is different from a code regression. Never recommend re-recording
   as a fix for a failing test or CI check; diagnose the production/test failure.
   Record only newly added or intentionally changed service interactions.

   When consolidating or renaming tests, map old recording names to the new
   class/method/case names. Migrate the existing sanitized fixtures in their
   assets checkout rather than recording unchanged interactions again.
   Inspect the destination's setup for additional resource-namer calls;
   preserve the variable sequence and explain any setup-only metadata change.
   Verify that recorded requests/responses are unchanged and that every moved
   case replays under its new selector. Do not add a recording-name override,
   keep a redundant test class, weaken matchers, or rewrite service responses
   to hide a placement or setup mismatch. Asset publication still requires
   authorization as described below.

3. Before recording, verify appropriate test-resource capabilities and supported
   endpoints using the module's current configuration. Do not infer cloud
   endpoints from account names or change shared test endpoint code as a hidden
   local dependency. If the necessary configuration or account is unavailable,
   report the exact requirement as blocked.

4. Set required environment variables privately in the same process that runs
   Maven. Separate shell calls may not share environment changes. Record only
   the explicit selectors, from the repository root:

   ```powershell
   $env:AZURE_TEST_MODE = 'RECORD'
   mvn -f sdk\storage\pom.xml -pl "com.azure:<module>" -am test `
     "-Dtest=<Class>#<method>+<method>,<AsyncClass>#<method>" `
     "-Dsurefire.failIfNoSpecifiedTests=false" "-Dspotless.skip=true"
   ```

   The Surefire flag lets prerequisite modules have no matching selected
   tests; it does not justify zero executions in the target module. Inspect
   its Surefire reports, failures, skips, and expected case count.

5. Inspect the new recording files at the module's configured location.
   For an `assets.json` module, locate the local assets checkout:

   ```powershell
   test-proxy config locate -a sdk\storage\<module>\assets.json
   ```

   Review only the intended changes and verify sanitization. Do not copy raw
   recording output, credentials, or account-specific configuration into SDK
   source or task notes.
   Sanitization may replace the entire hostname. Do not infer the original
   endpoint from a redacted placeholder or remove sanitization to inspect it.
   Use production endpoint bindings or pre-redaction request capture for routing
   evidence, and assert only the wire details the sanitized fixture preserves.

6. Run the **same recordable selectors** with `AZURE_TEST_MODE=PLAYBACK` and
   without requiring live account credentials. Reuse the Maven command above,
   changing only the mode. Verify the expected cases actually replayed.
   Run authorized live-only cases separately in LIVE mode and report their
   results separately; they cannot supply playback evidence.

7. If asset publication is authorized, follow the test-proxy asset workflow:
   inspect and stage only the intended recording changes in its local assets
   checkout, then let `test-proxy push` perform its asset commit/tag operation.
   Do not manually commit the assets first or rewrite asset history.

   ```powershell
   test-proxy push -a sdk\storage\<module>\assets.json
   ```

   This is a real remote write and commit, including when the SDK branch
   itself is not pushed. A "do not push" or "do not commit" request forbids it.
   Without permission, retain local recordings and report publication pending.

8. After publication, confirm `assets.json` has the new tag. Restore and replay
   that exact tag in an isolated checkout without the edited local fixtures,
   proving it is retrievable rather than merely cached:

   ```powershell
   test-proxy restore -a sdk\storage\<module>\assets.json
   ```

   Do not delete the working assets cache to force this check. Include the
   reviewed `assets.json` change in a later authorized SDK commit.
   Legacy in-repository recordings instead follow that module's existing
   layout; do not migrate recording infrastructure as part of feature parity.

## Done signal

For every service-backed case report implementation, compilation, execution
by mode, recording and playback separately. Cite the test method and evidence
for each completed stage. Distinguish missing tests from blocked execution.
An offline run cannot establish live acceptance; do not run against a live
account or create recordings without authorization.

Return selectors, executed/passed/failed/skipped counts by mode, fixture paths,
and whether assets are local or published with a remotely verified tag.
Missing resources, authorization, playback, or retrievability remain explicit
pending items. Restore only environment changes made by this run; preserve
the user's pre-existing configuration and unrelated files.
