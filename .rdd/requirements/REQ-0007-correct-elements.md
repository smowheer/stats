# REQ-0007: Correct and delete elements

The user shall be able to correct everything about an element, and delete it.

## Status

Approved by Smowheer on 2026-12-31

## Goal

[G-0001: Count anything in seconds](../goals/G-0001-count-in-seconds.md)

## Acceptance criteria

- AC-1: The name, the count, and the category values of an element can be changed on one screen.
- AC-2: Deleting an element asks for confirmation first.

## Verification

- AC-1: Test `name, count and values can be corrected` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-2: Test `deleting an element asks first` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
