# 0028. Keep map files on R2, by content hash

Date: 2026-12-07

## Context

CI publishes each build of the map and street shapes as a GitHub release, and the app pins one by URL and SHA-256 ([0004](0004-maplibre-with-offline-openstreetmap-tiles.md)). That was a stopgap until R2 ([0012](0012-host-content-on-cloudflare-r2.md)) was set up. Every build leaves another release on the repo's Releases page.

## Decision

- The **publish-map** job uploads the map and the street shapes to one public Cloudflare R2 bucket, `derech-agav`, instead of making a release.
- The bucket has three top-level folders, named like the pipeline's: `raw/` for inputs fetched from elsewhere, `processed/` for steps on the way, and `app/` for the files the app downloads. Only `app/` is used so far.
- Each file is stored under its own SHA-256, such as `app/map/<sha256>.pmtiles` and `app/streets/<sha256>.geojson`. A key always holds the same bytes, so files are never overwritten, uploading the same file twice does nothing, and they can be cached forever.
- The app's pins stay as they are, a URL and a SHA-256, and the run's summary prints them ready to paste.
- Files are served from the bucket's public `r2.dev` URL for now, which Cloudflare rate limits and means for testing. That's enough, since only builds download them. They move to a custom domain once there is one, which only changes the URLs.
- CI uploads with the AWS CLI on the runner, using an R2 API token limited to the bucket, kept in the repo's Actions secrets.

## Alternatives considered

- **Staying on GitHub releases.** Free and already working, but each build clutters the repo's Releases page, and other generated files, such as audio and portraits, are headed for R2 anyway.

## Consequences

- Old files can be deleted from the bucket by hand if needed, as long as no pin points at them.
- Publishing a map needs the R2 secrets, so it only works in this repo's CI, not from forks.
