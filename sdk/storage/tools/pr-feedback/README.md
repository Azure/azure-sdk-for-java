# Storage PR feedback helper

This local helper collects review threads, review summaries, and PR discussion
comments. It prepares fixes with Copilot CLI and adds one feedback commit
directly to the original PR's **existing head branch**. It does not create
another branch or PR. Replies and resolutions require a separate explicit approval.

It runs on a devbox only and needs no container, deployed service, or GitHub
Actions workflow; none is installed in this repository.
The [azure-storage-pr-feedback skill](../../.github/skills/azure-storage-pr-feedback/SKILL.md)
works directly in the current agent session. It does not invoke this helper
and does not require another Copilot process or a separate Copilot token.
This helper is not an execution path for that skill.

## Storage-only scope

Runs are explicitly invoked, never started automatically.
The original PR must change `sdk/storage/`; other PRs are rejected before any
Copilot review request or code changes. On mixed-service PRs, inline threads
outside Storage are excluded and general comments are considered only for their
Storage content. Every generated file change is independently restricted to
`sdk/storage/`.

GitHub and Copilot remain remote services even though the worker runs locally.
Code sent to Copilot must be permitted by your organization's policies.

## Requirements

PowerShell 7+, Python 3.10+, Git, authenticated GitHub CLI, and any installed
Copilot CLI version. The helper uses `copilot` on `PATH`; no version match or
downgrade is required. Set `COPILOT_GITHUB_TOKEN` using your normal
secret-management mechanism. The worker's GitHub operations use `gh`
authentication or `GH_TOKEN`; that account needs access to read the original PR,
commit to its head branch, request Copilot review, and reply/resolve on the PR.

If Copilot CLI is not installed:

```powershell
npm install --global @github/copilot
```

## Prepare and commit

Run this command from the repository root in PowerShell, replacing the sample
repository and PR URL. `-Repository` is the repository containing the PR's head
branch (normally your fork). Choose a new state directory outside your checkout,
or omit `-StateDirectory` to generate one automatically and print its location.

```powershell
.\sdk\storage\tools\pr-feedback\Invoke-StoragePRFeedback.ps1 `
    -PullRequestUrl https://github.com/UPSTREAM/REPO/pull/123 `
    -Repository OWNER/FORK `
    -StateDirectory D:\temp\feedback-123-1
```

By default, the helper requests Copilot review if that exact head revision has
not already been reviewed, waits up to ten minutes, then imports the feedback.
It also requests review after committing fixes. Add `-SkipCopilotReview` to
process only existing feedback, or `-Model <model-id>` to select a model. When
omitted, the worker uses Copilot CLI's default selection, not the model from
your chat or IDE.

The helper runs `collect`, `prepare`, and `commit` in sequence. It works from the
last pushed PR head, not uncommitted local changes. Your actual checkout is not
reset, modified, or pulled; fetch/pull the new commit when returning to local work.
The state's `worktree` is scratch output, not the branch to edit for follow-ups.

**Starting a run authorizes committing before your review.** It does not
authorize posting responses. Review the commit in GitHub and add normal
follow-up commits if it needs refinement. To reject a batch, leave publication
unapproved and revert its commit with a normal follow-up commit. History is
never force-pushed.

The original PR's existing CI and your review remain responsible for validating
the SDK changes. The coding agent has file tools only and cannot run SDK commands;
the summary explicitly records that those checks were not run automatically.
Generated-code changes, automation/instruction edits, symlink changes, and
ambiguous requests require manual handling rather than elevated agent permissions.

Each run creates one batch and at most one feedback commit on the existing
branch. This tool requests Copilot review only for opted-in Storage PRs. GitHub's
[automatic review settings](https://docs.github.com/en/copilot/how-tos/copilot-on-github/set-up-copilot/configure-code-review)
are independent and are not required here.

## Review and publish

After reviewing the commit and the response plan in the state directory's
`bundle.json`, publish explicitly:

```powershell
.\sdk\storage\tools\pr-feedback\Invoke-StoragePRFeedback.ps1 `
    -Publish -Approve `
    -Repository OWNER/FORK `
    -StateDirectory D:\temp\feedback-123-1 `
    -ApprovedHeadSha '<full-40-character-reviewed-head-sha>'
```

To revise replies, save an edited JSON array from `bundle.json`'s `responses`
property and pass `-ResponsesFile D:\temp\approved-responses.json`.
Every feedback item must remain represented. A skipped item has an empty reply
and files array and `resolve: false`. `clarify` and `decline` leave feedback
open; only `addressed` review threads may request resolution.

A batch with no code changes creates no empty commit; review its response plan
and publish replies the same way. An empty feedback batch creates no fix commit,
reply, or resolution.

## Safeguards

The commit writer checks the original PR revision and uses a non-forced branch
update. Concurrent pushes are rejected rather than overwritten. Before responding,
the publisher checks that the batch commit remains on the original branch, the
branch head matches your explicit approval, and selected feedback has not changed.
Reverted changes cannot be reported as addressed. New replies on an imported
thread or edits to an imported comment require a new batch or skipping that item.
Unrelated new discussion comments are left for the next batch.
It never merges the original PR.

The coding agent receives a source copy without Git metadata or GitHub write
credentials. Repository hooks, custom instructions, extensions, shell tools, and
built-in MCP servers are not enabled for that agent session. Trusted root,
Storage service, and package guidance are supplied as task context. These tool
restrictions are not a container or OS sandbox.

Each batch is limited to 100 feedback items, 50 changed files, 10 MiB per changed
file, a 60,000-byte response plan, and a 30 MiB bundle. Oversized or invalid
output fails explicitly rather than being truncated or partially published.

If publication fails partway through, rerun the publish command with the same
state directory and reviewed head SHA. Response markers prevent duplicate
replies, and already-resolved threads remain resolved. Conflicting prior replies
fail explicitly. The commit receipt in the state directory prevents a duplicate
commit or overwriting subsequent human commits when a run is retried.

## Worker checks

Run the focused, offline checks without GitHub writes or AI inference:

```powershell
python -m unittest discover -s .\sdk\storage\tools\pr-feedback\tests -p test_pr_feedback.py
```

For SDK changes produced by a batch, use the relevant commands in
[Building the SDK](../../../../docs/contributor/building.md) and record their
actual outcomes before accepting.

References: [programmatic CLI permissions](https://docs.github.com/en/copilot/reference/copilot-cli-reference/cli-programmatic-reference)
and [Copilot review API](https://docs.github.com/en/rest/pulls/copilot-code-review).
