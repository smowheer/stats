# REQ-0008: Keep the data on the phone as plain text

The app shall keep all elements, counts, and categories on the phone in a simple text format, and never lose them.

## Status

Approved by Smowheer on 2027-01-01

## Goal

[G-0001: Count anything in seconds](../goals/G-0001-count-in-seconds.md)

## Acceptance criteria

- AC-1: Every change is saved at once and is still there after the app is closed and opened again.
- AC-2: The data of each [collection](REQ-0019-collections.md) is one text file that a person can read without the app.
- AC-3: If the app cannot read the file, it says so and leaves the file unchanged.
- AC-4: The app cannot use the internet: it does not request that permission.
- AC-5: Installing a newer version over an older one keeps all data.

## Verification

- AC-1: Test `plus and minus change the count` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-2: Test `the file is readable text` in [model tests](../../app/src/test/java/io/github/smowheer/stats/StatsTest.kt)
- AC-3: Test `an unreadable file is reported and left unchanged` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-4: Test `the app has no internet permission` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-5: Review in [RDD reviews](../../docs/rdd-reviews.md) on 2026-12-31 at `b4e8c36`
