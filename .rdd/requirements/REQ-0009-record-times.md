# REQ-0009: Record when each count happened

The app shall save the date and time of every count, from the first one on, and show the last one.

## Status

Approved by Smowheer on 2026-12-31

## Goal

[G-0001: Count anything in seconds](../goals/G-0001-count-in-seconds.md)

## Acceptance criteria

- AC-1: Every tap on plus saves the date and time of the tap, to the second and in the phone's local time.
- AC-2: A tap on minus also removes the element's latest saved time.
- AC-3: Typing a higher count saves no times. Typing a count below the number of saved times removes the latest ones.
- AC-4: Renaming an element, or changing its category values, keeps its times.
- AC-5: Data from version 0.1 can still be opened. Its counts are kept, without times.
- AC-6: The list shows for every element when it was last counted up, if that time was saved: the time for today, and the date for earlier days. After a tap on minus, this is the count before.
- AC-7: The screen for an element shows the date and the time of its last count.

## Out of scope

- Showing the other times, or counts per day or month. All times are saved, so this can be added later.

## Verification

- AC-1: Test `every count saves its time` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-2: Test `counting down removes the latest time` in [model tests](../../app/src/test/java/io/github/smowheer/stats/StatsTest.kt)
- AC-3: Test `a typed count adds no times and drops the latest surplus ones` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-4: Test `name, count and values can be corrected` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-4: Test `renaming a category and a value updates the elements` in [model tests](../../app/src/test/java/io/github/smowheer/stats/StatsTest.kt)
- AC-5: Test `data from older versions still opens` in [model tests](../../app/src/test/java/io/github/smowheer/stats/StatsTest.kt)
- AC-6: Test `the list shows the last count` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-7: Test `the element screen shows date and time of the last count` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
