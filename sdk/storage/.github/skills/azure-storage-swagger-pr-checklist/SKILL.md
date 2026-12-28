---
name: azure-storage-swagger-pr-checklist
metadata:
  version: "1.0.0"
description: 'Readiness checklist for Azure Storage handwritten Swagger PRs in Azure/azure-rest-api-specs (file layout, readme/Avocado, cspell, Protected Files, TypeSpec requirements, and approval). Use when asked to validate or prepare a Storage Swagger PR for review or merge.'
---

# Azure Storage Swagger PR checklist

Read the [execution boundaries](../README.md#execution-boundaries). Determine the
current approval authority from `Azure/azure-rest-api-specs` CODEOWNERS and its
contribution guidance, rather than relying on a particular person's past approval.
Branch setup and feature edits are covered by the
`azure-storage-swagger-feature-branch` skill; this skill covers validating the PR and getting it approved.

**Key principle:** a Swagger PR doesn't need every CI check to pass, but every remaining failure must be explicitly
accepted by someone authorized to approve it.

## Inputs

- **PR number** in `Azure/azure-rest-api-specs`. Ask if not given.
- **Local clone** of `azure-rest-api-specs` (usually a sibling of the current repo).
  If there are several, ask which one.
- **Source TypeSpec PR and pinned base/head**, not only the consuming .NET PR.

## Gather the facts first

```powershell
gh pr view <N> --repo Azure/azure-rest-api-specs --json title,baseRefName,headRefName,files,reviews,comments,url
gh pr checks <N> --repo Azure/azure-rest-api-specs
gh pr diff <N> --repo Azure/azure-rest-api-specs --name-only
```

If `gh` has several accounts and an Enterprise Managed User (EMU) account is active, switch to your public
GitHub account (`gh auth switch`) if the current account cannot access the public PR.
For a failing check, open its details link (or `gh run view --log-failed` for GitHub Actions) and read the actual errors
before deciding anything. Report findings per section below, marking each item pass / fail / needs approval / unknown.
Never mark an item as passing without evidence.
Passing this checklist means review readiness, not permission to merge early.
Apply the [coordinated STG release hold](../README.md#coordinated-release-merge-hold).

## 1. Swagger file structure

- [ ] Swagger JSON files are in the correct existing service directories.
- [ ] No new `Microsoft.*` directories were created unnecessarily (use `BlobStorage`, `FileStorage`, `QueueStorage`,
      `DataLakeStorage`, not the old `Microsoft.BlobStorage` etc.).
- [ ] The API version directory is correct (`stable/<api-version>/`, matching the STG service version and `info.version`).
- [ ] Blob, File, Queue, and any other affected services follow the expected structure.
- [ ] Check for repository restructuring since the feature branch was created: compare the PR's paths against
      `azure/main` (`git fetch azure; git ls-tree -d --name-only azure/main specification/storage/data-plane/`). If
      directories moved, the PR must follow the new layout.

**Example:** `specification/storage/data-plane/FileStorage/stable/{api-version}/file.json`

### TypeSpec-to-Swagger parity

- [ ] Every added, changed, or removed Swagger contract element is traced to the
      actual TypeSpec PR delta at the consumed API version.
- [ ] Wire names, operation/route, HTTP method, response, optionality, types,
      encoding, version applicability, and documentation agree.
- [ ] Any endpoint/overload representation or generator naming/encoding
      adaptation is explicitly explained rather than silently ignored.
- [ ] No unrelated Swagger changes were introduced and no in-scope source
      changes were omitted.
- [ ] Source PR status and immutable revisions are recorded; a closed/unmerged
      source PR is not treated as approved merely because validation passes.

Use the [spec-readiness audit](../azure-storage-spec-readiness/SKILL.md).
Header-presence checks and successful regeneration do not establish this parity.

### Reviewable step commits

- [ ] Each commit is one step, per
      [reviewable step commits](../azure-storage-swagger-feature-branch/SKILL.md#reviewable-step-commits).
      No commit mixes a copy, version identifiers, and feature edits, and no
      feature commit spans handwritten files.
- [ ] A version-copy commit is byte-identical:
      `git show --summary -C --find-copies-harder <sha>` reports the copy at
      `(100%)`, and the commit touches no other file.
- [ ] The following version commit changes only version identifiers and the
      readme tag registration.
- [ ] Each feature commit's diff contains only its step, and its message names
      the TypeSpec source, scope, and any exclusions.
- [ ] The PR description lists the commits in order with how to verify each.

Report a mixed or opaque commit as **fail**. The fix is to split it into steps,
not to explain it in a comment.

## 2. README and Avocado validation

- [ ] The appropriate `readme.md` files are updated: the `### Tag: package-<yyyy-mm>` section, and the default `tag:`
      only when it selects a handwritten tag rather than the TypeSpec-emitted contract.
- [ ] Every Swagger JSON file referenced by an `input-file` exists.
- [ ] README paths match the actual file locations (check each `input-file` with `Test-Path` relative to the readme).
- [ ] The **Avocado** CI check passes.
- [ ] Any `NO_JSON_FILE_FOUND` errors are resolved (usually a readme `input-file` pointing at a moved or missing file).

**Requirement:** Avocado must pass because it validates the references used for autogenerated REST API documentation.
Do not request an exception to this requirement.

## 3. Spellcheck (cspell)

- [ ] The **cspell** (spell check) CI check passes.
- [ ] Every unknown-word error was reviewed: fix real typos in the Swagger; only legitimate terms become exceptions.
- [ ] Legitimate Storage-specific terms are added to `specification/storage/cspell.yaml`.
- [ ] No new exceptions are added directly to `.vscode/cspell.json`.
- [ ] Existing Storage-specific exceptions in `.vscode/cspell.json` are migrated to `specification/storage/cspell.yaml`
      if necessary.

**Reference:** [Azure SDK spellcheck documentation](https://github.com/Azure/azure-sdk-tools/blob/main/doc/common/spellcheck.md#migrating-from-vscodecspelljson-to-sdkservicecspellyaml)

## 4. Protected files

- [ ] The **Protected Files** CI check passes.
- [ ] Check whether changes to protected configuration files (for example `.vscode/cspell.json`, repo-level config or
      pipeline files) triggered the failure: run `gh pr diff <N> --name-only` and look for anything outside
      `specification/storage/`.
- [ ] Protected-file issues are resolved (usually by reverting the change and moving it to the Storage-scoped file)
      before requesting final approval.

## 5. TypeSpec requirement

- [ ] Confirm that handwritten Swagger is still permitted for this Storage change.
- [ ] Identify the authorized reviewer under the target repository's current policy.
- [ ] Request an explicit waiver of the **TypeSpec Requirement** check on the PR.
- [ ] Document in the PR why Swagger is used instead of TypeSpec (for example: Blob and File Share still generate from
      handwritten Swagger, and the feature is being ported from the TypeSpec source of truth; link the TypeSpec PR).

Confirm that the repository's current exception process permits this PR; a past
exception is not authorization for a new one.

## 6. Other CI checks

- [ ] Review **lintdiff** results.
- [ ] Review **Model Validation** results.
- [ ] Investigate every other failing check and summarize its actual errors.
- [ ] Ask the authorized reviewer which failures can be waived.
- [ ] Do not assume previous waivers automatically apply.

Do not disable a check or modify its rules. An exception, if permitted by current
repository policy, needs explicit approval for this specific PR.

When drafting the waiver request, list each remaining failing check, what it reports, and why it's expected (for
example, pre-existing violations in the copied handwritten file rather than new ones introduced by the feature).

## 7. Final approval

- [ ] Avocado passes.
- [ ] cspell passes.
- [ ] Protected Files passes.
- [ ] Directory structure and API version are correct.
- [ ] TypeSpec-to-Swagger delta parity is verified with source evidence.
- [ ] Commits are reviewable steps, with no mixed or opaque commit.
- [ ] TypeSpec exception is approved.
- [ ] Remaining CI exceptions are explicitly approved.
- [ ] Authorized approval is received before merging.
- [ ] Before an actual merge, the release owner has confirmed the entire STG
      is ready for coordinated integration. Otherwise leave the PR open/held.

## Definition of ready to merge

The Swagger PR is ready for final approval when:

1. Required validation checks pass (Avocado, cspell, Protected Files).
2. Swagger files and README references are consistent.
3. Protected-file issues are resolved.
4. Any TypeSpec exception is explicitly authorized.
5. Remaining CI failures have documented approval from the authorized reviewer.

Even with all five satisfied, keep it unmerged until the coordinated STG
release integration is authorized, including post-beta/pre-GA PRs targeting
`main`. Do not describe an intentionally open development PR as a failed port.

## Rules

- Never merge, and never mark the PR ready, without explicit approval from the current authorized reviewers. Approval must be
  visible on the PR (review or comment), not inferred.
- Never post comments, request reviews, or push fixes to the PR without the user's go-ahead; draft them and show the
  user first.
- Avocado, cspell and Protected Files are expected to pass, not be waived.
- Don't silence cspell by adding real typos as exceptions, and don't add anything to `.vscode/cspell.json`.
- Finish with a short report: each section's status, the failing checks with their errors, and the exact approvals
  still needed.
