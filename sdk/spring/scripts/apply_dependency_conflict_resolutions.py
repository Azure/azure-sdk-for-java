# Copyright (c) Microsoft Corporation. All rights reserved.
# Licensed under the MIT License.

"""Apply the reviewed output of generate_dependency_conflict_resolutions.py."""

import argparse

import in_place

from _constants import SPRING_BOOT_MAJOR_VERSION_PREFIX_DICT
from generate_dependency_conflict_resolutions import EXTERNAL_DEPENDENCIES_FILE, RESOLUTIONS_FILE, SKIP_ID
from log import log


def apply_resolutions(source_file, target_file):
    updates = {}
    removals = set()
    with source_file.open(encoding='utf-8') as file:
        for line in map(str.strip, file):
            if line.startswith('#remove;'):
                removals.add(line.split(';', 1)[1])
            elif line and not line.startswith('#'):
                key, value = line.split(';', 1)
                updates[key] = value
    skipped = {prefix + SKIP_ID for prefix in SPRING_BOOT_MAJOR_VERSION_PREFIX_DICT.values()}
    for key in sorted(skipped.intersection(updates.keys() | removals)):
        log.warn(f'Skipped {key}; it is managed independently.')
        updates.pop(key, None)
        removals.discard(key)
    if removals.intersection(updates):
        raise ValueError('A dependency cannot be both updated and removed.')
    if not updates and not removals:
        log.info('No dependency conflict resolutions to apply.')
        return

    with in_place.InPlace(target_file, encoding='utf-8') as file:
        for line in file:
            key, separator, _ = line.partition(';')
            if separator and not key.startswith('#'):
                if key in removals:
                    log.warn(f'Removed {key}.')
                    continue
                if key in updates:
                    value = updates.pop(key)
                    file.write(f'{key};{value}\n')
                    log.info(f'Updated {key} to {value}.')
                    continue
            file.write(line)
        if updates:
            file.write('\n# Resolved dependency versions\n')
            for key, value in updates.items():
                file.write(f'{key};{value}\n')


def main():
    parser = argparse.ArgumentParser(description='Apply reviewed dependency resolutions from conflict_versions.txt.')
    parser.parse_args()
    apply_resolutions(RESOLUTIONS_FILE, EXTERNAL_DEPENDENCIES_FILE)


if __name__ == '__main__':
    main()
