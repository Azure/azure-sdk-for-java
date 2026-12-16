# Branch and PR sequence

1. Confirm the target repo is `Azure/azure-sdk-for-java` (or the equivalent
   canonical org repo for a different SDK) and identify the upstream remote
   name per [required inputs](../SKILL.md#required-inputs).
2. Inspect the current branch and worktree with `git status --short --branch`.
3. If unrelated local changes exist, stop and ask before switching branches.
4. Update `main` from the upstream remote:
   ```bash
   git fetch <upstream-remote>
   git switch main
   git pull --ff-only <upstream-remote> main
   ```
5. Create the base branch from `main`. If publishing is authorized, push this
   still-empty branch to the upstream remote:
   ```bash
   git switch -c feature/storage/stg<NUMBER>base
   git push <upstream-remote> feature/storage/stg<NUMBER>base
   ```
   Pushing the still-empty base branch now (not later), and to the upstream
   org repo (not a personal fork), means it exists on GitHub in the shared
   repo as soon as it exists locally — visible and branchable by anyone with
   access to the canonical repo, and always a valid, inspectable cut point
   for feature branches even before the version-bump PR below has merged.
   Do not open the release's base-to-main PR during scaffolding.
6. Create the service-version branch from the base branch:
   ```bash
   git switch -c stg<NUMBER>/versions
   ```
7. Make all service-version edits on `stg<NUMBER>/versions` (see [edit pattern](../references/version-edits.md#edit-pattern)).
8. Verify the versions branch by comparing it to a previous versions branch or
   prior versions PR. Azure/azure-sdk-for-java#47408 is a reference shape: the branch should show
   the expected Storage service-version enum additions, property updates, and
   supporting constant/mapping changes.
9. After review and validation, commit the version edits only if authorized.
   If publishing is authorized, push the versions branch and open a PR against
   that same upstream repo, based into the base branch (not `main`):
   ```bash
   git push <upstream-remote> stg<NUMBER>/versions
   gh pr create --repo Azure/azure-sdk-for-java --base feature/storage/stg<NUMBER>base --head stg<NUMBER>/versions \
     --title "STG<NUMBER>: Add Storage service version <VERSION>" \
     --body-file <reviewed-template-body>
   ```
   `--repo Azure/azure-sdk-for-java` (or the matching org/repo for `<upstream-remote>`)
   is required so `gh` targets the upstream repo rather than defaulting to
   `origin`'s fork. If `gh` fails with an auth/connection error on a machine
   using a local TLS proxy (for example HTTP Toolkit), clear
   `HTTPS_PROXY`/`HTTP_PROXY` for that command only and retry; `git` itself
   does not need this. If `stg<NUMBER>/versions` and
   `feature/storage/stg<NUMBER>base` already point at the identical commit
   (for example because the version-bump commit was made once and both
   branches were created from it before this policy existed), `gh pr create`
   will correctly report "No commits between" — that's fine, it means the
   branches are already in sync and there is nothing to merge; do not force a
   history rewrite just to manufacture a diff.
10. **Release integration only:** once the entire STG is release-ready, checks
    and review pass, and the release owner authorizes integration, merge and
    update the local base branch. During ordinary development, leave the PR open:
    ```bash
    gh pr merge <VERSION_PR> --repo Azure/azure-sdk-for-java --squash --delete-branch=false
    git switch feature/storage/stg<NUMBER>base
    git pull --ff-only <upstream-remote> feature/storage/stg<NUMBER>base
    ```
    Do not delete the remote `stg<NUMBER>/versions` branch — it stays as the
    permanent record of the version-bump PR.
11. Feature work does not wait for an early step-10 merge. Use the verified
    development base containing the needed versions: the integration branch
    when already prepared, or its explicit unmerged version dependency. Record
    the dependency chain and PR targets; resolve an unknown layout rather than
    merging to manufacture a base. When publication is authorized, keep the STG
    branch family on the same upstream remote:
    ```bash
    git switch -c stg<NUMBER>/<featureName> <verified-development-base>
    git push <upstream-remote> stg<NUMBER>/<featureName>
    ```

The base branch name is `feature/storage/stg<NUMBER>base`; the version branch is
`stg<NUMBER>/versions`. Keep the branch family together on the canonical remote
when authorized to publish. Do not infer publication or merge permission from
the branch naming convention.
