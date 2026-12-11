---
name: find-package-skill
description: '**UTILITY SKILL** — Must be consulted before making changes under sdk/. Discovers service-level workflows and package-specific domain knowledge. WHEN: add feature to package; fix bug in package; modify package code; regenerate from typespec; change client library; work on a service release or development workflow.'
---

# Find Package Skill

Some SDK packages in this monorepo have **package-specific skills** — tribal
knowledge (architecture, data flows, type mappings, pitfalls) that prevents
common mistakes. Services can also have workflows shared across packages.
Before modifying an SDK package or running a service-wide workflow, check for
applicable skills using the steps below.

## How to Discover Package Skills

1. **Determine the package directory.** If you already know the file path you're
   modifying, extract the package directory from it (e.g., a file at
   `sdk/search/azure-search-documents/src/main/java/com/azure/search/documents/SearchClient.java`
   belongs to the package at `sdk/search/azure-search-documents/`). If you only
   have a package name, search for a matching directory under `sdk/` (package
   directories are named after the Maven artifactId, e.g.,
   `com.azure:azure-search-documents` → `sdk/search/azure-search-documents/`).
   For a service-wide task without a target package, use `sdk/<service>/`.

2. **Discover skill files** using the read-only helper, from the repository root:

   ```powershell
   pwsh -NoProfile -File eng\scripts\Get-PackageSkills.ps1 -Path <service-or-package-directory>
   ```

   It returns JSON with `serviceDirectory`, `packageDirectory`, `serviceSkills`,
   and `packageSkills`. The skill arrays contain sorted repository-relative
   paths from only the target service and package. Missing skill directories
   produce empty arrays; an invalid target is an error. Service-wide discovery
   does not scan individual packages. The helper does not load or execute skills.
   If PowerShell 7 is unavailable, use file tools to check the same two
   `.github/skills/<skill-name>/SKILL.md` locations without blocking discovery.

3. **Select service workflows.** Read the `name` and `description` frontmatter
   for `serviceSkills`, then load only matching skills and their linked references
   as needed. Choosing a workflow remains task-dependent; file discovery is
   deterministic. Do not load unrelated workflows.

4. **Load package guidance.** Read every `SKILL.md` in `packageSkills`. If a
   `references/` subdirectory exists next to a `SKILL.md`, read all files in it
   too for additional context. An empty array means no package-specific skill
   has been created yet; continue with any applicable service-level skills.
