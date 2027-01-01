import argparse
import json
import os
from pathlib import Path, PurePosixPath
import re
import subprocess


LIMIT = 50_000_000
MARKER = "<!-- data-plane-review -->"
ROOT_REGISTRATIONS = {
    "pom.xml", "pom.client.xml", "eng/scripts/aggregate_javadoc_configuration.txt",
    "eng/versioning/version_client.txt", ".github/CODEOWNERS",
}
SERVICE_REGISTRATIONS = {"pom.xml", "ci.yml"}


def git(root, *args):
    return subprocess.check_output(["git", "-C", root, "--literal-pathspecs", *args])


def api(endpoint, *args):
    return json.loads(subprocess.check_output(["gh", "api", endpoint, *args]))


def sha(value):
    if not re.fullmatch(r"[0-9a-f]{40}", value) or value == "0" * 40:
        raise ValueError("Expected a complete nonzero commit SHA")
    return value


def package(path):
    parts = PurePosixPath(path).parts
    if (len(parts) >= 4 and parts[0] == "sdk" and parts[1] != "spring"
            and not parts[2].startswith("azure-resourcemanager-")):
        return "/".join(parts[:3])
    return None


def registration(path):
    parts = PurePosixPath(path).parts
    return path in ROOT_REGISTRATIONS or (
        len(parts) == 3 and parts[0] == "sdk" and parts[1] != "spring" and parts[2] in SERVICE_REGISTRATIONS
    )


def tree(root, revision, paths):
    if not paths:
        return {}
    entries = git(root, "ls-tree", "-r", "-z", revision, "--", *paths).decode().split("\0")
    return {path: oid for entry in entries if entry
            for attributes, path in [entry.split("\t", 1)]
            for mode, kind, oid in [attributes.split()]
            if kind == "blob" and mode in {"100644", "100755"}}


def review_base(merge_base, base, before, previous):
    if before and previous:
        match = re.search(r"^_Automated review by Copilot\. Reviewed `[^`\n]+` at `([0-9a-f]{40})`"
                          r" against\s+`([0-9a-f]{40})`\.", previous, re.MULTILINE)
        if match and match.groups() == (before, base):
            return before
    return merge_base


def export(root, output, repository, number, expected_head, before, after, configured_publisher=None):
    endpoint = f"repos/{repository}/pulls/{number}"
    pr = api(endpoint)
    if pr["number"] != number or pr["draft"] or pr["base"]["ref"] != "main":
        raise ValueError("PR does not meet the data-plane review scope")
    head, base = sha(pr["head"]["sha"]), sha(pr["base"]["sha"])
    if (expected_head and sha(expected_head) != head) or (before and sha(after) != head):
        raise ValueError("PR head moved before snapshot export")
    if git(root, "rev-parse", "HEAD").decode().strip() != head:
        raise ValueError("The PR checkout does not match the snapshot head")

    comparison = api(f"repos/{repository}/compare/{base}...{head}?per_page=1")
    merge_base = sha(comparison["merge_base_commit"]["sha"])
    comments = api(f"repos/{repository}/issues/{number}/comments?per_page=100", "--paginate", "--slurp")
    def trusted_author(comment):
        user = comment["user"] or {}
        return user.get("login") == "github-actions[bot]" or (
            configured_publisher is not None and user.get("id") == configured_publisher
        )

    previous = next((comment["body"] for page in reversed(comments) for comment in reversed(page)
                     if trusted_author(comment) and MARKER in (comment["body"] or "")), None)
    start = review_base(merge_base, base, sha(before) if before else None, previous)
    git(root, "fetch", "--no-tags", "--no-recurse-submodules", "--filter=blob:none",
        "--depth=1", "origin", *sorted({start, merge_base}))

    def changes(start_revision):
        return git(root, "diff", "--no-ext-diff", "--no-textconv", "--no-renames",
                   "--name-only", "-z", start_revision, head).decode().rstrip("\0").split("\0")

    pr_changes = set(changes(merge_base))
    packages = sorted({module for path in pr_changes if (module := package(path))})
    registrations = set()
    if packages:
        registrations.update(ROOT_REGISTRATIONS)
        registrations.update(f"{module.rsplit('/', 1)[0]}/{name}"
                             for module in packages for name in SERVICE_REGISTRATIONS)
    prior_paths = {path for path in re.findall(r"`([^`\n]+):\d+`", previous or "")
                   if package(path) or registration(path)}
    full = sorted(path for path in pr_changes if package(path) or path in registrations or path in prior_paths)
    changed = sorted(set(changes(start)) & set(full))
    evidence_paths = sorted(set(packages) | registrations | prior_paths)
    current_files = tree(root, head, evidence_paths)
    old_files = tree(root, merge_base, evidence_paths)
    output.mkdir()
    used = 0

    def write(name, data):
        nonlocal used
        used += len(data)
        if used > LIMIT:
            raise ValueError(f"{name} exceeds the {LIMIT:,}-byte review snapshot limit ({used:,} bytes)")
        (output / name).write_bytes(data)

    evidence = {}
    relevant = registrations | prior_paths | {
        path for path in full if path.endswith((".java", ".md", ".xml", ".tsp", ".yml", ".yaml", "_metadata.json"))
    }
    relevant.update(path for path in current_files if package(path) in packages and (
        path.rsplit("/", 1)[0] in packages and path.endswith((".xml", ".md", ".yml", ".yaml"))
        or path.endswith(".java") and (
            "/src/main/java/" in path
            or any(segment in path for segment in ("/src/test/", "/src/samples/", "/customization/"))
            and "generated" not in PurePosixPath(path).parts
        )
        or path.endswith("_metadata.json")
    ))

    for path in sorted(relevant):
        entry = {}
        for side, blobs in (("head", current_files), ("base", old_files)):
            oid = blobs.get(path)
            if not oid:
                continue
            if side == "base" and oid == current_files.get(path):
                entry[side] = entry["head"]
                continue
            name = f"{len(evidence)}-{side}.txt"
            if used + int(git(root, "cat-file", "-s", oid)) > LIMIT:
                raise ValueError(f"{path} exceeds the {LIMIT:,}-byte review snapshot limit")
            write(name, git(root, "cat-file", "blob", oid))
            entry[side] = name
        if entry:
            evidence[path] = entry

    diff_paths = [path for path in changed if path in evidence]
    if diff_paths:
        write("changes.diff", git(root, "diff", "--no-ext-diff", "--no-textconv", "--no-renames",
                                  "--unified=0", start, head, "--", *diff_paths))
    current = api(endpoint)
    if current["head"]["sha"] != head or current["base"]["sha"] != base or current["draft"]:
        raise ValueError("PR changed during snapshot export")
    index = dict(repository=repository, number=number, head=head, base=base, merge_base=merge_base,
                 range_start=start, range_kind="pushed" if start != merge_base else "full",
                 packages=packages, changed=changed, pr_changed=full, files=evidence,
                 package_files=sorted(path for path in current_files if package(path) in packages),
                 title=pr["title"], author=pr["user"]["login"],
                 body=pr["body"], previous_report=previous)
    write("index.json", json.dumps(index, indent=2).encode())


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("checkout", type=Path)
    parser.add_argument("output", type=Path)
    args = parser.parse_args()
    configured_publisher = os.environ.get("DATA_PLANE_REVIEW_PUBLISHER_ID")
    export(args.checkout, args.output, os.environ["DATA_PLANE_REVIEW_REPOSITORY"],
           int(os.environ["DATA_PLANE_REVIEW_PR_NUMBER"]), os.environ.get("EVENT_HEAD", ""),
           os.environ.get("PUSH_BEFORE", ""), os.environ.get("PUSH_AFTER", ""),
           int(configured_publisher) if configured_publisher else None)
