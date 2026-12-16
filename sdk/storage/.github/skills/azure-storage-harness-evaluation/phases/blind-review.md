# Run the comparison

## Isolation and assignment

Use two clean disposable checkouts of the pinned Java SHA outside the
developer's checkout. Give each a separate writable build cache, temporary
directory and output directory. Use equivalent preloaded dependencies.
Do not share working files, conversation history, personal skills, prior
solutions, reviewer feedback or writable state.

Randomly permute the two snapshots once in a private runner. Save the key
separately from reviewer artifacts. Never print it, use revealing branch
names, or expose it through tool arguments, progress messages or logs.
Stage each snapshot under the same neutral relative paths in its checkout,
replacing rather than merging skill trees. Verify identical non-skill inputs.
If the host cannot isolate sessions or hide the assignment from the engineer
and judge, defer rather than claim a blind comparison.

Launch two fresh maker sessions **together** with identical prompts and
relative paths. Provide each only its assigned guidance and common inputs.
Mark both as evaluation workers: no nested trials, remote writes, live
resources, commits, access to the other candidate or engineer coaching.
Stop at the common budget. Record failures; never selectively rerun a loser.
If evidence or instructions change, invalidate the pair and start a new
approved trial instead of correcting just one side.

## Review without revealing the assignment

1. Freeze both outputs, run the same independent focused checks and retain
   exact results. Export complete local diffs against the common base,
   including intended new files, excluding only injected guidance and
   run artifacts. Verify each patch reconstructs its candidate. Flag maker
   edits to guidance as contamination, not as an exclusion.
2. Prepare equivalent local draft PR views labeled **A** and **B** with the
   repository template, task, description, full diff, verification evidence
   and limitations. Strip identity, timings, skill metadata, paths revealing
   assignment and author commentary from presentation, not source code.
   Check for leaks before sharing. If blinding breaks, mark the trial invalid.
3. Give a fresh read-only judge only the blinded material, common source
   evidence and [rubric](../templates/after-action.md). Assess each against
   requirements before comparing outcomes. Seal the assessment privately;
   the visible response must not contain scores, preference or findings.
4. Give the engineer the same material and rubric, without the judge's
   response. Ask for **A, B, tie, neither or insufficient evidence** and the
   reasons, including correctness gaps and draft accuracy. Wait. Record
   their assessment verbatim in private review state before revealing either
   the mapping or judge's assessment. Never silently replace a lost key.
