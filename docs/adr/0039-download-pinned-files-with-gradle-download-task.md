# 0039. Download the pinned map files with gradle-download-task

Date: 2026-12-16

Superseded in part by [0041](0041-point-the-manifest-to-the-map.md), for the pins: the build downloads the map the manifest names.

## Context

The app bundles the map and the street shapes, which are too big for the repo. Each is pinned by URL and SHA-256 in a properties file in `app/` ([0004](0004-maplibre-with-offline-openstreetmap-tiles.md), [0028](0028-keep-map-files-on-r2-by-content-hash.md)), and the Gradle build downloads it, checks the hash and adds it to the app's assets. That was about 50 lines of our own download and hashing code in `app/build.gradle.kts`. The build keeps doing this even once the map updates without an app release, because the app still needs a first version to start with.

## Decision

The build uses the [gradle-download-task](https://github.com/michel-kraemer/gradle-download-task) plugin (`de.undercouch.download`, Apache 2.0). For each pinned file, its **Download** task fetches the URL into generated assets and its **Verify** task checks the SHA-256, and the app's build waits for both. Our own code only reads the pin files.

- The download runs only when the pin changes. The plugin keeps a file that's already there, so the task deletes the old file first.
- A file whose hash doesn't match fails the build.

## Consequences

- The build has no download or hashing code of its own to maintain.
- A new pinned file is one more line in `app/build.gradle.kts`.
