# Compare SDK behavior

Start with one row per observable .NET scenario, keyed by operation and case.
Separate omitted, explicit, and invalid inputs when their outcomes differ.
Use the existing session inventory; fill the Java columns as the port proceeds.

| Behavior ID | .NET input and expected outcome, source/test | Peer SDK evidence | Java precedent and decision | Java assertion and result |
|---|---|---|---|---|

1. Follow linked sibling PRs. By default also check `Azure/azure-sdk-for-python`
   and `Azure/azure-sdk-for-js` under `sdk/storage`. Search by operation and
   wire name, not just the C# symbol. Match the service version and inspect
   production code and tests. Record repository, SHA, path and symbol for
   each comparison. Reuse those pins on resumption.
2. Compare defaults, serialized requests, returned values and failures for
   the same inputs. Mark each peer as matching, differing, not found, version
   mismatch, or inaccessible. For missing evidence record what was checked.
   A feature may land in .NET first; missing peers neither prove agreement
   nor block a behavior established by .NET and the service contract.
3. Use .NET as the behavioral baseline, not a template for Java signatures.
   Investigate differences against the pinned contract and source tests;
   do not vote across SDKs or import peer-only features. If the contract
   contradicts .NET or the expected outcome remains ambiguous, record the
   conflicting evidence and resolve it before implementing that behavior.
