# Copyright (c) Microsoft Corporation. All rights reserved.
# Licensed under the MIT License.

import importlib.util
from pathlib import Path
import re
import tempfile
import unittest
import xml.etree.ElementTree as ET


SCRIPT = Path(__file__).resolve().parents[1] / 'linting_suppression_generator.py'
SPEC = importlib.util.spec_from_file_location('linting_suppression_generator', SCRIPT)
generator = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(generator)


class CheckstyleSuppressionTests(unittest.TestCase):
    def test_merged_rule_diagnostics_generate_message_scoped_suppressions(self):
        prefix = 'io.clientcore.linting.extensions.checkstyle.checks.'
        api_rule = prefix + 'PublicApiTypeCheck'
        exception_rule = prefix + 'ExceptionHandlingCheck'
        file = '/repo/src/main/java/com/azure/Api.java'
        external = "Class 'External', is a class from external dependency. You should not use it as a return type."
        another_external = external.replace('External', 'Other')
        internal = '"Internal" is in an implementation package and should not be a return type for public API.'
        caught = 'Caught and thrown exceptions should include the caught exception as the cause: err.'
        another_caught = caught.replace('err', 'cause')
        direct_throw = 'Directly throwing a new exception is disallowed. Use the ClientLogger API instead.'
        _, suppressions = self.generate([
            (file, api_rule, external), (file, api_rule, another_external), (file, api_rule, internal),
            (file, exception_rule, caught), (file, exception_rule, another_caught), (file, exception_rule, direct_throw),
            (file, 'com.puppycrawl.tools.checkstyle.checks.javadoc.JavadocMethodCheck', 'Missing Javadoc.'),
        ])
        self.assertTrue(all(item['files'] == 'com.azure.Api.java' for item in suppressions))
        for rule, first, second, other in [(api_rule, external, another_external, internal),
                                           (exception_rule, caught, another_caught, direct_throw)]:
            patterns = [item['message'] for item in suppressions if item['checks'] == rule]
            self.assertCountEqual([[first, second], [other]], [
                [message for message in (first, second, other) if re.search(pattern, message)]
                for pattern in patterns
            ])
        self.assertEqual([{'files': 'com.azure.Api.java', 'checks': 'JavadocMethodCheck'}],
                         [item for item in suppressions if item['checks'] not in (api_rule, exception_rule)])

    def test_output_is_deterministic(self):
        entries = [('/repo/src/main/java/com/azure/B.java', 'ExampleCheck'),
                   ('/repo/src/main/java/com/azure/A.java', 'ExampleCheck')]
        first, _ = self.generate(entries)
        second, _ = self.generate(list(reversed(entries)))
        self.assertEqual(first, second)

    def test_windows_source_paths_are_normalized(self):
        _, suppressions = self.generate([(r'C:\repo\src\main\java\com\azure\Api.java', 'ExampleCheck')])
        self.assertEqual([{'files': 'com.azure.Api.java', 'checks': 'ExampleCheck'}], suppressions)

    def test_xml_attributes_are_escaped(self):
        text, suppressions = self.generate([('/repo/src/main/java/com/azure/Api&Other.java', 'ExampleCheck')])
        self.assertIn('Api&amp;Other.java', text)
        self.assertEqual('com.azure.Api&Other.java', suppressions[0]['files'])

    @staticmethod
    def generate(entries):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            (root / 'target').mkdir()
            report = ET.Element('checkstyle')
            for name, source, *message in entries:
                file = ET.SubElement(report, 'file', name=name)
                ET.SubElement(file, 'error', source=source, message=message[0] if message else 'Example.')
            ET.ElementTree(report).write(root / 'target/checkstyle-result.xml', encoding='utf-8')
            generator.generate_checkstyle_suppression_file(directory)
            output = root / 'checkstyle-suppressions.xml'
            return (output.read_text(encoding='utf-8'),
                    [element.attrib for element in ET.parse(output).getroot().findall('suppress')])


if __name__ == '__main__':
    unittest.main()
