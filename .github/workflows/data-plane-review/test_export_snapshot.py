import importlib.util
import json
from pathlib import Path
import subprocess
import tempfile
import unittest
from unittest.mock import patch


spec = importlib.util.spec_from_file_location("export_snapshot", Path(__file__).with_name("export-snapshot.py"))
snapshot = importlib.util.module_from_spec(spec)
spec.loader.exec_module(snapshot)
PACKAGE = "sdk/widgets/azure-widgets"
CLIENT = f"{PACKAGE}/src/main/java/WidgetClient.java"
MODEL = f"{PACKAGE}/src/main/java/Widget.java"
TEST = f"{PACKAGE}/src/test/java/WidgetClientTest.java"
SAMPLE = f"{PACKAGE}/src/samples/java/WidgetSample.java"
HELPER = f"{PACKAGE}/src/main/java/WidgetHelper.java"


class SnapshotTest(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.folder = Path(temp.name)
        self.repo = self.folder / "repo"
        self.repo.mkdir()
        self.git("init", "--quiet")
        self.git("config", "user.name", "Fixture")
        self.git("config", "user.email", "fixture@example.test")
        self.git("config", "remote.origin.url", self.repo.as_uri())
        self.write(CLIENT, "class WidgetClient {}\n")
        self.write(f"{PACKAGE}/README.md", "# Widget SDK\n")
        self.write("pom.xml", "<modules/>\n")
        for path in (TEST, SAMPLE, HELPER):
            self.write(path, f"class {Path(path).stem} {{}}\n")
        self.base = self.commit("base")
        self.write(CLIENT, "class WidgetClient { Widget get() { return null; } }\n")
        self.before = self.commit("first change")
        self.write(MODEL, "class Widget {}\n")
        self.head = self.commit("latest change")
        self.comments = []

    def git(self, *args):
        return snapshot.git(self.repo, *args).decode().strip()

    def write(self, name, data):
        path = self.repo / name
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(data, encoding="utf-8")

    def commit(self, title):
        self.git("add", ".")
        self.git("commit", "--quiet", "-m", title)
        return self.git("rev-parse", "HEAD")

    def api(self, endpoint, *args):
        if "/compare/" in endpoint:
            return {"merge_base_commit": {"sha": self.base}}
        if "/comments?" in endpoint:
            return [self.comments]
        return dict(number=1, head={"sha": self.head}, base={"sha": self.base, "ref": "main"},
                    draft=False, title="Fixture", body=None, user={"login": "fixture"})

    def export(self, publisher=None):
        output = self.folder / "snapshot"
        with patch.object(snapshot, "api", side_effect=self.api):
            snapshot.export(self.repo, output, "Azure/azure-sdk-for-java", 1, self.head, self.before, self.head,
                            publisher)
        return output, json.loads((output / "index.json").read_bytes())

    def test_missing_previous_review_covers_all_pr_changes(self):
        output, index = self.export()
        self.assertEqual("full", index["range_kind"])
        self.assertEqual({CLIENT, MODEL}, set(index["changed"]))
        self.assertIn("get()", (output / index["files"][CLIENT]["head"]).read_text())
        self.assertIn("WidgetClient {}", (output / index["files"][CLIENT]["base"]).read_text())
        self.assertIn(f"{PACKAGE}/README.md", index["files"])
        for path in (TEST, SAMPLE, HELPER):
            entry = index["files"][path]
            self.assertEqual(entry["head"], entry["base"])
            self.assertIn(Path(path).stem, (output / entry["head"]).read_text())

    def test_full_package_revert_keeps_prior_citation_for_reconciliation(self):
        self.git("rm", MODEL)
        self.write(CLIENT, "class WidgetClient {}\n")
        self.write("eng/fixture.txt", "engineering change\n")
        self.head = self.commit("undo SDK changes")
        self.comments = [{"user": {"login": "github-actions[bot]"},
                          "body": f"**[DP-METHOD-02] Example** -- `{CLIENT}:1`\n{snapshot.MARKER}"}]
        _, index = self.export()
        self.assertEqual([], index["packages"])
        self.assertEqual([], index["changed"])
        self.assertIn(CLIENT, index["previous_report"])
        self.assertEqual(index["files"][CLIENT]["base"], index["files"][CLIENT]["head"])

    def test_full_package_revert_recognizes_alternate_publisher_by_id(self):
        self.git("rm", MODEL)
        self.write(CLIENT, "class WidgetClient {}\n")
        self.head = self.commit("undo SDK changes")
        report = (f"**[DP-METHOD-02] Example** -- `{CLIENT}:1`\n"
                  f"**[DP-BUILD-02] Example** -- `pom.xml:1`\n{snapshot.MARKER}")
        self.comments = [
            {"user": {"id": 42, "login": "review-publisher"}, "body": report},
            {"user": {"id": 99, "login": "other-user"}, "body": f"{snapshot.MARKER}\nUntrusted report"},
        ]
        _, index = self.export(publisher=42)
        self.assertEqual([], index["packages"])
        self.assertEqual(report, index["previous_report"])
        self.assertEqual(index["files"][CLIENT]["base"], index["files"][CLIENT]["head"])
        self.assertEqual(index["files"]["pom.xml"]["base"], index["files"]["pom.xml"]["head"])

    def test_new_module_exports_pinned_registration_files_and_changes(self):
        module = "sdk/newservice/azure-newservice"
        changed = {
            f"{module}/pom.xml": "<artifactId>azure-newservice</artifactId>\n",
            "pom.xml": "<module>sdk/newservice/azure-newservice</module>\n",
            "sdk/newservice/pom.xml": "<module>azure-newservice</module>\n",
            "sdk/newservice/ci.yml": "trigger: none\n",
            "eng/scripts/aggregate_javadoc_configuration.txt": "sdk/newservice/azure-newservice\n",
            "eng/versioning/version_client.txt": "com.azure:azure-newservice;1.0.0-beta.1;1.0.0-beta.1\n",
            ".github/CODEOWNERS": "/sdk/newservice/ @Azure/newservice\n",
        }
        self.write("pom.client.xml", "<modules/>\n")
        self.base = self.commit("aggregate configuration")
        for path, body in changed.items():
            self.write(path, body)
        self.write("sdk/unrelated/ci.yml", "trigger: none\n")
        self.head = self.commit("add module and register it")
        output, index = self.export()
        self.assertEqual([module], index["packages"])
        self.assertEqual(set(changed), set(index["changed"]))
        diff = (output / "changes.diff").read_text()
        for path, body in changed.items():
            self.assertIn(f"+++ b/{path}\n", diff)
            self.assertEqual(body, (output / index["files"][path]["head"]).read_text())
        aggregate = index["files"]["pom.client.xml"]
        self.assertEqual(aggregate["head"], aggregate["base"])
        self.assertNotIn("sdk/unrelated/ci.yml", index["files"])

    def test_verified_prior_coverage_limits_new_findings_to_push(self):
        report = (f"_Automated review by Copilot. Reviewed `azure-widgets` at `{self.before}` against\n"
                  f"`{self.base}`. Advisory only._\n{snapshot.MARKER}")
        self.comments = [{"user": {"login": "github-actions[bot]"}, "body": report}]
        output, index = self.export()
        self.assertEqual("pushed", index["range_kind"])
        self.assertEqual([MODEL], index["changed"])
        self.assertIn(CLIENT, index["files"])
        self.assertNotIn(CLIENT, (output / "changes.diff").read_text())

    def test_stale_head_fails_before_export(self):
        with patch.object(snapshot, "api", side_effect=self.api), self.assertRaisesRegex(ValueError, "head moved"):
            snapshot.export(self.repo, self.folder / "snapshot", "Azure/azure-sdk-for-java", 1,
                            self.before, self.before, self.head)
        self.assertFalse((self.folder / "snapshot").exists())

    def test_size_limit_does_not_leave_a_publishable_index(self):
        with patch.object(snapshot, "LIMIT", 10), self.assertRaisesRegex(ValueError, "10-byte review snapshot limit"):
            self.export()
        self.assertFalse((self.folder / "snapshot" / "index.json").exists())
