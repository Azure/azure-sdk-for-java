---
name: azure-storage-stg-beta-release
metadata:
  version: "1.0.1"
description: Prepare and complete an Azure SDK for Java Storage STG beta/public-preview release after every feature branch has been merged into feature/storage/stg<number>base. Use when the user asks to cut, publish, or run the beta release for an STG number; merge an STG base branch into main; prepare Storage beta package versions; run the Storage release pipeline; or finish post-release verification and dependency-update cleanup.
allowed-tools:
  - Bash(git *)
  - Bash(gh *)
  - Bash(mvn *)
  - Bash(pwsh *)
  - Bash(python *)
  - Bash(node *)
  - Bash(az *)
  - Bash(curl *)
  - Bash(jar *)
  - Grep
  - Glob
  - Read
  - Edit
  - Write
---

# Azure Storage STG Beta Release Skill

Read the [execution boundaries](../README.md#execution-boundaries). This skill
describes the full release, but runs only the phases the user authorized.
Feature and Swagger PRs are intentionally held open during development under
the [STG-wide merge hold](../README.md#coordinated-release-merge-hold). Enter the
merge phases only after the release owner confirms readiness of the entire STG
and authorizes the coordinated integration plan; do not merge early to make
the prerequisites appear complete.

This skill owns the Java Storage release workflow that begins after all feature
PRs for an STG number have landed in:

```text
feature/storage/stg<NUMBER>base
```

It is state-aware and resumable. Before doing work, detect which release phases
are already complete and continue from the first incomplete phase. Do not redo a
merged PR, published package, or completed pipeline run just to make the workflow
look linear.

This skill does not implement STG features and does not recreate changelog
entries from feature diffs. That work belongs to:

- `azure-storage-stg-parity` for feature implementation
- `azure-storage-stg-changelog` for the final merged-diff changelog rollup

The process follows the STG base-to-main shape in
[Azure/azure-sdk-for-java#42084](https://github.com/Azure/azure-sdk-for-java/pull/42084),
the beta-to-beta release shape in
[Azure/azure-sdk-for-java#48576](https://github.com/Azure/azure-sdk-for-java/pull/48576),
and the generated post-release version PR shape in
[Azure/azure-sdk-for-java#42448](https://github.com/Azure/azure-sdk-for-java/pull/42448).

## Human approval gates

Automate preparation and verification, but stop at these irreversible or
organizational approval points:

1. **Architecture/API approval** - do not merge the STG base branch into `main`
   until the required API reviews and architecture-board feedback are complete.
2. **Release version map** - calculate and verify candidate package versions,
   then get confirmation before writing them. Storage versioning has exceptions,
   so never infer a release map silently.
3. **Release-prep merge and pipeline launch** - show the final package/version
   manifest before merging the release PR and starting the official pipeline,
   unless the user explicitly authorized both in the current request.
4. **Publish approval** - never approve the pipeline's Maven publication gate.
   The human release owner must review the artifacts and approve it.
5. **Release email** - draft the message and links, but do not send it unless the
   user explicitly asks after reviewing the draft.

If the user already supplied a specific approval in the current request, do not
ask for the same approval twice. Pipeline publication approval is always human.

## Required inputs

| Input | Example | How to get it |
|---|---|---|
| STG number | `105` | Ask if missing; never guess |
| Base branch | `feature/storage/stg105base` | Derive from the STG number |
| Service version | `2027-03-07` | Read from the merged version changes; ask if ambiguous |
| Release date | `2026-07-30` | Use the actual release day, not the preparation day |
| Upstream remote | `azure` | Remote for `Azure/azure-sdk-for-java` |
| Fork remote | `origin` | User-owned fork used for the release-prep branch |
| Architecture issue | GitHub issue URL | Ask only if APIView links must be posted there |
| Pipeline run ID | `1234567` | Discover after launch, or ask when the run was started manually |

Do not start release-date edits before the release day. The release date written
to every changelog must match the day the packages are intended to publish.

## Resume the release

Always start with [0. Detect state](phases/00-state.md). Use the
[canonical release set](references/release-set.md) for package and dependency
decisions. Verify earlier prerequisites, then read only the next authorized
phase before acting. The human gates above apply on every resume.

| Next work | Instructions |
|---|---|
| Integration incomplete | Apply the coordinated gate below, then [1. Verify integration and roll up changelogs](phases/01-integration.md) |
| Base not merged | [2. Base PR, API review and live tests](phases/02-base-pr.md) |
| Base merged | [3. Prepare the release on release day](phases/03-prepare.md) |
| Release changes prepared | [4. Validate and merge the release PR](phases/04-validate.md) |
| Release PR merged or pipeline pending | [5. Run or inspect the official pipeline](phases/05-pipeline.md) |
| Packages published | [6. Verify publication and follow-up PR](phases/06-verify.md) |

For [common failures](references/failures.md), diagnose before retrying.
Finish with the completion report even when stopped at a gate.

## Coordinated integration gate - before Phase 1

If intended feature or Swagger PRs are still open, first inventory their exact
release scope, dependency order, checks, and approvals. Present the integration
plan and obtain the release owner's confirmation that the entire STG is ready,
unless that authorization was already explicit in the current request.
Without it, leave the PRs open and report the release hold; do not merge them
just to satisfy Phase 1.

Only within the authorized window, carry out the approved integration plan.
After the coordinated Swagger changes reach `main`, update the SDK spec pins
and verify regeneration as part of the corresponding SDK changes. Then verify
the merged state and roll up changelogs below. Do not invent a dependency order
or bypass an outstanding review to force a partial release.

## Completion report

Report:

1. STG number, service version, release date, base branch, and remotes used
2. changelog-rollup PR and base-to-main PR numbers and merge status
3. APIView links, architecture approval status, and live-test result
4. release-prep branch/PR and the confirmed package/version manifest
5. validation performed and any issue fixed
6. pipeline run URL/ID and artifact sanity-check result
7. publication approval status and Maven Central verification links
8. release-email draft/sent status
9. generated version-increment PR number and merge status
10. any incomplete gate; never label the release complete while one remains

The release is complete only when all intended packages are visible on Maven
Central and the generated post-release version-increment PR is merged.
