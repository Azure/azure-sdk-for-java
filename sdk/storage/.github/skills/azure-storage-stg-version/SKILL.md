---
name: azure-storage-stg-version
metadata:
  version: "1.0.1"
description: Create Azure SDK for Java Storage STG version branches and increment Storage service-version files. Use when the user asks to create a storage STG feature branch, bump Azure Storage service versions, update stg<number>/versions, or follow the Azure Storage all-service-versions workflow.
allowed-tools:
  - Bash(git *)
  - Bash(gh *)
  - Bash(mvn *)
  - Bash(pwsh *)
  - Bash(node *)
  - Grep
  - Glob
  - Read
  - Edit
  - Write
---

# Azure Storage STG Service Version Skill

This skill captures the Azure SDK for Java Storage STG branch workflow for incrementing all Storage service-version files.

Read the [execution boundaries](../README.md#execution-boundaries) before acting.
Examples of commits, pushes, PRs, and merges apply only when the user authorized
those operations. A local-only request stops before those steps.

Use this when the user asks for a new Azure Storage service-version feature branch, for example:

- "create the next storage STG version branch"
- "make stg104 versions"
- "increment all storage service versions"
- "create feature/storage/stg<number>base and stg<number>/versions"

## Required inputs

Before editing code, determine these values:

| Input | Example | How to get it |
|------|---------|---------------|
| STG number | `103` | Reuse the supplied or previously resolved value. If missing and a .NET PR is available, apply [PR-based STG resolution](../azure-storage-net-pr-analysis/SKILL.md#resolve-the-stg-number) before asking. Ask only if still missing or unclear. |
| Service version | `2026-10-06` | Ask the user if not explicit; if the team OneNote/SharePoint source is accessible, use it, otherwise ask |
| Enum value | `V2026_10_06` | Derive from service version by replacing `-` with `_` and prefixing `V` |
| Repo | `azure-sdk-for-java` | Use the current repo when already inside it; otherwise ask or use the registered Java SDK path |
| Upstream remote | `azure` | The git remote whose URL points at `Azure/azure-sdk-for-java` (the canonical org repo), NOT the user's personal fork. Find it with `git remote -v` — look for a remote URL containing `github.com/Azure/azure-sdk-for-java` (commonly named `azure` or `upstream`). If none exists or more than one plausible candidate exists, ask the user which remote to use before pushing anything. |

Do **not** guess the service version. If the linked OneNote/SharePoint page cannot be accessed, say that and ask for the service version.

## Branch workflow

The base branch is an integration branch cut from `main`. When publishing is
authorized, it lives on the **upstream org remote**, not the user's fork.
Creating the empty base branch does not require a PR. Version changes arrive
through `stg<NUMBER>/versions` into that base at release integration. During
development, features can use its declared unmerged preparation ref. The later base-to-main release PR belongs to
`azure-storage-stg-beta-release`, not this scaffolding workflow.

Inspect existing branches and PRs before creating anything. Reuse an already
completed step; never overwrite a branch or rewrite history to repeat it.
Follow the [coordinated release hold](../README.md#coordinated-release-merge-hold).
Preparing versions does not authorize an early merge.

Follow the [branch and PR sequence](phases/branches.md). At step 7 use
[files and edit patterns](references/version-edits.md), then complete
[validation](phases/validation.md) before step 9. For a parity readiness
check, verify the development checkpoint below without repeating setup.

## Completion report

Report:

1. created and pushed branches: the base branch (pushed directly, no PR), and
   the versions branch (pushed, PR number, development ref, and actual
   open/held or release-integrated status)
2. service version and enum value used
3. files changed
4. validation run
5. any missing version source or manual confirmation needed

Distinguish local preparation from publishing and merging in the report. If the
user requested uncommitted work, show the edited files without committing. A
local-only result is not proof that the shared base is ready for feature work.

## Development checkpoint (for azure-storage-stg-parity)

The orchestrator may continue when the needed service versions are present on
an identified, verified development ref, and the branch/PR dependencies and
targets are recorded. The preparation PR may remain unmerged; do not require
release integration to begin feature implementation.

## Release integration checkpoint

Only after the entire STG is release-ready and its integration is authorized,
confirm:

- `feature/storage/stg<NUMBER>base` exists locally and has been pushed to the **upstream org remote** (e.g. `azure`, not the user's fork)
- `stg<NUMBER>/versions` exists locally, has been pushed to the same upstream remote, and its PR
  into `feature/storage/stg<NUMBER>base` (opened against the upstream repo) has been merged
  — or the two branches were already found to point at the identical commit (no PR needed)
- All service-version files have been updated (BlobServiceVersion, DataLakeServiceVersion,
  ShareServiceVersion, QueueServiceVersion, Constants.java, ci.system.properties, TransformUtils.java)
- The local `feature/storage/stg<NUMBER>base` has been pulled from the upstream remote after the
  merge, so `git log feature/storage/stg<NUMBER>base --oneline | grep -i version` shows the
  version-bump commit(s) as part of its history
