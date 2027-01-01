# REQ-0010: Export and import the data

The user shall be able to export the open [collection](REQ-0019-collections.md) to a plain text file of their own, and import such a file.

## Status

Approved by Smowheer on 2027-01-01

## Goal

[G-0001: Count anything in seconds](../goals/G-0001-count-in-seconds.md)

## Acceptance criteria

- AC-1: Export writes all categories, elements, counts, and times of the open collection as plain text to a file and place the user chooses.
- AC-2: Importing an exported file into an empty collection brings back exactly the exported data.
- AC-3: Import only adds to the open collection. It never changes, replaces, or deletes an element, a count, or a value that is there. The other collections stay unchanged.
- AC-4: If a file cannot be imported, the app names the first line it does not understand and changes nothing.
- AC-5: A file written or changed by hand can be imported if it follows the format, also with Windows line ends.
- AC-6: If a search or filter hides elements, export asks whether to write only the elements shown or all of them. Otherwise it writes all without asking.
- AC-7: An export of only the elements shown has these elements with their counts and times, and all categories. Its suggested file name says that it is a part.
- AC-8: An element in the file whose name is already in the collection is skipped.
- AC-9: Import adds the categories that the collection does not have, and the missing values to those it has. If a category applies to different elements in the collection than in the file, the collection's version stays, and new elements lose a value that does not fit it.
- AC-10: Before importing, the app says how many elements it adds and skips, how many categories and values it adds, and how many elements lose a value, and can be stopped. Afterwards it says how many elements were added and skipped.
- AC-11: If a new element has several values in a category that allows only one in the collection, the category allows several from then on. The app says so before importing.

## Out of scope

- Updating elements from a file, such as adding up the counts of both.
- Automatic exports.
- One file with all collections.

## Verification

- AC-1: Test `an exported file brings everything back` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-2: Test `an exported file brings everything back` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-3: Test `import adds and never changes what is there` in [model tests](../../app/src/test/java/io/github/smowheer/stats/StatsTest.kt)
- AC-3: Test `export and import use only the open collection` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-4: Test `a file with a mistake is not imported` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-4: Test `import names the first wrong line` in [model tests](../../app/src/test/java/io/github/smowheer/stats/StatsTest.kt)
- AC-5: Test `import accepts text written by hand` in [model tests](../../app/src/test/java/io/github/smowheer/stats/StatsTest.kt)
- AC-6: Test `export asks whether to write only what is shown` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-7: Test `export asks whether to write only what is shown` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-7: Test `a partial export survives a restart of the app` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-8: Test `import adds and never changes what is there` in [model tests](../../app/src/test/java/io/github/smowheer/stats/StatsTest.kt)
- AC-9: Test `import adds missing categories and values` in [model tests](../../app/src/test/java/io/github/smowheer/stats/StatsTest.kt)
- AC-10: Test `import says what it adds and skips` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-11: Test `import keeps several values` in [model tests](../../app/src/test/java/io/github/smowheer/stats/StatsTest.kt)
