# REQ-0004: Filter by category values

The app shall limit the list to selected category values.

## Status

Approved by Smowheer on 2027-01-01

## Goal

[G-0002: Organize what is counted in my own way](../goals/G-0002-own-categories.md)

## Acceptance criteria

- AC-1: With several values of one category selected, the list shows elements that have any of them.
- AC-2: With values of several categories selected, the list shows only elements that match in every one of these categories.
- AC-3: In every category, "not set" can be selected to find the elements without a value. In a subcategory, it finds only elements that the subcategory applies to.
- AC-4: A search applies on top of the filter.
- AC-5: While a filter is active, the first screen shows which values are selected.
- AC-6: An element with several values in a category is found by each of them, whatever its other values are.
- AC-7: While a filter is active, going back clears it and stays in the app. If there is also a search, going back clears only the search first.

## Verification

- AC-1: Test `filter matches any value within a category and all categories` in [model tests](../../app/src/test/java/io/github/smowheer/stats/StatsTest.kt)
- AC-2: Test `filter matches any value within a category and all categories` in [model tests](../../app/src/test/java/io/github/smowheer/stats/StatsTest.kt)
- AC-3: Test `filter finds elements without a value` in [model tests](../../app/src/test/java/io/github/smowheer/stats/StatsTest.kt)
- AC-3: Test `not set in a subcategory finds only elements it applies to` in [model tests](../../app/src/test/java/io/github/smowheer/stats/StatsTest.kt)
- AC-4: Test `search applies on top of the filter` in [model tests](../../app/src/test/java/io/github/smowheer/stats/StatsTest.kt)
- AC-5: Test `filtering shows the selected values` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-6: Test `filter finds an element by each of its values` in [model tests](../../app/src/test/java/io/github/smowheer/stats/StatsTest.kt)
- AC-7: Test `going back clears the search and then the filter` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
