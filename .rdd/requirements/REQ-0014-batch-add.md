# REQ-0014: Add many elements from a text list

The user shall be able to add many elements at once from any text that has one name per line, with or without a count,
such as a list kept before using the app.

## Status

Approved by Smowheer on 2026-12-31

## Goal

[G-0001: Count anything in seconds](../goals/G-0001-count-in-seconds.md)

## Acceptance criteria

- AC-1: From a pasted or typed text, every line such as "name1 | 12" becomes a new element with that count and no category values.
- AC-2: The separator between name and count can be changed, also to a space or a tab. If it occurs several times in a line, the last one counts.
- AC-3: Elements that are already in the app stay as they are. A line with the name of one is not added.
- AC-4: Before anything is added, the app shows how many elements will be added, how it understands the first one, and which lines cannot be added and why.
- AC-5: Lines that cannot be added stay in the text, so that they can be corrected and added afterwards.
- AC-6: The added counts have no saved time, so no last count is shown for them.
- AC-7: A line with only a name becomes an element with the count 0. The app shows beforehand how many lines have no count, because a wrong separator would look the same.

## Assumptions

- A name that already exists is more likely a list pasted twice than counts to add up.

## Out of scope

- Category values in the text. They are chosen afterwards.

## Verification

- AC-1: Test `a list is added at once` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-2: Test `a list is read with any separator` in [model tests](../../app/src/test/java/io/github/smowheer/stats/StatsTest.kt)
- AC-3: Test `lines that cannot be added stay in the text` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-4: Test `lines that cannot be added stay in the text` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-5: Test `lines that cannot be added stay in the text` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-6: Test `a list is added at once` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-7: Test `a line with only a name counts 0` in [model tests](../../app/src/test/java/io/github/smowheer/stats/StatsTest.kt)
- AC-7: Test `lines that cannot be added stay in the text` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
