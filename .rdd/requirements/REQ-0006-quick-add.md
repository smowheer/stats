# REQ-0006: Add a fully categorized element quickly

Adding a new element with a value in every category shall take one screen and as little input as possible.

## Status

Approved by Smowheer on 2026-12-31

## Goal

[G-0002: Organize what is counted in my own way](../goals/G-0002-own-categories.md)

## Acceptance criteria

- AC-1: Searching for a name that does not exist offers to add an element with that name.
- AC-2: The screen for a new element shows all categories that apply to it with all their values, and one tap selects a value.
- AC-3: The app never chooses a value by itself. A new element has none until the user taps one, also when the list is filtered.
- AC-4: Several similar elements can be added in a row: with "Save, add next", the values the user tapped stay for the next one.
- AC-5: A missing value can be added to a category without leaving the screen.
- AC-6: A name that already exists, regardless of upper and lower case, is not accepted.

## Out of scope

- Automatic values, such as a starting letter taken from the name, and suggestions.

## Verification

- AC-1: Test `a search without a result becomes a new element` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-2: Test `a search without a result becomes a new element` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-3: Test `a new element starts without values, also when filtered` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-4: Test `values stay for the next element` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-5: Test `a missing value is added on the element screen` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-6: Test `a name that exists is not accepted` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
