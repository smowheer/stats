# REQ-0003: Sort by count or name

The app shall sort the list by count or by name. [Pinned elements](REQ-0013-pin-elements.md) come first and
are sorted the same way among themselves.

## Status

Proposed

## Goal

[G-0001: Count anything in seconds](../goals/G-0001-count-in-seconds.md)

## Acceptance criteria

- AC-1: Sorted by count, the highest count is first, and equal counts are in alphabetical order.
- AC-2: Sorted by name, elements are in alphabetical order, regardless of upper and lower case.
- AC-3: The chosen order is still set after the app is closed and opened again.

## Verification

- AC-1: Test `sorts by count and then by name` in [model tests](../../app/src/test/java/io/github/smowheer/stats/StatsTest.kt)
- AC-2: Test `sorts by name regardless of case` in [model tests](../../app/src/test/java/io/github/smowheer/stats/StatsTest.kt)
- AC-3: Test `the chosen order is remembered` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
