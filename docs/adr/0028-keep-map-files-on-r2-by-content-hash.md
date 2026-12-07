# 0028. Keep map files and their OpenStreetMap extract on R2, by content hash

Date: 2026-12-07

## Context

CI publishes each build of the map and street shapes as a GitHub release, and the app pins one by URL and SHA-256 ([0004](0004-maplibre-with-offline-openstreetmap-tiles.md)). That was a stopgap until R2 ([0012](0012-host-content-on-cloudflare-r2.md)) was set up. Every build leaves another release on the repo's Releases page, and nothing records which OpenStreetMap extract a map was built from. Geofabrik keeps only the latest extract, so an old map can't be traced back to its source.

## Decision

- The **publish-map** job uploads the map, the street shapes and the **OpenStreetMap extract they were built from** to one public Cloudflare R2 bucket, `derech-agav`, instead of making a release.
- Each file is stored under its own SHA-256: `osm/<sha256>.osm.pbf`, `map/<sha256>.pmtiles`, `streets/<sha256>.geojson`. A key always holds the same bytes, so files are never overwritten, uploading the same file twice does nothing, and they can be cached forever.
- The app's pins stay as they are, a URL and a SHA-256, and the run's summary prints them ready to paste.
- Files are served from the bucket's public `r2.dev` URL for now, which Cloudflare rate limits and means for testing. That's enough, since only builds download them. They move to a custom domain once there is one, which only changes the URLs.
- CI uploads with the AWS CLI on the runner, using an R2 API token limited to the bucket, kept in the repo's Actions secrets.

## Alternatives considered

- **Staying on GitHub releases.** Free and already working, but each build clutters the repo's Releases page, and a release is no place to keep an extract of about 100 MB for every map.

## Consequences

- Each build adds an extract of about 100 MB to the bucket. That stays within R2's free storage for a long time; old ones can be deleted by hand if needed, as long as no pin points at them.
- Building from a pinned extract, rather than the latest one, becomes possible later, since extracts are kept.
- Publishing a map needs the R2 secrets, so it only works in this repo's CI, not from forks.
