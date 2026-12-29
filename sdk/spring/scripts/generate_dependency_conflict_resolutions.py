# Copyright (c) Microsoft Corporation. All rights reserved.
# Licensed under the MIT License.

"""Compare the local dependency list with one exported from a reference branch."""

import argparse
from pathlib import Path

from _constants import get_spring_boot_version_tag_prefix
from get_spring_boot_managed_external_dependencies import get_spring_boot_managed_external_dependencies_file_name
from log import log
from version_util import version_greater_than

REPO_ROOT = Path(__file__).resolve().parents[3]
EXTERNAL_DEPENDENCIES_FILE = REPO_ROOT / 'eng/versioning/external_dependencies.txt'
RESOLUTIONS_FILE = REPO_ROOT / 'sdk/spring/scripts/conflict_versions.txt'
SKIP_ID = 'org.eclipse.jgit:org.eclipse.jgit'


def read_versions(path):
    with path.open(encoding='utf-8') as file:
        return dict(line.split(';', 1) for line in map(str.strip, file) if line and not line.startswith('#'))


def generate_resolutions(local, reference, managed, prefix):
    if not any(key.startswith(prefix) for key in reference):
        raise ValueError(f'The reference file must contain {prefix} dependency entries.')

    for key in sorted(local.keys() | reference.keys()):
        if not key.startswith(prefix) or key[len(prefix):] == SKIP_ID:
            continue
        old, new = local.get(key), reference.get(key)
        if new == old:
            continue
        if new is None:
            log.warn(f'{key}: missing from the reference; review the proposed removal.')
            yield f'#remove;{key}\n'
        else:
            expected = managed.get(key[len(prefix):])
            if new != expected or (old is not None and not version_greater_than(new, old)):
                log.warn(f'{key}: local={old}, reference={new}, BOM={expected}; review the proposed version.')
            yield f'{key};{new}\n'


def main():
    parser = argparse.ArgumentParser(
        description='Generate a reviewable dependency conflict resolution file for a Spring Boot version.',
        epilog='Export eng/versioning/external_dependencies.txt from the reference branch and generate the managed BOM '
               'list for the requested Spring Boot version before running this command. Review conflict_versions.txt '
               'before running apply_dependency_conflict_resolutions.py.'
    )
    parser.add_argument('-b', '--spring-boot-version', required=True)
    parser.add_argument('--reference-file', type=Path, required=True, help='Exported external_dependencies.txt')
    args = parser.parse_args()
    prefix = get_spring_boot_version_tag_prefix(args.spring_boot_version)
    if not prefix or '.' not in args.spring_boot_version:
        parser.error('--spring-boot-version must be a full version with a dedicated Spring Boot dependency prefix.')
    managed_file = REPO_ROOT / get_spring_boot_managed_external_dependencies_file_name(args.spring_boot_version)
    resolutions = ''.join(generate_resolutions(
        read_versions(EXTERNAL_DEPENDENCIES_FILE), read_versions(args.reference_file), read_versions(managed_file), prefix
    ))
    RESOLUTIONS_FILE.write_text(resolutions, encoding='utf-8')
    log.info(f'Wrote {RESOLUTIONS_FILE}; review before applying the resolutions.')


if __name__ == '__main__':
    main()
