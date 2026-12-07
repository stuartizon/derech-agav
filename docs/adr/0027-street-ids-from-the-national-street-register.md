# 0027. Take street IDs from the national street register

Date: 2026-12-07

## Context

The app saves the streets you've walked on the phone ([0010](0010-no-accounts-progress-on-the-phone.md)), keyed by each street's permanent ID ([0016](0016-publish-content-as-versioned-json.md)). The street shapes are built from OpenStreetMap, which has no ID for a street, only for its ways, and ways are split, merged and renamed all the time. Names alone aren't stable either: OpenStreetMap's mappers fix spellings, and numbered streets get named.

## Decision

- A street's ID is its **code (סמל רחוב) in the national street register**, which the Population and Immigration Authority publishes on data.gov.il for free public use, with other names for each street. Tel Aviv-Yafo's rows are fetched by hand into `pipeline/raw/street-register.json` and committed.
<<<<<<< HEAD
- The pipeline keeps each street's ID in the committed **streets file**, `pipeline/processed/streets.json`: one row per OpenStreetMap street name, with its ID and how it matched the register, next to the street guide entry that tells its story. One row per street keeps the two from drifting apart. Streets are matched to the register by Hebrew name, exactly or after setting aside spelling, punctuation, word order, titles and street types.
- **Building the street shapes adds the rows** for streets that have none, from the committed register and street guide, so there's no separate step to remember. Each row says how its ID and its story were matched, and separately whether a person has checked it. A new row is checked automatically only when both matched by exact name. Otherwise the street shapes checks and the pipeline's tests fail until a person checks it. New streets only come in with a refresh of the pinned OpenStreetMap extract ([0029](0029-build-the-map-from-a-pinned-openstreetmap-extract.md)), so its pull request carries the new rows to check.
- Streets the register doesn't have, such as bridges, squares and newly named streets, get **IDs of our own**, from 100000 up.
- Streets that share a code share the ID only if they **touch**, or nearly: within 100 m, since pieces of one street in OpenStreetMap often stop short of each other at a junction. Separate places with one name get separate IDs, because walking one shouldn't color in the other.
- A street's ID is **never changed and its row never removed** once published, even if the street leaves OpenStreetMap.
=======
- The pipeline keeps each street's ID in the committed **streets file**, `pipeline/processed/streets.json`: one row per OpenStreetMap street name, with its ID and how it matched the register, next to the street guide entry that tells its story. One row per street keeps the two from drifting apart. Streets are matched to the register by Hebrew name, exactly or after setting aside spelling, punctuation, word order, titles and street types, and the leftovers are checked by hand.
- Streets the register doesn't have, such as bridges, squares and newly named streets, get **IDs of our own**, from 100000 up.
- Streets that share a code share the ID only if they **touch**, or nearly: within 100 m, since pieces of one street in OpenStreetMap often stop short of each other at a junction. Separate places with one name get separate IDs, because walking one shouldn't color in the other.
- A street's ID is **never changed and its row never removed** once published. Building the street shapes fails if a street has no ID.
>>>>>>> origin/main

## Alternatives considered

- **IDs of our own for every street.** Simpler, but the register already knows that "1096" is now "גילוץ דבורה ומנחם", and that "גולומב" and "גולומוב" are one street, so its codes survive renames that our own IDs would need a person to notice.
- **OpenStreetMap way or relation IDs.** Ways change too often, and few streets have relations.

## Consequences

- Most streets (about 87%) get their ID without a person checking. About 220 need checking by hand the first time, and new streets now and then after that.
- A new street in OpenStreetMap stops the street shapes being published until its row is checked. Most new streets will need a quick look, since only exact names are taken as they are, and streets named since 2005 have no entry in the guide.
- data.gov.il turns away some cloud machines, so the register is fetched on a person's computer, not in CI.
- The codes also tie each street to other government data, such as addresses, if that's ever useful.
