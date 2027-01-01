# Copyright (c) Microsoft Corporation. All rights reserved.
# Licensed under the MIT License.

"""Summarize completed Azure SDK for Java CI runs from Azure DevOps."""

import argparse
from concurrent.futures import ThreadPoolExecutor
from datetime import date, datetime, time, timedelta, timezone
from http.client import IncompleteRead
import json
import re
import shutil
import subprocess
import sys
from time import sleep
from urllib.error import HTTPError, URLError
from urllib.parse import urlencode
from urllib.request import HTTPRedirectHandler, Request, build_opener


ORG = "https://dev.azure.com/azure-sdk"
REPOSITORY = {"repositoryId": "Azure/azure-sdk-for-java", "repositoryType": "GitHub"}
GROUPS = ("pr_ci", "service_build", "service_build_dev_feed", "service_build_release", "unclassified")
OUTCOMES = ("succeeded", "partiallySucceeded", "failed", "canceled", "unknown")
PHASES = ("build", "release_preparation", "dev_feed_publish", "release", "other")
TEST_OR_PERF = re.compile(r"(?:^|[ ._-])(?:tests?|perf)(?=$|[ ._-])", re.IGNORECASE)
INTEGRATION_TEST_YAML = {"sdk/cosmos/kafka.yml", "sdk/cosmos/spark.yml"}


class NoRedirect(HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        return None


class DevOps:
    def __init__(self, token):
        self.token = token

    def get(self, project, path, **params):
        url = f"{ORG}/{project}/_apis/{path}?{urlencode({'api-version': '7.1', **params})}"
        request = Request(url, headers={"Authorization": f"Bearer {self.token}", "Accept": "application/json"})
        for attempt in range(3):
            try:
                with build_opener(NoRedirect()).open(request, timeout=30) as response:
                    return (None if response.status == 204 else json.load(response),
                            response.headers.get("x-ms-continuationtoken"))
            except HTTPError as error:
                if error.code not in (429, 500, 502, 503, 504) or attempt == 2:
                    raise
                retry_after = error.headers.get("Retry-After", "")
                sleep(min(int(retry_after), 60) if retry_after.isdigit() else 2 ** attempt)
            except (URLError, TimeoutError, IncompleteRead):
                if attempt == 2:
                    raise
                sleep(2 ** attempt)

    def list(self, project, path, **params):
        cursors = set()
        while True:
            page, cursor = self.get(project, path, **params)
            yield from page["value"]
            if not cursor:
                return
            if cursor in cursors:
                raise ValueError(f"Repeated continuation token for {project}/{path}")
            cursors.add(cursor)
            params["continuationToken"] = cursor

    def timeline(self, project, run_id):
        try:
            body, _ = self.get(project, f"build/builds/{run_id}/timeline")
        except HTTPError as error:
            if error.code == 404:
                return []
            raise
        return body.get("records", []) if body else []


def azure_cli_token():
    az = shutil.which("az")
    if not az:
        raise ValueError("Azure CLI is required; run the report where az is installed.")
    result = subprocess.run(
        [az, "account", "get-access-token", "--resource", "499b84ac-1321-427f-aa17-267ca6975798",
         "--query", "accessToken", "--output", "tsv", "--only-show-errors"],
        capture_output=True, text=True, timeout=60, check=False,
    )
    if result.returncode or not result.stdout.strip():
        if "AADSTS530084" in result.stderr:
            raise ValueError("Azure DevOps token blocked by Conditional Access (AADSTS530084).")
        if "az login" in result.stderr:
            raise ValueError("Azure CLI sign-in is required. Sign in through the browser, then rerun.")
        raise ValueError("Azure CLI could not obtain a DevOps token. Check Azure CLI authentication and policy.")
    return result.stdout.strip()


def pipeline_scope(project, name, yaml_path):
    if project == "public" and name == "java - pullrequest":
        return "pr_ci"
    if not name.startswith("java - "):
        return "not_java"
    service_parts = name.split(" - ")[2:]
    if (any(TEST_OR_PERF.search(part) for part in service_parts)
            or TEST_OR_PERF.search(yaml_path.rsplit("/", 1)[-1])
            or yaml_path in INTEGRATION_TEST_YAML):
        return "test_or_perf"
    if project != "internal":
        return "other_public_java"
    if not yaml_path:
        return "missing_definition_yaml"
    return "service" if yaml_path.startswith("sdk/") else "tooling"


def stage_phase(identifier):
    stage = identifier.casefold()
    if stage == "build":
        return "build"
    if stage in ("signing", "autoreleaseprepare"):
        return "release_preparation"
    if stage in ("release", "javaautorelease") or stage.startswith("release_"):
        return "release"
    return "other"


def latest_attempts(records):
    selected = {}
    for record in records:
        key = record.get("identifier") or record["id"]
        if key not in selected or record.get("attempt", 1) > selected[key].get("attempt", 1):
            selected[key] = record
    return sorted(selected.values(), key=lambda record: (record.get("identifier") or record["id"]))


def timeline_details(records):
    children = {}
    for record in records:
        children.setdefault(record.get("parentId"), []).append(record)

    def descendants(record):
        for child in latest_attempts(children.get(record["id"], [])):
            yield child
            yield from descendants(child)

    stages = []
    for stage in latest_attempts(r for r in records if r["type"] == "Stage"):
        identifier = stage.get("identifier") or stage["name"]
        related = list(descendants(stage))
        stages.append(stage_details(stage, identifier, stage_phase(identifier), related))
        if identifier.casefold() == "integration":
            # Integration can succeed even when all of its jobs were skipped.
            for job in related:
                job_id = job.get("identifier", "")
                if job["type"] == "Job" and job_id.casefold().split(".")[1:2] == ["publishpackages"]:
                    stages.append(stage_details(job, job_id, "dev_feed_publish", list(descendants(job))))
    return stages


def stage_details(record, identifier, phase, descendants):
    result = record.get("result") or "unknown"
    ran = result != "skipped" and (bool(record.get("startTime"))
                                   or result in ("succeeded", "succeededWithIssues", "failed"))
    failed_checks = [
        {"type": child["type"], "name": child["name"], "identifier": child.get("identifier")}
        for child in descendants
        if child["type"] in ("Job", "Task") and child.get("result") == "failed"
    ]
    return {"identifier": identifier, "phase": phase, "result": result, "ran": ran,
            "attempt": record.get("attempt", 1), "failedChecks": failed_checks}


def inspect_run(devops, project, build, scope, yaml_path):
    stages = timeline_details(devops.timeline(project, build["id"]))
    if scope == "pr_ci":
        group = scope
    elif not stages or not any(stage["phase"] == "build" for stage in stages):
        group = "unclassified"
    elif any(stage["ran"] and stage["phase"] == "release" for stage in stages):
        group = "service_build_release"
    elif any(stage["ran"] and stage["phase"] == "dev_feed_publish" for stage in stages):
        group = "service_build_dev_feed"
    else:
        group = "service_build"
    result = build.get("result")
    return {
        "project": project,
        "id": build["id"],
        "url": f"{ORG}/{project}/_build/results?buildId={build['id']}",
        "definitionId": build["definition"]["id"],
        "definition": build["definition"]["name"],
        "yaml": yaml_path or None,
        "reason": build.get("reason"),
        "sourceBranch": build.get("sourceBranch"),
        "finishTime": build["finishTime"],
        "result": result if result in OUTCOMES else "unknown",
        "group": group,
        "timelineAvailable": bool(stages),
        "stages": stages,
    }


def summarize(runs):
    outcomes = dict.fromkeys(OUTCOMES, 0)
    phases = {phase: {} for phase in PHASES}
    for run in runs:
        outcomes[run["result"]] += 1
        for stage in run["stages"]:
            phase = phases[stage["phase"]]
            result = stage["result"]
            phase[result] = phase.get(result, 0) + 1
    denominator = outcomes["succeeded"] + outcomes["partiallySucceeded"] + outcomes["failed"]
    return {
        "total": len(runs),
        "outcomes": outcomes,
        "passRateDenominator": denominator,
        "passRate": round(outcomes["succeeded"] / denominator, 6) if denominator else None,
        "missingTimelines": sum(not run["timelineAvailable"] for run in runs),
        "stageOutcomes": phases,
    }


def instant(value):
    return datetime.fromisoformat(value.replace("Z", "+00:00"))


def collect(devops, start, end):
    selected = []
    excluded = {}
    for project in ("public", "internal"):
        paths = {}
        if project == "internal":
            definitions = devops.list(project, "build/definitions", **REPOSITORY, name="java*",
                                      includeAllProperties="true", **{"$top": 1000})
            paths = {d["id"]: (d.get("process", {}).get("yamlFilename") or "").lstrip("/") for d in definitions}
        builds = devops.list(project, "build/builds", **REPOSITORY, statusFilter="completed",
                             minTime=start.isoformat(), maxTime=end.isoformat(),
                             queryOrder="finishTimeDescending", **{"$top": 1000})
        seen = set()
        for build in builds:
            if build["id"] in seen or not start <= instant(build["finishTime"]) < end:
                continue
            seen.add(build["id"])
            definition = build["definition"]
            yaml_path = paths.get(definition["id"], "")
            scope = pipeline_scope(project, definition["name"], yaml_path)
            if scope in ("pr_ci", "service"):
                selected.append((project, build, scope, yaml_path))
            else:
                key = (scope, project, definition["id"], definition["name"])
                excluded[key] = excluded.get(key, 0) + 1

    with ThreadPoolExecutor(max_workers=8) as pool:
        runs = list(pool.map(lambda item: inspect_run(devops, *item), selected))
    runs.sort(key=lambda run: (instant(run["finishTime"]), run["project"], run["id"]))
    per_definition = {}
    for run in runs:
        key = run["project"], run["definitionId"], run["definition"], run["group"]
        per_definition.setdefault(key, []).append(run)
    return {
        "schemaVersion": 1,
        "window": {"startUtc": start.isoformat(), "endExclusiveUtc": end.isoformat()},
        "totals": summarize(runs),
        "groups": {group: summarize([run for run in runs if run["group"] == group]) for group in GROUPS},
        "definitions": [
            {"project": project, "definitionId": definition_id, "definition": name, "group": group,
             **summarize(items)}
            for (project, definition_id, name, group), items in sorted(per_definition.items())
        ],
        "exclusions": [
            {"reason": reason, "project": project, "definitionId": definition_id, "definition": name, "total": total}
            for (reason, project, definition_id, name), total in sorted(excluded.items())
        ],
        "runs": runs,
    }


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--date", type=date.fromisoformat, help="Single UTC day (default: yesterday).")
    parser.add_argument("--start-date", type=date.fromisoformat, help="First UTC day, inclusive.")
    parser.add_argument("--end-date", type=date.fromisoformat, help="Last UTC day, inclusive.")
    args = parser.parse_args(argv)
    if bool(args.start_date) != bool(args.end_date):
        parser.error("--start-date and --end-date must be supplied together")
    if args.date and args.start_date:
        parser.error("--date cannot be combined with a date range")
    first = args.date or args.start_date or (datetime.now(timezone.utc).date() - timedelta(days=1))
    last = args.end_date or first
    if last < first or last == date.max:
        parser.error("Choose an end date on or after the start and before 9999-12-31.")
    start = datetime.combine(first, time.min, timezone.utc)
    end = datetime.combine(last + timedelta(days=1), time.min, timezone.utc)
    try:
        report = collect(DevOps(azure_cli_token()), start, end)
    except HTTPError as error:
        print(f"Azure DevOps request failed (HTTP {error.code}); no partial report emitted.", file=sys.stderr)
        return 1
    except (OSError, ValueError, KeyError, IncompleteRead, subprocess.TimeoutExpired) as error:
        print(f"Unable to collect CI health data: {error}", file=sys.stderr)
        return 1
    print(json.dumps(report, indent=2))
    return 0


if __name__ == "__main__":
    sys.exit(main())
