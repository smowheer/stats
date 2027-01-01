# REQ-0005: Define and change categories

The user shall define any number of categories, each with a name and a list of values, and change them at any time. Existing elements follow the change.

## Status

Approved by Smowheer on 2027-01-01

## Goal

[G-0002: Organize what is counted in my own way](../goals/G-0002-own-categories.md)

## Acceptance criteria

- AC-1: Several values can be entered at once, separated by commas, such as "a, c, f, g".
- AC-2: An element has at most one value in each category, unless the category allows several, and may have none.
- AC-3: Renaming a category keeps the values of all elements.
- AC-4: Renaming a value changes it in every element that has it.
- AC-5: Removing a value or a category keeps the elements and their counts, and only takes that value from them.
- AC-6: Before removing a value that elements use, the app says how many elements are affected, and can be stopped.
- AC-7: A new value can be inserted at any place between the existing values, such as "a.1" between "a" and "b".
- AC-8: The order of the values can be changed by dragging them.
- AC-9: Inserting and reordering values changes no element.
- AC-10: The app shows the values in this order wherever they can be chosen.
- AC-11: The order of the categories can be changed by dragging them. The app uses it wherever it shows categories or an element's values.
- AC-12: Subcategories move together with their category, and can be reordered among those of the same value.
- AC-13: Reordering categories changes no element.
- AC-14: The user can set for each category that it allows several values. An element can then have any number of its values at the same time. New categories allow one.
- AC-15: This setting cannot be turned off while an element has several values in the category. The app names such elements instead.

## Out of scope

- Tags that belong to no category.

## Verification

- AC-1: Test `a category is defined with comma separated values` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-2: Test `choosing a value replaces the previous one` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-3: Test `renaming a category and a value updates the elements` in [model tests](../../app/src/test/java/io/github/smowheer/stats/StatsTest.kt)
- AC-4: Test `renaming a category and a value updates the elements` in [model tests](../../app/src/test/java/io/github/smowheer/stats/StatsTest.kt)
- AC-5: Test `removing a value or a category keeps elements and counts` in [model tests](../../app/src/test/java/io/github/smowheer/stats/StatsTest.kt)
- AC-6: Test `removing a used value asks first` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-7: Test `a value is inserted between two others` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-8: Test `values are reordered by dragging` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-9: Test `a value is inserted between two others` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-9: Test `values are reordered by dragging` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-10: Test `a value is inserted between two others` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-11: Test `categories are reordered by dragging` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-12: Test `reordering categories keeps subcategories with their value` in [model tests](../../app/src/test/java/io/github/smowheer/stats/StatsTest.kt)
- AC-12: Test `subcategories are reordered by dragging` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-13: Test `categories are reordered by dragging` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-14: Test `an element has several values where that is allowed` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-15: Test `several values are turned off only when no element has them` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
