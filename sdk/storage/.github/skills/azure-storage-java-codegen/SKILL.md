---
name: azure-storage-java-codegen
metadata:
  version: "1.0.0"
description: 'Survey a Java Storage module and synchronize its generated layer with a feature specification. Use when pinning Storage Swagger or TypeSpec inputs, regenerating REST clients/models, or checking generation reproducibility during feature parity.'
---

# Synchronize the Java generated layer

Read the [execution boundaries](../README.md#execution-boundaries).

## Inputs

The source analysis, exact spec revision and service version, target Java
modules, verified release phase/base, and feature branch name. Generation is not a reason
to change package versions or add changelog entries.

## Steps

For a response-header change, first run
[spec readiness](../azure-storage-spec-readiness/SKILL.md).
`specificationReady` must be true before generation. A missing generated accessor
permits regeneration, not handwritten raw-header parsing. After generation,
repeat the gate and require `readyForImplementation` before handing off.
An unmerged spec or version-preparation PR is not itself a generation blocker:
use its verified pinned development ref under the
[release merge hold](../README.md#coordinated-release-merge-hold).
Do not merge dependencies to obtain a development checkpoint.

1. Inspect remotes, branch ancestry, and existing changes. Follow
   [release-phase routing](../README.md#release-phase-routing): normally branch
   from the STG base; for a confirmed post-beta/pre-GA follow-up whose STG code
   is already on `main`, use `main`. Verify an existing PR's head/base rather
   than creating replacement scaffolding. Do not branch from an unrelated
   feature, switch over local changes, or push without authorization.

2. Read applicable service/package skills and inspect the real client, builder,
   options/model, generated, customization, and test files. Record sync/async/base
   relationships, generated ownership, and shared per-client test placement.
   For each [behavior ID](../azure-storage-net-pr-analysis/references/compare-sdk-behavior.md),
   look first at analogous operations on the same client, then related clients
   in the module, then sibling Storage modules. Cite the Java base revision
   and concrete symbols. Check a second example where available before
   calling a pattern common. If examples disagree, explain the choice using
   compatibility constraints and the [Java design principles](https://azure.github.io/azure-sdk/java_introduction.html#design-principles).
   Label a new design as a proposal, not an established convention.
   Do not assume every file under `implementation` is generated or every
   public model is handwritten; inspect headers and generator configuration.

3. Determine generation per module:

   - **TypeSpec:** follow the repository's
     [local SDK workflow](../../../../../.github/skills/azsdk-common-generate-sdk-locally/SKILL.md).
     Verify `tsp-location.yaml` and the spec revision. Keep generation scoped
     to the generated layer and build; testing is covered by later parity
     steps, while version/changelog rollups remain separate workflows.
   - **Swagger:** inspect `swagger/README.md` and its pinned tooling,
     `input-file`, `custom-types`, and customization class. Use the module's
     `swagger/Update-Codegeneration.ps1` when present, rather than inventing
     a parallel generator command.
   - **No generation configuration:** identify the module's actual source of
     generated functionality, such as a handwritten wrapper over another
     module. Record why regeneration is not applicable there.

4. Pin the specification that implements the source feature. When .NET uses
   TypeSpec but Java still consumes handwritten Swagger, verify the semantic
   port instead of substituting an unrelated generated JSON file or blindly
   reusing a URL. If the required port is missing, use
   [azure-storage-swagger-feature-branch](../azure-storage-swagger-feature-branch/SKILL.md)
   and stop generated-layer work until a usable spec exists.
   Mark an unmerged spec revision as provisional.

5. Run the existing generator with its pinned dependencies and required JDK.
   Java 8 source compatibility does not mean the generator runs on Java 8.
   Inspect the actual error for missing tooling; do not change generator
   versions just to make a local run succeed.

6. Inspect real before/after differences. Separate line-ending noise from
   content changes without discarding unrelated edits. Verify REST parameters,
   response headers, model mappings, and promoted public types. If promotion
   leaves an obsolete internal type, inspect its references and remove only a
   confirmed duplicate introduced by this generation.

   Run final formatting after the last generation pass. AutoRest can reintroduce
   line-ending churn and trailing spaces on blank Javadoc lines that the shared
   Eclipse formatter leaves untouched. Normalize only the affected formatting,
   prove generated code and comment text are unchanged, and require both
   formatter checks and `git diff --check` to pass. Record that normalization
   with the generation evidence rather than treating it as semantic drift.

7. Fix spec/configuration/customization inputs, never generator-owned output.
   Regenerate after each such fix. An internal generated signature change can
   also break existing handwritten callers. Include only the mechanical caller
   adaptations needed to preserve their current behavior and compile this
   checkpoint, such as passing the omitted/default value for a new optional
   argument. Do not hand-edit generated overloads to hide the change.
   Record these adaptations separately, and keep actual public-option forwarding
   and its tests open for the implementation stage; compilation is not feature
   completion. Resolve any adaptation that requires a semantic decision from
   source evidence rather than guessing a default.

   Compile the selected modules and dependencies
   using existing Maven tooling, for example from the Java repository root:

   ```powershell
   mvn -f sdk\storage\pom.xml -pl "com.azure:<module>" -am test-compile `
     "-DskipTests" "-Dspotless.skip=true"
   ```

   Run the same generation command a second time and compare against the
   first output. Any unexplained content change is a reproducibility issue.
   Keep generated output and its input/customization changes distinguishable
   from the upcoming handwritten implementation; commit only if authorized.

## Done signal

Return the branch/base, Java convention survey, exact generation command and
input revision, changed generated surfaces, compile result, and second-run
comparison. Identify any mechanical handwritten caller adaptations separately
from the still-pending feature behavior. State which modules legitimately
required no regeneration and why.
Unresolved spec ownership or regeneration drift blocks this step.
For response headers, include the current readiness result and file hashes;
zero drift alone does not establish that the specification contains the feature.
