# 0028. Keep map files and their OpenStreetMap extract on R2, by content hash

Date: 2026-12-07

Superseded in part by [0041](0041-point-the-manifest-to-the-map.md), for the app's pins.

## Context

CI publishes each build of the map and street shapes as a GitHub release, and the app pins one by URL and SHA-256 ([0004](0004-maplibre-with-offline-openstreetmap-tiles.md)). That was a stopgap until R2 ([0012](0012-host-content-on-cloudflare-r2.md)) was set up. Every build leaves another release on the repo's Releases page. Nothing records which OpenStreetMap extract a map was built from, and Geofabrik keeps only the latest one, so an old map can't be traced back to its source.

## Decision

- The **publish-map** job uploads the map and the street shapes to one public Cloudflare R2 bucket, `derech-agav`, instead of making a release.
- The bucket has three top-level folders, named like the pipeline's: `raw/` for inputs fetched from elsewhere, `processed/` for steps on the way, and `app/` for the files the app downloads. Only `app/` and `raw/` are used so far.
- Each file is stored under its own SHA-256, such as `app/map/<sha256>.pmtiles`, `app/street-shapes/<sha256>.geojson` and the story recordings, `app/audio/<sha256>.mp3`. A key always holds the same bytes, so files are never overwritten, uploading the same file twice does nothing, and they can be cached forever.
- The job also uploads the **OpenStreetMap extract** each build was made from, as `raw/osm/<sha256>.osm.pbf`, straight after downloading it, so it's kept even if the build or its checks fail. The run's summary links it.
- The app's pins stay as they are, a URL and a SHA-256, and the run's summary prints them ready to paste.
- Files are served from the bucket's public `r2.dev` URL for now, which Cloudflare rate limits and means for testing. That's enough, since only builds download them. They move to a custom domain once there is one, which only changes the URLs.
- CI uploads with the AWS CLI on the runner, using an R2 API token limited to the bucket, kept in the repo's Actions secrets.

## Alternatives considered

- **Staying on GitHub releases.** Free and already working, but each build clutters the repo's Releases page, and other generated files, such as audio and portraits, are headed for R2 anyway.

## Consequences

- Each build adds an extract to the bucket, unless it hasn't changed since the last one.
- Building from a pinned extract, rather than the latest one, becomes possible later, since extracts are kept.
- Old files can be deleted from the bucket by hand if needed, as long as no pin points at them.
- Publishing a map needs the R2 secrets, so it only works in this repo's CI, not from forks.
