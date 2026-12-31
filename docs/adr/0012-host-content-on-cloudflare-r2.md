# 0012. Host content on Cloudflare R2, and any web pages on Cloudflare Pages

Date: 2026-11-28

## Context

The budget is very low. The app needs somewhere to serve content updates, the manifest, the audio bundle and portraits. All of these are static files, rebuilt by the content pipeline. There's no user backend ([0010](0010-no-accounts-progress-on-the-phone.md)).

## Decision

- Serve from **Cloudflare R2**: `manifest.json`, content updates ([0016](0016-publish-content-as-versioned-json.md)), and the audio and portrait bundles. The map ships inside the app ([0004](0004-maplibre-with-offline-openstreetmap-tiles.md)).
- Host any web pages, such as the privacy policy the Play Store requires, on **Cloudflare Pages**.

## Alternatives considered

- **AWS S3.** Familiar, but egress charges grow with every download of a few-hundred-MB audio bundle, and R2 has none.

## Consequences

- Hosting stays close to free, even as downloads grow.
- There's no server-side code, so nothing to run or patch.
- Publishing content means uploading the pipeline's output to R2 and updating the manifest.

## Amended

2026-12-31: The privacy policy is on R2 too, at `files.derechagav.com/privacy`, not on Cloudflare Pages. It's one page, and R2 is already set up with the keys CI needs.
