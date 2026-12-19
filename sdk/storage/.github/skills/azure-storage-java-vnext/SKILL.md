---
name: azure-storage-java-vnext
metadata:
  version: "1.1.0"
description: 'Recommend Java Storage SDK changes deferred for compatibility at feature close; capture or review next-major changes by package in the Java vNext backlog.'
---

# Java Storage vNext

## Feature close

Review implementation decisions and review feedback for concrete changes
that would break existing callers, such as removing a deprecated overload
still needed by compiled clients. A new service version alone is not a
reason to wait for a major SDK release. Keep current bugs, missing parity
and incomplete verification in the current feature.

If nothing qualifies, stop without a heading, prompt or backlog lookup.
Otherwise, end the private handoff with **Java vNext**. Give one line per
distinct change: Maven artifact, proposed change, compatibility reason and
source (PR, review comment or code location). Offer to track it, then stop.
Feature completion never authorizes filing.

## Capture or review on request

Use the local `java-vnext-backlog` skill when available. Otherwise use
Azure Boards with the team's confirmed project and Java SDK Epic. If access
or configuration is missing, return a private draft marked unfiled. Keep
internal links and IDs out of public PRs and repository files.

Azure Boards is the backlog. Only publish supporting notes to the team wiki
on separate request, after the [wiki write checks](../../../AGENTS.md#team-wiki-writes).

1. Search `java-vnext` and the package Feature by API name or behavior,
   including closed items. Ignore `[DUMMY]` examples. For a review, group
   open changes by package and category. For a match, show the existing
   item instead of creating a duplicate.
2. Preview the hierarchy: Java SDK Epic > `Java vnext: <artifact>` Feature >
   one Product Backlog Item per change > optional implementation Tasks.
   Reuse the exact package Feature. Highlight any new parent or Tasks.
   Include motivation, proposal, migration impact, source and tags
   (`java-vnext`, artifact and `java-vnext-<category>`).
3. Require explicit approval of the preview before writing. Verify parent
   links and return the resulting IDs and links privately. If a write fails,
   check what was created before retrying.
