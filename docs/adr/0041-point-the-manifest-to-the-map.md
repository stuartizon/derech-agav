# 0041. Point the manifest to the map, and bundle the map it names

Date: 2026-12-16

Supersedes in part [0028](0028-keep-map-files-on-r2-by-content-hash.md) (the app's pins) and [0039](0039-download-pinned-files-with-gradle-download-task.md) (the pinned files it downloads).

## Context

The app pins one map and one set of street shapes by URL and SHA-256, in `app/map.properties` and `app/street-shapes.properties`, and bundles the style from `map-style/`. A new map, a new English street name or a change to the map's look only reaches phones with a new app, after someone copies two hashes from a CI run into a pull request. The stories already reach installed apps through the manifest ([0034](0034-point-the-app-to-the-current-stories-with-a-manifest.md)), and the map's files are already on R2 by hash.

## Decision

- **The manifest has a `map` entry** next to `stories`, naming the map's tiles (`app/map/<sha256>.pmtiles`), street shapes (`app/street-shapes/<sha256>.geojson`) and style (`app/style/<sha256>.json`) by SHA-256 only, like everything else in it:
  ```json
  "map": {"tiles": {"sha256": "…"}, "street_shapes": {"sha256": "…"}, "style": {"sha256": "…"}}
  ```
  Old apps ignore the new field, so the manifest stays at format 2.
- **The style goes with the tiles.** It's published by hash whenever it changes on `main`, without building the map again, so the tiles and the style always arrive as a matching set. The labels' font stays in the app, since it hardly ever changes.
- **The manifest's format covers the map too.** The app's code relies on parts of the style and the tiles: it finds the `streets` and `visited-streets` layers by ID, and colors in walked streets by their `street_id`, which only the streets in the city have. Changes that only add things keep the format. One that breaks what an installed app relies on moves to the next manifest, such as `v3`, and CI keeps writing `v2` for older apps, with new stories but the last map they can read. The map has no format of its own, so there's one version to reason about.
- **Merging to `main` publishes.** When the map is built on `main` (see [pipeline/README.md](../../pipeline/README.md#publishing-the-stories-and-the-map)), the manifest points to it straight away, with no pin to copy. A map built by hand on a branch is uploaded but never reaches the manifest. The monthly OpenStreetMap refresh still comes as a pull request, since it changes the pinned extract.
- **One job writes the whole manifest**, publish-manifest, after publish-map. It takes the map just built, or keeps the one the manifest on R2 names, so publishing the stories and publishing the map can't overwrite each other.
- **The app bundles the map the manifest names** when it builds, checked against the hashes, so it shows Tel Aviv offline at first open. The `.properties` pins go. Building the same commit later can bundle a newer map, as with the stories.
- **Pull request builds follow `main`'s map**, the same as the stories. A pull request that changes the map is checked by CI's map checks and mockups, not on the phone.

## Alternatives considered

- **Keeping the pins in the app, with the manifest following them.** Each map still needed a pull request to reach phones, and the app folder kept files that belong to the pipeline.
- **Keeping the style in the app.** Then the tiles would be a contract with the style of every installed app, and a change to the map's look would still need a release. Bundling it with the tiles moves the contract to the few layers the app's code uses.
- **Pull request builds bundling their own map.** A map change could be tried on the phone before merging, but the app would have two ways of getting its map, and the stories already work the other way.

## Consequences

- A map, street name or style change reaches installed apps once it merges, once the app downloads newer maps.
- Every tile or style change from then on must keep to what the app relies on, or move to a new manifest format.
- The first build after this needs a map in the manifest, so the Pipeline workflow is run by hand on `main` once to put one there.
