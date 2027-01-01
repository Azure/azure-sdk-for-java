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

    def export(self, reviews=(), inline=(), **env):
        pr = {"number": 123, "draft": False, "title": "[AutoPR azure-resourcemanager-test]",
              "body": "Release plan", "user": {"login": "azure-sdk-automation[bot]"},
              "head": {"sha": self.head, "repo": {"full_name": REPO}},
              "base": {"sha": self.base, "repo": {"full_name": REPO}, "ref": "main"}}
        comments = [{"user": {"login": user}, "author_association": "NONE", "body": user,
                     "created_at": "", "updated_at": "", "html_url": ""}
                    for user in ("github-actions[bot]", "random-bot[bot]")]
        output = self.root / "snapshot"
        responses = {"pr": [pr], f"repos/{REPO}/issues/123/comments?per_page=100": [comments],
                     f"repos/{REPO}/pulls/123/reviews?per_page=100": [reviews],
                     f"repos/{REPO}/pulls/123/comments?per_page=100": [inline]}
        with patch.object(snapshot, "git", side_effect=lambda *args: self.git(*args) if args[0] != "fetch" else b""), \
                patch.object(snapshot, "api_pages", side_effect=responses.__getitem__), \
                patch.dict(os.environ, env, clear=False):
            return snapshot.export("pr", REPO, 123, output)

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

    def test_exports_snapshot_larger_than_five_megabytes(self):
        content = " " * 5_000_001
        self.change("Client.java", content)
        self.head = self.commit()

        index = self.export()
        entry = index["files"][MODULE + "Client.java"]
        self.assertEqual((self.root / "snapshot" / entry["head"]).read_bytes(), content.encode())

    def test_rejects_file_exceeding_remaining_budget(self):
        with patch.object(snapshot, "LIMIT", 8), self.assertRaisesRegex(
                ValueError, r"8-byte limit: .*Client\.java \(base\) needs 4 bytes; 3 bytes remain"):
            self.export()

    def test_applies_snapshot_budget_to_comments(self):
        with patch.object(snapshot, "LIMIT", 64), self.assertRaisesRegex(
                ValueError, r"64-byte limit: comments\.json needs \d+ bytes; \d+ bytes remain"):
            self.export()

    def test_includes_metadata_and_unchanged_list_return_model(self):
        metadata = "src/main/resources/META-INF/azure-resourcemanager-test_metadata.json"
        model = "src/main/java/example/ExistingResponse.java"
        self.change(metadata, '{"apiVersions":["2026-01-01-preview"]}')
        self.change(model, "class ExistingResponse { List<Item> value; }")
        self.change("src/main/java/example/Unreferenced.java", "class Unreferenced {}")
        self.base = self.commit()
        self.change("Client.java", "public ExistingResponse listItems() { return null; }")
        self.head = self.commit()

        index = self.export()
        files = index["files"]
        self.assertNotIn(MODULE + model, index["changed"])
        self.assertNotIn(MODULE + "src/main/java/example/Unreferenced.java", files)
        self.assertIn("preview", (self.root / "snapshot" / files[MODULE + metadata]["head"]).read_text())
        self.assertIn("List<Item> value", (self.root / "snapshot" / files[MODULE + model]["head"]).read_text())

    def test_keeps_author_inline_reply_with_review_and_parent_ids(self):
        reviews = [{"id": 25, "user": {"login": "maintainer"}, "author_association": "MEMBER",
                    "body": "Please verify.", "submitted_at": "2026-12-15T00:00:00Z"}]
        inline = [{"id": 91, "pull_request_review_id": 25, "in_reply_to_id": 90,
                   "user": {"login": "azure-sdk-automation[bot]"}, "author_association": "CONTRIBUTOR",
                   "body": "Verified."},
                  {"id": 92, "in_reply_to_id": 90, "user": {"login": "stranger"},
                   "author_association": "NONE", "body": "Untrusted reply."}]
        self.export(reviews=reviews, inline=inline)
        history = json.loads((self.root / "snapshot" / "comments.json").read_text())
        by_kind = {item["kind"]: item for item in history}
        self.assertEqual(len(history), 3)
        self.assertEqual(by_kind["inline"]["id"], 91)
        self.assertEqual(by_kind["inline"]["in_reply_to_id"], 90)
        self.assertEqual(by_kind["inline"]["pull_request_review_id"], by_kind["review"]["id"])
