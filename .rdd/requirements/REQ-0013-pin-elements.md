# REQ-0013: Pin elements to the top

The user shall be able to pin the elements they count most often, so that these are always at the top of
the list.

## Status

Approved by Smowheer on 2026-12-31

## Goal

[G-0001: Count anything in seconds](../goals/G-0001-count-in-seconds.md)

## Acceptance criteria

- AC-1: Pinned elements are above all others, with every sorting.
- AC-2: The screen for an element shows whether it is pinned, and can change it.
- AC-3: The list marks pinned elements.
- AC-4: A search or a filter also applies to pinned elements.
- AC-5: Pins are still set after the app is closed and opened again, and are part of an exported file.

## Out of scope

- Pinning elements automatically, such as those with the highest counts.

## Verification

- AC-1: Test `pinned elements come first` in [model tests](../../app/src/test/java/io/github/smowheer/stats/StatsTest.kt)
- AC-2: Test `an element is pinned on its screen` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-3: Test `an element is pinned on its screen` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-4: Test `pinned elements come first` in [model tests](../../app/src/test/java/io/github/smowheer/stats/StatsTest.kt)
- AC-5: Test `an element is pinned on its screen` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-5: Test `the file is readable text` in [model tests](../../app/src/test/java/io/github/smowheer/stats/StatsTest.kt)
