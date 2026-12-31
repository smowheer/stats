# ADR-0003: Hand out APK files signed with one fixed key

## Status

Accepted by Smowheer on 2026-12-31

## Context

The app is installed from a file. Android installs an update over an existing app only if both have the
same signature, and uninstalling the app deletes the counts.

## Decision

Sign every APK that is handed out with the same key and raise its version code each time, like
tracktime. Keep the key and its password outside this repository.

## Consequences

- Updates keep the counts.
- Losing the key forces an uninstall, so the key needs a safe copy.
- Updates do not arrive by themselves. Each one is installed by hand.

## Alternatives considered

- Google Play would deliver updates automatically, but needs a developer account and a review.
- The debug key needs no setup, but differs on every computer that builds the app.

## Related requirements

- [REQ-0008: Keep the data on the phone as plain text](../requirements/REQ-0008-plain-text-on-phone.md)
