# 0016. Publish content as one versioned SQLite database with permanent IDs

Date: 2026-11-28

## Context

The app needs street geometry for detection ([0005](0005-detect-the-current-street-on-the-phone.md)), people and their stories, and links between them. Content changes as stories are fixed and streets are added, and must update without an app release. User progress is stored against streets and people ([0010](0010-no-accounts-progress-on-the-phone.md)).

## Decision

- The pipeline builds one read-only **SQLite** database for the city, `content.sqlite`. Its layout lives in `schema/` ([0002](0002-one-monorepo.md)). Roughly:
  - `street`: permanent `id`, OpenStreetMap way IDs, names, neighbourhood
  - `street_segment`: geometry, with an R-tree spatial index
  - `person`: permanent `id`, names, dates, `tone` (playful or restrained), `portrait_kind` (photo-based or symbolic), portrait file
  - `street_person`: many-to-many, since some people have several streets and some streets have none
  - `story`: person, `lang`, `teaser`, `body`, `audio_file`, duration, source and credit
  - `neighbourhood`, and `meta` (content version, build date)
- **Street and person IDs are permanent.** They never change between content versions.
- `manifest.json` on R2 lists the current content version, with a URL, size and checksum for each file. The app checks it occasionally and, when the version changes, downloads the whole new database. It's a few MB, so no diffs.
- A copy of the database ships inside the app, so first launch works offline.

## Consequences

- Content can be fixed and extended without an app release.
- Renumbering IDs would wipe users' collections, so the pipeline must keep a stable ID mapping and check it at build time.
- Changes to the database layout need a matching app change. Old app versions must keep working with the database they have.
