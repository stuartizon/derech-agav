# 0004. Draw the map with MapLibre from an offline OpenStreetMap extract

Date: 2026-11-28

## Context

The design calls for a bright, illustrated-map look inspired by Tel Aviv: sand, sea, white streets, light pink for streets you've walked, a pink "you are here" dot and tappable street labels. The map has to cover real geography, zoom and pan smoothly, and work without a connection. It covers Tel Aviv-Yafo only, so the map data should be small, probably tens of MB, though that needs measuring.

## Decision

- Render the map with **MapLibre Native** for Android, using a custom style kept in `map-style/`.
- Build map data from an **OpenStreetMap** extract of Tel Aviv, packaged as a single **PMTiles** file **bundled in the app**. It changes only with app releases; street layouts rarely change. If the measured file turns out too large to bundle comfortably, host it on R2 ([0012](0012-host-content-on-cloudflare-r2.md)) and download it instead.
- Build the tiles with **Planetiler**, run as a step of the pipeline ([0013](0013-build-the-content-pipeline-in-python.md)) on the Geofabrik Israel extract, between Python steps that build the sea and check the result, with our own small schema holding only the layers the style draws. The tiles cover the Tel Aviv-Yafo municipal boundary plus about 1 km, at zooms 10 to 15; the app overzooms beyond that. The sea is built from the OpenStreetMap coastline, rather than from the worldwide water polygons download of nearly 1 GB.
- The map file is **not committed to the repo**. CI builds it from the latest extract and publishes each build as its own **GitHub release**. The app pins one build by URL and SHA-256 in `app/map.properties`, `./go download-map` downloads it into `app/downloads/` (not committed), and the Gradle build checks its hash before bundling it. Updating the map is a pull request that changes the pin. GitHub releases are a stopgap: the file moves to R2 ([0012](0012-host-content-on-cloudflare-r2.md)) once that's set up, which only changes the URL.
- Walked streets and the location dot are drawn as layers on top of the base style.

## Alternatives considered

- **A fully custom-drawn map in Compose.** Could look more hand-made, but means writing zooming, panning and label placement ourselves. Truly hand-drawn illustration over real streets isn't realistic at city scale.

- **Cutting Tel Aviv out of the Protomaps daily planet build** with `pmtiles extract`. Simpler, with no OpenStreetMap processing, but it ties the style to the Protomaps schema, and their builds aren't kept for long, so a map couldn't be rebuilt from the same input.
- **Committing the file to the repo** in the app's assets. Simplest, with nothing to download, but every map update adds the file's size to git history again.
- **Downloading it from R2 at app build time.** Where we're heading, but R2 isn't set up yet.

## Consequences

- Zooming, panning, labels and offline use come from the library.
- The illustrated feel has to be achieved through styling, not drawing.
- The map works on first launch with no download, but it adds to the app's size, and map data updates need an app release.
- Building the app needs `./go download-map` first, which needs network access whenever the pin changes. The `./go app-*` commands run it for you; building straight from Android Studio fails with a message saying to run it.
- Published map releases mustn't be deleted while an app version or branch still pins them.
- The map must show "© OpenStreetMap contributors" ([0018](0018-content-sources-and-credits.md)).
