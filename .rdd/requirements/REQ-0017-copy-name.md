# REQ-0017: Copy an element's name

The user shall be able to copy the name of an element quickly, to search for it in another app.

## Status

Proposed

## Goal

[G-0001: Count anything in seconds](../goals/G-0001-count-in-seconds.md)

## Acceptance criteria

- AC-1: One tap on a button at the element in the list copies its name, and nothing else, to the clipboard.
- AC-2: The app or Android confirms that the name was copied.

## Verification

- AC-1: Test `one tap copies the name` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-2: Test `one tap copies the name` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
