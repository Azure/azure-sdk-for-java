---
name: azure-storage-parity-review
metadata:
  version: "1.4.0"
description: 'Perform a read-only review of the actual Java Storage change against the complete .NET source PR. Use at the end of a parity port or when asked whether a Java PR preserves .NET behavior, API intent, wire semantics, and test coverage.'
---

# Independently review feature parity

Read the [execution boundaries](../README.md#execution-boundaries).
This is a read-only review, separate from implementation and repair.
Reconstruct the expected behavior from source evidence instead of accepting
the maker's plan, explanation, or passing tests as proof of completeness.

## Final reviewer

For the final pass, use a fresh read-only reviewer with the strongest
reasoning model permitted by the host and the user's model and cost settings.
Record the actual model and review mode, or mark them unknown. A skill cannot
switch its own model. If independent review is unavailable, report a provisional
self-check and leave independent verification pending. Never silently substitute
the maker's verdict. In blind trials the designated judge performs this pass
for each candidate; workers do not launch additional sessions.

## Inputs and comparison boundaries

Resolve the source PR/head and real comparison boundary, spec revisions, and
the destination PR/base/head or local worktree candidate. Refresh PR metadata;
do not review a similar branch or an obsolete source revision.

For a local candidate, include committed changes from the verified base,
staged/unstaged changes, and intended untracked files. Record enough revision
and diff evidence to identify that snapshot; `HEAD` alone does not identify
uncommitted work. For a PR, inspect the entire destination diff, not just files
the maker selected.

Read applicable Java review guidance. Use behavior/test catalogs, decisions,
generation evidence, and test results as leads to verify, not authoritative
substitutes for the source and destination.

## Review

1. Classify every source file and reconstruct its behavior/API, wire, default,
   failure, documentation, test, and recording changes. Read the relevant
   handwritten context and a representative public API snapshot. Inspect
   generated changes for contract semantics, not C#-to-Java line matching.

2. Map each requirement to concrete Java production code, existing behavior
   that already provides it, or a justified exclusion. Trace the public entry
   points through the actual generated request/response path. Check sync and
   async separately, null/omitted values, option modes, error propagation,
   version applicability, and affected sibling modules.

   Equivalent behavior need not use the same language-specific abstractions.
   Accept idiomatic Java differences when the contract and behavior match;
   challenge both missing source behavior and unsupported extra behavior.
   A model field or helper-only test is not proof of production wiring.
   Recheck the [cross-language comparison](../azure-storage-net-pr-analysis/references/compare-sdk-behavior.md)
   against the pinned peer sources and cited Java precedents. Explain whether
   each difference changes an observable outcome or only the Java API shape.
   Report unresolved behavioral conflicts as unverified, not idiomatic.

3. Independently inventory every changed .NET test method and parameterized
   case, including live-only and mock/wiring tests. Compare that inventory
   with real Java test methods and their assertions. Look for tests that pass
   with the new production behavior removed, omitted failure cases, or one
   client's tests incorrectly being used as evidence for another client.

   Check [service tests and fixtures](../azure-storage-java-test-catalog/SKILL.md#implement-mode).
   Missing applicable service tests are gaps even in an offline review.
   Confirm that each format's assertions would fail if decoding were removed.
   Report blocked runs separately from missing implementations.

   Check [test placement](../azure-storage-java-test-catalog/references/test-placement.md):
   service-backed cases should extend existing operation/client API test files.
   Every new test file needs a concrete reason an existing home is unsuitable;
   isolated mocked wiring can justify one, but a cross-cutting feature alone
   does not. When tests moved, verify their new selectors and recording mapping
   without accepting fewer cases or weakened assertions.

4. Verify the consumed spec, its source PR lifecycle, and generation evidence.
   Check source-to-Swagger traceability when applicable and inspect the
   generated contract actually called by Java. Keep contract readiness distinct
   from release/merge authorization. Review reproducibility evidence from
   [reconciliation](../azure-storage-parity-reconciliation/SKILL.md).
   Do not regenerate, reformat, modify fixtures, or implement a fix in this review.

5. Check recorded execution evidence against the selected tests and final
   candidate. Skipped/filtered tests, compile-only results, live-only runs, and
   unpublished recordings have different meanings. Missing access or evidence
   limits the verdict; it is not proof that the implementation is defective
   or that parity passed.

## Final .NET-to-Java comparison

Ask which sites must change together if the rule evolves. Challenge duplicate
policy and abstractions that blur distinct service contracts. Cite the concrete
maintenance risk, not just similar syntax. Verify equivalent sibling coverage.

Compare the pinned .NET implementation and tests directly with the final
Java candidate, not just the brief or the maker's inventory. Use the coverage
table below, not a second checklist. For each behavior show:

| .NET symbol and scenario | Java entry point and implementation | Expected vs actual outcome | Test and execution evidence | Disposition |
|---|---|---|---|---|

Check both directions: what .NET rejects or changes, and what it continues
to accept or ignore. Compare validation timing, error semantics and defaults,
including absent, empty and populated inputs where relevant. Cover distinct
client modes and legacy paths. Explain design differences rather than requiring
identical classes. Missing source or tests cannot be replaced by a PR summary.

Verify the destination branch includes the intended release and that the
draft, JavaDoc and release notes accurately describe the reviewed behavior
and actual checks. Flag inaccurate claims separately from code defects.

## Java SDK guidelines check

Before the verdict, check the actual final diff against the applicable
[Java design principles](https://azure.github.io/azure-sdk/java_introduction.html#design-principles)
and [Java API implementation guidelines](https://azure.github.io/azure-sdk/java_implementation.html).
Read the relevant sections online, not just the maker's summary. Use the
[repository data sources](../../../../../.github/copilot-instructions.md#data-sources)
for general guidance where Java is silent. For a frozen evaluation, cite the
provided official snapshot and retrieval date rather than claiming live access.

For each material decision (such as validation timing, exception type or
sync/async behavior), link the specific section to the changed Java symbol
and explain the match or deviation. Distinguish local precedent from a
published rule. Do not invent a requirement when the guidelines are silent.

Report **Java SDK guidelines: checked / deviations / unverified** with
citations and reasons. Identify unavailable sources and unresolved questions.
Missing evidence prevents a verified verdict; an unjustified violation is a
gap. Repeat this check on affected code after fixes.

## Report and done signal

When given a [verification plan](../azure-storage-verification/references/contract.md),
challenge its completeness and return the review JSON for the exact candidate
alongside the findings. Missing required cases prevent a `Verified` result.

Lead with reviewer model/mode, **.NET parity**, **Java SDK guidelines** and
**release target**. Identify any missing evidence next to the affected result.
Return the reviewed source/spec/destination revisions and a compact coverage
table with a disposition for every source behavior and test:
implemented, already covered, justified exclusion, missing, or unverified.
Use the behavior IDs to link dispositions to source and Java symbols/paths,
actual assertions and execution results. Flag any behavior missed by the plan.

Report actionable findings first, with severity, precise destination location,
the source requirement, expected versus actual behavior, a failure scenario,
and impact. Distinguish real parity gaps from incomplete verification and
non-blocking idiomatic differences. Avoid speculative or stylistic findings.

Conclude with one supported verdict: parity verified for the reviewed scope,
gaps found, or verification incomplete. "No findings" alone is not a completion
verdict when required playback or contract evidence is missing.

Leave repairs to the maker and route them to the relevant implementation,
codegen, or test skill. Re-review affected mappings and update the verdict
after fixes. Changes to the reviewed candidate invalidate the old verdict
until assessed; review does not authorize remote approval or publication.
