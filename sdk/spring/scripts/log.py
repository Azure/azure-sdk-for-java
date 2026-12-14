# Copyright (c) Microsoft Corporation. All rights reserved.
# Licensed under the MIT License.


import os

try:
    from termcolor import colored
except ImportError:
    def colored(content, *args, **kwargs):
        return content


class Log:
    DEBUG = 5
    INFO = 4
    WARN = 3
    ERROR = 2
    NONE = 1

    level = INFO
    color = True

    def __init__(self):
        self.level = Log.INFO
        if os.name == 'nt':
            os.system('color')

    def set_log_level(self, level):
        log_dict = {
            'debug': Log.DEBUG,
            'info': Log.INFO,
            'warn': Log.WARN,
            'error': Log.ERROR,
            'none': Log.NONE
        }
        self.level = log_dict[level]

    def set_color(self, color):
        self.color = color

    def debug(self, string):
        if self.level >= Log.DEBUG:
            content = '[DEBUG] {}'.format(string)
            if self.color:
                content = colored(content, 'yellow')
            print(content)

    def info(self, string):
        if self.level >= Log.INFO:
            content = '[INFO ] {}'.format(string)
            if self.color:
                content = colored(content, 'grey')
            print(content)

    def warn(self, string):
        if self.level >= Log.WARN:
            content = '[WARN ] {}'.format(string)
            if self.color:
                content = colored(content, 'red')
            print(content)

    def error(self, string):
        if self.level >= Log.ERROR:
            content = '[ERROR] {}'.format(string)
            if self.color:
                content = colored(content, 'red')
            print(content)

    def log_level_test(self):
        self.debug('This is debug log.')
        self.info('This is info log.')
        self.warn('This is warn log.')
        self.error('This is error log.')


log = Log()


if __name__ == '__main__':
    log.set_log_level('debug')
    log.log_level_test()
