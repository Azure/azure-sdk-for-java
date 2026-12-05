# Copyright (c) Microsoft Corporation. All rights reserved.
# Licensed under the MIT License.

BeforeAll {
    . (Join-Path -Path $PSScriptRoot -ChildPath "..\helpers\Changelog-Helpers.ps1")
}

Describe "ConvertTo-SdkChangesMarkdown" {
    It "flattens class changes and preserves signatures and existing bullets" {
        $inputText = @'
### Breaking Changes

#### `models.ResourceInfo` was removed

#### `models.MetricValue` was modified

* `MetricValue()` was changed to private access
* `withTotal(java.lang.Double)` was removed

#### `models.CategoryType` was modified

* `models.CategoryType[] values()` -> `java.util.Collection values()`

#### `models.Snapshot$DefinitionStages` was modified

* Required stage 2 was added

### Features Added

* `models.Resource` was added

#### `models.MetricValue` was modified

* `count()` was added
'@
        $expected = @'
### Breaking Changes

- `models.ResourceInfo` was removed
- `models.MetricValue`: `MetricValue()` was changed to private access
- `models.MetricValue`: `withTotal(java.lang.Double)` was removed
- `models.CategoryType`: `models.CategoryType[] values()` -> `java.util.Collection values()`
- `models.Snapshot$DefinitionStages`: Required stage 2 was added

### Features Added

- `models.Resource` was added
- `models.MetricValue`: `count()` was added
'@
        ConvertTo-SdkChangesMarkdown $inputText | Should -BeExactly ($expected -replace "`r`n", "`n")
    }

    It "retains an added class heading as a bullet along with its members" {
        $inputText = @'
#### `fluent.ClustersClient` was added

* `beginUnlink(...)` was added
'@
        $expected = @'
- `fluent.ClustersClient` was added
- `fluent.ClustersClient`: `beginUnlink(...)` was added
'@
        ConvertTo-SdkChangesMarkdown $inputText | Should -BeExactly ($expected -replace "`r`n", "`n")
    }

    It "retains a modified heading without items and does not prefix later sections" {
        $inputText = @'
#### `models.Empty` was modified

### Features Added

* `models.Other` was added
'@
        $expected = @'
- `models.Empty` was modified

### Features Added

- `models.Other` was added
'@
        ConvertTo-SdkChangesMarkdown $inputText | Should -BeExactly ($expected -replace "`r`n", "`n")
    }

    It "preserves unrecognized headings and normalizes their bullets" {
        $inputText = @'
#### Dependency Updates

* Updated a dependency.
'@
        $expected = @'
#### Dependency Updates

- Updated a dependency.
'@
        ConvertTo-SdkChangesMarkdown $inputText | Should -BeExactly ($expected -replace "`r`n", "`n")
    }

    It "preserves unexpected indented content and stops applying the class prefix" {
        $inputText = @'
#### `models.Foo` was modified

* `bar()` was added
  Additional details
  * nested item
* unrelated item
'@
        $expected = @'
- `models.Foo`: `bar()` was added
  Additional details
  * nested item
- unrelated item
'@
        ConvertTo-SdkChangesMarkdown $inputText | Should -BeExactly ($expected -replace "`r`n", "`n")
    }

    It "handles empty input and Windows line endings" {
        ConvertTo-SdkChangesMarkdown "" | Should -BeExactly ""
        $inputText = "### Features Added`r`n`r`n* ``models.Resource`` was added"
        $expected = "### Features Added`n`n- ``models.Resource`` was added"
        ConvertTo-SdkChangesMarkdown $inputText | Should -BeExactly $expected
    }
}
