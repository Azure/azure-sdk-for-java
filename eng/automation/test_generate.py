import copy
import json
import os
import shutil
import tempfile
import unittest
from pathlib import Path
from subprocess import CompletedProcess
from unittest.mock import Mock, patch
import yaml

import generate_data
from generate import sdk_automation_typespec_project, update_revapi_skip
from generate_utils import check_revapi, should_remove_generated_source_code, update_changelog_api_versions
from utils import is_first_release, update_ci_path_filters, update_service_files_for_new_lib

POM_WITH_REVAPI_TRUE = """\
<project>
  <properties>
    <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
    <jacoco.min.linecoverage>0</jacoco.min.linecoverage>
    <revapi.skip>true</revapi.skip>
  </properties>
</project>
"""

POM_WITH_REVAPI_FALSE = """\
<project>
  <properties>
    <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
    <jacoco.min.linecoverage>0</jacoco.min.linecoverage>
    <revapi.skip>false</revapi.skip>
  </properties>
</project>
"""

POM_WITHOUT_REVAPI = """\
<project>
  <properties>
    <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
    <jacoco.min.linecoverage>0</jacoco.min.linecoverage>
  </properties>
</project>
"""


class TestUpdateRevapiSkip(unittest.TestCase):

    def _write_and_update(self, content: str, beta: bool) -> str:
        fd, path = tempfile.mkstemp(suffix=".xml")
        try:
            with os.fdopen(fd, "w") as f:
                f.write(content)
            update_revapi_skip(path, beta)
            with open(path, "r") as f:
                return f.read()
        finally:
            os.unlink(path)

    # --- beta=True cases ---

    def test_beta_already_true_no_change(self):
        result = self._write_and_update(POM_WITH_REVAPI_TRUE, beta=True)
        self.assertEqual(result, POM_WITH_REVAPI_TRUE)

    def test_beta_false_flipped_to_true(self):
        result = self._write_and_update(POM_WITH_REVAPI_FALSE, beta=True)
        self.assertIn("<revapi.skip>true</revapi.skip>", result)
        self.assertNotIn("<revapi.skip>false</revapi.skip>", result)

    def test_beta_missing_added_true(self):
        result = self._write_and_update(POM_WITHOUT_REVAPI, beta=True)
        self.assertIn("<revapi.skip>true</revapi.skip>", result)
        self.assertIn("</properties>", result)

    # --- beta=False (stable) cases ---

    def test_stable_true_flipped_to_false(self):
        result = self._write_and_update(POM_WITH_REVAPI_TRUE, beta=False)
        self.assertIn("<revapi.skip>false</revapi.skip>", result)
        self.assertNotIn("<revapi.skip>true</revapi.skip>", result)

    def test_stable_already_false_no_change(self):
        result = self._write_and_update(POM_WITH_REVAPI_FALSE, beta=False)
        self.assertEqual(result, POM_WITH_REVAPI_FALSE)

    def test_stable_missing_not_added(self):
        result = self._write_and_update(POM_WITHOUT_REVAPI, beta=False)
        self.assertNotIn("revapi.skip", result)
        self.assertEqual(result, POM_WITHOUT_REVAPI)


class TestRevapiCheck(unittest.TestCase):

    @patch("generate_utils.shutil.which", return_value="mvn")
    @patch("generate_utils.subprocess.run")
    def test_check_result(self, run, _):
        error = "java.class.removed: class com.azure.resourcemanager.advisor.models.ConfigurationListResult: Removed."
        for returncode, output, expected in (
            (0, "[INFO] Comparing [advisor:1.0.0] against [advisor:1.1.0].", (False, [])),
            (
                1,
                "[ERROR] Failed to execute goal: The following API problems caused the build to fail:\n"
                f"[ERROR] {error} https://revapi.org/error\n[ERROR] -> [Help 1]",
                (True, [error]),
            ),
            (1, "[ERROR] the following api problems caused the build to fail:", (True, [])),
            (1, "[ERROR] Could not resolve artifacts", None),
            (0, "[INFO] Skipping execution", (False, [])),
        ):
            with self.subTest(output=output):
                run.return_value = CompletedProcess([], returncode, stdout=output)
                self.assertEqual(check_revapi("advisor", "1.0.0"), expected)
                self.assertIn("-Drevapi.oldVersion=1.0.0", run.call_args.args[0])

    @patch("generate_utils.shutil.which", return_value="mvn")
    @patch("generate_utils.subprocess.run")
    def test_returns_cleaned_structured_breaking_items(self, run, _):
        output = (
            "\x1b[31m[INFO] Maven header\x1b[0m\n"
            "[ERROR] Failed to execute goal: The following API problems caused the build to fail:\n"
            "[ERROR] java.class.removed: class example.Removed: Removed. https://revapi.org/error\n"
            "[ERROR] java.method.removed: method void example.Removed::run(): Removed. https://revapi.org/error\n"
            "[ERROR] -> [Help 1]"
        )
        run.return_value = CompletedProcess([], 1, stdout=output)

        with self.assertNoLogs(level="WARNING"):
            result = check_revapi("advisor", "1.0.0")
        self.assertEqual(
            result,
            (
                True,
                [
                    "java.class.removed: class example.Removed: Removed.",
                    "java.method.removed: method void example.Removed::run(): Removed.",
                ],
            ),
        )

        run.return_value = CompletedProcess([], 0, stdout="[INFO] Maven success output")
        with self.assertNoLogs(level="WARNING"):
            self.assertEqual(check_revapi("advisor", "1.0.0"), (False, []))

        run.return_value = CompletedProcess(
            [], 1, stdout="[INFO] Maven diagnostic output\n[ERROR] Could not resolve artifacts"
        )
        with self.assertLogs(level="WARNING") as logs:
            self.assertIsNone(check_revapi("advisor", "1.0.0"))
        self.assertEqual(len(logs.records), 1)
        self.assertIn("Could not resolve artifacts", logs.output[0])
        self.assertNotIn("Maven diagnostic output", logs.output[0])


class TestValidationPackageOutput(unittest.TestCase):

    def _management_validation(
        self, changelog_breaking, revapi_result, run_mode="spec-pull-request", previous_ga_version="1.1.0",
        check_revapi_mock=None,
    ):
        module = "azure-resourcemanager-deviceregistry"
        folder = os.path.join("sdk", "deviceregistry", module)
        changelog = "### Features Added\n\n* `models.Example` was added\n"
        items = ["`models.Example` was removed"] if changelog_breaking else []
        if check_revapi_mock is None:
            check_revapi_mock = Mock(
                return_value=None if revapi_result is None else (
                    revapi_result,
                    ["java.class.removed: class example.Removed: Removed."] if revapi_result else [],
                )
            )
        with patch.multiple(
            "generate",
            generate_typespec_project=Mock(return_value=(True, False, folder, "deviceregistry", module)),
            is_first_release=Mock(return_value=False),
            infer_sdk_release_type=Mock(return_value="stable"),
            set_or_increase_version=Mock(return_value=("1.1.0", "1.2.0")),
            update_version=Mock(),
            update_revapi_skip=Mock(),
            compile_arm_package=Mock(return_value=True),
            get_latest_ga_version=Mock(return_value=previous_ga_version),
            compare_with_maven_package=Mock(return_value=(changelog_breaking, changelog, items.copy())),
            check_revapi=check_revapi_mock,
            update_changelog_version=Mock(),
            update_changelog_api_versions=Mock(),
        ):
            config = {
                "specFolder": ".",
                "headSha": "sha",
                "repoHttpsUrl": "https://github.com/Azure/azure-rest-api-specs",
                "runMode": run_mode,
            }
            result = sdk_automation_typespec_project("deviceregistry", config)["changelog"]
        return result, changelog, items, check_revapi_mock

    def test_management_validation_json_preserves_changelog_output(self):
        config = {
            "specFolder": ".",
            "headSha": "sha",
            "repoHttpsUrl": "https://github.com/Azure/azure-rest-api-specs",
            "runMode": "spec-pull-request",
        }
        module = "azure-resourcemanager-deviceregistry"
        folder = os.path.join("sdk", "deviceregistry", module)
        changelog = "### Breaking Changes\n\n#### `models.Error` was removed\n\n#### `models.MigrateResult` was removed\n"
        items = ["`models.Error` was removed", "`models.MigrateResult` was removed"]
        with patch.multiple(
            "generate",
            generate_typespec_project=Mock(return_value=(True, False, folder, "deviceregistry", module)),
            is_first_release=Mock(return_value=False),
            infer_sdk_release_type=Mock(return_value="stable"),
            set_or_increase_version=Mock(return_value=("1.1.0", "1.2.0")),
            update_version=Mock(),
            update_revapi_skip=Mock(),
            compile_arm_package=Mock(return_value=True),
            get_latest_ga_version=Mock(return_value="1.1.0"),
            compare_with_maven_package=Mock(return_value=(True, changelog, items.copy())),
            check_revapi=Mock(return_value=(True, ["java.class.removed: class example.Removed: Removed."])),
            update_changelog_version=Mock(),
            update_changelog_api_versions=Mock(),
        ):
            result = sdk_automation_typespec_project("deviceregistry", config)["changelog"]

        self.assertEqual(result["content"], changelog)
        self.assertEqual(result["breakingChangeItems"], items)

    def test_logs_revapi_only_breaking_items(self):
        for run_mode in ("spec-pull-request", "batch"):
            with self.subTest(run_mode=run_mode):
                with self.assertLogs(level="WARNING") as logs:
                    result, changelog, items, check_revapi_mock = self._management_validation(
                        False, True, run_mode=run_mode
                    )
                self.assertEqual(len(logs.records), 1)
                self.assertIn("[Revapi] Breaking-change detection mismatch", logs.output[0])
                self.assertIn("azure-resourcemanager-deviceregistry", logs.output[0])
                self.assertIn("revapi=true, changelog=false", logs.output[0])
                self.assertIn("previous GA: 1.1.0, current: 1.2.0", logs.output[0])
                self.assertIn(
                    "- java.class.removed: class example.Removed: Removed.",
                    logs.output[0],
                )
                self.assertEqual(check_revapi_mock.call_args.kwargs, {})
                self.assertTrue(result["hasBreakingChange"])
                self.assertEqual(result["content"], changelog)
                self.assertEqual(result["breakingChangeItems"], items)

    @patch("generate_utils.shutil.which", return_value="mvn")
    @patch("generate_utils.subprocess.run")
    def test_logs_revapi_output_with_discrepancy_summary(self, run, _):
        finding = "[ERROR] java.class.removed: class example.Removed: Removed. https://revapi.org/error"
        run.return_value = CompletedProcess(
            [], 1, stdout="[ERROR] The following API problems caused the build to fail:\n" + finding
        )
        with self.assertLogs(level="WARNING") as logs:
            result, _, _, _ = self._management_validation(False, None, check_revapi_mock=Mock(wraps=check_revapi))
        self.assertTrue(result["hasBreakingChange"])
        self.assertEqual(len(logs.records), 1)
        self.assertIn("Breaking-change detection mismatch", logs.output[0])
        self.assertIn("java.class.removed: class example.Removed: Removed.", logs.output[0])
        self.assertNotIn("https://revapi.org/error", logs.output[0])

    def test_does_not_log_other_revapi_and_changelog_results(self):
        for changelog_breaking, revapi_result in (
            (False, False), (True, True), (True, False), (False, None), (True, None)
        ):
            with self.subTest(changelog_breaking=changelog_breaking, revapi_result=revapi_result):
                with self.assertNoLogs(level="WARNING"):
                    result, changelog, items, check_revapi_mock = self._management_validation(
                        changelog_breaking, revapi_result
                    )
                expected_breaking = changelog_breaking if revapi_result is None else revapi_result
                self.assertEqual(result["hasBreakingChange"], expected_breaking)
                self.assertEqual(result["content"], changelog)
                self.assertEqual(result["breakingChangeItems"], items)
                self.assertEqual(check_revapi_mock.call_args.kwargs, {})

    def test_does_not_run_revapi_outside_validation_or_without_comparable_ga_version(self):
        for run_mode, previous_ga_version in (
            ("none", "1.1.0"), ("spec-pull-request", None), ("spec-pull-request", "1.2.0")
        ):
            with self.subTest(run_mode=run_mode, previous_ga_version=previous_ga_version):
                with self.assertNoLogs(level="WARNING"):
                    result, _, _, check_revapi_mock = self._management_validation(
                        False, True, run_mode=run_mode, previous_ga_version=previous_ga_version
                    )
                self.assertFalse(result["hasBreakingChange"])
                check_revapi_mock.assert_not_called()

    def test_data_plane_reports_sdk_version(self):
        folder = os.path.join("sdk", "service", "azure-service")
        with patch.multiple(
            generate_data,
            generate_typespec_project=Mock(return_value=(True, False, folder, "service", "azure-service")),
            set_or_default_version=Mock(return_value=("1.0.0", "2.0.0-beta.1")),
            compile_package=Mock(return_value=True),
            compare_with_maven_package=Mock(return_value=(False, "", [])),
            update_changelog_api_versions=Mock(),
        ):
            result = generate_data.sdk_automation_typespec_project(
                "service", {"specFolder": ".", "headSha": "sha", "repoHttpsUrl": "https://example.com"}
            )
        self.assertEqual(result["version"], "2.0.0-beta.1")


class TestIsFirstRelease(unittest.TestCase):

    GROUP = "com.azure.resourcemanager"
    MODULE = "azure-resourcemanager-foo"

    def _make_sdk_root(self, version_file_content):
        sdk_root = tempfile.mkdtemp()
        versioning_dir = os.path.join(sdk_root, "eng", "versioning")
        os.makedirs(versioning_dir, exist_ok=True)
        if version_file_content is not None:
            with open(os.path.join(versioning_dir, "version_client.txt"), "w") as f:
                f.write(version_file_content)
        return sdk_root

    def test_entry_missing_returns_true(self):
        content = (
            "# comment line\n"
            "com.azure.resourcemanager:azure-resourcemanager-other;1.2.0;1.2.0\n"
        )
        sdk_root = self._make_sdk_root(content)
        self.assertTrue(is_first_release(sdk_root, self.GROUP, self.MODULE))

    def test_entry_with_default_versions_returns_true(self):
        content = (
            "com.azure.resourcemanager:azure-resourcemanager-foo;1.0.0-beta.1;1.0.0-beta.1\n"
        )
        sdk_root = self._make_sdk_root(content)
        self.assertTrue(is_first_release(sdk_root, self.GROUP, self.MODULE))

    def test_entry_with_published_stable_returns_false(self):
        content = (
            "com.azure.resourcemanager:azure-resourcemanager-foo;1.2.0;1.3.0-beta.1\n"
        )
        sdk_root = self._make_sdk_root(content)
        self.assertFalse(is_first_release(sdk_root, self.GROUP, self.MODULE))

    def test_entry_with_bumped_beta_returns_false(self):
        content = (
            "com.azure.resourcemanager:azure-resourcemanager-foo;1.0.0-beta.2;1.0.0-beta.2\n"
        )
        sdk_root = self._make_sdk_root(content)
        self.assertFalse(is_first_release(sdk_root, self.GROUP, self.MODULE))

    def test_malformed_entry_returns_false(self):
        content = "com.azure.resourcemanager:azure-resourcemanager-foo;1.0.0-beta.1\n"
        sdk_root = self._make_sdk_root(content)
        self.assertFalse(is_first_release(sdk_root, self.GROUP, self.MODULE))

    def test_missing_file_returns_false(self):
        sdk_root = self._make_sdk_root(None)
        self.assertFalse(is_first_release(sdk_root, self.GROUP, self.MODULE))


class TestGeneratedSourceCleanup(unittest.TestCase):

    def test_resources_module_cleanup_is_disabled(self):
        self.assertFalse(should_remove_generated_source_code("azure-resourcemanager-resources"))

    def test_other_module_cleanup_is_enabled(self):
        self.assertTrue(should_remove_generated_source_code("azure-resourcemanager-compute"))


class TestChangelogApiVersions(unittest.TestCase):

    HEADER = "# Release History\n\n## 2.0.1 (Unreleased)\n\n"

    def setUp(self):
        root = tempfile.TemporaryDirectory()
        self.addCleanup(root.cleanup)
        self.sdk_root = Path(root.name)
        self.sdk_folder = Path("sdk", "compute", "azure-resourcemanager-compute")
        package = self.sdk_root / self.sdk_folder
        self.changelog = package / "CHANGELOG.md"
        self.metadata = package / "src" / "main" / "resources" / "META-INF" / f"{self.sdk_folder.name}_metadata.json"
        self.metadata.parent.mkdir(parents=True)

    def update(self):
        update_changelog_api_versions(self.sdk_root, self.sdk_folder, self.sdk_folder.name)

    def test_creates_features_section_and_preserves_older_release(self):
        old_release = "## 2.0.0 (2025-01-01)\n\n- Package API version: Compute to `2025-01-01`.\n"
        self.changelog.write_text(self.HEADER + "### Bugs Fixed\n\n- Fix.\n\n" + old_release, encoding="utf-8")
        self.metadata.write_text(json.dumps({"apiVersions": {"Compute": "2026-03-01"}}), encoding="utf-8")

        self.update()

        self.assertEqual(
            self.changelog.read_text(encoding="utf-8"),
            self.HEADER + "### Features Added\n\n- Package API version: Compute to `2026-03-01`.\n\n"
            "### Bugs Fixed\n\n- Fix.\n\n" + old_release,
        )

    def test_replaces_existing_bullets_and_places_new_bullet_first(self):
        self.changelog.write_text(
            self.HEADER + "- Package api-version Compute: 2025-01-01.\n\n"
            "### Features Added\n\n- Other feature.\n- Package API version: Compute to `2025-01-01`.\n",
            encoding="utf-8",
        )
        self.metadata.write_text(
            json.dumps({"apiVersions": {"Compute": "2026-03-01", "Disk": "2026-03-02", "Gallery": "2025-12-03"}}),
            encoding="utf-8",
        )

        self.update()
        self.update()

        self.assertEqual(
            self.changelog.read_text(encoding="utf-8"),
            self.HEADER + "### Features Added\n\n"
            "- Package API versions: Compute to `2026-03-01`, Disk to `2026-03-02`, and Gallery to `2025-12-03`.\n"
            "- Other feature.\n",
        )

    def test_updates_plural_bullet_for_two_services(self):
        self.changelog.write_text(
            self.HEADER + "### Features Added\n\n- Package API versions: Old entry.\n",
            encoding="utf-8",
        )
        self.metadata.write_text(
            json.dumps({"apiVersions": {"Compute": "2026-03-01", "Disk": "2026-03-02"}}),
            encoding="utf-8",
        )

        self.update()

        self.assertEqual(
            self.changelog.read_text(encoding="utf-8"),
            self.HEADER + "### Features Added\n\n- Package API versions: Compute to `2026-03-01` and Disk to `2026-03-02`.\n",
        )

    def test_missing_api_versions_leaves_changelog_unchanged(self):
        original = (self.HEADER + "### Features Added\n\n- Existing note.\n").encode()
        self.changelog.write_bytes(original)

        for metadata in (None, {}, {"apiVersions": {}}):
            with self.subTest(metadata=metadata):
                if metadata is not None:
                    self.metadata.write_text(json.dumps(metadata), encoding="utf-8")
                with self.assertLogs(level="WARNING"):
                    self.update()
                self.assertEqual(self.changelog.read_bytes(), original)


class TestUpdateCiPathFilters(unittest.TestCase):

    SERVICE = "network"
    MODULE = "azure-resourcemanager-network-extra"
    INCLUDE_PATH = "sdk/network/azure-resourcemanager-network-extra/"
    EXCLUDE_PATH = "sdk/network/azure-resourcemanager-network-extra/pom.xml"

    def setUp(self):
        self.ci_yml = {
            "trigger": {
                "paths": {
                    "include": ["sdk/network/existing/"],
                    "exclude": ["sdk/network/existing/pom.xml"],
                }
            },
            "pr": {
                "paths": {
                    "include": ["sdk/network/existing/"],
                    "exclude": ["sdk/network/existing/pom.xml"],
                }
            },
        }

    def test_adds_package_filters_and_preserves_existing_entries(self):
        self.assertTrue(update_ci_path_filters(self.ci_yml, self.SERVICE, self.MODULE))

        for trigger_type in ("trigger", "pr"):
            paths = self.ci_yml[trigger_type]["paths"]
            self.assertEqual(paths["include"], ["sdk/network/existing/", self.INCLUDE_PATH])
            self.assertEqual(paths["exclude"], ["sdk/network/existing/pom.xml", self.EXCLUDE_PATH])

    def test_is_idempotent(self):
        update_ci_path_filters(self.ci_yml, self.SERVICE, self.MODULE)

        self.assertFalse(update_ci_path_filters(self.ci_yml, self.SERVICE, self.MODULE))
        for trigger_type in ("trigger", "pr"):
            paths = self.ci_yml[trigger_type]["paths"]
            self.assertEqual(paths["include"].count(self.INCLUDE_PATH), 1)
            self.assertEqual(paths["exclude"].count(self.EXCLUDE_PATH), 1)

    def test_initializes_missing_filter_lists_for_each_trigger_type(self):
        expected_paths = {"include": self.INCLUDE_PATH, "exclude": self.EXCLUDE_PATH}
        for trigger_type in ("trigger", "pr"):
            for filter_type, expected_path in expected_paths.items():
                with self.subTest(trigger_type=trigger_type, filter_type=filter_type):
                    ci_yml = copy.deepcopy(self.ci_yml)
                    del ci_yml[trigger_type]["paths"][filter_type]

                    self.assertTrue(
                        update_ci_path_filters(ci_yml, self.SERVICE, self.MODULE)
                    )
                    self.assertEqual(
                        ci_yml[trigger_type]["paths"][filter_type], [expected_path]
                    )

    def test_initializes_absent_paths_mapping(self):
        del self.ci_yml["trigger"]["paths"]

        self.assertTrue(update_ci_path_filters(self.ci_yml, self.SERVICE, self.MODULE))
        self.assertEqual(
            self.ci_yml["trigger"]["paths"],
            {"include": [self.INCLUDE_PATH], "exclude": [self.EXCLUDE_PATH]},
        )

    def test_preserves_each_disabled_trigger_and_updates_the_other(self):
        for disabled_trigger in ("trigger", "pr"):
            with self.subTest(disabled_trigger=disabled_trigger):
                ci_yml = copy.deepcopy(self.ci_yml)
                ci_yml[disabled_trigger] = "none"

                self.assertTrue(update_ci_path_filters(ci_yml, self.SERVICE, self.MODULE))
                self.assertEqual(ci_yml[disabled_trigger], "none")

                enabled_trigger = "pr" if disabled_trigger == "trigger" else "trigger"
                self.assertIn(
                    self.INCLUDE_PATH, ci_yml[enabled_trigger]["paths"]["include"]
                )
                self.assertIn(
                    self.EXCLUDE_PATH, ci_yml[enabled_trigger]["paths"]["exclude"]
                )

    def test_preserves_both_disabled_triggers(self):
        ci_yml = {"trigger": "none", "pr": "none"}

        self.assertFalse(update_ci_path_filters(ci_yml, self.SERVICE, self.MODULE))
        self.assertEqual(ci_yml, {"trigger": "none", "pr": "none"})

    def test_is_idempotent_with_initialized_filters_and_disabled_trigger(self):
        ci_yml = copy.deepcopy(self.ci_yml)
        ci_yml["trigger"] = "none"
        del ci_yml["pr"]["paths"]["include"]
        del ci_yml["pr"]["paths"]["exclude"]

        self.assertTrue(update_ci_path_filters(ci_yml, self.SERVICE, self.MODULE))
        self.assertFalse(update_ci_path_filters(ci_yml, self.SERVICE, self.MODULE))
        self.assertEqual(ci_yml["trigger"], "none")
        self.assertEqual(ci_yml["pr"]["paths"]["include"], [self.INCLUDE_PATH])
        self.assertEqual(ci_yml["pr"]["paths"]["exclude"], [self.EXCLUDE_PATH])

    def test_skips_present_non_list_filter_and_updates_sibling(self):
        for malformed_value in (None, "sdk/network/pom.xml", {}):
            with self.subTest(malformed_value=malformed_value):
                ci_yml = copy.deepcopy(self.ci_yml)
                ci_yml["pr"]["paths"]["exclude"] = malformed_value

                with self.assertLogs(level="WARNING") as logs:
                    update_ci_path_filters(ci_yml, self.SERVICE, self.MODULE)
                self.assertIs(ci_yml["pr"]["paths"]["exclude"], malformed_value)
                self.assertIn(self.INCLUDE_PATH, ci_yml["pr"]["paths"]["include"])
                self.assertIn(self.INCLUDE_PATH, ci_yml["trigger"]["paths"]["include"])
                self.assertTrue(
                    any("pr.paths.exclude" in message for message in logs.output)
                )

    def test_skips_omitted_and_non_mapping_triggers(self):
        for malformed_value in (None, "None", "disabled", ["main"]):
            with self.subTest(malformed_value=malformed_value):
                ci_yml = copy.deepcopy(self.ci_yml)
                if malformed_value is None:
                    del ci_yml["trigger"]
                else:
                    ci_yml["trigger"] = malformed_value

                self.assertTrue(update_ci_path_filters(ci_yml, self.SERVICE, self.MODULE))
                if malformed_value is None:
                    self.assertNotIn("trigger", ci_yml)
                else:
                    self.assertIs(ci_yml["trigger"], malformed_value)
                self.assertIn(self.INCLUDE_PATH, ci_yml["pr"]["paths"]["include"])

    def test_skips_present_non_mapping_paths_and_updates_other_trigger(self):
        for malformed_value in (None, "sdk/network/", []):
            with self.subTest(malformed_value=malformed_value):
                ci_yml = copy.deepcopy(self.ci_yml)
                ci_yml["trigger"]["paths"] = malformed_value

                with self.assertLogs(level="WARNING") as logs:
                    self.assertTrue(
                        update_ci_path_filters(ci_yml, self.SERVICE, self.MODULE)
                    )
                self.assertIs(ci_yml["trigger"]["paths"], malformed_value)
                self.assertIn(self.INCLUDE_PATH, ci_yml["pr"]["paths"]["include"])
                self.assertTrue(
                    any("trigger.paths" in message for message in logs.output)
                )


class TestUpdateServiceFilesForNewLib(unittest.TestCase):

    def setUp(self):
        self.sdk_root = tempfile.mkdtemp()
        self.service = "network"
        self.module = "azure-resourcemanager-network-extra"
        self.service_dir = os.path.join(self.sdk_root, "sdk", self.service)
        self.module_dir = os.path.join(self.service_dir, self.module)
        os.makedirs(self.module_dir)

        with open(os.path.join(self.service_dir, "pom.xml"), "w") as f:
            f.write("<project><modules><module>existing</module></modules></project>")

        self.ci_file = os.path.join(self.service_dir, "ci.yml")
        with open(self.ci_file, "w") as f:
            yaml.safe_dump(
                {
                    "trigger": {
                        "paths": {
                            "include": ["sdk/network/existing/"],
                            "exclude": ["sdk/network/existing/pom.xml"],
                        }
                    },
                    "pr": {
                        "paths": {
                            "include": ["sdk/network/existing/"],
                            "exclude": ["sdk/network/existing/pom.xml"],
                        }
                    },
                    "extends": {
                        "parameters": {
                            "Artifacts": [
                                {
                                    "name": self.module,
                                    "groupId": "com.azure.resourcemanager",
                                    "safeName": "azureresourcemanagernetworkextra",
                                }
                            ]
                        }
                    },
                },
                f,
                sort_keys=False,
            )

    def tearDown(self):
        shutil.rmtree(self.sdk_root)

    def test_updates_filters_when_artifact_already_exists(self):
        update_service_files_for_new_lib(
            self.sdk_root, self.service, "com.azure.resourcemanager", self.module
        )

        with open(self.ci_file, "r") as f:
            ci_yml = yaml.safe_load(f)
        for trigger_type in ("trigger", "pr"):
            paths = ci_yml[trigger_type]["paths"]
            self.assertIn("sdk/network/azure-resourcemanager-network-extra/", paths["include"])
            self.assertIn(
                "sdk/network/azure-resourcemanager-network-extra/pom.xml", paths["exclude"]
            )

    def test_malformed_filters_do_not_block_artifact_update(self):
        with open(self.ci_file, "r") as f:
            ci_yml = yaml.safe_load(f)
        ci_yml["trigger"]["paths"] = None
        ci_yml["pr"]["paths"]["exclude"] = None
        ci_yml["extends"]["parameters"]["Artifacts"] = []
        with open(self.ci_file, "w") as f:
            yaml.safe_dump(ci_yml, f, sort_keys=False)

        update_service_files_for_new_lib(
            self.sdk_root, self.service, "com.azure.resourcemanager", self.module
        )

        with open(self.ci_file, "r") as f:
            updated_ci_yml = yaml.safe_load(f)
        self.assertIsNone(updated_ci_yml["trigger"]["paths"])
        self.assertIsNone(updated_ci_yml["pr"]["paths"]["exclude"])
        self.assertIn(
            "sdk/network/azure-resourcemanager-network-extra/",
            updated_ci_yml["pr"]["paths"]["include"],
        )
        self.assertEqual(
            updated_ci_yml["extends"]["parameters"]["Artifacts"][0]["name"], self.module
        )


if __name__ == "__main__":
    unittest.main()
