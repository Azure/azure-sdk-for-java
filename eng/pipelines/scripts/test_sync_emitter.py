# Copyright (c) Microsoft Corporation. All rights reserved.
# Licensed under the MIT License.

import os
import subprocess
import unittest
from pathlib import Path
from tempfile import TemporaryDirectory
from unittest.mock import patch

import sync_emitter


class DesignatedLibraryTests(unittest.TestCase):
    def setUp(self):
        self.package = {"devDependencies": {}}
        self.cached = {
            "@azure-tools/openai-typespec": "1.34.1",
            "@azure-tools/typespec-liftr-base": "0.13.0",
            "@azure-tools/typespec-azure-portal-core": "0.73.0",
            "@typespec/openapi3": "1.17.0",
        }
        self.enterContext(patch.object(sync_emitter, "load_emitter_package_json", return_value=self.package))
        self.save = self.enterContext(patch.object(sync_emitter, "save_emitter_package_json"))
        self.specs = self.enterContext(
            patch.object(
                sync_emitter,
                "fetch_specs_dev_dependencies",
                return_value={
                    "@azure-tools/openai-typespec": "1.35.0",
                    "@azure-tools/typespec-liftr-base": "0.14.0",
                },
            )
        )
        versions = {
            "@azure-tools/typespec-azure-portal-core@latest": "0.74.0",
            "@typespec/openapi3@latest": "1.18.0",
        }
        self.npm = self.enterContext(patch.object(sync_emitter, "npm_view_version", side_effect=versions.__getitem__))

    def test_upgrades_other_libraries_but_preserves_openai(self):
        sync_emitter.add_designated_libraries(True, self.cached)

        self.assertEqual(
            self.package["devDependencies"],
            {
                "@azure-tools/openai-typespec": "1.34.1",
                "@azure-tools/typespec-liftr-base": "0.14.0",
                "@azure-tools/typespec-azure-portal-core": "0.74.0",
                "@typespec/openapi3": "1.18.0",
            },
        )

    def test_disabled_upgrades_preserve_all_libraries(self):
        sync_emitter.add_designated_libraries(False, self.cached)

        self.assertEqual(self.package["devDependencies"], self.cached)
        self.specs.assert_not_called()
        self.npm.assert_not_called()

    def test_missing_openai_pin_does_not_upgrade_it(self):
        del self.cached["@azure-tools/openai-typespec"]

        with self.assertRaisesRegex(ValueError, "Cannot preserve @azure-tools/openai-typespec"):
            sync_emitter.add_designated_libraries(True, self.cached)

        self.save.assert_not_called()


class SdkGenerationTests(unittest.TestCase):
    def test_uses_emitter_jdk_for_generation_and_retry_only(self):
        def fail_first_generation(args, **kwargs):
            if args == ["tsp-client", "update"]:
                raise subprocess.CalledProcessError(1, "tsp-client")

        with TemporaryDirectory() as directory:
            root = Path(directory)
            java_home = root / "jdk17"
            java_bin = java_home / "bin"
            java_bin.mkdir(parents=True)
            (java_bin / ("java.exe" if os.name == "nt" else "java")).touch()
            module = root / "sdk" / "example" / "azure-example"
            module.mkdir(parents=True)
            (module / "tsp-location.yaml").touch()

            with (
                patch.object(sync_emitter, "sdk_root", str(root), create=True),
                patch.dict(os.environ, {"JAVA_HOME": "build-jdk", "TYPESPEC_JAVA_HOME": str(java_home)}),
                patch.object(sync_emitter.subprocess, "check_call", side_effect=fail_first_generation) as check_call,
            ):
                sync_emitter.update_sdks()

                first, retry, snippets = check_call.call_args_list[:3]
                self.assertEqual(first.args[0], ["tsp-client", "update"])
                self.assertEqual(retry.args[0], ["tsp-client", "update", "--debug"])
                for call in (first, retry):
                    env = call.kwargs["env"]
                    self.assertEqual(env["JAVA_HOME"], str(java_home))
                    self.assertEqual(env["PATH"], str(java_bin) + os.pathsep + os.environ["PATH"])
                self.assertEqual(snippets.args[0], ["mvn", "--no-transfer-progress", "codesnippet:update-codesnippet"])
                self.assertIsNone(snippets.kwargs.get("env"))
                self.assertEqual(os.environ["JAVA_HOME"], "build-jdk")

    def test_rejects_missing_emitter_jdk_before_generation(self):
        with TemporaryDirectory() as directory:
            with patch.dict(os.environ, {"TYPESPEC_JAVA_HOME": directory}):
                with self.assertRaisesRegex(ValueError, "TypeSpec generation requires a JDK"):
                    sync_emitter.update_sdks()


if __name__ == "__main__":
    unittest.main()
