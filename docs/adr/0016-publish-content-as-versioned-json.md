# 0016. Publish content as versioned JSON files with permanent IDs

Date: 2026-11-28

## Context

The app needs street geometry for detection ([0005](0005-detect-the-current-street-on-the-phone.md)), people and their stories, and links between them. Content changes as stories are fixed and streets are added, and must update without an app release. User progress is stored against streets and people ([0010](0010-no-accounts-progress-on-the-phone.md)).

The app covers Tel Aviv only, probably for good. All of its content (streets, people, teasers and full stories, without audio or images) is a few MB, small enough to load into memory in a fraction of a second.

## Decision

- The pipeline builds the content as **JSON files**:
  - `streets.geojson`: street geometry, with each street's permanent `id`, OpenStreetMap way IDs, names and neighbourhood
  - `content.json`:
    - `people`: permanent `id`, names, dates, `tone` (playful or restrained), `portrait_kind` (photo-based or symbolic), portrait file
    - `street_people`: many-to-many links, since some people have several streets and some streets have none
    - `stories`: person, `lang`, `teaser`, `body`, `audio_file`, duration, source and credit
    - `neighbourhoods`, and the content version and build date
- The format is defined as a **JSON Schema** in `schema/` ([0002](0002-one-monorepo.md)), exported from the pipeline's pydantic models ([0013](0013-build-the-content-pipeline-in-python.md)). The app's Kotlin types are generated from it, or checked against it, so a mismatch fails the build.
- **Street and person IDs are permanent.** They never change between content versions.
- The app loads the content into memory in the background at startup, and builds an **in-memory spatial index** of street segments for detection.
- The current content **ships inside the app**. `manifest.json` on R2 lists the latest content version with a URL, size and checksum for each file. The app checks it occasionally and, if there's a newer version, downloads the files whole. They're a few MB, so no diffs.

## Alternatives considered

- **A SQLite database, opened with Room.** Its strength is reading small pieces of a large dataset without loading it all. With one small dataset that doesn't help, and it would add a database layout and database code for content. Android's built-in SQLite also doesn't guarantee the R-tree spatial index module, so detection might have needed an in-memory index anyway.
- **A compact binary format** (Protocol Buffers or FlatBuffers). Faster to load and smaller, but more tooling for a small dataset, and harder to inspect.
- **Reading street shapes from the map tiles.** Tiles are simplified and cut up by zoom level, so they're unreliable for working out exactly which street you're on.

## Consequences

- Content is simple to produce, inspect and replace. Updates are a file swap.
- Content can be fixed between app releases.
- Querying is plain filtering in Kotlin, which is trivial at this size.
- If the app ever covered more cities, it would need one set of files per city, loading only the current one. SQLite would then be worth reconsidering.
- Renumbering IDs would wipe users' collections, so the pipeline must keep a stable ID mapping and check it at build time.
- Changes to the content format need a matching app change. Old app versions must keep working with the files they have.
- User progress is the app's own changing data, so it's stored separately, in DataStore ([0010](0010-no-accounts-progress-on-the-phone.md)).
