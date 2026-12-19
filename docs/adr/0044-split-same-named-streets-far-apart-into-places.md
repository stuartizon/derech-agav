# 0044. Split same-named streets far apart into places, each with its own ID

Date: 2026-12-19

Supersedes in part [0027](0027-street-ids-from-the-national-street-register.md), for the street index having one row per street name.

## Context

The street shapes joined every OpenStreetMap way in the city with the same Hebrew name into one street, with one ID, however far apart its pieces were. So Bilu Street in Jaffa and Bilu Street in the centre, 5 km apart, were one street: walking one colored in the other and counted as walking it. That goes against 0027, which gives separate places separate IDs, but its rule only covered streets with different names that share a register code.

## Decision

- **Ways with one name more than about 800 m from every other way with that name are a separate place**, a street of its own in the street shapes, with its own ID. Pieces of one road in OpenStreetMap stop up to a few hundred metres apart, at a junction or a park, and stay one street. In the map of December 2026 the rule splits 7 streets in two: Ibn Gabirol, Levi Eshkol Boulevard, Yitzhak Rabin, HaLamed Hei, Bilu, Bialik and Borochov. Nothing is checked or marked by hand.
- **The street index has a row for each place**, all with the same `name_osm`. A name's places are numbered from the longest, and take its rows in order of ID. So the longest place keeps the ID it always had, usually the register's code, and the others get IDs of our own. No other field is needed to tell the rows apart.
- **`build-street-index` adds a row for a new place** of a name that has one, with an ID of our own and the name's story and English name, as it's named after the same person or thing. Both places tell the same story.
- **The map's tiles carry each street's ID** on its ways, and the app colors in walked streets by ID, so only the place you walked turns pink.

## Consequences

- Walking one place leaves the other white, and only the place walked counts.
- If OpenStreetMap ever makes a shorter place longer than the longest, their IDs swap. Places this far apart are separate streets, so that's unlikely.
- A place that leaves OpenStreetMap leaves its row behind, and a new place with the name would take it. That reuses an ID, which 0027 rules out, but it's no worse than a rename keeping its row's ID.
