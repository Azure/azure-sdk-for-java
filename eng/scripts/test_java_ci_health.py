# Copyright (c) Microsoft Corporation. All rights reserved.
# Licensed under the MIT License.

from datetime import datetime, timezone
import unittest
from unittest.mock import Mock

from java_ci_health import DevOps, collect, inspect_run, pipeline_scope, summarize


START = datetime(2026, 12, 1, tzinfo=timezone.utc)
END = datetime(2026, 12, 2, tzinfo=timezone.utc)


def build(run_id, name="java - compute", result="failed", finish="2026-12-01T11:00:00Z"):
    return {"id": run_id, "definition": {"id": run_id, "name": name}, "result": result, "finishTime": finish}


def record(identifier, result, kind="Stage", parent=None, attempt=1, record_id=None):
    return {"id": record_id or identifier, "identifier": identifier, "name": identifier,
            "type": kind, "parentId": parent, "attempt": attempt, "result": result}


class JavaCiHealthTest(unittest.TestCase):
    def test_pipeline_scope_uses_definition_and_yaml(self):
        cases = [
            ("public", "java - pullrequest", "", "pr_ci"),
            ("public", "java - cosmos - ci", "sdk/cosmos/ci.yml", "other_public_java"),
            ("public", "java - spring - compatibility-tests", "", "test_or_perf"),
            ("internal", "java - cosmos - tests", "sdk/cosmos/tests.yml", "test_or_perf"),
            ("internal", "java - cosmos - tests-weekly", "sdk/cosmos/tests-weekly.yml", "test_or_perf"),
            ("internal", "java - cosmos - native", "sdk/cosmos/tests.native.yml", "test_or_perf"),
            ("internal", "java - core - perf", "sdk/core/ci.yml", "test_or_perf"),
            ("internal", "java - cosmos - spark", "sdk/cosmos/spark.yml", "test_or_perf"),
            ("internal", "java - cosmos - kafka", "sdk/cosmos/kafka.yml", "test_or_perf"),
            ("internal", "java - spring - cosmos", "sdk/spring/ci.cosmos.yml", "service"),
            ("internal", "java - loadtesting", "sdk/loadtesting/ci.yml", "service"),
            ("internal", "java - docindex", "eng/pipelines/docindex.yml", "tooling"),
            ("internal", "java - unknown", "", "missing_definition_yaml"),
        ]
        for project, name, path, expected in cases:
            with self.subTest(name=name):
                self.assertEqual(pipeline_scope(project, name, path), expected)

    def inspect(self, records, result="failed", scope="service"):
        api = Mock()
        api.timeline.return_value = records
        return inspect_run(api, "internal", build(1, result=result), scope, "sdk/compute/ci.yml")

    def test_build_failure_does_not_count_as_release_failure(self):
        run = self.inspect([
            record("Build", "failed"),
            record("Build.Analyze", "failed", "Job", "Build"),
            record("CheckPackageVersion", "failed", "Task", "Build.Analyze"),
            record("Signing", "skipped"),
            record("Release", "skipped"),
        ])
        self.assertEqual(run["group"], "service_build")
        self.assertEqual(summarize([run])["stageOutcomes"]["release"], {"skipped": 1})
        self.assertIn("CheckPackageVersion", [check["name"] for check in run["stages"][0]["failedChecks"]])

    def test_dev_feed_job_not_inferred_from_integration_stage(self):
        stages = [record("Build", "succeeded"), record("Integration", "succeeded")]
        for result, group in (("skipped", "service_build"), ("failed", "service_build_dev_feed")):
            with self.subTest(result=result):
                run = self.inspect(stages + [
                    record("Integration.PublishPackages.__default", result, "Job", "Integration"),
                ])
                self.assertEqual(run["group"], group)
                self.assertEqual(summarize([run])["stageOutcomes"]["dev_feed_publish"], {result: 1})

    def test_release_failure_counts_once_even_if_retry_records_are_present(self):
        for release_id in ("Release", "Release_Compute", "JavaAutoRelease"):
            with self.subTest(release_id=release_id):
                run = self.inspect([
                    record("Build", "succeeded"),
                    record("Signing", "succeeded"),
                    record(release_id, "failed", record_id="old"),
                    record(release_id, "failed", attempt=2, record_id="new"),
                ])
                self.assertEqual(run["group"], "service_build_release")
                self.assertEqual(summarize([run])["stageOutcomes"]["release"], {"failed": 1})
                self.assertEqual(next(stage for stage in run["stages"] if stage["phase"] == "release")["attempt"], 2)

    def test_missing_timeline_keeps_pr_counts_and_marks_service_unknown(self):
        runs = [self.inspect([], "succeeded", "pr_ci"), self.inspect([]),
                self.inspect([], "canceled"), self.inspect([], "partiallySucceeded")]
        self.assertEqual([run["group"] for run in runs], ["pr_ci", "unclassified", "unclassified", "unclassified"])
        summary = summarize(runs)
        self.assertEqual(summary["missingTimelines"], 4)
        self.assertEqual(summary["passRateDenominator"], 3)
        self.assertAlmostEqual(summary["passRate"], 1 / 3, places=6)

    def test_collect_excludes_out_of_scope_and_end_boundary_without_querying_timelines(self):
        api = Mock()
        records = {
            ("public", "build/builds"): [build(1, "java - pullrequest")],
            ("internal", "build/definitions"): [
                {"id": 2, "process": {"yamlFilename": "sdk/compute/ci.yml"}},
            ],
            ("internal", "build/builds"): [
                build(2), build(2), build(3, "java - compute - tests"), build(4, finish="2026-12-02T00:00:00Z"),
            ],
        }
        api.list.side_effect = lambda project, path, **params: records[project, path]
        api.timeline.return_value = [record("Build", "failed")]
        report = collect(api, START, END)
        self.assertEqual([run["id"] for run in report["runs"]], [2, 1])
        self.assertEqual(report["groups"]["pr_ci"]["total"], 1)
        self.assertEqual(report["groups"]["service_build"]["total"], 1)
        self.assertEqual([(item["reason"], item["total"]) for item in report["exclusions"]], [("test_or_perf", 1)])
        self.assertEqual(api.timeline.call_count, 2)

    def test_pagination_forwards_continuation_token(self):
        api = DevOps("not-a-token")
        api.get = Mock(side_effect=[({"value": [1]}, "page-2"), ({"value": [2]}, None)])
        self.assertEqual(list(api.list("internal", "build/builds")), [1, 2])
        self.assertEqual(api.get.call_args.kwargs, {"continuationToken": "page-2"})


if __name__ == "__main__":
    unittest.main()
