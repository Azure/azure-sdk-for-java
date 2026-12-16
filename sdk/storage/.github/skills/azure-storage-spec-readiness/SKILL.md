---
name: azure-storage-spec-readiness
metadata:
  version: "1.0.0"
description: 'Check the consumed Storage specification and generated response-header contract before handwritten SDK changes. Use before adding, renaming, or mapping a Storage response-header property; block implementation when the contract or generated header is missing.'
---

# Verify specification readiness

Read the [execution boundaries](../README.md#execution-boundaries).
This is a prerequisite for implementation, not a post-implementation drift check.

## Inputs

Identify the target PR/head, Java module, exact generation input revision,
affected operation, HTTP method, response status, wire header, expected schema,
and expected generated Java header getter/type. Read the actual operation:
do not infer its HTTP method or operation ID from another Storage service.
For a handwritten Swagger port, also identify the source TypeSpec PR, its base
and head revisions, and the emitted contract for the consumed API version.
A .NET SDK PR or the latest TypeSpec file alone is not the source-delta evidence.
Record whether the TypeSpec PR is merged, open, or closed without merging.
An open, unmerged spec PR is normal during feature development. Check its pinned
contract and source parity without demanding an early merge. Release approval
and [coordinated merge timing](../README.md#coordinated-release-merge-hold) are
separate from structural implementation readiness.

## Steps

1. Inspect the module's actual Swagger or TypeSpec configuration. Obtain the
   consumed contract at the intended revision, not an unrelated language's
   latest input. Record the source revision and local contract path.
   For a public-property rename, distinguish the public name from the wire name.

2. **Reconcile the complete Swagger feature delta with the TypeSpec PR delta.**
   Compare added, changed, and removed contract elements, not just whether the
   desired header appears somewhere in the final files. Use the feature PR's
   baseline after any separate version-copy work.

   Every manual Swagger change must map to the source TypeSpec PR's model,
   operation, or emitted OpenAPI change. Verify in-scope TypeSpec changes were
   not omitted, while leaving unrelated operations and unconsumed API versions
   alone. Record a table of Swagger changes, source PR hunks/contract nodes,
   any justified translation, and the
   [step commit](../azure-storage-swagger-feature-branch/SKILL.md#reviewable-step-commits)
   that introduced each change.

   Compare wire semantics: resolved operation/route, HTTP method, response,
   wire name, optionality, type, encoding, constraints, version applicability,
   and documentation. Emitters can represent endpoints, references, or
   overload paths differently. Do not equate literal JSON-pointer differences
   with wire differences, or ignore them without resolving their meaning.
   Explicitly justify generator naming/encoding adaptations; do not silently
   normalize unrelated differences.

   An untraced Swagger change or an omitted in-scope source change blocks
   readiness. Closed/unmerged source work is not evidence of approval.

3. Verify the header on the **specific operation and response**, including type,
   format, and relevant documentation. Finding the name elsewhere in the spec
   is insufficient. Determine whether the contract needs changing before
   writing any model field, accessor, mapper, or test implementation.

4. For AutoRest Java response headers backed by Swagger 2 JSON, run the checker
   from this skill's `scripts` directory:

   ```powershell
   pwsh -NoProfile -File <skill-directory>\scripts\Test-StorageHeaderReadiness.ps1 `
     -SpecificationPath <consumed-swagger.json> `
     -OperationId <actual-operation-id> -Method <actual-http-method> `
     -StatusCode 200 -HeaderName <wire-header> `
     -ExpectedWireType string -ExpectedWireFormat date-time-rfc1123 `
     -GeneratedHeadersPath <generated-response-headers.java> `
     -GeneratedGetter <expected-getter> -GeneratedType OffsetDateTime
   ```

   It only reads files and emits JSON evidence, including content hashes.
   Exit `0` means both structural checks passed; exit `2` means blocked.
   Invalid input or malformed JSON is an error, never a successful gate.
   This helper checks structure, not the TypeSpec-to-Swagger delta audit above.

5. After the source-delta audit passes, follow the checker result:

   - `specificationReady: false`: resolve the missing or incorrect contract.
     Use [the Swagger workflow](../azure-storage-swagger-feature-branch/SKILL.md)
     where applicable. Do not start generation against a known incomplete spec.
   - Specification ready but `generatedHeaderReady: false`: run
     [Java code generation](../azure-storage-java-codegen/SKILL.md), then repeat
     this check. Do not hand-edit the generated header class.
   - `status: ready` and `readyForImplementation: true`: inspect the cited
     schema and generated accessor, record the evidence, and allow handwritten
     implementation. Structural readiness does not replace behavior tests.

6. Unsupported formats or unresolved references are **blocked**, not an excuse
   to skip the check. Obtain a resolved Swagger contract through existing
   tooling or identify the additional check needed. Do not claim this helper
   validates all TypeSpec/OpenAPI shapes.

## Done signal

Save both the source-delta audit and checker result in the session store with
the source PR/base/head, consumed revision, and decision. A successful structural
check does not replace source parity evidence.
Re-run it before implementation if the spec or generated source changes.
For changes unrelated to response headers, record why this particular gate does
not apply and follow the existing generation checks.

**A missing Java contract cannot be bypassed with raw-header parsing simply
because another SDK uses that pattern.** Compilation, an unchanged regeneration
diff, or the absence of generated files in a diff does not establish readiness.
