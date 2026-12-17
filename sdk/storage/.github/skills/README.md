# Storage development skills

## Entry points

| What do you want to do? | Start here |
|---|---|
| Port a .NET Storage feature to Java | [Feature parity](azure-storage-stg-parity/SKILL.md) |
| Decide where a shared rule belongs | [Parity design](azure-storage-parity-design/SKILL.md) |
| Verify a candidate against a pinned plan and fresh test reports | [Evidence checklist](azure-storage-verification/SKILL.md) |
| Track changes that must wait for the next major Java SDK release | [Java vNext](azure-storage-java-vnext/SKILL.md) |
| Compare agent implementations before and after a skill change | [Blind harness evaluation](azure-storage-harness-evaluation/SKILL.md) |
| Compare performance across revisions | [Storage benchmark](azure-storage-benchmark/SKILL.md) |
| Review a PR without editing it | [Repository code review](../../../../.github/skills/code-review/SKILL.md) |
| Respond to existing review comments | [PR feedback](azure-storage-pr-feedback/SKILL.md) |
| Start a new STG or prepare a beta | [Service versions](azure-storage-stg-version/SKILL.md) or [beta release](azure-storage-stg-beta-release/SKILL.md) |

## Skills by category

Use individual steps independently when their inputs are available. Check
[execution boundaries](#execution-boundaries) and [release routing](#release-phase-routing) first.

| Category | Tasks |
|---|---|
| Feature development | [Plan the port](azure-storage-stg-parity/SKILL.md), [analyze the .NET PR](azure-storage-net-pr-analysis/SKILL.md), [implement Java behavior](azure-storage-java-implementation/SKILL.md) |
| Specification and generation | [Prepare Swagger changes](azure-storage-swagger-feature-branch/SKILL.md), [check the Swagger PR](azure-storage-swagger-pr-checklist/SKILL.md), [verify the contract](azure-storage-spec-readiness/SKILL.md), [regenerate Java](azure-storage-java-codegen/SKILL.md) |
| Testing and performance | [Map and implement tests](azure-storage-java-test-catalog/SKILL.md), [record and verify playback](azure-storage-test-recording/SKILL.md), [benchmark](azure-storage-benchmark/SKILL.md), [validate before pushing](azure-storage-pre-push-checks/SKILL.md) |
| Review and reconciliation | [Reconcile changes](azure-storage-parity-reconciliation/SKILL.md), [review parity independently](azure-storage-parity-review/SKILL.md), [explain decisions](azure-storage-parity-explanation/SKILL.md), [address feedback](azure-storage-pr-feedback/SKILL.md) |
| Release management | [Prepare versions and branches](azure-storage-stg-version/SKILL.md), [consolidate changelogs](azure-storage-stg-changelog/SKILL.md), [coordinate the beta release](azure-storage-stg-beta-release/SKILL.md) |
| Knowledge management | [Review corrections](azure-storage-parity-knowledge/SKILL.md), [evaluate skill improvements](azure-storage-harness-evaluation/SKILL.md) |

## Focused parity steps

```mermaid
flowchart TD
    A[Analyze .NET and compare SDKs] --> B[Check release phase and spec readiness]
    B --> C[Generate Java and recheck the contract]
    C --> P[Design Java responsibilities]
    P --> D[Plan tests, implement and verify behavior]
    D -. Optional with approval .-> E[Benchmark]
    D --> F[Reconcile and run pre-push checks]
    F --> G[Review parity and explain decisions]
    G --> H[Review corrections]
    H -. At feature close .-> J[Check eligibility for a blind trial on an unbuilt feature]
    J -. Only for compatibility deferrals .-> K[Recommend Java vNext changes in the handoff]
    I[Address PR feedback] --> H
```

## STG beta release

```mermaid
flowchart TD
    A[Prepare versions and branches] --> B[Develop features and verify dependencies]
    B --> C[Wait for coordinated release authorization]
    C --> D[Integrate changes and consolidate changelogs]
    D --> E[Review the base PR, APIs and live tests]
    E --> F[Prepare and validate the release PR]
    F --> G[Publish with approval and verify packages]
```

## Finding and maintaining skills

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

## Evaluating skills

For a [blind comparison](azure-storage-harness-evaluation/SKILL.md), parity
captures the starting skills automatically and checks for a changed snapshot
at feature close. The separate experiment needs approval before launch and
an independent engineer verdict before revealing which snapshot produced each draft.

Keep evaluations in the owning skill's `evals/` directory. Use synthetic
inputs, mocked services and no remote writes. Start each case in a fresh
session with the skill directory (`..`) available. Never copy user feedback,
incident details or credentials into a fixture.

| Question | Evidence |
|---|---|
| Does the right skill trigger? | Pair a required invocation with a plausible near miss that disallows it, as in [benchmark triggers](azure-storage-benchmark/evals/trigger.eval.yaml). |
| Does it behave correctly? | Use a capability case with a concrete observable result and a forbidden action. Check the action trace as well as the answer; a matching phrase alone cannot prove compliance. |
| Does a correction stick? | Reproduce the mistaken decision and a contrasting valid case. Record the expected disposition and verify both against the changed skill and its predecessor. Use script tests for deterministic code. |

In the review, report the skill version, model, case names, expected versus
observed actions and failures. Label unexecuted cases; parsing YAML is not
a behavioral run. Keep run outputs outside the repository.

## Skill versions

Version each service skill independently in `SKILL.md` frontmatter using
`metadata.version` (a quoted string). Start at `1.0.0`. Phases, references,
scripts, tests, evaluations and skill-local READMEs share their owner's
version. This shared README uses Git history, not a separate version number.
Record the Git revision when reproducing a run that depends on shared guidance.
Propose one bump per changed skill
using the largest applicable change: patch for corrections or clarifications,
minor for new conventions or compatible checks, major for incompatible
workflow or input/output changes. Reset lower components to zero.
Moving instructions into phases or references without changing the entry
point or behavior is a patch. Reorganizing only this index does not bump skills.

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
