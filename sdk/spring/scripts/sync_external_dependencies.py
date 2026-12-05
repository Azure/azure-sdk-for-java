############################################################################################################################################
# Sync third-party dependencies from the generated Spring Boot managed dependency list
# to `eng/versioning/external_dependencies.txt`.
#
# Generate the list with get_spring_boot_managed_external_dependencies.py, then run
# `python .\sdk\spring\scripts\sync_external_dependencies.py -b 4.1.2`.
# The Spring Boot major version is inferred from -b.
############################################################################################################################################

import in_place
import time
import os
import argparse
from version_util import version_greater_than

from log import log
from _constants import SPRING_BOOT_MAJOR_VERSION_PREFIX_DICT, get_spring_boot_version_tag_prefix

EXTERNAL_DEPENDENCIES_FILE = 'eng/versioning/external_dependencies.txt'
SKIP_IDS = [
    'org.eclipse.jgit:org.eclipse.jgit'  # Refs: https://github.com/Azure/azure-sdk-for-java/pull/13956/files#r468368271
]


def get_spring_boot_managed_external_dependencies_file_name(spring_boot_version):
    return 'sdk/spring/scripts/spring_boot_{}_managed_external_dependencies.txt'.format(spring_boot_version)


def get_args():
    parser = argparse.ArgumentParser()
    parser.add_argument('-b', '--spring-boot-dependencies-version', type=str, required=True)
    parser.add_argument(
        '--log',
        type = str,
        choices = ['debug', 'info', 'warn', 'error', 'none'],
        required = False,
        default = 'info',
        help = 'Set log level.'
    )
    parser.add_argument(
        '-sbmvn',
        '--spring-boot-major-version-number',
        type=str,
        choices=SPRING_BOOT_MAJOR_VERSION_PREFIX_DICT,
        help='Spring Boot major version. Defaults to the major version from -b.'
    )
    args = parser.parse_args()
    major = args.spring_boot_dependencies_version.split('.', 1)[0]
    if major not in SPRING_BOOT_MAJOR_VERSION_PREFIX_DICT:
        parser.error(f'Unsupported Spring Boot major version: {major}')
    if args.spring_boot_major_version_number is not None and args.spring_boot_major_version_number != major:
        parser.error('--spring-boot-major-version-number must match the major version from -b.')
    args.spring_boot_major_version_number = major
    log.set_log_level(args.log)
    return args


def main():
    start_time = time.time()
    change_to_repo_root_dir()
    args = get_args()
    log.debug('Current working directory = {}.'.format(os.getcwd()))
    file_name = get_spring_boot_managed_external_dependencies_file_name(args.spring_boot_dependencies_version)
    sync_external_dependencies(get_spring_boot_version_tag_prefix(args.spring_boot_major_version_number), file_name, EXTERNAL_DEPENDENCIES_FILE)
    elapsed_time = time.time() - start_time
    log.info('elapsed_time = {}'.format(elapsed_time))


def change_to_repo_root_dir():
    os.chdir(os.path.dirname(os.path.realpath(__file__)))
    os.chdir('../../..')


def sync_external_dependencies(version_prefix, source_file, target_file):
    # Read artifact version from source_file.
    dependency_dict = {}
    with open(source_file) as file:
        for line in file:
            line = line.strip()
            if line.startswith('#') or not line:
                file.write(line)
            else:
                key_value = line.split(';', 1)
                key = key_value[0]
                value = key_value[1]
                dependency_dict[version_prefix + key] = value
    # Write artifact versions into target file.
    with in_place.InPlace(target_file) as file:
        for line in file:
            line = line.strip()
            if line.startswith('#') or not line:
                file.write(line)
            else:
                key, value = line.split(';', 1)
                if key not in SKIP_IDS and key in dependency_dict:
                    value_in_dict = dependency_dict[key]
                    if version_greater_than(value, value_in_dict):
                        log.warn('Version update skipped. key = {}, value = {}, new_value = {}'.format(key, value, value_in_dict))
                        file.write(line)
                    elif version_greater_than(value_in_dict, value):
                        log.info('Version updated. key = {}, value = {}, new_value = {}'.format(key, value, value_in_dict))
                        file.write('{};{}'.format(key, value_in_dict))
                    else:
                        file.write(line)
                else:
                    file.write(line)
            file.write('\n')


if __name__ == '__main__':
    main()
