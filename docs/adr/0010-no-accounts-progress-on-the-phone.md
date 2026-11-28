# 0010. No accounts; keep progress on the phone

Date: 2026-11-28

## Context

The app is free, with no ads and no paid tier. The only per-user data is progress: which streets have been walked and which people collected ([0006](0006-unlock-a-story-when-it-starts-playing.md)). There's nothing to sync between users and no leaderboards.

## Decision

- No sign-up, login or user accounts.
- Progress is stored on the phone in a Room database, keyed by permanent street and person IDs ([0016](0016-publish-content-as-one-versioned-sqlite-database.md)).
- Android's Auto Backup carries progress to a new phone.

## Alternatives considered

- **Freemium with accounts.** A paid tier for other cities, AR or themed walks was considered, but the incentive to upgrade is weak for an app used on a handful of walks, and charging for freely licensed municipal content sits badly.
- **Leaderboards.** Would need accounts and a server that knows users' locations, and would invite cheating.

## Consequences

- No backend for users, no personal data to protect, and a simple privacy policy.
- Progress is lost if Android backup is off and the phone is replaced.
- Funding, if ever needed, would come from donations or sponsorship, not the app.
