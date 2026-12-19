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
