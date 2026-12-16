# Storage development skills

These skills apply to `sdk/storage`, not to every service in this repository.
Agents find them through [`sdk/storage/AGENTS.md`](../../AGENTS.md) or by checking
`sdk/storage/.github/skills/` at the service level, alongside any
package-specific skills under `sdk/storage/<package>/.github/skills/`.

Read skill frontmatter to select a workflow, then load only that skill and the
references or sub-skills needed for the current step. Nested skills are not
necessarily listed in a client's native skill picker: when invocation is not
available, read the linked `SKILL.md` and follow it directly.

## Where shared knowledge belongs

Keep the procedure and completion criteria in `SKILL.md`. Put reusable
guidance such as [SDK comparison](azure-storage-net-pr-analysis/references/compare-sdk-behavior.md)
and [Java test placement](azure-storage-java-test-catalog/references/test-placement.md)
in the owning skill's `references/` directory. Link to it from other skills
instead of copying it. Keep executable checks in `scripts/` and their tests
in `scripts/tests/`. Keep individual feature findings in the session checkpoint.

## Skill versions

Version each service skill independently in `SKILL.md` frontmatter using
`metadata.version` (a quoted string). Start at `1.0.0`. References, scripts
and tests share their owner's version. Propose one bump per changed skill
using the largest applicable change: patch for corrections or clarifications,
minor for new conventions or compatible checks, major for incompatible
workflow or input/output changes. Reset lower components to zero.

Parity and PR feedback agents track corrections during work and report
proposals at handoff. This is an agent instruction, not a Maven or CI hook.

## Release-phase routing

STG work normally targets the STG integration branch. Determine the release
phase before applying that route:

| Phase | Java branch and PR target | Swagger route |
|---|---|---|
| Normal STG feature integration | Branch from and target `feature/storage/stg<NUMBER>base`. | Use `feature/storage/stg<NUMBER>base-swagger` and its version-copy prerequisites. |
| Post-beta, pre-GA follow-up | When the beta has shipped and the STG code is already on `main`, branch from and target `main` so the follow-up ships with that code in the coordinated GA release. | Inspect the actual consumed spec version and its integration state. If that version is already on specs `main`, branch from and target specs `main`; do not require copying it into the old STG integration branch. |

Use the user's explicit release-phase confirmation or release/merge evidence;
do not infer the exception solely from a branch name or a PR targeting `main`.
For an existing PR, verify and retain its head/base when consistent with that
phase. Record the chosen Java and spec targets separately.

The post-beta exception does not start a new STG train, repeat beta release
preparation, or require new service-version branches. Use the actual generation
input, not a version guessed from the STG number. If the consumed spec version
has not reached specs `main`, resolve that real prerequisite rather than
assuming the Java target determines the spec target.

**Both routes still require spec readiness, generation verification, tests,
and normal review/merge authorization.** A main-based follow-up is not
permission to bypass a missing header or generated accessor.

## Coordinated release merge hold

SDK feature and Swagger PRs remain **unmerged during development**, even when
their code, generation, tests, and reviews are ready. Integrate them into the
STG base branches, and then into `main`, only when the release owner confirms
the **entire STG is ready for its coordinated release**. Post-beta/pre-GA PRs
that target `main` directly are held for that coordinated GA release too.
Finishing one feature or receiving approval is not permission to merge it early.

An open Swagger PR is therefore a normal development state, not a blocker by
itself. Generate and test against its pinned, reviewable branch or commit.
Record SDK/Swagger PRs and their dependencies separately from release-merge
authorization. Do not merge a version-preparation or Swagger-copy PR merely to
unblock feature development; use its declared development ref when available.
If the dependent branch/PR layout is unknown, resolve that plan rather than
inventing an early merge or silently combining unrelated features.

Canonical-`main` input cleanup happens **during release integration**, after
the coordinated Swagger merges. Then update SDK inputs to the merged spec and
verify regeneration before shipping. Development may legitimately finish with
an unmerged spec pin and PRs awaiting the release window.

## Entry points

| Task | Skill |
|---|---|
| Prepare STG service versions and branches | [azure-storage-stg-version](azure-storage-stg-version/SKILL.md) |
| Port a .NET Storage feature to Java | [azure-storage-stg-parity](azure-storage-stg-parity/SKILL.md) |
| Set up handwritten Swagger changes | [azure-storage-swagger-feature-branch](azure-storage-swagger-feature-branch/SKILL.md) |
| Check a Swagger PR's readiness | [azure-storage-swagger-pr-checklist](azure-storage-swagger-pr-checklist/SKILL.md) |
| Review a PR without making changes | [code-review](../../../../.github/skills/code-review/SKILL.md) |
| Address existing PR feedback directly or publish approved responses | [azure-storage-pr-feedback](azure-storage-pr-feedback/SKILL.md) |
| Evaluate corrections and propose shared guidance | [azure-storage-parity-knowledge](azure-storage-parity-knowledge/SKILL.md) |
| Consolidate merged STG changelogs | [azure-storage-stg-changelog](azure-storage-stg-changelog/SKILL.md) |
| Prepare and complete an STG beta release | [azure-storage-stg-beta-release](azure-storage-stg-beta-release/SKILL.md) |

## Focused parity steps

These can also be used independently when their inputs are available.

| Step | Skill |
|---|---|
| Classify the source PR and capture requirements | [azure-storage-net-pr-analysis](azure-storage-net-pr-analysis/SKILL.md) |
| Gate response-header work on the consumed contract and generated accessor | [azure-storage-spec-readiness](azure-storage-spec-readiness/SKILL.md) |
| Survey Java conventions and synchronize generation inputs/output | [azure-storage-java-codegen](azure-storage-java-codegen/SKILL.md) |
| Plan and implement handwritten Java behavior | [azure-storage-java-implementation](azure-storage-java-implementation/SKILL.md) |
| Map .NET tests and implement Java coverage | [azure-storage-java-test-catalog](azure-storage-java-test-catalog/SKILL.md) |
| Record selected tests and verify playback | [azure-storage-test-recording](azure-storage-test-recording/SKILL.md) |
| Reconcile the whole feature and verify regeneration | [azure-storage-parity-reconciliation](azure-storage-parity-reconciliation/SKILL.md) |
| Validate every package in the full PR before pushing | [azure-storage-pre-push-checks](azure-storage-pre-push-checks/SKILL.md) |
| Independently review Java behavior and tests against the complete .NET PR | [azure-storage-parity-review](azure-storage-parity-review/SKILL.md) |
| Explain the change, engineering decisions, and remaining gaps for human review | [azure-storage-parity-explanation](azure-storage-parity-explanation/SKILL.md) |

## Execution boundaries

- The user's requested scope and stop points override workflow examples.
  Authorization to edit is not authorization to commit, push branches or
  recordings, open a PR, merge, or publish a package. Do not execute those
  operations when the user requested local-only or uncommitted work.
- Check repository instructions, remotes, and the worktree before acting.
  Preserve unrelated and pre-existing changes, including ignored local guidance.
- Before drafting a PR body, read the target repository's PR template and retain
  its structure. Replace `<reviewed-template-body>` with a prepared body file,
  including actual validation results where the template requires them.
- Do not disable CI, Checkstyle, SpotBugs, or other quality rules to fix failures.
  Run targeted checks; do not run entire Java test suites by default.
- Recording sends real requests and can incur costs. Use only the selected
  tests, appropriate test resources, and authorization for live operations.
  Keep credentials, account-specific configuration, logs, and recordings
  containing unsanitized data out of tracked files.
- Use the host's session store for task state and evidence. Do not require a
  private corpus account, external parity runtime, fixed checkout path, particular
  model, or background agent. Create repository notes only when requested.
- No skill is complete merely because a command started or exited successfully.
  Check its expected output, including executed test counts and asset tags, and
  report deferred or blocked work explicitly.
