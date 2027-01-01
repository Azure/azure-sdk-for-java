---
name: azure-storage-stg-changelog
metadata:
  version: "1.0.0"
description: Consolidate Azure SDK for Java Storage CHANGELOG.md entries after every feature branch for an STG number has been merged into its base branch. Use when the user asks to update changelogs after merging branches into the feature base branch, roll up STG release notes, or list the features, bug fixes, breaking changes, other changes, and dependency updates that landed on an STG base branch.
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

# Azure Storage STG Changelog Consolidation Skill

Run this skill only after every feature PR for an STG number has merged into
`feature/storage/stg<NUMBER>base`. It derives each touched module's
`CHANGELOG.md` `Unreleased` entries from the merged diff and PR history.

Read the [execution boundaries](../README.md#execution-boundaries). Update mode
does not override a user request to leave changes uncommitted or unpublished.
The [STG-wide merge hold](../README.md#coordinated-release-merge-hold) applies:
do not merge feature PRs early to satisfy this skill's merged-diff prerequisite.
Perform the final rollup after authorized coordinated release integration.

This is the only workflow that writes changelog entries for an STG cycle.
`azure-storage-stg-parity` deliberately does not add per-feature changelog
entries.

## Choose the mode before doing work

- **Report-only mode:** Use when the user asks to list, inspect, summarize, or
  explain what changed. Analyze Steps 1-6, then report the findings. Do not edit
  files, create branches, commit, push, open a PR, or merge anything.
- **Update mode:** Use only when the user explicitly asks to update,
  consolidate, or roll up changelogs. Run the full workflow, including the
  changelog branch, with commits, publishing, and merging only when authorized.

If the request is ambiguous about repository mutations, default to report-only
mode.

## Required inputs

| Input | Example | How to get it |
|---|---|---|
| STG number | `105` | Ask if it is not explicit |
| Base branch | `feature/storage/stg105base` | Derive from the STG number |
| Upstream remote | `azure` | Find the remote for `Azure/azure-sdk-for-java`; do not assume `origin` |

Do not guess the STG number or assume all feature PRs are merged.

## Step 1 - Refresh and verify the base branch

Inspect the worktree first. Stop before switching branches if unrelated local
changes would be disturbed.

```powershell
git status --short --branch
git fetch <upstream-remote>
gh pr list --repo Azure/azure-sdk-for-java `
  --base feature/storage/stg<NUMBER>base `
  --state all `
  --limit 100 `
  --json number,title,headRefName,state,mergedAt,url
```

Classify the PRs whose heads are `stg<NUMBER>/*`:

- Record every merged feature and versions PR.
- If any feature PR is still open, stop and ask whether to produce a partial
  report or wait. Do not write a final changelog while the cycle is open.

For analysis, use the fetched remote-tracking ref so a stale local base branch
cannot hide merged work:

```powershell
$baseBranch = "feature/storage/stg<NUMBER>base"
$baseRef = "<upstream-remote>/$baseBranch"
$analyzedBase = git rev-parse --verify $baseRef
```

## Step 2 - Establish the diff boundary

The boundary is the base branch state immediately after the
`stg<NUMBER>/versions` PR merged and before the first feature PR merged. Do not
use `main`.

```powershell
git log $analyzedBase --oneline | Select-String -Pattern "version"
```

Confirm the candidate against the versions PR and the ordered merge history.
If the history does not identify one unambiguous boundary, ask the user rather
than guessing.

## Step 3 - Discover every affected module

Start from every changed path under `sdk/storage`, not only source and
changelog files:

```powershell
git diff --name-only <boundary>..$analyzedBase -- 'sdk/storage/**'
git diff --stat <boundary>..$analyzedBase -- `
  'eng/versioning/version_client.txt' `
  'sdk/storage/*/pom.xml'
```

Group paths by `sdk/storage/<module>`. This catches modules changed only through
`pom.xml`, generated API, tests, resources, or an existing changelog edit.
Inspect test-only or documentation-only modules, but write a release-note entry
only when the merged work changed shipped behavior, public API, or a consumed
dependency.

## Step 4 - Derive the real changes

For every affected module:

1. Trace each merged PR that touched the module.
2. Read the module's complete diff and commit history:
   ```powershell
   git diff <boundary>..$analyzedBase -- sdk/storage/<module>
   git log <boundary>..$analyzedBase --oneline -- sdk/storage/<module>
   ```
3. Read the existing `Unreleased` section from the fetched base:
   ```powershell
   git show "${analyzedBase}:sdk/storage/<module>/CHANGELOG.md"
   ```
4. Confirm claims against code, not only PR titles or descriptions.
5. Classify each shipped change exactly once as `Features Added`,
   `Breaking Changes`, `Bugs Fixed`, or `Other Changes`.
6. Collapse duplicates when several PRs implement one user-visible change.

Pay special attention to removed or renamed public/protected members, signature
changes, and changed defaults. Report any previously undeclared breaking change
prominently.

## Step 5 - Determine dependency updates

Inspect both central versioning and the consumer POMs:

```powershell
git diff <boundary>..$analyzedBase -- eng/versioning/version_client.txt
git diff <boundary>..$analyzedBase -- 'sdk/storage/*/pom.xml'
```

`version_client.txt` entries use
`groupId:artifactId;dependency-version;current-version`; the two version fields
are not an automatic before/after pair. Derive the actual old and new consumed
versions from the boundary and base revisions of the consumer POM or other
source of truth. Report a dependency update only when a real consumer version
changed.

Use the module's existing wording, for example:

```markdown
#### Dependency Updates
- Upgraded `azure-storage-common` from `12.34.0` to version `12.35.0`.
```

## Step 6 - Reconcile the `Unreleased` sections

In report-only mode, prepare the proposed entries without editing files.

In update mode, refresh the local base and create the changelog branch before
editing. This ensures the branch is cut from the same fetched base that was
analyzed:

```powershell
git fetch <upstream-remote>
if ((git rev-parse $baseRef) -ne $analyzedBase) {
  throw "The base moved during analysis; repeat Steps 1-5 before editing."
}
git switch feature/storage/stg<NUMBER>base
git pull --ff-only <upstream-remote> feature/storage/stg<NUMBER>base
if ((git rev-parse HEAD) -ne $analyzedBase) {
  throw "The base moved during analysis; repeat Steps 1-5 before editing."
}
git switch -c stg<NUMBER>/changelog
```

If `stg<NUMBER>/changelog` already exists, inspect it instead of overwriting or
force-resetting it. Reuse it only when its history and worktree are understood.

Then update only each affected module's top
`## <version> (Unreleased)` section:

- Preserve the version and `(Unreleased)` marker.
- Preserve the module's established convention for empty sections.
- Keep `Features Added`, `Breaking Changes`, `Bugs Fixed`, and `Other Changes`
  in the module's existing order.
- Put `Dependency Updates` under `Other Changes` when needed.
- Preserve still-valid pre-existing entries, correct inaccurate ones, and
  remove stale or duplicate entries.
- Do not change any released section.

## Step 7 - Validate update mode

```powershell
git diff --check
git diff --stat -- '**/CHANGELOG.md'
```

Re-read every edited section against the PR list, module diffs, and dependency
diffs. Every confirmed shipped change must appear exactly once, and every new
bullet must have evidence in the merged cycle.

## Step 8 - Commit and merge update mode

After the Step 6 edits pass Step 7:

```powershell
git add <only the CHANGELOG.md files intentionally updated>
git commit -m "STG<NUMBER>: Consolidate changelog entries"
git push <upstream-remote> stg<NUMBER>/changelog
gh pr create --repo Azure/azure-sdk-for-java `
  --base feature/storage/stg<NUMBER>base `
  --head stg<NUMBER>/changelog `
  --title "STG<NUMBER>: Consolidate changelog entries" `
  --body-file <reviewed-template-body>
gh pr merge <CHANGELOG_PR> --repo Azure/azure-sdk-for-java --squash --delete-branch=false
git switch feature/storage/stg<NUMBER>base
git pull --ff-only <upstream-remote> feature/storage/stg<NUMBER>base
```

Do not run Step 8 in report-only mode. In update mode, stop at the user's
requested boundary; merge only after required checks, review, and authorization.

## Completion report

Report:

1. STG number, base branch, analyzed base SHA, and boundary commit.
2. Merged and still-open STG PRs found.
3. Affected modules and reconciled entries by section.
4. Any breaking change found.
5. Dependency updates with before/after evidence.
6. Existing `Unreleased` text that was preserved, corrected, or dropped.
7. In update mode, the branch, PR number, and merge status.
8. Anything that could not be classified confidently.
