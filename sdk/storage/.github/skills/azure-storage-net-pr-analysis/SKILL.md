---
name: azure-storage-net-pr-analysis
metadata:
  version: "1.2.0"
description: 'Analyze a .NET Azure Storage PR as the source for Java feature parity. Use when classifying generated versus handwritten changes, identifying wire behavior, or inventorying source APIs and tests before a port.'
---

# Analyze the .NET source PR

Read the [execution boundaries](../README.md#execution-boundaries).

## Inputs

The `Azure/azure-sdk-for-net` PR number, relevant Storage modules, and feature
requirements. Use an existing local .NET clone when available; do not assume a
checkout path, remote name, or access to internal specifications.

## Resolve the STG number

When the requested workflow needs an STG number, reuse one already supplied
by the user or resolved by the calling workflow. If it is missing, inspect the
.NET PR's title, body, labels, and head/base branch names using the metadata
command below **before asking**.
Look for explicit, case-insensitive identifiers such as `STG105`, `STG-105`,
or `STG 105`. Use an unambiguous release designation without asking for
confirmation; unrelated historical STG references are not release evidence.
Do not infer the STG from the PR number or service-version date.

Record the resolved number and its evidence (the exact PR field/text or user
input) in the session checkpoint, and pass them to downstream skills without
asking again. Ask only if the STG is absent, the PR cannot be read, or the
evidence is unclear or conflicting, including a conflict with explicit user
input. Resolve that uncertainty before deriving STG branch names or preparing
release scaffolding.

## Steps

1. Capture the PR metadata, full changed-file list, and head SHA. For STG work,
   resolve the STG number using the rule above:

   ```powershell
   gh pr view <NET_PR> --repo Azure/azure-sdk-for-net `
     --json title,body,labels,state,baseRefName,headRefName,baseRefOid,headRefOid,url
   gh pr diff <NET_PR> --repo Azure/azure-sdk-for-net --name-only
   ```

   Read the linked feature specification if accessible. If it is unavailable,
   record that limitation and inspect the source code, tests, and pinned
   contract before asking about still-unresolved requirements. Do not fabricate
   inaccessible spec content or ask the user to repeat facts those sources establish.

2. Obtain the actual diff. For a large PR, fetch the PR head into the existing
   local clone and inspect it there without switching a dirty checkout:

   ```powershell
   git -C "<netSdkDir>" fetch <net-remote> pull/<NET_PR>/head
   gh pr diff <NET_PR> --repo Azure/azure-sdk-for-net
   ```

   Save the fetched head SHA before another fetch changes `FETCH_HEAD`.
   Use the PR's verified comparison boundary, not today's `main` or an assumed
   squash-commit parent. If GitHub truncates the diff, retrieve the paginated
   PR file list and compare the local base/head diff against that list before
   relying on it. Do not keep retrying a failing large-diff API request.

   Before handing off to implementation, confirm the implementing session
   can read the pinned diff and relevant tests. A PR number, SHA or summary
   alone is insufficient. For an offline run, provide an approved local
   snapshot with the comparison boundary and complete file inventory. If
   unavailable, report the missing evidence and pause the port. Do not
   rely on a later reviewer having access that the implementer lacks.

3. Classify **every changed file**:

   - Handwritten implementation and tests: read the changed behavior and
     surrounding source in full enough to understand it.
   - Generated REST clients/models: verify markers and generation inputs;
     inspect wire changes rather than translating generator-specific code.
   - Public API snapshots: inspect a representative target-framework snapshot
     for added, removed, or changed surface; do not dismiss it as noise.
   - Spec/configuration, recordings, documentation, and build changes: identify
     their significance and any Java counterpart.

   Paths such as `src/Generated` are clues, not proof that a file contains no
   deliberate customization. A commit title alone is not classification.
   If regeneration is needed to resolve uncertainty, use an isolated checkout
   and the .NET repository's documented tooling; report unavailable tooling.

4. Record the source spec URL/commit or TypeSpec configuration, service version,
   changed operations/headers/models, defaults, error paths, and compatibility
   implications. Distinguish proven requirements from unresolved assumptions.
   Resolve the actual source spec PR and its lifecycle separately from contract
   readiness. An empty commit-to-PR lookup does not prove no PR exists; inspect
   source refs and PR metadata. A closed, unmerged PR is not approval, but an
   administrative stale closure alone does not establish feature cancellation.

5. Inventory every added or changed test method and parameterized case,
   including mock/wiring tests and `[LiveOnly]` tests with their reasons.
   Identify which tests exercise production behavior rather than helper-only
   behavior. Do not stop at the main recorded API test class.

6. [Compare SDK behavior](references/compare-sdk-behavior.md), then produce a source-to-Java work list with cited .NET files/symbols and likely
   Java modules. Include sibling consumers such as Data Lake when the shared
   Blob path is involved. Keep explicit exclusions and their justification.
   Existing Java implementations are useful precedents; private corpus access
   is not a prerequisite.

## Done signal

For [design](../azure-storage-parity-design/SKILL.md), cite where .NET
enforces each rule, what is shared or left local, and which cases establish
the boundary. Separate documented intent from inferred design rationale.

Return the source PR/head and comparison boundary, classification method and
uncertainties, complete behavior/API inventory with peer findings, test inventory, spec pin, and
module scope. For STG work, include the resolved STG number and its evidence.
Every source file has a classification; an inaccessible file or unresolved
requirement is a reported blocker, not a silent omission.

Pass these outputs to
[azure-storage-java-codegen](../azure-storage-java-codegen/SKILL.md) and
[azure-storage-java-test-catalog](../azure-storage-java-test-catalog/SKILL.md).
