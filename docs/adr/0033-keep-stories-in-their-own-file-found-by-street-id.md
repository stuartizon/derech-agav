# 0033. Keep the stories in their own file, found by street ID

Date: 2026-12-14

Supersedes in part [0027](0027-street-ids-from-the-national-street-register.md), for where the street shapes carry each street's story, and [0032](0032-download-every-recording-before-the-first-walk.md), for the list of recordings to download.

Superseded in part by [0035](0035-download-the-stories-from-the-manifest.md), for committing the stories file and bundling it in the app, and by [0043](0043-give-each-story-a-permanent-number.md), for the story's ID.

## Context

The street shapes carried each street's story, as the key of its guide entry, and the app bundled the translated guide and the list of recordings beside them. So linking a street to a story changed the street shapes, which are map data, built from OpenStreetMap and pinned in the app. The map and the stories change for different reasons and on different schedules, and both are to update without a new app: the map with [#154](https://github.com/stuartizon/derech-agav/issues/154) and the stories with [#229](https://github.com/stuartizon/derech-agav/issues/229). Story data has to be able to move on its own.

## Decision

- **The street shapes are map data only**: each street's line, permanent ID and names. They no longer say which story a street has.
- **One stories file**, `pipeline/data/processed/stories.json`, holds everything about the stories the app plays: each story's id, the English name of who or what it's about, its text (starting with its opening), recording (URL, SHA-256 and length) and the permanent IDs of the streets that tell it. Only stories with a recording and at least one street go in. A `format` number says which shape the file has.
- **Each story has its own `id`: its guide entry's Hebrew heading.** The app uses it to play a story once per walk, though several streets can tell it (Nordau Boulevard and Nordau Alley), so it can't be a street ID. It isn't the English `name` either: two stories are both called "Righteous Among the Nations", and English names change when they're respelled (Judah Leib became Yehuda Leib). The headings come straight from the guide, are all different, rarely change, and are what the street index's `guide_entry` already points to.
- **The app finds a street's story by the street's ID.** Street IDs are permanent and never reused ([0027](0027-street-ids-from-the-national-street-register.md)), so the map and the stories can change in either order: a story listing an ID the app's map doesn't have yet is ignored, and a street no story lists has none yet. Streets that share an ID share its story, including a bridge or numbered piece of a street that had no entry of its own.
- **`./go build-stories` builds it** from the translated guide, the recordings and the street index, and it's committed, like the files it comes from. The workflows that change those files (Translate street guide, Record stories, Refresh OpenStreetMap data) run it and commit it with them, and the pipeline's tests fail if it's out of date. The app bundles it for now, and downloads the recordings it lists.

## Alternatives considered

- **Build the stories file in CI only, not committed.** The app is built with Gradle outside Docker, so every app build, Android Studio's included, would first have to run the Python step in Docker.

## Consequences

- A change to which story a street has no longer changes the map or the street shapes.
- The stories file repeats the guide's text, so a text change shows in two files in a pull request.
- Publishing it to R2 behind a manifest, so the app picks up new stories without a new app, follows in [#229](https://github.com/stuartizon/derech-agav/issues/229).
