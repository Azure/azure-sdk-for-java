## Making the feature changes (when asked)

- Identify the actual TypeSpec PR and pin its base/head before editing. Compare
  the whole manual Swagger feature diff with that source delta, using the
  consumed version's emitted contract where available. Follow the
  [spec-readiness audit](../../azure-storage-spec-readiness/SKILL.md) and record
  evidence for every changed Swagger element, including naming/encoding
  translations. A .NET SDK diff alone is not sufficient.
- Compare the TypeSpec PR's `models.tsp`, `routes.tsp` and `client.tsp` changes (and its `generated_<service>.json`
  diff, if present) with the handwritten file, and make the equivalent change in the handwritten file's existing style:
  - New response header: add it under each relevant `responses.<status>.headers`.
  - New request header or query parameter: add it once under the root `parameters`, and `$ref` it from each operation.
    Match the wire name, location, required flag, type and `x-ms-client-name` to TypeSpec.
  - New operation: add the path and HTTP method under `x-ms-paths`.
  - New body property: add it to the existing model under `definitions`.
- Every `$ref` must resolve to a root `parameters` or `definitions` entry.
- Start from a clean worktree at the verified development base. The target
  handwritten file must already exist there. If it doesn't, the version-copy PR
  in step 4 is a prerequisite; never copy a version inside a feature branch.
- Apply the change as ordered [step commits](../SKILL.md#reviewable-step-commits). Finish
  one handwritten file before starting the next, so each file has its own
  commits. Skip a step that doesn't apply; don't create empty commits.
  1. **Declarations:** new root `parameters` or `definitions` entries only.
  2. **Request references:** `$ref` the new parameter from each in-scope
     operation, where the file declares comparable parameters.
  3. **Responses:** new headers or schema changes under each in-scope
     `responses.<status>`.
  4. **Operations and body properties:** new `x-ms-paths` entries or model
     properties, one commit per kind.
  5. **Exceptions:** an element that needs a different justification from the
     rest of its step, such as one with no direct TypeSpec counterpart or a
     structural addition that the step requires. Commit it separately, next to
     that step, with the justification.
  6. **Supporting files:** for example, new words in
     `specification/storage/cspell.yaml` if spell check flags them.
- To generate Java from it, point `input-file` in the package's Java Swagger README at the local file or the fork's raw
  GitHub URL, then run `autorest` from that package's `swagger` directory.
- Push to `origin`, then open the PR into the verified Swagger target: the STG
  integration base normally, or `main` for the confirmed post-beta/pre-GA route.
  Its description lists the step commits in order and how to verify each:

  ```powershell
  gh pr create --repo Azure/azure-rest-api-specs --base <swagger-target> --head <github-alias>:stg<N>/<feature-short-name>
  ```
