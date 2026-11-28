# 0005. Detect the current street on the phone, with a short confidence window

Date: 2026-11-28

## Context

The core of the app is knowing which street you're on so it can play that street's story. GPS in Tel Aviv's dense streets drifts by 10–30 m, so near a corner a naive lookup flips between streets. Unlocking happens as soon as a story starts playing ([0006](0006-unlock-a-story-when-it-starts-playing.md)), so a false match would both play and unlock a street the user never walked down.

## Decision

- Match location fixes to street segments on the phone, using the street geometry from the content ([0016](0016-publish-content-as-versioned-json.md)) in an in-memory spatial index built at startup, weighted by direction of travel.
- Declare a new current street only after it has been the best match for a short window of a few seconds. The exact window is tuned on real walks.
- There is no minimum walking distance on a street.
- Streets not named after people are still detected, so the app knows you've moved on, but have no story.

## Alternatives considered

- **A minimum distance walked before a street counts.** Rejected: it adds friction without serving the user. The confidence window is about accuracy, not effort.
- **Reverse geocoding through an online service.** Costs per lookup, needs a connection, and sends location off the phone.

## Consequences

- Detection works offline and sends nothing anywhere.
- The confidence window is a key thing to tune in the first test app.
- Very short streets and squares may need special handling.
