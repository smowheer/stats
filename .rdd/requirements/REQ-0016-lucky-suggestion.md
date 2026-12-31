# REQ-0016: Suggest an element with the lowest count

The user shall be able to have the app suggest an element that they counted least.

## Status

Approved by Smowheer on 2026-12-31

## Goal

[G-0001: Count anything in seconds](../goals/G-0001-count-in-seconds.md)

## Acceptance criteria

- AC-1: One tap on the first screen suggests one element with the lowest count. If several share it, the choice among them is random.
- AC-2: While a search or filter is active, only the elements in the list are considered.
- AC-3: The suggestion changes no count.
- AC-4: If several elements share the lowest count, the user can ask for another one of them.
- AC-5: From the suggestion, one tap leads to the element in the list, ready to be counted.

## Verification

- AC-1: Test `lucky suggests one of the lowest counts at random` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-2: Test `lucky considers only the filtered list` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-3: Test `lucky suggests one of the lowest counts at random` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-4: Test `lucky suggests one of the lowest counts at random` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-5: Test `lucky considers only the filtered list` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
