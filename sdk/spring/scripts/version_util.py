# Copyright (c) Microsoft Corporation. All rights reserved.
# Licensed under the MIT License.

import re
import unittest
from packaging.version import Version


def version_greater_than(source_version, target_version):
    """Return whether the source is at least as new as the target."""
    return _parse_maven_version(source_version) >= _parse_maven_version(target_version)


def _parse_maven_version(version):
    for suffix in ('.jre', '.Final', '.RELEASE', '.v'):
        version = version.partition(suffix)[0]
    version = re.sub(r'-RELEASE$', '', version, flags=re.IGNORECASE)
    # PEP 440 has no milestone qualifier. Sort milestones after beta and before RC.
    version = re.sub(r'-M(\d+)$', r'rc0.dev\1', version, flags=re.IGNORECASE)
    return Version(version)


class Tests(unittest.TestCase):
    def test_spring_boot_managed_dependency_upgrade(self):
        self.assertFalse(version_greater_than('2.21.7', '2.21.8'))
        self.assertTrue(version_greater_than('2.21.8', '2.21.7'))
        self.assertTrue(version_greater_than('2.21', '2.21'))

    def test_milestone_ordering(self):
        self.assertFalse(version_greater_than('3.0.0-beta2', '3.0.0-M1'))
        self.assertFalse(version_greater_than('3.0.0-M9', '3.0.0-M10'))
        self.assertFalse(version_greater_than('3.0.0-M10', '3.0.0-RC1'))
        self.assertFalse(version_greater_than('3.0.0-RC1', '3.0.0'))

    def test_version_greater_than(self):
        self.assertEqual(version_greater_than('1', '2'), False)
        self.assertEqual(version_greater_than('2', '1'), True)
        self.assertEqual(version_greater_than('1.0', '2'), False)
        self.assertEqual(version_greater_than('2.0', '1'), True)
        self.assertEqual(version_greater_than('1.1', '1'), True)
        self.assertEqual(version_greater_than('1', '1.1'), False)
        self.assertEqual(version_greater_than('1.0-RELEASE', '1.1'), False)
        self.assertEqual(version_greater_than('1.1-RELEASE', '1'), True)
        self.assertEqual(version_greater_than('1.1-RELEASE', '1.0'), True)
        self.assertEqual(version_greater_than('1.1-RELEASE', '1.0.1'), True)
        self.assertEqual(version_greater_than('1.1-RELEASE', '1.0.1-RELEASE'), True)
        self.assertEqual(version_greater_than('1.1-RELEASE', '1.1.1-RELEASE'), False)
        self.assertEqual(version_greater_than('2.7.4', '3.0.0-M5'), False)
        self.assertEqual(version_greater_than('3.0.0-M5', '2.7.4'), True)
        self.assertEqual(version_greater_than('3.0.0-M4', '3.0.0-M5'), False)
        self.assertEqual(version_greater_than('3.0.0-M5', '3.0.0-M4'), True)
        self.assertEqual(version_greater_than('3.0.0-M5', '3.0.0-RC1'), False)
        self.assertEqual(version_greater_than('3.0.0-RC1', '3.0.0-M5'), True)
        self.assertEqual(version_greater_than('3.0.0-RC1', '3.0.0-RC2'), False)
        self.assertEqual(version_greater_than('3.0.0-RC2', '3.0.0-RC1'), True)
        self.assertEqual(version_greater_than('11.2.3.jre17', '10.2.3.jre8'), True)
        self.assertEqual(version_greater_than('4.1.89.Final', '4.1.87.Final'), True)
        self.assertEqual(version_greater_than('6.2.0.RELEASE', '6.2.2.RELEASE'), False)
        self.assertEqual(version_greater_than('9.4.50.v20221201', '11.0.13'), False)
