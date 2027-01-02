# REQ-0022: Keep the controls in reach of the thumb

The user shall be able to operate the first screen at the bottom of the phone, where the thumb reaches it
more comfortably than at the top.

## Status

Approved by Smowheer on 2027-01-02

## Goal

[G-0001: Count anything in seconds](../goals/G-0001-count-in-seconds.md)

## Acceptance criteria

- AC-1: The search field, the menu, sorting, the filter with its selected values, and the categories button are below the list and above "Get lucky" and the button that adds an element.
- AC-2: They stay at the bottom when the list is short or empty.
- AC-3: While the keyboard is open, they are completely visible above it.

## Verification

- AC-1: Test `the controls are below the list` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-2: Test `the controls are below the list` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-3: Test `the controls are above the keyboard` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
