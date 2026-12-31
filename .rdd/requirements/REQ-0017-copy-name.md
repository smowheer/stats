# REQ-0017: Copy an element's name

The user shall be able to copy the name of an element quickly, to search for it in another app.

## Status

Approved by Smowheer on 2026-12-31

## Goal

[G-0001: Count anything in seconds](../goals/G-0001-count-in-seconds.md)

## Acceptance criteria

- AC-1: A long press on an element in the list copies its name, and nothing else, to the clipboard.
- AC-2: The app or Android confirms that the name was copied.

## Verification

- AC-1: Test `a long press copies the name` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-2: Test `a long press copies the name` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
