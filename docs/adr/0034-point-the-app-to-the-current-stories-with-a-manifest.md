# 0034. Point the app to the current stories with a manifest on R2

Date: 2026-12-14

Superseded in part by [0042](0042-choose-images-by-hand-and-build-them-in-ci.md) (where pictures are on R2, and that the app checks them).

## Context

Story text, which streets tell each story, and the recordings change often: re-takes, respellings, newly linked streets. Today they reach people only with a new app, because the app bundles the stories file ([0033](0033-keep-stories-in-their-own-file-found-by-street-id.md)). The recordings, map files and street shapes on R2 are each stored under their own SHA-256 and never change ([0028](0028-keep-map-files-on-r2-by-content-hash.md)), so something has to say which of them is current. The map is to update without a new app too, later ([#154](https://github.com/stuartizon/derech-agav/issues/154)).

## Decision

- **One manifest at a fixed address**, `app/manifest/v2.json`, is the only file on R2 that changes, and the only one with a version in its name. It points to the current stories file by its SHA-256. The app finds the manifest and every file under one address built into it, our own `https://files.derechagav.com`, each other file at a path made from its hash (`app/stories/<sha256>.json`, `app/audio/<sha256>.mp3`, `app/pictures/<sha256>.webp`). So the stories file gives hashes only, and the files can move by pointing the domain elsewhere, without a new app. The app will check it now and then, and download what it doesn't have.
- **Everything else stays named by its hash.** The stories file goes to `app/stories/<sha256>.json`, next to the recordings in `app/audio/`.
- **Merging to `main` publishes.** When the stories change, the Pipeline workflow builds the stories file again, checks that every recording it lists is already on R2, uploads it, and only then writes the manifest. So the manifest never points to a file, or a recording, that isn't there.
- **The format version is in the address.** `v2` and the manifest's `format` are the version of its shape, not of its content: story fixes keep it at 2. It only goes up for a change an installed app can't read, and then CI writes both versions while older apps are still installed, so an app never reads a shape it doesn't understand.
- The manifest is cached for five minutes; the files it points to forever.

## Alternatives considered

- **One stories file at a fixed address, changed in place.** Simpler, with one file fewer. But the map needs a pointer to its hash-named files anyway, and can join this manifest with its own entry rather than adding another. The app checks often, and the manifest is a few hundred bytes against the stories file's 2 MB, though HTTP can ask whether a file changed without downloading it. Files named by their hash can be cached forever, rolled back by pointing the manifest at the previous hash, and checked against it once downloaded; a file changed in place needs a short cache and can only be checked by reading it.

## Consequences

- A story fix can reach installed apps without a new release, once the app follows the manifest ([#229](https://github.com/stuartizon/derech-agav/issues/229)).
- Only `main` publishes, so a branch's stories never reach installed apps. Story changes on a branch are checked on the review page instead, before merging.
- Old stories files and re-taken recordings stay on R2. They cost little, and a cleanup can come later.
- Cloudflare's `r2.dev` address is rate limited and not meant for production, so the app needs a custom domain before release; only the address changes.

## Amended

On 2026-12-16 the manifest went to format 2 at `app/manifest/v2.json` (from `app/v1/manifest.json`), pointing to the stories file by SHA-256 only, and the stories file to format 2, giving each recording and picture its SHA-256 only. A base address in the manifest was considered, but the app already needs one to find the manifest, and the domain is ours. Full addresses repeated the base address about 3,700 times, about 330 KB of the 2.2 MB file ([#365](https://github.com/stuartizon/derech-agav/issues/365)). Only debug builds were out, so `app/v1/manifest.json` was left pointing to the last format 1 stories rather than written alongside.

On 2026-12-18 the manifest went to format 3 at `app/manifest/v3.json`, and the stories file to format 3, when each story's `id` became a number ([0043](0043-give-each-story-a-permanent-number.md)). `app/manifest/v2.json` was left pointing to the last format 2 stories.

On 2026-12-27 the manifest went to format 4 at `app/manifest/v4.json`, and the stories file to format 4, when each story's `picture` was renamed `image`, the word used everywhere else ([#670](https://github.com/stuartizon/derech-agav/issues/670)). `app/manifest/v3.json` was left pointing to the last format 3 stories.

On 2026-12-30 the app started checking that it can read a stories file before using it ([#425](https://github.com/stuartizon/derech-agav/issues/425)), as the format version alone doesn't cover the stories already on a phone. After an app update, it deletes those the new version can't read and downloads the current ones, keeping the recordings and images. If newer stories turn out to be in a shape it can't read, it keeps those it has.
