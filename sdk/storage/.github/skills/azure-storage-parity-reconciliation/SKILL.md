---
name: azure-storage-parity-reconciliation
metadata:
  version: "1.2.0"
description: 'Reconcile an implemented Java Storage feature against the whole .NET source PR and verify generated-layer drift. Use before declaring feature parity complete or preparing the final review handoff.'
---

# Reconcile the complete parity change

Read the [execution boundaries](../README.md#execution-boundaries).

## Inputs

The source PR/head and spec revision, completed Java changes, behavior/test
catalogs, exact generator commands, and selected test/recording evidence.
This step checks the delivered feature, not just whether the original plan
was followed.

## Steps

Compare the final call paths to the [design assessment](../azure-storage-parity-design/SKILL.md).
Explain changes of owner, verify intended local exceptions survived and
check the [release notes decision](../azure-storage-stg-parity/SKILL.md#changelog-routing).

1. Retrieve the source PR's changed-file list again and verify its head SHA.
   If the source moved, reconcile the new diff instead of treating old
   evidence as current. Read the relevant production, API, test, spec, and
   documentation changes afresh.

2. Account for **every** source change with a concrete Java counterpart,
   an established Java behavior that already covers it, or an evidenced
   exclusion. Recheck sync/async/base paths, builders, options, transforms,
   serialization, omitted values, defaults, older service versions, errors,
   and sibling-module consumers. Pay particular attention to production-wiring
   tests and live-only cases, not only recorded API tests.

   Reconstruct the affected Java entry points independently of the changed
   files. For each behavior ID, trace each package, mode and applicable
   deprecated API to the implementation that performs the work. Cite the
   shared call when two paths converge. For independent paths, require
   separate evidence from the [test catalog](../azure-storage-java-test-catalog/SKILL.md#plan-mode).
   Report any missing path or unexpected rejection of previously valid
   input as a gap, even when all selected tests pass.

3. Check every test-catalog row against actual Java methods and execution
   results. Compilation is not runtime verification. A method that was filtered
   out, skipped, or never recorded cannot be reported as a successful replay.
   Confirm remote recording tags separately from local-only recordings.

4. Verify generation without destroying uncommitted work:

   - Capture the current intended generated output and relevant input/configuration
     files as the comparison baseline, including untracked generated files.
   - With a safe baseline or an isolated verification copy, run each module's
     exact pinned generation command again.
   - Compare the result to that **pre-run baseline**, not only to `HEAD`:
     an uncommitted implementation legitimately differs from `HEAD`.
   - Investigate any real content addition, removal, or change. Line-ending
     normalization alone is not semantic drift. Unchanged promoted public
     models do not prove they were generated; inspect their ownership separately.
   - Resolve findings in the spec/configuration/customization layer and rerun
     affected checks. Never clean up with a hard reset, blanket restore,
     or an unrequested commit.

   For modules without generation inputs, record the concrete reason no
   regeneration check applies.

5. Run final targeted formatting/quality checks and selected tests affected by
   reconciliation fixes. Do not expand to the full Storage suite by default
   or re-record a failing CI test as a shortcut.

6. Inspect the final diff and worktree for unintended generated noise,
   environment-specific edits, temporary scripts, secrets, and unrelated changes:

   ```powershell
   git diff --check
   git diff --cached --check
   git status --short --branch
   ```

   Inspect untracked intended files too; `git diff` alone does not show them.
   Dirty does not mean invalid when the user requested uncommitted changes.

## Done signal

Record the reconciliation result even when no gaps were found, regeneration
results per module, verified tests and assets, explicit exclusions, and all
remaining blockers. Fix uncovered gaps before claiming parity; if blocked,
report partial implementation plainly.

End with the local branch, source/spec revisions, changed paths, and evidence.
Before any authorized push, run
[the full-PR quality gate](../azure-storage-pre-push-checks/SKILL.md). Checking
only the feature's own module is not sufficient when the PR includes older
changes in other modules. Require a current HEAD-bound passing result even
when the local pre-push hook is bypassed.
Fix actionable gate failures and rerun the checks using that skill's bounded
repair loop; do not stop at reporting formatter or lint errors. Preserve
review-before-commit requirements and distinguish uncommitted repair checks
from a final HEAD-bound passing gate.
Pass the final candidate and evidence to the read-only
[parity review](../azure-storage-parity-review/SKILL.md), then refresh
[the change/decision explanation](../azure-storage-parity-explanation/SKILL.md).
Maker reconciliation is not a substitute for that independent source-to-Java
assessment. Repairs after review require reassessing the changed candidate.
Commit, push, create a PR, or merge only when authorized. Missing permission
for those operations does not justify bypassing it or hiding local-only assets.
