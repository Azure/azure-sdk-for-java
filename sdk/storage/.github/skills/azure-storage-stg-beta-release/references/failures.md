## Common failures

### Transient live or release test failure

Inspect the failure first. Rerun failed jobs once when the failure is clearly
unrelated/flaky. Do not use repeated reruns to hide a deterministic regression.

### Spotless, Checkstyle, SpotBugs, or Javadoc failure

Use the failing job's exact module and message. Run the existing formatter or
targeted Maven check, commit the fix, and rerun. Do not skip the check in the
release pipeline.

### Generated-code verification failure

Regenerate from the configured Swagger/TypeSpec source. Never hand-edit generated
files to make the release pipeline green.

### API changes are not approved

Stop publication. Get the API review approved or remove the unintended API
change through a normal PR. A release deadline is not a reason to bypass API
approval.

### Candidate version already exists

Stop and recalculate the complete release map. Do not overwrite, reuse, or
partially advance a coordinated release version.

### Partial release set or missing dependency

Stop before publication approval. Add every required transitive Storage artifact
or point the dependency to an already published version, then rebuild the full
release.
