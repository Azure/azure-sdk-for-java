---
name: azure-storage-java-implementation
metadata:
  version: "1.2.0"
description: 'Plan and implement handwritten Java Storage behavior for a source feature. Use after source analysis and generated-layer synchronization when adding clients, builders, options, transformations, or shared feature logic for Storage parity.'
---

# Implement handwritten Storage behavior

Read the [execution boundaries](../README.md#execution-boundaries).

## Inputs

The source behavior inventory, generated Java changes, Java convention survey,
and planned test catalog. Resolve uncertain service semantics before writing
code; do not implement a guessed behavior because a C# API has a similar name.
For response-header changes, also require a current
[spec-readiness result](../azure-storage-spec-readiness/SKILL.md) with
`status: ready` and `readyForImplementation: true`. Missing or unsupported
evidence blocks handwritten fields, getters, and response mapping. Another
language's raw-header implementation is not an exception to this prerequisite.

## Steps

Use the [design assessment](../azure-storage-parity-design/SKILL.md).
Implement each shared rule at its chosen owner. Consolidate repeated
conversions where semantics match; preserve distinct service/version decisions.

1. Plan the whole feature across affected modules before splitting the work.
   Name the concrete Java files and signatures, shared state and lifetime,
   defaults, failures, compatibility constraints, and how the generated layer
   is called. Link each behavior to its source requirement and existing Java
   precedent. Keep the plan and evolving decisions in the session store,
   including material alternatives when making a decision rather than
   reconstructing a rationale at handoff.

2. Trace the real production path from public methods through shared/base
   clients, transforms, generated calls, and response construction. Check all
   applicable sync/async overloads, builder paths, options, copy/snapshot
   methods, and sibling-module wrappers. A model property is not implemented
   until the real request/response path carries it.

   For security fixes, include deprecated APIs that still ship. Distinguish
   wrappers that delegate to the corrected implementation from older methods
   that perform the work themselves. Fix independent paths; don't duplicate
   checks in a wrapper merely because it has a different public name.
   Apply validation to inputs the selected operation actually uses.

3. Implement bounded pieces in dependency order. For each piece, confirm its
   exact behavior, changed paths, test cases, and verification before editing.
   Reuse existing helpers and patterns instead of porting language-specific
   .NET abstractions literally. Do not leave placeholder methods or silently
   substitute defaults for unsupported or failed behavior.

   Prefer distinct helper names when responsibilities differ or overloads
   make a null argument ambiguous. For example, `validateEntries` conveys
   that both keys and values are checked, unlike a second `validateValue`.

4. Preserve Java compatibility and public API contracts. Document public APIs,
   null/omitted values, version restrictions, and other user-visible semantics.
   Do not break a GA API without explicit approval. Use existing core
   primitives for paging, retry, and long-running operations rather than
   implementing replacements. Update relevant samples or documentation when
   the feature changes their behavior.

5. Keep generator-owned fixes in the spec/configuration/customization layer.
   Return to
   [azure-storage-java-codegen](../azure-storage-java-codegen/SKILL.md) when
   required generated surface is missing; do not patch generated Java to
   unblock handwritten code.

6. Compile the affected modules and inspect the full handwritten diff.
   During iteration, compile and run the relevant existing quality check
   rather than repeatedly running Java suites:

   ```powershell
   mvn -f sdk\storage\pom.xml -pl "com.azure:<module>" -am test-compile `
     "-DskipTests" "-Dspotless.skip=true"
   mvn -f sdk\storage\<module>\pom.xml checkstyle:check
   ```

   Correct logic and consistency issues before handing the result to test
   implementation. If formatting was deferred, run the existing formatter at
   the final checkpoint and inspect its diff. Never disable a rule to pass.

7. Revisit the behavior inventory after each piece. Record completed surfaces,
   intentional Java differences, and unresolved gaps. Apply the release-phase
   [changelog rule](../azure-storage-stg-parity/SKILL.md#changelog-routing).

## Done signal

Every planned production behavior has a concrete Java implementation or an
explicit unresolved item, compile/quality results are recorded, and public
documentation matches the behavior. A successful compile alone does not prove
runtime parity; continue with test implementation and verification.
Before handing a stage to the user for review, use
[the explanation skill](../azure-storage-parity-explanation/SKILL.md) to describe
the changes and material decisions without implying unperformed verification.
