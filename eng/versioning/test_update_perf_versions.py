# Copyright (c) Microsoft Corporation. All rights reserved.
# Licensed under the MIT License.

import os
import shutil
import subprocess
import sys
import tempfile
import unittest
from unittest.mock import patch

import update_versions


class TestUpdatePerfVersions(unittest.TestCase):
    def setUp(self):
        self.temp_dir = tempfile.TemporaryDirectory()
        self.root = self.temp_dir.name
        self.versioning = os.path.join(self.root, "eng", "versioning")
        os.makedirs(self.versioning)
        self._write("eng/versioning/version_client.txt",
                    "com.azure:stable;1.2.0;1.3.0-beta.1\n"
                    "io.clientcore:preview;1.0.0-beta.2;1.0.0-beta.3\n")
        self._write("eng/versioning/external_dependencies.txt", "")
        self.original = (
            "PackageVersions:\n"
            "- 'com.azure:stable': 1.1.0 # {x-version-update;com.azure:stable;dependency}\n"
            "  'io.clientcore:preview': 1.0.0-beta.1 # {x-version-update;io.clientcore:preview;dependency}\n"
            "- 'com.azure:stable': source\n"
        )
        self._write("sdk/one/perf-tests.yml", self.original)
        self._write("sdk/two/perf-tests.yaml", self.original)
        self.addCleanup(self.temp_dir.cleanup)

    def _write(self, path, content):
        path = os.path.join(self.root, path)
        os.makedirs(os.path.dirname(path), exist_ok=True)
        with open(path, "w", encoding="utf-8") as file:
            file.write(content)

    def _update(self, include, ga_only):
        with patch.object(update_versions, "__file__", os.path.join(self.versioning, "update_versions.py")):
            update_versions.update_versions_all(
                None, True, False, [], None, include, False, ga_only
            )
        self.assertEqual([], update_versions.exception_list)

    def _assert_perf_files(self, expected):
        for path in ("sdk/one/perf-tests.yml", "sdk/two/perf-tests.yaml"):
            with open(os.path.join(self.root, path), encoding="utf-8") as file:
                self.assertEqual(expected, file.read())

    def test_ga_only_updates_ga_and_preserves_preview_and_source(self):
        self._update(True, True)
        self._assert_perf_files(self.original.replace("1.1.0", "1.2.0"))

    def test_existing_option_still_updates_preview(self):
        self._update(True, False)
        self._assert_perf_files(
            self.original.replace("1.1.0", "1.2.0").replace("1.0.0-beta.1", "1.0.0-beta.2")
        )

    def test_perf_files_are_not_updated_without_opt_in(self):
        self._update(False, False)
        self._assert_perf_files(self.original)

    def test_release_command_updates_only_ga_pins(self):
        for name in ("update_versions.py", "utils.py"):
            shutil.copyfile(os.path.join(os.path.dirname(update_versions.__file__), name),
                            os.path.join(self.versioning, name))
        subprocess.run(
            [sys.executable, os.path.join(self.versioning, "update_versions.py"),
             "--auto-version-increment", "--skip-readme", "--include-perf-tests", "--perf-tests-ga-only"],
            cwd=self.root, check=True,
        )
        self._assert_perf_files(self.original.replace("1.1.0", "1.2.0"))

    def test_ga_only_also_applies_to_a_targeted_perf_file(self):
        target = os.path.join(self.root, "sdk", "one", "perf-tests.yml")
        with patch.object(update_versions, "__file__", os.path.join(self.versioning, "update_versions.py")):
            update_versions.update_versions_all(
                target, True, False, [], None, True, False, True
            )
        with open(target, encoding="utf-8") as file:
            self.assertEqual(self.original.replace("1.1.0", "1.2.0"), file.read())


if __name__ == "__main__":
    unittest.main()
