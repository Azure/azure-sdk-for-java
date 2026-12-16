---
name: azure-storage-swagger-feature-branch
metadata:
  version: "1.0.1"
description: 'Sets up azure-rest-api-specs branches for Storage packages that consume handwritten Swagger, using the STG integration base normally or main for confirmed post-beta/pre-GA follow-ups. Use when asked to start Swagger work for a Storage feature or STG.'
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
| Data Lake (`azure-storage-file-datalake`), while its Java configuration consumes Swagger | `specification/storage/data-plane/DataLakeStorage` | `DataLakeStorage.json` | `sdk/storage/azure-storage-file-datalake/swagger/README.md` |

For another package, inspect its generation inputs instead of assuming it needs
the same Swagger work. A TypeSpec-generated module uses its configured TypeSpec
workflow rather than this handwritten-spec workflow.
The source .NET package can use TypeSpec while Java still consumes handwritten
Swagger. Data Lake may reference the legacy `Azure.Storage.Files.DataLake`
directory; verify the corresponding contract on the selected base rather than
treating a directory rename as a feature change.

## Inputs

Resolve these from source evidence and the module's actual generation inputs
first. Ask one question only for an unresolved requirement or conflict:

1. **Package:** the Java package that actually consumes handwritten Swagger.
2. **STG number,** e.g. `105`. Reuse the supplied or previously resolved value.
   If missing and a .NET PR is available, apply
   [PR-based STG resolution](../azure-storage-net-pr-analysis/SKILL.md#resolve-the-stg-number)
   before asking. Ask only if still missing or unclear.
3. **Target spec API version:** the actual consumed version, or a separately
   evidenced new version. Do not equate it with the STG release's latest enum.
4. **Feature short name** for the branch, in kebab-case, e.g. `creation-time`.
5. **TypeSpec source of truth:** the TypeSpec PR number or branch for the feature. It's needed for the edits later,
   not for creating the branches.
6. **Development base and PR dependencies:** if version preparation is unmerged,
   use the established dependency/target plan; ask if that plan is unknown.

## Workflow

1. [Prepare the clone and select the release route](phases/routing.md).
2. For normal integration only, [verify the base and version, then branch](phases/integration.md).
3. Stop at setup unless edits were requested. For either route, follow
   [feature edits](phases/feature-edits.md) and the commit rules below.

## Reviewable step commits

Handwritten Swagger diffs are large and repetitive, so the commit history is
the review aid. A reviewer or agent must be able to verify each step from its
own commit, without trusting the final diff or the tool that produced it.

- **One step per commit.** A commit contains exactly one step: a version copy,
  that copy's version identifiers and readme registration, or one feature step
  in one handwritten file. Never combine steps, and never publish a Swagger
  change as one opaque commit, including scripted output.
- **Self-describing messages.** The subject names the service, version, and
  step. A feature step's body names the TypeSpec source (PR, file, and model,
  alias, or route), the scope (a count plus the rule or list of affected
  operations or responses), any exclusions with reasons, and the verification
  performed.
- **Exact edits only.** Preserve the file's indentation, key order, encoding,
  line endings, and final newline, so a commit's diff contains only that step's
  lines. A script may make a step's edits: run it once per step, prove that a
  no-op read/write round trip is byte-identical before relying on a JSON
  serializer, and keep scripts in the session store, not the specs repository.
- **Verify each step before the next.** Confirm that `git show --stat HEAD`
  lists only the step's intended files, `git diff --check HEAD~1 HEAD` is
  clean, the file still parses as strict JSON (for example,
  `python -c "import json,sys; json.load(open(sys.argv[1], encoding='utf-8'))" <file>`),
  and every new `$ref` resolves.
- **Keep corrections with their step.** Before publishing, fold a fix into the
  commit it corrects with `git commit --fixup=<step-sha>`, then
  `git -c sequence.editor=: rebase -i --autosquash <development-base>`. After
  review starts, add follow-up commits instead of rewriting reviewed history.
- **Keep a ledger.** Record each commit's SHA, step, spec-readiness delta rows,
  and verification in the session store. List the commits in order, with how
  to verify each, in the PR description.

GitHub displays a copied file as entirely new. Verify a copy commit locally:
`git show --summary -C --find-copies-harder <sha>` must report the copy at
`(100%)`, and the commit must touch no other file.

## Rules

- When a new consumed version is required, prepare one version-copy PR per package. Features use
  that known foundation, which may remain unmerged until the release window.
- One feature per branch and PR. Never combine the service-version copy with a feature.
- Never combine a copy, version-identifier updates, and feature edits in one
  commit, and never publish handwritten Swagger as one opaque commit. Follow
  [reviewable step commits](#reviewable-step-commits).
- Never stack unrelated feature PRs. Explicit preparation dependencies are
  permitted and must be recorded. Confirmed post-beta/pre-GA branches use the
  verified specs `main` base.
- Normal feature PRs target the STG base, which later reaches `main` through its
  integration PR. Confirmed post-beta/pre-GA follow-ups target `main` directly.
- Edit only the selected spec version's handwritten file (`blob.json`,
  `file.json`, or `DataLakeStorage.json`), even when the TypeSpec `@added`
  version is older. Never edit TypeSpec-emitted `generated_*.json` files, and don't
  edit unrelated versions.
- Verify current `BlobStorage` / `FileStorage` / `DataLakeStorage` paths rather
  than introducing obsolete directory layouts.
- Keep feature PRs unmerged, even after validation, until the release owner
  authorizes integration of the entire STG.
- During that release integration, after the Swagger changes reach `main`, the Java Swagger README must point at the file on `main`
  (`https://raw.githubusercontent.com/Azure/azure-rest-api-specs/refs/heads/main/...`), and rerunning `autorest` must
  produce no changes.
