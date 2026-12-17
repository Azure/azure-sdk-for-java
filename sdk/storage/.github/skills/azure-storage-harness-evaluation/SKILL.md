---
name: azure-storage-harness-evaluation
description: 'Compare Storage skill changes on an unbuilt Java feature; run isolated blind A/B implementations; collect independent engineer and model reviews; produce an after-action report. Not for SDK performance benchmarks or ordinary PR reviews.'
metadata:
  version: "1.1.0"
---

# Blind Storage harness evaluation

Use [execution boundaries](../README.md#execution-boundaries). This is a
separate local experiment, not part of the feature diff or a release gate.
Never publish candidates or change shared skills as part of a trial.

1. **At feature start**, [freeze the skills in use](phases/prepare.md#baseline).
   Resume from that checkpoint, never from a newly inferred baseline.
2. **At feature close**, after knowledge capture, [prepare the comparison](phases/prepare.md#eligibility).
   Check once per completed feature even without an explicit request. If
   ineligible, report `skipped` or `deferred` and why. Never substitute the
   feature just completed.
3. **Before spending compute**, present the held-out feature, scope, common
   inputs, two parallel makers, independent judge, limits and estimated cost
   if known. Obtain approval unless already authorized for this exact run.
   On cancellation, stop. Evaluation workers must not start another trial.
4. **Run and pause** using the [blind protocol](phases/blind-review.md).
   Save the judge's assessment privately before presenting the two local
   drafts. Stop at `awaiting engineer`; never infer a human verdict from
   silence or reveal results to prompt a choice.
5. **After the engineer records a verdict**, reveal the mapping and complete
   the [after-action report](templates/after-action.md). Return the local
   report and recommendations, not an automatic promotion or merge.

Keep the run ID, current state and private evidence outside Git. On resume,
verify the frozen inputs and candidate hashes, then continue at the first
unfinished step. Never reroll the labels or repeat completed sessions.
