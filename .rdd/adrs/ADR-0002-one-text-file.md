# ADR-0002: Store everything in one text file

## Status

Proposed

## Context

The storage is not settled yet. For now it has to be a simple plain text format on the phone, which a
later version can read and convert. Renaming a category changes many elements in one step.

## Decision

Keep all data in one UTF-8 file, `stats.txt`, in the app's private storage. The first line names the
format and its version. Every other line is one category or one element, with tabs between its parts:

```text
stats 1
category	Color	red	green
element	Apple	12	Color	red
```

A category line lists the name and the values. An element line lists the name, the count, and then
pairs of category and value. Every change writes the complete file to a new copy, which then replaces
the old one.

## Consequences

- A person can read the file, and a spreadsheet can open it.
- A change is saved completely or not at all, also when many elements change.
- Every tap writes the whole file. That is fine for about a thousand elements, not for very many.
- Names and values cannot contain tabs or line breaks. The app replaces them with spaces.
- Values are stored by name, so renaming one has to change every element that uses it.
- Storing the time of every count would need another format.

## Alternatives considered

- JSON is also text, but harder to read and to correct by hand.
- CSV needs a second file for the categories, and rules for quotation marks.
- A database handles more data and a history of counts, but is not plain text.

## Related requirements

- [REQ-0008: Keep the data on the phone as plain text](../requirements/REQ-0008-plain-text-on-phone.md)
- [REQ-0005: Define and change categories](../requirements/REQ-0005-define-categories.md)
