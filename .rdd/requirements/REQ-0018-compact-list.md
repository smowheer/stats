# REQ-0018: Fit many elements on one screen

The list shall show as many elements at once as it can while staying readable and easy to tap.

## Status

Approved by Smowheer on 2026-12-31

## Goal

[G-0001: Count anything in seconds](../goals/G-0001-count-in-seconds.md)

## Acceptance criteria

- AC-1: On a screen of 360 x 740 dp with normal text size, at least 12 elements are completely visible if their names and values take one line each.

## Verification

- AC-1: Test `twelve elements fit on the screen` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
