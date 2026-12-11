---
name: azure-storage-stg-parity
description: 'Port an Azure Storage STG feature from a .NET PR to Java using explicit source analysis, generation, implementation, test mapping, recording, and reconciliation steps. Use when asked to implement Storage feature parity or translate a .NET Storage feature to Java.'
---

# Storage STG feature parity

This is the entry point for feature parity, not a generator or a background
runner. Read the [execution boundaries](../README.md#execution-boundaries).
All required workflow instructions are in this repository; no external parity
runtime or private precedent corpus is required.

## Inputs and checkpoint

Establish the Java checkout, .NET PR, STG number, target modules, service version,
and feature branch suffix. Infer only from concrete source or repository
evidence; ask for missing requirements rather than guessing.

Inspect the current branch and uncommitted changes before creating a branch.
Keep a checkpoint in the session store with the source PR head SHA, spec
revision, target modules, completed steps, decisions, changed paths, and exact
verification commands/results. On resumption, recheck those revisions and the
worktree; do not repeat already verified work or assume stale evidence still
applies.

## Steps

Follow the linked skills in order. Read a sub-skill when reaching its step, not
all of them up front. Invoke it when the host exposes it, or read its file and
execute its instructions directly. Check its done signal before advancing.

| Step | Skill and required result |
|---|---|
| 1. Understand the source | [azure-storage-net-pr-analysis](../azure-storage-net-pr-analysis/SKILL.md): complete changed-file classification, behavior inventory, test inventory, and spec revision. |
| 2. Verify release scaffolding | [azure-storage-stg-version](../azure-storage-stg-version/SKILL.md): verify the STG base and service versions; run only missing, authorized preparation. |
| 3. Resolve spec work | If Java still needs a handwritten Swagger port, use [azure-storage-swagger-feature-branch](../azure-storage-swagger-feature-branch/SKILL.md) and [azure-storage-swagger-pr-checklist](../azure-storage-swagger-pr-checklist/SKILL.md). Otherwise record why this step does not apply. |
| 4. Synchronize generation | [azure-storage-java-codegen](../azure-storage-java-codegen/SKILL.md): branch from the verified STG base, survey Java conventions, pin the correct input, and produce reproducible generated changes. |
| 5. Plan test coverage | [azure-storage-java-test-catalog](../azure-storage-java-test-catalog/SKILL.md), plan mode: map every changed .NET test and identify the Java selectors before implementation. |
| 6. Implement behavior | [azure-storage-java-implementation](../azure-storage-java-implementation/SKILL.md): implement all planned handwritten surfaces, including applicable sync/async and cross-module paths. |
| 7. Implement tests | [azure-storage-java-test-catalog](../azure-storage-java-test-catalog/SKILL.md), implement mode: close catalog gaps and compile the selected tests. |
| 8. Verify behavior | [azure-storage-test-recording](../azure-storage-test-recording/SKILL.md): run selected unit tests, record new service interactions when needed, and verify playback. Report live-only coverage separately. |
| 9. Reconcile | [azure-storage-parity-reconciliation](../azure-storage-parity-reconciliation/SKILL.md): independently compare the entire source PR, check generated drift, and report remaining gaps. |

If a prerequisite is blocked, record the missing evidence and next action.
Independent local preparation may continue, but never mark the blocked step
complete. Keep one active implementation step; do not launch background workers
or select a different model as an implicit part of this workflow.

## Review boundaries

Keep generated output/configuration, handwritten implementation, tests, and
recording pointers distinguishable for review. If commits are authorized, use
reviewable checkpoints; if not, preserve the uncommitted work and report it.
Do not require a clean worktree by discarding changes or committing against the
user's instructions.

Do not add per-feature STG changelog entries here. Once the STG cycle is merged,
[azure-storage-stg-changelog](../azure-storage-stg-changelog/SKILL.md) owns the
rollup. Release preparation belongs to
[azure-storage-stg-beta-release](../azure-storage-stg-beta-release/SKILL.md).

## Done signal

Report the source PR/head and spec revision, branch/base, changed modules,
behavior and test mappings, generation/reconciliation outcomes, and recording
status. Distinguish:

- Implementation verified locally.
- Recording assets published and retrievable, or still local.
- Work blocked or deferred, with the exact missing requirement.

Missing playback for a new recordable service interaction is incomplete
verification, not a successful parity result. Unit-only changes and live-only
tests must state why recording/playback is not applicable.
Opening or merging a PR is a separate authorized operation, not a completion
requirement for local implementation.
