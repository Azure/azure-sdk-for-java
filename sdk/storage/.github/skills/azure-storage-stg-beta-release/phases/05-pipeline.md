## Phase 5 - Run the official release pipeline

After the release-prep PR merges, update local `main` and confirm the exact merge
commit is present:

```powershell
git switch main
git pull --ff-only <upstream-remote> main
```

The official pipeline is:

```text
https://dev.azure.com/azure-sdk/internal/_build?definitionId=713
```

Run it from `main` and select the complete current Storage release set. If Azure
CLI can enumerate and reproduce every package selector exactly, it may launch
the run. Otherwise, use the pipeline UI. Never guess pipeline parameters or
start a partial release because a CLI parameter was unclear.

Monitor build, signing, and test stages. For a transient unrelated test failure,
use "Rerun failed jobs" only after inspecting the failing log. For deterministic
format, Javadoc, generated-code, dependency, or API-approval failures, fix the
root cause in a new PR and rerun the pipeline.

### Artifact sanity check

Before publication approval, verify:

- exactly the intended artifacts were produced
- each artifact filename and embedded POM uses the confirmed version
- source and Javadoc artifacts exist where expected
- every intra-release dependency points to a real package version in this run
  or an already published Maven version
- no artifact contains the prior STG beta/development version

Compare the manifest with Maven Central's latest published versions and with the
release-prep PR. Report the evidence to the user.

**Stop here. Never approve the publication gate.** The human release owner must
approve it in Azure DevOps.
