# REQ-0001: Find elements by name

The app shall find elements by typing part of their name.

## Status

Approved by Smowheer on 2027-01-01

## Goal

[G-0001: Count anything in seconds](../goals/G-0001-count-in-seconds.md)

## Acceptance criteria

- AC-1: Every typed letter narrows the list to the elements whose name contains the typed text.
- AC-2: Upper and lower case and accents make no difference.
- AC-3: The search field is on the first screen, without opening a menu.
- AC-4: While there is text in the search field, going back clears it and stays in the app. Without a search or [filter](REQ-0004-filter.md), going back leaves the app.

## Verification

- AC-1: Test `typing narrows the list` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-2: Test `search ignores case and accents` in [model tests](../../app/src/test/java/io/github/smowheer/stats/StatsTest.kt)
- AC-3: Test `typing narrows the list` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-4: Test `going back clears the search first` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
