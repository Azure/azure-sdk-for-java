---
name: azure-storage-stg-beta-release
metadata:
  version: "1.0.0"
description: Prepare and complete an Azure SDK for Java Storage STG beta/public-preview release after every feature branch has been merged into feature/storage/stg<number>base. Use when the user asks to cut, publish, or run the beta release for an STG number; merge an STG base branch into main; prepare Storage beta package versions; run the Storage release pipeline; or finish post-release verification and dependency-update cleanup.
allowed-tools:
  - Bash(git *)
  - Bash(gh *)
  - Bash(mvn *)
  - Bash(pwsh *)
  - Bash(python *)
  - Bash(node *)
  - Bash(az *)
  - Bash(curl *)
  - Bash(jar *)
  - Grep
  - Glob
  - Read
  - Edit
  - Write
---

# Azure Storage STG Beta Release Skill

Read the [execution boundaries](../README.md#execution-boundaries). This skill
describes the full release, but runs only the phases the user authorized.
Feature and Swagger PRs are intentionally held open during development under
the [STG-wide merge hold](../README.md#coordinated-release-merge-hold). Enter the
merge phases only after the release owner confirms readiness of the entire STG
and authorizes the coordinated integration plan; do not merge early to make
the prerequisites appear complete.

This skill owns the Java Storage release workflow that begins after all feature
PRs for an STG number have landed in:

```text
feature/storage/stg<NUMBER>base
```

It is state-aware and resumable. Before doing work, detect which release phases
are already complete and continue from the first incomplete phase. Do not redo a
merged PR, published package, or completed pipeline run just to make the workflow
look linear.

This skill does not implement STG features and does not recreate changelog
entries from feature diffs. That work belongs to:

- `azure-storage-stg-parity` for feature implementation
- `azure-storage-stg-changelog` for the final merged-diff changelog rollup

The process follows the STG base-to-main shape in
[Azure/azure-sdk-for-java#42084](https://github.com/Azure/azure-sdk-for-java/pull/42084),
the beta-to-beta release shape in
[Azure/azure-sdk-for-java#48576](https://github.com/Azure/azure-sdk-for-java/pull/48576),
and the generated post-release version PR shape in
[Azure/azure-sdk-for-java#42448](https://github.com/Azure/azure-sdk-for-java/pull/42448).

## Human approval gates

Automate preparation and verification, but stop at these irreversible or
organizational approval points:

1. **Architecture/API approval** - do not merge the STG base branch into `main`
   until the required API reviews and architecture-board feedback are complete.
2. **Release version map** - calculate and verify candidate package versions,
   then get confirmation before writing them. Storage versioning has exceptions,
   so never infer a release map silently.
3. **Release-prep merge and pipeline launch** - show the final package/version
   manifest before merging the release PR and starting the official pipeline,
   unless the user explicitly authorized both in the current request.
4. **Publish approval** - never approve the pipeline's Maven publication gate.
   The human release owner must review the artifacts and approve it.
5. **Release email** - draft the message and links, but do not send it unless the
   user explicitly asks after reviewing the draft.

If the user already supplied a specific approval in the current request, do not
ask for the same approval twice. Pipeline publication approval is always human.

## Required inputs

| Input | Example | How to get it |
|---|---|---|
| STG number | `105` | Ask if missing; never guess |
| Base branch | `feature/storage/stg105base` | Derive from the STG number |
| Service version | `2027-03-07` | Read from the merged version changes; ask if ambiguous |
| Release date | `2026-07-30` | Use the actual release day, not the preparation day |
| Upstream remote | `azure` | Remote for `Azure/azure-sdk-for-java` |
| Fork remote | `origin` | User-owned fork used for the release-prep branch |
| Architecture issue | GitHub issue URL | Ask only if APIView links must be posted there |
| Pipeline run ID | `1234567` | Discover after launch, or ask when the run was started manually |

Do not start release-date edits before the release day. The release date written
to every changelog must match the day the packages are intended to publish.

## Canonical release set

The current coordinated Storage beta release set is:

```text
com.azure:azure-storage-blob
com.azure:azure-storage-blob-batch
com.azure:azure-storage-blob-changefeed
com.azure:azure-storage-blob-cryptography
com.azure:azure-storage-blob-nio
com.azure:azure-storage-common
com.azure:azure-storage-file-datalake
com.azure:azure-storage-file-share
com.azure:azure-storage-internal-avro
com.azure:azure-storage-queue
```

Treat this as a baseline, not an excuse to ignore the current repository. Before
editing, compare it with:

- the Storage entries in `eng/versioning/version_client.txt`
- the artifacts offered by the current Storage release pipeline
- the most recent coordinated Storage beta release PR

If the repository or pipeline added or removed a releasable package, stop and
show the difference before changing the release set.

`azure-storage-internal-avro` has a `CHANGELOG.md` but normally no public README
dependency snippet. `azure-storage-blob-changefeed` and
`azure-storage-blob-nio` use long-running `12.0.0-beta.<N>` version lines and
must not be versioned with the same rule as the stable-track packages.

## Phase 0 - Detect current release state

First confirm the repository, remotes, worktree, and existing release objects:

```powershell
git remote -v
git status --short --branch
git fetch <upstream-remote> --prune
git fetch <fork-remote> --prune

gh pr list --repo Azure/azure-sdk-for-java `
  --state all `
  --search "head:feature/storage/stg<NUMBER>base base:main" `
  --json number,title,state,isDraft,mergedAt,headRefName,baseRefName,url

gh pr list --repo Azure/azure-sdk-for-java `
  --state all `
  --search "STG<NUMBER> Beta Release in:title" `
  --json number,title,state,isDraft,mergedAt,headRefName,baseRefName,url
```

Also check Maven Central for the candidate versions once they are known. Record
the state as one of:

1. base integration not ready
2. base-to-main PR open
3. base merged, release-prep PR missing
4. release-prep PR open
5. release-prep merged, pipeline not run
6. pipeline waiting for publish approval
7. packages published, post-release PR pending
8. release complete

If unrelated local changes exist, stop before switching branches or running a
version updater that may touch many files.

## Coordinated integration gate - before Phase 1

If intended feature or Swagger PRs are still open, first inventory their exact
release scope, dependency order, checks, and approvals. Present the integration
plan and obtain the release owner's confirmation that the entire STG is ready,
unless that authorization was already explicit in the current request.
Without it, leave the PRs open and report the release hold; do not merge them
just to satisfy Phase 1.

Only within the authorized window, carry out the approved integration plan.
After the coordinated Swagger changes reach `main`, update the SDK spec pins
and verify regeneration as part of the corresponding SDK changes. Then verify
the merged state and roll up changelogs below. Do not invent a dependency order
or bypass an outstanding review to force a partial release.

## Phase 1 - Close the STG integration branch

### 1.1 Verify every feature PR is merged

```powershell
gh pr list --repo Azure/azure-sdk-for-java `
  --base feature/storage/stg<NUMBER>base `
  --state all `
  --limit 100 `
  --json number,title,state,mergedAt,headRefName,url
```

If any intended STG feature PR is still open, stop. A beta release must not be
cut from a partial integration branch unless the user explicitly changes the
release scope.

### 1.2 Require the changelog rollup

Find the `stg<NUMBER>/changelog` PR into the base branch. If it is missing or not
merged, invoke and complete the `azure-storage-stg-changelog` skill. Do not
duplicate that skill's merged-diff analysis here.

After it merges:

```powershell
git switch feature/storage/stg<NUMBER>base
git pull --ff-only <upstream-remote> feature/storage/stg<NUMBER>base
```

Confirm that every module changed by the STG cycle has a reconciled top
`Unreleased` section. At this point, keep the sections unreleased and undated.

### 1.3 Identify the public API scope

Compare the base branch to its pre-feature boundary and list packages with
public Java changes:

```powershell
git diff --name-only <stg-boundary>..feature/storage/stg<NUMBER>base -- `
  "sdk/storage/*/src/main/java/**"
```

Record which packages need API review. A package with no public API change does
not need a manual APIView comparison, but still may be part of the coordinated
package release.

## Phase 2 - Base branch PR, API review, and live tests

### 2.1 Open or reuse the base-to-main PR

The head is the canonical upstream base branch, not a similarly named branch in
a personal fork:

```powershell
gh pr create --repo Azure/azure-sdk-for-java `
  --base main `
  --head feature/storage/stg<NUMBER>base `
  --title "Storage - STG<NUMBER> Features" `
  --body-file <reviewed-template-body>
```

If a PR already exists, reuse it instead of opening another.

### 2.2 Collect APIView links

Prefer API reviews generated automatically by the PR:

```powershell
gh api repos/Azure/azure-sdk-for-java/issues/<BASE_PR>/comments --paginate `
  --jq '.[] | select(.body | contains("API change check")) | .body'
```

Cross-check the generated package list against Phase 1.3. Post the resulting
APIView links to the architecture-board issue if one was provided.

If the PR does not generate a required review, use this manual fallback
for each package with public API changes:

1. Download the latest published `sources.jar` for the package from Maven
   Central.
2. Build the package on `feature/storage/stg<NUMBER>base`:
   ```powershell
   mvn clean install -f pom.xml -pl "com.azure:<ARTIFACT>" -am `
     "-Dgpg.skip=true" "-DskipTests=true" "-Dmaven.javadoc.skip=true"
   ```
3. In APIView, upload the published Maven sources as
   `STG<NUMBER> beta <package> maven sources`.
4. Add the locally built sources JAR as a revision named
   `STG<NUMBER> beta <package> local sources`.
5. Set the local revision to diff against the Maven revision, use Manual mode,
   enable "Show Only Diff", and post the review link to the architecture issue.

The upload and architecture review are human-facing web operations. Do not claim
they are complete merely because the JARs were built.

### 2.3 Run Storage live tests

Comment once on the base-to-main PR:

```powershell
gh pr comment <BASE_PR> --repo Azure/azure-sdk-for-java `
  --body "/azp run java - storage - tests"
```

Do not spam duplicate trigger comments. Check existing comments first.

Monitor normal checks and the requested live-test run:

```powershell
gh pr checks <BASE_PR> --repo Azure/azure-sdk-for-java --watch
```

### 2.4 Apply architecture feedback safely

If API review produces code changes, do not push them directly to the base
branch. Create a focused branch from the current base branch, for example:

```powershell
git switch feature/storage/stg<NUMBER>base
git switch -c stg<NUMBER>/archboard-feedback
git push <upstream-remote> stg<NUMBER>/archboard-feedback
```

Open and merge that branch back into the base branch. Refresh the base-to-main
PR, rerun affected checks/API reviews, and rerun the changelog skill if the
feedback changed user-visible behavior.

### 2.5 Merge the base branch

Do not merge until:

- all intended feature and changelog PRs are merged into the base branch
- required API reviews are approved
- architecture feedback is resolved
- normal CI and Storage live tests pass

Then merge without deleting the STG base branch:

```powershell
gh pr merge <BASE_PR> --repo Azure/azure-sdk-for-java `
  --squash --delete-branch=false
```

## Phase 3 - Prepare the beta release PR

### 3.1 Start only on release day

After the base PR is merged:

```powershell
git switch main
git pull --ff-only <upstream-remote> main
git switch -c storage/betaReleaseSTG<NUMBER>
```

The release-prep branch belongs on the user's fork, while the PR targets
`Azure/azure-sdk-for-java:main`.

### 3.2 Build and confirm the release version map

Read the current Storage lines:

```powershell
Select-String -Path eng/versioning/version_client.txt `
  -Pattern "^com\.azure:azure-storage-"
```

For each canonical release artifact, record:

| Artifact | Last published | Current development | Candidate release |
|---|---|---|---|
| `azure-storage-blob` | from Maven/version file | from column 3 | proposed target |

Use these rules only to propose candidates:

- Stable-track packages normally advance one minor from the current development
  line and reset to `-beta.1` for a new STG train. For example, a current
  development version of `12.34.0-beta.2` proposes `12.35.0-beta.1`, not
  `12.34.0-beta.1`.
- `azure-storage-blob-changefeed` and `azure-storage-blob-nio` normally release
  their current unshipped `12.0.0-beta.<N>` version; increment only if that exact
  version is already published.
- The post-release automation normally creates the next `-beta.2` development
  line. Do not accidentally publish that line as the next STG release merely
  because it is already present in `version_client.txt`.
- Keep column 2 (`dependency-version`) unchanged during beta release prep unless
  the current repository's release tooling or latest reference PR proves that a
  different update is required.

Verify every candidate is absent from Maven Central. Then show the complete map
and get human confirmation before editing.

### 3.3 Update versions with repository tooling

After the map is confirmed:

1. Change column 3 (`current-version`) for the release artifacts in
   `eng/versioning/version_client.txt`.
2. Run the repository updater with the exact release set:
   ```powershell
   python eng/versioning/update_versions.py `
     --library-list "com.azure:azure-storage-blob,com.azure:azure-storage-blob-batch,com.azure:azure-storage-blob-changefeed,com.azure:azure-storage-blob-cryptography,com.azure:azure-storage-blob-nio,com.azure:azure-storage-common,com.azure:azure-storage-file-datalake,com.azure:azure-storage-file-share,com.azure:azure-storage-internal-avro,com.azure:azure-storage-queue" `
     --include-perf-tests
   ```
3. Inspect every propagated POM, README, changelog header, perf/stress
   dependency, and `version_client.txt` change. Do not replace this script with
   a hand-written search/replace.

### 3.4 Finalize changelogs for publication

For every release artifact:

- Change the top header from `(Unreleased)` to `(<RELEASE_DATE>)`.
- Preserve the real feature/fix/breaking-change entries produced by the
  changelog skill.
- Add this bullet under `Features Added`, after other feature bullets:
  ```markdown
  - Added support for service version <SERVICE_VERSION>.
  ```
- Remove empty `Breaking Changes`, `Bugs Fixed`, and `Other Changes` sections,
  matching the package's existing released-entry style.
- Do not add a README for `azure-storage-internal-avro` if it does not already
  have one.

For every public package README, confirm the direct dependency snippet uses the
release version. The updater should make this change; manual correction is only
for a verified updater gap.

## Phase 4 - Validate and merge the release-prep PR

### 4.1 Validate the release diff

The release-prep PR should contain release metadata and propagated dependency
versions, not feature implementation changes:

```powershell
git diff --check
git diff --stat <upstream-remote>/main...HEAD
git diff --name-only <upstream-remote>/main...HEAD
```

Verify:

- every release artifact has the confirmed target version in its POM
- every public package README uses that version
- every changelog has the target version, release date, service-version bullet,
  and no empty release sections
- all intra-Storage dependencies point to either another artifact in this
  release set or an already published version
- no stale prior development version remains in changed Storage POMs
- no target version is already published
- rerunning `update_versions.py` produces no additional version changes

Compile the coordinated release set:

```powershell
mvn clean install -f pom.xml `
  -pl "com.azure:azure-storage-common,com.azure:azure-storage-internal-avro,com.azure:azure-storage-blob,com.azure:azure-storage-blob-batch,com.azure:azure-storage-blob-changefeed,com.azure:azure-storage-blob-cryptography,com.azure:azure-storage-blob-nio,com.azure:azure-storage-file-datalake,com.azure:azure-storage-file-share,com.azure:azure-storage-queue" `
  -am "-Dgpg.skip=true" "-DskipTests=true" "-Dmaven.javadoc.skip=true"
```

### 4.2 Commit, push, and open the PR

Stage only the verified release files:

```powershell
git diff --name-only <upstream-remote>/main...HEAD
git add -- <explicit-verified-file-1> <explicit-verified-file-2> ...
git diff --cached --check
git diff --cached --name-only
git commit -m "Prepare Storage STG<NUMBER> beta release"
git push <fork-remote> -u storage/betaReleaseSTG<NUMBER>

gh pr create --repo Azure/azure-sdk-for-java `
  --base main `
  --head <fork-owner>:storage/betaReleaseSTG<NUMBER> `
  --title "Storage - STG<NUMBER> Beta Release" `
  --body-file <reviewed-template-body>
```

Wait for checks and review. An APIView check should report no API changes because
this PR should only contain release metadata. If it reports new API changes,
stop and determine why feature code entered the release branch.

Before merging, present the final package/version/date/service-version manifest.
Merge only after the human gate described above is satisfied.

## Phase 5 - Run the official release pipeline

After the release-prep PR merges, update local `main` and confirm the exact merge
commit is present:

```powershell
git switch main
git pull --ff-only <upstream-remote> main
```

The official pipeline is:

```text
https://dev.azure.com/azure-sdk/internal/_build?definitionId=713
```

Run it from `main` and select the complete current Storage release set. If Azure
CLI can enumerate and reproduce every package selector exactly, it may launch
the run. Otherwise, use the pipeline UI. Never guess pipeline parameters or
start a partial release because a CLI parameter was unclear.

Monitor build, signing, and test stages. For a transient unrelated test failure,
use "Rerun failed jobs" only after inspecting the failing log. For deterministic
format, Javadoc, generated-code, dependency, or API-approval failures, fix the
root cause in a new PR and rerun the pipeline.

### Artifact sanity check

Before publication approval, verify:

- exactly the intended artifacts were produced
- each artifact filename and embedded POM uses the confirmed version
- source and Javadoc artifacts exist where expected
- every intra-release dependency points to a real package version in this run
  or an already published Maven version
- no artifact contains the prior STG beta/development version

Compare the manifest with Maven Central's latest published versions and with the
release-prep PR. Report the evidence to the user.

**Stop here. Never approve the publication gate.** The human release owner must
approve it in Azure DevOps.

## Phase 6 - Verify publication and close the release

After the user confirms approval:

1. Verify every package/version appears on Maven Central. Allow for bounded
   indexing delay, but do not report success from the pipeline status alone.
2. Produce the Maven link manifest:
   ```text
   https://central.sonatype.com/artifact/com.azure/<ARTIFACT>/<VERSION>
   ```
3. Draft the release email:
   - Subject: `Java SDK Release - STG <NUMBER> Public Preview Release`
   - State the service version and release date.
   - Include every Maven package link.
   - Use the current team-maintained recipient list from the release guidance or
     release owner; do not hardcode personal addresses into this skill.
4. Do not send the email without explicit approval.

### Review the generated version-increment PR

The release automation should open a PR titled like:

```text
Increment versions for storage releases
```

It advances the just-published versions to the next development versions and
updates dependent Storage POMs/changelog stubs. Find it with:

```powershell
gh pr list --repo Azure/azure-sdk-for-java `
  --state open `
  --author azure-sdk `
  --search "Increment versions for storage releases in:title" `
  --json number,title,headRefName,url,createdAt
```

Review the complete diff:

- published beta versions advance to the expected next development beta
- `version_client.txt`, POMs, and new `Unreleased` changelog sections agree
- dependency propagation is complete
- no unrelated service area changed

After checks pass, approve and merge it into `main`. This PR is not optional:
it leaves the repository ready for the next development cycle.

```powershell
gh pr merge <POST_RELEASE_PR> --repo Azure/azure-sdk-for-java --squash
```

## Common failures

### Transient live or release test failure

Inspect the failure first. Rerun failed jobs once when the failure is clearly
unrelated/flaky. Do not use repeated reruns to hide a deterministic regression.

### Spotless, Checkstyle, SpotBugs, or Javadoc failure

Use the failing job's exact module and message. Run the existing formatter or
targeted Maven check, commit the fix, and rerun. Do not skip the check in the
release pipeline.

### Generated-code verification failure

Regenerate from the configured Swagger/TypeSpec source. Never hand-edit generated
files to make the release pipeline green.

### API changes are not approved

Stop publication. Get the API review approved or remove the unintended API
change through a normal PR. A release deadline is not a reason to bypass API
approval.

### Candidate version already exists

Stop and recalculate the complete release map. Do not overwrite, reuse, or
partially advance a coordinated release version.

### Partial release set or missing dependency

Stop before publication approval. Add every required transitive Storage artifact
or point the dependency to an already published version, then rebuild the full
release.

## Completion report

Report:

1. STG number, service version, release date, base branch, and remotes used
2. changelog-rollup PR and base-to-main PR numbers and merge status
3. APIView links, architecture approval status, and live-test result
4. release-prep branch/PR and the confirmed package/version manifest
5. validation performed and any issue fixed
6. pipeline run URL/ID and artifact sanity-check result
7. publication approval status and Maven Central verification links
8. release-email draft/sent status
9. generated version-increment PR number and merge status
10. any incomplete gate; never label the release complete while one remains

The release is complete only when all intended packages are visible on Maven
Central and the generated post-release version-increment PR is merged.
