# stats
A counter app that lets you categorize anything you want to count

Stats is an Android app for one person's own list of things to count. Type a few letters to find an
element and tap + to count it, which also saves the date and time. The top shows how many elements there are and their
total count. Search, sorting, and filter are at the bottom, in reach of the thumb. The list
shows each value in the color of its category, and when each element was last counted. A long press copies its name, to search for it in another
app. Elements can be pinned to the top. Sort the list by count, name, or last count, in either direction, and filter it by the categories you
defined, such as "Starting letter" with the values a, c, f, and g. The menu entry "Elements per value" shows how many
elements have each value, and a tap on a value lists them. If you can't decide, "Get lucky" suggests
one of the elements with the lowest count. If a name doesn't exist yet, the
button at the bottom adds it, and all its categories can be chosen on one screen. A category can allow several
values for an element, such as all specialties of a person. A value can have
subcategories, which apply only to elements with that value.

Different subjects can have separate collections, each with its own elements and categories. The menu next
to the search field switches between them, and sets which one the app opens with. Its last entry shows which
version of the app is running.

The app has no internet access. It keeps each collection in one plain text file in its private storage, so
uninstalling the app deletes the data. The menu also adds many elements at once from a
list with lines such as `name | 12`. It exports the open collection, or only the elements shown by a search or filter, to a text file of your own
and imports such a file, which only adds what is missing; [ADR-0002](.rdd/adrs/ADR-0002-one-text-file.md) describes the format. If the phone's own backup is on, Android may include the files
in it. Android 8.0 or later is required.

## Build

With the Android SDK installed:

    ./gradlew testDebugUnitTest assembleDebug

Every pull request runs the same tests and build.

The APK is written to `app/build/outputs/apk/debug/`. It is signed with the debug key of the computer
that built it, and Android won't install an APK over one signed with another key. To sign with a key
of your own, whose alias is `stats`, set `STATS_KEYSTORE` and `STATS_KEYSTORE_PASSWORD` and run
`./gradlew assembleRelease`.

## Goals and requirements

What the app should do, and why, is written down in [`.rdd/`](.rdd/README.md), using
[rdd-metamodel](https://github.com/smowheer/rdd-metamodel). Check it with `sh .rdd/check.sh`, which
needs Rust.
