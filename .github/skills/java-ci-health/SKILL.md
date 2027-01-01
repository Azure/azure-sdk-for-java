---
name: java-ci-health
license: MIT
description: Summarize Azure SDK for Java CI pass rates and failures by UTC date for PR validation, service builds, dev-feed publishing, and Maven Central releases. Use for daily CI health or trend analysis, not for diagnosing a single failed pipeline.
compatibility: Requires Python 3.10+ and an existing Azure CLI session with read access to the Azure DevOps public and internal projects.
---

# Java CI health

From the repository root, run the read-only collector:

```shell
python eng/scripts/java_ci_health.py
python eng/scripts/java_ci_health.py --date 2026-12-01
python eng/scripts/java_ci_health.py --start-date 2026-12-01 --end-date 2026-12-07
```

Default: yesterday UTC. A range includes both dates. Runs are counted by finish time in the half-open UTC window. The script reuses Azure CLI authentication; it does not queue runs or fetch logs. Keep internal run details and reports in an approved private location.

## Read the JSON

- `schemaVersion` and `window` identify the report. `totals`, `groups`, and `definitions` count runs. `passRate` is a fraction: succeeded divided by succeeded + partially succeeded + failed. Canceled and unknown results are shown but excluded from the denominator.
- `pr_ci` is the exact public `java - pullrequest` definition. Internal `java - <service>` definitions backed by SDK YAML go into `service_build`, `service_build_dev_feed` if `Integration.PublishPackages` ran, or `service_build_release` if `Release`, `Release_*`, or `JavaAutoRelease` ran. A skipped Release is not a Release failure. If both publishing paths ran, the run is counted once in Release; the stage breakdown still shows both.
- `stageOutcomes` counts stage records by phase (for dev-feed publishing, the publish job). `runs[].stages` carries latest attempts and `failedChecks` names. Use those names and run links to investigate Build validation failures, not to assume they were expected. A failed Release must have a failed `release` phase, not just a failed overall run.
- Check `exclusions`, `missingTimelines`, and `unclassified` before drawing conclusions. The report excludes test-only pipelines (including `- tests-weekly`, `- compatibility-tests`, and the Cosmos Kafka and Spark integration pipelines), perf, tooling, and other public Java CI. Service scope uses the current Azure DevOps definition's YAML path. A missing timeline does not imply a successful stage.

For a summary, give the UTC window, pass rates with denominators, and Release and dev-feed failures separately. Cite relevant run links and note material gaps. Do not publish the report or file issues unless asked.
