# REQ-0013: Pin elements to the top

The user shall be able to pin the elements they count most often, so that these are always at the top of
the list.

## Status

Proposed

## Goal

[G-0001: Count anything in seconds](../goals/G-0001-count-in-seconds.md)

## Acceptance criteria

- AC-1: Pinned elements are above all others, with either sorting.
- AC-2: A long press on an element in the list pins it, or unpins it if it is pinned.
- AC-3: The screen for an element also shows whether it is pinned, and can change it.
- AC-4: The list marks pinned elements.
- AC-5: A search or a filter also applies to pinned elements.
- AC-6: Pins are still set after the app is closed and opened again, and are part of an exported file.

## Out of scope

- Pinning elements automatically, such as those with the highest counts.

## Verification

- AC-1: Test `pinned elements come first` in [model tests](../../app/src/test/java/io/github/smowheer/stats/StatsTest.kt)
- AC-2: Test `a long press pins and unpins` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-3: Test `an element is pinned on its screen` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-4: Test `a long press pins and unpins` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-5: Test `pinned elements come first` in [model tests](../../app/src/test/java/io/github/smowheer/stats/StatsTest.kt)
- AC-6: Test `a long press pins and unpins` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-6: Test `the file is readable text` in [model tests](../../app/src/test/java/io/github/smowheer/stats/StatsTest.kt)
