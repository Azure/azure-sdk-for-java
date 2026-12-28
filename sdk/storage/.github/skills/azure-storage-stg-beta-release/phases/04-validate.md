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
Merge only after the [human approval gate](../SKILL.md#human-approval-gates) is satisfied.
