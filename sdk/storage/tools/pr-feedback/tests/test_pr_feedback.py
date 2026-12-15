# Copyright (c) Microsoft Corporation. All rights reserved.
# Licensed under the MIT License.

import base64
import copy
import importlib.util
import json
import os
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile
import unittest
from unittest.mock import patch


SPEC = importlib.util.spec_from_file_location("pr_feedback", Path(__file__).resolve().parents[1] / "pr_feedback.py")
feedback = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(feedback)

REPOSITORY = "owner/fork"
SOURCE_REPOSITORY = "upstream/sdk"
SOURCE_URL = f"https://github.com/{SOURCE_REPOSITORY}/pull/7"
SOURCE_SHA = "a" * 40
ACCEPTED_SHA = "b" * 40
FEEDBACK_SHA = "c" * 40
TREE_SHA = "e" * 40
SOURCE_TREE_SHA = "f" * 40
FILE = "sdk/storage/azure-storage-example/Foo.java"
CONTENT = b"fixed\n"
OLD_COMMENT = {
    "id": "COMMENT_1", "databaseId": 42, "body": "Please fix this.",
    "updatedAt": "2026-12-01T10:00:00Z", "url": SOURCE_URL + "#discussion_r42",
    "author": {"login": "reviewer"},
}


def source():
    return {
        "repository": SOURCE_REPOSITORY, "number": 7, "url": SOURCE_URL, "title": "Original feature",
        "head_repository": REPOSITORY, "head_ref": "feature/example", "head_sha": SOURCE_SHA,
    }


def thread_item():
    return {
        "id": "thread:THREAD_1", "kind": "thread", "node_id": "THREAD_1", "comment_id": 42,
        "url": OLD_COMMENT["url"], "path": FILE, "outdated": False,
        "comments": [feedback.comment_snapshot(OLD_COMMENT, True)],
    }


def response(disposition="addressed", resolve=True):
    return {
        "feedback_id": "thread:THREAD_1", "disposition": disposition,
        "reply": "Fixed the behavior and added coverage.",
        "files": [FILE] if disposition == "addressed" else [],
        "resolve": resolve,
    }


def bundle():
    return {
        "version": 1, "batch_id": "17", "source": source(), "feedback": [thread_item()],
        "responses": [response()],
        "changes": [{
            "path": FILE, "mode": "100644", "sha": feedback.blob_sha(CONTENT),
            "content": base64.b64encode(CONTENT).decode(),
        }],
    }


def publication(value=None):
    value = value or bundle()
    return {
        "version": 1, "batch_id": value["batch_id"], "repository": REPOSITORY,
        "head_ref": value["source"]["head_ref"], "source_sha": value["source"]["head_sha"],
        "commit_sha": FEEDBACK_SHA if value["changes"] else None,
        "tree_sha": TREE_SHA if value["changes"] else None,
    }


def publish_approved(api, value=None, responses=None, approved_head_sha=None):
    return feedback.publish(
        api, value or bundle(), api.publication, REPOSITORY,
        approved_head_sha or api.source_sha, approve=True, responses=responses,
    )


class FakeGitHub:
    def __init__(self):
        self.source_sha = SOURCE_SHA
        self.original_open = True
        self.feedback_thread = {
            "id": "THREAD_1", "isResolved": False, "isOutdated": False, "path": FILE,
            "pullRequest": {"number": 7, "repository": {"nameWithOwner": SOURCE_REPOSITORY}},
            "comments": [copy.deepcopy(OLD_COMMENT)],
        }
        self.publication = None
        self.writes = []
        self.issue_comments = []
        self.reviews = []
        self.files = [{"filename": FILE, "sha": feedback.blob_sha(CONTENT), "status": "modified"}]
        self.original_files = [{"filename": FILE}]
        self.compare_status = "ahead"
        self.ref_sha = SOURCE_SHA
        self.ref_conflict = False
        self.review_error = None
        self.artifacts = []
        self.commits = {
            SOURCE_SHA: {"sha": SOURCE_SHA, "tree": {"sha": SOURCE_TREE_SHA},
                         "parents": [], "message": "Original feature"},
            ACCEPTED_SHA: {"sha": ACCEPTED_SHA, "tree": {"sha": "d" * 40},
                           "parents": [{"sha": SOURCE_SHA}], "message": "Unrelated user changes"},
        }
        self.add_human_reply = False
        self.advance_branch_after_reply = False

    def committed(self, value=None):
        value = value or bundle()
        self.publication = publication(value)
        if not value["changes"]:
            return
        self.source_sha = self.ref_sha = FEEDBACK_SHA
        self.commits[FEEDBACK_SHA] = {
            "sha": FEEDBACK_SHA, "tree": {"sha": TREE_SHA}, "parents": [{"sha": SOURCE_SHA}],
            "message": feedback.commit_message(value),
        }

    def api(self, endpoint, method="GET", data=None):
        if method != "GET":
            self.writes.append((endpoint, method, data))
        if endpoint == "user":
            return {"login": "owner"}
        if endpoint == f"repos/{SOURCE_REPOSITORY}/pulls/7" and method == "GET":
            return {
                "state": "open" if self.original_open else "closed",
                "head": {"repo": {"full_name": REPOSITORY}, "ref": "feature/example", "sha": self.source_sha},
                "html_url": SOURCE_URL, "title": "Original feature",
            }
        if "/compare/" in endpoint:
            return {"status": self.compare_status, "files": copy.deepcopy(self.files)}
        if endpoint.endswith("/git/blobs"):
            return {"sha": feedback.blob_sha(base64.b64decode(data["content"]))}
        if endpoint.endswith("/git/trees"):
            return {"sha": TREE_SHA}
        if "/git/commits/" in endpoint:
            sha = endpoint.rsplit("/", 1)[1]
            if sha not in self.commits:
                raise feedback.ApiError(404, "Commit not found")
            return copy.deepcopy(self.commits[sha])
        if endpoint.endswith("/git/commits"):
            self.commits[FEEDBACK_SHA] = {
                "sha": FEEDBACK_SHA, "message": data["message"], "tree": {"sha": data["tree"]},
                "parents": [{"sha": sha} for sha in data["parents"]],
            }
            return {"sha": FEEDBACK_SHA}
        if "/git/refs/heads/" in endpoint and method == "PATCH":
            if self.ref_conflict:
                raise feedback.ApiError(422, "Non-fast-forward update")
            if data["force"]:
                raise AssertionError("A force-push must never be attempted.")
            self.source_sha = self.ref_sha = data["sha"]
            return {"object": {"sha": data["sha"]}}
        if "/git/ref/heads/" in endpoint:
            return {"object": {"sha": self.ref_sha}}
        if endpoint.endswith("/comments/42/replies"):
            posted = {
                **copy.deepcopy(OLD_COMMENT), "id": f"REPLY_{len(self.writes)}",
                "databaseId": 99, "body": data["body"], "author": {"login": "owner"},
            }
            self.feedback_thread["comments"].append(posted)
            if self.add_human_reply:
                self.feedback_thread["comments"].append({
                    **copy.deepcopy(OLD_COMMENT), "id": "NEW_HUMAN_REPLY", "databaseId": 100,
                    "body": "Wait, this still needs discussion.",
                })
            if self.advance_branch_after_reply:
                self.source_sha = ACCEPTED_SHA
            return posted
        if endpoint.endswith("/issues/7/comments") and method == "POST":
            posted = {"id": 101, "body": data["body"], "user": {"login": "owner"}}
            self.issue_comments.append(posted)
            return posted
        if endpoint.endswith("/copilot-code-review"):
            if self.review_error:
                raise self.review_error
            return {"node_id": "REVIEW_1", "state": "PENDING"}
        if endpoint == f"repos/{SOURCE_REPOSITORY}/issues/comments/5":
            return {
                "id": 5, "body": "Please explain.", "user": {"login": "reviewer"},
                "updated_at": "2026-12-01T10:00:00Z",
                "issue_url": f"https://api.github.com/repos/{SOURCE_REPOSITORY}/issues/7",
            }
        raise AssertionError(f"Unexpected API call: {method} {endpoint}")

    def pages(self, endpoint, key=None):
        if endpoint.endswith("/artifacts") and key == "artifacts":
            return copy.deepcopy(self.artifacts)
        if endpoint.endswith("/pulls/7/files"):
            return copy.deepcopy(self.original_files)
        if endpoint.endswith("/issues/7/comments"):
            return copy.deepcopy(self.issue_comments)
        if endpoint.endswith("/reviews"):
            return copy.deepcopy(self.reviews)
        raise AssertionError(f"Unexpected paginated call: {endpoint}")

    def graphql(self, query, **variables):
        if "resolveReviewThread" in query:
            self.writes.append(("resolve", "POST", variables))
            self.feedback_thread["isResolved"] = True
            return {"resolveReviewThread": {"thread": {"isResolved": True}}}
        if "node(id:" in query:
            value = copy.deepcopy(self.feedback_thread)
            value["comments"] = {
                "nodes": value["comments"], "pageInfo": {"hasNextPage": False, "endCursor": None},
            }
            return {"node": value}
        if "reviewThreads" in query:
            return {"repository": {"pullRequest": {"reviewThreads": {
                "nodes": [{"id": "THREAD_1", "isResolved": self.feedback_thread["isResolved"],
                           "path": self.feedback_thread["path"]}],
                "pageInfo": {"hasNextPage": False, "endCursor": None},
            }}}}
        raise AssertionError(f"Unexpected GraphQL: {query}")


class FeedbackTests(unittest.TestCase):
    def setUp(self):
        self.output = patch.object(feedback, "summary")
        self.output.start()
        self.addCleanup(self.output.stop)
        self.temporary = tempfile.TemporaryDirectory()
        self.addCleanup(self.temporary.cleanup)
        self.state = Path(self.temporary.name) / "state"
        environment = patch.dict(os.environ, {"GITHUB_OUTPUT": "", "GITHUB_STEP_SUMMARY": ""})
        environment.start()
        self.addCleanup(environment.stop)

    def test_pr_url_is_scoped_to_github(self):
        self.assertEqual((SOURCE_REPOSITORY, 7), feedback.parse_pr_url(SOURCE_URL))
        for value in ("https://attacker.invalid/owner/repo/pull/7", SOURCE_URL + "?x=1",
                      "https://github.com/o/r/pull/0", "https://github.com/../r/pull/1"):
            with self.subTest(value=value), self.assertRaises(feedback.FeedbackError):
                feedback.parse_pr_url(value)

    def test_batch_id_cannot_be_a_path_or_option(self):
        for value in ("../17", "--force", "17/other", "", "17\n"):
            with self.subTest(value=value), self.assertRaises(feedback.FeedbackError):
                feedback.batch_id(value)

    def test_source_must_belong_to_selected_fork(self):
        with self.assertRaisesRegex(feedback.FeedbackError, "head branch"):
            feedback.source_pr(FakeGitHub(), SOURCE_URL, "another/fork")

    def test_closed_original_is_not_acted_on(self):
        api = FakeGitHub()
        api.original_open = False
        with self.assertRaisesRegex(feedback.FeedbackError, "still be open"):
            feedback.source_pr(api, SOURCE_URL, REPOSITORY)

    def test_non_storage_pr_is_rejected_before_review_or_writes(self):
        api = FakeGitHub()
        api.original_files = [{"filename": "sdk/core/azure-core/File.java"}]
        with tempfile.TemporaryDirectory() as temporary:
            with self.assertRaisesRegex(feedback.FeedbackError, "only handles PRs changing sdk/storage"):
                feedback.collect(api, SOURCE_URL, REPOSITORY, Path(temporary), "17", request_review=True)
        self.assertEqual([], api.writes)

    def test_mixed_pr_only_imports_storage_inline_feedback(self):
        api = FakeGitHub()
        api.original_files.append({"filename": "sdk/core/azure-core/File.java"})
        feedback.source_pr(api, SOURCE_URL, REPOSITORY)
        api.feedback_thread["path"] = "sdk/core/azure-core/File.java"
        self.assertEqual([], feedback.collect_feedback(api, source()))

    def test_stale_source_is_rejected(self):
        api = FakeGitHub()
        api.source_sha = ACCEPTED_SHA
        with self.assertRaisesRegex(feedback.FeedbackError, "changed"):
            feedback.unchanged_source(api, source(), REPOSITORY)

    def test_source_url_casing_is_canonicalized(self):
        api = FakeGitHub()
        original = api.api

        def case_insensitive(endpoint, method="GET", data=None):
            return original(endpoint.lower(), method, data)

        with patch.object(api, "api", side_effect=case_insensitive):
            value = feedback.source_pr(api, SOURCE_URL.replace("upstream", "UPSTREAM"), REPOSITORY)
        self.assertEqual(SOURCE_REPOSITORY, value["repository"])

    def test_protected_and_unsafe_paths_are_rejected(self):
        for value in ("../file", "sdk/../file", "/file", "sdk\\file", "sdk//file", "C:/file",
                      ".github/workflows/test.yml", "sdk/storage/p/AGENTS.md", "sdk/storage/.env",
                      "sdk/storage/tools/pr-feedback/pr_feedback.py", "sdk/storage/.git/config",
                      "sdk/storage/tools/pr-feedback/Invoke-StoragePRFeedback.ps1",
                      "sdk/storage/.copilot/settings.json", "sdk/core/File.java",
                      "sdk/storage-other/File.java"):
            with self.subTest(value=value), self.assertRaises(feedback.FeedbackError):
                feedback.safe_path(value)

    def test_response_plan_summary_links_to_original_pr_and_commit(self):
        value = bundle()
        feedback.validate_bundle(value, REPOSITORY)
        feedback.show_response_plan(value, publication(), FEEDBACK_SHA)
        text = feedback.summary.call_args.args[0]
        self.assertIn(SOURCE_URL, text)
        self.assertIn(f"https://github.com/{REPOSITORY}/commit/{FEEDBACK_SHA}", text)
        self.assertIn(json.dumps(value["responses"], indent=2), text)
        self.assertIn("No replies have been posted", text)

    def test_duplicate_or_unknown_response_ids_are_rejected(self):
        for responses in ([response(), response()], [{**response(), "feedback_id": "thread:OTHER"}], []):
            with self.subTest(responses=responses), self.assertRaises(feedback.FeedbackError):
                feedback.validate_responses(responses, [thread_item()], bundle()["changes"])

    def test_every_changed_file_must_be_accounted_for(self):
        changes = bundle()["changes"] + [{"path": "sdk/other/File.java"}]
        with self.assertRaisesRegex(feedback.FeedbackError, "Every changed file"):
            feedback.validate_responses([response()], [thread_item()], changes)

    def test_declined_or_unclear_comments_cannot_be_resolved(self):
        for disposition in ("decline", "clarify"):
            with self.subTest(disposition=disposition), self.assertRaises(feedback.FeedbackError):
                feedback.validate_responses([response(disposition)], [thread_item()], [])

    def test_skipped_feedback_must_have_no_reply_or_resolution(self):
        invalid = response("skip", False)
        with self.assertRaises(feedback.FeedbackError):
            feedback.validate_responses([invalid], [thread_item()], [])
        valid = {**invalid, "reply": ""}
        feedback.validate_responses([valid], [thread_item()], [])

    def test_response_cannot_forge_state_markers(self):
        for marker in ("<!-- pr-feedback:17:x -->", "Some reply\n<!-- pr-feedback:17:x -->"):
            value = {**response(), "reply": marker}
            with self.subTest(marker=marker), self.assertRaises(feedback.FeedbackError):
                feedback.validate_responses([value], [thread_item()], bundle()["changes"])

    def test_tampered_bundle_contents_are_rejected(self):
        value = bundle()
        value["changes"][0]["content"] = base64.b64encode(b"tampered").decode()
        with self.assertRaisesRegex(feedback.FeedbackError, "SHA"):
            feedback.validate_bundle(value, REPOSITORY)

    def test_bundle_feedback_identity_cannot_be_forged(self):
        value = bundle()
        value["feedback"][0]["comment_id"] = "42/other"
        with self.assertRaises(feedback.FeedbackError):
            feedback.validate_bundle(value, REPOSITORY)

    def test_bundle_cannot_target_non_storage_feedback_or_changes(self):
        for field in ("feedback", "changes"):
            value = bundle()
            value[field][0]["path"] = "sdk/core/azure-core/File.java"
            with self.subTest(field=field), self.assertRaises(feedback.FeedbackError):
                feedback.validate_bundle(value, REPOSITORY)

    def test_response_plan_must_fit_the_manual_approval_input(self):
        items = [{**thread_item(), "id": f"thread:THREAD_{number}"} for number in range(7)]
        responses = [{**response(), "feedback_id": item["id"], "reply": "x" * 9000} for item in items]
        with self.assertRaisesRegex(feedback.FeedbackError, "60,000 bytes"):
            feedback.validate_responses(responses, items, bundle()["changes"])

    def test_agent_has_no_inherited_repository_or_storage_credentials(self):
        environment = {
            "PATH": "tools", "GH_TOKEN": "write-token", "GITHUB_TOKEN": "other-token",
            "PRIMARY_STORAGE_ACCOUNT_KEY": "storage-key", "AZURE_CLIENT_SECRET": "client-secret",
            "COPILOT_GITHUB_TOKEN": "inference-only", "COPILOT_ALLOW_ALL": "true",
            "NODE_OPTIONS": "--require untrusted.js", "COPILOT_PROVIDER_BASE_URL": "https://unapproved.invalid",
        }
        with patch.dict(os.environ, environment, clear=True):
            result = feedback.agent_environment(Path("state"))
        self.assertEqual("inference-only", result["COPILOT_GITHUB_TOKEN"])
        self.assertEqual("tools", result["PATH"])
        for key in ("GH_TOKEN", "GITHUB_TOKEN", "PRIMARY_STORAGE_ACCOUNT_KEY", "AZURE_CLIENT_SECRET",
                    "COPILOT_ALLOW_ALL", "NODE_OPTIONS", "COPILOT_PROVIDER_BASE_URL"):
            self.assertNotIn(key, result)
        self.assertEqual("false", result["GITHUB_COPILOT_PROMPT_MODE_EXTENSIONS"])
        self.assertEqual("true", result["COPILOT_PLUGIN_DIR_ONLY"])

    def test_review_request_reuses_completed_review_of_same_sha(self):
        api = FakeGitHub()
        api.reviews = [{
            "user": {"login": "copilot-pull-request-reviewer[bot]"},
            "commit_id": SOURCE_SHA, "state": "COMMENTED",
        }]
        feedback.copilot_review(api, source(), wait=True)
        self.assertEqual([], api.writes)

    def test_older_copilot_review_does_not_skip_new_request(self):
        api = FakeGitHub()
        api.reviews = [{
            "user": {"login": "copilot-pull-request-reviewer[bot]"},
            "commit_id": "e" * 40, "state": "COMMENTED",
        }]
        feedback.copilot_review(api, source())
        self.assertEqual(1, len(api.writes))
        self.assertTrue(api.writes[0][0].endswith("/copilot-code-review"))

    def test_pending_review_conflict_is_explicit_and_not_an_error(self):
        api = FakeGitHub()
        with patch.object(api, "api", side_effect=feedback.ApiError(409, "Pending")):
            feedback.copilot_review(api, source())
        feedback.summary.assert_called_once()

    def test_review_auth_and_eligibility_failures_are_not_hidden(self):
        for status in (401, 403, 422, 429, 503):
            api = FakeGitHub()
            with self.subTest(status=status), patch.object(
                    api, "api", side_effect=feedback.ApiError(status, "Denied")):
                with self.assertRaises(feedback.ApiError):
                    feedback.copilot_review(api, source())

    def test_review_wait_is_bounded(self):
        with patch.object(feedback.time, "monotonic", side_effect=[0, 601]):
            with self.assertRaisesRegex(feedback.FeedbackError, "did not complete"):
                feedback.copilot_review(FakeGitHub(), source(), wait=True)

    def test_deleted_review_author_does_not_break_review_requests_or_collection(self):
        api = FakeGitHub()
        api.reviews = [{
            "id": 8, "user": None, "commit_id": SOURCE_SHA, "state": "COMMENTED",
            "body": "Historical feedback", "html_url": SOURCE_URL + "#pullrequestreview-8",
            "submitted_at": "2026-12-01T10:00:00Z",
        }]
        feedback.copilot_review(api, source())
        values = feedback.collect_feedback(api, source())
        self.assertEqual("", next(item for item in values if item["id"] == "review:8")["comments"][0]["author"])

    def test_model_id_cannot_inject_windows_batch_arguments(self):
        for value in ("model & whoami", "--allow-all", "model\ncommand", 'model"'):
            with self.subTest(value=value), self.assertRaisesRegex(feedback.FeedbackError, "model ID"):
                feedback.prepare({"source": source(), "feedback": []}, Path("unused"), model=value)

    def test_collect_preserves_outdated_context_and_ignores_resolved_threads(self):
        api = FakeGitHub()
        api.feedback_thread["isOutdated"] = True
        values = feedback.collect_feedback(api, source())
        self.assertEqual(1, len(values))
        self.assertTrue(values[0]["outdated"])
        api.feedback_thread["isResolved"] = True
        self.assertEqual([], feedback.collect_feedback(api, source()))

    def test_no_feedback_produces_an_empty_bundle_without_running_agent(self):
        with tempfile.TemporaryDirectory() as temporary, patch.object(feedback, "run") as process:
            state = Path(temporary)
            feedback.prepare({"version": 1, "batch_id": "17", "source": source(), "feedback": []}, state)
            value = feedback.read_json(state / "bundle.json")
            self.assertEqual([], value["changes"])
            self.assertEqual([], value["responses"])
            process.assert_not_called()

    def test_changed_files_include_additions_deletions_and_binary_data(self):
        with tempfile.TemporaryDirectory() as temporary:
            root = Path(temporary)
            storage = root / "sdk" / "storage"
            storage.mkdir(parents=True)
            (storage / "old").write_bytes(b"old")
            (storage / "modified").write_bytes(b"old")
            baseline = feedback.inventory(root)
            (storage / "old").unlink()
            (storage / "modified").write_bytes(b"new")
            (storage / "binary").write_bytes(b"\0\xff")
            (root / feedback.OUTPUT_FILE).write_text("{}")
            changes = feedback.changed_files(root, baseline)
            self.assertEqual({"sdk/storage/old", "sdk/storage/modified", "sdk/storage/binary"},
                             {change["path"] for change in changes})
            deleted = next(change for change in changes if change["path"] == "sdk/storage/old")
            self.assertIsNone(deleted["sha"])
            binary = next(change for change in changes if change["path"] == "sdk/storage/binary")
            self.assertEqual(b"\0\xff", base64.b64decode(binary["content"]))

    def test_agent_cannot_smuggle_workflow_changes(self):
        with tempfile.TemporaryDirectory() as temporary:
            root = Path(temporary)
            automation = root / "sdk" / "storage" / ".github"
            automation.mkdir(parents=True)
            (automation / "workflow.yml").write_text("unapproved")
            with self.assertRaisesRegex(feedback.FeedbackError, "manual changes"):
                feedback.changed_files(root, {})

    def test_agent_cannot_change_other_services(self):
        with tempfile.TemporaryDirectory() as temporary:
            root = Path(temporary)
            path = root / "sdk" / "core" / "File.java"
            path.parent.mkdir(parents=True)
            path.write_text("outside Storage")
            with self.assertRaisesRegex(feedback.FeedbackError, "restricted to sdk/storage"):
                feedback.changed_files(root, {})

    def test_changed_file_limit_is_enforced_at_50(self):
        with tempfile.TemporaryDirectory() as temporary:
            root = Path(temporary)
            storage = root / "sdk" / "storage"
            storage.mkdir(parents=True)
            for number in range(50):
                (storage / f"File{number}.java").write_text("example")
            self.assertEqual(50, len(feedback.changed_files(root, {})))
            (storage / "File50.java").write_text("example")
            with self.assertRaisesRegex(feedback.FeedbackError, "More than 50"):
                feedback.changed_files(root, {})

    def test_commit_updates_original_branch_without_creating_a_pr_or_answering_feedback(self):
        api = FakeGitHub()
        result = feedback.commit_changes(api, bundle(), REPOSITORY, self.state)
        self.assertEqual(FEEDBACK_SHA, result["commit_sha"])
        self.assertEqual(FEEDBACK_SHA, api.source_sha)
        self.assertEqual(result, feedback.read_json(self.state / "publication.json"))
        self.assertFalse(any("replies" in endpoint or endpoint == "resolve" for endpoint, _, _ in api.writes))
        self.assertFalse(any(endpoint.endswith("/pulls") or
                             (endpoint.endswith("/git/refs") and method == "POST")
                             for endpoint, method, _ in api.writes))
        commit = next(data for endpoint, _, data in api.writes if endpoint.endswith("/git/commits"))
        self.assertEqual([SOURCE_SHA], commit["parents"])
        self.assertNotIn("Co-authored-by", commit["message"])
        update = next((endpoint, data) for endpoint, method, data in api.writes if method == "PATCH")
        self.assertTrue(update[0].endswith("/git/refs/heads/feature%2Fexample"))
        self.assertEqual({"sha": FEEDBACK_SHA, "force": False}, update[1])

    def test_stale_source_does_not_create_any_github_objects(self):
        api = FakeGitHub()
        api.source_sha = ACCEPTED_SHA
        with self.assertRaises(feedback.FeedbackError):
            feedback.commit_changes(api, bundle(), REPOSITORY, self.state)
        self.assertEqual([], api.writes)

    def test_retry_reuses_recorded_commit(self):
        api = FakeGitHub()
        first = feedback.commit_changes(api, bundle(), REPOSITORY, self.state)
        api.writes.clear()
        self.assertEqual(first, feedback.commit_changes(api, bundle(), REPOSITORY, self.state))
        self.assertEqual([], api.writes)

    def test_lost_receipt_can_be_recovered_without_duplicating_a_commit(self):
        api = FakeGitHub()
        first = feedback.commit_changes(api, bundle(), REPOSITORY, self.state)
        (self.state / "publication.json").unlink()
        second = feedback.commit_changes(api, bundle(), REPOSITORY, self.state)
        self.assertEqual(first, second)
        self.assertEqual(1, sum(endpoint.endswith("/git/commits") for endpoint, _, _ in api.writes))
        self.assertEqual(1, sum(method == "PATCH" for _, method, _ in api.writes))

    def test_retry_after_human_followup_commits_does_not_overwrite_them(self):
        api = FakeGitHub()
        first = feedback.commit_changes(api, bundle(), REPOSITORY, self.state)
        api.source_sha = api.ref_sha = ACCEPTED_SHA
        api.writes.clear()
        second = feedback.commit_changes(api, bundle(), REPOSITORY, self.state)
        self.assertEqual(first, second)
        self.assertEqual(ACCEPTED_SHA, api.source_sha)
        self.assertEqual([], api.writes)

    def test_updated_original_pr_can_be_sent_for_copilot_review(self):
        api = FakeGitHub()
        feedback.commit_changes(api, bundle(), REPOSITORY, self.state, request_review=True)
        self.assertTrue(any(endpoint == f"repos/{SOURCE_REPOSITORY}/pulls/7/copilot-code-review"
                            for endpoint, _, _ in api.writes))

    def test_review_request_failure_preserves_the_applied_commit_receipt(self):
        api = FakeGitHub()
        api.review_error = feedback.ApiError(422, "Review unavailable")
        with self.assertRaises(feedback.ApiError):
            feedback.commit_changes(api, bundle(), REPOSITORY, self.state, request_review=True)
        self.assertEqual(FEEDBACK_SHA, api.source_sha)
        self.assertEqual(FEEDBACK_SHA, feedback.read_json(self.state / "publication.json")["commit_sha"])

    def test_branch_race_is_never_force_pushed(self):
        api = FakeGitHub()
        api.ref_conflict = True
        with self.assertRaises(feedback.ApiError):
            feedback.commit_changes(api, bundle(), REPOSITORY, self.state)
        self.assertEqual(SOURCE_SHA, api.source_sha)
        self.assertFalse((self.state / "publication.json").exists())
        self.assertTrue(all(not data["force"] for _, method, data in api.writes if method == "PATCH"))

    def test_ref_change_seen_before_update_stops_the_push(self):
        api = FakeGitHub()
        api.ref_sha = ACCEPTED_SHA
        with self.assertRaisesRegex(feedback.FeedbackError, "branch advanced"):
            feedback.commit_changes(api, bundle(), REPOSITORY, self.state)
        self.assertFalse(any(method == "PATCH" for _, method, _ in api.writes))

    def test_no_code_changes_do_not_create_empty_commits(self):
        api = FakeGitHub()
        value = bundle()
        value["changes"] = []
        value["responses"] = [response("clarify", False)]
        result = feedback.commit_changes(api, value, REPOSITORY, self.state)
        self.assertIsNone(result["commit_sha"])
        self.assertEqual([], api.writes)

    def test_publication_requires_explicit_approval_before_any_api_call(self):
        api = FakeGitHub()
        with patch.object(api, "api") as request:
            with self.assertRaisesRegex(feedback.FeedbackError, "explicit"):
                feedback.publish(api, bundle(), publication(), REPOSITORY, FEEDBACK_SHA)
            request.assert_not_called()

    def test_reviewed_commit_publishes_then_resolves(self):
        api = FakeGitHub()
        api.committed()
        publish_approved(api)
        self.assertEqual(2, len(api.writes))
        self.assertTrue(api.writes[0][0].endswith("/replies"))
        self.assertEqual("resolve", api.writes[1][0])
        self.assertIn(feedback.marker(bundle(), thread_item()), api.writes[0][2]["body"])

    def test_accepted_fix_can_remove_the_original_prs_remaining_storage_diff(self):
        api = FakeGitHub()
        api.committed()
        api.original_files = [{"filename": "eng/versioning/version_client.txt"}]
        publish_approved(api)
        self.assertEqual(2, len(api.writes))

    def test_edited_approved_reply_is_used(self):
        api = FakeGitHub()
        api.committed()
        edited = [{**response(), "reply": "Human-approved wording.", "resolve": False}]
        publish_approved(api, responses=edited)
        self.assertEqual(1, len(api.writes))
        self.assertTrue(api.writes[0][2]["body"].startswith("Human-approved wording."))

    def test_human_can_accept_code_but_skip_its_reply(self):
        api = FakeGitHub()
        api.committed()
        skipped = {**response("skip", False), "reply": ""}
        publish_approved(api, responses=[skipped])
        self.assertEqual([], api.writes)
        self.assertFalse(api.feedback_thread["isResolved"])

    def test_human_refinements_are_allowed_when_the_new_head_is_explicitly_approved(self):
        api = FakeGitHub()
        api.committed()
        api.source_sha = ACCEPTED_SHA
        api.files[0]["sha"] = feedback.blob_sha(b"human refinement\n")
        publish_approved(api, approved_head_sha=ACCEPTED_SHA)
        self.assertEqual(2, len(api.writes))

    def test_human_cannot_extend_publication_outside_storage(self):
        api = FakeGitHub()
        api.committed()
        api.files.append({"filename": "sdk/core/File.java", "sha": "e" * 40, "status": "modified"})
        edited = [{**response(), "files": [FILE, "sdk/core/File.java"]}]
        with self.assertRaisesRegex(feedback.FeedbackError, "restricted to sdk/storage"):
            publish_approved(api, responses=edited)
        self.assertEqual([], api.writes)

    def test_accepted_rename_preserves_both_file_mappings(self):
        api = FakeGitHub()
        value = bundle()
        old_path = "sdk/storage/azure-storage-example/Old.java"
        value["changes"].append({"path": old_path, "mode": "100644", "sha": None, "content": None})
        value["responses"][0]["files"].append(old_path)
        api.committed(value)
        api.files[0]["status"] = "renamed"
        api.files[0]["previous_filename"] = old_path
        publish_approved(api, value)
        self.assertEqual(2, len(api.writes))

    def test_thread_reply_target_must_match_the_imported_thread(self):
        api = FakeGitHub()
        api.committed()
        value = bundle()
        value["feedback"][0]["comment_id"] = 999
        with self.assertRaisesRegex(feedback.FeedbackError, "reply target changed"):
            publish_approved(api, value)
        self.assertEqual([], api.writes)

    def test_publication_retry_does_not_duplicate_reply_or_resolution(self):
        api = FakeGitHub()
        api.committed()
        publish_approved(api)
        count = len(api.writes)
        publish_approved(api)
        self.assertEqual(count, len(api.writes))

    def test_partial_publication_retries_resolution_without_duplicate_reply(self):
        api = FakeGitHub()
        api.committed()
        original_graphql = api.graphql

        def fail_resolution(query, **variables):
            if "resolveReviewThread" in query:
                raise feedback.FeedbackError("Transient failure")
            return original_graphql(query, **variables)

        with patch.object(api, "graphql", side_effect=fail_resolution):
            with self.assertRaisesRegex(feedback.FeedbackError, "Transient"):
                publish_approved(api)
        publish_approved(api)
        self.assertEqual(1, sum(endpoint.endswith("/replies") for endpoint, _, _ in api.writes))
        self.assertTrue(api.feedback_thread["isResolved"])

    def test_changed_imported_feedback_blocks_all_publication(self):
        api = FakeGitHub()
        api.committed()
        api.feedback_thread["comments"][0]["body"] = "Actually, don't make that change."
        with self.assertRaisesRegex(feedback.FeedbackError, "Feedback changed"):
            publish_approved(api)
        self.assertEqual([], api.writes)

    def test_new_human_reply_after_posting_prevents_resolution(self):
        api = FakeGitHub()
        api.committed()
        api.add_human_reply = True
        with self.assertRaisesRegex(feedback.FeedbackError, "Feedback changed"):
            publish_approved(api)
        self.assertFalse(api.feedback_thread["isResolved"])
        self.assertEqual(1, len(api.writes))

    def test_reverted_or_removed_feedback_commit_blocks_publication(self):
        for change in ("reverted", "ancestry"):
            api = FakeGitHub()
            api.committed()
            api.source_sha = ACCEPTED_SHA
            if change == "reverted":
                api.files = []
            else:
                api.compare_status = "diverged"
            with self.subTest(change=change), self.assertRaises(feedback.FeedbackError):
                publish_approved(api)
            self.assertEqual([], api.writes)

    def test_branch_must_still_match_the_approved_head(self):
        api = FakeGitHub()
        api.committed()
        api.source_sha = ACCEPTED_SHA
        with self.assertRaisesRegex(feedback.FeedbackError, "differs from the SHA"):
            publish_approved(api, approved_head_sha=FEEDBACK_SHA)
        self.assertEqual([], api.writes)

    def test_branch_change_after_reply_prevents_resolution(self):
        api = FakeGitHub()
        api.committed()
        api.advance_branch_after_reply = True
        with self.assertRaisesRegex(feedback.FeedbackError, "original PR changed"):
            publish_approved(api)
        self.assertFalse(api.feedback_thread["isResolved"])
        self.assertEqual(1, len(api.writes))

    def test_a_forged_receipt_cannot_authorize_publication(self):
        api = FakeGitHub()
        api.committed()
        api.publication["tree_sha"] = "d" * 40
        with self.assertRaisesRegex(feedback.FeedbackError, "recorded commit"):
            publish_approved(api)
        self.assertEqual([], api.writes)

    def test_reply_only_publication_requires_explicit_approval(self):
        value = bundle()
        value["changes"] = []
        value["responses"] = [response("clarify", False)]
        api = FakeGitHub()
        api.committed(value)
        with self.assertRaisesRegex(feedback.FeedbackError, "explicit"):
            feedback.publish(api, value, api.publication, REPOSITORY, SOURCE_SHA)
        self.assertEqual([], api.writes)
        publish_approved(api, value)
        self.assertEqual(1, len(api.writes))
        self.assertFalse(api.feedback_thread["isResolved"])

    def test_discussion_replies_link_to_the_original_comment(self):
        api = FakeGitHub()
        comment = api.api(f"repos/{SOURCE_REPOSITORY}/issues/comments/5")
        item = {
            "id": "comment:5", "kind": "comment", "comment_id": 5,
            "url": SOURCE_URL + "#issuecomment-5", "comments": [feedback.comment_snapshot(comment)],
        }
        value = {**bundle(), "feedback": [item], "changes": [],
                 "responses": [{**response("clarify", False), "feedback_id": item["id"]}]}
        api.committed(value)
        publish_approved(api, value)
        self.assertEqual(1, len(api.writes))
        self.assertIn(item["url"], api.writes[0][2]["body"])
        publish_approved(api, value)
        self.assertEqual(1, len(api.writes))

    def test_rest_pagination_is_not_truncated(self):
        api = feedback.GitHub()
        with patch.object(api, "api", side_effect=[list(range(100)), [100]]) as request:
            self.assertEqual(list(range(101)), api.pages("repos/o/r/pulls"))
        self.assertIn("page=2", request.call_args_list[-1].args[0])

    def test_thread_comment_pagination_is_not_truncated(self):
        api = FakeGitHub()
        first = copy.deepcopy(api.feedback_thread)
        first["comments"] = {"nodes": [OLD_COMMENT], "pageInfo": {"hasNextPage": True, "endCursor": "next"}}
        second = copy.deepcopy(first)
        second["comments"] = {"nodes": [{**OLD_COMMENT, "id": "COMMENT_2"}],
                              "pageInfo": {"hasNextPage": False, "endCursor": None}}
        with patch.object(api, "graphql", side_effect=[{"node": first}, {"node": second}]) as request:
            result = feedback.thread(api, "THREAD_1")
        self.assertEqual(2, len(result["comments"]))
        self.assertEqual("next", request.call_args.kwargs["after"])

    def test_graphql_full_comment_ids_are_preserved_above_32_bits(self):
        api = FakeGitHub()
        api.feedback_thread["comments"][0]["databaseId"] = "9007199254740993"
        result = feedback.thread(api, "THREAD_1")
        self.assertEqual(9007199254740993, result["comments"][0]["databaseId"])
        self.assertIn("databaseId: fullDatabaseId", feedback.THREAD_QUERY)

    def test_api_http_and_graphql_errors_are_explicit(self):
        api = feedback.GitHub()
        result = subprocess.CompletedProcess([], 1, 'HTTP/2.0 422 Unprocessable\n\n{"message":"Denied"}', "")
        with patch.object(feedback, "run", return_value=result):
            with self.assertRaises(feedback.ApiError) as error:
                api.api("repos/o/r/pulls/1/copilot-code-review", "POST", {})
        self.assertEqual(422, error.exception.status)
        result = subprocess.CompletedProcess([], 0, 'HTTP/2.0 200 OK\n\n{"errors":[{"message":"Denied"}]}', "")
        with patch.object(feedback, "run", return_value=result):
            with self.assertRaisesRegex(feedback.FeedbackError, "GraphQL"):
                api.graphql("query { viewer { login } }")

    def test_download_rejects_artifacts_from_untrusted_workflow_or_branch(self):
        api = FakeGitHub()
        valid = {
            "path": feedback.WORKFLOW, "event": "workflow_dispatch", "head_branch": "main",
            "head_repository": {"full_name": REPOSITORY}, "status": "completed", "conclusion": "success",
        }
        for key, change in (("path", ".github/workflows/other.yml"), ("head_branch", "feature/untrusted"),
                            ("event", "pull_request"), ("status", "in_progress")):
            run_info = {**valid, key: change}
            with self.subTest(key=key), tempfile.TemporaryDirectory() as temporary:
                with patch.object(api, "api", side_effect=[run_info, {"default_branch": "main"}]):
                    with patch.object(feedback, "run") as command:
                        with self.assertRaisesRegex(feedback.FeedbackError, "default-branch"):
                            feedback.download_bundle(api, REPOSITORY, "17", Path(temporary) / "download")
                        command.assert_not_called()

    def test_artifact_pagination_reads_the_named_collection(self):
        api = feedback.GitHub()
        with patch.object(api, "api", side_effect=[{"artifacts": list(range(100))}, {"artifacts": [100]}]):
            self.assertEqual(list(range(101)), api.pages("repos/o/r/actions/runs/17/artifacts", key="artifacts"))

    def test_receipt_restore_is_explicit_when_no_previous_commit_exists(self):
        api = FakeGitHub()
        feedback.write_json(self.state / "bundle.json", bundle())
        with patch.object(feedback, "run") as process, patch.object(feedback, "workflow_output") as output:
            feedback.restore_publication(api, REPOSITORY, "17", self.state)
        process.assert_not_called()
        output.assert_called_once_with("receipt_restored", "false")

    def test_receipt_restore_recovers_a_previous_commit_for_the_same_run(self):
        api = FakeGitHub()
        name = "storage-pr-feedback-publication-17"
        api.artifacts = [{"name": name, "expired": False}]
        feedback.write_json(self.state / "bundle.json", bundle())

        def download(command, **kwargs):
            self.assertIn(name, command)
            feedback.write_json(self.state / "publication.json", publication())

        with patch.object(feedback, "run", side_effect=download), \
                patch.object(feedback, "workflow_output") as output:
            feedback.restore_publication(api, REPOSITORY, "17", self.state)
        output.assert_called_once_with("receipt_restored", "true")

    def test_expired_receipt_does_not_allow_a_batch_to_be_reapplied(self):
        api = FakeGitHub()
        api.artifacts = [{"name": "storage-pr-feedback-publication-17", "expired": True}]
        feedback.write_json(self.state / "bundle.json", bundle())
        with self.assertRaisesRegex(feedback.FeedbackError, "expired"):
            feedback.restore_publication(api, REPOSITORY, "17", self.state)

    def test_download_requires_both_the_plan_and_matching_commit_receipt(self):
        api = FakeGitHub()
        run_info = {
            "path": feedback.WORKFLOW, "event": "workflow_dispatch", "head_branch": "main",
            "head_repository": {"full_name": REPOSITORY}, "status": "completed", "conclusion": "success",
        }
        calls = []

        def download(command, **kwargs):
            calls.append(command)
            if "storage-pr-feedback-17" in command:
                feedback.write_json(self.state / "bundle.json", bundle())
            else:
                feedback.write_json(self.state / "publication.json", publication())

        with patch.object(api, "api", side_effect=[run_info, {"default_branch": "main"}]), \
                patch.object(feedback, "run", side_effect=download):
            feedback.download_bundle(api, REPOSITORY, "17", self.state)
        self.assertEqual(2, len(calls))
        self.assertIn("storage-pr-feedback-publication-17", calls[1])

    def test_prepare_uses_isolated_files_and_produces_valid_bundle(self):
        with tempfile.TemporaryDirectory() as temporary:
            root = Path(temporary)
            fixture, state = root / "fixture", root / "state"
            fixture.mkdir()
            path = fixture / FILE
            path.parent.mkdir(parents=True)
            path.write_bytes(b"old\n")
            real_run = feedback.run
            real_run(["git", "init", "-b", "feature/example", str(fixture)])
            real_run(["git", "-C", str(fixture), "add", "."])
            real_run(["git", "-C", str(fixture), "-c", "core.hooksPath=" + str(root / "no-hooks"),
                      "-c", "user.name=Worker Test", "-c", "user.email=test@example.invalid",
                      "commit", "-m", "Fixture"])
            sha = real_run(["git", "-C", str(fixture), "rev-parse", "HEAD"]).stdout.strip()
            context = {**bundle(), "source": {**source(), "head_sha": sha}, "instructions": {}}
            context.pop("changes")
            context.pop("responses")
            agent_calls = []

            def execute(command, **kwargs):
                if command[0] == "fake-copilot":
                    agent_calls.append((command, kwargs))
                    workspace = kwargs["cwd"]
                    self.assertFalse((workspace / ".git").exists())
                    (workspace / FILE).write_bytes(CONTENT)
                    feedback.write_json(workspace / feedback.OUTPUT_FILE, {"responses": [response()]})
                    return subprocess.CompletedProcess(command, 0, "Done", "")
                if "clone" in command:
                    index = command.index("clone")
                    command = command[:index] + ["clone", "--no-checkout", str(fixture), command[-1]]
                return real_run(command, **kwargs)

            with patch.object(feedback.shutil, "which", return_value="fake-copilot"), \
                    patch.object(feedback, "run", side_effect=execute):
                feedback.prepare(context, state)
            result = feedback.validate_bundle(feedback.read_json(state / "bundle.json"), REPOSITORY)
            self.assertEqual(CONTENT, base64.b64decode(result["changes"][0]["content"]))
            self.assertEqual(b"old\n", path.read_bytes())
            command, kwargs = agent_calls[0]
            self.assertIn("--no-custom-instructions", command)
            self.assertIn("--disable-builtin-mcps", command)
            self.assertNotIn("--allow-all", command)
            self.assertNotIn("--prompt", command)
            self.assertIn("Address the PR feedback", kwargs["input_text"])
            self.assertNotIn("GH_TOKEN", kwargs["env"])
            self.assertNotIn("GITHUB_TOKEN", kwargs["env"])


@unittest.skipUnless(shutil.which("pwsh"), "PowerShell 7 is required to exercise the local entry point.")
class LocalEntryPointTests(unittest.TestCase):
    def setUp(self):
        temporary = tempfile.TemporaryDirectory()
        self.addCleanup(temporary.cleanup)
        self.root = Path(temporary.name)
        self.capture = self.root / "calls.jsonl"
        self.state = self.root / "feedback-state"
        binary_directory = self.root / "bin"
        binary_directory.mkdir()
        capture_script = self.root / "capture.py"
        capture_script.write_text(
            "import json, os, sys\n"
            "with open(os.environ['FEEDBACK_CAPTURE'], 'a', encoding='utf-8') as output:\n"
            "    output.write(json.dumps(sys.argv[1:]) + '\\n')\n"
            "sys.exit(2 if sys.argv[2] == os.environ.get('FEEDBACK_FAIL_STAGE') else 0)\n",
            encoding="utf-8",
        )
        if os.name == "nt":
            (binary_directory / "python.cmd").write_bytes(
                f'@echo off\r\n"{sys.executable}" "{capture_script}" %*\r\n'.encode("utf-8")
            )
        else:
            launcher = binary_directory / "python"
            launcher.write_text(f'#!/bin/sh\nexec "{sys.executable}" "{capture_script}" "$@"\n', encoding="utf-8")
            launcher.chmod(0o755)
        self.environment = dict(
            os.environ, PATH=str(binary_directory) + os.pathsep + os.environ["PATH"],
            FEEDBACK_CAPTURE=str(self.capture), GITHUB_OUTPUT="", GITHUB_STEP_SUMMARY="",
        )
        self.wrapper = Path(__file__).resolve().parents[1] / "Invoke-StoragePRFeedback.ps1"

    def execute(self, *arguments):
        return subprocess.run(
            [shutil.which("pwsh"), "-NoLogo", "-NoProfile", "-File", str(self.wrapper),
             "-Repository", REPOSITORY, "-StateDirectory", str(self.state), *arguments],
            env=self.environment, text=True, encoding="utf-8", capture_output=True, check=False,
        )

    def calls(self):
        return [json.loads(line) for line in self.capture.read_text(encoding="utf-8").splitlines()]

    def test_one_local_command_collects_prepares_and_commits_with_the_selected_model(self):
        result = self.execute("-PullRequestUrl", SOURCE_URL, "-Model", "unit-test-model", "-SkipCopilotReview")
        self.assertEqual(0, result.returncode, result.stderr)
        calls = self.calls()
        self.assertEqual(["collect", "prepare", "commit"], [call[1] for call in calls])
        self.assertEqual("unit-test-model", calls[1][calls[1].index("--model") + 1])
        self.assertFalse(any("--request-review" in call for call in calls))

    def test_model_is_not_overridden_when_omitted(self):
        result = self.execute("-PullRequestUrl", SOURCE_URL)
        self.assertEqual(0, result.returncode, result.stderr)
        calls = self.calls()
        self.assertNotIn("--model", calls[1])
        self.assertIn("--request-review", calls[0])
        self.assertIn("--request-review", calls[2])

    def test_local_publication_requires_approval_and_passes_the_reviewed_sha(self):
        result = self.execute("-Publish", "-ApprovedHeadSha", FEEDBACK_SHA)
        self.assertNotEqual(0, result.returncode)
        self.assertFalse(self.capture.exists())
        result = self.execute("-Publish", "-Approve", "-ApprovedHeadSha", FEEDBACK_SHA)
        self.assertEqual(0, result.returncode, result.stderr)
        call = self.calls()[0]
        self.assertEqual("publish", call[1])
        self.assertIn("--approve", call)
        self.assertEqual(FEEDBACK_SHA, call[call.index("--approved-head-sha") + 1])

    def test_failed_preparation_cannot_reach_the_commit_stage(self):
        self.environment["FEEDBACK_FAIL_STAGE"] = "prepare"
        result = self.execute("-PullRequestUrl", SOURCE_URL, "-SkipCopilotReview")
        self.assertNotEqual(0, result.returncode)
        self.assertEqual(["collect", "prepare"], [call[1] for call in self.calls()])


if __name__ == "__main__":
    unittest.main()
