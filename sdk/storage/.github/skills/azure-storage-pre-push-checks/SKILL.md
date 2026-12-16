---
name: azure-storage-pre-push-checks
metadata:
  version: "1.0.0"
description: 'Validate the complete Storage PR before pushing, repair actionable failures, and rerun checks. Use before any push, including when no-verify bypasses a local hook. Covers every changed Storage package, not only the latest feature module.'
---

# Check the complete PR before pushing

A successful feature test or a quality check on one package is insufficient.
Earlier commits in the same PR may change other packages and test classes.
Read the [execution boundaries](../README.md#execution-boundaries).

## Steps

1. Resolve the authoritative PR repository and actual base revision. Fetch
   that revision if needed. Do not use the last commit, `HEAD^`, or the start
   of the current task as the quality-check boundary.

2. Finish the intended commits and preserve unrelated local work. Run the
   repository-owned PowerShell gate from the repository root:

   ```powershell
   pwsh -NoProfile -File sdk\storage\.github\skills\azure-storage-pre-push-checks\scripts\Invoke-StoragePrePushChecks.ps1 `
     -BaseRef <verified-pr-base> -OutputDirectory <session-quality-artifacts>
   ```

   If the harness is on a different revision, run its pinned script with
   `-RepositoryRoot <feature-worktree>`. The script never pushes or merges.
   `-PlanOnly` previews scope and commands; it is not successful validation.

3. Require both `Status: Passed` and `ReadyForPush: true` in `pre-push.json`,
   bound to the exact candidate `SourceCommit`. The gate:

   - Computes the complete merge-base-to-HEAD diff, including deletions/renames.
   - Selects every changed Storage package, including changes in earlier PR
     commits, and rejects unsupported cross-SDK/global scope.
   - Runs read-only Spotless checks first, failing before the expensive build.
   - Compiles with reactor dependencies for fresh SpotBugs bytecode, then
     explicitly checks SpotBugs and Checkstyle. It does not package or install.
   - Runs Javadoc generation and read-only snippet verification in separate
     stages, each with its own log and duration in the report. The Javadoc
     invocation also compiles with reactor dependencies: a prior Maven
     invocation's fresh classes do not prevent standalone Javadoc from
     resolving stale SDK artifacts in the local cache.
   - Uses two Maven reactor workers after formatting to overlap independent
     packages while preserving dependency ordering. Stages run sequentially;
     do not launch concurrent Maven builds writing into the same package.
   - Enables failure enforcement and disables only formatting **application**,
     not formatting checks. A check must not silently repair its own input.
   - Leaves API compatibility, tests, and coverage to CI.
   - Rejects dirty inputs, modified tracked/untracked output, or a changing HEAD.

4. On failure, **repair and recheck; do not end at the failure report**.
   The script is deliberately read-only; the harness owns diagnosis and edits.
   Inspect the failing stage's log, load applicable package guidance, and apply
   the smallest correction using the repair loop below.

5. Push only after the gate succeeds for the current HEAD. This requirement
   still applies when using `git push --no-verify`: local Git hooks are optional
   conveniences, not the repository's verification mechanism. Do not install
   or replace a contributor's hooks or Git configuration automatically.

## Required repair loop

| Failure | Harness action |
|---|---|
| Spotless | Apply the existing formatter to the full affected package list from the report, inspect its diff, then rerun the formatting check. Do not manually guess wrapping or stop after listing violations. |
| Checkstyle or SpotBugs | Diagnose the reported rule and make a targeted source correction. For behavioral changes, add or adjust focused tests and run the relevant selectors. Do not disable rules or introduce suppressions merely to make the gate pass. |
| Javadoc | Fix the invalid references, markup, or documentation in its owning source, then rerun Javadoc. Do not weaken doclint or failure settings. |
| Snippets | Correct the sample/source markers or regenerate the affected snippets with the repository's existing tooling, review the result, then rerun read-only verification. |
| Generated source | Fix the owning spec, configuration, or customization and regenerate; do not hand-edit generated output to hide the failure. |
| Environment, infrastructure, unsupported scope, or concurrent edits | Report the concrete blocker and required action. Do not guess credentials, change unrelated work, or substitute source edits for an infrastructure retry. |

For Spotless, use the modules recorded in `pre-push.json`, not just the module
currently being implemented:

```powershell
mvn -f sdk\storage\pom.xml -pl <comma-separated-report-modules> `
  spotless:apply -Dspotless.skip=false -Dspotless.apply.skip=false
```

After each repair, rerun the failed stage using its recorded arguments and
continue through the remaining stages. Allow at most three repair attempts
per stage; stop earlier if there is no progress or a decision requires approval.
Retain each attempt's logs and record the actual correction rather than
repeatedly running an unchanged failing command.

Review the repair diff and include it in a commit only when commits are
authorized. If the user requires review first, leave the repairs uncommitted
and run the recorded stage commands on that working tree. Report those as
working-tree checks, **not** a HEAD-bound pass or push readiness. Missing commit
permission is not a reason to leave a fixable formatting error untouched.

Once repairs are committed with authorization, rerun the **entire** gate for
the new HEAD. Only that fresh passing report can authorize an otherwise
approved push; passing a repaired stage alone is insufficient.

Never narrow scope to the last edited package, reuse an old result, or treat a
failed/skipped check as a pass. `NotApplicable` explicitly means no Storage SDK
checks ran; it does not validate PowerShell, Swagger, or other languages.

## Done signal

Record the base/merge-base/head, full package list, exact commands, exit codes,
repair attempts and corrections, unresolved blockers, and report path.
Source changes or new commits invalidate the result.
Feature tests, recording checks, applicable non-Java checks, and CI still apply;
this is not a claim that the entire CI matrix or live tests ran.
