---
name: azure-storage-swagger-feature-branch
description: 'Sets up the azure-rest-api-specs branches for porting a Storage TypeSpec feature into the handwritten Swagger (Blob and File Share only): checks or creates the STG Swagger integration base branch, then creates the feature branch from it. Use when asked to start Swagger work for a Storage feature or STG.'
---

# Storage Swagger feature branch

Read the [execution boundaries](../README.md#execution-boundaries) before acting.
Publishing branches, opening PRs, and merging require authorization.

Packages that still generate from handwritten Swagger need the applicable
TypeSpec feature ported into that Swagger as well. Inspect the current Java
module's generation configuration before choosing this workflow.

## Scope

These packages use the following handwritten Swagger layout. Verify that the
current module still uses it before editing:

| Package | Spec directory | Handwritten file | Java Swagger README |
|---|---|---|---|
| Blob (`azure-storage-blob`) | `specification/storage/data-plane/BlobStorage` | `blob.json` | `sdk/storage/azure-storage-blob/swagger/README.md` |
| File Share (`azure-storage-file-share`) | `specification/storage/data-plane/FileStorage` | `file.json` | `sdk/storage/azure-storage-file-share/swagger/README.md` |

For another package, inspect its generation inputs instead of assuming it needs
the same Swagger work. A TypeSpec-generated module uses its configured TypeSpec
workflow rather than this handwritten-spec workflow.

## Inputs

Ask for anything missing, one question at a time:

1. **Package:** Blob or File Share. Ask only if it is not already clear.
2. **STG number,** e.g. `105`.
3. **New service version,** e.g. `2027-03-07`.
4. **Feature short name** for the branch, in kebab-case, e.g. `creation-time`.
5. **TypeSpec source of truth:** the TypeSpec PR number or branch for the feature. It's needed for the edits later,
   not for creating the branches.

## Workflow

### 1. Prepare the clone

- Use an `Azure/azure-rest-api-specs` clone, usually a sibling of the current repo. If there are several, ask which
  one to use.
- Check the remotes with `git remote -v`: `azure` must be `Azure/azure-rest-api-specs` and `origin` the user's fork.
  If the names differ, use the actual ones in every command below.
- Run `git status --short`. If the working tree is dirty, stop and ask; don't stash or discard anything.
- `git fetch azure`

### 2. Check or create the Swagger integration base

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

### 3. Check that the new service version exists in the base

```powershell
git cat-file -e azure/feature/storage/stg<N>base-swagger:<spec directory>/stable/<version>/<handwritten file>
```

If it's missing, the copy goes into the base through its own PR, which must be merged before any feature work so
that every feature starts from the same file and the copy is tracked. Do this once per package (Blob and File Share
each get their own copy PR):

1. Create `feature/storage/new<N>blobswagger` (Blob) or `feature/storage/new<N>fileswagger` (File Share) from
   `azure/feature/storage/stg<N>base-swagger`.
2. Copy the latest `stable/<previous version>/<handwritten file>` into `stable/<version>/`, unchanged except for
   `info.version`, which becomes the new version. No feature changes.
3. In the service `readme.md`, change the default `tag:` to `package-<yyyy-mm>` and add a `### Tag: package-<yyyy-mm>`
   section whose `input-file` is `stable/<version>/<handwritten file>`.
4. Commit, push to `origin`, and open a PR into `feature/storage/stg<N>base-swagger`.
5. Never push the copy directly to the base; it must arrive through the merged PR.
6. After the PR merges, `git fetch azure` and fast-forward the local `feature/storage/stg<N>base-swagger` branch (if
   it exists) to `azure/feature/storage/stg<N>base-swagger`, so local and remote match.

Until that PR has merged, don't create feature branches. Never branch a feature from the copy branch or put the copy
in a feature branch; tell the user the feature is blocked on the copy PR.

### 4. Create the feature branch

Name it `stg<N>/<feature-short-name>` and branch from the base itself, never from `main` or another feature branch.
Each feature gets its own independent PR whose diff contains only that feature:

```powershell
git fetch azure
git switch -c stg<N>/<feature-short-name> azure/feature/storage/stg<N>base-swagger
```

Then report the branch name, its base, and the file to edit:
`<spec directory>/stable/<new version>/<handwritten file>`.

## Making the feature changes (when asked)

- Compare the TypeSpec PR's `models.tsp`, `routes.tsp` and `client.tsp` changes (and its `generated_<service>.json`
  diff, if present) with the handwritten file, and make the equivalent change in the handwritten file's existing style:
  - New response header: add it under each relevant `responses.<status>.headers`.
  - New request header or query parameter: add it once under the root `parameters`, and `$ref` it from each operation.
    Match the wire name, location, required flag, type and `x-ms-client-name` to TypeSpec.
  - New operation: add the path and HTTP method under `x-ms-paths`.
  - New body property: add it to the existing model under `definitions`.
- Every `$ref` must resolve to a root `parameters` or `definitions` entry.
- Add new words to `specification/storage/cspell.yaml` if spell check flags them.
- To generate Java from it, point `input-file` in the package's Java Swagger README at the local file or the fork's raw
  GitHub URL, then run `autorest` from that package's `swagger` directory.
- Push to `origin`, then open the PR into the base:

  ```powershell
  gh pr create --repo Azure/azure-rest-api-specs --base feature/storage/stg<N>base-swagger --head <github-alias>:stg<N>/<feature-short-name>
  ```

## Rules

- The base holds one merged copy PR per package that copies the previous version's handwritten file to the new
  version. All features for that STG (across Blob, File Share, ...) build on that same starting point.
- One feature per branch and PR. Never combine the service-version copy with a feature.
- Never stack PRs. Every feature branch is created from `azure/feature/storage/stg<N>base-swagger`, so each PR is
  independent and its diff against the base shows only that feature.
- Feature PRs target the base branch, never `main`. The base goes to `main` in a separate PR
  once all features have merged.
- Edit only the new service version's handwritten file (`blob.json` / `file.json`), even when the TypeSpec `@added`
  version is older. Never edit `generated_blob.json` or `generated_file.json` (they come from TypeSpec), and don't
  edit older versions.
- Use `BlobStorage` / `FileStorage`, not the old `Microsoft.BlobStorage` / `Microsoft.FileStorage` directories.
- Before the Java release, the Java Swagger README must point at the file on `main`
  (`https://raw.githubusercontent.com/Azure/azure-rest-api-specs/refs/heads/main/...`), and rerunning `autorest` must
  produce no changes.
