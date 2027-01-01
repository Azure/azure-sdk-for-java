---
name: azure-storage-parity-knowledge
description: 'Track corrections during Storage parity and PR feedback; evaluate reusable lessons after verification; propose versioned skill changes for team review.'
metadata:
  version: "1.2.0"
---

# Storage correction retrospective

## During work

Start or resume a private session log keyed by feature or PR. Record the
name and `metadata.version` of each skill when used. Keep the original
version on older entries; mark unknown attribution rather than guessing.

When an engineer or reviewer corrects agent work, record the original action,
correction, known rationale, owning skill/version and evidence (behavior ID,
symbol, test or review thread). Distinguish verification findings from human
corrections. Summarize without transcripts, identities, secrets or raw logs.
Update the same entry on retries; keep distinct occurrences of repeated mistakes.

## After verification

For each repeated correction, first ask whether the
[verification engine](../azure-storage-verification/SKILL.md) can detect it
from independent evidence. If so, propose a rule with a failing Pester
fixture and a passing control. Keep judgment calls in independent review.

Before handoff, including failure or blockage, reconcile the log with available
conversation, review and verification evidence. Group by owner and underlying
rule. Check current skills, references and scripts before proposing changes.

- Exclude personal preferences, scope changes and feature-only exceptions.
- If clear guidance was missed, consider a check or stronger completion
  criterion instead of repeating it. If already enforced, propose nothing.
- For missing or incorrect guidance, cite supporting Java code, tests or
  contract evidence and state applicability and exceptions. Defer uncertain
  lessons. Propose a new skill only for a distinct, repeatable workflow.

## Shape each proposal

Keep routing, prerequisites and approval gates in the owning `SKILL.md`.
Put resumable steps in `phases/`, reusable examples in `references/` and
mechanical checks in `scripts/` with tests. Link new material from its owner.
For a new skill, add a sibling directory and a task link in the Storage index.

For each actionable correction, propose a [regression case](../README.md#evaluating-skills)
in the owner's `evals/`: give a synthetic prompt, expected decision, forbidden
action and contrasting case. For misrouting, pair required and disallowed
invocations. Reuse existing cases where possible. Distinguish proposed
checks from executed results.

## Done signal

Include in chat: `Knowledge: <human corrections> corrections; <unique proposals>
proposals; <deferred> deferred`. Report zero explicitly. If history is
incomplete, mark the result partial and identify missing evidence.
For each proposal give the owning path, concrete change, evidence, verification
plan and [version bump](../README.md#skill-versions). Refresh after repairs
without duplicating proposals. Keep the build outcome separate.

Stop at proposals. Never add session records or skill edits to the feature PR.
Only with separate authorization, prepare a skill-only PR against the verified
Java base (normally `feature/storage/stg<NUMBER>base`). Recheck the base for
duplicates and version changes first. Follow [execution boundaries](../README.md#execution-boundaries);
never infer permission to merge.
