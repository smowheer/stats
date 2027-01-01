# REQ-0011: Define subcategories for a single value

The user shall be able to define categories that apply only to elements with a certain value of another
category. If the category "AB" has the values "A" and "B", then "A" and "B" can each have subcategories
of their own.

## Status

Approved by Smowheer on 2027-01-01

## Goal

[G-0002: Organize what is counted in my own way](../goals/G-0002-own-categories.md)

## Acceptance criteria

- AC-1: For every category, the user can choose whether it applies to all elements, or only to those with one certain value of another category.
- AC-2: The screen for an element shows a subcategory only while the value it belongs to is selected.
- AC-3: A value can have several subcategories, and the values of a subcategory can have subcategories too.
- AC-4: If an element no longer has a value, it loses its values in the subcategories of that value when it is saved.
- AC-5: Renaming a category or a value keeps its subcategories.
- AC-6: A value or category that has subcategories cannot be removed. The app names the subcategories instead.
- AC-7: The list of categories shows each subcategory below the category it belongs to, with its value.

## Assumptions

- Category names are unique in the whole collection. "A" and "B" cannot both have a subcategory called "Kind".

## Verification

- AC-1: Test `a category is limited to one value of another` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-2: Test `subcategories appear with their value` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-3: Test `subcategories can be nested` in [model tests](../../app/src/test/java/io/github/smowheer/stats/StatsTest.kt)
- AC-4: Test `subcategories appear with their value` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-5: Test `renaming keeps subcategories` in [model tests](../../app/src/test/java/io/github/smowheer/stats/StatsTest.kt)
- AC-6: Test `what has subcategories is not removed` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-7: Test `a category is limited to one value of another` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
