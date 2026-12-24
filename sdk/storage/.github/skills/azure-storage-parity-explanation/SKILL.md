---
name: azure-storage-parity-explanation
metadata:
  version: "1.1.0"
description: 'Explain a Storage feature-parity change and its engineering decisions for human review. Use at implementation checkpoints or final handoff to describe what changed, why, how it maps to .NET, intentional Java differences, and remaining verification gaps.'
---

# Explain the change and decisions

Read the [execution boundaries](../README.md#execution-boundaries).
Produce a reviewer guide, not a transcript, generic file list, or an approval.
Use this before human review of a stage and refresh it for the final candidate.

## Steps

1. Identify the source PR/head, spec revision, and exact Java candidate.
   Read the actual committed, staged, unstaged, and intended untracked changes
   relevant to the checkpoint. Reuse source/test catalogs as indexes, but
   confirm statements against code and recorded evidence.

2. Lead with the customer-visible capability or corrected behavior. Trace it
   from the public Java API through sync/async production paths to the wire
   contract and observable result. Separate spec/configuration/generated
   changes, handwritten behavior, tests, and recording pointers.

3. Explain material engineering decisions with concise technical reasons and
   source or Java precedent references:

   - Why the chosen Java API and implementation fit existing package conventions.
   - How each source behavior is preserved, including defaults and failures.
   - Which differences from .NET are intentional and why they preserve semantics.
   - Which alternatives were actually considered and rejected, when material.

   Use decisions recorded during implementation. Do not invent author intent,
   an alternatives discussion, or a version restriction after the fact. Mark
   unresolved decisions as unresolved. Explain unchanged behavior where it
   prevents a likely misunderstanding.

4. Tie verification claims to exact selectors/commands and observed outcomes,
   including test counts, skips, generated drift, and recording/playback state.
   Distinguish implementation evidence from pending service verification.
   State review findings and remaining blockers; do not hide them behind a
   successful build or call a local recording a published asset.

5. Present only the detail needed for the requested checkpoint:

   - Outcome and scope, with source and Java candidate references.
   - A short behavior-to-Java mapping, using symbols/paths rather than every file.
   - Material decisions and intentional differences.
   - In the final handoff, show the [review results](../azure-storage-parity-review/SKILL.md#report-and-done-signal)
     next to the verdict: reviewer model/mode, direct .NET comparison, Java
     guideline citations, release target and unresolved differences.
   - Verification evidence and unresolved work.

   Link existing catalogs or reports rather than duplicating them. Keep this in
   chat or the session store unless a repository document was requested.
   Draft or edit a PR body only when authorized, after reading its template.

## Done signal

A reviewer can locate the implementation, understand its decisions, distinguish
parity from intentional adaptation, and see exactly what remains unverified.
The explanation identifies the candidate it describes and is refreshed after
material fixes. It does not replace the
[independent parity review](../azure-storage-parity-review/SKILL.md) or grant
permission to commit, push, open a PR, or merge.
