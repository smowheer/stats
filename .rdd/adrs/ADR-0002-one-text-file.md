# ADR-0002: Store each collection in one text file

## Status

Accepted by Smowheer on 2027-01-01

## Context

The storage is not settled yet. For now it has to be a simple plain text format on the phone, which a
later version can read and convert. Renaming a category changes many elements in one step.

## Decision

Keep the data of each collection in one UTF-8 file in the app's private storage: `stats.txt` for the first collection, which was the only one in older versions,
and `stats-2.txt` and so on for the others. The first line names the
format and its version. Every other line is one category or subcategory, one element, or the time of one count, with
tabs between its parts:

```text
stats 5
category	Color	red	green
subcategory	Color	red	Shade	light	dark
category	Use	juice	cake	salad
several
element	Apple	12	Color	red	Shade	dark	Use	juice	Use	cake
pinned
counted	2026-12-31T16:25:32+01:00
counted	2026-12-31T18:03:10+01:00
```

A category line lists the name and the values. A subcategory line starts with the category and the value
it belongs to, and comes after that category. The line `several` follows a category or subcategory that
allows several values for an element. An element line lists the name, the count, and then
pairs of category and value, with one pair for each value. If the element is pinned, a line that says so follows it. Then come the times
of its counts, one per line and the oldest first, in
the local time of the phone with its offset from UTC. Every change writes the complete file to a new copy, which then replaces
the old one.

The file `collections.txt` lists the collections in the same style, with the file and the name of each.
The line `default` follows the one that the app opens with. Without this file, there is only the
first collection:

```text
collections 1
collection	stats.txt	Books
default
collection	stats-2.txt	Birds
```

Export writes the same text to a file that the user chooses with Android's own file picker, and import
reads it. Import checks more strictly than opening the app's own file, because a person may have
written or changed the text.

## Consequences

- A person can read an exported file, and a spreadsheet can open it.
- The file picker needs no permission, and also reaches cloud storage that the user has set up.
- A change is saved completely or not at all, also when many elements change.
- Updating from a version without collections converts nothing, so nothing can go wrong there. Going back
  to such a version shows only the first collection.
- Every tap writes the whole file of the open collection. That is fine for about a thousand elements and some
  ten thousand counts. With many more, the times should move to a file that only grows.
- Names and values cannot contain tabs or line breaks. The app replaces them with spaces.
- Values are stored by name, so renaming one has to change every element that uses it.
- The total is stored besides the times, because a typed total has none. It can be higher than the
  number of times, but never lower.
- Older versions wrote format 1, without times, format 2, without subcategories, format 3, without
  pins, and format 4, without categories that allow several values. The app still reads all of them.

## Alternatives considered

- One file with all collections would make every tap write them all, and a mistake in it would affect all of them.
- JSON is also text, but harder to read and to correct by hand.
- CSV needs a second file for the categories, and rules for quotation marks.
- A database handles more data and a history of counts, but is not plain text.

## Related requirements

- [REQ-0008: Keep the data on the phone as plain text](../requirements/REQ-0008-plain-text-on-phone.md)
- [REQ-0005: Define and change categories](../requirements/REQ-0005-define-categories.md)
- [REQ-0009: Record when each count happened](../requirements/REQ-0009-record-times.md)
- [REQ-0011: Define subcategories for a single value](../requirements/REQ-0011-subcategories.md)
- [REQ-0010: Export and import the data](../requirements/REQ-0010-export-import.md)
- [REQ-0019: Keep several separate collections](../requirements/REQ-0019-collections.md)
