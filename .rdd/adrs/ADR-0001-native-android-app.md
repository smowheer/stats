# ADR-0001: Build a native Android app without extra libraries

## Status

Accepted by Smowheer on 2026-12-31

## Context

The app has to open and react quickly and keep its data on the phone. It is a small app with one
maintainer, who already has a native Android app, tracktime.

## Decision

Write the app in Kotlin with Android's own screen classes, like tracktime. Use no libraries in the app
itself, only for tests. Support Android 8.0 and later.

## Consequences

- The app stays small, starts fast, and has no app libraries to update.
- What works for one of the two apps can be reused in the other.
- Android's own classes look plainer than current Material designs.
- It does not run on iPhones or in a browser.

## Alternatives considered

- A web app would run on any phone and need no installation. But the browser may delete its data, and
  it cannot simply write a text file on the phone.
- Jetpack Compose makes screens shorter to write, but adds many libraries for four small screens.

## Related requirements

- [REQ-0002: Count with one tap](../requirements/REQ-0002-count-with-one-tap.md)
- [REQ-0008: Keep the data on the phone as plain text](../requirements/REQ-0008-plain-text-on-phone.md)
