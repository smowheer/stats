# REQ-0015: Show the total count and the number of elements

The first screen shall show the sum of all counts and the number of elements in the open collection, in small text at the top.

## Status

Approved by Smowheer on 2027-01-01

## Goal

[G-0001: Count anything in seconds](../goals/G-0001-count-in-seconds.md)

## Acceptance criteria

- AC-1: The total is the sum of the counts of all elements, and changes with every count.
- AC-2: While a search or filter is active, the sum of the elements in the list is shown next to the total.
- AC-3: The number of elements in the open collection is shown. While a search or filter is active, the number of elements in the list is shown next to it.
- AC-4: On a screen 360 dp wide with normal text size, this takes one line, together with the name of the collection. A long name is shortened first.

## Verification

- AC-1: Test `the total follows every count` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-2: Test `the total also shows the sum of a filtered list` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-3: Test `the number of elements is shown with the total` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-4: Test `numbers and a long collection name fit on one line` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
