# Storage development skills

These skills apply to `sdk/storage`, not to every service in this repository.
They are discovered by the repository's
[`find-package-skill`](../../../../.github/skills/find-package-skill/SKILL.md)
at the service level, alongside any package-specific skills.

Read skill frontmatter to select a workflow, then load only that skill and the
references or sub-skills needed for the current step. Nested skills are not
necessarily listed in a client's native skill picker: when invocation is not
available, read the linked `SKILL.md` and follow it directly.

## Entry points

| Task | Skill |
|---|---|
| Prepare STG service versions and branches | [azure-storage-stg-version](azure-storage-stg-version/SKILL.md) |
| Port a .NET Storage feature to Java | [azure-storage-stg-parity](azure-storage-stg-parity/SKILL.md) |
| Set up handwritten Swagger changes | [azure-storage-swagger-feature-branch](azure-storage-swagger-feature-branch/SKILL.md) |
| Check a Swagger PR's readiness | [azure-storage-swagger-pr-checklist](azure-storage-swagger-pr-checklist/SKILL.md) |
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
