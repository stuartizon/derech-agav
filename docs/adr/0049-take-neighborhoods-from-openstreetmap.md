# 0049. Take neighborhoods from OpenStreetMap, chosen and named by hand

Date: 2026-12-23

## Context

My Tel Aviv will show how much of each neighborhood you've colored in, so each street needs its neighborhoods. OpenStreetMap and the municipality's open data both have their boundaries. They're nearly the same: 69 of the municipality's 71 neighborhoods are in OpenStreetMap, mostly copied from the municipality's layer. OpenStreetMap lacks Yarkon Park and Atidim, and has six more areas that lie on top of others.

Neither source's names suit the app as they are. The municipality's are only in Hebrew. OpenStreetMap's English names are spelled in different ways, and some say little, such as "Jaffa A" or "The Old North - Southern part".

## Decision

- **The boundaries come from the pinned OpenStreetMap extract** ([0029](0029-build-the-map-from-a-pinned-openstreetmap-extract.md)), which the street shapes are already built from.
- **`data/lookup/neighborhoods.json` lists the neighborhoods we use**, each with our English name and the OpenStreetMap areas that make it up. Areas can be merged, and areas not in the list are ignored.
- **A street is in every neighborhood with at least 150 m of it, or a quarter of it.** So a long street counts in each neighborhood it properly runs through, and a street along the line between two counts in both.
- **The street shapes carry each street's neighborhoods**, by name. The app doesn't need the boundaries.

## Alternatives considered

- **The municipality's open data.** It's complete, with no overlaps, and allows reuse with credit. But it would be one more source to fetch, keep up to date and credit, for almost the same boundaries, and would need the same list of English names.

## Consequences

- About a dozen of the 1,932 streets with a story are in no neighborhood, such as HaBarzel in Atidim. They still count in the city's total. Adding Atidim to OpenStreetMap would fix three of them.
- If an area we use is deleted or replaced in OpenStreetMap, the street shapes build fails after a monthly refresh until its ID is changed in the list. The app keeps the street shapes it has until then.
- Renaming or merging neighborhoods changes only the counts the app shows, since the app saves the streets you've walked, not neighborhoods.
