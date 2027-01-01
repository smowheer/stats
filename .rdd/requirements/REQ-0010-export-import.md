# REQ-0010: Export and import the data

The user shall be able to export the open [collection](REQ-0019-collections.md) to a plain text file of their own, and import such a file.

## Status

Approved by Smowheer on 2027-01-01

## Goal

[G-0001: Count anything in seconds](../goals/G-0001-count-in-seconds.md)

## Acceptance criteria

- AC-1: Export writes all categories, elements, counts, and times of the open collection as plain text to a file and place the user chooses.
- AC-2: Importing an exported file brings back exactly the exported data.
- AC-3: Import replaces everything in the open collection and leaves the others unchanged. Before that, the app says how much is replaced by how much, and can be stopped.
- AC-4: If a file cannot be imported, the app names the first line it does not understand and changes nothing.
- AC-5: A file written or changed by hand can be imported if it follows the format, also with Windows line ends.

## Out of scope

- Merging a file with the data in the app.
- Automatic exports.
- One file with all collections.

## Verification

- AC-1: Test `an exported file brings everything back` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-2: Test `an exported file brings everything back` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-3: Test `import asks before it replaces the data` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-3: Test `export and import use only the open collection` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-4: Test `a file with a mistake is not imported` in [screen tests](../../app/src/test/java/io/github/smowheer/stats/ScreensTest.kt)
- AC-4: Test `import names the first wrong line` in [model tests](../../app/src/test/java/io/github/smowheer/stats/StatsTest.kt)
- AC-5: Test `import accepts text written by hand` in [model tests](../../app/src/test/java/io/github/smowheer/stats/StatsTest.kt)
