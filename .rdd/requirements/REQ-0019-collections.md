# REQ-0019: Keep several separate collections

The user shall be able to count different subjects in separate collections, and choose which one the
app opens with.

## Status

Approved by Smowheer on 2027-01-01

## Goal

[G-0002: Organize what is counted in my own way](../goals/G-0002-own-categories.md)

## Acceptance criteria

- AC-1: Each collection has its own elements, categories, counts, and total. Nothing done in one changes another.
- AC-2: The user can add, rename, and delete collections. Two collections cannot have the same name.
- AC-3: Two taps, on the menu and on a name, switch to another collection.
- AC-4: The user chooses one collection as the default. The app opens with it after it was left by going back or was closed.
- AC-5: After a short switch to another app, the same collection is still open.
- AC-6: If there are several collections, the first screen shows the name of the open one.
- AC-7: Before deleting a collection, the app says how many elements it has, and can be stopped. The last collection cannot be deleted.
- AC-8: After the update from a version without collections, the existing data is the first collection and the default.

## Out of scope

- A home screen widget that opens a collection. Smowheer does not want it for now.
- Moving elements from one collection to another.

## Verification

- AC-1: Test `collections are separate` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-2: Test `a collection is added and renamed` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-3: Test `collections are separate` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-4: Test `the app opens with the default collection` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-5: Test `the open collection stays open in the background` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-6: Test `a collection is added and renamed` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-7: Test `deleting a collection asks first` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-8: Test `data from before collections becomes the first one` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
