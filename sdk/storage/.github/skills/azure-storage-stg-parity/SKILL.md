---
name: azure-storage-stg-parity
metadata:
  version: "1.6.0"
description: 'Port an Azure Storage STG feature from a .NET PR to Java using explicit source analysis, generation, implementation, test mapping, recording, and reconciliation steps. Use when asked to implement Storage feature parity or translate a .NET Storage feature to Java.'
---

# Storage STG feature parity

This is the entry point for feature parity, not a generator or a background
runner. Read the [execution boundaries](../README.md#execution-boundaries).
All required workflow instructions are in this repository; no external parity
runtime or private precedent corpus is required.

## Inputs and checkpoint

For a real feature, [freeze the starting skills](../azure-storage-harness-evaluation/phases/prepare.md#baseline)
once in the session checkpoint. Evaluation workers skip this and step 14.

Start or resume [correction tracking](../azure-storage-parity-knowledge/SKILL.md)
before analysis. Track corrections across all steps without waiting for a
request. On early exit, run the retrospective even if verification was blocked.

Establish the Java checkout, .NET PR, STG number, target modules, service version,
and feature branch suffix. Infer only from concrete source or repository
evidence; ask for missing requirements rather than guessing.

An omitted STG number is not a reason to stop before reading the .NET PR.
Apply [PR-based STG resolution](../azure-storage-net-pr-analysis/SKILL.md#resolve-the-stg-number):
use the PR's unambiguous STG designation without confirmation, and ask only
when it is missing or unclear. Pass the resolved number and evidence to the
versioning and Swagger workflows rather than asking again.

Inspect the current branch and uncommitted changes before creating a branch.
Resolve an explicitly supplied PR's repository, head, and base before inferring
a branch from the STG number or a similar historical feature.
Select the normal STG or post-beta/pre-GA route using
[release-phase routing](../README.md#release-phase-routing).
Apply the [coordinated release hold](../README.md#coordinated-release-merge-hold):
development can use pinned unmerged dependencies; do not merge them to proceed.
Keep a checkpoint in the session store with the resolved STG number and its
evidence, source PR head SHA, spec revision, target modules, completed steps,
decisions, changed paths, and exact verification commands/results. On
resumption, recheck those revisions and the worktree; do not repeat already
verified work or assume stale evidence still applies.

## Steps

For Java production ports with unit or playback coverage, the orchestrator
freezes the [verification plan](../azure-storage-verification/references/contract.md)
at step 5b. Run the [evidence checklist](../azure-storage-verification/SKILL.md)
before step 11 and finalize it with the independent review before handoff.
Evaluation workers supply evidence only; the trial supervisor runs the checks.

Follow the linked skills in order. Read a sub-skill when reaching its step, not
all of them up front. Invoke it when the host exposes it, or read its file and
execute its instructions directly. Check its done signal before advancing.

| Step | Skill and required result |
|---|---|
| 1. Understand and compare the feature | [azure-storage-net-pr-analysis](../azure-storage-net-pr-analysis/SKILL.md): resolved STG number and evidence, complete changed-file classification, behavior and test inventories, spec revision, and [cross-language comparison](../azure-storage-net-pr-analysis/references/compare-sdk-behavior.md). |
| 2. Verify release scaffolding | For normal STG integration, use the development checkpoint in [azure-storage-stg-version](../azure-storage-stg-version/SKILL.md), including declared unmerged version dependencies. For a confirmed post-beta/pre-GA follow-up, verify the existing code and versions on `main`; do not recreate scaffolding or merge PRs to unblock a feature. |
| 3. Verify spec readiness | [azure-storage-spec-readiness](../azure-storage-spec-readiness/SKILL.md): trace every manual Swagger change to the actual TypeSpec PR delta, then verify the affected operation/header contract. Missing parity evidence or unsupported contracts block generation and implementation until resolved. |
| 4. Synchronize generation | [azure-storage-java-codegen](../azure-storage-java-codegen/SKILL.md): use the verified branch/input, produce reproducible generated changes, then repeat the readiness gate. Handwritten header implementation requires a ready result, not merely a clean regeneration diff. |
| 5a. Design the port | [azure-storage-parity-design](../azure-storage-parity-design/SKILL.md): record ownership and intentional differences even for handwritten-only changes. |
| 5b. Plan test coverage | [azure-storage-java-test-catalog](../azure-storage-java-test-catalog/SKILL.md), plan mode: map every changed .NET test and identify the Java selectors before implementation. |
| 6. Implement behavior | [azure-storage-java-implementation](../azure-storage-java-implementation/SKILL.md): only after applicable readiness checks pass, implement the planned handwritten surfaces, including sync/async and cross-module paths. |
| 7. Implement tests | [azure-storage-java-test-catalog](../azure-storage-java-test-catalog/SKILL.md), implement mode: close catalog gaps and compile the selected tests. |
| 8. Verify behavior | [azure-storage-test-recording](../azure-storage-test-recording/SKILL.md): run selected unit tests, record new service interactions when needed, and verify playback. Report live-only coverage separately. |
| 9. Reconcile | [azure-storage-parity-reconciliation](../azure-storage-parity-reconciliation/SKILL.md): account for the entire source PR, check generated drift, and resolve or report remaining gaps. |
| 10. Validate and repair before any push | [azure-storage-pre-push-checks](../azure-storage-pre-push-checks/SKILL.md): check every changed package in the entire destination PR, repair actionable failures and rerun checks, then require a successful report for the exact candidate HEAD. A failed check is not a completed handoff unless its repair is genuinely blocked. |
| 11. Independently compare Java with .NET | Use the [final reviewer](../azure-storage-parity-review/SKILL.md#final-reviewer) for the [direct source comparison](../azure-storage-parity-review/SKILL.md#final-net-to-java-comparison) and [Java SDK guidelines check](../azure-storage-parity-review/SKILL.md#java-sdk-guidelines-check). Repairs return to the maker and require re-review. |
| 12. Explain the result | [azure-storage-parity-explanation](../azure-storage-parity-explanation/SKILL.md): reviewer-facing explanation of changes, engineering decisions, intentional Java differences, verification, and unresolved work. Also use it at intermediate human-review checkpoints. |
| 13. Review corrections | [azure-storage-parity-knowledge](../azure-storage-parity-knowledge/SKILL.md): run the retrospective after verification and review, before handoff. |
| 14. Check the proposed improvement | At feature close, run the [blind evaluation eligibility check](../azure-storage-harness-evaluation/SKILL.md) on a different unbuilt feature. Launch only as a separate authorized run. |

For performance-sensitive changes such as decoding or pagination, recommend
an optional [Storage benchmark](../azure-storage-benchmark/SKILL.md) after
functional verification. Preview the comparison and wait for explicit approval
before running it. Benchmarks never replace parity tests.

Carry the same behavior IDs through the Java convention survey, test catalog,
implementation, and review. Keep feature-specific evidence in the session
checkpoint, not in the shared skills. When proposing a reusable convention,
cite the Java precedents and explain when the rule does and does not apply.

If a prerequisite is blocked, record the missing evidence and next action.
Independent local preparation may continue, but never mark the blocked step
complete. Keep one active implementation step; do not launch background workers
or change the implementation model implicitly. Step 11 is a separate read-only
review, subject to host permissions and user authorization.

## Review boundaries

Keep generated output/configuration, handwritten implementation, tests, and
recording pointers distinguishable for review. If commits are authorized, use
reviewable checkpoints; if not, preserve the uncommitted work and report it.
Do not require a clean worktree by discarding changes or committing against the
user's instructions.

## Changelog routing

For a confirmed post-beta GA follow-up on `main`, document customer-visible
changes in each affected package's Unreleased section, avoiding duplicates.
Flag behavioral breaks explicitly. During normal STG integration do not add
per-feature changelog entries. Once the STG cycle is merged,
[azure-storage-stg-changelog](../azure-storage-stg-changelog/SKILL.md) owns the
rollup. Release preparation belongs to
[azure-storage-stg-beta-release](../azure-storage-stg-beta-release/SKILL.md).

## Done signal

Report the verification status, candidate fingerprint and report location.
Do not declare completion on a pending, blocked, failed or stale check.
Explain any unsupported scope and required manual verification.

Report the actual reviewer model/mode, .NET parity, Java SDK guidelines and
release target with supporting citations. Missing independent review or
required evidence means verification is incomplete.

Include the knowledge result even when no changes are proposed.
For completed features, report the evaluation state and any reason for
skipping or deferring it separately from the implementation outcome.

Report the source PR/head and spec revision, branch/base, changed modules,
behavior and test mappings, generation/reconciliation outcomes, and recording
status. Include the final candidate's independent review verdict and the
change/decision explanation. Distinguish:

- Implementation verified locally.
- Recording assets published and retrievable, or still local.
- Work blocked or deferred, with the exact missing requirement.

Missing playback for a new recordable service interaction is incomplete
verification, not a successful parity result. Unit-only changes and live-only
tests must state why recording/playback is not applicable.
Opening or merging a PR is a separate authorized operation, not a completion
requirement for local implementation.
When publication is authorized, feature and Swagger PRs remain unmerged until
the entire STG enters its authorized release integration window.

At feature close, follow the [Java vNext check](../azure-storage-java-vnext/SKILL.md#feature-close).
Append recommendations to the end of the private handoff only if concrete
changes must wait for the next major SDK release. Otherwise omit the section.
Never file work items automatically.
