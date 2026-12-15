import json
import os
from pathlib import Path, PurePosixPath
import re
import subprocess


AUTHORS = {"azure-sdk", "azure-sdk-automation[bot]", "app/azure-sdk-automation"}
TRUSTED_ASSOCIATIONS = {"OWNER", "MEMBER", "COLLABORATOR"}
LIMIT = 5_000_000


def git(*args, input=None):
    return subprocess.check_output(["git", "--literal-pathspecs", *args], input=input)


def api_pages(endpoint):
    return json.loads(subprocess.check_output(
        ["gh", "api", "--paginate", "--slurp", endpoint]
    ))


def sha(value):
    if not re.fullmatch(r"[0-9a-f]{40}", value) or value == "0" * 40:
        raise ValueError("Expected a complete nonzero commit SHA")
    return value


def reviewable(path):
    return "generated" not in re.split(r"[/\\]", path)


def changed_paths(base, head):
    return [path for path in git(
        "diff", "--no-ext-diff", "--no-textconv", "--no-renames", "--name-only", "-z", base, head
    ).decode().split("\0") if path and reviewable(path)]


def module(path):
    parts = PurePosixPath(path).parts
    if len(parts) >= 3 and parts[0] == "sdk" and parts[2].startswith("azure-resourcemanager-"):
        return "/".join(parts[:3])
    return None


def tree(revision, paths):
    if not paths:
        return {}
    entries = git("ls-tree", "-r", "-z", revision, "--", *paths).decode().split("\0")
    return {path: oid for entry in entries if entry
            for attributes, path in [entry.split("\t", 1)]
            for mode, kind, oid in [attributes.split()]
            if kind == "blob" and mode in {"100644", "100755"} and reviewable(path)}


def export(pr_endpoint, comments_endpoint, repo, number, output):
    def read_pr():
        pages = api_pages(pr_endpoint)
        if len(pages) != 1:
            raise ValueError("Expected one PR")
        return pages[0]

    pr = read_pr()
    if (pr["number"] != number or pr["draft"] or pr["base"]["ref"] != "main"
            or pr["base"]["repo"]["full_name"] != repo or pr["head"]["repo"]["full_name"] != repo
            or "[AutoPR azure-resourcemanager-" not in pr["title"] or pr["user"]["login"] not in AUTHORS):
        raise ValueError("PR does not meet the management AutoPR eligibility rules")
    head, base = sha(pr["head"]["sha"]), sha(pr["base"]["sha"])
    expected_head = os.environ.get("EVENT_HEAD", "")
    if expected_head and head != sha(expected_head):
        raise ValueError("PR head moved before snapshot export")
    before = os.environ.get("PUSH_BEFORE", "")
    if before and sha(os.environ["PUSH_AFTER"]) != head:
        raise ValueError("Push range does not end at the PR head")
    revisions = [base, head] + ([sha(before)] if before else [])
    fetch = ["fetch", "--no-tags", "--no-recurse-submodules", "--filter=blob:none"]
    shallow = git("rev-parse", "--is-shallow-repository").strip() == b"true"
    git(*fetch, *(["--deepen=128"] if shallow else []), "origin", *revisions)
    try:
        merge_base = sha(git("merge-base", base, head).decode().strip())
    except subprocess.CalledProcessError:
        if git("rev-parse", "--is-shallow-repository").strip() != b"true":
            raise
        git(*fetch, "--unshallow", "origin", *revisions)
        merge_base = sha(git("merge-base", base, head).decode().strip())
    paths = changed_paths(merge_base, head)
    pushed = changed_paths(before, head) if before else paths
    eligible = any(path.endswith(".java") for path in pushed)
    index = {"number": number, "head": head, "base": base, "java_gate": eligible}
    output.mkdir()
    if eligible:
        budget = LIMIT

        def write(name, data):
            nonlocal budget
            budget -= len(data)
            if budget < 0:
                raise ValueError("Review snapshot exceeds the size limit")
            (output / name).write_bytes(data)

        modules = sorted({value for path in paths if (value := module(path))})
        supporting = [f"{folder}/{name}" for folder in modules
                      for name in ("pom.xml", "CHANGELOG.md", "_metadata.json", "ci.yml")]
        candidates = sorted(set(supporting) | {
            path for path in paths if path.endswith((".java", "/pom.xml", "/CHANGELOG.md", "/_metadata.json", "/ci.yml"))
        })
        old, new = tree(merge_base, candidates), tree(head, candidates)
        evidence = {}
        partial = git("config", "--default", "false", "--get", "remote.origin.promisor").strip() == b"true"
        for start in range(0, len(candidates), 32):
            batch = candidates[start:start + 32]
            if partial:
                # Match Git's promisor fetch: object IDs are blobs, not negotiation tips.
                objects = sorted({blobs[path] for path in batch for blobs in (old, new) if path in blobs})
                if objects:
                    git("-c", "fetch.negotiationAlgorithm=noop", *fetch, "--quiet",
                        "--no-write-fetch-head", "origin", "--stdin",
                        input=("\n".join(objects) + "\n").encode())
            for i, path in enumerate(batch, start):
                entry = {}
                for label, blobs in (("base", old), ("head", new)):
                    if path in blobs:
                        oid = blobs[path]
                        if int(git("cat-file", "-s", oid)) > budget:
                            raise ValueError("Review snapshot exceeds the size limit")
                        name = f"{i}-{label}.txt"
                        write(name, git("cat-file", "blob", oid))
                        entry[label] = name
                evidence[path] = entry

        comments = []
        for page in api_pages(comments_endpoint):
            for item in page:
                user = (item["user"] or {}).get("login")
                if (item["author_association"] in TRUSTED_ASSOCIATIONS
                        or user == pr["user"]["login"] or user == "github-actions[bot]"):
                    comments.append({key: item[key] for key in
                                     ("author_association", "body", "created_at", "updated_at", "html_url")}
                                    | {"author": user})
        current = read_pr()
        if any(current[key]["sha"] != pr[key]["sha"] for key in ("head", "base")):
            raise ValueError("PR changed during snapshot export")
        index.update(title=pr["title"], author=pr["user"]["login"],
                     draft=pr["draft"], base_ref=pr["base"]["ref"], repository=repo,
                     changed=paths, modules=modules, files=evidence, body=pr["body"])
        write("comments.json", json.dumps(comments, indent=2).encode())
        write("index.json", json.dumps(index, indent=2).encode())
    else:
        (output / "index.json").write_text(json.dumps(index), encoding="utf-8")
    return index


def main():
    repo = os.environ["GITHUB_REPOSITORY"]
    number = int(os.environ["PR_NUMBER"])
    if repo.lower() != "azure/azure-sdk-for-java" or number < 1:
        raise ValueError("Expected an Azure SDK for Java PR number")
    index = export(f"repos/{repo}/pulls/{number}", f"repos/{repo}/issues/{number}/comments?per_page=100",
                   repo, number, Path(os.environ["SNAPSHOT_DIR"]))
    with open(os.environ["GITHUB_OUTPUT"], "a", encoding="utf-8") as outputs:
        print(f"head={index['head']}\nbase={index['base']}", file=outputs)


if __name__ == "__main__":
    main()
