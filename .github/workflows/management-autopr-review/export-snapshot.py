import json
import os
from pathlib import Path, PurePosixPath
import re
import subprocess


AUTHORS = {"azure-sdk", "azure-sdk-automation[bot]", "app/azure-sdk-automation"}
TRUSTED_ASSOCIATIONS = {"OWNER", "MEMBER", "COLLABORATOR"}
LIMIT = 50_000_000
JAVA_TYPE = r"[A-Za-z_$][\w$]*"
LIST_RETURN = re.compile(rf"\b({JAVA_TYPE}(?:\.{JAVA_TYPE})*(?:\s*<[^;{{}}()]{{1,512}}>)?)\s+list[\w$]*\s*\(")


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


def review_history(repo, number, author):
    history = []
    endpoints = {
        "conversation": f"issues/{number}/comments",
        "review": f"pulls/{number}/reviews",
        "inline": f"pulls/{number}/comments",
    }
    for kind, endpoint in endpoints.items():
        for page in api_pages(f"repos/{repo}/{endpoint}?per_page=100"):
            for item in page:
                user = (item["user"] or {}).get("login")
                if (item["author_association"] not in TRUSTED_ASSOCIATIONS
                        and user not in {author, "github-actions[bot]"}):
                    continue
                history.append({"kind": kind, "author": user} | {
                    key: item[key] for key in (
                        "id", "in_reply_to_id", "pull_request_review_id", "path", "state",
                        "commit_id", "original_commit_id", "author_association", "body",
                        "created_at", "updated_at", "submitted_at", "html_url",
                    ) if key in item
                })
    return history


def export(pr_endpoint, repo, number, output):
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

        def check_size(name, size):
            if size > budget:
                raise ValueError(
                    f"Review snapshot exceeds the {LIMIT:,}-byte limit: "
                    f"{name} needs {size:,} bytes; {budget:,} bytes remain"
                )

        def write(name, data):
            nonlocal budget
            check_size(name, len(data))
            budget -= len(data)
            (output / name).write_bytes(data)

        modules = sorted({value for path in paths if (value := module(path))})
        supporting = [f"{folder}/{name}" for folder in modules
                      for name in ("pom.xml", "CHANGELOG.md", "ci.yml",
                                   f"src/main/resources/META-INF/{PurePosixPath(folder).name}_metadata.json")]
        candidates = sorted(set(supporting) | {
            path for path in paths if path.endswith((".java", "/pom.xml", "/CHANGELOG.md", "_metadata.json", "/ci.yml"))
        })
        evidence = {}
        return_models = {}
        partial = git("config", "--default", "false", "--get", "remote.origin.promisor").strip() == b"true"

        def export_files(files, collect_models=False):
            old, new = tree(merge_base, files), tree(head, files)
            for start in range(0, len(files), 32):
                batch = files[start:start + 32]
                if partial:
                    # Match Git's promisor fetch: object IDs are blobs, not negotiation tips.
                    objects = sorted({blobs[path] for path in batch for blobs in (old, new) if path in blobs})
                    if objects:
                        git("-c", "fetch.negotiationAlgorithm=noop", *fetch, "--quiet",
                            "--no-write-fetch-head", "origin", "--stdin",
                            input=("\n".join(objects) + "\n").encode())
                for path in batch:
                    entry = {}
                    i = len(evidence)
                    for label, oid in (("head", new.get(path)), ("base", old.get(path))):
                        if oid is None:
                            continue
                        if label == "base" and oid == new.get(path):
                            entry["base"] = entry["head"]
                            continue
                        check_size(f"{path} ({label})", int(git("cat-file", "-s", oid)))
                        name = f"{i}-{label}.txt"
                        data = git("cat-file", "blob", oid)
                        write(name, data)
                        entry[label] = name
                        folder = module(path)
                        if collect_models and label == "head" and folder and path.endswith(".java"):
                            for match in LIST_RETURN.findall(data.decode("utf-8", errors="replace")):
                                return_models.setdefault(folder, set()).update(re.findall(JAVA_TYPE, match))
                    evidence[path] = entry

        export_files(candidates, collect_models=True)
        sources = tree(head, [f"{folder}/src/main/java" for folder in return_models])
        export_files(sorted(path for path in sources if path not in evidence and path.endswith(".java")
                            and PurePosixPath(path).stem in return_models.get(module(path), ())))

        comments = review_history(repo, number, pr["user"]["login"])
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
    index = export(f"repos/{repo}/pulls/{number}", repo, number, Path(os.environ["SNAPSHOT_DIR"]))
    with open(os.environ["GITHUB_OUTPUT"], "a", encoding="utf-8") as outputs:
        print(f"head={index['head']}\nbase={index['base']}", file=outputs)


if __name__ == "__main__":
    main()
