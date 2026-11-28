# 0007. Show a teaser from anywhere and the full story only on the street

Date: 2026-11-28

## Context

If any story can be heard from anywhere, there's little reason to walk a street to unlock it, which undercuts the game ([0006](0006-unlock-a-story-when-it-starts-playing.md)). But locking everything frustrates tourists planning a route, people curious about a street across town, and anyone who can't easily walk far.

## Decision

- Tapping a street you haven't walked shows a **teaser**: portrait, name, dates and a short intro, with a prompt to walk there to hear the full story.
- The **full story** (audio and text) plays only when you're on the street, which unlocks it.
- Once unlocked, the full story can be replayed from anywhere, including from My Tel Aviv.

## Alternatives considered

- **Lock everything until you're on the street.** The strongest game, but stingy and frustrating for many users of a free app.
- **Listen anywhere; only walking counts towards the collection.** Keeps all content open, but makes walking pointless for any story already heard at home.

## Consequences

- Every person needs both a teaser and a full story ([0016](0016-publish-content-as-one-versioned-sqlite-database.md)).
- The street panel has two states: teaser (not walked) and unlocked.
- The person screen is only reachable for unlocked people.
