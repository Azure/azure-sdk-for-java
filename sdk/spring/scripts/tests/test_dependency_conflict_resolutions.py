# Copyright (c) Microsoft Corporation. All rights reserved.
# Licensed under the MIT License.

import os
from pathlib import Path
import sys
import tempfile
import unittest
from unittest.mock import patch

from apply_dependency_conflict_resolutions import apply_resolutions
from generate_dependency_conflict_resolutions import generate_resolutions, read_versions
from log import Log
from sync_external_dependencies import get_args


class DependencyConflictTests(unittest.TestCase):
    def test_apply_plan_only_changes_the_requested_spring_boot_lane(self):
        with tempfile.TemporaryDirectory() as directory:
            target = Path(directory) / 'external_dependencies.txt'
            target.write_text(
                'springboot3_org.example:shared;8\n'
                'springboot4_org.example:shared;1\n'
                'springboot4_org.example:old-a;1\n'
                'springboot4_org.example:old-b;1\n'
                'springboot4_org.eclipse.jgit:org.eclipse.jgit;6\n',
                encoding='utf-8',
            )
            reference = {
                'springboot3_org.example:shared': '9',
                'springboot4_org.example:shared': '2',
                'springboot4_org.example:new': '1',
            }
            managed = {'org.example:shared': '2', 'org.example:new': '1'}
            resolutions = Path(directory) / 'conflict_versions.txt'
            resolutions.write_text(
                ''.join(generate_resolutions(read_versions(target), reference, managed, 'springboot4_')),
                encoding='utf-8',
            )
            apply_resolutions(resolutions, target)
            self.assertEqual(read_versions(target), {
                'springboot3_org.example:shared': '8',
                'springboot4_org.example:shared': '2',
                'springboot4_org.example:new': '1',
                'springboot4_org.eclipse.jgit:org.eclipse.jgit': '6',
            })

    def test_another_major_cannot_be_used_as_a_reference(self):
        with self.assertRaisesRegex(ValueError, 'reference file must contain springboot4_'):
            list(generate_resolutions({}, {'springboot3_org.example:shared': '1'}, {}, 'springboot4_'))

    def test_sync_infers_major_and_rejects_mismatched_override(self):
        with patch.object(sys, 'argv', ['sync_external_dependencies.py', '-b', '4.1.2']):
            self.assertEqual(get_args().spring_boot_major_version_number, '4')
        with patch.object(sys, 'argv', ['sync_external_dependencies.py', '-b', '4.1.2', '-sbmvn', '3']):
            with self.assertRaises(SystemExit) as error:
                get_args()
            self.assertEqual(error.exception.code, 2)

    def test_logger_does_not_run_windows_color_command_on_linux(self):
        with patch.object(os, 'name', 'posix'), patch.object(os, 'system') as shell:
            Log()
        shell.assert_not_called()
