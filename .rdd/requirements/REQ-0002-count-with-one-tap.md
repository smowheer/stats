# REQ-0002: Count with one tap

The app shall change a count directly in the list.

## Status

Approved by Smowheer on 2026-12-31

## Goal

[G-0001: Count anything in seconds](../goals/G-0001-count-in-seconds.md)

## Acceptance criteria

- AC-1: One tap on an element's plus button raises its count by 1.
- AC-2: One tap on its minus button lowers its count by 1, but never below 0.
- AC-3: Counting does not move any element in the list. The order is updated when the search, the sorting, or a filter changes, or when the user comes back to the list.

## Verification

- AC-1: Test `plus and minus change the count` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-2: Test `plus and minus change the count` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-3: Test `counting does not move the element under the finger` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
