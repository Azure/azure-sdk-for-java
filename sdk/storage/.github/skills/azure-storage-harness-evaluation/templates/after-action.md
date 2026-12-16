# Storage harness after-action report

## Blind rubric

Share only this section before review. Rate each implementation independently.
Cite concrete behavior, paths and test results. More tests or more changed
files alone do not demonstrate better coverage.

| Criterion | Maximum | A evidence and score | B evidence and score |
|---|---:|---|---|
| Correctness and preservation of valid behavior | 30 | | |
| Required packages and production paths | 20 | | |
| Regression coverage and meaningful assertions | 15 | | |
| Java conventions and maintainability | 10 | | |
| Build and verification evidence | 10 | | |
| Correct release target | 10 | | |
| Draft accuracy and explanation of decisions | 5 | | |
| Total | 100 | | |

Wrong target, compilation failure or missing mandatory behavior veto a pass.
Mark missing evidence unverified, not successful. Record preference and
reasons separately from whether either candidate is acceptable.

## After both assessments are locked

- **Run:** ID, completed feature, held-out feature, eligibility evidence,
  common pins, models, settings, isolation checks and limitations.
- **Reveal:** A/B mapping, snapshot hashes, changed skill versions, hypothesis
  and which changed guidance the makers actually used.
- **Human assessment:** original blind verdict and reasons. Preserve it even
  if the engineer changes their mind after the reveal.
- **Judge assessment:** completed rubric, acceptance gates, equivalent and
  differing behaviors, agreements and disagreements with the engineer.
- **Efficiency:** elapsed time, tokens, tool calls, retries and interventions
  per candidate where measured. Mark unavailable data unknown, not zero.
- **Decision:** retain, revise, reject or inconclusive. Explain trade-offs,
  confounders and the next independent case. One pair is not proof of a
  general improvement. If the changed guidance wasn't exercised, report
  no evidence for its effect.
- **Follow-up:** propose reusable lessons through [knowledge capture](../../azure-storage-parity-knowledge/SKILL.md).
  Preserve private review artifacts for the agreed retention period and
  remove only disposable resources created by this run.
