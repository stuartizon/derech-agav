# 0040. Serve the R2 files from files.derechagav.com

Date: 2026-12-16

## Context

The app, CI and the review pages download everything on R2 from the bucket's public `r2.dev` address ([0028](0028-keep-map-files-on-r2-by-content-hash.md), [0034](0034-point-the-app-to-the-current-stories-with-a-manifest.md)). Cloudflare rate limits that address and means it for testing, not for an app people use. The project now owns `derechagav.com`, in the same Cloudflare account as the bucket.

## Decision

- The bucket is served from the custom domain `files.derechagav.com`, set up in the bucket's **Custom Domains** settings.
- The `R2_PUBLIC_URL` Actions variable, the pins, the recording and picture addresses and the manifest address in the app all use it. The keys don't change, so nothing is uploaded again.
- The `r2.dev` address stays on until no installed build reads the manifest from it, then is turned off.

## Consequences

- Downloads go through Cloudflare's cache and aren't rate limited like `r2.dev`.
- The address in the app is one we own, so the files could move away from R2 later without breaking installed apps.
