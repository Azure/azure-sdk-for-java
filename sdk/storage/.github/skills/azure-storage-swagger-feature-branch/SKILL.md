---
name: azure-storage-swagger-feature-branch
description: 'Sets up azure-rest-api-specs branches for Storage handwritten Swagger work (Blob and File Share only), using the STG integration base normally or main for confirmed post-beta/pre-GA follow-ups. Use when asked to start Swagger work for a Storage feature or STG.'
---

# Storage Swagger feature branch

Read the [execution boundaries](../README.md#execution-boundaries) before acting.
Publishing branches, opening PRs, and merging require authorization.
Swagger PRs stay unmerged under the
[coordinated release hold](../README.md#coordinated-release-merge-hold).
Do not merge them into the Swagger base or `main` until the entire STG is ready
for its coordinated release.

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
2. **STG number,** e.g. `105`. Reuse the supplied or previously resolved value.
   If missing and a .NET PR is available, apply
   [PR-based STG resolution](../azure-storage-net-pr-analysis/SKILL.md#resolve-the-stg-number)
   before asking. Ask only if still missing or unclear.
3. **Target service version:** the new version for normal integration, or the
   actual consumed version for a post-beta/pre-GA follow-up.
4. **Feature short name** for the branch, in kebab-case, e.g. `creation-time`.
5. **TypeSpec source of truth:** the TypeSpec PR number or branch for the feature. It's needed for the edits later,
   not for creating the branches.
6. **Development base and PR dependencies:** if version preparation is unmerged,
   use the established dependency/target plan; ask if that plan is unknown.

## Workflow

### 1. Prepare the clone

- Use an `Azure/azure-rest-api-specs` clone, usually a sibling of the current repo. If there are several, ask which
  one to use.
- Check the remotes with `git remote -v`: `azure` must be `Azure/azure-rest-api-specs` and `origin` the user's fork.
  If the names differ, use the actual ones in every command below.
- Run `git status --short`. If the working tree is dirty, stop and ask; don't stash or discard anything.
- `git fetch azure`

### 2. Select the release-phase route

Use [release-phase routing](../README.md#release-phase-routing).
The normal STG integration workflow is in steps 3-5 below.

For an explicitly confirmed **post-beta/pre-GA follow-up**, when the STG code
has landed on Java `main`:

1. Read the Java module's current generation input and verify its version file
   on specs `main`. Do not guess the version from the STG number.
2. If that file exists on specs `main`, create `stg<N>/<feature-short-name>` from
   `azure/main` and target the Swagger PR at `main`. Edit that existing version
   file; no new-version copy into the old STG base is required.
3. Skip steps 3-5 and proceed to feature edits. If the consumed version is not
   on specs `main`, identify its actual pending integration prerequisite rather
   than silently changing the generation input or using the old base.

This exception changes branch routing, not readiness or approval requirements.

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

```powershell
git cat-file -e azure/feature/storage/stg<N>base-swagger:<spec directory>/stable/<version>/<handwritten file>
```

If it's missing, prepare the copy through its own PR and keep that PR unmerged
during development. Do this once per package (Blob and File Share each get
their own copy PR):

1. Create `feature/storage/new<N>blobswagger` (Blob) or `feature/storage/new<N>fileswagger` (File Share) from
   `azure/feature/storage/stg<N>base-swagger`.
2. Copy the latest `stable/<previous version>/<handwritten file>` into `stable/<version>/`, unchanged except for
   `info.version`, which becomes the new version. No feature changes.
3. In the service `readme.md`, change the default `tag:` to `package-<yyyy-mm>` and add a `### Tag: package-<yyyy-mm>`
   section whose `input-file` is `stable/<version>/<handwritten file>`.
4. Commit, push to `origin`, and open a PR into `feature/storage/stg<N>base-swagger`.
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

```powershell
git fetch azure
git switch -c stg<N>/<feature-short-name> <verified-development-base>
```

Then report the branch name, its base, and the file to edit:
`<spec directory>/stable/<new version>/<handwritten file>`.

## Making the feature changes (when asked)

- Identify the actual TypeSpec PR and pin its base/head before editing. Compare
  the whole manual Swagger feature diff with that source delta, using the
  consumed version's emitted contract where available. Follow the
  [spec-readiness audit](../azure-storage-spec-readiness/SKILL.md) and record
  evidence for every changed Swagger element, including naming/encoding
  translations. A .NET SDK diff alone is not sufficient.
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
- Push to `origin`, then open the PR into the verified Swagger target: the STG
  integration base normally, or `main` for the confirmed post-beta/pre-GA route:

  ```powershell
  gh pr create --repo Azure/azure-rest-api-specs --base <swagger-target> --head <github-alias>:stg<N>/<feature-short-name>
  ```

## Rules

- In normal integration, prepare one version-copy PR per package. Features use
  that known foundation, which may remain unmerged until the release window.
- One feature per branch and PR. Never combine the service-version copy with a feature.
- Never stack unrelated feature PRs. Explicit preparation dependencies are
  permitted and must be recorded. Confirmed post-beta/pre-GA branches use the
  verified specs `main` base.
- Normal feature PRs target the STG base, which later reaches `main` through its
  integration PR. Confirmed post-beta/pre-GA follow-ups target `main` directly.
- Edit only the selected service version's handwritten file (`blob.json` / `file.json`), even when the TypeSpec `@added`
  version is older. Never edit `generated_blob.json` or `generated_file.json` (they come from TypeSpec), and don't
  edit unrelated versions.
- Use `BlobStorage` / `FileStorage`, not the old `Microsoft.BlobStorage` / `Microsoft.FileStorage` directories.
- Keep feature PRs unmerged, even after validation, until the release owner
  authorizes integration of the entire STG.
- During that release integration, after the Swagger changes reach `main`, the Java Swagger README must point at the file on `main`
  (`https://raw.githubusercontent.com/Azure/azure-rest-api-specs/refs/heads/main/...`), and rerunning `autorest` must
  produce no changes.
