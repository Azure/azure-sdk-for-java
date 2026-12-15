# Storage PR feedback automation

The **Storage PR Feedback** Action collects review threads, review summaries, and PR
discussion comments, prepares fixes with Copilot CLI, and adds one feedback commit
directly to the original PR's **existing head branch**. It does not create another
branch or PR. Replies and resolutions require a separate explicit approval.

The same Python worker runs on a devbox. Neither option needs a container,
deployed service, or self-hosted Actions runner.
The [azure-storage-pr-feedback skill](../../.github/skills/azure-storage-pr-feedback/SKILL.md)
works directly in the current agent session. It does not invoke this helper or
its Actions workflows and does not require another Copilot process or a separate
Copilot token. The automation described in this guide is not an execution path
for that skill.

## Storage-only scope

Coding runs are manually started, never automatically started for all PRs.
The original PR must change `sdk/storage/`; other PRs are rejected before any
Copilot review request or code changes. On mixed-service PRs, inline threads
outside Storage are excluded and general comments are considered only for their
Storage content. Every generated file change is independently restricted to
`sdk/storage/`.

The worker, tests, and this guide live under `sdk/storage/tools/pr-feedback/`.
GitHub requires the two entry-point YAML files under `.github/workflows/`.
Their check triggers cover only this tool. Both coding runs and response
publication are manually triggered; normal PR activity cannot start either.

## Setup

Install these workflows on the default branch of the repository containing your
PR branches (normally your fork). An upstream PR is supported when its head
branch belongs to that repository.

Configure two Actions secrets:

| Secret | Purpose |
| --- | --- |
| `STORAGE_PR_FEEDBACK_GITHUB_TOKEN` | A GitHub user token authorized to read the original PR, commit to its head branch in your fork, request Copilot review, and reply/resolve on the original PR. The user must have the corresponding access, for example as the original PR author. |
| `COPILOT_GITHUB_TOKEN` | Copilot CLI authentication, using an eligible account and a token with **Copilot Requests** permission. Do not grant this token repository write access. |

Use your organization's approved token policy. A fine-grained token is restricted
to its resource owner; cross-owner fork/upstream operations may need a permitted
classic token or a different organization-approved credential. Merely granting a
token scopes does not give its owner additional repository permissions.

The workflows use ordinary GitHub-hosted runners and pinned Copilot CLI
`1.0.122`. This version pin applies only to Actions; local runs use the installed
Copilot CLI version. GitHub/Copilot remain remote services even when the worker runs locally.
Code sent to Copilot must be permitted by your organization's policies.

## Commit, review, and approve

1. In your fork's **Actions** tab, run **Storage PR Feedback** on its default branch.
   Supply the original PR URL. By default, the workflow requests Copilot review
   if that exact head revision has not already been reviewed, waits up to ten
   minutes, then imports the feedback. It also requests review after committing fixes.
   Disable that input to work only with existing feedback.
2. The workflow adds one commit directly to the original PR branch. Its run
   summary contains the commit link, batch/run ID, full review-head SHA, feedback
   links, and **Proposed responses** JSON. Review the commit in GitHub and add
   normal follow-up commits if it needs refinement.
3. Run **Publish Accepted Storage PR Feedback** manually. Supply the preparation
   run ID and the full branch-head SHA you reviewed, and enable **approve**.
   To revise replies, paste an edited response-plan JSON array into **responses_json**.
   `skip` publishes nothing; `clarify` and `decline` leave feedback open.
   Only `addressed` review threads may request resolution.
4. The publisher verifies the receipt, branch history, reviewed SHA, changed-file
   mappings, and current feedback before posting replies and resolving selected
   threads. It never merges the original PR into `main`.

**Starting a coding run authorizes committing before your review.** It does not
authorize posting responses. To reject a batch, leave publication unapproved
and revert its commit with a normal follow-up commit. History is never force-pushed.

The original PR's existing CI and your review remain responsible for validating
the SDK changes. The coding agent has file tools only and cannot run SDK commands;
the run summary explicitly records that those checks were not run automatically.
Generated-code changes, automation/instruction edits, symlink changes, and
ambiguous requests require manual handling rather than elevated agent permissions.

Each workflow run creates one batch and at most one feedback commit on the
existing branch. New commits or reviews do not automatically start another fix batch.
This tool requests Copilot review only for opted-in Storage PRs. GitHub's
[automatic review settings](https://docs.github.com/en/copilot/how-tos/copilot-on-github/set-up-copilot/configure-code-review)
are independent and may review non-Storage PRs; they are not required here.

## Publication safeguards and retries

The commit writer checks the original PR revision and uses a non-forced branch
update. Concurrent pushes are rejected rather than overwritten. Before responding,
the publisher checks that the batch commit remains on the original branch, the
branch head matches your explicit approval, and selected feedback has not changed.
Reverted changes cannot be reported as addressed. New replies on an imported
thread or edits to an imported comment require a new batch or skipping that item.
Unrelated new discussion comments are left for the next batch.

Publication uses an immutable artifact from the default-branch preparation
workflow, not instructions or executables from the PR branch. The coding
agent receives a source copy without Git metadata or GitHub write credentials.
Repository hooks, custom instructions, extensions, shell tools, and built-in MCP
servers are not enabled for that agent session. Trusted root, Storage service,
and package guidance are supplied as task context. These tool restrictions are
not a container or OS sandbox.

Each batch is limited to 100 feedback items, 50 changed files, 10 MiB per changed
file, a 60,000-byte response plan, and a 30 MiB bundle. Oversized or invalid output fails explicitly rather than
being truncated or partially published.

If publication fails partway through, rerun **Publish Accepted Storage PR Feedback**
manually with the preparation run ID and reviewed head SHA, explicitly approving
again. Response markers prevent duplicate replies,
and already-resolved threads remain resolved. Conflicting prior replies fail
explicitly. Run artifacts expire after 90 days; publish before expiration.
The commit receipt is retained even if its Copilot review request fails. Retry
the failed commit job, not the entire coding run: a restored receipt prevents a
duplicate commit or overwriting subsequent human commits.

A batch with no code changes creates no empty commit. Review its response plan
and use the same manual approval flow to publish replies. An empty feedback
batch creates no fix commit, reply, or resolution.

## Run on a devbox

Requirements: PowerShell 7+, Python 3.10+, Git, authenticated GitHub CLI, and any installed Copilot
CLI version. The helper uses `copilot` on `PATH`; no version match or downgrade is required.
Set `COPILOT_GITHUB_TOKEN` using your normal secret-management mechanism.
The worker's GitHub operations use `gh` authentication or `GH_TOKEN`.

If Copilot CLI is not installed:

```powershell
npm install --global @github/copilot
```

Run this command from the repository root in PowerShell, replacing the sample
repository and PR URL. Choose a new state directory outside your checkout, or
omit `-StateDirectory` to generate one automatically and print its location.

```powershell
.\sdk\storage\tools\pr-feedback\Invoke-StoragePRFeedback.ps1 `
    -PullRequestUrl https://github.com/UPSTREAM/REPO/pull/123 `
    -Repository OWNER/FORK `
    -StateDirectory D:\temp\feedback-123-1
```

Add `-Model <model-id>` to select a model, or `-SkipCopilotReview` to process only
existing feedback. The Action exposes the same optional **model** input.
When omitted, the worker uses Copilot CLI's default selection, not the model
from your chat or IDE.

The helper runs `collect`, `prepare`, and `commit` in sequence. It works from the
last pushed PR head, not uncommitted local changes. Your actual checkout is not
reset, modified, or pulled; fetch/pull the new commit when returning to local work.
The state's `worktree` is scratch output, not the branch to edit for follow-ups.

After reviewing the commit and response plan, publish explicitly:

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
and files array and `resolve: false`. Local batches do not produce Actions
artifacts, so publish them locally.
Local execution is explicitly invoked, not a background watcher.

## Worker checks

Run the focused, offline checks without GitHub writes or AI inference:

```powershell
python -m unittest discover -s .\sdk\storage\tools\pr-feedback\tests -p test_pr_feedback.py
```

The workflows use the same command on Linux. For SDK changes produced by a batch,
use the relevant commands in [Building the SDK](../../../../docs/contributor/building.md)
and record their actual outcomes before accepting.

References: [Copilot CLI in Actions](https://docs.github.com/en/copilot/how-tos/copilot-cli/automate-copilot-cli/automate-with-actions),
[programmatic CLI permissions](https://docs.github.com/en/copilot/reference/copilot-cli-reference/cli-programmatic-reference),
and [Copilot review API](https://docs.github.com/en/rest/pulls/copilot-code-review).
