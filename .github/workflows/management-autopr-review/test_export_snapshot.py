import importlib.util
import json
import os
from pathlib import Path
import subprocess
import tempfile
import unittest
from unittest.mock import patch


spec = importlib.util.spec_from_file_location("snapshot", Path(__file__).with_name("export-snapshot.py"))
snapshot = importlib.util.module_from_spec(spec)
spec.loader.exec_module(snapshot)
REPO = "Azure/azure-sdk-for-java"
MODULE = "sdk/test/azure-resourcemanager-test/"


class SnapshotTest(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.root = Path(temp.name)
        self.git("init", "--quiet")
        self.git("config", "user.name", "Fixture")
        self.git("config", "user.email", "fixture@example.com")
        self.change("Client.java", "base")
        self.change("pom.xml", "unchanged")
        self.base = self.commit()
        self.change("Client.java", "first")
        self.before = self.commit()
        self.change("generated/Implementation.java", "ignored")
        self.head = self.commit()

    def git(self, *args):
        return subprocess.check_output(["git", "-C", str(self.root), *args])

    def change(self, name, text):
        path = self.root / MODULE / name
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(text, encoding="utf-8")

    def commit(self):
        self.git("add", "sdk")
        self.git("commit", "--quiet", "-m", "fixture")
        return self.git("rev-parse", "HEAD").decode().strip()

    def export(self, **env):
        pr = {"number": 123, "draft": False, "title": "[AutoPR azure-resourcemanager-test]",
              "body": "Release plan", "user": {"login": "azure-sdk-automation[bot]"},
              "head": {"sha": self.head, "repo": {"full_name": REPO}},
              "base": {"sha": self.base, "repo": {"full_name": REPO}, "ref": "main"}}
        comments = [{"user": {"login": user}, "author_association": "NONE", "body": user,
                     "created_at": "", "updated_at": "", "html_url": ""}
                    for user in ("github-actions[bot]", "random-bot[bot]")]
        output = self.root / "snapshot"
        with patch.object(snapshot, "git", side_effect=lambda *args: self.git(*args) if args[0] != "fetch" else b""), \
                patch.object(snapshot, "api_pages", side_effect=lambda endpoint: [pr] if endpoint == "pr" else [comments]), \
                patch.dict(os.environ, env, clear=False):
            return snapshot.export("pr", "comments", REPO, 123, output)

    def test_exports_pinned_versions_and_excludes_generated_paths(self):
        index = self.export()
        self.assertTrue(index["java_gate"])
        self.assertEqual(index["changed"], [MODULE + "Client.java"])
        self.assertIn(MODULE + "pom.xml", index["files"])
        entry = index["files"][MODULE + "Client.java"]
        self.assertEqual((self.root / "snapshot" / entry["base"]).read_text(), "base")
        self.assertEqual((self.root / "snapshot" / entry["head"]).read_text(), "first")
        comments = json.loads((self.root / "snapshot" / "comments.json").read_text())
        self.assertEqual([item["author"] for item in comments], ["github-actions[bot]"])

    def test_synchronize_ignores_generated_only_push(self):
        index = self.export(PUSH_BEFORE=self.before, PUSH_AFTER=self.head)
        self.assertFalse(index["java_gate"])
        self.assertEqual([file.name for file in (self.root / "snapshot").iterdir()], ["index.json"])

    def test_rejects_moved_head(self):
        with self.assertRaisesRegex(ValueError, "head moved"):
            self.export(EVENT_HEAD=self.before)
