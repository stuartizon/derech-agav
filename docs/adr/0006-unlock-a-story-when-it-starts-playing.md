# 0006. Unlock a street when its story starts playing

Date: 2026-11-28

## Context

The app is gamified around walking: walked streets are coloured light pink on the map, and the person each one is named after joins your collection in My Tel Aviv. We need a rule for when a street counts as walked.

## Decision

A street, and the person it's named after, is unlocked the moment its story starts playing while you're on that street. Once unlocked it stays unlocked, and the story can be replayed from anywhere.

## Alternatives considered

- **Unlock only after most of the story has been heard.** Guards against skipping, but there are no leaderboards, so there's nothing to guard. It would also lose the unlock if you turn off the street mid-story.
- **Unlock after a minimum distance walked.** See [0005](0005-detect-the-current-street-on-the-phone.md).

## Consequences

- The rule is simple and forgiving.
- Correct street detection ([0005](0005-detect-the-current-street-on-the-phone.md)) matters more, because a false match unlocks immediately.
