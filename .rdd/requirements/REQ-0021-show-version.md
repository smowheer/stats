# REQ-0021: Show which version is running

The user shall be able to see in the app which version of it is running, because new versions are
installed often and by hand.

## Status

Approved by Smowheer on 2027-01-02

## Goal

[G-0001: Count anything in seconds](../goals/G-0001-count-in-seconds.md)

## Acceptance criteria

- AC-1: The menu on the first screen shows the number of the installed version, as its last entry.

## Verification

- AC-1: Test `the menu shows the installed version` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
