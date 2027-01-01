### 1. Prepare the clone

- Use an `Azure/azure-rest-api-specs` clone, usually a sibling of the current repo. If there are several, ask which
  one to use.
- Check the remotes with `git remote -v`: `azure` must be `Azure/azure-rest-api-specs` and `origin` the user's fork.
  If the names differ, use the actual ones in every command below.
- Inspect `git status --short` and existing worktrees. Preserve dirty checkouts;
  when isolation is requested, create a separate worktree from the verified ref
  rather than switching, stashing, or discarding their changes.
- `git fetch azure`

### 2. Select the release-phase route

Use [release-phase routing](../../README.md#release-phase-routing).
For normal STG integration continue with [steps 3-5](integration.md).

For an explicitly confirmed **post-beta/pre-GA follow-up**, when the STG code
has landed on Java `main`:

1. Read the Java module's current generation input and verify its version file
   on specs `main`. Do not guess the version from the STG number.
2. If that file exists on specs `main`, create `stg<N>/<feature-short-name>` from
   `azure/main` and target the Swagger PR at `main`. Edit that existing version
   file; no new-version copy into the old STG base is required.
3. Skip steps 3-5 and proceed to feature edits. If the consumed version is not
   on specs `main`, identify its actual pending integration prerequisite rather
   than silently changing the generation input or using the old base.

This exception changes branch routing, not readiness or approval requirements.
