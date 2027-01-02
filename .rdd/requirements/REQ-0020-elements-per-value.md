# REQ-0020: Show how many elements have each value

The user shall be able to see on one page how many elements of the open collection have each category value,
and go from there to these elements.

## Status

Approved by Smowheer on 2027-01-02

## Goal

[G-0002: Organize what is counted in my own way](../goals/G-0002-own-categories.md)

## Acceptance criteria

- AC-1: The menu opens a page that shows all categories with all their values, in their order, and with each value the number of elements that have it.
- AC-2: Each category also has "not set", with the number of elements without a value. In a subcategory, this counts only elements that the subcategory applies to.
- AC-3: An element with several values in a category is counted for each of them.
- AC-4: The numbers are for the whole collection, also while a search or filter is active in the list.
- AC-5: A tap on a value opens the list with exactly the elements that were counted. That value is then the only filter, and a search is cleared.
- AC-6: Values that no element has are shown with 0 and cannot be tapped.
- AC-7: The values are next to each other in the color of their category, and subcategories are indented.

## Verification

- AC-1: Test `the page shows how many elements have each value` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-2: Test `elements are counted for each value` in [model tests](../../app/src/test/java/io/github/smowheer/stats/StatsTest.kt)
- AC-3: Test `elements are counted for each value` in [model tests](../../app/src/test/java/io/github/smowheer/stats/StatsTest.kt)
- AC-4: Test `a tap on a value shows its elements` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-5: Test `a tap on a value shows its elements` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-6: Test `the page shows how many elements have each value` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-7: Test `the page shows how many elements have each value` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
