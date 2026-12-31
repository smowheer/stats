# REQ-0015: Show the total count

The first screen shall show the sum of all counts, in small text at the top.

## Status

Approved by Smowheer on 2026-12-31

## Goal

[G-0001: Count anything in seconds](../goals/G-0001-count-in-seconds.md)

## Acceptance criteria

- AC-1: The total is the sum of the counts of all elements, and changes with every count.
- AC-2: While a search or filter is active, the sum of the elements in the list is shown next to the total.

## Verification

- AC-1: Test `the total follows every count` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-2: Test `the total also shows the sum of a filtered list` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
