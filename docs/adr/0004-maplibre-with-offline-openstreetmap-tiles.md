# 0004. Draw the map with MapLibre from an offline OpenStreetMap extract

Date: 2026-11-28

## Context

The design calls for a bright, illustrated-map look inspired by Tel Aviv: sand, sea, white streets, light pink for streets you've walked, a pink "you are here" dot and tappable street labels. The map has to cover real geography, zoom and pan smoothly, and work without a connection.

## Decision

- Render the map with **MapLibre Native** for Android, using a custom style kept in `map-style/`.
- Build map data from an **OpenStreetMap** extract of Tel Aviv, packaged as a single **PMTiles** file, hosted on R2 ([0012](0012-host-content-on-cloudflare-r2.md)) and downloaded to the phone.
- Walked streets and the location dot are drawn as layers on top of the base style.

## Alternatives considered

- **A fully custom-drawn map in Compose.** Could look more hand-made, but means writing zooming, panning and label placement ourselves. Truly hand-drawn illustration over real streets isn't realistic at city scale.

## Consequences

- Zooming, panning, labels and offline use come from the library.
- The illustrated feel has to be achieved through styling, not drawing.
- The map must show "© OpenStreetMap contributors" ([0018](0018-content-sources-and-credits.md)).
