# G-0001: Count anything in seconds

Someone who keeps counts of many things on their phone finds the right one and counts it up within
seconds, so that they count at the moment it happens.

## Status

Proposed

## Success criteria

- From opening the app, finding an element and counting it up takes a few letters and one tap.
- The counts can be trusted: they are not lost, and a wrong tap can be corrected.
- One look answers what was counted most.

## Assumptions

- One person uses the app on one Android phone.
- The list holds up to about 1,000 elements.

## Open questions

- Is the total per element enough, or should the app also know when each count happened? Times that
  are not recorded from the start cannot be added later.

## Requirements

- [REQ-0001: Find elements by name](../requirements/REQ-0001-find-by-name.md)
- [REQ-0002: Count with one tap](../requirements/REQ-0002-count-with-one-tap.md)
- [REQ-0003: Sort by count or name](../requirements/REQ-0003-sort.md)
- [REQ-0007: Correct and delete elements](../requirements/REQ-0007-correct-elements.md)
- [REQ-0008: Keep the data on the phone as plain text](../requirements/REQ-0008-plain-text-on-phone.md)
