# 0055. Fetch files with OkHttp, several at once

Date: 2026-12-30

## Context

The app downloads about 3,700 small recordings and images before the first walk ([0032](0032-download-every-recording-before-the-first-walk.md)). It fetched them one at a time, so it spent most of that time waiting for each file to start. From the cloud, fetching 60 of the real files eight at once was about five times faster than one at a time.

The download code was already a fair amount of low-level code. Managing threads by hand to fetch several files at once would have added more.

## Decision

- **The app fetches up to eight files at once, with Kotlin coroutines.** If one fails, those already on their way finish and are kept, and the next try carries on from there.
- **OkHttp fetches them.** It keeps connections open and shares them between files. MapLibre already brings it into the app, so we use the same version as MapLibre.
- **WorkManager and our own rules stay**: following the manifest, checking recordings, and switching stories only once every file is there and never during a walk.

## Alternatives considered

- **Our own threads and `HttpURLConnection`.** The same speed, but more code of our own to get right.
- **Media3's downloader.** It can download several files at once, but keeps them in its own cache, which would change how recordings and images are read.
- **Android's DownloadManager, or a small library such as Ketch.** They track each file separately, which is a lot for thousands of small files, and our own rules would still sit on top.

## Consequences

- `HttpURLConnection` told the server the phone's model and Android version with every file. OkHttp gives only its own name and version.
- When MapLibre moves to a newer OkHttp, ours should move with it.
