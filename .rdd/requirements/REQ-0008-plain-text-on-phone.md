# REQ-0008: Keep the data on the phone as plain text

The app shall keep all elements, counts, and categories on the phone in a simple text format, and never lose them.

## Status

Proposed

## Goal

[G-0001: Count anything in seconds](../goals/G-0001-count-in-seconds.md)

## Acceptance criteria

- AC-1: Every change is saved at once and is still there after the app is closed and opened again.
- AC-2: The data is one text file that a person can read without the app.
- AC-3: If the app cannot read the file, it says so and leaves the file unchanged.
- AC-4: The app cannot use the internet: it does not request that permission.
- AC-5: Installing a newer version over an older one keeps all data.

## Open questions

- Where should the data live in the long run? In this version, the file is in the app's private storage. File managers cannot open it, and uninstalling the app deletes it. An export and import of the same file would solve both.

## Verification

- AC-1: Test `plus and minus change the count` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-2: Test `the file is readable text` in [model tests](../../app/src/test/java/io/github/smowheer/stats/StatsTest.kt)
- AC-3: Test `an unreadable file is reported and left unchanged` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-4: Test `the app has no internet permission` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-5: Unverified: version 0.2 has not been installed over version 0.1 on a phone yet.
