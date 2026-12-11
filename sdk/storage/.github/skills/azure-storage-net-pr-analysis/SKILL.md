---
name: azure-storage-net-pr-analysis
description: 'Analyze a .NET Azure Storage PR as the source for Java feature parity. Use when classifying generated versus handwritten changes, identifying wire behavior, or inventorying source APIs and tests before a port.'
---

# Analyze the .NET source PR

Read the [execution boundaries](../README.md#execution-boundaries).

## Inputs

The `Azure/azure-sdk-for-net` PR number, relevant Storage modules, and feature
requirements. Use an existing local .NET clone when available; do not assume a
checkout path, remote name, or access to internal specifications.

## Steps

1. Capture the PR metadata, full changed-file list, and head SHA:

   ```powershell
   gh pr view <NET_PR> --repo Azure/azure-sdk-for-net `
     --json title,body,state,baseRefOid,headRefOid,url
   gh pr diff <NET_PR> --repo Azure/azure-sdk-for-net --name-only
   ```

   Read the linked feature specification if accessible. If it is unavailable,
   ask for the relevant requirements; do not fabricate them.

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

5. Inventory every added or changed test method and parameterized case,
   including mock/wiring tests and `[LiveOnly]` tests with their reasons.
   Identify which tests exercise production behavior rather than helper-only
   behavior. Do not stop at the main recorded API test class.

6. Produce a source-to-Java work list with cited .NET files/symbols and likely
   Java modules. Include sibling consumers such as Data Lake when the shared
   Blob path is involved. Keep explicit exclusions and their justification.
   Existing Java implementations are useful precedents; private corpus access
   is not a prerequisite.

## Done signal

Return the source PR/head and comparison boundary, classification method and
uncertainties, complete behavior/API inventory, test inventory, spec pin, and
module scope. Every source file has a classification; an inaccessible file or
unresolved requirement is a reported blocker, not a silent omission.

Pass these outputs to
[azure-storage-java-codegen](../azure-storage-java-codegen/SKILL.md) and
[azure-storage-java-test-catalog](../azure-storage-java-test-catalog/SKILL.md).
