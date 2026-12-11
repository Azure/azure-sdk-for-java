# Patch Release Pipeline

The patch release pipeline releases dependency updates to azure-sdk-for-java Artifacts in preparation for release of the Azure Java SDK BOM (Bill of Materials). Package versions default to patch increments, with an opt-in minor increment when preparing a release.

## Choosing patch or minor versions

When running the prepare pipeline, set **Release as minor instead of patch**
(`IncrementMinorVersion`) to **true** if the dependency updates warrant minor
releases. The default is **false**, preserving patch release behavior.

The option applies to every package selected by the existing dependency analysis,
including packages selected because they depend on another package being released:

| Prepare option | Latest stable package version | Prepared release version |
| --- | --- | --- |
| `IncrementMinorVersion: false` (default) | `1.24.7` | `1.24.8` |
| `IncrementMinorVersion: true` | `1.24.7` | `1.25.0` |

## Opting in to Azure Identity

When running the prepare pipeline, set **Include azure-identity in patch
preparation** (`IncludeAzureIdentity`) to **true** to consider
`com.azure:azure-identity` for that run. The default is **false**. Enabling the
option does not force a release: the same dependency analysis determines
whether to prepare `azure-identity` as for other packages. If selected, it
follows the `IncrementMinorVersion` setting. The existing eligibility of
`azure-identity-broker` and `azure-identity-extensions` is unchanged.

## Prerequisites

The patch release pipeline differs from service directory pipelines in that the Artifacts list should change, every time, prior to this pipeline being run. The list of what Artifacts and external dependencies that needs updated, built, and released, to enable the BOM release, is computed by other Java scripts. The last part of this computation feeds in the computed artifacts list to the [Update-Artifacts-List-For-Patch-Release.ps1][update_for_release_script] script which, in turn, updates the [patch-release.yml][patch_release_yml] file's Artifacts and AdditionalModules lists. The prepare pipeline also removes entries from `external_dependencies.txt` that are not referenced by version-update markers in any POM file. The updated patch-release.yml should be checked in along with the version_client.txt, external_dependencies.txt, pom, CHANGELOG, README, and generated `patch-changelog.md` updates when prepping for the patch release.

### [Update-Artifacts-List-For-Patch-Release.ps1][update_for_release_script]

The script uses the powershell-yml module to load up all the ci.yml files in the repository to create a dictionary. It then uses the input project list to output the Artifacts and AdditionalModules into the YmlToUpdate with the correct metadata. For example; If a library had skipPublishDocMs: true it would be preserved here. There's one additional thing that's being done by the script which makes the Artifacts list it generates different from other ci.yml files and that's the addition of the ServiceDirectory on each Artifact. The reason for this is because there's common tooling that needs the ServiceDirectory as part of it's input. Things like README and Changelog verification are good examples.

  **arguments:**
    **SourcesDirectory** The root of the repository.
    **YmlToUpdate** The yml file to update. *This should be the [patch-release.yml][patch_release_yml] file for the patch release pipeline*.
    **IncrementMinorVersion** Use minor increments for selected artifacts.
    **IncludeAzureIdentity** Consider `com.azure:azure-identity` in addition to the artifacts in `patch_release_client.txt`.

**Example**:
```powershell
./eng/scripts/Update-Artifacts-List-For-Patch-Release.ps1 -SourcesDirectory . -YmlToUpdate eng/pipelines/patch-release.yml -IncludeAzureIdentity
```

### [patch-release.yml][patch_release_yml]

This is the yml file that belongs to the [java - patch-release][java_patch_release] pipeline. It's updated by running [Update-Artifacts-List-For-Patch-Release.ps1][update_for_release_script] and it's expected that this will be checked into the branch where the patch release is being prepped prior to running.

### [java - patch-release][java_patch_release] pipeline

The [java - patch-release][java_patch_release] pipeline is manual only. Its purpose is to release the dependency-update build prepared on the release branch, whether its package versions use patch or minor increments. The pipeline will build, analyze, verify and release the set of Artifacts that are in the patch-release.yml.

After package publication succeeds, the pipeline creates a merge-back PR against
`main`. It does not merge the patch release branch. The PR contains only:

- released dependency versions promoted into `eng/versioning/version_client.txt`,
  while keeping `main`'s current versions;
- the exact patch or minor release entries recorded in `patch-changelog.md`,
  including their pre-reversion dependency baselines; and
- `pom.xml` updates generated by
  `python eng/versioning/update_versions.py --skip-readme`.

Unreleased changelog sections always stay first, even when their versions are
lower than the released patch or minor version. Released entries are inserted in
descending semantic version order below the Unreleased sections.

If `main` already contains a newer dependency version, the merge-back keeps the
newer value. Source resets, README changes, `patch-changelog.md`, and all other
patch-branch changes are intentionally excluded.

### `patch-changelog.md`

The prepare pipeline generates `patch-changelog.md` at the repository root after
all patch artifacts have been prepared. Each entry records the artifact
coordinate, repository-relative changelog path, released patch or minor version, and the
exact markdown block generated for that release.

The pipeline passes its starting main commit as the required
`-DependencyVersionRef` to `New-PatchChangelog.ps1`. For each catalogued dependency,
the resolver reads its "from" version from the **dependency-version column** of
`eng/versioning/version_client.txt` at that immutable pre-reversion commit. It
matches dependencies by their full `groupId:artifactId` coordinates from the
package POM, not by artifact name alone.

Neither the current-version column nor changelog history is used to infer the
baseline. Missing Azure dependency baselines, prerelease baselines, and ambiguous
dependency coordinates fail generation explicitly. External dependencies absent
from `version_client.txt` retain their prepared "from" versions. Destination
versions are never changed. Merge-back preserves the manifest entry without
recalculating its baseline against newer content on `main`.

The file is committed to the patch release branch so the release pipeline can
consume deterministic changelog content. It is a transient release artifact and
must not be copied or merged into `main`.

### How build works in the patch build pipeline

Normal service directory pipelines are only concerned with the set of Artifacts that live within that service directory. Any interdependencies within that service directory use current versions of each other and any dependencies outside of that service directory use the dependency versions. When a artifacts from a service directory are released, the released version becomes the new dependency version and everything that depends on it gets the updated version. This is why monthly releases have a release order. The From Source runs, which are part of every test matrix, is how we know this process works.

The patch-release pipeline utilizes the same tools that the From Source runs use. The repository is prepped in such a way that everything is built from source, regardless of the service directory. This is what allows us to release a set of Artifacts, regardless of their original service directories, to be released as part of the same release job instead of having to order the releases.

## What the patch release pipeline does and doesn't do

**Release verifications are done in the AnalyzeAndVerify Job.** In the patch-release pipeline, verifications normally done as part of the release task in service directories pipelines are now being done as part of the AnalyzeAndVerify job. This can be done since there's no ambiguity as to whether or not the artifacts are going to be released.

**Testing is not done in the patch-release pipeline.** Unlike service directory pipelines, there are no tests being run. We have a highly customizable test matrix which many service directories have made changes to. Because of this, it's nearly impossible to rectify a test matrix for a set of artifacts that spans the entire repository. There is a mitigation for this; as part of the preparation for patch release versions, POM, CHANGELOG, README, and patch changelog manifest files all need to be updated. These updates will cause each individual service directory pipeline to get run as part of the process for the update PR. In between the update PR and kicking off the patch-release pipeline, there should be no outside changes that aren't related to the aforementioned update. The matrix of FromSource and non-FromSource runs should provide enough verification. We already make the same assumptions when we release service directory, update the dependency version and then release a service directory that depends on what was previously released.

## Testing changes/updates to the patch-release pipeline

The merge-back path requires a prepared patch branch containing
`patch-changelog.md`. Run the prepare pipeline with the intended test artifact
set, then run the patch release pipeline from that branch with
**TestPipeline** set to **true**. The test parameter keeps the existing
test-package behavior and automatically closes the generated merge-back PR.
Exercise both the default patch preparation and preparation with
**IncrementMinorVersion** set to **true** when validating this option. Do not use
production packages to test publication.

<!-- LINKS -->
[java_patch_release]: https://dev.azure.com/azure-sdk/internal/_build?definitionId=5015&_a=summary
[update_for_release_script]: https://github.com/Azure/azure-sdk-for-java/blob/main/eng/scripts/Update-Artifacts-List-For-Patch-Release.ps1
[patch_release_yml]: https://github.com/Azure/azure-sdk-for-java/blob/main/eng/pipelines/patch-release.yml
