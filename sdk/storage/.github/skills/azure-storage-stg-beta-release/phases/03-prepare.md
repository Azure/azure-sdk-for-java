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
