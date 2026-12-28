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
