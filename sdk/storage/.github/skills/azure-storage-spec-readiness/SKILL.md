---
name: azure-storage-spec-readiness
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

## Steps

1. Inspect the module's actual Swagger or TypeSpec configuration. Obtain the
   consumed contract at the intended revision, not an unrelated language's
   latest input. Record the source revision and local contract path.
   For a public-property rename, distinguish the public name from the wire name.

2. Verify the header on the **specific operation and response**, including type,
   format, and relevant documentation. Finding the name elsewhere in the spec
   is insufficient. Determine whether the contract needs changing before
   writing any model field, accessor, mapper, or test implementation.

3. For AutoRest Java response headers backed by Swagger 2 JSON, run the checker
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

4. Follow the result:

   - `specificationReady: false`: resolve the missing or incorrect contract.
     Use [the Swagger workflow](../azure-storage-swagger-feature-branch/SKILL.md)
     where applicable. Do not start generation against a known incomplete spec.
   - Specification ready but `generatedHeaderReady: false`: run
     [Java code generation](../azure-storage-java-codegen/SKILL.md), then repeat
     this check. Do not hand-edit the generated header class.
   - `status: ready` and `readyForImplementation: true`: inspect the cited
     schema and generated accessor, record the evidence, and allow handwritten
     implementation. Structural readiness does not replace behavior tests.

5. Unsupported formats or unresolved references are **blocked**, not an excuse
   to skip the check. Obtain a resolved Swagger contract through existing
   tooling or identify the additional check needed. Do not claim this helper
   validates all TypeSpec/OpenAPI shapes.

## Done signal

Save the gate result in the session store with the source revision and decision.
Re-run it before implementation if the spec or generated source changes.
For changes unrelated to response headers, record why this particular gate does
not apply and follow the existing generation checks.

**A missing Java contract cannot be bypassed with raw-header parsing simply
because another SDK uses that pattern.** Compilation, an unchanged regeneration
diff, or the absence of generated files in a diff does not establish readiness.
