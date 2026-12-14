# 0035. Download the stories from the manifest, not the app

Date: 2026-12-14

Supersedes in part [0033](0033-keep-stories-in-their-own-file-found-by-street-id.md), for committing the stories file and bundling it in the app.

## Context

Since [0034](0034-point-the-app-to-the-current-stories-with-a-manifest.md), every merge to `main` that changes the stories publishes the stories file to R2 and points the manifest to it. The app still bundled its own copy, committed to the repo, so a fixed story or a new take still needed a new app.

## Decision

- **The app bundles no stories.** It bundles the map, its style and font, and the street shapes. The stories file and the recordings download, on Wi-Fi, after Get started ([0032](0032-download-every-recording-before-the-first-walk.md)).
- **The app follows the manifest.** It fetches `app/v1/manifest.json`, at an address built into the app, then the stories file it points to, checked against its SHA-256, then every recording that file lists that the phone doesn't have. Only then does it switch to the new stories file, so the stories it has keep playing while newer ones download. When the manifest points to the stories it has, it fetches nothing else.
- **The download sends nothing about the user.** Every phone fetches the same files, whatever streets it's walked.
- **The stories file isn't committed.** The **publish-stories** job builds it when the translation, the recordings or the street index change on `main`. The workflows that change those commit only them, and nothing checks a committed copy.
- **Pull request builds follow `main`'s manifest too.** Story changes on a branch are listened to on the review page before they merge, not in the branch's app.

## Consequences

- A story fix or a new take reaches installed apps after it merges, the next time the download runs. For now that's when Get started is tapped, which is every time the app opens until onboarding is remembered.
- Recordings a newer stories file no longer lists stay on the phone until a cleanup comes.
- A Record stories run no longer builds the app, since the app wouldn't change.
- The app needs a connection once before its first walk, as before.
