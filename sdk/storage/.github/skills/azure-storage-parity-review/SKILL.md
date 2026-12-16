---
name: azure-storage-parity-review
metadata:
  version: "1.0.0"
description: 'Perform a read-only review of the actual Java Storage change against the complete .NET source PR. Use at the end of a parity port or when asked whether a Java PR preserves .NET behavior, API intent, wire semantics, and test coverage.'
---

# Independently review feature parity

Read the [execution boundaries](../README.md#execution-boundaries).
This is a read-only review, separate from implementation and repair.
Reconstruct the expected behavior from source evidence instead of accepting
the maker's plan, explanation, or passing tests as proof of completeness.
A separate reviewer session is optional, not an implicit agent/model dependency.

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

## Report and done signal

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
