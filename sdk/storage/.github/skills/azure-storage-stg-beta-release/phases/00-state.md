## Phase 0 - Detect current release state

First confirm the repository, remotes, worktree, and existing release objects:

```powershell
git remote -v
git status --short --branch
git fetch <upstream-remote> --prune
git fetch <fork-remote> --prune

gh pr list --repo Azure/azure-sdk-for-java `
  --state all `
  --search "head:feature/storage/stg<NUMBER>base base:main" `
  --json number,title,state,isDraft,mergedAt,headRefName,baseRefName,url

gh pr list --repo Azure/azure-sdk-for-java `
  --state all `
  --search "STG<NUMBER> Beta Release in:title" `
  --json number,title,state,isDraft,mergedAt,headRefName,baseRefName,url
```

Also check Maven Central for the candidate versions once they are known. Record
the state as one of:

1. base integration not ready
2. base-to-main PR open
3. base merged, release-prep PR missing
4. release-prep PR open
5. release-prep merged, pipeline not run
6. pipeline waiting for publish approval
7. packages published, post-release PR pending
8. release complete

If unrelated local changes exist, stop before switching branches or running a
version updater that may touch many files.
