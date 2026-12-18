# 0029. Build the map from a pinned OpenStreetMap extract

Date: 2026-12-07

## Context

Every build of the map and street shapes downloaded the latest Geofabrik extract for Israel. OpenStreetMap changes daily, so a merge that only changed the pipeline's code also brought in new OpenStreetMap data, and two builds of the same commit could differ. When the new data had a street with no row in `processed/street-ids.json`, the street shapes checks failed on `main` and nothing was published until someone caught up by hand, against data that kept moving. The app's map and street shapes pins could also come from different builds, and so from different data, and did.

Since [0028](0028-keep-map-files-on-r2-by-content-hash.md), every extract a build used is kept on R2 by its SHA-256, so an old one can be downloaded again.

## Decision

- `pipeline/data/raw/osm.properties` pins one extract on R2 by URL and SHA-256, in the same format as the app's pins. `./go download-osm` downloads it and checks it, in CI and locally. Every map and street shapes build uses it.
- A **Refresh OpenStreetMap data** workflow, run on the first of each month and by hand, downloads today's extract from Geofabrik, uploads it to R2 as `raw/osm/<sha256>.osm.pbf` and opens a pull request that changes the pin. It also builds and checks the map and street shapes from it, and says in the pull request whether they passed, since a pull request opened by a workflow doesn't start CI.
- **publish-map** no longer uploads the extract, since the pinned one is already on R2. It runs again when the pin changes on `main`.

This replaces the part of 0028 where **publish-map** uploads each extract it downloads.

## Consequences

- The same commit always builds from the same data, so the map and street shapes it publishes come from one extract, and code changes can't bring in new streets.
- New streets only arrive in a refresh pull request, so their street IDs and stories are assigned and checked in that pull request, before it merges, from data that doesn't move ([0027](0027-street-ids-from-the-national-street-register.md)).
- Shipping new OpenStreetMap data to the app takes a refresh pull request and then a pull request that pins the new map and street shapes.
- The refresh workflow needs **Allow GitHub Actions to create and approve pull requests** turned on in the repository's Actions settings.
- Extracts that no pin points at can be deleted from R2.
