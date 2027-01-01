# REQ-0012: Show all category values in the list

The list shall show how each element is categorized, without opening it.

## Status

Approved by Smowheer on 2027-01-01

## Goal

[G-0002: Organize what is counted in my own way](../goals/G-0002-own-categories.md)

## Acceptance criteria

- AC-1: Every category value of an element is shown in the list, on as many lines as it takes.
- AC-2: The values are in the order of the categories.
- AC-3: Each value has the color of its category. The names of all categories are shown in their colors above the list.
- AC-4: If a value contains the name of its category as a word, the list leaves that word out: "small A" in the category "A" is shown as "small". The saved value does not change.
- AC-5: A value is not shortened if nothing would be left of it, or if two values of the category would then look the same.
- AC-6: The first ten categories have different colors, which are readable in the light and the dark design.
- AC-7: A screen reader names the category of each value.
- AC-8: Several values of one category are next to each other, separated by commas, in the order of the values in the category.

## Assumptions

- Ten colors are enough. Further categories use the same colors again.

## Verification

- AC-1: Test `the list shows all values in full` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-2: Test `the list shows all values in full` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-3: Test `values have the color of their category` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-4: Test `values are shown without the name of their category` in [model tests](../../app/src/test/java/io/github/smowheer/stats/StatsTest.kt)
- AC-5: Test `values are shown without the name of their category` in [model tests](../../app/src/test/java/io/github/smowheer/stats/StatsTest.kt)
- AC-6: Test `category colors are different and readable` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-6: Test `category colors are readable in the dark` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-7: Test `values have the color of their category` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-8: Test `an element has several values where that is allowed` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
