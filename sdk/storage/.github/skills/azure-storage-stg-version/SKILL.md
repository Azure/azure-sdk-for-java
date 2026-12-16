---
name: azure-storage-stg-version
metadata:
  version: "1.0.0"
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

1. Confirm the target repo is `Azure/azure-sdk-for-java` (or the equivalent
   canonical org repo for a different SDK) and identify the upstream remote
   name per "Required inputs" above.
2. Inspect the current branch and worktree with `git status --short --branch`.
3. If unrelated local changes exist, stop and ask before switching branches.
4. Update `main` from the upstream remote:
   ```bash
   git fetch <upstream-remote>
   git switch main
   git pull --ff-only <upstream-remote> main
   ```
5. Create the base branch from `main`. If publishing is authorized, push this
   still-empty branch to the upstream remote:
   ```bash
   git switch -c feature/storage/stg<NUMBER>base
   git push <upstream-remote> feature/storage/stg<NUMBER>base
   ```
   Pushing the still-empty base branch now (not later), and to the upstream
   org repo (not a personal fork), means it exists on GitHub in the shared
   repo as soon as it exists locally — visible and branchable by anyone with
   access to the canonical repo, and always a valid, inspectable cut point
   for feature branches even before the version-bump PR below has merged.
   Do not open the release's base-to-main PR during scaffolding.
6. Create the service-version branch from the base branch:
   ```bash
   git switch -c stg<NUMBER>/versions
   ```
7. Make all service-version edits on `stg<NUMBER>/versions` (see "Edit pattern" below).
8. Verify the versions branch by comparing it to a previous versions branch or
   prior versions PR. Azure/azure-sdk-for-java#47408 is a reference shape: the branch should show
   the expected Storage service-version enum additions, property updates, and
   supporting constant/mapping changes.
9. After review and validation, commit the version edits only if authorized.
   If publishing is authorized, push the versions branch and open a PR against
   that same upstream repo, based into the base branch (not `main`):
   ```bash
   git push <upstream-remote> stg<NUMBER>/versions
   gh pr create --repo Azure/azure-sdk-for-java --base feature/storage/stg<NUMBER>base --head stg<NUMBER>/versions \
     --title "STG<NUMBER>: Add Storage service version <VERSION>" \
     --body-file <reviewed-template-body>
   ```
   `--repo Azure/azure-sdk-for-java` (or the matching org/repo for `<upstream-remote>`)
   is required so `gh` targets the upstream repo rather than defaulting to
   `origin`'s fork. If `gh` fails with an auth/connection error on a machine
   using a local TLS proxy (for example HTTP Toolkit), clear
   `HTTPS_PROXY`/`HTTP_PROXY` for that command only and retry; `git` itself
   does not need this. If `stg<NUMBER>/versions` and
   `feature/storage/stg<NUMBER>base` already point at the identical commit
   (for example because the version-bump commit was made once and both
   branches were created from it before this policy existed), `gh pr create`
   will correctly report "No commits between" — that's fine, it means the
   branches are already in sync and there is nothing to merge; do not force a
   history rewrite just to manufacture a diff.
10. **Release integration only:** once the entire STG is release-ready, checks
    and review pass, and the release owner authorizes integration, merge and
    update the local base branch. During ordinary development, leave the PR open:
    ```bash
    gh pr merge <VERSION_PR> --repo Azure/azure-sdk-for-java --squash --delete-branch=false
    git switch feature/storage/stg<NUMBER>base
    git pull --ff-only <upstream-remote> feature/storage/stg<NUMBER>base
    ```
    Do not delete the remote `stg<NUMBER>/versions` branch — it stays as the
    permanent record of the version-bump PR.
11. Feature work does not wait for an early step-10 merge. Use the verified
    development base containing the needed versions: the integration branch
    when already prepared, or its explicit unmerged version dependency. Record
    the dependency chain and PR targets; resolve an unknown layout rather than
    merging to manufacture a base. When publication is authorized, keep the STG
    branch family on the same upstream remote:
    ```bash
    git switch -c stg<NUMBER>/<featureName> <verified-development-base>
    git push <upstream-remote> stg<NUMBER>/<featureName>
    ```

The base branch name is `feature/storage/stg<NUMBER>base`; the version branch is
`stg<NUMBER>/versions`. Keep the branch family together on the canonical remote
when authorized to publish. Do not infer publication or merge permission from
the branch naming convention.

## Files to update

The current known Storage all-service-version pattern changes these files:

```text
sdk/storage/azure-storage-blob/src/main/java/com/azure/storage/blob/BlobServiceVersion.java
sdk/storage/azure-storage-common/ci.system.properties
sdk/storage/azure-storage-common/src/main/java/com/azure/storage/common/implementation/Constants.java
sdk/storage/azure-storage-file-datalake/src/main/java/com/azure/storage/file/datalake/DataLakeServiceVersion.java
sdk/storage/azure-storage-file-datalake/src/main/java/com/azure/storage/file/datalake/implementation/util/TransformUtils.java
sdk/storage/azure-storage-file-share/src/main/java/com/azure/storage/file/share/ShareServiceVersion.java
sdk/storage/azure-storage-queue/src/main/java/com/azure/storage/queue/QueueServiceVersion.java
```

Search before editing in case the repo added new Storage service-version surfaces since this skill was written:

```bash
git grep -n "Service version {@code" -- sdk/storage
git grep -n "TARGET_STORAGE_VERSION\|SAS_SERVICE_VERSION\|AZURE_LIVE_TEST_SERVICE_VERSION\|AZURE_STORAGE_SAS_SERVICE_VERSION" -- sdk/storage
```

## Edit pattern

Given:

```text
service version = 2026-10-06
enum value      = V2026_10_06
previous enum   = latest existing enum, for example V2026_06_06
```

Apply these changes:

1. In each service enum:
   - `BlobServiceVersion`
   - `DataLakeServiceVersion`
   - `ShareServiceVersion`
   - `QueueServiceVersion`

   Add the new enum after the current latest enum:

   ```java
   /**
    * Service version {@code 2026-10-06}.
    */
   V2026_10_06("2026-10-06");
   ```

   Convert the previous latest enum terminator from `;` to `,`, and update `getLatest()` to return the new enum.

2. In `sdk/storage/azure-storage-common/ci.system.properties`, update:

   ```properties
   AZURE_LIVE_TEST_SERVICE_VERSION=V2026_10_06
   AZURE_STORAGE_SAS_SERVICE_VERSION=2026-10-06
   ```

3. In `Constants.java`, update:

   ```java
   Configuration.getGlobalConfiguration().get(PROPERTY_AZURE_STORAGE_SAS_SERVICE_VERSION, "2026-10-06")
   ```

   and:

   ```java
   public static final String TARGET_STORAGE_VERSION = "2026-10-06";
   ```

4. In `TransformUtils.java`, update `toBlobServiceVersion(DataLakeServiceVersion version)` to map the new Data Lake enum to the matching Blob enum:

   ```java
   case V2026_10_06:
       return BlobServiceVersion.V2026_10_06;
   ```

## Validation

Run the smallest useful checks first:

```bash
git diff --check
git diff -- sdk/storage/azure-storage-blob/src/main/java/com/azure/storage/blob/BlobServiceVersion.java \
  sdk/storage/azure-storage-common/ci.system.properties \
  sdk/storage/azure-storage-common/src/main/java/com/azure/storage/common/implementation/Constants.java \
  sdk/storage/azure-storage-file-datalake/src/main/java/com/azure/storage/file/datalake/DataLakeServiceVersion.java \
  sdk/storage/azure-storage-file-datalake/src/main/java/com/azure/storage/file/datalake/implementation/util/TransformUtils.java \
  sdk/storage/azure-storage-file-share/src/main/java/com/azure/storage/file/share/ShareServiceVersion.java \
  sdk/storage/azure-storage-queue/src/main/java/com/azure/storage/queue/QueueServiceVersion.java
```

If the user asks for build/test validation, prefer targeted Storage checks for the touched modules instead of full repo validation.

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
