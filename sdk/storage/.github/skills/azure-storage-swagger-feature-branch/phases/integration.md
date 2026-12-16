### 3. Check or create the Swagger integration base (normal integration)

The base is `feature/storage/stg<N>base-swagger` in `Azure/azure-rest-api-specs` (e.g. `feature/storage/stg105base-swagger`).

```powershell
git ls-remote --exit-code --heads azure feature/storage/stg<N>base-swagger
```

- **Exists:** use `azure/feature/storage/stg<N>base-swagger`.
- **Missing:** this creates a shared branch on the upstream repo, so confirm with the user before pushing. Then:

  ```powershell
  git switch -c feature/storage/stg<N>base-swagger azure/main
  git push azure feature/storage/stg<N>base-swagger
  ```

  Pushing needs write access to `Azure/azure-rest-api-specs`. If the push is rejected, tell the user to ask a repo
  owner to create the branch, and stop.

### 4. Check that the new service version exists in the base (normal integration)

Determine whether changing the consumed spec API version is necessary at all.
An existing-contract correction, such as a missing optional request header,
does not require a new version merely because the STG has a newer release enum.
Use that existing version's handwritten file on the verified base when present,
and skip version-copy work.

```powershell
git cat-file -e azure/feature/storage/stg<N>base-swagger:<spec directory>/stable/<version>/<handwritten file>
```

If it's missing, prepare the copy through its own PR and keep that PR unmerged
during development. Do this once per affected package, as two separate
[reviewable step commits](../SKILL.md#reviewable-step-commits):

1. Create a package-specific preparation branch, such as
   `feature/storage/new<N>blobswagger` (Blob) or
   `feature/storage/new<N>fileswagger` (File Share), from
   `azure/feature/storage/stg<N>base-swagger`.
2. **Copy commit.** Copy the latest `stable/<previous version>/<handwritten file>`
   to `stable/<version>/<handwritten file>` byte for byte: no edits,
   reformatting, encoding, or line-ending changes. Before committing, confirm
   `git diff --no-index --exit-code <previous file> <new file>` exits `0`.
   Commit only that file, for example
   `Copy BlobStorage stable/<previous version>/blob.json to stable/<version> unchanged`.
3. **Version commit.** Change only the spots that identify the new version:
   - `info.version` in the new file. Search the new file for the previous
     version string and decide every other occurrence explicitly. Change only
     an occurrence that states the file's own API version, not a date in a
     description or example.
   - In the service `readme.md`, add a `### Tag: package-<yyyy-mm>` section
     whose `input-file` is `stable/<version>/<handwritten file>`, matching the
     existing tag sections. Change the default `tag:` only when it currently
     selects a handwritten tag. Leave a default that selects the
     TypeSpec-emitted contract (such as `package-<yyyy-mm>-tsp`) unchanged.

   Commit these together, for example
   `Set BlobStorage stable/<version> version identifiers and readme tag`.
4. Make no feature changes in this PR. Push to `origin` and open a PR into
   `feature/storage/stg<N>base-swagger` whose description lists both commits
   and how to verify each.
5. Never push the copy directly to the base or merge it merely to unblock a feature.
6. Record its published head as the development dependency. Once the entire STG
   is release-ready and integration is authorized, merge the preparation PR as
   part of that plan and refresh the integration branch.

Feature work may use the pinned, unmerged preparation ref. Record the intended
PR targets and dependency chain so the feature diff stays distinct from the
version copy. If the branch layout has not been agreed, resolve it rather than
requiring an early merge or duplicating the copy into each feature.

### 5. Create the feature branch (normal integration)

Name it `stg<N>/<feature-short-name>` and use the verified development base:
normally the STG Swagger base, or its declared unmerged preparation dependency.
Do not use an unrelated feature as the base. Keep the feature and preparation
changes separately reviewable:

When isolation was requested, use `git worktree add -b <feature-branch>
<feature-worktree> <verified-development-base>` instead of switching the
skills checkout or another task's checkout. The switch example below applies
only when no separate feature worktree is required.

```powershell
git fetch azure
git switch -c stg<N>/<feature-short-name> <verified-development-base>
```

Then report the branch name, its base, and the file to edit:
`<spec directory>/stable/<consumed-or-new-version>/<handwritten file>`.
