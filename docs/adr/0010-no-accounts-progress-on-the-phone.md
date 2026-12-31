# 0010. No accounts; keep progress on the phone

Date: 2026-11-28

## Context

The app is free, with no ads and no paid tier. The only per-user data is progress: which streets have been walked and which people collected ([0006](0006-unlock-a-story-when-it-starts-playing.md)). There's nothing to sync between users and no leaderboards.

## Decision

- No sign-up, login or user accounts.
- Progress is stored on the phone with Jetpack **DataStore**, as one small typed file: the unlocked street IDs, each with the date it was unlocked. Collected people follow from unlocked streets. IDs are the permanent ones from the content ([0016](0016-publish-content-as-versioned-json.md)).
- Android's Auto Backup carries progress to a new phone.

## Alternatives considered

- **Freemium with accounts.** A paid tier for other cities, AR or themed walks was considered, but the incentive to upgrade is weak for an app used on a handful of walks, and charging for freely licensed municipal content sits badly.
- **Leaderboards.** Would need accounts and a server that knows users' locations, and would invite cheating.
- **A Room (SQLite) database for progress.** Suits larger data, complex queries or many separate updates. Progress is at most around 1,500 small records, read as a whole, and counts like "15 of 48 in Lev Ha'ir" are trivial in memory. DataStore avoids a database layout and migrations. Room is an easy upgrade if progress grows into something richer, such as walk history or listening position per story.

## Consequences

- No backend for users, no personal data to protect, and a simple privacy policy.
- Progress is lost if Android backup is off and the phone is replaced.
- Funding, if ever needed, would come from donations or sponsorship, not the app.

## Amended

On 2026-12-31 the app got rules for what Android backs up ([#769](https://github.com/stuartizon/derech-agav/issues/769)): only the DataStore files, which hold the walked streets, past walks and settings. Android backs up at most 25 MB for each app, and the stories, which the app downloads again, are far over that.
