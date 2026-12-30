# 0035. Download the stories from the manifest, not the app

Date: 2026-12-14

Supersedes in part [0033](0033-keep-stories-in-their-own-file-found-by-street-id.md), for committing the stories file and bundling it in the app.

Superseded in part by [0054](0054-run-story-updates-in-the-foreground.md), for updates running as plain background work.

## Context

Since [0034](0034-point-the-app-to-the-current-stories-with-a-manifest.md), every merge to `main` that changes the stories publishes the stories file to R2 and points the manifest to it. The app still bundled its own copy, committed to the repo, so a fixed story or a new take still needed a new app.

## Decision

- **The app bundles no stories.** It bundles the map, its style and font, and the street shapes. The stories file and the recordings download, on Wi-Fi, after Get started ([0032](0032-download-every-recording-before-the-first-walk.md)).
- **The app follows the manifest.** It fetches `app/manifest/v2.json`, under an address built into the app, then the stories file it points to, checked against its SHA-256, then every recording that file lists that the phone doesn't have. The first stories file is used at once. Newer ones wait beside it, and the app switches to them when it opens or comes back to the screen, when their download finishes while it's open, or when a walk starts. It never switches during a walk, or while the walk's summary still shows its stories. Switching deletes the recordings and pictures the newer stories don't use. When the manifest points to the stories it has, it fetches nothing else.
- **It checks on open and once a day.** Once the phone has the stories, the app checks the manifest each time it opens, and once a day in the background with WorkManager periodic work, even if it isn't opened. The check runs on any connection, since the manifest and stories file are small, so the app knows about an update even on mobile data. Its recordings download quietly on Wi-Fi (or on mobile data, if the setting allows it), without the map's download card, since every story still plays meanwhile. Found on mobile data, they wait for Wi-Fi, and About says how many are waiting.
- **The first download runs in the foreground.** It's WorkManager work with a progress notification (a `dataSync` foreground service), so Android lets a download of about 800 MB run to the end instead of stopping it every few minutes. Updates are small and run as plain background work, since Android doesn't let work started in the background go into the foreground. While an update has new recordings to download, an ordinary quiet notification, "Updating stories", counts them, opens About when tapped, and goes when it ends. An update waiting for Wi-Fi shows no notification; About says so instead.
- **The download sends nothing about the user.** Every phone fetches the same files, whatever streets it's walked.
- **The stories file isn't committed.** The **publish-stories** job builds it when the translation, the recordings or the street index change on `main`. The workflows that change those commit only them, and nothing checks a committed copy.
- **Pull request builds follow `main`'s manifest too.** Story changes on a branch are listened to on the review page before they merge, not in the branch's app.

## Consequences

- A story fix or a new take reaches installed apps after it merges: it downloads within a day, or sooner when the app opens, and plays from the walk after that. A new picture shows in My Tel Aviv without a walk.
- A Record stories run no longer builds the app, since the app wouldn't change.
- The app needs a connection once before its first walk, as before.
