## Phase 6 - Verify publication and close the release

After the user confirms approval:

1. Verify every package/version appears on Maven Central. Allow for bounded
   indexing delay, but do not report success from the pipeline status alone.
2. Produce the Maven link manifest:
   ```text
   https://central.sonatype.com/artifact/com.azure/<ARTIFACT>/<VERSION>
   ```
3. Draft the release email:
   - Subject: `Java SDK Release - STG <NUMBER> Public Preview Release`
   - State the service version and release date.
   - Include every Maven package link.
   - Use the current team-maintained recipient list from the release guidance or
     release owner; do not hardcode personal addresses into this skill.
4. Do not send the email without explicit approval.

### Review the generated version-increment PR

The release automation should open a PR titled like:

```text
Increment versions for storage releases
```

It advances the just-published versions to the next development versions and
updates dependent Storage POMs/changelog stubs. Find it with:

```powershell
gh pr list --repo Azure/azure-sdk-for-java `
  --state open `
  --author azure-sdk `
  --search "Increment versions for storage releases in:title" `
  --json number,title,headRefName,url,createdAt
```

Review the complete diff:

- published beta versions advance to the expected next development beta
- `version_client.txt`, POMs, and new `Unreleased` changelog sections agree
- dependency propagation is complete
- no unrelated service area changed

After checks pass, approve and merge it into `main`. This PR is not optional:
it leaves the repository ready for the next development cycle.

```powershell
gh pr merge <POST_RELEASE_PR> --repo Azure/azure-sdk-for-java --squash
```
