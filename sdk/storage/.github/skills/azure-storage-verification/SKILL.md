---
name: azure-storage-verification
metadata:
  version: "1.1.0"
description: 'Verify a Storage Java parity candidate against pinned Git inputs, planned playback tests and independent review; report stale or missing evidence before handoff.'
---

# Verify a Storage parity candidate

Follow the [execution boundaries](../README.md#execution-boundaries).
The orchestrator, not the implementation agent, owns the [plan and review](references/contract.md).
Run a trusted copy of the verifier in PowerShell 7.4+ against an isolated
candidate with Git, Maven, a configured JDK and no concurrent test proxy.
It runs targeted `clean test` in playback mode, including reactor dependencies.

```powershell
$gate = 'sdk\storage\.github\skills\azure-storage-verification\scripts\Invoke-StorageVerification.ps1'
pwsh -NoProfile -File $gate -RepositoryRoot $javaRoot -SourceRoot $netRoot `
    -PlanPath $plan -OutputDirectory $firstRun
```

1. Reconcile the plan with the [test catalog](../azure-storage-java-test-catalog/SKILL.md#implement-mode)
   before execution. Keep live-only selectors out of playback. Require the
   reviewer to check their implementation and format-specific fixture coverage
   independently of the selected Maven cases.
2. Use absolute paths and a new external directory per run. Inspect
   `verification.json` and `report.md`. Never edit results. A successful
   test run without review stops at `Pending` with a candidate fingerprint.
3. Give that fingerprint, the plan, source and actual candidate to the
   [independent reviewer](../azure-storage-parity-review/SKILL.md). Rerun
   with `-ReviewPath $review` and a new output directory. A stale result
   requires a new assessment. Never substitute an earlier passing report.
4. Require exit zero and `Ready: true` for this gate. Nonzero, missing reports
   or inaccessible evidence are not passes. This does not replace pre-push,
   recording, live-only or release checks.

Run the engine tests without Azure resources:

```powershell
Invoke-Pester -Path sdk\storage\.github\skills\azure-storage-verification\scripts\tests\Verification.tests.ps1
```
