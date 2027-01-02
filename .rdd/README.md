# RDD artifacts

This directory is the source of truth for this repository's goals,
requirements, and significant architecture decisions. Keep artifacts specific
to this project; do not copy example artifacts from the RDD metamodel project.

## Layout

- `goals/`: desired outcomes and why they matter.
- `requirements/`: functional behavior and project constraints.
- `adrs/`: significant technical decisions and their trade-offs.
- `templates/`: starting formats for new artifacts.

## Conventions

[MODEL.md](MODEL.md) defines the artifact format, and [WORKFLOW.md](WORKFLOW.md)
how work moves from a request to a verified change. Update the index below when
adding an artifact, and keep language- or platform-specific practices in project
documentation.

## Goals

- [G-0001: Count anything in seconds](goals/G-0001-count-in-seconds.md)
- [G-0002: Organize what is counted in my own way](goals/G-0002-own-categories.md)

## Requirements

- [REQ-0001: Find elements by name](requirements/REQ-0001-find-by-name.md)
- [REQ-0002: Count with one tap](requirements/REQ-0002-count-with-one-tap.md)
- [REQ-0003: Sort by count, name, or last count](requirements/REQ-0003-sort.md)
- [REQ-0004: Filter by category values](requirements/REQ-0004-filter.md)
- [REQ-0005: Define and change categories](requirements/REQ-0005-define-categories.md)
- [REQ-0006: Add a fully categorized element quickly](requirements/REQ-0006-quick-add.md)
- [REQ-0007: Correct and delete elements](requirements/REQ-0007-correct-elements.md)
- [REQ-0008: Keep the data on the phone as plain text](requirements/REQ-0008-plain-text-on-phone.md)
- [REQ-0009: Record when each count happened](requirements/REQ-0009-record-times.md)
- [REQ-0010: Export and import the data](requirements/REQ-0010-export-import.md)
- [REQ-0011: Define subcategories for a single value](requirements/REQ-0011-subcategories.md)
- [REQ-0012: Show all category values in the list](requirements/REQ-0012-values-in-list.md)
- [REQ-0013: Pin elements to the top](requirements/REQ-0013-pin-elements.md)
- [REQ-0014: Add many elements from a text list](requirements/REQ-0014-batch-add.md)
- [REQ-0015: Show the total count and the number of elements](requirements/REQ-0015-total-count.md)
- [REQ-0016: Suggest an element with the lowest count](requirements/REQ-0016-lucky-suggestion.md)
- [REQ-0017: Copy an element's name](requirements/REQ-0017-copy-name.md)
- [REQ-0018: Fit many elements on one screen](requirements/REQ-0018-compact-list.md)
- [REQ-0019: Keep several separate collections](requirements/REQ-0019-collections.md)
- [REQ-0020: Show how many elements have each value](requirements/REQ-0020-elements-per-value.md)
- [REQ-0021: Show which version is running](requirements/REQ-0021-show-version.md)
- [REQ-0022: Keep the controls in reach of the thumb](requirements/REQ-0022-controls-in-reach.md)

## ADRs

- [ADR-0001: Build a native Android app without extra libraries](adrs/ADR-0001-native-android-app.md)
- [ADR-0002: Store each collection in one text file](adrs/ADR-0002-one-text-file.md)
- [ADR-0003: Hand out APK files signed with one fixed key](adrs/ADR-0003-signed-apk.md)
