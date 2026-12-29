# 0005. Detect the current street on the phone, with a short confidence window

Date: 2026-11-28

## Context

The core of the app is knowing which street you're on so it can play that street's story. GPS in Tel Aviv's dense streets drifts by 10–30 m, so near a corner a naive lookup flips between streets. Unlocking happens as soon as a story starts playing ([0006](0006-unlock-a-story-when-it-starts-playing.md)), so a false match would both play and unlock a street the user never walked down.

## Decision

- Match location fixes to street segments on the phone, using the street geometry from the content ([0016](0016-publish-content-as-versioned-json.md)) in an in-memory spatial index built at startup, weighted by direction of travel.
- Declare a new current street only after it has been the best match over a short window of about 10 m walked. The window is measured in distance rather than seconds, so waiting at a corner never switches to the cross street. It is tuned on real walks: on the first two, 10 m named every street right and switched about 3–8 s sooner after a turn than 15 m, while 8 m already flipped briefly to a cross street on the first walk.
- A jump of more than 50 m from one fix to the next counts as movement, even when the phone reports standing still, as when GPS comes back after a bus ride or a fake GPS app moves you. The furthest GPS drifted between fixes while standing still on the first two walks was 34 m.
- Fixes with poor accuracy, fixes far from any street, and gaps in fixes keep the current street rather than clearing it.
- Once a street is current, there is no further distance to walk before its story plays.
- Until the first street is current, the streets matching the latest fix, best first, are the ones you might be on. Until one is current, a walk offers those with a story and lets you choose, rather than guessing. People usually start a walk standing still, and standing still doesn't make a street current, so the choice shows at once. A walk starts from the phone's last location if it's under 30 s old, as it is while the map shows the dot, since GPS takes a moment to find you. Replaying the two recorded walks from every point, the window alone never named a wrong first street, and walking mid-block found the street in about 7 s.
- Streets not named after people are still detected, so the app knows you've moved on, but have no story.

## Alternatives considered

- **A minimum distance walked before a street counts.** Rejected: it adds friction without serving the user. The confidence window is about accuracy, not effort.
- **Reverse geocoding through an online service.** Costs per lookup, needs a connection, and sends location off the phone.

## Consequences

- Detection works offline and sends nothing anywhere.
- The confidence window is a key thing to tune in the first test app.
- Very short streets and squares may need special handling.
