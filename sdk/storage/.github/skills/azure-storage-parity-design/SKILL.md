---
name: azure-storage-parity-design
metadata:
  version: "1.0.0"
description: 'Design a Storage Java port after .NET analysis; decide which layer owns common behavior across packages and which differences must remain local.'
---

# Design the Storage port

Use the [source inventory](../azure-storage-net-pr-analysis/SKILL.md) and
the Java convention survey before writing handwritten code. A missing
source diff blocks design. Reuse the existing session behavior IDs.

1. Identify the .NET decision point, its callers, what it changes and which
   inputs bypass it intentionally. Distinguish observed behavior from inferred
   rationale. Trace the corresponding Java paths, including older entry points.
2. Decide [who owns the rule](references/abstraction-ownership.md).
   Compare [duplication with coupling](references/dry-principles.md) and check
   [sibling packages](references/cross-package-design.md). Use the applicable
   [Java guidance](../azure-storage-parity-review/SKILL.md#java-sdk-guidelines-check)
   and concrete local precedents. Do not translate class structure literally.
3. Complete the [assessment](templates/design-assessment.md) in session state.
   Resolve unknown material behavior before editing. Hand off each decision
   and its contrasting cases to [test planning](../azure-storage-java-test-catalog/SKILL.md).
