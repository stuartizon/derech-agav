# Architecture decision records

One file per decision, numbered in sequence. See [0001](0001-record-architecture-decisions.md) for how these work, and copy [template.md](template.md) to add one. A superseded record is marked "(superseded by NNNN)" in this list.

| # | Decision |
| --- | --- |
| [0001](0001-record-architecture-decisions.md) | Record architecture decisions |
| [0002](0002-one-monorepo.md) | Keep the app, content pipeline and shared schema in one repo |
| [0003](0003-android-first-in-kotlin-and-compose.md) | Build for Android first, in Kotlin with Jetpack Compose |
| [0004](0004-maplibre-with-offline-openstreetmap-tiles.md) | Draw the map with MapLibre from an offline OpenStreetMap extract |
| [0005](0005-detect-the-current-street-on-the-phone.md) | Detect the current street on the phone, with a short confidence window |
| [0006](0006-unlock-a-story-when-it-starts-playing.md) | Unlock a street when its story starts playing |
| [0007](0007-teaser-from-anywhere-full-story-on-the-street.md) | Show a teaser from anywhere and the full story only on the street |
| [0008](0008-narrate-with-pre-generated-cloud-tts.md) | Narrate with pre-generated cloud text-to-speech |
| [0009](0009-download-the-whole-citys-audio.md) | Download the whole city's audio, falling back to on-phone speech (superseded by 0032) |
| [0010](0010-no-accounts-progress-on-the-phone.md) | No accounts; keep progress on the phone |
| [0011](0011-location-only-while-using-the-app.md) | Ask for location only while the app is in use (copy and banner superseded by 0025, notifications ask by 0036) |
| [0012](0012-host-content-on-cloudflare-r2.md) | Host content on Cloudflare R2, and any web pages on Cloudflare Pages |
| [0013](0013-build-the-content-pipeline-in-python.md) | Build the content pipeline in Python |
| [0014](0014-english-only-in-v1-built-for-hebrew.md) | English only in v1, built so Hebrew can be added later |
| [0015](0015-no-analytics-crash-data-from-android-vitals.md) | No analytics; crash data from Android vitals only |
| [0016](0016-publish-content-as-versioned-json.md) | Publish content as versioned JSON files with permanent IDs |
| [0017](0017-ai-portraits-from-photos-where-possible.md) | Generate portraits with AI, from photos where possible (superseded by 0037) |
| [0018](0018-content-sources-and-credits.md) | Source content from the municipal street guide and OpenStreetMap (portraits superseded by 0037) |
| [0019](0019-build-and-publish-content-in-ci.md) | Build and publish content in CI |
| [0020](0020-app-id-and-minimum-android-version.md) | App ID `com.derechagav`, minimum Android 10 |
| [0021](0021-record-test-walks-as-gpx-in-debug-builds.md) | Record test walks as GPX tracks, in debug builds only (superseded by 0058) |
| [0022](0022-commit-screenshots-of-the-screens.md) | Commit screenshots of the app's screens, checked by the tests |
| [0023](0023-translate-the-street-guide-with-claude.md) | Translate the street guide with Claude, by hand |
| [0024](0024-narrate-with-gemini-tts-names-in-pointed-hebrew.md) | Narrate with Gemini TTS, with Hebrew names written in pointed Hebrew |
| [0025](0025-say-plainly-what-location-is-for.md) | Say plainly what location is for, and that it never leaves the phone |
| [0026](0026-android-media-session-for-lock-screen-controls.md) | Android's own media session for lock screen and earbud controls |
| [0027](0027-street-ids-from-the-national-street-register.md) | Take street IDs from the national street register (stories in the street shapes superseded by 0033, one row per name by 0044) |
| [0028](0028-keep-map-files-on-r2-by-content-hash.md) | Keep map files and their OpenStreetMap extract on R2, by content hash (pins superseded by 0041) |
| [0029](0029-build-the-map-from-a-pinned-openstreetmap-extract.md) | Build the map from a pinned OpenStreetMap extract |
| [0030](0030-our-own-english-street-names.md) | Keep our own English name for each street |
| [0031](0031-streets-named-since-2005-from-the-municipality-s-pdf.md) | Take the streets named since 2005 from the municipality's PDF |
| [0032](0032-download-every-recording-before-the-first-walk.md) | Download every recording before the first walk (list of recordings superseded by 0033) |
| [0033](0033-keep-stories-in-their-own-file-found-by-street-id.md) | Keep the stories in their own file, found by street ID (committing and bundling it superseded by 0035, the story's ID by 0043) |
| [0034](0034-point-the-app-to-the-current-stories-with-a-manifest.md) | Point the app to the current stories with a manifest on R2 (where pictures are, and that they're checked, superseded by 0042) |
| [0035](0035-download-the-stories-from-the-manifest.md) | Download the stories from the manifest, not the app (updates in the background superseded by 0054) |
| [0036](0036-ask-for-notifications-with-a-banner-on-the-map.md) | Ask for notifications with a banner on the map |
| [0037](0037-real-pictures-from-wikidata-and-commons.md) | Show real pictures from Wikidata and Wikimedia Commons (choosing and building superseded by 0042, no AI illustration by 0048, real pictures first by 0050) |
| [0038](0038-list-open-source-licenses-with-the-aboutlibraries-plugin.md) | List the open-source licenses with the AboutLibraries Gradle plugin |
| [0039](0039-download-pinned-files-with-gradle-download-task.md) | Download the pinned map files with gradle-download-task (pins superseded by 0041) |
| [0040](0040-serve-r2-files-from-files-derechagav-com.md) | Serve the R2 files from files.derechagav.com |
| [0041](0041-point-the-manifest-to-the-map.md) | Point the manifest to the map, and bundle the map it names |
| [0042](0042-choose-images-by-hand-and-build-them-in-ci.md) | Choose the images by hand in a committed list, and build them in CI (superseded by 0047) |
| [0043](0043-give-each-story-a-permanent-number.md) | Give each story a permanent number |
| [0044](0044-split-same-named-streets-far-apart-into-places.md) | Split same-named streets far apart into places, each with its own ID |
| [0045](0045-review-the-stories-on-a-site-on-r2.md) | Review the stories on a small site on R2 |
| [0046](0046-load-story-pictures-with-coil.md) | Load story pictures with Coil |
| [0047](0047-keep-the-finished-pictures-in-the-repo.md) | Keep the finished pictures in the repo (superseded by 0051) |
| [0048](0048-make-portraits-with-gemini-where-there-is-no-picture.md) | Make portraits with Gemini where there's no good picture (superseded by 0050) |
| [0049](0049-take-neighborhoods-from-openstreetmap.md) | Take neighborhoods from OpenStreetMap, chosen and named by hand |
| [0050](0050-paint-every-storys-picture-with-gemini.md) | Paint every story's picture with Gemini, in one style |
| [0051](0051-keep-the-pictures-on-r2.md) | Keep the pictures on R2, and list them in the repo |
| [0052](0052-put-the-story-groups-in-the-stories-file.md) | Put the story groups in the stories file |
| [0053](0053-play-the-recordings-in-opus.md) | Play the recordings in Opus, and keep the MP3s |
| [0054](0054-run-story-updates-in-the-foreground.md) | Run story updates in the foreground when Android allows it |
| [0055](0055-fetch-files-with-okhttp-several-at-once.md) | Fetch files with OkHttp, several at once |
| [0056](0056-show-smaller-images-and-keep-the-originals.md) | Show smaller images, and keep the originals |
| [0057](0057-save-each-walk-on-the-phone.md) | Save each walk on the phone |
| [0058](0058-tune-street-detection-from-beta-feedback.md) | Tune street detection from beta testers' feedback, without a walk recorder |
| [0059](0059-build-releases-in-ci-with-an-upload-key.md) | Build releases in CI, signed with an upload key |
| [0060](0060-license-the-code-and-the-content-separately.md) | License the code under Apache 2.0 and the content under CC BY-NC 4.0 |
