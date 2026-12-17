# Prepare a matched pair

## Baseline

At the start of a real port, save a private snapshot of `sdk/storage/.github/skills`
and applicable package skill trees, including their indexes, scripts, assets
and references. Use the checked-out contents, not just the branch name.
Record the repository SHA, skill versions and a sorted manifest of relative
paths and SHA-256 content hashes. A clean, tracked tree can be pinned by Git
tree ID; preserve intentional local inputs separately. Never sweep unrelated
untracked files, secrets or session output into the snapshot.

## Eligibility

1. Duplicate the starting snapshot privately. Apply only the concrete skill
   changes from this feature's retrospective to the duplicate, including
   proposed version bumps. Do not edit the feature checkout. If changes
   are already implemented, use their reviewed delta instead. Verify the
   resulting manifest and retain the diff. No substantive change (including
   version-only edits) means `skipped`. If only an idea exists, defer until
   there is a reproducible change. Never guess a missing starting snapshot.
2. Select a **different** upcoming Storage feature from the team's backlog
   that exercises the changed guidance. Verify its Java implementation is
   absent from the target revision and check existing work/PRs and prior
   trials for overlap. Record why it qualifies. If uncertain, ask for an
   eligible feature or defer. Do not give either maker a prior Java solution.
3. Freeze one task brief, Java base SHA and release target, service version,
   spec and peer evidence, complete pinned .NET diff, file list and tests.
   Follow [source analysis](../../azure-storage-net-pr-analysis/SKILL.md).
   Confirm **both** environments can read the same evidence before launch.
   If the feature needs package guidance not captured at start, supply the
   same pinned package guidance to both sides and record it as a constant.
4. Predeclare expected behaviors, required checks, time and tool limits,
   and the [rubric](../templates/after-action.md). Keep independent acceptance
   checks separate from maker-authored tests. In offline trials, require
   both makers to implement applicable service tests without executing them
   live or recording. Score missing tests separately from execution limits.
   Require real fixture decoding for each affected format.
   Use the same maker model,
   reasoning settings, JDK, Maven dependencies, permissions and budget.
   Defer rather than proceed with missing evidence or unequal access.

Record the comparison under the completed feature's checkpoint. A pending
case can resume when evidence or authorization becomes available. Do not
delay the original feature's handoff or count a deferral as a result.
