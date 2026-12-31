# REQ-0003: Sort by count, name, or last count

The app shall sort the list by count, by name, or by when each element was last counted. [Pinned elements](REQ-0013-pin-elements.md) come first and
are sorted the same way among themselves.

## Status

Approved by Smowheer on 2026-12-31

## Goal

[G-0001: Count anything in seconds](../goals/G-0001-count-in-seconds.md)

## Acceptance criteria

- AC-1: Sorted by count, elements are in the order of their counts. Equal counts are in alphabetical order.
- AC-2: Sorted by name, elements are in alphabetical order, regardless of upper and lower case.
- AC-3: The chosen order and direction are still set after the app is closed and opened again.
- AC-4: Sorted by last count, elements are in the order of the time when each was last counted up.
- AC-5: Every order is available ascending and descending. Until the user changes it, the highest count, the first letter, and the most recent time come first.
- AC-6: Sorted by last count, elements without a saved time are at the end in both directions.

## Verification

- AC-1: Test `sorts by count and then by name` in [model tests](../../app/src/test/java/io/github/smowheer/stats/StatsTest.kt)
- AC-2: Test `sorts by name regardless of case` in [model tests](../../app/src/test/java/io/github/smowheer/stats/StatsTest.kt)
- AC-3: Test `the chosen order is remembered` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-3: Test `each order keeps its own direction` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-4: Test `sorts by the last count` in [model tests](../../app/src/test/java/io/github/smowheer/stats/StatsTest.kt)
- AC-5: Test `every order can be turned around` in [model tests](../../app/src/test/java/io/github/smowheer/stats/StatsTest.kt)
- AC-5: Test `each order keeps its own direction` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-6: Test `every order can be turned around` in [model tests](../../app/src/test/java/io/github/smowheer/stats/StatsTest.kt)
