# REQ-0006: Add a fully categorized element quickly

Adding a new element with a value in every category shall take one screen and as little input as possible.

## Status

Proposed

## Goal

[G-0002: Organize what is counted in my own way](../goals/G-0002-own-categories.md)

## Acceptance criteria

- AC-1: Searching for a name that does not exist offers to add an element with that name.
- AC-2: The screen for a new element shows all categories with all their values, and one tap selects a value.
- AC-3: If the list is filtered to a single value of a category, a new element starts with that value.
- AC-4: Several similar elements can be added in a row: the selected values stay for the next one.
- AC-5: A missing value can be added to a category without leaving the screen.
- AC-6: A name that already exists, regardless of upper and lower case, is not accepted.

## Open questions

- Should the app choose values by itself? For "Starting letter" a rule such as "the name starts with the value" would save the tap. Other categories would need other rules, or suggestions from similar elements.

## Verification

- AC-1: Test `a search without a result becomes a new element` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-2: Test `a search without a result becomes a new element` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-3: Test `a new element starts with the filtered value` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-4: Test `values stay for the next element` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-5: Test `a missing value is added on the element screen` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-6: Test `a name that exists is not accepted` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
